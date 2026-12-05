package dev.sigma.systemuix.hooks;

import de.robv.android.xposed.XposedBridge;

/**
 * Safety rollback for the first release.
 *
 * The previous implementation replaced ActivityOptions from Instrumentation.execStartActivity.
 * HyperOS owns that transition pipeline; changing its options removed stock launcher animations.
 * This class intentionally installs no hooks until a launcher-native transition implementation
 * has been validated on-device.
 */
final class OrientationFlip {
    static void install(ClassLoader classLoader) {
        XposedBridge.log("Sigma Orientation Flip: safe mode active; no framework hooks installed.");
    }

    private OrientationFlip() {}
}
