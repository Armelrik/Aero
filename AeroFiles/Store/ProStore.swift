import StoreKit
import SwiftUI

/// Modèle hybride : gratuit + AERO Pro par abonnement (mensuel/annuel) OU achat à vie.
/// Identifiants à créer dans App Store Connect (et dans un fichier .storekit pour les tests).
@MainActor
@Observable
final class ProStore {
    enum ProductID {
        static let monthly = "com.aerofiles.pro.monthly"
        static let yearly = "com.aerofiles.pro.yearly"
        static let lifetime = "com.aerofiles.pro.lifetime"
        static let all = [monthly, yearly, lifetime]
    }

    /// Fonctions réservées à Pro (proposition, à ajuster).
    enum Feature: String, CaseIterable {
        case cleaning = "Nettoyage avancé et doublons"
        case cloud = "Connecteurs cloud et NAS"
        case vault = "AERO Vault"
        case intelligence = "AERO Intelligence"
        case workspaces = "Workspaces et sessions"
    }

    private(set) var products: [Product] = []
    private(set) var isPro = false
    private(set) var lastError: String?
    private var updatesTask: Task<Void, Never>?

    func start() async {
        updatesTask?.cancel()
        updatesTask = Task { [weak self] in
            for await update in Transaction.updates {
                if case .verified(let transaction) = update { await transaction.finish() }
                await self?.refreshEntitlements()
            }
        }
        do {
            products = try await Product.products(for: ProductID.all)
                .sorted { $0.price < $1.price }
        } catch {
            lastError = error.localizedDescription
        }
        await refreshEntitlements()
    }

    func purchase(_ product: Product) async {
        do {
            switch try await product.purchase() {
            case .success(.verified(let transaction)):
                await transaction.finish()
                await refreshEntitlements()
            case .success(.unverified), .pending, .userCancelled:
                break
            @unknown default:
                break
            }
        } catch {
            lastError = error.localizedDescription
        }
    }

    func restore() async {
        try? await AppStore.sync()
        await refreshEntitlements()
    }

    private func refreshEntitlements() async {
        var active = false
        for await entitlement in Transaction.currentEntitlements {
            if case .verified(let transaction) = entitlement,
               ProductID.all.contains(transaction.productID),
               transaction.revocationDate == nil {
                active = true
            }
        }
        isPro = active
    }
}
