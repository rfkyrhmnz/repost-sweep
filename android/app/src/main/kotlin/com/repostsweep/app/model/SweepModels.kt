package com.repostsweep.app.model

enum class AuthState {
  GUEST,
  LOGGING_IN,
  LOGGED_IN,
  DEMO_MODE
}

enum class LoginMethod(
  val title: String,
  val subtitle: String,
  val badge: String?,
  val url: String
) {
  QR_CODE(
    title = "Scan Kode QR TikTok",
    subtitle = "Scan QR langsung dari aplikasi TikTok kamu",
    badge = "Tercepat",
    url = "https://www.tiktok.com/login/qrcode"
  ),
  ALL_OPTIONS(
    title = "Google / Facebook / Lainnya",
    subtitle = "Buka semua pilihan login resmi di halaman TikTok",
    badge = null,
    url = "https://www.tiktok.com/login"
  ),
  PHONE_OR_EMAIL(
    title = "Nomor HP / Email / Username",
    subtitle = "Masuk memakai akun & kode verifikasi OTP",
    badge = null,
    url = "https://www.tiktok.com/login/phone-or-email/email"
  )
}

enum class EngineMode {
  IDLE,
  CHECKING_LOGIN,
  SCANNING,
  DELETING,
  PAUSED,
  CAPTCHA_PAUSED,
  COMPLETED
}

enum class DelayPreset(
  val label: String,
  val minSec: Float,
  val maxSec: Float,
  val cooldownEvery: Int,
  val cooldownSec: Int
) {
  INSTANT("Tanpa Jeda (0d)", 0.0f, 0.0f, 0, 0),
  FAST("Cepat (0.5–1.5d)", 0.5f, 1.5f, 40, 8),
  SAFE("Aman (2–4d)", 2.0f, 4.0f, 25, 12)
}

enum class RepostStatus(val label: String, val exportKey: String) {
  QUEUED("Tersisa", "queued"),
  DELETED("Terhapus", "deleted"),
  DRY_RUN("Simulasi", "dry_run"),
  FAILED("Gagal", "failed")
}

enum class LogLevel {
  INFO,
  SCAN,
  SUCCESS,
  WAIT,
  WARN,
  ERROR
}

enum class SafetyAlertType {
  CAPTCHA,
  RATE_LIMIT
}

data class SafetyAlert(
  val type: SafetyAlertType,
  val message: String
)

data class TikTokAccount(
  val username: String,
  val nickname: String = "",
  val avatarUrl: String? = null,
  val isDemo: Boolean = false
)

data class SweepSettings(
  val minDelaySec: Float = 0.0f,
  val maxDelaySec: Float = 0.0f,
  val cooldownEnabled: Boolean = false,
  val cooldownEvery: Int = 25,
  val cooldownSec: Int = 10,
  val maxPerSession: Int = 0, // 0 = delete all
  val dryRun: Boolean = false
)

data class RepostRecord(
  val id: String,
  val author: String = "",
  val description: String = "",
  val views: String = "",
  val thumbnailUrl: String = "",
  val year: String = "",
  val url: String = "",
  val status: RepostStatus = RepostStatus.QUEUED,
  val scannedAtIso: String = "",
  val deletedAtIso: String? = null,
  val errorNote: String = ""
)

data class LogEntry(
  val timestamp: String,
  val level: LogLevel,
  val message: String
)

data class SweepStats(
  val totalScanned: Int = 0,
  val deleted: Int = 0,
  val dryRunCount: Int = 0,
  val failed: Int = 0,
  val remaining: Int = 0,
  val totalCleanedAllTime: Int = 0,
  val currentDelayMs: Long = 0L,
  val cooldownActive: Boolean = false,
  val activeRemovingId: String? = null,
  val currentVideoLabel: String = "",
  val currentStep: String = "Siap memindai repost kamu",
  val lastError: String? = null
)

data class SweepUiState(
  val authState: AuthState = AuthState.GUEST,
  val activeLoginMethod: LoginMethod? = null,
  val account: TikTokAccount? = null,
  val webViewVisible: Boolean = false,
  val webViewTitle: String = "tiktok.com",
  val webViewUrl: String = "",
  val webViewLoading: Boolean = false,
  val hasCompletedScan: Boolean = false,
  val showCleanAlert: Boolean = false,
  val mode: EngineMode = EngineMode.IDLE,
  val safetyAlert: SafetyAlert? = null,
  val settings: SweepSettings = SweepSettings(),
  val stats: SweepStats = SweepStats(),
  val items: List<RepostRecord> = emptyList(),
  val recentlyCleaned: List<RepostRecord> = emptyList(),
  val logs: List<LogEntry> = emptyList()
)
