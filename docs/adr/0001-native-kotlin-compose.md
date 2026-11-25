# ADR-0001: Native Android-App mit Kotlin und Jetpack Compose

- **Status:** Proposed
- **Datum:** 2026-11-25

## Kontext

Das Repository enthält noch keine App-Implementierung. Das Projekt soll eine moderne, native Android-App werden. DashXO und Hearo dienen als Referenzprojekte; DashXO verwendet Kotlin, Compose und Material 3.

## Entscheidung

Vorgeschlagen werden Kotlin, Jetpack Compose, Material 3, Single Activity und unidirektionaler Datenfluss (UDF) mit ViewModels.

## Begründung

- Native Android-Integration und moderne UI-Werkzeuge.
- Compose erleichtert zustandsbasierte, testbare Oberflächen.
- Kotlin-Coroutines/Flow passen zu asynchronen API-Aufrufen.
- Material 3 liefert ein konsistentes Android-Designsystem.

## Konsequenzen

- UI wird deklarativ und zustandsbasiert implementiert.
- Composables enthalten keine Netzwerk- oder Geschäftslogik.
- Compose-, Kotlin- und Gradle-Versionen müssen kompatibel gewählt werden.
- UI-Tests und Accessibility werden von Anfang an berücksichtigt.

## Alternativen

- XML Views: ausgereift, aber für ein neues Projekt nicht bevorzugt.
- WebView/PWA: keine native Primärarchitektur und schlechtere Integration.
