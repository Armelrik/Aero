package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileRepository
import fr.meltech.aerofiles.data.HomeCategory
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppTab
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.aero.Badge
import fr.meltech.aerofiles.ui.aero.GlassIconButton
import fr.meltech.aerofiles.ui.aero.GlassRow
import fr.meltech.aerofiles.ui.aero.LargeTitle
import fr.meltech.aerofiles.ui.aero.NavBar
import fr.meltech.aerofiles.ui.aero.RowDivider
import fr.meltech.aerofiles.ui.aero.StorageRing
import fr.meltech.aerofiles.ui.aero.categoryStyle
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.theme.Aero
import android.os.Environment

@Composable
fun HomeScreen(vm: AppViewModel, bottomSpace: Dp) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomSpace + 12.dp)) {
        item {
            NavBar(null, trailing = {
                GlassIconButton(Icons.Filled.Info, "À propos", { vm.dialog = DialogUi.About })
                GlassIconButton(Icons.Filled.Settings, "Réglages", { vm.dialog = DialogUi.Settings })
            })
            LargeTitle("Accueil")
        }
        item { StorageCard(vm) }
        item { CategoryGrid(vm) }
        item { Places(vm) }
    }
}

@Composable
private fun StorageCard(vm: AppViewModel) {
    val volume = vm.volumes.firstOrNull { it.path == FileRepository.primaryRoot.absolutePath } ?: vm.volumes.firstOrNull()
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(24.dp), tint = Aero.Emerald).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.PhoneAndroid, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("Stockage du téléphone", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val fraction = volume?.usedFraction ?: 0f
            StorageRing(fraction, 112.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(fraction * 100).toInt()} %", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Utilisé", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Legend(Aero.Turquoise, formatSize(volume?.usedBytes ?: 0), "Utilisé")
                Legend(Aero.Lime, formatSize(volume?.freeBytes ?: 0), "Disponible")
                Text("Total ${formatSize(volume?.totalBytes ?: 0)}", color = Aero.Secondary, fontSize = 13.sp, modifier = Modifier.padding(start = 18.dp))
            }
        }
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.2f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.VerifiedUser, null, tint = Aero.Lime, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            val scan = vm.scan
            Text(
                when {
                    !vm.hasAccess -> "Autorisez l'accès aux fichiers pour analyser le stockage."
                    scan == null -> "Analyse du stockage en cours…"
                    else -> "Analysé par AERO : ${formatSize(scan.totalBytes)} dans ${pluralize(scan.fileCount, "fichier")}" + if (vm.scanning) " (mise à jour…)" else ""
                },
                color = Color.White, fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun Legend(color: Color, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(label, color = Aero.Secondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CategoryGrid(vm: AppViewModel) {
    val categories = HomeCategory.entries
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        categories.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { cat ->
                    val style = categoryStyle(cat)
                    val stats = vm.scan?.stats?.get(cat)
                    Column(
                        Modifier.weight(1f).height(108.dp)
                            .glass(RoundedCornerShape(18.dp), tint = style.color)
                            .clickable { vm.openCategory = cat; vm.tab = AppTab.CATEGORIES },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Badge(style.color, style.icon, 40.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(cat.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stats?.let { formatSize(it.bytes) } ?: "…", color = Aero.Secondary, fontSize = 12.sp)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Places(vm: AppViewModel) {
    val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(22.dp))) {
        vm.volumes.forEach { v ->
            GlassRow(
                v.name,
                onClick = { vm.openInExplorer(v.path) },
                subtitle = "${formatSize(v.freeBytes)} libres sur ${formatSize(v.totalBytes)}",
                leading = { Badge(if (v.removable) Color(0xFF8E6CE0) else Aero.Emerald, if (v.removable) Icons.Filled.SdStorage else Icons.Filled.PhoneAndroid, 40.dp) },
            )
            RowDivider(70.dp)
        }
        GlassRow(
            "Téléchargements",
            onClick = { vm.openInExplorer(downloads) },
            subtitle = "Fichiers reçus et téléchargés",
            leading = { Badge(Color(0xFF2F7DE0), Icons.Filled.Download, 40.dp) },
        )
    }
}
