package fr.meltech.aerofiles.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import java.io.File
import java.io.IOException

/** Volume de stockage affiché dans « Ordinateur ». */
data class VolumeInfo(
    val name: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val removable: Boolean,
) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

/** Raccourci de la section « Liens favoris ». */
data class FavoriteLink(val name: String, val path: String, val kind: FavoriteKind)

enum class FavoriteKind { DOCUMENTS, PICTURES, MUSIC, DOWNLOADS, VIDEOS, CAMERA, FOLDER }

class FileOperationException(message: String) : IOException(message)

/** Avancement d'une opération (copie, déplacement, suppression). */
data class Progress(val done: Int, val total: Int, val currentName: String)

/** Accès au système de fichiers. Toutes les fonctions sont bloquantes : à appeler hors du thread principal. */
object FileRepository {

    val primaryRoot: File get() = Environment.getExternalStorageDirectory()

    /** Pour les captures d'écran automatiques uniquement. */
    @androidx.annotation.VisibleForTesting
    var accessOverride: Boolean? = null

    fun hasAllFilesAccess(context: Context): Boolean = accessOverride ?:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        }

    fun volumes(context: Context): List<VolumeInfo> {
        val storageManager = context.getSystemService(StorageManager::class.java)
        val roots = linkedSetOf<File>()
        roots += primaryRoot
        // Les dossiers d'app privés de chaque volume donnent la racine de ce volume (cartes SD, clés USB).
        context.getExternalFilesDirs(null).filterNotNull().forEach { dir ->
            val path = dir.absolutePath
            val index = path.indexOf("/Android/data/")
            if (index > 0) roots += File(path.substring(0, index))
        }
        return roots.filter { it.exists() }.mapNotNull { root ->
            val stat = runCatching { StatFs(root.absolutePath) }.getOrNull()
            val volume = runCatching { storageManager?.getStorageVolume(root) }.getOrNull()
            val removable = volume?.isRemovable ?: (root != primaryRoot)
            val name = when {
                root == primaryRoot || volume?.isPrimary == true -> "Stockage interne"
                else -> volume?.getDescription(context) ?: root.name
            }
            if (root != primaryRoot && (stat?.totalBytes ?: 0L) == 0L) return@mapNotNull null
            VolumeInfo(
                name = name,
                path = root.absolutePath,
                totalBytes = stat?.totalBytes ?: 0L,
                freeBytes = stat?.availableBytes ?: 0L,
                removable = removable,
            )
        }
    }

    fun favorites(): List<FavoriteLink> {
        fun dir(type: String) = Environment.getExternalStoragePublicDirectory(type).absolutePath
        return listOf(
            FavoriteLink("Documents", dir(Environment.DIRECTORY_DOCUMENTS), FavoriteKind.DOCUMENTS),
            FavoriteLink("Téléchargements", dir(Environment.DIRECTORY_DOWNLOADS), FavoriteKind.DOWNLOADS),
            FavoriteLink("Images", dir(Environment.DIRECTORY_PICTURES), FavoriteKind.PICTURES),
            FavoriteLink("Appareil photo", File(dir(Environment.DIRECTORY_DCIM), "Camera").absolutePath, FavoriteKind.CAMERA),
            FavoriteLink("Musique", dir(Environment.DIRECTORY_MUSIC), FavoriteKind.MUSIC),
            FavoriteLink("Vidéos", dir(Environment.DIRECTORY_MOVIES), FavoriteKind.VIDEOS),
        )
    }

    fun list(directory: File, showHidden: Boolean): List<FileEntry> {
        if (!directory.exists()) throw FileOperationException("Le dossier « ${directory.name} » n'existe plus.")
        val files = directory.listFiles()
            ?: throw FileOperationException("L'accès à « ${directory.name.ifEmpty { directory.path }} » est refusé.")
        return files.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .map { FileEntry.of(it) }
            .toList()
    }

    fun childCount(directory: File, showHidden: Boolean): Int =
        directory.list()?.count { showHidden || !it.startsWith(".") } ?: 0

    // MARK: Noms

    private val forbidden = charArrayOf('/', '\u0000')

    fun validateName(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty() || clean == "." || clean == "..") throw FileOperationException("Ce nom n'est pas valide.")
        if (clean.any { it in forbidden }) throw FileOperationException("Un nom de fichier ne peut pas contenir « / ».")
        if (clean.length > 255) throw FileOperationException("Ce nom est trop long.")
        return clean
    }

    /** « Nouveau dossier », puis « Nouveau dossier (2) »… */
    fun uniqueNewName(directory: File, base: String): String {
        if (!File(directory, base).exists()) return base
        var n = 2
        while (File(directory, "$base ($n)").exists()) n++
        return "$base ($n)"
    }

    /** Nom d'une copie dans un dossier qui contient déjà ce nom : « photo - Copie.jpg », « photo - Copie (2).jpg ». */
    fun uniqueCopyName(directory: File, name: String, isDirectory: Boolean): String {
        if (!File(directory, name).exists()) return name
        val dot = if (isDirectory) -1 else name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var candidate = "$base - Copie$ext"
        var n = 2
        while (File(directory, candidate).exists()) {
            candidate = "$base - Copie ($n)$ext"
            n++
        }
        return candidate
    }

    // MARK: Opérations

    fun createFolder(parent: File, name: String): File {
        val clean = validateName(name)
        val target = File(parent, clean)
        if (target.exists()) throw FileOperationException("« $clean » existe déjà.")
        if (!target.mkdir()) throw FileOperationException("Impossible de créer le dossier « $clean ».")
        return target
    }

    fun rename(file: File, newName: String): File {
        val clean = validateName(newName)
        if (clean == file.name) return file
        val target = File(file.parentFile, clean)
        if (target.exists() && !target.path.equals(file.path, ignoreCase = true)) {
            throw FileOperationException("Un élément nommé « $clean » existe déjà dans ce dossier.")
        }
        if (!file.renameTo(target)) throw FileOperationException("Impossible de renommer « ${file.name} ».")
        return target
    }

    private fun countFiles(file: File): Int =
        if (file.isDirectory) 1 + (file.listFiles()?.sumOf { countFiles(it) } ?: 0) else 1

    fun delete(files: List<File>, onProgress: (Progress) -> Unit) {
        val total = files.sumOf { countFiles(it) }
        var done = 0
        fun remove(file: File) {
            if (file.isDirectory) file.listFiles()?.forEach { remove(it) }
            onProgress(Progress(done, total, file.name))
            if (!file.delete() && file.exists()) throw FileOperationException("Impossible de supprimer « ${file.name} ».")
            done++
        }
        files.forEach { remove(it) }
        onProgress(Progress(total, total, ""))
    }

    /**
     * Copie ou déplace [sources] dans [destination]. Un nom déjà pris donne une copie
     * « - Copie » ; déplacer un élément dans son propre dossier ne fait rien.
     */
    fun transfer(sources: List<File>, destination: File, move: Boolean, isCancelled: () -> Boolean, onProgress: (Progress) -> Unit) {
        if (!destination.isDirectory) throw FileOperationException("Le dossier de destination n'existe plus.")
        val total = sources.sumOf { countFiles(it) }
        var done = 0

        fun copy(source: File, target: File) {
            if (isCancelled()) throw FileOperationException("Opération annulée.")
            onProgress(Progress(done, total, source.name))
            if (source.isDirectory) {
                if (!target.exists() && !target.mkdirs()) throw FileOperationException("Impossible de créer « ${target.name} ».")
                done++
                source.listFiles()?.forEach { copy(it, File(target, it.name)) }
            } else {
                source.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output, 256 * 1024) }
                }
                target.setLastModified(source.lastModified())
                done++
            }
        }

        for (source in sources) {
            if (move && source.parentFile?.absolutePath == destination.absolutePath) {
                done += countFiles(source)
                continue
            }
            if (source.isDirectory && destination.absolutePath.startsWith(source.absolutePath + File.separator) ||
                source.absolutePath == destination.absolutePath
            ) {
                throw FileOperationException("Le dossier de destination se trouve dans le dossier source « ${source.name} ».")
            }
            val target = File(destination, uniqueCopyName(destination, source.name, source.isDirectory))
            if (move && source.renameTo(target)) {
                done += countFiles(target)
                onProgress(Progress(done, total, source.name))
                continue
            }
            copy(source, target)
            if (move) {
                if (!source.deleteRecursively()) throw FileOperationException("« ${source.name} » a été copié mais pas supprimé de son dossier d'origine.")
            }
        }
        onProgress(Progress(total, total, ""))
    }

    // MARK: Recherche et propriétés

    fun search(root: File, query: String, showHidden: Boolean, limit: Int = 500, isCancelled: () -> Boolean): List<FileEntry> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        val results = mutableListOf<FileEntry>()
        root.walkTopDown()
            .onEnter { dir -> !isCancelled() && (showHidden || dir == root || !dir.name.startsWith(".")) && dir.canRead() }
            .forEach { file ->
                if (results.size >= limit || isCancelled()) return results
                if (file != root && file.name.lowercase().contains(needle) && (showHidden || !file.name.startsWith("."))) {
                    results += FileEntry.of(file)
                }
            }
        return results
    }

    data class FolderStats(val bytes: Long, val files: Int, val folders: Int)

    fun folderStats(directory: File, isCancelled: () -> Boolean): FolderStats {
        var bytes = 0L
        var files = 0
        var folders = 0
        directory.walkTopDown().onEnter { !isCancelled() }.forEach {
            if (it == directory) return@forEach
            if (it.isDirectory) folders++ else {
                files++
                bytes += it.length()
            }
        }
        return FolderStats(bytes, files, folders)
    }
}
