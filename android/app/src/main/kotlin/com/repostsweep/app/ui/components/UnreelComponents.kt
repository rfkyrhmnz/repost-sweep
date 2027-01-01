package com.repostsweep.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.SweepSettings
import com.repostsweep.app.ui.theme.AuroraAmber
import com.repostsweep.app.ui.theme.AuroraAmberSoft
import com.repostsweep.app.ui.theme.AuroraBorder
import com.repostsweep.app.ui.theme.AuroraElevated
import com.repostsweep.app.ui.theme.AuroraMidnight
import com.repostsweep.app.ui.theme.AuroraMint
import com.repostsweep.app.ui.theme.AuroraMintSoft
import com.repostsweep.app.ui.theme.AuroraSurface
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.UnreelCobalt
import com.repostsweep.app.ui.theme.UnreelCobaltSoft
import com.repostsweep.app.ui.theme.UnreelCoral
import com.repostsweep.app.ui.theme.UnreelCoralSoft
import com.repostsweep.app.ui.theme.UnreelCyan
import com.repostsweep.app.ui.theme.UnreelCyanSoft
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatCountDisplay(count: Int): String =
  NumberFormat.getIntegerInstance(Locale.US).format(count.coerceAtLeast(0))

/**
 * Custom geometric Unreel monogram matching the adaptive launcher icon:
 * Cyan unwinding U-ribbon, Cobalt right arm, Coral rewind spark chevron, white play-cut core.
 */
@Composable
fun UnreelLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
  showBadgeBg: Boolean = true
) {
  Box(
    modifier = modifier
      .size(size)
      .then(
        if (showBadgeBg) {
          Modifier
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF142449), Color(0xFF0B1120))
              )
            )
            .border(1.dp, AuroraBorder, RoundedCornerShape(size * 0.28f))
        } else Modifier
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = w * 0.135f

      // Left Cyan unwinding U-curve
      val leftPath = Path().apply {
        moveTo(w * 0.24f, h * 0.22f)
        lineTo(w * 0.24f, h * 0.60f)
        cubicTo(
          w * 0.24f, h * 0.78f,
          w * 0.37f, h * 0.88f,
          w * 0.52f, h * 0.88f
        )
        cubicTo(
          w * 0.62f, h * 0.88f,
          w * 0.70f, h * 0.83f,
          w * 0.75f, h * 0.74f
        )
      }
      drawPath(
        path = leftPath,
        color = UnreelCyan,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )

      // Right Cobalt arm
      val rightPath = Path().apply {
        moveTo(w * 0.78f, h * 0.22f)
        lineTo(w * 0.78f, h * 0.55f)
        cubicTo(
          w * 0.78f, h * 0.67f,
          w * 0.71f, h * 0.75f,
          w * 0.62f, h * 0.77f
        )
      }
      drawPath(
        path = rightPath,
        color = UnreelCobalt,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )

      // Coral unwind spark chevron at top-right
      val sparkPath = Path().apply {
        moveTo(w * 0.62f, h * 0.30f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.90f, h * 0.35f)
      }
      drawPath(
        path = sparkPath,
        color = UnreelCoral,
        style = Stroke(width = stroke * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )

      // Crisp white play-cut core
      val playPath = Path().apply {
        moveTo(w * 0.44f, h * 0.40f)
        lineTo(w * 0.61f, h * 0.50f)
        lineTo(w * 0.44f, h * 0.60f)
        close()
      }
      drawPath(path = playPath, color = Color.White)
    }
  }
}

/**
 * Drifting Midnight Aurora ambient backdrop giving atmospheric depth without flat black clutter.
 */
@Composable
fun AuroraAmbientBackdrop(
  activeMode: Boolean,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "auroraBg")
  val drift by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (activeMode) 5200 else 8800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "auroraDrift"
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          UnreelCobalt.copy(alpha = if (activeMode) 0.24f else 0.15f),
          Color.Transparent
        ),
        center = Offset(w * (0.18f + 0.14f * drift), h * 0.10f),
        radius = w * 0.85f
      ),
      center = Offset(w * (0.18f + 0.14f * drift), h * 0.10f),
      radius = w * 0.85f
    )

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          (if (activeMode) UnreelCoral else UnreelCyan).copy(alpha = if (activeMode) 0.18f else 0.11f),
          Color.Transparent
        ),
        center = Offset(w * (0.86f - 0.14f * drift), h * 0.20f),
        radius = w * 0.72f
      ),
      center = Offset(w * (0.86f - 0.14f * drift), h * 0.20f),
      radius = w * 0.72f
    )
  }
}

/**
 * Original Orbital Telemetry Radar visual for Unreel's Ready & Scanning hero states.
 */
@Composable
fun UnreelOrbitalRadar(
  isScanning: Boolean,
  isConnected: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 148.dp
) {
  val inf = rememberInfiniteTransition(label = "orbitalRadar")
  val outerAngle by inf.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isScanning) 2600 else 11000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "outerOrbit"
  )
  val innerAngle by inf.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isScanning) 3800 else 15000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "innerOrbit"
  )
  val pulse by inf.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.06f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isScanning) 950 else 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "radarPulse"
  )

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(this.size.width / 2f, this.size.height / 2f)
      val maxR = this.size.minDimension / 2f

      // Soft aurora core halo
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            (if (isScanning) UnreelCyan else if (isConnected) UnreelCobalt else UnreelCoral).copy(alpha = 0.24f),
            Color.Transparent
          ),
          center = center,
          radius = maxR * pulse
        ),
        center = center,
        radius = maxR * pulse
      )

      // Static subtle guide tracks
      drawCircle(
        color = AuroraBorder.copy(alpha = 0.65f),
        radius = maxR * 0.90f,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
      )
      drawCircle(
        color = AuroraBorder.copy(alpha = 0.45f),
        radius = maxR * 0.67f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
      )

      // Outer sweeping Cyan-Cobalt arc
      rotate(degrees = outerAngle, pivot = center) {
        val r = maxR * 0.90f
        drawArc(
          brush = Brush.sweepGradient(
            listOf(Color.Transparent, UnreelCobalt, UnreelCyan)
          ),
          startAngle = 0f,
          sweepAngle = if (isScanning) 150f else 95f,
          useCenter = false,
          topLeft = Offset(center.x - r, center.y - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
      }

      // Inner counter-rotating Coral arc
      rotate(degrees = innerAngle, pivot = center) {
        val r = maxR * 0.67f
        drawArc(
          brush = Brush.sweepGradient(
            listOf(Color.Transparent, UnreelCoral.copy(alpha = 0.85f), UnreelCyan.copy(alpha = 0.5f))
          ),
          startAngle = 40f,
          sweepAngle = if (isScanning) 115f else 65f,
          useCenter = false,
          topLeft = Offset(center.x - r, center.y - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
      }

      // Orbiting telemetry node dot
      val rad = outerAngle * PI / 180.0
      val dotX = center.x + (maxR * 0.90f) * cos(rad).toFloat()
      val dotY = center.y + (maxR * 0.90f) * sin(rad).toFloat()
      drawCircle(
        color = UnreelCyan,
        radius = if (isScanning) 4.2.dp.toPx() else 3.dp.toPx(),
        center = Offset(dotX, dotY)
      )
    }

    UnreelLogoMark(
      size = size * 0.44f,
      showBadgeBg = true
    )
  }
}

/**
 * Rolling numeric counter with smooth vertical digit slide transition (e.g., 1,000 → 999 → 0).
 */
@Composable
fun RollingMetricNumber(
  value: Int,
  color: Color,
  fontSizeSp: Int = 54,
  modifier: Modifier = Modifier
) {
  AnimatedContent(
    targetState = value,
    modifier = modifier,
    transitionSpec = {
      val dir = if (targetState < initialState) 1 else -1
      (slideInVertically(animationSpec = tween(170)) { h -> (h * 0.35f * dir).roundToInt() } +
        fadeIn(tween(150))) togetherWith
        (slideOutVertically(animationSpec = tween(150)) { h -> (-h * 0.35f * dir).roundToInt() } +
          fadeOut(tween(120))) using SizeTransform(clip = false)
    },
    label = "rollingCounter"
  ) { target ->
    Text(
      text = formatCountDisplay(target),
      color = color,
      fontSize = fontSizeSp.sp,
      fontWeight = FontWeight.ExtraBold,
      fontFamily = FontFamily.Monospace,
      letterSpacing = (-1.8).sp
    )
  }
}

/**
 * Split Bento Telemetry Card for Live Delete All Progress (1,000 → 0).
 * Left: huge rolling countdown + live action step.
 * Right: animated radial sweep progress ring + ETA.
 * Bottom: 3-column mini metric strip (Terhapus / Gagal / Jeda Aman).
 */
@Composable
fun UnreelBentoCountdownCard(
  remaining: Int,
  total: Int,
  deleted: Int,
  failed: Int,
  activeDelayMs: Long,
  cooldownActive: Boolean,
  isPaused: Boolean,
  currentStep: String,
  settings: SweepSettings,
  modifier: Modifier = Modifier
) {
  val doneCount = (total - remaining).coerceAtLeast(0)
  val rawProgress = if (total > 0) (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
  val animatedProgress by animateFloatAsState(
    targetValue = rawProgress,
    animationSpec = tween(320, easing = FastOutSlowInEasing),
    label = "ringProgress"
  )
  val percent = (animatedProgress * 100f).roundToInt()
  val etaText = if (remaining > 0) {
    SweepLogic.formatDuration(SweepLogic.estimateRemainingSeconds(remaining, settings))
  } else "Selesai"

  val badgeColor = when {
    isPaused -> AuroraAmber
    cooldownActive -> UnreelCyan
    else -> UnreelCoral
  }
  val badgeSoft = when {
    isPaused -> AuroraAmberSoft
    cooldownActive -> UnreelCyanSoft
    else -> UnreelCoralSoft
  }
  val badgeText = when {
    isPaused -> "DIJEDA"
    cooldownActive -> "COOLDOWN AMAN"
    settings.dryRun -> "SIMULASI LIVE"
    else -> "MENGHAPUS LIVE"
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.linearGradient(
          listOf(AuroraSurface, Color(0xFF141E36))
        )
      )
      .border(1.dp, AuroraBorder, RoundedCornerShape(24.dp))
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Top telemetry status row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(badgeSoft)
          .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(badgeColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = badgeText,
          color = badgeColor,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          letterSpacing = 0.6.sp
        )
      }

      Text(
        text = "ETA ~$etaText",
        color = InkSecondary,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold
      )
    }

    // Main Split Bento Row: Countdown Left + Circular Ring Right
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        RollingMetricNumber(
          value = remaining,
          color = if (remaining == 0) AuroraMint else InkPrimary,
          fontSizeSp = 48
        )
        Text(
          text = "TERSISA DARI ${formatCountDisplay(total)} REPOST",
          color = InkSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = currentStep,
          color = UnreelCyan,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(Modifier.width(12.dp))

      // Circular Sweep Progress Gauge
      Box(
        modifier = Modifier.size(86.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokeW = 7.dp.toPx()
          val pad = strokeW / 2f
          val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
          drawArc(
            color = AuroraElevated,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
          )
          drawArc(
            brush = Brush.sweepGradient(listOf(UnreelCobalt, UnreelCyan, AuroraMint)),
            startAngle = -90f,
            sweepAngle = (animatedProgress * 360f).coerceAtLeast(4f),
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "$percent%",
            color = InkPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp
          )
          Text(
            text = "PROGRES",
            color = InkMuted,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    // Bottom 3-column mini metric strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MiniBentoMetric(
        label = "Terhapus",
        value = formatCountDisplay(deleted),
        accent = AuroraMint,
        modifier = Modifier.weight(1f)
      )
      MiniBentoMetric(
        label = "Gagal",
        value = formatCountDisplay(failed),
        accent = if (failed > 0) UnreelCoral else InkMuted,
        modifier = Modifier.weight(1f)
      )
      val delayLabel = when {
        activeDelayMs > 0L -> String.format(Locale.US, "%.1fd", activeDelayMs / 1000f)
        isPaused -> "Jeda"
        settings.maxDelaySec <= 0f -> "Instan 0d"
        else -> "Aktif"
      }
      MiniBentoMetric(
        label = if (cooldownActive) "Cooldown" else if (settings.maxDelaySec <= 0f) "Kecepatan" else "Jeda Aman",
        value = delayLabel,
        accent = UnreelCyan,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun MiniBentoMetric(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(AuroraMidnight.copy(alpha = 0.65f))
      .border(1.dp, AuroraBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = value,
      color = accent,
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 15.sp
    )
    Text(
      text = label,
      color = InkSecondary,
      fontSize = 10.5.sp
    )
  }
}

/**
 * Live diagnostic banner shown during Scanning OR whenever an error/timeout occurs,
 * ensuring the user ALWAYS sees exact progress and has 1-tap access to inspect TikTok live.
 */
@Composable
fun LiveScanStatusBanner(
  stepText: String,
  lastError: String?,
  isScanning: Boolean,
  canOpenBrowser: Boolean,
  onOpenBrowser: () -> Unit,
  onRetryScan: () -> Unit,
  modifier: Modifier = Modifier
) {
  val hasError = !lastError.isNullOrBlank() && !isScanning
  if (!isScanning && !hasError) return

  val bg = if (hasError) AuroraAmberSoft else UnreelCobaltSoft
  val stroke = if (hasError) AuroraAmber.copy(alpha = 0.55f) else UnreelCyan.copy(alpha = 0.45f)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(bg)
      .border(1.dp, stroke, RoundedCornerShape(18.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(verticalAlignment = Alignment.Top) {
      if (hasError) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint = AuroraAmber,
          modifier = Modifier.size(19.dp)
        )
      } else {
        val inf = rememberInfiniteTransition(label = "scanDot")
        val dotAlpha by inf.animateFloat(
          initialValue = 0.3f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
          label = "dotAlpha"
        )
        Box(
          modifier = Modifier
            .padding(top = 4.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(UnreelCyan.copy(alpha = dotAlpha))
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (hasError) "Perlu Perhatian" else "Status Scan Live",
          color = if (hasError) AuroraAmber else UnreelCyan,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = if (hasError) (lastError ?: stepText) else stepText,
          color = InkPrimary,
          fontSize = 12.5.sp,
          lineHeight = 18.sp
        )
      }
    }

    if (canOpenBrowser || hasError) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canOpenBrowser) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(AuroraSurface)
              .border(1.dp, AuroraBorder, CircleShape)
              .clickable(onClick = onOpenBrowser)
              .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Lihat Browser TikTok", color = InkPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        if (hasError) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(UnreelCobalt)
              .clickable(onClick = onRetryScan)
              .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("Scan Ulang", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

/**
 * High-contrast primary gradient action pill used for main CTAs.
 */
@Composable
fun AuroraGradientButton(
  text: String,
  colors: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(54.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(
        if (enabled) Brush.horizontalGradient(colors)
        else Brush.horizontalGradient(listOf(AuroraElevated, AuroraElevated))
      )
      .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 16.dp)
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(Modifier.width(8.dp))
      }
      Text(
        text = text,
        color = if (enabled) Color.White else InkMuted,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp
      )
    }
  }
}
