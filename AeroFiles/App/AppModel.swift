import SwiftUI
import UIKit
import AeroKit

enum AppTab: Hashable {
    case home, explorer, dualPane, categories, cleaning, search
}

/// Presse-papiers interne AERO (copier/couper puis coller), limité aux fichiers gérés par l'app.
struct AeroClipboard: Equatable {
    enum Mode { case copy, cut }
    var urls: [URL]
    var mode: Mode
}

/// État global : emplacements autorisés, onglets, panneaux, analyse, opérations.
@MainActor
@Observable
final class AppModel {
    var selectedTab: AppTab = .home
    private(set) var locations: [SavedLocation] = []
    private(set) var locationErrors: [UUID: String] = [:]
    @ObservationIgnored private var resolvedURLs: [UUID: URL] = [:]

    var explorerTabs: [PaneModel] = []
    var selectedExplorerTabID: PaneModel.ID?
    var leftPane: PaneModel?
    var rightPane: PaneModel?

    var clipboard: AeroClipboard?
    /// AERO Drop Zone : zone temporaire de préparation de transferts.
    private(set) var dropZone: [URL] = []
    private(set) var favorites: [Favorite] = []
    /// AERO Timeline : historique des opérations effectuées dans AERO.
    private(set) var history: [OperationLogEntry] = []
    private let historyStore = OperationLogStore(fileURL: OperationLogStore.defaultFileURL())
    private let favoritesKey = "aero.favorites"
    @ObservationIgnored private var favoriteURLs: [UUID: URL] = [:]
    /// Message d'erreur présenté en alerte globale.
    var alertMessage: String?
    /// Sélecteur de dossiers iOS unique pour toute l'app (Accueil, Explorateur, écran vide).
    var showFolderPicker = false
    let operations = OperationCenter()
    let vault = VaultModel()

    private(set) var storageReport: StorageReport?
    private(set) var duplicateGroups: [DuplicateFinder.Group] = []
    private(set) var deviceStorage: DeviceStorage?
    private(set) var isScanning = false
    private var scanTask: Task<Void, Never>?

    private let defaultsKey = "aero.savedLocations"
    let appDocumentsURL: URL = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]

    init() {
        operations.onOperationFinished = { [weak self] record in
            self?.operationFinished(record)
        }
        vault.onOriginalsRemoved = { [weak self] in
            self?.reloadAllPanes()
            self?.scheduleRescan()
        }
    }

    // MARK: - Démarrage

    func bootstrap() async {
        loadLocations()
        loadFavorites()
        history = await historyStore.all()
        #if DEBUG
        DemoContent.seedIfNeeded(in: appDocumentsURL)
        #endif
        let home = locations[0]
        if explorerTabs.isEmpty {
            let tab = PaneModel(location: home, rootURL: appDocumentsURL)
            explorerTabs = [tab]
            selectedExplorerTabID = tab.id
            leftPane = PaneModel(location: home, rootURL: appDocumentsURL)
            rightPane = PaneModel(location: home, rootURL: appDocumentsURL)
        }
        deviceStorage = DeviceStorage.current()
        await scan()
    }

    // MARK: - Emplacements

    private func loadLocations() {
        var stored: [SavedLocation] = []
        if let data = UserDefaults.standard.data(forKey: defaultsKey),
           let decoded = try? JSONDecoder().decode([SavedLocation].self, from: data) {
            stored = decoded.filter { $0.kind == .userPicked }
        }
        let onDevice = SavedLocation(
            id: UUID(uuidString: "00000000-0000-0000-0000-000000000001")!,
            name: "Dossier AERO Files",
            kind: .appDocuments
        )
        locations = [onDevice] + stored
        resolvedURLs[onDevice.id] = appDocumentsURL
    }

    private func persistLocations() {
        let picked = locations.filter { $0.kind == .userPicked }
        if let data = try? JSONEncoder().encode(picked) {
            UserDefaults.standard.set(data, forKey: defaultsKey)
        }
    }

    /// Nom lisible d'un dossier choisi : la racine « Sur mon iPhone » s'appelle
    /// en interne « File Provider Storage ».
    static func displayName(forPicked url: URL) -> String {
        if url.lastPathComponent == "File Provider Storage" {
            return UIDevice.current.userInterfaceIdiom == .pad ? "Sur mon iPad" : "Sur mon iPhone"
        }
        return (try? url.resourceValues(forKeys: [.localizedNameKey]).localizedName) ?? url.lastPathComponent
    }

    /// Ajoute un dossier choisi via le sélecteur iOS (iCloud Drive, fournisseur, clé USB…).
    func addPickedFolder(_ url: URL) {
        do {
            let bookmark = try LocationBookmarks.makeBookmark(for: url)
            let location = SavedLocation(name: Self.displayName(forPicked: url), kind: .userPicked, bookmark: bookmark)
            locations.append(location)
            persistLocations()
            if let resolved = try? self.url(for: location) {
                openInNewTab(location: location, url: resolved)
            }
            scheduleRescan()
        } catch {
            alertMessage = "Impossible d'enregistrer cet emplacement. \(error.localizedDescription)"
        }
    }

    func removeLocation(_ location: SavedLocation) {
        guard location.kind == .userPicked else { return }
        if let url = resolvedURLs.removeValue(forKey: location.id) { LocationBookmarks.stopAccess(url) }
        locations.removeAll { $0.id == location.id }
        locationErrors[location.id] = nil
        persistLocations()
    }

    /// Résout l'URL d'un emplacement et ouvre l'accès security-scoped (gardé ouvert pendant la session).
    func url(for location: SavedLocation) throws -> URL {
        if let cached = resolvedURLs[location.id] { return cached }
        guard let bookmark = location.bookmark else { throw BookmarkError.unresolvable }
        do {
            let (url, refreshed) = try LocationBookmarks.resolve(bookmark)
            if let refreshed, let index = locations.firstIndex(where: { $0.id == location.id }) {
                locations[index].bookmark = refreshed
                persistLocations()
            }
            LocationBookmarks.startAccess(url)
            resolvedURLs[location.id] = url
            locationErrors[location.id] = nil
            return url
        } catch {
            // Permission révoquée ou volume déconnecté : pas de plantage, explication claire (§12).
            locationErrors[location.id] = error.localizedDescription
            throw error
        }
    }

    func errorMessage(for location: SavedLocation) -> String? { locationErrors[location.id] }

    var accessibleRoots: [URL] {
        locations.compactMap { try? url(for: $0) }
    }

    // MARK: - Onglets

    var selectedExplorerTab: PaneModel? {
        explorerTabs.first { $0.id == selectedExplorerTabID } ?? explorerTabs.first
    }

    func openInNewTab(location: SavedLocation, url: URL) {
        let tab = PaneModel(location: location, rootURL: url)
        explorerTabs.append(tab)
        selectedExplorerTabID = tab.id
        selectedTab = .explorer
    }

    func newTab() {
        let source = selectedExplorerTab
        let location = source?.location ?? locations[0]
        let root = source?.history.root ?? appDocumentsURL
        let tab = PaneModel(location: location, rootURL: root)
        if let current = source?.history.current { tab.navigate(to: current) }
        explorerTabs.append(tab)
        selectedExplorerTabID = tab.id
    }

    func closeTab(_ tab: PaneModel) {
        guard explorerTabs.count > 1 else { return }
        explorerTabs.removeAll { $0.id == tab.id }
        if selectedExplorerTabID == tab.id { selectedExplorerTabID = explorerTabs.last?.id }
    }

    func switchLocation(of pane: PaneModel, to location: SavedLocation) {
        guard let url = try? url(for: location) else { return }
        pane.reset(location: location, rootURL: url)
    }

    private var allPanes: [PaneModel] {
        explorerTabs + [leftPane, rightPane].compactMap { $0 }
    }

    func reloadAllPanes() {
        for pane in allPanes { pane.reload() }
    }

    // MARK: - Presse-papiers & opérations

    func copyToClipboard(_ urls: [URL], cut: Bool) {
        guard !urls.isEmpty else { return }
        clipboard = AeroClipboard(urls: urls, mode: cut ? .cut : .copy)
    }

    func paste(into folder: URL) {
        guard let clipboard else { return }
        operations.enqueue(FileOperationRequest(
            kind: clipboard.mode == .cut ? .move : .copy,
            sources: clipboard.urls,
            destination: folder
        ))
        if clipboard.mode == .cut { self.clipboard = nil }
    }

    func transfer(from source: PaneModel, to target: PaneModel, move: Bool) {
        let urls = Array(source.selection)
        guard !urls.isEmpty else { return }
        operations.enqueue(FileOperationRequest(
            kind: move ? .move : .copy, sources: urls, destination: target.history.current
        ))
        source.endSelection()
    }

    func delete(_ urls: [URL], fromCleaning: Bool = false, bytes: Int64 = 0) {
        guard !urls.isEmpty else { return }
        operations.enqueue(FileOperationRequest(kind: .delete, sources: urls),
                           origin: fromCleaning ? .cleaning : .user, knownBytes: bytes)
    }

    func compress(_ urls: [URL], in folder: URL) {
        guard !urls.isEmpty else { return }
        operations.enqueue(FileOperationRequest(kind: .compress, sources: urls, destination: folder))
    }

    func extract(_ archive: URL, into folder: URL? = nil) {
        operations.enqueue(FileOperationRequest(
            kind: .extract, sources: [archive], destination: folder ?? archive.deletingLastPathComponent()
        ))
    }

    private func operationFinished(_ record: OperationRecord) {
        reloadAllPanes()
        scheduleRescan()
        // Les éléments déplacés ou supprimés ne sont plus valides dans la Drop Zone.
        dropZone.removeAll { !FileManager.default.fileExists(atPath: $0.path) }

        guard let report = record.report, !report.wasCancelled else { return }
        let entry = OperationLogEntry(
            kind: record.request.kind,
            origin: record.origin,
            summary: record.request.summary,
            succeeded: report.succeeded.count,
            skipped: report.skipped.count,
            failed: report.failures.count,
            bytes: record.knownBytes
        )
        history.insert(entry, at: 0)
        Task { try? await historyStore.append(entry) }
    }

    func clearHistory() {
        history.removeAll()
        Task { try? await historyStore.clear() }
    }

    var totalFreedBytes: Int64 {
        history.filter { $0.origin == .cleaning }.reduce(0) { $0 + $1.bytes }
    }

    // MARK: - Drop Zone

    func addToDropZone(_ urls: [URL]) {
        for url in urls where !dropZone.contains(url) { dropZone.append(url) }
    }

    func removeFromDropZone(_ url: URL) { dropZone.removeAll { $0 == url } }

    func clearDropZone() { dropZone.removeAll() }

    /// Transfère tout le contenu de la Drop Zone vers un dossier.
    func releaseDropZone(into folder: URL, move: Bool) {
        let sources = dropZone.filter { $0.deletingLastPathComponent().standardizedFileURL != folder.standardizedFileURL }
        guard !sources.isEmpty else { return }
        operations.enqueue(FileOperationRequest(kind: move ? .move : .copy, sources: sources, destination: folder))
        dropZone.removeAll()
    }

    // MARK: - Favoris

    private func loadFavorites() {
        guard let data = UserDefaults.standard.data(forKey: favoritesKey),
              let decoded = try? JSONDecoder().decode([Favorite].self, from: data) else { return }
        favorites = decoded
    }

    private func persistFavorites() {
        if let data = try? JSONEncoder().encode(favorites) {
            UserDefaults.standard.set(data, forKey: favoritesKey)
        }
    }

    func favorite(for url: URL) -> Favorite? {
        favorites.first { (try? resolve($0))?.standardizedFileURL == url.standardizedFileURL }
    }

    func isFavorite(_ url: URL) -> Bool { favorite(for: url) != nil }

    func toggleFavorite(_ item: FileItem, in location: SavedLocation) {
        if let existing = favorite(for: item.url) {
            removeFavorite(existing)
            return
        }
        do {
            let bookmark = try LocationBookmarks.makeBookmark(for: item.url)
            favorites.append(Favorite(name: item.name, isDirectory: item.isDirectory,
                                      bookmark: bookmark, locationID: location.id))
            persistFavorites()
        } catch {
            alertMessage = "Impossible d'ajouter ce favori. \(error.localizedDescription)"
        }
    }

    func removeFavorite(_ favorite: Favorite) {
        favoriteURLs[favorite.id] = nil
        favorites.removeAll { $0.id == favorite.id }
        persistFavorites()
    }

    /// Résout un favori ; ouvre d'abord l'accès à son emplacement parent.
    func resolve(_ favorite: Favorite) throws -> URL {
        if let cached = favoriteURLs[favorite.id] { return cached }
        if let locationID = favorite.locationID, let location = locations.first(where: { $0.id == locationID }) {
            _ = try url(for: location)
        }
        let url = try LocationBookmarks.resolve(favorite.bookmark).url
        favoriteURLs[favorite.id] = url
        return url
    }

    /// Ouvre un dossier favori dans un nouvel onglet de l'explorateur.
    func openFavoriteFolder(_ favorite: Favorite) {
        guard let url = try? resolve(favorite) else {
            alertMessage = "« \(favorite.name) » est introuvable ou son autorisation a été révoquée."
            return
        }
        let location = locations.first { $0.id == favorite.locationID } ?? locations[0]
        let root = (try? self.url(for: location)) ?? url
        let tab = PaneModel(location: location, rootURL: root)
        tab.navigate(to: url)
        explorerTabs.append(tab)
        selectedExplorerTabID = tab.id
        selectedTab = .explorer
    }

    func duplicate(_ urls: [URL]) {
        guard !urls.isEmpty else { return }
        operations.enqueue(FileOperationRequest(kind: .duplicate, sources: urls))
    }

    // MARK: - Analyse du stockage

    func scan() async {
        isScanning = true
        defer { isScanning = false }
        let roots = accessibleRoots
        let report = await Task.detached(priority: .utility) {
            await StorageScanner().scan(roots: roots)
        }.value
        storageReport = report
        duplicateGroups = await Task.detached(priority: .utility) {
            await DuplicateFinder().findDuplicates(in: report.allFiles, minimumSize: 1024)
        }.value
        deviceStorage = DeviceStorage.current()
    }

    func scheduleRescan() {
        scanTask?.cancel()
        scanTask = Task {
            try? await Task.sleep(for: .seconds(1))
            guard !Task.isCancelled else { return }
            await scan()
        }
    }
}
