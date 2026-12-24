package fr.meltech.aerofiles.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.BuildConfig
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.vista.AuroraBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Écran de démarrage : aurore, sphère lumineuse, éditeur, version et numéro de build. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val glass = LocalAero.current.glass
    val reveal = remember { Animatable(0f) }
    val orb = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        launch { reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        launch { orb.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
        delay(2400)
        onFinished()
    }
    val transition = rememberInfiniteTransition(label = "splash")
    val sweep by transition.animateFloat(-0.35f, 1.1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "sweep")
    val halo by transition.animateFloat(0.6f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "halo")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onFinished)
    ) {
        AuroraBackground(Modifier.fillMaxSize().alpha(reveal.value), glass)
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(170.dp)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(listOf(glass.copy(alpha = 0.55f * halo), Color.Transparent)),
                            radius = size.minDimension / 2,
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                StartOrb(Modifier.scale(orb.value), size = 104.dp) {}
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "AERO Files",
                style = TextStyle(
                    color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light,
                    shadow = Shadow(glass, blurRadius = 24f),
                ),
                modifier = Modifier.alpha(reveal.value),
            )
            Spacer(Modifier.height(22.dp))
            // Barre de chargement : un segment lumineux qui défile.
            Box(
                Modifier
                    .width(150.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0A1418))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                    .drawBehind {
                        val seg = size.width * 0.3f
                        val x = sweep * (size.width + seg) - seg
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0xFF6CF08A), Color(0xFF2BBF5A), Color.Transparent),
                                startX = x, endX = x + seg,
                            ),
                            topLeft = Offset(x, 2f), size = Size(seg, size.height - 4f),
                        )
                    }
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 28.dp)
                .alpha(reveal.value),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Édité par $PUBLISHER", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            Text(
                "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
            )
        }
    }
}
