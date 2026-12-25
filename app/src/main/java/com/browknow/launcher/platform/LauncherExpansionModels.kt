package com.browknow.launcher.platform

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable

@Immutable
data class HomePage(
    val id: String,
    val title: String
)

enum class LinuxShortcutKind(val label: String) {
    VNC_PROFILE("Perfil VNC"),
    LINUX_CMD("Comando Linux")
}

@Immutable
data class LinuxShortcut(
    val id: String,
    val label: String,
    val kind: LinuxShortcutKind,
    val target: String,
    val pageId: String = DEFAULT_HOME_PAGE_ID
)

@Immutable
data class HostedAppWidget(
    val appWidgetId: Int,
    val pageId: String,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightDp: Int = 180
)

enum class HomeGestureAction(val label: String) {
    NONE("Ninguna"),
    DRAWER("Abrir cajón de apps"),
    SHADE("Abrir panel rápido"),
    GLOBAL_SEARCH("Búsqueda global"),
    TERMINAL("Abrir terminal"),
    DESKTOP("Abrir escritorio VNC"),
    LOCK("Bloquear launcher")
}

@Immutable
data class HomeGestureConfig(
    val swipeUp: HomeGestureAction = HomeGestureAction.DRAWER,
    val swipeDown: HomeGestureAction = HomeGestureAction.SHADE,
    val doubleTap: HomeGestureAction = HomeGestureAction.GLOBAL_SEARCH
)

@Immutable
data class HomeGridConfig(
    val columns: Int = 4,
    val iconSizeDp: Int = 52,
    val showLabels: Boolean = true
)

@Immutable
data class TerminalSnippet(
    val id: String,
    val label: String,
    val command: String
)

enum class PerformanceProfile(val id: String, val label: String) {
    AUTO("auto", "Auto (Batería/Temp)"),
    ECO("eco", "Eco (Ahorro)"),
    BALANCED("balanced", "Equilibrado"),
    PERFORMANCE("performance", "Rendimiento")
}

@Immutable
data class RecommendedVncTuning(
    val scaleFactor: Float,
    val targetFps: Int,
    val summary: String
)

@Immutable
data class PowerTelemetry(
    val batteryPercent: Int,
    val charging: Boolean,
    val thermalStatus: Int
)

object PerformanceTuner {
    fun readPowerTelemetry(context: Context): PowerTelemetry {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.getSystemService(PowerManager::class.java)?.currentThermalStatus ?: 0
            }.getOrDefault(0)
        } else 0
        return PowerTelemetry(pct, charging, thermal)
    }

    fun recommendVncTuning(
        profile: PerformanceProfile,
        power: PowerTelemetry
    ): RecommendedVncTuning = when (profile) {
        PerformanceProfile.ECO -> RecommendedVncTuning(0.5f, 20, "Eco · 0.5x · 20 FPS")
        PerformanceProfile.BALANCED -> RecommendedVncTuning(0.75f, 35, "Equilibrado · 0.75x · 35 FPS")
        PerformanceProfile.PERFORMANCE -> RecommendedVncTuning(1.0f, 60, "Rendimiento · 1:1 · 60 FPS")
        PerformanceProfile.AUTO -> when {
            power.thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE || (!power.charging && power.batteryPercent <= 15) ->
                RecommendedVncTuning(0.5f, 20, "Auto (Ahorro por calor/batería) · 0.5x · 20 FPS")
            power.thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE || (!power.charging && power.batteryPercent <= 30) ->
                RecommendedVncTuning(0.75f, 35, "Auto (Moderado) · 0.75x · 35 FPS")
            else ->
                RecommendedVncTuning(1.0f, 60, "Auto (Óptimo) · 1:1 · 60 FPS")
        }
    }
}

const val DEFAULT_HOME_PAGE_ID = "page_0"

fun defaultHomePages(): List<HomePage> = listOf(
    HomePage(DEFAULT_HOME_PAGE_ID, "Principal")
)

fun defaultTerminalSnippets(): List<TerminalSnippet> = listOf(
    TerminalSnippet("sn_run_sh", "bash script", "bash ./INICIAR.sh"),
    TerminalSnippet("sn_sdcard", "cd /sdcard", "cd /sdcard"),
    TerminalSnippet("sn_update", "APT Update", "apt-get update"),
    TerminalSnippet("sn_dpkg", "Reparar dpkg", "dpkg --configure -a && apt-get install -f -y"),
    TerminalSnippet("sn_disk", "Espacio", "df -h"),
    TerminalSnippet("sn_mem", "RAM", "free -h"),
    TerminalSnippet("sn_chmod", "chmod +x", "chmod +x *.sh 2>/dev/null; bash *.sh"),
    TerminalSnippet("sn_ip", "Red / IP", "ip -br addr || ifconfig"),
    TerminalSnippet("sn_ls", "Listar", "ls -la")
)
