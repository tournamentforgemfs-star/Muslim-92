package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import com.example.ui.FullScreenWebViewScreen
import com.example.ui.SplashScreen
import com.example.ui.theme.ParentCompanyTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
      navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
    )

    setContent {
      ParentCompanyTheme {
        var minSplashDone by rememberSaveable { mutableStateOf(false) }
        var webGateCleared by rememberSaveable { mutableStateOf(false) }
        var splashForceTimeout by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(Unit) {
          delay(7500L)
          splashForceTimeout = true
        }

        val showSplash = !splashForceTimeout && (!minSplashDone || !webGateCleared)

        Box(modifier = Modifier.fillMaxSize()) {
          // Pre-load WebView silently underneath the Islamic Jali splash so AI Studio's
          // cookie-check watermark finishes before the splash reveals Official Muslim 92.
          FullScreenWebViewScreen(
            targetUrl = AppConfig.TARGET_WEBSITE_URL,
            isActive = !showSplash,
            suppressInitialLoader = showSplash,
            onDestinationReady = { webGateCleared = true },
            onExitApp = { finish() },
          )

          AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 250)),
            modifier =
              Modifier.fillMaxSize()
                .zIndex(10f)
                .pointerInput(Unit) {},
          ) {
            SplashScreen(onSplashComplete = { minSplashDone = true })
          }
        }
      }
    }
  }
}
