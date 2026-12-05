# Sigma Orientation Flip

LSPosed module for a 90-degree launch animation when HyperOS Launcher opens an explicitly landscape activity.

## Implementation

The module runs only in `com.miui.home`. It targets Xiaomi's launcher-native method:

`com.miui.home.recents.anim.FastLaunchWindowElement.getActivityOptions(View, FastLaunchData)`

This is deliberately narrower than intercepting `Instrumentation.execStartActivity` globally. The hook inspects the launch data, resolves the target activity orientation, and replaces the launch options only for explicit landscape orientations. Portrait and unresolved targets keep Xiaomi's original `ActivityOptions`.

The animation resources are packaged in this module and loaded through the module package context. Reverse-landscape activities use the opposite rotation direction.

## Fail-safe behaviour

- If the Xiaomi class or compatible method is absent, no hook is installed.
- If target resolution fails, the original Xiaomi animation is retained.
- If any callback operation fails, the original result is retained.
- The module scope is restricted to `com.miui.home`.
- This does not claim to be a complete bootloop protector. Disable the module in LSPosed if the launcher becomes unstable.

## Compatibility and validation

The method signature is documented in community reverse-engineering notes for Xiaomi Launcher 4.50.0.1204. HyperOS builds can change implementation details. The APK build succeeding does not prove that the hook matches every Launcher build or that the visual result is correct on-device. Check LSPosed logs for `native launcher hook active` and the per-app `applied 90-degree launch animation` message.

## Updating

The GitHub Actions workflow caches a stable debug signing key. The first update from an APK signed by an earlier ephemeral CI key may still require uninstalling that older Sigma APK once. Subsequent builds should be installable over the previous build while the signing-key cache remains available. The cache key has now been initialized by CI; the next release build will reuse it.

## Build

GitHub Actions builds `Sigma-Orientation-Flip.apk` on pushes affecting `SigmaSystemUIX/`.
