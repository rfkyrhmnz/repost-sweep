package com.repostsweep.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokNodeMatcherTest {

  @Test
  fun recognizesAllOfficialTikTokPackages() {
    assertTrue(TikTokNodeMatcher.isTikTokPackage("com.ss.android.ugc.trill"))
    assertTrue(TikTokNodeMatcher.isTikTokPackage("com.zhiliaoapp.musically"))
    assertTrue(TikTokNodeMatcher.isTikTokPackage("com.ss.android.ugc.trill.go"))
    assertFalse(TikTokNodeMatcher.isTikTokPackage("com.instagram.android"))
    assertFalse(TikTokNodeMatcher.isTikTokPackage(null))
  }

  @Test
  fun distinguishesRemoveRepostFromAddRepostInEnglishAndIndonesian() {
    assertTrue(TikTokNodeMatcher.isExplicitRemoveRepost("Remove repost", null))
    assertTrue(TikTokNodeMatcher.isExplicitRemoveRepost("Hapus postingan ulang", null))
    assertTrue(TikTokNodeMatcher.isExplicitRemoveRepost(null, "Batalkan postingan ulang"))
    assertFalse(TikTokNodeMatcher.isExplicitRemoveRepost("Repost", null))
    assertFalse(TikTokNodeMatcher.isExplicitRemoveRepost("Posting ulang", null))

    assertTrue(TikTokNodeMatcher.isAddRepostOnly("Repost", null))
    assertTrue(TikTokNodeMatcher.isAddRepostOnly("Posting ulang", null))
    assertFalse(TikTokNodeMatcher.isAddRepostOnly("Remove repost", null))
    assertFalse(TikTokNodeMatcher.isAddRepostOnly("Hapus postingan ulang", null))
  }

  @Test
  fun matchesProfileRepostTabAndShareButtons() {
    assertTrue(TikTokNodeMatcher.isRepostTab("Reposts", null))
    assertTrue(TikTokNodeMatcher.isRepostTab("Postingan ulang", null))
    assertFalse(TikTokNodeMatcher.isRepostTab("Video yang Anda posting ulang akan muncul di sini", null))

    assertTrue(TikTokNodeMatcher.isProfileNavTab("Profil", null))
    assertTrue(TikTokNodeMatcher.isProfileNavTab(null, "Profile"))

    assertTrue(TikTokNodeMatcher.isShareButton(null, "Share video", null))
    assertTrue(TikTokNodeMatcher.isShareButton(null, "Bagikan", null))
    assertFalse(TikTokNodeMatcher.isShareButton(null, "Share profile", null))
  }

  @Test
  fun detectsCaptchaRateLimitAndAccountHandles() {
    assertTrue(TikTokNodeMatcher.isCaptchaText("Drag the slider to fit the puzzle"))
    assertTrue(TikTokNodeMatcher.isCaptchaText("Seret penggeser untuk verifikasi"))
    assertTrue(TikTokNodeMatcher.isRateLimitText("Anda melakukan ini terlalu cepat"))
    assertTrue(TikTokNodeMatcher.isEmptyRepostText("Belum ada video yang diposting ulang"))

    assertEquals(
      "@riefk_dev",
      TikTokNodeMatcher.extractAccountHandle(listOf("Riefk", "@riefk_dev", "120 Pengikut"))
    )
    assertNull(TikTokNodeMatcher.extractAccountHandle(listOf("No handle here", "12.5K")))
    assertTrue(TikTokNodeMatcher.looksLikeViewsCount("12.5K"))
    assertTrue(TikTokNodeMatcher.looksLikeViewsCount("3,2M"))
    assertFalse(TikTokNodeMatcher.looksLikeViewsCount("Repost video"))
  }
}
