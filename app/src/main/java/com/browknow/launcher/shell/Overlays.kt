package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import com.browknow.launcher.design.longPressInfoCard
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.design.appIconGradient
import com.browknow.launcher.design.appIconVector
import com.browknow.launcher.layout.BkPosture
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun QuickSettingsShade(
    state: LauncherUiState,
    onClose: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onBrightness: (Float) -> Unit,
    onVolume: (Float) -> Unit,
    onRotateCycle: () -> Unit,
    onScreenshot: () -> Unit,
    onOpenEngine: () -> Unit,
    onDismissNotif: (String) -> Unit,
    onClearNotifs: () -> Unit,
    onOpenDesktop: () -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onOpenProPanel: () -> Unit = {},
    linuxAudioEnabled: Boolean = false,
    onToggleLinuxAudio: () -> Unit = {},
    httpServerRunning: Boolean = false,
    httpServerUrl: String? = null,
    onToggleHttpServer: () -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val isSidePanel = m.widgetColumn || m.posture != BkPosture.PORTRAIT

    val tiles = listOf(
        Triple("wifi", "Wi-Fi", Icons.Rounded.Wifi to state.phone.wifi),
        Triple("data", "Datos", Icons.Rounded.SignalCellularAlt to state.phone.data),
        Triple("bt", "Bluetooth", Icons.Rounded.Bluetooth to state.phone.bt),
        Triple("airplane", "Avión", Icons.Rounded.AirplanemodeActive to state.phone.airplane),
        Triple("hotspot", "Hotspot", Icons.Rounded.WifiTethering to state.phone.hotspot),
        Triple("dnd", "No mol.", Icons.Rounded.DoNotDisturbOn to state.phone.dnd),
        Triple("torch", "Linterna", Icons.Rounded.FlashlightOn to state.phone.torch),
        Triple("location", "Ubicación", Icons.Rounded.LocationOn to state.phone.location),
        Triple("saver", "Ahorro", Icons.Rounded.BatterySaver to state.phone.saver)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClose)
    ) {
        GlassCard(
            modifier = Modifier
                .align(if (isSidePanel) Alignment.CenterEnd else Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .then(
                    if (isSidePanel) Modifier.fillMaxHeight().width((m.widthDp * 0.42f).coerceIn(290f, 420f).dp)
                    else Modifier.fillMaxWidth().padding(m.pad)
                )
                .clickable(enabled = false) {}
                .testTag("quick_settings_shade"),
            cornerRadius = 26.dp,
            solid = true
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Panel rápido", color = c.tx, style = MaterialTheme.typography.titleLarge)
                            Text("API ${state.caps.api.code} · ${state.privilege.tier.label}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("shade_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.tx)
                        }
                    }
                }
                item {
                    val cols = if (m.ultraCompact) 2 else 3
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tiles.chunked(cols).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { (key, label, pair) ->
                                    QuickTile(
                                        label = label,
                                        icon = pair.first,
                                        active = pair.second,
                                        onClick = { onToggle(key, !pair.second) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickTile("Giro: ${state.phone.rotationMode}", Icons.Rounded.ScreenRotation, state.phone.rotationMode != "auto", onRotateCycle, Modifier.weight(1f))
                            QuickTile("Captura", Icons.Rounded.Screenshot, false, onScreenshot, Modifier.weight(1f))
                            QuickTile("Motor", Icons.Rounded.Memory, state.engineRunning, onOpenEngine, Modifier.weight(1f))
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.s3.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth().testTag("shade_linux_controls")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Linux y Servicios", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (httpServerUrl != null) {
                                    StatusPill("HTTP ON", BkAndroid, compact = true)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickTile(
                                    label = "Escritorio",
                                    icon = Icons.Rounded.DesktopWindows,
                                    active = state.activeApp == AppId.DESKTOP,
                                    onClick = onOpenDesktop,
                                    modifier = Modifier.weight(1f).testTag("shade_linux_desktop")
                                )
                                QuickTile(
                                    label = "Terminal",
                                    icon = Icons.Rounded.Terminal,
                                    active = state.activeApp == AppId.TERMINAL,
                                    onClick = onOpenTerminal,
                                    modifier = Modifier.weight(1f).testTag("shade_linux_terminal")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickTile(
                                    label = if (linuxAudioEnabled) "Audio ON" else "Audio OFF",
                                    icon = Icons.Rounded.VolumeUp,
                                    active = linuxAudioEnabled,
                                    onClick = onToggleLinuxAudio,
                                    modifier = Modifier.weight(1f).testTag("shade_linux_audio")
                                )
                                QuickTile(
                                    label = if (httpServerRunning) "HTTP ON" else "HTTP Wi-Fi",
                                    icon = Icons.Rounded.Share,
                                    active = httpServerRunning,
                                    onClick = onToggleHttpServer,
                                    modifier = Modifier.weight(1f).testTag("shade_linux_http")
                                )
                                QuickTile(
                                    label = "Pro / Red",
                                    icon = Icons.Rounded.Tune,
                                    active = false,
                                    onClick = onOpenProPanel,
                                    modifier = Modifier.weight(1f).testTag("shade_linux_pro")
                                )
                            }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, tint = BkAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Brillo ${(state.phone.brightness * 100).toInt()}%", color = c.tx2, style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(value = state.phone.brightness, onValueChange = onBrightness, valueRange = 0.05f..1f)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = BkCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Volumen ${(state.phone.volume * 100).toInt()}%", color = c.tx2, style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(value = state.phone.volume, onValueChange = onVolume, valueRange = 0f..1f)
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.s3.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenEngine)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = BkShizuku)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${state.privilege.engineLabel.text} · uid ${state.privilege.uid}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                Text(state.privilege.blockReason ?: "Privilegios listos", color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill("VER", c.accent, compact = true)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Avisos (${state.notifications.size + state.realNotifications.size})", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (state.notifications.isNotEmpty()) {
                            TextButton(onClick = onClearNotifs) { Text("Limpiar") }
                        }
                    }
                }
                if (state.realNotifications.isNotEmpty()) {
                    items(state.realNotifications, key = { it.key }) { rn ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BkAndroid.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, BkAndroid.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${rn.title} · ${rn.timeLabel}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                Text(rn.text, color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (state.notifications.isEmpty() && state.realNotifications.isEmpty()) {
                    item { Text("Sin avisos pendientes.", color = c.tx3, style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(state.notifications, key = { it.id }) { n ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.s2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${n.title} · ${n.timeLabel}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                    Text(n.body, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onDismissNotif(n.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Descartar aviso", tint = c.tx3, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) c.accent.copy(alpha = 0.22f) else c.s2,
        border = BorderStroke(1.dp, if (active) c.accent.copy(alpha = 0.6f) else c.line),
        modifier = modifier
            .height(58.dp)
            .longPressInfoCard(label = label)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) c.accent else c.tx2, modifier = Modifier.size(18.dp))
            Text(label, color = if (active) c.tx else c.tx2, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun RecentsOverlay(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onSplitApp: (AppId) -> Unit,
    onLaunchDeviceApp: (String) -> Unit,
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ink.copy(alpha = 0.88f))
            .clickable(onClick = onClose)
            .testTag("recents_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(m.pad)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Multitarea", color = c.tx, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (state.realRecentApps.isNotEmpty()) "UsageStatsManager real (${state.realRecentApps.size}) + ventanas BrowKnow"
                        else "Ventanas BrowKnow · concede Uso en Ajustes → Permisos para apps reales",
                        color = c.tx3,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.tx) }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val cols = if (m.widgetColumn) 3 else if (m.ultraCompact) 1 else 2
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.realRecentApps.isNotEmpty()) {
                    item {
                        Text("Apps recientes del dispositivo", color = BkAndroid, style = MaterialTheme.typography.titleSmall)
                    }
                    items(state.realRecentApps.chunked(cols)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { app ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = c.s2,
                                    border = BorderStroke(1.dp, BkAndroid.copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f).clickable { onLaunchDeviceApp(app.packageName) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.label, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(app.packageName, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Ventanas internas BrowKnow", color = c.tx2, style = MaterialTheme.typography.titleSmall)
                    }
                }
                items(state.recentApps.chunked(cols)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = c.s2,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.weight(1f).clickable { onOpenApp(app) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(appIconGradient(app))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(appIconVector(app), contentDescription = app.title, tint = Color.White, modifier = Modifier.size(34.dp))
                                    }
                                    Text(app.title, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    OutlinedButton(onClick = { onSplitApp(app) }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.Splitscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Dividir")
                                    }
                                }
                            }
                        }
                        repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun LockScreenOverlay(
    state: LauncherUiState,
    onUnlock: () -> Unit,
    onBiometricUnlock: (() -> Unit)? = null
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val swipeTrigger = { if (state.biometricUnlockEnabled && onBiometricUnlock != null) onBiometricUnlock() else onUnlock() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .pointerInput(state.biometricUnlockEnabled) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onDragEnd = { if (dy < -80f) swipeTrigger() },
                    onVerticalDrag = { _, drag -> dy += drag }
                )
            }
            .testTag("lock_screen")
    ) {
        if (m.posture == BkPosture.LANDSCAPE) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.clockTime, color = Color.White, style = MaterialTheme.typography.displayLarge)
                    Text("${state.clockDate} · ${state.privilege.engineLabel.text}", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusPill("${state.notifications.size + state.realNotifications.size} avisos", c.accent)
                    if (state.biometricUnlockEnabled && onBiometricUnlock != null) {
                        Button(onClick = onBiometricUnlock, modifier = Modifier.testTag("unlock_biometric_button")) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Biometría", maxLines = 1, softWrap = false)
                        }
                    } else {
                        Button(onClick = onUnlock, modifier = Modifier.testTag("unlock_button")) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Desbloquear", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val dev = state.realDevice
                    StatusPill(
                        text = if (dev != null) "REAL · SDK ${dev.sdkInt} · ${dev.abi}" else "API ${state.caps.api.code}",
                        color = if (dev != null) BkAndroid else BkAmber,
                        compact = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(state.clockTime, color = Color.White, style = MaterialTheme.typography.displayLarge)
                    Text(state.clockDate, color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.titleMedium)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    state.notifications.take(2).forEach { n ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(n.title, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                Text(n.body, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (state.biometricUnlockEnabled && onBiometricUnlock != null) {
                        Button(
                            onClick = onBiometricUnlock,
                            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_biometric_button")
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Desbloquear con biometría")
                        }
                    } else {
                        Button(
                            onClick = onUnlock,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Desliza o toca para desbloquear")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplitDivider(
    isVerticalSplit: Boolean,
    onDragDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    Box(
        modifier = modifier
            .then(if (isVerticalSplit) Modifier.fillMaxWidth().height(18.dp) else Modifier.fillMaxHeight().width(18.dp))
            .background(c.s0)
            .pointerInput(isVerticalSplit) {
                if (isVerticalSplit) {
                    detectVerticalDragGestures { _, drag -> onDragDelta(drag) }
                } else {
                    detectHorizontalDragGestures { _, drag -> onDragDelta(drag) }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(if (isVerticalSplit) Modifier.width(44.dp).height(4.dp) else Modifier.height(44.dp).width(4.dp))
                .clip(CircleShape)
                .background(c.accent.copy(alpha = 0.7f))
        )
    }
}
