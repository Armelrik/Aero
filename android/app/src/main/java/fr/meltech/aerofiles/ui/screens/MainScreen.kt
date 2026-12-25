package fr.meltech.aerofiles.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.AppTab
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.aero.AuroraBackground
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.theme.Aero

private val TAB_BAR_SPACE = 92.dp

@Composable
fun MainScreen(vm: AppViewModel, onRequestAccess: () -> Unit) {
    BackHandler(enabled = vm.tab == AppTab.EXPLORER && (vm.browser.selectionMode || vm.parentOf(vm.browser.path) != null)) {
        val b = vm.browser
        if (b.selectionMode) vm.endSelection(b) else vm.up(b)
    }
    BackHandler(enabled = vm.tab == AppTab.DUAL && vm.parentOf(vm.panes[vm.activePane].path) != null) {
        vm.up(vm.panes[vm.activePane])
    }
    BackHandler(enabled = vm.tab != AppTab.HOME && vm.openCategory == null) { vm.tab = AppTab.HOME }

    AuroraBackground {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            val needsAccess = !vm.hasAccess && vm.tab != AppTab.HOME
            when {
                needsAccess -> AccessScreen(onRequestAccess, TAB_BAR_SPACE)
                vm.tab == AppTab.HOME -> if (vm.hasAccess) HomeScreen(vm, TAB_BAR_SPACE) else AccessScreen(onRequestAccess, TAB_BAR_SPACE)
                vm.tab == AppTab.EXPLORER -> ExplorerScreen(vm, TAB_BAR_SPACE)
                vm.tab == AppTab.DUAL -> DualPaneScreen(vm, TAB_BAR_SPACE)
                vm.tab == AppTab.CATEGORIES -> CategoriesScreen(vm, TAB_BAR_SPACE)
                vm.tab == AppTab.CLEANER -> CleanerScreen(vm, TAB_BAR_SPACE)
                vm.tab == AppTab.SEARCH -> SearchScreen(vm, TAB_BAR_SPACE)
            }
            TabBar(vm, Modifier.align(Alignment.BottomCenter))
        }
        AppDialogs(vm)
    }
}

@Composable
private fun TabBar(vm: AppViewModel, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.weight(1f).height(64.dp).background(Color(0xFF062823).copy(alpha = 0.93f), RoundedCornerShape(32.dp)).glass(RoundedCornerShape(32.dp), tint = Aero.Emerald).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(vm, AppTab.HOME, Icons.Filled.Home)
            TabItem(vm, AppTab.EXPLORER, Icons.Filled.Folder)
            TabItem(vm, AppTab.DUAL, Icons.Filled.VerticalSplit)
            TabItem(vm, AppTab.CATEGORIES, Icons.Filled.GridView)
            TabItem(vm, AppTab.CLEANER, Icons.Filled.AutoAwesome)
        }
        val searchOn = vm.tab == AppTab.SEARCH
        Box(
            Modifier.size(64.dp).background(Color(0xFF062823).copy(alpha = 0.93f), CircleShape)
                .glass(CircleShape, tint = if (searchOn) Aero.Lime else Aero.Emerald, strength = 2.2f)
                .clickableNoRipple { vm.tab = AppTab.SEARCH },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Search, "Recherche", tint = if (searchOn) Aero.Lime else Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(vm: AppViewModel, tab: AppTab, icon: ImageVector) {
    val on = vm.tab == tab
    Column(
        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp))
            .background(if (on) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickableNoRipple {
                if (tab == AppTab.CATEGORIES && vm.tab == AppTab.CATEGORIES) vm.openCategory = null
                vm.tab = tab
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (on) Aero.Lime else Color.White, modifier = Modifier.size(24.dp))
        Text(if (tab == AppTab.DUAL) "Double" else tab.label, color = if (on) Aero.Lime else Color.White, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Clip, lineHeight = 11.sp)
    }
}
