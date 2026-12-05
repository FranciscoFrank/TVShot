package com.tvshot.launcher.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp

/** Підказка «клавіша — дія» (пульт, миша чи клавіатура). */
@Immutable
data class KeyHint(val key: String, val label: String)

/** Одна підказка: клавіша в рамці радіуса 8 і підпис `textMuted` (макет ActionMenu / MouseMode / Onboarding). */
@Composable
fun KeyHintItem(hint: KeyHint, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "${hint.key}: ${hint.label}" },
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
            TvText(hint.key, style = t.meta, color = c.text, maxLines = 1)
        }
        TvText(hint.label, style = t.meta, color = c.textMuted, maxLines = 1)
    }
}

/** Ряд підказок без підкладки (підвал майстра). */
@Composable
fun KeyHintRow(hints: List<KeyHint>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        for (h in hints) KeyHintItem(h)
    }
}

/**
 * Панель підказок на плашці `surface` радіуса 24. Порожній список нічого не малює.
 */
@Composable
fun KeyHintsBar(hints: List<KeyHint>, modifier: Modifier = Modifier, compact: Boolean = false) {
    if (hints.isEmpty()) return
    KeyHintRow(
        hints = hints,
        modifier = modifier
            .background(TvShotTheme.colors.surface, RoundedCornerShape(24.dp))
            .padding(horizontal = 26.dp, vertical = if (compact) 8.dp else 14.dp),
    )
}
