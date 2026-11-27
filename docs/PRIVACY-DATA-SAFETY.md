# LinkPilot – Privacy, Data Safety und Play-Store-Prüfung

**Prüfstand:** 2026-11-27  
**Status:** Technische Bestandsaufnahme; Veröffentlichung und Betreibererklärung ausstehend.

## 1. Geprüfter technischer Umfang

Geprüft wurden das App-Manifest, die App- und Modul-Gradle-Dependencies, zentrale Netzwerk-/Credential-Komponenten, die Einstellungsansicht und die verfügbaren App-Quellen.

### Manifest und Berechtigungen

| Befund | Ergebnis |
| --- | --- |
| Netzwerk | `INTERNET`, `ACCESS_NETWORK_STATE` |
| Cleartext HTTP | Deaktiviert (`usesCleartextTraffic=false`) |
| Android Backup | Deaktiviert (`allowBackup=false`) |
| Weitere gefährliche Runtime-Permissions | Im App-Manifest nicht deklariert |
| Exportierte Komponente | Nur Launcher-Activity, explizit `exported=true` |

### Direkte Bibliotheken / SDKs

Die direkt deklarierten Produktionsabhängigkeiten umfassen AndroidX Compose/Activity/Lifecycle/DataStore, OkHttp und Retrofit. In den geprüften direkten App-Abhängigkeiten wurden keine Analytics-, Advertising-, Crash-Reporting- oder Attribution-SDKs gefunden.

**Einschränkung:** Das ist kein vollständiger Nachweis über sämtliche transitiven Abhängigkeiten oder deren Laufzeitverhalten. Vor einer Data-Safety-Erklärung müssen der vollständige Dependency-Graph (einschließlich transitive SDKs) und die tatsächlichen Netzwerkziele des Release-Artefakts geprüft werden.

## 2. Datenflüsse und Verarbeitung

| Daten | Lokale Verarbeitung | Übertragung / Empfänger |
| --- | --- | --- |
| Profilname und Shlink-Server-URL | Lokal im Android DataStore | Keine separate Entwickler-Telemetrie im geprüften Code nachgewiesen |
| Shlink-API-Key | AES-GCM-verschlüsselt gespeichert; AES-Schlüssel im Android Keystore; Profil-ID als AAD | Als `X-Api-Key` bei authentifizierten API-Aufrufen an die vom Nutzer konfigurierte Shlink-Instanz |
| Short-URL-Ziele, Slugs, Titel und Tags | Im UI verarbeitet; Eingaben werden an API übergeben | An die konfigurierte Shlink-Instanz |
| Domains, Tags, Metadaten und Besuchszahlen | Aus der Shlink-API empfangen und in der App angezeigt | Antwortdaten stammen von der konfigurierten Shlink-Instanz |
| Netzwerkverfügbarkeit | Android ConnectivityManager | Kein zusätzlicher Datenversand im geprüften Code erkennbar |

Die Shlink-Instanz ist ein vom Nutzer bestimmter Server. Der App-Client überträgt Authentifizierungsdaten und die jeweils angeforderten bzw. bearbeiteten Shlink-Daten dorthin. Das ist nicht mit einer Übertragung an einen LinkPilot-Analytics- oder Werbedienst gleichzusetzen.

Google Play definiert Data-Safety-relevante Datenerhebung grundsätzlich als Übertragung von Daten vom Gerät. Daher darf nicht allein aus dem Fehlen eines Entwickler-Telemetrie-Backends geschlossen werden, dass im Data-Safety-Formular pauschal „keine Daten erhoben“ angegeben werden kann. Die konkrete Einordnung der nutzerinitiierten Übertragung an den selbst gewählten Shlink-Server muss vor Abgabe anhand der aktuellen Play-Console-Fragen geprüft und dokumentiert werden.

## 3. Datenlöschung und Konten

- LinkPilot legt im geprüften App-Code kein eigenes Benutzerkonto beim LinkPilot-Anbieter an.
- Verbindungsprofile und verschlüsselte API-Credentials werden lokal verwaltet.
- Das Löschen eines Verbindungsprofils entfernt das lokale Profil und dessen gespeicherten Credential-Eintrag.
- Das Löschen eines Profils löscht nicht automatisch Short URLs, Besuchsdaten oder andere Inhalte auf der externen Shlink-Instanz. Diese Daten werden vom Betreiber dieser Instanz verwaltet.
- Ob ein Nutzerkonto auf der Shlink-Instanz besteht, ist von LinkPilot getrennt. Die App stellt im geprüften Umfang keine Funktion zur Löschung eines solchen Serverkontos bereit.

## 4. Google-Play-Anforderungen – vor Veröffentlichung

1. Eine app-spezifische Datenschutzrichtlinie veröffentlichen und sowohl in Play Console als auch innerhalb der App zugänglich machen.
2. Die Richtlinie muss Entwickler-/Anbieteridentität und Datenschutzkontakt, Datenarten, Zugriffe, Zwecke, Empfänger, Sicherheitsmaßnahmen sowie Speicher- und Löschfristen enthalten.
3. Die URL muss öffentlich, weltweit erreichbar, nicht loginpflichtig und als normale nicht editierbare Webseite verfügbar sein; eine PDF-Datei genügt nicht.
4. Vollständige transitive Abhängigkeiten und deren SDK-Datenpraktiken prüfen.
5. Data-Safety-Angaben für sämtliche Datenflüsse konsistent mit Datenschutzrichtlinie und tatsächlichem Release-Verhalten ausfüllen.
6. Store-Listing, Zielgruppe, Content Rating, Supportkontakt und Datenschutz-URL vervollständigen.
7. Prüfen, ob die gewählte Play-Test-/Release-Spur eine Data-Safety-Abgabe erfordert.

### Vorläufige Data-Safety-Arbeitsliste

| Thema | Technischer Befund | Noch zu entscheiden |
| --- | --- | --- |
| Authentifizierungsdaten | API-Key wird an den vom Nutzer eingestellten Shlink-Server gesendet | Exakte Data-Safety-Datenkategorie und Übertragungs-/Verarbeitungsantwort in Play Console |
| App-Inhalte / Nutzereingaben | Short-URL-Ziele, Slugs, Titel und Tags werden an Shlink übermittelt, wenn die Funktion genutzt wird | Exakte Play-Datenkategorie und Zweckzuordnung |
| Datenweitergabe | Keine Analytics-/Werbeempfänger im geprüften direkten App-Code gefunden; Shlink-Server ist ein nutzergewählter Empfänger | Abgrenzung und Deklaration gemäß aktuellem Play-Formular; transitive SDKs prüfen |
| Verschlüsselung | HTTPS-Servervalidierung, Cleartext deaktiviert; lokale Credential-Verschlüsselung via AES-GCM/Android Keystore | In Play Console anhand des tatsächlichen Release-Builds bestätigen |
| Löschung | Lokale Profile/Credentials löschbar; Serverinhalte bleiben auf Shlink | Richtlinientext und verständliche Nutzerhinweise |
| Kontoerstellung | Kein eigenes LinkPilot-Konto im geprüften App-Code | Shlink-Konten sind externe Konten; finalen Funktionsumfang vor Release erneut prüfen |

## 5. Noch benötigte Betreiberangaben

Diese Angaben können nicht aus dem Quellcode abgeleitet werden und müssen vom App-Anbieter festgelegt werden:

- Rechtlicher Name bzw. die im Play-Store-Eintrag verwendete Anbieteridentität.
- Datenschutzkontakt (öffentlich verwendbare E-Mail oder Kontaktmechanismus).
- Endgültige, öffentlich erreichbare Datenschutzrichtlinien-URL.
- Verbindliche Aufbewahrungs- und Löschfristen für etwaige Anbieter-/Supportdaten außerhalb der App.
- Bestätigung, ob außerhalb der geprüften App noch Website-Analytics, Crash-Dienste, Supportsysteme oder andere Anbieter im LinkPilot-Betrieb eingesetzt werden.

## 6. Quellen und Prüfgrenzen

- Google Play – [Data safety section](https://support.google.com/googleplay/android-developer/answer/10787469): Definition und Erklärung der Datenerhebung sowie Verantwortung des Entwicklers für vollständige und korrekte Angaben.
- Google Play – [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311): Datenschutzrichtlinie, Datenverarbeitung und Offenlegung.
- Google Play – [Prepare your app for review](https://support.google.com/googleplay/android-developer/answer/9859455): öffentlich zugängliche Datenschutzrichtlinie in Play Console und innerhalb der App.
- Android Developers – [Declare your app's data use](https://developer.android.com/privacy-and-security/declare-data-use): Prüfung von Code, Berechtigungen und SDK-Datenflüssen.

Diese Bestandsaufnahme ist keine Rechtsberatung und keine abgeschlossene Data-Safety-Erklärung. Google Play weist ausdrücklich darauf hin, dass der Entwickler selbst für die Richtigkeit und Vollständigkeit der Angaben verantwortlich ist.

**Release-Gate P0.7:** offen, bis Anbieterangaben und Datenschutz-URL vorliegen, die URL in der App und Play Console eingebunden ist, der vollständige Dependency-/Datenfluss geprüft und die Data-Safety-Erklärung vom Anbieter bestätigt wurde.
