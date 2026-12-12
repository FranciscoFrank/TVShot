package com.tvshot.launcher.feature.input

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Пристрій вводу, як його бачить редуктор: джерело й чи це алфавітна клавіатура. */
data class InputDeviceSnapshot(val sources: Int, val isAlphabeticKeyboard: Boolean)

/**
 * Режим, який лишається після відключення пристроїв: миша зникла, тож повертаємось до пульта; так
 * само, коли зникла остання алфавітна клавіатура. Чиста функція.
 */
fun modeAfterDevices(current: InputMode, devices: List<InputDeviceSnapshot>): InputMode = when (current) {
    InputMode.Mouse -> if (devices.any { it.sources and InputSources.MOUSE == InputSources.MOUSE }) current else InputMode.Remote
    InputMode.Keyboard -> if (devices.any { it.isAlphabeticKeyboard }) current else InputMode.Remote
    InputMode.Remote -> current
}

/**
 * Поточний режим вводу за останньою подією (LN-19.2) і лічильник сповіщень «Підключено мишу».
 * Тост показується один раз на підключення: після відключення миші дозволяється знову.
 */
class InputModeTracker(initial: InputMode = InputMode.Remote) {
    private val _mode = MutableStateFlow(initial)
    val mode: StateFlow<InputMode> = _mode

    private val _mouseNotice = MutableStateFlow(0)

    /** Збільшується щоразу, коли треба показати тост «Підключено мишу». */
    val mouseNotice: StateFlow<Int> = _mouseNotice

    private var announced = false

    private var lastKeyMode = InputMode.Remote

    /**
     * Клавіша ([keyCode], [source], [unicodeChar]) від пристрою: відрізняє пульт від USB-клавіатури
     * за самою клавішею, бо джерело в обох `KEYBOARD | DPAD` (LN-19.6).
     */
    fun onKey(
        keyCode: Int,
        source: Int,
        isAlphabeticKeyboard: Boolean,
        unicodeChar: Int,
        ctrl: Boolean,
        alt: Boolean,
        meta: Boolean,
    ) {
        val old = _mode.value
        val key = classifyKey(keyCode, unicodeChar, ctrl, alt, meta)
        val new = reduceKeyMode(old, lastKeyMode, source, isAlphabeticKeyboard, key)
        if (new == InputMode.Keyboard || new == InputMode.Remote) lastKeyMode = new
        if (new != old) _mode.value = new
    }

    /** Подія вводу з джерелом [source] (`InputEvent.source`). */
    fun onEvent(source: Int, isAlphabeticKeyboard: Boolean) {
        val old = _mode.value
        val new = reduceInputMode(old, source, isAlphabeticKeyboard)
        if (new != old) _mode.value = new
        if (shouldAnnounceMouse(old, new)) announceMouse()
    }

    /** Миша підключена (`onInputDeviceAdded`): тост одразу, не чекаючи руху. */
    fun onMouseAdded() = announceMouse()

    /** Список пристроїв змінився (відключення): при потребі повертає режим пульта. */
    fun onDevicesChanged(devices: List<InputDeviceSnapshot>) {
        val hasMouse = devices.any { it.sources and InputSources.MOUSE == InputSources.MOUSE }
        if (!hasMouse) announced = false
        val new = modeAfterDevices(_mode.value, devices)
        if (new != _mode.value) _mode.value = new
    }

    private fun announceMouse() {
        if (announced) return
        announced = true
        _mouseNotice.value += 1
    }
}
