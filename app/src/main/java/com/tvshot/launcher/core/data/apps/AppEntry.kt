package com.tvshot.launcher.core.data.apps

import androidx.compose.runtime.Immutable

/**
 * Застосунок, який можна запустити з лаунчера. Стабільна модель без Drawable: зображення
 * завантажує [com.tvshot.launcher.core.data.image.AppImageLoader].
 */
@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    /** `true`, якщо активність оголошена з `CATEGORY_LEANBACK_LAUNCHER` (ТВ-інтерфейс). */
    val isLeanback: Boolean,
    /** `true`, якщо в активності чи застосунку є `android:banner`. */
    val hasBanner: Boolean,
    /** `true` для системного застосунку (`FLAG_SYSTEM`): його не можна видалити. */
    val isSystem: Boolean = false,
)
