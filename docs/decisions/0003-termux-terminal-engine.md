# ADR-0003: Adopt a maintained Android terminal engine

- **Status:** Accepted; production compatibility verification required
- **Date:** 2026-12-14

## Decision
Use Termux's separately licensed `terminal-view` and `terminal-emulator` modules, pinned to version `0.118.0`.

## Rationale
- Provides Android-native terminal rendering, PTY/session management, interactive input, resizing, scrollback, selection, and IME integration.
- Upstream documents JitPack publication for its library modules.
- The modules are expressly listed as Apache-2.0 exceptions, separate from the upstream GPL-3.0-only application code.
- Version 0.118.0 supports minSdk 24; this app's minSdk is 26.

## Boundaries
- Use only `terminal-view` and its `terminal-emulator` dependency.
- Keep the shell fixed to `/system/bin/sh`, under the app's normal UID and sandbox.
- No root, `su`, or arbitrary executable selection.
- Pin dependencies and include third-party attribution and the Apache-2.0 license.

## Compatibility risk requiring resolution
The pinned upstream `TerminalSession` implementation reflectively accesses the private `java.io.FileDescriptor.descriptor` field and may terminate the process if access fails. Android classifies this as a non-SDK interface. Do not lower target SDK to bypass platform restrictions. The app must pass Android 16 emulator and physical-device tests. If access is blocked, replace or fork the session adapter using public APIs, or choose another renderer/PTY integration before production.

## Zoom behavior
The upstream `TerminalView` reports pinch scale through `TerminalViewClient.onScale`, but the host must translate scale changes into calls to `TerminalView.setTextSize`. The app now implements a bounded, persisted font-size change for meaningful pinch gestures.

## Consequences
The previous custom native PTY prototype remains until the Termux engine passes device smoke tests. No production release is approved until compatibility and device gates pass.

## References
- https://github.com/termux/termux-app
- https://github.com/termux/termux-app/wiki/Termux-Libraries
- https://github.com/termux/termux-app/blob/master/LICENSE.md
