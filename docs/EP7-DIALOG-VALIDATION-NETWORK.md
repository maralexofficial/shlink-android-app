# EP7 – Dialog UX, Instance Validation & Network Resilience

**Projekt:** LinkPilot  
**Repository:** maralexofficial/shlink-android-app  
**Arbeitsziel:** `main`  
**Freigabe:** 2026-11-26  
**Status:** Freigegeben; Umsetzung begonnen

## Verbindlicher Git-Workflow

- Sämtliche Arbeiten erfolgen direkt auf `main`.
- Keine Feature-, Fix- oder sonstigen Arbeitsbranches.
- Keine Pull Requests.
- Jeder Commit basiert auf dem zuvor gelesenen aktuellen `main`-Head und wird mit Expected-SHA-Prüfung veröffentlicht.

## Ziele

1. Einheitliche, navy-basierte Dialogoberflächen statt grauer Standard-Dialoge.
2. Dialoginhalte passen sich dem Inhalt an; lange Formulare bleiben scrollbar und berücksichtigen die Bildschirmtastatur.
3. Short-URL-Erstellung wird in drei verständliche Schritte aufgeteilt: Ziel, Zuordnung, Prüfung & Erstellung.
4. Neue Instanzen werden vor dem lokalen Speichern mit Server und API-Key geprüft.
5. Bei Änderungen an Server-URL oder API-Key ist vor dem Übernehmen ein erneuter Verbindungstest erforderlich. Ein leer gelassener API-Key behält den bisherigen Schlüssel.
6. Zentrale Erkennung fehlender Internetverbindung und ein Retry-/Reload-Zustand für API-abhängige Bereiche.
7. Internet-Ausfall, DNS-Fehler, TLS-Fehler, HTTP-Fehler und ungültige Zugangsdaten werden getrennt kommuniziert.
8. Offline bleiben lokale Einstellungen und lokale Profilverwaltung erreichbar.

## Sicherheits- und Datenregeln

- Ein nicht erreichbarer Server oder ungültiger API-Key darf kein neues Verbindungsprofil erzeugen.
- Der Verbindungstest darf den API-Key weder loggen noch in Fehlermeldungen ausgeben.
- API-Keys bleiben ausschließlich im geschützten Credential-Vault.
- Ein fehlgeschlagener Test darf keine teilweise gespeicherten Profile oder Zugangsdaten hinterlassen.
- Bei Bearbeitung wird der vorhandene API-Key nur dann ersetzt, wenn ein neuer Schlüssel eingegeben und erfolgreich geprüft wurde.
- Netzwerkstatus des Geräts allein gilt nicht als Nachweis, dass das Internet erreichbar ist; entscheidend ist ein tatsächlicher Verbindungsversuch.

## Umsetzung

- [x] EP7-Umfang und Abnahmekriterien dokumentiert.
- [x] Dialog-Farbpalette im Design System auf LinkPilot-Navy ausgerichtet.
- [x] Scrollbare Dialoginhalte mit begrenzter Höhe; weitere Dialogvereinheitlichung bleibt offen.
- [x] Short-URL-Erstellungsassistent (3 Schritte).
- [x] Verbindungstest für noch nicht gespeicherte Instanzdaten.
- [x] Speichern neuer Instanzen ausschließlich nach erfolgreichem Test.
- [x] Erneuter Test bei geänderter URL oder geändertem API-Key.
- [x] First-Run-Setup auf Test-vor-Speichern umstellen.
- [x] Zentraler Network-Monitor mit `ACCESS_NETWORK_STATE`.
- [x] Globaler Offline-Banner mit Retry/Reload für Profil- und Short-URL-Daten.
- [ ] Fehlerklassifizierung und verständliche deutsche Meldungen.
- [x] Unit-Tests für Kandidatenprüfung ohne Persistierung und Credential-Wiederverwendung.
- [ ] Automatisierte Tests für Offline-/Retry-UI.
- [ ] Architektur- und Projekt-Dokumentation aktualisieren.

## Qualitätssicherung

- [ ] Gradle Unit-Tests erfolgreich.
- [ ] Android Lint erfolgreich.
- [ ] Debug-Build erfolgreich.
- [ ] CI auf dem finalen Commit grün.
- [ ] Manuelle Samsung-Prüfung per DEBUG APK: Dialogfarben, Scrollen, Tastatur, Wizard, falscher API-Key, nicht erreichbarer Server, Offline-/Retry-Verhalten.
- Emulator-Tests sind kein Bestandteil der CI.

## Abnahme

EP7 wird erst abgeschlossen, wenn alle fachlichen und technischen Punkte umgesetzt, automatisiert geprüft und die manuellen Samsung-Prüfungen erfolgreich durchgeführt wurden.
