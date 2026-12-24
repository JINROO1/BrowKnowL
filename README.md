<div align="center">

# BrowKnow Launcher

**Launcher nativo Android (`CATEGORY_HOME`) con entorno Linux `proot`/`chroot`, librerías nativas de 16 KB (SELinux W^X) y control avanzado del sistema vía Root / Shizuku / ADB.**

![Android](https://img.shields.io/badge/Android-7.0%E2%80%9316%20(API%2024%E2%80%9337)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Rust](https://img.shields.io/badge/Rust-1.100.1-000000?logo=rust&logoColor=white)
![NDK](https://img.shields.io/badge/NDK-r27.2%20(16%20KB)-009688)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

</div>

---

## Tabla de contenidos

- [Visión general](#visión-general)
- [Características principales](#características-principales)
- [Arquitectura](#arquitectura)
- [Librerías nativas precompiladas (16 KB / W^X)](#librerías-nativas-precompiladas-16-kb--wx)
- [Distribuciones Linux soportadas](#distribuciones-linux-soportadas)
- [Privilegios y personalización del sistema](#privilegios-y-personalización-del-sistema)
- [Compilación local](#compilación-local)
- [CI/CD con GitHub Actions](#cicd-con-github-actions)
- [Limitaciones conocidas y transparencia](#limitaciones-conocidas-y-transparencia)
- [Seguridad y distribución](#seguridad-y-distribución)
- [Contribuir y licencia](#contribuir-y-licencia)

---

## Visión general

**BrowKnow Launcher** es un lanzador Android orientado a usuarios avanzados y distribución directa (*sideload*). Integra un escritorio adaptable y personalizable con utilidades nativas reales, una terminal Android/Linux y binarios nativos precompilados alineados a **16 KB (`0x4000`)** para cumplir con las restricciones de memoria y ejecución **SELinux W^X** de Android 15 y 16.

---

## Características principales

- **Splash screen y asistente guiado de 6 pasos** al iniciar por primera vez:
  1. **Bienvenida**: diagnóstico real del dispositivo (`SDK`, `pageSize`, `W^X 16K`, `Rust JNI`).
  2. **Permisos**: solicitud automática de permisos en tiempo de ejecución y guía para permisos especiales del sistema (`ROLE_HOME`, `WRITE_SETTINGS`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `ACCESS_NOTIFICATION_POLICY`, `PACKAGE_USAGE_STATS`, `REQUEST_INSTALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`).
  3. **Motor y privilegios**: selección entre **Usuario estándar**, **Root (`su`)** y **Shizuku**, además de motor **PRoot (`libproot.so`)** o **Chroot nativo**.
  4. **Entorno Linux**: descarga directa desde `images.linuxcontainers.org` con verificación **SHA-256**, o importación local `.tar` / `.tar.gz` / `.tar.xz`.
  5. **Estilo y widgets**: tema oscuro/claro, fondo procedural o foto propia (`WallpaperManager`), acentos, barra de 3 botones y widgets configurables.
  6. **Resumen y guía rápida**: verificación final y guardado persistente (reabrible desde **Ajustes → General**).
- **Descarga y extracción real de distros Linux** con progreso, velocidad, cancelación, descompresión **XZ/GZIP/TAR en JVM puro** (`org.tukaani:xz`), enlaces simbólicos, preservación de permisos POSIX, protección contra *path traversal* y configuración automática de `/etc/resolv.conf`.
- **Personalización de la barra superior y ajustes visuales del sistema** (**Ajustes → Barra Sistema**): presets de tiles de Quick Settings (`sysui_qs_tiles`), visibilidad de iconos de la barra de estado (`icon_blacklist`), porcentaje de batería, indicador de toques, modo noche, escala de animaciones y densidad DPI (`wm density`) usando **Root (`su`)** o `WRITE_SECURE_SETTINGS` vía ADB/Shizuku.
- **Terminal real por defecto (`ProcessBuilder`)** con soporte para shell Android (`sh`/`su`) y comandos dentro del rootfs Linux con prefijo `proot:<comando>`.
- **Apps nativas integradas**: Archivos reales, Monitor de RAM/red/batería/radios, Cámara (`TakePicturePreview`), Galería (`PickVisualMedia`), Música (`MediaPlayer`), Mensajes (`ACTION_SENDTO` + notificaciones reales), Navegador (`WebView`), Multitarea (`UsageStatsManager`), Reloj, Notas y Calculadora.

---

## Arquitectura

```mermaid
flowchart TB
    UI["Jetpack Compose + Material 3<br/>(Shell, Home, Widgets, Onboarding, Apps)"]
    VM["LauncherViewModel + StateFlow<br/>(LauncherPersistence / Coroutines)"]
    SYS["AndroidSystemBridge & SystemUiTuner<br/>(RoleManager, WallpaperManager, Settings, su/ADB)"]
    DISTRO["LinuxDistroManager<br/>(OkHttp HTTPS · SHA-256 · XZ/TAR Extractor)"]
    JNI["BrowKnowNative (JNI)"]
    SO["nativeLibraryDir (W^X · 16 KB ELF)<br/>libbrowknow_core.so · libproot.so · libtalloc.so · libproot-loader.so"]
    ROOTFS["noBackupFilesDir/debian-13-arm64<br/>(Debian / Ubuntu / Alpine rootfs)"]

    UI --> VM
    VM --> SYS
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
├── app/
│   ├── build.gradle.kts               # useLegacyPackaging = true (W^X)
│   └── src/main/
│       ├── AndroidManifest.xml        # CATEGORY_HOME, extractNativeLibs=true
│       ├── jniLibs/
│       │   ├── arm64-v8a/             # Binarios precompilados 16 KB
│       │   └── x86_64/                # Binarios precompilados 16 KB
│       └── java/com/example/
│           ├── apps/                  # Engine, Session, Settings, Terminal, Utility...
│           ├── bridge/                # Modelos de capacidades, widgets y diagnósticos
│           ├── design/                # Componentes glassmorphic y fondos procedurales
│           ├── platform/              # BrowKnowNative, LinuxDistroManager, SystemUiTuner...
│           ├── shell/                 # BrowKnowApp, OnboardingWelcomeOverlay, Home, Dock...
│           ├── state/                 # LauncherViewModel, State, Persistence
│           └── ui/theme/              # Paleta, tipografía y tema M3
├── native/
│   └── browknow-core/                 # Fuente Rust (staticlib) + puente JNI en C
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
└── SECURITY.md
```

---

## Librerías nativas precompiladas (16 KB / W^X)

Todas las librerías incluidas están compiladas con **Android NDK r27.2 (`27.2.12479018`)** y **Rust `1.100.1`** usando `-Wl,-z,max-page-size=16384`, verificadas con `llvm-readelf -l` (`LOAD` align `0x4000`).

| Librería | ABIs | Origen | Función |
| --- | --- | --- | --- |
| `libbrowknow_core.so` | `arm64-v8a`, `x86_64` | Rust `staticlib` + C JNI | Sondeo nativo (`pageSize`, `uid`, `unprivileged_userns_clone`, JSON) |
| `libtalloc.so` | `arm64-v8a`, `x86_64` | Samba talloc 2.4.2 | Dependencia de memoria de `proot` (`SONAME: libtalloc.so`) |
| `libproot.so` | `arm64-v8a`, `x86_64` | Termux `proot` PIE | Emulación de `chroot`/binds en espacio de usuario (`RUNPATH: $ORIGIN`) |
| `libproot-loader.so` | `arm64-v8a`, `x86_64` | `proot` static loader | Cargador freestanding para `execve` dentro de `proot` |

---

## Distribuciones Linux soportadas

Catálogo en vivo obtenido de [`images.linuxcontainers.org`](https://images.linuxcontainers.org/streams/v1/images.json) (detección automática de arquitectura `arm64` / `amd64`):

- **Debian 13 (`trixie`)** — recomendada (`apt` + `glibc`).
- **Debian 12 (`bookworm`)** — estable clásica (`apt` + `glibc`).
- **Ubuntu 24.04 LTS (`noble`)** — ecosistema Ubuntu (`apt` + `glibc`).
- **Alpine Linux 3.22** — ultra ligera (~3.5 MB, ideal para pruebas rápidas).

Cada descarga se realiza exclusivamente por **HTTPS**, verifica el hash **SHA-256** oficial antes de extraer y utiliza un directorio *staging* para evitar corromper un rootfs ya funcional.

---

## Privilegios y personalización del sistema

BrowKnow adapta sus capacidades según el nivel real de privilegios disponible en el dispositivo:

| Modo | Requisito | Qué habilita |
| --- | --- | --- |
| **Estándar (App UID)** | Ninguno | Launcher completo, `proot`, terminal `sh`, fondos, widgets, descarga/extracción Linux |
| **ADB / `WRITE_SECURE_SETTINGS`** | Concesión única vía `adb` | Edición real de Quick Settings (`sysui_qs_tiles`), iconos de barra de estado (`icon_blacklist`), animaciones, modo noche |
| **Shizuku** | App Shizuku instalada | Elevación `uid=2000` (o `0` si usa root); chroot solo si el kernel expone `userns` |
| **Root (`su`)** | Magisk / KernelSU (`uid=0`) | Chroot nativo, toggles de radios (`svc wifi`/`data`/`bt`), `wm density`, `settings put` completo |

Para habilitar el ajuste de la barra superior **sin root**, ejecuta una vez desde tu PC:

```bash
adb shell pm grant com.browknow.launcher android.permission.WRITE_SECURE_SETTINGS
```

> **Nota técnica:** Android 12–16 no permite modificar los *colores, radios o desenfoque interno* de SystemUI mediante `settings put` sin un módulo **RRO/Overlay** o **LSPosed/Xposed**. BrowKnow aplica únicamente modificaciones reales soportadas por APIs oficiales y `settings`/`cmd`/`wm`.

---

## Compilación local

### Requisitos
- **JDK 21** (Temurin recomendado; requerido por Robolectric 4.16.1 para pruebas con Android 16 / API 36)
- **Android SDK** (`platform-tools`, `build-tools;36.0.0`, `ndk;27.2.12479018`)
- *(Opcional para recompilar `.so`)* **Rust stable** con targets `aarch64-linux-android` y `x86_64-linux-android`

### Comandos

```bash
# Clonar el repositorio
git clone https://github.com/<tu-usuario>/<tu-repo>.git
cd <tu-repo>

# Compilar APK debug (las librerías 16 KB ya vienen precompiladas)
./gradlew :app:assembleDebug

# Ejecutar pruebas unitarias JVM
./gradlew :app:testDebugUnitTest

# Verificar alineación ELF de 16 KB (0x4000)
llvm-readelf -l app/src/main/jniLibs/arm64-v8a/libproot.so | grep LOAD
```

---

## CI/CD con GitHub Actions

El repositorio incluye dos *workflows*:

1. **`Android CI · Build Full App`** (`.github/workflows/build-native-and-apk.yml`):
   - Se ejecuta en **cada `push`**, **`pull_request`**, **`workflow_dispatch`** y **tags `v*`**.
   - Verifica alineación **16 KB (`0x4000`)** de todos los `.so`.
   - Genera un `debug.keystore` temporal si no existe en el runner.
   - Compila el APK completo (`assembleDebug`), ejecuta tests (`testDebugUnitTest`) y publica `SHA256SUMS.txt`.
   - Si configuras los *secrets* de firma (`ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_PASSWORD`), compila también `assembleRelease`.
   - Si subes un tag `v*`, crea automáticamente una **GitHub Release** con los artefactos.
2. **`Rebuild Native 16KB Libraries`** (`.github/workflows/rebuild-native-libs.yml`):
   - Se ejecuta cuando cambia `native/**` o manualmente (`workflow_dispatch`) para recompilar y verificar los binarios nativos.

---

## Limitaciones conocidas y transparencia

- El APK **no incluye** un rootfs Linux preempaquetado; se descarga o importa desde el asistente o desde **Sesión**.
- En Android 10–16, `chroot` nativo está bloqueado por SELinux/kernel salvo que el dispositivo tenga **Root (`uid=0`)** o **Shizuku ADB + `unprivileged_userns_clone`**.
- La descarga/extracción de `apt` y paquetes Linux requiere un rootfs instalado.
- `WRITE_SECURE_SETTINGS` y `PACKAGE_USAGE_STATS` requieren concesión explícita del usuario o vía ADB/Root.

---

## Seguridad y distribución

Este proyecto está pensado para **distribución directa (sideload / tiendas alternativas)**, no para Google Play Store. Consulta [SECURITY.md](SECURITY.md) para ver el modelo de amenazas, verificaciones SHA-256 y política de reporte responsable.

---

## Contribuir y licencia

- Guía de contribución: [CONTRIBUTING.md](CONTRIBUTING.md)
- Registro de cambios: [CHANGELOG.md](CHANGELOG.md)
- Licencia: [MIT](LICENSE)
