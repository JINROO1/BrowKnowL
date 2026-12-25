package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.AppWorld
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.SquircleAppIcon
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.design.appIconVector
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun AppDrawerOverlay(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLongPressApp: (AppId) -> Unit,
    onLaunchDeviceApp: (String) -> Unit,
    onOpenDeviceAppInfo: (String) -> Unit,
    onTogglePinDeviceApp: (String) -> Unit = {},
    onToggleHideDeviceApp: (String) -> Unit = {},
    onExportDeviceApk: (String, String) -> Unit = { _, _ -> },
    onUninstallDeviceApp: (String) -> Unit = {},
    onToggleDeviceInFolder: (String, String) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(if (state.installedApps.isNotEmpty()) "Dispositivo" else "Todas") }
    var showHidden by remember { mutableStateOf(false) }
    val tabs = listOf("Dispositivo", "Todas", "Linux", "Sistema", "Recientes")

    val filteredInternal = remember(query, tab, state.recentApps, state.hiddenInternalApps, showHidden) {
        val base = when (tab) {
            "Linux" -> AppId.entries.filter { it.world == AppWorld.LINUX }
            "Sistema" -> AppId.entries.filter { it.world == AppWorld.SYSTEM }
            "Recientes" -> state.recentApps
            else -> AppId.entries
        }.filter { showHidden || it !in state.hiddenInternalApps }
        if (query.isBlank()) base
        else base.filter { it.title.contains(query, true) || it.description.contains(query, true) }
    }

    val filteredDevice = remember(query, state.installedApps, state.hiddenDeviceApps, showHidden) {
        val visible = state.installedApps.filter { showHidden || it.packageName !in state.hiddenDeviceApps }
        if (query.isBlank()) visible
        else visible.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.s0.copy(alpha = 0.96f))
            .clickable(enabled = false) {}
            .testTag("app_drawer_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(m.pad)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (tab == "Dispositivo") "Apps del dispositivo (${filteredDevice.size})" else "Aplicaciones",
                    color = c.tx,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("drawer_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar cajón", tint = c.tx)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar app...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("drawer_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                tabs.forEach { t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t, maxLines = 1) }
                    )
                }
                FilterChip(
                    selected = showHidden,
                    onClick = { showHidden = !showHidden },
                    label = { Text(if (showHidden) "Ocultas ON" else "Mostrar ocultas", maxLines = 1) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val cols = m.cols.coerceIn(3, 8)
            if (tab == "Dispositivo") {
                if (filteredDevice.isEmpty()) {
                    Text("No se encontraron apps del dispositivo (concede QUERY_ALL_PACKAGES si aplica).", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredDevice, key = { it.packageName }) { app ->
                            val isPinned = app.packageName in state.pinnedDeviceApps
                            val isHidden = app.packageName in state.hiddenDeviceApps
                            var menuExpanded by remember { mutableStateOf(false) }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.s1,
                                border = BorderStroke(1.dp, if (isPinned) BkCyan.copy(alpha = 0.5f) else c.line),
                                modifier = Modifier.fillMaxWidth().clickable { onLaunchDeviceApp(app.packageName) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(c.s3),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(app.label.take(1).uppercase(), color = c.tx, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(app.label, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            if (isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "Anclada", tint = BkCyan, modifier = Modifier.size(14.dp))
                                            if (isHidden) StatusPill("OCULTA", BkAmber, compact = true)
                                        }
                                        Text(app.packageName, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de ${app.label}", tint = c.tx2)
                                        }
                                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                            DropdownMenuItem(text = { Text("Abrir") }, onClick = { menuExpanded = false; onLaunchDeviceApp(app.packageName) })
                                            DropdownMenuItem(text = { Text(if (isPinned) "Quitar del Inicio" else "Anclar al Inicio") }, onClick = { menuExpanded = false; onTogglePinDeviceApp(app.packageName) })
                                            state.folders.forEach { folder ->
                                                val inFld = app.packageName in folder.deviceApps
                                                DropdownMenuItem(
                                                    text = { Text(if (inFld) "Quitar de '${folder.name}'" else "Añadir a '${folder.name}'") },
                                                    onClick = { menuExpanded = false; onToggleDeviceInFolder(folder.id, app.packageName) }
                                                )
                                            }
                                            DropdownMenuItem(text = { Text("Exportar APK a Descargas") }, onClick = { menuExpanded = false; onExportDeviceApk(app.packageName, app.label) })
                                            DropdownMenuItem(text = { Text(if (isHidden) "Mostrar en cajón" else "Ocultar del cajón") }, onClick = { menuExpanded = false; onToggleHideDeviceApp(app.packageName) })
                                            DropdownMenuItem(text = { Text("Info del sistema") }, onClick = { menuExpanded = false; onOpenDeviceAppInfo(app.packageName) })
                                            DropdownMenuItem(text = { Text("Desinstalar") }, onClick = { menuExpanded = false; onUninstallDeviceApp(app.packageName) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(m.gap)) {
                    items(filteredInternal.chunked(cols)) { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { app ->
                                SquircleAppIcon(
                                    app = app,
                                    iconSize = m.iconTarget,
                                    onClick = { onOpenApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommandPaletteOverlay(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLaunchDeviceApp: (String) -> Unit = {},
    onOpenFileInFiles: (String) -> Unit = {},
    onRunTerminalCommand: (String) -> Unit = {},
    onWebSearch: (String) -> Unit = {},
    onRunAction: (String) -> Unit,
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var fileMatches by remember { mutableStateOf<List<FsNode>>(emptyList()) }

    LaunchedEffect(q) {
        val trimmed = q.trim()
        if (trimmed.length < 2) {
            fileMatches = emptyList()
            return@LaunchedEffect
        }
        delay(180L)
        fileMatches = withContext(Dispatchers.IO) {
            AndroidSystemBridge(ctx).searchRealFiles("/storage/emulated/0", trimmed, maxResults = 14)
        }
    }

    val actions = listOf(
        "engine_chroot" to "Migrar motor a chroot",
        "engine_proot" to "Volver a proot",
        "shizuku_adb" to "Iniciar Shizuku ADB",
        "request_root" to "Solicitar root (su)",
        "run_probes" to "Ejecutar 11 sondas de diagnóstico",
        "open_compat" to "Abrir Compatibilidad Android 14/15/16",
        "open_studio" to "Abrir Estudio de pruebas",
        "lock" to "Bloquear pantalla"
    )
    val matchingApps = AppId.entries.filter { q.isBlank() || it.title.contains(q, true) || it.description.contains(q, true) }
    val matchingDeviceApps = if (q.isBlank()) emptyList() else state.installedApps.filter {
        it.label.contains(q, true) || it.packageName.contains(q, true)
    }.take(8)
    val matchingActions = actions.filter { q.isBlank() || it.second.contains(q, true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("command_palette"),
            cornerRadius = 24.dp,
            solid = true
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text("Buscar apps, archivos, comandos o web...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("command_palette_input")
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (q.isNotBlank()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRunTerminalCommand(q.trim()) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = BkCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Ejecutar en Terminal: ${q.trim()}", color = c.tx, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onWebSearch(q.trim()) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Buscar en la Web: ${q.trim()}", color = c.tx, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    items(matchingDeviceApps, key = { "dev_${it.packageName}" }) { dApp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onLaunchDeviceApp(dApp.packageName) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Android, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(dApp.label, color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Android", color = c.tx3, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    items(fileMatches, key = { "file_${it.path}" }) { f ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val targetDir = if (f.isDir) f.path else f.path.substringBeforeLast('/').ifEmpty { "/" }
                                    onOpenFileInFiles(targetDir)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (f.isDir) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                contentDescription = null,
                                tint = if (f.isDir) BkAmber else BkCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(f.name, color = c.tx, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(f.path, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    items(matchingActions) { (id, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onRunAction(id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("CMD", c.accent, compact = true)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, color = c.tx, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    items(matchingApps) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(appIconVector(app), contentDescription = null, tint = BkAndroid, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.title, color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(app.world.label, color = c.tx3, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
