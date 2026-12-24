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

private fun LauncherViewModel.updateSession(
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

fun LauncherViewModel.newTerminalSession(
    mode: TerminalSessionMode? = null,
    customTitle: String? = null
) {
    val st = _uiState.value
    val ctx = getApplication<android.app.Application>()
    val chosenMode = mode ?: when {
        st.caps.rootGranted && st.caps.rootPresent -> TerminalSessionMode.ROOT
        st.realDevice?.rootfsInstalled == true -> TerminalSessionMode.PROOT
        else -> TerminalSessionMode.ANDROID
    }
    val nextNum = st.terminalSessions.size + 1
    val id = "sess_${genId()}"
    val title = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: "${chosenMode.badge} $nextNum"
    val startCwd = if (chosenMode == TerminalSessionMode.PROOT) {
        BrowKnowNative.rootfsDir(ctx).absolutePath
    } else {
        PublicMediaStore.preferredTerminalHome(ctx)
    }
    val banner = when (chosenMode) {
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
        history = listOf("ls", "pwd", "id", "uname -a", "help")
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
    val ctx = getApplication<android.app.Application>()
    updateSession(id) { s ->
        val nextCwd = if (mode == TerminalSessionMode.PROOT) {
            BrowKnowNative.rootfsDir(ctx).absolutePath
        } else if (s.mode == TerminalSessionMode.PROOT) {
            PublicMediaStore.preferredTerminalHome(ctx)
        } else s.cwd
        s.copy(
            mode = mode,
            cwd = nextCwd,
            lines = (s.lines + TerminalLine(genId(), "Modo cambiado a ${mode.label}", "info")).takeLast(200)
        )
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
}

fun LauncherViewModel.closeTerminalSession(id: String) {
    val st = _uiState.value
    if (st.terminalSessions.size <= 1) {
        clearTerminalSession(id)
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
            lines = (s.lines + TerminalLine(genId(), "cwd → $cwd", "info")).takeLast(200)
        )
    }
}

fun LauncherViewModel.execTerminalInSession(sessionId: String, rawCommand: String) {
    val raw = rawCommand.trim()
    if (raw.isEmpty()) return
    val st = _uiState.value
    val session = st.terminalSessions.firstOrNull { it.id == sessionId } ?: return
    val ctx = getApplication<android.app.Application>()
    val rootfsPath = st.realDevice?.rootfsPath ?: BrowKnowNative.rootfsDir(ctx).absolutePath
    val prompt = formatShortPrompt(session.mode, session.cwd, rootfsPath)

    updateSession(sessionId) { s ->
        s.copy(
            lines = (s.lines + TerminalLine(genId(), "$prompt$raw", "prompt")).takeLast(200),
            history = (s.history.filterNot { it == raw } + raw).takeLast(50)
        )
    }

    when {
        raw == "clear" -> {
            clearTerminalSession(sessionId)
            return
        }
        raw == "pwd" -> {
            updateSession(sessionId) { s ->
                s.copy(lines = (s.lines + TerminalLine(genId(), s.cwd, "out")).takeLast(200))
            }
            return
        }
        raw == "exit" -> {
            if (st.terminalSessions.size > 1) closeTerminalSession(sessionId)
            else goHome()
            return
        }
        raw == "proot --version" -> {
            viewModelScope.launch(Dispatchers.IO) {
                val (code, out) = BrowKnowNative.testProotVersion(ctx)
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "ok" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(200))
                    }
                }
            }
            return
        }
        raw.startsWith("proot:") -> {
            val inner = raw.removePrefix("proot:").trim()
            if (inner.isEmpty()) return
            updateSession(sessionId) { it.copy(running = true) }
            viewModelScope.launch(Dispatchers.IO) {
                val (code, out) = BrowKnowNative.execInDebianRootfs(ctx, inner)
                withContext(Dispatchers.Main) {
                    updateSession(sessionId) { s ->
                        val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                        s.copy(lines = (s.lines + added).takeLast(200), running = false)
                    }
                }
            }
            return
        }
        raw == "cd" || raw.startsWith("cd ") -> {
            val arg = if (raw == "cd") PublicMediaStore.preferredTerminalHome(ctx) else raw.removePrefix("cd ").trim().trim('"')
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
                    s.copy(lines = (s.lines + TerminalLine(genId(), "cd: $arg: no existe", "err")).takeLast(200))
                }
            }
            return
        }
        raw.startsWith("!") -> {
            runRealShellInSession(sessionId, raw.removePrefix("!").trim(), session.cwd, useRoot = false)
            return
        }
    }

    val head = raw.substringBefore(' ').lowercase()
    val builtIns = setOf("help", "priv", "diag", "compat", "open", "split", "apt", "wifi", "bt", "bright", "vol", "rot", "wallpaper", "shizuku", "root", "engine", "neofetch", "linux")
    if (head in builtIns && session.mode != TerminalSessionMode.PROOT) {
        submitTerminalCommand(raw)
        return
    }

    if (session.mode == TerminalSessionMode.PROOT) {
        updateSession(sessionId) { it.copy(running = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val (code, out) = BrowKnowNative.execInDebianRootfs(ctx, raw)
            withContext(Dispatchers.Main) {
                updateSession(sessionId) { s ->
                    val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                    s.copy(lines = (s.lines + added).takeLast(200), running = false)
                }
            }
        }
    } else {
        val wantRoot = session.mode == TerminalSessionMode.ROOT && st.caps.rootGranted && st.caps.rootPresent
        runRealShellInSession(sessionId, raw, session.cwd, useRoot = wantRoot)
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
    viewModelScope.launch(Dispatchers.IO) {
        val (code, out) = bridge.execRealShell(wrapped, useRoot = useRoot, timeoutMs = 12_000L)
        withContext(Dispatchers.Main) {
            updateSession(sessionId) { s ->
                val added = out.lines().map { TerminalLine(genId(), it, if (code == 0) "out" else "err") }
                s.copy(lines = (s.lines + added).takeLast(200), running = false)
            }
        }
    }
}
