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

  fun startDeleteAll() {
    if (uiState.value.mode == EngineMode.SCANNING || uiState.value.mode == EngineMode.DELETING) return
    val settings = uiState.value.settings
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      runDemoDeleteAll()
    } else {
      webController?.startDeleteAll(settings)
    }
  }

  fun pauseOrResume() {
    val mode = uiState.value.mode
    if (uiState.value.authState == AuthState.DEMO_MODE) {
      if (mode == EngineMode.DELETING) {
        demoPaused = true
        SweepSessionStore.setMode(EngineMode.PAUSED, "Simulasi dijeda")
        SweepSessionStore.addLog(LogLevel.WARN, "[Demo] Penghapusan dijeda.")
      } else if (mode == EngineMode.PAUSED) {
        demoPaused = false
        SweepSessionStore.setMode(EngineMode.DELETING, "Melanjutkan simulasi...")
        SweepSessionStore.addLog(LogLevel.INFO, "[Demo] Melanjutkan penghapusan...")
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

  /* ---------------- Demo Mode (1,000 Repost Live Showcase) ---------------- */

  private fun runDemoScan() {
    demoJob?.cancel()
    demoPaused = false
    SweepSessionStore.prepareNewScan()
    SweepSessionStore.addLog(LogLevel.SCAN, "[Demo] Memindai profil @demo_creator...")

    val sampleAuthors = listOf(
      "@kuliner_nusantara", "@tech_indonesia", "@travel_bali", "@komedi_receh",
      "@musik_indie", "@desain_uiux", "@otomotif_id", "@gaming_squad",
      "@kopi_senja", "@cat_lovers_id"
    )
    val sampleCaptions = listOf(
      "Rekomendasi tempat nongkrong estetik malam ini",
      "Tips produktif buat anak kuliah & developer",
      "Resep simpel 5 menit langsung jadi enak banget",
      "Momen sunset terbaik yang pernah direkam",
      "Tutorial animasi clean pakai Android Compose",
      "Review gadget terbaru worth it atau skip?"
    )

    demoJob = viewModelScope.launch {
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
                url = "https://www.tiktok.com/${sampleAuthors[created % sampleAuthors.size]}/video/740000000$created",
                status = RepostStatus.QUEUED,
                scannedAtIso = nowIso
              )
            )
          }
        }
        SweepSessionStore.appendScannedBatch(batch)
        delay(95L)
      }

      SweepSessionStore.completeScan(stoppedEarly = false)
      SweepSessionStore.addLog(LogLevel.SUCCESS, "[Demo] Scan selesai! Total ditemukan 1.000 repost.")
    }
  }

  private fun runDemoDeleteAll() {
    demoJob?.cancel()
    demoPaused = false
    SweepSessionStore.resetDryRunItems()
    SweepSessionStore.setMode(EngineMode.DELETING, "Menghapus 1.000 repost...")
    SweepSessionStore.addLog(LogLevel.INFO, "[Demo] Memulai penghapusan 1.000 → 0 repost...")

    demoJob = viewModelScope.launch {
      val settings = uiState.value.settings
      val maxLimit = if (settings.maxPerSession > 0) settings.maxPerSession else Int.MAX_VALUE
      val queued = uiState.value.items.filter { it.status == RepostStatus.QUEUED }
      var processed = 0

      for (item in queued) {
        if (!isActive || processed >= maxLimit) break
        while (demoPaused && isActive) {
          delay(150L)
        }
        if (!isActive) break

        val st = if (settings.dryRun) RepostStatus.DRY_RUN else RepostStatus.DELETED
        SweepSessionStore.markItemResult(item.id, item.author, st)
        processed++

        // Smooth visual countdown speed in demo mode (fast enough to watch 1000 -> 0 gracefully!)
        val fakeDelay = if (processed % 50 == 0) 280L else 28L
        SweepSessionStore.updateDelayCountdown(
          delayMs = if (processed % 50 == 0) 2800L else 1800L,
          cooldownActive = processed % 50 == 0
        )
        delay(fakeDelay)
      }

      SweepSessionStore.finishDeletion(stoppedByUser = false)
      SweepSessionStore.addLog(LogLevel.SUCCESS, "[Demo] Semua repost selesai dibersihkan (0 tersisa)!")
    }
  }

  /* ---------------- Settings & Export ---------------- */

  fun applyPreset(preset: DelayPreset) {
    SweepSessionStore.updateSettings {
      it.copy(
        minDelaySec = preset.minSec,
        maxDelaySec = preset.maxSec,
        cooldownEvery = preset.cooldownEvery,
        cooldownSec = preset.cooldownSec
      )
    }
  }

  fun updateMinDelay(value: Float) {
    SweepSessionStore.updateSettings {
      val clamped = value.coerceIn(0.5f, 15f)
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
    SweepSessionStore.addLog(LogLevel.SUCCESS, "Berhasil menyimpan $count data repost ke $filename.")
  }

  fun logExportError(message: String) {
    SweepSessionStore.addLog(LogLevel.ERROR, "Gagal export file: $message")
  }
}
