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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.ui.screens.DashboardScreen
import com.repostsweep.app.ui.screens.LoginScreen
import com.repostsweep.app.ui.screens.WebViewChromeHeader
import com.repostsweep.app.ui.theme.ObsidianBg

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
        Toast.makeText(context, "CSV disimpan (${records.size} data)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Error")
        Toast.makeText(context, "Gagal menyimpan CSV", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(context, "JSON disimpan (${records.size} data)", Toast.LENGTH_SHORT).show()
      }.onFailure { err ->
        viewModel.logExportError(err.message ?: "Error")
        Toast.makeText(context, "Gagal menyimpan JSON", Toast.LENGTH_SHORT).show()
      }
    }
  }

  BackHandler(enabled = state.webViewVisible) {
    viewModel.closeWebViewSheet()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
  ) {
    // 1. Primary Screen Layer: Login Screen vs Authenticated Dashboard
    val isAuthenticated = state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE
    if (!isAuthenticated) {
      LoginScreen(
        onSelectLoginMethod = { method -> viewModel.startLogin(method) },
        onEnterDemoMode = { viewModel.enterDemoMode() }
      )
    } else {
      DashboardScreen(
        state = state,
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
            val scope = if (deletedOnly) "deleted" else "all"
            csvLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.csv")
          }
        },
        onExportJson = { deletedOnly ->
          val count = viewModel.recordsForExport(deletedOnly).size
          if (count == 0) {
            Toast.makeText(context, "Belum ada data untuk di-export", Toast.LENGTH_SHORT).show()
          } else {
            pendingExportDeletedOnly = deletedOnly
            val scope = if (deletedOnly) "deleted" else "all"
            jsonLauncher.launch("tiktok-reposts-$scope-${SweepLogic.exportFileStamp()}.json")
          }
        }
      )
    }

    // 2. Persistent TikTok WebView Host:
    //    - Stays alive at 1dp invisible when executing Scan/Delete in background
    //    - Expands full-screen with sleek chrome during QR/Email/Google Login, CAPTCHA, or Browser view
    val webOverlayModifier = if (state.webViewVisible) {
      Modifier
        .fillMaxSize()
        .zIndex(10f)
        .background(ObsidianBg)
    } else {
      Modifier
        .size(1.dp)
        .alpha(0f)
        .zIndex(-1f)
    }

    Column(modifier = webOverlayModifier) {
      if (state.webViewVisible) {
        WebViewChromeHeader(
          state = state,
          onReload = { viewModel.reloadBrowser() },
          onClose = { viewModel.closeWebViewSheet() },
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
  }
}
