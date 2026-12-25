package com.browknow.launcher.platform

import androidx.compose.runtime.Immutable

enum class IconShapeStyle(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circular"),
    ROUNDED_SQUARE("Cuadrada"),
    TEARDROP("Gota")
}

enum class TerminalColorTheme(
    val label: String,
    val bgHex: Long,
    val textHex: Long,
    val infoHex: Long,
    val okHex: Long,
    val warnHex: Long,
    val errHex: Long,
    val barBgHex: Long
) {
    DEFAULT("BrowKnow", 0xFF050A0E, 0xFFD5E6E3, 0xFF3FD0FF, 0xFF3DDC84, 0xFFFFC145, 0xFFFF5C5C, 0xFF0C1820),
    DRACULA("Dracula", 0xFF282A36, 0xFFF8F8F2, 0xFF8BE9FD, 0xFF50FA7B, 0xFFF1FA8C, 0xFFFF5555, 0xFF1E1F29),
    NORD("Nord", 0xFF2E3440, 0xFFECEFF4, 0xFF88C0D0, 0xFFA3BE8C, 0xFFEBCB8B, 0xFFBF616A, 0xFF242933),
    SOLARIZED("Solarized", 0xFF002B36, 0xFFEEE8D5, 0xFF2AA198, 0xFF859900, 0xFFB58900, 0xFFDC322F, 0xFF073642),
    MATRIX("Matrix", 0xFF020804, 0xFFB8FFB8, 0xFF00E676, 0xFF00FF41, 0xFFAEEA00, 0xFFFF3D00, 0xFF06150A)
}

@Immutable
data class VncMacro(
    val id: String,
    val label: String,
    val modifiers: List<Int>,
    val keySym: Int
)

fun defaultVncMacros(): List<VncMacro> = listOf(
    VncMacro("m_term", "Ctrl+Alt+T", listOf(RfbVncClient.KEY_CTRL_L, RfbVncClient.KEY_ALT_L), 't'.code),
    VncMacro("m_alttab", "Alt+Tab", listOf(RfbVncClient.KEY_ALT_L), RfbVncClient.KEY_TAB),
    VncMacro("m_super", "Super", emptyList(), RfbVncClient.KEY_SUPER_L),
    VncMacro("m_copy", "Ctrl+C", listOf(RfbVncClient.KEY_CTRL_L), 'c'.code),
    VncMacro("m_paste", "Ctrl+V", listOf(RfbVncClient.KEY_CTRL_L), 'v'.code),
    VncMacro("m_save", "Ctrl+S", listOf(RfbVncClient.KEY_CTRL_L), 's'.code),
    VncMacro("m_close", "Alt+F4", listOf(RfbVncClient.KEY_ALT_L), RfbVncClient.fKeySym(4)),
    VncMacro("m_task", "Ctrl+Shift+Esc", listOf(RfbVncClient.KEY_CTRL_L, RfbVncClient.KEY_SHIFT_L), RfbVncClient.KEY_ESCAPE)
)

enum class StartupScriptTrigger(val label: String) {
    ON_DESKTOP_START("Al iniciar escritorio"),
    ON_MANUAL("Solo manual"),
    ON_CHARGING("Al conectar cargador")
}

@Immutable
data class StartupScript(
    val id: String,
    val name: String,
    val command: String,
    val trigger: StartupScriptTrigger = StartupScriptTrigger.ON_MANUAL,
    val enabled: Boolean = true
)

@Immutable
data class SshTunnelProfile(
    val id: String,
    val label: String,
    val user: String,
    val host: String,
    val sshPort: Int = 22,
    val localPort: Int = 8080,
    val remoteHost: String = "127.0.0.1",
    val remotePort: Int = 80
) {
    /** Generates a safe OpenSSH local port-forwarding command without storing passwords. */
    fun buildSshCommand(): String {
        val safeUser = user.trim().ifBlank { "root" }
        val safeHost = host.trim()
        val safeSshPort = sshPort.coerceIn(1, 65535)
        val safeLocalPort = localPort.coerceIn(1024, 65535)
        val safeRemoteHost = remoteHost.trim().ifBlank { "127.0.0.1" }
        val safeRemotePort = remotePort.coerceIn(1, 65535)
        return "ssh -N -L $safeLocalPort:$safeRemoteHost:$safeRemotePort -p $safeSshPort $safeUser@$safeHost"
    }
}

object TerminalAutocomplete {
    /**
     * Suggests up to [limit] completions from recent command history and saved snippets,
     * preferring prefix matches over substring matches.
     */
    fun suggest(
        prefix: String,
        history: List<String>,
        snippets: List<TerminalSnippet>,
        limit: Int = 6
    ): List<String> {
        val q = prefix.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val pool = LinkedHashSet<String>()
        history.asReversed().forEach { h ->
            val t = h.trim()
            if (t.isNotEmpty() && t.lowercase() != q) pool.add(t)
        }
        snippets.forEach { s ->
            val t = s.command.trim()
            if (t.isNotEmpty() && t.lowercase() != q) pool.add(t)
        }
        val starts = pool.filter { it.lowercase().startsWith(q) }
        val contains = pool.filter { !it.lowercase().startsWith(q) && it.lowercase().contains(q) }
        return (starts + contains).take(limit)
    }
}
