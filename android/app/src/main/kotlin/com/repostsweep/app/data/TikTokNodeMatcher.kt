package com.repostsweep.app.data

/**
 * Pure heuristic matchers for TikTok Android AccessibilityNodeInfo text,
 * contentDescription, and viewIdResourceName across Indonesian & English locales.
 */
object TikTokNodeMatcher {

  /** All official TikTok Android package variants (Indonesia/Asia, Global, and Lite). */
  val TIKTOK_PACKAGES: List<String> = listOf(
    "com.ss.android.ugc.trill",      // TikTok Asia / Indonesia
    "com.zhiliaoapp.musically",      // TikTok Global
    "com.ss.android.ugc.trill.go",   // TikTok Lite Asia
    "com.zhiliaoapp.musically.go"    // TikTok Lite Global
  )

  private val REMOVE_REPOST_KEYWORDS = listOf(
    "remove repost",
    "undo repost",
    "unrepost",
    "hapus postingan ulang",
    "batalkan postingan ulang",
    "batal posting ulang",
    "hapus repost",
    "batal repost"
  )

  private val ADD_REPOST_ONLY_EXACT = setOf(
    "repost",
    "posting ulang",
    "posting ulang video"
  )

  private val REPOST_TAB_KEYWORDS = listOf(
    "repost",
    "reposts",
    "reposted",
    "postingan ulang",
    "diposting ulang"
  )

  private val PROFILE_TAB_EXACT = setOf(
    "profile",
    "profil",
    "me",
    "saya"
  )

  private val SHARE_KEYWORDS = listOf(
    "share",
    "bagikan",
    "forward"
  )

  private val CAPTCHA_KEYWORDS = listOf(
    "drag the slider",
    "verify to continue",
    "fit the puzzle",
    "select 2 objects",
    "select two objects",
    "seret penggeser",
    "verifikasi untuk melanjutkan",
    "cocokkan puzzle",
    "pilih 2 objek",
    "verifikasi keamanan"
  )

  private val RATE_LIMIT_KEYWORDS = listOf(
    "too fast",
    "going too fast",
    "try again later",
    "too frequently",
    "terlalu cepat",
    "coba lagi nanti",
    "terlalu sering",
    "maximum number of attempts"
  )

  private val EMPTY_REPOST_KEYWORDS = listOf(
    "no reposted videos",
    "no reposts yet",
    "haven't reposted",
    "videos you reposted will appear here",
    "belum ada video yang diposting ulang",
    "belum ada postingan ulang",
    "tidak ada postingan ulang",
    "video yang anda posting ulang akan muncul di sini"
  )

  private val LOGIN_PROMPT_KEYWORDS = listOf(
    "log in to tiktok",
    "sign up for tiktok",
    "masuk ke tiktok",
    "daftar ke tiktok",
    "use phone / email / username",
    "gunakan nomor telepon / email / nama pengguna"
  )

  private val HANDLE_REGEX = Regex("^@[A-Za-z0-9._]{2,30}$")
  private val VIEWS_REGEX = Regex("^\\d+(?:[.,]\\d+)?[KMBkmb]?$")

  fun isTikTokPackage(packageName: String?): Boolean =
    packageName != null && packageName in TIKTOK_PACKAGES

  fun normalize(raw: CharSequence?): String =
    (raw?.toString() ?: "")
      .replace(Regex("\\s+"), " ")
      .trim()
      .lowercase()

  fun isExplicitRemoveRepost(text: CharSequence?, contentDesc: CharSequence?): Boolean {
    val combined = "${normalize(text)} ${normalize(contentDesc)}".trim()
    if (combined.isEmpty()) return false
    return REMOVE_REPOST_KEYWORDS.any { combined.contains(it) }
  }

  /**
   * Returns true ONLY if the node unambiguously says "Repost" / "Posting ulang" (add state),
   * never matching "Remove repost" / "Hapus postingan ulang".
   */
  fun isAddRepostOnly(text: CharSequence?, contentDesc: CharSequence?): Boolean {
    if (isExplicitRemoveRepost(text, contentDesc)) return false
    val t = normalize(text)
    val d = normalize(contentDesc)
    return t in ADD_REPOST_ONLY_EXACT || d in ADD_REPOST_ONLY_EXACT
  }

  fun isRepostTab(text: CharSequence?, contentDesc: CharSequence?): Boolean {
    val t = normalize(text)
    val d = normalize(contentDesc)
    // Avoid matching the long empty-state description paragraph
    if (t.length > 35 || d.length > 45) return false
    return REPOST_TAB_KEYWORDS.any { kw -> t == kw || d == kw || d.contains(kw) }
  }

  fun isProfileNavTab(text: CharSequence?, contentDesc: CharSequence?): Boolean {
    val t = normalize(text)
    val d = normalize(contentDesc)
    return t in PROFILE_TAB_EXACT || d in PROFILE_TAB_EXACT
  }

  fun isShareButton(text: CharSequence?, contentDesc: CharSequence?, viewId: String?): Boolean {
    val t = normalize(text)
    val d = normalize(contentDesc)
    val id = (viewId ?: "").lowercase()

    if (d.isNotEmpty() && SHARE_KEYWORDS.any { d.contains(it) }) {
      // Exclude unrelated share copy like "Share profile" when checking video action bar
      if (!d.contains("profile") && !d.contains("profil")) return true
    }
    if (t in SHARE_KEYWORDS) return true
    if (id.contains("share_btn") || id.contains("share_icon") || id.endsWith(":id/share")) return true
    return false
  }

  fun isCaptchaText(text: CharSequence?): Boolean {
    val norm = normalize(text)
    if (norm.isEmpty()) return false
    return CAPTCHA_KEYWORDS.any { norm.contains(it) }
  }

  fun isRateLimitText(text: CharSequence?): Boolean {
    val norm = normalize(text)
    if (norm.isEmpty()) return false
    return RATE_LIMIT_KEYWORDS.any { norm.contains(it) }
  }

  fun isEmptyRepostText(text: CharSequence?): Boolean {
    val norm = normalize(text)
    if (norm.isEmpty()) return false
    return EMPTY_REPOST_KEYWORDS.any { norm.contains(it) }
  }

  fun isLoginPromptText(text: CharSequence?): Boolean {
    val norm = normalize(text)
    if (norm.isEmpty()) return false
    return LOGIN_PROMPT_KEYWORDS.any { norm.contains(it) }
  }

  fun looksLikeViewsCount(text: CharSequence?): Boolean {
    val trimmed = text?.toString()?.trim() ?: return false
    return VIEWS_REGEX.matches(trimmed)
  }

  fun extractAccountHandle(candidates: List<String>): String? {
    for (raw in candidates) {
      val trimmed = raw.trim()
      if (HANDLE_REGEX.matches(trimmed)) {
        return trimmed
      }
    }
    return null
  }
}
