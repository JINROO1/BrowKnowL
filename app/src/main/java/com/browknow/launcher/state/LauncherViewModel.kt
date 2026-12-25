package com.browknow.launcher.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.ApiLevel
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.AspectPreviewPreset
import com.browknow.launcher.bridge.ComplianceEngine
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.bridge.DeviceCaps
import com.browknow.launcher.bridge.DiagnosticsEngine
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.EnginePhase
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.bridge.LauncherConfig
import com.browknow.launcher.bridge.MigrateStep
import com.browknow.launcher.bridge.NotificationItem
import com.browknow.launcher.bridge.PhoneState
import com.browknow.launcher.bridge.SeedData
import com.browknow.launcher.bridge.SelinuxMode
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.bridge.ShizukuPermission
import com.browknow.launcher.bridge.SoundAndHaptics
import com.browknow.launcher.bridge.TerminalEffect
import com.browknow.launcher.bridge.TerminalEngine
import com.browknow.launcher.bridge.TerminalLine
import com.browknow.launcher.bridge.ToastItem
import com.browknow.launcher.bridge.UserNsProbe
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.bridge.computePrivilegeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    internal val persistence = LauncherPersistence(application)
    internal val ptyManager = com.browknow.launcher.platform.PtySessionManager(viewModelScope)
    private val sound = SoundAndHaptics(application)
    private var nextId = 100L
    private var migrationJob: Job? = null
    internal var distroJob: Job? = null
    private var tickerJob: Job? = null
    internal val bgExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFmtEs = SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("es-ES"))
    private val dateFmtEn = SimpleDateFormat("EEE, MMM d", Locale.US)
    private val timeFmtLock = Any()

    internal fun formatTimeSafe(date: Date = Date()): String =
        synchronized(timeFmtLock) { runCatching { timeFmt.format(date) }.getOrDefault("--:--") }

    internal fun formatDateSafe(date: Date = Date()): String =
        synchronized(timeFmtLock) {
            val lang = com.browknow.launcher.platform.AppI18n.currentResolvedLanguage(getApplication())
            val fmt = if (lang == com.browknow.launcher.platform.ResolvedLanguage.EN) dateFmtEn else dateFmtEs
            val fallback = if (lang == com.browknow.launcher.platform.ResolvedLanguage.EN) "Today" else "Hoy"
            runCatching { fmt.format(date).replaceFirstChar { it.uppercase() } }.getOrDefault(fallback)
        }

    internal val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        runCatching { initRealDeviceIntegration() }
        startUnifiedTicker()
        viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
            withContext(Dispatchers.Main) {
                if (com.browknow.launcher.platform.BrowKnowNative.isLoaded()) {
                    startPtyInSession(_uiState.value.activeTerminalSessionId)
                }
            }
        }
    }

    private fun loadInitialState(): LauncherUiState {
        val cfg = persistence.loadConfig()
        val (caps, savedEngine) = persistence.loadDeviceCaps()
        val priv = computePrivilegeState(caps, savedEngine)
        val safeEngine = if (savedEngine == Engine.CHROOT && !priv.canChroot) Engine.PROOT else savedEngine
        val installedNames = persistence.loadInstalledPackages()
        val pkgs = if (installedNames != null) {
            SeedData.packages.map { it.copy(installed = it.name in installedNames) }
        } else SeedData.packages
        val notes = persistence.loadNotes() ?: SeedData.notes
        val dock = persistence.loadDock()?.ifEmpty { SeedData.initialDock } ?: SeedData.initialDock
        val views = persistence.loadViews() ?: listOf(
            com.browknow.launcher.bridge.SavedPkgView("v1", "Requieren root", "", "Todas", 2),
            com.browknow.launcher.bridge.SavedPkgView("v2", "Actualizables", "", "Actualizar", -1)
        )
        return LauncherUiState(
            config = cfg,
            caps = caps,
            engine = safeEngine,
            packages = pkgs,
            notes = notes,
            dockApps = dock,
            savedPkgViews = views,
            clockTime = formatTimeSafe(),
            clockDate = formatDateSafe(),
            onboardingVisible = !persistence.loadOnboardingCompleted(),
            onboardingStep = 0,
            pinnedDeviceApps = persistence.loadPinnedDeviceApps(),
            hiddenInternalApps = persistence.loadHiddenInternalApps(),
            hiddenDeviceApps = persistence.loadHiddenDeviceApps(),
            folders = persistence.loadFolders(),
            biometricLockedApps = persistence.loadBiometricLockedApps(),
            biometricUnlockEnabled = persistence.loadBiometricUnlockEnabled()
        )
    }

    internal fun genId(): Long = ++nextId

    internal fun playSound(kind: String) {
        val s = _uiState.value
        sound.play(kind, s.config.soundEnabled, s.phone.dnd, s.config.hapticsEnabled)
    }

    fun showToast(
        message: String,
        kind: String = "info",
        undoLabel: String? = null,
        onUndo: (() -> Unit)? = null
    ) {
        val id = genId()
        val lang = com.browknow.launcher.platform.AppI18n.currentResolvedLanguage(getApplication())
        val localizedMsg = com.browknow.launcher.platform.AppI18n.tr(message, lang)
        val localizedUndo = undoLabel?.let { com.browknow.launcher.platform.AppI18n.tr(it, lang) }
        _uiState.update { st ->
            st.copy(toasts = (st.toasts + ToastItem(id, localizedMsg, kind, localizedUndo, onUndo)).takeLast(3))
        }
        viewModelScope.launch {
            delay(if (onUndo != null) 4600L else 3000L)
            dismissToast(id)
        }
    }

    fun dismissToast(id: Long) {
        _uiState.update { st -> st.copy(toasts = st.toasts.filterNot { it.id == id }) }
    }

    private fun startUnifiedTicker() {
        tickerJob?.cancel()
        val bridge = com.browknow.launcher.platform.AndroidSystemBridge(getApplication())
        tickerJob = viewModelScope.launch(bgExceptionHandler) {
            var ticks = 0L
            var (prevRx, prevTx) = runCatching { bridge.readTrafficBytes() }.getOrDefault(0L to 0L)
            var prevSampleTimeMs = System.currentTimeMillis()
            while (true) {
                delay(500L)
                ticks++
                val result = runCatching {
                    val now = Date()
                    val nowMs = System.currentTimeMillis()
                    val stSnapshot = _uiState.value
                    val secTick = ticks % 2L == 0L
                    val shouldSample = !stSnapshot.telemetryPaused && (stSnapshot.telemetryIntervalMs <= 500L || secTick)

                    val sampledTelemetry = if (shouldSample) {
                        val elapsedSec = ((nowMs - prevSampleTimeMs) / 1000f).coerceAtLeast(0.25f)
                        val (curRx, curTx) = runCatching { bridge.readTrafficBytes() }.getOrDefault(prevRx to prevTx)
                        val downKbps = if (curRx >= prevRx) ((curRx - prevRx) / 1024f / elapsedSec) else 0f
                        val upKbps = if (curTx >= prevTx) ((curTx - prevTx) / 1024f / elapsedSec) else 0f
                        prevRx = curRx
                        prevTx = curTx
                        prevSampleTimeMs = nowMs

                        val (usedMb, appHeapMb, totalMb) = runCatching { bridge.readMemoryMb() }.getOrDefault(Triple(0f, 0f, 4096f))
                        val cpuLoad = runCatching { bridge.readAppCpuLoadPct() }.getOrDefault(0f)
                        val radios = runCatching { bridge.readLiveRadios() }.getOrNull()
                        val sample = com.browknow.launcher.bridge.TelemetrySample(
                            cpuCores = listOf(cpuLoad, (cpuLoad * 0.92f).coerceIn(0f, 100f), (cpuLoad * 0.78f).coerceIn(0f, 100f), (cpuLoad * 0.65f).coerceIn(0f, 100f)),
                            ramUsedMb = usedMb,
                            ramCacheMb = appHeapMb,
                            ramTotalMb = totalMb,
                            netDownKbps = downKbps,
                            netUpKbps = upKbps,
                            tempC = radios?.batteryTempC ?: 30f
                        )
                        sample to radios
                    } else null

                    _uiState.update { st ->
                        val newUptime = if (secTick && st.engineRunning) st.uptimeSec + 1L else st.uptimeSec
                        val newStopwatch = if (st.stopwatchRunning) st.stopwatchMs + 500L else st.stopwatchMs
                        val trackCount = st.tracks.size.coerceAtLeast(1)
                        val currentIdx = st.currentTrackIndex.coerceIn(0, trackCount - 1)
                        val trDuration = (st.tracks.getOrNull(currentIdx)?.durationSec?.toFloat() ?: 180f).coerceAtLeast(1f)
                        val newMusicProgress = if (st.musicPlaying) {
                            if (st.musicProgressSec + 0.5f >= trDuration) 0f else st.musicProgressSec + 0.5f
                        } else st.musicProgressSec
                        val nextTrackIdx = if (st.musicPlaying && st.musicProgressSec + 0.5f >= trDuration) {
                            (currentIdx + 1) % trackCount
                        } else currentIdx

                        val newHistory = if (sampledTelemetry != null) {
                            (st.telemetryHistory + sampledTelemetry.first).takeLast(28)
                        } else st.telemetryHistory

                        val radios = sampledTelemetry?.second
                        val updatedPhone = if (radios != null) {
                            st.phone.copy(
                                batteryLevel = radios.batteryLevel,
                                charging = radios.batteryCharging,
                                wifi = radios.wifiConnected,
                                data = radios.cellularConnected,
                                bt = radios.btEnabled,
                                airplane = radios.airplaneMode
                            )
                        } else st.phone

                        st.copy(
                            clockTime = formatTimeSafe(now),
                            clockDate = formatDateSafe(now),
                            uptimeSec = newUptime,
                            stopwatchMs = newStopwatch,
                            musicProgressSec = newMusicProgress,
                            currentTrackIndex = nextTrackIdx,
                            telemetryHistory = newHistory,
                            phone = updatedPhone
                        )
                    }
                    if (ticks % 6L == 0L && (stSnapshot.activeApp == AppId.MONITOR || stSnapshot.activeApp == AppId.SESSION)) {
                        refreshRealMonitorData(silent = true)
                    }
                }
                val ex = result.exceptionOrNull()
                if (ex is kotlinx.coroutines.CancellationException) throw ex
            }
        }
    }

    // ---- Shell & Navigation ----
    fun openApp(app: AppId) {
        playSound("tap")
        _uiState.update { st ->
            st.copy(
                activeApp = app,
                drawerOpen = false,
                shadeOpen = false,
                recentsOpen = false,
                paletteOpen = false,
                contextMenuApp = null,
                recentApps = (listOf(app) + st.recentApps.filterNot { it == app }).take(6)
            )
        }
    }

    fun closeOverlaysOrBack(): Boolean {
        val st = _uiState.value
        return when {
            st.openFolderId != null -> { _uiState.update { it.copy(openFolderId = null) }; true }
            st.contextMenuApp != null -> { _uiState.update { it.copy(contextMenuApp = null) }; true }
            st.elevationModalPkg != null -> { _uiState.update { it.copy(elevationModalPkg = null) }; true }
            st.showShizukuPermDialog -> { _uiState.update { it.copy(showShizukuPermDialog = false) }; true }
            st.showRootDialog -> { _uiState.update { it.copy(showRootDialog = false) }; true }
            st.widgetConfigOpen -> { _uiState.update { it.copy(widgetConfigOpen = false) }; true }
            st.exportedJsonPreview != null -> { _uiState.update { it.copy(exportedJsonPreview = null) }; true }
            st.paletteOpen -> { _uiState.update { it.copy(paletteOpen = false) }; true }
            st.studioOpen -> { _uiState.update { it.copy(studioOpen = false) }; true }
            st.shadeOpen -> { _uiState.update { it.copy(shadeOpen = false) }; true }
            st.recentsOpen -> { _uiState.update { it.copy(recentsOpen = false) }; true }
            st.drawerOpen -> { _uiState.update { it.copy(drawerOpen = false) }; true }
            st.splitSecondaryApp != null -> { _uiState.update { it.copy(splitSecondaryApp = null) }; true }
            st.activeApp != null -> { _uiState.update { it.copy(activeApp = null) }; true }
            else -> false
        }
    }

    fun goHome() {
        playSound("tap")
        _uiState.update {
            it.copy(
                activeApp = null,
                splitSecondaryApp = null,
                drawerOpen = false,
                shadeOpen = false,
                recentsOpen = false,
                paletteOpen = false,
                contextMenuApp = null,
                openFolderId = null
            )
        }
    }

    fun setShadeOpen(open: Boolean) { _uiState.update { it.copy(shadeOpen = open, drawerOpen = false, recentsOpen = false) } }
    fun setDrawerOpen(open: Boolean) { _uiState.update { it.copy(drawerOpen = open, shadeOpen = false, recentsOpen = false) } }
    fun setRecentsOpen(open: Boolean) {
        _uiState.update { it.copy(recentsOpen = open, shadeOpen = false, drawerOpen = false) }
        if (open) refreshRealRecents()
    }
    fun setPaletteOpen(open: Boolean) { _uiState.update { it.copy(paletteOpen = open) } }
    fun setStudioOpen(open: Boolean) { _uiState.update { it.copy(studioOpen = open) } }
    fun setLocked(locked: Boolean) {
        if (!locked) playSound("unlock")
        _uiState.update { it.copy(locked = locked, shadeOpen = false, drawerOpen = false, paletteOpen = false) }
    }
    fun setContextMenuApp(app: AppId?) { _uiState.update { it.copy(contextMenuApp = app) } }
    fun setEngineTab(tab: Int) { _uiState.update { it.copy(engineTab = tab) } }
    fun setSettingsTab(tab: Int) { _uiState.update { it.copy(settingsTab = tab) } }
    fun setSplitApp(app: AppId) {
        val current = _uiState.value.activeApp ?: AppId.TERMINAL
        val primary = if (current == app) AppId.ENGINE else current
        _uiState.update {
            it.copy(
                activeApp = primary,
                splitSecondaryApp = app,
                drawerOpen = false,
                shadeOpen = false,
                contextMenuApp = null,
                recentApps = (listOf(app, primary) + it.recentApps.filterNot { r -> r == app || r == primary }).take(6)
            )
        }
        showToast("Pantalla dividida: ${primary.shortTitle} + ${app.shortTitle}", "info")
    }
    fun closeSplit() { _uiState.update { it.copy(splitSecondaryApp = null) } }
    fun updateSplitRatio(ratio: Float) { _uiState.update { it.copy(splitRatio = ratio.coerceIn(0.2f, 0.8f)) } }

    fun togglePinToDock(app: AppId) {
        _uiState.update { st ->
            val nextDock = if (app in st.dockApps) {
                if (st.dockApps.size > 1) st.dockApps - app else st.dockApps
            } else {
                (st.dockApps + app).take(5)
            }
            persistence.saveDock(nextDock)
            st.copy(dockApps = nextDock, contextMenuApp = null)
        }
        showToast("Dock actualizado", "ok")
    }

    fun dismissNotification(id: String) {
        _uiState.update { it.copy(notifications = it.notifications.filterNot { n -> n.id == id }) }
    }

    fun clearNotifications() {
        val snapshot = _uiState.value.notifications
        if (snapshot.isEmpty()) return
        _uiState.update { it.copy(notifications = emptyList()) }
        showToast("Avisos limpiados", "info", "Deshacer") {
            _uiState.update { it.copy(notifications = snapshot) }
        }
    }

    // ---- Config & Device Caps (Studio + Settings) ----
    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        _uiState.update { st ->
            val next = transform(st.config)
            persistence.saveConfig(next)
            st.copy(config = next)
        }
    }

    fun updateCaps(transform: (DeviceCaps) -> DeviceCaps) {
        val prevEngine = _uiState.value.engine
        val nextCaps = transform(_uiState.value.caps)
        val nextPriv = computePrivilegeState(nextCaps, prevEngine)
        var reverted = false
        val safeEngine = if (prevEngine == Engine.CHROOT && !nextPriv.canChroot) {
            reverted = true
            Engine.PROOT
        } else prevEngine

        _uiState.update { st ->
            val updatedNodes = if (reverted) {
                appendEngineLog(st.fsNodes, "REVERSIÓN automática chroot → proot: ${nextPriv.blockReason ?: "privilegio perdido"}")
            } else st.fsNodes
            persistence.saveDeviceCaps(nextCaps, safeEngine)
            st.copy(
                caps = nextCaps,
                engine = safeEngine,
                enginePhase = if (reverted) EnginePhase.REVERTED else st.enginePhase,
                fsNodes = updatedNodes
            )
        }
        if (reverted) {
            playSound("err")
            showToast("Revertido a proot: ${nextPriv.blockReason ?: "privilegios insuficientes"}", "warn")
        }
    }

    internal fun appendEngineLog(nodes: List<FsNode>, line: String): List<FsNode> {
        val ts = formatTimeSafe()
        return nodes.map { node ->
            if (node.path == "/var/log/engine.log") {
                node.copy(content = node.content + "\n[$ts:00] $line")
            } else node
        }
    }

    // ---- Privileges: Root & Shizuku (§6, §10) ----
    fun requestRootDialog() {
        val caps = _uiState.value.caps
        if (!caps.rootPresent) {
            showToast("Binario su no detectado. Activa 'Root presente' en Estudio o usa Shizuku.", "warn")
            return
        }
        _uiState.update { it.copy(showRootDialog = true) }
    }

    fun resolveRootDialog(grant: Boolean) {
        _uiState.update { it.copy(showRootDialog = false) }
        if (grant) {
            playSound("grant")
            updateCaps { it.copy(rootGranted = true) }
            showToast("Superusuario concedido (uid 0)", "ok")
        } else {
            playSound("err")
            updateCaps { it.copy(rootGranted = false) }
            showToast("Solicitud root denegada", "warn")
        }
    }

    fun revokeRoot() {
        updateCaps { it.copy(rootGranted = false) }
        showToast("Root revocado", "info")
    }

    fun shizukuInstall() {
        val ctx = getApplication<Application>()
        val live = com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx)
        if (live.installed) {
            val opened = com.browknow.launcher.platform.AndroidSystemBridge(ctx).openShizukuApp()
            updateCaps { it.copy(shizukuInstalled = true, shizukuRunning = live.binderAlive, shizukuBound = live.permissionGranted) }
            showToast(if (opened) "Shizuku instalado; abriendo app..." else "Shizuku detectado en el sistema", "ok")
        } else {
            val launched = com.browknow.launcher.platform.ShizukuBridge.openInstallPage(ctx)
            showToast(if (launched) "Abriendo página oficial de Shizuku..." else "Instala moe.shizuku.privileged.api", "info")
        }
    }

    fun shizukuStart(mode: ShizukuMode) {
        if (_uiState.value.shizukuBusy) return
        val ctx = getApplication<Application>()
        val caps = _uiState.value.caps
        val bridge = com.browknow.launcher.platform.AndroidSystemBridge(ctx)

        val current = com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx)
        if (current.binderAlive) {
            val detectedMode = if (current.uid == 0) ShizukuMode.ROOT else ShizukuMode.ADB
            updateCaps {
                it.copy(
                    shizukuInstalled = true,
                    shizukuRunning = true,
                    shizukuMode = detectedMode,
                    shizukuApi = current.apiVersion,
                    shizukuPermission = if (current.permissionGranted) ShizukuPermission.GRANTED else ShizukuPermission.NONE,
                    shizukuBound = current.permissionGranted
                )
            }
            _uiState.update { it.copy(shizukuStatusMsg = "Binder activo · uid=${current.uid}") }
            showToast("Shizuku activo (uid=${current.uid})", "ok")
            return
        }

        if (mode == ShizukuMode.ROOT) {
            if (!caps.rootPresent) {
                showToast("Binario su no detectado para iniciar Shizuku con root.", "err")
                return
            }
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
                _uiState.update { it.copy(shizukuBusy = true, shizukuStatusMsg = "Buscando starter de Shizuku vía su...") }
                val starterCmd = "pm path moe.shizuku.privileged.api | sed 's/package://' | head -n1 | xargs -r dirname | xargs -r -I{} find {} -name '*shizuku*' 2>/dev/null; /data/adb/shizuku/starter 2>/dev/null || true"
                val (_, out) = runCatching { bridge.execRealShell(starterCmd, useRoot = true, timeoutMs = 6000L) }.getOrDefault(-1 to "")
                delay(700L)
                val post = runCatching { com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx) }
                    .getOrDefault(com.browknow.launcher.platform.ShizukuBridge.state.value)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _uiState.update { it.copy(shizukuBusy = false) }
                    if (post.binderAlive) {
                        updateCaps { it.copy(shizukuInstalled = true, shizukuRunning = true, shizukuMode = ShizukuMode.ROOT) }
                        playSound("ok")
                        showToast("Shizuku iniciado vía root", "ok")
                    } else {
                        bridge.openShizukuApp()
                        _uiState.update { it.copy(shizukuStatusMsg = "Abre Shizuku y pulsa Iniciar (root)") }
                        showToast("Abre Shizuku y concede root (${out.take(40)})", "info")
                    }
                }
            }
            return
        }

        if (!current.installed) {
            com.browknow.launcher.platform.ShizukuBridge.openInstallPage(ctx)
            showToast("Instala primero la app Shizuku oficial.", "warn")
            return
        }
        bridge.openShizukuApp()
        _uiState.update { it.copy(shizukuStatusMsg = "Inicia Shizuku por Depuración inalámbrica ADB y vuelve aquí") }
        showToast("Abriendo Shizuku · inicia el servicio por ADB", "info")
    }

    fun shizukuRequestPermission() {
        val ctx = getApplication<Application>()
        val live = com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx)
        if (!live.binderAlive) {
            showToast("Inicia primero el servicio Shizuku en el dispositivo.", "warn")
            return
        }
        val (ok, msg) = com.browknow.launcher.platform.ShizukuBridge.requestPermission()
        if (ok) {
            val post = com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx)
            if (post.permissionGranted) {
                updateCaps {
                    it.copy(
                        shizukuInstalled = true,
                        shizukuRunning = true,
                        shizukuPermission = ShizukuPermission.GRANTED,
                        shizukuBound = true,
                        shizukuMode = if (post.uid == 0) ShizukuMode.ROOT else ShizukuMode.ADB
                    )
                }
                playSound("grant")
            }
        }
        showToast(msg, if (ok) "ok" else "warn")
    }

    fun resolveShizukuPermission(grant: Boolean) {
        _uiState.update { it.copy(showShizukuPermDialog = false) }
        if (grant) {
            shizukuRequestPermission()
        } else {
            playSound("err")
            updateCaps { it.copy(shizukuPermission = ShizukuPermission.DENIED, shizukuBound = false) }
            showToast("Permiso Shizuku denegado", "warn")
        }
    }

    fun shizukuUnbind() {
        updateCaps { it.copy(shizukuPermission = ShizukuPermission.NONE, shizukuBound = false) }
        showToast("Vínculo Shizuku desactivado en BrowKnow", "info")
    }

    fun shizukuStop() {
        val ctx = getApplication<Application>()
        val live = com.browknow.launcher.platform.ShizukuBridge.refreshStatus(ctx)
        if (live.binderAlive && _uiState.value.caps.rootGranted) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
                runCatching { com.browknow.launcher.platform.AndroidSystemBridge(ctx).execRealShell("pkill -f shizuku_server || true", useRoot = true) }
            }
        } else {
            com.browknow.launcher.platform.AndroidSystemBridge(ctx).openShizukuApp()
        }
        updateCaps { it.copy(shizukuRunning = false, shizukuBound = false, shizukuPermission = ShizukuPermission.NONE) }
        showToast("Servicio Shizuku detenido", "info")
    }

    // ---- Engine Migration State Machine (§9) ----
    fun migrateEngine(target: Engine, autoInstallPending: String? = null) {
        if (migrationJob?.isActive == true) return
        val st = _uiState.value
        val priv = st.privilege

        if (target == Engine.CHROOT && !priv.canChroot) {
            playSound("err")
            _uiState.update {
                it.copy(
                    enginePhase = EnginePhase.BLOCKED,
                    migrationLog = listOf("BLOQUEADO: ${priv.blockReason ?: "sin privilegios"}")
                )
            }
            showToast(priv.blockReason ?: "chroot bloqueado", "err")
            return
        }
        if (target == Engine.CHROOT && !st.caps.execFromDataAllowed) {
            playSound("err")
            _uiState.update {
                it.copy(
                    enginePhase = EnginePhase.BLOCKED,
                    migrationLog = listOf(
                        "ERROR W^X / SELinux: execute_no_trans denegado sobre app_data_file.",
                        "Mitigación: empaquetar binarios como lib*.so en jniLibs (nativeLibraryDir)."
                    ),
                    fsNodes = appendEngineLog(it.fsNodes, "Migración a chroot fallida por W^X / SELinux")
                )
            }
            showToast("Fallo W^X: execFromDataAllowed=false. Usa lib*.so en jniLibs.", "err")
            return
        }

        val labels = if (target == Engine.CHROOT) {
            listOf(
                "Verificar privilegios (uid=${priv.uid})",
                "Detener servicios temporales",
                if (priv.uid == 0) "mount -o bind rootfs → /" else "unshare -Ur (namespace usuario)",
                "Montar /proc, /sys, /dev, /dev/pts",
                "Bind /sdcard → /mnt/android",
                "pivot_root + reconectar wayland-bridge"
            )
        } else {
            listOf(
                "Detener servicios del contenedor",
                "umount -l puntos bind activos",
                "Liberar namespaces",
                "Iniciar proot -r rootfs -b /sdcard -0",
                "Reactivar sshd y wayland-bridge"
            )
        }

        migrationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    enginePhase = EnginePhase.MIGRATING,
                    migrationSteps = labels.mapIndexed { idx, lbl -> MigrateStep(idx, labels.size, lbl, active = idx == 0) },
                    migrationLog = listOf("Iniciando migración ${st.engine.label} → ${target.label}...")
                )
            }
            for (i in labels.indices) {
                delay(380L)
                playSound("tap")
                _uiState.update { cur ->
                    cur.copy(
                        migrationSteps = cur.migrationSteps.mapIndexed { idx, step ->
                            step.copy(done = idx <= i, active = idx == i + 1)
                        },
                        migrationLog = cur.migrationLog + "✓ [${i + 1}/${labels.size}] ${labels[i]}"
                    )
                }
            }
            _uiState.update { cur ->
                persistence.saveDeviceCaps(cur.caps, target)
                cur.copy(
                    engine = target,
                    engineRunning = true,
                    enginePhase = EnginePhase.RUNNING,
                    elevationModalPkg = null,
                    fsNodes = appendEngineLog(cur.fsNodes, "Migración completada → ${computePrivilegeState(cur.caps, target).engineLabel.text} (uid=${priv.uid})")
                )
            }
            playSound("ok")
            showToast("Motor activo: ${_uiState.value.privilege.engineLabel.text}", "ok")
            val pending = autoInstallPending ?: _uiState.value.pendingInstallPkg
            if (pending != null) {
                _uiState.update { it.copy(pendingInstallPkg = null) }
                requestInstallPackage(pending)
            }
        }
    }

    fun toggleEngineRunning(run: Boolean) {
        _uiState.update {
            it.copy(
                engineRunning = run,
                enginePhase = if (run) EnginePhase.RUNNING else EnginePhase.IDLE,
                fsNodes = appendEngineLog(it.fsNodes, if (run) "Contenedor Debian iniciado" else "Contenedor Debian detenido")
            )
        }
        playSound(if (run) "ok" else "tap")
        showToast(if (run) "Debian 13 iniciado" else "Debian 13 detenido", if (run) "ok" else "info")
    }

    // ---- Diagnostics Probes ----
    fun runProbe(id: String) {
        val st = _uiState.value
        val result = DiagnosticsEngine.runProbe(id, st.caps, st.engine, st.privilege)
        _uiState.update { cur ->
            cur.copy(probes = cur.probes.map { if (it.id == id) result else it })
        }
        playSound(if (result.status?.symbol == "✕") "err" else "tap")
    }

    fun runAllProbes() {
        viewModelScope.launch {
            DiagnosticsEngine.probeDefinitions.forEach { (id, _) ->
                _uiState.update { cur ->
                    cur.copy(probes = cur.probes.map { if (it.id == id) it.copy(running = true) else it })
                }
                delay(120L)
                runProbe(id)
            }
            showToast("11 sondas completadas", "ok")
        }
    }

    // ---- Phone Controls (real Android APIs with graceful permission fallback) ----
    fun setBrightness(v: Float) {
        val clamped = v.coerceIn(0.05f, 1f)
        _uiState.update { it.copy(phone = it.phone.copy(brightness = clamped)) }
        com.browknow.launcher.platform.AndroidSystemBridge(getApplication()).setSystemBrightness(clamped)
    }

    fun setVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        _uiState.update { it.copy(phone = it.phone.copy(volume = clamped)) }
        com.browknow.launcher.platform.AndroidSystemBridge(getApplication()).setSystemVolume(clamped)
    }

    fun setRotationMode(m: String) {
        _uiState.update { it.copy(phone = it.phone.copy(rotationMode = m)) }
        val ok = com.browknow.launcher.platform.AndroidSystemBridge(getApplication()).setSystemRotation(m)
        if (!ok) showToast("Concede WRITE_SETTINGS en Ajustes → Permisos para cambiar rotación real.", "warn")
    }

    fun setTimeoutSec(s: Int) { _uiState.update { it.copy(phone = it.phone.copy(timeoutSec = s)) } }

    fun togglePhoneControl(key: String, on: Boolean) {
        val bridge = com.browknow.launcher.platform.AndroidSystemBridge(getApplication())
        val st = _uiState.value
        val useRoot = st.caps.rootGranted && st.caps.rootPresent
        val useShizuku = st.caps.shizukuRunning && st.caps.shizukuBound
        when (key) {
            "torch" -> {
                val ok = bridge.setTorch(on)
                if (!ok) showToast("Linterna no disponible en este dispositivo.", "warn")
            }
            "dnd" -> {
                val ok = bridge.setDnd(on)
                if (!ok) showToast("Concede acceso No molestar en Ajustes → Permisos.", "warn")
            }
            "wifi", "bt", "data", "airplane", "hotspot", "location", "saver" -> {
                val msg = bridge.openSystemPanelForRadio(key, useRoot = useRoot, useShizuku = useShizuku, on = on)
                showToast(msg, if (useRoot || useShizuku) "ok" else "info")
            }
        }
        playSound("tap")
        _uiState.update { st ->
            val p = st.phone
            val np = when (key) {
                "wifi" -> p.copy(wifi = on)
                "bt" -> p.copy(bt = on)
                "data" -> p.copy(data = on)
                "airplane" -> p.copy(airplane = on)
                "hotspot" -> p.copy(hotspot = on)
                "dnd" -> p.copy(dnd = on)
                "torch" -> p.copy(torch = on)
                "location" -> p.copy(location = on)
                "saver" -> p.copy(saver = on)
                "charging" -> p.copy(charging = on)
                else -> p
            }
            st.copy(phone = np)
        }
    }

    // ---- Export & Reset ----
    fun exportComplianceReport() {
        val st = _uiState.value
        val rows = ComplianceEngine.evaluate(st.caps.api, st.caps, st.privilege)
        val json = ComplianceEngine.exportJson(st.caps.api, st.caps, st.privilege, rows)
        _uiState.update { it.copy(exportedJsonPreview = json) }
        playSound("ok")
    }

    fun dismissExportPreview() { _uiState.update { it.copy(exportedJsonPreview = null) } }

    fun randomizeAppearance() {
        val walls = WallpaperPreset.entries
        val accents = AccentPreset.entries
        updateConfig {
            it.copy(
                wallpaper = walls.filterNot { w -> w == it.wallpaper }.random(),
                accent = accents.filterNot { a -> a == it.accent }.random()
            )
        }
        showToast("Estilo aleatorio aplicado", "ok")
    }

    fun resetAll() {
        persistence.clearAll()
        _uiState.update {
            LauncherUiState(
                clockTime = formatTimeSafe(),
                clockDate = formatDateSafe()
            )
        }
        playSound("ok")
        showToast("BrowKnow Launcher restablecido", "info")
    }

    override fun onCleared() {
        ptyManager.stopAll()
        tickerJob?.cancel()
        migrationJob?.cancel()
        distroJob?.cancel()
        sound.release()
        super.onCleared()
    }
}
