package com.tvshot.launcher.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.R

/** Fixel Text 400/500/600: підписи, назви, основний текст. */
val Fixel = FontFamily(
    Font(R.font.fixel_text_regular, FontWeight.Normal),
    Font(R.font.fixel_text_medium, FontWeight.Medium),
    Font(R.font.fixel_text_semibold, FontWeight.SemiBold),
)

/** Fixel Display 300/600: годинник і великі заголовки. */
val FixelDisplay = FontFamily(
    Font(R.font.fixel_display_light, FontWeight.Light),
    Font(R.font.fixel_display_semibold, FontWeight.SemiBold),
)

/** IBM Plex Mono 400/500/600: числа, метадані, мітки секцій. */
val PlexMono = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_semibold, FontWeight.SemiBold),
)

/**
 * Єдина точка створення стилів: явний `lineHeight`, `Trim.Both` і без `includeFontPadding`
 * (CLAUDE.md §4), щоб значок, підпис і значення в одному рядку центрувалися оптично.
 * Колір не задається: він береться з теми в місці виклику.
 */
private fun tvStyle(
    family: FontFamily,
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): TextStyle = TextStyle(
    color = Color.Unspecified,
    fontFamily = family,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/**
 * Типографіка TV-Shot (CLAUDE.md §4). Конкретні розміри з діапазонів, за макетом:
 * `titleL` 32 sp (плитки; у шапках макета 34), `body` 20 sp (макет 19–20), `meta` 16 sp.
 */
@Immutable
class TvShotTypography(
    /** Fixel Display 300, 64 sp, трекінг -1 sp (як у макеті). */
    val clock: TextStyle = tvStyle(FixelDisplay, FontWeight.Light, 64.sp, 64.sp, (-1).sp),
    /** Fixel Display 600, 32 sp. */
    val titleL: TextStyle = tvStyle(FixelDisplay, FontWeight.SemiBold, 32.sp, 40.sp),
    /** Fixel Text 500, 22 sp. */
    val title: TextStyle = tvStyle(Fixel, FontWeight.Medium, 22.sp, 28.sp),
    /** Fixel Text 400, 20 sp. */
    val body: TextStyle = tvStyle(Fixel, FontWeight.Normal, 20.sp, 28.sp),
    /** Plex Mono 400, 16 sp. */
    val meta: TextStyle = tvStyle(PlexMono, FontWeight.Normal, 16.sp, 22.sp),
    /**
     * Plex Mono 500, 16 sp, трекінг 1,5 sp. `TextStyle` не вміє переводити у верхній регістр:
     * викликач передає `text.uppercase()` (або [TvText] з `uppercase = true`).
     */
    val label: TextStyle = tvStyle(PlexMono, FontWeight.Medium, 16.sp, 20.sp, 1.5.sp),
    /** Plex Mono 600, 22 sp. */
    val metric: TextStyle = tvStyle(PlexMono, FontWeight.SemiBold, 22.sp, 28.sp),

    // Похідні розміри: усе, що в макеті повторюється, названо тут, щоб фічі не писали `copy(fontSize = ...)`.

    /** Fixel Display 300, 40 sp: годинник у шапках, клавіші PIN. */
    val clockM: TextStyle = tvStyle(FixelDisplay, FontWeight.Light, 40.sp, 48.sp),
    /** Fixel Display 300, 34 sp: температура, час у мініатюрах. */
    val clockS: TextStyle = tvStyle(FixelDisplay, FontWeight.Light, 34.sp, 40.sp),
    /** Fixel Display 600, 56 sp: великі заголовки (назва треку, статус трансляції). */
    val displayL: TextStyle = tvStyle(FixelDisplay, FontWeight.SemiBold, 56.sp, 64.sp),
    /** Fixel Display 600, 44 sp: заголовки екранів (Налаштування, Медіа, PIN). */
    val display: TextStyle = tvStyle(FixelDisplay, FontWeight.SemiBold, 44.sp, 52.sp),
    /** Fixel Display 600, 34 sp: заголовки секцій і діалогів (макет: 34). */
    val headline: TextStyle = tvStyle(FixelDisplay, FontWeight.SemiBold, 34.sp, 42.sp),
    /** Fixel Display 600, 28 sp: заголовки карток. */
    val heading: TextStyle = tvStyle(FixelDisplay, FontWeight.SemiBold, 28.sp, 36.sp),
    /** Fixel Text 500, 20 sp: назви в рядках і кнопках. */
    val titleM: TextStyle = tvStyle(Fixel, FontWeight.Medium, 20.sp, 26.sp),
    /** Fixel Text 500, 18 sp: дрібні назви. */
    val titleS: TextStyle = tvStyle(Fixel, FontWeight.Medium, 18.sp, 24.sp),
    /** Fixel Text 400, 22 sp: абзаци майстра, великі підписи. */
    val bodyL: TextStyle = tvStyle(Fixel, FontWeight.Normal, 22.sp, 30.sp),
    /** Fixel Text 400, 19 sp. */
    val bodyM: TextStyle = tvStyle(Fixel, FontWeight.Normal, 19.sp, 28.sp),
    /** Fixel Text 400, 18 sp: вторинні тексти карток. */
    val bodyS: TextStyle = tvStyle(Fixel, FontWeight.Normal, 18.sp, 26.sp),
    /** Fixel Text 400, 16 sp: найдрібніший текст. */
    val bodyXS: TextStyle = tvStyle(Fixel, FontWeight.Normal, 16.sp, 22.sp),
    /** Plex Mono 400, 18 sp. */
    val metaL: TextStyle = tvStyle(PlexMono, FontWeight.Normal, 18.sp, 24.sp),
    /** Plex Mono 400, 15 sp: підписи й мітки в картках. */
    val metaS: TextStyle = tvStyle(PlexMono, FontWeight.Normal, 15.sp, 20.sp),
    /** Plex Mono 600, 16 sp: номери кроків. */
    val metricS: TextStyle = tvStyle(PlexMono, FontWeight.SemiBold, 16.sp, 20.sp),
    /** Fixel Text 500, 20 sp: виділений рядок (назви в списках, поточний трек). */
    val bodyStrong: TextStyle = tvStyle(Fixel, FontWeight.Medium, 20.sp, 28.sp),
    /** Plex Mono 600, 16 sp: поточний час, ініціали, номери. */
    val metaStrong: TextStyle = tvStyle(PlexMono, FontWeight.SemiBold, 16.sp, 22.sp),
)
