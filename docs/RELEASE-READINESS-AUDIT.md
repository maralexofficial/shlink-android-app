# LinkPilot 1.0.0 – Release Readiness Audit

**Phase:** 7.1 – Repository- und Architektur-Audit  
**Status:** Analyse abgeschlossen; Befunde dokumentiert, keine Produktivcodeänderungen  
**Branch:** `main`  
**Audit-Baseline:** `b83211b21f3dadad139006f906e8d2924222d827`  
**Prüfdatum:** 2026-11-29

## 1. Prüfauftrag und Grenzen

Phase 7.1 wurde als read-only Repository- und Architekturprüfung ausgeführt. Es wurden Repository-Metadaten, der vollständige Git-Dateibaum, Modul-/Gradle-Konfiguration, zentrale Kotlin-Dateien, Manifest, Workflows sowie Architektur-, Datenschutz- und Release-Dokumentation untersucht.

**Nicht durchgeführt:** Änderungen an Produktivcode, Refactoring, Änderung von Version/Branding, Release-Erstellung, Geräte-/Emulator-Tests, dynamische Laufzeitanalyse, vollständiger transitive Dependency-/CVE-Scan, vollständige Git-Historien-/Secret-Scanning-Auswertung. Diese gehören in nachfolgende freizugebende Phasen.

## 2. Repository-Baseline

| Merkmal | Befund |
| --- | --- |
| Repository | `maralexofficial/shlink-android-app` |
| Sichtbarkeit | Private GitHub-Repository |
| Default-Branch | `main` |
| Dateien im rekursiven Git-Tree | 132 |
| Gradle-Module | 4: `:app`, `:core:domain`, `:core:data`, `:core:designsystem` |
| Application ID | `xyz.maralex.linkpilot` |
| minSdk / targetSdk | 26 / 36 |
| compileSdk | 36 |
| JVM-Target | 21 |
| App-Version bei Baseline | `versionName = 0.1.0`, `versionCode = 1` |
| Hauptstack | Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Retrofit, OkHttp, DataStore |
| CI | JVM-Tests, Lint, assembleDebug und assembleRelease |
| Release-Ausgabe | Manuell signierte APK als Workflow-Artefakt; kein automatischer GitHub-Release-Publish |

Der Tree enthält 132 Dateien. Die Android-Produktivlogik ist in vier Module getrennt. Die Trennung Domain/Data/Designsystem ist grundsätzlich sinnvoll; der größte strukturelle Druck liegt aktuell in einzelnen UI- und Data-Implementierungsdateien, nicht in der Anzahl der Gradle-Module.

## 3. Größen- und Verantwortlichkeitsinventur

Die folgenden Zahlen wurden direkt aus dem aktuellen Quelltext gezählt. Zeilenwerte können sich nach Änderungen verschieben.

| Datei | Zeilen | Deklarierte Funktionen | Erste Einschätzung |
| --- | ---: | ---: | --- |
| `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt` | 764 | 17 | Überlastet: Screen, Karten-/Listen-UI, Details, Create/Edit-Dialoge sowie WebView-Preview, Rendering und Cache |
| `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotApp.kt` | 422 | 15 | Navigation, Drawer, Destination-Auflösung und App-Shell stark gebündelt |
| `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt` | 347 | 28 | API-Vertrag, HTTP-Client/Cache, Auth-Interceptor, Fehlerbehandlung und JSON-Mapping gebündelt |
| `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt` | 314 | 14 | Laden, Suche/Filter, Metadaten, Profilwechsel, Details und Mutation-Koordination |
| `app/src/main/java/xyz/maralex/linkpilot/ui/SettingsScreen.kt` | 311 | 7 | Tab-Navigation und mehrere Einstellungsbereiche in einer Datei |
| `app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesContent.kt` | 273 | 3 | Profilübersicht, Karten und Editor-/Löschdialoge |
| `app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesViewModel.kt` | 202 | 10 | Profil-CRUD, Verbindungstests, Mutationsreservierung und UI-Zustände |
| `app/src/main/java/xyz/maralex/linkpilot/ui/FirstRunSetupScreen.kt` | 162 | 1 | Aktuell überschaubar; API-Key-Eingabe und Setup-UI |
| `app/src/main/java/xyz/maralex/linkpilot/MainActivity.kt` | 94 | 2 | Composition Root und manuelles Dependency-Wiring |

### ARCH-701 – ShortUrlsScreen ist ein UI-/Infrastruktur-Monolith

- **Priorität:** Hoch
- **Datei:** `ui/ShortUrlsScreen.kt`
- **Befund:** 764 Zeilen enthalten gleichzeitig Compose-Screen-Aufbau, Karten-/Listen-Elemente, Detail-Dialog, Editor-Flow, URL-Preview-Komponente sowie den vollständigen WebView-Renderer und Disk-Cache.
- **Risiko:** UI-Änderungen können Render-/Cache-Lifecycle beeinflussen; schwer isolierbare Tests und unnötig große Review-Oberfläche.
- **Behebungsplan:** Preview in eigenständige Infrastruktur (Renderer, Cache, Policy) auslagern; Short-URL-Card/List-Item und Detail-/Editor-Dialoge in getrennte UI-Dateien verschieben; Screen auf State-Orchestrierung und Layout reduzieren.
- **Verifikation:** Preview-Lifecycle separat testbar; Compose-UI-Komponenten ohne WebView-Abhängigkeit; bestehende Short-URL-Flows unverändert.

### ARCH-702 – LinkPilotApp bündelt Navigation und App-Shell

- **Priorität:** Mittel
- **Datei:** `ui/LinkPilotApp.kt`
- **Befund:** 422 Zeilen und 15 Funktionen bündeln Navigation, Drawer, aktive Instanz, globale/instanzbezogene Ziele und Screen-Routing.
- **Risiko:** Änderungen an Navigationsstruktur oder Drawer wirken auf dieselbe große Datei; Routing- und Darstellungscode sind nicht sauber getrennt.
- **Behebungsplan:** Destination-/Routing-Resolver, Drawer-Inhalt und App-Shell in kleine Verantwortlichkeiten teilen; Navigation-State weiterhin zentral und testbar halten.
- **Verifikation:** Navigation-State-Tests für global/instanzbezogen, Back-Stack und Profilwechsel; keine doppelten Navigationsquellen.

### DATA-701 – RetrofitShortUrlRepository übernimmt zu viele Aufgaben

- **Priorität:** Hoch
- **Datei:** `core/data/.../RetrofitShortUrlRepository.kt`
- **Befund:** 347 Zeilen und 28 Funktionen enthalten Retrofit-Service-Vertrag, Client-/Service-Cache, Authentifizierungsinterceptor, Timeout-Konfiguration, API-Aufrufe, Problem-Details-Mapping und JSON-zu-Domain-Mapping.
- **Risiko:** API-Transport, Authentifizierung und Datenkonvertierung sind eng gekoppelt; Änderungen am API-Vertrag erschweren isolierte Tests.
- **Behebungsplan:** Service-Interface, profilgebundene Client-Fabrik, API-Fehler-Mapper und Response-/DTO-Mapper getrennt kapseln. Keine zusätzliche Abstraktion ohne konkrete Wiederverwendung oder Testnutzen.
- **Verifikation:** MockWebServer-Vertragstests bleiben erhalten; Tests für Profilisolation, Credential-Wechsel, Fehlerantworten und Mapping.

### ARCH-703 – Composition Root ist manuell in MainActivity verdrahtet

- **Priorität:** Niedrig bis mittel
- **Datei:** `MainActivity.kt`
- **Befund:** Repositories, Use Cases und ViewModel-Factory werden direkt in der Activity erzeugt.
- **Risiko:** Mit wachsender App entstehen weitere Konstruktor-/Wiring-Aufgaben in einer Android-Lifecycle-Klasse; gemeinsame Instanzen sind nicht in einem expliziten App-Container dokumentiert.
- **Behebungsplan:** Bei Bedarf einen kleinen `AppContainer`/Dependency-Provider einführen; keine DI-Bibliothek nur aus Stilgründen hinzufügen.
- **Verifikation:** genau eine Repository-Instanz pro App-Prozess, ViewModels erhalten dieselben Abhängigkeiten, Tests können den Container ersetzen.

## 4. Vorläufige sicherheits- und releasebezogene Beobachtungen

Diese Punkte wurden bei der Architekturprüfung sichtbar und werden in Phase 7.2 vollständig bewertet. Sie sind noch keine abgeschlossene Security-Freigabe.

### SEC-701 – WebView-Konfiguration widerspricht Dokumentation und Renderer-Kommentar

- **Priorität:** Hoch – Security-Review erforderlich
- **Datei:** `ui/ShortUrlsScreen.kt`, Funktion `UrlPreviewCache.render`
- **Codebefund:** Die WebView setzt `javaScriptEnabled = true`. Der KDoc direkt am Preview-Cache beschreibt dagegen einen JavaScript-deaktivierten Renderer; auch `docs/ARCHITECTURE.md` behauptet, JavaScript sei deaktiviert.
- **Risiko:** Zielseiten sind externe, vom Nutzer bzw. Shlink gelieferte URLs. JavaScript der Zielseite wird im Preview-Kontext ausgeführt. Eine native JavaScript-Bridge ist im geprüften Code nicht vorhanden; dennoch sind Skriptausführung, externe Subressourcen und mögliche Tracking-/Netzwerkzugriffe zu bewerten.
- **Behebungsplan:** In Phase 7.2 entscheiden, ob JavaScript für den Preview-Zweck erforderlich ist. Wenn nicht, deaktivieren und testen. Wenn ja, Bedrohungsmodell, Navigation, Subressourcen, Safe Browsing, Cookies/Storage und Prozessisolation dokumentieren.
- **Verifikation:** tatsächliche WebSettings zur Laufzeit prüfen; keine API-Credentials oder lokalen App-Daten im WebView-Kontext; Dokumentation muss dem Code entsprechen.

### REL-701 – DEBUG und Release verwenden denselben Signaturschlüssel

- **Priorität:** Hoch – Release- und Schlüsselmanagement-Review erforderlich
- **Dateien:** `app/build.gradle.kts`, `.github/workflows/debug-build.yml`, `.github/workflows/release-apk.yml`
- **Codebefund:** Gradle konfiguriert denselben `LINKPILOT_*`-Keystore für den DEBUG- und Release-Build. Beide manuellen Workflows laden dieselben Repository-Secrets.
- **Risiko:** Der DEBUG-Build ist üblicherweise debuggable und wird als Testartefakt verteilt. Wird er mit dem Produktionsschlüssel signiert, wird die Vertrauensgrenze zwischen Test- und Release-Artefakten unnötig reduziert. Ein Debug-Artefakt kann außerdem mit derselben Signatur wie Release installiert/aktualisiert werden.
- **Behebungsplan:** Vor Release in Phase 7.2/7.4 eine getrennte DEBUG-Signatur gegenüber dem dedizierten Release-Schlüssel prüfen; Release-Schlüsselzugriff auf minimal erforderliche Workflows begrenzen und Rotation/Recovery dokumentieren.
- **Verifikation:** Zertifikats-Fingerprints der Debug- und Release-APK vergleichen; Debug darf nicht mit dem offiziellen Release-Zertifikat signiert sein, sofern keine begründete Ausnahme beschlossen wird.

### CI-701 – GitHub Actions verwenden bewegliche Versions-Tags

- **Priorität:** Mittel – Supply-Chain-Prüfung
- **Dateien:** alle drei `.github/workflows/*.yml`
- **Codebefund:** Actions werden mit Tags wie `actions/checkout@v4`, `actions/setup-java@v4`, `gradle/actions/setup-gradle@v4`, `android-actions/setup-android@v3` und `actions/upload-artifact@v4` referenziert, nicht mit unveränderlichen Commit-SHAs.
- **Risiko:** Ein Tag kann auf eine andere Action-Version zeigen; die Pipeline ist nicht vollständig unveränderlich reproduzierbar.
- **Behebungsplan:** In Phase 7.4 vertrauenswürdige Action-Releases verifizieren und auf vollständige Commit-SHAs pinnen; Update-Prozess dokumentieren.
- **Verifikation:** Workflow-Linter und erfolgreicher CI-Lauf nach dem Pinning.

## 5. Positive Kontrollen – im Quellcode bestätigt

- `AndroidManifest.xml` deklariert nur `INTERNET` und `ACCESS_NETWORK_STATE`; `allowBackup=false` und `usesCleartextTraffic=false` sind gesetzt.
- Profil-Credentials werden getrennt von Profilmetadaten gespeichert. AES/GCM/NoPadding nutzt Android Keystore; Profil-ID wird als AAD verwendet.
- Die Shlink-HTTP-Clients deaktivieren HTTP- und HTTPS-Redirect-Following.
- Der API-Key wird als `X-Api-Key` an die vom Nutzer konfigurierte Shlink-Instanz gesendet; der Health-Check lässt den Header aus.
- Im geprüften direkten Produktionsdependency-Set sind keine Analytics-, Advertising- oder Crash-Reporting-SDKs deklariert. Transitive Abhängigkeiten und Laufzeitziele sind damit noch nicht vollständig bewertet.
- Keine `Log.d`, `Log.e`, `println`, Firebase- oder Crashlytics-Treffer in der durchsuchten Codebasis. Das ist eine statische Suchkontrolle, kein vollständiger Laufzeitnachweis.

**Wichtige Datenfluss-Abgrenzung:** API-Key und Profilzugangsdaten sollen lokal gespeichert bleiben. Für bestimmungsgemäße Shlink-Funktionen wird der API-Key über HTTPS an genau die konfigurierte Shlink-Instanz gesendet. Die Website-Vorschau lädt außerdem die vom Nutzer gespeicherte Zielseite direkt auf dem Gerät; dadurch sieht der Zielserver die übliche Netzwerkverbindung des Geräts und kann eigene Drittressourcen laden. Diese Preview-Kommunikation ist kein Upload des Shlink-API-Keys, muss aber in der Datenschutzbeschreibung transparent sein.

## 6. Dokumentations- und Scope-Abweichungen

### DOC-701 – Technische Spezifikation ist nicht mehr deckungsgleich mit der implementierten App

- **Priorität:** Mittel
- **Datei:** `docs/TECHNICAL-SPECIFICATION.md`
- **Befund:** Das Dokument trägt weiterhin Phase EP1 / Stand 2026-11-25 und beschreibt Funktionen wie Analytics, Sharesheet, QR-Code und eigenständige Verwaltung als MVP-/Kernumfang, obwohl README und aktueller Code diese Funktionen teilweise als Future Scope oder nicht implementiert abgrenzen. Es beschreibt außerdem Android-Strings-Ressourcen, während die sichtbare App-Lokalisierung aus JSON-Assets geladen wird.
- **Risiko:** Produktumfang, Abnahmekriterien und Release-Versprechen sind nicht zuverlässig.
- **Behebungsplan:** In Phase 7.5 Feature-Matrix (implementiert/teilweise/nicht implementiert/geplant) aus aktuellem Code ableiten und Spezifikation aktualisieren.
- **Verifikation:** README, Architektur, technische Spezifikation, Privacy-Dokument und Release-Checkliste verwenden dieselbe Scope-Matrix.

## 7. Priorisierte nächste Schritte

| Phase | Schwerpunkt | Ergebnis |
| --- | --- | --- |
| 7.2 | Security-/Privacy-Audit | Secret-Fluss, WebView, Netzwerk, Storage, Backup, Logs, Abhängigkeiten und Schlüsselgrenzen vollständig bewerten |
| 7.3 | Codequalität und Refactoring-Plan | große Dateien, Single Responsibility, Duplikate, Wiederverwendung und Testbarkeit systematisch erfassen |
| 7.4 | CI/CD und Release-Infrastruktur | Actions pinning, Signing-Trennung, Artefaktprüfung, Reproduzierbarkeit und Build-Gates |
| 7.5 | Dokumentation und Release-Maßnahmenplan | Findings konsolidieren, Prioritäten, Blocker und Abnahmekriterien für 1.0.0 |

## 8. Phase-7.1-Abnahme

Phase 7.1 hat Repository-Inventur und Architekturprüfung abgeschlossen. Es wurden ausschließlich Dokumentationsdateien ergänzt; Produktivcode, Version und Signing-Konfiguration wurden nicht verändert.

**Offene Freigabeblocker werden nicht in Phase 7.1 behoben.** Die Befunde SEC-701, REL-701 und CI-701 müssen vor einem Release in den jeweiligen freizugebenden Phasen bewertet und entweder behoben oder mit dokumentierter Begründung akzeptiert werden.
