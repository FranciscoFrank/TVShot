package com.tvshot.launcher.core.data.image

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import com.tvshot.launcher.core.data.apps.AppEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Завантажує банер (пріоритет) або іконку застосунку під розмір плитки.
 *
 *  - Drawable з `PackageManager` растеризується в Bitmap, обмежений власним розміром і коробкою
 *    плитки (без збільшення; векторні дозволяється збільшувати до коробки).
 *  - Непрозорі зображення (зазвичай банери) йдуть у RGB_565, решта в ARGB_8888.
 *  - `LruCache` за байтами (~8 МБ), ключ [ImageKey]. Single-flight: паралельні запити одного
 *    ключа ділять одне завантаження (воно живе у власному scope й не скасовується разом із
 *    запитувачем, тож результат потрапляє в кеш).
 *  - Усе блокуюче виконується на [dispatcher] (за замовчуванням IO).
 */
class AppImageLoader(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    cacheBytes: Int = DEFAULT_CACHE_BYTES,
) {
    private val pm: PackageManager = context.applicationContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val cache = object : LruCache<ImageKey, Bitmap>(cacheBytes) {
        override fun sizeOf(key: ImageKey, value: Bitmap): Int = value.byteCount
    }
    private val inFlight = HashMap<ImageKey, CompletableDeferred<Bitmap?>>()

    /** Синхронний пошук у кеші (безпечно з будь-якого потоку): для першого кадру без мерехтіння. */
    fun peek(entry: AppEntry, width: Int, height: Int): AppImage? {
        if (entry.hasBanner) {
            cache.get(key(entry, ImageKind.Banner, width, height))?.let { return AppImage(it, ImageKind.Banner) }
        }
        return cache.get(key(entry, ImageKind.Icon, width, height))?.let { AppImage(it, ImageKind.Icon) }
    }

    /**
     * Банер, якщо він є й декодується, інакше іконка. [width]×[height] у px: розмір плитки (для
     * іконки передавайте розмір значка на підкладці). `null`, якщо нічого не вдалося завантажити.
     */
    suspend fun load(entry: AppEntry, width: Int, height: Int): AppImage? {
        if (entry.hasBanner) {
            get(key(entry, ImageKind.Banner, width, height))?.let { return AppImage(it, ImageKind.Banner) }
        }
        return get(key(entry, ImageKind.Icon, width, height))?.let { AppImage(it, ImageKind.Icon) }
    }

    /** Прибрати з кешу все, що стосується пакета (після оновлення чи видалення). */
    fun invalidate(packageName: String) {
        for (k in cache.snapshot().keys) if (k.packageName == packageName) cache.remove(k)
    }

    fun clear() = cache.evictAll()

    /**
     * Прибрати з кешу малі значки (сторона не більша за [maxSidePx]), які вантажать службові
     * сторінки (список застосунків у налаштуваннях). Плитки Головного екрана більші й лишаються.
     */
    fun evictSmallIcons(maxSidePx: Int) {
        for (k in cache.snapshot().keys) {
            if (k.kind == ImageKind.Icon && k.width <= maxSidePx && k.height <= maxSidePx) cache.remove(k)
        }
    }

    private fun key(e: AppEntry, kind: ImageKind, w: Int, h: Int) =
        ImageKey(e.packageName, e.activityName, kind, w, h)

    private suspend fun get(key: ImageKey): Bitmap? {
        cache.get(key)?.let { return it }
        var owner = false
        val deferred = synchronized(inFlight) {
            inFlight[key] ?: CompletableDeferred<Bitmap?>().also {
                inFlight[key] = it
                owner = true
            }
        }
        if (owner) {
            scope.launch {
                val bmp = runCatching { render(key) }.getOrNull()
                if (bmp != null) cache.put(key, bmp)
                synchronized(inFlight) { inFlight.remove(key) }
                deferred.complete(bmp)
            }
        }
        return deferred.await()
    }

    private fun render(key: ImageKey): Bitmap? {
        val cn = ComponentName(key.packageName, key.activityName)
        val drawable: Drawable = try {
            when (key.kind) {
                ImageKind.Banner -> pm.getActivityBanner(cn)
                ImageKind.Icon -> pm.getActivityIcon(cn)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } ?: return null
        return rasterize(drawable, key.width, key.height)
    }

    private fun rasterize(d: Drawable, maxW: Int, maxH: Int): Bitmap? {
        val resolutionIndependent = d !is BitmapDrawable &&
            (d.intrinsicWidth <= 0 || d.javaClass.name.let {
                it.endsWith("VectorDrawable") || it.endsWith("AdaptiveIconDrawable") ||
                    (Build.VERSION.SDK_INT >= 26 && it.contains("Adaptive"))
            })
        val (w, h) = boundedSize(d.intrinsicWidth, d.intrinsicHeight, maxW, maxH, resolutionIndependent)
        val bmp = createBitmap(w, h, configForOpacity(d.opacity))
        val canvas = Canvas(bmp)
        d.setBounds(0, 0, w, h)
        d.draw(canvas)
        return bmp
    }

    companion object {
        /** Ліміт кешу зображень, CLAUDE.md §6. */
        const val DEFAULT_CACHE_BYTES = 8 * 1024 * 1024
    }
}
