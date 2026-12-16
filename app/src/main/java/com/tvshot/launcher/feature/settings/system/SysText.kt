package com.tvshot.launcher.feature.settings.system

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * Склеює короткі частини підпису через « · » (`192.168.0.111 · 100 Мбіт/с`). Роздільник живе в
 * ресурсі, а не в коді; порожній список дає порожній текст.
 */
internal fun dotJoin(parts: List<UiText>): UiText = when (parts.size) {
    0 -> UiText.Empty
    1 -> parts[0]
    2 -> UiText.res(R.string.system_join_2, parts[0], parts[1])
    else -> UiText.res(R.string.system_join_3, parts[0], parts[1], parts[2])
}
