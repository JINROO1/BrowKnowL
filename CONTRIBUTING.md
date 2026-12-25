# Guía de contribución

¡Gracias por tu interés en mejorar **BrowKnow Launcher**!

## Flujo de trabajo

1. Haz un **fork** del repositorio y crea una rama desde `main`:
   ```bash
   git checkout -b feat/mi-mejora
   ```
2. Mantén los cambios enfocados y modulares (evita archivos de más de 500 líneas cuando sea razonable).
3. Asegúrate de que:
   - El proyecto compile correctamente: `./gradlew :app:assembleDebug`
   - Todas las pruebas JVM / Robolectric pasen (incluyendo `LocalizationAndTooltipUnitTest`): `./gradlew :app:testDebugUnitTest`
   - Si modificas binarios nativos en `app/src/main/jniLibs/`, todos los segmentos `LOAD` mantengan alineación de **16 KB (`0x4000`)**.
4. Abre un **Pull Request** completando la plantilla e indicando si probaste en un dispositivo físico Android 14/15/16+.

## Estructura principal del código

- `app/src/main/java/com/browknow/launcher/apps/` — pantallas de utilidades (Desktop VNC, Terminal, Files, Pro Panel, Barra Sistema, Centro Privilegiado).
- `app/src/main/java/com/browknow/launcher/bridge/` — modelos compartidos, datos base (`SeedData`), compatibilidad y sondas de diagnóstico.
- `app/src/main/java/com/browknow/launcher/design/` — componentes visuales (`Primitives`, `Wallpapers`) y wrappers universales `UiTooling` (tooltips por pulsación larga + traducción automática).
- `app/src/main/java/com/browknow/launcher/layout/` — métricas adaptativas para teléfono, plegable y tablet.
- `app/src/main/java/com/browknow/launcher/platform/` — integraciones reales de sistema, red, VNC RFB, PulseAudio, QR, claves SSH, perfiles, control privilegiado, `AppI18n` y `ActionTooltipRegistry`.
- `app/src/main/java/com/browknow/launcher/shell/` — contenedor principal, Home multipágina, Dock, Panel rápido y Onboarding.
- `app/src/main/java/com/browknow/launcher/state/` — `LauncherViewModel`, estado y persistencia.
- `app/src/main/java/com/browknow/launcher/ui/theme/` — paleta Material 3, tipografía y tema.
- `app/src/test/java/com/browknow/launcher/` — 11 suites de pruebas unitarias y Robolectric.

## Convenciones de UI, idiomas (ES / EN) y seguridad

- **Kotlin + Jetpack Compose + Material 3** exclusivamente para la interfaz.
- **Usa siempre los wrappers de `com.browknow.launcher.design.*`:** importa `Text`, `Icon`, `Button`, `OutlinedButton`, `TextButton`, `IconButton`, `FilterChip` y `Tab` desde `com.browknow.launcher.design` (en lugar de `androidx.compose.material3` directamente) para que todo control nuevo herede automáticamente la traducción ES/EN y el tooltip informativo al mantener pulsado.
- **Cobertura bilingüe obligatoria:** añade cualquier texto nuevo en español a `AppTranslations.kt` o `AppTranslationsCatalog.kt`, actualiza `res/values-en/strings.xml` si modificas recursos XML/widget, y registra explicaciones específicas en `ActionTooltipRegistry.kt` si el botón tiene un comportamiento técnico especial.
- **No hardcodear secretos ni claves de firma** en código ni en archivos Gradle.
- **No usar datos falsos/simulados** para APIs del sistema o hardware; muestra el estado real y la acción correspondiente.
- **Comandos privilegiados:** cualquier entrada de usuario pasada a `su` o Shizuku **debe validarse** mediante *allow-lists* o expresiones regulares estrictas (ver `PrivilegedDeviceController.kt`).
- Usa `Modifier.testTag("nombre_en_snake_case")` en controles interactivos principales y `contentDescription` en iconos/imágenes informativas.
- Mantén objetivos táctiles mínimos de `48.dp`.

## Librerías nativas (16 KB)

Las librerías se compilan con **Android NDK r27.2 (`27.2.12479018`)** y **Rust stable (`1.100.1`)** usando:

```text
-Wl,-z,noexecstack -Wl,-z,max-page-size=16384
```

Ejecuta el workflow `Rebuild Native 16KB Libraries` en GitHub Actions cuando modifiques código en `native/`.
