import Foundation

/// Champ de tri de l'explorateur.
public enum SortField: String, CaseIterable, Codable, Sendable, Identifiable {
    case name, kind, size, modified, created
    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .name: "Nom"
        case .kind: "Type"
        case .size: "Taille"
        case .modified: "Date de modification"
        case .created: "Date de création"
        }
    }
}

/// Options de tri : champ, sens, dossiers en premier.
public struct SortOptions: Hashable, Codable, Sendable {
    public var field: SortField
    public var ascending: Bool
    public var foldersFirst: Bool

    public init(field: SortField = .name, ascending: Bool = true, foldersFirst: Bool = true) {
        self.field = field
        self.ascending = ascending
        self.foldersFirst = foldersFirst
    }

    public func sorted(_ items: [FileItem]) -> [FileItem] {
        items.sorted { lhs, rhs in
            if foldersFirst, lhs.isDirectory != rhs.isDirectory {
                return lhs.isDirectory
            }
            let order = compare(lhs, rhs)
            if order == .orderedSame {
                // Départage stable par nom.
                return lhs.name.localizedStandardCompare(rhs.name) == .orderedAscending
            }
            return ascending ? order == .orderedAscending : order == .orderedDescending
        }
    }

    private func compare(_ lhs: FileItem, _ rhs: FileItem) -> ComparisonResult {
        switch field {
        case .name:
            return lhs.name.localizedStandardCompare(rhs.name)
        case .kind:
            return lhs.fileExtension.compare(rhs.fileExtension)
        case .size:
            return Self.compare(lhs.size ?? -1, rhs.size ?? -1)
        case .modified:
            return Self.compare(lhs.modificationDate ?? .distantPast, rhs.modificationDate ?? .distantPast)
        case .created:
            return Self.compare(lhs.creationDate ?? .distantPast, rhs.creationDate ?? .distantPast)
        }
    }

    private static func compare<T: Comparable>(_ a: T, _ b: T) -> ComparisonResult {
        a < b ? .orderedAscending : (a > b ? .orderedDescending : .orderedSame)
    }
}
