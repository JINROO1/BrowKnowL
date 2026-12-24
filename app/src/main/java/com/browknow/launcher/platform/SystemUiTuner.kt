package com.browknow.launcher.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.BufferedReader
import java.util.concurrent.TimeUnit

data class QsTilePreset(
    val id: String,
    val title: String,
    val description: String,
    val tilesCsv: String
)

data class StatusBarIconOption(
    val key: String,
    val label: String
)

object SystemUiTuner {
    val qsPresets: List<QsTilePreset> = listOf(
        QsTilePreset(
            id = "bk_full",
            title = "BrowKnow Completo",
            description = "Wi-Fi, BT, datos, avión, linterna, rotación, batería, DND, zona Wi-Fi, ubicación, ahorro y luz nocturna.",
            tilesCsv = "wifi,bt,cell,airplane,flashlight,rotation,battery,dnd,hotspot,location,saver,night"
        ),
        QsTilePreset(
            id = "bk_compact",
            title = "BrowKnow Compacto",
            description = "Panel limpio de 7 accesos esenciales estilo BrowKnow.",
            tilesCsv = "wifi,bt,cell,airplane,flashlight,dnd,battery"
        ),
        QsTilePreset(
            id = "bk_net",
            title = "Redes y Energía",
            description = "Prioriza conectividad, hotspot, ubicación y ahorro.",
            tilesCsv = "wifi,cell,airplane,hotspot,location,saver,battery,bt"
        )
    )

    val statusIcons: List<StatusBarIconOption> = listOf(
        StatusBarIconOption("rotate", "Rotación"),
        StatusBarIconOption("alarm_clock", "Alarma"),
        StatusBarIconOption("bluetooth", "Bluetooth"),
        StatusBarIconOption("volume", "Volumen"),
        StatusBarIconOption("nfc", "NFC"),
        StatusBarIconOption("cast", "Transmitir"),
        StatusBarIconOption("zen", "No molestar"),
        StatusBarIconOption("airplane", "Avión"),
        StatusBarIconOption("hotspot", "Hotspot"),
        StatusBarIconOption("headset", "Auriculares")
    )

    fun adbGrantCommand(context: Context): String =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun capabilityLabel(context: Context, rootGranted: Boolean): String = when {
        rootGranted -> "Root (su · uid 0)"
        canUseShizuku() -> "Shizuku Binder (uid ${ShizukuBridge.state.value.uid})"
        hasWriteSecureSettings(context) -> "WRITE_SECURE_SETTINGS (ADB)"
        else -> "Solo lectura (sin privilegios)"
    }

    fun readCurrentQsTiles(context: Context, rootGranted: Boolean): String {
        val direct = runCatching {
            Settings.Secure.getString(context.contentResolver, "sysui_qs_tiles")
        }.getOrNull()
        if (!direct.isNullOrBlank()) return direct
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings get secure sysui_qs_tiles", rootGranted)
            if (code == 0 && out.isNotBlank() && out != "null") return out
        }
        return "(predeterminado del sistema / no legible)"
    }

    fun applyQsTiles(context: Context, tilesCsv: String, rootGranted: Boolean): Pair<Boolean, String> {
        val clean = tilesCsv.trim().replace(" ", "")
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Secure.putString(context.contentResolver, "sysui_qs_tiles", clean)
            }.getOrDefault(false)
            if (ok) return true to "Barra rápida actualizada (WRITE_SECURE_SETTINGS)."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put secure sysui_qs_tiles '$clean'", rootGranted)
            return if (code == 0) true to "Barra rápida actualizada (${if (rootGranted) "root" else "Shizuku"})."
            else false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o ejecutar: ${adbGrantCommand(context)}"
    }

    fun resetQsTiles(context: Context, rootGranted: Boolean): Pair<Boolean, String> {
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings delete secure sysui_qs_tiles", rootGranted)
            return if (code == 0) true to "Tiles restaurados al valor predeterminado."
            else false to "elevación falló ($code): $out"
        }
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Secure.putString(context.contentResolver, "sysui_qs_tiles", null)
            }.getOrDefault(false)
            if (ok) return true to "Tiles restaurados."
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    fun readIconBlacklist(context: Context, rootGranted: Boolean): Set<String> {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, "icon_blacklist")
        }.getOrNull() ?: if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings get secure icon_blacklist", rootGranted)
            if (code == 0 && out != "null") out else ""
        } else ""
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun applyIconBlacklist(context: Context, hiddenKeys: Set<String>, rootGranted: Boolean): Pair<Boolean, String> {
        val value = hiddenKeys.sorted().joinToString(",")
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Secure.putString(context.contentResolver, "icon_blacklist", value)
            }.getOrDefault(false)
            if (ok) return true to "Iconos de barra de estado actualizados."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put secure icon_blacklist '$value'", rootGranted)
            return if (code == 0) true to "Iconos actualizados (${if (rootGranted) "root" else "Shizuku"})."
            else false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    fun setBatteryPercent(context: Context, show: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        val v = if (show) 1 else 0
        if (Settings.System.canWrite(context)) {
            val ok = runCatching {
                Settings.System.putInt(context.contentResolver, "status_bar_show_battery_percent", v)
            }.getOrDefault(false)
            if (ok) return true to "Porcentaje de batería: ${if (show) "visible" else "oculto"}."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put system status_bar_show_battery_percent $v", rootGranted)
            return if (code == 0) true to "Porcentaje actualizado."
            else false to "elevación falló ($code): $out"
        }
        return false to "Concede WRITE_SETTINGS, Shizuku o Root."
    }

    fun setShowTouches(context: Context, show: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        val v = if (show) 1 else 0
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put system show_touches $v", rootGranted)
            return if (code == 0) true to "Indicador de toques: ${if (show) "activo" else "apagado"}."
            else false to "elevación falló ($code): $out"
        }
        if (Settings.System.canWrite(context)) {
            val ok = runCatching {
                Settings.System.putInt(context.contentResolver, "show_touches", v)
            }.getOrDefault(false)
            if (ok) return true to "Indicador de toques actualizado."
        }
        return false to "Requiere Root, Shizuku o WRITE_SETTINGS."
    }

    fun setAnimationScale(context: Context, scale: Float, rootGranted: Boolean): Pair<Boolean, String> {
        val s = "%.1f".format(scale).replace(',', '.')
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
                Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
                Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
                true
            }.getOrDefault(false)
            if (ok) return true to "Animaciones ajustadas a ${s}x."
        }
        if (rootGranted || canUseShizuku()) {
            val cmd = "settings put global window_animation_scale $s && " +
                "settings put global transition_animation_scale $s && " +
                "settings put global animator_duration_scale $s"
            val (code, out) = runElevated(cmd, rootGranted)
            return if (code == 0) true to "Animaciones ajustadas a ${s}x."
            else false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    fun setNightMode(mode: String, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted && !canUseShizuku()) {
            return false to "Cambiar modo noche global requiere Root o Shizuku."
        }
        val safe = when (mode) {
            "yes", "no", "auto" -> mode
            else -> "auto"
        }
        val (code, out) = runElevated("cmd uimode night $safe", rootGranted)
        return if (code == 0) true to "Modo noche del sistema: $safe."
        else false to "elevación falló ($code): $out"
    }

    fun setDisplayDensity(dpi: Int?, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted && !canUseShizuku()) {
            return false to "Cambiar densidad DPI requiere Root o Shizuku."
        }
        val cmd = if (dpi == null) "wm density reset" else "wm density ${dpi.coerceIn(280, 560)}"
        val (code, out) = runElevated(cmd, rootGranted)
        return if (code == 0) true to (if (dpi == null) "Densidad DPI restaurada." else "Densidad DPI ajustada a $dpi.")
        else false to "elevación falló ($code): $out"
    }

    val monetSwatches: List<Pair<String, String>> = listOf(
        "Cian BrowKnow" to "00C2E0",
        "Verde Android" to "1ED760",
        "Rosa Debian" to "D70A53",
        "Índigo Shizuku" to "6E7BFF",
        "Ámbar" to "F5A524",
        "Violeta" to "9B6BFF"
    )

    fun applyMonetPalette(
        context: Context,
        hexRgb: String,
        style: String = "TONAL_SPOT",
        rootGranted: Boolean
    ): Pair<Boolean, String> {
        val hex = hexRgb.removePrefix("#").uppercase().take(6)
        val safeStyle = when (style) {
            "TONAL_SPOT", "VIBRANT", "EXPRESSIVE", "SPRITZ", "RAINBOW" -> style
            else -> "TONAL_SPOT"
        }
        val json = """{"android.theme.customization.system_palette":"$hex","android.theme.customization.accent_color":"$hex","android.theme.customization.theme_style":"$safeStyle","android.theme.customization.color_source":"preset","_applied_timestamp":${System.currentTimeMillis()}}"""
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Secure.putString(context.contentResolver, "theme_customization_overlay_packages", json)
            }.getOrDefault(false)
            if (ok) {
                RroModuleInstaller.persistBootVar(rootGranted, "MONET_JSON", json)
                return true to "Paleta Material You (#$hex · $safeStyle) aplicada."
            }
        }
        if (rootGranted || canUseShizuku()) {
            val escaped = json.replace("'", "'\\''")
            val (code, out) = runElevated("settings put secure theme_customization_overlay_packages '$escaped'", rootGranted)
            if (code == 0) {
                RroModuleInstaller.persistBootVar(rootGranted, "MONET_JSON", json)
                return true to "Paleta Material You (#$hex · $safeStyle) aplicada."
            }
            return false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS (ADB)."
    }

    fun resetMonetPalette(context: Context, rootGranted: Boolean): Pair<Boolean, String> {
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Secure.putString(context.contentResolver, "theme_customization_overlay_packages", "{}")
            }.getOrDefault(false)
            if (ok) return true to "Paleta Monet restaurada."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings delete secure theme_customization_overlay_packages", rootGranted)
            return if (code == 0) true to "Paleta Monet restaurada."
            else false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    fun setWindowBlursEnabled(context: Context, enabled: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        val disabledVal = if (enabled) 0 else 1
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "disable_window_blurs", disabledVal)
            }.getOrDefault(false)
            if (ok) {
                RroModuleInstaller.persistBootVar(rootGranted, "DISABLE_BLURS", disabledVal.toString())
                return true to "Desenfoque global de ventanas: ${if (enabled) "activado" else "desactivado"}."
            }
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put global disable_window_blurs $disabledVal", rootGranted)
            if (code == 0) {
                RroModuleInstaller.persistBootVar(rootGranted, "DISABLE_BLURS", disabledVal.toString())
                return true to "Desenfoque global: ${if (enabled) "activado" else "desactivado"}."
            }
            return false to "elevación falló ($code): $out"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    private fun canUseShizuku(): Boolean {
        val st = ShizukuBridge.state.value
        return st.binderAlive && st.permissionGranted
    }

    private fun runElevated(command: String, rootGranted: Boolean): Pair<Int, String> {
        if (rootGranted) return runSu(command)
        if (canUseShizuku()) return ShizukuBridge.execCommand(command, timeoutMs = 4000L)
        return 127 to "Sin Root ni permiso Shizuku activo"
    }

    private fun runSu(command: String): Pair<Int, String> = runCatching {
        val proc = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        if (!proc.waitFor(4000L, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly()
            return 124 to "Timeout ejecutando su"
        }
        val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trim()
        proc.exitValue() to out
    }.getOrElse { ex ->
        127 to (ex.message ?: ex.javaClass.simpleName)
    }
}

