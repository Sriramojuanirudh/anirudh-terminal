# ANIRUDH AUTOPILOT — in-app architecture

## Product goal
Provide an Android control center for managing the Anirudh Terminal development lifecycle: project health, prioritized work, verification evidence, approvals and release readiness.

## Current implementation boundary
The current in-app slice provides a local task checklist persisted in app-private SharedPreferences and an opt-in read-only public GitHub status panel. The GitHub panel requests open pull requests and the latest Actions run only after the user taps refresh. It stores no GitHub token and sends no profile, project or learning data. It does not invoke an AI model, edit source code, trigger workflows, create pull requests or run background development jobs.

The installed Android application cannot safely rewrite its own APK or compile/publish a replacement by itself. Source-code changes and Android builds must run in a separate trusted development environment.

## Target architecture
- Android UI: status, task queue, approvals, audit trail and release evidence.
- Agent coordinator: durable task state, scheduling, retries and cancellation.
- Model adapter: pluggable local model first; optional remote model only after explicit configuration.
- Tool gateway: narrow typed tools for GitHub read operations, branch-scoped edits, test execution and artifact retrieval.
- Isolated build runner: disposable workspace with least-privilege credentials and resource limits.
- Policy engine: classify read-only, reversible and consequential actions.
- Audit log: record task, inputs, tool calls, outputs, commit IDs and test evidence.

## Safety policy
1. Read-only inspection can run automatically within granted repository scope.
2. Code changes are restricted to a dedicated feature branch and must be reviewable.
3. Creating a draft pull request may be automated when enabled.
4. Merging, publishing, deleting data, changing permissions, spending money and accessing secrets require explicit user approval.
5. Never place GitHub tokens, signing keys, model credentials or other secrets in the APK, source repository or logs.
6. Never claim a build or physical-device test passed without recorded evidence.
7. The agent must not alter user profiles, learning records or terminal data as part of code maintenance.

## Delivery phases
- Phase 1: local control-center UI and clear capability boundaries.
- Phase 2: durable on-device task progress and opt-in public read-only GitHub monitoring (this PR).
- Phase 3: authenticated private-repository access only through a secure user-authorized OAuth/device flow or trusted backend; never embed tokens in the APK.
- Phase 4: durable task scheduling and project health reports.
- Phase 5: isolated build runner and branch-scoped code proposals.
- Phase 6: verification evidence, draft PRs and approval workflow.
- Phase 7: optional on-device inference after model licensing, size and device performance review.

## Free-first deployment
Keep the Android UI and core task model open-source and local-first. Use GitHub Actions only as a build/test runner where repository limits permit. A genuinely always-on coordinator requires an available host/runtime; an Android screen alone cannot guarantee background execution because Android may stop background work and no model/runtime is bundled yet.
