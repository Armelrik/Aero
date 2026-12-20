import Foundation

public enum FileOperationError: LocalizedError, Equatable {
    case missingDestination
    case destinationInsideSource(String)

    public var errorDescription: String? {
        switch self {
        case .missingDestination: "Aucune destination n'a été choisie."
        case .destinationInsideSource(let name): "Impossible de copier « \(name) » dans l'un de ses propres sous-dossiers."
        }
    }
}

/// Exécute les opérations de fichiers hors du thread principal.
/// Annulation coopérative : `Task.cancel()` arrête l'opération entre deux éléments.
public actor FileOperationEngine {
    public typealias ProgressHandler = @Sendable (OperationProgress) async -> Void
    public typealias ConflictHandler = @Sendable (FileConflict) async -> ConflictResolution

    private let fileSystem = FileSystemService()
    private let fileManager = FileManager.default

    public init() {}

    public func perform(
        _ request: FileOperationRequest,
        onProgress: ProgressHandler = { _ in },
        resolveConflict: ConflictHandler = { _ in .keepBoth }
    ) async -> OperationReport {
        var report = OperationReport()
        let sizes = request.sources.map { Self.allocatedSize(of: $0) }
        var progress = OperationProgress(
            completedBytes: 0,
            totalBytes: sizes.reduce(0, +),
            completedItems: 0,
            totalItems: request.sources.count
        )
        await onProgress(progress)

        // La compression produit UNE archive pour toute la sélection.
        if request.kind == .compress {
            progress.currentItemName = request.sources.count == 1 ? request.sources[0].lastPathComponent : "Archive.zip"
            await onProgress(progress)
            do {
                guard let folder = request.destination else { throw FileOperationError.missingDestination }
                report.succeeded.append(try ArchiveService.compress(request.sources, into: folder))
            } catch is CancellationError {
                report.wasCancelled = true
            } catch {
                report.failures.append(OperationFailure(
                    itemName: progress.currentItemName ?? "Archive",
                    message: (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
                ))
            }
            progress.completedItems = progress.totalItems
            progress.completedBytes = progress.totalBytes
            progress.currentItemName = nil
            await onProgress(progress)
            return report
        }

        for (index, source) in request.sources.enumerated() {
            if Task.isCancelled {
                report.wasCancelled = true
                break
            }
            progress.currentItemName = source.lastPathComponent
            await onProgress(progress)

            do {
                switch try await process(source, request: request, resolveConflict: resolveConflict) {
                case .done(let url): report.succeeded.append(url)
                case .skipped: report.skipped.append(source)
                }
            } catch {
                report.failures.append(OperationFailure(
                    itemName: source.lastPathComponent,
                    message: (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
                ))
            }

            progress.completedItems += 1
            progress.completedBytes += sizes[index]
            await onProgress(progress)
        }
        progress.currentItemName = nil
        await onProgress(progress)
        return report
    }

    private enum ItemOutcome { case done(URL), skipped }

    private func process(
        _ source: URL,
        request: FileOperationRequest,
        resolveConflict: ConflictHandler
    ) async throws -> ItemOutcome {
        switch request.kind {
        case .delete:
            try fileSystem.delete(source)
            return .done(source)

        case .duplicate:
            return .done(try fileSystem.duplicate(source))

        case .extract:
            let folder = request.destination ?? source.deletingLastPathComponent()
            return .done(try ArchiveService.extract(source, into: folder))

        case .compress:
            // Traité globalement dans `perform`.
            return .skipped

        case .copy, .move:
            guard let destinationFolder = request.destination?.standardizedFileURL else {
                throw FileOperationError.missingDestination
            }
            let src = source.standardizedFileURL
            if destinationFolder.path == src.path || destinationFolder.path.hasPrefix(src.path + "/") {
                throw FileOperationError.destinationInsideSource(src.lastPathComponent)
            }
            var target = destinationFolder.appendingPathComponent(src.lastPathComponent)

            // Déplacement vers le même dossier : rien à faire.
            if request.kind == .move, target.path == src.path { return .skipped }

            if fileManager.fileExists(atPath: target.path) {
                let resolution: ConflictResolution
                switch request.conflictPolicy {
                case .always(let fixed): resolution = fixed
                case .ask: resolution = await resolveConflict(FileConflict(source: src, existing: target))
                }
                switch resolution {
                case .skip:
                    return .skipped
                case .keepBoth:
                    target = ConflictNaming.uniqueURL(for: target, suffixStyle: .number)
                case .replace:
                    if target.path == src.path { return .skipped }
                    try fileSystem.delete(target)
                }
            }

            if request.kind == .copy {
                try fileSystem.coordinateWrite(at: target) { try fileManager.copyItem(at: src, to: $0) }
            } else {
                try fileSystem.coordinateMove(from: src, to: target)
            }
            return .done(target)
        }
    }

    /// Taille cumulée d'un fichier ou d'un dossier (pour la progression).
    public static func allocatedSize(of url: URL) -> Int64 {
        let values = try? url.resourceValues(forKeys: [.isDirectoryKey, .fileSizeKey])
        guard values?.isDirectory == true else { return Int64(values?.fileSize ?? 0) }
        guard let enumerator = FileManager.default.enumerator(
            at: url, includingPropertiesForKeys: [.fileSizeKey, .isDirectoryKey]
        ) else { return 0 }
        var total: Int64 = 0
        while let child = enumerator.nextObject() as? URL {
            let childValues = try? child.resourceValues(forKeys: [.fileSizeKey, .isDirectoryKey])
            if childValues?.isDirectory != true { total += Int64(childValues?.fileSize ?? 0) }
        }
        return total
    }
}
