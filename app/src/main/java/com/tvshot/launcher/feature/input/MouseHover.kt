package com.tvshot.launcher.feature.input

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Наведення миші = фокус (LN-19.3): коли курсор входить у елемент, фокус переходить на
 * нього, тож плитка показує ту саму анімацію, що й від D-pad ([requester] прив'язаний до
 * `TvFocusSurface`). Не реагує на дотики: `Enter` приходить лише від наведення миші.
 * Потребує перевірки на приставці: у touch mode Android фокус може не братися.
 */
fun Modifier.hoverFocus(requester: FocusRequester): Modifier =
    pointerInput(requester) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Enter) requester.requestFocus()
            }
        }
    }
