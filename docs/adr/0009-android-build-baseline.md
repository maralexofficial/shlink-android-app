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
| Jetpack Compose BOM | 2026.06.01 |
| compileSdk / targetSdk | 36 |
| minSdk | 26 |

Abhängigkeiten werden zentral über `gradle/libs.versions.toml` verwaltet. Der Wrapper pinnt die offizielle Distribution mit SHA-256-Prüfsumme. Nur stabile Releases werden eingesetzt.

## Begründung

- Die offizielle Kotlin-Kompatibilitätsmatrix führt Kotlin 2.4.21 als kompatibel mit AGP 8.13.2 und Gradle 8.14.8.
- AGP 8.13 benötigt mindestens Gradle 8.13; Gradle 8.14.8 ist ein gepatchtes Wartungsrelease.
- Compose-Abhängigkeiten werden über das offizielle stabile BOM 2026.06.01 gebündelt; es richtet die Compose-Kernbibliotheken auf Version 1.11.4 aus.
- Compose 1.12.x (ab BOM 2026.08.00) verlangt compileSdk 37 und AGP 9.1 oder höher. Das passt nicht zur bewusst gewählten AGP-8.13.2-Buildbasis, die maximal API 36.1 unterstützt.
- Daher bleibt LinkPilot vorerst bei Compose 1.11.4, compileSdk/targetSdk 36 und AGP 8.13.2. Ein Upgrade auf API 37 erfolgt als zusammenhängende, separat validierte Toolchain-Migration.

## Konsequenzen

- Toolchain-Upgrades erfolgen bewusst und werden mit CI validiert.
- Abhängigkeiten werden nicht mit dynamischen Versionsbereichen angegeben.
- Gradle-, AGP-, Kotlin- und Compose-Kompatibilität ist gemeinsam zu prüfen.

## Referenzen

- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/about-agp
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://developer.android.com/blog/posts/what-s-new-in-the-jetpack-compose-august-26-release
- https://gradle.org/release-checksums/
- https://docs.gradle.org/8.14.8/release-notes.html
