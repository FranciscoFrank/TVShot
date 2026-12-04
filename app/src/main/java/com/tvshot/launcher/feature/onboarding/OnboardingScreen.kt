package com.tvshot.launcher.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.accentColors
import com.tvshot.launcher.core.design.tvShotColors

private val StepLabels = listOf("Тема й акцент", "Місто для погоди", "Зробити головним екраном")
private val Accents = Accent.values().toList()

private fun accentName(a: Accent) = when (a) {
    Accent.Olive -> "Олива"
    Accent.Moss -> "Мох"
    Accent.Khaki -> "Хакі"
}

private fun themeName(m: ThemeMode) = if (m == ThemeMode.Light) "Світла" else "Темна"

/**
 * Майстер першого запуску (Onboarding.dc.html, LN-20.1): тема й акцент → місто → «Home → Завжди».
 * Вміст загорнуто у власний [TvShotTheme] з обраними темою й акцентом, тож вибір видно одразу.
 * Back повертає на крок назад (на першому кроці не перехоплюється). Стартовий фокус: обрана
 * картка теми / обране місто / «Готово»; групи мають `focusRestorer`.
 */
@Composable
fun OnboardingScreen(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    TvShotTheme(mode = state.theme, accent = state.accent, animationMode = LocalAnimationMode.current) {
        BackHandler(enabled = state.step.previous() != null) { actions.onBack() }
        val c = TvShotTheme.colors
        val sp = TvShotTheme.spacing
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(c.bg)
                .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(90.dp),
        ) {
            Intro(state.step, Modifier.width(560.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(30.dp)) {
                when (state.step) {
                    OnboardingStep.Theme -> ThemeStep(state, actions)
                    OnboardingStep.City -> CityStep(state, actions)
                    OnboardingStep.Home -> HomeStep(actions)
                }
            }
        }
    }
}

@Composable
private fun Intro(step: OnboardingStep, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val h1 = remember(t) { t.titleL.copy(fontSize = 68.sp, lineHeight = 75.sp) }
    val paragraph = remember(t) { t.body.copy(fontSize = 22.sp, lineHeight = 33.sp) }
    val stepLabel = remember(t) { t.label.copy(letterSpacing = 2.sp) }
    val (title, text) = when (step) {
        OnboardingStep.Theme -> "Вітаємо в TV-Shot" to
            "Три короткі кроки — і приставка готова. Усе можна змінити пізніше в налаштуваннях."
        OnboardingStep.City -> "Яке у вас місто?" to
            "Для погоди на головному екрані й заставці. Місто можна змінити пізніше."
        OnboardingStep.Home -> "Зробіть TV-Shot головним" to
            "Щоб кнопка Home на пульті завжди вела сюди, один раз оберіть TV-Shot у системному вікні."
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(34.dp)) {
        TvText(
            "Крок ${step.number} з ${OnboardingStep.COUNT}",
            style = stepLabel, color = c.textMuted, uppercase = true,
        )
        TvText(title, style = h1)
        TvText(text, style = paragraph, color = c.textMuted)
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            StepLabels.forEachIndexed { i, label -> StepRow(i + 1, label, step.number) }
        }
    }
}

@Composable
private fun StepRow(number: Int, label: String, current: Int) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val done = number < current
    val active = number == current
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Крок $number: $label" + if (active) ", поточний" else if (done) ", готово" else ""
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val circle = Modifier.size(40.dp)
        Box(
            modifier = when {
                active -> circle.background(c.strong, CircleShape)
                done -> circle.background(c.surfaceMuted, CircleShape)
                else -> circle.border(2.dp, c.outline, CircleShape)
            },
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                TvIcon(OnboardingIcons.Check, c.text, size = 20.dp)
            } else {
                TvText(
                    number.toString(),
                    style = t.metric.copy(fontSize = 16.sp, lineHeight = 20.sp),
                    color = if (active) c.onStrong else c.textMuted,
                )
            }
        }
        TvText(
            label,
            style = if (active) t.title.copy(fontSize = 20.sp) else t.body,
            color = if (active) c.text else c.textMuted,
            maxLines = 1,
        )
    }
}

// region Крок 1: тема й акцент

@Composable
private fun ThemeStep(state: OnboardingUiState, actions: OnboardingActions) {
    val first = remember { FocusRequester() }
    val accentFirst = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestInitialFocus() }
    SectionTitle("Оберіть тему")
    Row(
        Modifier.fillMaxWidth().focusGroup().focusRestorer(first),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        for (mode in ThemeMode.values()) {
            val selected = mode == state.theme
            ThemeCard(
                mode = mode,
                accent = state.accent,
                selected = selected,
                onClick = { actions.onSelectTheme(mode) },
                modifier = Modifier.weight(1f),
                focusRequester = if (selected) first else null,
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        TvText("Акцент", color = TvShotTheme.colors.textMuted)
        Row(
            Modifier.focusGroup().focusRestorer(accentFirst),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (accent in Accents) {
                val selected = accent == state.accent
                AccentChip(
                    accent = accent,
                    theme = state.theme,
                    selected = selected,
                    onClick = { actions.onSelectAccent(accent) },
                    focusRequester = if (selected) accentFirst else null,
                )
            }
        }
    }
    WizardFooter(hints = ThemeHints) {
        TvButton("Далі", actions.onNext, primary = true)
    }
}

@Composable
private fun ThemeCard(
    mode: ThemeMode,
    accent: Accent,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val name = themeName(mode)
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "Тема: $name" + if (selected) ", вибрано" else "",
        modifier = modifier,
        radius = Radii.tileLarge,
        scale = Focus.MEDIA_CARD_SCALE,
        restBorder = if (selected) c.strong else c.outline,
        role = Role.RadioButton,
        focusRequester = focusRequester,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            ThemePreview(mode, accent)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TvText(name, style = t.title, color = fg, maxLines = 1)
                if (selected) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvIcon(OnboardingIcons.Check, fg, size = 18.dp)
                        TvText("вибрано", style = t.meta.copy(fontSize = 14.sp, lineHeight = 18.sp), color = fg, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Мініатюра головного екрана в кольорах теми [mode] і акценту [accent] (перегляд вибору). */
@Composable
private fun ThemePreview(mode: ThemeMode, accent: Accent) {
    val pc = remember(mode, accent) { tvShotColors(mode, accent) }
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .drawBehind {
                fun px(v: Float) = v.dp.toPx()
                drawRoundRect(pc.bg, cornerRadius = CornerRadius(px(18f)))
                val pad = px(18f)
                val inner = size.width - 2 * pad
                // Верхня панель: три «чипи», рознесені по краях.
                val barH = px(14f)
                val r7 = CornerRadius(px(7f))
                drawRoundRect(pc.surface, Offset(pad, pad), Size(px(60f), barH), r7)
                val midX = pad + px(60f) + (inner - px(60f) - px(44f) - px(22f)) / 2f
                drawRoundRect(pc.text.copy(alpha = 0.6f), Offset(midX, pad), Size(px(44f), barH), r7)
                drawRoundRect(pc.surface, Offset(pad + inner - px(22f), pad), Size(px(22f), barH), r7)
                // Нижній ряд: п'ять малих плиток.
                val bottomH = px(34f)
                val bottomY = size.height - pad - bottomH
                val gap8 = px(8f)
                val small = (inner - 4 * gap8) / 5f
                for (i in 0 until 5) {
                    drawRoundRect(pc.surface, Offset(pad + i * (small + gap8), bottomY), Size(small, bottomH), CornerRadius(px(8f)))
                }
                // Середній ряд: три плитки 1,2 : 1 : 1, перша в кольорі акценту.
                val midTop = pad + barH + px(12f)
                val midH = bottomY - px(12f) - midTop
                val gap10 = px(10f)
                val unit = (inner - 2 * gap10) / 3.2f
                val r12 = CornerRadius(px(12f))
                drawRoundRect(pc.strong, Offset(pad, midTop), Size(unit * 1.2f, midH), r12)
                drawRoundRect(pc.surface, Offset(pad + unit * 1.2f + gap10, midTop), Size(unit, midH), r12)
                drawRoundRect(pc.surface, Offset(pad + unit * 2.2f + 2 * gap10, midTop), Size(unit, midH), r12)
            },
    )
}

@Composable
private fun AccentChip(
    accent: Accent,
    theme: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val swatch = remember(theme, accent) { accentColors(theme, accent).strong }
    val name = accentName(accent)
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "Акцент: $name" + if (selected) ", вибрано" else "",
        modifier = Modifier.height(52.dp),
        radius = PillRadius,
        ringGap = 4.dp,
        restColor = if (selected) c.surfaceMuted else Color.Transparent,
        restBorder = if (selected) c.strong else null,
        role = Role.RadioButton,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(
            Modifier.padding(start = 12.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val dot = Modifier.size(30.dp)
            Box(if (focused) dot.border(2.dp, c.onStrong, CircleShape).background(swatch, CircleShape) else dot.background(swatch, CircleShape))
            TvText(
                name,
                style = t.body.copy(fontSize = 19.sp, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
                color = if (focused) c.onStrong else c.text,
                maxLines = 1,
            )
        }
    }
}

// endregion

// region Крок 2: місто

@Composable
private fun CityStep(state: OnboardingUiState, actions: OnboardingActions) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestInitialFocus() }
    // `null` у кінці = плитка «Інше місто…».
    val rows = remember(state.cities) { (state.cities + listOf<String?>(null)).chunked(3) }
    val initial = state.selectedCity?.takeIf { it in state.cities } ?: state.cities.firstOrNull()
    SectionTitle("Місто для погоди")
    Column(
        Modifier.fillMaxWidth().focusGroup().focusRestorer(first),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (city in row) {
                    CityTile(
                        city = city,
                        selected = city != null && city == state.selectedCity,
                        onClick = { if (city == null) actions.onOtherCity() else actions.onSelectCity(city) },
                        modifier = Modifier.weight(1f),
                        focusRequester = if (city == initial) first else null,
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    WizardFooter(hints = CityHints) {
        TvButton("Назад", actions.onBack)
        TvButton("Пропустити", actions.onNext)
        TvButton("Далі", actions.onNext, primary = true)
    }
}

@Composable
private fun CityTile(
    city: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val label = city ?: "Інше місто…"
    TvFocusSurface(
        onClick = onClick,
        contentDescription = if (city == null) "Обрати інше місто" else "Місто: $city" + if (selected) ", вибрано" else "",
        modifier = modifier.height(72.dp),
        radius = Radii.tileSmall,
        restColor = when {
            selected -> c.strong
            city == null -> c.surfaceMuted
            else -> c.surface
        },
        restBorder = if (selected) null else c.outline,
        role = Role.RadioButton,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        val fg = if (focused || selected) c.onStrong else c.text
        Row(
            Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (city == null) TvIcon(TvIcons.Plus, fg, size = 24.dp)
            if (selected) TvIcon(OnboardingIcons.Check, fg, size = 22.dp)
            TvText(label, style = t.title, color = fg, maxLines = 1)
        }
    }
}

// endregion

// region Крок 3: Home → Завжди

@Composable
private fun HomeStep(actions: OnboardingActions) {
    val done = remember { FocusRequester() }
    LaunchedEffect(Unit) { done.requestInitialFocus() }
    SectionTitle("Як це зробити")
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        InstructionRow(1, "Натисніть кнопку Home на пульті.")
        InstructionRow(2, "У вікні оберіть TV-Shot.")
        InstructionRow(3, "Натисніть «Завжди», а не «Лише зараз».")
    }
    SystemDialogMock()
    WizardFooter(hints = HomeHints) {
        TvButton("Назад", actions.onBack)
        TvButton("Показати вікно", actions.onOpenHomePicker)
        TvButton("Готово", actions.onFinish, primary = true, focusRequester = done)
    }
}

@Composable
private fun InstructionRow(number: Int, text: String) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$number. $text" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(40.dp).background(c.strong, CircleShape), contentAlignment = Alignment.Center) {
            TvText(number.toString(), style = t.metric.copy(fontSize = 16.sp, lineHeight = 20.sp), color = c.onStrong)
        }
        TvText(text, style = t.body.copy(fontSize = 22.sp), maxLines = 2)
    }
}

/** Статична ілюстрація системного вікна вибору головного екрана; не фокусується. */
@Composable
private fun SystemDialogMock() {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.tileLarge)
    Column(
        modifier = Modifier
            .width(560.dp)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .clearAndSetSemantics {
                contentDescription = "Приклад системного вікна: оберіть TV-Shot і натисніть «Завжди»"
            }
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TvText("Завершити дію за допомогою", style = t.label, color = c.textMuted, uppercase = true, maxLines = 1)
        MockOption("TV-Shot", selected = true)
        MockOption("Стандартний екран", selected = false)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.End)) {
            MockButton("Лише зараз", primary = false)
            MockButton("Завжди", primary = true)
        }
    }
}

@Composable
private fun MockOption(name: String, selected: Boolean) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.chip)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.panel, shape)
            .border(2.dp, if (selected) c.strong else c.outline, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(32.dp).background(if (selected) c.strong else c.soft, CircleShape))
        TvText(name, style = t.title, maxLines = 1)
    }
}

@Composable
private fun MockButton(text: String, primary: Boolean) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Box(
        Modifier
            .height(46.dp)
            .background(if (primary) c.strong else c.surfaceMuted, RoundedCornerShape(Radii.chip))
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        TvText(text, style = t.body, color = if (primary) c.onStrong else c.text, maxLines = 1)
    }
}

// endregion

// region Спільне

@Composable
private fun SectionTitle(text: String) {
    TvText(text, style = TvShotTheme.typography.titleL, maxLines = 1)
}

private class KeyHintItem(val key: String, val label: String)

private val ThemeHints = listOf(KeyHintItem("◀ ▶", "вибрати"), KeyHintItem("OK", "обрати"))
private val CityHints = listOf(KeyHintItem("▲ ▼ ◀ ▶", "вибрати"), KeyHintItem("OK", "обрати"), KeyHintItem("BACK", "назад"))
private val HomeHints = listOf(KeyHintItem("HOME", "відкрити вибір"), KeyHintItem("BACK", "назад"))

/** Підказки кнопок ліворуч і кнопки кроку праворуч (макет: «◀ ▶ вибрати», «Далі»). */
@Composable
private fun WizardFooter(hints: List<KeyHintItem>, buttons: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            for (h in hints) KeyHint(h)
        }
        Row(
            Modifier.focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            content = buttons,
        )
    }
}

@Composable
private fun KeyHint(hint: KeyHintItem) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val meta = remember(t) { t.meta.copy(fontSize = 15.sp, lineHeight = 20.sp) }
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${hint.key}: ${hint.label}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .height(30.dp)
                .width(34.dp)
                .border(2.dp, c.outline, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            TvText(hint.key, style = meta.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
        TvText(hint.label, style = meta, color = c.textMuted, maxLines = 1)
    }
}

internal suspend fun FocusRequester.requestInitialFocus() {
    repeat(5) {
        if (runCatching { requestFocus() }.getOrDefault(false)) return
        kotlinx.coroutines.delay(50)
    }
}

// endregion

@Preview(name = "Onboarding 1 light", widthDp = 1920, heightDp = 1080)
@Composable
private fun OnboardingThemeLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { OnboardingScreen(fakeOnboardingState(OnboardingStep.Theme), OnboardingActions.Noop) }
}

@Preview(name = "Onboarding 1 dark moss", widthDp = 1920, heightDp = 1080)
@Composable
private fun OnboardingThemeDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) {
        OnboardingScreen(
            fakeOnboardingState(OnboardingStep.Theme).copy(theme = ThemeMode.Dark, accent = Accent.Moss),
            OnboardingActions.Noop,
        )
    }
}

@Preview(name = "Onboarding 2 light", widthDp = 1920, heightDp = 1080)
@Composable
private fun OnboardingCityLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { OnboardingScreen(fakeOnboardingState(OnboardingStep.City), OnboardingActions.Noop) }
}

@Preview(name = "Onboarding 3 dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun OnboardingHomeDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) {
        OnboardingScreen(
            fakeOnboardingState(OnboardingStep.Home).copy(theme = ThemeMode.Dark),
            OnboardingActions.Noop,
        )
    }
}
