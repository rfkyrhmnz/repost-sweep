package com.repostsweep.app.webview

/**
 * Upgraded TikTok WebView JavaScript automation & passive API observer engine.
 * - Fetches true logged-in account (@username, avatarUrl) via same-origin `/passport/web/account/info/`
 * - Captures full video thumbnails, creator handles, captions, and year from BOTH
 *   TikTok's own signed `/api/repost/item_list` responses AND rendered DOM repost cards
 * - Works reliably inside a full-size background WebView (never 1px!)
 */
object TikTokScripts {

  /**
   * Forces a wide desktop viewport so TikTok keeps the scannable QR code view & desktop profile
   * Reposts tab visible instead of downgrading to mobile layouts.
   */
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
          meta.setAttribute('content', 'width=1200, initial-scale=0.34, minimum-scale=0.25, maximum-scale=2.5, user-scalable=yes');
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
              if (clickable && !window.__RS_QR_AUTO_CLICKED__) {
                window.__RS_QR_AUTO_CLICKED__ = true;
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
      if (window.__RS_ENGINE__) {
        window.__RS_ENGINE__.reportAccount();
        return;
      }

      const REMOVE_KW = [
        'remove repost', 'delete repost', 'undo repost', 'unrepost',
        'hapus postingan ulang', 'batalkan postingan ulang',
        'batal posting ulang', 'hapus repost'
      ];
      const ADD_ONLY_KW = ['repost', 'posting ulang'];
      const TAB_KW = ['reposts', 'repost', 'postingan ulang', 'diposting ulang'];
      const EMPTY_KW = [
        'no reposted videos', 'no reposts yet', "haven't reposted",
        'belum ada video yang diposting ulang', 'belum ada postingan ulang',
        'tidak ada postingan ulang'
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
      const bridge = () => window.RepostSweepNative || null;

      const state = {
        mode: 'idle',
        stop: false,
        paused: false,
        accountCache: null,
        scannedMap: new Map(),
        processedKeys: new Set(),
        settings: {
          minDelaySec: 2.5,
          maxDelaySec: 4.5,
          cooldownEnabled: true,
          cooldownEvery: 25,
          cooldownSec: 12,
          maxPerSession: 0,
          dryRun: false
        }
      };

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
          const key = it.id || it.videoId || it.url;
          if (!key) continue;
          const prev = state.scannedMap.get(String(key));
          const rec = {
            id: String(key),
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
          state.scannedMap.set(String(key), rec);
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

      // Passive network hook to capture TikTok's own signed /api/repost/item_list JSON responses
      if (!window.__RS_NET_HOOKED__) {
        window.__RS_NET_HOOKED__ = true;
        const origFetch = window.fetch;
        if (typeof origFetch === 'function') {
          window.fetch = function(...args) {
            const reqUrl = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
            return origFetch.apply(this, args).then((resp) => {
              if (reqUrl.includes('/repost/item_list') || reqUrl.includes('/api/repost')) {
                try {
                  resp.clone().json().then(ingestApiRepostPayload).catch(() => {});
                } catch (e) {}
              }
              return resp;
            });
          };
        }
        const origOpen = XMLHttpRequest.prototype.open;
        const origSend = XMLHttpRequest.prototype.send;
        XMLHttpRequest.prototype.open = function(method, url) {
          this.__rsUrl = String(url || '');
          return origOpen.apply(this, arguments);
        };
        XMLHttpRequest.prototype.send = function() {
          if (this.__rsUrl && (this.__rsUrl.includes('/repost/item_list') || this.__rsUrl.includes('/api/repost'))) {
            this.addEventListener('load', function() {
              try {
                ingestApiRepostPayload(JSON.parse(this.responseText));
              } catch (e) {}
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
        try {
          const resp = await fetch('https://www.tiktok.com/passport/web/account/info/', {
            credentials: 'include'
          });
          if (!resp.ok) return null;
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
        return null;
      }

      async function reportAccount() {
        const hyd = readHydrationUser();
        const passport = await fetchAccountFromPassport();
        const loginBtn = document.querySelector('[data-e2e="top-login-button"], [data-e2e="nav-login-button"]');
        const hasVisibleLogin = Boolean(loginBtn && isVisible(loginBtn));
        const profileLink = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a, [data-e2e="profile-icon"] a');
        let navUser = '';
        if (profileLink) {
          const m = (profileLink.getAttribute('href') || '').match(/^\/@([^/?#]+)/);
          if (m) navUser = m[1];
        }
        const username = (passport && passport.username) || navUser || (hyd && hyd.username) || '';
        const nickname = (passport && passport.nickname) || (hyd && hyd.nickname) || '';
        const avatarUrl = (passport && passport.avatarUrl) || (hyd && hyd.avatarUrl) || '';
        const isLoggedIn = Boolean((passport && passport.isLoggedIn) || (!hasVisibleLogin && (username || profileLink)));

        const acc = { isLoggedIn, username, nickname, avatarUrl, path: window.location.pathname || '/' };
        state.accountCache = acc;
        const b = bridge();
        if (b && b.onAccountJson) {
          b.onAccountJson(JSON.stringify(acc));
        }
        return acc;
      }

      function findRepostTab() {
        const direct = document.querySelector('[data-e2e="repost-tab"], [data-e2e="repost-tab-icon"]');
        if (direct) return direct;
        const cands = document.querySelectorAll('[role="tab"], [class*="FeedTab"] p, [class*="FeedTab"] div, [class*="TabItem"]');
        for (const el of cands) {
          const t = norm(el.textContent || el.getAttribute('aria-label'));
          if (TAB_KW.includes(t)) return el;
        }
        return null;
      }

      function extractDomRepostCards() {
        let nodes = Array.from(document.querySelectorAll('[data-e2e="user-repost-item-list"] [data-e2e="user-repost-item"]'));
        if (nodes.length === 0) {
          nodes = Array.from(document.querySelectorAll('[data-e2e="user-repost-item"]'));
        }
        const out = [];
        for (const card of nodes) {
          const a = card.querySelector('a[href*="/video/"], a[href*="/photo/"]') || card.querySelector('a[href]');
          const href = a ? a.getAttribute('href') : '';
          const parsed = parseVideoUrl(href);
          if (!parsed) continue;
          const img = card.querySelector('img');
          const descEl = card.querySelector('[data-e2e="user-repost-item-desc"], [data-e2e="user-post-item-desc"]');
          const viewsEl = card.querySelector('[data-e2e="video-views"], strong');
          out.push({
            element: card,
            anchor: a || card,
            id: parsed.videoId,
            author: parsed.author,
            description: (descEl && descEl.textContent) || (a && a.getAttribute('title')) || (img && img.getAttribute('alt')) || '',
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
          return { type: 'captcha', message: 'Verifikasi keamanan (CAPTCHA) TikTok muncul. Selesaikan puzzle lalu tekan Lanjutkan.' };
        }
        const dialogs = document.querySelectorAll('[role="dialog"], [class*="TuxModal"]');
        for (const d of dialogs) {
          if (!isVisible(d)) continue;
          const t = norm(d.textContent);
          if (CAPTCHA_KW.some((k) => t.includes(k))) {
            return { type: 'captcha', message: 'TikTok meminta verifikasi manual. Selesaikan puzzle lalu tekan Lanjutkan.' };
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

      async function waitFor(fn, timeoutMs) {
        const start = Date.now();
        while (Date.now() - start < timeoutMs) {
          if (state.stop) return null;
          const r = fn();
          if (r) return r;
          await sleep(220);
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
            if (now - lastTick >= 400) {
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

      function findRemoveBtn(allowToggleFallback) {
        const els = document.querySelectorAll('button, [role="button"], [role="menuitem"], [data-e2e="video-share-repost"], [data-e2e="share-repost"], a');
        for (const el of els) {
          if (!isVisible(el)) continue;
          const txt = norm((el.textContent || '') + ' ' + (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || ''));
          if (REMOVE_KW.some((k) => txt.includes(k))) {
            return { el, explicit: true };
          }
        }
        if (allowToggleFallback) {
          const e2e = document.querySelector('[data-e2e="video-share-repost"], [data-e2e="share-repost"]');
          if (e2e && isVisible(e2e)) {
            const txt = norm(e2e.textContent || e2e.getAttribute('aria-label') || '');
            if (!ADD_ONLY_KW.includes(txt)) {
              return { el: e2e, explicit: false };
            }
          }
        }
        return null;
      }

      function findShareBtn() {
        const sels = ['[data-e2e="browse-share"]', '[data-e2e="share-btn"]', '[data-e2e="share-icon"]', '[data-e2e="video-share-icon"]', 'button[aria-label*="Share" i]', 'button[aria-label*="Bagikan" i]'];
        for (const s of sels) {
          const list = document.querySelectorAll(s);
          for (const el of list) {
            if (isVisible(el)) return el.closest('button') || el;
          }
        }
        return null;
      }

      async function ensureRepostTabOpen() {
        const acc = await reportAccount();
        if (!acc.isLoggedIn) {
          throw new Error('Sesi TikTok belum login. Klik Connect untuk login dulu.');
        }

        const expectedProfilePath = acc.username ? ('/@' + acc.username.toLowerCase()) : '';
        const curPath = (window.location.pathname || '').toLowerCase();

        let tab = findRepostTab();
        if (!tab || (expectedProfilePath && !curPath.startsWith(expectedProfilePath))) {
          if (acc.username) {
            log('info', 'Membuka profil @' + acc.username + '...');
            window.location.href = 'https://www.tiktok.com/@' + acc.username;
            throw new Error('NAVIGATING_PROFILE');
          }
          const profileNav = document.querySelector('a[data-e2e="nav-profile"], [data-e2e="nav-profile"] a, [data-e2e="profile-icon"]');
          if (profileNav) {
            humanClick(profileNav);
            tab = await waitFor(() => findRepostTab(), 7000);
          }
        }

        if (!tab) {
          tab = await waitFor(() => findRepostTab(), 5000);
        }
        if (!tab) {
          throw new Error('Tab Repost tidak ditemukan di halaman profil. Ketuk ikon Browser di pojok kanan atas untuk memeriksa.');
        }

        if (!document.querySelector('[data-e2e="user-repost-item-list"]') && tab.getAttribute('aria-selected') !== 'true') {
          log('info', 'Membuka tab Repost...');
          humanClick(tab);
          await waitFor(() => document.querySelector('[data-e2e="user-repost-item-list"]') || extractDomRepostCards().length > 0, 6000);
          await sleep(700);
        }
      }

      async function startScan() {
        state.mode = 'scanning';
        state.stop = false;
        state.paused = false;
        state.scannedMap.clear();
        state.processedKeys.clear();
        try {
          await ensureRepostTabOpen();
          const closeBtn = document.querySelector('[data-e2e="browse-close"]');
          if (closeBtn && isVisible(closeBtn)) {
            humanClick(closeBtn);
            await sleep(450);
          }
          window.scrollTo({ top: 0, behavior: 'smooth' });
          await sleep(500);

          let stale = 0;
          let lastH = document.documentElement.scrollHeight;
          let rounds = 0;

          while (!state.stop && stale < 4 && rounds < 450) {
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
            registerItems(extractDomRepostCards());
            const bodyTxt = norm(document.body && document.body.textContent);
            if (state.scannedMap.size === 0 && EMPTY_KW.some((k) => bodyTxt.includes(k))) {
              break;
            }
            window.scrollBy({ top: Math.max(600, Math.round(window.innerHeight * 0.85)), behavior: 'smooth' });
            const ok = await sleepSmart(1150 + Math.round(Math.random() * 400), false, false);
            if (!ok) break;

            registerItems(extractDomRepostCards());
            const newH = document.documentElement.scrollHeight;
            if (state.scannedMap.size > beforeSize || newH > lastH + 20) {
              stale = 0;
            } else {
              stale++;
            }
            lastH = newH;
          }

          window.scrollTo({ top: 0, behavior: 'smooth' });
          state.mode = 'idle';
          const b = bridge();
          if (b && b.onScanComplete) b.onScanComplete(state.scannedMap.size, Boolean(state.stop));
        } catch (err) {
          state.mode = 'idle';
          const b = bridge();
          if (b && b.onError) b.onError('scan', err.message || String(err));
        }
      }

      async function startDelete(settingsJson) {
        if (settingsJson) {
          try { state.settings = Object.assign({}, state.settings, JSON.parse(settingsJson)); } catch (e) {}
        }
        state.mode = 'deleting';
        state.stop = false;
        state.paused = false;

        const maxLimit = state.settings.maxPerSession > 0 ? state.settings.maxPerSession : Infinity;
        let processed = 0;

        try {
          await ensureRepostTabOpen();
          registerItems(extractDomRepostCards());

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

            const modalOpen = Boolean(document.querySelector('[data-e2e="browse-close"], [data-e2e="browse-video"]') || parseVideoUrl(window.location.href));
            if (!modalOpen) {
              const cards = extractDomRepostCards();
              registerItems(cards);
              const nextCard = cards.find((c) => !state.processedKeys.has(c.id));
              if (!nextCard) {
                window.scrollBy({ top: 700, behavior: 'smooth' });
                await sleep(1000);
                const retryCard = extractDomRepostCards().find((c) => !state.processedKeys.has(c.id));
                if (!retryCard) break;
                humanClick(retryCard.anchor);
              } else {
                humanClick(nextCard.anchor);
              }
              const opened = await waitFor(() => document.querySelector('[data-e2e="browse-close"], [data-e2e="browse-video"]') || parseVideoUrl(window.location.href), 6000);
              if (!opened) break;
              await sleep(750);
            }

            const activeParsed = parseVideoUrl(window.location.href);
            const key = (activeParsed && activeParsed.videoId) || ('item_' + (processed + 1));
            const author = activeParsed ? activeParsed.author : '';

            if (state.processedKeys.has(key)) {
              const moved = await advanceNextVideo(key);
              if (!moved) break;
              continue;
            }

            const bStart = bridge();
            if (bStart && bStart.onActiveRemoving) {
              bStart.onActiveRemoving(String(key), author);
            }

            let status = 'failed';
            let note = '';

            if (state.settings.dryRun) {
              status = 'dry_run';
              note = 'Mode simulasi';
            } else {
              let hit = findRemoveBtn(false);
              if (!hit) {
                const share = await waitFor(() => findShareBtn(), 2800);
                if (share) {
                  humanHover(share);
                  hit = await waitFor(() => findRemoveBtn(true), 950);
                  if (!hit) {
                    humanClick(share);
                    hit = await waitFor(() => findRemoveBtn(true), 1700);
                  }
                }
              }
              if (hit && hit.el) {
                humanClick(hit.el);
                await sleep(750);
                const postSafety = detectSafety();
                if (postSafety) {
                  state.paused = true;
                  const b = bridge();
                  if (b && b.onSafetyPause) b.onSafetyPause(postSafety.type, postSafety.message);
                  await waitWhilePaused();
                  if (state.stop) break;
                  continue;
                }
                status = 'deleted';
              } else {
                status = 'failed';
                note = 'Tombol Remove Repost tidak ditemukan';
              }
            }

            state.processedKeys.add(key);
            processed++;
            const b = bridge();
            if (b && b.onItemResult) {
              b.onItemResult(String(key), author, status, note);
            }

            if (state.stop || processed >= maxLimit) break;

            const minD = Math.max(0.5, Number(state.settings.minDelaySec) || 2.5);
            const maxD = Math.max(minD, Number(state.settings.maxDelaySec) || 4.5);
            const delayMs = Math.round((minD + (maxD - minD) * ((Math.random() + Math.random()) / 2)) * 1000);
            const cooldown = state.settings.cooldownEnabled && state.settings.cooldownEvery > 0 && (processed % state.settings.cooldownEvery === 0);

            const okWait = cooldown
              ? await sleepSmart(Math.max(5, Number(state.settings.cooldownSec) || 12) * 1000, true, true)
              : await sleepSmart(delayMs, true, false);
            if (!okWait) break;

            const moved = await advanceNextVideo(key);
            if (!moved) break;
          }

          const closeBtn = document.querySelector('[data-e2e="browse-close"]');
          if (closeBtn && isVisible(closeBtn)) humanClick(closeBtn);

          state.mode = 'idle';
          const b = bridge();
          if (b && b.onDeleteComplete) b.onDeleteComplete(Boolean(state.stop));
        } catch (err) {
          state.mode = 'idle';
          const b = bridge();
          if (b && b.onError) b.onError('delete', err.message || String(err));
        }
      }

      async function advanceNextVideo(prevKey) {
        const prevUrl = window.location.href;
        const nextBtn = document.querySelector('[data-e2e="arrow-right"]');
        if (nextBtn && isVisible(nextBtn) && !nextBtn.disabled) {
          humanClick(nextBtn);
          const changed = await waitFor(() => {
            const p = parseVideoUrl(window.location.href);
            return window.location.href !== prevUrl || (p && p.videoId !== prevKey);
          }, 3000);
          if (changed) {
            await sleep(500);
            return true;
          }
        }
        const closeBtn = document.querySelector('[data-e2e="browse-close"]');
        if (closeBtn && isVisible(closeBtn)) {
          humanClick(closeBtn);
          await sleep(700);
        }
        const nextCard = extractDomRepostCards().find((c) => !state.processedKeys.has(c.id));
        if (nextCard) {
          humanClick(nextCard.anchor);
          const opened = await waitFor(() => document.querySelector('[data-e2e="browse-close"], [data-e2e="browse-video"]'), 5000);
          if (opened) {
            await sleep(600);
            return true;
          }
        }
        return false;
      }

      window.__RS_ENGINE__ = {
        reportAccount,
        startScan,
        startDelete,
        pause: function() { state.paused = true; },
        resume: function() { state.paused = false; },
        stop: function() { state.stop = true; state.paused = false; }
      };

      window.__RS_ENGINE__.reportAccount();
    })();
  """.trimIndent()
}
