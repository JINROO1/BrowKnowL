package com.browknow.launcher.bridge

import androidx.compose.runtime.Immutable

enum class TerminalSessionMode(val label: String, val badge: String, val symbol: String) {
    ANDROID("Android sh", "sh", "$"),
    ROOT("Root su", "root", "#"),
    PROOT("Linux proot", "linux", "λ"),
    CHROOT("Linux chroot", "chroot", "#λ")
}

@Immutable
data class TerminalSession(
    val id: String,
    val title: String,
    val mode: TerminalSessionMode,
    val cwd: String,
    val lines: List<TerminalLine>,
    val history: List<String> = emptyList(),
    val running: Boolean = false,
    val ptyAlive: Boolean = false
)

/** Formats a path into a concise prompt token (never wraps across two lines on phones). */
fun shortTerminalPath(cwd: String, rootfsPath: String = ""): String {
    val clean = cwd.trimEnd('/').ifEmpty { "/" }
    return when {
        clean == "/" -> "/"
        rootfsPath.isNotBlank() && clean == rootfsPath.trimEnd('/') -> "/"
        rootfsPath.isNotBlank() && clean.startsWith(rootfsPath.trimEnd('/') + "/") -> {
            val rel = clean.removePrefix(rootfsPath.trimEnd('/'))
            if (rel.length <= 12) rel else "…/${rel.substringAfterLast('/')}"
        }
        clean == "/storage/emulated/0" || clean == "/sdcard" -> "~"
        clean.startsWith("/storage/emulated/0/") -> {
            val rel = clean.removePrefix("/storage/emulated/0/")
            if (rel.length <= 12) "~/$rel" else "…/${rel.substringAfterLast('/')}"
        }
        clean.startsWith("/sdcard/") -> {
            val rel = clean.removePrefix("/sdcard/")
            if (rel.length <= 12) "~/$rel" else "…/${rel.substringAfterLast('/')}"
        }
        clean.endsWith("/com.browknow.launcher/files") -> "app"
        clean.contains("/com.browknow.launcher/files/") -> {
            val tail = clean.substringAfter("/com.browknow.launcher/files/")
            if (tail.length <= 10) "app/$tail" else "…/${tail.substringAfterLast('/')}"
        }
        clean.length <= 12 -> clean
        else -> "…/${clean.substringAfterLast('/')}"
    }
}

fun formatShortPrompt(mode: TerminalSessionMode, cwd: String, rootfsPath: String = ""): String {
    val p = shortTerminalPath(cwd, rootfsPath)
    return "${mode.badge}:$p${mode.symbol} "
}
