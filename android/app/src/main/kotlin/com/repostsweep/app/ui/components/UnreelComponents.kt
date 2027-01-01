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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.SweepSettings
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCard
import com.repostsweep.app.ui.theme.GlassCardSolid
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.GlassVioletRim
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.InkSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.RoseDanger
import com.repostsweep.app.ui.theme.RoseDangerSoft
import com.repostsweep.app.ui.theme.VioletDeep
import com.repostsweep.app.ui.theme.VioletMeshMid
import com.repostsweep.app.ui.theme.VioletMeshTop
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.VioletSoft
import com.repostsweep.app.ui.theme.WarmAmber
import com.repostsweep.app.ui.theme.WarmAmberSoft
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatCountDisplay(count: Int): String =
  NumberFormat.getIntegerInstance(Locale.US).format(count.coerceAtLeast(0))

/**
 * Custom Unreel monogram matching the Obsidian-Purple adaptive launcher icon.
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
            .clip(RoundedCornerShape(size * 0.30f))
            .background(
              Brush.linearGradient(listOf(Color(0xFF2B1259), Color(0xFF0A0812)))
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(size * 0.30f))
        } else Modifier
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = w * 0.135f

      val leftPath = Path().apply {
        moveTo(w * 0.24f, h * 0.22f)
        lineTo(w * 0.24f, h * 0.60f)
        cubicTo(w * 0.24f, h * 0.78f, w * 0.37f, h * 0.88f, w * 0.52f, h * 0.88f)
        cubicTo(w * 0.62f, h * 0.88f, w * 0.70f, h * 0.83f, w * 0.75f, h * 0.74f)
      }
      drawPath(
        path = leftPath,
        color = OrchidGlow,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )

      val rightPath = Path().apply {
        moveTo(w * 0.78f, h * 0.22f)
        lineTo(w * 0.78f, h * 0.55f)
        cubicTo(w * 0.78f, h * 0.67f, w * 0.71f, h * 0.75f, w * 0.62f, h * 0.77f)
      }
      drawPath(
        path = rightPath,
        color = VioletPrimary,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )

      val sparkPath = Path().apply {
        moveTo(w * 0.62f, h * 0.30f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.90f, h * 0.35f)
      }
      drawPath(
        path = sparkPath,
        color = MagentaSpark,
        style = Stroke(width = stroke * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )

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
 * 60fps Luminous Royal-Purple to Obsidian Pitch-Black Mesh Gradient + Flowing Motion-Graphics Ribbons.
 * Directly inspired by modern atmospheric luxury mobile interfaces, in Unreel's Purple & Black signature.
 */
@Composable
fun VioletMotionBackdrop(
  activeMode: Boolean,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "violetMotionBg")
  val wavePhase by inf.animateFloat(
    initialValue = 0f,
    targetValue = (2.0 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (activeMode) 4200 else 8600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "wavePhase"
  )
  val drift by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (activeMode) 4500 else 7800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "meshDrift"
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    // 1. Pure Obsidian Base
    drawRect(color = ObsidianBlack)

    // 2. Velvety Saturated Upper Mesh Gradient (fades effortlessly into Pitch Black at ~55% height)
    drawRect(
      brush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.0f to VioletMeshTop.copy(alpha = if (activeMode) 0.92f else 0.80f),
          0.22f to VioletMeshMid.copy(alpha = if (activeMode) 0.68f else 0.56f),
          0.46f to Color(0xFF190A33).copy(alpha = 0.42f),
          0.66f to ObsidianBlack,
          1.0f to ObsidianBlack
        )
      )
    )

    // 3. Breathing Morphing Plasma Blooms (Motion Graphics depth)
    val bloom1Center = Offset(w * (0.22f + 0.24f * drift), h * (0.06f + 0.04f * drift))
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(OrchidGlow.copy(alpha = if (activeMode) 0.42f else 0.28f), Color.Transparent),
        center = bloom1Center,
        radius = w * 0.82f
      ),
      center = bloom1Center,
      radius = w * 0.82f
    )

    val bloom2Center = Offset(w * (0.86f - 0.22f * drift), h * (0.19f - 0.04f * drift))
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(MagentaSpark.copy(alpha = if (activeMode) 0.30f else 0.18f), Color.Transparent),
        center = bloom2Center,
        radius = w * 0.70f
      ),
      center = bloom2Center,
      radius = w * 0.70f
    )

    // 4. Dual Flowing Motion-Graphics Sine Light Ribbons gliding across the upper atmosphere
    val ribbon1 = Path()
    val ribbon2 = Path()
    val steps = 28
    for (i in 0..steps) {
      val t = i.toFloat() / steps.toFloat()
      val x = w * t
      val y1 = h * 0.25f + sin(t * 2.4f * PI.toFloat() + wavePhase) * 26.dp.toPx()
      val y2 = h * 0.31f + cos(t * 2.0f * PI.toFloat() - wavePhase * 0.85f) * 22.dp.toPx()
      if (i == 0) {
        ribbon1.moveTo(x, y1)
        ribbon2.moveTo(x, y2)
      } else {
        ribbon1.lineTo(x, y1)
        ribbon2.lineTo(x, y2)
      }
    }

    drawPath(
      path = ribbon1,
      brush = Brush.horizontalGradient(
        listOf(Color.Transparent, OrchidGlow.copy(alpha = 0.28f), MagentaSpark.copy(alpha = 0.22f), Color.Transparent)
      ),
      style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
      path = ribbon2,
      brush = Brush.horizontalGradient(
        listOf(Color.Transparent, VioletPrimary.copy(alpha = 0.24f), OrchidGlow.copy(alpha = 0.18f), Color.Transparent)
      ),
      style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    )

    // 5. Delicate Floating Bokeh Micro-Particles
    val seeds = listOf(
      Triple(0.14f, 0.14f, 2.2f),
      Triple(0.76f, 0.10f, 2.8f),
      Triple(0.58f, 0.22f, 1.8f),
      Triple(0.88f, 0.29f, 2.4f),
      Triple(0.28f, 0.34f, 1.6f),
      Triple(0.42f, 0.09f, 2.0f)
    )
    seeds.forEachIndexed { idx, (fx, fy, radDp) ->
      val floatY = sin(wavePhase + idx * 1.15f) * 10.dp.toPx()
      val alpha = (0.22f + 0.22f * ((sin(wavePhase * 1.3f + idx) + 1f) / 2f))
      drawCircle(
        color = if (idx % 2 == 0) OrchidGlow.copy(alpha = alpha) else Color.White.copy(alpha = alpha * 0.8f),
        radius = radDp.dp.toPx(),
        center = Offset(w * fx, h * fy + floatY)
      )
    }
  }
}

/**
 * Glowing 3D-lit Rotating Purple-Orchid Plasma Orb (signature motion-graphics core emblem).
 */
@Composable
fun MotionPlasmaOrb(
  active: Boolean,
  size: Dp = 32.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "plasmaOrb")
  val spin by inf.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (active) 1600 else 5600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "orbSpin"
  )
  val pulse by inf.animateFloat(
    initialValue = 0.90f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (active) 700 else 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "orbPulse"
  )

  Canvas(modifier = modifier.size(size)) {
    val c = Offset(this.size.width / 2f, this.size.height / 2f)
    val r = (this.size.minDimension / 2f) * 0.84f

    // Outer radiant purple halo
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(OrchidGlow.copy(alpha = if (active) 0.58f else 0.35f), Color.Transparent),
        center = c,
        radius = (this.size.minDimension / 2f) * pulse
      ),
      center = c,
      radius = (this.size.minDimension / 2f) * pulse
    )

    // Rotating luminous liquid-violet sphere
    rotate(degrees = spin, pivot = c) {
      drawCircle(
        brush = Brush.sweepGradient(
          colors = listOf(VioletDeep, OrchidGlow, Color.White, MagentaSpark, VioletPrimary, VioletDeep),
          center = c
        ),
        radius = r,
        center = c
      )
    }

    // Crisp specular glass highlight top-left
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
        center = Offset(c.x - r * 0.32f, c.y - r * 0.32f),
        radius = r * 0.65f
      ),
      radius = r * 0.55f,
      center = Offset(c.x - r * 0.25f, c.y - r * 0.25f)
    )
  }
}

/**
 * 60fps Animated Kinetic Motion-Graphics Bar Spectrum / Equalizer.
 * Pulses rhythmically during Scanning & Live Deleting for unmistakable kinetic motion energy.
 */
@Composable
fun KineticMotionWaveform(
  active: Boolean,
  barCount: Int = 26,
  height: Dp = 36.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "kineticWave")
  val phase by inf.animateFloat(
    initialValue = 0f,
    targetValue = (2.0 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (active) 1150 else 3600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "waveBarPhase"
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
  ) {
    val w = size.width
    val h = size.height
    val gap = w / (barCount * 2f - 1f)
    val barW = (gap * 0.92f).coerceIn(2.dp.toPx(), 5.dp.toPx())
    val stepX = w / barCount

    for (i in 0 until barCount) {
      val normPos = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val envelope = sin(normPos * PI.toFloat()) // tapered edges like studio audio spectrum
      val harmonic = (sin(phase + i * 0.52f) * 0.55f + cos(phase * 1.4f - i * 0.34f) * 0.45f)
      val amp = if (active) {
        (0.18f + 0.82f * ((harmonic + 1f) / 2f) * (0.35f + 0.65f * envelope)).coerceIn(0.16f, 1f)
      } else {
        (0.14f + 0.28f * ((harmonic + 1f) / 2f) * envelope).coerceIn(0.12f, 0.45f)
      }
      val barH = h * amp
      val x = i * stepX + (stepX - barW) / 2f
      val y = (h - barH) / 2f

      val barColor = when {
        normPos < 0.35f -> VioletPrimary
        normPos < 0.72f -> OrchidGlow
        else -> MagentaSpark
      }

      drawRoundRect(
        color = barColor.copy(alpha = if (active) 0.92f else 0.45f),
        topLeft = Offset(x, y),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
      )
    }
  }
}

/**
 * Translucent Dark-Glass 2x2 Action Card (honoring the sleek frosted glass grid from the reference).
 */
@Composable
fun GlassFeatureTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = tween(110),
    label = "tileScale"
  )

  Column(
    modifier = modifier
      .scale(scale)
      .height(126.dp)
      .clip(RoundedCornerShape(22.dp))
      .background(
        Brush.verticalGradient(
          listOf(Color(0xD9171426), GlassCard)
        )
      )
      .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
      .clickable(interactionSource = interaction, indication = null, onClick = onClick)
      .padding(16.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(accentColor.copy(alpha = 0.16f))
        .border(1.dp, accentColor.copy(alpha = 0.38f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accentColor,
        modifier = Modifier.size(19.dp)
      )
    }

    Column {
      Text(
        text = title,
        color = InkPure,
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = InkSoft,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Rolling numeric counter with smooth vertical digit slide transition (1,000 → 999 → 0).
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
      (slideInVertically(animationSpec = tween(160)) { h -> (h * 0.35f * dir).roundToInt() } +
        fadeIn(tween(140))) togetherWith
        (slideOutVertically(animationSpec = tween(140)) { h -> (-h * 0.35f * dir).roundToInt() } +
          fadeOut(tween(110))) using SizeTransform(clip = false)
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
 * Kinetic Glass Telemetry Card during Live Deletion (1,000 → 0):
 * Rolling countdown + Neon-Violet radial progress ring + 60fps Motion Waveform + Terhapus/Gagal/Total chips.
 */
@Composable
fun MotionCountdownDeck(
  remaining: Int,
  total: Int,
  deleted: Int,
  failed: Int,
  isPaused: Boolean,
  currentStep: String,
  settings: SweepSettings,
  modifier: Modifier = Modifier
) {
  val doneCount = (total - remaining).coerceAtLeast(0)
  val rawProgress = if (total > 0) (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
  val animatedProgress by animateFloatAsState(
    targetValue = rawProgress,
    animationSpec = tween(300, easing = FastOutSlowInEasing),
    label = "ringProgress"
  )
  val percent = (animatedProgress * 100f).roundToInt()
  val etaText = if (remaining > 0) {
    SweepLogic.formatDuration(SweepLogic.estimateRemainingSeconds(remaining, settings))
  } else "Selesai"

  val badgeColor = if (isPaused) WarmAmber else MagentaSpark
  val badgeSoft = if (isPaused) WarmAmberSoft else VioletSoft
  val badgeText = if (isPaused) "DIJEDA" else "MENGHAPUS OTOMATIS"

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(Color(0xE018122E), GlassCard)))
      .border(1.dp, GlassVioletRim, RoundedCornerShape(26.dp))
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(badgeSoft)
          .border(1.dp, badgeColor.copy(alpha = 0.45f), CircleShape)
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
        color = InkSoft,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold
      )
    }

    // Main Split Countdown + Circular Neon Ring
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        RollingMetricNumber(
          value = remaining,
          color = if (remaining == 0) NeonMint else InkPure,
          fontSizeSp = 50
        )
        Text(
          text = "TERSISA DARI ${formatCountDisplay(total)} REPOST",
          color = InkSoft,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp
        )
        Spacer(Modifier.height(5.dp))
        Text(
          text = currentStep,
          color = OrchidGlow,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(Modifier.width(12.dp))

      Box(
        modifier = Modifier.size(86.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokeW = 7.dp.toPx()
          val pad = strokeW / 2f
          val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
          drawArc(
            color = GlassElevated,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
          )
          drawArc(
            brush = Brush.sweepGradient(listOf(VioletDeep, VioletPrimary, OrchidGlow, MagentaSpark)),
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
            color = InkPure,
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

    // Live 60fps Motion Waveform inside Deck
    KineticMotionWaveform(active = !isPaused && remaining > 0, height = 28.dp)

    // Clean 3-Metric Glass Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MiniGlassStat("Terhapus", formatCountDisplay(deleted), NeonMint, Modifier.weight(1f))
      MiniGlassStat("Gagal", formatCountDisplay(failed), if (failed > 0) RoseDanger else InkMuted, Modifier.weight(1f))
      MiniGlassStat("Total", formatCountDisplay(total), OrchidGlow, Modifier.weight(1f))
    }
  }
}

@Composable
private fun MiniGlassStat(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(ObsidianBlack.copy(alpha = 0.55f))
      .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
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
    Text(text = label, color = InkSoft, fontSize = 10.5.sp)
  }
}

/**
 * Live diagnostic banner shown during Scanning OR whenever an error/timeout occurs.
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
  val errorText = lastError?.takeIf { it.isNotBlank() }
  val hasError = errorText != null && !isScanning
  if (!isScanning && !hasError) return

  val bg = if (hasError) WarmAmberSoft else VioletSoft
  val stroke = if (hasError) WarmAmber.copy(alpha = 0.55f) else OrchidGlow.copy(alpha = 0.45f)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(bg)
      .border(1.dp, stroke, RoundedCornerShape(20.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(verticalAlignment = Alignment.Top) {
      if (hasError) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(19.dp))
      } else {
        MotionPlasmaOrb(active = true, size = 18.dp, modifier = Modifier.padding(top = 2.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (hasError) "Perlu Perhatian" else "Status Scan Live",
          color = if (hasError) WarmAmber else OrchidGlow,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = if (hasError) errorText else stepText,
          color = InkPure,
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
              .background(GlassCardSolid)
              .border(1.dp, GlassBorder, CircleShape)
              .clickable(onClick = onOpenBrowser)
              .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Lihat Browser TikTok", color = InkPure, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        if (hasError) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(VioletPrimary)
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
 * Luminous Purple-Magenta primary action button with tactile press feedback.
 */
@Composable
fun VioletMotionButton(
  text: String,
  colors: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(100), label = "btnScale")

  Box(
    modifier = modifier
      .scale(scale)
      .fillMaxWidth()
      .height(55.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(
        if (enabled) Brush.horizontalGradient(colors)
        else Brush.horizontalGradient(listOf(GlassElevated, GlassElevated))
      )
      .border(1.dp, if (enabled) Color(0x44FFFFFF) else GlassBorder, RoundedCornerShape(18.dp))
      .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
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
