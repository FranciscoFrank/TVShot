package com.tvshot.launcher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import com.tvshot.launcher.core.design.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.system.storage.StoragePermissionController
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import com.tvshot.launcher.core.system.storage.action
import com.tvshot.launcher.feature.idle.IdleSceneLogic
import com.tvshot.launcher.feature.idle.IdleSettingsState
import java.time.LocalDateTime

/** Зразок для перегляду: поточний момент (температура умовна: перегляд не ходить у мережу). */
private fun previewMoment(now: LocalDateTime) = PreviewMoment(
    hour = now.hour,
    minute = now.minute,
    second = now.second,
    dayOfWeek = now.dayOfWeek.value,
    day = now.dayOfMonth,
    month = now.monthValue,
)

/** Стан екрана налаштувань із збережених налаштувань заставки. */
internal fun IdleSettingsState.toUi(
    header: SettingsHeaderState,
    now: LocalDateTime,
    accent: Accent,
    /** Скільки фото в колекції акценту; `null` = ще рахується. */
    collectionCount: Int?,
    timeout: TimeoutState = TimeoutState(),
) =
    IdleUiState(
        header = header,
        mode = mode,
        photoInterval = photoInterval,
        timeout = timeout.value,
        timeoutWritable = timeout.writable,
        photoSource = photoSource,
        collectionLabel = collectionLabel(accent, collectionCount),
        folderLabel = IdleSceneLogic.folderLabel(photoFolder),
        clockContent = clockContent,
        seconds = seconds,
        weather = weather,
        music = music,
        tint = tint,
        blur = blur,
        blurStrength = blurStrength,
        sample = previewMoment(now),
        sampleTemperature = "+2 °C",
        accent = accent,
    )

/** «Хакі · 16 фото»; порожня колекція = фото ще не залили на приставку (LN-12.5). */
internal fun collectionLabel(accent: Accent, count: Int?): String = when {
    count == null -> accent.label()
    count == 0 -> "${accent.label()} · фото не завантажено"
    else -> "${accent.label()} · $count фото"
}

/** «Заставка» на справжніх налаштуваннях: зміни одразу пишуться в DataStore, заставка їх читає. */
@Composable
internal fun IdleSettingsEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    storagePermission: StoragePermissionController,
    onOpenHomeTab: () -> Unit,
    onSystemScreensaver: () -> Unit,
    onDisplayTimeout: () -> Unit,
) {
    val vm: IdleSettingsViewModel = viewModel(factory = IdleSettingsViewModel.factory(graph))
    val saved by vm.settings.collectAsStateWithLifecycle()
    val picker by vm.picker.collectAsStateWithLifecycle()
    val permission by storagePermission.state.collectAsStateWithLifecycle()
    val granted = permission == StoragePermissionState.Granted
    LaunchedEffect(granted) { if (granted) vm.reloadPicker() }
    BackHandler(enabled = picker != null) { vm.pickerBack() }

    val actions = remember(vm, nav) {
        IdleSettingsActions(
            nav = nav,
            onOpenHomeTab = onOpenHomeTab,
            onMode = { m -> vm.update { it.copy(mode = m) } },
            onInterval = { v -> vm.update { it.copy(photoInterval = v) } },
            onPhotoSource = { v -> vm.update { it.copy(photoSource = v) } },
            // Без дозволу на системні налаштування відкриваємо системний екран тайм-ауту.
            onTimeout = { v -> vm.setTimeout(v, onDenied = onDisplayTimeout) },
            onPickFolder = vm::openPicker,
            onClockContent = { v -> vm.update { it.copy(clockContent = v) } },
            onSeconds = { v -> vm.update { it.copy(seconds = v) } },
            onWeather = { v -> vm.update { it.copy(weather = v) } },
            onMusic = { v -> vm.update { it.copy(music = v) } },
            onTint = { v -> vm.update { it.copy(tint = v) } },
            onBlur = { v -> vm.update { it.copy(blur = v) } },
            onBlurStrength = { v -> vm.update { it.copy(blurStrength = v) } },
            onSystemScreensaver = onSystemScreensaver,
            onDisplayTimeout = onDisplayTimeout,
        )
    }
    val pickerActions = remember(vm, storagePermission) {
        FolderPickerActions(
            onBack = { vm.pickerBack() },
            onOpen = vm::openFolder,
            onChoose = vm::choosePickedFolder,
            onGrantPermission = { storagePermission.perform(storagePermission.state.value.action()) },
        )
    }
    val p = picker
    // Вибір папки підміняє екран, тож після нього фокус ставимо на «Папка з фото» явно.
    var wasPicking by remember { mutableStateOf(false) }
    if (p != null) {
        SideEffect { wasPicking = true }
        IdleFolderPickerScreen(p.copy(needsPermission = !granted), clockText, pickerActions)
    } else {
        val accent = TvShotTheme.colors.accent
        val count by produceState<Int?>(null, accent) {
            value = withContext(Dispatchers.IO) { graph.idleCollections.count(accent) }
        }
        val timeout by vm.timeout.collectAsStateWithLifecycle()
        val state = saved.toUi(SettingsHeaderState(clockText), LocalDateTime.now(), accent, count, timeout)
        IdleSettingsScreen(state, actions, focusFolderRow = wasPicking)
    }
}
