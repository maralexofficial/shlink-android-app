# LinkPilot – P0 Release-kritische Abnahmen

**Stand:** 2026-11-27  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Release-Status:** Nicht freigegeben

P0 gilt nur dann als abgeschlossen, wenn technische Änderungen, Regressionstests, CI und die für den gewählten Distributionsweg relevanten Release-Nachweise tatsächlich belegt sind. Ein Code-Commit allein schließt kein Finding.

| Nr. | P0-Arbeitspaket | Aktueller Status | Nachweis / verbleibende Arbeit |
| --- | --- | --- | --- |
| 1 | SEC-001 bis SEC-003 auf echtem Android-Gerät verifizieren | **Manueller Gerätetest vom Nutzer bestätigt** | Nutzer bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Dieser Fakt wird als durchgeführter Gerätetest berücksichtigt. Ein separates Testprotokoll mit Geräte-/Android-Version und konkreter Zuordnung der SEC-001 bis SEC-003 liegt im Repository nicht vor. Die allgemeine Gerätebestätigung ersetzt nicht die gezielte Credential-/Keystore-Abnahme aus Phase 7.15. |
| 2 | API-001 / STAB-003 Default-Domain-Pagination | **Implementiert – finaler CI-Nachweis ausstehend** | Serverseitiger Shlink-v3-Filter `domain=DEFAULT`, eine paginierte API-Anfrage pro UI-Seite. Regressionstest-Fixture wurde auf diese Semantik angepasst. |
| 3 | Profil- und Metadaten-Races | **Implementiert – finaler CI-Nachweis ausstehend** | Metadatenrequests werden abgebrochen und generation-/profilgebunden veröffentlicht. Profil-Saves reservieren den Busy-State synchron; Save/Delete/SetActive werden serialisiert; Refreshes sind generation-geschützt. Race-Regressionstests ergänzt. |
| 4 | Response-Mapping, Domain-Validierung und Fehlerbehandlung | **Implementiert – finaler CI-Nachweis ausstehend** | Pflichtfelder für Pagination/Short-URL/Visit-Summary werden strikt geparst; HTTP-Status bleibt maßgeblich und abweichender Problem-Details-Status wird separat erhalten; Ziel-URLs werden im Domain-Layer als absolute HTTP(S)-URLs validiert. Mapping- und Validierungs-Regressionstests ergänzt. |
| 5 | JVM-Regressionstests und manuelle Android-Geräteprüfung | **Automatisierte Instrumentation bewusst ausgeschlossen; manueller Gerätetest bestätigt** | CI führt JVM-Unit- und Regressionstests aus. Es gibt keine Android-Instrumentationstests und keinen Emulatorjob. Die Android-App wird manuell über die signierte DEBUG-APK auf dem realen Smartphone installiert und geprüft. Der Nutzer hat bestätigt, dass dieser Gerätetest bereits durchgeführt wurde. Weitere manuelle Prüfungen erfolgen bei Bedarf über neue DEBUG-Artefakte.
| 6 | Release-APK und Signing | **Workflow eingerichtet – manueller Release-Build ausstehend** | DEBUG und Release verwenden denselben LinkPilot-Keystore und dieselben vier `LINKPILOT_*` Repository-Secrets. Manueller `Manual Release APK`-Workflow baut `assembleRelease`, prüft APK-Signatur und Paket-ID, erstellt SHA-256 und lädt APK plus Prüfsumme als Artefakt hoch. Erfolgreicher Lauf und Artefaktprüfung stehen aus. Kein automatischer Publish. |
| 7 | Privacy / Data Safety / Play Store | **Google-Play-Abnahme entfällt; technische Datenschutzdokumentation bleibt** | LinkPilot soll außerhalb von Google Play über GitHub, F-Droid oder andere Wege verteilt werden. Play-Console-Listing und Play-Data-Safety-Formular sind deshalb kein P0-Release-Gate. Die technische Datenfluss- und Sicherheitsdokumentation bleibt als interne Produkt-/Datenschutzgrundlage erhalten; rechtliche Betreiberpflichten sind davon getrennt zu bewerten. |

## CI-Historie und aktuelle Verifikation

- Run #215: erfolgreich auf Commit `59b7ea5` (vor API-001-Korrektur).
- Run #216: fehlgeschlagen auf `099a59f`; der alte ViewModel-Test erwartete noch den früheren clientseitigen Filter.
- Die anschließenden Commits wurden jeweils direkt auf `main` vorgenommen. Der letzte zuvor geprüfte CI-Lauf #239 bezog sich auf einen Zwischenstand; die nachfolgenden Signing-Änderungen benötigen ebenfalls einen finalen CI-Lauf auf dem aktuellen `main`.

## Geräteprüfung – Nutzerbestätigung

Der Nutzer hat bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Diese Information wird als vorhandener manueller Gerätetest übernommen; eine erneute allgemeine Geräteprüfung wird nicht als Voraussetzung angesetzt.

Für eine revisionssichere Zuordnung der SEC-001 bis SEC-003 kann optional noch ein kurzes Testprotokoll mit Gerät, Android-Version, getesteter App-Version und den konkret geprüften Sicherheitsfällen ergänzt werden. Android-Instrumentationstests werden bewusst nicht eingesetzt; die Geräteprüfung erfolgt manuell mit der DEBUG-APK.

## Release-Signing

DEBUG-APK und Release-APK verwenden denselben Keystore. Beide Workflows beziehen ihn aus:
- `LINKPILOT_KEYSTORE_BASE64`
- `LINKPILOT_KEYSTORE_PASSWORD`
- `LINKPILOT_KEY_ALIAS`
- `LINKPILOT_KEY_PASSWORD`

Es werden keine separaten `LINKPILOT_RELEASE_*` Secrets benötigt.

## Release-Gate

LinkPilot bleibt **nicht release-freigegeben**, bis der aktuelle CI-Stand grün ist und ein signiertes, installierbares Release-APK-Artefakt erfolgreich gebaut, heruntergeladen und geprüft wurde. Ein Google-Play-Data-Safety-Formular und Play-Store-Listing sind nicht Teil des geplanten Release-Gates. Die technische Datenschutzdokumentation bleibt erhalten; sie ist kein eigenständiges Play-Store-Gate. Der bereits durch den Nutzer bestätigte manuelle Gerätetest wird als erledigt berücksichtigt.


## P0.5 – JVM-Regressionstests und manuelle Geräteprüfung

Android-Instrumentationstests und Emulatorläufe sind ausdrücklich nicht Bestandteil der LinkPilot-Teststrategie. CI führt weiterhin JVM-Unit- und Regressionstests sowie Lint und DEBUG-/Release-APK-Assembly aus. Die Prüfung auf echter Android-Hardware erfolgt manuell durch den Nutzer: DEBUG-APK aus dem separaten GitHub Actions Workflow herunterladen, installieren und die relevanten App-Flows auf dem Smartphone prüfen. Der Nutzer hat bestätigt, dass die App bereits auf einem realen Gerät getestet wurde.

## P0.6 – Release-Workflow

Der Release-Workflow `.github/workflows/release-apk.yml` verwendet denselben Keystore und dieselben vier `LINKPILOT_*` Repository-Secrets wie der DEBUG-Workflow. Er baut ausschließlich `assembleRelease`, prüft die APK-Signatur und Paket-ID, erstellt eine SHA-256-Prüfsumme und stellt APK plus Prüfsumme als GitHub Actions Artefakt bereit. Der separate DEBUG-Workflow bleibt unverändert bestehen. Ein manueller Workflow-Dispatch ist erforderlich, um das signierte Release APK zu erzeugen.



## Phase 7.5 – Konsolidierter Release-1.0.0-Maßnahmenplan

Zentrale Planungsquelle: [RELEASE-1.0.0-REMEDIATION-PLAN.md](RELEASE-1.0.0-REMEDIATION-PLAN.md).

**Aktueller CI-Nachweis:** Android CI #508 erfolgreich auf Commit `ac2d9523f26d30ace934d3d658112cf3464c7c95` (JVM-Tests, Lint, DEBUG-/Release-Assembly). Dieser Lauf ist kein signierter Release-Artefaktnachweis.

**Weiterhin offen:**
- erfolgreicher manueller Release-APK-Lauf auf dem finalen Release-Commit,
- Zertifikats-Fingerprint-Prüfung gegen die erwartete öffentliche Zertifikatsidentität,
- Download und SHA-256-Prüfung des finalen APK-Artefakts,
- manuelle Installations-/Upgrade-Verifikation des finalen Release-Artefakts,
- Nachweis der P0-Security-/Credential-/API-Maßnahmen; **Git-History-Secret-Scan abgeschlossen** (Gitleaks 8.24.2, vollständige Historie/all refs, 0 Treffer; [Phase-7.13-Nachweis](PHASE-7.13-SECRET-SCAN.md)),
- finaler Abgleich der Nutzer-/Privacy-Dokumentation und 1.0.0-Scope-Matrix.

**Unverändert:** gemeinsamer DEBUG-/Release-Keystore gemäß REL-701. Keine PR-Pflicht, keine Emulator-/Instrumentationstests, kein AAB-/Store-Upload im aktuellen Distributionsweg.

Die Release-Freigabe bleibt ausdrücklich **nicht erteilt**.


## Phase 7.14 – Preview-Privacy / SEC-703

- Nur HTTP(S)-Origin-Root-URLs ohne Userinfo, Query, Fragment oder Pfad dürfen Preview-Snapshots dauerhaft speichern.
- Redirect-Ziel wird vor Persistierung erneut geprüft; nicht-cachefähige finale URLs erzeugen keinen Snapshot.
- Policy-Versionmarker löscht alte Preview-Snapshots beim ersten Zugriff nach dem Update.
- Bestehende 7-Tage-TTL, 40-MiB-Grenze und Profil-Löschung bleiben erhalten.
- JVM-Regeltest für Pfad-Tokens ergänzt; finaler CI-Nachweis und manuelle Geräteabnahme stehen aus.
- Protokoll: [Phase 7.14 – Preview-Privacy](PHASE-7.14-PREVIEW-PRIVACY.md).


## Phase 7.14 – Abschluss

- Android CI #596 auf Commit `b0c25b0e18969ab41f6fb052187704ba0aac87b8`: erfolgreich.
- Manuelle Geräteabnahme: vom Maintainer am 2026-12-01 bestätigt.
- Detailbericht: [Phase 7.14 – Preview-Privacy](PHASE-7.14-PREVIEW-PRIVACY.md).
