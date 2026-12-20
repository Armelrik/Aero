import SwiftUI
import AeroKit

enum CleaningDestination: Hashable { case map, history }

/// Nettoyage guidé : gros fichiers, doublons exacts, fichiers anciens.
/// Rien n'est supprimé sans confirmation explicite listant chaque élément (§6 Garde-fous).
struct CleaningView: View {
    @Environment(AppModel.self) private var model
    @State private var selected: Set<URL> = []
    @State private var largeThreshold: Int64 = 50_000_000
    @State private var showConfirmation = false

    private var largeFiles: [FileItem] {
        (model.storageReport?.largestFiles ?? []).filter { ($0.size ?? 0) >= largeThreshold }
    }

    /// Pour chaque groupe de doublons, on propose de supprimer toutes les copies sauf la première.
    private var duplicateCopies: [FileItem] {
        model.duplicateGroups.flatMap { $0.files.dropFirst() }
    }

    private var oldFiles: [FileItem] { model.storageReport?.oldFiles ?? [] }

    private var selectedItems: [FileItem] {
        let all = largeFiles + duplicateCopies + oldFiles
        var seen = Set<URL>()
        return all.filter { selected.contains($0.url) && seen.insert($0.url).inserted }
    }

    private var selectedBytes: Int64 { selectedItems.compactMap(\.size).reduce(0, +) }

    var body: some View {
        NavigationStack {
            List {
                Section { summary }
                    .listRowBackground(Color.clear)

                Section {
                    NavigationLink(value: CleaningDestination.map) {
                        Label("Carte du stockage", systemImage: "square.grid.3x3.square")
                    }
                    NavigationLink(value: CleaningDestination.history) {
                        Label {
                            Text(model.totalFreedBytes > 0
                                 ? "Historique • \(ByteFormatting.string(model.totalFreedBytes)) libérés"
                                 : "Historique des nettoyages")
                        } icon: { Image(systemName: "clock.arrow.circlepath") }
                    }
                }
                .listRowBackground(Color.white.opacity(0.06))

                section("Gros fichiers", systemImage: "externaldrive.fill.badge.exclamationmark", items: largeFiles,
                        extra: AnyView(thresholdPicker))
                section("Doublons exacts (copies)", systemImage: "doc.on.doc.fill", items: duplicateCopies)
                section("Fichiers non modifiés depuis 1 an", systemImage: "clock.arrow.circlepath", items: oldFiles)

                Section {
                    Label("AERO n'analyse que les emplacements que vous avez autorisés. Les caches des autres apps (WhatsApp, Safari…) ne sont pas accessibles sur iOS.",
                          systemImage: "info.circle")
                        .font(.footnote).foregroundStyle(.secondary)
                }
                .listRowBackground(Color.clear)
            }
            .listStyle(.insetGrouped)
            .aeroScreen()
            .navigationTitle("Nettoyage")
            .navigationDestination(for: CleaningDestination.self) { destination in
                switch destination {
                case .map: StorageMapView()
                case .history: HistoryView()
                }
            }
            .toolbar { ToolbarItem(placement: .topBarTrailing) { OperationsToolbarButton() } }
            .refreshable { await model.scan() }
            .safeAreaInset(edge: .bottom) {
                if !selected.isEmpty {
                    Button { showConfirmation = true } label: {
                        Label("Libérer \(ByteFormatting.string(selectedBytes))", systemImage: "sparkles")
                    }
                    .buttonStyle(AeroPrimaryButtonStyle())
                    .padding()
                }
            }
            .confirmationDialog("Supprimer \(selectedItems.count) élément(s) ?", isPresented: $showConfirmation,
                                titleVisibility: .visible) {
                Button("Supprimer définitivement \(ByteFormatting.string(selectedBytes))", role: .destructive) {
                    model.delete(selectedItems.map(\.url), fromCleaning: true, bytes: selectedBytes)
                    selected.removeAll()
                }
            } message: {
                Text(selectedItems.prefix(8).map { "• \($0.name) — \(ByteFormatting.string($0.size ?? 0)) — \($0.url.deletingLastPathComponent().lastPathComponent)" }
                    .joined(separator: "\n") + (selectedItems.count > 8 ? "\n… et \(selectedItems.count - 8) autre(s)" : ""))
            }
        }
    }

    private var summary: some View {
        VStack(spacing: 10) {
            Image(systemName: model.isScanning ? "magnifyingglass" : "checkmark.seal.fill")
                .font(.system(size: 54))
                .foregroundStyle(Aero.primaryGradient)
                .symbolEffect(.bounce, value: model.isScanning)
            Text(model.isScanning ? "Analyse en cours…" : "Analyse terminée").font(.title3.bold())
            let reclaimable = model.duplicateGroups.reduce(Int64(0)) { $0 + $1.reclaimableBytes }
            Text("\(ByteFormatting.string(reclaimable)) récupérables en supprimant les doublons")
                .font(.subheadline).foregroundStyle(.secondary)
        }
        .foregroundStyle(.white)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
    }

    private var thresholdPicker: some View {
        Picker("Seuil", selection: $largeThreshold) {
            Text("> 10 Mo").tag(Int64(10_000_000))
            Text("> 50 Mo").tag(Int64(50_000_000))
            Text("> 100 Mo").tag(Int64(100_000_000))
            Text("> 1 Go").tag(Int64(1_000_000_000))
        }
        .pickerStyle(.segmented)
    }

    private func section(_ title: String, systemImage: String, items: [FileItem], extra: AnyView? = nil) -> some View {
        Section {
            if let extra { extra }
            if items.isEmpty {
                Text("Aucun élément").foregroundStyle(.secondary)
            }
            ForEach(items) { item in
                Button {
                    if selected.contains(item.url) { selected.remove(item.url) } else { selected.insert(item.url) }
                } label: {
                    FileRowView(item: item, isSelecting: true, isSelected: selected.contains(item.url))
                }
                .buttonStyle(.plain)
            }
        } header: {
            Label("\(title) • \(ByteFormatting.string(items.compactMap(\.size).reduce(0, +)))", systemImage: systemImage)
        }
        .listRowBackground(Color.white.opacity(0.06))
    }
}
