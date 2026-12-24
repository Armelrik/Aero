package fr.meltech.aerofiles.ui.vista

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Fond d'écran « aurore » : rideaux de lumière verts et turquoise sur un ciel profond,
 * dans l'esprit des fonds d'écran Aero.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, accent: Color) {
    Box(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val sky = Brush.verticalGradient(
                0f to Color(0xFF01161B),
                0.45f to Color(0xFF03303A),
                0.75f to Color(0xFF02222B),
                1f to Color(0xFF010C10),
            )
            val glow = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(w * 0.62f, h * 0.55f),
                radius = maxOf(w, h) * 0.6f,
            )
            val green = Color(0xFF52E08F)
            val cyan = Color(0xFF3CC8E8)
            val rays = 160
            val stroke = w / rays * 1.6f
            onDrawBehind {
                drawRect(sky)
                drawRect(glow)
                for (band in 0..1) {
                    val phase = band * 1.7f
                    val baseY = h * (0.50f + band * 0.14f)
                    for (i in 0..rays) {
                        val t = i / rays.toFloat()
                        val x = w * t
                        val y = baseY + h * 0.10f * sin((t * 1.35f * PI + phase).toFloat())
                        val pulse = sin(i * 0.37f + phase).let { it * it }
                        val length = h * (0.12f + 0.16f * pulse) * (if (band == 0) 1f else 0.7f)
                        val color = lerp(green, cyan, t).copy(alpha = (0.10f + 0.22f * pulse) * (if (band == 0) 1f else 0.7f))
                        drawLine(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.75f to color,
                                1f to Color.Transparent,
                                startY = y - length,
                                endY = y + length * 0.25f,
                            ),
                            start = Offset(x, y - length),
                            end = Offset(x, y + length * 0.25f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // Reflet diagonal discret.
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = 0.05f),
                        1f to Color.Transparent,
                        start = Offset(0f, h * 0.2f),
                        end = Offset(w, h * 0.5f),
                    )
                )
            }
        }
    )
}
