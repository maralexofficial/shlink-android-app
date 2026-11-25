# ADR-0005: Direkte Integration über Shlinks REST API

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

Shlink stellt eine REST API bereit. Die App soll Short URLs, Tags, Domains und Besuchsstatistiken verwalten. Die offizielle API verlangt Authentifizierung und beschreibt Fehlerantworten.

## Entscheidung

Die App kommuniziert direkt mit der REST API der vom Nutzer konfigurierten Instanz. Es wird kein eigener Backend-Proxy vorausgesetzt.

Verbindliche technische Leitplanken für die Implementierung:

- `X-Api-Key` für Authentifizierung.
- `Accept: application/json` bei jeder Anfrage.
- Problem-Details-Fehler strukturiert verarbeiten.
- API-Version und Pfade zentral kapseln.
- API-Verträge gegen die zum Implementierungszeitpunkt aktuelle offizielle OpenAPI-Spezifikation verifizieren.
- Keine automatischen Wiederholungen nicht-idempotenter Schreiboperationen.

QR-Codes werden nicht von einem Shlink-QR-Endpunkt abhängig gemacht; die QR-Erzeugung soll lokal erfolgen, da die Shlink-Installationsdokumentation die QR-Code-Generierung als deprecated kennzeichnet.

## Begründung

- Nutzer behalten die Kontrolle über Server und Daten.
- Kein eigener Betrieb oder zentrale Speicherung von API-Schlüsseln.
- Direkte Nutzung des offiziellen Funktionsumfangs.
- Weniger Infrastruktur und geringere Angriffsfläche.

## Umsetzung in EP3

- Retrofit und OkHttp bilden den HTTP-Transport.
- API-Keys werden pro Profil über einen Request-Interceptor als `X-Api-Key` gesetzt.
- Jede Anfrage akzeptiert `application/json`.
- Der authentifizierte Verbindungstest verwendet `GET /rest/v3/short-urls?itemsPerPage=1`; `/rest/health` wird nur zur Erreichbarkeitsprüfung genutzt.
- Fehlerantworten werden als Shlink-Problem-Details verarbeitet; API-Key-Inhalte werden vor Anzeige in Fehlerdetails redigiert.

## Konsequenzen

- Nutzer benötigen eine erreichbare Shlink-Instanz und einen gültigen API-Key.
- API-Versionen und Rollenbeschränkungen müssen berücksichtigt werden.
- API-Kompatibilität wird mit Vertragstests abgesichert.
- Keine automatische API-Key-Verwaltung in der App, da diese laut Shlink-Dokumentation serverseitig über CLI erfolgt.

## Alternativen

- Eigener Proxy-Backenddienst: abgelehnt, weil zusätzliche Infrastruktur und zentrale Secret-Verarbeitung erforderlich wären.
- Datenbankzugriff: abgelehnt, da er interne Implementierungsdetails koppelt und die REST API umgeht.
