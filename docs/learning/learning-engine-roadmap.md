# ANIRUDH TERMINAL learning platform and engine roadmap

**Status:** staged architecture, not all phases implemented  
**Principles:** local-first, privacy-first, measurable learning, Android-first, zero-budget dependencies where practical.

## 1. Learning curriculum

The current curriculum has 60 guided modules with examples, practice prompts and a knowledge check in each module. It spans 12 stages: terminal foundations, Linux/Android shell, files and processes, Git, programming logic and languages, web development, databases, APIs, security, software engineering, cloud and DevOps, and a capstone.
- Start and foundation: terminal concepts, shell differences, navigation, paths, quoting, processes, PATH and privileges.
- Intermediate: pipelines, redirection, safe deletion and command workflows.
- Professional: permissions, environment variables, Git, branches, package safety, Python environments, scripting and process management.
- Advanced: debugging, networking, SSH, build systems and test design.
- Pro Max: CI/release engineering, Android sandbox and permissions, production readiness and incident response.

The examples are educational and must clearly distinguish Linux, macOS, Windows and Android shell capabilities. Never imply that a command is available on every device.

## 2. Student Coach agent

### Current implementation
The offline coach uses a pure Kotlin domain engine (`LearningEngine`) separated from Compose UI. It selects due reviews first (oldest due first), then weak areas with enough evidence, then the next incomplete module; after course completion it recommends consolidation. The engine uses a smoothed mastery estimate and requires a minimum attempt sample plus repeated correct answers before labelling a module mastered. Recommendation logic is deterministic and has instrumentation tests for empty curricula, review priority, stable ordering, remediation, next-module selection and consolidation.

Per-profile assessment history is stored locally in app-private SharedPreferences. Each submitted answer records attempts, correct answers, current correct streak, last-attempt time and next-review time. Incorrect answers schedule review after 10 minutes; correct streaks schedule 1, 3 and then 7 days. The UI displays attempt count, accuracy, streak and a cautious mastery label, and reveals the explanation only after submission. No learning history is uploaded and no remote AI model is used.

### Remaining iterations
1. Add topic tags and mastery scores, with minimum sample sizes to avoid misleading percentages.
2. Generate varied checkpoint questions from previously studied concepts.
3. Add targeted remediation and a new-question retest after mistakes.
4. Add a transparent coach history so students can see why a recommendation was made.
5. Add stronger assessment validation and accessibility/usability testing.

XP must reward demonstrated learning, not repeated tapping. Assessment questions should be authored and checked for one unambiguous correct answer. Never expose answers before submission.

## 3. Student League and location rankings

Regional rankings are NOT implemented. They require an online service and must not be simulated with fabricated ranks.

### Privacy-safe design
- Joining the league is optional and separate from learning.
- Ask the student to select a broad region manually: state, district, mandal/block and village/town. Do not request continuous GPS.
- Offer pseudonymous public display names; never expose legal names, phone numbers, precise coordinates, school details or private learning records.
- Provide opt-out, account deletion and a way to hide the student's rank.
- For minors, design age-appropriate protections and obtain any required guardian consent before public profiles or rankings.
- Show cohort sizes and ranking periods. Suppress tiny cohorts where a student could be identified.
- Rank verified assessment performance and consistency with anti-cheat controls, not raw time spent or number of taps.
- Explain tie-breaking and appeals. Do not use a leaderboard as a measure of a student's worth.

### Backend required before launch
A server-side identity and leaderboard API, abuse/rate limiting, pseudonymous IDs, consent records, retention/deletion controls, secure transport, and an auditable scoring algorithm. A client must never be trusted to submit its own final score. No backend, network permission or location permission is added in this phase.

## 4. Terminal engine improvement strategy

The interactive terminal currently uses the Termux terminal-view and terminal-emulator libraries with Android's app-scoped shell process. Jetpack Compose renders the surrounding interface.

Do not replace the terminal engine based on marketing claims. Benchmark first:
- cold start and time-to-first-prompt;
- input-to-echo latency and key repeat;
- scrollback memory use at 1k, 10k and 50k lines;
- CPU and memory while idle and under sustained output;
- resize, rotation, process exit and cancellation behavior;
- keyboard, IME, Bluetooth keyboard and mouse behavior;
- Unicode, emoji, combining marks and wide characters;
- battery use during idle and long-running commands.

### Safe optimization order
1. Capture baseline measurements on representative low-, mid- and high-range Android devices.
2. Fix measured bottlenecks in Compose recomposition, terminal rendering, scrollback limits and lifecycle handling.
3. Keep shell execution unprivileged and app-sandboxed.
4. Add regression tests for terminal input, output, resize and process lifecycle.
5. Consider an engine fork or alternative only if repeatable benchmarks show a material improvement and compatibility/security review passes.

## 5. Release gates

A feature is not complete until:
- Android CI build passes;
- unit/instrumentation tests pass;
- shell smoke tests pass where relevant;
- permission and merged-manifest review passes;
- accessibility, small-screen and low-memory checks are performed;
- physical-device tests confirm the experience;
- privacy documentation matches actual behavior.

## 6. Course completion and certificate

The certificate policy is defined in `certificate-policy.md`. Eligibility requires all 60 module checks, practical evidence, a final exam score of at least 80%, and a reviewed capstone project. XP and lesson taps alone never qualify. The credential is an independent, non-accredited certificate issued by Sriramoju Anirudh; ChatGPT is acknowledged only as an AI learning-support tool, not as an OpenAI institutional issuer or accreditor. The final-exam flow, capstone review workflow, certificate generation and verification record remain to be implemented and tested before any certificate can be issued.

## 7. Explicit non-goals for this phase

- No background tracking or GPS collection.
- No automatic public student profiles.
- No fake global or district ranking.
- No remote AI claim for the offline coach.
- No extra Android permissions or network access until the corresponding feature and privacy design are approved.
- No root access or unrestricted command execution.
