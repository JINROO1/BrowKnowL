package com.browknow.launcher.platform

/**
 * Extended full-application English translation tables covering onboarding,
 * permissions audit, compliance checks, diagnostics probes, SeedData, APT,
 * files, VNC/X11, SystemUI tuner, privileged controller, and Studio panels.
 */
object AppTranslationsCatalog {

    val EXTENDED_ES_TO_EN: Map<String, String> = mapOf(
        // Onboarding Welcome & Steps
        "Tu launcher nativo con consola real, librerías W^X de 16 KB precompiladas y entorno Linux con proot." to
            "Your native launcher with a real console, prebuilt 16 KB W^X native libraries, and Linux via proot.",
        "Launcher predeterminado, notificaciones, brillo y acceso a uso." to
            "Default launcher, notifications, brightness, and usage stats access.",
        "Elige Estándar, Root (su) o Shizuku y selecciona proot o chroot." to
            "Choose Standard, Root (su), or Shizuku and select proot or chroot.",
        "Descarga Debian 13, Debian 12, Ubuntu 24.04 o Alpine con SHA-256." to
            "Download Debian 13, Debian 12, Ubuntu 24.04, or Alpine with SHA-256 verification.",
        "Elige fondo, color de acento, tema y widgets antes de entrar." to
            "Pick your wallpaper, accent color, theme, and widgets before entering.",
        "Motor y privilegio" to "Engine & privilege",
        "Fondo y widgets" to "Wallpaper & widgets",
        "Permisos concedidos" to "Permissions granted",
        "Sondeando hardware y librerías nativas..." to "Probing hardware and native libraries...",
        "Terminal híbrida" to "Hybrid terminal",
        "App Sesión y Motor" to "Session & Engine app",
        "Descarga, cambia o elimina distros Linux, importa archivos .tar/.tar.xz y prueba libproot.so cuando quieras." to
            "Download, switch, or remove Linux distros, import local .tar/.tar.xz archives, and test libproot.so anytime.",
        "Puedes volver a abrir este asistente, ajustar permisos o personalizar widgets desde Ajustes → General." to
            "You can reopen this wizard, adjust permissions, or customize widgets from Settings → General.",
        "Revisa el resumen de tu configuración inicial y las guías rápidas de uso." to
            "Review your initial setup summary and quick start guides.",
        "Omitido (disponible en Sesión)" to "Skipped (available in Session)",
        "Error exportando ZIP RRO" to "Error exporting RRO ZIP",
        "Apariencia y fondo" to "Appearance & wallpaper",
        "Elige cómo ejecutará comandos el entorno Linux: sin privilegios con proot (recomendado en dispositivos sin root), o elevando con Shizuku / Root para habilitar chroot nativo." to
            "Choose how Linux executes commands: unprivileged with proot (recommended without root), or elevated via Shizuku / Root to enable native chroot.",
        "Elige una distro oficial de images.linuxcontainers.org para descargar con verificación SHA-256, importa un .tar/.tar.xz local o continúa y hazlo luego desde Sesión." to
            "Pick an official distro from images.linuxcontainers.org with SHA-256 verification, import a local .tar/.tar.xz, or skip and install later from Session.",
        "Error instalando módulo RRO" to "Error installing RRO module",
        "Foto propia" to "Custom photo",
        "Funciona sin root ni Shizuku con las librerías 16 KB precompiladas en el APK." to
            "Works without root or Shizuku using 16 KB prebuilt libraries bundled in the APK.",
        "Módulo browknow-systemui-rro.zip incluido en assets para personalizar SystemUI (Android 12–16) y persistir Monet, blur y tiles." to
            "Bundled browknow-systemui-rro.zip module in assets to theme SystemUI (Android 12–16) and persist Monet, blur, and tiles across reboots.",
        "No requiere root ni Shizuku. Ejecuta Linux aislado con libproot.so (16 KB W^X)." to
            "No root or Shizuku required. Runs isolated Linux with libproot.so (16 KB W^X).",
        "No se encontró binario su ejecutable en rutas estándar (Magisk / KernelSU)." to
            "No executable su binary found in standard paths (Magisk / KernelSU).",
        "Podrás reordenarlos y cambiar su ancho (1/1 o 1/2) desde Ajustes." to
            "You can reorder widgets and toggle full (1/1) or half (1/2) width in Settings.",
        "Primero concede los permisos estándar (notificaciones, ubicación, Bluetooth y cámara). Después activa los permisos especiales en Android con un toque." to
            "First grant standard permissions (notifications, location, Bluetooth, and camera). Then enable Android special permissions in one tap.",
        "Privilegios suficientes para chroot nativo con máximo rendimiento." to
            "Sufficient privileges for native chroot at maximum performance.",
        "Privilegios y motor Linux" to "Privileges & Linux engine",
        "Requiere Root (uid 0) o Shizuku ADB + userns." to "Requires Root (uid 0) or Shizuku ADB + userns.",
        "Root (su · uid 0)" to "Root (su · uid 0)",
        "Shizuku no está instalado en este dispositivo. Puedes instalarlo luego desde sideload y volver a Ajustes → Shizuku." to
            "Shizuku is not installed on this device. You can sideload it later and return to Settings → Shizuku.",
        "Usuario estándar (App UID)" to "Standard user (App UID)",
        "moe.shizuku.privileged.api detectado. Ábrelo o inicia el servicio por ADB inalámbrico o Root." to
            "moe.shizuku.privileged.api detected. Open it or start the service via Wireless ADB or Root.",
        "Los permisos estándar se solicitan automáticamente. Los permisos especiales de Android requieren confirmación manual en sus pantallas del sistema." to
            "Standard permissions are requested automatically. Special Android permissions require manual confirmation in system settings.",

        // PermissionAudit
        "Acceso a radios Bluetooth en Android 12–16." to "Access to Bluetooth radios on Android 12–16.",
        "Acceso a todos los archivos" to "All files access",
        "Alterna el modo No molestar del sistema." to "Toggles Android Do Not Disturb mode.",
        "Control real de brillo, rotación automática y tiempo de espera." to "Real control of brightness, auto-rotate, and screen timeout.",
        "Estadísticas de uso (Recientes)" to "Usage stats (Recents)",
        "Fotos, videos y música" to "Photos, videos & music",
        "Instalar paquetes externos" to "Install unknown apps",
        "Launcher predeterminado" to "Default launcher",
        "Lectura de estado Wi-Fi/SSID y controles de conectividad." to "Read Wi-Fi/SSID state and connectivity controls.",
        "Mantiene vivo el puente del contenedor Debian / Shizuku." to "Keeps the Debian / Shizuku container bridge alive.",
        "Modificar ajustes del sistema" to "Modify system settings",
        "Mostrar sobre otras apps" to "Display over other apps",
        "Muestra avisos reales del teléfono en el panel rápido y widget." to "Displays real phone notifications in Quick Settings and widgets.",
        "Muestra tus fotos, capturas, videos y audio reales en Galería y Música." to "Displays real photos, screenshots, videos, and audio in Gallery and Music.",
        "Necesario en Android para consultar apps recientes reales." to "Required by Android to query real recent apps.",
        "Opcional para visor; la linterna funciona sin este permiso." to "Optional for viewfinder; flashlight works without it.",
        "Permite HUD flotantes y ventanas auxiliares sobre otras apps." to "Allows floating HUDs and auxiliary windows over other apps.",
        "Permite al gestor de archivos, terminal, descargas y capturas leer y guardar directamente en /sdcard, DCIM, Pictures, Movies y Download." to
            "Allows the file manager, terminal, downloads, and screenshots to read/write directly in /sdcard, DCIM, Pictures, Movies, and Download.",
        "Permite que BrowKnow sea tu pantalla de inicio real al pulsar Home." to "Lets BrowKnow act as your default Home screen when pressing Home.",
        "Política No molestar" to "Do Not Disturb policy",
        "Requerido en Android 13–16 para progreso y servicio en primer plano." to "Required on Android 13–16 for progress updates and foreground service.",
        "Requerido para instalar Shizuku u otros APKs desde sideload." to "Required to install Shizuku or other sideloaded APKs.",
        "Servicio en primer plano (specialUse)" to "Foreground service (specialUse)",

        // DiagnosticsEngine & ComplianceEngine & PlatformModels
        "Acceso vía SAF / Photo Picker en proot sin permisos amplios." to "Access via SAF / Photo Picker in proot without broad permissions.",
        "Bloqueado por W^X / SELinux (execFromDataAllowed=false)." to "Blocked by W^X / SELinux (execFromDataAllowed=false).",
        "Ejecución W^X / SELinux" to "W^X / SELinux Execution",
        "Ejecución permitida desde nativeLibraryDir (lib*.so)." to "Execution allowed from nativeLibraryDir (lib*.so).",
        "Jerarquía cgroup v2 accesible con uid 0." to "cgroup v2 hierarchy accessible with uid 0.",
        "Kernel 4 KB tolera la app hoy, pero fallará en API 36 / 16 KB." to "4 KB kernel tolerates it today, but will fail on API 36 / 16 KB.",
        "Kernel de 16 KB con libs NO alineadas. Recompilar con max-page-size=16384." to
            "16 KB kernel with unaligned libs. Rebuild with max-page-size=16384.",
        "No existe /proc/sys/kernel/unprivileged_userns_clone en este kernel." to
            "/proc/sys/kernel/unprivileged_userns_clone does not exist in this kernel.",
        "Permitido solo dentro del namespace de usuario." to "Allowed only inside the user namespace.",
        "Pila de red" to "Network stack",
        "Puede enlazar puertos < 1024 directamente." to "Can bind privileged ports < 1024 directly.",
        "Puertos < 1024" to "Ports < 1024",
        "Renderizado hardware Android activo; puente Wayland requiere rootfs." to "Android hardware rendering active; Wayland bridge requires rootfs.",
        "Requiere chroot real con uid 0 (Shizuku root o su)." to "Requires real chroot with uid 0 (Shizuku root or su).",
        "SELinux deniega execute_no_trans sobre app_data_file. Usa jniLibs." to "SELinux denies execute_no_trans on app_data_file. Use jniLibs.",
        "Sin ejecutar" to "Not run",
        "Sin privilegios suficientes para chroot." to "Insufficient privileges for chroot.",
        "Telemetría de red real activa (ConnectivityManager / TrafficStats)." to "Live network telemetry active (ConnectivityManager / TrafficStats).",
        "unprivileged_userns_clone disponible (experimental)." to "unprivileged_userns_clone available (experimental).",
        "Advanced Protection activo: bloquea depuración USB y chroot; degradado a proot." to
            "Advanced Protection active: blocks USB debugging & chroot; downgraded to proot.",
        "Binario su presente, pero el acceso root no fue concedido." to "su binary present, but root access was not granted.",
        "Shizuku activo sin permiso concedido a BrowKnow Launcher." to "Shizuku running without permission granted to BrowKnow Launcher.",
        "Shizuku instalado pero detenido. Inícialo por ADB o con root." to "Shizuku installed but stopped. Start it via ADB or root.",
        "Sin root ni Shizuku instalados. Instala Shizuku o concede su." to "Neither root nor Shizuku installed. Install Shizuku or grant su.",
        "uid 2000 carece de CAP_SYS_CHROOT y el kernel no expone unprivileged_userns_clone." to
            "uid 2000 lacks CAP_SYS_CHROOT and kernel does not expose unprivileged_userns_clone.",

        // HomeWidgetModels
        "API, pageSize 4K/16K y estado W^X" to "API, 4K/16K pageSize & W^X status",
        "Anillo de privilegio, motor y botón Iniciar/Detener" to "Privilege ring, engine & Start/Stop button",
        "Cambiar o aplicar fondo del sistema en un toque" to "Change or apply system wallpaper in one tap",
        "Fondo rápido" to "Quick wallpaper",
        "Hora grande, fecha, API y barra ⌘K" to "Large clock, date, API & ⌘K bar",
        "Notificaciones reales vía NotificationListener" to "Live notifications via NotificationListener",
        "Núcleo dual" to "Dual core",
        "Porcentaje real, carga y memoria usada" to "Live battery level, charging & memory usage",
        "Reloj y búsqueda" to "Clock & Search",
        "Uso real del dispositivo / rootfs" to "Live device / rootfs storage usage",
        "Wi-Fi, Bluetooth, Linterna, DND y Ajustes" to "Wi-Fi, Bluetooth, Torch, DND & Settings",

        // Apps & UI screens
        "Concede acceso a cámara y micrófono para usar el visor en vivo." to "Grant camera and microphone access to use the live viewfinder.",
        "Error al iniciar CameraX" to "Failed to start CameraX",
        "FOTO · DCIM" to "PHOTO · DCIM",
        "No se detectó cámara disponible en el dispositivo" to "No camera detected on this device",
        "Permiso de cámara requerido" to "Camera permission required",
        "Visor CameraX en vivo" to "Live CameraX viewfinder",
        "Aviso: vía chroot·userns experimental, dependiente del kernel." to "Warning: chroot·userns mode is experimental and kernel-dependent.",
        "El arranque por ADB inalámbrico (uid 2000) muere al reiniciar; con root (uid 0) persiste." to
            "Wireless ADB (uid 2000) stops on reboot; root (uid 0) persists.",
        "Entorno del kernel, W^X y librerías nativas" to "Kernel environment, W^X & native libraries",
        "Nota: las apps Android se lanzan por intents y nunca se ejecutan dentro de Debian." to
            "Note: Android apps launch via intents and never run inside Debian.",
        "Permite uid 0, chroot real, bind mounts, docker.io, ufw y systemd." to "Grants uid 0, real chroot, bind mounts, docker.io, ufw & systemd.",
        "Registro de última migración" to "Last migration log",
        "Ruta de elevación" to "Elevation path",
        "Buscar en esta carpeta..." to "Search in this folder...",
        "Falta permiso de todos los archivos" to "All files access missing",
        "Más acciones" to "More actions",
        "No se pudo decodificar la imagen." to "Could not decode image.",
        "Permisos (chmod)" to "Permissions (chmod)",
        "Permisos chmod" to "chmod Permissions",
        "Sin permiso de lectura en este directorio" to "No read permission in this directory",
        "Diagnósticos y registros" to "Diagnostics & logs",
        "Error al exportar respaldo JSON." to "Error exporting JSON backup.",
        "Guarda pantallas, gestos, cuadrícula, atajos, snippets y perfiles VNC (sin contraseñas)." to
            "Saves Home pages, gestures, grid, shortcuts, snippets, and VNC profiles (without passwords).",
        "Limpiando caché APT y paquetes huérfanos..." to "Cleaning APT cache and orphan packages...",
        "No se pudo abrir el archivo" to "Could not open file",
        "No se pudo leer el archivo" to "Could not read file",
        "Registro de cierres limpiado." to "Crash log cleared.",
        "Registros copiados al portapapeles." to "Logs copied to clipboard.",
        "Sin cierres inesperados registrados." to "No crashes recorded.",
        "Vacío" to "Empty",
        "Últimas líneas de /tmp/xvnc.log:" to "Last lines of /tmp/xvnc.log:",
        "Apariencia del inicio y dock" to "Home & dock appearance",
        "Añade comandos Linux para ejecutarlos automáticamente al iniciar el escritorio o con un toque." to
            "Add Linux commands to auto-run on desktop launch or execute in one tap.",
        "Confirma para borrar la clave privada local" to "Confirm to delete the local private key",
        "Confirma tu identidad para crear el par de claves" to "Authenticate to generate the SSH key pair",
        "Crea perfiles para reenviar puertos remotos por SSH directamente en la Terminal." to
            "Create profiles to forward remote ports over SSH directly in Terminal.",
        "Escanea desde otro dispositivo en la misma red Wi-Fi" to "Scan from another device on the same Wi-Fi network",
        "Escaneando puertos locales..." to "Scanning local ports...",
        "Genera un par de claves SSH en almacenamiento privado de la app. La clave privada nunca se muestra ni se exporta." to
            "Generates an SSH key pair in private app storage. The private key is never displayed or exported.",
        "Par de claves SSH eliminado." to "SSH key pair deleted.",
        "Sin puertos TCP locales detectados ahora." to "No local TCP ports detected right now.",
        "Tecla (1 carácter)" to "Key (1 char)",
        "Al inicio" to "On startup",
        "El archivo /tmp/xvnc.log está vacío." to "File /tmp/xvnc.log is empty.",
        "Entorno de escritorio" to "Desktop environment",
        "Error al iniciar servidor X11" to "Failed to start X11 server",
        "Error preparando inicio X11/VNC" to "Failed preparing X11/VNC launch",
        "Escritorio Gráfico Linux (X11/VNC)" to "Linux Graphical Desktop (X11/VNC)",
        "Host o puerto inválido." to "Invalid host or port.",
        "Instala un rootfs Linux en Sesión primero." to "Install a Linux rootfs in Session first.",
        "Introduce un host y puerto válidos antes de guardar." to "Enter a valid host and port before saving.",
        "Ir a Sesión Linux" to "Go to Linux Session",
        "Las contraseñas nunca se guardan en el dispositivo. Compatible con RFB 3.3 / 3.7 / 3.8, Hextile, Zlib, RRE, CopyRect y portapapeles." to
            "Passwords are never stored on device. Supports RFB 3.3 / 3.7 / 3.8, Hextile, Zlib, RRE, CopyRect & clipboard.",
        "No hay binario Xtigervnc/Xvnc instalado. Reinstala la suite X11." to
            "Xtigervnc/Xvnc binary not installed. Reinstall the X11 desktop suite.",
        "No hay imagen de escritorio disponible aún." to "No desktop framebuffer image available yet.",
        "No se detectó el servidor VNC en :5901" to "VNC server was not detected on :5901",
        "No se pudo guardar la captura." to "Could not save screenshot.",
        "Notificación persistente" to "Persistent notification",
        "Nítido" to "Crisp",
        "Para iniciar un escritorio local en proot, primero instala Debian/Ubuntu en Sesión. También puedes conectar a un servidor VNC externo usando el cliente integrado." to
            "To launch a local desktop in proot, install Debian/Ubuntu in Session first. You can also connect to any external VNC server using the built-in client.",
        "Perfil VNC guardado (sin contraseña)" to "VNC profile saved (passwordless)",
        "Revisa el host y puerto VNC (1–65535)." to "Check VNC host and port (1–65535).",
        "Servidor X11 detenido desde la notificación" to "X11 server stopped from notification",
        "Sesión paralela" to "Parallel session",
        "Sin registro aún (/tmp/xvnc.log no existe)." to "No log yet (/tmp/xvnc.log does not exist).",
        "Sin salida registrada." to "No output recorded.",
        "Solo en primer plano" to "Foreground only",
        "VNC no respondió en :5901. Revisa el registro inferior." to "VNC did not respond on :5901. Check log below.",
        "[dpkg-fix] Iniciando comprobación y reparación..." to "[dpkg-fix] Starting check and repair...",
        "libproot.so no disponible" to "libproot.so unavailable",
        "Portapapeles de Android vacío" to "Android clipboard is empty",
        "Sin texto reciente desde X11" to "No recent text from X11",
        "Táctil" to "Touch",
        "Archivo local" to "Local file",
        "Guardar copia en DCIM/BrowKnow" to "Save copy to DCIM/BrowKnow",
        "No se encontraron elementos en MediaStore (concede acceso a Fotos/Videos o Todos los archivos)." to
            "No items found in MediaStore (grant Photos/Videos or All files access).",
        "Instala Debian/Ubuntu en Sesión para ejecutar dpkg y apt-get reales." to
            "Install Debian/Ubuntu in Session to run real dpkg and apt-get.",
        "Introduce el nombre exacto del paquete Debian/Ubuntu (ej. htop, python3, neofetch, tmux)." to
            "Enter the exact Debian/Ubuntu package name (e.g. htop, python3, neofetch, tmux).",
        "Conceder permiso especial" to "Grant special permission",
        "Congela/reactiva paquetes, fuerza detención, excluye de Doze o desinstala solo para usuario 0 (restaurable). Requiere Root o Shizuku." to
            "Freeze/unfreeze packages, force-stop, whitelist from Doze, or uninstall for user 0 (restorable). Requires Root or Shizuku.",
        "Energía" to "Power",
        "Requiere acceso Root (su) para leer y activar/desactivar módulos en /data/adb/modules." to
            "Requires Root (su) access to read and toggle modules in /data/adb/modules.",
        "Telemetría avanzada (dumpsys battery) disponible con Root o Shizuku." to
            "Advanced battery telemetry (dumpsys battery) available with Root or Shizuku.",
        "Todas las entradas se validan antes de ejecutarse (allow-list y regex estrictos). Incluye restauración segura de valores de fábrica." to
            "All inputs are validated before execution (strict allow-list & regex). Includes safe factory defaults restore.",
        "¿Restaurar resolución, DPI, escala de fuente, animaciones, desenfoque global, modo inmersivo, ahorro, DNS y paleta Monet a sus valores predeterminados?" to
            "Restore resolution, DPI, font scale, animations, global blur, immersive mode, battery saver, DNS, and Monet palette to stock defaults?",
        "Acciones del servicio" to "Service actions",
        "Al sistema" to "To system",
        "Iniciar por ADB inalámbrico (uid 2000)" to "Start via wireless ADB (uid 2000)",
        "Solicitar permiso a BrowKnow" to "Request permission for BrowKnow",
        "Arcoíris" to "Rainbow",
        "Barra superior y visual (Sistema)" to "Top bar & visuals (System)",
        "Comando ADB copiado al portapapeles." to "ADB command copied to clipboard.",
        "Copiar comando ADB (sin root)" to "Copy ADB command (no root)",
        "Desmarca los iconos que quieras ocultar en icon_blacklist:" to "Uncheck status bar icons you want hidden in icon_blacklist:",
        "Edita realmente los tiles de Wi-Fi/Bluetooth/Avión (sysui_qs_tiles), iconos de la barra de estado (icon_blacklist), animaciones, modo noche y densidad DPI. Los colores o blur internos de SystemUI en Android 12–16 requieren un overlay RRO o LSPosed." to
            "Real editor for Quick Settings tiles (sysui_qs_tiles), status bar icons (icon_blacklist), animation scales, night mode, and DPI. Internal SystemUI colors/blur on Android 12–16 require an RRO overlay or LSPosed.",
        "Iconos visibles en la barra superior" to "Visible status bar icons",
        "Mostrar % de batería en barra" to "Show battery % in status bar",
        "Mostrar toques en pantalla" to "Show screen taps",
        "Cronómetro" to "Stopwatch",
        "Nota BrowKnow" to "BrowKnow Note",
        "Reloj / Cronómetro" to "Clock / Stopwatch",
        "Teléfono y Mensajería" to "Phone & Messaging",
        "Entorno de privilegios y kernel" to "Privileges & kernel environment",
        "Partículas del fondo" to "Background particles",
        "Versión Android simulada" to "Simulated Android version",
        "Vibración háptica" to "Haptic feedback",
        "Vista previa (relación de aspecto)" to "Aspect ratio preview",
        "+ Carpeta" to "+ Folder",
        "Ej. Herramientas, Red, Juegos..." to "e.g. Tools, Network, Games...",
        "Abrir Estudio de pruebas" to "Open Studio panel",
        "Info del sistema" to "System info",
        "No se encontraron apps del dispositivo (concede QUERY_ALL_PACKAGES si aplica)." to
            "No device apps found (grant QUERY_ALL_PACKAGES if applicable).",
        "Acceso de superusuario (su)" to "Superuser access (su)",
        "BrowKnow Launcher utilizará su para chroot real, bind mounts, SystemUI, procesos y comandos privilegiados." to
            "BrowKnow Launcher will use su for real chroot, bind mounts, SystemUI, processes, and privileged commands.",
        "Crear carpeta con esta app" to "Create folder with this app",
        "Podrás revocarlo en cualquier momento desde Motor y privilegios o Ajustes." to
            "You can revoke this anytime in Engine & Privileges or Settings.",
        "Se abrirá la solicitud nativa de Shizuku para habilitar control de radios, procesos del dispositivo y elevación." to
            "This will launch Shizuku's native permission dialog to enable radio controls, process management, and elevation.",
        "Apps, paquetes Debian, VNC, comandos o pantallas..." to "Apps, Debian packages, VNC, commands, or pages...",
        "ID de perfil (ej. 127.0.0.1_5901)" to "Profile ID (e.g. 127.0.0.1_5901)",
        "No se pudo enlazar el widget en este dispositivo." to "Could not bind widget on this device.",
        "No se pudo reservar ID de widget del sistema." to "Could not allocate system widget ID.",
        "Activa, ordena o cambia el ancho (Completo / Mitad)" to "Toggle, reorder, or resize width (Full / Half)",
        "1/2 ancho" to "1/2 width",
        "1/1 completo" to "1/1 full",
        "Ocultar" to "Hide",
        "Renombrar pantalla" to "Rename page",
        "Administrar pantallas" to "Manage pages",
        "Eliminar pantalla" to "Delete page",
        "Añadir atajo Linux / VNC" to "Add Linux / VNC shortcut",
        "Añadir atajo Linux/VNC" to "Add Linux/VNC shortcut",
        "Arrastra para reordenar o al borde izq./der. para cambiar de pantalla" to
            "Drag to reorder or drag to left/right edge to switch pages",
        "Arrastra para reordenar o al borde izq./der. para mover de pantalla" to
            "Drag to reorder or drag to left/right edge to move pages",
        "Arrastra arriba o abajo para reordenar este widget" to
            "Drag up or down to reorder this widget",
        "Activa, ordena o cambia de pantalla cada widget (o mantén pulsado en Inicio para arrastrar)" to
            "Enable, reorder, or move widgets across pages (or long-press on Home to drag)",
        "Modo ordenar: arrastra un icono o usa ← →" to
            "Reorder mode: drag an icon or use ← →",
        "Almacén real" to "Real storage",
        "Imagen personalizada activa" to "Custom image active",
        "Biometría" to "Biometrics",
        "Ventanas BrowKnow · concede Uso en Ajustes → Permisos para apps reales" to
            "BrowKnow windows · grant Usage access in Settings → Permissions for real apps",
        "Ventanas internas BrowKnow" to "BrowKnow internal windows",
        "Bluetooth activo" to "Bluetooth active",
        "Wi-Fi activo" to "Wi-Fi active",
        "Red y Web" to "Network & Web",
        "red y web" to "network & web",
        "Usa biometría o PIN del dispositivo" to "Use device biometrics or PIN",
        "BrowKnow Terminal · Shell real" to "BrowKnow Terminal · Real shell",
        "Pantalla dividida" to "Split screen",

        // PrivilegedDeviceController, SystemUiTuner, RootfsMaintenance, RRO, Services, Distro, APT
        "Automático" to "Automatic",
        "Batería" to "Battery",
        "Cachés de paquetes recortadas correctamente." to "Package caches trimmed successfully.",
        "Cambiar el governor de CPU requiere Root (su)." to "Changing CPU governor requires Root (su).",
        "Cambiar resolución (wm size) requiere Root o Shizuku." to "Changing display resolution (wm size) requires Root or Shizuku.",
        "Comando vacío." to "Empty command.",
        "Dañada" to "Damaged",
        "Estado DNS privado" to "Private DNS status",
        "Fría" to "Cold",
        "Gestionar módulos requiere Root (su)." to "Managing modules requires Root (su).",
        "Hostname DNS inválido (ejemplo: dns.adguard-dns.com)." to "Invalid DNS hostname (e.g. dns.adguard-dns.com).",
        "ID de módulo inválido." to "Invalid module ID.",
        "Inalámbrica" to "Wireless",
        "Info de batería" to "Battery info",
        "Limpiar caché global (pm trim-caches) requiere Root o Shizuku." to "Global cache trim (pm trim-caches) requires Root or Shizuku.",
        "Memoria libre" to "Free memory",
        "Modo DNS no válido." to "Invalid DNS mode.",
        "Módulos Magisk/KSU" to "Magisk/KSU Modules",
        "Nombre de paquete inválido." to "Invalid package name.",
        "Reiniciar SystemUI" to "Restart SystemUI",
        "Reinicio normal" to "Normal reboot",
        "Reinicio rápido (Zygote)" to "Soft reboot (Zygote)",
        "Requiere Root o Shizuku." to "Requires Root or Shizuku.",
        "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS." to "Requires Root, Shizuku, or WRITE_SECURE_SETTINGS.",
        "Requiere Root, Shizuku o WRITE_SECURE_SETTINGS (ADB)." to "Requires Root, Shizuku, or WRITE_SECURE_SETTINGS (ADB).",
        "Requiere Root, Shizuku o WRITE_SETTINGS." to "Requires Root, Shizuku, or WRITE_SETTINGS.",
        "Requiere WRITE_SETTINGS, Shizuku o Root." to "Requires WRITE_SETTINGS, Shizuku, or Root.",
        "Resolución restaurada al valor nativo." to "Display resolution restored to native default.",
        "Rotación automática activada." to "Auto-rotation enabled.",
        "Sin Root ni Shizuku activo para ejecutar comandos privilegiados." to "No active Root or Shizuku to run privileged commands.",
        "Sin Root ni permiso Shizuku activo" to "No active Root or Shizuku permission",
        "Sin carga" to "Discharging",
        "Tamaño y densidad" to "Size & density",
        "Tasa de refresco restaurada." to "Refresh rate restored to stock.",
        "Tasas de refresco" to "Refresh rates",
        "Timeout ejecutando su" to "Timed out running su",
        "60 Hz, ahorro de batería activo, animaciones 0x y sin desenfoque global." to
            "60 Hz, battery saver on, 0x animations, and global blur disabled.",
        "Animaciones 0x, 120 Hz, inmersivo total y sin desenfoque para máxima fluidez." to
            "0x animations, 120 Hz, full immersive mode, and no blur for peak smoothness.",
        "Animaciones ágiles (0.5x), blur activo, DNS automático y pantalla estándar." to
            "Snappy animations (0.5x), blur on, automatic DNS, and standard display.",
        "DPI compacto (360), escala de fuente 0.90x, animaciones 0.5x y modo inmersivo." to
            "Compact DPI (360), 0.90x font scale, 0.5x animations, and immersive nav.",
        "Restaura escala, resolución, DPI, blur, inmersivo y DNS." to
            "Restores scale, resolution, DPI, blur, immersive mode, and DNS.",
        "Error codificando imagen" to "Error encoding image",
        "Error exportando archivo a Download" to "Error exporting file to Download",
        "Error guardando documento" to "Error saving document",
        "Error guardando en Download" to "Error saving to Download",
        "Error guardando imagen" to "Error saving image",
        "Error guardando video" to "Error saving video",
        "MediaStore no pudo crear el video" to "MediaStore could not create video",
        "MediaStore no pudo crear la imagen" to "MediaStore could not create image",
        "No se pudo abrir flujo de salida" to "Could not open output stream",
        "No se pudo crear archivo en Documents" to "Could not create file in Documents",
        "No se pudo crear archivo en Download" to "Could not create file in Download",
        "Instala un rootfs en Sesión primero" to "Install a rootfs in Session first",
        "No instalado (instala con APT en Paquetes)" to "Not installed (install via APT in Packages)",
        "Conexión VNC finalizada" to "VNC connection ended",
        "Error desconocido" to "Unknown error",
        "Copiando snapshot al destino seleccionado..." to "Copying snapshot to selected destination...",
        "El archivo no es un snapshot gzip válido." to "File is not a valid gzip snapshot.",
        "El archivo parece vacío o inválido." to "File appears empty or invalid.",
        "No hay rootfs Linux instalado para respaldar." to "No Linux rootfs installed to back up.",
        "No se pudo abrir el archivo de destino." to "Could not open destination file.",
        "No se pudo leer el snapshot seleccionado." to "Could not read selected snapshot.",
        "Restaurando snapshot en el rootfs..." to "Restoring snapshot into rootfs...",
        "No detectado" to "Not detected",
        "No se detectó Magisk, KernelSU ni APatch. Exporta el ZIP para instalarlo manualmente." to
            "Magisk, KernelSU, or APatch not detected. Export ZIP to flash manually.",
        "No se pudo abrir el destino para guardar el ZIP." to "Could not open destination to save ZIP.",
        "Root (su) requerido para instalar el módulo automáticamente. Puedes exportar el ZIP para flashearlo manualmente." to
            "Root (su) required for automatic installation. You can export the ZIP to flash manually.",
        "Sin gestor root." to "No root manager detected.",
        "(sin salida)" to "(no output)",
        "(archivo vacío)" to "(empty file)",
        "Diálogo oficial de Shizuku lanzado." to "Official Shizuku dialog launched.",
        "El servicio Shizuku no está en ejecución en este dispositivo." to "Shizuku service is not running on this device.",
        "Shizuku no vinculado o sin permiso." to "Shizuku not bound or missing permission.",
        "(predeterminado del sistema / no legible)" to "(system default / unreadable)",
        "Barra rápida actualizada (WRITE_SECURE_SETTINGS)." to "Quick Settings updated (WRITE_SECURE_SETTINGS).",
        "Cambiar densidad DPI requiere Root o Shizuku." to "Changing display DPI requires Root or Shizuku.",
        "Cambiar modo noche global requiere Root o Shizuku." to "Changing system night mode requires Root or Shizuku.",
        "Concede WRITE_SETTINGS, Shizuku o Root." to "Grant WRITE_SETTINGS, Shizuku, or Root.",
        "Iconos de barra de estado actualizados." to "Status bar icons updated.",
        "Indicador de toques actualizado." to "Show taps indicator updated.",
        "Panel limpio de 7 accesos esenciales estilo BrowKnow." to "Clean 7-tile BrowKnow quick settings layout.",
        "Prioriza conectividad, hotspot, ubicación y ahorro." to "Prioritizes connectivity, hotspot, location, and power saving.",
        "Redes y Energía" to "Network & Power",
        "Rotación" to "Rotation",
        "Solo lectura (sin privilegios)" to "Read-only (unprivileged)",
        "Tiles restaurados al valor predeterminado." to "Tiles restored to system default.",
        "Wi-Fi, BT, datos, avión, linterna, rotación, batería, DND, zona Wi-Fi, ubicación, ahorro y luz nocturna." to
            "Wi-Fi, BT, mobile data, airplane, torch, auto-rotate, battery, DND, hotspot, location, battery saver, and night light.",
        "LXDE (Clásico)" to "LXDE (Classic)",
        "Conectando con images.linuxcontainers.org..." to "Connecting to images.linuxcontainers.org...",
        "Cuerpo de respuesta vacío" to "Empty response body",
        "El archivo extraído no contiene /bin/sh ni /bin/bash." to "Extracted archive lacks /bin/sh or /bin/bash.",
        "Estable clásica de larga duración · apt + glibc" to "Classic long-term stable release · apt + glibc",
        "Extrayendo archivo local..." to "Extracting local archive...",
        "Formato inválido en images.json" to "Invalid images.json format",
        "Importación cancelada." to "Import cancelled.",
        "No se pudo abrir el archivo seleccionado." to "Could not open selected file.",
        "No se pudo activar el directorio rootfs final." to "Could not activate final rootfs directory.",
        "No se pudo mover el rootfs importado." to "Could not move imported rootfs.",
        "Respuesta vacía del catálogo" to "Empty catalog response",
        "Ultra ligera (~3.5 MB) · apk + musl (prueba rápida)" to "Ultra-light (~3.5 MB) · apk + musl (quick test)",
        "Archivo no encontrado." to "File not found.",
        "Elegir fondo del sistema" to "Pick system wallpaper",
        "Error creando ZIP" to "Error creating ZIP",
        "Error extrayendo ZIP" to "Error extracting ZIP",
        "Ruta inválida" to "Invalid path",
        "no cargado" to "not loaded",
        "Comprobación dpkg completada" to "dpkg check completed",
        "Control de versiones distribuido" to "Distributed version control",
        "Editor de texto avanzado en consola" to "Advanced console text editor",
        "Editor de texto ligero para terminal" to "Lightweight terminal text editor",
        "Gestor de servicios PID 1 (exige chroot + uid 0)" to "PID 1 service manager (requires chroot + uid 0)",
        "Gestor de ventanas ligero X11" to "Lightweight X11 window manager",
        "Intérprete Python 3 y librería estándar" to "Python 3 interpreter and standard library",
        "Monitor interactivo de procesos y CPU" to "Interactive process & CPU monitor",
        "Motor de contenedores (exige chroot + uid 0)" to "Container runtime (requires chroot + uid 0)",
        "Multiplexor de sesiones de terminal" to "Terminal session multiplexer",
        "No hay rootfs Linux instalado." to "No Linux rootfs installed.",
        "Paquete Debian instalado" to "Debian package installed",
        "Procesador de audio y vídeo" to "Audio & video processor",
        "Servidor SSH para acceso remoto" to "SSH server for remote access",
        "Servidor X11/VNC para Escritorio Linux" to "X11/VNC server for Linux Desktop",
        "Terminal gráfica X11" to "X11 graphical terminal",
        "bloqueado por otro proceso" to "locked by another process",
        "esperando el bloqueo" to "waiting for lock",
        "no se pudo bloquear" to "could not obtain lock",
        "no se pudo obtener el bloqueo" to "could not acquire lock",
        "Contexto sin FragmentActivity para biometría." to "No FragmentActivity context available for biometrics.",
        "No se pudo mostrar el aviso biométrico" to "Could not display biometric prompt",
        "Sin biometría o bloqueo de dispositivo configurado." to "No biometrics or device lock configured.",
        "No se pudo cargar libbrowknow_core.so" to "Could not load libbrowknow_core.so",
        "No se pudo construir comando proot." to "Could not build proot command.",
        "libproot.so no encontrado en nativeLibraryDir." to "libproot.so not found in nativeLibraryDir.",
        "Linux · VNC · Terminal listos" to "Linux · VNC · Terminal ready",
        "BrowKnow Launcher activo" to "BrowKnow Launcher active",
        "Puente de ejecución y servicios del contenedor en espera" to "Execution bridge & container services standing by",
        "Servicio persistente para puente Debian/Shizuku" to "Persistent foreground service for Debian/Shizuku bridge",
        "Ir a pantalla del inicio" to "Go to Home screen page",
        "Página" to "Page",
        "Auto (Ahorro por calor/batería) · 0.5x · 20 FPS" to "Auto (Thermal/Battery saver) · 0.5x · 20 FPS",
        "Auto (Óptimo) · 1:1 · 60 FPS" to "Auto (Optimal) · 1:1 · 60 FPS",
        "Red / IP" to "Network / IP",
        "Respaldo restaurado correctamente (sin contraseñas)." to "Backup restored successfully (passwords excluded).",

        // ViewModels (static messages)
        "Abre Shizuku y pulsa Iniciar (root)" to "Open Shizuku and tap Start (root)",
        "Abriendo Shizuku · inicia el servicio por ADB" to "Opening Shizuku · start service via ADB",
        "Abriendo página oficial de Shizuku..." to "Opening official Shizuku website...",
        "Binario su no detectado para iniciar Shizuku con root." to "su binary not detected to start Shizuku with root.",
        "Binario su no detectado. Activa 'Root presente' en Estudio o usa Shizuku." to
            "su binary not detected. Enable 'Root present' in Studio or use Shizuku.",
        "Buscando starter de Shizuku vía su..." to "Looking for Shizuku starter via su...",
        "Concede WRITE_SETTINGS en Ajustes → Permisos para cambiar rotación real." to
            "Grant WRITE_SETTINGS in Settings → Permissions to change real rotation.",
        "Concede acceso No molestar en Ajustes → Permisos." to "Grant Do Not Disturb access in Settings → Permissions.",
        "Contenedor Debian detenido" to "Debian container stopped",
        "Debian 13 detenido" to "Debian 13 stopped",
        "ERROR W^X / SELinux: execute_no_trans denegado sobre app_data_file." to
            "W^X / SELinux ERROR: execute_no_trans denied on app_data_file.",
        "Fallo W^X: execFromDataAllowed=false. Usa lib*.so en jniLibs." to
            "W^X Failure: execFromDataAllowed=false. Package lib*.so in jniLibs.",
        "Inicia Shizuku por Depuración inalámbrica ADB y vuelve aquí" to
            "Start Shizuku via Wireless ADB debugging and return here",
        "Inicia primero el servicio Shizuku en el dispositivo." to "Start the Shizuku service on this device first.",
        "Instala primero la app Shizuku oficial." to "Install the official Shizuku app first.",
        "Linterna no disponible en este dispositivo." to "Flashlight not available on this device.",
        "Migración a chroot fallida por W^X / SELinux" to "Chroot migration blocked by W^X / SELinux",
        "Mitigación: empaquetar binarios como lib*.so en jniLibs (nativeLibraryDir)." to
            "Mitigation: package binaries as lib*.so in jniLibs (nativeLibraryDir).",
        "Shizuku iniciado vía root" to "Shizuku started via root",
        "Shizuku instalado; abriendo app..." to "Shizuku installed; opening app...",
        "Vínculo Shizuku desactivado en BrowKnow" to "Shizuku binding disabled in BrowKnow",
        "Error en apt-get update" to "apt-get update failed",
        "Error guardando (sin permiso)" to "Save failed (missing permission)",
        "Error importando rootfs" to "Error importing rootfs",
        "Error invocando libproot.so" to "Error invoking libproot.so",
        "Espera o cancela la operación actual." to "Wait for or cancel the current operation.",
        "Guardado en disco" to "Saved to disk",
        "Movido aquí" to "Moved here",
        "No se obtuvo uid=0 con su en este dispositivo." to "Could not obtain uid=0 with su on this device.",
        "No se pudo cargar la imagen seleccionada" to "Could not load selected image",
        "No se pudo eliminar (permiso denegado)" to "Could not delete (permission denied)",
        "No se pudo pegar aquí" to "Could not paste here",
        "No se pudo renombrar" to "Could not rename",
        "Root real (uid=0) verificado mediante su" to "Real root (uid=0) verified via su",
        "Selecciona primero una imagen de fondo." to "Select a wallpaper image first.",
        "Servicio foreground detenido" to "Foreground service stopped",
        "Sin conexión al catálogo" to "No connection to distro catalog",
        "Ya hay una descarga o extracción en curso." to "A download or extraction is already running.",
        "Concede acceso root primero para abrir PTY root." to "Grant root access first to open a root PTY.",
        "Error ejecutando proot" to "Error running proot",
        "Error ejecutando shell" to "Error running shell",
        "Instala primero un rootfs Linux en Sesión para usar PTY proot." to
            "Install a Linux rootfs in Session first to use proot PTY.",
        "Instala primero un rootfs Linux en Sesión para usar la terminal Linux." to
            "Install a Linux rootfs in Session first to use the Linux terminal.",
        "Concede acceso root (su) primero para abrir terminal root/chroot." to
            "Grant root access (su) first to open a root/chroot terminal.",
        "No se pudo iniciar PTY nativo (verifica libbrowknow_core.so)" to
            "Could not start native PTY (check libbrowknow_core.so)",
        "Sesión cerrada" to "Session closed",
        "^C enviado al PTY" to "^C sent to PTY",
        "Linux chroot (#λ)" to "Linux chroot (#λ)",
        "Linux chroot" to "Linux chroot",
        "Cambiar a Linux (chroot)" to "Switch to Linux (chroot)",
        "Sesión Linux (chroot nativo · uid 0)" to "Linux Session (native chroot · uid 0)",
        "bash script" to "bash script",
        "cd /sdcard" to "cd /sdcard",
        "chmod +x" to "chmod +x",
        "Aviso: En /sdcard el sistema de archivos FUSE bloquea chmod (+x). Usa 'bash script.sh' o 'sh script.sh' para ejecutarlo directamente." to
            "Notice: On /sdcard the FUSE filesystem blocks chmod (+x). Use 'bash script.sh' or 'sh script.sh' to run it directly.",

        // SeedData & Browser pages & Mock/Seed items
        "Cambios clave de plataforma" to "Key platform changes",
        "Motor híbrido Android + Linux con JNI nativo" to "Hybrid Android + Linux engine with native JNI",
        "Los APK de Android se lanzan mediante intents y nunca se ejecutan dentro de Debian. El contenedor aloja binarios y apps Linux vía Wayland." to
            "Android APKs launch via intents and never run inside Debian. The container hosts Linux binaries and Wayland apps.",
        "Base de datos relacional PostgreSQL 16." to "PostgreSQL 16 relational database.",
        "Cliente HTTP/HTTPS/FTP por línea de comandos." to "Command-line HTTP/HTTPS/FTP client.",
        "Compilador Rust para el núcleo browknow-core." to "Rust compiler for browknow-core.",
        "Control de versiones distribuido." to "Distributed version control.",
        "Conversor y procesador de audio/vídeo." to "Audio/video converter & processor.",
        "Editor modal de texto para consola." to "Modal console text editor.",
        "Escáner de puertos y auditoría de red local." to "Port scanner and local network auditor.",
        "Gestor de paquetes y compilación Rust." to "Rust package manager and build tool.",
        "Intérprete Python 3.12 arm64." to "Python 3.12 arm64 interpreter.",
        "Monitor interactivo de procesos y CPU por núcleo." to "Interactive process & per-core CPU monitor.",
        "Motor SQL embebido de alto rendimiento." to "High-performance embedded SQL engine.",
        "Motor de contenedores; exige chroot real y uid 0 (cgroups v2)." to "Container runtime; requires real chroot and uid 0 (cgroups v2).",
        "Multiplexor de sesiones de terminal." to "Terminal session multiplexer.",
        "Shell extensible con completado avanzado." to "Extensible shell with advanced completion.",
        "Información del sistema en ASCII con tema dual." to "Dual-themed ASCII system info tool.",
        "Entorno JavaScript V8 LTS." to "JavaScript V8 LTS runtime.",
        "Daemon SSH escuchando en puerto 8022." to "SSH daemon listening on port 8022.",
        "Cortafuegos netfilter; requiere uid 0 para iptables/nftables." to "Netfilter firewall; requires uid 0 for iptables/nftables.",
        "Gestor PID 1 real y servicios; requiere chroot con uid 0." to "Real PID 1 & service manager; requires chroot with uid 0.",
        "Servidor SSH para acceso remoto al contenedor" to "SSH server for remote container access",
        "Compositor Wayland hacia superficie Android" to "Wayland compositor bridged to Android surface",
        "Puente de audio Linux → AudioTrack" to "Linux audio bridge → AudioTrack",
        "Tareas programadas periódicas" to "Scheduled periodic tasks",
        "proot emula en userspace; chroot monta directamente." to "proot emulates in userspace; chroot mounts directly.",
        "userns depende del kernel Android (normalmente desactivado)." to "userns depends on Android kernel (usually disabled).",
        "Exige uid 0 para jerarquía de recursos." to "Requires uid 0 for resource hierarchy.",
        "systemd como PID 1" to "systemd as PID 1",
        "PID 1 completo solo con chroot uid 0." to "Full PID 1 only with chroot uid 0.",
        "proot mapea puertos privilegiados a > 1024." to "proot maps privileged ports to > 1024.",
        "Control de red del kernel requiere root." to "Kernel network control requires root.",
        "En Fase 2 sin privilegios se usa SAF/Photo Picker." to "In Phase 2 without privileges, SAF/Photo Picker is used.",
        "Las apps gráficas Linux corren vía Wayland/X11, nunca APKs." to "Graphical Linux apps run via Wayland/X11, never APKs.",
        "proot ≈ 65–75 % por ptrace; chroot sin sobrecarga." to "proot ≈ 65–75% via ptrace; chroot has no overhead.",
        "ADB muere al reiniciar; chroot requiere re-mount." to "ADB dies on reboot; chroot requires re-mounting.",
        "proot aísla sin conceder uid 0 global." to "proot isolates without granting global uid 0.",
        "Núcleo browknow-core activo" to "browknow-core kernel active",
        "¿Probaste el reflujo en 1024×600 y API 36?" to "Did you test reflow at 1024×600 and API 36?",
        "htop, vim y build-essential listos para actualizar" to "htop, vim, and build-essential ready to upgrade",
        "• Edge-to-edge obligatorio sin opt-out.\n• Sin orientación fija ni maxAspectRatio en >= 600 dp.\n• Predictive back con OnBackInvokedDispatcher.\n• Binarios nativos alineados a 16 KB (-Wl,-z,max-page-size=16384)." to
            "• Mandatory edge-to-edge with no opt-out.\n• No fixed orientation or maxAspectRatio at >= 600 dp.\n• Predictive back via OnBackInvokedDispatcher.\n• Native binaries aligned to 16 KB (-Wl,-z,max-page-size=16384).",
        "Mitigación W^X / SELinux" to "W^X / SELinux Mitigation",
        "Desde target 29 no se permite exec() en app_data_file. En Fase 2 los binarios deben empaquetarse como lib*.so en jniLibs y ejecutarse desde nativeLibraryDir. El rootfs es solo datos." to
            "Since targetSdk 29, exec() in app_data_file is blocked. Binaries must ship as lib*.so in jniLibs and run from nativeLibraryDir; rootfs is data-only.",
        "Ocaso dual · Núcleo" to "Dual Sunset · Core",
        "Órbita Shizuku" to "Shizuku Orbit",
        "Sora & Los Daemons" to "Sora & The Daemons",
        "Cintas de Petróleo" to "Petrol Ribbons",
        "Señal de Órbita" to "Orbit Signal",
        "Ya quedó el contrato PlatformBridge aislado de la UI." to "PlatformBridge contract is now cleanly isolated from UI.",
        "Genial. Ahora probamos Shizuku ADB con userns=false y luego root." to "Great. Now let's test Shizuku ADB with userns=false and then root.",
        "Monitor del contenedor" to "Container Monitor",
        "Servicio sshd activo en :8022. Rootfs en estado íntegro." to "sshd service active on :8022. Rootfs integrity intact.",
        "Hay 3 paquetes con versión nueva en trixie." to "There are 3 upgradable packages in trixie.",
        "BrowKnow Launcher modela las restricciones reales de Android 14 (API 34), 15 (API 35) y 16 (API 36) sin ocultar límites." to
            "BrowKnow Launcher models real Android 14 (API 34), 15 (API 35), and 16 (API 36) constraints transparently.",
        "Edge-to-edge obligatorio al target 35/36 con insets manuales." to "Mandatory edge-to-edge on target 35/36 with manual insets.",
        "Predictive back sustituye onBackPressed en API 36." to "Predictive back replaces onBackPressed in API 36.",
        "Alineación obligatoria de librerías nativas a páginas de 16 KB." to "Mandatory 16 KB page alignment for native libraries.",
        "Foreground Service specialUse con justificación explícita." to "Foreground Service specialUse with explicit subtype declaration.",
        "Modelo de privilegios" to "Privilege Model",
        "uid 10241 (none): solo proot en userspace." to "uid 10241 (none): proot userspace only.",
        "uid 2000 (Shizuku ADB): chroot·userns experimental si el kernel lo soporta." to "uid 2000 (Shizuku ADB): experimental chroot·userns if kernel supports it.",
        "uid 0 (root o Shizuku root): acceso completo a chroot, docker, ufw y systemd." to "uid 0 (root or Shizuku root): full chroot, docker, ufw, and systemd access.",
        "La app enlaza directamente con libbrowknow_core.so (Rust JNI), libproot.so y la API nativa de Shizuku." to
            "The app links directly with libbrowknow_core.so (Rust JNI), libproot.so, and the native Shizuku API.",
        "Binarios nativos como lib*.so en jniLibs (mitigación W^X)." to "Native binaries as lib*.so in jniLibs (W^X mitigation).",
        "Rootfs alojado en getNoBackupFilesDir()." to "Rootfs stored in getNoBackupFilesDir().",
        "Radios restringidas delegadas a Settings.Panel sin privilegios." to "Restricted radios delegated to Settings.Panel when unprivileged.",
        "[00:00:01] browknow-core JNI inicializado\n[00:00:02] motor activo: proot · uid=10241\n[00:00:02] puente Android conectado\n[00:00:03] probe userns: kernel Android" to
            "[00:00:01] browknow-core JNI initialized\n[00:00:02] active engine: proot · uid=10241\n[00:00:02] Android bridge connected\n[00:00:03] userns probe: Android kernel",

        // ComplianceEngine & DiagnosticsEngine remaining strings
        "Edge-to-edge e insets manuales" to "Edge-to-edge & manual insets",
        "Opcional en API 34" to "Optional on API 34",
        "Obligatorio en target 35" to "Mandatory on target 35",
        "Sin opt-out en API 36" to "No opt-out on API 36",
        "enableEdgeToEdge() activo; barras transparentes y padding seguro en status, dock, cutout e IME." to
            "enableEdgeToEdge() active; transparent system bars and safe status/dock/cutout/IME padding.",
        "Mantener insets derivados de WindowInsets." to "Keep paddings driven by WindowInsets.",
        "Sin orientación fija ni aspect ratio" to "No fixed orientation or aspect ratio",
        "Ignorado en ≥ 600 dp" to "Ignored at ≥ 600 dp",
        "Respetado si se declara" to "Respected if declared",
        "Sin screenOrientation ni maxAspectRatio en AndroidManifest.xml." to "No screenOrientation or maxAspectRatio in AndroidManifest.xml.",
        "Layout 100 % fluido por BoxWithConstraints." to "100% fluid layout via BoxWithConstraints.",
        "Multi-ventana y redimensionamiento" to "Multi-window & resizability",
        "Soporta split horizontal/vertical, freeform, plegables y modo escritorio." to
            "Supports horizontal/vertical split, freeform, foldables, and desktop mode.",
        "Probar con presets 1:1, 16:10 y Free." to "Test with 1:1, 16:10, and Free presets.",
        "onBackPressed desactivado" to "onBackPressed disabled",
        "Opt-in / recomendado" to "Opt-in / recommended",
        "android:enableOnBackInvokedCallback=true y BackHandler activo en cada capa y subpantalla." to
            "android:enableOnBackInvokedCallback=true and active BackHandler on every overlay and subscreen.",
        "Gesto de borde devuelve al paso anterior." to "Back gesture returns cleanly to the previous step.",
        "Cuotas más estrictas" to "Stricter quotas",
        "Tipo obligatorio" to "Mandatory FGS type",
        "API 36 aplica cuotas estrictas: usar specialUse con PROPERTY_SPECIAL_USE_FGS_SUBTYPE justificado y arranque tras desbloqueo." to
            "API 36 enforces strict FGS quotas: use specialUse with justified PROPERTY_SPECIAL_USE_FGS_SUBTYPE started after unlock.",
        "Declarar tipo explícito y llamar startForeground en < 10 s." to "Declare explicit type and call startForeground in < 10s.",
        "Receivers dinámicos explícitos" to "Explicit dynamic receivers",
        "Todo registerReceiver futuro debe especificar flag explícito." to "Every dynamic registerReceiver must specify an explicit export flag.",
        "Preferir NOT_EXPORTED para buses internos." to "Prefer RECEIVER_NOT_EXPORTED for internal buses.",
        "PendingIntent inmutable" to "Immutable PendingIntent",
        "Redirección endurecida" to "Hardened redirection",
        "Intents explícitos e inmutables; sin implicit intents a componentes propios." to
            "Explicit immutable intents only; no implicit intents to internal components.",
        "Validar getIntent() al recibir acciones." to "Validate getIntent() when handling incoming actions.",
        "Consentimiento de captura por sesión" to "Per-session capture consent",
        "La captura de pantalla siempre solicita consentimiento nuevo por sesión y no reutiliza tokens." to
            "Screen capture always asks for fresh consent per session without reusing tokens.",
        "Registrar Callback.onStop para limpiar." to "Register Callback.onStop for cleanup.",
        "Progreso de notificación / Live Updates" to "Notification progress / Live Updates",
        "Descargas y montaje de rootfs usan ProgressStyle con degradación limpia." to
            "Downloads and rootfs mounting use ProgressStyle with clean fallback.",
        "Usa Notification.Builder.setProgress estándar." to "Uses standard Notification.Builder.setProgress.",
        "Solicitar POST_NOTIFICATIONS en contexto." to "Request POST_NOTIFICATIONS in context.",
        "Advertencia: conviene recompilar con NDK r27+ y -Wl,-z,max-page-size=16384." to
            "Warning: rebuild with NDK r27+ and -Wl,-z,max-page-size=16384.",
        "Librerías nativas alineadas para dispositivos de 4 KB y 16 KB." to
            "Native libraries aligned for both 4 KB and 16 KB page-size devices.",
        "Enlazar Rust/C con -Wl,-z,max-page-size=16384." to "Link Rust/C with -Wl,-z,max-page-size=16384.",
        "Mitigación activa: binarios en nativeLibraryDir (lib*.so); rootfs solo datos." to
            "Mitigation active: executables live in nativeLibraryDir (lib*.so); rootfs is data-only.",
        "Ejecución nativa W^X / SELinux" to "Native W^X / SELinux Execution",
        "Usar extractNativeLibs=true y nativeLibraryDir." to "Use extractNativeLibs=true and nativeLibraryDir.",
        "SELinux deniega execute_no_trans sobre app_data_file. La migración a chroot fallará hasta reempaquetar como lib*.so." to
            "SELinux denies execute_no_trans on app_data_file. Chroot migration fails until binaries are packaged as lib*.so.",
        "Privacidad de medios y almacenamiento" to "Media & storage privacy",
        "Sin permisos amplios de almacenamiento (READ_MEDIA_IMAGES/MANAGE_EXTERNAL_STORAGE). Compatible con Creator Program." to
            "Avoids broad storage permissions when unrequired. Compatible with Photo Picker & SAF.",
        "Rootfs en getNoBackupFilesDir()." to "Rootfs stored in getNoBackupFilesDir().",
        "Degradación segura y Advanced Protection" to "Safe fallback & Advanced Protection",
        "Protección activa" to "Protection active",
        "Advanced Protection bloquea sideloading/depuración USB; el launcher degrada a proot con aviso." to
            "Advanced Protection blocks sideloading/USB debugging; launcher safely falls back to proot.",
        "Sin root, la vía userns es experimental y depende del kernel." to
            "Without root, userns chroot is experimental and kernel-dependent.",
        "Privilegios verificados con reversión automática a proot." to
            "Verified privileges with automatic fallback to proot.",
        "Mantener reversión automática habilitada." to "Keep automatic fallback enabled.",
        "Acceso /sdcard" to "/sdcard access",
        "chroot activo con uid 0 y pivot_root real." to "chroot active with uid 0 and real pivot_root.",
        "proot emula bind mounts mediante intercepción ptrace." to "proot emulates bind mounts via ptrace syscall interception.",
        "proot mapea puertos privilegiados a > 1024 (ej. sshd :8022)." to "proot maps privileged ports to > 1024 (e.g. sshd :8022).",
        "Aislamiento chroot" to "chroot isolation",
        "Bind mounts reales" to "Real bind mounts",
        "Namespaces (userns)" to "Namespaces (userns)",
        "cgroup v2 delegado" to "Delegated cgroup v2",
        "Soporte docker.io" to "docker.io support",
        "Binds /proc, /sys, /dev y /sdcard montados." to "Host /proc, /sys, /dev, and /sdcard bind-mounted.",
        "docker.io / containerd habilitados (uid 0 + chroot)." to "docker.io / containerd enabled (uid 0 + chroot).",
        "Bloqueado (need 2): exige engine=chroot y uid=0." to "Blocked (need 2): requires engine=chroot and uid=0.",
        "Bind directo /sdcard → /mnt/android." to "Direct /sdcard → /mnt/android bind mount.",
        "Sonda desconocida." to "Unknown probe.",
        "Distro principal recomendada · apt + glibc" to "Recommended primary distro · apt + glibc",
        "Ecosistema Ubuntu LTS · apt + glibc" to "Ubuntu LTS ecosystem · apt + glibc",
        "Verificando integridad SHA-256..." to "Verifying SHA-256 integrity...",

        // Uppercase StatusPills & Enum Labels & Step Names
        "BIENVENIDA" to "WELCOME",
        "PERMISOS" to "PERMISSIONS",
        "MOTOR" to "ENGINE",
        "ESTILO" to "STYLE",
        "LISTO" to "READY",
        "PENDIENTE" to "PENDING",
        "OPCIONAL" to "OPTIONAL",
        "FALTA" to "MISSING",
        "ACTIVO" to "ACTIVE",
        "DISPONIBLE" to "AVAILABLE",
        "CONCEDIDO" to "GRANTED",
        "VINCULADO" to "BOUND",
        "INSTALADO" to "INSTALLED",
        "SELECCIONADO" to "SELECTED",
        "USAR" to "USE",
        "BLOQUEADO" to "BLOCKED",
        "AUSENTE" to "MISSING",
        "PARADO" to "STOPPED",
        "DETENIDO" to "STOPPED",
        "DETECTADO" to "DETECTED",
        "CONGELADA" to "FROZEN",
        "LIMITADO" to "LIMITED",
        "INCLUIDO" to "BUNDLED",
        "LECTURA" to "READ-ONLY",
        "DESCONECTADO" to "DISCONNECTED",
        "CANCELADO" to "CANCELLED",
        "CONSULTANDO" to "FETCHING",
        "DESCARGANDO" to "DOWNLOADING",
        "EXTRAYENDO" to "EXTRACTING",
        "INACTIVO" to "IDLE",
        "VERIFICANDO" to "VERIFYING",
        "OCULTA" to "HIDDEN",
        "CAMBIAR" to "CHANGE",
        "VER" to "VIEW",

        // Onboarding, Dialogs, Navigation & UI Screens Remaining Static Strings
        "Emblema BrowKnow Launcher" to "BrowKnow Launcher emblem",
        "Imagen propia" to "Custom image",
        "Usar preset" to "Use preset",
        "Vincular" to "Bind",
        "Conceder" to "Grant",
        "Volver a sondear root / Shizuku" to "Re-probe root / Shizuku",
        "PRoot (libproot.so · espacio de usuario)" to "PRoot (libproot.so · userspace)",
        "Probar libproot.so --version" to "Test libproot.so --version",
        "Chroot nativo (mount / pivot_root)" to "Native chroot (mount / pivot_root)",
        "Shizuku (ADB uid 2000 / Root)" to "Shizuku (ADB uid 2000 / Root)",
        "Binarios nativos W^X (16 KB)" to "W^X native binaries (16 KB)",
        "Rootfs Linux (proot)" to "Linux rootfs (proot)",
        "Entrar" to "Enter",
        "Exportar APK a Descargas" to "Export APK to Downloads",
        "Comando a ejecutar" to "Command to run",
        "Iniciar o detener Debian" to "Start or stop Debian",
        "Escritorio" to "Desktop",
        "Guardar nombre" to "Save name",
        "Ocultar selector" to "Hide selector",
        "herramientas" to "tools",
        "Herramientas" to "Tools",
        "sistema" to "system",
        "Cambiar vista" to "Switch view",
        "nombre-carpeta" to "folder-name",
        "Usuario" to "User",
        "Pegar→X11" to "Paste→X11",
        "X11→Copiar" to "X11→Copy",
        "Perfiles" to "Profiles",
        "Pantalla" to "Display",
        "Consola" to "Console",
        "Red" to "Network",
        "Detener servicio specialUse" to "Stop specialUse service",
        "Iniciar servicio specialUse" to "Start specialUse service",
        "Ver" to "View",
        "Ej: Actualizar" to "e.g. Update",
        "Título" to "Title",
        "Error" to "Error",
        "Acceso a notificaciones reales" to "Live notification access",
        "Publicar notificaciones" to "Post notifications",
        "Ahora" to "Now",
        "Cargando" to "Charging",
        "Normal" to "Normal",
        "Ligero" to "Light",
        "Moderado" to "Moderate",
        "Cálido" to "Warm",
        "Caliente" to "Hot",
        "Crítico" to "Critical",
        "carpeta" to "folder",
        "Detener servicios temporales" to "Stop temporary services",
        "unshare -Ur (namespace usuario)" to "unshare -Ur (user namespace)",
        "Iniciar proot -r rootfs -b /sdcard -0" to "Start proot -r rootfs -b /sdcard -0",
        "Instala primero un rootfs Linux en Sesión para usar APT." to "Install a Linux rootfs in Session first to use APT.",
        "APT ya está ejecutando otra operación." to "APT is already running another operation.",
        "Error en APT" to "APT error",
        "Nombre de paquete APT inválido." to "Invalid APT package name.",
        "Espera a que termine la operación APT actual." to "Wait for the current APT operation to finish.",
        "Instala primero un rootfs Linux en Sesión." to "Install a Linux rootfs in Session first.",
        "Sistema Debian actualizado" to "Debian system updated",
        "Error al terminar proceso" to "Error terminating process",
        "Error alternando servicio" to "Error toggling service",
        "Ajustes no se puede ocultar por seguridad." to "Settings cannot be hidden for safety.",
        "Carpeta eliminada" to "Folder deleted",
        "Error exportando APK" to "Error exporting APK",
        "No se encontró navegador del sistema." to "No system browser found.",
        "Copiado aquí" to "Copied here",
        "chmod falló (¿falta root?)" to "chmod failed (root required?)",
        "Eliminado del dispositivo" to "Deleted from device",
        "Error descargando rootfs" to "Error downloading rootfs",
        "Error eliminando rootfs" to "Error removing rootfs",
        "Cancela la operación actual antes de importar." to "Cancel the current operation before importing.",
        "No hay rootfs Linux instalado. Descárgalo o impórtalo desde Sesión." to "No Linux rootfs installed. Download or import one in Session.",
        "APT no pudo completarse tras reintentos de desbloqueo" to "APT could not complete after unlock retries",
        "Espacio" to "Space",
        "Modo Recovery" to "Recovery Mode",
        "Modo Bootloader" to "Bootloader Mode",
        "Ocultar sup." to "Hide top",
        "Ocultar nav." to "Hide nav",
        "Modo inmersivo actualizado." to "Immersive mode updated.",
        "Instala primero un rootfs Linux en Sesión." to "Install a Linux rootfs in Session first.",
        "Cerrando consola..." to "Closing console...",
        "cat: falta nombre de archivo" to "cat: missing file name",
        "estado: listo para chroot" to "state: ready for chroot",
        "Solicitando permiso de Shizuku..." to "Requesting Shizuku permission...",
        "Revocando vínculo Shizuku..." to "Revoking Shizuku binding...",
        "Solicitando elevación root..." to "Requesting root elevation...",
        "Migrando motor a proot..." to "Migrating engine to proot...",
        "Verificando requisitos para chroot..." to "Checking chroot requirements...",
        "IME/cutout/status/nav manejados con WindowInsets nativos de Jetpack Compose." to
            "IME/cutout/status/nav handled with native Jetpack Compose WindowInsets.",
        "docker: bloqueado (need 2). Exige motor chroot y uid 0. Usa 'priv status'." to
            "docker: blocked (need 2). Requires chroot engine and uid 0. Run 'priv status'.",
        "Apps Android (lanzadas por intents, nunca dentro de Debian):" to
            "Android apps (launched via intents, never inside Debian):",
        "Usa el botón 'Captura' en el panel rápido para guardar una captura real en Pictures/Screenshots." to
            "Use the 'Screenshot' button in Quick Settings to save a real screenshot to Pictures/Screenshots.",
        "Actualizando paquetes con nueva versión..." to "Upgrading packages with newer versions...",
        "E: Indica el paquete a instalar" to "E: Specify the package name to install",
        "E: Indica el paquete a desinstalar" to "E: Specify the package name to remove",
        "  Sistema   : neofetch, id, whoami, uname -a, uptime, free, df, ps, top" to
            "  System    : neofetch, id, whoami, uname -a, uptime, free, df, ps, top",
        "  Privilegio: priv status|probe, shizuku status|start|bind|unbind|stop, su, sudo" to
            "  Privilege : priv status|probe, shizuku status|start|bind|unbind|stop, su, sudo",
        "  Motor     : runtime proot|chroot, diag [id], compat [34|35|36], linux start|stop|status" to
            "  Engine    : runtime proot|chroot, diag [id], compat [34|35|36], linux start|stop|status",
        "  Archivos  : ls [-l], cd <dir>, cat <file>, pwd, echo, history, clear" to
            "  Files     : ls [-l], cd <dir>, cat <file>, pwd, echo, history, clear",
        "  Paquetes  : apt list [--installed]|search|show|install|remove|update" to
            "  Packages  : apt list [--installed]|search|show|install|remove|update",
        "  Teléfono  : wifi|bt|data|dnd|torch|hotspot|loc on|off, brightness <0-100>, volume <0-100>" to
            "  Phone     : wifi|bt|data|dnd|torch|hotspot|loc on|off, brightness <0-100>, volume <0-100>",
        "Sistema         Tam   Usado  Disp  Uso% Montado" to
            "Filesystem      Size   Used Avail Use% Mounted",
        "  PID USUARIO   S   CPU   MEM COMANDO" to
            "  PID USER      S   CPU   MEM COMMAND",
        "Tonal" to "Tonal",
        "Vibrante" to "Vibrant",
        "Expresivo" to "Expressive",
        "Vibración" to "Vibrate",
        "Zona Wi-Fi" to "Hotspot",
        "Alarma" to "Alarm",
        "Nube" to "Cast",
        "NFC" to "NFC",

        // In-app Documentation & About Guide Card
        "Información y guía de BrowKnow" to "BrowKnow Info & User Guide",
        "Launcher multipágina con widgets Android reales, escritorio Linux VNC (PulseAudio), proot/chroot 16 KB, Workspaces, QR HTTP, claves SSH biométricas y Centro Privilegiado." to
            "Multi-page launcher with real Android widgets, Linux VNC desktop (PulseAudio), 16 KB proot/chroot, Workspaces, QR HTTP share, biometric SSH keys, and Privileged Control Center.",
        "Ayuda rápida: mantén pulsado cualquier botón, chip, pestaña o icono para ver qué hace antes de tocarlo." to
            "Quick tip: long-press any button, chip, tab, or icon to preview what it does before tapping.",
        "BrowKnow Launcher implementa las APIs y requisitos reales de Android 14–16+ (targetSdk 37) sin ocultar límites." to
            "BrowKnow Launcher implements real Android 14–16+ (targetSdk 37) APIs and platform rules without hiding constraints.",
        "Edge-to-edge obligatorio con gestión manual de WindowInsets." to
            "Mandatory edge-to-edge rendering with explicit WindowInsets handling.",
        "Predictive back nativo y BackHandler en cada pantalla secundaria." to
            "Native Predictive Back and BackHandler across every secondary screen.",
        "Binarios nativos ELF alineados a 16 KB (0x4000) con mitigación W^X." to
            "Native ELF binaries aligned to 16 KB (0x4000) with W^X mitigation.",
        "Foreground Service specialUse con notificación bilingüe justificada." to
            "Justified specialUse Foreground Service with bilingual notifications.",
        "Estándar (proot) · ADB · Shizuku · Root" to "Standard (proot) · ADB · Shizuku · Root",
        "Las apps Android se lanzan mediante intents y widgets reales (AppWidgetHost); Linux corre aislado con proot o chroot y VNC integrado." to
            "Android apps launch via intents and real AppWidgetHost widgets; Linux runs isolated via proot or chroot with built-in VNC.",
        "Estándar (proot): funciona sin root usando libproot.so 16 KB en userspace." to
            "Standard (proot): works without root using 16 KB userspace libproot.so.",
        "ADB / Shizuku (uid 2000): DPI, wm size, Doze, congelar apps y DNS privado." to
            "ADB / Shizuku (uid 2000): DPI, wm size, Doze whitelist, app freeze, and Private DNS.",
        "Root (uid 0): chroot nativo, módulos /data/adb, RRO Monet y governor CPU." to
            "Root (uid 0): native chroot, /data/adb modules, RRO Monet, and CPU governor.",
        "Arquitectura y funciones" to "Architecture & Features",
        "Kotlin + Jetpack Compose + Rust JNI" to "Kotlin + Jetpack Compose + Rust JNI",
        "Estación Android + Linux con Workspaces, servidor HTTP por QR, claves SSH biométricas, audio PulseAudio y UX bilingüe." to
            "Android + Linux workstation with Workspaces, QR HTTP sharing, biometric SSH keys, PulseAudio, and bilingual UX.",
        "Librerías nativas libbrowknow_core.so, libtalloc.so, libproot.so y libproot-loader.so." to
            "Native libraries libbrowknow_core.so, libtalloc.so, libproot.so, and libproot-loader.so.",
        "Mantén pulsado cualquier botón, chip o pestaña para ver ayuda contextual." to
            "Long-press any button, chip, or tab to display contextual help.",
        "Soporte automático y manual para Español e Inglés desde Ajustes → General." to
            "Automatic and manual Spanish / English support via Settings → General."
    )

    val EXTENDED_PATTERN_RULES: List<Pair<Regex, (MatchResult) -> String>> = listOf(
        // Onboarding & Settings & Storage
        Regex("""^Compilación: API (\d+) · Destino API (\d+) · Binarios nativos W\^X 16 KB$""") to { m ->
            "Build: API ${m.groupValues[1]} · Target API ${m.groupValues[2]} · 16 KB W^X native libs"
        },
        Regex("""^Tamaño de icono \((\d+)%\)$""") to { m -> "Icon size (${m.groupValues[1]}%)" },
        Regex("""^Tamaño de iconos: (\d+) dp$""") to { m -> "Icon size: ${m.groupValues[1]} dp" },
        Regex("""^Iconos visibles en el dock: (\d+)$""") to { m -> "Visible dock icons: ${m.groupValues[1]}" },
        Regex("""^Sensibilidad del puntero: (.+)x$""") to { m -> "Pointer sensitivity: ${m.groupValues[1]}x" },
        Regex("""^Carga · (\d+) núcleos \(Android\)$""") to { m -> "Load · ${m.groupValues[1]} cores (Android)" },
        Regex("""^RAM real \((.+)\)$""") to { m -> "Live RAM (${m.groupValues[1]})" },
        Regex("""^Todas \((\d+)\)$""") to { m -> "All (${m.groupValues[1]})" },
        Regex("""^Música en el dispositivo \((\d+)\)$""") to { m -> "Music on device (${m.groupValues[1]})" },
        Regex("""^(\d+) de (\d+) concedidos$""") to { m -> "${m.groupValues[1]} of ${m.groupValues[2]} granted" },
        Regex("""^Actual: (.+) \((\d+)x(\d+)\) · (.+)$""") to { m -> "Current: ${m.groupValues[1]} (${m.groupValues[2]}x${m.groupValues[3]}) · ${m.groupValues[4]}" },
        Regex("""^Catálogo \((.+)\)$""") to { m -> "Catalog (${m.groupValues[1]})" },
        Regex("""^Binario encontrado en (.+)\. Verifica uid=0 para activar chroot nativo\.$""") to { m ->
            "Binary found at ${m.groupValues[1]}. Verify uid=0 to activate native chroot."
        },
        Regex("""^Activos: (\d+) / (\d+)\. Puedes activarlos, reordenarlos y alternar ancho completo \(1/1\) o mitad \(1/2\)\.$""") to { m ->
            "Active: ${m.groupValues[1]} / ${m.groupValues[2]}. Enable, reorder, or toggle full (1/1) or half (1/2) width."
        },
        Regex("""^Arch: (.+) · Verificación SHA-256 \+ extracción XZ/TAR$""") to { m ->
            "Arch: ${m.groupValues[1]} · SHA-256 verified + XZ/TAR extraction"
        },
        Regex("""^Instalada: (.+) · build (.+) · (.+) · sha256: (.+)$""") to { m ->
            "Installed: ${m.groupValues[1]} · build ${m.groupValues[2]} · ${m.groupValues[3]} · sha256: ${m.groupValues[4]}"
        },
        Regex("""^Motor: (.+) · uid=(\d+) · Espacio: (.+)$""") to { m ->
            "Engine: ${m.groupValues[1]} · uid=${m.groupValues[2]} · Storage: ${m.groupValues[3]}"
        },
        Regex("""^Total: (.+) MB · Caché APT: (.+) MB · Logs: (.+) MB$""") to { m ->
            "Total: ${m.groupValues[1]} MB · APT Cache: ${m.groupValues[2]} MB · Logs: ${m.groupValues[3]} MB"
        },
        Regex("""^moe\.shizuku\.privileged\.api · API (\d+) · instalado=(true|false)$""") to { m ->
            "moe.shizuku.privileged.api · API ${m.groupValues[1]} · installed=${m.groupValues[2]}"
        },
        Regex("""^moe\.shizuku\.privileged\.api · modo=(.+) · permiso=(.+)$""") to { m ->
            "moe.shizuku.privileged.api · mode=${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)} · permission=${m.groupValues[2]}"
        },
        Regex("""^Modo: (.+) · uid efectivo: (\d+)$""") to { m ->
            "Mode: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)} · effective uid: ${m.groupValues[2]}"
        },
        Regex("""^Estado: (.+) · (.+)$""") to { m ->
            "State: ${m.groupValues[1]} · ${AppTranslations.translate(m.groupValues[2], ResolvedLanguage.EN)}"
        },
        Regex("""^W\^X lib\*\.so extraídas: (\d+) \((.+)\)$""") to { m ->
            "W^X lib*.so extracted: ${m.groupValues[1]} (${m.groupValues[2]})"
        },
        Regex("""^pageSize: (\d+) KB · su: (.+)$""") to { m ->
            "pageSize: ${m.groupValues[1]} KB · su: ${m.groupValues[2]}"
        },

        // Camera, Gallery, Files
        Regex("""^CameraX no disponible: (.+)$""") to { m -> "CameraX unavailable: ${m.groupValues[1]}" },
        Regex("""^Error foto: (.+)$""") to { m -> "Photo error: ${m.groupValues[1]}" },
        Regex("""^Error grabando video \((.+)\)$""") to { m -> "Video recording error (${m.groupValues[1]})" },
        Regex("""^Foto guardada: (.+)$""") to { m -> "Photo saved: ${m.groupValues[1]}" },
        Regex("""^Grabando video en (.+)\.\.\.$""") to { m -> "Recording video to ${m.groupValues[1]}..." },
        Regex("""^Guardado en (.+)$""") to { m -> "Saved to ${m.groupValues[1]}" },
        Regex("""^Carpeta: (.+)$""") to { m -> "Folder: ${m.groupValues[1]}" },
        Regex("""^Archivo '(.+)' creado$""") to { m -> "File '${m.groupValues[1]}' created" },
        Regex("""^Captura guardada en (.+)$""") to { m -> "Screenshot saved to ${m.groupValues[1]}" },
        Regex("""^Extraído en: (.+)$""") to { m -> "Extracted to: ${m.groupValues[1]}" },
        Regex("""^Permisos actualizados: (.+)$""") to { m -> "Permissions updated: ${m.groupValues[1]}" },
        Regex("""^Sin acceso de lectura en (.+)$""") to { m -> "No read access in ${m.groupValues[1]}" },
        Regex("""^¿Eliminar '(.+)' de forma permanente\?$""") to { m -> "Permanently delete '${m.groupValues[1]}'?" },

        // VNC / Desktop / SSH / Pro
        Regex("""^(.+) · Reintentando \((\d+)/(\d+)\) en (\d+)s\.\.\.$""") to { m ->
            "${m.groupValues[1]} · Retrying (${m.groupValues[2]}/${m.groupValues[3]}) in ${m.groupValues[4]}s..."
        },
        Regex("""^(.+) instalado correctamente$""") to { m -> "${m.groupValues[1]} installed successfully" },
        Regex("""^(.+) · (.+) · Toca para volver$""") to { m -> "${m.groupValues[1]} · ${m.groupValues[2]} · Tap to return" },
        Regex("""^Abriendo sesión paralela (.+)$""") to { m -> "Opening parallel session ${m.groupValues[1]}" },
        Regex("""^Batería baja \((\d+)%\): ajustando a 0\.75x$""") to { m -> "Low battery (${m.groupValues[1]}%): scaling to 0.75x" },
        Regex("""^Error al iniciar proot: (.+)$""") to { m -> "Error starting proot: ${m.groupValues[1]}" },
        Regex("""^Esperando puerto VNC :5901 \((\d+)/(\d+)\)\.\.\.$""") to { m -> "Waiting for VNC port :5901 (${m.groupValues[1]}/${m.groupValues[2]})..." },
        Regex("""^Host o puerto inválido \((.+)\)$""") to { m -> "Invalid host or port (${m.groupValues[1]})" },
        Regex("""^Iniciando (.+) en :1 \((.+)\)\.\.\.$""") to { m -> "Starting ${m.groupValues[1]} on :1 (${m.groupValues[2]})..." },
        Regex("""^Instala (.+) \+ TigerVNC dentro del rootfs proot con un toque:$""") to { m ->
            "Install ${m.groupValues[1]} + TigerVNC inside your proot rootfs in one tap:"
        },
        Regex("""^No se pudo escribir script VNC: (.+)$""") to { m -> "Could not write VNC script: ${m.groupValues[1]}" },
        Regex("""^No se pudo leer /tmp/xvnc\.log: (.+)$""") to { m -> "Could not read /tmp/xvnc.log: ${m.groupValues[1]}" },
        Regex("""^Perfil eliminado: (.+)$""") to { m -> "Profile deleted: ${m.groupValues[1]}" },
        Regex("""^Puerto :5901 listo en (.+), conectando cliente integrado\.\.\.$""") to { m ->
            "Port :5901 ready on ${m.groupValues[1]}, connecting built-in viewer..."
        },
        Regex("""^Resolución automática del teléfono \((.+)\)$""") to { m -> "Automatic phone resolution (${m.groupValues[1]})" },
        Regex("""^Resolución fija \((.+)\)$""") to { m -> "Fixed resolution (${m.groupValues[1]})" },
        Regex("""^Sesión activa: (.+)$""") to { m -> "Active session: ${m.groupValues[1]}" },
        Regex("""^Conectado a '(.+)' \((.+)\)$""") to { m -> "Connected to '${m.groupValues[1]}' (${m.groupValues[2]})" },
        Regex("""^Autenticación VNC fallida \(código (\d+)\)(.*)$""") to { m -> "VNC authentication failed (code ${m.groupValues[1]})${m.groupValues[2]}" },
        Regex("""^Codificación VNC no soportada: (.+)$""") to { m -> "Unsupported VNC encoding: ${m.groupValues[1]}" },
        Regex("""^Handshake RFB inválido: (.+)$""") to { m -> "Invalid RFB handshake: ${m.groupValues[1]}" },
        Regex("""^Host o puerto VNC inválido \((.+)\)$""") to { m -> "Invalid VNC host or port (${m.groupValues[1]})" },
        Regex("""^VNC rechazó conexión: (.+)$""") to { m -> "VNC refused connection: ${m.groupValues[1]}" },
        Regex("""^Abrir túnel (.+)$""") to { m -> "Open tunnel ${m.groupValues[1]}" },
        Regex("""^Clave (.+) creada\.$""") to { m -> "${m.groupValues[1]} key generated." },
        Regex("""^Compartiendo en (.+)$""") to { m -> "Sharing at ${m.groupValues[1]}" },
        Regex("""^Código QR para (.+)$""") to { m -> "QR code for ${m.groupValues[1]}" },
        Regex("""^Error SSH: (.+)$""") to { m -> "SSH error: ${m.groupValues[1]}" },
        Regex("""^JSON inválido: (.+)$""") to { m -> "Invalid JSON: ${m.groupValues[1]}" },
        Regex("""^Limpieza terminó \((\d+)\): (.+)$""") to { m -> "Cleanup finished (${m.groupValues[1]}): ${m.groupValues[2]}" },

        // Privileged controls & SystemUI
        Regex("""^Canal activo: (.+)$""") to { m -> "Active channel: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}" },
        Regex("""^Comando \(ejecuta vía (.+)\)$""") to { m -> "Command (runs via ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)})" },
        Regex("""^Escala de fuente: (.+)$""") to { m -> "Font scale: ${m.groupValues[1]}" },
        Regex("""^Esta acción ejecutará '(.+)' con privilegios Root\. ¿Deseas continuar\?$""") to { m ->
            "This action will run '${m.groupValues[1]}' with Root privileges. Continue?"
        },
        Regex("""^Governor CPU actual: (.+) \(solo Root\)$""") to { m -> "Current CPU governor: ${m.groupValues[1]} (Root only)" },
        Regex("""^Restauración completada \((\d+)/(\d+) ajustes\)\.$""") to { m ->
            "Restore completed (${m.groupValues[1]}/${m.groupValues[2]} settings)."
        },
        Regex("""^¿Quitar '(.+)' \((.+)\) para el usuario actual manteniendo sus datos\? Podrás restaurarla con el campo 'Restaurar paquete'\.$""") to { m ->
            "Uninstall '${m.groupValues[1]}' (${m.groupValues[2]}) for user 0 keeping its data? You can restore it anytime via 'Restore package'."
        },
        Regex("""^Método: (.+)$""") to { m -> "Method: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}" },
        Regex("""^Excluida de Doze: (.+)$""") to { m -> "Whitelisted from Doze: ${m.groupValues[1]}" },
        Regex("""^Governor no soportado por este kernel: (.+)$""") to { m -> "CPU governor unsupported by kernel: ${m.groupValues[1]}" },
        Regex("""^Módulo '(.+)' (activado|desactivado) \(aplica al reiniciar\)\.$""") to { m ->
            val st = if (m.groupValues[2] == "activado") "enabled" else "disabled"
            "Module '${m.groupValues[1]}' $st (takes effect on reboot)."
        },
        Regex("""^Permiso concedido a (.+)\.$""") to { m -> "Permission granted to ${m.groupValues[1]}." },
        Regex("""^Permiso inválido: (.+)$""") to { m -> "Invalid permission: ${m.groupValues[1]}" },
        Regex("""^Resolución ajustada a (.+)\.$""") to { m -> "Resolution set to ${m.groupValues[1]}." },
        Regex("""^Rotación fijada \((.+)\)\.$""") to { m -> "Rotation locked (${m.groupValues[1]})." },
        Regex("""^Tasa de refresco solicitada: (.+) Hz\.$""") to { m -> "Requested refresh rate: ${m.groupValues[1]} Hz." },
        Regex("""^Indicador de toques: (activo|apagado)\.$""") to { m ->
            "Show taps indicator: ${if (m.groupValues[1] == "activo") "on" else "off"}."
        },
        Regex("""^Modo noche del sistema: (.+)\.$""") to { m -> "System night mode: ${m.groupValues[1]}." },
        Regex("""^Barra rápida actualizada \((.+)\)\.$""") to { m -> "Quick Settings updated (${m.groupValues[1]})." },
        Regex("""^Iconos actualizados \((.+)\)\.$""") to { m -> "Icons updated (${m.groupValues[1]})." },
        Regex("""^Requiere Root, Shizuku o ejecutar: (.+)$""") to { m -> "Requires Root, Shizuku, or run: ${m.groupValues[1]}" },
        Regex("""^elevación falló \((\d+)\): (.+)$""") to { m -> "elevation failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Falló \((\d+)\): (.+)$""") to { m -> "Failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Falló force-stop \((\d+)\): (.+)$""") to { m -> "force-stop failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Error (Doze|ahorro|ajustando Hz|ajustando fuente|configurando DNS|de rotación|inmersivo|limpiando caché|pm grant|reiniciando) \((\d+)\): (.+)$""") to { m ->
            "Error (${m.groupValues[1]}, ${m.groupValues[2]}): ${m.groupValues[3]}"
        },
        Regex("""^No se pudo (actualizar el módulo|aplicar wm size|cambiar governor|desinstalar|restaurar) \((\d+)\): (.+)$""") to { m ->
            "Could not apply action (${m.groupValues[2]}): ${m.groupValues[3]}"
        },

        // Monitor / Processes / ViewModel / Compatibility / Diagnostics
        Regex("""^Activo en rootfs \((.+)\)$""") to { m -> "Running in rootfs (${m.groupValues[1]})" },
        Regex("""^Detenido · listo en (.+)$""") to { m -> "Stopped · ready at ${m.groupValues[1]}" },
        Regex("""^Proceso (\d+) terminado vía (Shizuku|root \(SIGKILL\))$""") to { m ->
            "Process ${m.groupValues[1]} terminated via ${m.groupValues[2]}"
        },
        Regex("""^Shizuku kill falló \((\d+)\): (.+)$""") to { m -> "Shizuku kill failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Sin permiso para matar PID (\d+)$""") to { m -> "No permission to kill PID ${m.groupValues[1]}" },
        Regex("""^Android impide matar PID (\d+) de otra app sin root/Shizuku$""") to { m ->
            "Android blocks killing PID ${m.groupValues[1]} of another app without root/Shizuku"
        },
        Regex("""^Riesgo crítico: binarios \.so sin alineación de 16 KB en entorno (\d+) KB / API (\d+)\.$""") to { m ->
            "Critical risk: .so binaries lack 16 KB alignment in ${m.groupValues[1]} KB / API ${m.groupValues[2]} environment."
        },
        Regex("""^Binarios alineados para páginas de (\d+) KB\.$""") to { m ->
            "Binaries aligned for ${m.groupValues[1]} KB pages."
        },
        Regex("""^Disponible para migrar \(uid (\d+)\)\.$""") to { m ->
            "Ready to migrate (uid ${m.groupValues[1]})."
        },
        Regex("""^Probe denegado por SELinux \((.+)\)\.$""") to { m ->
            "Probe denied by SELinux (${m.groupValues[1]})."
        },
        Regex("""^APT: (.+) instalado$""") to { m -> "APT: ${m.groupValues[1]} installed" },
        Regex("""^Nombre de paquete inválido: (.+)$""") to { m -> "Invalid package name: ${m.groupValues[1]}" },
        Regex("""^Iniciando migración (.+) → (.+)\.\.\.$""") to { m ->
            "Starting migration ${m.groupValues[1]} → ${m.groupValues[2]}..."
        },
        Regex("""^Migración completada → (.+)$""") to { m -> "Migration complete → ${m.groupValues[1]}" },
        Regex("""^REVERSIÓN automática chroot → proot: (.+)$""") to { m ->
            "Automatic fallback chroot → proot: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}"
        },
        Regex("""^Motor activo: (.+)$""") to { m -> "Active engine: ${m.groupValues[1]}" },
        Regex("""^Shizuku activo \(uid=(\d+)\)$""") to { m -> "Shizuku active (uid=${m.groupValues[1]})" },
        Regex("""^Binder activo · uid=(\d+)$""") to { m -> "Binder active · uid=${m.groupValues[1]}" },
        Regex("""^Verificar privilegios \(uid=(\d+)\)$""") to { m -> "Verify privileges (uid=${m.groupValues[1]})" },
        Regex("""^Abre Shizuku y concede root \((.+)\)$""") to { m -> "Open Shizuku and grant root (${m.groupValues[1]})" },
        Regex("""^Dispositivo sondeado: (.+) · (\d+) apps · (\d+) lib\*\.so$""") to { m ->
            "Device probed: ${m.groupValues[1]} · ${m.groupValues[2]} apps · ${m.groupValues[3]} lib*.so"
        },
        Regex("""^Error catálogo: (.+)$""") to { m -> "Catalog error: ${m.groupValues[1]}" },
        Regex("""^Error guardando captura: (.+)$""") to { m -> "Screenshot save error: ${m.groupValues[1]}" },
        Regex("""^UsageStatsManager real \((\d+)\) \+ ventanas BrowKnow$""") to { m ->
            "Live UsageStatsManager (${m.groupValues[1]}) + BrowKnow windows"
        },
        Regex("""^Se requiere elevación · (.+)$""") to { m -> "Elevation required · ${m.groupValues[1]}" },
        Regex("""^Clonada de (.+) \((.+)\)$""") to { m -> "Cloned from ${m.groupValues[1]} (${m.groupValues[2]})" },
        Regex("""^PTY interactivo activo \((.+)\) · Ctrl\+C / ANSI listo$""") to { m ->
            "Interactive PTY active (${m.groupValues[1]}) · Ctrl+C / ANSI ready"
        },
        Regex("""^Instalado en (.+)\. Reinicia el dispositivo para activar el overlay RRO de SystemUI\.$""") to { m ->
            "Installed in ${m.groupValues[1]}. Reboot device to activate SystemUI RRO overlay."
        },
        Regex("""^Módulo exportado \((\d+) KB\)\. Flashéalo en Magisk, KernelSU o APatch\.$""") to { m ->
            "Module exported (${m.groupValues[1]} KB). Flash it via Magisk, KernelSU, or APatch."
        },
        Regex("""^Error exportando módulo: (.+)$""") to { m -> "Error exporting module: ${m.groupValues[1]}" },
        Regex("""^Error (creando|exportando|restaurando) snapshot: (.+)$""") to { m ->
            "Snapshot ${m.groupValues[1]} error: ${m.groupValues[2]}"
        },
        Regex("""^Error (creando|restaurando) snapshot \((\d+)\): (.+)$""") to { m ->
            "Snapshot error (${m.groupValues[2]}): ${m.groupValues[3]}"
        },
        Regex("""^Error ejecutando vía Shizuku binder: (.+)$""") to { m ->
            "Error running via Shizuku binder: ${m.groupValues[1]}"
        },
        Regex("""^Permiso Shizuku ya concedido \(uid=(\d+)\)\.$""") to { m ->
            "Shizuku permission already granted (uid=${m.groupValues[1]})."
        },
        Regex("""^No se pudo solicitar permiso Shizuku: (.+)$""") to { m ->
            "Could not request Shizuku permission: ${m.groupValues[1]}"
        },
        Regex("""^Este paquete tiene requisito need=(\d+) \((.+)\)\. Tras elevar y migrar se instalará automáticamente\.$""") to { m ->
            "This package requires need=${m.groupValues[1]} (${m.groupValues[2]}). It will install automatically after elevating and migrating."
        },
        Regex("""^Paquete: (.+)$""") to { m -> "Package: ${m.groupValues[1]}" },
        Regex("""^Modo: (.+) · API (\d+)$""") to { m ->
            "Mode: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)} · API ${m.groupValues[2]}"
        },
        Regex("""^motor: (.+)$""") to { m -> "engine: ${m.groupValues[1]}" },
        Regex("""^Detectado: su=(.+) · Shizuku=(.+) · userns=(.+) · uid=(\d+)$""") to { m ->
            val shz = if (m.groupValues[2] == "instalado") "installed" else m.groupValues[2]
            "Detected: su=${m.groupValues[1]} · Shizuku=$shz · userns=${m.groupValues[3]} · uid=${m.groupValues[4]}"
        },
        Regex("""^Nivel térmico: (.+)$""") to { m ->
            "Thermal level: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}"
        },
        Regex("""^Modo '(.+)' aplicado\.$""") to { m -> "Workspace '${m.groupValues[1]}' applied." },
        Regex("""^Modo '(.+)' guardado\.$""") to { m -> "Workspace '${m.groupValues[1]}' saved." },
        Regex("""^Conectando acceso directo: (.+)\.\.\.$""") to { m -> "Connecting shortcut: ${m.groupValues[1]}..." },
        Regex("""^Instalar (.+)$""") to { m -> "Install ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}" },
        Regex("""^Finalizar (.+)$""") to { m -> "Terminate ${m.groupValues[1]}" },
        Regex("""^Activa o desactiva la opción: (.+)\.$""") to { m ->
            "Toggles option: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}."
        },
        Regex("""^browknow-systemui-rro\.zip · Gestor: (.+)\. Overlay RRO firmado \(target: com\.android\.systemui, Android 12–16\) \+ script service\.sh para persistir Monet, blur y tiles al reiniciar\.$""") to { m ->
            "browknow-systemui-rro.zip · Manager: ${m.groupValues[1]}. Signed RRO overlay (target: com.android.systemui, Android 12–16) + service.sh script to persist Monet, blur, and tiles on reboot."
        },
        Regex("""^No se pudo lanzar desinstalación de (.+)$""") to { m -> "Could not launch uninstall for ${m.groupValues[1]}" },
        Regex("""^No se pudo crear '(.+)' \(permiso denegado\)$""") to { m -> "Could not create '${m.groupValues[1]}' (permission denied)" },
        Regex("""^No se pudo crear '(.+)'$""") to { m -> "Could not create '${m.groupValues[1]}'" },
        Regex("""^No se pudo abrir (.+)$""") to { m -> "Could not open ${m.groupValues[1]}" },
        Regex("""^cd: (.+): No existe el directorio$""") to { m -> "cd: ${m.groupValues[1]}: No such directory" },
        Regex("""^cd: (.+): no existe$""") to { m -> "cd: ${m.groupValues[1]}: does not exist" },
        Regex("""^bash: cd: (.+): No existe el directorio$""") to { m -> "bash: cd: ${m.groupValues[1]}: No such directory" },
        Regex("""^cat: (.+): No existe el archivo$""") to { m -> "cat: ${m.groupValues[1]}: No such file" },
        Regex("""^ls: no hay entradas en '(.+)'$""") to { m -> "ls: no entries in '${m.groupValues[1]}'" },
        Regex("""^app no encontrada: '(.+)'$""") to { m -> "app not found: '${m.groupValues[1]}'" },
        Regex("""^Rotación de sistema → (.+)$""") to { m -> "System rotation → ${m.groupValues[1]}" },
        Regex("""^Fondo cambiado a (.+)$""") to { m -> "Wallpaper changed to ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}" },
        Regex("""^sudo: uid=(\d+) no es root\. Ejecuta 'su' o vincula Shizuku root\.$""") to { m ->
            "sudo: uid=${m.groupValues[1]} is not root. Run 'su' or bind Shizuku root."
        },
        Regex("""^bash: (.+): orden no encontrada\. Prueba 'help'\.$""") to { m ->
            "bash: ${m.groupValues[1]}: command not found. Try 'help'."
        },
        Regex("""^Actualizando índices de (.+)\.\.\.$""") to { m -> "Updating package indexes from ${m.groupValues[1]}..." },
        Regex("""^Sin resultados para '(.+)'$""") to { m -> "No matches for '${m.groupValues[1]}'" },
        Regex("""^E: No se encontró el paquete '(.+)'$""") to { m -> "E: Unable to locate package '${m.groupValues[1]}'" },
        Regex("""^Solicitando instalación de (.+)\.\.\.$""") to { m -> "Requesting install of ${m.groupValues[1]}..." },
        Regex("""^Motor actual: (.+) · uso: runtime proot\|chroot$""") to { m ->
            "Current engine: ${m.groupValues[1]} · usage: runtime proot|chroot"
        },
        Regex("""^Matriz de compatibilidad (.+) \(API (\d+)\):$""") to { m ->
            "Compatibility matrix ${m.groupValues[1]} (API ${m.groupValues[2]}):"
        },
        Regex("""^unshare: namespace de usuario verificado \(uid=(\d+)\)$""") to { m ->
            "unshare: user namespace verified (uid=${m.groupValues[1]})"
        },
        Regex("""^systemctl: usa la app Monitor para alternar servicios en vivo \((.+)\)$""") to { m ->
            "systemctl: use the Monitor app to toggle live services (${m.groupValues[1]})"
        },
        Regex("""^(.+) ítems$""") to { m -> "${m.groupValues[1]} items" },
        Regex("""^Sin permiso de lectura: (.+)$""") to { m -> "No read permission: ${m.groupValues[1]}" },
        Regex("""^Tiempo de espera agotado \((.+)ms\)\.$""") to { m -> "Timed out (${m.groupValues[1]}ms)." },
        Regex("""^Error ejecutando shell local: (.+)$""") to { m -> "Error running local shell: ${m.groupValues[1]}" },
        Regex("""^Panel del sistema abierto para (.+)$""") to { m -> "System settings panel opened for ${m.groupValues[1]}" },
        Regex("""^Reparación dpkg finalizó con código (\d+)$""") to { m -> "dpkg repair finished with exit code ${m.groupValues[1]}" },
        Regex("""^APT completado tras reparar bloqueo dpkg \(intento (\d+)\)$""") to { m ->
            "APT completed after clearing dpkg lock (attempt ${m.groupValues[1]})"
        },
        Regex("""^APT sigue bloqueado por dpkg tras (\d+) reparaciones$""") to { m ->
            "APT still locked by dpkg after ${m.groupValues[1]} repair attempts"
        },
        Regex("""^APT finalizó con código (\d+)$""") to { m -> "APT finished with exit code ${m.groupValues[1]}" },
        Regex("""^Error ejecutando APT: (.+)$""") to { m -> "Error running APT: ${m.groupValues[1]}" },
        Regex("""^libproot\.so no encontrado en (.+)$""") to { m -> "libproot.so not found at ${m.groupValues[1]}" },
        Regex("""^Error invocando libproot\.so: (.+)$""") to { m -> "Error invoking libproot.so: ${m.groupValues[1]}" },
        Regex("""^No hay rootfs Linux instalado en (.+)\. Descárgalo o impórtalo en Sesión\.$""") to { m ->
            "No Linux rootfs installed at ${m.groupValues[1]}. Download or import one in Session."
        },
        Regex("""^Timeout ejecutando dentro de proot \((.+)ms\)\.$""") to { m -> "Timed out inside proot (${m.groupValues[1]}ms)." },
        Regex("""^Error ejecutando proot: (.+)$""") to { m -> "Error running proot: ${m.groupValues[1]}" },
        Regex("""^Timeout ejecutando en chroot \((.+)ms\)\.$""") to { m -> "Timed out in chroot (${m.groupValues[1]}ms)." },
        Regex("""^Error ejecutando chroot \(verifica root su\): (.+)$""") to { m -> "Error running chroot (verify root su): ${m.groupValues[1]}" },
        Regex("""^Audio Linux activo \((.+) Hz estéreo\)$""") to { m -> "Linux Audio active (${m.groupValues[1]} Hz stereo)" },
        Regex("""^Audio Linux en espera: (.+)$""") to { m -> "Linux Audio standby: ${m.groupValues[1]}" },
        Regex("""^Catálogo LXC HTTP (\d+)$""") to { m -> "LXC Catalog HTTP ${m.groupValues[1]}" },
        Regex("""^Espacio insuficiente \((.+) libres; se requieren al menos (.+)\)\.$""") to { m ->
            "Insufficient storage (${m.groupValues[1]} free; at least ${m.groupValues[2]} required)."
        },
        Regex("""^Error descargando \((\d+)\)$""") to { m -> "Download failed (${m.groupValues[1]})" },
        Regex("""^Checksum SHA-256 inválido \(esperado (.+), obtenido (.+)\)\.$""") to { m ->
            "Invalid SHA-256 checksum (expected ${m.groupValues[1]}, got ${m.groupValues[2]})."
        },
        Regex("""^Extrayendo… (\d+) archivos/enlaces$""") to { m -> "Extracting… ${m.groupValues[1]} files/links" },
        Regex("""^Extrayendo local… (\d+) entradas$""") to { m -> "Extracting local… ${m.groupValues[1]} entries" },
        Regex("""^(.+) listo \((\d+) entradas, SHA-256 verificado\)$""") to { m ->
            "${m.groupValues[1]} ready (${m.groupValues[2]} entries, SHA-256 verified)"
        },
        Regex("""^Rootfs local extraído \((\d+) entradas\)\.$""") to { m -> "Local rootfs extracted (${m.groupValues[1]} entries)." },
        Regex("""^Carpeta inválida: (.+)$""") to { m -> "Invalid folder: ${m.groupValues[1]}" },
        Regex("""^Sirviendo (.+) en (.+)$""") to { m -> "Serving ${m.groupValues[1]} at ${m.groupValues[2]}" },
        Regex("""^Error iniciando HTTP: (.+)$""") to { m -> "Error starting HTTP: ${m.groupValues[1]}" },
        Regex("""^Error creando snapshot \((\d+)\): (.+)$""") to { m -> "Snapshot create failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Error restaurando snapshot \((\d+)\): (.+)$""") to { m -> "Snapshot restore failed (${m.groupValues[1]}): ${m.groupValues[2]}" },
        Regex("""^Instalación en (.+) falló \((\d+)\): (.+)$""") to { m -> "Install on ${m.groupValues[1]} failed (${m.groupValues[2]}): ${m.groupValues[3]}" },
        Regex("""^Proceso PTY finalizado \(pid=(\d+)\)$""") to { m -> "PTY process exited (pid=${m.groupValues[1]})" },
        Regex("""^Conceder siguiente: (.+)$""") to { m ->
            "Grant next: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}"
        },
        Regex("""^Pantalla dividida: (.+) \+ (.+)$""") to { m ->
            "Split screen: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)} + ${AppTranslations.translate(m.groupValues[2], ResolvedLanguage.EN)}"
        },
        Regex("""^Ahorro de batería: (activado|desactivado)\.$""") to { m ->
            "Battery saver: ${if (m.groupValues[1] == "activado") "enabled" else "disabled"}."
        },
        Regex("""^Modo inmersivo actualizado \((.+)\)\.$""") to { m ->
            "Immersive mode updated (${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)})."
        },
        Regex("""^Recibido\. Estado: (.+) · uid=(\d+)\.$""") to { m ->
            "Received. Status: ${m.groupValues[1]} · uid=${m.groupValues[2]}."
        },
        Regex("""^Perfecto, lo anoto para validar en API (\d+)\.$""") to { m ->
            "Got it, noted for validation on API ${m.groupValues[1]}."
        },
        Regex("""^Perfil (\d+)$""") to { m -> "Profile ${m.groupValues[1]}" },
        Regex("""^(\d+) procesos · (\d+) sensores$""") to { m -> "${m.groupValues[1]} processes · ${m.groupValues[2]} sensors" },
        Regex("""^Modo cambiado a (.+)$""") to { m -> "Mode switched to ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}" },
        Regex("""^Quitar de '(.+)'$""") to { m -> "Remove from '${m.groupValues[1]}'" },
        Regex("""^Añadir a '(.+)'$""") to { m -> "Add to '${m.groupValues[1]}'" },
        Regex("""^Compartir (.+)$""") to { m -> "Share ${m.groupValues[1]}" },
        Regex("""^Alineado: pageSize=(\d+) KB · (.+)$""") to { m ->
            "Aligned: pageSize=${m.groupValues[1]} KB · ${if (m.groupValues[2] == "alineado") "aligned" else m.groupValues[2]}"
        },
        Regex("""^pageSize=(\d+) KB · (alineado|NO alineado)$""") to { m ->
            "pageSize=${m.groupValues[1]} KB · ${if (m.groupValues[2] == "alineado") "aligned" else "NOT aligned"}"
        },
        Regex("""^Mover: (.+)$""") to { m ->
            "Move: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}"
        },
        Regex("""^Suelta para mover a: (.+)$""") to { m ->
            "Drop to move to: ${AppTranslations.translate(m.groupValues[1], ResolvedLanguage.EN)}"
        },
        Regex("""^Arrastrar widget (.+)$""") to { m ->
            "Drag widget ${m.groupValues[1]}"
        }
    )
}
