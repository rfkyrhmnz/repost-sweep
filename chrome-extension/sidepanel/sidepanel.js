/**
 * RepostSweep Side Panel Controller
 * Manages UI state, TikTok session sync, real-time statistics/logs,
 * anti-limit settings persistence, and CSV/JSON export.
 */
import {
  STORAGE_KEYS,
  DEFAULT_SETTINGS,
  DELAY_PRESETS,
  estimateRemainingSeconds,
  formatDuration,
  formatTimestamp,
  formatFileDate,
  mergeScannedItems,
  buildExportCsv,
  buildExportJson,
  escapeHtml
} from '../shared/utils.js';

const MAX_LOG_ENTRIES = 250;

const state = {
  hasTikTokTab: false,
  isActiveTabTikTok: false,
  account: null,
  mode: 'idle', // 'idle' | 'scanning' | 'deleting' | 'paused' | 'captcha_paused'
  captchaInfo: null,
  stats: {
    totalScanned: 0,
    deleted: 0,
    dryRunCount: 0,
    failed: 0,
    remaining: 0,
    currentDelayMs: 0,
    cooldownActive: false,
    currentAction: 'Siap memindai repost kamu'
  },
  settings: { ...DEFAULT_SETTINGS },
  items: [],
  logs: [],
  activeTab: 'logs',
  searchQuery: ''
};

// Cached DOM elements
const els = {
  statusBadge: document.getElementById('statusBadge'),
  statusBadgeText: document.getElementById('statusBadgeText'),
  accountAvatar: document.getElementById('accountAvatar'),
  accountName: document.getElementById('accountName'),
  accountTag: document.getElementById('accountTag'),
  accountHint: document.getElementById('accountHint'),
  accountActions: document.getElementById('accountActions'),
  btnRefreshStatus: document.getElementById('btnRefreshStatus'),
  btnOpenTikTok: document.getElementById('btnOpenTikTok'),
  btnLoginTikTok: document.getElementById('btnLoginTikTok'),
  btnGoToReposts: document.getElementById('btnGoToReposts'),

  captchaBanner: document.getElementById('captchaBanner'),
  captchaTitle: document.getElementById('captchaTitle'),
  captchaMessage: document.getElementById('captchaMessage'),
  btnCaptchaResume: document.getElementById('btnCaptchaResume'),
  btnCaptchaStop: document.getElementById('btnCaptchaStop'),

  statTotal: document.getElementById('statTotal'),
  statDeleted: document.getElementById('statDeleted'),
  statDeletedLabel: document.querySelector('.stat-green .stat-label'),
  statRemaining: document.getElementById('statRemaining'),
  statFailed: document.getElementById('statFailed'),

  currentActionText: document.getElementById('currentActionText'),
  progressPercent: document.getElementById('progressPercent'),
  progressBarTrack: document.getElementById('progressBarTrack'),
  progressBarFill: document.getElementById('progressBarFill'),
  etaText: document.getElementById('etaText'),
  delayCountdown: document.getElementById('delayCountdown'),
  dryRunBadge: document.getElementById('dryRunBadge'),

  idleControls: document.getElementById('idleControls'),
  scanControls: document.getElementById('scanControls'),
  deleteControls: document.getElementById('deleteControls'),
  confirmBox: document.getElementById('confirmBox'),
  confirmMessage: document.getElementById('confirmMessage'),
  btnScan: document.getElementById('btnScan'),
  btnDeleteAll: document.getElementById('btnDeleteAll'),
  btnConfirmCancel: document.getElementById('btnConfirmCancel'),
  btnConfirmProceed: document.getElementById('btnConfirmProceed'),
  btnStopScan: document.getElementById('btnStopScan'),
  btnPauseResume: document.getElementById('btnPauseResume'),
  btnStopDelete: document.getElementById('btnStopDelete'),

  btnToggleSettings: document.getElementById('btnToggleSettings'),
  settingsSummary: document.getElementById('settingsSummary'),
  settingsBody: document.getElementById('settingsBody'),
  presetChips: Array.from(document.querySelectorAll('.preset-chip')),
  inputMinDelay: document.getElementById('inputMinDelay'),
  inputMaxDelay: document.getElementById('inputMaxDelay'),
  inputMaxSession: document.getElementById('inputMaxSession'),
  toggleCooldown: document.getElementById('toggleCooldown'),
  toggleDryRun: document.getElementById('toggleDryRun'),

  tabBtnLogs: document.getElementById('tabBtnLogs'),
  tabBtnItems: document.getElementById('tabBtnItems'),
  logCountBadge: document.getElementById('logCountBadge'),
  itemCountBadge: document.getElementById('itemCountBadge'),
  panelLogs: document.getElementById('panelLogs'),
  panelItems: document.getElementById('panelItems'),
  logList: document.getElementById('logList'),
  itemsList: document.getElementById('itemsList'),
  btnClearLogs: document.getElementById('btnClearLogs'),
  inputSearchItems: document.getElementById('inputSearchItems'),

  selectExportScope: document.getElementById('selectExportScope'),
  btnExportCsv: document.getElementById('btnExportCsv'),
  btnExportJson: document.getElementById('btnExportJson'),
  btnResetData: document.getElementById('btnResetData')
};

/* ---------------- Storage Helpers ---------------- */

async function loadPersistedState() {
  try {
    const saved = await chrome.storage.local.get([
      STORAGE_KEYS.SETTINGS,
      STORAGE_KEYS.ITEMS,
      STORAGE_KEYS.LOGS
    ]);
    if (saved[STORAGE_KEYS.SETTINGS]) {
      state.settings = { ...DEFAULT_SETTINGS, ...saved[STORAGE_KEYS.SETTINGS] };
    }
    if (Array.isArray(saved[STORAGE_KEYS.ITEMS])) {
      state.items = saved[STORAGE_KEYS.ITEMS];
    }
    if (Array.isArray(saved[STORAGE_KEYS.LOGS])) {
      state.logs = saved[STORAGE_KEYS.LOGS].slice(-MAX_LOG_ENTRIES);
    }
  } catch {
    // Ignore storage read errors
  }
}

function persistSettings() {
  chrome.storage.local.set({ [STORAGE_KEYS.SETTINGS]: state.settings }).catch(() => {});
}

let persistItemsTimer = null;
function schedulePersistItems() {
  if (persistItemsTimer) clearTimeout(persistItemsTimer);
  persistItemsTimer = setTimeout(() => {
    chrome.storage.local.set({ [STORAGE_KEYS.ITEMS]: state.items }).catch(() => {});
  }, 350);
}

let persistLogsTimer = null;
function schedulePersistLogs() {
  if (persistLogsTimer) clearTimeout(persistLogsTimer);
  persistLogsTimer = setTimeout(() => {
    chrome.storage.local
      .set({ [STORAGE_KEYS.LOGS]: state.logs.slice(-MAX_LOG_ENTRIES) })
      .catch(() => {});
  }, 400);
}

/* ---------------- Messaging Helpers ---------------- */

function sendBgMessage(message) {
  return new Promise((resolve) => {
    try {
      chrome.runtime.sendMessage(message, (res) => {
        if (chrome.runtime.lastError) {
          resolve({ ok: false, error: chrome.runtime.lastError.message });
        } else {
          resolve(res || { ok: false });
        }
      });
    } catch (err) {
      resolve({ ok: false, error: err.message });
    }
  });
}

function appendLog(level, message, timestamp = new Date().toISOString()) {
  state.logs.push({ level, message, timestamp });
  if (state.logs.length > MAX_LOG_ENTRIES) {
    state.logs = state.logs.slice(-MAX_LOG_ENTRIES);
  }
  schedulePersistLogs();
  renderLogs();
}

/* ---------------- Sync & Actions ---------------- */

async function refreshTabStatus(silent = false) {
  const res = await sendBgMessage({ type: 'BG_GET_STATUS' });
  if (!res) return;

  state.hasTikTokTab = Boolean(res.hasTikTokTab);
  state.isActiveTabTikTok = Boolean(res.isActiveTabTikTok);

  if (res.ok && res.status) {
    state.account = res.status.account || null;
    state.mode = res.status.mode || 'idle';
    state.captchaInfo = res.status.captchaInfo || null;
    if (res.status.stats) {
      state.stats = { ...state.stats, ...res.status.stats };
    }
    if (Array.isArray(res.status.items) && res.status.items.length > 0) {
      state.items = mergeScannedItems(state.items, res.status.items);
      schedulePersistItems();
    }
  } else {
    state.account = null;
    if (!silent && res.error) {
      appendLog('warn', res.error);
    }
  }

  reconcileStatsFromItems();
  renderAll();
}

function reconcileStatsFromItems() {
  const totalFromItems = state.items.length;
  const deletedFromItems = state.items.filter((i) => i.status === 'deleted').length;
  const dryRunFromItems = state.items.filter((i) => i.status === 'dry_run').length;
  const failedFromItems = state.items.filter((i) => i.status === 'failed').length;
  const queuedFromItems = state.items.filter((i) => i.status === 'queued').length;

  state.stats.totalScanned = Math.max(state.stats.totalScanned, totalFromItems);
  state.stats.deleted = Math.max(state.stats.deleted, deletedFromItems);
  state.stats.dryRunCount = Math.max(state.stats.dryRunCount, dryRunFromItems);
  state.stats.failed = Math.max(state.stats.failed, failedFromItems);
  state.stats.remaining =
    totalFromItems > 0
      ? queuedFromItems
      : Math.max(0, state.stats.totalScanned - state.stats.deleted - state.stats.failed - state.stats.dryRunCount);
}

async function handleScanClick() {
  els.confirmBox.classList.add('hidden');
  appendLog('info', 'Mengirim perintah Scan Repost ke tab TikTok...');
  const res = await sendBgMessage({
    type: 'BG_FORWARD',
    payload: { type: 'START_SCAN', options: { reset: true } }
  });
  if (!res.ok) {
    appendLog('error', res.error || 'Gagal memulai scan.');
    return;
  }
  state.items = [];
  state.stats.totalScanned = 0;
  state.stats.deleted = 0;
  state.stats.dryRunCount = 0;
  state.stats.failed = 0;
  state.stats.remaining = 0;
  state.mode = 'scanning';
  schedulePersistItems();
  renderAll();
}

async function handleStopScanClick() {
  await sendBgMessage({ type: 'BG_FORWARD', payload: { type: 'STOP_SCAN' } });
}

function handleDeleteAllPrompt() {
  const remaining = state.stats.remaining;
  const limit = Number(state.settings.maxPerSession) || 0;
  const dryLabel = state.settings.dryRun ? ' (MODE SIMULASI — tidak menghapus sungguhan)' : '';
  const targetDesc =
    limit > 0
      ? `maksimal ${limit} repost`
      : remaining > 0
        ? `${remaining} repost yang terdeteksi`
        : 'semua repost di tab Repost kamu';

  els.confirmMessage.textContent = `Yakin mau memproses ${targetDesc}${dryLabel}? Jeda acak ${state.settings.minDelaySec}–${state.settings.maxDelaySec} detik per video akan diterapkan.`;
  els.confirmBox.classList.remove('hidden');
}

async function handleConfirmDeleteProceed() {
  els.confirmBox.classList.add('hidden');
  const res = await sendBgMessage({
    type: 'BG_FORWARD',
    payload: {
      type: 'START_DELETE',
      settings: { ...state.settings }
    }
  });
  if (!res.ok) {
    appendLog('error', res.error || 'Gagal memulai proses penghapusan.');
    return;
  }
  state.mode = 'deleting';
  renderAll();
}

async function handlePauseResumeClick() {
  const isPaused = state.mode === 'paused' || state.mode === 'captcha_paused';
  const cmd = isPaused ? 'RESUME_DELETE' : 'PAUSE_DELETE';
  await sendBgMessage({ type: 'BG_FORWARD', payload: { type: cmd } });
}

async function handleStopDeleteClick() {
  await sendBgMessage({ type: 'BG_FORWARD', payload: { type: 'STOP_DELETE' } });
}

/* ---------------- Export Handlers ---------------- */

function getExportRecords() {
  const scope = els.selectExportScope.value;
  if (scope === 'deleted') {
    return state.items.filter((i) => i.status === 'deleted' || i.status === 'dry_run');
  }
  return state.items;
}

function triggerDownload(filename, content, mimeType) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function handleExportCsv() {
  const records = getExportRecords();
  if (records.length === 0) {
    appendLog('warn', 'Belum ada data repost untuk di-export ke CSV.');
    return;
  }
  const csv = buildExportCsv(records);
  const stamp = formatFileDate();
  const scope = els.selectExportScope.value;
  const filename = `tiktok-reposts-${scope}-${stamp}.csv`;
  triggerDownload(filename, csv, 'text/csv;charset=utf-8;');
  appendLog('success', `Berhasil export ${records.length} data ke ${filename}.`);
}

function handleExportJson() {
  const records = getExportRecords();
  if (records.length === 0) {
    appendLog('warn', 'Belum ada data repost untuk di-export ke JSON.');
    return;
  }
  const json = buildExportJson(
    {
      username: state.account?.username || null,
      filter: els.selectExportScope.value
    },
    records
  );
  const stamp = formatFileDate();
  const scope = els.selectExportScope.value;
  const filename = `tiktok-reposts-${scope}-${stamp}.json`;
  triggerDownload(filename, json, 'application/json;charset=utf-8;');
  appendLog('success', `Berhasil export ${records.length} data ke ${filename}.`);
}

async function handleResetData() {
  if (state.mode !== 'idle') {
    appendLog('warn', 'Hentikan proses yang berjalan dulu sebelum mereset data.');
    return;
  }
  state.items = [];
  state.logs = [];
  state.stats = {
    totalScanned: 0,
    deleted: 0,
    dryRunCount: 0,
    failed: 0,
    remaining: 0,
    currentDelayMs: 0,
    cooldownActive: false,
    currentAction: 'Data sesi dibersihkan'
  };
  await chrome.storage.local.remove([STORAGE_KEYS.ITEMS, STORAGE_KEYS.LOGS]).catch(() => {});
  await sendBgMessage({ type: 'BG_FORWARD', payload: { type: 'RESET_SESSION' } });
  renderAll();
}

/* ---------------- Rendering ---------------- */

function renderAll() {
  renderStatusBadge();
  renderAccountCard();
  renderCaptchaBanner();
  renderStatsAndProgress();
  renderControls();
  renderSettingsInputs();
  renderLogs();
  renderItems();
}

function renderStatusBadge() {
  els.statusBadge.className = 'status-pill';

  if (state.mode === 'scanning') {
    els.statusBadge.classList.add('status-scanning');
    els.statusBadgeText.textContent = 'Scanning...';
    return;
  }
  if (state.mode === 'deleting') {
    els.statusBadge.classList.add('status-deleting');
    els.statusBadgeText.textContent = state.settings.dryRun ? 'Simulasi...' : 'Menghapus...';
    return;
  }
  if (state.mode === 'paused') {
    els.statusBadge.classList.add('status-paused');
    els.statusBadgeText.textContent = 'Dijeda';
    return;
  }
  if (state.mode === 'captcha_paused') {
    els.statusBadge.classList.add('status-warn');
    els.statusBadgeText.textContent = 'Verifikasi';
    return;
  }
  if (!state.hasTikTokTab) {
    els.statusBadge.classList.add('status-idle');
    els.statusBadgeText.textContent = 'Buka TikTok';
    return;
  }
  if (!state.account?.isLoggedIn) {
    els.statusBadge.classList.add('status-warn');
    els.statusBadgeText.textContent = 'Belum Login';
    return;
  }
  els.statusBadge.classList.add('status-ready');
  els.statusBadgeText.textContent = state.account.isOnRepostTab ? 'Siap' : 'Terhubung';
}

function renderAccountCard() {
  const acc = state.account;

  els.btnOpenTikTok.classList.add('hidden');
  els.btnLoginTikTok.classList.add('hidden');
  els.btnGoToReposts.classList.add('hidden');
  els.accountActions.classList.add('hidden');

  if (!state.hasTikTokTab) {
    els.accountAvatar.textContent = 'TT';
    els.accountName.textContent = 'TikTok belum terbuka';
    els.accountTag.textContent = 'Offline';
    els.accountTag.className = 'mini-tag tag-muted';
    els.accountHint.textContent = 'Buka tiktok.com lalu login dengan akun kamu untuk mulai.';
    els.accountActions.classList.remove('hidden');
    els.btnOpenTikTok.classList.remove('hidden');
    return;
  }

  if (!acc || !acc.isLoggedIn) {
    els.accountAvatar.textContent = '!';
    els.accountName.textContent = 'Belum Login TikTok';
    els.accountTag.textContent = 'Perlu Login';
    els.accountTag.className = 'mini-tag tag-amber';
    els.accountHint.textContent = 'Klik tombol di bawah untuk login manual di halaman resmi TikTok.';
    els.accountActions.classList.remove('hidden');
    els.btnLoginTikTok.classList.remove('hidden');
    return;
  }

  // Logged in!
  const handle = acc.username ? `@${acc.username}` : (acc.nickname || 'Akun TikTok Aktif');
  if (acc.avatarUrl) {
    els.accountAvatar.innerHTML = `<img src="${escapeHtml(acc.avatarUrl)}" alt="Avatar" />`;
  } else {
    const initials = (acc.username || 'TT').slice(0, 2).toUpperCase();
    els.accountAvatar.textContent = initials;
  }

  els.accountName.textContent = handle;

  if (acc.isOnOwnProfile && acc.isOnRepostTab) {
    els.accountTag.textContent = 'Tab Repost';
    els.accountTag.className = 'mini-tag tag-cyan';
    els.accountHint.textContent = acc.emptyRepostState
      ? 'Tab Repost kamu saat ini kosong (0 video).'
      : 'Siap! Klik Scan Repost untuk menghitung semua repost kamu.';
  } else {
    els.accountTag.textContent = 'Login Aktif';
    els.accountTag.className = 'mini-tag tag-green';
    els.accountHint.textContent = 'Buka tab Repost di profil kamu terlebih dahulu.';
    els.accountActions.classList.remove('hidden');
    els.btnGoToReposts.classList.remove('hidden');
  }
}

function renderCaptchaBanner() {
  if (state.mode === 'captcha_paused' && state.captchaInfo) {
    els.captchaBanner.classList.remove('hidden');
    els.captchaTitle.textContent =
      state.captchaInfo.type === 'rate_limit'
        ? 'Rate Limit TikTok Terdeteksi'
        : 'Verifikasi Keamanan (CAPTCHA)';
    els.captchaMessage.textContent = state.captchaInfo.message;
  } else {
    els.captchaBanner.classList.add('hidden');
  }
}

function renderStatsAndProgress() {
  const s = state.stats;
  const completedCount = state.settings.dryRun ? s.dryRunCount : s.deleted;

  els.statTotal.textContent = String(s.totalScanned);
  els.statDeleted.textContent = String(completedCount);
  if (els.statDeletedLabel) {
    els.statDeletedLabel.textContent = state.settings.dryRun ? 'Simulasi' : 'Terhapus';
  }
  els.statRemaining.textContent = String(s.remaining);
  els.statFailed.textContent = String(s.failed);

  const processed = completedCount + s.failed;
  const pct =
    s.totalScanned > 0
      ? Math.min(100, Math.round((processed / s.totalScanned) * 100))
      : state.mode === 'scanning'
        ? 15
        : 0;

  els.progressPercent.textContent = `${pct}%`;
  els.progressBarFill.style.width = `${pct}%`;
  els.progressBarTrack.setAttribute('aria-valuenow', String(pct));
  els.currentActionText.textContent = s.currentAction || 'Siap';

  // ETA estimation
  const effectiveRemaining =
    Number(state.settings.maxPerSession) > 0
      ? Math.min(s.remaining, Math.max(0, Number(state.settings.maxPerSession) - processed))
      : s.remaining;

  if (effectiveRemaining > 0) {
    const etaSec = estimateRemainingSeconds(effectiveRemaining, state.settings);
    els.etaText.textContent = `ETA: ~${formatDuration(etaSec)}`;
  } else {
    els.etaText.textContent = 'ETA: —';
  }

  // Live delay countdown badge
  if (s.currentDelayMs > 0 && state.mode === 'deleting') {
    els.delayCountdown.classList.remove('hidden');
    const secStr = (s.currentDelayMs / 1000).toFixed(1);
    els.delayCountdown.textContent = s.cooldownActive ? `Cooldown: ${secStr}d` : `Jeda: ${secStr}d`;
  } else {
    els.delayCountdown.classList.add('hidden');
  }

  els.dryRunBadge.classList.toggle('hidden', !state.settings.dryRun);
}

function renderControls() {
  const canOperate = Boolean(state.hasTikTokTab && state.account?.isLoggedIn);
  const isIdle = state.mode === 'idle';
  const isScanning = state.mode === 'scanning';
  const isDeletingOrPaused =
    state.mode === 'deleting' || state.mode === 'paused' || state.mode === 'captcha_paused';

  els.idleControls.classList.toggle('hidden', !isIdle);
  els.scanControls.classList.toggle('hidden', !isScanning);
  els.deleteControls.classList.toggle('hidden', !isDeletingOrPaused);

  if (!isIdle) {
    els.confirmBox.classList.add('hidden');
  }

  els.btnScan.disabled = !canOperate;
  els.btnDeleteAll.disabled = !canOperate;

  if (isDeletingOrPaused) {
    const isPaused = state.mode === 'paused' || state.mode === 'captcha_paused';
    els.btnPauseResume.textContent = isPaused ? 'Lanjutkan (Resume)' : 'Jeda (Pause)';
  }

  // Export buttons enabled when we have records
  const hasExportable = getExportRecords().length > 0;
  els.btnExportCsv.disabled = !hasExportable;
  els.btnExportJson.disabled = !hasExportable;
}

function renderSettingsInputs() {
  els.inputMinDelay.value = String(state.settings.minDelaySec);
  els.inputMaxDelay.value = String(state.settings.maxDelaySec);
  els.inputMaxSession.value = String(state.settings.maxPerSession);
  els.toggleCooldown.checked = Boolean(state.settings.cooldownEnabled);
  els.toggleDryRun.checked = Boolean(state.settings.dryRun);
  els.settingsSummary.textContent = `${state.settings.minDelaySec}–${state.settings.maxDelaySec}d${
    state.settings.dryRun ? ' • Simulasi' : ''
  }`;

  // Highlight active preset chip if matching
  for (const chip of els.presetChips) {
    const preset = DELAY_PRESETS[chip.dataset.preset];
    const matches =
      preset &&
      Number(state.settings.minDelaySec) === preset.minDelaySec &&
      Number(state.settings.maxDelaySec) === preset.maxDelaySec;
    chip.classList.toggle('active', Boolean(matches));
  }
}

function renderLogs() {
  els.logCountBadge.textContent = String(state.logs.length);
  if (state.logs.length === 0) {
    els.logList.innerHTML =
      '<div class="empty-state">Belum ada aktivitas. Buka TikTok dan klik Scan Repost.</div>';
    return;
  }

  // Show newest at bottom and auto-scroll
  const html = state.logs
    .map((entry) => {
      const time = formatTimestamp(entry.timestamp);
      const level = escapeHtml(entry.level || 'info');
      return `<div class="log-item level-${level}">
        <span class="log-time">${escapeHtml(time)}</span>
        <span class="log-msg">${escapeHtml(entry.message)}</span>
      </div>`;
    })
    .join('');

  els.logList.innerHTML = html;
  els.logList.scrollTop = els.logList.scrollHeight;
}

function renderItems() {
  els.itemCountBadge.textContent = String(state.items.length);
  const query = state.searchQuery.trim().toLowerCase();

  const filtered = query
    ? state.items.filter(
        (item) =>
          (item.author || '').toLowerCase().includes(query) ||
          (item.description || '').toLowerCase().includes(query) ||
          (item.videoId || '').includes(query)
      )
    : state.items;

  if (filtered.length === 0) {
    els.itemsList.innerHTML =
      state.items.length === 0
        ? '<div class="empty-state">Belum ada data repost. Klik "Scan Repost" dulu untuk melihat daftarnya.</div>'
        : '<div class="empty-state">Tidak ada repost yang cocok dengan pencarian.</div>';
    return;
  }

  const statusLabels = {
    queued: 'Antre',
    deleted: 'Terhapus',
    dry_run: 'Simulasi',
    failed: 'Gagal'
  };

  // Render up to 300 rows smoothly
  const visible = filtered.slice(0, 300);
  els.itemsList.innerHTML = visible
    .map((item) => {
      const authorLabel = item.author ? `@${item.author}` : `Video ${item.videoId || ''}`;
      const desc = item.description || item.url || 'Tanpa deskripsi';
      const st = item.status || 'queued';
      const stLabel = statusLabels[st] || st;
      return `<div class="repost-item">
        <div class="repost-meta">
          <a class="repost-author" href="${escapeHtml(item.url || '#')}" target="_blank" rel="noopener noreferrer">${escapeHtml(authorLabel)}</a>
          <div class="repost-desc" title="${escapeHtml(desc)}">${escapeHtml(desc)}</div>
        </div>
        <span class="item-status ${escapeHtml(st)}">${escapeHtml(stLabel)}</span>
      </div>`;
    })
    .join('');
}

/* ---------------- Event Listeners ---------------- */

function bindEvents() {
  els.btnRefreshStatus.addEventListener('click', () => refreshTabStatus(false));

  els.btnOpenTikTok.addEventListener('click', async () => {
    await sendBgMessage({ type: 'BG_OPEN_TIKTOK_HOME' });
    appendLog('info', 'Membuka halaman TikTok...');
  });

  els.btnLoginTikTok.addEventListener('click', async () => {
    await sendBgMessage({ type: 'BG_OPEN_TIKTOK_LOGIN' });
    appendLog('info', 'Membuka halaman Login TikTok. Selesaikan login lalu status akan terdeteksi otomatis.');
  });

  els.btnGoToReposts.addEventListener('click', async () => {
    appendLog('info', 'Mengarahkan ke tab Repost profil kamu...');
    const res = await sendBgMessage({
      type: 'BG_FORWARD',
      payload: { type: 'GO_TO_REPOSTS' }
    });
    if (!res.ok) {
      appendLog('warn', res.error || 'Gagal membuka tab Repost.');
    }
    setTimeout(() => refreshTabStatus(true), 900);
  });

  els.btnScan.addEventListener('click', handleScanClick);
  els.btnStopScan.addEventListener('click', handleStopScanClick);

  els.btnDeleteAll.addEventListener('click', handleDeleteAllPrompt);
  els.btnConfirmCancel.addEventListener('click', () => els.confirmBox.classList.add('hidden'));
  els.btnConfirmProceed.addEventListener('click', handleConfirmDeleteProceed);

  els.btnPauseResume.addEventListener('click', handlePauseResumeClick);
  els.btnStopDelete.addEventListener('click', handleStopDeleteClick);

  els.btnCaptchaResume.addEventListener('click', handlePauseResumeClick);
  els.btnCaptchaStop.addEventListener('click', handleStopDeleteClick);

  // Settings accordion
  els.btnToggleSettings.addEventListener('click', () => {
    const isHidden = els.settingsBody.classList.toggle('hidden');
    els.btnToggleSettings.setAttribute('aria-expanded', String(!isHidden));
  });

  for (const chip of els.presetChips) {
    chip.addEventListener('click', () => {
      const preset = DELAY_PRESETS[chip.dataset.preset];
      if (!preset) return;
      state.settings = { ...state.settings, ...preset };
      persistSettings();
      renderSettingsInputs();
      renderStatsAndProgress();
    });
  }

  const syncNumericSettings = () => {
    const minVal = Math.max(0.5, Number(els.inputMinDelay.value) || 2.5);
    const maxVal = Math.max(minVal, Number(els.inputMaxDelay.value) || 4.5);
    const maxSess = Math.max(0, Math.floor(Number(els.inputMaxSession.value) || 0));
    state.settings.minDelaySec = minVal;
    state.settings.maxDelaySec = maxVal;
    state.settings.maxPerSession = maxSess;
    persistSettings();
    renderSettingsInputs();
    renderStatsAndProgress();
  };

  els.inputMinDelay.addEventListener('change', syncNumericSettings);
  els.inputMaxDelay.addEventListener('change', syncNumericSettings);
  els.inputMaxSession.addEventListener('change', syncNumericSettings);

  els.toggleCooldown.addEventListener('change', () => {
    state.settings.cooldownEnabled = els.toggleCooldown.checked;
    persistSettings();
    renderStatsAndProgress();
  });

  els.toggleDryRun.addEventListener('change', () => {
    state.settings.dryRun = els.toggleDryRun.checked;
    persistSettings();
    renderSettingsInputs();
    renderStatsAndProgress();
  });

  // Tabs
  const switchTab = (tabName) => {
    state.activeTab = tabName;
    els.tabBtnLogs.classList.toggle('active', tabName === 'logs');
    els.tabBtnItems.classList.toggle('active', tabName === 'items');
    els.panelLogs.classList.toggle('hidden', tabName !== 'logs');
    els.panelItems.classList.toggle('hidden', tabName !== 'items');
  };

  els.tabBtnLogs.addEventListener('click', () => switchTab('logs'));
  els.tabBtnItems.addEventListener('click', () => switchTab('items'));

  els.btnClearLogs.addEventListener('click', () => {
    state.logs = [];
    schedulePersistLogs();
    renderLogs();
  });

  els.inputSearchItems.addEventListener('input', () => {
    state.searchQuery = els.inputSearchItems.value;
    renderItems();
  });

  // Export & Reset
  els.selectExportScope.addEventListener('change', renderControls);
  els.btnExportCsv.addEventListener('click', handleExportCsv);
  els.btnExportJson.addEventListener('click', handleExportJson);
  els.btnResetData.addEventListener('click', handleResetData);

  // Incoming real-time events from Content Script / Service Worker
  chrome.runtime.onMessage.addListener((message) => {
    if (!message || typeof message.type !== 'string') return;

    switch (message.type) {
      case 'TAB_CONTEXT_CHANGED':
        refreshTabStatus(true);
        break;

      case 'LOG_ENTRY':
        if (message.entry) {
          appendLog(message.entry.level, message.entry.message, message.entry.timestamp);
        }
        break;

      case 'ENGINE_STATE':
        if (message.account) state.account = message.account;
        if (message.mode) state.mode = message.mode;
        state.captchaInfo = message.captchaInfo || null;
        if (message.stats) {
          state.stats = { ...state.stats, ...message.stats };
        }
        reconcileStatsFromItems();
        renderAll();
        break;

      case 'SCAN_BATCH':
        if (Array.isArray(message.items)) {
          state.items = mergeScannedItems(state.items, message.items);
          schedulePersistItems();
          reconcileStatsFromItems();
          renderStatsAndProgress();
          renderItems();
          renderControls();
        }
        break;

      case 'SCAN_COMPLETE':
        if (Array.isArray(message.items)) {
          state.items = mergeScannedItems(state.items, message.items);
          schedulePersistItems();
        }
        state.mode = 'idle';
        reconcileStatsFromItems();
        renderAll();
        break;

      case 'ITEM_UPDATED':
        if (message.item) {
          const key = message.item.videoId || message.item.url;
          const idx = state.items.findIndex((i) => (i.videoId || i.url) === key);
          if (idx >= 0) {
            state.items[idx] = { ...state.items[idx], ...message.item };
          } else {
            state.items.push(message.item);
          }
          schedulePersistItems();
          reconcileStatsFromItems();
          renderStatsAndProgress();
          renderItems();
          renderControls();
        }
        break;

      case 'ITEMS_SYNC':
        if (Array.isArray(message.items)) {
          state.items = message.items;
          state.stats.dryRunCount = state.items.filter((i) => i.status === 'dry_run').length;
          schedulePersistItems();
          reconcileStatsFromItems();
          renderAll();
        }
        break;

      case 'DELETE_COMPLETE':
        if (Array.isArray(message.items)) {
          state.items = mergeScannedItems(state.items, message.items);
          schedulePersistItems();
        }
        state.mode = 'idle';
        reconcileStatsFromItems();
        renderAll();
        break;

      default:
        break;
    }
  });
}

/* ---------------- Boot ---------------- */

async function init() {
  await loadPersistedState();
  bindEvents();
  renderAll();
  await refreshTabStatus(true);

  // Light periodic status sync while idle (detects when user completes manual TikTok login)
  setInterval(() => {
    if (state.mode === 'idle') {
      refreshTabStatus(true);
    }
  }, 4000);
}

init();
