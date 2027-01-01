package com.repostsweep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RepostSweepOledScheme = darkColorScheme(
  primary = VioletGlow,
  onPrimary = Color.White,
  primaryContainer = VioletMuted,
  onPrimaryContainer = TextOffWhite,
  secondary = VioletDeep,
  onSecondary = Color.White,
  tertiary = AccentRose,
  background = OledBlack,
  onBackground = TextOffWhite,
  surface = SurfaceCard,
  onSurface = TextOffWhite,
  surfaceVariant = SurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = BorderHairline,
  error = AccentRose
)

@Composable
fun RepostSweepTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = RepostSweepOledScheme,
    typography = Typography,
    content = content
  )
}
