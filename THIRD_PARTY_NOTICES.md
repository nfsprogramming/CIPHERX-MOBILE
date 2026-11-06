# Third-Party Notices

This project (CIPHER Mobile) embeds third-party code under the licenses below.

## 1. Termux `terminal-emulator` and `terminal-view` modules

- **Vendored paths:** `terminal-emulator/`, `terminal-view/`
- **Upstream:** https://github.com/termux/termux-app (commit `8629e632fcb95da272221be327db653fb24befe9`)
- **License:** Apache License 2.0

Per the upstream project's `LICENSE.md`, Termux publishes these two libraries under the
Apache License 2.0 (the GPLv3 branding exception in that document applies to the main
Termux application and the `com/termux/shared/**`[^termux-app] classes, **not** to
`terminal-emulator`/`terminal-view`, which remain Apache-2.0 and were copied without any
subrogated GPL license files or headers).

[^termux-app]: See §9.1 of the Phase 0 audit (`../audit/AUDIT.md`) for the license verification notes.

- `terminal-view/` relies on `terminal-emulator/` (`api project(":terminal-emulator")`).
- Vendored build files may have been adapted (SDK/NDK version pins, publishing-block removal).
  Vendored Java/JNI sources are unmodified.

```
Apache License, Version 2.0 — full text: https://www.apache.org/licenses/LICENSE-2.0.txt
```

## 2. What is intentionally NOT vendored

- `termux-shared/` (mixed MIT and GPLv3-only sources) — not used by Phase 1.
- The eDEX-UI web app (Electron/React, MIT) — reference clone only at `../upstream-edex-ui/`;
  the Kotlin reimplementation is derivative of its behavior and inherits GPL-3.0 per CIPHER
  Mobile's own license.
