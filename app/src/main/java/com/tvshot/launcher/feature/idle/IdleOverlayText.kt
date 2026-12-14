package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.feature.player.formatClock

/** Нижній рядок картки «зараз грає»: «наживо» для радіо, прогрес для музики з відомою тривалістю. */
@Immutable
sealed interface PlayingStatus {
    data object Live : PlayingStatus

    /** [fraction] 0..1, [text] «01:42 / 04:05». */
    data class Progress(val fraction: Float, val text: String) : PlayingStatus

    /** Музика без тривалості: лише мітка «зараз грає», без порожньої смужки. */
    data object Playing : PlayingStatus
}

/** Рядки картки «зараз грає» й чипа фото (LN-12.18). Чисті функції, тестуються в JVM. */
object IdleOverlayText {
    /** Велика назва: станція для радіо (назва з ICY іде другим рядком), інакше назва треку. */
    fun title(p: IdleNowPlaying): String = p.radio?.station ?: p.title

    /** Другий рядок: трек з ICY для радіо, папка й формат для музики; порожнє чи повтор назви = `null`. */
    fun secondary(p: IdleNowPlaying): String? {
        val text = p.radio?.icyTitle ?: p.details.takeIf { p.radio == null }
        return text?.trim()?.takeIf { it.isNotEmpty() && it != title(p) }
    }

    fun status(p: IdleNowPlaying): PlayingStatus = when {
        p.radio != null -> PlayingStatus.Live
        p.durationMs > 0L -> {
            val pos = p.positionMs.coerceIn(0L, p.durationMs)
            PlayingStatus.Progress(pos.toFloat() / p.durationMs, "${formatClock(pos)} / ${formatClock(p.durationMs)}")
        }
        else -> PlayingStatus.Playing
    }

    fun description(p: IdleNowPlaying): String {
        val head = if (p.radio != null) "Радіо: ${title(p)}" else "Грає: ${title(p)}"
        val tail = when (val s = status(p)) {
            PlayingStatus.Live -> "наживо"
            is PlayingStatus.Progress -> s.text.replace(" / ", " з ")
            PlayingStatus.Playing -> null
        }
        return listOfNotNull(head, secondary(p), tail).joinToString(", ")
    }

    /** «12 / 48» (номер з 1); `null`, якщо кількість невідома. */
    fun counter(a: IdleAttribution): String? =
        if (a.total > 0 && a.index in 0 until a.total) "${a.index + 1} / ${a.total}" else null

    /** Чи є що показати в чипі: хоча б одне відоме поле. */
    fun hasContent(a: IdleAttribution): Boolean =
        a.author != null || a.title != null || a.source != null || counter(a) != null

    fun description(a: IdleAttribution): String = listOfNotNull(
        a.author?.let { "Фото: $it" } ?: a.title,
        a.source,
        counter(a)?.let { "${a.index + 1} з ${a.total}" },
    ).joinToString(", ")

    /**
     * Джерело для чипа: колекція «Unsplash · Олива», папка флешки (корінь — «USB-накопичувач»),
     * «Моя заставка» чи «Ілюстрації». Невідома папка = `null`.
     */
    fun sourceLabel(source: IdlePhotoSource, accentLabel: String, folder: String?): String? = when (source) {
        IdlePhotoSource.Accent -> "Unsplash · $accentLabel"
        IdlePhotoSource.Usb -> IdleSceneLogic.folderLabel(folder)
        IdlePhotoSource.Own, IdlePhotoSource.Scenes -> source.label
    }

    /**
     * Підпис кадру з файлу [fileName] папки. Для колекції (Unsplash) назва файлу — службовий
     * ідентифікатор, тож замість неї автор (якщо відомий); інакше назва без розширення.
     */
    fun attribution(
        fileName: String,
        index: Int,
        total: Int,
        source: String?,
        collection: Boolean = false,
        author: String? = null,
    ): IdleAttribution = IdleAttribution(
        author = author?.trim()?.takeIf { collection && it.isNotEmpty() },
        title = if (collection) null else fileName.substringBeforeLast('.', fileName).trim().takeIf { it.isNotEmpty() },
        source = source?.trim()?.takeIf { it.isNotEmpty() },
        index = index,
        total = total,
    )
}
