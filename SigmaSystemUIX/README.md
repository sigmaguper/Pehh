# Sigma Orientation Flip

LSPosed module for HyperOS Launcher. It adds a 90-degree rotation transition when the launcher opens an activity that explicitly declares a landscape orientation.

## Scope

Enable only:

- `com.miui.home` — HyperOS Launcher

The module does not hook SystemUI or the target app process.

## Behaviour

- Landscape activities declared as `landscape`, `sensorLandscape`, or `userLandscape` receive a clockwise 90° opening animation.
- Activities declared as `reverseLandscape` receive the opposite rotation.
- Portrait and unspecified-orientation activities keep the stock HyperOS animation.
- The transition combines rotation, scale and fade over a short easing curve.

## Important limitation

Some apps request landscape orientation only after their activity starts and declare `unspecified` in the manifest. Those launches cannot be reliably classified before launch from the launcher process alone, so they retain the stock animation.

The animation uses Android custom activity transition options. HyperOS vendor launch transitions may override these on some builds. A successful APK build does not prove device-level animation compatibility; validate on the target HyperOS build before treating it as stable.

## Build

- Android Studio / Gradle
- JDK 17
- Android SDK 35

Run:

```bash
gradle --no-daemon :app:assembleDebug
```

Application ID: `dev.sigma.systemuix`
