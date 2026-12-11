# Native Android scaffold

Approved scope: build configuration and empty Kotlin placeholders only. No network
requests, playback, encryption, authentication implementation, or product screens.

Use the requested app, eleven core and six feature modules, with eight convention
plugin IDs. Common, model and innertube are JVM-only. InnerTube can depend only on
common, Ktor client core, serialization and coroutines. Features depend only on
core modules. The app aggregates features.

Use current stable versions from official repository metadata in one TOML catalog.
Mark unverified values with VERIFY. Use AGP built-in Kotlin, KSP2, JDK 17, API 37
(subject to SDK repository verification), minSdk 26, Compose and Material 3.

Brand restrictions apply to owned package names, app identity and user-facing text.
Approved exceptions: repository declarations, required third-party coordinates and
imports, and the README non-affiliation statement. No Play Services or trackers.

Architecture choice: compiled convention plugins instead of duplicated build
scripts. A second JVM-only convention project in the included build prevents
Android toolchain configuration during explicitly scoped JVM tasks. Android
configuration is the normal default; mixed task requests use the full build unless
the caller explicitly selects -PjvmOnly=true.

An empty typed navigation destination keeps the placeholder app launchable.
Session, networking, persistence and media factories expose signatures only.
The namespace/application ID are read from app.namespace in gradle.properties;
owned Kotlin source packages remain explicit and require refactoring when renamed.

Verification: structural dependency checks, XML/TOML parsing, wrapper checksum,
JVM build without SDK, Android assembleDebug when tools can be installed. Anything
not executed or blocked must be reported as unverified.
