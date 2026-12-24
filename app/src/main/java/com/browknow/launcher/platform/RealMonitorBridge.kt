package com.browknow.launcher.platform

import android.content.Context
import com.browknow.launcher.bridge.SysProcess
import com.browknow.launcher.bridge.SysService
import java.io.File

data class ThermalReading(
    val zone: String,
    val tempC: Float
)

/**
 * Reads live processes, kernel thermal zones, and real Linux daemon status inside rootfs.
 */
object RealMonitorBridge {

    fun readRealProcesses(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): List<SysProcess> {
        val cmd = "ps -A -o PID,USER,S,RSS,NAME 2>/dev/null || ps -e -o pid,user,s,rss,comm 2>/dev/null || ps"
        val (code, out) = when {
            useRoot -> AndroidSystemBridge(context).execRealShell(cmd, useRoot = true, timeoutMs = 4000L)
            useShizuku -> ShizukuBridge.execCommand(cmd, timeoutMs = 4000L)
            else -> AndroidSystemBridge(context).execRealShell(cmd, useRoot = false, timeoutMs = 4000L)
        }

        if (code == 0 && out.isNotBlank()) {
            val parsed = parsePsOutput(out)
            if (parsed.isNotEmpty()) {
                return parsed.sortedByDescending { it.memMb }.take(80)
            }
        }
        return readProcFallback().sortedByDescending { it.memMb }.take(80)
    }

    private fun parsePsOutput(out: String): List<SysProcess> {
        val lines = out.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 2) return emptyList()
        val header = lines.first().uppercase().split(Regex("\\s+"))
        val pidIdx = header.indexOfFirst { it == "PID" }.takeIf { it >= 0 } ?: 0
        val userIdx = header.indexOfFirst { it == "USER" }
        val stateIdx = header.indexOfFirst { it == "S" || it == "STAT" }
        val rssIdx = header.indexOfFirst { it == "RSS" }
        val cpuIdx = header.indexOfFirst { it == "%CPU" || it == "CPU" }

        return lines.drop(1).mapNotNull { row ->
            val cols = row.split(Regex("\\s+"))
            val pid = cols.getOrNull(pidIdx)?.toIntOrNull() ?: return@mapNotNull null
            val user = cols.getOrNull(userIdx)?.take(12) ?: "app"
            val state = cols.getOrNull(stateIdx)?.take(2) ?: "S"
            val rssKb = cols.getOrNull(rssIdx)?.toFloatOrNull() ?: 0f
            val cpu = cols.getOrNull(cpuIdx)?.toFloatOrNull() ?: 0f
            val name = cols.lastOrNull()?.substringAfterLast('/')?.ifBlank { "proc" } ?: "proc"
            SysProcess(
                pid = pid,
                name = name,
                user = user,
                cpu = cpu,
                memMb = rssKb / 1024f,
                state = state
            )
        }
    }

    private fun readProcFallback(): List<SysProcess> {
        val procDir = File("/proc")
        val entries = procDir.listFiles()?.filter { it.isDirectory && it.name.all(Char::isDigit) } ?: return emptyList()
        val list = mutableListOf<SysProcess>()
        for (dir in entries) {
            if (list.size >= 80) break
            val pid = dir.name.toIntOrNull() ?: continue
            val statusFile = File(dir, "status")
            if (!statusFile.canRead()) continue
            runCatching {
                var name = pid.toString()
                var state = "S"
                var rssKb = 0f
                var uidStr = "app"
                statusFile.forEachLine { line ->
                    when {
                        line.startsWith("Name:") -> name = line.substringAfter(':').trim()
                        line.startsWith("State:") -> state = line.substringAfter(':').trim().take(1)
                        line.startsWith("VmRSS:") -> {
                            rssKb = line.substringAfter(':').trim().substringBefore(' ').toFloatOrNull() ?: 0f
                        }
                        line.startsWith("Uid:") -> {
                            val uid = line.substringAfter(':').trim().split(Regex("\\s+")).firstOrNull()?.toIntOrNull() ?: -1
                            uidStr = if (uid == 0) "root" else if (uid >= 0) "u$uid" else "app"
                        }
                    }
                }
                list += SysProcess(pid, name, uidStr, 0f, rssKb / 1024f, state)
            }
        }
        return list
    }

    fun readThermalZones(): List<ThermalReading> {
        val root = File("/sys/class/thermal")
        val zones = root.listFiles()?.filter { it.name.startsWith("thermal_zone") } ?: return emptyList()
        val readings = mutableListOf<ThermalReading>()
        for (z in zones.sortedBy { it.name }) {
            runCatching {
                val typeFile = File(z, "type")
                val tempFile = File(z, "temp")
                if (tempFile.canRead()) {
                    val raw = tempFile.readText().trim().toFloatOrNull() ?: return@runCatching
                    val degC = if (raw > 1000f) raw / 1000f else if (raw > 200f) raw / 10f else raw
                    if (degC in 5f..125f) {
                        val label = if (typeFile.canRead()) typeFile.readText().trim() else z.name
                        readings += ThermalReading(label, degC)
                    }
                }
            }
        }
        return readings.take(8)
    }

    fun killProcess(
        context: Context,
        pid: Int,
        useRoot: Boolean,
        useShizuku: Boolean
    ): Pair<Boolean, String> {
        if (pid <= 1) return false to "PID protegido ($pid)"
        if (useRoot) {
            val (c, o) = AndroidSystemBridge(context).execRealShell("kill -9 $pid", useRoot = true)
            if (c == 0) return true to "Proceso $pid terminado vía root (SIGKILL)"
            return false to "kill falló ($c): $o"
        }
        if (useShizuku) {
            val (c, o) = ShizukuBridge.execCommand("kill -9 $pid")
            if (c == 0) return true to "Proceso $pid terminado vía Shizuku"
            return false to "Shizuku kill falló ($c): $o"
        }
        return runCatching {
            android.os.Process.killProcess(pid)
            val (c, _) = AndroidSystemBridge(context).execRealShell("kill -9 $pid", useRoot = false)
            if (c == 0) true to "Proceso $pid terminado" else false to "Android impide matar PID $pid de otra app sin root/Shizuku"
        }.getOrElse { false to "Sin permiso para matar PID $pid" }
    }

    fun probeContainerServices(context: Context): List<SysService> {
        val rootfs = BrowKnowNative.rootfsDir(context)
        val hasRootfs = AptPackageManager.isRootfsReady(context)
        val defs = listOf(
            Triple("sshd", "OpenSSH Daemon", ":8022") to Pair("/usr/sbin/sshd", "sshd"),
            Triple("vnc", "TigerVNC X11", ":5901") to Pair("/usr/bin/Xtigervnc", "Xtigervnc"),
            Triple("dbus", "D-Bus System", "unix") to Pair("/usr/bin/dbus-daemon", "dbus-daemon"),
            Triple("cron", "Cron Scheduler", "-") to Pair("/usr/sbin/cron", "cron")
        )
        return defs.map { (meta, binPair) ->
            val (id, name, port) = meta
            val (binPath, procName) = binPair
            val binInstalled = hasRootfs && File(rootfs, binPath.removePrefix("/")).exists()
            val running = if (binInstalled) {
                val (c, out) = BrowKnowNative.execInDebianRootfs(context, "pgrep -x $procName >/dev/null && echo ON || echo OFF", timeoutMs = 2500L)
                c == 0 && out.contains("ON")
            } else false
            val desc = when {
                !hasRootfs -> "Instala un rootfs en Sesión primero"
                !binInstalled -> "No instalado (instala con APT en Paquetes)"
                running -> "Activo en rootfs ($binPath)"
                else -> "Detenido · listo en $binPath"
            }
            SysService(id = id, name = name, port = port, running = running, description = desc)
        }
    }

    fun toggleContainerService(context: Context, serviceId: String, start: Boolean): Pair<Boolean, String> {
        if (!AptPackageManager.isRootfsReady(context)) {
            return false to "Instala primero un rootfs Linux en Sesión."
        }
        val cmd = when (serviceId) {
            "sshd" -> if (start) "mkdir -p /run/sshd && ssh-keygen -A >/dev/null 2>&1 || true; /usr/sbin/sshd -p 8022" else "pkill -x sshd || true"
            "vnc" -> if (start) "DISPLAY=:1 Xtigervnc :1 -geometry 1024x600 -depth 24 -SecurityTypes None >/tmp/vnc.log 2>&1 &" else "pkill -x Xtigervnc || true"
            "dbus" -> if (start) "mkdir -p /run/dbus && /usr/bin/dbus-daemon --system --fork" else "pkill -x dbus-daemon || true"
            "cron" -> if (start) "/usr/sbin/cron" else "pkill -x cron || true"
            else -> return false to "Servicio desconocido: $serviceId"
        }
        val (code, out) = BrowKnowNative.execInDebianRootfs(context, cmd, timeoutMs = 6000L)
        return if (code == 0) {
            true to "${serviceId} ${if (start) "iniciado" else "detenido"} en rootfs"
        } else {
            false to "No se pudo ${if (start) "iniciar" else "detener"} $serviceId: $out"
        }
    }
}
