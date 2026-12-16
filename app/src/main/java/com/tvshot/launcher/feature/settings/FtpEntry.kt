package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.ftp.FtpAddress
import com.tvshot.launcher.core.ftp.FtpServer
import com.tvshot.launcher.core.ftp.effectiveReadOnly
import java.util.Calendar

/** «FTP-сервер» на справжніх даних (LN-18.4). */
@Composable
internal fun FtpEntry(graph: AppGraph, nav: SettingsNavActions, clockText: String) {
    val vm: FtpViewModel = viewModel(factory = FtpViewModel.factory(graph))
    val c by vm.content.collectAsStateWithLifecycle()
    val actions = remember(vm, nav) {
        FtpActions(
            nav = nav,
            onEnabled = vm::onEnabled,
            onNewPassword = vm::onNewPassword,
            onRoot = vm::onRoot,
            onReadOnly = vm::onReadOnly,
            onTls = vm::onTls,
            onAutoOff = vm::onAutoOff,
        )
    }
    FtpSettingsScreen(c.toUiState(SettingsHeaderState(clockText)), actions)
}

internal fun FtpContent.toUiState(header: SettingsHeaderState): FtpUiState {
    val s = settings
    val reference = if (runtime.running) runtime.startedAt else nowMs
    val cal = Calendar.getInstance().apply { timeInMillis = reference }
    return FtpUiState(
        header = header,
        enabled = runtime.running,
        nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE),
        address = ip?.let { FtpAddress.url(it, FtpServer.DEFAULT_PORT) }?.let { UiText.Raw(it) } ?: UiText.res(R.string.settings_ftp_address_none),
        login = FtpServer.USER,
        password = s.password,
        root = s.root,
        readOnly = effectiveReadOnly(s.readOnly, root),
        autoOff = s.autoOff,
        connections = runtime.connections.map {
            FtpConnection(
                ip = it.ip,
                client = UiText.res(R.string.settings_ftp_client),
                duration = ftpDuration(nowMs - it.openedAt),
                transferName = it.transferName?.let { n -> (if (it.upload) "↑ " else "↓ ") + n },
                progress = it.progress,
            )
        },
        freeSpace = ftpFreeSpace(freeBytes),
        error = runtime.error,
        rootNote = ftpRootNote(s.root, root.dir != null, root.writable),
        tls = s.tls && s.cert != null,
        fingerprint = s.cert?.fingerprint,
    )
}
