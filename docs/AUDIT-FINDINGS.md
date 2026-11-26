# LinkPilot – Audit Findings

**Baseline:** `79c61e8654866f781993b30ab807aced6b2fc298`  
**Stand:** 2026-11-26  
**Status:** Alle nachfolgenden Findings sind offen; keine Korrektur wurde durch dieses Dokument umgesetzt.

## Architektur & Codequalität (Phase 1)

### ARC-001 – ViewModel kennt konkrete Data-Exception

- **Priorität:** Hoch
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`
- **Befund:** ViewModel importiert `ShlinkApiException` aus `:core:data` und verzweigt anhand konkreter HTTP-Statuscodes.
- **Risiko:** Verletzung der Abhängigkeitsrichtung; Präsentationslogik ist an Retrofit-/Data-Implementierungsdetails gekoppelt und erschwert Austauschbarkeit und Tests.
- **Behebungsplan:** Fachlichen Fehlervertrag im Domain-Layer definieren oder einen app-seitigen Mapper gegen abstrakte Fehlerdaten verwenden. Data übersetzt HTTP-/Problem-Details in diesen Vertrag; ViewModel mappt Domain-Fehler auf UI-Zustände.
- **Verifikation:** Keine UI-/ViewModel-Imports aus `:core:data`; Tests für 401/403/404/409/422/429/5xx und unbekannte Fehler.

### ARC-002 – Doppelte Profil-Speicheroperation möglich

- **Priorität:** Mittel
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesViewModel.kt`
- **Befund:** `saveProfile()` prüft `saving` vor dem Start der Coroutine, setzt den Status aber erst innerhalb der Coroutine.
- **Risiko:** Zwei schnelle Aufrufe können beide die Prüfung passieren und parallele Verbindungstests/Speicheroperationen starten.
- **Behebungsplan:** Operation synchron/atomar reservieren, bevor die Coroutine gestartet wird; Status bei jedem Fehler-/Abbruchpfad zuverlässig freigeben.
- **Verifikation:** Coroutine-Test mit unmittelbar aufeinanderfolgenden Save-Aufrufen; genau ein Candidate-Test und ein Save.

### ARC-003 – Metadaten-Requests ohne Generation-/Job-Koordination

- **Priorität:** Mittel
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`
- **Befund:** `loadMetadata()` koordiniert konkurrierende Requests nicht analog zu `load()`.
- **Risiko:** Langsame alte Requests können Metadaten, Loading- oder Error-State nach einem Profilwechsel überschreiben.
- **Behebungsplan:** Job-/Generation-Guard ergänzen und aktive Profil-ID vor Veröffentlichung prüfen; vorherige Metadaten-Requests abbrechen.
- **Verifikation:** Test mit verzögertem Request für Profil A, anschließendem Wechsel zu Profil B und umgekehrter Abschlussreihenfolge.

### ARC-004 – Zu viele Verantwortlichkeiten in ViewModels

- **Priorität:** Mittel
- **Dateien:** `ShortUrlsViewModel.kt`, `ConnectionProfilesViewModel.kt`
- **Befund:** State-Management, Request-Koordination, Fehler-Mapping und Operations-Synchronisierung liegen teilweise gemeinsam in den ViewModels.
- **Risiko:** Änderungen werden schwerer isolierbar; steigende Komplexität und Regressionsempfindlichkeit.
- **Behebungsplan:** In kleinen Schritten Domain-Use-Cases, Request-Koordination und Presentation-Mapper isolieren. Keine pauschale Architekturüberarbeitung.
- **Verifikation:** ViewModel-Tests bleiben fokussiert; keine Netzwerk-/Persistenzdetails in UI-State-Mapping.

### ARC-005 – Domain-Validierung für Short-URL-Daten unvollständig

- **Priorität:** Mittel
- **Datei:** `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlUseCases.kt`
- **Befund:** Create prüft im Wesentlichen auf nicht-leere URL/Slug; die HTTP(S)-URL-Prüfung liegt im UI. Update ist weitgehend Durchreichung.
- **Risiko:** Andere Aufrufer können die UI-Prüfung umgehen und fachlich ungültige Daten an Data/API weitergeben.
- **Behebungsplan:** Wiederverwendbare Domain-Validierung für absolute HTTP(S)-Zieladressen und fachliche Update-Regeln ergänzen. UI-Validierung für unmittelbares Feedback beibehalten.
- **Verifikation:** Domain-Unit-Tests für Schema, Host, Whitespace, ungültige URI und zulässige Felder.

### ARC-006 – HTTP-Client und Retrofit-Service werden pro Request neu erstellt

- **Priorität:** Mittel
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** `apiFor(profileId)` erstellt pro Aufruf Auth-Interceptor, OkHttpClient, Retrofit und API-Service neu.
- **Risiko:** Unnötige Client-/Connection-Pool-Erzeugung, weniger effiziente Verbindungsausnutzung und zusätzliche Ressourcenlast.
- **Behebungsplan:** Profilbezogene Client-/Service-Fabrik mit sicherer Invalidierung bei URL-/Key-Änderung oder Profil-Löschung. Keine unnötige dauerhafte Klartext-Credential-Kopie im Cache halten.
- **Verifikation:** Tests für Wiederverwendung, Profilisolation und Invalidierung; parallele Requests verschiedener Profile dürfen keine Credentials vermischen.

### ARC-007 – Theme-Parameter ohne Wirkung

- **Priorität:** Niedrig
- **Datei:** `core/designsystem/src/main/java/xyz/maralex/linkpilot/core/designsystem/LinkPilotTheme.kt`
- **Befund:** `darkTheme` ist Parameter, aber MaterialTheme verwendet stets Dark Colors.
- **Risiko:** API suggeriert eine nicht vorhandene Light-Mode-Funktion.
- **Behebungsplan:** Solange Dark-only gilt, Parameter entfernen; bei freigegebener Light-Mode-Phase echte Light-ColorScheme-Implementierung ergänzen.
- **Verifikation:** Theme-Tests/Preview für tatsächlich unterstützte Schemes und keine wirkungslosen Parameter.

### ARC-008 – UI-Texte teilweise hartcodiert

- **Priorität:** Mittel
- **Dateien:** Mehrere Compose-Screens, u. a. `ConnectionProfilesContent.kt` und `ShortUrlsScreen.kt`
- **Befund:** Einige sichtbare Texte sind direkt in Composables eingebettet, obwohl die technische Spezifikation Android-String-Ressourcen und Deutsch/Englisch vorsieht.
- **Risiko:** Unvollständige Lokalisierung, inkonsistente Texte und erschwerte Pflege.
- **Behebungsplan:** Alle benutzerseitigen Texte in `strings.xml` und `values-en/strings.xml` überführen; dynamische Formatierung über Ressourcen.
- **Verifikation:** Ressourcen-Vollständigkeit Deutsch/Englisch und Suche nach verbleibenden UI-Textliteralen.

## Security (Phase 2 – Zwischenstand)

### SEC-001 – Beschädigte Credential-Payload löst ungefangene Ausnahme aus

- **Status:** Implementiert; JVM-CI-Verifikation ausstehend, Android-Instrumentation ergänzt aber noch nicht ausgeführt
- **Priorität:** Mittel
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/connection/AndroidKeyStoreCredentialVault.kt`
- **Befund:** In `decrypt()` liegt `require(payload.size > GCM_IV_LENGTH_BYTES)` nach Base64-Decodierung, aber außerhalb des `try/catch`, das Credential-Fehler vereinheitlicht.
- **Risiko:** Ein abgeschnittener oder manipulierter gespeicherter Ciphertext kann als `IllegalArgumentException` nach außen gelangen. Aufrufer erwarten `CredentialUnavailableException`; Profil-Laden oder Verbindungsaktionen können dadurch unerwartet fehlschlagen.
- **Umsetzung:** Längenprüfung, Base64-Decodierung, Keystore-Auflösung und AES-GCM-Authentifizierung liegen jetzt in einem gemeinsamen Fehlerpfad; unerwartete Exception-Typen werden als `CredentialUnavailableException` normalisiert. Keine Ciphertext-/Key-Inhalte werden protokolliert.
- **Verifikation:** Instrumentationstests für ungültiges Base64, zu kurze Payload, falsches Profil-AAD, manipulierten GCM-Tag und gültigen Roundtrip ergänzt. Ausführung auf echtem Android-Gerät steht aus.

### SEC-002 – API-Key-Eingabe wird nach Schließen des neuen Profil-Editors nicht explizit gelöscht

- **Status:** Implementiert; State-Holder-Unit-Test ergänzt. Direkter Compose-Gerätetest ausstehend
- **Priorität:** Niedrig bis Mittel
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesContent.kt`
- **Befund:** API-Key wird in einem lokalen `remember { mutableStateOf("") }` gehalten. Das Leeren hängt an einem `LaunchedEffect`, dessen Schlüssel `editingProfileId` und `profiles` sind. Beim Erstellen eines neuen Profils bleibt `editingProfileId` bereits `null`; Schließen oder erfolgreicher Abschluss muss deshalb nicht zwingend eine Änderung dieser Effect-Schlüssel auslösen.
- **Risiko:** Der eingegebene API-Key kann länger als erforderlich im Speicher des Compose-Screens verbleiben, obwohl der Editor geschlossen ist.
- **Umsetzung:** `SensitiveTextState` kapselt den API-Key als Compose-State. Eine zentrale `closeEditor`-Funktion leert ihn vor dem Schließen bei Abbruch und erfolgreichem Speichern; beim Wechsel in die Bearbeitung wird er ebenfalls geleert. Das Secret wird nicht in SavedState oder Logs übernommen.
- **Verifikation:** Unit-Tests für das explizite Leeren des State-Holders ergänzt. Direkter UI-Flow-Test auf Gerät steht aus.

### SEC-003 – Credential-/Keystore-Lifecycle nicht ausreichend automatisiert abgesichert

- **Status:** Testbarkeit und Instrumentation ergänzt; Ausführung auf Android-Gerät ausstehend
- **Priorität:** Mittel (Test-/Assurance-Lücke)
- **Dateien:** `AndroidKeyStoreCredentialVault.kt`, `DataStoreConnectionProfileRepository.kt`, Tests unter `core/data/src/test`
- **Befund:** In den geprüften Data-Unit-Tests ist kein dedizierter Test für AES-GCM-Roundtrip, AAD-Profilbindung, Ciphertext-Manipulation, Key-Verlust oder Credential-Löschung erkennbar. Die vorhandenen Connection-Tester- und Short-URL-Tests decken diese Keystore-Pfade nicht ab.
- **Risiko:** Regressionen in Secret-Schutz, Profilisolation und Fehlerbehandlung können unentdeckt bleiben.
- **Umsetzung:** Internes `CredentialVault`-Interface ergänzt und in das DataStore-Repository injizierbar gemacht. Android-Instrumentationstests decken AES-GCM-Roundtrip, beschädigtes Base64, zu kurze Payload, Profil-AAD-Bindung, manipulierten Ciphertext sowie Speichern/Lesen/Löschen über das Repository ab.
- **Verifikation:** Instrumentationstests sind erstellt, aber noch nicht auf einem Android-Gerät ausgeführt. Fehlender Keystore-Key und Neuinstallation/Restore bleiben zusätzliche manuelle Prüfpunkte.

## Statusregeln

- **Offen:** Befund noch nicht korrigiert.
- **In Umsetzung:** Nur nach Freigabe und tatsächlichem Beginn der Korrektur.
- **Verifiziert:** Korrektur umgesetzt, Regressionstests erfolgreich und Ergebnis dokumentiert.
- **Akzeptiertes Risiko:** Nur nach expliziter Entscheidung, mit Begründung und Restrisiko.
