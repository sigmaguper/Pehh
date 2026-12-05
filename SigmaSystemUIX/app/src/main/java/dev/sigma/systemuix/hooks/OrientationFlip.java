package dev.sigma.systemuix.hooks;

import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

import dev.sigma.systemuix.R;

/**
 * Hooks Xiaomi's own FastLaunchWindowElement launch-options factory.
 *
 * This is intentionally narrower than Instrumentation.execStartActivity:
 * only the launch transition created by MiuiHome is considered. The original
 * result is left untouched for every non-landscape activity and on any error.
 */
final class OrientationFlip {
    private static final String TAG = "Sigma Orientation Flip";
    private static final String MODULE_PACKAGE = "dev.sigma.systemuix";
    private static final String FAST_LAUNCH_CLASS =
            "com.miui.home.recents.anim.FastLaunchWindowElement";

    private OrientationFlip() {}

    static void install(ClassLoader classLoader) {
        try {
            Class<?> owner = Class.forName(FAST_LAUNCH_CLASS, false, classLoader);
            int hooked = 0;

            for (Method method : owner.getDeclaredMethods()) {
                Class<?>[] parameters = method.getParameterTypes();
                if (!"getActivityOptions".equals(method.getName())
                        || !ActivityOptions.class.isAssignableFrom(method.getReturnType())
                        || parameters.length != 2
                        || !View.class.isAssignableFrom(parameters[0])
                        || !"FastLaunchData".equals(parameters[1].getSimpleName())) {
                    continue;
                }

                method.setAccessible(true);
                XposedBridge.hookMethod(method, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            if (param.hasThrowable() || param.getResult() == null) return;
                            if (!(param.args[0] instanceof View)) return;
                            View sourceView = (View) param.args[0];
                            LaunchTarget target = findTarget(param.args[1], sourceView);
                            if (target == null) {
                                XposedBridge.log(TAG + ": launch target not resolved; keeping Xiaomi animation.");
                                return;
                            }

                            int orientation = resolveOrientation(sourceView.getContext(), target);
                            if (!isLandscape(orientation)) return;

                            Context moduleContext = sourceView.getContext()
                                    .createPackageContext(
                                            MODULE_PACKAGE,
                                            Context.CONTEXT_IGNORE_SECURITY);

                            int enterAnimation = orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                                    ? R.anim.landscape_enter_reverse
                                    : R.anim.landscape_enter;

                            ActivityOptions replacement = ActivityOptions.makeCustomAnimation(
                                    moduleContext,
                                    enterAnimation,
                                    R.anim.launcher_exit);

                            param.setResult(replacement);
                            XposedBridge.log(TAG + ": applied 90-degree launch animation to "
                                    + target.packageName + " (orientation=" + orientation + ").");
                        } catch (Throwable error) {
                            // Fail open: preserve the original Xiaomi ActivityOptions.
                            XposedBridge.log(TAG + ": transition left unchanged after error: " + error);
                        }
                    }
                });
                hooked++;
                XposedBridge.log(TAG + ": hooked Xiaomi method " + method.toGenericString());
            }

            if (hooked == 0) {
                XposedBridge.log(TAG + ": FastLaunchWindowElement found, but no compatible "
                        + "getActivityOptions(View, FastLaunchData) method; no hooks installed.");
            } else {
                XposedBridge.log(TAG + ": native launcher hook active; count=" + hooked);
            }
        } catch (ClassNotFoundException missing) {
            XposedBridge.log(TAG + ": Xiaomi FastLaunchWindowElement is absent; safe no-op.");
        } catch (Throwable error) {
            XposedBridge.log(TAG + ": hook setup failed safely: " + error);
        }
    }

    private static boolean isLandscape(int orientation) {
        return orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                || orientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                || orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                || orientation == ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE;
    }

    private static int resolveOrientation(Context context, LaunchTarget target) throws Exception {
        ActivityInfo info = target.activityInfo;
        PackageManager pm = context.getPackageManager();

        if (info == null && target.intent != null) {
            ResolveInfo resolved = pm.resolveActivity(target.intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (resolved != null) info = resolved.activityInfo;
        }

        if (info == null && target.component != null) {
            info = pm.getActivityInfo(target.component, 0);
        }

        if (info == null && target.packageName != null) {
            Intent launchIntent = pm.getLaunchIntentForPackage(target.packageName);
            if (launchIntent != null) {
                ResolveInfo resolved = pm.resolveActivity(launchIntent, PackageManager.MATCH_DEFAULT_ONLY);
                if (resolved != null) info = resolved.activityInfo;
            }
        }

        return info == null ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED : info.screenOrientation;
    }

    private static LaunchTarget findTarget(Object data, View sourceView) {
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        LaunchTarget result = scan(data, 0, visited);
        if (result == null && sourceView != null) {
            try {
                result = scan(sourceView.getTag(), 0, visited);
            } catch (Throwable ignored) {
                // A missing tag is normal for some launcher entry points.
            }
        }
        return result;
    }

    private static LaunchTarget scan(Object value, int depth, Set<Object> visited) {
        if (value == null || depth > 4 || visited.contains(value)) return null;
        visited.add(value);

        if (value instanceof Intent) {
            Intent intent = (Intent) value;
            ComponentName component = intent.getComponent();
            String pkg = component != null ? component.getPackageName() : intent.getPackage();
            return new LaunchTarget(intent, component, null, pkg);
        }
        if (value instanceof ComponentName) {
            ComponentName component = (ComponentName) value;
            return new LaunchTarget(null, component, null, component.getPackageName());
        }
        if (value instanceof ActivityInfo) {
            ActivityInfo info = (ActivityInfo) value;
            return new LaunchTarget(null, info.name == null || info.packageName == null
                    ? null : new ComponentName(info.packageName, info.name), info, info.packageName);
        }
        if (value instanceof ResolveInfo) {
            ActivityInfo info = ((ResolveInfo) value).activityInfo;
            if (info != null) return scan(info, depth + 1, visited);
        }
        if (value instanceof String) {
            String text = (String) value;
            if (!"com.miui.home".equals(text) && text.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*){1,}")) {
                return new LaunchTarget(null, null, null, text);
            }
            return null;
        }

        Class<?> type = value.getClass();
        String className = type.getName();
        if (className.startsWith("java.") || className.startsWith("android.")
                || className.startsWith("kotlin.")) return null;

        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()
                        || View.class.isAssignableFrom(field.getType())
                        || ClassLoader.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object child = field.get(value);
                    LaunchTarget found = scan(child, depth + 1, visited);
                    if (found != null) return found;
                } catch (Throwable ignored) {
                    // Hidden fields may be inaccessible on some vendor builds.
                }
            }
        }
        return null;
    }

    private static final class LaunchTarget {
        final Intent intent;
        final ComponentName component;
        final ActivityInfo activityInfo;
        final String packageName;

        LaunchTarget(Intent intent, ComponentName component,
                     ActivityInfo activityInfo, String packageName) {
            this.intent = intent;
            this.component = component;
            this.activityInfo = activityInfo;
            this.packageName = packageName;
        }
    }
}
