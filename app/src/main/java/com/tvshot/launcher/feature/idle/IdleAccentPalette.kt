package com.tvshot.launcher.feature.idle

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import com.tvshot.launcher.core.design.Accent

/**
 * Домінантний колір фото через `androidx.palette` (LN-12.9) → акцент гами ([IdleAccentPick]).
 * Palette сам зменшує кадр до ~12 тис. пікселів, але квантує на CPU: викликати лише з IO.
 */
internal object IdleAccentPalette {
    fun pick(bitmap: Bitmap, fallback: Accent): Accent =
        runCatching {
            val palette = Palette.from(bitmap).maximumColorCount(COLORS).generate()
            val swatch = palette.dominantSwatch
            if (swatch == null) fallback else IdleAccentPick.nearest(swatch.rgb, fallback)
        }.getOrDefault(fallback)

    private const val COLORS = 12
}
