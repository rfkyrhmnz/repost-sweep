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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCardSolid
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.InkSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.PlusJakartaSans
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
 * Unreel v6.0 signature dissolving U-arrow logo matching the new adaptive launcher icon:
 * White bold U-hook with left upward triangular arrow + 2 dissolving lavender squares above right stub.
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
          Modifier
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
              Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFF6D28D9), Color(0xFF1E0B3B)))
            )
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(size * 0.28f))
        } else Modifier
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(if (showBadgeBg) size * 0.14f else size * 0.04f)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = w * 0.145f

      // White U-hook curve (left arm up to arrowhead, right arm shorter)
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

      // Solid rounded white upward arrowhead on left arm
      val arrow = Path().apply {
        moveTo(w * 0.28f, h * 0.10f)
        lineTo(w * 0.48f, h * 0.42f)
        lineTo(w * 0.08f, h * 0.42f)
        close()
      }
      drawPath(path = arrow, color = Color.White)

      // Lower dissolving soft lavender square above right stub
      val sq1Size = w * 0.165f
      drawRoundRect(
        color = Color(0xFFDDD6FE),
        topLeft = Offset(w * 0.79f - sq1Size / 2f, h * 0.34f),
        size = Size(sq1Size, sq1Size),
        cornerRadius = CornerRadius(sq1Size * 0.26f, sq1Size * 0.26f)
      )

      // Upper dissolving vibrant lavender square
      val sq2Size = w * 0.135f
      drawRoundRect(
        color = Color(0xFFC084FC),
        topLeft = Offset(w * 0.79f - sq2Size / 2f, h * 0.16f),
        size = Size(sq2Size, sq2Size),
        cornerRadius = CornerRadius(sq2Size * 0.28f, sq2Size * 0.28f)
      )
    }
  }
}

/**
 * Velvety Obsidian-Black canvas with breathing Royal-Purple radial atmosphere & subtle motion ribbons.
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
      animation = tween(durationMillis = if (activeMode) 4200 else 8000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "backdropDrift"
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    drawRect(color = ObsidianBlack)

    // Upper right-center velvety royal purple ambient nebula (exact tone of the mockup!)
    val topCenter = Offset(w * (0.64f - 0.10f * drift), h * (0.14f + 0.03f * drift))
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          VioletMeshTop.copy(alpha = if (activeMode) 0.56f else 0.42f),
          VioletMeshMid.copy(alpha = if (activeMode) 0.30f else 0.22f),
          Color.Transparent
        ),
        center = topCenter,
        radius = w * 0.92f
      ),
      center = topCenter,
      radius = w * 0.92f
    )

    // Subtle lower-left violet floor glow
    val bottomGlow = Offset(w * (0.24f + 0.08f * drift), h * 0.72f)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(VioletDeep.copy(alpha = 0.18f), Color.Transparent),
        center = bottomGlow,
        radius = w * 0.75f
      ),
      center = bottomGlow,
      radius = w * 0.75f
    )
  }
}

/**
 * Centerpiece 3D Glowing Purple Sphere inside 3 Concentric Pulsing Motion Rings (from user mockup!).
 * Supports Idle ("—"), Scanning (0 → N), Ready (N), Live Deleting Countdown (1,000 → 0 + progress ring),
 * and Clean Complete ("0").
 */
@Composable
fun Unreel3DHeroOrb(
  displayNumber: Int?,
  caption: String,
  isAnimating: Boolean,
  progressFraction: Float? = null,
  isCompletedClean: Boolean = false,
  size: Dp = 204.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "hero3dOrb")
  val ringPulse by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isAnimating) 1600 else 3600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "orbRingPulse"
  )
  val sweepAngleRot by inf.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "orbSweep"
  )
  val animatedProgress by animateFloatAsState(
    targetValue = (progressFraction ?: 0f).coerceIn(0f, 1f),
    animationSpec = tween(260, easing = FastOutSlowInEasing),
    label = "orbProg"
  )

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(this.size.width / 2f, this.size.height / 2f)
      val maxR = this.size.minDimension / 2f
      val orbR = maxR * 0.60f

      // 3 Delicate Concentric Orbital Rings (matching mockup)
      val r1 = maxR * (0.74f + 0.03f * ringPulse)
      val r2 = maxR * (0.87f + 0.03f * ringPulse)
      val r3 = maxR * (0.98f)

      drawCircle(
        color = OrchidGlow.copy(alpha = if (isAnimating) 0.24f else 0.14f),
        radius = r1,
        center = c,
        style = Stroke(width = 1.dp.toPx())
      )
      drawCircle(
        color = OrchidGlow.copy(alpha = if (isAnimating) 0.16f else 0.09f),
        radius = r2,
        center = c,
        style = Stroke(width = 1.dp.toPx())
      )
      drawCircle(
        color = OrchidGlow.copy(alpha = 0.06f),
        radius = r3,
        center = c,
        style = Stroke(width = 1.dp.toPx())
      )

      // Soft outer violet drop-bloom behind the 3D sphere
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            (if (isCompletedClean) NeonMint else VioletPrimary).copy(alpha = if (isAnimating) 0.48f else 0.34f),
            Color.Transparent
          ),
          center = c,
          radius = orbR * 1.48f
        ),
        center = c,
        radius = orbR * 1.48f
      )

      // Glossy 3D-Shaded Luminous Purple Sphere (or Mint-Violet when 100% clean)
      val sphereLightCenter = Offset(c.x - orbR * 0.26f, c.y - orbR * 0.28f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = if (isCompletedClean) {
            listOf(Color(0xFF6EE7B7), Color(0xFF10B981), Color(0xFF064E3B))
          } else {
            listOf(Color(0xFFBC7BFF), Color(0xFF7B3AED), Color(0xFF2B125C), Color(0xFF14082E))
          },
          center = sphereLightCenter,
          radius = orbR * 1.45f
        ),
        radius = orbR,
        center = c
      )

      // Crisp inner rim highlight on sphere
      drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = orbR,
        center = c,
        style = Stroke(width = 1.2.dp.toPx())
      )

      // Progress Arc (when Deleting) OR Scanning Orbit Arc (when Scanning)
      val arcR = orbR + 6.dp.toPx()
      if (progressFraction != null) {
        drawArc(
          color = Color.White.copy(alpha = 0.12f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          brush = Brush.sweepGradient(listOf(VioletPrimary, OrchidGlow, MagentaSpark, NeonMint)),
          startAngle = -90f,
          sweepAngle = (animatedProgress * 360f).coerceAtLeast(8f),
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
        )
      } else if (isAnimating) {
        drawArc(
          brush = Brush.sweepGradient(listOf(Color.Transparent, OrchidGlow, MagentaSpark)),
          startAngle = sweepAngleRot,
          sweepAngle = 120f,
          useCenter = false,
          topLeft = Offset(c.x - arcR, c.y - arcR),
          size = Size(arcR * 2f, arcR * 2f),
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
      }
    }

    // Center Number & Label inside the 3D Sphere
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
          fontSize = 36.sp
        )
      } else {
        RollingMetricNumber(
          value = displayNumber,
          color = Color.White,
          fontSizeSp = if (displayNumber >= 1000) 32 else 38
        )
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = caption,
        color = Color.White.copy(alpha = 0.82f),
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        textAlign = TextAlign.Center
      )
    }
  }
}

/**
 * Compact 3D Purple Orb Avatar (used in Account card & Thumbnail fallback tiles from the mockup).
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
          colors = listOf(Color(0xFFD8B4FE), Color(0xFF7C3AED), Color(0xFF281054)),
          center = Offset(c.x - r * 0.28f, c.y - r * 0.28f),
          radius = r * 1.45f
        ),
        radius = r,
        center = c
      )
    }
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        color = Color.White,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (size.value * 0.31f).sp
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
  barCount: Int = 24,
  height: Dp = 28.dp,
  modifier: Modifier = Modifier
) {
  val inf = rememberInfiniteTransition(label = "kineticWave")
  val phase by inf.animateFloat(
    initialValue = 0f,
    targetValue = (2.0 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (active) 950 else 3400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "waveBarPhase"
  )

  Canvas(modifier = modifier.fillMaxWidth().height(height)) {
    val w = size.width
    val h = size.height
    val barW = (w / (barCount * 2f)).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
    val stepX = w / barCount

    for (i in 0 until barCount) {
      val normPos = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val env = sin(normPos * PI.toFloat())
      val harm = sin(phase + i * 0.55f) * 0.55f + cos(phase * 1.3f - i * 0.35f) * 0.45f
      val amp = if (active) {
        (0.18f + 0.82f * ((harm + 1f) / 2f) * (0.35f + 0.65f * env)).coerceIn(0.16f, 1f)
      } else {
        (0.14f + 0.25f * ((harm + 1f) / 2f) * env).coerceIn(0.12f, 0.4f)
      }
      val barH = h * amp
      val x = i * stepX + (stepX - barW) / 2f
      val y = (h - barH) / 2f
      val color = if (normPos < 0.45f) VioletPrimary else if (normPos < 0.78f) OrchidGlow else MagentaSpark
      drawRoundRect(
        color = color.copy(alpha = if (active) 0.92f else 0.45f),
        topLeft = Offset(x, y),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
      )
    }
  }
}

/**
 * Rolling numeric counter in Plus Jakarta Sans ExtraBold.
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
      (slideInVertically(animationSpec = tween(140)) { h -> (h * 0.35f * dir).roundToInt() } +
        fadeIn(tween(120))) togetherWith
        (slideOutVertically(animationSpec = tween(120)) { h -> (-h * 0.35f * dir).roundToInt() } +
          fadeOut(tween(100))) using SizeTransform(clip = false)
    },
    label = "rollingCounter"
  ) { target ->
    Text(
      text = formatCountDisplay(target),
      color = color,
      fontSize = fontSizeSp.sp,
      fontFamily = PlusJakartaSans,
      fontWeight = FontWeight.ExtraBold,
      letterSpacing = (-1.0).sp
    )
  }
}

/**
 * Live diagnostic banner shown during Scanning or on Error.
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
      .clip(RoundedCornerShape(18.dp))
      .background(bg)
      .border(1.dp, stroke, RoundedCornerShape(18.dp))
      .padding(14.dp),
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
          text = if (hasError) "Perlu perhatian" else "Status langsung",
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
            Text("Pindai ulang", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

/**
 * Full-width glowing Royal-Violet pill button matching the user's revised mockup.
 */
@Composable
fun VioletPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(90), label = "pillScale")

  Box(
    modifier = modifier
      .scale(scale)
      .fillMaxWidth()
      .height(52.dp)
      .clip(CircleShape)
      .background(
        if (enabled) Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF9333EA)))
        else Brush.horizontalGradient(listOf(GlassElevated, GlassElevated))
      )
      .border(1.dp, if (enabled) Color(0x40FFFFFF) else GlassBorder, CircleShape)
      .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 18.dp)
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
        fontSize = 14.5.sp
      )
    }
  }
}

/**
 * Sleek dark obsidian outlined pill button matching the mockup ("Coba simulasi dulu", "Ekspor CSV").
 */
@Composable
fun DarkGlassPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  textColor: Color = InkPure,
  borderColor: Color = GlassBorder,
  leadingIcon: (@Composable () -> Unit)? = null
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(90), label = "darkPillScale")

  Box(
    modifier = modifier
      .scale(scale)
      .fillMaxWidth()
      .height(50.dp)
      .clip(CircleShape)
      .background(Color(0xCC0D0919))
      .border(1.dp, borderColor, CircleShape)
      .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 14.dp)
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = text,
        color = textColor,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp
      )
    }
  }
}
