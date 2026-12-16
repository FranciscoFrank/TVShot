package com.tvshot.launcher.feature.settings

import android.graphics.Bitmap
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.HintOverride
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.idle.CollectionPhoto
import com.tvshot.launcher.feature.player.PhotoDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «Колекція» (LN-12.15): фото поточного акценту з авторами Unsplash. OK на картці відкриває фото
 * на весь екран (LN-12.16). Добірка змінюється разом з акцентом. [photos] `null` = ще читаються.
 */
@Composable
fun IdleCollectionScreen(
    title: String,
    photos: List<CollectionPhoto>?,
    clockText: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var opened by remember { mutableStateOf<Int?>(null) }
    // Скільки разів закривали перегляд: сигнал сітці повернути фокус на картку [lastOpened].
    var closes by remember { mutableIntStateOf(0) }
    var lastOpened by remember { mutableIntStateOf(0) }
    val viewing = opened?.takeIf { photos != null && it in photos.indices }

    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    Box(modifier.fillMaxSize().background(c.bg)) {
        // Сітка лишається в композиції під переглядом: зберігає прокрутку, а фокус після Back іде
        // одразу на картку, не зачіпаючи «Назад» у шапці. Під переглядом вона лише не малюється.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (viewing == null) 1f else 0f }
                // Знизу без відступу: сітка гортається до краю, місце під панель підказок дає contentPadding.
                .padding(start = sp.safeHorizontal, end = sp.safeHorizontal, top = sp.safeVertical),
            verticalArrangement = Arrangement.spacedBy(sp.m),
        ) {
            ScreenHeader(title = title, onBack = onBack, backIcon = SettingsIcons.ChevronLeft) {
                TvText(clockText, style = TvShotTheme.typography.clockM, maxLines = 1)
            }
            TvText(
                stringResource(R.string.settings_collection_intro),
                style = TvShotTheme.typography.meta,
                color = c.textMuted,
                maxLines = 1,
            )
            when {
                photos == null -> TvText(stringResource(R.string.settings_collection_loading), style = TvShotTheme.typography.body, color = c.textMuted)
                photos.isEmpty() -> TvText(
                    stringResource(R.string.settings_collection_empty),
                    style = TvShotTheme.typography.body,
                    color = c.textMuted,
                )
                else -> PhotoGrid(photos, focusIndex = lastOpened, refocus = closes) { opened = it; lastOpened = it }
            }
        }
        if (photos != null && viewing != null) {
            BackHandler { opened = null; closes++ }
            CollectionPhotoView(
                photos = photos,
                index = viewing,
                onIndex = { opened = it; lastOpened = it },
            )
        }
    }
}

/**
 * Сітка колекції. Фокус стає на картку [focusIndex] на старті й щоразу, коли змінюється [refocus]
 * (закрито перегляд); якщо картка за межами екрана, сітка спершу прокручується до неї.
 */
@Composable
private fun PhotoGrid(
    photos: List<CollectionPhoto>,
    focusIndex: Int,
    refocus: Int,
    onOpen: (Int) -> Unit,
) {
    val state = rememberLazyGridState()
    val requester = remember { FocusRequester() }
    val target = focusIndex.coerceIn(photos.indices)
    LaunchedEffect(refocus) {
        if (state.layoutInfo.visibleItemsInfo.none { it.index == target }) state.scrollToItem(target)
        requester.requestInitialFocus()
    }
    // Сітка тягнеться до низу екрана; поле в кінці тримає картку у фокусі над панеллю підказок,
    // а на початку — кільце фокуса й масштаб у межах сітки.
    EdgeFocusScroll(margin = GridMargin, endMargin = TvShotTheme.spacing.safeVertical + HintClearance) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = state,
            contentPadding = PaddingValues(
                start = GridMargin, end = GridMargin, top = GridMargin,
                bottom = TvShotTheme.spacing.safeVertical + HintClearance,
            ),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            itemsIndexed(photos, key = { _, p -> p.path }) { i, photo ->
                PhotoCard(photo, if (i == target) requester else null, onClick = { onOpen(i) })
            }
        }
    }
}

/** Поле під кільце фокуса (3 + 6 dp) і масштаб картки 1,05. */
private val GridMargin = 20.dp

/** Висота панелі підказок унизу екрана з її відступом. */
private val HintClearance = 24.dp

@Composable
private fun PhotoCard(photo: CollectionPhoto, focusRequester: FocusRequester?, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    val author = photo.author ?: "Unsplash"
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.settings_collection_photo_description, author),
        radius = Radii.tileSmall,
        scale = Focus.MEDIA_CARD_SCALE,
        focusRequester = focusRequester,
    ) { focused ->
        Column {
            val thumb = rememberThumbnail(photo.path)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(Radii.tileSmall))
                    .background(c.surfaceMuted),
            ) {
                thumb?.let {
                    Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            TvText(
                author,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                style = TvShotTheme.typography.meta,
                color = if (focused) c.onStrong else c.textMuted,
                maxLines = 1,
            )
        }
    }
}

/**
 * Фото колекції на весь екран: ◀ ▶ гортають по колу, Back повертає до сітки. У пам'яті один кадр
 * ≤ 1080p, декодується з IO й звільняється при зміні фото.
 */
@Composable
private fun CollectionPhotoView(
    photos: List<CollectionPhoto>,
    index: Int,
    onIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val photo = photos[index]
    val author = photo.author ?: "Unsplash"
    val requester = remember { FocusRequester() }
    val viewerDescription = stringResource(R.string.settings_collection_viewer_description, author, index + 1, photos.size)
    RequestInitialFocus(requester)
    val hintBrowse = stringResource(R.string.settings_collection_hint_browse)
    val hintBack = stringResource(R.string.settings_collection_hint_back)
    HintOverride(remember(hintBrowse, hintBack) { listOf(KeyHint("◀ ▶", hintBrowse), KeyHint("Back", hintBack)) })
    Box(
        modifier
            .fillMaxSize()
            .background(c.idleBg)
            // Перехоплює мишу, щоб наведення не ставило фокус на приховані картки під переглядом.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .focusRequester(requester)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionLeft -> { onIndex(collectionStep(index, photos.size, forward = false)); true }
                    Key.DirectionRight -> { onIndex(collectionStep(index, photos.size, forward = true)); true }
                    // Сітка під переглядом лишається фокусованою: ↑ ↓ не мають туди вести.
                    Key.DirectionUp, Key.DirectionDown -> true
                    else -> false
                }
            }
            .semantics { contentDescription = viewerDescription }
            .focusable(),
    ) {
        val image = rememberFullPhoto(photo.path)
        image?.let {
            Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        TvText(
            stringResource(R.string.settings_collection_viewer_caption, author, index + 1, photos.size),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 72.dp, bottom = 72.dp)
                .background(c.bg, RoundedCornerShape(Radii.plate))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            style = TvShotTheme.typography.meta,
            color = c.textMuted,
            maxLines = 1,
        )
    }
}

/** Наступний (або попередній) індекс по колу; чиста логіка. */
internal fun collectionStep(index: Int, size: Int, forward: Boolean): Int {
    if (size <= 0) return 0
    return if (forward) (index + 1) % size else (index - 1 + size) % size
}

/** Фото під екран 1080p через [PhotoDecoder] (з IO); звільняється, щойно шлях змінився. */
@Composable
private fun rememberFullPhoto(path: String): ImageBitmap? {
    val bitmap by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { runCatching { PhotoDecoder.decode(path)?.bitmap }.getOrNull() }
    }
    val current = bitmap
    DisposableEffect(current) { onDispose { current?.recycle() } }
    return remember(current) { current?.asImageBitmap() }
}

/** Мініатюра 1/8 від 1080p (240×135, RGB_565 ≈ 65 КБ), декодується з IO й звільняється з карткою. */
@Composable
private fun rememberThumbnail(path: String): ImageBitmap? {
    val bitmap by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = THUMB_SAMPLE
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
        }
    }
    val current = bitmap
    DisposableEffect(current) { onDispose { current?.recycle() } }
    return remember(current) { current?.asImageBitmap() }
}

private const val THUMB_SAMPLE = 8
