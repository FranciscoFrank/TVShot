package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class DeviceInfoFormatTest {
    private val box = DeviceFacts(
        model = "MXQ Pro",
        platform = "gxl",
        cpuPart = "0xd03",
        cores = 4,
        maxFreqKhz = 1_512_000,
        memTotalBytes = 818L * 1024 * 1024 + 300 * 1024,
        dataTotalBytes = (4.6 * 1024 * 1024 * 1024).toLong(),
        androidRelease = "6.0.1",
        is64Bit = false,
        securityPatch = "2016-08-01",
        wifiChip = "SSV6051",
        adbEnabled = true,
        adbTcpPort = 5555,
    )

    @Test
    fun rowsForTheBoxMatchTheMockup() {
        assertEquals(
            listOf(
                "Процесор" to "S905X · 4×A53",
                "Частота" to "1,5 ГГц",
                "Памʼять" to "1 ГБ (818 МБ)",
                "Сховище /data" to "4,6 ГБ",
                "Android" to "6.0.1 · 32-біт",
                "Патч безпеки" to "2016-08-01",
                "Wi-Fi" to "SSV6051",
            ),
            DeviceInfoFormat.rows(box).map { UkText.uk(it.first) to UkText.uk(it.second) },
        )
    }

    @Test
    fun unknownValuesAreSkippedOrFallBack() {
        assertEquals("xyz1 · ядер: 6", UkText.of(DeviceInfoFormat.cpu("xyz1", "0xfff", 6)))
        assertEquals("xyz1", UkText.of(DeviceInfoFormat.cpu("xyz1", null, null)))
        assertNull(DeviceInfoFormat.cpu(null, null, null))
        assertNull(DeviceInfoFormat.frequency(0))
        assertEquals("900 МГц", UkText.of(DeviceInfoFormat.frequency(900_000)))
        assertEquals("2 ГБ (1900 МБ)", UkText.of(DeviceInfoFormat.memory(1900L * 1024 * 1024)))
        val bare = box.copy(cpuPart = null, maxFreqKhz = null, wifiChip = null, securityPatch = "")
        assertEquals(listOf("Процесор", "Памʼять", "Сховище /data", "Android"), DeviceInfoFormat.rows(bare).map { UkText.uk(it.first) })
    }

    @Test
    fun adbHintReflectsState() {
        assertEquals("порт 5555 · вимкни після налагодження", UkText.of(DeviceInfoFormat.adbHint(true, 5555)))
        assertEquals("лише USB · мережевий порт не відкрито", UkText.of(DeviceInfoFormat.adbHint(true, null)))
        assertEquals("вимкнено · змінюється в параметрах розробника", UkText.of(DeviceInfoFormat.adbHint(false, 5555)))
    }

    @Test
    fun cpuPartIsReadFromCpuinfo() {
        assertEquals("0xd03", DeviceInfoFormat.cpuPart("processor\t: 0\nCPU part\t: 0xd03\nHardware\t: Amlogic\n"))
        assertNull(DeviceInfoFormat.cpuPart("Hardware : Amlogic"))
    }
}
