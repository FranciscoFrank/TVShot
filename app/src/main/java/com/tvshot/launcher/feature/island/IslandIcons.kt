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

    /** Батарея станції (LN-25.3): контур і клема, без рівня заряду — його пише підпис. */
    private val Battery: ImageVector by lazy {
        svgIcon("Battery", "M4 7h13a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z", "M22 11v2")
    }

    /** Блискавка: заряджається або світло є. */
    private val Bolt: ImageVector by lazy { svgIcon("Bolt", "M13 2 4 14h7l-1 8 9-12h-7l1-8z") }

    /** Перекреслена вилка: світло зникло. */
    private val PlugOff: ImageVector by lazy {
        svgIcon("PlugOff", "M9 2v4M15 2v4M6 6h12v4a6 6 0 0 1-12 0z", "M12 16v6", "M3 3l18 18")
    }

    fun of(glyph: IslandGlyph): ImageVector = when (glyph) {
        IslandGlyph.Siren -> Siren
        IslandGlyph.Check -> TvIcons.Check
        IslandGlyph.Battery -> Battery
        IslandGlyph.Bolt -> Bolt
        IslandGlyph.PlugOff -> PlugOff
    }
}
