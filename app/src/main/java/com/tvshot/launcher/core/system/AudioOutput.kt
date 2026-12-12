package com.tvshot.launcher.core.system

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.tvshot.launcher.core.system.cpu.SystemControl
import java.io.File
import java.util.Locale

/**
 * Цифровий аудіовихід Amlogic: `/sys/class/audiodsp/digital_raw` (перевірено на приставці:
 * 0 = PCM). 1 = пряма передача через S/PDIF, 2 = через HDMI (так їх називає `system_control`).
 */
enum class DigitalOutput(val raw: Int) {
    Pcm(0), Spdif(1), Hdmi(2);

    companion object {
        fun ofRaw(raw: Int?): DigitalOutput? = entries.firstOrNull { it.raw == raw }
    }
}

/** Рядок `aud_cap` телевізора: кодек і кількість каналів, напр. `PCM, 2 ch`. */
data class AudioCap(val coding: String, val channels: Int)

/** Чиста логіка аудіовиходу: розбір sysfs і підписи. Тестується в JVM. */
object AudioOutputLogic {
    fun parseMode(text: String?): DigitalOutput? = DigitalOutput.ofRaw(text?.trim()?.toIntOrNull())

    /** `aud_cap`: перший рядок — заголовок, далі `CodingType, N ch, частоти, розрядність`. */
    fun parseCaps(text: String?): List<AudioCap> = text.orEmpty().lineSequence().mapNotNull { line ->
        val parts = line.split(',').map { it.trim() }
        if (parts.size < 2 || parts[0].isEmpty() || parts[0] == "CodingType") return@mapNotNull null
        val ch = parts[1].removeSuffix("ch").trim().toIntOrNull() ?: return@mapNotNull null
        AudioCap(parts[0], ch)
    }.toList()

    /** `2 ch` → «2.0», `6 ch` → «5.1», `8 ch` → «7.1». */
    fun channelLayout(channels: Int): String = when (channels) {
        1 -> "1.0"
        2 -> "2.0"
        6 -> "5.1"
        8 -> "7.1"
        else -> "$channels кан."
    }

    /** «PCM 2.0 · AC-3 5.1» для вікна «ТВ приймає». */
    fun capsLabel(caps: List<AudioCap>): String? =
        caps.joinToString(" · ") { "${it.coding} ${channelLayout(it.channels)}" }.ifEmpty { null }

    fun modeLabel(mode: DigitalOutput?): String = when (mode) {
        DigitalOutput.Pcm -> "PCM"
        DigitalOutput.Spdif -> "Пряма передача · S/PDIF"
        DigitalOutput.Hdmi -> "Пряма передача · HDMI"
        null -> "невідомо"
    }

    /** Індекс сегмента «PCM / Пряма»: будь-яка пряма передача = 1. */
    fun segmentOf(mode: DigitalOutput?): Int = if (mode == null || mode == DigitalOutput.Pcm) 0 else 1

    fun percent(index: Int, max: Int): Int =
        if (max <= 0) 0 else Math.round(index * 100f / max).coerceIn(0, 100)

    /** `44100` → «44,1 кГц», `48000` → «48 кГц». */
    fun sampleRate(hz: Int?): String? {
        if (hz == null || hz <= 0) return null
        val khz = hz / 1000.0
        val s = if (hz % 1000 == 0) "${hz / 1000}" else String.format(Locale.ROOT, "%.1f", khz).replace('.', ',')
        return "$s кГц"
    }

    /** Назва виходу за `AudioDeviceInfo.TYPE_*`; невідомі типи пропускаються. */
    fun deviceName(type: Int): String? = when (type) {
        AudioDeviceInfo.TYPE_HDMI -> "HDMI"
        AudioDeviceInfo.TYPE_LINE_DIGITAL -> "S/PDIF"
        AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_AUX_LINE -> "лінійний вихід"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "динамік"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "навушники"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"
        else -> null
    }

    fun devicesLabel(types: List<Int>): String? =
        types.mapNotNull(::deviceName).distinct().joinToString(" · ").ifEmpty { null }
}

/** Знімок аудіовиходу для сторінки «Звук»: читається у фоні (sysfs). */
data class AudioOutputSnapshot(
    val mode: DigitalOutput?,
    val caps: List<AudioCap>,
    val devices: String?,
    val sampleRateHz: Int?,
)

/**
 * Гучність музики й цифровий вихід. Гучність (`STREAM_MUSIC`) змінюється звичайним дозволом;
 * режим виходу пишеться в sysfs через `system_control`, що пускає лише власників
 * `droidlogic.permission.SYSTEM_CONTROL` (збірка `system`).
 */
class AudioOutputControl(context: Context) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    val maxVolume: Int get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val volume: Int get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun setVolume(index: Int) {
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, index.coerceIn(0, maxVolume), 0) }
    }

    /** Режим виходу змінюємо самі лише з дозволом на `system_control`. */
    val canChangeMode: Boolean
        get() = app.checkSelfPermission(SYSTEM_CONTROL) == PackageManager.PERMISSION_GRANTED

    /** Блокуючий I/O: лише з фонового потоку. */
    fun read(): AudioOutputSnapshot = AudioOutputSnapshot(
        mode = AudioOutputLogic.parseMode(readText(DIGITAL_RAW)),
        caps = AudioOutputLogic.parseCaps(readText(AUD_CAP)),
        devices = AudioOutputLogic.devicesLabel(
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type },
        ),
        sampleRateHz = audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull(),
    )

    /** Блокуючий виклик binder: лише з фонового потоку. `false` — немає дозволу чи сервіс відмовив. */
    fun setMode(mode: DigitalOutput): Boolean = canChangeMode && SystemControl.writeSysFs(DIGITAL_RAW, mode.raw.toString())

    private fun readText(path: String): String? = runCatching { File(path).readText() }.getOrNull()

    companion object {
        const val SYSTEM_CONTROL = "droidlogic.permission.SYSTEM_CONTROL"
        const val DIGITAL_RAW = "/sys/class/audiodsp/digital_raw"
        const val AUD_CAP = "/sys/class/amhdmitx/amhdmitx0/aud_cap"
    }
}
