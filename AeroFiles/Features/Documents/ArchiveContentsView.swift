import SwiftUI
import AeroKit

/// Contenu d'une archive affiché AVANT extraction (§7).
struct ArchiveContentsView: View {
    let url: URL
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    @State private var entries: [ArchiveEntryInfo] = []
    @State private var error: String?
    @State private var isLoading = true

    private var files: [ArchiveEntryInfo] { entries.filter { !$0.isDirectory } }
    private var totalSize: Int64 { files.reduce(0) { $0 + $1.uncompressedSize } }

    var body: some View {
        NavigationStack {
            List {
                if let error {
                    ContentUnavailableView("Archive illisible", systemImage: "archivebox", description: Text(error))
                } else if isLoading {
                    ProgressView()
                } else {
                    Section {
                        LabeledContent("Fichiers", value: "\(files.count)")
                        LabeledContent("Taille décompressée", value: ByteFormatting.string(totalSize))
                    }
                    Section("Contenu") {
                        ForEach(entries) { entry in
                            HStack(spacing: 10) {
                                Image(systemName: entry.isDirectory ? "folder.fill" : FileCategory(fileExtension: (entry.name as NSString).pathExtension).systemImage)
                                    .foregroundStyle(entry.isDirectory ? .yellow : Aero.turquoise)
                                    .frame(width: 22)
                                Text(entry.name).lineLimit(1)
                                Spacer()
                                if !entry.isDirectory {
                                    Text(ByteFormatting.string(entry.uncompressedSize))
                                        .font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                                }
                            }
                            .padding(.leading, CGFloat(entry.depth) * 16)
                        }
                    }
                }
            }
            .navigationTitle(url.lastPathComponent)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Fermer") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Extraire ici") {
                        model.extract(url)
                        dismiss()
                    }
                    .disabled(error != nil || isLoading)
                }
            }
            .task {
                let url = url
                let result = await Task.detached(priority: .userInitiated) {
                    Result { try ArchiveService.entries(of: url) }
                }.value
                switch result {
                case .success(let list): entries = list
                case .failure(let failure): error = failure.localizedDescription
                }
                isLoading = false
            }
        }
    }
}
