package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.data.FileEntry
import fr.meltech.aerofiles.data.SortKey
import fr.meltech.aerofiles.data.SortSpec
import fr.meltech.aerofiles.data.formatDate
import fr.meltech.aerofiles.data.formatSize
import fr.meltech.aerofiles.data.pluralize
import fr.meltech.aerofiles.data.sortedBySpec
import fr.meltech.aerofiles.ui.ExplorerWindowState
import fr.meltech.aerofiles.ui.ViewMode
import fr.meltech.aerofiles.ui.theme.Vista
import fr.meltech.aerofiles.ui.vista.EntryIcon
import fr.meltech.aerofiles.ui.vista.MenuEntry
import fr.meltech.aerofiles.ui.vista.VistaMenu
import fr.meltech.aerofiles.ui.vista.vistaSelection
import java.io.File

/** Actions sur un élément, fournies par la fenêtre. */
class ItemCallbacks(
    val onTap: (FileEntry) -> Unit,
    val onOpen: (FileEntry) -> Unit,
    val contextMenu: (FileEntry) -> List<MenuEntry>,
)

@Composable
fun FolderContent(
    window: ExplorerWindowState,
    entries: List<FileEntry>,
    showExtensions: Boolean,
    isSearch: Boolean,
    callbacks: ItemCallbacks,
    onSort: (SortSpec) -> Unit,
) {
    val sorted = remember(entries, window.sort) { entries.sortedBySpec(window.sort) }
    val selected = window.selection.toSet()
    when (window.viewMode) {
        ViewMode.DETAILS -> DetailsView(window, sorted, selected, showExtensions, isSearch, callbacks, onSort)
        ViewMode.TILES -> GridView(window, sorted, selected, showExtensions, callbacks, 230.dp) { entry, sel ->
            TileItem(entry, sel, window.selectionMode, showExtensions, isSearch)
        }
        ViewMode.LARGE_ICONS -> GridView(window, sorted, selected, showExtensions, callbacks, 104.dp) { entry, sel ->
            IconItem(entry, sel, window.selectionMode, showExtensions, 64.dp)
        }
        ViewMode.EXTRA_LARGE_ICONS -> GridView(window, sorted, selected, showExtensions, callbacks, 168.dp) { entry, sel ->
            IconItem(entry, sel, window.selectionMode, showExtensions, 128.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemContainer(
    entry: FileEntry,
    selected: Boolean,
    callbacks: ItemCallbacks,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(modifier) {
        Box(
            Modifier
                .vistaSelection(selected, pressed)
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onClick = { callbacks.onTap(entry) },
                    onDoubleClick = { callbacks.onOpen(entry) },
                    onLongClick = { menuOpen = true },
                )
        ) { content() }
        VistaMenu(menuOpen, { menuOpen = false }, if (menuOpen) callbacks.contextMenu(entry) else emptyList())
    }
}

@Composable
private fun SelectionCheck(selected: Boolean, visible: Boolean) {
    if (!visible) return
    Box(
        Modifier
            .size(16.dp)
            .border(1.dp, Color(0xFF8E8F8F))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF1B4A8A), modifier = Modifier.size(14.dp))
    }
}

// MARK: Détails

@Composable
private fun DetailsView(
    window: ExplorerWindowState,
    entries: List<FileEntry>,
    selected: Set<String>,
    showExtensions: Boolean,
    isSearch: Boolean,
    callbacks: ItemCallbacks,
    onSort: (SortSpec) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val showDate = maxWidth >= 400.dp
        val showType = maxWidth >= 640.dp
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(Brush.verticalGradient(listOf(Vista.HeaderTop, Vista.HeaderBottom)))
            ) {
                HeaderCell(SortKey.NAME, window.sort, onSort, Modifier.weight(1f))
                if (showDate) HeaderCell(SortKey.DATE, window.sort, onSort, Modifier.width(132.dp))
                if (showType) HeaderCell(SortKey.TYPE, window.sort, onSort, Modifier.width(170.dp))
                HeaderCell(SortKey.SIZE, window.sort, onSort, Modifier.width(84.dp), alignEnd = true)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Vista.HeaderSeparator))
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(4.dp)) {
                items(entries, key = { it.path }) { entry ->
                    ItemContainer(entry, entry.path in selected, callbacks, Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        Row(
                            Modifier.fillMaxWidth().height(if (isSearch) 48.dp else 40.dp).padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SelectionCheck(entry.path in selected, window.selectionMode)
                            if (window.selectionMode) Spacer(Modifier.width(8.dp))
                            EntryIcon(entry, 26.dp, allowThumbnail = false)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.displayName(showExtensions), fontSize = 14.sp, color = Vista.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (isSearch) {
                                    Text(File(entry.path).parent ?: "", fontSize = 11.sp, color = Vista.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                } else if (!showDate) {
                                    Text(formatDate(entry.lastModified), fontSize = 11.sp, color = Vista.TextSecondary, maxLines = 1)
                                }
                            }
                            if (showDate) Text(formatDate(entry.lastModified), Modifier.width(132.dp).padding(start = 6.dp), fontSize = 13.sp, color = Vista.TextSecondary, maxLines = 1)
                            if (showType) Text(entry.typeLabel, Modifier.width(170.dp).padding(start = 6.dp), fontSize = 13.sp, color = Vista.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (entry.isDirectory) "" else formatSize(entry.size),
                                Modifier.width(84.dp),
                                fontSize = 13.sp, color = Vista.TextSecondary, maxLines = 1, textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(key: SortKey, sort: SortSpec, onSort: (SortSpec) -> Unit, modifier: Modifier, alignEnd: Boolean = false) {
    val active = sort.key == key
    Box(
        modifier
            .fillMaxSize()
            .background(if (active) Brush.verticalGradient(listOf(Color(0xFFF3F8FD), Color(0xFFDCEBF8))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable { onSort(if (active) sort.copy(ascending = !sort.ascending) else SortSpec(key, true)) }
            .padding(horizontal = 8.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(key.label, fontSize = 13.sp, color = Vista.HeaderText, maxLines = 1)
        if (active) {
            Icon(
                if (sort.ascending) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null, tint = Color(0xFF6F8CB0),
                modifier = Modifier.size(14.dp).align(Alignment.TopCenter),
            )
        }
        Box(Modifier.align(Alignment.CenterEnd).width(1.dp).height(20.dp).background(Vista.HeaderSeparator))
    }
}

// MARK: Grilles (mosaïques, icônes)

@Composable
private fun GridView(
    window: ExplorerWindowState,
    entries: List<FileEntry>,
    selected: Set<String>,
    showExtensions: Boolean,
    callbacks: ItemCallbacks,
    minCell: Dp,
    item: @Composable (FileEntry, Boolean) -> Unit,
) {
    LazyVerticalGrid(
        GridCells.Adaptive(minCell),
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(entries, key = { it.path }) { entry ->
            val sel = entry.path in selected
            ItemContainer(entry, sel, callbacks) { item(entry, sel) }
        }
    }
}

@Composable
private fun TileItem(entry: FileEntry, selected: Boolean, selectionMode: Boolean, showExtensions: Boolean, isSearch: Boolean) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        SelectionCheck(selected, selectionMode)
        if (selectionMode) Spacer(Modifier.width(6.dp))
        EntryIcon(entry, 52.dp, allowThumbnail = true)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.displayName(showExtensions), fontSize = 14.sp, color = Vista.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (isSearch) File(entry.path).parent ?: "" else entry.typeLabel, fontSize = 12.sp, color = Vista.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (entry.isDirectory) formatDate(entry.lastModified) else formatSize(entry.size), fontSize = 12.sp, color = Vista.TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun IconItem(entry: FileEntry, selected: Boolean, selectionMode: Boolean, showExtensions: Boolean, iconSize: Dp) {
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EntryIcon(entry, iconSize, allowThumbnail = true)
            Spacer(Modifier.height(4.dp))
            Text(
                entry.displayName(showExtensions),
                fontSize = 13.sp, color = Vista.Text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                lineHeight = 15.sp,
            )
        }
        Box(Modifier.align(Alignment.TopStart).padding(4.dp)) { SelectionCheck(selected, selectionMode) }
    }
}

// MARK: Messages de la zone de contenu

@Composable
fun ContentMessage(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(top = 28.dp, start = 16.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, fontSize = 14.sp, color = Vista.TextSecondary, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

/** Bandeau d'information jaune pâle, en haut des résultats de recherche. */
@Composable
fun InfoBar(text: String, searching: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFFFE1))
            .border(1.dp, Color(0xFFE5E3B8))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF6B6B3A), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, color = Color(0xFF3F3F1F), modifier = Modifier.weight(1f), maxLines = 2)
        if (searching) Text("Recherche…", fontSize = 12.sp, color = Color(0xFF6B6B3A), fontWeight = FontWeight.Medium)
    }
}

/** Le texte affiché quand un dossier est vide. */
const val EMPTY_FOLDER = "Ce dossier est vide."

fun countLabel(count: Int) = pluralize(count, "élément")
