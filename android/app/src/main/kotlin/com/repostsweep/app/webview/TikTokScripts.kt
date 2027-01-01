package com.repostsweep.app.webview

/**
 * Unreel 1.0-trial — Streamlined Fast-Flow Engine:
 * 1. SCAN ONCE: reads all reposts once into `state.scannedMap` and stays ready on Reposts tab.
 * 2. NONSTOP FAST DELETE: skips redundant re-reads/tab checks; clicks immediately (35ms poll);
 *    auto-calibrates Hyper-Speed Direct API Replay (5 concurrent deletes/batch) right after
 *    Video #1; falls back to nonstop fast Cinema Mode without re-parsing DOM between videos.
 * 3. SINGLE FINAL CHECK: only checks TikTok's server ONCE at the very end (with 1 cleanup sweep
 *    if any leftovers remain) — never loops checking after every couple of videos!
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
        apiHasMore: null,
        lastApiDeleteOk: 0,
        lastApiDeleteError: 0,
        captureWindow: null,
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

      // Flexible parser: works even if href omits /@author/ (e.g. /video/740...)
      function parseVideoUrl(rawUrl) {
        if (!rawUrl) return null;
        const str = String(rawUrl);
        const idMatch = str.match(/\/(video|photo)\/(\d+)/i);
        if (!idMatch) return null;
        const authorMatch = str.match(/\/@([^/?#]+)/);
        const author = authorMatch ? authorMatch[1] : '';
        const type = idMatch[1].toLowerCase();
        const videoId = idMatch[2];
        const url = author
          ? ('https://www.tiktok.com/@' + author + '/' + type + '/' + videoId)
          : ('https://www.tiktok.com/' + type + '/' + videoId);
        return { author, type, videoId, url };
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

      function registerItems(list, emitToNative) {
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
        if (emitToNative !== false && addedOrUpdated.length > 0) {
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
            // Only emit live scan batches while scanning (don't flood UI during deletion)
            registerItems(mapped, state.mode === 'scanning');
          }
        } catch (e) {}
      }

      function maybeCaptureDeleteRequest(url, method, headers, bodyStr) {
        if (!url || window.__UNREEL_REPLAYING__) return;
        const urlStr = String(url);
        if (EXCLUDE_CAPTURE_RE.test(urlStr)) return;
        const combined = urlStr + ' ' + String(bodyStr || '');
        const upperMethod = String(method || 'GET').toUpperCase();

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
          log('info', 'API hapus tertangkap: ' + upperMethod + ' ' + new URL(urlStr, location.origin).pathname);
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

      // FIXED: Collect ALL video/photo links inside `[data-e2e="user-repost-item-list"]` (never stopping at 2!)
      function getRepostGridLinks() {
        const list = document.querySelector('[data-e2e="user-repost-item-list"]');
        const found = list
          ? list.querySelectorAll('a[href*="/video/"], a[href*="/photo/"]')
          : document.querySelectorAll('[data-e2e="user-repost-item"] a[href]');

        const links = [];
        const seen = new Set();
        for (const a of found) {
          const href = a.getAttribute('href') || '';
          if (!/\/(?:video|photo)\/\d+/i.test(href)) continue;
          const key = contentKey(href);
          if (!seen.has(key)) {
            seen.add(key);
            links.push(a);
          }
        }
        return links;
      }

      function scrollRepostContainerDown(px) {
        const delta = px || Math.max(980, Math.round(window.innerHeight * 1.25));
        window.scrollBy({ top: delta, behavior: 'auto' });
        const list = document.querySelector('[data-e2e="user-repost-item-list"]');
        let p = list && list.parentElement;
        while (p && p !== document.body && p !== document.documentElement) {
          if (p.scrollHeight > p.clientHeight + 20) {
            p.scrollTop += delta;
            break;
          }
          p = p.parentElement;
        }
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
        const poll = intervalMs || 40;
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
          await sleep(200);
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
          const slice = Math.min(160, rem);
          await sleep(slice);
          rem -= slice;
        }
        return true;
      }

      // Cinema Mode helpers (tags live directly inside `[aria-modal="true"]`, sibling to snap-row!)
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

      function singleMatch(root, sel) {
        const found = root.querySelectorAll(sel);
        if (found.length === 1) return found[0];
        for (const el of found) {
          if (isVisible(el)) return el;
        }
        return null;
      }

      function readCinemaRepostTags(key) {
        const root = getCinemaRoot();
        if (!root) return null;
        const row = getCinemaRow(key);
        if (!row && contentKey(location.href) !== key) return null;
        return {
          root,
          row,
          tag: singleMatch(root, '[data-e2e="repost-tag"]'),
          action: singleMatch(root, '[data-e2e="repost-action-tag"]')
        };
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
          const closed = await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href), 2800, 35);
          if (closed) return true;
        }
        document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
        await waitFor(() => !/\/(?:video|photo)\/\d+/i.test(location.href), 700, 45);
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
          throw new Error('NAVIGATING_PROFILE:' + acc.username);
        } else if (!expectedPath && !curPath.startsWith('/@')) {
          const navProfile = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a');
          if (navProfile) {
            humanClick(navProfile);
            await waitFor(() => (window.location.pathname || '').startsWith('/@'), 7000, 60);
          } else {
            throw new Error('Halaman profil belum terbuka. Ketuk ikon Browser lalu buka Profil kamu.');
          }
        }

        step('Membuka tab Repost...');
        let tab = await waitFor(() => findRepostTab(), 9000, 60);
        if (!tab) {
          if (allowMissingTabAsEmpty && !detectSafety()) return 'EMPTY_NO_TAB';
          throw new Error('Tab Repost tidak muncul di profil ini.');
        }

        if (!isRepostTabActive()) {
          for (let attempt = 0; attempt < 3; attempt++) {
            const freshTab = findRepostTab();
            if (!freshTab) break;
            humanClick(freshTab);
            await sleep(750);
            if (isRepostTabActive()) break;
          }
        }

        step('Memuat daftar repost...');
        const gridStart = Date.now();
        while (Date.now() - gridStart < 9500 && !state.stop) {
          if (getRepostGridLinks().length > 0) {
            await sleep(250);
            break;
          }
          const bodyTxt = norm(document.body && document.body.textContent);
          if (EMPTY_KW.some((k) => bodyTxt.includes(k))) break;
          await sleep(180);
        }
        return 'OK';
      }

      /* ==================== STEP 1: SCAN ONCE (FAST) ==================== */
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
          await sleep(200);

          registerItems(extractDomRepostCards(), true);
          step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

          let stale = 0;
          let lastH = document.documentElement.scrollHeight;

          while (!state.stop && stale < 4) {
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
            if (beforeSize === 0 && EMPTY_KW.some((k) => bodyTxt.includes(k))) break;

            const beforeY = window.scrollY;
            scrollRepostContainerDown();
            const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 60);

            const waitMs = atBottomNow ? (state.apiHasMore === true ? 900 : 550) : 300;
            const ok = await sleepSmart(waitMs);
            if (!ok) break;

            registerItems(extractDomRepostCards(), true);
            step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

            const newH = document.documentElement.scrollHeight;
            const movedDown = window.scrollY > beforeY + 10;
            if (state.scannedMap.size > beforeSize || newH > lastH + 20 || movedDown) {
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

      /* ==================== STEP 2: NONSTOP FAST DELETE (NO REDUNDANT RE-READS!) ==================== */

      async function deleteOneCardFast(anchor, key, author) {
        const savedScrollY = window.scrollY;
        const b = bridge();
        if (b && b.onActiveRemoving) b.onActiveRemoving(key, author);

        humanClick(anchor);
        const opened = await waitFor(
          () => (contentKey(location.href) === key && (getCinemaRow(key) !== null || getCinemaRoot() !== null)),
          4500,
          35
        );
        if (!opened) {
          await closeCinemaPlayer();
          return { status: 'failed', note: 'Player gagal terbuka' };
        }

        const safetyOpen = detectSafety();
        if (safetyOpen) return { status: 'safety', safety: safetyOpen };

        // Click `[data-e2e="repost-action-tag"]` on Cinema ROOT the instant it mounts (zero blind sleep!)
        const readyTags = await waitFor(() => {
          const t = readCinemaRepostTags(key);
          return (t && t.action) ? t : null;
        }, 2000, 35);

        if (readyTags && readyTags.action && !state.toggleClickedKeys.has(key)) {
          const dialogsBefore = new Set(document.querySelectorAll('[role="dialog"], [aria-modal="true"]'));
          state.toggleClickedKeys.add(key);

          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(readyTags.action);

          // Fast confirm (usually ~170ms!): disappears on root OR API status_code === 0
          let confirmed = false;
          const deadline = Date.now() + 2400;
          let confirmClicked = false;
          while (Date.now() < deadline && !state.stop) {
            await sleep(50);
            const cur = readCinemaRepostTags(key);
            if ((cur && !cur.tag && !cur.action) || state.lastApiDeleteOk >= clickTime) {
              confirmed = true;
              break;
            }
            if (!confirmClicked) {
              const confirmBtn = findConfirmDialogButton(dialogsBefore);
              if (confirmBtn) {
                confirmClicked = true;
                humanClick(confirmBtn);
              }
            }
          }

          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          return confirmed
            ? { status: 'deleted', note: '' }
            : { status: 'failed', note: 'Belum terkonfirmasi' };
        }

        // Fallback: Share menu -> Remove repost
        let legacyHit = findLegacyRemoveBtn(false);
        if (!legacyHit) {
          const share = await waitFor(() => findShareBtn(), 900, 45);
          if (share) {
            humanHover(share);
            legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 450, 45);
            if (!legacyHit) {
              humanClick(share);
              legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 950, 45);
            }
          }
        }

        if (legacyHit && legacyHit.el && !state.toggleClickedKeys.has(key)) {
          state.toggleClickedKeys.add(key);
          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(legacyHit.el);
          const apiOk = await waitFor(() => state.lastApiDeleteOk >= clickTime, 1200, 45);
          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          if (apiOk || legacyHit.explicit) return { status: 'deleted', note: '' };
          return { status: 'failed', note: 'Fallback belum terkonfirmasi' };
        }

        const diagRoot = getCinemaRoot();
        const diagTags = diagRoot ? diagRoot.querySelectorAll('[data-e2e*="repost"]').length : 0;
        log('warn', 'Tombol hapus tidak muncul pada @' + (author || key) + ' (modal=' + Boolean(diagRoot) + ', tags=' + diagTags + ')');
        await closeCinemaPlayer();
        window.scrollTo({ top: savedScrollY, behavior: 'auto' });
        return { status: 'failed', note: 'Tombol hapus tidak muncul' };
      }

      // HYPER-SPEED DIRECT API SWEEP: blasts ALL already-scanned IDs in batches of 5 (20-30 videos/sec!)
      async function runHyperSpeedApiSweep(targetSet) {
        if (!state.deleteApiTemplate || state.apiReplaySupported === false) {
          return { ran: false, deleted: 0, failed: 0 };
        }

        const queue = [];
        for (const [id, rec] of state.scannedMap.entries()) {
          if (state.processedKeys.has(id)) continue;
          if (targetSet && !targetSet.has(id)) continue;
          queue.push(rec);
        }
        if (queue.length === 0) return { ran: false, deleted: 0, failed: 0 };

        const probe = queue[0];
        const b = bridge();
        if (b && b.onActiveRemoving) b.onActiveRemoving(probe.id, probe.author || '');
        let probeRes = await replayDeleteViaApi(probe.id);
        if (probeRes === 'throttled') {
          await sleep(1000);
          probeRes = await replayDeleteViaApi(probe.id);
        }
        if (probeRes !== 'ok') {
          state.apiReplaySupported = false;
          return { ran: false, deleted: 0, failed: 0 };
        }

        state.apiReplaySupported = true;
        log('success', 'Mode Hyper-Speed aktif — menyapu ' + queue.length + ' repost sekaligus!');
        step('Menghapus super cepat...');

        let deleted = 1;
        let failed = 0;
        state.processedKeys.add(probe.id);
        if (b && b.onItemResult) b.onItemResult(probe.id, probe.author || '', 'deleted', '');

        const rest = queue.slice(1);
        const batchSize = 5;
        for (let i = 0; i < rest.length && !state.stop; i += batchSize) {
          if (state.paused) {
            await waitWhilePaused();
            if (state.stop) break;
          }
          const chunk = rest.slice(i, i + batchSize);
          step('Menghapus cepat (' + (deleted + chunk.length) + '/' + queue.length + ')...');

          const results = await Promise.all(chunk.map(async (item) => {
            if (b && b.onActiveRemoving) b.onActiveRemoving(item.id, item.author || '');
            let r = await replayDeleteViaApi(item.id);
            if (r === 'throttled' && !state.stop) {
              await sleep(1200);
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
              failed++;
              if (b && b.onItemResult) b.onItemResult(item.id, item.author || '', 'failed', 'Gagal di API');
            }
          }
          if (sawThrottle && !state.stop) await sleep(1200);
        }

        return { ran: true, deleted, failed };
      }

      // Fast nonstop grid anchor finder (NO re-parsing thumbnails/captions/registerItems between items!)
      async function findNextUnprocessedAnchor(targetSet) {
        const pick = () => {
          const links = getRepostGridLinks();
          for (const a of links) {
            const key = contentKey(a.getAttribute('href') || '');
            if (!key || state.processedKeys.has(key)) continue;
            if (targetSet && !targetSet.has(key)) continue;
            const parsed = parseVideoUrl(a.getAttribute('href') || '');
            const cached = state.scannedMap.get(key);
            return {
              anchor: a,
              id: key,
              author: (cached && cached.author) || (parsed && parsed.author) || ''
            };
          }
          return null;
        };

        let hit = pick();
        if (hit) return hit;

        let lastH = document.documentElement.scrollHeight;
        let bottomStagnant = 0;
        while (!state.stop) {
          const beforeY = window.scrollY;
          scrollRepostContainerDown();
          const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 60);
          await sleep(atBottomNow ? 550 : 220);
          hit = pick();
          if (hit) return hit;

          const newH = document.documentElement.scrollHeight;
          const moved = window.scrollY > beforeY + 10;
          if (newH > lastH + 20 || moved) {
            bottomStagnant = 0;
            lastH = newH;
          } else if (atBottomNow) {
            bottomStagnant++;
            if (bottomStagnant >= 4) break;
          }
        }
        return null;
      }

      /**
       * modePhase:
       * - 'sweep' (default): IMMEDIATE nonstop delete using already-scanned page (NO redundant reload/re-read!)
       * - 'final_check': SINGLE final verification check after full reload at the very end!
       */
      async function startDelete(settingsJson, modePhase, targetIdsJson) {
        const phase = modePhase || 'sweep';
        let targetSet = null;
        if (targetIdsJson) {
          try {
            const arr = JSON.parse(targetIdsJson);
            if (Array.isArray(arr) && arr.length > 0) targetSet = new Set(arr.map((x) => String(x)));
          } catch (e) {}
        }

        state.mode = 'deleting';
        state.stop = false;
        state.paused = false;
        state.processedKeys.clear();

        let deletedInPass = 0;
        let failedInPass = 0;

        try {
          if (phase === 'final_check') {
            step('Cek akhir di server TikTok...');
            const tabState = await ensureRepostTabReady(true);
            if (tabState === 'EMPTY_NO_TAB') {
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }
            if (/\/(?:video|photo)\/\d+/i.test(location.href)) await closeCinemaPlayer();
            const freshLinks = getRepostGridLinks();
            const remainingMatches = targetSet
              ? freshLinks.filter((a) => targetSet.has(contentKey(a.getAttribute('href') || '')))
              : freshLinks;

            // ZERO reposts left on TikTok's freshly reloaded server -> 100% CONFIRMED CLEAN!
            if (remainingMatches.length === 0) {
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }

            // Still some leftovers -> sweep ONLY those leftovers once right now!
            log('info', 'Cek akhir menemukan ' + remainingMatches.length + ' sisa — langsung disapu...');
            step('Menyapu ' + remainingMatches.length + ' sisa terakhir...');
            registerItems(extractDomRepostCards(), false);
          } else {
            // FAST START: If ALREADY on Reposts tab from Scan, start deleting IMMEDIATELY (<50ms)!
            if (!isRepostTabActive() || getRepostGridLinks().length === 0) {
              await ensureRepostTabReady(false);
            }
            if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
              await closeCinemaPlayer();
            }
          }

          // If Hyper-Speed API was already calibrated, blast ALL right away!
          if (state.deleteApiTemplate && state.apiReplaySupported === true) {
            const apiRes = await runHyperSpeedApiSweep(targetSet);
            deletedInPass += apiRes.deleted;
            failedInPass += apiRes.failed;
          }

          // Nonstop delete loop straight through the entire list!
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

            const next = await findNextUnprocessedAnchor(targetSet);
            if (!next) break;

            step('Menghapus @' + (next.author || 'video') + '...');
            const res = await deleteOneCardFast(next.anchor, next.id, next.author);

            if (res.status === 'safety' && res.safety) {
              state.paused = true;
              const b = bridge();
              if (b && b.onSafetyPause) b.onSafetyPause(res.safety.type, res.safety.message);
              await waitWhilePaused();
              if (state.stop) break;
              continue;
            }

            state.processedKeys.add(next.id);
            if (res.status === 'failed') {
              failedInPass++;
            } else {
              deletedInPass++;
            }

            const b = bridge();
            if (b && b.onItemResult) {
              b.onItemResult(next.id, next.author, res.status, res.note || '');
            }

            if (state.stop) break;

            // Immediately after Video #1 succeeds & captures TikTok's delete API, blast the rest at 20-30/sec!
            if (state.deleteApiTemplate && state.apiReplaySupported === null && res.status === 'deleted') {
              const apiRes = await runHyperSpeedApiSweep(targetSet);
              deletedInPass += apiRes.deleted;
              failedInPass += apiRes.failed;
              if (apiRes.ran) break;
            }
          }

          if (getCinemaRoot()) await closeCinemaPlayer();

          state.mode = 'idle';
          const b = bridge();
          if (state.stop) {
            if (b && b.onDeleteComplete) b.onDeleteComplete(true, false);
          } else if (b && b.onDeletePhaseDone) {
            b.onDeletePhaseDone(phase, deletedInPass, failedInPass);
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
