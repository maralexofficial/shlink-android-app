# Architecture Decision Records

Dieses Verzeichnis dokumentiert dauerhafte Architekturentscheidungen für LinkPilot.

## Statuswerte

- **Proposed** – Vorschlag, noch nicht verbindlich freigegeben.
- **Accepted** – verbindlich angenommen.
- **Superseded** – durch eine spätere ADR ersetzt.
- **Rejected** – bewusst verworfen.

ADRs werden fortlaufend nummeriert und nachträglich nicht inhaltlich umgeschrieben. Änderungen erfolgen über eine neue ADR.

## Index

| ADR | Thema | Status |
| --- | --- | --- |
| [0001](0001-native-kotlin-compose.md) | Native Android-App mit Kotlin und Compose | Accepted |
| [0002](0002-layered-modular-architecture.md) | Modulare Schichtenarchitektur | Accepted |
| [0003](0003-multi-server-profiles.md) | Mehrere Shlink-Serverprofile | Accepted |
| [0004](0004-credential-security.md) | API-Key-Schutz und HTTPS | Accepted |
| [0005](0005-direct-shlink-rest-api.md) | Direkte Shlink REST API Integration | Accepted |
| [0006](0006-linkpilot-product-name.md) | Produktname LinkPilot | Accepted |
| [0007](0007-api-key-connection-profiles.md) | Ein Verbindungsprofil pro API-Key | Accepted |
| [0008](0008-application-id.md) | Application ID `xyz.maralex.linkpilot` | Accepted |
| [0009](0009-android-build-baseline.md) | Android-Buildbasis und Toolchain | Accepted |

ADRs 0001–0009 dokumentieren angenommene Architektur-, Produkt- und Buildentscheidungen. ADRs 0004–0005 wurden mit der EP3-Implementierungsfreigabe angenommen.
