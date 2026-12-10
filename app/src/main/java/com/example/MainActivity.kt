package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.FullScreenWebViewScreen
import com.example.ui.SplashScreen
import com.example.ui.theme.ParentCompanyTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
      navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
    )

    setContent {
      ParentCompanyTheme {
        var showSplash by rememberSaveable { mutableStateOf(true) }

        if (showSplash) {
          SplashScreen(onSplashComplete = { showSplash = false })
        } else {
          FullScreenWebViewScreen(
            targetUrl = AppConfig.TARGET_WEBSITE_URL,
            isActive = true,
            onExitApp = { finish() },
          )
        }
      }
    }
  }
}
