package com.tvshot.launcher.core.design

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.season.LocalSeasonDecor
import com.tvshot.launcher.core.design.season.TileDecorCache

/**
 * Режим анімацій (CLAUDE.md §4). Анімується лише `graphicsLayer` і фаза малювання,
 * жодних змін розмірів чи відступів (без перерахунку layout).
 */
enum class AnimationMode {
    /** Light + м'яка тінь, що плавно наростає разом зі scale. */
    Full,

    /**
     * Типовий. Scale 1.0 → 1.05/1.06 і кільце фокуса за 150 мс `FastOutSlowInEasing`;
     * тінь статична (з'являється одразу, без анімації висоти). Колір фону фокуса змінюється
     * миттєво, щоб текст (onStrong) не миготів на «старому» фоні.
     */
    Light,

    /** Без масштабу й анімацій: фокус показують кільце і колір, стан міняється миттєво. */
    Off,
}

val LocalAnimationMode = staticCompositionLocalOf { AnimationMode.Light }

/** Чиста логіка вибору параметрів фокуса за режимом (тестується без UI). */
internal object FocusPolicy {
    /** `null` означає «без анімації» (snap). */
    fun animationSpec(mode: AnimationMode): AnimationSpec<Float>? = when (mode) {
        AnimationMode.Off -> null
        else -> tween(Focus.ANIMATION_MILLIS, easing = FastOutSlowInEasing)
    }

    /** Масштаб: у режимі Off завжди 1. [progress] 0..1. */
    fun scale(mode: AnimationMode, target: Float, progress: Float): Float =
        if (mode == AnimationMode.Off) 1f else 1f + (target - 1f) * progress

    /** Висота тіні: Off немає, Light статична за фактом фокуса, Full росте з [progress]. */
    fun shadowElevation(mode: AnimationMode, progress: Float, focused: Boolean, max: Float): Float =
        when (mode) {
            AnimationMode.Off -> 0f
            AnimationMode.Light -> if (focused) max else 0f
            AnimationMode.Full -> max * progress
        }
}

internal enum class OkAction { None, Click, LongClick }

/** Що робить кнопка миші на поверхні фокуса (LN-19.3). */
internal enum class PointerAction { None, Click, LongClick }

/** ЛКМ = OK, ПКМ = довге OK (меню дій); ПКМ без меню нічого не робить. */
internal fun pointerAction(secondary: Boolean, hasLongClick: Boolean): PointerAction = when {
    !secondary -> PointerAction.Click
    hasLongClick -> PointerAction.LongClick
    else -> PointerAction.None
}

internal fun isOkKeyCode(code: Int): Boolean =
    code == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        code == AndroidKeyEvent.KEYCODE_ENTER ||
        code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

/**
 * Автомат OK-клавіші: короткий натиск = клік на відпусканні; довгий (системний повтор,
 * `repeatCount >= 1`) = довгий клік один раз, і тоді на відпусканні кліку немає.
 * Без обробника довгого кліку повтори ігноруються, тож утримання OK завершується звичайним кліком.
 */
internal class OkKeyTracker {
    private enum class Phase { Idle, Pressed, LongFired }

    private var phase = Phase.Idle

    fun onDown(repeatCount: Int, hasLongClick: Boolean): OkAction {
        if (repeatCount == 0) {
            phase = Phase.Pressed
            return OkAction.None
        }
        if (hasLongClick && phase == Phase.Pressed) {
            phase = Phase.LongFired
            return OkAction.LongClick
        }
        return OkAction.None
    }

    fun onUp(): OkAction {
        val result = if (phase == Phase.Pressed) OkAction.Click else OkAction.None
        phase = Phase.Idle
        return result
    }

    fun reset() {
        phase = Phase.Idle
    }
}

/** Радіус «пілюлі»: більший за половину будь-якої висоти, обрізається до піввисоти. */
val PillRadius: Dp = 200.dp

/**
 * Базова фокусована поверхня для всіх компонентів. Стан фокуса:
 * фон [focusedColor], кільце `soft` ([Focus.ringWidth], відступ [ringGap]) поза межами,
 * scale [scale], тінь. Кільце й тінь малюються, а не вкладаються в layout.
 * Контент отримує `focused`, щоб вибрати кольори (onStrong / onStrongMuted).
 *
 * OK/Enter = [onClick], довге OK = [onLongClick].
 */
@Composable
fun TvFocusSurface(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    radius: Dp = Radii.tileLarge,
    scale: Float = Focus.TILE_SCALE,
    restColor: Color = TvShotTheme.colors.surface,
    restBorder: Color? = TvShotTheme.colors.outline,
    focusedColor: Color = TvShotTheme.colors.strong,
    focusedBorder: Color? = null,
    ringGap: Dp = Focus.ringGap,
    showRing: Boolean = true,
    shadowElevation: Dp = 20.dp,
    role: Role = Role.Button,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    hint: HintKind? = null,
    /** Велика плитка: поверх вмісту малюється прикраса верхнього краю сезону (LN-29, `drawTileTop`). */
    seasonTop: Boolean = false,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val mode = LocalAnimationMode.current
    val ring = TvShotTheme.colors.soft
    val seasonColors = TvShotTheme.colors.season
    val topDecor = LocalSeasonDecor.current?.takeIf { seasonTop && it.drawsTileTop }
    var focused by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val tracker = remember { OkKeyTracker() }
    val currentClick by rememberUpdatedState(onClick)
    val currentLong by rememberUpdatedState(onLongClick)
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val hintSink = LocalHintSink.current
    val hintOwner = remember { Any() }
    val hintKind = resolveHintKind(hint, role, onLongClick != null)
    val currentHintKind by rememberUpdatedState(hintKind)
    val requester = focusRequester ?: remember { FocusRequester() }
    DisposableEffect(hintSink) {
        onDispose {
            hintSink?.blur(hintOwner)
            hintSink?.unhover(hintOwner)
        }
    }

    LaunchedEffect(focused, mode) {
        val target = if (focused) 1f else 0f
        val spec = FocusPolicy.animationSpec(mode)
        if (spec == null) progress.snapTo(target) else progress.animateTo(target, spec)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = FocusPolicy.scale(mode, scale, progress.value)
                scaleX = s
                scaleY = s
                this.shadowElevation =
                    FocusPolicy.shadowElevation(mode, progress.value, focused, shadowElevation.toPx())
                this.shape = shape
                clip = false
            }
            .drawBehind {
                val r = minOf(radius.toPx(), size.minDimension / 2f)
                drawRoundRect(if (focused) focusedColor else restColor, cornerRadius = CornerRadius(r))
                val border = if (focused) focusedBorder else restBorder
                if (border != null) {
                    val w = 2.dp.toPx()
                    drawRoundRect(
                        color = border,
                        topLeft = Offset(w / 2, w / 2),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(maxOf(r - w / 2, 0f)),
                        style = Stroke(w),
                    )
                }
                val alpha = progress.value
                if (showRing && alpha > 0f) {
                    val rw = Focus.ringWidth.toPx()
                    val out = ringGap.toPx() + rw / 2
                    drawRoundRect(
                        color = ring.copy(alpha = ring.alpha * alpha),
                        topLeft = Offset(-out, -out),
                        size = Size(size.width + 2 * out, size.height + 2 * out),
                        cornerRadius = CornerRadius(r + out),
                        style = Stroke(rw),
                    )
                }
            }
            // Прикраса растрова й спільна для плиток одного розміру (LN-17.5): плитка перемальовується
            // на кожному кадрі фокуса, а шляхи з clipPath на Mali-450 давали пропущені кадри.
            .then(if (topDecor != null) Modifier.drawWithCache {
                val r = minOf(radius.toPx(), size.minDimension / 2f)
                val decor = TileDecorCache.get(topDecor, seasonColors, size, r, this, layoutDirection)
                onDrawWithContent {
                    drawContent()
                    if (decor != null) drawImage(decor)
                }
            } else Modifier)
            .focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) hintSink?.focus(hintOwner, currentHintKind) else {
                    tracker.reset()
                    hintSink?.blur(hintOwner)
                }
            }
            .focusable()
            .onKeyEvent { e ->
                if (!isOkKeyCode(e.nativeKeyEvent.keyCode)) return@onKeyEvent false
                val action = when (e.type) {
                    KeyEventType.KeyDown ->
                        tracker.onDown(e.nativeKeyEvent.repeatCount, currentLong != null)
                    KeyEventType.KeyUp -> tracker.onUp()
                    else -> OkAction.None
                }
                when (action) {
                    OkAction.Click -> currentClick()
                    OkAction.LongClick -> currentLong?.invoke()
                    OkAction.None -> Unit
                }
                true
            }
            .pointerInput(requester, hintSink) {
                awaitPointerEventScope {
                    var secondary = false
                    while (true) {
                        val e = awaitPointerEvent()
                        val change = e.changes.firstOrNull() ?: continue
                        if (change.type != PointerType.Mouse) continue
                        when (e.type) {
                            PointerEventType.Enter -> {
                                hintSink?.hover(hintOwner, currentHintKind)
                                requester.requestFocus()
                            }
                            PointerEventType.Exit -> hintSink?.unhover(hintOwner)
                            PointerEventType.Move -> if (!focused) {
                                hintSink?.hover(hintOwner, currentHintKind)
                                requester.requestFocus()
                            }
                            PointerEventType.Press -> {
                                secondary = e.buttons.isSecondaryPressed
                                if (!focused) requester.requestFocus()
                            }
                            PointerEventType.Release -> {
                                val inside = change.position.x in 0f..size.width.toFloat() &&
                                    change.position.y in 0f..size.height.toFloat()
                                if (inside) {
                                    when (pointerAction(secondary, currentLong != null)) {
                                        PointerAction.Click -> currentClick()
                                        PointerAction.LongClick -> currentLong?.invoke()
                                        PointerAction.None -> Unit
                                    }
                                    change.consume()
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                this.role = role
                this.contentDescription = contentDescription
                onClick { currentClick(); true }
                if (onLongClick != null) onLongClick { currentLong?.invoke(); true }
            },
        contentAlignment = contentAlignment,
    ) {
        content(focused)
    }
}
