package com.tvshot.launcher.core.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Заводське скидання (LN-23.10). Системний приймач `MasterClearReceiver` приймає
 * `android.intent.action.MASTER_CLEAR` лише від відправника з дозволом `MASTER_CLEAR`
 * (платформний підпис, збірка `system`). Без нього [canPerform] = `false`, а сторінка веде в
 * системний екран скидання. Викликати лише після підтвердження й PIN.
 */
class FactoryReset(context: Context) {
    private val app = context.applicationContext

    val canPerform: Boolean
        get() = app.checkSelfPermission(MASTER_CLEAR) == PackageManager.PERMISSION_GRANTED

    /** Не стирає зовнішні накопичувачі (флешку): `WIPE_EXTERNAL_STORAGE = false`. */
    fun perform(): Boolean {
        if (!canPerform) return false
        return runCatching {
            app.sendBroadcast(
                Intent(ACTION_MASTER_CLEAR).putExtra(EXTRA_WIPE_EXTERNAL_STORAGE, false),
            )
            true
        }.getOrDefault(false)
    }

    companion object {
        const val MASTER_CLEAR = "android.permission.MASTER_CLEAR"
        const val ACTION_MASTER_CLEAR = "android.intent.action.MASTER_CLEAR"
        const val EXTRA_WIPE_EXTERNAL_STORAGE = "android.intent.extra.WIPE_EXTERNAL_STORAGE"
        const val PRIVACY_ACTION = "android.settings.PRIVACY_SETTINGS"
    }
}
