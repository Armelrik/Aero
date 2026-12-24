package fr.meltech.aerofiles.ui.vista

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.theme.AeroStyle

/**
 * Verre Aero : teinte translucide, reflet brillant sur la moitié haute, stries diagonales,
 * liseré blanc intérieur et bord sombre extérieur.
 */
fun Modifier.aeroGlass(style: AeroStyle, corner: Dp = 0.dp, topCornersOnly: Boolean = false): Modifier =
    drawWithContent {
        val r = corner.toPx()
        drawGlass(style, r, topCornersOnly)
        drawContent()
    }

fun DrawScope.drawGlass(style: AeroStyle, radius: Float, topCornersOnly: Boolean = false) {
    val w = size.width
    val h = size.height
    val cr = CornerRadius(radius, radius)
    fun rect(brush: Brush) {
        if (topCornersOnly && radius > 0f) {
            drawRoundRect(brush, cornerRadius = cr, size = Size(w, minOf(h, radius * 2)))
            drawRect(brush, topLeft = Offset(0f, radius), size = Size(w, h - radius))
        } else {
            drawRoundRect(brush, cornerRadius = cr)
        }
    }
    rect(Brush.verticalGradient(listOf(style.glassFill, style.glassFill)))
    // Reflet vitré : brillant en haut, qui s'estompe vers le milieu.
    rect(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.34f),
            0.45f to Color.White.copy(alpha = 0.10f),
            0.5f to Color.White.copy(alpha = 0.02f),
            1f to Color.Black.copy(alpha = 0.10f),
            endY = maxOf(h, 1f),
        )
    )
    // Stries diagonales, comme les reflets du verre Aero.
    val streak = Color.White.copy(alpha = 0.07f)
    var x = -h
    var i = 0
    while (x < w) {
        val width = if (i % 3 == 0) 18f else 7f
        drawLine(streak, Offset(x, h), Offset(x + h * 0.6f, 0f), strokeWidth = width)
        x += if (i % 2 == 0) 46f else 110f
        i++
    }
    // Bord extérieur sombre + liseré intérieur clair.
    drawRoundRect(Color.Black.copy(alpha = 0.55f), cornerRadius = cr, style = Stroke(1.5f))
    drawRoundRect(
        Color.White.copy(alpha = 0.45f),
        topLeft = Offset(1.5f, 1.5f),
        size = Size(w - 3f, h - 3f),
        cornerRadius = CornerRadius(maxOf(radius - 1.5f, 0f), maxOf(radius - 1.5f, 0f)),
        style = Stroke(1f),
    )
}

/** Brillance « gel » des boutons et barres : deux dégradés, haut clair et bas plus soutenu. */
fun glossBrush(top1: Color, top2: Color, bottom1: Color, bottom2: Color): Brush = Brush.verticalGradient(
    0f to top1, 0.5f to top2, 0.5001f to bottom1, 1f to bottom2,
)

/** Texte de barre de titre : noir sur un halo blanc, l'effet « glow » des fenêtres Aero. */
@Composable
fun GlowText(text: String, modifier: Modifier = Modifier, fontSize: Int = 15, bold: Boolean = false) {
    Box(
        modifier.drawBehind {
            drawRoundRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = maxOf(size.width, size.height) * 0.62f,
                ),
                topLeft = Offset(-12f, -6f),
                size = Size(size.width + 24f, size.height + 12f),
                cornerRadius = CornerRadius(size.height, size.height),
            )
        },
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text,
            modifier = Modifier.padding(horizontal = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                color = Color.Black,
                fontSize = fontSize.sp,
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                shadow = Shadow(Color.White, blurRadius = 14f),
            ),
        )
    }
}
