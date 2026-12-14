# Prototype 0.2.0 status

## Implemented in source
- Kotlin and Jetpack Compose Android application.
- Native C++ PTY backend built through Android NDK and CMake.
- PTY child process configured to launch Android's `/system/bin/sh -i` without root.
- JNI operations for session start, byte input/output, terminal resize, signal delivery, and close.
- Compose viewport estimates terminal rows and columns and forwards resize updates to the PTY.
- Kotlin session wrapper with error reporting and idempotent close.
- Compose screen connected to the PTY: background output reader, command input, send action, and Ctrl+C control.
- Per-session native I/O locking so a bounded output poll does not hold the global session registry lock.
- Opaque monotonic session handles to avoid stale calls accidentally targeting a reused file descriptor.
- Stateful UTF-8 decoding across PTY read boundaries.
- GitHub Actions workflow configured to install Android NDK and CMake.

## Verification
- The previous demo-only build passed in GitHub Actions (run 49294460277).
- Native-enabled GitHub Actions build passed for commit `f10b4ec707f30b82efb6503e86f682b3f9b272b7` (run 49298260155); a follow-up build for the UTF-8 decoder and later cleanup changes is still running.
- The PTY is connected in application source, but successful process startup and interactive behavior have not yet been verified on a physical Android device.
- Terminal output is currently displayed as decoded text. A full ANSI/VT terminal renderer, multi-session UI are not implemented yet.

## Security boundaries
- Shell is fixed to `/system/bin/sh`; no user-supplied executable path.
- Child process runs with the app's normal Android UID and SELinux restrictions.
- No root, `su`, privileged service, or extra network/storage permission is requested.
- Session output is held in a bounded in-memory UI buffer and is not persisted.

## Physical-device smoke test required
1. Install the debug APK on a non-rooted Android device.
2. Confirm the shell status changes to CONNECTED and the interactive prompt appears.
3. Run `echo ANIRUDH_PTY_OK`, `pwd`, and `id`; verify live output.
4. Run `sleep 20`, tap CTRL+C, and verify the foreground process is interrupted.
5. Send a Unicode string and verify it is not corrupted.
6. Close the app and confirm the shell process exits; reopen and verify a fresh session starts.
7. Repeat with rapid input and output to check for hangs or cross-session leakage.

## Known limitations
This is an early PTY-backed shell prototype, not yet a complete terminal emulator or production developer environment. ANSI/VT control sequences are not interpreted by a terminal renderer; multi-session management and full terminal cell/cursor rendering remain future work. PTY resize is wired to an estimated viewport grid but still needs device validation. Device-level tests are still mandatory.
