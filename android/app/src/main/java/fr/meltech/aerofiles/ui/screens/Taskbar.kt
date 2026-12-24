package fr.meltech.aerofiles.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.Location
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.theme.Vista
import fr.meltech.aerofiles.ui.vista.ComputerIcon
import fr.meltech.aerofiles.ui.vista.DriveIcon
import fr.meltech.aerofiles.ui.vista.FolderIcon
import fr.meltech.aerofiles.ui.vista.VistaTextField
import fr.meltech.aerofiles.ui.vista.aeroGlass
import fr.meltech.aerofiles.ui.vista.favoriteBadge
import fr.meltech.aerofiles.ui.vista.vistaSelection
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// MARK: Barre des tâches

@Composable
fun Taskbar(vm: AppViewModel, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF59646B).copy(alpha = 0.92f),
                        0.48f to Color(0xFF1D2428).copy(alpha = 0.94f),
                        0.5f to Color(0xFF050809).copy(alpha = 0.96f),
                        1f to Color(0xFF0D1215).copy(alpha = 0.98f),
                    )
                )
                .drawBehind {
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1f)
                    drawLine(Color.Black, Offset(0f, 1.5f), Offset(size.width, 1.5f), 1f)
                }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(46.dp)
                .padding(start = 64.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(vm.windows, key = { it.id }) { window ->
                    TaskbarButton(vm.title(window.location), window.id == vm.activeWindow?.id, window.location is Location.Computer) {
                        vm.activate(window)
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Clock()
        }
        StartOrb(Modifier.align(Alignment.TopStart).offset(x = 8.dp, y = (-6).dp)) { vm.startMenuOpen = !vm.startMenuOpen }
    }
}

@Composable
private fun TaskbarButton(title: String, active: Boolean, computer: Boolean, onClick: () -> Unit) {
    val glass = LocalAero.current.glass
    val shape = RoundedCornerShape(3.dp)
    Row(
        Modifier
            .widthIn(max = 160.dp)
            .height(36.dp)
            .clip(shape)
            .background(
                if (active) Brush.verticalGradient(
                    0f to lerp(glass, Color.White, 0.35f).copy(alpha = 0.75f), 0.5f to glass.copy(alpha = 0.55f),
                    0.51f to lerp(glass, Color.Black, 0.35f).copy(alpha = 0.7f), 1f to glass.copy(alpha = 0.8f),
                ) else Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.22f), 0.5f to Color.White.copy(alpha = 0.08f),
                    0.51f to Color.Transparent, 1f to Color.White.copy(alpha = 0.06f),
                )
            )
            .border(1.dp, Color.Black.copy(alpha = 0.8f), shape)
            .border(1.dp, Color.White.copy(alpha = if (active) 0.45f else 0.2f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (computer) ComputerIcon(20.dp) else FolderIcon(20.dp)
        Spacer(Modifier.width(6.dp))
        Text(title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Clock() {
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(15_000)
        }
    }
    val format = remember { SimpleDateFormat("HH:mm", Locale.FRANCE) }
    Text(format.format(now), color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
}

/** Bouton rond de démarrage, en verre, avec le symbole AERO (un dossier stylisé). */
@Composable
fun StartOrb(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 52.dp, onClick: () -> Unit) {
    val glass = LocalAero.current.glass
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .drawBehind {
                val r = this.size.minDimension / 2
                drawCircle(Color.Black, r)
                drawCircle(
                    Brush.radialGradient(
                        listOf(lerp(glass, Color.White, 0.45f), glass, lerp(glass, Color.Black, 0.65f)),
                        center = Offset(center.x, this.size.height * 0.78f), radius = r * 1.1f,
                    ),
                    r - 2f,
                )
                if (pressed) drawCircle(Color.Black.copy(alpha = 0.2f), r - 2f)
                // Symbole : dossier stylisé, en blanc lumineux.
                val w = this.size.width
                val h = this.size.height
                val folder = Path().apply {
                    moveTo(w * 0.30f, h * 0.36f)
                    lineTo(w * 0.44f, h * 0.36f)
                    lineTo(w * 0.48f, h * 0.41f)
                    lineTo(w * 0.70f, h * 0.41f)
                    lineTo(w * 0.70f, h * 0.66f)
                    lineTo(w * 0.30f, h * 0.66f)
                    close()
                }
                drawPath(folder, Brush.verticalGradient(listOf(Color.White, Color(0xFFCFF7E6)), startY = h * 0.36f, endY = h * 0.66f))
                drawPath(
                    Path().apply {
                        moveTo(w * 0.28f, h * 0.48f); lineTo(w * 0.72f, h * 0.45f); lineTo(w * 0.70f, h * 0.66f); lineTo(w * 0.30f, h * 0.66f); close()
                    },
                    Brush.verticalGradient(listOf(lerp(glass, Color.White, 0.75f), lerp(glass, Color.White, 0.35f)), startY = h * 0.45f, endY = h * 0.66f),
                )
                // Reflet de verre.
                drawOval(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.05f)), startY = h * 0.05f, endY = h * 0.48f),
                    topLeft = Offset(w * 0.14f, h * 0.05f), size = Size(w * 0.72f, h * 0.43f),
                )
                drawCircle(Color.White.copy(alpha = 0.5f), r - 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
            }
    )
}

// MARK: Menu Démarrer

@Composable
fun StartMenu(vm: AppViewModel, onQuit: () -> Unit, onLock: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAero.current
    var query by remember { mutableStateOf("") }
    AnimatedVisibility(
        vm.startMenuOpen,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 6 },
        exit = fadeOut() + slideOutVertically { it / 6 },
    ) {
        Box(
            Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.94f)
                .height(480.dp)
                .padding(start = 6.dp, bottom = 4.dp)
                .shadow(22.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF07161A).copy(alpha = 0.88f))
                .aeroGlass(style.copy(transparent = true), 8.dp)
                .padding(6.dp)
        ) {
            Row(Modifier.fillMaxSize().padding(top = 26.dp)) {
                // Colonne blanche : raccourcis et recherche.
                Column(
                    Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                ) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(6.dp)) {
                        StartItemLight("Ordinateur", "Disques et favoris", { ComputerIcon(30.dp) }) {
                            vm.openWindow(Location.Computer); vm.startMenuOpen = false
                        }
                        vm.volumes.forEach { v ->
                            StartItemLight(v.name, "Explorer le stockage", { DriveIcon(30.dp, v.removable) }) {
                                vm.openWindow(Location.Folder(v.path)); vm.startMenuOpen = false
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Color(0xFFDDE3EA)))
                        vm.favorites.take(4).forEach { fav ->
                            StartItemLight(fav.name, null, { FolderIcon(30.dp, badge = favoriteBadge(fav.kind)) }) {
                                vm.openWindow(Location.Folder(fav.path)); vm.startMenuOpen = false
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable { }.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tous les dossiers", fontSize = 13.sp, color = Vista.Text, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color(0xFF2B8A3E), modifier = Modifier.size(18.dp))
                    }
                    Box(Modifier.padding(6.dp)) {
                        VistaTextField(
                            query, { query = it },
                            placeholder = "Rechercher",
                            trailing = { Icon(Icons.Filled.Search, null, tint = Color(0xFF2B68B0), modifier = Modifier.size(18.dp)) },
                            onDone = {
                                val window = vm.activeWindow
                                if (window != null && query.isNotBlank()) {
                                    vm.navigate(window, Location.Computer)
                                    vm.search(window, query)
                                }
                                query = ""
                                vm.startMenuOpen = false
                            },
                        )
                    }
                }
                // Colonne de verre sombre : dossiers et réglages.
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 6.dp)
                ) {
                    vm.favorites.forEach { fav ->
                        StartItemDark(fav.name) { vm.openWindow(Location.Folder(fav.path)); vm.startMenuOpen = false }
                    }
                    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 6.dp).height(1.dp).background(Color.White.copy(alpha = 0.25f)))
                    StartItemDark("Ordinateur") { vm.openWindow(Location.Computer); vm.startMenuOpen = false }
                    StartItemDark("Personnalisation", Icons.Filled.Palette) { vm.dialog = DialogUi.Personalization; vm.startMenuOpen = false }
                    StartItemDark("Paramètres d'accès", Icons.Filled.Settings) { vm.startMenuOpen = false; onLock() }
                    StartItemDark("À propos d'AERO Files", Icons.Filled.Info) { vm.dialog = DialogUi.About; vm.startMenuOpen = false }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PowerButton(Icons.Filled.PowerSettingsNew, "Quitter", Color(0xFFD9442E), onQuit)
                        PowerButton(Icons.Filled.Lock, "Réduire", Color(0xFFE0A02A)) { vm.startMenuOpen = false; onLock.invoke() }
                    }
                }
            }
            // Image du compte qui dépasse du haut du menu.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp)
                    .size(52.dp)
                    .shadow(6.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFF7F9FA), Color(0xFFBFC9CF))))
                    .padding(4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0A2E2A)),
                contentAlignment = Alignment.Center,
            ) { StartOrb(size = 40.dp) {} }
        }
    }
}

@Composable
private fun StartItemLight(title: String, subtitle: String?, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .vistaSelection(false, pressed)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontSize = 14.sp, color = Vista.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (subtitle != null) Text(subtitle, fontSize = 11.sp, color = Vista.TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun StartItemDark(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (icon != null) Icon(icon, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun PowerButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 44.dp, height = 30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(0f to lerp(color, Color.White, 0.4f), 0.5f to color, 0.51f to lerp(color, Color.Black, 0.25f), 1f to color))
            .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp)) }
}
