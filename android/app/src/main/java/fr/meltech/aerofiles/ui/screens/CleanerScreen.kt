package fr.meltech.aerofiles.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.formatShortDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.FileActions
import fr.meltech.aerofiles.ui.aero.FileRow
import fr.meltech.aerofiles.ui.aero.GlassIconButton
import fr.meltech.aerofiles.ui.aero.LargeTitle
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.aero.PrimaryButton
import fr.meltech.aerofiles.ui.aero.RowDivider
import fr.meltech.aerofiles.ui.aero.SectionLabel
import fr.meltech.aerofiles.ui.aero.Segmented
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.theme.Aero

private const val SHOWN = 30

@Composable
fun CleanerScreen(vm: AppViewModel, bottomSpace: Dp) {
    val context = LocalContext.current
    val scan = vm.scan
    val selectedBytes = vm.cleanSelectedBytes()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomSpace + 80.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                NavBar(null, trailing = { GlassIconButton(Icons.Filled.Refresh, "Relancer l'analyse", { vm.startScan() }, enabled = !vm.scanning) })
                LargeTitle("Nettoyage")
                Summary(vm)
            }
            if (scan != null) {
                item {
                    SectionLabel("Gros fichiers • ${formatSize(vm.bigFiles().sumOf { it.size })}", Icons.Filled.Storage)
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(20.dp))) {
                        Segmented(listOf("> 10 Mo", "> 50 Mo", "> 100 Mo", "> 1 Go"), vm.bigThreshold, { vm.bigThreshold = it }, Modifier.padding(12.dp))
                        CleanList(vm, vm.bigFiles()) { FileActions.open(context, it) }
                    }
                }
                item {
                    SectionLabel("Doublons exacts (copies) • ${formatSize(scan.duplicateBytes)}", Icons.Filled.ContentCopy)
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(20.dp))) {
                        CleanList(vm, scan.duplicates.flatMap { it.copies }, duplicateOf = scan.duplicates.flatMap { g -> g.copies.map { it.path to g.original } }.toMap()) { FileActions.open(context, it) }
                    }
                }
                item {
                    SectionLabel("Fichiers non modifiés depuis 1 an • ${formatSize(scan.oldFiles.sumOf { it.size })}", Icons.Filled.History)
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(20.dp))) {
                        CleanList(vm, scan.oldFiles) { FileActions.open(context, it) }
                    }
                }
            }
        }
        if (vm.cleanSelection.isNotEmpty()) {
            PrimaryButton(
                "Libérer ${formatSize(selectedBytes)}",
                onClick = { vm.cleanSelected() },
                icon = Icons.Filled.AutoAwesome,
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bottomSpace + 10.dp).fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Aero.Lime, spotColor = Aero.Lime),
            )
        }
    }
}

@Composable
private fun Summary(vm: AppViewModel) {
    val scan = vm.scan
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (scan == null) {
            CircularProgressIndicator(color = Aero.Lime, modifier = Modifier.size(56.dp).padding(6.dp))
            Spacer(Modifier.height(8.dp))
            Text(if (vm.hasAccess) "Analyse en cours…" else "Accès aux fichiers requis", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("AERO parcourt le stockage du téléphone.", color = Aero.Secondary, fontSize = 15.sp)
        } else {
            Icon(Icons.Filled.Verified, null, tint = Color(0xFF5CD65C), modifier = Modifier.size(64.dp).shadow(0.dp))
            Text(if (vm.scanning) "Mise à jour de l'analyse…" else "Analyse terminée", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                if (scan.duplicateBytes > 0) "${formatSize(scan.duplicateBytes)} récupérables en supprimant les doublons"
                else "Aucun doublon trouvé. Vérifiez les gros fichiers.",
                color = Aero.Secondary, fontSize = 15.sp, textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CleanList(vm: AppViewModel, files: List<FileEntry>, duplicateOf: Map<String, FileEntry> = emptyMap(), open: (FileEntry) -> Unit) {
    var shown by remember(files.size) { mutableIntStateOf(SHOWN) }
    if (files.isEmpty()) {
        Text("Aucun élément", color = Aero.Secondary, fontSize = 16.sp, modifier = Modifier.padding(16.dp))
        return
    }
    files.take(shown).forEachIndexed { i, f ->
        if (i > 0) RowDivider()
        FileRow(
            entry = f,
            name = vm.displayName(f),
            subtitle = duplicateOf[f.path]?.let { "${formatSize(f.size)} • copie de ${it.file.parentFile?.name ?: "/"}/${it.name}" }
                ?: "${formatSize(f.size)} • ${formatShortDate(f.lastModified)}",
            selectionMode = true,
            selected = f.path in vm.cleanSelection,
            onClick = { vm.toggleClean(f) },
            onLongClick = { open(f) },
        )
    }
    if (files.size > shown) {
        RowDivider()
        Row(Modifier.fillMaxWidth().clickable { shown += SHOWN }.padding(14.dp), horizontalArrangement = Arrangement.Center) {
            Text("Afficher plus (${files.size - shown} restants)", color = Aero.Lime, fontSize = 15.sp)
        }
    }
    Spacer(Modifier.width(0.dp))
}
