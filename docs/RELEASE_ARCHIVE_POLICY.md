# ANIRUDH TERMINAL Release Archive Policy

## Purpose

GitHub Actions artifacts are temporary CI outputs. They are not a multi-year archive. This workflow prepares version-labelled build candidates and SHA-256 checksums, but deliberately does **not** publish a GitHub Release.

## Current release-candidate workflow

1. Open **Actions → Prepare Release Archive → Run workflow**.
2. Run it from the intended, reviewed branch and enter the exact app version tag, such as `v0.2.0`.
3. The workflow verifies that the tag matches `versionName` in `app/build.gradle.kts`.
4. It runs the privacy baseline and unit tests, then builds a debug APK and an unsigned release AAB.
5. It uploads both files with build metadata and SHA-256 checksums. The temporary Actions artifact is retained for 90 days.

## Important limitations

- The APK produced here is a **debug APK**, not a production-signed release APK.
- The AAB is **unsigned**. It is not ready for Google Play Console upload.
- A successful CI run does not replace physical-device testing, release signing, Play policy review, or user approval.
- Do not place signing keys, passwords, API keys, or private credentials in the repository or APK.
- Never reuse a debug APK as the permanent public release.

## Multi-year archive procedure

After a version is approved and a production-signed APK/AAB has been created through the publisher-controlled signing process:

1. Create a Git tag for the approved source commit.
2. Create a GitHub Release for that tag.
3. Attach only the approved, signed release APK/AAB, release notes, and SHA-256 checksum file.
4. Verify the downloaded assets and checksums.
5. Keep an independent offline backup of the signed assets and signing-key recovery material in a secure location.

GitHub Release assets are the recommended versioned public archive instead of Actions artifacts. They do not use the Actions artifact expiration setting, but no hosted service should be treated as the only backup. Repository deletion, account access loss, policy enforcement, or platform changes can still affect availability.

## Publication gate

This workflow has no `contents: write` permission and does not create tags, releases, or public downloads. Publishing remains a separate, explicit human approval step.
