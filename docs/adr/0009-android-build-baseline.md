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
| Gradle Wrapper | 9.3.1 |
| Android Gradle Plugin | 9.1.1 |
| Kotlin | 2.2.10 |
| Jetpack Compose BOM | 2024.09.00 |
| compileSdk / targetSdk | 36 |
| minSdk | 26 |

Abhängigkeiten werden zentral über `gradle/libs.versions.toml` verwaltet. Der Wrapper pinnt die offizielle Gradle-9.3.1-Distribution mit SHA-256-Prüfsumme. Die Versionen entsprechen der aktuell verwendeten Build-Basis der Referenzprojekte DashXO und Hearo. AGP 9 stellt Kotlin für Android-Module nativ bereit; daher wird `org.jetbrains.kotlin.android` nicht zusätzlich angewendet. Nur stabile Releases werden eingesetzt.

## Begründung

- Die Versionen entsprechen den aktuell verwendeten Referenz-Builds von DashXO und Hearo und sorgen für eine einheitliche Toolchain über die Android-Projekte hinweg.
- Das Compose BOM 2024.09.00 bindet die Compose-Bibliotheken auf eine ältere, mit compileSdk 36 kompatible stabile Linie zurück. Damit wird vermieden, dass ein neueres BOM unbemerkt Compose-Artefakte mit Mindestanforderungen an AGP 9.1 und API 37 einzieht.
- AGP 9.1.1 und Gradle 9.3.1 werden gemeinsam wie in den Referenzprojekten verwendet; Kotlin 2.2.10 und das Compose-Compiler-Plugin folgen derselben Versionierung.
- compileSdk/targetSdk bleiben auf API 36 und minSdk auf API 26. Ein API-37-Upgrade ist für diesen Fehler nicht erforderlich.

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
- https://docs.gradle.org/9.3.1/release-notes.html
