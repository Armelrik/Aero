import SwiftUI
import UniformTypeIdentifiers
import AeroKit

/// Explorateur multi-onglets : chaque onglet conserve son emplacement et son état (§4).
struct ExplorerTabsView: View {
    @Environment(AppModel.self) private var model
    @State private var showFolderPicker = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 10) {
                tabStrip
                if let pane = model.selectedExplorerTab {
                    ExplorerPaneView(pane: pane)
                        .id(pane.id)
                } else {
                    ContentUnavailableView("Aucun onglet", systemImage: "folder")
                }
            }
            .padding(.horizontal, 10)
            .aeroScreen()
            .navigationTitle("Explorateur")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) { locationMenu }
                ToolbarItem(placement: .topBarTrailing) { OperationsToolbarButton() }
            }
            .fileImporter(isPresented: $showFolderPicker, allowedContentTypes: [.folder]) { result in
                if case .success(let url) = result { model.addPickedFolder(url) }
            }
        }
    }

    private var tabStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            GlassEffectContainer(spacing: 8) {
                HStack(spacing: 8) {
                    ForEach(model.explorerTabs) { tab in
                        let isSelected = tab.id == model.selectedExplorerTab?.id
                        HStack(spacing: 6) {
                            Image(systemName: "folder.fill").foregroundStyle(isSelected ? Aero.lime : .secondary)
                            Text(tab.title).lineLimit(1)
                            if model.explorerTabs.count > 1 {
                                Button {
                                    model.closeTab(tab)
                                } label: {
                                    Image(systemName: "xmark").font(.caption2.bold())
                                }
                                .accessibilityLabel("Fermer l'onglet \(tab.title)")
                            }
                        }
                        .font(.subheadline.weight(isSelected ? .semibold : .regular))
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .glassEffect(isSelected ? .regular.tint(Aero.emerald.opacity(0.5)).interactive() : .regular.interactive(),
                                     in: .capsule)
                        .onTapGesture { model.selectedExplorerTabID = tab.id }
                        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
                    }
                    Button { model.newTab() } label: { Image(systemName: "plus").padding(8) }
                        .buttonStyle(.glass)
                        .accessibilityLabel("Nouvel onglet")
                }
                .foregroundStyle(.white)
            }
            .padding(.vertical, 4)
        }
    }

    private var locationMenu: some View {
        Menu {
            ForEach(model.locations) { location in
                Button(location.name, systemImage: location.systemImage) {
                    if let pane = model.selectedExplorerTab { model.switchLocation(of: pane, to: location) }
                }
            }
            if !model.favorites.filter(\.isDirectory).isEmpty {
                Section("Favoris") {
                    ForEach(model.favorites.filter(\.isDirectory)) { favorite in
                        Button(favorite.name, systemImage: "star.fill") { model.openFavoriteFolder(favorite) }
                    }
                }
            }
            Divider()
            Button("Ajouter un dossier…", systemImage: "folder.badge.plus") { showFolderPicker = true }
        } label: {
            Image(systemName: "externaldrive")
        }
        .accessibilityLabel("Emplacements")
    }
}
