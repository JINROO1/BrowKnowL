# Registro de cambios (Changelog)

Todos los cambios notables de este proyecto se documentan siguiendo [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

### Añadido — Ayuda contextual universal, idioma bilingüe completo (ES / EN) e información integrada
- **Tooltips universales por pulsación larga (`UiTooling` + `ActionTooltipRegistry`):** mantener presionado cualquier botón, chip, pestaña, icono interactivo, fila de ajuste o tile del panel rápido muestra un recuadro flotante explicando su función sin activar la acción por accidente.
- **Soporte bilingüe completo Español / Inglés (`AppI18n`, `AppTranslations`, `AppTranslationsCatalog`):**
  - Detección automática del idioma del sistema (Español en dispositivos `es`, Inglés para el resto) y selector manual **Automático (Sistema) / Español / Inglés** en **Ajustes → General**.
  - Cobertura integral en pantallas Compose, asistente inicial (Onboarding), badges/pills de estado (`OK`, `LISTO`, `VINCULADO`, `CONCEDIDO`, `OPCIONAL`, `FALTA`, pasos), diagnósticos, matriz de compatibilidad Android 14–16+, alertas de `PrivilegedDeviceController` / `SystemUiTuner`, notificaciones de `BrowKnowForegroundService` y widget nativo (`res/values-en/strings.xml`).
- **Información y guía actualizada dentro de la app:** nueva tarjeta **Información y guía de la app** en **Ajustes → General** con versión, SDK/target y guía rápida de gestos/capacidades, más documentación integrada actualizada (`SeedData.kt`).
- **Pruebas unitarias ampliadas (11 suites en JVM/Robolectric):** incorporación de `LocalizationAndTooltipUnitTest.kt` (detección de idioma, overrides persistentes, cobertura completa de onboarding/compliance/sondas y tooltips), `VncClientUnitTest.kt`, `ExpansionCoreUnitTest.kt`, `StartupSmokeRobolectricTest.kt` y `UpgradeLaunchRobolectricTest.kt`.

### Añadido — Centro de control privilegiado (**Ajustes → Privilegios**)
- **Perfiles privilegiados y restauración segura:** presets *Equilibrado*, *Juego / 120 Hz*, *Escritorio / Compacto* y *Ahorro extremo*, perfiles personalizados persistentes en JSON y botón de restauración completa a valores de fábrica.
- **Pantalla y ergonomía avanzados:** resolución personalizada (`wm size` + reset), escala de fuente del sistema, política de rotación, selector de tasa de refresco (60/90/120 Hz / Auto) y modo inmersivo global (`policy_control`).
- **Gestor de aplicaciones privilegiado:** búsqueda, filtro de apps congeladas, congelar/reactivar (`pm disable-user` / `pm enable`), detener (`am force-stop`), whitelist Doze, concesión de permisos (`pm grant`) y desinstalación/restauración reversible para usuario 0 (`pm uninstall -k --user 0`).
- **DNS Privado (DoT):** presets (*Desactivado*, *Automático*, *AdGuard*, *Cloudflare*, *Quad9*) y hostname personalizado validado contra RFC-1123.
- **Energía, batería y rendimiento:** parser real de `dumpsys battery` (nivel, salud, temperatura °C, voltaje mV, tecnología), toggle de ahorro del sistema, limpieza global `pm trim-caches` y selector de governor CPU (solo Root, allow-list del kernel).
- **Gestor de módulos y reinicio avanzado:** lectura de `/data/adb/modules/*/module.prop` con activación/desactivación de módulos Magisk/KernelSU/APatch y menú de reinicio con confirmación obligatoria (SystemUI, Sistema, Zygote, Recovery, Bootloader).
- **Consola rápida privilegiada:** catálogo filtrable de comandos `dumpsys`/`settings`/`wm`/`pm`/`cmd` con indicador del canal activo (`Root`, `Shizuku`, `WRITE_SECURE_SETTINGS`).
- **Documentación profesional:** guías en `docs/PRIVILEGED_GUIDE.md` y `docs/ARCHITECTURE.md`, además de actualización completa de `README.md`, `SECURITY.md`, `CONTRIBUTING.md` y `native/README_NATIVE.md`.

### Añadido — Productividad, Workspaces, QR, SSH y Widget nativo
- **Modos de trabajo (Workspaces):** presets *Diario*, *Desarrollo*, *Escritorio* y personalizados que aplican forma de iconos, dock, columnas, tema de terminal, perfil de rendimiento y audio en un toque.
- **Código QR puro en Kotlin (`QrCodeMatrix`):** generador Model 2 (EC-L, v1–v6) sin dependencias externas, integrado en el servidor HTTP local y en **Archivos**.
- **Vista previa segura de imágenes en Archivos:** decodificación con *downsampling* automático (`inSampleSize`) y botón para compartir cualquier carpeta por Wi-Fi con QR.
- **VNC inteligente:** calidad adaptativa (*Ahorro* / *Equilibrado* / *Nítido*) sensible a batería/temperatura y reconexión automática con retroceso exponencial (`1s → 2s → 4s`, máx. 3 intentos).
- **Controles Linux en el panel rápido (`QuickSettingsShade`):** accesos directos a Escritorio VNC, Terminal, Audio Linux, HTTP Wi-Fi y *Pro y Red*.
- **Arrastre continuo (*Drag & Drop*) en el Inicio:** reordenamiento táctil en la cuadrícula manteniendo controles accesibles `←`/`→`.
- **Gestor de claves SSH (`Ed25519` / `RSA-2048`):** almacenamiento en `filesDir/ssh/`, copia de clave pública + huella `SHA256:`, sin exponer nunca la clave privada y protegido con biometría (`BiometricPrompt`).
- **Widget nativo de Android (`BrowKnowQuickWidgetProvider`):** accesos directos a Terminal, Escritorio VNC y Ajustes con estado en vivo del servidor HTTP.

### Añadido — Launcher Multipágina, Pro y Linux/VNC
- **Inicio multipágina (`HorizontalPager`)** y **`AppWidgetHost` real** con selector buscable de widgets de cualquier aplicación instalada.
- **Atajos Linux/VNC en el Inicio**, gestos configurables, cuadrícula/iconos/etiquetas personalizables, formas de icono y tamaño del dock (`3–6`).
- **Escritorio Linux VNC integrado:** cliente RFB propio con autoajuste vertical/horizontal a la resolución real del dispositivo, auto-reparación de bloqueos `dpkg`, audio PulseAudio (`LinuxAudioBridge`), macros configurables, sensibilidad de trackpad, sesiones paralelas y soporte de teclado/ratón físico.
- **Terminal avanzada:** 5 temas de color (*Default*, *Dracula*, *Nord*, *Solarized*, *Matrix*), historial persistente, autocompletado en vivo, búsqueda en salida, snippets y exportación SAF (`.txt`).
- **Herramientas Pro y Red:** scripts de automatización, servidor HTTP local LAN, monitor de IPs/puertos (`/proc/net/tcp`), perfiles de túnel SSH (sin contraseñas), respaldos `.tar.gz` del rootfs y centro de diagnósticos/crash logs.

### Precompilado y base
- **Personalización de barra superior y módulo RRO** (**Ajustes → Barra Sistema**): `sysui_qs_tiles`, `icon_blacklist`, paleta Material You (Monet), desenfoque global, porcentaje de batería, indicador de toques, animaciones, modo noche, DPI (`wm density`) y `browknow-systemui-rro.zip`.
- **Librerías nativas de 16 KB (`0x4000`)** para `arm64-v8a` y `x86_64` (`libbrowknow_core.so`, `libtalloc.so`, `libproot.so`, `libproot-loader.so`).
- **CI/CD en GitHub Actions:** compilación, verificación ELF de 16 KB, tests Robolectric/JUnit, `SHA256SUMS.txt` y releases automáticas en tags `v*`.
