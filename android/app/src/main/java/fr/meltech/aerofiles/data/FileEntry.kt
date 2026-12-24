package fr.meltech.aerofiles.data

import java.io.File
import java.util.Locale

/** Catégorie d'un fichier, utilisée pour l'icône et la colonne « Type ». */
enum class FileCategory { FOLDER, IMAGE, AUDIO, VIDEO, DOCUMENT, PDF, ARCHIVE, APK, TEXT, OTHER }

private val imageExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "tif", "tiff", "raw", "dng")
private val audioExt = setOf("mp3", "wav", "aac", "m4a", "ogg", "flac", "opus", "wma", "amr", "mid", "midi")
private val videoExt = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v", "wmv", "flv", "ts")
private val docExt = setOf("doc", "docx", "odt", "rtf", "xls", "xlsx", "ods", "csv", "ppt", "pptx", "odp", "pages", "numbers", "key", "epub")
private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz")
private val textExt = setOf("txt", "md", "log", "json", "xml", "html", "htm", "css", "js", "kt", "java", "py", "ini", "cfg", "yml", "yaml", "srt")

fun categoryFor(extension: String): FileCategory = when (extension.lowercase(Locale.ROOT)) {
    in imageExt -> FileCategory.IMAGE
    in audioExt -> FileCategory.AUDIO
    in videoExt -> FileCategory.VIDEO
    "pdf" -> FileCategory.PDF
    in docExt -> FileCategory.DOCUMENT
    in archiveExt -> FileCategory.ARCHIVE
    "apk", "apks", "xapk" -> FileCategory.APK
    in textExt -> FileCategory.TEXT
    else -> FileCategory.OTHER
}

private val typeNames = mapOf(
    "jpg" to "Image JPEG", "jpeg" to "Image JPEG", "png" to "Image PNG", "gif" to "Image GIF",
    "webp" to "Image WebP", "heic" to "Image HEIC", "bmp" to "Image bitmap", "svg" to "Image SVG",
    "mp3" to "Fichier audio MP3", "wav" to "Son WAV", "m4a" to "Fichier audio M4A", "flac" to "Audio FLAC",
    "ogg" to "Audio OGG", "aac" to "Audio AAC", "opus" to "Audio Opus",
    "mp4" to "Vidéo MP4", "mkv" to "Vidéo MKV", "avi" to "Vidéo AVI", "mov" to "Vidéo QuickTime",
    "webm" to "Vidéo WebM", "3gp" to "Vidéo 3GP",
    "pdf" to "Document PDF", "doc" to "Document Word", "docx" to "Document Word",
    "xls" to "Feuille de calcul Excel", "xlsx" to "Feuille de calcul Excel", "csv" to "Fichier CSV",
    "ppt" to "Présentation PowerPoint", "pptx" to "Présentation PowerPoint",
    "odt" to "Document texte OpenDocument", "ods" to "Classeur OpenDocument",
    "zip" to "Dossier compressé", "rar" to "Archive RAR", "7z" to "Archive 7-Zip",
    "apk" to "Paquet d'application Android", "txt" to "Document texte", "md" to "Document Markdown",
    "html" to "Document HTML", "htm" to "Document HTML", "json" to "Fichier JSON", "xml" to "Document XML",
    "epub" to "Livre numérique EPUB", "srt" to "Sous-titres",
)

/** Élément d'un dossier, figé au moment de la lecture. */
data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val isHidden: Boolean,
) {
    val file: File get() = File(path)

    val extension: String
        get() = if (isDirectory) "" else name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    val category: FileCategory
        get() = if (isDirectory) FileCategory.FOLDER else categoryFor(extension)

    val typeLabel: String
        get() = when {
            isDirectory -> "Dossier de fichiers"
            extension.isEmpty() -> "Fichier"
            else -> typeNames[extension] ?: "Fichier ${extension.uppercase(Locale.ROOT)}"
        }

    fun displayName(showExtensions: Boolean): String =
        if (showExtensions || isDirectory || extension.isEmpty()) name else name.substringBeforeLast('.')

    companion object {
        fun of(file: File) = FileEntry(
            path = file.absolutePath,
            name = file.name,
            isDirectory = file.isDirectory,
            size = if (file.isDirectory) 0L else file.length(),
            lastModified = file.lastModified(),
            isHidden = file.name.startsWith("."),
        )
    }
}

enum class SortKey(val label: String) { NAME("Nom"), DATE("Modifié le"), TYPE("Type"), SIZE("Taille") }

data class SortSpec(val key: SortKey = SortKey.NAME, val ascending: Boolean = true)

private val naturalOrder = Comparator<String> { a, b -> compareNatural(a, b) }

/** Tri « naturel » : « Photo 2 » avant « Photo 10 », sans tenir compte de la casse. */
fun compareNatural(a: String, b: String): Int {
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        val ca = a[i]
        val cb = b[j]
        if (ca.isDigit() && cb.isDigit()) {
            var ei = i
            while (ei < a.length && a[ei].isDigit()) ei++
            var ej = j
            while (ej < b.length && b[ej].isDigit()) ej++
            val na = a.substring(i, ei).trimStart('0')
            val nb = b.substring(j, ej).trimStart('0')
            if (na.length != nb.length) return na.length - nb.length
            val c = na.compareTo(nb)
            if (c != 0) return c
            i = ei
            j = ej
        } else {
            val c = ca.lowercaseChar().compareTo(cb.lowercaseChar())
            if (c != 0) return c
            i++
            j++
        }
    }
    return (a.length - i) - (b.length - j)
}

fun List<FileEntry>.sortedBySpec(spec: SortSpec): List<FileEntry> {
    val byKey: Comparator<FileEntry> = when (spec.key) {
        SortKey.NAME -> Comparator { x, y -> naturalOrder.compare(x.name, y.name) }
        SortKey.DATE -> compareBy { it.lastModified }
        SortKey.TYPE -> compareBy<FileEntry> { it.typeLabel }.then { x, y -> naturalOrder.compare(x.name, y.name) }
        SortKey.SIZE -> compareBy { it.size }
    }
    val ordered = if (spec.ascending) byKey else byKey.reversed()
    // Les dossiers restent toujours en tête, comme dans l'Explorateur.
    return sortedWith(compareByDescending<FileEntry> { it.isDirectory }.then(ordered))
}
