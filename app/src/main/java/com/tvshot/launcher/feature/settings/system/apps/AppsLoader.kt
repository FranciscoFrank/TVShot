package com.tvshot.launcher.feature.settings.system.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.io.File

/** Читає список пакетів з `PackageManager`. Блокує потік: викликати лише з IO. */
internal object AppsLoader {

    fun load(context: Context): List<AppRow> {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val packages = pm.getInstalledPackages(0)
        return packages.mapNotNull { info ->
            val ai = info.applicationInfo ?: return@mapNotNull null
            AppRow(
                packageName = info.packageName,
                label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(info.packageName),
                versionName = info.versionName,
                isSystem = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                enabled = isEnabled(pm, ai),
                hasLauncher = hasLauncher(pm, info.packageName),
                stopped = ai.flags and FLAG_STOPPED != 0,
                apkBytes = ai.sourceDir?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L,
            )
        }
    }

    /** `getInstalledPackages` віддає й вимкнені пакети, але `ai.enabled` не враховує `setApplicationEnabledSetting`. */
    private fun isEnabled(pm: PackageManager, ai: ApplicationInfo): Boolean =
        when (runCatching { pm.getApplicationEnabledSetting(ai.packageName) }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> ai.enabled
            else -> false
        }

    private fun hasLauncher(pm: PackageManager, pkg: String): Boolean =
        pm.getLaunchIntentForPackage(pkg) != null || pm.getLeanbackLaunchIntentForPackage(pkg) != null

    /** `ApplicationInfo.FLAG_STOPPED` прихований у SDK. */
    private const val FLAG_STOPPED = 1 shl 21
}
