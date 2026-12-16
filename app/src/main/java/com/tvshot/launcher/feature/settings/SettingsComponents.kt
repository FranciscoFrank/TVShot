package com.tvshot.launcher.feature.settings

import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.scrollShade
import com.tvshot.launcher.core.design.scrollShadeColor
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.labelRes
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.ToggleSwitch
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider
import com.tvshot.launcher.core.design.accentColors

private val NavWidth = 400.dp
private val ColumnGap = 40.dp
private const val CompactSidebarThreshold = 6

/**
 * Вибраний пункт сайдбара: рядки з кількома фокусованими елементами ([FocusWithinRow])
 * перенаправляють туди ← з крайнього лівого елемента. Без цього пошук фокуса 2D бере
 * найближчий елемент лівіше (наприклад, чип акценту в рядку вище), а не сайдбар.
 */
internal val LocalSettingsSidebarFocus = staticCompositionLocalOf<FocusRequester?> { null }

/**
 * Каркас екрана налаштувань (макет Settings): шапка («Назад», заголовок, годинник),
 * сайдбар (розділи лаунчера + блок Android), вертикальний роздільник, вміст і права колонка.
 *
 * Фокус: стартовий фокус отримує [FocusRequester], який вміст передає першому елементу;
 * сайдбар і вміст мають `focusRestorer`, тож перехід ←/→ повертає на останній елемент групи.
 */
@Composable
internal fun SettingsScaffold(
    header: SettingsHeaderState,
    selectedSectionId: String,
    nav: SettingsNavActions,
    modifier: Modifier = Modifier,
    sections: List<SettingsSection> = SettingsSections.launcher,
    androidItems: List<AndroidSettingItem> = AndroidSettingsLinks.items,
    /**
     * Сторінка блоку Android: вибраним у сайдбарі стає цей пункт, жоден розділ лаунчера
     * не підсвічується, а заголовок і підзаголовок беруться з пункту.
     */
    selectedAndroidId: String? = null,
    aside: @Composable ColumnScope.() -> Unit,
    /** Куди поставити фокус на вході замість першого рядка (наприклад, повернення з вибору папки). */
    initialFocus: FocusRequester? = null,
    content: @Composable ColumnScope.(first: FocusRequester) -> Unit,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val first = remember { FocusRequester() }
    val selectedItem = remember { FocusRequester() }
    val mode = LocalUiMode.current
    val visible = remember(sections, mode) { ModeVisibility.sections(mode, sections) }
    val androidItem = selectedAndroidId?.let { id -> androidItems.firstOrNull { it.id == id } }
    val section = if (androidItem != null) {
        SettingsSection(androidItem.id, UiText.res(androidItem.titleRes), UiText.res(androidItem.subtitleRes))
    } else {
        SettingsSections.find(selectedSectionId, visible)
    }

    LaunchedEffect(Unit) {
        for (target in listOfNotNull(initialFocus, first)) {
            repeat(5) {
                if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                withFrameNanos { }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(ColumnGap),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = nav.onBack, backIcon = SettingsIcons.ChevronLeft) {
            TvText(header.clockText, style = TvShotTheme.typography.clockM, maxLines = 1)
        }
        CompositionLocalProvider(LocalSettingsSidebarFocus provides selectedItem) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap),
        ) {
            SettingsSidebar(
                sections = visible,
                selectedId = if (androidItem != null) "" else section.id,
                androidItems = androidItems,
                selectedAndroidId = androidItem?.id,
                selectedItem = selectedItem,
                nav = nav,
                modifier = Modifier.width(NavWidth).fillMaxHeight(),
            )
            VerticalDivider()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // Без збереженого елемента focusRestorer веде на свій запасний вузол навіть
                    // при requestFocus на інший рядок групи, тож запасним стає initialFocus.
                    .then(
                        if (androidItem == null) Modifier else Modifier.focusProperties {
                            // На сторінках Android обране в блоці, а не в списку: ← веде туди.
                            onExit = {
                                if (requestedFocusDirection == FocusDirection.Left) {
                                    cancelFocusChange()
                                    selectedItem.requestFocus()
                                }
                            }
                        },
                    )
                    .focusRestorer(initialFocus ?: first),
                verticalArrangement = Arrangement.spacedBy(sp.m),
            ) {
                SectionHeader(section)
                content(first)
            }
            Column(
                modifier = Modifier.width(NavWidth).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = aside,
            )
        }
        }
    }
}

@Composable
private fun SectionHeader(section: SettingsSection) {
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = TvShotTheme.spacing.l),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        TvText(section.title.asString(), style = TvShotTheme.typography.headline)
        TvText(section.subtitle.asString(), style = TvShotTheme.typography.bodyS, color = TvShotTheme.colors.textMuted)
    }
}

@Composable
private fun SettingsSidebar(
    sections: List<SettingsSection>,
    selectedId: String,
    androidItems: List<AndroidSettingItem>,
    selectedAndroidId: String?,
    selectedItem: FocusRequester,
    nav: SettingsNavActions,
    modifier: Modifier = Modifier,
) {
    // У «Розширеному» режимі розділів більше, ніж уміщається над блоком Android:
    // пункти стають нижчими, а список прокручується, щоб блок Android завжди був на екрані.
    val compact = sections.size > CompactSidebarThreshold
    val gap = if (compact) 4.dp else 6.dp
    // Кожен вибір розділу пересоздає екран (`replace`): без пам'яті прокрутка скидалася б на 0, і
    // вибраний нижній розділ ховався б за краєм (LN-25.19).
    val scroll = rememberScrollState(SidebarScrollMemory.value)
    LaunchedEffect(scroll) { snapshotFlow { scroll.value }.collect { SidebarScrollMemory.value = it } }
    val selectedInView = remember { BringIntoViewRequester() }
    LaunchedEffect(selectedId) {
        withFrameNanos { } // після першого layout
        selectedInView.bringIntoView()
    }
    val shade = scrollShadeColor()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        // Поля під згасання країв: пункт у фокусі чи вибраний не тоне в ньому.
        EdgeFocusScroll(margin = SidebarFadeTop + 8.dp, endMargin = SidebarFadeBottom + 8.dp) {
        Column(
            modifier = Modifier
                .weight(1f)
                .then(if (selectedAndroidId == null) Modifier.focusRestorer(selectedItem) else Modifier)
                .scrollShade(
                    shade, { scroll.canScrollBackward }, { scroll.canScrollForward },
                    bottom = SidebarFadeBottom, top = SidebarFadeTop,
                )
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            TvText(
                stringResource(R.string.settings_sidebar_launcher),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = TvShotTheme.spacing.m),
                style = TvShotTheme.typography.label,
                color = TvShotTheme.colors.textMuted,
                uppercase = true,
            )
            for (s in sections) {
                val selected = s.id == selectedId
                SidebarItem(
                    title = s.title.asString(),
                    selected = selected,
                    onClick = { nav.onSelectSection(s.id) },
                    focusRequester = if (selected) selectedItem else null,
                    height = if (compact) 52.dp else 60.dp,
                    modifier = if (selected) Modifier.bringIntoViewRequester(selectedInView) else Modifier,
                )
            }
        }
        }
        AndroidBlock(androidItems, selectedAndroidId, selectedItem, nav.onAndroidItem, nav.onAllAndroid)
    }
}

@Composable
private fun SidebarItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = if (selected) stringResource(R.string.settings_item_selected, title) else title,
        modifier = modifier.fillMaxWidth().height(height),
        radius = 18.dp,
        scale = 1f,
        restColor = if (selected) c.strong else Color.Transparent,
        restBorder = null,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        role = Role.Tab,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TvText(
                title,
                style = if (selected) TvShotTheme.typography.title else TvShotTheme.typography.bodyL,
                color = if (focused || selected) c.onStrong else c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) TvIcon(TvIcons.Chevron, c.onStrong, size = 22.dp)
        }
    }
}

/** Блок Android: сітка 2 × N системних розділів і кнопка «Усі налаштування Android». */
@Composable
private fun AndroidBlock(
    items: List<AndroidSettingItem>,
    selectedId: String?,
    selectedItem: FocusRequester,
    onItem: (AndroidSettingItem) -> Unit,
    onAll: () -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.panel, RoundedCornerShape(Radii.panel))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel(stringResource(R.string.settings_sidebar_android), color = c.text)
            TvText(stringResource(R.string.settings_sidebar_android_hint), style = t.metaS, color = c.textMuted)
        }
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s)) {
            for (pair in items.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s)) {
                    for (item in pair) {
                        val selected = item.id == selectedId
                        AndroidChip(
                            stringResource(item.titleRes),
                            { onItem(item) },
                            Modifier.weight(1f),
                            selected = selected,
                            focusRequester = if (selected) selectedItem else null,
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        TvFocusSurface(
            onClick = onAll,
            contentDescription = stringResource(R.string.settings_all_android),
            modifier = Modifier.fillMaxWidth().height(46.dp),
            radius = Radii.chip,
            scale = 1f,
            restColor = Color.Transparent,
            restBorder = c.soft,
            ringGap = 2.dp,
            shadowElevation = 0.dp,
            contentAlignment = Alignment.Center,
        ) { focused ->
            val fg = if (focused) c.onStrong else c.text
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
            ) {
                TvText(stringResource(R.string.settings_all_android), style = t.titleS, color = fg, maxLines = 1)
                TvIcon(TvIcons.ArrowUpRight, fg, size = 18.dp)
            }
        }
    }
}

@Composable
private fun AndroidChip(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier,
    selected: Boolean = false,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(if (selected) R.string.settings_item_selected else R.string.settings_item_android, title),
        modifier = modifier.height(46.dp),
        radius = Radii.chip,
        scale = 1f,
        restColor = if (selected) c.strong else c.surface,
        restBorder = null,
        focusRequester = focusRequester,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        TvText(
            title,
            modifier = Modifier.padding(horizontal = TvShotTheme.spacing.m),
            style = TvShotTheme.typography.bodyS,
            color = if (focused || selected) c.onStrong else c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Рядок налаштувань із вкладеними фокусованими елементами (сегменти, чипи): рамка strong 2 dp
 * і кільце на всьому рядку, коли фокус усередині (як на макеті). Лише малювання, без layout.
 */
@Composable
internal fun FocusWithinRow(
    modifier: Modifier = Modifier,
    minHeight: Dp = 88.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val c = TvShotTheme.colors
    val sidebar = LocalSettingsSidebarFocus.current
    var within by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .focusProperties {
                onExit = {
                    if (sidebar != null && requestedFocusDirection == FocusDirection.Left) {
                        cancelFocusChange()
                        sidebar.requestFocus()
                    }
                }
            }
            .focusGroup()
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .onFocusChanged { within = it.hasFocus }
            .drawBehind {
                val r = Radii.settingRow.toPx()
                val w = 2.dp.toPx()
                drawRoundRect(c.surface, cornerRadius = CornerRadius(r))
                drawRoundRect(
                    color = if (within) c.strong else c.outline,
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(r - w / 2),
                    style = Stroke(w),
                )
                if (within) {
                    val rw = Focus.ringWidth.toPx()
                    val out = 4.dp.toPx() + rw / 2
                    drawRoundRect(
                        color = c.soft,
                        topLeft = Offset(-out, -out),
                        size = Size(size.width + 2 * out, size.height + 2 * out),
                        cornerRadius = CornerRadius(r + out),
                        style = Stroke(rw),
                    )
                }
            }
            .padding(horizontal = 28.dp, vertical = TvShotTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

@Composable
internal fun RowTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
    ) {
        TvText(title, style = TvShotTheme.typography.title)
        if (subtitle != null) {
            TvText(subtitle, style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted)
        }
    }
}

/** Рядок «назва + сегментований перемикач» (Анімації, Тема, Формат часу…). */
@Composable
internal fun SegmentedSettingRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    focusRequester: FocusRequester? = null,
) {
    FocusWithinRow(modifier) {
        RowTitle(title, subtitle, Modifier.weight(1f, fill = false).padding(end = TvShotTheme.spacing.l))
        Segmented(
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            contentDescription = title,
            focusRequester = focusRequester,
        )
    }
}

/** Рядок вибору акцентного кольору: три чипи з точкою кольору. */
@Composable
internal fun AccentSettingRow(
    title: String,
    selected: Accent,
    onSelect: (Accent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusWithinRow(modifier) {
        TvText(title, style = TvShotTheme.typography.title)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            for (accent in ACCENTS) {
                AccentChip(accent, accent == selected, { onSelect(accent) })
            }
        }
    }
}

private val ACCENTS = Accent.entries

@Composable
private fun AccentChip(accent: Accent, selected: Boolean, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    val swatch = accentColors(c.mode, accent).strong
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(accent.labelRes()).let { name -> if (selected) stringResource(R.string.settings_row_selected, name) else name },
        modifier = Modifier.height(48.dp),
        radius = Radii.panel,
        scale = 1f,
        restColor = if (selected) c.surfaceMuted else Color.Transparent,
        restBorder = if (selected) c.strong else null,
        focusedColor = c.surfaceMuted,
        focusedBorder = if (selected) c.strong else null,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        role = Role.RadioButton,
        contentAlignment = Alignment.CenterStart,
    ) { _ ->
        Row(
            modifier = Modifier.padding(start = TvShotTheme.spacing.stackGap, end = TvShotTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            Box(Modifier.size(28.dp).background(swatch, CircleShape))
            TvText(
                stringResource(accent.labelRes()),
                style = TvShotTheme.typography.bodyS.copy(
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

/** Компактна картка з перемикачем (4 в ряд на екрані заставки): 86 dp, відступ 18. */
@Composable
internal fun CompactToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val onText = stringResource(R.string.settings_state_on)
    val offText = stringResource(R.string.settings_state_off)
    TvFocusSurface(
        onClick = { onCheckedChange(!checked) },
        contentDescription = title,
        modifier = modifier
            .height(86.dp)
            .semantics { stateDescription = if (checked) onText else offText },
        radius = Radii.settingRow,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        role = Role.Switch,
        contentAlignment = Alignment.CenterStart,
    ) { _ ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TvShotTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TvText(title, style = TvShotTheme.typography.titleM, maxLines = 1)
            ToggleSwitch(checked)
        }
    }
}

/** Картка правої колонки на surface з рамкою (перегляд). */
@Composable
internal fun PreviewCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(TvShotTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel(stringResource(R.string.settings_preview_label), color = c.textMuted)
        content()
    }
}

/** Фокусований рядок-посилання всередині [HintCard]. */
@Composable
internal fun HintLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = text,
        modifier = modifier.fillMaxWidth(),
        radius = Radii.chip,
        scale = 1f,
        restColor = Color.Transparent,
        restBorder = null,
        focusedColor = c.onStrong,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        TvText(
            text,
            modifier = Modifier.padding(horizontal = TvShotTheme.spacing.s, vertical = TvShotTheme.spacing.s),
            style = TvShotTheme.typography.bodyS.copy(lineHeight = 27.sp),
            color = if (focused) c.strong else c.onStrong,
        )
    }
}

/** Згасання країв сайдбара: нижче, ніж у списках розділів, бо сайдбар короткий. */
private val SidebarFadeBottom = 64.dp
private val SidebarFadeTop = 28.dp

/** Прокрутка сайдбара між переходами по розділах (кожен перехід — новий екран). Лише головний потік. */
private object SidebarScrollMemory {
    var value = 0
}
