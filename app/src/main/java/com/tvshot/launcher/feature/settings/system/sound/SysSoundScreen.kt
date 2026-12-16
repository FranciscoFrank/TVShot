package com.tvshot.launcher.feature.settings.system.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.AudioOutputControl
import com.tvshot.launcher.core.system.AudioOutputLogic
import com.tvshot.launcher.core.system.AudioOutputSnapshot
import com.tvshot.launcher.core.system.DigitalOutput
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.RowTitle
import com.tvshot.launcher.feature.settings.FocusWithinRow
import com.tvshot.launcher.feature.settings.SegmentedSettingRow
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SliderSettingRow
import com.tvshot.launcher.feature.settings.system.SysInfoCard
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.SystemSignatureChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tvshot.launcher.core.i18n.asString

/**
 * «Звук» (LN-23.5, макет SysSound). Гучність (`STREAM_MUSIC`) змінюється напряму: звичайний
 * дозвіл. Аудіовихід PCM / пряма передача пишеться в sysfs через `system_control` лише з
 * дозволом `droidlogic.permission.SYSTEM_CONTROL` (збірка `system`); інакше рядок показує
 * значення й веде в системний екран звуку. «Звуки навігації» й «Нічний режим» не малюємо:
 * у лаунчері немає клацання при русі фокуса, а прошивка не має нічного режиму.
 */
@Composable
internal fun SysSoundScreen(
    nav: SettingsNavActions,
    clockText: String,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val control = remember(context) { AudioOutputControl(context) }
    val scope = rememberCoroutineScope()
    var volume by remember { mutableIntStateOf(control.volume) }
    var snapshot by remember { mutableStateOf<AudioOutputSnapshot?>(null) }
    var failed by remember { mutableStateOf(false) }
    val max = remember(control) { control.maxVolume }

    // Фізичні кнопки гучності й пульт теж змінюють значення: слухаємо, поки сторінка на екрані.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { volume = control.volume }
        }
        context.registerReceiver(receiver, IntentFilter(VOLUME_CHANGED_ACTION))
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(control) { snapshot = withContext(Dispatchers.IO) { control.read() } }

    val canChange = control.canChangeMode
    SysPageScaffold(
        androidId = AndroidSettingsLinks.SOUND,
        clockText = clockText,
        nav = nav,
        aside = {
            SysInfoCard(
                label = "Вихід",
                lines = buildList {
                    snapshot?.devices?.let { add("Пристрій" to it.asString()) }
                    add("Формат" to AudioOutputLogic.modeLabel(snapshot?.mode).asString())
                    AudioOutputLogic.sampleRate(snapshot?.sampleRateHz)?.let { add("Частота" to it.asString()) }
                    AudioOutputLogic.capsLabel(snapshot?.caps.orEmpty())?.let { add("Телевізор приймає" to it.asString()) }
                },
            )
            HintCard(
                title = "Немає звуку?",
                paragraphs = listOf("Спершу перевірте гучність на телевізорі, потім — «Аудіовихід: PCM»."),
            )
        },
    ) { first ->
        SliderSettingRow(
            title = "Гучність",
            subtitle = "◀ ▶ — змінити",
            value = volume,
            range = 0..max.coerceAtLeast(1),
            valueLabel = "${AudioOutputLogic.percent(volume, max)}%",
            onChange = { v -> volume = v; control.setVolume(v) },
            modifier = Modifier.focusRequester(first),
        )
        if (canChange) {
            SegmentedSettingRow(
                title = "Аудіовихід",
                subtitle = "пряма передача — Dolby / DTS на ресивер",
                options = listOf("PCM", "Пряма"),
                selectedIndex = AudioOutputLogic.segmentOf(snapshot?.mode),
                onSelect = { i ->
                    val target = if (i == 0) DigitalOutput.Pcm else DigitalOutput.Hdmi
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { control.setMode(target) }
                        failed = !ok
                        snapshot = withContext(Dispatchers.IO) { control.read() }
                    }
                },
            )
            if (failed) {
                TvText("Не вдалося змінити: система відмовила", style = TvShotTheme.typography.meta, color = TvShotTheme.colors.error)
            }
        } else {
            val c = TvShotTheme.colors
            val value = AudioOutputLogic.modeLabel(snapshot?.mode).asString()
            SettingRow(
                title = "Аудіовихід",
                subtitle = "змінюється в налаштуваннях Android",
                contentDescription = "Аудіовихід: $value. Відкрити налаштування Android",
                onClick = { openAndroidSetting(AndroidSettingsLinks.find(AndroidSettingsLinks.SOUND).action) },
                trailing = { _ ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SystemSignatureChip()
                        TvText(value, style = TvShotTheme.typography.meta, color = c.textMuted)
                        TvIcon(TvIcons.ArrowUpRight, c.textMuted, size = 24.dp)
                    }
                },
            )
        }
        FocusWithinRow {
            RowTitle("Перевірити звук", null)
            TvButton(
                text = "Відтворити",
                onClick = { scope.launch { playTestTone() } },
                leadingIcon = TvIcons.Play,
                contentDescription = "Відтворити тестовий звук",
            )
        }
    }
}

/** Короткий сигнал на `STREAM_MUSIC`; блокування корутини на час звучання, потім звільнення. */
private suspend fun playTestTone() {
    val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME) }.getOrNull() ?: return
    try {
        tone.startTone(ToneGenerator.TONE_DTMF_5, TONE_MS)
        delay(TONE_MS + 100L)
    } finally {
        tone.release()
    }
}

private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
private const val TONE_VOLUME = 80
private const val TONE_MS = 500
