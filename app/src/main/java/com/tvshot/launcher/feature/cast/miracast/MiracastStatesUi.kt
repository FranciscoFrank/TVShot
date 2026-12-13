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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.KeyHintRow
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus

/**
 * Запит на підключення (макет MiracastStates, стан 1): поверх системного діалогу, фокус на
 * «Прийняти». [secondsLeft] — до автоматичної відмови.
 */
@Composable
internal fun MiracastRequestCard(
    name: String,
    secondsLeft: Int,
    trust: Boolean,
    onTrust: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val accept = remember { FocusRequester() }
    LaunchedEffect(Unit) { accept.requestInitialFocus() }
    Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = 1100.dp)
                .background(c.surface, RoundedCornerShape(Radii.panel))
                .border(2.dp, c.outline, RoundedCornerShape(Radii.panel))
                .padding(44.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                SectionLabel("Запит на підключення")
                Box(Modifier.padding(start = 24.dp)) {
                    Chip(if (trust) "буде довірений" else "незнайомий пристрій")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                IconTile(TvIcons.Phone, c.strong, c.onStrong)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TvText("$name хоче показати екран", style = t.headline, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvButton("Прийняти", onAccept, primary = true, leadingIcon = TvIcons.Check, focusRequester = accept)
                        TvButton("Відхилити", onDecline)
                        TvText(
                            MiracastRequestLogic.countdown(secondsLeft),
                            style = t.metaS,
                            color = c.textMuted,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    TrustRow(trust, onTrust)
                }
            }
            KeyHintRow(listOf(KeyHint("OK", "вибрати"), KeyHint("Back", "відхилити")))
        }
    }
}

@Composable
private fun TrustRow(checked: Boolean, onToggle: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onToggle,
        contentDescription = "Довіряти цьому пристрою",
        modifier = Modifier.height(48.dp).semantics { stateDescription = if (checked) "Увімкнено" else "Вимкнено" },
        radius = 14.dp,
        scale = 1f,
        restColor = c.surface,
        focusedColor = c.surfaceMuted,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        role = Role.Checkbox,
        contentAlignment = Alignment.CenterStart,
    ) { _ ->
        Row(
            Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val shape = RoundedCornerShape(7.dp)
            Box(
                Modifier
                    .size(26.dp)
                    .background(if (checked) c.mid else c.surface, shape)
                    .border(2.dp, if (checked) c.mid else c.outline, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) TvIcon(TvIcons.Check, c.surface, size = 18.dp)
            }
            TvText("Довіряти цьому пристрою", style = TvShotTheme.typography.bodyS)
        }
    }
}

/**
 * Підключення (стан 2): назва, «підключається…» і три кроки. Кроки змінюються без анімації розміру.
 */
@Composable
internal fun MiracastConnectingScreen(name: String, step: MiracastStep) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(48.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.widthIn(max = 640.dp)) {
                    TvText(name, style = t.displayL, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TvText("підключається…", style = t.body, color = c.textMuted)
                }
                Box(Modifier.width(2.dp).height(170.dp).background(c.outline))
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    StepRow("Wi-Fi Direct", MiracastStep.WifiDirect, step)
                    StepRow("Узгодження RTSP", MiracastStep.Rtsp, step)
                    StepRow("Перший кадр", MiracastStep.FirstFrame, step)
                }
            }
            KeyHintRow(listOf(KeyHint("Back", "скасувати")))
        }
    }
}

@Composable
private fun StepRow(label: String, me: MiracastStep, current: MiracastStep) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val done = me.ordinal < current.ordinal
    val active = me == current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        when {
            done -> Box(Modifier.size(34.dp).background(c.mid, CircleShape), Alignment.Center) {
                TvIcon(TvIcons.Check, c.surface, size = 18.dp)
            }
            // Активний крок — статичне кільце з «розривом» (без анімації: CPU в спокої повільний).
            active -> Canvas(Modifier.size(34.dp)) {
                val w = 4.dp.toPx()
                drawArc(c.outline, 0f, 360f, false, style = Stroke(w))
                drawArc(c.mid, -90f, 270f, false, style = Stroke(w, cap = StrokeCap.Round))
            }
            else -> Box(Modifier.size(34.dp).border(2.dp, c.outline, CircleShape))
        }
        TvText(
            label,
            style = if (active) t.bodyStrong else t.body,
            color = if (done || active) c.text else c.textMuted,
        )
    }
}

/**
 * Зв'язок втрачено (стан 4): причина людською мовою, «Чекати знову» з фокусом і «На головний».
 * Автоматичне повернення через 10 с робить [MiracastActivity].
 */
@Composable
internal fun MiracastLostScreen(title: String, reason: String, onRetry: () -> Unit, onHome: () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val retry = remember { FocusRequester() }
    LaunchedEffect(Unit) { retry.requestInitialFocus() }
    BackHandler(onBack = onRetry)
    Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            IconTile(TvIcons.WiFiOff, c.surfaceMuted, c.error)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.widthIn(max = 1000.dp)) {
                TvText(title, style = t.headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(reason, style = t.body, color = c.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                    TvButton("Чекати знову", onRetry, primary = true, focusRequester = retry)
                    TvButton("На головний", onHome, leadingIcon = TvIcons.Home)
                }
                TvText(
                    "Без дії за ${MiracastRequestLogic.LOST_AUTO_RETURN_S} секунд — назад в очікування",
                    style = t.metaS,
                    color = c.textMuted,
                )
            }
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Box(Modifier.size(112.dp).background(bg, RoundedCornerShape(30.dp)), Alignment.Center) {
        TvIcon(icon, fg, size = 52.dp)
    }
}

@Composable
private fun Chip(text: String) {
    TvText(
        text,
        style = TvShotTheme.typography.metaS,
        maxLines = 1,
        modifier = Modifier
            .background(TvShotTheme.colors.surfaceMuted, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Preview(name = "Miracast request", widthDp = 1920, heightDp = 1080)
@Composable
private fun RequestPreview() {
    TvShotTheme(mode = ThemeMode.Light) { MiracastRequestCard("Pixel 8", 27, false, {}, {}, {}) }
}

@Preview(name = "Miracast connecting", widthDp = 1920, heightDp = 1080)
@Composable
private fun ConnectingPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { MiracastConnectingScreen("Pixel 8", MiracastStep.Rtsp) }
}

@Preview(name = "Miracast lost", widthDp = 1920, heightDp = 1080)
@Composable
private fun LostPreview() {
    TvShotTheme(mode = ThemeMode.Light) {
        MiracastLostScreen("Pixel 8 відключився", MiracastRequestLogic.lostReason(MiracastEnd.LinkLost), {}, {})
    }
}
