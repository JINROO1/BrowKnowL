# Librerías nativas (Android 15/16 · SELinux W^X · 16 KB page size)

El contenedor en la nube donde se genera este proyecto **no incluye Android NDK, CMake, Clang/GCC ni Rust/Cargo**, por lo que no se incluyen binarios `.so` falsos ni vacíos en `app/src/main/jniLibs/`.

La app ya está preparada en `app/build.gradle.kts` (`useLegacyPackaging = true`) y `app/src/main/AndroidManifest.xml` (`android:extractNativeLibs="true"`) para extraer y ejecutar automáticamente cualquier librería `lib*.so` real colocada en:

```
app/src/main/jniLibs/arm64-v8a/
  ├── libbrowknow_core.so   (sonda Rust: pageSize, uid, userns)
  ├── libtalloc.so          (dependencia de proot)
  └── libproot.so           (ejecutable proot empaquetado como .so)
```

## Compilación local (Linux/macOS con NDK r27+ y Rust)

```bash
export ANDROID_NDK_HOME=/ruta/a/android-ndk-r27c
cargo install cargo-ndk
chmod +x native/build_16kb_libs.sh
ABI=arm64-v8a ./native/build_16kb_libs.sh
./gradlew :app:assembleDebug
```

## Compilación automática en GitHub Actions

Se incluye `.github/workflows/build-native-and-apk.yml` para instalar NDK r27 + Rust `cargo-ndk`, compilar las librerías reales con `-Wl,-z,max-page-size=16384`, empaquetarlas dentro del APK y publicar el artefacto listo para instalar en un dispositivo real.
