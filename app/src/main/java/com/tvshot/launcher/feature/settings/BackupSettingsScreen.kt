package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.backup.backupFileName
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.i18n.rememberDateNames
import java.time.LocalDateTime

/** Файл копії на флешці для імпорту. */
@Immutable
/** [modifiedMillis] — час зміни файлу; підпис дати будує екран мовою інтерфейсу ([backupDateLabel]). */
data class BackupFile(val id: String, val name: String, val modifiedMillis: Long, val selected: Boolean)

/** «Резервна копія» (LN-16): експорт на USB, імпорт із переглядом змін. */
@Immutable
data class BackupUiState(
    val header: SettingsHeaderState,
    /** Шлях файлу, у який буде збережено копію. */
    val exportPath: String,
    /** Що входить у копію (чипи). */
    val included: List<String>,
    val pinNote: String,
    val status: ExportStatus = ExportStatus.Idle,
    /** Є змонтована флешка (тоді доступна «Інша папка»). */
    val hasUsb: Boolean = true,
    val files: List<BackupFile>,
    /** Попередній перегляд змін для вибраного файлу (LN-16.2). */
    val changes: List<BackupChange>,
    /** Результат імпорту або причина відмови (помилка показується кольором `error`). */
    val message: BackupMessage? = null,
)

@Immutable
class BackupActions(
    val nav: SettingsNavActions,
    val onExport: () -> Unit,
    val onChangeFolder: () -> Unit = {},
    val onSelectFile: (id: String) -> Unit,
    val onApply: () -> Unit,
    val onCancel: () -> Unit,
)

@Composable
fun BackupSettingsScreen(
    state: BackupUiState,
    actions: BackupActions,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.BACKUP,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            HintCard(
                title = "Перед імпортом",
                paragraphs = listOf(
                    "Ви побачите, що саме зміниться, і зможете скасувати.",
                    "Застосунки, яких немає на цій приставці, пропускаються.",
                ),
            )
        },
    ) { first ->
        val applyRequester = remember { FocusRequester() }
        val rowRequesters = remember { HashMap<String, FocusRequester>() }
        var lastPicked by remember { mutableStateOf<String?>(null) }
        val hasChanges = state.changes.isNotEmpty()
        // Перегляд змін з'явився: фокус на «Застосувати». Зник (застосовано чи скасовано): назад на
        // рядок копії, інакше фокус губиться й падає на «Назад» угорі.
        LaunchedEffect(hasChanges) {
            val target = if (hasChanges) applyRequester else lastPicked?.let { rowRequesters[it] } ?: return@LaunchedEffect
            repeat(3) {
                if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                withFrameNanos { }
            }
        }
        SectionList(Modifier.weight(1f)) {
            item(key = "export") { ExportCard(state, actions.onExport, first) }
            if (state.hasUsb) {
                item(key = "folder") {
                    TvButton("Інша папка на флешці", actions.onChangeFolder, leadingIcon = TvIcons.Check)
                }
            }
            item(key = "import-title") {
                Row(
                    modifier = Modifier.padding(start = 4.dp, top = TvShotTheme.spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m + 2.dp),
                ) {
                    TvIcon(SectionIcons.Download, TvShotTheme.colors.text, size = 28.dp)
                    TvText("Відновити з USB", style = TvShotTheme.typography.heading)
                }
            }
            if (state.files.isEmpty()) {
                item(key = "no-files") {
                    TvText(
                        if (state.hasUsb) {
                            "Копій не знайдено. Якщо копія лежить в іншій папці, оберіть її кнопкою «Інша папка на флешці»."
                        } else {
                            "Копій не знайдено. Підключіть флешку, на якій збережено копію TV-Shot."
                        },
                        modifier = Modifier.padding(start = 4.dp),
                        style = TvShotTheme.typography.bodyS,
                        color = TvShotTheme.colors.textMuted,
                    )
                }
            }
            items(state.files, key = { it.id }) { file ->
                val requester = remember(file.id) { FocusRequester() }
                DisposableEffect(file.id, requester) {
                    rowRequesters[file.id] = requester
                    onDispose { rowRequesters.remove(file.id) }
                }
                BackupFileRow(file, requester) {
                    lastPicked = file.id
                    actions.onSelectFile(file.id)
                }
            }
            state.message?.let { m -> item(key = "message") { MessageBanner(m.text, m.isError) } }
            if (state.changes.isNotEmpty()) {
                item(key = "changes") { ChangesCard(state.changes) }
                item(key = "buttons") {
                    Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
                        TvButton(
                            "Застосувати", actions.onApply, primary = true, leadingIcon = TvIcons.Check,
                            focusRequester = applyRequester,
                        )
                        TvButton("Скасувати", actions.onCancel)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportCard(
    state: BackupUiState,
    onExport: () -> Unit,
    focusRequester: FocusRequester,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onExport,
        contentDescription = "Зберегти на USB: ${state.exportPath}",
        modifier = Modifier.fillMaxWidth(),
        radius = Radii.card,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        focusRequester = focusRequester,
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(30.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvIcon(SectionIcons.Upload, c.text, size = 28.dp)
                TvText("Зберегти на USB", style = TvShotTheme.typography.heading)
            }
            TvText(
                state.exportPath,
                modifier = Modifier
                    .background(c.surfaceMuted, RoundedCornerShape(Radii.chip))
                    .padding(horizontal = TvShotTheme.spacing.l, vertical = TvShotTheme.spacing.m),
                style = TvShotTheme.typography.meta,
                maxLines = 1,
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (row in state.included.chunked(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (item in row) StaticChip(item, icon = TvIcons.Check)
                    }
                }
            }
            TvText(state.pinNote, style = TvShotTheme.typography.bodyXS, color = c.textMuted)
            StatusLine(state.status)
        }
    }
}

/** Рядок стану експорту: звичайний на `textMuted`, помилка на `errorSoft` із текстом `error`. */
@Composable
private fun StatusLine(status: ExportStatus) {
    val text = when (status) {
        ExportStatus.Idle -> return
        ExportStatus.NoUsb -> "Флешку не підключено: копія збережеться в папку Download."
        ExportStatus.Picking -> "Оберіть папку на флешці в системному вікні."
        ExportStatus.Exporting -> "Зберігаю…"
        is ExportStatus.Done -> "Збережено: ${status.where} / ${status.name}"
        is ExportStatus.Error -> status.message
    }
    MessageBanner(text, isError = status is ExportStatus.Error)
}

@Composable
private fun MessageBanner(text: String, isError: Boolean) {
    val c = TvShotTheme.colors
    TvText(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isError) c.errorSoft else c.panel, RoundedCornerShape(Radii.chip))
            .padding(horizontal = TvShotTheme.spacing.l, vertical = TvShotTheme.spacing.m),
        style = TvShotTheme.typography.bodyS,
        color = if (isError) c.error else c.text,
    )
}

@Composable
private fun BackupFileRow(file: BackupFile, focusRequester: FocusRequester, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    val dateNames = rememberDateNames()
    val dateLabel = remember(file.modifiedMillis, dateNames) { backupDateLabel(file.modifiedMillis, dateNames) }
    val t = TvShotTheme.typography
    SelectableRow(
        onClick = onClick,
        contentDescription = "${file.name}, $dateLabel${if (file.selected) ", вибрано" else ""}",
        modifier = Modifier.semantics { stateDescription = if (file.selected) "Вибрано" else "" },
        minHeight = 76,
        role = Role.RadioButton,
        focusRequester = focusRequester,
    ) { _ ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TvIcon(SectionIcons.File, c.text, size = 24.dp)
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(file.name, style = t.titleS, maxLines = 1)
                TvText(dateLabel, style = t.bodyXS, color = c.textMuted)
            }
        }
        if (file.selected) TvText("вибрано", style = t.metaS, color = c.textMuted)
    }
}

/** «Що зміниться»: статичний перегляд на `panel` (LN-16.2). */
@Composable
private fun ChangesCard(changes: List<BackupChange>) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.panel, RoundedCornerShape(Radii.tileSmall))
            .padding(horizontal = 26.dp, vertical = TvShotTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel("Що зміниться", color = c.textMuted)
        for (change in changes) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TvText(change.title, style = t.bodyS)
                Spacer(Modifier.padding(start = TvShotTheme.spacing.l))
                TvText(change.value, style = t.meta)
            }
        }
    }
}

fun fakeBackupState() = BackupUiState(
    header = SettingsHeaderState("09:52"),
    exportPath = "USB / TV-Shot / ${backupFileName(LocalDateTime.of(2026, 12, 3, 9, 52))}",
    included = listOf("«Головне» і порядок", "приховані", "тема й акцент", "місто погоди", "режим"),
    pinNote = "PIN у копію не потрапляє: на новій приставці його задають заново.",
    files = listOf(
        BackupFile("2026-11-20", "tvshot-backup-20261120-1015.json", previewMillis(2026, 11, 20), selected = true),
        BackupFile("2026-10-02", "tvshot-backup-20261002-0830.json", previewMillis(2026, 10, 2), selected = false),
    ),
    changes = BackupDiff.summary(
        listOf(
            BackupDiff.transition("Тема", "Світла", "Темна"),
            BackupDiff.appsDelta("«Головне»", 2),
            BackupDiff.count("Приховані", 3, 5),
        ),
    ),
)

@Composable
internal fun BackupSettingsDemo(nav: SettingsNavActions = demoNav()) {
    var s by remember { mutableStateOf(fakeBackupState()) }
    val actions = remember {
        BackupActions(
            nav = nav,
            onExport = {},
            onSelectFile = { id -> s = s.copy(files = s.files.map { it.copy(selected = it.id == id) }) },
            onApply = {},
            onCancel = { s = s.copy(files = s.files.map { it.copy(selected = false) }, changes = emptyList()) },
        )
    }
    BackupSettingsScreen(s, actions)
}

@Preview(name = "Backup light", widthDp = 1920, heightDp = 1080)
@Composable
private fun BackupLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { BackupSettingsDemo() }
}

@Preview(name = "Backup dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun BackupDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { BackupSettingsDemo() }
}

private fun previewMillis(year: Int, month: Int, day: Int): Long =
    LocalDateTime.of(year, month, day, 10, 15).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
