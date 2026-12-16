package com.tvshot.launcher.feature.media

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Дії меню картки (LN-28.4). */
enum class FileAction(@StringRes val label: Int) {
    Copy(R.string.media_action_copy),
    Move(R.string.media_action_move),
    Rename(R.string.media_action_rename),
    Delete(R.string.media_action_delete),
}

/** Вибраний для вставки файл чи папка: «буфер обміну» файлового менеджера. */
@Immutable
data class FileClip(val path: String, val name: String, val move: Boolean)

/** Діалог поверх екрана Медіа. */
sealed interface FileDialog {
    @Immutable
    data class Menu(val path: String, val name: String, val actions: List<FileAction>) : FileDialog

    @Immutable
    data class ConfirmDelete(val path: String, val name: String, val folder: Boolean) : FileDialog

    /** Введення назви: перейменування ([path] ≠ null) чи нова папка. */
    @Immutable
    data class NameInput(
        val path: String?,
        val initial: UiText,
        val folder: Boolean,
        val error: UiText? = null,
    ) : FileDialog
}

/** Операція, що виконується; [visible] стає `true` лише якщо вона триває довше за мить. */
@Immutable
data class FileProgress(
    val title: UiText,
    val currentName: String,
    val doneBytes: Long = 0,
    val totalBytes: Long = 0,
    val visible: Boolean = false,
)

@Immutable
data class FileOpsModel(
    /** Перемістити, перейменувати й видалити лише в «Розширеному» режимі. */
    val advanced: Boolean = false,
    val dialog: FileDialog? = null,
    val clip: FileClip? = null,
    val progress: FileProgress? = null,
)

/** Те, що екран бачить із файлових операцій. */
@Immutable
data class FileOpsUi(
    val dialog: FileDialog? = null,
    val clip: FileClip? = null,
    /** Є куди вставляти: відкрита справжня папка. */
    val canPaste: Boolean = false,
    /** Є де створити папку. */
    val canCreateFolder: Boolean = false,
    val progress: FileProgress? = null,
)

internal object FileOpsLogic {
    fun menuActions(advanced: Boolean): List<FileAction> =
        if (advanced) FileAction.entries else listOf(FileAction.Copy)

    fun clipTitle(clip: FileClip): UiText =
        UiText.res(if (clip.move) R.string.media_clip_moving else R.string.media_clip_copying, clip.name)

    fun percent(p: FileProgress): Int =
        if (p.totalBytes <= 0) 0 else (p.doneBytes * 100 / p.totalBytes).toInt().coerceIn(0, 100)

    /** Елемент, на який стає фокус після видалення [path]: наступний, інакше попередній. */
    fun neighbor(ids: List<String>, path: String): String? {
        val i = ids.indexOf(path)
        if (i < 0) return null
        return ids.getOrNull(i + 1) ?: ids.getOrNull(i - 1)
    }
}
