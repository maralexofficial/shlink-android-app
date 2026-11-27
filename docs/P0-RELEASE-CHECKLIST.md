# LinkPilot – P0 Release-kritische Abnahmen

**Stand:** 2026-11-27  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Release-Status:** Nicht freigegeben

P0 gilt nur dann als abgeschlossen, wenn technische Änderungen, Regressionstests, CI und Release-Nachweise tatsächlich belegt sind. Ein Code-Commit allein schließt kein Finding.

| Nr. | P0-Arbeitspaket | Aktueller Status | Nachweis / verbleibende Arbeit |
| --- | --- | --- | --- |
| 1 | SEC-001 bis SEC-003 auf echtem Android-Gerät verifizieren | **Manueller Gerätetest vom Nutzer bestätigt** | Nutzer bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Dieser Fakt wird als durchgeführter Gerätetest berücksichtigt. Ein separates Testprotokoll mit Geräte-/Android-Version und konkreter Zuordnung der SEC-001 bis SEC-003 liegt im Repository nicht vor. |
| 2 | API-001 / STAB-003 Default-Domain-Pagination | **Implementiert – finaler CI-Nachweis ausstehend** | Serverseitiger Shlink-v3-Filter `domain=DEFAULT`, eine paginierte API-Anfrage pro UI-Seite. Regressionstest-Fixture wurde auf diese Semantik angepasst. |
| 3 | Profil- und Metadaten-Races | **Implementiert – finaler CI-Nachweis ausstehend** | Metadatenrequests werden abgebrochen und generation-/profilgebunden veröffentlicht. Profil-Saves reservieren den Busy-State synchron; Save/Delete/SetActive werden serialisiert; Refreshes sind generation-geschützt. Race-Regressionstests ergänzt. |
| 4 | Response-Mapping, Domain-Validierung und Fehlerbehandlung | **Implementiert – finaler CI-Nachweis ausstehend** | Pflichtfelder für Pagination/Short-URL/Visit-Summary werden strikt geparst; HTTP-Status bleibt maßgeblich und abweichender Problem-Details-Status wird separat erhalten; Ziel-URLs werden im Domain-Layer als absolute HTTP(S)-URLs validiert. Mapping- und Validierungs-Regressionstests ergänzt. |
| 5 | Kritische Instrumentierungs- und Regressionstests | **Regressionstests ergänzt; CI-/Instrumentierungsnachweis ausstehend** | JVM-Regressionstests und Android-Keystore-/DataStore-Instrumentationstests sind vorhanden. Der vom Nutzer bestätigte manuelle Gerätetest ist berücksichtigt; ein archivierter Lauf der automatisierten Instrumentationstests liegt nicht vor. |
| 6 | Release-Build, AAB und Signing | **Pipeline vorbereitet – erfolgreicher AAB-Lauf offen** | DEBUG und Release verwenden denselben LinkPilot-Keystore und dieselben vier `LINKPILOT_DEBUG_*` GitHub Secrets. Manueller `Manual Release AAB`-Workflow erstellt, AAB-Signaturprüfung integriert. Erfolgreicher Workflow-Lauf und Artefaktprüfung stehen aus. Kein Store-Upload. |
| 7 | Privacy, Data Safety und Play Store | **Technische Inventur erstellt – Betreiberfreigabe offen** | `PRIVACY-DATA-SAFETY.md` enthält belegte Datenflüsse und offene Play-Console-/Datenschutzpunkte. Abhängigkeiten, Laufzeit-Datenflüsse, Datenschutzrichtlinie und Data-Safety-Angaben müssen bestätigt werden. |

## CI-Historie und aktuelle Verifikation

- Run #215: erfolgreich auf Commit `59b7ea5` (vor API-001-Korrektur).
- Run #216: fehlgeschlagen auf `099a59f`; der alte ViewModel-Test erwartete noch den früheren clientseitigen Filter.
- Die anschließenden Commits wurden jeweils direkt auf `main` vorgenommen. Der letzte zuvor geprüfte CI-Lauf #239 bezog sich auf einen Zwischenstand; die nachfolgenden Signing-Änderungen benötigen ebenfalls einen finalen CI-Lauf auf dem aktuellen `main`.

## Geräteprüfung – Nutzerbestätigung

Der Nutzer hat bestätigt, dass die App bereits auf einem realen Android-Handy getestet wurde. Diese Information wird als vorhandener manueller Gerätetest übernommen; eine erneute allgemeine Geräteprüfung wird nicht als Voraussetzung angesetzt.

Für eine revisionssichere Zuordnung der SEC-001 bis SEC-003 kann optional noch ein kurzes Testprotokoll mit Gerät, Android-Version, getesteter App-Version und den konkret geprüften Sicherheitsfällen ergänzt werden. Automatisierte Instrumentation bleibt davon getrennt.

## Release-Signing

DEBUG-APK und Release-AAB verwenden denselben Keystore. Beide Workflows beziehen ihn aus:
- `LINKPILOT_DEBUG_KEYSTORE_BASE64`
- `LINKPILOT_DEBUG_KEYSTORE_PASSWORD`
- `LINKPILOT_DEBUG_KEY_ALIAS`
- `LINKPILOT_DEBUG_KEY_PASSWORD`

Es werden keine separaten `LINKPILOT_RELEASE_*` Secrets benötigt.

## Release-Gate

LinkPilot bleibt **nicht release-freigegeben**, bis der aktuelle CI-Stand grün ist, ein signierter Release-AAB-Lauf erfolgreich nachgewiesen wurde und Punkt 7 fachlich bestätigt ist. Der bereits durch den Nutzer bestätigte manuelle Gerätetest wird als erledigt berücksichtigt. Kein automatischer Store-Upload.
