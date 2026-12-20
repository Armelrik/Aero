import Foundation
import CryptoKit
import LocalAuthentication
import Security

enum VaultKeyError: LocalizedError {
    case keychain(OSStatus)
    case accessControl
    case cancelled

    var errorDescription: String? {
        switch self {
        case .keychain(let status): "Erreur du trousseau (\(status))."
        case .accessControl: "Impossible de protéger la clé par Face ID / code."
        case .cancelled: "Authentification annulée."
        }
    }
}

/// Clé maîtresse du coffre dans le Keychain.
///
/// - `kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly` : jamais sauvegardée ni synchronisée,
///   et effacée par iOS si le code de l'appareil est supprimé.
/// - `.userPresence` : lecture uniquement après Face ID / Touch ID ou code de l'appareil.
/// - Le `LAContext` déjà validé est réutilisé : une seule demande d'authentification.
enum VaultKeychain {
    private static let service = "com.aerofiles.vault"
    private static let account = "master-key-v1"

    private static var baseQuery: [String: Any] {
        [kSecClass as String: kSecClassGenericPassword,
         kSecAttrService as String: service,
         kSecAttrAccount as String: account]
    }

    static func readKey(context: LAContext) throws -> SymmetricKey? {
        var query = baseQuery
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne
        query[kSecUseAuthenticationContext as String] = context
        var result: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        switch status {
        case errSecSuccess:
            guard let data = result as? Data, data.count == 32 else { throw VaultKeyError.keychain(status) }
            return SymmetricKey(data: data)
        case errSecItemNotFound:
            return nil
        case errSecUserCanceled, errSecAuthFailed:
            throw VaultKeyError.cancelled
        default:
            throw VaultKeyError.keychain(status)
        }
    }

    static func createKey(context: LAContext) throws -> SymmetricKey {
        var error: Unmanaged<CFError>?
        guard let access = SecAccessControlCreateWithFlags(
            nil, kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly, .userPresence, &error
        ) else { throw VaultKeyError.accessControl }

        let key = SymmetricKey(size: .bits256)
        var attributes = baseQuery
        attributes[kSecValueData as String] = key.withUnsafeBytes { Data($0) }
        attributes[kSecAttrAccessControl as String] = access
        attributes[kSecUseAuthenticationContext as String] = context
        let status = SecItemAdd(attributes as CFDictionary, nil)
        guard status == errSecSuccess else { throw VaultKeyError.keychain(status) }
        return key
    }

    static func deleteKey() {
        SecItemDelete(baseQuery as CFDictionary)
    }
}
