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
- **Befund:** State-Management, Request-Koordination, Fehler-Mapping und Operations-Synchronisierung lagen teilweise gemeinsam in den ViewModels.
- **Risiko:** Änderungen werden schwerer isolierbar; steigende Komplexität und Regressionsempfindlichkeit.
- **Umsetzung Phase 7.9 (2026-11-30):** Request-Generationen in `RequestGeneration`, synchrone Operationsreservierung in `ViewModelOperationGate` und Domain-zu-UI-Fehlermapping in `ShortUrlUiErrorMapper` ausgelagert. Beide ViewModels verwenden die Koordinationsbausteine. UI-State und fachliche Use Cases bleiben bewusst in ihren jeweiligen Schichten.
- **Status:** Implementiert; finale CI-Verifikation auf dem finalen Phase-7.9-Commit und manuelle DEBUG-Geräteverifikation ausstehend.
- **Details:** [Phase 7.9 – ARC-004](PHASE-7.9-ARC004-IMPLEMENTATION.md)
- **Abgrenzung:** Keine pauschale ViewModel-Neuarchitektur; WP-06 bleibt separat offen.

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

- **Status:** Behoben – Light-/Dark-Schemes sind auswählbar und werden durch die App-Einstellung gesteuert.
- **Priorität:** Niedrig
- **Datei:** core/designsystem/src/main/java/xyz/maralex/linkpilot/core/designsystem/LinkPilotTheme.kt
- **Befund:** Der ursprüngliche Befund ist durch die Theme-Implementierung behoben: darkTheme wählt LinkPilotDarkColors oder LinkPilotLightColors.
- **Umsetzung Phase 6.2:** Typografie-Hierarchie und zentrale Shape-Tokens ergänzt; Farben bleiben semantisch über MaterialTheme.colorScheme referenziert.
- **Verifikation:** JVM-/Lint-/Build-CI und manuelle Theme-Prüfung auf dem Android-Gerät; Geräteabnahme bleibt erforderlich.


### UI-005 – Wiederkehrende UI-Elemente besitzen keine durchgängige gemeinsame Gestaltung

- **Status:** Teilweise behoben – Phase 6.2 implementiert, CI-/Geräteabnahme offen
- **Priorität:** Mittel
- **Dateien:** `core/designsystem/src/main/java/xyz/maralex/linkpilot/core/designsystem/LinkPilotTheme.kt`, `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotComponents.kt` sowie Short-URL-, Profil- und Settings-Screens
- **Befund:** Cards, Dialoge, Buttons, Typografie, Rundungen und Abstände wurden an mehreren Stellen lokal gestaltet. Dadurch variierten Hierarchie, Touch-Höhe, Oberflächen und Aktionsdarstellung zwischen Screens.
- **Risiko:** Inkonsistente Bedienung und visuelle Qualität; Änderungen müssen mehrfach und uneinheitlich gepflegt werden.
- **Umsetzung Phase 6.2:** Typografie und Shape-Tokens zentralisiert; `LinkPilotCard` und `LinkPilotAlertDialog` ergänzt; Aktionsbuttons und Statusbanner vereinheitlicht. Profil-, Settings- und Short-URL-Oberflächen sowie die Short-URL-Detailansicht auf die gemeinsamen Komponenten umgestellt.
- **Restarbeit:** Weitere Screen-Cards und Eingabefelder im Zuge der Folgephasen schrittweise auf die Basiskomponenten umstellen. First-Run ist Phase 6.3, URL-Preview Phase 6.4 und Allgemein-Tab Phase 6.5.
- **Verifikation:** CI mit JVM-Tests, Lint sowie Debug-/Release-Assembly; danach manuelle Prüfung auf dem Zielgerät für Dark/Light, Dialoggrößen, Touch-Ziele, lange Texte und Scrollverhalten.


## Stabilität & Performance (Phase 5)

### STAB-001 – Profiloperationen sind nicht durchgehend gegen Parallelität geschützt

- **Status:** Teilweise umgesetzt – CI-Verifikation ausstehend
- **Priorität:** Mittel
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesViewModel.kt
- **Befund:** Save reserviert die Profilmutation synchron vor Coroutine-Start; SetActive/Delete verwenden dieselbe Mutation-Sperre. Refreshes besitzen Job-Abbruch und Generation-Guard. Verbindungstests reservieren den sichtbaren Teststatus jetzt ebenfalls synchron, sodass schnelle Doppeltaps keinen zweiten Test starten.
- **Risiko:** Regressionen bei Abbruch und überlappenden Profiloperationen könnten Status oder aktive Profilanzeige inkonsistent hinterlassen.
- **Behebungsplan:** Gemeinsame Reservierung und Freigabe aller Profilmutationen beibehalten; Race-Tests für Save/SetActive und Refresh-Abschlussreihenfolge vervollständigen.
- **Verifikation:** Coroutine-Tests decken doppelte Saves, Save plus SetActive und doppelte Verbindungstests ab. Ein expliziter Test für umgekehrte Refresh-Abschlussreihenfolge bleibt ergänzend erforderlich.

### STAB-002 – Metadatenabfragen besitzen keine Request-Koordination

- **Status:** Implementierung und Regressionstest vorhanden – CI-Verifikation ausstehend
- **Priorität:** Mittel
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt
- **Befund:** Bereits behoben: loadMetadata() bricht den vorherigen Job ab, verwendet eine Generation und prüft aktive Profil-ID sowie den aktuellen Screen-Profilzustand vor Veröffentlichung. Metadatenrequests verändern den Listen-Loading-State nicht.
- **Risiko:** Regressionen könnten bei Profilwechseln alte Domains/Tags veröffentlichen.
- **Verifikation:** newerMetadataRequestWinsWhenOlderRequestCompletesLate prüft, dass eine verspätete Antwort von Profil A die neueren Metadaten von Profil B nicht überschreibt.

### STAB-003 – Default-Domain-Filter lädt unbeschränkt alle API-Seiten

- **Status:** Implementierung und Regressionstest vorhanden – CI-Verifikation ausstehend
- **Priorität:** Hoch
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt
- **Befund:** Im aktuellen Code wird der Shlink-v3-Filter `domain=DEFAULT` verwendet und die gewünschte UI-Seite serverseitig geladen. Es findet keine sequenzielle Vollabfrage aller Seiten mehr statt.
- **Risiko:** Ein späterer Rückfall auf lokale Vollabfrage würde Request-Anzahl und Speicherverbrauch mit dem gesamten Instanzbestand skalieren lassen.
- **Verifikation:** defaultDomainFilterIncludesShortUrlsWithoutExplicitDomain prüft den DEFAULT-Filter und das paginierte Ergebnis. Große Datenmengen/Request-Limits bleiben als ergänzende Messung offen.

### STAB-004 – Suchanfragen werden bei jeder Texteingabe ausgelöst

- **Status:** Implementiert; CI #400 deckte einen zusätzlichen State-Reset-Fehler auf, Korrektur committed; erneute CI-Verifikation ausstehend
- **Priorität:** Mittel
- **Dateien:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt; app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt; app/src/test/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModelTest.kt
- **Befund:** Die ViewModel-Suche aktualisiert den sichtbaren Suchtext sofort und startet die Abfrage erst nach 350 ms ohne weitere Eingabe. Ein neuer Suchbegriff bricht den vorherigen Debounce-Job ab; Domain-/Tag-Filter bleiben unmittelbar. Beim ersten Laden wurde der UI-State bei Profilinitialisierung jedoch vollständig zurückgesetzt, wodurch der gerade eingegebene Suchbegriff verloren ging.
- **Risiko:** Ohne Erhalt der Filter wird die erste verzögerte Suchabfrage ungefiltert ausgeführt und liefert ein Ergebnis, das nicht der sichtbaren Suche entspricht.
- **Umsetzung:** Beim Profilwechsel werden profilbezogene Daten zurückgesetzt, aber Suchbegriff, Domain- und Tag-Filter aus dem vorherigen State übernommen.
- **Verifikation:** rapidSearchInputIsDebouncedToTheLatestQuery prüft mehrere schnelle Eingaben, genau eine Abfrage und den zuletzt eingegebenen Suchbegriff. CI #400 zeigte `expected: link, actual: empty`; erneuter CI-Lauf nach Korrektur erforderlich.

### STAB-005 – OkHttp-/Retrofit-Client wird pro API-Aufruf neu erstellt

- **Status:** Implementiert – CI-Verifikation und dedizierte Cache-Tests ausstehend
- **Priorität:** Mittel
- **Datei:** core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt
- **Befund:** API-Service und OkHttpClient werden pro Profilkonfiguration wiederverwendet. Base-URL und SHA-256-Fingerprint des API-Keys werden verglichen; bei Änderung wird der Service ersetzt. Der Cache hält keinen zusätzlichen Klartext-Key als Vergleichsschlüssel; der Interceptor benötigt den Key zur Authentifizierung.
- **Risiko:** Falsche Profilisolation oder veraltete Credentials bei fehlerhafter Cache-Invalidierung.
- **Verifikation:** Profilwechsel und Credential-/URL-Änderungen müssen durch Data-Layer-Tests abgesichert werden. Diese Tests sind noch offen.

### STAB-006 – URL-Vorschau-Lifecycle und Cacheverhalten sind nicht automatisiert abgesichert

- **Status:** Renderer nachgebessert; physische Geräteverifikation bleibt offen
- **Priorität:** Niedrig
- **Datei:** app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt; app/src/main/java/xyz/maralex/linkpilot/ui/UrlPreviewCachePolicy.kt
- **Befund:** Preview-Renderer nutzt Semaphore(1), ein 12-Sekunden-Gesamtzeitlimit inklusive Warteschlange, an Activity-Window angehängte Offscreen-WebView mit Offscreen-Prerasterization, Visual-State-Callback, Software-Layer, Cancellation-Dispose, WebView.destroy(), 7-Tage-TTL und 40-MiB-Pruning. TTL- und Pruning-Entscheidungen wurden in eine reine Policy extrahiert und erhalten JVM-Regressionstests.
- **Risiko:** WebView-spezifische Regressionen bei Timeout, Cancellation und Dispose können ohne Geräteprüfung nicht vollständig durch JVM-Tests ausgeschlossen werden.
- **Behebungsplan:** Cache-Policy-Tests für TTL und Pruning ausführen; Lifecycle-Pfade weiterhin auf echtem Gerät manuell prüfen. Keine Android-Instrumentation-/Emulator-Tests gemäß Projektvorgabe.
- **Verifikation:** UrlPreviewCachePolicyTest deckt Ablaufzeit, zukünftige Zeitstempel, älteste zuerst zu löschende Dateien und Größenlimit ab. WebView-Timeout/Cancellation/Dispose bleiben manuelle Abnahmepunkte.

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


## Localization (Phase 6.1)

### LOC-001 – Settings referenziert nicht vorhandene Locale-Keys

- **Status:** Korrektur implementiert; JVM-/CI-Verifikation ausstehend
- **Priorität:** Hoch
- **Betroffene Dateien:** `app/src/main/assets/locales/{de,en}/settings.json`, `navigation.json`, `app/src/main/java/xyz/maralex/linkpilot/ui/SettingsScreen.kt`
- **Befund:** Der Settings-Screen fragte `settings.title`, `settings.appearance`, `settings.language`, `settings.about`, `actions.selected` und `language.*` ab, obwohl die Kataloge andere Pfade enthielten. Dadurch wurden die Schlüsseltexte direkt angezeigt.
- **Umsetzung:** Fehlende Settings-Titel und Navigation-Footer-Einträge ergänzt; Tab-Referenzen auf vorhandene Titel-Keys korrigiert; Common-Keys mit dem `common.`-Namespace referenziert.
- **Verifikation:** Beide Sprachen enthalten nach der Korrektur jeweils 217 Keys mit identischer Struktur. Statischer Abgleich der String-Lookups in den geprüften Compose-Screens ergab keine fehlenden Keys.
- **Restprüfung:** Dynamische/indirekte Lookup-Pfade, alle weiteren UI-Texte und Geräteverhalten werden in den Folgeprüfungen weiter kontrolliert.

### LOC-002 – Fehlende Übersetzungen fallen als technische Keys in der UI auf

- **Status:** Fallback implementiert; CI-Verifikation ausstehend
- **Priorität:** Mittel
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/LocaleStrings.kt`
- **Befund:** Bei einem fehlenden Key gab `LocaleStrings.get` den technischen Key zurück. Das machte Katalog-/Code-Abweichungen unmittelbar sichtbar, statt eine verfügbare Übersetzung der anderen unterstützten Sprache zu verwenden.
- **Umsetzung:** Der Locale-Loader lädt zunächst den jeweils anderen unterstützten Sprachkatalog als Fallback und überschreibt anschließend mit der gewählten Sprache. Unbekannte Sprachcodes werden auf Deutsch normalisiert.
- **Verifikation:** Statischer Key-Abgleich und JSON-Parität; Laufzeit-/CI-Verifikation steht aus.


## UI-005 – Dark-Surfaces und Dialogkontrast (2026-11-28)

- **Priorität:** Hoch
- **Status:** Korrektur implementiert; CI- und Geräteabnahme offen.
- **Befund:** Die Dark-Palette verwendete eine petrolfarbene Surface (`#101C2A`) und SurfaceVariant (`#172638`). Die gemeinsame Dialogkomponente nutzte zusätzlich 4 dp Tonal Elevation, wodurch Material 3 die Akzentfarbe in die Dialogoberfläche mischen konnte. Die URL-Detailansicht nutzte eine grün/türkise Primary-Container-Fläche als prominente Informationskarte.
- **Risiko:** Dialoge weichen vom appweiten Navy-Blue-Design ab; Texte und Informationsgruppen weisen auf kleinen Displays unzureichende visuelle Trennung und Lesbarkeit auf.
- **Korrektur:** Dark-Scheme auf Navy Blue umgestellt (`#050C18` Background, `#0B1728` Surface, `#11243A` SurfaceVariant); SurfaceTint neutralisiert; gemeinsame Dialoge auf 0 dp Tonal Elevation gesetzt; Textfarben auf kontrastreiche On-Surface-Rollen vereinheitlicht. URL-Details verwenden Navy-Surface-Gruppen, auswählbare URLs und eine klare Informationshierarchie.
- **Verifikation:** CI nach den Korrekturcommits; manuelle Dark-Mode-Abnahme auf realem Android-Gerät bleibt erforderlich.
- **Root Cause der grünen CI:** Standard-CI prüft JVM-Tests, Lint und Build-Assembly, nicht die tatsächliche visuelle Darstellung und Farbkontraste.


## VAL-001 – Server-URLs ohne Domain-Endung (2026-11-29)

- **Priorität:** Hoch
- **Status:** Implementiert; CI-Verifikation ausstehend.
- **Befund:** Die Eingabeprüfung verlangte HTTPS, akzeptierte aber Hostnamen ohne Domain-Endung (z. B. `https://shlink`).
- **Risiko:** Ungültige oder nicht auflösbare Serveradressen konnten bis zum Verbindungstest gelangen und erzeugten erst dort einen DNS-Fehler.
- **Korrektur:** `ConnectionProfileValidator` verlangt jetzt einen Hostnamen mit mindestens zwei gültigen Labels und einer mindestens zweistelligen alphabetischen Domain-Endung. Dieselbe zentrale Validierung wird im First-Run, im Instanz-Manager und beim tatsächlichen Speichern verwendet. Ungültige Eingaben zeigen direkt am Feld einen lokalisierten Fehler.
- **Regressionstests:** Hostnamen ohne Endung werden abgewiesen; vollständige Domainnamen einschließlich mehrteiliger Endungen werden akzeptiert.


## UI-006 – Konfigurierbare Short-URL-Darstellung und Pagination (2026-11-29)

- **Priorität:** Mittel
- **Status:** Implementiert; CI-Verifikation ausstehend.
- **Anforderung:** Nutzer können zwischen Karten- und Listenansicht wechseln, Website-Previews deaktivieren und die Seitengröße festlegen.
- **Korrektur:** Neue instanzübergreifende Einstellungen im Tab Allgemein. DataStore speichert Layout, Preview-Schalter und Seitengröße. Zulässige Seitengrößen sind 10, 20, 50 und 100. Die Listenansicht startet keine Preview-WebViews. Die Kartenansicht respektiert den Preview-Schalter. Die gewählte Seitengröße wird in den Shlink-API-Request übernommen.
- **Pagination:** Zurück-/Weiter-Steuerung wird ausschließlich bei `pagesCount > 1` angezeigt.
- **Regressionstests:** ViewModel testet Seitengrößen-Übernahme, Rückkehr auf Seite 1 und Fallback bei ungültigen Werten. Settings-Model testet erlaubte Seitengrößen und unbekannte Layoutwerte.

## Phase 7.1 – Release-Readiness-Architektur-Findings (2026-11-29)

Die vollständige Baseline, Codeinventur, Risiken, positive Kontrollen und Maßnahmen stehen in [RELEASE-READINESS-AUDIT.md](RELEASE-READINESS-AUDIT.md).

| ID | Priorität | Befund | Status |
| --- | --- | --- | --- |
| ARCH-701 | Hoch | `ShortUrlsScreen.kt` bündelte UI, Dialoge und WebView-Preview-/Cache-Infrastruktur | Phase 7.10/7.11 umgesetzt; CI #584/#585 erfolgreich; manuelle Preview-Geräteabnahme ausstehend |
| ARCH-702 | Mittel | `LinkPilotApp.kt` (422 Zeilen) bündelt Navigation, Drawer und Routing | Offen – Refactoring-Plan |
| DATA-701 | Hoch | `RetrofitShortUrlRepository.kt` (347 Zeilen) bündelt Transport, Auth, Fehler- und JSON-Mapping | Offen – Refactoring-Plan |
| ARCH-703 | Niedrig/Mittel | Manuelles Dependency-Wiring in `MainActivity.kt` | Beobachten / AppContainer prüfen |
| SEC-701 | Hoch | Preview-WebView aktiviert JavaScript, Dokumentation behauptet das Gegenteil | Phase 7.2 – Security Review |
| REL-701 | Hoch | DEBUG und Release verwenden denselben Signaturschlüssel | Phase 7.2/7.4 – Release-Blocker-Prüfung |
| CI-701 | Mittel | GitHub Actions verwenden bewegliche Versions-Tags statt Commit-SHAs | Phase 7.4 |
| DOC-701 | Mittel | Technische Spezifikation und aktueller Produktumfang weichen voneinander ab | Phase 7.5 |

Phase 7.1 war read-only für Produktivcode. ARCH-701 wurde in Phase 7.10 strukturell umgesetzt und in Phase 7.11 in einzelne Composable-Dateien aufgeteilt. CI #584 und #585 sind erfolgreich; die manuelle Preview-Geräteabnahme bleibt offen. Details: [Phase 7.10 – ARCH-701](PHASE-7.10-WP06-ARCH701.md), [Phase 7.11 – Einzeldateien für UI-Komponenten](PHASE-7.11-WP06-ARCH701-COMPONENT-FILES.md). ARCH-702 und DATA-701 bleiben offen.

## Phase 7.2 – Security-/Privacy-Findings (2026-11-29)

Vollständiger Bericht: [SECURITY-PRIVACY-AUDIT.md](SECURITY-PRIVACY-AUDIT.md).

| ID | Priorität | Befund | Status |
| --- | --- | --- | --- |
| SEC-701 | Hoch | Preview-WebView führt JavaScript und DOM Storage aus; externe Zielseiten und Subressourcen werden geladen | Offen – Preview-Bedrohungsmodell |
| SEC-702 | Mittel/Hoch | Cookies und Web Storage werden nicht explizit isoliert oder gelöscht | Offen – zustandslose Preview prüfen |
| SEC-703 | Mittel | Preview-Snapshots werden konservativ nur für Origin-Root-URLs ohne sensible URL-Bestandteile persistiert; Redirect-Ziel und Cache-Migration werden geprüft | Teilweise behoben – CI und manuelle Geräteabnahme aus Phase 7.14 offen |
| SEC-704 | Mittel | Retrofit-Interceptor hält API-Key im In-Memory-Service-Cache; Profil-Löschung invalidiert diesen Cache nicht unmittelbar | Offen – Credential-Cache invalidieren |
| SEC-705 | Niedrig | First-Run-API-Key wird nicht explizit aus Compose-State geleert | Offen – Eingabewert beim Verlassen leeren |
| SEC-706 | Mittel | Vollständiger Git-History-Secret-Scan mit Gitleaks 8.24.2: 0 Treffer auf vollständiger Historie/all refs | Verifiziert – Phase 7.13; keine Rotation erforderlich |
| REL-701 | Akzeptiert | Gemeinsamer DEBUG-/Release-Keystore | Bewusste Nutzerentscheidung; keine Änderung ohne neue Freigabe |

**REL-701 ist ausdrücklich keine Umsetzungsaufgabe:** Der Nutzer hat am 2026-11-29 bestätigt, dass der gemeinsame Keystore unverändert bleiben soll.

## Phase 7.3 – Codequalität und Struktur (2026-11-29)

Vollbericht: [CODE-QUALITY-STRUCTURE-AUDIT.md](CODE-QUALITY-STRUCTURE-AUDIT.md).

| ID | Priorität | Befund | Status |
| --- | --- | --- | --- |
| ARCH-701 | Hoch | `ShortUrlsScreen.kt` bündelt Screen, Dialoge, WebView-Renderer und Cache | Offen – Refactoring-Plan |
| ARCH-702 | Mittel | `LinkPilotApp.kt` bündelt Navigation, Drawer, Routing, Dashboard und Connectivity | Offen – Refactoring-Plan |
| DATA-701 | Hoch | `RetrofitShortUrlRepository.kt` bündelt API-Transport, Client-Cache, Fehler- und JSON-Mapping | Offen – Refactoring-Plan |
| ARCH-703 | Niedrig/Mittel | Manuelles Dependency-Wiring in `MainActivity.kt` | Beobachten; kleiner AppContainer bei Wachstum |
| ARCH-704 | Hoch | `ShortUrlsViewModel` importiert `ShlinkApiException` aus `:core:data` | Offen – Domain-Fehlervertrag |
| ARCH-705 | Mittel | Generische UI-Komponenten liegen im App-Modul statt im Designsystem | Offen – Komponenten auf App-Abhängigkeiten prüfen |
| CODE-701 | Niedrig | Doppelte/ungenutzte Imports und doppelte responsive Header-Inhalte | Offen – zusammen mit ARCH-701 |

**Baseline:** `45811dbaf35836b8cfbbf37019c7238de73a63e3`; 134 Git-Tree-Dateien, 52 Kotlin-Dateien (39 Produktion, 13 Tests), vier Gradle-Module.

**Status:** Statische Analyse und Dokumentation abgeschlossen. Keine Produktivcodeänderungen. Allgemeine UI-Instrumentationstests wurden nicht eingesetzt; eng begrenzte Android-Keystore-Instrumentationstests werden in Phase 7.15 ergänzt. Aktuelle CI-Runs waren zum Prüfzeitpunkt noch pending/in progress; kein grüner Abschluss wird behauptet.

**Refactoring-Freigabe:** Nicht enthalten. Jedes Umsetzungspaket benötigt eine separate Freigabe. REL-701 bleibt ausdrücklich unverändert.


## Phase 7.4 – CI/CD und Release-Infrastruktur (2026-11-29)

Vollbericht: [CI-CD-RELEASE-AUDIT.md](CI-CD-RELEASE-AUDIT.md).

| ID | Priorität | Befund | Status |
| --- | --- | --- | --- |
| CI-701 | Mittel | GitHub Actions verwenden bewegliche Versions-Tags statt Commit-SHAs | Offen – SHA-Pinning |
| CI-702 | Mittel | Testreport-Upload erfasst nur `app/build`, nicht die Core-Modul-Reports | Offen – Upload-Pfade erweitern |
| CI-703 | Mittel | Keine Gradle Dependency-Lockfiles und keine Verification-Metadata | Offen – Locking/Verification |
| CI-704 | Mittel | `main` meldet `protected: false`; erforderliche CI-Gates sind nicht nachgewiesen | Offen – Release-Gate für exakten Commit definieren, keine PR-Pflicht |
| REL-702 | Mittel | Release-Signatur wird nicht gegen erwarteten Zertifikats-Fingerprint geprüft | Offen – Fingerprint-Verifikation |
| REL-703 | Niedrig | `build_note`-Inputs in DEBUG-/Release-Workflows werden nicht verwendet | Offen – Metadaten dokumentieren oder Input entfernen |

**CI-Nachweis:** Android CI #504 auf `a96dba7` erfolgreich (JVM-Tests, Lint, DEBUG-/Release-Assembly und Report-Upload). Manual Debug APK #18 auf `b83211b` erfolgreich; älterer Commit. Kein erfolgreicher Manual-Release-APK-Lauf im geprüften Actions-Verlauf nachgewiesen.

**Positive Kontrollen:** Minimalberechtigungen `contents: read`, manuelle getrennte DEBUG-/Release-Workflows, temporäre Keystore-Dateien werden bereinigt, APK-Signatur und Paket-ID werden geprüft, Release-SHA-256 wird erzeugt, Gradle-Wrapper-Distribution ist per SHA-256 abgesichert.

**REL-701 bleibt unverändert:** gemeinsamer DEBUG-/Release-Keystore ist eine bewusste Nutzerentscheidung. Keine Änderung oder Trennung. Keine Workflow-/Gradle-/Secret-Änderungen in Phase 7.4.


## Phase 7.5 – Zentraler Crosswalk und konsolidierte Maßnahmenpakete (2026-11-29)

Zentrale Planungsquelle: [RELEASE-1.0.0-REMEDIATION-PLAN.md](RELEASE-1.0.0-REMEDIATION-PLAN.md). Die Original-Findings und historischen Formulierungen bleiben erhalten. Überschneidungen werden über Work Packages verbunden, nicht durch Löschen oder stilles Umnummerieren.

### Ergänzende Phase-7-Findings aus den Einzelberichten

| ID / Quelle | Priorität | Finding | Zentralpaket | Status |
| --- | --- | --- | --- | --- |
| ARCH-701 (7.1/7.3) | Hoch | ShortUrlsScreen bündelt UI und Preview-Infrastruktur | WP-06 | Offen |
| ARCH-702 (7.1/7.3) | Mittel | LinkPilotApp bündelt Navigation und App-Shell | WP-06 | Offen |
| DATA-701 (7.1/7.3) | Hoch | RetrofitShortUrlRepository bündelt Transport, Cache und Mapping | WP-04/WP-06 | Offen |
| ARCH-703 (7.1/7.3) | Niedrig/Mittel | Manuelles Dependency-Wiring in MainActivity | WP-10 | Beobachten; keine DI-Framework-Einführung |
| SEC-701 (7.1/7.2) | Hoch | WebView-JavaScript-Konfiguration, widersprüchliche Dokumentation und externe Preview-Angriffsfläche | WP-01 | Security-Entscheidung und Nachweise offen |
| SEC-702/703 (7.2) | Mittel–Hoch/Mittel | Preview-Cookies/DOM-Storage und lokaler Preview-Cache | WP-01 | Offen |
| SEC-704/705/706 (7.2) | Mittel/Niedrig/Mittel | In-Memory-Credential-Lebensdauer, First-Run-State, Git-History-Secret-Scan | WP-02 | SEC-706 verifiziert; SEC-704/705 separat bewertet |
| REL-701 (7.1/7.2) | Hoch, Risiko akzeptiert | Gemeinsamer DEBUG-/Release-Keystore | Akzeptiert | **Unverändert; kein Behebungsauftrag** |
| CI-701 (7.1/7.4) | Mittel | Bewegliche GitHub-Actions-Tags statt Commit-SHAs | WP-07 | Offen |
| DOC-701 (7.1) | Mittel | Technische Spezifikation beschreibt teilweise nicht implementierte Funktionen als MVP/Kernumfang | WP-09 | Offen |
| ARCH-704 (7.3) | Hoch | ViewModel importiert konkrete Data-Layer-Exception | WP-05 | Offen |
| ARCH-705 (7.3) | Mittel | Generische UI-Komponenten liegen außerhalb des Designsystem-Moduls | WP-06 | Offen |
| CODE-701 (7.3) | Niedrig | Import- und kleine Duplikatbereinigung | WP-06 | Offen; mit ARCH-701 |
| CI-702/703/704 (7.4) | Mittel | Core-Testreports fehlen; Dependency Locking/Verification fehlt; Main-CI-Gate für exakten Commit nicht nachgewiesen | WP-07 | Offen |
| REL-702 (7.4) | Mittel | Release-Signatur wird nicht gegen erwarteten Zertifikats-Fingerprint geprüft | WP-08 | Offen |
| REL-703 (7.4) | Niedrig | Build-Note-Eingabe wird nicht in Artefaktmetadaten übernommen | WP-07 | Offen |

**ID-Hinweis:** SEC-701 und CI-701 werden in mehreren Phasen mit erweitertem Prüfkontext wiederverwendet. SEC-701 wurde in Phase 7.2 fachlich erweitert; CI-701 bezeichnet in 7.1 und 7.4 dieselbe Supply-Chain-Root-Cause. Originalberichte sind maßgeblich für den jeweiligen Detailbefund. Im zentralen Plan werden diese Punkte über WP-01 bzw. WP-07 konsolidiert.

### Zentrale Maßnahmenpakete

| Paket | Priorität | Finding-Gruppen | Abnahmekern |
| --- | --- | --- | --- |
| WP-01 Preview-Sicherheit und lokale Preview-Daten | P0 | SEC-701/702/703, STAB-006 | WebView-Policy, Cookies/Storage, Cache-Lebensdauer/-Bereinigung, manuelle Geräteprüfung |
| WP-02 Credential-Lifecycle und Secret-Assurance | P0 | SEC-001/002/003, SEC-704/705/706, REL-701 | JVM-Regressionen, manuelle Vault-/Profiltests, History-Scan; REL-701 bleibt akzeptiert |
| WP-03 API-Vertrag, Mapping und Domain-Validierung | P0 | API-001 bis API-006, ARC-005, STAB-003, VAL-001 | Shlink-Vertrag, Pagination, striktes Mapping, Validierung und MockWebServer-Regressionen |
| WP-04 Profil-/Request-Races und Client-Cache | P0 | ARC-002/003/006, STAB-001/002/005, DATA-701 | Profilisolation, Generation Guards, Serialisierung, Cache-Invalidierung |
| WP-05 Fehlergrenzen und Schichtenarchitektur | P1 | ARC-001/004/005, ARCH-704, API-004 | Domain-Fehlervertrag; keine Data-Imports/HTTP-Status-Verzweigungen im ViewModel |
| WP-06 Verantwortlichkeiten und modulare Struktur | P1 | ARCH-701/702/705, DATA-701, CODE-701, ARC-006/008 | Inkrementelle Aufteilung mit unverändertem Nutzerverhalten |
| WP-07 CI-Supply-Chain und Build-Nachvollziehbarkeit | P1 | CI-701 bis CI-704, TEST-003/004/005, REL-703 | Action-SHAs, Dependency Verification, Modulreports, exact-SHA CI-Nachweis |
| WP-08 Release-Artefakt, Signatur und Version 1.0.0 | P0 | REL-001, REL-702, TEST-003, P0.6 | Signierter APK-Build, Zertifikats-Fingerprint, SHA-256, Installation/Upgrade |
| WP-09 Produktumfang, UX und Assets | P1 | DOC-001/002/003/004/701, UI-001/002/003/004/005, LOC-001/002 | Konsistente Scope-Matrix, Lokalisierung, Assets, manuelle UI-Abnahme |
| WP-10 Optionale Wartbarkeit und Qualitätsmetriken | P2 | ARCH-703, TEST-005, restliche API-006-Abdeckung | Nur bei messbarem Nutzen; keine unnötigen Frameworks |

### Explizite Test- und Signing-Grenzen

- TEST-001 wird nicht durch Emulator-/Instrumentation-Jobs umgesetzt. Die Projektstrategie bleibt JVM-Tests plus manuelle Tests auf realer Hardware.
- TEST-004 bleibt ein separater manueller DEBUG-Workflow. Signing-Secrets gehören nicht in die Standard-CI.
- UI-003 ist ohne Compose-Instrumentation zu behandeln: JVM-seitige State-/ViewModel-Tests und manuelle Geräteprüfung.
- REL-701 ist eine ausdrücklich akzeptierte Entscheidung. Kein getrenntes Debug-/Release-Keystore-Setup, keine Umbenennung der vier `LINKPILOT_*` Secrets.
- CI-704 darf keine PR-Pflicht erzeugen. Das Release-Gate verlangt einen erfolgreichen CI-Lauf für exakt den finalen Release-Commit-SHA.
- UI-004 ist laut vorhandenem Finding-Status behoben; verbleibende visuelle Abnahme ist WP-09, keine erneute Theme-Implementierung.

Vollständige Prioritäten, Scope-Matrix, Abhängigkeiten und Release-1.0.0-Abnahmeliste: [RELEASE-1.0.0-REMEDIATION-PLAN.md](RELEASE-1.0.0-REMEDIATION-PLAN.md).


## Phase 7.6 – P0-Remediation-Status (2026-11-29)

- **SEC-701:** JavaScript, DOM Storage und Database Storage deaktiviert; Cookie-Annahme deaktiviert, Cookies/WebView-Cache/Verlauf beim Teardown bereinigt. Manuelle Preview-/Redirect-/Netzwerkprüfung offen.
- **SEC-702:** Cookie- und DOM-Storage-Risiko technisch reduziert; Geräteprüfung offen.
- **SEC-703:** Phase 7.14 abgeschlossen: Persistenz nur für HTTP(S)-Origin-Root-URLs ohne Userinfo, Query, Fragment oder Pfad; finale Redirect-URL wird geprüft; Policy-Versionmarker entfernt alte Cache-Dateien. JVM-Regeltest vorhanden, Android CI #596 erfolgreich, manuelle Geräteabnahme vom Maintainer bestätigt.
- **SEC-704:** Technische Korrektur implementiert – Profil-Save/Delete invalidiert den Retrofit-Service, bricht laufende Calls ab und leert den Connection-Pool; Generation-Guard schützt vor Cache-Neubefüllung aus veraltetem Setup. JVM-Tests ergänzt, CI-Verifikation offen.
- **SEC-705:** First-Run-API-Key-State wird bei Erfolg und Dispose explizit geleert.
- **SEC-706:** Verifiziert in Phase 7.13 – Gitleaks 8.24.2, vollständige Historie/all refs, 0 Treffer; keine Rotation erforderlich. Nachweis: [Phase 7.13 – Secret Scan](PHASE-7.13-SECRET-SCAN.md).
- **API-001:** Server-seitiger `domain=DEFAULT`-Filter und Pagination sind vorhanden; Regressionstest prüft einen einzelnen paginierten Request.
- **API-002:** Shlink-v3-Tags-Pagination implementiert (`page`, `itemsPerPage=100`); JVM-MockWebServer-Test für mehrere Seiten ergänzt.
- **WP-04:** Profilbezogene Cache-Invalidierung und JVM-Regressionstest ergänzt; deterministische Tests für umgekehrte Refresh-Abschlussreihenfolge und verspätete Antworten über Profilwechsel bleiben offen.

Details und Abnahmekriterien: [Phase 7.6 P0-Remediation](PHASE-7.6-P0-REMEDIATION.md).


## Phase 7.8 – Statusnachtrag zu WP-05 (2026-11-29)

- **ARC-001 / ARCH-704:** Implementierung erfolgt. `ShortUrlsViewModel` verwendet den transportneutralen `ShortUrlException`-/`ShortUrlFailureReason`-Vertrag aus `:core:domain`; der direkte Import von `ShlinkApiException` und HTTP-Status-Verzweigungen im ViewModel wurden entfernt. Der Data-Layer ordnet Shlink-HTTP-Statuscodes den Domain-Kategorien zu. Regressionstests decken 401/403/404/409/422/429/503/400/418 und das UI-Mapping ab. CI-Abnahme steht aus.
- **ARC-005 / API-004:** Domain-Validierung deckt weiterhin absolute HTTP(S)-URLs, Host und Userinfo ab und prüft zusätzlich den Portbereich. Update-Zieladressen werden nach erfolgreicher Validierung normalisiert an das Repository übergeben. Neue Domain-Tests sichern Normalisierung und ungültige Ports ab. Das schließt nicht automatisch weitere, noch nicht spezifizierte fachliche Update-Regeln.
- **ARC-004:** Bleibt offen. Es wurde keine pauschale ViewModel-Aufteilung vorgenommen; weitere Extraktion erfolgt nur bei konkretem Bedarf und separater Maßnahme.
- Details und Commitfolge: [Phase 7.8 WP-05](PHASE-7.8-WP05-IMPLEMENTATION.md).
