package com.browknow.launcher.state

import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.viewModelScope
import com.browknow.launcher.bridge.DefaultWidgets
import com.browknow.launcher.bridge.HomeWidgetConfig
import com.browknow.launcher.bridge.TerminalLine
import com.browknow.launcher.bridge.UserNsProbe
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.platform.BrowKnowForegroundService
import com.browknow.launcher.platform.PermissionAudit
import com.browknow.launcher.platform.RealNotificationBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LauncherViewModel.initRealDeviceIntegration() {
    val ctx = getApplication<android.app.Application>()
    val bridge = AndroidSystemBridge(ctx)

    // Observe real device notifications & foreground service state
    viewModelScope.launch {
        RealNotificationBus.notifications.collect { list ->
            _uiState.update { it.copy(realNotifications = list) }
        }
    }
    viewModelScope.launch {
        RealNotificationBus.serviceRunning.collect { running ->
            _uiState.update { it.copy(fgsRunning = running) }
            refreshPermissionsAudit()
        }
    }
    viewModelScope.launch {
        RealNotificationBus.listenerConnected.collect { connected ->
            _uiState.update { it.copy(notifListenerConnected = connected) }
            refreshPermissionsAudit()
        }
    }

    // Load saved widgets and custom wallpaper
    val savedWidgets = persistence.loadWidgets() ?: DefaultWidgets.list()
    _uiState.update { it.copy(widgets = savedWidgets) }

    viewModelScope.launch(Dispatchers.IO) {
        val snap = bridge.probeDevice()
        val apps = bridge.loadInstalledApps()
        val recents = bridge.readRecentUsageApps(apps)
        val roots = bridge.defaultRealRoots()
        val initialPath = roots.firstOrNull()?.second ?: ctx.filesDir.absolutePath
        val (readable, nodes) = bridge.listRealDirectory(initialPath)
        val customBmp = bridge.loadCustomWallpaperBitmap()?.asImageBitmap()
        val vol = bridge.readSystemVolumeFraction()
        val perms = PermissionAudit.evaluateAll(ctx)
        val distroMeta = com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx)
        withContext(Dispatchers.Main) {
            _uiState.update { st ->
                st.copy(
                    realDevice = snap,
                    installedApps = apps,
                    realRecentApps = recents,
                    realFsRoots = roots,
                    realFsPath = initialPath,
                    realFsNodes = nodes,
                    realFsReadable = readable,
                    installedDistroMeta = distroMeta,
                    terminalCwd = initialPath,
                    customWallpaperBitmap = customBmp,
                    permissions = perms,
                    phone = st.phone.copy(
                        batteryLevel = snap.batteryLevel,
                        charging = snap.batteryCharging,
                        wifi = snap.wifiConnected,
                        data = snap.cellularConnected,
                        bt = snap.btEnabled,
                        airplane = snap.airplaneMode,
                        volume = vol
                    ),
                    caps = st.caps.copy(
                        api = snap.mappedApi,
                        abi = snap.abi,
                        pageSize = snap.pageSize,
                        rootPresent = snap.rootSuPath != null,
                        shizukuInstalled = snap.shizukuInstalled,
                        usernsProbe = snap.usernsProbe,
                        userns = snap.usernsProbe == UserNsProbe.PRESENT,
                        selinux = snap.selinux
                    )
                )
            }
        }
    }
}

fun LauncherViewModel.refreshRealDevice() {
    val ctx = getApplication<android.app.Application>()
    val bridge = AndroidSystemBridge(ctx)
    viewModelScope.launch(Dispatchers.IO) {
        val snap = bridge.probeDevice()
        val apps = bridge.loadInstalledApps()
        val recents = bridge.readRecentUsageApps(apps)
        val perms = PermissionAudit.evaluateAll(ctx)
        val roots = bridge.defaultRealRoots()
        val curPath = _uiState.value.realFsPath.ifBlank { roots.firstOrNull()?.second ?: ctx.filesDir.absolutePath }
        val (readable, nodes) = bridge.listRealDirectory(curPath)
        withContext(Dispatchers.Main) {
            _uiState.update { st ->
                st.copy(
                    realDevice = snap,
                    installedApps = apps,
                    realRecentApps = recents,
                    realFsRoots = roots,
                    realFsPath = curPath,
                    realFsNodes = nodes,
                    realFsReadable = readable,
                    permissions = perms,
                    phone = st.phone.copy(
                        batteryLevel = snap.batteryLevel,
                        charging = snap.batteryCharging,
                        wifi = snap.wifiConnected,
                        data = snap.cellularConnected,
                        bt = snap.btEnabled,
                        airplane = snap.airplaneMode
                    ),
                    caps = st.caps.copy(
                        api = snap.mappedApi,
                        abi = snap.abi,
                        pageSize = snap.pageSize,
                        rootPresent = snap.rootSuPath != null,
                        shizukuInstalled = snap.shizukuInstalled,
                        usernsProbe = snap.usernsProbe,
                        userns = snap.usernsProbe == UserNsProbe.PRESENT,
                        selinux = snap.selinux
                    )
                )
            }
            showToast("Dispositivo sondeado: ${snap.deviceModel} · ${apps.size} apps · ${snap.bundledSoLibs.size} lib*.so", "ok")
        }
    }
}

fun LauncherViewModel.refreshRealRecents() {
    val ctx = getApplication<android.app.Application>()
    val bridge = AndroidSystemBridge(ctx)
    viewModelScope.launch(Dispatchers.IO) {
        val apps = _uiState.value.installedApps.ifEmpty { bridge.loadInstalledApps() }
        val recents = bridge.readRecentUsageApps(apps)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(installedApps = apps, realRecentApps = recents) }
        }
    }
}

fun LauncherViewModel.navigateRealFs(path: String) {
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val (readable, nodes) = bridge.listRealDirectory(path)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsPath = path, realFsNodes = nodes, realFsReadable = readable) }
            if (!readable) showToast("Sin acceso de lectura en $path", "warn")
        }
    }
}

fun LauncherViewModel.createRealFolder(name: String) {
    val parent = _uiState.value.realFsPath
    if (parent.isBlank()) return
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val ok = bridge.createRealDirectory(parent, name)
        val (readable, nodes) = bridge.listRealDirectory(parent)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            if (ok) {
                playSound("ok")
                showToast("Carpeta '$name' creada en disco", "ok")
            } else {
                showToast("No se pudo crear '$name' (permiso denegado)", "err")
            }
        }
    }
}

fun LauncherViewModel.deleteRealFsNode(path: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val ok = bridge.deleteRealPath(path)
        val (readable, nodes) = bridge.listRealDirectory(parent)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            if (ok) showToast("Eliminado del dispositivo", "info")
            else showToast("No se pudo eliminar (permiso denegado)", "err")
        }
    }
}

fun LauncherViewModel.refreshPermissionsAudit() {
    val ctx = getApplication<android.app.Application>()
    val perms = PermissionAudit.evaluateAll(ctx)
    _uiState.update { it.copy(permissions = perms) }
}

fun LauncherViewModel.launchDeviceApp(packageName: String) {
    val bridge = AndroidSystemBridge(getApplication())
    val ok = bridge.launchInstalledApp(packageName)
    if (!ok) showToast("No se pudo abrir $packageName", "err")
}

fun LauncherViewModel.openDeviceAppInfo(packageName: String) {
    AndroidSystemBridge(getApplication()).openAppInfo(packageName)
}

fun LauncherViewModel.toggleForegroundService() {
    val ctx = getApplication<android.app.Application>()
    if (_uiState.value.fgsRunning) {
        BrowKnowForegroundService.stop(ctx)
        showToast("Servicio foreground detenido", "info")
    } else {
        BrowKnowForegroundService.start(ctx)
        showToast("Servicio foreground (specialUse) iniciado", "ok")
    }
}

fun LauncherViewModel.tryRealRootCheck() {
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val ok = bridge.checkRootAccess()
        withContext(Dispatchers.Main) {
            if (ok) {
                updateCaps { it.copy(rootPresent = true, rootGranted = true) }
                showToast("Root real (uid=0) verificado mediante su", "ok")
            } else {
                showToast("No se obtuvo uid=0 con su en este dispositivo.", "warn")
            }
        }
    }
}

fun LauncherViewModel.execRealDeviceShell(command: String) {
    val raw = command.trim()
    if (raw.isEmpty()) return
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val cwd = _uiState.value.terminalCwd.ifBlank { "/" }
    val prompt = if (useRoot) "root@device:$cwd# " else "shell@device:$cwd$ "
    _uiState.update { st ->
        st.copy(
            terminalLines = (st.terminalLines + TerminalLine(genId(), "$prompt$raw", "prompt")).takeLast(140),
            terminalHistory = (st.terminalHistory + raw).takeLast(40)
        )
    }
    if (raw == "clear") {
        _uiState.update { it.copy(terminalLines = emptyList()) }
        return
    }
    if (raw.startsWith("cd ")) {
        val targetArg = raw.removePrefix("cd ").trim().trim('"')
        val candidate = if (targetArg.startsWith("/")) java.io.File(targetArg) else java.io.File(cwd, targetArg)
        val resolved = runCatching { candidate.canonicalPath }.getOrDefault(cwd)
        if (java.io.File(resolved).isDirectory) {
            _uiState.update { it.copy(terminalCwd = resolved) }
        } else {
            _uiState.update { st ->
                st.copy(terminalLines = (st.terminalLines + TerminalLine(genId(), "cd: $targetArg: No existe el directorio", "err")).takeLast(160))
            }
        }
        return
    }
    val wrapped = "cd ${shellQuote(cwd)} 2>/dev/null; $raw"
    viewModelScope.launch(Dispatchers.IO) {
        val (code, out) = bridge.execRealShell(wrapped, useRoot = useRoot, timeoutMs = 8000L)
        withContext(Dispatchers.Main) {
            val newLines = out.lines().map {
                TerminalLine(genId(), it, if (code == 0) "out" else "err")
            }
            _uiState.update { st ->
                st.copy(terminalLines = (st.terminalLines + newLines).takeLast(160))
            }
        }
    }
}

private fun shellQuote(s: String): String = "'" + s.replace("'", "'\"'\"'") + "'"

// ---- Wallpaper Actions ----
fun LauncherViewModel.pickCustomWallpaper(uri: Uri) {
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val bmp = bridge.saveCustomWallpaperFromUri(uri)
        withContext(Dispatchers.Main) {
            if (bmp != null) {
                _uiState.update { it.copy(customWallpaperBitmap = bmp.asImageBitmap()) }
                updateConfig { it.copy(useCustomWallpaper = true) }
                playSound("ok")
                showToast("Fondo personalizado aplicado al launcher", "ok")
            } else {
                showToast("No se pudo cargar la imagen seleccionada", "err")
            }
        }
    }
}

fun LauncherViewModel.applyCustomWallpaperToSystem() {
    val bridge = AndroidSystemBridge(getApplication())
    viewModelScope.launch(Dispatchers.IO) {
        val bmp = bridge.loadCustomWallpaperBitmap()
        if (bmp == null) {
            withContext(Dispatchers.Main) {
                if (!bridge.openSystemWallpaperPicker()) {
                    showToast("Selecciona primero una imagen de fondo.", "warn")
                }
            }
            return@launch
        }
        val ok = bridge.applyBitmapToSystemWallpaper(bmp)
        withContext(Dispatchers.Main) {
            if (ok) showToast("Fondo aplicado al sistema Android", "ok")
            else showToast("No se pudo aplicar al sistema", "err")
        }
    }
}

fun LauncherViewModel.clearCustomWallpaper() {
    AndroidSystemBridge(getApplication()).clearCustomWallpaper()
    _uiState.update { it.copy(customWallpaperBitmap = null) }
    updateConfig { it.copy(useCustomWallpaper = false) }
    showToast("Fondo vuelto a preset procedural", "info")
}

// ---- Configurable Home Widgets ----
fun LauncherViewModel.setWidgetConfigOpen(open: Boolean) {
    _uiState.update { it.copy(widgetConfigOpen = open) }
}

fun LauncherViewModel.toggleWidgetEnabled(id: String, enabled: Boolean) {
    _uiState.update { st ->
        val next = st.widgets.map { if (it.id == id) it.copy(enabled = enabled) else it }
        persistence.saveWidgets(next)
        st.copy(widgets = next)
    }
}

fun LauncherViewModel.toggleWidgetSpan(id: String) {
    _uiState.update { st ->
        val next = st.widgets.map { if (it.id == id) it.copy(halfWidth = !it.halfWidth) else it }
        persistence.saveWidgets(next)
        st.copy(widgets = next)
    }
}

fun LauncherViewModel.moveWidget(id: String, delta: Int) {
    _uiState.update { st ->
        val list = st.widgets.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        val target = idx + delta
        if (idx >= 0 && target in list.indices) {
            val item = list.removeAt(idx)
            list.add(target, item)
            persistence.saveWidgets(list)
            st.copy(widgets = list)
        } else st
    }
}

fun LauncherViewModel.resetWidgets() {
    val defaults = DefaultWidgets.list()
    persistence.saveWidgets(defaults)
    _uiState.update { it.copy(widgets = defaults) }
    showToast("Widgets restablecidos", "info")
}

// ---- Real Native proot + Debian Rootfs Actions ----
fun LauncherViewModel.testProotReal() {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch(Dispatchers.IO) {
        val (code, out) = com.browknow.launcher.platform.BrowKnowNative.testProotVersion(ctx)
        withContext(Dispatchers.Main) {
            val summary = out.lineSequence().firstOrNull() ?: out
            if (code == 0) {
                showToast("proot real OK: $summary", "ok")
            } else {
                showToast("proot ($code): $summary", "warn")
            }
            _uiState.update { st ->
                st.copy(
                    terminalLines = (st.terminalLines +
                        TerminalLine(genId(), "$ libproot.so --version", "prompt") +
                        out.lines().map { TerminalLine(genId(), it, if (code == 0) "ok" else "err") }
                        ).takeLast(160)
                )
            }
        }
    }
}

fun LauncherViewModel.refreshDistroCatalog() {
    val ctx = getApplication<android.app.Application>()
    if (_uiState.value.distroInstall.isBusy) return
    _uiState.update {
        it.copy(
            distroInstall = com.browknow.launcher.platform.DistroInstallState(
                stage = com.browknow.launcher.platform.DistroInstallStage.FETCHING_CATALOG,
                message = "Consultando images.linuxcontainers.org..."
            )
        )
    }
    viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching { com.browknow.launcher.platform.LinuxDistroManager.fetchCatalog() }
        withContext(Dispatchers.Main) {
            result.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        distroCatalog = list,
                        distroInstall = com.browknow.launcher.platform.DistroInstallState(
                            stage = com.browknow.launcher.platform.DistroInstallStage.IDLE,
                            selectedId = it.distroInstall.selectedId ?: list.firstOrNull()?.id,
                            message = "${list.size} distros disponibles (${com.browknow.launcher.platform.LinuxDistroManager.detectLinuxArch()})"
                        )
                    )
                }
            }.onFailure { ex ->
                val msg = ex.message ?: "Sin conexión al catálogo"
                _uiState.update {
                    it.copy(
                        distroInstall = com.browknow.launcher.platform.DistroInstallState(
                            stage = com.browknow.launcher.platform.DistroInstallStage.ERROR,
                            error = msg,
                            message = "Error catálogo: $msg"
                        )
                    )
                }
                showToast("No se pudo obtener catálogo Linux: $msg", "err")
            }
        }
    }
}

fun LauncherViewModel.downloadAndInstallDistro(item: com.browknow.launcher.platform.DistroCatalogItem) {
    val ctx = getApplication<android.app.Application>()
    if (distroJob?.isActive == true) {
        showToast("Ya hay una descarga o extracción en curso.", "warn")
        return
    }
    distroJob = viewModelScope.launch(Dispatchers.IO) {
        val (ok, msg) = com.browknow.launcher.platform.LinuxDistroManager.downloadAndInstall(ctx, item) { prog ->
            _uiState.update { it.copy(distroInstall = prog) }
        }
        val snap = AndroidSystemBridge(ctx).probeDevice()
        val meta = com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realDevice = snap, installedDistroMeta = meta) }
            if (ok) {
                playSound("ok")
                showToast("${item.label} descargado y verificado", "ok")
            } else {
                playSound("err")
                showToast(msg, "err")
            }
        }
    }
}

fun LauncherViewModel.cancelDistroDownload() {
    distroJob?.cancel()
    distroJob = null
    showToast("Descarga/extracción cancelada", "info")
}

fun LauncherViewModel.removeInstalledRootfs() {
    val ctx = getApplication<android.app.Application>()
    if (distroJob?.isActive == true) {
        showToast("Espera o cancela la operación actual.", "warn")
        return
    }
    viewModelScope.launch(Dispatchers.IO) {
        val ok = com.browknow.launcher.platform.LinuxDistroManager.deleteInstalledRootfs(ctx)
        val snap = AndroidSystemBridge(ctx).probeDevice()
        withContext(Dispatchers.Main) {
            _uiState.update {
                it.copy(
                    realDevice = snap,
                    installedDistroMeta = null,
                    distroInstall = com.browknow.launcher.platform.DistroInstallState(message = if (ok) "Rootfs eliminado" else "Error eliminando rootfs")
                )
            }
            showToast(if (ok) "Rootfs Linux eliminado" else "No se pudo eliminar rootfs", if (ok) "info" else "err")
        }
    }
}

fun LauncherViewModel.importRootfsFromUri(uri: Uri) {
    val ctx = getApplication<android.app.Application>()
    if (distroJob?.isActive == true) {
        showToast("Cancela la operación actual antes de importar.", "warn")
        return
    }
    showToast("Extrayendo rootfs local...", "info")
    distroJob = viewModelScope.launch(Dispatchers.IO) {
        val (ok, msg) = com.browknow.launcher.platform.BrowKnowNative.importRootfsArchive(ctx, uri) { prog ->
            _uiState.update { it.copy(distroInstall = prog) }
        }
        val snap = AndroidSystemBridge(ctx).probeDevice()
        val meta = com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realDevice = snap, installedDistroMeta = meta) }
            if (ok) {
                playSound("ok")
                showToast("Rootfs local importado correctamente", "ok")
            } else {
                playSound("err")
                showToast(msg, "err")
            }
        }
    }
}

// ---- Onboarding / Welcome Wizard ----
fun LauncherViewModel.setOnboardingStep(step: Int) {
    _uiState.update { it.copy(onboardingStep = step.coerceIn(0, 5)) }
}

fun LauncherViewModel.openOnboardingWizard() {
    _uiState.update { it.copy(onboardingVisible = true, onboardingStep = 0, activeApp = null, shadeOpen = false, drawerOpen = false) }
}

fun LauncherViewModel.completeOnboarding() {
    persistence.saveOnboardingCompleted(true)
    _uiState.update { it.copy(onboardingVisible = false) }
    playSound("ok")
    showToast("¡Bienvenido a BrowKnow Launcher!", "ok")
}

fun LauncherViewModel.execProotShell(command: String) {
    val ctx = getApplication<android.app.Application>()
    val clean = command.trim()
    if (clean.isEmpty()) return
    _uiState.update { st ->
        st.copy(terminalLines = (st.terminalLines + TerminalLine(genId(), "debian(proot)# $clean", "prompt")).takeLast(140))
    }
    viewModelScope.launch(Dispatchers.IO) {
        val (code, out) = com.browknow.launcher.platform.BrowKnowNative.execInDebianRootfs(ctx, clean)
        withContext(Dispatchers.Main) {
            val newLines = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
            _uiState.update { st ->
                st.copy(terminalLines = (st.terminalLines + newLines).takeLast(160))
            }
        }
    }
}
