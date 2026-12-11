# Device-only Android video client

User authorized direct execution without further questions. Extend the existing
Kotlin/Compose scaffold into a usable first video client. No developer backend,
developer API secrets, embedded .env configuration, analytics, or account login.

Architecture: retain Compose/Material 3, Hilt and Media3. Add core:extractor with
the verified stable NewPipeExtractor artifact behind our own Kotlin interface;
do not copy upstream app/source implementations. This newly authorized functional
scope replaces the scaffold-only no-JS restriction: the library brings Rhino and
requires tightly scoped JitPack plus Android NIO desugaring. Leave core:innertube
SDK-independent and independent of the GPL adapter, preserving its dependency rule.

Domain: VideoItem, SearchPage, VideoTrack/AudioTrack, PlaybackPlan and stream
selection with a default 720p cap. A video-only track requires an audio companion.
Normalize public watch/shorts/short-link URLs in core:innertube; reject unrelated
hosts and unsupported IDs. Signed stream URLs are transient and never persisted.

Data: Room stores only canonical video metadata, saved state and watch history on
the device. Extractor operations run off the UI thread with bounded concurrency,
network timeouts and cancellable calls. Pagination handles are bounded in memory.

UI: home/discovery with topic chips, search input accepting text or video links,
paginated video results, saved/history library, settings/info, player with native
Compose surface and controls, and a mini player across screens. Clear loading,
empty, unavailable and retry states. Features depend only on core modules.

Playback: one lazy MediaController and one service-owned ExoPlayer/MediaSession.
Merge separate audio/video sources, support HLS, preserve position on quality
changes, and release resources on stop. Use a bounded streaming cache. No autoplay
on app launch, no account credentials, no externally hosted proxy or Piped backend.

Performance is a design goal, not a measured claim: bounded lists/cache, stable
keys, small thumbnail requests, no blocking main-thread work, service player reuse,
and progress updates isolated from video lists. Real-device benchmarks remain due.

Acceptance: meaningful JVM tests for URL safety and stream/audio selection; Android
unit tests for request cancellation/stale search results; debug and shrunk release
builds; live extraction smoke check when network permits. Report any unverified
device/network behavior. Prepare GitHub-friendly ignores, build CI and notices;
do not publish or create a remote repository in this turn.
