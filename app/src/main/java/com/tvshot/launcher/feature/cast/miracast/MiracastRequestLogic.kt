package com.tvshot.launcher.feature.cast.miracast

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * Чиста логіка станів Miracast (LN-11.8, макет MiracastStates): запит на підключення, кроки
 * підключення й «Зв'язок втрачено». Без Android-залежностей.
 */
internal object MiracastRequestLogic {
    /** Незнайомий пристрій без відповіді відхиляємо за 30 с (макет: «відхилю через 0:27»). */
    const val AUTO_DECLINE_S = 30

    /** «Зв'язок втрачено» без дії за 10 с повертається в очікування. */
    const val LOST_AUTO_RETURN_S = 10

    /** Від Wi-Fi Direct до запуску приймача — не довше за 20 с, інакше стан «Зв'язок втрачено». */
    const val CONNECT_TIMEOUT_MS = 20_000L

    enum class Decision {
        /** Прийняти одразу: пристрій довірений або підтвердження вимкнене. */
        Accept,

        /** Показати наш запит із «Прийняти» / «Відхилити». */
        Ask,
    }

    fun decide(confirm: MiracastConfirm, trusted: List<TrustedDevice>, address: String?): Decision = when {
        confirm == MiracastConfirm.Never -> Decision.Accept
        address != null && MiracastTrust.isTrusted(trusted, address) -> Decision.Accept
        else -> Decision.Ask
    }

    /** «відхилю через 0:27»: секунди не від'ємні, хвилини лише для повноти. */
    fun countdown(secondsLeft: Int): UiText {
        val s = secondsLeft.coerceAtLeast(0)
        return UiText.res(R.string.cast_request_countdown, s / 60, s % 60)
    }

    /**
     * `enabled_accessibility_services` — компоненти через `:`. Додає [component], не дублюючи
     * (регістр назв класів важливий, тож порівнюємо точно).
     */
    fun withService(current: String?, component: String): String {
        val list = split(current)
        return if (component in list) list.joinToString(":") else (list + component).joinToString(":")
    }

    fun withoutService(current: String?, component: String): String =
        split(current).filterNot { it == component }.joinToString(":")

    private fun split(raw: String?): List<String> = raw.orEmpty().split(':').map { it.trim() }.filter { it.isNotEmpty() }

    /** Причина для стану «Зв'язок втрачено»: людською мовою, без кодів. */
    fun lostReason(reason: MiracastEnd): UiText = UiText.res(
        when (reason) {
            MiracastEnd.LinkLost -> R.string.cast_lost_reason_link_lost
            MiracastEnd.Timeout -> R.string.cast_lost_reason_timeout
            MiracastEnd.Failed -> R.string.cast_lost_reason_failed
            MiracastEnd.Stopped -> R.string.cast_lost_reason_stopped
        },
    )

    /** Заголовок стану «Зв'язок втрачено». */
    fun lostTitle(name: String?, reason: MiracastEnd): UiText {
        val clean = name?.takeIf { it.isNotBlank() }
        val who: UiText = if (clean != null) UiText.Raw(clean) else UiText.res(R.string.cast_device_unknown)
        return UiText.res(
            if (reason == MiracastEnd.LinkLost) R.string.cast_lost_title_disconnected else R.string.cast_lost_title_not_connected,
            who,
        )
    }
}

/** Крок підключення (макет MiracastStates, стан 2): який зараз триває. */
enum class MiracastStep { WifiDirect, Rtsp, FirstFrame }
