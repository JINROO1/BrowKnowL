package com.browknow.launcher.platform

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class VncProfile(
    val id: String,
    val label: String,
    val host: String,
    val port: Int,
    val resolution: String = "1280x720",
    val isLocal: Boolean = false
)

enum class DesktopEnvironment(
    val id: String,
    val label: String,
    val aptPackages: String,
    val checkBinary: String,
    val startupLine: String
) {
    FLUXBOX(
        id = "fluxbox",
        label = "Fluxbox (Ligero)",
        aptPackages = "tigervnc-standalone-server fluxbox xterm dbus-x11 x11-xserver-utils",
        checkBinary = "usr/bin/fluxbox",
        startupLine = "dbus-launch --exit-with-session fluxbox &"
    ),
    XFCE4(
        id = "xfce4",
        label = "XFCE4 (Completo)",
        aptPackages = "tigervnc-standalone-server xfce4 xfce4-terminal dbus-x11 x11-xserver-utils",
        checkBinary = "usr/bin/startxfce4",
        startupLine = "dbus-launch --exit-with-session startxfce4 &"
    ),
    LXDE(
        id = "lxde",
        label = "LXDE (Clásico)",
        aptPackages = "tigervnc-standalone-server lxde-core lxterminal dbus-x11 x11-xserver-utils",
        checkBinary = "usr/bin/startlxde",
        startupLine = "dbus-launch --exit-with-session startlxde &"
    ),
    XTERM_ONLY(
        id = "xterm",
        label = "Solo xterm",
        aptPackages = "tigervnc-standalone-server xterm dbus-x11",
        checkBinary = "usr/bin/xterm",
        startupLine = "xterm -geometry 100x32+20+20 &"
    )
}

/**
 * Stores non-sensitive VNC connection bookmarks (never persists plaintext passwords).
 */
object VncProfilesStore {
    private const val PREFS = "browknow_vnc_profiles"
    private const val KEY_LIST = "profiles_json"

    fun defaultProfiles(): List<VncProfile> = listOf(
        VncProfile(
            id = "local_debian",
            label = "Debian Local :5901",
            host = "127.0.0.1",
            port = 5901,
            resolution = "1280x720",
            isLocal = true
        )
    )

    fun load(context: Context): List<VncProfile> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LIST, null)
            ?: return defaultProfiles()
        return parseJson(raw).ifEmpty { defaultProfiles() }
    }

    fun save(context: Context, list: List<VncProfile>) {
        val json = toJson(list)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, json)
            .apply()
    }

    fun toJson(list: List<VncProfile>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("host", p.host)
                    put("port", p.port)
                    put("resolution", p.resolution)
                    put("isLocal", p.isLocal)
                }
            )
        }
        return arr.toString()
    }

    fun parseJson(raw: String): List<VncProfile> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val host = o.optString("host").trim()
            val port = o.optInt("port", 5901)
            if (!RfbVncClient.isValidHostAndPort(host, port)) return@mapNotNull null
            VncProfile(
                id = o.optString("id").ifBlank { "p_$i" },
                label = o.optString("label").ifBlank { "$host:$port" },
                host = host,
                port = port,
                resolution = o.optString("resolution").ifBlank { "1280x720" },
                isLocal = o.optBoolean("isLocal", false)
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * Generates safe PRoot shell scripts for launching and stopping the integrated
 * local TigerVNC / Xvnc server without `pkill -f` self-termination or quoting bugs.
 */
object VncLaunchScriptBuilder {
    val VNC_SERVER_CANDIDATES = listOf(
        "usr/bin/Xtigervnc",
        "usr/bin/Xvnc",
        "usr/bin/Xtightvnc",
        "usr/bin/tigervncserver",
        "usr/bin/vncserver"
    )

    private val resolutionRegex = Regex("^\\d{3,4}x\\d{3,4}$")

    fun sanitizeResolution(raw: String): String =
        raw.trim().takeIf { resolutionRegex.matches(it) } ?: "1280x720"

    fun buildStopCommand(): String =
        "pkill -x Xtigervnc 2>/dev/null || true; " +
            "pkill -x Xvnc 2>/dev/null || true; " +
            "pkill -x Xtightvnc 2>/dev/null || true; " +
            "rm -f /tmp/.X1-lock /tmp/.X11-unix/X1 2>/dev/null || true"

    fun buildStartScript(
        env: DesktopEnvironment,
        resolution: String,
        displayNum: Int = 1,
        rfbPort: Int = 5901,
        enableAudio: Boolean = false,
        startupScripts: List<String> = emptyList()
    ): String {
        val safeRes = sanitizeResolution(resolution)
        val safePort = rfbPort.coerceIn(1024, 65535)
        val safeDisplay = displayNum.coerceIn(1, 99)
        val wmFallback = when (env) {
            DesktopEnvironment.FLUXBOX -> "fluxbox &"
            DesktopEnvironment.XFCE4 -> "startxfce4 &"
            DesktopEnvironment.LXDE -> "startlxde &"
            DesktopEnvironment.XTERM_ONLY -> "xterm -geometry 100x32+20+20 &"
        }
        return buildString {
            appendLine("#!/bin/sh")
            appendLine("export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
            appendLine("export HOME=/root")
            appendLine("export USER=root")
            appendLine("export LANG=C.UTF-8")
            appendLine("export TMPDIR=/tmp")
            appendLine("export XDG_RUNTIME_DIR=/tmp")
            appendLine("export DISPLAY=:$safeDisplay")
            if (enableAudio) {
                appendLine(LinuxAudioBridge.buildPulseAudioStartSnippet())
            }
            appendLine("LOG=/tmp/xvnc.log")
            appendLine(": > \"\$LOG\"")
            appendLine("echo \"[browknow-vnc] Iniciando servidor X11 :$safeDisplay (puerto $safePort, $safeRes, ${env.id})\" >> \"\$LOG\"")
            appendLine("mkdir -p /root/.vnc /tmp/.X11-unix /run/dbus 2>/dev/null || true")
            appendLine("chmod 1777 /tmp/.X11-unix 2>/dev/null || true")
            appendLine("mkdir -p /dev/shm 2>/dev/null && chmod 1777 /dev/shm 2>/dev/null || true")
            appendLine("pkill -x Xtigervnc 2>/dev/null || true")
            appendLine("pkill -x Xvnc 2>/dev/null || true")
            appendLine("pkill -x Xtightvnc 2>/dev/null || true")
            appendLine("rm -f /tmp/.X$safeDisplay-lock /tmp/.X11-unix/X$safeDisplay 2>/dev/null || true")
            appendLine("VNC_BIN=\"\"")
            appendLine("for CAND in \$(command -v Xtigervnc 2>/dev/null) \$(command -v Xvnc 2>/dev/null) \$(command -v Xtightvnc 2>/dev/null) /usr/bin/Xtigervnc /usr/bin/Xvnc /usr/bin/Xtightvnc; do")
            appendLine("  if [ -n \"\$CAND\" ] && [ -x \"\$CAND\" ]; then VNC_BIN=\"\$CAND\"; break; fi")
            appendLine("done")
            appendLine("if [ -z \"\$VNC_BIN\" ]; then")
            appendLine("  echo '[browknow-vnc] ERROR: No se encontró Xtigervnc ni Xvnc en el rootfs. Reinstala tigervnc-standalone-server.' >> \"\$LOG\"")
            appendLine("  exit 127")
            appendLine("fi")
            appendLine("echo \"[browknow-vnc] Binario detectado: \$VNC_BIN\" >> \"\$LOG\"")
            appendLine("cat <<'BK_XSTARTUP' > /root/.vnc/xstartup")
            appendLine("#!/bin/sh")
            appendLine("unset SESSION_MANAGER")
            appendLine("unset DBUS_SESSION_BUS_ADDRESS")
            appendLine("export DISPLAY=:$safeDisplay")
            appendLine("export XDG_RUNTIME_DIR=/tmp")
            appendLine("export HOME=/root")
            if (enableAudio) {
                appendLine("export PULSE_SERVER=127.0.0.1:${LinuxAudioBridge.PULSE_PORT}")
            }
            appendLine("if command -v dbus-launch >/dev/null 2>&1; then")
            appendLine("  ${env.startupLine}")
            appendLine("else")
            appendLine("  $wmFallback")
            appendLine("fi")
            if (startupScripts.isNotEmpty()) {
                startupScripts.forEach { cmd ->
                    val clean = cmd.trim()
                    if (clean.isNotEmpty()) {
                        appendLine("( $clean ) >/tmp/startup_script.log 2>&1 &")
                    }
                }
            }
            appendLine("wait")
            appendLine("BK_XSTARTUP")
            appendLine("chmod +x /root/.vnc/xstartup")
            appendLine("EXTRA_ARGS=\"\"")
            appendLine("if [ -d /usr/share/X11/xkb ]; then EXTRA_ARGS=\"\$EXTRA_ARGS -xkbdir /usr/share/X11/xkb\"; fi")
            appendLine("XVNC_PID=\"\"")
            appendLine("try_launch() {")
            appendLine("  echo \"[browknow-vnc] Ejecutando: \$VNC_BIN :$safeDisplay \$*\" >> \"\$LOG\"")
            appendLine("  \"\$VNC_BIN\" :$safeDisplay \"\$@\" >> \"\$LOG\" 2>&1 &")
            appendLine("  CAND_PID=\$!")
            appendLine("  sleep 1")
            appendLine("  if kill -0 \"\$CAND_PID\" 2>/dev/null; then")
            appendLine("    XVNC_PID=\"\$CAND_PID\"")
            appendLine("    return 0")
            appendLine("  fi")
            appendLine("  echo \"[browknow-vnc] El intento salió prematuramente, probando alternativa...\" >> \"\$LOG\"")
            appendLine("  rm -f /tmp/.X$safeDisplay-lock /tmp/.X11-unix/X$safeDisplay 2>/dev/null || true")
            appendLine("  return 1")
            appendLine("}")
            appendLine("try_launch -rfbport $safePort -geometry $safeRes -depth 24 -SecurityTypes None -AlwaysShared -localhost yes -nolisten tcp \$EXTRA_ARGS || \\")
            appendLine("try_launch -rfbport $safePort -geometry $safeRes -depth 24 -SecurityTypes None -AlwaysShared -localhost yes -fp built-ins -nolisten tcp \$EXTRA_ARGS || \\")
            appendLine("try_launch -rfbport $safePort -geometry $safeRes -depth 24 -SecurityTypes None -AlwaysShared -localhost \$EXTRA_ARGS || \\")
            appendLine("try_launch -rfbport $safePort -geometry $safeRes -depth 24 -SecurityTypes None -AlwaysShared --I-KNOW-THIS-IS-INSECURE \$EXTRA_ARGS")
            appendLine("if [ -z \"\$XVNC_PID\" ]; then")
            appendLine("  echo '[browknow-vnc] ERROR: Ningún modo de inicio logró mantener activo el servidor VNC.' >> \"\$LOG\"")
            appendLine("  exit 1")
            appendLine("fi")
            appendLine("echo \"[browknow-vnc] Servidor activo con PID \$XVNC_PID\" >> \"\$LOG\"")
            appendLine("DISPLAY=:$safeDisplay sh /root/.vnc/xstartup >/tmp/xstartup.log 2>&1 &")
            appendLine("wait \"\$XVNC_PID\"")
        }
    }

    /**
     * Generates a safe PRoot command that dynamically resizes a running TigerVNC/Xvnc
     * X11 screen via xrandr without restarting the session or closing open windows.
     */
    fun buildResizeCommand(width: Int, height: Int, displayNum: Int = 1): String {
        val (safeW, safeH) = VncResolutionHelper.computeDesktopResolution(width, height)
        val modeName = "${safeW}x${safeH}"
        val safeDisplay = displayNum.coerceIn(1, 99)
        return buildString {
            append("export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin; ")
            append("export DISPLAY=:$safeDisplay; ")
            append("if command -v xrandr >/dev/null 2>&1; then ")
            append("OUT=\$(xrandr --query 2>/dev/null | awk '/ connected/{print \$1; exit}'); ")
            append("[ -z \"\$OUT\" ] && OUT=VNC-0; ")
            append("if ! xrandr --query 2>/dev/null | grep -q \" ${modeName} \"; then ")
            append("xrandr --newmode \"$modeName\" 60 $safeW $safeW $safeW $safeW $safeH $safeH $safeH $safeH 2>/dev/null || true; ")
            append("xrandr --addmode \"\$OUT\" \"$modeName\" 2>/dev/null || true; ")
            append("fi; ")
            append("xrandr --output \"\$OUT\" --mode \"$modeName\" 2>/dev/null || xrandr --fb $modeName 2>/dev/null || true; ")
            append("fi")
        }
    }
}

/**
 * Pure helper computing even, aspect-accurate VNC framebuffer resolutions matching
 * the phone's portrait or landscape dimensions.
 */
object VncResolutionHelper {
    fun computeDesktopResolution(
        rawWidth: Int,
        rawHeight: Int,
        scaleFactor: Float = 1f,
        minDim: Int = 320,
        maxDim: Int = 3840
    ): Pair<Int, Int> {
        val w0 = rawWidth.coerceAtLeast(1)
        val h0 = rawHeight.coerceAtLeast(1)
        val safeScale = scaleFactor.coerceIn(0.25f, 1.5f)
        var w = (w0 * safeScale).toFloat()
        var h = (h0 * safeScale).toFloat()

        val maxSide = maxOf(w, h)
        if (maxSide > maxDim) {
            val down = maxDim / maxSide
            w *= down
            h *= down
        }
        val minSide = minOf(w, h)
        if (minSide < minDim) {
            val up = minDim / minSide
            w *= up
            h *= up
            val clampedMax = maxOf(w, h)
            if (clampedMax > maxDim) {
                val fit = maxDim / clampedMax
                w *= fit
                h *= fit
            }
        }
        // Align to even pixel counts for X11/RFB encoder compatibility
        val finalW = (w.toInt() and 1.inv()).coerceIn(64, maxDim)
        val finalH = (h.toInt() and 1.inv()).coerceIn(64, maxDim)
        return finalW to finalH
    }

    fun shouldResize(
        currentWidth: Int,
        currentHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        tolerancePx: Int = 24
    ): Boolean {
        if (currentWidth <= 0 || currentHeight <= 0) return false
        return kotlin.math.abs(currentWidth - targetWidth) > tolerancePx ||
            kotlin.math.abs(currentHeight - targetHeight) > tolerancePx
    }

    fun formatResolution(width: Int, height: Int): String = "${width}x${height}"
}
