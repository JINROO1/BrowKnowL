package com.browknow.launcher.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists all expansion features (multi-page Home, hosted Android AppWidgets metadata,
 * Linux/VNC shortcuts, Home gestures, grid config, terminal snippets, and performance profile).
 * Never persists sensitive credentials or VNC passwords.
 */
object LauncherExpansionStore {
    private const val PREFS = "browknow_expansion_store"
    private const val KEY_PAGES = "home_pages_json"
    private const val KEY_WIDGETS = "hosted_widgets_json"
    private const val KEY_SHORTCUTS = "linux_shortcuts_json"
    private const val KEY_GESTURES = "home_gestures_json"
    private const val KEY_GRID = "home_grid_json"
    private const val KEY_SNIPPETS = "terminal_snippets_json"
    private const val KEY_PERF = "perf_profile"
    private const val KEY_AUDIO_ENABLED = "linux_audio_enabled"
    private const val KEY_VNC_FGS = "vnc_fgs_enabled"

    private val _pendingVncProfileId = MutableStateFlow<String?>(null)
    val pendingVncProfileId: StateFlow<String?> = _pendingVncProfileId.asStateFlow()

    private val _pendingTerminalCmd = MutableStateFlow<String?>(null)
    val pendingTerminalCmd: StateFlow<String?> = _pendingTerminalCmd.asStateFlow()

    private val _requestedGlobalSearch = MutableStateFlow(false)
    val requestedGlobalSearch: StateFlow<Boolean> = _requestedGlobalSearch.asStateFlow()

    private val _requestedHomePageId = MutableStateFlow<String?>(null)
    val requestedHomePageId: StateFlow<String?> = _requestedHomePageId.asStateFlow()

    private val _requestedOpenApp = MutableStateFlow<com.browknow.launcher.bridge.AppId?>(null)
    val requestedOpenApp: StateFlow<com.browknow.launcher.bridge.AppId?> = _requestedOpenApp.asStateFlow()

    private val _configVersion = MutableStateFlow(0)
    val configVersion: StateFlow<Int> = _configVersion.asStateFlow()

    private fun bumpVersion() {
        _configVersion.value = _configVersion.value + 1
    }

    fun requestOpenApp(app: com.browknow.launcher.bridge.AppId) {
        _requestedOpenApp.value = app
    }

    fun consumeRequestedOpenApp(): com.browknow.launcher.bridge.AppId? {
        val v = _requestedOpenApp.value
        _requestedOpenApp.value = null
        return v
    }

    fun requestSelectHomePage(pageId: String) {
        _requestedHomePageId.value = pageId
    }

    fun consumeRequestedHomePage(): String? {
        val v = _requestedHomePageId.value
        _requestedHomePageId.value = null
        return v
    }

    fun requestOpenVncProfile(profileTarget: String) {
        _pendingVncProfileId.value = profileTarget
    }

    fun consumePendingVncProfile(): String? {
        val v = _pendingVncProfileId.value
        _pendingVncProfileId.value = null
        return v
    }

    fun requestRunTerminalCmd(cmd: String) {
        _pendingTerminalCmd.value = cmd
    }

    fun consumePendingTerminalCmd(): String? {
        val v = _pendingTerminalCmd.value
        _pendingTerminalCmd.value = null
        return v
    }

    fun setGlobalSearchOpen(open: Boolean) {
        _requestedGlobalSearch.value = open
    }

    fun loadPages(ctx: Context): List<HomePage> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PAGES, null)
            ?: return defaultHomePages()
        return parsePages(raw).ifEmpty { defaultHomePages() }
    }

    fun savePages(ctx: Context, list: List<HomePage>) {
        val clean = list.ifEmpty { defaultHomePages() }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PAGES, pagesToJson(clean)).apply()
        bumpVersion()
    }

    fun pagesToJson(list: List<HomePage>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
            })
        }
    }.toString()

    fun parsePages(raw: String): List<HomePage> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            HomePage(id = id, title = o.optString("title").ifBlank { "Página ${i + 1}" })
        }
    }.getOrDefault(emptyList())

    fun loadHostedWidgets(ctx: Context): List<HostedAppWidget> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_WIDGETS, null)
            ?: return emptyList()
        return parseHostedWidgets(raw)
    }

    fun saveHostedWidgets(ctx: Context, list: List<HostedAppWidget>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_WIDGETS, hostedWidgetsToJson(list)).apply()
        bumpVersion()
    }

    fun hostedWidgetsToJson(list: List<HostedAppWidget>): String = JSONArray().apply {
        list.forEach { w ->
            put(JSONObject().apply {
                put("appWidgetId", w.appWidgetId)
                put("pageId", w.pageId)
                put("providerPackage", w.providerPackage)
                put("providerClass", w.providerClass)
                put("label", w.label)
                put("heightDp", w.heightDp)
            })
        }
    }.toString()

    fun parseHostedWidgets(raw: String): List<HostedAppWidget> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optInt("appWidgetId", -1)
            if (id <= 0) return@mapNotNull null
            HostedAppWidget(
                appWidgetId = id,
                pageId = o.optString("pageId").ifBlank { DEFAULT_HOME_PAGE_ID },
                providerPackage = o.optString("providerPackage"),
                providerClass = o.optString("providerClass"),
                label = o.optString("label").ifBlank { "Widget" },
                heightDp = o.optInt("heightDp", 180).coerceIn(80, 560)
            )
        }
    }.getOrDefault(emptyList())

    fun loadShortcuts(ctx: Context): List<LinuxShortcut> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SHORTCUTS, null)
            ?: return emptyList()
        return parseShortcuts(raw)
    }

    fun saveShortcuts(ctx: Context, list: List<LinuxShortcut>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SHORTCUTS, shortcutsToJson(list)).apply()
        bumpVersion()
    }

    fun shortcutsToJson(list: List<LinuxShortcut>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("label", s.label)
                put("kind", s.kind.name)
                put("target", s.target)
                put("pageId", s.pageId)
            })
        }
    }.toString()

    fun parseShortcuts(raw: String): List<LinuxShortcut> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val target = o.optString("target").trim()
            if (id.isEmpty() || target.isEmpty()) return@mapNotNull null
            val kind = runCatching { LinuxShortcutKind.valueOf(o.optString("kind")) }
                .getOrDefault(LinuxShortcutKind.VNC_PROFILE)
            LinuxShortcut(
                id = id,
                label = o.optString("label").ifBlank { target },
                kind = kind,
                target = target,
                pageId = o.optString("pageId").ifBlank { DEFAULT_HOME_PAGE_ID }
            )
        }
    }.getOrDefault(emptyList())

    fun loadGestures(ctx: Context): HomeGestureConfig {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_GESTURES, null)
            ?: return HomeGestureConfig()
        return parseGestures(raw)
    }

    fun saveGestures(ctx: Context, cfg: HomeGestureConfig) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_GESTURES, gesturesToJson(cfg)).apply()
        bumpVersion()
    }

    fun gesturesToJson(cfg: HomeGestureConfig): String = JSONObject().apply {
        put("swipeUp", cfg.swipeUp.name)
        put("swipeDown", cfg.swipeDown.name)
        put("doubleTap", cfg.doubleTap.name)
    }.toString()

    fun parseGestures(raw: String): HomeGestureConfig = runCatching {
        val o = JSONObject(raw)
        HomeGestureConfig(
            swipeUp = runCatching { HomeGestureAction.valueOf(o.optString("swipeUp")) }
                .getOrDefault(HomeGestureAction.DRAWER),
            swipeDown = runCatching { HomeGestureAction.valueOf(o.optString("swipeDown")) }
                .getOrDefault(HomeGestureAction.SHADE),
            doubleTap = runCatching { HomeGestureAction.valueOf(o.optString("doubleTap")) }
                .getOrDefault(HomeGestureAction.GLOBAL_SEARCH)
        )
    }.getOrDefault(HomeGestureConfig())

    fun loadGrid(ctx: Context): HomeGridConfig {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_GRID, null)
            ?: return HomeGridConfig()
        return parseGrid(raw)
    }

    fun saveGrid(ctx: Context, cfg: HomeGridConfig) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_GRID, gridToJson(cfg)).apply()
        bumpVersion()
    }

    fun gridToJson(cfg: HomeGridConfig): String = JSONObject().apply {
        put("columns", cfg.columns.coerceIn(3, 6))
        put("iconSizeDp", cfg.iconSizeDp.coerceIn(38, 72))
        put("showLabels", cfg.showLabels)
    }.toString()

    fun parseGrid(raw: String): HomeGridConfig = runCatching {
        val o = JSONObject(raw)
        HomeGridConfig(
            columns = o.optInt("columns", 4).coerceIn(3, 6),
            iconSizeDp = o.optInt("iconSizeDp", 52).coerceIn(38, 72),
            showLabels = o.optBoolean("showLabels", true)
        )
    }.getOrDefault(HomeGridConfig())

    fun loadSnippets(ctx: Context): List<TerminalSnippet> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SNIPPETS, null)
            ?: return defaultTerminalSnippets()
        return parseSnippets(raw).ifEmpty { defaultTerminalSnippets() }
    }

    fun saveSnippets(ctx: Context, list: List<TerminalSnippet>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SNIPPETS, snippetsToJson(list)).apply()
        bumpVersion()
    }

    fun snippetsToJson(list: List<TerminalSnippet>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("label", s.label)
                put("command", s.command)
            })
        }
    }.toString()

    fun parseSnippets(raw: String): List<TerminalSnippet> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val cmd = o.optString("command").trim()
            if (cmd.isEmpty()) return@mapNotNull null
            TerminalSnippet(
                id = o.optString("id").ifBlank { "sn_$i" },
                label = o.optString("label").ifBlank { cmd.take(16) },
                command = cmd
            )
        }
    }.getOrDefault(emptyList())

    fun loadPerformanceProfile(ctx: Context): PerformanceProfile {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PERF, null)
            ?: return PerformanceProfile.AUTO
        return runCatching { PerformanceProfile.valueOf(raw) }.getOrDefault(PerformanceProfile.AUTO)
    }

    fun savePerformanceProfile(ctx: Context, profile: PerformanceProfile) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PERF, profile.name).apply()
        bumpVersion()
    }

    fun loadLinuxAudioEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUDIO_ENABLED, false)

    fun saveLinuxAudioEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_AUDIO_ENABLED, enabled).apply()
    }

    fun loadVncFgsEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VNC_FGS, true)

    fun saveVncFgsEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_VNC_FGS, enabled).apply()
    }

    fun exportAllToJson(ctx: Context): String {
        return JSONObject().apply {
            put("version", 1)
            put("pages", JSONArray(pagesToJson(loadPages(ctx))))
            put("hostedWidgets", JSONArray(hostedWidgetsToJson(loadHostedWidgets(ctx))))
            put("shortcuts", JSONArray(shortcutsToJson(loadShortcuts(ctx))))
            put("gestures", JSONObject(gesturesToJson(loadGestures(ctx))))
            put("grid", JSONObject(gridToJson(loadGrid(ctx))))
            put("snippets", JSONArray(snippetsToJson(loadSnippets(ctx))))
            put("performanceProfile", loadPerformanceProfile(ctx).name)
            put("vncProfiles", JSONArray(VncProfilesStore.toJson(VncProfilesStore.load(ctx))))
            put("linuxAudioEnabled", loadLinuxAudioEnabled(ctx))
            put("vncFgsEnabled", loadVncFgsEnabled(ctx))
        }.toString(2)
    }

    fun importAllFromJson(ctx: Context, raw: String): Result<String> = runCatching {
        val o = JSONObject(raw)
        o.optJSONArray("pages")?.let { savePages(ctx, parsePages(it.toString()).ifEmpty { defaultHomePages() }) }
        o.optJSONArray("shortcuts")?.let { saveShortcuts(ctx, parseShortcuts(it.toString())) }
        o.optJSONObject("gestures")?.let { saveGestures(ctx, parseGestures(it.toString())) }
        o.optJSONObject("grid")?.let { saveGrid(ctx, parseGrid(it.toString())) }
        o.optJSONArray("snippets")?.let { saveSnippets(ctx, parseSnippets(it.toString()).ifEmpty { defaultTerminalSnippets() }) }
        o.optString("performanceProfile").takeIf { it.isNotBlank() }?.let { rawPerf ->
            runCatching { PerformanceProfile.valueOf(rawPerf) }.getOrNull()?.let { savePerformanceProfile(ctx, it) }
        }
        o.optJSONArray("vncProfiles")?.let { arr ->
            val parsed = VncProfilesStore.parseJson(arr.toString())
            if (parsed.isNotEmpty()) VncProfilesStore.save(ctx, parsed)
        }
        if (o.has("linuxAudioEnabled")) saveLinuxAudioEnabled(ctx, o.optBoolean("linuxAudioEnabled", false))
        if (o.has("vncFgsEnabled")) saveVncFgsEnabled(ctx, o.optBoolean("vncFgsEnabled", true))
        "Respaldo restaurado correctamente (sin contraseñas)."
    }
}
