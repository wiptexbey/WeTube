# WiTube approved implementation plan

> **For agentic workers:** Execute approved tasks with independent module ownership, meaningful tests, root integration and independent final review. No device/ADB/install actions.

Approved by user 2026-11-02. Implement familiar Android YouTube-style navigation
(Home, Shorts, Subscriptions, You), dark purple default, WiTube name, no new logo.
Keep native Kotlin/Compose/Media3, direct device requests, no developer backend,
embedded secrets, GMS, proprietary source/assets or cosmetic APK-size goal.

## Deliverables

- Search: typed video/channel/playlist results, cancellable suggestions/recent queries,
  source-supported filters, 16-page/2-minute cache, single-flight duplicate requests,
  separate cold/hit measurements. IO and initialization off Main.
- Browse: public feed, channel video/Shorts/live tabs, public playlists, comments/replies,
  real description/chapters/captions/audio metadata and related videos.
- Library: Room v1 migration preserving videos/history; local follows, notifications,
  playlists CRUD/ordered entries, progress, import/export, downloads queue/pause/resume
  and offline playback of supported non-DRM VOD. Never represent local actions as
  authenticated platform writes. Channel update notifications opt-in.
- Playback: one service-owned player, persistent real queue/reorder/remove/next/previous,
  repeat/shuffle/autoplay OFF default, sleep timer, PiP, zoom/fit, captions/language,
  background ON default with separate audio when possible and exact resume.
- System media controls: metadata, play/pause, +/-10 sec, queue previous/next, supported
  scrubber, trusted controllers, headset/audio-focus behavior and clean stop.
- SponsorBlock: read-only 4-character SHA-256 prefix endpoint, sponsor category only
  initially, fail open/no playback blocking, toggle/undo, no viewing telemetry/posts.
- Research report only: real account writes/sync, personal recommendations, uploads,
  broadcasting, paid/membership features and GMS-free Cast. No fake working buttons.

## Ownership and contracts

Content worker: core/extractor, additive models in core/model/Video.kt and Browse.kt,
core/data repository/BrowseRepository/cache, feature/search + tests. Do not edit build
scripts (root owns), database, media, app. Default-added model fields preserve callers.
VideoItem: channelUrl?, isShort/isLive=false, publishedText?. PlaybackPlan: description,
relatedVideos, subtitles, chapters, channelUrl, isLive with defaults. AudioTrack optional
language/label/id fields. BrowseRepository exposes State-independent suspending paged
search/feed/channel/tab/playlist/comments/replies/suggestions APIs and data classes.

Library worker: core/database, NEW core/data/library and core/data/download files/tests,
backup codec and local notifications worker. Do not edit content repository, core/model,
media, app/build scripts. Expose LocalLibrary @Singleton with Flow follows/playlists/
downloads/notifications, suspend CRUD and progress/queue methods. Download only a
supported muxed MP4 URL first; unsupported tracks produce explicit error, not silent
files. Native downloads and persisted offline metadata; no broad storage permission.
Inform root of interfaces early. Foreground/persistent work requirements must be handled.

Playback worker: core/media, MainActivity + VideoAppViewModel and existing player UI
files (PlayerContent/PlaybackControls/FullscreenMode), new media tests. Do not edit
core models/extractor/database, app navigation host, root feed screens/build scripts.
Coordinate model/API additions via root. Root owns shell, integration and build scripts.

## Execution

- [ ] Restore/complete existing RED search/cache tests.
- [ ] Implement content, library and playback deliverables in independent scopes.
- [ ] Integrate shell, complete functional controls and compile all modules.
- [ ] Run unit/migration checks, desktop live probes, formatting, debug/runtime build.
- [ ] Review/fix, write research and verification reports; no phone checks or installs.

Do not run Gradle concurrently: request a test window from root. Tests/build caches
allowed; no device access. No completion claims without actual evidence. Any unavailable
device/runtime checks must say **doğrulanmadı**. Existing 0.2 install is untouched.
