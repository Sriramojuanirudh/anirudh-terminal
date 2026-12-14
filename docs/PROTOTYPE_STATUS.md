# Prototype 0.1.0 status

## Implemented in source
- Android application module using Kotlin and Jetpack Compose.
- Dark terminal-inspired interface with session status labels.
- Scrollable command/output history and command input.
- Safe demo interpreter for help, clear, pwd, ls, whoami, uname, date, echo and history.
- GitHub Actions workflow intended to build and upload a debug APK.

## Explicit limitations
This is a UI and interaction prototype, not yet a real terminal emulator. It does not spawn processes, provide a PTY, run Bash/Zsh, or execute arbitrary commands. Filesystem and environment responses are sample data. No network, storage, or shell permissions are requested.

## Verification
Source files have been committed to GitHub. A successful Android build has not yet been observed. The GitHub Actions workflow must complete before this prototype can be called build-verified. The APK must then be installed and tested on a physical Android device.

## Next engineering milestone
Replace the demo interpreter with a reviewed PTY-backed execution layer, preserving process lifecycle management, terminal escape-sequence handling, and Android security boundaries.
