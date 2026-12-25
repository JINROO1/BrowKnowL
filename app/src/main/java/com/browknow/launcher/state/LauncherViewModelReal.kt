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
    viewModelScope.launch(bgExceptionHandler) {
        RealNotificationBus.notifications.collect { list ->
            _uiState.update { it.copy(realNotifications = list) }
        }
    }
    viewModelScope.launch(bgExceptionHandler) {
        RealNotificationBus.serviceRunning.collect { running ->
            _uiState.update { it.copy(fgsRunning = running) }
            refreshPermissionsAudit()
        }
    }
    viewModelScope.launch(bgExceptionHandler) {
        RealNotificationBus.listenerConnected.collect { connected ->
            _uiState.update { it.copy(notifListenerConnected = connected) }
            refreshPermissionsAudit()
        }
    }

    // Initialize real Shizuku SDK binder & permission listener
    runCatching { com.browknow.launcher.platform.ShizukuBridge.init(ctx) }
    viewModelScope.launch(bgExceptionHandler) {
        com.browknow.launcher.platform.ShizukuBridge.state.collect { shz ->
            updateCaps {
                it.copy(
                    shizukuInstalled = shz.installed || it.shizukuInstalled,
                    shizukuRunning = shz.binderAlive,
                    shizukuBound = shz.binderAlive && shz.permissionGranted,
                    shizukuPermission = when {
                        shz.binderAlive && shz.permissionGranted -> com.browknow.launcher.bridge.ShizukuPermission.GRANTED
                        shz.binderAlive -> com.browknow.launcher.bridge.ShizukuPermission.NONE
                        else -> com.browknow.launcher.bridge.ShizukuPermission.NONE
                    },
                    shizukuApi = shz.apiVersion,
                    shizukuMode = if (shz.uid == 0) com.browknow.launcher.bridge.ShizukuMode.ROOT else com.browknow.launcher.bridge.ShizukuMode.ADB
                )
            }
        }
    }

    // Load saved widgets and custom wallpaper
    val savedWidgets = runCatching { persistence.loadWidgets() }.getOrNull() ?: DefaultWidgets.list()
    _uiState.update { it.copy(widgets = savedWidgets) }

    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val snap = runCatching { bridge.probeDevice() }.getOrNull()
        val apps = runCatching { bridge.loadInstalledApps() }.getOrDefault(emptyList())
        val recents = runCatching { bridge.readRecentUsageApps(apps) }.getOrDefault(emptyList())
        val roots = runCatching { bridge.defaultRealRoots(includeSystemRoot = snap?.rootSuPath != null) }.getOrDefault(emptyList())
        val defaultTermCwd = runCatching { com.browknow.launcher.platform.PublicMediaStore.preferredTerminalHome(ctx) }
            .getOrElse { ctx.filesDir.absolutePath }
        val initialPath = roots.firstOrNull()?.second ?: defaultTermCwd
        val (readable, nodes) = runCatching {
            bridge.listRealDirectory(initialPath, showHidden = _uiState.value.fsShowHidden, useRootFallback = snap?.rootSuPath != null)
        }.getOrDefault(false to emptyList())
        val customBmp = runCatching { bridge.loadCustomWallpaperBitmap()?.asImageBitmap() }.getOrNull()
        val vol = runCatching { bridge.readSystemVolumeFraction() }.getOrDefault(0.5f)
        val perms = runCatching { PermissionAudit.evaluateAll(ctx) }.getOrDefault(emptyList())
        val distroMeta = runCatching { com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx) }.getOrNull()
        val realPkgs = runCatching { com.browknow.launcher.platform.AptPackageManager.queryPackages(ctx) }
            .getOrElse { _uiState.value.packages }
        val realProcs = runCatching {
            com.browknow.launcher.platform.RealMonitorBridge.readRealProcesses(
                ctx,
                useRoot = snap?.rootSuPath != null && _uiState.value.caps.rootGranted,
                useShizuku = _uiState.value.caps.shizukuBound
            )
        }.getOrDefault(emptyList())
        val thermals = runCatching { com.browknow.launcher.platform.RealMonitorBridge.readThermalZones() }.getOrDefault(emptyList())
        val realSvcs = runCatching { com.browknow.launcher.platform.RealMonitorBridge.probeContainerServices(ctx) }
            .getOrElse { _uiState.value.services }
        withContext(Dispatchers.Main) {
            _uiState.update { st ->
                val initSessions = st.terminalSessions.mapIndexed { idx, s ->
                    if (idx == 0) s.copy(cwd = defaultTermCwd) else s
                }
                st.copy(
                    realDevice = snap ?: st.realDevice,
                    installedApps = apps.ifEmpty { st.installedApps },
                    realRecentApps = recents,
                    realFsRoots = roots,
                    realFsPath = initialPath,
                    realFsNodes = nodes,
                    realFsReadable = readable,
                    installedDistroMeta = distroMeta,
                    terminalCwd = defaultTermCwd,
                    terminalSessions = initSessions,
                    customWallpaperBitmap = customBmp,
                    permissions = perms.ifEmpty { st.permissions },
                    packages = realPkgs,
                    processes = realProcs.ifEmpty { st.processes },
                    thermalZones = thermals,
                    services = realSvcs,
                    phone = if (snap != null) {
                        st.phone.copy(
                            batteryLevel = snap.batteryLevel,
                            charging = snap.batteryCharging,
                            wifi = snap.wifiConnected,
                            data = snap.cellularConnected,
                            bt = snap.btEnabled,
                            airplane = snap.airplaneMode,
                            volume = vol
                        )
                    } else st.phone.copy(volume = vol),
                    caps = if (snap != null) {
                        st.caps.copy(
                            api = snap.mappedApi,
                            abi = snap.abi,
                            pageSize = snap.pageSize,
                            rootPresent = snap.rootSuPath != null,
                            shizukuInstalled = snap.shizukuInstalled,
                            usernsProbe = if (st.caps.userns) UserNsProbe.PRESENT else snap.usernsProbe,
                            userns = st.caps.userns,
                            selinux = snap.selinux
                        )
                    } else st.caps
                )
            }
        }
    }
}

fun LauncherViewModel.refreshRealMonitorData(silent: Boolean = false) {
    val ctx = getApplication<android.app.Application>()
    val st = _uiState.value
    val useRoot = st.caps.rootPresent && st.caps.rootGranted
    val useShizuku = st.caps.shizukuRunning && st.caps.shizukuBound
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val procs = runCatching { com.browknow.launcher.platform.RealMonitorBridge.readRealProcesses(ctx, useRoot, useShizuku) }
            .getOrDefault(emptyList())
        val thermals = runCatching { com.browknow.launcher.platform.RealMonitorBridge.readThermalZones() }
            .getOrDefault(emptyList())
        val svcs = runCatching { com.browknow.launcher.platform.RealMonitorBridge.probeContainerServices(ctx) }
            .getOrElse { st.services }
        withContext(Dispatchers.Main) {
            _uiState.update { cur ->
                cur.copy(
                    processes = procs.ifEmpty { cur.processes },
                    thermalZones = thermals,
                    services = svcs
                )
            }
            if (!silent) showToast("${procs.size} procesos · ${thermals.size} sensores", "ok")
        }
    }
}

fun LauncherViewModel.refreshRealPackages(runAptUpdate: Boolean = false) {
    val ctx = getApplication<android.app.Application>()
    if (_uiState.value.aptBusy) return
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        if (runAptUpdate && runCatching { com.browknow.launcher.platform.AptPackageManager.isRootfsReady(ctx) }.getOrDefault(false)) {
            _uiState.update { it.copy(aptBusy = true, aptLog = listOf("$ apt-get update")) }
            val (code, msg) = runCatching {
                com.browknow.launcher.platform.AptPackageManager.runAptStreaming(
                    ctx,
                    _uiState.value.config.aptMirror,
                    "apt-get update"
                ) { line ->
                    _uiState.update { cur -> cur.copy(aptLog = (cur.aptLog + line).takeLast(80)) }
                }
            }.getOrElse { -1 to (it.message ?: "Error en apt-get update") }
            withContext(Dispatchers.Main) {
                showToast(msg, if (code == 0) "ok" else "err")
            }
        }
        val pkgs = runCatching { com.browknow.launcher.platform.AptPackageManager.queryPackages(ctx) }
            .getOrElse { _uiState.value.packages }
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(packages = pkgs, aptBusy = false) }
        }
    }
}

fun LauncherViewModel.refreshRealDevice() {
    val ctx = getApplication<android.app.Application>()
    val bridge = AndroidSystemBridge(ctx)
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val snap = runCatching { bridge.probeDevice() }.getOrNull()
        val apps = runCatching { bridge.loadInstalledApps() }.getOrDefault(emptyList())
        val recents = runCatching { bridge.readRecentUsageApps(apps) }.getOrDefault(emptyList())
        val perms = runCatching { PermissionAudit.evaluateAll(ctx) }.getOrDefault(emptyList())
        val roots = runCatching { bridge.defaultRealRoots(includeSystemRoot = _uiState.value.caps.rootGranted || snap?.rootSuPath != null) }
            .getOrDefault(emptyList())
        val fallbackPath = runCatching { com.browknow.launcher.platform.PublicMediaStore.preferredTerminalHome(ctx) }
            .getOrElse { ctx.filesDir.absolutePath }
        val curPath = _uiState.value.realFsPath.ifBlank { roots.firstOrNull()?.second ?: fallbackPath }
        val (readable, nodes) = runCatching {
            bridge.listRealDirectory(curPath, showHidden = _uiState.value.fsShowHidden, useRootFallback = _uiState.value.caps.rootGranted)
        }.getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { st ->
                st.copy(
                    realDevice = snap ?: st.realDevice,
                    installedApps = apps.ifEmpty { st.installedApps },
                    realRecentApps = recents,
                    realFsRoots = roots,
                    realFsPath = curPath,
                    realFsNodes = nodes,
                    realFsReadable = readable,
                    permissions = perms.ifEmpty { st.permissions },
                    phone = if (snap != null) {
                        st.phone.copy(
                            batteryLevel = snap.batteryLevel,
                            charging = snap.batteryCharging,
                            wifi = snap.wifiConnected,
                            data = snap.cellularConnected,
                            bt = snap.btEnabled,
                            airplane = snap.airplaneMode
                        )
                    } else st.phone,
                    caps = if (snap != null) {
                        st.caps.copy(
                            api = snap.mappedApi,
                            abi = snap.abi,
                            pageSize = snap.pageSize,
                            rootPresent = snap.rootSuPath != null,
                            shizukuInstalled = snap.shizukuInstalled,
                            usernsProbe = if (st.caps.userns) UserNsProbe.PRESENT else snap.usernsProbe,
                            userns = st.caps.userns,
                            selinux = snap.selinux
                        )
                    } else st.caps
                )
            }
            if (snap != null) {
                showToast("Dispositivo sondeado: ${snap.deviceModel} · ${apps.size} apps · ${snap.bundledSoLibs.size} lib*.so", "ok")
            } else {
                showToast("Sondeo parcial completado (${apps.size} apps)", "info")
            }
        }
    }
}

fun LauncherViewModel.refreshRealRecents() {
    val ctx = getApplication<android.app.Application>()
    val bridge = AndroidSystemBridge(ctx)
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val apps = _uiState.value.installedApps.ifEmpty { runCatching { bridge.loadInstalledApps() }.getOrDefault(emptyList()) }
        val recents = runCatching { bridge.readRecentUsageApps(apps) }.getOrDefault(emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(installedApps = apps, realRecentApps = recents) }
        }
    }
}

fun LauncherViewModel.navigateRealFs(path: String) {
    val bridge = AndroidSystemBridge(getApplication())
    val showHidden = _uiState.value.fsShowHidden
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (readable, nodes) = runCatching {
            bridge.listRealDirectory(path, showHidden = showHidden, useRootFallback = useRoot)
        }.getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsPath = path, realFsNodes = nodes, realFsReadable = readable) }
            if (!readable) showToast("Sin acceso de lectura en $path", "warn")
        }
    }
}

fun LauncherViewModel.toggleFsShowHidden() {
    val next = !_uiState.value.fsShowHidden
    _uiState.update { it.copy(fsShowHidden = next) }
    navigateRealFs(_uiState.value.realFsPath)
}

fun LauncherViewModel.createRealFolder(name: String) {
    val parent = _uiState.value.realFsPath
    if (parent.isBlank()) return
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.createRealDirectory(parent, name, useRoot = useRoot) }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            if (ok) {
                playSound("ok")
                showToast("Carpeta '$name' creada", "ok")
            } else {
                showToast("No se pudo crear '$name' (permiso denegado)", "err")
            }
        }
    }
}

fun LauncherViewModel.createRealFileNode(name: String, initialText: String = "") {
    val parent = _uiState.value.realFsPath
    if (parent.isBlank()) return
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.createRealFile(parent, name, initialText, useRoot = useRoot) }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            showToast(if (ok) "Archivo '$name' creado" else "No se pudo crear '$name'", if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.saveRealTextFile(path: String, content: String) {
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.writeRealTextFile(path, content, useRoot = useRoot) }.getOrDefault(false)
        withContext(Dispatchers.Main) {
            showToast(if (ok) "Guardado en disco" else "Error guardando (sin permiso)", if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.renameRealFsNode(path: String, newName: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.renameRealPath(path, newName, useRoot = useRoot) }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            showToast(if (ok) "Renombrado a $newName" else "No se pudo renombrar", if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.setFsClipboard(path: String, isCut: Boolean) {
    _uiState.update { it.copy(fsClipboard = path to isCut) }
    val name = path.substringAfterLast('/')
    showToast(if (isCut) "Cortado: $name" else "Copiado: $name", "info")
}

fun LauncherViewModel.clearFsClipboard() {
    _uiState.update { it.copy(fsClipboard = null) }
}

fun LauncherViewModel.pasteFsClipboard() {
    val clip = _uiState.value.fsClipboard ?: return
    val destDir = _uiState.value.realFsPath
    if (destDir.isBlank()) return
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching {
            if (clip.second) bridge.moveRealPath(clip.first, destDir, useRoot = useRoot)
            else bridge.copyRealPath(clip.first, destDir, useRoot = useRoot)
        }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(destDir, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update {
                it.copy(
                    realFsNodes = nodes,
                    realFsReadable = readable,
                    fsClipboard = if (ok && clip.second) null else it.fsClipboard
                )
            }
            showToast(if (ok) (if (clip.second) "Movido aquí" else "Copiado aquí") else "No se pudo pegar aquí", if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.chmodRealFsNode(path: String, mode: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.chmodRealPath(path, mode, useRoot = useRoot) }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            showToast(if (ok) "Permisos actualizados: $mode" else "chmod falló (¿falta root?)", if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.zipRealFsNode(path: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    val showHidden = _uiState.value.fsShowHidden
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (ok, info) = runCatching { bridge.compressToZip(path) }.getOrElse { false to "Error creando ZIP" }
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            showToast(if (ok) "ZIP creado: ${info.substringAfterLast('/')}" else info, if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.unzipRealFsNode(path: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    val showHidden = _uiState.value.fsShowHidden
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (ok, info) = runCatching { bridge.extractZip(path) }.getOrElse { false to "Error extrayendo ZIP" }
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            showToast(if (ok) "Extraído en: ${info.substringAfterLast('/')}" else info, if (ok) "ok" else "err")
        }
    }
}

fun LauncherViewModel.deleteRealFsNode(path: String) {
    val parent = _uiState.value.realFsPath
    val bridge = AndroidSystemBridge(getApplication())
    val useRoot = _uiState.value.caps.rootGranted && _uiState.value.caps.rootPresent
    val showHidden = _uiState.value.fsShowHidden
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.deleteRealPath(path, useRoot = useRoot) }.getOrDefault(false)
        val (readable, nodes) = runCatching { bridge.listRealDirectory(parent, showHidden = showHidden, useRootFallback = useRoot) }
            .getOrDefault(false to emptyList())
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realFsNodes = nodes, realFsReadable = readable) }
            if (ok) showToast("Eliminado del dispositivo", "info")
            else showToast("No se pudo eliminar (permiso denegado)", "err")
        }
    }
}

fun LauncherViewModel.saveRealScreenshotBitmap(bmp: android.graphics.Bitmap) {
    val ctx = getApplication<android.app.Application>()
    playSound("shutter")
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val res = runCatching { com.browknow.launcher.platform.PublicMediaStore.saveScreenshot(ctx, bmp) }
            .getOrElse { com.browknow.launcher.platform.SavedMediaResult(null, "", false, it.message) }
        withContext(Dispatchers.Main) {
            if (res.ok) showToast("Captura guardada en ${res.displayPath}", "ok")
            else showToast("Error guardando captura: ${res.error}", "err")
        }
    }
}

fun LauncherViewModel.refreshPermissionsAudit() {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val perms = runCatching { PermissionAudit.evaluateAll(ctx) }.getOrNull() ?: return@launch
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(permissions = perms) }
        }
    }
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { bridge.checkRootAccess() }.getOrDefault(false)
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
    val mode = if (useRoot) com.browknow.launcher.bridge.TerminalSessionMode.ROOT else com.browknow.launcher.bridge.TerminalSessionMode.ANDROID
    val prompt = com.browknow.launcher.bridge.formatShortPrompt(mode, cwd, _uiState.value.realDevice?.rootfsPath ?: "")
    _uiState.update { st ->
        st.copy(
            terminalLines = (st.terminalLines + TerminalLine(genId(), "$prompt$raw", "prompt")).takeLast(160),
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (code, out) = runCatching { bridge.execRealShell(wrapped, useRoot = useRoot, timeoutMs = 8000L) }
            .getOrElse { 1 to (it.message ?: "Error ejecutando shell") }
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val bmp = runCatching { bridge.saveCustomWallpaperFromUri(uri) }.getOrNull()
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val bmp = runCatching { bridge.loadCustomWallpaperBitmap() }.getOrNull()
        if (bmp == null) {
            withContext(Dispatchers.Main) {
                if (!bridge.openSystemWallpaperPicker()) {
                    showToast("Selecciona primero una imagen de fondo.", "warn")
                }
            }
            return@launch
        }
        val ok = runCatching { bridge.applyBitmapToSystemWallpaper(bmp) }.getOrDefault(false)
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

fun LauncherViewModel.reorderWidgets(fromId: String, toId: String) {
    if (fromId == toId) return
    _uiState.update { st ->
        val list = st.widgets.toMutableList()
        val fromIdx = list.indexOfFirst { it.id == fromId }
        val toIdx = list.indexOfFirst { it.id == toId }
        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
            val item = list.removeAt(fromIdx)
            list.add(toIdx, item)
            persistence.saveWidgets(list)
            st.copy(widgets = list)
        } else st
    }
}

fun LauncherViewModel.moveWidgetToPage(id: String, targetPageId: String, targetPageTitle: String? = null) {
    _uiState.update { st ->
        val next = st.widgets.map {
            if (it.id == id) it.copy(pageId = targetPageId, enabled = true) else it
        }
        persistence.saveWidgets(next)
        st.copy(widgets = next)
    }
    if (!targetPageTitle.isNullOrBlank()) {
        showToast("Widget movido a $targetPageTitle", "ok")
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (code, out) = runCatching { com.browknow.launcher.platform.BrowKnowNative.testProotVersion(ctx) }
            .getOrElse { 126 to (it.message ?: "Error invocando libproot.so") }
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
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
    distroJob = viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (ok, msg) = runCatching {
            com.browknow.launcher.platform.LinuxDistroManager.downloadAndInstall(ctx, item) { prog ->
                _uiState.update { it.copy(distroInstall = prog) }
            }
        }.getOrElse { false to (it.message ?: "Error descargando rootfs") }
        val snap = runCatching { AndroidSystemBridge(ctx).probeDevice() }.getOrNull()
        val meta = runCatching { com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx) }.getOrNull()
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realDevice = snap ?: it.realDevice, installedDistroMeta = meta) }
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val ok = runCatching { com.browknow.launcher.platform.LinuxDistroManager.deleteInstalledRootfs(ctx) }.getOrDefault(false)
        val snap = runCatching { AndroidSystemBridge(ctx).probeDevice() }.getOrNull()
        withContext(Dispatchers.Main) {
            _uiState.update {
                it.copy(
                    realDevice = snap ?: it.realDevice,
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
    distroJob = viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (ok, msg) = runCatching {
            com.browknow.launcher.platform.BrowKnowNative.importRootfsArchive(ctx, uri) { prog ->
                _uiState.update { it.copy(distroInstall = prog) }
            }
        }.getOrElse { false to (it.message ?: "Error importando rootfs") }
        val snap = runCatching { AndroidSystemBridge(ctx).probeDevice() }.getOrNull()
        val meta = runCatching { com.browknow.launcher.platform.LinuxDistroManager.readInstalledMeta(ctx) }.getOrNull()
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(realDevice = snap ?: it.realDevice, installedDistroMeta = meta) }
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
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (code, out) = runCatching { com.browknow.launcher.platform.BrowKnowNative.execInDebianRootfs(ctx, clean) }
            .getOrElse { 126 to (it.message ?: "Error ejecutando proot") }
        withContext(Dispatchers.Main) {
            val newLines = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
            _uiState.update { st ->
                st.copy(terminalLines = (st.terminalLines + newLines).takeLast(160))
            }
        }
    }
}
