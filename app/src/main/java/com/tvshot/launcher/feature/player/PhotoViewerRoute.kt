package com.tvshot.launcher.feature.player

import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.media.GalleryPlaylist
import com.tvshot.launcher.core.data.AppGraph
import java.io.File
import com.tvshot.launcher.core.data.settings.MediaSettingsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

private const val ChromeHideMs = 6_000L

/**
 * Перегляд фото папки: ◀/▶ гортають, слайдшоу змінює кадр за інтервалом з налаштувань (LN-33.6),
 * поки хром схований.
 * Декодування йде поза головним потоком; у пам'яті не більше двох кадрів ≤ 1920×1080.
 */
@Composable
internal fun PhotoViewerRoute(path: String, sort: EntrySort, graph: AppGraph, onBack: () -> Unit, gallery: Boolean = false) {
    val scope = rememberCoroutineScope()
    val session = remember(path) {
        PhotoSession(graph.mediaBrowser, scope, path, sort, playlist = if (gallery) GalleryPlaylist.paths else null)
    }
    LaunchedEffect(session) { session.load() }
    DisposableEffect(session) { onDispose(session::release) }

    var chrome by remember { mutableStateOf(true) }
    var slideshow by remember { mutableStateOf(false) }
    var showFileName by remember { mutableStateOf(false) }
    var activity by remember { mutableIntStateOf(0) }
    val media by graph.mediaSettings.settings.collectAsStateWithLifecycle(initialValue = MediaSettingsState())
    val slideshowSeconds = media.slideshow.seconds

    // Слайдшоу чекає, поки поточний кадр справді показано, і лише тоді відлічує інтервал.
    val image = session.image
    LaunchedEffect(slideshow, image, session.failed, slideshowSeconds) {
        if (slideshow && (image != null || session.failed)) {
            delay(slideshowSeconds * 1000L)
            session.step(1)
        }
    }
    LaunchedEffect(chrome, slideshow, activity) {
        if (chrome && !slideshow) {
            delay(ChromeHideMs)
            chrome = false
        }
    }

    val folder = if (gallery) UiText.res(R.string.player_folder_all_photos) else folderLabelOf(path)
    val title = if (showFileName) UiText.Raw(session.entries.getOrNull(session.index)?.name.orEmpty()) else folder
    val thumbs = remember(session.entries) { session.entries.mapIndexed { i, e -> PhotoThumb(e.path, i % 5) } }
    val state = remember(thumbs, session.index, image, slideshow, chrome, title, slideshowSeconds) {
        PhotoViewerUiState(
            albumTitle = title,
            thumbs = thumbs,
            index = session.index,
            width = image?.width ?: 0,
            height = image?.height ?: 0,
            slideshowSeconds = slideshowSeconds,
            slideshowRunning = slideshow,
            chromeVisible = chrome,
        )
    }
    val actions = remember(session, onBack) {
        PhotoViewerActions(
            onBack = {
                if (slideshow) { slideshow = false; chrome = true } else onBack()
            },
            onSelect = { i -> session.show(i, if (i < session.index) -1 else 1) },
            onSlideshow = { slideshow = !slideshow; chrome = !slideshow },
            onRotate = session::rotate,
            onInfo = { showFileName = !showFileName },
            onShowChrome = { slideshow = false; chrome = true },
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown) activity++
                false
            },
    ) {
        PhotoViewerScreen(
            state = state,
            actions = actions,
            background = {
                val photo = session.image
                if (photo != null) {
                    val bitmap = remember(photo) { photo.bitmap.asImageBitmap() }
                    val turns = session.quarterTurns
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .graphicsLayer {
                                rotationZ = turns * 90f
                                val s = rotatedFitScale(size.width, size.height, photo.bitmap.width, photo.bitmap.height, turns)
                                scaleX = s
                                scaleY = s
                            },
                    )
                } else if (session.failed) {
                    Box(Modifier.fillMaxSize().padding(bottom = 160.dp), contentAlignment = Alignment.Center) {
                        PlayerErrorPanel(
                            stringResource(R.string.player_photo_error_title),
                            photoErrorMessage(File(session.entries.getOrNull(session.index)?.name.orEmpty()).extension).asString(),
                            onBack = null,
                        )
                    }
                }
            },
        )
    }
}
