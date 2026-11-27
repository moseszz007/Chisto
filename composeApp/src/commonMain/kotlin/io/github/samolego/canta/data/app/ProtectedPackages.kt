package io.github.samolego.canta.data.app

/**
 * Core packages that keep the device reachable and recoverable. Canta refuses
 * to disable or uninstall them, even when a bloat list marks them safe: losing
 * Settings, the permission controller or the package installer leaves no way
 * to undo the change.
 */
val PROTECTED_PACKAGES: Set<String> = setOf(
    "android",
    "com.android.settings",
    "com.android.tv.settings",
    "com.android.shell",
    "com.android.systemui",
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.android.providers.settings",
)
