#!/usr/bin/env bash
# Build the APK on this machine:   tools/build_apk.sh
# Needs podman or docker. The first run builds a ~4 GB image with the Android SDK/NDK and Rust.
# No game data is involved: the app asks for the player's own copy on its first start.
set -euo pipefail
cd "$(dirname "$0")/.."
ENGINE="$(command -v podman || command -v docker)"
tools/fetch_deps.sh
"$ENGINE" build -t nfs5-android-build -f tools/android-build.Containerfile tools
mkdir -p build/cargo-registry
"$ENGINE" run --rm -v "$PWD":/src:z -v "$PWD/build/cargo-registry":/opt/cargo/registry:z -w /src nfs5-android-build bash -c '
  tools/build_native.sh &&
  gradle -p android assembleRelease --no-daemon'
cp android/app/build/outputs/apk/release/app-release.apk build/OpenUnleashed.apk
echo "APK: build/OpenUnleashed.apk (symbols: build/symbols/libmain.so)"
