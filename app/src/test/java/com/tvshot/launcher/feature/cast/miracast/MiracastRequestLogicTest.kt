package com.tvshot.launcher.feature.cast.miracast

import com.tvshot.launcher.feature.cast.miracast.MiracastRequestLogic.Decision
import org.junit.Assert.assertEquals
import org.junit.Test

class MiracastRequestLogicTest {
    private val pixel = TrustedDevice("aa:bb:cc:dd:ee:01", "Pixel 8")

    @Test
    fun trustedOrNeverConfirmAcceptsWithoutAsking() {
        assertEquals(Decision.Accept, MiracastRequestLogic.decide(MiracastConfirm.Ask, listOf(pixel), "AA:BB:CC:DD:EE:01"))
        assertEquals(Decision.Accept, MiracastRequestLogic.decide(MiracastConfirm.Never, emptyList(), null))
        assertEquals(Decision.Ask, MiracastRequestLogic.decide(MiracastConfirm.Ask, listOf(pixel), "aa:bb:cc:dd:ee:02"))
        assertEquals(Decision.Ask, MiracastRequestLogic.decide(MiracastConfirm.Ask, listOf(pixel), null))
    }

    @Test
    fun countdownIsMinutesAndSeconds() {
        assertEquals("відхилю через 0:27", MiracastRequestLogic.countdown(27))
        assertEquals("відхилю через 0:05", MiracastRequestLogic.countdown(5))
        assertEquals("відхилю через 0:00", MiracastRequestLogic.countdown(-3))
    }

    @Test
    fun accessibilityListAddsOnceAndRemovesOnlyOurs() {
        val ours = "com.tvshot.launcher/.feature.cast.miracast.MiracastRequestService"
        val other = "com.example/.Talk"
        assertEquals(ours, MiracastRequestLogic.withService(null, ours))
        assertEquals("$other:$ours", MiracastRequestLogic.withService(other, ours))
        assertEquals("$other:$ours", MiracastRequestLogic.withService("$other:$ours", ours))
        assertEquals(other, MiracastRequestLogic.withoutService("$other:$ours", ours))
        assertEquals("", MiracastRequestLogic.withoutService(ours, ours))
    }

    @Test
    fun lostTextsAreHuman() {
        assertEquals("Pixel 8 відключився", MiracastRequestLogic.lostTitle("Pixel 8", MiracastEnd.LinkLost))
        assertEquals("Пристрій не підключився", MiracastRequestLogic.lostTitle(" ", MiracastEnd.Timeout))
        assertEquals(
            "Сигнал 2,4 ГГц слабкий або трансляцію зупинили на телефоні",
            MiracastRequestLogic.lostReason(MiracastEnd.LinkLost),
        )
    }
}
