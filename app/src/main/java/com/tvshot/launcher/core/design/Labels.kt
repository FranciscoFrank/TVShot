package com.tvshot.launcher.core.design

/** Українські підписи для виборів із ядра дизайну (чисті, без UI). */
fun Accent.label(): String = when (this) {
    Accent.Olive -> "Олива"
    Accent.Moss -> "Мох"
    Accent.Khaki -> "Хакі"
}

fun ThemeMode.label(): String = when (this) {
    ThemeMode.Light -> "Світла"
    ThemeMode.Dark -> "Темна"
}

fun AnimationMode.label(): String = when (this) {
    AnimationMode.Full -> "Повні"
    AnimationMode.Light -> "Легкі"
    AnimationMode.Off -> "Вимкнені"
}
