# ANIRUDH Student AI: local-first architecture

**Status:** implementation branch opened; this document records the first model/runtime decision. The model is not yet integrated into the chat UI.

## Product requirement

The core student assistant must not depend on a paid inference API, central GPU fleet, account, or API key. Inference should happen on the student's own Android device wherever the hardware can support it. Offline lessons and reviewed knowledge remain available when local model inference is unavailable.

This removes per-question server inference costs and means global simultaneous use does not create a central model-serving queue. It does not make downloads, updates, support, hosting, or app distribution literally cost-free.

## First model candidate

- Base model: Qwen3-1.7B.
- Quantization: Q4_K_M GGUF.
- File: `Qwen_Qwen3-1.7B-Q4_K_M.gguf`.
- Published file size: approximately 1.28 GB.
- Model file SHA-256: `72c5c3cb38fa32d5256e2fe30d03e7a64c6c79e668ad84057e3bd66e250b24fb`.
- Source: `https://huggingface.co/bartowski/Qwen_Qwen3-1.7B-GGUF`.
- Base model license: Apache-2.0 (confirm the exact quantized distribution's license and notices before release).
- Runtime candidate: llama.cpp, pinned initially to release tag `b5092` for Qwen3 support.

The GGUF is optional and must not be bundled in the APK. The learner explicitly downloads it, sees its approximate size, and can remove it. A download is incomplete until SHA-256 verification succeeds. The app must not attempt inference against a partial or unverified file.

## Device tiers and graceful degradation

The first device policy is intentionally conservative, not a performance promise:
- reject Android low-RAM-class devices;
- require at least 6 GiB physical RAM and 2 GiB currently available RAM before offering this model;
- require 1.8 GB free storage before downloading;
- label 8 GiB or more as recommended, not guaranteed.

These thresholds are provisional. Physical-device benchmarks must measure model load time, first-token latency, tokens/second, peak memory, thermal behavior, battery drain and background/foreground lifecycle on low-, mid- and high-range devices. If a device is not ready, keep the built-in offline learning/knowledge experience available rather than crashing or silently switching to a paid API.

## Global scale

Local inference distributes compute to the devices that request it. There is no central AI inference endpoint and therefore no server-side inference concurrency limit for local chat. Model downloads are a separate concern: use resumable downloads, verified mirrors/CDN only if sustainable, explicit Wi-Fi/mobile-data controls, and avoid downloading the 1.28 GB model automatically for every install. App updates should not redownload unchanged weights.

## Privacy and safety

- Model inference stays on-device.
- Do not upload prompts, chat history, terminal output, project files, profile data or learning progress.
- Project context must be explicitly selected by the learner and remain local.
- Never execute generated commands automatically. Display the command, explanation and risk level; require a separate approval action.
- Do not log prompts, model output or local file contents.
- Model downloads use HTTPS and a pinned SHA-256.
- Include model/runtime notices and third-party license texts in the app's open-source notices.

## Release gates

1. Integrate a pinned llama.cpp Android native runtime without changing existing shell/PTY behavior.
2. Keep unsupported ABIs buildable; local model inference is initially enabled only on validated ABIs/devices.
3. Implement model download, resume, storage check, checksum verification, delete and re-download.
4. Add cancellation, lifecycle safety, memory limits, bounded context/output and a single inference queue per device.
5. Replace the static Coach UI with a real question/answer interface and full-answer/code copy controls.
6. Run unit tests, emulator tests, native build tests, and physical-device performance/thermal tests.
7. Update privacy and Play Store disclosures to match actual behavior.

No cloud fallback is enabled by default. A future optional online provider would require a separate explicit opt-in and must never be presented as unlimited free inference.
