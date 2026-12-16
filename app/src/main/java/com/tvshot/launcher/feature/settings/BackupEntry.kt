package com.tvshot.launcher.feature.settings

import android.content.ActivityNotFoundException
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.backup.backupFileName
import java.time.LocalDateTime

/** «Резервна копія» на справжніх даних: вибір папки через SAF, експорт, імпорт із переглядом. */
@Composable
internal fun BackupEntry(graph: AppGraph, nav: SettingsNavActions, clockText: String) {
    val vm: BackupViewModel = viewModel(factory = BackupViewModel.factory(graph))
    val s by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(OpenTreeShowingUsb()) { vm.onFolderPicked(it) }
    LaunchedEffect(s.pickRequested) {
        if (!s.pickRequested) return@LaunchedEffect
        vm.pickLaunched()
        try {
            picker.launch(null)
        } catch (e: ActivityNotFoundException) {
            vm.onPickerUnavailable()
        }
    }
    val actions = remember(vm, nav) {
        BackupActions(
            nav = nav,
            onExport = vm::export,
            onChangeFolder = vm::changeFolder,
            onSelectFile = vm::selectFile,
            onApply = vm::apply,
            onCancel = vm::cancel,
        )
    }
    val target = s.folder?.let { UiText.Raw(it) }
        ?: if (s.hasUsb) UiText.res(R.string.settings_backup_target_pick) else UiText.Raw("Download")
    BackupSettingsScreen(
        state = BackupUiState(
            header = SettingsHeaderState(clockText),
            exportPath = UiText.res(R.string.settings_backup_export_path, target, backupFileName(LocalDateTime.now())),
            included = backupIncluded(),
            pinNote = UiText.res(R.string.settings_backup_pin_note),
            status = s.status,
            hasUsb = s.hasUsb,
            files = s.files,
            changes = s.changes,
            message = s.message,
        ),
        actions = actions,
    )
}
