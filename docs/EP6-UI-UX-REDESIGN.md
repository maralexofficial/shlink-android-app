# EP6 – HEARO Dark UI Redesign

**Projekt:** LinkPilot  
**Repository:** maralexofficial/shlink-android-app  
**Arbeitsziel:** `main`  
**Start:** 2026-11-26  
**Status:** Implementierung auf `main`; Build-, Test- und Geräteabnahme ausstehend

## Verbindlicher Git-Workflow

- Sämtliche Arbeiten erfolgen direkt auf `main`.
- Es werden keine Feature-, Fix- oder sonstigen Arbeitsbranches erstellt.
- Es werden keine Pull Requests angelegt.
- Commits erfolgen direkt auf `main`; CI wird anschließend auf dem resultierenden Commit geprüft.

## Ziel

Die bisherigen Screens werden in eine moderne, konsistente und responsive Android-Oberfläche überführt. HEARO ist die verbindliche visuelle Referenz. Dark Mode wird vollständig umgesetzt und geprüft, bevor ein Light Mode begonnen wird.

## Designvorgaben

- Navy-basierter Hintergrund und abgestufte Navy-Surfaces.
- Türkis/Grün als Primärakzent für Aktionen und aktive Zustände.
- Helle Primärtexte und gut lesbare Sekundärtexte.
- Keine losgelösten grauen Standard-Cards.
- Konsistente Card-, Button-, Input-, Divider- und Statusgestaltung.
- Keine festen Bildschirmhöhen oder fest verdrahteten Gerätebreiten.

## Informationsarchitektur

### Global
- Instanz-Manager
- App-Einstellungen

### Aktive Instanz
- Dashboard
- Short URLs
- Domains
- Tags
- Instanzeinstellungen

## Umsetzung

- [x] HEARO-orientierte Dark-Farbpalette im Design System.
- [x] Responsive adaptive Grid-Basis für Instanz-Cards.
- [x] Instanz-Formular aus der Manager-Übersicht herausgelöst.
- [x] Instanz hinzufügen und bearbeiten in einem fokussierten Dialog.
- [x] Instanz-Cards mit Aktivstatus, Verbindungstest und Aktionen.
- [x] Einheitliche, klar erkennbare Secondary- und Destructive-Buttons – auch innerhalb von Cards und Dialogen.
- [x] Einheitliche Status-Banner für Erfolgs- und Fehlermeldungen; Verbindungstest als visuelle Referenz.
- [x] Short-URL-, Domain-, Tag- und Dashboard-Aktionen auf sichtbare Button-Komponenten umgestellt.
- [x] Short-URL-Übersicht mit responsiven Cards, Suche, Filterstatus und Pagination.
- [x] Domains als eigener responsiver Screen.
- [x] Tags als eigener responsiver Screen.
- [x] Dashboard als adaptive Kartenübersicht.
- [x] Instanzeinstellungen von globalen App-Einstellungen getrennt.
- [x] Architektur-Dokumentation aktualisiert.

## Fachliche Grenzen

- Domains werden serverseitig in Shlink verwaltet. LinkPilot zeigt die verfügbaren Domains an und verwendet sie bei der Short-URL-Erstellung.
- Tags können in Shlink nicht unabhängig gespeichert werden. Sie werden einer Short URL zugeordnet und beim Erstellen/Bearbeiten gespeichert.

## Qualitätssicherung

- [ ] Gradle Unit-Tests erfolgreich.
- [ ] Android Lint erfolgreich.
- [ ] Debug-Build erfolgreich.
- [ ] Navigation und Back-Verhalten per DEBUG.apk auf dem Samsung-Gerät geprüft.
- [ ] Layout auf Smartphone geprüft.
- [ ] Navigation und Filterwechsel manuell geprüft.
- [ ] Keine Regression der Shlink-API-Funktionen.
- [ ] Vollständiger CI-Lauf auf dem finalen Commit grün.

## Abnahme

EP6 wird erst abgeschlossen, wenn der reguläre CI-Lauf (Unit-Tests, Lint und Debug-Build) grün ist und die App per DEBUG.apk auf dem Samsung-Gerät manuell geprüft wurde. Emulator-Tests sind kein Bestandteil der CI. Light Mode ist nicht Bestandteil von EP6.
