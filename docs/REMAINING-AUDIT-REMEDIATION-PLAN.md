# LinkPilot – Vollständiger verbleibender Audit-Behebungsplan

Stand: 2026-11-30
Basis: Audit-Findings und Phasenberichte 7.1–7.11, P0-Remediation und Release-Readiness-Unterlagen auf main.
Dieser Plan konsolidiert offene Implementierungen, Verifikationen und Release-Nachweise. Jede Umsetzungsphase benötigt eine separate Freigabe.

## 1. Verbindliche Grenzen
- Ausschließlich direkte Commits auf main; niemals Pull Requests.
- Keine Android-Instrumentationstests und keine Emulatorläufe. JVM-Tests, CI und manuelle Tests auf realer Hardware.
- DEBUG-APK-Workflow bleibt getrennt; Release-APK wird ausschließlich über den vorgesehenen GitHub-Action-Workflow erstellt.
- REL-701 bleibt unverändert: gemeinsamer geschützter Keystore für DEBUG und Release. Kein Behebungsauftrag.
- Kein Release 1.0.0, solange P0-Gates offen sind oder nicht ausdrücklich mit dokumentierter Risikoentscheidung akzeptiert wurden.
- Keine Veröffentlichung ohne separate ausdrückliche Freigabe.

## 2. Phase 7.11 – Statuskorrektur
CI #585 (Run-ID 46369008569, Commit a198d73d46d5b18dacab31d89b77b60b272da014) ist fehlgeschlagen. Ursache: fehlende Compose-Imports in ShortUrlCard.kt und ShortUrlListItem.kt sowie ein nicht zugänglicher weight-Import. Die Korrektur ist in PHASE-7.11-CI-CORRECTION.md dokumentiert. Phase 7.11 bleibt bis zu einem erfolgreichen CI-Lauf auf dem Korrekturcommit unverifiziert. Die manuelle Preview-Abnahme bleibt separat offen.

## 3. P0 – Release-Blocker

### P0-A: SEC-703 – Preview-Cache und sensible URL-Bestandteile
Bereits umgesetzt: Preview-WebView wird beim Teardown bereinigt; Profil-Löschung entfernt den Preview-Cache; URLs mit Userinfo, Query oder Fragment werden nicht persistiert.
Offen: Tokens im URL-Pfad bewerten. Generische Erkennung ist nicht zuverlässig; konservative Nicht-Caching-Regel oder klar begrenzte, dokumentierte Strategie definieren. Cache-Erzeugung, Ablauf/Löschung, Profilwechsel/-löschung und sensible URL-Bestandteile auf echtem Gerät prüfen.
Abnahme: kein unerwartetes Persistieren sensibler URL-Daten; Restrisiko dokumentiert.

### P0-B: SEC-706 – vollständiger Git-History-Secret-Scan
Vollständige Git-Historie scannen, nicht nur den aktuellen Arbeitsbaum. Findings klassifizieren; bestätigte Secrets rotieren/widerrufen und Historienrisiko bewerten. Tool, Scanbereich und Ergebnis dokumentieren, niemals Secret-Werte in Reports übernehmen.
Abnahme: vollständiger Scan ohne unbereinigte aktive Secrets oder dokumentierte Rotation.

### P0-C: WP-04 – deterministische Request-/Profil-Race-Tests
Tests für umgekehrte Refresh-Abschlussreihenfolge und verspätete Antworten nach Profilwechsel A zu B. Sicherstellen, dass alte Ergebnisse keine Daten sowie Loading-/Error-States des aktiven Profils überschreiben.
Abnahme: reproduzierbare JVM-Tests ohne Timing-Flakiness; Cancellation und Generation-Guards bleiben wirksam.

### P0-D: SEC-001/002/003 – Credential-/Keystore-Manuellabnahme
Auf realem Android-Gerät Credential-Roundtrip, Profil-AAD-Bindung, falschen/fehlenden Keystore-Key, beschädigte Payload und Löschen prüfen. First-Run- und Profil-Editor-Flows auf explizites Leeren des API-Key-States prüfen. Bereits vorhandene Tests nicht als ausgeführte Geräteprüfung ausgeben.
Abnahme: dokumentierte Gerätetests und nachvollziehbare Fehlerbehandlung.

### P0-E: Preview-Manuellabnahme
Statische Zielseite, JS-abhängige Seite, Redirects, Netzwerkfehler und Render-Timeouts prüfen. Sicherstellen, dass Preview-Fehler die Short-URL-Liste nicht beeinträchtigen. Direkte Netzwerkverbindungen und Drittressourcen im Datenschutztext korrekt beschreiben.
Abnahme: Gerätetestprotokoll; keine dynamischen Testbehauptungen ohne Durchführung.

## 4. P1 – Architektur, Codequalität und Datenintegrität

### WP-05 – Fehlergrenzen und Domain-Validierung
ARC-001/ARCH-704: transportneutraler Domain-Fehlervertrag und Data-Mapping wurden in Phase 7.8 umgesetzt; ViewModel ist von konkreten Data-Exceptions entkoppelt.
ARC-005/API-004: Domain-Validierung für Create/Update vervollständigen: absolute HTTP(S)-URL, Host, Whitespace, Slug/Titel/Tags und zulässige Update-Felder.
API-005/006: Problem-Details und API-Grenzfälle vervollständigen: fehlendes/abweichendes status, ungültiges JSON, leerer Body, HTML/Plain-Text, falsche Typen und Secret-Redaktion.
Abnahme: plattformunabhängige Domain-Tests; MockWebServer-Vertragstests; keine HTTP-Status-Verzweigung im ViewModel.

### WP-06 – Verantwortlichkeiten und modulare Struktur
ARCH-701/CODE-701: Phase 7.10/7.11 hat Screen, Preview-Renderer und einzelne UI-Komponenten aufgeteilt. Rest: CI-Korrektur und manuelle Preview-Abnahme.
ARCH-702: LinkPilotApp.kt in App-Shell-/Navigation-/Dashboard-/Connectivity-Verantwortlichkeiten zerlegen; Drawer und aktive Instanznavigation unverändert erhalten.
DATA-701: RetrofitShortUrlRepository.kt schrittweise in Transport/API-Service, profilbezogene Client-Fabrik, Response-Mapping und Fehler-Mapping trennen. Profilisolation, Cancellation, Invalidierung, Connection-Pool-Verhalten und Secret-Lebensdauer erhalten.
ARCH-705: ausschließlich generische, app-unabhängige, themebasierte Komponenten ins Designsystem verschieben.
SettingsScreen.kt und ConnectionProfilesContent.kt erst nach Verantwortlichkeitsanalyse aufteilen; nicht allein wegen Zeilenzahl.
Abnahme: unverändertes Nutzerverhalten, keine zyklischen Modulabhängigkeiten, gezielte Tests, CI und betroffene manuelle UI-Flows.

### WP-08 – Stabilität und Performance
STAB-001/002: Profilmutationen und Metadatenrequests gegen parallele/verspätete Ergebnisse absichern; Phase-7.9-Koordination berücksichtigen und Resttests ergänzen.
STAB-003: Default-Domain-Pagination ist laut Phase 7.6 serverseitig begrenzt; große Datenmengen und Request-Limits zusätzlich messen und testen.
STAB-004: Suchanfragen entprellen oder nur bei sinnvoller Eingabe auslösen; Abbruch und Profilwechsel testen.
STAB-005: profilbezogene Retrofit-/OkHttp-Invalidierung wurde in Phase 7.6 umgesetzt; Wiederverwendung und Isolation dediziert testen.
STAB-006: Preview-Lifecycle-/Cache-Verhalten durch JVM-testbare Logik absichern und reale WebView-Verifikation manuell durchführen.
Abnahme: deterministische Tests, keine unnötigen Requests/Clients, keine profilübergreifenden Daten oder Credentials.

## 5. P1 – CI, Supply Chain und Build-Nachvollziehbarkeit

### WP-07
CI-701: GitHub Actions auf verifizierte vollständige Commit-SHAs pinnen; Upstream-Versionen dokumentieren.
CI-702: Testreport-Artefakte aller relevanten Module (App, Domain, Data) hochladen.
CI-703: Gradle Dependency Locking und Dependency Verification einführen; Lockfiles und verification-metadata.xml committen.
CI-704: Branch-/Required-Check-Konfiguration und Release-SHA-Gate verifizieren. Keine PR-Pflicht und keine Änderung des Direct-to-main-Modells.
REL-702: erwarteten öffentlichen Zertifikats-SHA-256-Fingerprint dokumentieren und beim Release-Artefakt vergleichen. Keystore/Secret nicht offenlegen; REL-701 nicht ändern.
REL-703: Build-Note in Build-Protokoll/Artefakt-Metadaten übernehmen.
Abnahme: reproduzierbare Dependency-Auflösung, vollständige Reports, CI auf exakt dem Release-SHA erfolgreich, APK-Signatur und Package-ID geprüft.

## 6. P1 – UX, Lokalisierung, Assets und Scope

### WP-09
UI-001 / ARC-008 / LOC-001 / LOC-002: sichtbare Texte und Locale-Kataloge vollständig abgleichen; fehlende Keys verhindern und hardcodierte UI-Texte lokalisieren. Deutsch/Englisch müssen relevante Keys paritätisch enthalten.
UI-002: eigenständige Monochrom-Silhouette prüfen; Android-Themed-Icon auf realer Hardware abnehmen.
UI-003 / TEST-002: kritische Interaktionen ohne Instrumentation durch JVM-testbare Zustands-/Use-Case-Logik und dokumentierte manuelle Geräteflows absichern.
UI-005: gemeinsame Gestaltungskomponenten und visuelle Konsistenz prüfen; mit ARCH-705 koordinieren.
UI-006: konfigurierbare Short-URL-Darstellung und Pagination auf Regressionen prüfen.
VAL-001: Server-URL-Validierung einschließlich Hosts ohne Domain-Endung mit bestehenden Regeln und Regressionstests abgleichen.
DOC-701 / DOC-002: README, TECHNICAL-SPECIFICATION, ARCHITECTURE und Privacy-Unterlagen gegen verbindliche Feature-Scope-Matrix abgleichen. QR-Code, Analytics und Sharing nur als Future Scope führen, solange nicht implementiert.
DOC-001/003/004: Build-Anleitungen korrigieren, historische Phasen als Snapshots kennzeichnen und aktuelle Release-Readiness zentral aktuell halten.
Abnahme: Locale-Parität, reale Geräteprüfung für Themes/Icons/Drawer/Schriftgrößen/TalkBack, konsistente Scope-Dokumentation.

## 7. Release-Governance und Artefaktkette

### REL-001 / TEST-003 / TEST-004
CI muss JVM-Tests, Lint, assembleDebug und assembleRelease für den finalen Commit erfolgreich ausführen.
Manueller DEBUG-Signing-Workflow bleibt separat; erfolgreicher Build, Signatur, Package-ID, Installation und Update nachweisen.
Release-APK über den separaten Release-Workflow erzeugen; Artefakt-SHA-256, Commit-SHA, VersionCode/VersionName, Signatur-Fingerprint und Workflow-Run dokumentieren.
Privacy-/Data-Safety-Angaben vor Veröffentlichung anhand tatsächlicher Datenflüsse prüfen.
TEST-001: Android-Instrumentation ist ausdrücklich ausgeschlossen; als bewusste Teststrategie abgrenzen, nicht als noch zu implementierende CI-Aufgabe.
TEST-005: Coverage ist optionale Qualitätsverbesserung; nur aufnehmen, wenn Metrik, Schwellenwert und Wartungsaufwand entschieden sind.

## 8. Bereits umgesetzt oder nicht als offene Implementierung zu behandeln
- ARC-001/ARCH-704: Phase 7.8 umgesetzt und CI-verifiziert.
- ARC-004: Phase 7.9 umgesetzt und CI-verifiziert.
- ARCH-701: Phase 7.10/7.11 strukturell umgesetzt; CI-Korrektur und manuelle Preview-Abnahme offen.
- SEC-001/002: Korrekturen und JVM-/State-Holder-Tests vorhanden; Geräteverifikation separat offen.
- SEC-003: Testbarkeit/Prüfpfade ergänzt; manuelle Keystore-Prüfung offen.
- API-001/002: Default-Domain-Server-Pagination und Tag-Pagination in Phase 7.6 umgesetzt; Grenzfall-/Lasttests je Finding offen.
- SEC-704: profilbezogene Client-Invalidierung in Phase 7.6 umgesetzt; Race-Verifikation separat offen.
- UI-004: laut Audit-Finding behoben.
- REL-701: bewusste, verbindliche Architekturentscheidung; kein Behebungsauftrag.
- TEST-001: keine Instrumentation/Emulator-Tests gemäß Projektentscheidung.
- Kein pauschales Refactoring allein aufgrund der Zeilenzahl.

## 9. Empfohlene Reihenfolge und Freigaben
1. Phase 7.11 CI-Korrektur abschließen und CI grün nachweisen.
2. P0-Restarbeiten SEC-703/706, WP-04 und manuelle Credential-/Preview-Abnahmen.
3. ARCH-702 (LinkPilotApp) als eigene freizugebende Phase.
4. DATA-701 (Repository-Aufteilung) als eigene freizugebende Phase.
5. WP-05 Rest: Domain-Validierung und API-Problem-/Vertragstests.
6. WP-08 Rest: Suche, Pagination-/Client-Performance und Race-Regressionen.
7. ARCH-705 und WP-09 Lokalisierung/UX/Assets.
8. WP-07 CI-Supply-Chain und Release-Nachvollziehbarkeit.
9. Dokumentations-/Release-Readiness-Abschluss, finaler CI- und manueller Signing-Nachweis.

Jede Phase wird einzeln mit konkretem Scope, Testplan und Abnahmekriterien freigegeben. Ein grüner CI-Lauf schließt keine manuelle Geräteprüfung und keinen Release-Artefaktnachweis automatisch.

## 10. Statusabgleich
Ältere Audit-Findings enthalten historische Statusstände. Bei jeder Behebung AUDIT-FINDINGS.md, AUDIT-REPORT.md, AUDIT-ROADMAP.md, betroffene Phasenberichte und diesen Plan konsistent aktualisieren. Status „Verifiziert“ nur mit passendem Commit-/CI-/Gerätenachweis.
