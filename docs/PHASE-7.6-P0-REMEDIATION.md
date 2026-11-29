# Phase 7.6 – P0 Security, Credential- und API-Datenintegrität

**Prüfdatum:** 2026-11-29  
**Branch:** `main`  
**Ausgangscommit:** `a60633a0b057b6e97b6da7fd0db5eeb2348453cd`  
**Status:** Teilweise umgesetzt; verbleibende Release-Gates sind ausdrücklich offen.

## 1. Umfang und Grenzen

Freigegeben wurden WP-02 (Credential-Lifecycle), WP-01 (Preview-Sicherheit), WP-03 (API-Vertrag/Datenintegrität) und WP-04 (Profil-/Request-Races und Client-Cache) aus `RELEASE-1.0.0-REMEDIATION-PLAN.md`.

Es wurden ausschließlich gezielte P0-Korrekturen und Regressionstests umgesetzt. Keine Version, Signierung, Keystore-Konfiguration, GitHub-Secrets oder Release-Workflows wurden verändert. REL-701 bleibt unverändert. Es wurden weder PRs noch Emulator-/Instrumentationstests verwendet.

## 2. Umgesetzte Änderungen

### WP-02 – Credential-Lifecycle

- First-Run-API-Key wird jetzt über den bestehenden `SensitiveTextState` gehalten.
- Der State wird vor dem Verlassen nach erfolgreichem Speichern und zusätzlich beim Dispose des First-Run-Screens explizit geleert.
- Der API-Key wird weiterhin nicht in SavedState oder Logs übernommen.
- Der vorhandene Instanzeditor hatte bereits einen zentralen `closeEditor()`-Pfad mit explizitem `clear()`.

**Noch offen:** vollständiger Git-History-Secret-Scan, manuelle Keystore-Roundtrip-/Profilbindungs-/Key-Verlust-Prüfung auf echter Hardware sowie SEC-704 (langlebiger In-Memory-Interceptor und explizite Cache-Invalidierung nach Profiländerung/-löschung).

### WP-01 – Preview-Sicherheit

- JavaScript, DOM Storage und Web SQL/Database Storage sind deaktiviert.
- Cookie-Annahme ist deaktiviert; Third-Party-Cookies sind zusätzlich für die Preview-WebView deaktiviert.
- Beim Teardown werden WebView-Cache und Verlauf geleert, die WebView zerstört und Cookies entfernt.
- Die bestehende Sperre für Datei-/Content-Zugriff, Mixed Content, Popups und Safe Browsing bleibt bestehen.
- KDoc wurde an die tatsächliche Konfiguration angepasst.

**Wichtige Einschränkung:** Androids `CookieManager` ist prozessweit. Die Cookie-Annahme wird daher global deaktiviert und Cookies werden global entfernt. Das ist mit dem aktuellen Repository vereinbar, weil die Preview-WebView der einzige gefundene WebView-Einsatz ist. Bei Einführung weiterer WebViews muss diese Entscheidung neu bewertet werden.

**Noch offen:** manuelle Geräteprüfung mit statischen und JavaScript-abhängigen Zielseiten, Redirects und Netzwerkbeobachtung. Die Preview lädt weiterhin HTTP(S)-Zielseiten und deren Ressourcen direkt vom Gerät. Der private WebP-Snapshot-Cache (7 Tage / 40 MiB) bleibt bestehen; SEC-703 (gezielte Bereinigung bei Profil-Löschung und Umgang mit sensiblen URLs) ist nicht geschlossen.

### WP-03 – Shlink API-Vertrag

- `GET /rest/v3/tags` verwendet jetzt `page` und `itemsPerPage=100` und lädt alle laut Antwort vorhandenen Seiten.
- Tag-Ergebnisse werden in Antwortreihenfolge dedupliziert.
- Eine defensive Obergrenze von 10.000 Seiten verhindert eine fehlerhafte oder bösartige Pagination-Schleife.
- Ein MockWebServer-JVM-Test prüft zwei Seiten, Request-Parameter, Deduplizierung und Reihenfolge.
- Die Default-Domain-Abfrage verwendet bereits den Shlink-Filter `domain=DEFAULT` und serverseitige Pagination; der bestehende Test prüft einen einzelnen paginierten Request.
- Pflichtfelder für Short-URL-Daten und Pagination werden bereits strikt geparst; Problem-Details halten den tatsächlichen HTTP-Status maßgeblich und redigieren den API-Key.

**Noch offen:** vollständige Vertragstestmatrix für fehlerhafte JSON-Typen, leere/HTML-Fehlerantworten, Domain-Mapping und Create-/Update-Validierung. Diese Restpunkte bleiben API-003/004/005/006 zugeordnet, soweit nicht durch bestehende Tests bereits abgedeckt.

### WP-04 – Profil-/Request-Races und Client-Cache

- Bestehende Generation-/Job-Guards für Listen- und Metadatenrequests sowie die serielle Profilmutation wurden geprüft.
- Bestehende JVM-Tests sichern doppelte Saves, doppelte Verbindungstests und Profilmutationssperren ab.
- Die Default-Domain-Pagination ist serverseitig begrenzt.

**Noch offen:** deterministische Tests für umgekehrte Refresh-Abschlussreihenfolge, verspätete Antworten über Profilwechsel, parallele Credential-Wechsel und explizite Invalidierung gecachter Retrofit-Services nach Profiländerung/-löschung. SEC-704 bleibt damit ein offener P0-Befund.

## 3. Geänderte Dateien

- `app/src/main/java/xyz/maralex/linkpilot/ui/FirstRunSetupScreen.kt`
- `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt`
- `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- `core/data/src/test/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepositoryTest.kt`

## 4. Verifikation

- JVM-Test für mehrseitige Tag-Antwort ergänzt.
- Vorhandene JVM-Tests für Credential-State, Profilmutationen, Request-Generationen und Short-URL-API bleiben Teil der regulären CI.
- CI muss für den finalen Commit dieser Phase erfolgreich sein; ein Zwischenlauf auf einem vorherigen Commit ist kein Nachweis für den finalen Stand.
- Keine Android-Instrumentation und keine Emulatorläufe.
- Gerätespezifische Preview- und Keystore-Abnahmen bleiben manuell offen.

## 5. Release-Auswirkung

Phase 7.6 ist **nicht vollständig abnahmefähig**, solange folgende Punkte offen sind:

1. SEC-704: Credential-Referenz im gecachten OkHttp-Interceptor explizit invalidieren oder sicher ersetzen.
2. SEC-703: Preview-Cache-Löschstrategie bei Profil-Löschung und sensible URL-Behandlung entscheiden und nachweisen.
3. SEC-706: vollständigen Git-History-Secret-Scan durchführen; bestätigte Leaks rotieren.
4. WP-04: deterministische Race-/Cache-Invalidierungstests ergänzen.
5. WP-01/WP-02: manuelle Geräteprüfungen dokumentieren.
6. Finalen CI-Lauf für den letzten Phase-7.6-Commit erfolgreich abschließen.

## 6. Verbindliche Projektentscheidungen

- Direkte Commits ausschließlich auf `main`; niemals Pull Requests.
- REL-701: gemeinsamer geschützter DEBUG-/Release-Keystore bleibt unverändert.
- DEBUG-APK- und Release-APK-Workflows bleiben getrennt und manuell.
- Keine Android-Instrumentationstests und keine Emulatorläufe.
- Kein Release 1.0.0, solange P0-Release-Gates offen sind.
