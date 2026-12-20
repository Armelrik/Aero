import Foundation
#if canImport(CryptoKit)
import CryptoKit
#else
import Crypto
#endif

public enum VaultCryptoError: LocalizedError, Equatable {
    case invalidFormat
    case unsupportedVersion(UInt8)
    case authenticationFailed
    case truncated

    public var errorDescription: String? {
        switch self {
        case .invalidFormat: "Ce fichier n'est pas un élément AERO Vault valide."
        case .unsupportedVersion(let v): "Version de coffre non prise en charge (\(v))."
        case .authenticationFailed: "Déchiffrement impossible : clé incorrecte ou fichier altéré."
        case .truncated: "Le fichier chiffré est incomplet (tronqué)."
        }
    }
}

/// Format de fichier chiffré AERO Vault (v1), par blocs, AES-256-GCM.
///
/// ```
/// En-tête : "AEROVLT1" (8) | version (1) | taille de bloc u32 LE (4) | sel (16)
/// Bloc    : longueur u32 LE (4) | final (1) | nonce (12) + chiffré + tag (16)
/// ```
/// - Clé par fichier = HKDF-SHA256(clé maîtresse, sel aléatoire) : aucune réutilisation de clé/nonce entre fichiers.
/// - Données authentifiées de chaque bloc = en-tête + index u64 + indicateur final :
///   un bloc modifié, déplacé, supprimé ou ajouté fait échouer le déchiffrement (troncature comprise).
/// - Lecture par blocs : mémoire constante, même pour une vidéo de plusieurs Go.
public enum VaultCipher {
    static let magic = Data("AEROVLT1".utf8)
    static let version: UInt8 = 1
    static let saltLength = 16
    static let headerLength = 8 + 1 + 4 + 16
    public static let defaultChunkSize = 1 << 20
    private static let maxChunkSize = 16 << 20

    // MARK: Fichiers

    public static func encryptFile(at source: URL, to destination: URL, masterKey: SymmetricKey,
                                   chunkSize: Int = defaultChunkSize) throws {
        let input = try FileHandle(forReadingFrom: source)
        defer { try? input.close() }
        try writeAtomically(to: destination) { output in
            try encrypt(read: { try input.read(upToCount: $0) ?? Data() },
                        write: { try output.write(contentsOf: $0) },
                        masterKey: masterKey, chunkSize: chunkSize)
        }
    }

    public static func decryptFile(at source: URL, to destination: URL, masterKey: SymmetricKey) throws {
        let input = try FileHandle(forReadingFrom: source)
        defer { try? input.close() }
        try writeAtomically(to: destination) { output in
            try decrypt(read: { try input.read(upToCount: $0) ?? Data() },
                        write: { try output.write(contentsOf: $0) },
                        masterKey: masterKey)
        }
    }

    // MARK: Données en mémoire (manifeste)

    public static func encrypt(_ data: Data, masterKey: SymmetricKey, chunkSize: Int = defaultChunkSize) throws -> Data {
        var offset = 0
        var output = Data()
        try encrypt(read: { count in
            let end = min(data.count, offset + count)
            defer { offset = end }
            return data.subdata(in: (data.startIndex + offset)..<(data.startIndex + end))
        }, write: { output.append($0) }, masterKey: masterKey, chunkSize: chunkSize)
        return output
    }

    public static func decrypt(_ data: Data, masterKey: SymmetricKey) throws -> Data {
        var offset = 0
        var output = Data()
        try decrypt(read: { count in
            let end = min(data.count, offset + count)
            defer { offset = end }
            return data.subdata(in: (data.startIndex + offset)..<(data.startIndex + end))
        }, write: { output.append($0) }, masterKey: masterKey)
        return output
    }

    // MARK: Cœur du format

    static func encrypt(read: (Int) throws -> Data, write: (Data) throws -> Void,
                        masterKey: SymmetricKey, chunkSize: Int) throws {
        precondition(chunkSize > 0 && chunkSize <= maxChunkSize)
        let salt = randomBytes(saltLength)
        var header = magic
        header.append(version)
        header.append(littleEndian: UInt32(chunkSize))
        header.append(salt)
        try write(header)

        let key = fileKey(masterKey: masterKey, salt: salt)
        var index: UInt64 = 0
        var current = try read(chunkSize)
        while true {
            if Task.isCancelled { throw CancellationError() }
            let next = try read(chunkSize)
            let isFinal = next.isEmpty
            let sealed = try AES.GCM.seal(current, using: key,
                                          authenticating: associatedData(header: header, index: index, isFinal: isFinal))
            guard let combined = sealed.combined else { throw VaultCryptoError.invalidFormat }
            var frame = Data()
            frame.append(littleEndian: UInt32(combined.count))
            frame.append(isFinal ? 1 : 0)
            frame.append(combined)
            try write(frame)
            if isFinal { return }
            index += 1
            current = next
        }
    }

    static func decrypt(read: (Int) throws -> Data, write: (Data) throws -> Void, masterKey: SymmetricKey) throws {
        let header = try read(headerLength)
        guard header.count == headerLength, header.prefix(8) == magic else { throw VaultCryptoError.invalidFormat }
        let fileVersion = header[header.startIndex + 8]
        guard fileVersion == version else { throw VaultCryptoError.unsupportedVersion(fileVersion) }
        let chunkSize = Int(header.readLittleEndianUInt32(at: 9))
        guard chunkSize > 0, chunkSize <= maxChunkSize else { throw VaultCryptoError.invalidFormat }
        let salt = header.subdata(in: (header.startIndex + 13)..<(header.startIndex + headerLength))
        let key = fileKey(masterKey: masterKey, salt: salt)
        let maxFrame = chunkSize + 12 + 16

        var index: UInt64 = 0
        while true {
            if Task.isCancelled { throw CancellationError() }
            let prefix = try read(5)
            if prefix.isEmpty { throw VaultCryptoError.truncated }
            guard prefix.count == 5 else { throw VaultCryptoError.truncated }
            let length = Int(prefix.readLittleEndianUInt32(at: 0))
            let flag = prefix[prefix.startIndex + 4]
            guard length >= 28, length <= maxFrame, flag <= 1 else { throw VaultCryptoError.invalidFormat }
            let combined = try read(length)
            guard combined.count == length else { throw VaultCryptoError.truncated }
            let isFinal = flag == 1
            let plain: Data
            do {
                plain = try AES.GCM.open(AES.GCM.SealedBox(combined: combined), using: key,
                                         authenticating: associatedData(header: header, index: index, isFinal: isFinal))
            } catch {
                throw VaultCryptoError.authenticationFailed
            }
            try write(plain)
            if isFinal {
                // Rien ne doit suivre le bloc final.
                guard try read(1).isEmpty else { throw VaultCryptoError.invalidFormat }
                return
            }
            index += 1
        }
    }

    static func fileKey(masterKey: SymmetricKey, salt: Data) -> SymmetricKey {
        HKDF<SHA256>.deriveKey(inputKeyMaterial: masterKey, salt: salt,
                               info: Data("AERO Vault file v1".utf8), outputByteCount: 32)
    }

    static func associatedData(header: Data, index: UInt64, isFinal: Bool) -> Data {
        var aad = header
        aad.append(littleEndian: index)
        aad.append(isFinal ? 1 : 0)
        return aad
    }

    public static func randomBytes(_ count: Int) -> Data {
        // SymmetricKey s'appuie sur le générateur aléatoire sécurisé du système.
        SymmetricKey(size: SymmetricKeySize(bitCount: count * 8)).withUnsafeBytes { Data($0) }
    }

    /// Écrit dans un fichier temporaire voisin puis le renomme : jamais de fichier partiel.
    static func writeAtomically(to destination: URL, _ body: (FileHandle) throws -> Void) throws {
        let temporary = destination.deletingLastPathComponent()
            .appendingPathComponent(".\(UUID().uuidString).partial")
        guard FileManager.default.createFile(atPath: temporary.path, contents: nil, attributes: protectedAttributes) else {
            throw CocoaError(.fileWriteUnknown)
        }
        do {
            let handle = try FileHandle(forWritingTo: temporary)
            do {
                try body(handle)
                try handle.close()
            } catch {
                try? handle.close()
                throw error
            }
            // rename(2) remplace la destination de façon atomique (même volume).
            guard rename(temporary.path, destination.path) == 0 else {
                throw CocoaError(.fileWriteUnknown, userInfo: [NSFilePathErrorKey: destination.path])
            }
        } catch {
            try? FileManager.default.removeItem(at: temporary)
            throw error
        }
    }

    /// Protection des données iOS : illisible tant que l'appareil est verrouillé.
    static var protectedAttributes: [FileAttributeKey: Any]? {
        #if os(iOS) || os(visionOS)
        [.protectionKey: FileProtectionType.complete]
        #else
        nil
        #endif
    }
}

extension Data {
    mutating func append<T: FixedWidthInteger>(littleEndian value: T) {
        Swift.withUnsafeBytes(of: value.littleEndian) { append(contentsOf: $0) }
    }

    func readLittleEndianUInt32(at offset: Int) -> UInt32 {
        var value: UInt32 = 0
        for i in 0..<4 { value |= UInt32(self[startIndex + offset + i]) << (8 * i) }
        return value
    }
}
