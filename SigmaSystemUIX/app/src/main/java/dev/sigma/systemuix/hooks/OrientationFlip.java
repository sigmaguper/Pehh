package dev.sigma.systemuix.hooks;

import android.app.ActivityOptions;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** Launcher-process-only 90-degree transition for explicitly landscape activities. */
final class OrientationFlip {
    private static final String TAG = "Sigma Orientation Flip";
    private static final String MODULE_PACKAGE = "dev.sigma.systemuix";
    private static final Set<String> LOGGED = Collections.synchronizedSet(new HashSet<String>());
    private static volatile Context moduleContext;
    private static volatile boolean installed;

    static void install(ClassLoader classLoader) {
        if (installed) return;
        installed = true;
        int hooked = XposedBridge.hookAllMethods(Instrumentation.class, "execStartActivity",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        try {
                            applyToLaunch(param);
                        } catch (Throwable error) {
                            XposedBridge.log(TAG + ": launch hook skipped: " + error);
                        }
                    }
                }).size();
        XposedBridge.log(TAG + ": installed in com.miui.home; overloads=" + hooked);
    }

    private static void applyToLaunch(XC_MethodHook.MethodHookParam param) throws Throwable {
        Context caller = null;
        Intent launchIntent = null;
        int optionsIndex = -1;
        for (int i = 0; i < param.args.length; i++) {
            Object value = param.args[i];
            if (caller == null && value instanceof Context) caller = (Context) value;
            if (launchIntent == null && value instanceof Intent) launchIntent = (Intent) value;
            if (value instanceof Bundle) optionsIndex = i;
        }
        if (caller == null || launchIntent == null || optionsIndex < 0) return;
        if (!"com.miui.home".equals(caller.getPackageName())) return;
        if ((launchIntent.getFlags() & Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS) != 0) return;

        ActivityInfo info = resolveActivityInfo(caller, launchIntent);
        if (info == null || info.packageName == null) return;
        if ("com.miui.home".equals(info.packageName) || MODULE_PACKAGE.equals(info.packageName)) return;

        final int enterAnimation;
        int orientation = info.screenOrientation;
        if (orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                || orientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                || orientation == ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE) {
            enterAnimation = dev.sigma.systemuix.R.anim.landscape_enter;
        } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE) {
            enterAnimation = dev.sigma.systemuix.R.anim.landscape_enter_reverse;
        } else {
            return;
        }

        Context resources = getModuleContext(caller);
        if (resources == null) return;
        ActivityOptions custom = ActivityOptions.makeCustomAnimation(
                resources, enterAnimation, dev.sigma.systemuix.R.anim.landscape_exit);

        Bundle existingBundle = (Bundle) param.args[optionsIndex];
        ActivityOptions merged = custom;
        if (existingBundle != null) {
            try {
                ActivityOptions existing = ActivityOptions.fromBundle(new Bundle(existingBundle));
                if (existing != null) {
                    existing.update(custom);
                    merged = existing;
                }
            } catch (Throwable ignored) {
                // Preserve app launch even if the vendor bundle cannot be decoded.
            }
        }
        param.args[optionsIndex] = merged.toBundle();

        String key = info.packageName + "/" + info.name;
        if (LOGGED.add(key)) XposedBridge.log(TAG + ": animation enabled for " + key);
    }

    private static ActivityInfo resolveActivityInfo(Context context, Intent intent) {
        PackageManager pm = context.getPackageManager();
        try {
            ComponentName component = intent.getComponent();
            if (component != null) return pm.getActivityInfo(component, 0);
        } catch (Throwable ignored) {
        }
        try {
            ResolveInfo resolved = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            return resolved != null ? resolved.activityInfo : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Context getModuleContext(Context caller) {
        Context cached = moduleContext;
        if (cached != null) return cached;
        synchronized (OrientationFlip.class) {
            if (moduleContext != null) return moduleContext;
            try {
                moduleContext = caller.createPackageContext(MODULE_PACKAGE, Context.CONTEXT_IGNORE_SECURITY);
            } catch (Throwable error) {
                XposedBridge.log(TAG + ": cannot load animation resources: " + error);
            }
            return moduleContext;
        }
    }

    private OrientationFlip() {}
}
