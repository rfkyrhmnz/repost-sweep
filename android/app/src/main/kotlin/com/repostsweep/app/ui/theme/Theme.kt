package com.repostsweep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RepostSweepLightScheme = lightColorScheme(
  primary = BrandBlue,
  onPrimary = Color.White,
  primaryContainer = BrandBlueSoft,
  onPrimaryContainer = BrandBlueDark,
  secondary = AccentSky,
  onSecondary = Color.White,
  tertiary = AccentRose,
  onTertiary = Color.White,
  background = PageCanvas,
  onBackground = InkPrimary,
  surface = CardWhite,
  onSurface = InkPrimary,
  surfaceVariant = InputSurface,
  onSurfaceVariant = InkSecondary,
  outline = DividerLight,
  error = AccentRose
)

@Composable
fun RepostSweepTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = RepostSweepLightScheme,
    typography = Typography,
    content = content
  )
}
