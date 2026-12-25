package com.browknow.launcher.platform

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/**
 * Snapshot of privileged Android system settings that can be exported, shared,
 * switched in one tap, or safely restored back to stock defaults.
 */
@Immutable
data class PrivilegedProfileSnapshot(
    val id: String,
    val name: String,
    val description: String,
    val animationScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val refreshRateHz: Int? = null,
    val displayDpi: Int? = null,
    val immersiveMode: String = "none",
    val windowBlursEnabled: Boolean = true,
    val lowPowerMode: Boolean = false,
    val dnsMode: String = "opportunistic",
    val dnsHostname: String = "",
    val batteryPercent: Boolean = true
)

object PrivilegedProfilesStore {
    private const val PREFS = "browknow_privileged_profiles"
    private const val KEY_CUSTOM = "custom_profiles_json"
    private const val KEY_ACTIVE = "active_profile_id"

    fun defaultPresets(): List<PrivilegedProfileSnapshot> = listOf(
        PrivilegedProfileSnapshot(
            id = "priv_balanced",
            name = "Equilibrado",
            description = "Animaciones ágiles (0.5x), blur activo, DNS automático y pantalla estándar.",
            animationScale = 0.5f,
            fontScale = 1.0f,
            refreshRateHz = null,
            displayDpi = null,
            immersiveMode = "none",
            windowBlursEnabled = true,
            lowPowerMode = false,
            dnsMode = "opportunistic"
        ),
        PrivilegedProfileSnapshot(
            id = "priv_gaming",
            name = "Juego / 120 Hz",
            description = "Animaciones 0x, 120 Hz, inmersivo total y sin desenfoque para máxima fluidez.",
            animationScale = 0.0f,
            fontScale = 1.0f,
            refreshRateHz = 120,
            displayDpi = null,
            immersiveMode = "full",
            windowBlursEnabled = false,
            lowPowerMode = false,
            dnsMode = "hostname",
            dnsHostname = "1dot1dot1dot1.cloudflare-dns.com"
        ),
        PrivilegedProfileSnapshot(
            id = "priv_desktop",
            name = "Escritorio / Compacto",
            description = "DPI compacto (360), escala de fuente 0.90x, animaciones 0.5x y modo inmersivo.",
            animationScale = 0.5f,
            fontScale = 0.9f,
            refreshRateHz = null,
            displayDpi = 360,
            immersiveMode = "navigation",
            windowBlursEnabled = true,
            lowPowerMode = false,
            dnsMode = "hostname",
            dnsHostname = "dns.adguard-dns.com"
        ),
        PrivilegedProfileSnapshot(
            id = "priv_saver",
            name = "Ahorro extremo",
            description = "60 Hz, ahorro de batería activo, animaciones 0x y sin desenfoque global.",
            animationScale = 0.0f,
            fontScale = 1.0f,
            refreshRateHz = 60,
            displayDpi = null,
            immersiveMode = "none",
            windowBlursEnabled = false,
            lowPowerMode = true,
            dnsMode = "opportunistic"
        )
    )

    fun loadAll(context: Context): List<PrivilegedProfileSnapshot> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM, null)
        val custom = if (raw.isNullOrBlank()) emptyList() else parseJson(raw)
        return defaultPresets() + custom
    }

    fun saveCustom(context: Context, customOnly: List<PrivilegedProfileSnapshot>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM, toJson(customOnly))
            .apply()
    }

    fun loadActiveId(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, "priv_balanced")
            ?: "priv_balanced"

    fun setActiveId(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACTIVE, id)
            .apply()
    }

    fun applySnapshot(
        context: Context,
        snap: PrivilegedProfileSnapshot,
        rootGranted: Boolean
    ): Pair<Int, List<String>> {
        val logs = mutableListOf<String>()
        var okCount = 0
        fun record(res: Pair<Boolean, String>) {
            if (res.first) okCount++
            logs += "${if (res.first) "✓" else "⚠"} ${res.second}"
        }
        record(SystemUiTuner.setAnimationScale(context, snap.animationScale, rootGranted))
        record(PrivilegedDeviceController.setFontScale(context, snap.fontScale, rootGranted))
        record(PrivilegedDeviceController.setRefreshRate(context, snap.refreshRateHz, rootGranted))
        record(PrivilegedDeviceController.setImmersiveMode(context, snap.immersiveMode, rootGranted))
        record(SystemUiTuner.setWindowBlursEnabled(context, snap.windowBlursEnabled, rootGranted))
        record(PrivilegedDeviceController.setLowPowerMode(context, snap.lowPowerMode, rootGranted))
        record(PrivilegedDeviceController.setPrivateDns(context, snap.dnsMode, snap.dnsHostname, rootGranted))
        record(SystemUiTuner.setBatteryPercent(context, snap.batteryPercent, rootGranted))
        if (rootGranted || (ShizukuBridge.state.value.binderAlive && ShizukuBridge.state.value.permissionGranted)) {
            record(SystemUiTuner.setDisplayDensity(snap.displayDpi, rootGranted))
        }
        setActiveId(context, snap.id)
        return okCount to logs
    }

    fun resetAllToStock(context: Context, rootGranted: Boolean): Pair<Int, List<String>> {
        val stock = PrivilegedProfileSnapshot(
            id = "stock",
            name = "Valores de fábrica",
            description = "Restaura escala, resolución, DPI, blur, inmersivo y DNS.",
            animationScale = 1.0f,
            fontScale = 1.0f,
            refreshRateHz = null,
            displayDpi = null,
            immersiveMode = "none",
            windowBlursEnabled = true,
            lowPowerMode = false,
            dnsMode = "opportunistic",
            batteryPercent = true
        )
        val (ok, logs) = applySnapshot(context, stock, rootGranted)
        val mutableLogs = logs.toMutableList()
        var totalOk = ok
        if (rootGranted || (ShizukuBridge.state.value.binderAlive && ShizukuBridge.state.value.permissionGranted)) {
            val res = PrivilegedDeviceController.setResolution(null, null, rootGranted)
            if (res.first) totalOk++
            mutableLogs += "${if (res.first) "✓" else "⚠"} ${res.second}"
        }
        val monetRes = SystemUiTuner.resetMonetPalette(context, rootGranted)
        if (monetRes.first) totalOk++
        mutableLogs += "${if (monetRes.first) "✓" else "⚠"} ${monetRes.second}"
        return totalOk to mutableLogs
    }

    fun toJson(list: List<PrivilegedProfileSnapshot>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("description", p.description)
                put("animationScale", p.animationScale.toDouble())
                put("fontScale", p.fontScale.toDouble())
                p.refreshRateHz?.let { put("refreshRateHz", it) }
                p.displayDpi?.let { put("displayDpi", it) }
                put("immersiveMode", p.immersiveMode)
                put("windowBlursEnabled", p.windowBlursEnabled)
                put("lowPowerMode", p.lowPowerMode)
                put("dnsMode", p.dnsMode)
                put("dnsHostname", p.dnsHostname)
                put("batteryPercent", p.batteryPercent)
            })
        }
    }.toString()

    fun parseJson(raw: String): List<PrivilegedProfileSnapshot> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            val mode = o.optString("immersiveMode").takeIf { it in setOf("none", "status", "navigation", "full") } ?: "none"
            val dnsMode = o.optString("dnsMode").takeIf { it in setOf("off", "opportunistic", "hostname") } ?: "opportunistic"
            val dnsHost = o.optString("dnsHostname").trim()
            val safeHost = if (dnsMode == "hostname" && PrivilegedDeviceController.isValidDnsHostname(dnsHost)) dnsHost else ""
            PrivilegedProfileSnapshot(
                id = id,
                name = o.optString("name").ifBlank { "Perfil ${i + 1}" },
                description = o.optString("description"),
                animationScale = o.optDouble("animationScale", 1.0).toFloat().coerceIn(0f, 2f),
                fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.8f, 1.5f),
                refreshRateHz = if (o.has("refreshRateHz")) o.optInt("refreshRateHz").coerceIn(60, 144) else null,
                displayDpi = if (o.has("displayDpi")) o.optInt("displayDpi").coerceIn(280, 560) else null,
                immersiveMode = mode,
                windowBlursEnabled = o.optBoolean("windowBlursEnabled", true),
                lowPowerMode = o.optBoolean("lowPowerMode", false),
                dnsMode = if (dnsMode == "hostname" && safeHost.isEmpty()) "opportunistic" else dnsMode,
                dnsHostname = safeHost,
                batteryPercent = o.optBoolean("batteryPercent", true)
            )
        }
    }.getOrDefault(emptyList())
}
