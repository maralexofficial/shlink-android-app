# LinkPilot – Technische Spezifikation

> **Dokumentstatus (Phase 7.5, 2026-11-29):** Dieses Dokument ist die historische EP1-Umsetzungsgrundlage und enthält teilweise geplante Anforderungen, die nicht automatisch zum Funktionsumfang von LinkPilot 1.0.0 gehören. Für den aktuellen Release-Scope ist die [verbindliche Scope-Matrix und der zentrale Maßnahmenplan](RELEASE-1.0.0-REMEDIATION-PLAN.md) maßgeblich. Analytics, QR-Code und Teilen sind im aktuellen README als Future Scope geführt; ihre Nennung in dieser EP1-Spezifikation ist kein Implementierungsnachweis. Die Spezifikation wird in einer separat freizugebenden Dokumentationsmaßnahme fachlich aktualisiert.

**Phase:** EP1  
**Status:** Umsetzungsgrundlage; EP2-Buildwerte sind festgelegt  
**Stand:** 2026-11-25

## 1. Produktumfang

LinkPilot ist eine native Android-App zur Verwaltung einer oder mehrerer selbst gehosteter Shlink-Instanzen. Nutzer können mehrere benannte Verbindungsprofile speichern. Jedes Profil enthält einen eigenen API-Key und eine eigene Server-URL.

### Kernumfang (MVP)

1. Mehrere Verbindungsprofile anlegen, bearbeiten, testen, aktivieren und lokal entfernen.
2. Pro Profil einen frei wählbaren Namen, eine Server-Basis-URL und genau einen API-Key speichern.
3. Mehrere API-Keys für dieselbe Shlink-Instanz unterstützen, beispielsweise für unterschiedliche Rollen.
4. API-Keys sicher speichern und Verbindungen anhand der API testen.
5. Short URLs serverseitig auflisten, suchen/filtern, erstellen, bearbeiten und löschen.
6. Short-URL-Details mit Ziel-URL, Kurzcode, Domain, Tags und Gültigkeits-/Limit-Einstellungen anzeigen.
7. Tags und verfügbare Domains abrufen und bei unterstützten Operationen verwalten.
8. Basis-Analytics für Server, Short URL und Tag anzeigen.
9. URLs kopieren und über Android Sharesheet teilen.
10. Lade-, Leer-, Offline-, Authentifizierungs-, Berechtigungs- und Fehlerzustände verständlich behandeln.

### Erweiterter Umfang nach MVP

- QR-Code lokal aus der vollständigen Kurz-URL generieren.
- Erweiterte Besuchsdetails und Filter.
- Bulk-Aktionen, sofern API-Verträge und UX dies sicher erlauben.
- Favoriten und lokale Anzeigepräferenzen.
- Optionale dynamische Redirect-Regeln nur nach gesonderter API- und UX-Spezifikation.

## 2. Plattform und Build-Vorgaben

| Eigenschaft | Vorgabe |
| --- | --- |
| Plattform | Android |
| Sprache | Kotlin |
| UI Toolkit | Jetpack Compose |
| Designsystem | Material 3 |
| Architektur | Single Activity, MVVM/UDF |
| minSdk | API 26 (Android 8.0) |
| compileSdk / targetSdk | API 36 / API 36 |
| Build | Gradle Kotlin DSL |
| Dependency Management | Gradle Version Catalog |
| JDK | 21 |
| Application ID | `xyz.maralex.linkpilot` |
| App-Anzeigename | LinkPilot |

Toolchain: Gradle 9.3.1, AGP 9.1.1, Kotlin 2.2.10 und Compose BOM 2024.09.00. Diese Versionen entsprechen der Build-Basis der Referenzprojekte DashXO und Hearo. AGP 9 aktiviert Kotlin-Unterstützung nativ; Android-Module wenden deshalb kein separates `org.jetbrains.kotlin.android`-Plugin an. Die Versionen sind zentral gepinnt und in ADR-0009 dokumentiert.

## 3. Verbindungsprofile und API-Key-Verwaltung

### Profilmodell

Ein gespeicherter Eintrag entspricht genau einem API-Key und enthält:

- Anzeigename (Pflicht, frei wählbar)
- Shlink-Server-Basis-URL (Pflicht)
- API-Key (Pflicht, verschlüsselt gespeichert)
- lokale, stabile Profil-ID
- optional ermittelte Server-/API-Fähigkeiten und letzte erfolgreiche Verbindung

Mehrere Profile dürfen dieselbe Server-URL haben. So kann derselbe Server beispielsweise mit einem Admin-Key und einem Read-only-Key separat hinterlegt werden. Profile werden anhand ihrer lokalen Profil-ID unterschieden.

### Aktionen

- Profil hinzufügen
- Profil bearbeiten (Name und Server-URL; API-Key bei Bedarf ersetzen)
- Verbindung testen
- Profil aktivieren/wechseln
- Profil lokal löschen

### URL-Normalisierung

- Eingabe muss eine absolute HTTPS-URL sein.
- Hostname und optionaler Port bleiben erhalten.
- abschließende Slashes werden entfernt.
- Query- und Fragmentbestandteile sind nicht erlaubt.
- Bereits eingetragene API-Pfade wie `/rest` oder `/rest/vX` werden erkannt und mit verständlicher Validierung behandelt, nicht blind doppelt angehängt.
- Keine automatische URL-Umschreibung, die auf einen anderen Host führen könnte.

### Verbindungstest

1. Eingaben lokal validieren.
2. Anfrage an einen geeigneten authentifizierten, nicht-destruktiven API-Endpunkt senden.
3. HTTP-Status und Problem-Details auswerten.
4. Serverprofil nur bei erfolgreicher Prüfung als verbunden markieren.
5. Erkannte Server-/API-Fähigkeiten soweit zuverlässig verfügbar speichern.
6. API-Key nie in Fehlermeldungen anzeigen.

### Profilwechsel und Berechtigungsisolation

- Aktives Profil wird explizit ausgewählt.
- Listen, Details, Cache, Analytics und Mutationen sind an eine Profil-ID gebunden, nicht nur an eine Server-URL.
- Profile mit identischer Server-URL, aber unterschiedlichen API-Keys behalten vollständig getrennte Berechtigungs- und Datenkontexte.
- Beim Wechsel dürfen keine Daten des vorherigen Profils im neuen Kontext erscheinen.
- Asynchrone Antworten eines alten Profils dürfen keinen neuen Screen überschreiben.
- Bei 401/403 wird nur das betroffene Profil als Authentifizierungs-/Berechtigungsproblem markiert.

## 4. REST-Kommunikation

### Gemeinsame Header

| Header | Wert |
| --- | --- |
| `X-Api-Key` | API-Key des aktiven Profils |
| `Accept` | `application/json` |
| `Content-Type` | `application/json` bei JSON-Request-Bodies |

### Fehlervertrag

Shlink dokumentiert Fehler nach Problem Details. Data-Layer muss mindestens folgende Felder verarbeiten:

- `type`: maschinenlesbarer Fehler-Identifier
- `title`: kurzer Fehlername
- `detail`: Serverbeschreibung
- `status`: HTTP-Status

Zusätzliche Fehlerfelder bleiben verfügbar, wenn sie für feldbezogene Validierung relevant sind. Die UI zeigt nutzerfreundliche lokalisierte Meldungen und niemals ungefilterte Stacktraces oder Secrets.

### Statusbehandlung

| Status / Fall | Verhalten |
| --- | --- |
| 2xx | Antwort validieren und mappen |
| 400 | Validierungs-/fachlichen Fehler anzeigen |
| 401 | API-Key ungültig, deaktiviert oder abgelaufen; Profil als Auth-Problem markieren |
| 403 | Zugriff auf die angefragte Operation verweigert; Shlink-API-Key-Rollen sind Daten-/Operationsbeschränkungen und keine generischen Read-only-Rollen |
| 404 | Ressource nicht vorhanden oder Endpunkt nicht verfügbar; Kontext berücksichtigen |
| 409 | Konflikt, z. B. bereits verwendeter Custom Slug |
| 429 | Rate Limit; Retry-Information beachten, falls vorhanden |
| 5xx | Serverfehler; Wiederholung nur bei sicherer Idempotenz |
| Timeout / DNS / TLS | getrennte Verbindungsdiagnose, keine Secret-Ausgabe |

## 5. Funktionale API-Bereiche

Die Short-URL-Endpunkte und die in EP4 verwendeten Request-/Response-Schemas sind in `docs/EP4-API-CONTRACT.md` festgehalten und durch MockWebServer-Vertragstests abgesichert.

| Bereich | Erforderliche Operationen |
| --- | --- |
| Health / Verbindung | Authentifizierter, nicht-destruktiver Verbindungstest |
| Short URLs | Liste, Erstellen, Details/Parse, Bearbeiten, Löschen |
| Tags | Liste, Erstellung und unterstützte Tag-Zuordnung |
| Domains | Verfügbare Domains auflisten |
| Visits | Allgemeine Statistiken, Statistiken je Kurz-URL und Tag |
| Erweiterte Besuche | Filter/Pagination und Besuchsdetails soweit API-Version/Server dies unterstützen |

### Short URL – Erstellen

Vorgesehene Felder, abhängig von Serverfähigkeit und API-Schema:

- Ziel-URL (Pflicht)
- Custom Slug (optional)
- Domain (optional)
- Titel (optional)
- Tags (optional)
- Gültig ab / bis (optional)
- Maximale Besuche (optional)
- Weitere Shlink-Optionen nur, wenn sie im unterstützten API-Vertrag vorhanden sind.

Die UI muss Eingaben serverseitig validieren lassen und Fehler wie nicht eindeutige Slugs gezielt darstellen.

### Short URL – Bearbeiten und Löschen

- Bearbeiten nur mit Feldern, die die API für die jeweilige Serverversion unterstützt.
- Löschen erfordert Bestätigung mit erkennbarer Kurz-URL/Slug.
- Keine automatische Wiederholung eines Lösch- oder Erstellungsrequests nach unklarem Netzwerkabbruch.
- Nach erfolgreicher Mutation gezieltes Aktualisieren der betroffenen Listen/Details.

## 6. EP4 – implementierte Short-URL-Funktionen

- Serverseitige Pagination, Suche, Domain- und Tag-Filter.
- Erstellen mit Ziel-URL, Custom Slug, Domain, Titel und Tags.
- Details mit Besuchszahlen, Tags, Domain und Gültigkeits-/Limit-Metadaten.
- Bearbeiten ausschließlich der im Shlink-PATCH-Vertrag unterstützten Felder.
- Löschen nach expliziter Bestätigung.
- API-Fehler 400/401/403/404/409/422/429/5xx werden mit lokalisierten Hinweisen behandelt.
- Profilwechsel invalidiert laufende Leseantworten; parallele Schreibaktionen werden serialisiert/verhindert.

## 7. Analytics

- Zeiträume und Filter werden an die API übergeben, soweit unterstützt.
- ISO-8601-Werte werden inklusive Offset geparst.
- Zeitzonen werden nicht stillschweigend entfernt.
- Summen, eindeutige Besuche und Besuchsdetails werden semantisch getrennt dargestellt.
- Daten mit API-Rollenbeschränkung werden nicht als vollständige globale Statistik ausgegeben.
- Leere Ergebnisse sind kein Fehler.
- Die App erfindet keine Geo-/Browserdaten, die die Instanz nicht liefert.

## 8. QR und Teilen

Shlinks QR-Code-Generierung ist in der aktuellen Installationsdokumentation als deprecated gekennzeichnet. Daher wird die App nicht von einem Shlink-QR-Endpunkt abhängig sein. QR-Codes sollen lokal aus der finalen Kurz-URL erzeugt werden. Das konkrete QR-Paket wird in EP5 anhand Wartung, Lizenz, Offlinefähigkeit und Tests ausgewählt.

Teilen nutzt Android Sharesheet. Kopieren/Teilen ist eine bewusste Nutzeraktion. Die App sendet keine URL an fremde Dienste, außer der Nutzer wählt explizit eine Ziel-App.

## 9. Persistenz und Datenschutz

- Verbindungsprofil-Metadaten lokal speichern.
- Jeden API-Key separat verschlüsselt speichern.
- Verschlüsselung mit Android Keystore-geschütztem AES-GCM-Schlüssel.
- Kein Secret in Backup, Export, Logs, Crash Reports oder UI-State.
- Lokales Löschen eines Profils löscht nur dessen lokale Metadaten und Secret; kein automatischer Widerruf des API-Keys auf dem Server und keine Löschung serverseitiger Short URLs.
- Keine Telemetrie ohne gesonderte spätere Produktentscheidung.
- Analytics-Daten werden standardmäßig nicht dauerhaft lokal archiviert.

## 10. UI-Informationsarchitektur

Primäre Navigation:

- **Dashboard**: ausgewähltes Verbindungsprofil, Überblick und Schnellaktionen.
- **Short URLs**: Suche, Filter, Liste, Erstellen und Details.
- **Analytics**: globale und objektbezogene Statistiken des aktiven Profils.
- **Tags**: Tag-Übersicht und Zuordnung.
- **Verbindungen**: Profile und API-Key-Zugänge.
- **Einstellungen**: Darstellung, Verhalten, Datenschutz und App-Informationen.

Die Navigation kann auf schmalen Displays als Navigation Bar und auf größeren Displays adaptiv dargestellt werden. Die konkrete Navigation-Komponente wird in EP2 mit der stabilen AndroidX-Version festgelegt.

Jeder Screen berücksichtigt:
- Initial Loading
- Refreshing
- Content
- Empty
- Recoverable Error
- Permission/Auth Error
- Offline/Connection Error

## 11. Internationalisierung und Barrierefreiheit

- UI-Strings über Android-Ressourcen, nicht hardcodiert in Composables.
- Startsprache Deutsch; englische Übersetzungen als zweite Sprache.
- Locale-aware Datum, Uhrzeit und Zahlen.
- Semantische Labels für Icons und Aktionen.
- Skalierbare Schrift, ausreichende Kontraste und Touch-Zielgrößen.
- Dynamische Farben optional, aber mit konsistentem Fallback-Theme.

## 12. Qualitäts- und Abnahmekriterien

- API-Key wird nicht im Klartext persistiert oder protokolliert.
- HTTPS/TLS wird korrekt validiert.
- Mehrere Verbindungsprofile können unabhängig verwaltet werden.
- Mehrere Profile mit identischer Server-URL, aber unterschiedlichen API-Keys funktionieren unabhängig.
- Profilwechsel isoliert Daten, Berechtigungen und laufende Requests.
- API-Fehler 400/401/403/404/409/429/5xx werden korrekt unterschieden.
- Create/Edit/Delete-Flows behandeln Fehler und unklare Netzwerkzustände sicher.
- Paging und Filter blockieren die UI nicht.
- Unit- und Vertragstests decken Domain und Data ab.
- UI-Tests decken Navigation und kritische Benutzerflüsse ab.
- Dokumentation stimmt mit implementiertem Verhalten überein.

## 13. Festlegungen und verbleibende Entscheidungen

| Thema | EP1-Vorschlag | Status |
| --- | --- | --- |
| Multi-Server | Ja, mehrere Profile | Bestätigt |
| Application ID | `xyz.maralex.linkpilot` | Bestätigt |
| minSdk | API 26 | Für EP2 festgelegt |
| HTTP | Klartext-HTTP deaktiviert | Für EP2 festgelegt |
| Sprache | Deutsch + Englisch | Ressourcen angelegt |
| API-Kompatibilität | Aktuelle Shlink-API-Version; Vertrag in EP3 verifizieren | Festlegung der Implementierungsphase |
| QR | Clientseitig | Für spätere Phase vorgesehen |

## 14. Referenzen

- [Shlink API Overview](https://shlink.io/documentation/api-docs/)
- [Authentication](https://shlink.io/documentation/api-docs/authentication/)
- [Error Management](https://shlink.io/documentation/api-docs/error-management/)
- [API Key Roles](https://shlink.io/documentation/api-docs/api-key-roles/)
- [API Key Role Semantics](https://shlink.io/documentation/api-docs/api-key-roles/)
- [Shlink Install from dist file – QR deprecation](https://shlink.io/documentation/install-dist-file/)
- [Shlink API Specification](https://api-spec.shlink.io/)
- [Android Architecture Recommendations](https://developer.android.com/topic/architecture/recommendations)
