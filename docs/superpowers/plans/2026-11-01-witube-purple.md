# WiTube familiar UI and search performance plan

> **For agentic workers:** Use inline execution with focused independent agents under dispatching-parallel-agents; perform whole-change review before delivery.

**Goal:** Familiar video-client layout, restrained default purple dark palette, WiTube capitalization, richer working controls and faster repeated searches, install on the connected GM5Plus.
**Architecture:** Keep Kotlin/Compose, single Media3 service, existing package/signature/local library. Separate app shell/feed/search/library composables, share reusable icon buttons and video rows. Bound caches, avoid duplicate network operations and keep all heavy work off Main. No backend/secrets/new logo or cosmetic size target.
**Spec:** Current user request. Questions were explicitly waived earlier; settle routine design decisions directly. No proprietary UI assets/source copied.

## Independent ownership

- Search performance worker: feature/search, core/data cache/repository and tests, diagnostic files under .scaffold. Do not touch app UI or core/extractor. Measure existing search first; bounded caching/deduplication, local filters/sort/recent query UX. No parallel Gradle builds; coordinate test windows with root.
- Player worker: app/navigation/PlayerContent.kt, PlaybackControls.kt, new player-only components and optional additive hooks in app/VideoAppViewModel.kt. Familiar overlay transport/settings, share/save, description and up-next from supplied videos; no fake platform likes/subscriptions/comments. Do not touch root app shell, core/media/model/extractor.
- Root: purple theme, shared material icons, app shell/home/search/library components, name/version/icon removal, integration, builds/device verification/docs.

## Tasks

- [ ] Diagnose search latency; failing tests for cache/dedup/filter behavior, implement and verify.
- [ ] Restructure root app UI with top toolbar, search screen, category chips, conventional bottom navigation, compact search rows, overflow actions and library tabs.
- [ ] Purple theme by default, WiTube name only; remove prior custom logo. Use neutral purple Android launcher symbol, not a new brand logo.
- [ ] Improve player controls/actions and info panels, retain fullscreen/quality/speed/position behavior.
- [ ] Test and format, build same-package optimized-runtime variant, independent review, install/update device and exercise search/playback. Benchmark honestly.

Ruling: Runtime R8 optimization may stay, but APK size is not a success criterion and no additional size-reduction work is planned.
Ruling: Filters/sorts apply to loaded results and must be labeled accurately. Do not present local actions as server-backed likes, platform subscriptions or account features. Account features, uploads/live broadcasting, monetization and complete platform parity are outside this bounded iteration.
