package com.repostsweep.app.data

import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Pure domain utilities for human-like anti-limit delays, ETA formatting,
 * RFC 4180 CSV export (with formula-injection guard), and structured JSON export.
 * Compatible down to Android 7.0 (API 24) without requiring desugaring.
 */
object SweepLogic {

  /**
   * Computes a human-like randomized delay in ms using a triangular distribution
   * (average of two uniform samples) bounded cleanly within [minSec, maxSec].
   */
  fun computeRandomDelayMs(
    minSec: Float,
    maxSec: Float,
    rng: () -> Double = { Random.nextDouble() }
  ): Long {
    val safeMin = max(0.0, if (minSec.isFinite()) minSec.toDouble() else 0.0)
    val rawMax = if (maxSec.isFinite()) maxSec.toDouble() else safeMin
    val safeMax = max(safeMin, rawMax)
    if (safeMax <= 0.0) return 0L

    val u1 = rng().coerceIn(0.0, 1.0)
    val u2 = rng().coerceIn(0.0, 1.0)
    val factor = (u1 + u2) / 2.0
    val seconds = safeMin + (safeMax - safeMin) * factor
    return (seconds * 1000.0).roundToLong()
  }

  /**
   * Determines whether an extra cooldown pause should run after `processedCount` deletions.
   */
  fun shouldTakeCooldown(processedCount: Int, settings: SweepSettings): Boolean {
    if (!settings.cooldownEnabled) return false
    return settings.cooldownEvery > 0 && processedCount > 0 && processedCount % settings.cooldownEvery == 0
  }

  /**
   * Estimates total remaining duration in seconds including UI tap overhead and cooldown pauses.
   */
  fun estimateRemainingSeconds(remainingCount: Int, settings: SweepSettings): Int {
    val count = max(0, remainingCount)
    if (count == 0) return 0

    val minSec = max(0.0f, settings.minDelaySec)
    val maxSec = max(minSec, settings.maxDelaySec)
    val avgDelay = (minSec + maxSec) / 2.0
    val tapOverhead = if (maxSec == 0.0f) 0.9 else 1.8
    val perItemSec = avgDelay + tapOverhead

    val cooldownTotal = if (settings.cooldownEnabled && settings.cooldownEvery > 0) {
      floor(count.toDouble() / settings.cooldownEvery).toInt() * max(5, settings.cooldownSec)
    } else {
      0
    }

    return (count * perItemSec + cooldownTotal).roundToInt()
  }

  /**
   * Formats seconds into compact Indonesian human-readable text (e.g., "44d", "2m 15d", "1j 5m").
   */
  fun formatDuration(totalSeconds: Int): String {
    val sec = max(0, totalSeconds)
    if (sec < 60) return "${sec}d"
    val hours = sec / 3600
    val minutes = (sec % 3600) / 60
    val remSec = sec % 60
    return when {
      hours > 0 && minutes > 0 -> "${hours}j ${minutes}m"
      hours > 0 -> "${hours}j"
      remSec > 0 -> "${minutes}m ${remSec}d"
      else -> "${minutes}m"
    }
  }

  fun currentTimestamp(now: Date = Date()): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(now)

  fun currentIsoUtc(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }.format(now)

  fun exportFileStamp(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(now)

  /**
   * RFC 4180 CSV cell sanitizer with Excel/Google Sheets formula-injection protection.
   */
  fun sanitizeCsvCell(value: String?): String {
    var str = (value ?: "").replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')
    if (str.isNotEmpty() && str[0] in charArrayOf('=', '+', '-', '@', '\t')) {
      str = "'$str"
    }
    return if (str.contains(',') || str.contains('"')) {
      "\"${str.replace("\"", "\"\"")}\""
    } else {
      str
    }
  }

  /**
   * Builds a UTF-8 BOM CSV string ready for Excel / Google Sheets.
   */
  fun buildExportCsv(records: List<RepostRecord>): String {
    val sb = StringBuilder()
    sb.append('\uFEFF')
    sb.append("no,item_id,author,description,views,status,scanned_at,deleted_at,error_note\r\n")
    records.forEachIndexed { index, item ->
      val normalizedAuthor = item.author.trim().let {
        if (it.isEmpty()) "" else if (it.startsWith("@")) it else "@$it"
      }
      val row = listOf(
        (index + 1).toString(),
        item.id,
        normalizedAuthor,
        item.description,
        item.views,
        item.status.exportKey,
        item.scannedAtIso,
        item.deletedAtIso ?: "",
        item.errorNote
      ).joinToString(",") { sanitizeCsvCell(it) }
      sb.append(row).append("\r\n")
    }
    return sb.toString()
  }

  /**
   * Builds a pretty-printed structured JSON export string.
   */
  fun buildExportJson(
    accountHandle: String?,
    filterName: String,
    records: List<RepostRecord>,
    exportedAtIso: String = currentIsoUtc()
  ): String {
    val deletedCount = records.count { it.status == RepostStatus.DELETED }
    val dryRunCount = records.count { it.status == RepostStatus.DRY_RUN }
    val failedCount = records.count { it.status == RepostStatus.FAILED }
    val queuedCount = records.count { it.status == RepostStatus.QUEUED }

    val handleJson = accountHandle?.trim()?.takeIf { it.isNotEmpty() }?.let {
      val clean = if (it.startsWith("@")) it else "@$it"
      jsonString(clean)
    } ?: "null"

    val sb = StringBuilder()
    sb.append("{\n")
    sb.append("  \"app\": \"Unreel Android — TikTok Repost Manager\",\n")
    sb.append("  \"author\": \"zrfkyyy\",\n")
    sb.append("  \"version\": \"6.0.0\",\n")
    sb.append("  \"exportedAt\": ").append(jsonString(exportedAtIso)).append(",\n")
    sb.append("  \"account\": ").append(handleJson).append(",\n")
    sb.append("  \"filter\": ").append(jsonString(filterName)).append(",\n")
    sb.append("  \"summary\": {\n")
    sb.append("    \"total\": ").append(records.size).append(",\n")
    sb.append("    \"deleted\": ").append(deletedCount).append(",\n")
    sb.append("    \"dryRun\": ").append(dryRunCount).append(",\n")
    sb.append("    \"failed\": ").append(failedCount).append(",\n")
    sb.append("    \"queued\": ").append(queuedCount).append("\n")
    sb.append("  },\n")
    sb.append("  \"items\": [")

    if (records.isNotEmpty()) {
      sb.append("\n")
      records.forEachIndexed { idx, item ->
        val authorVal = item.author.trim().takeIf { it.isNotEmpty() }?.let {
          val clean = if (it.startsWith("@")) it else "@$it"
          jsonString(clean)
        } ?: "null"
        sb.append("    {\n")
        sb.append("      \"no\": ").append(idx + 1).append(",\n")
        sb.append("      \"id\": ").append(jsonString(item.id)).append(",\n")
        sb.append("      \"author\": ").append(authorVal).append(",\n")
        sb.append("      \"description\": ").append(jsonString(item.description)).append(",\n")
        sb.append("      \"views\": ").append(jsonString(item.views)).append(",\n")
        sb.append("      \"status\": ").append(jsonString(item.status.exportKey)).append(",\n")
        sb.append("      \"scannedAt\": ").append(jsonString(item.scannedAtIso)).append(",\n")
        sb.append("      \"deletedAt\": ").append(item.deletedAtIso?.let { jsonString(it) } ?: "null").append(",\n")
        sb.append("      \"errorNote\": ").append(item.errorNote.takeIf { it.isNotEmpty() }?.let { jsonString(it) } ?: "null").append("\n")
        sb.append("    }")
        if (idx < records.lastIndex) sb.append(",")
        sb.append("\n")
      }
      sb.append("  ]\n")
    } else {
      sb.append("]\n")
    }
    sb.append("}\n")
    return sb.toString()
  }

  private fun jsonString(input: String): String {
    val sb = StringBuilder(input.length + 2)
    sb.append('"')
    for (ch in input) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append(String.format(Locale.US, "\\u%04x", ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }
}
