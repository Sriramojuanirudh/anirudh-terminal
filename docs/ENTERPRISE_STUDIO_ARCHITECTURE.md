# ANIRUDH ENTERPRISE STUDIO — Architecture

**Status:** Initial architecture baseline. No production enterprise data is supported by this document alone.

## Product boundary

Enterprise Studio is a distinct product module inside the ANIRUDH TERMINAL Android application. It must not be implemented as a set of business features inside the terminal, learning engine, project workspace, or Autopilot.

The Android app is the shared shell. Terminal and Enterprise Studio have independent navigation, domain models, persistence contracts, and release gates. Shared UI primitives and platform services may be reused only through narrow interfaces.

## Product outcomes

A company should be able to:
1. Create an organization and one or more workspaces.
2. Describe its industry, teams, processes, and software needs.
3. Select approved business modules.
4. Configure forms, records, dashboards, and workflows without writing arbitrary executable code.
5. Invite employees and assign least-privilege roles.
6. Integrate external systems through explicitly configured APIs and webhooks.
7. test, approve, version, publish, and roll back configuration changes.
8. Use an AI assistant to draft requirements and configurations, with human approval before activation or consequential actions.

## Architectural alternatives

### Option A — Local-only enterprise application
All organizations and business records live on the Android device.

**Advantages:** offline operation, low infrastructure cost, quick prototype.

**Disadvantages:** no safe multi-user collaboration, weak central governance, fragile device-based backups, and no credible tenant isolation across employees or devices.

### Option B — Backend-owned multi-tenant platform with Android client
A trusted backend owns identity, organization membership, authorization, tenant data, module definitions, workflow execution, audit history, and integrations. Android is a client and optional offline workspace.

**Advantages:** central authorization, multi-user collaboration, auditable changes, enforceable tenant isolation, and a path to web clients.

**Disadvantages:** requires hosted infrastructure, operational monitoring, secure authentication, backups, and ongoing costs.

### Decision — Hybrid delivery, backend-owned authority
Use Option B as the production architecture. Build the first Android slice as a local, clearly labelled prototype using sample data only. Keep storage and identity behind interfaces so a backend adapter can replace the prototype without rewriting the domain. Do not place real customer, employee, financial, or operational data in a prototype store.

## Logical architecture

```text
ANIRUDH TERMINAL Android App
  App Shell
    ├── Terminal product
    ├── Learning product
    ├── Autopilot product
    └── Enterprise Studio product
          ├── Organization & Workspace UI
          ├── Requirements Builder
          ├── Module Catalog / Configuration UI
          ├── Workflow Designer
          ├── People & Access UI
          └── Reports / Integrations UI
                    |
              Enterprise Domain
          ├── Organization policy
          ├── Workspace lifecycle
          ├── Module definitions
          ├── Workflow definitions
          ├── Role / permission policy
          └── Version / approval rules
                    |
              Repository Interfaces
                    |
        ┌───────────┴────────────┐
        |                        |
  Local prototype adapter   Authenticated API adapter
  sample data only          production backend
                                 |
                     Tenant-aware application services
                                 |
                    Database + object storage + queue
                                 |
                    Integration workers / audit log
```

## Domain model

- **Organization:** tenant root; owns workspaces, memberships, policies, and configurations.
- **Workspace:** a scoped operating area within an organization, such as a department, branch, or project.
- **Membership:** a user's relationship to an organization, including status and assigned roles.
- **Role:** a named bundle of permissions, scoped to an organization or workspace.
- **Permission:** a specific allowed action on a resource, such as `inventory.item.read`.
- **ModuleDefinition:** a versioned, platform-published schema describing a module's records, fields, views, and allowed actions.
- **ModuleInstallation:** an organization's enabled and configured instance of a module.
- **WorkflowDefinition:** a versioned declarative graph of approved triggers, conditions, and actions.
- **Approval:** an explicit human decision for a configuration or workflow release.
- **AuditEvent:** append-only record of actor, tenant, action, target, time, and outcome; secrets and sensitive payloads are excluded.
- **IntegrationConnection:** tenant-scoped external integration metadata. Credentials are stored only in a trusted server-side secret store.

Every tenant-owned record has an immutable organization identifier. Workspace-scoped records also carry a workspace identifier. IDs are opaque UUIDs. The server derives the actor and tenant membership from the authenticated session; it never trusts a client-supplied organization ID as proof of access.

## Authorization and tenant isolation

1. Deny by default. Every server operation checks membership, role, permission, and resource scope.
2. Tenant filtering is enforced at the database boundary (for example, row-level security) and in application services.
3. The mobile client is not a security boundary. Hiding a button does not authorize an operation.
4. Never expose a database service-role key or integration secret in the APK, source repository, logs, or client preferences.
5. Test cross-tenant reads, writes, exports, search, file access, background jobs, and integration callbacks.
6. Audit privileged actions and configuration publication.
7. Support tenant-scoped export, retention, deletion, and backup policies before production onboarding.

## Module and workflow safety

- Modules are declarative, schema-driven configurations.
- Workflows use a constrained registry of reviewed action types.
- No arbitrary Kotlin, JavaScript, shell, SQL, or downloaded plugin code executes inside the Android app or tenant workflow runtime.
- Every module and workflow has a version, validation status, and publication state.
- Draft changes are isolated from the active version.
- Production activation requires an authorized human approval.
- Workflow runs have time, resource, retry, and idempotency limits.

## Android package and code organization

Initial implementation stays inside the existing Android Gradle app module to avoid destabilizing the terminal. Use a dedicated package namespace:

`com.anirudh.terminal.enterprise`

Suggested package boundaries:
- `domain/`: entities, value objects, validation, state transitions.
- `application/`: use cases and repository contracts.
- `data/local/`: sample-only prototype adapter.
- `data/remote/`: future authenticated API adapter.
- `ui/`: Compose screens and navigation.
- `security/`: client-side session presentation only; server authorization remains authoritative.

Promote Enterprise Studio into a separate Gradle module only when dependency boundaries and tests justify it. Do not move or rewrite terminal classes as part of this work.

## Delivery sequence

1. Architecture, ADR, threat model, and roadmap.
2. App entry point and isolated Enterprise Studio navigation.
3. Organization/workspace domain model and sample-only local prototype.
4. Requirements capture and industry template catalog.
5. Declarative module registry and configuration validation.
6. Forms, records, dashboards, and reporting.
7. Workflow designer and safe execution contract.
8. Identity, memberships, roles, permissions, and audit model.
9. Backend and database tenant isolation.
10. Integrations, secrets, webhooks, and import/export.
11. AI requirements/configuration assistant with approval gates.
12. Automated security, reliability, and migration tests.
13. Production operations, legal/privacy review, pricing and onboarding.

## Non-goals for the first implementation

- No live customer or employee data.
- No billing or paid infrastructure setup.
- No arbitrary code execution or downloadable third-party plugins.
- No automatic access to contacts, files, terminal history, or learning records.
- No change to existing terminal, learning, profile, backup, or Autopilot behavior.
- No claim of production multi-tenancy until server-side isolation is implemented and tested.

## Definition of done for the architecture phase

- Product and module boundaries are documented.
- Production authority and prototype limitations are explicit.
- Tenant and workspace ownership rules are defined.
- Authorization and threat model are documented.
- Delivery phases and release gates are recorded.
- Existing app behavior remains unchanged.
