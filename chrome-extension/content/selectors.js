/**
 * Resilient multi-strategy DOM selector engine for TikTok Web (English & Indonesian).
 * Runs in Chrome extension isolated content-script world (and exports to globalThis for tests).
 */
(function initRepostSweepSelectors(globalScope) {
  'use strict';

  const REMOVE_REPOST_KEYWORDS = [
    'remove repost',
    'undo repost',
    'unrepost',
    'hapus postingan ulang',
    'batalkan postingan ulang',
    'batal posting ulang',
    'hapus repost'
  ];

  const ADD_REPOST_ONLY_KEYWORDS = [
    'repost',
    'posting ulang'
  ];

  const REPOST_TAB_KEYWORDS = [
    'reposts',
    'repost',
    'postingan ulang',
    'diposting ulang'
  ];

  const EMPTY_REPOST_KEYWORDS = [
    'no reposted videos',
    'no reposts yet',
    "haven't reposted",
    'videos you reposted will appear here',
    'belum ada video yang diposting ulang',
    'belum ada postingan ulang',
    'tidak ada video yang diposting ulang',
    'video yang anda posting ulang akan muncul di sini'
  ];

  const RATE_LIMIT_KEYWORDS = [
    'too fast',
    'going too fast',
    'try again later',
    'too frequently',
    'terlalu cepat',
    'coba lagi nanti',
    'terlalu sering',
    'maximum number of attempts'
  ];

  const REMOVAL_SUCCESS_KEYWORDS = [
    'repost removed',
    'removed from reposts',
    'removed repost',
    'postingan ulang dihapus',
    'dihapus dari postingan ulang',
    'berhasil dihapus'
  ];

  const CAPTCHA_KEYWORDS = [
    'drag the slider',
    'verify to continue',
    'fit the puzzle',
    'select 2 objects',
    'seret penggeser',
    'verifikasi untuk melanjutkan',
    'cocokkan puzzle'
  ];

  function normalizeText(value) {
    return String(value || '')
      .replace(/\s+/g, ' ')
      .trim()
      .toLowerCase();
  }

  function isElementVisible(el) {
    if (!el || typeof el.getBoundingClientRect !== 'function') return false;
    if (el.offsetParent === null) {
      const style = typeof getComputedStyle === 'function' ? getComputedStyle(el) : null;
      if (style && (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0')) {
        return false;
      }
      // Fixed elements have offsetParent === null even when visible
      if (!style || style.position !== 'fixed') {
        const rect = el.getBoundingClientRect();
        if (rect.width === 0 && rect.height === 0) return false;
      }
    }
    const rect = el.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  }

  function parseVideoUrl(rawUrl) {
    if (!rawUrl || typeof rawUrl !== 'string') return null;
    let pathname = rawUrl.trim();
    if (/^https?:\/\//i.test(pathname)) {
      try {
        pathname = new URL(pathname).pathname;
      } catch {
        pathname = pathname.replace(/^https?:\/\/[^/]+/i, '').split(/[?#]/)[0];
      }
    } else if (pathname.includes('?') || pathname.includes('#')) {
      pathname = pathname.split(/[?#]/)[0];
    }

    const match = pathname.match(/\/@([^/?#]+)\/(video|photo)\/(\d+)/i);
    if (!match) return null;
    const author = match[1];
    const type = match[2].toLowerCase();
    const videoId = match[3];
    return {
      videoId,
      author,
      type,
      canonicalUrl: `https://www.tiktok.com/@${author}/${type}/${videoId}`
    };
  }

  /**
   * Attempts to extract logged-in user info from TikTok's SSR hydration JSON.
   */
  function readHydrationUser(doc) {
    try {
      const script = doc.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__');
      if (!script || !script.textContent) return null;
      const data = JSON.parse(script.textContent);
      const defaultScope = data?.__DEFAULT_SCOPE__;
      const appContext = defaultScope?.['webapp.app-context'];
      const user = appContext?.user;
      if (user && (user.uid || user.uniqueId)) {
        return {
          uid: user.uid || null,
          username: user.uniqueId || null,
          nickname: user.nickName || user.nickname || null,
          avatarUrl: Array.isArray(user.avatarUri) ? user.avatarUri[0] : (user.avatarThumb || null)
        };
      }
    } catch {
      // Ignore malformed or missing hydration JSON
    }
    return null;
  }

  /**
   * Finds the user's own profile navigation element on TikTok Web.
   */
  function findProfileNavLink(doc) {
    const directSelectors = [
      'a[data-e2e="nav-profile"]',
      '[data-e2e="nav-profile"] a',
      '[data-e2e="nav-profile"]',
      'a[data-e2e="profile-icon"]',
      '[data-e2e="profile-icon"] a',
      '[data-e2e="profile-icon"]'
    ];
    for (const sel of directSelectors) {
      const el = doc.querySelector(sel);
      if (el) return el;
    }

    // Fallback: look for sidebar / header anchor labeled Profile / Profil
    const candidates = doc.querySelectorAll('nav a, aside a, header a, [data-e2e*="nav"] a');
    for (const anchor of candidates) {
      const text = normalizeText(anchor.textContent || anchor.getAttribute('aria-label'));
      if (text === 'profile' || text === 'profil') {
        return anchor;
      }
    }
    return null;
  }

  /**
   * Inspects the page to determine login state, profile handle, and current tab context.
   */
  function detectAccountState(doc = document, loc = window.location) {
    const hostname = (loc?.hostname || '').toLowerCase();
    const isTikTok = hostname === 'tiktok.com' || hostname.endsWith('.tiktok.com');
    const currentPath = loc?.pathname || '/';

    const hydrationUser = readHydrationUser(doc);
    const loginBtn = doc.querySelector(
      '[data-e2e="top-login-button"], [data-e2e="nav-login-button"], button[data-e2e*="login-button"]'
    );
    const hasVisibleLoginBtn = Boolean(loginBtn && isElementVisible(loginBtn));

    const profileNav = findProfileNavLink(doc);
    let navUsername = null;
    let navAvatar = null;

    if (profileNav) {
      const href = profileNav.getAttribute('href') || profileNav.querySelector('a')?.getAttribute('href') || '';
      const m = href.match(/^\/@([^/?#]+)/);
      if (m) navUsername = m[1];
      const img = profileNav.querySelector('img');
      if (img?.src) navAvatar = img.src;
    }

    // Check if currently on a profile page: /@handle
    const profilePathMatch = currentPath.match(/^\/@([^/?#]+)\/?$/);
    const pathUsername = profilePathMatch ? profilePathMatch[1] : null;
    const isOnProfile = Boolean(pathUsername);

    const hasEditProfileBtn = Boolean(
      doc.querySelector('[data-e2e="edit-profile-entrance"], button[data-e2e*="edit-profile"]')
    );

    let username = navUsername || hydrationUser?.username || null;
    if (!username && isOnProfile && hasEditProfileBtn) {
      username = pathUsername;
    }

    const isLoggedIn = Boolean(
      !hasVisibleLoginBtn && (username || hydrationUser?.uid || profileNav || hasEditProfileBtn)
    );

    const isOnOwnProfile = Boolean(
      isOnProfile &&
        (hasEditProfileBtn ||
          (username && pathUsername && username.toLowerCase() === pathUsername.toLowerCase()))
    );

    const repostTab = findRepostTab(doc);
    const isOnRepostTab = Boolean(repostTab && isRepostTabActive(doc, repostTab));
    const emptyRepostState = isOnRepostTab ? isEmptyRepostList(doc) : false;

    let nickname = hydrationUser?.nickname || null;
    let avatarUrl = navAvatar || hydrationUser?.avatarUrl || null;
    if (isOnOwnProfile) {
      if (!nickname) {
        const sub = doc.querySelector('[data-e2e="user-subtitle"]');
        if (sub?.textContent) nickname = sub.textContent.trim();
      }
      if (!avatarUrl) {
        const avatarImg = doc.querySelector('[data-e2e="user-avatar"] img');
        if (avatarImg?.src) avatarUrl = avatarImg.src;
      }
    }

    return {
      isTikTok,
      isLoggedIn,
      username,
      nickname,
      avatarUrl,
      currentPath,
      isOnProfile,
      isOnOwnProfile,
      repostTabAvailable: Boolean(repostTab),
      isOnRepostTab,
      emptyRepostState
    };
  }

  /**
   * Finds the Reposts tab element on a user's profile page.
   */
  function findRepostTab(doc = document) {
    const directSelectors = [
      '[data-e2e="repost-tab"]',
      '[data-e2e="repost-tab-icon"]',
      'p[data-e2e="repost-tab"]',
      'div[data-e2e="repost-tab"]'
    ];
    for (const sel of directSelectors) {
      const el = doc.querySelector(sel);
      if (el) return el;
    }

    // Fallback: profile feed tab bar items matching Repost / Postingan ulang text
    const tabCandidates = doc.querySelectorAll(
      '[role="tab"], [data-e2e="user-post-item-list"] ~ *, [class*="FeedTab"] p, [class*="FeedTab"] div, [class*="TabItem"]'
    );
    for (const el of tabCandidates) {
      const text = normalizeText(el.textContent || el.getAttribute('aria-label'));
      if (REPOST_TAB_KEYWORDS.includes(text)) {
        return el;
      }
    }
    return null;
  }

  /**
   * Checks whether the Reposts tab is currently active.
   */
  function isRepostTabActive(doc = document, tabEl = null) {
    if (doc.querySelector('[data-e2e="user-repost-item-list"]')) {
      return true;
    }
    const target = tabEl || findRepostTab(doc);
    if (!target) return false;

    if (target.getAttribute('aria-selected') === 'true') return true;
    if (target.getAttribute('data-active') === 'true') return true;

    const parentTab = target.closest?.('[role="tab"]');
    if (parentTab && parentTab.getAttribute('aria-selected') === 'true') return true;

    return false;
  }

  /**
   * Detects TikTok's empty Reposts tab message.
   */
  function isEmptyRepostList(doc = document) {
    const cards = extractRepostCards(doc);
    if (cards.length > 0) return false;

    const mainArea =
      doc.querySelector('[data-e2e="user-repost-item-list"]') ||
      doc.querySelector('main') ||
      doc.body;
    const text = normalizeText(mainArea?.textContent);
    return EMPTY_REPOST_KEYWORDS.some((kw) => text.includes(kw));
  }

  /**
   * Extracts all currently rendered repost video cards from the Reposts grid.
   */
  function extractRepostCards(doc = document) {
    let nodes = Array.from(
      doc.querySelectorAll('[data-e2e="user-repost-item-list"] [data-e2e="user-repost-item"]')
    );
    if (nodes.length === 0) {
      nodes = Array.from(doc.querySelectorAll('[data-e2e="user-repost-item"]'));
    }

    // Structural fallback if data-e2e="user-repost-item" changes name
    if (nodes.length === 0) {
      const listContainer = doc.querySelector('[data-e2e="user-repost-item-list"]');
      if (listContainer) {
        const anchors = Array.from(listContainer.querySelectorAll('a[href*="/video/"], a[href*="/photo/"]'));
        const seenParents = new Set();
        for (const a of anchors) {
          const card = a.closest('div') || a;
          if (!seenParents.has(card)) {
            seenParents.add(card);
            nodes.push(card);
          }
        }
      }
    }

    const results = [];
    const seenIds = new Set();

    for (const card of nodes) {
      const anchor =
        card.matches?.('a[href*="/video/"], a[href*="/photo/"]')
          ? card
          : card.querySelector('a[href*="/video/"], a[href*="/photo/"]') || card.querySelector('a[href]');

      const rawHref = anchor?.getAttribute('href') || '';
      const parsed = parseVideoUrl(rawHref);
      const url = parsed?.canonicalUrl || (rawHref.startsWith('/') ? `https://www.tiktok.com${rawHref}` : rawHref);
      const videoId = parsed?.videoId || '';
      const dedupeKey = videoId || url;
      if (!dedupeKey || seenIds.has(dedupeKey)) continue;
      seenIds.add(dedupeKey);

      const img = card.querySelector('img');
      const descEl =
        card.querySelector('[data-e2e="user-repost-item-desc"]') ||
        card.querySelector('[data-e2e="user-post-item-desc"]');
      const viewsEl =
        card.querySelector('[data-e2e="video-views"]') ||
        card.querySelector('strong');

      const description = (
        descEl?.textContent ||
        anchor?.getAttribute('title') ||
        img?.getAttribute('alt') ||
        ''
      )
        .replace(/\s+/g, ' ')
        .trim();

      results.push({
        element: card,
        anchor: anchor || card,
        videoId,
        author: parsed?.author || '',
        type: parsed?.type || 'video',
        url,
        description,
        views: viewsEl?.textContent?.trim() || '',
        thumbnail: img?.getAttribute('src') || ''
      });
    }

    return results;
  }

  /**
   * Checks whether the TikTok video viewer / cinema modal is open.
   */
  function isVideoModalOpen(doc = document, loc = window.location) {
    if (
      doc.querySelector('[data-e2e="browse-close"]') ||
      doc.querySelector('[data-e2e="browse-video"]') ||
      doc.querySelector('[data-e2e="browse-video-desc"]')
    ) {
      return true;
    }
    return Boolean(parseVideoUrl(loc?.pathname || ''));
  }

  /**
   * Checks if a candidate element explicitly represents removing an existing repost.
   */
  function isExplicitRemoveRepostElement(el) {
    if (!el) return false;
    const text = normalizeText(
      `${el.textContent || ''} ${el.getAttribute('aria-label') || ''} ${el.getAttribute('title') || ''}`
    );
    return REMOVE_REPOST_KEYWORDS.some((kw) => text.includes(kw));
  }

  /**
   * Checks if a candidate element appears to be the "Add Repost" state (NOT remove).
   */
  function isAddRepostOnlyElement(el) {
    if (!el) return false;
    if (isExplicitRemoveRepostElement(el)) return false;
    const text = normalizeText(el.textContent || el.getAttribute('aria-label') || '');
    return ADD_REPOST_ONLY_KEYWORDS.includes(text);
  }

  /**
   * Looks for a direct, immediately visible "Remove repost" button on the current video view.
   */
  function findDirectRemoveRepostButton(doc = document) {
    // 1. Check dedicated repost e2e hooks first
    const directE2e = doc.querySelectorAll(
      '[data-e2e="video-share-repost"], [data-e2e="share-repost"], [data-e2e="repost-btn"], [data-e2e="browse-repost"]'
    );
    for (const el of directE2e) {
      if (!isElementVisible(el)) continue;
      if (isExplicitRemoveRepostElement(el)) {
        return { element: el, confidence: 'explicit' };
      }
      // Check aria-pressed / yellow reposted active indicator on icon button
      const pressed = el.getAttribute('aria-pressed') === 'true' || el.getAttribute('data-reposted') === 'true';
      if (pressed) {
        return { element: el, confidence: 'active-state' };
      }
    }

    // 2. Scan visible buttons & menu items for explicit "Remove repost" / "Hapus postingan ulang" text
    const candidates = doc.querySelectorAll('button, [role="button"], [role="menuitem"], a[role="menuitem"]');
    for (const el of candidates) {
      if (!isElementVisible(el)) continue;
      if (isExplicitRemoveRepostElement(el)) {
        return { element: el, confidence: 'explicit' };
      }
    }

    return null;
  }

  /**
   * Finds the Share button inside the opened video modal or video detail view.
   */
  function findShareButton(doc = document) {
    const selectors = [
      '[data-e2e="browse-share"]',
      '[data-e2e="share-btn"]',
      '[data-e2e="share-icon"]',
      '[data-e2e="video-share-icon"]',
      'button[aria-label*="Share" i]',
      'button[aria-label*="Bagikan" i]'
    ];
    for (const sel of selectors) {
      const candidates = doc.querySelectorAll(sel);
      for (const el of candidates) {
        if (isElementVisible(el)) {
          return el.closest?.('button') || el;
        }
      }
    }
    return null;
  }

  /**
   * Finds the "Remove repost" option inside an opened Share flyout / popover menu.
   */
  function findRemoveRepostInShareMenu(doc = document, allowFallbackRepostToggle = false) {
    // Pass 1: Explicit remove repost text anywhere visible in popovers/menus
    const menuItems = doc.querySelectorAll(
      '[role="menu"] [role="menuitem"], [role="menuitem"], [data-e2e="video-share-repost"], [data-e2e="share-repost"], [class*="Share"] button, [class*="Share"] a, [class*="Share"] [role="button"], [class*="Popover"] button, [class*="Popover"] a'
    );

    for (const el of menuItems) {
      if (!isElementVisible(el)) continue;
      if (isExplicitRemoveRepostElement(el)) {
        return { element: el, confidence: 'explicit' };
      }
    }

    // Pass 2: Fallback to dedicated repost menu item ONLY if it doesn't explicitly say add-only
    // or caller explicitly allows toggle when on confirmed Reposts tab video
    if (allowFallbackRepostToggle) {
      for (const sel of ['[data-e2e="video-share-repost"]', '[data-e2e="share-repost"]']) {
        const el = doc.querySelector(sel);
        if (el && isElementVisible(el)) {
          return {
            element: el,
            confidence: isAddRepostOnlyElement(el) ? 'ambiguous-toggle' : 'e2e-toggle'
          };
        }
      }
    }

    return null;
  }

  function findNextVideoButton(doc = document) {
    const selectors = [
      '[data-e2e="arrow-right"]',
      'button[aria-label*="next video" i]',
      'button[aria-label*="video berikutnya" i]'
    ];
    for (const sel of selectors) {
      const el = doc.querySelector(sel);
      if (el && isElementVisible(el) && !el.disabled) return el;
    }
    return null;
  }

  function findCloseModalButton(doc = document) {
    const selectors = [
      '[data-e2e="browse-close"]',
      'button[aria-label="Close"]',
      'button[aria-label="Tutup"]'
    ];
    for (const sel of selectors) {
      const el = doc.querySelector(sel);
      if (el && isElementVisible(el)) return el;
    }
    return null;
  }

  /**
   * Detects TikTok CAPTCHA / verification modals or rate-limit toasts.
   * NEVER bypasses them — only signals the automation to pause safely.
   */
  function detectCaptchaOrRateLimit(doc = document) {
    // Check known CAPTCHA containers
    const captchaSelectors = [
      '#captcha-verify-image',
      '#captcha_container',
      '.captcha_verify_container',
      '[id*="captcha-verify"]',
      '[class*="captcha_verify"]',
      '[class*="secsdk-captcha"]'
    ];
    for (const sel of captchaSelectors) {
      const el = doc.querySelector(sel);
      if (el && isElementVisible(el)) {
        return {
          detected: true,
          type: 'captcha',
          message: 'Verifikasi keamanan (CAPTCHA) TikTok muncul. Selesaikan manual di tab TikTok lalu klik Lanjutkan.'
        };
      }
    }

    // Check visible modals/dialogs for CAPTCHA copy
    const dialogs = doc.querySelectorAll('[role="dialog"], [class*="TuxModal"], [class*="Verify"]');
    for (const dlg of dialogs) {
      if (!isElementVisible(dlg)) continue;
      const text = normalizeText(dlg.textContent);
      if (CAPTCHA_KEYWORDS.some((kw) => text.includes(kw))) {
        return {
          detected: true,
          type: 'captcha',
          message: 'TikTok meminta verifikasi manual. Selesaikan dulu di halaman TikTok lalu klik Lanjutkan.'
        };
      }
    }

    // Check toasts/alerts for rate-limiting
    const alerts = doc.querySelectorAll('[role="alert"], [class*="Toast"], [class*="toast"], [data-e2e*="toast"]');
    for (const alert of alerts) {
      if (!isElementVisible(alert)) continue;
      const text = normalizeText(alert.textContent);
      if (RATE_LIMIT_KEYWORDS.some((kw) => text.includes(kw))) {
        return {
          detected: true,
          type: 'rate_limit',
          message: 'TikTok mendeteksi aktivitas terlalu cepat (rate limit). Dijeda otomatis—tunggu sebentar atau naikkan jeda delay.'
        };
      }
    }

    return { detected: false, type: null, message: null };
  }

  /**
   * Detects TikTok confirmation toast after removing a repost.
   */
  function detectRemovalToast(doc = document) {
    const alerts = doc.querySelectorAll('[role="alert"], [class*="Toast"], [class*="toast"], [data-e2e*="toast"]');
    for (const alert of alerts) {
      if (!isElementVisible(alert)) continue;
      const text = normalizeText(alert.textContent);
      if (REMOVAL_SUCCESS_KEYWORDS.some((kw) => text.includes(kw))) {
        return true;
      }
    }
    return false;
  }

  const api = {
    normalizeText,
    isElementVisible,
    parseVideoUrl,
    readHydrationUser,
    findProfileNavLink,
    detectAccountState,
    findRepostTab,
    isRepostTabActive,
    isEmptyRepostList,
    extractRepostCards,
    isVideoModalOpen,
    isExplicitRemoveRepostElement,
    isAddRepostOnlyElement,
    findDirectRemoveRepostButton,
    findShareButton,
    findRemoveRepostInShareMenu,
    findNextVideoButton,
    findCloseModalButton,
    detectCaptchaOrRateLimit,
    detectRemovalToast
  };

  globalScope.RepostSweepSelectors = api;
})(typeof globalThis !== 'undefined' ? globalThis : window);
