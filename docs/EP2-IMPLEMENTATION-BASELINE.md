# EP2 – Android-Projektbasis und Designsystem

**Projekt:** LinkPilot  
**Repository:** [maralexofficial/shlink-android-app](https://github.com/maralexofficial/shlink-android-app)  
**Branch:** `main`  
**Datum:** 2026-11-25  
**Freigabe:** EP2 erteilt; Application ID anschließend explizit bestätigt

## 1. Umfang

EP2 baut die technische Android-Grundlage auf: Gradle Wrapper und Version Catalog, App- und Core-Module, Compose-/Material-3-Theme, erste App-Hülle, Lokalisierungsressourcen, UI-Smoke-Test und CI-Workflow.

Nicht enthalten sind Shlink-Netzwerkzugriff, Verbindungsprofil-CRUD, API-Key-Persistenz, Short-URL-Funktionen, Analytics und produktive Datenmodelle. Diese gehören in spätere freizugebende Phasen.

## 2. Projektidentität und Toolchain

| Eigenschaft | Wert |
| --- | --- |
| Produktname | LinkPilot |
| Application ID / App-Namespace | `xyz.maralex.linkpilot` |
| minSdk | 26 (Android 8.0) |
| compileSdk / targetSdk | 36 / 36 |
| JDK | 21 |
| Gradle Wrapper | 9.3.1 |
| Android Gradle Plugin | 9.1.1 |
| Kotlin | 2.2.10 |
| Compose BOM | 2024.09.00 |
| App-Version | 0.1.0 (versionCode 1) |

Versionen sind fest gepinnt und folgen den in DashXO und Hearo verwendeten Referenzversionen. Der Wrapper prüft die offizielle SHA-256-Prüfsumme der Gradle-9.3.1-Distribution. AGP 9 stellt Kotlin für Android-Module nativ bereit; ein separates Kotlin-Android-Plugin wird nicht angewendet.

## 3. Modulstruktur

```text
:app
:core:domain
:core:data
:core:designsystem
```

- `:app`: Android-Einstieg, Activity und erste Compose-Oberfläche.
- `:core:domain`: plattformunabhängige Domänenbasis, noch ohne fachliche Implementierung.
- `:core:data`: Android-fähige Daten-/Integrationsschicht, noch ohne Shlink-Client.
- `:core:designsystem`: Material-3-Theme und wiederverwendbare UI-Basis.

## 4. Sicherheitsgrundlagen

- Internet-Berechtigung ist deklariert; API-Kommunikation ist noch nicht implementiert.
- Klartext-HTTP ist mit `usesCleartextTraffic=false` deaktiviert.
- Android-App-Backups sind bis zu einem expliziten Secret-sicheren Backup-Konzept deaktiviert.
- Keine API-Keys, Serverzugangsdaten oder Testschlüssel im Repository.

## 5. UI-Baseline

- Single Activity mit Jetpack Compose.
- Material-3-Theme mit systemabhängigem Hell-/Dunkelmodus.
- Deutsche Standardtexte und englische Ressourcen.
- Neutrale Startoberfläche als Platzhalter; noch keine Navigation oder produktiven Funktionen.
- Compose UI-Smoke-Test prüft den initialen Screen.

## 6. CI

`.github/workflows/ci.yml` validiert Pushes auf `main` und manuelle Starts:

1. JDK 21 und Android SDK einrichten.
2. Android-36-SDK-Komponenten installieren.
3. `./gradlew --no-daemon test lint assembleDebug` ausführen.

Zum ursprünglichen EP2-Zeitpunkt führte CI noch keine Emulator-Tests aus. Im weiteren Projektverlauf wurde die automatische CI erweitert: Sie führt inzwischen auch Compose-Instrumentierungstests auf einem Android-Emulator aus. Der signierte DEBUG-APK-Workflow bleibt davon strikt getrennt und wird ausschließlich manuell gestartet.

Der EP2-CI-Lauf #56 auf Commit `fc68936` wurde am 2026-11-25 erfolgreich abgeschlossen. Unit-Tests, Lint und Debug-APK-Build waren erfolgreich.

## 7. Grenzen

- Keine Shlink-API-Aufrufe oder Netzwerkclients.
- Keine Verbindungsprofile oder verschlüsselte API-Key-Speicherung.
- Keine produktive Navigation.
- Keine Release-/Signing-Konfiguration.
- Keine Pull Requests; Änderungen erfolgen direkt auf `main`.
