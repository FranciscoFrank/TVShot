package com.tvshot.launcher.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.image.rememberAppImage
import com.tvshot.launcher.core.design.FocusPolicy
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Розміри меню за макетом ActionMenu (1 dp = 1 px макета). */
private object MenuSpec {
    val width = 540.dp
    val panelPad = 24.dp
    val panelRadius = 30.dp
    val rowHeight = 64.dp
    val rowRadius = 18.dp
    val rowPad = 20.dp
    val rowGap = 16.dp
    val plate = 56.dp
}

@Immutable
internal class MenuItemSpec(
    val action: TileAction,
    val label: String,
    val icon: ImageVector,
    /** Клавіатурна підказка праворуч («OK», «◀ ▶», «↗»). */
    val hint: String? = null,
)

internal fun menuItem(action: TileAction): MenuItemSpec = when (action) {
    TileAction.Open -> MenuItemSpec(action, "Відкрити", TvIcons.Play, "OK")
    TileAction.Pin -> MenuItemSpec(action, "Закріпити в «Головному»", TvIcons.Pin)
    TileAction.Unpin -> MenuItemSpec(action, "Відкріпити з «Головного»", TvIcons.Pin)
    TileAction.Move -> MenuItemSpec(action, "Перемістити", TvIcons.Move, "◀ ▶")
    TileAction.Hide -> MenuItemSpec(action, "Приховати", TvIcons.EyeOff)
    TileAction.Info -> MenuItemSpec(action, "Про застосунок", TvIcons.Info, "↗")
    TileAction.Uninstall -> MenuItemSpec(action, "Видалити", TvIcons.Trash)
}

/**
 * Меню дій на довге OK (макет ActionMenu): затемнення `scrim` і панель з заголовком плитки та
 * пунктами. Стартовий фокус на першому пункті; фокус не виходить за панель (D-pad не «тікає» на
 * плитки під затемненням). Закриття (Back) і повернення фокуса на плитку робить [HomeScreen].
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun ActionMenu(
    target: MenuTarget,
    actions: List<TileAction>,
    isPinned: Boolean,
    loader: AppImageLoader,
    onSelect: (TileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val items = remember(actions) { actions.map(::menuItem) }
    val first = remember { FocusRequester() }
    val mode = LocalAnimationMode.current
    val spec = remember(mode) { FocusPolicy.animationSpec(mode) }
    val alpha = remember { Animatable(if (spec == null) 1f else 0f) }

    LaunchedEffect(Unit) {
        spec?.let { alpha.animateTo(1f, it) }
    }
    LaunchedEffect(Unit) {
        repeat(5) {
            if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            withFrameNanos { }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(MenuSpec.panelRadius)
        Column(
            modifier = Modifier
                .width(MenuSpec.width)
                .graphicsLayer { this.alpha = alpha.value }
                .shadow(30.dp, shape, clip = false)
                .background(c.surface, shape)
                .border(TvShotTheme.spacing.divider, c.outline, shape)
                .padding(MenuSpec.panelPad)
                // Фокус лишається в меню: вихід за межі панелі скасовується.
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MenuHeader(target, isPinned, loader)
            items.forEachIndexed { index, item ->
                if (item.action == TileAction.Uninstall) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .height(TvShotTheme.spacing.divider)
                            .background(c.outline),
                    )
                }
                MenuRow(item, onSelect, if (index == 0) first else null)
            }
        }
        // Підказка кнопок внизу (макет): LN-4 замінить її загальним компонентом.
        KeyHints(
            hints = listOf("OK" to "вибрати", "◀" to "назад — закрити меню"),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
        )
    }
}

@Composable
private fun MenuHeader(target: MenuTarget, isPinned: Boolean, loader: AppImageLoader) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val tile = target.tile
    val (title, subtitle) = when (tile) {
        is HomeTile.App -> tile.entry.label to if (isPinned) "У «Головному»" else "Усі застосунки"
        is HomeTile.Builtin -> when (tile.id) {
            BuiltinId.Cast -> "Трансляція" to "У «Головному»"
            BuiltinId.Media -> "Медіа" to "У «Головному»"
        }
    }
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = TvShotTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MenuSpec.rowGap),
    ) {
        Box(
            modifier = Modifier.size(MenuSpec.plate).background(c.surfaceMuted, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            when (tile) {
                is HomeTile.App -> {
                    val side = MenuSpec.plate * 0.75f
                    val px = with(LocalDensity.current) { side.roundToPx() }
                    val entry = remember(tile.entry) { tile.entry.copy(hasBanner = false) }
                    val image by rememberAppImage(loader, entry, px, px)
                    image?.let {
                        val bitmap = remember(it.bitmap) { it.bitmap.asImageBitmap() }
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(side),
                        )
                    }
                }
                is HomeTile.Builtin -> TvIcon(
                    if (tile.id == BuiltinId.Cast) TvIcons.Cast else TvIcons.Media,
                    c.text,
                    size = 28.dp,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            TvText(title, style = t.titleL, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TvText(subtitle, style = t.meta, color = c.textMuted, maxLines = 1)
        }
    }
}

@Composable
private fun MenuRow(item: MenuItemSpec, onSelect: (TileAction) -> Unit, requester: FocusRequester?) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = { onSelect(item.action) },
        contentDescription = item.label,
        modifier = Modifier.fillMaxWidth().height(MenuSpec.rowHeight),
        radius = MenuSpec.rowRadius,
        scale = 1f,
        restColor = Color.Transparent,
        restBorder = null,
        shadowElevation = 0.dp,
        showRing = false,
        focusRequester = requester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = MenuSpec.rowPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MenuSpec.rowGap),
        ) {
            TvIcon(item.icon, fg, size = 24.dp)
            TvText(
                item.label,
                modifier = Modifier.weight(1f),
                style = TvShotTheme.typography.title,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.hint != null) {
                TvText(
                    item.hint,
                    style = TvShotTheme.typography.meta,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Підказка кнопок: «клавіша + дія» у пілюлі (макет ActionMenu, низ екрана). */
@Composable
internal fun KeyHints(hints: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    Row(
        modifier = modifier
            .background(c.surface, RoundedCornerShape(24.dp))
            .padding(horizontal = 26.dp, vertical = TvShotTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        for ((key, text) in hints) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .border(2.dp, c.outline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TvText(key, style = TvShotTheme.typography.meta, color = c.text, maxLines = 1)
                }
                TvText(text, style = TvShotTheme.typography.meta, color = c.textMuted, maxLines = 1)
            }
        }
    }
}
