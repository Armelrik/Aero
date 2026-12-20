import Foundation

/// Emplacement autorisé par l'utilisateur (dossier choisi via le sélecteur iOS),
/// persisté sous forme de bookmark pour y revenir plus tard (§12, critère 1).
public struct SavedLocation: Identifiable, Codable, Hashable, Sendable {
    public enum Kind: String, Codable, Sendable {
        /// Dossier Documents de l'app (visible dans Fichiers > Sur mon iPhone > AERO Files).
        case appDocuments
        /// Dossier choisi via UIDocumentPicker / fileImporter (iCloud Drive, fournisseur, disque externe).
        case userPicked
    }

    public let id: UUID
    public var name: String
    public var kind: Kind
    public var bookmark: Data?

    public init(id: UUID = UUID(), name: String, kind: Kind, bookmark: Data? = nil) {
        self.id = id
        self.name = name
        self.kind = kind
        self.bookmark = bookmark
    }

    public var systemImage: String {
        switch kind {
        case .appDocuments: "iphone"
        case .userPicked: "folder.badge.person.crop"
        }
    }
}

public enum BookmarkError: LocalizedError {
    case stale
    case unresolvable
    public var errorDescription: String? {
        switch self {
        case .stale: "L'autorisation de cet emplacement a expiré. Sélectionnez-le à nouveau."
        case .unresolvable: "Cet emplacement n'est plus disponible (déconnecté, supprimé ou autorisation révoquée)."
        }
    }
}

/// Création et résolution des bookmarks d'emplacements (security-scoped sur iOS).
public enum LocationBookmarks {
    /// Crée un bookmark à partir d'une URL fournie par le sélecteur.
    /// Doit être appelé pendant que l'accès security-scoped est ouvert.
    public static func makeBookmark(for url: URL) throws -> Data {
        let didStart = startAccess(url)
        defer { if didStart { stopAccess(url) } }
        #if canImport(Darwin)
        return try url.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil)
        #else
        // Repli hors plateformes Apple (tests Linux) : simple chemin.
        return Data(url.standardizedFileURL.path.utf8)
        #endif
    }

    /// Résout un bookmark ; renvoie l'URL et un éventuel bookmark rafraîchi s'il était périmé.
    public static func resolve(_ data: Data) throws -> (url: URL, refreshed: Data?) {
        var isStale = false
        let url: URL
        #if canImport(Darwin)
        do {
            url = try URL(resolvingBookmarkData: data, options: [], relativeTo: nil, bookmarkDataIsStale: &isStale)
        } catch {
            throw BookmarkError.unresolvable
        }
        #else
        guard let path = String(data: data, encoding: .utf8),
              FileManager.default.fileExists(atPath: path) else { throw BookmarkError.unresolvable }
        url = URL(fileURLWithPath: path)
        #endif
        guard isStale else { return (url, nil) }
        guard let refreshed = try? makeBookmark(for: url) else { throw BookmarkError.stale }
        return (url, refreshed)
    }

    @discardableResult
    public static func startAccess(_ url: URL) -> Bool {
        #if canImport(Darwin)
        url.startAccessingSecurityScopedResource()
        #else
        false
        #endif
    }

    public static func stopAccess(_ url: URL) {
        #if canImport(Darwin)
        url.stopAccessingSecurityScopedResource()
        #endif
    }
}
