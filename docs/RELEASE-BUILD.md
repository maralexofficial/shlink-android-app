# LinkPilot – Release APK und Signing

**Status:** Manueller Release-APK-Workflow eingerichtet; erfolgreicher signierter Release-Lauf noch nachzuweisen.  
**Distribution:** Signierte APK als GitHub Actions Workflow-Artefakt. Keine AAB-Erstellung, kein automatischer GitHub-Release-Publish und kein Store-Upload.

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

Workflow-Datei: `.github/workflows/debug-build.yml`

## Release APK

Der Release-Workflow erzeugt ausschließlich eine installierbare, signierte APK:

1. Actions → **Manual Release APK** → Run workflow auf `main`.
2. Optionalen Build-Hinweis eintragen.
3. Der Workflow führt `clean assembleRelease` aus.
4. `app/build/outputs/apk/release/app-release.apk` wird mit `apksigner` geprüft.
5. Die Paket-ID `xyz.maralex.linkpilot` wird geprüft.
6. SHA-256-Prüfsumme wird erstellt.
7. APK und Prüfsumme werden als GitHub Actions Artefakt bereitgestellt (30 Tage Aufbewahrung).

Workflow-Datei: `.github/workflows/release-apk.yml`

Der Workflow veröffentlicht die APK nicht automatisch in einem GitHub-Release. Das Artefakt kann nach erfolgreicher Prüfung manuell heruntergeladen und separat veröffentlicht werden.

## CI

Der normale CI-Workflow validiert Unit-Tests, Lint, DEBUG-APK-Assembly und Release-APK-Assembly. Android-Instrumentationstests und Emulatorläufe sind bewusst ausgeschlossen. Gerätetests erfolgen manuell durch Installation der DEBUG-APK auf einem realen Smartphone.

## Versionierung und Installation

Aktueller Ausgangspunkt: `versionCode = 1`, `versionName = 0.1.0`.

Vor jeder offiziellen Veröffentlichung:
- `versionCode` strikt monoton erhöhen.
- `versionName` gemäß Produktversionsentscheidung aktualisieren.
- Paket-ID, Signatur und SHA-256 der Release APK dokumentieren.
- Installations- und Upgrade-Test des konkreten Release-Artefakts durchführen.
- Prüfen, dass Updates mit demselben Signaturschlüssel erstellt werden.

## Distributionsumfang

- GitHub Actions erzeugt DEBUG APK und Release APK in getrennten manuellen Workflows.
- Nur die Release APK ist das vorgesehene offizielle Download-Artefakt.
- Es wird kein Android App Bundle (AAB) gebaut.
- Es gibt keinen automatischen Store-Upload oder automatischen GitHub-Release-Publish.
- F-Droid-spezifische Build-/Metadatenanforderungen sind nicht Teil dieses Release-Workflows.
