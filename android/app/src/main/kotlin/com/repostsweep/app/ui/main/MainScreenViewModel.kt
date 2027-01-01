package com.repostsweep.app.ui.main

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.ViewModel
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.data.SweepSessionStore
import com.repostsweep.app.data.TikTokNodeMatcher
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.service.TikTokRepostAccessibilityService
import kotlinx.coroutines.flow.StateFlow

class MainScreenViewModel : ViewModel() {

  val uiState: StateFlow<SweepUiState> = SweepSessionStore.state

  fun refreshEnvironment(context: Context) {
    SweepSessionStore.init(context)

    // Detect installed TikTok app variant
    val pm = context.packageManager
    val foundPkg = TikTokNodeMatcher.TIKTOK_PACKAGES.firstOrNull { pkg ->
      pm.getLaunchIntentForPackage(pkg) != null
    }
    SweepSessionStore.updateTikTokInstallation(
      installed = foundPkg != null,
      packageName = foundPkg
    )

    // Verify Accessibility Service enabled status in system settings
    val enabled = isAccessibilityServiceEnabled(context)
    if (!enabled) {
      SweepSessionStore.updateServiceConnected(false)
    }
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, TikTokRepostAccessibilityService::class.java).flattenToString()
    val enabledServices = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
      val component = splitter.next()
      if (component.equals(expected, ignoreCase = true)) {
        return true
      }
    }
    return false
  }

  fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    SweepSessionStore.addLog(
      LogLevel.INFO,
      "Membuka Pengaturan Aksesibilitas — aktifkan 'RepostSweep' lalu kembali ke aplikasi."
    )
  }

  fun launchTikTokWithOverlay(context: Context): Boolean {
    val pkg = uiState.value.tiktokPackageName
      ?: TikTokNodeMatcher.TIKTOK_PACKAGES.firstOrNull {
        context.packageManager.getLaunchIntentForPackage(it) != null
      }

    if (pkg == null) {
      SweepSessionStore.addLog(
        LogLevel.ERROR,
        "Aplikasi TikTok tidak terpasang di HP ini. Install TikTok dulu dari Play Store."
      )
      return false
    }

    SweepSessionStore.onRequestShowOverlay?.invoke(true)
    val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return if (launchIntent != null) {
      context.startActivity(launchIntent)
      SweepSessionStore.addLog(
        LogLevel.INFO,
        "Membuka TikTok ($pkg) + menampilkan panel kontrol melayang."
      )
      true
    } else {
      false
    }
  }

  fun toggleOverlay(show: Boolean) {
    SweepSessionStore.onRequestShowOverlay?.invoke(show)
  }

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

  fun pauseOrResume() {
    val mode = uiState.value.mode
    if (mode == EngineMode.PAUSED || mode == EngineMode.CAPTCHA_PAUSED) {
      SweepSessionStore.onRequestResumeDelete?.invoke()
    } else if (mode == EngineMode.DELETING) {
      SweepSessionStore.onRequestPauseDelete?.invoke()
    }
  }

  fun stopActiveJob() {
    if (uiState.value.mode == EngineMode.SCANNING) {
      SweepSessionStore.onRequestStopScan?.invoke()
    } else {
      SweepSessionStore.onRequestStopDelete?.invoke()
    }
  }

  fun clearLogs() = SweepSessionStore.clearLogs()

  fun resetSession() = SweepSessionStore.resetSession()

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
      accountHandle = uiState.value.detectedHandle,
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
