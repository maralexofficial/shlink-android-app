# LinkPilot – Repository- und App-Audit

**Audit-Basis:** `main`  
**Baseline-Commit:** `79c61e8654866f781993b30ab807aced6b2fc298`  
**Stand:** 2026-11-26  
**Status:** Phasen 0–7.5 abgeschlossen; Phase 7.6 teilweise umgesetzt; Phase 7.7 P1-Audit dokumentiert; Phase 7.8 WP-05 teilweise umgesetzt, CI-Abnahme ausstehend; P0-Restbefunde und Geräteverifikation offen  
**Änderungsregel:** Auditphasen sind zunächst read-only. Produktivcode wird erst nach separater Freigabe geändert.

## Ziel und Vorgehen

Dieses Audit bewertet Repository, Android-App, Architektur, Sicherheit, API-Verhalten, UI/UX, Stabilität, Tests, CI und Release-Bereitschaft. Feststellungen werden nur mit nachvollziehbarem Codebezug aufgenommen. Jede Feststellung erhält eine ID, Priorität, betroffene Datei, Risiko, Behebungsplan und Verifikation.

## Phasenstatus

| Phase | Thema | Status | Ergebnis |
| --- | --- | --- | --- |
| 0 | Baseline & Repository-Inventur | Abgeschlossen | Projektstruktur, Toolchain, Module, Tests, CI und Dokumente erfasst |
| 1 | Architektur & Codequalität | Abgeschlossen | 8 Findings ARC-001 bis ARC-008 |
| 2 | Security Audit | Korrekturen implementiert; Gerätetests ausstehend | SEC-001 bis SEC-003 adressiert; Unit-CI und echte Android-Keystore-Instrumentierung getrennt ausweisen |
| 3 | Shlink API & Datenintegrität | Teilweise umgesetzt (Phase 7.6) | Default-Domain-Paging vorhanden; Tag-Pagination implementiert und JVM-Test ergänzt; weitere Vertragstests offen |
| 4 | UI/UX & Design | Audit dokumentiert; Umsetzung ausstehend | UI-001 bis UI-004 mit Behebungs- und Testplänen festgehalten |
| 5 | Stabilität & Performance | Audit dokumentiert; Umsetzung ausstehend | STAB-001 bis STAB-006 mit Behebungs- und Testplänen festgehalten |
| 6 | Tests & CI/CD | Offen | Testabdeckung, CI-Gates, Instrumentation und Dependency Checks |
| 7 | Dokumentation & Release Readiness | Phase 7.5 abgeschlossen; 7.6 teilweise umgesetzt | Zentraler Maßnahmenplan vorhanden; P0-Security-/API-Restbefunde blockieren Abschluss |
| 8 | Abschluss & Maßnahmenplan | Offen | Priorisierung, Restrisiken, Abschlussentscheidung |

## Phase 7.8 – WP-05 Fehlergrenzen und Schichtenarchitektur

Der transportneutrale Domain-Fehlervertrag wurde eingeführt. Der Data-Layer klassifiziert Shlink-HTTP-Fehler in Domain-Kategorien; `ShortUrlsViewModel` kennt keine konkrete Data-Ausnahme mehr. Die Domain-Validierung wurde um Portgrenzen und Update-URL-Normalisierung ergänzt. Regressionstests wurden in Domain, Data und App erweitert. CI #554 auf dem letzten Codecommit ist für die Abnahme noch ausstehend. ARC-004 bleibt als separate Verantwortlichkeitsbeobachtung offen. Details: [Phase 7.8 WP-05](PHASE-7.8-WP05-IMPLEMENTATION.md).

## Phase 0 – Baseline

- Repository: `maralexofficial/shlink-android-app`, Standardbranch `main`.
- Aktueller Baseline-Commit: `79c61e8654866f781993b30ab807aced6b2fc298`.
- 4 Gradle-Module: `:app`, `:core:domain`, `:core:data`, `:core:designsystem`.
- Kotlin, Jetpack Compose, Material 3; minSdk 26, targetSdk 36.
- CI führt Unit-Tests, Android Lint und `assembleDebug` aus; Emulator-/Instrumentationstests sind nicht Teil dieses CI-Jobs.
- Vorhandene Dokumentation umfasst Architektur, technische Spezifikation, EP-Baselines/-Pläne, API-Vertrag, ADRs und Build-Anleitungen.

## Phase 1 – Architektur & Codequalität

Die Architektur ist grundsätzlich tragfähig: Domain-Modelle und Repository-Ports sind getrennt, Data implementiert die Ports, ViewModels publizieren StateFlow und die HTTP-/Persistenzschicht ist vom UI-Code überwiegend getrennt. Ein Architektur-Rewrite ist nicht angezeigt.

Die Findings ARC-001 bis ARC-008 sind in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md) beschrieben. Die geplante Reihenfolge und Abhängigkeiten stehen in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md).

## Phase 2 – Security Audit (Zwischenstand)

### Positive Kontrollen

- `AndroidManifest.xml`: `android:allowBackup="false"` und `android:usesCleartextTraffic="false"`.
- Profilvalidierung verlangt HTTPS und weist URL-Userinfo, Query und Fragment zurück.
- API-Keys werden getrennt von Profilmetadaten gespeichert und über AES/GCM/NoPadding mit Android Keystore geschützt; die Profil-ID wird als GCM-AAD gebunden.
- Shlink-HTTP-Clients deaktivieren HTTP- und HTTPS-Redirect-Following.
- Der Health-Check sendet den API-Key nicht; der authentifizierte API-Aufruf sendet ihn über `X-Api-Key`.
- Vorschau-WebView (nach Phase 7.6): JavaScript, DOM Storage, Database Storage und Cookies deaktiviert; Safe Browsing aktiv, Datei-/Content-Zugriff deaktiviert, Mixed Content verboten und keine native JavaScript-Bridge vorhanden.

### Umsetzungsstatus SEC-001 bis SEC-003

- SEC-001: Payload-Längenprüfung und AES-GCM-Entschlüsselung liegen jetzt vollständig in einer kontrollierten Fehlerbehandlung. Ungültige Base64-Daten, fehlende/zu kurze Payloads, AAD-Abweichungen und Authentifizierungsfehler werden als `CredentialUnavailableException` gemeldet.
- SEC-002: Der API-Key-Eingabewert liegt in einem dedizierten Compose-State-Holder und wird beim Abbrechen sowie nach erfolgreichem Speichern über eine zentrale Close-Funktion sofort geleert. Das Leeren ist durch Unit-Tests für den State-Holder abgesichert.
- SEC-003: Der Credential-Vault ist über ein internes Interface testbar. Android-Instrumentationstests für AES-GCM-Roundtrip, beschädigte Payload, falsche Profilbindung und Repository-Speichern/Lesen/Löschen wurden ergänzt. Diese Tests benötigen ein echtes Android-Runtime-/Keystore-Umfeld und werden nicht durch den bestehenden JVM-CI-Job ausgeführt.

### Verbleibende Prüfungen

- Android-Instrumentationstests auf einem echten Gerät ausführen und Ergebnis dokumentieren.
- Compose-Editor Cancel-/Save-Flows manuell auf Gerät prüfen.
- Security-Prüfung der übrigen Angriffsflächen (Dependencies, Release-Konfiguration, Logs/diagnostics und vollständiger Secret-Fluss) fortsetzen.

### Vorläufige Findings

- SEC-001: Fehlerhafte Credential-Payload kann ungefangene Ausnahme auslösen.
- SEC-002: API-Key-Eingabe kann nach Abbruch/erfolgreichem Schließen eines neu angelegten Profils im Compose-State verbleiben.
- SEC-003: Keystore-/Credential-Lifecycle besitzt keine erkennbare dedizierte automatisierte Testabdeckung in den geprüften Data-Unit-Tests.

Die Implementierung der drei initialen Findings ist erfolgt. Die Verifikation ist teilweise ausstehend; insbesondere sind Android-Instrumentation und Gerätetest noch nicht ausgeführt. Dies ist keine externe Penetrationstest- oder Release-Security-Freigabe.

## Bewertungsmaßstab

- **Kritisch:** unmittelbare, schwerwiegende Kompromittierung oder Datenverlust.
- **Hoch:** erhebliche Sicherheits-/Integritäts-/Architekturgefährdung oder weitreichender Funktionsausfall.
- **Mittel:** relevantes Risiko mit begrenztem Scope oder reproduzierbarer Fehlerklasse.
- **Niedrig:** begrenzte Auswirkungen, Wartbarkeit oder Konsistenz.

## Änderungs- und Abschlussregeln

1. Audit-Findings werden nicht stillschweigend als behoben markiert.
2. Implementierung benötigt eine explizite Freigabe der jeweiligen Umsetzungsphase.
3. Änderungen erfolgen direkt auf `main`; keine Branches und keine Pull Requests.
4. Jede Korrektur erhält Regressionstests und eine dokumentierte Verifikation.
5. CI gilt erst nach erfolgreichem Lauf als bestanden.
6. Ein Finding wird erst geschlossen, wenn Codeänderung, Tests und Review nachvollziehbar sind.


## Phase 3 – Shlink API & Datenintegrität (Audit abgeschlossen)

**Status:** Findings dokumentiert; keine Produktivcodeänderungen in dieser Phase.

Die Prüfung umfasste den Shlink-v3-Vertrag in `docs/EP4-API-CONTRACT.md`, die Retrofit-Implementierung, Domain-Use-Cases, ViewModel-Verarbeitung und vorhandene MockWebServer-Tests.

### Positive Kontrollen

- API-Key wird über `X-Api-Key` übertragen; `Accept: application/json` wird gesetzt.
- HTTP- und HTTPS-Redirects sind deaktiviert.
- Create, Update und Delete verwenden die vorgesehenen v3-Endpunkte.
- `customSlug` und `domain` werden nicht als PATCH-Felder gesendet.
- Schreiboperationen werden im ViewModel serialisiert; automatische Wiederholung nicht-idempotenter Mutationen ist nicht implementiert.
- Problem-Details werden grundsätzlich ausgewertet und API-Key-Inhalte in den relevanten Fehlerfeldern redigiert.

### Findings API-001 bis API-006

- **API-001 (Hoch):** Default-Domain-Pagination lädt alle API-Seiten ohne Domain-Parameter und filtert anschließend lokal. Das erzeugt potenziell viele Requests und hohen Speicherbedarf; zudem ist die lokale Seite von einem vollständigen, während des Abrufs stabilen Datenbestand abhängig.
- **API-002 (Mittel):** `getTags()` liest nur `tags.data` und wertet keine Pagination aus. Bei mehrseitigen Tag-Daten können Tags fehlen.
- **API-003 (Mittel):** Das Response-Mapping verwendet optionale JSON-Zugriffe mit Defaultwerten. Fehlende oder falsch typisierte Werte können als scheinbar gültige Null-/False-/Zero-Werte erscheinen.
- **API-004 (Mittel):** Domain-Use-Cases prüfen fachliche Create-/Update-Eingaben nur begrenzt. UI-Validierung ersetzt keine Domain-Validierung.
- **API-005 (Mittel):** Problem-Details werden nicht vollständig gegen das standardisierte Fehlerobjekt validiert; insbesondere wird dessen `status`-Feld nicht als Konsistenzprüfung verwendet und unerwartete Fehlerantworten bleiben teilweise unstrukturiert.
- **API-006 (Niedrig):** Vorhandene Vertragstests decken Standardfälle ab; mehrseitige Tags, partielle/fehlerhafte JSON-Antworten und komplexe Filterkombinationen benötigen zusätzliche Regressionstests.

Die vollständigen Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md). Die Reihenfolge ist in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md) festgehalten; die erforderlichen Regressionstests in [AUDIT-TEST-MATRIX.md](AUDIT-TEST-MATRIX.md).


## Phase 4 – UI/UX & Design (Audit dokumentiert)

**Status:** Findings UI-001 bis UI-004 dokumentiert; keine Produktivcodeänderungen in Phase 4. Die Umsetzung benötigt eine separate Freigabe.

Die Prüfung umfasste das Compose-Designsystem, Navigation, Dashboard, Short-URL-, Domain-, Tag-, Profil- und Einstellungsoberflächen, Dialoge, First-Run-Setup, Manifest-/Launcher-Ressourcen sowie vorhandene UI-Tests und EP6/EP7-Dokumentation.

### Positive Kontrollen

- Das Designsystem verwendet eine konsistente Navy-/Türkis-Dark-Palette und zentrale Komponenten für Secondary-/Destructive-Aktionen und Status-Banner.
- Adaptive Grids und responsive Anordnungen sind in mehreren Übersichts-Screens vorhanden.
- Lange Dialoginhalte sind scrollbar und in ihrer Höhe begrenzt.
- Der Short-URL-Erstellungsdialog ist als dreistufiger Ablauf umgesetzt.
- Die Navigation besitzt eine eigene Back-Stack-Implementierung mit Unit-Tests.

### Findings UI-001 bis UI-004

- **UI-001 (Mittel):** Sichtbare UI-Texte sind über mehrere Compose-Screens hartcodiert, obwohl deutsche und englische String-Ressourcen existieren.
- **UI-002 (Mittel):** Adaptive-Icon-Foreground und Monochrom-Ressource verwenden identische Bilddaten (gleicher Git-Blob-SHA); eine eigenständige Themed-Icon-Silhouette ist nicht nachgewiesen.
- **UI-003 (Mittel):** Die vorhandenen UI-Tests decken nur einzelne Zustände ab. Dialog-, Formular-, Fehler-, Filter- und Accessibility-Flows sind nicht ausreichend automatisiert.
- **UI-004 (Niedrig):** LinkPilotTheme nimmt darkTheme entgegen, ignoriert den Parameter aber und verwendet immer das Dark-Scheme.

Die vollständigen Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md). Reihenfolge und Abhängigkeiten stehen in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md); die Testfälle in [AUDIT-TEST-MATRIX.md](AUDIT-TEST-MATRIX.md).

### Abgrenzung und offene Verifikation

- Kontrast, Touch-Target-Größen, TalkBack-Semantik, große Schrift, Landscape und Tablet-Verhalten benötigen gezielte Accessibility-/Geräteprüfungen; aus der Codeprüfung allein wird keine vollständige Accessibility-Konformität abgeleitet.
- Die Prüfung des Manifest-/Ressourcenbestands ergab keine eigenständige Splashscreen-Implementierung; das ist als Verifikationspunkt, nicht als bestätigter Fehler, für die Release-Readiness zu behandeln.
- Tastatur-/IME-Verhalten, Icon-Maskierung und Themed-Icon-Darstellung müssen auf realen Android-Versionen und Geräten abgenommen werden.


## Phase 5 – Stabilität & Performance (Audit dokumentiert)

**Status:** Findings STAB-001 bis STAB-006 dokumentiert; keine Produktivcodeänderungen. Umsetzung benötigt eine separate Freigabe.

Die Prüfung umfasste ViewModel-Concurrency und Request-Lifecycle, Profiloperationen, Shlink-HTTP-Client-Erzeugung, Default-Domain-Pagination, Suchverhalten sowie URL-Vorschau mit WebView, Coroutine-Timeout, Semaphore und Dateicache.

### Positive Kontrollen

- Short-URL-Listenrequests besitzen Job-Abbruch und einen Generation-Guard; verspätete Antworten werden dadurch teilweise abgefangen.
- Schreibmutationen für Short-URLs werden im ViewModel serialisiert und während eines laufenden Schreibvorgangs nicht durch weitere UI-Schreibaktionen ersetzt.
- Retrofit-Clients setzen Connect-, Read- und Call-Timeouts und folgen Redirects nicht.
- Die URL-Vorschau begrenzt parallele WebView-Renderings über ein Semaphore, begrenzt die Renderdauer, zerstört die WebView bei Abschluss/Abbruch und begrenzt den Cache nach Schreibvorgängen auf 40 MiB.
- Profilbezogene Requests lesen Profil und API-Key jeweils anhand der Profil-ID; die geprüften Pfade verwenden keine globale aktive-Key-Variable.

### Findings STAB-001 bis STAB-006

- **STAB-001 (Mittel):** Profil-ViewModel-Operationen sind nicht durchgehend gegen parallele Aufrufe und veraltete Refresh-Ergebnisse geschützt. Der Save-Lock wird erst innerhalb der gestarteten Coroutine gesetzt; Set-Active, Delete, Test und Refresh können überlappen.
- **STAB-002 (Mittel):** loadMetadata() startet unkoordinierte parallele Requests und verwendet denselben Loading-/Error-State wie die Listenabfrage. Alte Metadatenantworten können neuere UI-Zustände beeinflussen.
- **STAB-003 (Hoch):** Die Default-Domain-Ansicht lädt alle API-Seiten sequenziell und hält die gefilterte Gesamtmenge im Speicher, bevor sie eine UI-Seite erzeugt. Das skaliert schlecht mit großen Instanzen und ist bereits als API-001 dokumentiert.
- **STAB-004 (Mittel):** Die Suche löst bei jeder Texteingabe unmittelbar einen neuen Netzwerk-Load aus; ein Debounce-/Stabilisierungsschritt fehlt.
- **STAB-005 (Mittel):** apiFor() baut pro Repository-Aufruf einen neuen OkHttpClient samt Connection-Pool und Retrofit-Service auf. Dies erzeugt vermeidbaren Ressourcen- und Verbindungsaufwand und überschneidet sich mit ARC-006.
- **STAB-006 (Niedrig):** Für URL-Vorschau, Cache-Limits, Timeout-/Abbruchpfade und WebView-Ressourcenfreigabe fehlen dedizierte automatisierte Regressionstests. Der Code enthält bereits Schutzmaßnahmen; ihre Wirkung bei wiederholten, abgebrochenen und fehlerhaften Renderings ist aber nicht testseitig abgesichert.

Vollständige Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md). Reihenfolge und Abhängigkeiten stehen in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md); die Testfälle in [AUDIT-TEST-MATRIX.md](AUDIT-TEST-MATRIX.md).

### Abgrenzung

- Es wurde keine Laufzeit- oder Speicherprofilierung auf einem Gerät durchgeführt. Aussagen zu Performance sind daher aus dem Codepfad abgeleitete Risiken, keine gemessenen Latenz- oder Speicherwerte.
- WebView-Rendering, Cacheverhalten und Lifecycle müssen auf dem Zielgerät mit Netzwerkwechsel, Navigation und Abbruch geprüft werden.
- STAB-003 und STAB-005 verweisen auf bereits erfasste API-/Architekturprobleme; diese werden nicht als unabhängige zusätzliche Root Causes gezählt.


## Phase 6 – Tests & CI/CD (Audit dokumentiert)

**Status:** Findings TEST-001 bis TEST-005 dokumentiert; keine Workflow-, Build- oder Testcodeänderungen. Umsetzung benötigt eine separate Freigabe.

### Aktueller Prüfstand

- CI-Workflow .github/workflows/ci.yml läuft bei Push auf main und manuell. Er führt ./gradlew --no-daemon test lint assembleDebug auf Ubuntu mit JDK 21 und Android SDK 36 aus.
- Der letzte Lauf für den geprüften Stand 39e5c326c9b9bf5dc2e13910c5b6534a4759a747 ist Run #212 – success. Der Job und alle aufgeführten Schritte wurden erfolgreich abgeschlossen.
- Manueller Workflow .github/workflows/debug-build.yml baut und signiert ein DEBUG-APK nach Validierung der vier Signing-Secrets, prüft APK-Signatur und Application ID und lädt das APK als Artifact für 14 Tage hoch.
- Im Repository liegen derzeit acht JVM-Testdateien und vier Instrumentation-Testdateien.
- Instrumentation-Tests sind vorhanden, werden durch den normalen CI-Workflow aber nicht ausgeführt; es gibt dort keinen Emulator-/Gerätejob.
- Das Projekt hat vier Gradle-Module: app, core:domain, core:data und core:designsystem.

### Findings TEST-001 bis TEST-005

- **TEST-001 (Hoch):** Kritische Android-Instrumentationstests für Keystore, DataStore und Compose werden im Standard-CI nicht ausgeführt.
- **TEST-002 (Mittel):** Testabdeckung ist ungleich verteilt; für ConnectionProfilesViewModel, URL-Preview/WebView, viele Compose-Dialoge sowie die in Phasen 1, 3 und 5 identifizierten Race-/Paging-/Mapping-Fälle fehlen gezielte Tests.
- **TEST-003 (Mittel):** CI validiert test, lint und assembleDebug, aber keine Release-Variante, kein signiertes Release-Artefakt und keine explizite Artefakt-/Installationsprüfung im Standardworkflow.
- **TEST-004 (Niedrig):** Der manuelle DEBUG-Build ist als eigener Workflow sinnvoll getrennt; seine Ausführung und Secret-Konfiguration sind jedoch nicht durch den normalen Push-CI-Lauf nachgewiesen. Ein erfolgreicher CI-Run bestätigt nicht die Funktion des manuellen Signing-Pfads.
- **TEST-005 (Niedrig):** Keine automatisierte Code-Coverage-Erfassung oder verbindliche Coverage-Schwelle ist im geprüften Build-/Workflow-Setup konfiguriert. Dadurch bleibt die Entwicklung der Testabdeckung nur begrenzt messbar.

Vollständige Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in AUDIT-FINDINGS.md. Reihenfolge und Abhängigkeiten stehen in AUDIT-ROADMAP.md; die Testfälle in AUDIT-TEST-MATRIX.md.

### Positive Kontrollen

- JDK-/SDK-Versionen sind im CI explizit festgelegt; Gradle Wrapper enthält eine Distribution-SHA-256-Prüfsumme.
- Gradle Actions Setup wird verwendet; CI ist auf main begrenzt und nutzt Concurrency-Cancellation.
- Workflows besitzen minimale contents: read-Berechtigung.
- Der DEBUG-Signing-Workflow validiert alle vier benötigten Secrets, prüft das APK und entfernt den temporären Keystore mit if: always().
- Der aktuelle Standard-CI-Lauf #212 ist erfolgreich; frühere abgebrochene Runs sind nicht als fehlgeschlagene Builds zu interpretieren.

### Abgrenzung

- Der erfolgreiche Run #212 belegt ausschließlich die tatsächlich ausgeführten Schritte des Standard-CI-Workflows. Er belegt keine Instrumentation-/Emulator-/Geräteausführung und keinen manuellen signierten DEBUG-Build.
- Keine lokale Gradle-Ausführung oder Gerätemessung wurde im Rahmen dieses read-only Audits gestartet.


## Phase 7 – Dokumentation & Release Readiness (Audit dokumentiert)

**Status:** Findings DOC-001 bis DOC-004 und REL-001 dokumentiert. Read-only-Abgleich; keine Produktivcode-, Build- oder Dokumentationskorrekturen in dieser Phase. Umsetzung benötigt eine separate Freigabe.

### Geprüfte Quellen

README, ARCHITECTURE, TECHNICAL-SPECIFICATION, EP0–EP7-Dokumente, EP4 API-Vertrag, DEBUG-BUILD-Anleitung, ADR-Index und ADR-0001 bis ADR-0009 wurden mit dem aktuellen Gradle-/Version-Catalog-Stand, AndroidManifest, Ressourcen, Modulstruktur, Quellcode-Dateibaum und Workflows abgeglichen.

### Aktueller Build- und Release-Status

- Der Standard-CI-Workflow führt ./gradlew --no-daemon test lint assembleDebug aus.
- CI Run #213 für Commit c029f3e0636f4020810f9d77471e92c514920117 ist erfolgreich abgeschlossen.
- Der manuelle DEBUG-Workflow validiert Signing-Secrets, baut/signiert app-debug.apk, prüft Signatur und Application ID und lädt ein Artifact hoch.
- Es ist kein separater Release-Build-/AAB-/Play-Store-Veröffentlichungsworkflow im geprüften Repository vorhanden.
- app/build.gradle.kts setzt versionCode 1 und versionName 0.1.0; eine Release-Versionierungs-/Freigabestrategie ist nicht dokumentiert.
- AndroidManifest deaktiviert Backups und Cleartext-Traffic; INTERNET und ACCESS_NETWORK_STATE sind deklariert.
- Launcher-Assets liegen unter drawable-nodpi/drawable sowie mipmap-anydpi-v26. Das Adaptive Icon referenziert Foreground, Background und Monochrome.
- ADR-Index und ADR-Dateien 0001–0009 sind vorhanden und als Accepted gelistet.

### Findings DOC-001 bis DOC-004 und REL-001

- **DOC-001 (Mittel):** DEBUG-BUILD.md behauptet, dass der reguläre Android-CI-Workflow Compose-Emulator-Tests ausführt. Der aktuelle ci.yml führt nur test, lint und assembleDebug aus; Instrumentation wird nicht ausgeführt.
- **DOC-002 (Mittel):** Projektstatus und Feature-Scope sind zwischen README, ARCHITECTURE und TECHNICAL-SPECIFICATION nicht einheitlich. README sagt EP0–EP6 implementation present und listet Analytics, QR, Sharing und Light Theme als zukünftigen Scope; die technische Spezifikation führt Analytics, Sharing und weitere Funktionen weiterhin im MVP-Kernumfang. README verlinkt außerdem EP7 nicht als Projektphase.
- **DOC-003 (Niedrig):** Statusfelder mehrerer Basis-/Architekturdokumente sind nicht als historische Momentaufnahme gekennzeichnet oder spiegeln nicht den aktuellen Audit-/Implementierungsstand wider. ARCHITECTURE nennt EP6-Implementierung und CI-Abnahme noch in Arbeit, während der aktuelle Standard-CI-Run #213 erfolgreich ist. Historische EP0-/EP1-Berichte sind dagegen bewusst als damalige Baseline zu erhalten.
- **DOC-004 (Mittel):** EP4-/EP5-/EP6-/EP7-Abnahmestände und README/Audit-Status sind nicht in einer zentralen aktuellen Release-Readiness-Übersicht konsolidiert. Offene Geräte-/Instrumentation- und manuelle UI-Prüfungen müssen klar von erledigten JVM-CI-Prüfungen unterschieden bleiben.
- **REL-001 (Hoch, Release-Blocker):** Im Repository ist ein manueller signierter DEBUG-APK-Workflow vorhanden, aber keine dokumentierte und automatisiert validierte Release-Artefaktkette (Release-Build/AAB, Release-Signing, Versionierung, Artefaktprüfung und Play-Store-Vorbereitung). Die App-Version steht aktuell auf 0.1.0 / versionCode 1. Das ist kein Fehler des DEBUG-Builds, verhindert aber eine belastbare Aussage zur Play-Store-Release-Reife.

### Positive Ergebnisse

- Die Modulstruktur im Dokument entspricht settings.gradle.kts: app, core:domain, core:data und core:designsystem.
- Build-Baseline JDK 21, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.2.10 und SDK 36 stimmt mit den zentralen Builddateien überein.
- Application ID xyz.maralex.linkpilot und minSdk 26 stimmen mit app/build.gradle.kts überein.
- Manifest-Sicherheitskonfiguration und Adaptive-Icon-Deklaration sind vorhanden.
- ADR-Index enthält ADR-0001 bis ADR-0009; die Dateien sind vorhanden.
- README verweist auf die zentralen Architektur-, API-, Audit- und DEBUG-Build-Dokumente.

### Abgrenzung

- CI #213 bestätigt Unit-Tests, Lint und Debug-Assembly, nicht Android-Instrumentation, Geräteabnahme, Release-Build oder Play-Store-Readiness.
- Kein manueller DEBUG-Workflow wurde in dieser Phase gestartet; Secret-Konfiguration und tatsächliche APK-Installation wurden nicht verifiziert.
- Keine Play-Store-Daten-Safety-/Privacy-Erklärung wurde als vollständig verifiziert bewertet. Diese muss vor Veröffentlichung anhand tatsächlicher Datenflüsse und Google-Play-Anforderungen separat erstellt/geprüft werden.

## Phase 8 – Audit-Abschluss und priorisierter Maßnahmenplan

**Stand:** 2026-11-26  
**Audit-Baseline:** Main-Stand cc896fe2735be04141f563c309d7e719fdc74866  
**Abschlussstatus:** Analyse und Priorisierung abgeschlossen; technische Behebung und Release-Freigabe ausdrücklich nicht erfolgt.

### Gesamtergebnis

Die Findings-Register enthalten 37 IDs in sieben fachlichen Gruppen:

| Gruppe | IDs | Anzahl | Status |
| --- | --- | ---: | --- |
| Architektur / Codequalität | ARC-001–ARC-008 | 8 | Offen |
| Security | SEC-001–SEC-003 | 3 | Korrekturen implementiert; Verifikation teilweise offen |
| Shlink API / Datenintegrität | API-001–API-006 | 6 | Offen |
| UI/UX | UI-001–UI-004 | 4 | Offen |
| Stabilität / Performance | STAB-001–STAB-006 | 6 | Offen |
| Tests / CI | TEST-001–TEST-005 | 5 | Offen |
| Dokumentation / Release | DOC-001–DOC-004, REL-001 | 5 | Offen |

Die 37 IDs sind keine 37 voneinander unabhängigen Root Causes. Dokumentierte Überschneidungen:
- ARC-002 und STAB-001 betreffen Profiloperationen und Race Conditions.
- ARC-003 und STAB-002 betreffen Metadaten-Request-Koordination.
- ARC-006 und STAB-005 betreffen die Wiederverwendung profilgebundener HTTP-Clients.
- API-001 und STAB-003 betreffen dieselbe unbeschränkte Default-Domain-Pagination.
- UI-003 und TEST-002 überschneiden sich bei fehlender Compose-/Interaktions-Testabdeckung.
- TEST-003 und REL-001 überschneiden sich bei der fehlenden Release-Artefaktkette.

Diese Überschneidungen müssen bei der Umsetzung als gemeinsame technische Arbeitspakete behandelt werden; die einzelnen Finding-IDs bleiben zur Rückverfolgbarkeit erhalten.

### Status der bisherigen Umsetzung

- Phase 1: ARC-001 bis ARC-008 sind dokumentiert; eine Umsetzung ist im Audit-Verlauf nicht freigegeben/nachgewiesen.
- Phase 2: SEC-001 bis SEC-003 wurden implementiert und in Commits dokumentiert. Die Keystore-Instrumentation auf Android-Gerät sowie die manuellen Compose-Editor-Flows sind weiterhin nicht nachgewiesen. Daher keine vollständige Schließung der Security-Findings.
- Phase 3 bis Phase 7: Findings und Behebungs-/Testpläne sind dokumentiert; die jeweiligen technischen Umsetzungen sind nicht freigegeben/nachgewiesen.
- Phase 8: konsolidierte Priorisierung und Release-Gate dokumentiert.

### CI- und Verifikationsnachweis

- Android CI Run #214 für Commit cc896fe2735be04141f563c309d7e719fdc74866 ist erfolgreich abgeschlossen.
- Der Standardworkflow führt ./gradlew --no-daemon test lint assembleDebug aus.
- Dieser Erfolg belegt JVM-Tests, Lint und Debug-Assembly gemäß Workflow; er belegt weder Instrumentation-/Gerätetests noch den manuellen DEBUG-Signing-Workflow, einen Release-Build oder eine Play-Store-Abnahme.
- Frühere erfolgreiche Runs #208 und #210 sowie #211–#213 sind historische Nachweise für ihre jeweiligen Commits; sie ersetzen keine Geräte- oder Release-Verifikation.
- Der manuelle DEBUG-Workflow wurde im Audit nicht als erfolgreich ausgeführt nachgewiesen.
- Kein Release-AAB/APK wurde im Rahmen dieses Audits erstellt oder geprüft.

### Priorisierte Umsetzungsempfehlung

**P0 – Vor jeder öffentlichen Release-Entscheidung**
1. SEC-001 bis SEC-003: vorhandene Korrekturen auf echtem Android-Gerät/Keystore verifizieren; Editor Cancel-/Save-Flows prüfen; Secret-Fluss und Logs abschließend prüfen.
2. API-001 / STAB-003: Paging-Strategie und Ressourcenbegrenzung korrigieren; API-Vertrag und Datenkonsistenz absichern.
3. ARC-002 / STAB-001 sowie ARC-003 / STAB-002: Profil- und Metadaten-Races beheben und mit Coroutine-Regressionstests absichern.
4. API-003 bis API-005: Response-Mapping, Domain-Validierung und Fehlerbehandlung robust machen.
5. TEST-001 / TEST-002: kritische Keystore-, DataStore-, ViewModel-, API- und UI-Pfade auf geeigneter Laufzeit ausführen und Ergebnisse dokumentieren.
6. REL-001 / TEST-003: Release-Versionierung, geschützte Release-Signierung, reproduzierbaren Release-Build/AAB und Artefaktprüfung definieren und verifizieren.
7. Privacy/Data-Safety, Store-Metadaten und bekannte Einschränkungen anhand realer Datenflüsse fachlich prüfen.

**P1 – Vor breiter Nutzung / vor stabiler Produktabnahme**
- API-002, API-006: Tags-Paging und API-Grenzfalltests.
- ARC-001, ARC-004 bis ARC-008: Fehlerabstraktion, Verantwortlichkeiten, Client-Wiederverwendung, Theme-API und Lokalisierung.
- UI-001 bis UI-004: Ressourcen, Themed Icon, kritische UI-Flows und Theme-Konsistenz.
- STAB-004 bis STAB-006: Such-Debounce, Client-Pooling und Preview-/WebView-Lifecycle-Tests.
- TEST-004 und TEST-005: manuellen DEBUG-Signing-Pfad ausführen und Coverage-Berichte als Messbasis einführen.
- DOC-001 bis DOC-004: CI-Aussagen, Feature-Scope, historische Statusangaben und Release-Readiness-Dokumentation konsistent halten.

**P2 – Geplante Qualitätsverbesserungen**
- ARC-004 strukturelle ViewModel-Entlastung nur inkrementell, ohne Architektur-Rewrite.
- TEST-005 zunächst Coverage-Bericht als Baseline; eine harte Mindestquote erst nach belastbarer Baseline festlegen.
- Zusätzliche Accessibility-, Tablet-, Landscape-, IME- und Performance-Messungen als gezielte Abnahme ergänzen.

### Release-Gate

**Release-Entscheidung: NICHT FREIGEGEBEN.**

Ein öffentlicher Release ist erst vertretbar, wenn mindestens:
- P0-Findings behoben oder mit dokumentierter Risikoakzeptanz entschieden sind,
- kritische Security-/Keystore- und Profilisolationsprüfungen auf Android erfolgreich sind,
- API-Paging und Fehler-/Mapping-Grenzfälle regressionsgetestet sind,
- der Release-Build/AAB mit eigener geschützter Signing-Identität reproduzierbar gebaut und geprüft wurde,
- Version, Package-ID, Manifest und Signatur des Release-Artefakts geprüft sind,
- Privacy-/Data-Safety-Aussagen und Store-Metadaten fachlich bestätigt sind,
- alle offenen Einschränkungen transparent dokumentiert sind.

Ein grüner Standard-CI-Lauf allein ist kein Release-Gate. Kein Play-Store-Upload und keine Veröffentlichung ist durch diese Auditphase autorisiert.

### Audit-Abschluss

Die Auditphasen 0–8 sind inhaltlich abgeschlossen. Das bedeutet: Bestandsaufnahme, Findings, Risiken, Behebungspläne, Testmatrix und Priorisierung liegen vor. Es bedeutet ausdrücklich nicht, dass alle Findings behoben, alle Gerätetests ausgeführt oder das Produkt releasefähig sind.


## Phase 6.1 – Localization-Audit und Korrekturen

**Status:** Implementiert auf `main`; CI-Verifikation ausstehend.

- Geprüft wurden alle 18 Locale-JSON-Dateien (9 Kataloge × 2 Sprachen) sowie die zentralen Compose-Screens für Navigation, Einstellungen, First-Run, Instanzverwaltung, Domains, Tags und Short URLs.
- Vor Korrektur: 215 Keys je Sprache; Deutsch und Englisch hatten bereits identische Key-Strukturen.
- Gefundene Fehler: Settings-Titel/Tab-Keys, falsche Namespaces für Common-Actions und Language-Auswahl sowie fehlender Navigation-Footer-Key.
- Korrekturen: Locale-Keys und Katalogeinträge ergänzt/korrigiert; der Loader nutzt nun die jeweils andere unterstützte Sprache als Fallback.
- Nach Korrektur: 217 Keys je Sprache; keine Strukturabweichung zwischen Deutsch und Englisch. Der statische Abgleich der in den geprüften Screens direkt verwendeten String-Keys weist keine fehlenden Katalog-Keys mehr aus.
- Findings LOC-001 und LOC-002 sind in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md) dokumentiert.
- Offen: CI/JVM-Verifikation und erneuter Gerätetest auf Deutsch, Englisch und System. UI-Design, URL-Preview und First-Run-Redesign sind nicht Teil von Phase 6.1.


## Phase 6.2 – Design-System (2026-11-27)

Die Theme-Grundlagen wurden um eine verbindliche Typografie-Hierarchie und Shape-Tokens ergänzt. Die zentralen UI-Bausteine `LinkPilotCard`, `LinkPilotAlertDialog`, `SecondaryActionButton`, `DestructiveActionButton` und `StatusBanner` standardisieren Oberflächen, Dialoge, Aktionen und Zustände. `LinkPilotSpacing` stellt gemeinsame Abstands-Stufen bereit.

Die Instanzprofil-Cards, Settings-Cards, Short-URL-Cards sowie Short-URL-Detail- und Löschdialoge wurden auf die gemeinsamen Komponenten umgestellt. Die Short-URL-Detailansicht gruppiert Kurzlink, Zieladresse, Besuchszahl und Metadaten statt sie als unstrukturierte Textliste darzustellen. Profil- und Short-URL-Dialoge verwenden eine gemeinsame Dialogoberfläche.

**Dokumentation:** `docs/DESIGN-SYSTEM.md`; Findings und Roadmap wurden aktualisiert.  
**Reststatus:** CI-Verifikation und manuelle DEBUG-APK-Abnahme stehen noch aus. Weitere Screens können die Basiskomponenten in Folgephasen übernehmen. First-Run (6.3), URL-Preview (6.4) und Allgemein-Tab (6.5) bleiben ausdrücklich getrennt.  
**Nicht durchgeführt:** Emulator- und Android-Instrumentationstests, entsprechend der verbindlichen Projektvorgabe.


## Phase 6.2 Nachbesserung und Phase 6.3 – Navy Blue, Modals und First Run (2026-11-28)

**Status:** Implementierung direkt auf `main`; CI- und Geräteabnahme ausstehend.

- Die Dark-Palette wurde auf Navy Blue ausgerichtet: Background `#050C18`, Surface `#0B1728`, SurfaceVariant `#11243A`. Türkis ist ausschließlich Akzentfarbe.
- Die zentrale `LinkPilotAlertDialog`-Komponente verwendet explizit die Theme-Surface, kontrastreiche Textfarben und 0 dp Tonal Elevation. Damit wird ein Material-3-Tint-Overlay vermieden.
- Die Short-URL-Detailansicht gruppiert Kurzlink, Zieladresse, Aufrufe und Metadaten in kontrastreichen Navy-Flächen. URLs sind auswählbar und Detailinhalte scrollbar.
- Der First-Run wurde als eigenständiger Einrichtungsbildschirm mit Einführung, Fortschrittsanzeige, Verbindungsformular, Feldhilfen, Fehler-/Verbindungsstatus und lokalisiertem Sicherheitshinweis neu aufgebaut.
- Neue Texte wurden in den deutschen und englischen JSON-Katalogen ergänzt.

**Verifikation:** Der Standard-CI-Lauf nach den Änderungen muss JVM-Tests, Lint sowie Debug-/Release-Assembly bestätigen. Es wurden keine Emulator- oder Android-Instrumentationstests gestartet. Die visuelle Abnahme der Navy-Modals, der URL-Details und des First-Run bleibt auf einem realen Gerät erforderlich.


## VAL-001 – Server-URL ohne Domain-Endung (2026-11-29)

Die manuelle First-Run-Prüfung zeigte, dass eine Eingabe wie `https://bbbh` erst beim Netzwerkaufruf mit einem DNS-Fehler auffiel. Die zentrale Domain-Validierung wurde deshalb erweitert. Hostnamen ohne Domain-Endung werden vor dem Verbindungstest blockiert; First-Run und Instanz-Manager zeigen einen lokalisierten Feldfehler. Unit-Tests decken ungültige Hostnamen und gültige Domains ab. CI-Verifikation läuft nach den Commits.


## Phase 6.4 – URL-Preview-Rendering (2026-11-29)

Der Preview-Renderer wurde nach dem Gerätefeedback überarbeitet. Das bisherige Zeitlimit umfasste nicht die Wartezeit auf den globalen Render-Slot. Das neue 12-Sekunden-Gesamtlimit umfasst jetzt Slot-Akquise, WebView-Laden und Snapshot. Die WebView wird während des Renderns an das Activity-Fenster außerhalb des sichtbaren Viewports angehängt (mit Offscreen-Prerasterization), damit Android tatsächlich einen Render-Surface bereitstellt. Nach `onPageFinished` wartet der Renderer zusätzlich auf `postVisualStateCallback`, verwendet einen Software-Layer für den Bitmap-Draw und beendet den Renderer bei Hauptframe-Fehlern oder Renderprozess-Abbruch. Cache-Hits und der bestehende TTL-/Pruning-Vertrag bleiben erhalten.

**Verifikation:** CI deckt JVM-Tests, Lint und Debug-/Release-Assembly ab. Die tatsächliche Bitmap-Erzeugung bleibt eine manuelle Geräteabnahme; Android-Instrumentation-/Emulator-Tests werden gemäß Projektvorgabe nicht ergänzt.


## Phase 6.5 – Allgemeine App-Einstellungen (2026-11-29)

Die instanzübergreifenden Einstellungen enthalten nun einen Tab **Allgemein**. Dort lassen sich Karten- und Listenansicht, Website-Previews und Seitengröße (10/20/50/100) einstellen. Alle drei Werte werden über DataStore dauerhaft gespeichert. In der Listenansicht werden keine Preview-Komponenten erstellt; in der Kartenansicht werden Preview-WebViews bei deaktivierter Option vollständig übersprungen. Die API-Seitengröße wird vom ShortUrlsViewModel an Shlink übergeben. Nach einer Änderung wird auf Seite 1 neu geladen. Pagination-Aktionen werden nur bei mehr als einer Seite gerendert.

Die de/en-Locale-Kataloge wurden ergänzt und auf 30 identische Key-Pfade geprüft. JVM-Regressionstests prüfen Seitengrößen, Rücksetzen auf Seite 1 sowie Fallback-Verhalten für ungültige Werte. CI-Verifikation ist nach den Implementierungscommits erforderlich.

## Phase 7.1 – Release Readiness 1.0.0 (2026-11-29)

- **Status:** Repository- und Architektur-Audit abgeschlossen; Produktivcode unverändert.
- **Baseline:** `b83211b21f3dadad139006f906e8d2924222d827`.
- **Inventur:** 132 Git-Tree-Dateien, vier Gradle-Module, Hauptstack Kotlin/Compose/Retrofit/OkHttp/DataStore.
- **Größte Verantwortlichkeitscluster:** `ShortUrlsScreen.kt` 764 Zeilen, `LinkPilotApp.kt` 422 Zeilen, `RetrofitShortUrlRepository.kt` 347 Zeilen, `ShortUrlsViewModel.kt` 314 Zeilen und `SettingsScreen.kt` 311 Zeilen.
- **Neue Findings:** ARCH-701 bis ARCH-703, DATA-701, SEC-701, REL-701, CI-701 und DOC-701.
- **Wichtige positive Kontrollen:** Backup und Cleartext sind deaktiviert; API-Credentials werden per AES-GCM mit Android Keystore verschlüsselt; Shlink-Redirect-Following ist deaktiviert; direkte Analytics-/Advertising-/Crash-SDKs wurden in den Produktionsabhängigkeiten nicht gefunden.
- **Release-Risiken:** JavaScript ist in der Preview-WebView aktiv, obwohl Codekommentar und Architektur-Dokument JavaScript-Deaktivierung behaupten. DEBUG und Release verwenden denselben Signaturschlüssel. Beide Punkte benötigen Security-/Release-Entscheidung vor 1.0.0.
- **Nächste Phasen:** 7.2 Security/Privacy, 7.3 Codequalität/Refactoring, 7.4 CI/CD/Release-Infrastruktur, 7.5 Dokumentationskonsolidierung.

Vollständige Prüfergebnisse, Dateien, Risiken und Behebungspläne: [RELEASE-READINESS-AUDIT.md](RELEASE-READINESS-AUDIT.md).

## Phase 7.2 – Security & Privacy (2026-11-29)

Die statische Sicherheitsprüfung ist abgeschlossen und in [SECURITY-PRIVACY-AUDIT.md](SECURITY-PRIVACY-AUDIT.md) vollständig dokumentiert.

Bestätigt wurden Android-Backup-Deaktivierung, Cleartext-Verbot, AES-GCM/Android-Keystore-Credential-Schutz, Profil-ID-Bindung, Health-Check ohne API-Key, HTTPS-API-Header, deaktiviertes Redirect-Following und fehlendes HTTP-Logging im geprüften Netzwerkcode. Der API-Key wird nur für die bestimmungsgemäße Authentifizierung an den vom Nutzer konfigurierten Shlink-Server gesendet. Preview-Webseiten werden separat direkt vom Gerät geladen und können Drittanbieter-Ressourcen ansprechen.

Neue Findings: SEC-701 bis SEC-706 (WebView-JavaScript/Storage, Cookies, Preview-Cache, In-Memory-Credential-Cache, First-Run-Secret-State und Git-History-Scan).

**REL-701 – bewusste Nutzerentscheidung:** Der gemeinsame DEBUG-/Release-Keystore bleibt unverändert. Keine Trennung und keine Änderung der Signing-Konfiguration ohne neue ausdrückliche Freigabe. Der verbleibende Signatur-Risikokontext ist dokumentiert.

Prüfgrenzen: keine dynamische Netzwerk-/Speicheranalyse, kein vollständiger transitive Dependency-CVE-Scan und kein vollständiger Git-History-Secret-Scan. Keine Emulator- oder Instrumentationstests. Produktivcode wurde in Phase 7.2 nicht verändert.

## Phase 7.3 – Codequalität und Struktur (2026-11-29)

Die statische Codequalitäts- und Strukturprüfung wurde auf Baseline `45811dbaf35836b8cfbbf37019c7238de73a63e3` abgeschlossen. Der Git-Tree enthält 134 Dateien, darunter 52 Kotlin-Dateien (39 Produktions- und 13 Testdateien) in vier Gradle-Modulen.

Bestätigt wurden die bereits bekannten Verantwortlichkeitscluster ARCH-701/702 und DATA-701. Zusätzlich wurden ARCH-704 (Data-Layer-Exception direkt im ShortUrlsViewModel), ARCH-705 (generische Komponenten außerhalb des Designsystem-Moduls) und CODE-701 (Import-/Header-Duplikate) dokumentiert. ARCH-703 bleibt eine Beobachtung: Das manuelle Dependency-Wiring in MainActivity ist derzeit noch vertretbar; ein kleiner AppContainer ist erst bei weiterem Wachstum sinnvoll.

Die Domain-Schicht ist im Grundsatz plattformunabhängig und Data hängt korrekt von Domain ab. Die konkrete Ausnahme in der Präsentationsschicht ist der Import von `ShlinkApiException` im ShortUrlsViewModel. Die Teststruktur umfasst 13 Kotlin-Testdateien: sieben in App, zwei in Data und vier in Domain. WebView-Rendering bleibt wegen der engen Kopplung an die Screen-Datei nur begrenzt isoliert testbar.

**Ergebnis:** Audit und Maßnahmenplanung abgeschlossen; kein Produktivcode geändert. Refactorings benötigen jeweils eine separate Freigabe. Keine Emulator-/Instrumentationstests. Zum Prüfzeitpunkt waren CI-Runs für die Baseline noch pending/in progress; ein grüner Abschluss wird nicht behauptet.

Vollbericht und konkrete Abnahmekriterien: [CODE-QUALITY-STRUCTURE-AUDIT.md](CODE-QUALITY-STRUCTURE-AUDIT.md).

**REL-701:** Der gemeinsame DEBUG-/Release-Keystore bleibt unverändert. Diese Nutzerentscheidung ist keine Refactoring-Maßnahme.


## Phase 7.4 – CI/CD und Release-Infrastruktur (2026-11-29)

Die CI/CD- und Release-Infrastruktur wurde read-only geprüft. Vollbericht: [CI-CD-RELEASE-AUDIT.md](CI-CD-RELEASE-AUDIT.md).

- Android CI #504 auf Commit `a96dba7d4679123a5624d8bc52ca8e1febae15c9` erfolgreich: JVM-Tests, Lint, DEBUG- und Release-Assembly sowie Testreport-Upload.
- Manual Debug APK #18 auf `b83211b21f3dadad139006f906e8d2924222d827` erfolgreich; das ist ein älterer Stand.
- Kein erfolgreicher manueller Release-APK-Build im geprüften Actions-Verlauf nachgewiesen. Das Release-Artefakt bleibt ein offener P0-Nachweis.
- Neue bzw. bestätigte Findings: CI-701 (Action-SHA-Pinning), CI-702 (Core-Testreports fehlen im Upload), CI-703 (Dependency Locking/Verification fehlt), CI-704 (kein bestätigter Main-Branch-CI-Zwang), REL-702 (Zertifikats-Fingerprint nicht geprüft), REL-703 (ungenutzte Build-Note-Eingaben).
- Positive Kontrollen: minimale Workflow-Berechtigungen, getrennte manuelle DEBUG-/Release-Builds, Runner-Keystore-Bereinigung, APK-Signatur-/Paket-ID-Prüfung, Release-SHA-256 und Gradle-Wrapper-Prüfsumme.

**Status:** Audit und Dokumentation abgeschlossen; keine Workflow-, Gradle-, Signing- oder Secret-Änderungen vorgenommen. Kein Emulator und keine Android-Instrumentationstests.

**REL-701:** Gemeinsamer DEBUG-/Release-Keystore bleibt unverändert. Kein Release 1.0.0 und kein Store-Upload in dieser Phase.


## Phase 7.5 – Zentraler Audit- und Maßnahmenplan (2026-11-29)

**Status:** Konsolidierung abgeschlossen; keine technische Behebung und keine Release-Freigabe.

Der zentrale [RELEASE-1.0.0-REMEDIATION-PLAN.md](RELEASE-1.0.0-REMEDIATION-PLAN.md) führt die Befunde aus Phase 7.1 bis 7.4 sowie die historischen Findings aus Phase 1–6 zusammen. Er enthält:
- verbindliche Scope-Matrix für implementierte, nicht bestätigte und zukünftige 1.0.0-Funktionen,
- Privacy-/Datenfluss-Baseline für API-Key, Shlink-Kommunikation, Website-Previews und lokale Cache-Daten,
- Finding-ID-Crosswalk mit Root-Cause-Konsolidierung,
- zehn priorisierte Work Packages WP-01 bis WP-10,
- Abhängigkeiten, Reihenfolge und konkrete Abnahmekriterien,
- vollständige Release-1.0.0-Gates und Pflichtfelder für das Release-Protokoll.

**P0:** Preview-Sicherheit, Credential-Lifecycle/History-Scan, API-Datenintegrität, Profil-/Request-Races und finale signierte Release-Artefaktkette.  
**P1:** Fehlergrenzen, größere Architektur-/Datei-Refactorings, CI-Supply-Chain, Dokumentations-/Scope-Konsistenz, Lokalisierung und Assets.  
**P2:** optionale Wartbarkeit und Qualitätsmetriken.

Explizite Grenzen:
- **REL-701 bleibt akzeptiert und unverändert:** gemeinsamer DEBUG-/Release-Keystore.
- Keine Pull Requests; Änderungen ausschließlich direkt auf `main`.
- Keine Android-Instrumentationstests und keine Emulatorläufe; JVM-Tests plus manuelle echte Geräteprüfung.
- Kein automatischer Store-Publish und keine AAB-Erstellung im aktuellen Distributionsweg.
- Keine technische Umsetzung, Versionserhöhung oder Veröffentlichung in Phase 7.5.

### CI-Nachweis der Phase-7.4-Baseline

Android CI #508 ist erfolgreich für Commit `ac2d9523f26d30ace934d3d658112cf3464c7c95`. Der Lauf umfasst JVM-Tests, Lint sowie DEBUG-/Release-Assembly. Ein signierter manueller Release-APK-Build ist damit nicht nachgewiesen.

Run: https://github.com/maralexofficial/shlink-android-app/actions/runs/46258548565

**Nächster Schritt:** Separate Freigabe für Phase 7.6 und einzelne P0-Umsetzungspakete. Die Konsolidierung selbst erteilt keine Umsetzungsfreigabe.


## Phase 7.6 – P0-Remediation (Zwischenstand)

First-Run-Credential-State wird bei Erfolg und Dispose geleert. Die Preview-WebView wurde auf JavaScript-/Storage-/Cookie-freien Betrieb umgestellt und beim Teardown bereinigt. Shlink-v3-Tags werden mit `page`/`itemsPerPage` vollständig paginiert; ein JVM-MockWebServer-Test prüft mehrseitige Antworten. Profilbezogene Retrofit-Cache-Invalidierung (inklusive Abbruch laufender Calls und Generation-Guard) sowie Preview-Cache-Löschung bei Profil-Delete sind inzwischen implementiert und mit JVM-Tests abgesichert. Offen bleiben SEC-703 (Nicht-Caching-Strategie für sensible URLs), SEC-706 (Git-History-Secret-Scan), deterministische Race-Tests für verspätete Antworten und manuelle Geräteprüfungen. Die Detailbewertung steht in [PHASE-7.6-P0-REMEDIATION.md](PHASE-7.6-P0-REMEDIATION.md).
