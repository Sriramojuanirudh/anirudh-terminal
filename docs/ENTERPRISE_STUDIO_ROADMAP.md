# ANIRUDH ENTERPRISE STUDIO — Delivery Roadmap

This roadmap tracks the product from architecture to production. A checked item requires implementation evidence, not merely a screen or plan.

## Phase 1 — Architecture and foundation
- [x] Define product boundary inside ANIRUDH TERMINAL.
- [x] Compare local-only and backend-owned multi-tenant architecture.
- [x] Define organization, workspace, membership, role, module, workflow, approval, and audit concepts.
- [x] Define tenant-isolation and safe workflow requirements.
- [ ] Add an isolated Enterprise Studio entry point in the Android app.
- [ ] Add navigation and module-level tests.

## Phase 2 — Organization and workspace prototype
- [ ] Organization creation and profile.
- [ ] Workspace creation, rename, archive, and switching.
- [ ] Sample-only local repository adapter.
- [ ] Workspace-scoped UI state and empty states.
- [ ] Persistence tests and migration strategy.
- [ ] Clear prototype label; no real customer data.

## Phase 3 — Requirements builder
- [ ] Guided company profile and industry selection.
- [ ] Teams, locations, processes, and goals.
- [ ] Requirement capture with validation.
- [ ] Industry starter templates.
- [ ] Review and approval of requirements.
- [ ] Exportable requirements brief.

## Phase 4 — Declarative module platform
- [ ] Versioned module definition schema.
- [ ] Module catalog and capability declarations.
- [ ] Installation/configuration lifecycle.
- [ ] Field types, validation, and relationships.
- [ ] Form and list-view renderer.
- [ ] Dashboard/report configuration.
- [ ] Compatibility checks and module rollback.

## Phase 5 — Workflow platform
- [ ] Typed trigger, condition, and action registry.
- [ ] Visual workflow graph editor.
- [ ] Static validation and cycle detection.
- [ ] Human approval steps.
- [ ] Idempotency, retries, timeout, and execution limits.
- [ ] Run history and failure diagnostics.
- [ ] No arbitrary code execution.

## Phase 6 — Identity and governance
- [ ] Authentication provider and account lifecycle.
- [ ] Organization membership and invitations.
- [ ] Role and permission catalog.
- [ ] Workspace-level scope.
- [ ] Server-side authorization.
- [ ] Append-only audit events.
- [ ] Cross-tenant isolation tests.

## Phase 7 — Backend and data platform
- [ ] API contract and versioning.
- [ ] Tenant-aware database schema.
- [ ] Database row-level security or equivalent enforcement.
- [ ] Server-side secret management.
- [ ] Object storage and tenant-scoped file access.
- [ ] Backups, restore drills, retention, and deletion.
- [ ] Observability without leaking sensitive data.

## Phase 8 — Integrations
- [ ] Integration catalog.
- [ ] OAuth/API connection lifecycle.
- [ ] Webhook signing and replay protection.
- [ ] Import/export with permission checks.
- [ ] Rate limits and integration health.
- [ ] Per-tenant secret isolation.

## Phase 9 — AI Enterprise Assistant
- [ ] Requirements summarization.
- [ ] Module recommendations with rationale.
- [ ] Draft form and workflow configuration.
- [ ] Validation before proposal.
- [ ] Human review and approval.
- [ ] Audit record of generated and approved changes.
- [ ] No autonomous consequential actions.

## Phase 10 — Verification and commercial readiness
- [ ] Unit, integration, UI, and end-to-end tests.
- [ ] Threat modeling and independent security review.
- [ ] Load, failure, recovery, and tenant-isolation tests.
- [ ] Versioning, migration, rollback, and incident procedures.
- [ ] Privacy notices, terms, data processing and compliance review.
- [ ] Pricing/entitlement design and billing only after business validation.
- [ ] Support, onboarding, documentation, and production monitoring.

## Release gates

- **Prototype:** sample data only; no production tenant promises.
- **Private pilot:** backend identity, authorization, backups, audit, and isolation tests required.
- **Public production:** security review, recovery evidence, legal/privacy review, monitoring, support, and documented operational ownership required.

## Working rules

- Work one phase at a time.
- Keep changes on a dedicated feature branch and use draft pull requests.
- Never merge, publish, spend money, or enable paid services without explicit approval.
- Preserve existing Terminal, Learning, Projects, Profiles, and Autopilot behavior.
- Report CI, automated tests, and physical-device tests separately.
