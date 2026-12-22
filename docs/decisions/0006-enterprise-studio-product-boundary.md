# ADR 0006: Enterprise Studio as an in-app product module

- **Status:** Accepted for initial implementation
- **Date:** 2026-12-22
- **Decision owners:** ANIRUDH TERMINAL project

## Context

ANIRUDH TERMINAL is an existing Android application with a terminal engine, learning features, project workspace, and an Autopilot control center. ANIRUDH ENTERPRISE STUDIO is a new product direction for company-specific workspaces, configurable business modules, workflows, access control, integrations, and AI-assisted configuration.

The decision is whether to ship a separate Android app, mix enterprise features into the terminal screens, or add a distinct module inside the existing app.

## Options considered

1. **Separate Android application now.** Strong product separation, but duplicates app shell, navigation, distribution, and maintenance before market validation.
2. **Mix enterprise features into existing terminal screens.** Lowest initial code overhead, but couples unrelated domains and increases regression and security risk.
3. **Distinct Enterprise Studio module in the existing app.** One installation and shared platform shell, while keeping independent domain, navigation, repositories, and release gates.

## Decision

Choose option 3. Enterprise Studio is a separate product module inside the existing Android app. Keep its code under `com.anirudh.terminal.enterprise` initially. Do not alter terminal behavior to support enterprise workflows.

The production data architecture is backend-owned and multi-tenant. The first Android implementation may use a local sample-data adapter to validate UX and domain behavior, but it must not store real company data or claim production tenant isolation.

## Consequences

### Positive
- One app to install and maintain during early validation.
- Existing terminal and learning experiences remain independent.
- A future web or separate enterprise client can reuse the domain and API contracts.
- The product can be split into a separate Gradle module or app later if customer needs justify it.

### Negative
- The Android app gains additional navigation and package size.
- Enterprise Studio shares the release lifecycle of the terminal until a separate app is justified.
- Production enterprise functionality requires a trusted backend, security operations, and ongoing costs.

## Guardrails

- No arbitrary executable code in tenant-defined modules or workflows.
- No client-side authorization as the sole security control.
- No cross-tenant access; server derives tenant membership from authenticated identity.
- No secrets or privileged service credentials in the APK.
- No real customer data in the local prototype.
- No merging or production release without explicit approval and required test evidence.
