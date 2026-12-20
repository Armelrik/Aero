import SwiftUI
import AeroKit

/// Regroupement transversal des fichiers par type (§5).
struct CategoriesView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 10) {
                    if let report = model.storageReport {
                        ForEach(report.sortedCategories) { stats in
                            NavigationLink {
                                CategoryFilesView(category: stats.category, files: report.files(in: stats.category))
                            } label: {
                                CategoryRow(stats: stats)
                            }
                            .buttonStyle(.plain)
                        }
                        Text("Basé sur l'analyse de \(report.scannedRoots.count) emplacement(s) autorisé(s), \(report.scannedAt.formatted(.relative(presentation: .named))).")
                            .font(.caption).foregroundStyle(.secondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    } else {
                        ProgressView("Analyse des emplacements…").tint(.white).padding(.top, 80)
                    }
                }
                .padding()
            }
            .aeroScreen()
            .navigationTitle("Catégories")
            .refreshable { await model.scan() }
        }
    }
}

private struct CategoryRow: View {
    let stats: CategoryStats

    var body: some View {
        HStack(spacing: 14) {
            CategoryBadge(category: stats.category)
            VStack(alignment: .leading, spacing: 2) {
                Text(stats.category.title).font(.headline)
                Text("\(stats.fileCount) \(stats.fileCount > 1 ? "fichiers" : "fichier") • \(ByteFormatting.string(stats.totalBytes))")
                    .font(.subheadline.monospacedDigit()).foregroundStyle(.secondary)
            }
            Spacer()
            Image(systemName: "chevron.right").foregroundStyle(.secondary)
        }
        .foregroundStyle(.white)
        .padding(14)
        .aeroGlass(cornerRadius: 18, tint: Aero.color(for: stats.category), interactive: true)
        .accessibilityElement(children: .combine)
    }
}

/// Fichiers d'une catégorie, triés par taille, avec aperçu et partage.
struct CategoryFilesView: View {
    let category: FileCategory
    let files: [FileItem]
    @State private var previewURL: URL?
    @State private var query = ""

    private var visible: [FileItem] {
        let sorted = files.sorted { ($0.size ?? 0) > ($1.size ?? 0) }
        guard !query.isEmpty else { return sorted }
        return sorted.filter { $0.name.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        List(visible) { item in
            Button { previewURL = item.url } label: { FileRowView(item: item) }
                .contextMenu {
                    ShareLink(item: item.url) { Label("Partager", systemImage: "square.and.arrow.up") }
                }
                .listRowBackground(Color.clear)
        }
        .listStyle(.plain)
        .aeroScreen()
        .overlay {
            if visible.isEmpty { ContentUnavailableView.search(text: query) }
        }
        .navigationTitle(category.title)
        .searchable(text: $query, prompt: "Rechercher dans \(category.title)")
        .filePresenter($previewURL, in: visible.map(\.url))
    }
}
