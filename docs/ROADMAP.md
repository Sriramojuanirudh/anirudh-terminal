# Engineering Roadmap

The goal is a reliable Google Play release. Each phase has an evidence-based exit gate.

## Phase 1 — Core terminal experience
- [x] Integrate the Apache-2.0 Termux terminal view and emulator.
- [x] Add local unprivileged Android shell.
- [x] Add pinch-to-zoom and persistent font-size controls in source.
- [ ] Verify shell startup, output, Unicode, clipboard, and resize on physical devices.
- [ ] Resolve the terminal library's non-SDK FileDescriptor reflection risk.

## Phase 2 — Mobile usability and reliability
- [ ] Verify keyboard resizing, IME behavior, portrait and landscape layouts.
- [ ] Add robust session recovery and explicit session close behavior.
- [ ] Add accessibility, tap-target, and contrast review.
- [ ] Add tests for zoom bounds, persistence, and lifecycle.

## Phase 3 — Security and compliance
- [ ] Review every runtime permission and exported component.
- [ ] Complete dependency inventory and license audit.
- [ ] Review terminal escape-sequence and clipboard safety.
- [ ] Publish a privacy policy and prepare Play Console Data safety and content-rating disclosures.

## Phase 4 — Release engineering
- [ ] Build reproducible release AAB with versioning.
- [ ] Configure Play App Signing using publisher-controlled credentials.
- [ ] Complete Play Console app setup, store listing, screenshots, and policy declarations.
- [ ] Complete internal/closed testing required by the Play Console account.
- [ ] Submit production access and app review.

## Deferred scope
Bundled Python, Node.js, Git, SSH, package management, multi-session workspaces, plugins, and AI features are deferred until the core shell is stable and secure. Do not advertise integrations until packaged and device-tested.
