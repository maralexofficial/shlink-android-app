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
- Navigation und Back-Stack, First-Run und Profilwechsel.
- Lade-, Fehler-, Leer-, Offline- und Berechtigungszustände.
- Accessibility, Touch Targets, Semantik, Kontrast und Schriftgrößen.
- Adaptive Layouts auf Smartphone/Tablet und Landscape.
- Konsistenz des Dark-Designsystems und Lokalisierung.

### Phase 5 – Stabilität & Performance
- Nebenläufigkeit, Lifecycle, Cancellation und stale responses.
- Client-/Connection-Pool-Lebensdauer, Paging und große Datenmengen.
- WebView-Vorschau: Timeouts, Cache-Limits, Abbruch und Ressourcenfreigabe.
- Speicher-/Bitmap-Verhalten und Offline-/Netzwechsel.

### Phase 6 – Tests & CI/CD
- Domain-/Data-/ViewModel-Testabdeckung und kritische Negativpfade.
- CI bleibt ohne Emulator: `test lint assembleDebug`.
- Instrumentation-Tests separat auf echtem Android-Gerät.
- Dependency-/License-/Vulnerability-Scanning als gesonderte Entscheidung.
- CI-Workflow-Permissions, Action-Pinning und Artifact-Aufbewahrung prüfen.

### Phase 7 – Dokumentation & Release Readiness
- README, technische Spezifikation, Architektur und tatsächliche Features abgleichen.
- Signing-Secrets, Debug-/Release-Trennung, Versionierung und APK-Metadaten.
- Privacy-/Data-Safety-Aussagen und Play-Store-Anforderungen.
- Release-Checkliste und bekannte Einschränkungen.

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