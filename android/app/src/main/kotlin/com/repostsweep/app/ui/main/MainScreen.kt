package com.repostsweep.app.ui.main

import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.ui.screens.ClearTokHomeScreen
import com.repostsweep.app.ui.screens.WebViewChromeHeader
import com.repostsweep.app.ui.theme.OledBlack

@Composable
fun MainScreen(
  viewModel: MainScreenViewModel
) {
  val context = LocalContext.current
  val webController = remember(context) { viewModel.attachController(context) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  var pendingExportDeletedOnly by remember { mutableStateOf(false) }

  val csvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val records = viewModel.recordsForExport(pendingExportDeletedOnly)
        val csv = viewModel.buildExportCsv(pendingExportDeletedOnly)
        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
        viewModel.logExportSuccess("CSV", records.size)
        Toast.makeText(context, "CSV saved (${records.size} items)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Error")
        Toast.makeText(context, "Failed to save CSV", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val jsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val records = viewModel.recordsForExport(pendingExportDeletedOnly)
        val json = viewModel.buildExportJson(pendingExportDeletedOnly)
        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        viewModel.logExportSuccess("JSON", records.size)
        Toast.makeText(context, "JSON saved (${records.size} items)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Error")
        Toast.makeText(context, "Failed to save JSON", Toast.LENGTH_SHORT).show()
      }
    }
  }

  BackHandler(enabled = state.webViewVisible) {
    viewModel.closeWebViewSheet()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OledBlack)
  ) {
    // 1. CRITICAL FIX: Full-Size Persistent TikTok WebView!
    // Always rendered at full screen size (NEVER 1dp!) so TikTok's Desktop Reposts grid,
    // getBoundingClientRect(), lazy scrolling, and thumbnails work 100% reliably behind the UI!
    Column(
      modifier = Modifier
        .fillMaxSize()
        .zIndex(if (state.webViewVisible) 10f else 0f)
        .background(OledBlack)
    ) {
      if (state.webViewVisible) {
        WebViewChromeHeader(
          state = state,
          onReload = { viewModel.reloadBrowser() },
          onClose = { viewModel.closeWebViewSheet() },
          onVerifyLoginNow = {
            if (!viewModel.verifyLoginManually()) {
              Toast.makeText(context, "Login belum terdeteksi — selesaikan di halaman TikTok dulu ya.", Toast.LENGTH_SHORT).show()
            }
          },
          onResumeAfterCaptcha = { viewModel.pauseOrResume() }
        )
      }

      AndroidView(
        factory = {
          webController.webView.apply {
            (parent as? ViewGroup)?.removeView(this)
            layoutParams = ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT
            )
          }
        },
        modifier = Modifier
          .fillMaxSize()
          .weight(1f)
      )
    }

    // 2. Opaque OLED Pitch-Black Animated UI Layer (sits at zIndex 1f over hidden WebView,
    //    and yields cleanly when WebView jumps to zIndex 10f for Login / CAPTCHA / Browser view)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .zIndex(1f)
        .background(OledBlack)
    ) {
      ClearTokHomeScreen(
        state = state,
        onSelectLoginMethod = { viewModel.startLogin(it) },
        onEnterDemoMode = { viewModel.enterDemoMode() },
        onStartScan = { viewModel.startScan() },
        onStartDeleteAll = { viewModel.startDeleteAll() },
        onPauseResume = { viewModel.pauseOrResume() },
        onStopJob = { viewModel.stopActiveJob() },
        onOpenBrowser = { viewModel.openLiveBrowser() },
        onLogout = { viewModel.logout() },
        onSelectPreset = { viewModel.applyPreset(it) },
        onMinDelayChange = { viewModel.updateMinDelay(it) },
        onMaxDelayChange = { viewModel.updateMaxDelay(it) },
        onMaxSessionChange = { viewModel.updateMaxPerSession(it) },
        onToggleCooldown = { viewModel.toggleCooldown(it) },
        onToggleDryRun = { viewModel.toggleDryRun(it) },
        onClearLogs = { viewModel.clearLogs() },
        onExportCsv = { deletedOnly ->
          val count = viewModel.recordsForExport(deletedOnly).size
          if (count == 0) {
            Toast.makeText(context, "Belum ada data untuk di-export", Toast.LENGTH_SHORT).show()
          } else {
            pendingExportDeletedOnly = deletedOnly
            val scope = if (deletedOnly) "cleaned" else "all"
            csvLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.csv")
          }
        },
        onExportJson = { deletedOnly ->
          val count = viewModel.recordsForExport(deletedOnly).size
          if (count == 0) {
            Toast.makeText(context, "Belum ada data untuk di-export", Toast.LENGTH_SHORT).show()
          } else {
            pendingExportDeletedOnly = deletedOnly
            val scope = if (deletedOnly) "cleaned" else "all"
            jsonLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.json")
          }
        }
      )
    }
  }
}
