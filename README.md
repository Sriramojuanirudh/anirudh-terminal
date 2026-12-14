# ANIRUDH TERMINAL

**One Terminal. Every Developer. Infinite Possibilities.**

An Android-first developer terminal by **Sriramoju Anirudh**, designed to bring a capable, extensible command-line development environment to Android devices.

## Project status

This repository is in the planning and foundation stage. No production terminal engine or installable APK is available yet. Features described below are goals, not claims of implemented functionality.

## Product principles

- Android-first, with phone usability treated as a core requirement.
- Free and open-source components wherever practical; no mandatory paid subscriptions.
- Local-first execution: commands and files remain on the device unless the user explicitly configures a remote connection.
- Transparent permissions and explicit consent for network, storage, and remote access.
- Security before convenience: no hidden command execution, secret collection, or automatic privilege escalation.
- Modular architecture so terminal, shell environment, integrations, and optional AI assistance can evolve independently.

## Planned capabilities

- Terminal emulator with ANSI/VT-compatible rendering, keyboard support, copy/paste, and session management.
- Shell/environment integration, subject to Android platform constraints and licensing review.
- Developer utilities such as Git, Python, Node.js, and SSH where compatible.
- File browsing, command history, searchable output, themes, and beginner-friendly explanations.
- Optional diagnostics and integrations that do not make paid services a requirement.

## Proposed technology direction

- Kotlin and Jetpack Compose for the Android application.
- A mature terminal-emulation implementation rather than a home-grown terminal protocol parser.
- A carefully isolated process/PTY layer, selected after an Android feasibility and security review.
- Gradle-based builds and automated checks.

The final dependency choices will be recorded with their licenses and compatibility evidence before integration.

## Repository map

- `docs/PRODUCT_SPEC.md` — product scope and acceptance criteria.
- `docs/ARCHITECTURE.md` — proposed component boundaries and data flow.
- `docs/ROADMAP.md` — phased delivery plan and risks.
- `docs/SECURITY.md` — security principles and threat considerations.

## Publisher

**Sriramoju Anirudh**

## License

No repository-wide open-source license has been selected yet. Until a license is added, all rights remain with the copyright holder. Third-party components will retain their own licenses.
