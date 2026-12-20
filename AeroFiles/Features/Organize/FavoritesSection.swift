import SwiftUI
import AeroKit

/// Favoris de l'accueil : dossiers ouverts dans un onglet, fichiers ouverts directement.
struct FavoritesSection: View {
    @Environment(AppModel.self) private var model
    @State private var openURL: URL?

    var body: some View {
        if !model.favorites.isEmpty {
            VStack(spacing: 10) {
                AeroSectionHeader(title: "Favoris", systemImage: "star.fill")
                ScrollView(.horizontal, showsIndicators: false) {
                    GlassEffectContainer(spacing: 10) {
                        HStack(spacing: 10) {
                            ForEach(model.favorites) { favorite in
                                Button {
                                    open(favorite)
                                } label: {
                                    Label(favorite.name, systemImage: favorite.isDirectory ? "folder.fill" : "doc.fill")
                                        .lineLimit(1)
                                        .padding(.horizontal, 6).padding(.vertical, 4)
                                }
                                .buttonStyle(.glass)
                                .contextMenu {
                                    Button("Retirer des favoris", systemImage: "star.slash", role: .destructive) {
                                        model.removeFavorite(favorite)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            .filePresenter($openURL, in: [])
        }
    }

    private func open(_ favorite: Favorite) {
        if favorite.isDirectory {
            model.openFavoriteFolder(favorite)
        } else if let url = try? model.resolve(favorite) {
            openURL = url
        } else {
            model.alertMessage = "« \(favorite.name) » est introuvable ou son autorisation a été révoquée."
        }
    }
}
