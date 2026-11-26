# LinkPilot – Repository- und App-Audit

**Audit-Basis:** `main`  
**Baseline-Commit:** `79c61e8654866f781993b30ab807aced6b2fc298`  
**Stand:** 2026-11-26  
**Status:** Phase 0 und Phase 1 abgeschlossen; Phase 2 implementiert mit Geräteverifikation ausstehend; Phase 3 und Phase 4 dokumentiert, Umsetzung ausstehend  
**Änderungsregel:** Auditphasen sind zunächst read-only. Produktivcode wird erst nach separater Freigabe geändert.

## Ziel und Vorgehen

Dieses Audit bewertet Repository, Android-App, Architektur, Sicherheit, API-Verhalten, UI/UX, Stabilität, Tests, CI und Release-Bereitschaft. Feststellungen werden nur mit nachvollziehbarem Codebezug aufgenommen. Jede Feststellung erhält eine ID, Priorität, betroffene Datei, Risiko, Behebungsplan und Verifikation.

## Phasenstatus

| Phase | Thema | Status | Ergebnis |
| --- | --- | --- | --- |
| 0 | Baseline & Repository-Inventur | Abgeschlossen | Projektstruktur, Toolchain, Module, Tests, CI und Dokumente erfasst |
| 1 | Architektur & Codequalität | Abgeschlossen | 8 Findings ARC-001 bis ARC-008 |
| 2 | Security Audit | Korrekturen implementiert; Gerätetests ausstehend | SEC-001 bis SEC-003 adressiert; Unit-CI und echte Android-Keystore-Instrumentierung getrennt ausweisen |
| 3 | Shlink API & Datenintegrität | Audit dokumentiert; Umsetzung ausstehend | API-001 bis API-006, Behebungs- und Testplan festgehalten |
| 4 | UI/UX & Design | Audit dokumentiert; Umsetzung ausstehend | UI-001 bis UI-004 mit Behebungs- und Testplänen festgehalten |
| 5 | Stabilität & Performance | Offen | Concurrency, Lifecycle, Speicher, Netzwerk, Caching |
| 6 | Tests & CI/CD | Offen | Testabdeckung, CI-Gates, Instrumentation und Dependency Checks |
| 7 | Dokumentation & Release Readiness | Offen | Dokumentationsabgleich, Signing, Versionierung, Store-Bereitschaft |
| 8 | Abschluss & Maßnahmenplan | Offen | Priorisierung, Restrisiken, Abschlussentscheidung |

## Phase 0 – Baseline

- Repository: `maralexofficial/shlink-android-app`, Standardbranch `main`.
- Aktueller Baseline-Commit: `79c61e8654866f781993b30ab807aced6b2fc298`.
- 4 Gradle-Module: `:app`, `:core:domain`, `:core:data`, `:core:designsystem`.
- Kotlin, Jetpack Compose, Material 3; minSdk 26, targetSdk 36.
- CI führt Unit-Tests, Android Lint und `assembleDebug` aus; Emulator-/Instrumentationstests sind nicht Teil dieses CI-Jobs.
- Vorhandene Dokumentation umfasst Architektur, technische Spezifikation, EP-Baselines/-Pläne, API-Vertrag, ADRs und Build-Anleitungen.

## Phase 1 – Architektur & Codequalität

Die Architektur ist grundsätzlich tragfähig: Domain-Modelle und Repository-Ports sind getrennt, Data implementiert die Ports, ViewModels publizieren StateFlow und die HTTP-/Persistenzschicht ist vom UI-Code überwiegend getrennt. Ein Architektur-Rewrite ist nicht angezeigt.

Die Findings ARC-001 bis ARC-008 sind in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md) beschrieben. Die geplante Reihenfolge und Abhängigkeiten stehen in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md).

## Phase 2 – Security Audit (Zwischenstand)

### Positive Kontrollen

- `AndroidManifest.xml`: `android:allowBackup="false"` und `android:usesCleartextTraffic="false"`.
- Profilvalidierung verlangt HTTPS und weist URL-Userinfo, Query und Fragment zurück.
- API-Keys werden getrennt von Profilmetadaten gespeichert und über AES/GCM/NoPadding mit Android Keystore geschützt; die Profil-ID wird als GCM-AAD gebunden.
- Shlink-HTTP-Clients deaktivieren HTTP- und HTTPS-Redirect-Following.
- Der Health-Check sendet den API-Key nicht; der authentifizierte API-Aufruf sendet ihn über `X-Api-Key`.
- Vorschau-WebView: Safe Browsing aktiv, Datei-/Content-Zugriff deaktiviert, Mixed Content verboten und keine JavaScript-Bridge zur nativen App dokumentiert/im geprüften Code vorhanden.

### Umsetzungsstatus SEC-001 bis SEC-003

- SEC-001: Payload-Längenprüfung und AES-GCM-Entschlüsselung liegen jetzt vollständig in einer kontrollierten Fehlerbehandlung. Ungültige Base64-Daten, fehlende/zu kurze Payloads, AAD-Abweichungen und Authentifizierungsfehler werden als `CredentialUnavailableException` gemeldet.
- SEC-002: Der API-Key-Eingabewert liegt in einem dedizierten Compose-State-Holder und wird beim Abbrechen sowie nach erfolgreichem Speichern über eine zentrale Close-Funktion sofort geleert. Das Leeren ist durch Unit-Tests für den State-Holder abgesichert.
- SEC-003: Der Credential-Vault ist über ein internes Interface testbar. Android-Instrumentationstests für AES-GCM-Roundtrip, beschädigte Payload, falsche Profilbindung und Repository-Speichern/Lesen/Löschen wurden ergänzt. Diese Tests benötigen ein echtes Android-Runtime-/Keystore-Umfeld und werden nicht durch den bestehenden JVM-CI-Job ausgeführt.

### Verbleibende Prüfungen

- Android-Instrumentationstests auf einem echten Gerät ausführen und Ergebnis dokumentieren.
- Compose-Editor Cancel-/Save-Flows manuell auf Gerät prüfen.
- Security-Prüfung der übrigen Angriffsflächen (Dependencies, Release-Konfiguration, Logs/diagnostics und vollständiger Secret-Fluss) fortsetzen.

### Vorläufige Findings

- SEC-001: Fehlerhafte Credential-Payload kann ungefangene Ausnahme auslösen.
- SEC-002: API-Key-Eingabe kann nach Abbruch/erfolgreichem Schließen eines neu angelegten Profils im Compose-State verbleiben.
- SEC-003: Keystore-/Credential-Lifecycle besitzt keine erkennbare dedizierte automatisierte Testabdeckung in den geprüften Data-Unit-Tests.

Die Implementierung der drei initialen Findings ist erfolgt. Die Verifikation ist teilweise ausstehend; insbesondere sind Android-Instrumentation und Gerätetest noch nicht ausgeführt. Dies ist keine externe Penetrationstest- oder Release-Security-Freigabe.

## Bewertungsmaßstab

- **Kritisch:** unmittelbare, schwerwiegende Kompromittierung oder Datenverlust.
- **Hoch:** erhebliche Sicherheits-/Integritäts-/Architekturgefährdung oder weitreichender Funktionsausfall.
- **Mittel:** relevantes Risiko mit begrenztem Scope oder reproduzierbarer Fehlerklasse.
- **Niedrig:** begrenzte Auswirkungen, Wartbarkeit oder Konsistenz.

## Änderungs- und Abschlussregeln

1. Audit-Findings werden nicht stillschweigend als behoben markiert.
2. Implementierung benötigt eine explizite Freigabe der jeweiligen Umsetzungsphase.
3. Änderungen erfolgen direkt auf `main`; keine Branches und keine Pull Requests.
4. Jede Korrektur erhält Regressionstests und eine dokumentierte Verifikation.
5. CI gilt erst nach erfolgreichem Lauf als bestanden.
6. Ein Finding wird erst geschlossen, wenn Codeänderung, Tests und Review nachvollziehbar sind.


## Phase 3 – Shlink API & Datenintegrität (Audit abgeschlossen)

**Status:** Findings dokumentiert; keine Produktivcodeänderungen in dieser Phase.

Die Prüfung umfasste den Shlink-v3-Vertrag in `docs/EP4-API-CONTRACT.md`, die Retrofit-Implementierung, Domain-Use-Cases, ViewModel-Verarbeitung und vorhandene MockWebServer-Tests.

### Positive Kontrollen

- API-Key wird über `X-Api-Key` übertragen; `Accept: application/json` wird gesetzt.
- HTTP- und HTTPS-Redirects sind deaktiviert.
- Create, Update und Delete verwenden die vorgesehenen v3-Endpunkte.
- `customSlug` und `domain` werden nicht als PATCH-Felder gesendet.
- Schreiboperationen werden im ViewModel serialisiert; automatische Wiederholung nicht-idempotenter Mutationen ist nicht implementiert.
- Problem-Details werden grundsätzlich ausgewertet und API-Key-Inhalte in den relevanten Fehlerfeldern redigiert.

### Findings API-001 bis API-006

- **API-001 (Hoch):** Default-Domain-Pagination lädt alle API-Seiten ohne Domain-Parameter und filtert anschließend lokal. Das erzeugt potenziell viele Requests und hohen Speicherbedarf; zudem ist die lokale Seite von einem vollständigen, während des Abrufs stabilen Datenbestand abhängig.
- **API-002 (Mittel):** `getTags()` liest nur `tags.data` und wertet keine Pagination aus. Bei mehrseitigen Tag-Daten können Tags fehlen.
- **API-003 (Mittel):** Das Response-Mapping verwendet optionale JSON-Zugriffe mit Defaultwerten. Fehlende oder falsch typisierte Werte können als scheinbar gültige Null-/False-/Zero-Werte erscheinen.
- **API-004 (Mittel):** Domain-Use-Cases prüfen fachliche Create-/Update-Eingaben nur begrenzt. UI-Validierung ersetzt keine Domain-Validierung.
- **API-005 (Mittel):** Problem-Details werden nicht vollständig gegen das standardisierte Fehlerobjekt validiert; insbesondere wird dessen `status`-Feld nicht als Konsistenzprüfung verwendet und unerwartete Fehlerantworten bleiben teilweise unstrukturiert.
- **API-006 (Niedrig):** Vorhandene Vertragstests decken Standardfälle ab; mehrseitige Tags, partielle/fehlerhafte JSON-Antworten und komplexe Filterkombinationen benötigen zusätzliche Regressionstests.

Die vollständigen Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md). Die Reihenfolge ist in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md) festgehalten; die erforderlichen Regressionstests in [AUDIT-TEST-MATRIX.md](AUDIT-TEST-MATRIX.md).


## Phase 4 – UI/UX & Design (Audit dokumentiert)

**Status:** Findings UI-001 bis UI-004 dokumentiert; keine Produktivcodeänderungen in Phase 4. Die Umsetzung benötigt eine separate Freigabe.

Die Prüfung umfasste das Compose-Designsystem, Navigation, Dashboard, Short-URL-, Domain-, Tag-, Profil- und Einstellungsoberflächen, Dialoge, First-Run-Setup, Manifest-/Launcher-Ressourcen sowie vorhandene UI-Tests und EP6/EP7-Dokumentation.

### Positive Kontrollen

- Das Designsystem verwendet eine konsistente Navy-/Türkis-Dark-Palette und zentrale Komponenten für Secondary-/Destructive-Aktionen und Status-Banner.
- Adaptive Grids und responsive Anordnungen sind in mehreren Übersichts-Screens vorhanden.
- Lange Dialoginhalte sind scrollbar und in ihrer Höhe begrenzt.
- Der Short-URL-Erstellungsdialog ist als dreistufiger Ablauf umgesetzt.
- Die Navigation besitzt eine eigene Back-Stack-Implementierung mit Unit-Tests.

### Findings UI-001 bis UI-004

- **UI-001 (Mittel):** Sichtbare UI-Texte sind über mehrere Compose-Screens hartcodiert, obwohl deutsche und englische String-Ressourcen existieren.
- **UI-002 (Mittel):** Adaptive-Icon-Foreground und Monochrom-Ressource verwenden identische Bilddaten (gleicher Git-Blob-SHA); eine eigenständige Themed-Icon-Silhouette ist nicht nachgewiesen.
- **UI-003 (Mittel):** Die vorhandenen UI-Tests decken nur einzelne Zustände ab. Dialog-, Formular-, Fehler-, Filter- und Accessibility-Flows sind nicht ausreichend automatisiert.
- **UI-004 (Niedrig):** LinkPilotTheme nimmt darkTheme entgegen, ignoriert den Parameter aber und verwendet immer das Dark-Scheme.

Die vollständigen Befunde, Risiken, Behebungspläne und Akzeptanzkriterien stehen in [AUDIT-FINDINGS.md](AUDIT-FINDINGS.md). Reihenfolge und Abhängigkeiten stehen in [AUDIT-ROADMAP.md](AUDIT-ROADMAP.md); die Testfälle in [AUDIT-TEST-MATRIX.md](AUDIT-TEST-MATRIX.md).

### Abgrenzung und offene Verifikation

- Kontrast, Touch-Target-Größen, TalkBack-Semantik, große Schrift, Landscape und Tablet-Verhalten benötigen gezielte Accessibility-/Geräteprüfungen; aus der Codeprüfung allein wird keine vollständige Accessibility-Konformität abgeleitet.
- Die Prüfung des Manifest-/Ressourcenbestands ergab keine eigenständige Splashscreen-Implementierung; das ist als Verifikationspunkt, nicht als bestätigter Fehler, für die Release-Readiness zu behandeln.
- Tastatur-/IME-Verhalten, Icon-Maskierung und Themed-Icon-Darstellung müssen auf realen Android-Versionen und Geräten abgenommen werden.
