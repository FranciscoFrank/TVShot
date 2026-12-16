package com.tvshot.launcher.feature.island

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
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
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import kotlinx.coroutines.delay
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.core.i18n.asString
import androidx.compose.ui.platform.LocalContext

private val CapsuleWidth = 52.dp
private val GlyphCircle = 36.dp
private val EdgeGap = 16.dp
private val ExpandedRadius = 28.dp

private enum class Form { Capsule, Expanded }

/**
 * Як фокус потрапляє на острівець (LN-25.6): лише → з краю, коли праворуч більше нічого немає
 * ([enterFromEdge]). Інакше геометричний пошук віддавав би йому й ↓ з крайньої плитки першого ряду.
 */
class IslandFocus {
    internal val requester = FocusRequester()

    /** Звичайне поле, не стан: `focusProperties` читає його в момент пошуку фокуса. */
    internal var armed = false

    /** Викликати, коли → нікуди не перемістив фокус. `true`, якщо фокус перейшов на острівець. */
    fun enterFromEdge(): Boolean {
        armed = true
        val ok = runCatching { requester.requestFocus(); true }.getOrDefault(false)
        if (!ok) armed = false
        return ok
    }
}

/**
 * Бічний «острівець» (LN-25.1, макет IslandSpec): капсула біля правого краю по центру висоти.
 * У спокої кругла капсула із синьою сиреною, під час події значок з підписом, на нову подію на
 * [IslandItem.expandMillis] розгортається в плашку. Анімація лише через `graphicsLayer` (alpha,
 * scale), розмір міняється миттєво; у режимі «Вимкнені» без анімації.
 *
 * Фокус (LN-25.6): з [onOpen] острівець фокусується, як звичайний елемент (→ з крайньої плитки,
 * геометричний пошук фокуса). У фокусі він розгортається в плашку з подробицями, OK = [onOpen] з id показаного елемента (тривога чи станція).
 */
@Composable
fun BoxScope.IslandHost(
    state: IslandUiState,
    memory: IslandMemory,
    modifier: Modifier = Modifier,
    onOpen: ((itemId: String?) -> Unit)? = null,
    focus: IslandFocus? = null,
) {
    if (!state.visible) return
    val segments = IslandLogic.segments(state)
    val lead = IslandLogic.lead(state.items)
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(lead?.id, lead?.expandToken) {
        if (lead != null && memory.claimExpansion(lead)) {
            expanded = true
            delay(lead.expandMillis)
        }
        expanded = false
    }
    var focused by remember { mutableStateOf(false) }
    // У фокусі — усі стани списком (LN-25.17); на подію — лише вона.
    val details: List<IslandItem> = if (focused) segments else listOfNotNull(lead?.takeIf { expanded })
    val form = if (details.isNotEmpty()) Form.Expanded else Form.Capsule

    val mode = LocalAnimationMode.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(form, details.map { it.id }) {
        val spec = FocusPolicy.animationSpec(mode)
        if (spec == null) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }

    val resources = LocalContext.current.resources
    val description = stringResource(R.string.island_description, segments.joinToString("; ") { it.description.asString(resources) }.ifEmpty { stringResource(R.string.island_description_calm) })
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
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        val content: @Composable () -> Unit = {
            when (details.size) {
                0 -> Capsule(segments)
                1 -> ExpandedPill(details[0])
                else -> ExpandedList(details)
            }
        }
        if (onOpen == null) {
            Box(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) { content() }
        } else {
            TvFocusSurface(
                // Один стан — його екран; кілька — розділ «Острівець» (null).
                onClick = { onOpen(details.singleOrNull()?.id ?: segments.singleOrNull()?.id) },
                contentDescription = description,
                modifier = Modifier
                    .focusProperties { canFocus = focus == null || focus.armed }
                    .onFocusChanged {
                        focused = it.isFocused
                        if (!it.isFocused) focus?.armed = false
                    },
                focusRequester = focus?.requester,
                radius = if (details.isNotEmpty()) ExpandedRadius else PillRadius,
                scale = 1f,
                restColor = Color.Transparent,
                restBorder = null,
                focusedColor = Color.Transparent,
                shadowElevation = 0.dp,
            ) { content() }
        }
    }
}

@Composable
private fun Capsule(items: List<IslandItem>) {
    val c = TvShotTheme.colors
    // Лише спокій (або місцевість ще не визначена): кругла капсула з синьою сиреною.
    if (items.isEmpty() || (items.size == 1 && items[0].tone == IslandTone.Calm)) {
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
        items.forEachIndexed { index, item ->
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
        Box(Modifier.size(GlyphCircle).background(c.calm, CircleShape), contentAlignment = Alignment.Center) {
            TvIcon(IslandIcons.of(IslandGlyph.Siren), c.onCalm, size = 20.dp)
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
                it.asString(),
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
    val shape = RoundedCornerShape(ExpandedRadius)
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
                item.title.asString(),
                style = t.titleS.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onFill,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TvText(
                item.subtitle.asString(),
                style = t.metaS.copy(fontSize = 13.sp),
                color = colors.onFillMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Острівець у фокусі (LN-25.17): одна плашка, у ній усі стани рядками через роздільник. */
@Composable
private fun ExpandedList(items: List<IslandItem>) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(ExpandedRadius)
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 300.dp, max = 460.dp)
            .shadow(14.dp, shape)
            .background(c.surface, shape)
            .border(2.dp, c.pattern.ring, shape)
            .padding(vertical = 6.dp),
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(2.dp).background(c.outline))
            }
            val colors = toneColors(item.tone)
            Row(
                modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).background(colors.fill, CircleShape), contentAlignment = Alignment.Center) {
                    TvIcon(IslandIcons.of(item.glyph), colors.onFill, size = 24.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvText(
                        item.title.asString(),
                        style = t.titleS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TvText(
                        item.subtitle.asString(),
                        style = t.metaS.copy(fontSize = 13.sp),
                        color = c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private class ToneColors(val fill: Color, val onFill: Color, val onFillMuted: Color)

@Composable
private fun toneColors(tone: IslandTone): ToneColors {
    val c = TvShotTheme.colors
    return when (tone) {
        IslandTone.Alert -> ToneColors(c.alert, c.onAlert, c.onAlert.copy(alpha = 0.85f))
        IslandTone.Accent -> ToneColors(c.strong, c.onStrong, c.onStrongMuted)
        IslandTone.Calm -> ToneColors(c.calm, c.onCalm, c.onCalm.copy(alpha = 0.85f))
    }
}

/**
 * Острівець поза головним (LN-25.5): на заставці й у плеєрі лише значок тривоги з хвилинами —
 * без спокою, розгортання, фокуса й звуку. [offsetX]/[offsetY] — зсув від вигорання на заставці.
 */
@Composable
fun BoxScope.IslandBadge(state: IslandUiState, modifier: Modifier = Modifier, offsetX: Int = 0, offsetY: Int = 0) {
    val alerts = IslandLogic.badgeItems(state)
    if (alerts.isEmpty()) return
    val description = alerts.first().description.asString()
    Box(
        modifier
            .align(Alignment.CenterEnd)
            .padding(end = EdgeGap)
            .graphicsLayer {
                translationX = offsetX.dp.toPx()
                translationY = offsetY.dp.toPx()
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
    ) { Capsule(alerts) }
}
