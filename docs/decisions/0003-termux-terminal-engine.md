# ADR-0003: Adopt a maintained Android terminal engine

- **Status:** Accepted; integration in progress
- **Date:** 2026-12-14

## Decision

Use Termux's separately licensed `terminal-view` and `terminal-emulator` modules, pinned to version `0.118.0`, as the terminal rendering and local PTY/session engine. The `terminal-view` dependency brings in `terminal-emulator` transitively.

## Rationale

- Provides a maintained Android-native terminal view and emulator instead of a custom ANSI/VT implementation.
- Includes PTY subprocess management, interactive input, terminal sizing, cursor handling, scrollback, selection, and IME integration.
- The upstream project documents JitPack publication for its library modules.
- The modules are explicitly listed as Apache-2.0 exceptions in the upstream repository, separate from its GPL-3.0-only application code.
- Version 0.118.0 supports minSdk 24; this app's minSdk is 26.

## Boundaries

- Use only `terminal-view` and its `terminal-emulator` dependency. Do not add `termux-shared`, the Termux application module, or its package bootstrap.
- Keep the shell executable fixed to `/system/bin/sh`, with the app's normal UID and sandbox.
- Do not request root, use `su`, or expose arbitrary executable selection in this milestone.
- Pin the dependency version; do not use a floating branch or snapshot.
- Include third-party attribution and the Apache-2.0 license in this repository.
- Keep application-specific session lifecycle, toolbar, and settings in our own code.


## Compatibility risk requiring verification

The pinned upstream `TerminalSession` implementation wraps the PTY descriptor by reflectively accessing the private `java.io.FileDescriptor.descriptor` field and calls `System.exit(1)` if that access fails. Android classifies this field as a non-SDK interface. The app must not lower its target SDK to bypass platform restrictions.

The CI workflow therefore includes an API 35 emulator smoke test that starts `/system/bin/sh`, sends a command, verifies output, and checks process cleanup. Do not ship this dependency until the emulator test and a physical-device test pass. If descriptor access fails on supported Android releases, replace or fork the session adapter using public APIs, or choose a different renderer/PTY integration.

## Consequences

The terminal rendering and PTY implementation move to a mature Android library. The app will host its Android View through Compose interop. The previous custom native PTY prototype becomes redundant and should be removed after the integrated library build and device smoke tests pass.

## References

- https://github.com/termux/termux-app
- https://github.com/termux/termux-app/wiki/Termux-Libraries
- https://github.com/termux/termux-app/blob/master/LICENSE.md
