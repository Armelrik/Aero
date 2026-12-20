import Foundation

/// Catégories transversales de fichiers (cahier des charges §5).
public enum FileCategory: String, CaseIterable, Codable, Sendable, Identifiable {
    case documents
    case images
    case videos
    case audio
    case archives
    case development
    case others

    public var id: String { rawValue }

    /// Libellé affiché (français).
    public var title: String {
        switch self {
        case .documents: "Documents"
        case .images: "Images"
        case .videos: "Vidéos"
        case .audio: "Audio"
        case .archives: "Archives"
        case .development: "Développement"
        case .others: "Autres"
        }
    }

    /// Symbole SF Symbols associé.
    public var systemImage: String {
        switch self {
        case .documents: "doc.text.fill"
        case .images: "photo.fill"
        case .videos: "play.rectangle.fill"
        case .audio: "music.note"
        case .archives: "archivebox.fill"
        case .development: "chevron.left.forwardslash.chevron.right"
        case .others: "ellipsis"
        }
    }

    /// Extensions indicatives (en minuscules, sans le point).
    public var extensions: Set<String> {
        switch self {
        case .documents:
            ["pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "md",
             "pages", "numbers", "key", "odt", "ods", "odp", "epub", "mpp", "vsdx"]
        case .images:
            ["jpg", "jpeg", "png", "heic", "heif", "gif", "svg", "webp", "tiff", "tif", "bmp", "raw", "dng"]
        case .videos:
            ["mov", "mp4", "m4v", "avi", "mkv", "webm", "3gp"]
        case .audio:
            ["m4a", "mp3", "wav", "aac", "aiff", "aif", "flac", "caf", "ogg"]
        case .archives:
            ["zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz"]
        case .development:
            ["json", "xml", "sql", "js", "ts", "py", "swift", "yaml", "yml", "csv",
             "html", "css", "sh", "java", "kt", "c", "h", "cpp", "m", "rb", "go", "rs"]
        case .others:
            []
        }
    }

    private static let lookup: [String: FileCategory] = {
        var table: [String: FileCategory] = [:]
        for category in FileCategory.allCases {
            for ext in category.extensions { table[ext] = category }
        }
        return table
    }()

    /// Détermine la catégorie à partir d'une extension (insensible à la casse).
    public init(fileExtension: String) {
        self = Self.lookup[fileExtension.lowercased()] ?? .others
    }
}
