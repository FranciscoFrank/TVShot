package com.tvshot.launcher.core.system

import android.annotation.SuppressLint

/**
 * `android.os.SystemProperties.get` через рефлексію: публічного API для пропсів немає. Ціль одна
 * (API 23, без обмежень на приховані API); збій чи порожнє значення дають `null`.
 */
@SuppressLint("PrivateApi")
fun systemProperty(key: String): String? = runCatching {
    val cls = Class.forName("android.os.SystemProperties")
    cls.getMethod("get", String::class.java).invoke(null, key) as String
}.getOrNull()?.takeIf { it.isNotBlank() }
