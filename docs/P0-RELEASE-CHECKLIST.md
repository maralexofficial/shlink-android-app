# LinkPilot – P0 Release-kritische Abnahmen

**Stand:** 2026-11-27  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Release-Status:** Nicht freigegeben

P0 gilt nur dann als abgeschlossen, wenn technische Änderungen, Regressionstests, CI und die für den gewählten Distributionsweg relevanten Release-Nachweise tatsächlich belegt sind. Ein Code-Commit allein schließt kein Finding.

| Nr. | P0-Arbeitspaket | Aktueller Status | Nachweis / verbleibende Arbeit |
| --- | --- | --- | --- |
| 1 | SEC-001 bis SEC-003 auf echtem Android-Gerät verifizieren | **Manueller Gerätetest vom Nutzer bestätigt** | Nutzer bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Dieser Fakt wird als durchgeführter Gerätetest berücksichtigt. Ein separates Testprotokoll mit Geräte-/Android-Version und konkreter Zuordnung der SEC-001 bis SEC-003 liegt im Repository nicht vor. |
| 2 | API-001 / STAB-003 Default-Domain-Pagination | **Implementiert – finaler CI-Nachweis ausstehend** | Serverseitiger Shlink-v3-Filter `domain=DEFAULT`, eine paginierte API-Anfrage pro UI-Seite. Regressionstest-Fixture wurde auf diese Semantik angepasst. |
| 3 | Profil- und Metadaten-Races | **Implementiert – finaler CI-Nachweis ausstehend** | Metadatenrequests werden abgebrochen und generation-/profilgebunden veröffentlicht. Profil-Saves reservieren den Busy-State synchron; Save/Delete/SetActive werden serialisiert; Refreshes sind generation-geschützt. Race-Regressionstests ergänzt. |
| 4 | Response-Mapping, Domain-Validierung und Fehlerbehandlung | **Implementiert – finaler CI-Nachweis ausstehend** | Pflichtfelder für Pagination/Short-URL/Visit-Summary werden strikt geparst; HTTP-Status bleibt maßgeblich und abweichender Problem-Details-Status wird separat erhalten; Ziel-URLs werden im Domain-Layer als absolute HTTP(S)-URLs validiert. Mapping- und Validierungs-Regressionstests ergänzt. |
| 5 | Kritische Instrumentierungs- und Regressionstests | **CI-Emulatorjob hinzugefügt; Lauf ausstehend** | JVM-Regressionstests sowie Android-Keystore-/DataStore- und Compose-Instrumentationstests sind vorhanden. Der CI-Workflow führt nun beide connectedDebugAndroidTest-Tasks auf einem API-35-Emulator aus. Erfolgreicher CI-Nachweis steht aus. Der manuelle Smartphone-Test des Nutzers bleibt zusätzlich bestätigt. |
| 6 | Release-APK und Signing | **Workflow eingerichtet – manueller Release-Build ausstehend** | DEBUG und Release verwenden denselben LinkPilot-Keystore und dieselben vier `LINKPILOT_*` Repository-Secrets. Manueller `Manual Release APK`-Workflow baut `assembleRelease`, prüft APK-Signatur und Paket-ID, erstellt SHA-256 und lädt APK plus Prüfsumme als Artefakt hoch. Erfolgreicher Lauf und Artefaktprüfung stehen aus. Kein automatischer Publish. |
| 7 | Privacy / Data Safety / Play Store | **Google-Play-Abnahme entfällt; technische Datenschutzdokumentation bleibt** | LinkPilot soll außerhalb von Google Play über GitHub, F-Droid oder andere Wege verteilt werden. Play-Console-Listing und Play-Data-Safety-Formular sind deshalb kein P0-Release-Gate. Die technische Datenfluss- und Sicherheitsdokumentation bleibt als interne Produkt-/Datenschutzgrundlage erhalten; rechtliche Betreiberpflichten sind davon getrennt zu bewerten. |

## CI-Historie und aktuelle Verifikation

- Run #215: erfolgreich auf Commit `59b7ea5` (vor API-001-Korrektur).
- Run #216: fehlgeschlagen auf `099a59f`; der alte ViewModel-Test erwartete noch den früheren clientseitigen Filter.
- Die anschließenden Commits wurden jeweils direkt auf `main` vorgenommen. Der letzte zuvor geprüfte CI-Lauf #239 bezog sich auf einen Zwischenstand; die nachfolgenden Signing-Änderungen benötigen ebenfalls einen finalen CI-Lauf auf dem aktuellen `main`.

## Geräteprüfung – Nutzerbestätigung

Der Nutzer hat bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Diese Information wird als vorhandener manueller Gerätetest übernommen; eine erneute allgemeine Geräteprüfung wird nicht als Voraussetzung angesetzt.

Für eine revisionssichere Zuordnung der SEC-001 bis SEC-003 kann optional noch ein kurzes Testprotokoll mit Gerät, Android-Version, getesteter App-Version und den konkret geprüften Sicherheitsfällen ergänzt werden. Automatisierte Instrumentation bleibt davon getrennt.

## Release-Signing

DEBUG-APK und Release-APK verwenden denselben Keystore. Beide Workflows beziehen ihn aus:
- `LINKPILOT_KEYSTORE_BASE64`
- `LINKPILOT_KEYSTORE_PASSWORD`
- `LINKPILOT_KEY_ALIAS`
- `LINKPILOT_KEY_PASSWORD`

Es werden keine separaten `LINKPILOT_RELEASE_*` Secrets benötigt.

## Release-Gate

LinkPilot bleibt **nicht release-freigegeben**, bis der aktuelle CI-Stand grün ist und ein signiertes, installierbares Release-APK-Artefakt erfolgreich gebaut, heruntergeladen und geprüft wurde. Ein Google-Play-Data-Safety-Formular und Play-Store-Listing sind nicht Teil des geplanten Release-Gates. Die technische Datenschutzdokumentation bleibt erhalten; sie ist kein eigenständiges Play-Store-Gate. Der bereits durch den Nutzer bestätigte manuelle Gerätetest wird als erledigt berücksichtigt.


## P0.5 – Automatisierte Instrumentation

Der Android-CI-Workflow enthält jetzt einen separaten Emulatorjob (API 35, x86_64), der `:core:data:connectedDebugAndroidTest` und `:app:connectedDebugAndroidTest` ausführt. Damit werden Android Keystore, DataStore und Compose-Startverhalten in CI geprüft. Dieser Job muss auf dem aktuellen `main` erfolgreich sein.

## P0.6 – Release-Workflow

Der Release-Workflow `.github/workflows/release-apk.yml` verwendet denselben Keystore und dieselben vier `LINKPILOT_*` Repository-Secrets wie der DEBUG-Workflow. Er baut ausschließlich `assembleRelease`, prüft die APK-Signatur und Paket-ID, erstellt eine SHA-256-Prüfsumme und stellt APK plus Prüfsumme als GitHub Actions Artefakt bereit. Der separate DEBUG-Workflow bleibt unverändert bestehen. Ein manueller Workflow-Dispatch ist erforderlich, um das signierte Release APK zu erzeugen.

