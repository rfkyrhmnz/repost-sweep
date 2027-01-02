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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCardSolid
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.GlassTopSpecular
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.LavenderSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.PlusJakartaSans
import com.repostsweep.app.ui.theme.VioletBright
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
 * Unreel signature dissolving U-arrow logo matching the adaptive launcher icon:
 * Bold white U-hook with upward triangular arrow + 2 dissolving lavender rounded squares.
 */
@Composable
fun UnreelLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 30.dp,
  showBadgeBg: Boolean = false
) {
  Box(
    modifier = modifier
      .size(size)
      .then(
        if (showBadgeBg) {
          val shape = RoundedCornerShape(size * 0.28f)
          Modifier
            .shadow(
              elevation = 10.dp,
              shape = shape,
              ambientColor = VioletPrimary.copy(alpha = 0.55f),
              spotColor = VioletPrimary.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(
              Brush.linearGradient(listOf(VioletBright, VioletDeep, Color(0xFF1F0B42)))
            )
            .border(
              width = 1.dp,
              brush = Brush.verticalGradient(listOf(Color(0x4DFFFFFF), Color(0x12FFFFFF))),
              shape = shape
            )
        } else Modifier
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(if (showBadgeBg) size * 0.15f else size * 0.04f)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = w * 0.145f

      val uPath = Path().apply {
        moveTo(w * 0.28f, h * 0.38f)
        lineTo(w * 0.28f, h * 0.64f)
        cubicTo(w * 0.28f, h * 0.80f, w * 0.40f, h * 0.90f, w * 0.54f, h * 0.90f)
        cubicTo(w * 0.68f, h * 0.90f, w * 0.79f, h * 0.80f, w * 0.79f, h * 0.64f)
        lineTo(w * 0.79f, h * 0.58f)
      }
      drawPath(
        path = uPath,
        color = Color.White,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )

      val arrow = Path().apply {
        moveTo(w * 0.28f, h * 0.10f)
        lineTo(w * 0.48f, h * 0.42f)
        lineTo(w * 0.08f, h * 0.42f)
        close()
      }
      drawPath(path = arrow, color = Color.White)

      val sq1Size = w * 0.165f
      drawRoundRect(
        color = LavenderSoft,
        topLeft = Offset(w * 0.79f - sq1Size / 2f, h * 0.34f),
        size = Size(sq1Size, sq1Size),
        cornerRadius = CornerRadius(sq1Size * 0.26f, sq1Size * 0.26f)
      )

      val sq2Size = w * 0.135f
      drawRoundRect(
        color = OrchidGlow,
        topLeft = Offset(w * 0.79f - sq2Size / 2f, h * 0.16f),
        size = Size(sq2Size, sq2Size),
        cornerRadius = CornerRadius(sq2Size * 0.28f, sq2Size * 0.28f)
      )
    }
  }
}

/**
 * Velvety Obsidian-Black atmospheric backdrop with smoothly breathing Royal-Purple nebula depth.
 */
@Composable
fun VioletMotionBackdrop(
  activeMode: Boolean,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "unreelBackdrop")
  val drift by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (activeMode) 4200 else 8600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "backdropDrift"
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    drawRect(color = ObsidianBlack)

    // Primary upper-right luminous royal-violet bloom
    val topCenter = Offset(w * (0.68f - 0.12f * drift), h * (0.12f + 0.03f * drift))
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          VioletMeshTop.copy(alpha = if (activeMode) 0.54f else 0.40f),
          VioletMeshMid.copy(alpha = if (activeMode) 0.26f else 0.18f),
          Color.Transparent
        ),
        center = topCenter,
        radius = w * 0.96f
      ),
      center = topCenter,
      radius = w * 0.96f
    )

    // Secondary soft orchid accent at mid-left for depth
    val midLeft = Offset(w * (0.12f + 0.06f * drift), h * 0.42f)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          OrchidGlow.copy(alpha = if (activeMode) 0.14f else 0.08f),
          Color.Transparent
        ),
        center = midLeft,
        radius = w * 0.62f
      ),
      center = midLeft,
      radius = w * 0.62f
    )

    // Subtle deep violet floor aura behind floating bottom dock
    val bottomGlow = Offset(w * (0.50f + 0.08f * (drift - 0.5f)), h * 0.94f)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(VioletDeep.copy(alpha = 0.22f), Color.Transparent),
        center = bottomGlow,
        radius = w * 0.78f
      ),
      center = bottomGlow,
      radius = w * 0.78f
    )
  }
}

/**
 * Flagship 3D Glossy Royal-Purple Sphere inside 3 Concentric Orbital Rings with specular highlight,
 * lower bounce reflection, orbiting luminous spark when active, and crisp tabular counter.
 */
@Composable
fun Unreel3DHeroOrb(
  displayNumber: Int?,
  caption: String,
  isAnimating: Boolean,
  progressFraction: Float? = null,
  isCompletedClean: Boolean = false,
  size: Dp = 212.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "hero3dOrb")
  val ringPulse by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isAnimating) 1500 else 3800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "orbRingPulse"
  )
  val sweepAngleRot by inf.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isAnimating) 1800 else 6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "orbSweep"
  )
  val animatedProgress by animateFloatAsState(
    targetValue = (progressFraction ?: 0f).coerceIn(0f, 1f),
    animationSpec = tween(220, easing = FastOutSlowInEasing),
    label = "orbProg"
  )

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(this.size.width / 2f, this.size.height / 2f)
      val maxR = this.size.minDimension / 2f
      val orbR = maxR * 0.59f

      // 3 Delicate Concentric Orbital Rings (quiet & refined)
      val r1 = maxR * (0.73f + 0.018f * ringPulse)
      val r2 = maxR * (0.86f + 0.018f * ringPulse)
      val r3 = maxR * 0.985f

      val ringTint = if (isCompletedClean) NeonMint else LavenderSoft
      drawCircle(
        color = ringTint.copy(alpha = if (isAnimating) 0.19f else 0.13f),
        radius = r1,
        center = c,
        style = Stroke(width = 0.9.dp.toPx())
      )
      drawCircle(
        color = ringTint.copy(alpha = if (isAnimating) 0.11f else 0.075f),
        radius = r2,
        center = c,
        style = Stroke(width = 0.9.dp.toPx())
      )
      drawCircle(
        color = ringTint.copy(alpha = 0.045f),
        radius = r3,
        center = c,
        style = Stroke(width = 0.9.dp.toPx())
      )

      // Soft ambient drop-bloom behind the 3D sphere
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            (if (isCompletedClean) NeonMint else VioletPrimary).copy(alpha = if (isAnimating) 0.44f else 0.36f),
            (if (isCompletedClean) Color(0xFF059669) else VioletDeep).copy(alpha = 0.14f),
            Color.Transparent
          ),
          center = c,
          radius = orbR * 1.54f
        ),
        center = c,
        radius = orbR * 1.54f
      )

      // 3D-Shaded Glossy Sphere Core
      val sphereLightCenter = Offset(c.x - orbR * 0.28f, c.y - orbR * 0.30f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = if (isCompletedClean) {
            listOf(Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF065F46), Color(0xFF042F2E))
          } else {
            listOf(Color(0xFFD09BFF), Color(0xFF8B5CF6), Color(0xFF4C1D95), Color(0xFF160833))
          },
          center = sphereLightCenter,
          radius = orbR * 1.48f
        ),
        radius = orbR,
        center = c
      )

      // Top-left soft glossy specular highlight
      val specCenter = Offset(c.x - orbR * 0.24f, c.y - orbR * 0.34f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
          center = specCenter,
          radius = orbR * 0.58f
        ),
        radius = orbR * 0.58f,
        center = specCenter
      )

      // Subtle bottom-right bounce rim light
      val bounceCenter = Offset(c.x + orbR * 0.30f, c.y + orbR * 0.36f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            (if (isCompletedClean) NeonMint else MagentaSpark).copy(alpha = 0.22f),
            Color.Transparent
          ),
          center = bounceCenter,
          radius = orbR * 0.62f
        ),
        radius = orbR * 0.62f,
        center = bounceCenter
      )

      // Crisp glass inner specular rim around sphere
      drawCircle(
        brush = Brush.verticalGradient(
          colors = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
        ),
        radius = orbR,
        center = c,
        style = Stroke(width = 1.25.dp.toPx())
      )

      // Active Progress Arc (Deleting) OR Whisper-Thin Specular Sweep (Scanning)
      val arcR = orbR + 7.dp.toPx()
      if (progressFraction != null) {
        drawArc(
          color = Color.White.copy(alpha = 0.09f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          brush = Brush.sweepGradient(listOf(VioletPrimary, OrchidGlow, LavenderSoft, NeonMint)),
          startAngle = -90f,
          sweepAngle = (animatedProgress * 360f).coerceAtLeast(8f),
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
      } else if (isAnimating) {
        drawArc(
          color = Color.White.copy(alpha = 0.07f),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          brush = Brush.sweepGradient(
            0.0f to Color.Transparent,
            0.55f to OrchidGlow.copy(alpha = 0.35f),
            0.85f to LavenderSoft.copy(alpha = 0.85f),
            1.0f to Color.White
          ),
          startAngle = sweepAngleRot,
          sweepAngle = 92f,
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
      }
    }

    // Center Metric & Caption inside the 3D Sphere
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 24.dp)
    ) {
      if (displayNumber == null) {
        Text(
          text = "—",
          color = Color.White,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 38.sp
        )
      } else {
        RollingMetricNumber(
          value = displayNumber,
          color = Color.White,
          fontSizeSp = if (displayNumber >= 1000) 32 else 40
        )
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = caption,
        color = Color.White.copy(alpha = 0.86f),
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Compact 3D Purple Orb Avatar / Fallback Thumbnail.
 */
@Composable
fun Mini3DPurpleOrb(
  size: Dp = 44.dp,
  label: String? = null,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(this.size.width / 2f, this.size.height / 2f)
      val r = this.size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(LavenderSoft, VioletPrimary, Color(0xFF281054)),
          center = Offset(c.x - r * 0.28f, c.y - r * 0.28f),
          radius = r * 1.48f
        ),
        radius = r,
        center = c
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.20f),
        radius = r,
        center = c,
        style = Stroke(width = 1.dp.toPx())
      )
    }
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        color = Color.White,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (size.value * 0.30f).sp
      )
    }
  }
}

/**
 * Ultra-refined liquid-light shimmer hairline (Apple / Linear minimalism).
 * Pass `progress = null` for calm indeterminate scanning shimmer, or `0f..1f` for determinate progress.
 */
@Composable
fun MinimalShimmerBar(
  progress: Float? = null,
  active: Boolean = true,
  height: Dp = 3.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "minimalShimmer")
  val travel by inf.animateFloat(
    initialValue = -0.35f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "shimmerTravel"
  )
  val animatedProgress by animateFloatAsState(
    targetValue = (progress ?: 0f).coerceIn(0f, 1f),
    animationSpec = tween(220, easing = FastOutSlowInEasing),
    label = "barProgress"
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(CircleShape)
  ) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(h / 2f, h / 2f)

    // Quiet dark-glass hairline track
    drawRoundRect(
      color = Color.White.copy(alpha = 0.08f),
      size = Size(w, h),
      cornerRadius = r
    )

    if (progress != null) {
      val fillW = (w * animatedProgress).coerceAtLeast(if (animatedProgress > 0f) h else 0f)
      if (fillW > 0f) {
        drawRoundRect(
          brush = Brush.horizontalGradient(listOf(VioletPrimary, OrchidGlow, NeonMint)),
          size = Size(fillW, h),
          cornerRadius = r
        )
      }
    } else if (active) {
      val segW = w * 0.36f
      val startX = w * travel - segW / 2f
      drawRoundRect(
        brush = Brush.horizontalGradient(
          colors = listOf(Color.Transparent, VioletPrimary.copy(alpha = 0.7f), LavenderSoft, VioletPrimary.copy(alpha = 0.7f), Color.Transparent),
          startX = startX,
          endX = startX + segW
        ),
        topLeft = Offset(startX, 0f),
        size = Size(segW, h),
        cornerRadius = r
      )
    }
  }
}

/**
 * 60fps Animated Kinetic Motion-Graphics Bar Spectrum / Equalizer.
 */
@Composable
fun KineticMotionWaveform(
  active: Boolean,
  barCount: Int = 26,
  height: Dp = 26.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "kineticWave")
  val phase by inf.animateFloat(
    initialValue = 0f,
    targetValue = (2.0 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (active) 900 else 3400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "waveBarPhase"
  )

  Canvas(modifier = modifier.fillMaxWidth().height(height)) {
    val w = size.width
    val h = size.height
    val barW = (w / (barCount * 2.15f)).coerceIn(2.dp.toPx(), 4.dp.toPx())
    val stepX = w / barCount

    for (i in 0 until barCount) {
      val normPos = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val env = sin(normPos * PI.toFloat())
      val harm = sin(phase + i * 0.55f) * 0.55f + cos(phase * 1.3f - i * 0.35f) * 0.45f
      val amp = if (active) {
        (0.18f + 0.82f * ((harm + 1f) / 2f) * (0.35f + 0.65f * env)).coerceIn(0.16f, 1f)
      } else {
        (0.14f + 0.22f * ((harm + 1f) / 2f) * env).coerceIn(0.12f, 0.36f)
      }
      val barH = h * amp
      val x = i * stepX + (stepX - barW) / 2f
      val y = (h - barH) / 2f
      val color = if (normPos < 0.45f) VioletPrimary else if (normPos < 0.78f) OrchidGlow else MagentaSpark
      drawRoundRect(
        color = color.copy(alpha = if (active) 0.92f else 0.40f),
        topLeft = Offset(x, y),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
      )
    }
  }
}

/**
 * Rolling numeric counter with tabular numerals (`tnum`) so fast countdowns never jitter horizontally.
 */
@Composable
fun RollingMetricNumber(
  value: Int,
  color: Color,
  fontSizeSp: Int = 36,
  modifier: Modifier = Modifier
) {
  AnimatedContent(
    targetState = value,
    modifier = modifier,
    transitionSpec = {
      val dir = if (targetState < initialState) 1 else -1
      (slideInVertically(animationSpec = tween(130)) { h -> (h * 0.32f * dir).roundToInt() } +
        fadeIn(tween(110))) togetherWith
        (slideOutVertically(animationSpec = tween(110)) { h -> (-h * 0.32f * dir).roundToInt() } +
          fadeOut(tween(90))) using SizeTransform(clip = false)
    },
    label = "rollingCounter"
  ) { target ->
    Text(
      text = formatCountDisplay(target),
      color = color,
      style = TextStyle(
        fontSize = fontSizeSp.sp,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
      )
    )
  }
}

/**
 * Refined Live Status / Diagnostic Banner shown during Scanning or on Error.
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
  val stroke = if (hasError) WarmAmber.copy(alpha = 0.50f) else OrchidGlow.copy(alpha = 0.42f)
  val shape = RoundedCornerShape(18.dp)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(bg)
      .border(1.dp, stroke, shape)
      .padding(horizontal = 15.dp, vertical = 13.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(verticalAlignment = Alignment.Top) {
      if (hasError) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
      } else {
        Mini3DPurpleOrb(size = 16.dp, modifier = Modifier.padding(top = 2.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (hasError) "Perlu perhatian" else "Memindai akun TikTok",
          color = if (hasError) WarmAmber else OrchidGlow,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = if (hasError) errorText else stepText,
          color = InkPure,
          fontFamily = PlusJakartaSans,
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
            Text(
              text = "Buka Browser",
              color = InkPure,
              fontFamily = PlusJakartaSans,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
        if (hasError) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(Brush.horizontalGradient(listOf(VioletDeep, VioletBright)))
              .clickable(onClick = onRetryScan)
              .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
              text = "Pindai ulang",
              color = Color.White,
              fontFamily = PlusJakartaSans,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}

/**
 * Luminous Royal-Violet Primary Pill CTA with ambient glow shadow, specular top rim, and press micro-scale.
 */
@Composable
fun VioletPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  height: Dp = 54.dp,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(90), label = "pillScale")

  Box(
    modifier = modifier
      .scale(scale)
      .fillMaxWidth()
      .height(height)
      .then(
        if (enabled) {
          Modifier.shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = VioletPrimary.copy(alpha = 0.50f),
            spotColor = VioletBright.copy(alpha = 0.55f)
          )
        } else Modifier
      )
      .clip(CircleShape)
      .background(
        if (enabled) Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF9333EA), Color(0xFF7E22CE)))
        else Brush.horizontalGradient(listOf(GlassElevated, GlassElevated))
      )
      .border(
        width = 1.dp,
        brush = if (enabled) {
          Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color(0x14FFFFFF)))
        } else {
          Brush.verticalGradient(listOf(GlassBorder, GlassBorder))
        },
        shape = CircleShape
      )
      .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 20.dp)
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(Modifier.width(8.dp))
      }
      Text(
        text = text,
        color = if (enabled) Color.White else InkMuted,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
        letterSpacing = (-0.1).sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Refined Dark Obsidian Glass Outlined Pill Button with subtle specular edge and tactile press feedback.
 */
@Composable
fun DarkGlassPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  textColor: Color = InkPure,
  borderColor: Color = GlassBorder,
  height: Dp = 50.dp,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(90), label = "darkPillScale")

  Box(
    modifier = modifier
      .scale(scale)
      .fillMaxWidth()
      .height(height)
      .clip(CircleShape)
      .background(
        Brush.verticalGradient(listOf(Color(0xD9151126), Color(0xE60B0816)))
      )
      .border(
        width = 1.dp,
        brush = if (borderColor == GlassBorder) {
          Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x12FFFFFF)))
        } else {
          Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.45f)))
        },
        shape = CircleShape
      )
      .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 16.dp)
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(Modifier.width(7.dp))
      }
      Text(
        text = text,
        color = textColor,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
