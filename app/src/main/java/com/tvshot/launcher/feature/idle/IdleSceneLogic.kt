package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.i18n.DateNames
import com.tvshot.launcher.core.system.ClockFormat
import com.tvshot.launcher.core.system.DateFormatChoice
import com.tvshot.launcher.feature.settings.IdleClockContent
import com.tvshot.launcher.feature.settings.IdleMode
import java.time.LocalDateTime
import java.util.Locale

enum class IdleSceneKind { Clock, Photo }

/** Що малювати: сцена, чи є годинник і чи є в ньому дата. */
@Immutable
data class IdleScenePlan(val kind: IdleSceneKind, val showClock: Boolean, val showDate: Boolean)

/** Чиста логіка заставки: вибір сцени, рядки годинника, слайдшоу. Без Android, тестується в JVM. */
object IdleSceneLogic {
    /**
     * Режими з фото без жодного готового фото (папку не вибрано, USB вийнято, файли ще
     * декодуються) показують годинник, а не порожній екран. Явне «Без годинника» в режимі
     * «Годинник» лишає порожній екран; у запасному варіанті годинник усе одно потрібен.
     */
    fun plan(mode: IdleMode, content: IdleClockContent, hasPhoto: Boolean): IdleScenePlan {
        val date = content == IdleClockContent.TimeAndDate
        return when {
            mode != IdleMode.Clock && hasPhoto ->
                IdleScenePlan(IdleSceneKind.Photo, showClock = mode == IdleMode.PhotoClock && content != IdleClockContent.None, showDate = date)
            mode != IdleMode.Clock -> IdleScenePlan(IdleSceneKind.Clock, showClock = true, showDate = date)
            else -> IdleScenePlan(IdleSceneKind.Clock, showClock = content != IdleClockContent.None, showDate = date)
        }
    }

    fun time(now: LocalDateTime, seconds: Boolean): String =
        if (seconds) String.format(Locale.ROOT, "%02d:%02d:%02d", now.hour, now.minute, now.second)
        else ClockFormat.time(now, hour24 = true, seconds = false)

    fun date(now: LocalDateTime, names: DateNames): String =
        names.upper(ClockFormat.date(now.toLocalDate(), DateFormatChoice.Long, names))

    /** Придатні для показу фото папки: без підпапок і форматів, яких Android 6 не декодує, за назвою. */
    fun photos(entries: List<MediaEntry>): List<MediaEntry> =
        entries.filter { !it.isDirectory && it.type == MediaType.Photo && !it.unsupported }
            .sortedBy { it.name.lowercase(Locale.ROOT) }

    /** «Моя заставка»: фото й відео папки разом, за назвою (LN-12.17). */
    fun slides(entries: List<MediaEntry>): List<MediaEntry> =
        entries.filter { !it.isDirectory && !it.unsupported && (it.type == MediaType.Photo || it.type == MediaType.Video) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }

    /** «1 файл», «3 файли», «12 файлів», «порожньо». */
    fun filesText(count: Int): UiText =
        if (count <= 0) UiText.res(R.string.idle_files_empty) else UiText.plural(R.plurals.idle_files_count, count, count)

    /**
     * Той самий підпис готовим українським рядком, для екрана налаштувань, який ще не на ресурсах
     * (LN-37.4). Нове використання: [filesText].
     */
    fun filesLabel(count: Int): String {
        if (count <= 0) return "порожньо"
        val mod100 = count % 100
        val mod10 = count % 10
        val word = when {
            mod100 in 11..14 -> "файлів"
            mod10 == 1 -> "файл"
            mod10 in 2..4 -> "файли"
            else -> "файлів"
        }
        return "$count $word"
    }

    /** Широкі кадри заповнюють екран із обрізанням, вузькі (портрет, 4:3) вписуються без втрат. */
    fun cropsToFill(width: Int, height: Int): Boolean = height > 0 && width.toFloat() / height >= 1.5f

    fun nextIndex(index: Int, size: Int): Int = if (size <= 0) 0 else (index + 1) % size

    /** Назва папки для заставки: корінь тому — «USB-накопичувач», інакше ім'я папки; порожня = `null`. */
    fun folderText(path: String?): UiText? =
        com.tvshot.launcher.feature.player.folderLabel(path).takeIf { it != UiText.Empty }

    /**
     * Та сама назва готовим українським рядком, для екрана налаштувань, який ще не на ресурсах
     * (LN-37.4). Нове використання: [folderText].
     */
    fun folderLabel(path: String?): String? =
        com.tvshot.launcher.feature.player.legacyFolderLabel(path).takeIf { it.isNotEmpty() }
}
