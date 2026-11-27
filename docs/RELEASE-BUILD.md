# LinkPilot – Release Build und Signing

**Status:** Build-Kette vorbereitet; signierter Release-Nachweis ausstehend  
**Release-Upload:** Nicht automatisiert und nicht Bestandteil dieses Workflows

## Release-Signing

Der Release-Key muss eigenständig für LinkPilot erzeugt und dauerhaft sicher verwahrt werden. Er darf nicht mit dem DEBUG-Key oder Keys anderer Projekte geteilt werden. Der private Key und Passwörter dürfen niemals im Repository, in Chat-Nachrichten oder in Build-Logs landen.

GitHub Actions Repository Secrets:

| Secret | Inhalt |
| --- | --- |
| `LINKPILOT_RELEASE_KEYSTORE_BASE64` | Base64-Inhalt des Release-Keystores |
| `LINKPILOT_RELEASE_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `LINKPILOT_RELEASE_KEY_ALIAS` | Alias des Release-Schlüssels |
| `LINKPILOT_RELEASE_KEY_PASSWORD` | Key-Passwort |

Linux: `base64 -w 0 linkpilot-release.jks`

Der Workflow schreibt den Keystore ausschließlich in das temporäre Runner-Verzeichnis und entfernt ihn mit einem `if: always()`-Schritt. Die Signierung ist vom DEBUG-Key getrennt.

## Build ausführen

1. Alle vier Release-Secrets in GitHub Actions hinterlegen.
2. Actions → **Manual Release AAB** → Run workflow auf `main`.
3. Der Workflow führt `clean bundleRelease` aus.
4. Die AAB-Signatur wird mit `jarsigner` geprüft.
5. Das AAB und eine SHA-256-Prüfsumme werden als kurzlebiges Build-Artefakt bereitgestellt.

Der Workflow wird ausschließlich manuell gestartet. Er veröffentlicht nichts und lädt nichts in Google Play hoch.

## Versionierung

Aktueller Ausgangspunkt: `versionCode = 1`, `versionName = 0.1.0`.

Vor jeder echten Veröffentlichung:
- `versionCode` strikt monoton erhöhen.
- `versionName` gemäß SemVer-/Produktversionsentscheidung aktualisieren.
- Release-Artefakt, Paket-ID `xyz.maralex.linkpilot`, Signatur und Prüfsumme dokumentieren.
- Release-Key-Backup und Wiederherstellbarkeit kontrollieren.

## Offene Release-Abnahmen

- Release-Secrets sind noch nicht durch einen erfolgreichen Workflow-Lauf nachgewiesen.
- Ein signiertes AAB muss erstellt und unabhängig geprüft werden.
- Installations-/Upgrade-Test auf einem Android-Gerät steht aus.
- Play App Signing / Upload-Key-Strategie muss vor dem ersten Store-Upload final entschieden werden.
- Kein Store-Upload ohne separate ausdrückliche Freigabe.
