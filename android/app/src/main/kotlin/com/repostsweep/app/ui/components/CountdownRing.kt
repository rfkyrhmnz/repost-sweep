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
import com.repostsweep.app.ui.theme.AccentRose
import com.repostsweep.app.ui.theme.AccentSky
import com.repostsweep.app.ui.theme.AccentViolet
import com.repostsweep.app.ui.theme.BrandBlue
import com.repostsweep.app.ui.theme.BrandBlueLight
import com.repostsweep.app.ui.theme.DividerLight
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusGreen
import java.text.NumberFormat
import java.util.Locale

private val idNumberFormatter: NumberFormat =
  NumberFormat.getIntegerInstance(Locale.Builder().setLanguage("id").setRegion("ID").build())

fun formatNumberId(value: Int): String = idNumberFormatter.format(value)

/**
 * Bright, crisp animated circular progress & live countdown ring (1.000 -> 0)
 * tailored for the Royal-Blue Light Studio theme.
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
      if (stats.totalScanned > 0) (processed.toFloat() / stats.totalScanned.toFloat()).coerceIn(0f, 1f) else 0f
    }
    EngineMode.IDLE -> {
      if (stats.totalScanned > 0 && processed > 0) (processed.toFloat() / stats.totalScanned.toFloat()).coerceIn(0f, 1f) else 0f
    }
    EngineMode.SCANNING -> 0.28f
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
      animation = tween(durationMillis = 1400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "scanSpin"
  )
  val haloAlpha by infinite.animateFloat(
    initialValue = 0.08f,
    targetValue = 0.20f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "haloPulse"
  )

  Box(
    modifier = modifier.size(214.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 14.dp.toPx()
      val pad = strokePx / 2f + 10.dp.toPx()
      val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
      val topLeft = Offset(pad, pad)

      // Soft pastel radial halo when active
      if (mode == EngineMode.SCANNING || mode == EngineMode.DELETING || mode == EngineMode.COMPLETED) {
        val haloColor = when (mode) {
          EngineMode.SCANNING -> BrandBlue
          EngineMode.COMPLETED -> StatusGreen
          else -> AccentRose
        }
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(haloColor.copy(alpha = haloAlpha), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.52f
          )
        )
      }

      // Soft ice-gray circular track
      drawArc(
        color = DividerLight,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
      )

      when (mode) {
        EngineMode.SCANNING -> {
          drawArc(
            brush = Brush.sweepGradient(listOf(BrandBlue, AccentSky, BrandBlueLight, BrandBlue)),
            startAngle = scanSweepStart,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
          )
        }

        EngineMode.COMPLETED -> {
          drawArc(
            brush = Brush.sweepGradient(listOf(StatusGreen, AccentSky, StatusGreen)),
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
            sweepAngle = (animatedProgress * 360f).coerceAtLeast(10f),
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
              Brush.sweepGradient(listOf(BrandBlue, AccentViolet, AccentRose, BrandBlue))
            } else {
              Brush.sweepGradient(listOf(BrandBlue, AccentSky, BrandBlueLight, BrandBlue))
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
          Spacer(Modifier.height(2.dp))
          Text(
            text = "0",
            color = StatusGreen,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = "SEMUA BERSIH!",
            color = InkPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          )
        }

        mode == EngineMode.SCANNING -> {
          Text(
            text = "MEMINDAI",
            color = BrandBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatNumberId(stats.totalScanned),
            color = InkPrimary,
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = "repost terdeteksi",
            color = InkSecondary,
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
            color = if (mode == EngineMode.DELETING) AccentRose else StatusAmber,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
          )
          Spacer(Modifier.height(2.dp))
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
              color = InkPrimary,
              fontSize = 44.sp,
              fontWeight = FontWeight.ExtraBold,
              fontFamily = FontFamily.Monospace
            )
          }
          Text(
            text = "REPOST TERSISA",
            color = InkSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = "${formatNumberId(doneCount)} / ${formatNumberId(stats.totalScanned)} selesai",
            color = BrandBlue,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
          )
        }

        hasCompletedScan -> {
          Text(
            text = "TOTAL REPOST",
            color = BrandBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatNumberId(stats.remaining),
            color = InkPrimary,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            text = if (stats.remaining == 0) "Tab Repost sudah kosong" else "siap dihapus semua",
            color = InkSecondary,
            fontSize = 12.sp
          )
        }

        else -> {
          Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = "Siap Scan",
            tint = BrandBlue,
            modifier = Modifier.size(44.dp)
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "SIAP SCAN",
            color = InkPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp
          )
          Text(
            text = "Hitung total repost kamu",
            color = InkMuted,
            fontSize = 11.5.sp
          )
        }
      }
    }
  }
}
