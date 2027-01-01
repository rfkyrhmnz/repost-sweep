package com.repostsweep.app.webview

import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView

/**
 * Pure & Android helpers for managing TikTok WebView session cookies,
 * Desktop Chrome UA + Client Hints (forces TikTok's official QR Code view),
 * and full logout cleanup.
 */
object TikTokSessionHelper {

  /**
   * Standard Desktop Chrome UA (without Android '; wv' token) so TikTok renders
   * the official Desktop QR Code Login screen and supports OAuth login cleanly.
   */
  const val DESKTOP_CHROME_UA: String =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

  /**
   * Explicit Desktop Client Hints headers so TikTok does not downgrade
   * /login/qrcode to mobile phone/email login on narrow phone screens.
   */
  val DESKTOP_HEADERS: Map<String, String> = mapOf(
    "Sec-CH-UA" to "\"Google Chrome\";v=\"131\", \"Chromium\";v=\"131\", \"Not_A Brand\";v=\"24\"",
    "Sec-CH-UA-Mobile" to "?0",
    "Sec-CH-UA-Platform" to "\"Windows\""
  )

  private val AUTH_COOKIE_KEYS = setOf(
    "sessionid",
    "sessionid_ss",
    "sid_tt",
    "uid_tt",
    "uid_tt_ss"
  )

  /**
   * Checks whether a raw Cookie header string contains an active TikTok session cookie.
   */
  fun hasTikTokSessionCookie(cookieHeader: String?): Boolean {
    if (cookieHeader.isNullOrBlank()) return false
    return cookieHeader.split(';').any { part ->
      val idx = part.indexOf('=')
      if (idx <= 0) return@any false
      val name = part.substring(0, idx).trim().lowercase()
      val value = part.substring(idx + 1).trim()
      name in AUTH_COOKIE_KEYS && value.length >= 6 && value != "deleted"
    }
  }

  /**
   * Checks if a given URL belongs to TikTok.
   */
  fun isTikTokDomain(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return lower.startsWith("https://www.tiktok.com") ||
      lower.startsWith("https://tiktok.com") ||
      lower.startsWith("https://m.tiktok.com")
  }

  /**
   * Checks if a URL is still on TikTok's login flow pages.
   */
  fun isLoginUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return lower.contains("tiktok.com/login") ||
      lower.contains("tiktok.com/signup") ||
      lower.contains("accounts.google.com") ||
      lower.contains("facebook.com/login") ||
      lower.contains("appleid.apple.com")
  }

  /**
   * Checks active CookieManager storage for TikTok authentication cookies.
   */
  fun hasStoredTikTokSession(): Boolean {
    val cm = CookieManager.getInstance()
    val mainCookies = cm.getCookie("https://www.tiktok.com")
    val rootCookies = cm.getCookie("https://tiktok.com")
    return hasTikTokSessionCookie(mainCookies) || hasTikTokSessionCookie(rootCookies)
  }

  /**
   * Completely wipes all TikTok cookies, WebStorage, form data, cache, and history on Log Out.
   */
  fun clearAllSessionData(webView: WebView?, onComplete: () -> Unit = {}) {
    val cm = CookieManager.getInstance()
    cm.removeAllCookies {
      cm.flush()
      try {
        WebStorage.getInstance().deleteAllData()
      } catch (_: Exception) {
      }
      webView?.apply {
        stopLoading()
        clearCache(true)
        clearHistory()
        clearFormData()
        loadUrl("about:blank")
      }
      onComplete()
    }
  }
}
