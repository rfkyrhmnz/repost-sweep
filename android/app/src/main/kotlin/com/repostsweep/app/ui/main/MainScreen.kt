package com.repostsweep.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repostsweep.app.ui.screens.UnreelAppScreen
import com.repostsweep.app.ui.screens.WebViewChromeHeader
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.util.CompletionNotifier

@Composable
fun MainScreen(
  viewModel: MainScreenViewModel
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val webController = remember(context) { viewModel.attachController(context) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { }

  LaunchedEffect(Unit) {
    CompletionNotifier.ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(state.showCleanAlert) {
    if (state.showCleanAlert) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      val cleaned = (state.stats.deleted + state.stats.dryRunCount).coerceAtLeast(state.stats.totalScanned)
      CompletionNotifier.notifyAllClean(context, cleaned, state.account?.username)
      Toast.makeText(context, "✓ Semua repost sudah bersih! (0 tersisa)", Toast.LENGTH_LONG).show()
    }
  }

  BackHandler(enabled = state.webViewVisible) {
    viewModel.closeWebViewSheet()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBlack)
  ) {
    // 1. Full-Viewport Persistent TikTok WebView (NEVER 1dp so Reposts grid & Cinema Mode work 100%!)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .zIndex(if (state.webViewVisible) 10f else 0f)
        .background(ObsidianBlack)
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

    // 2. Opaque Obsidian-Violet UI Layer
    Box(
      modifier = Modifier
        .fillMaxSize()
        .zIndex(1f)
        .background(ObsidianBlack)
    ) {
      UnreelAppScreen(
        state = state,
        onSelectLoginMethod = { viewModel.startLogin(it) },
        onEnterDemoMode = { viewModel.enterDemoMode() },
        onStartScan = { viewModel.startScan() },
        onStartDeleteAll = { selectedIds -> viewModel.startDeleteAll(selectedIds) },
        onPauseResume = { viewModel.pauseOrResume() },
        onStopJob = { viewModel.stopActiveJob() },
        onOpenBrowser = { viewModel.openLiveBrowser() },
        onLogout = { viewModel.logout() },
        onDismissCleanAlert = { viewModel.dismissCleanAlert() },
        onClearLogs = { viewModel.clearLogs() }
      )
    }
  }
}
