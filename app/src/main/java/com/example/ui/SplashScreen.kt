package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.AppConfig
import com.example.R
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.IslamicGreenTint
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
  val logoScale = remember { Animatable(0.20f) }
  val logoAlpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    launch {
      logoAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 350),
      )
    }
    logoScale.animateTo(
      targetValue = 1f,
      animationSpec =
        tween(
          durationMillis = AppConfig.SPLASH_ZOOM_DURATION_MS,
          easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f),
        ),
    )
    onSplashComplete()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(PureWhite)
        .drawBehind {
          // Green & White soft radial-to-edge background wash
          drawRect(
            brush =
              Brush.verticalGradient(
                0.0f to IslamicGreenTint,
                0.28f to PureWhite,
                0.72f to PureWhite,
                1.0f to IslamicGreenTint,
              )
          )

          // Islamic Jali (Geometric 8-Point Star Lattice) Texture
          val cellSize = 64.dp.toPx()
          val jaliColor = IslamicGreen.copy(alpha = 0.085f)
          val jaliAccentColor = IslamicGreen.copy(alpha = 0.045f)
          val strokeThin = Stroke(width = 1.1.dp.toPx())
          val cols = (size.width / cellSize).toInt() + 2
          val rows = (size.height / cellSize).toInt() + 2

          for (row in -1 until rows) {
            for (col in -1 until cols) {
              val cx = col * cellSize + if (row % 2 == 0) 0f else cellSize * 0.5f
              val cy = row * cellSize
              val outerR = cellSize * 0.34f
              val innerR = cellSize * 0.16f

              // 8-point Islamic geometric star
              val starPath = Path()
              for (i in 0 until 16) {
                val angle = (i * PI / 8.0)
                val r = if (i % 2 == 0) outerR else innerR
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
              }
              starPath.close()
              drawPath(path = starPath, color = jaliColor, style = strokeThin)

              // Interlocking diamond lattice lines
              val diamondPath =
                Path().apply {
                  moveTo(cx, cy - cellSize * 0.5f)
                  lineTo(cx + cellSize * 0.5f, cy)
                  lineTo(cx, cy + cellSize * 0.5f)
                  lineTo(cx - cellSize * 0.5f, cy)
                  close()
                }
              drawPath(path = diamondPath, color = jaliAccentColor, style = strokeThin)
            }
          }

          // Subtle luminous white & green center glow behind the zooming logo
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    PureWhite.copy(alpha = 0.92f),
                    PureWhite.copy(alpha = 0.55f),
                    Color.Transparent,
                  ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension * 0.42f,
              ),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width / 2f, size.height / 2f),
          )
        }
        .testTag("splash_screen")
  ) {
    // Only the Official Logo centered with smooth 2.5s Zoom-In Animation (zero text anywhere)
    Image(
      painter = painterResource(id = R.drawable.img_official_logo),
      contentDescription = stringResource(R.string.official_logo_desc),
      contentScale = ContentScale.Fit,
      modifier =
        Modifier.align(Alignment.Center)
          .size(230.dp)
          .graphicsLayer {
            scaleX = logoScale.value
            scaleY = logoScale.value
          }
          .alpha(logoAlpha.value)
          .testTag("splash_logo"),
    )
  }
}
