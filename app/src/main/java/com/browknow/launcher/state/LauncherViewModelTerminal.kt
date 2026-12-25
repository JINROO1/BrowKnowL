package com.browknow.launcher.state

import androidx.lifecycle.viewModelScope
import com.browknow.launcher.bridge.TerminalLine
import com.browknow.launcher.bridge.TerminalSession
import com.browknow.launcher.bridge.TerminalSessionMode
import com.browknow.launcher.bridge.formatShortPrompt
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.PublicMediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun LauncherViewModel.updateSession(
    sessionId: String,
    transform: (TerminalSession) -> TerminalSession
) {
    _uiState.update { st ->
        val next = st.terminalSessions.map { if (it.id == sessionId) transform(it) else it }
        val active = next.firstOrNull { it.id == st.activeTerminalSessionId } ?: next.first()
        st.copy(
            terminalSessions = next,
            terminalLines = active.lines,
            terminalHistory = active.history,
            terminalCwd = active.cwd
        )
    }
}

private fun LauncherViewModel.appendPtyChunk(sessionId: String, rawChunk: String) {
    val clean = rawChunk.replace("\r\n", "\n")
    updateSession(sessionId) { s ->
        val mutable = s.lines.toMutableList()
        if (mutable.isEmpty()) {
            mutable += TerminalLine(genId(), "", "out")
        }
        val buf = StringBuilder(mutable.last().text)
        var currentKind = mutable.last().kind
        if (currentKind == "prompt") {
            mutable += TerminalLine(genId(), "", "out")
            buf.clear()
        }
        for (ch in clean) {
            when (ch) {
                '\n' -> {
                    val idx = mutable.lastIndex
                    mutable[idx] = mutable[idx].copy(text = buf.toString())
                    mutable += TerminalLine(genId(), "", "out")
                    buf.clear()
                }
                '\r' -> {
                    buf.clear()
                }
                '\b' -> {
                    if (buf.isNotEmpty()) buf.deleteCharAt(buf.length - 1)
                }
                else -> {
                    if (ch >= ' ' || ch == '\t' || ch == '\u001B') {
                        buf.append(ch)
                    }
                }
            }
        }
        mutable[mutable.lastIndex] = mutable[mutable.lastIndex].copy(text = buf.toString())
        s.copy(lines = mutable.takeLast(320))
    }
}

fun LauncherViewModel.startPtyInSession(sessionId: String) {
    val st = _uiState.value
    val session = st.terminalSessions.firstOrNull { it.id == sessionId } ?: return
    val ctx = getApplication<android.app.Application>()

    if ((session.mode == TerminalSessionMode.PROOT || session.mode == TerminalSessionMode.CHROOT) && st.realDevice?.rootfsInstalled != true) {
        showToast("Instala primero un rootfs Linux en Sesión para usar la terminal Linux.", "warn")
        return
    }
    if ((session.mode == TerminalSessionMode.ROOT || session.mode == TerminalSessionMode.CHROOT) && !(st.caps.rootGranted && st.caps.rootPresent)) {
        showToast("Concede acceso root (su) primero para abrir terminal root/chroot.", "warn")
        return
    }

    val started = ptyManager.startPty(
        context = ctx,
        sessionId = sessionId,
        mode = session.mode,
        cwd = session.cwd,
        onChunk = { chunk -> appendPtyChunk(sessionId, chunk) },
        onExit = { msg ->
            updateSession(sessionId) { s ->
                s.copy(
                    ptyAlive = false,
                    running = false,
                    lines = (s.lines + TerminalLine(genId(), msg, "warn")).takeLast(320)
                )
            }
        }
    )

    if (started) {
        updateSession(sessionId) { s ->
            s.copy(
                ptyAlive = true,
                running = true,
                lines = (s.lines + TerminalLine(genId(), "PTY interactivo activo (${s.mode.label}) · Ctrl+C / ANSI listo", "ok")).takeLast(320)
            )
        }
        playSound("ok")
    } else {
        showToast("No se pudo iniciar PTY nativo (verifica libbrowknow_core.so)", "err")
    }
}

fun LauncherViewModel.stopPtyInSession(sessionId: String) {
    ptyManager.stopPty(sessionId)
    updateSession(sessionId) { s ->
        s.copy(
            ptyAlive = false,
            running = false,
            lines = (s.lines + TerminalLine(genId(), "PTY detenido", "info")).takeLast(320)
        )
    }
}

fun LauncherViewModel.sendPtyRaw(sessionId: String, text: String) {
    if (!ptyManager.isRunning(sessionId)) return
    ptyManager.writeInput(sessionId, text)
}

fun LauncherViewModel.sendPtyCtrl(sessionId: String, ctrlChar: Char) {
    when (ctrlChar.uppercaseChar()) {
        'C' -> {
            if (ptyManager.isRunning(sessionId)) {
                ptyManager.sendSignalOrControl(sessionId, 0x03.toByte(), 2) // SIGINT
                showToast("^C enviado al PTY", "info")
            } else {
                updateSession(sessionId) { s ->
                    s.copy(
                        running = false,
                        lines = (s.lines + TerminalLine(genId(), "^C", "warn")).takeLast(320)
                    )
                }
            }
        }
        'D' -> {
            if (ptyManager.isRunning(sessionId)) {
                ptyManager.sendSignalOrControl(sessionId, 0x04.toByte(), null) // EOF
            }
        }
        'Z' -> {
            if (ptyManager.isRunning(sessionId)) {
                ptyManager.sendSignalOrControl(sessionId, 0x1A.toByte(), 20) // SIGTSTP
            }
        }
        'L' -> clearTerminalSession(sessionId)
    }
}

fun LauncherViewModel.newTerminalSession(
    mode: TerminalSessionMode? = null,
    customTitle: String? = null
) {
    val st = _uiState.value
    val ctx = getApplication<android.app.Application>()
    val chosenMode = mode ?: when {
        st.engine == com.browknow.launcher.bridge.Engine.CHROOT && st.caps.rootGranted && st.caps.rootPresent && st.realDevice?.rootfsInstalled == true ->
            TerminalSessionMode.CHROOT
        st.caps.rootGranted && st.caps.rootPresent -> TerminalSessionMode.ROOT
        st.realDevice?.rootfsInstalled == true -> TerminalSessionMode.PROOT
        else -> TerminalSessionMode.ANDROID
    }
    val nextNum = st.terminalSessions.size + 1
    val id = "sess_${genId()}"
    val title = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: "${chosenMode.badge} $nextNum"
    val startCwd = if (chosenMode == TerminalSessionMode.PROOT || chosenMode == TerminalSessionMode.CHROOT) {
        BrowKnowNative.rootfsDir(ctx).absolutePath
    } else {
        PublicMediaStore.preferredTerminalHome(ctx)
    }
    val banner = when (chosenMode) {
        TerminalSessionMode.CHROOT -> "Sesión Linux (chroot nativo · uid 0)"
        TerminalSessionMode.ROOT -> "Sesión Root (su · uid 0)"
        TerminalSessionMode.PROOT -> "Sesión Linux (proot rootfs)"
        TerminalSessionMode.ANDROID -> "Sesión Android (sh)"
    }
    val session = TerminalSession(
        id = id,
        title = title,
        mode = chosenMode,
        cwd = startCwd,
        lines = listOf(TerminalLine(genId(), banner, "info")),
        history = listOf("ls --color=auto", "pwd", "id", "uname -a", "help")
    )
    _uiState.update { cur ->
        cur.copy(
            terminalSessions = cur.terminalSessions + session,
            activeTerminalSessionId = id,
            terminalLines = session.lines,
            terminalHistory = session.history,
            terminalCwd = session.cwd
        )
    }
    playSound("tap")
    if (BrowKnowNative.isLoaded()) {
        startPtyInSession(id)
    }
}

fun LauncherViewModel.selectTerminalSession(id: String) {
    _uiState.update { st ->
        val target = st.terminalSessions.firstOrNull { it.id == id } ?: return@update st
        st.copy(
            activeTerminalSessionId = id,
            terminalLines = target.lines,
            terminalHistory = target.history,
            terminalCwd = target.cwd
        )
    }
}

fun LauncherViewModel.renameTerminalSession(id: String, newTitle: String) {
    val clean = newTitle.trim().take(20)
    if (clean.isEmpty()) return
    updateSession(id) { it.copy(title = clean) }
}

fun LauncherViewModel.setTerminalSessionMode(id: String, mode: TerminalSessionMode) {
    val wasPty = ptyManager.isRunning(id)
    if (wasPty) ptyManager.stopPty(id)
    val ctx = getApplication<android.app.Application>()
    updateSession(id) { s ->
        val isLinuxMode = mode == TerminalSessionMode.PROOT || mode == TerminalSessionMode.CHROOT
        val wasLinuxMode = s.mode == TerminalSessionMode.PROOT || s.mode == TerminalSessionMode.CHROOT
        val nextCwd = if (isLinuxMode && !wasLinuxMode) {
            BrowKnowNative.rootfsDir(ctx).absolutePath
        } else if (!isLinuxMode && wasLinuxMode) {
            PublicMediaStore.preferredTerminalHome(ctx)
        } else s.cwd
        s.copy(
            mode = mode,
            cwd = nextCwd,
            ptyAlive = false,
            running = false,
            lines = (s.lines + TerminalLine(genId(), "Modo cambiado a ${mode.label}", "info")).takeLast(320)
        )
    }
    if (wasPty && BrowKnowNative.isLoaded()) {
        startPtyInSession(id)
    }
    playSound("tap")
}

fun LauncherViewModel.duplicateTerminalSession(id: String) {
    val src = _uiState.value.terminalSessions.firstOrNull { it.id == id } ?: return
    val newId = "sess_${genId()}"
    val clone = src.copy(
        id = newId,
        title = "${src.title}*",
        running = false,
        ptyAlive = false,
        lines = listOf(TerminalLine(genId(), "Clonada de ${src.title} (${src.mode.label})", "info"))
    )
    _uiState.update { st ->
        st.copy(
            terminalSessions = st.terminalSessions + clone,
            activeTerminalSessionId = newId,
            terminalLines = clone.lines,
            terminalHistory = clone.history,
            terminalCwd = clone.cwd
        )
    }
    if (BrowKnowNative.isLoaded()) {
        startPtyInSession(newId)
    }
}

fun LauncherViewModel.closeTerminalSession(id: String) {
    ptyManager.stopPty(id)
    val st = _uiState.value
    if (st.terminalSessions.size <= 1) {
        updateSession(id) { it.copy(lines = emptyList(), ptyAlive = false, running = false) }
        showToast("Buffer limpiado (mínimo 1 sesión activa)", "info")
        return
    }
    val nextList = st.terminalSessions.filterNot { it.id == id }
    val nextActive = if (st.activeTerminalSessionId == id) nextList.last() else st.activeTerminalSession
    _uiState.update {
        it.copy(
            terminalSessions = nextList,
            activeTerminalSessionId = nextActive.id,
            terminalLines = nextActive.lines,
            terminalHistory = nextActive.history,
            terminalCwd = nextActive.cwd
        )
    }
    showToast("Sesión cerrada", "info")
}

fun LauncherViewModel.clearTerminalSession(id: String) {
    updateSession(id) { it.copy(lines = emptyList()) }
}

fun LauncherViewModel.setTerminalSessionCwd(id: String, cwd: String) {
    updateSession(id) { s ->
        s.copy(
            cwd = cwd,
            lines = (s.lines + TerminalLine(genId(), "cwd → $cwd", "info")).takeLast(320)
        )
    }
    if (ptyManager.isRunning(id)) {
        val safe = "'" + cwd.replace("'", "'\"'\"'") + "'"
        ptyManager.sendLine(id, "cd $safe")
    }
}

fun LauncherViewModel.execTerminalInSession(sessionId: String, rawCommand: String) {
    val raw = rawCommand.trimEnd('\r', '\n')
    if (raw.isBlank()) return
    val st = _uiState.value
    val session = st.terminalSessions.firstOrNull { it.id == sessionId } ?: return
    val ctx = getApplication<android.app.Application>()

    // If a live POSIX PTY is active on this session, forward directly to master FD!
    if (session.ptyAlive && ptyManager.isRunning(sessionId)) {
        if (raw.trim() == "clear") {
            clearTerminalSession(sessionId)
            ptyManager.sendLine(sessionId, "clear")
            return
        }
        updateSession(sessionId) { s ->
            s.copy(history = (s.history.filterNot { it == raw.trim() } + raw.trim()).takeLast(60))
        }
        val trimmed = raw.trim()
        // Smart script execution: on Android /sdcard or /storage, direct execution (./script.sh)
        // fails with Permission denied due to kernel FUSE noexec mount flag.
        // Executing via bash / sh reads the file directly without execve, bypassing noexec!
        val forwardCmd = if (trimmed.startsWith("./") && trimmed.endsWith(".sh")) {
            if (session.mode == TerminalSessionMode.PROOT || session.mode == TerminalSessionMode.CHROOT) {
                "bash $trimmed"
            } else {
                "sh $trimmed"
            }
        } else {
            raw
        }
        ptyManager.sendLine(sessionId, forwardCmd)
        return
    }

    val clean = raw.trim()
    val rootfsPath = st.realDevice?.rootfsPath ?: BrowKnowNative.rootfsDir(ctx).absolutePath
    val prompt = formatShortPrompt(session.mode, session.cwd, rootfsPath)

    updateSession(sessionId) { s ->
        s.copy(
            lines = (s.lines + TerminalLine(genId(), "$prompt$clean", "prompt")).takeLast(320),
            history = (s.history.filterNot { it == clean } + clean).takeLast(60)
        )
    }

    when {
        clean == "clear" -> {
            clearTerminalSession(sessionId)
            return
        }
        clean == "pwd" -> {
            updateSession(sessionId) { s ->
                s.copy(lines = (s.lines + TerminalLine(genId(), s.cwd, "out")).takeLast(320))
            }
            return
        }
        clean == "pty" -> {
            startPtyInSession(sessionId)
            return
        }
        clean == "exit" -> {
            if (st.terminalSessions.size > 1) closeTerminalSession(sessionId)
            else goHome()
            return
        }
        clean == "proot --version" -> {
            viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
                val (code, out) = runCatching { BrowKnowNative.testProotVersion(ctx) }
                    .getOrElse { 126 to (it.message ?: "Error invocando libproot.so") }
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "ok" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(320))
                    }
                }
            }
            return
        }
        clean.startsWith("proot:") -> {
            val inner = clean.removePrefix("proot:").trim()
            if (inner.isEmpty()) return
            updateSession(sessionId) { it.copy(running = true) }
            viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
                val (code, out) = runCatching { BrowKnowNative.execInDebianRootfs(ctx, inner) }
                    .getOrElse { 126 to (it.message ?: "Error ejecutando proot") }
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(320), running = false)
                    }
                }
            }
            return
        }
        clean == "cd" || clean.startsWith("cd ") -> {
            val arg = if (clean == "cd") PublicMediaStore.preferredTerminalHome(ctx) else clean.removePrefix("cd ").trim().trim('"')
            val expanded = when {
                arg == "~" -> PublicMediaStore.preferredTerminalHome(ctx)
                arg.startsWith("~/") -> PublicMediaStore.preferredTerminalHome(ctx) + arg.removePrefix("~")
                else -> arg
            }
            val candidate = if (expanded.startsWith("/")) File(expanded) else File(session.cwd, expanded)
            val resolved = runCatching { candidate.canonicalPath }.getOrDefault(session.cwd)
            val useRoot = session.mode == TerminalSessionMode.ROOT && st.caps.rootGranted && st.caps.rootPresent
            if (File(resolved).isDirectory || useRoot) {
                updateSession(sessionId) { it.copy(cwd = resolved) }
            } else {
                updateSession(sessionId) { s ->
                    s.copy(lines = (s.lines + TerminalLine(genId(), "cd: $arg: no existe", "err")).takeLast(320))
                }
            }
            return
        }
        clean.startsWith("!") -> {
            runRealShellInSession(sessionId, clean.removePrefix("!").trim(), session.cwd, useRoot = false)
            return
        }
    }

    val head = clean.substringBefore(' ').lowercase()
    val builtIns = setOf("help", "priv", "diag", "compat", "open", "split", "apt", "wifi", "bt", "bright", "vol", "rot", "wallpaper", "shizuku", "root", "engine", "neofetch", "linux")
    if (head in builtIns && session.mode != TerminalSessionMode.PROOT && session.mode != TerminalSessionMode.CHROOT) {
        submitTerminalCommand(clean)
        return
    }

    val execScriptCmd = if (clean.startsWith("./") && clean.endsWith(".sh")) {
        if (session.mode == TerminalSessionMode.PROOT || session.mode == TerminalSessionMode.CHROOT) "bash $clean" else "sh $clean"
    } else clean

    when (session.mode) {
        TerminalSessionMode.CHROOT -> {
            updateSession(sessionId) { it.copy(running = true) }
            viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
                val (code, out) = runCatching { BrowKnowNative.execInChroot(ctx, execScriptCmd, cwd = session.cwd) }
                    .getOrElse { 126 to (it.message ?: "Error ejecutando chroot") }
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(320), running = false)
                    }
                }
            }
        }
        TerminalSessionMode.PROOT -> {
            updateSession(sessionId) { it.copy(running = true) }
            viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
                val (code, out) = runCatching { BrowKnowNative.execInDebianRootfs(ctx, execScriptCmd) }
                    .getOrElse { 126 to (it.message ?: "Error ejecutando proot") }
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(320), running = false)
                    }
                }
            }
        }
        TerminalSessionMode.ROOT -> {
            val wantRoot = st.caps.rootGranted && st.caps.rootPresent
            runRealShellInSession(sessionId, execScriptCmd, session.cwd, useRoot = wantRoot)
        }
        TerminalSessionMode.ANDROID -> {
            runRealShellInSession(sessionId, execScriptCmd, session.cwd, useRoot = false)
        }
    }
}

private fun LauncherViewModel.runRealShellInSession(
    sessionId: String,
    cmd: String,
    cwd: String,
    useRoot: Boolean
) {
    val bridge = AndroidSystemBridge(getApplication())
    val safeCwd = "'" + cwd.replace("'", "'\"'\"'") + "'"
    val wrapped = "cd $safeCwd 2>/dev/null; $cmd"
    updateSession(sessionId) { it.copy(running = true) }
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val (code, out) = runCatching { bridge.execRealShell(wrapped, useRoot = useRoot, timeoutMs = 12_000L) }
            .getOrElse { 127 to (it.message ?: "Error ejecutando shell") }
        withContext(Dispatchers.Main) {
            updateSession(sessionId) { s ->
                val linesList = mutableListOf<TerminalLine>()
                linesList += out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                if (cmd.startsWith("chmod") && (out.contains("Operation not permitted") || out.contains("Permission denied"))) {
                    linesList += TerminalLine(genId(), "Aviso: En /sdcard el sistema de archivos FUSE bloquea chmod (+x). Usa 'bash script.sh' o 'sh script.sh' para ejecutarlo directamente.", "warn")
                }
                s.copy(lines = (s.lines + linesList).takeLast(320), running = false)
            }
        }
    }
}
