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
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.design.KeyHintsBar

private val MouseHints = listOf(
    HintSpec(UiText.res(R.string.input_key_mouse_left), UiText.res(R.string.input_hint_open)),
    HintSpec(UiText.res(R.string.input_key_mouse_right), UiText.res(R.string.input_hint_action_menu)),
    HintSpec(UiText.Raw("⇕"), UiText.res(R.string.input_hint_wheel_scroll)),
    HintSpec(UiText.Raw("Esc"), UiText.res(R.string.input_hint_back)),
)

private val KeyboardHints = listOf(
    HintSpec(UiText.Raw("← ↑ → ↓"), UiText.res(R.string.input_hint_navigate)),
    HintSpec(UiText.Raw("Enter"), UiText.res(R.string.input_hint_open)),
    HintSpec(UiText.Raw("Esc"), UiText.res(R.string.input_hint_back)),
)

/** Підказки для режиму; для пульта порожньо (їх показує нижня панель LN-4). */
fun hintsFor(mode: InputMode): List<HintSpec> = when (mode) {
    InputMode.Mouse -> MouseHints
    InputMode.Keyboard -> KeyboardHints
    InputMode.Remote -> emptyList()
}

@Composable
private fun KeyHintsPreviewBody(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        Box(Modifier.fillMaxSize().background(TvShotTheme.colors.bg), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                KeyHintsBar(hintsFor(InputMode.Mouse).toKeyHints())
                KeyHintsBar(hintsFor(InputMode.Keyboard).toKeyHints())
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
