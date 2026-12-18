# Privacy and data handling baseline

**App:** ANIRUDH TERMINAL  
**Package:** `com.anirudh.terminal`  
**Publisher:** Sriramoju Anirudh  
**Version covered:** 0.2.0 development baseline (profile foundation in progress)  
**Last reviewed:** 16 December 2026

## Current behavior verified in the repository

- The app starts Android's `/system/bin/sh` as an unprivileged process under the app's Android UID. It does not request root access.
- The source Android manifest declares no Android system permissions, including `INTERNET`. The merged manifest includes the app-scoped `com.anirudh.terminal.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` custom permission, restricted to `signature` protection, to guard non-exported dynamic broadcast receivers. This is not an internet, location, contacts, or storage permission.
- Android app backup is disabled with `android:allowBackup="false"`.
- No analytics, advertising, account, or telemetry SDK is intentionally included in the declared app dependencies.
- The app stores the terminal font-size preference and per-profile learning progress in app-private SharedPreferences.\n- The local profile registry is encrypted with AES-256-GCM; its non-exportable key is held by Android Keystore. The active profile identifier is stored separately in app-private preferences.\n- Profile setup asks for a username only. Username uniqueness is currently checked only against profiles stored on the same device; global username reservation is not implemented.\n- An existing local profile is loaded automatically on subsequent launches while the app remains installed.
- The shell's HOME directory is the app's private files directory.
- Clipboard content is read only when the user invokes the terminal paste operation; terminal copy writes selected text to the system clipboard.
- Shell commands and terminal output are not intentionally uploaded by app code.

## Important limits

This is a technical repository disclosure, not a completed independent security audit and not, by itself, the final Google Play privacy policy. Android, the device manufacturer, keyboard/IME, and other apps have their own data practices. A user can also run shell commands that deliberately access or transmit data using capabilities available to the app process. Never run untrusted commands.

The app's current lack of the `INTERNET` permission prevents ordinary network access by this app process. Optional cloud backup, cross-device username reservation and reinstall recovery are NOT implemented yet. Local profile data cannot currently be restored after uninstalling because Android removes app-private data and the local Keystore key. The hybrid design requires a separate portable recovery mechanism and an explicitly enabled encrypted backup service before those capabilities can be claimed. Any future feature that needs networking, additional permissions, analytics, crash reporting, or external services must receive an explicit privacy review before implementation and must update this document and the Play Console Data safety answers.\n\nThe app must access its own profile and learning data to display the profile and save progress. The privacy boundary is that it does not request access to unrelated personal data held by other apps or use profile setup as permission to inspect the device.

## Release requirements

Before public release:

1. Re-audit the exact release source and merged manifest.
2. Review direct and transitive dependencies and their behavior.
3. Verify the release APK/AAB does not declare unexpected permissions.
4. Test that commands, preferences, and clipboard operations behave as documented.
5. Publish a public privacy policy with a monitored publisher contact address and a clear effective date.
6. Complete Google Play Data safety and other required disclosures truthfully.

Do not publish this file as the final store privacy policy until the release requirements above are completed and a monitored contact address is supplied.
