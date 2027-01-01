package com.repostsweep.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.HeroCounterBlock
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.AccentRose
import com.repostsweep.app.ui.theme.BorderHairline
import com.repostsweep.app.ui.theme.MosaicBurgundy
import com.repostsweep.app.ui.theme.MosaicPlum
import com.repostsweep.app.ui.theme.MosaicTeal
import com.repostsweep.app.ui.theme.OledBlack
import com.repostsweep.app.ui.theme.RemovingCrimson
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.SurfaceCard
import com.repostsweep.app.ui.theme.SurfaceElevated
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextOffWhite
import com.repostsweep.app.ui.theme.TextSecondary
import com.repostsweep.app.ui.theme.VioletDeep
import com.repostsweep.app.ui.theme.VioletGlow
import com.repostsweep.app.ui.theme.VioletMuted
import com.repostsweep.app.ui.theme.VioletSoft

@Composable
fun ClearTokHomeScreen(
  state: SweepUiState,
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onStartDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onLogout: () -> Unit,
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
  onClearLogs: () -> Unit,
  onExportCsv: (deletedOnly: Boolean) -> Unit,
  onExportJson: (deletedOnly: Boolean) -> Unit
) {
  var showConnectSheet by remember { mutableStateOf(false) }
  var showHistorySheet by remember { mutableStateOf(false) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  val isConnected = state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE
  val isDeletingView = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED
  val isMosaicView = state.mode == EngineMode.SCANNING ||
    (state.mode == EngineMode.IDLE && state.hasCompletedScan && state.stats.remaining > 0)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OledBlack)
  ) {
    // Background Cascading Video Mosaic Layer when Scanning / Reposts Found!
    if (isMosaicView) {
      CascadingRepostMosaicBackdrop(
        items = state.items,
        isScanning = state.mode == EngineMode.SCANNING,
        modifier = Modifier
          .fillMaxSize()
          .padding(top = 74.dp, bottom = 104.dp)
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
    ) {
      // 1. Editorial Serif Top Header Bar
      TopHeaderBar(
        isLoggedInReal = state.authState == AuthState.LOGGED_IN,
        onOpenBrowser = {
          if (state.authState == AuthState.LOGGED_IN) onOpenBrowser() else showConnectSheet = true
        },
        onOpenSettings = { showSettingsSheet = true }
      )

      // 2. Hero Giant Counter + `✓ X cleaned >` Pill
      HeroCounterBlock(
        mode = state.mode,
        stats = state.stats,
        hasCompletedScan = state.hasCompletedScan,
        isDryRun = state.settings.dryRun,
        onClickCleanedPill = { showHistorySheet = true }
      )

      // 3. Dynamic Center Content (Smoothly animates between Ready / Mosaic / Deleting Feed / Completed)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        val visualStage = when {
          isDeletingView -> "deleting"
          isMosaicView -> "mosaic"
          state.mode == EngineMode.COMPLETED -> "completed"
          else -> "ready"
        }

        AnimatedContent(
          targetState = visualStage,
          transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
          label = "centerStage"
        ) { stage ->
          when (stage) {
            "mosaic" -> {
              // Transparent spacer so the cascading 2-column mosaic shines right through!
              Box(modifier = Modifier.fillMaxSize())
            }

            "deleting" -> {
              DeletingCardFeedSection(
                state = state,
                onOpenBrowser = onOpenBrowser,
                onResumeCaptcha = onPauseResume
              )
            }

            "completed" -> {
              CompletedSummarySection(
                state = state,
                onExportCsv = { onExportCsv(false) },
                onExportJson = { onExportJson(false) },
                onOpenHistory = { showHistorySheet = true }
              )
            }

            else -> {
              ReadyHomeContent(
                state = state,
                onConnectClick = { showConnectSheet = true },
                onAccountClick = {
                  if (isConnected) showSettingsSheet = true else showConnectSheet = true
                },
                onOpenSettings = { showSettingsSheet = true }
              )
            }
          }
        }
      }

      // 4. Bottom Sticky Glowing Violet Pill CTA Bar
      BottomActionFooter(
        state = state,
        isConnected = isConnected,
        onConnectClick = { showConnectSheet = true },
        onScanClick = onStartScan,
        onRequestRemoveClick = { showDeleteConfirm = true },
        onPauseResumeClick = onPauseResume,
        onStopClick = onStopJob
      )
    }
  }

  // Bottom Sheets & Dialogs
  if (showConnectSheet) {
    ConnectTikTokSheet(
      onDismiss = { showConnectSheet = false },
      onSelectMethod = onSelectLoginMethod,
      onEnterDemoMode = onEnterDemoMode
    )
  }

  if (showHistorySheet) {
    HistoryExportSheet(
      state = state,
      onDismiss = { showHistorySheet = false },
      onExportCsv = onExportCsv,
      onExportJson = onExportJson
    )
  }

  if (showSettingsSheet) {
    SettingsSheet(
      state = state,
      onDismiss = { showSettingsSheet = false },
      onSelectPreset = onSelectPreset,
      onMinDelayChange = onMinDelayChange,
      onMaxDelayChange = onMaxDelayChange,
      onMaxSessionChange = onMaxSessionChange,
      onToggleCooldown = onToggleCooldown,
      onToggleDryRun = onToggleDryRun,
      onClearLogs = onClearLogs,
      onOpenBrowser = onOpenBrowser,
      onRequestLogout = { showLogoutConfirm = true }
    )
  }

  if (showDeleteConfirm) {
    val count = state.stats.remaining
    val dryNote = if (state.settings.dryRun) "\n\n(Dry Run aktif — tidak menghapus sungguhan.)" else ""
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = SurfaceElevated,
      title = {
        Text(
          text = "Remove ${formatCountDisplay(count)} Reposts?",
          color = TextOffWhite,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "RepostSweep akan menghapus ${formatCountDisplay(count)} repost satu per satu dengan jeda aman (${state.settings.minDelaySec}–${state.settings.maxDelaySec}s). Kamu bisa pantau angka turun hingga 0 & tekan Stop kapan saja.$dryNote",
          color = TextSecondary,
          fontSize = 13.sp,
          lineHeight = 19.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onStartDeleteAll()
          },
          colors = ButtonDefaults.buttonColors(containerColor = VioletGlow, contentColor = Color.White),
          shape = RoundedCornerShape(99.dp)
        ) {
          Text("Start Removing", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel", color = TextSecondary)
        }
      }
    )
  }

  if (showLogoutConfirm) {
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      containerColor = SurfaceElevated,
      title = { Text("Log Out from TikTok?", color = TextOffWhite, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "Semua cookie sesi TikTok dan riwayat scan lokal akan dibersihkan dari perangkat ini.",
          color = TextSecondary,
          fontSize = 13.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLogoutConfirm = false
            onLogout()
          },
          colors = ButtonDefaults.buttonColors(containerColor = AccentRose, contentColor = Color.White),
          shape = RoundedCornerShape(99.dp)
        ) {
          Text("Log Out", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirm = false }) {
          Text("Cancel", color = TextSecondary)
        }
      }
    )
  }
}

/* ---------------- Editorial Header ---------------- */

@Composable
private fun TopHeaderBar(
  isLoggedInReal: Boolean,
  onOpenBrowser: () -> Unit,
  onOpenSettings: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Box(
      modifier = Modifier.drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(VioletGlow.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.45f, size.height * 0.5f),
            radius = size.width * 0.7f
          )
        )
      }
    ) {
      Text(
        text = "RepostSweep",
        color = TextOffWhite,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        letterSpacing = (-0.5).sp
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      HeaderCircleBtn(
        icon = Icons.Rounded.Language,
        contentDescription = if (isLoggedInReal) "Open TikTok Browser" else "Connect TikTok",
        onClick = onOpenBrowser
      )
      HeaderCircleBtn(
        icon = Icons.Rounded.Settings,
        contentDescription = "Settings",
        onClick = onOpenSettings
      )
    }
  }
}

@Composable
private fun HeaderCircleBtn(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .size(40.dp)
      .clip(CircleShape)
      .background(SurfaceElevated)
      .border(1.dp, BorderHairline, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Icon(icon, contentDescription = contentDescription, tint = TextOffWhite, modifier = Modifier.size(19.dp))
  }
}

/* ---------------- State A: Ready Home Content ---------------- */

@Composable
private fun ReadyHomeContent(
  state: SweepUiState,
  onConnectClick: () -> Unit,
  onAccountClick: () -> Unit,
  onOpenSettings: () -> Unit
) {
  val isConnected = state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE
  val cleanedSession = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
  val quotaCap = if (state.settings.maxPerSession > 0) state.settings.maxPerSession else 100
  val barProgress = (cleanedSession.toFloat() / quotaCap.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
  ) {
    Spacer(Modifier.height(10.dp))

    Text(
      text = "Account",
      color = TextOffWhite,
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp
    )
    Spacer(Modifier.height(10.dp))

    // Account Card (Guest Mode + white Connect pill OR Connected purple avatar + green dot @username)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(SurfaceCard)
        .border(1.dp, BorderHairline, RoundedCornerShape(20.dp))
        .clickable(onClick = onAccountClick)
        .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (!isConnected) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Guest Mode",
            color = TextOffWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Connect akun TikTok kamu",
            color = TextSecondary,
            fontSize = 13.sp
          )
        }
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onConnectClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
          Text(
            text = "Connect",
            color = OledBlack,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
          )
        }
      } else {
        val acc = state.account
        val handle = acc?.username ?: "tiktok_user"
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(VioletGlow),
          contentAlignment = Alignment.Center
        ) {
          if (!acc?.avatarUrl.isNullOrBlank()) {
            AsyncImage(
              model = acc?.avatarUrl,
              contentDescription = handle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize()
            )
          } else {
            Text(
              text = handle.take(2).uppercase(),
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 14.sp
            )
          }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = acc?.nickname?.takeIf { it.isNotBlank() } ?: if (acc?.isDemo == true) "Demo Mode" else "TikTok Account",
            color = TextOffWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(StatusGreen)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "@$handle",
              color = TextSecondary,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = TextSecondary
        )
      }
    }

    Spacer(Modifier.height(18.dp))

    // Today Progress + Pacing Pill Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Today", color = TextOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (state.settings.maxPerSession > 0) {
            "${formatCountDisplay(cleanedSession)} of ${formatCountDisplay(state.settings.maxPerSession)}"
          } else {
            "${formatCountDisplay(cleanedSession)} cleaned"
          },
          color = TextMuted,
          fontSize = 13.sp
        )
      }
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(VioletSoft)
          .clickable(onClick = onOpenSettings)
          .padding(horizontal = 12.dp, vertical = 5.dp)
      ) {
        Text(
          text = "${String.format("%.1f", state.settings.minDelaySec)}–${String.format("%.1f", state.settings.maxDelaySec)}s",
          color = VioletGlow,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    LinearProgressIndicator(
      progress = { barProgress },
      modifier = Modifier
        .fillMaxWidth()
        .height(2.5.dp)
        .clip(CircleShape),
      color = VioletGlow,
      trackColor = BorderHairline
    )

    Spacer(Modifier.height(28.dp))

    // Editorial Trust Block ("Clear it all. Safely.")
    Text(
      text = "Clear it all.",
      color = TextOffWhite,
      fontWeight = FontWeight.Bold,
      fontSize = 26.sp,
      letterSpacing = (-0.5).sp
    )
    Text(
      text = "Safely.",
      color = TextMuted,
      fontWeight = FontWeight.Bold,
      fontSize = 26.sp,
      letterSpacing = (-0.5).sp
    )

    Spacer(Modifier.height(16.dp))
    HorizontalDivider(color = BorderHairline)
    Spacer(Modifier.height(14.dp))

    TrustFeatureLine(
      icon = Icons.Rounded.Lock,
      title = "We never see your password",
      subtitle = "You sign in directly on TikTok's own page."
    )
    Spacer(Modifier.height(14.dp))
    HorizontalDivider(color = BorderHairline)
    Spacer(Modifier.height(14.dp))

    TrustFeatureLine(
      icon = Icons.Rounded.TouchApp,
      title = "Removed the way you would",
      subtitle = "Human-paced delays & auto-pause on CAPTCHA."
    )

    Spacer(Modifier.height(24.dp))
  }
}

@Composable
private fun TrustFeatureLine(
  icon: ImageVector,
  title: String,
  subtitle: String
) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = VioletGlow,
      modifier = Modifier
        .padding(top = 2.dp)
        .size(18.dp)
    )
    Spacer(Modifier.width(12.dp))
    Column {
      Text(title, color = TextOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
      Spacer(Modifier.height(2.dp))
      Text(subtitle, color = TextMuted, fontSize = 12.5.sp)
    }
  }
}

/* ---------------- State B: 2-Column Cascading Repost Mosaic Backdrop ---------------- */

@Composable
private fun CascadingRepostMosaicBackdrop(
  items: List<RepostRecord>,
  isScanning: Boolean,
  modifier: Modifier = Modifier
) {
  val palette = listOf(MosaicBurgundy, MosaicTeal, MosaicPlum, MosaicBurgundy, MosaicTeal)
  val infinite = rememberInfiniteTransition(label = "mosaicShimmer")
  val shimmerAlpha by infinite.animateFloat(
    initialValue = 0.55f,
    targetValue = 0.92f,
    animationSpec = infiniteRepeatable(
      animation = tween(1100, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "mosaicPulse"
  )

  val displayTiles = remember(items) {
    if (items.isNotEmpty()) items.take(8) else List(6) { i -> RepostRecord(id = "placeholder_$i") }
  }

  Box(
    modifier = modifier,
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .width(204.dp)
        .alpha(if (isScanning) shimmerAlpha else 0.92f),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      val rows = displayTiles.chunked(2)
      rows.forEachIndexed { rowIdx, pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          pair.forEachIndexed { colIdx, record ->
            val tileColor = palette[(rowIdx * 2 + colIdx) % palette.size]
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(0.76f)
                .clip(RoundedCornerShape(8.dp))
                .background(tileColor)
            ) {
              if (record.thumbnailUrl.startsWith("http")) {
                AsyncImage(
                  model = record.thumbnailUrl,
                  contentDescription = record.author,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
                )
              }
              // Subtle dark vertical vignette so the giant white count stays razor-sharp
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        OledBlack.copy(alpha = if (rowIdx == 0) 0.72f else 0.15f),
                        tileColor.copy(alpha = 0.35f)
                      )
                    )
                  )
              )
            }
          }
          if (pair.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/* ---------------- State C: Live Deleting Animated Sliding Video Card Feed ---------------- */

@Composable
private fun DeletingCardFeedSection(
  state: SweepUiState,
  onOpenBrowser: () -> Unit,
  onResumeCaptcha: () -> Unit
) {
  val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
  val total = state.stats.totalScanned.coerceAtLeast(1)
  val rawProgress = ((doneCount + state.stats.failed).toFloat() / total.toFloat()).coerceIn(0f, 1f)
  val smoothProgress by animateFloatAsState(
    targetValue = rawProgress,
    animationSpec = tween(260),
    label = "delProgress"
  )
  val etaSec = SweepLogic.estimateRemainingSeconds(state.stats.remaining, state.settings)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp)
  ) {
    Spacer(Modifier.height(14.dp))

    // Today X of Y + Delay / ETA Pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Progress", color = TextOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        Spacer(Modifier.width(8.dp))
        Text(
          text = "${formatCountDisplay(doneCount)} of ${formatCountDisplay(state.stats.totalScanned)}",
          color = TextMuted,
          fontSize = 13.sp
        )
      }

      val statusPill = when {
        state.stats.currentDelayMs > 0L && state.mode == EngineMode.DELETING -> {
          val sec = String.format("%.1f", state.stats.currentDelayMs / 1000.0)
          if (state.stats.cooldownActive) "Cooldown ${sec}s" else "Wait ${sec}s"
        }
        state.authState != AuthState.DEMO_MODE && etaSec > 0 -> "ETA ~${SweepLogic.formatDuration(etaSec)}"
        else -> "${(rawProgress * 100).toInt()}%"
      }
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(VioletSoft)
          .padding(horizontal = 11.dp, vertical = 4.dp)
      ) {
        Text(
          text = statusPill,
          color = VioletGlow,
          fontSize = 11.5.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    LinearProgressIndicator(
      progress = { smoothProgress },
      modifier = Modifier
        .fillMaxWidth()
        .height(3.dp)
        .clip(CircleShape),
      color = VioletGlow,
      trackColor = BorderHairline
    )

    // CAPTCHA Warning Card if paused for verification
    if (state.mode == EngineMode.CAPTCHA_PAUSED && state.safetyAlert != null) {
      Spacer(Modifier.height(14.dp))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(StatusAmberSoft)
          .border(1.dp, StatusAmber.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
          .padding(14.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Verification Required", color = StatusAmber, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(state.safetyAlert.message, color = Color(0xFFFDE68A), fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onOpenBrowser,
            colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = OledBlack),
            shape = RoundedCornerShape(99.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
          ) {
            Text("Solve Puzzle", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
          OutlinedButton(
            onClick = onResumeCaptcha,
            border = BorderStroke(1.dp, StatusAmber),
            shape = RoundedCornerShape(99.dp)
          ) {
            Text("Resume", color = StatusAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }

    Spacer(Modifier.height(18.dp))

    // Animated Sliding Video Cards Stack (exact visual signature of frame_10!)
    val feedCards = state.recentlyCleaned
    if (feedCards.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "Starting removal...",
          color = TextMuted,
          fontSize = 13.5.sp
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        itemsIndexed(feedCards, key = { _, item -> item.id }) { index, item ->
          AnimatedRemovedVideoCard(
            item = item,
            isLatestCard = index == 0,
            modifier = Modifier.animateItem(
              fadeInSpec = tween(220),
              placementSpec = tween(280)
            )
          )
        }
      }
    }
  }
}

@Composable
private fun AnimatedRemovedVideoCard(
  item: RepostRecord,
  isLatestCard: Boolean,
  modifier: Modifier = Modifier
) {
  val cardBg by animateColorAsState(
    targetValue = if (isLatestCard) RemovingCrimson else SurfaceCard,
    animationSpec = tween(350),
    label = "cardBg"
  )
  val borderColor by animateColorAsState(
    targetValue = if (isLatestCard) AccentRose.copy(alpha = 0.35f) else BorderHairline,
    animationSpec = tween(350),
    label = "cardBorder"
  )
  val slideOffset by animateDpAsState(
    targetValue = if (isLatestCard) 10.dp else 0.dp,
    animationSpec = tween(260),
    label = "cardSlide"
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .offset(x = slideOffset)
      .clip(RoundedCornerShape(18.dp))
      .background(cardBg)
      .border(1.dp, borderColor, RoundedCornerShape(18.dp))
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // 54dp Rounded Video Thumbnail
    Box(
      modifier = Modifier
        .size(54.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.linearGradient(listOf(MosaicPlum, MosaicTeal))
        ),
      contentAlignment = Alignment.Center
    ) {
      if (item.thumbnailUrl.startsWith("http")) {
        AsyncImage(
          model = item.thumbnailUrl,
          contentDescription = item.author,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize()
        )
      } else {
        Text(
          text = item.author.removePrefix("@").take(2).uppercase().ifEmpty { "TT" },
          color = TextOffWhite,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 15.sp
        )
      }
    }

    Spacer(Modifier.width(13.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.author.removePrefix("@").ifEmpty { "creator" },
        color = TextOffWhite,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (item.description.isNotBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = item.description,
          color = TextSecondary,
          fontSize = 12.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Spacer(Modifier.width(10.dp))

    if (item.year.isNotBlank()) {
      Text(
        text = item.year,
        color = TextMuted,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium
      )
      Spacer(Modifier.width(10.dp))
    }

    // Signature Electric-Violet Checkmark Circle
    Box(
      modifier = Modifier
        .size(26.dp)
        .clip(CircleShape)
        .background(VioletGlow),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = "Removed",
        tint = Color.White,
        modifier = Modifier.size(15.dp)
      )
    }
  }
}

/* ---------------- State D: All Cleared Celebration ---------------- */

@Composable
private fun CompletedSummarySection(
  state: SweepUiState,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit,
  onOpenHistory: () -> Unit
) {
  val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text(
      text = "${formatCountDisplay(doneCount)} reposts removed cleanly.",
      color = TextOffWhite,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Simpan backup daftar repost kamu ke CSV atau JSON sebelum lanjut.",
      color = TextSecondary,
      fontSize = 13.sp
    )
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(
        onClick = onExportCsv,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, VioletGlow.copy(alpha = 0.6f))
      ) {
        Icon(Icons.Rounded.Download, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export CSV", color = VioletGlow, fontWeight = FontWeight.Bold)
      }
      OutlinedButton(
        onClick = onExportJson,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, BorderHairline)
      ) {
        Icon(Icons.Rounded.Download, contentDescription = null, tint = TextOffWhite, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export JSON", color = TextOffWhite, fontWeight = FontWeight.Bold)
      }
    }
    Spacer(Modifier.height(10.dp))
    TextButton(onClick = onOpenHistory) {
      Text("Lihat Riwayat Lengkap", color = TextSecondary, fontSize = 13.sp)
    }
  }
}

/* ---------------- Sticky Glowing Violet Pill CTA Footer ---------------- */

@Composable
private fun BottomActionFooter(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onScanClick: () -> Unit,
  onRequestRemoveClick: () -> Unit,
  onPauseResumeClick: () -> Unit,
  onStopClick: () -> Unit
) {
  val isDeletingOrPaused = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    when {
      state.mode == EngineMode.CHECKING_LOGIN -> {
        GlowingVioletPillButton(
          label = "Checking login...",
          onClick = {}
        )
      }

      state.mode == EngineMode.SCANNING -> {
        DarkMattePillButton(
          label = "Stop Scanning",
          onClick = onStopClick
        )
      }

      isDeletingOrPaused -> {
        val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .clip(CircleShape)
              .background(if (isPaused) VioletGlow else SurfaceElevated)
              .border(1.dp, if (isPaused) VioletGlow else BorderHairline, CircleShape)
              .clickable(onClick = onPauseResumeClick),
            contentAlignment = Alignment.Center
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isPaused) "Resume" else "Pause",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .clip(CircleShape)
              .background(SurfaceElevated)
              .border(1.dp, BorderHairline, CircleShape)
              .clickable(onClick = onStopClick),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Stop",
              color = TextOffWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )
          }
        }
      }

      state.hasCompletedScan && state.stats.remaining > 0 && state.mode == EngineMode.IDLE -> {
        GlowingVioletPillButton(
          label = "Remove ${formatCountDisplay(state.stats.remaining)} Reposts",
          onClick = onRequestRemoveClick
        )
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onScanClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(5.dp))
          Text("Scan Again", color = TextSecondary, fontSize = 12.5.sp)
        }
      }

      state.mode == EngineMode.COMPLETED -> {
        GlowingVioletPillButton(
          label = "Scan Again",
          onClick = onScanClick
        )
      }

      else -> {
        GlowingVioletPillButton(
          label = "Scan for Reposts",
          onClick = {
            if (isConnected) onScanClick() else onConnectClick()
          }
        )
      }
    }
  }
}

@Composable
private fun GlowingVioletPillButton(
  label: String,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .drawBehind {
        // Signature soft purple neon aura glow beneath pill button!
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(VioletGlow.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.75f),
            radius = size.width * 0.58f
          )
        )
      }
      .height(56.dp)
      .clip(CircleShape)
      .background(Brush.horizontalGradient(listOf(VioletGlow, VioletDeep, VioletGlow)))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp
    )
  }
}

@Composable
private fun DarkMattePillButton(
  label: String,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(56.dp)
      .clip(CircleShape)
      .background(SurfaceElevated)
      .border(1.dp, BorderHairline, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = TextOffWhite,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp
    )
  }
}
