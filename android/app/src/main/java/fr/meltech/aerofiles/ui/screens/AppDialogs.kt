package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.BuildConfig
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.FileRepository
import fr.meltech.aerofiles.data.formatLongDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.formatSizeWithBytes
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.theme.GlassColors
import fr.meltech.aerofiles.ui.theme.Vista
import fr.meltech.aerofiles.ui.vista.AeroDialog
import fr.meltech.aerofiles.ui.vista.EntryIcon
import fr.meltech.aerofiles.ui.vista.GroupHeader
import fr.meltech.aerofiles.ui.vista.VistaButton
import fr.meltech.aerofiles.ui.vista.VistaCheckbox
import fr.meltech.aerofiles.ui.vista.VistaProgressBar
import fr.meltech.aerofiles.ui.vista.VistaTextField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

const val PUBLISHER = "Meltech-France"

@Composable
fun AppDialogs(vm: AppViewModel) {
    vm.operation?.let { op ->
        AeroDialog(op.title, onDismiss = {}, footer = if (op.cancelable) {
            { VistaButton("Annuler") { vm.cancelOperation() } }
        } else null) {
            val p = op.progress
            Text(if (p?.currentName.isNullOrEmpty()) "Préparation…" else "Nom : ${p?.currentName}", fontSize = 14.sp, color = Vista.Text, maxLines = 1)
            Spacer(Modifier.height(10.dp))
            VistaProgressBar(if (p == null || p.total == 0) null else p.done.toFloat() / p.total)
            Spacer(Modifier.height(8.dp))
            if (p != null) Text("${p.done} sur ${pluralize(p.total, "élément")}", fontSize = 12.sp, color = Vista.TextSecondary)
        }
        return
    }
    when (val dialog = vm.dialog) {
        null -> Unit
        is DialogUi.NewFolder -> NameDialog("Nouveau dossier", "Nom du dossier :", dialog.suggested, { vm.dialog = null }) {
            vm.createFolder(dialog.windowId, it)
        }
        is DialogUi.Rename -> NameDialog("Renommer", "Nouveau nom :", dialog.entry.name, { vm.dialog = null }) {
            vm.rename(dialog.windowId, dialog.entry, it)
        }
        is DialogUi.ConfirmDelete -> {
            val single = dialog.entries.singleOrNull()
            AeroDialog(
                if (single == null) "Supprimer plusieurs éléments" else if (single.isDirectory) "Supprimer le dossier" else "Supprimer le fichier",
                onDismiss = { vm.dialog = null },
                footer = {
                    VistaButton("Oui", isDefault = true) { vm.confirmDelete(dialog) }
                    VistaButton("Non") { vm.dialog = null }
                },
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Warning, null, tint = Color(0xFFE0A000), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            when {
                                single == null -> "Voulez-vous vraiment supprimer définitivement ces ${dialog.entries.size} éléments ?"
                                single.isDirectory -> "Voulez-vous vraiment supprimer définitivement ce dossier et tout son contenu ?"
                                else -> "Voulez-vous vraiment supprimer définitivement ce fichier ?"
                            },
                            fontSize = 14.sp, color = Vista.Text,
                        )
                        if (single != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EntryIcon(single, 40.dp, allowThumbnail = true)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(single.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Vista.Text)
                                    Text(single.typeLabel, fontSize = 12.sp, color = Vista.TextSecondary)
                                    if (!single.isDirectory) Text("Taille : ${formatSize(single.size)}", fontSize = 12.sp, color = Vista.TextSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Android n'a pas de corbeille : cette suppression est irréversible.", fontSize = 12.sp, color = Vista.TextSecondary)
                    }
                }
            }
        }
        is DialogUi.Properties -> PropertiesDialog(dialog.entry, vm.showHidden) { vm.dialog = null }
        is DialogUi.Message -> AeroDialog(dialog.title, onDismiss = { vm.dialog = null }, footer = {
            VistaButton("OK", isDefault = true) { vm.dialog = null }
        }) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Warning, null, tint = Color(0xFFE0A000), modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Text(dialog.text, fontSize = 14.sp, color = Vista.Text)
            }
        }
        DialogUi.Personalization -> PersonalizationDialog(vm)
        DialogUi.About -> AboutDialog { vm.dialog = null }
    }
}

@Composable
private fun NameDialog(title: String, label: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AeroDialog(title, onDismiss = onDismiss, footer = {
        VistaButton("OK", isDefault = true, enabled = text.isNotBlank()) { onConfirm(text) }
        VistaButton("Annuler", onClick = onDismiss)
    }) {
        Text(label, fontSize = 14.sp, color = Vista.Text)
        Spacer(Modifier.height(6.dp))
        VistaTextField(text, { text = it }, Modifier.fillMaxWidth().focusRequester(focus), italicPlaceholder = false, onDone = {
            if (text.isNotBlank()) onConfirm(text)
        })
    }
}

@Composable
private fun PropertiesDialog(entry: FileEntry, showHidden: Boolean, onDismiss: () -> Unit) {
    val stats by produceState<FileRepository.FolderStats?>(null, entry.path) {
        if (entry.isDirectory) value = withContext(Dispatchers.IO) { FileRepository.folderStats(entry.file) { false } }
    }
    AeroDialog("Propriétés de ${entry.name}", onDismiss = onDismiss, footer = {
        VistaButton("OK", isDefault = true, onClick = onDismiss)
    }) {
        // Onglet « Général ».
        Row {
            Box(
                Modifier
                    .border(1.dp, Color(0xFF898C95), RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) { Text("Général", fontSize = 13.sp, color = Vista.Text) }
        }
        Column(Modifier.border(1.dp, Color(0xFF898C95)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EntryIcon(entry, 40.dp, allowThumbnail = true)
                Spacer(Modifier.width(12.dp))
                Text(entry.name, fontSize = 14.sp, color = Vista.Text, modifier = Modifier
                    .border(1.dp, Vista.FieldBorder).padding(horizontal = 6.dp, vertical = 4.dp).fillMaxWidth())
            }
            Separator()
            PropertyRow("Type", entry.typeLabel)
            PropertyRow("Emplacement", File(entry.path).parent ?: "/")
            if (entry.isDirectory) {
                PropertyRow("Taille", stats?.let { formatSizeWithBytes(it.bytes) } ?: "Calcul…")
                PropertyRow("Contenu", stats?.let { "${pluralize(it.files, "fichier")}, ${pluralize(it.folders, "dossier")}" } ?: "Calcul…")
            } else {
                PropertyRow("Taille", formatSizeWithBytes(entry.size))
            }
            Separator()
            PropertyRow("Modifié le", formatLongDate(entry.lastModified))
            Separator()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Attributs :", fontSize = 13.sp, color = Vista.Text, modifier = Modifier.width(110.dp))
                VistaCheckbox(!entry.file.canWrite(), "Lecture seule") {}
                Spacer(Modifier.width(10.dp))
                VistaCheckbox(entry.isHidden, "Caché") {}
            }
        }
    }
}

@Composable
private fun Separator() = Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(Color(0xFFD5DFE5)))

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("$label :", fontSize = 13.sp, color = Vista.Text, modifier = Modifier.width(110.dp))
        Text(value, fontSize = 13.sp, color = Vista.Text)
    }
}

@Composable
private fun PersonalizationDialog(vm: AppViewModel) {
    AeroDialog("Couleur et apparence des fenêtres", onDismiss = { vm.dialog = null }, footer = {
        VistaButton("OK", isDefault = true) { vm.dialog = null }
    }) {
        Text("Vous pouvez modifier la couleur des fenêtres, du menu Démarrer et de la barre des tâches.", fontSize = 13.sp, color = Vista.Text)
        Spacer(Modifier.height(12.dp))
        GlassColors.chunked(5).forEachIndexed { row, colors ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                colors.forEachIndexed { col, glass ->
                    val index = row * 5 + col
                    val selected = index == vm.glassColorIndex
                    Box(
                        Modifier
                            .size(48.dp)
                            .border(2.dp, if (selected) Color(0xFF3399FF) else Color.Transparent, RoundedCornerShape(5.dp))
                            .padding(4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.verticalGradient(
                                0f to lerp(glass.color, Color.White, 0.55f), 0.5f to lerp(glass.color, Color.White, 0.15f),
                                0.51f to glass.color, 1f to lerp(glass.color, Color.Black, 0.2f),
                            ))
                            .border(1.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                            .clickable { vm.updateGlassColor(index) },
                    )
                }
            }
        }
        Text("Couleur actuelle : ${GlassColors.getOrElse(vm.glassColorIndex) { GlassColors[0] }.name}", fontSize = 13.sp, color = Vista.Text)
        VistaCheckbox(vm.transparency, "Activer la transparence") { vm.updateTransparency(it) }
        Spacer(Modifier.height(6.dp))
        GroupHeader("Options des dossiers")
        VistaCheckbox(vm.showHidden, "Afficher les fichiers et dossiers cachés") { vm.updateShowHidden(it) }
        VistaCheckbox(vm.showExtensions, "Afficher les extensions des fichiers") { vm.updateShowExtensions(it) }
        VistaCheckbox(vm.showDetailsPane, "Afficher le volet des détails") { vm.updateShowDetailsPane(it) }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AeroDialog("À propos d'AERO Files", onDismiss = onDismiss, footer = {
        VistaButton("OK", isDefault = true, onClick = onDismiss)
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StartOrb(size = 56.dp) {}
            Spacer(Modifier.width(14.dp))
            Column {
                Text("AERO Files", fontSize = 22.sp, color = Vista.Text, fontWeight = FontWeight.Light)
                Text("Gestionnaire de fichiers", fontSize = 13.sp, color = Vista.TextSecondary)
            }
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(1.dp).background(Color(0xFFD5DFE5)))
        Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", fontSize = 13.sp, color = Vista.Text)
        Text("© 2026 $PUBLISHER. Tous droits réservés.", fontSize = 13.sp, color = Vista.Text)
        Spacer(Modifier.height(10.dp))
        Text(
            "AERO Files fonctionne entièrement sur votre appareil : aucune donnée n'est envoyée sur Internet.",
            fontSize = 12.sp, color = Vista.TextSecondary,
        )
    }
}
