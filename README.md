# LinkPilot

Native Android client for self-hosted Shlink URL shortener instances.

> **Project status:** EP0–EP6 implementation is present; the 1.0.0 audit plan is consolidated. P0 verification and the signed release-artifact proof remain open.

## Project documentation

- [Audit report and phase status](docs/AUDIT-REPORT.md)
- [Central 1.0.0 audit and remediation plan](docs/RELEASE-1.0.0-REMEDIATION-PLAN.md)
- [Phase 7.7 – P1 audit](docs/PHASE-7.7-P1-AUDIT.md)
- [Phase 7.8 – WP-05 implementation](docs/PHASE-7.8-WP05-IMPLEMENTATION.md)
- [Release Readiness Audit 1.0.0](docs/RELEASE-READINESS-AUDIT.md)
- [Security & Privacy Audit 1.0.0](docs/SECURITY-PRIVACY-AUDIT.md)
- [Audit findings and remediation plans](docs/AUDIT-FINDINGS.md)
- [Audit roadmap](docs/AUDIT-ROADMAP.md)
- [Audit test matrix](docs/AUDIT-TEST-MATRIX.md)
- [EP0 – Repository baseline](docs/EP0-BASELINE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Technical specification](docs/TECHNICAL-SPECIFICATION.md)
- [EP2 – Android foundation](docs/EP2-IMPLEMENTATION-BASELINE.md)
- [EP3 – Server connections and security](docs/EP3-IMPLEMENTATION-PLAN.md)
- [EP4 – Short URL management plan](docs/EP4-IMPLEMENTATION-PLAN.md)
- [EP4 – Shlink API contract](docs/EP4-API-CONTRACT.md)
- [EP6 – UI/UX redesign](docs/EP6-UI-UX-REDESIGN.md)
- [Manual signed DEBUG APK](docs/DEBUG-BUILD.md)
- [Manual signed Release APK](docs/RELEASE-BUILD.md)
- [Architecture Decision Records](docs/adr/README.md)
- [Lessons learned and engineering rules](docs/LESSONS-LEARNED.md)

## Implemented capabilities

- Save and manage multiple Shlink connection profiles
- Securely store API keys
- Test server connectivity and API credentials
- Create, browse, search, filter, edit and delete short URLs
- Browse domains and tags
- Dashboard and adaptive Compose layouts
- Dark-first LinkPilot design
- Cached asynchronous webpage snapshots in Short URL cards
- Adaptive launcher icon with monochrome layer

## Development status

EP0 recorded the repository baseline, EP1 documented the architecture, EP2 established the Android/Gradle foundation, EP3 implemented secure per-key connection profiles and authenticated Shlink connection checks, and EP4 added profile-isolated Short URL management. EP6 introduced the redesigned navigation and dark UI. The current audit validates implementation, security, navigation, API behavior, tests, documentation, and release assets. Features such as analytics, QR generation and sharing remain future scope unless explicitly planned in a later phase. Light and dark appearance are available; the visual system remains dark-first.

## Build workflows

- **Android CI:** automatically validates pushes to `main` with JVM unit tests, lint, and DEBUG-/Release-APK assembly. No emulator or Android instrumentation tests are run.
- **Manual DEBUG APK:** a separate workflow, started only with GitHub Actions → Actions → Manual DEBUG APK → Run workflow. It signs and publishes the APK as a downloadable artifact. See [the setup guide](docs/DEBUG-BUILD.md).
- **Manual Release APK:** a separate manually triggered workflow creates a signed Release APK artifact; it does not automatically publish a GitHub Release or upload to a store. See [the release build guide](docs/RELEASE-BUILD.md).

## Technology

- Kotlin
- Jetpack Compose and Material 3
- Gradle Kotlin DSL
- Layered architecture with domain/data separation

The pinned toolchain and build instructions are documented in [EP2](docs/EP2-IMPLEMENTATION-BASELINE.md).

## App icon assets

The launcher uses the supplied LinkPilot LP artwork over the supplied dark full-bleed background. The same foreground artwork and proportions are used for the Play Store master delivered in the LinkPilot Android assets package. The Play Store master is a square full-bleed image with no white surround or pre-rounded outer corners. Android launchers may apply their own device-specific mask.

- Adaptive launcher layers: `app/src/main/res/drawable-nodpi/`
- Adaptive launcher declaration: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Play Store master: `play-store-icon-512.png` in the supplied asset ZIP.

## License

See [LICENSE](LICENSE).
