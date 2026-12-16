# ANIRUDH TERMINAL

**One Terminal. Every Developer. Infinite Possibilities.**

An Android-first developer terminal by **Sriramoju Anirudh**.

## Current development status

The app integrates the Apache-2.0 Termux terminal-view and terminal-emulator libraries and launches Android's unprivileged `/system/bin/sh`. It includes terminal rendering, interactive input, scrollback, clipboard support, keyboard shortcuts, and adjustable font size.

This is a development build, not yet a production release. Physical-device testing and Play Console release preparation remain required.

## Current features
- Android-first Kotlin and Jetpack Compose interface.
- Local shell under the app's normal Android UID; no root access.
- Terminal font zoom by pinch gesture and A− / A+ controls.
- Persistent font-size preference.
- Terminal resizing when font size or available viewport changes.
- Terminal keyboard shortcuts, copy/paste, and scrollback.

## Platform
- Minimum Android API: 26.
- Compile SDK / target SDK: 36.
- Application ID: `com.anirudh.terminal`.

## Build validation
GitHub Actions builds a debug APK and an unsigned release Android App Bundle. The unsigned AAB is for build validation only; it must be signed through the publisher-controlled Play App Signing workflow before Play Console upload.

CI also runs a privacy guard that checks source and merged manifests for declared permissions, verifies backup is disabled and cleartext traffic is not enabled, and scans runtime dependencies for selected analytics/advertising/crash-reporting SDKs. This is a guardrail, not a complete security audit.

## Security and privacy
The shell is fixed to `/system/bin/sh`, runs without root, and uses the app sandbox. No telemetry or shell-history upload is implemented in the current code. See [docs/PRIVACY.md](docs/PRIVACY.md) for the technical data-handling baseline and release requirements, and [docs/SECURITY.md](docs/SECURITY.md) for the security checklist.

## Publisher
**Sriramoju Anirudh**

## Third-party notices
See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [LICENSES/Apache-2.0.txt](LICENSES/Apache-2.0.txt).
