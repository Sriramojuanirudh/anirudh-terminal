# Engineering Roadmap

This roadmap is a sequence of gates, not a promise of unattended completion dates.

## Phase 0 — Foundation
- [x] Create standalone repository.
- [x] Add initial product specification.
- [x] Document proposed architecture and platform constraints.
- [ ] Add security and contribution guidance.
- [ ] Verify dependency and license candidates.

## Phase 1 — Feasibility prototype
- [ ] Select and license-review terminal emulator candidate.
- [ ] Build minimal Android app shell.
- [ ] Prove process/PTY input-output on a physical Android device.
- [ ] Validate Unicode, ANSI output, resize, cancellation, and lifecycle.
- [ ] Record supported Android versions and limitations.

**Exit gate:** A reproducible prototype runs a real interactive shell session on a physical device.

## Phase 2 — MVP terminal
- [ ] Session manager and terminal UI.
- [ ] Keyboard toolbar, copy/paste, history, and scrollback.
- [ ] File browser with scoped access.
- [ ] Themes, accessibility, and settings.
- [ ] Automated unit and instrumentation tests.

**Exit gate:** Core acceptance criteria in PRODUCT_SPEC.md pass.

## Phase 3 — Developer tools
- [ ] Git integration.
- [ ] Python runtime strategy.
- [ ] Node.js runtime strategy.
- [ ] SSH integration.
- [ ] Per-tool installation and compatibility checks.

**Exit gate:** Each advertised integration has reproducible installation and device test evidence.

## Phase 4 — Reliability and security
- [ ] Lifecycle and low-memory tests.
- [ ] Permission and storage review.
- [ ] Dependency/license audit.
- [ ] Fuzz and malformed terminal-sequence tests.
- [ ] Performance and battery profiling.

## Phase 5 — Optional advanced features
- [ ] Optional diagnostics and AI explanations.
- [ ] Plugin API and capability model.
- [ ] Remote development enhancements.
- [ ] Split panes and advanced workspace layouts.

## Phase 6 — Release
- [ ] Reproducible release build.
- [ ] Physical-device test matrix.
- [ ] Privacy policy and store disclosures if required.
- [ ] Signing and release process controlled by publisher.
- [ ] User acceptance testing and release notes.

## Risk register

| Risk | Impact | Mitigation |
|---|---|---|
| PTY/process restrictions | Core terminal may not work as expected | Prototype before UI expansion |
| Terminal emulator license incompatibility | Legal/release blocker | Review license and notices before integration |
| Runtime size and ABI differences | Installation and compatibility failures | Test supported ABIs and minimize bundled tools |
| Android background limits | Long-running sessions may be interrupted | Define lifecycle behavior and foreground-service policy only where justified |
| Scope expansion | Delayed usable MVP | Protect MVP scope; defer plugins and AI |
