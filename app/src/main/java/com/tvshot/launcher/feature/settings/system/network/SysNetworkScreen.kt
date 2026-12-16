package com.tvshot.launcher.feature.settings.system.network

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.net.InterfaceDetails
import com.tvshot.launcher.core.system.net.NetworkDetailsReader
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SectionList
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SettingsSectionLabel
import com.tvshot.launcher.feature.settings.StaticChip
import com.tvshot.launcher.feature.settings.system.SysInfoCard
import com.tvshot.launcher.feature.settings.system.SysOpenInAndroidRow
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val POLL_MS = 3_000L
private const val SCAN_EVERY = 4

/**
 * Сторінка «Мережа» (LN-23.3). Показує Ethernet і Wi-Fi, список мереж із підключенням, діагностику.
 * Wi-Fi вмикається й підключається напряму (`CHANGE_WIFI_STATE`, звичайний дозвіл); тип адреси
 * DHCP чи статичний ведуть у TvSettings (відомого способу змінити їх з додатка немає).
 * Опитування й діагностика працюють лише поки сторінка STARTED.
 */
@Composable
internal fun SysNetworkScreen(
    nav: SettingsNavActions,
    clockText: String,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val reader = remember { NetworkDetailsReader(context) }
    val wifi = remember { WifiController(context) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var interfaces by remember { mutableStateOf<List<InterfaceDetails>>(emptyList()) }
    var networks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
    var wifiOn by remember { mutableStateOf(false) }
    var permission by remember { mutableStateOf(wifi.hasScanPermission) }
    var diag by remember { mutableStateOf(Diagnostics()) }
    var diagTick by remember { mutableIntStateOf(0) }
    var diagRunning by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<WifiNetwork?>(null) }
    var connectState by remember { mutableStateOf<WifiConnectState>(WifiConnectState.Idle) }

    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }

    LaunchedEffect(lifecycle, permission) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var round = 0
            while (true) {
                val scan = round % SCAN_EVERY == 0
                val snapshot = withContext(Dispatchers.IO) {
                    val on = wifi.enabled
                    if (on && scan) wifi.startScan()
                    Triple(reader.read(), on, if (on) wifi.networks() else emptyList())
                }
                interfaces = snapshot.first
                wifiOn = snapshot.second
                networks = snapshot.third
                round++
                delay(POLL_MS)
            }
        }
    }

    // Діагностика: при вході, при зміні адреси й за кнопкою «Перевірити знову».
    val addressKey = interfaces.firstOrNull()?.ipv4
    LaunchedEffect(lifecycle, addressKey, diagTick) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            diagRunning = true
            diag = withContext(Dispatchers.IO) { PingProbe.measure() }
            diagRunning = false
        }
    }

    val eth = interfaces.firstOrNull { it.kind == NetworkKind.Ethernet }
    val activeNow = interfaces.firstOrNull()
    val wifiLink = interfaces.firstOrNull { it.kind == NetworkKind.WiFi }

    Box(Modifier.fillMaxSize()) {
        SysPageScaffold(
            androidId = AndroidSettingsLinks.NETWORK,
            clockText = clockText,
            nav = nav,
            aside = {
                SysInfoCard(
                    label = stringResource(R.string.system_network_diag_label),
                    lines = listOf(
                        stringResource(R.string.system_network_diag_internet) to when {
                            diagRunning && !diag.checked -> stringResource(R.string.system_network_diag_checking)
                            diag.internet -> stringResource(R.string.system_network_diag_online)
                            else -> stringResource(R.string.system_network_diag_offline)
                        },
                        stringResource(R.string.system_network_diag_ping, NetworkLogic.PING_HOST) to NetworkLogic.formatLatency(diag.latencyMs).asString(),
                        "DNS" to NetworkLogic.dnsText(activeNow?.dns.orEmpty()).asString(),
                        "MAC" to NetworkLogic.maskMac(activeNow?.mac),
                    ),
                    footer = {
                        TvButton(
                            text = stringResource(if (diagRunning) R.string.system_network_diag_running else R.string.system_network_diag_again),
                            onClick = { if (!diagRunning) diagTick++ },
                            contentDescription = stringResource(R.string.system_network_diag_again_desc),
                        )
                    },
                )
                HintCard(
                    title = stringResource(R.string.system_network_cable_title),
                    paragraphs = listOf(stringResource(R.string.system_network_cable_body)),
                )
            },
        ) { first ->
            SectionList {
                item(key = "eth") {
                    SettingRow(
                        title = NetworkLogic.ethernetTitle(eth != null).asString(),
                        subtitle = NetworkLogic.ethernetSubtitle(eth?.ipv4?.firstOrNull(), eth?.linkSpeed?.asString()).asString(),
                        contentDescription = stringResource(R.string.system_network_ethernet_desc),
                        onClick = { openAndroidSetting(AndroidSettingsLinks.find(AndroidSettingsLinks.NETWORK).action) },
                        focusRequester = first,
                        trailing = { _ ->
                            StaticChip(stringResource(R.string.system_network_ethernet_chip), icon = TvIcons.ArrowUpRight)
                        },
                    )
                }
                item(key = "wifi-label") { SettingsSectionLabel("Wi-Fi") }
                item(key = "wifi-toggle") {
                    SettingToggleRow(
                        title = "Wi-Fi",
                        subtitle = stringResource(R.string.system_network_wifi_toggle_hint),
                        checked = wifiOn,
                        onCheckedChange = { on ->
                            wifiOn = on
                            if (!on) networks = emptyList()
                            scope.launch { withContext(Dispatchers.IO) { wifi.setEnabled(on) } }
                        },
                    )
                }
                if (wifiOn && wifiLink != null) {
                    // Поточне підключення з WifiManager.connectionInfo: не залежить ні від скану, ні від дозволу.
                    item(key = "wifi-status") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s),
                        ) {
                            TvText(NetworkLogic.wifiStatusTitle(wifiLink.ssid).asString(), style = TvShotTheme.typography.title, maxLines = 1)
                            TvText(
                                NetworkLogic.wifiStatusSubtitle(wifiLink.ipv4.firstOrNull(), wifiLink.level, wifiLink.linkSpeed?.asString()).asString(),
                                style = TvShotTheme.typography.meta,
                                color = TvShotTheme.colors.textMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (wifiOn && !permission) {
                    item(key = "wifi-permission") {
                        SettingRow(
                            title = stringResource(R.string.system_network_permission_title),
                            subtitle = stringResource(R.string.system_network_permission_hint),
                            onClick = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                        )
                    }
                }
                if (wifiOn && permission) {
                    if (networks.isEmpty()) {
                        item(key = "wifi-empty") {
                            TvText(
                                stringResource(R.string.system_network_scanning),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                style = TvShotTheme.typography.meta,
                                color = TvShotTheme.colors.textMuted,
                            )
                        }
                    }
                    items(networks, key = { "net-" + it.ssid }) { n ->
                        WifiRow(n) {
                            if (!n.connected) {
                                connectState = WifiConnectState.Idle
                                dialog = n
                            }
                        }
                    }
                }
                item(key = "android") {
                    SysOpenInAndroidRow(AndroidSettingsLinks.NETWORK, openAndroidSetting)
                }
            }
        }
        dialog?.let { net ->
            WifiConnectDialog(
                network = net,
                state = connectState,
                onConnect = { password ->
                    connectState = WifiConnectState.Connecting
                    scope.launch {
                        val outcome = withContext(Dispatchers.IO) { wifi.connect(net, password) }
                        when (outcome) {
                            ConnectOutcome.Connected -> {
                                dialog = null
                                diagTick++
                            }
                            ConnectOutcome.Failed -> connectState = WifiConnectState.Error(UiText.res(R.string.system_network_error_failed))
                            ConnectOutcome.Unavailable -> connectState = WifiConnectState.Error(UiText.res(R.string.system_network_error_unavailable))
                        }
                    }
                },
                onDismiss = { dialog = null },
            )
        }
    }
}

@Composable
private fun WifiRow(n: WifiNetwork, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    SettingRow(
        title = n.ssid,
        subtitle = NetworkLogic.wifiSubtitle(n).asString(),
        contentDescription = stringResource(
            R.string.system_network_wifi_row_desc,
            n.ssid,
            NetworkLogic.wifiSubtitle(n).asString(),
            stringResource(NetworkLogic.signalWordRes(n.level)),
        ),
        onClick = onClick,
        trailing = { _ ->
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(TvShotTheme.spacing.m),
            ) {
                if (n.security != WifiSecurity.Open) TvIcon(TvIcons.Lock, c.textMuted, size = 22.dp)
                TvIcon(TvIcons.wifiAtLevel(n.level), if (n.connected) c.strong else c.textMuted, size = 28.dp)
            }
        },
    )
}
