package com.tvshot.launcher.core.system

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * Joins parts of a one-line summary with a middle dot, as `joinToString(" · ")` did for plain
 * strings. The separator is a resource so a translation may change it; `null` when there is nothing.
 */
fun List<UiText>.joinedDot(): UiText? =
    if (isEmpty()) null else reduce { acc, next -> UiText.res(R.string.core_join_dot, acc, next) }
