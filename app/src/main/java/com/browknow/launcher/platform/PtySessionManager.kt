package com.browknow.launcher.platform

import android.content.Context
import com.browknow.launcher.bridge.TerminalSessionMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages live interactive POSIX PTY shells per terminal session across navigation.
 */
class PtySessionManager(private val scope: CoroutineScope) {

    private data class ActivePty(
        val handle: PtyProcessHandle,
        val readerJob: Job
    )

    private val sessions = ConcurrentHashMap<String, ActivePty>()

    fun isRunning(sessionId: String): Boolean = sessions[sessionId]?.readerJob?.isActive == true

    fun startPty(
        context: Context,
        sessionId: String,
        mode: TerminalSessionMode,
        cwd: String,
        rows: Int = 34,
        cols: Int = 86,
        onChunk: (String) -> Unit,
        onExit: (String) -> Unit
    ): Boolean {
        stopPty(sessionId)
        if (!BrowKnowNative.isLoaded()) return false

        val env = LinkedHashMap<String, String>()
        env["TERM"] = "xterm-256color"
        env["COLORTERM"] = "truecolor"
        env["LANG"] = "C.UTF-8"

        val cmdArgs: List<String>
        val effectiveCwd: String

        when (mode) {
            TerminalSessionMode.CHROOT -> {
                val built = BrowKnowNative.buildChrootCommand(
                    context = context,
                    innerCommand = null,
                    interactiveLoginShell = true,
                    cwd = cwd
                ) ?: return false
                env["HOME"] = "/root"
                env["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
                env["PS1"] = "\\[\\e[33m\\]chroot:\\w\\[\\e[0m\\]# "
                cmdArgs = built
                effectiveCwd = if (File(cwd).isDirectory) cwd else "/"
            }
            TerminalSessionMode.PROOT -> {
                val built = BrowKnowNative.buildProotCommand(
                    context = context,
                    innerCommand = null,
                    fakeRoot = true,
                    interactiveLoginShell = true,
                    cwd = cwd
                ) ?: return false
                BrowKnowNative.buildProotEnv(context, env)
                env["HOME"] = "/root"
                env["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
                env["PS1"] = "\\[\\e[36m\\]linux:\\w\\[\\e[0m\\]\\$ "
                cmdArgs = built
                effectiveCwd = if (File(cwd).isDirectory) cwd else context.filesDir.absolutePath
            }
            TerminalSessionMode.ROOT -> {
                env["HOME"] = "/data/local/tmp"
                env["PATH"] = System.getenv("PATH") ?: "/system/bin:/system/xbin:/sbin:/vendor/bin"
                cmdArgs = listOf("su")
                effectiveCwd = if (File(cwd).isDirectory) cwd else "/"
            }
            TerminalSessionMode.ANDROID -> {
                val home = PublicMediaStore.preferredTerminalHome(context)
                env["HOME"] = home
                env["PATH"] = System.getenv("PATH") ?: "/system/bin:/system/xbin"
                env["PS1"] = "\\[\\e[32m\\]sh:\\W\\[\\e[0m\\]\\$ "
                val sh = if (File("/system/bin/sh").exists()) "/system/bin/sh" else "sh"
                cmdArgs = listOf(sh, "-i")
                effectiveCwd = if (File(cwd).isDirectory) cwd else home
            }
        }

        val handle = BrowKnowNative.ptySpawn(cmdArgs, effectiveCwd, env, rows, cols) ?: return false

        val job = scope.launch(Dispatchers.IO) {
            val decoder = Charsets.UTF_8
            try {
                while (isActive) {
                    val bytes = BrowKnowNative.ptyRead(handle.masterFd, 8192)
                    if (bytes == null) {
                        break
                    }
                    if (bytes.isNotEmpty()) {
                        val text = String(bytes, decoder)
                        withContext(Dispatchers.Main) {
                            onChunk(text)
                        }
                    }
                }
            } finally {
                BrowKnowNative.ptyClose(handle)
                sessions.remove(sessionId)
                withContext(Dispatchers.Main) {
                    onExit("Proceso PTY finalizado (pid=${handle.pid})")
                }
            }
        }

        sessions[sessionId] = ActivePty(handle, job)
        return true
    }

    fun writeInput(sessionId: String, text: String): Boolean {
        val active = sessions[sessionId] ?: return false
        return BrowKnowNative.ptyWrite(active.handle.masterFd, text.toByteArray(Charsets.UTF_8)) >= 0
    }

    fun sendLine(sessionId: String, line: String): Boolean =
        writeInput(sessionId, line + "\n")

    fun sendSignalOrControl(sessionId: String, controlByte: Byte, signal: Int? = null): Boolean {
        val active = sessions[sessionId] ?: return false
        BrowKnowNative.ptyWrite(active.handle.masterFd, byteArrayOf(controlByte))
        if (signal != null) {
            BrowKnowNative.ptyKill(active.handle.pid, signal)
        }
        return true
    }

    fun resize(sessionId: String, rows: Int, cols: Int) {
        val active = sessions[sessionId] ?: return
        BrowKnowNative.ptyResize(active.handle.masterFd, rows, cols)
    }

    fun stopPty(sessionId: String) {
        val active = sessions.remove(sessionId) ?: return
        active.readerJob.cancel()
        BrowKnowNative.ptyKill(active.handle.pid, 15)
        BrowKnowNative.ptyClose(active.handle)
    }

    fun stopAll() {
        sessions.keys.toList().forEach { stopPty(it) }
    }
}
