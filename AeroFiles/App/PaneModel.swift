import SwiftUI
import AeroKit

enum ExplorerViewMode: String, CaseIterable, Identifiable {
    case list, grid
    var id: String { rawValue }
    var title: String { self == .list ? "Liste" : "Grille" }
    var systemImage: String { self == .list ? "list.bullet" : "square.grid.2x2" }
}

/// État d'un onglet ou d'un panneau : emplacement, historique, tri, vue, sélection (§4).
@MainActor
@Observable
final class PaneModel: Identifiable {
    let id = UUID()
    private(set) var location: SavedLocation
    private(set) var history: NavigationHistory
    private(set) var items: [FileItem] = []
    private(set) var errorMessage: String?
    private(set) var isLoading = false

    var sort = SortOptions() { didSet { applyTransforms() } }
    var filter = FileFilter() { didSet { applyTransforms() } }
    var viewMode: ExplorerViewMode = .list
    var isSelecting = false
    var selection: Set<URL> = []

    private var rawItems: [FileItem] = []
    private let fileSystem = FileSystemService()

    init(location: SavedLocation, rootURL: URL) {
        self.location = location
        self.history = NavigationHistory(root: rootURL)
        reload()
    }

    var title: String {
        history.current.standardizedFileURL == history.root ? location.name : history.current.lastPathComponent
    }

    var breadcrumb: [BreadcrumbSegment] { history.breadcrumb(rootTitle: location.name) }

    // MARK: Navigation

    func open(_ item: FileItem) {
        guard item.isDirectory else { return }
        navigate(to: item.url)
    }

    func navigate(to url: URL) {
        history.navigate(to: url)
        endSelection()
        reload()
    }

    func goBack() { history.goBack(); endSelection(); reload() }
    func goForward() { history.goForward(); endSelection(); reload() }
    func goUp() { history.goUp(); endSelection(); reload() }

    func reset(location: SavedLocation, rootURL: URL) {
        self.location = location
        history.reset(root: rootURL)
        endSelection()
        reload()
    }

    // MARK: Contenu

    func reload() {
        isLoading = true
        defer { isLoading = false }
        do {
            rawItems = try fileSystem.contents(of: history.current, includeHidden: filter.includeHidden)
            errorMessage = nil
        } catch {
            rawItems = []
            errorMessage = "Impossible d'ouvrir ce dossier. \(error.localizedDescription)"
        }
        applyTransforms()
        selection.formIntersection(Set(items.map(\.url)))
    }

    private func applyTransforms() {
        items = sort.sorted(rawItems.filter(filter.matches))
    }

    // MARK: Sélection

    func toggleSelection(_ item: FileItem) {
        if selection.contains(item.url) { selection.remove(item.url) } else { selection.insert(item.url) }
    }

    func selectAll() { selection = Set(items.map(\.url)) }

    /// Sélection par critères (ex. tous les PDF, tous les fichiers > 100 Mo).
    func select(where predicate: (FileItem) -> Bool) {
        isSelecting = true
        selection = Set(items.filter(predicate).map(\.url))
    }

    func endSelection() {
        isSelecting = false
        selection.removeAll()
    }

    var selectedItems: [FileItem] { items.filter { selection.contains($0.url) } }

    // MARK: Actions directes

    func createFolder(named name: String) throws {
        try fileSystem.createFolder(named: name, in: history.current)
        reload()
    }

    func rename(_ item: FileItem, to newName: String) throws {
        try fileSystem.rename(item.url, to: newName)
        reload()
    }
}
