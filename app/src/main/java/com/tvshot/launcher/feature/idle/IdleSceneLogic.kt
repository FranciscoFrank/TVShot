package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.system.ClockFormat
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
        else ClockFormat.format(now).time

    fun date(now: LocalDateTime): String = ClockFormat.format(now).date

    /** Придатні для показу фото папки: без підпапок і форматів, яких Android 6 не декодує, за назвою. */
    fun photos(entries: List<MediaEntry>): List<MediaEntry> =
        entries.filter { !it.isDirectory && it.type == MediaType.Photo && !it.unsupported }
            .sortedBy { it.name.lowercase(Locale.ROOT) }

    /** Широкі кадри заповнюють екран із обрізанням, вузькі (портрет, 4:3) вписуються без втрат. */
    fun cropsToFill(width: Int, height: Int): Boolean = height > 0 && width.toFloat() / height >= 1.5f

    fun nextIndex(index: Int, size: Int): Int = if (size <= 0) 0 else (index + 1) % size

    /** «Фото Карпати · 12 / 48» (без розширення); номер 1-based. */
    fun caption(fileName: String, index: Int, total: Int, stripExtension: Boolean = true): String {
        val name = if (stripExtension) fileName.substringBeforeLast('.', fileName) else fileName
        return "$name · ${index + 1} / $total"
    }

    /** Назва папки для рядка налаштувань: корінь тому — «USB-накопичувач», інакше ім'я папки. */
    fun folderLabel(path: String?): String? =
        com.tvshot.launcher.feature.player.folderLabel(path).takeIf { it.isNotEmpty() }
}
