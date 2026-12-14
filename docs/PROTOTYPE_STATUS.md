# Prototype 0.1.0 status

## Implemented in source
- Android application module using Kotlin and Jetpack Compose.
- Dark terminal-inspired interface with session status labels.
- Scrollable command/output history and command input.
- Safe demo interpreter for help, clear, pwd, ls, whoami, uname, date, echo and history.
- GitHub Actions workflow to build and upload a debug APK.
- Accepted architecture decision for the next milestone: native PTY-backed local shell in [ADR-0001](decisions/0001-local-pty-backend.md).

## Verification
- A previous GitHub Actions debug build completed successfully (run 49294460277).
- That build verifies the demo application only. It does not verify native PTY execution or a production terminal emulator.
- Physical-device installation and interaction tests remain outstanding.

## Explicit limitations
This is a UI and interaction prototype, not yet a real terminal emulator. It does not spawn operating-system processes, provide a PTY, run Bash/Zsh, or execute arbitrary commands. Filesystem and environment responses are sample data. No network, storage, or shell permissions are requested.

## Next engineering milestone
Implement the reviewed PTY-backed `/system/bin/sh` execution layer, then validate interactive input/output, Ctrl-C, resize, Unicode/ANSI byte transport, and reliable process cleanup on a non-rooted Android device.
