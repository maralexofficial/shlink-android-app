# EP1 – Architektur und technische Spezifikation

**Projekt:** Shlink Android  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Datum:** 2026-11-25  
**Status:** Dokumentation erstellt; Architekturvorschläge warten auf fachliche Bestätigung  
**Umfang:** Analyse und Dokumentation; keine Implementierung

## 1. Ergebnis

EP1 hat die technische Zielarchitektur und den vorgesehenen Produktumfang für Shlink Android dokumentiert. Die Spezifikation basiert auf der EP0-Baseline und der aktuellen offiziellen Shlink-API-Dokumentation sowie den Android-Architekturempfehlungen.

Vorgeschlagen wird eine native Kotlin-/Jetpack-Compose-App mit Material 3, mehreren unabhängigen Serverprofilen und einer modularen Schichtenarchitektur.

## 2. Erstellte Dokumente

| Dokument | Inhalt |
| --- | --- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Architektur, Modulgrenzen, Datenfluss, Sicherheit und Tests |
| [TECHNICAL-SPECIFICATION.md](TECHNICAL-SPECIFICATION.md) | MVP-Funktionen, Plattformvorgaben, API-Verträge, UX und Abnahmekriterien |
| [ADR-Index](adr/README.md) | Übersicht aller Architekturentscheidungen |
| [ADR-0001](adr/0001-native-kotlin-compose.md) | Kotlin, Compose und Material 3 |
| [ADR-0002](adr/0002-layered-modular-architecture.md) | Modulare Schichtenarchitektur |
| [ADR-0003](adr/0003-multi-server-profiles.md) | Mehrere Serverprofile |
| [ADR-0004](adr/0004-credential-security.md) | API-Key-Schutz und HTTPS |
| [ADR-0005](adr/0005-direct-shlink-rest-api.md) | Direkte Shlink REST API |
| [README.md](../README.md) | Projektübersicht und Dokumentationseinstieg |

## 3. Wesentliche Vorschläge

1. Native Android-App mit Kotlin, Jetpack Compose und Material 3.
2. Module `:app`, `:core:domain`, `:core:data` und `:core:designsystem`.
3. Mehrere unabhängige Shlink-Serverprofile.
4. Direkte REST-Kommunikation mit der konfigurierten Shlink-Instanz.
5. API-Key im Header `X-Api-Key`; `Accept: application/json` für API-Aufrufe.
6. Strukturierte Verarbeitung von Problem-Details-Fehlerantworten.
7. HTTPS und Android-Keystore-geschützte API-Key-Verschlüsselung.
8. QR-Codes lokal generieren statt einen als deprecated dokumentierten Shlink-QR-Endpunkt vorauszusetzen.
9. Deutsche und englische UI als Ziel.
10. Keine App-Telemetrie und kein eigenes Backend als Standard.

## 4. Noch zu bestätigende Produktparameter

Diese Werte sind ausdrücklich Vorschläge und wurden nicht als endgültige Nutzerpräferenzen ausgegeben:

| Parameter | Vorschlag |
| --- | --- |
| Application ID | `xyz.maralex.shlink` |
| minSdk | API 26 (Android 8.0) |
| HTTP | Im MVP nicht unterstützen; HTTPS erforderlich |
| Serverprofile | Mehrere Instanzen |
| UI-Sprachen | Deutsch und Englisch |
| QR-Code | Lokale Generierung |

Die konkreten Toolchain-Versionen (JDK, Gradle, Android Gradle Plugin, Kotlin, Compose und Libraries) werden erst bei der Implementierung in EP2 anhand kompatibler stabiler Releases festgelegt.

## 5. API-Fakten aus offizieller Dokumentation

- Shlink verlangt `X-Api-Key` bei API-Aufrufen.
- Shlink empfiehlt `Accept: application/json`, da unerwartete Fehler andernfalls HTML liefern können.
- Fehlerantworten verwenden `application/problem+json` mit Feldern wie `type`, `title`, `detail` und `status`.
- Datumswerte werden als ISO-8601 mit Offset ausgetauscht.
- API-Key-Rollen können den sichtbaren Daten- und Funktionsumfang einschränken.
- Die Installationsdokumentation kennzeichnet die serverseitige QR-Code-Generierung als deprecated.

Quellen:
- https://shlink.io/documentation/api-docs/
- https://shlink.io/documentation/api-docs/authentication/
- https://shlink.io/documentation/api-docs/error-management/
- https://shlink.io/documentation/api-docs/api-key-roles/
- https://shlink.io/documentation/install-dist-file/
- https://api-spec.shlink.io/
- https://developer.android.com/topic/architecture/recommendations
- https://developer.android.com/develop/ui/compose/bom

## 6. Umfangskontrolle

| Prüfung | Ergebnis |
| --- | --- |
| Architektur und technische Spezifikation erstellt | Erfüllt |
| ADRs angelegt und verlinkt | Erfüllt |
| README als Dokumentationseinstieg aktualisiert | Erfüllt |
| Änderungen ausschließlich auf `main` | Erfüllt |
| Pull Request erstellt | Nein |
| Android-/Gradle-Implementierung begonnen | Nein |
| Kotlin-/Compose-Quellcode angelegt | Nein |
| Dependencies hinzugefügt | Nein |
| CI-Workflows angelegt | Nein |
| CI-/Build-Ausführung | Nicht möglich, da keine Buildbasis existiert |

## 7. Review und nächste Phase

Alle fünf ADRs haben den Status **Proposed**. Sie sind als konkrete Entscheidungsvorschläge dokumentiert und warten auf Bestätigung. Die offenen Parameter sind in der technischen Spezifikation separat aufgeführt.

Nach Bestätigung der Architektur und der offenen Produktparameter kann EP2 die Android-Projektbasis und das Designsystem aufbauen. Ohne diese Bestätigung beginnt keine Implementierung.

**EP1-Ergebnis:** Architektur und technische Spezifikation dokumentiert. Implementierung weiterhin unverändert nicht vorhanden.
