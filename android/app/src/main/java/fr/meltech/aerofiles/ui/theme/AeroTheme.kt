package fr.meltech.aerofiles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Palette AERO : émeraude, lime, turquoise sur fond vert nuit. */
object Aero {
    val Night = Color(0xFF031F24)
    val Deep = Color(0xFF0A4D38)
    val Emerald = Color(0xFF0FA86E)
    val Lime = Color(0xFF94E345)
    val Turquoise = Color(0xFF21C4CC)
    val Sky = Color(0xFF94D6F7)
    val Danger = Color(0xFFFF6B6B)
    val Secondary = Color(0x99EBEBF5)
    val Tertiary = Color(0x73EBEBF5)
    val Separator = Color(0x1FFFFFFF)
    val Folder = Color(0xFFF5B329)
    val FolderLight = Color(0xFFFFDB61)
}

@Composable
fun AeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Aero.Emerald,
            secondary = Aero.Lime,
            tertiary = Aero.Turquoise,
            background = Aero.Night,
            surface = Color(0xFF0B2E2C),
            onPrimary = Color.White,
            onBackground = Color.White,
            onSurface = Color.White,
            error = Aero.Danger,
        ),
        typography = Typography(),
        content = content,
    )
}
