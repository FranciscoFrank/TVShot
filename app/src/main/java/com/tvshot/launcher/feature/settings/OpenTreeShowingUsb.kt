package com.tvshot.launcher.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Системний вибір папки, у якому знімні носії видно одразу (LN-16.3). DocumentsUI на Android 6
 * ховає флешку, доки в меню не ввімкнути «Show internal storage»; неофіційний extra
 * `android.content.extra.SHOW_ADVANCED` вмикає це заздалегідь.
 */
internal class OpenTreeShowingUsb : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(context: Context, input: Uri?): Intent =
        super.createIntent(context, input).putExtra(EXTRA_SHOW_ADVANCED, true)

    private companion object {
        const val EXTRA_SHOW_ADVANCED = "android.content.extra.SHOW_ADVANCED"
    }
}
