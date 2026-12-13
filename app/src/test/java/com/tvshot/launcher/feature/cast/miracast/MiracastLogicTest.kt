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

    @Test fun picksArpEntryOfJoiningDevice() {
        val table = """
            IP address       HW type     Flags       HW address            Mask     Device
            192.168.49.209   0x1         0x2         66:b5:f2:0c:be:09     *        p2p0
            192.168.49.146   0x1         0x2         e2:91:61:4f:c1:45     *        p2p0
            192.168.0.1      0x1         0x2         ec:75:0c:17:30:4a     *        wlan0
        """.trimIndent()
        // Windows: адреса пристрою ee:…, інтерфейсу e2:… — один байт різниці.
        assertEquals("192.168.49.146", MiracastLogic.sourceIpFromArp(table, "ee:91:61:4f:c1:45", strict = true))
        assertEquals("192.168.49.209", MiracastLogic.sourceIpFromArp(table, "66:b5:f2:0c:3e:09", strict = true))
        // Новий пристрій ще без запису: суворо — чекаємо, а не беремо чужий.
        assertNull(MiracastLogic.sourceIpFromArp(table, "aa:bb:cc:dd:ee:ff", strict = true))
        val single = table.lines().filterIndexed { i, _ -> i != 2 }.joinToString("\n")
        assertEquals("192.168.49.209", MiracastLogic.sourceIpFromArp(single, "aa:bb:cc:dd:ee:ff"))
        assertEquals(6, MiracastLogic.macDistance("x", "66:b5:f2:0c:3e:09"))
    }
}
