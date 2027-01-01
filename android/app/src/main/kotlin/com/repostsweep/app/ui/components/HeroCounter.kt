package com.repostsweep.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.SweepStats
import com.repostsweep.app.ui.theme.BorderHairline
import com.repostsweep.app.ui.theme.OutlineZero
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.SurfacePill
import com.repostsweep.app.ui.theme.TextOffWhite
import com.repostsweep.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

private val numberFormatter: NumberFormat =
  NumberFormat.getIntegerInstance(Locale.Builder().setLanguage("en").setRegion("US").build())

fun formatCountDisplay(value: Int): String = numberFormatter.format(value)

/**
 * Iconic giant display counter inspired by modern minimalist OLED cleaner UI:
 * - Hollow outlined '0' when Ready to scan
 * - Solid bold rolling counter when scanning (0 -> 1,000) and deleting (1,000 -> 0)
 * - Floating `✓ X cleaned >` interactive pill underneath
 */
@Composable
fun HeroCounterBlock(
  mode: EngineMode,
  stats: SweepStats,
  hasCompletedScan: Boolean,
  isDryRun: Boolean,
  onClickCleanedPill: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cleanedNow = if (isDryRun) stats.dryRunCount else stats.deleted
  val displayNumber = when (mode) {
    EngineMode.SCANNING -> stats.totalScanned
    EngineMode.DELETING, EngineMode.PAUSED, EngineMode.CAPTCHA_PAUSED -> stats.remaining
    EngineMode.COMPLETED -> 0
    EngineMode.IDLE, EngineMode.CHECKING_LOGIN -> {
      if (hasCompletedScan) stats.remaining else 0
    }
  }

  val isHollowZero = displayNumber == 0 && !hasCompletedScan &&
    (mode == EngineMode.IDLE || mode == EngineMode.CHECKING_LOGIN)

  val subtitle = when (mode) {
    EngineMode.CHECKING_LOGIN -> "Checking login..."
    EngineMode.SCANNING -> "Scanning Reposts..."
    EngineMode.DELETING -> "Reposts Left"
    EngineMode.PAUSED -> "Paused"
    EngineMode.CAPTCHA_PAUSED -> "Verification Required"
    EngineMode.COMPLETED -> "All Reposts Cleared!"
    EngineMode.IDLE -> when {
      hasCompletedScan && stats.remaining > 0 -> "Reposts Found"
      hasCompletedScan && stats.totalScanned == 0 -> "No Reposts Found"
      else -> "Ready to scan"
    }
  }

  val infinite = rememberInfiniteTransition(label = "heroPulse")
  val pulseAlpha by infinite.animateFloat(
    initialValue = 0.55f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulseAlpha"
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    if (isHollowZero) {
      Text(
        text = "0",
        style = TextStyle(
          color = OutlineZero,
          fontSize = 86.sp,
          fontWeight = FontWeight.Black,
          drawStyle = Stroke(width = 5f, join = StrokeJoin.Round)
        ),
        modifier = Modifier.alpha(if (mode == EngineMode.CHECKING_LOGIN) pulseAlpha else 1f)
      )
    } else {
      AnimatedContent(
        targetState = displayNumber,
        transitionSpec = {
          val direction = if (targetState < initialState) -1 else 1
          (slideInVertically(tween(170)) { direction * it / 3 } +
            fadeIn(tween(170)) +
            scaleIn(initialScale = 0.92f, animationSpec = tween(170))) togetherWith
            (slideOutVertically(tween(140)) { -direction * it / 3 } + fadeOut(tween(140)))
        },
        label = "giantCounter"
      ) { value ->
        Text(
          text = formatCountDisplay(value),
          color = if (mode == EngineMode.COMPLETED) StatusGreen else TextOffWhite,
          fontSize = 86.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = (-2).sp
        )
      }
    }

    Spacer(Modifier.height(2.dp))

    Text(
      text = subtitle,
      color = if (mode == EngineMode.COMPLETED) StatusGreen else TextSecondary,
      fontSize = 14.5.sp,
      fontWeight = FontWeight.Medium,
      modifier = Modifier.alpha(if (mode == EngineMode.SCANNING || mode == EngineMode.CHECKING_LOGIN) pulseAlpha else 1f)
    )

    Spacer(Modifier.height(10.dp))

    // Right-aligned floating `✓ X cleaned >` pill (like ClearTok!)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      horizontalArrangement = Arrangement.End
    ) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(SurfacePill)
          .border(1.dp, BorderHairline, CircleShape)
          .clickable(onClick = onClickCleanedPill)
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = "${formatCountDisplay(cleanedNow)} cleaned",
          color = TextSecondary,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(3.dp))
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(15.dp)
        )
      }
    }
  }
}
