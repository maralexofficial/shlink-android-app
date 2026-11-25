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
| Gradle Wrapper | 9.7.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Jetpack Compose BOM | 2026.09.00 |
| compileSdk / targetSdk | 37 |
| minSdk | 26 |

Abhängigkeiten werden zentral über `gradle/libs.versions.toml` verwaltet. Der Wrapper pinnt die offizielle Distribution mit SHA-256-Prüfsumme. Nur stabile Releases werden eingesetzt.

## Begründung

- Die offizielle Kotlin-Kompatibilitätsmatrix führt Kotlin 2.4.21 als kompatibel mit AGP bis 9.3.1 und Gradle bis 9.7.0.
- AGP 9.3 benötigt mindestens Gradle 9.5.
- Compose-Abhängigkeiten werden über das offizielle stabile BOM gebündelt.
- API 37 ist in der aktuellen Android-Toolchain-Dokumentation beschrieben.

## Konsequenzen

- Toolchain-Upgrades erfolgen bewusst und werden mit CI validiert.
- Abhängigkeiten werden nicht mit dynamischen Versionsbereichen angegeben.
- Gradle-, AGP-, Kotlin- und Compose-Kompatibilität ist gemeinsam zu prüfen.

## Referenzen

- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/about-agp
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://gradle.org/release-checksums/
