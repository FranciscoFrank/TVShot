package com.tvshot.launcher.core.data.apps

import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Стиль іконок застосунків (LN-30): оригінальні з PackageManager або власні в стилі TV-Shot. */
enum class AppIconStyle { Original, TvShot }

/**
 * Узагальнена категорія застосунку, якій відповідає власний значок (без логотипів брендів).
 * [subtitle] — підпис під назвою на великій плитці, як у вбудованих («ТАВР Медіа · онлайн»).
 */
enum class AppGlyph(@StringRes val subtitle: Int) {
    Settings(R.string.core_glyph_settings),
    ScreenMirror(R.string.core_glyph_screen_mirror),
    VideoStream(R.string.core_glyph_video_stream),
    Browser(R.string.core_glyph_browser),
    Music(R.string.core_glyph_music),
    VideoPlayer(R.string.core_glyph_video_player),
    Files(R.string.core_glyph_files),
    Gallery(R.string.core_glyph_gallery),
    Clock(R.string.core_glyph_clock),
    Store(R.string.core_glyph_store),
    Messenger(R.string.core_glyph_messenger),
    Tv(R.string.core_glyph_tv),
    Terminal(R.string.core_glyph_terminal),
}

/** Підпис великої плитки для власного вигляду; `null` для оригінальної іконки чи банера. */
fun AppVisual.subtitle(): UiText? = when (this) {
    is AppVisual.Glyph -> UiText.res(glyph.subtitle)
    is AppVisual.Monogram -> UiText.res(R.string.core_glyph_app)
    AppVisual.Original -> null
}

/** Що малювати на підкладці застосунку. */
sealed interface AppVisual {
    data class Glyph(val glyph: AppGlyph) : AppVisual
    data class Monogram(val text: String) : AppVisual
    /** Зображення з `PackageManager` (банер чи іконка). */
    data object Original : AppVisual
}

/** Таблиця `пакет → значок` (LN-30.1). Спершу точні збіги, потім безпечні префікси. */
object AppIconTable {
    private val exact: Map<String, AppGlyph> = buildMap {
        fun put(glyph: AppGlyph, vararg pkgs: String) = pkgs.forEach { put(it, glyph) }
        put(AppGlyph.Settings, "com.android.tv.settings", "com.android.settings", "com.droidlogic.tv.settings")
        put(AppGlyph.ScreenMirror, "com.droidlogic.miracast", "com.droidlogic.wifidisplay")
        put(
            AppGlyph.VideoStream,
            "org.smarttube.stable", "org.smarttube.beta", "com.liskovsoft.smarttubetv",
            "com.liskovsoft.smarttubetv.beta", "com.google.android.youtube.tv",
            "com.google.android.youtube", "com.netflix.ninja", "com.netflix.mediaclient",
        )
        put(
            AppGlyph.VideoPlayer,
            "org.videolan.vlc", "org.xbmc.kodi", "com.mxtech.videoplayer.ad", "com.mxtech.videoplayer.pro",
            "com.droidlogic.videoplayer", "com.android.gallery3d.video",
        )
        put(AppGlyph.Browser, "com.android.browser", "org.mozilla.firefox", "org.mozilla.fennec_fdroid", "org.mozilla.firefox_beta")
        put(AppGlyph.Music, "com.android.music", "com.spotify.tv.android", "com.spotify.music")
        put(
            AppGlyph.Files,
            "com.droidlogic.FileBrower", "com.android.documentsui", "com.lonelycatgames.Xplore",
            "com.estrongs.android.pop", "com.mi.android.globalFileexplorer", "pl.solidexplorer2",
        )
        put(AppGlyph.Gallery, "com.droidlogic.imageplayer", "com.android.gallery3d", "com.android.gallery")
        put(AppGlyph.Clock, "com.android.deskclock")
        put(AppGlyph.Store, "com.android.vending", "org.fdroid.fdroid", "com.aurora.store")
        put(AppGlyph.Messenger, "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram")
        put(AppGlyph.Terminal, "com.termux")
    }

    private val prefixes: List<Pair<String, AppGlyph>> = listOf(
        "org.smarttube." to AppGlyph.VideoStream,
        "org.videolan.vlc" to AppGlyph.VideoPlayer,
        "org.xbmc.kodi" to AppGlyph.VideoPlayer,
        "com.mxtech.videoplayer" to AppGlyph.VideoPlayer,
        "org.mozilla." to AppGlyph.Browser,
    )

    fun glyphFor(packageName: String): AppGlyph? =
        exact[packageName] ?: prefixes.firstOrNull { packageName.startsWith(it.first) }?.second
}

/** Чиста функція вибору вигляду застосунку. */
object AppVisualResolver {
    fun resolve(
        packageName: String,
        label: String,
        style: AppIconStyle,
        monogramsForUnmapped: Boolean,
    ): AppVisual {
        if (style == AppIconStyle.Original) return AppVisual.Original
        AppIconTable.glyphFor(packageName)?.let { return AppVisual.Glyph(it) }
        if (!monogramsForUnmapped) return AppVisual.Original
        val m = monogram(label)
        return if (m.isEmpty()) AppVisual.Original else AppVisual.Monogram(m)
    }
}

/**
 * Монограма з 1–2 великих літер: кілька слів дають ініціали перших двох, camelCase ділиться за
 * великими літерами («SmartTube» → «ST»), одне слово дає першу літеру. Не-літери ігноруються.
 */
fun monogram(label: String): String {
    val words = label.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    val letters = words.map { w -> w.dropWhile { !it.isLetter() } }.filter { it.isNotEmpty() }
    if (letters.isEmpty()) return ""
    val initials = if (letters.size >= 2) {
        letters.take(2).map { it.first() }
    } else {
        val w = letters[0]
        val humps = w.indices.filter { i -> i == 0 || (w[i].isUpperCase() && w[i - 1].isLowerCase()) }
        if (humps.size >= 2) humps.take(2).map { w[it] } else listOf(w[0])
    }
    return initials.joinToString("").uppercase()
}
