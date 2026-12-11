package com.tvshot.launcher

import android.app.Application
import com.tvshot.launcher.core.data.AppGraph

class TvShotApp : Application() {
    val graph: AppGraph by lazy { AppGraph(this) }
}
