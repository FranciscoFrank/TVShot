package com.tvshot.launcher.feature.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.KeyHintsBar

private val MouseHints = listOf(
    KeyHint("ЛКМ", "відкрити"),
    KeyHint("ПКМ", "меню дій"),
    KeyHint("⇕", "коліщатко — гортати"),
    KeyHint("Esc", "назад"),
)

private val KeyboardHints = listOf(
    KeyHint("← ↑ → ↓", "навігація"),
    KeyHint("Enter", "відкрити"),
    KeyHint("Esc", "назад"),
)

/** Підказки для режиму; для пульта порожньо (їх показує нижня панель LN-4). */
fun hintsFor(mode: InputMode): List<KeyHint> = when (mode) {
    InputMode.Mouse -> MouseHints
    InputMode.Keyboard -> KeyboardHints
    InputMode.Remote -> emptyList()
}

@Composable
private fun KeyHintsPreviewBody(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        Box(Modifier.fillMaxSize().background(TvShotTheme.colors.bg), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                KeyHintsBar(hintsFor(InputMode.Mouse))
                KeyHintsBar(hintsFor(InputMode.Keyboard))
            }
        }
    }
}

@Preview(name = "KeyHints light", widthDp = 1920, heightDp = 1080)
@Composable
private fun KeyHintsLightPreview() = KeyHintsPreviewBody(ThemeMode.Light)

@Preview(name = "KeyHints dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun KeyHintsDarkPreview() = KeyHintsPreviewBody(ThemeMode.Dark)
