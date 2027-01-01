package com.repostsweep.app.webview

/**
 * Unreel v6.0 Dual-Engine TikTok Web Automation:
 *
 * 1. Auto-Calibrated Hyper-Speed API Replay:
 *    Captures TikTok's genuine signed delete-repost request from Video #1's real UI click,
 *    strips stale signature params so TikTok's own webmssdk fetch wrapper re-signs freshly,
 *    verifies status_code === 0 on Video #2, then deletes ALL remaining reposts at ~10-15/sec!
 *
 * 2. Scoped Continuous In-Modal Cinema Mode Fallback:
 *    Strictly scopes DOM selectors to `[data-cinema-mode-snap-row="<VIDEO_ID>"]` (fixing the
 *    multi-row pre-render bug!) and advances video-to-video inside Cinema Mode via ArrowDown /
 *    snap-scroll without closing & reopening the player (~0.4-0.6s/video).
 *
 * 3. Cache-Busted Server Reload & Verify:
 *    After each sweep, Kotlin reloads the profile with a cache-buster (`?_ur=...`) and re-checks
 *    the live Reposts tab until TikTok's own server confirms 0 reposts remain!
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
      const ACTIVE_REPOST_KW = [
        'you reposted', 'anda memposting ulang', 'kamu memposting ulang',
        'remove repost', 'hapus postingan ulang', 'batal posting ulang'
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
      const DELETE_URL_RE = /upvote\/delete|repost\/delete|repost\/cancel|web\/repost\/cancel|web\/repost\/delete|upvote\/cancel/i;

      const norm = (s) => String(s || '').replace(/\s+/g, ' ').trim().toLowerCase();
      const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
      const bridge = () => window.UnreelNative || null;

      const state = {
        mode: 'idle',
        stop: false,
        paused: false,
        scannedMap: new Map(),
        processedKeys: new Set(),
        failedKeys: new Set(),
        apiHasMore: null,
        lastApiDeleteOk: 0,
        lastApiDeleteError: 0,
        deleteApiTemplate: null,
        apiReplaySupported: null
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
          if (data && typeof data === 'object') {
            if (typeof data.hasMore === 'boolean') state.apiHasMore = data.hasMore;
            else if (typeof data.has_more === 'boolean') state.apiHasMore = data.has_more;
            else if (typeof data.has_more === 'number') state.apiHasMore = data.has_more === 1;
          }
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

      function extractItemIdFromRequest(url, bodyStr) {
        const combined = String(url || '') + ' ' + String(bodyStr || '');
        const m = combined.match(/(?:item_id|aweme_id|itemId|awemeId)["'=\s:]+(\d{12,24})/i);
        return m ? m[1] : null;
      }

      function captureDeleteTemplate(url, method, headers, bodyStr) {
        if (!url || !DELETE_URL_RE.test(url)) return;
        const sampleId = extractItemIdFromRequest(url, bodyStr);
        if (!sampleId) return;
        const safeHeaders = {};
        try {
          if (headers && typeof headers.forEach === 'function') {
            headers.forEach((v, k) => {
              const lk = String(k).toLowerCase();
              if (lk === 'content-type' || lk === 'accept' || lk.startsWith('x-')) {
                safeHeaders[k] = v;
              }
            });
          } else if (headers && typeof headers === 'object') {
            Object.keys(headers).forEach((k) => {
              const lk = String(k).toLowerCase();
              if (lk === 'content-type' || lk === 'accept' || lk.startsWith('x-')) {
                safeHeaders[k] = headers[k];
              }
            });
          }
        } catch (e) {}
        state.deleteApiTemplate = {
          url: String(url),
          method: String(method || 'POST').toUpperCase(),
          headers: safeHeaders,
          body: typeof bodyStr === 'string' ? bodyStr : null,
          sampleId: sampleId
        };
      }

      function inspectDeleteApiResult(reqUrl, status, data) {
        try {
          if (!DELETE_URL_RE.test(reqUrl || '')) return;
          if (status === 429) {
            state.lastApiDeleteError = Date.now();
            return;
          }
          const code = data && (data.status_code !== undefined ? data.status_code : data.statusCode);
          if (code === 0) {
            state.lastApiDeleteOk = Date.now();
          } else if (code !== undefined && code !== 0) {
            state.lastApiDeleteError = Date.now();
          }
        } catch (e) {}
      }

      // Passive network hook on TikTok's already-wrapped (webmssdk-signed) fetch & XHR
      if (!window.__UNREEL_NET_HOOKED__) {
        window.__UNREEL_NET_HOOKED__ = true;
        const origFetch = window.fetch;
        window.__UNREEL_SIGNED_FETCH__ = origFetch;
        if (typeof origFetch === 'function') {
          window.fetch = function(...args) {
            const reqUrl = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
            const init = args[1] || {};
            const method = init.method || (args[0] && args[0].method) || 'GET';
            const bodyStr = typeof init.body === 'string' ? init.body : (init.body && typeof init.body.toString === 'function' ? init.body.toString() : null);
            if (!window.__UNREEL_REPLAYING__ && DELETE_URL_RE.test(reqUrl)) {
              captureDeleteTemplate(reqUrl, method, init.headers, bodyStr);
            }
            return origFetch.apply(this, args).then((resp) => {
              if (reqUrl.includes('/repost/item_list') || reqUrl.includes('/api/repost')) {
                try { resp.clone().json().then(ingestApiRepostPayload).catch(() => {}); } catch (e) {}
              }
              if (DELETE_URL_RE.test(reqUrl)) {
                const st = resp.status;
                try {
                  resp.clone().json()
                    .then((d) => inspectDeleteApiResult(reqUrl, st, d))
                    .catch(() => inspectDeleteApiResult(reqUrl, st, null));
                } catch (e) {}
              }
              return resp;
            });
          };
        }

        const origOpen = XMLHttpRequest.prototype.open;
        const origSetHeader = XMLHttpRequest.prototype.setRequestHeader;
        const origSend = XMLHttpRequest.prototype.send;
        XMLHttpRequest.prototype.open = function(method, url) {
          this.__urMethod = String(method || 'GET').toUpperCase();
          this.__urUrl = String(url || '');
          this.__urHeaders = {};
          return origOpen.apply(this, arguments);
        };
        XMLHttpRequest.prototype.setRequestHeader = function(k, v) {
          try { if (this.__urHeaders) this.__urHeaders[k] = v; } catch (e) {}
          return origSetHeader.apply(this, arguments);
        };
        XMLHttpRequest.prototype.send = function(body) {
          const bodyStr = typeof body === 'string' ? body : null;
          if (!window.__UNREEL_REPLAYING__ && this.__urUrl && DELETE_URL_RE.test(this.__urUrl)) {
            captureDeleteTemplate(this.__urUrl, this.__urMethod, this.__urHeaders, bodyStr);
          }
          if (this.__urUrl && (this.__urUrl.includes('/repost/item_list') || this.__urUrl.includes('/api/repost'))) {
            this.addEventListener('load', function() {
              try { ingestApiRepostPayload(JSON.parse(this.responseText)); } catch (e) {}
            });
          }
          if (this.__urUrl && DELETE_URL_RE.test(this.__urUrl)) {
            this.addEventListener('load', function() {
              try {
                inspectDeleteApiResult(this.__urUrl, this.status, JSON.parse(this.responseText));
              } catch (e) {
                inspectDeleteApiResult(this.__urUrl, this.status, null);
              }
            });
          }
          return origSend.apply(this, arguments);
        };
      }

      function stripStaleSignatures(rawUrl) {
        try {
          const u = new URL(rawUrl, location.origin);
          u.searchParams.delete('X-Bogus');
          u.searchParams.delete('X-Gnarly');
          u.searchParams.delete('_signature');
          return u.toString();
        } catch (e) {
          return rawUrl;
        }
      }

      async function replayDeleteViaApi(targetId) {
        const tpl = state.deleteApiTemplate;
        if (!tpl || !tpl.sampleId || !targetId) return 'unsupported';
        try {
          const cleanUrl = stripStaleSignatures(tpl.url.split(tpl.sampleId).join(String(targetId)));
          const newBody = tpl.body ? tpl.body.split(tpl.sampleId).join(String(targetId)) : undefined;
          const opts = {
            method: tpl.method || 'POST',
            credentials: 'include',
            headers: Object.assign({}, tpl.headers || {})
          };
          if (newBody !== undefined && opts.method !== 'GET' && opts.method !== 'HEAD') {
            opts.body = newBody;
          }
          window.__UNREEL_REPLAYING__ = true;
          let resp;
          try {
            const fn = window.__UNREEL_SIGNED_FETCH__ || window.fetch;
            resp = await fn.call(window, cleanUrl, opts);
          } finally {
            window.__UNREEL_REPLAYING__ = false;
          }
          if (!resp) return 'unsupported';
          if (resp.status === 429) return 'throttled';
          if (!resp.ok) return 'unsupported';
          const json = await resp.json().catch(() => null);
          if (!json || typeof json !== 'object') return 'unsupported';
          const code = json.status_code !== undefined ? json.status_code : json.statusCode;
          if (code === 0) return 'ok';
          const msg = norm(json.status_msg || json.message || '');
          if (code === 10000 || msg.includes('fast') || msg.includes('limit') || msg.includes('frequent')) {
            return 'throttled';
          }
          return 'unsupported';
        } catch (e) {
          window.__UNREEL_REPLAYING__ = false;
          return 'unsupported';
        }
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
        try { el.scrollIntoView({ behavior: 'auto', block: 'center' }); } catch (e) {}
        const o = { bubbles: true, cancelable: true, view: window };
        try { el.dispatchEvent(new PointerEvent('pointerdown', o)); } catch (e) {}
        el.dispatchEvent(new MouseEvent('mouseover', o));
        el.dispatchEvent(new MouseEvent('mousedown', o));
        try { el.dispatchEvent(new PointerEvent('pointerup', o)); } catch (e) {}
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
        const poll = intervalMs || 55;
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
          await sleep(220);
        }
      }

      async function sleepSmart(ms) {
        let rem = Math.max(0, ms);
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
          const slice = Math.min(180, rem);
          await sleep(slice);
          rem -= slice;
        }
        return true;
      }

      // Strictly Scoped Cinema Mode 2026 helpers (fixes multi-row DOM pre-rendering!)
      function getCinemaRoot() {
        const roots = Array.from(document.querySelectorAll('[aria-modal="true"]'));
        const marked = roots.find((el) => el.querySelector('[data-cinema-mode-snap-row]') || el.querySelector('[data-e2e="cinema-mode-exit"]'));
        if (marked) return marked;
        return roots.length === 1 ? roots[0] : null;
      }

      function getCinemaRow(key) {
        if (!/^\d+$/.test(key || '')) return null;
        return document.querySelector('[aria-modal="true"] [data-cinema-mode-snap-row="' + key + '"]');
      }

      function getActiveCinemaVideoId() {
        const urlId = contentKey(location.href);
        if (/^\d+$/.test(urlId)) return urlId;
        const root = getCinemaRoot();
        if (!root) return null;
        const rows = Array.from(root.querySelectorAll('[data-cinema-mode-snap-row]'));
        let best = null;
        let bestDist = Infinity;
        const midY = window.innerHeight / 2;
        for (const row of rows) {
          const r = row.getBoundingClientRect();
          if (r.height <= 0) continue;
          const dist = Math.abs((r.top + r.height / 2) - midY);
          if (dist < bestDist) {
            bestDist = dist;
            best = row.getAttribute('data-cinema-mode-snap-row');
          }
        }
        return best;
      }

      function readCinemaRepostControl(key) {
        const root = getCinemaRoot();
        if (!root) return null;
        const row = getCinemaRow(key);
        const scope = row || root;

        const tag = scope.querySelector('[data-e2e="repost-tag"]');
        let action = scope.querySelector('[data-e2e="repost-action-tag"]');
        if (!action && tag && isVisible(tag)) {
          action = tag.closest('button, [role="button"]') || tag;
        }
        if (!action) {
          const btns = scope.querySelectorAll('button, [role="button"]');
          for (const btn of btns) {
            if (!isVisible(btn)) continue;
            const txt = norm((btn.textContent || '') + ' ' + (btn.getAttribute('aria-label') || ''));
            if (ACTIVE_REPOST_KW.some((k) => txt.includes(k))) {
              action = btn;
              break;
            }
          }
        }
        return { root, row, scope, tag, action };
      }

      async function closeCinemaPlayer() {
        const closeSels = ['[data-e2e="cinema-mode-exit"]', '[data-e2e="browse-close"]', 'button[aria-label*="close" i]', 'button[aria-label*="tutup" i]'];
        for (const s of closeSels) {
          const el = document.querySelector(s);
          if (el && isVisible(el)) {
            humanClick(el);
            const closed = await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href) && !getCinemaRoot(), 2200, 50);
            if (closed) return true;
          }
        }
        document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
        await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href) && !getCinemaRoot(), 800, 60);
        return !getCinemaRoot();
      }

      async function advanceInsideCinemaMode(prevKey) {
        const root = getCinemaRoot();
        if (!root) return null;

        // 1. Try ArrowDown keyboard event (TikTok Web native vertical snap-next!)
        const evOpts = { key: 'ArrowDown', code: 'ArrowDown', keyCode: 40, which: 40, bubbles: true, cancelable: true };
        document.dispatchEvent(new KeyboardEvent('keydown', evOpts));
        root.dispatchEvent(new KeyboardEvent('keydown', evOpts));

        // 2. Also scroll snap container if needed
        const nextRow = (() => {
          const rows = Array.from(root.querySelectorAll('[data-cinema-mode-snap-row]'));
          const idx = rows.findIndex((r) => r.getAttribute('data-cinema-mode-snap-row') === prevKey);
          return (idx >= 0 && idx + 1 < rows.length) ? rows[idx + 1] : null;
        })();
        if (nextRow) {
          try { nextRow.scrollIntoView({ behavior: 'auto', block: 'center' }); } catch (e) {}
        }

        const nextId = await waitFor(() => {
          const cur = getActiveCinemaVideoId();
          return (cur && cur !== prevKey) ? cur : null;
        }, 620, 50);
        return nextId;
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

      function findShareBtn(scope) {
        const root = scope || document;
        const sels = ['[data-e2e="browse-share"]', '[data-e2e="share-btn"]', '[data-e2e="share-icon"]', '[data-e2e="video-share-icon"]', 'button[aria-label*="Share" i]', 'button[aria-label*="Bagikan" i]'];
        for (const s of sels) {
          for (const el of root.querySelectorAll(s)) {
            if (isVisible(el)) return el.closest('button') || el;
          }
        }
        return null;
      }

      async function ensureRepostTabReady(allowMissingTabAsEmpty) {
        step('Memeriksa akun TikTok...');
        const acc = await reportAccount();
        if (!acc.isLoggedIn) {
          throw new Error('Akun TikTok belum login. Klik Hubungkan Akun untuk login dulu.');
        }

        const expectedPath = acc.username ? ('/@' + acc.username.toLowerCase()) : '';
        const curPath = (window.location.pathname || '').toLowerCase();

        const earlySafety = detectSafety();
        if (earlySafety) {
          state.paused = true;
          const b = bridge();
          if (b && b.onSafetyPause) b.onSafetyPause(earlySafety.type, earlySafety.message);
          await waitWhilePaused();
          if (state.stop) throw new Error('STOPPED');
        }

        if (expectedPath && !curPath.startsWith(expectedPath)) {
          step('Membuka profil @' + acc.username + '...');
          log('info', 'Membuka profil @' + acc.username + '...');
          throw new Error('NAVIGATING_PROFILE:' + acc.username);
        } else if (!expectedPath && !curPath.startsWith('/@')) {
          const navProfile = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a');
          if (navProfile) {
            step('Menuju halaman profil...');
            humanClick(navProfile);
            await waitFor(() => (window.location.pathname || '').startsWith('/@'), 7000, 80);
          } else {
            throw new Error('Halaman profil belum terbuka. Ketuk ikon Browser lalu buka Profil kamu.');
          }
        }

        step('Mencari tab Repost...');
        let tab = await waitFor(() => findRepostTab(), 10000, 80);
        if (!tab) {
          const safetyNow = detectSafety();
          if (safetyNow) {
            state.paused = true;
            const b = bridge();
            if (b && b.onSafetyPause) b.onSafetyPause(safetyNow.type, safetyNow.message);
            await waitWhilePaused();
            tab = await waitFor(() => findRepostTab(), 6000, 80);
          }
        }
        if (!tab) {
          if (allowMissingTabAsEmpty && !detectSafety()) {
            return 'EMPTY_NO_TAB';
          }
          throw new Error('Tab Repost tidak muncul di profil ini (bisa jadi belum ada repost atau perlu verifikasi).');
        }

        if (!isRepostTabActive()) {
          step('Membuka tab Repost...');
          for (let attempt = 0; attempt < 3; attempt++) {
            const freshTab = findRepostTab();
            if (!freshTab) break;
            humanClick(freshTab);
            await sleep(750);
            if (isRepostTabActive()) break;
          }
        }

        step('Memuat daftar video repost...');
        const gridStart = Date.now();
        while (Date.now() - gridStart < 9500 && !state.stop) {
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
          await sleep(220);
        }
        return 'OK';
      }

      async function startScan() {
        state.mode = 'scanning';
        state.stop = false;
        state.paused = false;
        state.apiHasMore = null;
        state.scannedMap.clear();
        state.processedKeys.clear();
        try {
          await ensureRepostTabReady(false);
          if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
            await closeCinemaPlayer();
          }

          window.scrollTo({ top: 0, behavior: 'auto' });
          await sleep(260);

          registerItems(extractDomRepostCards());
          step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

          let stale = 0;
          let lastH = document.documentElement.scrollHeight;
          let rounds = 0;
          const maxStale = 4;

          while (!state.stop && stale < maxStale && rounds < 450) {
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

            const beforeY = window.scrollY;
            window.scrollBy({ top: Math.max(980, Math.round(window.innerHeight * 1.25)), behavior: 'auto' });
            const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 60);

            const waitMs = atBottomNow ? (state.apiHasMore === true ? 950 : 650) : 360;
            const ok = await sleepSmart(waitMs);
            if (!ok) break;

            registerItems(extractDomRepostCards());
            step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

            const newH = document.documentElement.scrollHeight;
            const scrolledFurther = window.scrollY > beforeY + 10;
            if (state.scannedMap.size > beforeSize || newH > lastH + 20 || scrolledFurther) {
              stale = 0;
            } else if (atBottomNow) {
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

      async function removeCurrentlyOpenCinemaItem(key) {
        const safetyOpen = detectSafety();
        if (safetyOpen) return { status: 'safety', safety: safetyOpen };

        // Strictly scoped to `[data-cinema-mode-snap-row="<key>"]`!
        let cinemaCtrl = await waitFor(() => {
          const c = readCinemaRepostControl(key);
          return (c && c.action) ? c : null;
        }, 2200, 50);

        if (cinemaCtrl && cinemaCtrl.action) {
          await sleep(90);
          let clickTime = Date.now();
          humanClick(cinemaCtrl.action);

          let confirmed = await waitFor(() => {
            const c = readCinemaRepostControl(key);
            return (c && !c.tag && !c.action) || (state.lastApiDeleteOk >= clickTime);
          }, 1900, 50);

          if (!confirmed && !state.stop) {
            const throttled = state.lastApiDeleteError >= clickTime;
            if (throttled) {
              step('Memulihkan koneksi TikTok...');
              await sleep(1800);
            } else {
              await sleep(180);
            }
            const freshCtrl = readCinemaRepostControl(key);
            if (freshCtrl && freshCtrl.action) {
              clickTime = Date.now();
              humanClick(freshCtrl.action);
              confirmed = await waitFor(() => {
                const c = readCinemaRepostControl(key);
                return (c && !c.tag && !c.action) || (state.lastApiDeleteOk >= clickTime);
              }, 2200, 50);
            } else if (freshCtrl && !freshCtrl.tag && !freshCtrl.action) {
              confirmed = true;
            }
          }

          const postSafety = detectSafety();
          if (postSafety) return { status: 'safety', safety: postSafety };

          return confirmed
            ? { status: 'deleted', note: '' }
            : { status: 'failed', note: 'Belum terkonfirmasi — akan diulang' };
        }

        // Row mounted cleanly and repost tags already absent -> already unreposted!
        const checkGone = readCinemaRepostControl(key);
        if (checkGone && checkGone.row && !checkGone.tag && !checkGone.action) {
          return { status: 'deleted', note: 'Sudah terhapus' };
        }

        // Fallback: Share menu -> explicit "Remove repost"
        let legacyHit = findLegacyRemoveBtn(false);
        if (!legacyHit) {
          const share = await waitFor(() => findShareBtn(checkGone && checkGone.scope), 1400, 60);
          if (share) {
            humanHover(share);
            legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 550, 55);
            if (!legacyHit) {
              humanClick(share);
              legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 1200, 55);
            }
          }
        }

        if (legacyHit && legacyHit.el) {
          const clickTime = Date.now();
          humanClick(legacyHit.el);
          await sleep(340);
          const postSafety = detectSafety();
          if (postSafety) return { status: 'safety', safety: postSafety };
          if (state.lastApiDeleteError >= clickTime) {
            await sleep(1600);
            return { status: 'failed', note: 'Throttle — diulang otomatis' };
          }
          return { status: 'deleted', note: '' };
        }

        return { status: 'failed', note: 'Tombol hapus tidak ditemukan' };
      }

      async function findNextGridCard(targetSet) {
        const matches = (c) => !state.processedKeys.has(c.id) && (!targetSet || targetSet.has(c.id));
        let cards = extractDomRepostCards();
        registerItems(cards);
        let nextCard = cards.find(matches);
        if (nextCard) return nextCard;

        let lastScrollH = document.documentElement.scrollHeight;
        let bottomStagnant = 0;
        for (let s = 0; s < 65 && !state.stop; s++) {
          const beforeY = window.scrollY;
          window.scrollBy({ top: Math.max(980, Math.round(window.innerHeight * 1.2)), behavior: 'auto' });
          const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 60);

          await sleep(atBottomNow ? 750 : 300);
          cards = extractDomRepostCards();
          registerItems(cards);
          nextCard = cards.find(matches);
          if (nextCard) return nextCard;

          const newH = document.documentElement.scrollHeight;
          const movedDown = window.scrollY > beforeY + 10;
          if (newH > lastScrollH + 20 || movedDown) {
            bottomStagnant = 0;
            lastScrollH = newH;
          } else if (atBottomNow) {
            bottomStagnant++;
            if (bottomStagnant >= 4) break;
          }
        }
        return null;
      }

      async function runHyperSpeedApiSweep(targetSet, round) {
        if (!state.deleteApiTemplate || state.apiReplaySupported === false) {
          return { ran: false, deleted: 0, failed: 0 };
        }

        // Gather ALL remaining known repost IDs (both scannedMap & DOM)
        registerItems(extractDomRepostCards());
        const queue = [];
        for (const [id, rec] of state.scannedMap.entries()) {
          if (state.processedKeys.has(id)) continue;
          if (targetSet && !targetSet.has(id)) continue;
          queue.push(rec);
        }
        if (queue.length === 0) return { ran: false, deleted: 0, failed: 0 };

        // Calibrate on the first candidate
        const probe = queue[0];
        const b = bridge();
        if (b && b.onActiveRemoving) b.onActiveRemoving(probe.id, probe.author || '');
        let probeRes = await replayDeleteViaApi(probe.id);
        if (probeRes === 'throttled') {
          await sleep(1300);
          probeRes = await replayDeleteViaApi(probe.id);
        }
        if (probeRes !== 'ok') {
          state.apiReplaySupported = false;
          log('info', 'Beralih ke Mode Cinema Cepat beruntun...');
          return { ran: false, deleted: 0, failed: 0 };
        }

        // HYPER-SPEED CONFIRMED!!
        state.apiReplaySupported = true;
        await closeCinemaPlayer();
        log('success', 'Mode Hyper-Speed API aktif! Menghapus super cepat...');
        step('Mode Hyper-Speed aktif — menyapu bersih...');

        let deleted = 1;
        let failed = 0;
        state.processedKeys.add(probe.id);
        if (b && b.onItemResult) b.onItemResult(probe.id, probe.author || '', 'deleted', '');

        const rest = queue.slice(1);
        const batchSize = 3;
        for (let i = 0; i < rest.length && !state.stop; i += batchSize) {
          if (state.paused) {
            await waitWhilePaused();
            if (state.stop) break;
          }
          const safety = detectSafety();
          if (safety) {
            state.paused = true;
            if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
            await waitWhilePaused();
            if (state.stop) break;
          }

          const chunk = rest.slice(i, i + batchSize);
          step((round > 1 ? '[Putaran ' + round + '] ' : '') + 'Hyper-Speed: menghapus ' + chunk.length + ' video...');

          const results = await Promise.all(chunk.map(async (item) => {
            if (b && b.onActiveRemoving) b.onActiveRemoving(item.id, item.author || '');
            let r = await replayDeleteViaApi(item.id);
            if (r === 'throttled' && !state.stop) {
              await sleep(1400);
              r = await replayDeleteViaApi(item.id);
            }
            return { item, r };
          }));

          let sawThrottle = false;
          for (const { item, r } of results) {
            state.processedKeys.add(item.id);
            if (r === 'ok') {
              deleted++;
              if (b && b.onItemResult) b.onItemResult(item.id, item.author || '', 'deleted', '');
            } else {
              if (r === 'throttled') sawThrottle = true;
              state.failedKeys.add(item.id);
              failed++;
              if (b && b.onItemResult) b.onItemResult(item.id, item.author || '', 'failed', 'Diulang otomatis di putaran berikutnya');
            }
          }

          if (sawThrottle && !state.stop) {
            await sleep(1500);
          } else if (i + batchSize < rest.length && !state.stop) {
            await sleep(110);
          }
        }

        return { ran: true, deleted, failed };
      }

      async function startDelete(settingsJson, roundNum, targetIdsJson) {
        const round = Number(roundNum) || 1;
        let targetSet = null;
        if (targetIdsJson) {
          try {
            const arr = JSON.parse(targetIdsJson);
            if (Array.isArray(arr) && arr.length > 0) {
              targetSet = new Set(arr.map((x) => String(x)));
            }
          } catch (e) {}
        }

        state.mode = 'deleting';
        state.stop = false;
        state.paused = false;
        state.processedKeys.clear();
        state.failedKeys.clear();
        state.apiHasMore = null;

        let deletedInPass = 0;
        let failedInPass = 0;

        try {
          if (round > 1) {
            step('Verifikasi server TikTok (Putaran ' + round + ')...');
          }
          const tabState = await ensureRepostTabReady(round > 1);
          if (tabState === 'EMPTY_NO_TAB') {
            state.mode = 'idle';
            const b = bridge();
            if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
            return;
          }
          if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
            await closeCinemaPlayer();
          }
          window.scrollTo({ top: 0, behavior: 'auto' });
          await sleep(200);

          const initialCards = extractDomRepostCards();
          registerItems(initialCards);

          // Check if fresh server reload confirmed 0 matching reposts!
          const remainingVisible = targetSet
            ? initialCards.filter((c) => targetSet.has(c.id))
            : initialCards;
          if (remainingVisible.length === 0 && (!targetSet || round > 1)) {
            const bodyTxt = norm(document.body && document.body.textContent);
            if (initialCards.length === 0 || EMPTY_KW.some((k) => bodyTxt.includes(k))) {
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }
          }

          // If we already calibrated Hyper-Speed API from an earlier round, engage it immediately!
          if (state.deleteApiTemplate && state.apiReplaySupported === true) {
            const apiRes = await runHyperSpeedApiSweep(targetSet, round);
            deletedInPass += apiRes.deleted;
            failedInPass += apiRes.failed;
          }

          // Continuous In-Modal Cinema Mode Sweep (also captures API template on Click #1!)
          let cinemaOpenKey = null;
          let savedScrollY = window.scrollY;

          while (!state.stop) {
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

            let curId = null;
            let curAuthor = '';

            // If Cinema Mode is already open and on a valid unprocessed target, stay inside (0 close/reopen!)
            if (cinemaOpenKey && getCinemaRoot()) {
              const nextId = await advanceInsideCinemaMode(cinemaOpenKey);
              if (nextId && !state.processedKeys.has(nextId) && (!targetSet || targetSet.has(nextId))) {
                curId = nextId;
                const cached = state.scannedMap.get(nextId);
                curAuthor = (cached && cached.author) || '';
                cinemaOpenKey = nextId;
              } else {
                await closeCinemaPlayer();
                window.scrollTo({ top: savedScrollY, behavior: 'auto' });
                await sleep(70);
                cinemaOpenKey = null;
              }
            }

            if (!curId) {
              const nextCard = await findNextGridCard(targetSet);
              if (!nextCard) break;
              savedScrollY = window.scrollY;
              curId = nextCard.id;
              curAuthor = nextCard.author || '';
              const bStart = bridge();
              if (bStart && bStart.onActiveRemoving) bStart.onActiveRemoving(curId, curAuthor);
              step((round > 1 ? '[Putaran ' + round + '] ' : '') + 'Menghapus @' + (curAuthor || 'video') + '...');

              humanClick(nextCard.anchor);
              const opened = await waitFor(
                () => contentKey(location.href) === curId || getCinemaRow(curId) !== null || document.querySelector('[data-e2e="repost-action-tag"], [data-e2e="browse-close"]'),
                5000,
                55
              );
              if (!opened) {
                state.processedKeys.add(curId);
                state.failedKeys.add(curId);
                failedInPass++;
                const b = bridge();
                if (b && b.onItemResult) b.onItemResult(curId, curAuthor, 'failed', 'Player gagal terbuka');
                continue;
              }
              cinemaOpenKey = curId;
            } else {
              const bStart = bridge();
              if (bStart && bStart.onActiveRemoving) bStart.onActiveRemoving(curId, curAuthor);
              step((round > 1 ? '[Putaran ' + round + '] ' : '') + 'Menghapus @' + (curAuthor || 'video') + '...');
            }

            const res = await removeCurrentlyOpenCinemaItem(curId);
            if (res.status === 'safety' && res.safety) {
              state.paused = true;
              const b = bridge();
              if (b && b.onSafetyPause) b.onSafetyPause(res.safety.type, res.safety.message);
              await waitWhilePaused();
              if (state.stop) break;
              continue;
            }

            state.processedKeys.add(curId);
            if (res.status === 'failed') {
              state.failedKeys.add(curId);
              failedInPass++;
            } else {
              state.failedKeys.delete(curId);
              deletedInPass++;
            }

            const b = bridge();
            if (b && b.onItemResult) {
              b.onItemResult(curId, curAuthor, res.status, res.note || '');
            }

            if (state.stop) break;

            // Right after Click #1 captures TikTok's real delete API template, test & engage Hyper-Speed API!
            if (state.deleteApiTemplate && state.apiReplaySupported === null && res.status === 'deleted') {
              const apiRes = await runHyperSpeedApiSweep(targetSet, round);
              deletedInPass += apiRes.deleted;
              failedInPass += apiRes.failed;
              if (apiRes.ran) {
                cinemaOpenKey = null;
                break;
              }
            }
          }

          if (getCinemaRoot()) {
            await closeCinemaPlayer();
          }

          state.mode = 'idle';
          const b = bridge();
          if (state.stop) {
            if (b && b.onDeleteComplete) b.onDeleteComplete(true, false);
          } else if (b && b.onDeletePassFinished) {
            b.onDeletePassFinished(deletedInPass, failedInPass, round);
          } else if (b && b.onDeleteComplete) {
            b.onDeleteComplete(false, failedInPass === 0);
          }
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
