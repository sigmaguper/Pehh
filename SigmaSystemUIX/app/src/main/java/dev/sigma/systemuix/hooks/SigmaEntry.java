package dev.sigma.systemuix.hooks;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class SigmaEntry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.miui.home".equals(lpparam.packageName)) return;
        XposedBridge.log("Sigma Orientation Flip: HyperOS Launcher process detected.");
        try {
            OrientationFlip.install(lpparam.classLoader);
        } catch (Throwable error) {
            XposedBridge.log("Sigma Orientation Flip: installation failed: " + error);
        }
    }
}
