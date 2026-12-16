package com.tvshot.launcher.core.design

import androidx.annotation.StringRes
import com.tvshot.launcher.R

/** Name resources for choices from the design core (pure, no UI). Read with `stringResource` or `UiText.res`. */
@StringRes
fun Accent.labelRes(): Int = when (this) {
    Accent.Olive -> R.string.core_accent_olive
    Accent.Moss -> R.string.core_accent_moss
    Accent.Khaki -> R.string.core_accent_khaki
}

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.Light -> R.string.core_theme_light
    ThemeMode.Dark -> R.string.core_theme_dark
}

@StringRes
fun AnimationMode.labelRes(): Int = when (this) {
    AnimationMode.Full -> R.string.core_animation_full
    AnimationMode.Light -> R.string.core_animation_light
    AnimationMode.Off -> R.string.core_animation_off
}
