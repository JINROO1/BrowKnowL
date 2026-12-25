package com.browknow.launcher.bridge

object SeedData {
    val packages: List<DebianPkg> = listOf(
        DebianPkg("neofetch", "7.1.0-2", 0.4f, "Sistema", "Información del sistema en ASCII con tema dual.", 1, true, need = 0, pop = 92),
        DebianPkg("htop", "3.3.0-1", 1.2f, "Sistema", "Monitor interactivo de procesos y CPU por núcleo.", 2, true, newVer = "3.3.0-2", need = 0, pop = 95),
        DebianPkg("git", "2.45.2-1", 38.6f, "Desarrollo", "Control de versiones distribuido.", 6, true, need = 0, pop = 99),
        DebianPkg("python3", "3.12.4-1", 92.4f, "Lenguajes", "Intérprete Python 3.12 arm64.", 8, true, need = 0, pop = 98),
        DebianPkg("nodejs", "22.6.0-1", 64.1f, "Lenguajes", "Entorno JavaScript V8 LTS.", 4, false, need = 0, pop = 89),
        DebianPkg("rustc", "1.81.0-1", 210.8f, "Lenguajes", "Compilador Rust para el núcleo browknow-core.", 5, true, need = 0, pop = 86),
        DebianPkg("cargo", "1.81.0-1", 42.3f, "Desarrollo", "Gestor de paquetes y compilación Rust.", 3, true, need = 0, pop = 85),
        DebianPkg("clang", "18.1.8-1", 320.5f, "Desarrollo", "Compilador C/C++ LLVM 18.", 12, false, need = 0, pop = 78),
        DebianPkg("ffmpeg", "7.0.2-1", 58.9f, "Multimedia", "Conversor y procesador de audio/vídeo.", 14, false, need = 0, pop = 91),
        DebianPkg("nginx", "1.26.2-1", 6.4f, "Red", "Servidor HTTP y proxy inverso ligero.", 3, false, need = 0, pop = 84),
        DebianPkg("openssh-server", "9.8p1-1", 4.2f, "Red", "Daemon SSH escuchando en puerto 8022.", 4, true, need = 0, pop = 94),
        DebianPkg("tmux", "3.4-1", 1.1f, "Utilidades", "Multiplexor de sesiones de terminal.", 2, true, need = 0, pop = 93),
        DebianPkg("vim", "9.1.0-1", 18.7f, "Utilidades", "Editor modal de texto para consola.", 3, true, newVer = "9.1.0-2", need = 0, pop = 90),
        DebianPkg("curl", "8.9.1-1", 2.3f, "Red", "Cliente HTTP/HTTPS/FTP por línea de comandos.", 2, true, need = 0, pop = 97),
        DebianPkg("zsh", "5.9-1", 8.9f, "Utilidades", "Shell extensible con completado avanzado.", 2, false, need = 0, pop = 81),
        DebianPkg("nmap", "7.95-1", 22.4f, "Red", "Escáner de puertos y auditoría de red local.", 3, false, need = 0, pop = 74),
        DebianPkg("docker.io", "26.1.4-1", 148.2f, "Sistema", "Motor de contenedores; exige chroot real y uid 0 (cgroups v2).", 11, false, need = 2, pop = 96),
        DebianPkg("postgresql", "16.4-1", 96.7f, "Datos", "Base de datos relacional PostgreSQL 16.", 9, false, need = 0, pop = 80),
        DebianPkg("sqlite3", "3.46.0-1", 5.8f, "Datos", "Motor SQL embebido de alto rendimiento.", 1, true, need = 0, pop = 88),
        DebianPkg("mpv", "0.38.0-1", 24.6f, "Multimedia", "Reproductor multimedia Wayland/GPU.", 15, false, need = 0, pop = 79),
        DebianPkg("ufw", "0.36.2-1", 1.9f, "Red", "Cortafuegos netfilter; requiere uid 0 para iptables/nftables.", 3, false, need = 2, pop = 76),
        DebianPkg("systemd", "256.5-1", 36.2f, "Sistema", "Gestor PID 1 real y servicios; requiere chroot con uid 0.", 10, false, need = 2, pop = 87),
        DebianPkg("build-essential", "12.10", 112.4f, "Desarrollo", "Metapaquete gcc/g++/make/dpkg-dev.", 9, true, newVer = "12.11", need = 0, pop = 83)
    )

    val fsNodes: List<FsNode> = listOf(
        FsNode("/", "/", true, "-", "drwxr-xr-x"),
        FsNode("/home", "home", true, "-", "drwxr-xr-x"),
        FsNode("/home/browknow", "browknow", true, "-", "drwxr-x---"),
        FsNode("/home/browknow/proyectos", "proyectos", true, "-", "drwxr-xr-x"),
        FsNode("/home/browknow/proyectos/browknow-core", "browknow-core", true, "-", "drwxr-xr-x"),
        FsNode(
            "/home/browknow/proyectos/browknow-core/main.rs",
            "main.rs",
            false,
            "1.4 KB",
            "-rw-r--r--",
            """
            // browknow-core · Árbol de decisión de privilegios (§6)
            pub enum PrivTier { None, ShizukuAdb, ShizukuRoot, Root }
            pub enum Runtime { Proot, Chroot, ChrootUserns }

            pub fn resolve_tier(root_ok: bool, shz_bound: bool, shz_root: bool) -> PrivTier {
                match (root_ok, shz_bound, shz_root) {
                    (true, _, _) => PrivTier::Root,
                    (false, true, true) => PrivTier::ShizukuRoot,
                    (false, true, false) => PrivTier::ShizukuAdb,
                    _ => PrivTier::None,
                }
            }

            pub fn can_chroot(uid: u32, userns: bool, adv_prot: bool) -> bool {
                !adv_prot && (uid == 0 || userns)
            }
            """.trimIndent()
        ),
        FsNode(
            "/home/browknow/proyectos/browknow-core/Cargo.toml",
            "Cargo.toml",
            false,
            "412 B",
            "-rw-r--r--",
            """
            [package]
            name = "browknow-core"
            version = "3.0.0"
            edition = "2021"

            [lib]
            crate-type = ["cdylib", "rlib"]

            # Fase 2: enlazar con -Wl,-z,max-page-size=16384
            [dependencies]
            nix = { version = "0.29", features = ["mount", "sched"] }
            tokio = { version = "1", features = ["rt-multi-thread"] }
            """.trimIndent()
        ),
        FsNode("/home/browknow/descargas", "descargas", true, "-", "drwxr-xr-x"),
        FsNode(
            "/home/browknow/notas.md",
            "notas.md",
            false,
            "620 B",
            "-rw-r--r--",
            """
            # BrowKnow Launcher v3
            - Verificar alineación 16 KB en libs nativas (.so).
            - En Fase 2: binarios como lib*.so en jniLibs (W^X).
            - Android 16 ignora opt-out edge-to-edge y orientación fija.
            """.trimIndent()
        ),
        FsNode(
            "/home/browknow/launcher.toml",
            "launcher.toml",
            false,
            "348 B",
            "-rw-r--r--",
            """
            [runtime]
            default_engine = "proot"
            auto_revert = true
            rootfs_dir = "no_backup/debian-13-arm64"

            [platform]
            target_sdk = 36
            predictive_back = true
            edge_to_edge = true
            """.trimIndent()
        ),
        FsNode(
            "/home/browknow/.bashrc",
            ".bashrc",
            false,
            "294 B",
            "-rw-r--r--",
            """
            export LANG=es_ES.UTF-8
            export TERM=xterm-256color
            export WAYLAND_DISPLAY=wayland-0
            alias ll='ls -l'
            alias bk='neofetch'
            """.trimIndent()
        ),
        FsNode("/etc", "etc", true, "-", "drwxr-xr-x"),
        FsNode(
            "/etc/os-release",
            "os-release",
            false,
            "245 B",
            "-rw-r--r--",
            """
            PRETTY_NAME="Debian GNU/Linux 13 (trixie) · BrowKnow"
            NAME="Debian GNU/Linux"
            VERSION_ID="13"
            VERSION="13 (trixie)"
            ID=debian
            HOME_URL="https://www.debian.org/"
            """.trimIndent()
        ),
        FsNode(
            "/etc/hosts",
            "hosts",
            false,
            "118 B",
            "-rw-r--r--",
            "127.0.0.1 localhost browknow\n::1 localhost ip6-localhost"
        ),
        FsNode(
            "/etc/apt",
            "apt",
            true,
            "-",
            "drwxr-xr-x"
        ),
        FsNode(
            "/etc/apt/sources.list",
            "sources.list",
            false,
            "172 B",
            "-rw-r--r--",
            "deb https://deb.debian.org/debian trixie main contrib non-free-firmware\ndeb https://security.debian.org/debian-security trixie-security main"
        ),
        FsNode("/var", "var", true, "-", "drwxr-xr-x"),
        FsNode("/var/log", "log", true, "-", "drwxr-xr-x"),
        FsNode(
            "/var/log/engine.log",
            "engine.log",
            false,
            "540 B",
            "-rw-r--r--",
            "[00:00:01] browknow-core JNI inicializado\n[00:00:02] motor activo: proot · uid=10241\n[00:00:02] puente Android conectado\n[00:00:03] probe userns: kernel Android"
        ),
        FsNode("/sdcard", "sdcard", true, "-", "drwxrwx---"),
        FsNode("/sdcard/DCIM", "DCIM", true, "-", "drwxrwx---"),
        FsNode("/sdcard/Download", "Download", true, "-", "drwxrwx---"),
        FsNode("/sdcard/Music", "Music", true, "-", "drwxrwx---"),
        FsNode("/tmp", "tmp", true, "-", "drwxrwxrwt")
    )

    val processes: List<SysProcess> = listOf(
        SysProcess(1, "rust-core", "browknow", 2.4f, 48.2f, "S"),
        SysProcess(42, "proot-init", "browknow", 4.1f, 34.5f, "S"),
        SysProcess(118, "wayland-bridge", "browknow", 6.2f, 92.4f, "R"),
        SysProcess(204, "launcher-shell", "browknow", 5.8f, 168.0f, "S"),
        SysProcess(311, "bash", "browknow", 0.3f, 8.4f, "S"),
        SysProcess(402, "sshd", "browknow", 0.2f, 11.6f, "S"),
        SysProcess(488, "android-bridge", "browknow", 1.9f, 52.0f, "S"),
        SysProcess(640, "tmux", "browknow", 0.4f, 9.2f, "S")
    )

    val services: List<SysService> = listOf(
        SysService("sshd", "sshd", ":8022", true, "Servidor SSH para acceso remoto al contenedor"),
        SysService("wayland", "wayland-bridge", "wayland-0", true, "Compositor Wayland hacia superficie Android"),
        SysService("pulse", "pulseaudio", "unix", true, "Puente de audio Linux → AudioTrack"),
        SysService("cron", "cron", "-", false, "Tareas programadas periódicas")
    )

    val capabilities: List<CapabilityRow> = listOf(
        CapabilityRow("Bind mounts reales", CapStatus.PARTIAL, CapStatus.YES, CapStatus.YES, "proot emula en userspace; chroot monta directamente."),
        CapabilityRow("Namespaces (unshare)", CapStatus.NO, CapStatus.YES, CapStatus.PARTIAL, "userns depende del kernel Android (normalmente desactivado)."),
        CapabilityRow("cgroup v2 delegado", CapStatus.NO, CapStatus.YES, CapStatus.NO, "Exige uid 0 para jerarquía de recursos."),
        CapabilityRow("docker.io / containerd", CapStatus.NO, CapStatus.YES, CapStatus.NO, "Requiere CAP_SYS_ADMIN y cgroups reales."),
        CapabilityRow("systemd como PID 1", CapStatus.NO, CapStatus.YES, CapStatus.PARTIAL, "PID 1 completo solo con chroot uid 0."),
        CapabilityRow("Puertos < 1024", CapStatus.PARTIAL, CapStatus.YES, CapStatus.PARTIAL, "proot mapea puertos privilegiados a > 1024."),
        CapabilityRow("iptables / nftables", CapStatus.NO, CapStatus.YES, CapStatus.NO, "Control de red del kernel requiere root."),
        CapabilityRow("Acceso a /sdcard", CapStatus.PARTIAL, CapStatus.YES, CapStatus.YES, "En Fase 2 sin privilegios se usa SAF/Photo Picker."),
        CapabilityRow("Wayland + GPU", CapStatus.YES, CapStatus.YES, CapStatus.YES, "Las apps gráficas Linux corren vía Wayland/X11, nunca APKs."),
        CapabilityRow("Rendimiento nativo", CapStatus.PARTIAL, CapStatus.YES, CapStatus.YES, "proot ≈ 65–75 % por ptrace; chroot sin sobrecarga."),
        CapabilityRow("Sobrevive al reinicio", CapStatus.YES, CapStatus.PARTIAL, CapStatus.PARTIAL, "ADB muere al reiniciar; chroot requiere re-mount."),
        CapabilityRow("Menor riesgo", CapStatus.YES, CapStatus.PARTIAL, CapStatus.YES, "proot aísla sin conceder uid 0 global.")
    )

    val notifications: List<NotificationItem> = listOf(
        NotificationItem("n1", AppId.ENGINE, "Núcleo browknow-core activo", "Motor híbrido Android + Linux con JNI nativo", "Ahora"),
        NotificationItem("n2", AppId.MESSAGES, "Elena · Arquitectura", "¿Probaste el reflujo en 1024×600 y API 36?", "Hace 4 min"),
        NotificationItem("n3", AppId.PACKAGES, "3 actualizaciones APT", "htop, vim y build-essential listos para actualizar", "Hace 18 min")
    )

    val notes: List<NoteItem> = listOf(
        NoteItem(
            "note1",
            "Checklist Android 16 (API 36)",
            "• Edge-to-edge obligatorio sin opt-out.\n• Sin orientación fija ni maxAspectRatio en >= 600 dp.\n• Predictive back con OnBackInvokedDispatcher.\n• Binarios nativos alineados a 16 KB (-Wl,-z,max-page-size=16384).",
            "Hoy 09:12"
        ),
        NoteItem(
            "note2",
            "Mitigación W^X / SELinux",
            "Desde target 29 no se permite exec() en app_data_file. En Fase 2 los binarios deben empaquetarse como lib*.so en jniLibs y ejecutarse desde nativeLibraryDir. El rootfs es solo datos.",
            "Ayer 21:40"
        )
    )

    val photos: List<PhotoItem> = listOf(
        PhotoItem("p1", "Ocaso dual · Núcleo", 0, "Ayer 19:45"),
        PhotoItem("p2", "Circuito Debian 13", 1, "Hace 2 días"),
        PhotoItem("p3", "Órbita Shizuku", 2, "Hace 5 días")
    )

    val tracks: List<MusicTrack> = listOf(
        MusicTrack("t1", "Kernel Nocturno", "Sora & Los Daemons", 214, 0),
        MusicTrack("t2", "Cintas de Petróleo", "Debian Synth", 186, 1),
        MusicTrack("t3", "Señal de Órbita", "Shizuku Wave", 242, 2),
        MusicTrack("t4", "Zero Privilege", "Userspace Collective", 198, 3)
    )

    val threads: List<MessageThread> = listOf(
        MessageThread(
            "th1",
            "Elena · Arquitectura",
            "Especialista Android 16",
            1,
            listOf(
                ChatMessage("m1", false, "Ya quedó el contrato PlatformBridge aislado de la UI.", "09:18"),
                ChatMessage("m2", true, "Genial. Ahora probamos Shizuku ADB con userns=false y luego root.", "09:20"),
                ChatMessage("m3", false, "¿Probaste el reflujo en 1024×600 y API 36?", "09:24")
            )
        ),
        MessageThread(
            "th2",
            "Bot Debian 13",
            "Monitor del contenedor",
            1,
            listOf(
                ChatMessage("m4", false, "Servicio sshd activo en :8022. Rootfs en estado íntegro.", "08:55"),
                ChatMessage("m5", false, "Hay 3 paquetes con versión nueva en trixie.", "09:02")
            )
        )
    )

    val browserPages: List<BrowserPage> = listOf(
        BrowserPage(
            "bk://docs/android-16",
            "Guía Android 14 / 15 / 16",
            "Cambios clave de plataforma",
            "BrowKnow Launcher implementa las APIs y requisitos reales de Android 14–16+ (targetSdk 37) sin ocultar límites.",
            listOf(
                "Edge-to-edge obligatorio con gestión manual de WindowInsets.",
                "Predictive back nativo y BackHandler en cada pantalla secundaria.",
                "Binarios nativos ELF alineados a 16 KB (0x4000) con mitigación W^X.",
                "Foreground Service specialUse con notificación bilingüe justificada."
            )
        ),
        BrowserPage(
            "bk://docs/privilege-model",
            "Modelo de privilegios",
            "Estándar (proot) · ADB · Shizuku · Root",
            "Las apps Android se lanzan mediante intents y widgets reales (AppWidgetHost); Linux corre aislado con proot o chroot y VNC integrado.",
            listOf(
                "Estándar (proot): funciona sin root usando libproot.so 16 KB en userspace.",
                "ADB / Shizuku (uid 2000): DPI, wm size, Doze, congelar apps y DNS privado.",
                "Root (uid 0): chroot nativo, módulos /data/adb, RRO Monet y governor CPU."
            )
        ),
        BrowserPage(
            "bk://docs/architecture",
            "Arquitectura y funciones",
            "Kotlin + Jetpack Compose + Rust JNI",
            "Estación Android + Linux con Workspaces, servidor HTTP por QR, claves SSH biométricas, audio PulseAudio y UX bilingüe.",
            listOf(
                "Librerías nativas libbrowknow_core.so, libtalloc.so, libproot.so y libproot-loader.so.",
                "Mantén pulsado cualquier botón, chip o pestaña para ver ayuda contextual.",
                "Soporte automático y manual para Español e Inglés desde Ajustes → General."
            )
        )
    )

    val initialDock: List<AppId> = listOf(AppId.TERMINAL, AppId.MESSAGES, AppId.CAMERA, AppId.BROWSER)
    val initialHomeApps: List<AppId> = listOf(
        AppId.ENGINE, AppId.TERMINAL, AppId.DESKTOP, AppId.PACKAGES,
        AppId.FILES, AppId.MONITOR, AppId.SESSION, AppId.SETTINGS,
        AppId.SHIZUKU, AppId.CALC, AppId.NOTES, AppId.GALLERY,
        AppId.MUSIC, AppId.CLOCK, AppId.MESSAGES, AppId.CAMERA,
        AppId.BROWSER
    )
}
