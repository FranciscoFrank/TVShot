package com.tvshot.launcher.feature.cast.miracast

/** Чиста логіка Miracast-приймача (LN-11.6), без Android-залежностей. */
object MiracastLogic {
    /** Порт RTSP за стандартом Wi-Fi Display, якщо джерело його не повідомило. */
    const val DEFAULT_RTSP_PORT = 7236

    /** Тип пристрою WFD «основний приймач» (`WifiP2pWfdInfo.PRIMARY_SINK`). */
    const val WFD_PRIMARY_SINK = 1

    /** Пропускна здатність, яку оголошує стоковий приймач (Мбіт/с). */
    const val WFD_MAX_THROUGHPUT = 50

    /**
     * IP джерела з `/proc/net/arp`, коли приставка — власник групи (GO): телефон отримав адресу від
     * нашого DHCP на інтерфейсі `p2p-*`. Беремо перший повний запис (прапор `0x2`) на цьому інтерфейсі.
     */
    fun sourceIpFromArp(arp: String, ifacePrefix: String = "p2p"): String? =
        arp.lineSequence()
            .drop(1)
            .map { it.trim().split(Regex("\\s+")) }
            .firstOrNull { f -> f.size >= 6 && f[5].startsWith(ifacePrefix) && f[2] == "0x2" && f[3] != "00:00:00:00:00:00" }
            ?.get(0)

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
}
