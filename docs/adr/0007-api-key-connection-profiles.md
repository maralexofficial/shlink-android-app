# ADR-0007: Ein Verbindungsprofil pro API-Key

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

LinkPilot soll mehrere API-Keys speichern können. API-Keys können unterschiedliche Rollen und Berechtigungen besitzen. Außerdem kann ein Nutzer mehrere Shlink-Server betreiben oder denselben Server mit unterschiedlichen Schlüsseln verwenden.

Ein reines Serverprofil mit einem einzigen API-Key wäre für diesen Anwendungsfall zu unflexibel.

## Entscheidung

Jeder gespeicherte Verbindungsprofileintrag repräsentiert genau einen API-Key-Zugang und enthält:

- eine stabile lokale Profil-ID,
- einen frei wählbaren Anzeigenamen,
- die Shlink-Server-Basis-URL,
- genau einen API-Key.

Mehrere Einträge dürfen dieselbe Server-URL besitzen. Damit sind mehrere API-Keys derselben Shlink-Instanz mit unterschiedlichen Namen und Berechtigungen möglich.

Der aktive Verbindungsprofileintrag wird explizit ausgewählt. Sämtliche API-Aufrufe, Datenansichten, Caches und Mutationen werden an dessen Profil-ID gebunden, nicht nur an die Server-URL.

API-Keys werden getrennt von Profilmetadaten und verschlüsselt gespeichert. Jeder Schlüssel wird nur für Requests des ausgewählten Profils verwendet.

## Konsequenzen

- Profilwechsel muss Berechtigungs- und Datenkontexte strikt isolieren.
- Antworten laufender Requests müssen gegen veraltete Profilkontexte abgesichert werden.
- Fehler 401/403 betreffen nur das verwendete Profil.
- Das Entfernen eines Profils löscht lokale Daten und den lokalen Secret-Eintrag, widerruft aber nicht automatisch den API-Key auf dem Shlink-Server.
- Tests müssen mehrere Profile mit identischer URL und unterschiedlichen API-Keys abdecken.
- Die UI benötigt eine verständliche Liste mit Profilname, Server und Möglichkeit zum Wechseln, Hinzufügen, Bearbeiten und Entfernen.

## Alternativen

- Ein API-Key pro Server: abgelehnt, da mehrere Rollen/Keys auf derselben Instanz nicht sauber abbildbar wären.
- API-Key ohne Serverbindung: abgelehnt, da ein Schlüssel nur im Kontext der zugehörigen Shlink-Instanz sinnvoll und sicher verwendbar ist.
