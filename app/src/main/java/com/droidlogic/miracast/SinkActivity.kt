package com.droidlogic.miracast

/**
 * Перехідник до системної `/system/lib/libwfd_jni.so` (Miracast-приймач Amlogic, LN-11.6).
 *
 * Бібліотека в `JNI_OnLoad` реєструє нативні методи саме для класу
 * `com/droidlogic/miracast/SinkActivity` (так називався клас у стоковому `com.droidlogic.miracast`), тому
 * назва й сигнатури тут мають збігатися буква в букву, інакше реєстрація всіх шести впаде.
 * Це не Activity: бібліотека не чіпає вікно, відео йде апаратним шаром `amvideo` під вікном.
 * Назву й члени зберігає правило в `proguard-rules.pro`.
 */
class SinkActivity internal constructor(private val onError: () -> Unit) {

    private external fun nativeConnectWifiSource(sink: SinkActivity, ip: String, port: Int)
    private external fun nativeDisconnectSink()
    private external fun nativeResolutionSettings(hd: Boolean)
    private external fun nativeSetPlay()
    private external fun nativeSetPause()
    private external fun nativeSetTeardown()

    /** Викликається з нативного коду, коли сесія RTSP обірвалась. */
    @Suppress("unused")
    private fun notifyWfdError() = onError()

    /** Підключається до джерела [ip]:[port] (RTSP, зазвичай 7236). Викликати з потоку з `Looper`. */
    fun connect(ip: String, port: Int) = nativeConnectWifiSource(this, ip, port)

    fun disconnect() = nativeDisconnectSink()

    /** `true` — просити в джерела 1080p, інакше 720p. */
    fun setHd(hd: Boolean) = nativeResolutionSettings(hd)

    fun play() = nativeSetPlay()

    fun pause() = nativeSetPause()

    fun teardown() = nativeSetTeardown()

    companion object {
        /** Завантажує системну бібліотеку; `false`, якщо її немає (інша прошивка) чи реєстрація впала. */
        fun load(): Boolean = runCatching { System.loadLibrary("wfd_jni") }.isSuccess

        fun create(onError: () -> Unit) = SinkActivity(onError)
    }
}
