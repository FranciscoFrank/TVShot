package com.tvshot.launcher.feature.cast.miracast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.HorizontalDivider
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.KeyHintRow
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.ToggleSwitch
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus

/** Одна картка «Як підключитися»: платформа, протокол і кроки (макет Miracast). */
private class HowTo(val title: String, val protocol: String, val icon: ImageVector, val steps: List<String>)

private fun howToCards(name: String, airScreen: Boolean): List<HowTo> = listOf(
    HowTo(
        "Android", "Miracast · «Трансляція екрана»", TvIcons.Phone,
        listOf("Шторка → «Трансляція» або Smart View", "Оберіть «$name»"),
    ),
    HowTo("Windows", "Miracast · Win + K", TvIcons.Laptop, listOf("Натисніть Win + K", "Оберіть «$name»")),
    HowTo(
        "iPhone / iPad", "Miracast не підтримує", TvIcons.Phone,
        if (airScreen) listOf("Використайте AirPlay — «Повтор екрана»") else listOf("Приймача AirPlay на приставці немає"),
    ),
)

/**
 * Екран очікування Miracast (LN-11.7, макет Miracast). Без стану, крім прапорців діалогів.
 * Стартовий фокус на головній кнопці; ↓ веде в ряд налаштувань, → до «Відкрити AirScreen».
 * Back закриває діалог, а без діалогу викликає [MiracastWaitingActions.onBack].
 */
@Composable
fun MiracastWaitingScreen(
    state: MiracastWaitingState,
    actions: MiracastWaitingActions,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val primary = remember { FocusRequester() }
    val firstSetting = remember { FocusRequester() }
    val airScreen = remember { FocusRequester() }
    val trustedTile = remember { FocusRequester() }
    var renaming by remember { mutableStateOf(false) }
    var showTrusted by remember { mutableStateOf(false) }
    // Куди повернути фокус після діалогу: інакше він падає на «Назад» у заголовку.
    var returnTo by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(returnTo) { returnTo?.let { runCatching { it.requestFocus() }; returnTo = null } }
    val wifiOff = state.readiness == MiracastReadiness.WifiOff
    LaunchedEffect(Unit) { primary.requestInitialFocus() }
    BackHandler(onBack = actions.onBack)

    Box(modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            ScreenHeader(title = "Miracast", onBack = actions.onBack) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoPill("Wi-Fi Direct", TvIcons.Link)
                    InfoPill(state.network, TvIcons.Home)
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                MainCard(
                    state, wifiOff, primary, firstSetting,
                    if (state.airScreenInstalled) airScreen else null,
                    onPrimary = {
                        when (state.readiness) {
                            MiracastReadiness.Off -> actions.onToggleReceive()
                            MiracastReadiness.WifiOff -> actions.onEnableWifi()
                            else -> renaming = true
                        }
                    },
                    onTurnOff = { actions.onToggleReceive(); returnTo = primary },
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                HowToColumn(state, airScreen, actions.onOpenAirScreen)
            }
            SettingsRow(
                state.prefs, firstSetting, primary, trustedTile,
                onConfirm = actions.onToggleConfirm,
                onTrusted = { showTrusted = true },
                onAfter = actions.onToggleAfter,
                onKeepScreen = actions.onToggleKeepScreenOn,
            )
            Footer(state.readiness, state.airScreenInstalled)
        }
        if (renaming) {
            RenameDialog(
                current = state.deviceName,
                onSave = { actions.onRename(it); renaming = false; returnTo = primary },
                onDismiss = { renaming = false; returnTo = primary },
            )
        }
        if (showTrusted) {
            TrustedDialog(state.prefs.trusted, actions.onRemoveTrusted) { showTrusted = false; returnTo = trustedTile }
        }
    }
}

@Composable
private fun InfoPill(text: String, icon: ImageVector) {
    val c = TvShotTheme.colors
    Row(
        Modifier.height(48.dp).background(c.surfaceMuted, RoundedCornerShape(PillRadius)).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TvIcon(icon, c.text, size = 22.dp)
        TvText(text, style = TvShotTheme.typography.bodyXS, maxLines = 1)
    }
}

@Composable
private fun MainCard(
    state: MiracastWaitingState,
    wifiOff: Boolean,
    primary: FocusRequester,
    down: FocusRequester,
    right: FocusRequester?,
    onPrimary: () -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(36.dp)
    val secondary = remember { FocusRequester() }
    Row(
        modifier
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(44.dp),
    ) {
        ArcsIllustration()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            ReadinessPill(state.readiness)
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                SectionLabel("Назва для телефонів і ноутбуків")
                TvText(
                    state.deviceName,
                    style = t.displayL,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val off = state.readiness == MiracastReadiness.Off
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvButton(
                    text = primaryLabel(state.readiness),
                    onClick = onPrimary,
                    primary = true,
                    leadingIcon = when {
                        off -> TvIcons.Cast
                        wifiOff -> TvIcons.WiFi
                        else -> TvIcons.Pencil
                    },
                    focusRequester = primary,
                    modifier = Modifier.focusProperties {
                        this.down = down
                        this.right = if (!off) secondary else right ?: FocusRequester.Default
                    },
                )
                if (off) {
                    TvText(
                        "поки прийом вимкнено, телефони приставку не бачать",
                        style = t.metaS,
                        color = c.textMuted,
                        modifier = Modifier.padding(start = 12.dp).weight(1f, fill = false),
                    )
                } else {
                    TvButton(
                        text = "Вимкнути прийом",
                        onClick = onTurnOff,
                        focusRequester = secondary,
                        modifier = Modifier.focusProperties {
                            this.down = down
                            if (right != null) this.right = right
                        },
                    )
                }
            }
            if (wifiOff) TvText("Wi-Fi Direct працює лише з увімкненим Wi-Fi", style = t.metaS, color = c.textMuted)
            HorizontalDivider()
            StatsRow(state.prefs.confirm)
            if (state.note != null) TvText(state.note, style = t.meta, color = c.textMuted)
        }
    }
}

/** Головна кнопка картки: увімкнути прийом, увімкнути Wi-Fi або перейменувати. */
internal fun primaryLabel(readiness: MiracastReadiness): String = when (readiness) {
    MiracastReadiness.Off -> "Увімкнути прийом"
    MiracastReadiness.WifiOff -> "Увімкнути Wi-Fi"
    else -> "Перейменувати"
}

@Composable
private fun StatsRow(confirm: MiracastConfirm) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Stat("1080p · 30", "якість")
        Stat("ПРИСТАВКА", "звук")
        Stat(if (confirm == MiracastConfirm.Ask) "ПИТАТИ" else "НЕ ПИТАТИ", "підтвердження")
        Stat("2,4 ГГц", "Wi-Fi Direct")
    }
}

@Composable
private fun Stat(value: String, caption: String) {
    val t = TvShotTheme.typography
    Column(
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        TvText(value, style = t.metric, maxLines = 1)
        TvText(caption, style = t.metaS, color = TvShotTheme.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun ReadinessPill(readiness: MiracastReadiness) {
    val c = TvShotTheme.colors
    val (label, bad) = when (readiness) {
        MiracastReadiness.Off -> "Прийом вимкнено" to false
        MiracastReadiness.Ready -> "Готово до підключення" to false
        MiracastReadiness.Starting -> "Запуск…" to false
        MiracastReadiness.WifiOff -> "Wi-Fi вимкнено" to true
        MiracastReadiness.Unsupported -> "Недоступно на цій прошивці" to true
    }
    // Вимкнений прийом — не помилка: сіра крапка без акценту.
    val idle = readiness == MiracastReadiness.Off
    val dot = when {
        bad -> c.error
        idle -> c.textMuted
        else -> c.mid
    }
    Row(
        Modifier.background(c.surfaceMuted, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Крапка 10 dp з ореолом 5 dp (макет: box-shadow 0 0 0 5px).
        Box(Modifier.size(20.dp).background((if (bad) c.error else if (idle) c.outline else c.soft).copy(alpha = 0.35f), CircleShape), Alignment.Center) {
            Box(Modifier.size(10.dp).background(dot, CircleShape))
        }
        TvText(label, style = TvShotTheme.typography.label, color = if (bad) c.error else c.text, uppercase = true, maxLines = 1)
    }
}

/** Концентричні дуги над «екраном»: малюються один раз, без анімації (макет 400×320 → 300×240). */
@Composable
private fun ArcsIllustration() {
    val c = TvShotTheme.colors
    Canvas(Modifier.size(300.dp, 240.dp)) {
        val k = size.width / 400f
        fun arc(radius: Float, color: Color, width: Float, dashed: Boolean = false) {
            val r = radius * k
            val cx = 200f * k
            val cy = 300f * k
            val path = androidx.compose.ui.graphics.Path().apply {
                arcTo(
                    androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r),
                    180f, 180f, true,
                )
            }
            drawPath(
                path,
                color,
                style = Stroke(
                    width * k,
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2f * k, 14f * k)) else null,
                ),
            )
        }
        arc(70f, c.strong, 6f)
        arc(115f, c.mid, 5f)
        arc(160f, c.soft, 4f)
        arc(205f, c.soft, 3f, dashed = true)
        drawRoundRect(c.strong, Offset(150f * k, 262f * k), Size(100f * k, 58f * k), androidx.compose.ui.geometry.CornerRadius(10f * k))
        drawRoundRect(c.mid, Offset(160f * k, 272f * k), Size(80f * k, 38f * k), androidx.compose.ui.geometry.CornerRadius(5f * k))
    }
}

@Composable
private fun HowToColumn(state: MiracastWaitingState, airScreen: FocusRequester, onOpenAirScreen: () -> Unit) {
    Column(Modifier.width(600.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionLabel("Як підключитися")
        val cards = howToCards(state.deviceName, state.airScreenInstalled)
        cards.forEachIndexed { i, card ->
            val last = i == cards.lastIndex
            HowToCard(card, numbered = !last || state.airScreenInstalled) {
                if (last && state.airScreenInstalled) {
                    TvButton(
                        text = "Відкрити AirScreen",
                        onClick = onOpenAirScreen,
                        leadingIcon = TvIcons.Cast,
                        focusRequester = airScreen,
                    )
                }
            }
        }
    }
}

@Composable
private fun HowToCard(card: HowTo, numbered: Boolean, extra: @Composable () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.card)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 28.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).background(c.surfaceMuted, RoundedCornerShape(15.dp)), Alignment.Center) {
                TvIcon(card.icon, c.text, size = 24.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                TvText(card.title, style = t.heading, maxLines = 1)
                TvText(card.protocol, style = t.metaS, color = c.textMuted, maxLines = 1)
            }
        }
        card.steps.forEachIndexed { i, step ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (numbered) {
                    Box(Modifier.size(30.dp).background(c.surfaceMuted, CircleShape), Alignment.Center) {
                        TvText("${i + 1}", style = t.metricS)
                    }
                }
                TvText(step, style = t.bodyS, modifier = Modifier.weight(1f))
            }
        }
        extra()
    }
}

@Composable
private fun SettingsRow(
    prefs: MiracastPrefs,
    first: FocusRequester,
    up: FocusRequester,
    trustedFocus: FocusRequester,
    onConfirm: () -> Unit,
    onTrusted: () -> Unit,
    onAfter: () -> Unit,
    onKeepScreen: () -> Unit,
) {
    val t = TvShotTheme.typography
    val ask = prefs.confirm == MiracastConfirm.Ask
    val home = prefs.after == MiracastAfter.Home
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val up2 = Modifier.focusProperties { this.up = up }
        SettingTile("Підтвердження", "незнайомі пристрої", onConfirm, Modifier.weight(1f).then(up2),
            "Підтвердження: ${if (ask) "питати" else "не питати"}", first) {
            TvText(if (ask) "Питати ›" else "Не питати ›", style = t.meta, maxLines = 1)
        }
        SettingTile("Довірені пристрої", "підключаються без запиту", onTrusted, Modifier.weight(1f).then(up2),
            "Довірені пристрої: ${prefs.trusted.size}", trustedFocus) {
            TvText("${prefs.trusted.size} ›", style = t.meta, maxLines = 1)
        }
        SettingTile("Після завершення", "куди повернутися", onAfter, Modifier.weight(1f).then(up2),
            "Після завершення: ${if (home) "на головний" else "сюди"}") {
            TvText(if (home) "На головний ›" else "Сюди ›", style = t.meta, maxLines = 1)
        }
        SettingTile(
            "Тримати екран", "не вмикати заставку", onKeepScreen,
            Modifier.weight(1f).then(up2).semantics { stateDescription = if (prefs.keepScreenOn) "Увімкнено" else "Вимкнено" },
            "Тримати екран", role = Role.Switch,
        ) { ToggleSwitch(prefs.keepScreenOn) }
    }
}

@Composable
private fun SettingTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier,
    description: String,
    requester: FocusRequester? = null,
    role: Role = Role.Button,
    trailing: @Composable () -> Unit,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = modifier.height(84.dp),
        radius = Radii.settingRow,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        role = role,
        focusRequester = requester,
        contentAlignment = Alignment.CenterStart,
    ) { _ ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvText(title, style = TvShotTheme.typography.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(subtitle, style = TvShotTheme.typography.metaS, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.padding(start = 12.dp)) { trailing() }
        }
    }
}

@Composable
private fun Footer(readiness: MiracastReadiness, airScreen: Boolean) {
    val c = TvShotTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        KeyHintRow(
            listOf(
                KeyHint("OK", primaryLabel(readiness).replaceFirstChar { it.lowercase() }),
                KeyHint("↓", "налаштування"),
                KeyHint("→", "інструкції").takeIf { airScreen },
                KeyHint("Back", "назад"),
            ).filterNotNull(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvIcon(TvIcons.WiFi, c.textMuted, size = 20.dp)
            TvText(
                "Wi-Fi лишається ввімкненим навіть на Ethernet — через нього йде Wi-Fi Direct",
                style = TvShotTheme.typography.metaS,
                color = c.textMuted,
                maxLines = 1,
            )
        }
    }
}

internal fun fakeMiracastState(readiness: MiracastReadiness = MiracastReadiness.Ready) = MiracastWaitingState(
    readiness = readiness,
    deviceName = "MXQ Pro · вітальня",
    network = "Ethernet · онлайн",
    prefs = MiracastPrefs(
        trusted = listOf(TrustedDevice("aa:bb:cc:dd:ee:01", "Galaxy S23"), TrustedDevice("aa:bb:cc:dd:ee:02", "Ноутбук Олі")),
    ),
    airScreenInstalled = true,
)

private val noActions = MiracastWaitingActions({}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview(name = "Miracast light", widthDp = 1920, heightDp = 1080)
@Composable
private fun MiracastLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { MiracastWaitingScreen(fakeMiracastState(), noActions) }
}

@Preview(name = "Miracast dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun MiracastDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { MiracastWaitingScreen(fakeMiracastState(MiracastReadiness.WifiOff), noActions) }
}
