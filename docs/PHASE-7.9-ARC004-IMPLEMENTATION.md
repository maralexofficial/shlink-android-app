# Phase 7.9 – ARC-004: ViewModel-Verantwortlichkeiten

**Datum:** 2026-11-30  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Status:** Implementierung committed; finale CI-Verifikation läuft.

## 1. Freigabe und Scope

Phase 7.9 wurde ausdrücklich für ARC-004 freigegeben. Ziel war die inkrementelle Trennung von Request-Koordination, Operationsynchronisierung und Presentation-Fehlermapping aus den beiden betroffenen ViewModels. StateFlow/UI-State und die fachlichen Use Cases bleiben in ihren bisherigen Zuständigkeiten.

Nicht Bestandteil dieser Phase sind die Aufteilung großer UI-/Data-Dateien (WP-06), ein DI-Framework, Änderungen am Navigation-/UI-Verhalten, Signing-/Keystore-/Workflow-Änderungen oder die manuellen P0-Geräteprüfungen.

## 2. Umgesetzte Trennungen

### 2.1 Request-Koordination

Neue Klasse: `RequestGeneration`.

- Verwaltet monotone Request-Generationen.
- Stellt `next()` und `isCurrent(token)` bereit.
- `ShortUrlsViewModel` verwendet getrennte Instanzen für Listen- und Metadatenrequests.
- `ConnectionProfilesViewModel` verwendet eine Instanz für Refresh-Requests.
- Job-Cancellation und Veröffentlichung des UI-States bleiben bewusst im jeweiligen ViewModel.

Damit ist die technische Prüfung, ob eine Antwort noch zur neuesten Anfrage gehört, aus der konkreten State-Logik ausgelagert. Die vorhandenen Profil-/Generation-Guards bleiben erhalten.

### 2.2 Operationsynchronisierung

Neue Klasse: `ViewModelOperationGate`.

- Synchrones `tryAcquire()` reserviert eine nicht parallel ausführbare Operation vor dem Start der Coroutine.
- `release()` wird in den vorhandenen `finally`-Pfaden aufgerufen.
- `ShortUrlsViewModel` nutzt den Gate für Create/Update/Delete.
- `ConnectionProfilesViewModel` nutzt ihn für Save/SetActive/Delete.
- Der separate Indikator für Verbindungstests bleibt bestehen, da er eine andere UI-Semantik hat.

Die bisherige Regel, nicht-idempotente Short-URL-Mutationen während eines laufenden Schreibvorgangs nicht parallel zu starten, bleibt erhalten.

### 2.3 Presentation-Fehlermapping

Neue Klasse: `ShortUrlUiErrorMapper`.

- Domain-Fehlerkategorien werden außerhalb des ViewModels auf die bestehenden UI-Fehler-Keys abgebildet.
- HTTP-/Retrofit-/Data-Details gelangen nicht in den Mapper.
- Die Fallback-Keys und die bisherige Zuordnung bleiben unverändert.

## 3. Geänderte Dateien

Neu:
- `app/src/main/java/xyz/maralex/linkpilot/ui/RequestGeneration.kt`
- `app/src/main/java/xyz/maralex/linkpilot/ui/ViewModelOperationGate.kt`
- `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlUiErrorMapper.kt`
- `app/src/test/java/xyz/maralex/linkpilot/ui/ViewModelCoordinationTest.kt`

Angepasst:
- `app/src/main/java/xyz/maralex/linkpilot/ui/ShortUrlsViewModel.kt`
- `app/src/main/java/xyz/maralex/linkpilot/ui/ConnectionProfilesViewModel.kt`

Bestehende ViewModel-Regressionstests bleiben unverändert und prüfen weiterhin unter anderem Debounce, Profilbindung, verspätete Antworten, Metadaten-Generationen, parallele Mutationen, Save-Reservierung und Verbindungstests. Neue JVM-Tests prüfen die isolierten Hilfsklassen.

## 4. Bewusst unverändert

- UI-State/StateFlow bleibt in den ViewModels.
- Domain Use Cases bleiben die fachlichen Ausführungsgrenzen.
- Keine pauschale Zerlegung der ViewModels in zahlreiche Klassen.
- Keine Änderung am öffentlichen UI-Verhalten, an Navigation oder Layouts.
- Keine Android-Instrumentation-/Emulator-Tests.
- WP-06 bleibt offen und ist nicht Teil dieser Phase.
- REL-701 bleibt unverändert: gemeinsamer geschützter DEBUG-/Release-Keystore.

## 5. Verifikation

Die GitHub Actions Android CI wird für den aktuellen `main`-Commit ausgeführt. Sie umfasst gemäß Workflow JVM-Tests, Lint sowie DEBUG- und Release-Assembly. Der abschließende Run und sein Ergebnis werden nach Abschluss separat festgehalten.

Eine grüne CI ist keine manuelle Geräteabnahme. Die manuelle DEBUG-APK-Prüfung durch den Nutzer bleibt anschließend erforderlich; ebenso die noch offenen P0-Prüfungen.

## 6. Commitfolge

- `9068080d408aeb93671374335a578f129af6ca2b` – Operation-Gate
- `df6c4e88cfabc6075a5dd413c2c5ae3ded3307c5` – Request-Generation
- `06f0c43f794dc130ea4f41c075e9b8c029a85ef2` – Presentation-Error-Mapper
- `eda34e15e614c8d12216085c5800db47febc5395` – Helper-Regressionstests
- `cb0c242ca89cb980c96aa20e13e2dc76deb7ac88` – Short-URL-ViewModel umgestellt
- `5f438f78c34974792e698a9cfe06a9e069a38f5a` – Connection-Profile-ViewModel umgestellt
- `b2d8bd9e6f2b8454afe05aa38579ee7282bb3915` – verbliebene Generation-Guards korrigiert

## 7. Abnahme

ARC-004 ist technisch umgesetzt, vorbehaltlich erfolgreicher CI auf dem finalen Commit und der anschließenden manuellen Geräteverifikation. WP-06 bleibt separat offen. Phase 7.10 darf erst nach gesonderter Freigabe gestartet werden.
