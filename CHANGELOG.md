# Registro de cambios (Changelog)

Todos los cambios notables de este proyecto se documentan siguiendo [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

### Añadido
- **CI/CD en GitHub Actions:** compilación automática del APK completo en cada `push`/`PR`/`tag`, verificación estricta de alineación ELF de 16 KB (`0x4000`), tests unitarios, `SHA256SUMS.txt` y publicación automática de releases en tags `v*`.
- **Workflow dedicado de librerías nativas** (`.github/workflows/rebuild-native-libs.yml`).
- **Documentación profesional para GitHub:** `README.md` (con diagrama Mermaid), `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, `LICENSE` y plantillas de Issues/PR.
- **Personalización real de la barra superior y visual del sistema** (**Ajustes → Barra Sistema**): presets de tiles de Quick Settings (`sysui_qs_tiles`), visibilidad de iconos (`icon_blacklist`), porcentaje de batería, indicador de toques, modo noche, escala de animaciones y densidad DPI (`wm density`) usando Root (`su`) o `WRITE_SECURE_SETTINGS`.
- **Splash screen de bienvenida y asistente guiado de 6 pasos** (*Bienvenida → Permisos → Motor → Linux → Estilo → Listo*), incluyendo selector real de **Estándar / Root / Shizuku** y **PRoot / Chroot**.
- **Descarga y extracción real de distros Linux** desde `images.linuxcontainers.org` (Debian 13, Debian 12, Ubuntu 24.04 LTS, Alpine 3.22) con verificación SHA-256, progreso en vivo, cancelación y extractor puro JVM XZ/GZIP/POSIX tar.
- **Solicitud automática de permisos en tiempo de ejecución al iniciar** y asistente para permisos especiales del sistema.

### Precompilado y conectado
- **Librerías nativas de 16 KB (`0x4000`)** para `arm64-v8a` y `x86_64` compiladas con Android NDK r27.2 y Rust 1.100.1: `libbrowknow_core.so`, `libtalloc.so`, `libproot.so`, `libproot-loader.so`.
- **Apps integradas con APIs reales:** Terminal (`ProcessBuilder`), Archivos, Monitor, Cámara, Galería, Música (`MediaPlayer`), Mensajes (`ACTION_SENDTO` + notificaciones reales), Navegador (`WebView`), Multitarea (`UsageStatsManager`), fondo personalizado (`WallpaperManager`) y widgets configurables.
