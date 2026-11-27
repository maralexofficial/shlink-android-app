# EP5 – First-Run, HEARO Dark Theme und fachliche Navigation

**Stand:** 2026-11-27  
**Status:** Navigation, Theme-Auswahl und Deutsch/Englisch-Lokalisierung implementiert; CI erfolgreich; manuelle Geräteabnahme ausstehend

## Verbindliche Designrichtung

HEARO dient als visuelle Referenz. Dark Mode bleibt die primäre Designreferenz; zusätzlich steht eine helle Variante mit derselben Navy-/Türkis-/Grün-Markenpalette zur Verfügung. Die Palette verwendet ein tiefes Navy als App-Hintergrund, dunklere Navy-Flächen für Navigation und Karten, Türkis/Grün als Primärakzent sowie kontrastreiche helle und gedämpfte Texte. Material-3-Standardfarben dürfen nicht ungeprüft durchscheinen.

## Informationsarchitektur

- Dashboard
- Short URLs
- Domains
- Tags
- Instanz-Manager
- Instanzeinstellungen
- App-Einstellungen

Domains und Tags erhalten eigene Screens und sind nicht länger lediglich Dropdown-Filter in der Short-URL-Ansicht. Eine Auswahl auf dem Domain- oder Tag-Screen führt zur gefilterten Short-URL-Liste.

## Fachliche Grenzen der Shlink-API

- Domains können über die REST-API aufgelistet werden. Das Anlegen und die grundlegende Konfiguration von Domains erfolgt auf dem Shlink-Server, nicht über einen Domain-Create-Endpunkt.
- Tags können angezeigt und bei der Erstellung/Bearbeitung von Short URLs zugeordnet werden. Shlink v3 unterstützt keine unabhängigen, unzugeordneten Tags; neue Tags entstehen über Short-URL-Mutationen.
- Die Tags-Ansicht zeigt daher bestehende Tags und führt zur gefilterten Short-URL-Liste. Neue Tags werden im Short-URL-Editor erfasst und erst beim Speichern des Kurzlinks an Shlink übertragen.

## Drawer-Kategorien (Navigation-Phase 1)

Die globalen Bereiche im Navigation Drawer werden als eigenständige Abschnittsüberschriften dargestellt. „APP“ und „VERWALTUNG“ verwenden den primären Türkis-/Grün-Akzent, eine schmale vertikale Akzentmarkierung, eine kräftigere Typografie und zusätzliche vertikale Abstände. Die Einträge darunter bleiben normale auswählbare Navigationselemente. Die aktive Instanz bleibt als eigener Informationsblock zwischen den beiden Bereichen erhalten.

## Einstellungen – Navigation-Phase 2

Die App-Einstellungen sind in drei Bereiche gegliedert: „Aussehen“, „Sprache“ und „Über“. Ab einer verfügbaren Breite von 600 dp erscheinen horizontale Tabs. Unterhalb von 600 dp werden die Tab-Auswahlen vertikal angeordnet. Die Inhalte bleiben innerhalb des verfügbaren Platzes scrollbar; Tab-Beschriftungen werden nicht abgeschnitten. Die vorhandene Navy-/Türkis-/Grün-Farbpalette bleibt erhalten.

- „Aussehen“ bietet die Auswahl „Systemstandard“, „Hell“ und „Dunkel“. Die Auswahl wird global gespeichert, sofort angewendet und ist unabhängig von der aktiven Shlink-Instanz. „Systemstandard“ folgt `isSystemInDarkTheme()` von Android.
- „Sprache“ bietet „Systemstandard“, „Deutsch“ und „Englisch“. Die Auswahl wird global in DataStore gespeichert und sofort angewendet.
- „Über“ bündelt „Über Maralex“ und „Über LinkPilot“ in einem Tab.
- Die Tabs behalten ihre Auswahl bei einer normalen Neudarstellung des Screens; beim Verlassen und erneuten Öffnen startet die Ansicht wieder bei „Aussehen“.

## Lokalisierung – Phase 4

Die Lokalisierung verwendet sprachspezifische Asset-Ordner. Jede Sprache enthält dieselben neun JSON-Dateien mit identischen Key-Pfaden; nur die übersetzten Werte unterscheiden sich.

```text
app/src/main/assets/locales/
├── de/
│   ├── common.json
│   ├── navigation.json
│   ├── settings.json
│   ├── dashboard.json
│   ├── instances.json
│   ├── domains.json
│   ├── tags.json
│   ├── first_run.json
│   └── short_urls.json
└── en/
    └── [dieselben neun JSON-Dateien]
```

Die App lädt die Kataloge für die aufgelöste Sprache, flacht verschachtelte JSON-Strukturen zu punktadressierten Keys ab und stellt die Strings zentral über einen Compose-CompositionLocal bereit. „Systemstandard“ verwendet Englisch für Systemsprachen mit `en`-Präfix und fällt für andere Systemsprachen auf Deutsch zurück. Eine explizite Auswahl überschreibt die Systemsprache; ungültige gespeicherte Werte fallen auf „Systemstandard“ zurück.

Die Lokalisierung umfasst Navigation, Dashboard, Einstellungen, First-Run-Setup, Instanzverwaltung und Verbindungstests sowie Domains, Tags und die Short-URL-Verwaltung einschließlich Filter, Zustände, Detailansichten und Erstellen/Bearbeiten/Löschen-Dialoge.

## Korrekturumfang

- [x] Eigene HEARO-orientierte Dark-Farbpalette im Design System.
- [x] Dark Mode als aktives Theme unabhängig von der Android-Systemeinstellung.
- [x] Navigation um Domains und Tags erweitert.
- [x] Eigener Domain-Screen mit Standarddomain-Kennzeichnung.
- [x] Eigener Tag-Screen mit Suche und Navigation zur gefilterten URL-Liste.
- [x] Domain- und Tag-Dropdowns aus der Short-URL-Hauptansicht entfernt.
- [x] Neue Tags direkt beim Erstellen/Bearbeiten einer Short URL erfassbar.
- [x] Dashboard mit klaren Einstiegen in die drei Hauptbereiche.
- [x] Drawer-Kategorien „APP“ und „VERWALTUNG“ visuell von Navigationseinträgen abheben.
- [x] Einstellungen in „Aussehen“, „Sprache“ und „Über“ gliedern.
- [x] Responsive Tab-Anordnung: horizontal ab 600 dp, vertikal darunter.
- [x] Bestehende Über-Maralex- und Über-LinkPilot-Inhalte im Tab „Über“ bündeln.
- [x] Theme-Auswahl „Systemstandard“, „Hell“ und „Dunkel“ mit persistenter DataStore-Speicherung.
- [x] Systemmodus folgt der Android-Systemdarstellung; explizite Modi überschreiben sie.
- [x] Separate Light-Farbpalette mit LinkPilot-Akzentfarben.
- [x] JVM-Regressionstests für Theme-Auflösung und gespeicherte Werte.
- [x] Unit-Tests für Navigation-Back-Stack (Root, Push/Pop, Duplikate und Profil-Einstieg).
- [x] Sprachauswahl „Systemstandard“, „Deutsch“ und „Englisch“ mit persistenter Speicherung.
- [x] Neun JSON-Katalogdateien je Sprache unter `locales/de/` und `locales/en/`.
- [x] Identische JSON-Dateien und Key-Pfade in beiden Sprachordnern; Paritätsprüfung erfolgreich.
- [x] Lokalisierung aller oben aufgeführten App-Bereiche und Short-URL-Workflows.
- [x] JVM-Regressionstests für Sprachauflösung und Fallback.
- [x] GitHub Actions Android CI #384 erfolgreich: Unit-Tests und Android-Projektvalidierung einschließlich Debug- und Release-Assembly.
- [ ] Manuelle Prüfung per DEBUG.apk auf einem realen Samsung-Gerät: Navigation, Sprachwechsel Deutsch/Englisch/Systemstandard, Theme-Wechsel und zentrale Short-URL-Workflows.

## Abnahme

Die automatisierte technische Prüfung ist erfolgreich. GitHub Actions Lauf [#384](https://github.com/maralexofficial/shlink-android-app/actions/runs/45965289378) wurde mit Ergebnis `success` abgeschlossen; der Job „Validate Android project“ und sein Validierungs-/Test-/Assembly-Schritt waren erfolgreich. Es werden keine Android-Emulatoren oder Instrumentationstests in CI gestartet.

Die manuelle Geräteabnahme bleibt offen, bis die App per DEBUG.apk auf einem realen Gerät geprüft wurde. Die Phase ist damit automatisiert verifiziert, aber noch nicht vollständig manuell abgenommen. Neue Sprachen müssen einen eigenen Sprachordner mit denselben neun JSON-Dateien, derselben Struktur und denselben Keys erhalten.
