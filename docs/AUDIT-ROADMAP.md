# LinkPilot – Audit- und Behebungs-Roadmap

**Stand:** 2026-11-26  
**Baseline:** `79c61e8654866f781993b30ab807aced6b2fc298`

## Leitprinzipien

- Audit und Implementierung bleiben getrennt.
- Findings werden vor Umsetzung dokumentiert und priorisiert.
- Umsetzung erfolgt phasenweise, nach expliziter Freigabe.
- Direkte Arbeit auf `main`; keine Branches und keine Pull Requests.
- Jede Korrektur enthält Regressionstests, Dokumentationsupdate und CI-Verifikation.
- Keine Finding-Schließung allein aufgrund einer Codeänderung.

## Behebungsplan Phase 1 – Architektur

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | ARC-001 | Domain-Fehlervertrag und Mapping statt Data-Exception im ViewModel | UI importiert keine Data-Exception; Status-Mapping getestet |
| 2 | ARC-002, ARC-003 | Atomare Save-Reservierung; Request-Generation/Job für Metadaten | Race-Regressionstests grün |
| 3 | ARC-005 | Domain-Validierung für Create/Update | Domain-Tests für valide/ungültige Eingaben |
| 4 | ARC-006 | Client-/Service-Fabrik pro Profil und sichere Invalidierung | Wiederverwendungs-, Profilisolations- und Invalidierungstests |
| 5 | ARC-004 | Verantwortlichkeiten inkrementell extrahieren | kleinere ViewModels ohne übermäßige Abstraktion |
| 6 | ARC-007 | Theme-API korrigieren oder Light-Mode später implementieren | API entspricht tatsächlich unterstütztem Theme |
| 7 | ARC-008 | Ressourcen-Lokalisierung vervollständigen | Deutsch/Englisch vollständig, keine relevanten Hardcodes |

Die Umsetzung sollte in kleinen Teilpaketen erfolgen. ARC-001 bis ARC-003 sind zuerst zu behandeln, weil sie Layering und nebenläufige Zustände betreffen.

## Behebungsplan Phase 2 – Security

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | SEC-001 | **Implementiert:** Credential-Payload validieren und Fehler sicher vereinheitlichen | JVM-CI und Android-Instrumentation ausführen |
| 2 | SEC-002 | **Implementiert:** API-Key-State bei Cancel/Success sofort löschen | Unit-CI grün; UI-Flow auf Gerät prüfen |
| 3 | SEC-003 | **Implementiert:** Vault-Abstraktion und Keystore-/Repository-Instrumentationstests ergänzt | Instrumentation auf Android-Gerät ausführen und Ergebnis protokollieren |
| 4 | Ergänzend | Gesamte Secret-Flussprüfung (UI → Use Case → DataStore → Keystore → HTTP) | keine Secrets in Logs, SavedState oder ungeschützten Persistenzpfaden |
| 5 | Ergänzend | Manifest, WebView, TLS, Redirects, Backup, Dependencies und Release-Konfiguration final gegenprüfen | Security-Checkliste vollständig, Restrisiken dokumentiert |

## Weitere Auditphasen

### Phase 3 – Shlink API & Datenintegrität
- API v3 Endpunkte, Request-/Response-Mapping und Problem-Details gegen Vertrag prüfen.
- Paging, Filterkombinationen und Default-Domain-Filter prüfen.
- Create/Update/Delete auf Validierung, Profilbindung und Fehlerfälle prüfen.
- Nicht-idempotente Mutationen dürfen nicht automatisch wiederholt werden.
- Tests mit MockWebServer für Grenzfälle und unerwartete Antworten.

### Phase 4 – UI/UX & Design
- Audit abgeschlossen und dokumentiert; UI-001 bis UI-004 sind offen.
- Umsetzung und Abnahmekriterien siehe Behebungsplan Phase 4 am Ende dieses Dokuments.

### Phase 5 – Stabilität & Performance
- Audit abgeschlossen; Umsetzung teilweise gestartet.
- STAB-002 und STAB-003 sind im aktuellen Code bereits durch Generation-/Job-Koordination bzw. serverseitiges DEFAULT-Paging abgedeckt und besitzen Regressionstests.
- STAB-004 (350-ms-Such-Debounce) und STAB-005 (profilbezogene Retrofit-/OkHttp-Wiederverwendung mit Credential-Fingerprint) wurden umgesetzt. CI #400 stellte einen Fehler beim ersten Profil-State-Reset fest: Suchfilter gingen beim Initialisieren des Profils verloren. Korrektur committed; erneute CI-Verifikation läuft. CI lädt JUnit-XML- und HTML-Testberichte bei jedem Ergebnis als 14-Tage-Artefakt hoch.
- STAB-001 enthält bereits atomare Mutationsreservierung und Refresh-Generation-Guards; zusätzliche Race-Abdeckung ist offen.
- STAB-006 bleibt offen; Preview-Lifecycle-/Cache-Regressionstests fehlen.
- Umsetzung und Abnahmekriterien siehe Behebungsplan Phase 5 am Ende dieses Dokuments.

### Phase 6 – Tests & CI/CD
- Domain-/Data-/ViewModel-Testabdeckung und kritische Negativpfade.
- CI bleibt ohne Emulator: `test lint assembleDebug`.
- Instrumentation-Tests separat auf echtem Android-Gerät.
- Dependency-/License-/Vulnerability-Scanning als gesonderte Entscheidung.
- CI-Workflow-Permissions, Action-Pinning und Artifact-Aufbewahrung prüfen.

### Phase 7 – Dokumentation & Release Readiness
- Audit abgeschlossen und dokumentiert; DOC-001 bis DOC-004 und REL-001 sind offen.
- Umsetzung und Abnahmekriterien siehe Behebungsplan Phase 7 am Ende dieses Dokuments.

### Phase 8 – Abschluss
- Alle Findings verifiziert oder als Risiko akzeptiert.
- Priorisierte Restarbeiten und Release-Blocker ausweisen.
- Abschlussbericht mit Test-/CI-Nachweisen und Restrisiken.

## Priorisierung

1. Sicherheits- und Credential-Fehler.
2. Datenintegrität und Profilisolation.
3. Nebenläufigkeitsfehler und API-Korrektheit.
4. Architekturgrenzen und Wartbarkeit.
5. Lokalisierung, UI-Konsistenz und niedrige Prioritäten.
undefined

## Behebungsplan Phase 3 – Shlink API & Datenintegrität

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | API-001 | Default-Domain-Abfrage begrenzen und konsistente Paging-Strategie festlegen | Mehrseitige Datenbestände, Request-Limits, Abbruch und Profilwechsel getestet |
| 2 | API-002 | Tag-Pagination gemäß verifiziertem Shlink-v3-Vertrag vollständig auswerten | Alle vertraglich gelieferten Tags verfügbar; Folgefehler kontrolliert |
| 3 | API-003 | Pflichtfelder strikt, optionale Felder vertragskonform mappen | Fehlende/falsch typisierte Pflichtfelder erzeugen kontrollierten Mapping-Fehler |
| 4 | API-004 | Domain-Validierung für Create und Update ergänzen | Domain-Tests decken bestätigte Regeln und Grenzwerte ab |
| 5 | API-005 | Problem-Details robust parsen; HTTP-Status bleibt maßgeblich | Standard-, leere, ungültige und widersprüchliche Fehlerpayloads getestet |
| 6 | API-006 | MockWebServer- und Domain-Regressionstests ergänzen | Alle API-001–API-005-Testfälle laufen in JVM-CI |

Umsetzung in dieser Reihenfolge, sofern keine Abhängigkeit eine andere Reihenfolge erfordert. API-Verhalten muss anhand des dokumentierten Shlink-v3-Vertrags belegt werden; keine nicht dokumentierten Parameter oder Semantiken voraussetzen. Findings bleiben bis erfolgreicher Umsetzung und Verifikation offen.


## Behebungsplan Phase 4 – UI/UX & Design

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | UI-001 | Benutzerseitige Texte vollständig in deutsche/englische Ressourcen überführen | Ressourcen-Vollständigkeit, statische Prüfung und Sprachwechseltests erfolgreich |
| 2 | UI-002 | Eigenständiges Monochrom-Asset und Adaptive-Icon-Safe-Zone herstellen | Asset-Prüfung sowie Launcher-/Themed-Icon-Abnahme auf realem Gerät |
| 3 | UI-003 | Kritische Compose-Interaktionen automatisiert abdecken und Accessibility-Prüfungen ergänzen | Instrumentation auf Android-Gerät; Dialog-, Formular-, Filter- und Navigationstests erfolgreich |
| 4 | UI-004 | Theme-API an Dark-only-Produktumfang anpassen oder später echtes Light-Scheme implementieren | Keine wirkungslosen Parameter; unterstützte Themes eindeutig dokumentiert |
| 5 | Ergänzend | Kontrast, Touch Targets, TalkBack, große Schrift, Landscape und Tablet-Layouts prüfen | Ergebnisse je Gerät/Android-Version dokumentiert; Abweichungen als Findings erfasst |
| 6 | Ergänzend | Splashscreen- und IME-Verhalten gegen Release-Zielgeräte prüfen | Vorhandene System-Splash-Konfiguration und Tastaturverhalten auf Gerät verifiziert |

Umsetzung erst nach separater Freigabe. UI-001 bis UI-004 bleiben bis zur Umsetzung und erfolgreichen Verifikation offen. Die dokumentierten Designvorgaben aus EP6/EP7 – insbesondere Navy-/Türkis-Dark-Palette, adaptive Layouts und scrollbare Dialoge – bleiben maßgeblich.


## Behebungsplan Phase 5 – Stabilität & Performance

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | STAB-001 | Profilmutationen koordinieren; Save atomar reservieren; Refresh gegen stale responses schützen | Coroutine-Race-Tests und Profilwechseltests erfolgreich |
| 2 | STAB-002 | Metadatenrequests abbrechen/deduplizieren und State-Veröffentlichung absichern | Verzögerte Requests überschreiben keinen neueren State |
| 3 | STAB-003 / API-001 | Default-Domain-Paging begrenzen und API-Vertrag berücksichtigen | Request-Limits, große Datenmengen und Cancellation getestet |
| 4 | STAB-004 | Suchanfragen debouncen und alte Abfragen abbrechen | Mehrere schnelle Eingaben erzeugen nur eine finale Abfrage |
| 5 | STAB-005 / ARC-006 | Profilbezogene OkHttp-/Retrofit-Clients wiederverwenden und sicher invalidieren | Wiederverwendungs-, Isolations- und Invalidierungstests erfolgreich |
| 6 | STAB-006 | Cache-Policy testbar machen und WebView-Lifecycle manuell abnehmen | TTL/Pruning per JVM-Test; Timeout, Cancellation und Dispose manuell auf Gerät geprüft |

**Status:** Freigegeben und in Umsetzung. STAB-002/003 sind im vorhandenen Code bereits umgesetzt und durch ViewModel-Regressionstests abgesichert. STAB-004 und STAB-005 wurden ergänzt. STAB-001 benötigt zusätzliche Race-Regressionstests; STAB-005 erhält einen MockWebServer-Test für Connection-Reuse; STAB-006 besitzt JVM-Tests für TTL/Pruning, während WebView-Timeout/Cancellation/Dispose manuell auf dem Gerät geprüft werden müssen. CI-Verifikation läuft nach Abschluss des aktuellen Änderungspakets. Laufzeit-/Speicherwerte sind ergänzend auf einem realen Android-Zielgerät zu messen.


## Behebungsplan Phase 6 – Tests & CI/CD

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | TEST-001 | Separaten Android-Emulator-/Instrumentation-Job ergänzen | Keystore-, DataStore- und Compose-Instrumentation laufen in CI erfolgreich |
| 2 | TEST-002 | Kritische Lücken aus Phase 1/3/5 sowie UI-Dialoge systematisch testen | Priorisierte Testmatrix ist automatisiert abgedeckt |
| 3 | TEST-003 | Release-Build-Validierung ohne Veröffentlichung ergänzen | Release-Artefakt, Package-ID und Signaturprüfung erfolgreich |
| 4 | TEST-004 | Manuellen DEBUG-Signing-Pfad kontrolliert ausführen und Installation abnehmen | Signierter DEBUG-APK-Workflow und Geräteinstallation dokumentiert |
| 5 | TEST-005 | Coverage-Berichte als Baseline einführen | Modulbezogener Coverage-Bericht als CI-Artefakt verfügbar |

Abhängigkeiten: TEST-001 und TEST-002 vor dem finalen Release-Readiness-Gate; TEST-003 vor einer Release-Freigabe. TEST-004 benötigt konfigurierte Repository-Secrets und eine manuelle Ausführung. TEST-005 ist zunächst messend, ohne sofortige harte Mindestschwelle. Umsetzung erst nach separater Freigabe.


## Behebungsplan Phase 7 – Dokumentation & Release Readiness

| Reihenfolge | Findings | Maßnahme | Abnahmekriterium |
| --- | --- | --- | --- |
| 1 | DOC-001 | CI-Aussagen in DEBUG-BUILD.md korrigieren | Dokument stimmt exakt mit ci.yml überein |
| 2 | DOC-002 | Kanonische Feature-/Scope-Matrix erstellen und README/TECHNICAL-SPECIFICATION synchronisieren | Implementiert/geplant/nicht im MVP eindeutig getrennt |
| 3 | DOC-003 | Historische Snapshot-Statusangaben kennzeichnen; Architekturstatus aktualisieren | Historische Fakten bleiben erhalten, aktueller Status ist eindeutig |
| 4 | DOC-004 | Zentrale Release-Readiness-Checkliste mit allen offenen EP-/Audit-Abnahmen | Jede Abnahme hat Status und Nachweis/Referenz |
| 5 | REL-001 | Release-Artefakt-, Signing-, Versionierungs- und Play-Store-Prozess spezifizieren und validieren | Reproduzierbares Release-AAB/APK, Signatur, Version und Store-/Privacy-Checkliste bestätigt |

REL-001 ist ein Release-Blocker und muss vor einer öffentlichen Veröffentlichung geschlossen sein. Keine Veröffentlichung und kein Store-Upload ist Bestandteil der Audit- oder Dokumentationskorrektur. Umsetzung erst nach separater Freigabe.

## Phase 8 – Abschluss und priorisierter Maßnahmenplan (Audit abgeschlossen)

**Status:** Analyse/Priorisierung abgeschlossen; keine Produktivcodeänderung und keine Release-Freigabe.

- 37 Finding-IDs in sieben Gruppen sind im AUDIT-FINDINGS.md konsolidiert.
- Überlappende Root Causes sind gemeinsam zu bearbeiten, ohne Finding-IDs für die Nachverfolgbarkeit zu verlieren.
- SEC-001 bis SEC-003 sind implementiert, aber wegen ausstehender Geräte-/Keystore-Verifikation nicht vollständig geschlossen.
- Phase 3–7 bleiben Umsetzungsarbeitspakete; Dokumentation der Findings ist keine technische Behebung.
- Android CI #214 ist grün für JVM-Tests, Lint und Debug-Assembly. Instrumentation, manuelles DEBUG-Signing und Release-Build sind davon nicht umfasst.

**Prioritäten:** P0 Security-/Credential-Verifikation, API-Paging/Datenintegrität, Profil-/Request-Races, Mapping/Validierung, kritische Instrumentation und Release-Artefaktkette. P1 umfasst API-/UI-/Architektur-/Performance- und Dokumentationskorrekturen. P2 umfasst inkrementelle Wartbarkeit, Coverage-Baseline und zusätzliche Geräte-/Accessibility-Prüfungen.

**Release-Gate:** Nicht freigegeben. REL-001 bleibt Release-Blocker bis ein reproduzierbarer Release-Build/AAB, geschützte Signierung, Artefaktprüfung, Versionierungsstrategie sowie Privacy-/Store-Abnahme nachgewiesen sind. Ein erfolgreicher Standard-CI-Lauf ersetzt diese Nachweise nicht.

Die vollständige Bewertung, Gruppenübersicht, Nachweise und Abnahmekriterien stehen im Phase-8-Abschlussabschnitt des AUDIT-REPORT.md.


## Phase 6.1 – Localization-Key-Audit

| Finding | Maßnahme | Abnahmekriterium | Status |
| --- | --- | --- | --- |
| LOC-001 | Fehlende Settings-/Navigation-Keys ergänzen und falsche Code-Referenzen korrigieren | 217 identische Keys in de/en; keine fehlenden statischen Lookups in geprüften Screens | Implementiert, CI offen |
| LOC-002 | Fallback auf jeweils andere unterstützte Sprache statt roher Key-Ausgabe | Fehlende Übersetzung wird aus Fallback-Katalog geliefert; unbekannte Sprache wird normalisiert | Implementiert, CI offen |

**Abgrenzung:** Design-System, First-Run-Layout und URL-Preview gehören zu späteren Phase-6-Teilphasen und werden hier nicht verändert.


## Phase 6.2 – Design-System: Nachbesserung

| Bereich | Korrektur | Abnahmekriterium | Status |
| --- | --- | --- | --- |
| Dark Palette | Navy Blue als Background-/Surface-/SurfaceVariant-Basis; Türkis ausschließlich als Akzent | Alle Dark-Surfaces verwenden die zentralen Navy-Rollen | Implementiert, CI offen |
| Dialogsystem | Gemeinsamer Dialog mit expliziter Surface-Farbe und 0 dp Tonal Elevation | Kein türkisfarbener Material-Overlay; alle App-Dialoge zentralisiert | Implementiert, CI offen |
| URL-Details | Kontrastreiche Informationsgruppen, auswählbare URLs, Scrollbereich und klare Hierarchie | Lange Zieladressen und Metadaten lesbar auf schmalen Displays | Implementiert, Geräteabnahme offen |
| Regression | Locale-Key-Parität, Build, Lint und JVM-Tests | CI grün; manuelle Dark-Mode-Abnahme auf Zielgerät | Ausstehend |

**Korrekturgrund:** Die vorherige Umsetzung verwendete eine petrolfarbene Dark-Surface und positive Tonal Elevation. Die CI prüfte Kompilierung und vorhandene Tests, aber keine visuellen Farbkontraste. Die Nutzerprüfung zeigte deshalb trotz grüner CI sichtbare Designfehler.

### Ergänzung: VAL-001 – Domain-Endung der Server-URL

- HTTPS allein reicht nicht aus: Der Hostname muss eine gültige Domain-Endung besitzen.
- Die Regel wird zentral in `ConnectionProfileValidator` angewendet und sowohl im First-Run als auch im Instanz-Manager sichtbar validiert.
- Ungültige Eingaben werden bereits vor dem Verbindungstest blockiert.
- JVM-Regressionstests decken Hostnamen ohne Endung und gültige Domainnamen ab.

## Phase 6.3 – First-Run-Neugestaltung

| Bereich | Umsetzung | Abnahmekriterium | Status |
| --- | --- | --- | --- |
| Einstieg | Eigenständige, klare Willkommens- und Einführungsstruktur | Kein alter, unstrukturierter Formular-Card-Aufbau | Implementiert, CI offen |
| Verbindung | Profilname, HTTPS-Serveradresse und API-Key mit Feldbeschreibungen | Eingaben sind auf kleinen Displays nutzbar und verständlich |
| Feedback | Fortschritt, Ladezustand, Fehler- und Verbindungsergebnis | Status ist sichtbar und barrierearm beschriftet |
| Sicherheitshinweis | Lokale Speicherung und Verbindungsprüfung verständlich erklärt | Keine falsche Aussage über Secret-Speicherung |
| Lokalisierung | Alle neuen Texte in de/en JSON-Katalogen | Identische Key-Struktur in beiden Sprachen |

**Abnahme:** JVM-Tests, Lint, Debug-/Release-Assembly und manuelle DEBUG-APK-Prüfung auf einem realen Gerät. Keine Emulator- oder Instrumentationstests.


## Phase 6.4 – URL-Preview-Rendering

| Bereich | Korrektur | Abnahmekriterium | Status |
| --- | --- | --- | --- |
| Render-Warteschlange | 12-Sekunden-Gesamtlimit umfasst Slot-Wartezeit und Rendering | Kein dauerhaft aktiver Ladeindikator bei blockiertem Render | Implementiert, CI offen |
| WebView-Snapshot | Auf visuellen Commit warten; Software-Layer für Bitmap-Zeichnung | Vorschau enthält sichtbaren Seiteninhalt oder neutralen Fallback | Implementiert; Geräteprüfung vom Nutzer bestätigt |
| Fehlerbehandlung | Hauptframe-Fehler und Renderprozess-Abbruch beenden Vorschau | Preview-Fehler beeinflussen Short-URL-Liste nicht | Implementiert |
| Cache | 7-Tage-TTL und 40-MiB-Pruning beibehalten | Cache-Policy-JVM-Tests grün | Vorhanden |

**Abnahme:** Sichtbare Vorschau auf dem realen Android-Gerät vom Nutzer bestätigt. CI-Verifikation für die Renderkorrektur ist separat nachzuweisen. Keine Emulator- oder Instrumentationstests.


## Phase 6.5 – Allgemeine App-Einstellungen

| Bereich | Umsetzung | Abnahmekriterium | Status |
| --- | --- | --- | --- |
| Darstellung | Karten- und Listenansicht für Short URLs | Listenansicht ist kompakt und enthält keine Preview-Komponente | Implementiert, CI offen |
| Website-Previews | DataStore-Schalter; Preview-Rendering bei deaktivierter Einstellung vollständig übersprungen | Kein WebView-Preview-Aufruf bei deaktivierter Option; Listenansicht deaktiviert Previews | Implementiert, CI offen |
| Seitengröße | 10 / 20 / 50 / 100; DataStore-Persistenz und serverseitige API-Pagination | ViewModel übergibt gewählte Seitengröße und startet nach Änderung bei Seite 1 | Implementiert, JVM-Tests ergänzt |
| Pagination | Controls nur bei `pagesCount > 1` | Bei null oder einer Seite werden keine Pagination-Aktionen angezeigt | Implementiert, CI offen |
| Lokalisierung | Allgemein-Tab in de/en JSON | Identische Keys in beiden Sprachen | Implementiert; 30 identische Keys geprüft |

**Standardwerte:** Kartenansicht, Website-Vorschauen aktiviert, 20 Einträge pro Seite. Bestehende Nutzer erhalten diese Werte ohne Migration. Keine Emulator- oder Android-Instrumentationstests.

## Phase 7 – Release Readiness 1.0.0

### Phase 7.1 – Repository- und Architektur-Audit

**Status:** Analyse und Dokumentation abgeschlossen; keine Produktivcodeänderungen.

- Baseline: `b83211b21f3dadad139006f906e8d2924222d827`.
- Vollständiger Git-Tree mit 132 Dateien erfasst; vier Gradle-Module identifiziert.
- Verantwortlichkeitsinventur der größten Kotlin-Dateien durchgeführt.
- ARCH-701 bis ARCH-703, DATA-701, SEC-701, REL-701, CI-701 und DOC-701 dokumentiert.
- Vollständiger Bericht: [RELEASE-READINESS-AUDIT.md](RELEASE-READINESS-AUDIT.md).

### Geplante Folgephasen (separat freizugeben)

- **7.2 Security & Privacy:** Secret-Flüsse, Keystore, UI-/Memory-Lebensdauer, Netzwerk, WebView, Logs, Backup, Abhängigkeiten und Signing-Schlüsselgrenzen prüfen.
- **7.3 Codequalität & Struktur:** große Dateien, Verantwortlichkeiten, Duplikate, Wiederverwendung, Testbarkeit und Refactoring-Reihenfolge.
- **7.4 CI/CD & Release-Infrastruktur:** Action-SHA-Pinning, DEBUG-/Release-Signing-Trennung, Artefaktprüfung, Build-Reproduzierbarkeit und Release-Gates.
- **7.5 Dokumentation & Maßnahmenplan:** Feature-Matrix, Datenschutz-/Nutzerhinweise, Release-Checkliste, Findings-Priorisierung und 1.0.0-Abnahme.

**Verbindlich:** Kein Produktivcode-Refactoring, keine Versionserhöhung und keine Footer-/Branding-Änderung ohne jeweilige Freigabe. Änderungen weiterhin direkt auf `main`, keine Pull Requests.

### Phase 7.2 – Security & Privacy

**Status:** Statische Quellcode-/Konfigurationsprüfung und Dokumentation abgeschlossen; keine Produktivcodeänderungen.

- Vollbericht: [SECURITY-PRIVACY-AUDIT.md](SECURITY-PRIVACY-AUDIT.md).
- SEC-701/702: WebView-JavaScript, DOM Storage, Cookies, Navigation und externe Subressourcen.
- SEC-703: Preview-Snapshot-Cache im privaten App-Cache.
- SEC-704: API-Key-Lebensdauer im Retrofit-/OkHttp-Service-Cache.
- SEC-705: explizites Leeren des First-Run-API-Key-Felds.
- SEC-706: vollständiger Git-History-Secret-Scan als offener Nachweis.
- Direkte Dependency-Liste geprüft; transitive CVE-/SDK-Auswertung bleibt offen.

**REL-701 – akzeptiert:** Nutzerentscheidung vom 2026-11-29: derselbe geschützte Keystore bleibt für DEBUG und Release. Keine Änderung oder Trennung ohne neue Freigabe. Das verbleibende Risiko wird dokumentiert, aber nicht als offener Behebungsauftrag geführt.

Keine Emulator- oder Instrumentationstests. Dynamische Geräte-/Netzwerkprüfung ist nicht erfolgt.

## Phase 7.3 – Codequalität und Struktur

**Status:** Statische Analyse und Dokumentation abgeschlossen; keine Produktivcodeänderungen.

- Vollbericht: [CODE-QUALITY-STRUCTURE-AUDIT.md](CODE-QUALITY-STRUCTURE-AUDIT.md).
- Baseline: `45811dbaf35836b8cfbbf37019c7238de73a63e3`; 134 Dateien, 52 Kotlin-Dateien, vier Module.
- Findings: ARCH-701/702, DATA-701, ARCH-704/705 und CODE-701; ARCH-703 bleibt Beobachtung.
- Refactoring-Reihenfolge: Domain-Fehlervertrag, ShortUrlsScreen/Preview-Aufteilung, Repository-Aufteilung, Navigation-Aufteilung, Designsystem-Konsolidierung.
- Keine Umsetzung ohne separate Freigabe; keine Emulator-/Instrumentationstests.
- **REL-701 bleibt unverändert.**



## Phase 7.4 – CI/CD und Release-Infrastruktur

**Status:** Statische Prüfung und Dokumentation abgeschlossen; keine Workflow-/Gradle-/Signing-Änderungen.

- Vollbericht: [CI-CD-RELEASE-AUDIT.md](CI-CD-RELEASE-AUDIT.md).
- Android CI #504 auf Baseline `a96dba7` erfolgreich (Tests, Lint, Debug-/Release-Assembly).
- Manual Debug APK #18 erfolgreich auf älterem Commit `b83211b`.
- Manueller Release-APK-Build und Release-Artefakt noch nicht nachgewiesen.
- Findings: CI-701 bis CI-704 sowie REL-702/REL-703.
- Release-Gate: grüner CI-Lauf für exakt den Release-Commit, erfolgreicher signierter Release-Build, Zertifikats-Fingerprint, APK-SHA-256 und manueller Installations-/Upgrade-Test.
- **REL-701 bleibt unverändert:** gemeinsamer DEBUG-/Release-Keystore.
- Keine Emulator-/Instrumentationstests; keine PRs; Änderungen weiterhin direkt auf `main`.



## Phase 7.5 – Dokumentationskonsolidierung und Release-Maßnahmenplan

**Status:** Abgeschlossen – Analyse, Crosswalk, Priorisierung und Abnahmekriterien dokumentiert. Keine technische Umsetzung.

- Zentraler Plan: [RELEASE-1.0.0-REMEDIATION-PLAN.md](RELEASE-1.0.0-REMEDIATION-PLAN.md).
- Finding-Historie ergänzt und mit WP-01 bis WP-10 verbunden.
- Produkt-Scope-Matrix trennt implementierte Funktionen von älteren EP1-Anforderungen und Future Scope.
- Privacy-Baseline präzisiert: Shlink-API-Key wird für authentifizierte Requests an die konfigurierte Instanz gesendet; Website-Previews laden Zielseiten/Drittressourcen direkt; Preview-Snapshots liegen im privaten App-Cache.
- Release-Gates für exakten Commit-SHA, signierten APK-Build, Zertifikats-Fingerprint, SHA-256, Paket-ID und manuelle Installation/Upgrade festgelegt.
- Android CI #508 erfolgreich für `ac2d9523f26d30ace934d3d658112cf3464c7c95`; kein Nachweis eines signierten manuellen Release-Artefakts.
- **REL-701 bleibt unverändert:** gemeinsamer DEBUG-/Release-Keystore ist akzeptiert.
- Keine PRs, keine Emulator-/Instrumentationstests, keine Versionserhöhung und kein Release 1.0.0.

### Nächste empfohlene Phase

**Phase 7.6 – P0 Security, Credential- und API-Datenintegrität.** Die Umsetzung ist nicht durch Phase 7.5 freigegeben. Jedes Arbeitspaket benötigt eine eigene konkrete Freigabe. Vorgeschlagene Reihenfolge: WP-02, WP-01, WP-03, WP-04. WP-07 und WP-08 bleiben notwendige Release-Gates.


## Phase 7.6 – P0 Security, Credential- und API-Datenintegrität

**Status:** Teilweise umgesetzt; keine vollständige Abnahme.

- First-Run-API-Key-State wird nach erfolgreichem Setup und beim Dispose explizit geleert.
- Preview-WebView: JavaScript, DOM Storage, Database Storage und Cookies deaktiviert; Cookie-/WebView-Cache-Bereinigung beim Teardown ergänzt.
- Shlink-v3-Tag-Pagination implementiert; JVM-MockWebServer-Test für mehrere Seiten ergänzt.
- Bereits vorhandene Profilmutationssperren sowie Request-Generation-/Job-Guards bleiben aktiv.
- SEC-704 ist technisch adressiert: Profil-Save/Delete invalidiert gecachte Retrofit-Services, bricht laufende Calls ab und nutzt einen Generation-Guard; Profil-Löschung leert zusätzlich den Preview-Cache.
- Offen: SEC-703 (Restrisiko pfadbasierter Tokens und manuelle Geräteverifikation), SEC-706 (Git-History-Secret-Scan), deterministische Race-Tests für verspätete Antworten und manuelle Hardwaretests.

Verbindliche Detailübersicht: [PHASE-7.6-P0-REMEDIATION.md](PHASE-7.6-P0-REMEDIATION.md). Keine Emulator-/Instrumentationstests; kein Release 1.0.0 bei offenen P0-Gates.


## Phase 7.8 – WP-05 Fehlergrenzen und Schichtenarchitektur

**Status:** Teilweise umgesetzt; finale CI-Abnahme ausstehend.

- ARC-001 / ARCH-704: transportneutralen Fehlervertrag in Domain ergänzt; Data übersetzt HTTP-Status in Fehlerkategorien; ViewModel mappt Domain-Kategorien auf UI-Fehler-Keys.
- ARC-005 / API-004: Create-/Update-Validierung in Domain beibehalten und um Portgrenzen sowie Update-URL-Normalisierung ergänzt.
- Regressionstests in Domain, Data (MockWebServer) und App/ViewModel ergänzt.
- ARC-004 bleibt offen; keine pauschale ViewModel-Zerlegung.
- CI #554 muss auf dem letzten Codecommit erfolgreich sein.

Details: [Phase 7.8 WP-05](PHASE-7.8-WP05-IMPLEMENTATION.md).
