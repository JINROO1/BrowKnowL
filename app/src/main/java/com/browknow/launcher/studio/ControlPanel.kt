package com.browknow.launcher.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shuffle
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.ApiLevel
import com.browknow.launcher.bridge.AspectPreviewPreset
import com.browknow.launcher.bridge.DeviceCaps
import com.browknow.launcher.bridge.LauncherConfig
import com.browknow.launcher.bridge.SelinuxMode
import com.browknow.launcher.bridge.UserNsProbe
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun StudioControlPanel(
    state: LauncherUiState,
    onClose: () -> Unit,
    onUpdateCaps: ((DeviceCaps) -> DeviceCaps) -> Unit,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onExportJson: () -> Unit,
    onRandomize: () -> Unit,
    onReset: () -> Unit,
    onLock: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val caps = state.caps
    val cfg = state.config

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(onClick = onClose)
    ) {
        GlassCard(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .width((m.widthDp * 0.88f).coerceIn(290f, 380f).dp)
                .clickable(enabled = false) {}
                .testTag("studio_control_panel"),
            cornerRadius = 24.dp,
            solid = true
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Estudio BrowKnow", color = c.tx, style = MaterialTheme.typography.titleLarge)
                        Text("${m.widthDp.toInt()}×${m.heightDp.toInt()} dp · ${m.sizeClass.name} · ${m.posture.name} · cols=${m.cols}", color = c.accent, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("studio_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar estudio", tint = c.tx)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = c.s2, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Versión Android simulada", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ApiLevel.entries.forEach { api ->
                                        FilterChip(selected = caps.api == api, onClick = { onUpdateCaps { it.copy(api = api) } }, label = { Text("${api.code}", maxLines = 1, softWrap = false) })
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = c.s2, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Entorno de privilegios y kernel", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                StudioSwitch("Root presente (su)", caps.rootPresent) { v -> onUpdateCaps { it.copy(rootPresent = v, rootGranted = if (!v) false else it.rootGranted) } }
                                StudioSwitch("Shizuku instalado", caps.shizukuInstalled) { v -> onUpdateCaps { it.copy(shizukuInstalled = v, shizukuRunning = if (!v) false else it.shizukuRunning, shizukuBound = if (!v) false else it.shizukuBound) } }
                                StudioSwitch("Kernel userns (experimental)", caps.userns) { v -> onUpdateCaps { it.copy(userns = v, usernsProbe = if (v) UserNsProbe.PRESENT else UserNsProbe.ABSENT) } }
                                StudioSwitch("SELinux enforcing", caps.selinux == SelinuxMode.ENFORCING) { v -> onUpdateCaps { it.copy(selinux = if (v) SelinuxMode.ENFORCING else SelinuxMode.PERMISSIVE) } }
                                StudioSwitch("execFromDataAllowed (W^X)", caps.execFromDataAllowed) { v -> onUpdateCaps { it.copy(execFromDataAllowed = v) } }
                                StudioSwitch("Páginas de 16 KB", caps.pageSize == 16384) { v -> onUpdateCaps { it.copy(pageSize = if (v) 16384 else 4096) } }
                                StudioSwitch("Libs .so alineadas 16 KB", caps.libsAligned16k) { v -> onUpdateCaps { it.copy(libsAligned16k = v) } }
                                StudioSwitch("Advanced Protection (API 36)", caps.advancedProtection) { v -> onUpdateCaps { it.copy(advancedProtection = v) } }
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = c.s2, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Vista previa (relación de aspecto)", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AspectPreviewPreset.entries.filter { it != AspectPreviewPreset.FREE }.forEach { preset ->
                                        FilterChip(
                                            selected = cfg.previewPreset == preset,
                                            onClick = { onUpdateConfig { it.copy(previewPreset = preset) } },
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = c.s2, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Aspecto y accesibilidad", color = c.tx, style = MaterialTheme.typography.titleSmall)
                                StudioSwitch("Tema oscuro petróleo", cfg.darkTheme) { v -> onUpdateConfig { it.copy(darkTheme = v) } }
                                StudioSwitch("Densidad compacta", cfg.compactDensity) { v -> onUpdateConfig { it.copy(compactDensity = v) } }
                                StudioSwitch("Partículas del fondo", cfg.particlesEnabled) { v -> onUpdateConfig { it.copy(particlesEnabled = v) } }
                                StudioSwitch("Animaciones", cfg.animationsEnabled) { v -> onUpdateConfig { it.copy(animationsEnabled = v) } }
                                StudioSwitch("Sonido", cfg.soundEnabled) { v -> onUpdateConfig { it.copy(soundEnabled = v) } }
                                StudioSwitch("Vibración háptica", cfg.hapticsEnabled) { v -> onUpdateConfig { it.copy(hapticsEnabled = v) } }
                                StudioSwitch("Navegación 3 botones", cfg.navThreeButtons) { v -> onUpdateConfig { it.copy(navThreeButtons = v) } }
                                Text("Tamaño de icono (${(cfg.iconScale * 100).toInt()}%)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                                Slider(value = cfg.iconScale, onValueChange = { v -> onUpdateConfig { it.copy(iconScale = v) } }, valueRange = 0.85f..1.20f)
                                Text("Fondo", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WallpaperPreset.entries.forEach { w ->
                                        FilterChip(selected = cfg.wallpaper == w, onClick = { onUpdateConfig { it.copy(wallpaper = w) } }, label = { Text(w.title) })
                                    }
                                }
                                Text("Acento", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AccentPreset.entries.forEach { a ->
                                        FilterChip(selected = cfg.accent == a, onClick = { onUpdateConfig { it.copy(accent = a) } }, label = { Text(a.title) })
                                    }
                                }
                            }
                        }
                    }
                    item {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onRandomize) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aleatorio", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onLock) {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bloquear", maxLines = 1, softWrap = false)
                            }
                        }
                        Button(onClick = onExportJson, colors = ButtonDefaults.buttonColors(containerColor = BkAndroid), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text("Exportar informe compatibilidad")
                        }
                        OutlinedButton(onClick = onReset, colors = ButtonDefaults.outlinedButtonColors(contentColor = BkAmber), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Text("Restablecer todo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalBrowKnowColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = c.tx2, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
