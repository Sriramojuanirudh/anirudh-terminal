# Prototype 0.3.0 status

## Implemented in source
- Kotlin and Jetpack Compose Android application.
- Termux Apache-2.0 terminal-view and terminal-emulator 0.118.0 integration.
- Local unprivileged /system/bin/sh session.
- ANSI/VT rendering, scrollback, selection, clipboard, and IME support from the terminal engine.
- Persistent terminal font size with pinch-to-zoom and visible A− / A+ / reset controls.
- Terminal grid recalculation when the font size or viewport changes.
- Android 16 compileSdk and targetSdk configuration.
- CI builds a debug APK and an unsigned release AAB for validation.

## Verification status
- Previous Android CI build passed for commit 8af99f2645902739c21dcb6a9df4c0db57529203.
- Zoom changes in this revision require a successful CI build and physical-device verification.
- The PTY engine has not yet been conclusively verified on a physical Android device.
- The release AAB is unsigned and is not upload-ready for Play Console.

## Required device tests
1. Install the debug APK on a non-rooted Android device.
2. Confirm the selected ANIRUDH TERMINAL portrait is displayed by the launcher.
3. Pinch outward and inward; confirm terminal text visibly changes size.
4. Use A−, A+, and RESET; confirm the size persists after restart.
5. Run `printf 'ANIRUDH_TERMINAL_DEVICE_OK\\n'`, `pwd`, and `id`.
6. Run `sleep 20`, tap CTRL+C, and verify interruption.
7. Enter Unicode text and verify it is not corrupted.
8. Open the keyboard and confirm the terminal viewport resizes without hiding controls.
9. Rotate, background, and resume the app; verify session behavior.
10. Close the app and confirm the shell process exits safely.

## Release blockers
- Physical-device and Android 16 behavior verification.
- Resolve the upstream TerminalSession non-SDK FileDescriptor reflection risk.
- Complete dependency/license and security review.
- Publish a privacy policy and complete Play Console Data safety and content-rating declarations.
- Prepare publisher-controlled signing and Play App Signing.
- Create store listing assets and complete Play Console account/testing requirements.
