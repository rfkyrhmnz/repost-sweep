package com.repostsweep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UnreelObsidianPurpleScheme = darkColorScheme(
  primary = VioletPrimary,
  onPrimary = Color.White,
  primaryContainer = GlassElevated,
  onPrimaryContainer = InkPure,
  secondary = OrchidGlow,
  onSecondary = ObsidianBlack,
  tertiary = MagentaSpark,
  onTertiary = ObsidianBlack,
  background = ObsidianBlack,
  onBackground = InkPure,
  surface = GlassCardSolid,
  onSurface = InkPure,
  surfaceVariant = GlassElevated,
  onSurfaceVariant = InkSoft,
  outline = GlassBorder,
  error = RoseDanger
)

@Composable
fun UnreelTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = UnreelObsidianPurpleScheme,
    typography = Typography,
    content = content
  )
}
