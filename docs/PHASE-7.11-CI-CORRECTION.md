# Phase 7.11 – CI-Korrektur

Datum: 2026-11-30
Ausgangscommit: a198d73d46d5b18dacab31d89b77b60b272da014
Scope: Ausschließlich fehlende Compose-Imports korrigieren und den unnötigen weight-Import entfernen. Keine UI-/Verhaltensänderung.

## Befund aus CI #585
Workflow: https://github.com/maralexofficial/shlink-android-app/actions/runs/46369008569

- ShortUrlCard.kt: fehlender Import von androidx.compose.runtime.Composable; zusätzlich nicht zugänglicher direkter weight-Import.
- ShortUrlListItem.kt: fehlende Imports von Composable und androidx.compose.ui.unit.dp.

## Korrektur
- Composable in beiden Dateien explizit importiert.
- dp in ShortUrlListItem.kt importiert.
- Direkten weight-Import in ShortUrlCard.kt entfernt; der RowScope stellt die passende Erweiterung bereit.
- Keine Composable-Implementierung, Layoutparameter, Texte oder Interaktionen geändert.

## Verifikation
- CI #585 ist fehlgeschlagen und ist kein erfolgreicher Nachweis.
- Der Push dieses Korrekturcommits löst den regulären Android-CI-Workflow aus.
- Phase 7.11 gilt erst nach erfolgreichem CI-Lauf für genau diesen Commit als CI-verifiziert.
- Keine Emulator- oder Android-Instrumentationstests.
- Manuelle Preview-Prüfung auf realem Gerät bleibt separat offen.

## Projektgrenzen
- Direkter Commit auf main, kein Pull Request.
- REL-701 bleibt unverändert: derselbe geschützte Keystore für DEBUG und Release.
- Kein Release 1.0.0, solange P0-Gates offen sind.
