# LinkPilot – P0 Release-kritische Abnahmen

**Stand:** 2026-11-27  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Release-Status:** Nicht freigegeben

P0 gilt nur dann als abgeschlossen, wenn technische Änderungen, Regressionstests, CI, Geräteprüfungen und Release-Nachweise tatsächlich belegt sind. Ein Code-Commit allein schließt kein Finding.

| Nr. | P0-Arbeitspaket | Aktueller Status | Nachweis / verbleibende Arbeit |
| --- | --- | --- | --- |
| 1 | SEC-001 bis SEC-003 auf echtem Android-Gerät verifizieren | **Offen – Gerät erforderlich** | Instrumentationstests vorhanden. Auf realem Gerät `./gradlew :core:data:connectedDebugAndroidTest` ausführen und Modell, Android-Version, Ergebnis dokumentieren. CI-JVM-Tests ersetzen diese Prüfung nicht. |
| 2 | API-001 / STAB-003 Default-Domain-Pagination | **Implementiert – CI-Nachweis ausstehend** | Serverseitiger Shlink-v3-Filter `domain=DEFAULT`, eine paginierte API-Anfrage pro UI-Seite. Regressionstest-Fixture wurde auf diese Semantik angepasst. |
| 3 | Profil- und Metadaten-Races | **Teilweise implementiert – CI/Testnachweis ausstehend** | Metadatenrequests werden abgebrochen und generation-/profilgebunden veröffentlicht. Profil-Saves reservieren den Busy-State synchron; Refreshes sind generation-geschützt. Zusätzliche Race-Tests und vollständige Serialisierung von Save/Delete/SetActive/Test bleiben zu prüfen. |
| 4 | Response-Mapping, Domain-Validierung und Fehlerbehandlung | **Teilweise implementiert – CI/Testnachweis ausstehend** | Pflichtfelder für Pagination/Short-URL/Visit-Summary werden strikt geparst; HTTP-Status bleibt maßgeblich und abweichender Problem-Details-Status wird separat erhalten; Ziel-URLs werden im Domain-Layer als absolute HTTP(S)-URLs validiert. API-Contract-Edge-Cases weiter ergänzen. |
| 5 | Kritische Instrumentierungs- und Regressionstests | **Teilweise implementiert – Ausführung ausstehend** | Keystore-/DataStore-Instrumentationstests und JVM-Regressionstests vorhanden bzw. ergänzt. Echter Geräte-/Emulatorlauf ist noch nicht nachgewiesen. |
| 6 | Release-Build, AAB und Signing | **Pipeline vorbereitet – signierter Build offen** | Separater manueller `Manual Release AAB`-Workflow und getrennte Release-Secrets definiert. Secrets konfigurieren, Workflow erfolgreich ausführen, AAB-Signatur prüfen und Geräte-Upgrade-Test durchführen. Kein Store-Upload. |
| 7 | Privacy, Data Safety und Play Store | **Technische Inventur erstellt – Betreiberfreigabe offen** | `PRIVACY-DATA-SAFETY.md` enthält belegte Datenflüsse und offene Play-Console-/Datenschutzpunkte. Abhängigkeiten, Laufzeit-Datenflüsse, Datenschutzrichtlinie und Data-Safety-Angaben müssen bestätigt werden. |

## CI-Historie und aktuelle Verifikation

- Run #215: erfolgreich auf Commit `59b7ea5` (vor API-001-Korrektur).
- Run #216: fehlgeschlagen auf `099a59f`; der alte ViewModel-Test erwartete noch den früheren clientseitigen Filter.
- Nachfolgende Push-Runs wurden durch weitere direkte Commits auf `main` abgebrochen. Ein finaler CI-Lauf auf dem konsolidierten P0-Stand ist erforderlich.

## Geräteprüfung – erforderlicher Nachweis

Auf einem realen Android-Gerät:

```bash
./gradlew :core:data:connectedDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest
```

Ergebnis mit Gerät, Android-Version, Datum, Testanzahl und vollständigem Gradle-Ergebnis hier ergänzen. Keystore-Tests müssen mindestens AES-GCM-Roundtrip, fehlerhaftes Base64, zu kurze Payload, Profil-AAD-Bindung und manipulierten Ciphertext erfolgreich abdecken.

## Release-Gate

LinkPilot bleibt **nicht release-freigegeben**, bis P0-Punkte 1, 5 und 6 mit tatsächlichen Geräte-/Build-Nachweisen abgeschlossen sind und Punkt 7 fachlich bestätigt ist. Kein automatischer Store-Upload.
