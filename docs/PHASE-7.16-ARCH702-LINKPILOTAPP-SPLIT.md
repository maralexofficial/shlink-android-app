# Phase 7.16 – ARCH-702: LinkPilotApp aufteilen

**Datum:** 2026-12-01  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Basiscommit:** `7de9729972a5ea37576674be1c2811f5c8de3db0`  
**Status:** Implementiert; CI-Verifikation ausstehend  
**Finding:** ARCH-702

## 1. Ziel und Scope

Die bisherige `LinkPilotApp.kt` bündelte App-Einstieg, Startup-Zustände, Navigation/Drawer, Dashboard, Instanzdetails und Connectivity-Überwachung. Die Phase zerlegt diese Verantwortlichkeiten in klar abgegrenzte UI-Dateien.

Unverändert bleiben:
- First-Run-/Startup-Entscheidung anhand des Connection-Profile-States.
- Navigation destinations, Stack-/Back-Verhalten und Reset bei Profilwechsel.
- Drawer-Inhalte, Reihenfolge, Maße, Auswahlzustände und Schließverhalten.
- Dashboard-, Instanz- und Offline-Darstellung.
- Einstellungen-Parameter und Callback-Verkabelung.
- ConnectivityManager-Callback-Lifecycle.

Keine fachliche Funktion, kein Design, keine Navigation und kein Datenfluss wurden absichtlich geändert.

## 2. Neue Dateistruktur

- `LinkPilotApp.kt`: Kompositionswurzel und Startup-/First-Run-Routing.
- `StartupStatusScreen.kt`: Lade- und Fehlerzustände beim App-Start.
- `MainNavigationShell.kt`: Navigationszustand, Back-Handler, Scaffold, Top-Bar und Zielrouting.
- `AppNavigationDrawer.kt`: Drawer-Sheet und globale/instanzbezogene Navigationseinträge.
- `DrawerSectionLabel.kt`, `DrawerItem.kt`: Drawer-Präsentationskomponenten.
- `DashboardScreen.kt`, `DashboardAction.kt`: Dashboard und Aktionskarten.
- `InstanceSettingsScreen.kt`: aktive Instanzdetails.
- `OfflineStatusBanner.kt`: Offline-Hinweis und Retry-Aktion.
- `rememberNetworkAvailability.kt`: ConnectivityManager-Beobachtung und Lifecycle.

Jede Composable-Präsentationskomponente liegt in einer eigenen Datei. Die Dateien verbleiben im bestehenden UI-Package und App-Modul; es entstehen keine neuen Modulabhängigkeiten.

## 3. Risiken und Schutzmaßnahmen

- NavigationState bleibt an `activeProfile?.id` gebunden.
- Die vorhandene Navigation-API und die Zielzuordnung werden unverändert verwendet.
- DrawerState und CoroutineScope verbleiben in der Navigation-Shell.
- Drawer-Items rufen weiterhin denselben zentralen Navigate-Pfad auf; dadurch bleibt das Schließen des Drawers konsistent.
- NetworkCallback wird weiterhin in `DisposableEffect` registriert und beim Dispose deregistriert.
- Keine Android-Instrumentationstests oder Emulator-Jobs; manuelle Geräteabnahme bleibt der vorgesehene UI-Verifikationsweg.

## 4. Verifikation

Auszuführen auf dem finalen Commit:
- `./gradlew --no-daemon test lint assembleDebug assembleRelease`
- Android CI muss für denselben Commit erfolgreich sein.
- Manuelle Sichtprüfung der Startup-/First-Run-Übergänge, Drawer-Navigation, Profilwechsel, Dashboard, Instanz-Einstellungen und Offline-/Retry-Anzeige.

## 5. Abgrenzung

Phase 7.16 bearbeitet ausschließlich ARCH-702. Keine Umsetzung von DATA-701, Domain/API-Vertragsänderungen, Designsystem-Extraktion oder UX-Neugestaltung. Diese bleiben den späteren, separat freizugebenden Phasen vorbehalten.
