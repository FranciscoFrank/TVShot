package com.tvshot.launcher.feature.cast.miracast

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
    fun countdown(secondsLeft: Int): String {
        val s = secondsLeft.coerceAtLeast(0)
        return "відхилю через %d:%02d".format(s / 60, s % 60)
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
    fun lostReason(reason: MiracastEnd): String = when (reason) {
        MiracastEnd.LinkLost -> "Сигнал 2,4 ГГц слабкий або трансляцію зупинили на телефоні"
        MiracastEnd.Timeout -> "Пристрій не відповів за 20 секунд. Спробуйте ще раз"
        MiracastEnd.Failed -> "Не вдалося домовитися з пристроєм. Спробуйте ще раз"
        MiracastEnd.Stopped -> "Трансляцію завершено на пристрої"
    }

    /** Заголовок стану «Зв'язок втрачено». */
    fun lostTitle(name: String?, reason: MiracastEnd): String {
        val who = name?.takeIf { it.isNotBlank() } ?: "Пристрій"
        return if (reason == MiracastEnd.LinkLost) "$who відключився" else "$who не підключився"
    }
}

/** Крок підключення (макет MiracastStates, стан 2): який зараз триває. */
enum class MiracastStep { WifiDirect, Rtsp, FirstFrame }
