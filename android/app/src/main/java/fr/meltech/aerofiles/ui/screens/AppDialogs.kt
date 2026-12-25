package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.BuildConfig
import fr.meltech.aerofiles.R
import fr.meltech.aerofiles.data.FileRepository
import fr.meltech.aerofiles.data.formatLongDate
import fr.meltech.aerofiles.data.formatSizeWithBytes
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.aero.Badge
import fr.meltech.aerofiles.ui.aero.EntryIcon
import fr.meltech.aerofiles.ui.aero.GlassButton
import fr.meltech.aerofiles.ui.aero.GlassDialog
import fr.meltech.aerofiles.ui.aero.GlassTextField
import fr.meltech.aerofiles.ui.theme.Aero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val PUBLISHER = "Meltech-France"

@Composable
fun AppDialogs(vm: AppViewModel) {
    vm.operation?.let { op ->
        GlassDialog(onDismiss = {}, title = "${op.title} en cours…", buttons = {
            Spacer(Modifier.weight(1f))
            GlassButton("Annuler", { vm.cancelOperation() })
        }) {
            val p = op.progress
            Text(p?.currentName ?: "Préparation…", color = Aero.Secondary, fontSize = 14.sp, maxLines = 1)
            if (p != null && p.total > 0) {
                LinearProgressIndicator(
                    progress = { p.done.toFloat() / p.total },
                    color = Aero.Lime, trackColor = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                )
                Text("${p.done} sur ${p.total}", color = Aero.Secondary, fontSize = 13.sp)
            } else {
                LinearProgressIndicator(color = Aero.Lime, trackColor = Color.White.copy(alpha = 0.15f), modifier = Modifier.fillMaxWidth())
            }
        }
        return
    }
    when (val d = vm.dialog) {
        null -> Unit
        is DialogUi.NewFolder -> NameDialog("Nouveau dossier", vm.suggestedFolderName(d.browser), "Créer", { vm.dialog = null }) { vm.createFolder(d.browser, it) }
        is DialogUi.Rename -> NameDialog("Renommer", d.entry.name, "Renommer", { vm.dialog = null }) { vm.rename(d.entry, it) }
        is DialogUi.ConfirmDelete -> {
            val one = d.entries.singleOrNull()
            GlassDialog(
                onDismiss = { vm.dialog = null },
                title = if (one != null) "Supprimer « ${one.name} » ?" else "Supprimer ${pluralize(d.entries.size, "élément")} ?",
                icon = { Badge(Aero.Danger, Icons.Filled.DeleteOutline, 40.dp) },
                buttons = {
                    GlassButton("Annuler", { vm.dialog = null }, Modifier.weight(1f))
                    GlassButton("Supprimer", { vm.confirmDelete(d) }, Modifier.weight(1f), destructive = true)
                },
            ) {
                Text("Android n'a pas de corbeille : la suppression est définitive.", color = Aero.Secondary, fontSize = 15.sp)
            }
        }
        is DialogUi.Properties -> {
            val e = d.entry
            val stats by produceState<FileRepository.FolderStats?>(null, e.path) {
                if (e.isDirectory) value = withContext(Dispatchers.IO) { FileRepository.folderStats(e.file) { false } }
            }
            GlassDialog(onDismiss = { vm.dialog = null }, title = e.name, icon = { EntryIcon(e, 44.dp) }, buttons = {
                Spacer(Modifier.weight(1f))
                GlassButton("OK", { vm.dialog = null })
            }) {
                Property("Type", e.typeLabel)
                Property("Emplacement", e.file.parent ?: "/")
                Property(
                    "Taille",
                    if (e.isDirectory) stats?.let { "${formatSizeWithBytes(it.bytes)}\n${pluralize(it.files, "fichier")}, ${pluralize(it.folders, "dossier")}" } ?: "Calcul…"
                    else formatSizeWithBytes(e.size),
                )
                Property("Modifié le", formatLongDate(e.lastModified))
            }
        }
        is DialogUi.Message -> GlassDialog(
            onDismiss = { vm.dialog = null }, title = d.title,
            icon = { Badge(Aero.Emerald, Icons.Filled.Info, 36.dp) },
            buttons = { Spacer(Modifier.weight(1f)); GlassButton("OK", { vm.dialog = null }) },
        ) { Text(d.text, color = Aero.Secondary, fontSize = 15.sp) }
        DialogUi.Settings -> GlassDialog(onDismiss = { vm.dialog = null }, title = "Réglages", buttons = {
            Spacer(Modifier.weight(1f)); GlassButton("Terminé", { vm.dialog = null })
        }) {
            Toggle("Afficher les fichiers cachés", vm.showHidden, vm::updateShowHidden)
            Toggle("Afficher les extensions", vm.showExtensions, vm::updateShowExtensions)
        }
        DialogUi.About -> GlassDialog(onDismiss = { vm.dialog = null }, title = "AERO Files", icon = {
            Image(painterResource(R.drawable.aero_icon), null, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
        }, buttons = { Spacer(Modifier.weight(1f)); GlassButton("OK", { vm.dialog = null }) }) {
            Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", color = Color.White, fontSize = 15.sp)
            Text("Édité par $PUBLISHER", color = Aero.Secondary, fontSize = 15.sp)
            Text("© 2026 $PUBLISHER. Tous droits réservés.", color = Aero.Secondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Property(label: String, value: String) {
    Column {
        Text(label, color = Aero.Secondary, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Aero.Emerald, checkedThumbColor = Color.White))
    }
}

@Composable
private fun NameDialog(title: String, initial: String, action: String, onDismiss: () -> Unit, onConfirm: (String) -> String?) {
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    GlassDialog(onDismiss = onDismiss, title = title, buttons = {
        GlassButton("Annuler", onDismiss, Modifier.weight(1f))
        GlassButton(action, { error = onConfirm(name) }, Modifier.weight(1f), enabled = name.isNotBlank())
    }) {
        GlassTextField(name, { name = it; error = null }, Modifier.fillMaxWidth().focusRequester(focus), onDone = { error = onConfirm(name) })
        error?.let { Text(it, color = Aero.Danger, fontSize = 14.sp) }
    }
}
