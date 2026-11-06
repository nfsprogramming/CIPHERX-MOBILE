# CIPHER Mobile — Android Port Architecture (Phase 0 proposal)

Status: PROPOSAL. Requires user answers to AUDIT.md §§ 7 (Q1–Q3) before Phase 1 starts.

## 1. Recommended layers (Option A: native Kotlin)

```
┌─────────────────────────────────────────────────────┐
│ CipherApp Application (Kotlin)                      │
│   - global UncaughtExceptionHandler                 │
│   - app-scoped Settings (CipherSettings.json)       │
├─────────────────────────────────────────────────────┤
│ CipherService (foreground, like TermuxService)      │
│   - owns           → TerminalSession (via TermuxSession) |
│   - session client → CipherSessionClient            │
│   - session mgmt   → list/handle session list       │
│   - (later) RUN_COMMAND external intents           │
├─────────────────────────────────────────────────────┤
│ CipherActivity (host)                               │
│   - TerminalView (termux terminal-view lib)         │
│   - HUD Overlay panels (cpu/ram/net/files/themes)   │
│   - Modal system + FuzzyFinder + DocReader          │
├─────────────────────────────────────────────────────┤
│ Libraries (bundled source, per Triple)              │
│   terminal-emulator  terminal-view  termux-shared   │
│   (as per REUSE-MATRIX classifications)             │
└─────────────────────────────────────────────────────┘
```

## 2. Key replacements (from eDEX-UI)

- Electron `IpcMain/ipcRenderer` → Android Binder/Intents + live ViewModel flows.
- node-pty local shell fork + `ws` local server → `TerminalSession` (`JNI spawn`) inside our own Service; 64KB `ByteQueue` already tuned.
- xterm.js + fit/webgl addons → `TerminalView` with `TerminalRenderer` + font/CFO sizing + cursor blink.
- `@electron/remote` surface → Kotlin thin wrappers (Android `Context` + paths).
- `systeminformation` cluster → `SystemMonitor` (Kotlin, /proc/stat + /proc/meminfo + ActivityManager process list), single-threaded, low-frequency refresh loop.
- `filesystem.class.js` (Node fs) → Kotlin NIO for app roots; **SAF** only for shared-storage directories; UTF-8 icon matcher re-used from `file-icons.json`.
- `howler` → SoundPool (oneshot) / ExoPlayer (media player class).
- `updateChecker` → OkHttp + `CheckForUpdate` (no shell.out for external).

## 3. Security posture carried forward

- eDEX-UI’s CSP is obsolete without WebView; with Option A we eliminate the XSS surface.
- We do **NOT** need `sharedUserId` nor MANAGE_EXTERNAL_STORAGE in Phase-1; keep the minimal manifest (Android 13+ POST_NOTIFICATIONS required for the foreground service notification).
- UncaughtExceptionHandler + session cleanup mirrors eDEX-UI `_boot.js` behavior.

## 4. Module graph (Phase-1 target)

```
cipher-mobile/
  app/                 (Android application, min 26/ target 34)
  cipher-emu+/         (vendor copy of terminal-emulator, unchanged)
  cipher-view+        (vendor copy of terminal-view, unchanged)
  cipher-shared=       (thin adaptation of termux-shared constants + logger)
  cipher-ui/           (Compose panels, HUD, themes)
```

Module vendoring decision reserved pending AUDIT.md Q3.

## 5. Data & terminal sizing/lifecycle notes

- Sizing from TerminalView via `view.pagerize` measured layout → TerminalSession.updateSize(col,row,...).
- Session dismissal: user closes tab (CipherService.removeTermuxSession equivalent) → session finishes by our client `onSessionFinished` → JNI waiter clears.
- Back/foreground: keep service alive; attach/detach view without killing PTYs (bd4 Termux same pattern).
