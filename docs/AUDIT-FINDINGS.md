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


## Shlink API & Datenintegrität (Phase 3)

### API-001 – Default-Domain-Pagination lädt den vollständigen Datenbestand

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Hoch
- **Dateien:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`, `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** Für die Default-Domain lädt das ViewModel alle Short-URL-Seiten ohne Domain-Parameter (bis zu 100 Einträge pro API-Seite), filtert danach lokal und baut die UI-Pagination neu auf.
- **Risiko:** Große Instanzen verursachen viele sequenzielle Requests und halten den vollständigen gefilterten Datenbestand im Speicher. Ändert sich der Serverbestand während der mehrseitigen Abfrage, kann das Ergebnis Duplikate, Lücken oder inkonsistente Seiten enthalten. Die aktuelle Strategie ist nicht serverseitig begrenzt.
- **Behebungsplan:** Semantik des Shlink-Default-Domain-Filters anhand des API-Vertrags und unterstützter Serverversionen präzisieren. Wenn der API-Filter die gewünschte Semantik nicht ausdrücken kann, eine begrenzte und konsistente Strategie definieren (z. B. explizite Einschränkung/Continuation oder dokumentierter Kompromiss), statt unbeschränkt alle Seiten für jede UI-Seite abzurufen. Abbruch, Profilwechsel und Request-Limits berücksichtigen.
- **Verifikation:** MockWebServer-Tests mit mehreren API-Seiten, >100 Einträgen, leerem Ergebnis, wechselndem Datenbestand und Profilwechsel; Request-Anzahl und Seitenmetadaten prüfen.

### API-002 – Tag-Metadaten berücksichtigen keine Pagination

- **Status:** Offen
- **Priorität:** Mittel
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** `getTags()` liest ausschließlich `tags.data`; Pagination bzw. weitere Seiten werden nicht ausgewertet.
- **Risiko:** Bei Instanzen mit mehr Tags als einer Antwortseite fehlen auswählbare Tags in der UI. Filter und Tag-Zuordnungen wirken dadurch unvollständig.
- **Behebungsplan:** Shlink-v3-Tag-Antwort und Pagination-Felder vertraglich prüfen. Alle erforderlichen Seiten mit begrenzter Request-Strategie abrufen und Abbruch/Fehler sauber behandeln. Falls die eingesetzte API-Antwort keine Pagination anbietet, dies mit Vertragstest belegen und Finding entsprechend korrigieren.
- **Verifikation:** MockWebServer mit mehrseitiger Tag-Antwort, leerer letzter Seite, Fehler auf Folgeseite und korrekter Reihenfolge/Deduplizierung.

### API-003 – Response-Mapping akzeptiert fehlende oder falsch typisierte Felder zu tolerant

- **Status:** Offen
- **Priorität:** Mittel
- **Dateien:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** Mapping nutzt u. a. `optInt`, `optLong` und `optBoolean` mit Defaultwerten für Pagination und Short-URL-Felder. Fehlende oder fehlerhaft typisierte Daten können als 0/false interpretiert werden.
- **Risiko:** API-Vertragsbrüche bleiben unbemerkt und die UI zeigt fachlich falsche Daten (z. B. Besuchszahlen oder Flags), statt einen kontrollierten Ladefehler zu signalisieren.
- **Behebungsplan:** Pflichtfelder und optionale Felder explizit unterscheiden. Pflichtfelder strikt parsen und bei Verletzung einen typisierten Mapping-/API-Fehler auslösen. Optionale Felder nur dann mit Defaults versehen, wenn der Vertrag dies erlaubt. Unbekannte zusätzliche Felder weiterhin tolerieren.
- **Verifikation:** Tests für fehlende Pflichtfelder, falsche JSON-Typen, null bei optionalen Feldern, unbekannte Zusatzfelder und gültige Minimalantwort.

### API-004 – Domain-Use-Cases validieren Create-/Update-Daten nur begrenzt

- **Status:** Offen
- **Priorität:** Mittel
- **Dateien:** `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrlUseCases.kt`, `core/domain/src/main/kotlin/xyz/maralex/linkpilot/domain/shorturl/ShortUrl.kt`
- **Befund:** Create prüft im Wesentlichen auf nicht-leere Ziel-URL und nicht-leeren optionalen Slug. Update wird ohne entsprechende fachliche Validierung an das Repository weitergereicht.
- **Risiko:** Aufrufer außerhalb der aktuellen UI können ungültige Zieladressen oder unzulässige Update-Werte an die API senden. Fehlermeldungen hängen unnötig von der Serverantwort ab.
- **Behebungsplan:** Domain-Regeln für absolute HTTP(S)-Ziel-URLs, Slug-/Titel-/Tag-Eingaben und zulässige Update-Felder definieren. Zeit-/Limit-Felder (validSince, validUntil, maxVisits) nur anhand bestätigter Shlink-Regeln validieren; keine Regeln erfinden. UI-Validierung für unmittelbares Feedback beibehalten.
- **Verifikation:** Domain-Unit-Tests für gültige/ungültige URL, leere/Whitespace-Werte, Slug, Tags sowie Update-Kombinationen und Grenzwerte, die durch den Vertrag gestützt sind.

### API-005 – Problem-Details werden nicht vollständig validiert

- **Status:** Offen
- **Priorität:** Mittel
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** Fehlerantworten werden nach Möglichkeit als JSON gelesen und Felder wie type/title/detail/invalidElements übernommen. Das standardisierte `status`-Feld wird nicht zur Konsistenzprüfung mit dem HTTP-Status verwendet; fehlerhafte oder nicht-JSON Fehlerantworten fallen auf generische Werte zurück.
- **Risiko:** Widersprüchliche bzw. fehlerhafte Fehlerpayloads können unbemerkt verarbeitet werden; Diagnose und UI-Mapping verlieren strukturierte Informationen.
- **Behebungsplan:** Problem-Details robust und defensiv parsen, tatsächlichen HTTP-Status als maßgeblich behandeln und Payload-Status nur als optionale Konsistenzinformation werten. Content-Type, leere Bodies, HTML/Plain-Text und ungültiges JSON gezielt behandeln. Keine vollständigen Serverantworten oder Secrets loggen.
- **Verifikation:** Tests für standardkonforme Problem-Details, fehlendes status, abweichendes status, ungültiges JSON, leeren Body, Plain-Text/HTML sowie Secret-Redaktion.

### API-006 – Vertragstests decken kritische Grenzfälle nicht ausreichend ab

- **Status:** Offen – Testlücke
- **Priorität:** Niedrig
- **Dateien:** `core/data/src/test/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepositoryTest.kt` und Domain-Tests
- **Befund:** Vorhandene MockWebServer-Tests decken grundlegendes List-/Create-Mapping, Auth-Header, Redirect-Verhalten und einen Problem-Details-Fehlerfall ab. Mehrseitige Tags, komplexe Filterkombinationen und partielle/fehlerhafte Antworten sind nicht ausreichend abgedeckt.
- **Risiko:** Regressionen in Paging, Filterserialisierung und tolerantem Mapping können trotz grüner Standardtests auftreten.
- **Behebungsplan:** Tests entlang API-001 bis API-005 ergänzen. Testdaten sollen reale, aus dem dokumentierten Shlink-v3-Vertrag abgeleitete Payloads verwenden; keine nicht belegten API-Annahmen.
- **Verifikation:** Neue Data-/Domain-Tests laufen in bestehender JVM-CI; relevante Request-URLs, Header, Bodies, Pagination und Fehlertypen werden explizit geprüft.


## UI/UX & Design (Phase 4)

### UI-001 – Benutzerseitige Texte sind über Screens hinweg hartcodiert

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Mittel
- **Dateien:** Mehrere Compose-Screens, insbesondere LinkPilotApp.kt, ShortUrlsScreen.kt, ConnectionProfilesContent.kt, DomainsScreen.kt, TagsScreen.kt, FirstRunSetupScreen.kt und SettingsScreen.kt; Ressourcen unter app/src/main/res/values/strings.xml und values-en/strings.xml
- **Befund:** Zahlreiche sichtbare Texte werden direkt in Composables erzeugt. Gleichzeitig bestehen bereits deutsche und englische String-Ressourcen, die nur teilweise verwendet werden.
- **Risiko:** Die Oberfläche bleibt bei englischer Gerätesprache teilweise deutsch; Texte werden inkonsistent gepflegt und dynamische Meldungen sind schwer zentral zu lokalisieren.
- **Behebungsplan:** Alle benutzerseitigen Texte inventarisieren; fehlende deutsche und englische Ressourcen ergänzen; Composables auf stringResource() umstellen; formatierte Texte und Pluralformen über Ressourcen abbilden. Technische Kennungen und bewusst sprachneutrale Werte bleiben davon ausgenommen.
- **Verifikation:** Ressourcen-Keys und Übersetzungen auf Vollständigkeit prüfen; Android-Lint ausführen; statische Suche nach verbleibenden UI-Textliteralen; UI-Screens mit deutscher und englischer Gerätesprache prüfen.

### UI-002 – Adaptive-Icon-Foreground und Monochrom-Ressource sind identisch

- **Status:** Offen – Asset-Prüfung und Geräteverifikation ausstehend
- **Priorität:** Mittel
- **Dateien:** app/src/main/res/drawable/ic_launcher_foreground.png, app/src/main/res/drawable/ic_launcher_monochrome.png, app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml sowie Safe-Inset-Ressourcen
- **Befund:** Foreground- und Monochrom-Datei besitzen denselben Git-Blob-SHA (d6ade77...) und damit identische Bilddaten. Die Adaptive-Icon-XML referenziert sie als unterschiedliche Ebenen.
- **Risiko:** Android-Themed-Icons benötigen eine geeignete monochrome Maske. Die Wiederverwendung des farbigen Foregrounds kann dazu führen, dass die Systemdarstellung nicht wie vorgesehen monochrom/themed erscheint oder visuell ungeeignet maskiert wird.
- **Behebungsplan:** Asset-Spezifikation für farbigen Foreground und monochrome Silhouette getrennt festlegen; Monochrom-Asset als eigenständige, klare Alpha-/Maskenform erzeugen; Adaptive-Icon-Safe-Zone und Maskierung kontrollieren. Bestehende Markenform beibehalten.
- **Verifikation:** Asset-Dateien unterscheiden und Form/Alpha-Kanal prüfen; Adaptive Icon mit mehreren Launcher-Masken sowie Themed Icons auf unterstützten Android-Versionen testen; Darstellung auf realem Gerät dokumentieren.

### UI-003 – Compose-UI-Testabdeckung für kritische Interaktionen ist lückenhaft

- **Status:** Offen – Testlücke
- **Priorität:** Mittel
- **Dateien:** app/src/androidTest/java/xyz/maralex/linkpilot/ui/ShortUrlsScreenTest.kt, app/src/test/java/xyz/maralex/linkpilot/ui/AppNavigationStateTest.kt und weitere UI-Screens
- **Befund:** Navigation besitzt grundlegende Unit-Tests; der vorhandene Compose-Instrumentationstest prüft im Wesentlichen einen Short-URL-Zustand ohne aktives Profil. Kritische Dialog-, Formular-, Fehler- und Filterinteraktionen sind nicht gleichwertig abgedeckt.
- **Risiko:** Regressionen in Nutzerabläufen, Dialog-Abbruch, Validierung, Bestätigung und Zustandswechseln können unentdeckt bleiben. Visuelle Darstellung und Semantik werden nicht ausreichend automatisiert abgesichert.
- **Behebungsplan:** Compose-UI-Tests für First-Run/Profilverwaltung, Short-URL-Wizard, Edit-/Delete-Bestätigung, Lade-/Fehler-/Leerzustände, Domain-/Tag-Filter und Navigation ergänzen. Semantische Labels und Bedienbarkeit mit Tastatur/TalkBack gezielt prüfen. Geräteabhängige IME-/Layout-Prüfungen als manuelle Testfälle ausweisen.
- **Verifikation:** Instrumentationstests auf einem Android-Gerät ausführen; JVM-Unit-Tests und reguläre CI separat ausweisen; manuelle Samsung-Abnahme für Dialoge, Tastatur, große Schrift, Landscape und TalkBack dokumentieren.

### UI-004 – Theme-Parameter hat keine Wirkung

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Niedrig
- **Datei:** core/designsystem/src/main/java/xyz/maralex/linkpilot/core/designsystem/LinkPilotTheme.kt
- **Befund:** LinkPilotTheme(darkTheme: Boolean = true, ...) akzeptiert darkTheme, verwendet aber unabhängig vom Parameter stets LinkPilotDarkColors.
- **Risiko:** Die Theme-API suggeriert eine Umschaltbarkeit, die nicht implementiert ist. Aufrufer können einen Parameter übergeben, ohne dass sich die Darstellung ändert.
- **Behebungsplan:** Solange Dark Mode die verbindliche einzige Variante ist, den wirkungslosen Parameter entfernen und Aufrufstellen anpassen. Falls Light Mode separat freigegeben wird, stattdessen echte Light-/Dark-Schemes samt Systemmodus-Auswahl implementieren.
- **Verifikation:** Theme-Aufrufstellen kompilieren; Tests/Previews bestätigen das tatsächlich unterstützte Scheme; keine wirkungslosen Theme-Parameter verbleiben.


## Stabilität & Performance (Phase 5)

### STAB-001 – Profiloperationen sind nicht durchgehend gegen Parallelität geschützt

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Mittel
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesViewModel.kt
- **Befund:** saveProfile() prüft saving vor dem Coroutine-Start, setzt saving jedoch erst innerhalb der Coroutine. Mehrere schnelle Aufrufe können die Prüfung gleichzeitig passieren. refresh() besitzt keine Request-Generation/Job-Koordination; setActive(), deleteProfile() und testProfile() können ebenfalls überlappen. Ein älterer Refresh kann einen neueren Profilzustand überschreiben. Verwandter Befund: ARC-002.
- **Risiko:** Doppelte Verbindungstests/Speicheroperationen, konkurrierende Profiländerungen und veralteter UI-State.
- **Behebungsplan:** Save-Operation synchron/atomar reservieren; parallele Profilmutationen gezielt serialisieren oder pro Profil koordinieren; Refresh-Requests abbrechen bzw. mit Generation-Guard absichern; Lade-/Teststatus pro Operation konsistent verwalten.
- **Verifikation:** Coroutine-Tests für doppelte Save-Aufrufe, Save plus Delete/SetActive, zwei überlappende Refreshes mit umgekehrter Abschlussreihenfolge sowie parallele Tests verschiedener Profile.

### STAB-002 – Metadatenabfragen besitzen keine Request-Koordination

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Mittel
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt
- **Befund:** loadMetadata() startet bei jedem Aufruf eine neue Coroutine ohne Job-/Generation-Guard. Die Funktion setzt denselben loading- und error-State wie load(). Ein älterer Metadatenrequest kann nach einem neueren Listenrequest dessen Loading-/Fehleranzeige oder Metadaten überschreiben.
- **Risiko:** Flackernde Ladezustände, veraltete Domain-/Tag-Auswahl und widersprüchlicher UI-State bei Profilwechseln oder schneller Navigation.
- **Behebungsplan:** Metadatenrequests deduplizieren oder abbrechen; Profil-ID und Generation vor jeder State-Veröffentlichung prüfen; Listen- und Metadaten-Ladezustände voneinander trennen, sofern beide unabhängig laufen dürfen.
- **Verifikation:** Verzögerte A-/B-Metadatenrequests mit umgekehrter Abschlussreihenfolge, Profilwechsel während des Abrufs und paralleler Listen-/Metadatenrequest.

### STAB-003 – Default-Domain-Filter lädt unbeschränkt alle API-Seiten

- **Status:** Offen – bereits als API-001 erfasst; Performance-Auswirkung in Phase 5 bestätigt
- **Priorität:** Hoch
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt
- **Befund:** Für die Default-Domain werden sämtliche Shlink-API-Seiten sequenziell abgerufen, lokal gefiltert und in einer MutableList gesammelt, bevor die gewünschte UI-Seite gebildet wird.
- **Risiko:** Request-Anzahl und Speicherbedarf wachsen mit dem gesamten Instanzbestand; UI-Seitenwechsel wiederholen die Vollabfrage. Bei sehr großen Instanzen verlängert dies Ladezeiten und erhöht die Wahrscheinlichkeit von Timeouts oder inkonsistenten Snapshots.
- **Behebungsplan:** Zusammen mit API-001 eine vertraglich korrekte, begrenzte Paging-Strategie definieren. Keine unbelegte Shlink-Filtersemantik voraussetzen; Abbruch, Profilwechsel und Request-Limits berücksichtigen.
- **Verifikation:** MockWebServer-Tests mit großen Datenmengen, Request-Zählung, Seitenwechsel, Cancellation und Profilwechsel; ergänzend Laufzeit-/Speichermessung auf Zielgerät.

### STAB-004 – Suchanfragen werden bei jeder Texteingabe ausgelöst

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Mittel
- **Dateien:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt; app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt
- **Befund:** Das Suchfeld ruft viewModel.search() direkt bei jeder Änderung auf. search() startet unmittelbar load(1); ein Debounce oder eine Mindest-Stabilisierungszeit ist nicht vorhanden.
- **Risiko:** Schnelles Tippen erzeugt eine Folge von HTTP-Requests und wiederholte Cancellation/Client-Erzeugung. Das belastet Client und Shlink-Instanz und kann bei langsamen Verbindungen zu unnötigem Request-Churn führen.
- **Behebungsplan:** Suchtext-State sofort lokal aktualisieren, Netzwerkabfrage nach kurzer Debounce-Zeit ausführen und vorherige Suchabfrage abbrechen. Filteränderungen und explizite Refresh-Aktionen sollen weiterhin unmittelbar reagieren.
- **Verifikation:** Coroutine-Test: mehrere Eingaben innerhalb des Debounce-Fensters führen zu genau einer Abfrage mit dem letzten Suchbegriff; Eingabe nach Ablauf führt zu einer weiteren Abfrage; Cancellation verhindert Veröffentlichung veralteter Ergebnisse.

### STAB-005 – OkHttp-/Retrofit-Client wird pro API-Aufruf neu erstellt

- **Status:** Offen – bereits als ARC-006 erfasst; Performance-Auswirkung in Phase 5 bestätigt
- **Priorität:** Mittel
- **Datei:** core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt
- **Befund:** apiFor() erstellt bei jedem Repository-Aufruf Auth-Interceptor, OkHttpClient, Retrofit und API-Service neu. Damit kann der Connection-Pool nicht sinnvoll zwischen Requests desselben Profils wiederverwendet werden.
- **Risiko:** Zusätzliche Objekt-/Thread-/Socket-Ressourcen und schlechtere Verbindungsausnutzung, besonders bei Listen-, Metadaten- und Detailrequests.
- **Behebungsplan:** Profilbezogene Service-/Client-Fabrik mit Wiederverwendung und expliziter Invalidierung bei Profil-URL-/API-Key-Änderung oder Profil-Löschung. Keine langlebige ungeschützte Klartext-Key-Kopie halten; Profilisolation sicherstellen.
- **Verifikation:** Tests für Client-Wiederverwendung, Profilisolation, Credential-/URL-Invalidierung und parallele Requests; Messung von Request-Latenz/Client-Erzeugung vor und nach der Änderung.

### STAB-006 – URL-Vorschau-Lifecycle und Cacheverhalten sind nicht automatisiert abgesichert

- **Status:** Offen – Testlücke
- **Priorität:** Niedrig
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt
- **Befund:** UrlPreviewCache implementiert bereits Semaphore(1), 12-Sekunden-Timeout, Cancellation-Dispose, WebView.destroy(), 7-Tage-TTL und 40-MiB-Cache-Pruning. Es fehlen jedoch dedizierte Tests, die diese Schutzmechanismen unter parallelen Aufrufen, Timeout, Cancellation, ungültigen URLs und Cache-Pruning absichern.
- **Risiko:** Regressionen können zu hängenbleibenden WebViews, unnötiger Renderlast oder wachsendem Cache führen, ohne durch bestehende Tests erkannt zu werden.
- **Behebungsplan:** Preview-Renderer und Cache-Zugriff testbar kapseln; Tests für Semaphore-Limit, Timeout, Cancellation/Dispose, Cache-Hit/TTL und Größenbegrenzung ergänzen. UI-/WebView-spezifische Tests auf Android-Gerät separat halten.
- **Verifikation:** Unit-/Instrumentationsfälle für alle genannten Pfade; wiederholtes Öffnen/Schließen von Preview-Karten auf Gerät und Kontrolle, dass WebViews freigegeben und Cache-Gesamtgröße begrenzt bleiben.


## Tests & CI/CD (Phase 6)

### TEST-001 – Instrumentation-Tests laufen nicht im Standard-CI

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Hoch
- **Dateien:** .github/workflows/ci.yml; app/src/androidTest/**; core/data/src/androidTest/**
- **Befund:** Der Standardworkflow führt ./gradlew --no-daemon test lint assembleDebug aus. Der Gradle-Task test deckt JVM-Tests ab; Android-Instrumentation-Tests benötigen einen separaten connected...AndroidTest-Task und Emulator/Gerät. Ein Emulator-/Gerätejob ist im Workflow nicht definiert.
- **Risiko:** AndroidKeyStore-, DataStore- und Compose-Instrumentation-Tests können regressieren, ohne dass Push-CI dies erkennt.
- **Behebungsplan:** Einen dedizierten Emulator-Job oder eine passende separate Gerätepipeline ergänzen; Android-API-Level und Systemimage festlegen; Instrumentation-Tests getrennt vom schnellen JVM-CI ausführen und Ergebnisse/Artefakte sichtbar machen. Falls Emulator-Tests einzelne reale Gerätebedingungen nicht abdecken, manuelle Geräteabnahme beibehalten.
- **Verifikation:** CI zeigt erfolgreichen Instrumentation-Job; Testreports enthalten alle app/core:data androidTest-Klassen; ein absichtlich fehlschlagender Test lässt den Job rot werden.

### TEST-002 – Kritische Logik- und UI-Pfade sind nicht ausreichend getestet

- **Status:** Offen – Testlücke
- **Priorität:** Mittel
- **Dateien:** app/src/test/**; app/src/androidTest/**; core/domain/src/test/**; core/data/src/test/**
- **Befund:** Acht JVM-Testdateien und vier Instrumentation-Testdateien sind vorhanden. Die vorhandenen Tests decken unter anderem ShortUrlsViewModel-Grundverhalten, Repository-HTTP-Fälle, Domain-Use-Cases, Navigation und Credential-Vault ab. Lücken bestehen insbesondere bei ConnectionProfilesViewModel-Concurrency, URL-Preview/WebView-Lifecycle, umfassenden Compose-Dialog-/Formularabläufen und den in Phase 1/3/5 dokumentierten Race-, Pagination- und Response-Mapping-Szenarien.
- **Risiko:** Regressionen in kritischen Nutzerabläufen und asynchroner Zustandsverwaltung bleiben unentdeckt.
- **Behebungsplan:** Testfälle aus AUDIT-TEST-MATRIX priorisieren; ViewModel-Races mit kotlinx-coroutines-test abdecken; MockWebServer-Szenarien für Pagination, malformed/partial payloads und parallele Profilrequests ergänzen; Compose-Instrumentation für Dialoge, Formulare und Fehlerzustände ergänzen. Testbarkeit des Preview-Renderers/Cache durch gezielte Abstraktion herstellen.
- **Verifikation:** Jede priorisierte Lücke erhält einen reproduzierbaren Test; Testfälle laufen lokal und in CI; keine geräteabhängigen Tests fälschlich als JVM-Tests deklarieren.

### TEST-003 – Standard-CI prüft keine Release-Variante und keine Release-Artefaktkette

- **Status:** Offen – Audit-Finding, Release-Readiness
- **Priorität:** Mittel
- **Dateien:** .github/workflows/ci.yml; app/build.gradle.kts; build configuration
- **Befund:** Der Standardworkflow führt assembleDebug aus. Es gibt keinen Release-Build-/Signatur-/Bundle-/Installationsschritt im Standard-CI. Der aktuelle Build ist daher ein Debug-Build-Nachweis, kein Release-Readiness-Nachweis.
- **Risiko:** Fehler in Release-spezifischer Konfiguration, Shrinking/Packaging oder Signierung können erst spät im Veröffentlichungsprozess auffallen.
- **Behebungsplan:** Release-Ziel und Signierungsstrategie festlegen; zunächst einen sicheren Release-Konfigurations-Build ohne Veröffentlichung ergänzen; erforderliche Secrets nur in geschützten Workflows bereitstellen; APK/AAB-Signatur und Package-ID prüfen. Veröffentlichung bleibt ein separater, explizit freigegebener Prozess.
- **Verifikation:** Release-Build erzeugt erwartetes Artefakt; Signatur und Application ID werden geprüft; keine Secrets werden geloggt; keine Veröffentlichung durch reguläre Push-CI.

### TEST-004 – Manueller DEBUG-Signing-Workflow ist nicht durch Standard-CI nachgewiesen

- **Status:** Offen – Verifikationspunkt
- **Priorität:** Niedrig
- **Dateien:** .github/workflows/debug-build.yml; docs/DEBUG-BUILD.md
- **Befund:** Der Workflow benötigt LINKPILOT_KEYSTORE_BASE64, LINKPILOT_KEYSTORE_PASSWORD, LINKPILOT_KEY_ALIAS und LINKPILOT_KEY_PASSWORD, baut ein signiertes DEBUG-APK, prüft Signatur und Application ID und lädt das Artefakt hoch. Standard-CI führt diesen manuellen Workflow nicht aus.
- **Risiko:** Fehlerhafte/missing Repository-Secrets oder Signing-Konfiguration werden erst beim manuellen Start entdeckt. Der erfolgreiche Standard-CI-Lauf bestätigt diesen Pfad nicht.
- **Behebungsplan:** Einmaligen kontrollierten manuellen Workflow-Test mit korrekt konfigurierten Secrets dokumentieren; Artefaktinstallation und Signatur auf Zielgerät prüfen; keine Secrets oder Keystore-Inhalte in Logs/Artefakten veröffentlichen.
- **Verifikation:** Workflow-Run erfolgreich; APK-Signatur und Package-ID verifiziert; Artifact heruntergeladen und auf Testgerät installiert; temporärer Keystore wurde entfernt.

### TEST-005 – Code-Coverage wird nicht erfasst

- **Status:** Offen – Verbesserungsvorschlag
- **Priorität:** Niedrig
- **Dateien:** Gradle-Konfiguration; .github/workflows/ci.yml
- **Befund:** Im geprüften Gradle-/Workflow-Setup ist keine Coverage-Erfassung oder Coverage-Schwelle konfiguriert.
- **Risiko:** Lücken in kritischen Pfaden sind schwerer über Zeit sichtbar; reine Testanzahl sagt wenig über tatsächlich ausgeführte Logik aus.
- **Behebungsplan:** Coverage-Tooling und Modulaggregation evaluieren; zunächst Berichte als CI-Artefakte bereitstellen; eine Schwelle erst nach Baseline und risikobasierter Abstimmung festlegen, nicht pauschal erzwingen.
- **Verifikation:** Coverage-Bericht wird reproduzierbar erzeugt und in CI veröffentlicht; Schwellenwerte – falls später beschlossen – sind dokumentiert und auf relevante Module begrenzt.


## Dokumentation & Release Readiness (Phase 7)

### DOC-001 – DEBUG-Build-Anleitung beschreibt falschen CI-Testumfang

- **Status:** Offen – Audit-Finding, Umsetzung nicht freigegeben
- **Priorität:** Mittel
- **Datei:** docs/DEBUG-BUILD.md
- **Befund:** Abschnitt "Separation from CI" sagt, der reguläre Android CI Workflow sei für Compose emulator tests zuständig. .github/workflows/ci.yml führt tatsächlich ./gradlew --no-daemon test lint assembleDebug aus und enthält keinen Emulator- oder connectedAndroidTest-Job.
- **Risiko:** Entwickler erwarten eine automatisierte Instrumentation-Abdeckung, die der Pipeline nicht entspricht; Sicherheits-/UI-Tests könnten fälschlich als CI-verifiziert gelten.
- **Behebungsplan:** DEBUG-BUILD.md mit tatsächlichem Workflow abgleichen. Klar benennen: Standard-CI führt JVM-Tests, Lint und Debug-Assembly aus; Android-Instrumentation benötigt eine separate Geräte-/Emulatorausführung. Links zu Testanweisungen und Phase-6-Finding ergänzen.
- **Verifikation:** Jede CI-Aussage in README/DEBUG-BUILD entspricht exakt den Workflow-Schritten; keine Aussage behauptet Emulator-Tests im Standard-CI.

### DOC-002 – Produktumfang und Projektstatus widersprechen sich zwischen den zentralen Dokumenten

- **Status:** Offen – Dokumentationskonsistenz
- **Priorität:** Mittel
- **Dateien:** README.md; docs/ARCHITECTURE.md; docs/TECHNICAL-SPECIFICATION.md
- **Befund:** README beschreibt Analytics, QR-Code, Sharing und Light Theme als zukünftigen Umfang und sagt EP0–EP6 implementation present. TECHNICAL-SPECIFICATION führt Analytics, Teilen und weitere Funktionen weiterhin als MVP-Kernumfang. ARCHITECTURE und README verwenden unterschiedliche Status-/Scope-Abgrenzungen; README verweist nicht auf EP7.
- **Risiko:** Entwickler und Nutzer können nicht zuverlässig erkennen, welche Funktionen implementiert, geplant, bewusst ausgeschlossen oder noch nicht freigegeben sind.
- **Behebungsplan:** Eine kanonische Feature-Matrix erstellen: Implementiert, teilweise implementiert, geplant, bewusst nicht im MVP. README als Einstieg verwenden; TECHNICAL-SPECIFICATION zwischen aktuellem MVP und Future Scope trennen; EP7 und Auditstatus verlinken. Keine Funktion als vorhanden deklarieren, nur weil sie in einer frühen MVP-Wunschliste steht.
- **Verifikation:** Jede Feature-Aussage ist durch aktuellen Code/Screen oder explizit markierten Future-Scope belegt; Dokumente verwenden identische Statusbegriffe.

### DOC-003 – Statusangaben in Architektur-/Phasendokumenten sind nicht als Snapshot abgegrenzt

- **Status:** Offen – Dokumentationskonsistenz
- **Priorität:** Niedrig
- **Dateien:** docs/ARCHITECTURE.md; docs/EP0-BASELINE.md; docs/EP1-ARCHITECTURE-SPECIFICATION.md; weitere EP-Dokumente
- **Befund:** ARCHITECTURE.md nennt EP6-Implementierung und CI-Abnahme "in Arbeit", obwohl CI Run #213 auf aktuellem main erfolgreich ist. EP0/EP1 sind ausdrücklich historische Baseline-/Abschlussberichte und sollen nicht rückwirkend auf den aktuellen Code umgeschrieben werden. Andere EP-Dokumente enthalten historische CI-Run-IDs und offene Abnahmekriterien, die ohne Snapshot-Datum leicht als aktueller Status missverstanden werden.
- **Risiko:** Falsche Projektstatus-Aussagen und unnötige Verwirrung bei späteren Audits.
- **Behebungsplan:** Aktuelle Statusübersicht an einer zentralen Stelle führen und bei historischen EP-Dokumenten "Status zum Abschlusszeitpunkt" bzw. Snapshot-Datum kenntlich machen. Historische Baseline-Fakten nicht nachträglich verändern. ARCHITECTURE-Status auf aktuellen dokumentierten Stand bringen.
- **Verifikation:** Historische Dokumente bleiben nachvollziehbar; aktuelle Statusübersicht stimmt mit GitHub HEAD, CI und offenen Findings überein.

### DOC-004 – EP-Abnahmekriterien und Release-Restarbeiten sind nicht zentral konsolidiert

- **Status:** Offen – Release-Dokumentationslücke
- **Priorität:** Mittel
- **Dateien:** README.md; docs/EP4-IMPLEMENTATION-PLAN.md; docs/EP5-UX-NAVIGATION.md; docs/EP6-UI-UX-REDESIGN.md; docs/EP7-DIALOG-VALIDATION-NETWORK.md; docs/AUDIT-REPORT.md
- **Befund:** Einzelne EP-Dokumente führen noch offene Instrumentation-/Geräteprüfungen und ältere CI-Statusangaben. README und Audit-Report nennen nicht in einer kompakten Release-Readiness-Übersicht, welche Abnahmen tatsächlich noch offen sind.
- **Risiko:** Ein erfolgreicher Standard-CI-Lauf kann mit vollständiger Produktabnahme verwechselt werden; manuelle Geräteprüfungen und Sicherheits-/UI-Restrisiken geraten aus dem Blick.
- **Behebungsplan:** Aktuelle Release-Readiness-Checkliste mit Verweisen auf Phase 2–7 anlegen. Status pro Prüfung: bestanden (mit Nachweis), offen, nicht anwendbar. JVM-CI, Instrumentation, Samsung-Gerät, manueller DEBUG-Signing-Lauf und Release-Artefakt strikt unterscheiden.
- **Verifikation:** Jede offene Abnahme ist einem Finding/Testfall/Run zugeordnet; keine offenen manuellen Prüfungen werden als bestanden markiert.

### REL-001 – Keine vollständige Release-Artefakt- und Play-Store-Kette dokumentiert/validiert

- **Status:** Offen – Release-Blocker
- **Priorität:** Hoch
- **Dateien:** app/build.gradle.kts; .github/workflows/ci.yml; .github/workflows/debug-build.yml; docs/DEBUG-BUILD.md; fehlende Release-Checkliste
- **Befund:** Es existiert ein manueller signierter DEBUG-APK-Workflow. Im geprüften Repository ist kein separater Release-Build-/AAB-/Release-Signing-/Play-Store-Workflow definiert. app/build.gradle.kts setzt versionCode=1 und versionName="0.1.0". Es gibt keine dokumentierte Release-Versionierungs- und Freigabekette.
- **Risiko:** Ein DEBUG-Artefakt ist kein Release-Nachweis. Release-Konfiguration, App Bundle, Release-Key-Verwahrung, Versionsinkrement, Artefaktprüfung, Datenschutz-/Data-Safety-Angaben und Store-Metadaten könnten erst unmittelbar vor Veröffentlichung auffallen.
- **Behebungsplan:** Release-Anforderungen und Verantwortlichkeiten festlegen; versionCode/versionName-Strategie definieren; Release-Build (APK/AAB) getrennt von DEBUG aufsetzen; Release-Signing ausschließlich über geschützte Secrets/Umgebung; Artefakt-ID/Signatur/Manifest prüfen; Privacy/Data Safety anhand realer Datenflüsse erstellen; Store-Listing, Screenshots, Icon und bekannte Einschränkungen als Checkliste führen. Kein automatischer Store-Upload ohne gesonderte Freigabe.
- **Verifikation:** Reproduzierbarer Release-Build; AAB/APK-Signatur und Package-ID geprüft; Version korrekt; Secrets nicht im Log; Privacy-/Data-Safety-Inhalte fachlich bestätigt; Release-Checkliste vollständig. Bis dahin bleibt Release-Readiness offen.
