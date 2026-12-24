package com.browknow.launcher.platform

import android.content.Context
import com.browknow.launcher.bridge.DebianPkg
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Real dpkg / apt-get bridge executing inside the installed proot rootfs.
 */
object AptPackageManager {
    private val recommendedCatalog = listOf(
        DebianPkg("htop", "disponible", 1.2f, "Sistema", "Monitor interactivo de procesos y CPU", 2, false, pop = 99),
        DebianPkg("git", "disponible", 38.6f, "Desarrollo", "Control de versiones distribuido", 6, false, pop = 98),
        DebianPkg("curl", "disponible", 2.3f, "Red", "Cliente HTTP/HTTPS/FTP", 2, false, pop = 97),
        DebianPkg("python3", "disponible", 64.0f, "Lenguajes", "Intérprete Python 3 y librería estándar", 8, false, pop = 96),
        DebianPkg("vim", "disponible", 18.7f, "Utilidades", "Editor de texto avanzado en consola", 3, false, pop = 95),
        DebianPkg("nano", "disponible", 2.1f, "Utilidades", "Editor de texto ligero para terminal", 1, false, pop = 94),
        DebianPkg("tmux", "disponible", 1.1f, "Utilidades", "Multiplexor de sesiones de terminal", 2, false, pop = 93),
        DebianPkg("openssh-server", "disponible", 4.2f, "Red", "Servidor SSH para acceso remoto", 4, false, pop = 92),
        DebianPkg("nodejs", "disponible", 64.1f, "Lenguajes", "Runtime JavaScript V8", 4, false, pop = 91),
        DebianPkg("tigervnc-standalone-server", "disponible", 14.5f, "Escritorio", "Servidor X11/VNC para Escritorio Linux", 9, false, pop = 90),
        DebianPkg("fluxbox", "disponible", 3.8f, "Escritorio", "Gestor de ventanas ligero X11", 5, false, pop = 89),
        DebianPkg("xterm", "disponible", 2.4f, "Escritorio", "Terminal gráfica X11", 4, false, pop = 88),
        DebianPkg("ffmpeg", "disponible", 58.9f, "Multimedia", "Procesador de audio y vídeo", 14, false, pop = 87),
        DebianPkg("build-essential", "disponible", 112.4f, "Desarrollo", "gcc, g++, make y cabeceras C/C++", 9, false, pop = 86),
        DebianPkg("docker.io", "disponible", 148.2f, "Sistema", "Motor de contenedores (exige chroot + uid 0)", 11, false, need = 2, pop = 85),
        DebianPkg("systemd", "disponible", 36.2f, "Sistema", "Gestor de servicios PID 1 (exige chroot + uid 0)", 10, false, need = 2, pop = 84)
    )

    private val pkgNameRegex = Regex("^[a-zA-Z0-9.+:-]{1,96}$")

    fun isSafePkgName(name: String): Boolean = pkgNameRegex.matches(name.trim())

    fun isRootfsReady(context: Context): Boolean {
        val rootfs = BrowKnowNative.rootfsDir(context)
        return BrowKnowNative.detectShellInRootfs(rootfs) != null
    }

    fun queryPackages(context: Context): List<DebianPkg> {
        if (!isRootfsReady(context)) {
            return recommendedCatalog
        }

        val (dpkgCode, dpkgOut) = BrowKnowNative.execInDebianRootfs(
            context,
            "dpkg-query -W -f='\${Package}\\t\${Version}\\t\${Installed-Size}\\t\${Section}\\t\${db:Status-Abbrev}\\t\${binary:Summary}\\n' 2>/dev/null",
            timeoutMs = 10_000L
        )
        val (_, upgOut) = BrowKnowNative.execInDebianRootfs(
            context,
            "apt list --upgradable 2>/dev/null || true",
            timeoutMs = 8_000L
        )

        val upgradable = HashMap<String, String>()
        upgOut.lineSequence().forEach { line ->
            if ('/' in line && '[' in line) {
                val pkg = line.substringBefore('/').trim()
                val newVer = line.substringAfter(' ').substringBefore(' ').trim()
                if (pkg.isNotEmpty() && newVer.isNotEmpty()) upgradable[pkg] = newVer
            }
        }

        val installedList = mutableListOf<DebianPkg>()
        val installedNames = HashSet<String>()
        if (dpkgCode == 0) {
            dpkgOut.lineSequence().forEach { line ->
                val parts = line.split('\t')
                if (parts.size >= 5) {
                    val name = parts[0].trim()
                    val status = parts[4].trim()
                    if (name.isNotEmpty() && status.startsWith("ii")) {
                        installedNames += name
                        val ver = parts[1].trim()
                        val kb = parts[2].trim().toFloatOrNull() ?: 512f
                        val section = parts[3].trim().ifEmpty { "Sistema" }
                        val desc = parts.getOrNull(5)?.trim()?.ifEmpty { "Paquete Debian instalado" } ?: "Paquete Debian instalado"
                        installedList += DebianPkg(
                            name = name,
                            ver = ver,
                            sizeMb = ((kb / 1024f) * 10f).toInt() / 10f,
                            cat = section,
                            desc = desc,
                            deps = 0,
                            installed = true,
                            newVer = upgradable[name],
                            need = if (name in setOf("docker.io", "systemd", "ufw")) 2 else 0,
                            pop = if (upgradable.containsKey(name)) 120 else 60
                        )
                    }
                }
            }
        }

        val missingRecommended = recommendedCatalog.filterNot { it.name in installedNames }
        return (installedList + missingRecommended).sortedWith(
            compareByDescending<DebianPkg> { it.newVer != null }
                .thenByDescending { it.installed }
                .thenByDescending { it.pop }
        )
    }

    fun runAptStreaming(
        context: Context,
        mirror: String,
        actionCommand: String,
        onLine: (String) -> Unit
    ): Pair<Int, String> {
        val rootfs = BrowKnowNative.rootfsDir(context)
        if (!isRootfsReady(context)) {
            return 2 to "No hay rootfs Linux instalado. Descárgalo o impórtalo desde Sesión."
        }
        val cleanMirror = mirror.trim().takeIf { it.startsWith("http://") || it.startsWith("https://") }
        val fullCmd = buildString {
            if (cleanMirror != null && File(rootfs, "etc/apt/sources.list").exists()) {
                append("if grep -q 'deb.debian.org' /etc/apt/sources.list 2>/dev/null; then sed -i 's|https\\?://[^ ]*/debian|$cleanMirror|g' /etc/apt/sources.list; fi; ")
            }
            append("export DEBIAN_FRONTEND=noninteractive; ")
            append(actionCommand)
        }
        val args = BrowKnowNative.buildProotCommand(context, innerCommand = fullCmd, fakeRoot = true)
            ?: return 127 to "libproot.so no disponible"

        return runCatching {
            val pb = ProcessBuilder(args).redirectErrorStream(true)
            BrowKnowNative.buildProotEnv(context, pb.environment())
            pb.environment()["HOME"] = "/root"
            pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
            pb.environment()["TERM"] = "xterm-256color"
            pb.environment()["DEBIAN_FRONTEND"] = "noninteractive"

            val proc = pb.start()
            val readerThread = Thread {
                runCatching {
                    BufferedReader(proc.inputStream.reader()).use { br ->
                        var line = br.readLine()
                        while (line != null) {
                            onLine(line)
                            line = br.readLine()
                        }
                    }
                }
            }
            readerThread.start()
            val finished = proc.waitFor(180_000L, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                readerThread.join(1000L)
                return 124 to "Timeout ejecutando APT (180s)"
            }
            readerThread.join(2000L)
            val exit = proc.exitValue()
            exit to (if (exit == 0) "APT completado correctamente" else "APT finalizó con código $exit")
        }.getOrElse { ex ->
            126 to "Error ejecutando APT: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }
}
