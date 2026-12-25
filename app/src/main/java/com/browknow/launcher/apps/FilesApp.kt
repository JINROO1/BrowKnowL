package com.browknow.launcher.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.platform.BrowKnowQuickWidgetProvider
import com.browknow.launcher.platform.LocalHttpFileServer
import com.browknow.launcher.platform.PublicMediaStore
import com.browknow.launcher.platform.QrCodeView
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun iconForNode(node: FsNode): Pair<ImageVector, Color> {
    if (node.isDir) return Icons.Rounded.Folder to BkCyan
    return when (node.name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp" -> Icons.Rounded.Image to BkAndroid
        "mp4", "mkv", "mov", "webm", "avi" -> Icons.Rounded.VideoFile to BkAmber
        "mp3", "wav", "ogg", "m4a", "flac" -> Icons.Rounded.AudioFile to BkShizuku
        "zip", "tar", "xz", "gz", "7z", "apk" -> Icons.Rounded.Archive to BkAmber
        else -> Icons.Rounded.Description to Color(0xFFD5E6E3)
    }
}

private fun isTextEditable(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ext in setOf("txt", "md", "sh", "conf", "prop", "json", "xml", "log", "kt", "kts", "java", "c", "h", "rs", "py", "js", "ts", "yml", "yaml", "ini", "cfg", "csv", "toml", "")
}

private fun isImageFile(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
}

private fun decodeSampledImage(path: String, maxDim: Int = 1280): android.graphics.Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(path, opts)
}.getOrNull()

@Composable
fun FilesApp(
    state: LauncherUiState,
    onNavigate: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String, String) -> Unit,
    onSaveTextFile: (String, String) -> Unit,
    onRename: (String, String) -> Unit,
    onCopy: (String) -> Unit,
    onCut: (String) -> Unit,
    onPaste: () -> Unit,
    onClearClipboard: () -> Unit,
    onToggleHidden: () -> Unit,
    onChmod: (String, String) -> Unit,
    onZip: (String) -> Unit,
    onUnzip: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenInTerminal: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val useRoot = state.caps.rootGranted && state.caps.rootPresent
    var gridMode by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingNode by remember { mutableStateOf<Pair<FsNode, String>?>(null) }
    var showNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showNewFile by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<FsNode?>(null) }
    var renameText by remember { mutableStateOf("") }
    var chmodTarget by remember { mutableStateOf<FsNode?>(null) }
    var chmodText by remember { mutableStateOf("0755") }
    var infoTarget by remember { mutableStateOf<FsNode?>(null) }
    var confirmDelete by remember { mutableStateOf<FsNode?>(null) }
    var imagePreviewNode by remember { mutableStateOf<FsNode?>(null) }
    var showWifiQrDialog by remember { mutableStateOf(false) }
    val httpScope = rememberCoroutineScope()
    val httpRunning by LocalHttpFileServer.running.collectAsStateWithLifecycle()
    val httpUrl by LocalHttpFileServer.activeUrl.collectAsStateWithLifecycle()
    var httpError by remember { mutableStateOf<String?>(null) }

    val currentPath = state.realFsPath.ifBlank { PublicMediaStore.preferredTerminalHome(ctx) }
    val allFilesOk = PublicMediaStore.hasAllFilesAccess()

    val searchResults = remember(searchQuery, currentPath, searchOpen) {
        if (searchOpen && searchQuery.trim().length >= 2) {
            AndroidSystemBridge(ctx).searchRealFiles(currentPath, searchQuery)
        } else null
    }
    val displayedNodes = searchResults ?: state.realFsNodes

    val breadcrumbs = remember(currentPath) {
        val segs = currentPath.trim('/').split('/').filter { it.isNotEmpty() }
        buildList {
            add("/" to "/")
            var acc = ""
            segs.forEach {
                acc += "/$it"
                add(it to acc)
            }
        }
    }

    fun openNode(node: FsNode) {
        if (node.isDir) {
            searchOpen = false
            searchQuery = ""
            onNavigate(node.path)
        } else if (isImageFile(node.name)) {
            imagePreviewNode = node
        } else if (isTextEditable(node.name)) {
            val content = AndroidSystemBridge(ctx).readRealFilePreview(node.path, useRoot = useRoot)
            editingNode = node to content
        } else {
            val opened = PublicMediaStore.openFileWithSystem(ctx, File(node.path))
            if (!opened) {
                val content = AndroidSystemBridge(ctx).readRealFilePreview(node.path, useRoot = useRoot)
                editingNode = node to content
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Banner if MANAGE_EXTERNAL_STORAGE is missing
        if (!allFilesOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Surface(
                color = BkAmber.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = BkAmber, modifier = Modifier.size(18.dp))
                    Text("Falta permiso de todos los archivos", color = BkAmber, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        runCatching {
                            val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(i)
                        }
                    }) { Text("Activar") }
                }
            }
        }

        // Real root shortcuts
        if (state.realFsRoots.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.s1)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.realFsRoots.forEach { (label, rootPath) ->
                    val active = currentPath == rootPath || (rootPath != "/" && currentPath.startsWith("$rootPath/"))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) BkAndroid.copy(alpha = 0.22f) else c.s2,
                        modifier = Modifier.clickable { onNavigate(rootPath) }
                    ) {
                        Text(
                            text = label,
                            color = if (active) BkAndroid else c.tx2,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Toolbar: Row 1 = Back, Breadcrumbs, Search; Row 2 = Actions
        Column(modifier = Modifier.fillMaxWidth().background(c.s1)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val parent = File(currentPath).parent ?: "/"
                        if (parent != currentPath) onNavigate(parent)
                    },
                    modifier = Modifier.testTag("files_up")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Subir carpeta", tint = c.tx2)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    breadcrumbs.forEach { (label, path) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (path == currentPath) c.accent.copy(alpha = 0.2f) else c.s2,
                            modifier = Modifier.clickable { onNavigate(path) }
                        ) {
                            Text(
                                label,
                                color = if (path == currentPath) c.accent else c.tx2,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) searchQuery = "" }) {
                    Icon(if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Buscar", tint = c.tx2)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleHidden) {
                    Icon(if (state.fsShowHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Archivos ocultos", tint = if (state.fsShowHidden) BkCyan else c.tx3)
                }
                IconButton(onClick = { onOpenInTerminal(currentPath) }) {
                    Icon(Icons.Rounded.Terminal, contentDescription = "Abrir en terminal", tint = BkAndroid)
                }
                IconButton(
                    onClick = {
                        val dir = File(currentPath)
                        if (!httpRunning) {
                            LocalHttpFileServer.start(httpScope, dir, 8888)
                                .onSuccess {
                                    httpError = null
                                    BrowKnowQuickWidgetProvider.refreshAll(ctx)
                                }
                                .onFailure { err -> httpError = err.message }
                        }
                        showWifiQrDialog = true
                    },
                    modifier = Modifier.testTag("files_share_wifi_qr")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Compartir carpeta por Wi-Fi QR", tint = if (httpRunning) BkAndroid else BkCyan)
                }
                IconButton(onClick = { gridMode = !gridMode }, modifier = Modifier.testTag("files_toggle_grid")) {
                    Icon(if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "Cambiar vista", tint = c.tx2)
                }
                IconButton(onClick = { showNewFile = true }, modifier = Modifier.testTag("files_new_file")) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = "Nuevo archivo", tint = BkCyan)
                }
                IconButton(onClick = { showNewFolder = true }, modifier = Modifier.testTag("files_new_folder")) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Nueva carpeta", tint = c.accent)
                }
            }
        }

        // Inline search input
        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar en esta carpeta...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Active clipboard bar (Copy / Cut -> Paste here)
        state.fsClipboard?.let { (clipPath, isCut) ->
            Surface(
                color = BkCyan.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(if (isCut) Icons.Rounded.ContentCut else Icons.Rounded.ContentCopy, contentDescription = null, tint = BkCyan, modifier = Modifier.size(16.dp))
                    Text(
                        "${if (isCut) "Cortar" else "Copiar"}: ${clipPath.substringAfterLast('/')}",
                        color = c.tx,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onPaste,
                        colors = ButtonDefaults.buttonColors(containerColor = BkCyan, contentColor = BkInk),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pegar aquí", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onClearClipboard) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancelar portapapeles", tint = c.tx2, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (!state.realFsReadable) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = BkAmber, modifier = Modifier.size(44.dp))
                Text("Sin permiso de lectura en este directorio", color = BkAmber, style = MaterialTheme.typography.titleSmall)
                Text(currentPath, color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
            }
        } else if (displayedNodes.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.tx3, modifier = Modifier.size(44.dp))
                Text(if (searchOpen) "Sin coincidencias" else "Directorio vacío", color = c.tx2, style = MaterialTheme.typography.titleSmall)
            }
        } else if (gridMode) {
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedNodes.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { node ->
                            val (icon, tint) = iconForNode(node)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.s1,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.weight(1f).clickable { openNode(node) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.weight(1f))
                                        NodeOverflowMenu(
                                            node = node,
                                            onOpen = { openNode(node) },
                                            onOpenExternal = { PublicMediaStore.openFileWithSystem(ctx, File(node.path)) },
                                            onShare = { PublicMediaStore.shareFile(ctx, File(node.path)) },
                                            onCopy = { onCopy(node.path) },
                                            onCut = { onCut(node.path) },
                                            onRename = { renameTarget = node; renameText = node.name },
                                            onChmod = { chmodTarget = node },
                                            onZip = { onZip(node.path) },
                                            onUnzip = { onUnzip(node.path) },
                                            onInfo = { infoTarget = node },
                                            onDelete = { confirmDelete = node },
                                            onOpenInTerminal = { onOpenInTerminal(if (node.isDir) node.path else (File(node.path).parent ?: currentPath)) }
                                        )
                                    }
                                    Text(node.name, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${node.sizeLabel} · ${node.perm.take(4)}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(displayedNodes, key = { it.path }) { node ->
                    val (icon, tint) = iconForNode(node)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s1,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth().clickable { openNode(node) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(node.name, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${node.perm} · ${node.sizeLabel}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                            NodeOverflowMenu(
                                node = node,
                                onOpen = { openNode(node) },
                                onOpenExternal = { PublicMediaStore.openFileWithSystem(ctx, File(node.path)) },
                                onShare = { PublicMediaStore.shareFile(ctx, File(node.path)) },
                                onCopy = { onCopy(node.path) },
                                onCut = { onCut(node.path) },
                                onRename = { renameTarget = node; renameText = node.name },
                                onChmod = { chmodTarget = node },
                                onZip = { onZip(node.path) },
                                onUnzip = { onUnzip(node.path) },
                                onInfo = { infoTarget = node },
                                onDelete = { confirmDelete = node },
                                onOpenInTerminal = { onOpenInTerminal(if (node.isDir) node.path else (File(node.path).parent ?: currentPath)) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Built-in editable text/code viewer
    editingNode?.let { (node, initialText) ->
        var text by remember(node.path) { mutableStateOf(initialText) }
        AlertDialog(
            onDismissRequest = { editingNode = null },
            containerColor = c.s1,
            shape = RoundedCornerShape(20.dp),
            title = { Text(node.name, color = c.tx, fontFamily = JetBrainsMonoFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = c.tx),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 320.dp).imePadding()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveTextFile(node.path, text)
                    editingNode = null
                }) { Text("Guardar", maxLines = 1, softWrap = false) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { PublicMediaStore.openFileWithSystem(ctx, File(node.path)) }) { Text("App externa", maxLines = 1, softWrap = false) }
                    TextButton(onClick = { editingNode = null }) { Text("Cerrar", maxLines = 1, softWrap = false) }
                }
            }
        )
    }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            containerColor = c.s1,
            title = { Text("Nueva carpeta", color = c.tx) },
            text = {
                OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, placeholder = { Text("nombre-carpeta") }, singleLine = true, modifier = Modifier.fillMaxWidth().imePadding())
            },
            confirmButton = {
                Button(onClick = { onCreateFolder(newFolderName); newFolderName = ""; showNewFolder = false }) { Text("Crear", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    if (showNewFile) {
        AlertDialog(
            onDismissRequest = { showNewFile = false },
            containerColor = c.s1,
            title = { Text("Nuevo archivo", color = c.tx) },
            text = {
                OutlinedTextField(value = newFileName, onValueChange = { newFileName = it }, placeholder = { Text("script.sh / notas.txt") }, singleLine = true, modifier = Modifier.fillMaxWidth().imePadding())
            },
            confirmButton = {
                Button(onClick = { onCreateFile(newFileName, ""); newFileName = ""; showNewFile = false }) { Text("Crear", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { showNewFile = false }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = c.s1,
            title = { Text("Renombrar", color = c.tx) },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true, modifier = Modifier.fillMaxWidth().imePadding()) },
            confirmButton = {
                Button(onClick = { onRename(target.path, renameText); renameTarget = null }) { Text("Aplicar", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    chmodTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { chmodTarget = null },
            containerColor = c.s1,
            title = { Text("Permisos chmod", color = c.tx) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.name, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    OutlinedTextField(value = chmodText, onValueChange = { chmodText = it }, placeholder = { Text("0755 / 0644") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("0644", "0755", "0777").forEach { preset ->
                            OutlinedButton(onClick = { chmodText = preset }) { Text(preset, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onChmod(target.path, chmodText); chmodTarget = null }) { Text("Aplicar", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { chmodTarget = null }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    infoTarget?.let { target ->
        val file = File(target.path)
        val modDate = runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(file.lastModified())) }.getOrDefault("-")
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = c.s1,
            title = { Text("Propiedades", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Nombre: ${target.name}", color = c.tx, style = MaterialTheme.typography.bodySmall)
                    Text("Ruta: ${target.path}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Text("Tamaño: ${target.sizeLabel}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Text("Permisos: ${target.perm}", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Text("Modificado: $modDate", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { infoTarget = null }) { Text("Cerrar") } }
        )
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = c.s1,
            title = { Text("Eliminar", color = BkRed) },
            text = { Text("¿Eliminar '${target.name}' de forma permanente?", color = c.tx2) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BkRed),
                    onClick = { onDelete(target.path); confirmDelete = null }
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancelar") } }
        )
    }

    imagePreviewNode?.let { imgNode ->
        val bmp = remember(imgNode.path) { decodeSampledImage(imgNode.path) }
        AlertDialog(
            onDismissRequest = { imagePreviewNode = null },
            containerColor = c.s1,
            title = { Text(imgNode.name, color = c.tx, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = imgNode.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                    )
                } else {
                    Text("No se pudo decodificar la imagen.", color = BkAmber)
                }
            },
            confirmButton = {
                Button(onClick = { PublicMediaStore.openFileWithSystem(ctx, File(imgNode.path)) }) {
                    Text("Abrir externa")
                }
            },
            dismissButton = {
                TextButton(onClick = { imagePreviewNode = null }) { Text("Cerrar") }
            }
        )
    }

    if (showWifiQrDialog) {
        AlertDialog(
            onDismissRequest = { showWifiQrDialog = false },
            containerColor = c.s1,
            title = { Text("Compartir carpeta por Wi-Fi", color = c.tx) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val active = httpUrl
                    if (active != null) {
                        QrCodeView(content = active, size = 180.dp, modifier = Modifier.testTag("files_wifi_qr_view"))
                        Text(active, color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text("Carpeta: $currentPath", color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    } else {
                        Text(httpError ?: "Iniciando servidor HTTP local...", color = if (httpError != null) BkRed else c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                if (httpUrl != null) {
                    Button(onClick = {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("wifi_share_url", httpUrl))
                    }) { Text("Copiar URL") }
                }
            },
            dismissButton = {
                Row {
                    if (httpRunning) {
                        TextButton(onClick = {
                            LocalHttpFileServer.stop()
                            BrowKnowQuickWidgetProvider.refreshAll(ctx)
                            showWifiQrDialog = false
                        }) { Text("Detener", color = BkRed) }
                    }
                    TextButton(onClick = { showWifiQrDialog = false }) { Text("Cerrar") }
                }
            }
        )
    }
}

@Composable
private fun NodeOverflowMenu(
    node: FsNode,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onChmod: () -> Unit,
    onZip: () -> Unit,
    onUnzip: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    onOpenInTerminal: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Rounded.MoreVert, contentDescription = "Más acciones", modifier = Modifier.size(18.dp))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(text = { Text(if (node.isDir) "Abrir carpeta" else "Abrir / Editar") }, onClick = { expanded = false; onOpen() })
        if (!node.isDir) {
            DropdownMenuItem(
                text = { Text("Abrir con otra app") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                onClick = { expanded = false; onOpenExternal() }
            )
            DropdownMenuItem(
                text = { Text("Compartir") },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = { expanded = false; onShare() }
            )
        }
        DropdownMenuItem(
            text = { Text("Copiar") },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
            onClick = { expanded = false; onCopy() }
        )
        DropdownMenuItem(
            text = { Text("Cortar / Mover") },
            leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null) },
            onClick = { expanded = false; onCut() }
        )
        DropdownMenuItem(
            text = { Text("Renombrar") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
            onClick = { expanded = false; onRename() }
        )
        if (!node.isDir && node.name.lowercase(Locale.ROOT).endsWith(".zip")) {
            DropdownMenuItem(
                text = { Text("Extraer ZIP aquí") },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = { expanded = false; onUnzip() }
            )
        } else {
            DropdownMenuItem(
                text = { Text("Comprimir a ZIP") },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = { expanded = false; onZip() }
            )
        }
        DropdownMenuItem(text = { Text("Permisos (chmod)") }, onClick = { expanded = false; onChmod() })
        DropdownMenuItem(
            text = { Text("Abrir aquí en Terminal") },
            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
            onClick = { expanded = false; onOpenInTerminal() }
        )
        DropdownMenuItem(
            text = { Text("Propiedades") },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            onClick = { expanded = false; onInfo() }
        )
        DropdownMenuItem(
            text = { Text("Eliminar", color = BkRed) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = BkRed) },
            onClick = { expanded = false; onDelete() }
        )
    }
}
