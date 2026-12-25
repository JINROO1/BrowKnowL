package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.InstalledAndroidApp
import com.browknow.launcher.platform.PrivilegedDeviceController
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val GrantablePermPresets = listOf(
    "android.permission.WRITE_SECURE_SETTINGS" to "WRITE_SECURE_SETTINGS",
    "android.permission.READ_LOGS" to "READ_LOGS",
    "android.permission.DUMP" to "DUMP"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivilegedAppManagerCard(
    installedApps: List<InstalledAndroidApp>,
    rootGranted: Boolean,
    onFeedback: (String, Boolean) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var onlyDisabled by remember { mutableStateOf(false) }
    var disabledPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmUninstallPkg by remember { mutableStateOf<InstalledAndroidApp?>(null) }
    var restoreInput by remember { mutableStateOf("") }
    var permTargetPkg by remember { mutableStateOf<InstalledAndroidApp?>(null) }

    fun refreshDisabled() {
        scope.launch {
            disabledPkgs = withContext(Dispatchers.IO) {
                PrivilegedDeviceController.readDisabledPackages(rootGranted)
            }
        }
    }

    LaunchedEffect(rootGranted) { refreshDisabled() }

    val filtered = remember(installedApps, query, onlyDisabled, disabledPkgs) {
        val q = query.trim().lowercase()
        installedApps
            .filter { app ->
                val matchesQ = q.isEmpty() || app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q)
                val matchesDis = !onlyDisabled || app.packageName in disabledPkgs
                matchesQ && matchesDis
            }
            .take(40)
    }

    GlassCard(modifier = Modifier.fillMaxWidth().testTag("priv_apps_card"), solid = true) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = BkCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gestor de apps privilegiado", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { refreshDisabled() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar apps congeladas", tint = BkCyan)
                }
            }
            Text("Congela/reactiva paquetes, fuerza detención, excluye de Doze o desinstala solo para usuario 0 (restaurable). Requiere Root o Shizuku.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar app o paquete...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("priv_apps_search")
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !onlyDisabled, onClick = { onlyDisabled = false }, label = { Text("Todas (${installedApps.size})") })
                FilterChip(selected = onlyDisabled, onClick = { onlyDisabled = true }, label = { Text("Congeladas (${disabledPkgs.size})") })
            }

            // Quick restore by package name
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = restoreInput,
                    onValueChange = { restoreInput = it.trim() },
                    label = { Text("Restaurar paquete (user 0)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    enabled = PrivilegedDeviceController.isValidPackageName(restoreInput),
                    onClick = {
                        scope.launch {
                            val (ok, msg) = withContext(Dispatchers.IO) {
                                PrivilegedDeviceController.restorePackageForUser0(restoreInput, rootGranted)
                            }
                            if (ok) {
                                restoreInput = ""
                                refreshDisabled()
                            }
                            onFeedback(msg, ok)
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = "Restaurar paquete")
                }
            }

            filtered.forEach { app ->
                val isDisabled = app.packageName in disabledPkgs
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.s1,
                    border = BorderStroke(1.dp, if (isDisabled) BkAmber.copy(alpha = 0.5f) else c.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (isDisabled) {
                                StatusPill("CONGELADA", BkAmber, compact = true)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) {
                                            PrivilegedDeviceController.setPackageEnabled(app.packageName, enable = isDisabled, rootGranted = rootGranted)
                                        }
                                        if (ok) refreshDisabled()
                                        onFeedback(msg, ok)
                                    }
                                }
                            ) { Text(if (isDisabled) "Reactivar" else "Congelar") }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) {
                                            PrivilegedDeviceController.forceStopPackage(app.packageName, rootGranted)
                                        }
                                        onFeedback(msg, ok)
                                    }
                                }
                            ) { Text("Detener") }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) {
                                            PrivilegedDeviceController.setDozeWhitelist(app.packageName, exempt = true, rootGranted = rootGranted)
                                        }
                                        onFeedback(msg, ok)
                                    }
                                }
                            ) { Text("+Doze") }
                            OutlinedButton(onClick = { permTargetPkg = app }) { Text("Permisos") }
                            OutlinedButton(
                                onClick = { confirmUninstallPkg = app },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BkRed)
                            ) { Text("Quitar u0") }
                        }
                    }
                }
            }
        }
    }

    confirmUninstallPkg?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmUninstallPkg = null },
            title = { Text("Desinstalar para usuario 0") },
            text = { Text("¿Quitar '${target.label}' (${target.packageName}) para el usuario actual manteniendo sus datos? Podrás restaurarla con el campo 'Restaurar paquete'.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BkRed),
                    onClick = {
                        confirmUninstallPkg = null
                        scope.launch {
                            val (ok, msg) = withContext(Dispatchers.IO) {
                                PrivilegedDeviceController.uninstallForUser0(target.packageName, rootGranted)
                            }
                            onFeedback(msg, ok)
                        }
                    }
                ) { Text("Desinstalar") }
            },
            dismissButton = { TextButton(onClick = { confirmUninstallPkg = null }) { Text("Cancelar") } }
        )
    }

    permTargetPkg?.let { target ->
        AlertDialog(
            onDismissRequest = { permTargetPkg = null },
            title = { Text("Conceder permiso especial") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.packageName, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    GrantablePermPresets.forEach { (perm, label) ->
                        Button(
                            onClick = {
                                permTargetPkg = null
                                scope.launch {
                                    val (ok, msg) = withContext(Dispatchers.IO) {
                                        PrivilegedDeviceController.grantPermission(target.packageName, perm, rootGranted)
                                    }
                                    onFeedback(msg, ok)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { permTargetPkg = null }) { Text("Cerrar") } }
        )
    }
}
