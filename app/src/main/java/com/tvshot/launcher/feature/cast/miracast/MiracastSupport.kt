package com.tvshot.launcher.feature.cast.miracast

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import java.io.File

/**
 * Чи доступний власний приймач (LN-11.7): є нативна бібліотека droidlogic і дозволи з
 * платформним підписом (збірка `system`). Інакше «Трансляція» відкриває стоковий Miracast.
 */
object MiracastSupport {
    private const val LIB = "/system/lib/libwfd_jni.so"
    private val PERMISSIONS = listOf(
        "android.permission.ACCESS_SURFACE_FLINGER",
        "android.permission.CONFIGURE_WIFI_DISPLAY",
        "android.permission.CONNECTIVITY_INTERNAL",
    )

    /** Читає файлову систему: не в головному потоці. */
    fun isAvailable(context: Context): Boolean =
        File(LIB).exists() &&
            PERMISSIONS.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private const val EXTRA_THEME = "theme"
    private const val EXTRA_ACCENT = "accent"
    private const val EXTRA_ANIMATION = "animation"

    /** Окремий процес не читає DataStore лаунчера, тож тема передається в Intent. */
    fun intent(context: Context, mode: ThemeMode, accent: Accent, animation: AnimationMode): Intent =
        Intent(context, MiracastActivity::class.java)
            .putExtra(EXTRA_THEME, mode.name)
            .putExtra(EXTRA_ACCENT, accent.name)
            .putExtra(EXTRA_ANIMATION, animation.name)

    internal class Theme(val mode: ThemeMode, val accent: Accent, val animation: AnimationMode)

    internal fun theme(intent: Intent?) = Theme(
        mode = enumOr(intent?.getStringExtra(EXTRA_THEME), ThemeMode.Light),
        accent = enumOr(intent?.getStringExtra(EXTRA_ACCENT), Accent.Olive),
        animation = enumOr(intent?.getStringExtra(EXTRA_ANIMATION), AnimationMode.Light),
    )

    private inline fun <reified E : Enum<E>> enumOr(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default
}
