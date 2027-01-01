package com.repostsweep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RepostSweepDarkScheme = darkColorScheme(
  primary = TikTokRose,
  onPrimary = Color.White,
  secondary = TikTokCyan,
  onSecondary = ObsidianBg,
  tertiary = ElectricViolet,
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = SurfaceDark,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = BorderSubtle,
  error = TikTokRose
)

@Composable
fun RepostSweepTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = RepostSweepDarkScheme,
    typography = Typography,
    content = content
  )
}
