import Foundation

/// Favori : dossier ou fichier épinglé, persisté par bookmark (§3 Organiser).
public struct Favorite: Identifiable, Codable, Hashable, Sendable {
    public let id: UUID
    public var name: String
    public var isDirectory: Bool
    public var bookmark: Data
    /// Identifiant de l'emplacement autorisé qui contient ce favori (pour l'accès security-scoped).
    public var locationID: UUID?

    public init(id: UUID = UUID(), name: String, isDirectory: Bool, bookmark: Data, locationID: UUID?) {
        self.id = id
        self.name = name
        self.isDirectory = isDirectory
        self.bookmark = bookmark
        self.locationID = locationID
    }
}
