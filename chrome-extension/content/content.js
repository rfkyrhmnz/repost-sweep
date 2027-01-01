/**
 * RepostSweep Content Script
 * Runs inside https://www.tiktok.com/* in an isolated extension world.
 * Handles login status inspection, Reposts tab navigation, scanning, and safe bulk removal.
 */
(function initRepostSweepContent() {
  'use strict';

  if (window.__REPOST_SWEEP_CONTENT_LOADED__) {
    return;
  }
  window.__REPOST_SWEEP_CONTENT_LOADED__ = true;

  const S = globalThis.RepostSweepSelectors;
  if (!S) {
    console.warn('[RepostSweep] Selectors engine missing.');
    return;
  }

  const AUTO_REPOST_FLAG_KEY = 'repostSweep_autoOpenRepostTab';
  const MAX_AUTO_FLAG_AGE_MS = 18000;

  const engine = {
    mode: 'idle', // 'idle' | 'scanning' | 'deleting' | 'paused' | 'captcha_paused'
    stopRequested: false,
    pauseRequested: false,
    captchaInfo: null,
    settings: {
      minDelaySec: 2.5,
      maxDelaySec: 4.5,
      cooldownEnabled: true,
      cooldownEvery: 25,
      cooldownSec: 12,
      maxPerSession: 0,
      dryRun: false
    },
    scannedMap: new Map(), // key -> item
    processedKeys: new Set(),
    stats: {
      totalScanned: 0,
      deleted: 0,
      dryRunCount: 0,
      failed: 0,
      remaining: 0,
      currentDelayMs: 0,
      cooldownActive: false,
      currentAction: 'Siap'
    }
  };

  function sendMessageSafe(payload) {
    try {
      chrome.runtime.sendMessage(payload, () => {
        // Silence unchecked runtime.lastError if sidepanel is closed
        void chrome.runtime.lastError;
      });
    } catch {
      // Ignore if extension context was invalidated during reload
    }
  }

  function emitLog(level, message, extra = {}) {
    sendMessageSafe({
      type: 'LOG_ENTRY',
      entry: {
        timestamp: new Date().toISOString(),
        level, // 'info' | 'scan' | 'success' | 'wait' | 'warn' | 'error'
        message,
        ...extra
      }
    });
  }

  function emitState(extra = {}) {
    const account = S.detectAccountState(document, window.location);
    recomputeRemaining();
    sendMessageSafe({
      type: 'ENGINE_STATE',
      mode: engine.mode,
      account,
      stats: { ...engine.stats },
      captchaInfo: engine.captchaInfo,
      ...extra
    });
  }

  function recomputeRemaining() {
    const total = engine.scannedMap.size;
    let queued = 0;
    for (const item of engine.scannedMap.values()) {
      if (item.status === 'queued') queued += 1;
    }
    engine.stats.totalScanned = total;
    engine.stats.remaining = queued;
  }

  function computeHumanDelayMs(minSec, maxSec) {
    const safeMin = Math.max(0.5, Number(minSec) || 2.5);
    const safeMax = Math.max(safeMin, Number(maxSec) || 4.5);
    const factor = (Math.random() + Math.random()) / 2;
    return Math.round((safeMin + (safeMax - safeMin) * factor) * 1000);
  }

  function sleepRaw(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms));
  }

  /**
   * Interruptible sleep that responds quickly to Stop, Pause, and CAPTCHA checks.
   */
  async function sleepInterruptible(ms, options = {}) {
    const { countdown = false, checkSafety = true } = options;
    let remaining = Math.max(0, ms);
    let lastBroadcast = 0;

    while (remaining > 0) {
      if (engine.stopRequested) {
        engine.stats.currentDelayMs = 0;
        return false;
      }

      if (engine.pauseRequested) {
        await waitWhilePaused();
        if (engine.stopRequested) {
          engine.stats.currentDelayMs = 0;
          return false;
        }
      }

      if (checkSafety) {
        const safety = S.detectCaptchaOrRateLimit(document);
        if (safety.detected) {
          await handleSafetyPause(safety);
          if (engine.stopRequested) return false;
        }
      }

      const slice = Math.min(200, remaining);
      if (countdown) {
        engine.stats.currentDelayMs = remaining;
        const now = Date.now();
        if (now - lastBroadcast >= 450) {
          lastBroadcast = now;
          emitState();
        }
      }

      await sleepRaw(slice);
      remaining -= slice;
    }

    if (countdown) {
      engine.stats.currentDelayMs = 0;
      emitState();
    }
    return true;
  }

  async function handleSafetyPause(safety) {
    engine.pauseRequested = true;
    engine.mode = 'captcha_paused';
    engine.captchaInfo = safety;
    engine.stats.currentAction =
      safety.type === 'captcha'
        ? 'Dijeda: selesaikan verifikasi TikTok manual'
        : 'Dijeda: rate limit terdeteksi';
    emitLog('warn', safety.message);
    emitState();
    await waitWhilePaused();
  }

  async function waitWhilePaused() {
    while (engine.pauseRequested && !engine.stopRequested) {
      await sleepRaw(250);
    }
    if (!engine.stopRequested && (engine.mode === 'paused' || engine.mode === 'captcha_paused')) {
      engine.captchaInfo = null;
      engine.mode = 'deleting';
      emitState();
    }
  }

  async function waitForCondition(predicate, timeoutMs = 5000, intervalMs = 200) {
    const start = Date.now();
    while (Date.now() - start < timeoutMs) {
      if (engine.stopRequested) return null;
      const result = predicate();
      if (result) return result;
      await sleepRaw(intervalMs);
    }
    return null;
  }

  function simulateHover(el) {
    if (!el) return;
    const opts = { bubbles: true, cancelable: true, view: window };
    el.dispatchEvent(new PointerEvent('pointerenter', opts));
    el.dispatchEvent(new PointerEvent('pointerover', opts));
    el.dispatchEvent(new MouseEvent('mouseenter', opts));
    el.dispatchEvent(new MouseEvent('mouseover', opts));
  }

  function simulateHumanClick(el) {
    if (!el) return;
    try {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' });
    } catch {
      // ignore scroll errors
    }
    const opts = { bubbles: true, cancelable: true, view: window };
    el.dispatchEvent(new PointerEvent('pointerover', opts));
    el.dispatchEvent(new MouseEvent('mouseover', opts));
    el.dispatchEvent(new MouseEvent('mousedown', opts));
    el.dispatchEvent(new MouseEvent('mouseup', opts));
    el.click();
  }

  function serializeCard(card) {
    return {
      videoId: card.videoId || '',
      author: card.author || '',
      type: card.type || 'video',
      url: card.url || '',
      description: card.description || '',
      views: card.views || '',
      thumbnail: card.thumbnail || '',
      status: 'queued',
      scannedAt: new Date().toISOString(),
      deletedAt: null,
      errorNote: ''
    };
  }

  function registerScannedCards(cards) {
    const newlyFound = [];
    for (const card of cards) {
      const key = card.videoId || card.url;
      if (!key) continue;
      if (!engine.scannedMap.has(key)) {
        const serialized = serializeCard(card);
        engine.scannedMap.set(key, serialized);
        newlyFound.push(serialized);
      } else {
        const existing = engine.scannedMap.get(key);
        if (!existing.description && card.description) existing.description = card.description;
        if (!existing.views && card.views) existing.views = card.views;
        if (!existing.thumbnail && card.thumbnail) existing.thumbnail = card.thumbnail;
      }
    }
    return newlyFound;
  }

  /**
   * Navigates to the logged-in user's profile and opens the Reposts tab.
   */
  async function goToRepostsTab() {
    const account = S.detectAccountState(document, window.location);
    if (!account.isLoggedIn) {
      return { ok: false, error: 'Kamu belum login di TikTok. Silakan login terlebih dahulu.' };
    }

    if (account.isOnOwnProfile && account.isOnRepostTab) {
      emitLog('info', 'Sudah berada di tab Repost profil kamu.');
      emitState();
      return { ok: true, alreadyThere: true, account };
    }

    if (account.isOnOwnProfile) {
      const tab = S.findRepostTab(document);
      if (!tab) {
        return {
          ok: false,
          error: 'Tab Repost tidak ditemukan di halaman profil ini. Coba refresh halaman TikTok.'
        };
      }
      emitLog('info', 'Membuka tab Repost di profil...');
      simulateHumanClick(tab);
      await waitForCondition(
        () =>
          S.isRepostTabActive(document) ||
          S.extractRepostCards(document).length > 0 ||
          S.isEmptyRepostList(document),
        6000,
        250
      );
      const updated = S.detectAccountState(document, window.location);
      emitState();
      return { ok: true, account: updated };
    }

    // Navigate from another TikTok page to the user's own profile
    try {
      sessionStorage.setItem(AUTO_REPOST_FLAG_KEY, String(Date.now()));
    } catch {
      // ignore storage quota issues
    }

    const profileLink = S.findProfileNavLink(document);
    if (profileLink) {
      emitLog('info', 'Menuju halaman Profil kamu...');
      simulateHumanClick(profileLink);
      // Wait for SPA route transition
      const reachedProfile = await waitForCondition(
        () => Boolean(S.findRepostTab(document)),
        7000,
        250
      );
      if (reachedProfile) {
        try {
          sessionStorage.removeItem(AUTO_REPOST_FLAG_KEY);
        } catch {
          // ignore
        }
        const tab = S.findRepostTab(document);
        if (tab) {
          simulateHumanClick(tab);
          await waitForCondition(
            () =>
              S.isRepostTabActive(document) ||
              S.extractRepostCards(document).length > 0 ||
              S.isEmptyRepostList(document),
            6000,
            250
          );
          emitLog('info', 'Berhasil membuka tab Repost.');
          emitState();
          return { ok: true, account: S.detectAccountState(document, window.location) };
        }
      }
      return { ok: true, navigating: true };
    }

    if (account.username) {
      emitLog('info', `Membuka profil @${account.username}...`);
      window.location.href = `https://www.tiktok.com/@${account.username}`;
      return { ok: true, navigating: true };
    }

    return {
      ok: false,
      error: 'Link profil tidak terdeteksi otomatis. Klik menu Profil di TikTok lalu buka tab Repost.'
    };
  }

  /**
   * Ensures Reposts tab is open before scanning or deleting.
   */
  async function ensureOnRepostsTab() {
    let account = S.detectAccountState(document, window.location);
    if (!account.isLoggedIn) {
      throw new Error('Akun TikTok belum login. Klik "Login ke TikTok" terlebih dahulu.');
    }

    if (!account.isOnOwnProfile) {
      const navResult = await goToRepostsTab();
      if (!navResult.ok) {
        throw new Error(navResult.error || 'Gagal membuka halaman profil.');
      }
      if (navResult.navigating) {
        throw new Error('Sedang berpindah ke profil kamu. Tunggu halaman selesai dimuat lalu klik Scan lagi.');
      }
      account = S.detectAccountState(document, window.location);
    }

    if (!account.isOnRepostTab) {
      const tab = S.findRepostTab(document);
      if (!tab) {
        throw new Error('Tab Repost tidak ditemukan. Pastikan kamu berada di halaman profil sendiri.');
      }
      simulateHumanClick(tab);
      await waitForCondition(
        () =>
          S.isRepostTabActive(document) ||
          S.extractRepostCards(document).length > 0 ||
          S.isEmptyRepostList(document),
        6000,
        250
      );
      await sleepRaw(500);
    }
  }

  /**
   * Scans the Reposts tab by scrolling smoothly to discover all reposted videos.
   */
  async function runScan(options = {}) {
    if (engine.mode === 'scanning' || engine.mode === 'deleting') {
      return { ok: false, error: 'Proses lain sedang berjalan.' };
    }

    engine.stopRequested = false;
    engine.pauseRequested = false;
    engine.captchaInfo = null;
    engine.mode = 'scanning';
    engine.stats.currentAction = 'Memeriksa tab Repost...';
    emitState();

    try {
      await ensureOnRepostsTab();

      if (options.reset !== false) {
        engine.scannedMap.clear();
        engine.processedKeys.clear();
        engine.stats.deleted = 0;
        engine.stats.dryRunCount = 0;
        engine.stats.failed = 0;
      }

      // Close any open video modal before scanning the grid
      const closeBtn = S.findCloseModalButton(document);
      if (closeBtn) {
        simulateHumanClick(closeBtn);
        await sleepRaw(500);
      }

      window.scrollTo({ top: 0, behavior: 'smooth' });
      await sleepRaw(600);

      emitLog('scan', 'Mulai memindai seluruh daftar repost di profil...');
      engine.stats.currentAction = 'Memindai video repost...';
      emitState();

      let staleRounds = 0;
      let lastScrollHeight = document.documentElement.scrollHeight;
      let round = 0;
      const MAX_STALE_ROUNDS = 4;
      const MAX_ROUNDS = 400; // Safety cap (~400 scroll steps)

      while (!engine.stopRequested && staleRounds < MAX_STALE_ROUNDS && round < MAX_ROUNDS) {
        round += 1;

        const safety = S.detectCaptchaOrRateLimit(document);
        if (safety.detected) {
          await handleSafetyPause(safety);
          if (engine.stopRequested) break;
        }

        const cards = S.extractRepostCards(document);
        const newlyFound = registerScannedCards(cards);
        recomputeRemaining();

        if (newlyFound.length > 0) {
          staleRounds = 0;
          emitLog('scan', `Ditemukan +${newlyFound.length} repost (total: ${engine.scannedMap.size}).`);
          sendMessageSafe({
            type: 'SCAN_BATCH',
            items: newlyFound,
            total: engine.scannedMap.size
          });
          emitState();
        } else if (engine.scannedMap.size === 0 && S.isEmptyRepostList(document)) {
          emitLog('info', 'Tab Repost kamu sudah kosong (0 video repost).');
          break;
        }

        // Scroll down smoothly to trigger TikTok's lazy loader
        const scrollStep = Math.max(520, Math.round(window.innerHeight * 0.85));
        window.scrollBy({ top: scrollStep, behavior: 'smooth' });

        const ok = await sleepInterruptible(1100 + Math.round(Math.random() * 450), {
          countdown: false,
          checkSafety: true
        });
        if (!ok) break;

        const newScrollHeight = document.documentElement.scrollHeight;
        const postCards = S.extractRepostCards(document);
        const postNewlyFound = registerScannedCards(postCards);

        if (postNewlyFound.length > 0) {
          staleRounds = 0;
          recomputeRemaining();
          emitLog('scan', `Ditemukan +${postNewlyFound.length} repost (total: ${engine.scannedMap.size}).`);
          sendMessageSafe({
            type: 'SCAN_BATCH',
            items: postNewlyFound,
            total: engine.scannedMap.size
          });
          emitState();
        } else if (newScrollHeight > lastScrollHeight + 20) {
          staleRounds = 0;
        } else {
          staleRounds += 1;
        }
        lastScrollHeight = newScrollHeight;
      }

      window.scrollTo({ top: 0, behavior: 'smooth' });
      recomputeRemaining();

      const allItems = Array.from(engine.scannedMap.values());
      const stoppedEarly = engine.stopRequested;
      engine.mode = 'idle';
      engine.stopRequested = false;
      engine.stats.currentAction = stoppedEarly
        ? `Scan dihentikan (${allItems.length} repost ditemukan)`
        : `Scan selesai (${allItems.length} repost ditemukan)`;

      emitLog(
        stoppedEarly ? 'warn' : 'success',
        stoppedEarly
          ? `Pemindaian dihentikan user. Terdeteksi sementara: ${allItems.length} repost.`
          : `Pemindaian selesai! Total ditemukan ${allItems.length} repost.`
      );

      sendMessageSafe({
        type: 'SCAN_COMPLETE',
        items: allItems,
        stoppedEarly
      });
      emitState();
      return { ok: true, total: allItems.length };
    } catch (err) {
      engine.mode = 'idle';
      engine.stopRequested = false;
      engine.stats.currentAction = 'Scan gagal';
      emitLog('error', err.message || 'Terjadi kesalahan saat scan repost.');
      emitState();
      return { ok: false, error: err.message };
    }
  }

  /**
   * Attempts to click "Remove repost" on the currently open video view.
   * Returns { removed: boolean, reason: string }
   */
  async function performUnrepostOnCurrentVideo(currentKey) {
    // 1. Check direct visible Remove Repost button first
    const direct = S.findDirectRemoveRepostButton(document);
    if (direct && direct.element) {
      simulateHumanClick(direct.element);
      await sleepRaw(650);
      return verifyRemovalOutcome('Tombol Remove Repost langsung diklik.');
    }

    // 2. Find Share button inside modal / video view
    const shareBtn = await waitForCondition(() => S.findShareButton(document), 3000, 200);
    if (!shareBtn) {
      return { removed: false, reason: 'Tombol Share / Repost tidak ditemukan pada video ini.' };
    }

    // Try hover first (TikTok desktop often reveals Share menu on hover)
    simulateHover(shareBtn);
    let menuHit = await waitForCondition(
      () => S.findRemoveRepostInShareMenu(document, true),
      1000,
      150
    );

    // If hover didn't open the share flyout, click the Share button
    if (!menuHit) {
      simulateHumanClick(shareBtn);
      menuHit = await waitForCondition(
        () => S.findRemoveRepostInShareMenu(document, true),
        1800,
        150
      );
    }

    if (!menuHit || !menuHit.element) {
      return { removed: false, reason: 'Opsi "Remove repost" tidak muncul di menu Share.' };
    }

    // Extra safety guard: if button text explicitly says only "Repost" (meaning already unreposted), skip instead of re-reposting!
    if (menuHit.confidence === 'ambiguous-toggle') {
      const knownRepost = engine.scannedMap.has(currentKey);
      if (!knownRepost) {
        return {
          removed: false,
          reason: 'Status tombol ambigu ("Repost" saja) — dilewati agar tidak repost ulang.'
        };
      }
      // Even for known items, if explicit "Repost" text appears without "Remove", it may already be removed
      return {
        removed: false,
        alreadyUnreposted: true,
        reason: 'Video tampaknya sudah tidak di-repost (label tombol bukan "Remove repost").'
      };
    }

    simulateHumanClick(menuHit.element);
    await sleepRaw(700);
    return verifyRemovalOutcome('Opsi Remove Repost di menu Share berhasil diklik.');
  }

  function verifyRemovalOutcome(defaultReason) {
    const safety = S.detectCaptchaOrRateLimit(document);
    if (safety.detected) {
      return { removed: false, safetyTriggered: safety, reason: safety.message };
    }
    const toastSeen = S.detectRemovalToast(document);
    return {
      removed: true,
      toastSeen,
      reason: toastSeen ? 'Terkonfirmasi oleh notifikasi TikTok.' : defaultReason
    };
  }

  function getActiveVideoMeta(fallbackCard = null) {
    const parsed = S.parseVideoUrl(window.location.href);
    const key = parsed?.videoId || parsed?.canonicalUrl || fallbackCard?.videoId || fallbackCard?.url || null;
    if (key && engine.scannedMap.has(key)) {
      return { key, item: engine.scannedMap.get(key) };
    }

    if (parsed) {
      const item = {
        videoId: parsed.videoId,
        author: parsed.author,
        type: parsed.type,
        url: parsed.canonicalUrl,
        description:
          document.querySelector('[data-e2e="browse-video-desc"]')?.textContent?.trim() ||
          fallbackCard?.description ||
          '',
        views: fallbackCard?.views || '',
        thumbnail: fallbackCard?.thumbnail || '',
        status: 'queued',
        scannedAt: new Date().toISOString(),
        deletedAt: null,
        errorNote: ''
      };
      engine.scannedMap.set(parsed.videoId, item);
      return { key: parsed.videoId, item };
    }

    if (fallbackCard) {
      const fbKey = fallbackCard.videoId || fallbackCard.url;
      if (fbKey && !engine.scannedMap.has(fbKey)) {
        engine.scannedMap.set(fbKey, serializeCard(fallbackCard));
      }
      return { key: fbKey, item: engine.scannedMap.get(fbKey) };
    }

    return { key: null, item: null };
  }

  function findNextUnprocessedCard() {
    const cards = S.extractRepostCards(document);
    registerScannedCards(cards);
    for (const card of cards) {
      const key = card.videoId || card.url;
      if (!key) continue;
      const stored = engine.scannedMap.get(key);
      if (!engine.processedKeys.has(key) && (!stored || stored.status === 'queued')) {
        return card;
      }
    }
    return null;
  }

  /**
   * Bulk deletes reposted videos with human-like randomized delays, cooldown pauses,
   * CAPTCHA auto-pause, and live Pause/Resume/Stop control.
   */
  async function runDeleteAll(settings = {}) {
    if (engine.mode === 'deleting' || engine.mode === 'scanning') {
      return { ok: false, error: 'Proses lain sedang berjalan.' };
    }

    engine.settings = { ...engine.settings, ...settings };
    engine.stopRequested = false;
    engine.pauseRequested = false;
    engine.captchaInfo = null;

    // Reset previous dry-run items back to queued so user can run real deletion right after simulating
    let resetAnyDryRun = false;
    for (const [k, item] of engine.scannedMap.entries()) {
      if (item.status === 'dry_run') {
        item.status = 'queued';
        item.deletedAt = null;
        item.errorNote = '';
        engine.processedKeys.delete(k);
        resetAnyDryRun = true;
      }
    }
    if (resetAnyDryRun) {
      engine.stats.dryRunCount = 0;
      recomputeRemaining();
      sendMessageSafe({
        type: 'ITEMS_SYNC',
        items: Array.from(engine.scannedMap.values())
      });
    }

    engine.mode = 'deleting';
    engine.stats.currentAction = 'Menyiapkan penghapusan repost...';
    emitState();

    let sessionProcessed = 0;
    const maxLimit = Number(engine.settings.maxPerSession) > 0 ? Number(engine.settings.maxPerSession) : Infinity;

    try {
      await ensureOnRepostsTab();

      // Ensure we know at least currently rendered cards if user skipped Scan
      const initialCards = S.extractRepostCards(document);
      if (initialCards.length > 0) {
        const added = registerScannedCards(initialCards);
        if (added.length > 0) {
          sendMessageSafe({ type: 'SCAN_BATCH', items: added, total: engine.scannedMap.size });
        }
      }

      if (engine.scannedMap.size === 0 && S.isEmptyRepostList(document)) {
        engine.mode = 'idle';
        engine.stats.currentAction = 'Tidak ada repost untuk dihapus';
        emitLog('info', 'Tab Repost sudah kosong. Tidak ada yang perlu dihapus.');
        emitState();
        return { ok: true, deleted: 0 };
      }

      const modeLabel = engine.settings.dryRun ? '[MODE SIMULASI / DRY RUN]' : '[MODE HAPUS AKTIF]';
      emitLog(
        'info',
        `${modeLabel} Memulai proses hapus repost (jeda ${engine.settings.minDelaySec}–${engine.settings.maxDelaySec}d${
          maxLimit < Infinity ? `, batas ${maxLimit} video` : ', semua video'
        }).`
      );

      let fallbackCard = null;
      let consecutiveMisses = 0;

      while (!engine.stopRequested && sessionProcessed < maxLimit) {
        if (engine.pauseRequested) {
          await waitWhilePaused();
          if (engine.stopRequested) break;
        }

        const safetyBefore = S.detectCaptchaOrRateLimit(document);
        if (safetyBefore.detected) {
          await handleSafetyPause(safetyBefore);
          if (engine.stopRequested) break;
        }

        // Open a video modal if none is open yet
        if (!S.isVideoModalOpen(document, window.location)) {
          const nextCard = findNextUnprocessedCard();
          if (!nextCard) {
            // Try scrolling slightly in case more cards are lazy-loaded below
            window.scrollBy({ top: 700, behavior: 'smooth' });
            await sleepRaw(1100);
            const afterScrollCard = findNextUnprocessedCard();
            if (!afterScrollCard) {
              emitLog('info', 'Semua repost pada tab sudah selesai diproses.');
              break;
            }
            fallbackCard = afterScrollCard;
            simulateHumanClick(afterScrollCard.anchor || afterScrollCard.element);
          } else {
            fallbackCard = nextCard;
            simulateHumanClick(nextCard.anchor || nextCard.element);
          }

          const opened = await waitForCondition(
            () => S.isVideoModalOpen(document, window.location),
            6000,
            200
          );
          if (!opened) {
            consecutiveMisses += 1;
            emitLog('warn', 'Gagal membuka pratinjau video. Mencoba ulang...');
            if (consecutiveMisses >= 3) {
              emitLog('error', 'Terlalu banyak kegagalan membuka video. Proses dihentikan agar aman.');
              break;
            }
            continue;
          }
          consecutiveMisses = 0;
          await sleepRaw(750);
        }

        const { key, item } = getActiveVideoMeta(fallbackCard);
        if (!key || !item) {
          emitLog('warn', 'Metadata video aktif tidak terbaca, mencoba lanjut ke video berikutnya...');
          const moved = await moveToNextVideo(null);
          if (!moved) break;
          continue;
        }

        if (engine.processedKeys.has(key)) {
          const moved = await moveToNextVideo(key);
          if (!moved) break;
          continue;
        }

        const label = item.author ? `@${item.author} (${item.videoId || 'video'})` : item.videoId || item.url;
        engine.stats.currentAction = engine.settings.dryRun
          ? `Simulasi: ${label}`
          : `Menghapus repost ${label}...`;
        emitState();

        if (engine.settings.dryRun) {
          engine.processedKeys.add(key);
          item.status = 'dry_run';
          item.deletedAt = new Date().toISOString();
          item.errorNote = 'Simulasi (tidak dihapus sungguhan)';
          engine.stats.dryRunCount += 1;
          sessionProcessed += 1;
          recomputeRemaining();
          emitLog('success', `[Dry Run] Simulasi hapus repost ${label}.`);
          sendMessageSafe({ type: 'ITEM_UPDATED', item: { ...item } });
          emitState();
        } else {
          const outcome = await performUnrepostOnCurrentVideo(key);

          if (outcome.safetyTriggered) {
            // Do NOT mark processed so it can be retried after manual verification / cooldown
            await handleSafetyPause(outcome.safetyTriggered);
            if (engine.stopRequested) break;
            continue;
          }

          engine.processedKeys.add(key);
          sessionProcessed += 1;

          if (outcome.removed) {
            item.status = 'deleted';
            item.deletedAt = new Date().toISOString();
            item.errorNote = '';
            engine.stats.deleted += 1;
            emitLog('success', `Berhasil hapus repost ${label}.`);
          } else {
            item.status = 'failed';
            item.errorNote = outcome.reason || 'Gagal menghapus repost';
            engine.stats.failed += 1;
            emitLog('warn', `Dilewati ${label}: ${item.errorNote}`);
          }

          recomputeRemaining();
          sendMessageSafe({ type: 'ITEM_UPDATED', item: { ...item } });
          emitState();
        }

        if (engine.stopRequested || sessionProcessed >= maxLimit) {
          break;
        }

        // Apply human-like randomized anti-limit delay
        const delayMs = computeHumanDelayMs(engine.settings.minDelaySec, engine.settings.maxDelaySec);
        const takeCooldown =
          engine.settings.cooldownEnabled &&
          Number(engine.settings.cooldownEvery) > 0 &&
          sessionProcessed % Number(engine.settings.cooldownEvery) === 0;

        if (takeCooldown) {
          const cooldownMs = Math.max(5, Number(engine.settings.cooldownSec) || 12) * 1000;
          engine.stats.cooldownActive = true;
          engine.stats.currentAction = `Istirahat anti-limit (${Math.round(cooldownMs / 1000)}d)...`;
          emitLog(
            'wait',
            `Istirahat otomatis ${Math.round(cooldownMs / 1000)} detik setelah ${sessionProcessed} video agar aman dari limit TikTok.`
          );
          emitState();
          const okCool = await sleepInterruptible(cooldownMs, { countdown: true, checkSafety: true });
          engine.stats.cooldownActive = false;
          if (!okCool) break;
        } else {
          engine.stats.currentAction = `Menunggu jeda aman (${(delayMs / 1000).toFixed(1)}d)...`;
          emitLog('wait', `Jeda acak ${(delayMs / 1000).toFixed(1)} detik sebelum video berikutnya.`);
          const okDelay = await sleepInterruptible(delayMs, { countdown: true, checkSafety: true });
          if (!okDelay) break;
        }

        // Advance to next video
        const moved = await moveToNextVideo(key);
        if (!moved) {
          emitLog('info', 'Tidak ada video repost tersisa di daftar.');
          break;
        }
      }

      // Close modal cleanly at the end
      const closeBtn = S.findCloseModalButton(document);
      if (closeBtn) {
        simulateHumanClick(closeBtn);
        await sleepRaw(450);
      }

      const stoppedByUser = engine.stopRequested;
      engine.mode = 'idle';
      engine.stopRequested = false;
      engine.pauseRequested = false;
      engine.stats.currentDelayMs = 0;
      engine.stats.cooldownActive = false;
      recomputeRemaining();

      const summaryMsg = engine.settings.dryRun
        ? `Simulasi selesai: ${engine.stats.dryRunCount} repost diproses.`
        : stoppedByUser
          ? `Dihentikan oleh user. Terhapus: ${engine.stats.deleted}, Gagal/Lewat: ${engine.stats.failed}.`
          : sessionProcessed >= maxLimit && maxLimit < Infinity
            ? `Batas sesi (${maxLimit} video) tercapai! Terhapus: ${engine.stats.deleted}, Gagal/Lewat: ${engine.stats.failed}.`
            : `Selesai! Total terhapus: ${engine.stats.deleted}, Gagal/Lewat: ${engine.stats.failed}.`;

      engine.stats.currentAction = summaryMsg;
      emitLog(stoppedByUser ? 'warn' : 'success', summaryMsg);
      sendMessageSafe({
        type: 'DELETE_COMPLETE',
        stoppedByUser,
        stats: { ...engine.stats },
        items: Array.from(engine.scannedMap.values())
      });
      emitState();
      return { ok: true, stats: { ...engine.stats } };
    } catch (err) {
      engine.mode = 'idle';
      engine.stopRequested = false;
      engine.pauseRequested = false;
      engine.stats.currentDelayMs = 0;
      engine.stats.currentAction = 'Error saat menghapus repost';
      emitLog('error', err.message || 'Terjadi kesalahan saat menghapus repost.');
      emitState();
      return { ok: false, error: err.message };
    }
  }

  /**
   * Advances to the next reposted video inside the cinema modal, or falls back
   * to closing the modal and selecting the next unprocessed card from the grid.
   */
  async function moveToNextVideo(previousKey) {
    const prevUrl = window.location.href;
    const nextBtn = S.findNextVideoButton(document);

    if (nextBtn) {
      simulateHumanClick(nextBtn);
      const changed = await waitForCondition(
        () => {
          const parsed = S.parseVideoUrl(window.location.href);
          if (window.location.href !== prevUrl) return true;
          if (parsed && parsed.videoId && parsed.videoId !== previousKey) return true;
          return false;
        },
        3200,
        200
      );
      if (changed) {
        await sleepRaw(500);
        return true;
      }
    }

    // Fallback: close modal and inspect the grid for remaining unprocessed cards
    const closeBtn = S.findCloseModalButton(document);
    if (closeBtn) {
      simulateHumanClick(closeBtn);
      await sleepRaw(750);
    }

    const nextCard = findNextUnprocessedCard();
    if (nextCard) {
      simulateHumanClick(nextCard.anchor || nextCard.element);
      const opened = await waitForCondition(
        () => S.isVideoModalOpen(document, window.location),
        5000,
        200
      );
      if (opened) {
        await sleepRaw(600);
        return true;
      }
    }
    return false;
  }

  /**
   * Handles pending one-shot auto-open Reposts tab after full profile navigation.
   */
  async function checkPendingAutoOpenRepostTab() {
    try {
      const stamp = Number(sessionStorage.getItem(AUTO_REPOST_FLAG_KEY) || 0);
      if (!stamp || Date.now() - stamp > MAX_AUTO_FLAG_AGE_MS) {
        sessionStorage.removeItem(AUTO_REPOST_FLAG_KEY);
        return;
      }
      const tab = await waitForCondition(() => S.findRepostTab(document), 6000, 300);
      sessionStorage.removeItem(AUTO_REPOST_FLAG_KEY);
      if (tab && !S.isRepostTabActive(document, tab)) {
        simulateHumanClick(tab);
        await sleepRaw(600);
        emitLog('info', 'Otomatis membuka tab Repost setelah berpindah ke profil.');
        emitState();
      }
    } catch {
      // ignore
    }
  }

  // Listen to messages from Side Panel / Background Service Worker
  chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
    if (!message || typeof message.type !== 'string') return false;

    switch (message.type) {
      case 'PING':
        sendResponse({ ok: true, loaded: true });
        return false;

      case 'GET_STATUS': {
        const account = S.detectAccountState(document, window.location);
        recomputeRemaining();
        sendResponse({
          ok: true,
          mode: engine.mode,
          account,
          stats: { ...engine.stats },
          captchaInfo: engine.captchaInfo,
          items: Array.from(engine.scannedMap.values())
        });
        return false;
      }

      case 'GO_TO_REPOSTS':
        goToRepostsTab().then(sendResponse);
        return true;

      case 'START_SCAN':
        runScan(message.options || {});
        sendResponse({ ok: true, started: true });
        return false;

      case 'STOP_SCAN':
        if (engine.mode === 'scanning') {
          engine.stopRequested = true;
          engine.pauseRequested = false;
          emitLog('warn', 'Menghentikan pemindaian...');
        }
        sendResponse({ ok: true });
        return false;

      case 'START_DELETE':
        runDeleteAll(message.settings || {});
        sendResponse({ ok: true, started: true });
        return false;

      case 'PAUSE_DELETE':
        if (engine.mode === 'deleting') {
          engine.pauseRequested = true;
          engine.mode = 'paused';
          engine.stats.currentAction = 'Dijeda oleh user';
          emitLog('warn', 'Penghapusan dijeda. Klik Lanjutkan kapan saja.');
          emitState();
        }
        sendResponse({ ok: true });
        return false;

      case 'RESUME_DELETE':
        if (engine.mode === 'paused' || engine.mode === 'captcha_paused') {
          engine.pauseRequested = false;
          engine.captchaInfo = null;
          engine.mode = 'deleting';
          engine.stats.currentAction = 'Melanjutkan penghapusan...';
          emitLog('info', 'Melanjutkan proses penghapusan repost...');
          emitState();
        }
        sendResponse({ ok: true });
        return false;

      case 'STOP_DELETE':
        if (engine.mode === 'deleting' || engine.mode === 'paused' || engine.mode === 'captcha_paused') {
          engine.stopRequested = true;
          engine.pauseRequested = false;
          engine.captchaInfo = null;
          emitLog('warn', 'Menghentikan proses penghapusan...');
          emitState();
        }
        sendResponse({ ok: true });
        return false;

      case 'RESET_SESSION':
        if (engine.mode === 'idle') {
          engine.scannedMap.clear();
          engine.processedKeys.clear();
          engine.stats.totalScanned = 0;
          engine.stats.deleted = 0;
          engine.stats.dryRunCount = 0;
          engine.stats.failed = 0;
          engine.stats.remaining = 0;
          engine.stats.currentAction = 'Siap';
          emitState();
        }
        sendResponse({ ok: true });
        return false;

      default:
        return false;
    }
  });

  // Notify sidepanel when TikTok SPA URL changes (e.g., right after login or navigating to profile)
  let lastObservedUrl = window.location.href;
  setInterval(() => {
    if (window.location.href !== lastObservedUrl) {
      lastObservedUrl = window.location.href;
      emitState({ urlChanged: true });
    }
  }, 1500);

  checkPendingAutoOpenRepostTab();
  emitState({ ready: true });
})();
