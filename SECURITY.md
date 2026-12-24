# Política de seguridad

## Reporte de vulnerabilidades

Si detectas una vulnerabilidad de seguridad en **BrowKnow Launcher** (por ejemplo, escalado no deseado, ejecución arbitraria de comandos, *path traversal* en el extractor de archivos o manejo inseguro de privilegios):

1. **No abras un issue público** con detalles explotables.
2. Utiliza la pestaña **Security → Report a vulnerability** de GitHub (Private Vulnerability Reporting) o contacta de forma privada a los mantenedores.
3. Incluye:
   - Versión o commit afectado.
   - Modelo de dispositivo, versión de Android (`SDK`), ABI (`arm64-v8a` / `x86_64`) y modo de privilegio (estándar / ADB / Shizuku / Root).
   - Pasos reproducibles y evidencia mínima necesaria.

## Controles de seguridad implementados

- **Descargas exclusivamente HTTPS:** `LinuxDistroManager` rechaza cualquier URL que no comience por `https://`.
- **Verificación SHA-256 obligatoria:** cada imagen descargada de `images.linuxcontainers.org` se valida con su digest SHA-256 oficial antes de extraer.
- **Protección contra *path traversal* (Zip Slip):** el extractor POSIX/USTAR/GNU/PAX rechaza entradas con `..` o que escapen de `noBackupFilesDir/<rootfs>`.
- **Extracción atómica por *staging*:** los archivos se extraen en un directorio temporal y solo reemplazan al rootfs activo si la operación termina correctamente.
- **Sin claves embebidas:** las firmas de release en CI se leen únicamente de GitHub Actions Secrets.

## Alcance de privilegios elevados

Las funciones que ejecutan `su -c` o modifican `Settings.Secure` (`sysui_qs_tiles`, `icon_blacklist`, `wm density`) están restringidas a acciones explícitas del usuario y muestran los comandos exactos cuando faltan privilegios.
