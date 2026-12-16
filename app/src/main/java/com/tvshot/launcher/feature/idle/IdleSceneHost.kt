package com.tvshot.launcher.feature.idle

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.feature.island.IslandBadge
import com.tvshot.launcher.feature.island.rememberIslandState
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.labelRes
import com.tvshot.launcher.core.design.tvShotColors
import com.tvshot.launcher.core.i18n.rememberDateNames
import com.tvshot.launcher.feature.player.MiniPlayerState
import com.tvshot.launcher.feature.settings.IdleMode
import com.tvshot.launcher.feature.weather.WeatherDisplay
import com.tvshot.launcher.feature.weather.WeatherFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext

/**
 * Заставка на справжніх даних: одна сцена для `Screen.Idle` у лаунчері й для `DreamService`.
 * Читає [IdleSettingsStore][com.tvshot.launcher.feature.idle.IdleSettingsStore]; годинник за
 * `ACTION_TIME_TICK`, погода лише з кешу (мережі не торкається), «зараз грає» з аудіосесії.
 * [onDismiss] викликається на будь-яку кнопку пульта.
 */
@Composable
fun IdleSceneHost(graph: AppGraph, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val settings by graph.idleSettings.settings.collectAsStateWithLifecycle(initialValue = IdleSettingsState())
    val now by rememberIdleNow(settings.seconds)
    val started = remember { SystemClock.elapsedRealtime() }
    // Зсув оновлюється разом із годинником (раз на хвилину); крок змінюється раз на кілька хвилин.
    val shift = remember(now) {
        BurnInShift.offsetFor(BurnInShift.stepFor(SystemClock.elapsedRealtime() - started))
    }
    val weather by rememberIdleWeather(graph, settings.weather)
    val playing by rememberIdleNowPlaying(graph, settings.music)

    val slideshow = remember { IdleSlideshow(graph.mediaBrowser) }
    val accent = TvShotTheme.colors.accent
    val appContext = LocalContext.current.applicationContext
    val source = settings.photoSource
    val fromAccent = source == IdlePhotoSource.Accent
    val usbFolder = settings.photoFolder.takeIf { source == IdlePhotoSource.Usb }
    val wantsPhoto = settings.mode != IdleMode.Clock && (source != IdlePhotoSource.Usb || usbFolder != null)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = TvShotTheme.colors
    val scenePalette = remember(colors) {
        ScenePalette.of(
            colors.mode == ThemeMode.Dark, colors.idleBg.toArgb(), colors.bg.toArgb(), colors.surface.toArgb(),
            colors.surfaceMuted.toArgb(), colors.soft.toArgb(), colors.mid.toArgb(), colors.strong.toArgb(),
        )
    }
    LaunchedEffect(slideshow, wantsPhoto, source, usbFolder, accent, settings.photoInterval, settings.blur, settings.blurStrength, settings.tint, scenePalette, lifecycle) {
        if (!wantsPhoto) return@LaunchedEffect
        if (source == IdlePhotoSource.Scenes) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                slideshow.runScenes(scenePalette, colors.mode == ThemeMode.Dark, settings.photoInterval.seconds * 1_000L)
            }
            return@LaunchedEffect
        }
        // Колекція лише під поточний акцент (LN-12.5); тека шукається з IO.
        val folder = when (source) {
            IdlePhotoSource.Accent -> withContext(Dispatchers.IO) { graph.idleCollections.folder(accent)?.path }
            IdlePhotoSource.Usb -> usbFolder
            // Власна папка створюється сама (LN-12.17).
            IdlePhotoSource.Own -> withContext(Dispatchers.IO) { OwnScreensaver.ensure()?.path }
            IdlePhotoSource.Scenes -> null
        } ?: return@LaunchedEffect
        val sourceLabel = IdleOverlayText.sourceLabel(source, appContext.getString(accent.labelRes()), folder)
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            slideshow.run(
                folder,
                settings.photoInterval.seconds * 1_000L,
                source = sourceLabel,
                collection = fromAccent,
                blurRadius = if (settings.blur) settings.blurStrength else 0,
                withVideos = source == IdlePhotoSource.Own,
                // «Тонувати» для власних фото: відтінок підбирається з кожного фото (LN-12.9).
                pickAccent = settings.tint && !fromAccent,
                fallbackAccent = accent,
            )
        }
    }

    val frame = slideshow.current
    val plan = IdleSceneLogic.plan(settings.mode, settings.clockContent, hasPhoto = wantsPhoto && (frame != null || slideshow.video != null))
    val dateNames = rememberDateNames()
    val time = IdleSceneLogic.time(now, settings.seconds)
    val date = if (plan.showDate) IdleSceneLogic.date(now, dateNames) else ""
    val actions = remember(onDismiss) { IdleActions(onDismiss) }
    val island by rememberIslandState(graph)
    Box(Modifier.fillMaxSize()) {
    when (plan.kind) {
        IdleSceneKind.Clock -> IdleScreen(
            IdleUiState(time, date, weather, playing, shift, showClock = plan.showClock),
            actions,
            modifier,
        )
        IdleSceneKind.Photo -> {
            IdlePhotoScreen(
                IdlePhotoUiState(time, date, weather, slideshow.attribution, shift, showClock = plan.showClock, nowPlaying = playing),
                actions,
                modifier,
            ) { SlideshowLayers(slideshow, settings.tint, dim = source != IdlePhotoSource.Scenes) }
        }
    }
    // LN-25.5: тривога на заставці лише значком.
    IslandBadge(island, offsetX = shift.dx, offsetY = shift.dy)
    }
}

@Composable
private fun BoxScope.SlideshowLayers(slideshow: IdleSlideshow, tint: Boolean, dim: Boolean) {
    val animate = LocalAnimationMode.current != AnimationMode.Off
    Box(Modifier.fillMaxSize()) {
        // Відео під фото: наступне фото проступає поверх нього, а вже потім плеєр звільняється.
        slideshow.video?.let { IdleVideoLayer(it) }
        slideshow.previous?.let { PhotoLayer(it, tint, fadeIn = false) }
        slideshow.current?.let { PhotoLayer(it, tint, fadeIn = animate) }
        // У темній темі фото притемнюються (LN-12.5), щоб уночі екран не сліпив.
        val c = TvShotTheme.colors
        if (dim && c.mode == ThemeMode.Dark) {
            Box(Modifier.fillMaxSize().background(c.idleBg.copy(alpha = DARK_DIM_ALPHA)))
        }
    }
}

private const val DARK_DIM_ALPHA = 0.35f

/** Кадр на весь екран. Поява: лише альфа через `graphicsLayer` (без layout), у режимі «Вимкнені» одразу. */
@Composable
private fun PhotoLayer(frame: SlideshowFrame, tint: Boolean, fadeIn: Boolean) {
    // Акцент кадру підібрано з самого фото (LN-12.9); без нього (напр. відео) бере акцент теми.
    val colors = TvShotTheme.colors
    val tone = remember(frame, tint, colors) {
        if (!tint) null else (frame.accent?.let { tvShotColors(colors.mode, it).mid } ?: colors.mid).let {
            ColorFilter.colorMatrix(ColorMatrix(IdleTint.matrix(it.red, it.green, it.blue)))
        }
    }
    val alpha = remember(frame) { Animatable(if (fadeIn) 0f else 1f) }
    LaunchedEffect(frame) {
        if (fadeIn) alpha.animateTo(1f, tween(IdleSlideshow.CROSSFADE_MS))
    }
    Image(
        bitmap = frame.image,
        contentDescription = null,
        // Альфа множиться на саме малювання фото, без позаекранного шару 1920×1088 (8 МБ у кеші GPU,
        // LN-17.8): кадр — одне зображення, перекриттів усередині немає.
        modifier = Modifier.fillMaxSize().graphicsLayer {
            this.alpha = alpha.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        contentScale = if (IdleSceneLogic.cropsToFill(frame.width, frame.height)) ContentScale.Crop else ContentScale.Fit,
        colorFilter = tone,
    )
}

@Composable
private fun rememberIdleWeather(graph: AppGraph, enabled: Boolean): State<IdleWeather?> {
    val repo = graph.weatherRepository
    val flow: Flow<IdleWeather?> = remember(repo, enabled) {
        if (!enabled) flowOf(null) else combine(repo.enabled, repo.city, repo.lastReading, repo.fahrenheit) { on, city, reading, f ->
            WeatherDisplay.toNow(on, city, reading, System.currentTimeMillis())
                ?.let { IdleWeather(WeatherFormat.temperature(it.tempC, f), it.condition.label) }
        }.distinctUntilChanged()
    }
    return flow.collectAsStateWithLifecycle(initialValue = null)
}

/**
 * «Зараз грає» з міні-плеєра. Позиція музики округлена до секунди (міні-плеєр і так оновлюється
 * раз на секунду), у радіо її немає, тож станція перемальовується лише при зміні назви з ICY.
 */
@Composable
private fun rememberIdleNowPlaying(graph: AppGraph, enabled: Boolean): State<IdleNowPlaying?> {
    val flow: Flow<IdleNowPlaying?> = remember(graph, enabled) {
        if (!enabled) flowOf(null) else graph.audio.miniState
            .map { s: MiniPlayerState? -> s?.takeIf { it.playing }?.let(::toIdleNowPlaying) }
            .distinctUntilChanged()
    }
    return flow.collectAsStateWithLifecycle(initialValue = null)
}

private fun toIdleNowPlaying(s: MiniPlayerState): IdleNowPlaying {
    val radio = s.radio?.let { r -> IdleRadio(r.mono, r.station, r.icyTitle) }
    return IdleNowPlaying(
        title = s.title,
        details = s.subtitle,
        radio = radio,
        positionMs = if (radio != null) 0L else s.positionMs / 1_000L * 1_000L,
        durationMs = if (radio != null) 0L else s.durationMs.coerceAtLeast(0L),
    )
}
