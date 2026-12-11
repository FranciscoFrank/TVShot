package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.image.rememberAppImage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingValueRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.ToggleSwitch
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Застосунок у списку «під PIN» (LN-15.1). [initials] — підпис замість іконки, як на макеті. */
@Immutable
data class AppLockItem(
    val id: String,
    val name: String,
    val initials: String,
    val locked: Boolean,
    /** Для іконки через [AppImageLoader]; `null` у демо: тоді показано [initials]. */
    val entry: AppEntry? = null,
)

/** «Батьківський контроль» (LN-15): перемикач, список застосунків, розклад. */
@Immutable
data class ParentalUiState(
    val header: SettingsHeaderState,
    val enabled: Boolean,
    val apps: List<AppLockItem>,
    val schedule: AccessSchedule,
    /** Розклад вимкнено: заблоковані застосунки завжди питають PIN. */
    val scheduleEnabled: Boolean = true,
    /** Поточний режим лаунчера (рядок перемикання з PIN, LN-3.4). */
    val mode: UiMode = UiMode.Simple,
)

@Immutable
class ParentalActions(
    val nav: SettingsNavActions,
    val onEnabled: (Boolean) -> Unit,
    val onChangePin: () -> Unit,
    /** Перемикає режим: у «Розширений» через PIN, назад без нього. */
    val onMode: () -> Unit = {},
    val onToggleApp: (id: String) -> Unit,
    val onScheduleEnabled: (Boolean) -> Unit = {},
    val onToggleDay: (Weekday) -> Unit,
    /** Зсув початку в кроках по 30 хв. */
    val onShiftStart: (steps: Int) -> Unit,
    val onShiftEnd: (steps: Int) -> Unit,
)

private val weekdays = Weekday.entries

@Composable
fun ParentalSettingsScreen(
    state: ParentalUiState,
    actions: ParentalActions,
    modifier: Modifier = Modifier,
    loader: AppImageLoader? = null,
) {
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.PARENTAL,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            HintCard(
                title = "Це зручність, а не замок",
                paragraphs = listOf(
                    "PIN зупиняє випадкові запуски з головного екрана лаунчера.",
                    "Це не захист від обходу: застосунок можна відкрити через системні налаштування " +
                        "Android, інший лаунчер чи ADB.",
                    "Розклад один для всіх застосунків під PIN. Поза розкладом запуск закритий, " +
                        "але PIN його відкриває.",
                ),
            )
        },
    ) { first ->
        SectionList(Modifier.weight(1f)) {
            item(key = "mode") {
                SettingValueRow(
                    "Режим лаунчера",
                    if (state.mode == UiMode.Advanced) "Розширений" else "Простий",
                    actions.onMode,
                    focusRequester = first,
                )
            }
            if (state.mode == UiMode.Advanced) item(key = "enabled") {
                SettingRow(
                    title = "Батьківський контроль",
                    subtitle = if (state.enabled) "увімкнено" else "вимкнено",
                    onClick = { actions.onEnabled(!state.enabled) },
                    modifier = Modifier.semantics { stateDescription = if (state.enabled) "Увімкнено" else "Вимкнено" },
                    role = Role.Switch,
                    trailing = { _ -> ToggleSwitch(state.enabled) },
                )
            }
            if (state.mode != UiMode.Advanced) {
                item(key = "simple-note") {
                    TvText(
                        (if (state.enabled) "Батьківський контроль увімкнено. " else "Батьківський контроль вимкнено. ") +
                            "Налаштування змінюються в «Розширеному» режимі.",
                        style = TvShotTheme.typography.bodyM,
                        color = TvShotTheme.colors.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = TvShotTheme.spacing.m),
                    )
                }
            } else if (state.enabled) {
                item(key = "pin") {
                    SettingValueRow("PIN-код", "змінити", actions.onChangePin)
                }
                item(key = "apps-label") { SettingsSectionLabel("Застосунки під PIN") }
                items(state.apps, key = { it.id }) { app ->
                    AppLockRow(app, loader) { actions.onToggleApp(app.id) }
                }
                item(key = "time-label") { SettingsSectionLabel("Розклад") }
                item(key = "schedule") {
                    SettingRow(
                        title = "Дозволений час",
                        subtitle = if (state.scheduleEnabled) "поза ним потрібен PIN" else "вимкнено: завжди PIN",
                        onClick = { actions.onScheduleEnabled(!state.scheduleEnabled) },
                        modifier = Modifier.semantics {
                            stateDescription = if (state.scheduleEnabled) "Увімкнено" else "Вимкнено"
                        },
                        role = Role.Switch,
                        trailing = { _ -> ToggleSwitch(state.scheduleEnabled) },
                    )
                }
                if (state.scheduleEnabled) {
                    item(key = "days") {
                        DaysRow(state.schedule, actions.onToggleDay)
                    }
                    item(key = "start") {
                        StepperRow(
                            "Починається",
                            AccessSchedule.formatMinutes(state.schedule.startMinutes),
                            onMinus = { actions.onShiftStart(-1) },
                            onPlus = { actions.onShiftStart(1) },
                        )
                    }
                    item(key = "end") {
                        StepperRow(
                            "Закінчується",
                            AccessSchedule.formatMinutes(state.schedule.endMinutes),
                            onMinus = { actions.onShiftEnd(-1) },
                            onPlus = { actions.onShiftEnd(1) },
                        )
                    }
                    if (state.schedule.crossesMidnight) {
                        item(key = "midnight") {
                            TvText(
                                "Вікно переходить через північ: дні вказують початок.",
                                style = TvShotTheme.typography.metaS,
                                color = TvShotTheme.colors.textMuted,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockRow(app: AppLockItem, loader: AppImageLoader?, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val state = if (app.locked) "під PIN" else "вільно"
    SelectableRow(
        onClick = onClick,
        contentDescription = "${app.name}: $state",
        modifier = Modifier.semantics { stateDescription = state },
        role = Role.Switch,
    ) { _ ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
            Box(
                Modifier.size(44.dp).background(c.surfaceMuted, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val entry = app.entry
                if (loader != null && entry != null) {
                    val side = 33.dp
                    val px = with(LocalDensity.current) { side.roundToPx() }
                    val icon = remember(entry) { entry.copy(hasBanner = false) }
                    val image by rememberAppImage(loader, icon, px, px)
                    image?.let {
                        val bitmap = remember(it.bitmap) { it.bitmap.asImageBitmap() }
                        Image(bitmap, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(side))
                    }
                } else {
                    TvText(app.initials, style = t.metaS.copy(fontWeight = FontWeight.SemiBold))
                }
            }
            TvText(app.name, style = t.titleM, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            val tint = if (app.locked) c.text else c.textMuted
            TvIcon(if (app.locked) TvIcons.Lock else SectionIcons.LockOpen, tint, size = 18.dp)
            TvText(state, style = t.metaS, color = tint)
        }
    }
}

@Composable
private fun DaysRow(schedule: AccessSchedule, onToggle: (Weekday) -> Unit) {
    FocusWithinRow(minHeight = 80.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s)) {
            for (day in weekdays) {
                DayChip(day, schedule.hasDay(day)) { onToggle(day) }
            }
        }
        TvText(schedule.daysLabel(), style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted)
    }
}

@Composable
private fun DayChip(day: Weekday, selected: Boolean, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "${day.short}${if (selected) ", дозволено" else ", заборонено"}",
        modifier = Modifier.size(52.dp, 44.dp),
        radius = Radii.chip,
        scale = 1f,
        restColor = if (selected) c.strong else c.surfaceMuted,
        restBorder = null,
        focusedColor = if (selected) c.strong else c.surface,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        role = Role.Checkbox,
        contentAlignment = Alignment.Center,
    ) { _ ->
        TvText(
            day.short,
            style = TvShotTheme.typography.bodyS,
            color = if (selected) c.onStrong else c.text,
            maxLines = 1,
        )
    }
}

fun fakeParentalState() = ParentalUiState(
    header = SettingsHeaderState("09:52"),
    enabled = true,
    apps = listOf(
        AppLockItem("netflix", "Netflix", "Nf", true),
        AppLockItem("youtube", "YouTube", "Yt", true),
        AppLockItem("sweet", "sweet.tv", "Sw", false),
        AppLockItem("chrome", "Chrome", "Ch", true),
        AppLockItem("airscreen", "AirScreen", "As", false),
    ),
    schedule = AccessSchedule.Default,
)

@Composable
internal fun ParentalSettingsDemo(
    nav: SettingsNavActions = demoNav(),
    mode: UiMode = UiMode.Simple,
    onMode: () -> Unit = {},
    onChangePin: () -> Unit = {},
) {
    var s by remember { mutableStateOf(fakeParentalState()) }
    val shown = s.copy(mode = mode)
    val actions = remember {
        ParentalActions(
            nav = nav,
            onEnabled = { s = s.copy(enabled = it) },
            onChangePin = onChangePin,
            onMode = onMode,
            onToggleApp = { id ->
                s = s.copy(apps = s.apps.map { if (it.id == id) it.copy(locked = !it.locked) else it })
            },
            onToggleDay = { s = s.copy(schedule = s.schedule.toggleDay(it)) },
            onShiftStart = { s = s.copy(schedule = s.schedule.shiftStart(it)) },
            onShiftEnd = { s = s.copy(schedule = s.schedule.shiftEnd(it)) },
        )
    }
    ParentalSettingsScreen(shown, actions)
}

@Preview(name = "Parental light", widthDp = 1920, heightDp = 1080)
@Composable
private fun ParentalLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { ParentalSettingsDemo() }
}

@Preview(name = "Parental dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun ParentalDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { ParentalSettingsDemo() }
}
