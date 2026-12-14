package com.tvshot.launcher.core.system.cec

/**
 * Стан живлення пристрою на шині CEC (LN-26.3). Відповідь `Report Power Status` (0x90):
 * `00` і `02` (вмикається) дають [On], `01` і `03` (вимикається) дають [Standby],
 * решта кодів і відсутність відповіді дають [Unknown].
 */
enum class Ps3Power { On, Standby, Unknown }

/** Напрям кадру в журналі HAL: прийнятий (`cec_rx_loop`) чи надісланий HAL (`cec_send_message`). */
enum class CecDirection { Rx, Tx }

/**
 * Кадр CEC із журналу HAL. [src] і [dst] — логічні адреси 0..15, [opcode] `null` для кадру-опитування
 * без тіла, [params] — решта байтів. [stamp] — час із журналу ([CecLogParser.stamp]); [acked] лише
 * для [CecDirection.Tx]: `true` для `result:success`, інакше `false`; для Rx `null`.
 */
data class CecFrame(
    val src: Int,
    val dst: Int,
    val opcode: Int?,
    val params: List<Int>,
    val stamp: Long,
    val direction: CecDirection,
    val acked: Boolean? = null,
)
