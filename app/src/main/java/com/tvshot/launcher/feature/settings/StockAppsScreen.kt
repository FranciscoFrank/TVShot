package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.StockApp
import com.tvshot.launcher.core.system.StockAppState
import com.tvshot.launcher.core.system.StockApps
import com.tvshot.launcher.core.system.StockAppsControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Рядок сторінки «Стокові застосунки». */
@Immutable
data class StockAppRow(val app: StockApp, val state: StockAppState, val canToggle: Boolean)

@Immutable
data class StockAppsUiState(
    val header: SettingsHeaderState,
    /** `null` = ще читаються. */
    val rows: List<StockAppRow>?,
    /** Дозвіл `CHANGE_COMPONENT_ENABLED_STATE` є (збірка `system`). */
    val permitted: Boolean,
)

/** Підпис рядка: чим замінено і поточний стан. Чиста логіка. */
internal fun stockSubtitle(row: StockAppRow): String = when (row.state) {
    StockAppState.Missing -> "немає на приставці"
    StockAppState.Enabled -> "замінює: ${row.app.replacement}"
    StockAppState.Disabled -> "вимкнено · замінює: ${row.app.replacement}"
}

/**
 * «Стокові застосунки» (LN-28.5, лише «Розширений» режим): вимкнути чи повернути системні
 * застосунки, які TV-Shot замінює. Вимкнений пакет зникає з усіх списків, дані лишаються;
 * той самий перемикач повертає його.
 */
@Composable
fun StockAppsScreen(
    state: StockAppsUiState,
    nav: SettingsNavActions,
    onToggle: (pkg: String, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.STOCK,
        nav = nav,
        modifier = modifier,
        aside = {
            HintCard(
                title = if (state.permitted) "Оборотно" else "Потрібна збірка system",
                paragraphs = if (state.permitted) {
                    listOf(
                        "Вимкнений застосунок зникає зі списків, але його дані лишаються.",
                        "Повернути — тим самим перемикачем. Запасний лаунчер і системні налаштування тут не показуються.",
                    )
                } else {
                    listOf(
                        "Вимикати застосунки може лише збірка з платформним підписом.",
                        "Тут видно стан, але змінити його не можна.",
                    )
                },
            )
        },
    ) { first ->
        val rows = state.rows
        if (rows == null) {
            TvText("Читаю…", style = TvShotTheme.typography.body, color = TvShotTheme.colors.textMuted)
            return@SettingsScaffold
        }
        SectionList(Modifier.weight(1f)) {
            rows.forEachIndexed { i, row ->
                item(key = row.app.pkg) {
                    SettingToggleRow(
                        title = row.app.label,
                        checked = row.state == StockAppState.Enabled,
                        onCheckedChange = { if (row.canToggle) onToggle(row.app.pkg, it) },
                        subtitle = stockSubtitle(row),
                        focusRequester = if (i == 0) first else null,
                    )
                }
            }
        }
    }
}

/** Сторінка на справжньому `PackageManager`: стан читається й змінюється з IO. */
@Composable
internal fun StockAppsEntry(nav: SettingsNavActions, clockText: String) {
    val context = LocalContext.current.applicationContext
    val control = remember(context) { StockAppsControl(context) }
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<StockAppRow>?>(null) }
    var permitted by remember { mutableStateOf(false) }
    suspend fun reload() {
        val (p, list) = withContext(Dispatchers.IO) {
            val p = control.canChange()
            p to StockApps.catalog.map { app ->
                val s = control.state(app.pkg)
                StockAppRow(app, s, StockApps.canToggle(app.pkg, s, p))
            }
        }
        permitted = p
        rows = list
    }
    LaunchedEffect(control) { reload() }
    StockAppsScreen(
        state = StockAppsUiState(SettingsHeaderState(clockText), rows, permitted),
        nav = nav,
        onToggle = { pkg, enabled ->
            scope.launch {
                withContext(Dispatchers.IO) { control.setEnabled(pkg, enabled) }
                reload()
            }
        },
    )
}

private fun fakeStockState() = StockAppsUiState(
    header = SettingsHeaderState("21:40"),
    rows = StockApps.catalog.mapIndexed { i, app ->
        val s = when (i) {
            0, 1 -> StockAppState.Disabled
            10 -> StockAppState.Missing
            else -> StockAppState.Enabled
        }
        StockAppRow(app, s, s != StockAppState.Missing)
    },
    permitted = true,
)

@Preview(name = "Stock apps light", widthDp = 1920, heightDp = 1080)
@Composable
private fun StockLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { StockAppsScreen(fakeStockState(), demoNav(), { _, _ -> }) }
}

@Preview(name = "Stock apps dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun StockDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { StockAppsScreen(fakeStockState(), demoNav(), { _, _ -> }) }
}
