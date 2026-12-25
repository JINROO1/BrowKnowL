package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.HomeWidgetConfig
import com.browknow.launcher.bridge.HomeWidgetType
import com.browknow.launcher.design.CoreGauge
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun ConfiguredWidgetFeed(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = LocalAdaptiveMetrics.current
    val active = state.widgets.filter { it.enabled }

    // Pair consecutive half-width widgets into 2-column rows
    val rows = mutableListOf<List<HomeWidgetConfig>>()
    var i = 0
    while (i < active.size) {
        val w = active[i]
        if (w.halfWidth && i + 1 < active.size && active[i + 1].halfWidth) {
            rows.add(listOf(w, active[i + 1]))
            i += 2
        } else {
            rows.add(listOf(w))
            i++
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(m.gap)) {
        rows.forEach { row ->
            if (row.size == 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(m.gap), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { cfg ->
                        RenderHomeWidget(
                            type = cfg.type,
                            state = state,
                            onOpenApp = onOpenApp,
                            onOpenPalette = onOpenPalette,
                            onToggleEngineRunning = onToggleEngineRunning,
                            onToggleRadio = onToggleRadio,
                            onOpenWallpaperSettings = onOpenWallpaperSettings,
                            onOpenPermissions = onOpenPermissions,
                            onLock = onLock,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                RenderHomeWidget(
                    type = row[0].type,
                    state = state,
                    onOpenApp = onOpenApp,
                    onOpenPalette = onOpenPalette,
                    onToggleEngineRunning = onToggleEngineRunning,
                    onToggleRadio = onToggleRadio,
                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                    onOpenPermissions = onOpenPermissions,
                    onLock = onLock,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RenderHomeWidget(
    type: HomeWidgetType,
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    when (type) {
        HomeWidgetType.CLOCK_SEARCH -> {
            GlassCard(modifier = modifier, cornerRadius = m.cornerRadius) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.clockTime,
                                color = c.tx,
                                style = if (m.ultraCompact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium
                            )
                            Text(
                                text = "${state.clockDate} · ${state.realDevice?.deviceModel ?: state.caps.api.androidName}",
                                color = c.tx2,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onLock, modifier = Modifier.testTag("home_lock_button")) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Bloquear", tint = c.tx2, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s2.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPalette).testTag("home_search_bar")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, contentDescription = "Buscar", tint = c.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar apps, paquetes o comandos...", color = c.tx3, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            StatusPill("⌘K", c.tx2, compact = true)
                        }
                    }
                }
            }
        }
        HomeWidgetType.CORE_ENGINE -> {
            val priv = state.privilege
            val cpuAvg = state.telemetryHistory.lastOrNull()?.cpuCores?.average()?.toInt() ?: 18
            GlassCard(
                modifier = modifier.clickable { onOpenApp(AppId.ENGINE) }.testTag("widget_core_status"),
                cornerRadius = m.cornerRadius,
                solid = true
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoreGauge(priv, state.engine, state.config.animationsEnabled, sizeDp = if (m.ultraCompact) 84.dp else 100.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Debian 13 · ${priv.engineLabel.text}", color = c.tx, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(priv.tier.label, color = if (priv.uid == 0) BkAmber else if (priv.uid == 2000) BkShizuku else c.tx2, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("CPU $cpuAvg%", BkAndroid, compact = true)
                            StatusPill(if (state.engineRunning) "ACTIVO" else "STOP", if (state.engineRunning) BkCyan else BkDebian, compact = true)
                        }
                        if (priv.blockReason != null && state.engine == Engine.PROOT) {
                            Text(priv.blockReason, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onToggleEngineRunning, modifier = Modifier.testTag("widget_engine_toggle")) {
                        Icon(if (state.engineRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Iniciar o detener Debian", tint = if (state.engineRunning) BkDebian else BkAndroid)
                    }
                }
            }
        }
        HomeWidgetType.STORAGE -> {
            val total = state.totalStorageGb.let { if (it.isFinite()) it.coerceAtLeast(1f) else 32f }
            val used = state.usedStorageGb.let { if (it.isFinite()) it.coerceIn(0f, total) else 0f }
            val storageFrac = (used / total).let { if (it.isFinite()) it.coerceIn(0.05f, 1f) else 0.05f }
            GlassCard(modifier = modifier.clickable { onOpenApp(AppId.SESSION) }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = BkDebian, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.realDevice != null) "Almacén real" else "Rootfs", color = c.tx2, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    Text("${"%.1f".format(used)} / ${"%.0f".format(total)} GB", color = c.tx, style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFontFamily)
                    LinearProgressIndicator(progress = { storageFrac }, color = BkDebian, trackColor = c.line, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                }
            }
        }
        HomeWidgetType.BRIDGE_API -> {
            val real = state.realDevice
            GlassCard(modifier = modifier.clickable { onOpenApp(AppId.SETTINGS) }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("API ${real?.sdkInt ?: state.caps.api.code}", color = c.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("W^X: ${real?.bundledSoLibs?.size ?: 0} lib*.so", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text("${state.caps.pageSize / 1024} KB · ${if (state.caps.selinux.label == "enforcing") "SELinux ON" else state.caps.selinux.label}", color = BkAndroid, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        HomeWidgetType.QUICK_TOGGLES -> {
            GlassCard(modifier = modifier, cornerRadius = 18.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WidgetMiniToggle("Wi-Fi", Icons.Rounded.Wifi, state.phone.wifi) { onToggleRadio("wifi", !state.phone.wifi) }
                    WidgetMiniToggle("BT", Icons.Rounded.Bluetooth, state.phone.bt) { onToggleRadio("bt", !state.phone.bt) }
                    WidgetMiniToggle("Linterna", Icons.Rounded.FlashlightOn, state.phone.torch) { onToggleRadio("torch", !state.phone.torch) }
                    WidgetMiniToggle("DND", Icons.Rounded.DoNotDisturbOn, state.phone.dnd) { onToggleRadio("dnd", !state.phone.dnd) }
                }
            }
        }
        HomeWidgetType.BATTERY_RAM -> {
            val real = state.realDevice
            val ramTot = (real?.ramTotalMb ?: 8192f).let { if (it.isFinite()) it.coerceAtLeast(1f) else 8192f }
            val ramUsed = (real?.ramUsedMb ?: 3200f).let { if (it.isFinite()) it.coerceIn(0f, ramTot) else 3200f }
            val ramFrac = (ramUsed / ramTot).let { if (it.isFinite()) it.coerceIn(0.05f, 1f) else 0.4f }
            GlassCard(modifier = modifier.clickable { onOpenApp(AppId.MONITOR) }, cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(if (state.phone.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Battery5Bar, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Batería ${state.phone.batteryLevel}% · RAM ${"%.1f".format(ramUsed / 1024f)}/${"%.1f".format(ramTot / 1024f)} GB", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(progress = { ramFrac }, color = BkCyan, trackColor = c.line, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                    }
                }
            }
        }
        HomeWidgetType.REAL_NOTIFS -> {
            GlassCard(modifier = modifier.clickable { if (!state.notifListenerConnected) onOpenPermissions() }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                        Text("Avisos reales (${state.realNotifications.size})", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    }
                    if (!state.notifListenerConnected) {
                        Text("Activa el permiso NotificationListener en Ajustes → Permisos.", color = BkAmber, style = MaterialTheme.typography.bodySmall)
                    } else if (state.realNotifications.isEmpty()) {
                        Text("Sin notificaciones activas en el teléfono.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.realNotifications.take(3).forEach { n ->
                            Text("${n.title}: ${n.text}", color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        HomeWidgetType.WALLPAPER_CARD -> {
            GlassCard(modifier = modifier.clickable(onClick = onOpenWallpaperSettings), cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fondo de pantalla", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Text(if (state.config.useCustomWallpaper) "Imagen personalizada activa" else "Preset: ${state.config.wallpaper.title}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill("CAMBIAR", c.accent, compact = true)
                }
            }
        }
    }
}

@Composable
private fun WidgetMiniToggle(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    val c = LocalBrowKnowColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) c.accent else c.tx2, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = if (active) c.tx else c.tx3, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun WidgetConfiguratorOverlay(
    widgets: List<HomeWidgetConfig>,
    onToggleEnabled: (String, Boolean) -> Unit,
    onToggleSpan: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .clickable(enabled = false) {}
                .testTag("widget_config_sheet"),
            cornerRadius = 26.dp,
            solid = true
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Configurar widgets", color = c.tx, style = MaterialTheme.typography.titleLarge)
                        Text("Activa, ordena o cambia el ancho (Completo / Mitad)", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.tx) }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(widgets, key = { _, it -> it.id }) { idx, w ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = c.s2,
                            border = BorderStroke(1.dp, if (w.enabled) c.accent.copy(alpha = 0.45f) else c.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.type.title, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                    Text(w.type.description, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = c.s3,
                                    modifier = Modifier.clickable { onToggleSpan(w.id) }.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(if (w.halfWidth) "1/2" else "1/1", color = c.accent, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onMove(w.id, -1) }, enabled = idx > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = if (idx > 0) c.tx else c.tx3, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onMove(w.id, 1) }, enabled = idx < widgets.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = if (idx < widgets.lastIndex) c.tx else c.tx3, modifier = Modifier.size(16.dp))
                                }
                                Switch(checked = w.enabled, onCheckedChange = { onToggleEnabled(w.id, it) })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restablecer")
                    }
                    Button(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Listo") }
                }
            }
        }
    }
}
