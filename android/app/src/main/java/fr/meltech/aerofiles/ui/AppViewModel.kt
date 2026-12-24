package fr.meltech.aerofiles.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.FileRepository
import fr.meltech.aerofiles.data.Progress
import fr.meltech.aerofiles.data.Settings
import fr.meltech.aerofiles.data.SortSpec
import fr.meltech.aerofiles.data.VolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Emplacement affiché dans une fenêtre : « Ordinateur » ou un dossier. */
sealed interface Location {
    data object Computer : Location
    data class Folder(val path: String) : Location
}

enum class ViewMode(val label: String) {
    DETAILS("Détails"), TILES("Mosaïques"), LARGE_ICONS("Grandes icônes"), EXTRA_LARGE_ICONS("Très grandes icônes")
}

/** Une fenêtre de l'Explorateur, représentée par un bouton dans la barre des tâches. */
class ExplorerWindowState(val id: Long, start: Location, viewMode: ViewMode) {
    val history = mutableStateListOf(start)
    var index by mutableIntStateOf(0)
    val location: Location get() = history[index]

    var entries by mutableStateOf<List<FileEntry>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    val selection = mutableStateListOf<String>()
    var selectionMode by mutableStateOf(false)
    var viewMode by mutableStateOf(viewMode)
    var sort by mutableStateOf(SortSpec())

    var searchQuery by mutableStateOf("")
    var searchResults by mutableStateOf<List<FileEntry>?>(null)
    var searching by mutableStateOf(false)
    internal var searchJob: Job? = null

    val canGoBack get() = index > 0
    val canGoForward get() = index < history.lastIndex
}

data class Clipboard(val paths: List<String>, val cut: Boolean)

data class OperationUi(val title: String, val progress: Progress?, val cancelable: Boolean)

sealed interface DialogUi {
    data class NewFolder(val windowId: Long, val suggested: String) : DialogUi
    data class Rename(val windowId: Long, val entry: FileEntry) : DialogUi
    data class ConfirmDelete(val windowId: Long, val entries: List<FileEntry>) : DialogUi
    data class Properties(val entry: FileEntry) : DialogUi
    data class Message(val title: String, val text: String) : DialogUi
    data object Personalization : DialogUi
    data object About : DialogUi
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val settings = Settings(app)

    var glassColorIndex by mutableIntStateOf(settings.glassColor)
        private set
    var transparency by mutableStateOf(settings.transparency)
        private set
    var showHidden by mutableStateOf(settings.showHidden)
        private set
    var showExtensions by mutableStateOf(settings.showExtensions)
        private set
    var showDetailsPane by mutableStateOf(settings.showDetailsPane)
        private set

    var hasAccess by mutableStateOf(FileRepository.hasAllFilesAccess(app))
        private set
    var volumes by mutableStateOf<List<VolumeInfo>>(emptyList())
        private set
    val favorites = FileRepository.favorites()

    val windows = mutableStateListOf<ExplorerWindowState>()
    var activeWindowId by mutableStateOf(0L)
    private var nextWindowId = 1L

    var clipboard by mutableStateOf<Clipboard?>(null)
        private set
    var operation by mutableStateOf<OperationUi?>(null)
        private set
    private var operationJob: Job? = null
    @Volatile private var operationCancelled = false

    var dialog by mutableStateOf<DialogUi?>(null)
    var startMenuOpen by mutableStateOf(false)
    var navigationPaneOpen by mutableStateOf(false)
    var maximized by mutableStateOf(true)

    val activeWindow: ExplorerWindowState? get() = windows.firstOrNull { it.id == activeWindowId } ?: windows.firstOrNull()

    init {
        // Au démarrage : la racine du stockage interne, directement.
        openWindow(Location.Folder(FileRepository.primaryRoot.absolutePath))
        refreshVolumes()
    }

    // MARK: Accès et volumes

    fun recheckAccess() {
        val granted = FileRepository.hasAllFilesAccess(getApplication())
        if (granted != hasAccess) {
            hasAccess = granted
            if (granted) windows.forEach { load(it) }
        }
        refreshVolumes()
    }

    fun markAccessExplained() { settings.accessExplained = true }

    fun refreshVolumes() {
        viewModelScope.launch {
            volumes = withContext(Dispatchers.IO) { FileRepository.volumes(getApplication()) }
        }
    }

    // MARK: Fenêtres

    fun openWindow(location: Location) {
        val mode = runCatching { ViewMode.valueOf(settings.viewMode) }.getOrDefault(ViewMode.DETAILS)
        val window = ExplorerWindowState(nextWindowId++, location, mode)
        windows += window
        activeWindowId = window.id
        load(window)
    }

    fun activate(window: ExplorerWindowState) {
        activeWindowId = window.id
        startMenuOpen = false
    }

    /** Ferme la fenêtre ; renvoie false s'il n'en reste aucune (l'app se ferme alors). */
    fun closeWindow(window: ExplorerWindowState): Boolean {
        window.searchJob?.cancel()
        windows.remove(window)
        if (windows.isEmpty()) return false
        if (activeWindowId == window.id) activeWindowId = windows.last().id
        return true
    }

    fun window(id: Long) = windows.firstOrNull { it.id == id }

    // MARK: Navigation

    fun navigate(window: ExplorerWindowState, location: Location) {
        if (location == window.location) {
            load(window)
            return
        }
        while (window.history.lastIndex > window.index) window.history.removeAt(window.history.lastIndex)
        window.history += location
        window.index = window.history.lastIndex
        resetTransient(window)
        load(window)
    }

    fun openInActiveWindow(location: Location) {
        val window = activeWindow ?: return openWindow(location)
        navigate(window, location)
        startMenuOpen = false
        navigationPaneOpen = false
    }

    fun back(window: ExplorerWindowState) {
        if (!window.canGoBack) return
        window.index--
        resetTransient(window)
        load(window)
    }

    fun forward(window: ExplorerWindowState) {
        if (!window.canGoForward) return
        window.index++
        resetTransient(window)
        load(window)
    }

    fun up(window: ExplorerWindowState) {
        val location = window.location as? Location.Folder ?: return
        val isVolumeRoot = volumes.any { it.path == location.path } || location.path == FileRepository.primaryRoot.absolutePath
        if (isVolumeRoot) {
            navigate(window, Location.Computer)
        } else {
            File(location.path).parentFile?.let { navigate(window, Location.Folder(it.absolutePath)) }
        }
    }

    private fun resetTransient(window: ExplorerWindowState) {
        window.selection.clear()
        window.selectionMode = false
        cancelSearch(window)
    }

    fun load(window: ExplorerWindowState) {
        when (val location = window.location) {
            Location.Computer -> {
                window.entries = emptyList()
                window.error = null
                refreshVolumes()
            }
            is Location.Folder -> {
                window.loading = true
                viewModelScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { FileRepository.list(File(location.path), showHidden) }
                    }
                    if (window.location != location) return@launch
                    window.loading = false
                    result.onSuccess {
                        window.entries = it
                        window.error = null
                        window.selection.retainAll(it.map { e -> e.path }.toSet())
                    }.onFailure {
                        window.entries = emptyList()
                        window.error = if (!hasAccess) "AERO Files n'a pas encore l'autorisation d'accéder aux fichiers." else it.message
                    }
                }
            }
        }
    }

    fun reloadAll() = windows.forEach { load(it) }

    /** Titre de la fenêtre : nom du dossier, ou du volume à sa racine. */
    fun title(location: Location): String = when (location) {
        Location.Computer -> "Ordinateur"
        is Location.Folder -> volumes.firstOrNull { it.path == location.path }?.name
            ?: if (location.path == FileRepository.primaryRoot.absolutePath) "Stockage interne" else File(location.path).name
    }

    /** Segments de la barre d'adresse : Ordinateur ▸ Stockage interne ▸ Download ▸ … */
    fun breadcrumb(location: Location): List<Pair<String, Location>> {
        val segments = mutableListOf<Pair<String, Location>>("Ordinateur" to Location.Computer)
        if (location !is Location.Folder) return segments
        val volume = volumes.filter { location.path == it.path || location.path.startsWith(it.path + "/") }
            .maxByOrNull { it.path.length }
        val rootPath = volume?.path ?: FileRepository.primaryRoot.absolutePath.takeIf { location.path.startsWith(it) } ?: "/"
        segments += (volume?.name ?: if (rootPath == "/") "/" else "Stockage interne") to Location.Folder(rootPath)
        val relative = location.path.removePrefix(rootPath).trim('/')
        if (relative.isNotEmpty()) {
            var current = rootPath.trimEnd('/')
            relative.split('/').forEach { part ->
                current = "$current/$part"
                segments += part to Location.Folder(current)
            }
        }
        return segments
    }

    // MARK: Sélection

    fun toggleSelection(window: ExplorerWindowState, entry: FileEntry) {
        if (entry.path in window.selection) window.selection.remove(entry.path) else window.selection.add(entry.path)
        if (window.selection.isEmpty()) window.selectionMode = false
    }

    fun select(window: ExplorerWindowState, entry: FileEntry) {
        window.selection.clear()
        window.selection.add(entry.path)
    }

    fun selectAll(window: ExplorerWindowState) {
        window.selection.clear()
        window.selection.addAll(visibleEntries(window).map { it.path })
        window.selectionMode = window.selection.isNotEmpty()
    }

    fun clearSelection(window: ExplorerWindowState) {
        window.selection.clear()
        window.selectionMode = false
    }

    fun visibleEntries(window: ExplorerWindowState): List<FileEntry> = window.searchResults ?: window.entries

    fun selectedEntries(window: ExplorerWindowState): List<FileEntry> {
        val set = window.selection.toSet()
        return visibleEntries(window).filter { it.path in set }
    }

    // MARK: Recherche

    fun search(window: ExplorerWindowState, query: String) {
        window.searchQuery = query
        window.searchJob?.cancel()
        val location = window.location
        if (query.isBlank()) {
            window.searchResults = null
            window.searching = false
            return
        }
        val roots = when (location) {
            Location.Computer -> volumes.map { File(it.path) }
            is Location.Folder -> listOf(File(location.path))
        }
        window.searching = true
        window.searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250)
            val job = coroutineContext[Job]
            val results = withContext(Dispatchers.IO) {
                roots.flatMap { FileRepository.search(it, query, showHidden) { job?.isActive != true } }
            }
            window.searchResults = results
            window.searching = false
        }
    }

    fun cancelSearch(window: ExplorerWindowState) {
        window.searchJob?.cancel()
        window.searchQuery = ""
        window.searchResults = null
        window.searching = false
    }

    // MARK: Presse-papiers et opérations

    fun copy(window: ExplorerWindowState, cut: Boolean) {
        val paths = window.selection.toList()
        if (paths.isEmpty()) return
        clipboard = Clipboard(paths, cut)
        clearSelection(window)
    }

    fun paste(window: ExplorerWindowState) {
        val clip = clipboard ?: return
        val destination = (window.location as? Location.Folder)?.path ?: return
        val sources = clip.paths.map(::File).filter { it.exists() }
        if (sources.isEmpty()) {
            clipboard = null
            return
        }
        val title = if (clip.cut) "Déplacement de ${sources.size} élément(s)" else "Copie de ${sources.size} élément(s)"
        runOperation(title, cancelable = true) { progress ->
            FileRepository.transfer(sources, File(destination), clip.cut, { operationCancelled }, progress)
        }.invokeOnCompletion { if (clip.cut) clipboard = null }
    }

    fun requestDelete(window: ExplorerWindowState, entries: List<FileEntry> = selectedEntries(window)) {
        if (entries.isNotEmpty()) dialog = DialogUi.ConfirmDelete(window.id, entries)
    }

    fun confirmDelete(dialog: DialogUi.ConfirmDelete) {
        this.dialog = null
        window(dialog.windowId)?.let { clearSelection(it) }
        runOperation("Suppression de ${dialog.entries.size} élément(s)", cancelable = false) { progress ->
            FileRepository.delete(dialog.entries.map { it.file }, progress)
        }
    }

    fun requestNewFolder(window: ExplorerWindowState) {
        val path = (window.location as? Location.Folder)?.path ?: return
        dialog = DialogUi.NewFolder(window.id, FileRepository.uniqueNewName(File(path), "Nouveau dossier"))
    }

    fun createFolder(windowId: Long, name: String) {
        val window = window(windowId) ?: return
        val path = (window.location as? Location.Folder)?.path ?: return
        dialog = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { FileRepository.createFolder(File(path), name) } }
            result.onFailure { showError("Impossible de créer le dossier", it) }
            load(window)
            result.onSuccess { created -> window.selection.apply { clear(); add(created.absolutePath) } }
        }
    }

    fun rename(windowId: Long, entry: FileEntry, newName: String) {
        dialog = null
        val window = window(windowId) ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { FileRepository.rename(entry.file, newName) } }
            result.onFailure { showError("Impossible de renommer", it) }
            load(window)
        }
    }

    private fun runOperation(title: String, cancelable: Boolean, work: (onProgress: (Progress) -> Unit) -> Unit): Job {
        operationCancelled = false
        operation = OperationUi(title, null, cancelable)
        val job = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var last = 0L
                    work { progress ->
                        val now = System.currentTimeMillis()
                        if (now - last > 80 || progress.done == progress.total) {
                            last = now
                            viewModelScope.launch(Dispatchers.Main) { operation = operation?.copy(progress = progress) }
                        }
                    }
                }
            }
            operation = null
            result.onFailure { if (!operationCancelled) showError(title, it) }
            reloadAll()
            refreshVolumes()
        }
        operationJob = job
        return job
    }

    fun cancelOperation() {
        operationCancelled = true
    }

    fun showError(title: String, error: Throwable) {
        dialog = DialogUi.Message(title, error.message ?: "Une erreur inconnue s'est produite.")
    }

    // MARK: Réglages

    fun updateGlassColor(index: Int) {
        glassColorIndex = index
        settings.glassColor = index
    }

    fun updateTransparency(value: Boolean) {
        transparency = value
        settings.transparency = value
    }

    fun updateShowHidden(value: Boolean) {
        showHidden = value
        settings.showHidden = value
        reloadAll()
    }

    fun updateShowExtensions(value: Boolean) {
        showExtensions = value
        settings.showExtensions = value
    }

    fun updateShowDetailsPane(value: Boolean) {
        showDetailsPane = value
        settings.showDetailsPane = value
    }

    fun updateViewMode(window: ExplorerWindowState, mode: ViewMode) {
        window.viewMode = mode
        settings.viewMode = mode.name
    }
}
