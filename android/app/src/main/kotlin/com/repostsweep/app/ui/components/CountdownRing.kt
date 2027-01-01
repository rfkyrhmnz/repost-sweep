package com.repostsweep.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.SweepStats
import com.repostsweep.app.ui.theme.ElectricViolet
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextPrimary
import com.repostsweep.app.ui.theme.TextSecondary
import com.repostsweep.app.ui.theme.TikTokCyan
import com.repostsweep.app.ui.theme.TikTokRose
import java.text.NumberFormat
import java.util.Locale

private val idNumberFormatter: NumberFormat = NumberFormat.getIntegerInstance(Locale("id", "ID"))

fun formatNumberId(value: Int): String = idNumberFormatter.format(value)

/**
 * Centerpiece animated radial ring showing:
 * - Pulsing scanner radar while scanning (0 -> N)
 * - Total repost badge after scan
 * - Live countdown ring from total (e.g., 1.000) -> 0 during Delete All
 * - Emerald celebration state at 0 remaining
 */
@Composable
fun RepostCountdownRing(
  mode: EngineMode,
  stats: SweepStats,
  hasCompletedScan: Boolean,
  isDryRun: Boolean,
  modifier: Modifier = Modifier
) {
  val doneCount = if (isDryRun) stats.dryRunCount else stats.deleted
  val processed = doneCount + stats.failed
  val targetProgress = when (mode) {
    EngineMode.COMPLETED -> 1f
    EngineMode.DELETING, EngineMode.PAUSED, EngineMode.CAPTCHA_PAUSED -> {
      if (stats.totalScanned > 0) {
        (processed.toFloat() / stats.totalScanned.toFloat()).coerceIn(0f, 1f)
      } else 0f
    }
    EngineMode.IDLE -> {
      if (stats.totalScanned > 0 && processed > 0) {
        (processed.toFloat() / stats.totalScanned.toFloat()).coerceIn(0f, 1f)
      } else 0f
    }
    EngineMode.SCANNING -> 0.25f
  }

  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
    label = "ringProgress"
  )

  val infinite = rememberInfiniteTransition(label = "ringPulse")
  val scanSweepStart by infinite.animateFloat(
    initialValue = -90f,
    targetValue = 270f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "scanSpin"
  )
  val glowAlpha by infinite.animateFloat(
    initialValue = 0.14f,
    targetValue = 0.32f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "glowPulse"
  )

  Box(
    modifier = modifier.size(230.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 13.dp.toPx()
      val pad = strokePx / 2f + 10.dp.toPx()
      val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
      val topLeft = Offset(pad, pad)

      // Subtle outer glow when active
      if (mode == EngineMode.SCANNING || mode == EngineMode.DELETING || mode == EngineMode.COMPLETED) {
        val glowColor = when (mode) {
          EngineMode.SCANNING -> TikTokCyan
          EngineMode.COMPLETED -> StatusGreen
          else -> TikTokRose
        }
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.52f
          )
        )
      }

      // Base circular track
      drawArc(
        color = Color(0x18FFFFFF),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
      )

      // Active arc
      when (mode) {
        EngineMode.SCANNING -> {
          drawArc(
            brush = Brush.sweepGradient(listOf(TikTokCyan, ElectricViolet, TikTokCyan)),
            startAngle = scanSweepStart,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
          )
        }

        EngineMode.COMPLETED -> {
          drawArc(
            brush = Brush.sweepGradient(listOf(StatusGreen, TikTokCyan, StatusGreen)),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
          )
        }

        EngineMode.PAUSED, EngineMode.CAPTCHA_PAUSED -> {
          drawArc(
            color = StatusAmber,
            startAngle = -90f,
            sweepAngle = (animatedProgress * 360f).coerceAtLeast(8f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
          )
        }

        else -> {
          val sweep = if (hasCompletedScan && stats.totalScanned > 0 && animatedProgress == 0f) {
            360f
          } else {
            animatedProgress * 360f
          }
          if (sweep > 0f) {
            val brush = if (mode == EngineMode.DELETING) {
              Brush.sweepGradient(listOf(TikTokCyan, ElectricViolet, TikTokRose, TikTokCyan))
            } else {
              Brush.sweepGradient(listOf(TikTokCyan.copy(alpha = 0.7f), TikTokRose.copy(alpha = 0.7f), TikTokCyan.copy(alpha = 0.7f)))
            }
            drawArc(
              brush = brush,
              startAngle = -90f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
          }
        }
      }
    }

    // Center content
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      when {
        mode == EngineMode.COMPLETED -> {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Selesai",
            tint = StatusGreen,
            modifier = Modifier.size(34.dp)
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "0",
            color = StatusGreen,
            fontSize = 46.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = "SEMUA BERSIH!",
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          )
        }

        mode == EngineMode.SCANNING -> {
          Text(
            text = "MEMINDAI",
            color = TikTokCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = formatNumberId(stats.totalScanned),
            color = TextPrimary,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = "repost terdeteksi",
            color = TextSecondary,
            fontSize = 12.sp
          )
        }

        mode == EngineMode.DELETING || mode == EngineMode.PAUSED || mode == EngineMode.CAPTCHA_PAUSED -> {
          Text(
            text = when (mode) {
              EngineMode.PAUSED -> "DIJEDA"
              EngineMode.CAPTCHA_PAUSED -> "VERIFIKASI"
              else -> if (isDryRun) "SIMULASI" else "MENGHAPUS"
            },
            color = if (mode == EngineMode.DELETING) TikTokRose else StatusAmber,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
          )
          Spacer(Modifier.height(2.dp))
          // Animated rolling countdown number (e.g. 1.000 -> 999 -> ... -> 0)
          AnimatedContent(
            targetState = stats.remaining,
            transitionSpec = {
              (slideInVertically { -it / 3 } + fadeIn(tween(130))) togetherWith
                (slideOutVertically { it / 3 } + fadeOut(tween(130)))
            },
            label = "countdownNumber"
          ) { remaining ->
            Text(
              text = formatNumberId(remaining),
              color = TextPrimary,
              fontSize = 46.sp,
              fontWeight = FontWeight.ExtraBold,
              fontFamily = FontFamily.Monospace
            )
          }
          Text(
            text = "REPOST TERSISA",
            color = TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "${formatNumberId(doneCount)} / ${formatNumberId(stats.totalScanned)} terhapus",
            color = TikTokCyan,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace
          )
        }

        hasCompletedScan -> {
          Text(
            text = "TOTAL REPOST",
            color = TikTokCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = formatNumberId(stats.remaining),
            color = TextPrimary,
            fontSize = 46.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = if (stats.remaining == 0) "Tab Repost sudah kosong" else "siap dihapus",
            color = TextSecondary,
            fontSize = 12.sp
          )
        }

        else -> {
          Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = "Siap Scan",
            tint = TikTokCyan,
            modifier = Modifier.size(44.dp)
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = "SIAP SCAN",
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
          )
          Text(
            text = "Hitung semua repost kamu",
            color = TextMuted,
            fontSize = 11.5.sp
          )
        }
      }
    }
  }
}
