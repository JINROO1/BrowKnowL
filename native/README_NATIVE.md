# Librerías nativas (Android 15/16+ · SELinux W^X · 16 KB page size)

**BrowKnow Launcher** incluye binarios nativos reales precompilados con **Android NDK r27.2 (`27.2.12479018`)** y **Rust `1.100.1`** usando `-Wl,-z,max-page-size=16384`, alineados a **16 KB (`0x4000`)** tanto para `arm64-v8a` como para `x86_64`.

La app está configurada en `app/build.gradle.kts` (`useLegacyPackaging = true`) y `app/src/main/AndroidManifest.xml` (`android:extractNativeLibs="true"`) para extraer y ejecutar directamente los binarios desde `nativeLibraryDir` cumpliendo **SELinux W^X** en Android 10–16+.

## Inventario incluido en `app/src/main/jniLibs/`

```text
app/src/main/jniLibs/
├── arm64-v8a/
│   ├── libbrowknow_core.so   # Sonda Rust staticlib + puente JNI en C (pageSize, uid, userns)
│   ├── libtalloc.so          # Samba talloc 2.4.2 (dependencia de proot)
│   ├── libproot.so           # Termux proot PIE empaquetado como .so (RUNPATH: $ORIGIN)
│   └── libproot-loader.so    # Cargador freestanding para execve dentro de proot
└── x86_64/
    ├── libbrowknow_core.so
    ├── libtalloc.so
    ├── libproot.so
    └── libproot-loader.so
```

## Compilación cruzada local (Linux/macOS con NDK r27.2+ y Rust)

Si modificas `native/browknow-core/` o quieres recompilar los artefactos para una ABI específica:

```bash
export ANDROID_NDK_HOME=/ruta/a/android-ndk-r27.2
cargo install cargo-ndk
chmod +x native/build_16kb_libs.sh
ABI=arm64-v8a ./native/build_16kb_libs.sh
ABI=x86_64 ./native/build_16kb_libs.sh
./gradlew :app:assembleDebug
```

Verifica la alineación ELF de 16 KB (`0x4000` o `0x10000`) con:

```bash
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf" -l app/src/main/jniLibs/arm64-v8a/libproot.so | grep LOAD
```

## Compilación y verificación automática en GitHub Actions

- **`.github/workflows/build-native-and-apk.yml`:** verifica que todos los `.so` en `app/src/main/jniLibs/*/*.so` tengan segmentos `LOAD` alineados a `0x4000` / `0x10000`, compila el APK completo y ejecuta las pruebas unitarias.
- **`.github/workflows/rebuild-native-libs.yml`:** recompila el código en `native/` con NDK r27.2 y Rust stable al detectar cambios o ejecutarse manualmente (`workflow_dispatch`).
