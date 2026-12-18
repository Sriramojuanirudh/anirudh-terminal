# ANIRUDH TERMINAL learning platform and engine roadmap

**Status:** staged architecture, not all phases implemented  
**Principles:** local-first, privacy-first, measurable learning, Android-first, zero-budget dependencies where practical.

## 1. Learning curriculum

The current curriculum has 32 guided modules with examples and a knowledge check in each module. The path spans:
- Start and foundation: terminal concepts, shell differences, navigation, paths, quoting, processes, PATH and privileges.
- Intermediate: pipelines, redirection, safe deletion and command workflows.
- Professional: permissions, environment variables, Git, branches, package safety, Python environments, scripting and process management.
- Advanced: debugging, networking, SSH, build systems and test design.
- Pro Max: CI/release engineering, Android sandbox and permissions, production readiness and incident response.

The examples are educational and must clearly distinguish Linux, macOS, Windows and Android shell capabilities. Never imply that a command is available on every device.

## 2. Student Coach agent

### Current implementation
An offline, deterministic coach recommends the next uncompleted module using local completion state. It does not call a remote AI model and does not upload learning history.

### Next iterations
1. Persist per-question attempts, timestamps and topic tags locally.
2. Use a mastery score per topic, not XP alone.
3. Schedule spaced-repetition reviews after missed answers and at configurable intervals.
4. Generate short checkpoint tests from previously studied concepts.
5. Explain mistakes, recommend a targeted lesson, then retest with a new question.
6. Add a transparent coach history so students can see why a recommendation was made.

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

## 6. Explicit non-goals for this phase

- No background tracking or GPS collection.
- No automatic public student profiles.
- No fake global or district ranking.
- No remote AI claim for the offline coach.
- No extra Android permissions or network access until the corresponding feature and privacy design are approved.
- No root access or unrestricted command execution.
