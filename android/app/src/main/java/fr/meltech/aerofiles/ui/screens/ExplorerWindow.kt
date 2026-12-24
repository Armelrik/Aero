package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileCategory
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.formatDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.ExplorerWindowState
import fr.meltech.aerofiles.ui.FileActions
import fr.meltech.aerofiles.ui.Location
import fr.meltech.aerofiles.ui.ViewMode
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.theme.Vista
import fr.meltech.aerofiles.ui.vista.CaptionButtons
import fr.meltech.aerofiles.ui.vista.CapacityBar
import fr.meltech.aerofiles.ui.vista.CommandBarButton
import fr.meltech.aerofiles.ui.vista.ComputerIcon
import fr.meltech.aerofiles.ui.vista.DriveIcon
import fr.meltech.aerofiles.ui.vista.EntryIcon
import fr.meltech.aerofiles.ui.vista.FolderIcon
import fr.meltech.aerofiles.ui.vista.GlowText
import fr.meltech.aerofiles.ui.vista.GroupHeader
import fr.meltech.aerofiles.ui.vista.MenuEntry
import fr.meltech.aerofiles.ui.vista.NavigationOrbs
import fr.meltech.aerofiles.ui.vista.VistaButton
import fr.meltech.aerofiles.ui.vista.VistaMenu
import fr.meltech.aerofiles.ui.vista.VistaTextField
import fr.meltech.aerofiles.ui.vista.aeroGlass
import fr.meltech.aerofiles.ui.vista.favoriteBadge
import fr.meltech.aerofiles.ui.vista.glossBrush
import fr.meltech.aerofiles.ui.vista.vistaSelection

/** Fenêtre de l'Explorateur : verre, adresse, barre de commandes, contenu, volet des détails. */
@Composable
fun ExplorerWindow(
    vm: AppViewModel,
    window: ExplorerWindowState,
    onMinimize: () -> Unit,
    onCloseWindow: () -> Unit,
    onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAero.current
    val maximized = vm.maximized
    val context = LocalContext.current
    val shape = RoundedCornerShape(topStart = if (maximized) 0.dp else 8.dp, topEnd = if (maximized) 0.dp else 8.dp)

    fun open(entry: FileEntry) {
        if (entry.isDirectory) {
            vm.navigate(window, Location.Folder(entry.path))
        } else {
            FileActions.open(context, entry)?.let { vm.dialog = DialogUi.Message("Ouvrir", it) }
        }
    }

    fun share(entries: List<FileEntry>) {
        FileActions.share(context, entries)?.let { vm.dialog = DialogUi.Message("Partager", it) }
    }

    val callbacks = ItemCallbacks(
        onTap = { entry ->
            when {
                window.selectionMode -> vm.toggleSelection(window, entry)
                entry.isDirectory -> open(entry)
                entry.path in window.selection -> open(entry)
                else -> vm.select(window, entry)
            }
        },
        onOpen = { open(it) },
        contextMenu = { entry ->
            val targets = if (entry.path in window.selection && window.selection.size > 1) vm.selectedEntries(window) else listOf(entry)
            val single = targets.size == 1
            listOf(
                MenuEntry("Ouvrir", Icons.AutoMirrored.Filled.OpenInNew, enabled = single, bold = true) { open(entry) },
                MenuEntry("Partager", Icons.Filled.Share, enabled = targets.any { !it.isDirectory }) { share(targets) },
                MenuEntry("Sélection multiple", Icons.Filled.Checklist, separatorBefore = true) {
                    window.selectionMode = true
                    if (entry.path !in window.selection) window.selection.add(entry.path)
                },
                MenuEntry("Couper", Icons.Filled.ContentCut, separatorBefore = true) {
                    window.selection.apply { if (!containsAll(targets.map { it.path })) { clear(); addAll(targets.map { it.path }) } }
                    vm.copy(window, cut = true)
                },
                MenuEntry("Copier", Icons.Filled.ContentCopy) {
                    window.selection.apply { if (!containsAll(targets.map { it.path })) { clear(); addAll(targets.map { it.path }) } }
                    vm.copy(window, cut = false)
                },
                MenuEntry("Supprimer", Icons.Filled.Delete, separatorBefore = true) { vm.requestDelete(window, targets) },
                MenuEntry("Renommer", Icons.Filled.DriveFileRenameOutline, enabled = single) { vm.dialog = DialogUi.Rename(window.id, entry) },
                MenuEntry("Propriétés", Icons.Filled.Info, enabled = single, separatorBefore = true) { vm.dialog = DialogUi.Properties(entry) },
            )
        },
    )

    BoxWithConstraints(modifier) {
        val wide = maxWidth >= 720.dp
        Column(
            Modifier
                .fillMaxSize()
                .then(if (maximized) Modifier else Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp).shadow(20.dp, shape))
                .clip(shape)
                .aeroGlass(style, if (maximized) 0.dp else 8.dp, topCornersOnly = true)
        ) {
            TitleBar(vm, window, maximized, onMinimize, onCloseWindow)
            AddressRow(vm, window, wide)
            CommandBar(vm, window, ::share, open = ::open)
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (maximized) 0.dp else 6.dp)
                    .border(1.dp, Color.Black.copy(alpha = 0.4f))
            ) {
                if (wide) {
                    NavigationPane(vm, Modifier.width(230.dp).fillMaxHeight())
                    Box(Modifier.width(1.dp).fillMaxHeight().background(Vista.DetailsBorder))
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(Vista.Content)) {
                    WindowContent(vm, window, callbacks, onRequestAccess)
                }
            }
            if (vm.showDetailsPane) {
                DetailsPane(vm, window, Modifier.padding(horizontal = if (maximized) 0.dp else 6.dp))
            }
            if (!maximized) Spacer(Modifier.height(6.dp))
        }
    }
}

// MARK: Barre de titre

@Composable
private fun TitleBar(vm: AppViewModel, window: ExplorerWindowState, maximized: Boolean, onMinimize: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (maximized) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .height(30.dp)
            .padding(start = 8.dp, end = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(Modifier.weight(1f).padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            when (window.location) {
                Location.Computer -> ComputerIcon(18.dp)
                is Location.Folder -> FolderIcon(18.dp)
            }
            Spacer(Modifier.width(6.dp))
            GlowText(vm.title(window.location), fontSize = 14)
        }
        CaptionButtons(maximized, onMinimize, onMaximize = { vm.maximized = !vm.maximized }, onClose = onClose)
    }
}

// MARK: Adresse et recherche

@Composable
private fun AddressRow(vm: AppViewModel, window: ExplorerWindowState, wide: Boolean) {
    var searchOpen by remember(window.id) { mutableStateOf(false) }
    var editing by remember(window.id) { mutableStateOf(false) }
    val showSearchField = wide || searchOpen || window.searchQuery.isNotEmpty()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavigationOrbs(window.canGoBack, window.canGoForward, { vm.back(window) }, { vm.forward(window) })
        Spacer(Modifier.width(6.dp))
        if (!showSearchField || wide) {
            Box(Modifier.weight(1f)) {
                if (editing) {
                    var text by remember { mutableStateOf((window.location as? Location.Folder)?.path ?: "") }
                    VistaTextField(
                        text, { text = it },
                        placeholder = "Chemin du dossier",
                        italicPlaceholder = false,
                        onDone = {
                            editing = false
                            val f = java.io.File(text.trim())
                            if (f.isDirectory) vm.navigate(window, Location.Folder(f.absolutePath))
                            else vm.dialog = DialogUi.Message("Adresse", "Impossible de trouver « ${text.trim()} ». Vérifiez l'orthographe et réessayez.")
                        },
                        trailing = {
                            Icon(Icons.Filled.Close, "Annuler", Modifier.size(18.dp).clickable { editing = false }, tint = Vista.TextSecondary)
                        },
                    )
                } else {
                    Breadcrumb(vm, window, onEdit = { editing = true })
                }
            }
        }
        if (showSearchField) {
            if (wide) Spacer(Modifier.width(6.dp))
            Box(if (wide) Modifier.width(220.dp) else Modifier.weight(1f)) {
                VistaTextField(
                    window.searchQuery, { vm.search(window, it) },
                    placeholder = "Rechercher",
                    trailing = {
                        if (window.searchQuery.isNotEmpty() || (!wide && searchOpen)) {
                            Icon(Icons.Filled.Close, "Effacer", Modifier.size(18.dp).clickable {
                                vm.cancelSearch(window)
                                searchOpen = false
                            }, tint = Vista.TextSecondary)
                        } else {
                            SearchGlyph()
                        }
                    },
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.85f))
                    .border(1.dp, Color.Black.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                    .clickable { searchOpen = true },
                contentAlignment = Alignment.Center,
            ) { SearchGlyph() }
        }
    }
}

@Composable
private fun SearchGlyph() {
    Box(
        Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF7FB2E5), Color(0xFF2B68B0)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Search, contentDescription = "Rechercher", tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Breadcrumb(vm: AppViewModel, window: ExplorerWindowState, onEdit: () -> Unit) {
    val segments = vm.breadcrumb(window.location)
    val scroll = rememberScrollState()
    LaunchedEffect(segments.size, window.location) { scroll.scrollTo(scroll.maxValue) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.dp, Color.Black.copy(alpha = 0.4f))
            .padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (window.location) {
            Location.Computer -> ComputerIcon(18.dp)
            is Location.Folder -> FolderIcon(18.dp)
        }
        Row(
            Modifier.weight(1f).padding(start = 4.dp).clipToBounds().horizontalScroll(scroll),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            segments.forEachIndexed { index, (name, location) ->
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF4A4A4A), modifier = Modifier.size(16.dp))
                Text(
                    name,
                    fontSize = 14.sp,
                    color = Vista.Text,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .clickable { vm.navigate(window, location) }
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    fontWeight = if (index == segments.lastIndex) FontWeight.Normal else null,
                )
            }
        }
        Box(
            Modifier.size(32.dp).clickable(onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Edit, "Modifier l'adresse", tint = Color(0xFF5A6B7D), modifier = Modifier.size(16.dp)) }
        Box(Modifier.width(1.dp).height(20.dp).background(Color(0xFFB9C3CE)))
        Box(
            Modifier.size(32.dp).clickable { vm.load(window) },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Refresh, "Actualiser", tint = Color(0xFF2F7D3A), modifier = Modifier.size(18.dp)) }
    }
}

// MARK: Barre de commandes

@Composable
private fun CommandBar(vm: AppViewModel, window: ExplorerWindowState, share: (List<FileEntry>) -> Unit, open: (FileEntry) -> Unit) {
    val style = LocalAero.current
    var organize by remember { mutableStateOf(false) }
    var views by remember { mutableStateOf(false) }
    val isFolder = window.location is Location.Folder
    val selected = vm.selectedEntries(window)
    Row(
        Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(glossBrush(
                androidx.compose.ui.graphics.lerp(style.commandTop, Color.White, 0.18f), style.commandTop,
                style.commandBottom, androidx.compose.ui.graphics.lerp(style.commandBottom, style.commandTop, 0.5f),
            ))
            .drawBehind {
                drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1f)
                drawLine(Color.Black.copy(alpha = 0.6f), Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1f)
            }
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!wideNavPane()) {
            CommandBarButton(null, Icons.Filled.VerticalSplit) { vm.navigationPaneOpen = true }
        }
        Box {
            CommandBarButton("Organiser", null, dropdown = true) { organize = true }
            VistaMenu(organize, { organize = false }, organizeMenu(vm, window, selected))
        }
        Box {
            CommandBarButton("Affichages", Icons.Filled.ViewList, dropdown = true) { views = true }
            VistaMenu(views, { views = false }, ViewMode.entries.map { mode ->
                MenuEntry(mode.label, checked = window.viewMode == mode) { vm.updateViewMode(window, mode) }
            })
        }
        when {
            window.selectionMode || selected.isNotEmpty() -> {
                if (selected.size == 1) {
                    CommandBarButton("Ouvrir", Icons.AutoMirrored.Filled.OpenInNew) { open(selected[0]) }
                }
                if (selected.any { !it.isDirectory }) CommandBarButton("Partager", Icons.Filled.Share) { share(selected) }
                CommandBarButton("Copier", Icons.Filled.ContentCopy, enabled = selected.isNotEmpty()) { vm.copy(window, false) }
                CommandBarButton("Couper", Icons.Filled.ContentCut, enabled = selected.isNotEmpty()) { vm.copy(window, true) }
                CommandBarButton("Supprimer", Icons.Filled.Delete, enabled = selected.isNotEmpty()) { vm.requestDelete(window) }
                CommandBarButton("Annuler", Icons.Filled.Close) { vm.clearSelection(window) }
            }
            isFolder -> {
                CommandBarButton("Nouveau dossier", Icons.Filled.CreateNewFolder) { vm.requestNewFolder(window) }
                vm.clipboard?.let { clip ->
                    CommandBarButton("Coller (${clip.paths.size})", Icons.Filled.ContentPaste) { vm.paste(window) }
                }
                CommandBarButton("Dossier parent", Icons.Filled.ArrowUpward) { vm.up(window) }
            }
            else -> {
                CommandBarButton("Personnaliser", Icons.Filled.Palette) { vm.dialog = DialogUi.Personalization }
                CommandBarButton("Propriétés système", Icons.Filled.Info) { vm.dialog = DialogUi.About }
            }
        }
    }
}

@Composable
private fun wideNavPane(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 720

private fun organizeMenu(vm: AppViewModel, window: ExplorerWindowState, selected: List<FileEntry>): List<MenuEntry> {
    val isFolder = window.location is Location.Folder
    return listOf(
        MenuEntry("Nouveau dossier", Icons.Filled.CreateNewFolder, enabled = isFolder) { vm.requestNewFolder(window) },
        MenuEntry("Couper", Icons.Filled.ContentCut, enabled = selected.isNotEmpty(), separatorBefore = true) { vm.copy(window, true) },
        MenuEntry("Copier", Icons.Filled.ContentCopy, enabled = selected.isNotEmpty()) { vm.copy(window, false) },
        MenuEntry("Coller", Icons.Filled.ContentPaste, enabled = isFolder && vm.clipboard != null) { vm.paste(window) },
        MenuEntry("Tout sélectionner", Icons.Filled.SelectAll, enabled = isFolder, separatorBefore = true) { vm.selectAll(window) },
        MenuEntry("Renommer", Icons.Filled.DriveFileRenameOutline, enabled = selected.size == 1, separatorBefore = true) {
            vm.dialog = DialogUi.Rename(window.id, selected[0])
        },
        MenuEntry("Supprimer", Icons.Filled.Delete, enabled = selected.isNotEmpty()) { vm.requestDelete(window) },
        MenuEntry("Propriétés", Icons.Filled.Info, enabled = selected.size == 1) { vm.dialog = DialogUi.Properties(selected[0]) },
        MenuEntry("Volet des détails", checked = vm.showDetailsPane, separatorBefore = true) { vm.updateShowDetailsPane(!vm.showDetailsPane) },
        MenuEntry("Afficher les fichiers cachés", checked = vm.showHidden) { vm.updateShowHidden(!vm.showHidden) },
        MenuEntry("Afficher les extensions", checked = vm.showExtensions) { vm.updateShowExtensions(!vm.showExtensions) },
        MenuEntry("Couleur des fenêtres…", Icons.Filled.Palette, separatorBefore = true) { vm.dialog = DialogUi.Personalization },
    )
}

// MARK: Contenu

@Composable
private fun WindowContent(vm: AppViewModel, window: ExplorerWindowState, callbacks: ItemCallbacks, onRequestAccess: () -> Unit) {
    val results = window.searchResults
    Column(Modifier.fillMaxSize()) {
        if (window.searchQuery.isNotEmpty()) {
            InfoBar(
                if (results == null) "Recherche de « ${window.searchQuery} » dans ${vm.title(window.location)}"
                else "${pluralize(results.size, "résultat")} pour « ${window.searchQuery} » dans ${vm.title(window.location)}",
                window.searching,
            )
        }
        Box(Modifier.weight(1f)) {
            when {
                window.searchQuery.isNotEmpty() -> when {
                    results == null -> ContentMessage("Recherche en cours…")
                    results.isEmpty() -> ContentMessage("Aucun élément ne correspond à votre recherche.")
                    else -> FolderContent(window, results, vm.showExtensions, isSearch = true, callbacks) { window.sort = it }
                }
                window.location is Location.Computer -> ComputerView(vm, window)
                window.error != null -> ContentMessage(window.error ?: "") {
                    if (!vm.hasAccess) VistaButton("Autoriser l'accès…", isDefault = true, onClick = onRequestAccess)
                    else VistaButton("Réessayer") { vm.load(window) }
                }
                window.loading && window.entries.isEmpty() -> ContentMessage("Chargement…")
                window.entries.isEmpty() -> ContentMessage(EMPTY_FOLDER)
                else -> FolderContent(window, window.entries, vm.showExtensions, isSearch = false, callbacks) { window.sort = it }
            }
        }
    }
}

// MARK: Ordinateur

@Composable
fun ComputerView(vm: AppViewModel, window: ExplorerWindowState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        val internal = vm.volumes.filter { !it.removable }
        val removable = vm.volumes.filter { it.removable }
        GroupHeader("Disques durs (${internal.size})")
        internal.forEach { volume -> VolumeTile(volume) { vm.navigate(window, Location.Folder(volume.path)) } }
        if (removable.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            GroupHeader("Périphériques de stockage amovible (${removable.size})")
            removable.forEach { volume -> VolumeTile(volume) { vm.navigate(window, Location.Folder(volume.path)) } }
        }
        Spacer(Modifier.height(10.dp))
        GroupHeader("Liens favoris")
        vm.favorites.forEach { fav ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .clickable { vm.navigate(window, Location.Folder(fav.path)) }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderIcon(36.dp, badge = favoriteBadge(fav.kind))
                Spacer(Modifier.width(10.dp))
                Text(fav.name, fontSize = 14.sp, color = Vista.Text)
            }
        }
    }
}

@Composable
private fun VolumeTile(volume: fr.meltech.aerofiles.data.VolumeInfo, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DriveIcon(56.dp, removable = volume.removable)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(volume.name, fontSize = 14.sp, color = Vista.Text)
            Spacer(Modifier.height(4.dp))
            CapacityBar(volume.usedFraction, Modifier.fillMaxWidth(0.9f))
            Spacer(Modifier.height(3.dp))
            Text(
                "${formatSize(volume.freeBytes)} libres sur ${formatSize(volume.totalBytes)}",
                fontSize = 12.sp, color = Vista.TextSecondary,
            )
        }
    }
}

// MARK: Volet de navigation

@Composable
fun NavigationPane(vm: AppViewModel, modifier: Modifier = Modifier) {
    val current = vm.activeWindow?.location
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(Vista.NavPaneTop, Vista.NavPaneBottom)))
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        Text("Liens favoris", fontSize = 13.sp, color = Vista.GroupHeader, modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
        vm.favorites.forEach { fav ->
            NavItem(fav.name, current == Location.Folder(fav.path), { FolderIcon(22.dp, badge = favoriteBadge(fav.kind)) }) {
                vm.openInActiveWindow(Location.Folder(fav.path))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Dossiers", fontSize = 13.sp, color = Vista.GroupHeader, modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
        NavItem("Ordinateur", current == Location.Computer, { ComputerIcon(22.dp) }) { vm.openInActiveWindow(Location.Computer) }
        vm.volumes.forEach { volume ->
            NavItem(volume.name, current == Location.Folder(volume.path), { DriveIcon(22.dp, volume.removable) }, indent = 16) {
                vm.openInActiveWindow(Location.Folder(volume.path))
            }
        }
    }
}

@Composable
private fun NavItem(label: String, selected: Boolean, icon: @Composable () -> Unit, indent: Int = 0, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .vistaSelection(selected)
            .clickable(onClick = onClick)
            .padding(start = (8 + indent).dp, top = 7.dp, bottom = 7.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = Vista.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// MARK: Volet des détails

@Composable
private fun DetailsPane(vm: AppViewModel, window: ExplorerWindowState, modifier: Modifier) {
    val selected = vm.selectedEntries(window)
    Row(
        modifier
            .fillMaxWidth()
            .height(76.dp)
            .background(Brush.verticalGradient(listOf(Vista.DetailsTop, Vista.DetailsBottom)))
            .drawBehind { drawLine(Vista.DetailsBorder, Offset(0f, 0f), Offset(size.width, 0f), 2f) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            selected.size == 1 -> {
                val entry = selected[0]
                EntryIcon(entry, 54.dp, allowThumbnail = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(entry.displayName(vm.showExtensions), fontSize = 15.sp, color = Vista.Text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(entry.typeLabel, fontSize = 12.sp, color = Vista.TextSecondary, maxLines = 1)
                    DetailLine("Modifié le", formatDate(entry.lastModified))
                    if (!entry.isDirectory) DetailLine("Taille", formatSize(entry.size))
                }
            }
            selected.size > 1 -> {
                FolderIcon(50.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${selected.size} éléments sélectionnés", fontSize = 15.sp, color = Vista.Text, fontWeight = FontWeight.SemiBold)
                    DetailLine("Taille", formatSize(selected.filter { !it.isDirectory }.sumOf { it.size }))
                }
            }
            else -> {
                when (window.location) {
                    Location.Computer -> ComputerIcon(50.dp)
                    is Location.Folder -> FolderIcon(50.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(vm.title(window.location), fontSize = 15.sp, color = Vista.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    val count = (window.searchResults ?: window.entries).size
                    Text(
                        if (window.location is Location.Computer) "${vm.volumes.size} lecteur(s)" else countLabel(count),
                        fontSize = 12.sp, color = Vista.TextSecondary,
                    )
                    vm.clipboard?.let { clip ->
                        Text(
                            "${if (clip.cut) "Coupé" else "Copié"} : ${pluralize(clip.paths.size, "élément")} prêt(s) à coller",
                            fontSize = 12.sp, color = Vista.Link,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text("$label : ", fontSize = 12.sp, color = Vista.TextSecondary)
        Text(value, fontSize = 12.sp, color = Vista.Text, maxLines = 1)
    }
}
