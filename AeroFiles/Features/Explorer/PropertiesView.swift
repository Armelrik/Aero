import SwiftUI
import AeroKit

/// Propriétés : nom, extension, taille, dates, emplacement (§4).
struct PropertiesView: View {
    let item: FileItem
    @Environment(\.dismiss) private var dismiss
    @State private var folderSize: Int64?

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    HStack(spacing: 14) {
                        FileIconView(item: item, size: 56)
                        VStack(alignment: .leading) {
                            Text(item.name).font(.headline)
                            Text(item.isDirectory ? "Dossier" : (item.category?.title ?? "Fichier"))
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                Section("Informations") {
                    if !item.fileExtension.isEmpty { LabeledContent("Extension", value: item.fileExtension.uppercased()) }
                    LabeledContent("Taille") {
                        if let size = item.size ?? folderSize {
                            Text(ByteFormatting.string(size))
                        } else {
                            ProgressView()
                        }
                    }
                    if let created = item.creationDate {
                        LabeledContent("Créé le", value: created.formatted(date: .long, time: .shortened))
                    }
                    if let modified = item.modificationDate {
                        LabeledContent("Modifié le", value: modified.formatted(date: .long, time: .shortened))
                    }
                }
                Section("Emplacement") {
                    Text(item.url.deletingLastPathComponent().path)
                        .font(.footnote.monospaced())
                        .textSelection(.enabled)
                }
            }
            .navigationTitle("Propriétés")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button("OK") { dismiss() } }
            }
            .task {
                guard item.isDirectory else { return }
                let url = item.url
                folderSize = await Task.detached(priority: .utility) {
                    FileOperationEngine.allocatedSize(of: url)
                }.value
            }
        }
    }
}

/// Filtres combinables : nom, catégories, taille minimale, date de modification.
struct FilterSheet: View {
    @Binding var filter: FileFilter
    @Environment(\.dismiss) private var dismiss

    private let sizeOptions: [(String, Int64?)] = [
        ("Toutes tailles", nil), ("> 1 Mo", 1_000_000), ("> 10 Mo", 10_000_000),
        ("> 100 Mo", 100_000_000), ("> 1 Go", 1_000_000_000)
    ]

    var body: some View {
        NavigationStack {
            Form {
                Section("Nom") {
                    TextField("Contient…", text: $filter.nameQuery)
                }
                Section("Types") {
                    ForEach(FileCategory.allCases) { category in
                        Toggle(isOn: Binding(
                            get: { filter.categories.contains(category) },
                            set: { isOn in
                                if isOn { filter.categories.insert(category) } else { filter.categories.remove(category) }
                            }
                        )) {
                            Label { Text(category.title) } icon: { CategoryBadge(category: category, size: 26) }
                        }
                    }
                }
                Section("Taille") {
                    Picker("Taille minimale", selection: $filter.minSize) {
                        ForEach(sizeOptions, id: \.0) { Text($0.0).tag($0.1) }
                    }
                }
                Section("Date") {
                    Toggle("Modifié après une date", isOn: Binding(
                        get: { filter.modifiedAfter != nil },
                        set: { filter.modifiedAfter = $0 ? Calendar.current.date(byAdding: .month, value: -1, to: .now) : nil }
                    ))
                    if let after = filter.modifiedAfter {
                        DatePicker("Après le", selection: Binding(get: { after }, set: { filter.modifiedAfter = $0 }),
                                   displayedComponents: .date)
                    }
                }
            }
            .navigationTitle("Filtres")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Réinitialiser") {
                        let hidden = filter.includeHidden
                        filter = FileFilter(includeHidden: hidden)
                    }
                }
                ToolbarItem(placement: .confirmationAction) { Button("OK") { dismiss() } }
            }
        }
    }
}
