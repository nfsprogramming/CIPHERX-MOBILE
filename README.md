# CIPHER Mobile (CIPHERX-MOBILE)

> High-performance sci-fi HUD terminal environment for Android, inspired by eDEX-UI aesthetics and powered by Termux's native terminal emulation engine.

---

## Overview

**CIPHER Mobile** is an Android-native cyberpunk terminal and system console. It brings the retro-futuristic HUD workstation experience to mobile devices while replacing Electron and desktop browser overhead with native Android components and C/JNI terminal virtualization:

- **Native Terminal Engine**: Built on Termux's proven `:terminal-emulator` and `:terminal-view` modules for VT-100 and xterm escape code compliance.
- **On-Screen HUD Keyboard**: Custom touch keyboard panel (`KeyboardPanelView`) supporting terminal control codes, modifier states (Shift, Ctrl, Alt, Fn, CapsLock), and dynamic key layouts.
- **Hardware & System Monitor**: Live CPU graph, memory utilization bar, network bandwidth sparklines, and top process monitor (`SystemPanels`, `MockStats`, `SystemStats`).
- **Sci-Fi Theme**: Dark neon cyberpunk aesthetic (`#001410` base) designed for full-screen touch immersion.

---

## Features

- **Interactive Shell Session**: Spawns local interactive terminal processes (`/system/bin/sh`) via native Linux PTY bridges (`termux.c`).
- **ANSI / VT-100 / xterm Emulation**: Complete escape sequence handling, 24-bit true-color styling, Sixel graphics support, and alternate screen buffers.
- **Cyberpunk HUD Panels**:
  - `CpuPanelView`: Real-time multi-point history chart for CPU load.
  - `MemPanelView`: Dynamic memory usage meter with real-time percentage readouts.
  - `NetPanelView`: Real-time network throughput monitor (TX/RX kB/s).
  - `TopPanelView`: Tabular process viewer showing PID, CPU%, memory, and command names.
- **Cybernetic Touch Keyboard**:
  - Integrated terminal controls: ESC, TAB, Arrow navigation (`\u001b[A`, `\u001b[B`, etc.), Return (`\r`).
  - Active modifier toggle engine: Shift, Ctrl, Alt, Fn, and CapsLock states.
- **Touch Gesture Recognition**: Terminal zoom scaling, drag selection, and contextual text copy/paste handles.

---

## Tech Stack & Architecture

- **Platform**: Android (minSdk 21, targetSdk 28, compileSdk 36)
- **Languages**: Kotlin (Android application), Java (terminal engine), C11 (JNI PTY subshell)
- **Build System**: Gradle 8.11.1 with Android Gradle Plugin 8.9.3, CMake 3.22.1, and Android NDK
- **Core Architecture**:
  - `:app` — Primary activity, HUD layout, custom views, and state controllers.
  - `:terminal-emulator` — Vendored Termux core terminal virtualizer and PTY JNI bindings.
  - `:terminal-view` — Custom Android `View` rendering the terminal character grid and handling touch/key events.

---

## Prerequisites

Before building CIPHER Mobile locally, ensure the following toolchains are installed:

- **JDK**: Java Development Kit 17 (verified with OpenJDK 17)
- **Android SDK**: Build Tools 36.0.0, API 36 platform
- **Android NDK**: NDK 27.x or 28.x (configured in `local.properties` or via `ANDROID_HOME`)
- **CMake**: Version 3.22.1+

---

## Project Structure

```
cipher-mobile/
├── app/
│   ├── build.gradle                  # App configuration & dependencies
│   └── src/main/
│       ├── AndroidManifest.xml       # Permissions & main activity declaration
│       ├── java/com/cipher/mobile/
│       │   ├── CipherTerminalClient.kt   # Terminal session callback bridge
│       │   ├── KeyboardLayout.kt         # Key definitions & character maps
│       │   ├── KeyboardPanelView.kt      # Touch HUD keyboard view
│       │   ├── MainActivity.kt           # Entry activity hosting HUD & terminal
│       │   ├── MockStats.kt              # Real-time metrics streaming provider
│       │   ├── SystemPanels.kt           # Custom views (CPU, Mem, Net, Top)
│       │   └── SystemStats.kt            # /proc system stats collector
│       └── res/layout/activity_main.xml  # HUD container and terminal layout
├── terminal-emulator/                # Vendored Termux terminal emulator core
│   ├── src/main/jni/                 # Native C PTY subshell code (termux.c)
│   └── src/test/java/                # Comprehensive VT terminal test suites
├── terminal-view/                    # Vendored Termux terminal renderer view
├── docs/
│   └── audit/                        # Architecture & feasibility documentation
├── gradlew                           # Gradle wrapper script (Linux/macOS)
├── gradlew.bat                       # Gradle wrapper script (Windows)
├── build.gradle                      # Root project build configuration
├── settings.gradle                   # Multi-module settings
├── THIRD_PARTY_NOTICES.md            # Upstream licensing details
└── LICENSE                           # GNU General Public License v3.0
```

---

## Building & Testing

### 1. Run Unit Tests

Execute the comprehensive terminal emulator test suites:

```bash
# On Linux / macOS
./gradlew test

# On Windows (PowerShell / Command Prompt)
.\gradlew.bat test
```

### 2. Build Debug APK

Generate a debug build ready for installation on devices or emulators:

```bash
# On Linux / macOS
./gradlew assembleDebug

# On Windows (PowerShell / Command Prompt)
.\gradlew.bat assembleDebug
```

Output APK location:
`app/build/outputs/apk/debug/app-debug.apk`

### 3. Build Release APK

Compile the release variant:

```bash
# On Linux / macOS
./gradlew assembleRelease

# On Windows (PowerShell / Command Prompt)
.\gradlew.bat assembleRelease
```

Output APK location:
`app/build/outputs/apk/release/app-release-unsigned.apk`

---

## Installation & Deployment

Deploy the debug build to any attached Android device with USB debugging enabled:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To sign the release APK for production distribution:

```bash
apksigner sign --ks release-key.jks --out app-release.apk app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## Releases & Downloads

Pre-built binaries, release notes, and SHA-256 checksums are available on GitHub Releases:

- [Latest GitHub Releases](https://github.com/nfsprogramming/CIPHERX-MOBILE/releases)

---

## Known Limitations

- **Target SDK 28**: CIPHER Mobile intentionally targets Android API level 28 (Android 9.0) in parity with Termux, allowing execution of user binaries and scripts within application storage without Android 10+ W^X execution restrictions.
- **Unsigned Release Output**: Automated builds produce unsigned release APKs (`app-release-unsigned.apk`). Signing with a valid keystore or debug key is required before installation.
- **Subshell Defaults**: Terminal instances launch Android's default shell (`/system/bin/sh`). Additional utility packages require standalone binary installation.

---

## Documentation

Phase 0 architecture specifications, feasibility studies, and inventory reports:
- [Android Architecture Specification](docs/audit/ANDROID-ARCHITECTURE.md)
- [Feasibility & Verification Audit](docs/audit/AUDIT.md)
- [Dependency Audit & Strategy](docs/audit/DEPENDENCY-AUDIT.md)
- [Implementation Plan & Milestones](docs/audit/IMPLEMENTATION-PLAN.md)
- [Source Reuse Matrix](docs/audit/REUSE-MATRIX.md)
- [UI Inventory](docs/audit/UI-INVENTORY.md)

---

## Contributing

1. Fork the repository and create a feature branch (`git checkout -b feature/hud-widget`).
2. Verify all unit tests pass before submitting changes (`./gradlew test`).
3. Commit changes with clear, descriptive commit messages.
4. Open a Pull Request against `main`.

---

## License & Third-Party Notices

- **CIPHER Mobile** application source code is licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE) for the full license text.
- Vendored terminal virtualization components (`:terminal-emulator`, `:terminal-view`) are vendored from [Termux](https://github.com/termux/termux-app) under the **Apache License 2.0**. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full notices and attributions.
