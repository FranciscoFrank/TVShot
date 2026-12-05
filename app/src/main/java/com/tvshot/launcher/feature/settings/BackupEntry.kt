package com.tvshot.launcher.feature.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { vm.onFolderPicked(it) }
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
    val target = s.folder ?: if (s.hasUsb) "USB: оберіть папку" else "Download"
    BackupSettingsScreen(
        state = BackupUiState(
            header = SettingsHeaderState(clockText),
            exportPath = "$target / ${backupFileName(LocalDateTime.now())}",
            included = listOf("«Головне» і порядок", "приховані", "тема й акцент", "місто погоди", "режим"),
            pinNote = "PIN у копію не потрапляє: на новій приставці його задають заново.",
            status = s.status,
            hasUsb = s.hasUsb,
            files = s.files,
            changes = s.changes,
            message = s.message,
        ),
        actions = actions,
    )
}
