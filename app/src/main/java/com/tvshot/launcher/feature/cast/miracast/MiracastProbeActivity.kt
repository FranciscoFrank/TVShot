package com.tvshot.launcher.feature.cast.miracast

import android.os.Bundle
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Тестовий екран прототипу приймача (LN-11.6): повноекранний `SurfaceView` пробиває у вікні
 * «дірку», крізь яку видно апаратний шар `amvideo`, а зверху рядок стану. Запуск лише з ADB
 * (дозвіл `DUMP` є в оболонки): `am start -n <pkg>/com.tvshot.launcher.feature.cast.miracast.MiracastProbeActivity`.
 * Екрани за макетом — LN-11.7–11.8.
 */
class MiracastProbeActivity : ComponentActivity() {
    private var status by mutableStateOf("Запуск…")
    private lateinit var receiver: MiracastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        receiver = MiracastReceiver(applicationContext) { status = it }
        setContent {
            TvShotTheme {
                Box(Modifier.fillMaxSize()) {
                    AndroidView(factory = { SurfaceView(it) }, modifier = Modifier.fillMaxSize())
                    TvText(
                        status,
                        style = TvShotTheme.typography.meta,
                        color = TvShotTheme.colors.text,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(40.dp)
                            .background(TvShotTheme.colors.surface, RoundedCornerShape(14.dp))
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
        receiver.start()
    }

    override fun onDestroy() {
        receiver.stop()
        super.onDestroy()
    }
}
