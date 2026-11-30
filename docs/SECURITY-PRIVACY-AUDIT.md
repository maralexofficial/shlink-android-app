# LinkPilot 1.0.0 – Security & Privacy Audit

**Phase:** 7.2  
**Status:** Quellcode- und Konfigurationsprüfung abgeschlossen; Findings dokumentiert, keine Produktivcodeänderungen  
**Prüfdatum:** 2026-11-29  
**Audit-Baseline:** `main` nach Phase 7.1  
**Entscheidung REL-701:** Bewusst akzeptiert; gemeinsamer DEBUG-/Release-Keystore bleibt unverändert.

## 1. Umfang und Grenzen

Geprüft wurden Manifest und App-Konfiguration, direkte Gradle-Abhängigkeiten, Credential-Vault, DataStore-Profilrepository, Use Cases, ViewModels und Eingabe-Screens, Retrofit-/OkHttp-Clients, WebView-Preview, lokale Preview-Caches, CI-/manuelle Build-Workflows sowie die Datenschutz- und Architekturdokumentation.

Nicht ausgeführt wurden dynamische Netzwerk-/Proxy-Tests, vollständige transitive Dependency-CVE-Analyse, Speicher-Dumps eines laufenden Geräts oder ein Laufzeittest auf einem Android-Gerät. Das in Phase 7.2 noch offene vollständige Secret-Scanning der Git-Historie wurde in Phase 7.13 nachgeholt (siehe Ergebnis unten). Diese Punkte sind explizite Grenzen und keine positiven Sicherheitsnachweise. Keine Emulator- oder Instrumentationstests.

## 2. Sicherheitsziel und Datenfluss

LinkPilot besitzt keinen eigenen Vermittlungsserver und benötigt kein LinkPilot-Cloudkonto. Die App kommuniziert direkt mit dem vom Nutzer konfigurierten Shlink-Server.

| Daten | Lokaler Umgang | Beabsichtigter Empfänger |
| --- | --- | --- |
| API-Key | AES-GCM-verschlüsselter DataStore-Eintrag; AES-Schlüssel im Android Keystore | Konfigurierte Shlink-Instanz über HTTPS und `X-Api-Key` |
| Profilname und Server-URL | Android DataStore | Keine Übertragung durch eigene Telemetrie im geprüften Code erkennbar |
| Short-URL-Ziele, Slugs, Titel, Tags und Änderungen | UI/Domain/Data-Schichten | Konfigurierte Shlink-Instanz, wenn API-Funktion verwendet wird |
| API-Antworten | In Arbeitsspeicher und UI-State verarbeitet | Keine weitere Übertragung durch LinkPilot im geprüften Code nachgewiesen |
| Website-Preview | WebView lädt die Zielseite direkt; fertiges Bild im App-Cache | Zielserver und von der Zielseite eingebundene Ressourcenanbieter sehen die normale Netzwerkverbindung des Geräts |
| Einstellungen | DataStore | Keine Übertragung im geprüften Code erkennbar |

**Präzise Abgrenzung:** Die Aussage „Zugangsdaten bleiben lokal“ bedeutet, dass LinkPilot die API-Keys lokal speichert und sie nicht an Maralex-Server, Analytics oder andere LinkPilot-Dienste sendet. Für die bestimmungsgemäße Authentifizierung wird der API-Key selbstverständlich über TLS an genau den vom Nutzer konfigurierten Shlink-Server übertragen. Website-Previews laden Zielseiten und deren Ressourcen direkt; dabei kann die Zielseite eigene Cookies setzen und Drittanbieter-Ressourcen ansprechen.

## 3. Positive Sicherheitskontrollen

### Android-Plattform und Berechtigungen
- Manifest deklariert nur `INTERNET` und `ACCESS_NETWORK_STATE`.
- `allowBackup=false`.
- `usesCleartextTraffic=false`.
- Keine weiteren gefährlichen Runtime-Berechtigungen im Manifest gefunden.
- Nur die Launcher-Activity ist exportiert; keine eigenen Content Provider, Services oder Broadcast Receiver gefunden.

### Credential-Speicherung
- Profilmetadaten und API-Key werden getrennt gespeichert.
- API-Key wird mit `AES/GCM/NoPadding`, 256-Bit AES-Key und 128-Bit GCM-Tag verschlüsselt.
- Schlüssel wird unter `AndroidKeyStore` gehalten und ist nicht als exportierbarer Rohschlüssel im App-Code abgelegt.
- Profil-ID wird als GCM Additional Authenticated Data verwendet; Ciphertext kann nicht ohne passende Profil-ID entschlüsselt werden.
- Decryption-Fehler werden zu `CredentialUnavailableException` normalisiert.
- Löschen eines Profils entfernt dessen verschlüsselten Credential-Eintrag aus DataStore.
- Im geprüften UI werden API-Keys als Password-Felder angezeigt; der Instanzeditor verwendet einen State-Holder mit explizitem `clear()` beim Abbruch und erfolgreichem Schließen.

### Netzwerk und Authentifizierung
- Retrofit/OkHttp nutzen die Standard-TLS-Zertifikatsprüfung; kein Trust-all- oder eigener permissiver TrustManager im geprüften Code gefunden.
- Redirect-Following und SSL-Redirect-Following sind deaktiviert.
- Health-Check sendet keinen API-Key; authentifizierte API-Anfrage nutzt `X-Api-Key`.
- Kein HTTP-Logging-Interceptor oder Request-/Response-Body-Logging im geprüften Netzwerkcode gefunden.
- Fehlerantworten werden selektiv in Problem-Details-Felder umgewandelt; API-Key wird aus Titel, Detail und invalidElements redigiert.
- Keine automatische Retry-Logik für Schreiboperationen im geprüften Repository gefunden.

### Build-/Workflow-Grundschutz
- CI, DEBUG und Release Workflows deklarieren `permissions: contents: read`.
- Keystore wird aus GitHub Secrets nur zur Laufzeit in `RUNNER_TEMP` dekodiert.
- Temporäre Keystore-Datei wird mit `if: always()` entfernt.
- Secret-Werte werden nicht als Klartext in Workflow-Kommandos ausgegeben.
- DEBUG- und Release-Workflow sind manuell auslösbar; der normale CI-Workflow benötigt keine Signing-Secrets.

## 4. Security Findings

### SEC-701 – JavaScript und DOM Storage in Preview-WebView aktiviert

- **Priorität:** Hoch
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsScreen.kt`, `UrlPreviewCache.render`
- **Befund:** `javaScriptEnabled = true` und `domStorageEnabled = true`; Bilder und sonstige Netzwerkressourcen sind zugelassen. Der KDoc derselben Datei behauptet fälschlich „JavaScript-disabled“. Die aktuelle Architekturdokumentation beschreibt JavaScript/DOM Storage hingegen als aktiviert.
- **Schutzmaßnahmen:** Safe Browsing aktiv; Datei- und Content-Zugriff deaktiviert; Mixed Content verboten; JavaScript darf keine Fenster automatisch öffnen; Multi-Window deaktiviert; keine native JavaScript-Bridge gefunden; nur HTTP(S)-Top-Level-Navigation wird in der WebView gehalten.
- **Risiko:** Beliebiger JavaScript-Code der Zielseite kann in der Preview-WebView ausgeführt werden. Die Seite kann Requests an eigene und eingebundene Drittanbieter auslösen. Eine Navigation auf andere HTTP(S)-Hosts bleibt innerhalb der Preview möglich. Das ist keine direkte Übermittlung des Shlink-API-Keys, aber eine zusätzliche externe Angriffs- und Trackingfläche.
- **Behebungsplan:** In einer separaten Freigabe prüfen, ob Preview mit deaktiviertem JavaScript ausreichend nutzbar ist. Falls JavaScript erforderlich bleibt: Ziel- und Redirect-Policy, Subresource-Verhalten, Cookies/DOM Storage, Safe-Browsing-Callbacks und Isolierung explizit festlegen. KDoc muss tatsächliche Konfiguration beschreiben.
- **Verifikation:** Preview mit JS-abhängigen und statischen Seiten; Redirects zu anderen Hosts; keine nativen Bridges; Netzwerkbeobachtung zeigt nur erwartete Preview-Ziel-/Subresource-Anfragen, keine Shlink-API-Header.

### SEC-702 – Cookies und Web Storage der Preview werden nicht explizit isoliert oder gelöscht

- **Priorität:** Mittel bis hoch
- **Datei:** `ui/ShortUrlsScreen.kt`, `UrlPreviewCache.render`
- **Befund:** WebView-Instanzen werden nach dem Rendern gestoppt, vom Parent entfernt und zerstört. Der geprüfte Code deaktiviert jedoch weder Cookies über `CookieManager` noch löscht er Cookies oder DOM Storage. `domStorageEnabled = true` ist gesetzt. Cookie-Verwaltung kann WebView-Instanzen übergreifen.
- **Risiko:** Zielseiten können WebView-Cookies/Storage setzen. Diese Daten werden nicht über eine dokumentierte LinkPilot-Funktion kontrolliert oder beim Preview-Abschluss gelöscht. Dadurch kann Preview-Zustand länger als der einzelne Render bestehen und zwischen Preview-Aufrufen geteilt werden.
- **Behebungsplan:** Entscheidung für zustandslose Vorschauen treffen: Cookies deaktivieren, falls mit der Preview kompatibel; andernfalls nach Render/Timeout gezielt löschen und DOM Storage-/Cache-Lebensdauer kontrollieren. Nutzertransparenz zu Drittanbieter-Ressourcen ergänzen.
- **Verifikation:** Testseite setzt Cookie und DOM Storage; nächster Preview-Aufruf erhält keinen unerwarteten vorherigen Zustand; keine dauerhafte Anmeldung oder Session aus einer Preview.

### SEC-703 – Preview-Bilder speichern Inhalte von Zielseiten lokal im App-Cache

- **Priorität:** Mittel
- **Datei:** `ui/ShortUrlsScreen.kt`, `UrlPreviewCache`
- **Befund:** Fertige WebView-Snapshots werden als WebP im privaten `cacheDir/url-previews` abgelegt. Cache-TTL ist sieben Tage, Größenlimit 40 MiB; Dateiname ist SHA-256 der URL.
- **Schutzmaßnahmen:** Cache liegt im app-spezifischen Cache-Verzeichnis und nicht im öffentlichen Speicher; Roh-URL wird nicht als Dateiname verwendet; Größenlimit und TTL sind vorhanden; Manifest deaktiviert App-Backups.
- **Risiko:** Screenshot-Inhalte können Informationen aus privaten oder zugriffsbeschränkten Zielseiten enthalten. Sie liegen innerhalb der App-Sandbox, aber nicht zusätzlich verschlüsselt und werden bei Profil-Löschung nicht gezielt entfernt. URL-Hashing schützt den Bildinhalt nicht.
- **Behebungsplan:** Preview-Cache als abgeleitete lokale Nutzerdaten behandeln; beim Löschen eines Profils zugehörige Preview-Einträge oder mindestens den Cache kontrolliert bereinigen. Für sensible/privat authentifizierte URLs Preview deaktivieren oder Caching unterbinden.
- **Verifikation:** Cache ist nicht extern zugänglich; Cache wird nach definierter Frist/Profilbereinigung gelöscht; keine Preview-Cache-Dateien in Backups oder externen Speicherorten.

### SEC-704 – API-Key verbleibt in einem langlebigen In-Memory-Interceptor

- **Priorität:** Mittel
- **Datei:** `core/data/src/main/java/xyz/maralex/linkpilot/core/data/shorturl/RetrofitShortUrlRepository.kt`
- **Befund:** `apiFor()` erstellt einen OkHttp-Interceptor, der den entschlüsselten API-Key als String erfasst. Der Retrofit-Service wird in `apiCache` pro Profil gehalten. Beim Löschen eines Profils entfernt das DataStore-Repository den verschlüsselten Eintrag, aber es gibt keine explizite Cache-Invalidierung im `RetrofitShortUrlRepository`. Die Cache-Invalidierung erfolgt erst, wenn später erneut eine Anfrage mit derselben Profil-ID aufgelöst wird.
- **Risiko:** Der API-Key kann als String im Prozessspeicher länger als für eine einzelne Anfrage erforderlich gehalten werden. Das ist kein nachgewiesener Netzwerkabfluss, aber verlängert die In-Memory-Lebensdauer des Secrets.
- **Behebungsplan:** Repository-API für Profil-Löschung/Änderung mit Cache-Invalidierung verbinden oder Authentifizierungsinterceptor so gestalten, dass er Credentials pro Request frisch aus einem kontrollierten Provider abruft. Keine Klartext-Credentials in Cache-Metadaten speichern.
- **Verifikation:** Nach Profil-Löschung wird kein gecachter Service mehr referenziert; nach Credential-Wechsel wird ausschließlich der neue Key verwendet; bestehende Connection-Reuse-Tests bleiben grün.

### SEC-705 – First-Run-API-Key wird nicht explizit aus Compose-State geleert

- **Priorität:** Niedrig
- **Datei:** `app/src/main/java/xyz/maralex/linkpilot/ui/FirstRunSetupScreen.kt`
- **Befund:** API-Key wird in einem lokalen `remember { mutableStateOf("") }` gehalten. Nach erfolgreichem Setup wechselt die App aus dem First-Run-Screen; im Screen selbst gibt es keinen expliziten Clear-Aufruf. Der Wert wird nicht mit `rememberSaveable` oder SavedState persistiert und wird nicht in einen globalen UI-State geschrieben.
- **Risiko:** Die String-Referenz kann bis zum Freigeben des Compose-Speichers bestehen bleiben. Kotlin/JVM-Strings können nicht zuverlässig in-place überschrieben werden.
- **Behebungsplan:** Nach erfolgreichem Speichern und beim Verlassen des First-Run-Screens den Eingabewert explizit auf leer setzen; keine Speicherung in SavedState/Bundle.
- **Verifikation:** UI-State ist nach Setup/Abbruch leer; kein API-Key in SavedState, Navigation-Argumenten oder Logs.

### REL-701 – Gemeinsamer DEBUG-/Release-Keystore (bewusst akzeptierte Entscheidung)

- **Status:** Akzeptiert nach ausdrücklicher Nutzerentscheidung am 2026-11-29.
- **Entscheidung:** LinkPilot behält denselben geschützten Keystore für DEBUG und Release. Keine Trennung, keine Umbenennung der Secrets und keine Änderung der Signing-Konfiguration im Rahmen dieses Audits.
- **Begründung:** Bewusste Projektentscheidung des Maintainers; bestehender Installations-/Update- und Signaturworkflow bleibt unverändert.
- **Verbleibendes Risiko:** Ein DEBUG-Artefakt kann dieselbe Signaturidentität wie Release besitzen. Debug-Artefakte müssen daher wie signierte Vertrauensartefakte behandelt werden; Zugriff auf die Workflows und Repository-Secrets bleibt beschränkt zu halten. Ein debuggable APK bleibt unabhängig von der Signatur ein Testartefakt und darf nicht als offizieller Release verteilt werden.
- **Abnahme:** Kein Release-Blocker, solange die Entscheidung gilt und der Debug-Workflow nur kontrolliert ausgelöst sowie das Artefakt nicht als offizieller Release ausgegeben wird.
- **Änderung nur nach:** ausdrücklicher neuer Nutzerfreigabe.

### SEC-706 – Secret-Scanning der vollständigen Git-Historie

- **Priorität:** Mittel – <badge>Verifiziert</badge> (Phase 7.13, 2026-11-30)
- **Befund:** Der in Phase 7.2 dokumentierte Nachweis war damals offen. In Phase 7.13 wurde die vollständige erreichbare Git-Historie mit Gitleaks 8.24.2 geprüft.
- **Scan-Umfang:** GitHub Actions Checkout mit `fetch-depth: 0`; Gitleaks-Git-Scan mit `--log-opts="--full-history --all"`. Damit werden die vollständige Commit-Historie und alle vom Checkout geladenen Git-Refs berücksichtigt. Zum Scanzeitpunkt war `main` der einzige Branch.
- **Ergebnis:** 0 Gitleaks-Fundstellen. Es gab keine Treffer zur Klassifizierung und daher keine bestätigten Secrets, die rotiert werden mussten. Secret-Werte wurden weder in Logs noch im Bericht ausgegeben; das JSON-Report-Artefakt ist redigiert.
- **Nachweis:** Git History Secret Scan Run #2, Commit `1e56263892dac776ec6f9bf70c6f3666c764943c`; finaler expliziter Full-History-/All-Refs-Scan läuft auf dem Phase-7.13-Abschlusscommit. Siehe `PHASE-7.13-SECRET-SCAN.md`.
- **Restrisiko:** Gitleaks erkennt bekannte Secret-Muster; ein Ergebnis von 0 Treffern ist kein mathematischer Beweis, dass keine unbekannten oder nicht erkannte Geheimnisse existieren.

## 5. REL-701 – verbindliche Projektentscheidung

Der Nutzer hat ausdrücklich bestätigt: „Wir bleiben dabei wie es ist“. Damit ist der gemeinsame Keystore eine bewusst akzeptierte Projektentscheidung. Frühere Empfehlung zur Trennung wird nicht weiterverfolgt. Alle Folgephasen müssen diese Entscheidung respektieren, solange der Nutzer sie nicht ausdrücklich ändert.

## 6. Offene Nachweise und Prüfgrenzen

| Prüfung | Status |
| --- | --- |
| Manifest, Berechtigungen, Backup-/Cleartext-Einstellungen | Statisch geprüft |
| AES-GCM / Android Keystore / Profilbindung | Statisch geprüft; Laufzeitverhalten nicht dynamisch verifiziert |
| API-Key-Header / Health-Check / Redirects | Statisch geprüft und vorhandene MockWebServer-Tests gefunden |
| API-Key-Redaction in API-Fehlerantworten | Statisch geprüft |
| Keine offensichtlichen Logging-/Analytics-Aufrufe | Statische Quelltextsuche; kein Laufzeit-/transitiver Vollnachweis |
| WebView-JS, Storage, Navigation, lokale Preview-Dateien | Statisch geprüft; Cookies/Drittanbieter-Netzwerk nicht dynamisch beobachtet |
| Git-Historie / alte Secrets | Noch nicht vollständig gescannt |
| Transitive Abhängigkeiten / CVEs | Vollständiger Scan noch offen |
| GitHub Actions Secret- und Zugriffskonfiguration | Workflow-Dateien geprüft; tatsächliche Repository-/Org-Berechtigungen nicht einsehbar |
| Physisches Android-Gerät | Keine neue dynamische Prüfung im Rahmen dieser Phase |

## 7. Priorisierte Behebungs- und Nachweisplanung

1. **SEC-701/702:** WebView-Bedrohungsmodell und zustandslose Preview-Konfiguration entscheiden.
2. **SEC-703:** Cache-Löschverhalten und Behandlung sensibler Zielseiten festlegen.
3. **SEC-704:** Credential-Cache-Lebensdauer und Profil-Löschinvalidierung korrigieren.
4. **SEC-705:** First-Run-Eingabe nach Abschluss/Abbruch leeren.
5. **SEC-706:** Git-Historie vollständig auf Secrets scannen.
6. **Dependencies:** Transitive Abhängigkeiten und bekannte Schwachstellen vor Release auswerten.
7. **REL-701:** Bleibt akzeptiert und unverändert; keine Umsetzungsaufgabe.

## 8. Phase-7.2-Abnahme

Phase 7.2 hat die statische Security-/Privacy-Prüfung abgeschlossen und Befunde dokumentiert. Es wurden keine Produktivcodeänderungen durchgeführt. Die Entscheidung REL-701 ist als akzeptiert festgehalten. Offene Befunde benötigen separate Freigaben zur Behebung. Phase 7.2 ist keine dynamische Penetrationsprüfung und keine abschließende Release-Sicherheitsfreigabe.


## Phase 7.6 – Nachtrag zur technischen Behebung (2026-11-29)

Die ursprüngliche Phase-7.2-Bewertung bleibt als historischer Auditstand erhalten. Seitdem wurden folgende Korrekturen umgesetzt: First-Run-API-Key-State wird nach erfolgreichem Setup und beim Dispose geleert; Preview-WebView deaktiviert JavaScript, DOM Storage, Database Storage und Cookies und bereinigt Cache/Verlauf beim Teardown; Shlink-v3-Tags werden paginiert geladen und per MockWebServer-JVM-Test abgesichert.

SEC-704 wurde inzwischen technisch adressiert: Profil-Save/Delete invalidiert den gecachten Retrofit-Service, beendet laufende Calls und verhindert per Generation-Guard eine Cache-Neubefüllung aus veraltetem Request-Setup. Profil-Löschung entfernt außerdem das Preview-Cache-Verzeichnis; URLs mit Userinfo, Query oder Fragment werden nicht auf Disk persistiert. SEC-703 bleibt wegen des Restrisikos pfadbasierter Tokens und der noch ausstehenden Geräteverifikation teilweise offen; SEC-706 ist nach dem vollständigen Gitleaks-History-Scan in Phase 7.13 verifiziert. Manuelle Geräteprüfungen bleiben offen. Die genaue Änderungs- und Restpunktliste steht in [Phase 7.6 P0-Remediation](PHASE-7.6-P0-REMEDIATION.md). Die Phase ist deshalb nicht vollständig abnahmefähig.
