package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.FileActions
import fr.meltech.aerofiles.ui.aero.EmptyMessage
import fr.meltech.aerofiles.ui.aero.FileRow
import fr.meltech.aerofiles.ui.aero.GlassTextField
import fr.meltech.aerofiles.ui.aero.LargeTitle
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.aero.RowDivider
import fr.meltech.aerofiles.ui.aero.glassPanel
import fr.meltech.aerofiles.ui.theme.Aero

@Composable
fun SearchScreen(vm: AppViewModel, bottomSpace: Dp) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        NavBar(null)
        LargeTitle("Recherche")
        GlassTextField(
            vm.query, vm::search,
            Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            placeholder = "Nom de fichier ou de dossier",
            leading = Icons.Filled.Search,
            trailing = {
                if (vm.searching) CircularProgressIndicator(color = Aero.Lime, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                else if (vm.query.isNotEmpty()) Icon(Icons.Filled.Close, "Effacer", tint = Aero.Secondary, modifier = Modifier.size(20.dp).clickableNoRipple { vm.search("") })
            },
        )
        if (vm.query.isNotBlank() && !vm.searching) {
            Text(
                pluralize(vm.searchResults.size, "résultat") + if (vm.searchResults.size >= 500) " (limite atteinte)" else "",
                color = Aero.Secondary, fontSize = 13.sp, modifier = Modifier.padding(start = 22.dp, top = 10.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.weight(1f).padding(horizontal = 16.dp).fillMaxWidth().glassPanel()) {
            when {
                vm.query.isBlank() -> EmptyMessage("Recherchez dans tout le stockage du téléphone.", Modifier.align(Alignment.Center), Icons.Filled.Search)
                vm.searchResults.isEmpty() && !vm.searching -> EmptyMessage("Aucun élément ne correspond à « ${vm.query} ».", Modifier.align(Alignment.Center), Icons.Filled.SearchOff)
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(vm.searchResults, key = { _, e -> e.path }) { i, e ->
                        val where = e.file.parent?.removePrefix(fr.meltech.aerofiles.data.FileRepository.primaryRoot.absolutePath)?.ifEmpty { "/" } ?: ""
                        FileRow(
                            entry = e,
                            name = vm.displayName(e),
                            subtitle = if (e.isDirectory) "Dossier • $where" else "${formatSize(e.size)} • $where",
                            selectionMode = false,
                            selected = false,
                            onClick = {
                                if (e.isDirectory) vm.openInExplorer(e.path)
                                else FileActions.open(context, e)?.let { vm.showMessage("Ouverture impossible", it) }
                            },
                            onLongClick = { e.file.parent?.let { vm.openInExplorer(it) } },
                        )
                        if (i < vm.searchResults.lastIndex) RowDivider()
                    }
                }
            }
        }
        Spacer(Modifier.height(bottomSpace))
    }
}

