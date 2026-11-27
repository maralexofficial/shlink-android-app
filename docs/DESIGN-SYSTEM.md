# LinkPilot Design System

**Stand:** 2026-11-27  
**Einführung:** Audit-Phase 6.2

Dieses Dokument beschreibt die verbindlichen visuellen Basiselemente für Compose-Oberflächen. Neue und überarbeitete Screens verwenden die zentralen Theme-Tokens und UI-Komponenten, statt lokale Varianten für dieselben Elemente zu definieren.

## Theme-Tokens

| Bereich | Token | Verwendung |
| --- | --- | --- |
| Farben | `MaterialTheme.colorScheme` | Primär-/Sekundärfarben, Oberflächen, Text, Konturen und Fehlerzustände |
| Typografie | `MaterialTheme.typography` | Material-3-Hierarchie; Überschriften fett, Titel semibold |
| Kleine Rundung | `shapes.extraSmall` – 12 dp | Eingabefelder und kompakte Controls |
| Standard-Rundung | `shapes.small` – 12 dp | Kleine Controls und Chips |
| Card-Rundung | `shapes.medium` – 18 dp / `shapes.large` – 24 dp | Cards und größere Flächen |
| Dialog-Rundung | `shapes.extraLarge` – 28 dp | Dialogcontainer |

Dark- und Light-Color-Schemes bleiben vollständig über `LinkPilotTheme(darkTheme)` auswählbar. Der Systemmodus wird durch die übergeordnete Theme-Auswahl aufgelöst.

## Abstands-Tokens

Datei: `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotComponents.kt`

`LinkPilotSpacing` stellt die Stufen `compact` (8 dp), `standard` (12 dp), `section` (16 dp), `screen` (20 dp) und `spacious` (24 dp) bereit. Neue Layouts sollen diese Stufen bevorzugen und lokale Sonderwerte begrenzen.

## Gemeinsame Compose-Komponenten

Datei: `app/src/main/java/xyz/maralex/linkpilot/ui/LinkPilotComponents.kt`

- `LinkPilotCard`: einheitliche Card-Form, Oberfläche, Elevation, Innenabstand und Standardabstand zwischen Elementen.
- `LinkPilotAlertDialog`: einheitliche Dialogform, Container-/Textfarben und optionale Sekundäraktion.
- `SecondaryActionButton`: sekundäre Aktion mit einheitlicher Mindesthöhe, Kontur und deaktiviertem Zustand.
- `DestructiveActionButton`: destruktive Aktion mit Fehlerfarbrolle.
- `StatusBanner`: Erfolg-/Fehlerzustände mit semantisch passenden Theme-Farben.

## Layout-Grundsätze

- Screens verwenden ein konsistentes Außenraster und klar getrennte Inhaltsgruppen.
- Cards gruppieren zusammengehörige Informationen; verschachtelte Cards nur bei echter inhaltlicher Trennung.
- Dialoginhalte bleiben scrollbar und Aktionen erhalten ausreichend Touch-Höhe.
- Sekundäre Informationen verwenden `onSurfaceVariant`; technische Rohdaten sollen nicht ohne Kontext als primäre Inhalte erscheinen.
- Fehler, Erfolg, Laden und leere Zustände unterscheiden sich über Theme-Farbrollen und verständliche Beschriftungen.
- Neue sichtbare Texte müssen aus den strukturierten deutschen/englischen Locale-Katalogen kommen.

## In Phase 6.2 vereinheitlichte Oberflächen

- Theme-Typografie und Shape-Tokens.
- Gemeinsame Cards, Aktionsbuttons, Statusbanner und Dialoge.
- Instanzprofil-Cards und Profil-Dialoge.
- Short-URL-Cards sowie Detail- und Löschdialoge. Die Detailansicht gruppiert Kurzlink, Zieladresse, Besuchszahl und Metadaten.
- Settings-Cards.

## Abgrenzung

Die vollständige First-Run-Neugestaltung gehört zu Phase 6.3. URL-Preview-Verhalten und Fallback gehören zu Phase 6.4. Der zusätzliche Tab „Allgemein“ gehört zu Phase 6.5. Diese Phasen werden durch 6.2 nicht vorweggenommen.
