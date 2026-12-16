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
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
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
import com.tvshot.launcher.core.i18n.asString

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
                    label = "Діагностика",
                    lines = listOf(
                        "Інтернет" to when {
                            diagRunning && !diag.checked -> "перевіряємо…"
                            diag.internet -> "є"
                            else -> "немає"
                        },
                        "Пінг до ${NetworkLogic.PING_HOST}" to NetworkLogic.formatLatency(diag.latencyMs),
                        "DNS" to NetworkLogic.dnsText(activeNow?.dns.orEmpty()),
                        "MAC" to NetworkLogic.maskMac(activeNow?.mac),
                    ),
                    footer = {
                        TvButton(
                            text = if (diagRunning) "Перевіряємо…" else "Перевірити знову",
                            onClick = { if (!diagRunning) diagTick++ },
                            contentDescription = "Перевірити зв'язок знову",
                        )
                    },
                )
                HintCard(
                    title = "Кабель надійніший",
                    paragraphs = listOf("Wi-Fi приставки працює лише на 2,4 ГГц. Для 4K і довгих фільмів краще Ethernet."),
                )
            },
        ) { first ->
            SectionList {
                item(key = "eth") {
                    SettingRow(
                        title = NetworkLogic.ethernetTitle(eth != null),
                        subtitle = NetworkLogic.ethernetSubtitle(eth?.ipv4?.firstOrNull(), eth?.linkSpeed?.asString()),
                        contentDescription = "Ethernet. Тип адреси, DHCP чи статичний, змінюється в налаштуваннях Android",
                        onClick = { openAndroidSetting(AndroidSettingsLinks.find(AndroidSettingsLinks.NETWORK).action) },
                        focusRequester = first,
                        trailing = { _ ->
                            StaticChip("DHCP чи статичний: у налаштуваннях Android", icon = TvIcons.ArrowUpRight)
                        },
                    )
                }
                item(key = "wifi-label") { SettingsSectionLabel("Wi-Fi") }
                item(key = "wifi-toggle") {
                    SettingToggleRow(
                        title = "Wi-Fi",
                        subtitle = "SSV6051 · лише 2,4 ГГц",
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
                            TvText(NetworkLogic.wifiStatusTitle(wifiLink.ssid), style = TvShotTheme.typography.title, maxLines = 1)
                            TvText(
                                NetworkLogic.wifiStatusSubtitle(wifiLink.ipv4.firstOrNull(), wifiLink.level, wifiLink.linkSpeed?.asString()),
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
                            title = "Дозволити пошук мереж",
                            subtitle = "Android 6 показує список Wi-Fi лише з дозволом на місцезнаходження",
                            onClick = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                        )
                    }
                }
                if (wifiOn && permission) {
                    if (networks.isEmpty()) {
                        item(key = "wifi-empty") {
                            TvText(
                                "Шукаємо мережі…",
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
                            ConnectOutcome.Failed -> connectState = WifiConnectState.Error("Не вдалося підключитися. Перевірте пароль.")
                            ConnectOutcome.Unavailable -> connectState = WifiConnectState.Error("Система не дала змінити мережу.")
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
        subtitle = NetworkLogic.wifiSubtitle(n),
        contentDescription = "${n.ssid}, ${NetworkLogic.wifiSubtitle(n)}, ${NetworkLogic.signalWord(n.level)}",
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
