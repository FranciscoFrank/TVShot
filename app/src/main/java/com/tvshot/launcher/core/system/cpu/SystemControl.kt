package com.tvshot.launcher.core.system.cpu

import android.os.IBinder
import android.os.Parcel
import android.util.Log

/**
 * Клієнт сервісу Amlogic `system_control` (працює від root, пише в sysfs за нас).
 *
 * Сервіс пускає лише тих, хто має `droidlogic.permission.SYSTEM_CONTROL` (рівень `signature`,
 * пакет `com.droidlogic` підписаний платформним ключем), тож працює тільки в збірці `system`.
 * Протокол узято з `droidlogic.jar` (`SystemControlManager`): токен інтерфейсу, два рядки,
 * у відповіді `int` (не 0 — успіх).
 */
object SystemControl {
    private const val TAG = "SystemControl"
    private const val SERVICE = "system_control"
    private const val DESCRIPTOR = "droidlogic.ISystemControlService"
    private const val TRANSACTION_WRITE_SYSFS = 8

    private fun binder(): IBinder? = runCatching {
        // ServiceManager прихований, але на API 23 обмежень на приховані API немає.
        val sm = Class.forName("android.os.ServiceManager")
        sm.getMethod("getService", String::class.java).invoke(null, SERVICE) as IBinder?
    }.getOrNull()

    /** Записує [value] у файл sysfs [path]. `false`, якщо сервісу немає або він відмовив. */
    fun writeSysFs(path: String, value: String): Boolean {
        val b = binder() ?: return false
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(DESCRIPTOR)
            data.writeString(path)
            data.writeString(value)
            b.transact(TRANSACTION_WRITE_SYSFS, data, reply, 0)
            reply.readInt() != 0
        } catch (e: Exception) {
            Log.w(TAG, "writeSysFs $path failed", e)
            false
        } finally {
            reply.recycle()
            data.recycle()
        }
    }
}
