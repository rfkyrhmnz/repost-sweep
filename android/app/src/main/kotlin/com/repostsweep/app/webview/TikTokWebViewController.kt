package com.repostsweep.app.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.repostsweep.app.data.SweepLogic
import com.repostsweep.app.data.SweepSessionStore
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SafetyAlert
import com.repostsweep.app.model.SafetyAlertType
import com.repostsweep.app.model.SweepSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * Full-viewport persistent TikTok WebView controller for Unreel.
 * Includes a hard scan watchdog so scanning NEVER hangs silently without feedback!
 */
class TikTokWebViewController(context: Context) {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var pendingActionAfterNav: String? = null // "scan", "delete", or "final_check"
  private var pendingDeleteSettings: SweepSettings? = null
  private var activeTargetIds: List<String> = emptyList()
  private var finalCheckCount = 0
  private var profileRedirectCount = 0
  private var loginPollRunnable: Runnable? = null
  private var scanWatchdogRunnable: Runnable? = null

  val webView: WebView = createConfiguredWebView(context)

  @SuppressLint("SetJavaScriptEnabled")
  private fun createConfiguredWebView(context: Context): WebView {
    return WebView(context).apply {
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        userAgentString = TikTokSessionHelper.DESKTOP_CHROME_UA
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        javaScriptCanOpenWindowsAutomatically = true
        setSupportMultipleWindows(false)
        mediaPlaybackRequiresUserGesture = true
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
      }

      val cm = CookieManager.getInstance()
      cm.setAcceptCookie(true)
      cm.setAcceptThirdPartyCookies(this, true)

      addJavascriptInterface(NativeBridge(), "UnreelNative")

      webChromeClient = WebChromeClient()
      webViewClient = object : WebViewClient() {

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
          val url = request?.url?.toString() ?: return false
          if (!(url.startsWith("https://") || url.startsWith("http://"))) {
            return true
          }
          if (url.startsWith("https://m.tiktok.com")) {
            view?.loadUrl(
              url.replace("https://m.tiktok.com", "https://www.tiktok.com"),
              TikTokSessionHelper.DESKTOP_HEADERS
            )
            return true
          }
          return false
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
          super.onPageStarted(view, url, favicon)
          SweepSessionStore.setWebViewProgress(url, loading = true)
          checkCookiesForAutoLogin(url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
          super.onPageFinished(view, url)
          SweepSessionStore.setWebViewProgress(url, loading = false)
          if (TikTokSessionHelper.isTikTokDomain(url)) {
            if (SweepSessionStore.state.value.authState == AuthState.LOGGING_IN &&
              SweepSessionStore.state.value.activeLoginMethod == LoginMethod.QR_CODE
            ) {
              webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_QR_JS, null)
            } else {
              webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_VIEWPORT_JS, null)
            }
            injectBootstrapScript()
            checkCookiesForAutoLogin(url)
            if (pendingActionAfterNav != null && !TikTokSessionHelper.isLoginUrl(url)) {
              val action = pendingActionAfterNav
              pendingActionAfterNav = null
              if (action == "scan") {
                SweepSessionStore.updateStep("Profil terbuka — memindai repost...")
                mainHandler.postDelayed({ executeStartScanJs() }, 700L)
              } else if (action == "delete") {
                val cfg = pendingDeleteSettings ?: SweepSessionStore.state.value.settings
                pendingDeleteSettings = null
                SweepSessionStore.updateStep("Memulai hapus super cepat...")
                mainHandler.postDelayed({ launchDeletePhase(cfg, "sweep") }, 600L)
              } else if (action == "final_check") {
                val cfg = pendingDeleteSettings ?: SweepSessionStore.state.value.settings
                pendingDeleteSettings = null
                SweepSessionStore.updateStep("Cek akhir di server TikTok...")
                mainHandler.postDelayed({ launchDeletePhase(cfg, "dom_final_check") }, 850L)
              }
            }
          }
        }
      }
    }
  }

  fun openLogin(method: LoginMethod) {
    SweepSessionStore.startLogin(method)
    mainHandler.post {
      if (method == LoginMethod.QR_CODE) {
        webView.setInitialScale(40)
      } else {
        webView.setInitialScale(0)
      }
      webView.loadUrl(method.url, TikTokSessionHelper.DESKTOP_HEADERS)
      startLoginCookiePolling()
    }
  }

  fun verifyLoginManually(): Boolean {
    val hasCookie = TikTokSessionHelper.hasStoredTikTokSession()
    if (hasCookie) {
      stopLoginCookiePolling()
      SweepSessionStore.onAuthenticated(
        username = SweepSessionStore.state.value.account?.username ?: "tiktok_user"
      )
      mainHandler.post {
        webView.setInitialScale(0)
        webView.loadUrl("https://www.tiktok.com/", TikTokSessionHelper.DESKTOP_HEADERS)
      }
      return true
    }
    mainHandler.post { injectBootstrapScript() }
    return false
  }

  fun openLiveTikTokHome() {
    val handle = SweepSessionStore.state.value.account?.username
    val target = if (!handle.isNullOrBlank() && handle != "tiktok_user") {
      "https://www.tiktok.com/@$handle"
    } else {
      "https://www.tiktok.com/"
    }
    SweepSessionStore.setWebViewVisible(true, "tiktok.com")
    mainHandler.post {
      val current = webView.url ?: ""
      if (!TikTokSessionHelper.isTikTokDomain(current) || TikTokSessionHelper.isLoginUrl(current)) {
        webView.loadUrl(target, TikTokSessionHelper.DESKTOP_HEADERS)
      }
    }
  }

  fun reloadPage() {
    mainHandler.post { webView.reload() }
  }

  fun closeWebViewOverlay() {
    stopLoginCookiePolling()
    SweepSessionStore.setWebViewVisible(false)
  }

  fun startScan() {
    profileRedirectCount = 0
    SweepSessionStore.setMode(EngineMode.CHECKING_LOGIN, "Memeriksa sesi TikTok...")
    SweepSessionStore.addLog(LogLevel.INFO, "Memeriksa sesi login TikTok...")

    mainHandler.post {
      if (!TikTokSessionHelper.hasStoredTikTokSession()) {
        SweepSessionStore.setMode(EngineMode.IDLE, "Sesi belum login — klik Hubungkan Akun")
        SweepSessionStore.addLog(LogLevel.WARN, "Sesi login TikTok tidak ditemukan.")
        return@post
      }

      SweepSessionStore.prepareNewScan()
      armScanWatchdog()

      val currentUrl = webView.url ?: ""
      val handle = SweepSessionStore.state.value.account?.username
      val hasRealHandle = !handle.isNullOrBlank() && handle != "tiktok_user"
      val targetProfile = if (hasRealHandle) "https://www.tiktok.com/@$handle" else "https://www.tiktok.com/"

      val alreadyOnOwnProfile = hasRealHandle &&
        currentUrl.lowercase().contains("/@${handle.lowercase()}")

      if (!alreadyOnOwnProfile) {
        pendingActionAfterNav = "scan"
        SweepSessionStore.updateStep(
          if (hasRealHandle) "Membuka profil @$handle..." else "Membuka TikTok untuk deteksi profil..."
        )
        webView.loadUrl(targetProfile, TikTokSessionHelper.DESKTOP_HEADERS)
      } else {
        SweepSessionStore.updateStep("Memindai tab Repost di @$handle...")
        webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_VIEWPORT_JS, null)
        injectBootstrapScript()
        mainHandler.postDelayed({ executeStartScanJs() }, 450L)
      }
    }
  }

  /**
   * Safety watchdog: if 28 seconds pass during scan with 0 progress & no items found,
   * automatically surfaces a helpful diagnostic message so the user is NEVER left staring at a stuck spinner.
   */
  private fun armScanWatchdog() {
    cancelScanWatchdog()
    val r = Runnable {
      val cur = SweepSessionStore.state.value
      if (cur.mode == EngineMode.SCANNING && cur.items.isEmpty()) {
        pendingActionAfterNav = null
        webView.evaluateJavascript("if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.stop(); }", null)
        SweepSessionStore.setError(
          "Scan terlalu lama tanpa hasil (kemungkinan TikTok meminta verifikasi / profil belum termuat). Ketuk 'Buka Browser' untuk cek langsung halaman TikTok lalu Scan lagi."
        )
        SweepSessionStore.addLog(
          LogLevel.WARN,
          "Watchdog timeout (28d): buka Browser TikTok untuk memeriksa apakah ada CAPTCHA atau halaman profil belum terbuka."
        )
      }
    }
    scanWatchdogRunnable = r
    mainHandler.postDelayed(r, 28_000L)
  }

  private fun cancelScanWatchdog() {
    scanWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
    scanWatchdogRunnable = null
  }

  private fun executeStartScanJs() {
    webView.evaluateJavascript(
      "if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.startScan(); }",
      null
    )
  }

  fun startDeleteAll(settings: SweepSettings, targetIds: List<String> = emptyList()) {
    cancelScanWatchdog()
    finalCheckCount = 0
    profileRedirectCount = 0
    activeTargetIds = targetIds
    SweepSessionStore.resetDryRunItems()
    SweepSessionStore.requeueFailedItems(targetIds)
    SweepSessionStore.setMode(
      EngineMode.DELETING,
      if (targetIds.isEmpty()) "Menghapus semua repost super cepat..." else "Menghapus ${targetIds.size} repost terpilih..."
    )
    SweepSessionStore.addLog(
      LogLevel.INFO,
      if (targetIds.isEmpty()) "Memulai mode Turbo API — menghapus semua repost tanpa jeda..." else "Menghapus ${targetIds.size} repost terpilih..."
    )

    mainHandler.post {
      val currentUrl = webView.url ?: ""
      if (!TikTokSessionHelper.isTikTokDomain(currentUrl) || TikTokSessionHelper.isLoginUrl(currentUrl)) {
        val handle = SweepSessionStore.state.value.account?.username
        val hasRealHandle = !handle.isNullOrBlank() && handle != "tiktok_user"
        val targetProfile = if (hasRealHandle) "https://www.tiktok.com/@$handle" else "https://www.tiktok.com/"
        pendingDeleteSettings = settings
        pendingActionAfterNav = "delete"
        SweepSessionStore.updateStep("Menghubungkan ke TikTok...")
        webView.loadUrl(targetProfile, TikTokSessionHelper.DESKTOP_HEADERS)
      } else {
        launchDeletePhase(settings, "sweep")
      }
    }
  }

  private fun launchDeletePhase(settings: SweepSettings, phase: String) {
    val cfgJson = JSONObject()
      .put("minDelaySec", 0.0)
      .put("maxDelaySec", 0.0)
      .put("cooldownEnabled", false)
      .put("cooldownEvery", 0)
      .put("cooldownSec", 0)
      .put("maxPerSession", 0)
      .put("dryRun", false)
      .toString()

    val targetsJson = JSONArray(activeTargetIds).toString()
    val escapedCfg = JSONObject.quote(cfgJson)
    val escapedPhase = JSONObject.quote(phase)
    val escapedTargets = JSONObject.quote(targetsJson)
    mainHandler.post {
      webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_VIEWPORT_JS, null)
      injectBootstrapScript()
      mainHandler.postDelayed({
        webView.evaluateJavascript(
          "if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.startDelete($escapedCfg, $escapedPhase, $escapedTargets); }",
          null
        )
      }, 150L)
    }
  }

  fun pause() {
    SweepSessionStore.setMode(EngineMode.PAUSED, "Proses dijeda")
    SweepSessionStore.addLog(LogLevel.WARN, "Proses dijeda.")
    mainHandler.post {
      webView.evaluateJavascript("if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.pause(); }", null)
    }
  }

  fun resume() {
    SweepSessionStore.setWebViewVisible(false)
    SweepSessionStore.setMode(EngineMode.DELETING, "Melanjutkan penghapusan...", safetyAlert = null)
    SweepSessionStore.addLog(LogLevel.INFO, "Melanjutkan proses hapus repost...")
    mainHandler.post {
      webView.evaluateJavascript("if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.resume(); }", null)
    }
  }

  fun stop() {
    cancelScanWatchdog()
    val wasPendingDeleteReload = pendingActionAfterNav == "final_check" || pendingActionAfterNav == "delete"
    pendingActionAfterNav = null
    pendingDeleteSettings = null
    SweepSessionStore.addLog(LogLevel.WARN, "Menghentikan proses...")
    if (wasPendingDeleteReload) {
      SweepSessionStore.finishDeletion(stoppedByUser = true, reachedEnd = false)
    }
    mainHandler.post {
      webView.evaluateJavascript("if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.stop(); }", null)
    }
  }

  fun logout(onFinished: () -> Unit = {}) {
    cancelScanWatchdog()
    stopLoginCookiePolling()
    pendingActionAfterNav = null
    pendingDeleteSettings = null
    mainHandler.post {
      webView.evaluateJavascript("if(window.__UNREEL_ENGINE__){ window.__UNREEL_ENGINE__.stop(); }", null)
      TikTokSessionHelper.clearAllSessionData(webView) {
        SweepSessionStore.completeLogout()
        onFinished()
      }
    }
  }

  fun destroy() {
    cancelScanWatchdog()
    stopLoginCookiePolling()
    mainHandler.post {
      webView.stopLoading()
      webView.removeJavascriptInterface("UnreelNative")
      webView.destroy()
    }
  }

  private fun injectBootstrapScript() {
    webView.evaluateJavascript(TikTokScripts.BOOTSTRAP_JS, null)
  }

  private fun checkCookiesForAutoLogin(url: String?) {
    val curAuth = SweepSessionStore.state.value.authState
    if (curAuth != AuthState.LOGGING_IN) return

    val hasCookie = TikTokSessionHelper.hasStoredTikTokSession()
    if (hasCookie) {
      stopLoginCookiePolling()
      SweepSessionStore.onAuthenticated(
        username = SweepSessionStore.state.value.account?.username ?: "tiktok_user"
      )
      mainHandler.post {
        webView.setInitialScale(0)
        if (TikTokSessionHelper.isLoginUrl(url)) {
          webView.loadUrl("https://www.tiktok.com/", TikTokSessionHelper.DESKTOP_HEADERS)
        } else {
          injectBootstrapScript()
        }
      }
    }
  }

  private fun startLoginCookiePolling() {
    stopLoginCookiePolling()
    val runnable = object : Runnable {
      override fun run() {
        if (SweepSessionStore.state.value.authState != AuthState.LOGGING_IN) {
          stopLoginCookiePolling()
          return
        }
        val url = webView.url
        if (TikTokSessionHelper.hasStoredTikTokSession()) {
          checkCookiesForAutoLogin(url)
          return
        }
        if (TikTokSessionHelper.isTikTokDomain(url)) {
          if (SweepSessionStore.state.value.activeLoginMethod == LoginMethod.QR_CODE) {
            webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_QR_JS, null)
          }
          injectBootstrapScript()
        }
        mainHandler.postDelayed(this, 1000L)
      }
    }
    loginPollRunnable = runnable
    mainHandler.postDelayed(runnable, 1000L)
  }

  private fun stopLoginCookiePolling() {
    loginPollRunnable?.let { mainHandler.removeCallbacks(it) }
    loginPollRunnable = null
  }

  /* ---------------- JS -> Kotlin Bridge ---------------- */

  private inner class NativeBridge {

    @JavascriptInterface
    fun onStep(text: String) {
      SweepSessionStore.updateStep(text)
    }

    @JavascriptInterface
    fun onAccountJson(jsonStr: String) {
      runCatching {
        val obj = JSONObject(jsonStr)
        val loggedIn = obj.optBoolean("isLoggedIn", false)
        val username = obj.optString("username", "")
        val nickname = obj.optString("nickname", "")
        val avatarUrl = obj.optString("avatarUrl", "").takeIf { it.isNotEmpty() }
        if (loggedIn && (username.isNotEmpty() || TikTokSessionHelper.hasStoredTikTokSession())) {
          stopLoginCookiePolling()
          SweepSessionStore.onAuthenticated(username, nickname, avatarUrl)
        }
      }
    }

    @JavascriptInterface
    fun onScanBatchJson(jsonStr: String) {
      cancelScanWatchdog()
      runCatching {
        val arr = JSONArray(jsonStr)
        val batch = buildList(arr.length()) {
          for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
              RepostRecord(
                id = o.optString("id", "rp_${System.currentTimeMillis()}_$i"),
                author = o.optString("author", ""),
                description = o.optString("description", ""),
                views = o.optString("views", ""),
                thumbnailUrl = o.optString("thumbnailUrl", ""),
                year = o.optString("year", "2026"),
                url = o.optString("url", ""),
                status = RepostStatus.QUEUED,
                scannedAtIso = o.optString("scannedAtIso", SweepLogic.currentIsoUtc())
              )
            )
          }
        }
        if (batch.isNotEmpty()) {
          SweepSessionStore.appendScannedBatch(batch)
          SweepSessionStore.addLog(
            LogLevel.SCAN,
            "Ditemukan +${batch.size} repost (total: ${SweepSessionStore.state.value.items.size})."
          )
        }
      }
    }

    @JavascriptInterface
    fun onScanComplete(total: Int, stoppedEarly: Boolean) {
      cancelScanWatchdog()
      SweepSessionStore.completeScan(stoppedEarly)
      SweepSessionStore.addLog(
        if (stoppedEarly) LogLevel.WARN else LogLevel.SUCCESS,
        if (stoppedEarly) "Scan dihentikan ($total repost)." else "Scan selesai — ditemukan $total repost."
      )
    }

    @JavascriptInterface
    fun onActiveRemoving(id: String, author: String) {
      SweepSessionStore.setActiveRemoving(id, author)
    }

    @JavascriptInterface
    fun onItemResult(id: String, author: String, statusStr: String, note: String) {
      val st = when (statusStr) {
        "deleted" -> RepostStatus.DELETED
        "dry_run" -> RepostStatus.DRY_RUN
        else -> RepostStatus.FAILED
      }
      SweepSessionStore.markItemResult(id, author, st, note)
      val lbl = author.ifEmpty { "video #$id" }
      when (st) {
        RepostStatus.DELETED -> SweepSessionStore.addLog(LogLevel.SUCCESS, "Hapus repost @$lbl.")
        RepostStatus.DRY_RUN -> SweepSessionStore.addLog(LogLevel.SUCCESS, "[Simulasi] Hapus @$lbl.")
        RepostStatus.FAILED -> SweepSessionStore.addLog(LogLevel.WARN, "Lewati @$lbl: $note")
        RepostStatus.QUEUED -> Unit
      }
    }

    @JavascriptInterface
    fun onDelayTick(delayMs: Long, cooldownActive: Boolean) {
      SweepSessionStore.updateDelayCountdown(delayMs, cooldownActive)
    }

    @JavascriptInterface
    fun onSafetyPause(type: String, message: String) {
      cancelScanWatchdog()
      val alertType = if (type == "rate_limit") SafetyAlertType.RATE_LIMIT else SafetyAlertType.CAPTCHA
      SweepSessionStore.setMode(
        EngineMode.CAPTCHA_PAUSED,
        actionText = if (alertType == SafetyAlertType.CAPTCHA) "Selesaikan verifikasi di browser" else "Dijeda: rate limit",
        safetyAlert = SafetyAlert(alertType, message)
      )
      SweepSessionStore.addLog(LogLevel.WARN, message)
      if (alertType == SafetyAlertType.CAPTCHA) {
        SweepSessionStore.setWebViewVisible(true, "Verifikasi TikTok")
      }
    }

    @JavascriptInterface
    fun onDeletePhaseDone(phase: String, deletedInPass: Int, failedInPass: Int) {
      // Prevent infinite reload loops if TikTok's server refuses to remove ghost items
      if (deletedInPass == 0 || finalCheckCount >= 3) {
        SweepSessionStore.finishDeletion(
          stoppedByUser = false,
          reachedEnd = false,
          targetIds = activeTargetIds
        )
        val msg = if (phase == "sweep") {
          "Belum ada video yang berhasil dikonfirmasi terhapus. Cek tab Akun -> Log aktivitas atau buka Browser TikTok."
        } else {
          "Masih ada sisa video yang ditolak server TikTok (kemungkinan video sudah dihapus/di-private pembuatnya)."
        }
        SweepSessionStore.setError(msg)
        SweepSessionStore.addLog(LogLevel.WARN, msg)
        return
      }

      // Reload profile cleanly once to confirm 0 reposts remain (or sweep stubborn leftovers at top of grid!)
      finalCheckCount++
      pendingDeleteSettings = SweepSessionStore.state.value.settings
      pendingActionAfterNav = "final_check"
      SweepSessionStore.updateStep("Cek akhir di server TikTok — memastikan semua bersih...")
      SweepSessionStore.addLog(
        LogLevel.INFO,
        "Sapuan selesai ($deletedInPass terhapus). Verifikasi ulang di halaman profil TikTok..."
      )

      val handle = SweepSessionStore.state.value.account?.username
      val cacheBust = System.currentTimeMillis()
      val targetProfile = if (!handle.isNullOrBlank() && handle != "tiktok_user") {
        "https://www.tiktok.com/@$handle?_ur=$cacheBust"
      } else {
        "https://www.tiktok.com/?_ur=$cacheBust"
      }

      mainHandler.post {
        mainHandler.postDelayed({
          if (SweepSessionStore.state.value.mode == EngineMode.DELETING) {
            webView.loadUrl(targetProfile, TikTokSessionHelper.DESKTOP_HEADERS)
          }
        }, 650L)
      }
    }

    @JavascriptInterface
    fun onSyncRemainingJson(jsonStr: String) {
      runCatching {
        val arr = JSONArray(jsonStr)
        val remaining = buildList(arr.length()) {
          for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
              RepostRecord(
                id = o.optString("id", ""),
                author = o.optString("author", ""),
                description = o.optString("description", ""),
                views = o.optString("views", ""),
                thumbnailUrl = o.optString("thumbnailUrl", ""),
                year = o.optString("year", "2026"),
                url = o.optString("url", ""),
                status = RepostStatus.FAILED,
                scannedAtIso = SweepLogic.currentIsoUtc(),
                errorNote = "Masih ada di server TikTok"
              )
            )
          }
        }.filter { it.id.isNotEmpty() }
        SweepSessionStore.syncServerLeftovers(remaining, activeTargetIds)
      }
    }

    @JavascriptInterface
    fun onDeleteComplete(stoppedByUser: Boolean, reachedEnd: Boolean) {
      SweepSessionStore.finishDeletion(
        stoppedByUser = stoppedByUser,
        reachedEnd = reachedEnd,
        targetIds = activeTargetIds
      )
      val st = SweepSessionStore.state.value.stats
      SweepSessionStore.addLog(
        if (stoppedByUser || !reachedEnd) LogLevel.WARN else LogLevel.SUCCESS,
        if (reachedEnd && !stoppedByUser) {
          "Terverifikasi 100% bersih di server TikTok — 0 repost tersisa!"
        } else {
          "Selesai — Terhapus: ${st.deleted}, Tersisa: ${st.remaining}, Gagal: ${st.failed}."
        }
      )
    }

    @JavascriptInterface
    fun onError(phase: String, message: String) {
      if (message.startsWith("NAVIGATING_PROFILE")) {
        profileRedirectCount++
        if (profileRedirectCount <= 2) {
          val targetHandle = message.substringAfter("NAVIGATING_PROFILE:", "").trim()
          pendingActionAfterNav = if (phase == "delete") "delete" else "scan"
          if (phase == "delete") {
            pendingDeleteSettings = SweepSessionStore.state.value.settings
          }
          if (targetHandle.isNotEmpty()) {
            mainHandler.post {
              webView.loadUrl("https://www.tiktok.com/@$targetHandle", TikTokSessionHelper.DESKTOP_HEADERS)
            }
          }
          return
        }
      }
      cancelScanWatchdog()
      SweepSessionStore.setError(message)
      SweepSessionStore.addLog(LogLevel.ERROR, "[$phase] $message")
    }

    @JavascriptInterface
    fun onLog(level: String, message: String) {
      val lvl = when (level.lowercase()) {
        "scan" -> LogLevel.SCAN
        "success" -> LogLevel.SUCCESS
        "wait" -> LogLevel.WAIT
        "warn" -> LogLevel.WARN
        "error" -> LogLevel.ERROR
        else -> LogLevel.INFO
      }
      SweepSessionStore.addLog(lvl, message)
    }
  }
}
