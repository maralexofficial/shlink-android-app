# EP5 – First-Run-Erlebnis und App-Navigation

**Projekt:** LinkPilot  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Freigabe:** 2026-11-26 – ausdrücklich erteilt  
**Status:** Implementierung eingereicht; CI-Abnahme ausstehend

## Ziel

Die bestehende Oberfläche mit den Tabs „Verbindungen“ und „Short URLs“ wird durch einen klaren App-Einstieg und eine kontextbezogene Navigation ersetzt. Die getestete Farb- und Typografiesprache bleibt erhalten.

## Verbindliche UX-Entscheidungen

1. Beim Start prüft die App, ob bereits mindestens ein Shlink-Verbindungsprofil lokal eingerichtet ist.
2. Ohne Profil wird ein geführtes First-Run-Setup angezeigt.
3. Das Setup erfasst Profilname, HTTPS-Server-URL und API-Key, speichert das Profil und prüft anschließend die authentifizierte Verbindung.
4. Bei fehlgeschlagener Verbindung kann der Nutzer erneut testen oder mit dem gespeicherten Profil fortfahren.
5. Nach dem Setup steht die Navigation über einen klassischen, seitlich einfahrenden Drawer zur Verfügung, geöffnet über das Hamburger-Menü.
6. Globale Navigation: Instanz-Manager und Einstellungen.
7. Bei ausgewählter Instanz erweitert sich der Drawer um Dashboard, Short URLs und Instanzeinstellungen.
8. App-Einstellungen sind ein eigener Screen und unabhängig vom aktiven Instanzkontext.
9. Bestehende Profile, API-Key-Verschlüsselung und Short-URL-Funktionalität bleiben erhalten.

## Implementierte Änderungen

- [x] First-Run-Erkennung auf Basis gespeicherter Profile.
- [x] Geführter Setup-Screen mit maskierter API-Key-Eingabe.
- [x] Authentifizierter Verbindungstest nach dem Speichern.
- [x] Option, bei nicht erfolgreichem Verbindungstest fortzufahren.
- [x] Modal-Navigation-Drawer mit globalen Navigationseinträgen.
- [x] Dynamischer instanzbezogener Navigationsbereich.
- [x] Separater Screen für App-Einstellungen.
- [x] Dashboard-Einstieg für die aktive Instanz.
- [x] Bestehende Verbindungsverwaltung und Short-URL-Ansicht in die neue Navigation eingebunden.
- [x] First-Launch-Instrumentierungstest an den neuen Einstieg angepasst.
- [x] Architektur-Dokumentation aktualisiert.

## Bewusst nicht Teil von EP5

- Neue Shlink-API-Funktionen oder Analytics.
- Änderungen am API-Key-Sicherheitsmodell.
- Serverseitige API-Key-Verwaltung.
- Vollständige Dashboard-KPIs oder neue Short-URL-Funktionen.
- Neue Farben, Schriftarten oder ein Redesign der bestehenden Designsprache.

## Qualitätssicherung und Abnahme

- [ ] Unit-Tests erfolgreich.
- [ ] Android Lint erfolgreich.
- [ ] Debug-Build erfolgreich.
- [ ] First-Run-Instrumentierungstest in einer geeigneten Emulator-Umgebung erfolgreich.
- [ ] Navigation zwischen globalen und instanzbezogenen Screens manuell geprüft.
- [ ] Mehrere Profile einschließlich gleicher Server-URL mit unterschiedlichen API-Keys geprüft.
- [ ] Vollständiger CI-Lauf auf dem finalen Commit grün.

EP5 wird erst nach erfolgreicher Prüfung der verfügbaren CI-Jobs und der manuellen Android-Validierung als vollständig abgeschlossen markiert.
