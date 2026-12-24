package com.browknow.launcher.state

import androidx.lifecycle.viewModelScope
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.bridge.NoteItem
import com.browknow.launcher.bridge.PhotoItem
import com.browknow.launcher.bridge.SavedPkgView
import com.browknow.launcher.bridge.TerminalEffect
import com.browknow.launcher.bridge.TerminalEngine
import com.browknow.launcher.bridge.TerminalLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---- Packages (Real APT / dpkg inside proot rootfs) ----
fun LauncherViewModel.requestInstallPackage(name: String) {
    val st = _uiState.value
    val ctx = getApplication<android.app.Application>()
    val pkg = st.packages.firstOrNull { it.name == name }
    val priv = st.privilege
    if (pkg != null) {
        val allowed = when (pkg.need) {
            0 -> true
            1 -> st.engine == Engine.CHROOT
            else -> st.engine == Engine.CHROOT && priv.uid == 0
        }
        if (!allowed) {
            playSound("err")
            _uiState.update { it.copy(elevationModalPkg = pkg, pendingInstallPkg = pkg.name) }
            return
        }
    }
    if (!com.browknow.launcher.platform.AptPackageManager.isRootfsReady(ctx)) {
        playSound("warn")
        showToast("Instala primero un rootfs Linux en Sesión para usar APT.", "warn")
        return
    }
    if (!com.browknow.launcher.platform.AptPackageManager.isSafePkgName(name)) {
        showToast("Nombre de paquete inválido: $name", "err")
        return
    }
    if (st.aptBusy) {
        showToast("APT ya está ejecutando otra operación.", "warn")
        return
    }

    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
        _uiState.update { cur ->
            cur.copy(
                aptBusy = true,
                aptLog = (cur.aptLog + "$ apt-get install -y $name").takeLast(80),
                packages = cur.packages.map { if (it.name == name) it.copy(progress = 0.25f) else it }
            )
        }
        val (code, msg) = runCatching {
            com.browknow.launcher.platform.AptPackageManager.runAptStreaming(
                ctx,
                st.config.aptMirror,
                "apt-get update && apt-get install -y ${name.trim()}"
            ) { line ->
                _uiState.update { cur -> cur.copy(aptLog = (cur.aptLog + line).takeLast(80)) }
            }
        }.getOrElse { -1 to (it.message ?: "Error en APT") }
        val refreshed = runCatching { com.browknow.launcher.platform.AptPackageManager.queryPackages(ctx) }
            .getOrElse { _uiState.value.packages }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            _uiState.update { cur ->
                cur.copy(
                    aptBusy = false,
                    packages = refreshed,
                    elevationModalPkg = null,
                    pendingInstallPkg = null
                )
            }
            if (code == 0) {
                playSound("ok")
                showToast("APT: $name instalado", "ok")
            } else {
                playSound("err")
                showToast(msg, "err")
            }
        }
    }
}

fun LauncherViewModel.installCustomAptPackage(rawName: String) {
    val clean = rawName.trim()
    if (!com.browknow.launcher.platform.AptPackageManager.isSafePkgName(clean)) {
        showToast("Nombre de paquete APT inválido.", "err")
        return
    }
    requestInstallPackage(clean)
}

fun LauncherViewModel.removePackage(name: String) {
    val st = _uiState.value
    val ctx = getApplication<android.app.Application>()
    if (!com.browknow.launcher.platform.AptPackageManager.isRootfsReady(ctx)) {
        showToast("Rootfs no instalado.", "warn")
        return
    }
    if (!com.browknow.launcher.platform.AptPackageManager.isSafePkgName(name)) return
    if (st.aptBusy) {
        showToast("Espera a que termine la operación APT actual.", "warn")
        return
    }
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
        _uiState.update { cur ->
            cur.copy(
                aptBusy = true,
                aptLog = (cur.aptLog + "$ apt-get remove -y $name").takeLast(80),
                packages = cur.packages.map { if (it.name == name) it.copy(progress = 0.4f) else it }
            )
        }
        val (code, msg) = runCatching {
            com.browknow.launcher.platform.AptPackageManager.runAptStreaming(
                ctx,
                st.config.aptMirror,
                "apt-get remove -y ${name.trim()}"
            ) { line ->
                _uiState.update { cur -> cur.copy(aptLog = (cur.aptLog + line).takeLast(80)) }
            }
        }.getOrElse { -1 to (it.message ?: "Error en APT") }
        val refreshed = runCatching { com.browknow.launcher.platform.AptPackageManager.queryPackages(ctx) }
            .getOrElse { _uiState.value.packages }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            _uiState.update { cur -> cur.copy(aptBusy = false, packages = refreshed) }
            showToast(if (code == 0) "$name desinstalado" else msg, if (code == 0) "info" else "err")
        }
    }
}

fun LauncherViewModel.updateAllPackages() {
    val st = _uiState.value
    val ctx = getApplication<android.app.Application>()
    if (!com.browknow.launcher.platform.AptPackageManager.isRootfsReady(ctx)) {
        showToast("Instala primero un rootfs Linux en Sesión.", "warn")
        return
    }
    if (st.aptBusy) return
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
        _uiState.update { cur ->
            cur.copy(aptBusy = true, aptLog = (cur.aptLog + "$ apt-get update && apt-get upgrade -y").takeLast(80))
        }
        val (code, msg) = runCatching {
            com.browknow.launcher.platform.AptPackageManager.runAptStreaming(
                ctx,
                st.config.aptMirror,
                "apt-get update && apt-get upgrade -y"
            ) { line ->
                _uiState.update { cur -> cur.copy(aptLog = (cur.aptLog + line).takeLast(80)) }
            }
        }.getOrElse { -1 to (it.message ?: "Error en APT") }
        val refreshed = runCatching { com.browknow.launcher.platform.AptPackageManager.queryPackages(ctx) }
            .getOrElse { _uiState.value.packages }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            _uiState.update { cur -> cur.copy(aptBusy = false, packages = refreshed) }
            if (code == 0) {
                playSound("ok")
                showToast("Sistema Debian actualizado", "ok")
            } else {
                playSound("err")
                showToast(msg, "err")
            }
        }
    }
}

fun LauncherViewModel.dismissElevationModal() {
    _uiState.update { it.copy(elevationModalPkg = null, pendingInstallPkg = null) }
}

fun LauncherViewModel.savePkgView(name: String, query: String, filter: String, needFilter: Int) {
    if (name.isBlank()) return
    val view = SavedPkgView("v_${genId()}", name.trim(), query, filter, needFilter)
    _uiState.update { st ->
        val next = st.savedPkgViews + view
        persistence.saveViews(next)
        st.copy(savedPkgViews = next)
    }
    showToast("Vista '$name' guardada", "ok")
}

fun LauncherViewModel.deletePkgView(id: String) {
    val removed = _uiState.value.savedPkgViews.firstOrNull { it.id == id } ?: return
    _uiState.update { st ->
        val next = st.savedPkgViews.filterNot { it.id == id }
        persistence.saveViews(next)
        st.copy(savedPkgViews = next)
    }
    showToast("Vista eliminada", "info", "Deshacer") {
        _uiState.update { st ->
            val next = st.savedPkgViews + removed
            persistence.saveViews(next)
            st.copy(savedPkgViews = next)
        }
    }
}

// ---- Filesystem ----
fun LauncherViewModel.navigateFs(path: String) {
    _uiState.update { it.copy(currentPath = path) }
}

fun LauncherViewModel.createFolder(name: String) {
    val clean = name.trim().replace("/", "")
    if (clean.isEmpty()) return
    val parent = _uiState.value.currentPath.trimEnd('/')
    val fullPath = if (parent.isEmpty()) "/$clean" else "$parent/$clean"
    if (_uiState.value.fsNodes.any { it.path == fullPath }) {
        showToast("Ya existe '$clean'", "warn")
        return
    }
    _uiState.update {
        it.copy(fsNodes = it.fsNodes + FsNode(fullPath, clean, true, "-", "drwxr-xr-x"))
    }
    playSound("ok")
    showToast("Carpeta '$clean' creada", "ok")
}

fun LauncherViewModel.deleteFsNode(path: String) {
    val removed = _uiState.value.fsNodes.filter { it.path == path || it.path.startsWith("$path/") }
    if (removed.isEmpty()) return
    _uiState.update { st ->
        st.copy(fsNodes = st.fsNodes.filterNot { it.path == path || it.path.startsWith("$path/") })
    }
    showToast("Elemento eliminado", "info", "Deshacer") {
        _uiState.update { st -> st.copy(fsNodes = st.fsNodes + removed) }
    }
}

// ---- Processes & Services (Real OS + Rootfs) ----
fun LauncherViewModel.killProcess(pid: Int) {
    val ctx = getApplication<android.app.Application>()
    val st = _uiState.value
    val useRoot = st.caps.rootPresent && st.caps.rootGranted
    val useShizuku = st.caps.shizukuRunning && st.caps.shizukuBound
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
        val (ok, msg) = runCatching { com.browknow.launcher.platform.RealMonitorBridge.killProcess(ctx, pid, useRoot, useShizuku) }
            .getOrElse { false to (it.message ?: "Error al terminar proceso") }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            showToast(msg, if (ok) "ok" else "warn")
            if (ok) refreshRealMonitorData(silent = true)
        }
    }
}

fun LauncherViewModel.toggleService(id: String, on: Boolean) {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + bgExceptionHandler) {
        val (ok, msg) = runCatching { com.browknow.launcher.platform.RealMonitorBridge.toggleContainerService(ctx, id, on) }
            .getOrElse { false to (it.message ?: "Error alternando servicio") }
        val svcs = runCatching { com.browknow.launcher.platform.RealMonitorBridge.probeContainerServices(ctx) }
            .getOrElse { _uiState.value.services }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            _uiState.update { st ->
                st.copy(
                    services = svcs,
                    fsNodes = appendEngineLog(st.fsNodes, "servicio $id → ${if (on) "active" else "stopped"}")
                )
            }
            playSound(if (ok) "tap" else "err")
            showToast(msg, if (ok) "ok" else "warn")
        }
    }
}

fun LauncherViewModel.setTelemetryPaused(paused: Boolean) { _uiState.update { it.copy(telemetryPaused = paused) } }
fun LauncherViewModel.setTelemetryInterval(ms: Long) { _uiState.update { it.copy(telemetryIntervalMs = ms) } }

// ---- Terminal ----
fun LauncherViewModel.submitTerminalCommand(raw: String) {
    val st = _uiState.value
    val active = st.activeTerminalSession
    val prompt = com.browknow.launcher.bridge.formatShortPrompt(
        if (st.privilege.uid == 0) com.browknow.launcher.bridge.TerminalSessionMode.ROOT else active.mode,
        active.cwd,
        st.realDevice?.rootfsPath ?: ""
    )
    val result = TerminalEngine.execute(raw, st)
    _uiState.update { cur ->
        val nextHistory = if (raw.isNotBlank()) (active.history.filterNot { it == raw.trim() } + raw.trim()).takeLast(40) else active.history
        val baseLines = if (result.clear) emptyList() else active.lines + TerminalLine(genId(), "$prompt$raw", "prompt")
        val added = result.lines.map { (text, kind) -> TerminalLine(genId(), text, kind) }
        val nextLines = (baseLines + added).takeLast(200)
        val nextCwd = result.newCwd ?: active.cwd
        val nextSessions = cur.terminalSessions.map { s ->
            if (s.id == active.id) s.copy(lines = nextLines, history = nextHistory, cwd = nextCwd) else s
        }
        cur.copy(
            terminalSessions = nextSessions,
            terminalLines = nextLines,
            terminalHistory = nextHistory,
            terminalCwd = nextCwd
        )
    }
    playSound("tap")
    when (val eff = result.commandEffect) {
        is TerminalEffect.OpenApp -> openApp(eff.app)
        is TerminalEffect.SplitApp -> setSplitApp(eff.app)
        is TerminalEffect.ToggleRadio -> togglePhoneControl(eff.key, eff.on)
        is TerminalEffect.SetBrightness -> setBrightness(eff.pct / 100f)
        is TerminalEffect.SetVolume -> setVolume(eff.pct / 100f)
        is TerminalEffect.SetRotation -> setRotationMode(eff.mode)
        is TerminalEffect.RequestMigrate -> migrateEngine(eff.to)
        TerminalEffect.RequestRoot -> requestRootDialog()
        TerminalEffect.ShizukuStartAdb -> shizukuStart(com.browknow.launcher.bridge.ShizukuMode.ADB)
        TerminalEffect.ShizukuBind -> shizukuRequestPermission()
        TerminalEffect.ShizukuUnbind -> shizukuUnbind()
        TerminalEffect.ShizukuStop -> shizukuStop()
        is TerminalEffect.InstallPkg -> requestInstallPackage(eff.name)
        is TerminalEffect.RemovePkg -> removePackage(eff.name)
        TerminalEffect.UpdatePkgs -> updateAllPackages()
        is TerminalEffect.LinuxToggle -> toggleEngineRunning(eff.running)
        is TerminalEffect.SetWallpaper -> updateConfig { it.copy(wallpaper = eff.preset) }
        TerminalEffect.ExitTerminal -> goHome()
        null -> Unit
    }
}

fun LauncherViewModel.clearTerminal() {
    clearTerminalSession(_uiState.value.activeTerminalSessionId)
}

// ---- Notes, Gallery, Camera, Music, Messages, Browser, Calc, Clock ----
fun LauncherViewModel.saveNote(id: String?, title: String, body: String) {
    _uiState.update { st ->
        val next = if (id == null) {
            listOf(NoteItem("note_${genId()}", title.ifBlank { "Nueva nota" }, body, "Ahora")) + st.notes
        } else {
            st.notes.map { if (it.id == id) it.copy(title = title.ifBlank { "Sin título" }, body = body, updatedAt = "Ahora") else it }
        }
        persistence.saveNotes(next)
        st.copy(notes = next)
    }
}

fun LauncherViewModel.deleteNote(id: String) {
    val removed = _uiState.value.notes.firstOrNull { it.id == id } ?: return
    _uiState.update { st ->
        val next = st.notes.filterNot { it.id == id }
        persistence.saveNotes(next)
        st.copy(notes = next)
    }
    showToast("Nota eliminada", "info", "Deshacer") {
        _uiState.update { st ->
            val next = listOf(removed) + st.notes
            persistence.saveNotes(next)
            st.copy(notes = next)
        }
    }
}

fun LauncherViewModel.capturePhoto(sceneIndex: Int) {
    playSound("shutter")
    val photo = PhotoItem("ph_${genId()}", "Captura #${_uiState.value.photos.size + 1}", sceneIndex, "Ahora")
    _uiState.update { it.copy(photos = listOf(photo) + it.photos) }
    showToast("Foto guardada en Galería", "ok")
}

fun LauncherViewModel.deletePhoto(id: String) {
    val removed = _uiState.value.photos.firstOrNull { it.id == id } ?: return
    _uiState.update { it.copy(photos = it.photos.filterNot { p -> p.id == id }) }
    showToast("Foto eliminada", "info", "Deshacer") {
        _uiState.update { it.copy(photos = listOf(removed) + it.photos) }
    }
}

fun LauncherViewModel.toggleMusic() { _uiState.update { it.copy(musicPlaying = !it.musicPlaying) } }
fun LauncherViewModel.seekMusic(sec: Float) { _uiState.update { it.copy(musicProgressSec = sec.coerceAtLeast(0f)) } }
fun LauncherViewModel.skipTrack(delta: Int) {
    _uiState.update { st ->
        val next = (st.currentTrackIndex + delta + st.tracks.size) % st.tracks.size
        st.copy(currentTrackIndex = next, musicProgressSec = 0f)
    }
}
fun LauncherViewModel.selectTrack(index: Int) {
    _uiState.update { it.copy(currentTrackIndex = index.coerceIn(0, it.tracks.lastIndex), musicProgressSec = 0f, musicPlaying = true) }
}

fun LauncherViewModel.markThreadRead(threadId: String) {
    _uiState.update { st ->
        st.copy(threads = st.threads.map { if (it.id == threadId) it.copy(unread = 0) else it })
    }
}

fun LauncherViewModel.sendMessage(threadId: String, text: String) {
    if (text.isBlank()) return
    val time = _uiState.value.clockTime
    val msg = com.browknow.launcher.bridge.ChatMessage("m_${genId()}", true, text.trim(), time)
    _uiState.update { st ->
        st.copy(threads = st.threads.map { if (it.id == threadId) it.copy(unread = 0, messages = it.messages + msg) else it })
    }
    playSound("tap")
    viewModelScope.launch {
        delay(850L)
        val replyText = if (threadId == "th2") {
            "Recibido. Estado: ${_uiState.value.privilege.engineLabel.text} · uid=${_uiState.value.privilege.uid}."
        } else {
            "Perfecto, lo anoto para validar en API ${_uiState.value.caps.api.code}."
        }
        val reply = com.browknow.launcher.bridge.ChatMessage("m_${genId()}", false, replyText, _uiState.value.clockTime)
        _uiState.update { st ->
            st.copy(threads = st.threads.map { if (it.id == threadId) it.copy(messages = it.messages + reply) else it })
        }
    }
}

fun LauncherViewModel.selectBrowserPage(index: Int) { _uiState.update { it.copy(browserIndex = index.coerceIn(0, 2)) } }
fun LauncherViewModel.addCalcHistory(entry: String) { _uiState.update { it.copy(calcHistory = (listOf(entry) + it.calcHistory).take(12)) } }
fun LauncherViewModel.toggleStopwatch() { _uiState.update { it.copy(stopwatchRunning = !it.stopwatchRunning) } }
fun LauncherViewModel.lapStopwatch() { _uiState.update { it.copy(stopwatchLaps = listOf(it.stopwatchMs) + it.stopwatchLaps) } }
fun LauncherViewModel.resetStopwatch() { _uiState.update { it.copy(stopwatchRunning = false, stopwatchMs = 0L, stopwatchLaps = emptyList()) } }
