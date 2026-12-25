# Política de seguridad

## Reporte de vulnerabilidades

Si detectas una vulnerabilidad de seguridad en **BrowKnow Launcher** (por ejemplo, escalado no deseado, inyección de comandos, *path traversal* en el extractor de archivos o manejo inseguro de privilegios/claves):

1. **No abras un issue público** con detalles explotables.
2. Utiliza la pestaña **Security → Report a vulnerability** de GitHub (Private Vulnerability Reporting) o contacta de forma privada a los mantenedores.
3. Incluye:
   - Versión o commit afectado.
   - Modelo de dispositivo, versión de Android (`SDK`), ABI (`arm64-v8a` / `x86_64`) y modo de privilegio (estándar / ADB / Shizuku / Root).
   - Pasos reproducibles y evidencia mínima necesaria.

## Controles de seguridad implementados

- **Validación estricta de comandos privilegiados (`PrivilegedDeviceController`):** todos los parámetros interpolados en comandos `su` / Shizuku se validan con *allow-lists* o expresiones regulares estrictas:
  - Nombres de paquete (`^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$`).
  - Hostnames DNS privados (RFC-1123).
  - IDs de módulos Magisk/KernelSU/APatch (sin `..` ni separadores de ruta).
  - Permisos Android (`^android\.permission\.[A-Z0-9_]+$`).
  - Governors de CPU verificados contra `scaling_available_governors` del propio kernel.
- **Acciones destructivas y de reinicio protegidas:** la desinstalación para usuario 0, el reinicio del sistema/SystemUI/Recovery/Bootloader y la restauración global exigen confirmación explícita del usuario.
- **Claves SSH privadas aisladas:** `SshKeyManager` almacena las claves privadas en `filesDir/ssh/` con permisos de lectura/escritura exclusivos del propietario, nunca las muestra en pantalla ni las incluye en respaldos o logs, y protege generación/borrado con `BiometricPrompt` cuando está disponible.
- **Tooltips y traducción 100% locales:** `UiTooling`, `ActionTooltipRegistry` y `AppTranslations` operan íntegramente en memoria dentro del dispositivo sin telemetría ni envío de etiquetas o datos sensibles al exterior.
- **Cero contraseñas en texto plano:** los perfiles VNC, túneles SSH y respaldos JSON excluyen contraseñas.
- **Descargas exclusivamente HTTPS + SHA-256:** `LinuxDistroManager` rechaza URLs no HTTPS y valida el digest SHA-256 oficial antes de extraer.
- **Protección contra *path traversal* (Zip Slip) y extracción atómica:** el extractor POSIX/USTAR/GNU/PAX rechaza entradas que escapen del rootfs y usa un directorio *staging*.
- **Sin claves embebidas:** las firmas de release en CI se leen únicamente de GitHub Actions Secrets.

## Alcance de privilegios elevados

Las funciones que ejecutan `su -c`, Binder de Shizuku o modifican `Settings.Secure` / `Settings.Global` / `Settings.System` están restringidas a acciones explícitas del usuario, muestran el canal de ejecución activo y ofrecen restauración segura a valores de fábrica.
