# CIPHER Mobile — Implementation Plan (Phase 0 output)

Gate: do NOT begin implementation until AUDIT.md §7 open questions are answered.

## Phase 0 — Feasibility audit (this workstream) → status: COMPLETE pending user sign-off
- Deliverables: `audit/AUDIT.md`, `REUSE-MATRIX.md`, `DEPENDENCY-AUDIT.md`, `UI-INVENTORY.md`, `ANDROID-ARCHITECTURE.md`, `IMPLEMENTATION-PLAN.md`.
- Acceptance/criteria: source-verified facts, SHAs recorded, 6 files exist, no upstream modified (git status clean on both clones).

## Phase 1 — Android scaffold
- Tasks: create `cipher-mobile/app` module with Kotlin+Compose; vendor Termux modules; initial `CipherService` holding one `TerminalSession`; `TerminalView` displaying prompt.
- Acceptance criteria: (a) gradle assemble passes; (b) app launches into terminal; (c) typing and echoing works; (d) session survives background.
- Dependencies: NDK 29 installed; minSdk/targetSdk decided (Q2); module vendoring mode decided (Q3).

## Phase 2 — Shortcuts + on-screen keyboard
- Tasks: port `shortcuts.json` handling + keyboard layout engine (`keyboard.class.js`) semantics; on-screen HUD overlay keyboard.
- Acceptance criteria: Ctrl, Alt, Fn combos; 3 layouts switchable at runtime.

## Phase 3 — System panels
- Tasks: `SystemMonitor` (`/proc`-based CPU/RAM/net) + smoothie-style sparkline; geomap/network panel skeleton; toplist.
- Acceptance criteria: live update ≤1s; app doesn’t exceed 5% CPU idle; memory steady.

## Phase 4 — Filesystem + FuzzyFinder + Modal
- Tasks: file browser with SAF; fuzzy search; file icons via `file-icons.json`; standard modal system.
- Acceptance criteria: browse app + external dirs; fuzzy opens doc reader for PDFs.

## Phase 5 — Theming, media, SFX, doc reader
- Tasks: themes dir parity; audiofx; docReader via PdfRenderer; CPU-class globe POC (decision point).
- Acceptance criteria: themes load at runtime; PDFs render; SFX play once per event.

## Phase 6 — Advanced monitor/GeoIP/netstat, optional RUN_COMMAND API
- Tasks: netstat panel with IP mapping; external RUN_COMMAND intent integration if wanted.
- Acceptance criteria: netstat list visible; external intents gated with dangerous permission + `allow-external-apps`.

## Phase 7 — Hardening, performance, release pilot
- Tasks: reduce APK, minify, screenshots, manual smoke matrix on Android 13/14, battery optimization, crash-free baseline.
- Acceptance criteria: crash-free sessions 99%+ in pilot; APK ≤ 30 MB; no ANR from panel refresh.
