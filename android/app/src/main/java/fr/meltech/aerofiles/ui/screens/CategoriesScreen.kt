package fr.meltech.aerofiles.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.HomeCategory
import fr.meltech.aerofiles.data.formatShortDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.FileActions
import fr.meltech.aerofiles.ui.aero.Badge
import fr.meltech.aerofiles.ui.aero.EmptyMessage
import fr.meltech.aerofiles.ui.aero.FileRow
import fr.meltech.aerofiles.ui.aero.GlassIconButton
import fr.meltech.aerofiles.ui.aero.LargeTitle
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.aero.RowDivider
import fr.meltech.aerofiles.ui.aero.categoryStyle
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.aero.glassPanel
import fr.meltech.aerofiles.ui.theme.Aero

@Composable
fun CategoriesScreen(vm: AppViewModel, bottomSpace: Dp) {
    val open = vm.openCategory
    if (open != null) {
        BackHandler { vm.openCategory = null; vm.categorySelection = emptySet() }
        CategoryDetail(vm, open, bottomSpace)
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomSpace + 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            NavBar(null)
            LargeTitle("Catégories")
        }
        if (vm.scan == null) item { ScanWaiting(vm) }
        items(HomeCategory.entries) { cat ->
            val style = categoryStyle(cat)
            val stats = vm.scan?.stats?.get(cat)
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                    .glass(RoundedCornerShape(18.dp), tint = style.color)
                    .clickable { vm.openCategory = cat }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Badge(style.color, style.icon, 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(cat.label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        stats?.let { "${pluralize(it.count, "fichier")} • ${formatSize(it.bytes)}" } ?: "Analyse…",
                        color = Aero.Secondary, fontSize = 14.sp,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Aero.Tertiary)
            }
        }
    }
}

@Composable
fun ScanWaiting(vm: AppViewModel) {
    Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(color = Aero.Lime, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(if (vm.hasAccess) "Analyse du stockage en cours…" else "Autorisez l'accès aux fichiers pour lancer l'analyse.", color = Aero.Secondary, fontSize = 14.sp)
    }
}

@Composable
private fun CategoryDetail(vm: AppViewModel, category: HomeCategory, bottomSpace: Dp) {
    val context = LocalContext.current
    val files = vm.scan?.files?.get(category).orEmpty()
    val selection = vm.categorySelection
    val selected = files.filter { it.path in selection }
    Column(Modifier.fillMaxSize()) {
        NavBar(
            category.label,
            leading = { GlassIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Retour", { vm.openCategory = null; vm.categorySelection = emptySet() }, tint = null) },
        )
        val stats = vm.scan?.stats?.get(category)
        if (stats != null) {
            Text(
                "${pluralize(stats.count, "fichier")} • ${formatSize(stats.bytes)}" + if (files.size < stats.count) " • ${files.size} plus récents affichés" else "",
                color = Aero.Secondary, fontSize = 13.sp, modifier = Modifier.padding(start = 22.dp, bottom = 8.dp),
            )
        }
        Box(Modifier.weight(1f).padding(horizontal = 16.dp).fillMaxWidth().glassPanel()) {
            when {
                vm.scan == null -> Box(Modifier.align(Alignment.Center)) { ScanWaiting(vm) }
                files.isEmpty() -> EmptyMessage("Aucun fichier dans cette catégorie.", Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(files, key = { _, f -> f.path }) { i, f ->
                        CategoryRow(vm, f, selection.isNotEmpty(), f.path in selection) {
                            FileActions.open(context, f)?.let { vm.showMessage("Ouverture impossible", it) }
                        }
                        if (i < files.lastIndex) RowDivider()
                    }
                }
            }
        }
        if (selected.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(RoundedCornerShape(30.dp), tint = Aero.Emerald).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("${selected.size} sélectionné(s)\n${formatSize(selected.sumOf { it.size })}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp, modifier = Modifier.weight(1f))
                GlassIconButton(Icons.Filled.FolderOpen, "Afficher dans le dossier", {
                    selected.first().file.parent?.let { vm.openInExplorer(it) }
                }, size = 40.dp, tint = null, enabled = selected.size == 1)
                GlassIconButton(Icons.Filled.Share, "Partager", { FileActions.share(context, selected)?.let { vm.showMessage("Partage impossible", it) } }, size = 40.dp, tint = null)
                GlassIconButton(Icons.Filled.DeleteOutline, "Supprimer", { vm.requestDelete(selected) { vm.categorySelection = emptySet() } }, size = 40.dp, tint = null, iconTint = Aero.Danger)
                Text("OK", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { vm.categorySelection = emptySet() }.padding(10.dp))
            }
        }
        Spacer(Modifier.height(bottomSpace))
    }
}

@Composable
private fun CategoryRow(vm: AppViewModel, f: FileEntry, selectionMode: Boolean, selected: Boolean, open: () -> Unit) {
    fun toggle() {
        vm.categorySelection = if (selected) vm.categorySelection - f.path else vm.categorySelection + f.path
    }
    FileRow(
        entry = f,
        name = vm.displayName(f),
        subtitle = "${formatSize(f.size)} • ${formatShortDate(f.lastModified)}",
        selectionMode = selectionMode,
        selected = selected,
        onClick = { if (selectionMode) toggle() else open() },
        onLongClick = { toggle() },
    )
}
