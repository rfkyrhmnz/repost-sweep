package com.repostsweep.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.DarkGlassPillButton
import com.repostsweep.app.ui.components.LiveScanStatusBanner
import com.repostsweep.app.ui.components.MinimalShimmerBar
import com.repostsweep.app.ui.components.Mini3DPurpleOrb
import com.repostsweep.app.ui.components.Unreel3DHeroOrb
import com.repostsweep.app.ui.components.UnreelLogoMark
import com.repostsweep.app.ui.components.VioletMotionBackdrop
import com.repostsweep.app.ui.components.VioletPillButton
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCard
import com.repostsweep.app.ui.theme.GlassDock
import com.repostsweep.app.ui.theme.GlassTopSpecular
import com.repostsweep.app.ui.theme.GlassVioletRim
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.InkSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.NeonMintSoft
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.PlusJakartaSans
import com.repostsweep.app.ui.theme.RoseDanger
import com.repostsweep.app.ui.theme.RoseDangerSoft
import com.repostsweep.app.ui.theme.VioletBright
import com.repostsweep.app.ui.theme.VioletDeep
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.VioletSoft
import com.repostsweep.app.ui.theme.WarmAmber
import com.repostsweep.app.ui.theme.WarmAmberSoft

private enum class UnreelTab(val label: String) {
  HOME("Beranda"),
  LIST("Daftar"),
  ACCOUNT("Akun")
}

/**
 * Unreel — Refined 3-Screen Obsidian & Royal-Purple UI (Plus Jakarta Sans):
 * - Beranda: 3D glossy hero orb + interactive step cards + live deletion telemetry
 * - Daftar: luminous purple summary banner, sleek glass search bar, inline-count filter pills, rich video cards
 * - Akun: real TikTok avatar card + stats + compact expandable activity log + Tentang Unreel (zrfkyyy + GitHub profile)
 */
@Composable
fun UnreelAppScreen(
  state: SweepUiState,
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onStartDeleteAll: (List<String>) -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onLogout: () -> Unit,
  onDismissCleanAlert: () -> Unit,
  onClearLogs: () -> Unit,
  initialTabIndex: Int = 0
) {
  var selectedTab by remember {
    mutableStateOf(UnreelTab.entries.getOrElse(initialTabIndex) { UnreelTab.HOME })
  }
  var showConnectSheet by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  // Checkbox selection state for Daftar tab (defaults to ALL queued items selected)
  var deselectedIds by remember { mutableStateOf(setOf<String>()) }
  LaunchedEffect(state.items.size, state.hasCompletedScan) {
    if (state.items.isEmpty()) deselectedIds = emptySet()
  }

  val isConnected = state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE
  val isLiveEngine = state.mode == EngineMode.SCANNING ||
    state.mode == EngineMode.CHECKING_LOGIN ||
    state.mode == EngineMode.DELETING
  val listBadgeCount = state.stats.remaining + state.stats.failed

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBlack)
  ) {
    // Breathing Royal-Purple & Obsidian Pitch-Black atmospheric backdrop
    VioletMotionBackdrop(activeMode = isLiveEngine)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
          label = "unreelTabs"
        ) { tab ->
          when (tab) {
            UnreelTab.HOME -> BerandaScreen(
              state = state,
              isConnected = isConnected,
              onConnectClick = { showConnectSheet = true },
              onEnterDemoMode = onEnterDemoMode,
              onStartScan = onStartScan,
              onStartDeleteAll = { onStartDeleteAll(emptyList()) },
              onPauseResume = onPauseResume,
              onStopJob = onStopJob,
              onOpenBrowser = onOpenBrowser,
              onOpenListTab = { selectedTab = UnreelTab.LIST },
              onOpenAccountTab = { selectedTab = UnreelTab.ACCOUNT }
            )

            UnreelTab.LIST -> DaftarRepostScreen(
              state = state,
              deselectedIds = deselectedIds,
              onToggleSelect = { id ->
                deselectedIds = if (deselectedIds.contains(id)) deselectedIds - id else deselectedIds + id
              },
              onToggleAll = { selectAll ->
                deselectedIds = if (selectAll) {
                  emptySet()
                } else {
                  state.items.filter { it.status == RepostStatus.QUEUED }.map { it.id }.toSet()
                }
              },
              onDeleteSelected = { ids ->
                selectedTab = UnreelTab.HOME
                onStartDeleteAll(ids)
              }
            )

            UnreelTab.ACCOUNT -> AkunScreen(
              state = state,
              isConnected = isConnected,
              onConnectClick = { showConnectSheet = true },
              onOpenBrowser = onOpenBrowser,
              onRequestLogout = { showLogoutConfirm = true },
              onClearLogs = onClearLogs
            )
          }
        }
      }
    }

    // Soft obsidian fade scrim behind the floating dock so scrolling cards dissolve smoothly
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .height(112.dp)
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xB8050508), ObsidianBlack)
          )
        )
    )

    // Floating Glowing Violet Pill Dock
    UnreelBottomPillDock(
      selectedTab = selectedTab,
      listBadgeCount = listBadgeCount,
      onSelectTab = { selectedTab = it },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp)
    )
  }

  if (showConnectSheet) {
    ConnectTikTokSheet(
      onDismiss = { showConnectSheet = false },
      onSelectMethod = onSelectLoginMethod,
      onEnterDemoMode = onEnterDemoMode
    )
  }

  if (state.showCleanAlert) {
    CleanCompleteDialog(
      cleanedCount = (state.stats.deleted + state.stats.dryRunCount).coerceAtLeast(state.stats.totalScanned),
      username = state.account?.username,
      dryRun = state.settings.dryRun,
      onDismiss = onDismissCleanAlert
    )
  }

  if (showLogoutConfirm) {
    ConfirmLogoutDialog(
      username = state.account?.username ?: "tiktok_user",
      onDismiss = { showLogoutConfirm = false },
      onConfirm = {
        showLogoutConfirm = false
        onLogout()
        selectedTab = UnreelTab.HOME
      }
    )
  }
}

/* ==================== FLOATING BOTTOM PILL DOCK ==================== */

@Composable
private fun UnreelBottomPillDock(
  selectedTab: UnreelTab,
  listBadgeCount: Int,
  onSelectTab: (UnreelTab) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .shadow(
        elevation = 20.dp,
        shape = CircleShape,
        ambientColor = Color.Black,
        spotColor = VioletDeep.copy(alpha = 0.45f)
      )
      .clip(CircleShape)
      .background(GlassDock)
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
        shape = CircleShape
      )
      .padding(6.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    UnreelTab.entries.forEach { tab ->
      val active = tab == selectedTab
      val textColor by animateColorAsState(
        targetValue = if (active) Color.White else InkSoft,
        animationSpec = tween(180),
        label = "dockTxt"
      )
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(CircleShape)
          .background(
            if (active) Brush.horizontalGradient(listOf(Color(0xFF7C3AED), VioletBright))
            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
          )
          .then(
            if (active) {
              Modifier.border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color(0x4DFFFFFF), Color(0x10FFFFFF))),
                shape = CircleShape
              )
            } else Modifier
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { onSelectTab(tab) }
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Text(
            text = tab.label,
            color = textColor,
            fontFamily = PlusJakartaSans,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp
          )
          if (tab == UnreelTab.LIST && listBadgeCount > 0) {
            Spacer(Modifier.width(5.dp))
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(if (active) Color(0x38FFFFFF) else VioletSoft)
                .padding(horizontal = 6.dp, vertical = 1.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (listBadgeCount > 999) "999+" else listBadgeCount.toString(),
                color = if (active) Color.White else OrchidGlow,
                style = TextStyle(
                  fontFamily = PlusJakartaSans,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  fontFeatureSettings = "tnum"
                )
              )
            }
          }
        }
      }
    }
  }
}

/* ==================== SCREEN 1: BERANDA ==================== */

@Composable
private fun BerandaScreen(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onStartDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onOpenListTab: () -> Unit,
  onOpenAccountTab: () -> Unit
) {
  val isScanning = state.mode == EngineMode.SCANNING || state.mode == EngineMode.CHECKING_LOGIN
  val isDeleting = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED
  val isCompleted = state.mode == EngineMode.COMPLETED
  val canOpenBrowser = state.authState == AuthState.LOGGED_IN
  val pendingActionableCount = state.stats.remaining + state.stats.failed
  val hasItemsReady = state.hasCompletedScan && pendingActionableCount > 0 && !isScanning && !isDeleting && !isCompleted

  if (isScanning) {
    ScanningBeranda(
      state = state,
      canOpenBrowser = canOpenBrowser,
      onOpenBrowser = onOpenBrowser,
      onOpenAccountTab = onOpenAccountTab,
      onStopJob = onStopJob
    )
    return
  }

  if (isDeleting) {
    LiveDeletingBeranda(
      state = state,
      onPauseResume = onPauseResume,
      onStopJob = onStopJob,
      onOpenBrowser = onOpenBrowser
    )
    return
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 22.dp)
      .padding(top = 14.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
  ) {
    // Minimal Flagship Header: Logo + unreel left | Browser + Account chip right
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        UnreelLogoMark(size = 28.dp, showBadgeBg = false)
        Spacer(Modifier.width(9.dp))
        Text(
          text = "unreel",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 21.sp,
          letterSpacing = (-0.6).sp
        )
      }

      if (isConnected) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (canOpenBrowser) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(GlassCard)
                .border(1.dp, GlassBorder, CircleShape)
                .clickable(onClick = onOpenBrowser),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = "Browser TikTok",
                tint = OrchidGlow,
                modifier = Modifier.size(18.dp)
              )
            }
          }
          Row(
            modifier = Modifier
              .height(38.dp)
              .clip(CircleShape)
              .background(GlassCard)
              .border(1.dp, GlassBorder, CircleShape)
              .clickable(onClick = onOpenAccountTab)
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (state.authState == AuthState.LOGGED_IN) NeonMint else OrchidGlow)
            )
            Spacer(Modifier.width(7.dp))
            Text(
              text = if (state.authState == AuthState.DEMO_MODE) "Simulasi" else "@${state.account?.username ?: "tiktok"}",
              color = InkPure,
              fontFamily = PlusJakartaSans,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }

    // Centerpiece 3D Glowing Purple Orb inside 3 Concentric Orbital Rings
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp, bottom = 2.dp),
      contentAlignment = Alignment.Center
    ) {
      val orbNumber: Int? = when {
        isCompleted -> 0
        isScanning -> state.stats.totalScanned
        state.hasCompletedScan -> pendingActionableCount
        else -> null
      }
      val orbCaption = when {
        isCompleted -> "semua bersih ✓"
        isScanning -> "memindai repost..."
        state.hasCompletedScan && pendingActionableCount == 0 -> "tidak ada repost"
        else -> "repost terdeteksi"
      }
      Unreel3DHeroOrb(
        displayNumber = orbNumber,
        caption = orbCaption,
        isAnimating = isScanning,
        isCompletedClean = isCompleted,
        size = 212.dp
      )
    }

    // Editorial Plus Jakarta Sans Headline + Subtitle
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
      val headline = when {
        isCompleted -> "Semua repost\nsudah bersih."
        isScanning -> "Sedang memindai\nrepost akunmu..."
        hasItemsReady -> "${formatCountDisplay(pendingActionableCount)} repost siap\ndisapu bersih."
        isConnected -> "Halo @${state.account?.username ?: "user"},\nSapu bersih."
        else -> "Repost lama?\nSapu bersih."
      }
      val subtitle = when {
        isCompleted -> "${formatCountDisplay((state.stats.deleted + state.stats.dryRunCount).coerceAtLeast(state.stats.totalScanned))} video berhasil dibersihkan hingga 0 tersisa di server TikTok."
        isScanning -> state.stats.currentStep
        hasItemsReady -> "Ketuk tombol di bawah untuk langsung hapus semuanya sekaligus tanpa jeda."
        isConnected -> "Pindai semua repost di profilmu lalu hapus seluruhnya dalam sekali ketuk."
        else -> "Pindai, pilih, lalu hapus repost TikTok-mu sekaligus."
      }
      Text(
        text = headline,
        color = InkPure,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.9).sp
      )
      Text(
        text = subtitle,
        color = InkSoft,
        fontFamily = PlusJakartaSans,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
      )
    }

    // Live Diagnostic / Scan Status Banner when scanning or error
    LiveScanStatusBanner(
      stepText = state.stats.currentStep,
      lastError = state.stats.lastError,
      isScanning = isScanning,
      canOpenBrowser = canOpenBrowser,
      onOpenBrowser = onOpenBrowser,
      onRetryScan = onStartScan
    )

    // 3-Column Interactive Frosted Glass Numbered Step Cards
    val activeStep = when {
      !isConnected -> 1
      !state.hasCompletedScan || isScanning -> 2
      else -> 3
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      StepGlassCard(
        number = "1",
        label = "Hubungkan\nakun",
        highlighted = activeStep == 1,
        completed = isConnected,
        onClick = { if (!isConnected) onConnectClick() else onOpenAccountTab() },
        modifier = Modifier.weight(1f)
      )
      StepGlassCard(
        number = "2",
        label = "Pindai\nrepost",
        highlighted = activeStep == 2,
        completed = isConnected && state.hasCompletedScan && !isScanning,
        onClick = { if (isConnected && !isScanning) onStartScan() },
        modifier = Modifier.weight(1f)
      )
      StepGlassCard(
        number = "3",
        label = "Hapus\nsekaligus",
        highlighted = activeStep == 3,
        completed = isCompleted,
        onClick = { if (hasItemsReady) onStartDeleteAll() },
        modifier = Modifier.weight(1f)
      )
    }

    // Stacked Pill Action Buttons
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      when {
        !isConnected -> {
          VioletPillButton(
            text = "Hubungkan akun TikTok",
            onClick = onConnectClick
          )
          DarkGlassPillButton(
            text = "Coba simulasi dulu",
            onClick = onEnterDemoMode
          )
        }

        isScanning -> {
          DarkGlassPillButton(
            text = "Batalkan",
            textColor = InkSoft,
            onClick = onStopJob
          )
        }

        hasItemsReady -> {
          VioletPillButton(
            text = "Hapus ${formatCountDisplay(pendingActionableCount)} repost sekaligus",
            onClick = onStartDeleteAll,
            leadingIcon = {
              Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkGlassPillButton(
              text = "Pilih di Daftar",
              onClick = onOpenListTab,
              modifier = Modifier.weight(1f)
            )
            DarkGlassPillButton(
              text = "Pindai ulang",
              onClick = onStartScan,
              modifier = Modifier.weight(1f)
            )
          }
        }

        else -> {
          VioletPillButton(
            text = if (isCompleted || state.hasCompletedScan) "Pindai ulang repost" else "Pindai semua repost",
            onClick = onStartScan,
            leadingIcon = {
              Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
          )
          if (canOpenBrowser) {
            DarkGlassPillButton(
              text = "Buka Browser TikTok",
              onClick = onOpenBrowser,
              leadingIcon = {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(17.dp))
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StepGlassCard(
  number: String,
  label: String,
  highlighted: Boolean,
  completed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val shape = RoundedCornerShape(20.dp)
  val bgBrush = when {
    highlighted -> Brush.verticalGradient(listOf(Color(0xE6221642), Color(0xCC130C26)))
    completed -> Brush.verticalGradient(listOf(Color(0xCC121B22), Color(0xCC0D101B)))
    else -> Brush.verticalGradient(listOf(Color(0xCC151125), Color(0xCC0E0B1A)))
  }
  val borderBrush = when {
    highlighted -> Brush.verticalGradient(listOf(OrchidGlow.copy(alpha = 0.72f), VioletDeep.copy(alpha = 0.28f)))
    completed -> Brush.verticalGradient(listOf(NeonMint.copy(alpha = 0.42f), Color(0x12FFFFFF)))
    else -> Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF)))
  }

  Column(
    modifier = modifier
      .height(108.dp)
      .clip(shape)
      .background(bgBrush)
      .border(1.dp, borderBrush, shape)
      .clickable(onClick = onClick)
      .padding(13.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = number,
        color = when {
          highlighted -> OrchidGlow
          completed -> NeonMint
          else -> InkSoft.copy(alpha = 0.65f)
        },
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 23.sp
      )
      if (completed) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(NeonMintSoft)
            .border(1.dp, NeonMint.copy(alpha = 0.55f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, tint = NeonMint, modifier = Modifier.size(11.dp))
        }
      }
    }
    Text(
      text = label,
      color = if (highlighted || completed) InkPure else InkSoft,
      fontFamily = PlusJakartaSans,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      lineHeight = 15.5.sp
    )
  }
}

/**
 * Dedicated Minimalist & Elegant Scanning View — zero visual noise, calm centered 3D orb,
 * single smooth-transitioning status line, hairline liquid-light shimmer, and understated cancel pill.
 */
@Composable
private fun ScanningBeranda(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onOpenBrowser: () -> Unit,
  onOpenAccountTab: () -> Unit,
  onStopJob: () -> Unit
) {
  val foundCount = state.stats.totalScanned

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp)
      .padding(top = 14.dp, bottom = 112.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Clean minimal top header matching Beranda
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        UnreelLogoMark(size = 28.dp, showBadgeBg = false)
        Spacer(Modifier.width(9.dp))
        Text(
          text = "unreel",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 21.sp,
          letterSpacing = (-0.6).sp
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (canOpenBrowser) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(GlassCard)
              .border(1.dp, GlassBorder, CircleShape)
              .clickable(onClick = onOpenBrowser),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = "Browser TikTok",
              tint = InkSoft,
              modifier = Modifier.size(18.dp)
            )
          }
        }
        Row(
          modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(GlassCard)
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(onClick = onOpenAccountTab)
            .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(if (state.authState == AuthState.LOGGED_IN) NeonMint else OrchidGlow)
          )
          Spacer(Modifier.width(7.dp))
          Text(
            text = if (state.authState == AuthState.DEMO_MODE) "Simulasi" else "@${state.account?.username ?: "tiktok"}",
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Spacer(Modifier.weight(1f))

    // Calm centerpiece 3D orb with whisper-thin specular orbital sweep
    Unreel3DHeroOrb(
      displayNumber = if (foundCount > 0) foundCount else null,
      caption = if (foundCount > 0) "repost ditemukan" else "memindai",
      isAnimating = true,
      size = 224.dp
    )

    Spacer(Modifier.height(32.dp))

    // Clean, understated centered typography
    Text(
      text = "Memindai repost",
      color = InkPure,
      fontFamily = PlusJakartaSans,
      fontWeight = FontWeight.Bold,
      fontSize = 23.sp,
      letterSpacing = (-0.6).sp,
      textAlign = TextAlign.Center
    )

    Spacer(Modifier.height(8.dp))

    AnimatedContent(
      targetState = state.stats.currentStep.ifBlank { "Menghubungkan ke akun TikTok..." },
      transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
      label = "scanStepFade"
    ) { stepText ->
      Text(
        text = stepText,
        color = InkSoft,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 12.dp)
      )
    }

    Spacer(Modifier.height(22.dp))

    // Whisper-thin liquid-light shimmer bar (zero tacky equalizer bars)
    MinimalShimmerBar(
      progress = null,
      active = true,
      height = 2.5.dp,
      modifier = Modifier.width(148.dp)
    )

    Spacer(Modifier.weight(1.2f))

    // Single quiet, refined cancel pill
    DarkGlassPillButton(
      text = "Batalkan",
      textColor = InkSoft,
      height = 48.dp,
      onClick = onStopJob,
      modifier = Modifier.width(180.dp)
    )
  }
}

@Composable
private fun LiveDeletingBeranda(
  state: SweepUiState,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit
) {
  val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
  val total = state.stats.totalScanned.coerceAtLeast(1)
  val cleaned = (state.stats.deleted + state.stats.dryRunCount).coerceAtLeast(0)
  val remaining = state.stats.remaining.coerceAtLeast(0)
  val progress = ((total - remaining).coerceAtLeast(0).toFloat() / total.toFloat()).coerceIn(0f, 1f)
  val progressPct = (progress * 100f).toInt().coerceIn(0, 100)

  val activeItem = state.items.firstOrNull { it.id == state.stats.activeRemovingId }
  val feedItems = remember(state.recentlyCleaned, activeItem) {
    buildList {
      if (activeItem != null && state.recentlyCleaned.none { it.id == activeItem.id }) {
        add(activeItem)
      }
      addAll(state.recentlyCleaned)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp)
      .padding(top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Live Status Top Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(if (isPaused) WarmAmberSoft else VioletSoft)
          .border(1.dp, if (isPaused) WarmAmber.copy(alpha = 0.45f) else GlassVioletRim, CircleShape)
          .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(if (isPaused) WarmAmber else NeonMint)
        )
        Spacer(Modifier.width(7.dp))
        Text(
          text = if (isPaused) "Proses Dijeda" else "Turbo Engine Aktif",
          color = if (isPaused) WarmAmber else InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp
        )
      }

      Text(
        text = "$progressPct%",
        color = OrchidGlow,
        style = TextStyle(
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 14.sp,
          fontFeatureSettings = "tnum"
        )
      )
    }

    // Live Countdown 3D Purple Orb wrapped in neon progress ring
    Unreel3DHeroOrb(
      displayNumber = remaining,
      caption = if (isPaused) "dijeda" else "repost tersisa",
      isAnimating = !isPaused,
      progressFraction = progress,
      size = 186.dp
    )

    // Current live step text + sleek determinate hairline progress bar
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = state.stats.currentStep,
        color = InkPure,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      MinimalShimmerBar(
        progress = progress,
        active = !isPaused,
        height = 3.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
      )
    }

    // 3-Column Frosted Glass Live Telemetry Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(GlassCard)
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
          shape = RoundedCornerShape(18.dp)
        )
        .padding(vertical = 11.dp, horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      LiveMetricCell("Terhapus", formatCountDisplay(cleaned), NeonMint, Modifier.weight(1f))
      Box(Modifier.width(1.dp).height(26.dp).background(GlassBorder))
      LiveMetricCell("Tersisa", formatCountDisplay(remaining), OrchidGlow, Modifier.weight(1f))
      Box(Modifier.width(1.dp).height(26.dp).background(GlassBorder))
      LiveMetricCell(
        label = if (state.stats.failed > 0) "Tertunda" else "Total",
        value = formatCountDisplay(if (state.stats.failed > 0) state.stats.failed else total),
        valueColor = if (state.stats.failed > 0) WarmAmber else InkPure,
        modifier = Modifier.weight(1f)
      )
    }

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(WarmAmberSoft)
          .border(1.dp, WarmAmber.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(19.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = state.safetyAlert?.message ?: "Verifikasi TikTok diperlukan.",
            color = Color(0xFFFDE68A),
            fontFamily = PlusJakartaSans,
            fontSize = 12.sp
          )
        }
        Spacer(Modifier.width(8.dp))
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(WarmAmber)
            .clickable(onClick = onOpenBrowser)
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Buka", color = ObsidianBlack, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }

    // Pause / Resume + Stop Controls
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (isPaused) {
        VioletPillButton(
          text = "Lanjutkan",
          onClick = onPauseResume,
          height = 48.dp,
          modifier = Modifier.weight(1f),
          leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        )
      } else {
        DarkGlassPillButton(
          text = "Jeda",
          onClick = onPauseResume,
          height = 48.dp,
          modifier = Modifier.weight(1f),
          leadingIcon = { Icon(Icons.Rounded.Pause, null, tint = InkPure, modifier = Modifier.size(18.dp)) }
        )
      }
      DarkGlassPillButton(
        text = "Berhenti",
        textColor = RoseDanger,
        borderColor = RoseDanger.copy(alpha = 0.50f),
        onClick = onStopJob,
        height = 48.dp,
        modifier = Modifier.weight(0.82f),
        leadingIcon = { Icon(Icons.Rounded.Stop, null, tint = RoseDanger, modifier = Modifier.size(18.dp)) }
      )
    }

    // Live Deletion Activity Feed
    if (feedItems.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Riwayat penghapusan langsung",
          color = InkMuted,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.5.sp
        )
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 8.dp)
    ) {
      items(feedItems, key = { it.id }) { item ->
        RepostListCard(
          item = item,
          selected = false,
          showCheckbox = false,
          isActiveRemoving = item.id == state.stats.activeRemovingId,
          onClick = {},
          modifier = Modifier.animateItem()
        )
      }
    }
  }
}

@Composable
private fun LiveMetricCell(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp)
  ) {
    Text(
      text = value,
      color = valueColor,
      style = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        fontFeatureSettings = "tnum"
      )
    )
    Text(
      text = label,
      color = InkMuted,
      fontFamily = PlusJakartaSans,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp
    )
  }
}

/* ==================== SCREEN 2: DAFTAR REPOST ==================== */

@Composable
private fun DaftarRepostScreen(
  state: SweepUiState,
  deselectedIds: Set<String>,
  onToggleSelect: (String) -> Unit,
  onToggleAll: (Boolean) -> Unit,
  onDeleteSelected: (List<String>) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var searchFocused by remember { mutableStateOf(false) }
  var filterIdx by remember { mutableIntStateOf(0) } // 0=Semua, 1=Tersisa, 2=Terhapus, 3=Gagal

  val queuedItems = remember(state.items) { state.items.filter { it.status == RepostStatus.QUEUED } }
  val deletedItems = remember(state.items) {
    state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
  }
  val failedItems = remember(state.items) { state.items.filter { it.status == RepostStatus.FAILED } }

  val selectedQueuedIds = remember(queuedItems, deselectedIds) {
    queuedItems.filterNot { deselectedIds.contains(it.id) }.map { it.id }
  }
  val allQueuedSelected = queuedItems.isNotEmpty() && selectedQueuedIds.size == queuedItems.size

  val filtered = remember(state.items, query, filterIdx) {
    val byStatus = when (filterIdx) {
      1 -> queuedItems
      2 -> deletedItems
      3 -> failedItems
      else -> state.items
    }
    val q = query.trim().lowercase()
    if (q.isEmpty()) byStatus else byStatus.filter {
      it.author.lowercase().contains(q) || it.description.lowercase().contains(q) || it.id.contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp)
      .padding(top = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Header Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Daftar repost",
        color = InkPure,
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        letterSpacing = (-0.7).sp
      )
      if (state.items.isNotEmpty()) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(GlassCard)
            .border(1.dp, GlassBorder, CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
          Text(
            text = "${formatCountDisplay(state.items.size)} total",
            color = InkSoft,
            style = TextStyle(
              fontFamily = PlusJakartaSans,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.5.sp,
              fontFeatureSettings = "tnum"
            )
          )
        }
      }
    }

    // Vibrant Glowing Royal-Violet Summary Banner Card
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(
          elevation = 14.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = VioletPrimary.copy(alpha = 0.40f),
          spotColor = VioletBright.copy(alpha = 0.45f)
        )
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.horizontalGradient(listOf(Color(0xFF7C3AED), VioletBright, Color(0xFF5B21B6)))
        )
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(Color(0x52FFFFFF), Color(0x14FFFFFF))),
          shape = RoundedCornerShape(22.dp)
        )
        .padding(horizontal = 18.dp, vertical = 15.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = formatCountDisplay(selectedQueuedIds.size),
          color = Color.White,
          style = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp,
            letterSpacing = (-1.0).sp,
            fontFeatureSettings = "tnum"
          )
        )
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "repost dipilih",
            color = Color.White,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
          )
          Text(
            text = when (state.authState) {
              AuthState.DEMO_MODE -> "Data simulasi"
              AuthState.LOGGED_IN -> "@${state.account?.username ?: "tiktok"}"
              else -> "Belum ada data"
            },
            color = Color.White.copy(alpha = 0.78f),
            fontFamily = PlusJakartaSans,
            fontSize = 12.sp
          )
        }
      }

      if (queuedItems.isNotEmpty()) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x36000000))
            .border(1.dp, Color(0x30FFFFFF), CircleShape)
            .clickable { onToggleAll(!allQueuedSelected) }
            .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
          Text(
            text = if (allQueuedSelected) "Batal pilih" else "Pilih semua",
            color = Color.White,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp
          )
        }
      }
    }

    // Custom Sleek Obsidian Glass Search Pill
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(CircleShape)
        .background(if (searchFocused) Color(0xE618122E) else Color(0xCC120D22))
        .border(
          width = 1.dp,
          color = if (searchFocused) OrchidGlow.copy(alpha = 0.75f) else GlassBorder,
          shape = CircleShape
        )
        .padding(horizontal = 15.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = null,
        tint = if (searchFocused) OrchidGlow else InkMuted,
        modifier = Modifier.size(18.dp)
      )
      Spacer(Modifier.width(10.dp))
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart
      ) {
        if (query.isEmpty()) {
          Text(
            text = "Cari kreator atau caption...",
            color = InkMuted,
            fontFamily = PlusJakartaSans,
            fontSize = 13.5.sp
          )
        }
        BasicTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          cursorBrush = SolidColor(OrchidGlow),
          textStyle = TextStyle(
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
          ),
          modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { searchFocused = it.isFocused }
        )
      }
      if (query.isNotEmpty()) {
        Spacer(Modifier.width(8.dp))
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(0x28FFFFFF))
            .clickable { query = "" },
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = InkPure, modifier = Modifier.size(13.dp))
        }
      }
    }

    // 4 Rounded Pill Filter Tabs with compact counts
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      val tabs = listOf(
        "Semua" to state.items.size,
        "Tersisa" to queuedItems.size,
        "Terhapus" to deletedItems.size,
        "Gagal" to failedItems.size
      )
      tabs.forEachIndexed { idx, (label, count) ->
        val active = idx == filterIdx
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(CircleShape)
            .background(
              if (active) Brush.horizontalGradient(listOf(VioletDeep, VioletPrimary))
              else Brush.horizontalGradient(listOf(Color(0xBF140F26), Color(0xBF140F26)))
            )
            .border(
              width = 1.dp,
              color = if (active) Color(0x4DFFFFFF) else GlassBorder,
              shape = CircleShape
            )
            .clickable { filterIdx = idx }
            .padding(vertical = 8.dp, horizontal = 4.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = if (count > 0 && state.items.isNotEmpty()) "$label $count" else label,
            color = if (active) Color.White else InkSoft,
            style = TextStyle(
              fontFamily = PlusJakartaSans,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              fontSize = 11.5.sp,
              fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    // Selectable Video List
    if (filtered.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(GlassCard)
          .border(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
            shape = RoundedCornerShape(22.dp)
          )
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Mini3DPurpleOrb(size = 44.dp)
          Text(
            text = when {
              state.items.isEmpty() -> "Belum ada data repost"
              query.isNotBlank() -> "Pencarian tidak ditemukan"
              else -> "Tidak ada repost di kategori ini"
            },
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
            textAlign = TextAlign.Center
          )
          Text(
            text = when {
              state.items.isEmpty() -> "Pindai akunmu terlebih dulu di tab Beranda."
              query.isNotBlank() -> "Coba kata kunci kreator atau caption lain."
              else -> "Semua video pada tab filter ini sudah kosong."
            },
            color = InkSoft,
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(bottom = 4.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          val isQueued = item.status == RepostStatus.QUEUED
          val isChecked = isQueued && !deselectedIds.contains(item.id)
          RepostListCard(
            item = item,
            selected = isChecked,
            showCheckbox = isQueued,
            isActiveRemoving = item.id == state.stats.activeRemovingId,
            onClick = { if (isQueued) onToggleSelect(item.id) }
          )
        }
      }
    }

    // Bottom Delete Selected CTA (or Retry Failed if only failed items remain)
    if (selectedQueuedIds.isNotEmpty()) {
      VioletPillButton(
        text = "Hapus ${formatCountDisplay(selectedQueuedIds.size)} repost",
        onClick = {
          val arg = if (allQueuedSelected) emptyList() else selectedQueuedIds
          onDeleteSelected(arg)
        },
        leadingIcon = {
          Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
      )
    } else if (failedItems.isNotEmpty()) {
      VioletPillButton(
        text = "Coba hapus ulang ${formatCountDisplay(failedItems.size)} yang gagal",
        onClick = { onDeleteSelected(failedItems.map { it.id }) },
        leadingIcon = {
          Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
      )
    }
  }
}

@Composable
private fun RepostListCard(
  item: RepostRecord,
  selected: Boolean,
  showCheckbox: Boolean,
  isActiveRemoving: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isDone = item.status == RepostStatus.DELETED || item.status == RepostStatus.DRY_RUN
  val isFailed = item.status == RepostStatus.FAILED
  val shape = RoundedCornerShape(20.dp)

  val borderColor by animateColorAsState(
    targetValue = when {
      isActiveRemoving -> MagentaSpark
      selected -> GlassVioletRim
      isFailed -> RoseDanger.copy(alpha = 0.40f)
      else -> GlassBorder
    },
    animationSpec = tween(160),
    label = "cardBorder"
  )
  val checkFill by animateColorAsState(
    targetValue = if (selected) VioletPrimary else Color.Transparent,
    animationSpec = tween(150),
    label = "checkBg"
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(
        if (isActiveRemoving) Color(0xE6221640)
        else Color(0xCC130E24)
      )
      .border(1.dp, borderColor, shape)
      .clickable(enabled = showCheckbox, onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // 50dp Rounded Glossy Thumbnail Frame
    Box(
      modifier = Modifier
        .size(50.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          Brush.linearGradient(listOf(VioletBright, Color(0xFF3B1278)))
        )
        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center
    ) {
      if (item.thumbnailUrl.startsWith("http")) {
        AsyncImage(
          model = item.thumbnailUrl,
          contentDescription = item.author,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      } else {
        Mini3DPurpleOrb(size = 50.dp)
      }
    }

    Spacer(Modifier.width(12.dp))

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = "@${item.author.removePrefix("@").ifEmpty { item.id }}",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false)
        )
        val meta = buildList {
          if (item.views.isNotBlank()) add(item.views)
          if (item.year.isNotBlank()) add(item.year)
        }.joinToString(" · ")
        if (meta.isNotEmpty()) {
          Text(
            text = meta,
            color = InkMuted,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            maxLines = 1
          )
        }
      }

      Text(
        text = when {
          isActiveRemoving -> "Menghapus repost..."
          isFailed && item.errorNote.isNotBlank() -> item.errorNote
          else -> item.description.ifEmpty { "Video Repost TikTok" }
        },
        color = when {
          isActiveRemoving -> OrchidGlow
          isFailed -> RoseDanger.copy(alpha = 0.90f)
          else -> InkSoft
        },
        fontFamily = PlusJakartaSans,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(Modifier.width(10.dp))

    when {
      isActiveRemoving -> {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp, color = OrchidGlow)
      }
      showCheckbox -> {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(checkFill)
            .border(1.5.dp, if (selected) OrchidGlow else GlassBorder, RoundedCornerShape(8.dp)),
          contentAlignment = Alignment.Center
        ) {
          if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
          }
        }
      }
      isDone -> {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(NeonMint),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(15.dp))
        }
      }
      isFailed -> {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(RoseDangerSoft)
            .border(1.dp, RoseDanger.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
          Text(
            text = "Gagal",
            color = RoseDanger,
            fontFamily = PlusJakartaSans,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

/* ==================== SCREEN 3: AKUN ==================== */

@Composable
private fun AkunScreen(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit,
  onClearLogs: () -> Unit
) {
  val uriHandler = LocalUriHandler.current
  var expandAllLogs by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .padding(top = 16.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Text(
      text = "Akun",
      color = InkPure,
      fontFamily = PlusJakartaSans,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 26.sp,
      letterSpacing = (-0.7).sp
    )

    // 1. Account Profile Card (Real TikTok Avatar + Status Pill + Mini Stats + Clean Actions)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(GlassCard)
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
          shape = RoundedCornerShape(24.dp)
        )
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        val acc = state.account
        val avatarUrl = acc?.avatarUrl?.takeIf { it.startsWith("http") }
        Box(
          modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .border(
              width = 1.5.dp,
              brush = Brush.linearGradient(listOf(OrchidGlow, VioletDeep)),
              shape = CircleShape
            )
            .padding(2.dp),
          contentAlignment = Alignment.Center
        ) {
          if (isConnected && avatarUrl != null) {
            AsyncImage(
              model = avatarUrl,
              contentDescription = acc.username,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
          } else {
            Mini3DPurpleOrb(
              size = 50.dp,
              label = if (isConnected) (acc?.username ?: "U").take(2).uppercase() else null
            )
          }
        }

        Spacer(Modifier.width(14.dp))

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = if (isConnected) "@${state.account?.username ?: "tiktok_user"}" else "Belum terhubung",
              color = InkPure,
              fontFamily = PlusJakartaSans,
              fontWeight = FontWeight.Bold,
              fontSize = 16.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            if (isConnected) {
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (state.authState == AuthState.LOGGED_IN) NeonMintSoft else VioletSoft)
                  .padding(horizontal = 8.dp, vertical = 2.dp)
              ) {
                Text(
                  text = if (state.authState == AuthState.LOGGED_IN) "Aktif" else "Demo",
                  color = if (state.authState == AuthState.LOGGED_IN) NeonMint else OrchidGlow,
                  fontFamily = PlusJakartaSans,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                )
              }
            }
          }
          Text(
            text = when (state.authState) {
              AuthState.LOGGED_IN -> state.account?.nickname?.takeIf { it.isNotBlank() } ?: "Terhubung · siap pindai & hapus repost"
              AuthState.DEMO_MODE -> "Mode simulasi aktif di perangkat"
              else -> "Hubungkan akun TikTok untuk memindai repost"
            },
            color = InkSoft,
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (isConnected) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x990A0714))
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 11.dp, horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          LiveMetricCell(
            label = "Total dibersihkan",
            value = formatCountDisplay(state.stats.totalCleanedAllTime),
            valueColor = NeonMint,
            modifier = Modifier.weight(1f)
          )
          Box(Modifier.width(1.dp).height(26.dp).background(GlassBorder))
          LiveMetricCell(
            label = "Tersisa sesi ini",
            value = formatCountDisplay(state.stats.remaining + state.stats.failed),
            valueColor = OrchidGlow,
            modifier = Modifier.weight(1f)
          )
        }
      }

      if (!isConnected) {
        VioletPillButton(
          text = "Hubungkan akun TikTok",
          onClick = onConnectClick
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (state.authState == AuthState.LOGGED_IN) {
            DarkGlassPillButton(
              text = "Buka Browser TikTok",
              onClick = onOpenBrowser,
              leadingIcon = { Icon(Icons.Rounded.Language, null, tint = OrchidGlow, modifier = Modifier.size(17.dp)) }
            )
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .clip(CircleShape)
              .background(RoseDangerSoft)
              .border(1.dp, RoseDanger.copy(alpha = 0.42f), CircleShape)
              .clickable(onClick = onRequestLogout),
            contentAlignment = Alignment.Center
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Log Out & Hapus Sesi",
                color = RoseDanger,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
              )
            }
          }
        }
      }
    }

    // 2. Log Aktivitas Card (Compact Console with Expand Toggle)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(GlassCard)
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
          shape = RoundedCornerShape(24.dp)
        )
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Log aktivitas",
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp
          )
          if (state.logs.isNotEmpty()) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(VioletSoft)
                .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
              Text(
                text = state.logs.size.toString(),
                color = OrchidGlow,
                style = TextStyle(
                  fontFamily = PlusJakartaSans,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.5.sp,
                  fontFeatureSettings = "tnum"
                )
              )
            }
          }
        }
        if (state.logs.isNotEmpty()) {
          TextButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
            Text(
              text = "Bersihkan",
              color = OrchidGlow,
              fontFamily = PlusJakartaSans,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      if (state.logs.isEmpty()) {
        Text(
          text = "Belum ada aktivitas. Hasil pindai dan hapus akan tercatat di sini.",
          color = InkSoft,
          fontFamily = PlusJakartaSans,
          fontSize = 12.5.sp,
          lineHeight = 18.sp
        )
      } else {
        val visibleLimit = if (expandAllLogs) 25 else 6
        val displayLogs = state.logs.takeLast(visibleLimit).asReversed()
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xA6080612))
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 4.dp)
        ) {
          displayLogs.forEachIndexed { idx, entry ->
            GlassLogRow(entry)
            if (idx < displayLogs.lastIndex) {
              HorizontalDivider(
                color = Color(0x12FFFFFF),
                modifier = Modifier.padding(horizontal = 12.dp)
              )
            }
          }
        }
        if (state.logs.size > 6) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(CircleShape)
              .background(Color(0x80130E24))
              .border(1.dp, GlassBorder, CircleShape)
              .clickable { expandAllLogs = !expandAllLogs }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = if (expandAllLogs) "Tampilkan ringkas" else "Lihat log lebih banyak (${state.logs.size})",
              color = InkSoft,
              fontFamily = PlusJakartaSans,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.5.sp
            )
          }
        }
      }
    }

    // 3. Tentang Unreel Card (zrfkyyy + GitHub profile link)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(GlassCard)
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF))),
          shape = RoundedCornerShape(24.dp)
        )
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        UnreelLogoMark(size = 28.dp, showBadgeBg = true)
        Spacer(Modifier.width(10.dp))
        Text(
          text = "Tentang Unreel",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp
        )
      }

      AboutKeyValueRow("Versi", "1.0-trial")
      HorizontalDivider(color = GlassBorder)
      AboutKeyValueRow("Developer", "zrfkyyy")
      HorizontalDivider(color = GlassBorder)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .clickable { uriHandler.openUri("https://github.com/rfkyrhmnz") }
          .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("GitHub", color = InkSoft, fontFamily = PlusJakartaSans, fontSize = 13.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "rfkyrhmnz",
            color = OrchidGlow,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
          )
          Spacer(Modifier.width(5.dp))
          Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Buka GitHub", tint = OrchidGlow, modifier = Modifier.size(14.dp))
        }
      }
    }

    // Subtle Privacy Trust Footer
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Icon(Icons.Rounded.Lock, contentDescription = null, tint = InkMuted, modifier = Modifier.size(13.dp))
      Spacer(Modifier.width(6.dp))
      Text(
        text = "Semua data diproses lokal di perangkatmu.",
        color = InkMuted,
        fontFamily = PlusJakartaSans,
        fontSize = 12.sp
      )
    }
  }
}

@Composable
private fun AboutKeyValueRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, color = InkSoft, fontFamily = PlusJakartaSans, fontSize = 13.5.sp)
    Text(value, color = InkPure, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
  }
}

@Composable
private fun GlassLogRow(entry: LogEntry) {
  val accent = when (entry.level) {
    LogLevel.INFO -> InkMuted
    LogLevel.SCAN -> OrchidGlow
    LogLevel.SUCCESS -> NeonMint
    LogLevel.WAIT -> VioletPrimary
    LogLevel.WARN -> WarmAmber
    LogLevel.ERROR -> RoseDanger
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .padding(top = 5.dp)
        .size(6.dp)
        .clip(CircleShape)
        .background(accent)
    )
    Spacer(Modifier.width(9.dp))
    Text(
      text = entry.timestamp,
      color = InkMuted,
      style = TextStyle(
        fontFamily = PlusJakartaSans,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
      ),
      modifier = Modifier.padding(top = 1.dp)
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = entry.message,
      color = InkPure,
      fontFamily = PlusJakartaSans,
      fontSize = 11.5.sp,
      lineHeight = 16.5.sp,
      modifier = Modifier.weight(1f)
    )
  }
}
