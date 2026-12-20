import Foundation

/// Filtres combinables : nom, extensions, catégories, taille, dates (§4).
public struct FileFilter: Hashable, Codable, Sendable {
    public var nameQuery: String
    public var extensions: Set<String>
    public var categories: Set<FileCategory>
    public var minSize: Int64?
    public var maxSize: Int64?
    public var modifiedAfter: Date?
    public var modifiedBefore: Date?
    public var includeHidden: Bool

    public init(
        nameQuery: String = "",
        extensions: Set<String> = [],
        categories: Set<FileCategory> = [],
        minSize: Int64? = nil,
        maxSize: Int64? = nil,
        modifiedAfter: Date? = nil,
        modifiedBefore: Date? = nil,
        includeHidden: Bool = false
    ) {
        self.nameQuery = nameQuery
        self.extensions = Set(extensions.map { $0.lowercased() })
        self.categories = categories
        self.minSize = minSize
        self.maxSize = maxSize
        self.modifiedAfter = modifiedAfter
        self.modifiedBefore = modifiedBefore
        self.includeHidden = includeHidden
    }

    public static let none = FileFilter()

    /// Vrai si aucun critère restrictif (hors fichiers cachés) n'est actif.
    public var isEmpty: Bool {
        nameQuery.trimmingCharacters(in: .whitespaces).isEmpty && extensions.isEmpty && categories.isEmpty
            && minSize == nil && maxSize == nil && modifiedAfter == nil && modifiedBefore == nil
    }

    public func matches(_ item: FileItem) -> Bool {
        if !includeHidden, item.isHidden { return false }

        let query = nameQuery.trimmingCharacters(in: .whitespaces)
        if !query.isEmpty,
           item.name.range(of: query, options: [.caseInsensitive, .diacriticInsensitive]) == nil {
            return false
        }

        // Les critères de type/taille ne s'appliquent qu'aux fichiers ;
        // un dossier reste visible pour permettre la navigation.
        if item.isDirectory {
            return extensions.isEmpty && categories.isEmpty && minSize == nil && maxSize == nil
                ? matchesDates(item) : false
        }

        if !extensions.isEmpty, !extensions.contains(item.fileExtension) { return false }
        if !categories.isEmpty, let category = item.category, !categories.contains(category) { return false }
        if let minSize, (item.size ?? 0) < minSize { return false }
        if let maxSize, (item.size ?? 0) > maxSize { return false }
        return matchesDates(item)
    }

    private func matchesDates(_ item: FileItem) -> Bool {
        guard modifiedAfter != nil || modifiedBefore != nil else { return true }
        guard let date = item.modificationDate else { return false }
        if let modifiedAfter, date < modifiedAfter { return false }
        if let modifiedBefore, date > modifiedBefore { return false }
        return true
    }
}
