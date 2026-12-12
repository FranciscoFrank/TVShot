package com.tvshot.launcher.feature.radio

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки сторінки радіо (макет Radio): серце «обране» у контурному й залитому вигляді. */
internal object RadioIcons {
    private const val HEART = "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"
    val Heart: ImageVector by lazy { svgIcon("Heart", HEART) }
    val HeartFilled: ImageVector by lazy { com.tvshot.launcher.core.design.filledSvgIcon("HeartFilled", HEART) }
}
