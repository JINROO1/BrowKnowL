package com.browknow.launcher.platform

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/**
 * Complete workspace preset switching appearance, dock density, terminal theme,
 * grid columns, VNC performance profile, audio/FGS toggles, and preferred Home page.
 */
@Immutable
data class WorkspaceProfile(
    val id: String,
    val name: String,
    val iconShape: IconShapeStyle,
    val dockMaxIcons: Int,
    val gridColumns: Int,
    val terminalTheme: TerminalColorTheme,
    val performanceProfile: PerformanceProfile,
    val linuxAudioEnabled: Boolean,
    val targetHomePageId: String = DEFAULT_HOME_PAGE_ID
)

object WorkspaceManager {
    private const val PREFS = "browknow_workspaces_store"
    private const val KEY_ACTIVE = "active_workspace_id"
    private const val KEY_CUSTOM = "custom_workspaces_json"

    fun defaultPresets(): List<WorkspaceProfile> = listOf(
        WorkspaceProfile(
            id = "ws_daily",
            name = "Diario",
            iconShape = IconShapeStyle.SQUIRCLE,
            dockMaxIcons = 4,
            gridColumns = 4,
            terminalTheme = TerminalColorTheme.DEFAULT,
            performanceProfile = PerformanceProfile.AUTO,
            linuxAudioEnabled = false
        ),
        WorkspaceProfile(
            id = "ws_dev",
            name = "Desarrollo",
            iconShape = IconShapeStyle.ROUNDED_SQUARE,
            dockMaxIcons = 5,
            gridColumns = 5,
            terminalTheme = TerminalColorTheme.DRACULA,
            performanceProfile = PerformanceProfile.BALANCED,
            linuxAudioEnabled = false
        ),
        WorkspaceProfile(
            id = "ws_desktop",
            name = "Escritorio",
            iconShape = IconShapeStyle.CIRCLE,
            dockMaxIcons = 6,
            gridColumns = 5,
            terminalTheme = TerminalColorTheme.NORD,
            performanceProfile = PerformanceProfile.PERFORMANCE,
            linuxAudioEnabled = true
        )
    )

    fun loadAll(ctx: Context): List<WorkspaceProfile> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM, null)
        val custom = if (raw.isNullOrBlank()) emptyList() else parseJson(raw)
        return defaultPresets() + custom
    }

    fun loadActiveId(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, "ws_daily") ?: "ws_daily"

    fun saveCustom(ctx: Context, customOnly: List<WorkspaceProfile>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM, toJson(customOnly)).apply()
    }

    fun applyWorkspace(ctx: Context, ws: WorkspaceProfile) {
        LauncherProStore.saveIconShape(ctx, ws.iconShape)
        LauncherProStore.saveDockMaxIcons(ctx, ws.dockMaxIcons)
        LauncherProStore.saveTerminalTheme(ctx, ws.terminalTheme)
        val currentGrid = LauncherExpansionStore.loadGrid(ctx)
        LauncherExpansionStore.saveGrid(ctx, currentGrid.copy(columns = ws.gridColumns.coerceIn(3, 6)))
        LauncherExpansionStore.savePerformanceProfile(ctx, ws.performanceProfile)
        LauncherExpansionStore.saveLinuxAudioEnabled(ctx, ws.linuxAudioEnabled)
        LauncherExpansionStore.requestSelectHomePage(ws.targetHomePageId)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACTIVE, ws.id).apply()
    }

    fun toJson(list: List<WorkspaceProfile>): String = JSONArray().apply {
        list.forEach { w ->
            put(JSONObject().apply {
                put("id", w.id)
                put("name", w.name)
                put("iconShape", w.iconShape.name)
                put("dockMaxIcons", w.dockMaxIcons)
                put("gridColumns", w.gridColumns)
                put("terminalTheme", w.terminalTheme.name)
                put("performanceProfile", w.performanceProfile.name)
                put("linuxAudioEnabled", w.linuxAudioEnabled)
                put("targetHomePageId", w.targetHomePageId)
            })
        }
    }.toString()

    fun parseJson(raw: String): List<WorkspaceProfile> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            WorkspaceProfile(
                id = id,
                name = o.optString("name").ifBlank { "Workspace ${i + 1}" },
                iconShape = runCatching { IconShapeStyle.valueOf(o.optString("iconShape")) }
                    .getOrDefault(IconShapeStyle.SQUIRCLE),
                dockMaxIcons = o.optInt("dockMaxIcons", 4).coerceIn(3, 6),
                gridColumns = o.optInt("gridColumns", 4).coerceIn(3, 6),
                terminalTheme = runCatching { TerminalColorTheme.valueOf(o.optString("terminalTheme")) }
                    .getOrDefault(TerminalColorTheme.DEFAULT),
                performanceProfile = runCatching { PerformanceProfile.valueOf(o.optString("performanceProfile")) }
                    .getOrDefault(PerformanceProfile.AUTO),
                linuxAudioEnabled = o.optBoolean("linuxAudioEnabled", false),
                targetHomePageId = o.optString("targetHomePageId").ifBlank { DEFAULT_HOME_PAGE_ID }
            )
        }
    }.getOrDefault(emptyList())
}
