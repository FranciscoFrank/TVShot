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

/**
 * Барви сезонного оформлення (LN-29), згруповані за сезонами: файл сезону читає лише свою групу
 * ([WinterColors], [HalloweenColors], [SummerColors]). Лише похідні від палітри власника: теплі
 * тони (гарбуз, лампочки, сонце, пісок) приглушені в дусі `error` / `alert` (цегла й хакі, а не
 * чисті помаранчевий чи червоний), щоб не сперечатися з оливою.
 *
 * Контраст декору (це не текст, тож достатньо ≥ 1,5:1 до фону чи рамки):
 * - сніг на світлому `bg` `#EBEBD8` майже невидимий сам (білий на кремовому ≈ 1,2:1), тому кожна
 *   цятка й «шапка» має контур `snowEdge` (`soft` оливи `#9BA685`, ≈ 2,1:1 до `bg`) і читається як
 *   білий сніг із тонкою тінню. У темній темі сніг світліший за `bg` `#1C2318` у ≈ 13 разів, а
 *   контур лише делікатно підкреслює форму.
 * - Гарбуз, сонце, лампочки й пісок темніші чи насиченіші за `bg` обох тем; пісок і мушлі
 *   мають контур (`sandEdge`, `shellEdge`).
 */
@Immutable
class SeasonColors(
    val winter: WinterColors,
    val halloween: HalloweenColors,
    val summer: SummerColors,
)

/** Зима: сніг, дріт і лампочки гірлянди. */
@Immutable
class WinterColors(
    /** Сніжинки, цятки й «шапки» снігу. */
    val snow: Color,
    /** Контур снігу: потрібен на світлій темі, де білий майже зливається з `bg`. */
    val snowEdge: Color,
    val wire: Color,
    /** Лампочки гірлянди (чергуються): бурштин, цегла, листя, крем. */
    val bulbAmber: Color,
    val bulbBrick: Color,
    val bulbLeaf: Color,
    val bulbCream: Color,
    /** Бурульки: водянистий відтінок снігу, лише з контуром `snowEdge`. */
    val ice: Color,
    /** Ялинка. */
    val fir: Color,
    /** Вугілля, капелюх і ґудзики сніговика (темне на білому снігу в обох темах). */
    val coal: Color,
)

/** Гелловін: гарбуз, павутина, силуети павучка й кажанчика. */
@Immutable
class HalloweenColors(
    val pumpkin: Color,
    val pumpkinStem: Color,
    val pumpkinFace: Color,
    val web: Color,
    /** Силуети павучка, кажанчика й відьомського капелюха. */
    val ink: Color,
    /** Привидики: тіло й контур (як сніг узимку, на світлому `bg` потрібен контур). */
    val ghost: Color,
    val ghostEdge: Color,
    /** Місяць: диск, контур і кратери. */
    val moon: Color,
    val moonEdge: Color,
    val crater: Color,
    /** Цукерки (цегла й листя) і цукрова кукурудза (жовта, оранжева, біла). */
    val candyA: Color,
    val candyB: Color,
    val cornYellow: Color,
    val cornOrange: Color,
    val cornWhite: Color,
    /** Контур цукерок і свічок на світлому `bg` (хакі, похідна від `sandEdge`). */
    val edge: Color,
    /** Свічки: віск, полум'я й серцевина полум'я. */
    val wax: Color,
    val flame: Color,
    val flameCore: Color,
    /** Зірочки. */
    val star: Color,
)

/** Літо: піщаний замок, мушля, сонечко. */
@Immutable
class SummerColors(
    val sand: Color,
    val sandEdge: Color,
    /** Прапорець на замку. */
    val flag: Color,
    val shell: Color,
    val shellEdge: Color,
    val sun: Color,
    /** Товстий темно-коричневий контур замків і дрібних фігур. */
    val outline: Color,
    /** Заливка веж замку: світліша за `sand` (дюна, насип), щоб замок читався. */
    val sandLight: Color,
    /** Тінь веж замку з правого боку. */
    val sandShade: Color,
    /** Цятки фактури піску. */
    val sandDot: Color,
    /** Чайки: штрих літери M. */
    val gull: Color,
    /** Хвилі: приглушений зелено-бірюзовий. */
    val wave: Color,
    /** Морська зірка. */
    val starfish: Color,
)

val LightSeason = SeasonColors(
    winter = WinterColors(
        snow = Color(0xFFFBFBF3), snowEdge = Color(0xFF9BA685), wire = Color(0xFF637545),
        bulbAmber = Color(0xFFC79A3B), bulbBrick = Color(0xFFB5583A),
        bulbLeaf = Color(0xFF7E9A5C), bulbCream = Color(0xFFE0C97A),
        ice = Color(0xFFE3EEE6), fir = Color(0xFF3D5A3E), coal = Color(0xFF455230),
    ),
    halloween = HalloweenColors(
        pumpkin = Color(0xFFC27A3E), pumpkinStem = Color(0xFF637545), pumpkinFace = Color(0xFF3A4528),
        web = Color(0xFF9BA685), ink = Color(0xFF455230),
        ghost = Color(0xFFFBFBF3), ghostEdge = Color(0xFF9BA685),
        moon = Color(0xFFE3CD86), moonEdge = Color(0xFFB59A4E), crater = Color(0xFFCDB462),
        candyA = Color(0xFFB5583A), candyB = Color(0xFF7E9A5C),
        cornYellow = Color(0xFFD9A93E), cornOrange = Color(0xFFC27A3E), cornWhite = Color(0xFFFBFBF3),
        edge = Color(0xFFA08C55),
        wax = Color(0xFFF3E9C8), flame = Color(0xFFE0A23A), flameCore = Color(0xFFF6E7A8),
        star = Color(0xFFC79A3B),
    ),
    summer = SummerColors(
        sand = Color(0xFFC9B27A), sandEdge = Color(0xFFA08C55), flag = Color(0xFFB5583A),
        shell = Color(0xFFE6CDAE), shellEdge = Color(0xFFB08F6A), sun = Color(0xFFD9A93E),
        outline = Color(0xFF5A4727), sandLight = Color(0xFFE6D6A0), sandShade = Color(0xFFCDB679),
        sandDot = Color(0xFFB59C5C), gull = Color(0xFF5A4727), wave = Color(0xFF6E8F86),
        starfish = Color(0xFFD08A48),
    ),
)

val DarkSeason = SeasonColors(
    winter = WinterColors(
        snow = Color(0xFFEEF0E0), snowEdge = Color(0xFF8E9A74), wire = Color(0xFF8E9A74),
        bulbAmber = Color(0xFFD8B35E), bulbBrick = Color(0xFFD07E62),
        bulbLeaf = Color(0xFFA3BD82), bulbCream = Color(0xFFF0E2A8),
        ice = Color(0xFFD2E0D6), fir = Color(0xFF5A7A57), coal = Color(0xFF252D20),
    ),
    halloween = HalloweenColors(
        pumpkin = Color(0xFFD99256), pumpkinStem = Color(0xFF8E9A74), pumpkinFace = Color(0xFF1C2318),
        web = Color(0xFF6F7E52), ink = Color(0xFFA8B293),
        ghost = Color(0xFFE6E6D2), ghostEdge = Color(0xFF8E9A74),
        moon = Color(0xFFEAD99A), moonEdge = Color(0xFFC2B37A), crater = Color(0xFFD4C27E),
        candyA = Color(0xFFD07E62), candyB = Color(0xFFA3BD82),
        cornYellow = Color(0xFFE3BC5A), cornOrange = Color(0xFFD99256), cornWhite = Color(0xFFE6E6D2),
        edge = Color(0xFF8C7E45),
        wax = Color(0xFFE6DDBA), flame = Color(0xFFE3BC5A), flameCore = Color(0xFFFFF1BF),
        star = Color(0xFFE0C97A),
    ),
    summer = SummerColors(
        sand = Color(0xFFB8A56E), sandEdge = Color(0xFF8C7E45), flag = Color(0xFFD07E62),
        shell = Color(0xFFD9BE9C), shellEdge = Color(0xFFB08F6A), sun = Color(0xFFE3BC5A),
        outline = Color(0xFF30280F), sandLight = Color(0xFFD9C78F), sandShade = Color(0xFFB8A56E),
        sandDot = Color(0xFF8C7A47), gull = Color(0xFFD9CFA8), wave = Color(0xFF86AB9C),
        starfish = Color(0xFFE0A262),
    ),
)

fun seasonColors(mode: ThemeMode): SeasonColors =
    if (mode == ThemeMode.Light) LightSeason else DarkSeason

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
    val season: SeasonColors,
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

/**
 * Субтитри поверх відео (LN-33.7): не залежать від теми лаунчера, бо тло — сам кадр. Світлий —
 * `surface` світлої теми, теплий — `soft` хакі темної, плашка — `idleBg` темної.
 */
object SubtitleColors {
    val light = Color(0xFFF3F3E6)
    val warm = Color(0xFFE4DAB0)
    val plate = Color(0xFF12160F)
    /** Напівпрозоре тло й тінь «контуру». */
    val shade = Color(0xFF000000)
    /** Кадр у перегляді налаштувань: `idleBg` світлої теми, світліший за плашку. */
    val previewFrame = Color(0xFF2E3820)
}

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
        season = seasonColors(mode),
    )
}

/** Тема за замовчуванням: світла, Олива. */
val TvShotPalette = tvShotColors(ThemeMode.Light, Accent.Olive)
