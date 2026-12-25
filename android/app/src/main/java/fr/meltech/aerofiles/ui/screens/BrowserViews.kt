package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.FileRepository
import fr.meltech.aerofiles.data.SortKey
import fr.meltech.aerofiles.data.SortSpec
import fr.meltech.aerofiles.data.formatShortDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.Browser
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.FileActions
import fr.meltech.aerofiles.ui.aero.EmptyMessage
import fr.meltech.aerofiles.ui.aero.FileRow
import fr.meltech.aerofiles.ui.aero.GlassIconButton
import fr.meltech.aerofiles.ui.aero.GlassMenu
import fr.meltech.aerofiles.ui.aero.GlassMenuItem
import fr.meltech.aerofiles.ui.aero.RowDivider
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.aero.glassPanel
import fr.meltech.aerofiles.ui.theme.Aero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Sous-titre d'une ligne : nombre d'éléments, ou taille et date. */
@Composable
fun entrySubtitle(entry: FileEntry, showHidden: Boolean, withDate: Boolean = true): String {
    if (!entry.isDirectory) return if (withDate) "${formatSize(entry.size)} • ${formatShortDate(entry.lastModified)}" else formatSize(entry.size)
    val count by produceState<Int?>(null, entry.path, entry.lastModified) {
        value = withContext(Dispatchers.IO) { runCatching { FileRepository.childCount(File(entry.path), showHidden) }.getOrNull() }
    }
    return count?.let { pluralize(it, "élément") } ?: "Dossier"
}

/** Précédent, Suivant, fil d'Ariane et menu « … ». */
@Composable
fun BrowserNavRow(vm: AppViewModel, b: Browser, compact: Boolean = false, onOpenProperties: () -> Unit = {}) {
    val size = if (compact) 38.dp else 44.dp
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Précédent", { vm.back(b) }, size = size, enabled = b.canBack, tint = null)
        GlassIconButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Suivant", { vm.forward(b) }, size = size, enabled = b.canForward, tint = null)
        Breadcrumb(vm, b, Modifier.weight(1f).height(size), compact)
        BrowserMenuButton(vm, b, size)
    }
}

@Composable
private fun Breadcrumb(vm: AppViewModel, b: Browser, modifier: Modifier, compact: Boolean) {
    val parts = vm.breadcrumb(b.path)
    val scroll = rememberScrollState()
    LaunchedEffect(b.path, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Box(modifier.glass(RoundedCornerShape(22.dp)), contentAlignment = Alignment.CenterStart) {
        Row(Modifier.horizontalScroll(scroll).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            parts.forEachIndexed { i, (name, path) ->
                val last = i == parts.lastIndex
                if (i > 0) Text("›", color = Aero.Tertiary, fontSize = if (compact) 14.sp else 16.sp, modifier = Modifier.padding(horizontal = 6.dp))
                if (i == 0 && !last) {
                    Icon(
                        if (vm.volumes.firstOrNull { it.path == path }?.removable == true) Icons.Filled.SdStorage else Icons.Filled.PhoneAndroid,
                        name, tint = Color.White, modifier = Modifier.size(if (compact) 18.dp else 20.dp).clickable { vm.navigate(b, path) },
                    )
                    return@forEachIndexed
                }
                Text(
                    name,
                    color = Color.White,
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = if (last) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    modifier = Modifier.clickable(enabled = !last) { vm.navigate(b, path) },
                )
            }
        }
    }
}

@Composable
private fun BrowserMenuButton(vm: AppViewModel, b: Browser, size: androidx.compose.ui.unit.Dp) {
    var open by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    Box {
        GlassIconButton(Icons.Filled.MoreHoriz, "Plus d'actions", { open = true }, size = size)
        GlassMenu(open, { open = false }) {
            GlassMenuItem("Nouveau dossier", Icons.Filled.CreateNewFolder, { open = false; vm.dialog = DialogUi.NewFolder(b) })
            vm.clipboard?.let { clip ->
                GlassMenuItem("Coller ${pluralize(clip.paths.size, "élément")}", Icons.Filled.ContentPaste, { open = false; vm.paste(b) })
            }
            GlassMenuItem("Sélectionner", Icons.Filled.CheckCircle, { open = false; b.selectionMode = true })
            GlassMenuItem("Tout sélectionner", Icons.Filled.SelectAll, { open = false; vm.selectAll(b) }, enabled = b.entries.isNotEmpty())
            GlassMenuItem("Trier par…", Icons.Filled.SortByAlpha, { open = false; sortOpen = true })
            GlassMenuItem("Actualiser", Icons.Filled.Refresh, { open = false; vm.load(b) })
        }
        GlassMenu(sortOpen, { sortOpen = false }) {
            SortKey.entries.forEach { key ->
                val current = b.sort.key == key
                GlassMenuItem(
                    key.label + if (current) (if (b.sort.ascending) "  ↑" else "  ↓") else "",
                    null,
                    { sortOpen = false; vm.setSort(b, SortSpec(key, if (current) !b.sort.ascending else key == SortKey.NAME || key == SortKey.TYPE)) },
                )
            }
        }
    }
}

/** Liste des éléments d'un dossier, dans un panneau en verre. */
@Composable
fun BrowserList(vm: AppViewModel, b: Browser, modifier: Modifier = Modifier, compact: Boolean = false, active: Boolean = false, checkboxes: Boolean = false, onActivate: () -> Unit = {}) {
    val context = LocalContext.current
    Box(modifier.glassPanel(active)) {
        when {
            b.error != null -> EmptyMessage(b.error!!, Modifier.align(Alignment.Center), Icons.Filled.FolderOff)
            b.loading && b.entries.isEmpty() -> CircularProgressIndicator(color = Aero.Lime, modifier = Modifier.align(Alignment.Center).size(32.dp))
            b.entries.isEmpty() -> EmptyMessage("Ce dossier est vide.", Modifier.align(Alignment.Center))
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 2.dp)) {
                itemsIndexed(b.entries, key = { _, e -> e.path }) { i, entry ->
                    Column {
                        FileRow(
                            entry = entry,
                            name = vm.displayName(entry),
                            subtitle = entrySubtitle(entry, vm.showHidden, withDate = !compact),
                            selectionMode = b.selectionMode || checkboxes,
                            selected = entry.path in b.selection,
                            compact = compact,
                            onClick = {
                                onActivate()
                                when {
                                    b.selectionMode -> vm.toggle(b, entry)
                                    entry.isDirectory -> vm.navigate(b, entry.path)
                                    checkboxes -> vm.toggle(b, entry, enterMode = false)
                                    else -> FileActions.open(context, entry)?.let { vm.showMessage("Ouverture impossible", it) }
                                }
                            },
                            onLongClick = {
                                onActivate()
                                vm.toggle(b, entry, enterMode = !checkboxes)
                            },
                        )
                        if (i < b.entries.lastIndex) RowDivider()
                    }
                }
            }
        }
    }
}

/** Barre d'actions sur la sélection : copier, couper, plus, partager, supprimer, OK. */
@Composable
fun SelectionBar(vm: AppViewModel, b: Browser, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val selected = b.selectedEntries
    var more by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(RoundedCornerShape(30.dp), tint = Aero.Emerald).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            if (selected.isEmpty()) "Aucune\nsélection" else "${selected.size}\nsélectionné(s)",
            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp,
            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        val has = selected.isNotEmpty()
        GlassIconButton(Icons.Filled.ContentCopy, "Copier", { vm.copy(selected, move = false); vm.endSelection(b) }, size = 40.dp, enabled = has, tint = null)
        GlassIconButton(Icons.Filled.ContentCut, "Couper", { vm.copy(selected, move = true); vm.endSelection(b) }, size = 40.dp, enabled = has, tint = null)
        Box {
            GlassIconButton(Icons.Filled.MoreHoriz, "Plus", { more = true }, size = 40.dp, tint = null)
            GlassMenu(more, { more = false }) {
                GlassMenuItem("Renommer", Icons.Filled.DriveFileRenameOutline, { more = false; vm.dialog = DialogUi.Rename(b, selected.first()) }, enabled = selected.size == 1)
                GlassMenuItem("Propriétés", Icons.Filled.Info, { more = false; vm.dialog = DialogUi.Properties(selected.first()) }, enabled = selected.size == 1)
                GlassMenuItem("Tout sélectionner", Icons.Filled.SelectAll, { more = false; vm.selectAll(b) })
            }
        }
        GlassIconButton(Icons.Filled.Share, "Partager", { FileActions.share(context, selected)?.let { vm.showMessage("Partage impossible", it) } }, size = 40.dp, enabled = has, tint = null)
        GlassIconButton(Icons.Filled.DeleteOutline, "Supprimer", { vm.requestDelete(selected) }, size = 40.dp, enabled = has, tint = null, iconTint = Aero.Danger)
        Box(
            Modifier.height(40.dp).glass(RoundedCornerShape(20.dp), tint = Aero.Emerald, strength = 2.5f)
                .background(Aero.Emerald.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                .clickable { vm.endSelection(b) }.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { Text("OK", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
    }
}

/** Bandeau « Coller ici » quand le presse-papiers contient des éléments. */
@Composable
fun PasteBar(vm: AppViewModel, b: Browser, modifier: Modifier = Modifier) {
    val clip = vm.clipboard ?: return
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(RoundedCornerShape(30.dp), tint = Aero.Lime).padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (clip.move) Icons.Filled.ContentCut else Icons.Filled.ContentCopy, null, tint = Aero.Lime, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "${pluralize(clip.paths.size, "élément")} ${if (clip.move) "à déplacer" else "à copier"}",
            color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text("Annuler", color = Aero.Secondary, fontSize = 14.sp, modifier = Modifier.clickable { vm.clearClipboard() }.padding(10.dp))
        Box(
            Modifier.height(38.dp).background(Aero.Emerald, RoundedCornerShape(19.dp)).clickable { vm.paste(b) }.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Coller ici", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
    }
}
