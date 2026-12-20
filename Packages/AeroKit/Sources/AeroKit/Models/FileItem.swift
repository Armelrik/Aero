import Foundation

/// Représentation immuable d'un élément du système de fichiers.
public struct FileItem: Identifiable, Hashable, Sendable {
    public var id: URL { url }
    public let url: URL
    public let name: String
    public let isDirectory: Bool
    /// Taille en octets (nil pour un dossier ou si indisponible).
    public let size: Int64?
    public let creationDate: Date?
    public let modificationDate: Date?
    public let isHidden: Bool

    public init(
        url: URL,
        name: String? = nil,
        isDirectory: Bool,
        size: Int64? = nil,
        creationDate: Date? = nil,
        modificationDate: Date? = nil,
        isHidden: Bool = false
    ) {
        self.url = url
        self.name = name ?? url.lastPathComponent
        self.isDirectory = isDirectory
        self.size = size
        self.creationDate = creationDate
        self.modificationDate = modificationDate
        self.isHidden = isHidden
    }

    public var fileExtension: String { isDirectory ? "" : url.pathExtension.lowercased() }

    /// Catégorie du fichier ; nil pour un dossier.
    public var category: FileCategory? {
        isDirectory ? nil : FileCategory(fileExtension: fileExtension)
    }

    /// Clés de ressources lues lors de l'énumération.
    public static let resourceKeys: [URLResourceKey] = [
        .isDirectoryKey, .fileSizeKey, .totalFileAllocatedSizeKey,
        .creationDateKey, .contentModificationDateKey, .isHiddenKey, .nameKey
    ]

    /// Construit un FileItem à partir des métadonnées système.
    public init(url: URL) throws {
        let values = try url.resourceValues(forKeys: Set(Self.resourceKeys))
        let isDir = values.isDirectory ?? false
        self.init(
            url: url,
            name: values.name ?? url.lastPathComponent,
            isDirectory: isDir,
            size: isDir ? nil : (values.fileSize.map(Int64.init) ?? values.totalFileAllocatedSize.map(Int64.init)),
            creationDate: values.creationDate,
            modificationDate: values.contentModificationDate,
            isHidden: values.isHidden ?? url.lastPathComponent.hasPrefix(".")
        )
    }
}
