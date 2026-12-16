package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.KeyHintRow
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PlateHideMs = 3_500L

/**
 * Відкритий PDF: [PdfRenderer] не потокобезпечний, тож усе (відкриття, рендер, закриття) йде
 * на одному власному потоці. У кеші не більше трьох сторінок навколо поточної, кожна ≤ екрана.
 */
private class PdfSession(private val path: String, private val maxW: Int, private val maxH: Int) {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private var fd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private val cache = HashMap<Int, Bitmap>()

    /** Кількість сторінок або `null`, якщо файл не відкрився (пошкоджений чи з паролем). */
    suspend fun open(): Int? = withContext(dispatcher) {
        try {
            val d = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
            fd = d
            val r = PdfRenderer(d)
            renderer = r
            r.pageCount.takeIf { it > 0 }
        } catch (_: Exception) {
            // IOException — не PDF чи пошкоджений, SecurityException — захищений паролем.
            null
        }
    }

    /** Растр сторінки [index]; заодно звільняє кеш від сторінок, далеких від неї. */
    suspend fun render(index: Int): Bitmap? = withContext(dispatcher) {
        cache.keys.filter { it < index - 1 || it > index + 1 }.forEach { cache.remove(it) }
        cache[index] ?: draw(index)?.also { cache[index] = it }
    }

    private fun draw(index: Int): Bitmap? {
        val r = renderer ?: return null
        if (index !in 0 until r.pageCount) return null
        return try {
            val page = r.openPage(index)
            try {
                val (w, h) = PdfLogic.fitSize(page.width, page.height, maxW, maxH)
                // Прозорий фон PDF на темному тлі став би чорним: сторінка завжди на білому.
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                    it.eraseColor(Color.WHITE)
                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                }
            } finally {
                page.close()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        executor.execute {
            cache.clear()
            runCatching { renderer?.close() }
            runCatching { fd?.close() }
            renderer = null
            fd = null
        }
        executor.shutdown()
    }
}

/**
 * Показ PDF на весь екран (LN-32): ←/→, ↑/↓ і OK гортають, плашка «N / усього» з'являється
 * на кожній зміні й ховається за 3,5 с. Екран не гасне, поки показ відкритий.
 */
@Composable
internal fun PdfViewerRoute(path: String, onBack: () -> Unit) {
    val metrics = LocalContext.current.resources.displayMetrics
    val session = remember(path) { PdfSession(path, metrics.widthPixels, metrics.heightPixels) }
    DisposableEffect(session) { onDispose(session::release) }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var count by remember(session) { mutableIntStateOf(-1) }
    var index by remember(session) { mutableIntStateOf(0) }
    var page by remember(session) { mutableStateOf<Pair<Int, Bitmap>?>(null) }
    var failed by remember(session) { mutableStateOf(false) }
    var plateTick by remember { mutableIntStateOf(0) }
    var plate by remember { mutableStateOf(true) }

    LaunchedEffect(session) {
        val n = session.open()
        if (n == null) failed = true else count = n
    }
    LaunchedEffect(session, count, index) {
        if (count <= 0) return@LaunchedEffect
        val bmp = session.render(index)
        if (bmp == null) { failed = true; return@LaunchedEffect }
        page = index to bmp
        // Наступна сторінка готується заздалегідь, щоб «далі» показувалось одразу.
        if (index + 1 < count) session.render(index + 1)
    }
    LaunchedEffect(plateTick) {
        plate = true
        delay(PlateHideMs)
        plate = false
    }

    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val name = remember(path) { File(path).name }
    val focus = remember { FocusRequester() }
    RequestInitialFocus(focus)
    val hintTurn = stringResource(R.string.player_pdf_hint_turn)
    val hintNext = stringResource(R.string.player_pdf_hint_next)
    val hintExit = stringResource(R.string.player_pdf_hint_exit)
    val hints = remember(hintTurn, hintNext, hintExit) {
        listOf(KeyHint("← →", hintTurn), KeyHint("OK", hintNext), KeyHint("Back", hintExit))
    }
    val description = stringResource(R.string.player_pdf_description, name)

    Box(
        Modifier
            .fillMaxSize()
            .background(c.idleBg)
            .focusRequester(focus)
            .focusable()
            .semantics { contentDescription = description }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || count <= 0) return@onKeyEvent false
                val delta = when (e.key) {
                    Key.DirectionRight, Key.DirectionDown, Key.DirectionCenter, Key.Enter,
                    Key.NumPadEnter, Key.PageDown, Key.MediaNext, Key.Spacebar -> 1
                    Key.DirectionLeft, Key.DirectionUp, Key.PageUp, Key.MediaPrevious -> -1
                    else -> return@onKeyEvent false
                }
                index = PdfLogic.step(index, delta, count)
                plateTick++
                true
            },
        contentAlignment = Alignment.Center,
    ) {
        val shown = page
        if (failed) {
            PlayerErrorPanel(
                stringResource(R.string.player_pdf_error_title),
                stringResource(R.string.player_pdf_error_body),
                onBack = onBack,
            )
        } else if (shown != null) {
            val bitmap = remember(shown) { shown.second.asImageBitmap() }
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.player_pdf_page, shown.first + 1),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!failed && count > 0) {
            val alpha by animateFloatAsState(
                targetValue = if (plate) 1f else 0f,
                animationSpec = tween(150, easing = FastOutSlowInEasing),
                label = "pdfPlate",
            )
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 56.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .background(c.surface, RoundedCornerShape(24.dp))
                    .padding(horizontal = 26.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                TvText(PdfLogic.pageLabel(index, count), style = t.metric, color = c.text, maxLines = 1)
                TvText(name, style = t.meta, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 640.dp))
                KeyHintRow(hints)
            }
        }
    }
}
