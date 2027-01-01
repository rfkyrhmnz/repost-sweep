package com.repostsweep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UnreelAuroraScheme = darkColorScheme(
  primary = UnreelCobalt,
  onPrimary = Color.White,
  primaryContainer = AuroraElevated,
  onPrimaryContainer = InkPrimary,
  secondary = UnreelCyan,
  onSecondary = AuroraMidnight,
  tertiary = UnreelCoral,
  onTertiary = Color.White,
  background = AuroraMidnight,
  onBackground = InkPrimary,
  surface = AuroraSurface,
  onSurface = InkPrimary,
  surfaceVariant = AuroraElevated,
  onSurfaceVariant = InkSecondary,
  outline = AuroraBorder,
  error = UnreelCoral
)

@Composable
fun UnreelTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = UnreelAuroraScheme,
    typography = Typography,
    content = content
  )
}
