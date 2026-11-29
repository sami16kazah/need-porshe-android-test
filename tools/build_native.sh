#!/usr/bin/env bash
# Inside the build container: SDL2 and the engine (libmain.so) for arm64 Android, into the app's jniLibs.
set -euo pipefail
cd "$(dirname "$0")/.."
API=24
NDK="${ANDROID_NDK_HOME:?}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
CMAKE_DIR="$ANDROID_HOME/cmake/3.22.1/bin"
OUT=build/android
JNI=android/app/src/main/jniLibs/arm64-v8a
mkdir -p "$OUT" "$JNI"

# --- SDL2 (shared, the Java glue in android/ comes from the same checkout) ---
"$CMAKE_DIR/cmake" -S third_party/SDL2 -B "$OUT/sdl2" -G Ninja \
  -DCMAKE_MAKE_PROGRAM="$CMAKE_DIR/ninja" \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-$API -DCMAKE_BUILD_TYPE=Release \
  -DSDL_SHARED=ON -DSDL_STATIC=OFF -DSDL_TEST=OFF -DSDL2_DISABLE_SDL2MAIN=ON
"$CMAKE_DIR/cmake" --build "$OUT/sdl2" -j"$(nproc)"

# --- the engine as libmain.so ---
export CARGO_TARGET_DIR="$PWD/$OUT/cargo"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$TC/aarch64-linux-android$API-clang"
export CC_aarch64_linux_android="$TC/aarch64-linux-android$API-clang"
export CXX_aarch64_linux_android="$TC/aarch64-linux-android$API-clang++"
export AR_aarch64_linux_android="$TC/llvm-ar"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-L native=$PWD/$OUT/sdl2 -C target-cpu=cortex-a55"
cargo build --release --locked --manifest-path engine/Cargo.toml \
  -p open-unleashed --lib --no-default-features --target aarch64-linux-android

# stripped copies go into the APK; the unstripped engine stays in build/symbols for crash reports
mkdir -p build/symbols
cp "$OUT/cargo/aarch64-linux-android/release/libmain.so" build/symbols/libmain.so
"$TC/llvm-strip" --strip-unneeded -o "$JNI/libmain.so" build/symbols/libmain.so
"$TC/llvm-strip" --strip-unneeded -o "$JNI/libSDL2.so" "$OUT/sdl2/libSDL2.so"
ls -la "$JNI"
