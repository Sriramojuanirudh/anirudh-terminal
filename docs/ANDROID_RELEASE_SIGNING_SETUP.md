# Permanent Android release signing setup

This document is the operator checklist for the first permanent ANIRUDH TERMINAL release.

## Important: protect the signing identity

Android only accepts an in-place update when the new APK has the same application ID and a compatible signing certificate as the installed app. This app uses \`com.anirudh.terminal\`.

- Never uninstall the current app or clear its data to troubleshoot an update.
- Before installing the first permanently signed release, export the current installed APK and compare its signing certificate with the planned release key.
- If the certificate differs, Android will reject the update. Plan and verify a complete in-app data export/import migration before replacing the installation.
- Keep at least two encrypted offline backups of the release keystore, stored separately. If the key is lost, future APKs cannot be signed as the same app.
- Never send the keystore, passwords, or base64 keystore content in chat, email, an issue, or a pull-request comment. Do not commit them to Git.

## 1. Create the release keystore locally

Use a trusted device with a JDK and the \`keytool\` utility. Do not generate the production key on a shared or public computer.

Run:

\`\`\`bash
keytool -genkeypair -v \\
  -keystore anirudh-terminal-release.jks \\
  -alias anirudh-terminal \\
  -keyalg RSA -keysize 4096 -validity 10000
\`\`\`

Choose strong, unique passwords when prompted. Record the alias and passwords in a reputable password manager. The keystore validity is approximately 27 years.

Inspect the certificate:

\`\`\`bash
keytool -list -v -keystore anirudh-terminal-release.jks -alias anirudh-terminal
\`\`\`

Record the SHA-256 certificate fingerprint. It is public identification data, not the private key. Compare it with the currently installed app's certificate before using the key for an update.

## 2. Back up the key

Make two encrypted offline copies of \`anirudh-terminal-release.jks\` on separate storage devices. Verify that each copy can be read with \`keytool -list\`. Keep the password separately from the keystore files.

Do not upload the raw keystore to this repository or attach it to a GitHub Release.

## 3. Add protected repository secrets

Base64-encode the keystore locally without adding line breaks. On GNU/Linux or Termux with coreutils:

\`\`\`bash
base64 -w 0 anirudh-terminal-release.jks > anirudh-terminal-release.jks.base64
\`\`\`

On macOS:

\`\`\`bash
base64 < anirudh-terminal-release.jks | tr -d '\\n' > anirudh-terminal-release.jks.base64
\`\`\`

In the repository's Actions secrets settings, create these five secrets:

| Secret name | Value |
|---|---|
| \`ANDROID_KEYSTORE_BASE64\` | Entire contents of the generated \`.base64\` file |
| \`ANDROID_KEYSTORE_PASSWORD\` | Keystore password |
| \`ANDROID_KEY_ALIAS\` | \`anirudh-terminal\` |
| \`ANDROID_KEY_PASSWORD\` | Private-key password |

Delete the temporary \`.base64\` file after the secrets are saved. Never paste secret values into a chat or commit.

## 4. First-release safety gate

Before creating a version tag:

1. Confirm the current app's signing certificate and compare it with the new keystore fingerprint.
2. Confirm a tested backup and restore path for all app-private user data (profiles, learning progress, terminal settings/history, and projects).
3. Increment both \`versionCode\` and \`versionName\` for the release.
4. Confirm Android CI, shell validation, unit tests, privacy checks, and physical-device install/upgrade tests pass.
5. Only then create a matching tag such as \`v0.3.0\`.

The release workflow publishes \`AnirudhTerminal.apk\`, \`AnirudhTerminal.aab\`, and checksums. The stable direct APK URL is:

\`https://github.com/SriramojuAnirudh/anirudh-terminal/releases/latest/download/AnirudhTerminal.apk\`

The URL becomes usable only after the first successful signed GitHub Release. Android will still ask the user to confirm installation.

## 5. Release checklist after every version

- Keep the same keystore, alias, and passwords.
- Increase \`versionCode\`; never reuse a released version code.
- Verify the APK signature and compare its SHA-256 certificate fingerprint to the recorded fingerprint.
- Test an update over the previous signed version without uninstalling.
- Attach checksums and keep an independent release backup.
