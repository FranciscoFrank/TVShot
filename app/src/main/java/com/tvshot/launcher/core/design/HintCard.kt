package com.tvshot.launcher.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R

/** Картка-підказка на `strong` (макет: «ПІДКАЗКА»). [footer] для фокусованих посилань. */
@Composable
fun HintCard(
    title: String,
    paragraphs: List<String>,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(26.dp))
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l),
    ) {
        SectionLabel(stringResource(R.string.core_hint_label), color = c.onStrongMuted)
        TvText(title, style = t.heading, color = c.onStrong)
        for (p in paragraphs) {
            TvText(p, style = t.bodyS.copy(lineHeight = 27.sp), color = c.onStrongMuted)
        }
        footer?.invoke(this)
    }
}
