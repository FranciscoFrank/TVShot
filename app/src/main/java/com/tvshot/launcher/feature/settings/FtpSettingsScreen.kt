package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.background
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.ToggleSwitch
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/** Активне підключення клієнта. [progress] 0..1 для поточної передачі, `null` якщо її немає. */
@Immutable
data class FtpConnection(
    val ip: String,
    val client: UiText,
    val duration: UiText,
    val transferName: String?,
    val progress: Float?,
)

/** «FTP-сервер» (LN-18.4, 18.5). Лише оболонка: сервера немає. */
@Immutable
data class FtpUiState(
    val header: SettingsHeaderState,
    val enabled: Boolean,
    /** Поточна хвилина доби: для підпису «вимкнеться сам о …». */
    val nowMinutes: Int,
    val address: UiText,
    val login: String,
    val password: String,
    val root: FtpRoot,
    val readOnly: Boolean,
    val autoOff: FtpAutoOff,
    val connections: List<FtpConnection>,
    val freeSpace: UiText,
    /** Помилка запуску (порт зайнятий) замість рядка стану. */
    val error: UiText? = null,
    /** Підпис під вибором папки: чому флешка недоступна чи лише для читання. */
    val rootNote: UiText? = null,
    /** FTPS увімкнено (LN-18.5). */
    val tls: Boolean = false,
    /** SHA-256 відбиток сертифіката `AB:CD:…`; `null`, доки сертифіката немає. */
    val fingerprint: String? = null,
)

@Immutable
class FtpActions(
    val nav: SettingsNavActions,
    val onEnabled: (Boolean) -> Unit,
    val onNewPassword: () -> Unit,
    val onRoot: (FtpRoot) -> Unit,
    val onReadOnly: (Boolean) -> Unit,
    val onTls: (Boolean) -> Unit,
    val onAutoOff: (FtpAutoOff) -> Unit,
)

@Composable
fun FtpSettingsScreen(
    state: FtpUiState,
    actions: FtpActions,
    modifier: Modifier = Modifier,
) {
    val rootOptions = FtpRoot.entries.map { stringResource(it.label) }
    val autoOffOptions = FtpAutoOff.entries.map { stringResource(it.label) }
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.FTP,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            ConnectionsCard(state.connections, state.freeSpace, state.enabled)
            EncryptionHint(state.tls, state.fingerprint)
        },
    ) { first ->
        SectionList(Modifier.weight(1f)) {
            item(key = "enabled") {
                val status = state.error?.asString() ?: ftpStatusText(state.enabled, state.autoOff, state.nowMinutes).asString()
                val stateText = stringResource(if (state.enabled) R.string.settings_state_on else R.string.settings_state_off)
                SettingRow(
                    title = stringResource(R.string.settings_section_ftp_title),
                    subtitle = status,
                    contentDescription = stringResource(R.string.settings_ftp_description, status),
                    onClick = { actions.onEnabled(!state.enabled) },
                    modifier = Modifier.semantics { stateDescription = stateText },
                    role = Role.Switch,
                    focusRequester = first,
                    trailing = { _ -> ToggleSwitch(state.enabled) },
                )
            }
            if (state.enabled) {
                item(key = "address") { AddressCard(state, actions.onNewPassword) }
            }
            item(key = "root") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_ftp_root),
                    subtitle = state.rootNote?.asString() ?: stringResource(R.string.settings_ftp_root_hint),
                    options = rootOptions,
                    selectedIndex = state.root.ordinal,
                    onSelect = { actions.onRoot(FtpRoot.entries[it]) },
                )
            }
            item(key = "readonly") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_ftp_read_only),
                    subtitle = stringResource(R.string.settings_ftp_read_only_hint),
                    checked = state.readOnly,
                    onCheckedChange = actions.onReadOnly,
                )
            }
            item(key = "tls") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_ftp_tls),
                    subtitle = stringResource(if (state.tls) R.string.settings_ftp_tls_on else R.string.settings_ftp_tls_off),
                    checked = state.tls,
                    onCheckedChange = actions.onTls,
                )
            }
            item(key = "autooff") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_ftp_auto_off),
                    options = autoOffOptions,
                    selectedIndex = state.autoOff.ordinal,
                    onSelect = { actions.onAutoOff(FtpAutoOff.entries[it]) },
                )
            }
        }
    }
}

/** Нейтральна підказка про шифрування (LN-18.5): без `error`, це не збій. */
@Composable
private fun EncryptionHint(tls: Boolean, fingerprint: String?) {
    val c = TvShotTheme.colors
    if (!tls || fingerprint == null) {
        HintCard(
            title = stringResource(R.string.settings_ftp_hint_plain_title),
            paragraphs = listOf(
                stringResource(R.string.settings_ftp_hint_plain_warning),
                stringResource(R.string.settings_ftp_hint_plain_advice),
            ),
        )
        return
    }
    HintCard(
        title = stringResource(R.string.settings_ftp_hint_tls_title),
        paragraphs = listOf(stringResource(R.string.settings_ftp_hint_tls_body)),
        footer = {
            for (line in fingerprintLines(fingerprint)) {
                TvText(line, style = TvShotTheme.typography.metaS, color = c.onStrong, maxLines = 1)
            }
        },
    )
}

/** Адреса й дані входу на `strong` (макет Ftp); єдиний фокусований елемент — «Новий пароль». */
@Composable
private fun AddressCard(state: FtpUiState, onNewPassword: () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(Radii.panel))
            .padding(horizontal = 28.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SectionLabel(stringResource(R.string.settings_ftp_address_label), color = c.onStrongMuted)
        TvText(state.address.asString(), style = t.headline, color = c.onStrong, maxLines = 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                Credential(stringResource(R.string.settings_ftp_login), state.login)
                Credential(stringResource(R.string.settings_ftp_password), state.password)
            }
            NewPasswordButton(onNewPassword)
        }
    }
}

@Composable
private fun Credential(label: String, value: String) {
    val c = TvShotTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
        TvText(label, style = TvShotTheme.typography.bodyM, color = c.onStrongMuted)
        TvText(
            value,
            style = TvShotTheme.typography.bodyM.copy(fontWeight = FontWeight.SemiBold),
            color = c.onStrong,
            maxLines = 1,
        )
    }
}

@Composable
private fun NewPasswordButton(onClick: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.settings_ftp_new_password),
        modifier = Modifier.height(48.dp),
        radius = Radii.plate,
        scale = 1f,
        restColor = Color.Transparent,
        restBorder = c.onStrongMuted,
        focusedColor = c.onStrong,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(
            modifier = Modifier.padding(horizontal = TvShotTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            val fg = if (focused) c.strong else c.onStrong
            TvIcon(SectionIcons.Key, fg, size = 20.dp)
            TvText(stringResource(R.string.settings_ftp_new_password), style = TvShotTheme.typography.bodyS, color = fg, maxLines = 1)
        }
    }
}

/** «Підключено зараз»: статична картка правої колонки. */
@Composable
private fun ConnectionsCard(connections: List<FtpConnection>, freeSpace: UiText, enabled: Boolean) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    OutlinedCard(radius = 24) {
        Column(
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionLabel(stringResource(R.string.settings_ftp_connected_label), color = c.textMuted)
            if (!enabled || connections.isEmpty()) {
                TvText(
                    stringResource(if (enabled) R.string.settings_ftp_no_connections else R.string.settings_ftp_server_off),
                    style = t.bodyS,
                    color = c.textMuted,
                )
            }
            if (enabled) for (conn in connections) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TvIcon(TvIcons.Laptop, c.text, size = 26.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                        TvText(conn.ip, style = t.titleS.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                        TvText(stringResource(R.string.settings_ftp_connection_line, conn.client.asString(), conn.duration.asString()), style = t.bodyXS, color = c.textMuted, maxLines = 1)
                    }
                }
                if (conn.transferName != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TvText(conn.transferName, style = t.bodyS, maxLines = 1, modifier = Modifier.weight(1f))
                        if (conn.progress != null) TvText("${(conn.progress * 100).toInt()}%", style = t.metaL)
                    }
                    if (conn.progress != null) ProgressBar(conn.progress)
                }
            }
            TvText(stringResource(R.string.settings_ftp_free_space, freeSpace.asString()), style = t.bodyXS, color = c.textMuted)
        }
    }
}

@Composable
private fun ProgressBar(progress: Float) = ProgressTrack(progress, height = 8.dp)

fun fakeFtpState() = FtpUiState(
    header = SettingsHeaderState("09:52"),
    enabled = true,
    nowMinutes = 9 * 60 + 52,
    address = UiText.Raw("ftp://192.168.0.241:2121"),
    login = "tvshot",
    password = "7K4Q-9MZP",
    root = FtpRoot.Media,
    readOnly = false,
    autoOff = FtpAutoOff.ThreeHours,
    connections = listOf(
        FtpConnection("192.168.0.249", UiText.Raw("Windows Explorer"), ftpDuration(2 * 60_000L), "↑ Vacation 2025.mkv", 0.42f),
    ),
    freeSpace = ftpFreeSpace(2_400_000_000L),
)

private const val FAKE_FINGERPRINT = "3A:7F:C2:19:B4:0D:E8:55:61:9C:A3:D0:4E:12:F7:8B:25:6A:C9:01:DE:34:BB:70:98:4F:E1:2C:A6:5D:83:F0"

@Composable
internal fun FtpSettingsDemo(nav: SettingsNavActions = demoNav()) {
    var s by remember { mutableStateOf(fakeFtpState()) }
    val actions = remember {
        FtpActions(
            nav = nav,
            onEnabled = { s = s.copy(enabled = it) },
            onNewPassword = { s = s.copy(password = FtpPassword.generate()) },
            onRoot = { s = s.copy(root = it) },
            onReadOnly = { s = s.copy(readOnly = it) },
            onTls = { s = s.copy(tls = it, fingerprint = if (it) FAKE_FINGERPRINT else null) },
            onAutoOff = { s = s.copy(autoOff = it) },
        )
    }
    FtpSettingsScreen(s, actions)
}

@Preview(name = "Ftp light", widthDp = 1920, heightDp = 1080)
@Composable
private fun FtpLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { FtpSettingsDemo() }
}

@Preview(name = "Ftp dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun FtpDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { FtpSettingsDemo() }
}
