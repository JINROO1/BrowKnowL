package com.browknow.launcher.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun ElevationDialogs(
    state: LauncherUiState,
    onDismissElevation: () -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onRequestRoot: () -> Unit,
    onMigrateChroot: (String) -> Unit,
    onResolveShizukuPerm: (Boolean) -> Unit,
    onResolveRoot: (Boolean) -> Unit,
    onDismissExport: () -> Unit,
    onDismissContext: () -> Unit,
    onContextOpen: (AppId) -> Unit,
    onContextSplit: (AppId) -> Unit,
    onContextPin: (AppId) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val priv = state.privilege

    // Package gating / elevation modal (§6)
    state.elevationModalPkg?.let { pkg: DebianPkg ->
        AlertDialog(
            onDismissRequest = onDismissElevation,
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Se requiere elevación · ${pkg.name}", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Este paquete tiene requisito need=${pkg.need} (${if (pkg.need == 2) "chroot + uid 0" else "chroot"}). Tras elevar y migrar se instalará automáticamente.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill("motor: ${priv.engineLabel.text}", BkDebian, compact = true)
                        StatusPill("uid: ${priv.uid}", BkShizuku, compact = true)
                    }
                    priv.blockReason?.let {
                        Text(it, color = BkAmber, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!state.caps.shizukuRunning) {
                            OutlinedButton(
                                onClick = { onShizukuStart(if (state.caps.rootPresent) ShizukuMode.ROOT else ShizukuMode.ADB) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Iniciar Shizuku") }
                        } else if (!state.caps.shizukuBound) {
                            OutlinedButton(onClick = onShizukuBind, modifier = Modifier.fillMaxWidth()) {
                                Text("Vincular permiso Shizuku")
                            }
                        }
                        OutlinedButton(onClick = onRequestRoot, modifier = Modifier.fillMaxWidth()) {
                            Text("Solicitar root (su)")
                        }
                        Button(
                            onClick = { onMigrateChroot(pkg.name) },
                            enabled = priv.canChroot && (pkg.need < 2 || priv.uid == 0),
                            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                            modifier = Modifier.fillMaxWidth().testTag("elevation_migrate_install")
                        ) {
                            Text("Migrar a chroot e instalar")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissElevation) { Text("Cerrar") }
            }
        )
    }

    // Android-style Shizuku Permission Dialog (§10)
    if (state.showShizukuPermDialog) {
        AlertDialog(
            onDismissRequest = { onResolveShizukuPerm(false) },
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("¿Permitir acceso a Shizuku?", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paquete: com.browknow.launcher", color = c.tx, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelMedium)
                    Text("Modo: ${state.caps.shizukuMode.label} · API ${state.caps.shizukuApi}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Uso previsto: control de radios y elevación de sesión Debian. Nota: el modo ADB muere al reiniciar; en sideload puede requerir 'permitir ajustes restringidos'.",
                        color = c.tx3,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onResolveShizukuPerm(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = BkShizuku),
                    modifier = Modifier.testTag("shizuku_allow_button")
                ) { Text("Permitir siempre") }
            },
            dismissButton = {
                TextButton(onClick = { onResolveShizukuPerm(false) }) { Text("Denegar") }
            }
        )
    }

    // Magisk-style Root Request Dialog (§10)
    if (state.showRootDialog) {
        AlertDialog(
            onDismissRequest = { onResolveRoot(false) },
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Solicitud de superusuario (su)", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Riesgo medio · uid 0 (SIMULADO)", BkAmber, compact = true)
                    Text("BrowKnow Launcher solicita acceso root para habilitar chroot real, bind mounts, cgroups v2, docker.io y ufw.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Text("Podrás revocarlo en cualquier momento desde Motor y privilegios o el Estudio.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onResolveRoot(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = BkAmber),
                    modifier = Modifier.testTag("root_grant_button")
                ) { Text("Conceder") }
            },
            dismissButton = {
                TextButton(onClick = { onResolveRoot(false) }) { Text("Denegar") }
            }
        )
    }

    // Compliance JSON export modal (§4.4)
    state.exportedJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExport,
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Informe de compatibilidad (JSON)", color = c.tx) },
            text = {
                Text(
                    text = json,
                    color = c.tx2,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(onClick = onDismissExport) { Text("Listo") }
            }
        )
    }

    // Long-press app context menu
    state.contextMenuApp?.let { app ->
        val pinned = app in state.dockApps
        AlertDialog(
            onDismissRequest = onDismissContext,
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text(app.title, color = c.tx, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { onContextOpen(app) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir") }
                    OutlinedButton(onClick = { onContextSplit(app) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir en pantalla dividida") }
                    OutlinedButton(onClick = { onContextPin(app) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (pinned) "Quitar del dock" else "Anclar al dock")
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismissContext) { Text("Cerrar") } }
        )
    }
}
