# LinkPilot

Native Android client for self-hosted Shlink URL shortener instances.

> **Project status:** Planning and architecture phase. No Android application implementation exists yet.

## Project documentation

- [EP0 – Repository baseline](docs/EP0-BASELINE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Technical specification](docs/TECHNICAL-SPECIFICATION.md)
- [Architecture Decision Records](docs/adr/README.md)

## Planned capabilities

- Save multiple API credentials, each with its own display name and Shlink server URL
- Manage multiple Shlink server instances and multiple keys for the same instance
- Create, browse, edit and delete short URLs
- Manage tags and available domains
- Review visit statistics
- Share short URLs and generate QR codes locally

Each saved connection entry binds one API key to exactly one server URL and one user-defined name. The application connects directly to the configured Shlink instance through its REST API. No hosted account or project-operated backend is planned.

## Development status

The repository baseline was recorded in EP0. EP1 documents the proposed architecture, technical scope and decision records. The app name **LinkPilot** and the per-credential connection model have been confirmed. Other architecture proposals and product parameters remain subject to review.

Implementation will start only after the relevant phase is explicitly approved.

## Technology direction

- Kotlin
- Jetpack Compose and Material 3
- Gradle Kotlin DSL
- Layered architecture with domain/data separation

Exact toolchain and dependency versions will be selected when the Android project foundation is implemented.

## License

See [LICENSE](LICENSE).
