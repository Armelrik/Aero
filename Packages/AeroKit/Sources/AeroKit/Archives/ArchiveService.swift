import Foundation
import ZIPFoundation

/// Entrée d'une archive, affichée avant extraction (§7).
public struct ArchiveEntryInfo: Identifiable, Hashable, Sendable {
    public var id: String { path }
    public let path: String
    public let isDirectory: Bool
    public let uncompressedSize: Int64
    public let compressedSize: Int64
    public let modificationDate: Date?

    public var name: String { (path as NSString).lastPathComponent }
    public var depth: Int { path.split(separator: "/").count - 1 }
}

public enum ArchiveError: LocalizedError, Equatable {
    case unsupportedFormat(String)
    case unreadable(String)

    public var errorDescription: String? {
        switch self {
        case .unsupportedFormat(let ext): "Le format « \(ext.uppercased()) » n'est pas encore pris en charge (ZIP uniquement)."
        case .unreadable(let name): "L'archive « \(name) » est illisible ou endommagée."
        }
    }
}

/// Création, lecture et extraction d'archives ZIP via ZIPFoundation.
public enum ArchiveService {
    public static let supportedExtensions: Set<String> = ["zip"]

    public static func isSupportedArchive(_ url: URL) -> Bool {
        supportedExtensions.contains(url.pathExtension.lowercased())
    }

    /// Liste le contenu sans rien extraire.
    public static func entries(of url: URL) throws -> [ArchiveEntryInfo] {
        guard isSupportedArchive(url) else { throw ArchiveError.unsupportedFormat(url.pathExtension) }
        let archive: Archive
        do {
            archive = try Archive(url: url, accessMode: .read)
        } catch {
            throw ArchiveError.unreadable(url.lastPathComponent)
        }
        return archive.map { entry in
            ArchiveEntryInfo(
                path: entry.path,
                isDirectory: entry.type == .directory,
                uncompressedSize: Int64(entry.uncompressedSize),
                compressedSize: Int64(entry.compressedSize),
                modificationDate: entry.fileAttributes[.modificationDate] as? Date
            )
        }
        .sorted { $0.path.localizedStandardCompare($1.path) == .orderedAscending }
    }

    /// Nom d'archive proposé : « Rapport.zip » pour un élément, « Archive.zip » pour plusieurs.
    public static func proposedArchiveURL(for sources: [URL], in folder: URL) -> URL {
        let base: String
        if sources.count == 1 {
            let source = sources[0]
            base = source.hasDirectoryPath ? source.lastPathComponent : source.deletingPathExtension().lastPathComponent
        } else {
            base = "Archive"
        }
        return ConflictNaming.uniqueURL(for: folder.appendingPathComponent("\(base).zip"))
    }

    /// Compresse un ou plusieurs éléments dans une nouvelle archive ZIP.
    @discardableResult
    public static func compress(_ sources: [URL], into folder: URL) throws -> URL {
        let destination = proposedArchiveURL(for: sources, in: folder)
        let archive = try Archive(url: destination, accessMode: .create)
        do {
            for source in sources {
                let base = source.deletingLastPathComponent()
                try archive.addEntry(with: source.lastPathComponent, relativeTo: base, compressionMethod: .deflate)
                var isDirectory: ObjCBool = false
                guard FileManager.default.fileExists(atPath: source.path, isDirectory: &isDirectory),
                      isDirectory.boolValue,
                      let enumerator = FileManager.default.enumerator(at: source, includingPropertiesForKeys: nil)
                else { continue }
                let basePath = base.standardizedFileURL.path
                while let child = enumerator.nextObject() as? URL {
                    if Task.isCancelled { throw CancellationError() }
                    let relative = String(child.standardizedFileURL.path.dropFirst(basePath.count + 1))
                    try archive.addEntry(with: relative, relativeTo: base, compressionMethod: .deflate)
                }
            }
        } catch {
            try? FileManager.default.removeItem(at: destination)
            throw error
        }
        return destination
    }

    /// Extrait dans un nouveau dossier portant le nom de l'archive (« Photos 2 » si besoin).
    @discardableResult
    public static func extract(_ archive: URL, into folder: URL) throws -> URL {
        guard isSupportedArchive(archive) else { throw ArchiveError.unsupportedFormat(archive.pathExtension) }
        let target = ConflictNaming.uniqueURL(
            for: folder.appendingPathComponent(archive.deletingPathExtension().lastPathComponent, isDirectory: true)
        )
        try FileManager.default.createDirectory(at: target, withIntermediateDirectories: true)
        do {
            // ZIPFoundation refuse les chemins sortant du dossier cible (protection « zip slip »).
            try FileManager.default.unzipItem(at: archive, to: target)
        } catch {
            try? FileManager.default.removeItem(at: target)
            throw ArchiveError.unreadable(archive.lastPathComponent)
        }
        return target
    }
}
