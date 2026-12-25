# Guía de control privilegiado

Esta guía explica cómo habilitar y utilizar de forma segura las funciones avanzadas de **BrowKnow Launcher** en **Ajustes → Barra Sistema** y **Ajustes → Privilegios**.

> **Consejo práctico:** mantén pulsado cualquier botón, preset, switch o selector de esta sección para abrir un recuadro flotante con la explicación exacta de su comando, su efecto y el nivel de privilegios que requiere (disponible en Español e Inglés).

## 1. Niveles de privilegio y capacidades

BrowKnow detecta automáticamente el canal más alto disponible:

| Canal | Cómo activarlo | Capacidades principales |
| --- | --- | --- |
| **Root (`su` · uid 0)** | Magisk, KernelSU o APatch | Control total: `wm size`/`density`, `pm`, `dumpsys`, governor CPU, gestión de `/data/adb/modules`, instalación RRO y menú de reinicio |
| **Shizuku Binder** | App Shizuku iniciada por ADB inalámbrico o Root | `wm size`/`density`, congelar/desinstalar apps u0, Doze whitelist, DNS privado, `pm trim-caches`, consola `cmd`/`dumpsys` |
| **`WRITE_SECURE_SETTINGS`** | Una sola vez por ADB desde PC | `sysui_qs_tiles`, `icon_blacklist`, Monet, blur global, animaciones, modo inmersivo, DNS privado y ahorro de batería |
| **Estándar** | Sin configuración extra | Launcher completo multipágina, widgets reales, `proot`, VNC, QR HTTP, claves SSH y Workspaces |

### Comando ADB (sin Root)

```bash
adb shell pm grant com.browknow.launcher android.permission.WRITE_SECURE_SETTINGS
```

## 2. Perfiles privilegiados y restauración segura

Desde **Ajustes → Privilegios → Perfiles** puedes aplicar en un toque:

- **Equilibrado:** animaciones `0.5x`, blur activo, DNS automático, parámetros estándar.
- **Juego / 120 Hz:** animaciones `0x`, `120 Hz`, modo inmersivo total, blur desactivado y Cloudflare DNS.
- **Escritorio / Compacto:** DPI `360`, escala de fuente `0.90x`, navegación oculta y AdGuard DNS.
- **Ahorro extremo:** `60 Hz`, ahorro de energía activo, animaciones `0x` y blur desactivado.

Puedes guardar tu propia configuración como perfil personalizado y utilizar **Restaurar todos los valores de fábrica** para revertir `wm size`, `wm density`, `font_scale`, animaciones, blur, modo inmersivo, ahorro, DNS privado y paleta Monet.

## 3. Módulo RRO SystemUI (`browknow-systemui-rro.zip`)

En Android 12–16+, las personalizaciones profundas de `com.android.systemui` requieren un overlay **RRO** firmado:

1. Abre **Ajustes → Barra Sistema**.
2. Pulsa **Instalar (Root)** (detecta Magisk, KernelSU o APatch automáticamente) o **Exportar ZIP** para flashearlo manualmente.
3. Reinicia el dispositivo (o usa **Reiniciar SystemUI** tras aplicar cambios de color/blur).

Las variables de persistencia se guardan en `/data/adb/browknow/systemui.conf`.

## 4. Gestor de aplicaciones privilegiado y recuperación

- **Congelar / Reactivar:** usa `pm disable-user --user 0` y `pm enable --user 0`.
- **Quitar para usuario 0:** ejecuta `pm uninstall -k --user 0` (conserva datos y es reversible). Para restaurar una app eliminada, escribe su nombre de paquete exacto en el campo **Restaurar paquete (user 0)**.
- **Doze whitelist:** excluye apps críticas de la suspensión agresiva de Android.

## 5. Solución de problemas

- **DPI o resolución incómoda:** conecta por ADB y ejecuta `adb shell wm size reset && adb shell wm density reset`.
- **Módulo defectuoso en el arranque:** desactiva el módulo desde recuperación o eliminando `/data/adb/modules/<id>` / creando el archivo `disable` dentro de esa carpeta.
- **Shizuku no responde:** abre la app Shizuku, confirma que el servicio está en ejecución y vuelve a conceder el permiso a BrowKnow Launcher.
- **Idioma de mensajes de respuesta:** las confirmaciones y alertas de `PrivilegedDeviceController` y `SystemUiTuner` se traducen automáticamente según la configuración de idioma de BrowKnow (**Ajustes → General**).
