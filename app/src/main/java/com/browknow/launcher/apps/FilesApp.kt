package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun FilesApp(
    state: LauncherUiState,
    onNavigate: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var gridMode by remember { mutableStateOf(false) }
    var viewingFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    val currentPath = state.realFsPath.ifBlank { ctx.filesDir.absolutePath }
    val children = state.realFsNodes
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

    Column(modifier = Modifier.fillMaxSize()) {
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (currentPath.startsWith(rootPath)) BkAndroid.copy(alpha = 0.22f) else c.s2,
                        modifier = Modifier.clickable { onNavigate(rootPath) }
                    ) {
                        Text(
                            text = label,
                            color = if (currentPath.startsWith(rootPath)) BkAndroid else c.tx2,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.s1)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                breadcrumbs.forEach { (label, path) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (path == currentPath) c.accent.copy(alpha = 0.2f) else c.s2,
                        modifier = Modifier.clickable { onNavigate(path) }
                    ) {
                        Text(
                            label,
                            color = if (path == currentPath) c.accent else c.tx2,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            IconButton(onClick = { gridMode = !gridMode }, modifier = Modifier.testTag("files_toggle_grid")) {
                Icon(if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "Cambiar vista", tint = c.tx2)
            }
            IconButton(onClick = { showNewFolder = true }, modifier = Modifier.testTag("files_new_folder")) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Nueva carpeta", tint = c.accent)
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
        } else if (children.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.tx3, modifier = Modifier.size(44.dp))
                Text("Directorio vacío", color = c.tx2, style = MaterialTheme.typography.titleSmall)
            }
        } else if (gridMode) {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(children.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { node ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.s1,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.weight(1f).clickable {
                                    if (node.isDir) onNavigate(node.path)
                                    else viewingFile = node.name to AndroidSystemBridge(ctx).readRealFilePreview(node.path)
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (node.isDir) Icons.Rounded.Folder else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (node.isDir) BkCyan else BkAndroid
                                    )
                                    Text(node.name, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${node.sizeLabel} · ${node.perm}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(children, key = { it.path }) { node ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s1,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (node.isDir) onNavigate(node.path)
                            else viewingFile = node.name to AndroidSystemBridge(ctx).readRealFilePreview(node.path)
                        }
                    ) {
                        Row(modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (node.isDir) Icons.Rounded.Folder else Icons.Rounded.Description,
                                contentDescription = null,
                                tint = if (node.isDir) BkCyan else BkAndroid,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(node.name, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                Text("${node.perm} · ${node.sizeLabel}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                            if (node.perm.contains('w')) {
                                IconButton(onClick = { onDelete(node.path) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = c.tx3, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingFile?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { viewingFile = null },
            containerColor = c.s1,
            shape = RoundedCornerShape(22.dp),
            title = { Text(name, color = c.tx, fontFamily = JetBrainsMonoFontFamily) },
            text = {
                Text(
                    text = text,
                    color = c.tx2,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton(onClick = { viewingFile = null }) { Text("Cerrar") } }
        )
    }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            containerColor = c.s1,
            title = { Text("Nueva carpeta real", color = c.tx) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("nombre-carpeta") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateFolder(newFolderName)
                    newFolderName = ""
                    showNewFolder = false
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancelar") } }
        )
    }
}
