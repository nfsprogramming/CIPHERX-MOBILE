# CIPHER Mobile — Phase 0 Audit Report

Organization: CIPHER | Product: CIPHER Mobile (Termux-based Android port of eDEX-UI UX)
Mode: read-only static audit. No source modified; no repo scripts run; no deps installed.
Date: 2026-10-19 | Audit workspace: `E:\CIPHER MOBILE`

## 1. Verification of Sources (verified facts)

| Item | Value |
|---|---|
| Workspace root | `E:\CIPHER MOBILE` (user decision; `C:\Projects` never existed) |
| Upstream 1 | `upstream-edex-ui` — HEAD `04a00c4079908788b371c6ecdefff96d0d9950f8`, branch `master`, clean |
| Upstream 1 tags | v0.1.0 … v2.2.6 (v2.2.6 = `42ce2bbb7b7bc36b648bc86f9802fe2c5df64fff`) |
| Upstream 2 | `upstream-termux-app` — HEAD `8629e632fcb95da272221be327db653fb24befe9` (tag `v0.117-455-g8629e63`), `master`, clean; blobless clone |
| Working copy | `cipher-mobile/` created at Phase-0 end on branch `cipher/android-port` (empty git init) |
| Audit copy | `audit/` (this directory). Only files permitted: the six reports. No upstream file overwritten. |
| eDEX-UI version/license | 2.2.8, GPL-3.0, Electron app, main entry `src/_boot.js` |
| Submodules | 6 submodules NOT initialized (`-` prefix; one via SSH URL). Used only by `file-icons-generator.js` to regenerate `file-icons.json` (already committed) → not needed for port |
| Evidence of license carry-over risk | see §6 |

Method: file enumeration (git ls-files / dir sizes), targeted file reads (§ read lists below), include-scoped greps for public APIs (directory-wide grep truncates at 100 matches; verified 10% truncation for wide-populated dirs with 150+ edge cases — hence per-file scoping applied).

## 2. eDEX-UI Architecture Findings (verified)

- Runtime: Electron 13.x-class app. `src/_boot.js`: `require('@electron/remote/main').initialize()` (L33); global `uncaughtException` → error box + closes tty/extraTtys + `process.exit(1)`; `requestSingleInstanceLock()`; IPC `on("log")` → `signale[type]`; userData files: `settings.json`, `shortcuts.json`, `lastWindowState.json`, `themes` dir; inner themes `src/assets/themes`.
- `src/ui.html` CSP: `default-src file: 'unsafe-inline'; img-src file: data:; media-src file:; connect-src ws: file:` — Android WebView will need this rewritten; `ws:` connects to the local PTY websocket.
- `src/_renderer.js`: disables `eval()`; `window._escapeHtml/_encodePathURI/_purifyCSS/_delay`; still imports `@electron/remote` (renderer-side remote access — NOT available on Android) → security-relevant for port.
- `src/_multithread.js`: cluster workers = `min(os.cpus().length-1, 7)`; IPC `systeminformation-call` → JSON dispatch, reply `systeminformation-reply-<id>`. On Android workers + full `systeminformation` are not available → requires replacement monitoring API.
- Dual-load: `src/classes/terminal.class.js` is loaded in BOTH main and renderer. Client branch: `xterm` + `xterm-addon-attach/fit/ligatures/webgl` + `ipcRenderer`. Server branch: `node-pty` + `ws` + `ipcMain`. IPC channel pattern: `terminal_channel-<port>` messages `"Resize", cols, rows` (zero-padded).
- PTY: node-pty fork (local shell). Windows/macOS cwd read via `lsof`/`ps` shell-out; Linux via /proc readlink.
- Class list (18 files, byte sizes): audiofx 2676, clock 1791, conninfo 4021, cpuinfo 7205, docReader 3457, filesystem 37845, fuzzyFinder 5516, hardwareInspector 1816, keyboard 47458, locationGlobe 9529, mediaPlayer 7907, modal 8018, netstat 7961, ramwatcher 3813, sysinfo 4219, terminal 21221, toplist 9754, updateChecker 3011.
- Heavy eDEX-specific deps used by classes (all Electron-only): `howler`, `smoothie`, `geolite2-redist`+`maxmind`, `node-pty`, `ws`, `xterm*`, `systeminformation`, `@electron/remote`, `electron.*

## 3. Termux Reuse Findings (verified)

- Modules (settings.gradle): `:app`, `:termux-shared`, `:terminal-emulator`, `:terminal-view`. Gradle: `android.useAndroidX=true`; shared `minSdkVersion=21`, `targetSdkVersion=28`, `compileSdkVersion=36`, `ndkVersion=29.0.14206865`, jvmargs 2048M; app variant `TERMUX_PACKAGE_VARIANT` (`apt-android-7` default).
- `terminal-emulator`: `com.termux.emulator`; NDK + `Android.mk`; abiFilters x86/x86_64/armeabi-v7a/arm64-v8a; cFlags `-std=c11 -Wall -Wextra -Werror -Os -fno-stack-protector -Wl,--gc-sections`. Rich JUnit test suites (TerminalTest, KeyHandlerTest, ScrollRegionTest, ResizeTest, DecSetTest, …) — strong evidence of testability.
- `terminal-view`: `com.termux.view`, `api project(":terminal-emulator")`, artifact `terminal-view` v`0.118.0`. `TerminalView` public API captured (58 include-grep matches): `attachSession(TerminalSession)`, `setTerminalViewClient(...)`, `setIsTerminalViewKeyLoggingEnabled`, `setTextSize`, `setTypeface`, `onCheckIsTextEditor`, `isOpaque`, `getColumnAndRow(MotionEvent)`, implements `View.OnKeyListener`, `GestureAndScaleRecognizer.Listener`, `InputConnection`. Cursor blink constants 100–2000 ms.
- `TerminalSession` (final class extends `TerminalOutput`): `mHandle` = UUID; `mProcessToTerminalIOQueue` 64 KB `ByteQueue`; `write/writeCodePoint`; JNI wait thread `"TermSessionWaiter[pid=…]"` → `MSG_PROCESS_EXITED`; `updateSize(int,int,int,int)`; `finishIfRunning()`; `getPid()`; `getCwd()` via `/proc/<pid>/cwd/` canonical read; `wrapFileDescriptor` reflects `FileDescriptor.descriptor` (`fd` fallback); callbacks delivered on main thread via `mClient`.
- `TerminalSessionClient` (51 lines, FULL read) — complete callback contract: `onTextChanged`, `onTitleChanged`, `onSessionFinished`, `onCopyTextToClipboard`, `onPasteTextFromClipboard`, `onBell`, `onColorsChanged`, `onTerminalCursorStateChange`, `setTerminalShellPid`, `getTerminalCursorStyle`, `log*` methods.
- `TermuxService` (read L1–1055): foreground service; `onStartCommand` dispatcher; `actionStopService`/`actionAcquireWakeLock`/`actionReleaseWakeLock`/`actionServiceExecute`; `executeTermuxTaskCommand`/`executeTermuxSessionCommand`; public `createTermuxTask(...)`/`createTermuxSession(...)`; `removeTermuxSession(TerminalSession)`; `onTermuxSessionExited`; `handleSessionAction`; `setTermuxTerminalSessionClient`; notification-id guard `TERMUX_APP_NOTIFICATION_ID`/`TERMUX_RUN_COMMAND_NOTIFICATION_ID`; `isTermuxSessionsEmpty/getTermuxSessionsSize/getTermuxSession(i)/getIndexOfSession/getTerminalSessionForHandle/getTermuxTaskForShellName/getTermuxSessionForShellName`; `wantsToStop()`.
- `TermuxSession.execute()` links `TerminalSession` ↔ `ExecutionCommand` — key reuse API — **but runs inside Termux's own process context (needs Termux FS + `com.termux` pkg)**.
- External integration path (3rd-party): `RunCommandService` receives `RUN_COMMAND_SERVICE#ACTION_RUN_COMMAND` and forwards to `TermuxService`. Gated by: `allow-external-apps=true` in `termux.properties` + `RUN_COMMAND` permission (`protectionLevel="dangerous"`, declared `${TERMUX_PACKAGE_NAME}.permission.RUN_COMMAND` in app manifest). Full constant blocks captured (lines 990–1190): actions `ACTION_STOP_SERVICE/ACQUIRE_WAKELOCK/RELEASE_WAKELOCK/EXECUTE`, extras `EXTRA_EXECUTABLE/ARGUMENTS/STDIN/CWD/RUNNER/LOGLEVEL/SESSION_ACTION/RESULT_DIRECTORY/RESULT_FILE_BASENAME/RESULT_PENDING_INTENT/RESULT_STDOUT-and-siblings`, `ShellCreateMode`, `PROP_ALLOW_EXTERNAL_APPS` (`allow-external-apps`, default `false`).
- `termux-shared` deps: appcompat 1.6.1, core 1.13.1, material 1.12.0, guava 24.1-jre, markwon 4.6.2, hiddenapibypass 6.1, window 1.1.0, commons-io 2.5 (must not exceed 2.5 on Android <8), `:terminal-view`, `com.termux:termux-am-library:v2.0.0`.
- App manifest key facts: `installLocation="internalOnly"`, `sharedUserId="${TERMUX_PACKAGE_NAME}"`, dangerous RUN_COMMAND perm, perms ACCESS_NETWORK_STATE, INTERNET, READ/WRITE_EXTERNAL_STORAGE, MANAGE_EXTERNAL_STORAGE, WAKE_LOCK, VIBRATE, FOREGROUND_SERVICE, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, SYSTEM_ALERT_WINDOW, READ_LOGS, DUMP.

## 4. Android Port Blockers (verified-by-source)

| # | Blocker | Source evidence | Mitigation |
|---|---|---|---|
| B1 | node-pty local fork | terminal.class.js L304 | Replace with Termux `TerminalSession` (forks local shell inside own app process; no `sharedUserId` hack needed) |
| B2 | xterm.js WebGL terminal | terminal.class.js L6–10, FitAddon etc. | Replace with `com.termux.view.TerminalView` renderer |
| B3 | Local WS + ipcMain/ipcRenderer channels | ui.html CSP, terminal_channel pattern | Replace with in-process binder/serializable IPC (Kotlin) or bundled WebView bridge if HTML UI is kept |
| B4 | `@electron/remote` in renderer (_renderer.js), netstat, updateChecker | grep sites | Remove; move app-API calls into Kotlin layer |
| B5 | `systeminformation` via cluster workers (`_multithread.js`) | min(cpus-1,7) workers | Implement Android /proc+ActivityManager/SystemClock monitoring service, single-threaded |
| B6 | Detailed FS/`fs` + `fs.readdir` search (filesystem.class, fuzzyFinder) → requires Storage Access Framework rewrite |
| B7 | netstat GeoIP (`geolite2-redist`+`maxmind`, external HTTPS to myexternalip.com) → requires Android Neko/ConnectivityManager and on-disk GeoIP DB; or REMOVE feature Phase-1 |
| B8 | Audio `howler` + assets | audiofx.class | Port to SoundPool/ExoPlayer, keep same WAV assets (license intact) |
| B9 | Keyboard layouts (JSON FS read) + `keyboard.class` 47 KB | keep as static JSON assets, rewritten Android input handling |

## 5. Interactive-Terminal Feasibility — VERDICT

Feasible and strong. Direct in-process use of Termux's `TerminalSession createTermuxSession()` (our own app,端 to be restructured so not dependent on the released termux app) gives a full interactive terminal WITHOUT needing RUN_COMMAND intents. The RUN_COMMAND external path is available for any future 3rd-party integrations. Blockers B1–B9 correspond to an estimated **substantial REWRITE of ~60% of eDEX-UI logic** with **REUSE of terminal/app assets** — see REUSE-MATRIX.

## 6. Licensing

- eDEX-UI: GPL-3.0 (LICENSE file at clone root). Porting yields derivative; keep GPL-3.0 and preserve attribution & copyright notices. [ASSUMED; verify final output]
- Termux: GPLv3 overall per repo; `terminal-view` and `terminal-emulator` artifact release licenses to be re-verified before shipping binaries (INVESTIGATE item).

## 7. Open Questions (need your approval before Phase 1 starts)

1. Architecture: **A) Native Kotlin** single-Activity + `TerminalView` + fragment panels (recommended) vs **B) Keep eDEX HTML/HTML-augmented UI in WebView** + Kotlin bridge. Recommendation A.
2. minSdk/targetSdk: propose 26+ (younger than Termux's own 21/28) or match 21? Propose `minSdk=26, targetSdk=34`.
3. Should we fork `terminal-emulator` + `terminal-view` sources into `cipher-mobile` as git submodules, or consume them as published gradle artifacts? Propose: **source inclusion** (portable, no upstream lock).
4. Which eDEX widget set enters Phase 1 first? Proposed starter: Terminal + CPU/RAM watchers + keyboard.
5. Licensing check point: verify `terminal-view` / `terminal-emulator` artifact licenses before public install-compat/bundling.

## 8. Phase 0 Verdict

GO — feasibility is positive. Architecture decision (Q1–Q3) unlocks Phase 1 scaffold. No Phase 1 implementation done until these questions are answered.

## 9. Decision Record (2026-10-19, user-approved)

All §7 questions answered and locked:

| # | Question | Decision |
|---|---|---|
| Q1 | Architecture | **A) Native Kotlin** single-Activity + `TerminalView` + fragment panels |
| Q2 | min/target SDK | **minSdk 21 / targetSdk 28** (Termux parity; compileSdk 36) |
| Q3 | Terminal stack sourcing | **Vendor Termux source** (`terminal-emulator` + `terminal-view`) into `cipher-mobile` — not submodules, not maven artifacts |
| Q4 | Phase 1 widgets | **Terminal + CPU/RAM watcher + keyboard** |
| Q5 | License check | **Performed immediately, results below** |

### 9.1 License check results (verified by reading upstream files)

- `terminal-view`, `terminal-emulator`: **Apache-2.0** — the repo-root `LICENSE.md` (third paragraph after the GPLv3 text) explicitly exempts these two modules as being under Apache 2.0. Neither module carries a `LICENSE` file or source-file headers; the fork carries the attribution obligation in `THIRD_PARTY_NOTICES.md`.
- `termux-shared`: MIT overall, **except** `src/main/java/com/termux/shared/termux/**` subpackage (GPLv3-only); also contains GPLv2-or-later + classpath-exception code under `.../file/filesystem/` and Apache-2.0 `shell/StreamGobbler.java`.
- **Consequence**: `termux-shared` is NOT vendored in Phase 1. `terminal-view` depends only on `terminal-emulator` + `androidx.annotation:1.9.0`, so the terminal stack stands alone.
- eDEX-UI derivative: GPL-3.0 carry-over stands as noted in §6.
