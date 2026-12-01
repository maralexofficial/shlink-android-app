# LinkPilot – Phasenplan zur Behebung aller verbleibenden Audit-Findings

**Stand:** 2026-11-30  
**Basis:** Audit-Findings, Phase 7.1–7.13, P0-Remediation und Release-Readiness-Unterlagen.  
**Status:** Phase 7.12 und 7.13 abgeschlossen; Phase 7.14 abgeschlossen (CI #596 erfolgreich; Geräteabnahme vom Maintainer am 2026-12-01 bestätigt); Phase 7.15 manuell abgenommen; Phase 7.16 freigegeben und in Umsetzung; Phasen 7.17–7.24 geplant und nicht freigegeben.

## 1. Verbindliche Projektregeln

- Ausschließlich direkte Commits auf `main`; niemals Pull Requests.
- Jede Phase benötigt eine ausdrückliche Freigabe vor Änderungen am Produktivcode oder an Workflows.
- Keine Android-Emulator- oder Instrumentationstests in CI. Keystore-, Credential- und UI-/Profil-Lifecycle-Abnahmen erfolgen manuell durch einen Entwickler auf realer Hardware und werden mit Gerät, Android-Version, Commit-SHA, Prüfschritten und Ergebnissen dokumentiert.
- DEBUG-APK-Workflow bleibt getrennt; Release-APK wird ausschließlich über den vorgesehenen GitHub-Action-Workflow erstellt.
- REL-701 bleibt unverändert: gemeinsamer geschützter Keystore für DEBUG und Release.
- Kein Release 1.0.0, solange P0-Gates offen sind oder nicht ausdrücklich mit dokumentierter Risikoentscheidung akzeptiert wurden.
- Keine Veröffentlichung ohne separate ausdrückliche Freigabe.

## 2. Abgeschlossene Vorarbeit

### Phase 7.11 – CI-Korrektur
- Fehlende Compose-Imports in `ShortUrlCard.kt` und `ShortUrlListItem.kt` korrigiert.
- Unzulässigen direkten `weight`-Import entfernt.
- Dokumentation und vollständiger Restmaßnahmenplan angelegt.
- Commit: `72bd0ca928c99578aaae8dd11de32807f3f6e114`.
- **CI #586 erfolgreich** auf genau diesem Commit: [Run #586](https://github.com/maralexofficial/shlink-android-app/actions/runs/46370638620).
- Die manuelle Preview-Abnahme auf realem Gerät bleibt offen und ist Teil der P0-Abnahme.

## 3. Geplante Umsetzungsphasen

### Phase 7.12 – P0: Deterministische Request- und Profil-Race-Tests
**Zugeordnete Findings:** WP-04; ergänzend STAB-001/002.

**Umfang**
- Umgekehrte Refresh-Abschlussreihenfolge deterministisch testen.
- Verspätete Antworten nach Profilwechsel A → B testen.
- Verifizieren, dass alte Requests keine Daten, Loading- oder Error-States des aktiven Profils überschreiben.
- Vorhandene Generation-Guards, Cancellation und Profilbindung gezielt absichern.

**Abnahmekriterien**
- Reproduzierbare JVM-Tests ohne Timing-Flakiness.
- Tests schlagen bei Entfernen der relevanten Guards erwartungsgemäß fehl.
- CI grün auf dem finalen Commit.
- Keine Änderung am Verhalten außerhalb der Request-/Profil-Koordination.

### Phase 7.13 – P0: Git-History-Secret-Scan
**Zugeordnetes Finding:** SEC-706.  
**Status:** <badge>Abgeschlossen / verifiziert</badge> – 2026-11-30.

**Umfang und Ergebnis**
- Vollständige Git-Historie mit Gitleaks 8.24.2 geprüft; Checkout mit `fetch-depth: 0`.
- Gitleaks wurde explizit mit `--log-opts="--full-history --all"` ausgeführt, damit alle erreichbaren Commit-Historien über alle geladenen Refs gescannt werden.
- Ergebnis: **0 Fundstellen**. Keine Treffer zur Klassifizierung, keine bestätigten aktiven Secrets und keine Rotation erforderlich.
- Ausgabe und JSON-Artefakt sind redigiert; Secret-Werte wurden nicht ausgegeben.
- Zum Scanzeitpunkt war `main` der einzige Branch.
- Der Nachweis wird mit dem finalen Phase-7.13-Commit und dem dazugehörigen Workflow-Lauf verknüpft.

**Abnahmekriterien – erfüllt**
- Vollständiger Scan der Repository-Historie.
- Keine unbereinigten aktiven Secrets; keine Rotation erforderlich.
- Methode, Umfang, Ergebnis und Restrisiko dokumentiert.
- Details: [Phase 7.13 – Secret Scan](PHASE-7.13-SECRET-SCAN.md).

### Phase 7.14 – P0: Preview-Privacy und Cache-Verhalten
**Zugeordnete Findings:** SEC-703, STAB-006.  
**Status:** Abgeschlossen – CI #596 erfolgreich; manuelle Geräteabnahme vom Maintainer am 2026-12-01 bestätigt.

**Umsetzung**
- Cache-Persistenz ist auf HTTP(S)-Origin-Root-URLs ohne Userinfo, Query, Fragment oder Pfad begrenzt. Pfadsegmente werden grundsätzlich als potenziell tokenhaltig behandelt.
- Persistenz wird zusätzlich anhand der finalen WebView-URL nach Redirects geprüft.
- Cache-Policy-Versionmarker löscht vorhandene Preview-Snapshots aus der vorherigen Policy beim ersten Zugriff nach dem Update.
- TTL (7 Tage), Größenlimit (40 MiB) und Profil-Löschung bleiben erhalten.
- JVM-Regressionstest für nicht-leere URL-Pfade ergänzt.

**Abnahmekriterien**
- JVM-Tests und Android CI auf dem finalen Commit erfolgreich.
- Manuelle Geräteprüfung dokumentiert: statische Seite, JS-abhängige Seite, Redirect, Netzwerkfehler, Render-Timeout, Profil-Löschung und Cache-Migration.
- Preview-Fehler beeinträchtigen nicht die Short-URL-Liste.

**Detailbericht:** [Phase 7.14 – Preview-Privacy und Cache](PHASE-7.14-PREVIEW-PRIVACY.md).

### Phase 7.15 – P0: Credential- und Keystore-Geräteabnahme
**Zugeordnete Findings:** SEC-001, SEC-002, SEC-003.  
**Status:** Manuelle Geräteabnahme durch den Maintainer am 2026-12-01 ausdrücklich bestätigt und als ausreichend akzeptiert.

**Umfang**
- Manuelle Prüfung auf echtem Android-Gerät: Credential-Roundtrip, Profil-AAD-Bindung, beschädigte Payload, fehlender/ungültiger Keystore-Key und Credential-Löschung.
- First-Run- und Profil-Editor-Flows auf explizites Leeren des API-Key-States prüfen.
- JVM-/State-Holder-Tests beibehalten. Keine Android-Instrumentationstests oder Emulator-Jobs einführen. Die AndroidKeyStore-/AES-GCM-Funktionalität, AAD-Profilbindung, beschädigte Payloads und Key-Verlust werden im Rahmen einer manuellen Entwickler-Geräteabnahme auf realer Hardware geprüft.

**Abnahmekriterien**
- JVM-Tests, Lint, DEBUG-/Release-Assembly und reguläre Android CI grün auf dem finalen Commit.
- Vollständiges manuelles Geräteabnahmeprotokoll mit Entwickler, Gerät/Android-Version, Commit-SHA, Prüfschritten und Ergebnissen; keine Emulator- oder Instrumentationstest-Reports erforderlich.
- Fehlerfälle führen zu kontrolliertem Credential-Fehlerverhalten.
- Keine API-Keys in Logs, SavedState oder nicht vorgesehenen persistenten Ablagen.

### Phase 7.16 – ARCH-702: LinkPilotApp aufteilen
**Zugeordnetes Finding:** ARCH-702.

**Umfang**
- `LinkPilotApp.kt` nach Verantwortlichkeiten zerlegen: App-Shell, Drawer/Navigation, Dashboard und Connectivity-/Instanzkontext.
- Aktuelle Navigation und aktive Instanznavigation unverändert erhalten.
- Nur notwendige Tests und Dokumentation anpassen.

**Abnahmekriterien**
- Keine unbeabsichtigte Änderung an Navigation, Drawer oder Instanzwechsel.
- Klare Zuständigkeiten und keine zyklischen Abhängigkeiten.
- JVM-Tests, Lint, DEBUG-/Release-Assembly und CI grün.
- Betroffene UI-Flows manuell auf realem Gerät geprüft.

### Phase 7.17 – DATA-701: RetrofitShortUrlRepository aufteilen
**Zugeordnetes Finding:** DATA-701; ergänzend ARC-006/STAB-005.

**Umfang**
- Transport/API-Service, profilbezogene Client-Fabrik, Response-Mapping und Fehler-Mapping trennen.
- Profilbezogene Wiederverwendung und Invalidierung erhalten.
- Cancellation, Connection-Pool-Bereinigung, Generation-Guard und Secret-Lebensdauer erhalten.
- Keine unnötige dauerhafte Klartext-Credential-Kopie im Cache.

**Abnahmekriterien**
- Tests für Wiederverwendung, Profilisolation, URL-/Key-Änderung, Profil-Löschung und Invalidierung.
- Parallele Requests verschiedener Profile vermischen keine Credentials.
- API-Verhalten und Fehler-Mapping bleiben kompatibel.
- CI grün; keine zyklischen Modulabhängigkeiten.

### Phase 7.18 – WP-05: Domain-Validierung und API-Vertragsgrenzen
**Zugeordnete Findings:** ARC-005, API-003, API-004, API-005, API-006.

**Umfang**
- Domain-Validierung für Create/Update vervollständigen: absolute HTTP(S)-URL, Host, Whitespace, Slug/Titel/Tags und zulässige Update-Felder.
- Pflichtfelder und optionale Felder im Response-Mapping eindeutig unterscheiden.
- Problem-Details robust behandeln: fehlendes/abweichendes `status`, ungültiges JSON, leerer Body, HTML/Plain-Text und falsche Typen.
- Secret-Redaktion in Fehlerpfaden absichern.
- API-001/002: bereits umgesetzte Default-Domain- und Tag-Pagination nicht neu implementieren; verbleibende Grenzfall- und Request-Limit-Tests ergänzen.

**Abnahmekriterien**
- Plattformunabhängige Domain-Unit-Tests.
- MockWebServer-Vertragstests für gültige und fehlerhafte Antworten.
- Keine Regression der Shlink-v3-Pagination.
- Keine Secrets in Fehlerobjekten oder Logs.

### Phase 7.19 – WP-08: Stabilität und Performance
**Zugeordnete Findings:** STAB-001 bis STAB-006, soweit nicht in früheren Phasen geschlossen.

**Umfang**
- Suchanfragen entprellen bzw. unnötige Requests vermeiden; Abbruch und Profilwechsel testen.
- Request-Koordination und Profilmutationen auf Lücken prüfen, ohne Phase 7.12 dupliziert umzusetzen.
- Default-Domain-Pagination und Tag-Pagination auf große Datenmengen und Request-Limits prüfen.
- Retrofit-/OkHttp-Wiederverwendung und Invalidierung anhand Phase 7.17 verifizieren.
- Preview-Lifecycle-/Cache-Logik mit JVM-testbaren Teilen absichern.

**Abnahmekriterien**
- Messbare Begrenzung unnötiger Requests.
- Deterministische Tests für Abbruch, Profilwechsel und veraltete Antworten.
- Keine profilübergreifenden Daten oder Credentials.
- CI grün.

### Phase 7.20 – ARCH-705 und UI-Designsystem
**Zugeordnetes Finding:** ARCH-705; UI-005.

**Umfang**
- Nur app-unabhängige, generische und themebasierte Komponenten ins Designsystem-Modul verschieben.
- Feature- und Shlink-spezifische UI im App-Modul belassen.
- Gemeinsame Gestaltung und Dark-/Light-Theme-Konsistenz prüfen.
- `SettingsScreen.kt` und `ConnectionProfilesContent.kt` nur nach konkreter Verantwortlichkeitsanalyse aufteilen; Dateigröße allein ist kein Grund.

**Abnahmekriterien**
- Keine zyklischen Abhängigkeiten.
- Keine visuellen oder funktionalen Regressionen.
- Theme- und Komponentenverhalten auf realer Hardware geprüft.
- CI grün.

### Phase 7.21 – WP-09: Lokalisierung, Assets und UX-Abnahme
**Zugeordnete Findings:** UI-001, UI-002, UI-003, UI-006, LOC-001, LOC-002, VAL-001.

**Umfang**
- Sichtbare Texte und deutsche/englische Locale-Kataloge vollständig abgleichen.
- Fehlende Locale-Keys und nicht lokalisierte sichtbare UI-Texte korrigieren.
- Monochrom-Icon-Silhouette und Android-Themed-Icon-Verhalten prüfen.
- Konfigurierbare Short-URL-Darstellung, Pagination und URL-Validierung auf Regressionen prüfen.
- Kritische UI-Flows als manuelle Gerätecheckliste definieren; keine allgemeinen UI-Instrumentationstests ergänzen.
- Drawer, Themes, Dialoge, große Schrift und TalkBack-Semantik manuell abnehmen.

**Abnahmekriterien**
- Relevante Locale-Key-Parität Deutsch/Englisch.
- Keine sichtbaren technischen Locale-Keys.
- Icon- und UI-Geräteabnahme dokumentiert.
- JVM-/CI-Regressionen grün.

### Phase 7.22 – WP-07: CI-Supply-Chain und Release-Nachvollziehbarkeit
**Zugeordnete Findings:** CI-701, CI-702, CI-703, CI-704, REL-702, REL-703.

**Umfang**
- GitHub Actions auf verifizierte vollständige Commit-SHAs pinnen und Upstream-Versionen dokumentieren.
- Testreport-Artefakte für App-, Domain- und Data-Module hochladen.
- Gradle Dependency Locking und Dependency Verification einführen.
- Branch-/Required-Check-Konfiguration und Release-SHA-Gate verifizieren, ohne PR-Pflicht einzuführen.
- Erwarteten öffentlichen Zertifikats-SHA-256-Fingerprint dokumentieren und beim Release-Artefakt vergleichen.
- Build-Note in Build-Protokoll/Artefakt-Metadaten übernehmen.

**Abnahmekriterien**
- Keine beweglichen Action-Tags.
- Reproduzierbare Dependency-Auflösung.
- Vollständige Testreports.
- CI-Erfolg für exakt denselben Commit-SHA wie das Release-Artefakt.
- Signatur, Package-ID und Zertifikats-Fingerprint geprüft.
- REL-701 unverändert.

### Phase 7.23 – Dokumentation und Scope-Konsolidierung
**Zugeordnete Findings:** DOC-001, DOC-002, DOC-003, DOC-004, DOC-701, ARC-008.

**Umfang**
- README, TECHNICAL-SPECIFICATION, ARCHITECTURE und Privacy-Unterlagen mit einer verbindlichen Feature-Scope-Matrix abgleichen.
- Analytics, QR-Code und Sharing als Future Scope führen, solange nicht implementiert.
- Build-Anleitungen und Testumfang korrigieren.
- Historische Phasenberichte als zeitgebundene Snapshots kennzeichnen.
- Aktuelle Release-Readiness-Checkliste mit Links auf Nachweise und offene Geräteprüfungen pflegen.

**Abnahmekriterien**
- Keine widersprüchlichen Feature-Versprechen.
- Historische Statusangaben sind als solche erkennbar.
- Jede offene Abnahme besitzt Status, Verantwortlichkeit und Nachweisreferenz.

### Phase 7.24 – Finales Release-Readiness-Audit
**Zugeordnete Findings:** REL-001, TEST-003, TEST-004; alle P0/P1-Release-Gates.

**Umfang**
- Alle Findings auf verifizierten Status, bewusst akzeptiertes Risiko oder klar ausgeschlossenen Scope prüfen.
- Finalen CI-Lauf für den exakten Release-Commit nachweisen.
- Manuellen DEBUG-Signing-Workflow separat prüfen; Signatur, Package-ID, Installation und Update dokumentieren.
- Release-APK über den separaten Release-Workflow erzeugen und SHA-256, Commit-SHA, VersionCode/VersionName, Signatur-Fingerprint und Run-ID dokumentieren.
- Privacy-/Data-Safety-Angaben anhand tatsächlicher Datenflüsse prüfen.
- Keine Veröffentlichung durchführen.

**Abnahmekriterien**
- Alle P0-Gates geschlossen oder mit ausdrücklicher, dokumentierter Risikoentscheidung akzeptiert.
- P1-Status vollständig und nachvollziehbar.
- CI und Release-Artefakt beziehen sich auf denselben Commit.
- Manuelle Geräte- und Signing-Nachweise vorhanden.
- Separater Release-Beschluss des Maintainers erforderlich.

## 4. Finding-Abgrenzungen – keine erneute Umsetzung

- ARC-001/ARCH-704: Phase 7.8 implementiert und CI-verifiziert.
- ARC-004: Phase 7.9 implementiert und CI-verifiziert.
- ARCH-701: Phase 7.10/7.11 strukturell umgesetzt; CI #586 erfolgreich. Manuelle Preview-Abnahme in Phase 7.14 vom Maintainer bestätigt.
- SEC-001/002: Korrekturen und JVM-/State-Holder-Tests vorhanden; verbleibende Geräteprüfung in Phase 7.15.
- SEC-003: Testbarkeit/Prüfpfade ergänzt; manuelle Keystore-Prüfung in Phase 7.15.
- API-001/002: Pagination in Phase 7.6 umgesetzt; nur verbleibende Grenzfalltests in Phase 7.18.
- SEC-704: profilbezogene Client-Invalidierung in Phase 7.6 umgesetzt; Race-Verifikation in Phase 7.12.
- UI-004: laut Audit-Finding behoben.
- REL-701: verbindliche Entscheidung, keine Änderung.
- TEST-001: Android-Instrumentationstests einschließlich Keystore-Tests und Emulator-Jobs bleiben ausgeschlossen. Keystore- und Credential-Prüfungen werden manuell auf realer Hardware abgenommen.
- TEST-005: Coverage ist optionale Verbesserung und kein Release-Blocker, solange keine konkrete Coverage-Strategie beschlossen ist.

## 5. Freigabestatus

Phase 7.12 (Request-/Profil-Race-Tests) und Phase 7.13 (Git-History-Secret-Scan) sind abgeschlossen und verifiziert. Phase 7.14 ist abgeschlossen (CI #596 erfolgreich; Geräteabnahme vom Maintainer bestätigt). Phase 7.15 ist durch Maintainer-Bestätigung manuell abgenommen. Phase 7.16 ist ausdrücklich freigegeben und in Umsetzung. Die Phasen 7.17 bis 7.24 sind **nur geplant und nicht freigegeben**. Vor jeder Phase werden Scope, betroffene Dateien, Risiken, Testplan und Abnahmekriterien nochmals konkretisiert. Es wird keine Phase automatisch durch eine vorherige Freigabe aktiviert.

**Nächster Schritt:** Maintainer-Freigabe für eine konkrete Phase abwarten.
