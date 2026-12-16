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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.BuildConfig
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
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
    var notice by remember { mutableStateOf<UiText?>(null) }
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
                    label = stringResource(R.string.system_about_firmware_label),
                    lines = buildList {
                        AboutLogic.buildDate(Build.TIME)?.let { add(stringResource(R.string.system_about_build_date) to it) }
                        add(stringResource(R.string.system_about_version) to Build.DISPLAY)
                        add(stringResource(R.string.system_about_vendor) to stringResource(R.string.system_about_vendor_no_updates))
                    },
                )
            },
        ) { first ->
            ActionRow(
                title = stringResource(R.string.system_about_name_title),
                subtitle = stringResource(R.string.system_about_name_hint),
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
                ActionButtonRow(
                    stringResource(R.string.system_about_reboot_title),
                    stringResource(R.string.system_about_reboot_hint),
                    stringResource(R.string.system_about_reboot_title),
                    rebootRow,
                ) {
                    ask(Step.Reboot, rebootRow)
                }
            } else {
                ActionRow(
                    title = stringResource(R.string.system_about_reboot_title),
                    subtitle = PowerLogic.note(rebootBlock).asString(),
                    requester = rebootRow,
                    onClick = {},
                    trailing = { SystemSignatureChip() },
                )
            }
            ActionButtonRow(
                stringResource(R.string.system_about_reset_launcher_title),
                stringResource(R.string.system_about_reset_launcher_hint),
                stringResource(R.string.system_about_reset_button),
                launcherRow,
            ) {
                ask(Step.ResetLauncher, launcherRow)
            }
            ActionButtonRow(
                title = stringResource(R.string.system_about_factory_title),
                subtitle = stringResource(if (pinSet) R.string.system_about_factory_hint_pin else R.string.system_about_factory_hint),
                button = stringResource(
                    if (AboutLogic.resetRoute(factory.canPerform) == AboutLogic.ResetRoute.Direct) R.string.system_about_factory_all else R.string.system_about_next,
                ),
                requester = factoryRow,
            ) { ask(Step.FactoryConfirm, factoryRow) }
            notice?.let { TvText(it.asString(), style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted, modifier = Modifier.padding(start = 4.dp)) }
        }

        when (step) {
            Step.None -> Unit
            Step.Rename -> DeviceNameDialog(
                initial = deviceName,
                onSave = { name ->
                    val ok = runCatching { Settings.Global.putString(context.contentResolver, DEVICE_NAME_KEY, name) }.getOrDefault(false)
                    notice = if (ok) null else UiText.res(R.string.system_about_error_rename)
                    refresh++
                    step = Step.None
                },
                onDismiss = { step = Step.None },
            )
            Step.Reboot -> AboutConfirmDialog(
                title = stringResource(R.string.system_about_reboot_dialog_title),
                text = stringResource(R.string.system_about_reboot_dialog_text),
                confirmLabel = stringResource(R.string.system_about_reboot_title),
                error = error,
                onConfirm = { if (!power.reboot()) error = rebootFailed },
                onDismiss = { step = Step.None },
            )
            Step.ResetLauncher -> AboutConfirmDialog(
                title = stringResource(R.string.system_about_reset_launcher_dialog_title),
                text = stringResource(R.string.system_about_reset_launcher_dialog_text),
                confirmLabel = stringResource(R.string.system_about_reset_button),
                onConfirm = {
                    graph.resetLauncher()
                    notice = UiText.res(R.string.system_about_reset_launcher_done)
                    step = Step.None
                },
                onDismiss = { step = Step.None },
            )
            Step.FactoryConfirm -> AboutConfirmDialog(
                title = stringResource(R.string.system_about_factory_dialog_title),
                text = stringResource(
                    if (AboutLogic.resetRoute(factory.canPerform) == AboutLogic.ResetRoute.Direct) {
                        R.string.system_about_factory_dialog_text_direct
                    } else {
                        R.string.system_about_factory_dialog_text_via_android
                    },
                ),
                details = listOf(
                    stringResource(R.string.system_about_factory_detail_apps),
                    stringResource(R.string.system_about_factory_detail_settings),
                    stringResource(R.string.system_about_factory_detail_files),
                ),
                confirmLabel = stringResource(if (pinSet) R.string.system_about_next_pin else R.string.system_about_factory_all),
                onConfirm = { if (pinSet) step = Step.FactoryPin else { step = Step.None; runFactoryReset(factory, openAndroidSetting) { notice = it } } },
                onDismiss = { step = Step.None },
            )
            Step.FactoryPin -> PinConfirmDialog(
                pinStore = graph.pinStore,
                title = stringResource(R.string.system_about_factory_dialog_title),
                onVerified = { step = Step.None; runFactoryReset(factory, openAndroidSetting) { notice = it } },
                onDismiss = { step = Step.None },
            )
        }
    }
}

/** Виконує скидання після підтвердження й PIN: напряму або відкриває системний екран. */
private fun runFactoryReset(factory: FactoryReset, open: (String) -> Unit, onNotice: (UiText) -> Unit) {
    when (AboutLogic.resetRoute(factory.canPerform)) {
        AboutLogic.ResetRoute.Direct ->
            if (!factory.perform()) onNotice(UiText.res(R.string.system_about_error_factory))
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
            contentDescription = stringResource(R.string.system_about_action_desc, title, button),
            focusRequester = requester,
        )
    }
}
