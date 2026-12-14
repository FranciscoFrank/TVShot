package com.tvshot.launcher.feature.cast

import com.tvshot.launcher.core.data.pins.DefaultPins
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.feature.home.ShellIcons

/** Що на приставці приймає трансляцію (LN-11.1). */
enum class CastReceiver {
    /** AirScreen: AirPlay, Google Cast і Miracast в одному застосунку. */
    AirScreen,

    /** Системний приймач Miracast від droidlogic (Wi-Fi Direct). */
    Miracast,

    /** Нічого немає: підказуємо встановити APK приймача з флешки (Play Маркет вимкнено). */
    None,
}

/** Чиста логіка екрана «Трансляція»: вибір приймача й текст інструкції. */
object CastLogic {
    const val AIRSCREEN = DefaultPins.AIRSCREEN
    const val MIRACAST = "com.droidlogic.miracast"

    /** AirScreen уміє більше (iPhone, Chrome), тож має пріоритет над системним Miracast. */
    fun receiver(installed: Set<String>): CastReceiver = when {
        AIRSCREEN in installed -> CastReceiver.AirScreen
        MIRACAST in installed -> CastReceiver.Miracast
        else -> CastReceiver.None
    }

    /**
     * Стан екрана. [deviceName] — назва приставки (`Settings.Global.DEVICE_NAME`),
     * [p2pName] — ім'я Wi-Fi Direct, під яким її бачать у Miracast (на MXQ Pro
     * «SamsungDisplay[Miracast]», а не «MXQ Pro»).
     */
    fun state(receiver: CastReceiver, deviceName: String, p2pName: String?): CastUiState {
        val shown = if (receiver == CastReceiver.Miracast && !p2pName.isNullOrBlank()) p2pName else deviceName
        val pick = when (receiver) {
            CastReceiver.AirScreen -> "Оберіть назву, яку показує AirScreen"
            else -> "Оберіть «$shown»"
        }
        val needAirScreen = listOf("Потрібен приймач на приставці: APK ставиться з флешки")
        val iphone = CastPlatform(
            "iPhone / iPad", "AirPlay", ShellIcons.Smartphone,
            if (receiver == CastReceiver.AirScreen) {
                listOf("Відкрийте Пункт керування", "Натисніть «Повтор екрана»", pick)
            } else {
                needAirScreen
            },
        )
        val android = when (receiver) {
            CastReceiver.AirScreen -> CastPlatform(
                "Android", "Cast · Miracast", ShellIcons.Smartphone,
                listOf("Відкрийте шторку швидких налаштувань", "Натисніть «Трансляція» або Smart View", pick),
            )
            CastReceiver.Miracast -> CastPlatform(
                "Android", "Miracast · Smart View", ShellIcons.Smartphone,
                listOf("Відкрийте шторку швидких налаштувань", "Натисніть Smart View або «Бездротовий екран»", pick),
            )
            CastReceiver.None -> CastPlatform("Android", "Cast · Miracast", ShellIcons.Smartphone, needAirScreen)
        }
        val laptop = when (receiver) {
            CastReceiver.AirScreen -> CastPlatform(
                "Ноутбук", "Windows · Chrome", TvIcons.Laptop,
                listOf("Windows: натисніть Win + K", "Chrome: меню ⋮ → «Транслювати»", pick),
            )
            CastReceiver.Miracast -> CastPlatform(
                "Ноутбук", "Windows", TvIcons.Laptop,
                listOf("Натисніть Win + K", "Зачекайте, поки зʼявиться приставка", pick),
            )
            CastReceiver.None -> CastPlatform("Ноутбук", "Windows · Chrome", TvIcons.Laptop, needAirScreen)
        }
        return CastUiState(
            receiver = receiver,
            deviceName = shown,
            platforms = listOf(iphone, android, laptop),
            footnote = when (receiver) {
                CastReceiver.AirScreen -> "Телефон і приставка мають бути в одній домашній мережі."
                CastReceiver.Miracast ->
                    "Приставку видно, поки відкритий екран Miracast. Спільна мережа Wi-Fi не потрібна."
                CastReceiver.None -> "Скопіюйте APK приймача (наприклад, AirScreen) на флешку й відкрийте його в «Медіа» → «Файли»."
            },
        )
    }
}
