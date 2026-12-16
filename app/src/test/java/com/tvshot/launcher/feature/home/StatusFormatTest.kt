package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatusFormatTest {
    private val mib = 1024L * 1024
    private val gib = mib * 1024

    @Test fun megabytes() = assertEquals(UiText.res(R.string.home_unit_mb, 412), StatusFormat.bytes(412 * mib))
    @Test fun gigabytesWithComma() = assertEquals(UiText.res(R.string.home_unit_gb, 1, 2), StatusFormat.bytes((1.2 * gib).toLong()))
    @Test fun wholeGigabytes() = assertEquals(UiText.res(R.string.home_unit_gb, 4, 0), StatusFormat.bytes(4 * gib))
    @Test fun roundsUpTenths() = assertEquals(UiText.res(R.string.home_unit_gb, 4, 6), StatusFormat.bytes((4.56 * gib).toLong()))
    @Test fun nullBytes() = assertEquals(UiText.Raw("—"), StatusFormat.bytes(null))
    @Test fun negativeBytes() = assertEquals(UiText.Raw("—"), StatusFormat.bytes(-1))
    @Test fun percent() = assertEquals("23%", StatusFormat.percent(0.23f))
    @Test fun percentClamped() = assertEquals("100%", StatusFormat.percent(1.4f))
    @Test fun percentNull() = assertEquals("—", StatusFormat.percent(null))
    @Test fun celsius() = assertEquals("58 °C", StatusFormat.celsius(57.6f))
    @Test fun celsiusNull() = assertEquals("—", StatusFormat.celsius(null))
    @Test fun averageSkipsOffline() = assertEquals(0.5f, StatusFormat.averageLoad(listOf(0.25f, null, 0.75f))!!, 0.0001f)
    @Test fun averageAllNull() = assertNull(StatusFormat.averageLoad(listOf(null, null)))
    @Test fun averageEmpty() = assertNull(StatusFormat.averageLoad(emptyList()))
}

class StatusFormatSplitTest {
    private fun slash(a: UiText) = UiText.res(R.string.home_slash_total, a)
    private fun gb(a: Int, b: Int) = slash(UiText.res(R.string.home_unit_gb, a, b))
    private fun tenths(a: Int, b: Int) = UiText.res(R.string.home_number_tenths, a, b)
    private val mib = 1024L * 1024
    private val gib = mib * 1024

    @Test fun ramSharesMegabyteUnit() =
        assertEquals(ValueOfTotal(UiText.Raw("528"), slash(UiText.res(R.string.home_unit_mb, 818))), StatusFormat.valueOfTotal(528 * mib, 818 * mib))

    @Test fun storageSharesGigabyteUnit() =
        assertEquals(
            ValueOfTotal(tenths(2, 4), gb(4, 6)),
            StatusFormat.valueOfTotal((2.4 * gib).toLong(), (4.6 * gib).toLong()),
        )

    @Test fun smallValueInGigabyteTotal() =
        assertEquals(ValueOfTotal(tenths(0, 3), gb(4, 6)), StatusFormat.valueOfTotal((0.3 * gib).toLong(), (4.6 * gib).toLong()))

    @Test fun missingTotal() = assertEquals(ValueOfTotal(UiText.Raw("—"), UiText.Raw("")), StatusFormat.valueOfTotal(5, null))

    @Test fun missingValue() = assertEquals(ValueOfTotal(UiText.Raw("—"), slash(UiText.res(R.string.home_unit_mb, 818))), StatusFormat.valueOfTotal(null, 818 * mib))

    @Test fun temperature() = assertEquals(ValueUnit("54", "°C"), StatusFormat.temperature(54.2f))

    @Test fun temperatureMissing() = assertEquals(ValueUnit("—", ""), StatusFormat.temperature(null))

    @Test fun share() = assertEquals(0.65f, StatusFormat.share(65, 100)!!, 0.0001f)

    @Test fun shareClampedAndMissing() {
        assertEquals(1f, StatusFormat.share(200, 100)!!, 0.0001f)
        assertNull(StatusFormat.share(null, 100))
        assertNull(StatusFormat.share(1, 0))
    }
}
