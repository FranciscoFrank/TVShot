package com.tvshot.launcher.core.data.apps

import android.content.pm.PackageManager

/** Які з [packages] встановлені й увімкнені. Звертається до PackageManager: не в головному потоці. */
fun PackageManager.installedOf(vararg packages: String): Set<String> = packages.filterTo(HashSet()) { pkg ->
    try {
        getApplicationInfo(pkg, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
