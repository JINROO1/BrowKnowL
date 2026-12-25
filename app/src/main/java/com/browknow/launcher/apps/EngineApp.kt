package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Tab
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TabRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.CapStatus
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.EnginePhase
import com.browknow.launcher.bridge.SeedData
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.design.CoreGauge
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.layout.LocalAdaptiveMetrics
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
fun EngineApp(
    state: LauncherUiState,
    onSelectTab: (Int) -> Unit,
    onMigrate: (Engine) -> Unit,
    onRequestRoot: () -> Unit,
    onRevokeRoot: () -> Unit,
    onShizukuInstall: () -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onShizukuUnbind: () -> Unit,
    onShizukuStop: () -> Unit,
    onRunProbe: (String) -> Unit,
    onRunAllProbes: () -> Unit,
    onTestProot: () -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val tabs = listOf("Motor", "Privilegios", "Matriz", "Sondas")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = state.engineTab,
            containerColor = c.s1,
            contentColor = c.accent
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = state.engineTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }
        when (state.engineTab) {
            0 -> EngineMotorTab(state, onMigrate, onShizukuStart, onShizukuBind, onRequestRoot, onTestProot)
            1 -> EnginePrivilegesTab(state, onRequestRoot, onRevokeRoot, onShizukuInstall, onShizukuStart, onShizukuBind, onShizukuUnbind, onShizukuStop)
            2 -> EngineCapabilitiesTab()
            else -> EngineDiagnosticsTab(state, onRunProbe, onRunAllProbes)
        }
    }
}

@Composable
private fun EngineMotorTab(
    state: LauncherUiState,
    onMigrate: (Engine) -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onRequestRoot: () -> Unit,
    onTestProot: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val priv = state.privilege

    LazyColumn(
        contentPadding = PaddingValues(m.pad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CoreGauge(priv, state.engine, state.config.animationsEnabled, sizeDp = 106.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(priv.engineLabel.text.uppercase(), color = c.tx, style = MaterialTheme.typography.headlineMedium)
                        Text("Estado: ${state.enginePhase.name} · ${priv.tier.label}", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("uid ${priv.uid}", if (priv.uid == 0) BkAmber else BkShizuku, compact = true)
                            StatusPill("API ${state.caps.api.code}", c.accent, compact = true)
                        }
                        if (state.engine == Engine.CHROOT && priv.uid == 2000) {
                            Text("Aviso: vía chroot·userns experimental, dependiente del kernel.", color = BkAmber, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Selector de motor", color = c.tx, style = MaterialTheme.typography.titleMedium)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = state.engine == Engine.PROOT,
                            onClick = { if (state.engine != Engine.PROOT) onMigrate(Engine.PROOT) },
                            label = { Text("proot (userspace)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("engine_select_proot")
                        )
                        FilterChip(
                            selected = state.engine == Engine.CHROOT,
                            onClick = { onMigrate(Engine.CHROOT) },
                            label = { Text(if (priv.uid == 0) "chroot (uid 0)" else "chroot·userns", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("engine_select_chroot")
                        )
                    }
                    if (!priv.canChroot) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BkAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BkAmber.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = BkAmber, modifier = Modifier.size(16.dp))
                                    Text("Ruta de elevación", color = BkAmber, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(priv.blockReason ?: "Sin privilegios", color = c.tx, style = MaterialTheme.typography.bodySmall)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (!state.caps.shizukuRunning) {
                                        OutlinedButton(onClick = { onShizukuStart(ShizukuMode.ADB) }) { Text("Iniciar Shizuku", maxLines = 1, softWrap = false) }
                                    } else if (!state.caps.shizukuBound) {
                                        OutlinedButton(onClick = onShizukuBind) { Text("Vincular", maxLines = 1, softWrap = false) }
                                    }
                                    OutlinedButton(onClick = onRequestRoot) { Text("Solicitar root", maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.migrationSteps.isNotEmpty() || state.migrationLog.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (state.enginePhase == EnginePhase.MIGRATING) "Migrando motor..." else "Registro de última migración",
                            color = c.tx,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (state.enginePhase == EnginePhase.MIGRATING) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        state.migrationSteps.forEach { step ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (step.done) BkAndroid else if (step.active) c.accent else c.tx3,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    "${step.index + 1}/${step.total} · ${step.label}",
                                    color = if (step.done || step.active) c.tx else c.tx3,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        state.migrationLog.takeLast(6).forEach { log ->
                            Text(log, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Entorno del kernel, W^X y librerías nativas", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    Text("ABI: ${state.caps.abi} · pageSize: ${state.caps.pageSize / 1024} KB (alineado=${state.caps.libsAligned16k})", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Text("SELinux: ${state.caps.selinux.label} · userns: ${state.caps.usernsProbe.label} · execFromData: ${state.caps.execFromDataAllowed}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    val dev = state.realDevice
                    if (dev != null) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill("libproot.so: ${if (dev.hasLibProot) "OK" else "FALTA"}", if (dev.hasLibProot) BkAndroid else BkAmber, compact = true)
                            StatusPill("loader: ${if (dev.hasLibLoader) "OK" else "FALTA"}", if (dev.hasLibLoader) BkAndroid else BkAmber, compact = true)
                            StatusPill("libtalloc.so: ${if (dev.hasLibTalloc) "OK" else "FALTA"}", if (dev.hasLibTalloc) BkAndroid else BkAmber, compact = true)
                            StatusPill("core JNI: ${if (dev.nativeCoreLoaded) "ACTIVO" else "NO"}", if (dev.nativeCoreLoaded) BkAndroid else BkAmber, compact = true)
                        }
                        Text("Rust JNI probe: ${dev.nativeCoreJson}", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text("nativeLibraryDir: ${dev.nativeLibDir} (${dev.bundledSoLibs.joinToString(", ")})", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text("rootfs: ${if (dev.rootfsInstalled) "INSTALADO" else "Pendiente de importar .tar/.tar.gz"}", color = if (dev.rootfsInstalled) BkAndroid else BkDebian, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = onTestProot, modifier = Modifier.fillMaxWidth()) {
                            Text("Ejecutar libproot.so --version")
                        }
                    }
                    Text("Nota: las apps Android se lanzan por intents y nunca se ejecutan dentro de Debian.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun EnginePrivilegesTab(
    state: LauncherUiState,
    onRequestRoot: () -> Unit,
    onRevokeRoot: () -> Unit,
    onShizukuInstall: () -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onShizukuUnbind: () -> Unit,
    onShizukuStop: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val caps = state.caps
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shizuku (API ${caps.shizukuApi})", color = c.tx, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = when {
                                !caps.shizukuInstalled -> "NO INST."
                                caps.shizukuBound -> "VINCULADO"
                                caps.shizukuRunning -> "ACTIVO"
                                else -> "PARADO"
                            },
                            color = BkShizuku,
                            compact = true
                        )
                    }
                    Text("moe.shizuku.privileged.api · modo=${caps.shizukuMode.label} · permiso=${caps.shizukuPermission.name}", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    if (state.shizukuStatusMsg.isNotBlank()) {
                        Text(state.shizukuStatusMsg, color = c.accent, style = MaterialTheme.typography.bodySmall)
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!caps.shizukuInstalled) {
                            Button(onClick = onShizukuInstall, enabled = !state.shizukuBusy) { Text("Instalar", maxLines = 1, softWrap = false) }
                        } else if (!caps.shizukuRunning) {
                            Button(onClick = { onShizukuStart(ShizukuMode.ADB) }, enabled = !state.shizukuBusy, colors = ButtonDefaults.buttonColors(containerColor = BkShizuku)) {
                                Text("Iniciar ADB", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = { onShizukuStart(ShizukuMode.ROOT) }, enabled = !state.shizukuBusy && caps.rootPresent) {
                                Text("Iniciar root", maxLines = 1, softWrap = false)
                            }
                        } else if (!caps.shizukuBound) {
                            Button(onClick = onShizukuBind, colors = ButtonDefaults.buttonColors(containerColor = BkShizuku)) {
                                Text("Conceder permiso", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onShizukuStop) { Text("Detener", maxLines = 1, softWrap = false) }
                        } else {
                            OutlinedButton(onClick = onShizukuUnbind) { Text("Revocar", maxLines = 1, softWrap = false) }
                            OutlinedButton(onClick = onShizukuStop) { Text("Detener", maxLines = 1, softWrap = false) }
                        }
                    }
                    Text("El arranque por ADB inalámbrico (uid 2000) muere al reiniciar; con root (uid 0) persiste.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Root (su)", color = c.tx, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (caps.rootGranted) "CONCEDIDO" else if (caps.rootPresent) "DISPONIBLE" else "AUSENTE",
                            color = if (caps.rootGranted) BkAmber else c.tx3,
                            compact = true
                        )
                    }
                    Text("Permite uid 0, chroot real, bind mounts, docker.io, ufw y systemd.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onRequestRoot,
                            colors = ButtonDefaults.buttonColors(containerColor = BkAmber)
                        ) { Text("Solicitar su", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = onRevokeRoot, enabled = caps.rootGranted) {
                            Text("Revocar root", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineCapabilitiesTab() {
    val c = LocalBrowKnowColors.current
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Text("Capacidad", color = c.tx3, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.9f))
                Text("proot", color = BkDebian, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.6f))
                Text("u0", color = BkAndroid, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f))
                Text("uns", color = BkShizuku, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f))
            }
        }
        items(SeedData.capabilities) { row ->
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(row.name, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1.9f))
                        CapCell(row.proot, Modifier.weight(0.6f))
                        CapCell(row.chrootRoot, Modifier.weight(0.5f))
                        CapCell(row.chrootUserns, Modifier.weight(0.5f))
                    }
                    Text(row.note, color = c.tx3, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CapCell(cap: CapStatus, modifier: Modifier = Modifier) {
    val col = when (cap) {
        CapStatus.YES -> BkAndroid
        CapStatus.PARTIAL -> BkAmber
        CapStatus.NO -> BkRed
    }
    Text(cap.symbol, color = col, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily, modifier = modifier)
}

@Composable
private fun EngineDiagnosticsTab(
    state: LauncherUiState,
    onRunProbe: (String) -> Unit,
    onRunAllProbes: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(
                onClick = onRunAllProbes,
                colors = ButtonDefaults.buttonColors(containerColor = c.accent),
                modifier = Modifier.fillMaxWidth().testTag("diag_run_all_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ejecutar todas las sondas (11)")
            }
        }
        items(state.probes, key = { it.id }) { p ->
            val col = when (p.status) {
                CapStatus.YES -> BkAndroid
                CapStatus.PARTIAL -> BkAmber
                CapStatus.NO -> BkRed
                null -> c.tx3
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.s1,
                border = BorderStroke(1.dp, col.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(p.status?.symbol ?: "·", color = col, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.title} (${p.id})", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Text(p.detail, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { onRunProbe(p.id) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Ejecutar ${p.id}", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
