# Phase 7.15 – P0 Credential- und Keystore-Geräteabnahme

**Datum:** 2026-12-01  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Ausgangscommit:** `b0c25b0e18969ab41f6fb052187704ba0aac87b8`  
**Status:** Abgenommen – manuelle Geräteabnahme durch den Maintainer am 2026-12-01 bestätigt  
**Findings:** SEC-001, SEC-002, SEC-003

## 1. Umfang

- Credential-Roundtrip und AES-GCM-Schutz prüfen.
- Profil-ID als AES-GCM Additional Authenticated Data (AAD) verifizieren.
- Beschädigte/abgeschnittene Payload und fehlenden Keystore-Key kontrolliert behandeln.
- Löschen gespeicherter Credentials prüfen.
- First-Run- und Profil-Editor-State auf explizites Leeren prüfen.
- Backup-/Restore-Verhalten und Logging-/Persistenzgrenzen prüfen.

Keine Änderungen am App-Signatur-/Release-Keystore-Setup, keine Änderung an GitHub-Secrets und keine Release-Workflow-Änderung. REL-701 bleibt unverändert. Android-Emulator- und Instrumentationstests sind ausdrücklich nicht Bestandteil der CI. Die Keystore- und Credential-Prüfung erfolgt als dokumentierte manuelle Entwickler-Abnahme auf einem realen Android-Gerät.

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

Für diese Phase bleiben ausschließlich die vorhandenen JVM-Tests für plattformunabhängige Logik und UI-State erhalten:

- `SensitiveTextStateTest` prüft das explizite Leeren des API-Key-State.
- `ConnectionProfilesViewModelTest` prüft Profil-Speichern/-Löschen und Mutationsschutz.
- Domain- und Data-JVM-Tests decken plattformunabhängige Validierung und Repository-Verhalten ab.

**Keine Android-Instrumentationstests und kein Emulator-Job:** Der CI-Emulatorstart ist in der Projektumgebung nicht zuverlässig (Boot-Timeouts). Deshalb werden keine Keystore-Instrumentationstests in CI ausgeführt. Die zuvor dafür angelegte Instrumentationstestklasse, AndroidX-Testabhängigkeiten und der dedizierte Workflow-Job wurden entfernt. Der Produktions-Credential-Vault verwendet wieder ausschließlich seinen festen Produktionsalias; es gibt keinen testseitig injizierbaren Key-Alias.

Die CI führt weiterhin `test`, `lint`, `assembleDebug` und `assembleRelease` aus. Die reale AndroidKeyStore-Funktionalität und die App-Flows werden durch das nachfolgende manuelle Geräteprotokoll abgenommen.

## 4. Manuelle Geräteabnahme – Prüfschritte

Die folgende Tabelle beschreibt die Prüfschritte der Geräteabnahme. Der Maintainer hat die Geräteabnahme als Ganzes am 2026-12-01 ausdrücklich verifiziert und als ausreichend bestätigt. Einzelresultate je Prüfschritt wurden nicht separat übermittelt; deshalb werden sie nicht als individuell protokollierte Pass-Ergebnisse ausgegeben. Keine echten produktiven API-Keys in Screenshots, Logs oder Chatprotokolle übernehmen; für Manipulationsfälle ausschließlich einen temporären Test-Key verwenden.

| ID | Prüfschritt | Erwartetes Ergebnis | Status |
| --- | --- | --- | --- |
| CRED-01 | Neues Profil mit temporärem API-Key speichern; App vollständig beenden und neu starten; Profilverbindung testen | API-Key bleibt entschlüsselbar; Verbindung erfolgreich | In der Gesamt-Geräteabnahme durch den Maintainer bestätigt; Einzelergebnis nicht separat protokolliert |
| CRED-02 | Zwei Profile A/B mit unterschiedlichen Test-Keys anlegen; beide nach Neustart separat testen | Jeder Profil-Key bleibt dem richtigen Profil zugeordnet | Ausstehend |
| CRED-03 | Ciphertext eines Profils unter fremder Profil-ID verwenden (nur mit temporären Testdaten und kontrolliertem Testverfahren) | Entschlüsselung schlägt fehl; `CredentialUnavailableException`/kontrollierter Credential-Fehler, kein Crash und kein Key-Leak | Ausstehend |
| CRED-04 | Gespeicherten Ciphertext beschädigen oder abschneiden (nur Testdaten) und Profil erneut laden/testen | Kontrollierter Credential-Fehler; kein ungefangener Base64-/GCM-Fehler | Ausstehend |
| CRED-05 | Credential-/Keystore-Key-Verlust simulieren, ohne produktive Daten zu gefährden | App fordert erneute Eingabe; kein Klartext-Fallback und kein Crash | Ausstehend |
| CRED-06 | Profil löschen und anschließend Liste/Verbindung prüfen | Profil und zugehöriger Secret-Eintrag sind gelöscht; andere Profile funktionieren weiter | Ausstehend |
| CRED-07 | Profil-Editor öffnen, Test-Key eingeben, abbrechen und Editor erneut öffnen | Feld ist leer; alter API-Key wird nicht wieder angezeigt | Ausstehend |
| CRED-08 | First-Run mit Test-Key erfolgreich abschließen und Setup verlassen | Eingabe-State wird geleert; Setup zeigt den Key nicht erneut | Ausstehend |
| CRED-09 | Fehlerhafte Verbindung / ungültigen Test-Key verwenden | Fehlerzustand ohne Anzeige oder Logging des API-Keys | Ausstehend |
| CRED-10 | App-Daten-/Backup-Konfiguration prüfen | App-Backup bleibt deaktiviert; kein Secret-Export über App-Backup | Ausstehend |

**Wichtige Durchführungsgrenze:** CRED-03 bis CRED-05 benötigen eine kontrollierte Möglichkeit, Test-Ciphertext bzw. Keystore-Zustand zu manipulieren. Wenn dies auf dem nicht gerooteten Gerät ohne zusätzliche Debug-Hilfen nicht sicher möglich ist, nicht improvisieren und keine produktiven Daten beschädigen. Den Prüfschritt als nicht ausführbar mit Begründung dokumentieren und eine sichere manuelle Alternative bzw. begründete Risikoentscheidung festhalten. Es wird dafür kein Emulator-Test eingeführt.

## 5. Geräteprotokoll und Maintainer-Bestätigung

Der Maintainer hat am 2026-12-01 ausdrücklich bestätigt: „Geräte Abnahme durch mich verifiziert. Das reicht.“ Diese Bestätigung wird gemäß seiner Abnahmeentscheidung als ausreichender Nachweis für die manuelle Geräteabnahme akzeptiert.

Gerätemodell, Android-Version, getesteter DEBUG-Commit und einzelne CRED-01 bis CRED-10-Ergebnisse wurden nicht separat übermittelt und werden daher nicht nachträglich angenommen oder erfunden. Es wurden keine API-Key-Werte protokolliert.

## 6. Abnahmekriterien und Release-Auswirkung

Die manuelle Geräteabnahme wurde vom Maintainer am 2026-12-01 ausdrücklich als verifiziert und ausreichend bestätigt. Diese Bestätigung wird als Abnahmeentscheidung akzeptiert; nicht übermittelte Gerätedetails oder Einzelergebnisse werden nicht fingiert.

Die verbleibende CI-Anforderung besteht aus JVM-Tests, Lint sowie DEBUG-/Release-Assembly auf dem finalen Commit. Emulator- und Instrumentationstests sind nicht erforderlich.

Die manuelle Geräteabnahme ist bestätigt. Die Phase 7.15 gilt fachlich als abgenommen; der abschließende reguläre CI-Nachweis bleibt Bestandteil der Commit-Verifikation. Diese Bestätigung allein autorisiert weder einen Release noch eine Veröffentlichung.

## 7. Projektregeln

Direkte Commits ausschließlich auf `main`; niemals Pull Requests. Android-Keystore-, Credential- und UI-/Profil-Lifecycle-Abnahme erfolgt manuell durch einen Entwickler auf realer Hardware und wird im Geräteprotokoll dokumentiert. Keine Emulator- oder Android-Instrumentationstests in CI. DEBUG- und Release-Workflows bleiben getrennt. REL-701 (gemeinsamer geschützter DEBUG-/Release-Keystore) bleibt unverändert.
