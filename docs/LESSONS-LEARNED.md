# Lessons learned and engineering rules

This document records confirmed failures, their root causes, corrective actions, and rules that prevent repeating them. Preserve prior findings and add dated entries rather than silently replacing history.

## 2026-11-26 – Android emulator cannot boot on the GitHub-hosted Linux runner

**Affected project:** LinkPilot (maralexofficial/shlink-android-app)  
**Affected workflow:** Android CI, run #138

**Observed failure:**
```text
You're running a Linux VM where hardware acceleration is not available.
Please consider using a macOS VM instead to take advantage of native hardware acceleration support provided by HAXM.
Configure emulator
Install Android SDK
Create AVD
Launch Emulator
Terminate Emulator
Timeout waiting for emulator to boot.
```

**Root cause:** The selected GitHub-hosted Linux runner did not provide the hardware acceleration required by this Android Emulator configuration. The emulator failed during boot, before connectedDebugAndroidTest could execute. This is an infrastructure/environment failure, not evidence of a failing Compose test or application defect.

**Incorrect response / attempted remediation:** The emulator API level and boot timeout were changed, including a 600-second timeout. This did not address the missing hardware acceleration. Increasing the wait time or changing the Android API level is not a root-cause fix for unavailable virtualization acceleration.

**Corrective action:** Remove emulator startup from the automatic Linux CI workflow. Keep automatic CI focused on JVM unit tests, lint, and Android debug compilation/assembly. Compose instrumentation tests remain in the codebase and must be executed only on a runner/environment whose Android Emulator acceleration support has been verified (for example, a suitable macOS-hosted or self-hosted runner). Do not claim UI-test success until the test task actually runs and passes.

**Prevention rules:**
1. Read and classify the first concrete failure message before changing workflow configuration.
2. Distinguish application/test failures from runner, virtualization, SDK, and infrastructure failures.
3. Do not change API levels, increase timeouts, or repeat runner configuration blindly when logs identify missing hardware acceleration.
4. Verify runner capability before introducing emulator tests into an automatic CI workflow.
5. Keep emulator/instrumentation testing separate from routine Linux CI unless the runner has proven emulator support.
6. Record every confirmed CI root cause, attempted fix, final correction, and prevention rule in this document and link it from the phase plan.
7. Do not mark instrumentation tests passed when the emulator never booted; report them as not executed / infrastructure-blocked.

**Status:** Automatic CI no longer starts an emulator. Compose instrumentation test execution remains outstanding and requires a verified supported environment.

## Mandatory failure-handling procedure

For every CI failure:
- Capture the failing run URL, commit SHA, job and exact failing step.
- Preserve the relevant error excerpt.
- Classify root cause: source/test defect, build configuration, dependency/toolchain, runner/infrastructure, or external service.
- State whether the test actually executed.
- Choose a correction that addresses the identified cause.
- Add a dated entry here when the failure reveals a reusable lesson or process mistake.
- Update affected phase documentation and acceptance status.
- Re-run the smallest relevant check, then the complete required validation.
- Never report success based only on a queued or in-progress run.


## 2026-11-26 – Manual DEBUG workflow requests the retired Android SDK package `tools`

**Affected workflow:** Manual DEBUG APK, run #1  
**Failing step:** Set up Android SDK (`android-actions/setup-android@v3`)

**Observed failure:**
```text
sdkmanager tools
Warning: Failed to find package 'tools'
Error: ... sdkmanager ... failed with exit code 1
```

**Root cause:** The setup-android action was invoked without an explicit `packages` input. Its default behavior attempted to install the legacy Android SDK package `tools`, which is no longer available in the configured SDK repository. The failure happened before Gradle, secret validation, keystore restoration, or APK signing; therefore this run says nothing about the correctness of the GitHub signing secrets.

**Incorrect configuration:** Omitting the `packages` input and relying on the action's legacy default.

**Corrective action:** Explicitly set `packages: platform-tools` in the setup-android step. Install the required Android platform and build-tools versions separately with the subsequent `sdkmanager` command.

**Prevention rules:**
1. Always specify an explicit, currently supported `packages` input when using `android-actions/setup-android@v3`.
2. Never rely on the retired default package `tools`.
3. Keep SDK setup, signing-secret validation, keystore restoration, Gradle build, signature verification, and artifact upload as separately observable steps.
4. Classify this failure as SDK provisioning; do not rotate or modify signing secrets because they were never read.

**Status:** Workflow corrected on `main`; rerun required to validate SDK provisioning and proceed to signing-secret validation.
