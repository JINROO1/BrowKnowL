package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.GlobalSearchEngine
import com.browknow.launcher.platform.GlobalSearchItem
import com.browknow.launcher.platform.GlobalSearchKind
import com.browknow.launcher.platform.HomePage
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.VncProfilesStore
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun GlobalSearchOverlay(
    state: LauncherUiState,
    pages: List<HomePage>,
    onOpenInternalApp: (AppId) -> Unit,
    onLaunchDeviceApp: (String) -> Unit,
    onOpenVncProfile: (String) -> Unit,
    onRunTerminalCmd: (String) -> Unit,
    onSelectHomePage: (String) -> Unit,
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val vncProfiles = remember { VncProfilesStore.load(ctx) }
    val shortcuts = remember { LauncherExpansionStore.loadShortcuts(ctx) }
    val snippets = remember { LauncherExpansionStore.loadSnippets(ctx) }

    val results = remember(query, state.installedApps, state.packages, state.hiddenDeviceApps, state.hiddenInternalApps, pages) {
        GlobalSearchEngine.search(
            query = query,
            deviceApps = state.installedApps,
            hiddenDeviceApps = state.hiddenDeviceApps,
            hiddenInternalApps = state.hiddenInternalApps,
            packages = state.packages,
            vncProfiles = vncProfiles,
            shortcuts = shortcuts,
            snippets = snippets,
            pages = pages
        )
    }

    fun activate(item: GlobalSearchItem) {
        when (item.kind) {
            GlobalSearchKind.INTERNAL_APP -> runCatching { AppId.valueOf(item.target) }.getOrNull()?.let(onOpenInternalApp)
            GlobalSearchKind.ANDROID_APP -> onLaunchDeviceApp(item.target)
            GlobalSearchKind.VNC_PROFILE -> onOpenVncProfile(item.target)
            GlobalSearchKind.SNIPPET -> onRunTerminalCmd(item.target)
            GlobalSearchKind.LINUX_PKG -> onOpenInternalApp(AppId.PACKAGES)
            GlobalSearchKind.HOME_PAGE -> onSelectHomePage(item.target)
            GlobalSearchKind.SHORTCUT -> {
                val sc = shortcuts.firstOrNull { it.id == item.target }
                if (sc != null) {
                    if (sc.kind == com.browknow.launcher.platform.LinuxShortcutKind.VNC_PROFILE) {
                        onOpenVncProfile(sc.target)
                    } else {
                        onRunTerminalCmd(sc.target)
                    }
                }
            }
        }
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.s0.copy(alpha = 0.96f))
            .clickable(enabled = false) {}
            .testTag("global_search_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Búsqueda global", color = c.tx, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.testTag("global_search_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar búsqueda global", tint = c.tx)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Apps, paquetes Debian, VNC, comandos o pantallas...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("global_search_input")
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.id }) { item ->
                    val icon = when (item.kind) {
                        GlobalSearchKind.ANDROID_APP -> Icons.Rounded.Android
                        GlobalSearchKind.INTERNAL_APP -> Icons.Rounded.Layers
                        GlobalSearchKind.LINUX_PKG -> Icons.Rounded.Inventory2
                        GlobalSearchKind.VNC_PROFILE -> Icons.Rounded.DesktopWindows
                        GlobalSearchKind.SHORTCUT, GlobalSearchKind.SNIPPET -> Icons.Rounded.Terminal
                        GlobalSearchKind.HOME_PAGE -> Icons.Rounded.Layers
                    }
                    val color = when (item.kind) {
                        GlobalSearchKind.ANDROID_APP -> BkAndroid
                        GlobalSearchKind.VNC_PROFILE -> BkCyan
                        GlobalSearchKind.LINUX_PKG -> BkAmber
                        else -> BkCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s1,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth().clickable { activate(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, color = c.tx2, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill(item.kind.badge, color, compact = true)
                        }
                    }
                }
            }
        }
    }
}
