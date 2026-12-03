package com.tvshot.launcher.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Радіуси (CLAUDE.md §4). */
object Radii {
    val tileLarge: Dp = 28.dp
    val tileSmall: Dp = 22.dp
    val settingRow: Dp = 22.dp
    val chip: Dp = 14.dp
    val circleButton: Dp = 32.dp
}

@Immutable
class TvShotShapes(
    val tileLarge: RoundedCornerShape = RoundedCornerShape(Radii.tileLarge),
    val tileSmall: RoundedCornerShape = RoundedCornerShape(Radii.tileSmall),
    val settingRow: RoundedCornerShape = RoundedCornerShape(Radii.settingRow),
    val chip: RoundedCornerShape = RoundedCornerShape(Radii.chip),
    /** Чип-«пілюля» (радіус 50 % меншої сторони). */
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
    val circleButton: RoundedCornerShape = RoundedCornerShape(Radii.circleButton),
)
