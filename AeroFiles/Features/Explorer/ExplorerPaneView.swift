import SwiftUI
import QuickLook
import AeroKit

/// Panneau d'exploration réutilisable : onglet de l'explorateur ou moitié du double panneau.
struct ExplorerPaneView: View {
    @Environment(AppModel.self) private var model
    @Environment(VaultModel.self) private var vault
    @Bindable var pane: PaneModel
    /// Panneau actif (source) dans le double panneau.
    var isActive = false
    /// Affiche la barre d'actions de sélection (désactivée dans le double panneau, qui a la sienne).
    var showsSelectionBar = true

    @State private var previewURL: URL?
    @State private var renaming: FileItem?
    @State private var renameText = ""
    @State private var showNewFolder = false
    @State private var newFolderName = ""
    @State private var pendingDeletion: [FileItem] = []
    @State private var propertiesItem: FileItem?
    @State private var showFilters = false

    var body: some View {
        VStack(spacing: 8) {
            PaneHeaderView(pane: pane, onNewFolder: { newFolderName = ""; showNewFolder = true },
                           onFilters: { showFilters = true })
            content
                .aeroPanel(highlighted: isActive)
                .dropDestination(for: URL.self) { urls, _ in
                    drop(urls, into: pane.history.current)
                }
            if showsSelectionBar, pane.isSelecting {
                SelectionActionBar(pane: pane, onDelete: { pendingDeletion = pane.selectedItems })
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.snappy, value: pane.isSelecting)
        .filePresenter($previewURL, in: pane.items.filter { !$0.isDirectory }.map(\.url))
        .alert("Renommer", isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })) {
            TextField("Nom", text: $renameText)
                .textInputAutocapitalization(.never)
            Button("Annuler", role: .cancel) {}
            Button("Renommer") { commitRename() }
        }
        .alert("Nouveau dossier", isPresented: $showNewFolder) {
            TextField("Nom du dossier", text: $newFolderName)
            Button("Annuler", role: .cancel) {}
            Button("Créer") { perform { try pane.createFolder(named: newFolderName) } }
        }
        .confirmationDialog(
            deletionTitle,
            isPresented: Binding(get: { !pendingDeletion.isEmpty }, set: { if !$0 { pendingDeletion = [] } }),
            titleVisibility: .visible
        ) {
            Button("Supprimer", role: .destructive) {
                model.delete(pendingDeletion.map(\.url))
                pane.endSelection()
                pendingDeletion = []
            }
        } message: {
            Text(deletionMessage)
        }
        .sheet(item: $propertiesItem) { item in
            PropertiesView(item: item)
        }
        .sheet(isPresented: $showFilters) {
            FilterSheet(filter: $pane.filter)
                .presentationDetents([.medium, .large])
        }
    }

    // MARK: Contenu

    @ViewBuilder
    private var content: some View {
        if let error = pane.errorMessage {
            ContentUnavailableView {
                Label("Accès impossible", systemImage: "lock.trianglebadge.exclamationmark")
            } description: {
                Text(error)
            } actions: {
                Button("Réessayer") { pane.reload() }.buttonStyle(.glass)
            }
        } else if pane.items.isEmpty, pane.filter.isEmpty, pane.location.kind == .appDocuments,
                  pane.history.current.standardizedFileURL == pane.history.root {
            ContentUnavailableView {
                Label("Ajoutez vos dossiers", systemImage: "folder.badge.plus")
            } description: {
                Text("iOS ne permet à aucune app de parcourir tout l'iPhone. Choisissez les dossiers à gérer : Sur mon iPhone, Téléchargements, iCloud Drive, clé USB… Ce dossier-ci est celui d'AERO Files, visible aussi dans l'app Fichiers.")
            } actions: {
                Button("Ajouter un dossier", systemImage: "plus") { model.showFolderPicker = true }
                    .buttonStyle(.glassProminent)
            }
        } else if pane.items.isEmpty {
            ContentUnavailableView(
                pane.filter.isEmpty ? "Dossier vide" : "Aucun résultat",
                systemImage: pane.filter.isEmpty ? "folder" : "line.3.horizontal.decrease.circle",
                description: Text(pane.filter.isEmpty ? "Glissez des fichiers ici ou collez-les depuis AERO." : "Modifiez les filtres.")
            )
        } else {
            switch pane.viewMode {
            case .list: listView
            case .grid: gridView
            }
        }
    }

    private var listView: some View {
        List(pane.items) { item in
            FileRowView(item: item, isSelecting: pane.isSelecting, isSelected: pane.selection.contains(item.url))
                .contentShape(.rect)
                .onTapGesture { activate(item) }
                .contextMenu { contextMenu(for: item) }
                .swipeActions(edge: .trailing) {
                    Button("Supprimer", systemImage: "trash", role: .destructive) { pendingDeletion = [item] }
                    Button("Renommer", systemImage: "pencil") { startRename(item) }.tint(Aero.turquoise)
                }
                .draggable(item.url)
                .modifier(FolderDropTarget(item: item) { urls in drop(urls, into: item.url) })
                .listRowBackground(Color.clear)
                .listRowSeparatorTint(.white.opacity(0.12))
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .refreshable { pane.reload() }
    }

    private var gridView: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: 12)], spacing: 16) {
                ForEach(pane.items) { item in
                    FileGridCell(item: item, isSelecting: pane.isSelecting, isSelected: pane.selection.contains(item.url))
                        .onTapGesture { activate(item) }
                        .contextMenu { contextMenu(for: item) }
                        .draggable(item.url)
                        .modifier(FolderDropTarget(item: item) { urls in drop(urls, into: item.url) })
                }
            }
            .padding(12)
        }
        .refreshable { pane.reload() }
    }

    // MARK: Actions

    private func activate(_ item: FileItem) {
        if pane.isSelecting {
            pane.toggleSelection(item)
        } else if item.isDirectory {
            pane.open(item)
        } else {
            previewURL = item.url
        }
    }

    @ViewBuilder
    private func contextMenu(for item: FileItem) -> some View {
        if item.isDirectory {
            Button("Ouvrir", systemImage: "folder") { pane.open(item) }
            Button("Ouvrir dans un nouvel onglet", systemImage: "plus.square.on.square") {
                model.newTab()
                model.selectedExplorerTab?.navigate(to: item.url)
            }
        } else {
            Button("Aperçu", systemImage: "eye") { previewURL = item.url }
        }
        Divider()
        Button("Copier", systemImage: "doc.on.doc") { model.copyToClipboard([item.url], cut: false) }
        Button("Couper", systemImage: "scissors") { model.copyToClipboard([item.url], cut: true) }
        Button("Dupliquer", systemImage: "plus.square.on.square") { model.duplicate([item.url]) }
        Button("Renommer", systemImage: "pencil") { startRename(item) }
        Divider()
        Button("Compresser", systemImage: "archivebox") { model.compress([item.url], in: pane.history.current) }
        if ArchiveService.isSupportedArchive(item.url) {
            Button("Voir le contenu", systemImage: "list.bullet.rectangle") { previewURL = item.url }
            Button("Extraire ici", systemImage: "archivebox.fill") { model.extract(item.url) }
        }
        let isFavorite = model.isFavorite(item.url)
        Button(isFavorite ? "Retirer des favoris" : "Ajouter aux favoris", systemImage: isFavorite ? "star.slash" : "star") {
            model.toggleFavorite(item, in: pane.location)
        }
        Button("Ajouter à la Drop Zone", systemImage: "tray.and.arrow.down") { model.addToDropZone([item.url]) }
        Button("Déplacer dans le Vault", systemImage: "lock.shield") {
            Task { await vault.moveIntoVault([item.url]) }
        }
        Divider()
        ShareLink(item: item.url) { Label("Partager", systemImage: "square.and.arrow.up") }
        Button("Propriétés", systemImage: "info.circle") { propertiesItem = item }
        Button("Sélectionner", systemImage: "checkmark.circle") {
            pane.isSelecting = true
            pane.selection.insert(item.url)
        }
        Divider()
        Button("Supprimer", systemImage: "trash", role: .destructive) { pendingDeletion = [item] }
    }

    private func startRename(_ item: FileItem) {
        renameText = item.name
        renaming = item
    }

    private func commitRename() {
        guard let item = renaming else { return }
        perform { try pane.rename(item, to: renameText) }
    }

    private func perform(_ action: () throws -> Void) {
        do { try action() } catch {
            model.alertMessage = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
        }
    }

    private func drop(_ urls: [URL], into folder: URL) -> Bool {
        let sources = urls.filter { $0.deletingLastPathComponent().standardizedFileURL != folder.standardizedFileURL }
        guard !sources.isEmpty else { return false }
        model.operations.enqueue(FileOperationRequest(kind: .copy, sources: sources, destination: folder))
        return true
    }

    private var deletionTitle: String {
        pendingDeletion.count == 1 ? "Supprimer « \(pendingDeletion[0].name) » ?" : "Supprimer \(pendingDeletion.count) éléments ?"
    }

    private var deletionMessage: String {
        let size = pendingDeletion.compactMap(\.size).reduce(0, +)
        let names = pendingDeletion.prefix(5).map(\.name).joined(separator: ", ")
        let more = pendingDeletion.count > 5 ? " et \(pendingDeletion.count - 5) autre(s)" : ""
        return "\(names)\(more)\nTaille : \(ByteFormatting.string(size)) • Emplacement : \(pane.title)\nCette action est définitive."
    }
}

/// Permet de déposer des fichiers directement sur un dossier.
private struct FolderDropTarget: ViewModifier {
    let item: FileItem
    let onDrop: ([URL]) -> Bool
    @State private var isTargeted = false

    func body(content: Content) -> some View {
        if item.isDirectory {
            content
                .dropDestination(for: URL.self) { urls, _ in onDrop(urls) } isTargeted: { isTargeted = $0 }
                .background(isTargeted ? Aero.lime.opacity(0.25) : .clear, in: .rect(cornerRadius: 10))
        } else {
            content
        }
    }
}
