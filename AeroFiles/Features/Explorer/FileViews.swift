import SwiftUI
import AeroKit

/// Ligne de liste : icône, nom, détails (taille • date ou nombre d'éléments).
struct FileRowView: View {
    let item: FileItem
    var isSelecting = false
    var isSelected = false
    @State private var childCount: Int?

    var body: some View {
        HStack(spacing: 12) {
            if isSelecting {
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .font(.title3)
                    .foregroundStyle(isSelected ? Aero.lime : .secondary)
                    .contentTransition(.symbolEffect(.replace))
            }
            FileIconView(item: item, size: 36)
            VStack(alignment: .leading, spacing: 2) {
                Text(item.name).font(.body).lineLimit(1).truncationMode(.middle)
                Text(subtitle).font(.caption).foregroundStyle(.secondary).lineLimit(1)
            }
            Spacer(minLength: 0)
            if item.isDirectory, !isSelecting {
                Image(systemName: "chevron.right").font(.caption.weight(.semibold)).foregroundStyle(.tertiary)
            }
        }
        .foregroundStyle(.white)
        .padding(.vertical, 2)
        .task(id: item.url) {
            if item.isDirectory { childCount = FileSystemService().childCount(of: item.url) }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
        .accessibilityHint(item.isDirectory ? "Ouvre le dossier" : "Affiche l'aperçu")
    }

    private var subtitle: String {
        if item.isDirectory {
            guard let childCount else { return "Dossier" }
            return childCount == 1 ? "1 élément" : "\(childCount) éléments"
        }
        var parts: [String] = []
        if let size = item.size { parts.append(ByteFormatting.string(size)) }
        if let date = item.modificationDate { parts.append(date.formatted(date: .abbreviated, time: .shortened)) }
        return parts.joined(separator: " • ")
    }
}

/// Cellule de grille.
struct FileGridCell: View {
    let item: FileItem
    var isSelecting = false
    var isSelected = false

    var body: some View {
        VStack(spacing: 6) {
            FileIconView(item: item, size: 54)
                .overlay(alignment: .topTrailing) {
                    if isSelecting {
                        Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                            .foregroundStyle(isSelected ? Aero.lime : .white)
                            .background(Circle().fill(.black.opacity(0.4)))
                            .offset(x: 6, y: -6)
                    }
                }
            Text(item.name)
                .font(.caption)
                .lineLimit(2)
                .multilineTextAlignment(.center)
                .truncationMode(.middle)
            if let size = item.size {
                Text(ByteFormatting.string(size)).font(.caption2).foregroundStyle(.secondary)
            }
        }
        .foregroundStyle(.white)
        .frame(maxWidth: .infinity)
        .padding(8)
        .background(isSelected ? Aero.emerald.opacity(0.35) : .clear, in: .rect(cornerRadius: 14))
        .contentShape(.rect)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

/// Barre d'actions groupées en mode sélection.
struct SelectionActionBar: View {
    @Environment(AppModel.self) private var model
    @Environment(VaultModel.self) private var vault
    let pane: PaneModel
    var onDelete: () -> Void

    var body: some View {
        let urls = Array(pane.selection)
        GlassEffectContainer(spacing: 10) {
            HStack(spacing: 10) {
                Text("\(pane.selection.count) sélectionné(s)").font(.footnote.weight(.semibold))
                Spacer()
                action("doc.on.doc", "Copier") { model.copyToClipboard(urls, cut: false); pane.endSelection() }
                action("scissors", "Couper") { model.copyToClipboard(urls, cut: true); pane.endSelection() }
                Menu {
                    Button("Dupliquer", systemImage: "plus.square.on.square") { model.duplicate(urls); pane.endSelection() }
                    Button("Compresser en ZIP", systemImage: "archivebox") {
                        model.compress(urls, in: pane.history.current)
                        pane.endSelection()
                    }
                    Button("Ajouter à la Drop Zone", systemImage: "tray.and.arrow.down") {
                        model.addToDropZone(urls)
                        pane.endSelection()
                    }
                    Button("Déplacer dans le Vault", systemImage: "lock.shield") {
                        pane.endSelection()
                        Task { await vault.moveIntoVault(urls) }
                    }
                    if urls.count > 1, urls.allSatisfy({ $0.pathExtension.lowercased() == "pdf" }) {
                        Button("Fusionner les PDF", systemImage: "doc.on.doc.fill") { mergePDFs() }
                    }
                } label: {
                    Image(systemName: "ellipsis").frame(width: 30, height: 30)
                }
                .buttonStyle(.glass)
                .disabled(pane.selection.isEmpty)
                .accessibilityLabel("Plus d'actions")
                ShareLink(items: urls) {
                    Image(systemName: "square.and.arrow.up").frame(width: 30, height: 30)
                }
                .buttonStyle(.glass)
                .disabled(urls.isEmpty)
                .accessibilityLabel("Partager")
                action("trash", "Supprimer", role: .destructive) { onDelete() }
                Button("OK") { pane.endSelection() }.buttonStyle(.glassProminent)
            }
            .padding(10)
        }
        .foregroundStyle(.white)
    }

    /// Fusion dans l'ordre d'affichage du panneau.
    private func mergePDFs() {
        let ordered = pane.selectedItems.map(\.url)
        do {
            let output = try PDFTools.merge(ordered, into: pane.history.current)
            pane.endSelection()
            pane.reload()
            model.alertMessage = "PDF fusionnés dans « \(output.lastPathComponent) »."
        } catch {
            model.alertMessage = error.localizedDescription
        }
    }

    private func action(_ symbol: String, _ label: String, role: ButtonRole? = nil, perform: @escaping () -> Void) -> some View {
        Button(role: role, action: perform) {
            Image(systemName: symbol).frame(width: 30, height: 30)
        }
        .buttonStyle(.glass)
        .disabled(pane.selection.isEmpty)
        .accessibilityLabel(label)
    }
}
