# EP0 – Repository-Baseline und Bestandsaufnahme

**Projekt:** Shlink Android  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Untersuchter Branch:** `main`  
**Erfassungszeitpunkt:** 2026-11-25  
**Phase:** EP0 – Analyse und Baseline  
**Status:** Analyse abgeschlossen; keine App-Implementierung vorgenommen

## 1. Zusammenfassung

Das Repository ist ein nahezu leeres, privates GitHub-Repository. Es enthält aktuell ausschließlich eine MIT-Lizenz und eine minimale README-Datei. Es existiert noch kein Android-/Gradle-Projekt, keine Quellcodebasis, keine Tests, keine CI-Konfiguration und keine technische Projektdokumentation.

Damit gibt es keine bestehende Implementierung, die bei der Architekturplanung berücksichtigt oder geschützt werden muss. Die technische Grundlage kann in EP1 und EP2 gezielt festgelegt und aufgebaut werden.

## 2. Repository-Metadaten

| Merkmal | Baseline |
| --- | --- |
| Repository | `maralexofficial/shlink-android-app` |
| Sichtbarkeit | Private |
| Default-Branch | `main` |
| Branches | Nur `main` gefunden |
| Branch-Schutz | GitHub-Branch-Metadatum meldet `protected: false` |
| Repository-Größe | 0 KB (GitHub-Metadatum) |
| Commits zum Erhebungszeitpunkt | 1 |
| Releases | Keine Releases gefunden |
| Pull Requests | Keine gefunden |
| Issues | Keine gefunden |
| GitHub Actions Runs | 0 |
| Lizenz | MIT |
| Letzter Push | 2026-11-25 |

### HEAD zum Erhebungszeitpunkt

- Branch: `main`
- Commit: `f7b7881f9db9a4cb3dd5e8c957461b114a6625a5`
- Commit-Nachricht: `Initial commit`
- Commit-Zeitpunkt: 2026-11-25 11:06:18 UTC
- Commit-Signatur: von GitHub als gültig verifiziert
- Parent-Commits: keine (Initial Commit)

Es wurden keine zusätzlichen Branches oder Pull Requests angelegt. Der EP0-Bericht wurde anschließend direkt auf `main` committet. Der aktuelle HEAD ist dadurch der EP0-Dokumentationscommit.

## 3. Vollständiger Dateibestand

Der rekursive Git-Tree des Initial-Commits (Baseline vor EP0-Dokumentation) enthielt genau zwei Dateien:

| Pfad | Typ | Größe | Bewertung |
| --- | --- | ---: | --- |
| `LICENSE` | Datei | 1.073 Bytes | MIT License, Copyright 2026 Alexander Brgmnn |
| `README.md` | Datei | 20 Bytes | Nur Projektüberschrift `# shlink-android-app` |

Zum Erhebungszeitpunkt existierten keine weiteren Dateien oder Verzeichnisse. Der EP0-Bericht wurde anschließend als einzige neue Datei ergänzt.

## 4. Android- und Build-Baseline

Folgende Bestandteile sind nicht vorhanden:

- `settings.gradle.kts` und Root-`build.gradle.kts`
- Gradle Wrapper (`gradlew`, Wrapper-JAR und Wrapper-Properties)
- `gradle/libs.versions.toml)
- Android-App-Modul und AndroidManifest
- Kotlin-Quellcode und Package-Struktur
- Android-Ressourcen
- Unit-, Instrumented- oder UI-Tests
- ProGuard-/R8-Konfiguration
- Projektweite Gradle-Konfiguration
- Dokumentation zu Architektur, Entwicklung oder Releases

**Buildstatus:** Nicht ausführbar, da kein Gradle-/Android-Projekt vorhanden ist. Es wurde kein Build gestartet und kein Build-Erfolg behauptet.

## 5. CI- und GitHub-Baseline

- Im Repository existiert kein `.github/workflows`-Verzeichnis.
- GitHub Actions meldet keine Workflow-Runs.
- Für den aktuellen Initial Commit existieren keine Check-Runs.
- Der Commit-Status-Endpunkt liefert `pending` mit null Status-Einträgen. Das ist kein fehlgeschlagener Build, sondern es liegen keine Statusprüfungen vor.
- Es wurden keine Pull Requests oder Issues gefunden.

Der Branch-Endpunkt meldet `protected: false`. Die separate Branch-Protection-Abfrage war über die verfügbare GitHub-Integration nicht lesbar (HTTP 403); Repository-Rulesets konnten ebenfalls nicht eingesehen werden. Daher wird keine weitergehende Aussage zu allen serverseitigen Schutzregeln getroffen.

## 6. Referenzprojekte geprüft

Für die Projektvorgehensweise wurden die vom Auftraggeber genannten Repositories eingesehen:

### hearo-android-app

Übernommene Orientierungspunkte für die spätere Umsetzung:

- Android-Validierung über GitHub Actions.
- JDK 21 und Android SDK in CI.
- Getrennte CI- und manuell gestartete DEBUG-APK-Workflows.
- Unit-Tests vor der Quellcodekompilierung.
- APK-Signatur- und Application-ID-Prüfung im Build-Workflow.

Hinweis: Hearo besitzt eine eigene Projektstruktur und wird nicht unverändert kopiert.

### mx-xiaomi-dashboard (DashXO)

Übernommene Orientierungspunkte für die spätere Umsetzung:

- Kotlin und Gradle Kotlin DSL.
- Jetpack Compose und Material 3 als bestehende Referenz für native UI.
- Klare Trennung von App, Domain, Application und Data.
- Dokumentierte Architektur- und Entwicklungsregeln.
- Kleine, fachlich abgegrenzte Features.
- ADRs für dauerhafte Architekturentscheidungen.
- Getrennte CI-Validierung und DEBUG-APK-Erstellung.
- Tests für fachliche Schichten und Android-App.

Die konkrete Shlink-Architektur wird erst in EP1 spezifiziert und nicht vorweggenommen.

## 7. Festgestellte Risiken und offene Punkte

| ID | Befund | Auswirkung | Behandlung |
| --- | --- | --- | --- |
| EP0-01 | Keine Android-Projektbasis | Kein Build und keine App-Ausführung möglich | Gradle-/Android-Grundlage in späterer freigegebener Phase aufbauen |
| EP0-02 | Keine CI | Änderungen werden aktuell nicht automatisch validiert | CI-Konzept in EP1/EP8 planen und später implementieren |
| EP0-03 | Keine Architektur- oder Entwicklungsdokumentation | Noch keine verbindlichen technischen Regeln | Architektur und ADR-Struktur in EP1 festlegen |
| EP0-04 | Keine Tests | Keine automatisierte Regressionserkennung | Teststrategie vor bzw. mit Implementierung festlegen |
| EP0-05 | Package-ID und App-Identität nicht festgelegt | Spätere Identitätsänderungen können Installationen/Updates beeinflussen | Verbindliche Entscheidung und ADR in EP1 |
| EP0-06 | Shlink-API-Kompatibilität noch nicht spezifiziert | API-Verhalten kann zwischen Shlink-Versionen variieren | API-Versionierung, Authentifizierung und Fehlerverträge in EP1 untersuchen |

## 8. Umfang und Änderungen in EP0

EP0 war auf Bestandsaufnahme und Baseline begrenzt.

- Keine App-Implementierung.
- Keine Gradle- oder Android-Dateien angelegt.
- Keine Abhängigkeiten hinzugefügt.
- Keine bestehenden Dateien verändert.
- Keine Branches erstellt.
- Keine Pull Requests erstellt.
- Keine CI-Workflows angelegt.

Dieses Dokument ist der EP0-Ausgangsbericht. Es dient als Referenz für die nachfolgenden Phasen.

## 9. Abschlusskriterien

| Kriterium | Ergebnis |
| --- | --- |
| Repository und Default-Branch geprüft | Erfüllt |
| Git-Historie und HEAD erfasst | Erfüllt |
| Vollständiger rekursiver Dateibestand geprüft | Erfüllt |
| Android-/Gradle-Baseline erfasst | Erfüllt |
| CI-/Workflow-Baseline geprüft | Erfüllt |
| Referenzprojekte eingesehen | Erfüllt |
| Risiken und offene Architekturfragen dokumentiert | Erfüllt |
| Keine Implementierung außerhalb EP0 | Erfüllt |

**EP0-Ergebnis:** Bestandsaufnahme abgeschlossen. Es besteht keine vorhandene Android-Implementierung. Der nächste Schritt ist EP1 – Architektur und technische Spezifikation. EP1 beginnt erst nach ausdrücklicher Freigabe.
