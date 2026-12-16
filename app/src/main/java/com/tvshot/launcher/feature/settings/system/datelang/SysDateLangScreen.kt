package com.tvshot.launcher.feature.settings.system.datelang

import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.tryFocus
import com.tvshot.launcher.core.i18n.rememberDateNames
import com.tvshot.launcher.core.system.ClockFormat
import com.tvshot.launcher.core.system.DateLangControl
import com.tvshot.launcher.core.system.DateLangLogic
import com.tvshot.launcher.core.system.DateTimeParts
import com.tvshot.launcher.core.system.DateFormatChoice
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.PreviewCard
import com.tvshot.launcher.feature.settings.SegmentedSettingRow
import com.tvshot.launcher.feature.settings.SelectableRow
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.StepperRow
import com.tvshot.launcher.feature.settings.system.SysLinkValueRow
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.SystemSignatureChip
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

private const val LOCALE_ACTION = "android.settings.LOCALE_SETTINGS"
private const val INPUT_ACTION = "android.settings.INPUT_METHOD_SETTINGS"
private const val AUTO_TIME_ZONE = "auto_time_zone"

private enum class Dialog { None, Zone, Manual }

/**
 * «Дата і мова» (LN-23.8, макет SysDateLang). Значення показуємо завжди. Змінюємо напряму лише з
 * дозволом: мова (`CHANGE_CONFIGURATION`), пояс (`SET_TIME_ZONE`), час з мережі
 * (`WRITE_SECURE_SETTINGS`), ручний час (`SET_TIME`); без дозволу рядок має чип «системний підпис»
 * і веде в TvSettings. Розкладки клавіатури лише посилання: їх вмикає системний екран.
 */
@Composable
internal fun SysDateLangScreen(
    nav: SettingsNavActions,
    clockText: String,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val control = remember(context) { DateLangControl(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var dialog by remember { mutableStateOf(Dialog.None) }
    var failed by remember { mutableStateOf<UiText?>(null) }
    val zoneRow = remember { FocusRequester() }
    val manualRow = remember { FocusRequester() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Годинник попереднього перегляду тікає раз на хвилину й лише поки екран видимий.
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = LocalDateTime.now()
                refresh++
                delay((60 - now.second) * 1000L)
            }
        }
    }
    // Після закриття діалогу фокус повертається на рядок, що його відкрив.
    var opener by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(dialog) {
        if (dialog == Dialog.None) opener?.let { r -> repeat(3) { if (r.tryFocus()) return@LaunchedEffect; delay(50) } }
    }

    val locale = LocalLocale.current.platformLocale
    val dateNames = rememberDateNames()
    val language = DateLangLogic.languageOf(locale.language)
    val autoTime = refresh.let { control.autoTime }
    val zoneId = refresh.let { control.timeZoneId }
    val autoZone = refresh.let { Settings.Global.getInt(context.contentResolver, AUTO_TIME_ZONE, 0) == 1 }
    val keyboards = remember(context) { enabledKeyboards(context) }
    fun open(action: String) = openAndroidSetting(action)

    Box(Modifier.fillMaxSize()) {
        SysPageScaffold(
            androidId = AndroidSettingsLinks.DATE_LANG,
            clockText = clockText,
            nav = nav,
            aside = {
                PreviewCard {
                    TvText(ClockFormat.time(now, hour24 = true, seconds = false), style = TvShotTheme.typography.clock)
                    TvText(
                        dateNames.capitalize("${ClockFormat.date(now.toLocalDate(), DateFormatChoice.Long, dateNames)} ${now.year}"),
                        style = TvShotTheme.typography.bodyM,
                        color = TvShotTheme.colors.textMuted,
                    )
                    TvText(DateLangLogic.numberDateSample(language, now), style = TvShotTheme.typography.meta)
                }
                HintCard(
                    title = stringResource(R.string.system_datelang_layout_title),
                    paragraphs = listOf(stringResource(R.string.system_datelang_layout_body)),
                )
            },
        ) { first ->
            // Мова: сегменти, якщо дозвіл є й мова одна з двох; інакше значення й перехід.
            if (control.canSetLocale && language != null) {
                SegmentedSettingRow(
                    title = stringResource(R.string.system_datelang_language_title),
                    subtitle = stringResource(R.string.system_datelang_language_hint),
                    options = DateLangLogic.Language.entries.map { it.label },
                    selectedIndex = language.ordinal,
                    onSelect = { i ->
                        val picked = DateLangLogic.Language.entries[i]
                        if (picked != language) {
                            failed = if (control.setLocale(picked.locale)) null else UiText.res(R.string.system_datelang_error_language)
                            refresh++
                        }
                    },
                    focusRequester = first,
                )
            } else {
                SysLinkValueRow(
                    title = stringResource(R.string.system_datelang_language_title),
                    subtitle = stringResource(R.string.system_datelang_language_android_hint),
                    value = language?.label ?: locale.getDisplayLanguage(locale).replaceFirstChar { it.uppercase() },
                    needsSignature = !control.canSetLocale,
                    onClick = { open(LOCALE_ACTION) },
                    focusRequester = first,
                )
            }
            SysLinkValueRow(
                title = stringResource(R.string.system_datelang_zone_title),
                subtitle = if (autoZone) stringResource(R.string.system_datelang_zone_auto_hint) else null,
                value = DateLangLogic.zoneLabel(zoneId, System.currentTimeMillis()),
                needsSignature = !control.canSetTimeZone,
                chevron = control.canSetTimeZone,
                onClick = {
                    if (control.canSetTimeZone) { opener = zoneRow; dialog = Dialog.Zone } else open(AndroidSettingsLinks.find(AndroidSettingsLinks.DATE_LANG).action)
                },
                focusRequester = zoneRow,
            )
            if (control.canSetAutoTime) {
                SettingToggleRow(
                    title = stringResource(R.string.system_datelang_auto_time_title),
                    subtitle = stringResource(R.string.system_datelang_auto_time_hint),
                    checked = autoTime,
                    onCheckedChange = { control.setAutoTime(it); refresh++ },
                )
            } else {
                SysLinkValueRow(
                    title = stringResource(R.string.system_datelang_auto_time_title),
                    subtitle = stringResource(R.string.system_datelang_auto_time_hint),
                    value = stringResource(if (autoTime) R.string.system_datelang_on else R.string.system_datelang_off),
                    needsSignature = true,
                    onClick = { open(AndroidSettingsLinks.find(AndroidSettingsLinks.DATE_LANG).action) },
                )
            }
            SysLinkValueRow(
                title = stringResource(R.string.system_datelang_manual_title),
                subtitle = if (autoTime) stringResource(R.string.system_datelang_manual_hint) else null,
                value = DateLangLogic.manualLabel(now, dateNames),
                needsSignature = !control.canSetTime,
                chevron = control.canSetTime,
                onClick = {
                    when {
                        !control.canSetTime -> open(AndroidSettingsLinks.find(AndroidSettingsLinks.DATE_LANG).action)
                        autoTime -> Unit
                        else -> { opener = manualRow; dialog = Dialog.Manual }
                    }
                },
                focusRequester = manualRow,
            )
            SysLinkValueRow(
                title = stringResource(R.string.system_datelang_keyboards_title),
                subtitle = keyboards.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                value = "",
                needsSignature = false,
                onClick = { open(INPUT_ACTION) },
            )
            failed?.let { TvText(it.asString(), style = TvShotTheme.typography.meta, color = TvShotTheme.colors.error) }
        }

        when (dialog) {
            Dialog.Zone -> ZoneDialog(
                currentId = zoneId,
                onPick = { id ->
                    // Поки пояс визначає мережа, ручний вибір одразу перезапишеться: вимикаємо автовизначення.
                    if (autoZone && control.canSetAutoTime) {
                        runCatching { Settings.Global.putInt(context.contentResolver, AUTO_TIME_ZONE, 0) }
                    }
                    failed = if (control.setTimeZone(id)) null else UiText.res(R.string.system_datelang_error_zone)
                    refresh++
                    dialog = Dialog.None
                },
                onDismiss = { dialog = Dialog.None },
            )
            Dialog.Manual -> ManualDialog(
                start = DateTimeParts.of(LocalDateTime.now()),
                onSave = { parts ->
                    val ok = control.setTime(parts.toEpochMillis(ZoneId.of(control.timeZoneId)))
                    failed = if (ok) null else UiText.res(R.string.system_datelang_error_time)
                    now = LocalDateTime.now()
                    refresh++
                    dialog = Dialog.None
                },
                onDismiss = { dialog = Dialog.None },
            )
            Dialog.None -> Unit
        }
    }
}

@Composable
private fun ZoneDialog(currentId: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    BackHandler(onBack = onDismiss)
    val nowMillis = remember { System.currentTimeMillis() }
    val zones = DateLangLogic.zones
    DialogPanel {
        TvText(stringResource(R.string.system_datelang_zone_title), style = TvShotTheme.typography.headline)
        Box(
            Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
        ) {
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                zones.forEachIndexed { i, z ->
                    val selected = z.id == currentId || (z.id == "Europe/Kiev" && currentId == "Europe/Kyiv")
                    SelectableRow(
                        onClick = { onPick(z.id) },
                        contentDescription = if (selected) stringResource(R.string.system_datelang_zone_selected, z.city) else z.city,
                        minHeight = 64,
                        focusRequester = if (selected || (i == 0 && zones.none { it.id == currentId })) first else null,
                    ) { _ ->
                        TvText(z.city, style = TvShotTheme.typography.title)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TvText(
                                DateLangLogic.gmtLabel(TimeZone.getTimeZone(z.id).getOffset(nowMillis)),
                                style = TvShotTheme.typography.meta,
                                color = c.textMuted,
                            )
                            if (selected) TvIcon(TvIcons.Check, c.text, size = 22.dp)
                        }
                    }
                }
            }
        }
        TvText(stringResource(R.string.system_datelang_zone_back), style = TvShotTheme.typography.meta, color = c.textMuted)
    }
}

@Composable
private fun ManualDialog(start: DateTimeParts, onSave: (DateTimeParts) -> Unit, onDismiss: () -> Unit) {
    val c = TvShotTheme.colors
    var parts by remember { mutableStateOf(start) }
    val save = remember { FocusRequester() }
    RequestInitialFocus(save)
    BackHandler(onBack = onDismiss)
    fun shift(next: DateTimeParts) { if (DateLangLogic.yearInRange(next)) parts = next }
    DialogPanel {
        TvText(stringResource(R.string.system_datelang_manual_title), style = TvShotTheme.typography.headline)
        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StepperRow(stringResource(R.string.system_datelang_year), "${parts.year}", { shift(parts.addYears(-1)) }, { shift(parts.addYears(1)) })
            StepperRow(stringResource(R.string.system_datelang_month), "%02d".format(parts.month), { shift(parts.addMonths(-1)) }, { shift(parts.addMonths(1)) })
            StepperRow(stringResource(R.string.system_datelang_day), "%02d".format(parts.day), { shift(parts.addDays(-1)) }, { shift(parts.addDays(1)) })
            StepperRow(stringResource(R.string.system_datelang_hours), "%02d".format(parts.hour), { shift(parts.copy(hour = (parts.hour + 23) % 24)) }, { shift(parts.copy(hour = (parts.hour + 1) % 24)) })
            StepperRow(stringResource(R.string.system_datelang_minutes), "%02d".format(parts.minute), { shift(parts.copy(minute = (parts.minute + 59) % 60)) }, { shift(parts.copy(minute = (parts.minute + 1) % 60)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TvButton(stringResource(R.string.system_datelang_save), onClick = { onSave(parts) }, primary = true, leadingIcon = TvIcons.Check, focusRequester = save)
            TvButton(stringResource(R.string.system_datelang_cancel), onClick = onDismiss)
        }
        TvText(stringResource(R.string.system_datelang_manual_back), style = TvShotTheme.typography.meta, color = c.textMuted)
    }
}

/** Назви вмикнених способів введення (розкладок) для підпису рядка. */
private fun enabledKeyboards(context: Context): List<String> = runCatching {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.enabledInputMethodList.map { it.loadLabel(context.packageManager).toString() }.distinct()
}.getOrDefault(emptyList())
