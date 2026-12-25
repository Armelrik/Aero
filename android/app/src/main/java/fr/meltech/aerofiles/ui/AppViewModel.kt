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
import fr.meltech.aerofiles.data.HomeCategory
import fr.meltech.aerofiles.data.Progress
import fr.meltech.aerofiles.data.ScanResult
import fr.meltech.aerofiles.data.Settings
import fr.meltech.aerofiles.data.SortSpec
import fr.meltech.aerofiles.data.StorageScanner
import fr.meltech.aerofiles.data.VolumeInfo
import fr.meltech.aerofiles.data.sortedBySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

enum class AppTab(val label: String) {
    HOME("Accueil"), EXPLORER("Explorer"), DUAL("Double panneau"), CATEGORIES("Catégories"), CLEANER("Nettoyage"), SEARCH("Recherche")
}

/** Un dossier parcouru avec son historique (onglet de l'explorateur ou panneau). */
class Browser(start: String) {
    val id = nextId++
    var history by mutableStateOf(listOf(start))
    var index by mutableIntStateOf(0)
    var entries by mutableStateOf(emptyList<FileEntry>())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var selection by mutableStateOf(emptySet<String>())
    var selectionMode by mutableStateOf(false)
    var sort by mutableStateOf(SortSpec())

    val path: String get() = history[index]
    val canBack: Boolean get() = index > 0
    val canForward: Boolean get() = index < history.lastIndex
    val selectedEntries: List<FileEntry> get() = entries.filter { it.path in selection }

    companion object {
        private var nextId = 0
    }
}

data class Clipboard(val paths: List<String>, val move: Boolean)

data class OperationUi(val title: String, val progress: Progress?)

sealed interface DialogUi {
    data class NewFolder(val browser: Browser) : DialogUi
    data class Rename(val browser: Browser?, val entry: FileEntry) : DialogUi
    data class ConfirmDelete(val entries: List<FileEntry>, val after: () -> Unit = {}) : DialogUi
    data class Properties(val entry: FileEntry) : DialogUi
    data class Message(val title: String, val text: String) : DialogUi
    data object Settings : DialogUi
    data object About : DialogUi
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)

    var hasAccess by mutableStateOf(FileRepository.hasAllFilesAccess(app))
        private set
    var showHidden by mutableStateOf(settings.showHidden)
        private set
    var showExtensions by mutableStateOf(settings.showExtensions)
        private set

    var tab by mutableStateOf(AppTab.HOME)
    var volumes by mutableStateOf(emptyList<VolumeInfo>())
        private set

    // Explorateur à onglets.
    val tabs = mutableStateListOf(Browser(FileRepository.primaryRoot.absolutePath))
    var activeTab by mutableIntStateOf(0)
    val browser: Browser get() = tabs[activeTab.coerceIn(0, tabs.lastIndex)]

    // Double panneau.
    val panes = listOf(Browser(FileRepository.primaryRoot.absolutePath), Browser(FileRepository.primaryRoot.absolutePath))
    var activePane by mutableIntStateOf(0)

    var clipboard by mutableStateOf<Clipboard?>(null)
        private set
    var dialog by mutableStateOf<DialogUi?>(null)
    var operation by mutableStateOf<OperationUi?>(null)
        private set
    private var operationCancel = AtomicBoolean(false)

    // Analyse du stockage.
    var scan by mutableStateOf<ScanResult?>(null)
        private set
    var scanning by mutableStateOf(false)
        private set
    private var scanJob: Job? = null

    var openCategory by mutableStateOf<HomeCategory?>(null)
    var categorySelection by mutableStateOf(emptySet<String>())

    // Nettoyage.
    var bigThreshold by mutableIntStateOf(0)
    var cleanSelection by mutableStateOf(emptySet<String>())

    // Recherche.
    var query by mutableStateOf("")
        private set
    var searchResults by mutableStateOf(emptyList<FileEntry>())
        private set
    var searching by mutableStateOf(false)
        private set
    private var searchJob: Job? = null

    init {
        refreshAll()
    }

    private val ctx get() = getApplication<Application>()

    fun recheckAccess() {
        val now = FileRepository.hasAllFilesAccess(ctx)
        if (now != hasAccess) {
            hasAccess = now
            refreshAll()
        }
    }

    fun refreshAll() {
        volumes = runCatching { FileRepository.volumes(ctx) }.getOrDefault(emptyList())
        if (!hasAccess) return
        (tabs + panes).forEach { load(it) }
        startScan()
    }

    // MARK: Navigation

    fun volumeName(path: String): String? = volumes.firstOrNull { it.path == path }?.name

    fun title(path: String): String = volumeName(path) ?: File(path).name.ifEmpty { path }

    /** Segments du chemin, depuis la racine du volume. */
    fun breadcrumb(path: String): List<Pair<String, String>> {
        val root = volumes.map { it.path }.filter { path == it || path.startsWith("$it/") }.maxByOrNull { it.length }
            ?: return listOf(title(path) to path)
        val parts = mutableListOf(title(root) to root)
        var current = root
        path.removePrefix(root).split('/').filter { it.isNotEmpty() }.forEach {
            current = "$current/$it"
            parts += it to current
        }
        return parts
    }

    fun parentOf(path: String): String? {
        if (volumes.any { it.path == path }) return null
        return File(path).parent
    }

    fun navigate(b: Browser, path: String) {
        if (path == b.path) return load(b)
        b.history = b.history.take(b.index + 1) + path
        b.index = b.history.lastIndex
        b.selection = emptySet()
        b.selectionMode = false
        load(b)
    }

    fun back(b: Browser) {
        if (!b.canBack) return
        b.index--
        b.selection = emptySet()
        load(b)
    }

    fun forward(b: Browser) {
        if (!b.canForward) return
        b.index++
        b.selection = emptySet()
        load(b)
    }

    fun up(b: Browser): Boolean {
        val parent = parentOf(b.path) ?: return false
        navigate(b, parent)
        return true
    }

    fun load(b: Browser) {
        val path = b.path
        b.loading = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { FileRepository.list(File(path), showHidden).sortedBySpec(b.sort) }
            }
            if (b.path != path) return@launch
            b.loading = false
            result.onSuccess {
                b.entries = it
                b.error = null
                b.selection = b.selection.filterTo(mutableSetOf()) { p -> it.any { e -> e.path == p } }
            }.onFailure {
                b.entries = emptyList()
                b.error = it.message ?: "Impossible d'ouvrir ce dossier."
            }
        }
    }

    fun setSort(b: Browser, spec: SortSpec) {
        b.sort = spec
        b.entries = b.entries.sortedBySpec(spec)
    }

    // MARK: Onglets

    fun newTab(path: String = FileRepository.primaryRoot.absolutePath) {
        tabs += Browser(path).also { load(it) }
        activeTab = tabs.lastIndex
    }

    fun closeTab(index: Int) {
        if (tabs.size <= 1) return
        tabs.removeAt(index)
        if (activeTab >= tabs.size) activeTab = tabs.lastIndex else if (activeTab > index) activeTab--
    }

    /** Ouvre un dossier dans l'explorateur (depuis l'accueil, la recherche…). */
    fun openInExplorer(path: String) {
        navigate(browser, path)
        tab = AppTab.EXPLORER
    }

    fun swapPanes() {
        val (a, b) = panes
        val pa = a.path
        navigate(a, b.path)
        navigate(b, pa)
    }

    // MARK: Sélection

    fun toggle(b: Browser, entry: FileEntry, enterMode: Boolean = true) {
        if (enterMode) b.selectionMode = true
        b.selection = if (entry.path in b.selection) b.selection - entry.path else b.selection + entry.path
    }

    fun selectAll(b: Browser) {
        b.selectionMode = true
        b.selection = b.entries.map { it.path }.toSet()
    }

    fun endSelection(b: Browser) {
        b.selectionMode = false
        b.selection = emptySet()
    }

    // MARK: Presse-papiers et opérations

    fun copy(entries: List<FileEntry>, move: Boolean) {
        if (entries.isEmpty()) return
        clipboard = Clipboard(entries.map { it.path }, move)
    }

    fun clearClipboard() {
        clipboard = null
    }

    fun paste(b: Browser) {
        val clip = clipboard ?: return
        val destination = File(b.path)
        val sources = clip.paths.map(::File).filter { it.exists() }
        if (clip.move && sources.any { destination.absolutePath == it.parentFile?.absolutePath }) {
            return showMessage("Déplacement impossible", "Les éléments se trouvent déjà dans ce dossier.")
        }
        if (sources.any { it.isDirectory && (destination.absolutePath + "/").startsWith(it.absolutePath + "/") }) {
            return showMessage("Opération impossible", "Un dossier ne peut pas être copié dans lui-même.")
        }
        transfer(sources, destination, clip.move)
        if (clip.move) clipboard = null
    }

    fun transfer(sources: List<File>, destination: File, move: Boolean) {
        runOperation(if (move) "Déplacement" else "Copie") { cancelled, progress ->
            FileRepository.transfer(sources, destination, move, cancelled, progress)
        }
    }

    /** Copie les fichiers du panneau actif absents de l'autre panneau. */
    fun syncPanes() {
        val from = panes[activePane]
        val to = panes[1 - activePane]
        val existing = to.entries.map { it.name }.toSet()
        val missing = from.entries.filter { it.name !in existing }.map { it.file }
        if (missing.isEmpty()) return showMessage("Déjà synchronisé", "Tous les éléments de ce dossier existent déjà dans l'autre panneau.")
        transfer(missing, File(to.path), move = false)
    }

    fun requestDelete(entries: List<FileEntry>, after: () -> Unit = {}) {
        if (entries.isNotEmpty()) dialog = DialogUi.ConfirmDelete(entries, after)
    }

    fun confirmDelete(d: DialogUi.ConfirmDelete) {
        dialog = null
        runOperation("Suppression", onDone = d.after) { _, progress -> FileRepository.delete(d.entries.map { it.file }, progress) }
    }

    fun createFolder(b: Browser, name: String): String? = try {
        val created = FileRepository.createFolder(File(b.path), name)
        dialog = null
        load(b)
        b.selection = setOf(created.absolutePath)
        null
    } catch (e: Exception) {
        e.message
    }

    fun rename(entry: FileEntry, name: String): String? = try {
        FileRepository.rename(entry.file, name)
        dialog = null
        afterChange()
        null
    } catch (e: Exception) {
        e.message
    }

    fun suggestedFolderName(b: Browser) = FileRepository.uniqueNewName(File(b.path), "Nouveau dossier")

    private fun runOperation(title: String, onDone: () -> Unit = {}, block: (() -> Boolean, (Progress) -> Unit) -> Unit) {
        val cancel = AtomicBoolean(false)
        operationCancel = cancel
        operation = OperationUi(title, null)
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching { block({ cancel.get() }) { p -> operation = OperationUi(title, p) } }.exceptionOrNull()
            }
            operation = null
            afterChange()
            onDone()
            if (error != null && !cancel.get()) showMessage("$title impossible", error.message ?: "Une erreur est survenue.")
        }
    }

    fun cancelOperation() {
        operationCancel.set(true)
    }

    private fun afterChange() {
        (tabs + panes).forEach { b ->
            b.selection = emptySet()
            b.selectionMode = false
            load(b)
        }
        volumes = runCatching { FileRepository.volumes(ctx) }.getOrDefault(volumes)
        if (query.isNotBlank()) search(query)
        startScan()
    }

    fun showMessage(title: String, text: String) {
        dialog = DialogUi.Message(title, text)
    }

    // MARK: Analyse

    fun startScan() {
        if (!hasAccess) return
        scanJob?.cancel()
        scanning = true
        scanJob = viewModelScope.launch {
            val job = coroutineContext[Job]
            val result = withContext(Dispatchers.IO) {
                runCatching { StorageScanner.scan(FileRepository.primaryRoot, showHidden) { job?.isActive == false } }.getOrNull()
            }
            ensureActive()
            if (result != null) {
                scan = result
                cleanSelection = cleanSelection.filterTo(mutableSetOf()) { p -> File(p).exists() }
                categorySelection = emptySet()
            }
            scanning = false
        }
    }

    val bigThresholds = listOf(10L, 50L, 100L, 1024L).map { it * 1024 * 1024 }

    fun bigFiles(): List<FileEntry> = scan?.bigFiles.orEmpty().filter { it.size >= bigThresholds[bigThreshold] }

    fun toggleClean(entry: FileEntry) {
        cleanSelection = if (entry.path in cleanSelection) cleanSelection - entry.path else cleanSelection + entry.path
    }

    fun cleanSelectedBytes(): Long {
        val all = scan ?: return 0
        val known = (all.bigFiles + all.duplicates.flatMap { it.copies } + all.oldFiles).associateBy { it.path }
        return cleanSelection.sumOf { known[it]?.size ?: 0L }
    }

    fun cleanSelected() {
        val files = cleanSelection.map { FileEntry.of(File(it)) }
        requestDelete(files) { cleanSelection = emptySet() }
    }

    // MARK: Recherche

    fun search(text: String) {
        query = text
        searchJob?.cancel()
        if (text.isBlank()) {
            searchResults = emptyList()
            searching = false
            return
        }
        searching = true
        searchJob = viewModelScope.launch {
            delay(250)
            val job = coroutineContext[Job]
            val found = withContext(Dispatchers.IO) {
                FileRepository.search(FileRepository.primaryRoot, text, showHidden) { job?.isActive == false }
            }
            if (isActive) {
                searchResults = found
                searching = false
            }
        }
    }

    // MARK: Réglages

    fun updateShowHidden(value: Boolean) {
        showHidden = value
        settings.showHidden = value
        refreshAll()
    }

    fun updateShowExtensions(value: Boolean) {
        showExtensions = value
        settings.showExtensions = value
    }

    fun displayName(entry: FileEntry) = entry.displayName(showExtensions)
}
