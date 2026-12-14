package com.tvshot.launcher.core.system.cec

import android.content.Context
import android.util.Log
import com.tvshot.launcher.core.system.SystemCapabilities
import com.tvshot.launcher.core.system.cpu.SystemControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Клієнт HDMI-CEC через HAL приставки (LN-26.3, лише збірка `system`).
 *
 * Надсилання: кадр у hex (`48 8f`, заголовок першим) пишемо у `/sys/class/cec/cmd` через
 * [SystemControl.writeSysFs] (сервіс `system_control` працює від root). Відповіді HAL лише логує
 * (тег `CEC`), тож читаємо їх одноразовим `logcat -d` (дозвіл `READ_LOGS`); довгоживучого
 * процесу logcat немає. Власні кадри, записані в sysfs, у журнал як `cec_send_message` не потрапляють.
 *
 * Усе виконується на `Dispatchers.IO`. [sysfsWriter] і [logDump] підміняються в тестах.
 */
class CecClient(
    private val granted: (String) -> Boolean,
    private val sysfsWriter: (String, String) -> Boolean = SystemControl::writeSysFs,
    private val logDump: () -> String? = ::dumpCecLog,
    private val now: () -> Long = System::currentTimeMillis,
    private val replyWaitMs: Long = Ps3Logic.REPLY_WAIT_MS,
) {
    /** Адреса PS3, знайдена за vendor ID чи підтверджена відповіддю; кеш на час життя процесу. */
    @Volatile
    var ps3Address: Int? = null
        private set

    /** Потрібні обидва дозволи: читання журналу й запис через `system_control`. */
    val available: Boolean
        get() = granted(READ_LOGS) && granted(SYSTEM_CONTROL)

    /** Записує кадр [frame] у `/sys/class/cec/cmd`; `false`, якщо `system_control` відмовив. */
    suspend fun send(frame: String): Boolean = withContext(Dispatchers.IO) { sysfsWriter(CEC_CMD, frame) }

    /** Стан живлення пристрою [addr]; `null`, якщо кадр не надіслано чи відповіді немає. */
    suspend fun queryPower(addr: Int): Ps3Power? {
        val since = CecLogParser.stampOf(now())
        if (!send(Ps3Logic.givePowerStatus(addr))) return null
        return CecLogParser.latestPower(readFrames(), addr, since)
    }

    /**
     * Шукає PS3: питаємо vendor ID в усіх кандидатів ([Ps3Logic.CANDIDATES]) одним проходом і
     * беремо того, хто відповів `08 00 46` (Sony). Знайдену адресу кешуємо; `null`, якщо не знайдено.
     */
    suspend fun findPs3(): Int? {
        ps3Address?.let { return it }
        val since = CecLogParser.stampOf(now())
        var sent = false
        for (addr in Ps3Logic.CANDIDATES) sent = send(Ps3Logic.giveVendorId(addr)) || sent
        if (!sent) return null
        val found = CecLogParser.vendorSources(readFrames(), Ps3Logic.SONY_VENDOR, since)
            .firstOrNull { it in Ps3Logic.CANDIDATES }
        if (found != null) ps3Address = found
        return found
    }

    /** Запам'ятати адресу, підтверджену відповіддю на опитування живлення (запасний варіант без vendor ID). */
    fun confirmAddress(addr: Int) {
        ps3Address = addr
    }

    /** Номер входу HDMI на ТВ (перша тетрада фізичної адреси [addr]); `null`, якщо відповіді немає. */
    suspend fun queryHdmiPort(addr: Int): Int? {
        val since = CecLogParser.stampOf(now())
        if (!send(Ps3Logic.givePhysicalAddress(addr))) return null
        return CecLogParser.hdmiPort(readFrames(), addr, since)
    }

    /** Чекає відповіді й розбирає свіжий дамп журналу. */
    private suspend fun readFrames(): List<CecFrame> {
        delay(replyWaitMs)
        val dump = withContext(Dispatchers.IO) { logDump() } ?: return emptyList()
        return CecLogParser.parse(dump)
    }

    companion object {
        const val CEC_CMD = "/sys/class/cec/cmd"
        const val READ_LOGS = "android.permission.READ_LOGS"
        const val SYSTEM_CONTROL = "droidlogic.permission.SYSTEM_CONTROL"
        private const val TAG = "CecClient"

        fun create(context: Context): CecClient {
            val caps = SystemCapabilities(context)
            return CecClient(caps::granted)
        }

        /** Одноразовий дамп останніх 200 рядків журналу CEC; `null` при збої. */
        fun dumpCecLog(): String? = runCatching {
            val p = ProcessBuilder("logcat", "-d", "-v", "time", "-s", "CEC:D", "-t", "200")
                .redirectErrorStream(true).start()
            try {
                val text = p.inputStream.bufferedReader().readText()
                p.waitFor()
                text
            } finally {
                p.destroy()
            }
        }.onFailure { Log.w(TAG, "logcat failed", it) }.getOrNull()
    }
}
