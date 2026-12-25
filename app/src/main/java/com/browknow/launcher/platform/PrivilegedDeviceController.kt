package com.browknow.launcher.platform

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Immutable
import java.io.BufferedReader
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class PrivilegedBackend(val label: String) {
    ROOT("Root (su · uid 0)"),
    SHIZUKU("Shizuku Binder"),
    WRITE_SECURE("WRITE_SECURE_SETTINGS"),
    NONE("Sin privilegios")
}

@Immutable
data class BatteryDumpInfo(
    val level: Int = -1,
    val status: String = "Desconocido",
    val health: String = "Desconocido",
    val temperatureC: Float = 0f,
    val voltageMv: Int = 0,
    val technology: String = "",
    val powered: String = "Batería"
)

@Immutable
data class InstalledRootModule(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val enabled: Boolean
)

@Immutable
data class PrivilegedSnippet(
    val id: String,
    val category: String,
    val label: String,
    val command: String,
    val requiresRoot: Boolean = false
)

@Immutable
data class PrivateDnsPreset(
    val id: String,
    val label: String,
    val mode: String, // "off" | "opportunistic" | "hostname"
    val hostname: String
)

enum class RebootTarget(val id: String, val label: String, val command: String, val requiresRoot: Boolean) {
    SYSTEMUI("systemui", "Reiniciar SystemUI", "pkill -f com.android.systemui", true),
    SYSTEM("system", "Reinicio normal", "svc power reboot || reboot", true),
    SOFT("soft", "Reinicio rápido (Zygote)", "setprop ctl.restart zygote", true),
    RECOVERY("recovery", "Modo Recovery", "svc power reboot recovery || reboot recovery", true),
    BOOTLOADER("bootloader", "Modo Bootloader", "svc power reboot bootloader || reboot bootloader", true)
}

/**
 * Strictly validated privileged Android control layer.
 * Every parameter interpolated into shell commands is allow-listed or regex-validated
 * to prevent command injection. Executes via Root (`su`), Shizuku Binder, or
 * `WRITE_SECURE_SETTINGS` when applicable.
 */
object PrivilegedDeviceController {
    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
    private val HOSTNAME_REGEX = Regex("^(?=.{1,253}$)([a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}$")
    private val MODULE_ID_REGEX = Regex("^[a-zA-Z0-9._-]{1,64}$")
    private val PERM_REGEX = Regex("^android\\.permission\\.[A-Z0-9_]+$")
    private val GOVERNOR_REGEX = Regex("^[a-zA-Z0-9_-]{2,32}$")

    val dnsPresets: List<PrivateDnsPreset> = listOf(
        PrivateDnsPreset("off", "Desactivado", "off", ""),
        PrivateDnsPreset("auto", "Automático", "opportunistic", ""),
        PrivateDnsPreset("adguard", "AdGuard", "hostname", "dns.adguard-dns.com"),
        PrivateDnsPreset("cloudflare", "Cloudflare", "hostname", "1dot1dot1dot1.cloudflare-dns.com"),
        PrivateDnsPreset("quad9", "Quad9", "hostname", "dns.quad9.net")
    )

    val immersiveModes: List<Pair<String, String>> = listOf(
        "none" to "Normal",
        "status" to "Ocultar sup.",
        "navigation" to "Ocultar nav.",
        "full" to "Inmersivo total"
    )

    val consoleSnippets: List<PrivilegedSnippet> = listOf(
        PrivilegedSnippet("bat", "Energía", "Info de batería", "dumpsys battery"),
        PrivilegedSnippet("wm", "Pantalla", "Tamaño y densidad", "wm size && wm density"),
        PrivilegedSnippet("disp", "Pantalla", "Tasas de refresco", "dumpsys display | grep -i -E 'refresh|fps' | head -n 12"),
        PrivilegedSnippet("dns", "Red", "Estado DNS privado", "settings get global private_dns_mode && settings get global private_dns_specifier"),
        PrivilegedSnippet("doze", "Energía", "Whitelist Doze", "dumpsys deviceidle whitelist"),
        PrivilegedSnippet("mem", "Sistema", "Memoria libre", "cat /proc/meminfo | head -n 8"),
        PrivilegedSnippet("pkgs", "Apps", "Apps deshabilitadas", "pm list packages -d"),
        PrivilegedSnippet("sysui", "Sistema", "Props RRO activos", "cmd overlay list com.android.systemui | head -n 20"),
        PrivilegedSnippet("gov", "Energía", "Governor CPU", "cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", requiresRoot = true),
        PrivilegedSnippet("mods", "Sistema", "Módulos Magisk/KSU", "ls -1 /data/adb/modules", requiresRoot = true)
    )

    fun isValidPackageName(pkg: String): Boolean = PACKAGE_REGEX.matches(pkg.trim())

    fun isValidDnsHostname(host: String): Boolean = HOSTNAME_REGEX.matches(host.trim())

    fun isValidModuleId(id: String): Boolean {
        val clean = id.trim()
        return clean.isNotEmpty() && !clean.contains("..") && MODULE_ID_REGEX.matches(clean)
    }

    fun isValidPermissionName(perm: String): Boolean = PERM_REGEX.matches(perm.trim())

    fun buildImmersivePolicy(mode: String): String = when (mode) {
        "status" -> "immersive.status=*"
        "navigation" -> "immersive.navigation=*"
        "full" -> "immersive.full=*"
        else -> ""
    }

    fun detectBackend(context: Context, rootGranted: Boolean): PrivilegedBackend = when {
        rootGranted -> PrivilegedBackend.ROOT
        canUseShizuku() -> PrivilegedBackend.SHIZUKU
        SystemUiTuner.hasWriteSecureSettings(context) -> PrivilegedBackend.WRITE_SECURE
        else -> PrivilegedBackend.NONE
    }

    // ---- Display & Ergonomics ----

    fun setResolution(width: Int?, height: Int?, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted && !canUseShizuku()) {
            return false to "Cambiar resolución (wm size) requiere Root o Shizuku."
        }
        val cmd = if (width == null || height == null) {
            "wm size reset"
        } else {
            val w = width.coerceIn(540, 2160)
            val h = height.coerceIn(960, 4096)
            "wm size ${w}x$h"
        }
        val (code, out) = runElevated(cmd, rootGranted)
        return if (code == 0) {
            true to if (width == null || height == null) "Resolución restaurada al valor nativo."
            else "Resolución ajustada a ${width}x$height."
        } else {
            false to "No se pudo aplicar wm size ($code): ${out.take(180)}"
        }
    }

    fun setFontScale(context: Context, scale: Float, rootGranted: Boolean): Pair<Boolean, String> {
        val safe = scale.coerceIn(0.8f, 1.5f)
        val formatted = String.format(Locale.US, "%.2f", safe)
        if (Settings.System.canWrite(context)) {
            val ok = runCatching {
                Settings.System.putFloat(context.contentResolver, Settings.System.FONT_SCALE, safe)
            }.getOrDefault(false)
            if (ok) return true to "Escala de fuente ajustada a ${formatted}x."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put system font_scale $formatted", rootGranted)
            return if (code == 0) true to "Escala de fuente ajustada a ${formatted}x."
            else false to "Error ajustando fuente ($code): ${out.take(160)}"
        }
        return false to "Requiere WRITE_SETTINGS, Shizuku o Root."
    }

    fun setRotationPolicy(context: Context, autoRotate: Boolean, userRotation: Int = 0, rootGranted: Boolean): Pair<Boolean, String> {
        val accel = if (autoRotate) 1 else 0
        val rot = userRotation.coerceIn(0, 3)
        if (Settings.System.canWrite(context)) {
            val ok = runCatching {
                Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, accel)
                if (!autoRotate) {
                    Settings.System.putInt(context.contentResolver, Settings.System.USER_ROTATION, rot)
                }
                true
            }.getOrDefault(false)
            if (ok) return true to if (autoRotate) "Rotación automática activada." else "Rotación fijada (${rot * 90}°)."
        }
        if (rootGranted || canUseShizuku()) {
            val cmd = if (autoRotate) "settings put system accelerometer_rotation 1"
            else "settings put system accelerometer_rotation 0 && settings put system user_rotation $rot"
            val (code, out) = runElevated(cmd, rootGranted)
            return if (code == 0) true to if (autoRotate) "Rotación automática activada." else "Rotación fijada (${rot * 90}°)."
            else false to "Error de rotación ($code): ${out.take(160)}"
        }
        return false to "Requiere WRITE_SETTINGS, Shizuku o Root."
    }

    fun setRefreshRate(context: Context, hz: Int?, rootGranted: Boolean): Pair<Boolean, String> {
        val cmd = if (hz == null) {
            "settings delete system peak_refresh_rate && settings delete system min_refresh_rate"
        } else {
            val safe = hz.coerceIn(60, 144)
            "settings put system peak_refresh_rate ${safe}.0 && settings put system min_refresh_rate ${safe}.0"
        }
        if (Settings.System.canWrite(context) && hz != null) {
            val ok = runCatching {
                Settings.System.putFloat(context.contentResolver, "peak_refresh_rate", hz.coerceIn(60, 144).toFloat())
                Settings.System.putFloat(context.contentResolver, "min_refresh_rate", hz.coerceIn(60, 144).toFloat())
                true
            }.getOrDefault(false)
            if (ok) return true to "Tasa de refresco solicitada: ${hz} Hz."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated(cmd, rootGranted)
            return if (code == 0) true to (if (hz == null) "Tasa de refresco restaurada." else "Tasa de refresco solicitada: ${hz} Hz.")
            else false to "Error ajustando Hz ($code): ${out.take(160)}"
        }
        return false to "Requiere WRITE_SETTINGS, Shizuku o Root."
    }

    fun setImmersiveMode(context: Context, mode: String, rootGranted: Boolean): Pair<Boolean, String> {
        val policy = buildImmersivePolicy(mode)
        if (SystemUiTuner.hasWriteSecureSettings(context)) {
            val ok = runCatching {
                if (policy.isEmpty()) Settings.Global.putString(context.contentResolver, "policy_control", null)
                else Settings.Global.putString(context.contentResolver, "policy_control", policy)
            }.getOrDefault(false)
            if (ok) return true to "Modo inmersivo actualizado (${immersiveModes.firstOrNull { it.first == mode }?.second ?: mode})."
        }
        if (rootGranted || canUseShizuku()) {
            val cmd = if (policy.isEmpty()) "settings delete global policy_control"
            else "settings put global policy_control '$policy'"
            val (code, out) = runElevated(cmd, rootGranted)
            return if (code == 0) true to "Modo inmersivo actualizado."
            else false to "Error inmersivo ($code): ${out.take(160)}"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    // ---- Private DNS ----

    fun readPrivateDns(context: Context, rootGranted: Boolean): Pair<String, String> {
        val modeDirect = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode")
        }.getOrNull()
        val hostDirect = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_specifier")
        }.getOrNull()
        if (!modeDirect.isNullOrBlank()) return modeDirect to hostDirect.orEmpty()
        if (rootGranted || canUseShizuku()) {
            val (c1, m) = runElevated("settings get global private_dns_mode", rootGranted)
            val (_, h) = runElevated("settings get global private_dns_specifier", rootGranted)
            if (c1 == 0 && m.isNotBlank() && m != "null") {
                return m.trim() to if (h == "null") "" else h.trim()
            }
        }
        return "opportunistic" to ""
    }

    fun setPrivateDns(context: Context, mode: String, hostname: String, rootGranted: Boolean): Pair<Boolean, String> {
        val safeMode = when (mode) {
            "off", "opportunistic", "hostname" -> mode
            else -> return false to "Modo DNS no válido."
        }
        val cleanHost = hostname.trim().lowercase(Locale.US)
        if (safeMode == "hostname" && !isValidDnsHostname(cleanHost)) {
            return false to "Hostname DNS inválido (ejemplo: dns.adguard-dns.com)."
        }
        if (SystemUiTuner.hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putString(context.contentResolver, "private_dns_mode", safeMode)
                if (safeMode == "hostname") {
                    Settings.Global.putString(context.contentResolver, "private_dns_specifier", cleanHost)
                }
                true
            }.getOrDefault(false)
            if (ok) return true to "DNS privado aplicado: $safeMode ${if (safeMode == "hostname") "($cleanHost)" else ""}."
        }
        if (rootGranted || canUseShizuku()) {
            val cmd = if (safeMode == "hostname") {
                "settings put global private_dns_mode hostname && settings put global private_dns_specifier '$cleanHost'"
            } else {
                "settings put global private_dns_mode $safeMode"
            }
            val (code, out) = runElevated(cmd, rootGranted)
            return if (code == 0) true to "DNS privado aplicado: $safeMode ${if (safeMode == "hostname") "($cleanHost)" else ""}."
            else false to "Error configurando DNS ($code): ${out.take(160)}"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    // ---- Battery, Power & Performance ----

    fun readBatteryDump(rootGranted: Boolean): BatteryDumpInfo {
        if (!rootGranted && !canUseShizuku()) return BatteryDumpInfo()
        val (code, out) = runElevated("dumpsys battery", rootGranted)
        if (code != 0 || out.isBlank()) return BatteryDumpInfo()
        return parseBatteryDump(out)
    }

    fun parseBatteryDump(raw: String): BatteryDumpInfo {
        val map = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase(Locale.US)
                val value = line.substring(idx + 1).trim()
                map[key] = value
            }
        }
        val ac = map["ac powered"] == "true"
        val usb = map["usb powered"] == "true"
        val wireless = map["wireless powered"] == "true"
        val powered = when {
            ac -> "Cargador AC"
            usb -> "USB"
            wireless -> "Inalámbrica"
            else -> "Batería"
        }
        val statusLabel = when (map["status"]) {
            "2" -> "Cargando"
            "3" -> "Descargando"
            "4" -> "Sin carga"
            "5" -> "Completa"
            else -> "Desconocido"
        }
        val healthLabel = when (map["health"]) {
            "2" -> "Buena"
            "3" -> "Sobrecalentamiento"
            "4" -> "Dañada"
            "5" -> "Sobrevoltaje"
            "7" -> "Fría"
            else -> "Desconocido"
        }
        val tempRaw = map["temperature"]?.toIntOrNull() ?: 0
        return BatteryDumpInfo(
            level = map["level"]?.toIntOrNull() ?: -1,
            status = statusLabel,
            health = healthLabel,
            temperatureC = tempRaw / 10f,
            voltageMv = map["voltage"]?.toIntOrNull() ?: 0,
            technology = map["technology"].orEmpty(),
            powered = powered
        )
    }

    fun setLowPowerMode(context: Context, enabled: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        val v = if (enabled) 1 else 0
        if (SystemUiTuner.hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", v)
            }.getOrDefault(false)
            if (ok) return true to "Ahorro de batería: ${if (enabled) "activado" else "desactivado"}."
        }
        if (rootGranted || canUseShizuku()) {
            val (code, out) = runElevated("settings put global low_power $v", rootGranted)
            return if (code == 0) true to "Ahorro de batería: ${if (enabled) "activado" else "desactivado"}."
            else false to "Error ahorro ($code): ${out.take(160)}"
        }
        return false to "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS."
    }

    fun trimPackageCaches(rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted && !canUseShizuku()) {
            return false to "Limpiar caché global (pm trim-caches) requiere Root o Shizuku."
        }
        val (code, out) = runElevated("pm trim-caches 4096M", rootGranted, timeoutMs = 15_000L)
        return if (code == 0) true to "Cachés de paquetes recortadas correctamente."
        else false to "Error limpiando caché ($code): ${out.take(180)}"
    }

    fun readCpuGovernors(rootGranted: Boolean): Pair<String, List<String>> {
        if (!rootGranted) return "" to emptyList()
        val (_, cur) = runSu("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null")
        val (_, avail) = runSu("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors 2>/dev/null")
        val list = avail.split(Regex("\\s+")).map { it.trim() }.filter { GOVERNOR_REGEX.matches(it) }
        return cur.trim() to list
    }

    fun setCpuGovernor(governor: String, allowed: List<String>, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted) return false to "Cambiar el governor de CPU requiere Root (su)."
        val clean = governor.trim()
        if (!GOVERNOR_REGEX.matches(clean) || (allowed.isNotEmpty() && clean !in allowed)) {
            return false to "Governor no soportado por este kernel: $clean"
        }
        val cmd = "for f in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo '$clean' > \"\$f\" 2>/dev/null; done && cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"
        val (code, out) = runSu(cmd)
        return if (code == 0) true to "Governor CPU aplicado: ${out.trim().ifBlank { clean }}."
        else false to "No se pudo cambiar governor ($code): ${out.take(160)}"
    }

    // ---- Privileged App Manager ----

    fun readDisabledPackages(rootGranted: Boolean): Set<String> {
        if (!rootGranted && !canUseShizuku()) return emptySet()
        val (code, out) = runElevated("pm list packages -d --user 0", rootGranted)
        if (code != 0) return emptySet()
        return out.lineSequence()
            .map { it.removePrefix("package:").trim() }
            .filter { isValidPackageName(it) }
            .toSet()
    }

    fun setPackageEnabled(pkg: String, enable: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val cmd = if (enable) "pm enable --user 0 $pkg" else "pm disable-user --user 0 $pkg"
        val (code, out) = runElevated(cmd, rootGranted)
        return if (code == 0) true to (if (enable) "App reactivada: $pkg" else "App congelada: $pkg")
        else false to "Falló ($code): ${out.take(180)}"
    }

    fun forceStopPackage(pkg: String, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val (code, out) = runElevated("am force-stop $pkg", rootGranted)
        return if (code == 0) true to "App detenida: $pkg"
        else false to "Falló force-stop ($code): ${out.take(160)}"
    }

    fun uninstallForUser0(pkg: String, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val (code, out) = runElevated("pm uninstall -k --user 0 $pkg", rootGranted)
        return if (code == 0 && !out.contains("Failure", ignoreCase = true)) {
            true to "Desinstalada para usuario 0: $pkg (restaurable)."
        } else {
            false to "No se pudo desinstalar ($code): ${out.take(180)}"
        }
    }

    fun restorePackageForUser0(pkg: String, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val (code, out) = runElevated("cmd package install-existing --user 0 $pkg", rootGranted)
        return if (code == 0 && !out.contains("not installed", ignoreCase = true)) {
            true to "Paquete restaurado: $pkg"
        } else {
            false to "No se pudo restaurar ($code): ${out.take(180)}"
        }
    }

    fun setDozeWhitelist(pkg: String, exempt: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val op = if (exempt) "+$pkg" else "-$pkg"
        val (code, out) = runElevated("dumpsys deviceidle whitelist $op", rootGranted)
        return if (code == 0) true to (if (exempt) "Excluida de Doze: $pkg" else "Devuelta a Doze: $pkg")
        else false to "Error Doze ($code): ${out.take(160)}"
    }

    fun grantPermission(pkg: String, permission: String, rootGranted: Boolean): Pair<Boolean, String> {
        if (!isValidPackageName(pkg)) return false to "Nombre de paquete inválido."
        if (!isValidPermissionName(permission)) return false to "Permiso inválido: $permission"
        if (!rootGranted && !canUseShizuku()) return false to "Requiere Root o Shizuku."
        val (code, out) = runElevated("pm grant $pkg $permission", rootGranted)
        return if (code == 0) true to "Permiso concedido a $pkg."
        else false to "Error pm grant ($code): ${out.take(180)}"
    }

    // ---- Magisk / KernelSU / APatch Modules ----

    fun parseModuleProp(id: String, propText: String, enabled: Boolean): InstalledRootModule {
        val kv = mutableMapOf<String, String>()
        propText.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0 && !line.trimStart().startsWith('#')) {
                kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
        return InstalledRootModule(
            id = id,
            name = kv["name"].orEmpty().ifBlank { id },
            version = kv["version"].orEmpty().ifBlank { "1.0" },
            author = kv["author"].orEmpty(),
            description = kv["description"].orEmpty(),
            enabled = enabled
        )
    }

    fun listInstalledModules(rootGranted: Boolean): List<InstalledRootModule> {
        if (!rootGranted) return emptyList()
        val (code, dirs) = runSu("ls -1 /data/adb/modules 2>/dev/null")
        if (code != 0 || dirs.isBlank()) return emptyList()
        return dirs.lineSequence()
            .map { it.trim() }
            .filter { isValidModuleId(it) }
            .map { id ->
                val (_, prop) = runSu("cat '/data/adb/modules/$id/module.prop' 2>/dev/null")
                val (_, disabledOut) = runSu("test -f '/data/adb/modules/$id/disable' && echo YES || echo NO")
                parseModuleProp(id, prop, enabled = disabledOut.trim() != "YES")
            }
            .toList()
    }

    fun toggleModuleEnabled(moduleId: String, enable: Boolean, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted) return false to "Gestionar módulos requiere Root (su)."
        if (!isValidModuleId(moduleId)) return false to "ID de módulo inválido."
        val cmd = if (enable) "rm -f '/data/adb/modules/$moduleId/disable'"
        else "touch '/data/adb/modules/$moduleId/disable'"
        val (code, out) = runSu(cmd)
        return if (code == 0) {
            true to "Módulo '$moduleId' ${if (enable) "activado" else "desactivado"} (aplica al reiniciar)."
        } else {
            false to "No se pudo actualizar el módulo ($code): ${out.take(160)}"
        }
    }

    // ---- Reboot & Console ----

    fun executeReboot(target: RebootTarget, rootGranted: Boolean): Pair<Boolean, String> {
        if (target.requiresRoot && !rootGranted) {
            return false to "${target.label} requiere Root (su)."
        }
        val (code, out) = runSu(target.command, timeoutMs = 6000L)
        return if (code == 0) true to "Ejecutando: ${target.label}..."
        else false to "Error reiniciando ($code): ${out.take(160)}"
    }

    fun runConsoleCommand(command: String, rootGranted: Boolean): Pair<Int, String> {
        val clean = command.trim()
        if (clean.isEmpty()) return 1 to "Comando vacío."
        if (!rootGranted && !canUseShizuku()) {
            return 127 to "Sin Root ni Shizuku activo para ejecutar comandos privilegiados."
        }
        return runElevated(clean, rootGranted, timeoutMs = 10_000L)
    }

    private fun canUseShizuku(): Boolean {
        val st = ShizukuBridge.state.value
        return st.binderAlive && st.permissionGranted
    }

    private fun runElevated(command: String, rootGranted: Boolean, timeoutMs: Long = 5000L): Pair<Int, String> {
        if (rootGranted) return runSu(command, timeoutMs)
        if (canUseShizuku()) return ShizukuBridge.execCommand(command, timeoutMs = timeoutMs)
        return 127 to "Sin Root ni permiso Shizuku activo"
    }

    private fun runSu(command: String, timeoutMs: Long = 5000L): Pair<Int, String> = runCatching {
        val proc = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly()
            return 124 to "Timeout ejecutando su"
        }
        val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trim()
        proc.exitValue() to out
    }.getOrElse { ex ->
        127 to (ex.message ?: ex.javaClass.simpleName)
    }
}
