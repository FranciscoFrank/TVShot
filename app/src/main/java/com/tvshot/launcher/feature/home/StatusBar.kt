package com.tvshot.launcher.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider
import com.tvshot.launcher.core.system.SystemSnapshot

// Розміри з макета Main (`<footer>`): панель 76, відступ 36, роздільник 32 з полем 34, значок 24,
// проміжок значок/підпис/значення 14, значення/суфікс 6, смуга 150×8 r4, ядра 7×24 з проміжком 4.
private val PanelHeight = 76.dp
private val PanelPadding = 36.dp
private val DividerHeight = 32.dp
private val DividerMargin = 34.dp
private val IconSize = 24.dp
private val ItemGap = 14.dp
private val ValueGap = 6.dp
private val UsageBarWidth = 150.dp
private val UsageBarHeight = 8.dp
private val CoreBarWidth = 7.dp
private val CoreBarGap = 4.dp
private val CoreAreaHeight = 24.dp
private val CoreBarMinHeight = 4.dp

/** Ядра для CPU-індикатора: завжди кількість фізичних ядер, `null` = ядро спить (offline). */
@Immutable
internal class CpuCores(val loads: List<Float?>, val average: Float?)

internal fun cpuCores(snapshot: SystemSnapshot): CpuCores {
    val count = maxOf(snapshot.cpuCoreCount ?: 0, snapshot.cpuPerCore.size)
    val loads = List(count) { snapshot.cpuPerCore.getOrNull(it) }
    return CpuCores(loads, StatusFormat.averageLoad(loads))
}

/**
 * Рядок стану (макет Main): панель з CPU по ядрах, RAM, вільним місцем і температурою; між
 * метриками вертикальні роздільники, по центру, не фокусується. [snapshot] `null` (ще немає
 * даних) дає прочерки.
 *
 * Вимкнене (offline) через governor `hotplug` ядро малюється коротким стовпчиком кольору `soft`
 * (у макеті так позначено слабко завантажене ядро), онлайн-ядро має висоту за навантаженням.
 */
@Composable
fun StatusBar(snapshot: SystemSnapshot?, modifier: Modifier = Modifier) {
    val cores = remember(snapshot?.cpuPerCore, snapshot?.cpuCoreCount) {
        snapshot?.let(::cpuCores) ?: CpuCores(emptyList(), null)
    }
    val ram = StatusFormat.valueOfTotal(snapshot?.memUsedBytes, snapshot?.memTotalBytes)
    val ramShare = StatusFormat.share(snapshot?.memUsedBytes, snapshot?.memTotalBytes)
    val disk = StatusFormat.valueOfTotal(snapshot?.storageFreeBytes, snapshot?.storageTotalBytes)
    // Смуга сховища показує частку ВІЛЬНОГО (у макеті 2,4 з 4,6 ГБ ≈ 50%).
    val diskShare = StatusFormat.share(snapshot?.storageFreeBytes, snapshot?.storageTotalBytes)
    val temp = StatusFormat.temperature(snapshot?.cpuTempC)

    val colors = TvShotTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Row(
            modifier = Modifier
                .height(PanelHeight)
                .background(colors.surface, PanelShape)
                .border(TvShotTheme.spacing.divider, colors.outline, PanelShape)
                .padding(horizontal = PanelPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CpuMetric(cores)
            MetricDivider()
            UsageMetric(StatusIcons.Memory, "RAM", ram, ramShare)
            MetricDivider()
            UsageMetric(StatusIcons.Storage, stringResource(R.string.home_status_free), disk, diskShare)
            MetricDivider()
            TemperatureMetric(temp)
        }
    }
}

private val PanelShape = RoundedCornerShape(Radii.panel)

@Composable
private fun MetricDivider() {
    VerticalDivider(Modifier.padding(horizontal = DividerMargin).height(DividerHeight))
}

@Composable
private fun MetricIcon(icon: ImageVector) {
    TvIcon(icon, TvShotTheme.colors.text, size = IconSize)
}

@Composable
private fun MetricLabel(text: String) {
    TvText(text, style = TvShotTheme.typography.label, color = TvShotTheme.colors.textMuted)
}

/** Велике значення й приглушений суфікс на одній базовій лінії. */
@Composable
private fun ValueWithSuffix(value: String, suffix: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(ValueGap)) {
        TvText(value, Modifier.alignByBaseline(), style = TvShotTheme.typography.metric)
        if (suffix.isNotEmpty()) {
            TvText(
                suffix,
                Modifier.alignByBaseline(),
                style = TvShotTheme.typography.meta,
                color = TvShotTheme.colors.textMuted,
            )
        }
    }
}

@Composable
private fun CpuMetric(cores: CpuCores) {
    val percent = StatusFormat.percent(cores.average)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "CPU $percent" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItemGap),
    ) {
        MetricIcon(StatusIcons.Cpu)
        MetricLabel("CPU")
        ValueWithSuffix(percent, "")
        if (cores.loads.isNotEmpty()) CoreBars(cores.loads)
    }
}

@Composable
private fun UsageMetric(icon: ImageVector, label: String, value: ValueOfTotal, share: Float?) {
    val amount = value.value.asString()
    val total = value.total.asString()
    val a11y = stringResource(R.string.home_status_usage_a11y, label, amount, total)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = a11y },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItemGap),
    ) {
        MetricIcon(icon)
        MetricLabel(label)
        ValueWithSuffix(amount, total)
        UsageBar(share ?: 0f)
    }
}

@Composable
private fun TemperatureMetric(temp: ValueUnit) {
    val a11y = stringResource(R.string.home_status_temp_a11y, temp.value, temp.unit)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = a11y },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItemGap),
    ) {
        MetricIcon(StatusIcons.Thermometer)
        ValueWithSuffix(temp.value, temp.unit)
    }
}

/** Смуга 150×8: трек `outline`, заповнення `mid`. Малюється в draw-фазі, без layout. */
@Composable
private fun UsageBar(share: Float) {
    val track = TvShotTheme.colors.outline
    val fill = TvShotTheme.colors.mid
    Canvas(Modifier.size(UsageBarWidth, UsageBarHeight)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, size = size, cornerRadius = r)
        val w = size.width * share.coerceIn(0f, 1f)
        if (w > 0f) drawRoundRect(fill, size = Size(w, size.height), cornerRadius = r)
    }
}

/** Стовпчики ядер малюються в draw-фазі: зміна навантаження не викликає layout. */
@Composable
private fun CoreBars(loads: List<Float?>) {
    val onlineColor = TvShotTheme.colors.mid
    val offlineColor = TvShotTheme.colors.soft
    val n = loads.size
    Canvas(Modifier.size(CoreBarWidth * n + CoreBarGap * (n - 1), CoreAreaHeight)) {
        val w = CoreBarWidth.toPx()
        val gap = CoreBarGap.toPx()
        val minH = CoreBarMinHeight.toPx()
        val radius = CornerRadius(2.dp.toPx())
        loads.forEachIndexed { i, load ->
            val h = if (load == null) minH else maxOf(minH, size.height * load.coerceIn(0f, 1f))
            drawRoundRect(
                color = if (load == null) offlineColor else onlineColor,
                topLeft = Offset(i * (w + gap), size.height - h),
                size = Size(w, h),
                cornerRadius = radius,
            )
        }
    }
}

@Preview(widthDp = 1776, heightDp = 100)
@Composable
private fun StatusBarPreview() {
    TvShotTheme {
        StatusBar(
            SystemSnapshot(
                cpuPerCore = listOf(0.23f, 0.6f, null),
                cpuCoreCount = 4,
                memUsedBytes = 528L * 1024 * 1024,
                memTotalBytes = 818L * 1024 * 1024,
                storageFreeBytes = (2.4 * 1024 * 1024 * 1024).toLong(),
                storageTotalBytes = (4.6 * 1024 * 1024 * 1024).toLong(),
                cpuTempC = 54f,
            ),
        )
    }
}
