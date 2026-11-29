#!/usr/bin/env bash
# Fetch pinned third-party sources (SDL2) into third_party/ and apply the engine patches.
set -euo pipefail
cd "$(dirname "$0")/.."
SDL_TAG=release-2.30.9
mkdir -p third_party
if [ ! -d third_party/SDL2 ]; then
  git clone --depth 1 --branch "$SDL_TAG" https://github.com/libsdl-org/SDL.git third_party/SDL2
fi
# only SDL's Java sources are used; its sample project's Gradle wrapper is not needed
rm -rf third_party/SDL2/android-project/gradle third_party/SDL2/android-project/gradlew*
# engine submodule at the pinned commit + our Android patches
git submodule update --init engine
for p in patches/*.patch; do
  if git -C engine apply --check "../$p" 2>/dev/null; then
    git -C engine apply "../$p" && echo "applied $p"
  else
    git -C engine apply --reverse --check "../$p" 2>/dev/null && echo "already applied $p" || { echo "cannot apply $p"; exit 1; }
  fi
done
echo "dependencies ready"
