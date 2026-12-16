package com.tvshot.launcher.feature.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.KeyHintsBar
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.feature.home.FakeHomeBody
import com.tvshot.launcher.feature.home.HomeBackground
import com.tvshot.launcher.feature.home.HomeLayoutSpec

/**
 * Демо макета MouseMode: звичайний головний екран з вигаданими даними, перша плитка
 * сфокусована наведенням, зверху тост, знизу підказки, поверх усього курсор-кільце.
 * Лише для прев'ю й ручної перевірки; у застосунку частини збирає HomeScreen.
 */
@Composable
internal fun MouseModeDemo(
    mode: InputMode,
    noticeVisible: Boolean,
    cursorKind: CursorKind,
    cursorPosition: Offset,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val requester = remember { FocusRequester() }
    // Прев'ю в Studio (інтерактивне) і на пристрої: імітуємо наведення на першу плитку.
    LaunchedEffect(Unit) { requester.requestInitialFocus() }
    val cursor = remember(cursorPosition) { { cursorPosition } }
    Box(modifier.fillMaxSize().background(c.bg)) {
        HomeBackground(enabled = true)
        FakeHomeBody(
            spec = HomeLayoutSpec.Normal,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 72.dp, end = 72.dp, top = 56.dp + 88.dp + 40.dp),
            firstPinnedFocus = requester,
            firstPinnedModifier = Modifier.hoverFocus(requester),
        )
        MouseConnectedNotice(
            visible = noticeVisible,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 164.dp),
        )
        KeyHintsBar(
            hints = hintsFor(mode).toKeyHints(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp),
        )
        if (mode.showsCursor) CursorDot(cursorKind, cursor)
    }
}

@Composable
private fun MouseDemoPreview(theme: ThemeMode, mode: InputMode, kind: CursorKind) {
    TvShotTheme(mode = theme) {
        MouseModeDemo(
            mode = mode,
            noticeVisible = mode == InputMode.Mouse,
            cursorKind = kind,
            cursorPosition = Offset(300f, 400f),
        )
    }
}

@Preview(name = "Mouse light", widthDp = 1920, heightDp = 1080)
@Composable
private fun MouseLightPreview() = MouseDemoPreview(ThemeMode.Light, InputMode.Mouse, CursorKind.OverButton)

@Preview(name = "Mouse dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun MouseDarkPreview() = MouseDemoPreview(ThemeMode.Dark, InputMode.Mouse, CursorKind.OverButton)

@Preview(name = "Keyboard light", widthDp = 1920, heightDp = 1080)
@Composable
private fun KeyboardLightPreview() = MouseDemoPreview(ThemeMode.Light, InputMode.Keyboard, CursorKind.Normal)

@Preview(name = "Keyboard dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun KeyboardDarkPreview() = MouseDemoPreview(ThemeMode.Dark, InputMode.Keyboard, CursorKind.Normal)
