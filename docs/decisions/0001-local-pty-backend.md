# ADR-0001: Local shell transport

- **Status:** Accepted for the next implementation milestone
- **Date:** 2026-12-14

## Context

The current Compose screen runs a deliberately limited demo interpreter. It does not start an operating-system shell, provide a TTY, support interactive programs, or implement terminal control sequences. Calling it a real terminal would be misleading.

The application targets ordinary, non-rooted Android devices. Android's application sandbox and SELinux policy must remain intact.

## Decision

Implement the first local shell using a native PTY boundary and the app-configured `/system/bin/sh` executable.

The native layer will own PTY allocation, child-process creation, descriptor wiring, terminal sizing, signal delivery, and process cleanup. Kotlin will own session lifecycle and expose a narrow API to the Compose layer. The UI must not own file descriptors or block the main thread.

The initial implementation must use the app UID and Android's normal sandbox. It must not invoke `su`, request root, start a privileged daemon, or silently execute commands outside an explicitly opened terminal session.

## Why PTY rather than pipes

Pipes can carry bytes but do not provide a controlling terminal. Interactive shells and programs rely on terminal semantics such as line editing, job control, window sizing, and terminal-generated signals. A PTY is the appropriate transport for that behavior.

## Required native operations

1. Allocate and unlock a PTY master/slave pair.
2. Fork a child, create a session, acquire the slave as its controlling terminal, and attach it to standard input/output/error.
3. Execute only the configured shell path.
4. Read and write bytes without blocking the Android UI thread.
5. Apply validated terminal window-size changes.
6. Deliver supported signals to the child process group.
7. Close descriptors, terminate the child when required, and reap it without leaving orphan processes.

## Security and reliability constraints

- Keep execution under the application's UID and SELinux domain.
- Do not add root access or broad storage/network permissions for this milestone.
- Do not persist command contents or terminal output by default.
- Bound output buffering and handle backpressure.
- Validate dimensions, session identifiers, and signal values.
- Treat process exit, activity recreation, and explicit session close as lifecycle events.
- Keep terminal byte transport separate from ANSI/VT parsing and rendering.
- Do not claim support for arbitrary shells or developer runtimes until they are installed, tested, and explicitly selected.

## Acceptance tests

- Start an interactive `/system/bin/sh` session on a non-rooted device.
- Execute commands and receive live output.
- Verify stdin, stdout, and stderr behavior and child exit status.
- Verify Ctrl-C interrupts a foreground process.
- Verify PTY resize reaches the child.
- Verify Unicode and ANSI bytes survive transport unchanged.
- Verify independent sessions do not share output or input.
- Verify closing a session closes descriptors and leaves no child process behind.

## Consequences

This adds native build and lifecycle complexity, but provides the correct foundation for an actual terminal. A terminal renderer remains a separate dependency decision and must receive its own compatibility and license review before integration.
