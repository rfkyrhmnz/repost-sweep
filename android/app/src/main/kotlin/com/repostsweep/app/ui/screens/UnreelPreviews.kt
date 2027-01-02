package com.repostsweep.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepStats
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.model.TikTokAccount
import com.repostsweep.app.ui.theme.UnreelTheme

private val samplePreviewItems = listOf(
  RepostRecord(
    id = "7401",
    author = "kuliner_nusantara",
    description = "Resep mi pedas rumahan 5 menit langsung jadi",
    views = "124.5K",
    year = "2026",
    status = RepostStatus.QUEUED
  ),
  RepostRecord(
    id = "7402",
    author = "desain_uiux",
    description = "Tips bikin dark glass UI modern pakai Compose",
    views = "89.2K",
    year = "2026",
    status = RepostStatus.QUEUED
  ),
  RepostRecord(
    id = "7403",
    author = "travel_bali",
    description = "Momen sunset terbaik Uluwatu akhir pekan",
    views = "312.0K",
    year = "2025",
    status = RepostStatus.QUEUED
  ),
  RepostRecord(
    id = "7404",
    author = "musik_indie",
    description = "Cover gitar akustik tengah malam bikin tenang",
    views = "45.8K",
    year = "2026",
    status = RepostStatus.QUEUED
  ),
  RepostRecord(
    id = "7405",
    author = "tech_indonesia",
    description = "Review gadget terbaru 2026 worth it atau skip?",
    views = "510.1K",
    year = "2026",
    status = RepostStatus.DELETED
  )
)

private val samplePreviewLogs = listOf(
  LogEntry("08:10:12", LogLevel.INFO, "Terhubung ke akun TikTok @zrfkyyy."),
  LogEntry("08:10:14", LogLevel.SCAN, "Scan API langsung selesai: 48 repost (1 halaman)."),
  LogEntry("08:10:18", LogLevel.SUCCESS, "Turbo API aktif — menghapus super cepat."),
  LogEntry("08:10:21", LogLevel.SUCCESS, "Server TikTok mengonfirmasi 0 repost tersisa!")
)

@Preview(
  name = "Beranda",
  showBackground = true,
  backgroundColor = 0xFF050508,
  widthDp = 412,
  heightDp = 915
)
@Composable
fun BerandaPreview() {
  UnreelTheme {
    UnreelAppScreen(
      state = SweepUiState(
        authState = AuthState.GUEST,
        mode = EngineMode.IDLE
      ),
      onSelectLoginMethod = {},
      onEnterDemoMode = {},
      onStartScan = {},
      onStartDeleteAll = {},
      onPauseResume = {},
      onStopJob = {},
      onOpenBrowser = {},
      onLogout = {},
      onDismissCleanAlert = {},
      onClearLogs = {},
      initialTabIndex = 0
    )
  }
}

@Preview(
  name = "Scanning",
  showBackground = true,
  backgroundColor = 0xFF050508,
  widthDp = 412,
  heightDp = 915
)
@Composable
fun ScanningPreview() {
  UnreelTheme {
    UnreelAppScreen(
      state = SweepUiState(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(username = "zrfkyyy", nickname = "Rifky"),
        mode = EngineMode.SCANNING,
        items = samplePreviewItems,
        stats = SweepStats(
          totalScanned = 32,
          remaining = 32,
          currentStep = "Memindai daftar repost langsung dari server..."
        )
      ),
      onSelectLoginMethod = {},
      onEnterDemoMode = {},
      onStartScan = {},
      onStartDeleteAll = {},
      onPauseResume = {},
      onStopJob = {},
      onOpenBrowser = {},
      onLogout = {},
      onDismissCleanAlert = {},
      onClearLogs = {},
      initialTabIndex = 0
    )
  }
}

@Preview(
  name = "Live Deleting",
  showBackground = true,
  backgroundColor = 0xFF050508,
  widthDp = 412,
  heightDp = 915
)
@Composable
fun LiveDeletingPreview() {
  val cleaned = listOf(
    samplePreviewItems[0].copy(status = RepostStatus.DELETED),
    samplePreviewItems[1].copy(status = RepostStatus.DELETED),
    samplePreviewItems[2].copy(status = RepostStatus.DELETED)
  )
  UnreelTheme {
    UnreelAppScreen(
      state = SweepUiState(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(username = "zrfkyyy", nickname = "Rifky"),
        hasCompletedScan = true,
        mode = EngineMode.DELETING,
        items = samplePreviewItems,
        recentlyCleaned = cleaned,
        stats = SweepStats(
          totalScanned = 48,
          deleted = 36,
          remaining = 12,
          failed = 0,
          activeRemovingId = "7404",
          currentStep = "Menghapus super cepat (36/48)..."
        )
      ),
      onSelectLoginMethod = {},
      onEnterDemoMode = {},
      onStartScan = {},
      onStartDeleteAll = {},
      onPauseResume = {},
      onStopJob = {},
      onOpenBrowser = {},
      onLogout = {},
      onDismissCleanAlert = {},
      onClearLogs = {},
      initialTabIndex = 0
    )
  }
}

@Preview(
  name = "Daftar Repost",
  showBackground = true,
  backgroundColor = 0xFF050508,
  widthDp = 412,
  heightDp = 915
)
@Composable
fun DaftarPreview() {
  UnreelTheme {
    UnreelAppScreen(
      state = SweepUiState(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(username = "zrfkyyy", nickname = "Rifky"),
        hasCompletedScan = true,
        mode = EngineMode.IDLE,
        items = samplePreviewItems,
        stats = SweepStats(
          totalScanned = 5,
          deleted = 1,
          remaining = 4,
          failed = 0
        )
      ),
      onSelectLoginMethod = {},
      onEnterDemoMode = {},
      onStartScan = {},
      onStartDeleteAll = {},
      onPauseResume = {},
      onStopJob = {},
      onOpenBrowser = {},
      onLogout = {},
      onDismissCleanAlert = {},
      onClearLogs = {},
      initialTabIndex = 1
    )
  }
}

@Preview(
  name = "Akun",
  showBackground = true,
  backgroundColor = 0xFF050508,
  widthDp = 412,
  heightDp = 915
)
@Composable
fun AkunPreview() {
  UnreelTheme {
    UnreelAppScreen(
      state = SweepUiState(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(username = "zrfkyyy", nickname = "Rifky Rahmana"),
        hasCompletedScan = true,
        mode = EngineMode.IDLE,
        items = samplePreviewItems,
        logs = samplePreviewLogs,
        stats = SweepStats(
          totalScanned = 48,
          deleted = 44,
          remaining = 4,
          totalCleanedAllTime = 342
        )
      ),
      onSelectLoginMethod = {},
      onEnterDemoMode = {},
      onStartScan = {},
      onStartDeleteAll = {},
      onPauseResume = {},
      onStopJob = {},
      onOpenBrowser = {},
      onLogout = {},
      onDismissCleanAlert = {},
      onClearLogs = {},
      initialTabIndex = 2
    )
  }
}
