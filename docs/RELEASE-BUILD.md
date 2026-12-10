# LinkPilot – Release APK und Signing

**Status:** Tag-getriebener Release-Workflow eingerichtet (Vorbild docker-watchdog); erfolgreicher signierter Release-Lauf noch nachzuweisen.  
**Distribution:** Signierte APK als GitHub Release (`LinkPilot.apk` + SHA256SUMS) und zusätzlich als GitHub Actions Workflow-Artefakt. Keine AAB-Erstellung, kein npm-Paket, kein Docker-Image und kein Store-Upload.

## Signing-Entscheidung (Phase 7.2)

Der gemeinsame Keystore für DEBUG und Release ist eine ausdrückliche, bewusst akzeptierte Projektentscheidung des Maintainers (2026-11-29). Diese Konfiguration bleibt bestehen. Sie darf im Rahmen des Release-Audits nicht eigenständig getrennt oder geändert werden. DEBUG-Artefakte bleiben trotzdem Testartefakte und dürfen nicht als offizieller Release verteilt werden.

## Gemeinsames Signing für DEBUG und Release

LinkPilot verwendet denselben Keystore für DEBUG- und Release-Builds. Die GitHub Actions Repository Secrets lauten:

| Secret | Inhalt |
| --- | --- |
| `LINKPILOT_KEYSTORE_BASE64` | Base64-Inhalt des LinkPilot-Keystores |
| `LINKPILOT_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `LINKPILOT_KEY_ALIAS` | Alias des Schlüssels |
| `LINKPILOT_KEY_PASSWORD` | Schlüsselpasswort |

Linux: `base64 -w 0 linkpilot-signing.jks`

Beide Workflows dekodieren denselben Keystore in das temporäre Runner-Verzeichnis. Gradle erhält den Pfad als `LINKPILOT_KEYSTORE_PATH`. Passwörter und Alias werden über Umgebungsvariablen übergeben. Die temporäre Keystore-Datei wird auch bei fehlgeschlagenen Jobs entfernt.

Der private Schlüssel und Passwörter dürfen niemals im Repository, in Chat-Nachrichten oder Build-Logs landen. Der Keystore muss dauerhaft sicher verwahrt und gesichert werden.

## DEBUG APK

Der bestehende DEBUG-Workflow bleibt erhalten:

1. Actions → **Manual DEBUG APK** → Run workflow auf `main`.
2. Der Workflow führt `clean assembleDebug` aus.
3. APK-Signatur und Application-ID werden geprüft.
4. Die signierte DEBUG APK wird als GitHub Actions Artefakt bereitgestellt (14 Tage Aufbewahrung).

Workflow-Datei: `.github/workflows/debug-apk.yml`

## Release APK

Der Release-Workflow erzeugt ausschließlich eine installierbare, signierte APK und veröffentlicht sie als GitHub Release (Vorbild: docker-watchdog `release.yml`, ohne npm- und ohne Docker-Schritte):

1. Tag `vX.Y.Z` auf `main` setzen und pushen (Tag muss exakt zu `versionName` in `app/build.gradle.kts` passen, sonst bricht der Workflow ab; Tags werden nie verschoben).
2. Der Workflow checkt den Tag aus und prüft Tag gegen `versionName`.
3. Unit-Tests und Lint laufen im Release-Job selbst, weil Android CI nicht auf Tag-Pushes läuft.
4. Der Workflow führt `clean assembleRelease` aus.
5. `app/build/outputs/apk/release/app-release.apk` wird mit `apksigner` geprüft.
6. Die Paket-ID `xyz.maralex.linkpilot` wird geprüft.
7. Die APK wird zu `LinkPilot.apk` umbenannt und die SHA-256-Prüfsumme als `SHA256SUMS` erstellt.
8. `LinkPilot.apk` und `SHA256SUMS` werden als GitHub Actions Artefakt bereitgestellt (30 Tage Aufbewahrung).
9. Der Workflow erstellt das GitHub Release `vX.Y.Z` mit `LinkPilot.apk` und `SHA256SUMS` als Assets (Release Notes werden aus den Commits seit dem vorherigen Tag erzeugt). Existiert das Release bereits, werden die Assets ersetzt.

Alternativ kann ein bereits existierender Tag manuell veröffentlicht werden: Actions → **Release** → Run workflow → `release_tag` (z. B. `v0.2.0`) eintragen.

Workflow-Datei: `.github/workflows/release-apk.yml`

## CI

Der normale CI-Workflow validiert Unit-Tests, Lint, DEBUG-APK-Assembly und Release-APK-Assembly. Android-Instrumentationstests und Emulatorläufe sind bewusst ausgeschlossen. Gerätetests erfolgen manuell durch Installation der DEBUG-APK auf einem realen Smartphone.

## Versionierung und Installation

Aktueller Ausgangspunkt: `versionCode = 2`, `versionName = 1.0.0`.

Vor jeder offiziellen Veröffentlichung:
- `versionCode` strikt monoton erhöhen.
- `versionName` gemäß Produktversionsentscheidung aktualisieren und den Tag exakt darauf setzen (`v` + `versionName`, z. B. Tag `v0.2.0` bei `versionName = "0.2.0"`).
- Paket-ID, Signatur und SHA-256 der Release APK dokumentieren.
- Installations- und Upgrade-Test des konkreten Release-Artefakts durchführen.
- Prüfen, dass Updates mit demselben Signaturschlüssel erstellt werden.

## Distributionsumfang

- GitHub Actions erzeugt DEBUG APK und Release APK in getrennten Workflows.
- Nur die Release APK ist das vorgesehene offizielle Download-Artefakt; sie liegt im GitHub Release und zusätzlich als Actions-Artefakt.
- Es wird kein Android App Bundle (AAB) gebaut.
- Es gibt keinen automatischen Store-Upload, kein npm-Paket und kein Docker-Image.
- F-Droid-spezifische Build-/Metadatenanforderungen sind nicht Teil dieses Release-Workflows.
