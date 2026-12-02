package dev.sigma.systemuix.hooks;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class SigmaEntry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("com.android.systemui".equals(lpparam.packageName)) {
            XposedBridge.log("Sigma SystemUI X: SystemUI process detected. Hooks are intentionally disabled in this scaffold until the exact HyperOS build is validated.");
        }
    }
}
