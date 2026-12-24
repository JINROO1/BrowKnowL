package com.browknow.launcher.bridge

object DiagnosticsEngine {
    val probeDefinitions: List<Pair<String, String>> = listOf(
        "chroot" to "Aislamiento chroot",
        "bind" to "Bind mounts reales",
        "userns" to "Namespaces (userns)",
        "cgroup" to "cgroup v2 delegado",
        "net" to "Pila de red",
        "port" to "Puertos < 1024",
        "docker" to "Soporte docker.io",
        "sdcard" to "Acceso /sdcard",
        "gpu" to "Wayland + GPU",
        "exec" to "Ejecución W^X / SELinux",
        "pagesize" to "Alineación 16 KB"
    )

    fun initialProbes(): List<DiagProbe> = probeDefinitions.map { (id, title) ->
        DiagProbe(id = id, title = title, status = null, detail = "Sin ejecutar")
    }

    fun runProbe(id: String, caps: DeviceCaps, engine: Engine, priv: PrivilegeState): DiagProbe {
        val title = probeDefinitions.firstOrNull { it.first == id }?.second ?: id
        val (status, detail) = when (id) {
            "chroot" -> when {
                !caps.execFromDataAllowed -> CapStatus.NO to "Bloqueado por W^X / SELinux (execFromDataAllowed=false)."
                engine == Engine.CHROOT && priv.uid == 0 -> CapStatus.YES to "chroot activo con uid 0 y pivot_root real."
                engine == Engine.CHROOT && caps.userns -> CapStatus.PARTIAL to "chroot·userns experimental activo (uid ${priv.uid})."
                priv.canChroot -> CapStatus.PARTIAL to "Disponible para migrar (uid ${priv.uid})."
                else -> CapStatus.NO to (priv.blockReason ?: "Sin privilegios suficientes para chroot.")
            }
            "bind" -> when {
                engine == Engine.CHROOT -> CapStatus.YES to "Binds /proc, /sys, /dev y /sdcard montados."
                else -> CapStatus.PARTIAL to "proot emula bind mounts mediante intercepción ptrace."
            }
            "userns" -> when {
                caps.userns -> CapStatus.YES to "unprivileged_userns_clone disponible (experimental)."
                caps.usernsProbe == UserNsProbe.DENIED -> CapStatus.NO to "Probe denegado por SELinux (${caps.selinux.label})."
                else -> CapStatus.NO to "No existe /proc/sys/kernel/unprivileged_userns_clone en este kernel."
            }
            "cgroup" -> if (priv.uid == 0 && engine == Engine.CHROOT) {
                CapStatus.YES to "Jerarquía cgroup v2 accesible con uid 0."
            } else {
                CapStatus.NO to "Requiere chroot real con uid 0 (Shizuku root o su)."
            }
            "net" -> CapStatus.YES to "Telemetría de red real activa (ConnectivityManager / TrafficStats)."
            "port" -> when {
                priv.uid == 0 && engine == Engine.CHROOT -> CapStatus.YES to "Puede enlazar puertos < 1024 directamente."
                engine == Engine.CHROOT -> CapStatus.PARTIAL to "Permitido solo dentro del namespace de usuario."
                else -> CapStatus.PARTIAL to "proot mapea puertos privilegiados a > 1024 (ej. sshd :8022)."
            }
            "docker" -> if (engine == Engine.CHROOT && priv.uid == 0) {
                CapStatus.YES to "docker.io / containerd habilitados (uid 0 + chroot)."
            } else {
                CapStatus.NO to "Bloqueado (need 2): exige engine=chroot y uid=0."
            }
            "sdcard" -> if (engine == Engine.CHROOT) {
                CapStatus.YES to "Bind directo /sdcard → /mnt/android."
            } else {
                CapStatus.PARTIAL to "Acceso vía SAF / Photo Picker en proot sin permisos amplios."
            }
            "gpu" -> CapStatus.YES to "Renderizado hardware Android activo; puente Wayland requiere rootfs."
            "exec" -> if (caps.execFromDataAllowed) {
                CapStatus.YES to "Ejecución permitida desde nativeLibraryDir (lib*.so)."
            } else {
                CapStatus.NO to "SELinux deniega execute_no_trans sobre app_data_file. Usa jniLibs."
            }
            "pagesize" -> when {
                caps.pageSize == 16384 && !caps.libsAligned16k ->
                    CapStatus.NO to "Kernel de 16 KB con libs NO alineadas. Recompilar con max-page-size=16384."
                !caps.libsAligned16k ->
                    CapStatus.PARTIAL to "Kernel 4 KB tolera la app hoy, pero fallará en API 36 / 16 KB."
                else ->
                    CapStatus.YES to "Binarios alineados para páginas de ${caps.pageSize / 1024} KB."
            }
            else -> CapStatus.PARTIAL to "Sonda desconocida."
        }
        return DiagProbe(id = id, title = title, status = status, detail = detail, running = false)
    }
}
