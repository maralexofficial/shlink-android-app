# LinkPilot – Architektur

**Phase:** EP1–EP4 – Architektur und implementierte Short-URL-Verwaltung  
**Status:** Architektur-Basis für die Implementierung; Entscheidungen siehe ADRs  
**Stand:** 2026-11-25

## 1. Ziel und Leitlinien

LinkPilot wird ein nativer Android-Client für selbst gehostete Shlink-Instanzen. Die App kommuniziert direkt mit deren REST-API. Es gibt keinen eigenen Vermittlungsserver und keine Pflicht zu einem Cloudkonto.

Leitlinien:

- Native Android-App mit Kotlin und Jetpack Compose.
- Klare Trennung von UI, Anwendungslogik, Domänenmodell und Netzwerk-/Persistenzdetails.
- Mehrere gespeicherte API-Zugangseinträge; jeder Eintrag bindet einen Namen, eine Server-Basis-URL und genau einen API-Key.
- Mehrere API-Keys für denselben Server sowie mehrere Server werden unterstützt.
- API- und versionsbewusst statt Annahmen über eine einzelne Serverinstallation.
- API-Schlüssel lokal schützen; keine Zugangsdaten in Logs, Crashmeldungen oder Backups offenlegen.
- Offline- und Fehlerzustände explizit darstellen; keine stillschweigend veralteten Daten als aktuell ausgeben.
- Kleine, testbare Features und dokumentierte Architekturentscheidungen.
- Keine Telemetrie und kein Tracking durch die App standardmäßig.

## 2. Vorgeschlagener Technologie-Stack

| Bereich | Festlegung |
| --- | --- |
| Sprache | Kotlin |
| UI | Jetpack Compose |
| Design | Material 3 |
| Architektur | Single Activity, MVVM/UDF |
| Asynchrone Arbeit | Kotlin Coroutines und Flow |
| Dependency Injection | Für EP2 noch nicht eingeführt; erneute Prüfung bei wachsendem Featureumfang |
| HTTP | Wird in EP3 ausgewählt; noch kein HTTP-Client im EP2-Scope |
| REST-Serialisierung | Wird in EP3 passend zum Shlink-API-Vertrag ausgewählt |
| Lokale Einstellungen | DataStore vorgesehen; noch nicht integriert |
| Geheimnisschutz | Android Keystore, AES-GCM-Verschlüsselung für gespeicherte API-Schlüssel |
| Navigation | Jetpack-Compose ModalNavigationDrawer mit globalen und instanzbezogenen Bereichen |
| Build | Gradle Kotlin DSL, Version Catalog, Gradle Wrapper 9.3.1 |
| Tests | JUnit, Coroutine-Test, MockWebServer/Fakes, Compose UI Tests |

Die EP2-Buildbasis pinnt JDK 21, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.2.10 und Compose BOM 2024.09.00 zentral im Version Catalog. Weitere Laufzeitbibliotheken werden erst mit ihrem jeweiligen Feature eingeführt.

## 3. Modulgrenzen

Eingerichtete Gradle-Struktur:

```text
:app
:core:domain
:core:data
:core:designsystem
```

### :app

- Android Application, Manifest und App-Einstieg.
- App-weiter Modal-Navigation-Drawer mit globaler und instanzbezogener Navigation.
- First-Run-Setup, das bei fehlenden Profilen automatisch angezeigt wird.
- App-weite Einstellungen unabhängig vom aktiven Shlink-Profil.
- Feature-Präsentation und ViewModels.
- Dependency-Injection-Komposition.
- Screens für Instanzverwaltung, Dashboard und Short URLs.

### :core:domain

- Plattformunabhängige Domänenmodelle.
- Repository-Interfaces.
- Use Cases und fachliche Regeln.
- Keine Android-, HTTP- oder Datenbankabhängigkeiten.

### :core:data

- Shlink REST API Client und DTOs.
- Mapping DTO ↔ Domain.
- Repository-Implementierungen.
- Verbindungsprofil- und Credential-Persistenz.
- Netzwerkfehler- und API-Kompatibilitätsbehandlung.

### :core:designsystem

- HEARO-orientiertes Material-3-Dark-Theme mit Navy-Flächen, Türkis/Grün-Akzent, Typografie und Shapes. Dark Mode ist zuerst umgesetzt und aktuell verbindlich aktiv.
- Wiederverwendbare UI-Komponenten.
- Einheitliche Lade-, Leer-, Fehler- und Bestätigungszustände.

Die Feature-Bereiche bleiben zunächst als fachlich getrennte Packages in :app organisiert. Zusätzliche Gradle-Module werden erst bei tatsächlichem Bedarf eingeführt; keine vorschnelle Modulzersplitterung.

## 4. Abhängigkeitsrichtung

```text
                 :app
                /  |  \
               v   v   v
       :core:domain  :core:data  :core:designsystem
              ^          |
              |__________|
       data implements domain ports
```

Verbindliche Regel: Domain kennt Data und Android nicht. Data implementiert Domain-Interfaces. UI greift nicht direkt auf Retrofit/OkHttp oder DataStore zu, sondern auf ViewModels und Use Cases.

## 5. Navigation und First-Run-Verhalten

- Beim ersten Start lädt die App die lokal gespeicherten Verbindungsprofile.
- Ohne gespeichertes Profil wird ein geführtes Setup zur Einrichtung der ersten Shlink-Instanz angezeigt.
- Das Setup speichert das Profil, prüft anschließend die authentifizierte Verbindung und ermöglicht bei nicht erreichbarem Server das spätere Fortfahren.
- Nach dem Setup ist ein klassischer Modal-Navigation-Drawer über das Hamburger-Menü erreichbar.
- Der globale Bereich enthält Instanz-Manager und App-Einstellungen.
- Bei ausgewählter Instanz wird der Drawer dynamisch um Dashboard, Short URLs, Domains, Tags und Instanzeinstellungen ergänzt.
- Domains und Tags besitzen eigenständige Verwaltungs-/Übersichtsscreens; die Auswahl eines Eintrags führt zur entsprechend gefilterten Short-URL-Liste.
- Domains sind über die API lesbar; ihre serverseitige Konfiguration erfolgt in Shlink. Tags werden durch Zuordnung zu Short URLs angelegt.
- Einstellungen sind app-weit und nicht an eine Instanz gebunden.
- Das aktive App-Theme ist zunächst ausschließlich Dark Mode und orientiert sich farblich an HEARO.

## 6. Laufzeit-Datenfluss

1. Compose Screen sendet eine Benutzeraktion an ein ViewModel.
2. ViewModel ruft einen Use Case auf.
3. Use Case verwendet ein Domain-Repository-Interface.
4. Data-Repository löst das explizit ausgewählte Verbindungsprofil auf und ruft den Shlink-API-Client mit dessen URL und API-Key auf.
5. DTOs werden in Domain-Modelle übersetzt.
6. Ergebnis oder fachlicher Fehler fließt über StateFlow zurück in den UI-State.
7. Compose rendert den neuen Zustand lifecycle-aware.

UI-State ist unveränderlich und enthält mindestens Ladezustand, Inhalt und darstellbaren Fehlerzustand. Benutzeraktionen laufen unidirektional; Composables enthalten keine Netzwerklogik.

## 7. Verbindungsprofile und API-Key-Modell

LinkPilot verwaltet eine Liste unabhängiger Verbindungsprofile. **Ein Profil entspricht genau einem API-Key-Zugang** und enthält:

- stabile lokale Profil-ID,
- frei wählbaren Anzeigenamen,
- normalisierte Shlink-Server-Basis-URL,
- genau einen API-Key als separates, verschlüsseltes Secret,
- optional erkannte Server-/API-Version und Fähigkeiten,
- Zeitstempel der letzten erfolgreichen Verbindung.

Mehrere Profile dürfen dieselbe Server-Basis-URL besitzen, wenn unterschiedliche API-Keys oder Rollen genutzt werden. So sind beispielsweise getrennte Einträge für Admin-, Read-only- oder Testzugänge derselben Shlink-Instanz möglich.

Der Nutzer wählt das aktive Profil explizit aus. Jede API-Anfrage, Listenansicht, Mutation und Statistikabfrage ist an die Profil-ID gebunden, nicht nur an die Server-URL. Das ist wichtig, weil verschiedene Keys desselben Servers unterschiedliche Berechtigungen besitzen können.

Serverdaten und Geheimnisse werden logisch getrennt gespeichert. API-Keys werden niemals im Klartext in DataStore, Logs, Exporten oder Diagnoseberichten abgelegt. Profilnamen und Server-URLs sind keine Secrets, können aber sensible Infrastrukturinformationen sein und werden nicht unnötig protokolliert.

Beim Löschen eines Profils werden nur lokale Profildaten und das zugehörige Secret gelöscht. Der API-Key auf dem Shlink-Server wird dadurch nicht widerrufen und serverseitige Short URLs werden nicht gelöscht.

## 8. Netzwerk- und API-Schicht

- Ausschließlich Shlinks REST API; keine direkte Datenbankverbindung.
- Authentifizierung über `X-Api-Key`.
- Jede API-Anfrage setzt `Accept: application/json`.
- Fehlerantworten nach `application/problem+json` werden strukturiert geparst.
- ISO-8601-Daten inklusive Offset werden als Zeitpunkt mit Zeitzoneninformation verarbeitet.
- API-Version und Endpunktpfade sind zentral gekapselt.
- Paging, Filter und Sortierung werden serverseitig genutzt, soweit der Endpunkt dies unterstützt.
- Zeitlimits, Verbindungsfehler und Serverfehler werden unterschieden.
- Keine automatischen Wiederholungen bei nicht-idempotenten Schreiboperationen.
- Mutationen erhalten klare Erfolgs-/Fehler-Rückmeldungen und gegebenenfalls eine Bestätigung.

## 9. Sicherheitsmodell

- HTTPS ist für die erste Version verpflichtend.
- Normale TLS-Zertifikatsprüfung; kein Trust-all und keine deaktivierte Hostnamenprüfung.
- Jeder gespeicherte API-Key wird separat mit einem Schlüssel aus Android Keystore und authentifizierter Verschlüsselung geschützt.
- Secrets werden nur bei Bedarf entschlüsselt und nicht in UI-State, SavedState, Logs oder Analytics gehalten.
- Kein Clipboard-Zugriff ohne bewusste Benutzeraktion.
- Keine App-Telemetrie standardmäßig.
- Netzwerkzugriffe nur zur Server-URL des ausgewählten Profils und ggf. bewusst ausgelösten Link-/Share-Aktionen.
- App-Backups dürfen keine entschlüsselbaren API-Schlüssel enthalten.
- Bei fehlender Keystore-Schlüsselverfügbarkeit (z. B. nach Geräte-/Sicherheitsänderungen) wird eine erneute Eingabe verlangt; keine schwache Fallback-Verschlüsselung.

## 10. Teststrategie

- Domain: reine Unit-Tests für Use Cases und fachliche Regeln.
- Data: Repository- und DTO-Mapping-Tests, HTTP-Vertragstests mit MockWebServer.
- Security: Tests für Verschlüsselung, Rotation/Invalidierung und Secret-Redaction.
- ViewModels: StateFlow-Zustände, Fehlerpfade, parallele Aktionen und Profilwechsel.
- UI: Navigation, Formvalidierung, Lade-/Fehler-/Leerzustände und kritische Flows.
- Integration: gegen eine definierte Shlink-Testinstanz, ohne echte Produktivschlüssel.
- CI: Format/Lint, Unit-Tests, Android-Lint und Debug-Build; Geräte-/UI-Tests soweit in CI stabil ausführbar.

## 11. Short-URL-Verwaltung (EP4)

- Short URLs werden über Shlink REST API v3 serverseitig paginiert geladen.
- Suche, Domain- und Tag-Filter werden als API-Parameter übergeben.
- Erstellen unterstützt Ziel-URL, optionalen Custom Slug, Domain, Titel und Tags.
- Details zeigen Besuche, Tags, Domain und verfügbare Gültigkeits-/Limit-Metadaten.
- PATCH ändert ausschließlich vom Shlink-Vertrag unterstützte Felder; Custom Slug und Domain bleiben read-only.
- Löschen erfordert eine UI-Bestätigung; Schreibrequests werden nicht automatisch wiederholt.
- ViewModel-Requests und Mutationen werden an die aktive Profil-ID gebunden; verspätete Antworten eines vorherigen Profils dürfen den aktuellen Zustand nicht überschreiben.

## 12. Bewusst nicht Teil der Architektur-Basis

- Kein eigener Backenddienst.
- Kein Account-/OAuth-System.
- Keine automatische API-Key-Erstellung oder -Verwaltung (Shlink verwaltet API-Keys serverseitig per CLI).
- Keine Echtzeit-Push-Infrastruktur als Voraussetzung.
- Keine automatische Synchronisation zwischen Geräten.
- Keine WebView-basierte Hauptoberfläche.
- Keine direkte QR-Code-API-Abhängigkeit von Shlink; QR-Erzeugung wird clientseitig geprüft und umgesetzt.

## 13. EP2-Buildbasis

- Application ID: `xyz.maralex.linkpilot`.
- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- JDK 21, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.2.10, Compose BOM 2024.09.00.
- Klartext-HTTP ist deaktiviert; App-Backups bleiben deaktiviert, bis ein Secret-sicheres Konzept vorliegt.
- Die Startoberfläche ist ein nicht-funktionaler Platzhalter. API- und Verbindungsfunktionen folgen in späteren Phasen.

## 14. Referenzen

- [Shlink REST API – Übersicht](https://shlink.io/documentation/api-docs/)
- [Shlink API Authentication](https://shlink.io/documentation/api-docs/authentication/)
- [Shlink API Error Management](https://shlink.io/documentation/api-docs/error-management/)
- [Shlink API Key Roles](https://shlink.io/documentation/api-docs/api-key-roles/)
- [Android Architecture Recommendations](https://developer.android.com/topic/architecture/recommendations)
- [Jetpack Compose BOM](https://developer.android.com/develop/ui/compose/bom)
- [EP0 Baseline](EP0-BASELINE.md)
- [Technische Spezifikation](TECHNICAL-SPECIFICATION.md)
- [Architecture Decision Records](adr/README.md)
