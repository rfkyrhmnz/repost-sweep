package com.repostsweep.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.RepostCountdownRing
import com.repostsweep.app.ui.components.formatNumberId
import com.repostsweep.app.ui.theme.BorderStrong
import com.repostsweep.app.ui.theme.BorderSubtle
import com.repostsweep.app.ui.theme.ElectricViolet
import com.repostsweep.app.ui.theme.ObsidianBg
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.StatusGreenSoft
import com.repostsweep.app.ui.theme.StatusIndigo
import com.repostsweep.app.ui.theme.SurfaceDark
import com.repostsweep.app.ui.theme.SurfaceElevated
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextPrimary
import com.repostsweep.app.ui.theme.TextSecondary
import com.repostsweep.app.ui.theme.TikTokCyan
import com.repostsweep.app.ui.theme.TikTokCyanSoft
import com.repostsweep.app.ui.theme.TikTokRose
import com.repostsweep.app.ui.theme.TikTokRoseSoft
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
  state: SweepUiState,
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
  var selectedTab by remember { mutableIntStateOf(0) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = ObsidianBg,
    topBar = {
      DashboardTopBar(
        state = state,
        onOpenBrowser = onOpenBrowser,
        onRequestLogout = { showLogoutConfirm = true }
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = SurfaceDark,
        tonalElevation = 0.dp
      ) {
        val navColors = NavigationBarItemDefaults.colors(
          selectedIconColor = TikTokCyan,
          selectedTextColor = TikTokCyan,
          indicatorColor = TikTokCyanSoft,
          unselectedIconColor = TextSecondary,
          unselectedTextColor = TextSecondary
        )
        NavigationBarItem(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          icon = { Icon(Icons.Rounded.Home, contentDescription = "Beranda") },
          label = { Text("Beranda", fontSize = 11.sp) },
          colors = navColors
        )
        NavigationBarItem(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          icon = { Icon(Icons.Rounded.FormatListBulleted, contentDescription = "Daftar") },
          label = {
            Text(
              if (state.items.isNotEmpty()) "Daftar (${formatNumberId(state.items.size)})" else "Daftar",
              fontSize = 11.sp
            )
          },
          colors = navColors
        )
        NavigationBarItem(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          icon = { Icon(Icons.Rounded.Tune, contentDescription = "Pengaturan") },
          label = { Text("Pengaturan", fontSize = 11.sp) },
          colors = navColors
        )
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      when (selectedTab) {
        0 -> HomeTab(
          state = state,
          onStartScan = onStartScan,
          onRequestDeleteAll = { showDeleteConfirm = true },
          onPauseResume = onPauseResume,
          onStopJob = onStopJob,
          onOpenBrowser = onOpenBrowser,
          onExportCsv = { onExportCsv(false) },
          onExportJson = { onExportJson(false) }
        )

        1 -> RepostListTab(
          state = state,
          onExportCsv = onExportCsv,
          onExportJson = onExportJson
        )

        2 -> SettingsAndLogsTab(
          state = state,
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
    }
  }

  // Delete All Confirmation Dialog
  if (showDeleteConfirm) {
    val remaining = state.stats.remaining
    val limit = state.settings.maxPerSession
    val countLabel = if (limit > 0 && remaining > limit) {
      "${formatNumberId(limit)} dari ${formatNumberId(remaining)} repost"
    } else if (remaining > 0) {
      "semua ${formatNumberId(remaining)} repost"
    } else {
      "semua repost di akun kamu"
    }
    val dryText = if (state.settings.dryRun) "\n\n(Mode Simulasi aktif — tidak menghapus repost asli.)" else ""

    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = SurfaceElevated,
      title = {
        Text(
          text = "Hapus Semua Repost?",
          color = TextPrimary,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "RepostSweep akan menghapus $countLabel satu per satu dengan jeda acak aman (${state.settings.minDelaySec}–${state.settings.maxDelaySec} detik). Kamu bisa lihat countdown angka langsung & Pause/Stop kapan saja.$dryText",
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
          colors = ButtonDefaults.buttonColors(containerColor = TikTokRose, contentColor = Color.White),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Ya, Delete All", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

  // Logout Confirmation Dialog
  if (showLogoutConfirm) {
    val handle = state.account?.username?.let { "@$it" } ?: "akun TikTok ini"
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      containerColor = SurfaceElevated,
      title = {
        Text(
          text = "Log Out dari Akun?",
          color = TextPrimary,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "Kamu akan keluar dari $handle. Semua cookie sesi TikTok dan riwayat scan di aplikasi ini akan dihapus bersih dari perangkat.",
          color = TextSecondary,
          fontSize = 13.sp,
          lineHeight = 19.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLogoutConfirm = false
            onLogout()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TikTokRose, contentColor = Color.White),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Ya, Log Out", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirm = false }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }
}

@Composable
private fun DashboardTopBar(
  state: SweepUiState,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit
) {
  val username = state.account?.username ?: "akun_tiktok"
  val initials = username.take(2).uppercase().ifEmpty { "TT" }
  val isDemo = state.authState == AuthState.DEMO_MODE

  Surface(color = SurfaceDark, modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // User Avatar Circle
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(TikTokCyan, ElectricViolet, TikTokRose))),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = initials,
            color = ObsidianBg,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
          )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "@$username",
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isDemo) {
              Spacer(Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(StatusAmberSoft)
                  .padding(horizontal = 6.dp, vertical = 1.dp)
              ) {
                Text("DEMO", color = StatusAmber, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            val dotColor = when (state.mode) {
              EngineMode.SCANNING -> TikTokCyan
              EngineMode.DELETING -> TikTokRose
              EngineMode.PAUSED, EngineMode.CAPTCHA_PAUSED -> StatusAmber
              else -> StatusGreen
            }
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
            )
            Spacer(Modifier.width(5.dp))
            Text(
              text = when (state.mode) {
                EngineMode.SCANNING -> "Memindai repost..."
                EngineMode.DELETING -> "Menghapus repost..."
                EngineMode.PAUSED -> "Dijeda"
                EngineMode.CAPTCHA_PAUSED -> "Butuh verifikasi"
                EngineMode.COMPLETED -> "Semua repost bersih"
                EngineMode.IDLE -> if (isDemo) "Simulasi aktif" else "Terhubung ke TikTok"
              },
              color = TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        if (!isDemo) {
          IconButton(onClick = onOpenBrowser) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = "Buka Browser TikTok",
              tint = TikTokCyan
            )
          }
        }

        IconButton(onClick = onRequestLogout) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = "Log Out",
            tint = TextSecondary
          )
        }
      }
      HorizontalDivider(color = BorderSubtle)
    }
  }
}

/* ---------------- Tab 1: Beranda (Scan & Live 1000 -> 0 Countdown) ---------------- */

@Composable
private fun HomeTab(
  state: SweepUiState,
  onStartScan: () -> Unit,
  onRequestDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit
) {
  val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
  val etaSec = SweepLogic.estimateRemainingSeconds(state.stats.remaining, state.settings)
  val isIdleOrDone = state.mode == EngineMode.IDLE || state.mode == EngineMode.COMPLETED
  val isDeletingOrPaused = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Safety / CAPTCHA Banner
    if (state.mode == EngineMode.CAPTCHA_PAUSED && state.safetyAlert != null) {
      Card(
        colors = CardDefaults.cardColors(containerColor = StatusAmberSoft),
        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber)
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Verifikasi / Anti-Limit TikTok",
              color = StatusAmber,
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = state.safetyAlert.message,
            color = Color(0xFFFDE68A),
            fontSize = 12.sp
          )
          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onOpenBrowser,
              colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = ObsidianBg),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text("Buka Verifikasi", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            OutlinedButton(
              onClick = onPauseResume,
              border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text("Lanjutkan", color = StatusAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
        }
      }
    }

    // Centerpiece Hero Card with Animated Circular Countdown Ring
    Card(
      colors = CardDefaults.cardColors(containerColor = SurfaceDark),
      border = BorderStroke(1.dp, BorderSubtle),
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        RepostCountdownRing(
          mode = state.mode,
          stats = state.stats,
          hasCompletedScan = state.hasCompletedScan,
          isDryRun = state.settings.dryRun
        )

        Spacer(Modifier.height(12.dp))

        // Live Status & Current Video Pill
        Text(
          text = state.stats.currentAction,
          color = TextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))

        // Sub-meta badges (ETA / Delay Countdown / Dry Run)
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (state.stats.remaining > 0 && state.authState != AuthState.DEMO_MODE) {
            StatusChip("ETA ~${SweepLogic.formatDuration(etaSec)}", TextSecondary)
          }
          if (state.stats.currentDelayMs > 0L && state.mode == EngineMode.DELETING) {
            val secStr = String.format("%.1f", state.stats.currentDelayMs / 1000.0)
            StatusChip(
              if (state.stats.cooldownActive) "Cooldown ${secStr}d" else "Jeda aman ${secStr}d",
              TikTokCyan
            )
          }
          if (state.settings.dryRun) {
            StatusChip("Mode Simulasi", StatusAmber)
          }
        }

        Spacer(Modifier.height(18.dp))

        // Primary Action Controls based on current EngineMode
        when {
          state.mode == EngineMode.SCANNING -> {
            OutlinedButton(
              onClick = onStopJob,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TikTokRose.copy(alpha = 0.6f))
            ) {
              Icon(Icons.Rounded.Stop, contentDescription = null, tint = TikTokRose)
              Spacer(Modifier.width(8.dp))
              Text("Hentikan Scan", color = TikTokRose, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
          }

          isDeletingOrPaused -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
              Button(
                onClick = onPauseResume,
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isPaused) TikTokCyan else StatusAmberSoft,
                  contentColor = if (isPaused) ObsidianBg else StatusAmber
                )
              ) {
                Icon(
                  imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                  contentDescription = null
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (isPaused) "Lanjutkan" else "Jeda",
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp
                )
              }

              OutlinedButton(
                onClick = onStopJob,
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TikTokRose.copy(alpha = 0.6f))
              ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, tint = TikTokRose)
                Spacer(Modifier.width(6.dp))
                Text("Stop", color = TikTokRose, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }
            }
          }

          state.mode == EngineMode.COMPLETED -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.55f))
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export CSV", color = TikTokCyan, fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderStrong)
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export JSON", color = TextPrimary, fontWeight = FontWeight.Bold)
              }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onStartScan) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Scan Ulang Profil", color = TextSecondary, fontSize = 13.sp)
            }
          }

          isIdleOrDone && state.hasCompletedScan && state.stats.remaining > 0 -> {
            // Scan done -> Hero Delete All CTA!
            GradientPrimaryButton(
              text = "Delete All Repost (${formatNumberId(state.stats.remaining)})",
              icon = Icons.Rounded.DeleteSweep,
              onClick = onRequestDeleteAll
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
              onClick = onStartScan,
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, BorderStrong)
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Scan Ulang Repost", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }
          }

          else -> {
            // Initial state -> Hero Scan CTA!
            Button(
              onClick = onStartScan,
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
              shape = RoundedCornerShape(15.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan, contentColor = ObsidianBg)
            ) {
              Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(Modifier.width(8.dp))
              Text("Scan Semua Repost", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
          }
        }
      }
    }

    // 3-Column Live Stats Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      StatTile(
        label = "Total Scan",
        value = formatNumberId(state.stats.totalScanned),
        accent = TikTokCyan,
        modifier = Modifier.weight(1f)
      )
      StatTile(
        label = if (state.settings.dryRun) "Simulasi" else "Terhapus",
        value = formatNumberId(doneCount),
        accent = StatusGreen,
        modifier = Modifier.weight(1f)
      )
      StatTile(
        label = "Gagal / Lewat",
        value = formatNumberId(state.stats.failed),
        accent = TikTokRose,
        modifier = Modifier.weight(1f)
      )
    }

    // Helpful tip when logged into real TikTok
    if (state.authState == AuthState.LOGGED_IN && !state.hasCompletedScan && state.mode == EngineMode.IDLE) {
      Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Rounded.Language, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Tips: Jika saat scan TikTok meminta verifikasi atau profil belum terbuka, ketuk ikon bola dunia di pojok kanan atas untuk melihat browser TikTok langsung.",
            color = TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.5.sp
          )
        }
      }
    }
  }
}

/* ---------------- Tab 2: Daftar Repost & Export ---------------- */

@Composable
private fun RepostListTab(
  state: SweepUiState,
  onExportCsv: (deletedOnly: Boolean) -> Unit,
  onExportJson: (deletedOnly: Boolean) -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  var filterIndex by remember { mutableIntStateOf(0) } // 0=Semua, 1=Tersisa, 2=Terhapus

  val filtered = remember(state.items, searchQuery, filterIndex) {
    val byStatus = when (filterIndex) {
      1 -> state.items.filter { it.status == RepostStatus.QUEUED }
      2 -> state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
      else -> state.items
    }
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) byStatus else byStatus.filter {
      it.author.lowercase().contains(q) ||
        it.description.lowercase().contains(q) ||
        it.id.lowercase().contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Export Action Card
    Card(
      colors = CardDefaults.cardColors(containerColor = SurfaceDark),
      border = BorderStroke(1.dp, BorderSubtle),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "Export Riwayat Repost",
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterPill("Semua", filterIndex == 0, { filterIndex = 0 }, Modifier.weight(1f))
          FilterPill("Tersisa", filterIndex == 1, { filterIndex = 1 }, Modifier.weight(1f))
          FilterPill("Terhapus", filterIndex == 2, { filterIndex = 2 }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { onExportCsv(filterIndex == 2) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.55f))
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("CSV", color = TikTokCyan, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { onExportJson(filterIndex == 2) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderStrong)
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("JSON", color = TextPrimary, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
      placeholder = { Text("Cari @author atau deskripsi video...", color = TextMuted, fontSize = 13.sp) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(12.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TikTokCyan,
        unfocusedBorderColor = BorderSubtle,
        focusedContainerColor = SurfaceDark,
        unfocusedContainerColor = SurfaceDark,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
      )
    )

    if (filtered.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = if (state.items.isEmpty()) {
            "Belum ada data repost.\nTekan 'Scan Semua Repost' di tab Beranda."
          } else {
            "Tidak ada repost yang cocok dengan filter ini."
          },
          color = TextMuted,
          fontSize = 13.sp,
          textAlign = TextAlign.Center
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          RepostRowCard(item)
        }
      }
    }
  }
}

/* ---------------- Tab 3: Pengaturan Anti-Limit, Log & Log Out ---------------- */

@Composable
private fun SettingsAndLogsTab(
  state: SweepUiState,
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
  onClearLogs: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Anti-Limit Settings Card
    Card(
      colors = CardDefaults.cardColors(containerColor = SurfaceDark),
      border = BorderStroke(1.dp, BorderSubtle),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Jeda Anti-Limit", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
          Text(
            text = "${String.format("%.1f", state.settings.minDelaySec)}–${String.format("%.1f", state.settings.maxDelaySec)}d",
            color = TikTokCyan,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
          )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          DelayPreset.entries.forEach { preset ->
            val active = state.settings.minDelaySec == preset.minSec &&
              state.settings.maxDelaySec == preset.maxSec
            FilterPill(preset.label, active, { onSelectPreset(preset) }, Modifier.weight(1f))
          }
        }

        Spacer(Modifier.height(12.dp))
        Text("Jeda Minimum: ${String.format("%.1f", state.settings.minDelaySec)} detik", color = TextSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.minDelaySec,
          onValueChange = { onMinDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = 1.0f..10.0f,
          colors = SliderDefaults.colors(thumbColor = TikTokCyan, activeTrackColor = TikTokCyan)
        )

        Text("Jeda Maksimum: ${String.format("%.1f", state.settings.maxDelaySec)} detik", color = TextSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.maxDelaySec,
          onValueChange = { onMaxDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = state.settings.minDelaySec..15.0f,
          colors = SliderDefaults.colors(thumbColor = TikTokRose, activeTrackColor = TikTokRose)
        )

        Spacer(Modifier.height(4.dp))
        Text("Batas Hapus per Sesi", color = TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(0 to "Semua", 50 to "50", 100 to "100", 250 to "250", 500 to "500").forEach { (lim, lbl) ->
            FilterPill(lbl, state.settings.maxPerSession == lim, { onMaxSessionChange(lim) }, Modifier.weight(1f))
          }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = BorderSubtle)
        Spacer(Modifier.height(10.dp))

        SwitchSettingRow(
          title = "Istirahat Otomatis (Cooldown)",
          subtitle = "Jeda ekstra ${state.settings.cooldownSec}d tiap ${state.settings.cooldownEvery} repost dihapus",
          checked = state.settings.cooldownEnabled,
          onCheckedChange = onToggleCooldown
        )
        Spacer(Modifier.height(10.dp))
        SwitchSettingRow(
          title = "Mode Simulasi (Dry Run)",
          subtitle = "Tes alur hapus tanpa menghapus repost sungguhan",
          checked = state.settings.dryRun,
          onCheckedChange = onToggleDryRun
        )
      }
    }

    // Live Activity Log Card
    Card(
      colors = CardDefaults.cardColors(containerColor = SurfaceDark),
      border = BorderStroke(1.dp, BorderSubtle),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Log Real-Time (${state.logs.size})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          TextButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 6.dp)) {
            Text("Bersihkan", color = TextSecondary, fontSize = 12.sp)
          }
        }
        Spacer(Modifier.height(6.dp))
        if (state.logs.isEmpty()) {
          Text("Belum ada log aktivitas.", color = TextMuted, fontSize = 12.sp)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.logs.takeLast(12).asReversed().forEach { entry ->
              LogRow(entry)
            }
          }
        }
      }
    }

    // Account & Log Out Card
    Card(
      colors = CardDefaults.cardColors(containerColor = SurfaceDark),
      border = BorderStroke(1.dp, BorderSubtle),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text("Akun & Sesi", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Masuk sebagai @${state.account?.username ?: "akun_tiktok"}",
          color = TextSecondary,
          fontSize = 12.5.sp
        )
        Spacer(Modifier.height(12.dp))
        if (state.authState != AuthState.DEMO_MODE) {
          OutlinedButton(
            onClick = onOpenBrowser,
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.5f))
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buka Browser TikTok", color = TikTokCyan, fontWeight = FontWeight.SemiBold)
          }
          Spacer(Modifier.height(8.dp))
        }
        Button(
          onClick = onRequestLogout,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = TikTokRoseSoft,
            contentColor = TikTokRose
          )
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Log Out dari Akun TikTok", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        }
      }
    }
  }
}

/* ---------------- Polished Reusable Components ---------------- */

@Composable
private fun GradientPrimaryButton(
  text: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp)
      .clip(RoundedCornerShape(15.dp))
      .background(Brush.horizontalGradient(listOf(TikTokRose, Color(0xFFFF4D6D), ElectricViolet)))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = text,
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp
      )
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
      Spacer(Modifier.height(4.dp))
      Text(
        text = value,
        color = accent,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp
      )
    }
  }
}

@Composable
private fun StatusChip(text: String, color: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(SurfaceElevated)
      .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
      .padding(horizontal = 9.dp, vertical = 4.dp)
  ) {
    Text(text, color = color, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun FilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(9.dp))
      .background(if (selected) TikTokCyanSoft else SurfaceElevated)
      .border(1.dp, if (selected) TikTokCyan.copy(alpha = 0.55f) else BorderSubtle, RoundedCornerShape(9.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 7.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (selected) TikTokCyan else TextSecondary,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun SwitchSettingRow(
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
      Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
      Text(subtitle, color = TextSecondary, fontSize = 11.5.sp)
    }
    Spacer(Modifier.width(10.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = ObsidianBg,
        checkedTrackColor = TikTokCyan
      )
    )
  }
}

@Composable
private fun RepostRowCard(item: RepostRecord) {
  val (bg, fg) = when (item.status) {
    RepostStatus.QUEUED -> SurfaceElevated to TextSecondary
    RepostStatus.DELETED -> StatusGreenSoft to StatusGreen
    RepostStatus.DRY_RUN -> StatusAmberSoft to StatusAmber
    RepostStatus.FAILED -> TikTokRoseSoft to TikTokRose
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(SurfaceDark)
      .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
      .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.author.ifEmpty { item.id },
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = item.description.ifEmpty { "Video repost" },
        color = TextSecondary,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Spacer(Modifier.width(10.dp))
    Box(
      modifier = Modifier
        .clip(CircleShape)
        .background(bg)
        .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
      Text(item.status.label, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun LogRow(entry: LogEntry) {
  val accent = when (entry.level) {
    LogLevel.INFO -> TextMuted
    LogLevel.SCAN -> TikTokCyan
    LogLevel.SUCCESS -> StatusGreen
    LogLevel.WAIT -> StatusIndigo
    LogLevel.WARN -> StatusAmber
    LogLevel.ERROR -> TikTokRose
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(SurfaceElevated)
      .padding(horizontal = 9.dp, vertical = 7.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(18.dp)
        .clip(CircleShape)
        .background(accent)
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = entry.timestamp,
      color = TextMuted,
      fontFamily = FontFamily.Monospace,
      fontSize = 10.5.sp
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = entry.message,
      color = TextPrimary,
      fontSize = 11.5.sp,
      modifier = Modifier.weight(1f)
    )
  }
}
