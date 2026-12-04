package com.tvshot.launcher.feature.input

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

private val MouseIcon: ImageVector by lazy {
    ImageVector.Builder("Mouse", 24.dp, 24.dp, 24f, 24f).apply {
        for (d in listOf("M12 3a6 6 0 0 1 6 6v6a6 6 0 0 1-6 6 6 6 0 0 1-6-6V9a6 6 0 0 1 6-6z", "M12 7v4")) {
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}

internal const val MOUSE_NOTICE_TITLE = "Підключено мишу"
internal const val MOUSE_NOTICE_HINT = "курсор увімкнено · D-pad поверне фокус"

/**
 * Тост «Підключено мишу» (макет MouseMode): пілюля `strong` 56 dp з тінню. Показ і ховання
 * лише прозорістю через `graphicsLayer`; сам час показу (≈3 с) задає викликач.
 * Не інтерактивний, тому читається як живе повідомлення ([LiveRegionMode.Polite]).
 */
@Composable
fun MouseConnectedNotice(visible: Boolean, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val animated = LocalAnimationMode.current != AnimationMode.Off
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (animated) 150 else 0, easing = FastOutSlowInEasing),
        label = "mouse-notice",
    )
    val titleStyle = remember(t) { t.body.copy(fontSize = 19.sp, fontWeight = FontWeight.Medium) }
    val hintStyle = remember(t) { t.meta.copy(fontSize = 14.sp) }
    if (alpha == 0f && !visible) return
    Row(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                shadowElevation = 14.dp.toPx()
                shape = RoundedCornerShape(28.dp)
                clip = false
            }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "$MOUSE_NOTICE_TITLE, $MOUSE_NOTICE_HINT"
            }
            .height(56.dp)
            .background(c.strong, RoundedCornerShape(28.dp))
            .padding(start = 16.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TvIcon(MouseIcon, c.onStrong, size = 24.dp)
        TvText(MOUSE_NOTICE_TITLE, style = titleStyle, color = c.onStrong, maxLines = 1)
        TvText(MOUSE_NOTICE_HINT, style = hintStyle, color = c.onStrongMuted, maxLines = 1)
    }
}
