# ADR-0008: Application ID für LinkPilot

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

Die Application ID ist die dauerhafte technische Identität der Android-App und beeinflusst Installation, Updates und Store-Veröffentlichung. Sie war in EP1 noch offen.

## Entscheidung

Die Application ID und der App-Namespace lauten `xyz.maralex.linkpilot`. Diese Kennung wurde vom Auftraggeber explizit bestätigt.

## Konsequenzen

- Alle Android-Module verwenden Namespaces unter `xyz.maralex.linkpilot`.
- Die App wird mit `applicationId = "xyz.maralex.linkpilot"` gebaut.
- Eine spätere Änderung ist als Migrationsentscheidung zu behandeln, nicht als kosmetische Umbenennung.
