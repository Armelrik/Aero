package fr.meltech.aerofiles.ui.aero

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileCategory
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.HomeCategory
import fr.meltech.aerofiles.ui.theme.Aero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val folderPath: Path by lazy {
    Path().apply {
        // Dossier dessiné sur une grille de 24 × 24.
        moveTo(4.5f, 4.5f); lineTo(8.7f, 4.5f); lineTo(10.7f, 6.5f); lineTo(19.5f, 6.5f)
        quadraticTo(21.5f, 6.5f, 21.5f, 8.5f); lineTo(21.5f, 18f)
        quadraticTo(21.5f, 20f, 19.5f, 20f); lineTo(4.5f, 20f)
        quadraticTo(2.5f, 20f, 2.5f, 18f); lineTo(2.5f, 6.5f)
        quadraticTo(2.5f, 4.5f, 4.5f, 4.5f); close()
    }
}

/** Dossier jaune, comme dans l'app iPhone. */
@Composable
fun FolderGlyph(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(folderPath, Brush.verticalGradient(listOf(Aero.FolderLight, Aero.Folder), startY = 4.5f, endY = 20f))
            drawLine(Color.White.copy(alpha = 0.45f), Offset(3.2f, 8.2f), Offset(20.8f, 8.2f), strokeWidth = 0.5f)
        }
    }
}

data class BadgeStyle(val color: Color, val icon: ImageVector)

fun badgeStyle(entry: FileEntry): BadgeStyle = when (entry.extension) {
    "xls", "xlsx", "ods", "csv", "numbers" -> BadgeStyle(Color(0xFF1F9D55), Icons.Filled.TableChart)
    "ppt", "pptx", "odp", "key" -> BadgeStyle(Color(0xFFE0682B), Icons.Filled.Slideshow)
    "doc", "docx", "odt", "rtf", "pages" -> BadgeStyle(Color(0xFF2F6FDB), Icons.Filled.Description)
    "json", "xml", "html", "htm", "css", "js", "kt", "java", "py", "yml", "yaml" -> BadgeStyle(Color(0xFF5B5BE0), Icons.Filled.Code)
    else -> when (entry.category) {
        FileCategory.PDF -> BadgeStyle(Color(0xFFD93636), Icons.Filled.PictureAsPdf)
        FileCategory.IMAGE -> BadgeStyle(Color(0xFF45B649), Icons.Filled.Image)
        FileCategory.VIDEO -> BadgeStyle(Color(0xFF7B4FE0), Icons.Filled.PlayArrow)
        FileCategory.AUDIO -> BadgeStyle(Color(0xFFE0457B), Icons.Filled.MusicNote)
        FileCategory.ARCHIVE -> BadgeStyle(Color(0xFFE8A31C), Icons.Filled.Inventory2)
        FileCategory.APK -> BadgeStyle(Color(0xFF2BB673), Icons.Filled.Android)
        FileCategory.TEXT -> BadgeStyle(Color(0xFF3B82F6), Icons.Filled.TextSnippet)
        FileCategory.DOCUMENT -> BadgeStyle(Color(0xFF2F6FDB), Icons.Filled.Description)
        else -> BadgeStyle(Color(0xFF7D8A8F), Icons.AutoMirrored.Filled.InsertDriveFile)
    }
}

fun categoryStyle(category: HomeCategory): BadgeStyle = when (category) {
    HomeCategory.DOCUMENTS -> BadgeStyle(Color(0xFF2F7DE0), Icons.AutoMirrored.Filled.InsertDriveFile)
    HomeCategory.IMAGES -> BadgeStyle(Color(0xFF45B649), Icons.Filled.Image)
    HomeCategory.VIDEOS -> BadgeStyle(Color(0xFF7B4FE0), Icons.Filled.PlayArrow)
    HomeCategory.AUDIO -> BadgeStyle(Color(0xFFE0457B), Icons.Filled.MusicNote)
    HomeCategory.ARCHIVES -> BadgeStyle(Color(0xFFE8A31C), Icons.Filled.Inventory2)
    HomeCategory.APPS -> BadgeStyle(Color(0xFF2BB673), Icons.Filled.Android)
    HomeCategory.OTHERS -> BadgeStyle(Color(0xFF8E9599), Icons.Filled.MoreHoriz)
}

/** Pastille colorée avec reflet, icône blanche et éventuellement l'extension. */
@Composable
fun Badge(color: Color, icon: ImageVector, size: Dp, label: String? = null, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.18f), color, lerp(color, Color.Black, 0.12f))))
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.28f), 0.45f to Color.Transparent))
            .border(0.5.dp, Color.White.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null && size >= 36.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.42f))
                Text(label, color = Color.White.copy(alpha = 0.95f), fontSize = (size.value * 0.2f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, lineHeight = (size.value * 0.22f).sp)
            }
        } else {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
        }
    }
}

private fun lerp(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t,
    a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t,
    a.alpha,
)

private val thumbnails = LruCache<String, ImageBitmap>(120)

private fun loadThumbnail(path: String, target: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}

/** Icône d'un élément : dossier, miniature pour les images, pastille sinon. */
@Composable
fun EntryIcon(entry: FileEntry, size: Dp, modifier: Modifier = Modifier) {
    if (entry.isDirectory) {
        FolderGlyph(size, modifier)
        return
    }
    if (entry.category == FileCategory.IMAGE) {
        val key = "${entry.path}@${entry.lastModified}"
        val thumb by produceState(thumbnails.get(key), key) {
            if (value == null) value = withContext(Dispatchers.IO) { runCatching { loadThumbnail(entry.path, 160) }.getOrNull() }?.also { thumbnails.put(key, it) }
        }
        thumb?.let {
            Image(
                it, null, contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.2f)).border(0.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(size * 0.2f)),
            )
            return
        }
    }
    val style = badgeStyle(entry)
    val label = entry.extension.uppercase().takeIf { it.isNotEmpty() && it.length <= 4 }
    Badge(style.color, style.icon, size, label, modifier)
}

/** Cercle de sélection : vide, ou coche lime. */
@Composable
fun SelectionCircle(selected: Boolean, modifier: Modifier = Modifier) {
    if (selected) {
        Box(modifier.size(26.dp).clip(CircleShape).background(Aero.Lime), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, null, tint = Color(0xFF0B3020), modifier = Modifier.size(18.dp))
        }
    } else {
        Box(modifier.size(26.dp).border(1.8.dp, Color.White.copy(alpha = 0.45f), CircleShape))
    }
}

/** Anneau d'occupation du stockage (turquoise vers lime). */
@Composable
fun StorageRing(fraction: Float, size: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.width * 0.13f
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                Brush.sweepGradient(listOf(Aero.Lime, Aero.Turquoise, Aero.Emerald, Aero.Lime)),
                -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
        Box(Modifier.padding(8.dp)) { content() }
    }
}
