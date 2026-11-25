# EP4 – Verifizierter Shlink-v3-API-Vertrag

**Stand:** 2026-11-25  
**Quelle:** Offizielle Shlink-OpenAPI-Spezifikation im Repository `shlinkio/shlink`, `develop`, `docs/swagger/swagger.json` und referenzierte Pfad-/Definitionsdateien.  
**API-Version in LinkPilot:** `v3`

## Short-URL-Liste

`GET /rest/v3/short-urls`

Unterstützte Parameter, die EP4 verwendet:

| Parameter | Zweck |
| --- | --- |
| `page` | 1-basierte Seitennummer |
| `itemsPerPage` | Anzahl Einträge pro Seite |
| `searchTerm` | Suche in `longUrl` und `shortCode` |
| `tags[]` | Include-Filter für Tags |
| `tagsMode` | `any` oder `all` |
| `domain` | Domain-Filter; `DEFAULT` für Default-Domain |
| `orderBy` | Nur dokumentierte Feld-/Richtungswerte |

Antwort: `shortUrls.data` enthält Short URLs; `shortUrls.pagination` enthält `currentPage`, `pagesCount`, `itemsPerPage`, `itemsInCurrentPage` und `totalItems`.

## Short URL erstellen

`POST /rest/v3/short-urls`

Pflichtfeld:
- `longUrl`

Optionale Felder aus dem verifizierten Schema:
- `customSlug`
- `domain`
- `title`
- `tags`
- `validSince`, `validUntil`, `maxVisits`
- `crawlable`, `forwardQuery`
- `pathPrefix`, `findIfExists`, `shortCodeLength`

EP4 UI verwendet die zentralen Felder Ziel-URL, Custom Slug, Domain, Titel und Tags. Weitere Meta-Optionen bleiben außerhalb des EP4-Umfangs, solange sie nicht für die Umsetzung zwingend erforderlich sind.

Tags werden beim Erstellen an die Short URL gebunden. Es gibt keinen separaten Create-Tag-Endpunkt in diesem v3-Vertrag.

## Details, Bearbeiten und Löschen

- `GET /rest/v3/short-urls/{shortCode}` – Details; optionaler `domain`-Parameter zur Auflösung domaingebundener Short Codes.
- `PATCH /rest/v3/short-urls/{shortCode}` – Bearbeiten.
- `DELETE /rest/v3/short-urls/{shortCode}` – Löschen; optionaler `domain`-Parameter ist für domaingebundene Codes zu berücksichtigen.

PATCH unterstützt laut `ShortUrlEdition.json`:
- `longUrl`
- `validSince`, `validUntil`, `maxVisits`
- `tags`
- `title`
- `crawlable`
- `forwardQuery`

PATCH unterstützt **nicht** `customSlug` oder `domain`. Diese Felder werden nach dem Erstellen in der Detail-/Bearbeiten-UI als nicht editierbar behandelt.

Delete kann bei erreichten Visit-Limits mit HTTP 422 abgelehnt werden. HTTP 404 bedeutet, dass der Short Code (ggf. in Kombination mit Domain) nicht gefunden wurde.

## Domains und Tags

- `GET /rest/v3/domains` – `domains.data` liefert `domain` und `isDefault`; die Default-Domain wird als eigener Eintrag mit `isDefault=true` dargestellt.
- `GET /rest/v3/tags` – `tags.data` liefert die verfügbaren Tag-Namen. Pagination und `searchTerm` sind optional.

## Sicherheits- und Fehlerregeln

- Authentifizierung ausschließlich über `X-Api-Key`; `Accept: application/json`.
- API-Key und Ergebnisdaten bleiben an die aktive Profil-ID gebunden.
- Schreiboperationen erhalten keine automatischen Retries.
- 400: ungültige Eingaben; 401: Authentifizierung; 403: Zugriff auf Operation verweigert; 404: Ressource nicht gefunden; 409: Konflikt, sofern vom Endpunkt geliefert; 422: Löschbeschränkung; 429/5xx: Server-/Rate-Limit-Fehler.
- Fehlerdetails werden vor UI-Ausgabe auf Secret-Leaks geprüft/redigiert.

## Quellen

- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/swagger.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/paths/v1_short-urls.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/paths/v1_short-urls_{shortCode}.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/paths/v2_domains.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/paths/v1_tags.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/definitions/ShortUrl.json
- https://github.com/shlinkio/shlink/blob/develop/docs/swagger/definitions/ShortUrlEdition.json
