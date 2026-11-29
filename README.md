# OpenUnleashed for Android

An Android build of [OpenUnleashed](https://github.com/rzrbld/Open-Unleashed), the open-source
reimplementation of the engine of **Need for Speed: Porsche Unleashed** (PC, 2000), written in Rust.
It is built from the engine's `renfs5-h700` branch (the ReNFS5 handheld port: SDL2 window, GLES 3,
SDL2 audio and controllers), which maps well onto Android. Target device: arm64 phones with
OpenGL ES 3 (tested target: Samsung Galaxy A25).

> **You need your own copy of the game.** No file of the original game is in this repository or in the
> APK. The project is not affiliated with Electronic Arts, Eden Games or Porsche AG; the names are used
> only to say which game the engine runs.

## Install and first start

1. Get the APK: the **Actions** tab → latest run → artifact `open-unleashed-android`, or build it
   yourself (below). Install it (allow installing from unknown sources).
2. Copy the folder of your installed game, the one containing `GameData` and `FEData`, to the phone.
3. Start **Open Unleashed** and choose that folder. `GameData` and `FEData` (about 250 MB) are copied to
   `Android/data/io.github.sami16kazah.openunleashed/files/game/`. You can also copy them there
   yourself over USB.

`files/settings.txt` holds engine options, read at every start: `NFS_RENDER_SCALE` (picture size
as a fraction of the screen, 0.5 to 1, default 0.75), `NFS_VSYNC`, `NFS_FPS_CAP`, `NFS5_FPS_OVERLAY`.

Saves go to `files/saves/`, the engine's log to `files/open-unleashed.log`, and stdout/stderr
(panics) to `files/log.txt`. Please attach these when reporting a problem.

## Controls

* **Menus**: tap (SDL turns taps into mouse clicks). **Back** = Escape.
* **Racing**: an on-screen pad appears while a race runs and hides itself in menus and in the pause
  menu.
  * left thumb: steer ◀ ▶ (slide between them)
  * right thumb: BRAKE / GAS (slide between them), HAND (handbrake), GEAR+ / GEAR−
  * top: CAM, LOOK (look back), RESET, HORN, LIGHTS, PAUSE, and PAD (hide or show the pad)
  * **Back** opens the pause menu.
* A Bluetooth or USB **gamepad** or **keyboard** works as on the desktop (see the engine's
  [controls](https://github.com/rzrbld/Open-Unleashed/blob/main/docs/en/controls.md)). Hide the touch
  pad with PAD.

## Building

The engine is a git submodule (`engine/`, pinned commit); `patches/` holds the Android changes to it:
the crate also builds as `libmain.so` with SDL's `SDL_main` entry point (paths and settings for
Android), plus a flag that tells the app when a race is on screen.

Local build, needs podman or docker (the first run makes a ~4 GB image with the Android SDK/NDK and Rust):

```bash
tools/build_apk.sh
```

The output is `build/OpenUnleashed.apk`. The unstripped `build/symbols/libmain.so` is for reading
crash backtraces.

The steps, also run by the GitHub Actions workflow:

1. `tools/fetch_deps.sh`: SDL 2.30.9 into `third_party/`, the engine submodule, and the patches.
2. `tools/build_native.sh`: SDL2 (CMake + NDK r27c) and
   `cargo build --release -p open-unleashed --lib --no-default-features --target aarch64-linux-android`
   (Rust 1.99, `--no-default-features` drops cpal so all audio goes through SDL2).
3. `gradle -p android assembleRelease`: the Java side (SDL's activity, the setup screen and the
   touch pad in `android/`).

## Licence

GPL-3.0-or-later, like the engine ([LICENSE](LICENSE)). SDL2 is under the zlib licence.
Credits: the OpenUnleashed / ReNFS5 authors for the engine; this repository only adds the Android
packaging and touch controls.
