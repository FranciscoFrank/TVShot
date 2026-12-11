package com.tvshot.launcher.core.data.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import com.tvshot.launcher.core.data.apps.AppEntry

/** Зображення застосунку для розміру [widthPx]×[heightPx]; `null`, доки вантажиться. */
@Composable
fun rememberAppImage(loader: AppImageLoader, entry: AppEntry, widthPx: Int, heightPx: Int): State<AppImage?> =
    produceState(loader.peek(entry, widthPx, heightPx), loader, entry, widthPx, heightPx) {
        value = loader.load(entry, widthPx, heightPx)
    }
