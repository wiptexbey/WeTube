<div align="center">
  <img src="docs/assets/wetube-logo.svg" width="112" height="112" alt="WeTube logo" />
  <h1>WeTube</h1>
  <p>A free, open-source video client for Android.</p>
  <p>Watch videos, listen in the background, save content offline, and make the experience your own.</p>
  <p>
    <a href="https://github.com/wiptexbey/WeTube/releases/latest/download/WeTube-1.0.apk"><img src="docs/assets/download-apk.svg" width="248" height="68" alt="Download WeTube APK" /></a>
    <a href="https://github.com/wiptexbey/WeTube/releases/latest/download/app.revanced.android.gms-250932004-signed.apk"><img src="docs/assets/get-gmscore.svg" width="248" height="68" alt="Get ReVanced GmsCore for optional account sign-in" /></a>
  </p>
  <p><strong>Start with WeTube.</strong> GmsCore is only needed if you want to connect an online account.</p>
  <p>
    <a href="https://github.com/wiptexbey/WeTube/releases">All releases</a> ·
    <a href="#getting-started">Getting started</a> ·
    <a href="#features">Features</a> ·
    <a href="#privacy-and-security">Privacy</a> ·
    <a href="LICENSE">GPL-3.0-only</a>
  </p>
</div>

## Features

| Area | What you can do |
| --- | --- |
| **Video playback** | Choose available quality up to 1080p, change playback speed, use fullscreen or picture-in-picture, and continue listening in the background. |
| **Discover** | Browse recommendations, search videos and channels, explore music and gaming filters, or spin Roulette to discover something to watch. |
| **Your library** | Keep watch history, resume videos, manage liked videos, save Watch Later items, and organize playlists. |
| **Downloads** | Select video quality, choose video or audio downloads, manage download progress, and use supported subtitles offline. |
| **Subtitles** | Choose a language and customize the font, size, colors, background, and opacity. |
| **Sponsor skipping** | Skip community-marked sponsor segments with SponsorBlock. A short notice includes a separate undo button. |
| **Profiles** | Create a local profile with a name and picture, or optionally connect an online account through GmsCore. |
| **Appearance** | Choose themes, create a custom background color, use AMOLED mode, and adjust supported navigation preferences. |
| **Playback tools** | Manage the queue, use a sleep timer, control playback from notifications, and inspect your local viewing analytics. |

No advertising SDK, banner ads, developer-operated playback server, or paid subscription is built into WeTube. SponsorBlock depends on community submissions; not every sponsored segment is marked.

## Getting started

### 1. Install WeTube

Choose **Download WeTube** above to download the latest APK directly. Open the file and, if Android asks, allow installation from the app you used to download it. Launch WeTube and start watching; an online account is optional.

### 2. Connect an account, only if you want to

Choose **Download GmsCore**, install it, and complete account setup. Then return to WeTube's account section and connect through GmsCore. You can skip this step and use a local profile instead.

### Prefer the Assets list?

Open the [latest release](https://github.com/wiptexbey/WeTube/releases/latest) and scroll to **Assets** at the bottom. Select the file for the step you need:

| File | What it is for |
| --- | --- |
| [`WeTube-1.0.apk`](https://github.com/wiptexbey/WeTube/releases/latest/download/WeTube-1.0.apk) | The WeTube application. Start here. Current release: **1.0, build 33**. |
| [`app.revanced.android.gms-250932004-signed.apk`](https://github.com/wiptexbey/WeTube/releases/latest/download/app.revanced.android.gms-250932004-signed.apk) | Optional ReVanced GmsCore, standard device build. Install separately for account sign-in. |
| `*.sha256` | Checksums for checking download integrity; these are not applications. |
| `GmsCore-LICENSE.txt` | The upstream GmsCore license. |
| **Source code (zip / tar.gz)** | WeTube source archives; choose the APK above to install the app. |

The GmsCore APK is an unchanged copy of the [official ReVanced release](https://github.com/ReVanced/GmsCore/releases/tag/v0.3.13.2.250932), verified against its upstream SHA-256 digest. Its [source code and notices](https://github.com/ReVanced/GmsCore/tree/v0.3.13.2.250932) remain available upstream. For Huawei devices, use the Huawei variant from the [official downloads](https://github.com/ReVanced/GmsCore/releases/latest).

**Updating:** install a newer official release over your existing installation. Official updates use the same signing certificate. Keep the app installed to retain its local data; a differently signed APK cannot replace the official build directly.

The release page includes a **SHA-256 checksum** alongside the APK so you can check the downloaded file's integrity.

## Accounts and GmsCore

GmsCore is an **optional, separately installed component** for online account access. It is not bundled into the WeTube APK.

| Local profile | Connected online account |
| --- | --- |
| Choose a name and profile picture. | Select an account through GmsCore. |
| Keep local history, likes, saved items, and playlists. | Access supported account-backed subscriptions, library items, and interactions. |
| Local actions remain inside WeTube. | Supported actions are sent to the source service when the session has permission. |

To connect:

1. Use **Download GmsCore** above or choose it from our [release Assets](https://github.com/wiptexbey/WeTube/releases/latest). The [official upstream download](https://github.com/ReVanced/GmsCore/releases/latest) is also available.
2. Install it and complete account setup on your device.
3. Return to WeTube, open the account section, and choose the GmsCore sign-in option.
4. Complete any permission or additional verification requested on the device.

Account access depends on the provider, session permissions, and changes made by the source service. GmsCore installation does not guarantee that every account operation will be available.

## Player and everyday controls

- Use fullscreen, the floating player, or picture-in-picture to keep watching while navigating.
- Use playback notifications for play/pause and previous/next controls when a queue is available.
- Select subtitles with the player shortcut and adjust their appearance in settings.
- Save a video or add it to a playlist without leaving the player.
- Use the download menu to choose the format and available quality.
- When a sponsor segment is skipped, **Sponsor segment skipped** appears briefly with a dedicated **Undo** button. The notice stays visible for three seconds.

## Recommendations and supported interactions

WeTube combines content returned by the source service with local preferences and viewing signals. It does not reproduce or claim access to YouTube's proprietary recommendation algorithm. Available suggestions depend on the account, network, and content sources.

Video comments and community posts can be browsed. Supported video comment posting depends on the connected session. Community-post likes, poll voting, and posting likes or replies to other comments are currently disabled. Unsupported operations are not presented as successful account actions.

Streams and quality choices depend on the video and the formats available from the source. DRM-protected, restricted, removed, or otherwise unavailable content may not play. Changes in upstream services can affect playback and account features.

## Privacy and security

- **No developer backend:** content requests go from your device to the relevant content services and CDNs.
- **Local storage:** local profiles, preferences, history, and offline files are stored on the device.
- **Optional sign-in:** use the app without linking an online account.
- **Incognito mode:** browsing and watching in this mode are not added to the app's local history. This does not hide network requests from content providers.
- **SponsorBlock privacy:** lookups use a video-ID hash prefix rather than sending the full ID in the request path.
- **Private build material stays private:** `.env` files, local configuration, account exports, signing keystores, and private keys are excluded from the source release.

Never attach passwords, cookies, session tokens, API keys, or signing files to a public issue. See the [privacy document](docs/PRIVACY.md) for the current data-handling details.

## Build from source

The project uses **Kotlin**, **Jetpack Compose**, **Media3**, **Room**, and **Hilt**, with an on-device [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) integration.

### Tools

- JDK 21 with `JAVA_HOME` configured. Application bytecode targets JVM 17.
- Android Studio or the Android SDK command-line tools.
- The SDK platform and build tools matching the checked-in version catalog and build configuration.
- Internet access to resolve dependencies on a fresh checkout.

Set the SDK location with `ANDROID_HOME` or an untracked `local.properties` file. All dependency and plugin versions are recorded in [`gradle/libs.versions.toml`](gradle/libs.versions.toml); check any `VERIFY` notes before changing the toolchain.

### Debug build

```bash
git clone https://github.com/wiptexbey/WeTube.git
cd WeTube
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`. Debug APKs are written to `app/build/outputs/apk/debug/`.

### Release build

Run debug tests and release generation in separate Gradle invocations:

```bash
./gradlew :app:kspReleaseKotlin --rerun :app:compileReleaseJavaWithJavac --rerun :app:assembleRelease --max-workers=2 --no-parallel --no-daemon '-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8'
```

Release builds use `dev.wetube.app`; development builds use a separate application ID. A release build without private signing configuration produces an unsigned APK. You do not need the maintainer's signing key to build your own version.

Keep signing credentials outside the repository. See [release preparation](docs/RELEASE.md) for signing configuration, verification commands, and device acceptance checks. The [GitHub Actions template](docs/ci/android.yml) is supplied as documentation and is not enabled automatically.

### Tests

```bash
./gradlew :app:testDebugUnitTest :feature:search:testDebugUnitTest :core:common:test :core:model:test :core:innertube:test :core:data:testDebugUnitTest :core:media:testDebugUnitTest :core:extractor:testDebugUnitTest :core:ui:testDebugUnitTest
python3 scripts/verify_migrations.py
```

Optional live-source checks require network access. A successful local build does not establish that every service integration works on every device. Recorded checks and untested areas are listed in [release verification](docs/release-verification.md). Some technical documents are currently maintained in Turkish.

## Project structure

| Directory | Purpose |
| --- | --- |
| `app` | Application entry points, navigation, account integration, and assembled screens. |
| `core/common`, `core/model`, `core/innertube` | Shared JVM code and content protocol boundaries. |
| `core/extractor` | On-device stream extraction. |
| `core/data`, `core/database`, `core/datastore` | Repositories, local persistence, and settings. |
| `core/media` | Playback service, media session, queue, subtitles, and SponsorBlock. |
| `core/ui` | Shared UI components, artwork handling, and loading states. |
| `feature` | Feature modules, including search and its state management. |
| `build-logic` | Gradle convention plugins. |

## Feedback and contributions

[Report an issue](https://github.com/wiptexbey/WeTube/issues) with the app version, device details, steps to reproduce, and the error you see. Remove personal account information from screenshots and logs.

For code changes, open a pull request with a focused description and relevant checks. Keep private credentials out of commits and preserve the project's license and third-party notices.

## License and acknowledgements

**WeTube is licensed under [GNU General Public License v3.0 only](LICENSE) (`GPL-3.0-only`).**

You may use, study, modify, and redistribute it under that license. Redistribution must preserve the applicable license, notices, and corresponding-source obligations.

WeTube uses open-source components including [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), [AndroidX Media3](https://github.com/androidx/media), and [SponsorBlock](https://github.com/ajayyy/SponsorBlock). Dependencies retain their own licenses; see [third-party notices](THIRD_PARTY_NOTICES.md) and [license texts](LICENSES).

WeTube is an independent project and is not affiliated with or endorsed by Google, YouTube, ReVanced, or the microG project.
