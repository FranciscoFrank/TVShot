package com.tvshot.launcher.feature.settings

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.svgIcon

/** Значки екранів налаштувань: шляхи з SVG макетів Settings / ClockSettings, 24×24. */
internal object SettingsIcons {
    /** Шеврон «назад» кнопки в шапці (M15 5l-7 7 7 7). */
    val ChevronLeft: ImageVector by lazy { svgIcon("ChevronLeft", 1.75f, "M15 5l-7 7 7 7") }

}

/** Значки розділів «Батьківський контроль», «Резервна копія», «FTP-сервер» (шляхи з макетів). */
internal object SectionIcons {
    val LockOpen: ImageVector by lazy {
        svgIcon("LockOpen", 1.75f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 7.5-2")
    }
    val Upload: ImageVector by lazy { svgIcon("Upload", 1.75f, "M12 19V5M6 11l6-6 6 6", "M4 21h16") }
    val Download: ImageVector by lazy { svgIcon("Download", 1.75f, "M12 5v14M6 13l6 6 6-6", "M4 3h16") }
    val File: ImageVector by lazy { svgIcon("File", 1.75f, "M7 3h7l5 5v13H7z", "M14 3v5h5") }
    val Key: ImageVector by lazy { svgIcon("Key", 1.75f, "M12 14a4 4 0 1 1-8 0 4 4 0 0 1 8 0z", "M11 11l9-9M17 5l3 3") }
}
