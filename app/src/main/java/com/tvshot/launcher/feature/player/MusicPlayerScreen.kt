package com.tvshot.launcher.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

private val CoverSize = 560.dp
private val QueueRowHeight = 56.dp
private val QueueGap = 6.dp
private val QueueInset = 8.dp
private const val QueueVisibleRows = 5

/**
 * Аудіоплеєр (макет Music): обкладинка, назва, смужка перемотування, керування, черга.
 * Стартовий фокус: Пауза/Відтворити. Черга — ледачий список із ключами; OK на рядку
 * перемикає трек. Back закриває екран.
 */
@Composable
fun MusicPlayerScreen(
    state: MusicPlayerUiState,
    actions: MusicPlayerActions,
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val playRequester = remember { FocusRequester() }
    BackHandler(onBack = actions.onBack)
    RequestInitialFocus(playRequester)
    val titleStyle = t.displayL
    val artistStyle = remember(t) { t.bodyL }
    val strong = TvShotTheme.typography.metaStrong

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        Row(
            Modifier.height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            IconButton(TvIcons.Back, "Назад", actions.onBack)
            TvText(state.pathLabel, style = t.metaL, color = c.textMuted, maxLines = 1)
        }
        Row(
            Modifier.weight(1f).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(72.dp),
        ) {
            if (cover != null) {
                Image(
                    cover,
                    contentDescription = "Обкладинка",
                    modifier = Modifier.size(CoverSize).clip(RoundedCornerShape(36.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                CoverPlaceholder(state.coverLabel)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(36.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TvText(state.title, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TvText(state.artist, style = artistStyle, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TvText(state.techMeta, style = t.meta, color = c.textMuted, maxLines = 1)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TvText(formatClock(state.positionMs), style = strong, color = c.text)
                    SeekBar(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        onSeekTo = actions.onSeekTo,
                        contentDescription = "Перемотування",
                        modifier = Modifier.weight(1f),
                        knobAlways = false,
                    )
                    TvText(formatClock(state.durationMs), style = t.meta, color = c.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RoundControl(
                        PlayerIcons.Shuffle,
                        if (state.shuffle) "Перемішати: увімкнено" else "Перемішати",
                        actions.onShuffle,
                        selected = state.shuffle,
                    )
                    RoundControl(PlayerIcons.Previous, "Попередній", actions.onPrevious)
                    RoundControl(
                        icon = if (state.playing) PlayerIcons.Pause else PlayerIcons.Play,
                        contentDescription = if (state.playing) "Пауза" else "Відтворити",
                        onClick = actions.onPlayPause,
                        primary = true,
                        size = 76.dp,
                        iconSize = 34.dp,
                        focusRequester = playRequester,
                    )
                    RoundControl(PlayerIcons.Next, "Наступний", actions.onNext)
                    RoundControl(
                        PlayerIcons.Repeat,
                        when (state.repeat) {
                            RepeatMode.Off -> "Повтор: вимкнено"
                            RepeatMode.All -> "Повтор: усі треки"
                            RepeatMode.One -> "Повтор: один трек"
                        },
                        actions.onRepeat,
                        selected = state.repeat != RepeatMode.Off,
                    )
                }
                QueueSection(state, actions)
            }
        }
    }
}

@Composable
private fun QueueSection(state: MusicPlayerUiState, actions: MusicPlayerActions) {
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    val rows = minOf(state.queue.size, QueueVisibleRows)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (state.currentIndex - 1).coerceIn(0, maxOf(state.queue.size - 1, 0)),
    )
    val currentId = state.queue.getOrNull(state.currentIndex)?.id
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvText(
            "Далі в черзі",
            style = TvShotTheme.typography.label,
            color = c.textMuted,
            uppercase = true,
        )
        if (rows > 0) {
            val height = QueueRowHeight * rows + QueueGap * (rows - 1) + QueueInset * 2
            EdgeFocusScroll(margin = QueueInset) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .focusRestorer(first),
                    contentPadding = PaddingValues(vertical = QueueInset, horizontal = QueueInset),
                    verticalArrangement = Arrangement.spacedBy(QueueGap),
                ) {
                    items(state.queue, key = { it.id }) { track ->
                        QueueRow(
                            track = track,
                            current = track.id == currentId,
                            onClick = { actions.onTrack(track.id) },
                            focusRequester = if (track.id == currentId) first else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    track: QueueTrack,
    current: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val title = remember(t, current) {
        if (current) t.bodyM.copy(fontWeight = FontWeight.Medium) else t.bodyM
    }
    TvFocusSurface(
        onClick = onClick,
        contentDescription = track.title +
            (if (track.durationMs > 0L) ", ${formatTrackLength(track.durationMs)}" else "") +
            (if (current) ", зараз грає" else ""),
        modifier = Modifier.fillMaxWidth().height(QueueRowHeight),
        radius = Radii.plate,
        scale = 1f,
        restColor = if (current) c.surfaceMuted else Color.Transparent,
        restBorder = null,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        val muted = if (focused) c.onStrongMuted else c.textMuted
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                if (current) TvIcon(PlayerIcons.Music, fg, size = 18.dp)
                else TvText(track.number, style = t.meta, color = muted, maxLines = 1)
            }
            TvText(track.title, Modifier.weight(1f), style = title, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (track.durationMs > 0L) {
                TvText(formatTrackLength(track.durationMs), style = t.meta, color = if (current && !focused) c.text else muted, maxLines = 1)
            }
        }
    }
}

/** Заглушка обкладинки 560×560 (макет Music): кільця, коло й хвиля з токенів теми, один раз у `Canvas`. */
@Composable
private fun CoverPlaceholder(label: String?) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val wave = remember { PathParser().parsePathString("M60 300c30-34 60-34 90 0s60 34 90 0 60-34 90 0 60 34 90 0").toPath() }
    val ring = remember(c) { c.soft.copy(alpha = 0.6f) }
    val waveColor = remember(c) { c.onStrong.copy(alpha = 0.7f) }
    Box(
        Modifier
            .size(CoverSize)
            .clip(RoundedCornerShape(36.dp))
            .background(c.strong),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / 560f
            withTransform({ scale(s, s, Offset.Zero) }) {
                drawCircle(ring, 210f, Offset(420f, 140f), style = Stroke(3f))
                drawCircle(
                    ring, 150f, Offset(420f, 140f),
                    style = Stroke(3f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 14f))),
                )
                drawCircle(c.mid, 120f, Offset(140f, 440f))
                drawPath(wave, waveColor, style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
        if (label != null) {
            TvText(
                label,
                Modifier.align(Alignment.BottomStart).padding(start = 36.dp, bottom = 34.dp),
                style = t.meta,
                color = c.onStrongMuted,
            )
        }
    }
}

@Composable
private fun MusicPlayerDemo(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        var s by remember { mutableStateOf(fakeMusicPlayerState()) }
        val actions = remember {
            MusicPlayerActions(
                onPlayPause = { s = s.copy(playing = !s.playing) },
                onSeekTo = { s = s.copy(positionMs = it) },
                onShuffle = { s = s.copy(shuffle = !s.shuffle) },
                onRepeat = { s = s.copy(repeat = RepeatMode.entries[(s.repeat.ordinal + 1) % RepeatMode.entries.size]) },
                onTrack = { id -> s = s.copy(currentIndex = s.queue.indexOfFirst { it.id == id }, positionMs = 0L) },
            )
        }
        MusicPlayerScreen(s, actions)
    }
}

@Preview(name = "Music light", widthDp = 1920, heightDp = 1080)
@Composable
private fun MusicPlayerLightPreview() = MusicPlayerDemo(ThemeMode.Light)

@Preview(name = "Music dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun MusicPlayerDarkPreview() = MusicPlayerDemo(ThemeMode.Dark)
