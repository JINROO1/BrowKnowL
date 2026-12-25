## Resumen
Describe brevemente los cambios realizados.

## Tipo de cambio
- [ ] Corrección de bug
- [ ] Nueva funcionalidad
- [ ] Traducciones / Tooltips / Documentación
- [ ] CI/CD o librerías nativas (`native/` / `jniLibs/`)

## Checklist
- [ ] `./gradlew :app:assembleDebug` compila sin errores.
- [ ] `./gradlew :app:testDebugUnitTest` pasa (incluyendo `LocalizationAndTooltipUnitTest`).
- [ ] Los nuevos controles UI usan `com.browknow.launcher.design.*` y tienen traducción ES/EN (`AppTranslations` / `AppTranslationsCatalog`) y tooltip informativo (`ActionTooltipRegistry`).
- [ ] Si se modificaron `.so`, todos los segmentos `LOAD` tienen alineación `0x4000` (16 KB).
- [ ] No se incluyeron secretos ni credenciales.
- [ ] Las funciones privilegiadas (Root/Shizuku/`WRITE_SECURE_SETTINGS`) degradan correctamente sin privilegios.
