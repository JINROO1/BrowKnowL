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

// ---- Packages (APT) with privilege gating & auto-retry ----
fun LauncherViewModel.requestInstallPackage(name: String) {
    val st = _uiState.value
    val pkg = st.packages.firstOrNull { it.name == name } ?: return
    val priv = st.privilege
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
    viewModelScope.launch {
        _uiState.update { cur ->
            cur.copy(packages = cur.packages.map { if (it.name == name) it.copy(progress = 0.15f) else it })
        }
        delay(260)
        _uiState.update { cur ->
            cur.copy(packages = cur.packages.map { if (it.name == name) it.copy(progress = 0.62f) else it })
        }
        delay(320)
        _uiState.update { cur ->
            val updated = cur.packages.map {
                if (it.name == name) it.copy(installed = true, ver = it.newVer ?: it.ver, newVer = null, progress = null) else it
            }
            persistence.saveInstalledPackages(updated.filter { it.installed }.map { it.name }.toSet())
            cur.copy(packages = updated, elevationModalPkg = null, pendingInstallPkg = null)
        }
        playSound("ok")
        showToast("Paquete $name instalado", "ok")
    }
}

fun LauncherViewModel.removePackage(name: String) {
    val prev = _uiState.value.packages.firstOrNull { it.name == name } ?: return
    _uiState.update { cur ->
        val updated = cur.packages.map { if (it.name == name) it.copy(installed = false, progress = null) else it }
        persistence.saveInstalledPackages(updated.filter { it.installed }.map { it.name }.toSet())
        cur.copy(packages = updated)
    }
    showToast("$name eliminado", "info", "Deshacer") {
        _uiState.update { cur ->
            val restored = cur.packages.map { if (it.name == name) prev else it }
            persistence.saveInstalledPackages(restored.filter { it.installed }.map { it.name }.toSet())
            cur.copy(packages = restored)
        }
    }
}

fun LauncherViewModel.updateAllPackages() {
    val targets = _uiState.value.packages.filter { it.installed && it.newVer != null }
    if (targets.isEmpty()) {
        showToast("Todos los paquetes están al día", "ok")
        return
    }
    targets.forEach { requestInstallPackage(it.name) }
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

// ---- Processes & Services ----
fun LauncherViewModel.killProcess(pid: Int) {
    val proc = _uiState.value.processes.firstOrNull { it.pid == pid } ?: return
    _uiState.update { it.copy(processes = it.processes.filterNot { p -> p.pid == pid }) }
    showToast("Proceso ${proc.name} ($pid) finalizado", "info", "Deshacer") {
        _uiState.update { it.copy(processes = (it.processes + proc).sortedBy { p -> p.pid }) }
    }
}

fun LauncherViewModel.toggleService(id: String, on: Boolean) {
    _uiState.update { st ->
        st.copy(
            services = st.services.map { if (it.id == id) it.copy(running = on) else it },
            fsNodes = appendEngineLog(st.fsNodes, "servicio $id → ${if (on) "active" else "stopped"}")
        )
    }
    playSound("tap")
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
