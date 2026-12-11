package com.tvshot.launcher.feature.idle

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки заставки (шляхи з Idle.dc.html, Lucide-подібні). Хмара спільна: `TvIcons.Cloud`. */
internal object IdleIcons {
    val Music: ImageVector by lazy {
        svgIcon("Music", 1.8f, "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }
}
