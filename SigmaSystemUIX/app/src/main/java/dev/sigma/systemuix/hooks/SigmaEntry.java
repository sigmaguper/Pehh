package dev.sigma.systemuix.hooks;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Entry point is deliberately limited to HyperOS Launcher. */
public final class SigmaEntry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.miui.home".equals(lpparam.packageName)) return;
        try {
            OrientationFlip.install(lpparam.classLoader);
        } catch (Throwable error) {
            // Never let a module initialization error interfere with launcher startup.
            XposedBridge.log("Sigma Orientation Flip: safe-mode initialization skipped: " + error);
        }
    }
}
