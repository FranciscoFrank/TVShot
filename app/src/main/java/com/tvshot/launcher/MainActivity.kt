package com.tvshot.launcher

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Єдина Activity лаунчера (HOME). Back на головному екрані нічого не робить (CLAUDE.md §5).
 */
class MainActivity : ComponentActivity() {
    // Тимчасово до LN-2/LN-7.5: Menu перебирає 6 комбінацій тема × акцент (без збереження).
    private var combo by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BackHandler(enabled = true) { /* HOME: нікуди повертатися */ }
            val mode = ThemeMode.entries[combo / Accent.entries.size]
            val accent = Accent.entries[combo % Accent.entries.size]
            TvShotTheme(mode = mode, accent = accent) {
                val colors = TvShotTheme.colors
                val type = TvShotTheme.typography
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.bg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        TvShotTheme.spacing.stackGap,
                        Alignment.CenterVertically,
                    ),
                ) {
                    TvText("12:45", style = type.clock)
                    TvText(
                        "Головне · $mode · $accent",
                        style = type.label,
                        color = colors.textMuted,
                        uppercase = true,
                    )
                    TvText("Ґанок, їжак, єдність: Fixel 400", style = type.body)
                    TvText("CPU 23% · RAM 412 MB", style = type.metric, color = colors.textMuted)
                    // Зразок сфокусованої плитки: strong + onStrong + кільце soft.
                    Column(
                        modifier = Modifier
                            .padding(top = TvShotTheme.spacing.xl)
                            .border(Focus.ringWidth, colors.soft, TvShotTheme.shapes.tileLarge)
                            .padding(Focus.ringGap)
                            .clip(TvShotTheme.shapes.tileLarge)
                            .background(colors.strong)
                            .padding(TvShotTheme.spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGapLarge),
                    ) {
                        TvText("Фокусована плитка", style = type.title, color = colors.onStrong)
                        TvText("Підпис на strong", style = type.meta, color = colors.onStrongMuted)
                    }
                }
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
