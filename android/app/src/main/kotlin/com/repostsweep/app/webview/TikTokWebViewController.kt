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
 * Persistent full-viewport TikTok WebView controller.
 * IMPORTANT: Always mounted at full screen size (never 1dp!) behind the Compose UI
 * so TikTok's Desktop Reposts grid renders real cards, thumbnails, and scrolls reliably!
 */
class TikTokWebViewController(context: Context) {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var pendingScanAfterNav = false
  private var loginPollRunnable: Runnable? = null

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

      addJavascriptInterface(NativeBridge(), "RepostSweepNative")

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
            if (pendingScanAfterNav && !TikTokSessionHelper.isLoginUrl(url)) {
              pendingScanAfterNav = false
              mainHandler.postDelayed({ executeStartScanJs() }, 1600L)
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
    SweepSessionStore.setMode(EngineMode.CHECKING_LOGIN, "Checking login...")
    SweepSessionStore.addLog(LogLevel.INFO, "Memeriksa sesi login TikTok...")
    mainHandler.post {
      if (!TikTokSessionHelper.hasStoredTikTokSession()) {
        SweepSessionStore.setMode(EngineMode.IDLE, "Ready to scan")
        SweepSessionStore.addLog(LogLevel.WARN, "Sesi login TikTok tidak ditemukan. Silakan Connect ulang.")
        return@post
      }
      SweepSessionStore.prepareNewScan()
      val currentUrl = webView.url ?: ""
      val handle = SweepSessionStore.state.value.account?.username
      val targetProfile = if (!handle.isNullOrBlank() && handle != "tiktok_user") {
        "https://www.tiktok.com/@$handle"
      } else {
        "https://www.tiktok.com/"
      }

      if (!TikTokSessionHelper.isTikTokDomain(currentUrl) || TikTokSessionHelper.isLoginUrl(currentUrl)) {
        pendingScanAfterNav = true
        webView.loadUrl(targetProfile, TikTokSessionHelper.DESKTOP_HEADERS)
      } else {
        webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_VIEWPORT_JS, null)
        injectBootstrapScript()
        mainHandler.postDelayed({ executeStartScanJs() }, 500L)
      }
    }
  }

  private fun executeStartScanJs() {
    webView.evaluateJavascript(
      "if(window.__RS_ENGINE__){ window.__RS_ENGINE__.startScan(); }",
      null
    )
  }

  fun startDeleteAll(settings: SweepSettings) {
    SweepSessionStore.resetDryRunItems()
    SweepSessionStore.setMode(EngineMode.DELETING, "Reposts Left")
    SweepSessionStore.addLog(
      LogLevel.INFO,
      if (settings.dryRun) "[Simulasi] Memulai hapus repost..." else "Memulai hapus repost (jeda ${settings.minDelaySec}–${settings.maxDelaySec}d)..."
    )

    val cfgJson = JSONObject()
      .put("minDelaySec", settings.minDelaySec.toDouble())
      .put("maxDelaySec", settings.maxDelaySec.toDouble())
      .put("cooldownEnabled", settings.cooldownEnabled)
      .put("cooldownEvery", settings.cooldownEvery)
      .put("cooldownSec", settings.cooldownSec)
      .put("maxPerSession", settings.maxPerSession)
      .put("dryRun", settings.dryRun)
      .toString()

    val escaped = JSONObject.quote(cfgJson)
    mainHandler.post {
      webView.evaluateJavascript(TikTokScripts.FORCE_DESKTOP_VIEWPORT_JS, null)
      injectBootstrapScript()
      mainHandler.postDelayed({
        webView.evaluateJavascript(
          "if(window.__RS_ENGINE__){ window.__RS_ENGINE__.startDelete($escaped); }",
          null
        )
      }, 450L)
    }
  }

  fun pause() {
    SweepSessionStore.setMode(EngineMode.PAUSED, "Paused")
    SweepSessionStore.addLog(LogLevel.WARN, "Proses dijeda.")
    mainHandler.post {
      webView.evaluateJavascript("if(window.__RS_ENGINE__){ window.__RS_ENGINE__.pause(); }", null)
    }
  }

  fun resume() {
    SweepSessionStore.setWebViewVisible(false)
    SweepSessionStore.setMode(EngineMode.DELETING, "Reposts Left", safetyAlert = null)
    SweepSessionStore.addLog(LogLevel.INFO, "Melanjutkan proses hapus repost...")
    mainHandler.post {
      webView.evaluateJavascript("if(window.__RS_ENGINE__){ window.__RS_ENGINE__.resume(); }", null)
    }
  }

  fun stop() {
    pendingScanAfterNav = false
    SweepSessionStore.addLog(LogLevel.WARN, "Menghentikan proses...")
    mainHandler.post {
      webView.evaluateJavascript("if(window.__RS_ENGINE__){ window.__RS_ENGINE__.stop(); }", null)
    }
  }

  fun logout(onFinished: () -> Unit = {}) {
    stopLoginCookiePolling()
    pendingScanAfterNav = false
    mainHandler.post {
      webView.evaluateJavascript("if(window.__RS_ENGINE__){ window.__RS_ENGINE__.stop(); }", null)
      TikTokSessionHelper.clearAllSessionData(webView) {
        SweepSessionStore.completeLogout()
        onFinished()
      }
    }
  }

  fun destroy() {
    stopLoginCookiePolling()
    mainHandler.post {
      webView.stopLoading()
      webView.removeJavascriptInterface("RepostSweepNative")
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
        // Load tiktok.com so /passport/web/account/info/ captures real @username & avatar right away!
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
      val alertType = if (type == "rate_limit") SafetyAlertType.RATE_LIMIT else SafetyAlertType.CAPTCHA
      SweepSessionStore.setMode(
        EngineMode.CAPTCHA_PAUSED,
        actionText = if (alertType == SafetyAlertType.CAPTCHA) "Verification needed" else "Rate limit paused",
        safetyAlert = SafetyAlert(alertType, message)
      )
      SweepSessionStore.addLog(LogLevel.WARN, message)
      if (alertType == SafetyAlertType.CAPTCHA) {
        SweepSessionStore.setWebViewVisible(true, "tiktok.com")
      }
    }

    @JavascriptInterface
    fun onDeleteComplete(stoppedByUser: Boolean) {
      SweepSessionStore.finishDeletion(stoppedByUser)
      val st = SweepSessionStore.state.value.stats
      SweepSessionStore.addLog(
        if (stoppedByUser) LogLevel.WARN else LogLevel.SUCCESS,
        "Selesai — Terhapus: ${st.deleted}, Tersisa: ${st.remaining}, Gagal: ${st.failed}."
      )
    }

    @JavascriptInterface
    fun onError(phase: String, message: String) {
      if (message == "NAVIGATING_PROFILE") {
        pendingScanAfterNav = true
        return
      }
      SweepSessionStore.setMode(EngineMode.IDLE, "Perlu cek browser")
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
