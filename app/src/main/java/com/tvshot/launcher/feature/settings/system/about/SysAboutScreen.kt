package com.tvshot.launcher.feature.settings.system.about

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.BuildConfig
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.tryFocus
import com.tvshot.launcher.core.system.DeviceFacts
import com.tvshot.launcher.core.system.DeviceInfoFormat
import com.tvshot.launcher.core.system.FactoryReset
import com.tvshot.launcher.core.system.PowerAction
import com.tvshot.launcher.core.system.PowerLogic
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.FocusWithinRow
import com.tvshot.launcher.feature.settings.RowTitle
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.SysInfoCard
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.SystemSignatureChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.tvshot.launcher.core.i18n.asString

private const val DEVICE_NAME_KEY = "device_name"
private const val DEVICE_NAME_ACTION = "android.settings.DEVICE_NAME"

private enum class Step { None, Rename, Reboot, ResetLauncher, FactoryConfirm, FactoryPin }

/**
 * «Про пристрій» (LN-23.10, макети SysAbout, DlgReset). Назва в мережі пишеться в
 * `Settings.Global.device_name` лише з `WRITE_SECURE_SETTINGS`, інакше рядок веде в TvSettings.
 * Перезавантаження: `PowerControl` (дозвіл `REBOOT`) із підтвердженням. «Скинути налаштування
 * лаунчера» — наше скидання з підтвердженням. Заводське скидання: підтвердження, потім PIN (якщо
 * його задано); далі `MASTER_CLEAR` напряму (з дозволом) або системний екран скидання.
 */
@Composable
internal fun SysAboutScreen(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val power = graph.powerControl
    val rebootFailed = PowerLogic.note(com.tvshot.launcher.core.system.PowerBlock.Failed).asString()
    val factory = remember(context) { FactoryReset(context) }
    val canWriteSecure = remember(context) {
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    var step by remember { mutableStateOf(Step.None) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var facts by remember { mutableStateOf<DeviceFacts?>(null) }
    val pinSet by graph.pinStore.isSet.collectAsStateWithLifecycle(initialValue = false)
    val nameRow = remember { FocusRequester() }
    val rebootRow = remember { FocusRequester() }
    val launcherRow = remember { FocusRequester() }
    val factoryRow = remember { FocusRequester() }
    var opener by remember { mutableStateOf<FocusRequester?>(null) }

    LaunchedEffect(graph) { facts = withContext(Dispatchers.IO) { graph.deviceInfoReader.read() } }
    LaunchedEffect(step) {
        if (step == Step.None) opener?.let { r -> repeat(3) { if (r.tryFocus()) return@LaunchedEffect; delay(50) } }
    }

    val deviceName = refresh.let { Settings.Global.getString(context.contentResolver, DEVICE_NAME_KEY) }
        ?.takeIf { it.isNotBlank() } ?: Build.MODEL
    val rebootBlock = remember(power) { power.availability(PowerAction.Restart) }
    fun ask(next: Step, row: FocusRequester) { opener = row; error = null; step = next }

    Box(Modifier.fillMaxSize()) {
        SysPageScaffold(
            androidId = AndroidSettingsLinks.ABOUT,
            clockText = clockText,
            nav = nav,
            aside = {
                SysInfoCard(
                    label = Build.MODEL,
                    lines = buildList {
                        facts?.let { addAll(DeviceInfoFormat.rows(it).map { (k, v) -> k.asString() to v.asString() }) }
                        add("TV-Shot" to BuildConfig.VERSION_NAME)
                    },
                )
                SysInfoCard(
                    label = "Прошивка",
                    lines = buildList {
                        AboutLogic.buildDate(Build.TIME)?.let { add("Збірка від" to it) }
                        add("Версія" to Build.DISPLAY)
                        add("Від виробника" to "оновлень немає")
                    },
                )
            },
        ) { first ->
            ActionRow(
                title = "Назва в мережі",
                subtitle = "так приставку бачать телефони й ПК",
                modifier = Modifier,
                requester = nameRow,
                firstRequester = first,
                onClick = {
                    if (canWriteSecure) ask(Step.Rename, nameRow)
                    else openAndroidSetting(DEVICE_NAME_ACTION)
                },
                trailing = {
                    if (!canWriteSecure) SystemSignatureChip()
                    TvText(deviceName, style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted, maxLines = 1)
                    TvIcon(if (canWriteSecure) TvIcons.Chevron else TvIcons.ArrowUpRight, TvShotTheme.colors.textMuted, size = 24.dp)
                },
            )
            if (rebootBlock == null) {
                ActionButtonRow("Перезавантажити", "займає близько хвилини", "Перезавантажити", rebootRow) {
                    ask(Step.Reboot, rebootRow)
                }
            } else {
                ActionRow(
                    title = "Перезавантажити",
                    subtitle = PowerLogic.note(rebootBlock).asString(),
                    requester = rebootRow,
                    onClick = {},
                    trailing = { SystemSignatureChip() },
                )
            }
            ActionButtonRow("Скинути налаштування лаунчера", "застосунки й файли лишаються", "Скинути", launcherRow) {
                ask(Step.ResetLauncher, launcherRow)
            }
            ActionButtonRow(
                title = "Скинути до заводських",
                subtitle = if (pinSet) "видаляє все · потрібен PIN" else "видаляє все",
                button = if (AboutLogic.resetRoute(factory.canPerform) == AboutLogic.ResetRoute.Direct) "Скинути все" else "Далі",
                requester = factoryRow,
            ) { ask(Step.FactoryConfirm, factoryRow) }
            notice?.let { TvText(it, style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted, modifier = Modifier.padding(start = 4.dp)) }
        }

        when (step) {
            Step.None -> Unit
            Step.Rename -> DeviceNameDialog(
                initial = deviceName,
                onSave = { name ->
                    val ok = runCatching { Settings.Global.putString(context.contentResolver, DEVICE_NAME_KEY, name) }.getOrDefault(false)
                    notice = if (ok) null else "Не вдалося змінити назву: система відмовила"
                    refresh++
                    step = Step.None
                },
                onDismiss = { step = Step.None },
            )
            Step.Reboot -> AboutConfirmDialog(
                title = "Перезавантажити приставку?",
                text = "Усе закриється, увімкнення триває близько хвилини.",
                confirmLabel = "Перезавантажити",
                error = error,
                onConfirm = { if (!power.reboot()) error = rebootFailed },
                onDismiss = { step = Step.None },
            )
            Step.ResetLauncher -> AboutConfirmDialog(
                title = "Скинути налаштування лаунчера?",
                text = "Повернуться типові вигляд, закріплені та приховані застосунки, місто погоди й автозапуск. Застосунки й файли лишаються, PIN теж.",
                confirmLabel = "Скинути",
                onConfirm = {
                    graph.resetLauncher()
                    notice = "Налаштування лаунчера скинуто"
                    step = Step.None
                },
                onDismiss = { step = Step.None },
            )
            Step.FactoryConfirm -> AboutConfirmDialog(
                title = "Скинути до заводських?",
                text = if (AboutLogic.resetRoute(factory.canPerform) == AboutLogic.ResetRoute.Direct) {
                    "Флешку це не зачепить."
                } else {
                    "Флешку це не зачепить. Далі відкриється системний екран скидання: там потрібне ще одне підтвердження."
                },
                details = listOf("усі застосунки й акаунти", "налаштування Android і TV-Shot", "файли в памʼяті приставки"),
                confirmLabel = if (pinSet) "Далі: PIN" else "Скинути все",
                onConfirm = { if (pinSet) step = Step.FactoryPin else { step = Step.None; runFactoryReset(factory, openAndroidSetting) { notice = it } } },
                onDismiss = { step = Step.None },
            )
            Step.FactoryPin -> PinConfirmDialog(
                pinStore = graph.pinStore,
                title = "Скинути до заводських?",
                onVerified = { step = Step.None; runFactoryReset(factory, openAndroidSetting) { notice = it } },
                onDismiss = { step = Step.None },
            )
        }
    }
}

/** Виконує скидання після підтвердження й PIN: напряму або відкриває системний екран. */
private fun runFactoryReset(factory: FactoryReset, open: (String) -> Unit, onNotice: (String) -> Unit) {
    when (AboutLogic.resetRoute(factory.canPerform)) {
        AboutLogic.ResetRoute.Direct ->
            if (!factory.perform()) onNotice("Не вдалося почати скидання: система відмовила")
        AboutLogic.ResetRoute.ViaAndroidSettings -> open(FactoryReset.PRIVACY_ACTION)
    }
}

/** Рядок-кнопка з довільним правим краєм (значення, чип підпису). */
@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    requester: FocusRequester,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    firstRequester: FocusRequester? = null,
) {
    SettingRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
        focusRequester = firstRequester ?: requester,
        trailing = { _ ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { trailing() }
        },
    )
}

/** Макет: підпис ліворуч, кнопка-пілюля праворуч у рамці рядка. */
@Composable
private fun ActionButtonRow(
    title: String,
    subtitle: String,
    button: String,
    requester: FocusRequester,
    onClick: () -> Unit,
) {
    FocusWithinRow {
        RowTitle(title, subtitle, Modifier.padding(end = TvShotTheme.spacing.l))
        TvButton(
            text = button,
            onClick = onClick,
            contentDescription = "$title: $button",
            focusRequester = requester,
        )
    }
}
