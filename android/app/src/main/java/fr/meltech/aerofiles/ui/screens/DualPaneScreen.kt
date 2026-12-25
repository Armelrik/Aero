package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.aero.ToolButton
import java.io.File

/** Deux dossiers ouverts en même temps, pour copier ou déplacer de l'un à l'autre. */
@Composable
fun DualPaneScreen(vm: AppViewModel, bottomSpace: Dp) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val source = vm.panes[vm.activePane]
    val target = vm.panes[1 - vm.activePane]
    val selected = source.selectedEntries
    Column(Modifier.fillMaxSize()) {
        NavBar("Double panneau")
        if (wide) {
            Row(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.panes.forEachIndexed { i, _ -> Pane(vm, i, Modifier.weight(1f)) }
            }
        } else {
            vm.panes.forEachIndexed { i, _ -> Pane(vm, i, Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolButton(Icons.Filled.ContentCopy, if (vm.activePane == 0) "Copier ↓" else "Copier ↑", {
                vm.transfer(selected.map { it.file }, File(target.path), move = false)
            }, Modifier.weight(1f), enabled = selected.isNotEmpty())
            ToolButton(Icons.AutoMirrored.Filled.DriveFileMove, if (vm.activePane == 0) "Déplacer ↓" else "Déplacer ↑", {
                vm.transfer(selected.map { it.file }, File(target.path), move = true)
            }, Modifier.weight(1f), enabled = selected.isNotEmpty() && source.path != target.path)
            ToolButton(Icons.Filled.SwapVert, "Inverser", { vm.swapPanes() }, Modifier.weight(1f))
            ToolButton(Icons.Filled.Sync, "Synchro.", { vm.syncPanes() }, Modifier.weight(1f), enabled = source.path != target.path)
        }
        Spacer(Modifier.height(bottomSpace))
    }
}

@Composable
private fun Pane(vm: AppViewModel, index: Int, modifier: Modifier) {
    val b = vm.panes[index]
    val volume = vm.volumes.filter { b.path == it.path || b.path.startsWith(it.path + "/") }.maxByOrNull { it.path.length }
    Column(modifier.padding(bottom = 6.dp)) {
        Row(Modifier.padding(start = 22.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (volume?.removable == true) Icons.Filled.SdStorage else Icons.Filled.PhoneAndroid, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(volume?.name ?: "Stockage", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        BrowserNavRow(vm, b, compact = true)
        Spacer(Modifier.height(8.dp))
        BrowserList(
            vm, b,
            Modifier.weight(1f).padding(horizontal = 16.dp),
            compact = true,
            checkboxes = true,
            active = vm.activePane == index,
            onActivate = { vm.activePane = index },
        )
    }
}
