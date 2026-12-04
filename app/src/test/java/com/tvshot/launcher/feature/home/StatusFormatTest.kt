package com.tvshot.launcher.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatusFormatTest {
    private val mib = 1024L * 1024
    private val gib = mib * 1024

    @Test fun megabytes() = assertEquals("412 МБ", StatusFormat.bytes(412 * mib))
    @Test fun gigabytesWithComma() = assertEquals("1,2 ГБ", StatusFormat.bytes((1.2 * gib).toLong()))
    @Test fun wholeGigabytes() = assertEquals("4,0 ГБ", StatusFormat.bytes(4 * gib))
    @Test fun roundsUpTenths() = assertEquals("4,6 ГБ", StatusFormat.bytes((4.56 * gib).toLong()))
    @Test fun nullBytes() = assertEquals("—", StatusFormat.bytes(null))
    @Test fun negativeBytes() = assertEquals("—", StatusFormat.bytes(-1))
    @Test fun percent() = assertEquals("23%", StatusFormat.percent(0.23f))
    @Test fun percentClamped() = assertEquals("100%", StatusFormat.percent(1.4f))
    @Test fun percentNull() = assertEquals("—", StatusFormat.percent(null))
    @Test fun celsius() = assertEquals("58 °C", StatusFormat.celsius(57.6f))
    @Test fun celsiusNull() = assertEquals("—", StatusFormat.celsius(null))
    @Test fun averageSkipsOffline() = assertEquals(0.5f, StatusFormat.averageLoad(listOf(0.25f, null, 0.75f))!!, 0.0001f)
    @Test fun averageAllNull() = assertNull(StatusFormat.averageLoad(listOf(null, null)))
    @Test fun averageEmpty() = assertNull(StatusFormat.averageLoad(emptyList()))
}
