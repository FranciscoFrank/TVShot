package com.tvshot.launcher.feature.island

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.FocusPolicy
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import kotlinx.coroutines.delay

/**
 * Сигнальні кольори плашки тривоги з макета IslandSpec (`#A84B2B` на `#FBEDE4`). Це не колір
 * помилки (`error`) і не акцент: сирена має читатися з кімнати на будь-якій темі.
 */
private object IslandColors {
    val alert = Color(0xFFA84B2B)
    val onAlert = Color(0xFFFBEDE4)

    /** Сирена в спокої (LN-25.12): той самий значок, що й під час тривоги, але синій — «відбій, усе тихо». */
    val calm = Color(0xFF3F6E9C)
    val onCalm = Color(0xFFEEF3F8)
}

private val CapsuleWidth = 52.dp
private val GlyphCircle = 36.dp
private val EdgeGap = 16.dp

private enum class Form { Capsule, Expanded }

/**
 * Бічний «острівець» (LN-25.1, макет IslandSpec): капсула біля правого краю по центру висоти.
 * Не фокусується й не бере клавіш: це лише індикатор. У спокої кругла капсула із синьою сиреною, під час події значок з
 * підписом, на нову подію на [IslandItem.expandMillis] розгортається в плашку. Анімація лише
 * через `graphicsLayer` (alpha, scale), розмір міняється миттєво; у режимі «Вимкнені» без анімації.
 */
@Composable
fun BoxScope.IslandHost(state: IslandUiState, memory: IslandMemory, modifier: Modifier = Modifier) {
    if (!state.visible) return
    val lead = IslandLogic.lead(state.items)
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(lead?.id, lead?.expandToken) {
        if (lead != null && memory.claimExpansion(lead)) {
            expanded = true
            delay(lead.expandMillis)
        }
        expanded = false
    }
    val form = if (lead != null && expanded) Form.Expanded else Form.Capsule

    val mode = LocalAnimationMode.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(form, lead?.id) {
        val spec = FocusPolicy.animationSpec(mode)
        if (spec == null) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }

    val description = when {
        lead == null -> "Острівець: спокійно"
        else -> "Острівець: ${lead.description}"
    }
    Box(
        modifier = modifier
            .align(Alignment.CenterEnd)
            .padding(end = EdgeGap)
            .graphicsLayer {
                val p = progress.value
                alpha = p
                val s = 0.9f + 0.1f * p
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(1f, 0.5f)
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        if (form == Form.Expanded && lead != null) ExpandedPill(lead) else Capsule(state.items)
    }
}

@Composable
private fun Capsule(items: List<IslandItem>) {
    val c = TvShotTheme.colors
    if (items.isEmpty()) {
        CalmCircle()
        return
    }
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .width(CapsuleWidth)
            .shadow(14.dp, shape)
            .background(c.surface, shape)
            .border(2.dp, c.pattern.ring, shape)
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val ordered = IslandLogic.collapsedOrder(items)
        ordered.forEachIndexed { index, item ->
            if (index > 0) Box(Modifier.size(width = 20.dp, height = 2.dp).background(c.pattern.ring, CircleShape))
            CapsuleItem(item)
        }
    }
}

/** Спокій (LN-25.12): кругла капсула 52×52, у ній синя сирена замість крапки. */
@Composable
private fun CalmCircle() {
    val c = TvShotTheme.colors
    Box(
        modifier = Modifier
            .size(CapsuleWidth)
            .shadow(14.dp, CircleShape)
            .background(c.surface, CircleShape)
            .border(2.dp, c.pattern.ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(GlyphCircle).background(IslandColors.calm, CircleShape), contentAlignment = Alignment.Center) {
            TvIcon(IslandIcons.of(IslandGlyph.Siren), IslandColors.onCalm, size = 20.dp)
        }
    }
}

@Composable
private fun CapsuleItem(item: IslandItem) {
    val colors = toneColors(item.tone)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(GlyphCircle).background(colors.fill, CircleShape), contentAlignment = Alignment.Center) {
            TvIcon(IslandIcons.of(item.glyph), colors.onFill, size = 20.dp)
        }
        item.compactLabel?.let {
            TvText(
                it,
                style = TvShotTheme.typography.metaS.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExpandedPill(item: IslandItem) {
    val colors = toneColors(item.tone)
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .widthIn(min = 300.dp, max = 460.dp)
            .shadow(14.dp, shape)
            .background(colors.fill, shape)
            .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).background(colors.onFill, CircleShape), contentAlignment = Alignment.Center) {
            TvIcon(IslandIcons.of(item.glyph), colors.fill, size = 24.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TvText(
                item.title,
                style = t.titleS.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onFill,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TvText(
                item.subtitle,
                style = t.metaS.copy(fontSize = 13.sp),
                color = colors.onFillMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private class ToneColors(val fill: Color, val onFill: Color, val onFillMuted: Color)

@Composable
private fun toneColors(tone: IslandTone): ToneColors {
    val c = TvShotTheme.colors
    return when (tone) {
        IslandTone.Alert -> ToneColors(IslandColors.alert, IslandColors.onAlert, IslandColors.onAlert.copy(alpha = 0.85f))
        IslandTone.Accent -> ToneColors(c.strong, c.onStrong, c.onStrongMuted)
    }
}
