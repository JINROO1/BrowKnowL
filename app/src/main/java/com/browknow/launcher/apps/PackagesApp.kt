package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    onDeleteView: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Todas") }
    var needFilter by remember { mutableIntStateOf(-1) }
    val filters = listOf("Todas", "Instaladas", "Disponibles", "Actualizar")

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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar paquete APT...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("packages_search_input")
                )
                IconButton(
                    onClick = { onSaveView("Vista ${state.savedPkgViews.size + 1}", query, filter, needFilter) },
                    modifier = Modifier.testTag("packages_save_view")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Guardar vista", tint = c.accent)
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
                            border = BorderStroke(1.dp, c.line)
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
                        Text(pkg.name, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${pkg.ver}${pkg.newVer?.let { " → $it" } ?: ""}", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${pkg.cat} · ${pkg.sizeMb} MB · ${pkg.deps} deps", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                if (pkg.installed && pkg.newVer == null) {
                    OutlinedButton(onClick = { onRemove(pkg.name) }) { Text("Quitar") }
                } else {
                    Button(
                        onClick = { onInstall(pkg.name) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (locked) BkAmber else if (pkg.newVer != null) BkCyan else BkDebian),
                        modifier = Modifier.testTag("pkg_action_${pkg.name}")
                    ) {
                        if (locked) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Requiere elevación", modifier = Modifier.height(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(if (pkg.newVer != null) "Actualizar" else if (locked) "Elevar" else "Instalar")
                    }
                }
            }
        }
    }
}
