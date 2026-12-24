package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.HomeFolder
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.SquircleAppIcon
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.platform.InstalledAndroidApp
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun HomeSurface(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLongPressApp: (AppId) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenShade: () -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWidgetConfig: () -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenStudio: () -> Unit,
    onLock: () -> Unit,
    onLaunchDeviceApp: (String) -> Unit = {},
    onUnpinDeviceApp: (String) -> Unit = {},
    onOpenFolder: (String?) -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onRenameFolder: (String, String) -> Unit = { _, _ -> },
    onDeleteFolder: (String) -> Unit = {},
    onToggleInternalInFolder: (String, AppId) -> Unit = { _, _ -> },
    onToggleDeviceInFolder: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val m = LocalAdaptiveMetrics.current
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    val visibleHomeApps = remember(state.homeApps, state.hiddenInternalApps) {
        state.homeApps.filterNot { it in state.hiddenInternalApps }
    }
    val pinnedDeviceResolved = remember(state.pinnedDeviceApps, state.installedApps, state.hiddenDeviceApps) {
        val byPkg = state.installedApps.associateBy { it.packageName }
        state.pinnedDeviceApps
            .filterNot { it in state.hiddenDeviceApps }
            .mapNotNull { byPkg[it] }
    }

    val gestureModifier = Modifier.pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total < -75f) onOpenDrawer()
                else if (total > 75f) onOpenShade()
            },
            onVerticalDrag = { _, dragAmount -> total += dragAmount }
        )
    }

    if (m.widgetColumn) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .then(gestureModifier)
                .padding(horizontal = m.pad, vertical = m.gap),
            horizontalArrangement = Arrangement.spacedBy(m.gap * 1.4f)
        ) {
            LazyColumn(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(m.gap),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    ConfiguredWidgetFeed(
                        state = state,
                        onOpenApp = onOpenApp,
                        onOpenPalette = onOpenPalette,
                        onToggleEngineRunning = onToggleEngineRunning,
                        onToggleRadio = onToggleRadio,
                        onOpenWallpaperSettings = onOpenWallpaperSettings,
                        onOpenPermissions = onOpenPermissions,
                        onLock = onLock
                    )
                }
                item {
                    HomeQuickActionsRow(
                        onOpenWidgetConfig = onOpenWidgetConfig,
                        onOpenWallpaperSettings = onOpenWallpaperSettings,
                        onOpenStudio = onOpenStudio,
                        onCreateFolderClick = { showCreateFolderDialog = true }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(0.62f).fillMaxHeight().testTag("home_feed_list"),
                verticalArrangement = Arrangement.spacedBy(m.gap),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (state.folders.isNotEmpty()) {
                    item {
                        FoldersStripSection(
                            folders = state.folders,
                            onOpenFolder = { onOpenFolder(it) }
                        )
                    }
                }
                if (pinnedDeviceResolved.isNotEmpty()) {
                    item {
                        PinnedDeviceAppsSection(
                            apps = pinnedDeviceResolved,
                            cols = m.cols.coerceIn(3, 8),
                            onLaunch = onLaunchDeviceApp,
                            onUnpin = onUnpinDeviceApp
                        )
                    }
                }
                item {
                    AppGridSection(
                        apps = visibleHomeApps,
                        cols = m.cols.coerceIn(3, 8),
                        state = state,
                        onOpenApp = onOpenApp,
                        onLongPressApp = onLongPressApp
                    )
                }
                item { DrawerHintRow(onOpenDrawer) }
            }
        }
    } else if (m.shortHeight) {
        LazyColumn(
            modifier = modifier.fillMaxSize().then(gestureModifier).testTag("home_feed_list"),
            contentPadding = PaddingValues(horizontal = m.pad, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                HomeQuickActionsRow(
                    onOpenWidgetConfig = onOpenWidgetConfig,
                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                    onOpenStudio = onOpenStudio,
                    onCreateFolderClick = { showCreateFolderDialog = true }
                )
            }
            if (state.folders.isNotEmpty()) {
                item {
                    FoldersStripSection(
                        folders = state.folders,
                        onOpenFolder = { onOpenFolder(it) }
                    )
                }
            }
            if (pinnedDeviceResolved.isNotEmpty()) {
                item {
                    PinnedDeviceAppsSection(
                        apps = pinnedDeviceResolved,
                        cols = m.cols.coerceIn(4, 8),
                        onLaunch = onLaunchDeviceApp,
                        onUnpin = onUnpinDeviceApp
                    )
                }
            }
            item {
                AppGridSection(
                    apps = visibleHomeApps,
                    cols = m.cols.coerceIn(4, 8),
                    state = state,
                    onOpenApp = onOpenApp,
                    onLongPressApp = onLongPressApp
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize().then(gestureModifier).testTag("home_feed_list"),
            contentPadding = PaddingValues(horizontal = m.pad, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(m.gap * 1.05f)
        ) {
            item {
                ConfiguredWidgetFeed(
                    state = state,
                    onOpenApp = onOpenApp,
                    onOpenPalette = onOpenPalette,
                    onToggleEngineRunning = onToggleEngineRunning,
                    onToggleRadio = onToggleRadio,
                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                    onOpenPermissions = onOpenPermissions,
                    onLock = onLock
                )
            }
            item {
                HomeQuickActionsRow(
                    onOpenWidgetConfig = onOpenWidgetConfig,
                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                    onOpenStudio = onOpenStudio,
                    onCreateFolderClick = { showCreateFolderDialog = true }
                )
            }
            if (state.folders.isNotEmpty()) {
                item {
                    FoldersStripSection(
                        folders = state.folders,
                        onOpenFolder = { onOpenFolder(it) }
                    )
                }
            }
            if (pinnedDeviceResolved.isNotEmpty()) {
                item {
                    PinnedDeviceAppsSection(
                        apps = pinnedDeviceResolved,
                        cols = m.cols.coerceIn(3, 6),
                        onLaunch = onLaunchDeviceApp,
                        onUnpin = onUnpinDeviceApp
                    )
                }
            }
            item {
                AppGridSection(
                    apps = visibleHomeApps,
                    cols = m.cols.coerceIn(3, 6),
                    state = state,
                    onOpenApp = onOpenApp,
                    onLongPressApp = onLongPressApp
                )
            }
            item { DrawerHintRow(onOpenDrawer) }
        }
    }

    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        val c = LocalBrowKnowColors.current
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = c.s1,
            title = { Text("Nueva carpeta en Inicio", color = c.tx) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Ej. Herramientas, Red, Juegos...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("home_create_folder_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = name.trim()
                        showCreateFolderDialog = false
                        if (trimmed.isNotEmpty()) onCreateFolder(trimmed)
                    },
                    enabled = name.isNotBlank()
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancelar") }
            }
        )
    }

    val openFolder = state.folders.firstOrNull { it.id == state.openFolderId }
    if (openFolder != null) {
        HomeFolderModal(
            folder = openFolder,
            installedDeviceApps = state.installedApps,
            onDismiss = { onOpenFolder(null) },
            onOpenInternal = { app ->
                onOpenFolder(null)
                onOpenApp(app)
            },
            onLaunchDevice = { pkg ->
                onOpenFolder(null)
                onLaunchDeviceApp(pkg)
            },
            onRename = { newName -> onRenameFolder(openFolder.id, newName) },
            onDelete = { onDeleteFolder(openFolder.id) },
            onToggleInternal = { app -> onToggleInternalInFolder(openFolder.id, app) },
            onToggleDevice = { pkg -> onToggleDeviceInFolder(openFolder.id, pkg) }
        )
    }
}

@Composable
private fun HomeQuickActionsRow(
    onOpenWidgetConfig: () -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenStudio: () -> Unit,
    onCreateFolderClick: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenWidgetConfig).testTag("home_edit_widgets_button")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Widgets", color = c.tx, style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onCreateFolderClick).testTag("home_new_folder_button")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = BkCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Carpeta", color = c.tx, style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenWallpaperSettings).testTag("home_wallpaper_button")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Fondo", color = c.tx, style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenStudio)
        ) {
            Text("Estudio →", color = c.tx2, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun FoldersStripSection(
    folders: List<HomeFolder>,
    onOpenFolder: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_folders_section")
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        folders.forEach { folder ->
            val count = folder.internalApps.size + folder.deviceApps.size
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.glassPanel,
                border = BorderStroke(1.dp, c.line),
                modifier = Modifier
                    .width(126.dp)
                    .clickable { onOpenFolder(folder.id) }
                    .testTag("home_folder_${folder.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = folder.name, tint = BkCyan, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.name, color = c.tx, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$count apps", color = c.tx3, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedDeviceAppsSection(
    apps: List<InstalledAndroidApp>,
    cols: Int,
    onLaunch: (String) -> Unit,
    onUnpin: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Apps Android ancladas", color = c.tx3, style = MaterialTheme.typography.labelSmall)
        apps.chunked(cols).forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                rowApps.forEach { app ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onLaunch(app.packageName) },
                                onLongClick = { onUnpin(app.packageName) }
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(m.iconTarget).clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(m.iconTarget).clip(RoundedCornerShape(16.dp)).background(c.s2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(app.label.take(1).uppercase(), color = c.tx, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            app.label,
                            color = c.tx,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(cols - rowApps.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HomeFolderModal(
    folder: HomeFolder,
    installedDeviceApps: List<InstalledAndroidApp>,
    onDismiss: () -> Unit,
    onOpenInternal: (AppId) -> Unit,
    onLaunchDevice: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onToggleInternal: (AppId) -> Unit,
    onToggleDevice: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    var editingName by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id) { mutableStateOf(folder.name) }
    var showManageApps by remember(folder.id) { mutableStateOf(false) }
    val deviceByPkg = remember(installedDeviceApps) { installedDeviceApps.associateBy { it.packageName } }
    val deviceInFolder = remember(folder.deviceApps, deviceByPkg) { folder.deviceApps.mapNotNull { deviceByPkg[it] } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.s1,
        shape = RoundedCornerShape(24.dp),
        title = {
            if (editingName) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = BkCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(folder.name, color = c.tx, modifier = Modifier.weight(1f))
                    IconButton(onClick = { editingName = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Renombrar carpeta", tint = c.tx2)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar carpeta", tint = c.tx3)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingName) {
                    Button(
                        onClick = {
                            editingName = false
                            onRename(draftName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Guardar nombre") }
                }

                if (folder.internalApps.isEmpty() && deviceInFolder.isEmpty()) {
                    Text("Carpeta vacía. Pulsa 'Gestionar apps' para añadir aplicaciones.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                } else {
                    folder.internalApps.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { app ->
                                SquircleAppIcon(
                                    app = app,
                                    iconSize = 48.dp,
                                    onClick = { onOpenInternal(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                    deviceInFolder.forEach { dApp ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.s2,
                            modifier = Modifier.fillMaxWidth().clickable { onLaunchDevice(dApp.packageName) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (dApp.icon != null) {
                                    Image(bitmap = dApp.icon, contentDescription = dApp.label, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)))
                                }
                                Text(dApp.label, color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showManageApps = !showManageApps },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showManageApps) "Ocultar selector" else "Gestionar apps en carpeta")
                }

                if (showManageApps) {
                    Text("Apps BrowKnow:", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    AppId.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { app ->
                                val selected = app in folder.internalApps
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleInternal(app) },
                                    label = { Text(app.shortTitle, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (installedDeviceApps.isNotEmpty()) {
                        Text("Apps Android:", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                        installedDeviceApps.take(18).forEach { dApp ->
                            val selected = dApp.packageName in folder.deviceApps
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleDevice(dApp.packageName) },
                                label = { Text(dApp.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun AppGridSection(
    apps: List<AppId>,
    cols: Int,
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLongPressApp: (AppId) -> Unit
) {
    val m = LocalAdaptiveMetrics.current
    val rows = apps.chunked(cols)
    Column(verticalArrangement = Arrangement.spacedBy(m.gap * 1.1f)) {
        rows.forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                rowApps.forEach { app ->
                    val badge = when (app) {
                        AppId.MESSAGES -> state.unreadMessagesCount
                        AppId.PACKAGES -> state.availableUpdatesCount
                        else -> 0
                    }
                    SquircleAppIcon(
                        app = app,
                        iconSize = m.iconTarget,
                        badgeCount = badge,
                        onClick = { onOpenApp(app) },
                        onLongClick = { onLongPressApp(app) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(cols - rowApps.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DrawerHintRow(onOpenDrawer: () -> Unit) {
    val c = LocalBrowKnowColors.current
    Box(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDrawer).padding(vertical = 8.dp).testTag("home_drawer_hint"),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = c.tx3, modifier = Modifier.size(16.dp))
            Text("Desliza arriba para apps del dispositivo y Linux", color = c.tx3, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun AdaptiveDock(
    apps: List<AppId>,
    isRail: Boolean,
    unreadMessages: Int,
    updatesCount: Int,
    onOpenApp: (AppId) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    if (isRail) {
        GlassCard(modifier = modifier.fillMaxHeight().width(m.railWidth).padding(vertical = m.gap, horizontal = 6.dp), cornerRadius = 26.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("dock_drawer_button")) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Todas las apps", tint = c.accent)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    apps.take(4).forEach { app ->
                        val badge = when (app) {
                            AppId.MESSAGES -> unreadMessages
                            AppId.PACKAGES -> updatesCount
                            else -> 0
                        }
                        SquircleAppIcon(app = app, iconSize = 48.dp, showLabel = false, badgeCount = badge, onClick = { onOpenApp(app) })
                    }
                }
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(BkAndroid))
            }
        }
    } else {
        GlassCard(modifier = modifier.fillMaxWidth().padding(horizontal = m.pad, vertical = 4.dp), cornerRadius = 26.dp) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("dock_drawer_button")) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Todas las apps", tint = c.accent)
                }
                apps.take(4).forEach { app ->
                    val badge = when (app) {
                        AppId.MESSAGES -> unreadMessages
                        AppId.PACKAGES -> updatesCount
                        else -> 0
                    }
                    SquircleAppIcon(app = app, iconSize = 48.dp, showLabel = false, badgeCount = badge, onClick = { onOpenApp(app) })
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    threeButtons: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    if (threeButtons) {
        Row(modifier = modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("nav_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás", tint = c.tx2, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onHome, modifier = Modifier.testTag("nav_home_button")) {
                Icon(Icons.Rounded.Circle, contentDescription = "Inicio", tint = c.tx, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onRecents, modifier = Modifier.testTag("nav_recents_button")) {
                Icon(Icons.Rounded.CropSquare, contentDescription = "Recientes", tint = c.tx2, modifier = Modifier.size(18.dp))
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth().height(22.dp).clickable(onClick = onHome).testTag("nav_gesture_pill"), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.width(108.dp).height(4.dp).clip(CircleShape).background(c.tx.copy(alpha = 0.42f)))
        }
    }
}
