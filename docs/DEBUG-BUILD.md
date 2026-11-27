# Manually signed DEBUG APK

The DEBUG APK is built **only** by the dedicated GitHub Actions workflow
[Manual DEBUG APK](../.github/workflows/debug-build.yml). It is not started by
pushes, pull requests, or the regular CI workflow.

## 1. Create a dedicated LinkPilot keystore

Create a persistent keystore locally. Do not reuse the HEARO or DashXO keystore.
Keep a secure backup: future APKs must use the same signing identity to install
as updates over previous builds.

```bash
keytool -genkeypair -v \
  -keystore linkpilot-debug.jks \
  -alias linkpilot \
  -keyalg RSA -keysize 4096 -validity 10000
```

Choose strong passwords and store them in a password manager. Do not commit the
keystore or passwords to Git and do not paste them into chat.

## 2. Add GitHub Actions secrets

In the repository, open **Settings → Secrets and variables → Actions → New
repository secret** and add:

| Secret | Value |
| --- | --- |
| `LINKPILOT_DEBUG_KEYSTORE_BASE64` | Base64-encoded contents of `linkpilot-debug.jks` |
| `LINKPILOT_DEBUG_KEYSTORE_PASSWORD` | Keystore password |
| `LINKPILOT_DEBUG_KEY_ALIAS` | `linkpilot` |
| `LINKPILOT_DEBUG_KEY_PASSWORD` | Key password |

Linux/macOS: create the Base64 value with
`base64 -w 0 linkpilot-debug.jks` (on macOS use `base64 < linkpilot-debug.jks | tr -d '\n'`).
Copy the output directly into the GitHub secret; never commit it.

## 3. Run the workflow manually

1. Open the repository's **Actions** tab.
2. Select **Manual DEBUG APK**.
3. Select **Run workflow** on `main`.
4. Wait for the run to finish successfully.
5. Download the `linkpilot-debug-<run number>` artifact from that run.

The workflow restores the keystore into the runner's temporary directory,
builds the DEBUG variant, verifies the APK signature and application ID
(`xyz.maralex.linkpilot`), uploads the APK for 14 days, and removes the
temporary keystore even if a later step fails.

## Separation from CI

The regular **Android CI** workflow runs JVM unit tests, lint, and Debug
assembly validation via `./gradlew --no-daemon test lint assembleDebug`.
It does not run Android Instrumentation or Compose emulator tests, does not use
the persistent LinkPilot signing key, and does not publish a DEBUG APK artifact.
A successful CI run does not trigger the manual DEBUG workflow. Instrumentation
must be executed separately on an emulator or physical Android device.


## Gemeinsamer Signing-Key

Der manuelle DEBUG-Workflow und der manuelle Release-AAB-Workflow verwenden denselben LinkPilot-Keystore und dieselben vier `LINKPILOT_DEBUG_*` GitHub Secrets. Der Release-Build benötigt keine separaten `LINKPILOT_RELEASE_*` Secrets. Gradle erhält den temporären Keystore-Pfad als `LINKPILOT_KEYSTORE_PATH`.
