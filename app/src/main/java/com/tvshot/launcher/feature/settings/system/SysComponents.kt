package com.tvshot.launcher.feature.settings.system

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.HorizontalDivider
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SettingsHeaderState
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SettingsScaffold
import com.tvshot.launcher.feature.settings.StaticChip

/**
 * Каркас системної сторінки блоку Android: у сайдбарі вибраний пункт [androidId]
 * (`AndroidSettingsLinks.*`), заголовок і підзаголовок беруться з нього. Сторінка дає лише
 * [aside] і [content]; перший рядок вмісту ставить `first` як стартовий фокус.
 */
@Composable
internal fun SysPageScaffold(
    androidId: String,
    clockText: String,
    nav: SettingsNavActions,
    modifier: Modifier = Modifier,
    aside: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.(first: FocusRequester) -> Unit,
) {
    SettingsScaffold(
        header = SettingsHeaderState(clockText),
        selectedSectionId = "",
        nav = nav,
        modifier = modifier,
        selectedAndroidId = androidId,
        aside = aside,
        content = content,
    )
}

/** Дрібна нефокусована мітка «системний підпис» біля пунктів, які змінюються лише в збірці `system`. */
@Composable
internal fun SystemSignatureChip(modifier: Modifier = Modifier) {
    StaticChip(stringResource(R.string.system_signature_chip), modifier)
}

/** Рядок «ключ — значення» (ключ приглушений, значення моноширинне), [divider] — лінія зверху. */
@Composable
internal fun SysKeyValue(key: String, value: String, modifier: Modifier = Modifier, divider: Boolean = true) {
    val c = TvShotTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
        if (divider) HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvText(key, style = TvShotTheme.typography.bodyS, color = c.textMuted, modifier = Modifier.padding(end = 14.dp))
            TvText(value, style = TvShotTheme.typography.meta, maxLines = 2)
        }
    }
}

/**
 * Права картка-довідка на `surface` з рамкою: мітка секції («ЗАРАЗ», «ДІАГНОСТИКА»…) і рядки
 * [SysKeyValue] з [lines]; [footer] — для кнопок чи приміток під рядками.
 */
@Composable
internal fun SysInfoCard(
    label: String,
    lines: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 26.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        SectionLabel(label, color = c.textMuted)
        lines.forEach { (k, v) -> SysKeyValue(k, v) }
        footer?.invoke(this)
    }
}

/**
 * Рядок «Відкрити в налаштуваннях Android»: запасний перехід у TvSettings для пункту
 * [androidId]; [open] — `openAndroidSetting` з AppNavHost (сам робить `resolveActivity` і фолбек).
 */
@Composable
internal fun SysOpenInAndroidRow(
    androidId: String,
    open: (action: String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    SettingRow(
        title = stringResource(R.string.system_open_android_title),
        subtitle = stringResource(R.string.system_open_android_subtitle, stringResource(AndroidSettingsLinks.find(androidId).titleRes)),
        onClick = { open(AndroidSettingsLinks.find(androidId).action) },
        modifier = modifier.height(88.dp),
        focusRequester = focusRequester,
        trailing = { _ -> TvIcon(TvIcons.ArrowUpRight, c.textMuted, size = 24.dp) },
    )
}
