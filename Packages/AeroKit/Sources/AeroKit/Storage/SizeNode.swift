import Foundation

/// Arborescence des tailles d'un emplacement, pour la treemap et l'analyse par dossier.
public struct SizeNode: Identifiable, Hashable, Sendable {
    public var id: URL { url }
    public let url: URL
    public let name: String
    public let isDirectory: Bool
    /// Taille cumulée (récursive pour un dossier).
    public let size: Int64
    public let fileCount: Int
    /// Enfants triés par taille décroissante.
    public let children: [SizeNode]

    public var category: FileCategory? {
        isDirectory ? nil : FileCategory(fileExtension: url.pathExtension)
    }

    public init(url: URL, name: String? = nil, isDirectory: Bool, size: Int64, fileCount: Int, children: [SizeNode] = []) {
        self.url = url
        self.name = name ?? url.lastPathComponent
        self.isDirectory = isDirectory
        self.size = size
        self.fileCount = fileCount
        self.children = children
    }

    /// Recherche d'un descendant (navigation dans la treemap).
    public func node(at target: URL) -> SizeNode? {
        let targetPath = target.standardizedFileURL.path
        if url.standardizedFileURL.path == targetPath { return self }
        for child in children where child.isDirectory && targetPath.hasPrefix(child.url.standardizedFileURL.path) {
            if let found = child.node(at: target) { return found }
        }
        return nil
    }

    /// Construit l'arbre en parcourant le disque (fichiers cachés et paquets ignorés).
    public static func build(at url: URL, name: String? = nil) -> SizeNode {
        let keys: Set<URLResourceKey> = [.isDirectoryKey, .fileSizeKey, .isPackageKey]
        let values = try? url.resourceValues(forKeys: keys)
        guard values?.isDirectory == true, values?.isPackage != true else {
            return SizeNode(url: url, name: name, isDirectory: false,
                            size: Int64(values?.fileSize ?? 0), fileCount: 1)
        }
        let contents = (try? FileManager.default.contentsOfDirectory(
            at: url, includingPropertiesForKeys: Array(keys), options: [.skipsHiddenFiles]
        )) ?? []
        var children: [SizeNode] = []
        children.reserveCapacity(contents.count)
        for child in contents {
            if Task.isCancelled { break }
            children.append(build(at: child))
        }
        children.sort { $0.size > $1.size }
        return SizeNode(
            url: url, name: name, isDirectory: true,
            size: children.reduce(0) { $0 + $1.size },
            fileCount: children.reduce(0) { $0 + $1.fileCount },
            children: children
        )
    }
}
