#!/usr/bin/env bash
# Desktop (x86_64 Linux) build of the patched engine, for checking menus on a PC:
#   tools/build_desktop.sh
#   NFS5_GAME_PATH="/path/to/Game Files" NFS5_SAVE_DIR=/tmp/nfs5-saves NFS_NO_FOCUS=1 \
#     build/host-target/release/open-unleashed --fe=QuickRace
# The engine's scripted captures work too (see engine/crates/open-unleashed/src/app/fe_seq.rs):
#   NFS_FE_SEQ=<dir> NFS_FE_SEQ_FRAMES=120 NFS_FE_SEQ_SCRIPT='10@move:240,55|10@down|10@up' \
#     ... open-unleashed --fe=prerace --screenshot <dir>/still.png
# Built in the same podman image as the APK (tools/android-build.Containerfile); runs against the
# system's own SDL2 (libSDL2-2.0.so.0). Audio is left out (no cpal / ALSA headers in the image).
set -euo pipefail
cd "$(dirname "$0")/.."
ENGINE="$(command -v podman || command -v docker)"
tools/fetch_deps.sh
"$ENGINE" build -t nfs5-android-build -f tools/android-build.Containerfile tools
mkdir -p build/cargo-registry
"$ENGINE" run --rm -v "$PWD":/src:z -v "$PWD/build/cargo-registry":/opt/cargo/registry:z -w /src nfs5-android-build bash -c '
  set -e
  export PATH=$(ls -d $ANDROID_HOME/cmake/*/bin | head -1):$PATH
  if [ ! -e build/host-sdl2/libSDL2.so ]; then
    cmake -S third_party/SDL2 -B build/host-sdl2 -G Ninja -DCMAKE_BUILD_TYPE=Release \
      -DSDL_SHARED=ON -DSDL_STATIC=OFF -DSDL_TEST=OFF > /dev/null
    ninja -C build/host-sdl2 > /dev/null
    ln -sf libSDL2-2.0.so build/host-sdl2/libSDL2.so
  fi
  cd engine
  RUSTFLAGS="-L /src/build/host-sdl2" cargo build --release --bin open-unleashed \
    --no-default-features --target-dir /src/build/host-target'
echo "binary: build/host-target/release/open-unleashed"
