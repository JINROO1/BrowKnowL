package com.browknow.launcher.apps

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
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
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.BatteryDumpInfo
import com.browknow.launcher.platform.InstalledRootModule
import com.browknow.launcher.platform.PrivilegedBackend
import com.browknow.launcher.platform.PrivilegedDeviceController
import com.browknow.launcher.platform.PrivilegedProfileSnapshot
import com.browknow.launcher.platform.PrivilegedProfilesStore
import com.browknow.launcher.platform.RebootTarget
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivilegedControlTab(
    state: LauncherUiState,
    onFeedback: (String, Boolean) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val rootGranted = state.caps.rootPresent && state.caps.rootGranted
    val backend = remember(rootGranted, state.privilege.tier) {
        PrivilegedDeviceController.detectBackend(ctx, rootGranted)
    }

    var section by remember { mutableStateOf("profiles") }
    var profiles by remember { mutableStateOf(PrivilegedProfilesStore.loadAll(ctx)) }
    var activeProfileId by remember { mutableStateOf(PrivilegedProfilesStore.loadActiveId(ctx)) }
    var showAddProfile by remember { mutableStateOf(false) }
    var confirmResetStock by remember { mutableStateOf(false) }
    var confirmReboot by remember { mutableStateOf<RebootTarget?>(null) }
    var profileLog by remember { mutableStateOf<List<String>>(emptyList()) }

    var fontScale by remember { mutableFloatStateOf(1.0f) }
    var customW by remember { mutableStateOf("1080") }
    var customH by remember { mutableStateOf("2400") }
    var immersiveMode by remember { mutableStateOf("none") }
    var dnsMode by remember { mutableStateOf("opportunistic") }
    var dnsHost by remember { mutableStateOf("") }
    var lowPower by remember { mutableStateOf(false) }
    var batteryInfo by remember { mutableStateOf(BatteryDumpInfo()) }
    var curGov by remember { mutableStateOf("") }
    var availGovs by remember { mutableStateOf<List<String>>(emptyList()) }
    var rootModules by remember { mutableStateOf<List<InstalledRootModule>>(emptyList()) }
    var consoleCmd by remember { mutableStateOf("dumpsys battery") }
    var consoleOutput by remember { mutableStateOf("") }
    var consoleCategory by remember { mutableStateOf("Todas") }

    fun refreshTelemetry() {
        scope.launch {
            val (dMode, dHost) = withContext(Dispatchers.IO) {
                PrivilegedDeviceController.readPrivateDns(ctx, rootGranted)
            }
            val bat = withContext(Dispatchers.IO) {
                PrivilegedDeviceController.readBatteryDump(rootGranted)
            }
            val (gov, govs) = withContext(Dispatchers.IO) {
                PrivilegedDeviceController.readCpuGovernors(rootGranted)
            }
            val mods = withContext(Dispatchers.IO) {
                PrivilegedDeviceController.listInstalledModules(rootGranted)
            }
            dnsMode = dMode
            dnsHost = dHost
            batteryInfo = bat
            curGov = gov
            availGovs = govs
            rootModules = mods
        }
    }

    LaunchedEffect(rootGranted) { refreshTelemetry() }

    val sections = listOf(
        "profiles" to "Perfiles",
        "display" to "Pantalla",
        "apps" to "Apps",
        "network" to "DNS/Energía",
        "modules" to "Módulos/Reinicio",
        "console" to "Consola"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("privileged_control_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Capability banner
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = if (backend == PrivilegedBackend.NONE) BkAmber else BkAndroid)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Centro de control privilegiado", color = c.tx, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (backend == PrivilegedBackend.ROOT) "ROOT" else if (backend == PrivilegedBackend.NONE) "LIMITADO" else "ACTIVO",
                            color = if (backend == PrivilegedBackend.NONE) BkAmber else BkAndroid,
                            compact = true
                        )
                    }
                    Text("Canal activo: ${backend.label}", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Text("Todas las entradas se validan antes de ejecutarse (allow-list y regex estrictos). Incluye restauración segura de valores de fábrica.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Section selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sections.forEach { (id, label) ->
                    FilterChip(
                        selected = section == id,
                        onClick = { section = id },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("priv_section_$id")
                    )
                }
            }
        }

        when (section) {
            "profiles" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = BkAndroid)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Perfiles del sistema", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { showAddProfile = true }, modifier = Modifier.testTag("priv_add_profile_btn")) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Guardar perfil actual", tint = BkAndroid)
                                }
                            }
                            val defaultIds = remember { PrivilegedProfilesStore.defaultPresets().map { it.id }.toSet() }
                            profiles.forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (activeProfileId == p.id) BkAndroid.copy(alpha = 0.14f) else c.s1,
                                    border = BorderStroke(1.dp, if (activeProfileId == p.id) BkAndroid else c.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(p.name, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            if (p.id !in defaultIds) {
                                                IconButton(onClick = {
                                                    val updated = profiles.filterNot { it.id == p.id }
                                                    profiles = updated
                                                    PrivilegedProfilesStore.saveCustom(ctx, updated.filterNot { it.id in defaultIds })
                                                }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar perfil ${p.name}", tint = BkRed)
                                                }
                                            }
                                        }
                                        if (p.description.isNotBlank()) {
                                            Text(p.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val (okCount, logs) = withContext(Dispatchers.IO) {
                                                        PrivilegedProfilesStore.applySnapshot(ctx, p, rootGranted)
                                                    }
                                                    activeProfileId = p.id
                                                    profileLog = logs
                                                    onFeedback("Perfil '${p.name}': $okCount/${logs.size} ajustes aplicados.", okCount > 0)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                                            modifier = Modifier.fillMaxWidth().testTag("priv_apply_${p.id}")
                                        ) { Text("Aplicar ${p.name}") }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { confirmResetStock = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BkAmber),
                                modifier = Modifier.fillMaxWidth().testTag("priv_reset_stock_btn")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restaurar todos los valores de fábrica")
                            }
                            if (profileLog.isNotEmpty()) {
                                Text(profileLog.joinToString("\n"), color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            "display" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DisplaySettings, contentDescription = null, tint = BkCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pantalla y ergonomía", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("Resolución personalizada (wm size)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = customW, onValueChange = { customW = it.filter(Char::isDigit).take(4) }, label = { Text("Ancho") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = customH, onValueChange = { customH = it.filter(Char::isDigit).take(4) }, label = { Text("Alto") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val w = customW.toIntOrNull()
                                        val h = customH.toIntOrNull()
                                        if (w != null && h != null) {
                                            scope.launch {
                                                val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setResolution(w, h, rootGranted) }
                                                onFeedback(msg, ok)
                                            }
                                        }
                                    }
                                ) { Text("Aplicar tamaño", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setResolution(null, null, rootGranted) }
                                            onFeedback(msg, ok)
                                        }
                                    }
                                ) { Text("Reset size", maxLines = 1, softWrap = false) }
                            }

                            Text("Escala de fuente: ${"%.2f".format(fontScale)}x", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            Slider(value = fontScale, onValueChange = { fontScale = it }, valueRange = 0.8f..1.4f)
                            Button(
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setFontScale(ctx, fontScale, rootGranted) }
                                        onFeedback(msg, ok)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Aplicar escala de fuente") }

                            Text("Tasa de refresco (Hz)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(60 to "60", 90 to "90", 120 to "120", null to "Auto").forEach { (hz, lbl) ->
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setRefreshRate(ctx, hz, rootGranted) }
                                                onFeedback(msg, ok)
                                            }
                                        }
                                    ) { Text(lbl, maxLines = 1, softWrap = false) }
                                }
                            }

                            Text("Rotación del sistema", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(Triple(true, 0, "Auto"), Triple(false, 0, "0°"), Triple(false, 1, "90°"), Triple(false, 3, "270°")).forEach { (auto, rot, lbl) ->
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setRotationPolicy(ctx, auto, rot, rootGranted) }
                                            onFeedback(msg, ok)
                                        }
                                    }) { Text(lbl) }
                                }
                            }

                            Text("Modo inmersivo global", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PrivilegedDeviceController.immersiveModes.forEach { (id, lbl) ->
                                    FilterChip(
                                        selected = immersiveMode == id,
                                        onClick = {
                                            immersiveMode = id
                                            scope.launch {
                                                val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setImmersiveMode(ctx, id, rootGranted) }
                                                onFeedback(msg, ok)
                                            }
                                        },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "apps" -> {
                item {
                    PrivilegedAppManagerCard(
                        installedApps = state.installedApps,
                        rootGranted = rootGranted,
                        onFeedback = onFeedback
                    )
                }
            }

            "network" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Dns, contentDescription = null, tint = BkCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("DNS Privado (DoT)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("Actual: $dnsMode ${if (dnsHost.isNotBlank()) "· $dnsHost" else ""}", color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PrivilegedDeviceController.dnsPresets.forEach { pr ->
                                    FilterChip(
                                        selected = dnsMode == pr.mode && (pr.mode != "hostname" || dnsHost == pr.hostname),
                                        onClick = {
                                            dnsMode = pr.mode
                                            if (pr.hostname.isNotBlank()) dnsHost = pr.hostname
                                            scope.launch {
                                                val (ok, msg) = withContext(Dispatchers.IO) {
                                                    PrivilegedDeviceController.setPrivateDns(ctx, pr.mode, pr.hostname, rootGranted)
                                                }
                                                onFeedback(msg, ok)
                                            }
                                        },
                                        label = { Text(pr.label) },
                                        modifier = Modifier.testTag("priv_dns_${pr.id}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = dnsHost,
                                onValueChange = { dnsHost = it.trim() },
                                label = { Text("Hostname DNS personalizado") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                enabled = PrivilegedDeviceController.isValidDnsHostname(dnsHost),
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) {
                                            PrivilegedDeviceController.setPrivateDns(ctx, "hostname", dnsHost, rootGranted)
                                        }
                                        if (ok) dnsMode = "hostname"
                                        onFeedback(msg, ok)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Aplicar DNS personalizado") }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = BkAndroid)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Batería, caché y CPU", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { refreshTelemetry() }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar telemetría", tint = BkCyan)
                                }
                            }
                            if (batteryInfo.level >= 0) {
                                Text(
                                    "Nivel: ${batteryInfo.level}% · ${batteryInfo.status} (${batteryInfo.powered})\nSalud: ${batteryInfo.health} · Temp: ${"%.1f".format(batteryInfo.temperatureC)} °C · Voltaje: ${batteryInfo.voltageMv} mV ${if (batteryInfo.technology.isNotBlank()) "· ${batteryInfo.technology}" else ""}",
                                    color = c.tx2,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            } else {
                                Text("Telemetría avanzada (dumpsys battery) disponible con Root o Shizuku.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Ahorro de batería del sistema", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = lowPower, onCheckedChange = {
                                    lowPower = it
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.setLowPowerMode(ctx, it, rootGranted) }
                                        onFeedback(msg, ok)
                                    }
                                })
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) { PrivilegedDeviceController.trimPackageCaches(rootGranted) }
                                        onFeedback(msg, ok)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Limpiar caché global de paquetes")
                            }
                            if (availGovs.isNotEmpty()) {
                                Text("Governor CPU actual: $curGov (solo Root)", color = BkCyan, style = MaterialTheme.typography.labelSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    availGovs.forEach { gov ->
                                        FilterChip(
                                            selected = curGov == gov,
                                            onClick = {
                                                scope.launch {
                                                    val (ok, msg) = withContext(Dispatchers.IO) {
                                                        PrivilegedDeviceController.setCpuGovernor(gov, availGovs, rootGranted)
                                                    }
                                                    if (ok) curGov = gov
                                                    onFeedback(msg, ok)
                                                }
                                            },
                                            label = { Text(gov) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "modules" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Extension, contentDescription = null, tint = BkShizuku)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Módulos Magisk / KernelSU / APatch", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { refreshTelemetry() }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Recargar módulos", tint = BkShizuku)
                                }
                            }
                            if (!rootGranted) {
                                Text("Requiere acceso Root (su) para leer y activar/desactivar módulos en /data/adb/modules.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            } else if (rootModules.isEmpty()) {
                                Text("No se detectaron módulos instalados en /data/adb/modules.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            } else {
                                rootModules.forEach { mod ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.s1,
                                        border = BorderStroke(1.dp, c.line),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${mod.name} · ${mod.version}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                                if (mod.description.isNotBlank()) {
                                                    Text(mod.description, color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                                }
                                            }
                                            Switch(checked = mod.enabled, onCheckedChange = { en ->
                                                scope.launch {
                                                    val (ok, msg) = withContext(Dispatchers.IO) {
                                                        PrivilegedDeviceController.toggleModuleEnabled(mod.id, en, rootGranted)
                                                    }
                                                    if (ok) rootModules = rootModules.map { if (it.id == mod.id) it.copy(enabled = en) else it }
                                                    onFeedback(msg, ok)
                                                }
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = BkRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reinicio avanzado (con confirmación)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RebootTarget.entries.forEach { target ->
                                    OutlinedButton(
                                        enabled = rootGranted,
                                        onClick = { confirmReboot = target },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (target == RebootTarget.SYSTEMUI) BkCyan else BkRed)
                                    ) { Text(target.label) }
                                }
                            }
                        }
                    }
                }
            }

            "console" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = BkAndroid)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Consola rápida privilegiada", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            val cats = listOf("Todas", "Pantalla", "Red", "Energía", "Apps", "Sistema")
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                cats.forEach { cat ->
                                    FilterChip(selected = consoleCategory == cat, onClick = { consoleCategory = cat }, label = { Text(cat) })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PrivilegedDeviceController.consoleSnippets
                                    .filter { consoleCategory == "Todas" || it.category == consoleCategory }
                                    .forEach { sn ->
                                        FilterChip(
                                            selected = consoleCmd == sn.command,
                                            onClick = { consoleCmd = sn.command },
                                            label = { Text(sn.label) }
                                        )
                                    }
                            }
                            OutlinedTextField(
                                value = consoleCmd,
                                onValueChange = { consoleCmd = it },
                                label = { Text("Comando (ejecuta vía ${backend.label})") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("priv_console_input")
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val (code, out) = withContext(Dispatchers.IO) {
                                            PrivilegedDeviceController.runConsoleCommand(consoleCmd, rootGranted)
                                        }
                                        consoleOutput = "exit=$code\n$out"
                                        onFeedback("Comando finalizado (exit $code).", code == 0)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                                modifier = Modifier.fillMaxWidth().testTag("priv_console_run_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ejecutar")
                            }
                            if (consoleOutput.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.s1,
                                    border = BorderStroke(1.dp, c.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(consoleOutput.take(2500), color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddProfile) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddProfile = false },
            title = { Text("Guardar perfil privilegiado") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del perfil") }, singleLine = true, modifier = Modifier.fillMaxWidth().imePadding()) },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val defaultIds = PrivilegedProfilesStore.defaultPresets().map { it.id }.toSet()
                        val created = PrivilegedProfileSnapshot(
                            id = "priv_custom_${System.currentTimeMillis()}",
                            name = name.trim(),
                            description = "DNS: $dnsMode · Fuente: ${"%.2f".format(fontScale)}x · Inmersivo: $immersiveMode",
                            fontScale = fontScale,
                            immersiveMode = immersiveMode,
                            lowPowerMode = lowPower,
                            dnsMode = dnsMode,
                            dnsHostname = if (dnsMode == "hostname") dnsHost else ""
                        )
                        val updated = profiles + created
                        profiles = updated
                        PrivilegedProfilesStore.saveCustom(ctx, updated.filterNot { it.id in defaultIds })
                        activeProfileId = created.id
                        showAddProfile = false
                        onFeedback("Perfil '${created.name}' guardado.", true)
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddProfile = false }) { Text("Cancelar") } }
        )
    }

    if (confirmResetStock) {
        AlertDialog(
            onDismissRequest = { confirmResetStock = false },
            title = { Text("Restaurar valores de fábrica") },
            text = { Text("¿Restaurar resolución, DPI, escala de fuente, animaciones, desenfoque global, modo inmersivo, ahorro, DNS y paleta Monet a sus valores predeterminados?") },
            confirmButton = {
                Button(onClick = {
                    confirmResetStock = false
                    scope.launch {
                        val (okCount, logs) = withContext(Dispatchers.IO) {
                            PrivilegedProfilesStore.resetAllToStock(ctx, rootGranted)
                        }
                        profileLog = logs
                        onFeedback("Restauración completada ($okCount/${logs.size} ajustes).", okCount > 0)
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { confirmResetStock = false }) { Text("Cancelar") } }
        )
    }

    confirmReboot?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmReboot = null },
            title = { Text("Confirmar: ${target.label}") },
            text = { Text("Esta acción ejecutará '${target.command}' con privilegios Root. ¿Deseas continuar?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BkRed),
                    onClick = {
                        confirmReboot = null
                        scope.launch {
                            val (ok, msg) = withContext(Dispatchers.IO) {
                                PrivilegedDeviceController.executeReboot(target, rootGranted)
                            }
                            onFeedback(msg, ok)
                        }
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = { confirmReboot = null }) { Text("Cancelar") } }
        )
    }
}
