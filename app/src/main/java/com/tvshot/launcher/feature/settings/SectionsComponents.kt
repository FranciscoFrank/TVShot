package com.tvshot.launcher.feature.settings

import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.MoreBelowCue
import com.tvshot.launcher.core.design.MoreBelowReserve
import com.tvshot.launcher.core.design.MoreAboveReserve
import com.tvshot.launcher.core.design.scrollShadeColor
import com.tvshot.launcher.core.design.scrollShade
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Прокручуваний вміст розділу. Відступи 8 dp залишають місце для кільця фокуса, яке
 * виходить за межі рядка; ключі потрібні, щоб фокус не губився при оновленні списку.
 * [EdgeFocusScroll] прокручує рядок так, щоб і кільце (9 dp за межами рядка) лишалося видимим:
 * інакше останній рядок упирається в низ списку, а кільце ховається під підказку кнопок.
 * Унизу тінь [scrollShade], поки є що гортати (LN-25.15); поле знизу більше, щоб рядок у фокусі
 * не ховався під неї.
 */
@Composable
internal fun SectionList(
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    val shade = scrollShadeColor()
    EdgeFocusScroll(margin = MoreAboveReserve, endMargin = MoreBelowReserve) {
        Box(modifier.fillMaxWidth()) {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize().scrollShade(shade, { state.canScrollBackward }, { state.canScrollForward }),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
                content = content,
            )
            MoreBelowCue(state)
        }
    }
}

/** Мітка секції зі відступами списку налаштувань (над нею більший проміжок). */
@Composable
internal fun SettingsSectionLabel(text: String, modifier: Modifier = Modifier) {
    SectionLabel(
        text,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = TvShotTheme.spacing.m, bottom = 2.dp),
    )
}

/** Нефокусований чип-довідка на `surfaceMuted` (макет Backup: «тема й акцент»). */
@Composable
internal fun StaticChip(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = TvShotTheme.colors
    Row(
        modifier = modifier
            .height(40.dp)
            .background(c.surfaceMuted, RoundedCornerShape(12.dp))
            .padding(horizontal = TvShotTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s),
    ) {
        if (icon != null) TvIcon(icon, c.text, size = 16.dp)
        TvText(text, style = TvShotTheme.typography.bodyXS, maxLines = 1)
    }
}

/** Картка-контейнер без фокуса: surface з рамкою outline. */
@Composable
internal fun OutlinedCard(
    modifier: Modifier = Modifier,
    radius: Int = 24,
    content: @Composable () -> Unit,
) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape),
    ) { content() }
}

/** Кнопка «−» / «+» кроку. */
@Composable
private fun StepButton(text: String, description: String, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = Modifier.width(56.dp).height(42.dp),
        radius = Radii.chip,
        scale = 1f,
        restColor = c.surfaceMuted,
        restBorder = null,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        TvText(
            text,
            style = TvShotTheme.typography.title,
            color = if (focused) c.onStrong else c.text,
        )
    }
}

/** Рядок «назва — [−] значення [+]»: ←/→ вибирають кнопку, OK змінює на один крок. */
@Composable
internal fun StepperRow(
    title: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusWithinRow(modifier, minHeight = 80.dp) {
        TvText(title, style = TvShotTheme.typography.title)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
        ) {
            StepButton("−", stringResource(R.string.settings_stepper_earlier, title), onMinus)
            TvText(
                value,
                modifier = Modifier.width(88.dp),
                style = TvShotTheme.typography.metric,
                color = TvShotTheme.colors.text,
            )
            StepButton("+", stringResource(R.string.settings_stepper_later, title), onPlus)
        }
    }
}

/** Фокусований рядок-кнопка з «основним» заголовком (рядки файлів, застосунків). */
@Composable
internal fun SelectableRow(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    minHeight: Int = 72,
    role: Role = Role.Button,
    focusRequester: FocusRequester? = null,
    content: @Composable (focused: Boolean) -> Unit,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight.dp),
        radius = Radii.settingRow,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        role = role,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = TvShotTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) { content(focused) }
    }
}



