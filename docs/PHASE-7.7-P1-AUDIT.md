# Phase 7.7 – P1-Audit: Architektur, Codequalität und Release-Reife

**Prüfdatum:** 2026-11-29  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Audit-Baseline:** `ebdd1dae023927af223fb2af8c02dbb691f12bd3`  
**Status:** Read-only-Prüfung und P1-Maßnahmenabgleich dokumentiert; keine Produktivcode-, Workflow- oder Build-Konfigurationsänderungen.

## 1. Freigabe, Umfang und Grenzen

Phase 7.7 wurde für die P1-Arbeitspakete WP-05, WP-06, WP-07 und WP-09 freigegeben. Geprüft wurden die vorhandenen Detailaudits, die aktuelle zentrale Maßnahmenplanung, Architektur-/Technikspezifikation, README, CI- und manuelle APK-Workflows sowie die aktuellen P0-Remediation-Nachweise.

Die Phase ist eine Analyse- und Dokumentationsphase. Es wurden keine Refactorings, Dependency-Änderungen, Workflow-Änderungen, Secret-Änderungen, Signing-Änderungen oder UI-Anpassungen vorgenommen. Es wurden keine Pull Requests, Emulatorläufe oder Android-Instrumentationstests verwendet.

Verbindliche Entscheidungen bleiben bestehen:
- ausschließlich direkte Commits auf `main`, keine PRs;
- REL-701 bleibt unverändert: gemeinsamer geschützter DEBUG-/Release-Keystore;
- DEBUG-APK und Release-APK bleiben getrennte manuelle Workflows;
- kein Emulator und keine Android-Instrumentationstests;
- kein Release 1.0.0, solange P0-Gates offen sind.

## 2. Prüfquellen

- `docs/CODE-QUALITY-STRUCTURE-AUDIT.md` (Phase 7.3)
- `docs/CI-CD-RELEASE-AUDIT.md` (Phase 7.4)
- `docs/RELEASE-1.0.0-REMEDIATION-PLAN.md`
- `docs/AUDIT-FINDINGS.md`, `docs/AUDIT-ROADMAP.md`, `docs/AUDIT-REPORT.md`
- `docs/ARCHITECTURE.md`, `docs/TECHNICAL-SPECIFICATION.md`, `README.md`
- `.github/workflows/ci.yml`, `debug-build.yml`, `release-apk.yml`
- `gradle/libs.versions.toml`, `settings.gradle.kts`
- `docs/PHASE-7.6-P0-REMEDIATION.md`

Die vorhandenen Codequalitäts- und CI/CD-Berichte bleiben die Detailquellen ihrer ursprünglichen Prüfung. Phase 7.7 konsolidiert ihre für P1 relevanten Befunde und bewertet den Dokumentations-/Release-Stand auf der oben genannten Baseline.

## 3. P1-Ergebnisübersicht

| Paket | Ergebnis | Befunde / Status |
| --- | --- | --- |
| WP-05 Fehlergrenzen und Schichtenarchitektur | Offen | ARCH-704/ARC-001: ViewModel kennt weiterhin konkrete Data-Exception; ARC-004 und API-004 bleiben mit Domain-Fehlervertrag/Validierung verknüpft |
| WP-06 Verantwortlichkeiten und modulare Struktur | Offen | ARCH-701, ARCH-702, DATA-701 und ARCH-705; CODE-701 als kleiner Teil von ARCH-701 |
| WP-07 CI-Supply-Chain und Build-Nachvollziehbarkeit | Offen | CI-701/702/703/704 sowie REL-703; REL-702 betrifft die spätere Release-Artefakt-Abnahme |
| WP-09 Produktumfang, UX und Assets | Teilweise dokumentarisch konsolidiert; technische/visuelle Abnahme offen | Scope-Matrix ist vorhanden; UI-001/002/003/005, DOC-701 und LOC-Regressionen benötigen verbleibende Prüfung/Abnahme |

## 4. WP-05 – Fehlergrenzen und Schichtenarchitektur

### Bestätigte Befunde

**ARCH-704 / ARC-001 – ViewModel kennt Data-Layer-Exception (hoch)**  
Das bestehende Codequalitäts-Audit dokumentiert den Import von `ShlinkApiException` aus `:core:data` in `ShortUrlsViewModel` und HTTP-Status-Verzweigungen im Presentation-Layer. Das verletzt die gewünschte Abhängigkeitsrichtung.

**ARC-004 – ViewModel-Verantwortlichkeiten (mittel)**  
Request-Koordination, Fehler-Mapping und Feature-State liegen teilweise gemeinsam in ViewModels. Das ist kein Auftrag zu einer pauschalen Aufteilung; zuerst muss die Fehlergrenze geklärt werden.

**API-004 / ARC-005 – Domain-Validierung (mittel)**  
Die Domain-Use-Cases validieren Create-/Update-Eingaben nicht vollständig unabhängig von der UI. Die UI-Validierung bleibt für unmittelbares Feedback sinnvoll, darf aber nicht die fachliche Grenze ersetzen.

### Behebungsplan (nicht umgesetzt)

1. Transportneutralen Fehlervertrag in `:core:domain` definieren.
2. HTTP-/Shlink-Problem-Details im Data-Layer in stabile Fehlerkategorien übersetzen.
3. ViewModel mappt ausschließlich Domain-Fehler auf lokalisierte UI-Keys.
4. Domain-Validierung für absolute HTTP(S)-Zieladressen und Update-Regeln ergänzen.
5. Tests für 401/403/404/409/422/429/5xx, unbekannte Fehler, URL-Schema/Host/Whitespace und Secret-Redaktion ergänzen.

**Abnahme:** keine UI-/ViewModel-Imports aus `:core:data`; keine HTTP-Status-Verzweigung im ViewModel; Domain bleibt plattformunabhängig; alle Fehler- und Validierungsfälle sind durch JVM-Tests abgesichert.

## 5. WP-06 – Verantwortlichkeiten und modulare Struktur

### Bestätigte Befunde aus Phase 7.3

| Finding | Datei / Bereich | Befund | Priorität |
| --- | --- | --- | --- |
| ARCH-701 | `ShortUrlsScreen.kt` | Screen, Cards, Editor-Dialog sowie WebView-/Snapshot-/Cache-Infrastruktur in einer Datei (Audit-Baseline: 764 Zeilen) | Hoch |
| DATA-701 | `RetrofitShortUrlRepository.kt` | API-Vertrag, Client-Cache, Transport, Fehlerbehandlung und JSON-Mapping gebündelt | Hoch |
| ARCH-702 | `LinkPilotApp.kt` | App-Start, Drawer, Routing, Dashboard, Instanzeinstellungen und Connectivity gebündelt | Mittel |
| ARCH-705 | `:core:designsystem` / App-UI | Generische UI-Komponenten liegen teilweise im App-Modul | Mittel |
| CODE-701 | `ShortUrlsScreen.kt` | Kleine Import-/Header-Duplikate; zusammen mit ARCH-701 behandeln | Niedrig |

Die Größenwerte sind die dokumentierte Inventur aus Phase 7.3, keine behaupteten aktuellen Zeilenzahlen nach den nachfolgenden P0-Änderungen. Dateigröße allein ist kein Finding; ausschlaggebend ist die bestätigte Mischung unabhängiger Verantwortlichkeiten.

### Behebungsreihenfolge (nicht umgesetzt)

1. ARCH-704 zuerst beheben, damit die Layer-Grenze vor größeren Verschiebungen stabil ist.
2. ARCH-701/CODE-701: Screen-Komposition, Karten-/Listen-UI, Editor und Preview-Renderer/Cache trennen.
3. DATA-701: API-Interface, profilbezogene Client-Factory, Mapper und Problem-Details-Mapper extrahieren.
4. ARCH-702: Navigation Shell, Drawer, Dashboard und Connectivity separieren.
5. ARCH-705: ausschließlich app-unabhängige, themebasierte Komponenten ins Designsystem verschieben.
6. ARCH-703 bleibt Beobachtung; kein DI-Framework und kein AppContainer ohne konkreten Bedarf.

**Abnahme:** identisches Nutzerverhalten; klare Datei- und Modulverantwortung; keine zyklischen Abhängigkeiten; bestehende Profilisolation, Cancellation, Secret-Redaktion und Nicht-Wiederholung nicht-idempotenter Mutationen bleiben erhalten; JVM-Tests, Lint, DEBUG-/Release-Assembly und betroffene manuelle Geräteflows erfolgreich.

## 6. WP-07 – CI-Supply-Chain und Build-Nachvollziehbarkeit

### Bestätigte Befunde aus Phase 7.4 und aktuellem Workflow-Abgleich

**CI-701 – bewegliche Action-Tags (mittel):** Die drei Workflows verwenden weiterhin Major-Tags wie `actions/checkout@v4`, `actions/setup-java@v4`, `android-actions/setup-android@v3`, `gradle/actions/setup-gradle@v4` und `actions/upload-artifact@v4`. Vollständige Commit-SHA-Pins fehlen.

**CI-702 – unvollständiger Testreport-Upload (mittel):** `ci.yml` führt `test` am Projektroot aus, lädt aber nur `app/build/test-results` und `app/build/reports/tests` hoch. Reports von `:core:domain` und `:core:data` sind damit nicht zuverlässig im Artefakt enthalten.

**CI-703 – Dependency-Auflösung (mittel):** Versionen direkter Dependencies sind im Version Catalog festgelegt; Gradle Dependency Lockfiles und `gradle/verification-metadata.xml` fehlen in der geprüften Baseline.

**CI-704 – Branch-Schutz / exakter Commit (mittel):** Der frühere Auditbefund konnte keinen serverseitig verbindlichen Schutzstatus für `main` nachweisen. Daraus folgt ausdrücklich keine PR-Pflicht. Der Release-Prozess muss einen erfolgreichen CI-Lauf für exakt denselben Commit-SHA wie das Release-Artefakt belegen.

**REL-703 – ungenutzter Build-Hinweis (niedrig):** `build_note` wird in den manuellen Workflows abgefragt, aber nicht in einem Build-Protokoll oder Artefakt-Metadaten dokumentiert.

**REL-702 – Zertifikatsidentität (mittel):** Der Release-Workflow prüft die kryptografische APK-Signatur, aber nicht den Vergleich mit einem separat dokumentierten erwarteten Zertifikats-Fingerprint. Die spätere Maßnahme darf den gemeinsamen Keystore nicht ändern.

### Positive Kontrollen

- Standard-CI verwendet minimale `contents: read`-Berechtigungen und läuft auf Push nach `main` sowie manuell.
- CI führt `test lint assembleDebug assembleRelease` aus.
- DEBUG- und Release-Signing sind getrennte manuelle Workflows mit eigenen Concurrency-Gruppen.
- Beide manuellen Workflows prüfen APK-Signatur und Application-ID; der Release-Workflow erzeugt zusätzlich SHA-256.
- Der Gradle Wrapper besitzt eine Distribution-SHA-256-Prüfsumme; direkte Versionsangaben sind im Version Catalog gepinnt.
- Temporäre Keystore-Dateien werden mit `if: always()` entfernt.

### Behebungsplan (nicht umgesetzt)

1. Externe Actions auf verifizierte vollständige Commit-SHAs pinnen und Upstream-Versionen dokumentieren.
2. Testreport-Globs für App-, Domain- und Data-Module erweitern.
3. Gradle Dependency Locking und Dependency Verification für relevante Konfigurationen einführen; Lockfiles/Metadaten committet halten.
4. Release-Gate verlangt erfolgreichen CI-Lauf auf exakt dem Release-SHA, ohne PR-Pflicht oder Änderung des Direct-to-main-Modells.
5. Build-Protokoll mit Commit-SHA, VersionCode, VersionName, Run-ID und Build-Note als Artefakt bereitstellen.
6. Öffentlichen erwarteten Zertifikats-SHA-256-Fingerprint dokumentieren und beim Release-APK prüfen. Keine privaten Keystore-Daten offenlegen.

**Abnahme:** keine beweglichen Action-Tags; Dependency-Auflösung reproduzierbar und verifiziert; vollständige Testreports; CI- und Release-Artefakt-SHA identisch; Build-Protokoll vollständig; Zertifikats-Fingerprint korrekt. CI-Grün allein ersetzt nicht den manuellen signierten Release-Workflow.

## 7. WP-09 – Produktumfang, UX und Assets

### Scope-Abgleich

Die aktuelle README und der zentrale Maßnahmenplan grenzen Analytics, QR-Code und Teilen als Future Scope ab. Die ältere `TECHNICAL-SPECIFICATION.md` enthält weiterhin historische EP1-Anforderungen für diese Funktionen. Der Dokumentkopf weist bereits darauf hin, dass die alte Spezifikation kein Implementierungsnachweis ist. Diese Abgrenzung ist korrekt, aber die Dokumentation sollte in einer späteren freigegebenen Maßnahme weiter vereinheitlicht werden.

### Verbleibende Findings

- **DOC-701:** historische technische Spezifikation vollständig gegen den verbindlichen 1.0.0-Scope abgleichen.
- **UI-001 / LOC-001/002:** sichtbare Texte und deutsche/englische Locale-Kataloge auf vollständige Key-Abdeckung und verbleibende hardcodierte UI-Texte prüfen.
- **UI-002:** eigenständige Monochrom-Silhouette des Launcher-Icons und Android-Themed-Icon-Verhalten nachweisen.
- **UI-003:** fehlende automatisierte UI-Flows nicht durch Instrumentation/Emulator beheben; kritische Logik JVM-seitig testen und echte UI-Flows manuell abnehmen.
- **UI-005:** wiederverwendbare Gestaltungskomponenten und visuelle Konsistenz prüfen. UI-004 ist laut Finding-Status behoben und bleibt kein offenes Umsetzungsfinding.

### Abnahmeplan (nicht umgesetzt)

1. Feature-Scope in README, technischer Spezifikation, Architektur und Datenschutzunterlagen konsistent halten.
2. Deutsche und englische Ressourcen-/JSON-Keys maschinell vergleichen; sichtbare UI-Texte ohne Lokalisierung erfassen.
3. Launcher-Monochrom-Asset getrennt von der farbigen Foreground-Grafik prüfen.
4. Light-/Dark-Theme, Drawer, adaptive Layouts, Dialoge, große Schrift, TalkBack-Semantik und Icon-Maskierung auf realer Hardware abnehmen.
5. Keine Analytics-, QR- oder Sharesheet-Funktion als 1.0.0-Versprechen aufnehmen, solange nicht implementiert und separat freigegeben.

## 8. CI- und Release-Nachweis auf Audit-Baseline

Der zuletzt zuvor verifizierte Android CI Run **#544** war erfolgreich auf exakt `ebdd1dae023927af223fb2af8c02dbb691f12bd3`. Er führte gemäß `ci.yml` JVM-Tests, Lint sowie DEBUG- und Release-Assembly aus. Das ist ein CI-Nachweis für diese Baseline, aber kein signierter Release-APK-Nachweis und keine manuelle Geräteabnahme.

Der separate erfolgreiche Release-Workflow und die Zertifikats-Fingerprint-Prüfung sind weiterhin nicht belegt. Der manuelle DEBUG-Workflow bleibt separat.

## 9. P1-Gesamtbewertung und nächste Schritte

Phase 7.7 dokumentiert P1-Befunde und konkrete Maßnahmen. **WP-05, WP-06 und WP-07 bleiben offen. WP-09 ist hinsichtlich Scope-Abgrenzung dokumentiert, aber hinsichtlich Lokalisierung, Icon und visueller Geräteabnahme offen.** Es wurden keine der P1-Maßnahmen implementiert.

Empfohlene Umsetzungsreihenfolge nach separater Freigabe:
1. WP-05: Fehlervertrag und Domain-Validierung.
2. WP-06: ARCH-701/CODE-701 Preview-/Screen-Trennung, danach DATA-701 und ARCH-702/705.
3. WP-07: CI-701/702/703/704 sowie REL-702/703.
4. WP-09: Lokalisierung, Assets, Scope-Dokumentation und manuelle UX-Abnahme.

P0 bleibt parallel ein Release-Blocker. Insbesondere SEC-703-Geräteprüfung, SEC-706 vollständiger Git-History-Secret-Scan, WP-04 deterministische Race-Tests und manuelle Credential-/Preview-Prüfungen sind nicht durch diese P1-Phase geschlossen.

## 10. Projektentscheidungen

- Direkte Commits ausschließlich auf `main`; niemals Pull Requests.
- REL-701 bleibt unverändert: gemeinsamer geschützter DEBUG-/Release-Keystore.
- DEBUG-APK und Release-APK bleiben getrennte manuelle Workflows.
- Keine Android-Instrumentationstests und keine Emulatorläufe.
- Kein Release 1.0.0, solange P0-Gates offen sind.
