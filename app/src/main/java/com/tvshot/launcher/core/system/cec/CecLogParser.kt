package com.tvshot.launcher.core.system.cec

import java.util.Calendar
import java.util.TimeZone

/**
 * Розбір рядків журналу CEC HAL (`logcat -v time -s CEC:D`, LN-26.3). Чистий Kotlin без Android.
 *
 * Формати (час має вигляд `MM-dd HH:mm:ss.SSS`, без року):
 * ```
 * 12-14 12:20:37.576 D/CEC     ( 4051): [cec_rx_loop]msg:84 90 00
 * 12-14 12:08:24.317 D/CEC     ( 4051): [cec_send_message][4 -> f]len:4, body:84 10 00 04 , result:success
 * ```
 * Rx: перший байт — заголовок (джерело в старшій тетраді, приймач у молодшій). Tx: адреси в дужках,
 * тіло починається з коду операції. Усі інші рядки пропускаються.
 */
object CecLogParser {
    const val OP_GIVE_PHYSICAL_ADDRESS = 0x83
    const val OP_REPORT_PHYSICAL_ADDRESS = 0x84
    const val OP_DEVICE_VENDOR_ID = 0x87
    const val OP_GIVE_VENDOR_ID = 0x8C
    const val OP_GIVE_POWER_STATUS = 0x8F
    const val OP_REPORT_POWER_STATUS = 0x90

    private val LINE = Regex("""^(\d{2})-(\d{2}) (\d{2}):(\d{2}):(\d{2})\.(\d{3})\s+\w/CEC\s*\(\s*\d+\):\s*(.*)$""")
    private val RX = Regex("""^\[cec_rx_loop]msg:\s*((?:[0-9a-fA-F]{2}\s*)+)$""")
    private val TX = Regex("""^\[cec_send_message]\[\s*([0-9a-fA-F]) -> ([0-9a-fA-F])]len:\s*\d+,\s*body:((?:\s*[0-9a-fA-F]{2})*)\s*,\s*result:\s*(.*)$""")

    private const val DAY_MS = 86_400_000L
    private const val YEAR_MS = 366 * DAY_MS

    /** Порівнюваний «час без року»: `(місяць·100 + день)·доба + мс від початку доби`. */
    fun stamp(month: Int, day: Int, msOfDay: Long): Long = (month * 100L + day) * DAY_MS + msOfDay

    /** Той самий [stamp] для моменту [millis] за часовим поясом [tz] (пристрою, як і в logcat). */
    fun stampOf(millis: Long, tz: TimeZone = TimeZone.getDefault()): Long {
        val c = Calendar.getInstance(tz).apply { timeInMillis = millis }
        val msOfDay = ((c.get(Calendar.HOUR_OF_DAY) * 60L + c.get(Calendar.MINUTE)) * 60 + c.get(Calendar.SECOND)) * 1000 +
            c.get(Calendar.MILLISECOND)
        return stamp(c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), msOfDay)
    }

    /**
     * `true`, якщо [a] не раніше за [b]. Перехід через Новий рік (різниця понад пів року у
     * від'ємний бік) вважається за обгортку: січневий кадр новіший за груднева мітка.
     */
    fun notBefore(a: Long, b: Long): Boolean {
        val d = a - b
        return if (d < -YEAR_MS / 2) true else if (d > YEAR_MS / 2) false else d >= 0
    }

    /** Один рядок журналу; `null` для сміття й чужих рядків. */
    fun parseLine(line: String): CecFrame? {
        val m = LINE.matchEntire(line.trim()) ?: return null
        val t = m.groupValues.slice(1..6).map(String::toInt)
        val stamp = stamp(t[0], t[1], ((t[2] * 60L + t[3]) * 60 + t[4]) * 1000 + t[5])
        val body = m.groupValues[7]
        RX.matchEntire(body)?.let { rx ->
            val bytes = hexBytes(rx.groupValues[1])
            if (bytes.isEmpty()) return null
            val header = bytes[0]
            return CecFrame(header shr 4, header and 0xF, bytes.getOrNull(1), bytes.drop(2), stamp, CecDirection.Rx)
        }
        TX.matchEntire(body)?.let { tx ->
            val bytes = hexBytes(tx.groupValues[3])
            return CecFrame(
                src = tx.groupValues[1].toInt(16),
                dst = tx.groupValues[2].toInt(16),
                opcode = bytes.getOrNull(0),
                params = bytes.drop(1),
                stamp = stamp,
                direction = CecDirection.Tx,
                acked = tx.groupValues[4].trim() == "success",
            )
        }
        return null
    }

    /** Усі розпізнані кадри з дампа журналу, у порядку появи. */
    fun parse(dump: String): List<CecFrame> = dump.lineSequence().mapNotNull(::parseLine).toList()

    /** Відповідь `Report Power Status` від [src], не старіша за [since]; остання виграє. `null`, якщо немає. */
    fun latestPower(frames: List<CecFrame>, src: Int, since: Long): Ps3Power? =
        frames.lastOrNull {
            it.direction == CecDirection.Rx && it.src == src && it.opcode == OP_REPORT_POWER_STATUS &&
                it.params.isNotEmpty() && notBefore(it.stamp, since)
        }?.let { powerOf(it.params[0]) }

    fun powerOf(code: Int): Ps3Power = when (code) {
        0x00, 0x02 -> Ps3Power.On
        0x01, 0x03 -> Ps3Power.Standby
        else -> Ps3Power.Unknown
    }

    /** Джерела відповідей `Device Vendor ID` із [vendor] (3 байти), не старіші за [since]. */
    fun vendorSources(frames: List<CecFrame>, vendor: List<Int>, since: Long): List<Int> =
        frames.filter {
            it.direction == CecDirection.Rx && it.opcode == OP_DEVICE_VENDOR_ID && it.params == vendor &&
                notBefore(it.stamp, since)
        }.map { it.src }.distinct()

    /** Перша тетрада фізичної адреси пристрою [src] (номер входу HDMI на ТВ) із `Report Physical Address`. */
    fun hdmiPort(frames: List<CecFrame>, src: Int, since: Long): Int? =
        frames.lastOrNull {
            it.direction == CecDirection.Rx && it.src == src && it.opcode == OP_REPORT_PHYSICAL_ADDRESS &&
                it.params.size >= 2 && notBefore(it.stamp, since)
        }?.let { (it.params[0] shr 4).takeIf { n -> n in 1..15 } }

    private fun hexBytes(s: String): List<Int> =
        s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.toInt(16) }
}
