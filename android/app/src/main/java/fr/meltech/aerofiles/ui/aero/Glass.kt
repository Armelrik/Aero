package fr.meltech.aerofiles.ui.aero

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.meltech.aerofiles.ui.theme.Aero

private fun DrawScope.glow(cx: Float, cy: Float, rx: Float, ry: Float, color: Color) {
    scale(1f, ry / rx, pivot = Offset(cx, cy)) {
        drawCircle(
            Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset(cx, cy), radius = rx),
            radius = rx,
            center = Offset(cx, cy),
        )
    }
}

/** Fond « aurore » : halos émeraude, turquoise et lime sur vert nuit. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    Box(modifier.fillMaxSize().background(Aero.Night)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            glow(w, 0f, w * 0.85f, h * 0.38f, Aero.Emerald.copy(alpha = 0.85f))
            glow(w * 0.5f, 0f, w * 0.7f, h * 0.32f, Aero.Deep.copy(alpha = 0.9f))
            glow(w * 0.55f, h * 0.48f, w * 0.75f, h * 0.33f, Aero.Turquoise.copy(alpha = 0.32f))
            glow(0f, h * 0.5f, w * 0.65f, h * 0.28f, Aero.Deep.copy(alpha = 0.9f))
            glow(w * 0.5f, h, w * 0.85f, h * 0.33f, Aero.Emerald.copy(alpha = 0.55f))
            glow(w, h, w * 0.78f, h * 0.33f, Aero.Lime.copy(alpha = 0.5f))
            rotate(-28f, pivot = Offset(w / 2, h * 0.6f)) {
                drawRect(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.4f to Aero.Lime.copy(alpha = 0.16f),
                        0.6f to Aero.Sky.copy(alpha = 0.12f),
                        1f to Color.Transparent,
                        startX = -w * 0.2f,
                        endX = w * 1.2f,
                    ),
                    topLeft = Offset(-w * 0.2f, h * 0.6f - 50.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(w * 1.4f, 100.dp.toPx()),
                )
            }
        }
        content()
    }
}

/**
 * Verre AERO : dégradé blanc translucide, légère teinte de couleur,
 * liseré clair et reflet sur le bord haut.
 */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color? = null,
    strength: Float = 1f,
    borderColor: Color = Color.White.copy(alpha = 0.22f),
    borderWidth: Dp = 1.dp,
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.16f * strength),
            0.5f to (tint ?: Color.White).copy(alpha = if (tint != null) 0.12f * strength else 0.05f * strength),
            1f to (tint ?: Color.White).copy(alpha = if (tint != null) 0.14f * strength else 0.04f * strength),
        )
    )
    .background(Color(0xFF0B3A33).copy(alpha = 0.28f))
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.10f),
                0.02f to Color.Transparent,
            )
        )
    }
    .border(borderWidth, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), borderColor, borderColor.copy(alpha = 0.12f))), shape)

/** Panneau de liste (explorateur, double panneau). */
fun Modifier.glassPanel(active: Boolean = false, shape: Shape = RoundedCornerShape(20.dp)): Modifier = this
    .clip(shape)
    .background(Aero.Deep.copy(alpha = 0.35f))
    .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.12f), 0.25f to Color.Transparent))
    .border(
        if (active) 2.dp else 1.dp,
        if (active) Aero.Lime.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.18f),
        shape,
    )
