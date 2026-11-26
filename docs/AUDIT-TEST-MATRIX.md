# LinkPilot – Audit-Testmatrix

**Stand:** 2026-11-26  
**Status:** Teilweise implementiert. Unit-Tests sind Bestandteil der CI; Android-Instrumentationstests wurden ergänzt, aber noch nicht ausgeführt.

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| ARC-001 | HTTP 401/403/404/409/422/429/5xx | Domain-/App-Fehler korrekt gemappt; ViewModel kennt Data-Exception nicht | Unit |
| ARC-001 | unbekannter API-/Transportfehler | generischer, sicherer UI-Fehler ohne Implementierungsdetails | Unit |
| ARC-002 | zwei Save-Aufrufe unmittelbar nacheinander | genau ein Test- und Save-Vorgang | Coroutine Unit |
| ARC-002 | Save schlägt fehl oder wird abgebrochen | Saving-Lock wird freigegeben | Coroutine Unit |
| ARC-003 | Profil A Request langsam, danach Profil B aktiv | verspätete A-Antwort überschreibt B-State nicht | Coroutine Unit |
| ARC-003 | Metadaten-Requests schnell nacheinander | nur aktuellste Generation aktualisiert State | Coroutine Unit |
| ARC-005 | gültige HTTP-/HTTPS-Ziel-URL | Domain-Use-Case akzeptiert Eingabe | Domain Unit |
| ARC-005 | fehlendes Schema/Host, ungültige URI, javascript:/file: | Domain-Use-Case lehnt Eingabe ab | Domain Unit |
| ARC-006 | wiederholte Requests desselben Profils | Client-/Service-Wiederverwendung | Data Unit |
| ARC-006 | verschiedene Profile mit unterschiedlichen API-Keys | Header bleiben strikt profilgebunden | MockWebServer |
| ARC-006 | Key-/URL-Update oder Profil-Löschung | Cache wird invalidiert; alte Credentials nicht weiterverwendet | Data Unit |
| ARC-007 | Theme-API | Parameter und tatsächliches Scheme stimmen überein | Unit/Compose |
| ARC-008 | Ressourcenprüfung | alle sichtbaren UI-Texte in Deutsch und Englisch vorhanden | Build/Static |
| SEC-001 | ungültiges Base64 | kontrollierter CredentialUnavailableException | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | Payload kürzer/gleich IV-Länge | kontrollierter CredentialUnavailableException | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | falsche Profil-ID/AAD oder veränderter GCM-Tag | Entschlüsselung schlägt kontrolliert fehl | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | gültiger Ciphertext | Roundtrip liefert exakt ursprünglichen Key | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-002 | State-Holder nach Secret-Eingabe leeren | State enthält anschließend leeren String | Unit – ergänzt |
| SEC-002 | Editor-Abbruch und erfolgreicher Save schließen | zentrale Close-Funktion leert vor Dialog-Schluss | Code Review; Gerätetest ausstehend |
| SEC-003 | Profil speichern/lesen/löschen | Secret wird korrekt verschlüsselt, erhalten bzw. entfernt | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-003 | fehlender Keystore-Key | CredentialUnavailableException, kein Crash | Manuell/Instrumentation – offen |
| Security | HTTP/cleartext-Profil | Profilvalidierung lehnt ab | Domain Unit |
| Security | Redirect-Antwort des Servers | Client folgt Redirect nicht; API-Key wird nicht weitergeleitet | MockWebServer |
| Security | Health-Check | kein API-Key-Header am Health-Endpunkt | MockWebServer |
| Security | Backup-Konfiguration | keine App-Daten werden durch Android Auto Backup gesichert | Manifest/Device |
| Security | WebView-Vorschau | keine Datei-/Content-Zugriffe, kein Mixed Content, keine JS-Bridge, nur HTTP(S)-Top-Level-Navigation | Code Review/Device |
| Phase 3 | Paging und Filterkombinationen | korrekte Datenmenge/Reihenfolge/Seitenmetadaten | MockWebServer |
| Phase 3 | fehlerhafte/partielle JSON-Antwort | kontrollierter Fehler, keine App-Abstürze | MockWebServer |
| Phase 5 | Profilwechsel während Request/Mutation | kein Cross-Profile-State oder Credential-Leak | Coroutine/MockWebServer |
| Phase 6 | CI Pipeline | `./gradlew --no-daemon test lint assembleDebug` erfolgreich | GitHub Actions |
| Phase 6 | Instrumentation | Keystore-/UI-Sonderfälle auf echtem Gerät | Manuell |

## Ausführungsregeln

- Tests werden erst nach Implementierungsfreigabe als umgesetzt markiert.
- CI-Tests sind von manuellen Gerätetests zu unterscheiden.
- Fehlgeschlagene Tests erzeugen Findings oder blockieren die Schließung des zugehörigen Findings.
- Keine Emulator-Pflicht in der bestehenden CI-Strategie.
undefined

## Phase 3 – Shlink API & Datenintegrität

| Finding | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| API-001 | Default-Domain-Ergebnis über mehrere API-Seiten | korrekte gefilterte Daten und Pagination | MockWebServer/ViewModel |
| API-001 | sehr großer Datenbestand | begrenzte Request-Anzahl und Speicherstrategie; kein unbeschränktes Laden pro UI-Seite | MockWebServer |
| API-001 | Serverbestand ändert sich zwischen Seiten | definierter, dokumentierter Umgang ohne stillschweigende falsche Seitenmetadaten | MockWebServer |
| API-001 | Profilwechsel oder Cancellation während Default-Domain-Abfrage | alte Abfrage wird abgebrochen/ignoriert; kein Cross-Profile-State | Coroutine Unit |
| API-002 | Tags über mehrere API-Seiten | alle Tags gemäß Vertrag werden zurückgegeben | MockWebServer |
| API-002 | Fehler beim Abruf einer Folgeseite | kontrollierter Fehler statt unvollständiger stiller Liste | MockWebServer |
| API-003 | Pflichtfeld fehlt oder hat falschen JSON-Typ | kontrollierter Mapping-Fehler | MockWebServer |
| API-003 | optionales Feld ist null/nicht vorhanden | vertraglich definierter Default/null-Wert | MockWebServer |
| API-003 | unbekannte zusätzliche Felder | Antwort bleibt vorwärtskompatibel parsebar | MockWebServer |
| API-004 | gültige und ungültige Ziel-URLs | Domain-Regeln werden unabhängig von UI durchgesetzt | Domain Unit |
| API-004 | ungültige Create-/Update-Felder und bestätigte Grenzwerte | Domain-Use-Case lehnt Eingabe kontrolliert ab | Domain Unit |
| API-005 | standardkonforme Problem-Details | strukturierte Fehlerfelder werden gemappt | MockWebServer |
| API-005 | fehlendes/abweichendes Problem-Details-status | HTTP-Status bleibt maßgeblich; Abweichung führt nicht zu falschem Status-Mapping | MockWebServer |
| API-005 | leerer Body, ungültiges JSON, Plain-Text oder HTML | kontrollierter generischer API-Fehler | MockWebServer |
| API-005 | Secret im Fehlertext | API-Key erscheint nicht in Exception/diagnostischen Daten | MockWebServer |
| API-006 | Kombination aus Suche, Tags, Tags-Modus, Domain und Sortierung | Request-Parameter und Resultat stimmen mit Vertrag überein | MockWebServer |



## Phase 4 – UI/UX & Design

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| UI-001 | Deutsche Gerätesprache | Alle sichtbaren UI-Texte erscheinen vollständig auf Deutsch | Compose/Device |
| UI-001 | Englische Gerätesprache | Alle sichtbaren UI-Texte erscheinen vollständig auf Englisch; keine unbeabsichtigten deutschen Hardcodes | Compose/Device |
| UI-001 | Ressourcen-Vollständigkeit | Deutsche und englische Ressourcen besitzen korrespondierende Keys und gültige Formatargumente | Static/Build |
| UI-002 | Foreground-/Monochrom-Asset-Prüfung | Ressourcen sind eigenständig; Monochrom-Maske besitzt geeignete Form/Transparenz | Asset inspection |
| UI-002 | Adaptive Icon mit Launcher-Masken | Logo bleibt innerhalb der Safe-Zone und wird nicht abgeschnitten | Android Device |
| UI-002 | Themed Icon | Monochrome Darstellung wird vom Launcher korrekt eingefärbt und bleibt erkennbar | Android Device |
| UI-003 | First-Run-Profilformular | Pflichtfelder, Validierungsfeedback, Speichern und Fehlerzustände funktionieren | Compose Instrumentation |
| UI-003 | Profil-Editor abbrechen/speichern/löschen | Dialog schließt korrekt; Bestätigung und Zustandsänderung sind konsistent | Compose Instrumentation |
| UI-003 | Short-URL-Wizard | Weiter/Zurück, URL-Validierung, Zuordnung und finale Erstellung funktionieren | Compose Instrumentation |
| UI-003 | Short-URL bearbeiten/löschen | Änderungen und destruktive Bestätigung werden korrekt dargestellt und ausgelöst | Compose Instrumentation |
| UI-003 | Loading/Error/Empty/Offline | Jeder Zustand zeigt passende Inhalte und erreichbare Retry-Aktionen | Compose Instrumentation/Device |
| UI-003 | Domain-/Tag-Filter | Auswahl navigiert mit korrektem Filter; Zurücksetzen entfernt aktive Filter | Compose Instrumentation |
| UI-003 | Back-Stack und Drawer | Back schließt zuerst Drawer, navigiert danach zurück und beendet an Root regulär | Compose Instrumentation/Device |
| UI-003 | Accessibility-Semantik | Interaktive Elemente besitzen verständliche Labels, Fokusreihenfolge und ausreichende Touch Targets | Compose Semantics/Device |
| UI-003 | Große Schrift, Landscape und IME | Inhalte bleiben erreichbar; Dialoge/Formulare werden nicht durch Tastatur abgeschnitten | Android Device |
| UI-004 | Theme-Aufruf mit Dark-only-Konfiguration | API bietet keine wirkungslose Theme-Auswahl; Dark Scheme bleibt konsistent | Unit/Compose |
| Phase 4 | Kontrast und visuelle Hierarchie | Text-/Komponenten-Kontrast und Statusunterscheidung sind auf Zielgeräten lesbar | Manual/Accessibility |
| Phase 4 | Tablet/adaptive Breiten | Adaptive Grids und Dialoge bleiben bei breiten und schmalen Layouts bedienbar | Android Device |
| Phase 4 | Splashscreen | System-Splashscreen zeigt korrekte Markenassets und Hintergrundfarbe | Android Device |


## Phase 5 – Stabilität & Performance

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| STAB-001 | Zwei Save-Aufrufe unmittelbar nacheinander | Genau ein Kandidatentest und eine Speicheroperation | Coroutine Unit |
| STAB-001 | Save parallel zu Delete/SetActive | Definierte Serialisierung; kein verlorener/inkonsistenter Profilzustand | Coroutine Unit |
| STAB-001 | Zwei Refreshes schließen in umgekehrter Reihenfolge ab | Nur das Ergebnis des neuesten Refresh wird veröffentlicht | Coroutine Unit |
| STAB-001 | Zwei Profiltests parallel | Status und Ergebnis bleiben pro Profil korrekt | Coroutine Unit |
| STAB-002 | Metadatenrequest A langsam, danach Request B | Verspätete A-Antwort überschreibt B nicht | Coroutine Unit |
| STAB-002 | Profilwechsel während Metadatenabruf | Keine Metadaten des alten Profils im aktuellen State | Coroutine Unit |
| STAB-002 | Listen- und Metadatenrequest parallel | Loading-/Error-State bleibt konsistent | Coroutine Unit |
| STAB-003 | Große Default-Domain-Datenmenge | Begrenzte Requests und Speicherverwendung; korrekte Seiten | MockWebServer/Device |
| STAB-003 | Cancellation/Profilwechsel während Paging | Alte Abfrage wird abgebrochen/ignoriert | Coroutine Unit |
| STAB-004 | Schnelle Folge von Texteingaben | Genau eine Abfrage mit letztem Suchbegriff nach Debounce | Coroutine Unit |
| STAB-004 | Neue Eingabe während laufender Suche | Vorherige Abfrage wird abgebrochen; kein stale State | Coroutine Unit |
| STAB-005 | Mehrere Requests desselben Profils | OkHttp-/Retrofit-Service wird wiederverwendet | Data Unit |
| STAB-005 | Zwei Profile parallel mit unterschiedlichen API-Keys | Keine Credential-Vermischung | MockWebServer |
| STAB-005 | Profil-Key/URL geändert oder Profil gelöscht | Alte Client-Konfiguration wird invalidiert | Data Unit |
| STAB-006 | Zwei Preview-Loads parallel | Höchstens ein WebView-Render aktiv | Unit/Instrumentation |
| STAB-006 | Preview-Timeout oder Coroutine-Cancellation | WebView stoppt und wird zerstört; Semaphore wird freigegeben | Android Instrumentation |
| STAB-006 | Cache-Hit, TTL-Ablauf und Cache über 40 MiB | Cache wird korrekt genutzt, abgelaufene Einträge entfernt und Größenlimit eingehalten | Unit |
| Phase 5 | Wiederholtes Öffnen/Schließen von Preview-Karten | Keine anwachsenden WebView-/Bitmap-Ressourcen | Android Device/Profiler |
| Phase 5 | Netzwerkwechsel/Offline während API-Request | Timeout/Fehlerzustand bleibt kontrolliert; Retry möglich | MockWebServer/Device |
| Phase 5 | Profilwechsel während Request/Mutation | Kein Cross-Profile-State oder Credential-Leak | Coroutine/MockWebServer |


## Phase 6 – Tests & CI/CD

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| TEST-001 | Standard-CI Push | JVM-Tests, Lint und Debug-Build laufen erfolgreich | GitHub Actions |
| TEST-001 | Android Instrumentation Job | app- und core:data-Instrumentationstests laufen auf festgelegtem Emulator | GitHub Actions/Emulator |
| TEST-001 | Instrumentation-Test absichtlich fehlschlagen lassen | CI markiert den Job als fehlgeschlagen | Pipeline verification |
| TEST-002 | ConnectionProfilesViewModel parallele Save-/Refresh-/Delete-Aufrufe | Keine doppelte Mutation und keine stale UI-State-Veröffentlichung | Coroutine Unit |
| TEST-002 | Shlink Response Mapping und Paging Edge Cases | Fehlende/ungültige Felder und Paging-Ränder werden kontrolliert behandelt | MockWebServer |
| TEST-002 | URL-Preview Timeout/Cancellation/Cache-Pruning | WebView wird zerstört, Semaphore freigegeben und Cache begrenzt | Instrumentation/Unit |
| TEST-002 | Kritische Compose-Dialoge und Formulare | Validierung, Abbruch, Bestätigung, Fehler und Success-State korrekt | Compose Instrumentation |
| TEST-003 | Release assemble/package task | Release-Artefakt wird ohne Veröffentlichung gebaut | GitHub Actions |
| TEST-003 | Release-Artefakt prüfen | Package-ID und erwartete Signatur/Artefaktart stimmen | Pipeline |
| TEST-004 | Manueller DEBUG-Workflow mit Secrets | Signierter DEBUG-APK-Build ist erfolgreich | workflow_dispatch |
| TEST-004 | DEBUG-APK auf Testgerät installieren | Paket lässt sich installieren und starten | Android Device |
| TEST-004 | Signing-Fehlerfall / fehlendes Secret | Workflow bricht früh mit verständlicher Fehlermeldung ab; keine Secret-Werte im Log | Pipeline verification |
| TEST-005 | Coverage-Bericht erzeugen | Modulbezogener Bericht wird als CI-Artefakt bereitgestellt | Gradle/GitHub Actions |
| Phase 6 | Gradle Wrapper / JDK / Android SDK | Versionen und Wrapper-Prüfsumme sind festgelegt | Static |
| Phase 6 | Workflow-Berechtigungen und Keystore-Cleanup | Minimale Berechtigungen, temporäre Schlüsseldatei wird immer entfernt | Static/Actions |


## Phase 7 – Dokumentation & Release Readiness

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| DOC-001 | ci.yml gegen DEBUG-BUILD.md abgleichen | Nur test, lint und assembleDebug als Standard-CI-Schritte beschrieben; Instrumentation separat | Static documentation review |
| DOC-002 | Feature-Matrix gegen Screens, ViewModels und Use Cases prüfen | Implementierte und geplante Funktionen sind eindeutig getrennt | Code/document review |
| DOC-002 | README-Verlinkungen prüfen | EP0–EP7, Architektur, API-Vertrag, Audit und Build-Anleitungen erreichbar | Link review |
| DOC-003 | Historische EP0-/EP1-Berichte prüfen | Baseline bleibt unverändert und klar als historische Momentaufnahme gekennzeichnet | Documentation review |
| DOC-003 | ARCHITECTURE Status prüfen | Aktueller Status entspricht Repository-/Auditstatus | Documentation review |
| DOC-004 | Offene EP4–EP7-Abnahmen zusammentragen | Jede Geräte-/Instrumentation-/CI-Prüfung besitzt Status und Nachweis | Release checklist review |
| REL-001 | Release-Versionierung definieren | versionCode wird monoton erhöht; versionName folgt dokumentierter Semantik | Build configuration review |
| REL-001 | Release APK/AAB bauen | Erwartetes Release-Artefakt entsteht reproduzierbar | GitHub Actions |
| REL-001 | Release-Artefakt prüfen | Package ID, Version, Manifest und Signatur stimmen | Android build tools |
| REL-001 | Signing-Secrets prüfen | Release-Key nur in geschützter Umgebung, keine Secrets im Log/Repo | Security review |
| REL-001 | Privacy/Data Safety abgleichen | Datenflüsse, Berechtigungen, Netzwerk und Telemetrieaussagen sind belegt | Privacy review |
| REL-001 | Play-Store-Checkliste prüfen | Store-Metadaten, Icon, Screenshots, Datenschutz-URL und bekannte Einschränkungen dokumentiert | Manual release review |
| Phase 7 | DEBUG-APK-Workflow separat ausführen | Signiertes DEBUG-Artefakt verifiziert und auf Gerät installiert | workflow_dispatch/device |
| Phase 7 | CI-Nachweis | Aktueller Commit hat erfolgreichen Standard-CI-Lauf | GitHub Actions |
