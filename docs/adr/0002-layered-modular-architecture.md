# ADR-0002: Modulare Schichtenarchitektur

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

Es gibt keine bestehende Struktur. Die App benötigt Netzwerkzugriff, lokale sichere Persistenz, Domänenlogik, mehrere Feature-Screens und Tests.

## Entscheidung

Die initialen Gradle-Module sind:

- `:app`
- `:core:domain`
- `:core:data`
- `:core:designsystem`

Feature-Bereiche bleiben zunächst in fachlich getrennten Packages innerhalb von `:app`. Domain bleibt frei von Android- und Data-Abhängigkeiten. Data implementiert Domain-Repository-Interfaces.

## Begründung

- Klare Verantwortlichkeiten und gerichtete Abhängigkeiten.
- Fachlogik kann JVM-seitig getestet werden.
- Keine übermäßige Anzahl kleiner Module zu Projektbeginn.
- Erweiterung um Feature-Module bleibt möglich.

## Konsequenzen

- Repository-Interfaces und Use Cases werden in Domain definiert.
- API-DTOs und Persistenz bleiben in Data.
- UI und Navigation verbleiben zunächst in App.
- Abhängigkeitsregeln müssen in Reviews und CI geprüft werden.

## Alternativen

- Ein einzelnes App-Modul: weniger Setup, aber schwächere technische Grenzen.
- Ein Modul je Feature von Anfang an: aktuell unnötige Build- und Wartungskomplexität.
