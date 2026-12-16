package com.tvshot.launcher.feature.settings.system.security

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.DeviceFacts
import com.tvshot.launcher.core.system.PermissionCounts
import com.tvshot.launcher.core.system.PermissionGroup
import com.tvshot.launcher.core.system.SystemCapabilities
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SettingsSections
import com.tvshot.launcher.feature.settings.StaticChip
import com.tvshot.launcher.feature.settings.system.SysInfoCard
import com.tvshot.launcher.feature.settings.system.SysLinkValueRow
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ключ `Settings.Secure` «Невідомі джерела»; літерал, бо константа застаріла з API 17. */
private const val INSTALL_NON_MARKET_APPS = "install_non_market_apps"

/**
 * «Безпека» (LN-23.9, макет SysSecurity). «Встановлення з флешки» перемикаємо напряму лише з
 * `WRITE_SECURE_SETTINGS`, інакше рядок веде в TvSettings. PIN лаунчера змінюється на сторінці
 * «Батьківський контроль» (потік зміни PIN запускає AppNavHost, а не ця сторінка), тому рядок
 * веде туди. Лічильники дозволів: скільки встановлених застосунків мають надані дозволи групи.
 * Мережевий ADB (лише «Розширений») тільки показуємо: перемикання потребує системного UID і
 * `ctl.restart adbd`, а без автовимкнення вимкнути його через `adb_enabled` не можна, не обрубавши
 * самого себе; тож рядок веде в параметри розробника.
 */
@Composable
internal fun SysSecurityScreen(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val caps = remember(context) { SystemCapabilities(context) }
    val canWriteSecure = caps.writeSecureSettings
    var refresh by remember { mutableIntStateOf(0) }
    val installFromUsb = refresh.let { Settings.Secure.getInt(context.contentResolver, INSTALL_NON_MARKET_APPS, 0) == 1 }
    val pinSet by graph.pinStore.isSet.collectAsStateWithLifecycle(initialValue = false)
    var counts by remember { mutableStateOf<Map<PermissionGroup, Int>?>(null) }
    var facts by remember { mutableStateOf<DeviceFacts?>(null) }
    val advanced = uiMode == UiMode.Advanced

    LaunchedEffect(graph, advanced) {
        counts = withContext(Dispatchers.IO) { PermissionCounts.read(context) }
        if (advanced) facts = withContext(Dispatchers.IO) { graph.deviceInfoReader.read() }
    }

    SysPageScaffold(
        androidId = AndroidSettingsLinks.SECURITY,
        clockText = clockText,
        nav = nav,
        aside = {
            SysInfoCard(
                label = stringResource(R.string.system_security_firmware_label),
                lines = listOf(
                    stringResource(R.string.system_security_patch) to Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { stringResource(R.string.system_security_unknown) },
                    stringResource(R.string.system_security_build) to Build.DISPLAY,
                ),
                footer = {
                    TvText(
                        stringResource(R.string.system_security_no_updates),
                        style = TvShotTheme.typography.bodyS,
                        color = TvShotTheme.colors.textMuted,
                    )
                },
            )
        },
    ) { first ->
        if (canWriteSecure) {
            SettingToggleRow(
                title = stringResource(R.string.system_security_usb_install_title),
                subtitle = stringResource(R.string.system_security_usb_install_hint),
                checked = installFromUsb,
                onCheckedChange = { on ->
                    runCatching { Settings.Secure.putInt(context.contentResolver, INSTALL_NON_MARKET_APPS, if (on) 1 else 0) }
                    refresh++
                },
                modifier = Modifier.focusRequester(first),
            )
        } else {
            SysLinkValueRow(
                title = stringResource(R.string.system_security_usb_install_title),
                subtitle = stringResource(R.string.system_security_usb_install_hint),
                value = stringResource(if (installFromUsb) R.string.system_security_on else R.string.system_security_off),
                needsSignature = true,
                onClick = { openAndroidSetting(AndroidSettingsLinks.find(AndroidSettingsLinks.SECURITY).action) },
                focusRequester = first,
            )
        }
        SettingRow(
            title = stringResource(R.string.system_security_pin_title),
            subtitle = stringResource(if (pinSet) R.string.system_security_pin_hint_set else R.string.system_security_pin_hint_unset),
            contentDescription = stringResource(if (pinSet) R.string.system_security_pin_desc_set else R.string.system_security_pin_desc_unset),
            onClick = { nav.onSelectSection(SettingsSections.PARENTAL) },
            trailing = { _ -> StaticChip(stringResource(if (pinSet) R.string.system_security_pin_change else R.string.system_security_pin_set)) },
        )
        SysLinkValueRow(
            title = stringResource(R.string.system_security_permissions_title),
            subtitle = stringResource(R.string.system_security_permissions_hint),
            value = "",
            needsSignature = false,
            onClick = { openAndroidSetting(AndroidSettingsLinks.find(AndroidSettingsLinks.APPS).action) },
        )
        PermissionCountsRow(counts)
        if (advanced) {
            val f = facts
            SysLinkValueRow(
                title = stringResource(R.string.system_security_adb_title),
                subtitle = stringResource(R.string.system_security_adb_hint),
                value = when {
                    f == null -> ""
                    !f.adbEnabled -> stringResource(R.string.system_security_off)
                    f.adbTcpPort != null && f.adbTcpPort > 0 -> stringResource(R.string.system_security_adb_port, f.adbTcpPort)
                    else -> stringResource(R.string.system_security_adb_usb_only)
                },
                needsSignature = false,
                onClick = { openAndroidSetting(AndroidSettingsLinks.DEVELOPER_ACTION) },
            )
        }
    }
}

/** Чотири нефокусовані картки з лічильниками: «Сховище 6», «Мікрофон 0», «Місцезнаходження 1», «Камера 0». */
@Composable
private fun PermissionCountsRow(counts: Map<PermissionGroup, Int>?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        for (group in PermissionGroup.entries) {
            CountCard(stringResource(group.label), counts?.get(group)?.toString() ?: "…")
        }
    }
}

@Composable
private fun RowScope.CountCard(label: String, value: String) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TvText(value, style = TvShotTheme.typography.metric)
        TvText(label, style = TvShotTheme.typography.bodyXS, color = c.textMuted, maxLines = 1)
    }
}
