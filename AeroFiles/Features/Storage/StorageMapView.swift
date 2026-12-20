import SwiftUI
import AeroKit

/// Treemap interactive proportionnelle à la taille des éléments analysés (§6).
/// Toucher un dossier pour y descendre, le fil d'Ariane pour remonter.
struct StorageMapView: View {
    @Environment(AppModel.self) private var model
    @State private var locationID: SavedLocation.ID?
    @State private var tree: SizeNode?
    @State private var currentURL: URL?
    @State private var isLoading = false
    @State private var openURL: URL?

    /// Nombre maximal de tuiles ; le reste est regroupé en « Autres éléments ».
    private let maxTiles = 60

    private var location: SavedLocation? {
        model.locations.first { $0.id == locationID } ?? model.locations.first
    }

    private var currentNode: SizeNode? {
        guard let tree else { return nil }
        return currentURL.flatMap { tree.node(at: $0) } ?? tree
    }

    var body: some View {
        VStack(spacing: 12) {
            header
            if isLoading {
                ProgressView("Calcul des tailles…").tint(.white).frame(maxHeight: .infinity)
            } else if let node = currentNode, node.size > 0 {
                TreemapCanvas(node: node, maxTiles: maxTiles) { child in
                    if child.isDirectory { withAnimation(.snappy) { currentURL = child.url } } else { openURL = child.url }
                }
                .aeroPanel(cornerRadius: 18)
                legend(for: node)
            } else {
                ContentUnavailableView("Rien à afficher", systemImage: "square.grid.3x3",
                                       description: Text("Cet emplacement est vide ou inaccessible."))
            }
        }
        .padding()
        .aeroScreen()
        .navigationTitle("Carte du stockage")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Menu {
                    Picker("Emplacement", selection: $locationID) {
                        ForEach(model.locations) { Label($0.name, systemImage: $0.systemImage).tag(Optional($0.id)) }
                    }
                } label: {
                    Image(systemName: "externaldrive")
                }
                .accessibilityLabel("Choisir l'emplacement")
            }
        }
        .task(id: location?.id) { await load() }
        .filePresenter($openURL, in: currentNode?.children.filter { !$0.isDirectory }.map(\.url) ?? [])
    }

    private var header: some View {
        let segments = breadcrumb
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 4) {
                ForEach(Array(segments.enumerated()), id: \.element.url) { index, segment in
                    if index > 0 { Image(systemName: "chevron.compact.right").foregroundStyle(.secondary) }
                    Button(segment.name) { withAnimation(.snappy) { currentURL = segment.url } }
                        .font(.subheadline.weight(index == segments.count - 1 ? .semibold : .regular))
                }
                Spacer(minLength: 12)
                if let node = currentNode {
                    Text(ByteFormatting.string(node.size)).font(.subheadline.monospacedDigit()).foregroundStyle(.secondary)
                }
            }
            .foregroundStyle(.white)
            .padding(.horizontal, 12).padding(.vertical, 8)
        }
        .glassEffect(.regular, in: .capsule)
    }

    private var breadcrumb: [(name: String, url: URL)] {
        guard let tree else { return [] }
        var result = [(name: location?.name ?? tree.name, url: tree.url)]
        guard let current = currentURL?.standardizedFileURL, current != tree.url.standardizedFileURL else { return result }
        let rootCount = tree.url.standardizedFileURL.pathComponents.count
        var url = tree.url
        for component in current.pathComponents.dropFirst(rootCount) {
            url.appendPathComponent(component, isDirectory: true)
            result.append((component, url))
        }
        return result
    }

    private func legend(for node: SizeNode) -> some View {
        ScrollView {
            VStack(spacing: 6) {
                ForEach(node.children.prefix(8)) { child in
                    HStack(spacing: 10) {
                        RoundedRectangle(cornerRadius: 3).fill(TreemapCanvas.color(for: child)).frame(width: 12, height: 12)
                        Text(child.name).lineLimit(1)
                        Spacer()
                        Text(Double(child.size) / Double(max(node.size, 1)), format: .percent.precision(.fractionLength(0)))
                            .foregroundStyle(.secondary)
                        Text(ByteFormatting.string(child.size)).monospacedDigit().frame(width: 80, alignment: .trailing)
                    }
                    .font(.footnote)
                    .foregroundStyle(.white)
                }
            }
        }
        .frame(maxHeight: 180)
    }

    private func load() async {
        guard let location, let root = try? model.url(for: location) else { return }
        isLoading = true
        let name = location.name
        tree = await Task.detached(priority: .userInitiated) { SizeNode.build(at: root, name: name) }.value
        currentURL = nil
        isLoading = false
    }
}

/// Dessin de la treemap pour un nœud.
private struct TreemapCanvas: View {
    let node: SizeNode
    let maxTiles: Int
    var onSelect: (SizeNode) -> Void

    private static let otherID = URL(fileURLWithPath: "/__aero_autres__")

    var body: some View {
        GeometryReader { proxy in
            let tiles = tiles
            let rects = Treemap.layout(tiles.map { Treemap.Input(id: $0.url, value: Double($0.size)) },
                                       in: CGRect(origin: .zero, size: proxy.size))
            ZStack(alignment: .topLeading) {
                ForEach(tiles) { tile in
                    if let rect = rects[tile.url] {
                        tileView(tile, rect: rect)
                    }
                }
            }
        }
        .padding(4)
    }

    private var tiles: [SizeNode] {
        let children = node.children.filter { $0.size > 0 }
        guard children.count > maxTiles else { return children }
        let rest = children.dropFirst(maxTiles - 1)
        let other = SizeNode(url: Self.otherID, name: "\(rest.count) autres éléments", isDirectory: false,
                             size: rest.reduce(0) { $0 + $1.size }, fileCount: rest.reduce(0) { $0 + $1.fileCount })
        return Array(children.prefix(maxTiles - 1)) + [other]
    }

    private func tileView(_ tile: SizeNode, rect: CGRect) -> some View {
        let inset = rect.insetBy(dx: 1.5, dy: 1.5)
        return RoundedRectangle(cornerRadius: min(8, inset.width / 4, inset.height / 4), style: .continuous)
            .fill(LinearGradient(colors: [Self.color(for: tile), Self.color(for: tile).opacity(0.7)],
                                 startPoint: .top, endPoint: .bottom))
            .overlay(alignment: .topLeading) {
                if inset.width > 60, inset.height > 34 {
                    VStack(alignment: .leading, spacing: 1) {
                        HStack(spacing: 4) {
                            if tile.isDirectory { Image(systemName: "folder.fill") }
                            Text(tile.name).lineLimit(1)
                        }
                        .font(.caption.weight(.semibold))
                        Text(ByteFormatting.string(tile.size)).font(.caption2.monospacedDigit()).opacity(0.85)
                    }
                    .foregroundStyle(.white)
                    .padding(6)
                }
            }
            .frame(width: max(0, inset.width), height: max(0, inset.height))
            .offset(x: inset.minX, y: inset.minY)
            .onTapGesture { if tile.url != Self.otherID { onSelect(tile) } }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(tile.isDirectory ? "Dossier" : "Fichier") \(tile.name), \(ByteFormatting.string(tile.size))")
            .accessibilityAddTraits(.isButton)
    }

    static func color(for node: SizeNode) -> Color {
        if node.url == otherID { return Color(white: 0.45) }
        if node.isDirectory {
            // Teinte stable par nom, dans la gamme vert/turquoise Aero.
            let seed = node.name.unicodeScalars.reduce(0) { ($0 &* 31 &+ Int($1.value)) % 1_000 }
            let hue = 0.36 + Double(seed % 100) / 100 * 0.16
            return Color(hue: hue, saturation: 0.65, brightness: 0.62)
        }
        return Aero.color(for: node.category ?? .others)
    }
}
