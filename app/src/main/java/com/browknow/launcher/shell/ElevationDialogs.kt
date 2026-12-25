package com.browknow.launcher.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onContextPin: (AppId) -> Unit,
    onContextHide: (AppId) -> Unit = {},
    onContextAddToFolder: (String, AppId) -> Unit = { _, _ -> },
    onContextCreateFolderWithApp: (String, AppId) -> Unit = { _, _ -> }
) {
    val c = LocalBrowKnowColors.current
    val priv = state.privilege

    // Package gating / elevation modal (§6)
    state.elevationModalPkg?.let { pkg: DebianPkg ->
        AlertDialog(
            onDismissRequest = onDismissElevation,
            modifier = Modifier.imePadding(),
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Se requiere elevación · ${pkg.name}", color = c.tx) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

    // Real Shizuku Permission Helper Dialog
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
                        "Se abrirá la solicitud nativa de Shizuku para habilitar control de radios, procesos del dispositivo y elevación.",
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
                ) { Text("Solicitar permiso") }
            },
            dismissButton = {
                TextButton(onClick = { onResolveShizukuPerm(false) }) { Text("Cancelar") }
            }
        )
    }

    // Magisk/KernelSU Root Confirmation Dialog
    if (state.showRootDialog) {
        AlertDialog(
            onDismissRequest = { onResolveRoot(false) },
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Acceso de superusuario (su)", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Privilegio real · uid 0", BkAmber, compact = true)
                    Text("BrowKnow Launcher utilizará su para chroot real, bind mounts, SystemUI, procesos y comandos privilegiados.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Text("Podrás revocarlo en cualquier momento desde Motor y privilegios o Ajustes.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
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
        val hidden = app in state.hiddenInternalApps
        var showFolderPicker by remember(app) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = onDismissContext,
            modifier = Modifier.imePadding(),
            containerColor = c.s1,
            shape = RoundedCornerShape(24.dp),
            title = { Text(app.title, color = c.tx, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(app.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { onContextOpen(app) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir") }
                    OutlinedButton(onClick = { onContextSplit(app) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir en pantalla dividida") }
                    OutlinedButton(onClick = { onContextPin(app) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (pinned) "Quitar del dock" else "Anclar al dock")
                    }
                    if (state.folders.isEmpty()) {
                        OutlinedButton(
                            onClick = { onContextCreateFolderWithApp("General", app) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Crear carpeta con esta app") }
                    } else {
                        OutlinedButton(
                            onClick = { showFolderPicker = !showFolderPicker },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Añadir / quitar de carpeta") }
                        if (showFolderPicker) {
                            state.folders.forEach { folder ->
                                val inFolder = app in folder.internalApps
                                TextButton(
                                    onClick = { onContextAddToFolder(folder.id, app) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (inFolder) "✓ Quitar de '${folder.name}'" else "+ Añadir a '${folder.name}'")
                                }
                            }
                        }
                    }
                    if (app != AppId.SETTINGS) {
                        OutlinedButton(
                            onClick = { onContextHide(app) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (hidden) "Mostrar en Inicio" else "Ocultar del Inicio")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismissContext) { Text("Cerrar") } }
        )
    }
}
