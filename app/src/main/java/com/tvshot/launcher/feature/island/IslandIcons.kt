package com.tvshot.launcher.feature.island

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.svgIcon

/** Значки острівця; шляхи взято з docs/design/IslandSpec.dc.html. */
internal object IslandIcons {
    private val Siren: ImageVector by lazy {
        svgIcon(
            "Siren",
            "M7 18v-6a5 5 0 0 1 10 0v6",
            "M5 21h14M12 3v2M4.2 6.2l1.4 1.4M19.8 6.2l-1.4 1.4",
            "M10 14a2 2 0 0 1 2-2",
        )
    }

    fun of(glyph: IslandGlyph): ImageVector = when (glyph) {
        IslandGlyph.Siren -> Siren
        IslandGlyph.Check -> TvIcons.Check
    }
}
