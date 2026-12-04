package com.tvshot.launcher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.image.rememberAppImage
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

private val FocusMargin = 12.dp

/** Запитувачі фокуса рядків за пакетом. */
private class RowRequesters {
    private val map = HashMap<String, FocusRequester>()

    fun forKey(key: String): FocusRequester = map.getOrPut(key) { FocusRequester() }

    fun peek(key: String): FocusRequester? = map[key]

    fun remove(key: String) {
        map.remove(key)
    }
}

/**
 * Екран «Приховані застосунки» (макет Hidden, LN-2.7): список прихованих із дією «Показати»,
 * підказка й лічильник праворуч. Поки немає налаштувань (LN-7), його відкриває шестерня верхньої
 * панелі; навігація зліва з макета з'явиться разом з ними.
 *
 * Фокус: перший рядок (або «Назад», якщо список порожній). Після «Показати» рядок зникає, а фокус
 * переходить на сусідній. Back закриває екран ([onBack]).
 */
@Composable
internal fun HiddenAppsScreen(
    hidden: List<AppEntry>,
    totalApps: Int,
    loader: AppImageLoader,
    onShow: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    BackHandler(enabled = true, onBack = onBack)

    val backRequester = remember { FocusRequester() }
    val rowRequesters = remember { RowRequesters() }
    val listState = rememberLazyListState()
    // Пакет, який щойно показали: фокус треба передати сусіднім рядкам, коли він зникне зі списку.
    var pending by remember { mutableStateOf<Pair<String, Int>?>(null) }

    LaunchedEffect(Unit) {
        // Стартовий фокус (CLAUDE.md §5).
        val first = hidden.firstOrNull()?.packageName
        repeat(8) {
            val row = first?.let { rowRequesters.peek(it) }
            if (row != null && row.tryFocus()) return@LaunchedEffect
            if (first == null) {
                backRequester.tryFocus()
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
        backRequester.tryFocus()
    }
    LaunchedEffect(hidden) {
        val (pkg, index) = pending ?: return@LaunchedEffect
        if (hidden.any { it.packageName == pkg }) return@LaunchedEffect
        pending = null
        rowRequesters.remove(pkg)
        val next = hidden.getOrNull(index.coerceAtMost(hidden.lastIndex))
        if (next == null) {
            backRequester.tryFocus()
            return@LaunchedEffect
        }
        val target = hidden.indexOf(next)
        listState.scrollToItem(target)
        repeat(3) {
            if (rowRequesters.peek(next.packageName)?.tryFocus() == true) {
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
    }

    EdgeFocusScroll(margin = FocusMargin) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(c.bg)
                .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
            verticalArrangement = Arrangement.spacedBy(sp.xxl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                IconButton(
                    icon = TvIcons.Back,
                    contentDescription = "Назад",
                    onClick = onBack,
                    focusRequester = backRequester,
                )
                TvText("Приховані застосунки", style = t.titleL, maxLines = 1)
            }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = sp.l),
                        verticalArrangement = Arrangement.spacedBy(sp.m),
                    ) {
                        TvText("Головний екран ›", style = t.meta, color = c.textMuted)
                        TvText(
                            "Вимкнені тут не показуються на головному екрані, але працюють як звичайно.",
                            style = t.body,
                            color = c.textMuted,
                        )
                    }
                    if (hidden.isEmpty()) {
                        EmptyState()
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(vertical = FocusMargin, horizontal = FocusMargin),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(hidden, key = { it.packageName }) { app ->
                                val requester = rowRequesters.forKey(app.packageName)
                                HiddenRow(
                                    app = app,
                                    loader = loader,
                                    requester = requester,
                                    onShow = {
                                        pending = app.packageName to hidden.indexOf(app)
                                        onShow(app.packageName)
                                    },
                                )
                            }
                        }
                    }
                }
                Column(modifier = Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    HintCard()
                    CounterCard(hidden.size, totalApps)
                }
            }
        }
    }
}

@Composable
private fun HiddenRow(app: AppEntry, loader: AppImageLoader, requester: FocusRequester, onShow: () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onShow,
        contentDescription = "Показати ${app.label} на головному екрані",
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
        radius = Radii.settingRow,
        scale = 1.02f,
        focusRequester = requester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l),
            ) {
                val plate = 44.dp
                val side = plate * 0.75f
                val px = with(LocalDensity.current) { side.roundToPx() }
                val entry = remember(app) { app.copy(hasBanner = false) }
                val image by rememberAppImage(loader, entry, px, px)
                Box(
                    modifier = Modifier
                        .size(plate)
                        .background(if (focused) c.mid else c.surfaceMuted, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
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
                TvText(
                    app.label,
                    style = t.title,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                TvText(
                    "приховано",
                    style = t.meta,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .background(if (focused) c.mid else c.surfaceMuted, RoundedCornerShape(PillRadius))
                        .padding(horizontal = 22.dp, vertical = TvShotTheme.spacing.s),
                ) {
                    TvText(
                        "Показати",
                        style = t.body,
                        color = if (focused) c.onStrong else c.text,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(Radii.settingRow))
            .border(TvShotTheme.spacing.divider, c.outline, RoundedCornerShape(Radii.settingRow))
            .padding(horizontal = 26.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
    ) {
        TvText("Немає прихованих застосунків", style = t.title)
        TvText(
            "Щоб приховати застосунок, утримуйте OK на його плитці й виберіть «Приховати».",
            style = t.body,
            color = c.textMuted,
        )
    }
}

@Composable
private fun HintCard() {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(26.dp))
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l),
    ) {
        TvText("Підказка", style = t.label, color = c.onStrongMuted, uppercase = true)
        TvText("Нічого не видаляється", style = t.titleL, color = c.onStrong)
        TvText("Приховування лише прибирає плитку.", style = t.body, color = c.onStrongMuted)
        TvText("Повернути застосунок можна тут у будь-який момент.", style = t.body, color = c.onStrongMuted)
    }
}

@Composable
private fun CounterCard(hidden: Int, total: Int) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(Radii.settingRow))
            .border(TvShotTheme.spacing.divider, c.outline, RoundedCornerShape(Radii.settingRow))
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        TvText("Приховано", style = t.meta, color = c.textMuted, uppercase = true)
        TvText(hidden.toString(), style = t.clock)
        TvText("з $total застосунків", style = t.body, color = c.textMuted)
    }
}

private fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)
