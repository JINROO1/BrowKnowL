package com.browknow.launcher.apps

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.AptPackageManager
import com.browknow.launcher.platform.BrowKnowForegroundService
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.DesktopEnvironment
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LinuxAudioBridge
import com.browknow.launcher.platform.LinuxShortcut
import com.browknow.launcher.platform.LinuxShortcutKind
import com.browknow.launcher.platform.PerformanceProfile
import com.browknow.launcher.platform.PerformanceTuner
import com.browknow.launcher.platform.PublicMediaStore
import com.browknow.launcher.platform.RealNotificationBus
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.platform.VncLaunchScriptBuilder
import com.browknow.launcher.platform.VncProfile
import com.browknow.launcher.platform.VncProfilesStore
import com.browknow.launcher.platform.VncResolutionHelper
import com.browknow.launcher.platform.VncSessionStats
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val ResolutionPresets = listOf("1024x600", "1280x720", "1600x900", "1920x1080")
private val ScalePresets = listOf(1.0f to "1:1 Nativa", 0.75f to "0.75x", 0.5f to "0.5x")

@Composable
fun LinuxDesktopApp(
    state: LauncherUiState,
    onOpenSession: () -> Unit,
    onToast: (String, String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { RfbVncClient() }

    val rootfs = remember { BrowKnowNative.rootfsDir(ctx) }
    val rootfsInstalled = state.realDevice?.rootfsInstalled == true || AptPackageManager.isRootfsReady(ctx)

    var selectedEnv by remember { mutableStateOf(DesktopEnvironment.FLUXBOX) }
    var x11Installed by remember(rootfsInstalled) {
        mutableStateOf(isXvncAvailable(rootfs))
    }
    var envInstalled by remember(rootfsInstalled, selectedEnv) {
        mutableStateOf(File(rootfs, selectedEnv.checkBinary).exists())
    }

    var profiles by remember { mutableStateOf(VncProfilesStore.load(ctx)) }
    var host by remember { mutableStateOf("127.0.0.1") }
    var portText by remember { mutableStateOf("5901") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var resolution by remember { mutableStateOf("1280x720") }
    var autoFitScreen by remember { mutableStateOf(true) }
    var perfProfile by remember { mutableStateOf(LauncherExpansionStore.loadPerformanceProfile(ctx)) }
    val initialTuning = remember(perfProfile) {
        PerformanceTuner.recommendVncTuning(perfProfile, PerformanceTuner.readPowerTelemetry(ctx))
    }
    var resolutionScale by remember { mutableFloatStateOf(initialTuning.scaleFactor) }
    var autoFullscreenOnConnect by remember { mutableStateOf(true) }
    var linuxAudioEnabled by remember { mutableStateOf(LauncherExpansionStore.loadLinuxAudioEnabled(ctx)) }
    var vncFgsEnabled by remember { mutableStateOf(LauncherExpansionStore.loadVncFgsEnabled(ctx)) }
    var audioStatusMsg by remember { mutableStateOf("") }
    val audioBridge = remember { LinuxAudioBridge() }
    var viewportW by remember { mutableIntStateOf(0) }
    var viewportH by remember { mutableIntStateOf(0) }

    var installBusy by remember { mutableStateOf(false) }
    var installLogs by remember { mutableStateOf<List<String>>(emptyList()) }
    var startingServer by remember { mutableStateOf(false) }
    var vncProcess by remember { mutableStateOf<Process?>(null) }
    var startupJob by remember { mutableStateOf<Job?>(null) }
    var vncServerRunning by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var sessionActive by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Listo para iniciar o conectar escritorio X11/VNC") }

    var frameBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var stats by remember { mutableStateOf(VncSessionStats(width = 1280, height = 720)) }
    var lastRemoteClip by remember { mutableStateOf("") }
    var autoReconnectEnabled by remember { mutableStateOf(true) }
    var userInitiatedDisconnect by remember { mutableStateOf(false) }
    var reconnectAttempts by remember { mutableIntStateOf(0) }
    var reconnectJob by remember { mutableStateOf<Job?>(null) }
    var vncQualityMode by remember { mutableStateOf("BALANCED") }
    var extraSlots by remember { mutableStateOf<List<com.browknow.launcher.platform.VncSessionSlot>>(emptyList()) }
    var activeSlotId by remember { mutableStateOf("primary") }

    val allSlots = remember(extraSlots, connected, frameBitmap, stats, lastRemoteClip, statusMsg, host, portText) {
        val primary = com.browknow.launcher.platform.VncSessionSlot(
            id = "primary",
            label = "${host.ifBlank { "127.0.0.1" }}:${portText.ifBlank { "5901" }}",
            host = host,
            port = portText.toIntOrNull() ?: 5901,
            client = client,
            connected = connected,
            frameBitmap = frameBitmap,
            stats = stats,
            lastRemoteClip = lastRemoteClip,
            statusMsg = statusMsg
        )
        listOf(primary) + extraSlots
    }

    var showXvncLog by remember { mutableStateOf(false) }
    var xvncLogText by remember { mutableStateOf("") }

    val screenResNow = remember(resolutionScale, viewportW, viewportH) {
        val (rawW, rawH) = if (viewportW > 0 && viewportH > 0) {
            viewportW to viewportH
        } else {
            readPhoneScreenResolutionPx(ctx)
        }
        VncResolutionHelper.computeDesktopResolution(rawW, rawH, scaleFactor = resolutionScale)
    }

    // Automatically resize running VNC desktop whenever phone rotates (portrait <-> landscape)
    LaunchedEffect(connected, autoFitScreen, isFullscreen, viewportW, viewportH, resolutionScale) {
        if (!connected || !autoFitScreen || viewportW <= 0 || viewportH <= 0) return@LaunchedEffect
        delay(380L)
        val (targetW, targetH) = VncResolutionHelper.computeDesktopResolution(
            rawWidth = viewportW,
            rawHeight = viewportH,
            scaleFactor = resolutionScale
        )
        if (!VncResolutionHelper.shouldResize(stats.width, stats.height, targetW, targetH)) {
            return@LaunchedEffect
        }
        val sentRfb = client.sendSetDesktopSize(targetW, targetH)
        val isLocal = host.trim() in setOf("127.0.0.1", "localhost", "::1")
        if (isLocal) {
            if (sentRfb) delay(550L)
            if (VncResolutionHelper.shouldResize(client.fbWidth, client.fbHeight, targetW, targetH)) {
                withContext(Dispatchers.IO) {
                    BrowKnowNative.execInDebianRootfs(
                        ctx,
                        VncLaunchScriptBuilder.buildResizeCommand(targetW, targetH, displayNum = 1),
                        timeoutMs = 5000L
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            startupJob?.cancel()
            audioBridge.stop()
            if (!vncFgsEnabled) {
                client.disconnect()
                extraSlots.forEach { it.client.disconnect() }
                runCatching { vncProcess?.destroyForcibly() }
            }
        }
    }

    // Listen for Stop X11 action from persistent notification
    LaunchedEffect(Unit) {
        RealNotificationBus.vncStopSignal.collect { ts ->
            if (ts > 0L) {
                startupJob?.cancel()
                startingServer = false
                audioBridge.stop()
                client.disconnect()
                connected = false
                sessionActive = false
                isFullscreen = false
                vncServerRunning = false
                runCatching { vncProcess?.destroyForcibly() }
                vncProcess = null
                statusMsg = "Servidor X11 detenido desde la notificación"
            }
        }
    }

    // Consume pending VNC profile requested from Home shortcut or Global Search
    LaunchedEffect(Unit) {
        val pending = LauncherExpansionStore.consumePendingVncProfile() ?: return@LaunchedEffect
        val matched = profiles.firstOrNull { it.id == pending || it.label == pending }
        if (matched != null) {
            host = matched.host
            portText = matched.port.toString()
            resolution = matched.resolution
            statusMsg = "Conectando acceso directo: ${matched.label}..."
            delay(150L)
            client.connect(
                scope = scope,
                host = matched.host,
                port = matched.port,
                password = password,
                onStatus = { msg -> statusMsg = msg; connected = client.connected },
                onFrame = { bmp, sessionStats ->
                    frameBitmap = bmp; stats = sessionStats; connected = true; sessionActive = true
                    if (autoFullscreenOnConnect) isFullscreen = true
                },
                onClipboardText = { lastRemoteClip = it },
                onDisconnected = { connected = false; statusMsg = it }
            )
        }
    }

    fun readXvncLogTail(): String = runCatching {
        val logFile = File(rootfs, "tmp/xvnc.log")
        if (!logFile.exists()) return@runCatching "Sin registro aún (/tmp/xvnc.log no existe)."
        val lines = logFile.readLines()
        if (lines.isEmpty()) "El archivo /tmp/xvnc.log está vacío." else lines.takeLast(24).joinToString("\n")
    }.getOrElse { err -> "No se pudo leer /tmp/xvnc.log: ${err.message}" }

    fun connectVnc() {
        val cleanHost = host.trim().ifEmpty { "127.0.0.1" }
        val port = portText.trim().toIntOrNull() ?: 5901
        if (!RfbVncClient.isValidHostAndPort(cleanHost, port)) {
            statusMsg = "Host o puerto inválido ($cleanHost:$port)"
            onToast("Revisa el host y puerto VNC (1–65535).", "warn")
            return
        }
        reconnectJob?.cancel()
        reconnectJob = null
        userInitiatedDisconnect = false
        client.connect(
            scope = scope,
            host = cleanHost,
            port = port,
            password = password,
            onStatus = { msg ->
                statusMsg = msg
                connected = client.connected
            },
            onFrame = { bmp, sessionStats ->
                val wasInactive = !sessionActive
                reconnectAttempts = 0
                frameBitmap = bmp
                stats = sessionStats
                connected = true
                sessionActive = true
                if (wasInactive && autoFullscreenOnConnect) {
                    isFullscreen = true
                }
            },
            onClipboardText = { remoteText ->
                lastRemoteClip = remoteText
            },
            onDisconnected = { reason ->
                connected = false
                if (autoReconnectEnabled && !userInitiatedDisconnect && reconnectAttempts < 3) {
                    val attempt = reconnectAttempts + 1
                    reconnectAttempts = attempt
                    val delayMs = 1000L shl (attempt - 1) // 1s, 2s, 4s
                    statusMsg = "$reason · Reintentando ($attempt/3) en ${delayMs / 1000}s..."
                    reconnectJob?.cancel()
                    reconnectJob = scope.launch {
                        delay(delayMs)
                        if (!userInitiatedDisconnect && !connected) {
                            connectVnc()
                        }
                    }
                } else {
                    statusMsg = reason
                }
            }
        )
    }

    fun disconnectViewer() {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
        client.disconnect()
        connected = false
        sessionActive = false
        isFullscreen = false
        statusMsg = "Sesión VNC cerrada"
    }

    fun captureDesktopScreenshot() {
        scope.launch(Dispatchers.IO) {
            val copy = client.getLatestBitmapCopy()
            if (copy == null) {
                withContext(Dispatchers.Main) {
                    onToast("No hay imagen de escritorio disponible aún.", "warn")
                }
                return@launch
            }
            val result = try {
                PublicMediaStore.saveScreenshot(ctx, copy)
            } finally {
                copy.recycle()
            }
            withContext(Dispatchers.Main) {
                if (result.ok) {
                    onToast("Captura guardada: ${result.displayPath}", "ok")
                } else {
                    onToast(result.error ?: "No se pudo guardar la captura.", "err")
                }
            }
        }
    }

    fun startLocalX11Server() {
        if (!rootfsInstalled) {
            onToast("Instala un rootfs Linux en Sesión primero.", "warn")
            return
        }
        if (startingServer) return
        startupJob?.cancel()
        startingServer = true
        startupJob = scope.launch(Dispatchers.IO) {
            runCatching { vncProcess?.destroyForcibly() }
            val safeRes = if (autoFitScreen) {
                val (rawW, rawH) = readPhoneScreenResolutionPx(ctx)
                val (dw, dh) = VncResolutionHelper.computeDesktopResolution(rawW, rawH, scaleFactor = resolutionScale)
                VncResolutionHelper.formatResolution(dw, dh)
            } else {
                VncLaunchScriptBuilder.sanitizeResolution(resolution)
            }
            val startupCmds = com.browknow.launcher.platform.LauncherProStore
                .loadStartupScripts(ctx)
                .filter { it.enabled && it.trigger == com.browknow.launcher.platform.StartupScriptTrigger.ON_DESKTOP_START }
                .map { it.command }
            val scriptContent = VncLaunchScriptBuilder.buildStartScript(
                env = selectedEnv,
                resolution = safeRes,
                displayNum = 1,
                rfbPort = 5901,
                enableAudio = linuxAudioEnabled,
                startupScripts = startupCmds
            )
            val tmpDir = File(rootfs, "tmp").apply { mkdirs() }
            val scriptFile = File(tmpDir, "bk_start_vnc.sh")
            val logFile = File(tmpDir, "xvnc.log")
            runCatching {
                if (logFile.exists()) logFile.delete()
                scriptFile.writeText(scriptContent)
                scriptFile.setExecutable(true, false)
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    startingServer = false
                    statusMsg = "No se pudo escribir script VNC: ${err.message}"
                    onToast("Error preparando inicio X11/VNC", "err")
                }
                return@launch
            }

            val args = BrowKnowNative.buildProotCommand(
                ctx,
                innerCommand = "sh /tmp/bk_start_vnc.sh",
                fakeRoot = true
            )
            if (args == null) {
                withContext(Dispatchers.Main) {
                    startingServer = false
                    statusMsg = "libproot.so no disponible"
                    onToast("libproot.so no disponible", "err")
                }
                return@launch
            }

            val prootOutputLines = ArrayDeque<String>()
            val proc = runCatching {
                val pb = ProcessBuilder(args).redirectErrorStream(true)
                BrowKnowNative.buildProotEnv(ctx, pb.environment())
                pb.environment()["HOME"] = "/root"
                pb.environment()["USER"] = "root"
                pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
                pb.environment()["LANG"] = "C.UTF-8"
                pb.environment()["TMPDIR"] = "/tmp"
                pb.environment()["DISPLAY"] = ":1"
                pb.environment()["XDG_RUNTIME_DIR"] = "/tmp"
                pb.start()
            }.getOrElse { err ->
                withContext(Dispatchers.Main) {
                    startingServer = false
                    statusMsg = "Error al iniciar proot: ${err.message}"
                    onToast("Error al iniciar servidor X11", "err")
                }
                return@launch
            }

            val outputReader = Thread {
                runCatching {
                    proc.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            synchronized(prootOutputLines) {
                                if (prootOutputLines.size >= 30) prootOutputLines.removeFirst()
                                prootOutputLines.addLast(line)
                            }
                        }
                    }
                }
            }.apply { isDaemon = true; start() }

            vncProcess = proc
            withContext(Dispatchers.Main) {
                vncServerRunning = true
                host = "127.0.0.1"
                portText = "5901"
                statusMsg = "Iniciando ${selectedEnv.label} en :1 ($safeRes)..."
            }

            var readyHost: String? = null
            for (attempt in 1..40) {
                if (!isActive) return@launch
                if (RfbVncClient.probeTcpPort("127.0.0.1", 5901, 400)) {
                    readyHost = "127.0.0.1"
                    break
                }
                if (RfbVncClient.probeTcpPort("::1", 5901, 300)) {
                    readyHost = "::1"
                    break
                }
                if (!proc.isAlive) break
                withContext(Dispatchers.Main) {
                    statusMsg = "Esperando puerto VNC :5901 ($attempt/40)..."
                }
                delay(500L)
            }

            if (readyHost != null) {
                withContext(Dispatchers.Main) {
                    host = readyHost
                    portText = "5901"
                    startingServer = false
                    statusMsg = "Puerto :5901 listo en $readyHost, conectando cliente integrado..."
                    if (vncFgsEnabled) {
                        BrowKnowForegroundService.start(
                            context = ctx,
                            title = "Escritorio Linux X11 activo",
                            body = "${selectedEnv.label} · $safeRes · Toca para volver",
                            vncMode = true
                        )
                    }
                    if (linuxAudioEnabled) {
                        audioBridge.start(scope, readyHost) { msg -> audioStatusMsg = msg }
                    }
                    connectVnc()
                }
            } else {
                outputReader.join(500L)
                val xvncTail = readXvncLogTail()
                val prootTail = synchronized(prootOutputLines) {
                    prootOutputLines.joinToString("\n")
                }
                val combined = buildString {
                    append(xvncTail)
                    if (prootTail.isNotBlank()) {
                        append("\n--- proot ---\n")
                        append(prootTail)
                    }
                }
                withContext(Dispatchers.Main) {
                    startingServer = false
                    vncServerRunning = proc.isAlive
                    xvncLogText = combined
                    showXvncLog = true
                    statusMsg = if (!isXvncAvailable(rootfs)) {
                        "No hay binario Xtigervnc/Xvnc instalado. Reinstala la suite X11."
                    } else {
                        "VNC no respondió en :5901. Revisa el registro inferior."
                    }
                    onToast("No se detectó el servidor VNC en :5901", "err")
                }
            }
        }
    }

    fun stopLocalX11Server() {
        startupJob?.cancel()
        startingServer = false
        audioBridge.stop()
        BrowKnowForegroundService.stop(ctx)
        disconnectViewer()
        vncServerRunning = false
        runCatching { vncProcess?.destroyForcibly() }
        vncProcess = null
        scope.launch(Dispatchers.IO) {
            BrowKnowNative.execInDebianRootfs(
                ctx,
                VncLaunchScriptBuilder.buildStopCommand(),
                timeoutMs = 3000L
            )
        }
        statusMsg = "Servidor X11 detenido"
    }

    fun repairDpkgLocksNow() {
        if (installBusy || !rootfsInstalled) return
        installBusy = true
        installLogs = listOf("[dpkg-fix] Iniciando comprobación y reparación...")
        scope.launch(Dispatchers.IO) {
            val (code, msg) = AptPackageManager.repairDpkgLocks(
                ctx,
                forceRepair = true
            ) { line ->
                installLogs = (installLogs + line).takeLast(50)
            }
            val nowX11 = isXvncAvailable(rootfs)
            val nowEnv = File(rootfs, selectedEnv.checkBinary).exists()
            withContext(Dispatchers.Main) {
                installBusy = false
                x11Installed = nowX11
                envInstalled = nowEnv
                onToast(msg, if (code == 0) "ok" else "err")
            }
        }
    }

    fun installSelectedSuite() {
        if (installBusy || !rootfsInstalled) return
        val envToInstall = selectedEnv
        val cmd = "apt-get update && apt-get install -y ${envToInstall.aptPackages}"
        installBusy = true
        installLogs = listOf("$ $cmd")
        scope.launch(Dispatchers.IO) {
            val (code, msg) = AptPackageManager.runAptStreaming(
                ctx,
                state.config.aptMirror,
                cmd
            ) { line ->
                installLogs = (installLogs + line).takeLast(50)
            }
            val nowX11 = isXvncAvailable(rootfs)
            val nowEnv = File(rootfs, envToInstall.checkBinary).exists()
            withContext(Dispatchers.Main) {
                installBusy = false
                x11Installed = nowX11
                envInstalled = nowEnv
                if (code == 0) {
                    onToast("${envToInstall.label} instalado correctamente", "ok")
                } else {
                    onToast(msg, "err")
                }
            }
        }
    }

    fun saveCurrentProfile() {
        val cleanHost = host.trim()
        val port = portText.trim().toIntOrNull() ?: 5901
        if (!RfbVncClient.isValidHostAndPort(cleanHost, port)) {
            onToast("Introduce un host y puerto válidos antes de guardar.", "warn")
            return
        }
        val id = "${cleanHost}_$port"
        val existing = profiles.filterNot { it.id == id }
        val newProfile = VncProfile(
            id = id,
            label = "$cleanHost:$port",
            host = cleanHost,
            port = port,
            resolution = resolution,
            isLocal = cleanHost == "127.0.0.1" && port == 5901
        )
        val updated = (existing + newProfile).take(12)
        profiles = updated
        VncProfilesStore.save(ctx, updated)
        onToast("Perfil VNC guardado (sin contraseña)", "ok")
    }

    fun deleteProfile(profile: VncProfile) {
        if (profile.isLocal) return
        val updated = profiles.filterNot { it.id == profile.id }
        profiles = updated
        VncProfilesStore.save(ctx, updated)
        onToast("Perfil eliminado: ${profile.label}", "ok")
    }

    // Fullscreen Immersive Edge-to-Edge integrated VNC Dialog
    if (isFullscreen && sessionActive && frameBitmap != null) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler { isFullscreen = false }
            val dialogView = LocalView.current
            DisposableEffect(dialogView, autoFitScreen) {
                val window = (dialogView.parent as? DialogWindowProvider)?.window
                val controller = window?.let { WindowCompat.getInsetsController(it, dialogView) }
                if (window != null && controller != null) {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                onDispose {
                    controller?.show(WindowInsetsCompat.Type.systemBars())
                }
            }
            val currentSlot = allSlots.firstOrNull { it.id == activeSlotId } ?: allSlots.first()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BkInk)
            ) {
                LinuxDesktopViewer(
                    frameBitmap = currentSlot.frameBitmap ?: frameBitmap!!,
                    stats = currentSlot.stats,
                    connected = currentSlot.connected,
                    lastRemoteClip = currentSlot.lastRemoteClip,
                    isFullscreen = true,
                    client = currentSlot.client,
                    onToggleFullscreen = { isFullscreen = false },
                    onScreenshot = ::captureDesktopScreenshot,
                    onReconnect = ::connectVnc,
                    onDisconnect = ::disconnectViewer,
                    onToast = onToast,
                    autoFitScreen = autoFitScreen,
                    onToggleAutoFit = { autoFitScreen = !autoFitScreen },
                    onViewportChanged = { w, h ->
                        viewportW = w
                        viewportH = h
                    },
                    sessionSlots = allSlots,
                    activeSlotId = activeSlotId,
                    onSwitchSlot = { sid ->
                        activeSlotId = sid
                        val chosen = allSlots.firstOrNull { it.id == sid }
                        if (chosen != null) {
                            onToast("Sesión activa: ${chosen.label}", "ok")
                        }
                    }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (sessionActive && frameBitmap != null && !isFullscreen) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (sessionActive && frameBitmap != null && !isFullscreen) {
            val currentSlot = allSlots.firstOrNull { it.id == activeSlotId } ?: allSlots.first()
            LinuxDesktopViewer(
                frameBitmap = currentSlot.frameBitmap ?: frameBitmap!!,
                stats = currentSlot.stats,
                connected = currentSlot.connected,
                lastRemoteClip = currentSlot.lastRemoteClip,
                isFullscreen = false,
                client = currentSlot.client,
                onToggleFullscreen = { isFullscreen = true },
                onScreenshot = ::captureDesktopScreenshot,
                onReconnect = ::connectVnc,
                onDisconnect = ::disconnectViewer,
                onToast = onToast,
                autoFitScreen = autoFitScreen,
                onToggleAutoFit = { autoFitScreen = !autoFitScreen },
                onViewportChanged = { w, h ->
                    viewportW = w
                    viewportH = h
                },
                sessionSlots = allSlots,
                activeSlotId = activeSlotId,
                onSwitchSlot = { sid ->
                    activeSlotId = sid
                    val chosen = allSlots.firstOrNull { it.id == sid }
                    if (chosen != null) {
                        onToast("Sesión activa: ${chosen.label}", "ok")
                    }
                }
            )
        } else {
            // Setup & Connection Console
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = BkCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Escritorio Gráfico Linux (X11/VNC)",
                                    color = c.tx,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    statusMsg,
                                    color = BkCyan,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = when {
                                    x11Installed && envInstalled -> "X11 LISTO"
                                    x11Installed -> "SIN ENTORNO"
                                    else -> "SIN X11"
                                },
                                color = if (x11Installed && envInstalled) BkAndroid else BkAmber,
                                compact = true
                            )
                        }

                        if (!rootfsInstalled) {
                            Text(
                                "Para iniciar un escritorio local en proot, primero instala Debian/Ubuntu en Sesión. También puedes conectar a un servidor VNC externo usando el cliente integrado.",
                                color = BkAmber,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onOpenSession,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("desktop_open_session")
                            ) {
                                Text("Ir a Sesión Linux")
                            }
                        } else {
                            Text("Entorno de escritorio", color = c.tx2, style = MaterialTheme.typography.labelMedium)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DesktopEnvironment.entries.forEach { env ->
                                    FilterChip(
                                        selected = selectedEnv == env,
                                        onClick = { selectedEnv = env },
                                        label = { Text(env.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("desktop_env_${env.id}")
                                    )
                                }
                            }

                            if (!x11Installed || !envInstalled) {
                                Text(
                                    "Instala ${selectedEnv.label} + TigerVNC dentro del rootfs proot con un toque:",
                                    color = c.tx2,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = ::installSelectedSuite,
                                    enabled = !installBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("desktop_install_x11")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (installBusy) "Instalando ${selectedEnv.label}..." else "Instalar ${selectedEnv.label}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                Text(
                                    if (autoFitScreen) {
                                        "Resolución automática del teléfono (${screenResNow.first}x${screenResNow.second})"
                                    } else {
                                        "Resolución fija ($resolution)"
                                    },
                                    color = c.tx2,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = autoFitScreen,
                                        onClick = { autoFitScreen = true },
                                        label = { Text("Auto (Pantalla)", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("desktop_res_auto")
                                    )
                                    FilterChip(
                                        selected = autoFullscreenOnConnect,
                                        onClick = { autoFullscreenOnConnect = !autoFullscreenOnConnect },
                                        label = { Text("Pantalla completa", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("desktop_auto_fullscreen")
                                    )
                                    ResolutionPresets.forEach { res ->
                                        FilterChip(
                                            selected = !autoFitScreen && resolution == res,
                                            onClick = {
                                                autoFitScreen = false
                                                resolution = res
                                            },
                                            label = { Text(res, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.testTag("desktop_res_$res")
                                        )
                                    }
                                }
                                if (autoFitScreen) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ScalePresets.forEach { (scale, label) ->
                                            FilterChip(
                                                selected = kotlin.math.abs(resolutionScale - scale) < 0.05f,
                                                onClick = { resolutionScale = scale },
                                                label = { Text(label, maxLines = 1, softWrap = false) },
                                                modifier = Modifier.testTag("desktop_scale_$label")
                                            )
                                        }
                                    }
                                }
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = linuxAudioEnabled,
                                        onClick = {
                                            linuxAudioEnabled = !linuxAudioEnabled
                                            LauncherExpansionStore.saveLinuxAudioEnabled(ctx, linuxAudioEnabled)
                                            if (!linuxAudioEnabled) audioBridge.stop()
                                        },
                                        label = { Text(if (linuxAudioEnabled) "Audio PulseAudio ON" else "Audio Linux OFF", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("desktop_audio_toggle")
                                    )
                                    FilterChip(
                                        selected = autoReconnectEnabled,
                                        onClick = { autoReconnectEnabled = !autoReconnectEnabled },
                                        label = { Text(if (autoReconnectEnabled) "Auto-reconectar ON" else "Auto-reconectar OFF", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("desktop_autoreconnect_toggle")
                                    )
                                    listOf(
                                        Triple("ECO", "Ahorro", 0.55f),
                                        Triple("BALANCED", "Equilibrado", 0.75f),
                                        Triple("SHARP", "Nítido", 1.0f)
                                    ).forEach { (id, lbl, scale) ->
                                        FilterChip(
                                            selected = vncQualityMode == id,
                                            onClick = {
                                                vncQualityMode = id
                                                val tele = PerformanceTuner.readPowerTelemetry(ctx)
                                                val capped = if (id == "SHARP" && tele.batteryPercent in 1..15) {
                                                    onToast("Batería baja (${tele.batteryPercent}%): ajustando a 0.75x", "warn")
                                                    0.75f
                                                } else scale
                                                resolutionScale = capped
                                            },
                                            label = { Text(lbl, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.testTag("desktop_quality_${id.lowercase()}")
                                        )
                                    }
                                    FilterChip(
                                        selected = vncFgsEnabled,
                                        onClick = {
                                            vncFgsEnabled = !vncFgsEnabled
                                            LauncherExpansionStore.saveVncFgsEnabled(ctx, vncFgsEnabled)
                                        },
                                        label = { Text(if (vncFgsEnabled) "Notificación persistente" else "Solo en primer plano", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("desktop_fgs_toggle")
                                    )
                                }
                                if (audioStatusMsg.isNotBlank() && linuxAudioEnabled) {
                                    Text(audioStatusMsg, color = BkCyan, style = MaterialTheme.typography.labelSmall)
                                }

                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = ::startLocalX11Server,
                                        enabled = !startingServer,
                                        colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                                        modifier = Modifier.testTag("desktop_start_x11")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (startingServer) "Iniciando..." else "Iniciar Escritorio",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (vncServerRunning || startingServer) {
                                        OutlinedButton(
                                            onClick = ::stopLocalX11Server,
                                            modifier = Modifier.testTag("desktop_stop_x11")
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, tint = BkRed)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Detener X11", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = ::repairDpkgLocksNow,
                                    enabled = !installBusy,
                                    modifier = Modifier.testTag("desktop_repair_dpkg")
                                ) {
                                    Icon(Icons.Rounded.Build, contentDescription = "Reparar bloqueos dpkg", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reparar dpkg", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!showXvncLog) {
                                            scope.launch(Dispatchers.IO) {
                                                val tail = readXvncLogTail()
                                                withContext(Dispatchers.Main) {
                                                    xvncLogText = tail
                                                    showXvncLog = true
                                                }
                                            }
                                        } else {
                                            showXvncLog = false
                                        }
                                    },
                                    modifier = Modifier.testTag("desktop_toggle_xvnc_log")
                                ) {
                                    Icon(Icons.Rounded.Terminal, contentDescription = "Registro Xvnc", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (showXvncLog) "Ocultar log Xvnc" else "Ver log Xvnc",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (installBusy || startingServer) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = BkCyan
                    )
                }

                AnimatedVisibility(visible = showXvncLog) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.ink.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .heightIn(max = 150.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "/tmp/xvnc.log",
                                color = BkCyan,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                xvncLogText.ifBlank { "Sin salida registrada." },
                                color = c.tx2,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (installLogs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.ink.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .heightIn(max = 140.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            installLogs.takeLast(18).forEach { line ->
                                Text(
                                    line,
                                    color = BkAndroid,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // Saved VNC Profiles Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Perfiles guardados", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cleanHost = host.trim().ifEmpty { "127.0.0.1" }
                                    val port = portText.trim().toIntOrNull() ?: 5901
                                    val profId = "${cleanHost}_$port"
                                    val existing = LauncherExpansionStore.loadShortcuts(ctx)
                                    val newSc = LinuxShortcut(
                                        id = "sc_vnc_$profId",
                                        label = "VNC $cleanHost:$port",
                                        kind = LinuxShortcutKind.VNC_PROFILE,
                                        target = profId,
                                        pageId = LauncherExpansionStore.loadPages(ctx).first().id
                                    )
                                    LauncherExpansionStore.saveShortcuts(ctx, existing.filterNot { it.id == newSc.id } + newSc)
                                    onToast("Atajo VNC añadido al inicio", "ok")
                                },
                                modifier = Modifier.testTag("desktop_pin_vnc_home")
                            ) {
                                Text("Al inicio", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = ::saveCurrentProfile,
                                modifier = Modifier.testTag("desktop_save_profile")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Guardar perfil", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guardar", maxLines = 1, softWrap = false)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            profiles.forEach { profile ->
                                val selected = host.trim() == profile.host && portText.trim() == profile.port.toString()
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            host = profile.host
                                            portText = profile.port.toString()
                                            resolution = profile.resolution
                                        },
                                        label = { Text(profile.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("desktop_profile_${profile.id}")
                                    )
                                    if (!profile.isLocal) {
                                        IconButton(
                                            onClick = { deleteProfile(profile) },
                                            modifier = Modifier.testTag("desktop_delete_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Eliminar perfil ${profile.label}",
                                                tint = c.tx2,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct RFB Connection Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Cliente RFB VNC integrado", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = host,
                                onValueChange = { host = it },
                                label = { Text("Host") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("desktop_vnc_host")
                            )
                            OutlinedTextField(
                                value = portText,
                                onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                                label = { Text("Puerto") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("desktop_vnc_port")
                            )
                        }
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Contraseña VNC (opcional)") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("desktop_toggle_password")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("desktop_vnc_password")
                        )
                        Text(
                            "Las contraseñas nunca se guardan en el dispositivo. Compatible con RFB 3.3 / 3.7 / 3.8, Hextile, Zlib, RRE, CopyRect y portapapeles.",
                            color = c.tx2,
                            style = MaterialTheme.typography.labelSmall
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = ::connectVnc,
                                modifier = Modifier.testTag("desktop_connect_vnc")
                            ) {
                                Text("Conectar", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                enabled = extraSlots.size < 2,
                                onClick = {
                                    val cleanHost = host.trim()
                                    val port = portText.trim().toIntOrNull() ?: 5901
                                    if (!RfbVncClient.isValidHostAndPort(cleanHost, port)) {
                                        onToast("Host o puerto inválido.", "warn")
                                        return@OutlinedButton
                                    }
                                    val slotId = "slot_${System.currentTimeMillis()}"
                                    val newClient = RfbVncClient()
                                    val initialSlot = com.browknow.launcher.platform.VncSessionSlot(
                                        id = slotId,
                                        label = "$cleanHost:$port",
                                        host = cleanHost,
                                        port = port,
                                        client = newClient
                                    )
                                    extraSlots = extraSlots + initialSlot
                                    activeSlotId = slotId
                                    sessionActive = true
                                    newClient.connect(
                                        scope = scope,
                                        host = cleanHost,
                                        port = port,
                                        password = password,
                                        onStatus = { msg ->
                                            extraSlots = extraSlots.map {
                                                if (it.id == slotId) it.copy(statusMsg = msg, connected = newClient.connected) else it
                                            }
                                        },
                                        onFrame = { bmp, st ->
                                            extraSlots = extraSlots.map {
                                                if (it.id == slotId) it.copy(frameBitmap = bmp, stats = st, connected = true) else it
                                            }
                                            if (frameBitmap == null) frameBitmap = bmp
                                        },
                                        onClipboardText = { txt ->
                                            extraSlots = extraSlots.map {
                                                if (it.id == slotId) it.copy(lastRemoteClip = txt) else it
                                            }
                                        },
                                        onDisconnected = { reason ->
                                            extraSlots = extraSlots.map {
                                                if (it.id == slotId) it.copy(connected = false, statusMsg = reason) else it
                                            }
                                        }
                                    )
                                    onToast("Abriendo sesión paralela $cleanHost:$port", "ok")
                                },
                                modifier = Modifier.testTag("desktop_open_parallel_vnc")
                            ) {
                                Text("Sesión paralela", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isXvncAvailable(rootfs: File): Boolean =
    VncLaunchScriptBuilder.VNC_SERVER_CANDIDATES.any { rel -> File(rootfs, rel).exists() }

private fun readPhoneScreenResolutionPx(context: Context): Pair<Int, Int> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val wm = context.getSystemService(WindowManager::class.java)
        val bounds = wm?.currentWindowMetrics?.bounds
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            return bounds.width() to bounds.height()
        }
    }
    val dm = DisplayMetrics()
    val displayManager = context.getSystemService(android.hardware.display.DisplayManager::class.java)
    val display = displayManager?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
    @Suppress("DEPRECATION")
    if (display != null) {
        display.getRealMetrics(dm)
        if (dm.widthPixels > 0 && dm.heightPixels > 0) {
            return dm.widthPixels to dm.heightPixels
        }
    }
    val resDm = context.resources.displayMetrics
    return resDm.widthPixels.coerceAtLeast(720) to resDm.heightPixels.coerceAtLeast(1280)
}
