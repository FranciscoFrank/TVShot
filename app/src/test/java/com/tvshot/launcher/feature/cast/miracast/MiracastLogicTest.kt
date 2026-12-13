package com.tvshot.launcher.feature.cast.miracast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MiracastLogicTest {
    private val arp = """
        IP address       HW type     Flags       HW address            Mask     Device
        192.168.0.1      0x1         0x2         aa:bb:cc:dd:ee:ff     *        wlan0
        192.168.49.12    0x1         0x0         00:00:00:00:00:00     *        p2p-wlan0-0
        192.168.49.200   0x1         0x2         12:34:56:78:9a:bc     *        p2p-wlan0-0
    """.trimIndent()

    @Test fun picksCompleteEntryOnP2pInterface() {
        assertEquals("192.168.49.200", MiracastLogic.sourceIpFromArp(arp))
    }

    @Test fun noP2pEntry() {
        assertNull(MiracastLogic.sourceIpFromArp(arp.lines().take(2).joinToString("\n")))
        assertNull(MiracastLogic.sourceIpFromArp(""))
    }

    @Test fun rtspPortFallsBack() {
        assertEquals(7236, MiracastLogic.rtspPort(null))
        assertEquals(7236, MiracastLogic.rtspPort(0))
        assertEquals(7239, MiracastLogic.rtspPort(7239))
    }

    @Test fun sinkOffRestoresSavedValues() {
        val off = MiracastLogic.sinkOff("N", "0", "Y", "")
        assertEquals("0", off[0].value)
        assertEquals("1", off[2].value)
        assertEquals("add default decoder ppmgr deinterlace amvideo", off.last().value)
        assertEquals("add default decoder amvideo", MiracastLogic.sinkOff("0", "0", "0", "decoder amvideo").last().value)
    }
}
