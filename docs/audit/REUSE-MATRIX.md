# CIPHER Mobile — Reuse Matrix (Phase 0)

Classifications: REUSE (ship as-is) / ADAPT (port with changes) / REPLACE (substitute with Termux/Android equivalent) / REMOVE (delete) / INVESTIGATE (unresolved — needs decision).

## A. eDEX-UI sources

| Component | File(s) | Verdict | Notes |
|---|---|---|---|
| Boot/entry | `src/_boot.js` (13.7 KB) | REPLACE | Electron app lifecycle + `@electron/remote` init + userData handling → Kotlin `Application` + `Service` |
| Renderer/UI glue | `src/_renderer.js` (47 KB) | ADAPT | Escape/CSS/HTML helpers ported to Kotlin utils; drop `@electron/remote` import; drop window.onerror boot screen → Android boot screen |
| Multi-thread worker | `src/_multithread.js` (2.4 KB) | REPLACE | cluster workers + systeminformation → Android /proc + ActivityManager single-threaded monitor |
| HTML shell | `src/ui.html` (3.5 KB) | ADAPT | If keep HTML UI (Option B); CSP must be rewritten; else drop |
| Terminal (client) | `src/classes/terminal.class.js` xterm+add-ons branch | REPLACE | → `com.termux.view.TerminalView` + `TerminalSession` |
| Terminal (server/pty) | same file, node-pty+ws branch | REPLACE | → in-process `TermuxService`-pattern or direct `TerminalSession createTermuxSession()` |
| Sound FX | `src/classes/audiofx.class.js` (2.7 KB) | ADAPT | Rewire to SoundPool/ExoPlayer; re-use WAV assets |
| Clock | `clock.class.js` (1.8 KB) | REUSE logic / ADAPT | Simple; port to Kotlin coroutine timer + view |
| Conn Info | `conninfo.class.js` (4 KB) | ADAPT | smoothie sparkline → Android chart lib or drawRoute Canvas |
| CPU Info | `cpuinfo.class.js` (7.2 KB) | REPLACE | systeminformation + smoothie → /proc/{stat,loadavg} + custom chart |
| Doc reader | `docReader.class.js` (3.4 KB) | ADAPT | pdfjs-dist → Android PdfRenderer; keep UI idea |
| Filesystem | `filesystem.class.js` (37.8 KB) | ADAPT | File/icon/fuzzy logic reusable; node `fs`/`path` + mime-types → NIO + Android SAF for non-app dirs |
| Fuzzy finder | `fuzzyFinder.class.js` (5.5 KB) | REUSE logic | algorithm portable |
| Hardware inspector | `hardwareInspector.class.js` (1.8 KB) | REPLACE | systeminformation → Build.* + `/proc/cpuinfo` |
| Keyboard | `keyboard.class.js` (47 KB) | ADAPT | big; JSON layout engine reuse; DOM keyboard → Compose/View keyboard or on-screen overlay |
| Location globe | `locationGlobe.class.js` (9.5 KB) | INVESTIGATE | 3P vendor `encom-globe` + `grid.json`; expensive on mobile; propose Phase-5 optional |
| Media player | `mediaPlayer.class.js` (7.9 KB) | ADAPT | ExoPlayer replacement; file icons JSON reuse |
| Modal | `modal.class.js` (8 KB) | ADAPT | nanoid ids → uuid; DOM modal → Compose/View dialog |
| Net stat | `netstat.class.js` (7.9 KB) | REPLACE/REMOVE | greps /proc/net + GeoIP; needs new Android impl or Phase-6 feature |
| RAM watcher | `ramwatcher.class.js` (3.8 KB) | REPLACE | /proc/meminfo + ActivityManager |
| System info | `sysinfo.class.js` (4.2 KB) | REPLACE | sysinfo + os → Build + /proc + TelephonyManager |
| Top list | `toplist.class.js` (9.7 KB) | REPLACE | systeminformation + smoothie → ProcessMonitor activity |
| Update checker | `updateChecker.class.js` (3 KB) | ADAPT | HTTPS to GitHub API + `@electron/remote` → OkHttp + AppUpdater |
| File icons generator | `file-icons-generator.js` + 6 uninitialized git submodules | REMOVE | only regenerates committed `file-icons.json`; not used in port |
| Assets | `src/assets/*`: css, audio, fonts, icons (file-icons.json etc.), kb_layouts, themes | REUSE | Re-use verbatim; preserve license headers/augmented-ui references |
| Package scripts | root `package.json` scripts, `prebuild-minify.js` | REMOVE | Electron-specific |

## B. Termux sources

| Component | Verdict | Notes |
|---|---|---|
| `terminal-emulator` (JNI emu + ByteQueue + TerminalBitmap + Logger + ITermImage + tests) | REUSE | core PTY emulation engine; keep submodule/vendor src |
| `terminal-view` (TerminalView, TerminalRenderer, GestureAndScaleRecognizer, PopupWindowCompatGingerbread) | REUSE | attach to our session client |
| `termux-shared` (TermuxConstants, ShellUtils, AppShell, TermuxSession, Logger, UriUtils, IntentUtils, plugins) | ADAPT | reuse constants & shell runner; drop plugin/notification baggage we don’t need |
| `TermuxService` | ADAPT | Model for our session host service; drop notification channel specifics where unwanted |
| `RunCommandService` + RUN_COMMAND constants/intents | REMOVE initially | We are the app; direct service binding. KEEP as Phase-6 optional external API |
| Termux `app` module UI (TermuxActivity, sessions list, settings/help, FileReceiver, UserAction) | REMOVE | Replace with CIPHER UI |
| `TermuxTerminalViewClient/TermuxTerminalSessionActivityClient/...ServiceClient` | ADAPT | mimic structure, with our UI |
| AndroidManifest perms list | REUSE selective | drop MANAGE_EXTERNAL_STORAGE unless Phase-6 needs it |

## C. Summary counts

- REUSE: 9 | ADAPT: 11 | REPLACE: 9 | REMOVE: 5 | INVESTIGATE: 1 → of eDEX-UI components (excludes assets).
- Overall: ~60% new/replaced code, ~40% preserved or portable.
