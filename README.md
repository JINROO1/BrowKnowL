<div align="center">

# BrowKnow Launcher

**Launcher nativo Android (`CATEGORY_HOME`) multipágina con widgets reales, escritorio Linux VNC integrado, entorno `proot`/`chroot` de 16 KB (SELinux W^X), centro de control privilegiado (Root / Shizuku / ADB), ayuda interactiva por pulsación larga y soporte bilingüe completo (Español / English).**

![Android](https://img.shields.io/badge/Android-7.0%E2%80%9316%2B%20(API%2024%E2%80%9337)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Rust](https://img.shields.io/badge/Rust-1.100.1-000000?logo=rust&logoColor=white)
![NDK](https://img.shields.io/badge/NDK-r27.2%20(16%20KB)-009688)
![i18n](https://img.shields.io/badge/Idiomas-ES%20%7C%20EN%20(Auto)-0EA5E9)
![Tests](https://img.shields.io/badge/Tests-Robolectric%20%2B%20JUnit-2EA043)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

[Características](#-características-principales) · [Bilingüe y Tooltips](#-ayuda-interactiva-e-idioma-bilingüe-es--en) · [Arquitectura](#-arquitectura) · [Control Privilegiado](#-control-privilegiado) · [Compilación](#-compilación-local) · [Guía Privilegiada](docs/PRIVILEGED_GUIDE.md) · [Seguridad](SECURITY.md)

</div>

---

## Tabla de contenidos

- [Visión general](#-visión-general)
- [Características principales](#-características-principales)
- [Ayuda interactiva e idioma bilingüe (ES / EN)](#-ayuda-interactiva-e-idioma-bilingüe-es--en)
- [Escritorio Linux y cliente VNC integrado](#-escritorio-linux-y-cliente-vnc-integrado)
- [Control privilegiado](#-control-privilegiado)
- [Arquitectura](#-arquitectura)
- [Librerías nativas precompiladas (16 KB / W^X)](#-librerías-nativas-precompiladas-16-kb--wx)
- [Distribuciones Linux soportadas](#-distribuciones-linux-soportadas)
- [Compilación local](#-compilación-local)
- [CI/CD con GitHub Actions](#-cicd-con-github-actions)
- [Documentación técnica](#-documentación-técnica)
- [Limitaciones conocidas](#-limitaciones-conocidas)
- [Seguridad y distribución](#-seguridad-y-distribución)
- [Contribuir y licencia](#-contribuir-y-licencia)

---

## Visión general

**BrowKnow Launcher** transforma un teléfono o tablet Android en una estación de trabajo híbrida Android + Linux sin sacrificar ergonomía móvil. Diseñado para distribución directa (*sideload*), combina:

- Un **launcher multipágina** fluido con soporte real para **widgets de cualquier aplicación Android (`AppWidgetHost`)**, arrastre continuo, carpetas inteligentes, gestos, búsqueda global y un **widget nativo propio de BrowKnow**.
- Un **entorno Linux real** (`Debian`, `Ubuntu`, `Alpine`) con `libproot.so` y librerías nativas alineadas a **16 KB (`0x4000`)** para Android 15 y 16+ (**SELinux W^X**).
- Un **cliente y lanzador VNC RFB integrado** con autoajuste vertical/horizontal a la pantalla, audio Linux → Android (PulseAudio bridge), macros, sesiones paralelas y reconexión inteligente.
- Un **Centro de Control Privilegiado** (Root / Shizuku / `WRITE_SECURE_SETTINGS`) con validación estricta anti-inyección, perfiles del sistema, gestión de módulos Magisk/KernelSU/APatch y restauración segura a valores de fábrica.
- **Accesibilidad contextual y bilingüe:** toda la interfaz se adapta automáticamente a **Español** o **English** (con selector en **Ajustes → General**) y explica cada botón, chip, icono, pestaña o tile rápido al **mantenerlo presionado**.

---

## Características principales

### Launcher, Inicio y Productividad
- **Inicio multipágina (`HorizontalPager`):** crea, renombra, reordena o elimina pantallas, con barra de atajos Linux/VNC dedicada y tarjetas informativas de sistema.
- **Widgets Android reales (`AppWidgetHost`) + Widget propio:** selector buscable de widgets de todas las apps instaladas y widget nativo `BrowKnowQuickWidgetProvider` (accesos directos a Terminal, Escritorio VNC, Ajustes y estado en vivo del servidor HTTP, traducido en `values/` y `values-en/`).
- **Personalización profunda:** arrastre continuo (*Drag & Drop*) en la cuadrícula + botones accesibles `←`/`→`, formas de iconos (`Squircle`, `Círculo`, `Redondeado`, `Gota`), tamaño configurable del dock (`3–6`), densidad, etiquetas, gestos personalizables, bloqueo biométrico por app y respaldo JSON (sin contraseñas).
- **Modos de trabajo (Workspaces):** presets completos (*Diario*, *Desarrollo*, *Escritorio*) y personalizados que cambian forma de iconos, dock, columnas, tema de terminal, perfil de rendimiento y audio en un toque.
- **Búsqueda global:** acceso unificado a apps internas/Android, páginas del Inicio, archivos recientes, perfiles VNC y comandos de terminal.
- **Asistente guiado e información integrada:** onboarding en 6 pasos (bienvenida, permisos guiados, motor/privilegios, descarga de rootfs Linux, estilo/widgets y resumen) junto con una tarjeta de **Información y guía** en **Ajustes → General**.

### Terminal, Archivos, Red y Seguridad
- **Terminal real (`ProcessBuilder` / PTY):** soporte `sh`/`su` y `proot:<cmd>`, 5 temas de color (*Default*, *Dracula*, *Nord*, *Solarized*, *Matrix*), historial persistente, autocompletado en vivo, búsqueda en salida, snippets reutilizables y exportación de logs (`.txt` vía SAF).
- **Gestor de archivos real:** navegación por raíces, vista lista/cuadrícula, editor de texto integrado, **vista previa segura de imágenes** (downsampling automático), compresión/extracción ZIP, `chmod`, búsqueda recursiva y botón **Compartir carpeta por Wi-Fi con código QR**.
- **Servidor HTTP local + Código QR puro en Kotlin:** comparte carpetas por LAN sin dependencias externas, generando códigos QR Model 2 (EC-L) directamente en pantalla.
- **Monitor de red y túneles SSH:** lectura de IPs locales, puertos TCP activos (`/proc/net/tcp`), perfiles de túnel SSH (sin contraseñas) y **gestor de claves SSH (`Ed25519` / `RSA-2048`)** con almacenamiento privado, huella `SHA256:` y protección biométrica (`BiometricPrompt`).
- **Automatización y mantenimiento Linux:** scripts de arranque (`ON_DESKTOP_START`, `ON_MANUAL`, `ON_CHARGING`), copias de seguridad `.tar.gz` del rootfs y limpieza de caché APT.
- **Centro de diagnósticos:** registro persistente del último fallo (`last_crash.txt`), 11 sondas reales del dispositivo, auditoría de compatibilidad Android 14–16+ y perfilador de batería/temperatura.

---

## Ayuda interactiva e idioma bilingüe (ES / EN)

- **Tooltips universales por pulsación larga (`design/UiTooling.kt` + `platform/ActionTooltipRegistry.kt`):**
  - Mantener presionado cualquier `Button`, `OutlinedButton`, `TextButton`, `IconButton`, `FilterChip`, `Tab`, fila de ajuste o tile del panel rápido abre un recuadro flotante no destructivo que explica qué hace exactamente el control y qué privilegios o efectos implica.
  - Incluye más de un centenar de descripciones exactas y reglas dinámicas bilingües para botones generados en vivo (apps, resoluciones, tasas de refresco, páginas del Inicio, DNS, carpetas).
- **Internacionalización completa (`platform/AppI18n.kt` + `AppTranslations.kt` + `AppTranslationsCatalog.kt`):**
  - **Detección automática del sistema:** usa **Español** cuando el idioma del dispositivo es español (`es`) y **English** para cualquier otro idioma configurado en Android.
  - **Cambio instantáneo sin reiniciar:** selector **Automático (Sistema) / Español / Inglés** en **Ajustes → General** con persistencia en preferencias.
  - **Cobertura integral:** traduce pantallas Compose, pestañas, tarjetas de onboarding, sondas de compatibilidad y diagnóstico, notificaciones del servicio en primer plano (`BrowKnowForegroundService`), respuestas de `PrivilegedDeviceController`/`SystemUiTuner` y textos del widget nativo (`res/values-en/strings.xml`).

---

## Escritorio Linux y cliente VNC integrado

| Capacidad | Descripción |
| --- | --- |
| **Autoajuste de pantalla** | Adapta automáticamente la resolución del escritorio a orientación vertical/horizontal con la relación real del dispositivo (`VncResolutionHelper`) |
| **Auto-recuperación `dpkg`** | Detecta y repara bloqueos de `dpkg`/`apt` automáticamente antes y durante la instalación de paquetes o entornos |
| **Calidad adaptativa y reconexión** | Modos *Ahorro* / *Equilibrado* / *Nítido* sensibles a batería/temperatura + reconexión automática con retroceso exponencial (`1s → 2s → 4s`, máx. 3 intentos) |
| **Audio Linux → Android** | Puente PulseAudio TCP en vivo (`LinuxAudioBridge`) con control rápido desde el escritorio y el panel desplegable |
| **Productividad** | Múltiples sesiones VNC paralelas, barra de macros configurables, sensibilidad de trackpad, soporte de teclado/ratón físico y servicio en primer plano opcional |
| **Panel rápido integrado** | Toggles directos para Escritorio VNC, Terminal, Audio Linux, Servidor HTTP Wi-Fi y acceso a *Pro y Red* |

---

## Control privilegiado

BrowKnow detecta dinámicamente el nivel real de privilegios disponible (**Root `su`**, **Shizuku Binder**, **`WRITE_SECURE_SETTINGS` vía ADB** o **Solo lectura**) y adapta cada acción en **Ajustes → Barra Sistema** y **Ajustes → Privilegios** (cada botón incluye su explicación al mantenerlo pulsado):

| Sección | Controles reales incluidos | Canal requerido |
| --- | --- | --- |
| **Perfiles y Rollback** | Presets *Equilibrado*, *Juego / 120 Hz*, *Escritorio / Compacto*, *Ahorro extremo*, perfiles personalizados y **restauración total a valores de fábrica** | ADB / Shizuku / Root |
| **Barra Sistema y RRO** | `sysui_qs_tiles`, `icon_blacklist`, paleta **Material You (Monet)**, desenfoque global (`disable_window_blurs`), porcentaje de batería, indicador de toques, animaciones, modo noche y módulo `browknow-systemui-rro.zip` | ADB / Shizuku / Root (RRO: Root) |
| **Pantalla y ergonomía** | Resolución personalizada (`wm size`), DPI (`wm density`), escala de fuente, rotación forzada/libre, tasa de refresco (60/90/120 Hz) y modo inmersivo global (`policy_control`) | `WRITE_SETTINGS` / Shizuku / Root |
| **Gestor de apps** | Congelar/reactivar (`pm disable-user`/`enable`), detener (`am force-stop`), whitelist Doze (`dumpsys deviceidle`), `pm grant`, y desinstalar/restaurar para usuario 0 (`pm uninstall -k --user 0`) | Shizuku / Root |
| **DNS Privado (DoT)** | Desactivado, Automático, AdGuard, Cloudflare, Quad9 o hostname personalizado (validado RFC-1123) | ADB / Shizuku / Root |
| **Energía y rendimiento** | Telemetría real de `dumpsys battery` (salud, temp, voltaje, tecnología), ahorro de energía, `pm trim-caches` y selector de **governor CPU** | Shizuku / Root (CPU: Root) |
| **Módulos y reinicio** | Listado y activación/desactivación visual de módulos en `/data/adb/modules` (Magisk/KernelSU/APatch) y menú de reinicio con confirmación (SystemUI, Sistema, Zygote, Recovery, Bootloader) | Root (`su`) |
| **Consola rápida** | Fragmentos filtrables (`Pantalla`, `Red`, `Energía`, `Apps`, `Sistema`) con ejecución directa e indicador de canal activo | Shizuku / Root |

Para habilitar ajustes sin Root, concede el permiso una vez desde ADB:

```bash
adb shell pm grant com.browknow.launcher android.permission.WRITE_SECURE_SETTINGS
```

> Consulta la [Guía técnica de funciones privilegiadas](docs/PRIVILEGED_GUIDE.md) para ver compatibilidad, recuperación segura y detalles del módulo RRO.

---

## Arquitectura

```mermaid
flowchart TB
    subgraph UI["Capa UI · Jetpack Compose (Material 3)"]
        SHELL["Shell & Home<br/>(HorizontalPager, Dock, Drag&Drop, Widgets, Shade)"]
        APPS["Apps Integradas<br/>(LinuxDesktop VNC, Terminal, Files, Pro Panel, Privilegios)"]
        DESIGN["Design & UX Layer<br/>(UiTooling Long-Press Tooltips · AppI18n ES/EN)"]
    end

    subgraph STATE["Capa de Estado"]
        VM["LauncherViewModel + StateFlow<br/>(Persistence, ExpansionStore, ProStore, Workspaces)"]
    end

    subgraph PLAT["Capa de Plataforma y Seguridad"]
        PRIV["PrivilegedDeviceController & SystemUiTuner<br/>(Validación estricta · su / Shizuku / ADB)"]
        VNC["RfbVncClient & LinuxAudioBridge<br/>(Auto-fit, Reconnect, Macros, Multi-session)"]
        NET["LocalHttpFileServer · QrCodeMatrix · SshKeyManager<br/>(BiometricPrompt · LAN Share)"]
        I18N["AppTranslations + ActionTooltipRegistry<br/>(Auto-locale ES/EN + Tooltips contextuales)"]
        DISTRO["LinuxDistroManager & RootfsMaintenance<br/>(HTTPS · SHA-256 · XZ/GZIP/TAR · dpkg repair)"]
    end

    subgraph NATIVE["Capa Nativa (W^X · ELF 16 KB)"]
        JNI["BrowKnowNative (JNI)"]
        SO["libbrowknow_core.so · libproot.so<br/>libtalloc.so · libproot-loader.so"]
        ROOTFS["noBackupFilesDir/rootfs<br/>(Debian / Ubuntu / Alpine)"]
    end

    SHELL --> DESIGN
    APPS --> DESIGN
    DESIGN --> I18N
    SHELL --> VM
    APPS --> VM
    VM --> PRIV
    VM --> VNC
    VM --> NET
    VM --> DISTRO
    VM --> JNI
    JNI --> SO
    DISTRO --> ROOTFS
    SO --> ROOTFS
```

### Estructura del proyecto

```text
.
├── .github/
│   ├── workflows/
│   │   ├── build-native-and-apk.yml   # CI/CD en cada push/PR/tag
│   │   └── rebuild-native-libs.yml    # Recompilación cruzada Rust + C/proot
│   ├── ISSUE_TEMPLATE/
│   └── PULL_REQUEST_TEMPLATE.md
├── docs/
│   ├── ARCHITECTURE.md                # Arquitectura detallada por capas
│   └── PRIVILEGED_GUIDE.md            # Guía de Root, Shizuku, ADB, RRO y DNS
├── app/
│   ├── build.gradle.kts               # compileSdk/targetSdk 37 · minSdk 24
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/modules/        # browknow-systemui-rro.zip incluido
│       │   ├── jniLibs/               # arm64-v8a & x86_64 (ELF 16 KB)
│       │   ├── res/                   # Layouts de AppWidget, values/ + values-en/
│       │   └── java/com/browknow/launcher/
│       │       ├── apps/              # Desktop VNC, Terminal, Files, Pro, Privilegios...
│       │       ├── bridge/            # Modelos, SeedData, Compliance y DiagnosticsEngine
│       │       ├── design/            # UiTooling (tooltips + i18n), Primitives, Wallpapers
│       │       ├── layout/            # Métricas adaptativas (móvil/tablet/plegable)
│       │       ├── platform/          # Nativos, VNC, QR, SSH, Privilegios, AppI18n, Tooltips
│       │       ├── shell/             # BrowKnowApp, Home, Dock, Shade, Onboarding
│       │       ├── state/             # ViewModel, UiState y persistencia
│       │       └── ui/theme/          # Paleta, tipografía y tema M3
│       └── test/java/com/browknow/launcher/
│           ├── ExampleUnitTest.kt
│           ├── ExampleRobolectricTest.kt
│           ├── ExpansionCoreUnitTest.kt
│           ├── ExpansionFeaturesUnitTest.kt
│           ├── HighImpactFeaturesUnitTest.kt
│           ├── LocalizationAndTooltipUnitTest.kt
│           ├── PrivilegedControlUnitTest.kt
│           ├── ProFeaturesUnitTest.kt
│           ├── StartupSmokeRobolectricTest.kt
│           ├── UpgradeLaunchRobolectricTest.kt
│           └── VncClientUnitTest.kt
├── native/
│   ├── README_NATIVE.md               # Guía de binarios 16 KB y compilación cruzada
│   ├── build_16kb_libs.sh             # Script de compilación arm64-v8a / x86_64
│   └── browknow-core/                 # Rust staticlib + puente JNI en C
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
└── SECURITY.md
```

---

## Librerías nativas precompiladas (16 KB / W^X)

Compiladas con **Android NDK r27.2 (`27.2.12479018`)** y **Rust `1.100.1`** usando `-Wl,-z,max-page-size=16384`, verificadas en CI con `llvm-readelf -l` (`LOAD` align `0x4000`):

| Librería | ABIs | Origen | Función |
| --- | --- | --- | --- |
| `libbrowknow_core.so` | `arm64-v8a`, `x86_64` | Rust `staticlib` + C JNI | Sondeo nativo (`pageSize`, `uid`, `unprivileged_userns_clone`, JSON) |
| `libtalloc.so` | `arm64-v8a`, `x86_64` | Samba talloc 2.4.2 | Dependencia de memoria de `proot` |
| `libproot.so` | `arm64-v8a`, `x86_64` | Termux `proot` PIE | Emulación de `chroot`/binds en espacio de usuario (`RUNPATH: $ORIGIN`) |
| `libproot-loader.so` | `arm64-v8a`, `x86_64` | `proot` static loader | Cargador freestanding para `execve` dentro de `proot` |

> Consulta [native/README_NATIVE.md](native/README_NATIVE.md) para detalles de compilación cruzada local.

---

## Distribuciones Linux soportadas

Catálogo en vivo obtenido de [`images.linuxcontainers.org`](https://images.linuxcontainers.org/streams/v1/images.json) (detección automática `arm64` / `amd64`):

- **Debian 13 (`trixie`)** — recomendada (`apt` + `glibc`).
- **Debian 12 (`bookworm`)** — estable clásica (`apt` + `glibc`).
- **Ubuntu 24.04 LTS (`noble`)** — ecosistema Ubuntu (`apt` + `glibc`).
- **Alpine Linux 3.22** — ultra ligera para pruebas rápidas.

Todas las descargas utilizan **HTTPS**, validan el digest **SHA-256** antes de extraer y operan en un directorio *staging* atómico.

---

## Compilación local

### Requisitos
- **JDK 21** (Temurin recomendado)
- **Android SDK** (`platform-tools`, `build-tools;36.0.0`, `ndk;27.2.12479018`)
- **Gradle / AGP `9.1.1` · Kotlin `2.4.21`** (gestionado por `./gradlew` y `gradle/libs.versions.toml`)
- *(Opcional)* **Rust stable** con targets `aarch64-linux-android` y `x86_64-linux-android`

### Comandos

```bash
# Clonar el repositorio
git clone https://github.com/<tu-usuario>/<tu-repo>.git
cd <tu-repo>

# Compilar APK debug (las librerías 16 KB ya vienen incluidas)
./gradlew :app:assembleDebug

# Ejecutar todas las pruebas unitarias / Robolectric (11 suites)
./gradlew :app:testDebugUnitTest

# Verificar alineación ELF de 16 KB (0x4000)
llvm-readelf -l app/src/main/jniLibs/arm64-v8a/libproot.so | grep LOAD
```

---

## CI/CD con GitHub Actions

1. **`Android CI · Build Full App`** (`.github/workflows/build-native-and-apk.yml`): verifica alineación 16 KB, compila `assembleDebug`, ejecuta `testDebugUnitTest`, genera `SHA256SUMS.txt` y publica releases automáticas en tags `v*` (y `assembleRelease` cuando están configurados los secrets de firma).
2. **`Rebuild Native 16KB Libraries`** (`.github/workflows/rebuild-native-libs.yml`): recompila y valida las librerías nativas cuando cambia `native/**` o se lanza manualmente.

---

## Documentación técnica

- [Arquitectura del sistema](docs/ARCHITECTURE.md) — diseño por capas, tooltips/i18n, pipeline VNC/PulseAudio, PTY y binarios de 16 KB.
- [Guía de control privilegiado](docs/PRIVILEGED_GUIDE.md) — uso seguro de Root, Shizuku, `WRITE_SECURE_SETTINGS`, módulo RRO, DNS privado y rollback.
- [Librerías nativas (16 KB / W^X)](native/README_NATIVE.md) — inventario real de `.so`, compilación cruzada y verificación ELF.
- [Registro de cambios](CHANGELOG.md) — historial completo de mejoras.
- [Política de seguridad](SECURITY.md) — modelo de amenazas, validación de entradas y claves SSH.
- [Guía de contribución](CONTRIBUTING.md) — flujo de trabajo, reglas de UI (`design.*`), i18n y convenciones.

---

## Limitaciones conocidas

- El APK **no incluye** un rootfs Linux preempaquetado; se descarga o importa desde el asistente o **Sesión**.
- `chroot` nativo en Android 10–16+ requiere **Root (`uid=0`)** o `unprivileged_userns_clone` habilitado por el kernel.
- Los módulos en `/data/adb/modules`, el cambio de **governor CPU** y el menú de reinicio avanzado requieren **Root (`su`)**.
- En algunos dispositivos OEM, los límites de tasa de refresco o `wm size` pueden requerir reinicio o ser ignorados por el compositor del fabricante.

---

## Seguridad y distribución

Pensado para **distribución directa (*sideload*)**, no para Google Play Store. Todas las acciones privilegiadas cuentan con validación estricta, confirmaciones explícitas y almacenamiento privado para claves SSH. Consulta [SECURITY.md](SECURITY.md).

---

## Contribuir y licencia

- Contribuir: [CONTRIBUTING.md](CONTRIBUTING.md)
- Licencia: [MIT](LICENSE)
