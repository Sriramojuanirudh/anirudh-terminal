# Permission minimization policy

**App:** ANIRUDH TERMINAL  
**Package:** `com.anirudh.terminal`

## Decision

The app will not request every Android permission. It will request only the minimum permission required for a specific user-visible feature, at the moment that feature is used, with a clear explanation. A permission is not justified merely because Android exposes it.

## Current baseline

The app manifest declares no Android system permissions and no INTERNET permission. Keep this baseline unless a reviewed feature genuinely requires a permission.

## Peripheral support

- Standard Bluetooth keyboards and mice normally work through Android's system input stack. Do not request Bluetooth permissions merely to accept their keystrokes or pointer input.
- USB OTG devices may be supported through Android USB Host APIs. Ask Android for access to the specific connected USB device only after the user chooses to use it. Do not request broad storage access.
- If a future feature actively scans for or connects to Bluetooth peripherals, request only the Android-version-appropriate Bluetooth permissions, at the point of use, and explain the purpose. Do not silently scan in the background.
- Device support depends on Android version, hardware, drivers and the peripheral. Do not promise universal compatibility.

## Other permission rules

- Files: prefer app-private storage. For user-selected import/export, use Android's Storage Access Framework picker rather than all-files access.
- Notifications: request only if the user enables optional learning reminders, and explain how to disable them.
- Microphone, camera, contacts, location, SMS, call logs, phone state, accessibility service, device administrator and root: not required for the current terminal and learning features; do not request them.
- Internet: keep absent until an explicitly requested network feature (such as opt-in encrypted backup) is designed, disclosed and security-reviewed.

## Release gate

For every new permission, document: the feature, exact Android permission/API, why a narrower alternative is insufficient, when the request appears, what happens if denied, and the privacy-policy/Data safety impact. Test both grant and denial paths. Never bypass Play Protect or pressure users to disable device security.
