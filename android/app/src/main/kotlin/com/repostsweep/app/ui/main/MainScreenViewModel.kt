package com.repostsweep.app.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.data.SweepSessionStore
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.webview.TikTokSessionHelper
import com.repostsweep.app.webview.TikTokWebViewController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainScreenViewModel : ViewModel() {

  val uiState: StateFlow<SweepUiState> = SweepSessionStore.state

  private var webController: TikTokWebViewController? = null
  private var demoJob: Job? = null
  @Volatile private var demoPaused = false

  fun attachController(context: Context): TikTokWebViewController {
    SweepSessionStore.init(context, TikTokSessionHelper.hasStoredTikTokSession())
    val existing = webController
    if (existing != null) return existing
    return TikTokWebViewController(context.applicationContext).also {
      webController = it
    }
  }

  override fun onCleared() {
    demoJob?.cancel()
    webController?.destroy()
    webController = null
    super.onCleared()
  }

  /* ---------------- Auth & Login ---------------- */

  fun startLogin(method: LoginMethod) {
    demoJob?.cancel()
    webController?.openLogin(method)
  }

  fun enterDemoMode() {
    demoJob?.cancel()
    SweepSessionStore.enterDemoMode()
  }

  fun openLiveBrowser() {
    if (uiState.value.authState == AuthState.DEMO_MODE) return
    webController?.openLiveTikTokHome()
  }

  fun reloadBrowser() {
    webController?.reloadPage()
  }

  fun closeWebViewSheet() {
    webController?.closeWebViewOverlay()
  }

  fun verifyLoginManually(): Boolean = webController?.verifyLoginManually() ?: false

  fun logout() {
    demoJob?.cancel()
    demoPaused = false
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      SweepSessionStore.completeLogout()
    } else {
      webController?.logout()
    }
  }

  /* ---------------- Scan & Delete All ---------------- */

  fun startScan() {
    if (uiState.value.mode == EngineMode.SCANNING || uiState.value.mode == EngineMode.DELETING) return
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      runDemoScan()
    } else {
      webController?.startScan()
    }
  }

  fun dismissCleanAlert() {
    SweepSessionStore.dismissCleanAlert()
  }

  fun startDeleteAll(selectedIds: List<String> = emptyList()) {
    if (uiState.value.mode == EngineMode.SCANNING || uiState.value.mode == EngineMode.DELETING) return
    val settings = uiState.value.settings
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      runDemoDeleteAll(selectedIds)
    } else {
      webController?.startDeleteAll(settings, selectedIds)
    }
  }

  fun pauseOrResume() {
    val mode = uiState.value.mode
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      if (mode == EngineMode.DELETING) {
        demoPaused = true
        SweepSessionStore.setMode(EngineMode.PAUSED, "Proses dijeda")
        SweepSessionStore.addLog(LogLevel.WARN, "[Demo] Dijeda.")
      } else if (mode == EngineMode.PAUSED) {
        demoPaused = false
        SweepSessionStore.setMode(EngineMode.DELETING, "Melanjutkan penghapusan...")
        SweepSessionStore.addLog(LogLevel.INFO, "[Demo] Dilanjutkan.")
      }
      return
    }

    if (mode == EngineMode.PAUSED || mode == EngineMode.CAPTCHA_PAUSED) {
      webController?.resume()
    } else if (mode == EngineMode.DELETING) {
      webController?.pause()
    }
  }

  fun stopActiveJob() {
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      val wasScanning = uiState.value.mode == EngineMode.SCANNING
      demoJob?.cancel()
      demoPaused = false
      if (wasScanning) {
        SweepSessionStore.completeScan(stoppedEarly = true)
      } else {
        SweepSessionStore.finishDeletion(stoppedByUser = true)
      }
      return
    }
    webController?.stop()
  }

  /* ---------------- Demo Mode (1,000 Reposts Live Animation Showcase) ---------------- */

  private fun runDemoScan() {
    demoJob?.cancel()
    demoPaused = false
    SweepSessionStore.setMode(EngineMode.CHECKING_LOGIN, "Memeriksa sesi @demo_user...")

    val sampleAuthors = listOf(
      "whiteline", "applepieandelmo", "kuliner_nusantara", "tech_indonesia",
      "travel_bali", "komedi_receh", "musik_indie", "desain_uiux",
      "otomotif_id", "kopi_senja"
    )
    val sampleCaptions = listOf(
      "piii sinyo nabrak piiii #carsoftiktok",
      "POV nongkrong estetik tengah malam",
      "Tips produktif buat developer & mahasiswa",
      "Resep simpel 5 menit langsung jadi",
      "Momen sunset terbaik Bali 2026",
      "Review gadget terbaru worth it atau skip?"
    )

    demoJob = viewModelScope.launch {
      delay(350L)
      SweepSessionStore.prepareNewScan()
      SweepSessionStore.updateStep("Membuka tab Repost di @demo_user...")
      SweepSessionStore.addLog(LogLevel.SCAN, "[Demo] Membuka tab Repost @demo_user...")
      delay(350L)

      val totalDemo = 1000
      val batchSize = 50
      val nowIso = SweepLogic.currentIsoUtc()
      var created = 0

      while (created < totalDemo && isActive) {
        val batch = buildList(batchSize) {
          repeat(batchSize) {
            created++
            add(
              RepostRecord(
                id = "demo_$created",
                author = sampleAuthors[created % sampleAuthors.size],
                description = "${sampleCaptions[created % sampleCaptions.size]} #$created",
                views = "${(created % 95) + 5}.${created % 9}K",
                year = if (created % 3 == 0) "2025" else "2026",
                url = "https://www.tiktok.com/@${sampleAuthors[created % sampleAuthors.size]}/video/740000000$created",
                status = RepostStatus.QUEUED,
                scannedAtIso = nowIso
              )
            )
          }
        }
        SweepSessionStore.appendScannedBatch(batch)
        delay(85L)
      }

      SweepSessionStore.completeScan(stoppedEarly = false)
      SweepSessionStore.addLog(LogLevel.SUCCESS, "[Demo] Scan selesai — 1,000 repost ditemukan.")
    }
  }

  private fun runDemoDeleteAll(selectedIds: List<String> = emptyList()) {
    demoJob?.cancel()
    demoPaused = false
    SweepSessionStore.resetDryRunItems()
    val targetSet = selectedIds.takeIf { it.isNotEmpty() }?.toSet()
    val queued = uiState.value.items.filter {
      it.status == RepostStatus.QUEUED && (targetSet == null || targetSet.contains(it.id))
    }
    SweepSessionStore.setMode(EngineMode.DELETING, "Menghapus ${queued.size} repost super cepat...")
    SweepSessionStore.addLog(LogLevel.INFO, "[Demo] Mode Hyper-Speed — menghapus ${queued.size} → 0 repost...")

    demoJob = viewModelScope.launch {
      val settings = uiState.value.settings
      var processed = 0

      for (item in queued) {
        if (!isActive) break
        while (demoPaused && isActive) {
          delay(120L)
        }
        if (!isActive) break

        val st = if (settings.dryRun) RepostStatus.DRY_RUN else RepostStatus.DELETED
        SweepSessionStore.markItemResult(item.id, item.author, st)
        processed++

        val stepDelay = if (processed <= 6) 65L else 8L
        SweepSessionStore.updateDelayCountdown(delayMs = 0L, cooldownActive = false)
        delay(stepDelay)
      }

      val allCleared = targetSet == null || uiState.value.items.none { it.status == RepostStatus.QUEUED }
      SweepSessionStore.finishDeletion(stoppedByUser = false, reachedEnd = allCleared)
      SweepSessionStore.addLog(LogLevel.SUCCESS, "[Demo] Selesai — $processed repost berhasil dihapus!")
    }
  }

  /* ---------------- Settings & Export ---------------- */

  fun applyPreset(preset: DelayPreset) {
    SweepSessionStore.updateSettings {
      it.copy(
        minDelaySec = preset.minSec,
        maxDelaySec = preset.maxSec,
        cooldownEnabled = preset != DelayPreset.INSTANT,
        cooldownEvery = if (preset.cooldownEvery > 0) preset.cooldownEvery else it.cooldownEvery,
        cooldownSec = if (preset.cooldownSec > 0) preset.cooldownSec else it.cooldownSec
      )
    }
  }

  fun updateMinDelay(value: Float) {
    SweepSessionStore.updateSettings {
      val clamped = value.coerceIn(0.0f, 15f)
      it.copy(minDelaySec = clamped, maxDelaySec = maxOf(clamped, it.maxDelaySec))
    }
  }

  fun updateMaxDelay(value: Float) {
    SweepSessionStore.updateSettings {
      val clamped = value.coerceIn(it.minDelaySec, 20f)
      it.copy(maxDelaySec = clamped)
    }
  }

  fun updateMaxPerSession(limit: Int) {
    SweepSessionStore.updateSettings { it.copy(maxPerSession = limit.coerceAtLeast(0)) }
  }

  fun toggleCooldown(enabled: Boolean) {
    SweepSessionStore.updateSettings { it.copy(cooldownEnabled = enabled) }
  }

  fun toggleDryRun(enabled: Boolean) {
    SweepSessionStore.updateSettings { it.copy(dryRun = enabled) }
  }

  fun clearLogs() = SweepSessionStore.clearLogs()

  fun recordsForExport(deletedOnly: Boolean): List<RepostRecord> {
    val all = uiState.value.items
    return if (deletedOnly) {
      all.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
    } else {
      all
    }
  }

  fun buildExportCsv(deletedOnly: Boolean): String =
    SweepLogic.buildExportCsv(recordsForExport(deletedOnly))

  fun buildExportJson(deletedOnly: Boolean): String =
    SweepLogic.buildExportJson(
      accountHandle = uiState.value.account?.username,
      filterName = if (deletedOnly) "deleted" else "all",
      records = recordsForExport(deletedOnly)
    )

  fun logExportSuccess(filename: String, count: Int) {
    SweepSessionStore.addLog(LogLevel.SUCCESS, "Exported $count items to $filename.")
  }

  fun logExportError(message: String) {
    SweepSessionStore.addLog(LogLevel.ERROR, "Export failed: $message")
  }
}
