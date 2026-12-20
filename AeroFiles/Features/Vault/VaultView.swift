import SwiftUI
import QuickLook
import UniformTypeIdentifiers
import AeroKit

/// AERO Vault : espace privé chiffré, protégé par Face ID / Touch ID / code (§9).
struct VaultView: View {
    @Environment(VaultModel.self) private var vault
    @Environment(AppModel.self) private var model
    @Environment(\.scenePhase) private var scenePhase

    @State private var previewURL: URL?
    @State private var showImporter = false
    @State private var pendingImport: [URL] = []
    @State private var pendingExport: (item: VaultItem, folder: URL)?
    @State private var pendingDeletion: VaultItem?
    @State private var renaming: VaultItem?
    @State private var renameText = ""
    @State private var confirmReset = false

    var body: some View {
        Group {
            switch vault.state {
            case .unlocked: unlockedContent
            case .keyLost: keyLostContent
            case .unavailable(let message): lockScreen(message: message)
            case .locked, .unlocking: lockScreen(message: nil)
            }
        }
        .aeroScreen()
        .navigationTitle("AERO Vault")
        .toolbar { if vault.isUnlocked { unlockedToolbar } }
        // Masque le contenu dans le sélecteur d'apps et pendant les interruptions.
        .overlay {
            if vault.isUnlocked, scenePhase != .active {
                ZStack {
                    Rectangle().fill(.ultraThickMaterial)
                    Image(systemName: "lock.shield.fill").font(.system(size: 60)).foregroundStyle(Aero.primaryGradient)
                }
                .ignoresSafeArea()
            }
        }
        .overlay {
            if vault.isBusy {
                ProgressView("Chiffrement…").padding(24).aeroGlass().tint(.white)
            }
        }
        .quickLookPreview($previewURL)
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.item, .folder],
                      allowsMultipleSelection: true) { result in
            if case .success(let urls) = result, !urls.isEmpty { pendingImport = urls }
        }
        .confirmationDialog("Ajouter \(pendingImport.count) élément(s) au Vault", isPresented: Binding(
            get: { !pendingImport.isEmpty }, set: { if !$0 { pendingImport = [] } }
        ), titleVisibility: .visible) {
            Button("Chiffrer et supprimer les originaux") { importPending(removeOriginals: true) }
            Button("Chiffrer une copie (garder les originaux)") { importPending(removeOriginals: false) }
        } message: {
            Text("Pour une vraie confidentialité, supprimez les originaux : sinon ils restent lisibles en dehors du coffre.")
        }
        .confirmationDialog("Exporter hors du Vault ?", isPresented: Binding(
            get: { pendingExport != nil }, set: { if !$0 { pendingExport = nil } }
        ), titleVisibility: .visible) {
            Button("Exporter une copie déchiffrée") { exportPending() }
        } message: {
            if let pendingExport {
                Text("« \(pendingExport.item.name) » sera copié en clair dans « \(pendingExport.folder.lastPathComponent) ». Cette copie ne sera plus chiffrée ni protégée par \(vault.biometry.name).")
            }
        }
        .confirmationDialog("Supprimer définitivement ?", isPresented: Binding(
            get: { pendingDeletion != nil }, set: { if !$0 { pendingDeletion = nil } }
        ), titleVisibility: .visible) {
            Button("Supprimer du Vault", role: .destructive) {
                if let item = pendingDeletion { Task { await vault.delete(item) } }
            }
        } message: {
            Text("« \(pendingDeletion?.name ?? "") » sera effacé du coffre. Cette action est irréversible.")
        }
        .alert("Renommer", isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })) {
            TextField("Nom", text: $renameText)
            Button("Annuler", role: .cancel) {}
            Button("Renommer") {
                if let item = renaming { Task { await vault.rename(item, to: renameText) } }
            }
        }
        .alert("AERO Vault", isPresented: Binding(get: { vault.errorMessage != nil },
                                                set: { if !$0 { vault.errorMessage = nil } })) {
            Button("OK", role: .cancel) {}
        } message: {
            Text(vault.errorMessage ?? "")
        }
    }

    // MARK: Verrouillé

    private func lockScreen(message: String?) -> some View {
        ScrollView {
            VStack(spacing: 22) {
                Image(systemName: "lock.shield.fill")
                    .font(.system(size: 64))
                    .foregroundStyle(Aero.primaryGradient)
                    .frame(width: 130, height: 130)
                    .glassEffect(.regular.tint(Aero.emerald.opacity(0.3)), in: .circle)
                    .symbolEffect(.bounce, value: vault.state)
                    .padding(.top, 30)

                VStack(spacing: 6) {
                    Text("AERO Vault").font(.largeTitle.bold())
                    Text(vault.vaultExists ? "Votre coffre est verrouillé." : "Un espace privé, chiffré sur votre appareil.")
                        .foregroundStyle(.secondary)
                }

                if let message {
                    Label(message, systemImage: "exclamationmark.triangle.fill")
                        .font(.subheadline).foregroundStyle(.orange)
                        .padding().aeroGlass(cornerRadius: 16)
                }

                Button {
                    Task { await vault.unlock() }
                } label: {
                    Label(vault.vaultExists ? "Déverrouiller avec \(vault.biometry.name)" : "Créer mon coffre avec \(vault.biometry.name)",
                          systemImage: vault.biometry.systemImage)
                }
                .buttonStyle(AeroPrimaryButtonStyle())
                .disabled(vault.state == .unlocking)

                VStack(alignment: .leading, spacing: 12) {
                    feature("lock.fill", "Chiffrement AES-256 de chaque fichier et de leurs noms, sur l'appareil.")
                    feature("faceid", "Clé gardée dans le trousseau, accessible seulement après \(vault.biometry.name).")
                    feature("timer", "Verrouillage automatique à la mise en arrière-plan et après inactivité.")
                    feature("exclamationmark.icloud", "Non sauvegardé dans iCloud : exportez ce que vous voulez conserver avant de changer d'appareil.")
                }
                .padding(18)
                .aeroGlass(cornerRadius: 20)
            }
            .foregroundStyle(.white)
            .padding()
        }
    }

    private func feature(_ symbol: String, _ text: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: symbol).foregroundStyle(Aero.lime).frame(width: 24)
            Text(text).font(.subheadline)
        }
    }

    // MARK: Clé perdue

    private var keyLostContent: some View {
        VStack(spacing: 18) {
            ContentUnavailableView {
                Label("Clé du coffre introuvable", systemImage: "key.slash")
            } description: {
                Text("Le coffre existe mais sa clé a été effacée par iOS (code de l'appareil supprimé ou données restaurées). Son contenu ne peut plus être déchiffré, par personne.")
            }
            Button("Réinitialiser le coffre", role: .destructive) { confirmReset = true }
                .buttonStyle(.glass)
        }
        .padding()
        .confirmationDialog("Effacer le coffre illisible ?", isPresented: $confirmReset, titleVisibility: .visible) {
            Button("Effacer et recréer", role: .destructive) { vault.resetVault() }
        }
    }

    // MARK: Déverrouillé

    private var unlockedContent: some View {
        List {
            Section {
                HStack {
                    Label("\(vault.items.count) élément(s) • \(ByteFormatting.string(vault.totalSize))", systemImage: "lock.shield.fill")
                    Spacer()
                    Text(vault.autoLockMinutes == 0 ? "Verrou : arrière-plan" : "Verrou : \(vault.autoLockMinutes) min")
                        .font(.caption).foregroundStyle(.secondary)
                }
                .foregroundStyle(.white)
            }
            .listRowBackground(Color.white.opacity(0.06))

            if vault.items.isEmpty {
                ContentUnavailableView("Coffre vide", systemImage: "tray",
                                       description: Text("Ajoutez des fichiers avec + ou depuis l'explorateur (« Déplacer dans le Vault »)."))
                    .listRowBackground(Color.clear)
            }

            ForEach(vault.items) { item in
                Button {
                    Task { previewURL = await vault.previewURL(for: item) }
                } label: {
                    FileRowView(item: displayItem(item))
                }
                .buttonStyle(.plain)
                .listRowBackground(Color.clear)
                .contextMenu { contextMenu(for: item) }
                .swipeActions {
                    Button("Supprimer", systemImage: "trash", role: .destructive) { pendingDeletion = item }
                }
            }
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .simultaneousGesture(TapGesture().onEnded { vault.touch() })
    }

    @ViewBuilder
    private func contextMenu(for item: VaultItem) -> some View {
        Button("Aperçu", systemImage: "eye") { Task { previewURL = await vault.previewURL(for: item) } }
        Button("Renommer", systemImage: "pencil") { renameText = item.name; renaming = item }
        Menu("Exporter vers…", systemImage: "square.and.arrow.up.on.square") {
            if let current = model.selectedExplorerTab?.history.current {
                Button("Dossier ouvert : \(current.lastPathComponent)", systemImage: "folder") {
                    pendingExport = (item, current)
                }
            }
            ForEach(model.locations) { location in
                Button(location.name, systemImage: location.systemImage) {
                    if let url = try? model.url(for: location) { pendingExport = (item, url) }
                }
            }
        }
        Divider()
        Button("Supprimer", systemImage: "trash", role: .destructive) { pendingDeletion = item }
    }

    @ToolbarContentBuilder
    private var unlockedToolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            Menu {
                Picker("Verrouillage automatique", selection: Binding(
                    get: { vault.autoLockMinutes }, set: { vault.autoLockMinutes = $0 }
                )) {
                    Text("À la mise en arrière-plan").tag(0)
                    Text("Après 1 min d'inactivité").tag(1)
                    Text("Après 5 min").tag(5)
                    Text("Après 15 min").tag(15)
                }
            } label: {
                Image(systemName: "timer")
            }
            .accessibilityLabel("Verrouillage automatique")
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button { showImporter = true } label: { Image(systemName: "plus") }
                .accessibilityLabel("Ajouter au Vault")
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button { vault.lock() } label: { Image(systemName: "lock.fill") }
                .accessibilityLabel("Verrouiller")
        }
    }

    // MARK: Actions

    /// Adaptation à FileRowView (icône, taille, date d'ajout).
    private func displayItem(_ item: VaultItem) -> FileItem {
        FileItem(url: URL(fileURLWithPath: "/AeroVault").appendingPathComponent(item.name),
                 name: item.name, isDirectory: false, size: item.size, modificationDate: item.addedAt)
    }

    private func importPending(removeOriginals: Bool) {
        let urls = pendingImport
        pendingImport = []
        Task { await vault.add(urls, removeOriginals: removeOriginals) }
    }

    private func exportPending() {
        guard let export = pendingExport else { return }
        pendingExport = nil
        Task {
            if let url = await vault.export(export.item, to: export.folder) {
                model.reloadAllPanes()
                model.alertMessage = "Copie déchiffrée exportée : « \(url.lastPathComponent) »."
            }
        }
    }
}
