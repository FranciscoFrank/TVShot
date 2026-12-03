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
)
