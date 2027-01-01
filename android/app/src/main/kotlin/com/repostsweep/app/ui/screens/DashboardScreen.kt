package com.repostsweep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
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
import com.repostsweep.app.ui.theme.AccentRose
import com.repostsweep.app.ui.theme.AccentRoseDark
import com.repostsweep.app.ui.theme.AccentRoseSoft
import com.repostsweep.app.ui.theme.AccentSky
import com.repostsweep.app.ui.theme.AccentViolet
import com.repostsweep.app.ui.theme.BorderCard
import com.repostsweep.app.ui.theme.BrandBlue
import com.repostsweep.app.ui.theme.BrandBlueDark
import com.repostsweep.app.ui.theme.BrandBlueLight
import com.repostsweep.app.ui.theme.BrandBlueSoft
import com.repostsweep.app.ui.theme.CardWhite
import com.repostsweep.app.ui.theme.DividerLight
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.InputSurface
import com.repostsweep.app.ui.theme.PageCanvas
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusAmberWarm
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.StatusGreenSoft
import java.util.Calendar
import kotlin.math.roundToInt

private fun timeGreetingIndonesian(): String {
  val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  return when (hour) {
    in 4..10 -> "Selamat pagi!"
    in 11..14 -> "Selamat siang!"
    in 15..18 -> "Selamat sore!"
    else -> "Selamat malam!"
  }
}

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
    containerColor = PageCanvas,
    bottomBar = {
      Surface(
        color = CardWhite,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, BorderCard)
      ) {
        NavigationBar(
          containerColor = CardWhite,
          tonalElevation = 0.dp
        ) {
          val navColors = NavigationBarItemDefaults.colors(
            selectedIconColor = BrandBlue,
            selectedTextColor = BrandBlue,
            indicatorColor = BrandBlueSoft,
            unselectedIconColor = InkMuted,
            unselectedTextColor = InkMuted
          )
          NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            icon = { Icon(Icons.Rounded.Home, contentDescription = "Beranda") },
            label = { Text("Beranda", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = navColors
          )
          NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            icon = { Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Daftar") },
            label = {
              Text(
                if (state.items.isNotEmpty()) "Daftar (${formatNumberId(state.items.size)})" else "Daftar",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
              )
            },
            colors = navColors
          )
          NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            icon = { Icon(Icons.Rounded.Tune, contentDescription = "Pengaturan") },
            label = { Text("Pengaturan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = navColors
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = innerPadding.calculateBottomPadding())
    ) {
      when (selectedTab) {
        0 -> HomeTab(
          state = state,
          onStartScan = onStartScan,
          onRequestDeleteAll = { showDeleteConfirm = true },
          onPauseResume = onPauseResume,
          onStopJob = onStopJob,
          onOpenBrowser = onOpenBrowser,
          onRequestLogout = { showLogoutConfirm = true },
          onSeeAllList = { selectedTab = 1 },
          onSelectPreset = onSelectPreset,
          onToggleDryRun = onToggleDryRun,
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
    val dryNote = if (state.settings.dryRun) "\n\n(Mode Simulasi aktif — tidak menghapus repost asli.)" else ""

    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = CardWhite,
      title = { Text("Hapus Semua Repost?", color = InkPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "RepostSweep akan menghapus $countLabel dengan jeda acak aman (${state.settings.minDelaySec}–${state.settings.maxDelaySec} detik). Kamu bisa lihat countdown angka langsung & Pause/Stop kapan saja.$dryNote",
          color = InkSecondary,
          fontSize = 13.5.sp,
          lineHeight = 20.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onStartDeleteAll()
          },
          colors = ButtonDefaults.buttonColors(containerColor = AccentRose, contentColor = Color.White),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Ya, Delete All", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Batal", color = InkSecondary)
        }
      }
    )
  }

  // Logout Confirmation Dialog
  if (showLogoutConfirm) {
    val handle = state.account?.username?.let { "@$it" } ?: "akun TikTok ini"
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      containerColor = CardWhite,
      title = { Text("Log Out dari Akun?", color = InkPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "Kamu akan keluar dari $handle. Semua cookie sesi TikTok dan riwayat scan akan dihapus bersih dari perangkat.",
          color = InkSecondary,
          fontSize = 13.5.sp,
          lineHeight = 20.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLogoutConfirm = false
            onLogout()
          },
          colors = ButtonDefaults.buttonColors(containerColor = AccentRose, contentColor = Color.White),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Ya, Log Out", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirm = false }) {
          Text("Batal", color = InkSecondary)
        }
      }
    )
  }
}

/* ---------------- Tab 1: Beranda (Royal Blue Hero + Overlapping Floating White Card + Ticket Summary) ---------------- */

@Composable
private fun HomeTab(
  state: SweepUiState,
  onStartScan: () -> Unit,
  onRequestDeleteAll: () -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit,
  onSeeAllList: () -> Unit,
  onSelectPreset: (DelayPreset) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit
) {
  var heroTab by remember { mutableIntStateOf(0) } // 0 = Kontrol Utama, 1 = Cepat & Aman
  val username = state.account?.username ?: "akun_tiktok"
  val initials = username.take(2).uppercase().ifEmpty { "TT" }
  val isDemo = state.authState == AuthState.DEMO_MODE
  val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
  val etaSec = SweepLogic.estimateRemainingSeconds(state.stats.remaining, state.settings)
  val isDeletingOrPaused = state.mode == EngineMode.DELETING ||
    state.mode == EngineMode.PAUSED ||
    state.mode == EngineMode.CAPTCHA_PAUSED

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    // 1. Curved Royal Blue Greeting Hero Header (exact vibe of reference screenshot #1!)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(176.dp)
        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
        .background(Brush.linearGradient(listOf(BrandBlueDark, BrandBlue, BrandBlueLight)))
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.08f),
          radius = size.width * 0.36f,
          center = Offset(size.width * 0.90f, size.height * 0.15f)
        )
        drawCircle(
          color = AccentSky.copy(alpha = 0.22f),
          radius = size.width * 0.22f,
          center = Offset(size.width * 0.14f, size.height * 0.90f)
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // User Avatar Circle
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.White)
            .padding(2.dp)
            .clip(CircleShape)
            .background(BrandBlueSoft),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = initials,
            color = BrandBlueDark,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = timeGreetingIndonesian(),
            color = Color.White.copy(alpha = 0.84f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "@$username",
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 17.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isDemo) {
              Spacer(Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(StatusAmberWarm)
                  .padding(horizontal = 6.dp, vertical = 1.dp)
              ) {
                Text("DEMO", color = InkPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
              }
            }
          }
        }

        if (!isDemo) {
          HeaderCircleIconButton(
            icon = Icons.Rounded.Language,
            contentDescription = "Browser TikTok",
            onClick = onOpenBrowser
          )
          Spacer(Modifier.width(8.dp))
        }

        HeaderCircleIconButton(
          icon = Icons.AutoMirrored.Rounded.Logout,
          contentDescription = "Log Out",
          onClick = onRequestLogout
        )
      }
    }

    // 2. Overlapping Floating Pure White Hero Card
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .offset(y = (-48).dp),
      shape = RoundedCornerShape(26.dp),
      color = CardWhite,
      shadowElevation = 10.dp,
      border = BorderStroke(1.dp, BorderCard)
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Segmented Pill Switch inside Floating Card
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(InputSurface)
            .padding(4.dp)
        ) {
          HomeSegmentPill("Scan & Hapus", heroTab == 0, { heroTab = 0 }, Modifier.weight(1f))
          HomeSegmentPill("Kecepatan", heroTab == 1, { heroTab = 1 }, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        if (heroTab == 0) {
          // Safety Alert if CAPTCHA/rate-limit triggered
          if (state.mode == EngineMode.CAPTCHA_PAUSED && state.safetyAlert != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StatusAmberSoft)
                .padding(12.dp)
            ) {
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Verifikasi Diperlukan", color = StatusAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(state.safetyAlert.message, color = InkPrimary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = onOpenBrowser,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                  ) {
                    Text("Buka Verifikasi", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                  OutlinedButton(
                    onClick = onPauseResume,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusAmber)
                  ) {
                    Text("Lanjutkan", color = StatusAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                }
              }
            }
            Spacer(Modifier.height(14.dp))
          }

          // Animated Circular Countdown Ring (1.000 -> 0)
          RepostCountdownRing(
            mode = state.mode,
            stats = state.stats,
            hasCompletedScan = state.hasCompletedScan,
            isDryRun = state.settings.dryRun
          )

          Spacer(Modifier.height(10.dp))

          Text(
            text = state.stats.currentAction,
            color = InkPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )

          Spacer(Modifier.height(8.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (state.stats.remaining > 0 && !isDemo) {
              SoftPillChip("ETA ~${SweepLogic.formatDuration(etaSec)}", BrandBlueSoft, BrandBlue)
            }
            if (state.stats.currentDelayMs > 0L && state.mode == EngineMode.DELETING) {
              val secStr = String.format("%.1f", state.stats.currentDelayMs / 1000.0)
              SoftPillChip(
                if (state.stats.cooldownActive) "Cooldown ${secStr}d" else "Jeda ${secStr}d",
                StatusAmberSoft,
                StatusAmber
              )
            }
            if (state.settings.dryRun) {
              SoftPillChip("Simulasi ON", StatusAmberSoft, StatusAmber)
            }
          }

          Spacer(Modifier.height(18.dp))

          // Primary CTA Buttons
          when {
            state.mode == EngineMode.SCANNING -> {
              OutlinedButton(
                onClick = onStopJob,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, AccentRose)
              ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, tint = AccentRose)
                Spacer(Modifier.width(8.dp))
                Text("Hentikan Scan", color = AccentRose, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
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
                  shape = RoundedCornerShape(16.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPaused) BrandBlue else StatusAmberSoft,
                    contentColor = if (isPaused) Color.White else StatusAmber
                  )
                ) {
                  Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(if (isPaused) "Lanjutkan" else "Jeda", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                OutlinedButton(
                  onClick = onStopJob,
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(1.5.dp, AccentRose)
                ) {
                  Icon(Icons.Rounded.Stop, contentDescription = null, tint = AccentRose)
                  Spacer(Modifier.width(6.dp))
                  Text("Stop", color = AccentRose, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
              }
            }

            state.mode == EngineMode.COMPLETED -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Button(
                  onClick = onExportCsv,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
                ) {
                  Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Export CSV", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = onExportJson,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, DividerLight)
                ) {
                  Icon(Icons.Rounded.Download, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("JSON", color = InkPrimary, fontWeight = FontWeight.Bold)
                }
              }
              Spacer(Modifier.height(8.dp))
              TextButton(onClick = onStartScan) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan Ulang Profil", color = BrandBlue, fontWeight = FontWeight.SemiBold)
              }
            }

            state.hasCompletedScan && state.stats.remaining > 0 -> {
              Button(
                onClick = onRequestDeleteAll,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentRose, contentColor = Color.White)
              ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Delete All Repost (${formatNumberId(state.stats.remaining)})",
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp
                )
              }
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = onStartScan,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DividerLight)
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan Ulang Repost", color = BrandBlue, fontWeight = FontWeight.SemiBold)
              }
            }

            else -> {
              Button(
                onClick = onStartScan,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
              ) {
                Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan Semua Repost", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
              }
            }
          }
        } else {
          // Quick Speed & Dry-Run Panel right inside the Home floating card!
          Text(
            text = "Pilih Kecepatan Anti-Limit",
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DelayPreset.entries.forEach { preset ->
              val active = state.settings.minDelaySec == preset.minSec &&
                state.settings.maxDelaySec == preset.maxSec
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (active) BrandBlueSoft else InputSurface)
                  .border(1.5.dp, if (active) BrandBlue else Color.Transparent, RoundedCornerShape(14.dp))
                  .clickable { onSelectPreset(preset) }
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = preset.label,
                  color = if (active) BrandBlueDark else InkPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp
                )
                if (active) {
                  Icon(Icons.Rounded.Verified, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
          Spacer(Modifier.height(14.dp))
          HorizontalDivider(color = DividerLight)
          Spacer(Modifier.height(10.dp))
          LightSwitchRow(
            title = "Mode Simulasi (Dry Run)",
            subtitle = "Tes alur hapus tanpa menghapus sungguhan",
            checked = state.settings.dryRun,
            onCheckedChange = onToggleDryRun
          )
        }
      }
    }

    // 3. "Ringkasan Repost" Section with Golden-Striped Ticket Card (exact homage to Reference #1!)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .offset(y = (-28).dp)
        .padding(horizontal = 18.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Ringkasan Pembersihan",
            color = InkPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.5.sp
          )
          Text(
            text = "Pantau progres dari total scan hingga 0",
            color = InkSecondary,
            fontSize = 12.sp
          )
        }
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, BrandBlue.copy(alpha = 0.4f), CircleShape)
            .clickable(onClick = onSeeAllList)
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Lihat Daftar", color = BrandBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
      }

      Spacer(Modifier.height(12.dp))

      // Ticket-Style Accent Summary Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, BorderCard)
      ) {
        Row(modifier = Modifier.fillMaxWidth()) {
          // Warm Golden Left Accent Strip (like screenshot #1's flight ticket card!)
          Box(
            modifier = Modifier
              .width(56.dp)
              .height(122.dp)
              .background(
                Brush.verticalGradient(listOf(StatusAmberWarm.copy(alpha = 0.45f), StatusAmberSoft))
              ),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(CardWhite),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                tint = StatusAmber,
                modifier = Modifier.size(19.dp)
              )
            }
          }

          Column(
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text("Total Scan", color = InkMuted, fontSize = 11.sp)
                Text(
                  text = formatNumberId(state.stats.totalScanned),
                  color = InkPrimary,
                  fontWeight = FontWeight.ExtraBold,
                  fontFamily = FontFamily.Monospace,
                  fontSize = 22.sp
                )
              }

              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(BrandBlue),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp)
                )
              }

              Column(horizontalAlignment = Alignment.End) {
                Text("Tersisa", color = InkMuted, fontSize = 11.sp)
                Text(
                  text = formatNumberId(state.stats.remaining),
                  color = if (state.stats.remaining == 0 && state.stats.totalScanned > 0) StatusGreen else BrandBlue,
                  fontWeight = FontWeight.ExtraBold,
                  fontFamily = FontFamily.Monospace,
                  fontSize = 22.sp
                )
              }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = DividerLight)
            Spacer(Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "${if (state.settings.dryRun) "Simulasi" else "Terhapus"}: ${formatNumberId(doneCount)}",
                color = StatusGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
              )
              Text(
                text = "Gagal/Lewat: ${formatNumberId(state.stats.failed)}",
                color = if (state.stats.failed > 0) AccentRose else InkSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp
              )
            }
          }
        }
      }

      // Preview horizontal cards of scanned items (inspired by Screenshot #2!)
      if (state.items.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Repost Terdeteksi",
            color = InkPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp
          )
          Text(
            text = "Lihat Semua",
            color = BrandBlue,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            modifier = Modifier.clickable(onClick = onSeeAllList)
          )
        }
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          state.items.take(8).forEach { item ->
            MiniRepostPreviewCard(item)
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

/* ---------------- Tab 2: Daftar Repost & Export (Reference Screenshot #2 Style!) ---------------- */

@Composable
private fun RepostListTab(
  state: SweepUiState,
  onExportCsv: (deletedOnly: Boolean) -> Unit,
  onExportJson: (deletedOnly: Boolean) -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  var filterIndex by remember { mutableIntStateOf(0) } // 0=Semua, 1=Tersisa, 2=Terhapus, 3=Gagal

  val filtered = remember(state.items, searchQuery, filterIndex) {
    val byStatus = when (filterIndex) {
      1 -> state.items.filter { it.status == RepostStatus.QUEUED }
      2 -> state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
      3 -> state.items.filter { it.status == RepostStatus.FAILED }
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
      .background(PageCanvas)
      .statusBarsPadding()
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Clean Light Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Daftar Repost",
          color = InkPrimary,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 22.sp
        )
        Text(
          text = "${formatNumberId(state.items.size)} video dipindai • @${state.account?.username ?: "tiktok"}",
          color = BrandBlue,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallExportChip("CSV") { onExportCsv(filterIndex == 2) }
        SmallExportChip("JSON") { onExportJson(filterIndex == 2) }
      }
    }

    // Soft Rounded Pill Search Bar (exact look of Screenshot #2!)
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary) },
      placeholder = { Text("Cari @author atau deskripsi...", color = InkMuted, fontSize = 13.5.sp) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrandBlue,
        unfocusedBorderColor = Color.Transparent,
        focusedContainerColor = CardWhite,
        unfocusedContainerColor = CardWhite,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary
      )
    )

    // Horizontal Royal Blue / White Filter Pills (exact look of Screenshot #2!)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      CategoryFilterChip("Semua", filterIndex == 0) { filterIndex = 0 }
      CategoryFilterChip("Tersisa", filterIndex == 1) { filterIndex = 1 }
      CategoryFilterChip("Terhapus", filterIndex == 2) { filterIndex = 2 }
      CategoryFilterChip("Gagal", filterIndex == 3) { filterIndex = 3 }
    }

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
          color = InkMuted,
          fontSize = 13.5.sp,
          textAlign = TextAlign.Center
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          LightRepostRowCard(item)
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
      .background(PageCanvas)
      .statusBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Text(
      text = "Pengaturan",
      color = InkPrimary,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 22.sp
    )

    // Anti-Limit Settings Card
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      border = BorderStroke(1.dp, BorderCard),
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Jeda Anti-Limit", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
          SoftPillChip(
            "${String.format("%.1f", state.settings.minDelaySec)}–${String.format("%.1f", state.settings.maxDelaySec)}d",
            BrandBlueSoft,
            BrandBlue
          )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          DelayPreset.entries.forEach { preset ->
            val active = state.settings.minDelaySec == preset.minSec &&
              state.settings.maxDelaySec == preset.maxSec
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(if (active) BrandBlue else InputSurface)
                .clickable { onSelectPreset(preset) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = preset.label.substringBefore(" "),
                color = if (active) Color.White else InkSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        Text("Jeda Minimum: ${String.format("%.1f", state.settings.minDelaySec)} detik", color = InkSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.minDelaySec,
          onValueChange = { onMinDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = 1.0f..10.0f,
          colors = SliderDefaults.colors(thumbColor = BrandBlue, activeTrackColor = BrandBlue)
        )

        Text("Jeda Maksimum: ${String.format("%.1f", state.settings.maxDelaySec)} detik", color = InkSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.maxDelaySec,
          onValueChange = { onMaxDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = state.settings.minDelaySec..15.0f,
          colors = SliderDefaults.colors(thumbColor = AccentRose, activeTrackColor = AccentRose)
        )

        Spacer(Modifier.height(4.dp))
        Text("Batas Hapus per Sesi", color = InkSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(0 to "Semua", 50 to "50", 100 to "100", 250 to "250", 500 to "500").forEach { (lim, lbl) ->
            val active = state.settings.maxPerSession == lim
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(if (active) BrandBlue else InputSurface)
                .clickable { onMaxSessionChange(lim) }
                .padding(vertical = 7.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(lbl, color = if (active) Color.White else InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = DividerLight)
        Spacer(Modifier.height(10.dp))

        LightSwitchRow(
          title = "Istirahat Otomatis (Cooldown)",
          subtitle = "Jeda ekstra ${state.settings.cooldownSec}d tiap ${state.settings.cooldownEvery} repost dihapus",
          checked = state.settings.cooldownEnabled,
          onCheckedChange = onToggleCooldown
        )
        Spacer(Modifier.height(10.dp))
        LightSwitchRow(
          title = "Mode Simulasi (Dry Run)",
          subtitle = "Tes alur hapus tanpa menghapus repost sungguhan",
          checked = state.settings.dryRun,
          onCheckedChange = onToggleDryRun
        )
      }
    }

    // Live Activity Logs Card
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      border = BorderStroke(1.dp, BorderCard),
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Log Aktivitas (${state.logs.size})", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
          TextButton(onClick = onClearLogs) {
            Text("Bersihkan", color = BrandBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        if (state.logs.isEmpty()) {
          Text("Belum ada log aktivitas.", color = InkMuted, fontSize = 12.5.sp)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.logs.takeLast(10).asReversed().forEach { entry ->
              LightLogRow(entry)
            }
          }
        }
      }
    }

    // Account & Log Out Card
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      border = BorderStroke(1.dp, BorderCard),
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text("Akun & Sesi TikTok", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Terhubung sebagai @${state.account?.username ?: "akun_tiktok"}",
          color = InkSecondary,
          fontSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))
        if (state.authState != AuthState.DEMO_MODE) {
          OutlinedButton(
            onClick = onOpenBrowser,
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.5f))
          ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buka Browser TikTok", color = BrandBlue, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(8.dp))
        }
        Button(
          onClick = onRequestLogout,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = AccentRoseSoft, contentColor = AccentRoseDark)
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Log Out dari Akun TikTok", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

/* ---------------- Polished Light Reusable Components ---------------- */

@Composable
private fun HeaderCircleIconButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .size(40.dp)
      .clip(CircleShape)
      .background(Color.White.copy(alpha = 0.18f))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(20.dp))
  }
}

@Composable
private fun HomeSegmentPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(if (selected) BrandBlue else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(vertical = 9.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (selected) Color.White else InkSecondary,
      fontWeight = FontWeight.Bold,
      fontSize = 12.5.sp
    )
  }
}

@Composable
private fun SoftPillChip(text: String, bg: Color, fg: Color) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .background(bg)
      .padding(horizontal = 10.dp, vertical = 4.dp)
  ) {
    Text(text, color = fg, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun SmallExportChip(label: String, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .clip(CircleShape)
      .background(CardWhite)
      .border(1.dp, BrandBlue.copy(alpha = 0.35f), CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(Icons.Rounded.Download, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, color = BrandBlue, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
  }
}

@Composable
private fun CategoryFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .background(if (selected) BrandBlue else CardWhite)
      .border(1.dp, if (selected) BrandBlue else DividerLight, CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 8.dp)
  ) {
    Text(
      text = label,
      color = if (selected) Color.White else InkSecondary,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.5.sp
    )
  }
}

@Composable
private fun MiniRepostPreviewCard(item: RepostRecord) {
  val (bg, fg) = when (item.status) {
    RepostStatus.QUEUED -> BrandBlueSoft to BrandBlue
    RepostStatus.DELETED -> StatusGreenSoft to StatusGreen
    RepostStatus.DRY_RUN -> StatusAmberSoft to StatusAmber
    RepostStatus.FAILED -> AccentRoseSoft to AccentRoseDark
  }

  Card(
    modifier = Modifier.width(164.dp),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    border = BorderStroke(1.dp, BorderCard)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Text(item.status.label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        if (item.views.isNotEmpty()) {
          Text(item.views, color = InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = item.author.ifEmpty { item.id },
        color = InkPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = item.description.ifEmpty { "Video repost" },
        color = InkSecondary,
        fontSize = 11.5.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 15.sp
      )
    }
  }
}

@Composable
private fun LightRepostRowCard(item: RepostRecord) {
  val (bg, fg) = when (item.status) {
    RepostStatus.QUEUED -> BrandBlueSoft to BrandBlue
    RepostStatus.DELETED -> StatusGreenSoft to StatusGreen
    RepostStatus.DRY_RUN -> StatusAmberSoft to StatusAmber
    RepostStatus.FAILED -> AccentRoseSoft to AccentRoseDark
  }
  val initials = item.author.removePrefix("@").take(2).uppercase().ifEmpty { "RP" }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, BorderCard),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(BrandBlueSoft),
        contentAlignment = Alignment.Center
      ) {
        Text(initials, color = BrandBlue, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.author.ifEmpty { item.id },
          color = InkPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = item.description.ifEmpty { "Video repost" },
          color = InkSecondary,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Spacer(Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(bg)
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text(item.status.label, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun LightSwitchRow(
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
        checkedThumbColor = Color.White,
        checkedTrackColor = BrandBlue
      )
    )
  }
}

@Composable
private fun LightLogRow(entry: LogEntry) {
  val accent = when (entry.level) {
    LogLevel.INFO -> InkMuted
    LogLevel.SCAN -> BrandBlue
    LogLevel.SUCCESS -> StatusGreen
    LogLevel.WAIT -> AccentViolet
    LogLevel.WARN -> StatusAmber
    LogLevel.ERROR -> AccentRose
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(InputSurface)
      .padding(horizontal = 10.dp, vertical = 8.dp),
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
      color = InkMuted,
      fontFamily = FontFamily.Monospace,
      fontSize = 10.5.sp
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = entry.message,
      color = InkPrimary,
      fontSize = 11.5.sp,
      modifier = Modifier.weight(1f)
    )
  }
}
