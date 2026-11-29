# Phase 7.8 – WP-05: Fehlergrenzen und Schichtenarchitektur

**Datum:** 2026-11-29  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Umsetzungsbaseline:** `0630fc54064745630033d577ed01f6249b0a1f2a`  
**Letzter Codecommit:** `8c446bf816a2def4a474c4c23950ac58aec0eacf`  
**Status:** Implementierung erfolgt; CI-Lauf #554 zum Zeitpunkt der Dokumentation noch in Bearbeitung. WP-05 ist teilweise umgesetzt; Restpunkte sind ausgewiesen.

## 1. Freigabe und Grenzen

Phase 7.8 wurde für WP-05 aus dem zentralen 1.0.0-Remediation-Plan freigegeben. Der Umfang umfasst den transportneutralen Fehlervertrag, die Data-zu-Domain-Übersetzung, die Entkopplung des ViewModels von HTTP-/Data-Details sowie die Domain-Validierung von Create-/Update-Eingaben.

Es wurden direkte Commits ausschließlich auf `main` erstellt. Keine PRs, Emulator- oder Android-Instrumentationstests. Keine Keystore-, Signing-, Secret-, Workflow- oder Versionsänderungen. REL-701 bleibt unverändert.

## 2. Umgesetzte Änderungen

### WP-05.1 – Transportneutraler Domain-Fehlervertrag

Neue Datei:
- `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlException.kt`

Enthält:
- `ShortUrlFailureReason` mit stabilen Kategorien: AUTHENTICATION, PERMISSION_DENIED, NOT_FOUND, CONFLICT, REJECTED, RATE_LIMITED, SERVER, VALIDATION und UNKNOWN.
- `ShortUrlException` als transportneutrale Domain-Ausnahme.

Der Domain-Vertrag enthält keine HTTP-Statuscodes, Retrofit-Typen oder Data-Modul-Abhängigkeiten.

### WP-05.2 – Data-Layer-Übersetzung

`ShlinkApiException` bleibt als Data-spezifische Ausnahme für Diagnosedetails und vorhandene Data-Tests bestehen, erbt nun aber von `ShortUrlException`. Der HTTP-Status wird ausschließlich im Data-Modul auf `ShortUrlFailureReason` abgebildet.

Die bisherige HTTP-Statusinformation, Problem-Details und Secret-Redaktion bleiben im Data-Layer erhalten. Das UI erhält nur die Domain-Kategorie und benötigt keine Kenntnis des HTTP-Transports.

### WP-05.3 – ViewModel-Entkopplung

`ShortUrlsViewModel.kt` importiert `ShlinkApiException` nicht mehr. Die Fehlerübersetzung verwendet ausschließlich `ShortUrlException.reason` und ordnet die Kategorien den bestehenden UI-Fehler-Keys zu. Unbekannte Domain-Fehler und sonstige Exceptions verwenden weiterhin den jeweiligen Fallback.

### WP-05.4 – Domain-Validierung

Die vorhandene Create-/Update-Validierung wurde geprüft und ergänzt:
- Zieladressen müssen absolute HTTP-/HTTPS-URIs mit Host sein.
- Eingebettete Userinfo/Credentials werden abgelehnt.
- Ungültige Ports außerhalb des Bereichs 1–65535 werden abgelehnt.
- Create normalisiert die Zieladresse bereits vor dem Repository-Aufruf.
- Update validiert die Zieladresse und übergibt sie jetzt ebenfalls getrimmt an das Repository.

Die UI-Validierung bleibt zusätzlich für unmittelbares Nutzerfeedback bestehen; sie ist nicht die alleinige fachliche Validierungsgrenze.

## 3. Regressionstests

Ergänzt:
- Domain-Tests für getrimmte Update-Zieladressen.
- Domain-Tests, die ungültige Ports sowohl bei Create als auch Update zurückweisen.
- Data-/MockWebServer-Testmatrix für HTTP 401, 403, 404, 409, 422, 429, 503, 400 und 418 mit erwarteter Domain-Fehlerkategorie.
- ViewModel-Test für die Abbildung aller Domain-Fehlerkategorien auf bestehende UI-Fehler-Keys einschließlich UNKNOWN-Fallback.

Vorhandene Tests zur Secret-Redaktion und zur Autorität des tatsächlichen HTTP-Status bleiben bestehen.

## 4. Geänderte Dateien

- `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlException.kt` (neu)
- `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlUseCases.kt`
- `core/domain/src/test/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlUseCasesTest.kt`
- `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- `core/data/src/test/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepositoryTest.kt`
- `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`
- `app/src/test/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModelTest.kt`

## 5. Commitfolge

- `d16bc7ef4eff4447ebaad87b03cc4be4558e17cf` – Domain-Fehlervertrag
- `994289a0cb7af4058df7b4ce58927703fc53f9c4` – Data-Fehlermapping
- `195b32fdd1d22fc182d68ddc198b78e129a0772f` – ViewModel auf Domain-Fehler umgestellt
- `cd13eeb6e783b7304b0a68bee3046bb8c84e6a86` – Update-URL normalisiert und Port validiert
- `d20011bcba32f397e386cc7b38818c0170a0415d` – Domain-Regressionstests
- `d37c2aa3d131999b0289a7e4b5c1c8ce31df34a2` – ViewModel-Fehlermapping-Tests
- `8c446bf816a2def4a474c4c23950ac58aec0eacf` – Data-/HTTP-Fehlermapping-Tests

## 6. CI-Verifikation

Der Code-Push löste Android CI Run **#554** auf Commit `8c446bf816a2def4a474c4c23950ac58aec0eacf` aus. Dieser Zwischenlauf wurde durch nachfolgende Dokumentationscommits und den damit gestarteten neueren Push-Lauf abgebrochen; das ist kein Fehlernachweis.

Der letzte bekannte Lauf vor diesem Dokumentationsupdate ist Android CI **#560** auf Commit `38d00cd600cf62690a54bfad3afe7f310ebe996b` und war bei der Prüfung noch `in_progress`:
https://github.com/maralexofficial/shlink-android-app/actions/runs/46289929653

Ein erfolgreicher Abschluss wird erst nach Prüfung eines nicht abgebrochenen finalen Runs dokumentiert.

Der Workflow führt `./gradlew --no-daemon test lint assembleDebug assembleRelease` aus. Keine Emulator- oder Instrumentationstests.

## 7. Noch offene Punkte / Abnahme

- CI #554 muss auf exakt dem letzten Codecommit erfolgreich abgeschlossen sein.
- ARC-004 (weitere ViewModel-Verantwortlichkeiten) wurde nicht pauschal refaktoriert. Es bleibt eine separate Architekturbeobachtung; keine künstliche Aufteilung im Rahmen des WP-05-Fehlervertrags.
- Die Testmatrix deckt die vereinbarten HTTP-Statuskategorien und Domain-Validierungsfälle ab. Weitere Shlink-Problem-Details-/API-Vertragstestlücken bleiben WP-03 zugeordnet.
- WP-05 kann erst nach grünem CI-Lauf als abgeschlossen markiert werden.

## 8. Verbindliche Projektentscheidungen

- Direkte Commits auf `main`, keine Pull Requests.
- REL-701 bleibt unverändert: derselbe geschützte Keystore für DEBUG und Release.
- DEBUG- und Release-APK-Workflows bleiben getrennt und manuell.
- Keine Android-Instrumentationstests und keine Emulatorläufe.
- Kein Release 1.0.0, solange P0-Gates offen sind.
