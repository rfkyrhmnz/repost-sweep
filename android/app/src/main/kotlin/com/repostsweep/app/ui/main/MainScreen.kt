package com.repostsweep.app.ui.main

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.theme.BorderSubtle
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
fun MainScreen(
  viewModel: MainScreenViewModel
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var selectedTab by remember { mutableIntStateOf(0) }
  var exportDeletedOnly by remember { mutableStateOf(false) }

  // Storage Access Framework launchers for saving CSV & JSON cleanly without extra permissions
  val csvExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val records = viewModel.recordsForExport(exportDeletedOnly)
        val csv = viewModel.buildExportCsv(exportDeletedOnly)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(csv.toByteArray(Charsets.UTF_8))
        }
        viewModel.logExportSuccess("CSV (${records.size} baris)", records.size)
        Toast.makeText(context, "CSV berhasil disimpan (${records.size} data)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Unknown error")
        Toast.makeText(context, "Gagal menyimpan CSV", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val jsonExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val records = viewModel.recordsForExport(exportDeletedOnly)
        val json = viewModel.buildExportJson(exportDeletedOnly)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
        }
        viewModel.logExportSuccess("JSON (${records.size} item)", records.size)
        Toast.makeText(context, "JSON berhasil disimpan (${records.size} data)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Unknown error")
        Toast.makeText(context, "Gagal menyimpan JSON", Toast.LENGTH_SHORT).show()
      }
    }
  }

  Scaffold(
    containerColor = ObsidianBg,
    topBar = { AppTopBar(state = state) },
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
          icon = { Text("⚡", fontSize = 16.sp) },
          label = { Text("Kontrol", fontSize = 11.sp) },
          colors = navColors
        )
        NavigationBarItem(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          icon = { Text("📋", fontSize = 16.sp) },
          label = { Text("Daftar (${state.items.size})", fontSize = 11.sp) },
          colors = navColors
        )
        NavigationBarItem(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          icon = { Text("📟", fontSize = 16.sp) },
          label = { Text("Log (${state.logs.size})", fontSize = 11.sp) },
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
        0 -> DashboardTab(
          state = state,
          onOpenAccessibility = { viewModel.openAccessibilitySettings(context) },
          onLaunchTikTok = {
            if (!viewModel.launchTikTokWithOverlay(context)) {
              Toast.makeText(context, "TikTok belum terpasang di HP ini", Toast.LENGTH_SHORT).show()
            }
          },
          onToggleOverlay = { show -> viewModel.toggleOverlay(show) },
          onPauseResume = { viewModel.pauseOrResume() },
          onStopJob = { viewModel.stopActiveJob() },
          onSelectPreset = { viewModel.applyPreset(it) },
          onMinDelayChange = { viewModel.updateMinDelay(it) },
          onMaxDelayChange = { viewModel.updateMaxDelay(it) },
          onMaxSessionChange = { viewModel.updateMaxPerSession(it) },
          onToggleCooldown = { viewModel.toggleCooldown(it) },
          onToggleDryRun = { viewModel.toggleDryRun(it) }
        )

        1 -> RepostListTab(
          state = state,
          exportDeletedOnly = exportDeletedOnly,
          onExportScopeChange = { exportDeletedOnly = it },
          onExportCsv = {
            val count = viewModel.recordsForExport(exportDeletedOnly).size
            if (count == 0) {
              Toast.makeText(context, "Belum ada data repost untuk di-export", Toast.LENGTH_SHORT).show()
            } else {
              val scope = if (exportDeletedOnly) "deleted" else "all"
              csvExportLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.csv")
            }
          },
          onExportJson = {
            val count = viewModel.recordsForExport(exportDeletedOnly).size
            if (count == 0) {
              Toast.makeText(context, "Belum ada data repost untuk di-export", Toast.LENGTH_SHORT).show()
            } else {
              val scope = if (exportDeletedOnly) "deleted" else "all"
              jsonExportLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.json")
            }
          },
          onResetData = { viewModel.resetSession() }
        )

        2 -> LogsTab(
          logs = state.logs,
          onClearLogs = { viewModel.clearLogs() },
          onResetSession = { viewModel.resetSession() },
          canReset = state.mode == EngineMode.IDLE
        )
      }
    }
  }
}

@Composable
private fun AppTopBar(state: SweepUiState) {
  val (pillLabel, pillColor, pillBg) = when {
    state.mode == EngineMode.SCANNING -> Triple("Scanning...", TikTokCyan, TikTokCyanSoft)
    state.mode == EngineMode.DELETING -> Triple(
      if (state.settings.dryRun) "Simulasi..." else "Menghapus...",
      TikTokRose,
      TikTokRoseSoft
    )
    state.mode == EngineMode.PAUSED -> Triple("Dijeda", StatusAmber, StatusAmberSoft)
    state.mode == EngineMode.CAPTCHA_PAUSED -> Triple("Verifikasi!", StatusAmber, StatusAmberSoft)
    state.serviceConnected -> Triple("Siap", StatusGreen, StatusGreenSoft)
    else -> Triple("Perlu Izin", StatusAmber, StatusAmberSoft)
  }

  Surface(
    color = SurfaceDark,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                Brush.linearGradient(listOf(TikTokCyan, TikTokRose))
              ),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "RS",
              color = ObsidianBg,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.sp
            )
          }
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = "RepostSweep",
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp
            )
            Text(
              text = state.detectedHandle ?: "TikTok Repost Cleaner",
              color = TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(pillBg)
            .border(1.dp, pillColor.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(pillColor)
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = pillLabel,
            color = pillColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp
          )
        }
      }
      HorizontalDivider(color = BorderSubtle)
    }
  }
}

@Composable
private fun DashboardTab(
  state: SweepUiState,
  onOpenAccessibility: () -> Unit,
  onLaunchTikTok: () -> Unit,
  onToggleOverlay: (Boolean) -> Unit,
  onPauseResume: () -> Unit,
  onStopJob: () -> Unit,
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Setup & Launch TikTok Card
    DarkCard {
      Text(
        text = "Koneksi Aplikasi TikTok",
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp
      )
      Spacer(Modifier.height(8.dp))

      SetupChecklistRow(
        title = "1. Layanan Aksesibilitas",
        subtitle = if (state.serviceConnected) {
          "Aktif — siap mengontrol panel melayang di atas TikTok"
        } else {
          "Diperlukan untuk membaca tab Repost & klik Hapus otomatis"
        },
        ok = state.serviceConnected,
        actionLabel = if (state.serviceConnected) null else "Aktifkan",
        onAction = onOpenAccessibility
      )

      Spacer(Modifier.height(8.dp))

      SetupChecklistRow(
        title = "2. Aplikasi TikTok Asli",
        subtitle = when {
          !state.tiktokInstalled -> "TikTok belum terdeteksi — install dari Play Store"
          state.detectedHandle != null -> "Terhubung sebagai ${state.detectedHandle} (100% lokal)"
          else -> "Terpasang (${state.tiktokPackageName}) — login langsung di aplikasi TikTok"
        },
        ok = state.tiktokInstalled,
        actionLabel = null,
        onAction = {}
      )

      Spacer(Modifier.height(12.dp))

      Button(
        onClick = {
          if (!state.serviceConnected) onOpenAccessibility() else onLaunchTikTok()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(46.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (state.serviceConnected) TikTokRose else StatusAmber,
          contentColor = if (state.serviceConnected) Color.White else ObsidianBg
        )
      ) {
        Text(
          text = if (state.serviceConnected) {
            "Buka TikTok & Munculkan Panel Melayang"
          } else {
            "Aktifkan Izin Aksesibilitas Dulu"
          },
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp
        )
      }

      if (state.serviceConnected) {
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
          onClick = { onToggleOverlay(!state.overlayVisible) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.45f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokCyan)
        ) {
          Text(
            text = if (state.overlayVisible) "Sembunyikan Panel Melayang" else "Tampilkan Panel Melayang Sekarang",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = "🔒 100% berjalan lokal di HP kamu — tanpa simpan password TikTok.",
        color = TextMuted,
        fontSize = 11.sp
      )
    }

    // 2. Safety / CAPTCHA Alert Banner
    if (state.mode == EngineMode.CAPTCHA_PAUSED && state.safetyAlert != null) {
      Card(
        colors = CardDefaults.cardColors(containerColor = StatusAmberSoft),
        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp)
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "⚠ Verifikasi / Anti-Limit Terdeteksi",
            color = StatusAmber,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = state.safetyAlert.message,
            color = Color(0xFFFDE68A),
            fontSize = 12.sp
          )
          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onPauseResume,
              colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = ObsidianBg),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Text("Sudah Selesai — Lanjutkan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = onStopJob,
              border = BorderStroke(1.dp, BorderSubtle),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text("Stop", color = TextSecondary, fontSize = 12.sp)
            }
          }
        }
      }
    }

    // 3. Real-Time KPI Stats Grid
    val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
    val doneLabel = if (state.settings.dryRun) "Simulasi" else "Terhapus"
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      KpiCard("Terdeteksi", state.stats.totalScanned, TikTokCyan, Modifier.weight(1f))
      KpiCard(doneLabel, doneCount, StatusGreen, Modifier.weight(1f))
      KpiCard("Tersisa", state.stats.remaining, TextPrimary, Modifier.weight(1f))
      KpiCard("Gagal", state.stats.failed, TikTokRose, Modifier.weight(1f))
    }

    // 4. Progress & Active Session Controls
    val processed = doneCount + state.stats.failed
    val progress = if (state.stats.totalScanned > 0) {
      (processed.toFloat() / state.stats.totalScanned.toFloat()).coerceIn(0f, 1f)
    } else if (state.mode == EngineMode.SCANNING) {
      0.2f
    } else {
      0f
    }
    val etaSec = SweepLogic.estimateRemainingSeconds(state.stats.remaining, state.settings)

    DarkCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = state.stats.currentAction,
          color = TextPrimary,
          fontSize = 12.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "${(progress * 100).roundToInt()}%",
          color = TikTokCyan,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp
        )
      }

      Spacer(Modifier.height(8.dp))
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(99.dp)),
        color = TikTokCyan,
        trackColor = Color(0x18FFFFFF)
      )

      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetaPill(if (etaSec > 0) "ETA: ~${SweepLogic.formatDuration(etaSec)}" else "ETA: —", TextSecondary)
        if (state.stats.currentDelayMs > 0L && state.mode == EngineMode.DELETING) {
          val secStr = String.format("%.1f", state.stats.currentDelayMs / 1000.0)
          MetaPill(
            if (state.stats.cooldownActive) "Cooldown: ${secStr}d" else "Jeda: ${secStr}d",
            TikTokCyan
          )
        }
        if (state.settings.dryRun) {
          MetaPill("Mode Simulasi ON", StatusAmber)
        }
      }

      if (state.mode != EngineMode.IDLE) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (state.mode != EngineMode.SCANNING) {
            val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
            OutlinedButton(
              onClick = onPauseResume,
              modifier = Modifier.weight(1f),
              border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.6f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAmber),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(if (isPaused) "Lanjutkan" else "Jeda (Pause)", fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = onStopJob,
            modifier = Modifier.weight(1f),
            border = BorderStroke(1.dp, TikTokRose.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokRose),
            shape = RoundedCornerShape(8.dp)
          ) {
            Text("Stop", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // 5. Anti-Limit Settings Card
    DarkCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Pengaturan Jeda Anti-Limit",
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
        Text(
          text = "${String.format("%.1f", state.settings.minDelaySec)}–${String.format("%.1f", state.settings.maxDelaySec)}d",
          color = TikTokCyan,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp
        )
      }

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        DelayPreset.entries.forEach { preset ->
          val active = state.settings.minDelaySec == preset.minSec &&
            state.settings.maxDelaySec == preset.maxSec
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) TikTokCyanSoft else SurfaceElevated)
              .border(
                1.dp,
                if (active) TikTokCyan.copy(alpha = 0.6f) else BorderSubtle,
                RoundedCornerShape(8.dp)
              )
              .clickable { onSelectPreset(preset) }
              .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = preset.label,
              color = if (active) TikTokCyan else TextSecondary,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      Text(
        text = "Jeda Minimum: ${String.format("%.1f", state.settings.minDelaySec)} detik",
        color = TextSecondary,
        fontSize = 11.5.sp
      )
      Slider(
        value = state.settings.minDelaySec,
        onValueChange = { onMinDelayChange((it * 2f).roundToInt() / 2f) },
        valueRange = 1.0f..10.0f,
        colors = SliderDefaults.colors(thumbColor = TikTokCyan, activeTrackColor = TikTokCyan)
      )

      Text(
        text = "Jeda Maksimum: ${String.format("%.1f", state.settings.maxDelaySec)} detik",
        color = TextSecondary,
        fontSize = 11.5.sp
      )
      Slider(
        value = state.settings.maxDelaySec,
        onValueChange = { onMaxDelayChange((it * 2f).roundToInt() / 2f) },
        valueRange = state.settings.minDelaySec..15.0f,
        colors = SliderDefaults.colors(thumbColor = TikTokRose, activeTrackColor = TikTokRose)
      )

      Spacer(Modifier.height(4.dp))
      Text(
        text = "Batas Hapus per Sesi",
        color = TextSecondary,
        fontSize = 11.5.sp
      )
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0 to "Semua", 25 to "25", 50 to "50", 100 to "100", 250 to "250").forEach { (limit, lbl) ->
          val active = state.settings.maxPerSession == limit
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(7.dp))
              .background(if (active) TikTokRoseSoft else SurfaceElevated)
              .border(
                1.dp,
                if (active) TikTokRose.copy(alpha = 0.6f) else BorderSubtle,
                RoundedCornerShape(7.dp)
              )
              .clickable { onMaxSessionChange(limit) }
              .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = lbl,
              color = if (active) TikTokRose else TextSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      HorizontalDivider(color = BorderSubtle)
      Spacer(Modifier.height(8.dp))

      SettingsSwitchRow(
        title = "Istirahat Otomatis (Cooldown)",
        subtitle = "Jeda ekstra ${state.settings.cooldownSec} detik setiap ${state.settings.cooldownEvery} video dihapus",
        checked = state.settings.cooldownEnabled,
        onCheckedChange = onToggleCooldown
      )
      Spacer(Modifier.height(8.dp))
      SettingsSwitchRow(
        title = "Mode Simulasi (Dry Run)",
        subtitle = "Tes scan, jeda, log & export tanpa benar-benar menghapus repost",
        checked = state.settings.dryRun,
        onCheckedChange = onToggleDryRun
      )
    }

    // 6. Quick How-To Card
    DarkCard {
      Text(
        text = "Cara Pakai Singkat",
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "1. Aktifkan Layanan Aksesibilitas untuk RepostSweep.\n" +
          "2. Tekan 'Buka TikTok & Munculkan Panel Melayang'.\n" +
          "3. Pastikan sudah login di aplikasi TikTok, buka Profil → Tab Repost (atau tekan 'Buka Tab Repost Otomatis' di panel melayang).\n" +
          "4. Tekan 'Scan Repost' untuk menghitung total repost, lalu 'Hapus Semua' untuk membersihkan otomatis.\n" +
          "5. Kembali ke tab Daftar untuk Export CSV / JSON.",
        color = TextSecondary,
        fontSize = 12.sp,
        lineHeight = 18.sp
      )
    }
  }
}

@Composable
private fun RepostListTab(
  state: SweepUiState,
  exportDeletedOnly: Boolean,
  onExportScopeChange: (Boolean) -> Unit,
  onExportCsv: () -> Unit,
  onExportJson: () -> Unit,
  onResetData: () -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }

  val filtered = remember(state.items, searchQuery, exportDeletedOnly) {
    val base = if (exportDeletedOnly) {
      state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
    } else {
      state.items
    }
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) base else base.filter {
      it.author.lowercase().contains(q) ||
        it.description.lowercase().contains(q) ||
        it.id.lowercase().contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Export Controls Card
    DarkCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Export Riwayat Repost",
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp
        )
        TextButton(
          onClick = onResetData,
          enabled = state.mode == EngineMode.IDLE,
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
        ) {
          Text("Reset Data", color = TikTokRose, fontSize = 11.5.sp)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChipPill(
          label = "Semua (${state.items.size})",
          selected = !exportDeletedOnly,
          onClick = { onExportScopeChange(false) },
          modifier = Modifier.weight(1f)
        )
        val deletedCount = state.items.count {
          it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN
        }
        FilterChipPill(
          label = "Terhapus ($deletedCount)",
          selected = exportDeletedOnly,
          onClick = { onExportScopeChange(true) },
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onExportCsv,
          modifier = Modifier.weight(1f),
          border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.5f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokCyan),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("Export CSV", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        }
        OutlinedButton(
          onClick = onExportJson,
          modifier = Modifier.weight(1f),
          border = BorderStroke(1.dp, BorderSubtle),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("Export JSON", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Cari @author atau deskripsi video...", color = TextMuted, fontSize = 12.5.sp) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(10.dp),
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
            "Belum ada data repost.\nBuka TikTok lalu tekan 'Scan Repost' di panel melayang."
          } else {
            "Tidak ada repost yang cocok dengan filter ini."
          },
          color = TextMuted,
          fontSize = 12.5.sp
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(7.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          RepostRecordRow(item)
        }
      }
    }
  }
}

@Composable
private fun LogsTab(
  logs: List<LogEntry>,
  onClearLogs: () -> Unit,
  onResetSession: () -> Unit,
  canReset: Boolean
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Log Aktivitas Real-Time",
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp
      )
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = onClearLogs) {
          Text("Bersihkan", color = TextSecondary, fontSize = 12.sp)
        }
        TextButton(onClick = onResetSession, enabled = canReset) {
          Text("Reset Sesi", color = TikTokRose, fontSize = 12.sp)
        }
      }
    }

    if (logs.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "Belum ada log aktivitas.\nAktivitas scan & hapus akan tampil langsung di sini.",
          color = TextMuted,
          fontSize = 12.5.sp
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        items(logs.asReversed()) { entry ->
          LogEntryRow(entry)
        }
      }
    }
  }
}

/* ---------------- Reusable UI Components ---------------- */

@Composable
private fun DarkCard(content: @Composable () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(13.dp)) {
      content()
    }
  }
}

@Composable
private fun SetupChecklistRow(
  title: String,
  subtitle: String,
  ok: Boolean,
  actionLabel: String?,
  onAction: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(SurfaceElevated)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(CircleShape)
        .background(if (ok) StatusGreenSoft else StatusAmberSoft),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = if (ok) "✓" else "!",
        color = if (ok) StatusGreen else StatusAmber,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp
      )
    }
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
      Text(subtitle, color = TextSecondary, fontSize = 11.sp)
    }
    if (actionLabel != null) {
      Spacer(Modifier.width(8.dp))
      TextButton(
        onClick = onAction,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
      ) {
        Text(actionLabel, color = TikTokCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }
}

@Composable
private fun KpiCard(
  label: String,
  value: Int,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(12.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, color = TextSecondary, fontSize = 10.5.sp, maxLines = 1)
      Spacer(Modifier.height(3.dp))
      Text(
        text = value.toString(),
        color = accent,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp
      )
    }
  }
}

@Composable
private fun MetaPill(text: String, color: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(SurfaceElevated)
      .border(1.dp, BorderSubtle, RoundedCornerShape(6.dp))
      .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(text, color = color, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
  }
}

@Composable
private fun SettingsSwitchRow(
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
      Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
      Text(subtitle, color = TextSecondary, fontSize = 11.sp)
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
private fun FilterChipPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(if (selected) TikTokCyanSoft else SurfaceElevated)
      .border(1.dp, if (selected) TikTokCyan.copy(alpha = 0.55f) else BorderSubtle, RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 7.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (selected) TikTokCyan else TextSecondary,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold
    )
  }
}

@Composable
private fun RepostRecordRow(item: RepostRecord) {
  val (badgeBg, badgeFg) = when (item.status) {
    RepostStatus.QUEUED -> SurfaceElevated to TextSecondary
    RepostStatus.DELETED -> StatusGreenSoft to StatusGreen
    RepostStatus.DRY_RUN -> StatusAmberSoft to StatusAmber
    RepostStatus.FAILED -> TikTokRoseSoft to TikTokRose
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(SurfaceDark)
      .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.author.ifEmpty { item.id },
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = item.description.ifEmpty { "Video repost" },
        color = TextSecondary,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (item.errorNote.isNotEmpty()) {
        Text(
          text = item.errorNote,
          color = StatusAmber,
          fontSize = 10.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    Spacer(Modifier.width(8.dp))
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(99.dp))
        .background(badgeBg)
        .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
      Text(
        text = item.status.label,
        color = badgeFg,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

@Composable
private fun LogEntryRow(entry: LogEntry) {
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
      .background(SurfaceDark)
      .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(26.dp)
        .clip(RoundedCornerShape(99.dp))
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
