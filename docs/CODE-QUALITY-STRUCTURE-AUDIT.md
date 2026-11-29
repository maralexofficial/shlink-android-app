# Phase 7.3 – Codequalität und Struktur-Audit

**Datum:** 2026-11-29  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Prüf-Baseline:** `45811dbaf35836b8cfbbf37019c7238de73a63e3`  
**Status:** Statische Analyse abgeschlossen; Refactorings nicht freigegeben und nicht ausgeführt.

## 1. Ziel und Prüfumfang

Untersucht wurden Verantwortlichkeiten und Größen der Kotlin-Dateien, Modulgrenzen, Abhängigkeitsrichtung, ViewModel-/Repository-Zuschnitt, wiederverwendbare UI-Komponenten, erkennbare Duplikate sowie die vorhandene Teststruktur.

Die Prüfung erfolgte read-only anhand des Git-Trees und der Quelltexte auf `main`. Es wurden keine Produktivcodeänderungen vorgenommen. Es wurden keine Emulator- oder Android-Instrumentationstests gestartet.

## 2. Repository-Baseline

| Kennzahl | Ergebnis |
| --- | ---: |
| Dateien im Git-Tree | 134 |
| Kotlin-Dateien gesamt | 52 |
| Kotlin-Produktivdateien | 39 |
| Kotlin-Testdateien | 13 |
| Gradle-Module | 4 |
| Produktions-Kotlin-Quelltext | ca. 197,8 KB |
| Kotlin-Testquelltext | ca. 52,5 KB |

### Modulübersicht

| Modul | Aufgabe | Bewertung |
| --- | --- | --- |
| `:app` | Android-Einstieg, Navigation, Screens, ViewModels und App-State | Enthält mehrere große UI-Verantwortlichkeitscluster |
| `:core:domain` | Plattformunabhängige Modelle, Repository-Ports und Use Cases | Saubere Grundlage; keine Android-/HTTP-Abhängigkeit festgestellt |
| `:core:data` | DataStore, Android Keystore, Retrofit-/OkHttp-Zugriff und Repository-Implementierungen | Grundsätzlich korrekt von Domain abhängig; einzelne Implementierungen sind zu umfangreich |
| `:core:designsystem` | Theme und zentrale Design-Tokens | Modul wird noch nicht für alle generischen UI-Komponenten genutzt |

Die grundlegende Abhängigkeitsrichtung `:app` → Domain/Data/Designsystem sowie Data → Domain ist vorhanden. Eine konkrete Verletzung besteht jedoch beim Import einer Data-Layer-Exception in einem ViewModel (ARCH-704).

## 3. Größen- und Verantwortlichkeitsinventur

Die Dateigröße ist ein Indikator, kein eigenständiger Qualitätsmangel. Die Bewertung basiert deshalb zusätzlich auf den tatsächlich enthaltenen Verantwortlichkeiten.

| Datei | Zeilen | Bytes | Bewertung |
| --- | ---: | ---: | --- |
| `ui/ShortUrlsScreen.kt` | 764 | 41.248 | Hoch – Screen, Dialoge und Preview-Renderer in einer Datei |
| `ui/LinkPilotApp.kt` | 422 | 21.902 | Mittel – Einstieg, Navigation, Drawer, Dashboard und Connectivity |
| `core/data/.../RetrofitShortUrlRepository.kt` | 347 | 14.470 | Hoch – Transport, Client-Cache, Fehler- und JSON-Mapping |
| `ui/ShortUrlsViewModel.kt` | 314 | 12.975 | Beobachten – umfangreiche, aber zusammenhängende Feature-Orchestrierung |
| `ui/SettingsScreen.kt` | 311 | 14.395 | Beobachten – mehrere Settings-Tabs; aktuell nachvollziehbar gegliedert |
| `ui/ConnectionProfilesContent.kt` | 273 | 15.509 | Beobachten – Screen und Profilkarte; kein isolierter Split-Zwang |
| `ui/ConnectionProfilesViewModel.kt` | 202 | 8.386 | Beobachten – Profiloperationen und Zustandskoordination |

### Bewertung der großen Dateien

#### `ShortUrlsScreen.kt`

Die Datei enthält:
- Short-URL-Übersicht und responsive Header-Darstellung,
- Karten- und Listenkomponenten,
- Detail- und Bearbeitungsdialoge,
- Preview-Composable,
- WebView-Erzeugung, Navigation und Lifecycle,
- Bitmap-Snapshot-Erzeugung,
- Cache-Laden, TTL-Prüfung und Größen-Pruning,
- Activity-/Context-Hilfsfunktion.

Das ist eine bestätigte Vermischung von UI-Komposition, Interaktionsdialogen und technischer Preview-Infrastruktur. Insbesondere die WebView-Lifecycle-Logik ist nicht unabhängig vom Screen testbar.

#### `LinkPilotApp.kt`

Die Datei enthält App-Einstiegsentscheidung, Drawer-Aufbau, Navigationszustand, Routing, Dashboard, Instanzeinstellungen, Offline-Banner und Network-Callback-Beobachtung. Die Navigation ist funktional, aber die Datei hat mehrere unabhängig änderbare Gründe für Änderungen.

#### `RetrofitShortUrlRepository.kt`

Die Repository-Implementierung enthält API-Endpunktdefinitionen, profilbezogene Retrofit-/OkHttp-Erzeugung und Cache, Request-Aufbau, Response-Auswertung, Problem-Details, Secret-Redaktion und JSON-zu-Domain-Mapping. Die Klasse ist damit mehr als ein Repository-Orchestrator.

## 4. Findings

### ARCH-701 – ShortUrlsScreen bündelt UI und Preview-Infrastruktur

- **Priorität:** Hoch
- **Status:** Offen – Refactoring-Plan
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt`
- **Befund:** 764 Zeilen; Screen, Cards, Listenzeile, Editor-Dialog und vollständige WebView-/Snapshot-/Cache-Infrastruktur liegen in einer Datei.
- **Risiko:** Änderungen am Preview-Lifecycle können UI-Verhalten beeinflussen. Rendering, Cache und Compose-State sind nur eingeschränkt getrennt testbar. Die Datei ist schwer zu navigieren und Review-Änderungen werden unnötig breit.
- **Behebungsplan:**
  1. `ShortUrlsScreen.kt` auf Screen-Komposition und State-Anbindung reduzieren.
  2. Karten- und Listenkomponenten in eigene UI-Dateien verschieben.
  3. `ShortUrlEditorDialog` samt Form-State und Validierung separieren.
  4. Preview in eine klar abgegrenzte Komponente und einen injizierbaren Renderer/Cache-Service aufteilen.
  5. Activity-/WebView-Lifecycle und Cache-I/O aus der Screen-Datei entfernen.
  6. Vorhandene Cache-Policy-Tests beibehalten; geräteabhängiges WebView-Verhalten manuell auf einem echten Android-Gerät abnehmen.
- **Abnahmekriterien:** Screen enthält keine WebView-/Bitmap-/Dateisystem-Infrastruktur; Preview kann unabhängig deaktiviert und aufgerufen werden; bestehende Karten-/Listen-/Dialogfunktionen bleiben unverändert; JVM-Tests, Lint und Debug-Assembly erfolgreich.

### ARCH-702 – LinkPilotApp vereint Navigation und mehrere App-Bereiche

- **Priorität:** Mittel
- **Status:** Offen – Refactoring-Plan
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotApp.kt`
- **Befund:** 422 Zeilen mit App-Startzuständen, Navigation Shell, Drawer, Routing, Dashboard, Instanzeinstellungen und Netzwerkstatus.
- **Risiko:** Navigationsänderungen und Screen-Änderungen landen im selben zentralen File; Zuständigkeiten und Testgrenzen sind unnötig eng gekoppelt.
- **Behebungsplan:**
  1. Navigation Shell und Drawer in eigene Dateien aufteilen.
  2. Dashboard und Instanzeinstellungen als eigenständige Screens führen.
  3. Netzwerkstatus-Beobachtung in einen separaten Composable-/State-Adapter verschieben.
  4. App-Start-/First-Run-Entscheidung vom eigentlichen Navigation Shell trennen.
  5. Navigationsregeln und Back-Stack-Verhalten unverändert lassen.
- **Abnahmekriterien:** Jede Datei besitzt einen klaren UI-/Navigationszweck; bestehende Navigation, Drawer und Zurück-Verhalten bleiben gleich; bestehende Navigation-State-Tests und Standard-CI sind erfolgreich.

### DATA-701 – RetrofitShortUrlRepository vereint Transport, Cache und Mapping

- **Priorität:** Hoch
- **Status:** Offen – Refactoring-Plan
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** 347 Zeilen; API-Vertrag, Client-/Service-Cache, HTTP-Fehlerbehandlung, Secret-Redaktion und JSON-Mapping sind in einer Implementierung zusammengefasst.
- **Risiko:** Änderungen an Shlink-Transport, Authentifizierung oder JSON-Schema erhöhen die Änderungsfläche und erschweren gezielte Tests.
- **Behebungsplan:**
  1. Retrofit-API-Interface in eine eigene Datei verschieben.
  2. Profilbezogene OkHttp-/Retrofit-Erzeugung und Cache in eine Client-Factory kapseln.
  3. JSON-Response-Mapping in dedizierte Mapper auslagern.
  4. Problem-Details und HTTP-Fehler in einem Data-Layer-Mapper normalisieren.
  5. Repository auf Domain-Port-Implementierung und Orchestrierung begrenzen.
  6. Credential-Fingerprint, Profilisolation, Secret-Redaktion und Nicht-Wiederholung nicht-idempotenter Mutationen regressionssicher erhalten.
- **Abnahmekriterien:** Repository enthält keine umfangreichen Inline-JSON-Mapper; Client-Caching bleibt profilgebunden; bestehende MockWebServer-Tests und neue Mapper-/Fehlertests sind erfolgreich.

### ARCH-704 – ViewModel importiert eine konkrete Data-Layer-Exception

- **Priorität:** Hoch
- **Status:** Offen – Abhängigkeitsgrenze korrigieren
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`
- **Befund:** Das ViewModel importiert `ShlinkApiException` aus `:core:data` und verzweigt direkt anhand konkreter HTTP-Statuscodes.
- **Risiko:** Präsentationslogik kennt Transport-/Data-Implementierungsdetails. Der Domain-Port ist an dieser Stelle nicht mehr die einzige Grenze zwischen UI und Data.
- **Behebungsplan:**
  1. Einen transportneutralen Fehlervertrag in `:core:domain` definieren (z. B. stabile Fehlerkategorien und optionale Status-/Detailinformationen).
  2. Data-Layer übersetzt HTTP-/Shlink-Problem-Details in den Domain-Vertrag.
  3. ViewModel mappt Domain-Fehler auf UI-Fehler-Keys.
  4. Keine HTTP-Statuscode-Verzweigung und keinen Import aus `:core:data` im ViewModel belassen.
  5. Tests für 401/403/404/409/422/429/5xx, unbekannte Fehler und Secret-Redaktion ergänzen.
- **Abnahmekriterien:** Keine Imports aus `:core:data` in UI-/ViewModel-Paketen; Fehlerverhalten und lokalisierte UI-Fehler bleiben erhalten; Domain bleibt plattformunabhängig.

### ARCH-705 – Generische UI-Komponenten liegen außerhalb des Designsystem-Moduls

- **Priorität:** Mittel
- **Status:** Offen – Konsolidierungsentscheidung
- **Dateien:** `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotComponents.kt`, `:core:designsystem`
- **Befund:** `:core:designsystem` stellt im Wesentlichen das Theme bereit. Generische Komponenten wie `LinkPilotCard`, `LinkPilotAlertDialog`, `SecondaryActionButton`, `DestructiveActionButton` und `StatusBanner` liegen dagegen im App-Modul.
- **Risiko:** Die Modulgrenze bildet das tatsächliche Designsystem nur teilweise ab; wiederverwendbare visuelle Bausteine sind an das App-Paket gebunden.
- **Behebungsplan:** Komponenten einzeln auf App-spezifische Locale-/Feature-Abhängigkeiten prüfen. Nur generische, themebasierte Bausteine in `:core:designsystem` verschieben. Keine künstliche Abstraktion und keine Verlagerung von Feature-UI.
- **Abnahmekriterien:** Designsystem enthält ausschließlich wiederverwendbare, app-unabhängige UI-Bausteine; keine zyklische Abhängigkeit; Screens behalten visuell identisches Verhalten.

### ARCH-703 – Manuelles Dependency-Wiring in MainActivity

- **Priorität:** Niedrig/Mittel
- **Status:** Beobachten – bestehendes Finding aus Phase 7.1
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/MainActivity.kt`
- **Befund:** Repositories und Use Cases werden manuell im Activity-Composition-Root erzeugt und über eine eigene ViewModel-Factory injiziert.
- **Bewertung:** Das ist bei der aktuellen Größe noch nachvollziehbar und kein Anlass, ein DI-Framework einzuführen.
- **Behebungsplan:** Bei weiterer Feature-Zunahme einen kleinen AppContainer/Composition Root einführen, der die Erzeugung zentralisiert. Keine Framework-Einführung ohne konkreten Mehrwert.
- **Abnahmekriterien:** Einmalige Erstellung gemeinsam genutzter Abhängigkeiten; keine Data-Implementierungsinstanziierung in Screens/ViewModels; keine Änderung des Laufzeitverhaltens.

### CODE-701 – Import- und kleine Duplikatbereinigung

- **Priorität:** Niedrig
- **Status:** Offen – mit ARCH-701 zusammen erledigen
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt`
- **Befund:** Doppelte Imports für `clickable` und `dp`, ein ungenutzter `stringResource`-Import sowie doppelt formulierte responsive Header-Inhalte in den beiden Breitenzweigen.
- **Risiko:** Kein unmittelbares Laufzeitrisiko; unnötiger Pflegeaufwand und Rauschen bei Reviews.
- **Behebungsplan:** Imports bereinigen und den gemeinsamen Header-Inhalt in einer kleinen Composable kapseln, während die responsive Anordnung erhalten bleibt.
- **Abnahmekriterien:** Keine doppelten/ungenutzten Imports; keine Änderung des Layoutverhaltens.

## 5. ViewModels und weitere Dateien – Bewertung ohne künstliche Findings

- `ShortUrlsViewModel.kt` (314 Zeilen) enthält Listenladen, Metadaten, Suche/Filter, Details und Mutation-Koordination. Das ist umfangreich, aber aktuell ein zusammenhängender Short-URL-Feature-State. Nicht allein aufgrund der Zeilenzahl aufteilen. Zuerst ARCH-704 korrigieren und danach die Komplexität erneut bewerten.
- `ConnectionProfilesViewModel.kt` (202 Zeilen) hält Profilzustand und Profiloperationen zusammen. Der aktuelle Zuschnitt ist vertretbar; Nebenläufigkeitsregeln und Regressionstests müssen bei Änderungen erhalten bleiben.
- `SettingsScreen.kt` (311 Zeilen) ist in Tabs und private Content-Composables gegliedert. Eine weitere Aufteilung ist optional und derzeit kein priorisiertes Finding.
- `ConnectionProfilesContent.kt` (273 Zeilen) nutzt gemeinsame Card-/Button-/Status-Komponenten. Ein Split allein wegen der Dateigröße ist nicht begründet.
- `connectionResultText` wird von First-Run und Instanzverwaltung gemeinsam verwendet. Das ist bereits eine sinnvolle Wiederverwendung und soll nicht dupliziert werden.

## 6. Testbarkeit und Testbestand

Der Git-Tree enthält 13 Kotlin-Testdateien:
- App/ViewModel/Navigation/State: 7
- Data/HTTP-Repositories: 2
- Domain: 4

Positive Kontrollen:
- Domain-Validierung und Use Cases besitzen Unit-Tests.
- HTTP-Repositories werden mit MockWebServer getestet.
- ViewModel-State, Profilwechsel, Mutation und Navigation besitzen Regressionstests.
- Preview-Cache-TTL und Pruning sind als Policy isoliert und per JVM testbar.

Offene Testbarkeitsgrenze:
- Der WebView-Renderer ist als privates Objekt in `ShortUrlsScreen.kt` implementiert und eng an Activity/Window gebunden. ARCH-701 soll diese Infrastruktur isolieren.
- Es wurden keine Compose-Instrumentationstests vorgeschlagen oder ausgeführt. Geräteabhängige WebView-/UI-Verifikation bleibt gemäß Projektvorgabe manuell.

## 7. Duplikate und Wiederverwendung

- Bestätigte kleine Duplikate: responsive Header-Inhalte in `ShortUrlsScreen.kt` und doppelte/ungenutzte Imports (CODE-701).
- Bereits gut gelöst: gemeinsame `connectionResultText`-Funktion und zentrale `LinkPilotComponents`.
- Keine zusätzliche fachliche Duplikat-Finding-ID vergeben, da aus der geprüften Implementierung kein weiterer identischer Business-Flow belastbar nachgewiesen wurde.

## 8. Refactoring-Reihenfolge

Die folgenden Schritte sind Vorschläge, keine Umsetzungsfreigabe:

1. **ARCH-704:** Domain-Fehlervertrag und Data-Übersetzung festlegen. Das korrigiert die Layering-Grenze vor größeren Verschiebungen.
2. **ARCH-701 / CODE-701:** Short-URL-Screen in Screen, UI-Komponenten, Editor und Preview-Service zerlegen.
3. **DATA-701:** Retrofit-Client-Factory, API-Interface, Mapper und Fehlerbehandlung extrahieren.
4. **ARCH-702:** Navigation Shell, Drawer, Dashboard und Connectivity separieren.
5. **ARCH-705:** App-unabhängige Designsystem-Komponenten verschieben.
6. **ARCH-703:** AppContainer nur bei weiterem Wachstum einführen.

## 9. Verifikationsstrategie für spätere Umsetzung

Nach jeder separat freigegebenen Refactoring-Einheit:
- `./gradlew test lint assembleDebug`
- betroffene Domain-/Data-/ViewModel-Regressionstests,
- statische Prüfung der Modulabhängigkeiten und Imports,
- manueller Gerätetest für Navigation, Dialoge, Karten-/Listenansicht und WebView-Preview, wenn betroffen.

Keine Emulator- oder Android-Instrumentationstests. Keine Release-Versionserhöhung, kein Release-Build und kein Store-Upload im Rahmen dieser Phase.

## 10. Explizite Projektentscheidungen und Grenzen

- **REL-701 bleibt unverändert:** Derselbe geschützte Keystore für DEBUG und Release bleibt eine bewusste Nutzerentscheidung. ARCH-/Code-Refactorings dürfen diese Signing-Konfiguration nicht verändern.
- Änderungen weiterhin ausschließlich direkt auf `main`; keine Pull Requests.
- Diese Phase dokumentiert Findings und Refactoring-Pläne. Sie führt keine Produktivcode-Refactorings aus.
- Zum Prüfzeitpunkt waren aktuelle Android-CI-Runs für Baseline `45811db` noch `pending/in_progress`. Ein grüner CI-Abschluss wird in diesem Audit nicht behauptet.
