package com.tvshot.launcher.core.ftp

import android.os.Environment
import com.tvshot.launcher.core.system.storage.StorageMonitor
import com.tvshot.launcher.feature.settings.FtpRoot
import java.io.File

/** Папка корінь FTP й чи можна в неї писати; [dir] = `null`, якщо недоступна. */
data class FtpRootInfo(val dir: File?, val writable: Boolean)

/** Визначає кореневу папку за вибором (LN-18.3). Блокує (читає `/proc/mounts`): лише з IO-потоку. */
class FtpRoots(private val storage: StorageMonitor) {
    fun resolve(root: FtpRoot): FtpRootInfo {
        val dir = when (root) {
            FtpRoot.Media -> Environment.getExternalStorageDirectory()
            FtpRoot.Usb -> runCatching { storage.snapshot().firstOrNull()?.root }.getOrNull()
        }
        if (dir == null || !dir.isDirectory) return FtpRootInfo(null, false)
        return FtpRootInfo(dir, dir.canWrite())
    }
}

/** Ефективний режим «лише читання»: запит користувача або том, у який не можна писати. */
fun effectiveReadOnly(requested: Boolean, info: FtpRootInfo): Boolean = requested || !info.writable
