# Sigma SystemUI X

Experimental LSPosed module for Android 15 / HyperOS 2.

## Design split
- The companion settings app uses Material You / dynamic color.
- System-facing effects use a Liquid Glass visual direction.
- Planned features: glass notifications, lock-screen notification stack, glass Control Center, launcher Orientation Flip, and Motion Engine.

## Current status
This repository folder contains an initial Android project scaffold. The first prototype exposes Material You settings and an experimental notification tint hook. True background blur, notification stacking, Control Center replacement, and launcher rotation transitions are not implemented yet; they require HyperOS-build-specific hooks and testing.

## Safety
SystemUI hooks can cause crashes on unsupported builds. Keep a recovery route available and disable the module from LSPosed if SystemUI becomes unstable.

## Build
Android Studio, JDK 17, Android SDK 35. Run `gradle :app:assembleDebug`.

Application ID: `dev.sigma.systemuix`
