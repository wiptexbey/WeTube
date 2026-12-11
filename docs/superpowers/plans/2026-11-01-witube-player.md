# witube player implementation plan

> **For agentic workers:** Use superpowers:executing-plans inline, then request independent code review.

**Goal:** Rename the visible app to witube; add immersive fullscreen, useful 1080p controls and focused playback optimizations, install on the connected phone.
**Architecture:** Retain the existing single service player and package identity so the update preserves saved videos. Fullscreen changes presentation/orientation only. Playback state carries quality, decoded dimensions and speed. Isolate progress polling from the surface and stop polling when backgrounded.
**Tech Stack:** Existing Kotlin/Compose/Media3/AndroidX; no new dependencies or versions.
**Spec:** User requested fullscreen/1080p, witube name and optimization. Prior no-question instruction persists; proceed directly.

- [x] Domain: failing tests for 480p/1080p with companion audio and AVC tie preference; implement and verify.
- [x] Playback: observable quality/speed/size, 0.5–2x speed, preserve paused state and position across quality changes.
- [x] UI: immersive landscape fullscreen/back exit, aspect-fit surface, auto-hiding fullscreen controls, lifecycle-bound progress, available quality labels.
- [x] Identity: visible name witube, simple own vector launcher icon, version 0.2.0/code 2; retain package for in-place update.
- [x] Verify: relevant unit suites, formatting, debug build, independent review, install/update phone and exercise the visible controls. Record device/runtime limitations honestly.

No measured speed or battery superiority claim without measurements. Do not change accounts, introduce backend/secrets or publish a remote. Commit/worktree steps unavailable because this workspace has no Git repository.

Device build: add an `optimized` app variant using release shrinking and release
library fallbacks, with the existing debug application ID/signing config. This is
a local testing artifact, not a production signing setup; in-place install keeps
existing history/saved data. Never commit the signing key.
