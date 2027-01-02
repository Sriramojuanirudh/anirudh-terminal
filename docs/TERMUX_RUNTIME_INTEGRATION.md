# Termux Runtime Integration

**Status:** Architecture foundation only  
**Runtime trust level:** Trusted external app, not an isolated sandbox

## Provider readiness

The optional Termux provider reports these distinct states:

- Not installed.
- Installed but RUN_COMMAND permission is missing.
- Permission granted, but the user has not confirmed the Termux external-app setting.
- Ready to present a command for per-invocation review.

The installed version is reported for diagnostics only. Package presence and version reporting do not prove ABI, executable or API compatibility. Compatibility must be verified on supported devices before enabling execution.

## Command boundary

- Use the official `com.termux.RUN_COMMAND` intent with an explicit package.
- Pass an absolute executable path and a separate argument array.
- Require a visible command preview and a fresh approval for each invocation.
- Do not create shell command strings from project/user input.
- Never change Termux settings or grant permissions automatically.
- Commands execute as Termux, with Termux's app identity and access to its own files/packages. This is not a sandbox for untrusted build scripts.

The current adapter only inspects readiness and constructs an approved intent. It does not launch commands or collect results yet.

## Project folder and synchronization

- The user selects a folder through Android's Storage Access Framework.
- Persist only the explicit read/write tree grant returned by the picker.
- Treat the content URI as an opaque capability. Do not guess a filesystem path from it.
- Use a three-way SHA-256 manifest: last-synced base, app workspace and Termux folder.
- Detect concurrent modifications and delete/edit conflicts. Never silently overwrite either copy.
- Enforce file-count, per-file and total-size limits. Actual transfer must stream data and recheck hashes before commit.

The current implementation validates grants and computes sync decisions. It does not copy, delete or overwrite files yet.

## Remaining acceptance tests

1. Install and detect supported Termux distributions on real Android devices.
2. Verify permission denial, external-app setting disabled, and app-upgrade behavior.
3. Confirm the Termux DocumentsProvider exposes the selected home subfolder and supports persisted read/write grants.
4. Test large files, binary files, dotfiles, Unicode paths, interrupted copies and storage exhaustion.
5. Verify conflict handling for simultaneous edits and deletions.
6. Add PendingIntent result handling, bounded output, process-death handling and honest cancellation semantics.
7. Test the exact RUN_COMMAND API on supported Termux versions before exposing command execution in the UI.

Until these checks pass, the provider remains unavailable for real project execution.
