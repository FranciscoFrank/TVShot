package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.data.apps.AppGlyph

/**
 * Власні значки застосунків (LN-30.2): контур 24×24, штрих 1,75, круглі кінці, у стилі [TvIcons].
 * Частину контурів адаптовано з Lucide (ISC), див. `docs/ASSETS.md`.
 */
fun AppGlyph.vector(): ImageVector = when (this) {
    AppGlyph.Settings -> TvIcons.Gear
    AppGlyph.ScreenMirror -> TvIcons.Cast
    AppGlyph.VideoStream -> AppGlyphIcons.VideoStream
    AppGlyph.Browser -> AppGlyphIcons.Browser
    AppGlyph.Music -> AppGlyphIcons.Music
    AppGlyph.VideoPlayer -> AppGlyphIcons.VideoPlayer
    AppGlyph.Files -> AppGlyphIcons.Files
    AppGlyph.Gallery -> AppGlyphIcons.Gallery
    AppGlyph.Clock -> AppGlyphIcons.Clock
    AppGlyph.Store -> AppGlyphIcons.Store
    AppGlyph.Messenger -> AppGlyphIcons.Messenger
    AppGlyph.Tv -> AppGlyphIcons.Tv
    AppGlyph.Terminal -> AppGlyphIcons.Terminal
}

private object AppGlyphIcons {
    /** Екран з трикутником відтворення (не логотип YouTube). */
    val VideoStream: ImageVector by lazy {
        svgIcon(
            "VideoStream",
            "M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
            "M8 20h8", "M10 8.5l5 2.5-5 2.5z",
        )
    }
    // Lucide: globe.
    val Browser: ImageVector by lazy {
        svgIcon(
            "Browser", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z",
            "M12 3a14 14 0 0 0 0 18 14 14 0 0 0 0-18", "M3 12h18",
        )
    }
    // Lucide: music.
    val Music: ImageVector by lazy {
        svgIcon("Music", "M9 18V5l12-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M21 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }
    val VideoPlayer: ImageVector by lazy {
        svgIcon("VideoPlayer", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M10 8.5l5 3.5-5 3.5z")
    }
    // Lucide: folder.
    val Files: ImageVector by lazy {
        svgIcon("Files", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    }
    // Lucide: image.
    val Gallery: ImageVector by lazy {
        svgIcon(
            "Gallery", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M8.5 9a1.5 1.5 0 1 0 3 0 1.5 1.5 0 1 0-3 0z", "M21 16l-5-5L6 20",
        )
    }
    // Lucide: clock.
    val Clock: ImageVector by lazy { svgIcon("Clock", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v5l3 2") }
    // Lucide: shopping-bag.
    val Store: ImageVector by lazy {
        svgIcon("Store", "M6 3h12l3 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7z", "M3 7h18", "M16 11a4 4 0 0 1-8 0")
    }
    val Messenger: ImageVector by lazy {
        svgIcon("Messenger", "M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1h-9l-5 4v-4H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z")
    }
    val Tv: ImageVector by lazy {
        svgIcon("Tv", "M5 8h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2z", "M8 3l4 5 4-5")
    }
    // Lucide: terminal.
    val Terminal: ImageVector by lazy { svgIcon("Terminal", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M7 9l3 3-3 3", "M13 15h4") }
}
