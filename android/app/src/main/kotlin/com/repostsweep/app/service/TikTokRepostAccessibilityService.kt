package com.repostsweep.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.data.SweepSessionStore
import com.repostsweep.app.data.TikTokNodeMatcher
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SafetyAlert
import com.repostsweep.app.model.SafetyAlertType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Core Android AccessibilityService that interacts directly with the official TikTok Android app
 * (com.ss.android.ugc.trill / com.zhiliaoapp.musically) to scan and bulk-remove reposts safely.
 */
class TikTokRepostAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var overlayController: FloatingOverlayController? = null
  private var activeJob: Job? = null

  @Volatile private var stopRequested = false
  @Volatile private var pauseRequested = false
  @Volatile private var overlayPinnedByUser = false
  private var lastEventScanMs = 0L

  override fun onServiceConnected() {
    super.onServiceConnected()
    SweepSessionStore.init(this)
    SweepSessionStore.updateServiceConnected(true)
    SweepSessionStore.addLog(LogLevel.SUCCESS, "Layanan Aksesibilitas RepostSweep aktif.")

    overlayController = FloatingOverlayController(this)

    // Wire callbacks from Store -> Service
    SweepSessionStore.onRequestGoToReposts = { launchNavigateToRepostTab() }
    SweepSessionStore.onRequestStartScan = { launchScan() }
    SweepSessionStore.onRequestStopScan = { requestStop() }
    SweepSessionStore.onRequestStartDelete = { launchDeleteAll() }
    SweepSessionStore.onRequestPauseDelete = { requestPause() }
    SweepSessionStore.onRequestResumeDelete = { requestResume() }
    SweepSessionStore.onRequestStopDelete = { requestStop() }
    SweepSessionStore.onRequestShowOverlay = { show ->
      overlayPinnedByUser = show
      serviceScope.launch(Dispatchers.Main) {
        if (show) overlayController?.show(expanded = true) else overlayController?.hide()
      }
    }

    // Observe store state to keep Floating Overlay synchronized in real time
    serviceScope.launch(Dispatchers.Main) {
      SweepSessionStore.state.collectLatest { uiState ->
        overlayController?.render(uiState)
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString() ?: return
    val isTikTok = TikTokNodeMatcher.isTikTokPackage(pkg)

    if (isTikTok) {
      val now = System.currentTimeMillis()
      if (now - lastEventScanMs > 900L) {
        lastEventScanMs = now
        inspectTikTokScreenQuickly()
      }

      // Automatically surface the floating panel when entering TikTok
      if (overlayController?.isShowing() != true && (overlayPinnedByUser || SweepSessionStore.state.value.mode != EngineMode.IDLE)) {
        serviceScope.launch(Dispatchers.Main) {
          overlayController?.show(expanded = true)
        }
      }
    } else if (pkg != packageName) {
      SweepSessionStore.updateTikTokForeground(inForeground = false)
    }
  }

  override fun onInterrupt() {
    requestStop()
  }

  override fun onDestroy() {
    requestStop()
    SweepSessionStore.onRequestGoToReposts = null
    SweepSessionStore.onRequestStartScan = null
    SweepSessionStore.onRequestStopScan = null
    SweepSessionStore.onRequestStartDelete = null
    SweepSessionStore.onRequestPauseDelete = null
    SweepSessionStore.onRequestResumeDelete = null
    SweepSessionStore.onRequestStopDelete = null
    SweepSessionStore.onRequestShowOverlay = null
    SweepSessionStore.updateServiceConnected(false)
    overlayController?.hide()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun inspectTikTokScreenQuickly() {
    val texts = collectAllVisibleTexts()
    val handle = TikTokNodeMatcher.extractAccountHandle(texts)
    val loggedOut = texts.any { TikTokNodeMatcher.isLoginPromptText(it) }
    SweepSessionStore.updateTikTokForeground(
      inForeground = true,
      handle = handle,
      loggedOut = loggedOut
    )
  }

  private fun requestPause() {
    if (SweepSessionStore.state.value.mode == EngineMode.DELETING) {
      pauseRequested = true
      SweepSessionStore.setMode(EngineMode.PAUSED, "Dijeda oleh user")
      SweepSessionStore.addLog(LogLevel.WARN, "Proses dijeda. Klik Lanjutkan kapan saja.")
    }
  }

  private fun requestResume() {
    val mode = SweepSessionStore.state.value.mode
    if (mode == EngineMode.PAUSED || mode == EngineMode.CAPTCHA_PAUSED) {
      pauseRequested = false
      SweepSessionStore.setMode(EngineMode.DELETING, "Melanjutkan penghapusan...", safetyAlert = null)
      SweepSessionStore.addLog(LogLevel.INFO, "Melanjutkan proses hapus repost...")
    }
  }

  private fun requestStop() {
    stopRequested = true
    pauseRequested = false
    val mode = SweepSessionStore.state.value.mode
    if (mode != EngineMode.IDLE) {
      SweepSessionStore.addLog(LogLevel.WARN, "Menghentikan proses atas permintaan user...")
    }
  }

  /* ---------------- Navigation to Reposts Tab ---------------- */

  private fun launchNavigateToRepostTab() {
    if (activeJob?.isActive == true) return
    activeJob = serviceScope.launch {
      try {
        SweepSessionStore.addLog(LogLevel.INFO, "Mencari menu Profil & Tab Repost di TikTok...")

        // Step 1: If already seeing Reposts tab, tap it directly
        val directRepostTab = findNodeAcrossWindows { node ->
          TikTokNodeMatcher.isRepostTab(node.text, node.contentDescription)
        }
        if (directRepostTab != null) {
          tapNode(directRepostTab)
          SweepSessionStore.addLog(LogLevel.SUCCESS, "Tab Repost berhasil dibuka.")
          SweepSessionStore.setMode(EngineMode.IDLE, "Tab Repost terbuka — siap Scan!")
          return@launch
        }

        // Step 2: Tap bottom navigation Profile / Profil tab first
        val profileTab = findNodeAcrossWindows { node ->
          TikTokNodeMatcher.isProfileNavTab(node.text, node.contentDescription)
        }
        if (profileTab != null) {
          tapNode(profileTab)
          delay(1400)
        }

        // Step 3: Now locate and tap Reposts tab on profile
        val repostTab = waitForNode(timeoutMs = 4500) { node ->
          TikTokNodeMatcher.isRepostTab(node.text, node.contentDescription)
        }
        if (repostTab != null) {
          tapNode(repostTab)
          delay(800)
          SweepSessionStore.addLog(LogLevel.SUCCESS, "Tab Repost berhasil dibuka.")
          SweepSessionStore.setMode(EngineMode.IDLE, "Tab Repost terbuka — siap Scan!")
        } else {
          SweepSessionStore.addLog(
            LogLevel.WARN,
            "Tab Repost belum terdeteksi otomatis. Ketuk ikon Profil lalu tab Repost (ikon dua panah) di TikTok."
          )
        }
      } catch (e: Exception) {
        SweepSessionStore.addLog(LogLevel.ERROR, "Gagal navigasi tab Repost: ${e.message}")
      }
    }
  }

  /* ---------------- Scan Reposts Engine ---------------- */

  private fun launchScan() {
    if (activeJob?.isActive == true) return
    stopRequested = false
    pauseRequested = false

    activeJob = serviceScope.launch {
      SweepSessionStore.clearItemsForNewScan()
      SweepSessionStore.setMode(EngineMode.SCANNING, "Memindai daftar repost...")
      SweepSessionStore.addLog(LogLevel.SCAN, "Mulai memindai tab Repost di aplikasi TikTok...")

      val discoveredSignatures = LinkedHashSet<String>()
      var staleScrolls = 0
      var scrollStep = 0
      val maxScrolls = 180

      try {
        // Check empty repost state first
        if (collectAllVisibleTexts().any { TikTokNodeMatcher.isEmptyRepostText(it) }) {
          SweepSessionStore.addLog(LogLevel.INFO, "Tab Repost kamu sudah kosong (0 video).")
          SweepSessionStore.setMode(EngineMode.IDLE, "Tab Repost kosong (0 video)")
          return@launch
        }

        while (!stopRequested && staleScrolls < 3 && scrollStep < maxScrolls) {
          val safety = detectSafetyAlert()
          if (safety != null) {
            handleSafetyPause(safety)
            if (stopRequested) break
          }

          val tiles = findVisibleGridVideoTiles()
          var addedThisPass = 0
          val nowIso = SweepLogic.currentIsoUtc()

          for (tile in tiles) {
            val sig = tile.signature
            if (discoveredSignatures.add(sig)) {
              addedThisPass++
              val record = RepostRecord(
                id = "rp_${discoveredSignatures.size}",
                author = tile.author,
                description = tile.description.ifEmpty { "Repost #${discoveredSignatures.size}" },
                views = tile.views,
                status = RepostStatus.QUEUED,
                scannedAtIso = nowIso
              )
              SweepSessionStore.upsertRecord(record)
            }
          }

          if (addedThisPass > 0) {
            staleScrolls = 0
            SweepSessionStore.addLog(
              LogLevel.SCAN,
              "Ditemukan +$addedThisPass repost (total: ${discoveredSignatures.size})."
            )
            SweepSessionStore.setMode(
              EngineMode.SCANNING,
              "Terdeteksi ${discoveredSignatures.size} repost..."
            )
          } else {
            staleScrolls++
          }

          // Smooth human swipe-up to load more reposts
          scrollStep++
          performVerticalSwipe(fromYFraction = 0.76f, toYFraction = 0.28f, durationMs = 380L)
          if (!sleepInterruptible(1150L, countdown = false)) break
        }

        // Scroll back toward top so the first repost is ready
        if (scrollStep > 1 && !stopRequested) {
          SweepSessionStore.setMode(EngineMode.SCANNING, "Kembali ke atas daftar...")
          repeat(minOf(scrollStep, 6)) {
            if (stopRequested) return@repeat
            performVerticalSwipe(fromYFraction = 0.30f, toYFraction = 0.80f, durationMs = 240L)
            delay(320L)
          }
        }

        val total = discoveredSignatures.size
        val summary = if (stopRequested) {
          "Scan dihentikan ($total repost terdeteksi)"
        } else {
          "Scan selesai! Ditemukan $total repost."
        }
        SweepSessionStore.addLog(if (stopRequested) LogLevel.WARN else LogLevel.SUCCESS, summary)
        SweepSessionStore.setMode(EngineMode.IDLE, summary)
      } catch (e: Exception) {
        SweepSessionStore.addLog(LogLevel.ERROR, "Error saat scan: ${e.message}")
        SweepSessionStore.setMode(EngineMode.IDLE, "Scan gagal")
      } finally {
        stopRequested = false
        pauseRequested = false
      }
    }
  }

  /* ---------------- Delete All Reposts Engine ---------------- */

  private fun launchDeleteAll() {
    if (activeJob?.isActive == true) return
    stopRequested = false
    pauseRequested = false

    activeJob = serviceScope.launch {
      val settings = SweepSessionStore.state.value.settings
      SweepSessionStore.resetDryRunItemsToQueued()

      val modeTag = if (settings.dryRun) "[SIMULASI / DRY RUN]" else "[HAPUS AKTIF]"
      val maxLimit = if (settings.maxPerSession > 0) settings.maxPerSession else Int.MAX_VALUE

      SweepSessionStore.setMode(EngineMode.DELETING, "Menyiapkan penghapusan repost...")
      SweepSessionStore.addLog(
        LogLevel.INFO,
        "$modeTag Mulai hapus repost (jeda ${settings.minDelaySec}–${settings.maxDelaySec}d${
          if (maxLimit < Int.MAX_VALUE) ", batas $maxLimit video" else ", semua video"
        })."
      )

      var sessionProcessed = 0
      var consecutiveMisses = 0
      var lastVideoSignature = ""

      try {
        while (!stopRequested && sessionProcessed < maxLimit) {
          if (pauseRequested) {
            waitWhilePaused()
            if (stopRequested) break
          }

          val safetyBefore = detectSafetyAlert()
          if (safetyBefore != null) {
            handleSafetyPause(safetyBefore)
            if (stopRequested) break
          }

          // Check if currently in full-screen video player (Share icon visible)
          var shareNode = findShareButtonNode()
          if (shareNode == null) {
            // We are likely on the Reposts profile grid — check empty state first
            if (collectAllVisibleTexts().any { TikTokNodeMatcher.isEmptyRepostText(it) }) {
              SweepSessionStore.addLog(LogLevel.INFO, "Tab Repost sudah kosong!")
              break
            }

            // Tap first visible repost grid thumbnail to enter video feed
            val tiles = findVisibleGridVideoTiles()
            val firstTile = tiles.firstOrNull()
            if (firstTile == null) {
              consecutiveMisses++
              if (consecutiveMisses >= 3) {
                SweepSessionStore.addLog(
                  LogLevel.INFO,
                  "Tidak ada lagi video repost ditemukan di layar."
                )
                break
              }
              delay(900L)
              continue
            }

            SweepSessionStore.setMode(EngineMode.DELETING, "Membuka video repost...")
            dispatchTap(firstTile.centerX, firstTile.centerY)
            shareNode = waitForNode(timeoutMs = 3500L) { node ->
              TikTokNodeMatcher.isShareButton(node.text, node.contentDescription, node.viewIdResourceName)
            }
            if (shareNode == null) {
              consecutiveMisses++
              SweepSessionStore.addLog(LogLevel.WARN, "Tombol Share belum muncul di video, mencoba ulang...")
              if (consecutiveMisses >= 3) break
              continue
            }
          }

          consecutiveMisses = 0
          val videoMeta = extractCurrentVideoMeta()
          val currentSig = "${videoMeta.author}|${videoMeta.description.take(40)}"

          val itemId = "del_${System.currentTimeMillis()}_${sessionProcessed + 1}"
          val label = videoMeta.author.ifEmpty { "Video #${sessionProcessed + 1}" }

          SweepSessionStore.setMode(
            EngineMode.DELETING,
            if (settings.dryRun) "Simulasi: $label" else "Menghapus repost $label..."
          )

          if (settings.dryRun) {
            sessionProcessed++
            SweepSessionStore.upsertRecord(
              findOrCreateRecord(videoMeta, itemId, RepostStatus.DRY_RUN, "Simulasi (tidak dihapus sungguhan)")
            )
            SweepSessionStore.addLog(LogLevel.SUCCESS, "[Dry Run] Simulasi hapus repost $label.")
          } else {
            val outcome = performUnrepostOnActiveVideo(shareNode)
            if (outcome.safetyAlert != null) {
              handleSafetyPause(outcome.safetyAlert)
              if (stopRequested) break
              continue
            }

            sessionProcessed++
            if (outcome.removed) {
              SweepSessionStore.upsertRecord(
                findOrCreateRecord(videoMeta, itemId, RepostStatus.DELETED, "")
              )
              SweepSessionStore.addLog(LogLevel.SUCCESS, "Berhasil hapus repost $label.")
            } else {
              SweepSessionStore.upsertRecord(
                findOrCreateRecord(videoMeta, itemId, RepostStatus.FAILED, outcome.reason)
              )
              SweepSessionStore.addLog(LogLevel.WARN, "Dilewati $label: ${outcome.reason}")
            }
          }

          if (stopRequested || sessionProcessed >= maxLimit) break

          // Human-like anti-limit delay & optional cooldown breather
          val delayMs = SweepLogic.computeRandomDelayMs(settings.minDelaySec, settings.maxDelaySec)
          val takeCooldown = SweepLogic.shouldTakeCooldown(sessionProcessed, settings)

          if (takeCooldown) {
            val cooldownMs = settings.cooldownSec.coerceAtLeast(5) * 1000L
            SweepSessionStore.addLog(
              LogLevel.WAIT,
              "Istirahat anti-limit ${settings.cooldownSec} detik setelah $sessionProcessed video."
            )
            if (!sleepInterruptible(cooldownMs, countdown = true, cooldownActive = true)) break
          } else {
            val secText = String.format("%.1f", delayMs / 1000.0)
            SweepSessionStore.addLog(LogLevel.WAIT, "Jeda acak ${secText}d sebelum video berikutnya.")
            if (!sleepInterruptible(delayMs, countdown = true, cooldownActive = false)) break
          }

          // Advance to next reposted video by swiping up in TikTok's Repost video feed
          lastVideoSignature = currentSig
          performVerticalSwipe(fromYFraction = 0.78f, toYFraction = 0.22f, durationMs = 310L)
          delay(950L)

          val nextMeta = extractCurrentVideoMeta()
          val nextSig = "${nextMeta.author}|${nextMeta.description.take(40)}"
          if (nextSig == lastVideoSignature && nextSig != "|") {
            // Reached end of Repost feed — return to profile grid to verify if anything remains
            performGlobalAction(GLOBAL_ACTION_BACK)
            delay(1000L)
            if (collectAllVisibleTexts().any { TikTokNodeMatcher.isEmptyRepostText(it) } ||
              findVisibleGridVideoTiles().isEmpty()
            ) {
              SweepSessionStore.addLog(LogLevel.INFO, "Semua repost pada tab sudah habis diproses.")
              break
            }
          }
        }

        val finalStats = SweepSessionStore.state.value.stats
        val summary = when {
          settings.dryRun -> "Simulasi selesai: ${finalStats.dryRunCount} repost diproses."
          stopRequested -> "Dihentikan. Terhapus: ${finalStats.deleted}, Lewat: ${finalStats.failed}."
          sessionProcessed >= maxLimit && maxLimit < Int.MAX_VALUE ->
            "Batas sesi ($maxLimit) tercapai! Terhapus: ${finalStats.deleted}, Lewat: ${finalStats.failed}."
          else -> "Selesai! Total terhapus: ${finalStats.deleted}, Gagal/Lewat: ${finalStats.failed}."
        }
        SweepSessionStore.addLog(if (stopRequested) LogLevel.WARN else LogLevel.SUCCESS, summary)
        SweepSessionStore.setMode(EngineMode.IDLE, summary)
      } catch (e: Exception) {
        SweepSessionStore.addLog(LogLevel.ERROR, "Error saat hapus repost: ${e.message}")
        SweepSessionStore.setMode(EngineMode.IDLE, "Proses terhenti karena error")
      } finally {
        SweepSessionStore.updateDelayCountdown(0L, false)
        stopRequested = false
        pauseRequested = false
      }
    }
  }

  private data class UnrepostOutcome(
    val removed: Boolean,
    val reason: String,
    val safetyAlert: SafetyAlert? = null
  )

  private suspend fun performUnrepostOnActiveVideo(shareNode: AccessibilityNodeInfo): UnrepostOutcome {
    // 1. Check if direct Remove Repost button is already visible
    val directRemove = findNodeAcrossWindows { node ->
      TikTokNodeMatcher.isExplicitRemoveRepost(node.text, node.contentDescription)
    }
    if (directRemove != null) {
      tapNode(directRemove)
      delay(750L)
      val safety = detectSafetyAlert()
      if (safety != null) return UnrepostOutcome(false, safety.message, safety)
      return UnrepostOutcome(true, "Remove repost langsung diklik.")
    }

    // 2. Tap Share button to open Share bottom sheet
    tapNode(shareNode)
    delay(850L)

    // 3. Look for explicit "Remove repost" / "Hapus postingan ulang" across ALL windows (bottom sheet)
    var removeNode = waitForNode(timeoutMs = 2000L) { node ->
      TikTokNodeMatcher.isExplicitRemoveRepost(node.text, node.contentDescription)
    }

    // If not immediately visible in Share sheet, try a small horizontal swipe on the lower Share row
    if (removeNode == null) {
      val dm = resources.displayMetrics
      val rowY = dm.heightPixels * 0.72f
      dispatchSwipe(dm.widthPixels * 0.80f, rowY, dm.widthPixels * 0.20f, rowY, 260L)
      delay(500L)
      removeNode = findNodeAcrossWindows { node ->
        TikTokNodeMatcher.isExplicitRemoveRepost(node.text, node.contentDescription)
      }
    }

    if (removeNode != null) {
      tapNode(removeNode)
      delay(800L)
      val safety = detectSafetyAlert()
      if (safety != null) return UnrepostOutcome(false, safety.message, safety)
      return UnrepostOutcome(true, "Opsi Remove Repost pada menu Share diklik.")
    }

    // Safety guard: check if only plain "Repost" / "Posting ulang" is present (already un-reposted)
    val addOnlyNode = findNodeAcrossWindows { node ->
      TikTokNodeMatcher.isAddRepostOnly(node.text, node.contentDescription)
    }
    // Dismiss share sheet safely
    performGlobalAction(GLOBAL_ACTION_BACK)
    delay(450L)

    return if (addOnlyNode != null) {
      UnrepostOutcome(false, "Sudah tidak di-repost (tombol hanya 'Repost', dilewati agar aman).")
    } else {
      UnrepostOutcome(false, "Tombol 'Remove repost' / 'Hapus postingan ulang' tidak ditemukan di menu Share.")
    }
  }

  private fun findOrCreateRecord(
    meta: VideoMeta,
    fallbackId: String,
    status: RepostStatus,
    errorNote: String
  ): RepostRecord {
    val existingQueued = SweepSessionStore.state.value.items.firstOrNull {
      it.status == RepostStatus.QUEUED
    }
    val nowIso = SweepLogic.currentIsoUtc()
    return if (existingQueued != null) {
      existingQueued.copy(
        author = meta.author.ifEmpty { existingQueued.author },
        description = meta.description.ifEmpty { existingQueued.description },
        status = status,
        deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
        errorNote = errorNote
      )
    } else {
      RepostRecord(
        id = fallbackId,
        author = meta.author,
        description = meta.description.ifEmpty { "Repost video" },
        status = status,
        scannedAtIso = nowIso,
        deletedAtIso = if (status == RepostStatus.DELETED || status == RepostStatus.DRY_RUN) nowIso else null,
        errorNote = errorNote
      )
    }
  }

  /* ---------------- Safety & Interruptible Timing ---------------- */

  private fun detectSafetyAlert(): SafetyAlert? {
    val texts = collectAllVisibleTexts()
    for (t in texts) {
      if (TikTokNodeMatcher.isCaptchaText(t)) {
        return SafetyAlert(
          type = SafetyAlertType.CAPTCHA,
          message = "Verifikasi keamanan (CAPTCHA) TikTok muncul. Selesaikan manual di TikTok lalu klik Lanjutkan."
        )
      }
      if (TikTokNodeMatcher.isRateLimitText(t)) {
        return SafetyAlert(
          type = SafetyAlertType.RATE_LIMIT,
          message = "TikTok mendeteksi aktivitas terlalu cepat. Dijeda otomatis—tunggu sebentar atau naikkan jeda delay."
        )
      }
    }
    return null
  }

  private suspend fun handleSafetyPause(alert: SafetyAlert) {
    pauseRequested = true
    SweepSessionStore.setMode(
      EngineMode.CAPTCHA_PAUSED,
      actionText = if (alert.type == SafetyAlertType.CAPTCHA) "Dijeda: selesaikan CAPTCHA manual" else "Dijeda: rate limit",
      safetyAlert = alert
    )
    SweepSessionStore.addLog(LogLevel.WARN, alert.message)
    waitWhilePaused()
  }

  private suspend fun waitWhilePaused() {
    while (pauseRequested && !stopRequested) {
      delay(250L)
    }
    if (!stopRequested && (SweepSessionStore.state.value.mode == EngineMode.PAUSED ||
        SweepSessionStore.state.value.mode == EngineMode.CAPTCHA_PAUSED)
    ) {
      SweepSessionStore.setMode(EngineMode.DELETING, "Melanjutkan penghapusan...", safetyAlert = null)
    }
  }

  private suspend fun sleepInterruptible(
    totalMs: Long,
    countdown: Boolean,
    cooldownActive: Boolean = false
  ): Boolean {
    var remaining = totalMs.coerceAtLeast(0L)
    var lastBroadcast = 0L

    while (remaining > 0L) {
      if (stopRequested) {
        SweepSessionStore.updateDelayCountdown(0L, false)
        return false
      }
      if (pauseRequested) {
        waitWhilePaused()
        if (stopRequested) {
          SweepSessionStore.updateDelayCountdown(0L, false)
          return false
        }
      }

      val safety = detectSafetyAlert()
      if (safety != null) {
        handleSafetyPause(safety)
        if (stopRequested) return false
      }

      val slice = minOf(200L, remaining)
      if (countdown) {
        val now = System.currentTimeMillis()
        if (now - lastBroadcast >= 400L) {
          lastBroadcast = now
          SweepSessionStore.updateDelayCountdown(remaining, cooldownActive)
        }
      }
      delay(slice)
      remaining -= slice
    }

    if (countdown) {
      SweepSessionStore.updateDelayCountdown(0L, false)
    }
    return true
  }

  /* ---------------- Accessibility Tree Inspection ---------------- */

  private data class GridTile(
    val signature: String,
    val author: String,
    val description: String,
    val views: String,
    val centerX: Float,
    val centerY: Float
  )

  private data class VideoMeta(
    val author: String,
    val description: String
  )

  private fun getActiveRoots(): List<AccessibilityNodeInfo> {
    val roots = mutableListOf<AccessibilityNodeInfo>()
    try {
      windows?.forEach { win ->
        val r = win.root ?: return@forEach
        if (r.packageName?.toString() != packageName) {
          roots.add(r)
        }
      }
    } catch (_: Exception) {
    }
    if (roots.isEmpty()) {
      rootInActiveWindow?.let { r ->
        if (r.packageName?.toString() != packageName) {
          roots.add(r)
        }
      }
    }
    return roots
  }

  private fun collectAllVisibleTexts(): List<String> {
    val out = mutableListOf<String>()
    for (root in getActiveRoots()) {
      traverseTree(root) { node ->
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        false
      }
    }
    return out
  }

  private fun findNodeAcrossWindows(
    predicate: (AccessibilityNodeInfo) -> Boolean
  ): AccessibilityNodeInfo? {
    for (root in getActiveRoots()) {
      val hit = traverseTree(root, predicate)
      if (hit != null) return hit
    }
    return null
  }

  private suspend fun waitForNode(
    timeoutMs: Long,
    predicate: (AccessibilityNodeInfo) -> Boolean
  ): AccessibilityNodeInfo? {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline && !stopRequested) {
      val hit = findNodeAcrossWindows(predicate)
      if (hit != null) return hit
      delay(220L)
    }
    return null
  }

  private fun findShareButtonNode(): AccessibilityNodeInfo? =
    findNodeAcrossWindows { node ->
      TikTokNodeMatcher.isShareButton(node.text, node.contentDescription, node.viewIdResourceName)
    }

  /**
   * Detects TikTok's 3-column profile Reposts grid tiles using geometric bounds & view hierarchy.
   */
  private fun findVisibleGridVideoTiles(): List<GridTile> {
    val dm = resources.displayMetrics
    val screenW = dm.widthPixels
    val screenH = dm.heightPixels
    val minTileW = (screenW * 0.25f).toInt()
    val maxTileW = (screenW * 0.42f).toInt()
    val minTileH = (screenW * 0.30f).toInt()
    val topCutoff = (screenH * 0.16f).toInt()
    val bottomCutoff = (screenH * 0.90f).toInt()

    val tiles = mutableListOf<GridTile>()
    val seenBounds = mutableSetOf<String>()

    for (root in getActiveRoots()) {
      traverseTree(root) { node ->
        if (!node.isVisibleToUser) return@traverseTree false
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val w = rect.width()
        val h = rect.height()

        if (w in minTileW..maxTileW && h >= minTileH && rect.top >= topCutoff && rect.bottom <= bottomCutoff) {
          val clickable = node.isClickable || (node.parent?.isClickable == true)
          if (clickable) {
            val boundKey = "${rect.left / 12}_${rect.top / 12}_${w / 12}"
            if (seenBounds.add(boundKey)) {
              val nodeTexts = collectSubtreeTexts(node)
              val views = nodeTexts.firstOrNull { TikTokNodeMatcher.looksLikeViewsCount(it) } ?: ""
              val desc = node.contentDescription?.toString()?.trim()
                ?: nodeTexts.firstOrNull { !TikTokNodeMatcher.looksLikeViewsCount(it) }
                ?: ""
              val author = TikTokNodeMatcher.extractAccountHandle(nodeTexts) ?: ""
              val signature = if (desc.isNotEmpty() || views.isNotEmpty()) {
                "$desc|$views|$author"
              } else {
                "tile_${rect.left / 20}_${rect.top / 20}_${node.hashCode()}"
              }
              tiles.add(
                GridTile(
                  signature = signature,
                  author = author,
                  description = desc,
                  views = views,
                  centerX = rect.exactCenterX(),
                  centerY = rect.exactCenterY()
                )
              )
            }
          }
        }
        false
      }
    }

    return tiles.sortedWith(compareBy<GridTile>({ (it.centerY / 40).toInt() }, { it.centerX }))
  }

  private fun extractCurrentVideoMeta(): VideoMeta {
    val texts = collectAllVisibleTexts()
    val author = TikTokNodeMatcher.extractAccountHandle(texts) ?: ""
    val desc = texts.firstOrNull { t ->
      t.length in 12..140 &&
        !t.startsWith("@") &&
        !TikTokNodeMatcher.looksLikeViewsCount(t) &&
        !TikTokNodeMatcher.isCaptchaText(t)
    } ?: ""
    return VideoMeta(author = author, description = desc)
  }

  private fun collectSubtreeTexts(node: AccessibilityNodeInfo): List<String> {
    val list = mutableListOf<String>()
    traverseTree(node) { n ->
      n.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { list.add(it) }
      n.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { list.add(it) }
      false
    }
    return list
  }

  private fun traverseTree(
    node: AccessibilityNodeInfo?,
    visitor: (AccessibilityNodeInfo) -> Boolean
  ): AccessibilityNodeInfo? {
    if (node == null) return null
    if (visitor(node)) return node
    for (i in 0 until node.childCount) {
      val child = try {
        node.getChild(i)
      } catch (_: Exception) {
        null
      }
      val found = traverseTree(child, visitor)
      if (found != null) return found
    }
    return null
  }

  /* ---------------- Human-Like Tap & Swipe Gestures ---------------- */

  private suspend fun tapNode(node: AccessibilityNodeInfo): Boolean {
    // Try accessibility ACTION_CLICK on clickable node or parent first
    var cur: AccessibilityNodeInfo? = node
    var depth = 0
    while (cur != null && depth < 4) {
      if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
        return true
      }
      cur = cur.parent
      depth++
    }
    // Fallback to gesture tap on center bounds
    val rect = Rect()
    node.getBoundsInScreen(rect)
    if (rect.width() > 0 && rect.height() > 0) {
      return dispatchTap(rect.exactCenterX(), rect.exactCenterY())
    }
    return false
  }

  private suspend fun performVerticalSwipe(
    fromYFraction: Float,
    toYFraction: Float,
    durationMs: Long
  ): Boolean {
    val dm = resources.displayMetrics
    val x = dm.widthPixels * 0.50f
    val y1 = dm.heightPixels * fromYFraction
    val y2 = dm.heightPixels * toYFraction
    return dispatchSwipe(x, y1, x, y2, durationMs)
  }

  private suspend fun dispatchTap(x: Float, y: Float): Boolean =
    withContext(Dispatchers.Main) {
      suspendCancellableCoroutine { cont ->
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
          .addStroke(GestureDescription.StrokeDescription(path, 0L, 65L))
          .build()
        val dispatched = dispatchGesture(
          gesture,
          object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(false)
            }
          },
          null
        )
        if (!dispatched && cont.isActive) cont.resume(false)
      }
    }

  private suspend fun dispatchSwipe(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    durationMs: Long
  ): Boolean =
    withContext(Dispatchers.Main) {
      suspendCancellableCoroutine { cont ->
        val path = Path().apply {
          moveTo(x1, y1)
          lineTo(x2, y2)
        }
        val gesture = GestureDescription.Builder()
          .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(120L)))
          .build()
        val dispatched = dispatchGesture(
          gesture,
          object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(false)
            }
          },
          null
        )
        if (!dispatched && cont.isActive) cont.resume(false)
      }
    }
}
