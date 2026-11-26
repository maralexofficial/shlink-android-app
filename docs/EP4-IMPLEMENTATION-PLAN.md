# EP4 – Short-URL-Verwaltung

**Projekt:** LinkPilot  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Freigabe:** 2026-11-25 – ausdrücklich erteilt  
**Voraussetzung:** EP3 abgeschlossen; CI für den EP3-Stand grün  
**Status:** Umsetzung implementiert – abschließende CI- und Abnahmeprüfung ausstehend

**Implementierungsstand:** EP4.1–EP4.5 umgesetzt; API-Vertragstests ergänzt; Profilwechsel-/Request-Lifecycle gehärtet. EP4.6 wird mit der finalen grünen CI abgeschlossen.

## Ziel

Die App erhält eine vollständige erste Short-URL-Verwaltung für das explizit aktive Shlink-Verbindungsprofil. Die Umsetzung umfasst paginierte Listen, Suche/Filter, Erstellen, Custom Slugs, Domain-/Tag-Zuordnung, Details, Bearbeiten und Löschen mit Bestätigung.

Alle Requests, Ergebnisse und UI-Daten müssen strikt an die Profil-ID gebunden bleiben. Gleiche Server-URLs mit unterschiedlichen API-Keys bleiben getrennte Daten- und Berechtigungskontexte.

## Teilphasen

### EP4.1 – API-Vertrag und Domain-Grundlage
- Offizielle Shlink-OpenAPI-Schemas und unterstützte v3-Endpunkte für Short URLs, Domains und Tags verifizieren.
- Domain-Modelle, Filter-/Paging-Parameter, Repository-Verträge und Use Cases definieren.
- DTOs und Mapping von Domain-Typen trennen.
- API-Vertragstests für Pagination, Suche/Filter und Fehlerfälle vorbereiten.

### EP4.2 – Lesen, Pagination und Suche
- Short-URL-Liste für das aktive Profil laden.
- Serverseitige Pagination mit Lade-/Fehler-/Leerzuständen implementieren.
- Suche und API-seitig unterstützte Filter umsetzen.
- Doppelte Requests, Paging-Races und verspätete Antworten nach Profilwechsel verhindern.
- Tests für Pagination, Filter, Profilisolation und Fehlerfälle ergänzen.

### EP4.3 – Erstellen und Metadaten
- Create-Request mit Ziel-URL, optionalem Custom Slug, Domain, Titel und Tags implementieren – nur Felder, die der verifizierte API-Vertrag unterstützt.
- Domains und Tags für das aktive Profil laden und auswählbar machen.
- Eingaben validieren und API-Validierungsfehler verständlich abbilden.
- Schreibrequests nicht automatisch wiederholen.
- Tests für Request-Mapping, Validierung, Fehler und Profilbindung ergänzen.

### EP4.4 – Details und Bearbeiten
- Short-URL-Details laden und darstellen.
- Editierbare Felder gemäß offiziellem API-Vertrag bearbeiten.
- Nicht editierbare Felder klar als read-only darstellen.
- Erfolgreiche Änderungen gezielt in Listen-/Detailzustand übernehmen.
- Tests für Mapping, Aktualisierung, Fehler und Profilwechsel ergänzen.

### EP4.5 – Löschen und UX-Abschluss
- Löschen nur nach expliziter Bestätigung mit identifizierbarer Kurz-URL/Slug.
- Keine automatische Wiederholung bei unklarem Netzwerkabbruch.
- Lade-, Empty-, Error-, Offline- und Berechtigungszustände vervollständigen.
- Compose-UI-Tests für zentrale Short-URL-Flows ergänzen.

### EP4.6 – Dokumentation und vollständige Qualitätssicherung
- Architektur, technische Spezifikation, README, ADRs und EP4-Abschlussbericht aktualisieren.
- `./gradlew --no-daemon test lint assembleDebug` erfolgreich ausführen lassen.
- CI auf dem aktuellen `main` vollständig grün verifizieren.
- EP4 erst nach grüner CI und bestandenen Abnahmekriterien abschließen.

## Sicherheits- und Architekturregeln
- Kein API-Key in UI-State, Logs, Exceptions oder Test-Reports.
- API-Requests verwenden ausschließlich das explizit zugeordnete Profil.
- Keine Daten oder Ergebnisse zwischen Profilen wiederverwenden.
- HTTPS/TLS-Validierung und bestehende Redirect-Schutzregeln beibehalten.
- Keine automatischen Retries für Create, Update oder Delete.
- Domain bleibt frei von Android-, Retrofit- und DataStore-Abhängigkeiten.
- UI greift ausschließlich über ViewModels/Use Cases auf Daten zu.
- Bestehende Modulstruktur beibehalten; neue Gradle-Module nur bei nachgewiesenem Bedarf.
- Direkte Commits auf `main`; keine Pull Requests.

## Explizit nicht Teil von EP4
- Analytics und Besuchsstatistiken.
- QR-Code-Generierung.
- Bulk-Aktionen.
- Serverseitige API-Key-Verwaltung.
- Release-Signing oder Play-Store-Veröffentlichung.

## Abnahmekriterien
- Short URLs werden für das aktive Profil serverseitig paginiert geladen.
- Suche und vereinbarte Filter funktionieren ohne Vermischung der Profile.
- Erstellen unterstützt die verifizierten optionalen Felder inklusive Custom Slug, Domain und Tags.
- Details und Bearbeiten entsprechen exakt dem unterstützten Shlink-API-Vertrag.
- Löschen erfordert eine explizite Bestätigung.
- 400/401/403/404/409/422/429/5xx und Netzwerkfehler werden nachvollziehbar und lokalisiert behandelt.
- Profilwechsel und parallele Requests können keine fremden oder veralteten Ergebnisse anzeigen.
- Domain-/Data-Vertragstests sowie ViewModel-Tests für Paging und Profilwechsel sind ergänzt.
- Ein Compose-Instrumentierungstest prüft den Zustand ohne aktives Profil; CI führt ihn auf einem Android-Emulator aus.
- Dokumentation entspricht dem implementierten Verhalten.
- Vollständiger CI-Lauf (`test`, `lint`, `assembleDebug`) ist grün.
