# EP3 – Serververbindungen und Sicherheit

**Projekt:** LinkPilot  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Freigabe:** 2026-11-25 – ausdrücklich erteilt  
**Status:** Implementierung als Grundlage für EP4 abgeschlossen; EP4 setzt EP3 voraus. Die ursprüngliche EP3-CI-Abnahme ist im Verlauf nicht separat dokumentiert.

## Ziel

LinkPilot erhält eine sichere, testbare Grundlage zur Verwaltung mehrerer Shlink-Verbindungsprofile und zur authentifizierten Prüfung der Verbindung zu jeder konfigurierten Instanz.

Ein Profil bindet genau eine stabile lokale Profil-ID, einen Anzeigenamen, eine HTTPS-Server-Basis-URL und genau einen API-Key. Mehrere Profile dürfen dieselbe Server-URL verwenden. Daten, Berechtigungen, Secrets und laufende Requests bleiben an die Profil-ID gebunden.

## Arbeitspakete

### EP3.1 – Domain-Verträge und Validierung
- Verbindungsprofil und sichere Metadaten als plattformunabhängige Domain-Modelle definieren.
- Repository- und Use-Case-Verträge für Auflisten, Speichern, Aktualisieren, Löschen, Aktivieren und Verbindungstest definieren.
- HTTPS-URL-Validierung und Normalisierung ohne Host-Wechsel oder doppelte API-Pfade.
- Unit-Tests für Eingabevalidierung und Profilidentität.

### EP3.2 – Sichere lokale Speicherung
- Profilmetadaten getrennt von API-Key-Secrets speichern.
- Metadaten mit AndroidX DataStore persistieren.
- API-Keys mit AES-GCM verschlüsseln; Schlüssel ausschließlich im Android Keystore halten.
- Kein Klartext-Fallback, keine Secrets in Logs, Exceptions, UI-State oder Backups.
- Tests für Verschlüsselung, Entschlüsselung, ungültige Ciphertexte und Schlüsselverlust.

### EP3.3 – Shlink API Transport
- Retrofit, OkHttp und Moshi einsetzen, orientiert an Hearo.
- API-Key ausschließlich über `X-Api-Key` und JSON-Akzeptanz über `Accept: application/json` senden.
- API-Basis und Version zentral kapseln; zunächst Shlink REST API v3.
- Problem-Details-Antworten strukturiert in typisierte Fehler mappen.
- Keine unsicheren TLS-Ausnahmen und keine HTTP-Verbindungen.
- Keine automatische Wiederholung von Schreiboperationen.

### EP3.4 – Verbindungstest und Berechtigungsdiagnose
- Erreichbarkeit/Health von authentifizierter API-Prüfung unterscheiden.
- Authentifizierte, nicht-destruktive Leseoperation verwenden.
- 401 als ungültigen/abgelaufenen Schlüssel und 403 als fehlende Berechtigung unterscheiden.
- Serverfehler, ungültige API-Pfade, TLS-, DNS- und Timeout-Probleme differenzieren.
- Ergebnisse immer dem Profil zuordnen, das den Request ausgelöst hat.

### EP3.5 – Verbindungsverwaltung in der App
- Profile anzeigen und aktives Profil eindeutig darstellen.
- Profile anlegen, bearbeiten, Verbindung testen und lokal löschen.
- API-Key-Eingabe standardmäßig maskieren.
- Gleiche Server-URL mit unterschiedlichen API-Keys ausdrücklich unterstützen.
- Profilwechsel darf keine verspäteten Ergebnisse oder Daten des vorherigen Profils übernehmen.

### EP3.6 – Qualitätssicherung und Dokumentation
- Domain-, Data-, Security- und API-Vertragstests.
- Tests für parallele Requests und Profilwechsel.
- `test`, `lint` und `assembleDebug` lokal/über CI ausführen.
- Architektur, technische Spezifikation, ADRs und EP3-Abschlussbericht aktualisieren.
- EP3 erst bei grünem vollständigem CI als abgeschlossen markieren.

## Bewusst nicht Teil von EP3
- Short-URL-Liste, Erstellen, Bearbeiten und Löschen.
- Tags, Domains als eigenständige Verwaltungsoberfläche und Analytics.
- QR-Code-Generierung.
- API-Key-Erstellung oder -Verwaltung auf dem Shlink-Server (Shlink verwaltet API-Keys über CLI).
- Release-Signing oder Play-Store-Veröffentlichung.

## Technische Leitplanken
- Android/Kotlin/Compose und bestehende Modulgrenzen beibehalten.
- Domain bleibt frei von Android-, HTTP- und Persistenzabhängigkeiten.
- Data implementiert Domain-Interfaces.
- Keine zusätzliche DI- oder Gradle-Modulstruktur ohne konkreten Bedarf.
- Direkte Commits auf `main`, keine Pull Requests.
- Jede Änderung muss die Dokumentation aktuell halten.

## API-Vertragsgrundlage
Die Shlink-Dokumentation bestätigt `X-Api-Key`, `Accept: application/json` und Problem-Details-Fehler. `/rest/health` ist nicht authentifiziert und gilt deshalb nicht als Nachweis eines gültigen API-Keys. Die API-Key-Verwaltung selbst erfolgt serverseitig über die Shlink-CLI. Der authentifizierte Verbindungstest verwendet `GET /rest/v3/short-urls?itemsPerPage=1`, das in der offiziellen OpenAPI-Spezifikation als API-Key-geschützter Leseendpunkt definiert ist. Shlinks API-Key-Rollen sind Einschränkungen für Sichtbarkeit und bestimmte Daten/Operationen, keine generischen Read-only-Rollen.

## Abnahmekriterien
- Mehrere Profile inklusive mehrfacher Profile für denselben Server können gespeichert und getrennt ausgewählt werden.
- API-Keys sind ausschließlich Keystore-geschützt verschlüsselt gespeichert.
- Ein falscher API-Key wird als Authentifizierungsfehler erkannt.
- Ein HTTP-403-Ergebnis wird als verweigerter Zugriff auf die geprüfte Operation dargestellt; es wird nicht als allgemeiner Read-only-/Admin-Rollencheck interpretiert.
- Kein Request kann versehentlich den API-Key eines anderen Profils verwenden.
- HTTPS/TLS bleibt strikt aktiviert.
- Secrets erscheinen weder in Logs noch in Fehlermeldungen.
- Unit- und API-Vertragstests, Lint und Debug-Build sind erfolgreich.
