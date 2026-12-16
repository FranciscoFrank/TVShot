package com.tvshot.launcher.core.system

import android.annotation.SuppressLint
import com.tvshot.launcher.R
import androidx.annotation.StringRes
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager

/** Група runtime-дозволів для лічильників на сторінці «Безпека» (LN-23.9). */
enum class PermissionGroup(@StringRes val label: Int, val permissions: Set<String>) {
    Storage(
        R.string.core_perm_storage,
        setOf("android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"),
    ),
    Microphone(R.string.core_perm_microphone, setOf("android.permission.RECORD_AUDIO")),
    Location(
        R.string.core_perm_location,
        setOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"),
    ),
    Camera(R.string.core_perm_camera, setOf("android.permission.CAMERA")),
}

/** Дозволи одного застосунку: запитані й, для кожного, чи надано (`REQUESTED_PERMISSION_GRANTED`). */
class AppPermissions(val requested: List<String>, val granted: List<Boolean>, val userVisible: Boolean)

/** Чиста логіка лічильників: скільки застосунків мають надану хоч один дозвіл групи. */
object PermissionCounts {
    fun count(apps: List<AppPermissions>): Map<PermissionGroup, Int> =
        PermissionGroup.entries.associateWith { group ->
            apps.count { app ->
                app.userVisible && app.requested.indices.any { i ->
                    app.requested[i] in group.permissions && app.granted.getOrElse(i) { false }
                }
            }
        }

    fun fromPackage(info: PackageInfo): AppPermissions {
        val requested = info.requestedPermissions?.toList().orEmpty()
        val flags = info.requestedPermissionsFlags
        val granted = requested.indices.map { i ->
            flags != null && i < flags.size && (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
        }
        val app = info.applicationInfo
        // Системні застосунки без оновлення не рахуємо: людину цікавлять ті, що вона поставила.
        val system = app != null && (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        return AppPermissions(requested, granted, userVisible = !system)
    }

    /** Блокуючий виклик PackageManager: лише з фонового потоку. Видимість пакетів (API 30+) не стосується приставки на API 23. */
    @SuppressLint("QueryPermissionsNeeded")
    fun read(context: Context): Map<PermissionGroup, Int> {
        val packages = runCatching {
            context.packageManager.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }.getOrDefault(emptyList())
        return count(packages.map(::fromPackage))
    }
}
