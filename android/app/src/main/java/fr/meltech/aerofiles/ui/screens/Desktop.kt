package fr.meltech.aerofiles.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.vista.AuroraBackground
import fr.meltech.aerofiles.ui.vista.aeroGlass

/** Le « bureau » : fond aurore, fenêtre active, barre des tâches, menu Démarrer et volet de navigation. */
@Composable
fun Desktop(
    vm: AppViewModel,
    showAccessPrompt: Boolean,
    onRequestAccess: () -> Unit,
    onDismissAccess: () -> Unit,
    onMinimize: () -> Unit,
    onQuit: () -> Unit,
) {
    val window = vm.activeWindow
    BackHandler(enabled = vm.startMenuOpen) { vm.startMenuOpen = false }
    BackHandler(enabled = !vm.startMenuOpen && vm.navigationPaneOpen) { vm.navigationPaneOpen = false }
    BackHandler(enabled = !vm.startMenuOpen && !vm.navigationPaneOpen && window != null &&
        (window.searchQuery.isNotEmpty() || window.selectionMode || window.selection.isNotEmpty() || window.canGoBack)
    ) {
        val w = window ?: return@BackHandler
        when {
            w.searchQuery.isNotEmpty() -> vm.cancelSearch(w)
            w.selectionMode || w.selection.isNotEmpty() -> vm.clearSelection(w)
            else -> vm.back(w)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AuroraBackground(Modifier.fillMaxSize(), LocalAero.current.glass)
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).then(if (vm.maximized) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))) {
                if (window != null) {
                    ExplorerWindow(
                        vm, window,
                        onMinimize = onMinimize,
                        onCloseWindow = { if (!vm.closeWindow(window)) onQuit() },
                        onRequestAccess = onRequestAccess,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Taskbar(vm)
        }

        // Volet de navigation (téléphones) : panneau qui glisse depuis la gauche.
        if (vm.navigationPaneOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(remember { MutableInteractionSource() }, indication = null) { vm.navigationPaneOpen = false }
            )
        }
        AnimatedVisibility(
            vm.navigationPaneOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(280.dp)
                    .shadow(16.dp)
                    .aeroGlass(LocalAero.current)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(6.dp)
            ) {
                NavigationPane(vm, Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)))
            }
        }

        // Menu Démarrer, au-dessus de la barre des tâches.
        if (vm.startMenuOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(remember { MutableInteractionSource() }, indication = null) { vm.startMenuOpen = false }
            )
        }
        StartMenu(
            vm,
            onQuit = onQuit,
            onLock = onMinimize,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 46.dp),
        )

        AppDialogs(vm)
        if (showAccessPrompt) AccessPrompt(onContinue = onRequestAccess, onCancel = onDismissAccess)
    }
}
