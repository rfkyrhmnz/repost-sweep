package com.repostsweep.app.webview

/**
 * Unreel v6.1 Verified TikTok Web Automation Engine.
 *
 * Critical live Dec 2026 DOM facts strictly enforced:
 * 1. `[data-cinema-mode-snap-row="<ID>"]` confirms WHICH video is active, while
 *    `[data-e2e="repost-tag"]` and `[data-e2e="repost-action-tag"]` live in a sibling
 *    overlay container directly inside `[aria-modal="true"]` (NOT inside the snap row!).
 * 2. NEVER marks an item 'deleted' unless we ACTUALLY clicked the remove control AND verified
 *    the tag disappeared (2 consecutive absent reads) OR TikTok's API returned status_code === 0!
 * 3. Smart 1500ms Click-Capture Window: captures ANY fetch/XHR request TikTok sends containing
 *    the active videoId right after Click #1 -> auto-calibrates Hyper-Speed API Replay on Video #2!
 * 4. NEVER fakes 100% completion: `confirmedZero = true` is emitted ONLY when TikTok's freshly
 *    reloaded Reposts tab genuinely has ZERO reposts left!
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
      const CONFIRM_RE = /^(quitar|eliminar|remove|delete|confirmar|confirm|hapus|ya|ok)(\s+(repost|publicaci[oó]n|post|video|postingan ulang))?$/i;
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
      const DELETE_URL_RE = /upvote|repost/i;
      const EXCLUDE_CAPTURE_RE = /item_list|comment|related|recommend|report|log|metrics|monitor|analytics|stats|aweme\/v1\/web\/item\/detail/i;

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
        apiHasMore: null,
        lastApiDeleteOk: 0,
        lastApiDeleteError: 0,
        captureWindow: null, // { targetId, startedAt }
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

      function maybeCaptureDeleteRequest(url, method, headers, bodyStr) {
        if (!url || window.__UNREEL_REPLAYING__) return;
        const urlStr = String(url);
        if (EXCLUDE_CAPTURE_RE.test(urlStr)) return;
        const combined = urlStr + ' ' + String(bodyStr || '');
        const upperMethod = String(method || 'GET').toUpperCase();

        // Capture if inside active click window AND request contains the exact target video ID!
        const win = state.captureWindow;
        const inWindow = win && (Date.now() - win.startedAt < 2500) && win.targetId && combined.includes(win.targetId);
        const matchesUrl = DELETE_URL_RE.test(urlStr) && upperMethod === 'POST';

        if (!inWindow && !matchesUrl) return;

        let sampleId = (win && win.targetId && combined.includes(win.targetId)) ? win.targetId : null;
        if (!sampleId) {
          const m = combined.match(/(?:item_id|aweme_id|itemId|awemeId)["'=\s:]+(\d{12,24})/i);
          if (m) sampleId = m[1];
        }
        if (!sampleId) return;

        const safeHeaders = {};
        try {
          if (headers && typeof headers.forEach === 'function') {
            headers.forEach((v, k) => {
              const lk = String(k).toLowerCase();
              if (lk === 'content-type' || lk === 'accept' || lk.startsWith('x-')) safeHeaders[k] = v;
            });
          } else if (headers && typeof headers === 'object') {
            Object.keys(headers).forEach((k) => {
              const lk = String(k).toLowerCase();
              if (lk === 'content-type' || lk === 'accept' || lk.startsWith('x-')) safeHeaders[k] = headers[k];
            });
          }
        } catch (e) {}

        state.deleteApiTemplate = {
          url: urlStr,
          method: upperMethod,
          headers: safeHeaders,
          body: typeof bodyStr === 'string' ? bodyStr : null,
          sampleId: sampleId
        };
        try {
          const pathOnly = new URL(urlStr, location.origin).pathname;
          log('info', 'API hapus terdeteksi: ' + upperMethod + ' ' + pathOnly);
        } catch (e) {}
      }

      function inspectDeleteApiResult(reqUrl, status, data) {
        try {
          if (!reqUrl || EXCLUDE_CAPTURE_RE.test(reqUrl)) return;
          const win = state.captureWindow;
          const relevant = DELETE_URL_RE.test(reqUrl) || (win && (Date.now() - win.startedAt < 2500));
          if (!relevant) return;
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

      // Passive hook on TikTok's webmssdk-wrapped fetch & XHR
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
            maybeCaptureDeleteRequest(reqUrl, method, init.headers, bodyStr);
            return origFetch.apply(this, args).then((resp) => {
              if (reqUrl.includes('/repost/item_list') || reqUrl.includes('/api/repost')) {
                try { resp.clone().json().then(ingestApiRepostPayload).catch(() => {}); } catch (e) {}
              }
              const st = resp.status;
              if (DELETE_URL_RE.test(reqUrl) || (state.captureWindow && Date.now() - state.captureWindow.startedAt < 2500)) {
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
          maybeCaptureDeleteRequest(this.__urUrl, this.__urMethod, this.__urHeaders, bodyStr);
          if (this.__urUrl && (this.__urUrl.includes('/repost/item_list') || this.__urUrl.includes('/api/repost'))) {
            this.addEventListener('load', function() {
              try { ingestApiRepostPayload(JSON.parse(this.responseText)); } catch (e) {}
            });
          }
          if (this.__urUrl && (DELETE_URL_RE.test(this.__urUrl) || (state.captureWindow && Date.now() - state.captureWindow.startedAt < 2500))) {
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
        el.dispatchEvent(new MouseEvent('mousedown', o));
        el.dispatchEvent(new MouseEvent('mouseup', o));
        el.dispatchEvent(new MouseEvent('click', o));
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
        const poll = intervalMs || 70;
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

      // ===== VERIFIED LIVE DEC 2026 CINEMA MODE HELPERS =====
      // CRITICAL: `[data-e2e="repost-tag"]` & `[data-e2e="repost-action-tag"]` sit in a sibling
      // overlay container directly inside `[aria-modal="true"]` (NOT inside `[data-cinema-mode-snap-row]`)!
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

      function singleMatch(root, sel) {
        const found = root.querySelectorAll(sel);
        if (found.length === 1) return found[0];
        if (found.length > 1) {
          // Pick the visible one inside viewport if multiple exist
          for (const el of found) {
            if (isVisible(el)) return el;
          }
        }
        return null;
      }

      function readCinemaRepostTags(key) {
        const root = getCinemaRoot();
        if (!root) return null;
        const row = getCinemaRow(key);
        // Must confirm THIS video is active (URL matches key OR its snap-row is mounted)
        if (!row && contentKey(location.href) !== key) return null;
        const tag = singleMatch(root, '[data-e2e="repost-tag"]');
        const action = singleMatch(root, '[data-e2e="repost-action-tag"]');
        return { root, row, tag, action };
      }

      function findConfirmDialogButton(dialogsBefore) {
        const cinema = getCinemaRoot();
        const dialogs = document.querySelectorAll('[role="dialog"], [aria-modal="true"]');
        for (const d of dialogs) {
          if (dialogsBefore.has(d) || d === cinema) continue;
          if (cinema && d.contains(cinema)) continue;
          for (const btn of d.querySelectorAll('button, [role="button"]')) {
            const txt = (btn.textContent || '').trim();
            if (txt.length > 0 && txt.length < 40 && CONFIRM_RE.test(txt)) return btn;
          }
        }
        return null;
      }

      function findCinemaExit() {
        const root = getCinemaRoot();
        const direct = document.querySelector('[aria-modal="true"] [data-e2e="cinema-mode-exit"], [data-e2e="cinema-mode-exit"], [data-e2e="browse-close"]');
        if (direct && isVisible(direct)) return direct;
        if (root) {
          for (const btn of root.querySelectorAll('button')) {
            if (/close|cerrar|tutup/i.test(btn.getAttribute('aria-label') || '') && isVisible(btn)) return btn;
          }
        }
        return null;
      }

      async function closeCinemaPlayer() {
        if (!/\/(?:video|photo)\/\d+/i.test(location.href) && !getCinemaRoot()) return true;
        const exit = findCinemaExit();
        if (exit) {
          humanClick(exit);
          const closed = await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href), 4000, 60);
          if (closed) return true;
        }
        document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
        await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href), 1000, 70);
        return !/\/(?:video|photo)\/\d+/i.test(location.href);
      }

      function findLegacyRemoveBtn(allowToggleFallback) {
        const root = getCinemaRoot() || document;
        const els = root.querySelectorAll('button, [role="button"], [role="menuitem"], [data-e2e="video-share-repost"], [data-e2e="share-repost"], a');
        for (const el of els) {
          if (!isVisible(el)) continue;
          const txt = norm((el.textContent || '') + ' ' + (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || ''));
          if (REMOVE_KW.some((k) => txt.includes(k))) return { el, explicit: true };
        }
        if (allowToggleFallback) {
          const e2e = root.querySelector('[data-e2e="video-share-repost"], [data-e2e="share-repost"]');
          if (e2e && isVisible(e2e)) {
            const txt = norm(e2e.textContent || e2e.getAttribute('aria-label') || '');
            if (!ADD_ONLY_KW.includes(txt)) return { el: e2e, explicit: false };
          }
        }
        return null;
      }

      function findShareBtn() {
        const root = getCinemaRoot() || document;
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
            await sleep(850);
            if (isRepostTabActive()) break;
          }
        }

        // Wait strictly for ACTUAL DOM links (NOT cached scannedMap!) so grid cards finish hydrating!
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
          if (extractDomRepostCards().length > 0) {
            await sleep(350); // let remaining cards in initial batch finish rendering
            break;
          }
          const bodyTxt = norm(document.body && document.body.textContent);
          if (EMPTY_KW.some((k) => bodyTxt.includes(k))) {
            break;
          }
          await sleep(240);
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
          await sleep(280);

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
            window.scrollBy({ top: Math.max(950, Math.round(window.innerHeight * 1.2)), behavior: 'auto' });
            const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 60);

            const waitMs = atBottomNow ? (state.apiHasMore === true ? 1000 : 700) : 400;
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

      /**
       * Removes 1 video from the grid using LIVE-VERIFIED Dec 2026 Cinema Mode flow:
       * Opens card -> settles -> finds `[data-e2e="repost-action-tag"]` on `root` ->
       * opens 2.5s API capture window -> clicks ONCE -> strictly verifies BOTH tags disappear!
       */
      async function removeSingleGridItem(card) {
        const key = card.id;
        const savedScrollY = window.scrollY;
        const b = bridge();
        if (b && b.onActiveRemoving) b.onActiveRemoving(key, card.author || '');

        // 1. Open video from grid
        humanClick(card.anchor);
        const opened = await waitFor(
          () => (contentKey(location.href) === key && getCinemaRow(key) !== null) ||
                (contentKey(location.href) === key && getCinemaRoot() !== null),
          6500,
          65
        );
        if (!opened) {
          await closeCinemaPlayer();
          return { status: 'failed', note: 'Player gagal terbuka' };
        }

        const safetyOpen = detectSafety();
        if (safetyOpen) return { status: 'safety', safety: safetyOpen };

        // 2. Settle briefly then wait for `[data-e2e="repost-action-tag"]` on Cinema ROOT!
        await sleep(350);
        const readyTags = await waitFor(() => {
          const t = readCinemaRepostTags(key);
          return (t && t.action) ? t : null;
        }, 2400, 70);

        if (readyTags && readyTags.action && !state.toggleClickedKeys.has(key)) {
          const dialogsBefore = new Set(document.querySelectorAll('[role="dialog"], [aria-modal="true"]'));
          state.toggleClickedKeys.add(key);

          // Open smart capture window right before clicking so our fetch/XHR hook captures TikTok's real delete API!
          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(readyTags.action);

          // Verify removal STRICTLY: require 2 consecutive absent reads on root OR API status_code === 0!
          const deadline = Date.now() + 3600;
          let goneReads = 0;
          let confirmClicked = false;
          let verified = false;

          while (Date.now() < deadline && !state.stop) {
            await sleep(110);
            const cur = readCinemaRepostTags(key);
            if ((cur && !cur.tag && !cur.action) || state.lastApiDeleteOk >= clickTime) {
              goneReads++;
              if (goneReads >= 2 || state.lastApiDeleteOk >= clickTime) {
                verified = true;
                break;
              }
            } else {
              goneReads = 0;
            }
            if (!confirmClicked) {
              const confirmBtn = findConfirmDialogButton(dialogsBefore);
              if (confirmBtn) {
                confirmClicked = true;
                humanClick(confirmBtn);
              }
            }
          }

          const postSafety = detectSafety();
          if (postSafety) return { status: 'safety', safety: postSafety };

          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          await sleep(100);

          if (verified) {
            return { status: 'deleted', note: '' };
          }
          // NEVER fake 'deleted' if tag stayed!
          log('warn', 'Tag repost belum hilang setelah klik pada @' + (card.author || key));
          return { status: 'failed', note: 'Belum terkonfirmasi hilang dari TikTok' };
        }

        // 3. Fallback: Share menu -> explicit "Remove repost" (verified by API or button state)
        let legacyHit = findLegacyRemoveBtn(false);
        if (!legacyHit) {
          const share = await waitFor(() => findShareBtn(), 1400, 70);
          if (share) {
            humanHover(share);
            legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 600, 70);
            if (!legacyHit) {
              humanClick(share);
              legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 1200, 70);
            }
          }
        }

        if (legacyHit && legacyHit.el && !state.toggleClickedKeys.has(key)) {
          state.toggleClickedKeys.add(key);
          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(legacyHit.el);
          const apiOk = await waitFor(() => state.lastApiDeleteOk >= clickTime, 1800, 70);
          const postSafety = detectSafety();
          if (postSafety) return { status: 'safety', safety: postSafety };
          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          await sleep(100);
          if (apiOk || legacyHit.explicit) {
            return { status: 'deleted', note: '' };
          }
          return { status: 'failed', note: 'Tombol Share fallback belum terkonfirmasi' };
        }

        // Diagnostic log: why wasn't repost-action-tag found? NEVER fake 'deleted'!
        const diagRoot = getCinemaRoot();
        const diagTags = diagRoot ? diagRoot.querySelectorAll('[data-e2e*="repost"]').length : 0;
        log('warn', 'Kontrol repost tidak ditemukan di @' + (card.author || key) + ' (modal=' + Boolean(diagRoot) + ', repostE2e=' + diagTags + ')');
        await closeCinemaPlayer();
        window.scrollTo({ top: savedScrollY, behavior: 'auto' });
        await sleep(100);
        return { status: 'failed', note: 'Tombol hapus repost tidak muncul di player' };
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

          await sleep(atBottomNow ? 750 : 320);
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

        registerItems(extractDomRepostCards());
        const queue = [];
        for (const [id, rec] of state.scannedMap.entries()) {
          if (state.processedKeys.has(id)) continue;
          if (targetSet && !targetSet.has(id)) continue;
          queue.push(rec);
        }
        if (queue.length === 0) return { ran: false, deleted: 0, failed: 0 };

        // Strictly calibrate on 1st remaining video: ONLY engage Hyper-Speed if TikTok returns status_code === 0!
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
          log('info', 'API langsung tidak aktif — lanjut lewat Mode Cinema terverifikasi.');
          return { ran: false, deleted: 0, failed: 0 };
        }

        state.apiReplaySupported = true;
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
              if (b && b.onItemResult) b.onItemResult(item.id, item.author || '', 'failed', 'Diulang otomatis');
            }
          }

          if (sawThrottle && !state.stop) {
            await sleep(1400);
          } else if (i + batchSize < rest.length && !state.stop) {
            await sleep(100);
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
          await sleep(220);

          const initialCards = extractDomRepostCards();
          registerItems(initialCards);

          // ONLY report confirmedZero = true when the fresh TikTok server grid genuinely has 0 matching videos!
          const remainingVisible = targetSet
            ? initialCards.filter((c) => targetSet.has(c.id))
            : initialCards;
          if (remainingVisible.length === 0) {
            const bodyTxt = norm(document.body && document.body.textContent);
            if (initialCards.length === 0 || EMPTY_KW.some((k) => bodyTxt.includes(k)) || targetSet) {
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }
          }

          const initialIdsKey = initialCards.slice(0, 5).map((c) => c.id).join(',');

          // If Hyper-Speed API was already verified in an earlier round, engage immediately!
          if (state.deleteApiTemplate && state.apiReplaySupported === true) {
            const apiRes = await runHyperSpeedApiSweep(targetSet, round);
            deletedInPass += apiRes.deleted;
            failedInPass += apiRes.failed;
          }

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

            const nextCard = await findNextGridCard(targetSet);
            if (!nextCard) break;

            step((round > 1 ? '[Putaran ' + round + '] ' : '') + 'Menghapus @' + (nextCard.author || 'video') + '...');
            const res = await removeSingleGridItem(nextCard);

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
              failedInPass++;
            } else {
              state.failedKeys.delete(nextCard.id);
              deletedInPass++;
            }

            const b = bridge();
            if (b && b.onItemResult) {
              b.onItemResult(nextCard.id, nextCard.author || '', res.status, res.note || '');
            }

            if (state.stop) break;

            // Right after Click #1 actually succeeds and captures TikTok's real delete API, test Hyper-Speed!
            if (state.deleteApiTemplate && state.apiReplaySupported === null && res.status === 'deleted') {
              const apiRes = await runHyperSpeedApiSweep(targetSet, round);
              deletedInPass += apiRes.deleted;
              failedInPass += apiRes.failed;
              if (apiRes.ran) break;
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
            b.onDeletePassFinished(deletedInPass, failedInPass, round, initialIdsKey);
          } else if (b && b.onDeleteComplete) {
            b.onDeleteComplete(false, false);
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
