# Arquitectura de BrowKnow Launcher

Este documento describe la organización interna por capas de **BrowKnow Launcher** (`com.browknow.launcher`, `minSdk = 24`, `compileSdk/targetSdk = 37`).

## Visión general por capas

1. **Presentación y UX contextual (`shell/`, `apps/`, `design/`, `layout/`, `ui/theme/`):**
   - **Jetpack Compose + Material 3** con soporte *edge-to-edge*, `Predictive Back` y diseño adaptativo (`BkPosture`: teléfono vertical/horizontal, plegable, tablet).
   - **`design/UiTooling.kt`:** envuelve `Text`, `Icon`, `Button`, `OutlinedButton`, `TextButton`, `IconButton`, `FilterChip`, `Tab` y `ActionTooltipBox` para inyectar automáticamente **traducción en tiempo real (ES/EN)** y **tooltips flotantes al mantener pulsado cualquier control** sin afectar al clic principal.
   - `HomeSurface` usa `HorizontalPager` multipágina con `AppWidgetHost` real, **arrastre continuo (*Drag & Drop*)**, atajos Linux/VNC y dock configurable.
   - `QuickSettingsShade` expone controles reales del sistema junto con accesos directos a Escritorio VNC, Terminal, Audio Linux y servidor HTTP Wi-Fi.
   - `BrowKnowQuickWidgetProvider` provee un `AppWidgetProvider` nativo de Android (con recursos en `res/values/` y `res/values-en/`) que enruta aperturas mediante `EXTRA_OPEN_APP` en `MainActivity` (`singleTask`).

2. **Estado y persistencia (`state/`, `platform/*Store.kt`):**
   - `LauncherViewModel` gestiona el estado principal mediante `StateFlow` inmutables.
   - Almacenes especializados sin contraseñas en texto plano:
     - `LauncherExpansionStore`: páginas del Inicio, metadatos de widgets, atajos, gestos, cuadrícula, snippets y perfil de rendimiento.
     - `LauncherProStore`: forma de iconos, orden de cuadrícula/dock, tamaño del dock, tema de terminal, historial, macros VNC, scripts de arranque y túneles SSH.
     - `WorkspaceManager`: presets completos que combinan apariencia, cuadrícula, tema, rendimiento y audio.
     - `PrivilegedProfilesStore`: instantáneas JSON de ajustes del sistema y rollback seguro a valores de fábrica.

3. **Integraciones de plataforma (`platform/`):**
   - **Internacionalización y tooltips (`AppI18n`, `AppTranslations`, `AppTranslationsCatalog`, `ActionTooltipRegistry`):**
     - `AppI18n` resuelve dinámicamente el idioma entre `AUTO` (detección de `Locale` del sistema: `es` → Español, resto → English), `ES` y `EN`, propagándolo vía `LocalResolvedLanguage` y a notificaciones de servicio (`BrowKnowForegroundService`).
     - `AppTranslations` + `AppTranslationsCatalog` combinan diccionario exacto, reglas regex interpoladas y segmentación automática (`" · "`).
     - `ActionTooltipRegistry` provee explicaciones bilingües por pulsación larga para más de 100 acciones exactas y reglas dinámicas.
   - **Escritorio Linux y VNC (`RfbVncClient`, `VncResolutionHelper`, `VncLaunchScriptBuilder`, `LinuxAudioBridge`):**
     - Cliente RFB nativo en Kotlin con autoajuste dinámico a la resolución y orientación real del dispositivo.
     - Reconexión automática con retroceso exponencial (`1s → 2s → 4s`, máx. 3 intentos) protegida contra bucles en desconexión manual.
     - Calidad adaptativa vinculada a telemetría de batería/temperatura y audio PulseAudio sobre TCP.
   - **Red, QR y SSH (`LocalNetworkTools`, `QrCodeMatrix`, `SshKeyManager`, `BiometricHelper`):**
     - Servidor HTTP local LAN para compartir carpetas con generación de **códigos QR Model 2 (EC-L)** en Kotlin puro sin dependencias externas.
     - Generación de pares `Ed25519` (API 33+) o `RSA-2048` en almacenamiento privado (`filesDir/ssh/`) con protección biométrica opcional.
   - **Control privilegiado (`PrivilegedDeviceController`, `SystemUiTuner`, `RroModuleInstaller`, `ShizukuBridge`):**
     - Enrutamiento transparente entre `su`, Binder de Shizuku y `Settings.*` con `WRITE_SECURE_SETTINGS`.
     - Todas las entradas de usuario pasan por validación regex o *allow-list* antes de invocar cualquier shell.

4. **Capa nativa (ELF 16 KB · SELinux W^X):**
   - `native/browknow-core/` compila un `staticlib` en Rust y un puente JNI en C (`libbrowknow_core.so`).
   - Junto a `libproot.so`, `libtalloc.so` y `libproot-loader.so` (para `arm64-v8a` y `x86_64`), todos los binarios se enlazan con `-Wl,-z,max-page-size=16384` y se validan en CI con `llvm-readelf -l`.

## Flujo de pruebas

Todas las capas lógicas críticas se validan en JVM local con **JUnit 4 + Robolectric 4**:

- `LocalizationAndTooltipUnitTest.kt`: detección automática/manual de idioma ES/EN, traducción completa de onboarding/compliance/sondas/servicio y descripciones bilingües de `ActionTooltipRegistry`.
- `PrivilegedControlUnitTest.kt`: sanitización anti-inyección, parser `dumpsys battery`, política inmersiva, parser `module.prop` y perfiles privilegiados.
- `HighImpactFeaturesUnitTest.kt`: codificador QR, Workspaces, gestor de claves SSH y deep links del widget nativo.
- `ExpansionFeaturesUnitTest.kt` y `ExpansionCoreUnitTest.kt`: páginas del Inicio, widgets, gestos, perfiles térmicos, búsqueda global y respaldos.
- `ProFeaturesUnitTest.kt`: temas de terminal, autocompletado, macros VNC, scripts, túneles SSH y herramientas de red.
- `VncClientUnitTest.kt`: cálculo de resolución/aspecto VNC, reconexión y parser RFB.
- `StartupSmokeRobolectricTest.kt` y `UpgradeLaunchRobolectricTest.kt`: arranque del launcher, migración de estado y verificación sin bloqueos iniciales.
