# LinkPilot

Native Android client for self-hosted Shlink URL shortener instances.

> **Project status:** EP2 Android foundation is in place. Shlink feature implementation has not started.

## Project documentation

- [EP0 – Repository baseline](docs/EP0-BASELINE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Technical specification](docs/TECHNICAL-SPECIFICATION.md)
- [EP2 – Android foundation](docs/EP2-IMPLEMENTATION-BASELINE.md)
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

EP0 recorded the repository baseline, EP1 documented the architecture, and EP2 established the Android/Gradle foundation and initial Compose shell. The product name **LinkPilot**, per-API-key connection profiles and Application ID `xyz.maralex.linkpilot` are confirmed. Shlink API integration and product features are not implemented yet.

## Technology direction

- Kotlin
- Jetpack Compose and Material 3
- Gradle Kotlin DSL
- Layered architecture with domain/data separation

The pinned toolchain and build instructions are documented in [EP2](docs/EP2-IMPLEMENTATION-BASELINE.md).

## License

See [LICENSE](LICENSE).
