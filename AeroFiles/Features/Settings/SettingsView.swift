import SwiftUI
import StoreKit
import AeroKit

struct SettingsView: View {
    @Environment(ProStore.self) private var store
    @Environment(AppModel.self) private var model

    var body: some View {
        Form {
            Section {
                HStack {
                    Image(systemName: store.isPro ? "checkmark.seal.fill" : "sparkles")
                        .font(.title).foregroundStyle(Aero.primaryGradient)
                    VStack(alignment: .leading) {
                        Text("AERO Pro").font(.headline)
                        Text(store.isPro ? "Merci ! Toutes les fonctions sont débloquées." : "Abonnement ou achat unique, au choix.")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
                if !store.isPro {
                    ForEach(ProStore.Feature.allCases, id: \.self) { feature in
                        Label(feature.rawValue, systemImage: "checkmark").font(.subheadline)
                    }
                    ForEach(store.products, id: \.id) { product in
                        Button {
                            Task { await store.purchase(product) }
                        } label: {
                            HStack {
                                Text(product.displayName)
                                Spacer()
                                Text(product.displayPrice).bold()
                            }
                        }
                    }
                    if store.products.isEmpty {
                        Text("Offres indisponibles (produits non configurés dans App Store Connect).")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
                Button("Restaurer les achats") { Task { await store.restore() } }
                if !store.isPro {
                    // Mentions exigées par Apple pour les abonnements auto-renouvelables.
                    Text("Les abonnements se renouvellent automatiquement, sauf résiliation au moins 24 heures avant la fin de la période en cours. Le paiement est débité sur votre compte Apple. Gérez ou résiliez vos abonnements dans les réglages de votre compte Apple.")
                        .font(.caption2).foregroundStyle(.secondary)
                    HStack {
                        Link("Conditions d'utilisation", destination: AppLinks.terms)
                        Spacer()
                        Link("Confidentialité", destination: AppLinks.privacy)
                    }
                    .font(.caption)
                }
            }

            Section("Confidentialité") {
                Label("Analyse et indexation 100 % sur l'appareil. Aucun nom de fichier, chemin ou contenu n'est envoyé à un serveur.",
                      systemImage: "lock.shield")
                    .font(.footnote)
            }

            Section("AERO Vault") {
                NavigationLink { VaultView() } label: {
                    Label("Ouvrir le Vault", systemImage: "lock.shield.fill")
                }
            }

            Section("Activité") {
                NavigationLink { HistoryView() } label: {
                    Label("Historique AERO", systemImage: "clock.arrow.circlepath")
                }
            }

            Section("Emplacements autorisés") {
                ForEach(model.locations) { location in
                    Label(location.name, systemImage: location.systemImage)
                }
            }

            Section("À propos") {
                Link(destination: AppLinks.support) { Label("Assistance", systemImage: "questionmark.circle") }
                Link(destination: AppLinks.privacy) { Label("Politique de confidentialité", systemImage: "hand.raised") }
                Link(destination: AppLinks.terms) { Label("Conditions d'utilisation", systemImage: "doc.text") }
                LabeledContent("Éditeur", value: AppInfo.publisher)
                LabeledContent("Version", value: "\(AppInfo.version) (build \(AppInfo.build))")
            }
        }
        .navigationTitle("Réglages")
    }
}
