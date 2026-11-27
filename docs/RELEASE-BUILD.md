# LinkPilot – Release Build und Signing

**Status:** Release-AAB-Pipeline vorbereitet; erfolgreicher signierter AAB-Lauf noch nachzuweisen  
**Release-Upload:** Nicht automatisiert und nicht Bestandteil dieses Workflows

## Gemeinsames Signing für DEBUG und Release

LinkPilot verwendet ausdrücklich denselben Keystore und dieselben GitHub Actions Secrets für DEBUG- und Release-Builds. Es gibt keine separaten `LINKPILOT_RELEASE_*` Secrets.

GitHub Actions Repository Secrets:

| Secret | Inhalt |
| --- | --- |
| `LINKPILOT_KEYSTORE_BASE64` | Base64-Inhalt des LinkPilot-Keystores |
| `LINKPILOT_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `LINKPILOT_KEY_ALIAS` | Alias des Schlüssels |
| `LINKPILOT_KEY_PASSWORD` | Key-Passwort |

Linux: `base64 -w 0 linkpilot-signing.jks`

Beide Workflows dekodieren denselben Secret-Keystore in das temporäre Runner-Verzeichnis. Der temporäre Pfad wird Gradle als `LINKPILOT_KEYSTORE_PATH` übergeben. Das Gradle-Build verwendet denselben Key für `debug` und `release`. Die Keystore-Datei wird am Ende des Jobs auch bei Fehlern entfernt.

**Wichtig:** Der gemeinsame Schlüssel ist Teil der bestehenden LinkPilot-Signing-Entscheidung. Der Keystore muss dauerhaft sicher verwahrt und gesichert werden. Der private Schlüssel und Passwörter dürfen niemals im Repository, in Chat-Nachrichten oder Build-Logs landen.

## Build ausführen

### DEBUG APK

1. Die vier Repository-Secrets (siehe Tabelle) in GitHub Actions hinterlegen.
2. Actions → **Manual DEBUG APK** → Run workflow auf `main`.
3. Der Workflow führt `clean assembleDebug` aus und prüft die APK-Signatur sowie Application-ID.
4. Das APK wird als kurzlebiges Build-Artefakt bereitgestellt.

### Release AAB

1. Dieselben vier Repository-Secrets (siehe Tabelle) verwenden.
2. Actions → **Manual Release AAB** → Run workflow auf `main`.
3. Der Workflow führt `clean bundleRelease` aus.
4. Die AAB-Signatur wird mit `jarsigner` geprüft.
5. Das AAB und eine SHA-256-Prüfsumme werden als Build-Artefakt bereitgestellt.

Beide Workflows werden ausschließlich manuell gestartet. Sie veröffentlichen nichts automatisch. Die Artefakte werden ausschließlich als GitHub Actions Build-Artefakte bereitgestellt.

## Versionierung

Aktueller Ausgangspunkt: `versionCode = 1`, `versionName = 0.1.0`.

Vor jeder echten Veröffentlichung:
- `versionCode` strikt monoton erhöhen.
- `versionName` gemäß Produktversionsentscheidung aktualisieren.
- Release-Artefakt, Paket-ID `xyz.maralex.linkpilot`, Signatur und Prüfsumme dokumentieren.
- Gemeinsamen LinkPilot-Keystore und Wiederherstellbarkeit kontrollieren.

## Offene Release-Abnahmen

- Ein signierter Release-AAB-Workflow muss erfolgreich ausgeführt und sein Artefakt geprüft werden.
- Installations-/Upgrade-Test des konkreten Release-AAB steht noch aus. Der Nutzer bestätigt bereits einen erfolgreichen manuellen Test der App auf einem realen Android-Handy; dieser Nachweis bezieht sich auf die getestete App-Version und ersetzt nicht automatisch den Test des finalen Release-AAB.
- Play App Signing / Upload-Key-Strategie ist für den geplanten Distributionsweg ohne Google Play nicht relevant.
- Veröffentlichung auf GitHub oder über alternative Distributionswege erfolgt separat und nur nach ausdrücklicher Freigabe.
