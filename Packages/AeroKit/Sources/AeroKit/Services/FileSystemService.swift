import Foundation

public enum FileSystemError: LocalizedError, Equatable {
    case invalidName
    case alreadyExists(String)
    case notFound(String)
    case accessDenied(String)

    public var errorDescription: String? {
        switch self {
        case .invalidName: "Ce nom n'est pas valide."
        case .alreadyExists(let name): "« \(name) » existe déjà à cet emplacement."
        case .notFound(let name): "« \(name) » est introuvable."
        case .accessDenied(let name): "L'accès à « \(name) » n'est pas autorisé. Sélectionnez à nouveau l'emplacement."
        }
    }
}

/// Opérations élémentaires sur le système de fichiers (FileManager + NSFileCoordinator).
public struct FileSystemService: Sendable {
    public init() {}

    /// Liste le contenu direct d'un dossier.
    public func contents(of directory: URL, includeHidden: Bool = false) throws -> [FileItem] {
        let options: FileManager.DirectoryEnumerationOptions = includeHidden ? [] : [.skipsHiddenFiles]
        let urls = try FileManager.default.contentsOfDirectory(
            at: directory,
            includingPropertiesForKeys: FileItem.resourceKeys,
            options: options
        )
        return urls.compactMap { try? FileItem(url: $0) }
    }

    /// Nombre d'éléments visibles d'un dossier (affiché « 18 éléments »).
    public func childCount(of directory: URL) -> Int? {
        try? FileManager.default.contentsOfDirectory(atPath: directory.path)
            .filter { !$0.hasPrefix(".") }.count
    }

    @discardableResult
    public func createFolder(named name: String, in directory: URL) throws -> URL {
        let clean = try Self.validated(name)
        let url = directory.appendingPathComponent(clean, isDirectory: true)
        guard !FileManager.default.fileExists(atPath: url.path) else {
            throw FileSystemError.alreadyExists(clean)
        }
        try coordinateWrite(at: url) { try FileManager.default.createDirectory(at: $0, withIntermediateDirectories: false) }
        return url
    }

    @discardableResult
    public func rename(_ url: URL, to newName: String) throws -> URL {
        let clean = try Self.validated(newName)
        let destination = url.deletingLastPathComponent().appendingPathComponent(clean)
        guard destination != url else { return url }
        guard !FileManager.default.fileExists(atPath: destination.path)
                || destination.path.lowercased() == url.path.lowercased() else {
            throw FileSystemError.alreadyExists(clean)
        }
        try coordinateMove(from: url, to: destination)
        return destination
    }

    /// Duplique un élément à côté de l'original : « Nom copie.ext ».
    @discardableResult
    public func duplicate(_ url: URL) throws -> URL {
        let destination = ConflictNaming.uniqueURL(
            for: url.deletingLastPathComponent().appendingPathComponent(url.lastPathComponent),
            suffixStyle: .copy
        )
        try FileManager.default.copyItem(at: url, to: destination)
        return destination
    }

    public func delete(_ url: URL) throws {
        try coordinateDelete(at: url)
    }

    // MARK: - Coordination (fichiers iCloud / fournisseurs)

    func coordinateWrite(at url: URL, _ body: (URL) throws -> Void) throws {
        #if canImport(Darwin)
        var coordinatorError: NSError?
        var bodyError: Error?
        NSFileCoordinator().coordinate(writingItemAt: url, options: [], error: &coordinatorError) { coordinated in
            do { try body(coordinated) } catch { bodyError = error }
        }
        if let error = coordinatorError ?? bodyError { throw error }
        #else
        try body(url)
        #endif
    }

    func coordinateMove(from source: URL, to destination: URL) throws {
        #if canImport(Darwin)
        var coordinatorError: NSError?
        var bodyError: Error?
        NSFileCoordinator().coordinate(
            writingItemAt: source, options: .forMoving,
            writingItemAt: destination, options: .forReplacing,
            error: &coordinatorError
        ) { src, dst in
            do { try FileManager.default.moveItem(at: src, to: dst) } catch { bodyError = error }
        }
        if let error = coordinatorError ?? bodyError { throw error }
        #else
        try FileManager.default.moveItem(at: source, to: destination)
        #endif
    }

    func coordinateDelete(at url: URL) throws {
        #if canImport(Darwin)
        var coordinatorError: NSError?
        var bodyError: Error?
        NSFileCoordinator().coordinate(writingItemAt: url, options: .forDeleting, error: &coordinatorError) { coordinated in
            do { try FileManager.default.removeItem(at: coordinated) } catch { bodyError = error }
        }
        if let error = coordinatorError ?? bodyError { throw error }
        #else
        try FileManager.default.removeItem(at: url)
        #endif
    }

    /// Valide un nom de fichier : non vide, sans « / » ni « : », pas « . » / « .. ».
    public static func validated(_ name: String) throws -> String {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed != ".", trimmed != "..",
              !trimmed.contains("/"), !trimmed.contains(":"),
              trimmed.utf8.count <= 255 else {
            throw FileSystemError.invalidName
        }
        return trimmed
    }
}
