# LinkPilot

Native Android client for self-hosted Shlink URL shortener instances.

> **Project status:** EP4 – Short-URL-Verwaltung wird final qualitätsgesichert.

## Project documentation

- [EP0 – Repository baseline](docs/EP0-BASELINE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Technical specification](docs/TECHNICAL-SPECIFICATION.md)
- [EP2 – Android foundation](docs/EP2-IMPLEMENTATION-BASELINE.md)
- [EP3 – Server connections and security](docs/EP3-IMPLEMENTATION-PLAN.md)
- [EP4 – Short URL management plan](docs/EP4-IMPLEMENTATION-PLAN.md)
- [EP4 – Shlink API contract](docs/EP4-API-CONTRACT.md)
- [Manual signed DEBUG APK](docs/DEBUG-BUILD.md)
- [Architecture Decision Records](docs/adr/README.md)
- [Lessons learned and engineering rules](docs/LESSONS-LEARNED.md)

## Planned capabilities

- Save multiple API credentials, each with its own display name and Shlink server URL
- Manage multiple Shlink server instances and multiple keys for the same instance
- Create, browse, edit and delete short URLs
- Manage tags and available domains
- Review visit statistics
- Share short URLs and generate QR codes locally

Each saved connection entry binds one API key to exactly one server URL and one user-defined name. The application connects directly to the configured Shlink instance through its REST API. No hosted account or project-operated backend is planned.

## Development status

EP0 recorded the repository baseline, EP1 documented the architecture, and EP2 established the Android/Gradle foundation. EP3 implements secure per-key connection profiles and authenticated Shlink connection checks. EP4 adds profile-isolated Short URL listing, pagination, search, domain/tag filters, creation, details, editing, and confirmed deletion. Analytics remains planned for a later phase.

## Build workflows

- **Android CI:** automatically validates pushes to `main` with unit tests, lint, and Android debug compilation/assembly. Emulator-based instrumentation tests are kept separate because the GitHub-hosted Linux runner used here lacks the required hardware acceleration.
- **Manual DEBUG APK:** a separate workflow, started only with GitHub Actions → Actions → Manual DEBUG APK → Run workflow. It signs and publishes the APK as a downloadable artifact. See [the setup guide](docs/DEBUG-BUILD.md).

## Technology direction

- Kotlin
- Jetpack Compose and Material 3
- Gradle Kotlin DSL
- Layered architecture with domain/data separation

The pinned toolchain and build instructions are documented in [EP2](docs/EP2-IMPLEMENTATION-BASELINE.md).

## License

See [LICENSE](LICENSE).
