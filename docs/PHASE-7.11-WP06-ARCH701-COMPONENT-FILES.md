# Phase 7.11 – WP-06 / ARCH-701: Einzeldateien für UI-Komponenten

**Datum:** 2026-11-30  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Freigabe:** Explizit durch Maintainer bestätigt.

## 1. Ziel und Scope

Die in Phase 7.10 eingeführte Sammeldatei `ShortUrlComponents.kt` wird aufgelöst. Jede eigenständige Short-URL-Composable erhält eine eigene Kotlin-Datei. Der Schritt ist ein reines Struktur-Refactoring; Darstellung, State, Callbacks und Nutzerverhalten bleiben unverändert.

## 2. Umsetzung

| Datei | Verantwortung |
| --- | --- |
| `ShortUrlCard.kt` | Kartenansicht einer Short URL |
| `ShortUrlListItem.kt` | Kompakte Listenzeile einer Short URL |
| `ShortUrlEditorDialog.kt` | Erstellen-/Bearbeiten-Dialog |

Die bisherige `ShortUrlComponents.kt` wurde entfernt. Imports wurden pro Datei auf die jeweilige Komponente zugeschnitten. Die Komponenten bleiben `internal`; es wurden keine öffentlichen API-Verträge verändert.

## 3. Architekturkonvention

Eigenständige Composables mit eigener UI-Verantwortung werden grundsätzlich in separaten Dateien abgelegt. Kleine, eng gekoppelte Hilfsfunktionen dürfen bei ihrer Komponente verbleiben. Eine künstliche Datei pro triviale Funktion ist nicht vorgeschrieben. Sammeldateien wie `Components.kt` sollen nicht mehrere unabhängige Verantwortlichkeiten bündeln.

## 4. Grenzen

Nicht Teil dieser Phase sind weitere WP-06-Refactorings wie ARCH-702 (LinkPilotApp), DATA-701 (Repository) oder ARCH-705 (Designsystem-Modul). Die manuelle Preview-Prüfung auf echter Hardware aus Phase 7.10 bleibt ein separater Abnahmepunkt.

## 5. Verifikation

- Android CI #584 auf dem vorherigen Stand war erfolgreich.
- Android CI für den Phase-7.11-Commit muss JVM-Tests, Lint sowie DEBUG- und Release-Assembly erfolgreich abschließen.
- Keine Android-Instrumentationstests und keine Emulatorläufe.
- Kein Release-Build außerhalb der bestehenden CI-Assembly; keine Veröffentlichung oder Versionsänderung.

## 6. Projektregeln

Direkte Commits ausschließlich auf `main`; keine Pull Requests. REL-701 bleibt unverändert. Kein Release 1.0.0 ohne vollständige P0-Release-Gate-Nachweise.
