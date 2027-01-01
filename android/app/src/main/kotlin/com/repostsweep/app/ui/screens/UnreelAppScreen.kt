package com.repostsweep.app.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.GlassFeatureTile
import com.repostsweep.app.ui.components.KineticMotionWaveform
import com.repostsweep.app.ui.components.LiveScanStatusBanner
import com.repostsweep.app.ui.components.MotionCountdownDeck
import com.repostsweep.app.ui.components.MotionPlasmaOrb
import com.repostsweep.app.ui.components.RollingMetricNumber
import com.repostsweep.app.ui.components.UnreelLogoMark
import com.repostsweep.app.ui.components.VioletMotionBackdrop
import com.repostsweep.app.ui.components.VioletMotionButton
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCard
import com.repostsweep.app.ui.theme.GlassCardSolid
import com.repostsweep.app.ui.theme.GlassDock
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.GlassVioletRim
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.InkSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.NeonMintSoft
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.RoseDanger
import com.repostsweep.app.ui.theme.RoseDangerSoft
import com.repostsweep.app.ui.theme.TileAmethyst
import com.repostsweep.app.ui.theme.TileMidnightViolet
import com.repostsweep.app.ui.theme.TileObsidianIndigo
import com.repostsweep.app.ui.theme.TilePlum
import com.repostsweep.app.ui.theme.VioletDeep
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.VioletSoft
import com.repostsweep.app.ui.theme.WarmAmber
import com.repostsweep.app.ui.theme.WarmAmberSoft

private enum class UnreelTab(val label: String, val icon: ImageVector) {
  HOME("Beranda", Icons.Rounded.Home),
  LIST("Daftar", Icons.Rounded.VideoLibrary),
  ACCOUNT("Akun", Icons.Rounded.Person)
}

/**
 * Unreel v5.0 — Obsidian Pitch-Black & Luminous Purple Motion-Graphics UI
 * with Editorial Hero Typography, 2x2 Frosted Glass Bento Grid, and Floating Plasma Dock.
 */
@Composable
fun UnreelAppScreen(
  state: SweepUiState,
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onStartDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onLogout: () -> Unit,
  onDismissCleanAlert: () -> Unit,
  onClearLogs: () -> Unit,
  onExportCsv: (Boolean) -> Unit,
  onExportJson: (Boolean) -> Unit
) {
  var selectedTab by remember { mutableStateOf(UnreelTab.HOME) }
  var showConnectSheet by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  val isConnected = state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE
  val isLiveEngine = state.mode == EngineMode.SCANNING ||
    state.mode == EngineMode.CHECKING_LOGIN ||
    state.mode == EngineMode.DELETING

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBlack)
  ) {
    // 60fps Luminous Royal-Purple Top Mesh + Flowing Motion Ribbons fading into Pitch Black
    VioletMotionBackdrop(activeMode = isLiveEngine)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      // Minimal Luxury Top Bar (Circular Glass Brand Button Left + Vibrant Status Pill Right)
      UnreelTopBar(
        state = state,
        isConnected = isConnected,
        onBrandClick = { selectedTab = UnreelTab.HOME },
        onAccountPillClick = {
          if (isConnected) selectedTab = UnreelTab.ACCOUNT else showConnectSheet = true
        },
        onOpenBrowser = onOpenBrowser
      )

      // Tab Content Canvas
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
          label = "tabSwitch"
        ) { tab ->
          when (tab) {
            UnreelTab.HOME -> HomeMotionTab(
              state = state,
              isConnected = isConnected,
              onConnectClick = { showConnectSheet = true },
              onSelectLoginMethod = onSelectLoginMethod,
              onEnterDemoMode = onEnterDemoMode,
              onStartScan = onStartScan,
              onStartDeleteAll = onStartDeleteAll,
              onPauseResume = onPauseResume,
              onStopJob = onStopJob,
              onOpenBrowser = onOpenBrowser,
              onOpenListTab = { selectedTab = UnreelTab.LIST },
              onOpenAccountTab = { selectedTab = UnreelTab.ACCOUNT },
              onExportCsv = onExportCsv,
              onExportJson = onExportJson
            )

            UnreelTab.LIST -> RepostDirectoryTab(
              state = state,
              onExportCsv = onExportCsv,
              onExportJson = onExportJson
            )

            UnreelTab.ACCOUNT -> AccountAboutTab(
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

    // Floating Frosted-Glass Plasma Command Dock at Bottom
    FloatingPlasmaDock(
      selectedTab = selectedTab,
      isLiveEngine = isLiveEngine,
      repostCount = state.items.size,
      onSelectTab = { selectedTab = it },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 12.dp)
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

/* ==================== LUXURY TOP BAR & FLOATING PLASMA DOCK ==================== */

@Composable
private fun UnreelTopBar(
  state: SweepUiState,
  isConnected: Boolean,
  onBrandClick: () -> Unit,
  onAccountPillClick: () -> Unit,
  onOpenBrowser: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    // Left: Circular Glass Brand Pill
    Row(
      modifier = Modifier
        .clip(CircleShape)
        .background(Color(0x33000000))
        .border(1.dp, GlassBorder, CircleShape)
        .clickable(onClick = onBrandClick)
        .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      UnreelLogoMark(size = 30.dp, showBadgeBg = true)
      Spacer(Modifier.width(8.dp))
      Text(
        text = "Unreel",
        color = InkPure,
        fontSize = 17.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp
      )
    }

    // Right: Browser shortcut + Glowing Gradient Status Pill
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (state.authState == AuthState.LOGGED_IN) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0x40050508))
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(onClick = onOpenBrowser),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = "Buka Browser TikTok",
            tint = InkPure,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(
            if (!isConnected) Brush.horizontalGradient(listOf(VioletPrimary, MagentaSpark))
            else Brush.horizontalGradient(listOf(Color(0x550D0B18), Color(0x55191230)))
          )
          .border(1.dp, if (!isConnected) Color(0x55FFFFFF) else GlassBorder, CircleShape)
          .clickable(onClick = onAccountPillClick)
          .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(
              when (state.authState) {
                AuthState.LOGGED_IN -> NeonMint
                AuthState.DEMO_MODE -> OrchidGlow
                else -> Color.White
              }
            )
        )
        Spacer(Modifier.width(7.dp))
        Text(
          text = when (state.authState) {
            AuthState.LOGGED_IN -> "@${state.account?.username ?: "tiktok"}".take(16)
            AuthState.DEMO_MODE -> "Mode Demo"
            else -> "Hubungkan"
          },
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          maxLines = 1
        )
      }
    }
  }
}

@Composable
private fun FloatingPlasmaDock(
  selectedTab: UnreelTab,
  isLiveEngine: Boolean,
  repostCount: Int,
  onSelectTab: (UnreelTab) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(99.dp))
      .background(GlassDock)
      .border(1.dp, GlassBorder, RoundedCornerShape(99.dp))
      .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    // Signature spinning glowing Purple Plasma Orb on the left of the floating command bar
    MotionPlasmaOrb(active = isLiveEngine, size = 32.dp)

    Spacer(Modifier.width(2.dp))

    UnreelTab.entries.forEach { tab ->
      val active = tab == selectedTab
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(99.dp))
          .background(
            if (active) Brush.horizontalGradient(listOf(VioletDeep, VioletPrimary))
            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
          )
          .clickable { onSelectTab(tab) }
          .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = tab.icon,
          contentDescription = tab.label,
          tint = if (active) Color.White else InkSoft,
          modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = if (tab == UnreelTab.LIST && repostCount > 0) "${tab.label} ($repostCount)" else tab.label,
          color = if (active) Color.White else InkSoft,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          fontSize = 11.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

/* ==================== TAB 1: BERANDA (EDITORIAL HERO + 2x2 GLASS BENTO) ==================== */

@Composable
private fun HomeMotionTab(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onStartDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onOpenListTab: () -> Unit,
  onOpenAccountTab: () -> Unit,
  onExportCsv: (Boolean) -> Unit,
  onExportJson: (Boolean) -> Unit
) {
  val isScanning = state.mode == EngineMode.SCANNING || state.mode == EngineMode.CHECKING_LOGIN
  val isDeleting = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED
  val isCompleted = state.mode == EngineMode.COMPLETED
  val canOpenBrowser = state.authState == AuthState.LOGGED_IN

  if (isDeleting) {
    LiveDeletingView(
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
      .padding(horizontal = 20.dp)
      .padding(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    when {
      !isConnected -> GuestEditorialHome(
        onConnectClick = onConnectClick,
        onQuickQrLogin = { onSelectLoginMethod(LoginMethod.QR_CODE) },
        onEnterDemoMode = onEnterDemoMode,
        onOpenAccountTab = onOpenAccountTab
      )

      isScanning -> ScanningLiveMotionView(
        state = state,
        canOpenBrowser = canOpenBrowser,
        onOpenBrowser = onOpenBrowser,
        onStopJob = onStopJob
      )

      isCompleted -> CompletedMotionView(
        state = state,
        onStartScan = onStartScan,
        onExportCsv = { onExportCsv(true) },
        onExportJson = { onExportJson(true) }
      )

      state.hasCompletedScan && state.items.isNotEmpty() -> ScanReadyMotionView(
        state = state,
        canOpenBrowser = canOpenBrowser,
        onStartDeleteAll = onStartDeleteAll,
        onStartScan = onStartScan,
        onOpenBrowser = onOpenBrowser,
        onViewAllItems = onOpenListTab
      )

      else -> ConnectedEditorialHome(
        state = state,
        canOpenBrowser = canOpenBrowser,
        onStartScan = onStartScan,
        onOpenBrowser = onOpenBrowser,
        onOpenListTab = onOpenListTab,
        onOpenAccountTab = onOpenAccountTab
      )
    }
  }
}

@Composable
private fun GuestEditorialHome(
  onConnectClick: () -> Unit,
  onQuickQrLogin: () -> Unit,
  onEnterDemoMode: () -> Unit,
  onOpenAccountTab: () -> Unit
) {
  Spacer(Modifier.height(14.dp))

  // Bold Left-Aligned Editorial Greeting floating over the Luminous Purple Mesh
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "Halo,\nSiap bersihkan\nrepost TikTok?",
      color = InkPure,
      fontSize = 35.sp,
      fontWeight = FontWeight.ExtraBold,
      lineHeight = 41.sp,
      letterSpacing = (-1.1).sp
    )
    Text(
      text = "Login resmi via QR atau akun TikTok, scan jumlah repost, lalu sapu bersih otomatis hingga 0.",
      color = InkSoft,
      fontSize = 13.5.sp,
      lineHeight = 20.sp
    )
  }

  // Subtle ambient live waveform bar
  KineticMotionWaveform(active = false, height = 26.dp, modifier = Modifier.padding(vertical = 2.dp))

  // Primary Glowing Violet-Magenta Action Button
  VioletMotionButton(
    text = "Hubungkan Akun TikTok",
    colors = listOf(VioletDeep, VioletPrimary, MagentaSpark),
    onClick = onConnectClick,
    leadingIcon = {
      Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
  )

  Spacer(Modifier.height(2.dp))

  // Iconic 2x2 Frosted Obsidian Glass Bento Grid over Pitch Black
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassFeatureTile(
        icon = Icons.Rounded.QrCode2,
        title = "Login Kode QR",
        subtitle = "Scan QR tercepat",
        accentColor = OrchidGlow,
        onClick = onQuickQrLogin,
        modifier = Modifier.weight(1f)
      )
      GlassFeatureTile(
        icon = Icons.Rounded.Public,
        title = "Semua Opsi Login",
        subtitle = "Google, Email, HP",
        accentColor = VioletPrimary,
        onClick = onConnectClick,
        modifier = Modifier.weight(1f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassFeatureTile(
        icon = Icons.Rounded.AutoAwesome,
        title = "Simulasi 1K → 0",
        subtitle = "Coba animasi live",
        accentColor = MagentaSpark,
        onClick = onEnterDemoMode,
        modifier = Modifier.weight(1f)
      )
      GlassFeatureTile(
        icon = Icons.Rounded.Info,
        title = "Tentang Unreel",
        subtitle = "by zrfkyyy",
        accentColor = NeonMint,
        onClick = onOpenAccountTab,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun ConnectedEditorialHome(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onStartScan: () -> Unit,
  onOpenBrowser: () -> Unit,
  onOpenListTab: () -> Unit,
  onOpenAccountTab: () -> Unit
) {
  val isEmptyAfterScan = state.hasCompletedScan && state.items.isEmpty()
  val handle = state.account?.username ?: "tiktok"

  Spacer(Modifier.height(10.dp))

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = if (isEmptyAfterScan) "Semua Repost\nSudah Kosong." else "Halo @$handle,\nSiap sapu bersih\nsemua repost?",
      color = InkPure,
      fontSize = 33.sp,
      fontWeight = FontWeight.ExtraBold,
      lineHeight = 39.sp,
      letterSpacing = (-1.0).sp
    )
    Text(
      text = if (isEmptyAfterScan) {
        "Tidak ada repost terdeteksi di profil ini. Cek langsung di Browser TikTok atau lakukan scan ulang."
      } else {
        "Total dibersihkan: ${formatCountDisplay(state.stats.totalCleanedAllTime)} video · Otomatis tanpa jeda."
      },
      color = InkSoft,
      fontSize = 13.5.sp,
      lineHeight = 19.sp
    )
  }

  LiveScanStatusBanner(
    stepText = state.stats.currentStep,
    lastError = state.stats.lastError,
    isScanning = false,
    canOpenBrowser = canOpenBrowser,
    onOpenBrowser = onOpenBrowser,
    onRetryScan = onStartScan
  )

  KineticMotionWaveform(active = false, height = 24.dp)

  VioletMotionButton(
    text = if (isEmptyAfterScan) "Scan Ulang Repost" else "Scan Semua Repost",
    colors = listOf(VioletDeep, VioletPrimary, MagentaSpark),
    onClick = onStartScan,
    leadingIcon = {
      Icon(Icons.Rounded.Radar, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
  )

  // Iconic 2x2 Frosted Obsidian Glass Bento Grid
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassFeatureTile(
        icon = Icons.Rounded.Radar,
        title = "Scan Repost",
        subtitle = "Hitung total video",
        accentColor = OrchidGlow,
        onClick = onStartScan,
        modifier = Modifier.weight(1f)
      )
      GlassFeatureTile(
        icon = Icons.Rounded.Language,
        title = if (canOpenBrowser) "Buka TikTok" else "Mode Demo",
        subtitle = if (canOpenBrowser) "Lihat profil live" else "Simulasi aktif",
        accentColor = VioletPrimary,
        onClick = { if (canOpenBrowser) onOpenBrowser() else onStartScan() },
        modifier = Modifier.weight(1f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassFeatureTile(
        icon = Icons.Rounded.VideoLibrary,
        title = "Daftar Video",
        subtitle = "${formatCountDisplay(state.items.size)} item terdata",
        accentColor = MagentaSpark,
        onClick = onOpenListTab,
        modifier = Modifier.weight(1f)
      )
      GlassFeatureTile(
        icon = Icons.Rounded.Person,
        title = "Akun & About",
        subtitle = "Log Out · zrfkyyy",
        accentColor = NeonMint,
        onClick = onOpenAccountTab,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun ScanningLiveMotionView(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onOpenBrowser: () -> Unit,
  onStopJob: () -> Unit
) {
  Spacer(Modifier.height(6.dp))

  // Kinetic Scanning Glass Hero
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(Color(0xE01B1235), GlassCard)))
      .border(1.dp, GlassVioletRim, RoundedCornerShape(26.dp))
      .padding(22.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    MotionPlasmaOrb(active = true, size = 56.dp)
    RollingMetricNumber(
      value = state.stats.totalScanned,
      color = InkPure,
      fontSizeSp = 54
    )
    Text(
      text = "REPOST TERDETEKSI",
      color = OrchidGlow,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.8.sp
    )
    KineticMotionWaveform(active = true, height = 34.dp)
  }

  LiveScanStatusBanner(
    stepText = state.stats.currentStep,
    lastError = null,
    isScanning = true,
    canOpenBrowser = canOpenBrowser,
    onOpenBrowser = onOpenBrowser,
    onRetryScan = {}
  )

  if (state.items.isNotEmpty()) {
    VideoMosaicPreviewCard(
      items = state.items.take(6),
      totalCount = state.items.size,
      onViewAll = null
    )
  }

  OutlinedButton(
    onClick = onStopJob,
    modifier = Modifier
      .fillMaxWidth()
      .height(50.dp),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.6f))
  ) {
    Icon(Icons.Rounded.Stop, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Hentikan Scan", color = RoseDanger, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun ScanReadyMotionView(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onStartDeleteAll: () -> Unit,
  onStartScan: () -> Unit,
  onOpenBrowser: () -> Unit,
  onViewAllItems: () -> Unit
) {
  val targetCount = state.stats.remaining.coerceAtLeast(state.items.size)
  val eta = SweepLogic.formatDuration(SweepLogic.estimateRemainingSeconds(targetCount, state.settings))

  Spacer(Modifier.height(4.dp))

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(Color(0xE01C1338), GlassCard)))
      .border(1.dp, GlassVioletRim, RoundedCornerShape(26.dp))
      .padding(20.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(VioletSoft)
          .border(1.dp, OrchidGlow.copy(alpha = 0.4f), CircleShape)
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text("SCAN SELESAI", color = OrchidGlow, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
      }
      Text(
        text = "Estimasi ~$eta",
        color = InkSoft,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp
      )
    }

    Spacer(Modifier.height(14.dp))

    RollingMetricNumber(
      value = targetCount,
      color = InkPure,
      fontSizeSp = 58
    )
    Text(
      text = "TOTAL REPOST SIAP DIHAPUS",
      color = InkSoft,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.6.sp
    )
  }

  LiveScanStatusBanner(
    stepText = state.stats.currentStep,
    lastError = state.stats.lastError,
    isScanning = false,
    canOpenBrowser = canOpenBrowser,
    onOpenBrowser = onOpenBrowser,
    onRetryScan = onStartScan
  )

  VideoMosaicPreviewCard(
    items = state.items.take(6),
    totalCount = state.items.size,
    onViewAll = onViewAllItems
  )

  // 1-Tap Direct Full-Speed Delete All
  VioletMotionButton(
    text = "Delete All Reposts (${formatCountDisplay(targetCount)})",
    colors = listOf(VioletDeep, VioletPrimary, MagentaSpark),
    onClick = onStartDeleteAll,
    leadingIcon = {
      Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
    }
  )

  OutlinedButton(
    onClick = onStartScan,
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, GlassBorder)
  ) {
    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Scan Ulang", color = InkPure, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun VideoMosaicPreviewCard(
  items: List<RepostRecord>,
  totalCount: Int,
  onViewAll: (() -> Unit)?
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(GlassCard)
      .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Pratinjau Video (${formatCountDisplay(totalCount)})",
        color = InkPure,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp
      )
      if (onViewAll != null) {
        Text(
          text = "Lihat semua →",
          color = OrchidGlow,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          modifier = Modifier.clickable(onClick = onViewAll)
        )
      }
    }

    val rows = items.chunked(3)
    rows.forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        rowItems.forEachIndexed { idx, rec ->
          VideoMiniThumbTile(rec, idx, Modifier.weight(1f))
        }
        repeat(3 - rowItems.size) {
          Spacer(Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun VideoMiniThumbTile(
  item: RepostRecord,
  seed: Int,
  modifier: Modifier = Modifier
) {
  val palette = listOf(TileAmethyst, TilePlum, TileMidnightViolet, TileObsidianIndigo)
  val bg = palette[(item.id.hashCode().and(0x7FFFFFFF) + seed) % palette.size]

  Box(
    modifier = modifier
      .aspectRatio(0.76f)
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
  ) {
    if (item.thumbnailUrl.startsWith("http")) {
      AsyncImage(
        model = item.thumbnailUrl,
        contentDescription = item.author,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    } else {
      Text(
        text = item.author.removePrefix("@").take(2).uppercase().ifEmpty { "TT" },
        color = OrchidGlow,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        modifier = Modifier.align(Alignment.Center)
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9050508))))
        .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
      Text(
        text = "@${item.author.removePrefix("@").ifEmpty { "video" }}",
        color = Color.White,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun CompletedMotionView(
  state: SweepUiState,
  onStartScan: () -> Unit,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit
) {
  Spacer(Modifier.height(10.dp))

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(Color(0xE0132C26), GlassCard)))
      .border(1.dp, NeonMint.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(66.dp)
        .clip(CircleShape)
        .background(NeonMintSoft),
      contentAlignment = Alignment.Center
    ) {
      Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonMint, modifier = Modifier.size(38.dp))
    }
    Spacer(Modifier.height(14.dp))
    RollingMetricNumber(value = 0, color = NeonMint, fontSizeSp = 56)
    Text(
      text = "SEMUA REPOST SUDAH BERSIH!",
      color = NeonMint,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 13.sp,
      letterSpacing = 0.8.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "${formatCountDisplay((state.stats.deleted + state.stats.dryRunCount).coerceAtLeast(state.stats.totalScanned))} repost berhasil dihapus tanpa sisa.",
      color = InkSoft,
      fontSize = 13.sp,
      textAlign = TextAlign.Center
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    OutlinedButton(
      onClick = onExportCsv,
      modifier = Modifier.weight(1f).height(48.dp),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, GlassBorder)
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Export CSV", color = InkPure, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
    }
    OutlinedButton(
      onClick = onExportJson,
      modifier = Modifier.weight(1f).height(48.dp),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, GlassBorder)
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Export JSON", color = InkPure, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
    }
  }

  VioletMotionButton(
    text = "Scan Ulang Akun",
    colors = listOf(VioletDeep, VioletPrimary, MagentaSpark),
    onClick = onStartScan,
    leadingIcon = {
      Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
    }
  )
}

/* ==================== LIVE DELETING VIEW (1,000 -> 0) ==================== */

@Composable
private fun LiveDeletingView(
  state: SweepUiState,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit
) {
  val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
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
      .padding(horizontal = 18.dp)
      .padding(bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    MotionCountdownDeck(
      remaining = state.stats.remaining,
      total = state.stats.totalScanned,
      deleted = state.stats.deleted + state.stats.dryRunCount,
      failed = state.stats.failed,
      isPaused = isPaused,
      currentStep = state.stats.currentStep,
      settings = state.settings
    )

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(WarmAmberSoft)
          .border(1.dp, WarmAmber.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = state.safetyAlert?.message ?: "Verifikasi TikTok diperlukan.",
            color = Color(0xFFFDE68A),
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
          Text("Buka", color = ObsidianBlack, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Button(
        onClick = onPauseResume,
        modifier = Modifier.weight(1f).height(48.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isPaused) VioletPrimary else GlassElevated,
          contentColor = Color.White
        )
      ) {
        Icon(
          imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
          contentDescription = null,
          modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(if (isPaused) "Lanjutkan" else "Jeda", fontWeight = FontWeight.Bold)
      }

      OutlinedButton(
        onClick = onStopJob,
        modifier = Modifier.weight(0.75f).height(48.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.65f))
      ) {
        Icon(Icons.Rounded.Stop, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("Berhenti", color = RoseDanger, fontWeight = FontWeight.Bold)
      }
    }

    Text(
      text = "Aktivitas Penghapusan Live",
      color = InkSoft,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp
    )

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 12.dp)
    ) {
      items(feedItems, key = { it.id }) { record ->
        val isActive = record.id == state.stats.activeRemovingId
        AnimatedGlassVideoCard(
          item = record,
          isActiveRemoving = isActive,
          modifier = Modifier.animateItem()
        )
      }
    }
  }
}

@Composable
private fun AnimatedGlassVideoCard(
  item: RepostRecord,
  isActiveRemoving: Boolean,
  modifier: Modifier = Modifier
) {
  val isDone = item.status == RepostStatus.DELETED || item.status == RepostStatus.DRY_RUN
  val borderBrush = if (isActiveRemoving) {
    Brush.horizontalGradient(listOf(OrchidGlow, MagentaSpark))
  } else {
    Brush.horizontalGradient(listOf(GlassBorder, GlassBorder))
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(if (isActiveRemoving) Color(0xE6221640) else GlassCard)
      .border(if (isActiveRemoving) 1.5.dp else 1.dp, borderBrush, RoundedCornerShape(18.dp))
      .padding(11.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(TileAmethyst),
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
        Text(
          text = item.author.removePrefix("@").take(2).uppercase().ifEmpty { "TT" },
          color = OrchidGlow,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 13.sp
        )
      }
    }

    Spacer(Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "@${item.author.removePrefix("@").ifEmpty { item.id }}",
          color = InkPure,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false)
        )
        if (item.year.isNotBlank()) {
          Spacer(Modifier.width(6.dp))
          Text(item.year, color = InkMuted, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = if (isActiveRemoving) "Menghapus repost..." else item.description.ifEmpty { "Video Repost TikTok" },
        color = if (isActiveRemoving) OrchidGlow else InkSoft,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(Modifier.width(10.dp))

    when {
      isActiveRemoving -> {
        CircularProgressIndicator(
          modifier = Modifier.size(22.dp),
          strokeWidth = 2.4.dp,
          color = MagentaSpark
        )
      }
      isDone -> {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(NeonMint),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(16.dp))
        }
      }
      item.status == RepostStatus.FAILED -> {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(RoseDangerSoft)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text("Gagal", color = RoseDanger, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
      }
      else -> {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(GlassElevated)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text("Antre", color = InkSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

/* ==================== TAB 2: DAFTAR (REPOST DIRECTORY + EXPORT) ==================== */

@Composable
private fun RepostDirectoryTab(
  state: SweepUiState,
  onExportCsv: (Boolean) -> Unit,
  onExportJson: (Boolean) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var filterIdx by remember { mutableIntStateOf(0) }

  val filtered = remember(state.items, query, filterIdx) {
    val byStatus = when (filterIdx) {
      1 -> state.items.filter { it.status == RepostStatus.QUEUED }
      2 -> state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
      3 -> state.items.filter { it.status == RepostStatus.FAILED }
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
      .padding(horizontal = 18.dp)
      .padding(bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text("Daftar Repost", color = InkPure, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Text("${formatCountDisplay(state.items.size)} item terdata", color = InkSoft, fontSize = 12.sp)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ExportMiniChip("CSV") { onExportCsv(filterIdx == 2) }
        ExportMiniChip("JSON") { onExportJson(filterIdx == 2) }
      }
    }

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkMuted) },
      placeholder = { Text("Cari @kreator atau caption...", color = InkMuted, fontSize = 13.sp) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = OrchidGlow,
        unfocusedBorderColor = GlassBorder,
        focusedContainerColor = GlassCardSolid,
        unfocusedContainerColor = GlassCard,
        focusedTextColor = InkPure,
        unfocusedTextColor = InkPure
      )
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      val chips = listOf("Semua", "Tersisa", "Terhapus", "Gagal")
      chips.forEachIndexed { idx, label ->
        val selected = idx == filterIdx
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(CircleShape)
            .background(if (selected) VioletPrimary else GlassCard)
            .border(1.dp, if (selected) OrchidGlow else GlassBorder, CircleShape)
            .clickable { filterIdx = idx }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label,
            color = if (selected) Color.White else InkSoft,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(GlassCard)
          .border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
          Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = InkMuted, modifier = Modifier.size(36.dp))
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (state.items.isEmpty()) "Belum ada data repost.\nLakukan Scan di tab Beranda terlebih dahulu." else "Tidak ada hasil untuk filter ini.",
            color = InkSoft,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          AnimatedGlassVideoCard(item = item, isActiveRemoving = item.id == state.stats.activeRemovingId)
        }
      }
    }
  }
}

@Composable
private fun ExportMiniChip(label: String, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .clip(CircleShape)
      .background(VioletSoft)
      .border(1.dp, OrchidGlow.copy(alpha = 0.45f), CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 11.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(Icons.Rounded.Download, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(13.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, color = OrchidGlow, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
  }
}

/* ==================== TAB 3: AKUN & ABOUT (CLEAN — ZERO SPEED CLUTTER) ==================== */

@Composable
private fun AccountAboutTab(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit,
  onClearLogs: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp)
      .padding(bottom = 108.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Text("Akun & Tentang", color = InkPure, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)

    // Account Card + Prominent Log Out Button
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(GlassCard)
        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (isConnected) VioletSoft else GlassElevated)
            .border(1.dp, if (isConnected) OrchidGlow else GlassBorder, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = (state.account?.username ?: "U").take(2).uppercase(),
            color = if (isConnected) OrchidGlow else InkMuted,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isConnected) "@${state.account?.username ?: "tiktok_user"}" else "Belum Terhubung",
            color = InkPure,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
          Text(
            text = when (state.authState) {
              AuthState.LOGGED_IN -> "Sesi TikTok aktif di perangkat ini"
              AuthState.DEMO_MODE -> "Mode Demo (simulasi lokal)"
              else -> "Hubungkan akun untuk mulai scan & hapus repost"
            },
            color = InkSoft,
            fontSize = 12.sp
          )
        }
      }

      if (!isConnected) {
        VioletMotionButton(
          text = "Hubungkan Akun TikTok",
          colors = listOf(VioletDeep, VioletPrimary, MagentaSpark),
          onClick = onConnectClick
        )
      } else {
        if (state.authState == AuthState.LOGGED_IN) {
          OutlinedButton(
            onClick = onOpenBrowser,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GlassBorder)
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buka Browser TikTok", color = InkPure, fontWeight = FontWeight.SemiBold)
          }
        }

        Button(
          onClick = onRequestLogout,
          modifier = Modifier.fillMaxWidth().height(46.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = RoseDangerSoft, contentColor = RoseDanger)
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(8.dp))
          Text("Log Out & Hapus Sesi", fontWeight = FontWeight.Bold)
        }
      }
    }

    // Prominent About Developer Card: zrfkyyy + GitHub Profile Link (profile only)
    AboutCreatorCard()

    // Compact Live Diagnostic Logs Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(GlassCard)
        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Log Aktivitas (${state.logs.size})", color = InkPure, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        TextButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 6.dp)) {
          Text("Bersihkan", color = InkSoft, fontSize = 12.sp)
        }
      }
      if (state.logs.isEmpty()) {
        Text("Belum ada aktivitas tercatat.", color = InkMuted, fontSize = 12.sp)
      } else {
        state.logs.takeLast(12).asReversed().forEach { entry ->
          GlassLogRow(entry)
        }
      }
    }

    Text(
      text = "Unreel v5.0.0 · Crafted by zrfkyyy · 100% Lokal di Perangkat",
      color = InkMuted,
      fontSize = 11.sp,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
    )
  }
}

@Composable
private fun AboutCreatorCard() {
  val uriHandler = LocalUriHandler.current
  val githubProfileUrl = "https://github.com/rfkyrhmnz"

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(Brush.linearGradient(listOf(Color(0xE01A1332), GlassCard)))
      .border(1.dp, GlassVioletRim, RoundedCornerShape(22.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      UnreelLogoMark(size = 40.dp)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("Tentang Unreel", color = InkPure, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
        Text("TikTok Repost Manager · v5.0.0", color = InkSoft, fontSize = 12.sp)
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(ObsidianBlack.copy(alpha = 0.65f))
        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
        .padding(horizontal = 14.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Developer", color = InkSoft, fontSize = 12.5.sp)
      Text(
        text = "zrfkyyy",
        color = OrchidGlow,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        fontSize = 14.5.sp
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(VioletSoft)
        .border(1.dp, GlassVioletRim, RoundedCornerShape(14.dp))
        .clickable { uriHandler.openUri(githubProfileUrl) }
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Code, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
          Text("GitHub Profile", color = InkPure, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          Text("github.com/rfkyrhmnz", color = OrchidGlow, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
      }
      Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Buka GitHub", tint = OrchidGlow, modifier = Modifier.size(17.dp))
    }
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
      .clip(RoundedCornerShape(10.dp))
      .background(ObsidianBlack.copy(alpha = 0.72f))
      .padding(horizontal = 9.dp, vertical = 7.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(16.dp)
        .clip(CircleShape)
        .background(accent)
    )
    Spacer(Modifier.width(7.dp))
    Text(entry.timestamp, color = InkMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
    Spacer(Modifier.width(7.dp))
    Text(entry.message, color = InkPure, fontSize = 11.sp, modifier = Modifier.weight(1f))
  }
}
