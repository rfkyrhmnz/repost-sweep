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
 * Process-wide reactive state store for Unreel v4.0.
 */
object SweepSessionStore {

  private const val PREFS_NAME = "unreel_v41_prefs"
  private const val LEGACY_PREFS_NAME = "repost_sweep_v3_prefs"
  private const val KEY_MIN_DELAY = "min_delay_sec"
  private const val KEY_MAX_DELAY = "max_delay_sec"
  private const val KEY_COOLDOWN_ENABLED = "cooldown_enabled"
  private const val KEY_COOLDOWN_EVERY = "cooldown_every"
  private const val KEY_COOLDOWN_SEC = "cooldown_sec"
  private const val KEY_MAX_PER_SESSION = "max_per_session"
  private const val KEY_DRY_RUN = "dry_run"
  private const val KEY_USERNAME = "saved_username"
  private const val KEY_NICKNAME = "saved_nickname"
  private const val KEY_AVATAR = "saved_avatar"
  private const val KEY_TOTAL_CLEANED = "total_cleaned_all_time"
  private const val KEY_ITEMS_JSON = "saved_items_json"
  private const val MAX_LOG_ENTRIES = 250

  private var prefs: SharedPreferences? = null
  private var dirtyResultWrites = 0
  private val _state = MutableStateFlow(SweepUiState())
  val state: StateFlow<SweepUiState> = _state.asStateFlow()

  fun init(context: Context, hasActiveCookieSession: Boolean) {
    if (prefs != null) return
    val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs = p
    val legacy = context.applicationContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    val loadedSettings = SweepSettings(
      minDelaySec = 0.0f,
      maxDelaySec = 0.0f,
      cooldownEnabled = false,
      cooldownEvery = 0,
      cooldownSec = 0,
      maxPerSession = 0,
      dryRun = false
    )

    val savedUsername = p.getString(KEY_USERNAME, null) ?: legacy.getString(KEY_USERNAME, null)
    val savedNickname = p.getString(KEY_NICKNAME, null) ?: legacy.getString(KEY_NICKNAME, "") ?: ""
    val savedAvatar = p.getString(KEY_AVATAR, null) ?: legacy.getString(KEY_AVATAR, null)
    val totalCleaned = maxOf(p.getInt(KEY_TOTAL_CLEANED, 0), legacy.getInt(KEY_TOTAL_CLEANED, 0))
    val loadedItems = if (hasActiveCookieSession) loadItemsFromPrefs(p) else emptyList()

    _state.update { cur ->
      val baseStats = recomputeStats(
        cur.stats.copy(totalCleanedAllTime = totalCleaned),
        loadedItems
      )
      cur.copy(
        authState = if (hasActiveCookieSession) AuthState.LOGGED_IN else AuthState.GUEST,
        account = if (hasActiveCookieSession) {
          TikTokAccount(
            username = savedUsername ?: "tiktok_user",
            nickname = savedNickname,
            avatarUrl = savedAvatar
          )
        } else null,
        settings = loadedSettings,
        items = loadedItems,
        hasCompletedScan = loadedItems.isNotEmpty(),
        stats = baseStats
      )
    }
  }

  fun startLogin(method: LoginMethod) {
    _state.update { cur ->
      cur.copy(
        authState = AuthState.LOGGING_IN,
        activeLoginMethod = method,
        webViewVisible = true,
        webViewTitle = "tiktok.com",
        webViewUrl = method.url,
        webViewLoading = true
      )
    }
    addLog(LogLevel.INFO, "Membuka ${method.title}...")
  }

  fun enterDemoMode() {
    _state.update { cur ->
      cur.copy(
        authState = AuthState.DEMO_MODE,
        account = TikTokAccount(
          username = "demo_user",
          nickname = "Guest Demo",
          isDemo = true
        ),
        webViewVisible = false,
        hasCompletedScan = false,
        mode = EngineMode.IDLE,
        safetyAlert = null,
        items = emptyList(),
        recentlyCleaned = emptyList(),
        stats = SweepStats(
          totalCleanedAllTime = cur.stats.totalCleanedAllTime,
          currentStep = "Siap memindai repost demo",
          lastError = null
        )
      )
    }
    addLog(LogLevel.INFO, "Mode Demo aktif — tekan Scan Semua Repost untuk melihat simulasi animasi 1,000 → 0.")
  }

  fun onAuthenticated(username: String, nickname: String = "", avatarUrl: String? = null) {
    val cleanUser = username.trim().removePrefix("@").ifEmpty {
      _state.value.account?.username ?: "tiktok_user"
    }
    val cleanAvatar = avatarUrl?.takeIf { it.startsWith("http") } ?: _state.value.account?.avatarUrl

    prefs?.edit()
      ?.putString(KEY_USERNAME, cleanUser)
      ?.putString(KEY_NICKNAME, nickname)
      ?.apply { if (cleanAvatar != null) putString(KEY_AVATAR, cleanAvatar) }
      ?.apply()

    val wasNotLoggedIn = _state.value.authState != AuthState.LOGGED_IN
    _state.update { cur ->
      cur.copy(
        authState = AuthState.LOGGED_IN,
        account = TikTokAccount(
          username = cleanUser,
          nickname = nickname.ifEmpty { cur.account?.nickname ?: "" },
          avatarUrl = cleanAvatar,
          isDemo = false
        ),
        webViewVisible = if (wasNotLoggedIn) false else cur.webViewVisible,
        stats = if (wasNotLoggedIn) {
          cur.stats.copy(
            currentStep = "Terhubung sebagai @$cleanUser — siap scan",
            lastError = null
          )
        } else cur.stats.copy(lastError = null)
      )
    }
    if (wasNotLoggedIn) {
      addLog(LogLevel.SUCCESS, "Terhubung ke akun TikTok @$cleanUser.")
    }
  }

  fun setWebViewVisible(visible: Boolean, title: String? = null) {
    _state.update { cur ->
      val nextAuth = if (!visible && cur.authState == AuthState.LOGGING_IN) {
        AuthState.GUEST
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
      val clearErr = mode == EngineMode.SCANNING || mode == EngineMode.DELETING || mode == EngineMode.CHECKING_LOGIN
      cur.copy(
        mode = mode,
        safetyAlert = safetyAlert,
        stats = cur.stats.copy(
          currentStep = actionText ?: cur.stats.currentStep,
          lastError = if (clearErr) null else cur.stats.lastError
        )
      )
    }
  }

  fun updateStep(step: String) {
    _state.update { cur ->
      cur.copy(
        stats = cur.stats.copy(currentStep = step)
      )
    }
  }

  fun setError(message: String) {
    _state.update { cur ->
      cur.copy(
        mode = EngineMode.IDLE,
        stats = cur.stats.copy(
          currentDelayMs = 0L,
          cooldownActive = false,
          activeRemovingId = null,
          currentStep = message,
          lastError = message
        )
      )
    }
  }

  fun clearError() {
    _state.update { cur ->
      cur.copy(stats = cur.stats.copy(lastError = null))
    }
  }

  fun setActiveRemoving(id: String?, label: String = "") {
    _state.update { cur ->
      cur.copy(
        stats = cur.stats.copy(
          activeRemovingId = id,
          currentVideoLabel = label
        )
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
        showCleanAlert = false,
        safetyAlert = null,
        items = emptyList(),
        recentlyCleaned = emptyList(),
        stats = SweepStats(
          totalCleanedAllTime = cur.stats.totalCleanedAllTime,
          currentStep = "Menghubungkan ke profil TikTok...",
          lastError = null
        )
      )
    }
  }

  fun appendScannedBatch(batch: List<RepostRecord>) {
    if (batch.isEmpty()) return
    _state.update { cur ->
      val map = LinkedHashMap<String, RepostRecord>(cur.items.size + batch.size)
      cur.items.forEach { map[it.id] = it }
      batch.forEach { item ->
        val existing = map[item.id]
        if (existing == null) {
          map[item.id] = item
        } else {
          // Enrich missing thumbnail / description / year
          map[item.id] = existing.copy(
            author = existing.author.ifEmpty { item.author },
            description = existing.description.ifEmpty { item.description },
            thumbnailUrl = existing.thumbnailUrl.ifEmpty { item.thumbnailUrl },
            year = existing.year.ifEmpty { item.year },
            views = existing.views.ifEmpty { item.views },
            url = existing.url.ifEmpty { item.url }
          )
        }
      }
      val merged = map.values.toList()
      if (cur.authState != AuthState.DEMO_MODE) saveItemsToPrefs(merged)
      cur.copy(
        items = merged,
        stats = recomputeStats(
          cur.stats.copy(
            currentStep = "Memindai: ${merged.size} repost ditemukan...",
            lastError = null
          ),
          merged
        )
      )
    }
  }

  fun completeScan(stoppedEarly: Boolean) {
    _state.update { cur ->
      val total = cur.items.size
      val action = when {
        stoppedEarly -> "Scan dihentikan ($total repost ditemukan)"
        total == 0 -> "Tidak ada video repost di akun ini"
        else -> "$total repost siap dibersihkan"
      }
      cur.copy(
        mode = EngineMode.IDLE,
        hasCompletedScan = true,
        stats = recomputeStats(cur.stats.copy(currentStep = action, lastError = null), cur.items)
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

  fun requeueFailedItems(targetIds: List<String> = emptyList()) {
    val targetSet = targetIds.takeIf { it.isNotEmpty() }?.toSet()
    _state.update { cur ->
      val updated = cur.items.map {
        if (it.status == RepostStatus.FAILED && (targetSet == null || targetSet.contains(it.id))) {
          it.copy(status = RepostStatus.QUEUED, errorNote = "")
        } else it
      }
      cur.copy(items = updated, stats = recomputeStats(cur.stats, updated))
    }
  }

  fun syncServerLeftovers(leftovers: List<RepostRecord>, targetIds: List<String> = emptyList()) {
    val leftoverIds = leftovers.map { it.id }.toSet()
    val targetSet = targetIds.takeIf { it.isNotEmpty() }?.toSet()
    val nowIso = SweepLogic.currentIsoUtc()
    _state.update { cur ->
      val byId = LinkedHashMap<String, RepostRecord>(cur.items.size + leftovers.size)
      cur.items.forEach { rec ->
        val targeted = targetSet == null || targetSet.contains(rec.id)
        byId[rec.id] = when {
          leftoverIds.contains(rec.id) -> rec.copy(
            status = RepostStatus.FAILED,
            deletedAtIso = null,
            errorNote = "Masih tersisa di server TikTok"
          )
          targeted && (rec.status == RepostStatus.QUEUED || rec.status == RepostStatus.FAILED) -> rec.copy(
            status = RepostStatus.DELETED,
            deletedAtIso = rec.deletedAtIso ?: nowIso,
            errorNote = ""
          )
          else -> rec
        }
      }
      leftovers.forEach { l ->
        if (!byId.containsKey(l.id)) {
          byId[l.id] = l.copy(status = RepostStatus.FAILED, errorNote = "Masih tersisa di server TikTok")
        }
      }
      val merged = byId.values.toList()
      if (cur.authState != AuthState.DEMO_MODE) saveItemsToPrefs(merged)
      cur.copy(
        items = merged,
        stats = recomputeStats(cur.stats, merged)
      )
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
      val idx = list.indexOfFirst { it.id == id }

      val updatedRecord: RepostRecord
      if (idx >= 0) {
        val old = list[idx]
        updatedRecord = old.copy(
          author = author.ifEmpty { old.author },
          status = status,
          deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
          errorNote = errorNote
        )
        list[idx] = updatedRecord
      } else {
        updatedRecord = RepostRecord(
          id = id,
          author = author,
          description = "Video repost",
          year = "2026",
          status = status,
          scannedAtIso = nowIso,
          deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
          errorNote = errorNote
        )
        list.add(updatedRecord)
      }

      val nextTotalCleaned = if (status == RepostStatus.DELETED) {
        val v = cur.stats.totalCleanedAllTime + 1
        prefs?.edit()?.putInt(KEY_TOTAL_CLEANED, v)?.apply()
        v
      } else {
        cur.stats.totalCleanedAllTime
      }

      val nextRecent = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) {
        (listOf(updatedRecord) + cur.recentlyCleaned.filterNot { it.id == updatedRecord.id }).take(30)
      } else {
        cur.recentlyCleaned
      }

      // Throttle disk serialization during Turbo 20-30/sec deletion bursts so the bridge stays buttery fast!
      if (cur.authState != AuthState.DEMO_MODE) {
        dirtyResultWrites++
        if (dirtyResultWrites >= 15) {
          dirtyResultWrites = 0
          saveItemsToPrefs(list)
        }
      }
      val nextStats = recomputeStats(
        cur.stats.copy(
          totalCleanedAllTime = nextTotalCleaned,
          activeRemovingId = null,
          currentVideoLabel = updatedRecord.author.ifEmpty { updatedRecord.id },
          currentStep = "Menghapus @${updatedRecord.author.ifEmpty { updatedRecord.id }}"
        ),
        list
      )
      cur.copy(
        items = list,
        recentlyCleaned = nextRecent,
        stats = nextStats
      )
    }
  }

  fun prepareNextVerificationRound(round: Int, deletedInPrev: Int, failedInPrev: Int) {
    _state.update { cur ->
      // Re-queue failed items so the UI accurately shows them being retried in the next round
      val updatedItems = cur.items.map { rec ->
        if (rec.status == RepostStatus.FAILED) {
          rec.copy(status = RepostStatus.QUEUED, errorNote = "")
        } else rec
      }
      val nextStats = recomputeStats(
        cur.stats.copy(
          activeRemovingId = null,
          currentStep = if (failedInPrev > 0) {
            "Putaran $round: memuat ulang untuk hapus sisa yang terlewat..."
          } else {
            "Verifikasi server TikTok (Putaran $round) — memastikan 0 tersisa..."
          }
        ),
        updatedItems
      )
      cur.copy(
        mode = EngineMode.DELETING,
        items = updatedItems,
        stats = nextStats
      )
    }
  }

  fun finishDeletion(
    stoppedByUser: Boolean,
    reachedEnd: Boolean = false,
    targetIds: List<String> = emptyList()
  ) {
    val targetSet = targetIds.takeIf { it.isNotEmpty() }?.toSet()
    _state.update { cur ->
      val nowIso = SweepLogic.currentIsoUtc()
      val isDry = cur.settings.dryRun
      // Only when the engine's authoritative server check verified 0 matching reposts remain do we reconcile targeted items!
      val reconciledItems = if (!stoppedByUser && reachedEnd) {
        cur.items.map { rec ->
          val isTargeted = targetSet == null || targetSet.contains(rec.id)
          if (isTargeted && (rec.status == RepostStatus.QUEUED || rec.status == RepostStatus.FAILED)) {
            rec.copy(
              status = if (isDry) RepostStatus.DRY_RUN else RepostStatus.DELETED,
              deletedAtIso = rec.deletedAtIso ?: nowIso,
              errorNote = ""
            )
          } else rec
        }
      } else {
        cur.items
      }

      dirtyResultWrites = 0
      if (cur.authState != AuthState.DEMO_MODE) saveItemsToPrefs(reconciledItems)

      val nextStats = recomputeStats(
        cur.stats.copy(currentDelayMs = 0L, cooldownActive = false, activeRemovingId = null),
        reconciledItems
      )
      val allDone = !stoppedByUser && reachedEnd && nextStats.failed == 0 && (targetSet != null || nextStats.remaining == 0)
      val msg = when {
        allDone && nextStats.remaining == 0 -> "Semua repost sudah bersih! (0 tersisa)"
        allDone -> "${targetSet?.size ?: nextStats.deleted} repost terpilih berhasil dihapus!"
        stoppedByUser -> "Dihentikan (${nextStats.remaining} tersisa)"
        else -> "Selesai — ${nextStats.remaining + nextStats.failed} masih tersisa (${nextStats.failed} ditolak server)"
      }
      cur.copy(
        mode = if (allDone && nextStats.remaining == 0) EngineMode.COMPLETED else EngineMode.IDLE,
        showCleanAlert = allDone,
        safetyAlert = null,
        items = reconciledItems,
        stats = nextStats.copy(currentStep = msg)
      )
    }
  }

  fun dismissCleanAlert() {
    _state.update { it.copy(showCleanAlert = false) }
  }

  fun updateSettings(transform: (SweepSettings) -> SweepSettings) {
    _state.update { cur ->
      val updated = transform(cur.settings).let { s ->
        val minD = s.minDelaySec.coerceIn(0.0f, 30f)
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
      ?.remove(KEY_AVATAR)
      ?.remove(KEY_ITEMS_JSON)
      ?.apply()

    _state.update { cur ->
      SweepUiState(
        authState = AuthState.GUEST,
        settings = cur.settings,
        stats = SweepStats(totalCleanedAllTime = cur.stats.totalCleanedAllTime)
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
    items.forEach { r ->
      arr.put(
        JSONObject()
          .put("id", r.id)
          .put("author", r.author)
          .put("description", r.description)
          .put("views", r.views)
          .put("thumbnailUrl", r.thumbnailUrl)
          .put("year", r.year)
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
              thumbnailUrl = o.optString("thumbnailUrl", ""),
              year = o.optString("year", ""),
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
