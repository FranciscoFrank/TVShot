package com.tvshot.launcher.core.data.image

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class ImageKind {
    /** 16:9, показується на всю плитку. */
    Banner,

    /** Квадратна, з альфою; показується на малій підкладці. */
    Icon,
}

@Immutable
data class AppImage(val bitmap: Bitmap, val kind: ImageKind)

/** Ключ кешу: пакет + активність + вид + розмір у px. */
data class ImageKey(
    val packageName: String,
    val activityName: String,
    val kind: ImageKind,
    val width: Int,
    val height: Int,
)
