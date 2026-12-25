package fr.meltech.aerofiles.data

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/** Regroupement des fichiers affiché sur l'accueil et dans Catégories. */
enum class HomeCategory(val label: String) {
    DOCUMENTS("Documents"),
    IMAGES("Images"),
    VIDEOS("Vidéos"),
    AUDIO("Audio"),
    ARCHIVES("Archives"),
    APPS("Applications"),
    OTHERS("Autres");

    companion object {
        fun of(category: FileCategory): HomeCategory = when (category) {
            FileCategory.IMAGE -> IMAGES
            FileCategory.VIDEO -> VIDEOS
            FileCategory.AUDIO -> AUDIO
            FileCategory.ARCHIVE -> ARCHIVES
            FileCategory.APK -> APPS
            FileCategory.DOCUMENT, FileCategory.PDF, FileCategory.TEXT -> DOCUMENTS
            else -> OTHERS
        }
    }
}

data class CategoryStats(val count: Int, val bytes: Long)

/** Groupe de fichiers identiques : le premier est l'original, les autres sont des copies. */
data class DuplicateGroup(val original: FileEntry, val copies: List<FileEntry>) {
    val wastedBytes: Long get() = copies.sumOf { it.size }
}

data class ScanResult(
    val totalBytes: Long,
    val fileCount: Int,
    val stats: Map<HomeCategory, CategoryStats>,
    val files: Map<HomeCategory, List<FileEntry>>,
    val bigFiles: List<FileEntry>,
    val duplicates: List<DuplicateGroup>,
    val oldFiles: List<FileEntry>,
) {
    val duplicateBytes: Long get() = duplicates.sumOf { it.wastedBytes }
}

/** Analyse complète du stockage : catégories, gros fichiers, doublons, fichiers anciens. */
object StorageScanner {
    private const val BIG_FILE = 10L * 1024 * 1024
    private const val YEAR_MS = 365L * 24 * 3600 * 1000
    private const val MAX_PER_CATEGORY = 3000
    private const val MAX_HASH_FILE = 512L * 1024 * 1024
    private const val MAX_HASH_TOTAL = 4L * 1024 * 1024 * 1024

    fun scan(root: File, showHidden: Boolean, now: Long = System.currentTimeMillis(), isCancelled: () -> Boolean): ScanResult {
        val all = mutableListOf<FileEntry>()
        root.walkTopDown()
            .onEnter { dir -> !isCancelled() && (showHidden || !dir.name.startsWith(".") || dir == root) && dir.canRead() }
            .forEach { file ->
                if (file.isFile && (showHidden || !file.name.startsWith("."))) all += FileEntry.of(file)
            }

        val grouped = all.groupBy { HomeCategory.of(it.category) }
        val stats = HomeCategory.entries.associateWith { cat ->
            val list = grouped[cat].orEmpty()
            CategoryStats(list.size, list.sumOf { it.size })
        }
        val files = grouped.mapValues { (_, list) -> list.sortedByDescending { it.lastModified }.take(MAX_PER_CATEGORY) }
        val big = all.filter { it.size >= BIG_FILE }.sortedByDescending { it.size }
        val old = all.filter { now - it.lastModified > YEAR_MS }.sortedBy { it.lastModified }.take(MAX_PER_CATEGORY)

        return ScanResult(
            totalBytes = all.sumOf { it.size },
            fileCount = all.size,
            stats = stats,
            files = files,
            bigFiles = big,
            duplicates = findDuplicates(all, isCancelled),
            oldFiles = old,
        )
    }

    /** Doublons exacts : même taille, puis même empreinte SHA-256 du contenu. */
    fun findDuplicates(files: List<FileEntry>, isCancelled: () -> Boolean): List<DuplicateGroup> {
        var budget = MAX_HASH_TOTAL
        val groups = mutableListOf<DuplicateGroup>()
        val bySize = files.filter { it.size in 1..MAX_HASH_FILE }.groupBy { it.size }.filterValues { it.size > 1 }
        for ((size, sameSize) in bySize.entries.sortedByDescending { it.key }) {
            if (isCancelled() || budget <= 0) break
            budget -= size * sameSize.size
            val byHash = sameSize.groupBy { runCatching { hash(it.file) }.getOrNull() }
            for ((key, same) in byHash) {
                if (key == null || same.size < 2) continue
                val ordered = same.sortedWith(compareBy<FileEntry> { it.lastModified }.thenBy { it.path.length })
                groups += DuplicateGroup(ordered.first(), ordered.drop(1))
            }
        }
        return groups.sortedByDescending { it.wastedBytes }
    }

    private fun hash(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
