package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.aero.GlassChip
import fr.meltech.aerofiles.ui.aero.GlassIconButton
import fr.meltech.aerofiles.ui.aero.GlassMenu
import fr.meltech.aerofiles.ui.aero.GlassMenuItem
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.theme.Aero

/** Explorateur à onglets. */
@Composable
fun ExplorerScreen(vm: AppViewModel, bottomSpace: androidx.compose.ui.unit.Dp) {
    val b = vm.browser
    var drives by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        NavBar(
            "Explorateur",
            leading = {
                Box {
                    GlassIconButton(Icons.Filled.Storage, "Lecteurs", { drives = true }, tint = null)
                    GlassMenu(drives, { drives = false }) {
                        vm.volumes.forEach { v ->
                            GlassMenuItem(
                                "${v.name} — ${formatSize(v.freeBytes)} libres",
                                if (v.removable) Icons.Filled.SdStorage else Icons.Filled.Storage,
                                { drives = false; vm.navigate(b, v.path) },
                            )
                        }
                    }
                }
            },
            trailing = { GlassIconButton(Icons.Filled.CreateNewFolder, "Nouveau dossier", { vm.dialog = DialogUi.NewFolder(b) }) },
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            vm.tabs.forEachIndexed { i, t ->
                val active = i == vm.activeTab
                GlassChip(
                    vm.title(t.path),
                    selected = active,
                    onClick = { vm.activeTab = i },
                    leading = { Icon(Icons.Filled.Folder, null, tint = if (active) Aero.Lime else Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp)) },
                    trailing = if (vm.tabs.size > 1) ({
                        Icon(Icons.Filled.Close, "Fermer l'onglet", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp).clickableNoRipple { vm.closeTab(i) })
                    }) else null,
                )
            }
            GlassIconButton(Icons.Filled.Add, "Nouvel onglet", { vm.newTab(b.path) }, size = 40.dp, tint = null)
        }
        Spacer(Modifier.height(6.dp))
        BrowserNavRow(vm, b)
        Spacer(Modifier.height(12.dp))
        BrowserList(vm, b, Modifier.weight(1f).padding(horizontal = 16.dp))
        if (b.selectionMode) {
            Spacer(Modifier.height(10.dp))
            SelectionBar(vm, b)
        } else if (vm.clipboard != null) {
            Spacer(Modifier.height(10.dp))
            PasteBar(vm, b)
        }
        Spacer(Modifier.height(bottomSpace))
    }
}
