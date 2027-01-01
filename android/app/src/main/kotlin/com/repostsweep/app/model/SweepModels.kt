package com.repostsweep.app.model

enum class EngineMode {
  IDLE,
  SCANNING,
  DELETING,
  PAUSED,
  CAPTCHA_PAUSED
}

enum class DelayPreset(
  val label: String,
  val minSec: Float,
  val maxSec: Float,
  val cooldownEvery: Int,
  val cooldownSec: Int
) {
  EXTRA_SAFE("Ekstra Aman (4–7d)", 4.0f, 7.0f, 15, 18),
  SAFE("Aman (2.5–4.5d)", 2.5f, 4.5f, 25, 12),
  FAST("Cepat (1.5–3d)", 1.5f, 3.0f, 30, 10)
}

enum class RepostStatus(val label: String, val exportKey: String) {
  QUEUED("Antre", "queued"),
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

data class SweepSettings(
  val minDelaySec: Float = 2.5f,
  val maxDelaySec: Float = 4.5f,
  val cooldownEnabled: Boolean = true,
  val cooldownEvery: Int = 25,
  val cooldownSec: Int = 12,
  val maxPerSession: Int = 0, // 0 = delete all
  val dryRun: Boolean = false
)

data class RepostRecord(
  val id: String,
  val author: String = "",
  val description: String = "",
  val views: String = "",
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
  val currentDelayMs: Long = 0L,
  val cooldownActive: Boolean = false,
  val currentAction: String = "Siap memindai repost TikTok kamu"
)

data class SweepUiState(
  val serviceConnected: Boolean = false,
  val tiktokInstalled: Boolean = false,
  val tiktokPackageName: String? = null,
  val tiktokInForeground: Boolean = false,
  val detectedHandle: String? = null,
  val detectedLoggedOut: Boolean = false,
  val overlayVisible: Boolean = false,
  val mode: EngineMode = EngineMode.IDLE,
  val safetyAlert: SafetyAlert? = null,
  val settings: SweepSettings = SweepSettings(),
  val stats: SweepStats = SweepStats(),
  val items: List<RepostRecord> = emptyList(),
  val logs: List<LogEntry> = emptyList()
)
