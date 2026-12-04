package com.tvshot.launcher.core.system

import android.os.Environment
import androidx.compose.runtime.Immutable
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Знімок стану системи для рядка стану. Поля `null`, якщо джерело недоступне (SELinux, немає файлу).
 * [cpuPerCore] — завантаження 0..1 по ядрах; `null` для ядра, що offline, або для першого знімка,
 * у якому ще немає дельти.
 */
@Immutable
data class SystemSnapshot(
    val cpuPerCore: List<Float?> = emptyList(),
    val memUsedBytes: Long? = null,
    val memTotalBytes: Long? = null,
    val storageFreeBytes: Long? = null,
    val storageTotalBytes: Long? = null,
    val cpuTempC: Float? = null,
    /** Кількість фізичних ядер (`/sys/devices/system/cpu/present`); `null`, якщо файл не прочитано. */
    val cpuCoreCount: Int? = null,
)

/**
 * Опитує `/proc`, `/sys` і `StatFs`. Шляхи й читач сховища передаються ззовні, щоб тестувати
 * на фікстурах.
 *
 * [samples] — холодний Flow з інтервалом [intervalMs]. UI збирає його лише у стані STARTED
 * (`repeatOnLifecycle`), тож поза екраном опитування не працює. Кожна підписка починається
 * з нового знімка без дельти, тому перші дані про CPU з'являються через один інтервал.
 */
class SystemMonitor(
    private val statPath: String = "/proc/stat",
    private val meminfoPath: String = "/proc/meminfo",
    private val thermalRoot: String = "/sys/class/thermal",
    private val cpuPresentPath: String = "/sys/devices/system/cpu/present",
    private val readStorage: () -> StorageStats? = { StorageReader.read(Environment.getDataDirectory()) },
    private val intervalMs: Long = 2_000L,
) {

    /** Результат одного опитування: сам знімок і лічильники CPU для наступної дельти. */
    internal class Sample(val snapshot: SystemSnapshot, val cpuTimes: Map<Int, CpuTimes>?)

    fun samples(): Flow<SystemSnapshot> = flow {
        var prev: Map<Int, CpuTimes>? = null
        while (true) {
            val sample = sample(prev)
            prev = sample.cpuTimes
            emit(sample.snapshot)
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    /** Одне синхронне опитування. Блокуюче, тому викликати лише з IO-потоку. */
    internal fun sample(prev: Map<Int, CpuTimes>?): Sample {
        val cur = readText(statPath)?.let(CpuStatParser::parse)
        val cpu = if (cur == null) {
            emptyList()
        } else {
            // Без попереднього знімка беремо cur як prev: дельта нульова, усі ядра дають null,
            // але розмір списку вже правильний.
            CpuStatParser.cpuLoad(prev ?: cur, cur)
        }

        val mem = readText(meminfoPath)?.let(MemInfoParser::parse)
        val storage = readStorage()

        val snapshot = SystemSnapshot(
            cpuPerCore = cpu,
            memUsedBytes = mem?.let { it.totalBytes - it.availableBytes },
            memTotalBytes = mem?.totalBytes,
            storageFreeBytes = storage?.freeBytes,
            storageTotalBytes = storage?.totalBytes,
            cpuTempC = readCpuTempC(),
            cpuCoreCount = readText(cpuPresentPath)?.let(CpuPresentParser::coreCount),
        )
        return Sample(snapshot, cur)
    }

    private fun readCpuTempC(): Float? {
        val dirs = File(thermalRoot).listFiles { f -> f.name.startsWith("thermal_zone") }
            ?: return null
        val zones = dirs.sortedBy { it.name }.mapNotNull { dir ->
            val type = readText(File(dir, "type").path)?.trim() ?: return@mapNotNull null
            val raw = readText(File(dir, "temp").path)?.trim()?.toLongOrNull() ?: return@mapNotNull null
            ThermalZone(type = type, rawTemp = raw)
        }
        return ThermalParser.cpuTempC(zones)
    }

    private fun readText(path: String): String? = try {
        File(path).readText()
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }
}
