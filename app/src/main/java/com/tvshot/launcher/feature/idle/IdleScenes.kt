package com.tvshot.launcher.feature.idle

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Шар пагорбів: [base] — середня висота гребеня (частка висоти екрана), далі дві синусоїди. */
class HillLayer(
    val base: Float,
    val amp1: Float,
    val freq1: Float,
    val phase1: Float,
    val amp2: Float,
    val freq2: Float,
    val phase2: Float,
    val role: SceneRole,
) {
    /** Висота гребеня в точці [x] (частка ширини 0..1), обмежена 0..1. */
    fun y(x: Float): Float {
        val v = base + amp1 * sin(2 * PI * (freq1 * x + phase1)).toFloat() + amp2 * sin(2 * PI * (freq2 * x + phase2)).toFloat()
        return v.coerceIn(0f, 1f)
    }
}

/** Хвиляста лінія («Хвиля» з логотипа): [y] — середня висота, [amp] — розмах, [freq] — хвиль на екран. */
class WaveLine(val y: Float, val amp: Float, val freq: Float, val phase: Float, val width: Float, val role: SceneRole)

/** Небесне тіло (сонце вдень, місяць у темній темі) з [rings] концентричними кільцями навколо. */
class Celestial(val cx: Float, val cy: Float, val r: Float, val rings: Int)

/** Колірні ролі сцени; значення беруться з токенів теми (див. [ScenePalette]). */
enum class SceneRole { Sky, Celestial, Far, Mid, Near, Line }

/** Опис векторної сцени в нормалізованих координатах 0..1 (ширина × висота кадру). */
class SceneSpec(
    val name: String,
    val celestial: Celestial?,
    val hills: List<HillLayer>,
    val waves: List<WaveLine>,
)

/** Кольори сцени (ARGB) з токенів теми й акценту; без Android, тож тестується в JVM. */
class ScenePalette(
    val sky: Int,
    val celestial: Int,
    val ring: Int,
    val far: Int,
    val mid: Int,
    val near: Int,
    val line: Int,
) {
    fun of(role: SceneRole): Int = when (role) {
        SceneRole.Sky -> sky
        SceneRole.Celestial -> celestial
        SceneRole.Far -> far
        SceneRole.Mid -> mid
        SceneRole.Near -> near
        SceneRole.Line -> line
    }

    companion object {
        /**
         * Світла тема: небо `surfaceMuted`, шари `soft` → `mid` → `strong` (як у заглушці фото).
         * Темна: небо `idleBg`, шари — суміші `idleBg` з акцентом `mid` (далі світліші, ближче темніші),
         * місяць — `soft`. Лише похідні від токенів: нових відтінків поза гамою немає.
         */
        fun of(
            dark: Boolean,
            idleBg: Int,
            bg: Int,
            surface: Int,
            surfaceMuted: Int,
            soft: Int,
            mid: Int,
            strong: Int,
        ): ScenePalette = if (!dark) {
            ScenePalette(surfaceMuted, surface, blend(surfaceMuted, soft, 0.5f), soft, mid, strong, soft)
        } else {
            ScenePalette(idleBg, soft, blend(idleBg, mid, 0.4f), blend(idleBg, mid, 0.5f), blend(idleBg, mid, 0.3f), bg, blend(idleBg, soft, 0.6f))
        }

        /** Лінійна суміш двох ARGB; [t] = 0 дає [a], 1 дає [b]. Результат непрозорий. */
        fun blend(a: Int, b: Int, t: Float): Int {
            fun ch(shift: Int): Int {
                val x = (a shr shift) and 0xFF
                val y = (b shr shift) and 0xFF
                return (x + (y - x) * t).toInt().coerceIn(0, 255)
            }
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }
}

/** Набір сцен «Ілюстрації» (LN-12.8) і вибір наступної. */
object IdleScenes {
    val all: List<SceneSpec> = listOf(
        SceneSpec(
            "Пагорби",
            Celestial(0.30f, 0.27f, 0.10f, rings = 0),
            listOf(
                HillLayer(0.58f, 0.10f, 0.9f, 0.10f, 0.04f, 2.1f, 0.30f, SceneRole.Far),
                HillLayer(0.72f, 0.07f, 1.1f, 0.55f, 0.03f, 2.6f, 0.10f, SceneRole.Mid),
                HillLayer(0.88f, 0.05f, 0.8f, 0.20f, 0.02f, 2.2f, 0.70f, SceneRole.Near),
            ),
            emptyList(),
        ),
        SceneSpec(
            "Хвиля",
            Celestial(0.72f, 0.24f, 0.07f, rings = 0),
            listOf(
                HillLayer(0.80f, 0.04f, 1.0f, 0.15f, 0.02f, 2.4f, 0.40f, SceneRole.Mid),
                HillLayer(0.92f, 0.03f, 0.9f, 0.60f, 0.015f, 2.0f, 0.20f, SceneRole.Near),
            ),
            listOf(
                WaveLine(0.50f, 0.05f, 2.0f, 0.00f, 0.008f, SceneRole.Line),
                WaveLine(0.60f, 0.045f, 2.0f, 0.12f, 0.006f, SceneRole.Far),
                WaveLine(0.69f, 0.04f, 2.0f, 0.24f, 0.005f, SceneRole.Far),
            ),
        ),
        SceneSpec(
            "Кільця",
            Celestial(0.50f, 0.44f, 0.12f, rings = 4),
            listOf(
                HillLayer(0.80f, 0.04f, 0.7f, 0.30f, 0.02f, 1.9f, 0.10f, SceneRole.Mid),
                HillLayer(0.90f, 0.03f, 1.2f, 0.00f, 0.015f, 2.8f, 0.50f, SceneRole.Near),
            ),
            emptyList(),
        ),
        SceneSpec(
            "Долина",
            Celestial(0.78f, 0.30f, 0.08f, rings = 1),
            listOf(
                HillLayer(0.50f, 0.16f, 1.6f, 0.25f, 0.05f, 3.3f, 0.60f, SceneRole.Far),
                HillLayer(0.68f, 0.10f, 1.2f, 0.70f, 0.04f, 2.9f, 0.20f, SceneRole.Mid),
                HillLayer(0.86f, 0.06f, 0.9f, 0.45f, 0.02f, 2.5f, 0.00f, SceneRole.Near),
            ),
            emptyList(),
        ),
        SceneSpec(
            "Обрій",
            Celestial(0.20f, 0.32f, 0.05f, rings = 2),
            listOf(HillLayer(0.90f, 0.03f, 0.8f, 0.35f, 0.012f, 2.3f, 0.15f, SceneRole.Near)),
            listOf(
                WaveLine(0.46f, 0.03f, 1.5f, 0.00f, 0.006f, SceneRole.Far),
                WaveLine(0.54f, 0.035f, 1.5f, 0.10f, 0.007f, SceneRole.Line),
                WaveLine(0.62f, 0.03f, 1.5f, 0.20f, 0.006f, SceneRole.Mid),
                WaveLine(0.70f, 0.025f, 1.5f, 0.30f, 0.005f, SceneRole.Far),
                WaveLine(0.78f, 0.02f, 1.5f, 0.40f, 0.005f, SceneRole.Mid),
            ),
        ),
    )

    /** Випадкова сцена, що не збігається з [previous] (немає повтору поспіль). */
    fun next(previous: Int?, random: Random): Int {
        val n = all.size
        if (previous == null || previous !in 0 until n) return random.nextInt(n)
        return (previous + 1 + random.nextInt(n - 1)) % n
    }
}
