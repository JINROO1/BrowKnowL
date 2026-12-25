package com.browknow.launcher.platform

import androidx.compose.runtime.Immutable

@Immutable
data class ActionTooltipInfo(
    val title: String,
    val description: String
)

/**
 * Provides clear bilingual (ES/EN) functional explanations shown when the user
 * long-presses any button, icon button, chip, quick tile, or tab in BrowKnow Launcher.
 */
object ActionTooltipRegistry {

    fun describe(
        rawLabel: String,
        customTooltip: String? = null,
        lang: ResolvedLanguage = AppI18n.resolveLanguage()
    ): ActionTooltipInfo {
        val clean = rawLabel.trim()
        val displayTitle = if (clean.isNotEmpty()) {
            AppI18n.tr(clean, lang)
        } else {
            if (lang == ResolvedLanguage.EN) "Control" else "Control"
        }

        if (!customTooltip.isNullOrBlank()) {
            return ActionTooltipInfo(displayTitle, AppI18n.tr(customTooltip, lang))
        }

        val key = clean.lowercase()
        val exact = EXACT_TOOLTIPS[key]
        if (exact != null) {
            return ActionTooltipInfo(
                displayTitle,
                if (lang == ResolvedLanguage.EN) exact.second else exact.first
            )
        }

        val fallback = dynamicTooltip(key, clean, lang)
        return ActionTooltipInfo(displayTitle, fallback)
    }

    private fun dynamicTooltip(key: String, clean: String, lang: ResolvedLanguage): String {
        val en = lang == ResolvedLanguage.EN
        return when {
            key.startsWith("abrir ") || key.startsWith("open ") ->
                if (en) "Opens the selected app, tool, or screen directly."
                else "Abre directamente la aplicación, herramienta o pantalla seleccionada."

            key.startsWith("cerrar ") || key.startsWith("close ") ->
                if (en) "Closes this panel, session tab, or overlay."
                else "Cierra este panel, pestaña de sesión o ventana superpuesta."

            key.startsWith("eliminar ") || key.startsWith("delete ") || key.startsWith("quitar ") ->
                if (en) "Removes the selected item or configuration permanently."
                else "Elimina el elemento o configuración seleccionada."

            key.startsWith("aplicar ") || key.startsWith("apply ") ->
                if (en) "Applies this preset or configuration immediately to the system."
                else "Aplica este perfil o configuración inmediatamente al sistema."

            key.startsWith("ejecutar ") || key.startsWith("run ") ->
                if (en) "Executes this command, diagnostic probe, or script right now."
                else "Ejecuta esta orden, sonda de diagnóstico o script ahora mismo."

            key.startsWith("descargar ") || key.startsWith("download ") ->
                if (en) "Downloads and verifies the selected Linux rootfs archive."
                else "Descarga y verifica con SHA-256 el rootfs Linux seleccionado."

            key.startsWith("agregar a:") || key.startsWith("add to:") ->
                if (en) "Adds the selected shortcut or widget to this Home screen page."
                else "Añade el atajo o widget elegido a esta pantalla del Inicio."

            key.startsWith("+ añadir a") || key.startsWith("✓ quitar de") ->
                if (en) "Adds or removes this app from the chosen Home folder."
                else "Añade o quita esta aplicación de la carpeta de Inicio elegida."

            key.startsWith("pantalla ") || key.startsWith("page ") ->
                if (en) "Selects or manages this workspace page on the Home screen."
                else "Selecciona o gestiona esta pantalla de trabajo en el Inicio."

            key.startsWith("editar widget ") ->
                if (en) "Opens customization options to resize or move this widget."
                else "Abre opciones para cambiar tamaño o mover este widget."

            key.startsWith("subir ") ->
                if (en) "Moves this item earlier in the layout order."
                else "Mueve este elemento hacia arriba en el orden."

            key.startsWith("bajar ") ->
                if (en) "Moves this item later in the layout order."
                else "Mueve este elemento hacia abajo en el orden."

            key.startsWith("vuelta") || key.startsWith("lap") ->
                if (en) "Records or inspects an intermediate stopwatch lap."
                else "Registra o consulta una vuelta parcial del cronómetro."

            key.endsWith(" hz") ->
                if (en) "Requests the display controller to switch to this refresh rate."
                else "Solicita al controlador de pantalla usar esta tasa de refresco."

            key.endsWith("x") && key.dropLast(1).toFloatOrNull() != null ->
                if (en) "Applies this speed/scale multiplier to the system."
                else "Aplica este multiplicador de velocidad o escala al sistema."

            clean.contains(".") && !clean.contains(" ") ->
                if (en) "Selects '$clean' as the active option, mirror, or DNS host."
                else "Selecciona '$clean' como opción, réplica o servidor activo."

            clean.isNotBlank() ->
                if (en) "Runs or toggles the \"${displayFallbackEn(clean)}\" action in BrowKnow."
                else "Ejecuta o alterna la acción \"$clean\" dentro de BrowKnow."

            else ->
                if (en) "Executes this control's primary action."
                else "Ejecuta la acción principal de este control."
        }
    }

    private fun displayFallbackEn(s: String): String = AppTranslations.translate(s, ResolvedLanguage.EN)

    private val EXACT_TOOLTIPS: Map<String, Pair<String, String>> = mapOf(
        // Core navigation & shell chrome
        "atrás" to ("Vuelve al paso anterior o cierra la ventana y panel activo." to "Returns to the previous step or closes the active panel/window."),
        "inicio" to ("Minimiza ventanas y regresa inmediatamente a las pantallas de Inicio." to "Minimizes active windows and returns to your Home pages."),
        "multitarea" to ("Muestra las apps recientes para cambiar entre ellas o usar pantalla dividida." to "Shows recent apps to switch quickly or launch split-screen mode."),
        "abrir cajón de aplicaciones" to ("Despliega todas las apps Android instaladas y herramientas Linux." to "Opens the full drawer with all installed Android apps and Linux tools."),
        "abrir cajón de apps" to ("Despliega todas las apps Android instaladas y herramientas Linux." to "Opens the full drawer with all installed Android apps and Linux tools."),
        "abrir panel rápido" to ("Abre los controles de Wi-Fi, brillo, volumen, avisos, audio Linux y servidor HTTP." to "Opens Quick Settings for Wi-Fi, brightness, volume, alerts, Linux audio, and HTTP share."),
        "abrir paleta de comandos" to ("Abre la paleta rápida (⌘K) para buscar apps, archivos, comandos Linux o web." to "Opens the quick command palette (⌘K) to launch apps, files, Linux commands, or search."),
        "búsqueda global" to ("Busca al instante entre apps Android, paquetes Debian, perfiles VNC, archivos y comandos." to "Instantly searches Android apps, Debian packages, VNC profiles, files, and commands."),
        "bloquear pantalla" to ("Activa la pantalla de bloqueo de BrowKnow (con biometría/PIN si está habilitada)." to "Locks the BrowKnow launcher screen (requires biometrics/PIN if enabled)."),
        "panel de estudio y pruebas" to ("Abre el panel de simulación y pruebas para depurar modos de privilegio, temas y compatibilidad." to "Opens the Studio testing panel to inspect privilege modes, UI layout presets, and themes."),
        "estudio →" to ("Abre el panel rápido de estudio para probar temas, proporciones y capacidades simuladas." to "Opens the Studio panel to test themes, aspect ratios, and simulated capabilities."),
        "alternar sonido" to ("Activa o silencia los efectos de sonido y vibración del launcher." to "Mutes or unmutes launcher feedback sounds and haptics."),
        "cerrar" to ("Cierra la ventana, diálogo o barra actual." to "Closes the current window, dialog, or overlay."),
        "cerrar app" to ("Cierra la app activa y vuelve al escritorio del launcher." to "Closes the active app window and returns to the launcher Home."),
        "dividir" to ("Abre otra app junto a esta en pantalla dividida horizontal o vertical." to "Opens a second app side-by-side in split-screen mode."),
        "volver" to ("Regresa a la vista o carpeta anterior." to "Navigates back to the previous view or folder."),

        // Quick settings tiles
        "wi-fi" to ("Abre o alterna el estado Wi-Fi del teléfono (vía panel o privilegios)." to "Toggles or opens system Wi-Fi controls (via Settings panel or elevated privileges)."),
        "wi-fi activo" to ("Control de Wi-Fi del dispositivo." to "Controls device Wi-Fi connectivity."),
        "bluetooth" to ("Abre o alterna la radio Bluetooth del dispositivo." to "Toggles or opens device Bluetooth controls."),
        "bluetooth activo" to ("Control de Bluetooth del dispositivo." to "Controls device Bluetooth radio."),
        "datos" to ("Alterna datos móviles (requiere Root/Shizuku) o abre el panel de red." to "Toggles mobile data (Root/Shizuku) or opens cellular settings."),
        "datos móviles" to ("Control de red móvil." to "Controls mobile network data."),
        "no mol." to ("Activa o desactiva el modo No molestar del sistema." to "Toggles Android Do Not Disturb mode."),
        "no molestar" to ("Activa o desactiva el modo No molestar del sistema." to "Toggles Android Do Not Disturb mode."),
        "linterna" to ("Enciende o apaga el flash LED de la cámara como linterna." to "Turns the rear camera LED flashlight on or off."),
        "rotación" to ("Alterna rotación automática, vertical fija u horizontal." to "Cycles screen rotation between Auto, Portrait, and Landscape."),
        "ahorro" to ("Activa el ahorro de batería del sistema o abre su configuración." to "Enables system battery saver (or opens battery settings)."),
        "captura" to ("Toma una captura de la pantalla de BrowKnow y la guarda en Galería/Pictures." to "Captures the BrowKnow screen and saves it to Gallery/Pictures."),
        "audio linux on" to ("Puente de audio PulseAudio → Android AudioTrack activo. Toca para silenciar." to "PulseAudio → Android AudioTrack audio bridge is active. Tap to disable."),
        "audio linux off" to ("Enciende el puente de audio para escuchar apps del escritorio Linux en tu teléfono." to "Enables the PulseAudio bridge to hear Linux desktop audio on your phone."),
        "http on" to ("Servidor HTTP local compartiendo tus archivos por Wi-Fi. Toca para detener." to "Local Wi-Fi HTTP file server is running. Tap to stop sharing."),
        "http wi-fi" to ("Inicia un servidor HTTP local en Downloads para compartir archivos por navegador o QR." to "Starts a local HTTP server in Downloads to share files via browser or QR code."),
        "pro / red" to ("Abre Ajustes → Pro y Red para gestionar Workspaces, claves SSH y scripts." to "Opens Settings → Pro & Net for Workspaces, SSH keys, and automation scripts."),
        "avión" to ("Abre el panel de modo avión y radios inalámbricas." to "Opens system airplane mode and wireless radio controls."),
        "ubicación" to ("Abre los ajustes de ubicación GPS del teléfono." to "Opens system GPS and location settings."),

        // Settings tabs & Language
        "general" to ("Configura brillo, volumen, idioma, radios, navegación y bloqueo biométrico." to "Configure brightness, volume, language, radios, navigation, and biometric lock."),
        "fondo" to ("Personaliza fondos procedurales, imágenes propias, tema oscuro y colores de acento." to "Customize procedural wallpapers, gallery images, dark mode, and accent colors."),
        "permisos" to ("Revisa y concede permisos estándar y especiales (Todos los archivos, Overlay, Home)." to "Inspect and grant standard and special Android permissions (All Files, Overlay, Home)."),
        "compat" to ("Evalúa compatibilidad real con Android 14/15/16, alineación 16 KB y Predictive Back." to "Check real Android 14/15/16 compatibility, 16 KB page alignment, and Predictive Back."),
        "barra sistema" to ("Modifica tiles reales de SystemUI, iconos ocultos, animaciones, DPI y Monet." to "Customize real SystemUI tiles, status bar icons, animations, DPI, and Monet colors."),
        "widgets" to ("Configura tarjetas de inicio, páginas múltiples, cuadrícula, forma de iconos y widgets Android." to "Configure Home cards, multi-page layouts, grid density, icon shapes, and Android widgets."),
        "avanzado" to ("Ajustes avanzados, caché, registros y restauración de fábrica del launcher." to "Advanced launcher internals, cache cleanup, logs, and factory reset tools."),
        "pro y red" to ("Workspaces, generador de claves SSH biométrico, túneles SSH, scripts de inicio y respaldo JSON." to "Workspaces, biometric SSH keys, SSH tunnels, startup scripts, and JSON backup."),
        "privilegios" to ("Centro Root/Shizuku para resolución, Hz, DNS privado, batería, apps congeladas y módulos." to "Root/Shizuku control center for resolution, refresh rate, private DNS, battery, apps, and modules."),
        "automático (sistema)" to ("Detecta el idioma del teléfono: usa Español si el sistema está en español e Inglés para el resto." to "Auto-detects device locale: uses Spanish for Spanish devices and English otherwise."),
        "español" to ("Fuerza toda la interfaz de BrowKnow Launcher en idioma español." to "Sets the entire BrowKnow Launcher UI to Spanish."),
        "inglés" to ("Traduce y muestra toda la interfaz de BrowKnow Launcher en inglés." to "Translates and displays the entire BrowKnow Launcher UI in English."),

        // Engine & Session & Shizuku & Root
        "proot" to ("Usa libproot.so en espacio de usuario: funciona sin root ni Shizuku con total compatibilidad." to "Uses userspace libproot.so: runs Linux without root or Shizuku safely."),
        "chroot" to ("Usa montaje chroot nativo para máximo rendimiento, systemd y docker (exige root/userns)." to "Uses native chroot mounting for peak performance, systemd, and docker (requires root/userns)."),
        "iniciar sesión" to ("Arranca el contenedor Debian/Linux y los servicios configurados." to "Starts the Debian/Linux container and linked background services."),
        "detener sesión" to ("Detiene el contenedor Linux activo y los servicios vinculados." to "Stops the active Linux container and its linked services."),
        "cambiar motor" to ("Abre Motor y privilegios para alternar entre proot y chroot." to "Opens Engine & Privileges to switch between proot and chroot."),
        "importar local" to ("Permite seleccionar un archivo .tar, .tar.gz o .tar.xz local e instalarlo como rootfs." to "Lets you pick a local .tar, .tar.gz, or .tar.xz archive to install as Linux rootfs."),
        "probar proot" to ("Ejecuta una prueba real con libproot.so --version para verificar la librería nativa 16 KB." to "Runs a live test with libproot.so --version to verify the native 16 KB binary."),
        "actualizar catálogo" to ("Consulta en vivo images.linuxcontainers.org para listar las imágenes oficiales disponibles." to "Fetches the live official distro index from images.linuxcontainers.org."),
        "eliminar rootfs instalado" to ("Borra completamente el rootfs Linux instalado para liberar almacenamiento." to "Removes the installed Linux rootfs directory to free device storage."),
        "cancelar" to ("Cancela la operación o diálogo actual sin aplicar cambios." to "Cancels the current action or closes the dialog without making changes."),
        "solicitar root" to ("Invoca el binario su para comprobar o conceder acceso de superusuario (uid 0)." to "Invokes the su binary to verify or grant superuser access (uid 0)."),
        "solicitar root (su)" to ("Invoca el binario su para elevar BrowKnow a privilegios root reales (uid 0)." to "Invokes the su binary to elevate BrowKnow to real root privileges (uid 0)."),
        "probar su real" to ("Ejecuta id en su para comprobar si el dispositivo concede uid=0 a BrowKnow." to "Runs id via su to verify whether this device grants uid=0 to BrowKnow."),
        "revocar root" to ("Desvincula los privilegios root en BrowKnow y vuelve al modo seguro." to "Revokes root state inside BrowKnow and reverts safely."),
        "solicitar permiso" to ("Abre el diálogo nativo de Shizuku para conceder permiso binder a BrowKnow." to "Triggers the native Shizuku dialog to grant binder permission to BrowKnow."),
        "iniciar adb" to ("Prepara o inicia el servicio Shizuku mediante depuración inalámbrica ADB (uid 2000)." to "Starts or connects the Shizuku service via wireless ADB debugging (uid 2000)."),
        "iniciar root" to ("Inicia el demonio Shizuku con privilegios root (uid 0) usando el binario su." to "Starts the Shizuku daemon with root privileges (uid 0) using su."),
        "ejecutar todas las sondas (11)" to ("Ejecuta 11 diagnósticos reales sobre kernel, userns, SELinux, 16 KB y Shizuku." to "Runs 11 real diagnostic probes on kernel, userns, SELinux, 16 KB alignment, and Shizuku."),
        "reparar dpkg" to ("Libera locks de apt/dpkg atascados y reconfigura paquetes interrumpidos." to "Clears stale apt/dpkg lock files and finishes interrupted package configurations."),
        "limpiar caché apt y temporales" to ("Ejecuta apt-get clean / autoremove para liberar espacio dentro del rootfs." to "Runs apt-get clean and autoremove to reclaim disk space inside rootfs."),

        // Terminal
        "nueva pestaña" to ("Abre una nueva pestaña de consola PTY en Android (sh), Linux (proot) o Root (su)." to "Opens a new PTY console tab in Android (sh), Linux (proot), or Root (su)."),
        "limpiar pantalla" to ("Borra las líneas visibles en la terminal actual manteniendo el historial de comandos." to "Clears visible lines in the current terminal while keeping command history."),
        "buscar en salida" to ("Muestra un filtro en vivo para localizar texto o errores dentro de esta sesión." to "Opens a live filter bar to search text or errors in this session output."),
        "exportar log (.txt)" to ("Guarda toda la salida de esta sesión como archivo .txt en Descargas." to "Saves the complete output of this session to a .txt file in Downloads."),
        "copiar salida" to ("Copia al portapapeles de Android todo el texto reciente de esta terminal." to "Copies recent terminal text to the Android clipboard."),
        "iniciar pty interactivo" to ("Arranca un pseudoterminal nativo vivo compatible con vim, htop, Ctrl+C y colores ANSI." to "Starts a live native PTY supporting vim, htop, Ctrl+C, and ANSI escape sequences."),
        "detener pty vivo" to ("Cierra el proceso PTY interactivo en segundo plano." to "Stops the background interactive PTY process."),

        // VNC Desktop
        "iniciar escritorio" to ("Lanza el servidor Xtigervnc/Xvnc y XFCE/Fluxbox en el rootfs ajustado a tu pantalla." to "Starts the Xtigervnc/Xvnc server and XFCE/Fluxbox inside rootfs sized to your screen."),
        "detener x11" to ("Apaga el servidor VNC/X11 local y cierra la sesión gráfica activa." to "Stops the local X11/VNC server and disconnects the active desktop session."),
        "desconectar vnc" to ("Cierra la conexión RFB actual con el escritorio sin detener el servidor remoto." to "Disconnects the RFB viewer without terminating a remote VNC server."),
        "refrescar pantalla x11" to ("Solicita un fotograma completo actualizado del servidor VNC." to "Requests a full fresh framebuffer update from the VNC server."),
        "guardar captura del escritorio" to ("Guarda una imagen PNG del escritorio Linux actual en Galería/Pictures." to "Saves a PNG screenshot of the Linux desktop to Gallery/Pictures."),
        "pantalla completa" to ("Oculta los paneles y expande el escritorio VNC a toda la pantalla." to "Hides toolbars and expands the VNC desktop to full screen."),
        "macros" to ("Muestra atajos de teclado combinados (Ctrl+Alt+T, Alt+F4) y controles de ratón/rueda." to "Shows keyboard combo macros (Ctrl+Alt+T, Alt+F4) and mouse/scroll controls."),
        "teclado" to ("Abre el cuadro para enviar texto o teclas especiales directo al escritorio X11." to "Opens the input bar to send text or special keys straight to X11."),
        "click der." to ("Envía un clic secundario (botón derecho del ratón) al cursor en el escritorio Linux." to "Sends a right-click mouse event to the Linux desktop cursor."),
        "rueda arriba" to ("Desplaza la rueda del ratón hacia arriba sobre la ventana activa en Linux." to "Scrolls the mouse wheel up over the active Linux window."),
        "rueda abajo" to ("Desplaza la rueda del ratón hacia abajo sobre la ventana activa en Linux." to "Scrolls the mouse wheel down over the active Linux window."),
        "auto-reconectar on" to ("Reconecta automáticamente si la sesión VNC se corta temporalmente." to "Automatically reconnects if the VNC stream drops temporarily."),
        "auto-reconectar off" to ("Reconecta automáticamente si la sesión VNC se corta (actualmente desactivado)." to "Toggles automatic VNC reconnection on drop (currently disabled)."),
        "reset size" to ("Reajusta la resolución del escritorio Linux exactamente a las dimensiones actuales del teléfono." to "Resizes the Linux desktop resolution to match your phone's current screen."),

        // Files & Packages & Monitor
        "subir carpeta" to ("Navega al directorio padre en el explorador de archivos." to "Navigates up one level to the parent directory."),
        "ir a /sdcard (~)" to ("Salta directamente al almacenamiento principal compartido (/sdcard)." to "Jumps directly to the shared primary storage root (/sdcard)."),
        "archivos ocultos" to ("Muestra u oculta archivos que empiezan por punto (ej. .bashrc, .ssh)." to "Shows or hides dotfiles such as .bashrc and .ssh."),
        "nuevo archivo" to ("Crea un archivo vacío nuevo en la carpeta actual." to "Creates a new empty file in the current folder."),
        "nueva carpeta" to ("Crea una nueva carpeta en esta ruta o en la pantalla de Inicio." to "Creates a new folder at this path or on the Home screen."),
        "compartir carpeta por wi-fi (http)" to ("Sirve esta carpeta por HTTP en tu red local y genera un QR para abrirla desde otro equipo." to "Serves this folder over local Wi-Fi HTTP and generates a QR code for instant access."),
        "comprimir a zip" to ("Empaqueta el archivo o directorio seleccionado en un .zip." to "Packages the selected file or directory into a .zip archive."),
        "extraer zip aquí" to ("Descomprime el archivo .zip dentro de la carpeta actual." to "Extracts the selected .zip archive into the current folder."),
        "ejecutar apt update" to ("Sincroniza las listas de paquetes Debian mediante apt-get update." to "Refreshes Debian package lists via apt-get update."),
        "instalar paquete apt" to ("Instala el paquete Debian indicado mediante apt-get install -y." to "Installs the requested Debian package using apt-get install -y."),

        // Privileged Control Center & Pro
        "generar clave ssh" to ("Crea un par de claves SSH protegido por biometría (la clave privada nunca se muestra)." to "Generates an SSH key pair behind biometric confirmation (private key stays hidden)."),
        "copiar pública" to ("Copia la clave pública SSH al portapapeles para pegarla en authorized_keys." to "Copies your SSH public key to the clipboard for pasting into authorized_keys."),
        "copiar respaldo json" to ("Copia una exportación JSON segura de tu configuración (sin contraseñas)." to "Copies a safe JSON export of your configuration (passwords excluded)."),
        "aplicar tamaño" to ("Cambia la resolución lógica de pantalla del sistema Android mediante wm size." to "Applies a custom Android display resolution using wm size."),
        "aplicar escala de fuente" to ("Ajusta el tamaño global del texto del sistema Android (0.85x – 1.30x)." to "Sets the global Android system font scale factor (0.85x – 1.30x)."),
        "aplicar dns personalizado" to ("Configura un servidor DNS Privado (DNS-over-TLS) por hostname en Android." to "Configures a custom Private DNS (DNS-over-TLS) hostname system-wide."),
        "limpiar caché global de paquetes" to ("Solicita a Android liberar cachés temporales de todas las apps (pm trim-caches)." to "Asks Android to trim temporary caches across all apps (pm trim-caches)."),
        "restaurar valores de fábrica" to ("Devuelve resolución, DPI, escala, animaciones, DNS y Monet a sus valores stock." to "Restores resolution, DPI, font scale, animations, DNS, and Monet back to stock defaults."),
        "exportar zip" to ("Guarda el módulo browknow-systemui-rro.zip en Descargas para instalarlo en Magisk/KernelSU." to "Saves browknow-systemui-rro.zip to Downloads for manual Magisk/KernelSU flashing."),
        "instalar (root)" to ("Instala o activa el módulo RRO SystemUI directamente en /data/adb/modules con su." to "Installs/enables the SystemUI RRO module directly in /data/adb/modules via su."),

        // Utility apps
        "foto" to ("Cambia el visor CameraX a modo fotografía HD." to "Switches the live CameraX viewfinder to HD photo mode."),
        "video" to ("Cambia el visor CameraX a modo grabación de vídeo." to "Switches the live CameraX viewfinder to video recording mode."),
        "capturar foto" to ("Toma una fotografía real y la guarda en DCIM/BrowKnow." to "Captures a real photo and saves it to DCIM/BrowKnow."),
        "grabar video" to ("Inicia o detiene la grabación de vídeo en Movies/BrowKnow." to "Starts or stops video recording to Movies/BrowKnow."),
        "cambiar cámara" to ("Alterna entre la cámara trasera y la cámara frontal." to "Switches between the rear and front cameras."),
        "flash" to ("Activa o desactiva el flash para las capturas." to "Toggles camera flash illumination."),
        "nueva nota" to ("Crea y guarda una nueva nota rápida en Documents/BrowKnow." to "Creates a new note autosaved in Documents/BrowKnow."),
        "reproducir o pausar" to ("Inicia o pausa la reproducción de la pista seleccionada." to "Plays or pauses the currently selected audio track."),
        "llamar" to ("Abre el marcador del teléfono con el número indicado." to "Opens the device phone dialer with the entered number."),
        "sms" to ("Abre la app de mensajería para enviar un SMS al número indicado." to "Opens your SMS app pre-filled with the entered phone number."),
        "vuelta" to ("Registra un tiempo parcial sin detener el cronómetro." to "Records a split lap time without stopping the stopwatch."),
        "cero" to ("Reinicia el cronómetro y borra la lista de vueltas." to "Resets the stopwatch counter to zero and clears recorded laps."),

        // Widgets & Onboarding
        "agregar widget" to ("Abre el selector de widgets instalados de Android y atajos Linux/VNC." to "Opens the picker for installed Android app widgets and Linux/VNC shortcuts."),
        "añadir widget" to ("Abre el selector de widgets instalados de Android y atajos Linux/VNC." to "Opens the picker for installed Android app widgets and Linux/VNC shortcuts."),
        "añadir widget de app" to ("Abre el selector de widgets instalados del sistema Android." to "Opens the picker for installed Android app widgets."),
        "añadir atajo linux / vnc" to ("Crea un acceso directo a un comando Linux o perfil de escritorio VNC." to "Creates a shortcut for a Linux command or VNC desktop profile."),
        "añadir atajo linux/vnc" to ("Crea un acceso directo a un comando Linux o perfil de escritorio VNC." to "Creates a shortcut for a Linux command or VNC desktop profile."),
        "configurar widgets" to ("Abre el configurador de widgets para habilitar, ordenar o mover tarjetas." to "Opens widget configurator to enable, reorder, or relocate widgets."),
        "renombrar pantalla" to ("Cambia el nombre de esta pantalla del Inicio." to "Changes the label of this Home screen page."),
        "administrar pantallas" to ("Abre el diálogo para reordenar, añadir o renombrar pantallas." to "Opens the dialog to reorder, add, or rename Home screen pages."),
        "eliminar pantalla" to ("Elimina esta pantalla adicional del Inicio y reubica sus widgets en Principal." to "Removes this extra Home page and relocates its widgets to Home."),
        "1/2 ancho" to ("Cambia el widget a media columna para agruparlo junto a otro." to "Changes widget to half-width to sit alongside another widget."),
        "1/1 completo" to ("Expande el widget al ancho completo de la pantalla." to "Expands the widget to occupy the full screen width."),
        "ocultar" to ("Oculta este widget del Inicio sin borrar su configuración." to "Hides this widget from the Home screen without losing its setup."),
        "crear nueva pantalla en inicio" to ("Añade una página adicional al escritorio Home para organizar apps y widgets." to "Creates an extra Home screen page for organizing apps and widgets."),
        "omitir guía" to ("Cierra el asistente inicial y entra directamente al launcher." to "Skips the setup wizard and enters the launcher immediately."),
        "entrar a browknow" to ("Completa la configuración inicial y abre tu escritorio BrowKnow." to "Completes onboarding and opens your BrowKnow desktop.")
    )
}
