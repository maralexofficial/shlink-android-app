# LinkPilot – Architektur

**Phase:** EP1–EP6 – Architektur, Shlink-Verwaltung und Dark-UI-Redesign  
**Status:** Architektur-Basis; EP6-Implementierung und CI-Abnahme in Arbeit  
**Stand:** 2026-11-26

## 1. Ziel und Leitlinien

LinkPilot ist ein nativer Android-Client für selbst gehostete Shlink-Instanzen. Die App kommuniziert direkt mit deren REST-API. Es gibt keinen eigenen Vermittlungsserver und keine Pflicht zu einem Cloudkonto.

- Kotlin und Jetpack Compose mit Material 3.
- MVVM/UDF mit StateFlow und Coroutines.
- Klare Trennung von UI, Domänenlogik, Netzwerk und Persistenz.
- Mehrere unabhängige Verbindungsprofile; mehrere API-Keys pro Server sind möglich.
- API-Keys lokal mit Android Keystore schützen.
- Fehler-, Lade- und Leerzustände explizit darstellen.
- Keine Telemetrie und kein Tracking standardmäßig.
- Responsives Layout für Smartphones, Tablets und große Displays.

## 2. Technologie-Stack

| Bereich | Festlegung |
| --- | --- |
| Sprache | Kotlin |
| UI | Jetpack Compose / Material 3 |
| Architektur | Single Activity, MVVM/UDF |
| Asynchronität | Kotlin Coroutines und Flow |
| HTTP | Retrofit und OkHttp |
| REST | Shlink REST API v3 |
| Lokale Einstellungen | DataStore |
| Geheimnisschutz | Android Keystore, AES-GCM |
| Navigation | Compose ModalNavigationDrawer mit globalen und instanzbezogenen Bereichen |
| Build | Gradle Kotlin DSL, Version Catalog |
| Tests | JUnit, Coroutine-Test, MockWebServer/Fakes, Compose UI Tests |

Die Buildbasis pinnt JDK 21, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.2.10 und Compose BOM 2024.09.00.

## 3. Modulgrenzen

```text
:app
:core:domain
:core:data
:core:designsystem
```

### :app
- Android Application, Manifest und App-Einstieg.
- First-Run-Setup und App-weite Navigation.
- Globale Screens: Instanz-Manager und App-Einstellungen.
- Instanzbezogene Screens: Dashboard, Short URLs, Domains, Tags und Instanzeinstellungen.
- Responsive Präsentationskomponenten und ViewModels.

### :core:domain
- Plattformunabhängige Domänenmodelle, Repository-Interfaces und Use Cases.
- Keine Android-, HTTP- oder Datenbankabhängigkeiten.

### :core:data
- Shlink REST API Client und DTO-Mapping.
- Repository-Implementierungen.
- Verbindungsprofil- und Credential-Persistenz.
- Netzwerkfehler- und API-Kompatibilitätsbehandlung.

### :core:designsystem
- HEARO-inspiriertes Dark-Theme mit tiefem Navy, Türkis/Grün als Primärakzent und kontrastreicher Typografie.
- Einheitliche Farben, Shapes und wiederverwendbare UI-Komponenten.
- Light Mode ist ausdrücklich nicht Teil von EP6 und folgt erst nach Abnahme des Dark Modes.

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

Domain kennt Data und Android nicht. Data implementiert Domain-Interfaces. UI greift nicht direkt auf Retrofit/OkHttp oder DataStore zu, sondern auf ViewModels und Use Cases.

## 5. Navigation und First-Run-Verhalten

- Beim ersten Start lädt die App lokal gespeicherte Verbindungsprofile.
- Ohne Profil erscheint das geführte Setup zur Einrichtung der ersten Shlink-Instanz.
- Das Setup speichert das Profil und prüft die authentifizierte Verbindung; bei nicht erfolgreicher Prüfung kann später fortgefahren werden.
- Nach dem Setup steht die Navigation über einen Modal-Navigation-Drawer zur Verfügung.
- Globale Navigation: Instanz-Manager und App-Einstellungen.
- Mit aktiver Instanz erweitert sich der Drawer um Dashboard, Short URLs, Domains, Tags und Instanzeinstellungen.
- App-Einstellungen sind unabhängig von der aktiven Instanz.
- Domains und Tags besitzen eigenständige Übersichtsscreens. Die Auswahl führt zur entsprechend gefilterten Short-URL-Liste.
- Die App-Navigation führt einen eigenen Back-Stack für aufeinanderfolgende Bereiche. System-Zurück und Android-Zurückgeste schließen zuerst einen geöffneten Navigation-Drawer und navigieren danach zur vorherigen App-Ansicht zurück.
- Erst am Root-Ziel ohne weitere interne Navigation wird das System-Zurück-Verhalten an Android weitergegeben; dadurch beendet Zurück die App nicht mehr vorzeitig aus Unterseiten.
- Domains werden auf dem Shlink-Server konfiguriert. Die App kann sie anzeigen und bei der Erstellung von Short URLs auswählen.
- Tags werden einer oder mehreren Short URLs zugeordnet und entstehen durch entsprechende Mutationen; es gibt keine unabhängige Tag-Erstellung in Shlink.

## 6. Designsystem und Responsive UI (EP6)

### Farbpalette

| Token | Wert | Verwendung |
| --- | --- | --- |
| Background | `#0B1421` | App-Hintergrund |
| Surface | `#142337` | Cards und Dialogflächen |
| Surface Variant | `#1A2C40` | Erhöhte/sekundäre Flächen |
| Primary | `#14B98A` | Primäre Aktionen und aktive Zustände |
| On Background | `#F3F7FB` | Primärtext |
| On Surface Variant | `#AAB8C8` | Sekundärtext |
| Outline | `#35485D` | Konturen und Trennlinien |
| Error | `#FF7777` | Fehlerzustände |

Die Palette ist bewusst auf Navy-Flächen beschränkt. Neutrale graue Standard-Cards, die optisch nicht zum HEARO-Referenzstil passen, werden vermieden.

### Layoutregeln

- Kartenübersichten verwenden adaptive Compose-Grids mit einer Mindestkartenbreite.
- Auf Smartphones ergibt sich eine Spalte, auf breiteren Fenstern mehrere Spalten.
- Inhaltsbereiche verwenden scrollbare Lazy-Layouts statt fester Bildschirmhöhen.
- Formulare werden aus Übersichtsseiten herausgelöst und nur bei Bedarf als eigener Dialog/Flow geöffnet.
- Suchfelder, Filter und primäre Aktionen stehen oberhalb der Ergebnisse.
- Leere, Lade- und Fehlerzustände sind Bestandteil jedes datengetriebenen Screens.
- Lange URLs und Namen müssen umbrechen oder begrenzt dargestellt werden, ohne andere Bedienelemente zu verdrängen.
- Navigation und Inhalte dürfen nicht von einer festen Gerätebreite abhängen.

## 7. Laufzeit-Datenfluss

1. Compose Screen sendet eine Benutzeraktion an ein ViewModel.
2. ViewModel ruft einen Use Case auf.
3. Use Case verwendet ein Domain-Repository-Interface.
4. Data-Repository löst das explizit ausgewählte Verbindungsprofil auf und ruft die Shlink-API mit dessen URL und API-Key auf.
5. DTOs werden in Domain-Modelle übersetzt.
6. Ergebnis oder fachlicher Fehler fließt über StateFlow zurück in den UI-State.
7. Compose rendert den neuen Zustand lifecycle-aware.

## 8. Verbindungsprofile und API-Key-Modell

Ein Profil entspricht genau einem API-Key-Zugang und enthält eine stabile lokale ID, Anzeigenamen und normalisierte Server-Basis-URL. Der API-Key wird separat verschlüsselt gespeichert.

Mehrere Profile dürfen dieselbe Server-Basis-URL besitzen, wenn unterschiedliche API-Keys oder Rollen genutzt werden. Jede API-Anfrage ist an die Profil-ID gebunden.

Beim Löschen eines Profils werden nur lokale Profildaten und das zugehörige Secret gelöscht. Serverseitige API-Keys und Short URLs bleiben unberührt.

## 9. Netzwerk- und API-Schicht

- Ausschließlich Shlinks REST API; keine direkte Datenbankverbindung.
- Authentifizierung über `X-Api-Key`.
- Jede API-Anfrage setzt `Accept: application/json`.
- Fehlerantworten nach `application/problem+json` werden strukturiert geparst.
- Paging und Filter werden serverseitig genutzt, soweit unterstützt.
- Zeitlimits, Verbindungsfehler und Serverfehler werden unterschieden.
- Keine automatischen Wiederholungen bei nicht-idempotenten Schreiboperationen.

## 10. Sicherheitsmodell

- HTTPS ist verpflichtend.
- Normale TLS-Zertifikatsprüfung; kein Trust-all.
- API-Keys werden mit Android Keystore und authentifizierter Verschlüsselung geschützt.
- Secrets werden nicht in UI-State, SavedState, Logs oder Analytics gehalten.
- Kein Clipboard-Zugriff ohne bewusste Benutzeraktion.
- Keine App-Telemetrie standardmäßig.
- App-Backups dürfen keine entschlüsselbaren API-Schlüssel enthalten.

## 11. Teststrategie

- Domain: Unit-Tests für Use Cases und fachliche Regeln.
- Data: Repository- und DTO-Mapping-Tests, HTTP-Vertragstests mit MockWebServer.
- Security: Verschlüsselung, Invalidierung und Secret-Redaction.
- ViewModels: StateFlow-Zustände, Fehlerpfade, parallele Aktionen und Profilwechsel.
- UI: First-Run, Navigation, Formvalidierung, responsive Cards sowie Lade-/Fehler-/Leerzustände.
- CI: Unit-Tests, Android-Lint und Debug-Build; Geräte-/UI-Tests soweit stabil ausführbar.

## 12. Short-URL-Verwaltung

- Short URLs werden über Shlink REST API v3 serverseitig paginiert geladen.
- Suche, Domain- und Tag-Filter werden als API-Parameter übergeben.
- Erstellen unterstützt Ziel-URL, optionalen Custom Slug, Domain, Titel und Tags.
- Details zeigen Besuche, Tags, Domain und verfügbare Gültigkeits-/Limit-Metadaten.
- PATCH ändert ausschließlich vom Shlink-Vertrag unterstützte Felder; Custom Slug und Domain bleiben read-only.
- Löschen erfordert eine UI-Bestätigung.
- ViewModel-Requests und Mutationen sind an die aktive Profil-ID gebunden.

## 13. Zielseiten-Vorschauen

- Short-URL-Cards können eine echte Miniaturansicht der Zielseite anzeigen. Die Vorschau wird lokal mit einer kleinen Android-WebView gerendert; sie ist kein Open-Graph-Bild.
- Vorschauen werden erst angefordert, wenn die jeweilige Card in der Lazy-Liste komponiert wird. Das Laden der Shlink-Short-URL-Daten wartet nicht auf die Vorschau.
- Die Renderwarteschlange ist global auf einen parallelen WebView-Render begrenzt. Das Zeitlimit umfasst sowohl das Warten auf den Render-Slot als auch Laden und Snapshot-Erzeugung. Der Renderer wartet auf den visuellen WebView-Commit, zeichnet mit Software-Layer und entsorgt WebViews bei Fehler, Renderprozess-Abbruch, Timeout oder Cancellation. Fehler oder nicht unterstützte URLs führen zu einem neutralen Fallback und beeinflussen weder Short-URL-State noch Navigation.
- JavaScript und DOM Storage sind für moderne Zielseiten aktiviert; Safe Browsing ist aktiv. Datei-/Content-Zugriff und Mixed Content bleiben deaktiviert. Es wird keine JavaScript-Bridge zur nativen App bereitgestellt; nur HTTP(S)-Navigation ist zulässig.
- Fertige Vorschaubilder werden unter dem App-Cache-Verzeichnis lokal anhand eines SHA-256-URL-Schlüssels gespeichert. Cache-Gültigkeit: sieben Tage; maximale Cachegröße: 40 MiB, ältere Einträge werden zuerst entfernt.
- Ein Tipp auf die Miniaturansicht öffnet die Zieladresse über den System-URI-Handler. Das Bild selbst ist keine interaktive WebView.
- Preview-WebViews führen aktuell JavaScript und DOM Storage aus; Cookies/Web Storage werden im Renderer nicht explizit deaktiviert oder nach jedem Render gelöscht. Zielseiten und eingebundene Ressourcen werden direkt vom Gerät geladen. Die daraus entstehenden Netzwerk- und lokalen Cache-Datenflüsse sind in `SECURITY-PRIVACY-AUDIT.md` dokumentiert und vor 1.0.0 gesondert zu bewerten.
- Die Vorschau ist ein best-effort Feature: Seiten, die JavaScript für ihre Darstellung benötigen, können unvollständig oder gar nicht erscheinen. Der eigentliche Link bleibt unabhängig davon verwendbar.

## 14. Bewusst nicht Teil der Architektur-Basis

- Kein eigener Backenddienst, Account-/OAuth-System oder automatische API-Key-Erstellung.
- Keine automatische Synchronisation zwischen Geräten.
- Keine WebView-basierte Hauptoberfläche.
- Keine automatische Domain-Verwaltung entgegen den Shlink-API-Fähigkeiten.
- Kein unabhängiger Tag-Speicher außerhalb der Short-URL-Zuordnung.

## 15. Referenzen

- [Shlink REST API](https://shlink.io/documentation/api-docs/)
- [Shlink API Authentication](https://shlink.io/documentation/api-docs/authentication/)
- [Android Architecture Recommendations](https://developer.android.com/topic/architecture/recommendations)
- [Jetpack Compose adaptive layouts](https://developer.android.com/develop/ui/compose/layouts/adaptive)
- [EP0 Baseline](EP0-BASELINE.md)
- [Technische Spezifikation](TECHNICAL-SPECIFICATION.md)
- [Architecture Decision Records](adr/README.md)
