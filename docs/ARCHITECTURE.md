# Architecture: ANIRUDH TERMINAL

**Status:** Proposed architecture; implementation decisions require prototype validation.

## 1. Architectural goals

- Separate terminal rendering from process execution.
- Isolate native/process code behind a small interface.
- Keep Android UI lifecycle concerns out of the terminal protocol engine.
- Make session ownership, cancellation, and cleanup explicit.
- Avoid coupling optional AI or remote services to local terminal operation.

## 2. High-level components

```text
Android Activity
  └── Compose UI
       ├── Workspace / Session UI
       ├── Terminal View
       ├── Keyboard and Extra Keys
       ├── File Browser
       └── Settings / Permissions
             |
             v
       Application Layer
       ├── Session Manager
       ├── Command History
       ├── Environment Manager
       └── Diagnostics (optional)
             |
             v
       Terminal Backend Interface
       ├── Process / PTY Adapter
       ├── Input and Output Streams
       └── Resize / Signal / Exit Events
             |
             v
       Android App Sandbox
       └── Explicitly provisioned runtime and tools
```

## 3. Key boundaries

### UI
Compose screens render state and forward user actions. UI code must not spawn processes directly.

### Session manager
Owns session identifiers, lifecycle, working-directory metadata, and event routing. Output from one session must never appear in another.

### Terminal backend
Provides a platform-neutral contract for starting a process, writing input, resizing the terminal, sending supported signals, receiving output, and observing exit status.

### Environment manager
Reports which tools are installed and available. It must distinguish unavailable tools from failed commands and must not silently download or execute packages.

### Diagnostics
A later optional layer can explain errors. Local terminal operation must remain functional when diagnostics are disabled or offline.

## 4. Terminal protocol requirements

The selected emulator must be evaluated for:
- Common ANSI/VT control sequences.
- Cursor movement and screen clearing.
- Alternate screen behavior.
- Color modes.
- Unicode and combining characters.
- Scrollback and resize handling.
- Keyboard input encoding.

Do not implement a partial terminal parser in the UI as a shortcut.

## 5. Android constraints

Android applications run inside an application sandbox. A terminal app cannot assume root access, unrestricted system paths, desktop Linux service managers, or a conventional desktop package environment. Process creation, executable packaging, storage access, background execution, and native libraries require explicit compatibility testing.

A PTY strategy must be proven with a small Android prototype before committing to the final backend.

## 6. Security boundaries

- No implicit root escalation.
- No hidden background command execution.
- No automatic upload of command history or terminal output.
- Secrets must not be written to logs or crash reports.
- Remote connections require explicit configuration and clear host identity.
- Plugins must declare capabilities and be isolated from core session state.

## 7. Decision records

Architecture decisions that materially affect compatibility, security, dependencies, or licensing should be recorded under `docs/decisions/` before implementation.
