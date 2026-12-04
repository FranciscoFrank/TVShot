package com.tvshot.launcher.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider
import com.tvshot.launcher.core.system.SystemSnapshot

/** Висота стовпчиків CPU-індикатора (макет Main: 24 px). */
private val BarAreaHeight = 24.dp
private val BarWidth = 7.dp
private val BarGap = 4.dp
private val OfflineBarHeight = 4.dp

/** Ядра для CPU-індикатора: завжди [count] елементів, `null` = ядро спить (offline). */
@Immutable
internal class CpuCores(val loads: List<Float?>, val average: Float?)

internal fun cpuCores(snapshot: SystemSnapshot): CpuCores {
    val count = maxOf(snapshot.cpuCoreCount ?: 0, snapshot.cpuPerCore.size)
    val loads = List(count) { snapshot.cpuPerCore.getOrNull(it) }
    return CpuCores(loads, StatusFormat.averageLoad(loads))
}

/**
 * Рядок стану: CPU по ядрах, RAM, вільне місце, температура. Лише відображення, не фокусується,
 * центрований, між метриками вертикальні роздільники. [snapshot] `null` (ще немає даних) дає
 * прочерки.
 *
 * Вимкнене (offline) через governor `hotplug` ядро малюється коротким приглушеним стовпчиком,
 * онлайн-ядро має висоту за завантаженням.
 */
@Composable
fun StatusBar(snapshot: SystemSnapshot?, modifier: Modifier = Modifier) {
    val cores = remember(snapshot?.cpuPerCore, snapshot?.cpuCoreCount) {
        snapshot?.let(::cpuCores) ?: CpuCores(emptyList(), null)
    }
    Row(
        modifier = modifier.fillMaxWidth().height(40.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CpuMetric(cores)
        MetricDivider()
        TextMetric("RAM", StatusFormat.bytes(snapshot?.memUsedBytes) + " / " + StatusFormat.bytes(snapshot?.memTotalBytes))
        MetricDivider()
        TextMetric("ВІЛЬНО", StatusFormat.bytes(snapshot?.storageFreeBytes))
        MetricDivider()
        TextMetric("ТЕМП.", StatusFormat.celsius(snapshot?.cpuTempC))
    }
}

@Composable
private fun MetricDivider() {
    VerticalDivider(Modifier.padding(horizontal = TvShotTheme.spacing.xl).height(28.dp))
}

@Composable
private fun MetricLabel(text: String) {
    TvText(text, style = TvShotTheme.typography.label, color = TvShotTheme.colors.textMuted)
}

@Composable
private fun TextMetric(label: String, value: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$label $value" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        MetricLabel(label)
        TvText(value, style = TvShotTheme.typography.metric)
    }
}

@Composable
private fun CpuMetric(cores: CpuCores) {
    val percent = StatusFormat.percent(cores.average)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "CPU $percent" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        MetricLabel("CPU")
        TvText(percent, style = TvShotTheme.typography.metric)
        if (cores.loads.isNotEmpty()) CoreBars(cores.loads)
    }
}

/** Стовпчики малюються в draw-фазі: зміна навантаження не викликає layout. */
@Composable
private fun CoreBars(loads: List<Float?>) {
    val onlineColor = TvShotTheme.colors.mid
    val offlineColor = TvShotTheme.colors.outline
    val n = loads.size
    Canvas(Modifier.size(BarWidth * n + BarGap * (n - 1), BarAreaHeight)) {
        val w = BarWidth.toPx()
        val gap = BarGap.toPx()
        val radius = CornerRadius(2.dp.toPx())
        loads.forEachIndexed { i, load ->
            val h = if (load == null) OfflineBarHeight.toPx()
            else maxOf(OfflineBarHeight.toPx(), size.height * load.coerceIn(0f, 1f))
            drawRoundRect(
                color = if (load == null) offlineColor else onlineColor,
                topLeft = Offset(i * (w + gap), size.height - h),
                size = Size(w, h),
                cornerRadius = radius,
            )
        }
    }
}

@Preview(widthDp = 1776, heightDp = 80)
@Composable
private fun StatusBarPreview() {
    TvShotTheme {
        StatusBar(
            SystemSnapshot(
                cpuPerCore = listOf(0.23f, null, 0.6f),
                cpuCoreCount = 4,
                memUsedBytes = 530L * 1024 * 1024,
                memTotalBytes = 818L * 1024 * 1024,
                storageFreeBytes = (3.1 * 1024 * 1024 * 1024).toLong(),
                cpuTempC = 58f,
            ),
        )
    }
}
