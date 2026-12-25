package com.browknow.launcher.apps

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import com.browknow.launcher.BuildConfig
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.browknow.launcher.bridge.ApiLevel
import com.browknow.launcher.bridge.CheckState
import com.browknow.launcher.bridge.ComplianceEngine
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.design.ActionTooltipBox
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.design.Tab
import com.browknow.launcher.design.Text
import com.browknow.launcher.platform.AppI18n
import com.browknow.launcher.platform.AppLanguageMode
import com.browknow.launcher.platform.LocalResolvedLanguage
import com.browknow.launcher.platform.ResolvedLanguage
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun SessionApp(
    state: LauncherUiState,
    onToggleRunning: (Boolean) -> Unit,
    onToggleService: (String, Boolean) -> Unit,
    onOpenEngine: () -> Unit,
    onSetMirror: (String) -> Unit,
    onTestProot: () -> Unit = {},
    onImportRootfs: (Uri) -> Unit = {},
    onRefreshCatalog: () -> Unit = {},
    onDownloadDistro: (com.browknow.launcher.platform.DistroCatalogItem) -> Unit = {},
    onCancelDistro: () -> Unit = {},
    onRemoveRootfs: () -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val tarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportRootfs(uri)
    }
    var selectedDistroId by remember(state.distroCatalog) {
        mutableStateOf(state.distroInstall.selectedId ?: state.distroCatalog.firstOrNull()?.id)
    }
    LaunchedEffect(Unit) {
        if (state.distroCatalog.isEmpty() && !state.distroInstall.isBusy) {
            onRefreshCatalog()
        }
    }
    val selectedItem = state.distroCatalog.firstOrNull { it.id == selectedDistroId } ?: state.distroCatalog.firstOrNull()
    val install = state.distroInstall
    val meta = state.installedDistroMeta
    val mirrors = listOf("https://deb.debian.org/debian", "https://ftp.es.debian.org/debian", "https://mirror.browknow.local/debian")
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(meta?.label ?: "Entorno Linux (sin instalar)", color = c.tx, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(if (state.realDevice?.rootfsInstalled == true) "ROOTFS OK" else "VACÍO", if (state.realDevice?.rootfsInstalled == true) BkAndroid else BkAmber, compact = true)
                    }
                    Text("Motor: ${state.privilege.engineLabel.text} · uid=${state.privilege.uid} · Espacio: ${"%.1f".format(state.usedStorageGb)} / ${"%.0f".format(state.totalStorageGb)} GB", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    meta?.let { m ->
                        val sizeStr = com.browknow.launcher.platform.LinuxDistroManager.formatBytes(m.diskSizeBytes)
                        val shaShort = if (m.sha256.length >= 12) m.sha256.take(12) + "…" else m.sha256
                        Text("Instalada: ${m.arch} · build ${m.version} · $sizeStr · sha256: $shaShort", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    state.realDevice?.let { dev ->
                        val bundled = listOfNotNull(
                            if (dev.hasLibProot) "libproot.so" else null,
                            if (dev.hasLibLoader) "libproot-loader.so" else null,
                            if (dev.hasLibTalloc) "libtalloc.so" else null,
                            if (dev.hasLibCore) "libbrowknow_core.so" else null
                        )
                        Text("nativeLibraryDir (W^X): ${bundled.size}/4 libs (${bundled.joinToString(", ")})", color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text("Rust JNI: ${if (dev.nativeCoreLoaded) "ACTIVO" else "NO"} · rootfs: ${if (dev.rootfsInstalled) "DETECTADO" else "NO INSTALADO"}", color = if (dev.rootfsInstalled) BkAndroid else BkAmber, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onToggleRunning(!state.engineRunning) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (state.engineRunning) BkDebian else BkAndroid)
                        ) { Text(if (state.engineRunning) "Detener sesión" else "Iniciar sesión", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(onClick = onOpenEngine) { Text("Cambiar motor", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { tarPicker.launch(arrayOf("*/*")) },
                            enabled = !install.isBusy
                        ) { Text("Importar local", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = onTestProot
                        ) { Text("Probar proot", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                    if (state.realDevice?.rootfsInstalled == true && !install.isBusy) {
                        OutlinedButton(
                            onClick = onRemoveRootfs,
                            modifier = Modifier.fillMaxWidth().testTag("session_remove_rootfs")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Eliminar rootfs instalado")
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Descarga directa (images.linuxcontainers.org)", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            Text("Arch: ${com.browknow.launcher.platform.LinuxDistroManager.detectLinuxArch()} · Verificación SHA-256 + extracción XZ/TAR", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onRefreshCatalog,
                            enabled = !install.isBusy,
                            modifier = Modifier.testTag("distro_refresh_catalog")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar catálogo")
                        }
                    }

                    if (state.distroCatalog.isNotEmpty()) {
                        state.distroCatalog.forEach { d ->
                            val selected = selectedItem?.id == d.id
                            val sizeLabel = com.browknow.launcher.platform.LinuxDistroManager.formatBytes(d.sizeBytes)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BkAndroid.copy(alpha = 0.14f) else c.s1,
                                border = BorderStroke(1.dp, if (selected) BkAndroid else c.line),
                                onClick = { if (!install.isBusy) selectedDistroId = d.id },
                                modifier = Modifier.fillMaxWidth().testTag("distro_item_${d.id}")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(d.label, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(sizeLabel, if (selected) BkAndroid else BkCyan, compact = true)
                                    }
                                    Text(d.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                                    Text("build ${d.version} · sha256: ${d.sha256.take(12)}…", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    } else if (!install.isBusy) {
                        Text("Pulsa actualizar para cargar el catálogo oficial en vivo.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }

                    if (install.stage != com.browknow.launcher.platform.DistroInstallStage.IDLE || install.message.isNotEmpty()) {
                        val stageColor = when (install.stage) {
                            com.browknow.launcher.platform.DistroInstallStage.DONE -> BkAndroid
                            com.browknow.launcher.platform.DistroInstallStage.ERROR -> BkRed
                            com.browknow.launcher.platform.DistroInstallStage.CANCELLED -> BkAmber
                            else -> BkCyan
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.s1,
                            border = BorderStroke(1.dp, stageColor.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(install.stage.label, stageColor, compact = true)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(install.message, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                }
                                if (install.isBusy) {
                                    if (install.progress > 0f) {
                                        LinearProgressIndicator(progress = { install.progress }, color = stageColor, modifier = Modifier.fillMaxWidth())
                                    } else {
                                        LinearProgressIndicator(color = stageColor, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { selectedItem?.let(onDownloadDistro) },
                            enabled = selectedItem != null && !install.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                            modifier = Modifier.weight(1f).testTag("distro_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedItem != null) "Descargar ${selectedItem.release}" else "Descargar")
                        }
                        if (install.isBusy) {
                            OutlinedButton(
                                onClick = onCancelDistro,
                                modifier = Modifier.testTag("distro_cancel_btn")
                            ) { Text("Cancelar") }
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Réplica APT", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    mirrors.forEach { m ->
                        FilterChip(
                            selected = state.config.aptMirror == m,
                            onClick = { onSetMirror(m) },
                            label = { Text(m.removePrefix("https://"), maxLines = 1) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item { Text("Servicios vinculados", color = c.tx, style = MaterialTheme.typography.titleMedium) }
        items(state.services, key = { it.id }) { svc ->
            Surface(shape = RoundedCornerShape(14.dp), color = c.s1, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${svc.name} · ${svc.port}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Text(svc.description, color = c.tx3, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = svc.running, onCheckedChange = { onToggleService(svc.id, it) })
                }
            }
        }
    }
}

@Composable
fun SettingsApp(
    state: LauncherUiState,
    onSelectTab: (Int) -> Unit,
    onSetApi: (ApiLevel) -> Unit,
    onToggleDark: (Boolean) -> Unit,
    onSetWallpaper: (WallpaperPreset) -> Unit,
    onPickCustomWallpaper: (Uri) -> Unit,
    onApplyWallpaperToSystem: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onSetWallpaperDim: (Float) -> Unit,
    onOpenWidgetConfig: () -> Unit,
    onRefreshRealDevice: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onToggleFgs: () -> Unit,
    onTryRealRoot: () -> Unit,
    onBrightness: (Float) -> Unit,
    onVolume: (Float) -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onToggleNavThreeButtons: (Boolean) -> Unit,
    onToggleRealShellMode: (Boolean) -> Unit,
    onExportCompliance: () -> Unit,
    onResetAll: () -> Unit,
    onOpenOnboarding: () -> Unit = {},
    onSystemUiFeedback: (String, Boolean) -> Unit = { _, _ -> },
    onToggleBiometricUnlock: (Boolean) -> Unit = {},
    onToggleBiometricLockedApp: (com.browknow.launcher.bridge.AppId) -> Unit = {},
    onCreateSmartFolders: () -> Unit = {},
    onOpenTerminalWithCmd: (String) -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomWallpaper(uri)
    }
    val tabs = listOf("General", "Fondo", "Permisos", "Compat", "Barra Sistema", "Widgets", "Avanzado", "Pro y Red", "Privilegios")
    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = state.settingsTab.coerceIn(0, tabs.lastIndex),
            containerColor = c.s1,
            contentColor = c.accent,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { idx, t ->
                Tab(selected = state.settingsTab == idx, onClick = { onSelectTab(idx) }, text = { Text(t, maxLines = 1) })
            }
        }
        when (state.settingsTab) {
            0 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    val langMode by AppI18n.languageMode.collectAsStateWithLifecycle()
                    val resolvedLang = LocalResolvedLanguage.current
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Idioma de la aplicación",
                                    color = c.tx,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = if (resolvedLang == ResolvedLanguage.EN) "EN" else "ES",
                                    color = BkCyan,
                                    compact = true
                                )
                            }
                            Text(
                                "Detecta automáticamente el idioma del teléfono o elige Español / English.",
                                color = c.tx2,
                                style = MaterialTheme.typography.bodySmall
                            )
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppLanguageMode.entries.forEach { mode ->
                                    val label = when (mode) {
                                        AppLanguageMode.AUTO -> "Automático (Sistema)"
                                        AppLanguageMode.ES -> "Español"
                                        AppLanguageMode.EN -> "Inglés"
                                    }
                                    FilterChip(
                                        selected = langMode == mode,
                                        onClick = { AppI18n.setMode(ctx, mode) },
                                        label = { Text(label, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("settings_lang_${mode.id}")
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Pantalla y sonido (API real)", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            Text("Brillo ${(state.phone.brightness * 100).toInt()}%", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            Slider(value = state.phone.brightness, onValueChange = onBrightness, valueRange = 0.05f..1f)
                            Text("Volumen ${(state.phone.volume * 100).toInt()}%", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            Slider(value = state.phone.volume, onValueChange = onVolume, valueRange = 0f..1f)
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Sistema y navegación", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            ToggleSettingRow("Tema oscuro petróleo", state.config.darkTheme, onChange = onToggleDark)
                            ToggleSettingRow("Wi-Fi (panel / root)", state.phone.wifi) { onToggleRadio("wifi", it) }
                            ToggleSettingRow("Bluetooth (panel / root)", state.phone.bt) { onToggleRadio("bt", it) }
                            ToggleSettingRow("No molestar", state.phone.dnd) { onToggleRadio("dnd", it) }
                            ToggleSettingRow("Linterna real", state.phone.torch) { onToggleRadio("torch", it) }
                            ToggleSettingRow("Navegación 3 botones", state.config.navThreeButtons, onChange = onToggleNavThreeButtons)
                            ToggleSettingRow("Terminal shell real (ProcessBuilder)", state.config.realShellMode, onChange = onToggleRealShellMode)
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Seguridad y bloqueo biométrico", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            ToggleSettingRow(
                                "Pedir huella / PIN al desbloquear pantalla",
                                state.biometricUnlockEnabled,
                                onChange = onToggleBiometricUnlock
                            )
                            Text("Apps protegidas con biometría al abrir:", color = c.tx3, style = MaterialTheme.typography.labelSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    com.browknow.launcher.bridge.AppId.TERMINAL,
                                    com.browknow.launcher.bridge.AppId.DESKTOP,
                                    com.browknow.launcher.bridge.AppId.FILES,
                                    com.browknow.launcher.bridge.AppId.PACKAGES,
                                    com.browknow.launcher.bridge.AppId.ENGINE,
                                    com.browknow.launcher.bridge.AppId.SHIZUKU,
                                    com.browknow.launcher.bridge.AppId.NOTES,
                                    com.browknow.launcher.bridge.AppId.GALLERY,
                                    com.browknow.launcher.bridge.AppId.SETTINGS
                                ).forEach { app ->
                                    val locked = app in state.biometricLockedApps
                                    FilterChip(
                                        selected = locked,
                                        onClick = { onToggleBiometricLockedApp(app) },
                                        label = { Text(app.shortTitle, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = BkCyan)
                                Text("Información y guía de BrowKnow", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusPill("v${BuildConfig.VERSION_NAME}", BkAndroid, compact = true)
                            }
                            Text(
                                "Launcher multipágina con widgets Android reales, escritorio Linux VNC (PulseAudio), proot/chroot 16 KB, Workspaces, QR HTTP, claves SSH biométricas y Centro Privilegiado.",
                                color = c.tx2,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Ayuda rápida: mantén pulsado cualquier botón, chip, pestaña o icono para ver qué hace antes de tocarlo.",
                                color = BkCyan,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "Compilación: API ${android.os.Build.VERSION.SDK_INT} · Destino API 37 · Binarios nativos W^X 16 KB",
                                color = c.tx3,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onOpenOnboarding,
                        modifier = Modifier.fillMaxWidth().testTag("settings_reopen_onboarding")
                    ) { Text("Reabrir guía de bienvenida") }
                }
                item {
                    OutlinedButton(onClick = onResetAll, modifier = Modifier.fillMaxWidth()) { Text("Restablecer configuración") }
                }
            }
            1 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Fondo de pantalla personalizado", color = c.tx, style = MaterialTheme.typography.titleMedium)
                            state.customWallpaperBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Vista previa de fondo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Button(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                                modifier = Modifier.fillMaxWidth().testTag("wallpaper_pick_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Elegir imagen de la galería")
                            }
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onApplyWallpaperToSystem) {
                                    Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Al sistema", maxLines = 1, softWrap = false)
                                }
                                if (state.config.useCustomWallpaper || state.customWallpaperBitmap != null) {
                                    OutlinedButton(onClick = onClearCustomWallpaper) {
                                        Text("Usar preset", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                            Text("Oscurecimiento del fondo (${(state.config.wallpaperDim * 100).toInt()}%)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                            Slider(value = state.config.wallpaperDim, onValueChange = onSetWallpaperDim, valueRange = 0f..0.8f)
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fondos procedurales (5)", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            WallpaperPreset.entries.forEach { w ->
                                FilterChip(
                                    selected = !state.config.useCustomWallpaper && state.config.wallpaper == w,
                                    onClick = { onSetWallpaper(w) },
                                    label = { Text(w.title) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            2 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Estado real del dispositivo", color = c.tx, style = MaterialTheme.typography.titleMedium)
                            val dev = state.realDevice
                            if (dev != null) {
                                Text("${dev.deviceModel} · Android SDK ${dev.sdkInt} · ${dev.abi}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                Text("pageSize: ${dev.pageSize / 1024} KB · su: ${dev.rootSuPath ?: "no"} · Shizuku: ${if (dev.shizukuInstalled) "instalado" else "no"}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                Text("W^X lib*.so extraídas: ${dev.bundledSoLibs.size} (${dev.nativeLibDir})", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onRefreshRealDevice) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Resondear", maxLines = 1, softWrap = false)
                                }
                                Button(onClick = onTryRealRoot, colors = ButtonDefaults.buttonColors(containerColor = BkAmber)) {
                                    Text("Probar su real", maxLines = 1, softWrap = false)
                                }
                            }
                            Button(
                                onClick = onToggleFgs,
                                colors = ButtonDefaults.buttonColors(containerColor = if (state.fgsRunning) BkDebian else BkAndroid),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (state.fgsRunning) "Detener servicio specialUse" else "Iniciar servicio specialUse")
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Permisos del launcher (${state.permissions.count { it.granted }}/${state.permissions.size})", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onRefreshPermissions) { Text("Verificar") }
                    }
                }
                items(state.permissions, key = { it.id }) { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s1,
                        border = BorderStroke(1.dp, (if (p.granted) BkAndroid else BkAmber).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.title, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(if (p.granted) "OK" else "FALTA", if (p.granted) BkAndroid else BkAmber, compact = true)
                                }
                                Text(p.permissionName, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                Text(p.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            }
                            if (p.settingsIntent != null) {
                                OutlinedButton(onClick = {
                                    runCatching { ctx.startActivity(p.settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) {
                                    Text(if (p.granted) "Ver" else "Dar")
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                val rows = ComplianceEngine.evaluate(state.caps.api, state.caps, state.privilege)
                LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Evaluador Android 14 / 15 / 16", color = c.tx, style = MaterialTheme.typography.titleMedium)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                    ApiLevel.entries.forEach { api ->
                                        FilterChip(
                                            selected = state.caps.api == api,
                                            onClick = { onSetApi(api) },
                                            label = { Text("API ${api.code}", maxLines = 1, softWrap = false) },
                                            modifier = Modifier.testTag("compat_api_${api.code}")
                                        )
                                    }
                                }
                                Button(
                                    onClick = onExportCompliance,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent),
                                    modifier = Modifier.fillMaxWidth().testTag("compat_export_json")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Exportar informe JSON")
                                }
                            }
                        }
                    }
                    items(rows, key = { it.id }) { row ->
                        val col = when (row.state) {
                            CheckState.PASS -> BkAndroid
                            CheckState.WARN -> BkAmber
                            CheckState.FAIL -> BkRed
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.s1,
                            border = BorderStroke(1.dp, col.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(row.title, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(row.state.label.uppercase(), col, compact = true)
                                }
                                Text(row.apiNote, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                Text(row.detail, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                                Text("Acción: ${row.actionHint}", color = c.tx3, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            4 -> SystemBarSettingsTab(state = state, onFeedback = onSystemUiFeedback)
            6 -> LauncherExtrasPanel(
                state = state,
                onCreateSmartFolders = onCreateSmartFolders,
                onToast = { msg, kind -> onSystemUiFeedback(msg, kind != "err") }
            )
            7 -> LauncherProPanel(
                onRunInTerminal = onOpenTerminalWithCmd,
                onToast = { msg, kind -> onSystemUiFeedback(msg, kind != "err") }
            )
            8 -> PrivilegedControlTab(
                state = state,
                onFeedback = onSystemUiFeedback
            )
            else -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Widgets de pantalla de inicio", color = c.tx, style = MaterialTheme.typography.titleMedium)
                            Text("Activos: ${state.widgets.count { it.enabled }} / ${state.widgets.size}. Puedes activarlos, reordenarlos y alternar ancho completo (1/1) o mitad (1/2).", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onOpenWidgetConfig, modifier = Modifier.fillMaxWidth()) {
                                Text("Abrir configurador de widgets")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(label: String, checked: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val c = LocalBrowKnowColors.current
    ActionTooltipBox(
        label = label,
        customTooltip = "Activa o desactiva la opción: $label.",
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
fun ShizukuApp(
    state: LauncherUiState,
    onInstall: () -> Unit,
    onStart: (ShizukuMode) -> Unit,
    onBind: () -> Unit,
    onUnbind: () -> Unit,
    onStop: () -> Unit,
    onOpenShizukuApp: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val caps = state.caps
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shizuku Service", color = c.tx, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (caps.shizukuBound) "VINCULADO" else if (caps.shizukuRunning) "ACTIVO" else "DETENIDO",
                            color = BkShizuku,
                            compact = true
                        )
                    }
                    Text("moe.shizuku.privileged.api · API ${caps.shizukuApi} · instalado=${caps.shizukuInstalled}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Text("Modo: ${caps.shizukuMode.label} · uid efectivo: ${state.privilege.uid}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    if (caps.shizukuInstalled) {
                        OutlinedButton(onClick = onOpenShizukuApp, modifier = Modifier.fillMaxWidth()) {
                            Text("Abrir app Shizuku del dispositivo")
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Acciones del servicio", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    if (!caps.shizukuInstalled) {
                        Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) { Text("Instalar / verificar Shizuku") }
                    }
                    Button(
                        onClick = { onStart(ShizukuMode.ADB) },
                        colors = ButtonDefaults.buttonColors(containerColor = BkShizuku),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Iniciar por ADB inalámbrico (uid 2000)") }
                    OutlinedButton(
                        onClick = { onStart(ShizukuMode.ROOT) },
                        enabled = caps.rootPresent,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Iniciar con root (uid 0)") }
                    Button(
                        onClick = onBind,
                        enabled = caps.shizukuRunning && !caps.shizukuBound,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Solicitar permiso a BrowKnow") }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onUnbind, enabled = caps.shizukuBound) { Text("Revocar", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = onStop, enabled = caps.shizukuRunning) { Text("Detener", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
    }
}
