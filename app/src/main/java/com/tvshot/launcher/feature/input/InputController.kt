package com.tvshot.launcher.feature.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * Єдина точка входу подій вводу вікна (LN-19.2–19.4): визначає режим (пульт / миша / клавіатура),
 * переводить Esc у Back, друк на поле й позицію курсора. Усе, що не потребує вікна, живе в чистих
 * [InputModeTracker], [RootKeys], [TypeTargets].
 *
 * [onBack] виконує «назад»; [replay] повторно подає клавішу після переведення фокуса на поле.
 */
class InputController(
    private val onBack: () -> Unit,
    private val replay: (KeyEvent) -> Unit,
) {
    val tracker = InputModeTracker()
    val typeTargets = TypeTargets()

    /** Лічильник очікування для курсора (LN-19.5). */
    val busy = CursorBusy()

    /** Позиція курсора в px вікна; читає лише `graphicsLayer` курсора. */
    var pointer: Offset by mutableStateOf(Offset.Zero)
        private set

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) {
            val d = InputDevice.getDevice(deviceId)
            if (d != null && d.sources and InputSources.MOUSE == InputSources.MOUSE) tracker.onMouseAdded()
        }

        override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()

        override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()
    }
    private var manager: InputManager? = null

    /** Слухач підключення пристроїв працює лише поки екран видимий. */
    fun start(context: Context) {
        val m = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return
        manager = m
        m.registerInputDeviceListener(deviceListener, null)
    }

    fun stop() {
        manager?.unregisterInputDeviceListener(deviceListener)
        manager = null
    }

    private fun refreshDevices() {
        val snapshots = ArrayList<InputDeviceSnapshot>()
        for (id in InputDevice.getDeviceIds()) {
            val d: InputDevice = InputDevice.getDevice(id) ?: continue
            snapshots += InputDeviceSnapshot(d.sources, d.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC)
        }
        tracker.onDevicesChanged(snapshots)
    }

    /** Клавіша до того, як її побачить екран; `true`, якщо поглинута. */
    fun onKey(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (down && e.repeatCount == 0) {
            val alphabetic = e.device?.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
            tracker.onKey(e.keyCode, e.source, alphabetic, e.unicodeChar, e.isCtrlPressed, e.isAltPressed, e.isMetaPressed)
        }
        when (RootKeys.action(e.keyCode, e.source)) {
            RootKeyAction.Back -> {
                if (down && e.repeatCount == 0) onBack()
                return true
            }
            RootKeyAction.Swallow -> return true
            RootKeyAction.Pass -> Unit
        }
        if (down && e.repeatCount == 0 && tracker.mode.value == InputMode.Keyboard &&
            RootKeys.isTypingKey(e.unicodeChar, e.isCtrlPressed, e.isAltPressed, e.isMetaPressed) &&
            typeTargets.needsRedirect() && typeTargets.redirect()
        ) {
            replay(e)
            return true
        }
        return false
    }

    /** Подія вказівника (наведення, натискання, коліщатко) до розбору вікном. */
    fun onMotion(ev: MotionEvent) {
        tracker.onEvent(ev.source, false)
        if (ev.source and InputSources.MOUSE == InputSources.MOUSE) pointer = Offset(ev.x, ev.y)
    }
}
