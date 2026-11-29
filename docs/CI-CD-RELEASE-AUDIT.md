# Phase 7.4 – CI/CD- und Release-Infrastruktur-Audit

**Datum:** 2026-11-29  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Prüf-Baseline:** `a96dba7d4679123a5624d8bc52ca8e1febae15c9`  
**Status:** Statische Workflow-/Build-Konfigurationsprüfung abgeschlossen; keine Workflow- oder Build-Konfigurationsänderungen vorgenommen.

## 1. Ziel und Umfang

Geprüft wurden:
- GitHub Actions Workflows für CI, manuelle DEBUG-APK und manuelle Release-APK,
- Job-Berechtigungen, Trigger, Concurrency und Runner-Setup,
- Action-Versionierung und Gradle Wrapper,
- Gradle-Versionen, Dependency-Versionierung und Build-Konfiguration,
- DEBUG-/Release-Signing und Artefaktprüfungen,
- Versionierung, Release-Distribution und vorhandene Release-Nachweise,
- CI-Ausführungen und verfügbare Testreport-Artefakte.

Keine Secrets wurden ausgelesen oder verändert. Es wurden keine Workflows, Gradle-Dateien, Secrets, Signaturkonfigurationen oder Produktivdateien geändert. Keine Emulator- oder Android-Instrumentationstests.

## 2. Workflow-Inventur

| Workflow | Trigger | Hauptaufgabe | Ergebnis der Prüfung |
| --- | --- | --- | --- |
| `.github/workflows/ci.yml` | Push auf `main`, manuell | JVM-Tests, Lint, DEBUG-/Release-Assembly | Build- und Testschritte erfolgreich auf Baseline |
| `.github/workflows/debug-build.yml` | Manuell | Signierte DEBUG-APK bauen, Signatur und Paket-ID prüfen, Artefakt hochladen | Erfolgreicher Lauf #18 auf älterem Commit vorhanden |
| `.github/workflows/release-apk.yml` | Manuell | Signierte Release-APK bauen, Signatur/Paket-ID prüfen, SHA-256 erstellen, Artefakt hochladen | Kein erfolgreicher Release-Lauf im geprüften Actions-Verlauf nachgewiesen |

### Positive Kontrollen

- Alle drei Workflows setzen `permissions: contents: read`.
- Die DEBUG- und Release-Workflows werden ausschließlich manuell ausgelöst; Secrets werden nicht durch Pull-Request-Workflows exponiert.
- DEBUG und Release besitzen getrennte Workflow-Dateien und getrennte Concurrency-Gruppen.
- Die Build-Jobs haben feste Timeout-Grenzen.
- JDK 21, Android SDK 36 und Build Tools 36.0.0 werden explizit eingerichtet.
- Temporäre Keystore-Dateien werden mit `if: always()` entfernt.
- Die DEBUG- und Release-Workflows prüfen die APK-Signatur mit `apksigner` und die Paket-ID mit `aapt`.
- Der Release-Workflow erzeugt zusätzlich eine SHA-256-Prüfsumme und lädt APK plus Prüfsumme hoch.
- Das Gradle Wrapper Distribution ZIP besitzt eine konfigurierte `distributionSha256Sum`; `validateDistributionUrl=true` ist gesetzt.
- Direkte Dependency-Versionen sind in `gradle/libs.versions.toml` festgelegt; dynamische Versionsangaben mit `+` wurden in der geprüften Versionstabelle nicht verwendet.
- Minification ist für den Release-Build aktiviert.

## 3. CI-Verifikation

### Aktueller Lauf

**Android CI Run #504**
- Commit: `a96dba7d4679123a5624d8bc52ca8e1febae15c9`
- Ergebnis: `success`
- Erfolgreiche Schritte: JDK 21, Android SDK 36, Gradle Setup, `./gradlew --no-daemon test lint assembleDebug assembleRelease`, Testreport-Upload.
- Run: https://github.com/maralexofficial/shlink-android-app/actions/runs/46258298862

Damit ist die CI-Verifikation für die Phase-7.3-Dokumentationsbaseline grün. Sie belegt nicht die erfolgreiche Ausführung des separaten signierten Release-Workflows.

### DEBUG-Artefakt

Manual Debug APK Run #18 war erfolgreich:
- Commit: `b83211b21f3dadad139006f906e8d2924222d827`
- Artefakt: `linkpilot-debug-18`
- Signaturprüfung und Paket-ID-Prüfung liefen im Workflow.
- Artefakt war zum Prüfzeitpunkt vorhanden.

Dieser Lauf liegt vor der Phase-7.3-Dokumentationsbaseline und ist kein Nachweis für einen DEBUG-Build des aktuellen Commits.

### Release-Artefakt

Im geprüften Actions-Verlauf wurde kein erfolgreicher `Manual Release APK`-Lauf gefunden. Die Repository-Releases-Abfrage lieferte eine leere Liste. Der Release-Workflow ist konfiguriert, aber der signierte Release-Build und die anschließende Artefaktprüfung sind noch nicht nachgewiesen.

## 4. Findings

### CI-701 – GitHub Actions verwenden bewegliche Versions-Tags

- **Priorität:** Mittel
- **Status:** Offen – Finding aus Phase 7.1, in Phase 7.4 erneut bestätigt
- **Dateien:** `.github/workflows/ci.yml`, `debug-build.yml`, `release-apk.yml`
- **Befund:** Actions werden über bewegliche Major-Tags eingebunden, unter anderem `actions/checkout@v4`, `actions/setup-java@v4`, `android-actions/setup-android@v3`, `gradle/actions/setup-gradle@v4` und `actions/upload-artifact@v4`.
- **Risiko:** Ein Tag kann auf einen anderen Action-Commit verschoben werden. Die konkrete externe Action-Implementierung ist dadurch nicht dauerhaft an den geprüften Commit gebunden.
- **Behebungsplan:** Jede externe Action auf einen geprüften vollständigen Commit-SHA pinnen; lesbare Versionsangabe als Kommentar ergänzen; Update-Prozess und regelmäßige Überprüfung dokumentieren.
- **Abnahmekriterien:** Keine externen Action-Referenzen mit beweglichen Tags; alle SHAs auf offizielle Upstream-Releases zurückgeführt und dokumentiert.

### CI-702 – Testreport-Artefakt erfasst nur App-Testergebnisse

- **Priorität:** Mittel
- **Status:** Offen
- **Datei:** `.github/workflows/ci.yml`
- **Befund:** Der Testtask `test` wird am Gradle-Projektroot ausgeführt und umfasst die JVM-Tests der Module. Der Upload-Pfad erfasst jedoch nur `app/build/test-results/**/*.xml` und `app/build/reports/tests/**`. Die Testergebnisse aus `:core:domain` und `:core:data` liegen in deren eigenen Build-Verzeichnissen und werden mit diesem Pfad nicht hochgeladen.
- **Risiko:** Bei CI-Fehlern fehlen die maschinenlesbaren Testreports der Core-Module im Workflow-Artefakt. Die Tests laufen weiterhin; betroffen ist die Nachvollziehbarkeit und Fehleranalyse.
- **Behebungsplan:** Report-Upload auf alle relevanten Modulpfade erweitern, z. B. `**/build/test-results/**/*.xml` und `**/build/reports/tests/**`, dabei leere Verzeichnisse weiterhin zulassen.
- **Abnahmekriterien:** Ein CI-Artefakt enthält App-, Domain- und Data-Testreports, sofern die jeweiligen Testtasks ausgeführt wurden.

### CI-703 – Keine Dependency-Lockfiles oder Gradle Dependency Verification

- **Priorität:** Mittel
- **Status:** Offen
- **Dateien:** `gradle/libs.versions.toml`, Gradle-Projektkonfiguration
- **Befund:** Direkte Abhängigkeiten sind in der Version Catalog festgelegt und der Gradle Wrapper besitzt einen SHA-256-Prüfwert. Im geprüften Git-Tree wurden jedoch keine Gradle Dependency-Lockfiles und keine `gradle/verification-metadata.xml` gefunden.
- **Risiko:** Transitive Abhängigkeiten können bei späteren Auflösungen anders aufgelöst werden; die Integrität externer Dependency-Artefakte wird nicht über Gradle Dependency Verification anhand gespeicherter Prüfsummen/Signaturen abgesichert.
- **Behebungsplan:** Für alle relevanten Konfigurationen Dependency Locking aktivieren und Lockfiles erzeugen. Danach Gradle Dependency Verification mit geprüften Checksums/Signaturen einführen. Aktualisierungen erfolgen bewusst und nachvollziehbar.
- **Abnahmekriterien:** Reproduzierbare Auflösung über committete Lockfiles; Verification-Metadata deckt produktive und Test-Abhängigkeiten ab; Clean CI-Build erfolgreich.

### CI-704 – Main-Branch besitzt laut Branch-Metadaten keinen Schutzstatus

- **Priorität:** Mittel
- **Status:** Offen – Release-Gate-Entscheidung erforderlich
- **Datei/Ort:** GitHub Repository-Einstellung für `main`
- **Befund:** Die Branch-Abfrage meldet für `main` `protected: false`. Die Branch-Protection-Detailabfrage war über die verfügbare Integration nicht lesbar; vorhandene Required-Check-Regeln konnten daher nicht verifiziert werden.
- **Risiko:** Der grüne CI-Status ist ein Nachweis, aber aus der sichtbaren Branch-Konfiguration nicht als zwingende serverseitige Schranke für jede Änderung an `main` belegt.
- **Projektkonflikt:** Der Nutzer verlangt ausdrücklich direkte Commits auf `main` und keine Pull Requests. Es wird deshalb nicht eigenmächtig eine PR-Pflicht oder eine Branch-Protection-Regel aktiviert.
- **Behebungsplan:** Release-Gate so gestalten, dass vor einem offiziellen Release ein erfolgreicher CI-Lauf für exakt denselben Commit-SHA nachgewiesen wird. Falls später serverseitige Required Checks gewünscht sind, muss eine Lösung gewählt werden, die den verbindlichen Direct-to-main-Workflow nicht ungewollt blockiert.
- **Abnahmekriterien:** Vor dem Release existiert ein dokumentierter grüner CI-Lauf für exakt den Release-Commit; keine unbeabsichtigte PR-Pflicht.

### REL-702 – Release-Signatur wird nicht gegen eine erwartete Zertifikatsidentität geprüft

- **Priorität:** Mittel
- **Status:** Offen – Release-Artefakt-Verifikation erweitern
- **Datei:** `.github/workflows/release-apk.yml`
- **Befund:** `apksigner verify --verbose` prüft die kryptografische Gültigkeit der APK-Signatur. Der Workflow vergleicht den Signaturzertifikat-Fingerprint jedoch nicht mit einem separat dokumentierten erwarteten Fingerprint.
- **Risiko:** Eine APK kann kryptografisch gültig signiert sein, ohne dass der Workflow belegt, dass genau der vorgesehene LinkPilot-Schlüssel verwendet wurde.
- **Behebungsplan:** Den öffentlichen SHA-256-Fingerprint des erwarteten Signaturzertifikats sicher dokumentieren und beim Release-Build mit dem aus der APK ausgelesenen Zertifikat vergleichen. Der Fingerprint ist kein privater Schlüssel und darf als öffentlicher Identitätsnachweis dokumentiert werden. Keystore, Passwörter und Alias bleiben unverändert.
- **Abnahmekriterien:** Release-Build schlägt fehl, wenn Zertifikats-Fingerprint nicht dem erwarteten Wert entspricht; erfolgreicher Build dokumentiert Fingerprint und APK-SHA-256.
- **REL-701-Abgrenzung:** Diese Prüfung ändert oder trennt den gemeinsamen DEBUG-/Release-Keystore ausdrücklich nicht.

### REL-703 – Release-Build-Hinweis wird als Pflichtinput abgefragt, aber nicht verwendet

- **Priorität:** Niedrig
- **Status:** Offen
- **Dateien:** `.github/workflows/release-apk.yml`, `.github/workflows/debug-build.yml`
- **Befund:** Beide Workflows definieren einen `build_note`-Input. Der Release-Input ist erforderlich, der DEBUG-Input optional. In den Jobs wird der Wert weder in Build-Metadaten noch in Artefaktnamen oder einem Build-Protokoll verwendet.
- **Risiko:** Nutzer geben einen Hinweis ein, der anschließend verloren geht. Der Release-Input suggeriert eine Dokumentation, die tatsächlich nicht stattfindet.
- **Behebungsplan:** Den Hinweis in ein Artefakt-Metadaten-/Build-Protokoll übernehmen oder den Input entfernen. Für Release sollte mindestens Commit-SHA, VersionCode, VersionName, Workflow-Run und Build-Hinweis im Artefakt-Protokoll stehen.
- **Abnahmekriterien:** Jeder angeforderte Input ist im Build-Nachweis wiederzufinden oder wird nicht mehr abgefragt.

## 5. Release-Konfiguration und Signierung

### Explizit bestätigte Projektentscheidung

**REL-701 bleibt unverändert.** DEBUG und Release verwenden denselben geschützten Keystore und dieselben vier Repository-Secrets:
- `LINKPILOT_KEYSTORE_BASE64`
- `LINKPILOT_KEYSTORE_PASSWORD`
- `LINKPILOT_KEY_ALIAS`
- `LINKPILOT_KEY_PASSWORD`

Diese Entscheidung wird nicht als Behebungsauftrag geführt. Die temporäre Entschlüsselung in das Runner-Verzeichnis und die anschließende Entfernung sind in beiden Workflows implementiert.

### Aktueller Gradle-Stand

- `applicationId`: `xyz.maralex.linkpilot`
- `minSdk`: 26
- `targetSdk`: 36
- `compileSdk`: 36
- `versionCode`: 1
- `versionName`: `0.1.0`
- Release-Minification: aktiviert
- Release- und Debug-Signing: gemeinsame Umgebungsvariablen und derselbe Keystore

Die Versionswerte sind der aktuelle Entwicklungsstand und noch nicht die geplante Version 1.0.0. Die Versionserhöhung bleibt für die spätere Release-Phase vorgesehen.

### Release-Workflow

Der manuelle Release-Workflow:
1. validiert die vier benötigten Signing-Secrets,
2. dekodiert den Keystore in den temporären Runner-Bereich,
3. führt `clean assembleRelease` aus,
4. prüft die APK-Signatur,
5. prüft die Application-ID,
6. erzeugt eine SHA-256-Prüfsumme,
7. lädt APK und Prüfsumme mit 30 Tagen Aufbewahrung hoch,
8. entfernt den temporären Keystore.

Es gibt keinen automatischen GitHub-Release-Publish, keinen Store-Upload und keinen AAB-Build. Laut bestehender Produktentscheidung ist die signierte APK das vorgesehene Distributionsartefakt. Diese Distributionsentscheidung wird nicht geändert.

## 6. Gradle und Dependency-Management

Positive Kontrollen:
- Gradle Wrapper Version: 9.3.1.
- Wrapper Distribution SHA-256 ist gesetzt.
- JDK-/Kotlin-Bytecodeziel ist 21.
- Direkte Bibliotheks- und Plugin-Versionen sind in `gradle/libs.versions.toml` zentral festgelegt.
- Gradle Configuration Cache, Build Cache und Parallelisierung sind aktiviert.

Offene Punkte:
- keine Dependency-Lockfiles,
- keine Gradle Dependency Verification Metadata,
- direkte Versionierung allein garantiert keine vollständige Fixierung transitiver Auflösungen.

## 7. CI-Ausführungen und Artefakte

| Nachweis | Commit | Ergebnis |
| --- | --- | --- |
| Android CI #504 | `a96dba7` | Erfolgreich; Test, Lint, Debug-/Release-Assembly |
| Manual Debug APK #18 | `b83211b` | Erfolgreich; signiertes DEBUG-Artefakt |
| Manual Release APK | – | Kein erfolgreicher Lauf im geprüften Actions-Verlauf nachgewiesen |

Der DEBUG-Lauf #18 ist ein älterer Commit und ersetzt keine Verifikation des finalen Release-Commits. Der Release-Workflow muss nach den späteren Phasen separat manuell gestartet und sein Artefakt heruntergeladen sowie geprüft werden.

## 8. Release-Gate – verbleibende Nachweise

Vor einer offiziellen Version 1.0.0 müssen mindestens folgende Punkte belegt werden:

1. CI erfolgreich für exakt den Release-Commit-SHA.
2. VersionCode monoton erhöht und VersionName auf 1.0.0 gesetzt.
3. Manueller Release-Workflow erfolgreich.
4. APK-Signatur kryptografisch gültig und erwarteter Zertifikats-Fingerprint bestätigt.
5. Application-ID exakt `xyz.maralex.linkpilot`.
6. SHA-256 der finalen APK dokumentiert.
7. APK aus dem Actions-Artefakt heruntergeladen und auf Dateiebene geprüft.
8. Installation und Update über eine bestehende Installation mit gleichem Signaturschlüssel manuell auf einem echten Gerät verifiziert.
9. Release-Nachweis enthält Commit-SHA, VersionCode, VersionName, Workflow-Run und Artefakt-Prüfsumme.

Keine Emulator- oder Android-Instrumentationstests. Der manuelle Gerätetest bleibt Teil der bestehenden Teststrategie.

## 9. Empfohlene Umsetzungsreihenfolge

Keine dieser Maßnahmen ist durch die Phase-7.4-Freigabe zur Umsetzung freigegeben:

1. CI-701: Action-Versionen auf vollständige Commit-SHAs pinnen.
2. CI-702: Testreport-Artefakt um Core-Module erweitern.
3. CI-703: Dependency Locking und Verification einführen.
4. CI-704: Release-Gate für exakten Commit-SHA definieren, ohne PR-Pflicht einzuführen.
5. REL-702: Zertifikats-Fingerprint-Prüfung ergänzen.
6. REL-703: Build-Hinweis und Commit-/Versionsmetadaten nachvollziehbar speichern.
7. Anschließend den manuellen Release-Build auf dem finalen Release-Commit durchführen.

## 10. Explizite Projektgrenzen

- Änderungen weiterhin ausschließlich direkt auf `main`; niemals Pull Requests.
- Keine Workflow-, Gradle-, Signing- oder Secret-Änderungen ohne separate Freigabe.
- **REL-701 bleibt unverändert:** gemeinsamer DEBUG-/Release-Keystore.
- DEBUG-Build bleibt ein separater manueller Workflow.
- Release-Build bleibt ein separater manueller Workflow.
- Kein Emulator und keine Android-Instrumentationstests.
- Kein Version-1.0.0-Release und kein Store-Upload in dieser Audit-Phase.
