# CIPHER Mobile — Dependency Audit (Phase 0)

## A. eDEX-UI runtime deps (src/package.json) — 25 + 1 optional

| Package | Verdict | Reason / Android note |
|---|---|---|
| @electron/remote ^1.2.2 | REMOVE | Electron-only remote APIs |
| augmented-ui ^1.1.2 | REUSE (if Option B) | CSS lib, pure asset |
| color 3.2.1 | ADAPT | port color math to Kotlin, or CSS handles it |
| geolite2-redist ^2.0.4 | REMOVE Phase-1 / INVESTIGATE Phase-6 | requires Node fs + Internet vendor DB |
| howler 2.2.3 | REPLACE | SoundPool/ExoPlayer + same WAV assets |
| maxmind 4.3.2 | REMOVE Phase-1 | paired with geolite2 |
| mime-types ^2.1.33 | REPLACE | MimeMap or built-in table |
| nanoid 3.1.30 | REPLACE | UUID/SecureRandom |
| node-pty 0.10.1 | REPLACE | Termux TerminalSession (JNI fork) |
| pdfjs-dist 2.11.338 | REPLACE | android.pdf.PdfRenderer |
| pretty-bytes 5.6.0 | ADAPT | format helper in Kotlin |
| shell-env 3.0.1 | REMOVE | login-shell env probe not needed on Android |
| signale 1.4.0 | REPLACE | Timber/logcat |
| smoothie 1.35.0 | REPLACE/ADAPT | Android chart lib (e.g. MPAndroidChart) or ADAPT time-series logic |
| systeminformation 5.9.7 | REPLACE | /proc + Build + ActivityManager |
| tail 2.2.4 | REPLACE | Rafiki streaming read in Kotlin IO |
| username 5.1.0 | REPLACE | Android user/local username mapping |
| which 2.0.2 | REMOVE | Termux PATH lookup via `execve` path probing inside shell env |
| ws 7.5.5 | REMOVE | in-process binder replaces local WS |
| xterm 4.14.1 | REPLACE | TerminalView component |
| xterm-addon-attach 0.6.0 | REMOVE | binding in-place on binder |
| xterm-addon-fit 0.5.0 | REPLACE (fit logic in TerminalView resize) |
| xterm-addon-ligatures 0.5.1 | REMOVE | no equivalent; optional feature loss |
| xterm-addon-webgl ^0.11.2 | REMOVE | TerminalView uses Canvas/Skia native render path |
| osx-temperature-sensor (optional) | REMOVE | macOS-only |

Native/deps pickup core: node built-ins `fs`, `path`, `os`, `https`, `child_process` — replaced by Kotlin/NIO/Os.

## B. Termux gradle deps (reusable modules)

| Module | Notables |
|---|---|
| terminal-emulator | NDK + `Android.mk`; forces cFlags; **JNI requires CMake/NDK 29 build environment on host** |
| terminal-view | `api project(":terminal-emulator")`; artifact `terminal-view 0.118.0` |
| termux-shared | appcompat 1.6.1, core 1.13.1, material 1.12.0, guava 24.1-jre, markwon 4.6.2, hiddenapibypass 6.1, window 1.1.0, commons-io **2.5 (constraint: never >2.5 on android <8)**, `:terminal-view`, `com.termux:termux-am-library:v2.0.0` |
| app | variant env `TERMUX_PACKAGE_VARIANT` default `apt-android-7` |

Build-time: `"org.gradle.jvmargs=-Xmx2048M"`, `android.useAndroidX=true`; compileSdk 36 / targetSdk 28 (Termux’s default; we may raise to 34), `ndkVersion 29.0.14206865`.

## C. Risk summary

1. **NDK toolchain lock-in** — Emoji/JNI lib for terminal-emulator must compile; verify NDK 29 installed locally or download.
2. **commons-io 2.5 ceiling** if we lower minSdk below 24 — keep minSdk ≥24 recommended (proposed minSdk 26).
3. **License** — GPL-3.0 chain for eDEX-UI; verify Termux artifact licenses (`terminal-view`, `terminal-emulator`) before shipping.
4. **No `npm` dependencies should be added in CIPHER Mobile Phase 1** (all UI/Kotlin); only assets carried over.
