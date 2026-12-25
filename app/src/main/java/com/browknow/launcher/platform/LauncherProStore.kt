package com.browknow.launcher.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent preferences for advanced customization: icon shapes, dock size,
 * Home/Dock ordering, terminal themes & history, VNC macros & sensitivity,
 * startup automation scripts, and SSH tunnel profiles (no passwords ever stored).
 */
object LauncherProStore {
    private const val PREFS = "browknow_pro_store"
    private const val KEY_ICON_SHAPE = "icon_shape_style"
    private const val KEY_DOCK_MAX = "dock_max_icons"
    private const val KEY_TERM_THEME = "terminal_color_theme"
    private const val KEY_TERM_HISTORY = "terminal_history_json"
    private const val KEY_VNC_MACROS = "vnc_macros_json"
    private const val KEY_VNC_SENS = "vnc_trackpad_sensitivity"
    private const val KEY_SCRIPTS = "startup_scripts_json"
    private const val KEY_SSH_TUNNELS = "ssh_tunnels_json"
    private const val KEY_HOME_ORDER = "home_app_order_json"
    private const val KEY_DOCK_ORDER = "dock_app_order_json"

    private const val MAX_HISTORY = 150

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun bump() {
        _version.value = _version.value + 1
    }

    fun loadIconShape(ctx: Context): IconShapeStyle {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ICON_SHAPE, null)
            ?: return IconShapeStyle.SQUIRCLE
        return runCatching { IconShapeStyle.valueOf(raw) }.getOrDefault(IconShapeStyle.SQUIRCLE)
    }

    fun saveIconShape(ctx: Context, style: IconShapeStyle) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ICON_SHAPE, style.name).apply()
        bump()
    }

    fun loadDockMaxIcons(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_DOCK_MAX, 4).coerceIn(3, 6)

    fun saveDockMaxIcons(ctx: Context, count: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_DOCK_MAX, count.coerceIn(3, 6)).apply()
        bump()
    }

    fun loadTerminalTheme(ctx: Context): TerminalColorTheme {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TERM_THEME, null)
            ?: return TerminalColorTheme.DEFAULT
        return runCatching { TerminalColorTheme.valueOf(raw) }.getOrDefault(TerminalColorTheme.DEFAULT)
    }

    fun saveTerminalTheme(ctx: Context, theme: TerminalColorTheme) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TERM_THEME, theme.name).apply()
        bump()
    }

    fun loadTerminalHistory(ctx: Context): List<String> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TERM_HISTORY, null)
            ?: return emptyList()
        return parseStringList(raw)
    }

    fun appendTerminalHistory(ctx: Context, command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return
        val existing = loadTerminalHistory(ctx).filterNot { it == trimmed }
        val updated = (existing + trimmed).takeLast(MAX_HISTORY)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TERM_HISTORY, stringListToJson(updated)).apply()
        bump()
    }

    fun clearTerminalHistory(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_TERM_HISTORY).apply()
        bump()
    }

    fun loadVncSensitivity(ctx: Context): Float =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_VNC_SENS, 1.35f).coerceIn(0.5f, 2.5f)

    fun saveVncSensitivity(ctx: Context, value: Float) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_VNC_SENS, value.coerceIn(0.5f, 2.5f)).apply()
        bump()
    }

    fun loadVncMacros(ctx: Context): List<VncMacro> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_VNC_MACROS, null)
            ?: return defaultVncMacros()
        return parseVncMacros(raw).ifEmpty { defaultVncMacros() }
    }

    fun saveVncMacros(ctx: Context, list: List<VncMacro>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_VNC_MACROS, vncMacrosToJson(list)).apply()
        bump()
    }

    fun vncMacrosToJson(list: List<VncMacro>): String = JSONArray().apply {
        list.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("label", m.label)
                put("keySym", m.keySym)
                put("modifiers", JSONArray().apply { m.modifiers.forEach { put(it) } })
            })
        }
    }.toString()

    fun parseVncMacros(raw: String): List<VncMacro> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val keySym = o.optInt("keySym", 0)
            if (keySym == 0) return@mapNotNull null
            val modsArr = o.optJSONArray("modifiers") ?: JSONArray()
            val mods = (0 until modsArr.length()).mapNotNull { j ->
                modsArr.optInt(j, 0).takeIf { it != 0 }
            }
            VncMacro(
                id = o.optString("id").ifBlank { "macro_$i" },
                label = o.optString("label").ifBlank { "Macro ${i + 1}" },
                modifiers = mods,
                keySym = keySym
            )
        }
    }.getOrDefault(emptyList())

    fun loadStartupScripts(ctx: Context): List<StartupScript> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SCRIPTS, null)
            ?: return emptyList()
        return parseStartupScripts(raw)
    }

    fun saveStartupScripts(ctx: Context, list: List<StartupScript>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SCRIPTS, startupScriptsToJson(list)).apply()
        bump()
    }

    fun startupScriptsToJson(list: List<StartupScript>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("command", s.command)
                put("trigger", s.trigger.name)
                put("enabled", s.enabled)
            })
        }
    }.toString()

    fun parseStartupScripts(raw: String): List<StartupScript> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val cmd = o.optString("command").trim()
            if (cmd.isEmpty()) return@mapNotNull null
            val trigger = runCatching { StartupScriptTrigger.valueOf(o.optString("trigger")) }
                .getOrDefault(StartupScriptTrigger.ON_MANUAL)
            StartupScript(
                id = o.optString("id").ifBlank { "scr_$i" },
                name = o.optString("name").ifBlank { cmd.take(18) },
                command = cmd,
                trigger = trigger,
                enabled = o.optBoolean("enabled", true)
            )
        }
    }.getOrDefault(emptyList())

    fun loadSshTunnels(ctx: Context): List<SshTunnelProfile> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SSH_TUNNELS, null)
            ?: return emptyList()
        return parseSshTunnels(raw)
    }

    fun saveSshTunnels(ctx: Context, list: List<SshTunnelProfile>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SSH_TUNNELS, sshTunnelsToJson(list)).apply()
        bump()
    }

    fun sshTunnelsToJson(list: List<SshTunnelProfile>): String = JSONArray().apply {
        list.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("label", t.label)
                put("user", t.user)
                put("host", t.host)
                put("sshPort", t.sshPort)
                put("localPort", t.localPort)
                put("remoteHost", t.remoteHost)
                put("remotePort", t.remotePort)
            })
        }
    }.toString()

    fun parseSshTunnels(raw: String): List<SshTunnelProfile> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val host = o.optString("host").trim()
            if (host.isEmpty()) return@mapNotNull null
            SshTunnelProfile(
                id = o.optString("id").ifBlank { "ssh_$i" },
                label = o.optString("label").ifBlank { host },
                user = o.optString("user").ifBlank { "root" },
                host = host,
                sshPort = o.optInt("sshPort", 22).coerceIn(1, 65535),
                localPort = o.optInt("localPort", 8080).coerceIn(1024, 65535),
                remoteHost = o.optString("remoteHost").ifBlank { "127.0.0.1" },
                remotePort = o.optInt("remotePort", 80).coerceIn(1, 65535)
            )
        }
    }.getOrDefault(emptyList())

    fun loadHomeAppOrder(ctx: Context): List<String> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HOME_ORDER, null)
            ?: return emptyList()
        return parseStringList(raw)
    }

    fun saveHomeAppOrder(ctx: Context, order: List<String>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_HOME_ORDER, stringListToJson(order)).apply()
        bump()
    }

    fun loadDockAppOrder(ctx: Context): List<String> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_DOCK_ORDER, null)
            ?: return emptyList()
        return parseStringList(raw)
    }

    fun saveDockAppOrder(ctx: Context, order: List<String>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DOCK_ORDER, stringListToJson(order)).apply()
        bump()
    }

    fun stringListToJson(list: List<String>): String = JSONArray().apply {
        list.forEach { put(it) }
    }.toString()

    fun parseStringList(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotEmpty() } }
    }.getOrDefault(emptyList())

    fun <T> applySavedOrder(items: List<T>, savedKeys: List<String>, keyOf: (T) -> String): List<T> {
        if (savedKeys.isEmpty()) return items
        val rank = savedKeys.withIndex().associate { it.value to it.index }
        return items.sortedWith(compareBy({ rank[keyOf(it)] ?: Int.MAX_VALUE }))
    }

    fun <T> moveItem(list: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return list
        val m = list.toMutableList()
        val item = m.removeAt(fromIndex)
        m.add(toIndex, item)
        return m
    }
}
