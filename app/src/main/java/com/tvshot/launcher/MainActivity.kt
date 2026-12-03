package com.tvshot.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Єдина Activity лаунчера (HOME). Back на головному екрані нічого не робить (CLAUDE.md §5).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BackHandler(enabled = true) { /* HOME: нікуди повертатися */ }
            // Тимчасовий екран до LN-1.4/LN-2; кольори перейдуть у токени core/design.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFEBEBD8)),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("TV-Shot")
            }
        }
    }
}
