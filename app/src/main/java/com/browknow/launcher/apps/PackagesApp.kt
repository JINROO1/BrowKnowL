package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun PackagesApp(
    state: LauncherUiState,
    onInstall: (String) -> Unit,
    onRemove: (String) -> Unit,
    onUpdateAll: () -> Unit,
    onSaveView: (String, String, String, Int) -> Unit,
    onDeleteView: (String) -> Unit,
    onInstallCustom: (String) -> Unit = {},
    onRefreshApt: (Boolean) -> Unit = {},
    onOpenSession: () -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Todas") }
    var needFilter by remember { mutableIntStateOf(-1) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customPkgName by remember { mutableStateOf("") }
    var showLogConsole by remember { mutableStateOf(false) }
    val filters = listOf("Todas", "Instaladas", "Disponibles", "Actualizar")
    val rootfsReady = state.realDevice?.rootfsInstalled == true

    val filtered = remember(state.packages, query, filter, needFilter) {
        state.packages.filter { pkg ->
            val matchQ = query.isBlank() || pkg.name.contains(query, true) || pkg.desc.contains(query, true) || pkg.cat.contains(query, true)
            val matchF = when (filter) {
                "Instaladas" -> pkg.installed
                "Disponibles" -> !pkg.installed
                "Actualizar" -> pkg.installed && pkg.newVer != null
                else -> true
            }
            val matchN = needFilter == -1 || pkg.need == needFilter
            matchQ && matchF && matchN
        }.sortedByDescending { it.pop }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar paquete APT...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("packages_search_input")
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { showCustomDialog = true },
                    modifier = Modifier.testTag("packages_custom_install")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Instalar paquete APT por nombre", tint = BkAndroid)
                }
                IconButton(
                    onClick = { onRefreshApt(true) },
                    enabled = !state.aptBusy,
                    modifier = Modifier.testTag("packages_apt_update")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Ejecutar apt update", tint = BkCyan)
                }
                IconButton(
                    onClick = { showLogConsole = !showLogConsole },
                    modifier = Modifier.testTag("packages_toggle_log")
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = "Ver consola APT", tint = if (showLogConsole || state.aptBusy) c.accent else c.tx3)
                }
                IconButton(
                    onClick = { onSaveView("Vista ${state.savedPkgViews.size + 1}", query, filter, needFilter) },
                    modifier = Modifier.testTag("packages_save_view")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Guardar vista", tint = c.accent)
                }
            }

            if (!rootfsReady) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BkAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BkAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rootfs Linux no instalado", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            Text("Instala Debian/Ubuntu en Sesión para ejecutar dpkg y apt-get reales.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onOpenSession,
                            colors = ButtonDefaults.buttonColors(containerColor = BkAmber),
                            modifier = Modifier.testTag("packages_open_session")
                        ) {
                            Text("Sesión")
                        }
                    }
                }
            }

            if (state.aptBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp), color = BkCyan)
            }

            if ((showLogConsole || state.aptBusy) && state.aptLog.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.ink.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, c.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(10.dp)
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        state.aptLog.takeLast(24).forEach { line ->
                            Text(
                                text = line,
                                color = if (line.startsWith("E:") || line.contains("error", true)) BkAmber else BkAndroid,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filters.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                }
                FilterChip(selected = needFilter == 2, onClick = { needFilter = if (needFilter == 2) -1 else 2 }, label = { Text("uid 0 (need 2)") })
            }

            if (state.savedPkgViews.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.savedPkgViews.forEach { v ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.s2,
                            border = BorderStroke(1.dp, c.line),
                            onClick = {
                                query = v.query
                                filter = v.filter
                                needFilter = v.needFilter
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                                Text(v.name, color = c.tx2, style = MaterialTheme.typography.labelSmall)
                                IconButton(onClick = { onDeleteView(v.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Eliminar vista", tint = c.tx3)
                                }
                            }
                        }
                    }
                }
            }

            if (state.availableUpdatesCount > 0) {
                Button(
                    onClick = onUpdateAll,
                    enabled = !state.aptBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = BkCyan),
                    modifier = Modifier.fillMaxWidth().testTag("packages_update_all")
                ) {
                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Actualizar todo (${state.availableUpdatesCount})")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.name }) { pkg ->
                PkgRow(pkg = pkg, state = state, onInstall = onInstall, onRemove = onRemove)
            }
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = c.s1,
            title = { Text("Instalar paquete APT", color = c.tx) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Introduce el nombre exacto del paquete Debian/Ubuntu (ej. htop, python3, neofetch, tmux).", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = customPkgName,
                        onValueChange = { customPkgName = it },
                        placeholder = { Text("Nombre del paquete...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("packages_custom_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pkg = customPkgName.trim()
                        showCustomDialog = false
                        customPkgName = ""
                        if (pkg.isNotEmpty()) {
                            showLogConsole = true
                            onInstallCustom(pkg)
                        }
                    },
                    enabled = customPkgName.isNotBlank() && !state.aptBusy
                ) {
                    Text("Instalar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PkgRow(
    pkg: DebianPkg,
    state: LauncherUiState,
    onInstall: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val priv = state.privilege
    val locked = (pkg.need == 1 && state.engine != Engine.CHROOT) || (pkg.need == 2 && !(state.engine == Engine.CHROOT && priv.uid == 0))

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = c.s1,
        border = BorderStroke(1.dp, if (locked) BkAmber.copy(alpha = 0.35f) else c.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(pkg.name, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Text("${pkg.ver}${pkg.newVer?.let { " → $it" } ?: ""}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(pkg.desc, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                }
                if (pkg.need > 0) {
                    StatusPill("need ${pkg.need}", BkAmber, compact = true)
                }
            }
            pkg.progress?.let { p ->
                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${pkg.cat} · ${pkg.sizeMb} MB · ${pkg.deps} deps", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (pkg.installed && pkg.newVer == null) {
                    OutlinedButton(onClick = { onRemove(pkg.name) }, enabled = !state.aptBusy) { Text("Quitar", maxLines = 1, softWrap = false) }
                } else {
                    Button(
                        onClick = { onInstall(pkg.name) },
                        enabled = !state.aptBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = if (locked) BkAmber else if (pkg.newVer != null) BkCyan else BkDebian),
                        modifier = Modifier.testTag("pkg_action_${pkg.name}")
                    ) {
                        if (locked) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Requiere elevación", modifier = Modifier.height(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(if (pkg.newVer != null) "Actualizar" else if (locked) "Elevar" else "Instalar", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
