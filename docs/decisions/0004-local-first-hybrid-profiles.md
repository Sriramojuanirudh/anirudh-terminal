# Decision 0004: Local-first profiles and encrypted recovery

**Status:** Accepted architecture; implementation is staged.  
**Date:** 18 December 2026.

## Decision

ANIRUDH TERMINAL uses a local-first hybrid model.

1. The Android app is the primary data owner. Profiles and learning data live in app-private internal storage.
2. The local profile registry is encrypted with AES-256-GCM. Its non-exportable key is held by Android Keystore.
3. The app does not request access to contacts, messages, photos, files belonging to other apps, or device-wide private data for profile and learning features.
4. Remote backup is optional and must be explicitly enabled by the user. Terminal output, command history, scripts, secrets and arbitrary files are excluded by default.
5. Backup payloads must be encrypted on-device before upload. The server must never receive the plaintext backup encryption key.
6. Recovery across uninstall/reinstall requires a portable recovery mechanism independent of Android Keystore, such as a user-held recovery key or a separately authenticated recovery provider. A username alone is not an authentication secret.
7. Username uniqueness across devices requires a server-side reservation service. Until configured, the app can detect duplicates only among profiles on the same device and must say so clearly.

## Why local and cloud keys are separate

Android Keystore keys are designed to remain on the device and are not exportable. They are suitable for protecting local profile data, but cannot by themselves decrypt a backup after the app is uninstalled and installed on another device. A separate portable recovery key must be designed and tested before cloud backup is enabled.

## Rollout stages

- Stage 1: local profile creation, encrypted local profile registry, local automatic sign-in, per-profile learning progress.
- Stage 2: username reservation endpoint and opt-in encrypted backup/restore. Requires a configured backend, published privacy disclosures, threat review and integration tests.
- Stage 3: encrypted backup lifecycle, conflict resolution, export/delete controls and recovery drills.

## Explicit non-goals

- No silent cloud sync.
- No collection of other apps' private data.
- No server-side plaintext learning history.
- No claim of global username uniqueness before the reservation service is deployed.
- No claim of reinstall recovery before backup and recovery have passed end-to-end tests.
