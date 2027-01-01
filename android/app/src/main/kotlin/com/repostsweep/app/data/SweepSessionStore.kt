package com.repostsweep.app.data

import android.content.Context
import android.content.SharedPreferences
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SafetyAlert
import com.repostsweep.app.model.SweepSettings
import com.repostsweep.app.model.SweepStats
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.model.TikTokAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reactive state store for RepostSweep v2.0 (Settings persistence, scanned reposts,
 * real-time deletion countdown state, and logs).
 */
object SweepSessionStore {

  private const val PREFS_NAME = "repost_sweep_v2_prefs"
  private const val KEY_MIN_DELAY = "min_delay_sec"
  private const val KEY_MAX_DELAY = "max_delay_sec"
  private const val KEY_COOLDOWN_ENABLED = "cooldown_enabled"
  private const val KEY_COOLDOWN_EVERY = "cooldown_every"
  private const val KEY_COOLDOWN_SEC = "cooldown_sec"
  private const val KEY_MAX_PER_SESSION = "max_per_session"
  private const val KEY_DRY_RUN = "dry_run"
  private const val KEY_USERNAME = "saved_username"
  private const val KEY_NICKNAME = "saved_nickname"
  private const val KEY_ITEMS_JSON = "saved_items_json"
  private const val MAX_LOG_ENTRIES = 250

  private var prefs: SharedPreferences? = null
  private val _state = MutableStateFlow(SweepUiState())
  val state: StateFlow<SweepUiState> = _state.asStateFlow()

  fun init(context: Context, hasActiveCookieSession: Boolean) {
    if (prefs == null) {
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

      val savedUsername = p.getString(KEY_USERNAME, null)
      val savedNickname = p.getString(KEY_NICKNAME, "") ?: ""
      val loadedItems = if (hasActiveCookieSession) loadItemsFromPrefs(p) else emptyList()

      _state.update { cur ->
        cur.copy(
          authState = if (hasActiveCookieSession) AuthState.LOGGED_IN else AuthState.LOGGED_OUT,
          account = if (hasActiveCookieSession) {
            TikTokAccount(
              username = savedUsername ?: "akun_tiktok",
              nickname = savedNickname
            )
          } else null,
          settings = loadedSettings,
          items = loadedItems,
          hasCompletedScan = loadedItems.isNotEmpty(),
          stats = recomputeStats(cur.stats, loadedItems)
        )
      }
    }
  }

  fun startLogin(method: LoginMethod) {
    _state.update { cur ->
      cur.copy(
        authState = AuthState.LOGGING_IN,
        activeLoginMethod = method,
        webViewVisible = true,
        webViewTitle = method.title,
        webViewUrl = method.url,
        webViewLoading = true
      )
    }
    addLog(LogLevel.INFO, "Membuka ${method.title} (${method.url})...")
  }

  fun enterDemoMode() {
    _state.update { cur ->
      cur.copy(
        authState = AuthState.DEMO_MODE,
        account = TikTokAccount(
          username = "demo_creator",
          nickname = "Mode Demo (Simulasi)",
          isDemo = true
        ),
        webViewVisible = false,
        hasCompletedScan = false,
        mode = EngineMode.IDLE,
        safetyAlert = null,
        items = emptyList(),
        stats = SweepStats(currentAction = "Tekan Scan Repost untuk simulasi 1.000 repost")
      )
    }
    addLog(LogLevel.INFO, "Masuk ke Mode Demo — coba alur Scan → Delete All (1.000 → 0) & Export.")
  }

  fun onAuthenticated(username: String, nickname: String = "", avatarUrl: String? = null) {
    val cleanUser = username.trim().removePrefix("@").ifEmpty {
      _state.value.account?.username ?: "akun_tiktok"
    }
    prefs?.edit()
      ?.putString(KEY_USERNAME, cleanUser)
      ?.putString(KEY_NICKNAME, nickname)
      ?.apply()

    val wasLoggingIn = _state.value.authState != AuthState.LOGGED_IN
    _state.update { cur ->
      cur.copy(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(
          username = cleanUser,
          nickname = nickname.ifEmpty { cur.account?.nickname ?: "" },
          avatarUrl = avatarUrl ?: cur.account?.avatarUrl,
          isDemo = false
        ),
        webViewVisible = if (wasLoggingIn) false else cur.webViewVisible,
        stats = if (wasLoggingIn) {
          cur.stats.copy(currentAction = "Akun @$cleanUser terhubung — siap Scan Repost")
        } else cur.stats
      )
    }
    if (wasLoggingIn) {
      addLog(LogLevel.SUCCESS, "Berhasil login ke akun TikTok @$cleanUser.")
    }
  }

  fun setWebViewVisible(visible: Boolean, title: String? = null) {
    _state.update { cur ->
      val nextAuth = if (!visible && cur.authState == AuthState.LOGGING_IN) {
        AuthState.LOGGED_OUT
      } else {
        cur.authState
      }
      cur.copy(
        authState = nextAuth,
        webViewVisible = visible,
        webViewTitle = title ?: cur.webViewTitle
      )
    }
  }

  fun setWebViewProgress(url: String?, loading: Boolean) {
    _state.update { cur ->
      cur.copy(
        webViewUrl = url ?: cur.webViewUrl,
        webViewLoading = loading
      )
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

  fun updateDelayCountdown(delayMs: Long, cooldownActive: Boolean) {
    _state.update { cur ->
      cur.copy(
        stats = cur.stats.copy(
          currentDelayMs = delayMs.coerceAtLeast(0L),
          cooldownActive = cooldownActive
        )
      )
    }
  }

  fun prepareNewScan() {
    saveItemsToPrefs(emptyList())
    _state.update { cur ->
      cur.copy(
        mode = EngineMode.SCANNING,
        hasCompletedScan = false,
        safetyAlert = null,
        items = emptyList(),
        stats = SweepStats(currentAction = "Memindai daftar repost kamu...")
      )
    }
  }

  fun appendScannedBatch(batch: List<RepostRecord>) {
    if (batch.isEmpty()) return
    _state.update { cur ->
      val map = LinkedHashMap<String, RepostRecord>(cur.items.size + batch.size)
      cur.items.forEach { map[it.id] = it }
      batch.forEach { item ->
        if (!map.containsKey(item.id)) {
          map[item.id] = item
        }
      }
      val merged = map.values.toList()
      if (cur.authState != AuthState.DEMO_MODE) saveItemsToPrefs(merged)
      cur.copy(
        items = merged,
        stats = recomputeStats(
          cur.stats.copy(currentAction = "Terdeteksi ${merged.size} repost..."),
          merged
        )
      )
    }
  }

  fun completeScan(stoppedEarly: Boolean) {
    _state.update { cur ->
      val total = cur.items.size
      val action = when {
        stoppedEarly -> "Scan dihentikan ($total repost terdeteksi)"
        total == 0 -> "Tab Repost kamu sudah bersih (0 repost)"
        else -> "Scan selesai — ditemukan $total repost"
      }
      cur.copy(
        mode = EngineMode.IDLE,
        hasCompletedScan = true,
        stats = recomputeStats(cur.stats.copy(currentAction = action), cur.items)
      )
    }
  }

  fun resetDryRunItems() {
    _state.update { cur ->
      val updated = cur.items.map {
        if (it.status == RepostStatus.DRY_RUN) {
          it.copy(status = RepostStatus.QUEUED, deletedAtIso = null, errorNote = "")
        } else it
      }
      cur.copy(items = updated, stats = recomputeStats(cur.stats, updated))
    }
  }

  fun markItemResult(
    id: String,
    author: String,
    status: RepostStatus,
    errorNote: String = ""
  ) {
    val nowIso = SweepLogic.currentIsoUtc()
    _state.update { cur ->
      val list = cur.items.toMutableList()
      var idx = list.indexOfFirst { it.id == id }
      if (idx < 0) {
        idx = list.indexOfFirst { it.status == RepostStatus.QUEUED }
      }
      val label = author.ifEmpty {
        if (idx >= 0 && list[idx].author.isNotEmpty()) list[idx].author else "Video #$id"
      }

      if (idx >= 0) {
        val old = list[idx]
        list[idx] = old.copy(
          author = author.ifEmpty { old.author },
          status = status,
          deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
          errorNote = errorNote
        )
      } else {
        list.add(
          RepostRecord(
            id = id,
            author = author,
            description = "Video repost",
            status = status,
            scannedAtIso = nowIso,
            deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
            errorNote = errorNote
          )
        )
      }

      if (cur.authState != AuthState.DEMO_MODE) saveItemsToPrefs(list)
      val nextStats = recomputeStats(
        cur.stats.copy(
          currentVideoLabel = label,
          currentAction = when (status) {
            RepostStatus.DELETED -> "Menghapus repost $label"
            RepostStatus.DRY_RUN -> "Simulasi hapus $label"
            RepostStatus.FAILED -> "Dilewati: $label"
            RepostStatus.QUEUED -> cur.stats.currentAction
          }
        ),
        list
      )
      cur.copy(items = list, stats = nextStats)
    }
  }

  fun finishDeletion(stoppedByUser: Boolean) {
    _state.update { cur ->
      val nextStats = recomputeStats(cur.stats.copy(currentDelayMs = 0L, cooldownActive = false), cur.items)
      val allDone = !stoppedByUser && nextStats.remaining == 0 && nextStats.totalScanned > 0
      val doneCount = if (cur.settings.dryRun) nextStats.dryRunCount else nextStats.deleted
      val msg = when {
        allDone -> "Selesai! Semua $doneCount repost telah dibersihkan."
        stoppedByUser -> "Proses dihentikan. Terhapus: $doneCount, Tersisa: ${nextStats.remaining}."
        else -> "Selesai diproses. Terhapus: $doneCount, Gagal/Lewat: ${nextStats.failed}."
      }
      cur.copy(
        mode = if (allDone) EngineMode.COMPLETED else EngineMode.IDLE,
        safetyAlert = null,
        stats = nextStats.copy(currentAction = msg)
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

  fun addLog(level: LogLevel, message: String) {
    val entry = LogEntry(
      timestamp = SweepLogic.currentTimestamp(),
      level = level,
      message = message
    )
    _state.update { cur ->
      cur.copy(logs = (cur.logs + entry).takeLast(MAX_LOG_ENTRIES))
    }
  }

  fun clearLogs() {
    _state.update { it.copy(logs = emptyList()) }
  }

  fun completeLogout() {
    prefs?.edit()
      ?.remove(KEY_USERNAME)
      ?.remove(KEY_NICKNAME)
      ?.remove(KEY_ITEMS_JSON)
      ?.apply()

    _state.update { cur ->
      SweepUiState(
        authState = AuthState.LOGGED_OUT,
        settings = cur.settings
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
    items.take(2000).forEach { r ->
      arr.put(
        JSONObject()
          .put("id", r.id)
          .put("author", r.author)
          .put("description", r.description)
          .put("views", r.views)
          .put("url", r.url)
          .put("status", r.status.name)
          .put("scannedAtIso", r.scannedAtIso)
          .put("deletedAtIso", r.deletedAtIso ?: JSONObject.NULL)
          .put("errorNote", r.errorNote)
      )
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
              url = o.optString("url", ""),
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
