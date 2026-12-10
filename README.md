# LinkPilot

Native Android client for self-hosted Shlink URL shortener instances. Manage short URLs, domains and tags from your phone, with per-profile API keys stored in the Android Keystore.

Current version: 1.0.0 (`versionCode = 2`).

## Contents
- [Features](#features)
- [Requirements](#requirements)
- [Installation](#installation)
- [Configuration](#configuration)
- [Security](#security)
- [Usage](#usage)
- [Workflows](#workflows)
- [Development and releases](#development-and-releases)
- [Documentation](#documentation)
- [License](#license)

## Features
- Multiple Shlink connection profiles; each profile keeps its own server URL and API key.
- Create, browse, search, filter, edit and delete short URLs; browse domains and tags.
- Detail screen per short URL with visit statistics, tags and metadata.
- Visit history per short URL (last visit and visits per day for the last 7 days, without bots) and a weekly top-links section on the dashboard.
- Offline QR codes for short URLs (generated locally with ZXing); share, enlarge and save as PNG to the gallery.
- Shorten links from any app via the Android share menu; the new short URL opens directly with QR code, copy and share actions.
- Copy buttons for short URLs and target URLs.
- Adjustable font size (Compact / Standard / Large), persisted per device.
- Dark and light appearance, following the system setting.
- German and English interface.
- Dashboard with cached webpage snapshots in short URL cards.
- Automatic update check against GitHub Releases on app start (with a notice and a link to the release).
- Adaptive launcher icon.

## Requirements
- Android 8.0 (API 26) or newer.
- A self-hosted Shlink instance (REST API v3) and an API key for it.
- To build from source: JDK 21, Android SDK with API 36 platform and build-tools 36.0.0, Gradle 9.3.1.

## Installation

### Install the release APK

Download the signed APK from the latest GitHub Release (APK + SHA256SUMS). Verify the checksum, then install it on your phone.

### Install a debug APK for testing

1. Actions → **Manual Debug APK** → Run workflow on `main`.
2. Download the `linkpilot-debug-<run number>` artifact (kept 14 days).
3. Install it on a physical Android device.

See [the debug build guide](docs/DEBUG-BUILD.md).

### Build from source

```bash
git clone https://github.com/maralexofficial/shlink-android-app.git
cd shlink-android-app
./gradlew assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`. A local build is unsigned unless the `LINKPILOT_*` signing secrets are present (see [the release build guide](docs/RELEASE-BUILD.md)).

## Configuration

Create a Shlink profile in the app (setup wizard on first start, or profile management afterwards):

1. Enter the server URL (for example `https://s.maralex.xyz`) and the API key.
2. Test the connection; the app checks server reachability and the credentials.

API keys are stored in the Android Keystore, never in plain text. Profiles are isolated: each profile uses only its own server and key.

## Security
- API keys are stored in the Android Keystore (AES-256-GCM), bound to the profile ID. No plaintext fallback.
- HTTPS only; plain HTTP servers are rejected.
- `allowBackup=false`: app data is excluded from Android backups.
- No API keys, keystore files or passwords in the repository, in chat messages or in build logs.
- DEBUG and Release builds deliberately share one protected keystore (maintainer decision, 2026-11-29). DEBUG artifacts are test artifacts and must not be distributed as releases.
- Known gap: no certificate pinning and no `networkSecurityConfig` yet.

## Usage
- **Dashboard:** overview of your short URLs with webpage snapshots.
- **Short URLs:** search, filter by tag or domain, and page through results.
- **Detail screen:** tap a short URL for visits, tags, metadata, edit and delete.
- **QR code:** open the QR code for a short URL, tap to enlarge, or share it.
- **Copy:** copy the short URL or the target URL with one tap.
- **Settings:** appearance, app language, font size and about/version info.

## Workflows
- **Android CI:** runs on every push to `main` — JVM unit tests, lint, and DEBUG/Release APK assembly. No emulator or instrumentation tests.
- **Manual Debug APK:** manually triggered workflow that signs and publishes a debug APK as a downloadable artifact (14 days). See [the debug build guide](docs/DEBUG-BUILD.md).
- **Release:** tag-driven. Push a tag `vX.Y.Z` (or run the workflow manually with a `release_tag` input) to run unit tests and lint, build the signed release APK, verify it, and publish a GitHub Release with the APK and `SHA256SUMS`. See [the release build guide](docs/RELEASE-BUILD.md).

## Development and releases

Toolchain: Kotlin 2.2.10, Jetpack Compose + Material 3, Android Gradle Plugin 9.1.1, Gradle 9.3.1, JDK 21. Modules: `:app`, `:core:domain`, `:core:data`, `:core:designsystem`.

Run the checks:

```bash
./gradlew --no-daemon test lint assembleDebug assembleRelease
```

Releases are tag-driven. Ordinary pushes to `main` do not publish a release. Before a release:

- Increase `versionCode` strictly monotonically and set `versionName` in `app/build.gradle.kts`.
- Update the version string in `app/src/main/assets/locales/de/settings.json` and `app/src/main/assets/locales/en/settings.json` to match.
- Create the tag `v` + `versionName` on `main` (tags are never moved). The release workflow checks that the tag matches `versionName` and aborts otherwise.

Current version: `versionCode = 2`, `versionName = "1.0.0"`. The first tag-driven release run (`v1.0.0`) is still pending.

## Documentation
- [Architecture](docs/ARCHITECTURE.md)
- [Technical specification](docs/TECHNICAL-SPECIFICATION.md)
- [Shlink API contract](docs/EP4-API-CONTRACT.md)
- [Improvements: detail screen, feedback, QR, font sizes](docs/IMPROVEMENTS.md)
- [Release APK and signing](docs/RELEASE-BUILD.md)
- [Manual signed DEBUG APK](docs/DEBUG-BUILD.md)
- [Security & privacy audit](docs/SECURITY-PRIVACY-AUDIT.md)
- [Audit report and phase status](docs/AUDIT-REPORT.md)
- [Lessons learned and engineering rules](docs/LESSONS-LEARNED.md)
- [Architecture Decision Records](docs/adr/README.md)

## License

MIT. See [LICENSE](LICENSE).
