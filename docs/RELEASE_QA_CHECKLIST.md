# ANIRUDH TERMINAL Release QA Gate

Every installable test APK must be produced from `integration/unified-testing` after the feature set for that build is frozen.

## Required automated gates
- [ ] Android CI succeeds on the exact commit used for the APK.
- [ ] Privacy baseline check succeeds.
- [ ] Kotlin unit tests succeed.
- [ ] Debug APK and unsigned release bundle build successfully.
- [ ] Android emulator instrumentation / shell validation succeeds.
- [ ] Artifact is downloaded from that exact successful workflow run and its SHA-256 is recorded.

## Feature-specific regression matrix
- [ ] Terminal: launch, command input/output, session visibility, lifecycle recovery.
- [ ] Learning: module navigation, assessment scoring, review scheduling, badge persistence and export.
- [ ] Projects: create/read/update/delete, file handling, backup/export, profile isolation.
- [ ] Network Lab: offline simulation and optional connectivity check.
- [ ] Autopilot: task persistence, refresh behavior, explicit limitations; no claim of autonomous code edits.
- [ ] Enterprise Studio: workspace CRUD, module configuration, records, workflow approvals, engine configuration and local adapters.
- [ ] Interface Studio: ZIP import, malformed archive rejection, path traversal/collision rejection, hash verification, activation and rollback.
- [ ] Navigation/performance: tab switching, first-open and repeated-open behavior, process recreation.
- [ ] Security/privacy: no embedded secrets, no archive code execution, no unintended network access, app data preserved.

## Device acceptance
- [ ] Install over the existing app only if signing certificate compatibility is verified.
- [ ] Do not uninstall or clear app data as a test shortcut.
- [ ] Verify on the owner's physical Android device; emulator success is not a substitute.
- [ ] Capture screenshots/logs for any regression and block release until fixed.

## Reporting rule
For every APK, report the exact commit, included feature groups, successful checks, pending checks, APK size and SHA-256. Never describe a feature as working when only its UI exists. Mark incomplete features explicitly.
