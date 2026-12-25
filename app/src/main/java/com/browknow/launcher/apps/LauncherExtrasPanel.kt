package com.browknow.launcher.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.browknow.launcher.platform.AptPackageManager
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.HomeGestureAction
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.PerformanceProfile
import com.browknow.launcher.platform.PerformanceTuner
import com.browknow.launcher.platform.RootfsMaintenance
import com.browknow.launcher.platform.RootfsUsageSummary
import com.browknow.launcher.state.LauncherUiState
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
fun LauncherExtrasPanel(
    state: LauncherUiState,
    onCreateSmartFolders: () -> Unit = {},
    onToast: (String, String) -> Unit = { _, _ -> }
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var gestures by remember { mutableStateOf(LauncherExpansionStore.loadGestures(ctx)) }
    var grid by remember { mutableStateOf(LauncherExpansionStore.loadGrid(ctx)) }
    var perfProfile by remember { mutableStateOf(LauncherExpansionStore.loadPerformanceProfile(ctx)) }
    var powerTelemetry by remember { mutableStateOf(PerformanceTuner.readPowerTelemetry(ctx)) }
    var usage by remember { mutableStateOf(RootfsUsageSummary(0, 0, 0)) }
    var maintenanceBusy by remember { mutableStateOf(false) }
    var maintenanceStatus by remember { mutableStateOf<String?>(null) }
    var crashLog by remember { mutableStateOf("") }
    var xvncLog by remember { mutableStateOf("") }
    var rootfsReady by remember { mutableStateOf(false) }

    fun refreshDiagnostics() {
        scope.launch {
            val diag = withContext(Dispatchers.IO) {
                val crashFile = File(ctx.filesDir, "last_crash.txt")
                val crash = if (crashFile.exists()) runCatching { crashFile.readText().takeLast(2400) }.getOrDefault("") else ""
                val xvncFile = File(BrowKnowNative.rootfsDir(ctx), "tmp/xvnc.log")
                val xvnc = if (xvncFile.exists()) runCatching { xvncFile.readText().takeLast(1800) }.getOrDefault("") else ""
                val ready = runCatching { AptPackageManager.isRootfsReady(ctx) }.getOrDefault(false)
                val disk = runCatching { RootfsMaintenance.calculateUsage(ctx) }.getOrDefault(RootfsUsageSummary(0, 0, 0))
                Triple(crash, xvnc, Pair(ready, disk))
            }
            crashLog = diag.first
            xvncLog = diag.second
            rootfsReady = diag.third.first
            usage = diag.third.second
            powerTelemetry = PerformanceTuner.readPowerTelemetry(ctx)
        }
    }

    LaunchedEffect(Unit) { refreshDiagnostics() }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = LauncherExpansionStore.exportAllToJson(ctx)
                        ctx.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("No se pudo abrir el archivo")
                    }.isSuccess
                }
                if (ok) onToast("Respaldo JSON exportado (sin contraseñas).", "ok")
                else onToast("Error al exportar respaldo JSON.", "err")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("No se pudo leer el archivo")
                        LauncherExpansionStore.importAllFromJson(ctx, raw).getOrThrow()
                    }
                }
                res.onSuccess { msg ->
                    gestures = LauncherExpansionStore.loadGestures(ctx)
                    grid = LauncherExpansionStore.loadGrid(ctx)
                    perfProfile = LauncherExpansionStore.loadPerformanceProfile(ctx)
                    onToast(msg, "ok")
                }.onFailure { err ->
                    onToast("JSON inválido: ${err.message}", "err")
                }
            }
        }
    }

    val exportSnapshotLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri ->
        if (uri != null && !maintenanceBusy) {
            scope.launch {
                maintenanceBusy = true
                val (ok, msg) = RootfsMaintenance.exportRootfsSnapshot(ctx, uri) { st ->
                    maintenanceStatus = st
                }
                maintenanceStatus = msg
                maintenanceBusy = false
                onToast(msg, if (ok) "ok" else "err")
            }
        }
    }

    val restoreSnapshotLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !maintenanceBusy) {
            scope.launch {
                maintenanceBusy = true
                val (ok, msg) = RootfsMaintenance.restoreRootfsSnapshot(ctx, uri) { st ->
                    maintenanceStatus = st
                }
                maintenanceStatus = msg
                maintenanceBusy = false
                refreshDiagnostics()
                onToast(msg, if (ok) "ok" else "err")
            }
        }
    }

    val tuning = PerformanceTuner.recommendVncTuning(perfProfile, powerTelemetry)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_extras_panel"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Gestos del Inicio
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = BkCyan)
                        Text("Gestos del inicio", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    GestureSelectorRow("Deslizar arriba", gestures.swipeUp) { next ->
                        gestures = gestures.copy(swipeUp = next)
                        LauncherExpansionStore.saveGestures(ctx, gestures)
                    }
                    GestureSelectorRow("Deslizar abajo", gestures.swipeDown) { next ->
                        gestures = gestures.copy(swipeDown = next)
                        LauncherExpansionStore.saveGestures(ctx, gestures)
                    }
                    GestureSelectorRow("Doble toque", gestures.doubleTap) { next ->
                        gestures = gestures.copy(doubleTap = next)
                        LauncherExpansionStore.saveGestures(ctx, gestures)
                    }
                }
            }
        }

        // 2. Cuadrícula, iconos y carpetas inteligentes
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = BkAndroid)
                        Text("Cuadrícula e iconos", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Columnas en pantalla principal", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (3..6).forEach { col ->
                            FilterChip(
                                selected = grid.columns == col,
                                onClick = {
                                    grid = grid.copy(columns = col)
                                    LauncherExpansionStore.saveGrid(ctx, grid)
                                },
                                label = { Text("$col", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("grid_col_$col")
                            )
                        }
                    }
                    Text("Tamaño de iconos: ${grid.iconSizeDp} dp", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = grid.iconSizeDp.toFloat(),
                        onValueChange = { v ->
                            grid = grid.copy(iconSizeDp = v.toInt().coerceIn(38, 72))
                            LauncherExpansionStore.saveGrid(ctx, grid)
                        },
                        valueRange = 38f..72f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Mostrar etiquetas de apps", color = c.tx, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = grid.showLabels,
                            onCheckedChange = { show ->
                                grid = grid.copy(showLabels = show)
                                LauncherExpansionStore.saveGrid(ctx, grid)
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onCreateSmartFolders()
                            onToast("Carpetas inteligentes creadas en el Inicio.", "ok")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_smart_folders_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Organizar en carpetas inteligentes")
                    }
                }
            }
        }

        // 3. Perfil de batería y rendimiento térmico
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = BkAmber)
                        Text("Energía y rendimiento VNC", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill("${powerTelemetry.batteryPercent}%", if (powerTelemetry.charging) BkAndroid else BkAmber, compact = true)
                    }
                    Text(
                        "${if (powerTelemetry.charging) "Cargando" else "Batería"} · Nivel térmico: ${powerTelemetry.thermalStatus} · ${tuning.summary}",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PerformanceProfile.entries.forEach { prof ->
                            FilterChip(
                                selected = perfProfile == prof,
                                onClick = {
                                    perfProfile = prof
                                    LauncherExpansionStore.savePerformanceProfile(ctx, prof)
                                },
                                label = { Text(prof.label, maxLines = 1) },
                                modifier = Modifier.testTag("perf_profile_${prof.id}")
                            )
                        }
                    }
                }
            }
        }

        // 4. Respaldo JSON del Launcher
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = BkCyan)
                        Text("Respaldo del launcher (JSON)", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Guarda pantallas, gestos, cuadrícula, atajos, snippets y perfiles VNC (sin contraseñas).", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { exportJsonLauncher.launch("browknow_config_backup.json") },
                            modifier = Modifier.testTag("export_launcher_json")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.testTag("import_launcher_json")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Importar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("browknow_backup", LauncherExpansionStore.exportAllToJson(ctx)))
                            onToast("Configuración JSON copiada al portapapeles.", "ok")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copiar respaldo JSON")
                    }
                }
            }
        }

        // 5. Mantenimiento y snapshots del rootfs
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = BkAndroid)
                        Text("Mantenimiento del rootfs", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(if (rootfsReady) "LISTO" else "VACÍO", if (rootfsReady) BkAndroid else BkAmber, compact = true)
                    }
                    Text(
                        "Total: ${usage.totalMb} MB · Caché APT: ${usage.aptCacheMb} MB · Logs: ${usage.logsMb} MB",
                        color = c.tx2,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (maintenanceBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    maintenanceStatus?.let { st ->
                        Text(st, color = BkCyan, style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        enabled = !maintenanceBusy && rootfsReady,
                        onClick = {
                            scope.launch {
                                maintenanceBusy = true
                                maintenanceStatus = "Limpiando caché APT y paquetes huérfanos..."
                                val (code, out) = RootfsMaintenance.cleanAptCacheAndOrphans(ctx, state.config.aptMirror) { line ->
                                    maintenanceStatus = line.take(120)
                                }
                                maintenanceBusy = false
                                maintenanceStatus = if (code == 0) "Limpieza completada." else "Limpieza terminó ($code): ${out.takeLast(120)}"
                                refreshDiagnostics()
                                onToast(maintenanceStatus ?: "Listo", if (code == 0) "ok" else "warn")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                        modifier = Modifier.fillMaxWidth().testTag("clean_apt_cache_button")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Limpiar caché APT y temporales")
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            enabled = !maintenanceBusy && rootfsReady,
                            onClick = { exportSnapshotLauncher.launch("browknow_rootfs_snapshot.tar.gz") },
                            modifier = Modifier.testTag("export_rootfs_snapshot")
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Snapshot", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            enabled = !maintenanceBusy,
                            onClick = { restoreSnapshotLauncher.launch(arrayOf("application/gzip", "application/x-gzip", "application/octet-stream")) },
                            modifier = Modifier.testTag("restore_rootfs_snapshot")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restaurar", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 6. Diagnósticos y cierres
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = if (crashLog.isNotBlank()) BkRed else BkCyan)
                        Text("Diagnósticos y registros", color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { refreshDiagnostics() }) { Text("Actualizar") }
                    }
                    Text(
                        "PRoot: ${if (rootfsReady) "instalado" else "no instalado"} · ${state.realDevice?.abi.orEmpty()}",
                        color = c.tx2,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.s0,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (crashLog.isBlank()) "Sin cierres inesperados registrados." else crashLog,
                            color = if (crashLog.isBlank()) BkAndroid else BkAmber,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (xvncLog.isNotBlank()) {
                        Text("Últimas líneas de /tmp/xvnc.log:", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.s0,
                            border = BorderStroke(1.dp, c.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = xvncLog,
                                color = BkCyan,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val combined = buildString {
                                    appendLine("=== CRASH LOG ===")
                                    appendLine(crashLog.ifBlank { "Ninguno" })
                                    appendLine("=== XVNC LOG ===")
                                    appendLine(xvncLog.ifBlank { "Vacío" })
                                }
                                cm.setPrimaryClip(ClipData.newPlainText("browknow_diag", combined))
                                onToast("Registros copiados al portapapeles.", "ok")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copiar", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { File(ctx.filesDir, "last_crash.txt").delete() }
                                crashLog = ""
                                onToast("Registro de cierres limpiado.", "ok")
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpiar", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun GestureSelectorRow(
    title: String,
    selected: HomeGestureAction,
    onSelect: (HomeGestureAction) -> Unit
) {
    val c = LocalBrowKnowColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = c.tx2, style = MaterialTheme.typography.labelSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeGestureAction.entries.forEach { action ->
                FilterChip(
                    selected = selected == action,
                    onClick = { onSelect(action) },
                    label = { Text(action.label, maxLines = 1) }
                )
            }
        }
    }
}
