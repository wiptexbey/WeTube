# Device-only Video Client Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans inline; request an independent whole-change review after implementation.

**Goal:** Search, resolve and watch public videos directly on Android with local saved/history state.
**Architecture:** Kotlin Compose features -> core:data -> isolated GPL extractor / Room;
core:media owns a service player and a lazy controller. Existing JVM InnerTube remains independent.
**Tech Stack:** Kotlin, Compose Material 3, Hilt/KSP, Media3, Room, OkHttp, NewPipeExtractor v0.26.5.
**Spec:** ../specs/2026-11-01-video-client-design.md

## Global constraints

- Own product source Kotlin only, native Android, minSdk 26, no backend or developer secrets.
- No copied upstream source; pinned GPL dependency with attribution and scoped repository.
- No feature-to-feature dependencies; no Android dependency in common/model/innertube.
- No automatic publication, credential requests, or .env packaging.

## Review focus

- Search cancellation and pagination must not mix old/new results.
- Quality selection must not produce silent playback from video-only tracks.
- Rotations/navigation/quality switches must not duplicate the service player.
- Expiring signed URLs must not enter persistent history or logs.
- Untrusted pasted URLs must not make arbitrary network requests.

## Task 1: Domain and extraction

- [x] Write and run JVM tests: video URL normalization rejects hostile hosts;
  stream selector requires companion audio, caps quality and handles missing streams.
- [x] Implement domain, URL normalizer, tested selection and bounded extractor adapter.
- [x] Verify JVM tests; verify pinned dependency metadata, desugaring and notices.

## Task 2: Local data and playback

- [x] Implement Room video records/DAO, local history/saved repository and Hilt bindings.
- [x] Implement lazy controller, single MediaSessionService player, merged media source,
  bounded cache, playback errors and quality changes.
- [x] Compile Android modules and fix actual API incompatibilities.

## Task 3: Usable Compose UI

- [x] Test search state cancellation/stale response handling against fake repository.
- [x] Implement home, search, library, settings, player controls and mini player.
- [x] Add saved root screen navigation and real loading/error/retry states.
  Full typed feature NavHost is deferred as recorded below.

## Task 4: Verification and open-source preparation

- [x] Format, run JVM and Android unit suites, debug and release builds.
- [x] Run local/live extraction smoke test; record any unavailable network/device checks.
- [x] Independent review and fixes; update README, notices, .gitignore and CI.

## Execution ledger

Ruling: User requested immediate implementation and previously opted out of further
questions; proceed inline. There is no existing Git checkout, so use the authorized
workspace directly and do not create/publish a remote.
Ruling: Stable extractor dependency is preferable to copying app code or claiming
the APK native protocol has been fully reconstructed; Rhino/JitPack are documented.
Ruling: No secret is needed by this app. .env is ignored and never a runtime input.

Implementation note: The MVP coordinates home/search/library/settings/player with
saved root screen state in app; the pre-existing typed feature routes remain
scaffolding. Full NavHost/feature UI extraction is deferred. Search state is in
feature:search; no feature-to-feature dependencies were added. Domain tests passed,
but their first RED run completed after implementation, so no observed RED claim
is made for those suites. Search regression tests did fail before implementation.
Live public search/resolve/media-byte probe passed. Independent review fixes for
disconnects, pending controller futures and HLS quality caps were re-reviewed.
Device rendering/playback/performance are unavailable without a connected device;
these remain explicitly unverified in docs/video-verification.md.
