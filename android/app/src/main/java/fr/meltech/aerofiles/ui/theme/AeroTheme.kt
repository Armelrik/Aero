package fr.meltech.aerofiles.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Couleurs des fenêtres, comme le panneau « Couleur et apparence des fenêtres ». */
data class GlassColor(val name: String, val color: Color)

val GlassColors = listOf(
    GlassColor("Émeraude", Color(0xFF1D9A74)),
    GlassColor("Turquoise", Color(0xFF1FA3B5)),
    GlassColor("Ciel", Color(0xFF4F8FC7)),
    GlassColor("Graphite", Color(0xFF5B6670)),
    GlassColor("Lime", Color(0xFF7DBF3A)),
    GlassColor("Cobalt", Color(0xFF2F5FBF)),
    GlassColor("Violet", Color(0xFF7A5BB8)),
    GlassColor("Fuchsia", Color(0xFFC0508F)),
    GlassColor("Ambre", Color(0xFFD9822B)),
)

/** Palette « Aero » : verre teinté, zones de contenu claires, sélection bleutée. */
@Immutable
data class AeroStyle(val glass: Color, val transparent: Boolean) {
    /** Remplissage du verre (cadre des fenêtres, barre de titre). */
    val glassFill: Color = if (transparent) glass.copy(alpha = 0.50f) else lerp(glass, Color(0xFF2B3236), 0.35f)
    val glassDeep: Color = lerp(glass, Color.Black, 0.45f)
    val commandTop: Color = lerp(glass, Color(0xFF0E1A20), 0.42f)
    val commandBottom: Color = lerp(glass, Color(0xFF050A0D), 0.68f)
}

object Vista {
    val Content = Color.White
    val Text = Color(0xFF000000)
    val TextSecondary = Color(0xFF5E6B78)
    val Link = Color(0xFF0066CC)
    val GroupHeader = Color(0xFF1E3287)
    val GroupLine = Color(0xFFA3B5DC)
    val HeaderText = Color(0xFF4C607A)
    val HeaderTop = Color(0xFFFFFFFF)
    val HeaderBottom = Color(0xFFF1F4F8)
    val HeaderSeparator = Color(0xFFD5DDE6)

    val SelectionTop = Color(0xFFDCEBFC)
    val SelectionBottom = Color(0xFFC1DBFC)
    val SelectionBorder = Color(0xFF7DA2CE)
    val HotTop = Color(0xFFF2F8FE)
    val HotBottom = Color(0xFFE1EEFC)
    val HotBorder = Color(0xFFB8D6FB)

    val NavPaneTop = Color(0xFFF4F8FC)
    val NavPaneBottom = Color(0xFFE3ECF7)
    val DetailsTop = Color(0xFFF7FAFD)
    val DetailsBottom = Color(0xFFD9E4F2)
    val DetailsBorder = Color(0xFFB6C7DD)

    val DialogFooter = Color(0xFFF0F0F0)
    val DialogFooterLine = Color(0xFFDFDFDF)
    val FieldBorder = Color(0xFFABADB3)
    val FieldBorderLight = Color(0xFFE2E3EA)

    val ButtonTop1 = Color(0xFFF2F2F2)
    val ButtonTop2 = Color(0xFFEBEBEB)
    val ButtonBottom1 = Color(0xFFDDDDDD)
    val ButtonBottom2 = Color(0xFFCFCFCF)
    val ButtonBorder = Color(0xFF707070)
    val ButtonDefaultBorder = Color(0xFF3C7FB1)
    val ButtonHotTop1 = Color(0xFFEAF6FD)
    val ButtonHotTop2 = Color(0xFFD9F0FC)
    val ButtonHotBottom1 = Color(0xFFBEE6FD)
    val ButtonHotBottom2 = Color(0xFFA7D9F5)

    val ProgressTop = Color(0xFF5CE35E)
    val ProgressBottom = Color(0xFF1EA21F)
    val CapacityTop = Color(0xFF5BC7EA)
    val CapacityBottom = Color(0xFF1B86C2)
    val CapacityFullTop = Color(0xFFEE6A6A)
    val CapacityFullBottom = Color(0xFFC41B1B)

    val CloseTop = Color(0xFFE8A29B)
    val CloseBottom = Color(0xFFC0392B)
    val Taskbar = Color(0xFF0A0F12)
}

val LocalAero = staticCompositionLocalOf { AeroStyle(GlassColors[0].color, true) }

@Composable
fun AeroTheme(glassIndex: Int, transparent: Boolean, content: @Composable () -> Unit) {
    val glass = GlassColors.getOrElse(glassIndex) { GlassColors[0] }.color
    CompositionLocalProvider(LocalAero provides AeroStyle(glass, transparent), content = content)
}
