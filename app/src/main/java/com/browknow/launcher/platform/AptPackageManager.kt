package com.browknow.launcher.platform

import android.content.Context
import com.browknow.launcher.bridge.DebianPkg
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real dpkg / apt-get bridge executing inside the installed proot rootfs
 * with automatic pre-flight and in-flight dpkg/apt lock detection & recovery.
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

    private val dpkgLockMarkers = listOf(
        "could not get lock",
        "unable to lock the administration directory",
        "unable to lock directory",
        "dpkg frontend lock",
        "is locked by another process",
        "waiting for cache lock",
        "dpkg was interrupted",
        "run 'dpkg --configure -a'",
        "ejecute 'dpkg --configure -a'",
        "no se pudo bloquear",
        "no se pudo obtener el bloqueo",
        "bloqueado por otro proceso",
        "esperando el bloqueo",
        "dpkg se interrumpió",
        "dpkg fue interrumpido"
    )

    private const val MAX_LOCK_RETRIES = 3

    val DPKG_LOCK_FILES = listOf(
        "/var/lib/dpkg/lock-frontend",
        "/var/lib/dpkg/lock",
        "/var/lib/apt/lists/lock",
        "/var/cache/apt/archives/lock"
    )

    fun isSafePkgName(name: String): Boolean = pkgNameRegex.matches(name.trim())

    fun isDpkgLockOrInterruptedLine(line: String): Boolean {
        if (line.isBlank()) return false
        val lower = line.lowercase()
        return dpkgLockMarkers.any { lower.contains(it) }
    }

    fun isRootfsReady(context: Context): Boolean {
        val rootfs = BrowKnowNative.rootfsDir(context)
        return BrowKnowNative.detectShellInRootfs(rootfs) != null
    }

    /**
     * Generates a safe PRoot shell script that checks for stale apt/dpkg locks
     * and interrupted dpkg state, clears them cleanly, and repairs packages.
     */
    fun buildDpkgLockCheckAndRepairScript(forceRepair: Boolean = false): String = buildString {
        appendLine("export DEBIAN_FRONTEND=noninteractive")
        appendLine("export APT_LISTCHANGES_FRONTEND=none")
        appendLine("export NEEDRESTART_MODE=a")
        appendLine("export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
        appendLine("mkdir -p /var/lib/dpkg/updates /var/lib/apt/lists/partial /var/cache/apt/archives/partial /etc/apt/apt.conf.d 2>/dev/null || true")
        appendLine("cat <<'BK_APT_CONF' > /etc/apt/apt.conf.d/99browknow")
        appendLine("DPkg::Lock::Timeout \"5\";")
        appendLine("Dpkg::Options { \"--force-confdef\"; \"--force-confold\"; };")
        appendLine("BK_APT_CONF")
        appendLine("NEED_REPAIR=${if (forceRepair) "1" else "0"}")
        appendLine("LOCK_FOUND=0")
        appendLine("echo '[dpkg-fix] Comprobando bloqueos apt/dpkg...'")
        // Detect running apt/dpkg processes holding locks
        appendLine("for PROC_NAME in apt-get apt dpkg aptitude; do")
        appendLine("  if pgrep -x \"\$PROC_NAME\" >/dev/null 2>&1; then")
        appendLine("    echo \"[dpkg-fix] Proceso bloqueante detectado: \$PROC_NAME\"")
        appendLine("    LOCK_FOUND=1")
        appendLine("    NEED_REPAIR=1")
        appendLine("  fi")
        appendLine("done")
        // Detect existing lock files
        appendLine("for LOCK_FILE in ${DPKG_LOCK_FILES.joinToString(" ")}; do")
        appendLine("  if [ -e \"\$LOCK_FILE\" ]; then")
        appendLine("    if command -v flock >/dev/null 2>&1; then")
        appendLine("      if ! flock -n \"\$LOCK_FILE\" true 2>/dev/null; then")
        appendLine("        echo \"[dpkg-fix] Bloqueo activo en \$LOCK_FILE\"")
        appendLine("        LOCK_FOUND=1")
        appendLine("        NEED_REPAIR=1")
        appendLine("      fi")
        appendLine("    else")
        appendLine("      LOCK_FOUND=1")
        appendLine("    fi")
        appendLine("  fi")
        appendLine("done")
        // Detect interrupted dpkg database state
        appendLine("AUDIT_OUT=\$(dpkg --audit 2>/dev/null || true)")
        appendLine("if [ -n \"\$AUDIT_OUT\" ] || ls /var/lib/dpkg/updates/[0-9]* >/dev/null 2>&1; then")
        appendLine("  echo '[dpkg-fix] Estado interrumpido de dpkg detectado.'")
        appendLine("  NEED_REPAIR=1")
        appendLine("fi")
        // Always clean stale lock files when forced, when lock holders exist, or when flock isn't present
        appendLine("if [ \"\$NEED_REPAIR\" = \"1\" ] || [ \"\$LOCK_FOUND\" = \"1\" ]; then")
        appendLine("  echo '[dpkg-fix] Liberando procesos y archivos de bloqueo...'")
        appendLine("  for PROC_NAME in apt-get apt dpkg aptitude; do")
        appendLine("    pkill -TERM -x \"\$PROC_NAME\" 2>/dev/null || true")
        appendLine("  done")
        appendLine("  sleep 1")
        appendLine("  for PROC_NAME in apt-get apt dpkg aptitude; do")
        appendLine("    pkill -KILL -x \"\$PROC_NAME\" 2>/dev/null || true")
        appendLine("  done")
        appendLine("  for LOCK_FILE in ${DPKG_LOCK_FILES.joinToString(" ")}; do")
        appendLine("    if [ -e \"\$LOCK_FILE\" ]; then")
        appendLine("      rm -f \"\$LOCK_FILE\" 2>/dev/null && echo \"[dpkg-fix] Eliminado bloqueo: \$LOCK_FILE\" || true")
        appendLine("    fi")
        appendLine("  done")
        appendLine("fi")
        appendLine("if [ \"\$NEED_REPAIR\" = \"1\" ]; then")
        appendLine("  echo '[dpkg-fix] Reparando configuración con dpkg --configure -a...'")
        appendLine("  dpkg --configure -a --force-confdef --force-confold 2>&1 || true")
        if (forceRepair) {
            appendLine("  echo '[dpkg-fix] Verificando dependencias pendientes (apt-get install -f -y)...'")
            appendLine("  apt-get -o DPkg::Lock::Timeout=5 install -f -y 2>&1 || true")
        }
        appendLine("  echo '[dpkg-fix] Reparación dpkg completada.'")
        appendLine("else")
        appendLine("  echo '[dpkg-fix] Sin bloqueos dpkg activos.'")
        appendLine("fi")
    }

    /**
     * Also clears lock files directly from Android side in case PRoot cannot unlink them
     * due to a crashed lock holder before invoking proot repair.
     */
    private fun removeStaleLockFilesOnHost(rootfs: File, onLine: (String) -> Unit): Boolean {
        var removedAny = false
        DPKG_LOCK_FILES.forEach { rel ->
            val f = File(rootfs, rel.removePrefix("/"))
            if (f.exists() && runCatching { f.delete() }.getOrDefault(false)) {
                removedAny = true
                onLine("[dpkg-fix] Bloqueo residual eliminado: $rel")
            }
        }
        return removedAny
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

    /**
     * Runs an explicit dpkg/apt lock check and repair pass inside the PRoot rootfs.
     */
    fun repairDpkgLocks(
        context: Context,
        forceRepair: Boolean = true,
        onLine: (String) -> Unit
    ): Pair<Int, String> {
        val rootfs = BrowKnowNative.rootfsDir(context)
        if (!isRootfsReady(context)) {
            return 2 to "No hay rootfs Linux instalado."
        }
        if (forceRepair) {
            removeStaleLockFilesOnHost(rootfs, onLine)
        }
        val script = buildDpkgLockCheckAndRepairScript(forceRepair = forceRepair)
        val (exit, _) = executeProotScript(
            context = context,
            scriptContent = script,
            scriptName = "bk_dpkg_repair.sh",
            timeoutMs = 90_000L,
            abortOnLockLine = false,
            onLine = onLine
        )
        return exit to if (exit == 0) "Comprobación dpkg completada" else "Reparación dpkg finalizó con código $exit"
    }

    /**
     * Executes any apt-get command inside PRoot with:
     * 1. Pre-flight dpkg/apt lock check & automatic repair before installing.
     * 2. Real-time line monitoring during execution: if a dpkg/apt lock or interrupted
     *    state appears while installing, immediately aborts the stuck run, repairs locks,
     *    runs `dpkg --configure -a` + `apt-get install -f -y`, and retries automatically.
     */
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

        // 1. Pre-flight lock check & repair BEFORE every installation/action
        val (preCode, preMsg) = repairDpkgLocks(context, forceRepair = false, onLine = onLine)
        if (preCode == 127) return preCode to preMsg

        val actionScript = buildString {
            appendLine("export DEBIAN_FRONTEND=noninteractive")
            appendLine("export APT_LISTCHANGES_FRONTEND=none")
            appendLine("export NEEDRESTART_MODE=a")
            appendLine("export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
            if (cleanMirror != null && File(rootfs, "etc/apt/sources.list").exists()) {
                appendLine("if grep -q 'deb.debian.org' /etc/apt/sources.list 2>/dev/null; then sed -i 's|https\\?://[^ ]*/debian|$cleanMirror|g' /etc/apt/sources.list; fi")
            }
            appendLine(actionCommand)
        }

        // 2. Run action with live in-flight lock detection and automatic recovery retries
        var attempt = 0
        while (attempt <= MAX_LOCK_RETRIES) {
            attempt++
            val lockFlag = AtomicBoolean(false)
            val (exit, msg) = executeProotScript(
                context = context,
                scriptContent = actionScript,
                scriptName = "bk_apt_action.sh",
                timeoutMs = 180_000L,
                abortOnLockLine = true,
                detectedLock = lockFlag,
                onLine = onLine
            )
            if (exit == 0 && !lockFlag.get()) {
                return 0 to if (attempt == 1) {
                    "APT completado correctamente"
                } else {
                    "APT completado tras reparar bloqueo dpkg (intento $attempt)"
                }
            }
            if (lockFlag.get() && attempt <= MAX_LOCK_RETRIES) {
                onLine("[dpkg-fix] Bloqueo dpkg detectado durante la ejecución. Reparando y reintentando ($attempt/$MAX_LOCK_RETRIES)...")
                repairDpkgLocks(context, forceRepair = true, onLine = onLine)
                continue
            }
            return exit to if (lockFlag.get()) {
                "APT sigue bloqueado por dpkg tras $MAX_LOCK_RETRIES reparaciones"
            } else {
                msg
            }
        }
        return 1 to "APT no pudo completarse tras reintentos de desbloqueo"
    }

    private fun executeProotScript(
        context: Context,
        scriptContent: String,
        scriptName: String,
        timeoutMs: Long,
        abortOnLockLine: Boolean,
        detectedLock: AtomicBoolean = AtomicBoolean(false),
        onLine: (String) -> Unit
    ): Pair<Int, String> {
        val rootfs = BrowKnowNative.rootfsDir(context)
        val tmpDir = File(rootfs, "tmp").apply { mkdirs() }
        val scriptFile = File(tmpDir, scriptName)
        runCatching {
            scriptFile.writeText("#!/bin/sh\n$scriptContent")
            scriptFile.setExecutable(true, false)
        }.onFailure { ex ->
            return 126 to "No se pudo preparar script APT: ${ex.message}"
        }

        val args = BrowKnowNative.buildProotCommand(
            context,
            innerCommand = "sh /tmp/$scriptName",
            fakeRoot = true
        ) ?: return 127 to "libproot.so no disponible"

        return runCatching {
            val pb = ProcessBuilder(args).redirectErrorStream(true)
            BrowKnowNative.buildProotEnv(context, pb.environment())
            pb.environment()["HOME"] = "/root"
            pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
            pb.environment()["TERM"] = "xterm-256color"
            pb.environment()["DEBIAN_FRONTEND"] = "noninteractive"
            pb.environment()["APT_LISTCHANGES_FRONTEND"] = "none"
            pb.environment()["NEEDRESTART_MODE"] = "a"

            val proc = pb.start()
            val readerThread = Thread {
                runCatching {
                    BufferedReader(proc.inputStream.reader()).use { br ->
                        var line = br.readLine()
                        while (line != null) {
                            onLine(line)
                            if (isDpkgLockOrInterruptedLine(line)) {
                                if (detectedLock.compareAndSet(false, true) && abortOnLockLine) {
                                    runCatching { proc.destroyForcibly() }
                                }
                            }
                            line = br.readLine()
                        }
                    }
                }
            }
            readerThread.start()
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                readerThread.join(1000L)
                return 124 to "Timeout ejecutando APT (${timeoutMs / 1000}s)"
            }
            readerThread.join(2000L)
            val exit = proc.exitValue()
            exit to (if (exit == 0) "APT completado correctamente" else "APT finalizó con código $exit")
        }.getOrElse { ex ->
            126 to "Error ejecutando APT: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }
}
