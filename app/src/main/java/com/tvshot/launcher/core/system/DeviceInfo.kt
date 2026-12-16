package com.tvshot.launcher.core.system

import android.content.Context
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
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

    fun cpu(platform: String?, cpuPart: String?, cores: Int?): UiText? {
        val soc = platform?.lowercase(Locale.ROOT)?.let { UiText.Raw(socByPlatform[it] ?: it) }
        val core = cpuPart?.lowercase(Locale.ROOT)?.let(coreByPart::get)
        val count = when {
            cores == null -> null
            core != null -> UiText.Raw("$cores×$core")
            else -> UiText.res(R.string.core_device_cores, cores)
        }
        return listOfNotNull(soc, count).joinedDot()
    }

    /** `1512000` kHz → «1,5 ГГц». */
    fun frequency(khz: Long?): UiText? = when {
        khz == null || khz <= 0 -> null
        khz >= 1_000_000 -> UiText.res(R.string.core_device_ghz, khz / 1e6)
        else -> UiText.res(R.string.core_device_mhz, khz / 1000)
    }

    /** Номінал (найближчий степінь двійки в ГБ) і те, що бачить система: «1 ГБ (818 МБ)». */
    fun memory(totalBytes: Long?): UiText? {
        if (totalBytes == null || totalBytes <= 0) return null
        val mb = Math.round(totalBytes / (1024.0 * 1024))
        var nominalGb = 1L
        while (nominalGb * 1024 < mb) nominalGb *= 2
        return UiText.res(R.string.core_device_memory_value, nominalGb, mb)
    }

    /** Розмір `/data`: «4,6 ГБ». */
    fun storage(totalBytes: Long?): UiText? {
        if (totalBytes == null || totalBytes <= 0) return null
        val gb = totalBytes / (1024.0 * 1024 * 1024)
        return UiText.res(R.string.core_device_gb, gb)
    }

    fun android(release: String, is64Bit: Boolean): UiText = UiText.res(R.string.core_device_android_bits, release, if (is64Bit) 64 else 32)

    fun adbHint(enabled: Boolean, tcpPort: Int?): UiText = when {
        !enabled -> UiText.res(R.string.core_device_adb_off)
        tcpPort != null && tcpPort > 0 -> UiText.res(R.string.core_device_adb_port, tcpPort)
        else -> UiText.res(R.string.core_device_adb_usb_only)
    }

    fun rows(f: DeviceFacts): List<Pair<UiText, UiText>> = buildList {
        cpu(f.platform, f.cpuPart, f.cores)?.let { add(UiText.res(R.string.core_device_row_cpu) to it) }
        frequency(f.maxFreqKhz)?.let { add(UiText.res(R.string.core_device_row_frequency) to it) }
        memory(f.memTotalBytes)?.let { add(UiText.res(R.string.core_device_row_memory) to it) }
        storage(f.dataTotalBytes)?.let { add(UiText.res(R.string.core_device_row_storage) to it) }
        add(UiText.Raw("Android") to android(f.androidRelease, f.is64Bit))
        f.securityPatch?.takeIf { it.isNotBlank() }?.let { add(UiText.res(R.string.core_device_row_patch) to UiText.Raw(it)) }
        f.wifiChip?.takeIf { it.isNotBlank() }?.let { add(UiText.Raw("Wi-Fi") to UiText.Raw(it)) }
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

    /** Системна властивість; `null` — рядок просто зникає з картки. */
    private fun prop(key: String): String? = systemProperty(key)
}
