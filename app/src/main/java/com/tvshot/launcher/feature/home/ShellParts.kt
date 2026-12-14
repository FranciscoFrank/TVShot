package com.tvshot.launcher.feature.home

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки екранів Cast / Weather / Quick, шляхи з макетів (docs/design). */
internal object ShellIcons {
    val Smartphone: ImageVector by lazy {
        svgIcon(
            "Smartphone",
            "M9.5 2.5h5A2.5 2.5 0 0 1 17 5v14a2.5 2.5 0 0 1-2.5 2.5h-5A2.5 2.5 0 0 1 7 19V5a2.5 2.5 0 0 1 2.5-2.5z",
            "M11 18.5h2",
        )
    }
    val Moon: ImageVector by lazy { svgIcon("Moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z") }
    val Restart: ImageVector by lazy { svgIcon("Restart", "M4 12a8 8 0 1 0 2.3-5.7M4 4v5h5") }
    val Timer: ImageVector by lazy { svgIcon("Timer", "M20 13a8 8 0 1 1-16 0 8 8 0 0 1 16 0z", "M12 9v4l2.5 2.5M9 2h6") }
    val FreeMemory: ImageVector by lazy { svgIcon("FreeMemory", "M14 4l6 6M12 6l6 6-7 7H6v-5z", "M8 14l3 3") }
    val Search: ImageVector by lazy { svgIcon("Search", "M17.5 11a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0z", "M16 16l5 5") }
    val Gamepad: ImageVector by lazy {
        svgIcon(
            "Gamepad",
            "M7 7h10a5 5 0 0 1 5 5v1.5a3 3 0 0 1-5.3 1.9L15 14H9l-1.7 1.4A3 3 0 0 1 2 13.5V12a5 5 0 0 1 5-5z",
            "M8 10v3M6.5 11.5h3M15.5 11h.01M17.5 12.5h.01",
        )
    }
    val MapPin: ImageVector by lazy {
        svgIcon("MapPin", "M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z", "M14.5 10a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
    }
}


