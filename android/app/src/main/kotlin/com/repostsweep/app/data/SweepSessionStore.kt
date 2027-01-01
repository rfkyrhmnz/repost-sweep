package com.repostsweep.app.data

import android.content.Context
import android.content.SharedPreferences
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SafetyAlert
import com.repostsweep.app.model.SweepSettings
import com.repostsweep.app.model.SweepStats
import com.repostsweep.app.model.SweepUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Process-wide reactive state store bridging MainActivity (Compose Dashboard),
 * TikTokRepostAccessibilityService, and FloatingOverlayController.
 */
object SweepSessionStore {

  private const val PREFS_NAME = "repost_sweep_prefs"
  private const val KEY_MIN_DELAY = "min_delay_sec"
  private const val KEY_MAX_DELAY = "max_delay_sec"
  private const val KEY_COOLDOWN_ENABLED = "cooldown_enabled"
  private const val KEY_COOLDOWN_EVERY = "cooldown_every"
  private const val KEY_COOLDOWN_SEC = "cooldown_sec"
  private const val KEY_MAX_PER_SESSION = "max_per_session"
  private const val KEY_DRY_RUN = "dry_run"
  private const val KEY_ITEMS_JSON = "saved_items_json"
  private const val MAX_LOG_ENTRIES = 250

  private var prefs: SharedPreferences? = null
  private val _state = MutableStateFlow(SweepUiState())
  val state: StateFlow<SweepUiState> = _state.asStateFlow()

  // Live service command callbacks wired when AccessibilityService connects
  @Volatile var onRequestGoToReposts: (() -> Unit)? = null
  @Volatile var onRequestStartScan: (() -> Unit)? = null
  @Volatile var onRequestStopScan: (() -> Unit)? = null
  @Volatile var onRequestStartDelete: (() -> Unit)? = null
  @Volatile var onRequestPauseDelete: (() -> Unit)? = null
  @Volatile var onRequestResumeDelete: (() -> Unit)? = null
  @Volatile var onRequestStopDelete: (() -> Unit)? = null
  @Volatile var onRequestShowOverlay: ((Boolean) -> Unit)? = null

  fun init(context: Context) {
    if (prefs != null) return
    val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs = p

    val loadedSettings = SweepSettings(
      minDelaySec = p.getFloat(KEY_MIN_DELAY, 2.5f),
      maxDelaySec = p.getFloat(KEY_MAX_DELAY, 4.5f),
      cooldownEnabled = p.getBoolean(KEY_COOLDOWN_ENABLED, true),
      cooldownEvery = p.getInt(KEY_COOLDOWN_EVERY, 25),
      cooldownSec = p.getInt(KEY_COOLDOWN_SEC, 12),
      maxPerSession = p.getInt(KEY_MAX_PER_SESSION, 0),
      dryRun = p.getBoolean(KEY_DRY_RUN, false)
    )

    val loadedItems = loadItemsFromPrefs(p)
    _state.update { cur ->
      cur.copy(
        settings = loadedSettings,
        items = loadedItems,
        stats = recomputeStats(cur.stats, loadedItems)
      )
    }
  }

  fun updateTikTokInstallation(installed: Boolean, packageName: String?) {
    _state.update { it.copy(tiktokInstalled = installed, tiktokPackageName = packageName) }
  }

  fun updateServiceConnected(connected: Boolean) {
    _state.update {
      it.copy(
        serviceConnected = connected,
        overlayVisible = if (!connected) false else it.overlayVisible,
        mode = if (!connected) EngineMode.IDLE else it.mode
      )
    }
  }

  fun updateOverlayVisible(visible: Boolean) {
    _state.update { it.copy(overlayVisible = visible) }
  }

  fun updateTikTokForeground(inForeground: Boolean, handle: String? = null, loggedOut: Boolean? = null) {
    _state.update { cur ->
      cur.copy(
        tiktokInForeground = inForeground,
        detectedHandle = handle ?: cur.detectedHandle,
        detectedLoggedOut = loggedOut ?: cur.detectedLoggedOut
      )
    }
  }

  fun updateSettings(transform: (SweepSettings) -> SweepSettings) {
    _state.update { cur ->
      val updated = transform(cur.settings).let { s ->
        val minD = s.minDelaySec.coerceIn(0.5f, 30f)
        val maxD = s.maxDelaySec.coerceIn(minD, 60f)
        s.copy(
          minDelaySec = minD,
          maxDelaySec = maxD,
          maxPerSession = s.maxPerSession.coerceIn(0, 5000),
          cooldownEvery = s.cooldownEvery.coerceIn(5, 200),
          cooldownSec = s.cooldownSec.coerceIn(5, 120)
        )
      }
      saveSettingsToPrefs(updated)
      cur.copy(settings = updated)
    }
  }

  fun setMode(mode: EngineMode, actionText: String? = null, safetyAlert: SafetyAlert? = null) {
    _state.update { cur ->
      cur.copy(
        mode = mode,
        safetyAlert = safetyAlert,
        stats = if (actionText != null) cur.stats.copy(currentAction = actionText) else cur.stats
      )
    }
  }

  fun updateDelayCountdown(delayMs: Long, cooldownActive: Boolean = false, actionText: String? = null) {
    _state.update { cur ->
      cur.copy(
        stats = cur.stats.copy(
          currentDelayMs = delayMs.coerceAtLeast(0L),
          cooldownActive = cooldownActive,
          currentAction = actionText ?: cur.stats.currentAction
        )
      )
    }
  }

  fun clearItemsForNewScan() {
    _state.update { cur ->
      saveItemsToPrefs(emptyList())
      cur.copy(
        items = emptyList(),
        stats = SweepStats(currentAction = "Memulai scan repost...")
      )
    }
  }

  fun upsertRecord(record: RepostRecord) {
    _state.update { cur ->
      val mutable = cur.items.toMutableList()
      val idx = mutable.indexOfFirst { it.id == record.id }
      if (idx >= 0) {
        mutable[idx] = record
      } else {
        mutable.add(record)
      }
      saveItemsToPrefs(mutable)
      cur.copy(
        items = mutable,
        stats = recomputeStats(cur.stats, mutable)
      )
    }
  }

  fun resetDryRunItemsToQueued() {
    _state.update { cur ->
      val updated = cur.items.map { item ->
        if (item.status == RepostStatus.DRY_RUN) {
          item.copy(status = RepostStatus.QUEUED, deletedAtIso = null, errorNote = "")
        } else {
          item
        }
      }
      saveItemsToPrefs(updated)
      cur.copy(
        items = updated,
        stats = recomputeStats(cur.stats, updated)
      )
    }
  }

  fun addLog(level: LogLevel, message: String) {
    val entry = LogEntry(
      timestamp = SweepLogic.currentTimestamp(),
      level = level,
      message = message
    )
    _state.update { cur ->
      val next = (cur.logs + entry).takeLast(MAX_LOG_ENTRIES)
      cur.copy(logs = next)
    }
  }

  fun clearLogs() {
    _state.update { it.copy(logs = emptyList()) }
  }

  fun resetSession() {
    if (_state.value.mode != EngineMode.IDLE) return
    saveItemsToPrefs(emptyList())
    _state.update { cur ->
      cur.copy(
        items = emptyList(),
        logs = emptyList(),
        safetyAlert = null,
        stats = SweepStats(currentAction = "Data sesi dibersihkan")
      )
    }
  }

  private fun recomputeStats(current: SweepStats, items: List<RepostRecord>): SweepStats {
    val total = items.size
    val deleted = items.count { it.status == RepostStatus.DELETED }
    val dryRun = items.count { it.status == RepostStatus.DRY_RUN }
    val failed = items.count { it.status == RepostStatus.FAILED }
    val queued = items.count { it.status == RepostStatus.QUEUED }
    return current.copy(
      totalScanned = total,
      deleted = deleted,
      dryRunCount = dryRun,
      failed = failed,
      remaining = queued
    )
  }

  private fun saveSettingsToPrefs(s: SweepSettings) {
    prefs?.edit()
      ?.putFloat(KEY_MIN_DELAY, s.minDelaySec)
      ?.putFloat(KEY_MAX_DELAY, s.maxDelaySec)
      ?.putBoolean(KEY_COOLDOWN_ENABLED, s.cooldownEnabled)
      ?.putInt(KEY_COOLDOWN_EVERY, s.cooldownEvery)
      ?.putInt(KEY_COOLDOWN_SEC, s.cooldownSec)
      ?.putInt(KEY_MAX_PER_SESSION, s.maxPerSession)
      ?.putBoolean(KEY_DRY_RUN, s.dryRun)
      ?.apply()
  }

  private fun saveItemsToPrefs(items: List<RepostRecord>) {
    val arr = JSONArray()
    // Keep up to 1500 items safely in prefs
    items.take(1500).forEach { r ->
      val obj = JSONObject()
        .put("id", r.id)
        .put("author", r.author)
        .put("description", r.description)
        .put("views", r.views)
        .put("status", r.status.name)
        .put("scannedAtIso", r.scannedAtIso)
        .put("deletedAtIso", r.deletedAtIso ?: JSONObject.NULL)
        .put("errorNote", r.errorNote)
      arr.put(obj)
    }
    prefs?.edit()?.putString(KEY_ITEMS_JSON, arr.toString())?.apply()
  }

  private fun loadItemsFromPrefs(p: SharedPreferences): List<RepostRecord> {
    val raw = p.getString(KEY_ITEMS_JSON, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList(arr.length()) {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          val st = runCatching { RepostStatus.valueOf(o.optString("status", "QUEUED")) }
            .getOrDefault(RepostStatus.QUEUED)
          val deletedAt = if (o.isNull("deletedAtIso")) null else o.optString("deletedAtIso", "")
          add(
            RepostRecord(
              id = o.optString("id", "item_${i + 1}"),
              author = o.optString("author", ""),
              description = o.optString("description", ""),
              views = o.optString("views", ""),
              status = st,
              scannedAtIso = o.optString("scannedAtIso", ""),
              deletedAtIso = deletedAt?.takeIf { it.isNotEmpty() },
              errorNote = o.optString("errorNote", "")
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }
}
