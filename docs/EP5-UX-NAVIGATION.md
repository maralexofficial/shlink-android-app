# EP5 – First-Run, HEARO Dark Theme und fachliche Navigation

**Stand:** 2026-11-26  
**Status:** Navigation und Theme-Auswahl implementiert; manuelle Geräteabnahme ausstehend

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
- [x] JSON-Kataloge für Deutsch und Englisch mit identischen Dateien und Keys.
- [x] Sprachressourcen in `app/src/main/assets/locales/{de,en}/` mit `common.json`, `navigation.json` und `settings.json`.
- [x] JVM-Regressionstests für Sprachauflösung und Fallback.
- [ ] Vollständige CI mit Unit-Tests, Android Lint sowie Debug- und Release-Build erfolgreich.
- [ ] Manuelle Prüfung per DEBUG.apk auf dem Samsung-Gerät: Drawer schließen, vorherigen Screen öffnen und Root-Verhalten prüfen.

## Abnahme

EP5 bleibt offen, bis der reguläre CI-Lauf grün ist und die Navigation per DEBUG.apk auf einem realen Gerät geprüft wurde. Es werden keine Android-Emulatoren in CI gestartet. Phase 4 implementiert die Sprachwahl und das JSON-Katalog-Grundgerüst. Aktuell werden die Einstellungen lokalisiert; weitere App-Bereiche müssen die gemeinsamen Kataloge schrittweise verwenden. Neue Sprachen erhalten eigene Sprachordner mit denselben JSON-Dateien, derselben Struktur und denselben Keys.
