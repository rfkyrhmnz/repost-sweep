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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.AuroraAmbientBackdrop
import com.repostsweep.app.ui.components.AuroraGradientButton
import com.repostsweep.app.ui.components.LiveScanStatusBanner
import com.repostsweep.app.ui.components.RollingMetricNumber
import com.repostsweep.app.ui.components.UnreelBentoCountdownCard
import com.repostsweep.app.ui.components.UnreelLogoMark
import com.repostsweep.app.ui.components.UnreelOrbitalRadar
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.AuroraAmber
import com.repostsweep.app.ui.theme.AuroraAmberSoft
import com.repostsweep.app.ui.theme.AuroraBorder
import com.repostsweep.app.ui.theme.AuroraDock
import com.repostsweep.app.ui.theme.AuroraElevated
import com.repostsweep.app.ui.theme.AuroraMidnight
import com.repostsweep.app.ui.theme.AuroraMint
import com.repostsweep.app.ui.theme.AuroraMintSoft
import com.repostsweep.app.ui.theme.AuroraSurface
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.TileBerryNight
import com.repostsweep.app.ui.theme.TileDeepOcean
import com.repostsweep.app.ui.theme.TileIndigoDusk
import com.repostsweep.app.ui.theme.TileTealNight
import com.repostsweep.app.ui.theme.UnreelCobalt
import com.repostsweep.app.ui.theme.UnreelCobaltSoft
import com.repostsweep.app.ui.theme.UnreelCoral
import com.repostsweep.app.ui.theme.UnreelCoralSoft
import com.repostsweep.app.ui.theme.UnreelCyan
import com.repostsweep.app.ui.theme.UnreelCyanSoft
import java.util.Locale
import kotlin.math.roundToInt

private enum class UnreelTab(val label: String, val icon: ImageVector) {
  HOME("Beranda", Icons.Rounded.Home),
  LIST("Daftar", Icons.Rounded.VideoLibrary),
  ACCOUNT("Akun", Icons.Rounded.Person)
}

/**
 * Unreel v4.0 — Original Midnight Aurora Bento UI with Floating Pill Navigation Dock.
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
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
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
      .background(AuroraMidnight)
  ) {
    // Atmospheric Midnight Aurora drifting orbs
    AuroraAmbientBackdrop(activeMode = isLiveEngine)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      // Custom Unreel Top Brand Bar
      UnreelTopBar(
        state = state,
        isConnected = isConnected,
        onAccountPillClick = {
          if (isConnected) selectedTab = UnreelTab.ACCOUNT else showConnectSheet = true
        },
        onOpenBrowser = onOpenBrowser
      )

      // Tab Content Area
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
          label = "tabSwitch"
        ) { tab ->
          when (tab) {
            UnreelTab.HOME -> HomeControlTab(
              state = state,
              isConnected = isConnected,
              onConnectClick = { showConnectSheet = true },
              onEnterDemoMode = onEnterDemoMode,
              onStartScan = onStartScan,
              onRequestDeleteAll = onStartDeleteAll,
              onPauseResume = onPauseResume,
              onStopJob = onStopJob,
              onOpenBrowser = onOpenBrowser,
              onViewAllItems = { selectedTab = UnreelTab.LIST },
              onExportCsv = onExportCsv,
              onExportJson = onExportJson
            )

            UnreelTab.LIST -> RepostDirectoryTab(
              state = state,
              onExportCsv = onExportCsv,
              onExportJson = onExportJson
            )

            UnreelTab.ACCOUNT -> AccountSettingsTab(
              state = state,
              isConnected = isConnected,
              onConnectClick = { showConnectSheet = true },
              onOpenBrowser = onOpenBrowser,
              onRequestLogout = { showLogoutConfirm = true },
              onSelectPreset = onSelectPreset,
              onMinDelayChange = onMinDelayChange,
              onMaxDelayChange = onMaxDelayChange,
              onMaxSessionChange = onMaxSessionChange,
              onToggleCooldown = onToggleCooldown,
              onToggleDryRun = onToggleDryRun,
              onClearLogs = onClearLogs
            )
          }
        }
      }
    }

    // Floating Frosted Glass Pill Navigation Dock
    FloatingAuroraDock(
      selectedTab = selectedTab,
      repostCount = state.items.size,
      onSelectTab = { selectedTab = it },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 22.dp, vertical = 12.dp)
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

/* ==================== TOP BAR & FLOATING DOCK ==================== */

@Composable
private fun UnreelTopBar(
  state: SweepUiState,
  isConnected: Boolean,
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
    Row(verticalAlignment = Alignment.CenterVertically) {
      UnreelLogoMark(size = 34.dp)
      Spacer(Modifier.width(10.dp))
      Row(verticalAlignment = Alignment.Bottom) {
        Text(
          text = "Unreel",
          color = InkPrimary,
          fontSize = 21.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.5).sp
        )
        Text(
          text = ".",
          color = UnreelCyan,
          fontSize = 22.sp,
          fontWeight = FontWeight.Black
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (state.authState == AuthState.LOGGED_IN) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(AuroraSurface)
            .border(1.dp, AuroraBorder, CircleShape)
            .clickable(onClick = onOpenBrowser),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = "Buka Browser TikTok",
            tint = UnreelCyan,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(if (isConnected) AuroraSurface else UnreelCobaltSoft)
          .border(
            1.dp,
            if (isConnected) AuroraBorder else UnreelCyan.copy(alpha = 0.55f),
            CircleShape
          )
          .clickable(onClick = onAccountPillClick)
          .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(
              when (state.authState) {
                AuthState.LOGGED_IN -> AuroraMint
                AuthState.DEMO_MODE -> UnreelCyan
                else -> UnreelCoral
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
          color = InkPrimary,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          maxLines = 1
        )
      }
    }
  }
}

@Composable
private fun FloatingAuroraDock(
  selectedTab: UnreelTab,
  repostCount: Int,
  onSelectTab: (UnreelTab) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(99.dp))
      .background(AuroraDock)
      .border(1.dp, AuroraBorder, RoundedCornerShape(99.dp))
      .padding(6.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    UnreelTab.entries.forEach { tab ->
      val active = tab == selectedTab
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(99.dp))
          .background(
            if (active) Brush.horizontalGradient(listOf(UnreelCobalt, Color(0xFF1F87FF)))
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
          tint = if (active) Color.White else InkSecondary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (tab == UnreelTab.LIST && repostCount > 0) "${tab.label} ($repostCount)" else tab.label,
          color = if (active) Color.White else InkSecondary,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

/* ==================== TAB 1: BERANDA (CONTROL CENTER) ==================== */

@Composable
private fun HomeControlTab(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onEnterDemoMode: () -> Unit,
  onStartScan: () -> Unit,
  onRequestDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onViewAllItems: () -> Unit,
  onExportCsv: (Boolean) -> Unit,
  onExportJson: (Boolean) -> Unit
) {
  val isScanning = state.mode == EngineMode.SCANNING || state.mode == EngineMode.CHECKING_LOGIN
  val isDeleting = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED
  val isCompleted = state.mode == EngineMode.COMPLETED
  val canOpenBrowser = state.authState == AuthState.LOGGED_IN

  // Active Deleting View uses LazyColumn directly so live cards animate cleanly!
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
      .padding(horizontal = 18.dp)
      .padding(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    when {
      // STATE A: Guest — Not Logged In
      !isConnected -> {
        GuestOnboardingBento(
          onConnectClick = onConnectClick,
          onEnterDemoMode = onEnterDemoMode
        )
      }

      // STATE B: Scanning Live
      isScanning -> {
        ScanningLiveBento(
          state = state,
          canOpenBrowser = canOpenBrowser,
          onOpenBrowser = onOpenBrowser,
          onStopJob = onStopJob
        )
      }

      // STATE C: Completed (0 Reposts Left!)
      isCompleted -> {
        CompletedAuroraBento(
          state = state,
          onStartScan = onStartScan,
          onExportCsv = { onExportCsv(true) },
          onExportJson = { onExportJson(true) }
        )
      }

      // STATE D: Scan Ready with Reposts Found
      state.hasCompletedScan && state.items.isNotEmpty() -> {
        ScanReadyBento(
          state = state,
          canOpenBrowser = canOpenBrowser,
          onRequestDeleteAll = onRequestDeleteAll,
          onStartScan = onStartScan,
          onOpenBrowser = onOpenBrowser,
          onViewAllItems = onViewAllItems
        )
      }

      // STATE E: Logged In Idle (or 0 reposts found)
      else -> {
        ConnectedReadyBento(
          state = state,
          canOpenBrowser = canOpenBrowser,
          onStartScan = onStartScan,
          onOpenBrowser = onOpenBrowser
        )
      }
    }
  }
}

@Composable
private fun GuestOnboardingBento(
  onConnectClick: () -> Unit,
  onEnterDemoMode: () -> Unit
) {
  // Hero Radar Bento Card
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(
        Brush.verticalGradient(listOf(AuroraSurface, Color(0xFF0C1425)))
      )
      .border(1.dp, AuroraBorder, RoundedCornerShape(26.dp))
      .padding(horizontal = 20.dp, vertical = 26.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    UnreelOrbitalRadar(isScanning = false, isConnected = false, size = 148.dp)
    Spacer(Modifier.height(18.dp))
    Text(
      text = "Bersihkan Repost TikTok\nDalam Hitungan Menit",
      color = InkPrimary,
      fontSize = 23.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
      lineHeight = 29.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "Login resmi via Kode QR atau akun TikTok kamu, scan total repost secara instan, lalu hapus semuanya dari 1,000 → 0 otomatis.",
      color = InkSecondary,
      fontSize = 13.sp,
      textAlign = TextAlign.Center,
      lineHeight = 19.sp
    )
  }

  // 3-Step Bento Strip
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    StepMiniTile("01", "Login QR", "Langsung scan", UnreelCyan, Modifier.weight(1f))
    StepMiniTile("02", "Auto Scan", "Hitung total", UnreelCobalt, Modifier.weight(1f))
    StepMiniTile("03", "Unreel", "Hapus ke 0", UnreelCoral, Modifier.weight(1f))
  }

  // Primary CTA
  AuroraGradientButton(
    text = "Hubungkan Akun TikTok",
    colors = listOf(UnreelCobalt, UnreelCyan),
    onClick = onConnectClick,
    leadingIcon = {
      Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
  )

  OutlinedButton(
    onClick = onEnterDemoMode,
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, AuroraBorder)
  ) {
    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(17.dp))
    Spacer(Modifier.width(8.dp))
    Text("Coba Simulasi Animasi (1,000 → 0)", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
  }
}

@Composable
private fun StepMiniTile(
  stepNum: String,
  title: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(AuroraSurface)
      .border(1.dp, AuroraBorder, RoundedCornerShape(18.dp))
      .padding(12.dp)
  ) {
    Text(
      text = stepNum,
      color = accent,
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 12.sp
    )
    Spacer(Modifier.height(4.dp))
    Text(title, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    Text(subtitle, color = InkMuted, fontSize = 10.5.sp)
  }
}

@Composable
private fun ConnectedReadyBento(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onStartScan: () -> Unit,
  onOpenBrowser: () -> Unit
) {
  val isEmptyAfterScan = state.hasCompletedScan && state.items.isEmpty()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(AuroraSurface, Color(0xFF0E172A))))
      .border(1.dp, AuroraBorder, RoundedCornerShape(26.dp))
      .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    UnreelOrbitalRadar(isScanning = false, isConnected = true, size = 136.dp)
    Spacer(Modifier.height(14.dp))
    Text(
      text = if (isEmptyAfterScan) "Tidak Ada Repost Ditemukan" else "Siap Memindai @${state.account?.username ?: "tiktok"}",
      color = InkPrimary,
      fontSize = 20.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isEmptyAfterScan) {
        "Tab Repost kamu terlihat kosong. Jika yakin masih ada repost, buka Browser TikTok untuk cek langsung lalu Scan Ulang."
      } else {
        "Ketuk tombol di bawah untuk memindai seluruh video repost yang tersimpan di profil TikTok kamu."
      },
      color = InkSecondary,
      fontSize = 12.5.sp,
      textAlign = TextAlign.Center,
      lineHeight = 18.sp
    )
  }

  // Live Error / Diagnostic Banner if previous scan had an issue
  LiveScanStatusBanner(
    stepText = state.stats.currentStep,
    lastError = state.stats.lastError,
    isScanning = false,
    canOpenBrowser = canOpenBrowser,
    onOpenBrowser = onOpenBrowser,
    onRetryScan = onStartScan
  )

  // 2-Column Bento Telemetry Cards
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    BentoStatTile(
      title = "Total Dibersihkan",
      value = formatCountDisplay(state.stats.totalCleanedAllTime),
      subtitle = "Sepanjang waktu",
      accent = AuroraMint,
      modifier = Modifier.weight(1f)
    )
    BentoStatTile(
      title = "Kecepatan Hapus",
      value = if (state.settings.maxDelaySec <= 0f) "Tanpa Jeda" else String.format(Locale.US, "%.1f–%.1fd", state.settings.minDelaySec, state.settings.maxDelaySec),
      subtitle = if (state.settings.dryRun) "Mode Simulasi" else if (state.settings.maxDelaySec <= 0f) "Instan (0 detik)" else "Jeda Kustom",
      accent = UnreelCyan,
      modifier = Modifier.weight(1f)
    )
  }

  AuroraGradientButton(
    text = if (isEmptyAfterScan) "Scan Ulang Repost" else "Scan Semua Repost",
    colors = listOf(UnreelCobalt, UnreelCyan),
    onClick = onStartScan,
    leadingIcon = {
      Icon(Icons.Rounded.Radar, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
  )

  if (canOpenBrowser && isEmptyAfterScan) {
    OutlinedButton(
      onClick = onOpenBrowser,
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, AuroraBorder)
    ) {
      Icon(Icons.Rounded.Language, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("Buka Halaman TikTok Langsung", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
  }
}

@Composable
private fun BentoStatTile(
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(AuroraSurface)
      .border(1.dp, AuroraBorder, RoundedCornerShape(20.dp))
      .padding(14.dp)
  ) {
    Text(title, color = InkSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(6.dp))
    Text(
      text = value,
      color = accent,
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 21.sp
    )
    Spacer(Modifier.height(2.dp))
    Text(subtitle, color = InkMuted, fontSize = 10.5.sp)
  }
}

@Composable
private fun ScanningLiveBento(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onOpenBrowser: () -> Unit,
  onStopJob: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(AuroraSurface, Color(0xFF0E1A30))))
      .border(1.dp, UnreelCyan.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
      .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    UnreelOrbitalRadar(isScanning = true, isConnected = true, size = 122.dp)
    Spacer(Modifier.height(10.dp))
    RollingMetricNumber(
      value = state.stats.totalScanned,
      color = UnreelCyan,
      fontSizeSp = 50
    )
    Text(
      text = "REPOST TERDETEKSI",
      color = InkSecondary,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.8.sp
    )
  }

  LiveScanStatusBanner(
    stepText = state.stats.currentStep,
    lastError = null,
    isScanning = true,
    canOpenBrowser = canOpenBrowser,
    onOpenBrowser = onOpenBrowser,
    onRetryScan = {}
  )

  // Live thumbnail mosaic populating as scan finds reposts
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
    border = BorderStroke(1.dp, UnreelCoral.copy(alpha = 0.6f))
  ) {
    Icon(Icons.Rounded.Stop, contentDescription = null, tint = UnreelCoral, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Hentikan Scan", color = UnreelCoral, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun ScanReadyBento(
  state: SweepUiState,
  canOpenBrowser: Boolean,
  onRequestDeleteAll: () -> Unit,
  onStartScan: () -> Unit,
  onOpenBrowser: () -> Unit,
  onViewAllItems: () -> Unit
) {
  val targetCount = state.stats.remaining.coerceAtLeast(state.items.size)
  val eta = SweepLogic.formatDuration(SweepLogic.estimateRemainingSeconds(targetCount, state.settings))

  // Big Summary Bento Card
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.linearGradient(listOf(AuroraSurface, Color(0xFF15223D))))
      .border(1.dp, AuroraBorder, RoundedCornerShape(26.dp))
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
          .background(UnreelCyanSoft)
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text("SCAN SELESAI", color = UnreelCyan, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
      }
      Text(
        text = "Estimasi ~$eta",
        color = InkSecondary,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp
      )
    }

    Spacer(Modifier.height(14.dp))

    RollingMetricNumber(
      value = targetCount,
      color = InkPrimary,
      fontSizeSp = 56
    )
    Text(
      text = "TOTAL REPOST SIAP DIHAPUS",
      color = InkSecondary,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.6.sp
    )

    if (state.stats.deleted > 0) {
      Spacer(Modifier.height(8.dp))
      Text(
        text = "${formatCountDisplay(state.stats.deleted)} sudah terhapus di sesi ini",
        color = AuroraMint,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
      )
    }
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

  // Signature Cobalt -> Coral Delete All CTA
  AuroraGradientButton(
    text = if (state.settings.dryRun) {
      "Simulasi Delete All (${formatCountDisplay(targetCount)})"
    } else {
      "Delete All Reposts (${formatCountDisplay(targetCount)})"
    },
    colors = listOf(UnreelCobalt, UnreelCoral),
    onClick = onRequestDeleteAll,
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
    border = BorderStroke(1.dp, AuroraBorder)
  ) {
    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Scan Ulang", color = InkPrimary, fontWeight = FontWeight.SemiBold)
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
      .background(AuroraSurface)
      .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp))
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
        color = InkPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp
      )
      if (onViewAll != null) {
        Text(
          text = "Lihat semua →",
          color = UnreelCyan,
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
  val palette = listOf(TileDeepOcean, TileIndigoDusk, TileBerryNight, TileTealNight)
  val bg = palette[(item.id.hashCode().and(0x7FFFFFFF) + seed) % palette.size]

  Box(
    modifier = modifier
      .aspectRatio(0.76f)
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .border(1.dp, AuroraBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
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
        color = InkPrimary.copy(alpha = 0.85f),
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        modifier = Modifier.align(Alignment.Center)
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC070B14))))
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
private fun CompletedAuroraBento(
  state: SweepUiState,
  onStartScan: () -> Unit,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(Brush.verticalGradient(listOf(Color(0xFF0E2A26), AuroraSurface)))
      .border(1.dp, AuroraMint.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(CircleShape)
        .background(AuroraMintSoft),
      contentAlignment = Alignment.Center
    ) {
      Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(38.dp))
    }
    Spacer(Modifier.height(14.dp))
    RollingMetricNumber(value = 0, color = AuroraMint, fontSizeSp = 54)
    Text(
      text = "SEMUA REPOST BERSIH!",
      color = AuroraMint,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 13.sp,
      letterSpacing = 0.8.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "${formatCountDisplay(state.stats.deleted + state.stats.dryRunCount)} repost berhasil diproses pada sesi ini.",
      color = InkSecondary,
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
      border = BorderStroke(1.dp, AuroraBorder)
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Export CSV", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
    }
    OutlinedButton(
      onClick = onExportJson,
      modifier = Modifier.weight(1f).height(48.dp),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, AuroraBorder)
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Export JSON", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
    }
  }

  AuroraGradientButton(
    text = "Scan Ulang Akun",
    colors = listOf(UnreelCobalt, UnreelCyan),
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
      .padding(bottom = 94.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    UnreelBentoCountdownCard(
      remaining = state.stats.remaining,
      total = state.stats.totalScanned,
      deleted = state.stats.deleted + state.stats.dryRunCount,
      failed = state.stats.failed,
      activeDelayMs = state.stats.currentDelayMs,
      cooldownActive = state.stats.cooldownActive,
      isPaused = isPaused,
      currentStep = state.stats.currentStep,
      settings = state.settings
    )

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(AuroraAmberSoft)
          .border(1.dp, AuroraAmber.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AuroraAmber, modifier = Modifier.size(20.dp))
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
            .background(AuroraAmber)
            .clickable(onClick = onOpenBrowser)
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Buka", color = AuroraMidnight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }

    // Pause/Resume + Stop Split Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Button(
        onClick = onPauseResume,
        modifier = Modifier
          .weight(1f)
          .height(48.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isPaused) UnreelCobalt else AuroraElevated,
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
        modifier = Modifier
          .weight(0.75f)
          .height(48.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UnreelCoral.copy(alpha = 0.65f))
      ) {
        Icon(Icons.Rounded.Stop, contentDescription = null, tint = UnreelCoral, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("Berhenti", color = UnreelCoral, fontWeight = FontWeight.Bold)
      }
    }

    // Animated Live Stream of Processed Repost Cards
    Text(
      text = "Aktivitas Penghapusan Live",
      color = InkSecondary,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp
    )

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 12.dp)
    ) {
      items(feedItems, key = { it.id }) { record ->
        val isActive = record.id == state.stats.activeRemovingId
        AnimatedRepostActivityCard(
          item = record,
          isActiveRemoving = isActive,
          modifier = Modifier.animateItem()
        )
      }
    }
  }
}

@Composable
private fun AnimatedRepostActivityCard(
  item: RepostRecord,
  isActiveRemoving: Boolean,
  modifier: Modifier = Modifier
) {
  val isDone = item.status == RepostStatus.DELETED || item.status == RepostStatus.DRY_RUN
  val borderBrush = if (isActiveRemoving) {
    Brush.horizontalGradient(listOf(UnreelCyan, UnreelCoral))
  } else {
    Brush.horizontalGradient(listOf(AuroraBorder, AuroraBorder))
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(if (isActiveRemoving) Color(0xFF152039) else AuroraSurface)
      .border(if (isActiveRemoving) 1.5.dp else 1.dp, borderBrush, RoundedCornerShape(18.dp))
      .padding(11.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Video Thumbnail
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(TileDeepOcean),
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
          color = UnreelCyan,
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
          color = InkPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false)
        )
        if (item.year.isNotBlank()) {
          Spacer(Modifier.width(6.dp))
          Text(
            text = item.year,
            color = InkMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp
          )
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = if (isActiveRemoving) "Sedang menghapus repost..." else item.description.ifEmpty { "Video Repost TikTok" },
        color = if (isActiveRemoving) UnreelCyan else InkSecondary,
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
          color = UnreelCyan
        )
      }
      isDone -> {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(AuroraMint),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, tint = AuroraMidnight, modifier = Modifier.size(16.dp))
        }
      }
      item.status == RepostStatus.FAILED -> {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(UnreelCoralSoft)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text("Gagal", color = UnreelCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
      }
      else -> {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(AuroraElevated)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text("Antre", color = InkSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
  var filterIdx by remember { mutableIntStateOf(0) } // 0=Semua, 1=Tersisa, 2=Terhapus, 3=Gagal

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
      .padding(bottom = 94.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text("Daftar Repost", color = InkPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(
          text = "${formatCountDisplay(state.items.size)} item terdata",
          color = InkSecondary,
          fontSize = 12.sp
        )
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
        focusedBorderColor = UnreelCyan,
        unfocusedBorderColor = AuroraBorder,
        focusedContainerColor = AuroraSurface,
        unfocusedContainerColor = AuroraSurface,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary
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
            .background(if (selected) UnreelCobalt else AuroraSurface)
            .border(1.dp, if (selected) UnreelCyan.copy(alpha = 0.6f) else AuroraBorder, CircleShape)
            .clickable { filterIdx = idx }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label,
            color = if (selected) Color.White else InkSecondary,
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
          .background(AuroraSurface)
          .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
          Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = InkMuted, modifier = Modifier.size(36.dp))
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (state.items.isEmpty()) "Belum ada data repost.\nLakukan Scan di tab Beranda terlebih dahulu." else "Tidak ada hasil untuk filter ini.",
            color = InkSecondary,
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
          AnimatedRepostActivityCard(item = item, isActiveRemoving = item.id == state.stats.activeRemovingId)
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
      .background(UnreelCyanSoft)
      .border(1.dp, UnreelCyan.copy(alpha = 0.4f), CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 11.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(Icons.Rounded.Download, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(13.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, color = UnreelCyan, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
  }
}

/* ==================== TAB 3: AKUN (ACCOUNT, LOG OUT, ANTI-LIMIT, LOGS) ==================== */

@Composable
private fun AccountSettingsTab(
  state: SweepUiState,
  isConnected: Boolean,
  onConnectClick: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit,
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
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
    Text("Akun & Pengaturan", color = InkPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)

    // Account Card + Prominent Log Out Button
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(AuroraSurface)
        .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (isConnected) UnreelCobaltSoft else AuroraElevated)
            .border(1.dp, if (isConnected) UnreelCyan else AuroraBorder, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = (state.account?.username ?: "U").take(2).uppercase(),
            color = if (isConnected) UnreelCyan else InkMuted,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isConnected) "@${state.account?.username ?: "tiktok_user"}" else "Belum Terhubung",
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
          Text(
            text = when (state.authState) {
              AuthState.LOGGED_IN -> "Sesi TikTok aktif di perangkat ini"
              AuthState.DEMO_MODE -> "Mode Demo (simulasi lokal)"
              else -> "Hubungkan akun untuk mulai scan & hapus repost"
            },
            color = InkSecondary,
            fontSize = 12.sp
          )
        }
      }

      if (!isConnected) {
        AuroraGradientButton(
          text = "Hubungkan Akun TikTok",
          colors = listOf(UnreelCobalt, UnreelCyan),
          onClick = onConnectClick
        )
      } else {
        if (state.authState == AuthState.LOGGED_IN) {
          OutlinedButton(
            onClick = onOpenBrowser,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, AuroraBorder)
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buka Browser TikTok", color = InkPrimary, fontWeight = FontWeight.SemiBold)
          }
        }

        Button(
          onClick = onRequestLogout,
          modifier = Modifier.fillMaxWidth().height(46.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = UnreelCoralSoft, contentColor = UnreelCoral)
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(8.dp))
          Text("Log Out & Hapus Sesi", fontWeight = FontWeight.Bold)
        }
      }
    }

    // About Developer Card (zrfkyyy + GitHub Profile Link) — immediately visible!
    AboutCreatorCard()

    // Speed & Optional Delay Controls Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(AuroraSurface)
        .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Kecepatan Penghapusan", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
          text = if (state.settings.maxDelaySec <= 0f) "Tanpa Jeda (0d)" else String.format(Locale.US, "%.1f–%.1fd", state.settings.minDelaySec, state.settings.maxDelaySec),
          color = UnreelCyan,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DelayPreset.entries.forEach { preset ->
          val active = state.settings.minDelaySec == preset.minSec && state.settings.maxDelaySec == preset.maxSec
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(CircleShape)
              .background(if (active) UnreelCobalt else AuroraElevated)
              .clickable { onSelectPreset(preset) }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = preset.label.substringBefore(" ("),
              color = if (active) Color.White else InkSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }
        }
      }

      Text("Jeda minimum: ${String.format(Locale.US, "%.1f", state.settings.minDelaySec)} detik", color = InkSecondary, fontSize = 12.sp)
      Slider(
        value = state.settings.minDelaySec,
        onValueChange = { onMinDelayChange((it * 2f).roundToInt() / 2f) },
        valueRange = 0.0f..10.0f,
        colors = SliderDefaults.colors(thumbColor = UnreelCyan, activeTrackColor = UnreelCobalt)
      )

      Text("Jeda maksimum: ${String.format(Locale.US, "%.1f", state.settings.maxDelaySec)} detik", color = InkSecondary, fontSize = 12.sp)
      Slider(
        value = state.settings.maxDelaySec,
        onValueChange = { onMaxDelayChange((it * 2f).roundToInt() / 2f) },
        valueRange = state.settings.minDelaySec..15.0f,
        colors = SliderDefaults.colors(thumbColor = UnreelCyan, activeTrackColor = UnreelCobalt)
      )

      Text("Batas hapus per sesi", color = InkSecondary, fontSize = 12.sp)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0 to "Semua", 50 to "50", 100 to "100", 250 to "250").forEach { (lim, lbl) ->
          val active = state.settings.maxPerSession == lim
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(CircleShape)
              .background(if (active) UnreelCobalt else AuroraElevated)
              .clickable { onMaxSessionChange(lim) }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(lbl, color = if (active) Color.White else InkSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      HorizontalDivider(color = AuroraBorder)

      AuroraSwitchRow(
        title = "Cooldown Otomatis",
        subtitle = "Istirahat ${state.settings.cooldownSec}d setiap ${state.settings.cooldownEvery} penghapusan",
        checked = state.settings.cooldownEnabled,
        onCheckedChange = onToggleCooldown
      )
      AuroraSwitchRow(
        title = "Mode Simulasi (Dry-Run)",
        subtitle = "Tes alur tanpa menghapus repost asli di TikTok",
        checked = state.settings.dryRun,
        onCheckedChange = onToggleDryRun
      )
    }

    // Live Diagnostic Logs Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(AuroraSurface)
        .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Log Aktivitas (${state.logs.size})", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        TextButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 6.dp)) {
          Text("Bersihkan", color = InkSecondary, fontSize = 12.sp)
        }
      }
      if (state.logs.isEmpty()) {
        Text("Belum ada aktivitas tercatat.", color = InkMuted, fontSize = 12.sp)
      } else {
        state.logs.takeLast(12).asReversed().forEach { entry ->
          AuroraLogRow(entry)
        }
      }
    }

    Text(
      text = "Unreel v4.1.0 · Crafted by zrfkyyy · 100% Lokal di Perangkat",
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
      .background(Brush.linearGradient(listOf(AuroraSurface, Color(0xFF131E36))))
      .border(1.dp, AuroraBorder, RoundedCornerShape(22.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      UnreelLogoMark(size = 40.dp)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("Tentang Unreel", color = InkPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
        Text("TikTok Repost Manager · v4.1.0", color = InkSecondary, fontSize = 12.sp)
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(AuroraMidnight.copy(alpha = 0.7f))
        .border(1.dp, AuroraBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
        .padding(horizontal = 14.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Developer", color = InkSecondary, fontSize = 12.5.sp)
      Text(
        text = "zrfkyyy",
        color = UnreelCyan,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(UnreelCobaltSoft)
        .border(1.dp, UnreelCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        .clickable { uriHandler.openUri(githubProfileUrl) }
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Code, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
          Text("GitHub Profile", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          Text("github.com/rfkyrhmnz", color = UnreelCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
      }
      Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Buka GitHub", tint = UnreelCyan, modifier = Modifier.size(17.dp))
    }
  }
}

@Composable
private fun AuroraSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
      Text(subtitle, color = InkSecondary, fontSize = 11.5.sp)
    }
    Spacer(Modifier.width(10.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = AuroraMidnight,
        checkedTrackColor = UnreelCyan
      )
    )
  }
}

@Composable
private fun AuroraLogRow(entry: LogEntry) {
  val accent = when (entry.level) {
    LogLevel.INFO -> InkMuted
    LogLevel.SCAN -> UnreelCyan
    LogLevel.SUCCESS -> AuroraMint
    LogLevel.WAIT -> UnreelCobalt
    LogLevel.WARN -> AuroraAmber
    LogLevel.ERROR -> UnreelCoral
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(AuroraMidnight)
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
    Text(entry.message, color = InkPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
  }
}
