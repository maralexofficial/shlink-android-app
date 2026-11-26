# EP4 – Short-URL-Verwaltung

**Projekt:** LinkPilot  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Freigabe:** 2026-11-25 – ausdrücklich erteilt  
**Voraussetzung:** EP3 abgeschlossen; CI für den EP3-Stand grün  
**Status:** Implementierung EP4.1–EP4.5 vorhanden; EP4.6 offen (CI-Abnahme fehlgeschlagen)

**Implementierungsstand:** EP4.1–EP4.5 sind implementiert. Unit-Tests, Lint und `assembleDebug` liefen im CI-Lauf #128 erfolgreich. Der Compose-Instrumentierungstest aus Lauf #138 wurde nicht ausgeführt, weil der Emulator auf dem GitHub-gehosteten Linux-Runner mangels Hardwarebeschleunigung nicht booten konnte. Ursache, Fehlversuch und verbindliche Gegenmaßnahmen sind in [Lessons learned](LESSONS-LEARNED.md) dokumentiert. EP4.6 bleibt offen, bis die Instrumentierungstests in einer nachweislich geeigneten Umgebung ausgeführt wurden.

## Ziel

Die App erhält eine vollständige erste Short-URL-Verwaltung für das explizit aktive Shlink-Verbindungsprofil. Die Umsetzung umfasst paginierte Listen, Suche/Filter, Erstellen, Custom Slugs, Domain-/Tag-Zuordnung, Details, Bearbeiten und Löschen mit Bestätigung.

Alle Requests, Ergebnisse und UI-Daten müssen strikt an die Profil-ID gebunden bleiben. Gleiche Server-URLs mit unterschiedlichen API-Keys bleiben getrennte Daten- und Berechtigungskontexte.

## Teilphasen

### EP4.1 – API-Vertrag und Domain-Grundlage
- [x] Offizielle Shlink-OpenAPI-Schemas und unterstützte v3-Endpunkte für Short URLs, Domains und Tags verifiziert.
- [x] Domain-Modelle, Filter-/Paging-Parameter, Repository-Verträge und Use Cases definiert.
- [x] DTOs und Mapping von Domain-Typen getrennt.
- [x] API-Vertragstests ergänzt.

### EP4.2 – Lesen, Pagination und Suche
- [x] Short-URL-Liste für das aktive Profil laden.
- [x] Serverseitige Pagination mit Lade-/Fehler-/Leerzuständen implementiert.
- [x] Suche und API-seitig unterstützte Filter umgesetzt.
- [x] Doppelte Requests, Paging-Races und verspätete Antworten nach Profilwechsel abgesichert.
- [x] Tests für Pagination, Filter, Profilisolation und Fehlerfälle ergänzt.

### EP4.3 – Erstellen und Metadaten
- [x] Create-Request mit Ziel-URL und den vom API-Vertrag unterstützten optionalen Feldern implementiert.
- [x] Domains und Tags für das aktive Profil laden und auswählbar machen.
- [x] Eingaben validieren und API-Validierungsfehler abbilden.
- [x] Schreibrequests ohne automatische Wiederholung.
- [x] Tests für Request-Mapping, Validierung, Fehler und Profilbindung ergänzt.

### EP4.4 – Details und Bearbeiten
- [x] Short-URL-Details laden und darstellen.
- [x] Editierbare Felder gemäß offiziellem API-Vertrag bearbeiten.
- [x] Nicht editierbare Felder als read-only darstellen.
- [x] Erfolgreiche Änderungen gezielt in Listen-/Detailzustand übernehmen.
- [x] Tests für Mapping, Aktualisierung, Fehler und Profilwechsel ergänzt.

### EP4.5 – Löschen und UX-Abschluss
- [x] Löschen nur nach expliziter Bestätigung.
- [x] Keine automatische Wiederholung bei unklarem Netzwerkabbruch.
- [x] Create, Update und Delete sind gegenseitig exklusiv; parallele UI-Aufrufe können keine laufende Mutation abbrechen oder überholen.
- [x] Schreiboperationen bleiben an die beim Start aktive Profil-ID gebunden; vor dem Request wird das Profil erneut validiert.
- [x] Fehler und Cancellation geben den Schreib-Lock zuverlässig frei.
- [x] Lade-, Empty-, Error-, Offline- und Berechtigungszustände implementiert.
- [x] Compose-UI-Tests vorhanden.
- [x] Emulator-Start aus der regulären Linux-CI entfernt; Instrumentierungstests werden nicht als bestanden gewertet.
- [ ] Compose-Instrumentierungstests in einer Umgebung mit verifizierter Emulator-Hardwarebeschleunigung ausführen.

### EP4.6 – Dokumentation und vollständige Qualitätssicherung
- [ ] Architektur, technische Spezifikation, README, ADRs und EP4-Abschlussbericht final abgleichen.
- [x] `./gradlew --no-daemon test lint assembleDebug` im CI-Lauf #128 erfolgreich.
- [ ] CI auf dem aktuellen `main` vollständig grün verifizieren.
- [ ] Compose-Instrumentierungstests auf einem Android-Emulator in einer nachweislich unterstützten Umgebung erfolgreich ausführen.
- [ ] Abnahmekriterien vollständig prüfen und EP4 erst danach abschließen.

## Sicherheits- und Architekturregeln
- Kein API-Key in UI-State, Logs, Exceptions oder Test-Reports.
- API-Requests verwenden ausschließlich das explizit zugeordnete Profil.
- Keine Daten oder Ergebnisse zwischen Profilen wiederverwenden.
- HTTPS/TLS-Validierung und bestehende Redirect-Schutzregeln beibehalten.
- Keine automatischen Retries für Create, Update oder Delete.
- Create, Update und Delete werden im Short-URL-ViewModel serialisiert; während einer laufenden Schreiboperation werden weitere Schreibaufrufe verworfen, statt den HTTP-Request durch Coroutine-Cancellation möglicherweise nur lokal abzubrechen.
- Domain bleibt frei von Android-, Retrofit- und DataStore-Abhängigkeiten.
- UI greift ausschließlich über ViewModels/Use Cases auf Daten zu.
- Bestehende Modulstruktur beibehalten; neue Gradle-Module nur bei nachgewiesenem Bedarf.
- Direkte Commits auf `main`; keine Pull Requests.

## Separater manueller DEBUG-Build (projektweiter Workflow)

Der signierte DEBUG-APK-Build ist ein eigener, ausschließlich manuell gestarteter GitHub-Actions-Workflow: [Manual DEBUG APK](../.github/workflows/debug-build.yml). Er ist **kein Bestandteil des automatischen CI-Laufs und wird nicht durch Push/PR ausgelöst**. CI validiert weiterhin Unit-Tests, Lint und Assembly; Compose-Instrumentierungstests bleiben separat und benötigen eine verifizierte Emulator-Umgebung; der manuelle Workflow erstellt und signiert die herunterladbare APK mit dem dedizierten LinkPilot-Keystore.

Einrichtung und benötigte Repository-Secrets: [Manually signed DEBUG APK](DEBUG-BUILD.md). Keystore und Zugangsdaten sind projektspezifisch; HEARO-/DashXO-Keystores werden nicht wiederverwendet.

## Explizit nicht Teil von EP4
- Analytics und Besuchsstatistiken.
- QR-Code-Generierung.
- Bulk-Aktionen.
- Serverseitige API-Key-Verwaltung.
- Release-Signing oder Play-Store-Veröffentlichung.

## Abnahmekriterien
- [x] Short URLs werden für das aktive Profil serverseitig paginiert geladen.
- [x] Suche und vereinbarte Filter funktionieren ohne Vermischung der Profile.
- [x] Erstellen unterstützt die verifizierten optionalen Felder.
- [x] Details und Bearbeiten entsprechen dem unterstützten Shlink-API-Vertrag.
- [x] Löschen erfordert eine explizite Bestätigung.
- [x] API- und Netzwerkfehler werden nachvollziehbar behandelt.
- [x] Profilwechsel und parallele Requests können keine fremden oder veralteten Ergebnisse anzeigen.
- [x] Domain-/Data-Vertragstests sowie ViewModel-Tests für Paging und Profilwechsel sind ergänzt.
- [ ] Compose-Instrumentierungstests sind im CI erfolgreich.
- [ ] Dokumentation entspricht vollständig dem implementierten Verhalten.
- [ ] Vollständiger CI-Lauf inklusive Emulator-Tests ist grün.
