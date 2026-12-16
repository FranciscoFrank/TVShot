package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.DateNames
import com.tvshot.launcher.core.system.ClockFormat

/** Один рядок попереднього перегляду імпорту (LN-16.2): що зміниться й як. */
@Immutable
data class BackupChange(val title: UiText, val value: UiText)

/** Побудова рядків «що зміниться» зі старого й нового значень (чиста логіка, без UI). */
object BackupDiff {
    /** «Світла → Темна»; `null`, якщо нічого не змінилося. */
    fun transition(title: UiText, from: UiText, to: UiText): BackupChange? =
        if (from == to) null else BackupChange(title, UiText.res(R.string.settings_backup_transition, from, to))

    /** «3 → 5» для лічильників; `null` для рівних значень. */
    fun count(title: UiText, from: Int, to: Int): BackupChange? =
        if (from == to) null else BackupChange(title, UiText.res(R.string.settings_backup_transition, from, to))

    /** «+2 застосунки» / «−1 застосунок» (форма слова за числом з ресурсів); `null` для 0. */
    fun appsDelta(title: UiText, delta: Int): BackupChange? = when {
        delta == 0 -> null
        delta > 0 -> BackupChange(title, UiText.plural(R.plurals.settings_backup_apps_added, delta))
        else -> BackupChange(title, UiText.plural(R.plurals.settings_backup_apps_removed, -delta))
    }

    fun summary(changes: List<BackupChange?>): List<BackupChange> = changes.filterNotNull()
}

/** Стан експорту (LN-16.1). */
@Immutable
sealed interface ExportStatus {
    /** Нічого не відбувається. */
    data object Idle : ExportStatus

    /** Флешки немає й папку не вибрано: копія піде у `Download`. */
    data object NoUsb : ExportStatus

    /** Відкрито системний вибір папки. */
    data object Picking : ExportStatus
    data object Exporting : ExportStatus
    data class Done(val where: String, val name: String) : ExportStatus
    data class Error(val message: UiText) : ExportStatus
}

/** Повідомлення в розділі імпорту: помилка (колір `error`) або пояснення. */
@Immutable
data class BackupMessage(val text: UiText, val isError: Boolean)

/** Що входить у копію (чипи під шляхом експорту). */
internal fun backupIncluded(): List<UiText> = listOf(
    UiText.res(R.string.settings_backup_included_pinned),
    UiText.res(R.string.settings_backup_included_hidden),
    UiText.res(R.string.settings_backup_included_theme),
    UiText.res(R.string.settings_backup_included_city),
    UiText.res(R.string.settings_backup_included_mode),
)

/** «5 грудня, 10:30» ("December 5, 10:30") для списку файлів мовою [names]. */
fun backupDateLabel(millis: Long, names: DateNames, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
    val t = java.time.Instant.ofEpochMilli(millis).atZone(zone)
    return names.dayMonthTime(t.dayOfMonth, t.monthValue, ClockFormat.time(t.toLocalDateTime(), hour24 = true, seconds = false))
}
