package com.tvshot.launcher.core.system

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageStats
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import androidx.compose.runtime.Immutable
import java.lang.reflect.Proxy
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Розміри пакета в байтах: код (APK + бібліотеки), дані й кеш. Кеш не входить у [dataBytes]. */
@Immutable
data class PackageSize(val codeBytes: Long, val dataBytes: Long, val cacheBytes: Long) {
    val totalBytes: Long get() = codeBytes + dataBytes + cacheBytes
}

/**
 * Розміри застосунків на API 23 (LN-23.6). `PackageManager.getPackageSizeInfo` прихований, а його
 * зворотний виклик — прихований AIDL-інтерфейс `IPackageStatsObserver`. Щоб не тягнути AIDL у збірку,
 * спостерігач — це `java.lang.reflect.Proxy` цього інтерфейсу, чий `asBinder()` повертає наш
 * [Binder] і сам розбирає транзакцію (`onGetStatsCompleted(PackageStats, boolean)`, код 1).
 * Потрібен звичайний дозвіл `GET_PACKAGE_SIZE`. Усе загорнуто в `runCatching`: на іншій версії
 * Android просто немає значення. [read] не блокує потік (корутина), можна з IO.
 */
class PackageSizeReader(context: Context) {
    private val pm: PackageManager = context.applicationContext.packageManager

    private val observerClass: Class<*>? = runCatching { Class.forName(OBSERVER_CLASS) }.getOrNull()
    private val method = observerClass?.let { cls ->
        runCatching { PackageManager::class.java.getMethod("getPackageSizeInfo", String::class.java, cls) }.getOrNull()
    }

    /** `false`, якщо цей Android не має прихованого методу (тоді розмір лише з APK). */
    val supported: Boolean get() = method != null

    /** `null`, якщо метод недоступний, дозволу немає, пакета немає або відповідь не прийшла за [timeoutMs]. */
    suspend fun read(packageName: String, timeoutMs: Long = 5_000L): PackageSize? {
        val cls = observerClass ?: return null
        val m = method ?: return null
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val binder = object : Binder() {
                    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                        if (code != FIRST_CALL_TRANSACTION) return super.onTransact(code, data, reply, flags)
                        data.enforceInterface(OBSERVER_CLASS)
                        val stats = if (data.readInt() != 0) PackageStats.CREATOR.createFromParcel(data) else null
                        val succeeded = data.readInt() != 0
                        if (cont.isActive) cont.resume(if (succeeded) stats?.toSize() else null)
                        return true
                    }
                }
                val observer = Proxy.newProxyInstance(PackageSizeReader::class.java.classLoader, arrayOf(cls)) { proxy, call, args ->
                    when (call.name) {
                        "asBinder" -> binder as IBinder
                        "onGetStatsCompleted" -> {
                            val stats = args?.getOrNull(0) as? PackageStats
                            val ok = args?.getOrNull(1) as? Boolean ?: false
                            if (cont.isActive) cont.resume(if (ok) stats?.toSize() else null)
                            null
                        }
                        "hashCode" -> System.identityHashCode(proxy)
                        "equals" -> proxy === args?.getOrNull(0)
                        "toString" -> "PackageSizeObserver"
                        else -> null
                    }
                }
                val started = runCatching { m.invoke(pm, packageName, observer) }.isSuccess
                if (!started && cont.isActive) cont.resume(null)
            }
        }
    }

    private fun PackageStats.toSize() = PackageSize(
        codeBytes = codeSize + externalCodeSize,
        dataBytes = dataSize + externalDataSize + externalMediaSize + externalObbSize,
        cacheBytes = cacheSize + externalCacheSize,
    )

    private companion object {
        const val OBSERVER_CLASS = "android.content.pm.IPackageStatsObserver"
    }
}
