# ADR-0009: Android-Buildbasis und Toolchain

- **Status:** Accepted
- **Datum:** 2026-11-25

## Kontext

EP2 benötigt eine reproduzierbare Android-Buildbasis. Versionen müssen stabil und untereinander kompatibel sein; dynamische Versionsbereiche würden Builds unnötig variabel machen.

## Entscheidung

Die initiale Buildbasis verwendet:

| Komponente | Version |
| --- | --- |
| JDK | 21 |
| Gradle Wrapper | 8.14.8 |
| Android Gradle Plugin | 8.13.2 |
| Kotlin | 2.4.21 |
| Jetpack Compose BOM | 2026.09.00 |
| compileSdk / targetSdk | 36 |
| minSdk | 26 |

Abhängigkeiten werden zentral über `gradle/libs.versions.toml` verwaltet. Der Wrapper pinnt die offizielle Distribution mit SHA-256-Prüfsumme. Nur stabile Releases werden eingesetzt.

## Begründung

- Die offizielle Kotlin-Kompatibilitätsmatrix führt Kotlin 2.4.21 als kompatibel mit AGP 8.13.2 und Gradle 8.14.8.
- AGP 8.13 benötigt mindestens Gradle 8.13; Gradle 8.14.8 ist ein gepatchtes Wartungsrelease.
- Compose-Abhängigkeiten werden über das offizielle stabile BOM gebündelt.
- API 36 ist die stabile Android-Plattformbasis dieser App. API 37 ist zum Zeitpunkt der Festlegung noch keine notwendige Voraussetzung für das MVP.

## Konsequenzen

- Toolchain-Upgrades erfolgen bewusst und werden mit CI validiert.
- Abhängigkeiten werden nicht mit dynamischen Versionsbereichen angegeben.
- Gradle-, AGP-, Kotlin- und Compose-Kompatibilität ist gemeinsam zu prüfen.

## Referenzen

- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/about-agp
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://gradle.org/release-checksums/
- https://docs.gradle.org/8.14.8/release-notes.html
