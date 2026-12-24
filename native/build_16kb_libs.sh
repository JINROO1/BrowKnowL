#!/usr/bin/env bash
set -euo pipefail

# Cross-compiles real 16 KB-aligned native libraries for Android 15/16 SELinux W^X
# Output: app/src/main/jniLibs/<abi>/{libbrowknow_core.so,libtalloc.so,libproot.so}
#
# Requirements on host machine (Linux/macOS):
#   - Android NDK r27+ exported via ANDROID_NDK_HOME
#   - Rust toolchain + cargo-ndk (`cargo install cargo-ndk`)
#   - git, make, autoconf, python3, curl

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
OUT_DIR="$REPO_ROOT/app/src/main/jniLibs"
BUILD_TMP="$SCRIPT_DIR/.build"

: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to Android NDK r27 or newer}"
ABI="${ABI:-arm64-v8a}"
API_LEVEL="${API_LEVEL:-26}"

case "$ABI" in
  arm64-v8a)
    TRIPLE="aarch64-linux-android"
    RUST_TARGET="aarch64-linux-android"
    ;;
  x86_64)
    TRIPLE="x86_64-linux-android"
    RUST_TARGET="x86_64-linux-android"
    ;;
  armeabi-v7a)
    TRIPLE="armv7a-linux-androideabi"
    RUST_TARGET="armv7-linux-androideabi"
    ;;
  *)
    echo "ABI no soportada: $ABI" >&2
    exit 1
    ;;
esac

HOST_TAG="$(uname -s | tr '[:upper:]' '[:lower:]')-x86_64"
TOOLCHAIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$HOST_TAG"
CC="$TOOLCHAIN/bin/${TRIPLE}${API_LEVEL}-clang"
AR="$TOOLCHAIN/bin/llvm-ar"
RANLIB="$TOOLCHAIN/bin/llvm-ranlib"
LDFLAGS_16K="-Wl,-z,max-page-size=16384"

mkdir -p "$OUT_DIR/$ABI" "$BUILD_TMP"

echo "==> [1/3] Compilando libbrowknow_core.so ($ABI, 16 KB align)"
rustup target add "$RUST_TARGET"
RUSTFLAGS="-C link-arg=${LDFLAGS_16K}" \
  cargo ndk -t "$ABI" --platform "$API_LEVEL" \
  --manifest-path "$SCRIPT_DIR/browknow-core/Cargo.toml" \
  build --release
cp "$SCRIPT_DIR/browknow-core/target/$RUST_TARGET/release/libbrowknow_core.so" "$OUT_DIR/$ABI/libbrowknow_core.so"

echo "==> [2/3] Compilando libtalloc.so ($ABI, 16 KB align)"
TALLOC_SRC="$BUILD_TMP/talloc"
if [ ! -d "$TALLOC_SRC" ]; then
  mkdir -p "$TALLOC_SRC"
  curl -fsSL https://www.samba.org/ftp/talloc/talloc-2.4.2.tar.gz | tar -xz -C "$TALLOC_SRC" --strip-components=1
fi
pushd "$TALLOC_SRC" >/dev/null
cat > cross-answers.txt <<EOF
Checking uname sysname type: "Linux"
Checking uname machine type: "aarch64"
Checking uname release type: "6.1"
Checking uname version type: "Android"
Checking simple C program: OK
rpath library support: OK
-Wl,--version-script support: OK
Checking getconf LFS_CFLAGS: OK
Checking correct behavior of strtoll: OK
Checking for working strptime: OK
Checking for C99 vsnprintf: OK
Checking for HAVE_SECURE_MKSTEMP: OK
Checking getconf large file support flags work: OK
EOF
CC="$CC" AR="$AR" RANLIB="$RANLIB" LDFLAGS="$LDFLAGS_16K" \
  ./configure --prefix="$BUILD_TMP/sysroot-$ABI" \
  --cross-compile --cross-answers=cross-answers.txt \
  --disable-python --disable-rpath
make -j"$(nproc)" shared_library
cp bin/default/libtalloc.so* "$OUT_DIR/$ABI/libtalloc.so" || true
popd >/dev/null

echo "==> [3/3] Clonando y compilando proot como libproot.so ($ABI, 16 KB align)"
PROOT_SRC="$BUILD_TMP/proot"
if [ ! -d "$PROOT_SRC" ]; then
  git clone --depth=1 https://github.com/termux/proot.git "$PROOT_SRC"
fi
pushd "$PROOT_SRC/src" >/dev/null
make clean || true
CC="$CC" STRIP="$TOOLCHAIN/bin/llvm-strip" \
  CFLAGS="-I$BUILD_TMP/sysroot-$ABI/include -O2 -fPIE" \
  LDFLAGS="$LDFLAGS_16K -pie -L$OUT_DIR/$ABI -ltalloc" \
  make -j"$(nproc)" proot
cp proot "$OUT_DIR/$ABI/libproot.so"
popd >/dev/null

echo "==> Listo. Binarios en $OUT_DIR/$ABI:"
ls -lh "$OUT_DIR/$ABI"
echo "==> Verifica alineación ELF LOAD (debe mostrar 0x4000 / 16384):"
"$TOOLCHAIN/bin/llvm-readelf" -l "$OUT_DIR/$ABI/libbrowknow_core.so" | grep -E "LOAD|Align" -A1 || true
