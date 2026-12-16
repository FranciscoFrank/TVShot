package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.alerts.AlertArea
import com.tvshot.launcher.core.data.alerts.AlertRegionTree
import com.tvshot.launcher.core.data.alerts.AlertSelection
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class IslandSettingsUiState(
    val header: SettingsHeaderState,
    /** Вибрана місцевість тривог («Луцький р-н»); `null` — тривоги не показуються. */
    val alertsPlace: String?,
    /** Під'єднана станція; `null` — не під'єднано. */
    val ecoflowSerial: String?,
)

/** Підписи рядків розділу. Чиста логіка. */
internal object IslandSubtitles {
    fun alerts(place: String?): UiText = place?.let { UiText.Raw(it) } ?: UiText.res(R.string.settings_island_alerts_off)

    fun ecoflow(serial: String?): UiText =
        if (serial != null) UiText.res(R.string.settings_island_ecoflow_serial, serial) else UiText.res(R.string.settings_island_ecoflow_none)
}

/**
 * «Острівець» (LN-25.14): усе, що показує плашка збоку головного екрана. Кожне джерело має власний
 * екран; тут лише вхід до них і короткий стан. Відключення світла (LN-25.4) додасться сюди ж.
 */
@Composable
fun IslandSettingsScreen(
    state: IslandSettingsUiState,
    nav: SettingsNavActions,
    onOpenAlerts: () -> Unit,
    onOpenEcoFlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.ISLAND,
        nav = nav,
        modifier = modifier,
        aside = {
            HintCard(
                title = stringResource(R.string.settings_section_island_title),
                paragraphs = listOf(
                    stringResource(R.string.settings_island_hint_what),
                    stringResource(R.string.settings_island_hint_remote),
                ),
            )
        },
    ) { first ->
        SectionList(Modifier.weight(1f)) {
            item(key = "alerts") {
                SettingRow(
                    title = stringResource(R.string.settings_island_alerts),
                    subtitle = IslandSubtitles.alerts(state.alertsPlace).asString(),
                    onClick = onOpenAlerts,
                    focusRequester = first,
                )
            }
            item(key = "ecoflow") {
                SettingRow(
                    title = stringResource(R.string.settings_island_ecoflow),
                    subtitle = IslandSubtitles.ecoflow(state.ecoflowSerial).asString(),
                    onClick = onOpenEcoFlow,
                )
            }
        }
    }
}

/** Розділ на справжніх даних: назва місцевості береться з дерева регіонів (asset, на IO). */
@Composable
internal fun IslandSettingsEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    onOpenAlerts: () -> Unit,
    onOpenEcoFlow: () -> Unit,
) {
    val selection by graph.alertsStore.selection.collectAsStateWithLifecycle(initialValue = null)
    val account by graph.ecoflowStore.account.collectAsStateWithLifecycle(initialValue = null)
    val place by produceState<String?>(null, selection) {
        value = selection?.let { placeOf(graph, it) }
    }
    IslandSettingsScreen(
        state = IslandSettingsUiState(SettingsHeaderState(clockText), place, account?.serialNumber),
        nav = nav,
        onOpenAlerts = onOpenAlerts,
        onOpenEcoFlow = onOpenEcoFlow,
    )
}

private suspend fun placeOf(graph: AppGraph, selection: AlertSelection): String? =
    withContext(Dispatchers.IO) {
        try {
            val tree = AlertRegionTree.parse(graph.readAlertRegions(), withCommunities = false)
            AlertArea.of(tree, selection)?.shortLabel
        } catch (e: Exception) { // asset недоступний: просто без назви
            null
        }
    }


@Preview(name = "IslandSettings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun IslandSettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) {
        IslandSettingsScreen(
            IslandSettingsUiState(SettingsHeaderState("21:40"), "Луцький р-н", "R331ZEB4ZE123456"),
            demoNav(), {}, {},
        )
    }
}
