import Foundation
#if canImport(CryptoKit)
import CryptoKit
#else
import Crypto
#endif

/// Élément du coffre. Ces métadonnées ne sont stockées que dans le manifeste CHIFFRÉ.
public struct VaultItem: Identifiable, Codable, Hashable, Sendable {
    public let id: UUID
    public var name: String
    public let size: Int64
    public let addedAt: Date
    /// Vrai si l'élément était un dossier, archivé en ZIP avant chiffrement.
    public let wasFolder: Bool

    public var fileExtension: String { (name as NSString).pathExtension.lowercased() }
    public var category: FileCategory { FileCategory(fileExtension: fileExtension) }
}

public enum VaultError: LocalizedError, Equatable {
    case itemMissing(String)
    case wrongKey

    public var errorDescription: String? {
        switch self {
        case .itemMissing(let name): "Le contenu chiffré de « \(name) » est introuvable."
        case .wrongKey: "La clé du coffre ne correspond pas à son contenu."
        }
    }
}

/// Coffre chiffré AERO Vault (§9).
///
/// Disposition sur disque (dossier interne à l'app, absent de l'app Fichiers) :
/// ```
/// Vault/manifest.aerovault         liste chiffrée des éléments (noms, tailles, dates)
/// Vault/items/<UUID>.aerovault     un fichier chiffré par élément ; aucun nom en clair
/// ```
/// Un acteur sérialise les modifications du manifeste.
public actor VaultStore {
    public nonisolated let directory: URL
    private let key: SymmetricKey
    private var cache: [VaultItem]?

    public init(directory: URL, key: SymmetricKey) {
        self.directory = directory
        self.key = key
    }

    nonisolated var manifestURL: URL { directory.appendingPathComponent("manifest.aerovault") }
    nonisolated var itemsDirectory: URL { directory.appendingPathComponent("items", isDirectory: true) }
    nonisolated func encryptedURL(for id: UUID) -> URL {
        itemsDirectory.appendingPathComponent("\(id.uuidString).aerovault")
    }

    /// Un coffre existe déjà à cet emplacement (même si la clé a été perdue).
    public static func exists(at directory: URL) -> Bool {
        FileManager.default.fileExists(atPath: directory.appendingPathComponent("manifest.aerovault").path)
    }

    /// Crée la structure si besoin et vérifie que la clé ouvre le manifeste.
    public func prepare() throws {
        try FileManager.default.createDirectory(at: itemsDirectory, withIntermediateDirectories: true,
                                                attributes: VaultCipher.protectedAttributes)
        excludeFromBackup(directory)
        if FileManager.default.fileExists(atPath: manifestURL.path) {
            do { _ = try items() } catch VaultCryptoError.authenticationFailed { throw VaultError.wrongKey }
        } else {
            try save([])
        }
    }

    public func items() throws -> [VaultItem] {
        if let cache { return cache }
        guard FileManager.default.fileExists(atPath: manifestURL.path) else { return [] }
        let plain = try VaultCipher.decrypt(Data(contentsOf: manifestURL), masterKey: key)
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        let list = try decoder.decode([VaultItem].self, from: plain)
        cache = list
        return list
    }

    private func save(_ items: [VaultItem]) throws {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        let sealed = try VaultCipher.encrypt(encoder.encode(items), masterKey: key)
        try VaultCipher.writeAtomically(to: manifestURL) { try $0.write(contentsOf: sealed) }
        cache = items
    }

    /// Chiffre un fichier (ou un dossier, archivé en ZIP) dans le coffre. L'original n'est PAS supprimé.
    @discardableResult
    public func add(_ source: URL) throws -> VaultItem {
        var isDirectory: ObjCBool = false
        guard FileManager.default.fileExists(atPath: source.path, isDirectory: &isDirectory) else {
            throw VaultError.itemMissing(source.lastPathComponent)
        }
        var plainURL = source
        var temporaryFolder: URL?
        if isDirectory.boolValue {
            let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            temporaryFolder = folder
            plainURL = try ArchiveService.compress([source], into: folder)
        }
        defer { if let temporaryFolder { try? FileManager.default.removeItem(at: temporaryFolder) } }

        let size = Int64((try? plainURL.resourceValues(forKeys: [.fileSizeKey]))?.fileSize ?? 0)
        let item = VaultItem(id: UUID(), name: plainURL.lastPathComponent, size: size,
                             addedAt: Date(), wasFolder: isDirectory.boolValue)
        let destination = encryptedURL(for: item.id)
        try VaultCipher.encryptFile(at: plainURL, to: destination, masterKey: key)
        do {
            try save(items() + [item])
        } catch {
            try? FileManager.default.removeItem(at: destination)
            throw error
        }
        return item
    }

    /// Déchiffre un élément dans un dossier, sans écraser (« Nom 2.ext »).
    @discardableResult
    public func decrypt(_ item: VaultItem, into folder: URL) throws -> URL {
        let source = encryptedURL(for: item.id)
        guard FileManager.default.fileExists(atPath: source.path) else { throw VaultError.itemMissing(item.name) }
        let destination = ConflictNaming.uniqueURL(for: folder.appendingPathComponent(item.name))
        try VaultCipher.decryptFile(at: source, to: destination, masterKey: key)
        return destination
    }

    public func rename(_ item: VaultItem, to newName: String) throws -> VaultItem {
        let clean = try FileSystemService.validated(newName)
        var list = try items()
        guard let index = list.firstIndex(where: { $0.id == item.id }) else { throw VaultError.itemMissing(item.name) }
        list[index].name = clean
        try save(list)
        return list[index]
    }

    /// Suppression définitive : manifeste mis à jour d'abord, puis fichier chiffré effacé.
    public func remove(_ item: VaultItem) throws {
        try save(items().filter { $0.id != item.id })
        try? FileManager.default.removeItem(at: encryptedURL(for: item.id))
    }

    /// Efface tout le coffre (réinitialisation après perte de clé).
    public static func destroy(at directory: URL) throws {
        if FileManager.default.fileExists(atPath: directory.path) {
            try FileManager.default.removeItem(at: directory)
        }
    }

    private nonisolated func excludeFromBackup(_ url: URL) {
        // La clé (Keychain « cet appareil uniquement ») n'est pas sauvegardée :
        // un contenu restauré ailleurs serait illisible. On l'exclut donc des sauvegardes.
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        var target = url
        try? target.setResourceValues(values)
    }
}
