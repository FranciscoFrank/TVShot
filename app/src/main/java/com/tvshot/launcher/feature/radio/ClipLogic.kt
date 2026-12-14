package com.tvshot.launcher.feature.radio

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri

/**
 * «Кліп» (LN-31.3): відкриває YouTube-відео поточного треку в SmartTube. API `o.tavr.media`
 * віддає лише id відео, тож кнопка є, лише коли id схожий на справжній і є застосунок-обробник.
 */
object ClipLogic {
    const val SMARTTUBE_STABLE = "org.smarttube.stable"
    const val SMARTTUBE_BETA = "org.smarttube.beta"

    /** Порядок уподобання: стабільний SmartTube, потім бета. Далі будь-який обробник посилання. */
    val preferredPackages = listOf(SMARTTUBE_STABLE, SMARTTUBE_BETA)

    private val idPattern = Regex("[A-Za-z0-9_-]{11}")

    /** YouTube-id: рівно 11 символів `A-Z a-z 0-9 _ -`. */
    fun isValidId(id: String?): Boolean = id != null && idPattern.matches(id)

    fun url(id: String): String = "https://www.youtube.com/watch?v=$id"

    /**
     * Трек для кнопки: поточний, а в перерві між піснями — останній з «Нещодавно грало».
     * `null`, коли в обраного треку немає валідного id.
     */
    fun pick(onAir: OnAir?): TrackEntry? {
        val track = onAir?.current ?: onAir?.recent?.firstOrNull()
        return track?.takeIf { isValidId(it.video) }
    }

    /**
     * Пакет для запуску: перший з [preferredPackages], що обробляє посилання ([handlers] — пакети
     * з активностями-обробниками), інакше перший сторонній обробник (не [ownPackage]).
     */
    fun choosePackage(handlers: Collection<String>, ownPackage: String): String? =
        preferredPackages.firstOrNull { it in handlers } ?: handlers.firstOrNull { it != ownPackage }

    fun intent(id: String, packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, url(id).toUri())
            .setPackage(packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Пакет-обробник для довільного валідного id; викликати поза головним потоком (запит до PackageManager). */
    fun resolvePackage(context: Context): String? {
        val probe = Intent(Intent.ACTION_VIEW, url("00000000000").toUri())
        val handlers = context.packageManager
            .queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
        return choosePackage(handlers, context.packageName)
    }
}
