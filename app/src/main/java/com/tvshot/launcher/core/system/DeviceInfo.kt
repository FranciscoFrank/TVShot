package com.tvshot.launcher.core.system

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import java.io.File
import java.util.Locale

/** Сирі дані про пристрій для картки «Про пристрій» (LN-7.4). Усі поля необов'язкові. */
data class DeviceFacts(
    val model: String,
    val platform: String?,
    val cpuPart: String?,
    val cores: Int?,
    val maxFreqKhz: Long?,
    val memTotalBytes: Long?,
    val dataTotalBytes: Long?,
    val androidRelease: String,
    val is64Bit: Boolean,
    val securityPatch: String?,
    val wifiChip: String?,
    val adbEnabled: Boolean,
    val adbTcpPort: Int?,
)

/** Рядки картки в порядку макета. Чиста логіка, покрита тестами. */
object DeviceInfoFormat {
    private val socByPlatform = mapOf(
        "gxbb" to "S905",
        "gxl" to "S905X",
        "gxm" to "S912",
        "g12a" to "S905X2",
        "sm1" to "S905X3",
    )

    private val coreByPart = mapOf(
        "0xd03" to "A53",
        "0xd04" to "A35",
        "0xd05" to "A55",
        "0xd07" to "A57",
        "0xd08" to "A72",
    )

    fun cpu(platform: String?, cpuPart: String?, cores: Int?): String? {
        val soc = platform?.lowercase(Locale.ROOT)?.let { socByPlatform[it] ?: it }
        val core = cpuPart?.lowercase(Locale.ROOT)?.let(coreByPart::get)
        val count = when {
            cores == null -> null
            core != null -> "$cores×$core"
            else -> "ядер: $cores"
        }
        return listOfNotNull(soc, count).joinToString(" · ").ifEmpty { null }
    }

    /** `1512000` kHz → «1,5 ГГц». */
    fun frequency(khz: Long?): String? = when {
        khz == null || khz <= 0 -> null
        khz >= 1_000_000 -> String.format(Locale.ROOT, "%.1f ГГц", khz / 1e6).replace('.', ',')
        else -> "${khz / 1000} МГц"
    }

    /** Номінал (найближчий степінь двійки в ГБ) і те, що бачить система: «1 ГБ (818 МБ)». */
    fun memory(totalBytes: Long?): String? {
        if (totalBytes == null || totalBytes <= 0) return null
        val mb = Math.round(totalBytes / (1024.0 * 1024))
        var nominalGb = 1L
        while (nominalGb * 1024 < mb) nominalGb *= 2
        return "$nominalGb ГБ ($mb МБ)"
    }

    /** Розмір `/data`: «4,6 ГБ». */
    fun storage(totalBytes: Long?): String? {
        if (totalBytes == null || totalBytes <= 0) return null
        val gb = totalBytes / (1024.0 * 1024 * 1024)
        return String.format(Locale.ROOT, "%.1f ГБ", gb).replace('.', ',')
    }

    fun android(release: String, is64Bit: Boolean): String = "$release · ${if (is64Bit) 64 else 32}-біт"

    fun adbHint(enabled: Boolean, tcpPort: Int?): String = when {
        !enabled -> "вимкнено · змінюється в параметрах розробника"
        tcpPort != null && tcpPort > 0 -> "порт $tcpPort · вимкни після налагодження"
        else -> "лише USB · мережевий порт не відкрито"
    }

    fun rows(f: DeviceFacts): List<Pair<String, String>> = buildList {
        cpu(f.platform, f.cpuPart, f.cores)?.let { add("Процесор" to it) }
        frequency(f.maxFreqKhz)?.let { add("Частота" to it) }
        memory(f.memTotalBytes)?.let { add("Памʼять" to it) }
        storage(f.dataTotalBytes)?.let { add("Сховище /data" to it) }
        add("Android" to android(f.androidRelease, f.is64Bit))
        f.securityPatch?.takeIf { it.isNotBlank() }?.let { add("Патч безпеки" to it) }
        f.wifiChip?.takeIf { it.isNotBlank() }?.let { add("Wi-Fi" to it) }
    }

    /** Значення `CPU part` з `/proc/cpuinfo`. */
    fun cpuPart(cpuinfo: String): String? = cpuinfo.lineSequence()
        .firstOrNull { it.startsWith("CPU part") }
        ?.substringAfter(':')?.trim()?.takeIf { it.isNotEmpty() }
}

/** Читає [DeviceFacts]. Блокуючий I/O: викликати лише з фонового потоку. */
class DeviceInfoReader(context: Context) {
    private val appContext = context.applicationContext

    fun read(): DeviceFacts = DeviceFacts(
        model = Build.MODEL,
        platform = prop("ro.board.platform"),
        cpuPart = readText("/proc/cpuinfo")?.let(DeviceInfoFormat::cpuPart),
        cores = readText("/sys/devices/system/cpu/present")?.let(CpuPresentParser::coreCount),
        maxFreqKhz = readText("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")?.trim()?.toLongOrNull(),
        memTotalBytes = readText("/proc/meminfo")?.let(MemInfoParser::parse)?.totalBytes,
        dataTotalBytes = runCatching { StatFs(Environment.getDataDirectory().path).totalBytes }.getOrNull(),
        androidRelease = Build.VERSION.RELEASE,
        is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty(),
        securityPatch = Build.VERSION.SECURITY_PATCH,
        wifiChip = prop("wlan.vendor.name"),
        adbEnabled = Settings.Global.getInt(appContext.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1,
        adbTcpPort = prop("service.adb.tcp.port")?.toIntOrNull(),
    )

    private fun readText(path: String): String? = runCatching { File(path).readText() }.getOrNull()

    /**
     * `android.os.SystemProperties.get` через рефлексію: публічного API для пропсів немає.
     * Ціль одна (API 23, без обмежень на приховані API), а збій дає `null` і рядок просто
     * зникає з картки.
     */
    @SuppressLint("PrivateApi")
    private fun prop(key: String): String? = runCatching {
        val cls = Class.forName("android.os.SystemProperties")
        cls.getMethod("get", String::class.java).invoke(null, key) as String
    }.getOrNull()?.takeIf { it.isNotBlank() }
}
