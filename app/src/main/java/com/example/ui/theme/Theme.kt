package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppColorScheme =
  lightColorScheme(
    primary = IslamicGreen,
    onPrimary = PureWhite,
    primaryContainer = IslamicGreenTint,
    onPrimaryContainer = IslamicGreenDark,
    secondary = IslamicGreenLight,
    onSecondary = PureWhite,
    tertiary = GoldAccent,
    background = PureWhite,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = SurfaceNeutral,
    onSurfaceVariant = InkMuted,
    outline = BorderGreenTint,
    error = ErrorCoral,
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun ParentCompanyTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = AppColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
