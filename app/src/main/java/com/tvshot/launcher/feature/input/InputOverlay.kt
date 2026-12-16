package com.tvshot.launcher.feature.input

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintKind
import com.tvshot.launcher.core.design.HintPlacement
import com.tvshot.launcher.core.design.HintSink
import com.tvshot.launcher.core.design.KeyHintsBar
import kotlinx.coroutines.delay

/** Курсор за типом елемента під указівником (LN-19.5). Чиста логіка. */
fun cursorKindFor(hovered: HintKind?, busy: Boolean = false): CursorKind = if (busy) CursorKind.Waiting else when (hovered) {
    null -> CursorKind.Normal
    HintKind.TextField -> CursorKind.OverText
    else -> CursorKind.OverButton
}

/**
 * Шар поверх усього UI: підказки внизу (LN-4), тост «Підключено мишу» й курсор-цятка (лише
 * «Розширений» режим і лише з мишею, інакше не компонується).
 */
@Composable
fun InputOverlay(
    controller: InputController,
    sink: HintSink,
    uiMode: UiMode,
    showHints: Boolean,
    canGoBack: Boolean,
    modifier: Modifier = Modifier,
) {
    val mode by controller.tracker.mode.collectAsStateWithLifecycle()
    val notice by controller.tracker.mouseNotice.collectAsStateWithLifecycle()
    var noticeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(notice) {
        if (notice > 0) {
            noticeVisible = true
            delay(3_000)
            noticeVisible = false
        }
    }
    Box(modifier.fillMaxSize()) {
        if (HintMapping.visible(uiMode, showHints)) HintBarHost(sink, mode, canGoBack)
        MouseConnectedNotice(noticeVisible, Modifier.align(Alignment.TopCenter).padding(top = 164.dp))
        if (mode.showsCursor && uiMode == UiMode.Advanced) {
            CursorDot(cursorKindFor(sink.hovered, controller.busy.isBusy), position = { controller.pointer })
        }
    }
}

/** Єдиний читач стану [HintSink]: лише ця функція рекомпонується при зміні фокуса. */
@Composable
private fun BoxScope.HintBarHost(sink: HintSink, mode: InputMode, canGoBack: Boolean) {
    if (sink.suppressed > 0) return
    val override = sink.override
    val specs = when {
        override != null -> HintMapping.adapt(override, mode)
        else -> {
            val kind = (if (mode == InputMode.Mouse) sink.hovered else null) ?: sink.focused ?: return
            HintMapping.hints(kind, mode).let { if (canGoBack) it else HintMapping.withoutBack(it) }
        }
    }
    val hints = specs.toKeyHints()
    val placement = if (override != null) sink.overridePlacement else HintPlacement.Screen
    when (placement.side) {
        HintPlacement.Side.Screen ->
            KeyHintsBar(hints, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp), compact = true)
        HintPlacement.Side.Start, HintPlacement.Side.End -> Box(
            Modifier
                .align(if (placement.side == HintPlacement.Side.Start) Alignment.BottomStart else Alignment.BottomEnd)
                .width(placement.width)
                .padding(bottom = 28.dp),
            contentAlignment = Alignment.Center,
        ) { KeyHintsBar(hints, compact = true) }
    }
}
