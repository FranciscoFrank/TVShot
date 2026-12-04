package com.tvshot.launcher.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Нефокусована смужка прогресу: трек + заповнення, пілюля, без анімацій. [fraction] читається
 * у фазі малювання, тож зміна значення не викликає рекомпозиції.
 */
@Composable
fun ProgressTrack(
    fraction: () -> Float,
    modifier: Modifier = Modifier,
    trackColor: Color = TvShotTheme.colors.outline,
    fillColor: Color = TvShotTheme.colors.mid,
    height: Dp = 6.dp,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(trackColor, cornerRadius = r)
                val w = size.width * fraction().coerceIn(0f, 1f)
                if (w > 0f) drawRoundRect(fillColor, size = Size(w, size.height), cornerRadius = r)
            },
    )
}

/** Те саме для статичного значення. */
@Composable
fun ProgressTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = TvShotTheme.colors.outline,
    fillColor: Color = TvShotTheme.colors.mid,
    height: Dp = 6.dp,
) = ProgressTrack({ fraction }, modifier, trackColor, fillColor, height)
