package com.tvshot.launcher.feature.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Підказка «клавіша — дія». */
@Immutable
data class KeyHint(val key: String, val label: String)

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

/**
 * Панель підказок із клавішами миші чи клавіатури (макет MouseMode: плашка `surface`,
 * радіус 24, клавіша в рамці радіуса 8). Порожній список нічого не малює.
 */
@Composable
fun KeyHintsBar(hints: List<KeyHint>, modifier: Modifier = Modifier) {
    if (hints.isEmpty()) return
    val c = TvShotTheme.colors
    val description = hints.joinToString(", ") { "${it.key}: ${it.label}" }
    Row(
        modifier = modifier
            .semantics { contentDescription = description }
            .background(c.surface, RoundedCornerShape(24.dp))
            .padding(horizontal = 26.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        hints.forEach { h ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 34.dp)
                        .height(30.dp)
                        .border(2.dp, c.outline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TvText(h.key, style = TvShotTheme.typography.meta, color = c.text, maxLines = 1)
                }
                TvText(h.label, style = TvShotTheme.typography.meta, color = c.textMuted, maxLines = 1)
            }
        }
    }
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
