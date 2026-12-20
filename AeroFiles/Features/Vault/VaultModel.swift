import SwiftUI
import CryptoKit
import LocalAuthentication
import AeroKit

/// État et actions d'AERO Vault côté app : authentification, verrouillage, import/export.
@MainActor
@Observable
final class VaultModel {
    enum State: Equatable {
        case locked
        case unlocking
        case unlocked
        /// Le coffre existe mais sa clé a disparu (code de l'appareil supprimé, restauration…).
        case keyLost
        case unavailable(String)
    }

    private(set) var state: State = .locked
    private(set) var items: [VaultItem] = []
    private(set) var isBusy = false
    var errorMessage: String?
    /// Délai d'inactivité avant verrouillage (0 = uniquement à la mise en arrière-plan).
    var autoLockMinutes: Int {
        didSet { UserDefaults.standard.set(autoLockMinutes, forKey: "aero.vault.autoLockMinutes") }
    }
    /// Appelé quand des originaux ont été supprimés après import (rafraîchir l'explorateur).
    @ObservationIgnored var onOriginalsRemoved: (() -> Void)?

    @ObservationIgnored private var store: VaultStore?
    @ObservationIgnored private var lastActivity = Date()
    @ObservationIgnored private var timerTask: Task<Void, Never>?

    let directory: URL = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        .appendingPathComponent("AeroFiles/Vault", isDirectory: true)
    /// Copies déchiffrées pour l'aperçu, effacées au verrouillage.
    let previewDirectory = FileManager.default.temporaryDirectory
        .appendingPathComponent("AeroVaultPreview", isDirectory: true)

    init() {
        let stored = UserDefaults.standard.object(forKey: "aero.vault.autoLockMinutes") as? Int
        autoLockMinutes = stored ?? 5
        wipePreviews()   // au cas où l'app aurait été tuée pendant un aperçu
    }

    var isUnlocked: Bool { state == .unlocked }
    var vaultExists: Bool { VaultStore.exists(at: directory) }
    var totalSize: Int64 { items.reduce(0) { $0 + $1.size } }

    /// Méthode d'authentification disponible (libellé + symbole).
    var biometry: (name: String, systemImage: String) {
        let context = LAContext()
        _ = context.canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: nil)
        switch context.biometryType {
        case .faceID: return ("Face ID", "faceid")
        case .touchID: return ("Touch ID", "touchid")
        case .opticID: return ("Optic ID", "opticid")
        default: return ("le code de l'appareil", "lock.fill")
        }
    }

    // MARK: Verrouillage

    @discardableResult
    func unlock() async -> Bool {
        if state == .unlocked { return true }
        guard state != .unlocking else { return false }
        state = .unlocking

        let context = LAContext()
        context.localizedCancelTitle = "Annuler"
        var policyError: NSError?
        guard context.canEvaluatePolicy(.deviceOwnerAuthentication, error: &policyError) else {
            state = .unavailable("Le Vault nécessite un code sur l'appareil. Activez-le dans Réglages › Face ID et code.")
            return false
        }
        do {
            try await authenticate(context, reason: "Déverrouiller AERO Vault")
        } catch {
            state = .locked
            if (error as? LAError)?.code != .userCancel, (error as? LAError)?.code != .appCancel {
                errorMessage = error.localizedDescription
            }
            return false
        }

        do {
            let key: SymmetricKey
            if let existing = try VaultKeychain.readKey(context: context) {
                key = existing
            } else if vaultExists {
                state = .keyLost
                return false
            } else {
                key = try VaultKeychain.createKey(context: context)
            }
            let store = VaultStore(directory: directory, key: key)
            try await store.prepare()
            self.store = store
            items = try await store.items().sorted { $0.addedAt > $1.addedAt }
            state = .unlocked
            touch()
            startAutoLockTimer()
            return true
        } catch VaultError.wrongKey {
            state = .keyLost
        } catch VaultKeyError.cancelled {
            state = .locked
        } catch {
            state = .locked
            errorMessage = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
        }
        return false
    }

    /// Évaluation LocalAuthentication avec rappel (évite de transférer le LAContext entre acteurs).
    private func authenticate(_ context: LAContext, reason: String) async throws {
        try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<Void, Error>) in
            context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason: reason) { @Sendable success, error in
                if success { continuation.resume() } else {
                    continuation.resume(throwing: error ?? LAError(.authenticationFailed))
                }
            }
        }
    }

    func lock() {
        timerTask?.cancel()
        timerTask = nil
        store = nil
        items = []
        wipePreviews()
        if state == .unlocked || state == .unlocking { state = .locked }
    }

    /// Signale une activité (repousse le verrouillage automatique).
    func touch() { lastActivity = Date() }

    private func startAutoLockTimer() {
        timerTask?.cancel()
        timerTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(15))
                guard let self, self.state == .unlocked, self.autoLockMinutes > 0 else { continue }
                if Date().timeIntervalSince(self.lastActivity) > Double(self.autoLockMinutes * 60) {
                    self.lock()
                }
            }
        }
    }

    // MARK: Contenu

    /// Chiffre des éléments dans le coffre ; supprime ensuite les originaux si demandé.
    func add(_ urls: [URL], removeOriginals: Bool) async {
        guard let store, !urls.isEmpty else { return }
        isBusy = true
        defer { isBusy = false; touch() }
        var failures: [String] = []
        var removedAny = false
        for url in urls {
            let scoped = LocationBookmarks.startAccess(url)
            defer { if scoped { LocationBookmarks.stopAccess(url) } }
            do {
                try await store.add(url)
                if removeOriginals {
                    // Uniquement après un chiffrement réussi.
                    try FileSystemService().delete(url)
                    removedAny = true
                }
            } catch {
                failures.append("\(url.lastPathComponent) : \((error as? LocalizedError)?.errorDescription ?? error.localizedDescription)")
            }
        }
        items = ((try? await store.items()) ?? items).sorted { $0.addedAt > $1.addedAt }
        if removedAny { onOriginalsRemoved?() }
        if !failures.isEmpty { errorMessage = "Certains éléments n'ont pas été ajoutés :\n" + failures.joined(separator: "\n") }
    }

    /// Depuis l'explorateur : déverrouille si besoin, puis déplace (chiffre + supprime l'original).
    func moveIntoVault(_ urls: [URL]) async {
        guard await unlock() else { return }
        await add(urls, removeOriginals: true)
    }

    /// Déchiffre temporairement pour l'aperçu (effacé au verrouillage).
    func previewURL(for item: VaultItem) async -> URL? {
        guard let store else { return nil }
        touch()
        do {
            wipePreviews()
            try FileManager.default.createDirectory(at: previewDirectory, withIntermediateDirectories: true,
                                                    attributes: [.protectionKey: FileProtectionType.complete])
            return try await store.decrypt(item, into: previewDirectory)
        } catch {
            errorMessage = error.localizedDescription
            return nil
        }
    }

    /// Exporte une copie déchiffrée hors du coffre (l'élément reste dans le coffre).
    func export(_ item: VaultItem, to folder: URL) async -> URL? {
        guard let store else { return nil }
        isBusy = true
        defer { isBusy = false; touch() }
        do {
            return try await store.decrypt(item, into: folder)
        } catch {
            errorMessage = error.localizedDescription
            return nil
        }
    }

    func rename(_ item: VaultItem, to name: String) async {
        guard let store else { return }
        touch()
        do {
            let renamed = try await store.rename(item, to: name)
            if let index = items.firstIndex(where: { $0.id == item.id }) { items[index] = renamed }
        } catch {
            errorMessage = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
        }
    }

    func delete(_ item: VaultItem) async {
        guard let store else { return }
        touch()
        do {
            try await store.remove(item)
            items.removeAll { $0.id == item.id }
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    /// Après perte de clé : efface définitivement le coffre illisible.
    func resetVault() {
        lock()
        do {
            try VaultStore.destroy(at: directory)
            VaultKeychain.deleteKey()
            state = .locked
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func wipePreviews() {
        try? FileManager.default.removeItem(at: previewDirectory)
    }
}
