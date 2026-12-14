package com.tvshot.launcher.feature.settings.system.apps

import com.tvshot.launcher.core.system.PackageSize
import com.tvshot.launcher.core.system.PackageSizeReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Ліниві розміри пакетів (LN-23.6): [request] ставить пакет у чергу, у роботі одночасно не більше
 * [parallelism] binder-викликів (приставка слабка), результат лягає в [sizes]. Живе в `remember`
 * сторінки: scope скасовується, коли сторінку закрито, тож у фоні нічого не лишається.
 * Нестача `GET_PACKAGE_SIZE` чи збій дають запис `null` (позначаємо як спробований, щоб не повторювати).
 */
class PackageSizeCache(
    private val reader: PackageSizeReader,
    private val scope: CoroutineScope,
    parallelism: Int = 2,
) {
    private val gate = Semaphore(parallelism)
    private val _sizes = MutableStateFlow<Map<String, PackageSize>>(emptyMap())

    /** Усе, що вже пораховано. */
    val sizes: StateFlow<Map<String, PackageSize>> = _sizes.asStateFlow()

    private val _failed = MutableStateFlow<Set<String>>(emptySet())

    /** Пакети, для яких розмір отримати не вдалося (показуємо запасне значення з APK). */
    val failed: StateFlow<Set<String>> = _failed.asStateFlow()

    private val requested = HashSet<String>()

    /** Ідемпотентно: повторний запит того самого пакета ігнорується, доки не викликано [refresh]. */
    fun request(packageName: String) {
        synchronized(requested) { if (!requested.add(packageName)) return }
        scope.launch {
            val size = gate.withPermit { reader.read(packageName) }
            if (size != null) _sizes.update { it + (packageName to size) } else _failed.update { it + packageName }
        }
    }

    fun requestAll(packages: Collection<String>) = packages.forEach(::request)

    /** Перечитати після очищення кешу чи даних. */
    fun refresh(packageName: String) {
        synchronized(requested) { requested.remove(packageName) }
        _failed.update { it - packageName }
        request(packageName)
    }
}
