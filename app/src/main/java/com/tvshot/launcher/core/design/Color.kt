package com.tvshot.launcher.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemeMode { Light, Dark }

/** Акценти з однієї зелено-жовтої гами (CLAUDE.md §4). */
enum class Accent { Olive, Moss, Khaki }

/** Нейтральні токени теми (не залежать від акценту). */
@Immutable
class NeutralColors(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val panel: Color,
    val outline: Color,
    val text: Color,
    val textMuted: Color,
    /** Затемнення під меню (з альфою). */
    val scrim: Color,
    /** Екран бездіяльності. */
    val idleBg: Color,
    /** Помилка: текст, іконки, рамки (невірний PIN, збій). Приглушена цегла, а не чистий червоний. */
    val error: Color,
    /** Тло банера чи поля з помилкою; на ньому текст `error`. */
    val errorSoft: Color,
    /** Сигнал тривоги в острівці: заливка значка й плашки (не помилка й не акцент). */
    val alert: Color,
    /** Текст і значок на `alert`. */
    val onAlert: Color,
    /** Сирена в спокої (LN-25.12): той самий значок, синій. Єдиний синій в інтерфейсі, лише тут. */
    val calm: Color,
    val onCalm: Color,
)

/** Колір акценту для пари (тема, акцент). */
@Immutable
class AccentColors(
    /** Фон фокуса й вибраного. */
    val strong: Color,
    /** Перемикачі й прогрес. */
    val mid: Color,
    /** Кільце фокуса, декор, хвиляста лінія. */
    val soft: Color,
    /** Текст на `strong`. */
    val onStrong: Color,
    val onStrongMuted: Color,
)

/**
 * Відтінки статичного декоративного візерунка фону (кільця, сітка, хрестики, «пілюля»).
 * Похідні від палітри власника, взяті з SVG макета (Main / Main-dark-olive). Лише декор.
 * Хвиляста лінія й крапка в макеті використовують `AccentColors.soft` з альфою 0,55 / 0,5.
 */
@Immutable
class PatternColors(
    /** Точкова сітка. */
    val dot: Color,
    /** Велике зовнішнє кільце. */
    val ringOuter: Color,
    /** Пунктирне, внутрішнє кільце й дуга. */
    val ring: Color,
    /** Залите коло в куті. */
    val blob: Color,
    /** Хрестики. */
    val cross: Color,
    /** Контур «пілюлі». */
    val pill: Color,
)

@Immutable
class TvShotColors(
    val mode: ThemeMode,
    val accent: Accent,
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val panel: Color,
    val outline: Color,
    val text: Color,
    val textMuted: Color,
    val scrim: Color,
    val idleBg: Color,
    val error: Color,
    val errorSoft: Color,
    val alert: Color,
    val onAlert: Color,
    val calm: Color,
    val onCalm: Color,
    val strong: Color,
    val mid: Color,
    val soft: Color,
    val onStrong: Color,
    val onStrongMuted: Color,
    val pattern: PatternColors,
)

val LightNeutral = NeutralColors(
    bg = Color(0xFFEBEBD8),
    surface = Color(0xFFF3F3E6),
    surfaceMuted = Color(0xFFDCE0C6),
    panel = Color(0xFFE2E4CD),
    outline = Color(0xFFD9DBC4),
    text = Color(0xFF455230),
    textMuted = Color(0xFF55663A),
    scrim = Color(0xFF2E3820).copy(alpha = 0.42f),
    idleBg = Color(0xFF2E3820),
    error = Color(0xFF9C4A2E),
    errorSoft = Color(0xFFF1DED2),
    alert = Color(0xFFA84B2B),
    onAlert = Color(0xFFFBEDE4),
    calm = Color(0xFF3F6E9C),
    onCalm = Color(0xFFEEF3F8),
)

val DarkNeutral = NeutralColors(
    bg = Color(0xFF1C2318),
    surface = Color(0xFF252D20),
    surfaceMuted = Color(0xFF313B29),
    panel = Color(0xFF283022),
    outline = Color(0xFF364130),
    text = Color(0xFFE6E6D2),
    textMuted = Color(0xFFA8B293),
    scrim = Color(0xFF000000).copy(alpha = 0.62f),
    idleBg = Color(0xFF12160F),
    error = Color(0xFFE0A088),
    errorSoft = Color(0xFF3A2A22),
    alert = Color(0xFFA84B2B),
    onAlert = Color(0xFFFBEDE4),
    calm = Color(0xFF3F6E9C),
    onCalm = Color(0xFFEEF3F8),
)

val LightPattern = PatternColors(
    dot = Color(0xFFCFD4B7),
    ringOuter = Color(0xFFDADDC4),
    ring = Color(0xFFD2D6BB),
    blob = Color(0xFFE2E4CD),
    cross = Color(0xFFB4BC9C),
    pill = Color(0xFFC9CFB0),
)

val DarkPattern = PatternColors(
    dot = Color(0xFF2F3827),
    ringOuter = Color(0xFF28301F),
    ring = Color(0xFF2B3424),
    blob = Color(0xFF283022),
    cross = Color(0xFF3C4733),
    pill = Color(0xFF333D2A),
)

fun neutralColors(mode: ThemeMode): NeutralColors =
    if (mode == ThemeMode.Light) LightNeutral else DarkNeutral

fun patternColors(mode: ThemeMode): PatternColors =
    if (mode == ThemeMode.Light) LightPattern else DarkPattern

fun accentColors(mode: ThemeMode, accent: Accent): AccentColors = when (mode) {
    ThemeMode.Light -> when (accent) {
        Accent.Olive -> AccentColors(
            strong = Color(0xFF455230), mid = Color(0xFF637545), soft = Color(0xFF9BA685),
            onStrong = Color(0xFFEBEBD8), onStrongMuted = Color(0xFFC9D0B5),
        )
        Accent.Moss -> AccentColors(
            strong = Color(0xFF3D5A3E), mid = Color(0xFF5A7A57), soft = Color(0xFF9DB89A),
            onStrong = Color(0xFFEEF3E6), onStrongMuted = Color(0xFFCBDCC6),
        )
        Accent.Khaki -> AccentColors(
            strong = Color(0xFF6B5F2E), mid = Color(0xFF8C7E45), soft = Color(0xFFC9BD87),
            onStrong = Color(0xFFF6F1DE), onStrongMuted = Color(0xFFE3DAB4),
        )
    }
    ThemeMode.Dark -> when (accent) {
        Accent.Olive -> AccentColors(
            strong = Color(0xFF8E9A74), mid = Color(0xFF6F7E52), soft = Color(0xFFC4CCA9),
            onStrong = Color(0xFF1A2015), onStrongMuted = Color(0xFF26301C),
        )
        Accent.Moss -> AccentColors(
            strong = Color(0xFF8FAE8A), mid = Color(0xFF5A7A57), soft = Color(0xFFC6D8C1),
            onStrong = Color(0xFF142013), onStrongMuted = Color(0xFF213020),
        )
        Accent.Khaki -> AccentColors(
            strong = Color(0xFFC2B37A), mid = Color(0xFF8C7E45), soft = Color(0xFFE4DAB0),
            onStrong = Color(0xFF221D0B), onStrongMuted = Color(0xFF3A3216),
        )
    }
}

/** Збирає токени для пари (тема, акцент) з нейтрального набору й набору акценту. */
fun tvShotColors(mode: ThemeMode, accent: Accent): TvShotColors {
    val n = neutralColors(mode)
    val a = accentColors(mode, accent)
    return TvShotColors(
        mode = mode, accent = accent,
        bg = n.bg, surface = n.surface, surfaceMuted = n.surfaceMuted, panel = n.panel,
        outline = n.outline, text = n.text, textMuted = n.textMuted, scrim = n.scrim,
        idleBg = n.idleBg, error = n.error, errorSoft = n.errorSoft,
        alert = n.alert, onAlert = n.onAlert, calm = n.calm, onCalm = n.onCalm,
        strong = a.strong, mid = a.mid, soft = a.soft,
        onStrong = a.onStrong, onStrongMuted = a.onStrongMuted,
        pattern = patternColors(mode),
    )
}

/** Тема за замовчуванням: світла, Олива. */
val TvShotPalette = tvShotColors(ThemeMode.Light, Accent.Olive)
