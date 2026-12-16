package com.tvshot.launcher.feature.player

import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Поле списку мініатюр під кільце фокуса й масштаб (список обрізає вміст). */
private val ThumbMargin = 14.dp

/**
 * Перегляд фото (макет Photo): плашка з назвою й лічильником, знизу стрічка мініатюр і
 * керування (слайдшоу, повернути, інформація). Стартовий фокус: «Слайдшоу». Фокус на мініатюрі
 * вибирає фото ([PhotoViewerActions.onSelect]). Поки хром схований, ◀/▶ гортають фото,
 * Back закриває переглядач, будь-яка інша клавіша показує хром. [background] — шар фото (за замовчуванням заглушка).
 */
@Composable
fun PhotoViewerScreen(
    state: PhotoViewerUiState,
    actions: PhotoViewerActions,
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = { PhotoScenePlaceholder() },
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    BackHandler(onBack = actions.onBack)
    Box(modifier.fillMaxSize().background(c.surfaceMuted)) {
        background()
        if (state.chromeVisible) {
            val slideshow = remember { FocusRequester() }
            RequestInitialFocus(slideshow)
            InfoChip(
                state,
                Modifier.align(Alignment.TopStart).padding(start = sp.safeHorizontal, top = sp.safeVertical),
            )
            BottomBar(
                state, actions, slideshow,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = sp.safeHorizontal, end = sp.safeHorizontal, bottom = sp.safeVertical),
            )
        } else {
            val catcher = remember { FocusRequester() }
            val photoDescription = stringResource(R.string.player_photo_description, formatPhotoCounter(state.index, state.thumbs.size))
            RequestInitialFocus(catcher)
            Box(
                Modifier
                    .fillMaxSize()
                    .focusRequester(catcher)
                    .onPreviewKeyEvent { e ->
                        // Back закриває переглядач і зі схованим хромом (BackHandler), а не лише показує хром.
                        val code = e.nativeKeyEvent.keyCode
                        if (code == android.view.KeyEvent.KEYCODE_BACK || code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                            return@onPreviewKeyEvent false
                        }
                        if (e.type == KeyEventType.KeyDown) {
                            when (e.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_LEFT ->
                                    actions.onSelect(wrapIndex(state.index, -1, state.thumbs.size))
                                android.view.KeyEvent.KEYCODE_DPAD_RIGHT ->
                                    actions.onSelect(wrapIndex(state.index, 1, state.thumbs.size))
                                else -> actions.onShowChrome()
                            }
                        }
                        true
                    }
                    .focusable()
                    .semantics { contentDescription = photoDescription },
            )
        }
    }
}

@Composable
private fun InfoChip(state: PhotoViewerUiState, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val title = t.bodyStrong
    val meta = photoMeta(state.index, state.thumbs.size, state.width, state.height)
    val album = state.albumTitle.asString()
    val description = stringResource(R.string.player_description_pair, album, meta)
    Row(
        modifier = modifier
            .height(60.dp)
            .background(c.surface, RoundedCornerShape(Radii.cardLarge))
            .padding(horizontal = 24.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TvText(album, style = title, color = c.text, maxLines = 1)
        TvText(meta, style = t.meta, color = c.textMuted, maxLines = 1)
    }
}

@Composable
private fun BottomBar(
    state: PhotoViewerUiState,
    actions: PhotoViewerActions,
    slideshow: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val interval = formatSlideshowInterval(state.slideshowSeconds).asString()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(Radii.cardLarge))
            .padding(horizontal = 30.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Filmstrip(state, actions, Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvFocusSurface(
                onClick = actions.onSlideshow,
                contentDescription = stringResource(
                    R.string.player_slideshow_description,
                    stringResource(if (state.slideshowRunning) R.string.player_slideshow_stop_long else R.string.player_slideshow),
                    interval,
                ),
                modifier = Modifier.height(60.dp),
                radius = PillRadius,
                scale = 1.08f,
                restColor = c.strong,
                restBorder = null,
                shadowElevation = 12.dp,
                focusRequester = slideshow,
                contentAlignment = Alignment.Center,
            ) { _ ->
                Row(
                    Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TvIcon(if (state.slideshowRunning) PlayerIcons.Pause else PlayerIcons.Play, c.onStrong, size = 22.dp)
                    TvText(
                        stringResource(if (state.slideshowRunning) R.string.player_slideshow_stop else R.string.player_slideshow),
                        style = t.bodyStrong,
                        color = c.onStrong,
                        maxLines = 1,
                    )
                    TvText(interval, style = t.meta, color = c.onStrongMuted, maxLines = 1)
                }
            }
            RoundControl(PlayerIcons.Rotate, stringResource(R.string.player_rotate), actions.onRotate)
            RoundControl(TvIcons.Info, stringResource(R.string.player_info), actions.onInfo)
        }
    }
}

@Composable
private fun Filmstrip(state: PhotoViewerUiState, actions: PhotoViewerActions, modifier: Modifier = Modifier) {
    val selected = remember { FocusRequester() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (state.index - 3).coerceAtLeast(0),
    )
    EdgeFocusScroll(margin = ThumbMargin) {
        LazyRow(
            state = listState,
            modifier = modifier
                .height(96.dp + ThumbMargin * 2)
                .focusRestorer(selected),
            contentPadding = PaddingValues(horizontal = ThumbMargin, vertical = ThumbMargin),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(state.thumbs, key = { _, thumb -> thumb.id }) { i, thumb ->
                PhotoThumbItem(
                    thumb = thumb,
                    position = i + 1,
                    total = state.thumbs.size,
                    current = i == state.index,
                    onClick = { actions.onSelect(i) },
                    modifier = Modifier.onFocusChanged { if (it.hasFocus) actions.onSelect(i) },
                    focusRequester = if (i == state.index) selected else null,
                )
            }
        }
    }
}

/** Мініатюра-заглушка: поточна більша (150×96) з рамкою `strong`, решта 132×84. */
@Composable
private fun PhotoThumbItem(
    thumb: PhotoThumb,
    position: Int,
    total: Int,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val tone = when (thumb.tone % 5) {
        0 -> c.mid
        1 -> c.soft
        2 -> c.strong
        3 -> c.surfaceMuted
        else -> c.outline
    }
    val fill = remember(tone) { tone.copy(alpha = 0.85f) }
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.player_photo_thumb, position, total),
        modifier = modifier.size(if (current) 150.dp else 132.dp, if (current) 96.dp else 84.dp),
        radius = if (current) 14.dp else 12.dp,
        scale = 1.08f,
        restColor = fill,
        restBorder = if (current) c.strong else Color.Transparent,
        focusedColor = fill,
        focusedBorder = if (current) c.strong else null,
        shadowElevation = 0.dp,
        focusRequester = focusRequester,
    ) { _ -> }
}

@Composable
private fun PhotoViewerDemo(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        var s by remember { mutableStateOf(fakePhotoViewerState()) }
        val actions = remember {
            PhotoViewerActions(
                onSelect = { s = s.copy(index = it) },
                onSlideshow = { s = s.copy(slideshowRunning = !s.slideshowRunning) },
            )
        }
        PhotoViewerScreen(s, actions)
    }
}

@Preview(name = "Photo light", widthDp = 1920, heightDp = 1080)
@Composable
private fun PhotoViewerLightPreview() = PhotoViewerDemo(ThemeMode.Light)

@Preview(name = "Photo dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun PhotoViewerDarkPreview() = PhotoViewerDemo(ThemeMode.Dark)
