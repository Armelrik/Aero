package fr.meltech.aerofiles.ui.vista

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size as AndroidSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.meltech.aerofiles.data.FavoriteKind
import fr.meltech.aerofiles.data.FileCategory
import fr.meltech.aerofiles.data.FileEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Dossier jaune en perspective, avec feuilles qui dépassent. */
@Composable
fun FolderIcon(size: Dp, modifier: Modifier = Modifier, badge: ImageVector? = null) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            // Dos du dossier, avec onglet.
            val back = Path().apply {
                moveTo(w * 0.06f, h * 0.20f)
                lineTo(w * 0.36f, h * 0.20f)
                lineTo(w * 0.42f, h * 0.27f)
                lineTo(w * 0.94f, h * 0.27f)
                lineTo(w * 0.94f, h * 0.86f)
                lineTo(w * 0.06f, h * 0.86f)
                close()
            }
            drawPath(back, Brush.verticalGradient(listOf(Color(0xFFE9C15B), Color(0xFFC8962E)), startY = h * 0.2f, endY = h * 0.86f))
            drawPath(back, Color(0xFF9A7020), style = Stroke(w * 0.015f))
            // Feuilles.
            drawRect(Color(0xFFF4F4F4), topLeft = Offset(w * 0.16f, h * 0.30f), size = Size(w * 0.66f, h * 0.40f))
            drawRect(Color.White, topLeft = Offset(w * 0.20f, h * 0.34f), size = Size(w * 0.64f, h * 0.38f))
            drawRect(Color(0xFFB9B9B9), topLeft = Offset(w * 0.20f, h * 0.34f), size = Size(w * 0.64f, h * 0.38f), style = Stroke(w * 0.01f))
            // Façade, légèrement inclinée.
            val front = Path().apply {
                moveTo(w * 0.04f, h * 0.43f)
                lineTo(w * 0.96f, h * 0.38f)
                lineTo(w * 0.94f, h * 0.88f)
                lineTo(w * 0.06f, h * 0.88f)
                close()
            }
            drawPath(front, Brush.verticalGradient(listOf(Color(0xFFFDEBB0), Color(0xFFF4CF68), Color(0xFFE2AE3A)), startY = h * 0.38f, endY = h * 0.88f))
            drawPath(front, Color(0xFFA87A22), style = Stroke(w * 0.015f))
            drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.07f, h * 0.45f), Offset(w * 0.93f, h * 0.40f), strokeWidth = w * 0.02f)
        }
        if (badge != null) {
            Icon(
                badge, contentDescription = null, tint = Color(0xFF2D5FA0),
                modifier = Modifier.size(size * 0.36f).align(Alignment.Center).padding(top = size * 0.08f),
            )
        }
    }
}

fun favoriteBadge(kind: FavoriteKind): ImageVector? = when (kind) {
    FavoriteKind.DOCUMENTS -> Icons.Filled.Description
    FavoriteKind.PICTURES, FavoriteKind.CAMERA -> Icons.Filled.Image
    FavoriteKind.MUSIC -> Icons.Filled.MusicNote
    FavoriteKind.VIDEOS -> Icons.Filled.Movie
    FavoriteKind.DOWNLOADS -> Icons.Filled.InsertDriveFile
    FavoriteKind.FOLDER -> null
}

/** Disque : boîtier métallique en perspective avec voyant vert. */
@Composable
fun DriveIcon(size: Dp, removable: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val top = Path().apply {
            moveTo(w * 0.16f, h * 0.36f)
            lineTo(w * 0.84f, h * 0.36f)
            lineTo(w * 0.96f, h * 0.52f)
            lineTo(w * 0.04f, h * 0.52f)
            close()
        }
        drawPath(top, Brush.verticalGradient(listOf(Color(0xFFF4F7F9), Color(0xFFC9D2D8)), startY = h * 0.36f, endY = h * 0.52f))
        drawPath(top, Color(0xFF7D8A93), style = Stroke(w * 0.015f))
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFFDDE3E7), Color(0xFF8F9CA5), Color(0xFF6E7B84)), startY = h * 0.52f, endY = h * 0.74f),
            topLeft = Offset(w * 0.04f, h * 0.52f), size = Size(w * 0.92f, h * 0.22f), cornerRadius = CornerRadius(w * 0.03f),
        )
        drawRoundRect(Color(0xFF55626B), topLeft = Offset(w * 0.04f, h * 0.52f), size = Size(w * 0.92f, h * 0.22f), cornerRadius = CornerRadius(w * 0.03f), style = Stroke(w * 0.015f))
        drawRect(Color(0xFF3B454C), topLeft = Offset(w * 0.12f, h * 0.61f), size = Size(w * 0.46f, h * 0.035f))
        val led = if (removable) Color(0xFF4FC3F7) else Color(0xFF63E36B)
        drawCircle(Brush.radialGradient(listOf(Color.White, led, led.copy(alpha = 0f)), center = Offset(w * 0.82f, h * 0.63f), radius = w * 0.07f), radius = w * 0.07f, center = Offset(w * 0.82f, h * 0.63f))
    }
}

/** Ordinateur : écran plat à reflet bleu-vert. */
@Composable
fun ComputerIcon(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(Color(0xFF2A2F33), topLeft = Offset(w * 0.08f, h * 0.12f), size = Size(w * 0.84f, h * 0.58f), cornerRadius = CornerRadius(w * 0.05f))
        drawRect(Brush.linearGradient(listOf(Color(0xFF6FE0C0), Color(0xFF1C8FB5), Color(0xFF0B3D5C)), start = Offset(0f, h * 0.15f), end = Offset(w, h * 0.65f)),
            topLeft = Offset(w * 0.13f, h * 0.17f), size = Size(w * 0.74f, h * 0.47f))
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), startY = h * 0.17f, endY = h * 0.42f),
            topLeft = Offset(w * 0.13f, h * 0.17f), size = Size(w * 0.74f, h * 0.22f))
        drawRect(Color(0xFF5E666C), topLeft = Offset(w * 0.44f, h * 0.70f), size = Size(w * 0.12f, h * 0.1f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFB8C0C6), Color(0xFF6E777D))), topLeft = Offset(w * 0.26f, h * 0.80f), size = Size(w * 0.48f, h * 0.07f), cornerRadius = CornerRadius(w * 0.03f))
    }
}

private fun glyphFor(category: FileCategory): Pair<ImageVector, Color> = when (category) {
    FileCategory.IMAGE -> Icons.Filled.Image to Color(0xFF2E8B57)
    FileCategory.AUDIO -> Icons.Filled.MusicNote to Color(0xFFE07B00)
    FileCategory.VIDEO -> Icons.Filled.Movie to Color(0xFF3A5FCD)
    FileCategory.PDF -> Icons.Filled.PictureAsPdf to Color(0xFFC62828)
    FileCategory.DOCUMENT -> Icons.Filled.Description to Color(0xFF1E5AA8)
    FileCategory.ARCHIVE -> Icons.Filled.FolderZip to Color(0xFFB58900)
    FileCategory.APK -> Icons.Filled.Android to Color(0xFF3DA35D)
    FileCategory.TEXT -> Icons.Filled.Article to Color(0xFF5A6A7A)
    else -> Icons.Filled.InsertDriveFile to Color(0xFF7A8794)
}

/** Feuille blanche à coin replié, avec le symbole de son type. */
@Composable
fun FileIcon(category: FileCategory, size: Dp, modifier: Modifier = Modifier) {
    if (category == FileCategory.FOLDER) return FolderIcon(size, modifier)
    val (glyph, color) = glyphFor(category)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val fold = w * 0.22f
            val page = Path().apply {
                moveTo(w * 0.18f, h * 0.06f)
                lineTo(w * 0.82f - fold, h * 0.06f)
                lineTo(w * 0.82f, h * 0.06f + fold)
                lineTo(w * 0.82f, h * 0.94f)
                lineTo(w * 0.18f, h * 0.94f)
                close()
            }
            drawPath(page, Brush.linearGradient(listOf(Color.White, Color(0xFFE9EEF3)), start = Offset(0f, 0f), end = Offset(w, h)))
            drawPath(page, Color(0xFF8A99A8), style = Stroke(w * 0.02f))
            val corner = Path().apply {
                moveTo(w * 0.82f - fold, h * 0.06f)
                lineTo(w * 0.82f - fold, h * 0.06f + fold)
                lineTo(w * 0.82f, h * 0.06f + fold)
                close()
            }
            drawPath(corner, Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC9D3DD))))
            drawPath(corner, Color(0xFF8A99A8), style = Stroke(w * 0.02f))
            // Bande de couleur en bas de la page.
            drawRect(color.copy(alpha = 0.85f), topLeft = Offset(w * 0.18f, h * 0.80f), size = Size(w * 0.64f, h * 0.06f))
        }
        Icon(glyph, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.42f).padding(bottom = size * 0.02f))
    }
}

// MARK: Miniatures

private val thumbnailCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

private fun loadThumbnail(entry: FileEntry, px: Int): Bitmap? {
    val key = "${entry.path}#${entry.lastModified}#$px"
    thumbnailCache.get(key)?.let { return it }
    val bitmap = runCatching {
        when (entry.category) {
            FileCategory.IMAGE -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(entry.path, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
                BitmapFactory.decodeFile(entry.path, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            FileCategory.VIDEO -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThumbnailUtils.createVideoThumbnail(File(entry.path), AndroidSize(px, px), null)
            } else null
            else -> null
        }
    }.getOrNull()
    if (bitmap != null) thumbnailCache.put(key, bitmap)
    return bitmap
}

/** Icône d'un élément ; pour les photos et vidéos en grand, une miniature encadrée de blanc. */
@Composable
fun EntryIcon(entry: FileEntry, size: Dp, allowThumbnail: Boolean) {
    val wantsThumb = allowThumbnail && (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO)
    if (!wantsThumb) return FileIcon(entry.category, size)
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    val thumb by produceState<ImageBitmap?>(null, entry.path, entry.lastModified, px) {
        value = withContext(Dispatchers.IO) { loadThumbnail(entry, px)?.asImageBitmap() }
    }
    val image = thumb
    if (image == null) {
        FileIcon(entry.category, size)
    } else {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            val ratio = image.width.toFloat() / image.height.coerceAtLeast(1)
            val frameW = if (ratio >= 1f) size else size * ratio
            val frameH = if (ratio >= 1f) size / ratio else size
            Image(
                image, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(frameW * 0.94f, frameH * 0.94f)
                    .shadow(3.dp)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFB0B8C0))
                    .padding(3.dp),
            )
        }
    }
}
