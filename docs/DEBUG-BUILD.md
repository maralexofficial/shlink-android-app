# Manually signed DEBUG APK

The DEBUG APK is built only by the dedicated GitHub Actions workflow
[Manual DEBUG APK](../.github/workflows/debug-apk.yml). It is separate from
the regular Android CI and remains available for manual testing on a physical
Android device.

## 1. Shared LinkPilot signing key

DEBUG and Release builds use the same persistent LinkPilot keystore and the
same four GitHub Actions repository secrets:

| Secret | Value |
| --- | --- |
| `LINKPILOT_KEYSTORE_BASE64` | Base64-encoded contents of the LinkPilot keystore |
| `LINKPILOT_KEYSTORE_PASSWORD` | Keystore password |
| `LINKPILOT_KEY_ALIAS` | Key alias |
| `LINKPILOT_KEY_PASSWORD` | Key password |

Linux: `base64 -w 0 linkpilot-signing.jks`.

Keep the keystore backed up securely. Never commit the keystore or expose
passwords in Git, chat messages, or build logs.

## 2. Run the DEBUG workflow

1. Open the repository's **Actions** tab.
2. Select **Manual DEBUG APK**.
3. Select **Run workflow** on `main`.
4. Wait for a successful run.
5. Download the `linkpilot-debug-<run number>` artifact (it contains `LinkPilot-debug.apk`).
6. Install the APK on the physical Android device and perform the required
   manual app checks.

The workflow restores the keystore into the runner's temporary directory,
builds the DEBUG variant, verifies the APK signature and application ID
(`xyz.maralex.linkpilot`), uploads the APK for 14 days, and removes the
temporary keystore even if a later step fails.

## 3. Test strategy

LinkPilot does not use Android instrumentation tests, Compose UI emulator
tests, or CI emulator jobs. Android device verification is performed manually
by installing the DEBUG APK on a physical phone.

The regular **Android CI** workflow continues to run JVM unit/regression tests,
lint, and DEBUG/Release APK assembly validation. It does not run device tests
and does not publish a DEBUG APK artifact.

The separate **Manual Release APK** workflow produces the signed Release APK
(`LinkPilot.apk`) intended for distribution. Manual DEBUG testing does not replace JVM
regression tests in CI.
