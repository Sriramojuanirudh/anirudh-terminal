# Security Requirements

## Principles

1. User intent is required before executing commands.
2. No hidden privilege escalation or root requirement.
3. No secret collection, telemetry, or history upload by default.
4. Remote access is opt-in and displays the target host clearly.
5. File access follows Android's permission and scoped-storage model.
6. Logs must redact credentials, tokens, and private key material.
7. Third-party dependencies require maintenance, provenance, and license review.

## Threats to address

- Malicious or compromised packages.
- Shell injection across app-managed command boundaries.
- Accidental exposure of environment variables or command history.
- Insecure SSH host verification or key storage.
- Plugins accessing data outside declared capabilities.
- Terminal escape sequences attempting to manipulate UI or clipboard behavior.
- Excessive background execution and resource consumption.

## Release gate

A release candidate must include a dependency inventory, license notices, permission rationale, documented data flows, and test evidence for the security-sensitive paths.

This document is an initial checklist, not a completed security audit.
