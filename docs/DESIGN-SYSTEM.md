# LinkPilot Design System

**Stand:** 2026-11-28  
**Einführung:** Audit-Phase 6.2 und Nachbesserung

Dieses Dokument definiert die verbindlichen visuellen Basiselemente für alle Compose-Oberflächen. Farben, Dialoge, Cards, Eingabefelder und Statusdarstellungen werden zentral über Theme-Tokens und gemeinsame Komponenten gesteuert.

## Farbpalette

### Dark Theme – Navy Blue

| Rolle | Wert | Verwendung |
| --- | --- | --- |
| Background | `#050C18` | App-Hintergrund |
| Surface | `#0B1728` | Cards, Dialoge und primäre Inhaltsflächen |
| Surface variant | `#11243A` | Abgesetzte Informationsgruppen und Eingabeflächen |
| On surface | `#F3F7FC` | Primäre Texte |
| On surface variant | `#C0CDDC` | Sekundäre Texte und Beschreibungen |
| Primary | `#18C99A` | Interaktionen, Links und Statusakzente |
| Outline | `#49617B` | Sichtbare Feld- und Flächenkonturen |

Türkis ist eine Akzentfarbe und keine Oberflächenfarbe. Es darf nicht als dunkler Dialog- oder Card-Hintergrund eingesetzt werden.

### Light Theme

Das bestehende helle Farbschema bleibt erhalten. Beide Themes werden über `LinkPilotTheme(darkTheme)` ausgewählt.

## Dialogregeln

- Jeder App-Dialog verwendet `LinkPilotAlertDialog`.
- Dialogcontainer verwenden explizit `MaterialTheme.colorScheme.surface`.
- Tonal Elevation ist 0 dp, damit Material 3 keine Akzentfarbe in die Dialogoberfläche mischt.
- Titel und Inhalt verwenden kontrastreiche `onSurface`-Farben.
- Sekundäre Texte verwenden `onSurfaceVariant`.
- Innere Informationsgruppen verwenden eine deckende `surfaceVariant`-Fläche.
- Lange Inhalte müssen scrollbar und URLs umbrechbar bzw. auswählbar sein.
- Aktionen müssen auf schmalen Displays bedienbar bleiben.

## Typografie und Formen

| Bereich | Token | Verwendung |
| --- | --- | --- |
| Typografie | `MaterialTheme.typography` | Überschriften fett, Titel semibold |
| Kleine Rundung | `shapes.extraSmall` – 12 dp | Kompakte Controls |
| Standard-Rundung | `shapes.small` – 12 dp | Kleine Controls und Chips |
| Card-Rundung | `shapes.medium` – 18 dp / `shapes.large` – 24 dp | Cards und größere Flächen |
| Dialog-Rundung | `shapes.extraLarge` – 28 dp | Dialogcontainer |

## Abstände

`LinkPilotSpacing` stellt kompakt (8 dp), standard (12 dp), section (16 dp), screen (20 dp) und spacious (24 dp) bereit.

## Gemeinsame Compose-Komponenten

- `LinkPilotCard`: einheitliche Card-Form, Oberfläche, Elevation und Innenabstand.
- `LinkPilotAlertDialog`: zentraler Dialog mit expliziter Theme-Oberfläche und ohne Tonal-Farbüberlagerung.
- `SecondaryActionButton` und `DestructiveActionButton`: einheitliche Aktionshöhe und semantische Farben.
- `StatusBanner`: Erfolg-/Fehlerzustände mit semantischen Farbrollen.

## First Run

Der First-Run ist ein eigener, scrollbarer Einrichtungsbildschirm. Er verwendet dieselben Navy-/Türkis-Tokens, eine klare Einführung, einen Verbindungsschritt, verständliche Feldbeschreibungen, Statusfeedback und eine primäre Speicheraktion. Alle sichtbaren Texte stammen aus den strukturierten de/en-Locale-Katalogen.

## URL-Details

Die Detailansicht trennt Kurzlink, Zieladresse, Aufrufe und Metadaten in eigenständige Informationsgruppen. URLs sind auswählbar, lange Inhalte scrollbar und Sekundärtexte kontrastreich. Die Gruppen verwenden Navy-Oberflächen; Türkis bleibt auf Links und Kennzahlen beschränkt.

## Layout- und Accessibility-Grundsätze

- Screens verwenden ein konsistentes Außenraster und klar getrennte Inhaltsgruppen.
- Sekundäre Informationen verwenden gut lesbares `onSurfaceVariant`.
- Fehler, Erfolg, Laden und leere Zustände unterscheiden sich über semantische Farbrollen und verständliche Beschriftungen.
- Touch-Ziele sollen mindestens 48 dp hoch sein.
- Dialoge und First-Run müssen bei kleinen Displays und großen Schriftgrößen scrollbar bleiben.
- Neue sichtbare Texte müssen aus den strukturierten deutschen/englischen Locale-Katalogen kommen.

## Verifikation und Grenzen

JVM-Tests, Lint sowie Debug-/Release-Assembly werden über CI geprüft. Die visuelle Abnahme, TalkBack, dynamische Schriftgrößen und WebView-Verhalten benötigen zusätzlich eine manuelle Prüfung auf einem realen Android-Gerät. Es werden keine Emulator- oder Android-Instrumentationstests ausgeführt.


## Allgemeine App-Einstellungen und Short-URL-Darstellung

Die Einstellungen im Tab **Allgemein** gelten instanzübergreifend und werden in DataStore gespeichert.

- **Darstellung:** Kartenansicht oder kompakte Listenansicht.
- **Website-Vorschauen:** Ein-/Ausschalter für die Kartenansicht. Bei deaktivierter Option werden keine Preview-WebViews gestartet. In der Listenansicht sind Vorschauen immer deaktiviert.
- **Einträge pro Seite:** 10, 20, 50 oder 100. Die Auswahl wird als Shlink-Server-Pagination verwendet.
- **Pagination-Steuerung:** Zurück-/Weiter-Aktionen erscheinen nur bei mehr als einer verfügbaren Seite. Bei einer einzelnen Seite wird die Steuerung vollständig ausgeblendet.
- **Filter/Suche/Seitengröße:** Änderungen starten die Ergebnisabfrage wieder auf Seite 1.

Standardwerte für bestehende Installationen: Kartenansicht, Vorschauen aktiviert, 20 Einträge pro Seite.
