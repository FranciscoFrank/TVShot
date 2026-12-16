package com.tvshot.launcher.core.system.cec

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * Чиста логіка керування PS3 по CEC (LN-26.3–26.5): кадри, інтервали, рішення про показ.
 * Наша логічна адреса на шині — 4 (приставка, тип Playback), PS3 за замовчуванням — 8.
 */
object Ps3Logic {
    /** Логічна адреса приставки (джерело кадрів). */
    const val SELF_ADDRESS = 4

    /** Адреса PS3, якщо виявлення за vendor ID нічого не дало. */
    const val FALLBACK_ADDRESS = 8

    /** Кандидати на адресу PS3: пристрої відтворення. */
    val CANDIDATES = listOf(8, 0xB, 9)

    /** Vendor ID Sony: `08 00 46`. */
    val SONY_VENDOR = listOf(0x08, 0x00, 0x46)

    /** Номер входу HDMI за замовчуванням, коли фізичну адресу PS3 дізнатися не вдалося. */
    const val DEFAULT_HDMI_PORT = 2

    /** Опитування стану на головному екрані (лише в `STARTED`). */
    const val POLL_INTERVAL_MS = 15_000L

    /** Через скільки після дії перечитати стан: PS3 вмикається й вимикається не миттєво. */
    const val REFRESH_AFTER_ACTION_MS = 5_000L

    /** Скільки чекати відповіді після надсилання, перш ніж читати журнал. */
    const val REPLY_WAIT_MS = 1_500L

    private fun frame(dst: Int, vararg body: Int): String =
        (listOf(SELF_ADDRESS shl 4 or (dst and 0xF)) + body.toList()).joinToString(" ") { "%02x".format(it) }

    /** Байти кадру з рядка `48 8f`; `null`, якщо рядок порожній, задовгий (> 16) чи не hex. */
    fun frameBytes(frame: String): ByteArray? {
        val parts = frame.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > 16) return null
        val bytes = parts.map { p -> p.takeIf { it.length <= 2 }?.toIntOrNull(16) ?: return null }
        return ByteArray(bytes.size) { bytes[it].toByte() }
    }

    fun givePowerStatus(addr: Int) = frame(addr, CecLogParser.OP_GIVE_POWER_STATUS)

    fun giveVendorId(addr: Int) = frame(addr, CecLogParser.OP_GIVE_VENDOR_ID)

    fun givePhysicalAddress(addr: Int) = frame(addr, CecLogParser.OP_GIVE_PHYSICAL_ADDRESS)

    /** `Standby` (0x36) на адресу PS3. */
    fun standby(addr: Int) = frame(addr, 0x36)

    /** Увімкнення: User Control Pressed «Power On Function» (0x44 0x6d), потім Released (0x45). */
    fun powerOn(addr: Int) = listOf(frame(addr, 0x44, 0x6d), frame(addr, 0x45))

    /**
     * Кадри дії для поточного стану: у режимі очікування вмикаємо, увімкнену вимикаємо; для
     * [Ps3Power.Unknown] і `null` дії немає.
     */
    fun toggleFrames(power: Ps3Power?, addr: Int): List<String>? = when (power) {
        Ps3Power.Standby -> powerOn(addr)
        Ps3Power.On -> listOf(standby(addr))
        else -> null
    }

    /** Індикатор показуємо, лише коли CEC доступний і PS3 відповів на опитування. */
    fun indicatorVisible(available: Boolean, power: Ps3Power?): Boolean = available && power != null

    /** Підпис стану в індикаторі: `null` — нічого показувати. */
    fun stateText(power: Ps3Power?): UiText? = when (power) {
        Ps3Power.On -> UiText.res(R.string.core_ps3_on)
        Ps3Power.Standby -> UiText.res(R.string.core_ps3_off)
        else -> null
    }

    fun powerOnNotice(hdmiPort: Int): UiText = UiText.res(R.string.core_ps3_powering_on, hdmiPort)

    val POWER_OFF_NOTICE: UiText = UiText.res(R.string.core_ps3_powering_off)

    val SEND_FAILED_NOTICE: UiText = UiText.res(R.string.core_ps3_send_failed)
}
