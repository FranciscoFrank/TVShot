package com.tvshot.launcher.feature.radio

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки сторінки радіо (макет Radio): серце «обране» у контурному й залитому вигляді. */
internal object RadioIcons {
    private const val HEART = "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"
    val Heart: ImageVector by lazy { svgIcon("Heart", HEART) }
    /** «Кліп»: екран з трикутником відтворення. */
    val Clip: ImageVector by lazy { svgIcon("Clip", "M7 5h10a4 4 0 0 1 4 4v6a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a4 4 0 0 1 4-4z", "M10 9.5v5l4.5-2.5z") }
    val HeartFilled: ImageVector by lazy { com.tvshot.launcher.core.design.filledSvgIcon("HeartFilled", HEART) }
}
