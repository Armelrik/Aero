package fr.meltech.aerofiles.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import fr.meltech.aerofiles.data.FileEntry
import java.io.File

/** Ouverture et partage de fichiers avec les autres apps. */
object FileActions {
    private fun uri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    fun mimeType(entry: FileEntry): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(entry.extension) ?: "*/*"

    /** Renvoie un message d'erreur si aucune app ne sait ouvrir ce fichier. */
    fun open(context: Context, entry: FileEntry): String? {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri(context, entry.file), mimeType(entry))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        return try {
            context.startActivity(Intent.createChooser(intent, "Ouvrir avec").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            null
        } catch (e: ActivityNotFoundException) {
            "Aucune application installée ne peut ouvrir « ${entry.name} »."
        } catch (e: IllegalArgumentException) {
            "Ce fichier ne peut pas être partagé avec une autre application."
        }
    }

    fun share(context: Context, entries: List<FileEntry>): String? {
        val files = entries.filter { !it.isDirectory }
        if (files.isEmpty()) return "Seuls les fichiers peuvent être partagés, pas les dossiers."
        return try {
            val uris = files.map { uri(context, it.file) }
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).setType(mimeType(files[0])).putExtra(Intent.EXTRA_STREAM, uris[0])
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
            intent.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(intent, "Partager").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            null
        } catch (e: Exception) {
            "Le partage a échoué : ${e.message}"
        }
    }
}
