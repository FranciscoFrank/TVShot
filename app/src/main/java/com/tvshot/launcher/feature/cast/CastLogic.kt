package com.tvshot.launcher.feature.cast

import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.pins.DefaultPins
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.i18n.UiText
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
            CastReceiver.AirScreen -> UiText.res(R.string.cast_step_pick_airscreen)
            else -> UiText.res(R.string.cast_step_pick_name, shown)
        }
        val needAirScreen = listOf(UiText.res(R.string.cast_step_need_receiver))
        val iphone = CastPlatform(
            UiText.Raw("iPhone / iPad"), UiText.Raw("AirPlay"), ShellIcons.Smartphone,
            if (receiver == CastReceiver.AirScreen) {
                listOf(
                    UiText.res(R.string.cast_step_ios_control_center),
                    UiText.res(R.string.cast_step_ios_mirroring),
                    pick,
                )
            } else {
                needAirScreen
            },
        )
        val android = when (receiver) {
            CastReceiver.AirScreen -> CastPlatform(
                UiText.Raw("Android"), UiText.Raw("Cast · Miracast"), ShellIcons.Smartphone,
                listOf(
                    UiText.res(R.string.cast_step_android_open_shade),
                    UiText.res(R.string.cast_step_android_cast_or_smart_view),
                    pick,
                ),
            )
            CastReceiver.Miracast -> CastPlatform(
                UiText.Raw("Android"), UiText.Raw("Miracast · Smart View"), ShellIcons.Smartphone,
                listOf(
                    UiText.res(R.string.cast_step_android_open_shade),
                    UiText.res(R.string.cast_step_android_smart_view_or_wireless),
                    pick,
                ),
            )
            CastReceiver.None ->
                CastPlatform(UiText.Raw("Android"), UiText.Raw("Cast · Miracast"), ShellIcons.Smartphone, needAirScreen)
        }
        val laptopTitle = UiText.res(R.string.cast_platform_laptop)
        val laptop = when (receiver) {
            CastReceiver.AirScreen -> CastPlatform(
                laptopTitle, UiText.Raw("Windows · Chrome"), TvIcons.Laptop,
                listOf(
                    UiText.res(R.string.cast_step_laptop_win_k_windows),
                    UiText.res(R.string.cast_step_laptop_chrome_cast),
                    pick,
                ),
            )
            CastReceiver.Miracast -> CastPlatform(
                laptopTitle, UiText.Raw("Windows"), TvIcons.Laptop,
                listOf(
                    UiText.res(R.string.cast_step_laptop_win_k),
                    UiText.res(R.string.cast_step_laptop_wait),
                    pick,
                ),
            )
            CastReceiver.None -> CastPlatform(laptopTitle, UiText.Raw("Windows · Chrome"), TvIcons.Laptop, needAirScreen)
        }
        return CastUiState(
            receiver = receiver,
            deviceName = shown,
            platforms = listOf(iphone, android, laptop),
            footnote = UiText.res(
                when (receiver) {
                    CastReceiver.AirScreen -> R.string.cast_footnote_airscreen
                    CastReceiver.Miracast -> R.string.cast_footnote_miracast
                    CastReceiver.None -> R.string.cast_footnote_none
                },
            ),
        )
    }
}
