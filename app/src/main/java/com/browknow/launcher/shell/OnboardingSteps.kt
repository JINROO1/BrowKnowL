package com.browknow.launcher.shell

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.design.accentColorFor
import com.browknow.launcher.platform.DistroCatalogItem
import com.browknow.launcher.platform.DistroInstallStage
import com.browknow.launcher.platform.LinuxDistroManager
import com.browknow.launcher.platform.PermissionStatusItem
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun OnboardingPermissionsStep(
    permissions: List<PermissionStatusItem>,
    onRequestRuntimePerms: () -> Unit,
    onRefreshPerms: () -> Unit,
    onOpenPermissionIntent: (Intent) -> Unit
) {
    val c = LocalBrowKnowColors.current

    // Refresh permission states asynchronously once Step 1 settles without mid-transition OS dialog collisions
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(180L)
        onRefreshPerms()
    }

    val actionable = permissions.filter { it.settingsIntent != null }
    val grantedCount = actionable.count { it.granted }
    val nextMissing = actionable.firstOrNull { !it.granted }

    fun openIntent(item: PermissionStatusItem) {
        val intent = item.settingsIntent ?: return
        onOpenPermissionIntent(intent)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Permisos guiados", color = c.tx, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill("$grantedCount/${actionable.size}", if (nextMissing == null) BkAndroid else BkAmber, compact = true)
                    }
                    Text(
                        "Primero concede los permisos estándar (notificaciones, ubicación, Bluetooth y cámara). Después activa los permisos especiales en Android con un toque.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onRequestRuntimePerms() },
                            colors = ButtonDefaults.buttonColors(containerColor = BkCyan, contentColor = BkInk),
                            modifier = Modifier.testTag("onboard_req_runtime")
                        ) { Text("Pedir estándar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        if (nextMissing != null) {
                            OutlinedButton(
                                onClick = { openIntent(nextMissing) },
                                modifier = Modifier.testTag("onboard_next_perm")
                            ) { Text("Siguiente", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }
        items(actionable, key = { it.id }) { p ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, (if (p.granted) BkAndroid else BkAmber).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.title, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                            StatusPill(if (p.granted) "OK" else "FALTA", if (p.granted) BkAndroid else BkAmber, compact = true)
                        }
                        Text(p.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                    if (!p.granted) {
                        OutlinedButton(onClick = { openIntent(p) }) {
                            Text("Conceder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingEngineStep(
    state: LauncherUiState,
    rroStatusMsg: String,
    onSetRroStatusMsg: (String) -> Unit,
    onExportRroZip: () -> Unit,
    onSelectEngine: (Engine) -> Unit,
    onTryRealRoot: () -> Unit,
    onRevokeRoot: () -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onShizukuStop: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRefreshDevice: () -> Unit,
    onTestProot: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val caps = state.caps
    val priv = state.privilege
    val dev = state.realDevice

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Privilegios y motor Linux",
                            color = c.tx,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(priv.engineLabel.text, if (state.engine == Engine.CHROOT) BkAmber else BkAndroid, compact = true)
                    }
                    Text(
                        "Elige cómo ejecutará comandos el entorno Linux: sin privilegios con proot (recomendado en dispositivos sin root), o elevando con Shizuku / Root para habilitar chroot nativo.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Detectado: su=${dev?.rootSuPath ?: "no"} · Shizuku=${if (dev?.shizukuInstalled == true) "instalado" else "no"} · userns=${caps.usernsProbe.name} · uid=${dev?.uid ?: priv.uid}",
                        color = BkCyan,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    OutlinedButton(
                        onClick = onRefreshDevice,
                        modifier = Modifier.fillMaxWidth().testTag("onboard_probe_device")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Volver a sondear root / Shizuku")
                    }
                }
            }
        }

        item {
            Text("1. Modo de privilegio", color = c.tx, style = MaterialTheme.typography.titleSmall)
        }

        // Standard (no root / no Shizuku)
        item {
            val isStdActive = !caps.rootGranted && !caps.shizukuBound
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isStdActive) BkAndroid.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (isStdActive) BkAndroid else c.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Usuario estándar (App UID)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(if (isStdActive) "ACTIVO" else "DISPONIBLE", BkAndroid, compact = true)
                    }
                    Text("No requiere root ni Shizuku. Ejecuta Linux aislado con libproot.so (16 KB W^X).", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Root (su real)
        item {
            val rootOk = caps.rootPresent && caps.rootGranted
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (rootOk) BkAmber.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (rootOk) BkAmber else c.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = BkAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Root (su · uid 0)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = when {
                                rootOk -> "CONCEDIDO"
                                dev?.rootSuPath != null -> "SU DETECTADO"
                                else -> "NO DETECTADO"
                            },
                            color = if (rootOk) BkAndroid else BkAmber,
                            compact = true
                        )
                    }
                    Text(
                        if (dev?.rootSuPath != null) "Binario encontrado en ${dev.rootSuPath}. Verifica uid=0 para activar chroot nativo."
                        else "No se encontró binario su ejecutable en rutas estándar (Magisk / KernelSU).",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onTryRealRoot,
                            colors = ButtonDefaults.buttonColors(containerColor = BkAmber, contentColor = BkInk),
                            modifier = Modifier.testTag("onboard_check_root")
                        ) { Text("Verificar su real", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        if (caps.rootGranted) {
                            OutlinedButton(onClick = onRevokeRoot) { Text("Revocar", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        // Shizuku
        item {
            val shizukuBound = caps.shizukuBound
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (shizukuBound) BkShizuku.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (shizukuBound) BkShizuku else c.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shizuku (ADB uid 2000 / Root)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = when {
                                shizukuBound -> "VINCULADO"
                                caps.shizukuRunning -> "ACTIVO"
                                dev?.shizukuInstalled == true -> "INSTALADO"
                                else -> "NO INSTALADO"
                            },
                            color = BkShizuku,
                            compact = true
                        )
                    }
                    Text(
                        if (dev?.shizukuInstalled == true) "moe.shizuku.privileged.api detectado. Ábrelo o inicia el servicio por ADB inalámbrico o Root."
                        else "Shizuku no está instalado en este dispositivo. Puedes instalarlo luego desde sideload y volver a Ajustes → Shizuku.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (dev?.shizukuInstalled == true) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onOpenShizukuApp) {
                                Text("Abrir app", maxLines = 1, softWrap = false)
                            }
                            if (!caps.shizukuRunning) {
                                Button(
                                    onClick = { onShizukuStart(if (caps.rootPresent) ShizukuMode.ROOT else ShizukuMode.ADB) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BkShizuku, contentColor = BkInk)
                                ) { Text("Iniciar", maxLines = 1, softWrap = false) }
                            } else if (!caps.shizukuBound) {
                                Button(
                                    onClick = onShizukuBind,
                                    colors = ButtonDefaults.buttonColors(containerColor = BkShizuku, contentColor = BkInk)
                                ) { Text("Vincular", maxLines = 1, softWrap = false) }
                            } else {
                                OutlinedButton(onClick = onShizukuStop) { Text("Detener", maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("2. Motor de contenedor Linux", color = c.tx, style = MaterialTheme.typography.titleSmall)
        }

        // PRoot vs Chroot cards
        item {
            val prootSelected = state.engine == Engine.PROOT
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (prootSelected) BkAndroid.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, if (prootSelected) BkAndroid else c.line),
                onClick = { onSelectEngine(Engine.PROOT) },
                modifier = Modifier.fillMaxWidth().testTag("onboard_engine_proot")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("PRoot (libproot.so · espacio de usuario)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(if (prootSelected) "SELECCIONADO" else "USAR", BkAndroid, compact = true)
                    }
                    Text("Funciona sin root ni Shizuku con las librerías 16 KB precompiladas en el APK.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onTestProot, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Probar libproot.so --version")
                    }
                }
            }
        }

        item {
            val chrootSelected = state.engine == Engine.CHROOT
            val canChroot = priv.canChroot
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (chrootSelected) BkAmber.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, if (chrootSelected) BkAmber else if (canChroot) c.line else BkRed.copy(alpha = 0.35f)),
                onClick = { onSelectEngine(Engine.CHROOT) },
                modifier = Modifier.fillMaxWidth().testTag("onboard_engine_chroot")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!canChroot) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = BkAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Chroot nativo (mount / pivot_root)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = when {
                                chrootSelected -> "SELECCIONADO"
                                canChroot -> "DISPONIBLE"
                                else -> "BLOQUEADO"
                            },
                            color = if (chrootSelected || canChroot) BkAmber else BkRed,
                            compact = true
                        )
                    }
                    Text(
                        if (canChroot) "Privilegios suficientes para chroot nativo con máximo rendimiento."
                        else priv.blockReason ?: "Requiere Root (uid 0) o Shizuku ADB + userns.",
                        color = if (canChroot) c.tx2 else BkAmber,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Bundled SystemUI RRO module (Magisk / KernelSU / APatch)
        item {
            val ctx = LocalContext.current
            val rootGranted = caps.rootPresent && caps.rootGranted
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("3. Overlay RRO SystemUI (opcional)", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill("MAGISK / KSU", BkShizuku, compact = true)
                    }
                    Text(
                        "Módulo browknow-systemui-rro.zip incluido en assets para personalizar SystemUI (Android 12–16) y persistir Monet, blur y tiles.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSetRroStatusMsg(
                                    runCatching {
                                        com.browknow.launcher.platform.RroModuleInstaller.installModule(ctx, rootGranted).second
                                    }.getOrElse { it.message ?: "Error instalando módulo RRO" }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BkShizuku, contentColor = BkInk),
                            modifier = Modifier.testTag("onboard_rro_install")
                        ) { Text("Instalar (Root)", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = onExportRroZip,
                            modifier = Modifier.testTag("onboard_rro_export")
                        ) { Text("Exportar ZIP", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                    if (rroStatusMsg.isNotEmpty()) {
                        Text(rroStatusMsg, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingLinuxStep(
    state: LauncherUiState,
    onRefreshCatalog: () -> Unit,
    onDownloadDistro: (DistroCatalogItem) -> Unit,
    onCancelDistro: () -> Unit,
    onPickRootfsArchive: () -> Unit,
    onRemoveRootfs: () -> Unit,
    onTestProot: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    var selectedId by remember(state.distroCatalog) {
        mutableStateOf(state.distroInstall.selectedId ?: state.distroCatalog.firstOrNull()?.id)
    }
    LaunchedEffect(Unit) {
        if (state.distroCatalog.isEmpty() && !state.distroInstall.isBusy) onRefreshCatalog()
    }
    val selected = state.distroCatalog.firstOrNull { it.id == selectedId } ?: state.distroCatalog.firstOrNull()
    val install = state.distroInstall
    val meta = state.installedDistroMeta

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Entorno Linux (proot)", color = c.tx, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(if (state.realDevice?.rootfsInstalled == true) "INSTALADO" else "OPCIONAL", if (state.realDevice?.rootfsInstalled == true) BkAndroid else BkCyan, compact = true)
                    }
                    Text(
                        "Elige una distro oficial de images.linuxcontainers.org para descargar con verificación SHA-256, importa un .tar/.tar.xz local o continúa y hazlo luego desde Sesión.",
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    meta?.let { m ->
                        Text(
                            "Actual: ${m.label} (${m.arch}) · ${LinuxDistroManager.formatBytes(m.diskSizeBytes)}",
                            color = BkAndroid,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onPickRootfsArchive,
                            enabled = !install.isBusy
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onTestProot) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Probar proot", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (state.realDevice?.rootfsInstalled == true && !install.isBusy) {
                        OutlinedButton(onClick = onRemoveRootfs, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Eliminar rootfs actual")
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Catálogo (${LinuxDistroManager.detectLinuxArch()})", color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onRefreshCatalog, enabled = !install.isBusy) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar catálogo")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Actualizar")
                }
            }
        }
        items(state.distroCatalog, key = { it.id }) { d ->
            val isSel = selected?.id == d.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSel) BkAndroid.copy(alpha = 0.14f) else c.s1.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (isSel) BkAndroid else c.line),
                onClick = { if (!install.isBusy) selectedId = d.id },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.label, color = c.tx, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(LinuxDistroManager.formatBytes(d.sizeBytes), if (isSel) BkAndroid else BkCyan, compact = true)
                    }
                    Text(d.description, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (install.stage != DistroInstallStage.IDLE || install.message.isNotEmpty()) {
            item {
                val stageCol = when (install.stage) {
                    DistroInstallStage.DONE -> BkAndroid
                    DistroInstallStage.ERROR -> BkRed
                    DistroInstallStage.CANCELLED -> BkAmber
                    else -> BkCyan
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.s1,
                    border = BorderStroke(1.dp, stageCol.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(install.stage.label, stageCol, compact = true)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(install.message, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        }
                        if (install.isBusy) {
                            if (install.progress > 0f) {
                                LinearProgressIndicator(progress = { install.progress }, color = stageCol, modifier = Modifier.fillMaxWidth())
                            } else {
                                LinearProgressIndicator(color = stageCol, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { selected?.let(onDownloadDistro) },
                    enabled = selected != null && !install.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                    modifier = Modifier.testTag("onboard_download_distro")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (selected != null) "Descargar ${selected.release}" else "Descargar",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (install.isBusy) {
                    OutlinedButton(onClick = onCancelDistro) { Text("Cancelar", maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingStyleStep(
    state: LauncherUiState,
    onToggleDark: (Boolean) -> Unit,
    onSetWallpaper: (WallpaperPreset) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onSetAccent: (AccentPreset) -> Unit,
    onToggleNavThreeButtons: (Boolean) -> Unit,
    onToggleWidgetEnabled: (String, Boolean) -> Unit
) {
    val c = LocalBrowKnowColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Apariencia y fondo", color = c.tx, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Tema oscuro petróleo", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = state.config.darkTheme, onCheckedChange = onToggleDark)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Navegación de 3 botones", color = c.tx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = state.config.navThreeButtons, onCheckedChange = onToggleNavThreeButtons)
                    }
                    state.customWallpaperBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = "Fondo personalizado",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickCustomPhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = BkCyan, contentColor = BkInk),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Foto propia")
                        }
                        if (state.config.useCustomWallpaper) {
                            OutlinedButton(onClick = onClearCustomWallpaper) { Text("Usar preset") }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WallpaperPreset.entries.forEach { w ->
                            FilterChip(
                                selected = !state.config.useCustomWallpaper && state.config.wallpaper == w,
                                onClick = { onSetWallpaper(w) },
                                label = { Text(w.title) }
                            )
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Color de acento", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPreset.entries.forEach { ac ->
                            val sw = accentColorFor(ac)
                            val sel = state.config.accent == ac
                            FilterChip(
                                selected = sel,
                                onClick = { onSetAccent(ac) },
                                leadingIcon = {
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(sw))
                                },
                                label = { Text(ac.title) }
                            )
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Widgets de la pantalla de inicio", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    Text("Podrás reordenarlos y cambiar su ancho (1/1 o 1/2) desde Ajustes.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    state.widgets.forEach { w ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.type.title, color = c.tx, style = MaterialTheme.typography.bodyMedium)
                                Text(w.type.description, color = c.tx3, style = MaterialTheme.typography.labelSmall)
                            }
                            Switch(checked = w.enabled, onCheckedChange = { onToggleWidgetEnabled(w.id, it) })
                        }
                    }
                }
            }
        }
    }
}
