import SwiftUI
import AeroKit

/// AERO Drop Zone : on y rassemble des éléments depuis plusieurs dossiers,
/// puis on les copie ou déplace en une fois (§9).
struct DropZoneView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    /// Dossier de destination proposé (dossier courant de l'onglet actif).
    var destination: URL?
    @State private var isTargeted = false

    var body: some View {
        NavigationStack {
            List {
                if model.dropZone.isEmpty {
                    ContentUnavailableView("Drop Zone vide", systemImage: "tray",
                                           description: Text("Ajoutez des éléments avec « Ajouter à la Drop Zone » ou glissez-les ici."))
                }
                ForEach(model.dropZone, id: \.self) { url in
                    HStack {
                        if let item = try? FileItem(url: url) {
                            FileRowView(item: item)
                        } else {
                            Label(url.lastPathComponent, systemImage: "questionmark.folder")
                        }
                    }
                    .swipeActions {
                        Button("Retirer", systemImage: "minus.circle", role: .destructive) { model.removeFromDropZone(url) }
                    }
                }
            }
            .dropDestination(for: URL.self) { urls, _ in
                model.addToDropZone(urls)
                return true
            } isTargeted: { isTargeted = $0 }
            .overlay {
                if isTargeted {
                    RoundedRectangle(cornerRadius: 20).strokeBorder(Aero.lime, style: StrokeStyle(lineWidth: 3, dash: [8]))
                        .padding(8).allowsHitTesting(false)
                }
            }
            .navigationTitle("Drop Zone")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Fermer") { dismiss() } }
                ToolbarItem(placement: .destructiveAction) {
                    Button("Vider") { model.clearDropZone() }.disabled(model.dropZone.isEmpty)
                }
            }
            .safeAreaInset(edge: .bottom) {
                if let destination, !model.dropZone.isEmpty {
                    VStack(spacing: 8) {
                        Text("Vers « \(destination.lastPathComponent) »").font(.footnote).foregroundStyle(.secondary)
                        HStack {
                            Button { model.releaseDropZone(into: destination, move: false); dismiss() } label: {
                                Label("Copier ici", systemImage: "doc.on.doc").frame(maxWidth: .infinity)
                            }
                            .buttonStyle(.glassProminent)
                            Button { model.releaseDropZone(into: destination, move: true); dismiss() } label: {
                                Label("Déplacer ici", systemImage: "arrow.right.doc.on.clipboard").frame(maxWidth: .infinity)
                            }
                            .buttonStyle(.glass)
                        }
                    }
                    .padding()
                }
            }
        }
    }
}
