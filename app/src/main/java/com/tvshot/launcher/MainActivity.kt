package com.tvshot.launcher

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.FocusTile
import com.tvshot.launcher.core.design.HorizontalDivider
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.SettingValueRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.Toggle
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Єдина Activity лаунчера (HOME). Back на головному екрані нічого не робить (CLAUDE.md §5).
 */
class MainActivity : ComponentActivity() {
    // Тимчасово до LN-2/LN-7.5: Menu перебирає 6 комбінацій тема × акцент (без збереження).
    private var combo by mutableIntStateOf(0)
    private var animation by mutableStateOf(AnimationMode.Light)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BackHandler(enabled = true) { /* HOME: нікуди повертатися */ }
            val mode = ThemeMode.entries[combo / Accent.entries.size]
            val accent = Accent.entries[combo % Accent.entries.size]
            TvShotTheme(mode = mode, accent = accent, animationMode = animation) {
                Showcase("$mode · $accent", animation) { animation = it }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            combo = (combo + 1) % (ThemeMode.entries.size * Accent.entries.size)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

private val tileNames = listOf("Застосунки", "Медіа", "Трансляція", "Налаштування", "Системна інфо")

/** Тимчасова вітрина компонентів до LN-2: уся навігація з D-pad, стартовий фокус на першій плитці. */
@androidx.compose.runtime.Composable
private fun Showcase(themeName: String, animation: AnimationMode, onAnimation: (AnimationMode) -> Unit) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val firstTile = remember { FocusRequester() }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var chip by remember { mutableIntStateOf(0) }
    var toggles by remember { mutableStateOf(listOf(true, false, true)) }
    LaunchedEffect(Unit) { firstTile.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xl),
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TvText("12:45", style = TvShotTheme.typography.titleL)
            TvText(
                "$themeName · Menu = тема · довге OK = меню дій",
                style = TvShotTheme.typography.label,
                color = c.textMuted,
                uppercase = true,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(sp.xl), modifier = Modifier.fillMaxWidth()) {
            tileNames.forEachIndexed { i, name ->
                FocusTile(
                    title = name,
                    subtitle = "OK відкрити",
                    icon = if (i % 2 == 0) TvIcons.Grid else TvIcons.Play,
                    onClick = {},
                    onLongClick = { menuFor = name },
                    modifier = Modifier.weight(1f),
                    focusRequester = if (i == 0) firstTile else null,
                )
            }
        }
        TvText(
            menuFor?.let { "Меню дій: $it" } ?: "Меню дій: (утримуй OK на плитці)",
            style = TvShotTheme.typography.meta,
            color = c.textMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(sp.l), verticalAlignment = Alignment.CenterVertically) {
            TvButton("Відкрити", onClick = {}, primary = true)
            TvButton("Скасувати", onClick = {})
            IconButton(TvIcons.Back, "Назад", onClick = {})
            IconButton(TvIcons.Dots, "Ще", onClick = {})
            listOf("Усі", "Відео", "Музика").forEachIndexed { i, t ->
                Chip(t, selected = chip == i, onClick = { chip = i })
            }
            Toggle(toggles[0], { toggles = toggles.toMutableList().also { l -> l[0] = it } }, "Окремий перемикач")
        }
        Segmented(
            options = listOf("Повні", "Легкі", "Вимкнені"),
            selectedIndex = animation.ordinal,
            onSelect = { onAnimation(AnimationMode.entries[it]) },
            contentDescription = "Анімації",
        )
        HorizontalDivider()
        Column(verticalArrangement = Arrangement.spacedBy(sp.m)) {
            SettingToggleRow("Фонові візерунки", toggles[1], { toggles = toggles.toMutableList().also { l -> l[1] = it } }, subtitle = "Статичні, малюються один раз")
            SettingToggleRow("Показувати рядок стану", toggles[2], { toggles = toggles.toMutableList().also { l -> l[2] = it } })
            SettingValueRow("Мова", "Українська", onClick = {})
        }
    }
}
