import SwiftUI
import AeroKit

/// Barre d'en-tête vitrée : retour/avance/parent, fil d'Ariane cliquable, menu d'affichage.
struct PaneHeaderView: View {
    @Environment(AppModel.self) private var model
    @Bindable var pane: PaneModel
    var onNewFolder: () -> Void
    var onFilters: () -> Void
    @State private var showDropZone = false

    var body: some View {
        GlassEffectContainer(spacing: 6) {
            HStack(spacing: 6) {
                navButton("chevron.left", label: "Précédent", enabled: pane.history.canGoBack) { pane.goBack() }
                navButton("chevron.right", label: "Suivant", enabled: pane.history.canGoForward) { pane.goForward() }

                breadcrumb
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 10).padding(.vertical, 8)
                    .glassEffect(.regular, in: .capsule)

                if model.clipboard != nil {
                    Button {
                        model.paste(into: pane.history.current)
                    } label: {
                        Image(systemName: "doc.on.clipboard.fill").padding(10)
                    }
                    .buttonStyle(.glassProminent)
                    .tint(Aero.emerald)
                    .accessibilityLabel("Coller ici")
                }

                if !model.dropZone.isEmpty {
                    Button { showDropZone = true } label: {
                        Image(systemName: "tray.full.fill").padding(10)
                            .overlay(alignment: .topTrailing) {
                                Text("\(model.dropZone.count)").font(.caption2.bold())
                                    .padding(3).background(Aero.lime, in: .circle).foregroundStyle(.black)
                            }
                    }
                    .buttonStyle(.glass)
                    .accessibilityLabel("Drop Zone, \(model.dropZone.count) élément(s)")
                }

                optionsMenu
            }
        }
        .foregroundStyle(.white)
        .sheet(isPresented: $showDropZone) {
            DropZoneView(destination: pane.history.current)
                .presentationDetents([.medium, .large])
        }
    }

    private func navButton(_ symbol: String, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol).font(.body.weight(.semibold)).frame(width: 34, height: 34)
        }
        .buttonStyle(.glass)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }

    private var breadcrumb: some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 4) {
                    ForEach(Array(pane.breadcrumb.enumerated()), id: \.element.id) { index, segment in
                        if index > 0 {
                            Image(systemName: "chevron.compact.right").font(.caption).foregroundStyle(.secondary)
                        }
                        Button(segment.title) { pane.navigate(to: segment.url) }
                            .font(.subheadline.weight(index == pane.breadcrumb.count - 1 ? .semibold : .regular))
                            .lineLimit(1)
                            .id(segment.id)
                    }
                }
            }
            .onChange(of: pane.history.current, initial: true) {
                if let last = pane.breadcrumb.last { proxy.scrollTo(last.id, anchor: .trailing) }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel("Chemin")
    }

    private var optionsMenu: some View {
        Menu {
            Picker("Affichage", selection: $pane.viewMode) {
                ForEach(ExplorerViewMode.allCases) { mode in
                    Label(mode.title, systemImage: mode.systemImage).tag(mode)
                }
            }
            Menu("Trier par", systemImage: "arrow.up.arrow.down") {
                Picker("Champ", selection: $pane.sort.field) {
                    ForEach(SortField.allCases) { Text($0.title).tag($0) }
                }
                Toggle("Ordre croissant", isOn: $pane.sort.ascending)
                Toggle("Dossiers en premier", isOn: $pane.sort.foldersFirst)
            }
            Button("Filtres…", systemImage: "line.3.horizontal.decrease.circle") { onFilters() }
            Divider()
            Button("Nouveau dossier", systemImage: "folder.badge.plus") { onNewFolder() }
            Button(pane.isSelecting ? "Terminer la sélection" : "Sélectionner", systemImage: "checkmark.circle") {
                if pane.isSelecting { pane.endSelection() } else { pane.isSelecting = true }
            }
            Menu("Sélectionner par critère", systemImage: "wand.and.stars") {
                Button("Tout") { pane.isSelecting = true; pane.selectAll() }
                ForEach(FileCategory.allCases) { category in
                    Button(category.title) { pane.select { $0.category == category } }
                }
                Button("Fichiers de plus de 100 Mo") { pane.select { ($0.size ?? 0) > 100_000_000 } }
            }
            Divider()
            Toggle("Afficher les fichiers cachés", isOn: $pane.filter.includeHidden)
        } label: {
            Image(systemName: "ellipsis").font(.body.weight(.semibold)).frame(width: 34, height: 34)
        }
        .buttonStyle(.glass)
        .accessibilityLabel("Options d'affichage")
        .onChange(of: pane.filter.includeHidden) { pane.reload() }
    }
}
