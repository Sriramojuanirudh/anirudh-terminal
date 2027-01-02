# Privacy and data handling baseline

**App:** ANIRUDH TERMINAL  
**Package:** \`com.anirudh.terminal\`  
**Publisher:** Sriramoju Anirudh  
**Version covered:** 0.2.0 development build  
**Last reviewed:** 2 January 2027

This document describes the behavior visible in the repository's current integration branch. It is a technical disclosure, not a completed independent security audit or the final Google Play privacy policy.

## Permissions and network access

The source Android manifest declares:

- \`android.permission.INTERNET\`: used by the scheduled quality monitor to read public GitHub Actions workflow metadata over HTTPS from \`api.github.com\`.
- \`android.permission.POST_NOTIFICATIONS\`: used for learning-achievement and quality-update notifications. Android 13 and later also requires runtime notification permission.

The quality monitor checks the latest completed public runs for the repository's Android CI and Android shell-validation workflows. It does not embed a GitHub token, and it does not send profile IDs, usernames, learning progress, terminal commands or project files. It stores the last-notified workflow run IDs locally and notifies only when a newer completed result is found. WorkManager requires a connected network for this check and Android may defer it because of battery or background-execution policies.

The app does not request location, contacts, SMS, camera or microphone permissions in its source manifest. The backup folder is selected by the user through Android's Storage Access Framework; the app does not request broad shared-storage access.

## Data stored on the device

- The local profile registry is encrypted with AES-256-GCM. Its non-exportable key is held by Android Keystore. The active profile identifier is stored separately in app-private preferences.
- Profile setup asks for a username only. Username uniqueness is checked only against profiles stored on the same device; global username reservation is not implemented.
- Learning completion, assessment attempts, review times, practice progress and earned stage badges are stored in app-private SharedPreferences. These learning preference files are not encrypted with the profile-registry AES key; Android's app sandbox restricts access to the app's private data.
- Terminal display preferences and the selected backup-folder reference are stored in app-private preferences.
- The terminal's home/workspace is inside the app's private files directory.
- Android automatic app backup is disabled with \`android:allowBackup="false"\`.

An existing local profile is loaded automatically while the app remains installed. Uninstalling the app removes app-private data and Android Keystore keys. The encrypted profile registry and Keystore keys are not included in portable backups, so the profile registry itself cannot currently be recovered by importing a backup onto another installation.

## Terminal and clipboard behavior

The app starts Android's \`/system/bin/sh\` as an unprivileged process under the app's Android UID. It does not request root access. The terminal is not a full desktop Linux distribution and does not provide native Windows PowerShell, CMD or macOS Zsh runtimes.

Commands and terminal output are processed locally by the app. Because the app has the Internet permission for its quality monitor, a command or program that the user deliberately runs may also use network capabilities available to the app process. Do not run untrusted commands or scripts.

Clipboard content is read only when the user invokes the terminal paste operation. Terminal copy writes selected text to the system clipboard.

## Portable backups

The user can choose a destination folder through Android's Storage Access Framework and explicitly create a local ZIP backup. The current backup writer includes project files, selected terminal configuration files and learning progress/achievement preference files. It intentionally excludes command history, the encrypted profile registry and Android Keystore keys.

Portable ZIP backups are **not encrypted**. Anyone who can access the chosen backup file may be able to read its contents. Project files and shell configuration can contain tokens, passwords or other secrets, so review the archive before sharing or moving it to a third-party service. The app does not automatically upload the archive to a cloud service.

The current integration branch supports backup creation. Archive verification and private restore staging are under development; they do not yet restore or overwrite live app data. Do not treat staging as a completed restore feature.

## Third-party components and telemetry

The repository does not intentionally include analytics, advertising, crash-reporting or third-party account SDKs. The app uses AndroidX/Jetpack Compose, WorkManager and the Termux terminal-view/terminal-emulator libraries. Their behavior and licenses must be reviewed again against the exact release dependency graph.

No learner profile, assessment history or project content is intentionally transmitted by the scheduled quality monitor. Android, the device manufacturer, keyboard/IME and other installed apps have their own data practices. A user can also run a command that deliberately reads or transmits data accessible to the app process.

## Important limits and release requirements

This is not a completed independent security audit and is not, by itself, the final Google Play privacy policy.

Before public release:

1. Re-audit the exact release source and merged manifest, including permissions added by dependencies.
2. Review direct and transitive dependencies, their licenses and runtime behavior.
3. Verify the release APK/AAB contains no unexpected permissions, endpoints, telemetry or embedded credentials.
4. Test profile encryption, learning-data isolation, backup contents, restore rollback and clipboard behavior.
5. Publish a public privacy policy with a monitored publisher contact address and a clear effective date.
6. Complete Google Play Data safety and other required disclosures truthfully.

Do not publish this file as the final store privacy policy until those release requirements are completed and a monitored contact address is supplied.
