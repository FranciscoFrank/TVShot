package com.tvshot.launcher.core.system

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import java.io.File

/** Процес застосунку у фоні: пакет, назва для показу й PSS у КБ. */
data class BackgroundProcess(val pid: Int, val packages: List<String>, val importance: Int, val pssKb: Int = 0)

/** Що закривати кнопкою «Звільнити памʼять» (LN-14.1): чисті правила, без Android. */
object BackgroundAppsLogic {
    /**
     * Системне ядро, без якого приставка не працює або яке система одразу підніме знову.
     * Запасний лаунчер `com.android.launcher` закривати можна: він не вимикається, лише вивантажується.
     */
    private val keep = setOf(
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.inputmethod.latin",
        "com.droidlogic.inputmethod.remote",
        "com.android.providers.media",
        "com.android.shell",
    )

    /**
     * Фонові процеси, які можна вивантажити: не наш, не ядро, не те, що зараз видно чи чути
     * (важливість гірша за [ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE]).
     */
    fun closable(processes: List<BackgroundProcess>, ownPackage: String): List<BackgroundProcess> =
        processes.filter { p ->
            p.importance > PERCEPTIBLE &&
                p.packages.isNotEmpty() &&
                p.packages.none { it == ownPackage || it in keep }
        }

    /** Пакети без повторів, від найважчих процесів. */
    fun packagesByWeight(processes: List<BackgroundProcess>): List<String> =
        processes.sortedByDescending { it.pssKb }.flatMap { it.packages }.distinct()

    fun estimateMb(processes: List<BackgroundProcess>): Int = processes.sumOf { it.pssKb } / 1024

    /** Скільки звільнено за `MemAvailable` до й після; від'ємне (хтось інший забрав) дає 0. */
    fun freedMb(availableBeforeBytes: Long, availableAfterBytes: Long): Int =
        ((availableAfterBytes - availableBeforeBytes) / (1024 * 1024)).toInt().coerceAtLeast(0)

    /** `ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE` (сталу дублюємо для JVM-тестів). */
    const val PERCEPTIBLE = 130
}

/** Знімок фонових застосунків для швидкого меню. */
data class BackgroundSnapshot(val labels: List<String>, val packages: List<String>, val estimateMb: Int)

/**
 * Фонові застосунки й їх вивантаження через `killBackgroundProcesses`: закриваються лише ті, що
 * система й так могла б вивантажити, без втрати даних. Блокуючі виклики: лише з IO.
 */
class BackgroundApps(private val context: Context) {
    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun snapshot(): BackgroundSnapshot {
        val raw = am.runningAppProcesses.orEmpty().map {
            BackgroundProcess(it.pid, it.pkgList?.toList().orEmpty(), it.importance)
        }
        val closable = BackgroundAppsLogic.closable(raw, context.packageName)
        val pss = if (closable.isEmpty()) IntArray(0) else am.getProcessMemoryInfo(closable.map { it.pid }.toIntArray())
            .map { it.totalPss }.toIntArray()
        val weighed = closable.mapIndexed { i, p -> p.copy(pssKb = pss.getOrElse(i) { 0 }) }
        val packages = BackgroundAppsLogic.packagesByWeight(weighed)
        return BackgroundSnapshot(packages.map(::labelOf), packages, BackgroundAppsLogic.estimateMb(weighed))
    }

    /** Вивантажує [packages]; повертає, скільки МБ стало доступно (за `/proc/meminfo`). */
    fun kill(packages: List<String>, settleMs: Long = 1500): Int {
        val before = available() ?: return 0
        packages.forEach { runCatching { am.killBackgroundProcesses(it) } }
        Thread.sleep(settleMs)
        val after = available() ?: return 0
        return BackgroundAppsLogic.freedMb(before, after)
    }

    private fun available(): Long? =
        runCatching { MemInfoParser.parse(File("/proc/meminfo").readText())?.availableBytes }.getOrNull()

    private fun labelOf(pkg: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        pkg
    }
}
