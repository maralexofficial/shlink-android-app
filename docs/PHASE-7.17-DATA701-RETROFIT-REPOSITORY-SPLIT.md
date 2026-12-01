# Phase 7.17 – DATA-701: RetrofitShortUrlRepository aufteilen

**Status:** Implementierung auf `main`; CI-/Regression-Verifikation ausstehend.  
**Finding:** DATA-701; ergänzend ARC-006/STAB-005.

## Umfang und Umsetzung

Die bisher monolithische `RetrofitShortUrlRepository.kt` wurde nach Verantwortlichkeiten zerlegt:

- `ShlinkShortUrlApi.kt`: Retrofit-Endpunkte und Transportvertrag für Shlink v3.
- `ProfileScopedShlinkApiFactory.kt`: profilbezogene Retrofit-/OkHttp-Stacks, Wiederverwendung und Invalidierung.
- `ShlinkResponseMapper.kt`: JSON-Parsing, Response-Mapping, HTTP-Fehlerdetails und Credential-Redaktion.
- `ShlinkApiException.kt`: transportneutrale Failure-Reason-Zuordnung und API-Fehlerobjekt.
- `RetrofitShortUrlRepository.kt`: Repository-Orchestrierung und Request-/Payload-Zusammenstellung.

## Erhaltene Sicherheits- und Lifecycle-Eigenschaften

- API-Key wird weiterhin nur vom Request-Interceptor für den jeweiligen Profil-Client verwendet.
- Im Client-Cache liegt weiterhin nur der SHA-256-Fingerprint, nicht der API-Key im Klartext.
- Jeder Profil-Client erhält seinen eigenen OkHttp-/Retrofit-Stack.
- Redirects bleiben deaktiviert; Connect-/Read-/Call-Timeouts bleiben 15/20/30 Sekunden.
- Profil-Invalidierung erhöht weiterhin den Generation-Counter, entfernt den Cache-Eintrag, bricht laufende Calls ab und leert den Connection-Pool.
- Ein während einer Profilinvalidierung gestartetes `apiFor` kann den Cache wegen des Generation-Guards nicht wieder befüllen.
- HTTP-Status bleibt für die Domain-Failure-Reason maßgeblich; ein abweichender Problem-Details-`status` bleibt nur diagnostisch erhalten.
- Secret-Redaktion in Titel, Detail und invalidElements bleibt erhalten.

## Tests

Die vorhandenen MockWebServer-Regressionstests bleiben bestehen. Ergänzt wurde `ProfileScopedShlinkApiFactoryTest.kt` mit Prüfungen für:

- parallele Requests zweier Profile ohne Credential-Vermischung,
- Neuerstellung des Clients bei Änderung von Server-URL und API-Key,
- Invalidierung nach Profilverlust und Neuerstellung nach Wiederherstellung.

Weitere bestehende Regressionen decken Client-Wiederverwendung, explizite Invalidierung, Redirect-Schutz, API-Key-Redaktion, Status-Mapping, Pagination und Response-Validierung ab.

## Änderungen

- `a4bc359` – `refactor(data): split Shlink repository transport responsibilities`
- `0c97fc9` – `test(data): verify profile-scoped Shlink client isolation`

**Abnahme:** Erst nach erfolgreichem Android-CI-Lauf auf dem finalen Commit. Keine Instrumentation-/Emulator-Tests. Kein Release oder Publish.
