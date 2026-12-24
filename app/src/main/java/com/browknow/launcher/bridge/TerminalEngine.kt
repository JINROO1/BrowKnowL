package com.browknow.launcher.bridge

import com.browknow.launcher.state.LauncherUiState

data class TerminalActionResult(
    val lines: List<Pair<String, String>>, // text to kind
    val clear: Boolean = false,
    val newCwd: String? = null,
    val commandEffect: TerminalEffect? = null
)

sealed interface TerminalEffect {
    data class OpenApp(val app: AppId) : TerminalEffect
    data class SplitApp(val app: AppId) : TerminalEffect
    data class ToggleRadio(val key: String, val on: Boolean) : TerminalEffect
    data class SetBrightness(val pct: Int) : TerminalEffect
    data class SetVolume(val pct: Int) : TerminalEffect
    data class SetRotation(val mode: String) : TerminalEffect
    data class RequestMigrate(val to: Engine) : TerminalEffect
    data object RequestRoot : TerminalEffect
    data object ShizukuStartAdb : TerminalEffect
    data object ShizukuBind : TerminalEffect
    data object ShizukuUnbind : TerminalEffect
    data object ShizukuStop : TerminalEffect
    data class InstallPkg(val name: String) : TerminalEffect
    data class RemovePkg(val name: String) : TerminalEffect
    data object UpdatePkgs : TerminalEffect
    data class LinuxToggle(val running: Boolean) : TerminalEffect
    data class SetWallpaper(val preset: WallpaperPreset) : TerminalEffect
    data object ExitTerminal : TerminalEffect
}

object TerminalEngine {
    private val knownCommands = listOf(
        "help", "neofetch", "priv", "shizuku", "su", "runtime", "diag", "compat",
        "insets", "metrics", "id", "whoami", "uname", "uptime", "free", "df", "ps",
        "top", "ls", "cd", "cat", "pwd", "echo", "history", "clear", "apt", "mount",
        "unshare", "docker", "systemctl", "apk", "launch", "open", "split", "wifi",
        "bt", "data", "dnd", "torch", "hotspot", "loc", "brightness", "volume",
        "rotate", "screenshot", "linux", "press", "ping", "sudo", "exit"
    )

    fun autocomplete(prefix: String, state: LauncherUiState): String {
        val trimmed = prefix.trimStart()
        if (trimmed.isEmpty()) return prefix
        val parts = trimmed.split(" ")
        if (parts.size == 1) {
            val match = knownCommands.firstOrNull { it.startsWith(parts[0]) }
            return match ?: prefix
        }
        val last = parts.last()
        val head = parts.dropLast(1).joinToString(" ")
        val pkgMatch = state.packages.firstOrNull { it.name.startsWith(last) }?.name
        val appMatch = AppId.entries.firstOrNull { it.name.lowercase().startsWith(last.lowercase()) }?.name?.lowercase()
        val fileMatch = state.fsNodes.map { it.name }.firstOrNull { it.startsWith(last) }
        val chosen = when (parts[0]) {
            "apt" -> pkgMatch
            "launch", "open", "split" -> appMatch
            "cat", "cd", "ls" -> fileMatch
            else -> fileMatch ?: pkgMatch
        }
        return if (chosen != null) "$head $chosen" else prefix
    }

    fun execute(rawInput: String, state: LauncherUiState): TerminalActionResult {
        val cmdLine = rawInput.trim()
        if (cmdLine.isEmpty()) return TerminalActionResult(emptyList())
        val parts = cmdLine.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()
        val args = parts.drop(1)
        val priv = state.privilege
        val caps = state.caps
        val sample = state.telemetryHistory.lastOrNull()

        return when (cmd) {
            "clear" -> TerminalActionResult(emptyList(), clear = true)
            "exit" -> TerminalActionResult(listOf("Cerrando consola..." to "info"), commandEffect = TerminalEffect.ExitTerminal)
            "help" -> TerminalActionResult(
                listOf(
                    "BrowKnow Shell · Comandos disponibles:" to "info",
                    "  Sistema   : neofetch, id, whoami, uname -a, uptime, free, df, ps, top" to "out",
                    "  Privilegio: priv status|probe, shizuku status|start|bind|unbind|stop, su, sudo" to "out",
                    "  Motor     : runtime proot|chroot, diag [id], compat [34|35|36], linux start|stop|status" to "out",
                    "  Archivos  : ls [-l], cd <dir>, cat <file>, pwd, echo, history, clear" to "out",
                    "  Paquetes  : apt list [--installed]|search|show|install|remove|update" to "out",
                    "  Teléfono  : wifi|bt|data|dnd|torch|hotspot|loc on|off, brightness <0-100>, volume <0-100>" to "out",
                    "  Apps      : open|launch|split <app>, press <ocaso|cintas|circuito|ambar|indigo>, ping <host>" to "out"
                )
            )
            "neofetch" -> {
                val installedCount = state.packages.count { it.installed }
                val usedRam = sample?.ramUsedMb?.toInt() ?: 3200
                TerminalActionResult(
                    listOf(
                        "   ▄▄▄▄▄   ▄▄▄▄▄    ${if (priv.uid == 0) "root" else "browknow"}@browknow" to "ok",
                        "  ██   ██ ██   ██   ──────────────────────" to "ok",
                        "  ██▄▄▄██ ██   ██   OS: Debian 13 (trixie) arm64" to "out",
                        "  ██   ██ ██▄▄▄██   API: ${caps.api.androidName} (API ${caps.api.code})" to "info",
                        "   ▀▀▀▀▀   ▀▀▀▀▀    Motor: ${priv.engineLabel.text} (${if (state.engineRunning) "activo" else "detenido"})" to "out",
                        "                    Privilegio: ${priv.tier.label} · uid=${priv.uid}" to "out",
                        "                    Shizuku: ${if (!caps.shizukuInstalled) "no inst." else if (caps.shizukuRunning) "activo (${caps.shizukuMode.name})" else "parado"}" to "out",
                        "                    SELinux: ${caps.selinux.label} · userns: ${caps.usernsProbe.label}" to "out",
                        "                    Páginas: ${caps.pageSize / 1024} KB (alineado=${caps.libsAligned16k})" to "out",
                        "                    Paquetes: $installedCount / ${state.packages.size} · RAM: ${usedRam}MB/8192MB" to "out",
                        "                    Puente: MockBridge (SIMULACIÓN)" to "warn"
                    )
                )
            }
            "id" -> TerminalActionResult(
                listOf("uid=${priv.uid}(${if (priv.uid == 0) "root" else "browknow"}) gid=${priv.uid} grupos=${priv.tier.shortLabel}" to "out")
            )
            "whoami" -> TerminalActionResult(
                listOf((if (priv.uid == 0) "root" else "browknow") to "out")
            )
            "uname" -> TerminalActionResult(
                listOf("Linux browknow 6.1.75-android${caps.api.code}-browknow #1 SMP PREEMPT aarch64 GNU/Linux" to "out")
            )
            "uptime" -> {
                val h = state.uptimeSec / 3600
                val m = (state.uptimeSec % 3600) / 60
                val s = state.uptimeSec % 60
                TerminalActionResult(listOf("up ${h}h ${m}m ${s}s · carga: 0.42, 0.38, 0.31 · motor=${priv.engineLabel.text}" to "out"))
            }
            "free" -> {
                val used = sample?.ramUsedMb?.toInt() ?: 3200
                val cache = sample?.ramCacheMb?.toInt() ?: 960
                val free = (8192 - used).coerceAtLeast(120)
                TerminalActionResult(
                    listOf(
                        "               total        used        free      cache" to "info",
                        "Mem:            8192        ${used.toString().padStart(4)}        ${free.toString().padStart(4)}       ${cache.toString().padStart(4)}" to "out"
                    )
                )
            }
            "df" -> TerminalActionResult(
                listOf(
                    "Sistema         Tam   Usado  Disp  Uso% Montado" to "info",
                    "rootfs-debian   32G   ${"%.1f".format(state.usedStorageGb)}G   ${"%.1f".format(32f - state.usedStorageGb)}G  ${((state.usedStorageGb / 32f) * 100).toInt()}%  /" to "out",
                    "/sdcard        128G  42.6G  85.4G  33%  /mnt/android" to "out"
                )
            )
            "ps", "top" -> {
                val rows = state.processes.take(10).map {
                    "${it.pid.toString().padStart(5)} ${it.user.padEnd(9)} ${it.state} ${("%.1f%%".format(it.cpu)).padStart(5)} ${("%.0fM".format(it.memMb)).padStart(5)} ${it.name}" to "out"
                }
                TerminalActionResult(listOf("  PID USUARIO   S   CPU   MEM COMANDO" to "info") + rows)
            }
            "pwd" -> TerminalActionResult(listOf(state.terminalCwd to "out"))
            "echo" -> TerminalActionResult(listOf(args.joinToString(" ") to "out"))
            "history" -> TerminalActionResult(
                state.terminalHistory.mapIndexed { idx, line -> "${(idx + 1).toString().padStart(3)}  $line" to "out" }
            )
            "ls" -> {
                val target = if (args.any { !it.startsWith("-") }) {
                    resolvePath(state.terminalCwd, args.first { !it.startsWith("-") })
                } else state.terminalCwd
                val long = args.contains("-l")
                val children = directChildren(target, state.fsNodes)
                if (children.isEmpty()) {
                    TerminalActionResult(listOf("ls: no hay entradas en '$target'" to "warn"))
                } else if (long) {
                    TerminalActionResult(children.map { "${it.perm}  ${it.sizeLabel.padStart(7)}  ${it.name}${if (it.isDir) "/" else ""}" to if (it.isDir) "info" else "out" })
                } else {
                    TerminalActionResult(listOf(children.joinToString("  ") { it.name + if (it.isDir) "/" else "" } to "out"))
                }
            }
            "cd" -> {
                val dest = if (args.isEmpty()) "/home/browknow" else resolvePath(state.terminalCwd, args[0])
                val node = state.fsNodes.firstOrNull { it.path == dest && it.isDir }
                if (node != null) TerminalActionResult(emptyList(), newCwd = dest)
                else TerminalActionResult(listOf("bash: cd: $dest: No existe el directorio" to "err"))
            }
            "cat" -> {
                if (args.isEmpty()) return TerminalActionResult(listOf("cat: falta nombre de archivo" to "err"))
                val target = resolvePath(state.terminalCwd, args[0])
                val node = state.fsNodes.firstOrNull { it.path == target && !it.isDir }
                if (node == null) TerminalActionResult(listOf("cat: $target: No existe el archivo" to "err"))
                else TerminalActionResult(node.content.lines().map { it to "out" })
            }
            "priv" -> {
                if (args.firstOrNull() == "probe") {
                    val out = DiagnosticsEngine.probeDefinitions.map { (id, _) ->
                        val p = DiagnosticsEngine.runProbe(id, caps, state.engine, priv)
                        "[${p.status?.symbol ?: "?"}] ${p.id.padEnd(9)} ${p.detail}" to when (p.status) {
                            CapStatus.YES -> "ok"
                            CapStatus.PARTIAL -> "warn"
                            else -> "err"
                        }
                    }
                    TerminalActionResult(out)
                } else {
                    TerminalActionResult(
                        listOf(
                            "tier=${priv.tier.name} · uid=${priv.uid} · canChroot=${priv.canChroot}" to "info",
                            "engine=${priv.engineLabel.text} · userns=${caps.userns} (${caps.usernsProbe.label})" to "out",
                            (priv.blockReason?.let { "bloqueo: $it" } ?: "estado: listo para chroot") to if (priv.blockReason != null) "warn" else "ok"
                        )
                    )
                }
            }
            "shizuku" -> when (args.firstOrNull() ?: "status") {
                "status" -> TerminalActionResult(
                    listOf(
                        "Shizuku API ${caps.shizukuApi} · instalado=${caps.shizukuInstalled} · activo=${caps.shizukuRunning} · modo=${caps.shizukuMode.name}" to "info",
                        "permiso=${caps.shizukuPermission.name} · vinculado=${caps.shizukuBound}" to "out"
                    )
                )
                "start" -> TerminalActionResult(listOf("Iniciando Shizuku..." to "info"), commandEffect = TerminalEffect.ShizukuStartAdb)
                "bind" -> TerminalActionResult(listOf("Solicitando permiso de Shizuku..." to "info"), commandEffect = TerminalEffect.ShizukuBind)
                "unbind" -> TerminalActionResult(listOf("Revocando vínculo Shizuku..." to "warn"), commandEffect = TerminalEffect.ShizukuUnbind)
                "stop" -> TerminalActionResult(listOf("Deteniendo servicio Shizuku..." to "warn"), commandEffect = TerminalEffect.ShizukuStop)
                else -> TerminalActionResult(listOf("uso: shizuku status|start|bind|unbind|stop" to "err"))
            }
            "su" -> TerminalActionResult(listOf("Solicitando elevación root..." to "info"), commandEffect = TerminalEffect.RequestRoot)
            "runtime" -> when (args.firstOrNull()?.lowercase()) {
                "proot" -> TerminalActionResult(listOf("Migrando motor a proot..." to "info"), commandEffect = TerminalEffect.RequestMigrate(Engine.PROOT))
                "chroot" -> TerminalActionResult(listOf("Verificando requisitos para chroot..." to "info"), commandEffect = TerminalEffect.RequestMigrate(Engine.CHROOT))
                else -> TerminalActionResult(listOf("Motor actual: ${priv.engineLabel.text} · uso: runtime proot|chroot" to "info"))
            }
            "diag" -> {
                val targetId = args.firstOrNull()
                val ids = if (targetId != null) listOf(targetId) else DiagnosticsEngine.probeDefinitions.map { it.first }
                val out = ids.map { id ->
                    val r = DiagnosticsEngine.runProbe(id, caps, state.engine, priv)
                    "${r.status?.symbol ?: "?"} ${r.id.padEnd(9)} ${r.detail}" to when (r.status) {
                        CapStatus.YES -> "ok"
                        CapStatus.PARTIAL -> "warn"
                        else -> "err"
                    }
                }
                TerminalActionResult(out)
            }
            "compat" -> {
                val api = when (args.firstOrNull()) {
                    "34" -> ApiLevel.API_34
                    "35" -> ApiLevel.API_35
                    "36" -> ApiLevel.API_36
                    else -> caps.api
                }
                val rows = ComplianceEngine.evaluate(api, caps, priv)
                val out = rows.map {
                    "[${it.state.label.uppercase().padEnd(5)}] ${it.title} — ${it.apiNote}" to when (it.state) {
                        CheckState.PASS -> "ok"
                        CheckState.WARN -> "warn"
                        CheckState.FAIL -> "err"
                    }
                }
                TerminalActionResult(listOf("Matriz de compatibilidad ${api.androidName} (API ${api.code}):" to "info") + out)
            }
            "insets" -> TerminalActionResult(
                listOf(
                    "edge-to-edge activo (API ${caps.api.code})" to "info",
                    "IME/cutout/status/nav manejados con WindowInsets nativos de Jetpack Compose." to "out"
                )
            )
            "metrics" -> TerminalActionResult(
                listOf(
                    "CPU avg: ${"%.1f".format(sample?.cpuCores?.average() ?: 18.0)}% · Temp: ${"%.1f".format(sample?.tempC ?: 36.5f)}°C" to "out",
                    "Red: ↓ ${"%.0f".format(sample?.netDownKbps ?: 420f)} KB/s · ↑ ${"%.0f".format(sample?.netUpKbps ?: 110f)} KB/s" to "out"
                )
            )
            "mount" -> TerminalActionResult(
                if (state.engine == Engine.CHROOT) listOf(
                    "rootfs on / type bind (rw)" to "ok",
                    "proc on /proc type proc (rw,nosuid)" to "out",
                    "sysfs on /sys type sysfs (ro)" to "out",
                    "/sdcard on /mnt/android type bind (rw)" to "out"
                ) else listOf(
                    "proot-vfs on / type userspace-ptrace (rw)" to "warn",
                    "SAF-bridge on /mnt/android type fuse (rw)" to "out"
                )
            )
            "unshare" -> if (priv.uid == 0 || caps.userns) {
                TerminalActionResult(listOf("unshare: namespace de usuario creado (simulado, uid=${priv.uid})" to "ok"))
            } else {
                TerminalActionResult(listOf("unshare: unshare failed: Operation not permitted (userns=${caps.usernsProbe.label})" to "err"))
            }
            "docker" -> if (state.engine == Engine.CHROOT && priv.uid == 0) {
                TerminalActionResult(listOf("Docker ready · cgroup v2 delegado (uid 0)" to "ok"))
            } else {
                TerminalActionResult(listOf("docker: bloqueado (need 2). Exige motor chroot y uid 0. Usa 'priv status'." to "err"))
            }
            "systemctl" -> {
                val action = args.firstOrNull() ?: "status"
                val svcName = args.getOrNull(1)
                if (action == "status" && svcName == null) {
                    TerminalActionResult(state.services.map {
                        "● ${it.name.padEnd(15)} ${if (it.running) "active (running)" else "inactive (dead)"} ${it.port}" to if (it.running) "ok" else "warn"
                    })
                } else {
                    TerminalActionResult(listOf("systemctl: usa la app Monitor para alternar servicios en vivo ($action ${svcName ?: ""})." to "info"))
                }
            }
            "apt" -> handleApt(args, state)
            "apk" -> TerminalActionResult(
                listOf("Apps Android (lanzadas por intents, nunca dentro de Debian):" to "info") +
                    AppId.entries.filter { it.world == AppWorld.ANDROID }.map { "  ${it.name.lowercase().padEnd(10)} ${it.title}" to "out" }
            )
            "open", "launch" -> {
                val target = args.firstOrNull()?.lowercase() ?: return TerminalActionResult(listOf("uso: open <app>" to "err"))
                val app = AppId.entries.firstOrNull { it.name.lowercase() == target || it.shortTitle.lowercase() == target }
                if (app != null) TerminalActionResult(listOf("Abriendo ${app.title}..." to "ok"), commandEffect = TerminalEffect.OpenApp(app))
                else TerminalActionResult(listOf("app no encontrada: '$target'" to "err"))
            }
            "split" -> {
                val target = args.firstOrNull()?.lowercase() ?: return TerminalActionResult(listOf("uso: split <app>" to "err"))
                val app = AppId.entries.firstOrNull { it.name.lowercase() == target || it.shortTitle.lowercase() == target }
                if (app != null) TerminalActionResult(listOf("Dividiendo pantalla con ${app.title}..." to "ok"), commandEffect = TerminalEffect.SplitApp(app))
                else TerminalActionResult(listOf("app no encontrada: '$target'" to "err"))
            }
            "wifi", "bt", "data", "dnd", "torch", "hotspot", "loc" -> {
                val v = args.firstOrNull()?.lowercase()
                val on = v == "on" || v == "1" || v == "true"
                if (v != "on" && v != "off" && v != "1" && v != "0") {
                    TerminalActionResult(listOf("uso: $cmd on|off" to "err"))
                } else {
                    TerminalActionResult(listOf("Solicitando $cmd → ${if (on) "ON" else "OFF"}" to "info"), commandEffect = TerminalEffect.ToggleRadio(cmd, on))
                }
            }
            "brightness" -> {
                val pct = args.firstOrNull()?.toIntOrNull()?.coerceIn(5, 100)
                    ?: return TerminalActionResult(listOf("uso: brightness <5-100>" to "err"))
                TerminalActionResult(listOf("Brillo ajustado a $pct%" to "ok"), commandEffect = TerminalEffect.SetBrightness(pct))
            }
            "volume" -> {
                val pct = args.firstOrNull()?.toIntOrNull()?.coerceIn(0, 100)
                    ?: return TerminalActionResult(listOf("uso: volume <0-100>" to "err"))
                TerminalActionResult(listOf("Volumen ajustado a $pct%" to "ok"), commandEffect = TerminalEffect.SetVolume(pct))
            }
            "rotate" -> {
                val m = args.firstOrNull()?.lowercase() ?: "auto"
                if (m in listOf("auto", "portrait", "landscape")) {
                    TerminalActionResult(listOf("Rotación de sistema → $m" to "ok"), commandEffect = TerminalEffect.SetRotation(m))
                } else TerminalActionResult(listOf("uso: rotate auto|portrait|landscape" to "err"))
            }
            "screenshot" -> TerminalActionResult(
                listOf("MediaProjection: requiere consentimiento por sesión (API ${caps.api.code}). Captura simulada guardada en Galería." to "warn")
            )
            "linux" -> when (args.firstOrNull() ?: "status") {
                "start" -> TerminalActionResult(listOf("Iniciando contenedor Debian..." to "ok"), commandEffect = TerminalEffect.LinuxToggle(true))
                "stop" -> TerminalActionResult(listOf("Deteniendo contenedor Debian..." to "warn"), commandEffect = TerminalEffect.LinuxToggle(false))
                else -> TerminalActionResult(listOf("Debian 13: ${if (state.engineRunning) "activo" else "detenido"} · motor=${priv.engineLabel.text}" to "info"))
            }
            "press" -> {
                val w = args.firstOrNull()?.lowercase() ?: ""
                val preset = when {
                    w.contains("cinta") -> WallpaperPreset.CINTAS
                    w.contains("circ") -> WallpaperPreset.CIRCUITO
                    w.contains("amb") -> WallpaperPreset.AMBAR
                    w.contains("ind") -> WallpaperPreset.INDIGO
                    else -> WallpaperPreset.OCASO
                }
                TerminalActionResult(listOf("Fondo cambiado a ${preset.title}" to "ok"), commandEffect = TerminalEffect.SetWallpaper(preset))
            }
            "ping" -> {
                val host = args.firstOrNull() ?: "localhost"
                TerminalActionResult(
                    listOf(
                        "PING $host (127.0.0.1): 56 data bytes" to "info",
                        "64 bytes from $host: icmp_seq=1 ttl=64 time=1.24 ms" to "out",
                        "64 bytes from $host: icmp_seq=2 ttl=64 time=1.08 ms" to "out",
                        "2 packets transmitted, 2 received, 0% packet loss" to "ok"
                    )
                )
            }
            "sudo" -> if (priv.uid == 0) {
                execute(args.joinToString(" "), state)
            } else {
                TerminalActionResult(listOf("sudo: uid=${priv.uid} no es root. Ejecuta 'su' o vincula Shizuku root." to "err"))
            }
            else -> TerminalActionResult(
                listOf("bash: $cmd: orden no encontrada. Prueba 'help'." to "err")
            )
        }
    }

    private fun handleApt(args: List<String>, state: LauncherUiState): TerminalActionResult {
        val sub = args.firstOrNull() ?: "list"
        val target = args.getOrNull(1)
        return when (sub) {
            "update" -> TerminalActionResult(
                listOf("Actualizando índices de ${state.config.aptMirror}..." to "info"),
                commandEffect = TerminalEffect.UpdatePkgs
            )
            "upgrade" -> TerminalActionResult(
                listOf("Actualizando paquetes con nueva versión..." to "info"),
                commandEffect = TerminalEffect.UpdatePkgs
            )
            "list" -> {
                val onlyInst = args.contains("--installed")
                val list = state.packages.filter { !onlyInst || it.installed }
                TerminalActionResult(list.map {
                    "${it.name.padEnd(16)} ${it.ver.padEnd(10)} ${if (it.installed) "[instalado]" else "           "} need=${it.need}" to if (it.need == 2) "warn" else "out"
                })
            }
            "search" -> {
                val q = target?.lowercase() ?: ""
                val list = state.packages.filter { it.name.contains(q, true) || it.desc.contains(q, true) }
                if (list.isEmpty()) TerminalActionResult(listOf("Sin resultados para '$q'" to "warn"))
                else TerminalActionResult(list.map { "${it.name}/${it.ver} — ${it.desc}" to "out" })
            }
            "show" -> {
                val p = state.packages.firstOrNull { it.name == target }
                    ?: return TerminalActionResult(listOf("E: No se encontró el paquete '$target'" to "err"))
                TerminalActionResult(
                    listOf(
                        "Package: ${p.name}" to "info",
                        "Version: ${p.ver}${p.newVer?.let { " -> $it" } ?: ""}" to "out",
                        "Size: ${p.sizeMb} MB · Category: ${p.cat} · Need: ${p.need}" to "out",
                        "Description: ${p.desc}" to "out"
                    )
                )
            }
            "install" -> {
                if (target == null) TerminalActionResult(listOf("E: Indica el paquete a instalar" to "err"))
                else TerminalActionResult(listOf("Solicitando instalación de $target..." to "info"), commandEffect = TerminalEffect.InstallPkg(target))
            }
            "remove" -> {
                if (target == null) TerminalActionResult(listOf("E: Indica el paquete a desinstalar" to "err"))
                else TerminalActionResult(listOf("Desinstalando $target..." to "warn"), commandEffect = TerminalEffect.RemovePkg(target))
            }
            else -> TerminalActionResult(listOf("uso: apt list|search|show|install|remove|update|upgrade" to "err"))
        }
    }

    private fun resolvePath(cwd: String, raw: String): String {
        val base = if (raw.startsWith("/")) raw else if (cwd == "/") "/$raw" else "$cwd/$raw"
        val stack = mutableListOf<String>()
        base.split("/").forEach { seg ->
            when (seg) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                else -> stack.add(seg)
            }
        }
        return "/" + stack.joinToString("/")
    }

    fun directChildren(dir: String, nodes: List<FsNode>): List<FsNode> {
        val norm = if (dir == "/") "/" else dir.trimEnd('/')
        return nodes.filter { node ->
            if (node.path == norm) false
            else {
                val parent = node.path.substringBeforeLast('/').ifEmpty { "/" }
                parent == norm
            }
        }.sortedWith(compareByDescending<FsNode> { it.isDir }.thenBy { it.name })
    }
}
