# LinkPilot – Phasenplan zur Behebung aller verbleibenden Audit-Findings

**Stand:** 2026-12-01  
**Basis:** Audit-Findings, Phase 7.1–7.17, P0-Remediation und Release-Readiness-Unterlagen.  
**Status:** Phase 7.12–7.16 abgeschlossen; Phase 7.17 implementiert, CI-Verifikation ausstehend; Phasen 7.18–7.24 nicht freigegeben.

## 1. Verbindliche Projektregeln

- Ausschließlich direkte Commits auf `main`; niemals Pull Requests.
- Jede Phase benötigt eine ausdrückliche Freigabe vor Änderungen am Produktivcode oder an Workflows.
- Keine Android-Emulator- oder Instrumentationstests in CI. Keystore-, Credential- und UI-/Profil-Lifecycle-Abnahmen erfolgen manuell durch einen Entwickler auf realer Hardware.
- DEBUG-APK-Workflow bleibt getrennt; Release-APK wird ausschließlich über den vorgesehenen GitHub-Action-Workflow erstellt.
- REL-701 bleibt unverändert: gemeinsamer geschützter Keystore für DEBUG und Release.
- Kein Release 1.0.0, solange P0-Gates offen sind oder nicht ausdrücklich mit dokumentierter Risikoentscheidung akzeptiert wurden.
- Keine Veröffentlichung ohne separate ausdrückliche Freigabe.

## 2. Abgeschlossene Vorarbeit

### Phase 7.12 – P0 Request/Profile Race Tests
Abgeschlossen; CI #590 erfolgreich. Siehe Historie und Report `docs/PHASE-7.12-*`.

### Phase 7.13 – P0 Git-History-Secret-Scan
Abgeschlossen; vollständiger Gitleaks-Scan mit 0 Findings. Siehe `docs/PHASE-7.13-SECRET-SCAN.md`.

### Phase 7.14 – P0 Preview-Privacy und Cache
Abgeschlossen; CI #596 erfolgreich und Geräteabnahme durch Maintainer am 2026-12-01 bestätigt. Siehe `docs/PHASE-7.14-PREVIEW-PRIVACY.md`.

### Phase 7.15 – P0 Credential/Keystore-Geräteabnahme
Durch Maintainer am 2026-12-01 manuell abgenommen. Keine Emulator-/Instrumentationstests. REL-701 unverändert.

### Phase 7.16 – ARCH-702 LinkPilotApp aufteilen
Abgeschlossen; Android CI #608 erfolgreich auf `552d0ded095990af8751ba58530cc51c863bc4f7`. Siehe `docs/PHASE-7.16-ARCH702-LINKPILOTAPP-SPLIT.md`.

## 3. Umsetzungsphasen

### Phase 7.17 – DATA-701: RetrofitShortUrlRepository aufteilen
**Status:** Ausdrücklich freigegeben und implementiert; abschließende CI-Verifikation ausstehend.

**Umsetzung**
- `ShlinkShortUrlApi.kt`: Retrofit-Transportvertrag.
- `ProfileScopedShlinkApiFactory.kt`: profilbezogene Client-Erstellung, Wiederverwendung und Invalidierung.
- `ShlinkResponseMapper.kt`: JSON-/Response-Mapping, Problem-Details und Secret-Redaktion.
- `ShlinkApiException.kt`: Fehlerobjekt und HTTP-Status-zu-Domain-Mapping.
- `RetrofitShortUrlRepository.kt`: Repository-Orchestrierung.

**Erhalten**
- Profilbezogene Client-Caches mit Fingerprint statt Klartext-API-Key.
- Profil-Generation-Guard, Cancellation und Connection-Pool-Bereinigung.
- Redirect-Schutz und bestehende Timeouts.
- Bestehendes Shlink-v3-Request-/Response-Verhalten.

**Zusätzliche Tests**
- Profilisolation bei parallelen Requests.
- Client-Neuerstellung bei Server-URL-/API-Key-Wechsel.
- Profilverlust invalidiert den Cache; wiederhergestelltes Profil erhält einen neuen Client.
- Bestehende Regressionstests für Wiederverwendung, Invalidierung, Pagination, Redirects und Fehlerredaktion.

**Abnahmekriterien**
- Alle Data-/Domain-/App-JVM-Tests, Lint, DEBUG-/Release-Assembly und Android CI erfolgreich auf dem finalen Commit.
- Keine zyklischen Modulabhängigkeiten und keine Credential-Vermischung.
- Keine Emulator-/Instrumentationstests.

### Phase 7.18 – WP-05: Domain-Validierung und API-Vertragsgrenzen
**Status:** Geplant, nicht freigegeben.

- Domain-Validierung für Create/Update vervollständigen.
- Pflicht-/Optionsfelder und Problem-Details robust validieren.
- Secret-Redaktion und Pagination-Grenzfälle absichern.
- MockWebServer- und plattformunabhängige Domain-Tests ergänzen.

### Phase 7.19 – WP-08: Stabilität und Performance
**Status:** Geplant, nicht freigegeben.

- Suchanfragen, Request-Abbruch, Profilwechsel und große Pagination-Verläufe prüfen.
- Unnötige Requests vermeiden und messbare Grenzen definieren.
- Keine Phase-7.12-/7.17-Arbeiten duplizieren.

### Phase 7.20 – ARCH-705 und UI-Designsystem
**Status:** Geplant, nicht freigegeben.

- Generische themebasierte Komponenten extrahieren.
- Feature-spezifische UI im App-Modul belassen.
- Theme-/UI-Regressionen auf realer Hardware abnehmen.

### Phase 7.21 – WP-09: Lokalisierung, Assets und UX-Abnahme
**Status:** Geplant, nicht freigegeben.

- Locale-Key-Parität Deutsch/Englisch, sichtbare Texte und Themed-Icon prüfen.
- Kritische UI-Flows manuell auf realer Hardware abnehmen.

### Phase 7.22 – WP-07: CI-Supply-Chain und Release-Nachvollziehbarkeit
**Status:** Geplant, nicht freigegeben.

- Actions auf vollständige Commit-SHAs pinnen.
- Dependency Locking/Verification und Testreport-Artefakte ergänzen.
- Release-SHA-, Signatur- und Zertifikats-Fingerprint-Nachweis prüfen.
- REL-701 unverändert.

### Phase 7.23 – Dokumentation und Scope-Konsolidierung
**Status:** Geplant, nicht freigegeben.

- README, Spezifikation, Architektur und Privacy-Unterlagen konsolidieren.
- Feature-Scope-Matrix und Release-Readiness-Nachweise vervollständigen.

### Phase 7.24 – Finales Release-Readiness-Audit
**Status:** Geplant, nicht freigegeben.

- Alle Findings und P0/P1-Gates abschließend prüfen.
- Exakten Release-Commit, CI, Signatur, Package-ID und Prüfsummen nachweisen.
- Keine Veröffentlichung durchführen; separater Release-Beschluss erforderlich.

## 4. Finding-Abgrenzungen

- ARC-001/ARCH-704: Phase 7.8 umgesetzt und CI-verifiziert.
- ARC-004: Phase 7.9 umgesetzt und CI-verifiziert.
- ARCH-701: Phase 7.10/7.11 strukturell umgesetzt; CI #586 erfolgreich; Preview-Geräteabnahme in Phase 7.14 bestätigt.
- DATA-701: Phase 7.17 in obigem Umfang umgesetzt; CI-Gate noch offen.
- SEC-001/002/003: manuelle Geräteabnahme in Phase 7.15 bestätigt.
- SEC-706: Phase 7.13, 0 Findings.
- REL-701: verbindliche Entscheidung, keine Änderung.
- TEST-001: Android-Instrumentationstests und Emulator-Jobs bleiben ausgeschlossen.

## 5. Freigabestatus

Phase 7.12–7.16 sind abgeschlossen. Phase 7.17 ist freigegeben und implementiert; der erfolgreiche CI-Lauf auf dem finalen Commit ist die verbleibende Abnahmebedingung. Phasen 7.18–7.24 sind geplant und **nicht freigegeben**. Keine Phase wird automatisch durch eine vorherige Freigabe aktiviert.

**Nächster Schritt:** Phase 7.17 CI auf dem finalen Commit abschließen; anschließend separate Freigabe für Phase 7.18 abwarten.
