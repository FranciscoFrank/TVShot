package com.tvshot.launcher.feature.lock

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки екрана PIN (шляхи з Pin.dc.html). Дім, замок і галочка спільні: `TvIcons`. */
internal object LockIcons {
    val Sliders: ImageVector by lazy {
        svgIcon(
            "Sliders",
            "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
            "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1",
        )
    }
    val Backspace: ImageVector by lazy { svgIcon("Backspace", "M9 5h11a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H9l-6-7z", "M12 9l6 6M18 9l-6 6") }
    val Alert: ImageVector by lazy { svgIcon("Alert", "M12 3l10 18H2z", "M12 10v5", "M12 18h.01") }
}
