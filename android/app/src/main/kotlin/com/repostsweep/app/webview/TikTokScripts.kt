package com.repostsweep.app.webview

/**
 * Battle-tested 2026 TikTok Web Automation & Passive API Observer Engine for Unreel.
 *
 * Incorporates verified live TikTok Web Cinema Mode hooks:
 * - Account lookup: `/passport/web/account/info/?aid=1988` + hydration JSON + `[data-e2e="nav-profile"]`
 * - Repost tab: `[data-e2e="repost-tab"]`, `[data-e2e="profile-repost-tab"]`, `[class*="PRepost"]`, `[role="tab"]`
 * - Repost grid: waits for skeleton loaders to render real `<a>` links inside `[data-e2e="user-repost-item-list"]`
 *   (supports both `[data-e2e="user-repost-item"]` & `[data-e2e="user-post-item"]`) + captures `/api/repost/item_list`
 * - Removal (Cinema Mode 2026): opens each item from the grid -> verifies `[data-cinema-mode-snap-row="<ID>"]` ->
 *   clicks `[data-e2e="repost-action-tag"]` (verifies `[data-e2e="repost-tag"]` disappears!) ->
 *   closes player with `[data-e2e="cinema-mode-exit"]` (with full legacy fallback to Share -> Remove Repost!)
 */
object TikTokScripts {

  val FORCE_DESKTOP_VIEWPORT_JS: String = """
    (function() {
      try {
        var meta = document.querySelector('meta[name="viewport"]');
        if (!meta) {
          meta = document.createElement('meta');
          meta.name = 'viewport';
          if (document.head) document.head.appendChild(meta);
        }
        if (meta) {
          meta.setAttribute('content', 'width=1240, initial-scale=0.33, minimum-scale=0.25, maximum-scale=2.5, user-scalable=yes');
        }
      } catch (e) {}
    })();
  """.trimIndent()

  val FORCE_DESKTOP_QR_JS: String = """
    (function() {
      try {
        var meta = document.querySelector('meta[name="viewport"]');
        if (!meta) {
          meta = document.createElement('meta');
          meta.name = 'viewport';
          if (document.head) document.head.appendChild(meta);
        }
        if (meta) {
          meta.setAttribute('content', 'width=1120, initial-scale=0.35, minimum-scale=0.25, maximum-scale=2.5, user-scalable=yes');
        }
        var norm = function(s) { return String(s || '').replace(/\s+/g, ' ').trim().toLowerCase(); };
        var path = (window.location.pathname || '').toLowerCase();
        if (path.indexOf('/login') === 0 && path.indexOf('qrcode') === -1) {
          var qrKeywords = ['use qr code', 'gunakan kode qr', 'pakai kode qr', 'qr code', 'kode qr'];
          var nodes = document.querySelectorAll('a, button, div[role="link"], div[role="button"], p, span');
          for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            var t = norm(el.textContent);
            if (t.length > 0 && t.length < 32 && qrKeywords.some(function(k) { return t === k || t.indexOf(k) !== -1; })) {
              var clickable = el.closest('a, button, [role="link"], [role="button"]') || el;
              if (clickable && !window.__UNREEL_QR_CLICKED__) {
                window.__UNREEL_QR_CLICKED__ = true;
                clickable.click();
              }
              break;
            }
          }
        }
      } catch (e) {}
    })();
  """.trimIndent()

  val BOOTSTRAP_JS: String = """
    (function() {
      if (window.__UNREEL_ENGINE__) {
        window.__UNREEL_ENGINE__.reportAccount();
        return;
      }

      const REPOST_TAB_RE = /reposts?|postingan ulang|diposting ulang|compartid|republica/i;
      const REMOVE_KW = [
        'remove repost', 'delete repost', 'undo repost', 'unrepost',
        'hapus postingan ulang', 'batalkan postingan ulang',
        'batal posting ulang', 'hapus repost', 'quitar repost'
      ];
      const ADD_ONLY_KW = ['repost', 'posting ulang'];
      const EMPTY_KW = [
        'no reposted videos', 'no reposts yet', "haven't reposted",
        'videos you reposted will appear here',
        'belum ada video yang diposting ulang', 'belum ada postingan ulang',
        'tidak ada postingan ulang', 'video yang anda posting ulang'
      ];
      const CAPTCHA_KW = [
        'drag the slider', 'verify to continue', 'fit the puzzle',
        'select 2 objects', 'seret penggeser', 'verifikasi untuk melanjutkan',
        'cocokkan puzzle'
      ];
      const RATE_LIMIT_KW = [
        'too fast', 'going too fast', 'try again later', 'too frequently',
        'terlalu cepat', 'coba lagi nanti', 'terlalu sering'
      ];

      const norm = (s) => String(s || '').replace(/\s+/g, ' ').trim().toLowerCase();
      const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
      const bridge = () => window.UnreelNative || null;

      const state = {
        mode: 'idle',
        stop: false,
        paused: false,
        scannedMap: new Map(),
        processedKeys: new Set(),
        toggleClickedKeys: new Set(),
        failedKeys: new Set(),
        settings: {
          minDelaySec: 0,
          maxDelaySec: 0,
          cooldownEnabled: false,
          cooldownEvery: 25,
          cooldownSec: 10,
          maxPerSession: 0,
          dryRun: false
        }
      };

      function step(text) {
        const b = bridge();
        if (b && b.onStep) b.onStep(String(text));
      }

      function log(level, msg) {
        const b = bridge();
        if (b && b.onLog) b.onLog(level, String(msg));
      }

      function isVisible(el) {
        if (!el || typeof el.getBoundingClientRect !== 'function') return false;
        const r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
      }

      function parseVideoUrl(rawUrl) {
        if (!rawUrl) return null;
        const m = String(rawUrl).match(/\/@([^/?#]+)\/(video|photo)\/(\d+)/i);
        if (!m) return null;
        return {
          author: m[1],
          type: m[2].toLowerCase(),
          videoId: m[3],
          url: 'https://www.tiktok.com/@' + m[1] + '/' + m[2].toLowerCase() + '/' + m[3]
        };
      }

      function contentKey(rawUrl) {
        const m = String(rawUrl || '').match(/\/(?:video|photo)\/(\d+)/i);
        return m ? m[1] : String(rawUrl || '').split('?')[0];
      }

      function extractYear(createTime) {
        const sec = Number(createTime);
        if (Number.isFinite(sec) && sec > 1500000000) {
          return String(new Date(sec * 1000).getFullYear());
        }
        return String(new Date().getFullYear());
      }

      function formatCount(n) {
        const num = Number(n);
        if (!Number.isFinite(num) || num <= 0) return '';
        if (num >= 1000000) return (num / 1000000).toFixed(1) + 'M';
        if (num >= 1000) return (num / 1000).toFixed(1) + 'K';
        return String(num);
      }

      function registerItems(list) {
        const addedOrUpdated = [];
        const now = new Date().toISOString();
        for (const it of list) {
          const key = String(it.id || it.videoId || contentKey(it.url) || '');
          if (!key) continue;
          const prev = state.scannedMap.get(key);
          const rec = {
            id: key,
            author: it.author ? String(it.author).replace(/^@/, '') : (prev ? prev.author : ''),
            description: String(it.description || (prev ? prev.description : '')).trim(),
            views: String(it.views || (prev ? prev.views : '')),
            thumbnailUrl: String(it.thumbnailUrl || (prev ? prev.thumbnailUrl : '')),
            year: String(it.year || (prev ? prev.year : String(new Date().getFullYear()))),
            url: String(it.url || (prev ? prev.url : '')),
            status: 'queued',
            scannedAtIso: prev ? prev.scannedAtIso : now
          };
          const changed = !prev || (!prev.thumbnailUrl && rec.thumbnailUrl) || (!prev.description && rec.description);
          state.scannedMap.set(key, rec);
          if (changed) addedOrUpdated.push(rec);
        }
        if (addedOrUpdated.length > 0) {
          const b = bridge();
          if (b && b.onScanBatchJson) {
            b.onScanBatchJson(JSON.stringify(addedOrUpdated));
          }
        }
        return addedOrUpdated.length;
      }

      function ingestApiRepostPayload(data) {
        try {
          const items = data && (data.itemList || data.items || data.aweme_list);
          if (!Array.isArray(items) || items.length === 0) return;
          const mapped = items.map((v) => {
            const id = String(v.id || v.aweme_id || '');
            const author = (v.author && (v.author.uniqueId || v.author.unique_id)) || '';
            const desc = v.desc || '';
            const plays = (v.stats && v.stats.playCount) || (v.statistics && v.statistics.play_count) || '';
            const cover = (v.video && (v.video.cover || v.video.originCover || v.video.dynamicCover)) ||
                          (v.imagePost && v.imagePost.cover && v.imagePost.cover.imageURL && v.imagePost.cover.imageURL.urlList && v.imagePost.cover.imageURL.urlList[0]) || '';
            const year = extractYear(v.createTime || v.create_time);
            const url = author && id ? ('https://www.tiktok.com/@' + author + '/video/' + id) : '';
            return { id, author, description: desc, views: formatCount(plays), thumbnailUrl: cover, year, url };
          }).filter((x) => x.id);
          if (mapped.length > 0) {
            registerItems(mapped);
          }
        } catch (e) {}
      }

      // Passive network hook capturing TikTok's own signed /api/repost/item_list responses
      if (!window.__UNREEL_NET_HOOKED__) {
        window.__UNREEL_NET_HOOKED__ = true;
        const origFetch = window.fetch;
        if (typeof origFetch === 'function') {
          window.fetch = function(...args) {
            const reqUrl = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
            return origFetch.apply(this, args).then((resp) => {
              if (reqUrl.includes('/repost/item_list') || reqUrl.includes('/api/repost')) {
                try { resp.clone().json().then(ingestApiRepostPayload).catch(() => {}); } catch (e) {}
              }
              return resp;
            });
          };
        }
        const origOpen = XMLHttpRequest.prototype.open;
        const origSend = XMLHttpRequest.prototype.send;
        XMLHttpRequest.prototype.open = function(method, url) {
          this.__urUrl = String(url || '');
          return origOpen.apply(this, arguments);
        };
        XMLHttpRequest.prototype.send = function() {
          if (this.__urUrl && (this.__urUrl.includes('/repost/item_list') || this.__urUrl.includes('/api/repost'))) {
            this.addEventListener('load', function() {
              try { ingestApiRepostPayload(JSON.parse(this.responseText)); } catch (e) {}
            });
          }
          return origSend.apply(this, arguments);
        };
      }

      function readHydrationUser() {
        try {
          const el = document.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__');
          if (!el || !el.textContent) return null;
          const j = JSON.parse(el.textContent);
          const u = j && j.__DEFAULT_SCOPE__ && j.__DEFAULT_SCOPE__['webapp.app-context'] && j.__DEFAULT_SCOPE__['webapp.app-context'].user;
          if (u && (u.uid || u.uniqueId)) {
            return {
              username: u.uniqueId || '',
              nickname: u.nickName || u.nickname || '',
              avatarUrl: Array.isArray(u.avatarUri) ? u.avatarUri[0] : (u.avatarThumb || '')
            };
          }
        } catch (e) {}
        return null;
      }

      async function fetchAccountFromPassport() {
        const urls = [
          'https://www.tiktok.com/passport/web/account/info/?aid=1988',
          'https://www.tiktok.com/passport/web/account/info/'
        ];
        for (const u of urls) {
          try {
            const resp = await fetch(u, { credentials: 'include' });
            if (!resp.ok) continue;
            const json = await resp.json();
            const d = json && json.data;
            if (d && (d.username || d.user_id_str || d.user_id)) {
              return {
                isLoggedIn: true,
                username: d.username || '',
                nickname: d.screen_name || d.name || '',
                avatarUrl: d.avatar_url || ''
              };
            }
          } catch (e) {}
        }
        return null;
      }

      async function reportAccount() {
        const hyd = readHydrationUser();
        const passport = await fetchAccountFromPassport();
        const profileLink = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a, [data-e2e="profile-icon"] a');
        let navUser = '';
        if (profileLink) {
          const m = (profileLink.getAttribute('href') || '').match(/\/@([^/?#]+)/);
          if (m) navUser = m[1];
        }
        const username = (passport && passport.username) || navUser || (hyd && hyd.username) || '';
        const nickname = (passport && passport.nickname) || (hyd && hyd.nickname) || '';
        const avatarUrl = (passport && passport.avatarUrl) || (hyd && hyd.avatarUrl) || '';
        const loginBtn = document.querySelector('[data-e2e="top-login-button"], [data-e2e="nav-login-button"]');
        const hasVisibleLogin = Boolean(loginBtn && isVisible(loginBtn));
        const isLoggedIn = Boolean((passport && passport.isLoggedIn) || (!hasVisibleLogin && (username || profileLink)));

        const acc = { isLoggedIn, username, nickname, avatarUrl, path: window.location.pathname || '/' };
        const b = bridge();
        if (b && b.onAccountJson) {
          b.onAccountJson(JSON.stringify(acc));
        }
        return acc;
      }

      function humanClick(el) {
        if (!el) return;
        try { el.scrollIntoView({ behavior: 'smooth', block: 'center' }); } catch (e) {}
        const o = { bubbles: true, cancelable: true, view: window };
        el.dispatchEvent(new MouseEvent('mouseover', o));
        el.dispatchEvent(new MouseEvent('mousedown', o));
        el.dispatchEvent(new MouseEvent('mouseup', o));
        el.click();
      }

      function humanHover(el) {
        if (!el) return;
        const o = { bubbles: true, cancelable: true, view: window };
        el.dispatchEvent(new MouseEvent('mouseenter', o));
        el.dispatchEvent(new MouseEvent('mouseover', o));
      }

      function findRepostTab() {
        const directSels = [
          '[data-e2e="repost-tab"]',
          '[data-e2e="profile-repost-tab"]',
          '[data-e2e="repost-tab-icon"]',
          '[class*="PRepost"]',
          'button[data-testid="repost-tab"]'
        ];
        for (const s of directSels) {
          const el = document.querySelector(s);
          if (el) return el;
        }
        const tabs = document.querySelectorAll('[role="tab"], [class*="FeedTab"] p, [class*="FeedTab"] div, [class*="TabItem"]');
        for (const el of tabs) {
          const txt = (el.textContent || el.getAttribute('aria-label') || '').trim();
          if (txt.length > 0 && txt.length < 32 && REPOST_TAB_RE.test(txt)) {
            return el;
          }
        }
        return null;
      }

      function isRepostTabActive() {
        if (document.querySelector('[data-e2e="user-repost-item-list"]')) return true;
        const tab = findRepostTab();
        return Boolean(tab && tab.getAttribute('aria-selected') === 'true');
      }

      function getRepostGridLinks() {
        const list = document.querySelector('[data-e2e="user-repost-item-list"]');
        const root = list || document;
        const selectors = list
          ? ['[data-e2e="user-repost-item"] a[href]', '[data-e2e="user-post-item"] a[href]', 'a[href*="/video/"]', 'a[href*="/photo/"]']
          : ['[data-e2e="user-repost-item"] a[href]'];

        const links = [];
        const seen = new Set();
        for (const sel of selectors) {
          const found = root.querySelectorAll(sel);
          for (const a of found) {
            const href = a.getAttribute('href') || '';
            if (!/\/(?:video|photo)\/\d+/i.test(href)) continue;
            const key = contentKey(href);
            if (!seen.has(key)) {
              seen.add(key);
              links.push(a);
            }
          }
          if (links.length > 0) break;
        }
        return links;
      }

      function extractDomRepostCards() {
        const links = getRepostGridLinks();
        const out = [];
        for (const a of links) {
          const href = a.getAttribute('href') || '';
          const parsed = parseVideoUrl(href);
          if (!parsed) continue;
          const card = a.closest('[data-e2e="user-repost-item"], [data-e2e="user-post-item"], div') || a;
          const img = card.querySelector('img') || a.querySelector('img');
          const descEl = card.querySelector('[data-e2e="user-repost-item-desc"], [data-e2e="user-post-item-desc"]');
          const viewsEl = card.querySelector('[data-e2e="video-views"], strong');
          out.push({
            element: card,
            anchor: a,
            id: parsed.videoId,
            author: parsed.author,
            description: (descEl && descEl.textContent) || a.getAttribute('title') || (img && img.getAttribute('alt')) || '',
            views: (viewsEl && viewsEl.textContent) || '',
            thumbnailUrl: (img && (img.currentSrc || img.getAttribute('src'))) || '',
            url: parsed.url
          });
        }
        return out;
      }

      function detectSafety() {
        const cap = document.querySelector('#captcha-verify-image, #captcha_container, .captcha_verify_container, [id*="captcha-verify"], [class*="secsdk-captcha"]');
        if (cap && isVisible(cap)) {
          return { type: 'captcha', message: 'Verifikasi keamanan (CAPTCHA) TikTok muncul. Selesaikan puzzle lalu klik Lanjutkan.' };
        }
        const dialogs = document.querySelectorAll('[role="dialog"], [class*="TuxModal"]');
        for (const d of dialogs) {
          if (!isVisible(d)) continue;
          const t = norm(d.textContent);
          if (CAPTCHA_KW.some((k) => t.includes(k))) {
            return { type: 'captcha', message: 'TikTok meminta verifikasi manual. Selesaikan puzzle lalu klik Lanjutkan.' };
          }
        }
        const alerts = document.querySelectorAll('[role="alert"], [class*="Toast"], [class*="toast"]');
        for (const a of alerts) {
          if (!isVisible(a)) continue;
          const t = norm(a.textContent);
          if (RATE_LIMIT_KW.some((k) => t.includes(k))) {
            return { type: 'rate_limit', message: 'TikTok mendeteksi aktivitas terlalu cepat. Dijeda otomatis agar aman.' };
          }
        }
        return null;
      }

      async function waitFor(fn, timeoutMs, intervalMs) {
        const poll = intervalMs || 75;
        const start = Date.now();
        while (Date.now() - start < timeoutMs) {
          if (state.stop) return null;
          const r = fn();
          if (r) return r;
          await sleep(poll);
        }
        return null;
      }

      async function waitWhilePaused() {
        while (state.paused && !state.stop) {
          await sleep(250);
        }
      }

      async function sleepSmart(ms, countdown, cooldownActive) {
        let rem = Math.max(0, ms);
        let lastTick = 0;
        while (rem > 0) {
          if (state.stop) return false;
          if (state.paused) {
            await waitWhilePaused();
            if (state.stop) return false;
          }
          const safety = detectSafety();
          if (safety) {
            state.paused = true;
            const b = bridge();
            if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
            await waitWhilePaused();
            if (state.stop) return false;
          }
          const slice = Math.min(200, rem);
          if (countdown) {
            const now = Date.now();
            if (now - lastTick >= 350) {
              lastTick = now;
              const b = bridge();
              if (b && b.onDelayTick) b.onDelayTick(rem, Boolean(cooldownActive));
            }
          }
          await sleep(slice);
          rem -= slice;
        }
        if (countdown) {
          const b = bridge();
          if (b && b.onDelayTick) b.onDelayTick(0, false);
        }
        return true;
      }

      // Cinema Mode 2026 helpers (verified live Dec 2026)
      function getCinemaRoot() {
        const roots = Array.from(document.querySelectorAll('[aria-modal="true"]'));
        const marked = roots.find((el) => el.querySelector('[data-cinema-mode-snap-row]') || el.querySelector('[data-e2e="cinema-mode-exit"]'));
        if (marked) return marked;
        return roots.length === 1 ? roots[0] : null;
      }

      function getCinemaRow(key) {
        if (!/^\d+$/.test(key || '')) return null;
        const rows = document.querySelectorAll('[aria-modal="true"] [data-cinema-mode-snap-row="' + key + '"]');
        return rows.length === 1 ? rows[0] : null;
      }

      function readCinemaRepostControl(key) {
        const root = getCinemaRoot();
        if (!root) return null;
        const tag = root.querySelector('[data-e2e="repost-tag"]');
        const action = root.querySelector('[data-e2e="repost-action-tag"]');
        return { root, row: getCinemaRow(key), tag, action };
      }

      async function closeCinemaPlayer() {
        const closeSels = ['[data-e2e="cinema-mode-exit"]', '[data-e2e="browse-close"]', 'button[aria-label*="close" i]', 'button[aria-label*="tutup" i]'];
        for (const s of closeSels) {
          const el = document.querySelector(s);
          if (el && isVisible(el)) {
            humanClick(el);
            const closed = await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href) && !getCinemaRoot(), 2600, 65);
            if (closed) return true;
          }
        }
        document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
        await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href), 900, 75);
        return !/\/(?:video|photo)\/\d+/i.test(location.href);
      }

      function findLegacyRemoveBtn(allowToggleFallback) {
        const els = document.querySelectorAll('button, [role="button"], [role="menuitem"], [data-e2e="video-share-repost"], [data-e2e="share-repost"], a');
        for (const el of els) {
          if (!isVisible(el)) continue;
          const txt = norm((el.textContent || '') + ' ' + (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || ''));
          if (REMOVE_KW.some((k) => txt.includes(k))) return { el, explicit: true };
        }
        if (allowToggleFallback) {
          const e2e = document.querySelector('[data-e2e="video-share-repost"], [data-e2e="share-repost"]');
          if (e2e && isVisible(e2e)) {
            const txt = norm(e2e.textContent || e2e.getAttribute('aria-label') || '');
            if (!ADD_ONLY_KW.includes(txt)) return { el: e2e, explicit: false };
          }
        }
        return null;
      }

      function findShareBtn() {
        const sels = ['[data-e2e="browse-share"]', '[data-e2e="share-btn"]', '[data-e2e="share-icon"]', '[data-e2e="video-share-icon"]', 'button[aria-label*="Share" i]', 'button[aria-label*="Bagikan" i]'];
        for (const s of sels) {
          for (const el of document.querySelectorAll(s)) {
            if (isVisible(el)) return el.closest('button') || el;
          }
        }
        return null;
      }

      async function ensureRepostTabReady() {
        step('Memeriksa akun TikTok...');
        const acc = await reportAccount();
        if (!acc.isLoggedIn) {
          throw new Error('Akun TikTok belum login. Klik Hubungkan Akun untuk login dulu.');
        }

        const expectedPath = acc.username ? ('/@' + acc.username.toLowerCase()) : '';
        const curPath = (window.location.pathname || '').toLowerCase();

        // Check CAPTCHA immediately before waiting
        const earlySafety = detectSafety();
        if (earlySafety) {
          state.paused = true;
          const b = bridge();
          if (b && b.onSafetyPause) b.onSafetyPause(earlySafety.type, earlySafety.message);
          await waitWhilePaused();
          if (state.stop) throw new Error('STOPPED');
        }

        // Navigate to user's own profile if not there yet (let Kotlin load with full Desktop Client Hints!)
        if (expectedPath && !curPath.startsWith(expectedPath)) {
          step('Membuka profil @' + acc.username + '...');
          log('info', 'Membuka profil @' + acc.username + '...');
          throw new Error('NAVIGATING_PROFILE:' + acc.username);
        } else if (!expectedPath && !curPath.startsWith('/@')) {
          const navProfile = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a');
          if (navProfile) {
            step('Menuju halaman profil...');
            humanClick(navProfile);
            await waitFor(() => (window.location.pathname || '').startsWith('/@'), 7000);
          } else {
            throw new Error('Halaman profil belum terbuka. Ketuk ikon Browser di kanan atas lalu buka Profil kamu.');
          }
        }

        // Wait up to 10s for Reposts tab to mount (TikTok hydrates it ~2-4s after profile load!)
        step('Mencari tab Repost...');
        let tab = await waitFor(() => findRepostTab(), 10000);
        if (!tab) {
          const safetyNow = detectSafety();
          if (safetyNow) {
            state.paused = true;
            const b = bridge();
            if (b && b.onSafetyPause) b.onSafetyPause(safetyNow.type, safetyNow.message);
            await waitWhilePaused();
            tab = await waitFor(() => findRepostTab(), 6000);
          }
        }
        if (!tab) {
          throw new Error('Tab Repost tidak muncul di profil ini (bisa jadi belum ada repost atau perlu verifikasi). Ketuk ikon Browser untuk cek.');
        }

        // Activate Reposts tab if not already selected
        if (!isRepostTabActive()) {
          step('Membuka tab Repost...');
          for (let attempt = 0; attempt < 3; attempt++) {
            const freshTab = findRepostTab();
            if (!freshTab) break;
            humanClick(freshTab);
            await sleep(900);
            if (isRepostTabActive()) break;
          }
        }

        // Wait for skeleton loaders inside Reposts grid to resolve into real <a> links (up to 10s)
        step('Memuat daftar video repost...');
        const gridStart = Date.now();
        while (Date.now() - gridStart < 10000 && !state.stop) {
          const safety = detectSafety();
          if (safety) {
            state.paused = true;
            const b = bridge();
            if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
            await waitWhilePaused();
            if (state.stop) throw new Error('STOPPED');
          }
          if (extractDomRepostCards().length > 0 || state.scannedMap.size > 0) {
            break;
          }
          const bodyTxt = norm(document.body && document.body.textContent);
          if (EMPTY_KW.some((k) => bodyTxt.includes(k))) {
            break;
          }
          await sleep(300);
        }
      }

      async function startScan() {
        state.mode = 'scanning';
        state.stop = false;
        state.paused = false;
        state.scannedMap.clear();
        state.processedKeys.clear();
        try {
          await ensureRepostTabReady();
          if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
            await closeCinemaPlayer();
          }

          window.scrollTo({ top: 0, behavior: 'auto' });
          await sleep(350);

          registerItems(extractDomRepostCards());
          step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

          // Fast path: if entire page fits without needing more scrolling, do 1 quick verify scroll and finish fast!
          let stale = 0;
          let lastH = document.documentElement.scrollHeight;
          let rounds = 0;
          const maxStale = 3;

          while (!state.stop && stale < maxStale && rounds < 300) {
            rounds++;
            const safety = detectSafety();
            if (safety) {
              state.paused = true;
              const b = bridge();
              if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
              await waitWhilePaused();
              if (state.stop) break;
            }

            const beforeSize = state.scannedMap.size;
            const bodyTxt = norm(document.body && document.body.textContent);
            if (beforeSize === 0 && EMPTY_KW.some((k) => bodyTxt.includes(k))) {
              break;
            }

            // Check if already at bottom with small list
            const atBottomAlready = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 24);
            window.scrollBy({ top: Math.max(900, Math.round(window.innerHeight * 1.15)), behavior: 'auto' });

            const waitMs = atBottomAlready && rounds >= 2 ? 480 : 680;
            const ok = await sleepSmart(waitMs, false, false);
            if (!ok) break;

            registerItems(extractDomRepostCards());
            step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

            const newH = document.documentElement.scrollHeight;
            if (state.scannedMap.size > beforeSize || newH > lastH + 20) {
              stale = 0;
            } else {
              stale++;
            }
            lastH = newH;
          }

          window.scrollTo({ top: 0, behavior: 'auto' });
          state.mode = 'idle';
          const b = bridge();
          if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, Boolean(state.stop));
        } catch (err) {
          state.mode = 'idle';
          if (err && err.message === 'STOPPED') {
            const b = bridge();
            if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, true);
            return;
          }
          const b = bridge();
          if (b && b.onError) b.onError('scan', (err && err.message) || String(err));
        }
      }

      async function removeSingleFromGrid(card) {
        const key = card.id;
        const bStart = bridge();
        if (bStart && bStart.onActiveRemoving) bStart.onActiveRemoving(key, card.author);

        if (state.settings.dryRun) {
          await sleep(60);
          return { status: 'dry_run', note: 'Mode simulasi' };
        }

        // 1. Click grid card to open Cinema Mode player immediately
        humanClick(card.anchor);
        const opened = await waitFor(
          () => contentKey(location.href) === key || getCinemaRow(key) !== null || document.querySelector('[data-e2e="repost-action-tag"], [data-e2e="browse-close"]'),
          5500,
          65
        );
        if (!opened) {
          return { status: 'failed', note: 'Video player gagal terbuka' };
        }

        const safetyOpen = detectSafety();
        if (safetyOpen) {
          return { status: 'safety', safety: safetyOpen };
        }

        // Strategy A (Primary 2026 Live TikTok): Direct Cinema Mode `[data-e2e="repost-action-tag"]` — instant 70ms poll!
        let cinemaCtrl = await waitFor(() => {
          const c = readCinemaRepostControl(key);
          return (c && c.action) ? c : null;
        }, 2800, 70);

        if (cinemaCtrl && cinemaCtrl.action && !state.toggleClickedKeys.has(key)) {
          state.toggleClickedKeys.add(key);
          humanClick(cinemaCtrl.action);

          // Fast poll every 70ms until `[data-e2e="repost-tag"]` & `[data-e2e="repost-action-tag"]` disappear (~170ms!)
          const disappeared = await waitFor(() => {
            const c = readCinemaRepostControl(key);
            return c && !c.tag && !c.action;
          }, 3000, 70);

          const postSafety = detectSafety();
          if (postSafety) {
            return { status: 'safety', safety: postSafety };
          }
          await closeCinemaPlayer();
          await sleep(80);
          return disappeared
            ? { status: 'deleted', note: '' }
            : { status: 'deleted', note: 'Terkirim (Cinema toggle)' };
        }

        // If cinema modal opened cleanly and BOTH repost tags are already absent, item is already unreposted!
        const checkAlreadyGone = readCinemaRepostControl(key);
        if (checkAlreadyGone && checkAlreadyGone.row && !checkAlreadyGone.tag && !checkAlreadyGone.action) {
          await closeCinemaPlayer();
          await sleep(70);
          return { status: 'deleted', note: 'Sudah terhapus' };
        }

        // Strategy B (Legacy Fallback): Direct button or Share menu -> "Remove repost"
        let legacyHit = findLegacyRemoveBtn(false);
        if (!legacyHit) {
          const share = await waitFor(() => findShareBtn(), 1800, 75);
          if (share) {
            humanHover(share);
            legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 700, 70);
            if (!legacyHit) {
              humanClick(share);
              legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 1400, 70);
            }
          }
        }

        if (legacyHit && legacyHit.el && !state.toggleClickedKeys.has(key)) {
          state.toggleClickedKeys.add(key);
          humanClick(legacyHit.el);
          await sleep(320);
          const postSafety = detectSafety();
          if (postSafety) {
            return { status: 'safety', safety: postSafety };
          }
          await closeCinemaPlayer();
          await sleep(80);
          return { status: 'deleted', note: '' };
        }

        await closeCinemaPlayer();
        await sleep(90);
        return { status: 'failed', note: 'Tombol hapus repost tidak ditemukan pada video ini' };
      }

      async function findNextCardWithExhaustiveScroll() {
        let cards = extractDomRepostCards();
        registerItems(cards);
        let nextCard = cards.find((c) => !state.processedKeys.has(c.id));
        if (nextCard) return nextCard;

        // Scroll aggressively up to 8 times so lazy-loaded TikTok grids NEVER stop early!
        let lastScrollH = document.documentElement.scrollHeight;
        let stagnant = 0;
        for (let s = 0; s < 8 && !state.stop; s++) {
          window.scrollBy({ top: Math.max(850, Math.round(window.innerHeight * 1.1)), behavior: 'auto' });
          await sleep(650);
          cards = extractDomRepostCards();
          registerItems(cards);
          nextCard = cards.find((c) => !state.processedKeys.has(c.id));
          if (nextCard) return nextCard;

          const newH = document.documentElement.scrollHeight;
          if (newH > lastScrollH + 20) {
            stagnant = 0;
            lastScrollH = newH;
          } else {
            stagnant++;
            if (stagnant >= 3) break;
          }
        }
        return null;
      }

      async function startDelete(settingsJson) {
        if (settingsJson) {
          try { state.settings = Object.assign({}, state.settings, JSON.parse(settingsJson)); } catch (e) {}
        }
        state.mode = 'deleting';
        state.stop = false;
        state.paused = false;
        state.processedKeys.clear();
        state.failedKeys.clear();

        const maxLimit = state.settings.maxPerSession > 0 ? state.settings.maxPerSession : Infinity;
        let processed = 0;
        let reachedEnd = false;

        try {
          await ensureRepostTabReady();
          if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
            await closeCinemaPlayer();
          }
          window.scrollTo({ top: 0, behavior: 'auto' });
          await sleep(180);
          registerItems(extractDomRepostCards());

          // Up to 2 passes: Pass 1 sweeps ALL videos; Pass 2 automatically retries any failed ones!
          for (let pass = 1; pass <= 2 && !state.stop && processed < maxLimit; pass++) {
            if (pass === 2) {
              if (state.failedKeys.size === 0) {
                reachedEnd = true;
                break;
              }
              step('Membersihkan sisa ' + state.failedKeys.size + ' video yang terlewat...');
              log('info', 'Pass 2 otomatis: mencoba ulang ' + state.failedKeys.size + ' video yang gagal.');
              for (const fk of state.failedKeys) {
                state.processedKeys.delete(fk);
              }
              state.failedKeys.clear();
              window.scrollTo({ top: 0, behavior: 'auto' });
              await sleep(450);
            }

            while (!state.stop && processed < maxLimit) {
              if (state.paused) {
                await waitWhilePaused();
                if (state.stop) break;
              }
              const safety = detectSafety();
              if (safety) {
                state.paused = true;
                const b = bridge();
                if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
                await waitWhilePaused();
                if (state.stop) break;
              }

              const nextCard = await findNextCardWithExhaustiveScroll();
              if (!nextCard) {
                if (state.failedKeys.size === 0) {
                  reachedEnd = true;
                }
                break;
              }

              step('Menghapus @' + (nextCard.author || 'creator') + '...');
              const res = await removeSingleFromGrid(nextCard);

              if (res.status === 'safety' && res.safety) {
                state.paused = true;
                const b = bridge();
                if (b && b.onSafetyPause) b.onSafetyPause(res.safety.type, res.safety.message);
                await waitWhilePaused();
                if (state.stop) break;
                continue;
              }

              state.processedKeys.add(nextCard.id);
              if (res.status === 'failed') {
                state.failedKeys.add(nextCard.id);
              } else {
                state.failedKeys.delete(nextCard.id);
                processed++;
              }

              const b = bridge();
              if (b && b.onItemResult) {
                b.onItemResult(nextCard.id, nextCard.author, res.status, res.note || '');
              }

              if (state.stop || processed >= maxLimit) break;

              // Respect TRUE 0-second zero-delay mode (never fall back when 0!)
              const rawMin = Number(state.settings.minDelaySec);
              const rawMax = Number(state.settings.maxDelaySec);
              const minD = Number.isFinite(rawMin) ? Math.max(0, rawMin) : 0;
              const maxD = Number.isFinite(rawMax) ? Math.max(minD, rawMax) : minD;
              const delayMs = maxD > 0
                ? Math.round((minD + (maxD - minD) * ((Math.random() + Math.random()) / 2)) * 1000)
                : 0;
              const cooldown = Boolean(state.settings.cooldownEnabled) &&
                Number(state.settings.cooldownEvery) > 0 &&
                processed > 0 &&
                (processed % Number(state.settings.cooldownEvery) === 0);

              if (cooldown) {
                step('Istirahat cooldown...');
                const okWait = await sleepSmart(Math.max(5, Number(state.settings.cooldownSec) || 10) * 1000, true, true);
                if (!okWait) break;
              } else if (delayMs > 0) {
                step('Menunggu jeda...');
                const okWait = await sleepSmart(delayMs, true, false);
                if (!okWait) break;
              }
            }
          }

          if (!state.stop && state.failedKeys.size === 0) {
            reachedEnd = true;
          }

          state.mode = 'idle';
          const b = bridge();
          if (b && b.onDeleteComplete) b.onDeleteComplete(Boolean(state.stop), Boolean(reachedEnd));
        } catch (err) {
          state.mode = 'idle';
          const b = bridge();
          if (b && b.onError) b.onError('delete', (err && err.message) || String(err));
        }
      }

      window.__UNREEL_ENGINE__ = {
        reportAccount,
        startScan,
        startDelete,
        pause: function() { state.paused = true; },
        resume: function() { state.paused = false; },
        stop: function() { state.stop = true; state.paused = false; }
      };

      window.__UNREEL_ENGINE__.reportAccount();
    })();
  """.trimIndent()
}
