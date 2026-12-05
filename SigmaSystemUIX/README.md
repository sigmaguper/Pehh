# Sigma Orientation Flip — Safe Build

This build is a compatibility rollback for HyperOS Launcher.

## LSPosed scope

Enable only:

- `com.miui.home` — HyperOS Launcher

## Safety behaviour

The previous implementation replaced the `ActivityOptions` bundle in
`Instrumentation.execStartActivity`. On the tested HyperOS device this interfered
with the launcher's stock landscape transitions. This build removes that hook entirely.
It does not replace activity options, start activities, or modify SystemUI.

**The 90-degree transition is intentionally disabled in this safe build.**
A launcher-native implementation must be identified and validated before the feature
can be re-enabled. Successful compilation alone is not device validation.

## Installation

This is an update of the same Android application ID, but Android may reject an
in-place update if the signing certificate differs from the installed APK. If that
happens, uninstall the old Sigma app, then install this APK. Disabling the LSPosed
module and rebooting remains sufficient to restore the stock animation behaviour.

## Build

- JDK 17
- Android SDK 35
- Gradle 8.9

```bash
gradle --no-daemon :app:assembleDebug
```

Application ID: `dev.sigma.systemuix`
Version: `0.3.0-safe`
