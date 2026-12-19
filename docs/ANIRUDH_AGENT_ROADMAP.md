# Anirudh Agent: premium offline student companion

## Product promise

Anirudh Agent is intended to be a private, on-device study and developer companion for students. It should teach, explain, quiz, help debug, plan projects and support research. It must not claim to replace teachers, professional advice or source verification.

## Current implementation

The Android app contains a premium preview sheet and a persistent launcher button. The preview explains intended capabilities and the post-purchase flow. The existing free command guide remains available from the preview.

The preview is deliberately not a payment or model unlock:
- No checkout is started and no payment is collected.
- No local preference or client-side flag can grant premium access.
- No model weights, model URL, download endpoint or inference runtime is shipped.
- The preview contains no model data.
- The current free command guide remains separate from the future paid model.

## Required production architecture

1. **Store purchase:** integrate Google Play Billing for the Android Play distribution.
2. **Trusted verification:** send the purchase token to a backend. Verify product ID, package name, purchase state, acknowledgement and current entitlement with the Google Play Developer API. Never trust a client-only "paid" flag.
3. **Entitlement:** backend issues a short-lived, scoped download authorization. The app refreshes entitlement when online and applies a clearly disclosed offline grace policy.
4. **Protected model delivery:** authenticated HTTPS download, short-lived URL/token, resumable transfer, SHA-256 verification and atomic activation. Never put a permanent storage credential in the APK.
5. **On-device runtime:** choose a compatible runtime and quantized model only after testing target Android devices for RAM, storage, thermal load, latency and battery. Keep model licenses and redistribution rights documented.
6. **Local data:** conversations, study notes and progress remain on-device by default. Provide export and delete controls. Any optional cloud processing must be separately disclosed and opt-in.
7. **Safety:** no automatic shell execution. Agent-generated terminal commands require a preview, risk explanation and explicit user approval. Destructive or privileged commands require stronger confirmation or must be blocked.
8. **Operations:** monitor download failures and crashes without collecting private prompts by default. Publish model/runtime version, checksum, minimum hardware and compatibility notes.

## Student workflows

- Study mentor: explain concepts at the learner's level, then check understanding.
- Coding coach: explain errors, propose a minimal fix and generate tests.
- Project guide: convert goals into milestones and verification steps.
- Research helper: distinguish evidence, inference and uncertainty; cite sources when online research is used.
- Exam trainer: create practice questions, explain mistakes and schedule revision.
- Offline mode: answer supported tasks locally after the compatible model is installed.

## Release gates

- A real Play Console subscription product and billing configuration exist.
- Backend purchase verification is deployed and tested against purchased, pending, cancelled, expired and refunded states.
- Model distribution rights and licence notices are approved.
- Model package checksum, storage budget and supported-device matrix are published.
- Interrupted downloads, insufficient storage, low-memory devices, app restarts, subscription expiry and offline grace behavior are tested.
- No model file or inference endpoint is accessible before verified entitlement.
- Physical-device testing and release signing are complete.

## Important limitation

Downloaded model files cannot be made impossible to extract from a rooted or compromised Android device. The design can reduce casual copying and prevent unauthorized downloads, but must not promise perfect secrecy after a model is installed locally.
