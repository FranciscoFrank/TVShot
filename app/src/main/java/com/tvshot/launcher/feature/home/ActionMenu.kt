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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.design.AppPlateContent
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.HintOverride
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
    @StringRes val label: Int,
    val icon: ImageVector,
    /** Клавіатурна підказка праворуч («OK», «◀ ▶», «↗»). */
    val hint: String? = null,
)

internal fun menuItem(action: TileAction): MenuItemSpec = when (action) {
    TileAction.Open -> MenuItemSpec(action, R.string.home_menu_open, TvIcons.Play, "OK")
    TileAction.Pin -> MenuItemSpec(action, R.string.home_menu_pin, TvIcons.Pin)
    TileAction.Unpin -> MenuItemSpec(action, R.string.home_menu_unpin, TvIcons.Pin)
    TileAction.Move -> MenuItemSpec(action, R.string.home_menu_move, TvIcons.Move, "◀ ▶")
    TileAction.Hide -> MenuItemSpec(action, R.string.home_menu_hide, TvIcons.EyeOff)
    TileAction.Info -> MenuItemSpec(action, R.string.home_menu_info, TvIcons.Info, "↗")
    TileAction.Uninstall -> MenuItemSpec(action, R.string.home_menu_uninstall, TvIcons.Trash)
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
        val select = stringResource(R.string.home_menu_hint_select)
        val close = stringResource(R.string.home_menu_hint_close)
        HintOverride(remember(select, close) { listOf(KeyHint("OK", select), KeyHint("Back", close)) })
    }
}

@Composable
private fun MenuHeader(target: MenuTarget, isPinned: Boolean, loader: AppImageLoader) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val tile = target.tile
    val inMain = stringResource(R.string.home_menu_in_main)
    val (title, subtitle) = when (tile) {
        is HomeTile.App -> tile.entry.label to if (isPinned) inMain else stringResource(R.string.home_section_all_apps)
        is HomeTile.Builtin -> stringResource(builtinTitleRes(tile.id)) to inMain
    }
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = TvShotTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MenuSpec.rowGap),
    ) {
        Box(
            modifier = Modifier.size(MenuSpec.plate).background(c.surfaceMuted, RoundedCornerShape(Radii.plate)),
            contentAlignment = Alignment.Center,
        ) {
            when (tile) {
                is HomeTile.App -> {
                    AppPlateContent(tile.entry, loader, MenuSpec.plate, c.text)
                }
                is HomeTile.Builtin -> TvIcon(
                    when (tile.id) {
                        BuiltinId.Cast -> TvIcons.Cast
                        BuiltinId.Radio -> TvIcons.Radio
                        BuiltinId.Media -> TvIcons.Media
                    },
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
    val label = stringResource(item.label)
    TvFocusSurface(
        onClick = { onSelect(item.action) },
        contentDescription = label,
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
                label,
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

