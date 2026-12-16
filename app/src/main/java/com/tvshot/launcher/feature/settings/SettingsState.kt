package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.design.labelRes
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.system.DateFormatChoice
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.feature.idle.IdlePhotoInterval
import com.tvshot.launcher.feature.idle.IdlePhotoSource
import com.tvshot.launcher.core.system.IdleTimeout

/** Рядок «ключ — значення» картки «Про пристрій». */
@Immutable
data class SpecRow(val key: String, val value: String)

/** Права колонка: «Про пристрій» і мережевий ADB (лише читання, зміна через Intent). */
@Immutable
data class DeviceInfoUiState(
    val model: String,
    val specs: List<SpecRow>,
    val adbEnabled: Boolean,
    val adbHint: String,
)

/** Шапка екрана: годинник у куті. */
@Immutable
data class SettingsHeaderState(val clockText: String)

/** «Вигляд і анімації» (LN-7.5). */
@Immutable
data class AppearanceUiState(
    val header: SettingsHeaderState,
    val animation: AnimationMode,
    val accent: Accent,
    val theme: ThemeChoice,
    val tileSize: TileSize,
    val clock24: Boolean,
    val patterns: Boolean,
    val statusBar: Boolean,
    val device: DeviceInfoUiState,
    /** «Показувати підказки» (LN-4.3). */
    val showHints: Boolean = true,
    /** «Швидкий відгук процесора» (LN-14.6). */
    val fastCpu: Boolean = true,
    /** Чи можна керувати процесором (лише збірка `system`); інакше рядка немає. */
    val cpuTunable: Boolean = false,
    /** «Іконки застосунків» (LN-30). */
    val iconStyle: AppIconStyle = AppIconStyle.TvShot,
    /** «Монограми для решти застосунків» (LN-30). */
    val monograms: Boolean = false,
    /** «Сезонне оформлення» (LN-29). */
    val seasonal: Boolean = true,
)

/** «Годинник і заставка → Головний екран» (LN-7.6). */
@Immutable
data class ClockUiState(
    val header: SettingsHeaderState,
    val content: ClockContent,
    val hour24: Boolean,
    val seconds: Boolean,
    val dateFormat: DateFormatChoice,
    val weather: Boolean,
    /** Зразок для живого перегляду. */
    val sample: PreviewMoment,
    val sampleTemperature: String,
)

/** «Годинник і заставка → Заставка» (LN-12.4). */
@Immutable
data class IdleUiState(
    val header: SettingsHeaderState,
    val mode: IdleMode,
    val photoInterval: IdlePhotoInterval,
    /** «Вмикати через»: системний тайм-аут; `null` = ще не прочитано (LN-12.12). */
    val timeout: IdleTimeout?,
    /** `false` = немає дозволу писати системні налаштування: вибір відкриває систему. */
    val timeoutWritable: Boolean,
    val photoSource: IdlePhotoSource,
    /** «Хакі · 16 фото»: колекція поточного акценту (LN-12.5). */
    val collectionLabel: UiText,
    /** Назва вибраної папки з фото; `null` = не вибрано. */
    val folderLabel: UiText?,
    val clockContent: IdleClockContent,
    val seconds: Boolean,
    val weather: Boolean,
    val music: Boolean,
    /** «Тонувати»: фото підфарбовується в кольори теми. */
    val tint: Boolean,
    /** Легке розмиття фото (LN-12.11). */
    val blur: Boolean,
    /** Сила розмиття 1..5 (LN-12.14). */
    val blurStrength: Int,
    val sample: PreviewMoment,
    val sampleTemperature: String,
    /** Акцент теми: «Під акцент» малює відповідне фото. */
    val accent: Accent,
    /** «Моя заставка»: «12 файлів», «порожньо»; `null` = ще рахується (LN-12.17). */
    val ownFolderLabel: UiText? = null,
)

/** Дії спільні для всіх екранів налаштувань (шапка, сайдбар, блок Android). */
@Immutable
class SettingsNavActions(
    val onBack: () -> Unit,
    val onSelectSection: (sectionId: String) -> Unit,
    val onAndroidItem: (AndroidSettingItem) -> Unit,
    val onAllAndroid: () -> Unit,
)

@Immutable
class SettingsActions(
    val nav: SettingsNavActions,
    val onAnimation: (AnimationMode) -> Unit,
    val onAccent: (Accent) -> Unit,
    val onTheme: (ThemeChoice) -> Unit,
    val onTileSize: (TileSize) -> Unit,
    val onClock24: (Boolean) -> Unit,
    val onPatterns: (Boolean) -> Unit,
    val onStatusBar: (Boolean) -> Unit,
    /** Перехід у параметри розробника (ADB лише читається). */
    val onAdb: () -> Unit,
    /** Повторно показати майстер першого запуску (LN-20.2). */
    val onOnboarding: () -> Unit = {},
    val onShowHints: (Boolean) -> Unit = {},
    val onFastCpu: (Boolean) -> Unit = {},
    val onIconStyle: (AppIconStyle) -> Unit = {},
    val onMonograms: (Boolean) -> Unit = {},
    val onSeasonal: (Boolean) -> Unit = {},
)

@Immutable
class ClockSettingsActions(
    val nav: SettingsNavActions,
    /** Перехід на вкладку «Заставка». */
    val onOpenIdleTab: () -> Unit,
    val onContent: (ClockContent) -> Unit,
    val onHour24: (Boolean) -> Unit,
    val onSeconds: (Boolean) -> Unit,
    val onDateFormat: (DateFormatChoice) -> Unit,
    val onWeather: (Boolean) -> Unit,
    /** Відкриває екран вибору міста погоди (LN-6.2). */
    val onOpenWeather: () -> Unit = {},
)

@Immutable
class IdleSettingsActions(
    val nav: SettingsNavActions,
    /** Перехід на вкладку «Головний екран». */
    val onOpenHomeTab: () -> Unit,
    val onMode: (IdleMode) -> Unit,
    val onInterval: (IdlePhotoInterval) -> Unit,
    val onPhotoSource: (IdlePhotoSource) -> Unit,
    val onTimeout: (IdleTimeout) -> Unit,
    /** Відкриває сторінку «Колекція» (LN-12.15). */
    val onOpenCollection: () -> Unit,
    /** Відкриває вибір папки з фото. */
    val onPickFolder: () -> Unit,
    val onClockContent: (IdleClockContent) -> Unit,
    val onSeconds: (Boolean) -> Unit,
    val onWeather: (Boolean) -> Unit,
    val onMusic: (Boolean) -> Unit,
    val onTint: (Boolean) -> Unit,
    val onBlur: (Boolean) -> Unit,
    val onBlurStrength: (Int) -> Unit,
    /** Системний вибір заставки (LN-12.3). */
    val onSystemScreensaver: () -> Unit,
    /** Системний тайм-аут екрана: через скільки вмикається заставка (LN-12.3). */
    val onDisplayTimeout: () -> Unit,
    /** Перечитати «Мою заставку»: скільки в папці файлів (LN-12.17). */
    val onRefreshOwn: () -> Unit = {},
)

// Зразки для превʼю й демо: статичні дані з макета.

private val sampleMoment = PreviewMoment(hour = 9, minute = 52, second = 0, dayOfWeek = 4, day = 3, month = 12)

fun fakeDeviceInfo() = DeviceInfoUiState(
    model = "MXQ Pro",
    specs = listOf(
        SpecRow("Процесор", "S905X · 4×A53"),
        SpecRow("Частота", "1,5 ГГц"),
        SpecRow("Памʼять", "1 ГБ (818 МБ)"),
        SpecRow("Сховище", "8 ГБ NAND"),
        SpecRow("Android", "6.0.1 · 32-біт"),
        SpecRow("Патч безпеки", "2016-08-01"),
        SpecRow("Wi-Fi", "SSV6051 · 2,4 ГГц"),
    ),
    adbEnabled = true,
    adbHint = "порт 5555 · вимкни після налагодження",
)

fun fakeSettingsState() = AppearanceUiState(
    header = SettingsHeaderState("09:52"),
    animation = AnimationMode.Light,
    accent = Accent.Olive,
    theme = ThemeChoice.Light,
    tileSize = TileSize.Regular,
    clock24 = true,
    patterns = true,
    statusBar = true,
    device = fakeDeviceInfo(),
)

fun fakeClockState() = ClockUiState(
    header = SettingsHeaderState("09:52"),
    content = ClockContent.TimeAndDate,
    hour24 = true,
    seconds = false,
    dateFormat = DateFormatChoice.Long,
    weather = true,
    sample = sampleMoment,
    sampleTemperature = "+2 °C",
)

fun fakeIdleState() = IdleUiState(
    header = SettingsHeaderState("09:52"),
    mode = IdleMode.PhotoClock,
    photoInterval = IdlePhotoInterval.Minute1,
    timeout = IdleTimeout.Minutes15,
    timeoutWritable = true,
    photoSource = IdlePhotoSource.Accent,
    collectionLabel = UiText.plural(R.plurals.settings_idle_collection_label_count, 21, UiText.res(Accent.Olive.labelRes()), 21),
    folderLabel = UiText.Raw("Карпати"),
    clockContent = IdleClockContent.TimeAndDate,
    seconds = false,
    weather = true,
    music = true,
    tint = true,
    blur = true,
    blurStrength = 2,
    sample = sampleMoment,
    sampleTemperature = "+2 °C",
    accent = Accent.Olive,
)
