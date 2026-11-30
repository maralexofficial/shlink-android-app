# LinkPilot 1.0.0 – Zentraler Audit- und Maßnahmenplan

**Phase:** 7.5 – Dokumentationskonsolidierung und Release-Maßnahmenplan  
**Prüfdatum:** 2026-11-29  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Audit-Baseline:** `ac2d9523f26d30ace934d3d658112cf3464c7c95`  
**Status:** Phase 7.5 abgeschlossen; Phase 7.6 teilweise umgesetzt; Phase 7.7 P1-Audit dokumentiert; Phase 7.8 WP-05 CI-verifiziert; Phase 7.9 ARC-004 implementiert und CI-verifiziert. WP-06 wird schrittweise umgesetzt: ARCH-701 ist in Phase 7.10 strukturell refaktoriert und in Phase 7.11 in einzelne UI-Komponenten-Dateien aufgeteilt; CI erfolgreich, manuelle Preview-Geräteabnahme ausstehend. ARCH-702, DATA-701 und ARCH-705 bleiben offen. Umsetzungsdetails siehe [Phase 7.8 WP-05](PHASE-7.8-WP05-IMPLEMENTATION.md), P1-Befunde siehe [Phase 7.7 P1-Audit](PHASE-7.7-P1-AUDIT.md), P0-Restbefunde siehe [Phase 7.6 P0-Remediation](PHASE-7.6-P0-REMEDIATION.md).

## Aktueller Umsetzungsstand Phase 7.8 bis 7.11

WP-05 wurde mit Domain-Fehlervertrag, Data-seitigem HTTP-Mapping, ViewModel-Entkopplung und Domain-Validierung umgesetzt. Android CI #562 auf Commit `7781c968c8daba2d894b62aec0923bac3a4625bd` war erfolgreich.

ARC-004 wurde in Phase 7.9 inkrementell umgesetzt: Request-Generationen, Operationsynchronisierung und Short-URL-Presentation-Fehlermapping sind aus den ViewModels ausgelagert. CI-Verifikation für Phase 7.9 ist erfolgreich; manuelle Geräteverifikation wurde laut Maintainer bestätigt. Details: [Phase 7.9 ARC-004](PHASE-7.9-ARC004-IMPLEMENTATION.md).

**WP-06 wird inkrementell bearbeitet.** Phase 7.10 hat ARCH-701 strukturell zerlegt; Phase 7.11 hat `ShortUrlListItem`, `ShortUrlCard` und `ShortUrlEditorDialog` jeweils in eigene Dateien ausgelagert. CI #584/#585 erfolgreich. Die manuelle Preview-Geräteabnahme aus Phase 7.10 bleibt offen. ARCH-702, DATA-701 und ARCH-705 bleiben offen. Details: [Phase 7.10 – ARCH-701](PHASE-7.10-WP06-ARCH701.md), [Phase 7.11 – Komponenten-Dateien](PHASE-7.11-WP06-ARCH701-COMPONENT-FILES.md).

## 1. Zweck und verbindliche Grenzen

Dieser Plan führt die Ergebnisse aus Phase 7.1 (Repository-/Architektur-Audit), 7.2 (Security & Privacy), 7.3 (Codequalität/Struktur) und 7.4 (CI/CD/Release-Infrastruktur) mit den bereits vorhandenen Findings aus den Phasen 1–6 und dem P0-Release-Plan zusammen.

Er ist die zentrale Planungsgrundlage für die Vorbereitung von LinkPilot 1.0.0. Die ursprünglichen Auditberichte und Finding-IDs bleiben erhalten; dieser Plan ersetzt keine technischen Detailberichte.

**In Phase 7.5 ausgeführt:** Quellen abgeglichen, Überschneidungen gekennzeichnet, Scope-Matrix erstellt, Prioritäten und Abhängigkeiten definiert, Umsetzungsreihenfolge und Abnahmekriterien festgelegt, Release-Gates präzisiert.

**Nicht ausgeführt:** Produktivcode-Refactorings, Security-Fixes, Gradle-/Workflow-Änderungen, Signing-Änderungen, Secret-Änderungen, Versionserhöhung, Release-Build, Veröffentlichung oder Store-Upload.

Verbindliche Projektentscheidungen:
- Änderungen ausschließlich direkt auf `main`; niemals Pull Requests.
- Keine Umsetzung ohne gesonderte Freigabe des jeweiligen Arbeitspakets.
- **REL-701 bleibt unverändert:** DEBUG und Release verwenden denselben geschützten Keystore und dieselben vier `LINKPILOT_*` Secrets.
- DEBUG-APK und Release-APK bleiben getrennte manuelle Workflows.
- Keine Android-Instrumentationstests und keine Emulatorläufe. Automatisierte Verifikation erfolgt über JVM-Tests, Lint und Build-Assembly; geräteabhängige Flows werden manuell auf echter Hardware geprüft.
- Kein automatischer GitHub-Release-Publish, kein AAB-Build und kein Store-Upload als Teil des aktuellen Distributionswegs.
- Google-Play-Data-Safety-Formular und Play-Store-Listing sind kein Release-Gate des geplanten externen APK-Distributionswegs. Die technische Datenschutzdokumentation bleibt erforderlich.

## 2. Quellen und Verifikationsstand

| Quelle | Zweck | Ergebnis / Grenze |
| --- | --- | --- |
| `RELEASE-READINESS-AUDIT.md` | Phase 7.1 – Repository, Architektur, frühe Security-/Release-Beobachtungen | Statische Prüfung |
| `SECURITY-PRIVACY-AUDIT.md` | Phase 7.2 – Datenflüsse, Credentials, WebView, lokale Daten | Statische Prüfung; dynamische Netzwerk-/Speicheranalyse und vollständiger History-Scan offen |
| `CODE-QUALITY-STRUCTURE-AUDIT.md` | Phase 7.3 – große Dateien, Modulgrenzen, Testbarkeit | Statische Prüfung; keine Refactorings |
| `CI-CD-RELEASE-AUDIT.md` | Phase 7.4 – Workflows, Gradle, Signing, Artefakte | Statische Konfigurationsprüfung |
| `AUDIT-FINDINGS.md` | Bestehende Finding-Historie aus Phase 1–7.4 | 40 ursprüngliche Finding-Abschnitte plus spätere Phase-7-Ergänzungen; einige IDs/Root Causes überschneiden sich |
| `P0-RELEASE-CHECKLIST.md` | P0-Abnahmen | Release-Artefakt und finaler Nachweis noch offen |
| `README.md`, `ARCHITECTURE.md`, `TECHNICAL-SPECIFICATION.md`, `RELEASE-BUILD.md` | Produktumfang und Betriebs-/Build-Beschreibung | Abweichungen werden in der Scope-Matrix ausdrücklich markiert |

### Aktueller CI-Nachweis

Android CI Run #508 ist erfolgreich für den Dokumentationsstand `ac2d9523f26d30ace934d3d658112cf3464c7c95`. Der Lauf validiert JVM-Tests, Lint sowie DEBUG- und Release-Assembly gemäß `ci.yml`.

Run: https://github.com/maralexofficial/shlink-android-app/actions/runs/46258548565

Das ist kein Nachweis eines signierten Release-Artefakts. Der separate Manual Release APK Workflow war zum Auditzeitpunkt nicht erfolgreich ausgeführt/nachgewiesen. Manual Debug APK #18 war auf einem älteren Commit erfolgreich.

## 3. Verbindliche Produkt-Scope-Matrix für 1.0.0

Die Matrix trennt implementierte Funktionen von historischen EP1-Anforderungen und späterem Future Scope. Eine Nennung in der alten technischen Spezifikation ist allein kein Beleg für eine vorhandene Funktion.

| Bereich | Status für den aktuellen Produktstand | Beleg / Abgrenzung |
| --- | --- | --- |
| Mehrere Shlink-Verbindungsprofile verwalten | Implementiert | README und Architektur beschreiben Profile, Aktivierung und profilgebundene Daten |
| API-Key pro Profil lokal verschlüsselt speichern | Implementiert | Security-Audit: AES-GCM, Android Keystore, Profil-ID als AAD |
| Verbindung/Health-Check und authentifizierte API-Prüfung | Implementiert | README, Security-Audit und Data-/API-Prüfungen |
| Short URLs auflisten, suchen und filtern | Implementiert | README und EP4-Implementierungsabschnitt |
| Short URLs erstellen, bearbeiten und löschen | Implementiert | README und EP4-Implementierungsabschnitt |
| Short-URL-Details, Domain, Tags und Besuchszahlen | Implementiert | README und EP4-Implementierungsabschnitt |
| Domains und Tags durchsuchen/anzeigen | Implementiert | README; keine weitergehende Tag-Verwaltung über diesen Beleg hinaus versprechen |
| Karten-/Listenansicht und Seitengrößen 10/20/50/100 | Implementiert | Phase 6.5 und Settings-Dokumentation |
| Website-Preview als lokale, best-effort Vorschau | Implementiert | README und Architektur; WebView-Sicherheits-/Privacy-Findings bleiben offen |
| Preview-Cache im privaten App-Cache | Implementiert | Security-/Architektur-Audit: TTL 7 Tage, max. 40 MiB |
| Dashboard, Drawer und adaptive Compose-Oberfläche | Implementiert | README und Architektur |
| Deutsche und englische Lokalisierung | Implementiert, Abnahme/Regressionen gemäß LOC-Findings nachweisen | JSON-Kataloge; LOC-001/002 |
| Light-/Dark-Theme | Implementiert laut UI-004-Status | AUDIT-FINDINGS dokumentiert UI-004 als behoben; UI-Designsystem-Abnahme bleibt separat |
| Analytics (Server/Short URL/Tag) | Nicht als 1.0.0-Funktion bestätigt; Future Scope | README bezeichnet Analytics als Future Scope; TECHNICAL-SPECIFICATION enthält ältere EP1-Anforderungen |
| QR-Code-Generierung | Future Scope / nicht als implementiert bestätigt | README und TECHNICAL-SPECIFICATION grenzen QR als späteren Umfang ab |
| Android Sharesheet / Teilen | Nicht als implementiert bestätigt | In der alten TECHNICAL-SPECIFICATION beschrieben, aber nicht in der aktuellen README-Capability-Liste belegt |
| Erweiterte Besuchsdetails, Bulk-Aktionen, Favoriten | Future Scope | TECHNICAL-SPECIFICATION, erweiterter Umfang; nicht Teil der bestätigten 1.0.0-Capabilities |
| Eigener LinkPilot-Backenddienst, Cloudkonto, geräteübergreifende Synchronisierung | Nicht vorhanden / bewusst ausgeschlossen | ARCHITECTURE.md |
| Automatische API-Key-Erstellung oder Shlink-Serverbetrieb | Nicht vorhanden / bewusst ausgeschlossen | ARCHITECTURE.md |
| AAB, automatischer Store-Upload oder automatischer GitHub-Release-Publish | Nicht Teil des aktuellen Distributionswegs | RELEASE-BUILD.md und CI-CD-RELEASE-AUDIT.md |

**Dokumentationsregel:** README, technische Spezifikation, Architektur, Datenschutzbeschreibung und Release-Checkliste müssen diese Matrix als gemeinsame Scope-Grundlage verwenden. Nicht bestätigte Features dürfen nicht als 1.0.0-Bestandteil oder Release-Versprechen dargestellt werden. Die historischen EP1-Anforderungen bleiben als Historie erkennbar, müssen aber als geplant/nicht implementiert gekennzeichnet werden.

## 4. Privacy- und Datenfluss-Baseline

Die folgende Beschreibung ist aus dem Security-/Architektur-Audit abgeleitet und muss in Nutzerhinweisen und Release-Dokumentation konsistent bleiben:

1. LinkPilot hat keinen eigenen Vermittlungsserver und benötigt kein LinkPilot-Cloudkonto.
2. Profilmetadaten werden lokal in Android DataStore gespeichert.
3. API-Keys werden getrennt von Profilmetadaten AES-GCM-verschlüsselt gespeichert; der AES-Schlüssel liegt im Android Keystore.
4. Für bestimmungsgemäße Shlink-API-Aufrufe wird der API-Key über HTTPS im Header `X-Api-Key` an den vom Nutzer konfigurierten Shlink-Server übertragen. „Lokal gespeichert“ bedeutet nicht, dass der Key nie an den Shlink-Server gesendet wird.
5. Website-Previews laden Zielseiten und von ihnen eingebundene Ressourcen direkt vom Gerät. Zielserver und Drittanbieter-Ressourcen können dadurch die normale Netzwerkverbindung des Geräts sehen und eigene Cookies/Storage setzen.
6. Preview-Snapshots werden im privaten App-Cache gespeichert. Der Cache ist nicht gleichbedeutend mit Ende-zu-Ende-verschlüsselter Speicherung.
7. Das direkte Produktionsdependency-Set enthält laut statischer Prüfung keine deklarierten Analytics-/Advertising-/Crash-SDKs. Daraus wird kein uneingeschränkter Laufzeit- oder transitive-Abhängigkeits-Nachweis abgeleitet.
8. Der vollständige Git-History-Secret-Scan und die transitive Dependency-CVE-Auswertung sind offene Nachweise.

**Privacy-Abnahme:** Nutzerhinweise müssen den Shlink-API-Key-Datenfluss, direkte Website-Preview-Anfragen, Drittressourcen und lokale Preview-Caches verständlich beschreiben. Keine unbelegte Aussage wie „es werden keinerlei Daten übertragen“ verwenden.

## 5. Konsolidierte Maßnahmenpakete

Die ursprünglichen Finding-IDs bleiben erhalten. Mehrere IDs können dieselbe Root Cause beschreiben; sie werden gemeinsam bearbeitet, aber nicht aus der Historie gelöscht.

| Paket | Priorität | Zugeordnete Findings | Maßnahme | Abnahmekriterien |
| --- | --- | --- | --- | --- |
| WP-01 Preview-Sicherheit und lokale Preview-Daten | P0 | Phase 7.1/7.2 SEC-701/702/703; STAB-006 | JavaScript-/Navigation-/Subresource-Bedrohungsmodell entscheiden; Cookie/DOM-Storage-Lebensdauer kontrollieren; sensible Zielseiten und Cache-Bereinigung behandeln; KDoc/Architektur konsistent halten | WebView-Policy ist explizit dokumentiert; keine native Bridge; Redirect-/Host-Verhalten geprüft; Cookie-/Storage-Test auf echter Hardware; Cache-TTL/Pruning und Löschverhalten nachgewiesen; keine Shlink-Credentials im Preview-Kontext |
| WP-02 Credential-Lifecycle und Secret-Assurance | P0 | SEC-001/002/003; SEC-704/705/706; REL-701 | Implementierte Vault-/State-Korrekturen durch JVM-CI und manuelle reale Gerätetests nachweisen; Credential-Cache bei Profiländerung/-löschung invalidieren; First-Run-Eingabe leeren; Git-History vollständig scannen | JVM-Tests grün; manuelle Testfälle für Vault-Roundtrip, Profilbindung, beschädigte Payload, Key-Verlust/Profil-Löschung und First-Run-Clear dokumentiert; History-Scan ohne offengelegte Werte dokumentiert; bestätigte Secrets rotiert |
| WP-03 API-Vertrag, Mapping und Domain-Validierung | P0 | API-001 bis API-006; ARC-005; STAB-003; VAL-001 | Bereits implementierte Default-Domain-Pagination, striktes Mapping, Problem-Details und Domain-Validierung gegen Shlink-Vertrag und Regressionstests verifizieren; Tag-Pagination und verbleibende Vertragstestlücken bewerten | MockWebServer-/Domain-Tests decken Pagination, Tags, Pflichtfelder, falsche JSON-Typen, Problem-Details, URL-Validierung und Fehlerfälle ab; CI grün; keine unbeschränkte unnötige Vollabfrage |
| WP-04 Profil-/Request-Races und Client-Cache | P0 | ARC-002/003/006; STAB-001/002/005; P0-Pakete 2/3 | Save/Delete/SetActive und Refreshes serialisiert/generation-geschützt halten; profilbezogene Retrofit-Clients sicher wiederverwenden und invalidieren; Credential-Wechsel und parallele Profile absichern | Deterministische Coroutine-/MockWebServer-Tests; alte Profilantworten können neuen State nicht überschreiben; exakt erwartete Request-Zahl; Credentials verschiedener Profile werden nie vermischt; Cache wird bei Änderungen/Löschung invalidiert |
| WP-05 Fehlergrenzen und Schichtenarchitektur | P1 | ARC-001; ARCH-704; ARC-004; API-004 | Transportneutrale Fehlerkategorien im Domain-Vertrag; Data übersetzt Shlink-/HTTP-Fehler; ViewModel mappt auf UI-Keys; Use-Case-Validierung konsolidieren | Keine UI-/ViewModel-Imports aus `:core:data`; keine HTTP-Status-Verzweigung im ViewModel; Domain bleibt plattformunabhängig; 401/403/404/409/422/429/5xx und unbekannte Fehler getestet |
| WP-06 Verantwortlichkeiten und modulare Struktur | P1 | ARCH-701/702/705; DATA-701; CODE-701; ARC-006; ARC-008 | ShortUrlsScreen in Screen/UI/Editor/Preview trennen; LinkPilotApp in Shell/Drawer/Routing/Dashboard/Connectivity aufteilen; Repository in API-Interface/Client-Factory/Mapper/Error-Mapper zerlegen; generische Designsystem-Komponenten gezielt verschieben; kleine Duplikate bereinigen | Dateien besitzen klar abgegrenzte Verantwortlichkeiten; keine Änderung des Nutzerverhaltens; Domain/Data/UI-Abhängigkeiten bleiben gerichtet; JVM-Tests, Lint, Debug-/Release-Assembly und manuelle betroffene Geräteflows grün |
| WP-07 CI-Supply-Chain und Build-Nachvollziehbarkeit | P1 | CI-701 bis CI-704; TEST-003/004/005; REL-703 | Actions auf verifizierte vollständige Commit-SHAs pinnen; Core-Testreports hochladen; Gradle Dependency Locking und Verification einführen; exakten Release-Commit als Gate verlangen; Build-Metadaten/Build-Note nachvollziehbar machen | Keine beweglichen Action-Tags; Lockfiles/Verification-Metadata committet; Reports aus App/Domain/Data vorhanden; CI-Lauf für exakt den Release-SHA grün; Artefaktprotokoll enthält SHA, Version, Workflow-Run und Build-Hinweis |
| WP-08 Release-Artefakt, Signatur und Version 1.0.0 | P0 | REL-001; REL-702; TEST-003; P0-Paket 6; CI-704 | VersionCode monoton erhöhen und VersionName 1.0.0 setzen; manuellen Release-Workflow auf finalem Commit ausführen; Zertifikats-Fingerprint, Application-ID, APK-SHA-256 und Artefaktinhalt prüfen; Installation/Upgrade auf echter Hardware | Signierter Release-APK-Build erfolgreich; erwarteter Zertifikats-Fingerprint bestätigt; Application-ID `xyz.maralex.linkpilot`; SHA-256 dokumentiert; APK heruntergeladen und installierbar; Update über vorhandene Installation mit demselben Keystore erfolgreich; Release-Protokoll vollständig |
| WP-09 Produktumfang, UX und Assets | P1 | DOC-701; DOC-001/002/003/004; UI-001/002/003/005; UI-004; LOC-001/002 | Scope-Matrix in README/Technik-/Architektur-/Privacy-Dokumentation übernehmen; Strings/JSON-Locale-Kataloge konsistent halten; Launcher-Monochrom-Asset prüfen; Designsystem-Komponenten und visuelle Regressionen abnehmen | Keine widersprüchlichen Feature-Versprechen; de/en Keys konsistent; UI-Texte lokalisiert; Icon-Assets korrekt; Light-/Dark-Theme und wiederkehrende Komponenten auf realem Gerät geprüft |
| WP-10 Optionale Wartbarkeit und Qualitätsmetriken | P2 | ARCH-703; TEST-005; API-006 (Restabdeckung); CODE-701 (falls nicht mit WP-06) | AppContainer nur bei tatsächlichem Wachstum; Coverage-Baseline nur bei Nutzen; weitere nicht-kritische Vertragstestfälle ergänzen | Keine DI-Bibliothek ohne Bedarf; keine künstliche Aufteilung; zusätzlicher Test-/Coverage-Aufwand bringt messbaren Nutzen |

### Explizite akzeptierte bzw. ausgeschlossene Punkte

- **REL-701 ist akzeptiert und kein Umsetzungsauftrag.** Gemeinsamer DEBUG-/Release-Keystore bleibt unverändert. WP-08 darf ausschließlich den erwarteten öffentlichen Zertifikats-Fingerprint prüfen; es darf die Signing-Konfiguration nicht trennen oder umbenennen.
- **TEST-001 (Instrumentation nicht im Standard-CI)** wird nicht durch Emulator-/Instrumentation-Jobs „behoben“. Diese Testart ist ausdrücklich ausgeschlossen. Der Nachweis erfolgt durch JVM-Regressionstests und manuelle Geräteprüfung.
- **TEST-004 (DEBUG-Workflow nicht im normalen CI)** ist durch die bewusst getrennte manuelle Workflow-Architektur begründet. Ein erfolgreicher manueller Lauf ist Nachweis; kein Signing-Secret wird in Standard-CI benötigt.
- **UI-003** bedeutet keine Freigabe für Compose-Instrumentation. Kritische Zustandslogik wird JVM-seitig getestet; echte UI-/WebView-Flows werden manuell geprüft.
- **ARCH-703** bleibt Beobachtung. Kein Hilt/Koin/anderes DI-Framework nur aus Stilgründen.
- **UI-004** ist laut Finding-Status behoben. Es bleibt kein offenes Umsetzungsfinding; die visuelle Theme-Abnahme gehört zu WP-09.
- **CI-704** führt nicht zu einer PR-Pflicht. Das Release-Gate verlangt einen erfolgreichen CI-Lauf für exakt denselben Commit-SHA, der veröffentlicht werden soll.

## 6. Finding-ID-Crosswalk

Diese Zuordnung stellt sicher, dass ältere IDs nicht verschwinden. Detaillierte Einzelbefunde und Originalformulierungen bleiben in `AUDIT-FINDINGS.md` und den Phasenberichten erhalten.

| Ursprüngliche IDs | Zentralpaket | Konsolidierung / Statushinweis |
| --- | --- | --- |
| ARC-001, ARCH-704 | WP-05 | Gleiche Layering-Root-Cause: ViewModel kennt Data-Layer-Exception |
| ARC-002, STAB-001 | WP-04 | Profiloperationen gegen parallele Ausführung absichern |
| ARC-003, STAB-002 | WP-04 | Metadaten-/Request-Generation und Profilwechsel koordinieren |
| ARC-004 | WP-05/WP-06 | ViewModel-Verantwortlichkeiten nur gezielt nach Fehlergrenzen trennen |
| ARC-005, API-004 | WP-03/WP-05 | Domain-Validierung für Create/Update |
| ARC-006, STAB-005, DATA-701 | WP-04/WP-06 | Client-/Service-Cache und Repository-Verantwortlichkeiten |
| ARC-007, UI-004 | WP-09 | Theme-Parameter ohne Wirkung; UI-004 ist laut Status behoben |
| ARC-008, UI-001 | WP-09 | UI-Texte/Lokalisierung |
| SEC-001/002/003 | WP-02 | Implementierung/Tests vorhanden, Verifikationsnachweise differenziert offen |
| Phase 7.1/7.2 SEC-701/702/703 | WP-01 | WebView-JavaScript/Storage/Cookies/Cache; SEC-701 wurde in Phase 7.2 fachlich erweitert |
| SEC-704/705/706 | WP-02 | In-Memory-Key, First-Run-State, Git-History-Scan |
| REL-701 | Akzeptiert | Gemeinsamer Keystore bleibt unverändert |
| CI-701 | WP-07 | Gleiche Root Cause in Phase 7.1 und 7.4; eine konsolidierte Maßnahme |
| DOC-701 | WP-09 | TECHNICAL-SPECIFICATION gegen aktuellen Funktionsumfang abgleichen |
| API-001, STAB-003 | WP-03 | Default-Domain-Pagination; P0-Checklist meldet Implementierung, finaler CI-Nachweis erforderlich |
| API-002/003/005/006 | WP-03 | Tags-Pagination, Mapping, Problem-Details, Vertragstestabdeckung |
| STAB-004 | WP-04 | Suchanfragen debouncen/State-Reset regressionssicher halten |
| STAB-006 | WP-01 | Preview-Lifecycle und Cache-Policy |
| UI-002 | WP-09 | Monochrome Launcher-Asset |
| UI-003 | WP-09 | UI-Testlücke ohne Instrumentation-/Emulator-Ausweitung |
| UI-005 | WP-09 | Gemeinsame Gestaltung/Designsystem; Phase 6.2 umgesetzt, Abnahme offen |
| TEST-001 | Ausgeschlossen / Ersatznachweis | Keine Instrumentation im Projekt; JVM + manuelle Hardwaretests |
| TEST-002 | WP-03/WP-04/WP-09 | Kritische Logik-/UI-Pfade gezielt durch JVM-Tests und manuelle Geräteflows abdecken |
| TEST-003 | WP-07/WP-08 | Release-Assembly in CI, signierte Artefaktkette separat manuell |
| TEST-004 | Ausgeschlossen / separater Workflow | Manueller DEBUG-Signing-Workflow bleibt von Standard-CI getrennt |
| TEST-005 | WP-10 | Coverage optional, kein unmittelbarer Release-Blocker |
| DOC-001/002/003/004 | WP-09 | Build-Anleitung, Scope, Snapshot-Status und Release-Abnahmen konsolidieren |
| LOC-001/002 | WP-09 | Locale-Key-Korrekturen implementiert; CI-Verifikation im Status beachten |
| VAL-001 | WP-03 | URL-Host-/Domainvalidierung; implementierte Korrektur mit CI-Nachweis absichern |
| REL-001 | WP-08 | Signiertes Release-Artefakt und vollständige Nachweiskette |
| CI-702/703/704 | WP-07 | Testreports, Gradle Dependency Verification, exact-SHA-Release-Gate |
| REL-702/703 | WP-07/WP-08 | Zertifikats-Fingerprint und Build-Metadaten |

**ID-Namensregel:** IDs aus verschiedenen Auditständen werden nicht stillschweigend umbenannt. Wenn derselbe Kurzcode in mehreren Phasen unterschiedliche Details bezeichnet, ist im Bericht die Phase/Quelle mit anzugeben. Die gemeinsame Root Cause bleibt über das Zentralpaket verknüpft.

## 7. Priorität und Abhängigkeiten

### Prioritätsdefinition

- **P0 – Release-Gate:** Muss vor offizieller 1.0.0-Veröffentlichung behoben oder mit expliziter, dokumentierter Risikoentscheidung akzeptiert und nachgewiesen sein.
- **P1 – Hoch priorisiert:** Muss im 1.0.0-Stabilisierungsplan terminiert sein; ein verbleibender Punkt darf nur nach Auswirkungsbewertung aus dem Release-Gate herausgenommen werden.
- **P2 – Wartbarkeit/Verbesserung:** Kein unmittelbarer Release-Blocker, sofern keine neue Auswirkung auf Sicherheit, Datenintegrität oder Kernfunktion entdeckt wird.

### Empfohlene Reihenfolge

1. **WP-02 – Credential-Assurance und History-Scan:** sensible Daten und historische Secrets zuerst absichern.
2. **WP-01 – Preview-Sicherheitsentscheidung:** externe WebView-Inhalte, Cookies/Storage und lokale Cache-Daten begrenzen.
3. **WP-03 – API-/Datenintegrität:** Pagination, Mapping und Domain-Regeln mit Shlink-Vertrag absichern.
4. **WP-04 – Profil-/Request-Races:** parallele Operationen und Credential-/Client-Cache isolieren.
5. **WP-07 – CI-Supply-Chain und Reproduzierbarkeit:** Actions pinnen, Dependency Verification und vollständige Reports.
6. **WP-05 – Fehlervertrag und Abhängigkeitsgrenzen:** erst die Layering-Grenze korrigieren, dann größere Refactorings.
7. **WP-06 – große Dateien/Modulstruktur:** inkrementell und mit Regressionstests refactoren.
8. **WP-09 – Produktumfang, UX, Lokalisierung und Assets:** Scope-Dokumente synchronisieren und sichtbare Abnahmen durchführen.
9. **WP-08 – finaler Release-Build:** erst nach den vorherigen Release-Gates auf dem finalen Commit.
10. **WP-10 – optionale Verbesserungen:** nur wenn Zeit und messbarer Nutzen vorhanden sind.

Abhängigkeiten:
- WP-05 ist Voraussetzung für Teile von WP-06, insbesondere Repository-/ViewModel-Aufteilung.
- WP-01 und WP-02 müssen vor dem finalen Privacy-/Security-Release-Gate abgeschlossen sein.
- WP-03 und WP-04 müssen vor dem finalen Datenintegritäts-/Regression-Gate abgeschlossen sein.
- WP-07 muss vor dem Release-Artefakt-Nachweis abgeschlossen sein.
- WP-09 muss vor der Veröffentlichung abgeschlossen sein, damit Nutzerhinweise und Feature-Versprechen korrekt sind.
- WP-08 ist das abschließende Release-Gate und hängt von allen P0-Paketen ab.

## 8. Verbindliche Release-1.0.0-Abnahmeliste

Ein Release ist erst zulässig, wenn jeder Punkt entweder erfüllt oder ausdrücklich als nicht zutreffend begründet ist:

1. Alle P0-Findings sind verifiziert geschlossen oder durch eine konkrete Risikoentscheidung des Maintainers akzeptiert.
2. Vollständiger Git-History-Secret-Scan durchgeführt; bestätigte Secrets gegebenenfalls rotiert.
3. Security-/Privacy-Datenflüsse einschließlich Preview-Zielseiten, Drittressourcen und Cache transparent dokumentiert.
4. Kritische API-, Pagination-, Mapping-, Validierungs- und Race-Regressionstests laufen erfolgreich.
5. Keine Android-Instrumentation oder Emulatorjobs; manuelle Geräteprüfungen sind mit Testfall, App-Version und Ergebnis dokumentiert.
6. Dependency-Lockfiles und Gradle Verification sind vorhanden oder eine explizite, begründete Ausnahme ist dokumentiert.
7. Externe GitHub Actions sind auf verifizierte Commit-SHAs gepinnt.
8. Der CI-Lauf ist für exakt den finalen Release-Commit-SHA erfolgreich.
9. `versionCode` ist monoton erhöht und `versionName` lautet `1.0.0`.
10. Manual Release APK Workflow ist auf genau diesem Commit erfolgreich.
11. APK-Signatur ist gültig; Zertifikats-Fingerprint entspricht dem erwarteten öffentlichen Fingerprint.
12. Application-ID lautet exakt `xyz.maralex.linkpilot`.
13. SHA-256 der finalen APK ist im Release-Protokoll dokumentiert.
14. APK wurde aus dem Actions-Artefakt heruntergeladen, geprüft und auf einem realen Android-Gerät installiert.
15. Update einer bestehenden Installation mit demselben Signaturschlüssel wurde manuell verifiziert.
16. README, technische Spezifikation, Architektur, Datenschutz- und Release-Dokumente verwenden konsistente Scope- und Distributionsangaben.
17. Kein DEBUG-Artefakt wird als offizieller Release ausgegeben. Der gemeinsame Keystore bleibt dabei gemäß REL-701 unverändert.

### Release-Protokoll – Pflichtfelder

- VersionName / VersionCode
- Release-Commit-SHA
- erfolgreicher Android-CI-Run und URL
- erfolgreicher Manual-Release-Run und URL
- APK-Dateiname und Dateigröße
- Application-ID
- Zertifikats-SHA-256-Fingerprint
- APK-SHA-256
- manueller Installations-/Upgrade-Test: Gerät, Android-Version, Ergebnis
- offene akzeptierte Risiken mit Maintainer-Entscheidung

## 9. Dokumentations-Kanon

Für den Release gelten folgende Zuständigkeiten:

| Dokument | Verbindlicher Inhalt |
| --- | --- |
| `README.md` | Kurzbeschreibung, tatsächlich implementierte Features, Future Scope, Build-Einstieg |
| `TECHNICAL-SPECIFICATION.md` | Fachliche Anforderungen; historische EP1-Anforderungen klar von 1.0.0-Implementierung trennen |
| `ARCHITECTURE.md` | Aktuelle Architektur, Datenflüsse, Module, Security-/Preview-Verhalten |
| `SECURITY-PRIVACY-AUDIT.md` | Technische Sicherheitsbefunde, Datenflüsse, Restrisiken und Verifikationsgrenzen |
| `RELEASE-BUILD.md` / `DEBUG-BUILD.md` | Tatsächliche Workflow- und Signing-Abläufe, Artefakte und Teststrategie |
| `P0-RELEASE-CHECKLIST.md` | Abnahmezustand und Nachweise aller P0-Release-Gates |
| `AUDIT-FINDINGS.md` | Vollständige Finding-Historie und Status pro ID |
| Dieses Dokument | Zentraler Maßnahmenplan, Prioritäten, Crosswalk, Abhängigkeiten und finale Release-Abnahme |

## 10. Phase-7.5-Ergebnis und nächste Freigaben

Phase 7.5 ist abgeschlossen, wenn dieses Dokument und die Querverweise committed sind. Die Dokumentation ist keine technische Behebung und erteilt keine Umsetzungsfreigabe.

Empfohlene nächste Umsetzungsphase ist **Phase 7.6 – P0 Security, Credential- und API-Datenintegrität** mit WP-02, WP-01, WP-03 und WP-04 in einzeln freizugebenden Arbeitspaketen. Vor jeder Implementierung wird der genaue Umfang der jeweiligen Teilphase festgelegt.

**REL-701 bleibt unverändert.**  
**Keine Pull Requests.**  
**Direkte Commits ausschließlich auf `main`.**  
**Keine Emulator-/Instrumentationstests.**  
**Kein Release 1.0.0 ohne vollständige Release-Gate-Nachweise.**
