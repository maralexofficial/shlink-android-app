# Phase 7.10 – WP-06 / ARCH-701: Short-URL-UI-Verantwortlichkeiten

**Datum:** 2026-11-30  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Status:** Refactoring committed; CI-Verifikation läuft.

## 1. Freigabe und Scope

Phase 7.10 wurde nach erfolgreicher Android-CI und erfolgreichem manuellen DEBUG-APK-Test für das nächste P1-Arbeitspaket freigegeben. Der Umsetzungsschritt bearbeitet innerhalb von WP-06 gezielt ARCH-701 (Short-URL-Screen) und die damit verbundene kleine Importbereinigung CODE-701.

WP-06 enthält weitere unabhängige Findings. ARCH-702 (LinkPilotApp), DATA-701 (RetrofitShortUrlRepository) und ARCH-705 (Designsystem-Modul) sind ausdrücklich nicht Teil dieses Umsetzungsschritts und bleiben offen.

## 2. Ausgangsbefund

`ShortUrlsScreen.kt` enthielt Screen-Komposition, Karten-/Listenkomponenten, Editor-Dialog sowie Preview-Composable und vollständige WebView-/Snapshot-/Dateicache-Infrastruktur in einer Datei. Damit waren UI-Komposition, Form-Interaktion und plattformabhängiges Preview-Rendering unnötig gekoppelt.

## 3. Umsetzung

Die Verantwortlichkeiten wurden ohne fachliche oder visuelle Verhaltensänderung aufgeteilt:

| Datei | Verantwortung |
| --- | --- |
| `ShortUrlsScreen.kt` | Screen-Komposition, State-Anbindung, Listen-/Detail-/Löschdarstellung |
| `ShortUrlComponents.kt` | Short-URL-Karten, Listenzeile und Editor-Dialog |
| `ShortUrlPreview.kt` | Compose-Preview-Komponente und UI-Zustand |
| `ShortUrlPreviewRenderer.kt` | WebView-Lifecycle, Snapshot-Erzeugung, Cache-TTL/Pruning und Rendering-Infrastruktur |

Die Preview-Komponente ruft den Renderer weiterhin nur bei aktivierter Preview-Einstellung auf. Die Preview-Infrastruktur ist aus der Screen- und UI-Komponenten-Datei entfernt. Bestehende Cache-Policy und deren JVM-Tests wurden nicht verändert.

Die ursprünglichen doppelten Imports in `ShortUrlsScreen.kt` sind durch die gezielte Importaufteilung entfallen.

## 4. Abnahmekriterien / Grenzen

- Screen enthält keine WebView-, Bitmap-, Activity- oder Dateisystem-Infrastruktur.
- Editor, Karten-/Listenkomponenten und Preview sind unabhängig von der Screen-Datei aufrufbar.
- Preview kann über die bestehende Einstellung weiterhin deaktiviert werden.
- Bestehende Datenflüsse, Navigation, Layout und CRUD-Callbacks bleiben unverändert.
- Keine Android-Instrumentationstests und keine Emulatorläufe.
- Gerätespezifisches Preview-Verhalten wird manuell auf echter Hardware geprüft.

## 5. Nicht Bestandteil / weiterhin offen

- **ARCH-702:** LinkPilotApp in Navigation Shell, Drawer/Routing, Dashboard und Connectivity aufteilen.
- **DATA-701:** Retrofit-Repository in API-Vertrag, Client-Factory, Mapper und Fehlerbehandlung aufteilen.
- **ARCH-705:** App-unabhängige Komponenten gezielt in `:core:designsystem` verschieben.
- **CODE-701:** Responsive Header-Duplikat abschließend bereinigen, falls die Extraktion ohne Layoutänderung möglich ist.
- **WP-07 und P0-Gates:** unverändert offen, soweit nicht separat nachgewiesen.

## 6. Projektregeln

Direkte Commits ausschließlich auf `main`; keine Pull Requests. Kein Release-Build, keine Versionserhöhung und keine Veröffentlichung. REL-701 bleibt unverändert: gemeinsamer geschützter DEBUG-/Release-Keystore.

## 7. Verifikation

Android CI für den aktuellen Phase-7.10-Commit muss JVM-Tests, Lint sowie DEBUG- und Release-Assembly erfolgreich abschließen. Erst danach gilt der Refactoring-Schritt als CI-verifiziert. Die bereits erfolgte manuelle DEBUG-APK-Abnahme aus Phase 7.9 ersetzt nicht die manuelle Preview-Abnahme nach dieser Änderung.

## 8. Commitfolge

- `9d598dc0279385b0fe10d4a74cfcdfde40e01067` – Short-URL-Cards und Editor extrahiert
- `219d9b1ee24a4247a693665828a318beb055cdb5` – Preview-Rendering aus Screen extrahiert
- `1450332dfdab2c0da5a74e829f114eb82de65da8` – Screen auf Komposition reduziert
- `a66f2edee61ea2dab65e918798e5a5ab4f7cd59a` – Renderer/Cache weiter von Preview-Composable getrennt
- `fee4f5e170cb47510cc8dbd539c5d174ec733985` – Preview-Composable bereinigt

## 9. Ergebnis

ARCH-701 ist strukturell umgesetzt. Der Status wird nach erfolgreicher CI und manueller Geräteprüfung final geschlossen. WP-06 als Gesamtpaket bleibt offen, bis ARCH-702, DATA-701 und ARCH-705 separat umgesetzt und verifiziert sind.
