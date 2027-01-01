package com.repostsweep.app.webview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokSessionHelperTest {

  @Test
  fun hasTikTokSessionCookie_detectsValidAuthCookiesAndIgnoresDeleted() {
    assertTrue(TikTokSessionHelper.hasTikTokSessionCookie("tt_csrf_token=abc; sessionid=a1b2c3d4e5f6; lang=id"))
    assertTrue(TikTokSessionHelper.hasTikTokSessionCookie("sid_tt=99887766554433"))
    assertTrue(TikTokSessionHelper.hasTikTokSessionCookie("uid_tt=1234567890"))
    assertFalse(TikTokSessionHelper.hasTikTokSessionCookie("sessionid=deleted; tt_csrf_token=abc"))
    assertFalse(TikTokSessionHelper.hasTikTokSessionCookie("tt_webid=12345678; lang=en"))
    assertFalse(TikTokSessionHelper.hasTikTokSessionCookie(null))
    assertFalse(TikTokSessionHelper.hasTikTokSessionCookie(""))
  }

  @Test
  fun domainAndLoginUrlHelpers_classifyTikTokRoutesAccurately() {
    assertTrue(TikTokSessionHelper.isTikTokDomain("https://www.tiktok.com/@user"))
    assertTrue(TikTokSessionHelper.isTikTokDomain("https://tiktok.com/login/qrcode"))
    assertFalse(TikTokSessionHelper.isTikTokDomain("https://example.com"))

    assertTrue(TikTokSessionHelper.isLoginUrl("https://www.tiktok.com/login/qrcode"))
    assertTrue(TikTokSessionHelper.isLoginUrl("https://accounts.google.com/o/oauth2/auth"))
    assertFalse(TikTokSessionHelper.isLoginUrl("https://www.tiktok.com/@creator"))
  }

  @Test
  fun desktopUserAgent_andHeaders_forceDesktopQrMode() {
    assertFalse(TikTokSessionHelper.DESKTOP_CHROME_UA.contains("; wv"))
    assertTrue(TikTokSessionHelper.DESKTOP_CHROME_UA.contains("Chrome/"))
    assertTrue(TikTokSessionHelper.DESKTOP_HEADERS["Sec-CH-UA-Mobile"] == "?0")
  }
}
