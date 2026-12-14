package com.tvshot.launcher.core.system.cec

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CecLogParserTest {
    private val rxPower = "12-14 12:20:37.576 D/CEC     ( 4051): [cec_rx_loop]msg:84 90 00 "
    private val rxPhys = "12-14 12:09:06.387 D/CEC     ( 4051): [cec_rx_loop]msg:8f 84 20 00 04 "
    private val rxVendor = "12-14 12:09:06.541 D/CEC     ( 4051): [cec_rx_loop]msg:8f 87 08 00 46 "
    private val txNoAck = "12-14 11:31:33.202 D/CEC     ( 4051): [cec_send_message][4 -> 0]len:1, body:04 , result:no ack"
    private val txOk = "12-14 12:08:24.317 D/CEC     ( 4051): [cec_send_message][4 -> f]len:4, body:84 10 00 04 , result:success"

    @Test
    fun parsesRxPowerStatus() {
        val f = CecLogParser.parseLine(rxPower)!!
        assertEquals(CecDirection.Rx, f.direction)
        assertEquals(8, f.src)
        assertEquals(4, f.dst)
        assertEquals(0x90, f.opcode)
        assertEquals(listOf(0), f.params)
        assertEquals(CecLogParser.stamp(12, 14, ((12 * 60L + 20) * 60 + 37) * 1000 + 576), f.stamp)
    }

    @Test
    fun parsesBroadcastRx() {
        val phys = CecLogParser.parseLine(rxPhys)!!
        assertEquals(8, phys.src)
        assertEquals(0xF, phys.dst)
        assertEquals(listOf(0x20, 0x00, 0x04), phys.params)
        assertEquals(listOf(0x08, 0x00, 0x46), CecLogParser.parseLine(rxVendor)!!.params)
    }

    @Test
    fun parsesTx() {
        val no = CecLogParser.parseLine(txNoAck)!!
        assertEquals(CecDirection.Tx, no.direction)
        assertEquals(4, no.src)
        assertEquals(0, no.dst)
        assertEquals(0x04, no.opcode)
        assertEquals(false, no.acked)
        val ok = CecLogParser.parseLine(txOk)!!
        assertEquals(0xF, ok.dst)
        assertEquals(0x84, ok.opcode)
        assertEquals(listOf(0x10, 0x00, 0x04), ok.params)
        assertEquals(true, ok.acked)
    }

    @Test
    fun toleratesGarbage() {
        assertNull(CecLogParser.parseLine(""))
        assertNull(CecLogParser.parseLine("--------- beginning of main"))
        assertNull(CecLogParser.parseLine("12-14 12:20:37.576 D/CEC     ( 4051): something else"))
        assertNull(CecLogParser.parseLine("12-14 12:20:37.576 D/CEC     ( 4051): [cec_rx_loop]msg:zz"))
        assertNull(CecLogParser.parseLine("12-14 12:20:37.576 I/Other   ( 1): [cec_rx_loop]msg:84 90 00"))
        assertEquals(2, CecLogParser.parse("junk\n$rxPower\n\n$txOk\n???").size)
    }

    @Test
    fun latestPowerTakesNewestFreshReplyFromSource() {
        val old = "12-14 12:20:30.000 D/CEC     ( 4051): [cec_rx_loop]msg:84 90 01 "
        val other = "12-14 12:20:38.000 D/CEC     ( 4051): [cec_rx_loop]msg:54 90 01 "
        val frames = CecLogParser.parse(listOf(old, rxPower, other).joinToString("\n"))
        val since = CecLogParser.stamp(12, 14, ((12 * 60L + 20) * 60 + 36) * 1000)
        assertEquals(Ps3Power.On, CecLogParser.latestPower(frames, 8, since))
        // Старіша за мітку відповідь не береться.
        val later = CecLogParser.stamp(12, 14, ((12 * 60L + 20) * 60 + 40) * 1000)
        assertNull(CecLogParser.latestPower(frames, 8, later))
        assertEquals(Ps3Power.Standby, CecLogParser.latestPower(frames, 5, since))
    }

    @Test
    fun powerCodes() {
        assertEquals(Ps3Power.On, CecLogParser.powerOf(0))
        assertEquals(Ps3Power.Standby, CecLogParser.powerOf(1))
        assertEquals(Ps3Power.On, CecLogParser.powerOf(2))
        assertEquals(Ps3Power.Standby, CecLogParser.powerOf(3))
        assertEquals(Ps3Power.Unknown, CecLogParser.powerOf(9))
    }

    @Test
    fun vendorAndHdmiPort() {
        val frames = CecLogParser.parse(listOf(rxPhys, rxVendor).joinToString("\n"))
        val since = CecLogParser.stamp(12, 14, 0)
        assertEquals(listOf(8), CecLogParser.vendorSources(frames, Ps3Logic.SONY_VENDOR, since))
        assertEquals(emptyList<Int>(), CecLogParser.vendorSources(frames, listOf(0, 0x80, 0x45), since))
        assertEquals(2, CecLogParser.hdmiPort(frames, 8, since))
        assertNull(CecLogParser.hdmiPort(frames, 9, since))
    }

    @Test
    fun stampOfMatchesLogcatLocalTime() {
        val tz = TimeZone.getTimeZone("Europe/Kyiv")
        val c = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 14, 12, 20, 37); set(Calendar.MILLISECOND, 576) }
        assertEquals(CecLogParser.parseLine(rxPower)!!.stamp, CecLogParser.stampOf(c.timeInMillis, tz))
    }

    @Test
    fun notBeforeHandlesYearWrap() {
        val dec31 = CecLogParser.stamp(12, 31, 86_399_000)
        val jan1 = CecLogParser.stamp(1, 1, 500)
        assertTrue(CecLogParser.notBefore(jan1, dec31))
        assertFalse(CecLogParser.notBefore(dec31, jan1))
        assertTrue(CecLogParser.notBefore(dec31, dec31))
    }
}
