package com.tvshot.launcher.feature.cast.miracast

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Чиста логіка Miracast-приймача (LN-11.6), без Android-залежностей. */
object MiracastLogic {
    /** Порт RTSP за стандартом Wi-Fi Display, якщо джерело його не повідомило. */
    const val DEFAULT_RTSP_PORT = 7236

    /** Тип пристрою WFD «основний приймач» (`WifiP2pWfdInfo.PRIMARY_SINK`). */
    const val WFD_PRIMARY_SINK = 1

    /** Пропускна здатність, яку оголошує стоковий приймач (Мбіт/с). */
    const val WFD_MAX_THROUGHPUT = 50

    /**
     * IP джерела з `/proc/net/arp`, коли приставка — власник групи (GO): джерело отримало адресу від
     * нашого DHCP на інтерфейсі `p2p-*`. Група живе між сесіями, тож у таблиці лишаються записи
     * попередніх пристроїв: беремо запис, чия MAC інтерфейсу відрізняється від [deviceAddress]
     * (адреса пристрою Wi-Fi Direct) щонайбільше одним байтом (телефон `3e`→`be`, Windows `ee`→`e2`).
     * Без збігу ([strict] = false) — лише якщо повний запис на `p2p` єдиний.
     */
    fun sourceIpFromArp(arp: String, deviceAddress: String? = null, strict: Boolean = false, ifacePrefix: String = "p2p"): String? {
        val entries = arp.lineSequence()
            .drop(1)
            .map { it.trim().split(Regex("\\s+")) }
            .filter { f -> f.size >= 6 && f[5].startsWith(ifacePrefix) && f[2] == "0x2" && f[3] != "00:00:00:00:00:00" }
            .toList()
        if (deviceAddress != null) {
            entries.firstOrNull { macDistance(it[3], deviceAddress) <= 1 }?.let { return it[0] }
            if (strict) return null
        }
        return entries.singleOrNull()?.get(0)
    }

    /** Скільки байтів MAC різняться (6, якщо формат інший). */
    fun macDistance(a: String, b: String): Int {
        val x = a.lowercase().split(":")
        val y = b.lowercase().split(":")
        if (x.size != 6 || y.size != 6) return 6
        return x.indices.count { x[it] != y[it] }
    }

    /** Порт RTSP джерела: з WFD-інформації пристрою, інакше стандартний. */
    fun rtspPort(reported: Int?): Int = reported?.takeIf { it in 1..65535 } ?: DEFAULT_RTSP_PORT

    /**
     * Запис у sysfs, як у стокового `SinkActivity.setSinkParameters`: на час трансляції потік
     * декодера йде через deinterlace без ppmgr, після — повертаємо збережене.
     */
    data class SysfsWrite(val path: String, val value: String)

    const val VFM_MAP = "/sys/class/vfm/map"
    const val DI_CUE = "/sys/module/di/parameters/cue_enable"
    const val DI_BYPASS_DYNAMIC = "/sys/module/di/parameters/bypass_dynamic"
    const val DI_BYPASS_PROG = "/sys/module/di/parameters/bypass_prog"

    /** Типовий ланцюжок декодера прошивки (`media.decoder.vfm.defmap`), якщо властивість порожня. */
    const val DEFAULT_VFM_MAP = "decoder ppmgr deinterlace amvideo"

    fun sinkOn(): List<SysfsWrite> = listOf(
        SysfsWrite(DI_CUE, "0"),
        SysfsWrite(DI_BYPASS_DYNAMIC, "0"),
        SysfsWrite(DI_BYPASS_PROG, "1"),
        SysfsWrite(VFM_MAP, "rm default"),
        SysfsWrite(VFM_MAP, "add default decoder deinterlace amvideo"),
    )

    /** Повернення: значення di, збережені до трансляції, і типовий ланцюжок [defMap]. */
    fun sinkOff(cue: String, bypassDynamic: String, bypassProg: String, defMap: String?): List<SysfsWrite> = listOf(
        SysfsWrite(DI_CUE, diValue(cue)),
        SysfsWrite(DI_BYPASS_DYNAMIC, diValue(bypassDynamic)),
        SysfsWrite(DI_BYPASS_PROG, diValue(bypassProg)),
        SysfsWrite(VFM_MAP, "rm default"),
        SysfsWrite(VFM_MAP, "add default ${defMap?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_VFM_MAP}"),
    )

    /** sysfs віддає булеві параметри як `Y`/`N`, а пише їх як `1`/`0`. */
    fun diValue(raw: String): String = when (raw.trim()) {
        "Y", "y" -> "1"
        "N", "n", "" -> "0"
        else -> raw.trim()
    }

    /** Підпис на екрані очікування після сесії: людською мовою, без кодів (макет MiracastStates). */
    fun endNote(e: MiracastEvent.Ended): UiText {
        val name = e.source?.name
        val who: UiText = if (name != null) UiText.Raw(name) else UiText.res(R.string.cast_device_unknown)
        return when (e.reason) {
            MiracastEnd.Stopped -> UiText.res(R.string.cast_end_stopped, who)
            MiracastEnd.LinkLost -> UiText.res(R.string.cast_end_link_lost, who)
            MiracastEnd.Failed -> UiText.res(R.string.cast_end_failed, who)
            MiracastEnd.Timeout -> UiText.res(R.string.cast_end_timeout, who)
        }
    }
}
