package com.tvshot.launcher.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.data.settings.SubtitleBackground
import com.tvshot.launcher.core.data.settings.SubtitleColor
import com.tvshot.launcher.core.data.settings.SubtitleSize
import com.tvshot.launcher.core.design.SubtitleColors
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Вигляд субтитрів з налаштувань (LN-33.7). */
internal data class SubtitleStyle(
    val size: SubtitleSize = SubtitleSize.Medium,
    val background: SubtitleBackground = SubtitleBackground.Plate,
    val color: SubtitleColor = SubtitleColor.Light,
)

/** Рядок субтитрів: плеєр і перегляд у «Медіа і плеєр» малюють його однаково. */
@Composable
internal fun SubtitleText(text: String, style: SubtitleStyle, modifier: Modifier = Modifier) {
    val fg = when (style.color) {
        SubtitleColor.Light -> SubtitleColors.light
        SubtitleColor.Warm -> SubtitleColors.warm
    }
    val back = when (style.background) {
        SubtitleBackground.Plate -> Modifier.background(SubtitleColors.plate.copy(alpha = 0.82f), RoundedCornerShape(10.dp))
        SubtitleBackground.Translucent -> Modifier.background(SubtitleColors.shade.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        SubtitleBackground.Outline -> Modifier
    }
    val px = style.size.px
    val base = TvShotTheme.typography.titleM.copy(
        fontSize = px.sp,
        lineHeight = (px * 1.25f).sp,
        textAlign = TextAlign.Center,
    )
    // «Контур»: без тла, лише темна тінь навколо літер, щоб читалось і на світлому кадрі.
    val textStyle = if (style.background == SubtitleBackground.Outline) {
        base.copy(shadow = Shadow(SubtitleColors.shade, Offset.Zero, blurRadius = px / 5f))
    } else base
    TvText(
        text,
        modifier = modifier.then(back).padding(horizontal = 18.dp, vertical = 8.dp),
        style = textStyle,
        color = fg,
        maxLines = 3,
    )
}