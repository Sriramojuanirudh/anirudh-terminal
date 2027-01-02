# ANIRUDH TERMINAL Engineering Playbook

**Status:** Active project policy  
**Platform baseline:** Android API 26+, Kotlin, Jetpack Compose, Java 17  
**Primary integration branch:** `integration/unified-testing`

This document defines the engineering order, safety boundaries, delivery rules and completion criteria. A feature is not complete because its screen exists or its code compiles.

## 1. Non-negotiable project rules

1. Keep `main` stable. Develop through focused branches and merge only into the integration branch after required checks pass.
2. One authoritative integration branch owns the combined application. Do not create parallel implementations of the same feature.
3. Keep pull requests small enough to review. Stack branches only when a real dependency requires it, and make the dependency explicit.
4. Never overwrite unrelated files or discard existing work. Inspect the current file and branch before editing.
5. Do not wait for unrelated CI runs before starting an independent task. Do not push conflicting edits to the same files while another task is being developed.
6. A cancelled stale workflow is not a passing test and is not automatically a code failure. Verify the latest commit's runs.
7. Never claim a test, emulator run, profiling session, APK build, merge or release succeeded unless its result is visible and tied to the exact commit.
8. Never use a build-only result as proof of feature correctness. Test the behavior and the affected regressions.
9. Prefer free, open-source, Android-compatible dependencies. Review licenses, maintenance health, binary size and offline behavior before adoption.
10. No secrets, signing keys, access tokens, private project content or user files in source control or logs.
11. Fail closed when a security guarantee is missing. Do not add an unsafe fallback merely to make a feature appear functional.
12. Preserve user data during upgrades, backups, restores and migrations. Destructive operations require preview, confirmation and recovery.

## 2. Implementation and integration order

| Order | Workstream | Exit criteria |
|---:|---|---|
| 1 | Integration hygiene | One source of truth, dependency map, no duplicate PR implementations |
| 2 | Runtime discovery | Found, missing and unverified runtimes are distinguished; no false compatibility claims |
| 3 | Isolated process | Android isolated UID verified on emulator and service protocol versioned |
| 4 | Scoped file broker | Only explicitly granted project files are available; traversal and symlink escapes rejected |
| 5 | Network broker | No direct sandbox networking; approved dependency access is mediated and logged |
| 6 | Runtime provisioning | Runtime versions, ABI, licensing, storage, updates and offline support verified |
| 7 | Execution engine | Exact approval, no shell interpolation, bounded resources/output, cancellation and exit status |
| 8 | Project Workspace UI | Review plan, approve, run, cancel, stream output and retrieve artifacts |
| 9 | Motion Output Studio | Renderer registry, validated input schema, preview lifecycle and recovery |
| 10 | Transactional backup/restore | Archive integrity, staged restore, atomic commit and rollback |
| 11 | Performance and reliability | Baselines, profiling, regression tests and device coverage |
| 12 | Release readiness | Signed reproducible APK, compatibility verification, privacy review and rollback plan |

Independent work can proceed in parallel only when it does not edit the same files or violate the dependency order.

## 3. Execution security architecture

### Trust boundaries

- The normal app process owns the UI, project metadata, approvals and policy decisions.
- The isolated service runs under Android's isolated UID. It receives no app permissions.
- The isolated service exposes a narrow, versioned IPC protocol. It must not accept arbitrary shell strings or generic command payloads.
- Project content is untrusted. Build scripts, npm scripts, test code, compiler plugins and downloaded dependencies may execute arbitrary code.
- The isolated service must not receive broad app-private paths or directory access.

### File access

- Use narrowly scoped file handles or a brokered virtual workspace.
- Grant only the selected project's required files and output locations.
- Reject canonical-path escapes, symlink escapes, absolute paths and unexpected file types.
- Stage mutable output and validate it before copying it back to the app workspace.
- Never assume that an isolated process can access app-private paths merely because it is declared in the same APK.

### Network access

- Default to no network access from the isolated process.
- Dependency downloads must go through a separate broker with explicit user approval, host policy, TLS verification, size limits, integrity checks and audit metadata.
- Do not expose the parent app's general network socket or credentials to project code.
- Distinguish dependency resolution from arbitrary project-script network access. They are separate permissions.

### Process execution

- Execute a validated executable with a distinct argument vector. Never concatenate untrusted input into a shell command.
- Approval must bind to the exact project, executable identity, arguments, working directory and network policy.
- Enforce time, output, concurrency, storage and CPU/memory budgets where the platform/backend permits.
- Cancellation must terminate the complete child-process tree, not merely stop UI observation.
- Return explicit states: queued, starting, running, cancelling, succeeded, failed, timed out, rejected and unavailable.
- Do not enable execution until process, filesystem and network isolation guarantees are all verified.

## 4. Runtime policy

- PATH discovery is evidence of a candidate file, not proof that a runtime works.
- Report runtime states separately: missing, discovered-unverified, incompatible, verified and available-to-sandbox.
- Verify architecture, ABI, executable format, version, runtime dependencies and licence before marking a runtime usable.
- Do not assume the terminal-view library supplies Java, Gradle, Node.js, Python or a package manager.
- Runtime installation must be user-approved, version-pinned, integrity-checked, storage-aware and reversible.
- Do not silently install packages or trigger network downloads.


### Optional Termux trusted runtime

- Termux is an optional trusted runtime provider, not the isolated execution backend.
- The app may discover the official Termux package and its installed version, but must not claim compatibility from package presence alone.
- Require the Termux RUN_COMMAND permission and an explicit user confirmation that Termux external-app access is enabled. Never change Termux's private settings automatically.
- Show the exact executable path, argument vector and working directory for every command. Require a fresh approval for each invocation.
- Launch only through the documented RUN_COMMAND interface. Do not concatenate user/project input into a shell string.
- Clearly warn that Termux commands run with Termux's own app identity and can access Termux's files and packages. This is trusted execution, not a sandbox for untrusted project code.
- Use Android's Storage Access Framework for the user-selected Termux project folder. Keep the persisted content URI as an opaque capability; never guess or synthesize a Termux filesystem path from it.
- Use a three-way content-hash manifest for app/Termux synchronization. Detect concurrent edits and deletion/edit conflicts. Never silently overwrite either side.
- Enforce file-count, per-file and total-size limits; stream file contents rather than loading whole projects into memory.
- Termux RUN_COMMAND result delivery is bounded and is not a live terminal stream. The UI must disclose output truncation and distinguish command completion from an incomplete/missing callback.
- The provider adapter and sync policy are foundations only until SAF interoperability, result callbacks, cancellation behavior and real-device compatibility are tested.

## 5. UI, performance and storage rules

- Keep filesystem scans, parsing, archive work and build operations off the main thread.
- Keep navigation caches bounded and adaptive to device memory.
- Bound terminal output, preview payloads, logs, caches and file reads.
- Use stable state ownership and avoid rebuilding inactive workspaces unnecessarily.
- Measure cold start, first frame, tab-switch latency, terminal input/output latency, memory PSS, storage use and battery impact on named reference devices.
- Record baseline and p50/p95 measurements before claiming a speed improvement.
- Avoid arbitrary performance optimizations without profiling evidence.
- Preserve offline core functionality. Clearly label features that require downloads or connectivity.

## 6. Motion Output Studio and renderers

- Use a registry of typed renderers rather than a monolithic conditional screen.
- Validate every preview document against a versioned schema and strict payload-size limits.
- Keep rendering separate from source execution. Never evaluate arbitrary JavaScript or HTML in the app's privileged context.
- Prefer native/offline renderers for charts, diagrams and common animations.
- If a WebView renderer is required, disable file/content access and unnecessary bridges, use a restrictive content security policy and isolate untrusted content.
- Renderer failure must be contained to the preview and must not crash the project workspace.

## 7. Backup and restore rules

- Build archives in a temporary staging location.
- Verify manifest, entry paths, checksums, size limits and archive integrity before restore.
- Reject path traversal, duplicate normalized paths, symlinks and decompression bombs.
- Restore into a staging directory first.
- Commit using an atomic swap where supported; retain a rollback copy until post-restore verification succeeds.
- Never overwrite the only good copy before verification.

## 8. Quality gates

### Every pull request
- Code review of changed files and dependency impact.
- Unit tests for new logic and boundary cases.
- Android compilation and static/privacy checks.
- No new secrets, unsafe permissions or unbounded resource paths.
- CI results checked against the exact latest head commit.

### Integration checkpoints
- Emulator instrumentation tests for Android lifecycle, Binder/IPC, storage and UI behavior.
- Regression tests for all touched workspaces and terminal flows.
- Failure injection for cancellation, process death, low storage, malformed input and interrupted restore.
- Performance measurements against the recorded baseline.
- Dependency/license and APK size review.

### Release gate
- All required CI and emulator checks pass on the exact release commit.
- Signed APK uses the approved signing identity; private signing material never enters the repository.
- Verify package ID, version code, minimum SDK, ABI splits, permissions, install/update behavior and signature compatibility.
- Test upgrade from the previous supported release and preserve user data.
- Clearly distinguish temporary debug APKs from permanent signed releases.
- Publish only an artifact whose checksum and source commit are recorded.

## 9. Definition of done

A feature is complete only when all applicable items are true:

- [ ] User-visible behavior is connected to real implementation, not a placeholder.
- [ ] Architecture and security decisions are documented.
- [ ] Positive, negative, boundary and regression tests exist.
- [ ] Loading, empty, error, cancellation and recovery states are handled.
- [ ] Performance and storage impact are measured or explicitly marked unmeasured.
- [ ] Accessibility and small-screen behavior are checked.
- [ ] Privacy and permission impact are reviewed.
- [ ] CI and emulator results pass on the exact commit.
- [ ] Documentation and release notes match actual behavior.

**Current execution status:** The planner and fail-closed execution coordinator are foundations. The isolated service handshake is a proof of process separation only. Command execution, project file brokering, controlled dependency networking and runtime provisioning remain disabled until independently implemented and verified.
