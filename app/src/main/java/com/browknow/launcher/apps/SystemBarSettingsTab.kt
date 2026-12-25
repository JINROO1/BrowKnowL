package com.browknow.launcher.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.RroModuleInstaller
import com.browknow.launcher.platform.SystemUiTuner
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemBarSettingsTab(
    state: LauncherUiState,
    onFeedback: (String, Boolean) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val rootGranted = state.caps.rootPresent && state.caps.rootGranted
    val hasWriteSecure = SystemUiTuner.hasWriteSecureSettings(ctx)
    val canEditSecure = rootGranted || hasWriteSecure
    val adbCmd = remember { SystemUiTuner.adbGrantCommand(ctx) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val (ok, msg) = RroModuleInstaller.exportModuleToUri(ctx, uri)
            onFeedback(msg, ok)
        }
    }

    var currentTiles by remember(rootGranted) { mutableStateOf(SystemUiTuner.readCurrentQsTiles(ctx, rootGranted)) }
    var hiddenIcons by remember(rootGranted) { mutableStateOf(SystemUiTuner.readIconBlacklist(ctx, rootGranted)) }
    var showBatteryPct by remember { mutableStateOf(true) }
    var showTouches by remember { mutableStateOf(false) }
    var blursEnabled by remember { mutableStateOf(true) }
    var monetStyle by remember { mutableStateOf("TONAL_SPOT") }
    val rootMgr = remember(rootGranted) { RroModuleInstaller.detectRootManager(rootGranted) }
    var moduleInstalled by remember(rootGranted) { mutableStateOf(RroModuleInstaller.isModuleInstalled(rootGranted)) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Barra superior y visual (Sistema)", color = c.tx, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (canEditSecure) "ACTIVO" else "LECTURA",
                            color = if (canEditSecure) BkAndroid else BkAmber,
                            compact = true
                        )
                    }
                    Text(
                        "Método: ${SystemUiTuner.capabilityLabel(ctx, rootGranted)}",
                        color = if (canEditSecure) BkAndroid else BkAmber,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        "Edita realmente los tiles de Wi-Fi/Bluetooth/Avión (sysui_qs_tiles), iconos de la barra de estado (icon_blacklist), animaciones, modo noche y densidad DPI. Los colores o blur internos de SystemUI en Android 12–16 requieren un overlay RRO o LSPosed.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!canEditSecure) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.s1,
                            border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                adbCmd,
                                color = BkCyan,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(adbCmd))
                                onFeedback("Comando ADB copiado al portapapeles.", true)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("qs_copy_adb_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar comando ADB (sin root)")
                        }
                    }
                }
            }
        }

        // Bundled real Magisk/KernelSU/APatch SystemUI RRO module card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = BkShizuku)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Módulo RRO SystemUI (assets)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (moduleInstalled) "INSTALADO" else "INCLUIDO",
                            color = if (moduleInstalled) BkAndroid else BkShizuku,
                            compact = true
                        )
                    }
                    Text(
                        "browknow-systemui-rro.zip · Gestor: ${rootMgr.label}. Overlay RRO firmado (target: com.android.systemui, Android 12–16) + script service.sh para persistir Monet, blur y tiles al reiniciar.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                val (ok, msg) = RroModuleInstaller.installModule(ctx, rootGranted)
                                if (ok) moduleInstalled = true
                                onFeedback(msg, ok)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BkShizuku, contentColor = BkInk),
                            modifier = Modifier.testTag("rro_install_btn")
                        ) { Text("Instalar (Root)", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = { exportLauncher.launch(RroModuleInstaller.MODULE_FILENAME) },
                            modifier = Modifier.testTag("rro_export_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar ZIP", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Material You (Monet) palette card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Color Material You (Monet · Sistema)", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("TONAL_SPOT" to "Tonal", "VIBRANT" to "Vibrante", "EXPRESSIVE" to "Expresivo", "RAINBOW" to "Arcoíris").forEach { (st, lbl) ->
                            FilterChip(selected = monetStyle == st, onClick = { monetStyle = st }, label = { Text(lbl) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SystemUiTuner.monetSwatches.forEach { (label, hex) ->
                            val col = Color(android.graphics.Color.parseColor("#$hex"))
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val (ok, msg) = SystemUiTuner.applyMonetPalette(ctx, hex, monetStyle, rootGranted)
                                    onFeedback(msg, ok)
                                },
                                leadingIcon = { Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(col)) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Desenfoque global de ventanas (blur)", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = blursEnabled, onCheckedChange = {
                            blursEnabled = it
                            val (ok, msg) = SystemUiTuner.setWindowBlursEnabled(ctx, it, rootGranted)
                            onFeedback(msg, ok)
                        })
                    }
                    OutlinedButton(
                        onClick = {
                            val (ok, msg) = SystemUiTuner.resetMonetPalette(ctx, rootGranted)
                            onFeedback(msg, ok)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restaurar paleta Monet") }
                }
            }
        }

        // Quick Settings bar presets
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Panel de acceso rápido (Quick Settings)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                currentTiles = SystemUiTuner.readCurrentQsTiles(ctx, rootGranted)
                                onFeedback("Tiles actuales leídos.", true)
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Leer tiles")
                        }
                    }
                    Text("Actual: $currentTiles", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    SystemUiTuner.qsPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.s1,
                            border = BorderStroke(1.dp, c.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(preset.title, color = c.tx, style = MaterialTheme.typography.titleSmall)
                                Text(preset.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        val (ok, msg) = SystemUiTuner.applyQsTiles(ctx, preset.tilesCsv, rootGranted)
                                        if (ok) currentTiles = preset.tilesCsv
                                        onFeedback(msg, ok)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                                    modifier = Modifier.fillMaxWidth().testTag("qs_preset_${preset.id}")
                                ) { Text("Aplicar ${preset.title}") }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val (ok, msg) = SystemUiTuner.resetQsTiles(ctx, rootGranted)
                            if (ok) currentTiles = SystemUiTuner.readCurrentQsTiles(ctx, rootGranted)
                            onFeedback(msg, ok)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restaurar tiles por defecto")
                    }
                }
            }
        }

        // Status bar icons blacklist
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Iconos visibles en la barra superior", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    Text("Desmarca los iconos que quieras ocultar en icon_blacklist:", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SystemUiTuner.statusIcons.forEach { ic ->
                            val visible = ic.key !in hiddenIcons
                            FilterChip(
                                selected = visible,
                                onClick = {
                                    hiddenIcons = if (visible) hiddenIcons + ic.key else hiddenIcons - ic.key
                                },
                                label = { Text(ic.label) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val (ok, msg) = SystemUiTuner.applyIconBlacklist(ctx, hiddenIcons, rootGranted)
                            onFeedback(msg, ok)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BkCyan, contentColor = BkInk),
                        modifier = Modifier.fillMaxWidth().testTag("qs_apply_icons")
                    ) { Text("Aplicar iconos de barra de estado") }
                }
            }
        }

        // Device visual tweaks
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Características visuales del dispositivo", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Mostrar % de batería en barra", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = showBatteryPct, onCheckedChange = {
                            showBatteryPct = it
                            val (ok, msg) = SystemUiTuner.setBatteryPercent(ctx, it, rootGranted)
                            onFeedback(msg, ok)
                        })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Mostrar toques en pantalla", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = showTouches, onCheckedChange = {
                            showTouches = it
                            val (ok, msg) = SystemUiTuner.setShowTouches(ctx, it, rootGranted)
                            onFeedback(msg, ok)
                        })
                    }
                    Text("Escala de animaciones", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0f to "0x", 0.5f to "0.5x", 1f to "1x").forEach { (sc, lbl) ->
                            OutlinedButton(
                                onClick = {
                                    val (ok, msg) = SystemUiTuner.setAnimationScale(ctx, sc, rootGranted)
                                    onFeedback(msg, ok)
                                }
                            ) { Text(lbl, maxLines = 1, softWrap = false) }
                        }
                    }
                    Text("Modo noche del sistema (requiere Root)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("yes" to "Oscuro", "no" to "Claro", "auto" to "Auto").forEach { (m, lbl) ->
                            OutlinedButton(
                                onClick = {
                                    val (ok, msg) = SystemUiTuner.setNightMode(m, rootGranted)
                                    onFeedback(msg, ok)
                                }
                            ) { Text(lbl, maxLines = 1, softWrap = false) }
                        }
                    }
                    Text("Densidad de pantalla / DPI (requiere Root)", color = c.tx2, style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(360 to "360", 400 to "400", 440 to "440", null to "Reset").forEach { (dpi, lbl) ->
                            OutlinedButton(
                                onClick = {
                                    val (ok, msg) = SystemUiTuner.setDisplayDensity(dpi, rootGranted)
                                    onFeedback(msg, ok)
                                }
                            ) { Text(lbl, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }
    }
}
