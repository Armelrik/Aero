import SwiftUI
import AeroKit

/// Recherche globale par nom et extension, avec filtre de catégorie (§5).
struct SearchView: View {
    @Environment(AppModel.self) private var model
    @State private var query = ""
    @State private var category: FileCategory?
    @State private var previewURL: URL?
    @AppStorage("aero.recentSearches") private var recentStorage = ""

    private var recents: [String] { recentStorage.split(separator: "\n").map(String.init) }

    private var results: [FileItem] {
        guard let files = model.storageReport?.allFiles else { return [] }
        let filter = FileFilter(nameQuery: query, categories: category.map { [$0] } ?? [])
        guard !query.isEmpty || category != nil else { return [] }
        return SortOptions(field: .modified, ascending: false).sorted(files.filter(filter.matches))
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            ForEach(FileCategory.allCases) { cat in
                                Button {
                                    category = category == cat ? nil : cat
                                } label: {
                                    Label(cat.title, systemImage: cat.systemImage).font(.footnote)
                                }
                                .buttonStyle(.glass)
                                .tint(category == cat ? Aero.emerald : nil)
                                .accessibilityAddTraits(category == cat ? .isSelected : [])
                            }
                        }
                    }
                }
                .listRowBackground(Color.clear)

                if query.isEmpty, category == nil, !recents.isEmpty {
                    Section("Recherches récentes") {
                        ForEach(recents, id: \.self) { recent in
                            Button(recent, systemImage: "clock") { query = recent }
                        }
                    }
                } else {
                    ForEach(results) { item in
                        Button { previewURL = item.url } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                FileRowView(item: item)
                                Text(item.url.deletingLastPathComponent().lastPathComponent)
                                    .font(.caption2).foregroundStyle(.tertiary).padding(.leading, 48)
                            }
                        }
                        .listRowBackground(Color.clear)
                    }
                }
            }
            .listStyle(.plain)
            .aeroScreen()
            .navigationTitle("Rechercher")
            .searchable(text: $query, prompt: "Nom ou extension (ex. pdf)")
            .onSubmit(of: .search) { remember(query) }
            .overlay {
                if (!query.isEmpty || category != nil) && results.isEmpty {
                    ContentUnavailableView.search(text: query)
                }
            }
            .quickLookPreview($previewURL, in: results.map(\.url))
        }
    }

    private func remember(_ term: String) {
        let trimmed = term.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return }
        let updated = [trimmed] + recents.filter { $0 != trimmed }
        recentStorage = updated.prefix(10).joined(separator: "\n")
    }
}
