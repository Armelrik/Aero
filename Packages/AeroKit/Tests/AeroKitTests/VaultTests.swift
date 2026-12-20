import Foundation
import Testing
#if canImport(CryptoKit)
import CryptoKit
#else
import Crypto
#endif
@testable import AeroKit

@Suite("Chiffrement AERO Vault")
struct VaultCipherTests {
    let key = SymmetricKey(size: .bits256)

    @Test("Aller-retour sur plusieurs tailles", arguments: [0, 1, 99, 100, 101, 1_000])
    func roundTrip(size: Int) throws {
        let plain = Data((0..<size).map { UInt8(truncatingIfNeeded: $0 &* 31) })
        let sealed = try VaultCipher.encrypt(plain, masterKey: key, chunkSize: 100)
        #expect(try VaultCipher.decrypt(sealed, masterKey: key) == plain)
        if size > 8 { #expect(sealed.range(of: plain) == nil) }
    }

    @Test func sameInputGivesDifferentCiphertexts() throws {
        let plain = Data("secret".utf8)
        #expect(try VaultCipher.encrypt(plain, masterKey: key) != VaultCipher.encrypt(plain, masterKey: key))
    }

    @Test func wrongKeyFails() throws {
        let sealed = try VaultCipher.encrypt(Data("contrat".utf8), masterKey: key)
        #expect(throws: VaultCryptoError.authenticationFailed) {
            try VaultCipher.decrypt(sealed, masterKey: SymmetricKey(size: .bits256))
        }
    }

    @Test func tamperingIsDetected() throws {
        var sealed = try VaultCipher.encrypt(Data(repeating: 7, count: 250), masterKey: key, chunkSize: 100)
        sealed[sealed.count - 20] ^= 0x01
        #expect(throws: VaultCryptoError.authenticationFailed) { try VaultCipher.decrypt(sealed, masterKey: key) }
    }

    @Test func truncationIsDetected() throws {
        let sealed = try VaultCipher.encrypt(Data(repeating: 1, count: 250), masterKey: key, chunkSize: 100)
        // Retirer le dernier bloc complet (5 + 12 + 50 + 16 octets).
        let truncated = sealed.prefix(sealed.count - (5 + 12 + 50 + 16))
        #expect(throws: VaultCryptoError.truncated) { try VaultCipher.decrypt(Data(truncated), masterKey: key) }
    }

    @Test func swappedChunksAreDetected() throws {
        let sealed = try VaultCipher.encrypt(Data((0..<300).map { UInt8($0 % 256) }), masterKey: key, chunkSize: 100)
        let header = VaultCipher.headerLength, frame = 5 + 12 + 100 + 16
        var swapped = sealed.prefix(header)
        swapped.append(sealed.subdata(in: (header + frame)..<(header + 2 * frame)))
        swapped.append(sealed.subdata(in: header..<(header + frame)))
        swapped.append(sealed.suffix(from: header + 2 * frame))
        #expect(throws: VaultCryptoError.authenticationFailed) { try VaultCipher.decrypt(Data(swapped), masterKey: key) }
    }

    @Test func rejectsForeignFiles() {
        #expect(throws: VaultCryptoError.invalidFormat) {
            try VaultCipher.decrypt(Data("pas un coffre du tout, non".utf8), masterKey: key)
        }
    }

    @Test func largeFileStreamsThroughDisk() throws {
        let tmp = try TemporaryDirectory()
        let source = tmp.url.appendingPathComponent("video.mov")
        let plain = Data((0..<(3 * VaultCipher.defaultChunkSize + 123)).map { UInt8(truncatingIfNeeded: $0) })
        try plain.write(to: source)
        let sealed = tmp.url.appendingPathComponent("x.aerovault")
        let restored = tmp.url.appendingPathComponent("restored.mov")
        try VaultCipher.encryptFile(at: source, to: sealed, masterKey: key)
        try VaultCipher.decryptFile(at: sealed, to: restored, masterKey: key)
        #expect(try Data(contentsOf: restored) == plain)
        // Aucun fichier temporaire partiel ne reste.
        let leftovers = try FileManager.default.contentsOfDirectory(atPath: tmp.url.path).filter { $0.hasSuffix(".partial") }
        #expect(leftovers.isEmpty)
    }
}

@Suite("Coffre AERO Vault")
struct VaultStoreTests {
    @Test func addListDecryptRenameRemove() async throws {
        let tmp = try TemporaryDirectory()
        let key = SymmetricKey(size: .bits256)
        let vaultDir = tmp.url.appendingPathComponent("Vault")
        let store = VaultStore(directory: vaultDir, key: key)
        try await store.prepare()

        let secret = try tmp.file("Contrat confidentiel.pdf", contents: "clauses secrètes")
        let item = try await store.add(secret)
        #expect(FileManager.default.fileExists(atPath: secret.path), "l'original n'est pas supprimé par le coffre")

        // Aucun nom ni contenu en clair sur le disque du coffre.
        let enumerator = FileManager.default.enumerator(at: vaultDir, includingPropertiesForKeys: nil)!
        for case let url as URL in enumerator {
            #expect(!url.lastPathComponent.contains("Contrat"))
            if let data = try? Data(contentsOf: url) {
                #expect(data.range(of: Data("Contrat".utf8)) == nil)
                #expect(data.range(of: Data("clauses".utf8)) == nil)
            }
        }

        // Réouverture avec la même clé : le manifeste est relu.
        let reopened = VaultStore(directory: vaultDir, key: key)
        try await reopened.prepare()
        #expect(try await reopened.items().map(\.name) == ["Contrat confidentiel.pdf"])

        let out = try tmp.folder("export")
        let exported = try await reopened.decrypt(item, into: out)
        #expect(try String(contentsOf: exported, encoding: .utf8) == "clauses secrètes")
        #expect(try await reopened.decrypt(item, into: out).lastPathComponent == "Contrat confidentiel 2.pdf")

        let renamed = try await reopened.rename(item, to: "Bail.pdf")
        #expect(renamed.name == "Bail.pdf")

        try await reopened.remove(renamed)
        #expect(try await reopened.items().isEmpty)
        #expect(!FileManager.default.fileExists(atPath: reopened.encryptedURL(for: item.id).path))
    }

    @Test func wrongKeyIsReported() async throws {
        let tmp = try TemporaryDirectory()
        let dir = tmp.url.appendingPathComponent("Vault")
        try await VaultStore(directory: dir, key: SymmetricKey(size: .bits256)).prepare()
        #expect(VaultStore.exists(at: dir))
        await #expect(throws: VaultError.wrongKey) {
            try await VaultStore(directory: dir, key: SymmetricKey(size: .bits256)).prepare()
        }
    }

    @Test func foldersAreArchivedThenEncrypted() async throws {
        let tmp = try TemporaryDirectory()
        let store = VaultStore(directory: tmp.url.appendingPathComponent("Vault"), key: SymmetricKey(size: .bits256))
        try await store.prepare()
        let folder = try tmp.folder("Papiers")
        try tmp.file("Papiers/passeport.jpg", contents: "photo")
        let item = try await store.add(folder)
        #expect(item.wasFolder)
        #expect(item.name == "Papiers.zip")
    }
}
