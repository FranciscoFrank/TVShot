package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.player.formatClock

/** Нижній рядок картки «зараз грає»: «наживо» для радіо, прогрес для музики з відомою тривалістю. */
@Immutable
sealed interface PlayingStatus {
    data object Live : PlayingStatus

    /** [fraction] 0..1, [position] і [duration] «01:42», «04:05»; [text] «01:42 / 04:05». */
    data class Progress(val fraction: Float, val position: String, val duration: String) : PlayingStatus {
        val text: String = "$position / $duration"
    }

    /** Музика без тривалості: лише мітка «зараз грає», без порожньої смужки. */
    data object Playing : PlayingStatus
}

/** Рядки картки «зараз грає» й чипа фото (LN-12.18). Чисті функції, тестуються в JVM. */
object IdleOverlayText {
    /** Велика назва: станція для радіо (назва з ICY іде другим рядком), інакше назва треку. */
    fun title(p: IdleNowPlaying): String = p.radio?.station ?: p.title

    /** Другий рядок: трек з ICY для радіо, папка й формат для музики; порожнє чи повтор назви = `null`. */
    fun secondary(p: IdleNowPlaying): UiText? {
        val text = (if (p.radio != null) p.radio.icyTitle?.let(UiText::Raw) else p.details) ?: return null
        if (text !is UiText.Raw) return text.takeIf { it != UiText.Empty }
        val value = text.value.trim()
        return if (value.isEmpty() || value == title(p)) null else UiText.Raw(value)
    }

    fun status(p: IdleNowPlaying): PlayingStatus = when {
        p.radio != null -> PlayingStatus.Live
        p.durationMs > 0L -> {
            val pos = p.positionMs.coerceIn(0L, p.durationMs)
            PlayingStatus.Progress(pos.toFloat() / p.durationMs, formatClock(pos), formatClock(p.durationMs))
        }
        else -> PlayingStatus.Playing
    }

    fun description(p: IdleNowPlaying): UiText {
        val head = UiText.res(if (p.radio != null) R.string.idle_description_radio else R.string.idle_description_music, title(p))
        val tail = when (val s = status(p)) {
            PlayingStatus.Live -> UiText.res(R.string.idle_description_live)
            is PlayingStatus.Progress -> UiText.res(R.string.idle_description_progress, s.position, s.duration)
            PlayingStatus.Playing -> null
        }
        return joinDescription(listOfNotNull(head, secondary(p), tail))
    }

    /** Частини опису через роздільник зі строкового ресурсу (кома в обох мовах, але порядок і знаки не вшиті в код). */
    private fun joinDescription(parts: List<UiText>): UiText =
        parts.reduce { acc, next -> UiText.res(R.string.idle_description_join, acc, next) }

    /** «12 / 48» (номер з 1); `null`, якщо кількість невідома. */
    fun counter(a: IdleAttribution): String? =
        if (a.total > 0 && a.index in 0 until a.total) "${a.index + 1} / ${a.total}" else null

    /** Чи є що показати в чипі: хоча б одне відоме поле. */
    fun hasContent(a: IdleAttribution): Boolean =
        a.author != null || a.title != null || a.source != null || counter(a) != null

    fun description(a: IdleAttribution): UiText = joinDescription(
        listOfNotNull(
            a.author?.let { UiText.res(R.string.idle_description_photo_by, it) } ?: a.title?.let(UiText::Raw),
            a.source,
            counter(a)?.let { UiText.res(R.string.idle_description_counter, a.index + 1, a.total) },
        ),
    )

    /**
     * Джерело для чипа: колекція «Unsplash · Олива», папка флешки (корінь — «USB-накопичувач»),
     * «Моя заставка» чи «Ілюстрації». Невідома папка = `null`.
     */
    fun sourceLabel(source: IdlePhotoSource, accentLabel: String, folder: String?): UiText? = when (source) {
        IdlePhotoSource.Accent -> UiText.res(R.string.idle_source_unsplash, accentLabel)
        IdlePhotoSource.Usb -> IdleSceneLogic.folderText(folder)
        IdlePhotoSource.Own, IdlePhotoSource.Scenes -> UiText.res(source.labelRes)
    }

    /**
     * Підпис кадру з файлу [fileName] папки. Для колекції (Unsplash) назва файлу — службовий
     * ідентифікатор, тож замість неї автор (якщо відомий); інакше назва без розширення.
     */
    fun attribution(
        fileName: String,
        index: Int,
        total: Int,
        source: UiText?,
        collection: Boolean = false,
        author: String? = null,
    ): IdleAttribution = IdleAttribution(
        author = author?.trim()?.takeIf { collection && it.isNotEmpty() },
        title = if (collection) null else fileName.substringBeforeLast('.', fileName).trim().takeIf { it.isNotEmpty() },
        source = source?.takeIf { it != UiText.Empty && !(it is UiText.Raw && it.value.isBlank()) },
        index = index,
        total = total,
    )
}
