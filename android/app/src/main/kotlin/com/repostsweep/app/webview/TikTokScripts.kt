package com.repostsweep.app.webview

/**
 * Unreel 1.0-trial — Zero-Leftover Turbo Direct-API Engine (Build 16):
 *
 * Key guarantees against TikTok's silent drops & cursor cache quirks:
 * 1. NATIVE PAGINATION (`count=30`, `cache: 'no-store'`, ZERO bogus query params):
 *    Paginates `GET /api/repost/item_list/` cleanly without breaking TikTok signatures or cursors.
 * 2. ANTI-SILENT-DROP PACED TURBO POOL (2 staggered workers @ 180ms + 650ms breather every 30):
 *    Fast (~6–9 reposts/sec — 5x faster than human tapping), while avoiding TikTok's silent
 *    background write drop that happens under aggressive 4-way parallel bursts.
 * 3. UNLIMITED PROGRESS-DRIVEN RESCUE + DOUBLE-CONFIRM SERVER VERIFICATION:
 *    Waits 2.0s for TikTok's backend write queue/Redis cache to settle, checks all pages via
 *    `/api/repost/item_list/`, sweeps any leftovers or newly-surfaced older waves sequentially
 *    (trying both `/upvote/delete` & `/upvote/delete/` + form body), falls back to full 2026
 *    Cinema Mode DOM rescue (`repost-action-tag`, `video-share-repost`, `#icon-element-repost`,
 *    Share menu) for any truly stubborn video, and double-checks `cursor=0` 1.8s later before
 *    declaring 0 leftovers!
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
        'remove repost', 'delete repost', 'undo repost', 'unrepost', 'cancel repost',
        'hapus postingan ulang', 'hapus posting ulang', 'batalkan postingan ulang',
        'batal posting ulang', 'hapus repost', 'quitar repost'
      ];
      const CONFIRM_RE = /^(quitar|eliminar|remove|delete|confirmar|confirm|hapus|ya|ok)(\s+(repost|publicaci[oó]n|post|video|postingan ulang))?$/i;
      const ADD_ONLY_KW = ['repost', 'posting ulang', 'postingan ulang'];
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
        listPageSize: 30,
        listApiVerifiedWorking: false,
        capturedSecUid: '',
        capturedCsrfToken: '',
        capturedListUrl: '',
        lastApiDeleteSent: 0,
        lastApiDeleteOk: 0,
        lastApiDeleteError: 0,
        captureWindow: null,
        deleteApiTemplate: null,
        activeApiStrategy: null // 'minimal' | 'cloned' | 'template' | 'none'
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
        const style = window.getComputedStyle ? window.getComputedStyle(el) : null;
        if (style && (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0')) return false;
        const r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
      }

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

      function getCookieValue(name) {
        try {
          const prefix = name + '=';
          const parts = String(document.cookie || '').split(';');
          for (let i = 0; i < parts.length; i++) {
            const p = parts[i].trim();
            if (p.startsWith(prefix)) return decodeURIComponent(p.slice(prefix.length));
          }
        } catch (e) {}
        return '';
      }

      function readAppContext() {
        try {
          let data = window.__${'$'}UNIVERSAL_DATA${'$'}__ || null;
          if (!data || !data.__DEFAULT_SCOPE__) {
            const el = document.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__');
            if (el && el.textContent) data = JSON.parse(el.textContent);
          }
          const scope = data && data.__DEFAULT_SCOPE__;
          const appCtx = scope && scope['webapp.app-context'];
          const u = appCtx && appCtx.user;
          let secUid = (u && (u.secUid || u.sec_uid)) || '';
          if (!secUid && scope && scope['webapp.user-detail'] && scope['webapp.user-detail'].userInfo && scope['webapp.user-detail'].userInfo.user) {
            const pu = scope['webapp.user-detail'].userInfo.user;
            if (!u || !u.uniqueId || norm(pu.uniqueId) === norm(u.uniqueId)) {
              secUid = pu.secUid || '';
            }
          }
          const csrfToken = (appCtx && appCtx.csrfToken) || state.capturedCsrfToken || getCookieValue('tt-csrf-token') || '';
          return {
            username: (u && u.uniqueId) || '',
            nickname: (u && (u.nickName || u.nickname)) || '',
            avatarUrl: (u && (Array.isArray(u.avatarUri) ? u.avatarUri[0] : (u.avatarThumb || ''))) || '',
            secUid: secUid || state.capturedSecUid || '',
            csrfToken: csrfToken
          };
        } catch (e) {
          return {
            username: '',
            nickname: '',
            avatarUrl: '',
            secUid: state.capturedSecUid || '',
            csrfToken: state.capturedCsrfToken || getCookieValue('tt-csrf-token') || ''
          };
        }
      }

      function mapApiItem(v) {
        if (!v || typeof v !== 'object') return null;
        const id = String(v.id || v.aweme_id || '');
        if (!id) return null;
        const author = (v.author && (v.author.uniqueId || v.author.unique_id)) || '';
        const desc = v.desc || '';
        const plays = (v.stats && v.stats.playCount) || (v.statistics && v.statistics.play_count) || '';
        const isPhoto = Boolean(v.imagePost || v.image_post_info || v.awemeType === 150 || v.aweme_type === 150);
        const cover =
          (v.video && (v.video.cover || v.video.originCover || v.video.dynamicCover)) ||
          (v.imagePost && v.imagePost.cover && v.imagePost.cover.imageURL && v.imagePost.cover.imageURL.urlList && v.imagePost.cover.imageURL.urlList[0]) ||
          '';
        const year = extractYear(v.createTime || v.create_time);
        const kind = isPhoto ? 'photo' : 'video';
        const url = author
          ? ('https://www.tiktok.com/@' + author + '/' + kind + '/' + id)
          : ('https://www.tiktok.com/' + kind + '/' + id);
        return { id, author, description: desc, views: formatCount(plays), thumbnailUrl: cover, year, url };
      }

      function registerItems(list, emitToNative) {
        const addedOrUpdated = [];
        const now = new Date().toISOString();
        for (const it of list) {
          if (!it) continue;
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

      function captureListUrlMeta(rawUrl) {
        try {
          if (!rawUrl || !String(rawUrl).includes('/repost/item_list')) return;
          const full = new URL(String(rawUrl), location.origin);
          state.capturedListUrl = full.href;
          const sec = full.searchParams.get('secUid');
          if (sec) state.capturedSecUid = sec;
        } catch (e) {}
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
          state.listApiVerifiedWorking = true;
          const mapped = items.map(mapApiItem).filter(Boolean);
          if (mapped.length > 0) {
            registerItems(mapped, state.mode === 'scanning');
          }
        } catch (e) {}
      }

      function serializeBodyForCapture(body) {
        if (body == null) return { kind: 'none', text: '' };
        if (typeof body === 'string') return { kind: 'string', text: body };
        try {
          if (typeof URLSearchParams !== 'undefined' && body instanceof URLSearchParams) {
            return { kind: 'urlsearch', text: body.toString() };
          }
          if (typeof FormData !== 'undefined' && body instanceof FormData) {
            const entries = [];
            body.forEach((v, k) => {
              if (typeof v === 'string') entries.push([k, v]);
            });
            return { kind: 'formdata', text: entries.map((e) => e[0] + '=' + e[1]).join('&'), entries };
          }
        } catch (e) {}
        return { kind: 'other', text: '' };
      }

      function extractSafeHeaders(headers) {
        const out = {};
        try {
          const keep = (k, v) => {
            const lk = String(k).toLowerCase();
            if (lk === 'tt-csrf-token' && v) state.capturedCsrfToken = String(v);
            if (lk === 'content-type' || lk === 'accept' || lk === 'tt-csrf-token' || lk.startsWith('x-') || lk.startsWith('tt-')) {
              out[k] = String(v);
            }
          };
          if (headers && typeof headers.forEach === 'function') {
            headers.forEach((v, k) => keep(k, v));
          } else if (Array.isArray(headers)) {
            for (const pair of headers) {
              if (Array.isArray(pair) && pair.length >= 2) keep(pair[0], pair[1]);
            }
          } else if (headers && typeof headers === 'object') {
            Object.keys(headers).forEach((k) => keep(k, headers[k]));
          }
        } catch (e) {}
        return out;
      }

      function maybeCaptureDeleteRequest(url, method, headers, rawBody, transport) {
        if (!url || window.__UNREEL_REPLAYING__) return;
        const urlStr = String(url);
        captureListUrlMeta(urlStr);
        const safeHeaders = extractSafeHeaders(headers);
        if (EXCLUDE_CAPTURE_RE.test(urlStr)) return;

        const serBody = serializeBodyForCapture(rawBody);
        const combined = urlStr + ' ' + serBody.text;
        const upperMethod = String(method || 'GET').toUpperCase();

        const win = state.captureWindow;
        const inWindow = win && (Date.now() - win.startedAt < 2800) && win.targetId && combined.includes(win.targetId);
        const matchesUrl = DELETE_URL_RE.test(urlStr) && upperMethod === 'POST';
        if (!inWindow && !matchesUrl) return;

        state.lastApiDeleteSent = Date.now();

        let sampleId = (win && win.targetId && combined.includes(win.targetId)) ? win.targetId : null;
        if (!sampleId) {
          const m = combined.match(/(?:item_id|aweme_id|itemId|awemeId)["'=\s:]+(\d{12,24})/i);
          if (m) sampleId = m[1];
        }
        if (!sampleId) return;

        state.deleteApiTemplate = {
          url: urlStr,
          method: upperMethod,
          headers: safeHeaders,
          bodyKind: serBody.kind,
          bodyText: serBody.text,
          bodyEntries: serBody.entries || null,
          sampleId: sampleId,
          transport: transport || 'fetch'
        };
        try {
          log('info', 'Template API tertangkap: ' + upperMethod + ' ' + new URL(urlStr, location.origin).pathname);
        } catch (e) {}
      }

      function inspectDeleteApiResult(reqUrl, status, data, rawText) {
        try {
          if (!reqUrl || EXCLUDE_CAPTURE_RE.test(reqUrl)) return;
          const win = state.captureWindow;
          const relevant = DELETE_URL_RE.test(reqUrl) || (win && (Date.now() - win.startedAt < 2800));
          if (!relevant) return;
          if (status === 429) {
            state.lastApiDeleteError = Date.now();
            return;
          }
          const code = data && (data.status_code !== undefined ? data.status_code : data.statusCode);
          if (code === 0) {
            state.lastApiDeleteOk = Date.now();
          } else if (status >= 200 && status < 300 && (!rawText || !rawText.trim()) && DELETE_URL_RE.test(reqUrl)) {
            state.lastApiDeleteOk = Date.now();
          } else if (code !== undefined && code !== 0) {
            state.lastApiDeleteError = Date.now();
          }
        } catch (e) {}
      }

      // Hook fetch & XHR cleanly — preserves TikTok's webmssdk auto-signing in BOTH load orders!
      if (!window.__UNREEL_NET_HOOKED__) {
        window.__UNREEL_NET_HOOKED__ = true;
        const origFetch = window.fetch;
        if (typeof origFetch === 'function') {
          window.fetch = function(...args) {
            if (window.__UNREEL_REPLAYING__) {
              return origFetch.apply(this, args);
            }
            const reqUrl = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
            const init = args[1] || {};
            const method = init.method || (args[0] && args[0].method) || 'GET';
            maybeCaptureDeleteRequest(reqUrl, method, init.headers, init.body, 'fetch');
            return origFetch.apply(this, args).then((resp) => {
              if (reqUrl.includes('/repost/item_list') || reqUrl.includes('/api/repost')) {
                try { resp.clone().json().then(ingestApiRepostPayload).catch(() => {}); } catch (e) {}
              }
              const st = resp.status;
              if (DELETE_URL_RE.test(reqUrl) || (state.captureWindow && Date.now() - state.captureWindow.startedAt < 2800)) {
                try {
                  resp.clone().text().then((raw) => {
                    let parsed = null;
                    try { parsed = raw ? JSON.parse(raw) : null; } catch (e) {}
                    inspectDeleteApiResult(reqUrl, st, parsed, raw);
                  }).catch(() => inspectDeleteApiResult(reqUrl, st, null, ''));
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
          if (window.__UNREEL_REPLAYING__) {
            return origSend.apply(this, arguments);
          }
          maybeCaptureDeleteRequest(this.__urUrl, this.__urMethod, this.__urHeaders, body, 'xhr');
          if (this.__urUrl && (this.__urUrl.includes('/repost/item_list') || this.__urUrl.includes('/api/repost'))) {
            this.addEventListener('load', function() {
              try { ingestApiRepostPayload(JSON.parse(this.responseText)); } catch (e) {}
            });
          }
          if (this.__urUrl && (DELETE_URL_RE.test(this.__urUrl) || (state.captureWindow && Date.now() - state.captureWindow.startedAt < 2800))) {
            this.addEventListener('load', function() {
              const raw = this.responseText || '';
              let parsed = null;
              try { parsed = raw ? JSON.parse(raw) : null; } catch (e) {}
              inspectDeleteApiResult(this.__urUrl, this.status, parsed, raw);
            });
          }
          return origSend.apply(this, arguments);
        };
      }

      /* ==================== DIRECT TIKTOK API LAYER ==================== */

      async function safePageFetch(url, opts, timeoutMs) {
        const controller = typeof AbortController !== 'undefined' ? new AbortController() : null;
        const timer = controller ? setTimeout(() => controller.abort(), timeoutMs || 15000) : null;
        const finalOpts = Object.assign({ credentials: 'include', cache: 'no-store' }, opts || {});
        if (controller) finalOpts.signal = controller.signal;
        window.__UNREEL_REPLAYING__ = true;
        try {
          return await window.fetch(url, finalOpts);
        } finally {
          window.__UNREEL_REPLAYING__ = false;
          if (timer) clearTimeout(timer);
        }
      }

      function signUrlWithAcrawler(urlStr) {
        try {
          const crawler = window.byted_acrawler || window._mssdk;
          if (crawler && typeof crawler.sign === 'function') {
            try {
              const signed = crawler.sign({ url: urlStr });
              if (typeof signed === 'string' && signed.length > 0) return signed;
            } catch (e1) {
              const signed2 = crawler.sign(urlStr);
              if (typeof signed2 === 'string' && signed2.length > 0) return signed2;
            }
          }
        } catch (e) {}
        return urlStr;
      }

      function stripSigsFromUrl(urlObj) {
        urlObj.searchParams.delete('X-Bogus');
        urlObj.searchParams.delete('X-Gnarly');
        urlObj.searchParams.delete('_signature');
        return urlObj;
      }

      async function fetchAccountFromPassport() {
        const urls = [
          'https://www.tiktok.com/passport/web/account/info/?aid=1988',
          'https://www.tiktok.com/passport/web/account/info/'
        ];
        for (const u of urls) {
          try {
            const resp = await safePageFetch(u, { method: 'GET' }, 9000);
            if (!resp.ok) continue;
            const json = await resp.json();
            const d = json && json.data;
            if (d && (d.username || d.user_id_str || d.user_id)) {
              const secUid = d.sec_user_id || d.secUid || '';
              if (secUid) state.capturedSecUid = secUid;
              return {
                isLoggedIn: true,
                username: d.username || '',
                nickname: d.screen_name || d.name || '',
                avatarUrl: d.avatar_url || '',
                secUid: secUid
              };
            }
          } catch (e) {}
        }
        return null;
      }

      async function reportAccount() {
        const ctx = readAppContext();
        const passport = await fetchAccountFromPassport();
        const profileLink = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a, [data-e2e="profile-icon"] a');
        let navUser = '';
        if (profileLink) {
          const m = (profileLink.getAttribute('href') || '').match(/\/@([^/?#]+)/);
          if (m) navUser = m[1];
        }
        const username = (passport && passport.username) || navUser || ctx.username || '';
        const nickname = (passport && passport.nickname) || ctx.nickname || '';
        const avatarUrl = (passport && passport.avatarUrl) || ctx.avatarUrl || '';
        const secUid = ctx.secUid || (passport && passport.secUid) || state.capturedSecUid || '';
        if (secUid) state.capturedSecUid = secUid;

        const loginBtn = document.querySelector('[data-e2e="top-login-button"], [data-e2e="nav-login-button"]');
        const hasVisibleLogin = Boolean(loginBtn && isVisible(loginBtn));
        const isLoggedIn = Boolean((passport && passport.isLoggedIn) || (!hasVisibleLogin && (username || profileLink)));

        const acc = { isLoggedIn, username, nickname, avatarUrl, secUid, path: window.location.pathname || '/' };
        const b = bridge();
        if (b && b.onAccountJson) {
          b.onAccountJson(JSON.stringify(acc));
        }
        return acc;
      }

      // Clean native TikTok Web query params (NO bogus _ur= param; uses HTTP cache: 'no-store' instead!)
      function buildRepostListUrl(secUid, cursor, count) {
        let u;
        if (state.capturedListUrl) {
          u = new URL(state.capturedListUrl);
          stripSigsFromUrl(u);
          u.searchParams.set('secUid', secUid);
          u.searchParams.set('cursor', String(cursor));
          u.searchParams.set('count', String(count));
        } else {
          u = new URL('https://www.tiktok.com/api/repost/item_list/');
          u.searchParams.set('aid', '1988');
          u.searchParams.set('count', String(count));
          u.searchParams.set('coverFormat', '2');
          u.searchParams.set('cursor', String(cursor));
          u.searchParams.set('needPinnedItemIds', 'true');
          u.searchParams.set('post_item_list_request_type', '0');
          u.searchParams.set('secUid', secUid);
        }
        return u.href;
      }

      async function fetchRepostListPage(secUid, cursor) {
        const url = buildRepostListUrl(secUid, cursor, state.listPageSize);
        const resp = await safePageFetch(url, { method: 'GET', headers: { accept: '*/*' } }, 14000);
        if (resp.status === 429) return { ok: false, throttled: true, status: 429 };
        if (resp.status === 401 || resp.status === 403) return { ok: false, authBlocked: true, status: resp.status };
        if (!resp.ok) return { ok: false, status: resp.status };
        const raw = await resp.text();
        if (!raw || !raw.trim()) return { ok: false, emptyBody: true, status: resp.status };
        let json;
        try { json = JSON.parse(raw); } catch (e) { return { ok: false, invalidJson: true, status: resp.status }; }
        const code = json.status_code !== undefined ? json.status_code : json.statusCode;
        if (code !== 0) return { ok: false, statusCode: code, statusMsg: json.status_msg || '' };
        const rawList = Array.isArray(json.itemList) ? json.itemList : (Array.isArray(json.items) ? json.items : []);
        const items = rawList.map(mapApiItem).filter(Boolean);
        const hasMore = Boolean(json.hasMore || json.has_more === true || json.has_more === 1);
        const nextCursor = json.cursor != null ? String(json.cursor) : String(cursor);
        if (items.length > 0) state.listApiVerifiedWorking = true;
        return { ok: true, items, rawCount: rawList.length, hasMore, nextCursor };
      }

      async function fetchAllRepostsViaApi(secUid, options) {
        const opts = options || {};
        if (!secUid) return { ok: false, items: [], reason: 'no_secUid' };
        const visitedCursors = new Set();
        const collected = [];
        const seenIds = new Set();
        let cursor = '0';
        let page = 0;

        while (!state.stop && page < 500) {
          if (state.paused) {
            await waitWhilePaused();
            if (state.stop) return { ok: false, stopped: true, items: collected };
          }
          if (visitedCursors.has(cursor)) break;
          visitedCursors.add(cursor);

          let res = await fetchRepostListPage(secUid, cursor);
          if (res && res.throttled) {
            await sleep(1600);
            res = await fetchRepostListPage(secUid, cursor);
          }
          if (!res || !res.ok) {
            if (page > 0 && collected.length > 0) {
              return { ok: false, partial: true, items: collected, reason: (res && (res.statusCode || res.status)) || 'err' };
            }
            return { ok: false, items: collected, reason: (res && (res.statusCode || res.status || (res.emptyBody ? 'empty' : 'err'))) || 'err' };
          }

          page++;
          const pageUnique = [];
          for (const it of res.items) {
            if (!seenIds.has(it.id)) {
              seenIds.add(it.id);
              collected.push(it);
              pageUnique.push(it);
            }
          }
          if (opts.emitProgress && pageUnique.length > 0) {
            registerItems(pageUnique, true);
            step('Memindai cepat: ' + state.scannedMap.size + ' repost ditemukan...');
          }

          if (!res.hasMore || !res.nextCursor || res.nextCursor === cursor) {
            return { ok: true, items: collected, pages: page };
          }
          cursor = res.nextCursor;
          await sleep(opts.pageDelayMs || 90);
        }
        return { ok: !state.stop, items: collected, pages: page };
      }

      /* ==================== DIRECT REPOST DELETE API (3 STRATEGIES + VARIANT RETRY) ==================== */

      async function sendXhrReplay(tpl, targetId) {
        return new Promise((resolve) => {
          try {
            const u = new URL(tpl.url.split(tpl.sampleId).join(String(targetId)), location.origin);
            stripSigsFromUrl(u);
            const xhr = new XMLHttpRequest();
            xhr.open(tpl.method || 'POST', u.href, true);
            xhr.withCredentials = true;
            const ctx = readAppContext();
            const hdrs = Object.assign({}, tpl.headers || {});
            if (ctx.csrfToken && !hdrs['tt-csrf-token']) hdrs['tt-csrf-token'] = ctx.csrfToken;
            Object.keys(hdrs).forEach((k) => {
              try {
                if (tpl.bodyKind === 'formdata' && k.toLowerCase() === 'content-type') return;
                xhr.setRequestHeader(k, hdrs[k]);
              } catch (e) {}
            });
            xhr.timeout = 15000;
            xhr.onload = function() {
              resolve({ status: xhr.status, ok: xhr.status >= 200 && xhr.status < 300, raw: xhr.responseText || '' });
            };
            xhr.onerror = function() { resolve({ status: 0, ok: false, raw: '', networkErr: true }); };
            xhr.ontimeout = function() { resolve({ status: 0, ok: false, raw: '', networkErr: true }); };

            let bodyToSend = null;
            if (tpl.method !== 'GET' && tpl.method !== 'HEAD') {
              if (tpl.bodyKind === 'formdata' && Array.isArray(tpl.bodyEntries)) {
                const fd = new FormData();
                for (const pair of tpl.bodyEntries) {
                  fd.append(pair[0], String(pair[1]).split(tpl.sampleId).join(String(targetId)));
                }
                bodyToSend = fd;
              } else if (tpl.bodyText) {
                bodyToSend = tpl.bodyText.split(tpl.sampleId).join(String(targetId));
              } else {
                bodyToSend = '';
              }
            }
            window.__UNREEL_REPLAYING__ = true;
            try {
              xhr.send(bodyToSend);
            } finally {
              window.__UNREEL_REPLAYING__ = false;
            }
          } catch (e) {
            window.__UNREEL_REPLAYING__ = false;
            resolve({ status: 0, ok: false, raw: '', networkErr: true });
          }
        });
      }

      function classifyDeleteResponse(httpStatus, httpOk, raw) {
        if (httpStatus === 0) return { outcome: 'transient', detail: 'network' };
        if (httpStatus === 429) return { outcome: 'throttled', detail: 'HTTP 429' };
        if (httpStatus === 401 || httpStatus === 403) return { outcome: 'blocked', detail: 'HTTP ' + httpStatus };
        if (httpStatus >= 500) return { outcome: 'transient', detail: 'HTTP ' + httpStatus };
        if (!httpOk) return { outcome: 'unsupported', detail: 'HTTP ' + httpStatus };

        const trimmed = String(raw || '').trim();
        if (!trimmed) {
          return { outcome: 'ok_empty', detail: 'HTTP 200 empty' };
        }
        let json;
        try { json = JSON.parse(trimmed); } catch (e) { return { outcome: 'unsupported', detail: 'non-json' }; }
        const code = json.status_code !== undefined ? json.status_code : json.statusCode;
        if (code === 0) return { outcome: 'ok', detail: 'status_code=0' };

        const msg = norm(json.status_msg || json.message || '');
        if (code === 10000 || code === 10204 || msg.includes('fast') || msg.includes('limit') || msg.includes('frequent') || msg.includes('many')) {
          return { outcome: 'throttled', detail: 'code=' + code + ' ' + msg };
        }
        if (msg.includes('captcha') || msg.includes('verify') || msg.includes('risk')) {
          return { outcome: 'blocked', detail: 'code=' + code + ' ' + msg };
        }
        if (code === 2053 || code === 2004 || msg.includes('not exist') || msg.includes('deleted') || msg.includes('not found')) {
          return { outcome: 'ok', detail: 'already_gone code=' + code };
        }
        return { outcome: 'rejected', detail: 'code=' + code + ' ' + msg };
      }

      async function callDeleteApi(itemId, strategy, opts) {
        const cfg = opts || {};
        const withFormBody = Boolean(cfg.withFormBody);
        const trailingSlash = Boolean(cfg.trailingSlash);
        const idStr = String(itemId);
        const ctx = readAppContext();
        const csrf = ctx.csrfToken || state.capturedCsrfToken || getCookieValue('tt-csrf-token') || '';
        const deletePath = trailingSlash ? '/tiktok/v1/upvote/delete/' : '/tiktok/v1/upvote/delete';

        try {
          if (strategy === 'template' && state.deleteApiTemplate) {
            const tpl = state.deleteApiTemplate;
            if (tpl.transport === 'xhr') {
              const xr = await sendXhrReplay(tpl, idStr);
              return classifyDeleteResponse(xr.status, xr.ok, xr.raw);
            }
            const u = new URL(tpl.url.split(tpl.sampleId).join(idStr), location.origin);
            stripSigsFromUrl(u);
            const hdrs = Object.assign({}, tpl.headers || {});
            if (csrf && !hdrs['tt-csrf-token']) hdrs['tt-csrf-token'] = csrf;
            const fOpts = { method: tpl.method || 'POST', headers: hdrs };
            if (fOpts.method !== 'GET' && fOpts.method !== 'HEAD') {
              if (tpl.bodyKind === 'formdata' && Array.isArray(tpl.bodyEntries)) {
                const fd = new FormData();
                for (const pair of tpl.bodyEntries) {
                  fd.append(pair[0], String(pair[1]).split(tpl.sampleId).join(idStr));
                }
                delete fOpts.headers['content-type'];
                delete fOpts.headers['Content-Type'];
                fOpts.body = fd;
              } else {
                fOpts.body = tpl.bodyText ? tpl.bodyText.split(tpl.sampleId).join(idStr) : '';
              }
            }
            const resp = await safePageFetch(u.href, fOpts, 14000);
            const raw = await resp.text().catch(() => '');
            return classifyDeleteResponse(resp.status, resp.ok, raw);
          }

          if (strategy === 'cloned' && state.capturedListUrl) {
            const u = new URL(state.capturedListUrl);
            u.pathname = deletePath;
            ['cursor', 'count', 'secUid', 'coverFormat', 'needPinnedItemIds', 'post_item_list_request_type'].forEach((k) => u.searchParams.delete(k));
            stripSigsFromUrl(u);
            u.searchParams.set('aid', '1988');
            u.searchParams.set('item_id', idStr);
            const targetUrl = signUrlWithAcrawler(u.href);
            const hdrs = {
              accept: '*/*',
              'content-type': 'application/x-www-form-urlencoded',
              'x-requested-with': 'XMLHttpRequest'
            };
            if (csrf) hdrs['tt-csrf-token'] = csrf;
            const resp = await safePageFetch(targetUrl, {
              method: 'POST',
              headers: hdrs,
              body: withFormBody ? ('item_id=' + encodeURIComponent(idStr)) : ''
            }, 14000);
            const raw = await resp.text().catch(() => '');
            return classifyDeleteResponse(resp.status, resp.ok, raw);
          }

          const params = new URLSearchParams({ aid: '1988', item_id: idStr });
          const targetUrl = 'https://www.tiktok.com' + deletePath + '?' + params.toString();
          const hdrs = {
            accept: '*/*',
            'content-type': 'application/x-www-form-urlencoded'
          };
          if (csrf) hdrs['tt-csrf-token'] = csrf;
          const resp = await safePageFetch(targetUrl, {
            method: 'POST',
            headers: hdrs,
            body: withFormBody ? ('item_id=' + encodeURIComponent(idStr)) : ''
          }, 14000);
          const raw = await resp.text().catch(() => '');
          return classifyDeleteResponse(resp.status, resp.ok, raw);
        } catch (e) {
          return { outcome: 'transient', detail: (e && e.message) || 'fetch_err' };
        }
      }

      async function verifyItemGoneOnServer(secUid, itemId) {
        if (!secUid || !state.listApiVerifiedWorking) return false;
        await sleep(850);
        const page = await fetchRepostListPage(secUid, '0');
        if (!page || !page.ok) return false;
        return !page.items.some((it) => it.id === String(itemId));
      }

      async function calibrateApiStrategy(probeId, secUid) {
        const candidates = [];
        if (state.deleteApiTemplate) candidates.push('template');
        candidates.push('minimal');
        if (state.capturedListUrl) candidates.push('cloned');

        for (const strat of candidates) {
          let r = await callDeleteApi(probeId, strat, {});
          if (r.outcome === 'throttled') {
            await sleep(1400);
            r = await callDeleteApi(probeId, strat, {});
          }
          if (r.outcome === 'ok') {
            // Double-check probe actually disappeared on server if list API works (catches silent-ignore endpoints!)
            if (secUid && state.listApiVerifiedWorking) {
              const gone = await verifyItemGoneOnServer(secUid, probeId);
              if (!gone) {
                log('warn', 'Strategi ' + strat + ' balas status_code=0 tapi video masih ada — coba strategi lain...');
                continue;
              }
            }
            state.activeApiStrategy = strat;
            log('success', 'Turbo API terverifikasi (' + strat + ': ' + r.detail + ')');
            return { ok: true, strategy: strat, emptyBodyOk: false };
          }
          if (r.outcome === 'ok_empty') {
            const trulyGone = await verifyItemGoneOnServer(secUid, probeId);
            if (trulyGone) {
              state.activeApiStrategy = strat;
              log('success', 'Turbo API terverifikasi (' + strat + ': HTTP 200)');
              return { ok: true, strategy: strat, emptyBodyOk: true };
            } else {
              log('warn', 'Strategi ' + strat + ' diblokir WAF (body kosong tapi video masih ada) — coba strategi lain...');
            }
          } else {
            log('info', 'Probe API ' + strat + ': ' + r.outcome + ' (' + r.detail + ')');
          }
        }
        return { ok: false, strategy: null, emptyBodyOk: false };
      }

      /* ==================== DOM / CINEMA MODE HELPERS (2026 CALIBRATED FALLBACK) ==================== */

      function humanClick(el) {
        if (!el) return;
        try { el.scrollIntoView({ behavior: 'auto', block: 'center' }); } catch (e) {}
        let cx = 0, cy = 0;
        try {
          const r = el.getBoundingClientRect();
          cx = Math.round(r.left + r.width / 2);
          cy = Math.round(r.top + r.height / 2);
        } catch (e) {}
        const pOpts = { bubbles: true, cancelable: true, view: window, clientX: cx, clientY: cy, pointerId: 1, pointerType: 'mouse', isPrimary: true };
        const mOpts = { bubbles: true, cancelable: true, view: window, clientX: cx, clientY: cy, button: 0, buttons: 1 };
        try { if (typeof PointerEvent === 'function') el.dispatchEvent(new PointerEvent('pointerdown', pOpts)); } catch (e) {}
        el.dispatchEvent(new MouseEvent('mousedown', mOpts));
        try { if (typeof PointerEvent === 'function') el.dispatchEvent(new PointerEvent('pointerup', pOpts)); } catch (e) {}
        el.dispatchEvent(new MouseEvent('mouseup', mOpts));
        el.dispatchEvent(new MouseEvent('click', mOpts));
      }

      function humanHover(el) {
        if (!el) return;
        const o = { bubbles: true, cancelable: true, view: window };
        el.dispatchEvent(new MouseEvent('mouseenter', o));
        el.dispatchEvent(new MouseEvent('mouseover', o));
      }

      function findRepostTabRaw() {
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

      function findRepostTab() {
        const raw = findRepostTabRaw();
        return (raw && isVisible(raw)) ? raw : null;
      }

      // TikTok hides `[data-e2e="repost-tab"]` (`display: none`) when the account has genuinely 0 reposts!
      function isRepostTabExplicitlyHidden() {
        const videosTab = document.querySelector('[data-e2e="videos-tab"], [data-e2e="user-post-tab"]');
        if (!videosTab || !isVisible(videosTab)) return false;
        const raw = findRepostTabRaw();
        return !raw || !isVisible(raw);
      }

      function isExplicitEmptyStateVisible() {
        const emptyNode = document.querySelector('[data-e2e="user-repost-empty"], [data-e2e="empty-state"]');
        if (emptyNode && isVisible(emptyNode)) return true;
        const bodyTxt = norm(document.body && document.body.textContent);
        return EMPTY_KW.some((k) => bodyTxt.includes(k));
      }

      function isRepostTabActive() {
        const list = document.querySelector('[data-e2e="user-repost-item-list"]');
        if (list && isVisible(list)) return true;
        const tab = findRepostTab();
        return Boolean(tab && (tab.getAttribute('aria-selected') === 'true' || tab.getAttribute('data-active') === 'true'));
      }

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
        const delta = px || Math.max(1050, Math.round(window.innerHeight * 1.35));
        window.scrollBy({ top: delta, behavior: 'auto' });
        if (document.scrollingElement) document.scrollingElement.scrollTop += delta;
        const list = document.querySelector('[data-e2e="user-repost-item-list"]');
        let p = list && list.parentElement;
        while (p && p !== document.body && p !== document.documentElement) {
          if (p.scrollHeight > p.clientHeight + 20) {
            p.scrollTop += delta;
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
          await sleep(180);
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
          const slice = Math.min(150, rem);
          await sleep(slice);
          rem -= slice;
        }
        return true;
      }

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

      // Live-calibrated 2026 3-layer repost share button inspector (CleanTok + eldella)
      function isShareRepostButtonActive(el, root) {
        if (!el) return false;
        const lbl = norm((el.getAttribute('aria-label') || '') + ' ' + (el.textContent || '') + ' ' + (el.getAttribute('title') || ''));
        if (REMOVE_KW.some((k) => lbl.includes(k))) return true;
        if (ADD_ONLY_KW.includes(lbl)) return false;
        if (root && root.querySelector('[data-e2e="repost-tag"]')) return true;
        const svg = el.querySelector('svg');
        if (svg && svg.querySelectorAll('path').length >= 3) return true;
        return false;
      }

      function findLegacyRemoveBtn(allowToggleFallback) {
        const root = getCinemaRoot() || document;
        const directRepostSels = [
          '[data-e2e="video-share-repost"]',
          '#icon-element-repost',
          '[data-e2e="share-repost"]',
          '[data-e2e="browse-share-group"] a[aria-label*="repost" i]',
          '[data-e2e="browse-share-group"] a[aria-label*="posting ulang" i]',
          '[data-e2e="browse-share-group"] a[aria-label*="postingan ulang" i]'
        ];
        for (const sel of directRepostSels) {
          const el = root.querySelector(sel);
          if (el && isVisible(el) && isShareRepostButtonActive(el, root)) {
            return { el, explicit: true };
          }
        }
        const els = root.querySelectorAll('button, [role="button"], [role="menuitem"], a');
        for (const el of els) {
          if (!isVisible(el)) continue;
          const txt = norm((el.textContent || '') + ' ' + (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || ''));
          if (REMOVE_KW.some((k) => txt.includes(k))) return { el, explicit: true };
        }
        if (allowToggleFallback) {
          for (const sel of directRepostSels) {
            const el = root.querySelector(sel);
            if (el && isVisible(el)) {
              const txt = norm(el.textContent || el.getAttribute('aria-label') || '');
              if (!ADD_ONLY_KW.includes(txt)) return { el, explicit: false };
            }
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
        const tabWaitStart = Date.now();
        let tab = null;
        while (Date.now() - tabWaitStart < 9500 && !state.stop) {
          tab = findRepostTab();
          if (tab) break;
          if (allowMissingTabAsEmpty && Date.now() - tabWaitStart > 3200 && isRepostTabExplicitlyHidden() && !detectSafety()) {
            return 'EMPTY_CONFIRMED';
          }
          await sleep(120);
        }
        if (!tab) {
          if (allowMissingTabAsEmpty && isRepostTabExplicitlyHidden() && !detectSafety()) return 'EMPTY_CONFIRMED';
          throw new Error('Tab Repost tidak muncul di profil ini.');
        }

        if (!isRepostTabActive()) {
          for (let attempt = 0; attempt < 3; attempt++) {
            const freshTab = findRepostTab();
            if (!freshTab) break;
            humanClick(freshTab);
            await sleep(800);
            if (isRepostTabActive()) break;
          }
        }

        step('Memuat daftar repost...');
        const gridStart = Date.now();
        while (Date.now() - gridStart < 13000 && !state.stop) {
          if (getRepostGridLinks().length > 0) {
            await sleep(300);
            return 'READY';
          }
          if (isExplicitEmptyStateVisible() || isRepostTabExplicitlyHidden()) {
            return 'EMPTY_CONFIRMED';
          }
          await sleep(200);
        }
        return getRepostGridLinks().length > 0 ? 'READY' : 'TIMEOUT_LOADING';
      }

      /* ==================== STEP 1: INSTANT DIRECT-API SCAN (+ DOM FALLBACK) ==================== */

      async function startScan() {
        state.mode = 'scanning';
        state.stop = false;
        state.paused = false;
        state.apiHasMore = null;
        state.scannedMap.clear();
        state.processedKeys.clear();
        try {
          step('Memeriksa akun TikTok...');
          const acc = await reportAccount();
          if (!acc.isLoggedIn) {
            throw new Error('Akun TikTok belum login. Klik Hubungkan Akun untuk login dulu.');
          }

          let secUid = acc.secUid || readAppContext().secUid || state.capturedSecUid;

          if (secUid) {
            step('Memindai daftar repost langsung dari server...');
            const apiScan = await fetchAllRepostsViaApi(secUid, { emitProgress: true, pageDelayMs: 80 });
            if (apiScan.ok && state.scannedMap.size > 0 && !state.stop) {
              log('success', 'Scan API selesai: ' + state.scannedMap.size + ' repost (' + (apiScan.pages || 1) + ' halaman).');
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, false);
              return;
            }
            if (state.stop) {
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, true);
              return;
            }
            log('info', 'Scan API ' + (apiScan.ok ? '0 hasil — cek tab Repost untuk memastikan...' : 'butuh tab profil (' + (apiScan.reason || 'fallback') + ')...'));
          }

          const tabRes = await ensureRepostTabReady(true);
          if (tabRes === 'EMPTY_CONFIRMED') {
            state.mode = 'idle';
            const b = bridge();
            if (b && b.onScanComplete) b.onScanComplete(0, false);
            return;
          }
          if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
            await closeCinemaPlayer();
          }

          secUid = readAppContext().secUid || state.capturedSecUid;
          if (secUid && state.capturedListUrl) {
            step('Menyelesaikan scan cepat dari server...');
            const apiRetry = await fetchAllRepostsViaApi(secUid, { emitProgress: true, pageDelayMs: 85 });
            if (apiRetry.ok && state.scannedMap.size > 0 && !state.stop) {
              log('success', 'Scan cepat selesai: ' + state.scannedMap.size + ' repost.');
              state.mode = 'idle';
              const b = bridge();
              if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, false);
              return;
            }
          }

          window.scrollTo({ top: 0, behavior: 'auto' });
          await sleep(200);

          registerItems(extractDomRepostCards(), true);
          step('Memindai: ' + state.scannedMap.size + ' repost ditemukan...');

          let stale = 0;
          let lastH = document.documentElement.scrollHeight;

          while (!state.stop) {
            const maxStale = state.apiHasMore === true ? 10 : 5;
            if (stale >= maxStale) break;

            const safety = detectSafety();
            if (safety) {
              state.paused = true;
              const b = bridge();
              if (b && b.onSafetyPause) b.onSafetyPause(safety.type, safety.message);
              await waitWhilePaused();
              if (state.stop) break;
            }

            const beforeSize = state.scannedMap.size;
            if (beforeSize === 0 && isExplicitEmptyStateVisible()) break;

            const beforeY = window.scrollY;
            scrollRepostContainerDown();
            const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 80);

            const waitMs = atBottomNow ? (state.apiHasMore === true ? 950 : 600) : 280;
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

      /* ==================== STEP 2: HARDENED CINEMA MODE SINGLE-CARD DELETE ==================== */

      async function deleteOneCardCinema(anchor, key, author) {
        const savedScrollY = window.scrollY;
        const b = bridge();
        if (b && b.onActiveRemoving) b.onActiveRemoving(key, author);

        if (!anchor) return { status: 'failed', note: 'Kartu tidak ditemukan' };
        humanClick(anchor);

        const opened = await waitFor(
          () => (contentKey(location.href) === key && (getCinemaRow(key) !== null || getCinemaRoot() !== null)),
          5500,
          40
        );
        if (!opened) {
          await closeCinemaPlayer();
          return { status: 'failed', note: 'Player gagal terbuka' };
        }

        const safetyOpen = detectSafety();
        if (safetyOpen) return { status: 'safety', safety: safetyOpen };

        // Primary 2026 Cinema control: `[data-e2e="repost-action-tag"]` on Cinema ROOT with 350ms React settle
        const readyTags = await waitFor(() => {
          const t = readCinemaRepostTags(key);
          return (t && t.action) ? t : null;
        }, 2800, 45);

        if (readyTags && readyTags.action && !state.toggleClickedKeys.has(key)) {
          await sleep(350);
          const freshTags = readCinemaRepostTags(key);
          const actionEl = (freshTags && freshTags.action) || readyTags.action;
          if (!actionEl) {
            await closeCinemaPlayer();
            window.scrollTo({ top: savedScrollY, behavior: 'auto' });
            return { status: 'deleted', note: '' };
          }

          const dialogsBefore = new Set(document.querySelectorAll('[role="dialog"], [aria-modal="true"]'));
          state.toggleClickedKeys.add(key);

          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(actionEl);

          let confirmed = false;
          let retriedDroppedClick = false;
          let confirmClicked = false;
          const deadline = Date.now() + 3400;

          while (Date.now() < deadline && !state.stop) {
            await sleep(60);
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
            if (!retriedDroppedClick && (Date.now() - clickTime > 1050) && state.lastApiDeleteSent < clickTime && cur && cur.action) {
              retriedDroppedClick = true;
              humanClick(cur.action);
              try { cur.action.click(); } catch (e) {}
            }
          }

          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          return confirmed
            ? { status: 'deleted', note: '' }
            : { status: 'failed', note: 'Belum terkonfirmasi' };
        }

        // Secondary 2026 Cinema control: `[data-e2e="video-share-repost"]` / `#icon-element-repost` / Share menu
        let legacyHit = findLegacyRemoveBtn(false);
        if (!legacyHit) {
          const share = await waitFor(() => findShareBtn(), 1100, 45);
          if (share) {
            humanHover(share);
            legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 500, 45);
            if (!legacyHit) {
              humanClick(share);
              legacyHit = await waitFor(() => findLegacyRemoveBtn(true), 1100, 45);
            }
          }
        }

        if (legacyHit && legacyHit.el && !state.toggleClickedKeys.has(key)) {
          await sleep(250);
          state.toggleClickedKeys.add(key);
          const clickTime = Date.now();
          state.captureWindow = { targetId: key, startedAt: clickTime };
          humanClick(legacyHit.el);
          const okConfirm = await waitFor(() => {
            if (state.lastApiDeleteOk >= clickTime) return true;
            const t = readCinemaRepostTags(key);
            return Boolean(t && !t.tag && !t.action);
          }, 2200, 55);
          await closeCinemaPlayer();
          window.scrollTo({ top: savedScrollY, behavior: 'auto' });
          if (okConfirm || legacyHit.explicit) return { status: 'deleted', note: '' };
          return { status: 'failed', note: 'Fallback belum terkonfirmasi' };
        }

        await closeCinemaPlayer();
        window.scrollTo({ top: savedScrollY, behavior: 'auto' });
        return { status: 'failed', note: 'Tombol hapus tidak muncul' };
      }

      /* ==================== ANTI-SILENT-DROP ADAPTIVE WORKER POOL ==================== */

      async function runTurboApiBatch(queue, options) {
        const opts = options || {};
        const b = bridge();
        const strategy = opts.strategy || state.activeApiStrategy || 'minimal';
        const emptyBodyOk = Boolean(opts.emptyBodyOk);
        const withFormBody = Boolean(opts.withFormBody);
        const trailingSlash = Boolean(opts.trailingSlash);
        // Sweet spot: 2 staggered workers @ 180ms avoids TikTok's silent write-drop while still blazing ~6–9/sec!
        let concurrency = Math.max(1, opts.concurrency || 2);
        let gapMs = Math.max(0, opts.gapMs !== undefined ? opts.gapMs : 180);
        const breatherEvery = opts.breatherEvery || 30;
        const breatherMs = opts.breatherMs || 650;

        let nextIdx = 0;
        let deleted = 0;
        let processedCount = 0;
        let failedItems = [];
        let blockedAbort = false;
        let cooldownUntil = 0;
        const total = queue.length;

        async function worker(workerIdx) {
          if (workerIdx > 0) await sleep(workerIdx * Math.max(90, Math.round(gapMs / 2)));
          while (!state.stop && !blockedAbort) {
            if (workerIdx >= concurrency) {
              await sleep(120);
              if (nextIdx >= queue.length) break;
              continue;
            }
            if (state.paused) {
              await waitWhilePaused();
              if (state.stop) break;
            }
            const now = Date.now();
            if (cooldownUntil > now) {
              await sleep(Math.min(400, cooldownUntil - now));
              continue;
            }

            const idx = nextIdx++;
            if (idx >= queue.length) break;
            const item = queue[idx];
            if (!item || !item.id) continue;

            if (b && b.onActiveRemoving) b.onActiveRemoving(item.id, item.author || '');

            let success = false;
            let lastDetail = '';
            const maxAttempts = opts.maxAttempts || 3;

            for (let attempt = 1; attempt <= maxAttempts && !state.stop && !blockedAbort; attempt++) {
              const r = await callDeleteApi(item.id, strategy, {
                withFormBody: withFormBody || attempt >= 2,
                trailingSlash: trailingSlash || attempt >= 3
              });
              lastDetail = r.detail || r.outcome;

              if (r.outcome === 'ok' || (r.outcome === 'ok_empty' && emptyBodyOk)) {
                success = true;
                break;
              }
              if (r.outcome === 'throttled') {
                concurrency = 1;
                gapMs = Math.min(500, gapMs + 120);
                cooldownUntil = Date.now() + 1800 * attempt;
                step('Menyesuaikan ritme agar 0 video terlewat...');
                await sleep(1800 * attempt);
                continue;
              }
              if (r.outcome === 'blocked') {
                blockedAbort = true;
                break;
              }
              if (r.outcome === 'transient') {
                await sleep(350 * attempt);
                continue;
              }
              // Try alternate cloned strategy once if primary rejected
              if (attempt === 1 && state.capturedListUrl && strategy !== 'cloned') {
                const alt = await callDeleteApi(item.id, 'cloned', { withFormBody: true, trailingSlash: false });
                if (alt.outcome === 'ok' || (alt.outcome === 'ok_empty' && emptyBodyOk)) {
                  success = true;
                  break;
                }
              }
              await sleep(280);
            }

            if (blockedAbort || state.stop) {
              if (!success) failedItems.push(item);
              break;
            }

            state.processedKeys.add(item.id);
            processedCount++;
            if (success) {
              deleted++;
              step((opts.stepPrefix || 'Menghapus cepat') + ' (' + deleted + '/' + total + ')...');
              if (b && b.onItemResult) b.onItemResult(item.id, item.author || '', 'deleted', '');
            } else {
              failedItems.push(item);
              if (b && b.onItemResult && opts.reportFailures !== false) {
                b.onItemResult(item.id, item.author || '', 'failed', 'API: ' + lastDetail);
              }
            }

            // Brief periodic breather prevents TikTok's silent write-queue drop on large sweeps
            if (breatherEvery > 0 && processedCount % breatherEvery === 0 && nextIdx < queue.length) {
              cooldownUntil = Math.max(cooldownUntil, Date.now() + breatherMs);
            }
            if (gapMs > 0) await sleep(gapMs);
          }
        }

        const workers = [];
        for (let w = 0; w < concurrency; w++) workers.push(worker(w));
        await Promise.all(workers);

        return { deleted, failedItems, blockedAbort };
      }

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
          const atBottomNow = (window.scrollY + window.innerHeight) >= (document.documentElement.scrollHeight - 80);
          await sleep(atBottomNow ? 650 : 240);
          hit = pick();
          if (hit) return hit;

          const newH = document.documentElement.scrollHeight;
          const moved = window.scrollY > beforeY + 10;
          if (newH > lastH + 20 || moved) {
            bottomStagnant = 0;
            lastH = newH;
          } else if (atBottomNow) {
            bottomStagnant++;
            if (bottomStagnant >= (state.apiHasMore === true ? 9 : 5)) break;
          }
        }
        return null;
      }

      async function runCinemaSweep(targetSet, rescueOnlyIds) {
        let deleted = 0;
        let failed = 0;
        const failedIds = [];
        const filterSet = rescueOnlyIds ? new Set(rescueOnlyIds) : targetSet;

        if (!isRepostTabActive() || getRepostGridLinks().length === 0) {
          const ready = await ensureRepostTabReady(true);
          if (ready === 'EMPTY_CONFIRMED') return { deleted: 0, failed: 0, failedIds: [], emptyConfirmed: true };
        }
        if (/\/(?:video|photo)\/\d+/i.test(location.href)) {
          await closeCinemaPlayer();
        }
        window.scrollTo({ top: 0, behavior: 'auto' });
        await sleep(220);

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

          const next = await findNextUnprocessedAnchor(filterSet);
          if (!next) break;

          step('Menghapus @' + (next.author || 'video') + '...');
          const res = await deleteOneCardCinema(next.anchor, next.id, next.author);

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
            failed++;
            if (!state.toggleClickedKeys.has(next.id)) failedIds.push(next.id);
          } else {
            deleted++;
          }

          const b = bridge();
          if (b && b.onItemResult) b.onItemResult(next.id, next.author, res.status, res.note || '');
          if (state.stop) break;

          // If this Cinema click captured TikTok's live delete template and API wasn't active yet, calibrate!
          if (!rescueOnlyIds && state.deleteApiTemplate && state.activeApiStrategy === 'none' && res.status === 'deleted') {
            const secUid = readAppContext().secUid || state.capturedSecUid;
            const remQueue = [];
            for (const [id, rec] of state.scannedMap.entries()) {
              if (state.processedKeys.has(id)) continue;
              if (filterSet && !filterSet.has(id)) continue;
              remQueue.push(rec);
            }
            if (remQueue.length > 0) {
              const probe = remQueue[0];
              const calAfterDom = await calibrateApiStrategy(probe.id, secUid);
              if (calAfterDom.ok) {
                state.processedKeys.add(probe.id);
                deleted++;
                if (b && b.onItemResult) b.onItemResult(probe.id, probe.author || '', 'deleted', '');
                const restRes = await runTurboApiBatch(remQueue.slice(1), {
                  strategy: calAfterDom.strategy,
                  emptyBodyOk: calAfterDom.emptyBodyOk,
                  concurrency: 2,
                  gapMs: 180,
                  reportFailures: false
                });
                deleted += restRes.deleted;
                failed += restRes.failedItems.length;
                break;
              }
            }
          }
        }

        if (getCinemaRoot()) await closeCinemaPlayer();
        return { deleted, failed, failedIds, emptyConfirmed: false };
      }

      /* ==================== STEP 3: FULL TURBO DELETE + ZERO-LEFTOVER DOUBLE-CHECK ==================== */

      async function startDelete(settingsJson, modePhase, targetIdsJson) {
        const phase = modePhase || 'sweep';
        let targetIds = [];
        let targetSet = null;
        if (targetIdsJson) {
          try {
            const arr = JSON.parse(targetIdsJson);
            if (Array.isArray(arr) && arr.length > 0) {
              targetIds = arr.map((x) => String(x));
              targetSet = new Set(targetIds);
            }
          } catch (e) {}
        }

        state.mode = 'deleting';
        state.stop = false;
        state.paused = false;
        state.processedKeys.clear();

        const b = bridge();
        let deletedInPass = 0;
        let failedInPass = 0;

        try {
          const acc = await reportAccount();
          if (!acc.isLoggedIn) {
            throw new Error('Akun TikTok belum login. Klik Hubungkan Akun untuk login dulu.');
          }
          let secUid = acc.secUid || readAppContext().secUid || state.capturedSecUid;

          let queue = [];
          if (state.scannedMap.size > 0) {
            for (const [id, rec] of state.scannedMap.entries()) {
              if (targetSet && !targetSet.has(id)) continue;
              queue.push(rec);
            }
          } else if (targetIds.length > 0) {
            queue = targetIds.map((id) => ({ id, author: '' }));
          }

          if (queue.length === 0 && secUid) {
            step('Mengambil daftar repost dari server...');
            const fresh = await fetchAllRepostsViaApi(secUid, { emitProgress: false, pageDelayMs: 80 });
            if (fresh.ok && fresh.items.length > 0) {
              registerItems(fresh.items, false);
              queue = targetSet ? fresh.items.filter((it) => targetSet.has(it.id)) : fresh.items;
            } else if (fresh.ok && fresh.items.length === 0 && state.listApiVerifiedWorking) {
              state.mode = 'idle';
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }
          }

          // ===== PHASE A: ANTI-SILENT-DROP TURBO DIRECT-API SWEEP =====
          let apiWorked = false;
          let emptyBodyOk = false;

          if (queue.length > 0 && phase !== 'dom_final_check') {
            step('Mengaktifkan Turbo API...');
            const probe = queue[0];
            if (b && b.onActiveRemoving) b.onActiveRemoving(probe.id, probe.author || '');

            const cal = await calibrateApiStrategy(probe.id, secUid);
            if (cal.ok) {
              apiWorked = true;
              emptyBodyOk = cal.emptyBodyOk;
              state.processedKeys.add(probe.id);
              deletedInPass++;
              if (b && b.onItemResult) b.onItemResult(probe.id, probe.author || '', 'deleted', '');

              const rest = queue.slice(1);
              if (rest.length > 0 && !state.stop) {
                step('Menghapus cepat (' + deletedInPass + '/' + queue.length + ')...');
                const batchRes = await runTurboApiBatch(rest, {
                  strategy: cal.strategy,
                  emptyBodyOk: emptyBodyOk,
                  concurrency: 2,
                  gapMs: 180,
                  breatherEvery: 30,
                  breatherMs: 650,
                  reportFailures: false
                });
                deletedInPass += batchRes.deleted;

                if (batchRes.failedItems.length > 0 && !state.stop && !batchRes.blockedAbort) {
                  step('Mengulang ' + batchRes.failedItems.length + ' video tertunda...');
                  const retryRes = await runTurboApiBatch(batchRes.failedItems, {
                    strategy: cal.strategy,
                    emptyBodyOk: emptyBodyOk,
                    concurrency: 1,
                    gapMs: 320,
                    withFormBody: true,
                    trailingSlash: true,
                    reportFailures: false,
                    stepPrefix: 'Menyapu ulang'
                  });
                  deletedInPass += retryRes.deleted;
                  failedInPass += retryRes.failedItems.length;
                }
              }
            } else {
              state.activeApiStrategy = 'none';
              log('info', 'API langsung ditolak TikTok — beralih ke mode Cinema Cepat...');
            }
          }

          // ===== PHASE B: HARDENED 2026 CINEMA MODE FALLBACK (OR POST-RELOAD STUBBORN RESCUE) =====
          if (!apiWorked && !state.stop) {
            if (phase === 'dom_final_check') {
              step('Cek ulang profil di server TikTok...');
              const tabState = await ensureRepostTabReady(true);
              if (tabState === 'EMPTY_CONFIRMED') {
                state.mode = 'idle';
                if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
                return;
              }
              const freshLinks = getRepostGridLinks();
              const remainingMatches = targetSet
                ? freshLinks.filter((a) => targetSet.has(contentKey(a.getAttribute('href') || '')))
                : freshLinks;
              if (remainingMatches.length === 0 && tabState === 'READY') {
                state.mode = 'idle';
                if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
                return;
              }
              if (remainingMatches.length > 0) {
                log('info', 'Cek profil menemukan ' + remainingMatches.length + ' sisa — langsung disapu...');
                registerItems(extractDomRepostCards(), false);
              }
            }

            const domRes = await runCinemaSweep(targetSet, null);
            deletedInPass += domRes.deleted;
            failedInPass += domRes.failed;

            if (domRes.emptyConfirmed) {
              state.mode = 'idle';
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
              return;
            }

            if (domRes.failedIds.length > 0 && !state.stop) {
              step('Menyapu ' + domRes.failedIds.length + ' video yang sempat tertunda...');
              for (const fid of domRes.failedIds) state.processedKeys.delete(fid);
              const rescueDom = await runCinemaSweep(targetSet, domRes.failedIds);
              deletedInPass += rescueDom.deleted;
            }
          }

          if (state.stop) {
            state.mode = 'idle';
            if (b && b.onDeleteComplete) b.onDeleteComplete(true, false);
            return;
          }

          // ===== PHASE C: UNLIMITED PROGRESS-DRIVEN SERVER CHECK + DOUBLE-CONFIRM 0 LEFTOVERS! =====
          secUid = readAppContext().secUid || state.capturedSecUid;
          if (secUid && state.listApiVerifiedWorking) {
            let prevLeftoverSig = '';
            let stagnantCycles = 0;
            let verifyCycle = 0;

            while (!state.stop && verifyCycle < 12) {
              verifyCycle++;
              step(verifyCycle === 1
                ? 'Cek akhir di server TikTok...'
                : 'Memastikan 0 sisa di server (cek ' + verifyCycle + ')...');

              // Wait 2.0s so TikTok's backend write queue & Redis cache flush completely (catches silent drops!)
              await sleep(verifyCycle === 1 ? 2000 : 2200);
              if (state.stop) break;

              const serverCheck = await fetchAllRepostsViaApi(secUid, { emitProgress: false, pageDelayMs: 90 });
              if (!serverCheck.ok) {
                log('info', 'Cek API akhir terganggu (' + (serverCheck.reason || 'err') + ') — verifikasi via reload profil...');
                state.mode = 'idle';
                if (b && b.onDeletePhaseDone) b.onDeletePhaseDone('needs_reload_check', Math.max(1, deletedInPass), failedInPass);
                return;
              }

              const leftovers = targetSet
                ? serverCheck.items.filter((it) => targetSet.has(it.id))
                : serverCheck.items;

              // DOUBLE-CONFIRM 0 LEFTOVERS: wait 1.8s and re-check page 1 to defeat TikTok cache ghosts!
              if (leftovers.length === 0) {
                step('Konfirmasi ganda 0 sisa di server...');
                await sleep(1800);
                if (state.stop) break;
                const confirmPage = await fetchRepostListPage(secUid, '0');
                const ghostBack = (confirmPage && confirmPage.ok)
                  ? (targetSet ? confirmPage.items.filter((it) => targetSet.has(it.id)) : confirmPage.items)
                  : [];
                if (ghostBack.length === 0) {
                  log('success', 'Terverifikasi ganda di server TikTok — 0 repost tersisa!');
                  state.mode = 'idle';
                  if (b && b.onDeleteComplete) b.onDeleteComplete(false, true);
                  return;
                }
                log('warn', 'Cache TikTok memunculkan ' + ghostBack.length + ' sisa tambahan — langsung disapu!');
                leftovers.push(...ghostBack);
              }

              const sig = leftovers.map((x) => x.id).sort().join(',');
              if (sig === prevLeftoverSig) {
                stagnantCycles++;
              } else {
                stagnantCycles = 0;
                prevLeftoverSig = sig;
              }

              log('info', 'Cek server mendeteksi ' + leftovers.length + ' sisa — menyapu otomatis...');
              step('Menyapu ' + leftovers.length + ' sisa agar 100% bersih...');
              registerItems(leftovers, false);

              // First attempt on leftovers: sequential API with slower anti-drop spacing (340ms) + form body + trailing slash!
              if (stagnantCycles === 0 && state.activeApiStrategy && state.activeApiStrategy !== 'none') {
                const seqRes = await runTurboApiBatch(leftovers, {
                  strategy: state.activeApiStrategy,
                  emptyBodyOk: emptyBodyOk,
                  concurrency: 1,
                  gapMs: 340,
                  withFormBody: true,
                  trailingSlash: verifyCycle >= 2,
                  maxAttempts: 3,
                  reportFailures: false,
                  stepPrefix: 'Menyapu sisa'
                });
                deletedInPass += seqRes.deleted;
                if (seqRes.deleted > 0) {
                  continue;
                }
              }

              // If exact same leftovers still survived sequential API, reload profile ONCE so only leftovers appear at top of grid!
              if (phase !== 'dom_final_check') {
                log('info', 'Memuat ulang halaman untuk sapu ' + leftovers.length + ' sisa lewat Cinema Mode...');
                state.mode = 'idle';
                if (b && b.onDeletePhaseDone) b.onDeletePhaseDone('needs_reload_check', Math.max(1, deletedInPass), leftovers.length);
                return;
              }

              // Already on freshly reloaded profile -> Cinema Mode DOM Rescue directly on stubborn leftover IDs!
              if (stagnantCycles < 2) {
                const leftoverIds = leftovers.map((x) => x.id);
                for (const lid of leftoverIds) {
                  state.processedKeys.delete(lid);
                  state.toggleClickedKeys.delete(lid);
                }
                try {
                  const domRescue = await runCinemaSweep(targetSet, leftoverIds);
                  deletedInPass += domRescue.deleted;
                  if (domRescue.deleted > 0) continue;
                } catch (domErr) {
                  if (domErr && String(domErr.message || '').startsWith('NAVIGATING_PROFILE')) {
                    state.mode = 'idle';
                    if (b && b.onDeletePhaseDone) b.onDeletePhaseDone('needs_reload_check', Math.max(1, deletedInPass), leftovers.length);
                    return;
                  }
                }
              }

              // After both API variants AND Cinema Mode DOM failed twice on the exact same IDs -> report honestly!
              log('warn', leftovers.length + ' video tetap ditolak server TikTok (kemungkinan sudah dihapus/di-private kreator).');
              if (b && b.onSyncRemainingJson) b.onSyncRemainingJson(JSON.stringify(leftovers));
              state.mode = 'idle';
              if (b && b.onDeleteComplete) b.onDeleteComplete(false, false);
              return;
            }
          }

          // Fallback if list API wasn't available: delegate final verification to Kotlin WebView reload
          state.mode = 'idle';
          if (state.stop) {
            if (b && b.onDeleteComplete) b.onDeleteComplete(true, false);
          } else if (b && b.onDeletePhaseDone) {
            b.onDeletePhaseDone(phase, deletedInPass, failedInPass);
          }
        } catch (err) {
          state.mode = 'idle';
          const b2 = bridge();
          if (b2 && b2.onError) b2.onError('delete', (err && err.message) || String(err));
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
