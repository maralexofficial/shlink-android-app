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
| [0004](0004-credential-security.md) | API-Key-Schutz und HTTPS | Proposed |
| [0005](0005-direct-shlink-rest-api.md) | Direkte Shlink REST API Integration | Proposed |
| [0006](0006-linkpilot-product-name.md) | Produktname LinkPilot | Accepted |
| [0007](0007-api-key-connection-profiles.md) | Ein Verbindungsprofil pro API-Key | Accepted |
| [0008](0008-application-id.md) | Application ID `xyz.maralex.linkpilot` | Accepted |
| [0009](0009-android-build-baseline.md) | Android-Buildbasis und Toolchain | Accepted |

ADRs 0001–0003 dokumentieren die angenommene App- und Modularchitektur. ADRs 0006–0009 halten bestätigte Produkt- und Buildentscheidungen fest. ADRs 0004–0005 bleiben bis zur Umsetzung der Sicherheits- und API-Schicht Proposed.
