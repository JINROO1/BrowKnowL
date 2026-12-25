package com.browknow.launcher.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Workspaces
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.BiometricHelper
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.BrowKnowQuickWidgetProvider
import com.browknow.launcher.platform.IconShapeStyle
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LauncherProStore
import com.browknow.launcher.platform.ListeningPortInfo
import com.browknow.launcher.platform.LocalHttpFileServer
import com.browknow.launcher.platform.LocalNetworkTools
import com.browknow.launcher.platform.QrCodeView
import com.browknow.launcher.platform.SshKeyManager
import com.browknow.launcher.platform.SshTunnelProfile
import com.browknow.launcher.platform.StartupScript
import com.browknow.launcher.platform.StartupScriptTrigger
import com.browknow.launcher.platform.TerminalColorTheme
import com.browknow.launcher.platform.VncMacro
import com.browknow.launcher.platform.WorkspaceManager
import com.browknow.launcher.platform.WorkspaceProfile
import com.browknow.launcher.platform.defaultVncMacros
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun LauncherProPanel(
    onRunInTerminal: (String) -> Unit = {},
    onToast: (String, String) -> Unit = { _, _ -> }
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var iconShape by remember { mutableStateOf(LauncherProStore.loadIconShape(ctx)) }
    var dockMax by remember { mutableIntStateOf(LauncherProStore.loadDockMaxIcons(ctx)) }
    var termTheme by remember { mutableStateOf(LauncherProStore.loadTerminalTheme(ctx)) }
    var vncSens by remember { mutableFloatStateOf(LauncherProStore.loadVncSensitivity(ctx)) }
    var macros by remember { mutableStateOf(LauncherProStore.loadVncMacros(ctx)) }
    var scripts by remember { mutableStateOf(LauncherProStore.loadStartupScripts(ctx)) }
    var tunnels by remember { mutableStateOf(LauncherProStore.loadSshTunnels(ctx)) }
    var workspaces by remember { mutableStateOf(WorkspaceManager.loadAll(ctx)) }
    var activeWorkspaceId by remember { mutableStateOf(WorkspaceManager.loadActiveId(ctx)) }
    var sshKeyInfo by remember { mutableStateOf(SshKeyManager.loadPublicKeyInfo(ctx)) }
    var showAddWorkspace by remember { mutableStateOf(false) }

    var showAddScript by remember { mutableStateOf(false) }
    var showAddTunnel by remember { mutableStateOf(false) }
    var showAddMacro by remember { mutableStateOf(false) }

    val activity = ctx as? FragmentActivity
    fun runWithOptionalBiometric(title: String, subtitle: String, action: () -> Unit) {
        if (BiometricHelper.isAvailable(ctx) && activity != null) {
            BiometricHelper.authenticate(
                activity = activity,
                title = title,
                subtitle = subtitle,
                onSuccess = action,
                onError = { msg -> onToast(msg, "warn") }
            )
        } else {
            action()
        }
    }

    var localIps by remember { mutableStateOf<List<String>>(emptyList()) }
    var openPorts by remember { mutableStateOf<List<ListeningPortInfo>>(emptyList()) }
    var scanningPorts by remember { mutableStateOf(false) }

    val httpRunning by LocalHttpFileServer.running.collectAsStateWithLifecycle()
    val httpStatus by LocalHttpFileServer.status.collectAsStateWithLifecycle()
    val httpUrl by LocalHttpFileServer.activeUrl.collectAsStateWithLifecycle()
    var shareChoice by remember { mutableStateOf("downloads") }
    var httpPortText by remember { mutableStateOf("8888") }

    fun refreshNetwork() {
        if (scanningPorts) return
        scanningPorts = true
        scope.launch {
            val ips = withContext(Dispatchers.IO) { LocalNetworkTools.getLocalIpAddresses() }
            val ports = LocalNetworkTools.scanListeningPorts()
            localIps = ips
            openPorts = ports
            scanningPorts = false
        }
    }

    LaunchedEffect(Unit) { refreshNetwork() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_pro_panel"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Workspaces (complete launcher & Linux mode presets)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Workspaces, contentDescription = null, tint = BkAndroid)
                        Text("Modos de trabajo (Workspaces)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showAddWorkspace = true }, modifier = Modifier.testTag("add_workspace_btn")) {
                            Icon(Icons.Rounded.Add, contentDescription = "Guardar modo actual", tint = BkAndroid)
                        }
                    }
                    Text("Cambia forma de iconos, dock, columnas, tema de terminal, rendimiento y audio de un toque.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val defaultIds = remember { WorkspaceManager.defaultPresets().map { it.id }.toSet() }
                        workspaces.forEach { ws ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = activeWorkspaceId == ws.id,
                                    onClick = {
                                        WorkspaceManager.applyWorkspace(ctx, ws)
                                        activeWorkspaceId = ws.id
                                        iconShape = ws.iconShape
                                        dockMax = ws.dockMaxIcons
                                        termTheme = ws.terminalTheme
                                        onToast("Modo '${ws.name}' aplicado.", "ok")
                                    },
                                    label = { Text(ws.name, maxLines = 1) },
                                    modifier = Modifier.testTag("workspace_chip_${ws.id}")
                                )
                                if (ws.id !in defaultIds) {
                                    IconButton(onClick = {
                                        val remaining = workspaces.filterNot { it.id == ws.id }
                                        workspaces = remaining
                                        WorkspaceManager.saveCustom(ctx, remaining.filterNot { it.id in defaultIds })
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar modo ${ws.name}", tint = c.tx3, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Visual customization (Icon shape + dock size + terminal theme)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = BkCyan)
                        Text("Apariencia del inicio y dock", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Forma de iconos", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconShapeStyle.entries.forEach { st ->
                            FilterChip(
                                selected = iconShape == st,
                                onClick = {
                                    iconShape = st
                                    LauncherProStore.saveIconShape(ctx, st)
                                },
                                label = { Text(st.label, maxLines = 1) },
                                modifier = Modifier.testTag("icon_shape_${st.name.lowercase()}")
                            )
                        }
                    }
                    Text("Iconos visibles en el dock: $dockMax", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (3..6).forEach { n ->
                            FilterChip(
                                selected = dockMax == n,
                                onClick = {
                                    dockMax = n
                                    LauncherProStore.saveDockMaxIcons(ctx, n)
                                },
                                label = { Text("$n") }
                            )
                        }
                    }
                    Text("Tema de color de la terminal", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalColorTheme.entries.forEach { th ->
                            FilterChip(
                                selected = termTheme == th,
                                onClick = {
                                    termTheme = th
                                    LauncherProStore.saveTerminalTheme(ctx, th)
                                },
                                label = { Text(th.label, maxLines = 1) },
                                modifier = Modifier.testTag("term_theme_${th.name.lowercase()}")
                            )
                        }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                LauncherProStore.saveHomeAppOrder(ctx, emptyList())
                                LauncherProStore.saveDockAppOrder(ctx, emptyList())
                                onToast("Orden de iconos restablecido.", "ok")
                            }
                        ) { Text("Reset orden", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = {
                                LauncherProStore.clearTerminalHistory(ctx)
                                onToast("Historial de terminal borrado.", "ok")
                            }
                        ) { Text("Limpiar hist.", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        // 2. Trackpad sensitivity & VNC Macros
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = BkAmber)
                        Text("Macros y trackpad VNC", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showAddMacro = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Añadir macro VNC", tint = BkAndroid)
                        }
                    }
                    Text("Sensibilidad del puntero: ${"%.1f".format(vncSens)}x", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = vncSens,
                        onValueChange = {
                            vncSens = it
                            LauncherProStore.saveVncSensitivity(ctx, it)
                        },
                        valueRange = 0.5f..2.5f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        macros.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.s2,
                                border = BorderStroke(1.dp, c.line)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Text(m.label, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                    IconButton(onClick = {
                                        val updated = macros.filterNot { it.id == m.id }.ifEmpty { defaultVncMacros() }
                                        macros = updated
                                        LauncherProStore.saveVncMacros(ctx, updated)
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar macro ${m.label}", tint = c.tx3, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Startup scripts & automation
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = BkAndroid)
                        Text("Scripts de arranque y automatización", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showAddScript = true }, modifier = Modifier.testTag("add_startup_script_btn")) {
                            Icon(Icons.Rounded.Add, contentDescription = "Añadir script", tint = BkAndroid)
                        }
                    }
                    if (scripts.isEmpty()) {
                        Text("Añade comandos Linux para ejecutarlos automáticamente al iniciar el escritorio o con un toque.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    } else {
                        scripts.forEach { sc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.s2,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sc.name, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                        Text(sc.command, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        Text(sc.trigger.label, color = c.tx3, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Switch(
                                        checked = sc.enabled,
                                        onCheckedChange = { en ->
                                            val updated = scripts.map { if (it.id == sc.id) it.copy(enabled = en) else it }
                                            scripts = updated
                                            LauncherProStore.saveStartupScripts(ctx, updated)
                                        }
                                    )
                                    IconButton(onClick = {
                                        LauncherExpansionStore.requestRunTerminalCmd(sc.command)
                                        onRunInTerminal(sc.command)
                                    }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Ejecutar ${sc.name}", tint = BkAndroid)
                                    }
                                    IconButton(onClick = {
                                        val updated = scripts.filterNot { it.id == sc.id }
                                        scripts = updated
                                        LauncherProStore.saveStartupScripts(ctx, updated)
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar ${sc.name}", tint = BkRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Local Wi-Fi HTTP File Share Server
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = BkCyan)
                        Text("Compartir carpeta por Wi-Fi (HTTP)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(if (httpRunning) "ON" else "OFF", if (httpRunning) BkAndroid else BkAmber, compact = true)
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("downloads" to "Descargas", "docs" to "Documentos", "linux" to "Linux /root").forEach { (id, lbl) ->
                            FilterChip(selected = shareChoice == id, onClick = { shareChoice = id }, label = { Text(lbl, maxLines = 1, softWrap = false) })
                        }
                    }
                    OutlinedTextField(
                        value = httpPortText,
                        onValueChange = { httpPortText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Puerto HTTP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(httpStatus, color = if (httpRunning) BkAndroid else c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                if (httpRunning) {
                                    LocalHttpFileServer.stop()
                                    BrowKnowQuickWidgetProvider.refreshAll(ctx)
                                    onToast("Servidor HTTP detenido.", "ok")
                                } else {
                                    val dir = when (shareChoice) {
                                        "docs" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                                        "linux" -> File(BrowKnowNative.rootfsDir(ctx), "root")
                                        else -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                    }.apply { mkdirs() }
                                    val port = httpPortText.toIntOrNull() ?: 8888
                                    LocalHttpFileServer.start(scope, dir, port)
                                        .onSuccess { url ->
                                            BrowKnowQuickWidgetProvider.refreshAll(ctx)
                                            onToast("Compartiendo en $url", "ok")
                                        }
                                        .onFailure { err -> onToast("Error: ${err.message}", "err") }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (httpRunning) BkRed else BkAndroid),
                            modifier = Modifier.testTag("http_share_toggle")
                        ) {
                            Icon(if (httpRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (httpRunning) "Detener" else "Iniciar", maxLines = 1, softWrap = false)
                        }
                        if (httpUrl != null) {
                            OutlinedButton(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("http_share_url", httpUrl))
                                    onToast("URL copiada: $httpUrl", "ok")
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copiar URL", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    httpUrl?.let { activeUrl ->
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            QrCodeView(
                                content = activeUrl,
                                size = 160.dp,
                                modifier = Modifier.testTag("http_share_qr")
                            )
                            Text("Escanea desde otro dispositivo en la misma red Wi-Fi", color = c.tx3, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 5. Network & listening ports monitor
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lan, contentDescription = null, tint = BkCyan)
                        Text("Red y puertos activos", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { refreshNetwork() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar puertos", tint = BkCyan)
                        }
                    }
                    Text(
                        "IP local: ${localIps.joinToString().ifBlank { "solo 127.0.0.1" }}",
                        color = BkAndroid,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (openPorts.isEmpty()) {
                        Text(if (scanningPorts) "Escaneando puertos locales..." else "Sin puertos TCP locales detectados ahora.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    } else {
                        openPorts.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.protocol} ${p.address}:${p.port}", color = c.tx, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                StatusPill(p.label, BkCyan, compact = true)
                            }
                        }
                    }
                }
            }
        }

        // 6. SSH Tunnel Profiles
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = BkAmber)
                        Text("Túneles SSH (sin contraseñas)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showAddTunnel = true }, modifier = Modifier.testTag("add_ssh_tunnel_btn")) {
                            Icon(Icons.Rounded.Add, contentDescription = "Añadir túnel SSH", tint = BkAndroid)
                        }
                    }
                    if (tunnels.isEmpty()) {
                        Text("Crea perfiles para reenviar puertos remotos por SSH directamente en la Terminal.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    } else {
                        tunnels.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.s2,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.label, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                        Text(t.buildSshCommand(), color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                    }
                                    IconButton(onClick = {
                                        val cmd = t.buildSshCommand()
                                        LauncherExpansionStore.requestRunTerminalCmd(cmd)
                                        onRunInTerminal(cmd)
                                    }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Abrir túnel ${t.label}", tint = BkAndroid)
                                    }
                                    IconButton(onClick = {
                                        val updated = tunnels.filterNot { it.id == t.id }
                                        tunnels = updated
                                        LauncherProStore.saveSshTunnels(ctx, updated)
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar túnel ${t.label}", tint = BkRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // 7. SSH Key Manager (private key never exposed, gated by biometrics)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = BkCyan)
                        Text("Claves SSH (Ed25519 / RSA)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (sshKeyInfo != null) {
                            StatusPill(sshKeyInfo!!.algorithm, BkAndroid, compact = true)
                        }
                    }
                    val info = sshKeyInfo
                    if (info == null) {
                        Text("Genera un par de claves SSH en almacenamiento privado de la app. La clave privada nunca se muestra ni se exporta.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                runWithOptionalBiometric("Generar clave SSH", "Confirma tu identidad para crear el par de claves") {
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) { SshKeyManager.generateKeyPair(ctx) }
                                        res.onSuccess { generated ->
                                            sshKeyInfo = generated
                                            onToast("Clave ${generated.algorithm} creada.", "ok")
                                        }.onFailure { err ->
                                            onToast("Error SSH: ${err.message}", "err")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ssh_key_generate_btn")
                        ) {
                            Text("Generar clave SSH")
                        }
                    } else {
                        Text("Huella: ${info.fingerprintSha256}", color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text(info.publicKeyLine, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("ssh_public_key", info.publicKeyLine))
                                    onToast("Clave pública copiada.", "ok")
                                },
                                modifier = Modifier.testTag("ssh_key_copy_pub_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copiar pública", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    runWithOptionalBiometric("Eliminar clave SSH", "Confirma para borrar la clave privada local") {
                                        SshKeyManager.deleteKeyPair(ctx)
                                        sshKeyInfo = null
                                        onToast("Par de claves SSH eliminado.", "ok")
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BkRed),
                                modifier = Modifier.testTag("ssh_key_delete_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Eliminar", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddWorkspace) {
        var wsName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWorkspace = false },
            title = { Text("Guardar modo de trabajo actual") },
            text = {
                OutlinedTextField(
                    value = wsName,
                    onValueChange = { wsName = it },
                    label = { Text("Nombre (ej: Estudio, Viaje)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().imePadding()
                )
            },
            confirmButton = {
                Button(
                    enabled = wsName.isNotBlank(),
                    onClick = {
                        val grid = LauncherExpansionStore.loadGrid(ctx)
                        val perf = LauncherExpansionStore.loadPerformanceProfile(ctx)
                        val audio = LauncherExpansionStore.loadLinuxAudioEnabled(ctx)
                        val created = WorkspaceProfile(
                            id = "ws_${System.currentTimeMillis()}",
                            name = wsName.trim(),
                            iconShape = iconShape,
                            dockMaxIcons = dockMax,
                            gridColumns = grid.columns,
                            terminalTheme = termTheme,
                            performanceProfile = perf,
                            linuxAudioEnabled = audio
                        )
                        val defaultIds = WorkspaceManager.defaultPresets().map { it.id }.toSet()
                        val updated = workspaces + created
                        workspaces = updated
                        WorkspaceManager.saveCustom(ctx, updated.filterNot { it.id in defaultIds })
                        WorkspaceManager.applyWorkspace(ctx, created)
                        activeWorkspaceId = created.id
                        showAddWorkspace = false
                        onToast("Modo '${created.name}' guardado.", "ok")
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddWorkspace = false }) { Text("Cancelar") } }
        )
    }

    if (showAddScript) {
        var name by remember { mutableStateOf("") }
        var cmd by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf(StartupScriptTrigger.ON_DESKTOP_START) }
        AlertDialog(
            onDismissRequest = { showAddScript = false },
            title = { Text("Nuevo script de automatización") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cmd, onValueChange = { cmd = it }, label = { Text("Comando Linux") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StartupScriptTrigger.entries.forEach { tr ->
                            FilterChip(selected = trigger == tr, onClick = { trigger = tr }, label = { Text(tr.label, maxLines = 1, softWrap = false) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = cmd.isNotBlank(),
                    onClick = {
                        val updated = scripts + StartupScript(
                            id = "scr_${System.currentTimeMillis()}",
                            name = name.trim().ifBlank { cmd.trim().take(18) },
                            command = cmd.trim(),
                            trigger = trigger
                        )
                        scripts = updated
                        LauncherProStore.saveStartupScripts(ctx, updated)
                        showAddScript = false
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddScript = false }) { Text("Cancelar") } }
        )
    }

    if (showAddTunnel) {
        var label by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("root") }
        var host by remember { mutableStateOf("") }
        var localPort by remember { mutableStateOf("8080") }
        var remotePort by remember { mutableStateOf("80") }
        AlertDialog(
            onDismissRequest = { showAddTunnel = false },
            title = { Text("Nuevo túnel SSH") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host remoto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = localPort, onValueChange = { localPort = it.filter(Char::isDigit).take(5) }, label = { Text("Local") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = remotePort, onValueChange = { remotePort = it.filter(Char::isDigit).take(5) }, label = { Text("Remoto") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = host.isNotBlank(),
                    onClick = {
                        val updated = tunnels + SshTunnelProfile(
                            id = "ssh_${System.currentTimeMillis()}",
                            label = label.trim().ifBlank { host.trim() },
                            user = user.trim().ifBlank { "root" },
                            host = host.trim(),
                            localPort = localPort.toIntOrNull() ?: 8080,
                            remotePort = remotePort.toIntOrNull() ?: 80
                        )
                        tunnels = updated
                        LauncherProStore.saveSshTunnels(ctx, updated)
                        showAddTunnel = false
                    }
                ) { Text("Guardar", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { showAddTunnel = false }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    if (showAddMacro) {
        var label by remember { mutableStateOf("") }
        var keyChar by remember { mutableStateOf("t") }
        var useCtrl by remember { mutableStateOf(true) }
        var useAlt by remember { mutableStateOf(false) }
        var useShift by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddMacro = false },
            title = { Text("Nueva macro VNC") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Etiqueta (ej: Ctrl+W)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = keyChar, onValueChange = { keyChar = it.take(1) }, label = { Text("Tecla (1 carácter)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = useCtrl, onClick = { useCtrl = !useCtrl }, label = { Text("Ctrl", maxLines = 1, softWrap = false) })
                        FilterChip(selected = useAlt, onClick = { useAlt = !useAlt }, label = { Text("Alt", maxLines = 1, softWrap = false) })
                        FilterChip(selected = useShift, onClick = { useShift = !useShift }, label = { Text("Shift", maxLines = 1, softWrap = false) })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = keyChar.isNotBlank(),
                    onClick = {
                        val mods = buildList {
                            if (useCtrl) add(RfbVncClient.KEY_CTRL_L)
                            if (useAlt) add(RfbVncClient.KEY_ALT_L)
                            if (useShift) add(RfbVncClient.KEY_SHIFT_L)
                        }
                        val ch = keyChar.lowercase().first()
                        val updated = macros + VncMacro(
                            id = "macro_${System.currentTimeMillis()}",
                            label = label.trim().ifBlank { keyChar.uppercase() },
                            modifiers = mods,
                            keySym = ch.code
                        )
                        macros = updated
                        LauncherProStore.saveVncMacros(ctx, updated)
                        showAddMacro = false
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddMacro = false }) { Text("Cancelar") } }
        )
    }
}
