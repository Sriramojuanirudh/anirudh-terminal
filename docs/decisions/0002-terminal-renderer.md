# ADR-0002: Terminal rendering engine

- **Status:** Candidate selected; integration deferred pending a stable distribution path
- **Date:** 2026-12-14

## Context

The current Compose screen displays decoded PTY output as text. It is not a VT terminal renderer: it does not maintain a cell grid, cursor state, alternate screen, scrollback semantics, ANSI/VT control-sequence behavior, selection, or terminal-aware input. Extending a plain Text composable into a terminal emulator would create a large and risky custom parser/rendering subsystem.

The PTY transport must remain independent of the terminal renderer. A renderer consumes host output bytes and emits input bytes; the PTY adapter transports those bytes and forwards resize events.

## Candidate

Google's `google/vtfx` is the preferred renderer candidate because it is Compose-native, JVM-based, has explicit security boundaries, documents IME behavior, and describes modern VT/xterm support. Its repository is licensed Apache-2.0.

References:
- https://github.com/google/vtfx
- https://github.com/google/vtfx/blob/main/docs/usage.md
- https://github.com/google/vtfx/blob/main/LICENSE

## Integration contract

When a stable distribution path is available:
1. Create a `TerminalSession` whose connection writes bytes to the active `PtySession`.
2. Feed bytes read from the PTY into `TerminalSession.feed`.
3. Render with the library's Compose `Terminal` composable.
4. Forward `TerminalSessionListener.onResize` dimensions to `PtySession.resize`.
5. Keep all PTY reads and writes off the main thread.
6. Keep clipboard and URL capabilities denied or explicitly policy-gated unless the user performs the corresponding action.
7. Test IME, physical keyboard, paste, selection, alternate screen, scrollback, Unicode width, ANSI/VT sequences, and resize on supported Android versions.

## Why integration is deferred

At review time, vtfx states that it is not yet published to Maven Central and that its public API may change before 1.0. The repository currently requires minSdk 29 and uses a newer toolchain (JDK 21, Gradle 9.8.1, AGP 9.4.1, Kotlin 2.4.21) than this app's current baseline (minSdk 26, JDK 17, Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21).

Adopting it now would require either vendoring and maintaining several modules plus build logic, or a significant toolchain and minimum-Android-version change. Neither should be smuggled into a routine UI change. Re-evaluate when vtfx publishes a stable artifact or when a deliberate source-vendoring/toolchain migration is approved.

## Decision

Do not write a custom ANSI/VT parser. Keep the PTY transport modular and use vtfx as the preferred renderer candidate once its distribution and compatibility constraints are acceptable. Until then, label the current UI honestly as a PTY preview, not a complete terminal emulator.
