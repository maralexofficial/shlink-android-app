# Phase 7.15 – P0 Credential- und Keystore-Geräteabnahme

**Datum:** 2026-12-01  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Ausgangscommit:** `b0c25b0e18969ab41f6fb052187704ba0aac87b8`  
**Status:** Android-Keystore-Instrumentationstests ergänzt; CI-/Emulator-Verifikation und manuelle Geräteabnahme ausstehend  
**Findings:** SEC-001, SEC-002, SEC-003

## 1. Umfang

- Credential-Roundtrip und AES-GCM-Schutz prüfen.
- Profil-ID als AES-GCM Additional Authenticated Data (AAD) verifizieren.
- Beschädigte/abgeschnittene Payload und fehlenden Keystore-Key kontrolliert behandeln.
- Löschen gespeicherter Credentials prüfen.
- First-Run- und Profil-Editor-State auf explizites Leeren prüfen.
- Backup-/Restore-Verhalten und Logging-/Persistenzgrenzen prüfen.

Keine Änderungen am App-Signatur-/Release-Keystore-Setup, keine Änderung an GitHub-Secrets und keine Release-Workflow-Änderung. REL-701 bleibt unverändert. Für die Credential-Vault-Implementierung werden ausdrücklich Android-Instrumentationstests ergänzt und in CI auf einem isolierten Emulator ausgeführt. Die manuelle Abnahme der App-Flows erfolgt weiterhin auf realer Hardware.

## 2. Quellcodeprüfung

### 2.1 Android Keystore / AES-GCM

Datei: `core/data/src/main/java/xyz/maralex/linkpilot/core/data/connection/AndroidKeyStoreCredentialVault.kt`

Verifiziert im Quellcode:

- AES-GCM mit `AES/GCM/NoPadding`.
- 256-Bit AES-Schlüssel im Android Keystore unter Alias `xyz.maralex.linkpilot.connection-credentials`.
- Zufälliger IV durch `setRandomizedEncryptionRequired(true)`; IV wird vor dem Ciphertext gespeichert.
- 12-Byte-IV und 128-Bit-GCM-Tag.
- Profil-ID wird beim Ver- und Entschlüsseln als AAD verwendet.
- Entschlüsselung verlangt einen bereits vorhandenen Keystore-Key; sie erzeugt nicht stillschweigend einen Ersatzschlüssel.
- Ungültige Base64-Daten, zu kurze Payload, fehlender Key und Authentifizierungsfehler werden zu `CredentialUnavailableException` normalisiert.
- Es gibt keinen Klartext-Fallback.

### 2.2 Speicherung und Profilbindung

Datei: `core/data/src/main/java/xyz/maralex/linkpilot/core/data/connection/DataStoreConnectionProfileRepository.kt`

- Profilmetadaten werden als JSON unter `profiles` abgelegt.
- Der verschlüsselte API-Key wird separat unter `secret_<profileId>` gespeichert.
- Profil-ID wird als AAD gebunden; ein Ciphertext aus Profil A kann damit nicht unter Profil B entschlüsselt werden.
- Profil-Löschung entfernt den zugehörigen Secret-Eintrag.
- Das Repository akzeptiert einen injizierbaren `CredentialVault`, um Repository-Verhalten isoliert prüfen zu können.

### 2.3 UI-State und Backup

- `SensitiveTextState` hält den API-Key als Compose-State und bietet explizites `clear()`.
- First-Run leert den API-Key nach erfolgreichem Speichern und beim Dispose.
- Profil-Editor verwendet einen zentralen `closeEditor()`-Pfad, der das Secret vor dem Schließen leert; beim Wechsel in die Bearbeitung wird der State ebenfalls geleert.
- `SensitiveTextStateTest` prüft das Leeren.
- `app/src/main/AndroidManifest.xml` setzt `allowBackup=false` und `usesCleartextTraffic=false`.

## 3. Automatisierte Testabdeckung

Vorhanden:
- JVM-State-Holder-Tests für `SensitiveTextState`.
- ViewModel-JVM-Tests für Profil-Save/Delete und Mutationsschutz.
- Domain-Tests für URL-/Profilvalidierung.

Neu ergänzt:
- `core/data/src/androidTest/java/xyz/maralex/linkpilot/core/data/connection/AndroidKeyStoreCredentialVaultInstrumentedTest.kt` prüft die reale AndroidKeyStore-/AES-GCM-Implementierung auf Android.
- Abgedeckt sind Roundtrip, randomisierte Verschlüsselungsdaten, Profil-AAD-Bindung, manipulierte und abgeschnittene Payloads, fehlender Keystore-Key sowie Key-Verlust und anschließende Neuverschlüsselung.
- Der Test injiziert einen separaten Test-Alias (`xyz.maralex.linkpilot.connection-credentials.instrumented-test`), entfernt ausschließlich diesen Alias vor und nach jedem Test und verwendet synthetische Testdaten. Der produktive Credential-Alias bleibt unberührt – auch wenn Tests versehentlich auf einem realen Gerät gestartet werden.
- AndroidX Test Runner/Core/JUnit-Abhängigkeiten und ein dedizierter CI-Job mit API-35-Emulator führen `:core:data:connectedDebugAndroidTest` aus.
- Die Tests prüfen die Kryptografie unter Android, ersetzen aber nicht die manuelle Abnahme der UI-/Profil-Lifecycle-Flows auf dem realen Gerät.

Historische Audit-Notizen, die vor diesem Commit bereits vorhandene Keystore-Instrumentationstests behaupteten, waren zum damaligen Repository-Stand nicht korrekt. Erst dieser Commit fügt die Tests tatsächlich hinzu.

## 4. Manuelle Geräteabnahme – Prüfschritte

Mit der aktuellen DEBUG-APK auf demselben realen Gerät durchführen. Keine echten produktiven API-Keys in Screenshots, Logs oder Chatprotokolle übernehmen; für Manipulationsfälle ausschließlich einen temporären Test-Key verwenden.

| ID | Prüfschritt | Erwartetes Ergebnis | Status |
| --- | --- | --- | --- |
| CRED-01 | Neues Profil mit temporärem API-Key speichern; App vollständig beenden und neu starten; Profilverbindung testen | API-Key bleibt entschlüsselbar; Verbindung erfolgreich | Ausstehend |
| CRED-02 | Zwei Profile A/B mit unterschiedlichen Test-Keys anlegen; beide nach Neustart separat testen | Jeder Profil-Key bleibt dem richtigen Profil zugeordnet | Ausstehend |
| CRED-03 | Ciphertext eines Profils unter fremder Profil-ID verwenden (nur mit temporären Testdaten und kontrolliertem Testverfahren) | Entschlüsselung schlägt fehl; `CredentialUnavailableException`/kontrollierter Credential-Fehler, kein Crash und kein Key-Leak | Ausstehend |
| CRED-04 | Gespeicherten Ciphertext beschädigen oder abschneiden (nur Testdaten) und Profil erneut laden/testen | Kontrollierter Credential-Fehler; kein ungefangener Base64-/GCM-Fehler | Ausstehend |
| CRED-05 | Credential-/Keystore-Key-Verlust simulieren, ohne produktive Daten zu gefährden | App fordert erneute Eingabe; kein Klartext-Fallback und kein Crash | Ausstehend |
| CRED-06 | Profil löschen und anschließend Liste/Verbindung prüfen | Profil und zugehöriger Secret-Eintrag sind gelöscht; andere Profile funktionieren weiter | Ausstehend |
| CRED-07 | Profil-Editor öffnen, Test-Key eingeben, abbrechen und Editor erneut öffnen | Feld ist leer; alter API-Key wird nicht wieder angezeigt | Ausstehend |
| CRED-08 | First-Run mit Test-Key erfolgreich abschließen und Setup verlassen | Eingabe-State wird geleert; Setup zeigt den Key nicht erneut | Ausstehend |
| CRED-09 | Fehlerhafte Verbindung / ungültigen Test-Key verwenden | Fehlerzustand ohne Anzeige oder Logging des API-Keys | Ausstehend |
| CRED-10 | App-Daten-/Backup-Konfiguration prüfen | App-Backup bleibt deaktiviert; kein Secret-Export über App-Backup | Ausstehend |

**Wichtige Durchführungsgrenze:** CRED-03 bis CRED-05 benötigen eine kontrollierte Möglichkeit, Test-Ciphertext bzw. Keystore-Zustand zu manipulieren. Wenn dies auf dem nicht gerooteten Gerät ohne zusätzliche Debug-Hilfen nicht sicher möglich ist, nicht improvisieren und keine produktiven Daten beschädigen. Den Test als nicht ausführbar mit Begründung dokumentieren; danach muss über einen separaten, ausdrücklich freizugebenden Testbarkeitsschritt entschieden werden.

## 5. Geräteprotokoll

Nach Durchführung ergänzen:

- Gerät/Modell: ausstehend
- Android-Version / API-Level: ausstehend
- DEBUG-APK-Commit: ausstehend
- Test-Key: ausschließlich temporär; Wert nicht protokollieren
- CRED-01 bis CRED-10: Ergebnisse und ggf. Fehlerbeschreibung
- Nicht ausführbare Tests samt Begründung gesondert markieren

## 6. Abnahmekriterien und Release-Auswirkung

Phase 7.15 ist erst abgeschlossen, wenn:

1. Geräte- und Android-Version sowie getesteter DEBUG-Commit dokumentiert sind.
2. CRED-01, CRED-02, CRED-06 bis CRED-10 erfolgreich geprüft sind.
3. Manipulations-/Key-Verlust-Fälle CRED-03 bis CRED-05 entweder sicher verifiziert oder als technisch nicht ausführbar mit begründeter Folgeentscheidung dokumentiert sind.
4. Keine API-Keys in Logs, SavedState, Screenshots oder nicht vorgesehenen persistenten Ablagen auftauchen.
5. Die JVM-/Lint-/DEBUG-/Release-Assembly-CI auf dem finalen Phase-7.15-Commit erfolgreich ist.

Bis zur Abnahme bleiben SEC-001/002/003 teilweise offen und das P0-Release-Gate geschlossen. Kein Release-Build und keine Veröffentlichung im Rahmen dieser Phase.

## 7. Projektregeln

Direkte Commits ausschließlich auf `main`; niemals Pull Requests. Android-Keystore-Instrumentationstests laufen automatisiert auf einem isolierten CI-Emulator; UI-/Profil-Lifecycle-Abnahme bleibt manuell auf realer Hardware. DEBUG- und Release-Workflows bleiben getrennt. REL-701 (gemeinsamer geschützter DEBUG-/Release-Keystore) bleibt unverändert.
