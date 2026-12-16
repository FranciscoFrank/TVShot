package com.tvshot.launcher.core.data.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.core.content.ContextCompat
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Список застосунків, які можна запустити (LAUNCHER + LEANBACK_LAUNCHER, без дублікатів).
 *
 * Життєвий цикл: UI викликає [start] на `Lifecycle.STARTED` і [stop] на `STOPPED`. [start] одразу
 * перезапитує список (так пропущені за час паузи зміни не губляться) і реєструє приймач
 * broadcast-ів пакетів; [stop] знімає приймач. Поки екран невидимий, роботи немає.
 * Усі запити до `PackageManager` виконуються на [dispatcher], не на головному потоці.
 */
class AppRepository(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val debounceMillis: Long = 400L,
) {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())

    /** Відсортований список. Порожній, доки не завершився перший запит (див. [loaded]). */
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _loaded = MutableStateFlow(false)

    /** `true` після першого завершеного запиту (щоб відрізнити «ще вантажимо» від «немає застосунків»). */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)
    private var job: Job? = null
    private var receiver: BroadcastReceiver? = null

    /** Викликати з головного потоку. Повторний виклик без [stop] ігнорується. */
    fun start() {
        if (job != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refreshRequests.trySend(Unit)
            }
        }
        receiver = r
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val storageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE)
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE)
        }
        // Системні broadcast-и надходять і до NOT_EXPORTED-приймача.
        ContextCompat.registerReceiver(appContext, r, packageFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(appContext, r, storageFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshRequests.trySend(Unit)
        job = scope.launch {
            var first = true
            for (ignored in refreshRequests) {
                // Оновлення пакета шле кілька broadcast-ів поспіль: склеюємо їх (крім першого запиту).
                if (!first) {
                    delay(debounceMillis)
                    refreshRequests.tryReceive()
                }
                first = false
                refreshNow()
            }
        }
    }

    /** Викликати з головного потоку. */
    fun stop() {
        job?.cancel()
        job = null
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
    }

    private fun refreshNow() {
        val list = runCatching { queryApps() }.getOrNull() ?: return
        if (list != _apps.value) _apps.value = list
        _loaded.value = true
    }

    private fun queryApps(): List<AppEntry> {
        val candidates = ArrayList<AppEntry>()
        collect(Intent.CATEGORY_LEANBACK_LAUNCHER, leanback = true, into = candidates)
        collect(Intent.CATEGORY_LAUNCHER, leanback = false, into = candidates)
        val collator = Collator.getInstance(Locale.getDefault())
        return buildAppList(candidates, OwnPackages) { a, b -> collator.compare(a, b) }
    }

    private fun collect(category: String, leanback: Boolean, into: MutableList<AppEntry>) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(category)
        for (ri in pm.queryIntentActivities(query, 0)) into += ri.toEntry(leanback)
    }

    private fun ResolveInfo.toEntry(leanback: Boolean): AppEntry {
        val ai = activityInfo
        return AppEntry(
            packageName = ai.packageName,
            activityName = ai.name,
            label = loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: ai.packageName,
            isLeanback = leanback,
            hasBanner = ai.banner != 0 || ai.applicationInfo?.banner.let { it != null && it != 0 },
            isSystem = ((ai.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0,
        )
    }
}

/** Intent для запуску: категорія відповідає тій, з якою знайдено активність. */
fun launchIntent(entry: AppEntry): Intent =
    Intent(Intent.ACTION_MAIN)
        .addCategory(if (entry.isLeanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(entry.packageName, entry.activityName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
