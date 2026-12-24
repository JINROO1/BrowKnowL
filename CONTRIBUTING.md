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
   - Las pruebas JVM pasen: `./gradlew :app:testDebugUnitTest`
   - Si modificas binarios nativos en `app/src/main/jniLibs/`, todos los segmentos `LOAD` mantengan alineación de **16 KB (`0x4000`)**.
4. Abre un **Pull Request** completando la plantilla e indicando si probaste en un dispositivo físico Android 14/15/16.

## Convenciones de código

- **Kotlin + Jetpack Compose + Material 3** exclusivamente para la interfaz.
- **No hardcodear secretos ni claves de firma** en código ni en archivos Gradle.
- **No usar datos falsos/simulados** para funciones de sistema o APIs nativas; si una capacidad requiere Root/Shizuku/`WRITE_SECURE_SETTINGS`, muestra el estado real y la acción correspondiente.
- Usa `Modifier.testTag("nombre_en_snake_case")` en controles interactivos principales y `contentDescription` en iconos/imágenes informativas.
- Mantén objetivos táctiles mínimos de `48.dp`.

## Librerías nativas (16 KB)

Las librerías se compilan con **Android NDK r27.2** y **Rust stable** usando:

```text
-Wl,-z,noexecstack -Wl,-z,max-page-size=16384
```

Puedes ejecutar el workflow `Rebuild Native 16KB Libraries` en GitHub Actions cuando cambies código en `native/`.
