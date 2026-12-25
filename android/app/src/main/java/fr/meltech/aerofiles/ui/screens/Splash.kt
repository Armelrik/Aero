package fr.meltech.aerofiles.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.BuildConfig
import fr.meltech.aerofiles.R
import fr.meltech.aerofiles.ui.aero.AuroraBackground
import fr.meltech.aerofiles.ui.theme.Aero
import kotlinx.coroutines.delay

/** Écran de démarrage : icône, nom, éditeur, version et build. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2400)
        onFinished()
    }
    val sweep by rememberInfiniteTransition(label = "splash").animateFloat(
        -0.4f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "sweep",
    )
    AuroraBackground(Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onFinished)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.aero_icon), null,
                Modifier.size(132.dp).shadow(30.dp, RoundedCornerShape(30.dp), ambientColor = Aero.Lime, spotColor = Aero.Lime).clip(RoundedCornerShape(30.dp)),
            )
            Spacer(Modifier.height(26.dp))
            Text("AERO Files", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Text("Gestionnaire de fichiers", color = Aero.Secondary, fontSize = 16.sp)
            Spacer(Modifier.height(28.dp))
            Box(Modifier.width(170.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.15f))) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(0.4f).offset(x = 170.dp * sweep)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, Aero.Lime, Aero.Turquoise, Color.Transparent))),
                )
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Édité par $PUBLISHER", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", color = Aero.Secondary, fontSize = 13.sp)
        }
    }
}
