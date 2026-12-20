import SwiftUI
import UniformTypeIdentifiers
import AeroKit

/// Accueil : tableau de bord du stockage, catégories, analyse rapide, emplacements (§2).
struct HomeView: View {
    @Environment(AppModel.self) private var model
    @State private var showDropZone = false

    private let columns = [GridItem(.adaptive(minimum: 100), spacing: 12)]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 18) {
                    storageCard
                    categoryGrid
                    quickAnalysisCard
                    toolsRow
                    FavoritesSection()
                    locationsSection
                }
                .padding()
            }
            .aeroScreen()
            .navigationTitle("Accueil")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) { OperationsToolbarButton() }
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink { SettingsView() } label: { Image(systemName: "gearshape") }
                        .accessibilityLabel("Réglages")
                }
            }
            .refreshable { await model.scan() }
            .sheet(isPresented: $showDropZone) {
                DropZoneView(destination: model.selectedExplorerTab?.history.current)
                    .presentationDetents([.medium, .large])
            }
        }
    }

    // MARK: Stockage

    private var storageCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Label(UIDevice.current.userInterfaceIdiom == .pad ? "Stockage iPad" : "Stockage iPhone",
                  systemImage: UIDevice.current.userInterfaceIdiom == .pad ? "ipad" : "iphone")
                .font(.headline)

            if let device = model.deviceStorage {
                HStack(spacing: 20) {
                    StorageRing(fraction: device.usedFraction)
                        .frame(width: 110, height: 110)
                    VStack(alignment: .leading, spacing: 10) {
                        legend(color: Aero.turquoise, value: device.usedBytes, label: "Utilisé")
                        legend(color: Aero.lime, value: device.availableBytes, label: "Disponible")
                        Text("Total \(ByteFormatting.string(device.totalBytes))")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
            } else {
                Text("iOS n'expose pas la capacité de l'appareil pour le moment.")
                    .font(.subheadline).foregroundStyle(.secondary)
            }

            // Distinction honnête des périmètres (§6 Garde-fous).
            if let report = model.storageReport {
                Divider().overlay(.white.opacity(0.2))
                Label {
                    Text("Analysé par AERO : \(ByteFormatting.string(report.totalBytes)) dans \(report.scannedRoots.count) emplacement(s) autorisé(s)")
                } icon: {
                    Image(systemName: "checkmark.shield.fill").foregroundStyle(Aero.lime)
                }
                .font(.footnote)
            }
        }
        .foregroundStyle(.white)
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .aeroGlass()
    }

    private func legend(color: Color, value: Int64, label: String) -> some View {
        HStack(spacing: 8) {
            Circle().fill(color).frame(width: 10, height: 10)
            VStack(alignment: .leading, spacing: 0) {
                Text(ByteFormatting.string(value)).font(.headline.monospacedDigit())
                Text(label).font(.caption).foregroundStyle(.secondary)
            }
        }
        .accessibilityElement(children: .combine)
    }

    // MARK: Catégories

    private var categoryGrid: some View {
        LazyVGrid(columns: columns, spacing: 12) {
            ForEach(FileCategory.allCases) { category in
                let stats = model.storageReport?.categories[category]
                Button {
                    model.selectedTab = .categories
                } label: {
                    VStack(spacing: 8) {
                        CategoryBadge(category: category, size: 40)
                        Text(category.title).font(.footnote.weight(.semibold)).lineLimit(1)
                        Text(ByteFormatting.string(stats?.totalBytes ?? 0))
                            .font(.caption2.monospacedDigit()).foregroundStyle(.secondary)
                    }
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity, minHeight: 104)
                    .aeroGlass(cornerRadius: 18, tint: Aero.color(for: category), interactive: true)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(category.title), \(ByteFormatting.string(stats?.totalBytes ?? 0))")
            }
        }
    }

    // MARK: Analyse rapide

    private var quickAnalysisCard: some View {
        Button {
            model.selectedTab = .cleaning
        } label: {
            HStack(spacing: 14) {
                Image(systemName: "sparkles")
                    .font(.title2)
                    .foregroundStyle(Aero.lime)
                    .symbolEffect(.pulse, isActive: model.isScanning)
                VStack(alignment: .leading, spacing: 2) {
                    Text("Nettoyage intelligent").font(.headline)
                    Text(reclaimableText).font(.subheadline).foregroundStyle(.secondary)
                }
                Spacer()
                Image(systemName: "chevron.right").foregroundStyle(.secondary)
            }
            .foregroundStyle(.white)
            .padding(16)
            .aeroGlass(tint: Aero.lime, interactive: true)
        }
        .buttonStyle(.plain)
    }

    private var reclaimableText: String {
        if model.isScanning { return "Analyse en cours…" }
        let duplicates = model.duplicateGroups.reduce(Int64(0)) { $0 + $1.reclaimableBytes }
        guard duplicates > 0 else { return "Trouvez les fichiers volumineux et les doublons" }
        return "\(ByteFormatting.string(duplicates)) de doublons libérables"
    }

    // MARK: Outils

    private var toolsRow: some View {
        GlassEffectContainer(spacing: 10) {
            HStack(spacing: 10) {
                NavigationLink { StorageMapView() } label: {
                    toolLabel("Carte", systemImage: "square.grid.3x3.square")
                }
                Button { showDropZone = true } label: {
                    toolLabel(model.dropZone.isEmpty ? "Drop Zone" : "Drop Zone (\(model.dropZone.count))",
                              systemImage: model.dropZone.isEmpty ? "tray" : "tray.full.fill")
                }
                NavigationLink { HistoryView() } label: {
                    toolLabel("Historique", systemImage: "clock.arrow.circlepath")
                }
                NavigationLink { VaultView() } label: {
                    toolLabel("Vault", systemImage: "lock.shield.fill")
                }
            }
            .buttonStyle(.glass)
        }
    }

    private func toolLabel(_ title: String, systemImage: String) -> some View {
        VStack(spacing: 4) {
            Image(systemName: systemImage).font(.title3)
            Text(title).font(.caption).lineLimit(1)
        }
        .foregroundStyle(.white)
        .frame(maxWidth: .infinity, minHeight: 52)
    }

    // MARK: Emplacements

    private var locationsSection: some View {
        VStack(spacing: 10) {
            AeroSectionHeader(title: "Emplacements", systemImage: "externaldrive.fill")
            ForEach(model.locations) { location in
                Button {
                    if let url = try? model.url(for: location) {
                        model.openInNewTab(location: location, url: url)
                    }
                } label: {
                    HStack {
                        Image(systemName: location.systemImage).frame(width: 28)
                        VStack(alignment: .leading) {
                            Text(location.name)
                            if let error = model.errorMessage(for: location) {
                                Text(error).font(.caption).foregroundStyle(.orange)
                            }
                        }
                        Spacer()
                        Image(systemName: "chevron.right").foregroundStyle(.secondary)
                    }
                    .foregroundStyle(.white)
                    .padding(14)
                    .aeroGlass(cornerRadius: 16, interactive: true)
                }
                .buttonStyle(.plain)
                .contextMenu {
                    if location.kind == .userPicked {
                        Button("Retirer l'emplacement", systemImage: "minus.circle", role: .destructive) {
                            model.removeLocation(location)
                        }
                    }
                }
            }
            Button {
                model.showFolderPicker = true
            } label: {
                Label("Ajouter un dossier (iCloud Drive, clé USB, fournisseur…)", systemImage: "plus")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.glass)
            Text("iOS ne laisse aucune app parcourir tout l'iPhone : ajoutez ici les dossiers à gérer (Sur mon iPhone, Téléchargements, iCloud Drive, clé USB…). AERO Files s'en souvient.")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
