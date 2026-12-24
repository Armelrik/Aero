package fr.meltech.aerofiles.ui.vista

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.theme.Vista

/**
 * Fenêtre Aero : cadre de verre avec barre de titre et bouton Fermer,
 * contenu blanc, et pied gris pour les boutons.
 */
@Composable
fun AeroWindow(
    title: String,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAero.current
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .shadow(18.dp, shape)
            .clip(shape)
            .aeroGlass(style, 8.dp)
            .padding(start = 7.dp, end = 7.dp, bottom = 7.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.Top) {
            GlowText(title, Modifier.weight(1f).padding(top = 6.dp, start = 2.dp))
            if (onClose != null) {
                CaptionCloseOnly(onClose)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Black.copy(alpha = 0.45f))
                .background(Vista.Content)
        ) {
            Column(Modifier.padding(16.dp), content = content)
            if (footer != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Vista.DialogFooterLine))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Vista.DialogFooter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer,
                )
            }
        }
    }
}

@Composable
private fun CaptionCloseOnly(onClose: () -> Unit) {
    Box(Modifier.padding(top = 0.dp)) {
        androidx.compose.foundation.layout.Row(
            Modifier
                .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
        ) {
            CloseButtonOnly(onClose)
        }
    }
}

@Composable
private fun CloseButtonOnly(onClose: () -> Unit) {
    CaptionButtons(maximized = false, onMinimize = {}, onMaximize = {}, onClose = onClose, closeOnly = true)
}

/** Boîte de dialogue modale dans une fenêtre Aero. */
@Composable
fun AeroDialog(
    title: String,
    onDismiss: () -> Unit,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AeroWindow(
            title = title,
            onClose = onDismiss,
            modifier = Modifier.padding(16.dp).widthIn(max = 460.dp).fillMaxWidth(),
            footer = footer,
            content = content,
        )
    }
}

@Composable
fun DialogSpacer() = Spacer(Modifier.height(12.dp).width(1.dp))
