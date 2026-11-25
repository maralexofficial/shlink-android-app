# ADR-0003: Mehrere unabhängige Shlink-Serverprofile

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

Shlink ist selbst gehostet und kann in mehreren Instanzen betrieben werden. Ein Android-Client sollte nicht auf eine einzige URL oder Installation festgelegt sein.

## Entscheidung

LinkPilot unterstützt mehrere unabhängige Verbindungsprofile. Jedes Profil bindet einen frei wählbaren Namen, eine Server-Basis-URL und genau einen API-Key. Mehrere Profile dürfen dieselbe Server-URL verwenden. Jedes Profil speichert eine Basis-URL, Anzeigenamen und einen eigenen API-Key. Das aktive Profil wird explizit ausgewählt.

## Begründung

- Nutzer können private, produktive und Testinstanzen verwalten.
- Keine Bindung an einen einzelnen Anbieter oder Host.
- Klare Trennung von Zugangsdaten und Datenkontext.

## Konsequenzen

- Jede Anfrage muss einer Profil-ID zugeordnet sein.
- Cache und UI-State müssen beim Serverwechsel isoliert werden.
- Gleichzeitige Antworten eines vorherigen Profils dürfen den aktuellen Kontext nicht überschreiben.
- Profile können unabhängig getestet und entfernt werden.

## Alternativen

- Ein einzelner Server: einfacher, aber stark einschränkend.
- Automatische Servererkennung: unnötig und nicht zuverlässig ohne bekannte URL.
