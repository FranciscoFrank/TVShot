package com.tvshot.launcher.feature.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.idle.CollectionPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «Колекція» (LN-12.15): фото поточного акценту з авторами Unsplash. Лише перегляд: добірка
 * змінюється разом з акцентом. [photos] `null` = ще читаються.
 */
@Composable
fun IdleCollectionScreen(
    title: String,
    photos: List<CollectionPhoto>?,
    clockText: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.m),
    ) {
        ScreenHeader(title = title, onBack = onBack, backIcon = SettingsIcons.ChevronLeft) {
            TvText(clockText, style = TvShotTheme.typography.clockM, maxLines = 1)
        }
        TvText(
            "Фото з Unsplash під акцент теми. Зміниш акцент — зміниться й добірка.",
            style = TvShotTheme.typography.meta,
            color = c.textMuted,
            maxLines = 1,
        )
        when {
            photos == null -> TvText("Читаю…", style = TvShotTheme.typography.body, color = c.textMuted)
            photos.isEmpty() -> TvText(
                "Фото цієї колекції ще не завантажено на приставку.",
                style = TvShotTheme.typography.body,
                color = c.textMuted,
            )
            else -> PhotoGrid(photos)
        }
    }
}

@Composable
private fun PhotoGrid(photos: List<CollectionPhoto>) {
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    // Відступ під кільце фокуса й масштаб картки, щоб край сітки їх не обрізав.
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        itemsIndexed(photos, key = { _, p -> p.path }) { i, photo ->
            PhotoCard(photo, if (i == 0) first else null)
        }
    }
}

@Composable
private fun PhotoCard(photo: CollectionPhoto, focusRequester: FocusRequester?) {
    val c = TvShotTheme.colors
    val author = photo.author ?: "Unsplash"
    TvFocusSurface(
        onClick = {},
        contentDescription = "Фото: $author",
        radius = Radii.tileSmall,
        scale = com.tvshot.launcher.core.design.Focus.MEDIA_CARD_SCALE,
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
