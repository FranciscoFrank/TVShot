package com.tvshot.launcher.feature.settings.system

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Рядок «назва — значення» зі стрілкою-посиланням або шевроном. [needsSignature] додає чип
 * «системний підпис»: параметр змінюється лише в збірці `system`, інакше OK веде в TvSettings.
 * [chevron] = `true`, коли OK відкриває власний вибір лаунчера, а не системний екран.
 */
@Composable
internal fun SysLinkValueRow(
    title: String,
    subtitle: String?,
    value: String,
    needsSignature: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chevron: Boolean = false,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    SettingRow(
        title = title,
        subtitle = subtitle,
        contentDescription = listOfNotNull(title, value.takeIf { it.isNotEmpty() }, subtitle).joinToString(", "),
        onClick = onClick,
        modifier = modifier,
        focusRequester = focusRequester,
        trailing = { _ ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (needsSignature) SystemSignatureChip()
                if (value.isNotEmpty()) TvText(value, style = TvShotTheme.typography.meta, color = c.textMuted)
                TvIcon(if (chevron) TvIcons.Chevron else TvIcons.ArrowUpRight, c.textMuted, size = 24.dp)
            }
        },
    )
}
