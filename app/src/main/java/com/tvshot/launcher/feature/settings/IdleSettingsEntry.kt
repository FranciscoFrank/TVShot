package com.tvshot.launcher.feature.settings

import androidx.activity.compose.BackHandler
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import com.tvshot.launcher.core.design.labelRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.tvshot.launcher.feature.idle.IdlePhotoSource
import com.tvshot.launcher.feature.idle.IdleSceneLogic
import com.tvshot.launcher.feature.idle.OwnScreensaver
import com.tvshot.launcher.feature.idle.IdleSettingsState
import com.tvshot.launcher.feature.idle.CollectionPhoto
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
    accentName: String,
    /** Скільки фото в колекції акценту; `null` = ще рахується. */
    collectionCount: Int?,
    timeout: TimeoutState = TimeoutState(),
    ownFolderLabel: UiText? = null,
) =
    IdleUiState(
        ownFolderLabel = ownFolderLabel,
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
internal fun collectionLabel(accent: Accent, count: Int?): UiText {
    val name = UiText.res(accent.labelRes())
    return when {
        count == null -> name
        count == 0 -> UiText.res(R.string.settings_idle_collection_label_empty, name)
        else -> UiText.plural(R.plurals.settings_idle_collection_label_count, count, name, count)
    }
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
    var showCollection by remember { mutableStateOf(false) }
    var ownTick by remember { mutableIntStateOf(0) }
    BackHandler(enabled = showCollection) { showCollection = false }

    val actions = remember(vm, nav) {
        IdleSettingsActions(
            nav = nav,
            onOpenHomeTab = onOpenHomeTab,
            onMode = { m -> vm.update { it.copy(mode = m) } },
            onInterval = { v -> vm.update { it.copy(photoInterval = v) } },
            onPhotoSource = { v -> vm.update { it.copy(photoSource = v) } },
            // Без дозволу на системні налаштування відкриваємо системний екран тайм-ауту.
            onTimeout = { v -> vm.setTimeout(v, onDenied = onDisplayTimeout) },
            onOpenCollection = { showCollection = true },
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
            onRefreshOwn = { ownTick++ },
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
    val accent = TvShotTheme.colors.accent
    // Вибір папки й «Колекція» підміняють екран, тож після них фокус повертаємо на свій рядок явно.
    var wasPicking by remember { mutableStateOf(false) }
    var wasInCollection by remember { mutableStateOf(false) }
    if (p != null) {
        SideEffect { wasPicking = true }
        IdleFolderPickerScreen(p.copy(needsPermission = !granted), clockText, pickerActions)
    } else if (showCollection) {
        SideEffect { wasInCollection = true }
        val photos by produceState<List<CollectionPhoto>?>(null, accent) {
            value = withContext(Dispatchers.IO) { graph.idleCollections.photos(accent) }
        }
        IdleCollectionScreen(stringResource(R.string.settings_collection_title, stringResource(accent.labelRes())), photos, clockText, onBack = { showCollection = false })
    } else {
        val count by produceState<Int?>(null, accent) {
            value = withContext(Dispatchers.IO) { graph.idleCollections.count(accent) }
        }
        val timeout by vm.timeout.collectAsStateWithLifecycle()
        val own = saved.photoSource == IdlePhotoSource.Own
        val ownLabel by produceState<UiText?>(null, own, ownTick) {
            if (!own) return@produceState
            // Папка створюється сама; рахуються лише фото й відео, що їх покаже заставка.
            val dir = withContext(Dispatchers.IO) { OwnScreensaver.ensure() }
            value = if (dir == null) {
                UiText.res(R.string.settings_idle_own_not_created)
            } else {
                UiText.Raw(IdleSceneLogic.filesLabel(IdleSceneLogic.slides(graph.mediaBrowser.list(dir)).size))
            }
        }
        val state = saved.toUi(SettingsHeaderState(clockText), LocalDateTime.now(), accent, stringResource(accent.labelRes()), count, timeout, ownLabel)
        IdleSettingsScreen(state, actions, focusFolderRow = wasPicking, focusCollectionRow = wasInCollection)
    }
}
