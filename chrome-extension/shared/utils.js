/**
 * Shared pure utilities for RepostSweep (Side Panel, Background, and Tests).
 */

export const STORAGE_KEYS = {
  SETTINGS: 'repostSweep_settings',
  ITEMS: 'repostSweep_items',
  HISTORY: 'repostSweep_history',
  LOGS: 'repostSweep_logs',
  SESSION: 'repostSweep_session'
};

export const DEFAULT_SETTINGS = {
  minDelaySec: 2.5,
  maxDelaySec: 4.5,
  cooldownEnabled: true,
  cooldownEvery: 25,
  cooldownSec: 12,
  maxPerSession: 0, // 0 = delete all
  dryRun: false
};

export const DELAY_PRESETS = {
  safe: { minDelaySec: 2.5, maxDelaySec: 4.5, cooldownEvery: 25, cooldownSec: 12 },
  extraSafe: { minDelaySec: 4.0, maxDelaySec: 7.0, cooldownEvery: 15, cooldownSec: 18 },
  fast: { minDelaySec: 1.5, maxDelaySec: 3.0, cooldownEvery: 30, cooldownSec: 10 }
};

/**
 * Generates a human-like randomized delay in milliseconds using a
 * triangular distribution (average of two uniform samples) within [minSec, maxSec].
 */
export function computeRandomDelayMs(minSec, maxSec, rng = Math.random) {
  const safeMin = Math.max(0.5, Number.isFinite(Number(minSec)) ? Number(minSec) : 2.5);
  const rawMax = Number.isFinite(Number(maxSec)) ? Number(maxSec) : 4.5;
  const safeMax = Math.max(safeMin, rawMax);

  const u1 = clamp01(rng());
  const u2 = clamp01(rng());
  const factor = (u1 + u2) / 2; // peaks naturally near the midpoint
  const seconds = safeMin + (safeMax - safeMin) * factor;
  return Math.round(seconds * 1000);
}

function clamp01(val) {
  if (!Number.isFinite(val)) return 0.5;
  if (val < 0) return 0;
  if (val > 1) return 1;
  return val;
}

/**
 * Determines whether an extra cooldown breather should trigger after `deletedCount` deletions.
 */
export function shouldTakeCooldown(deletedCount, settings = DEFAULT_SETTINGS) {
  if (!settings?.cooldownEnabled) return false;
  const every = Number(settings.cooldownEvery) || 0;
  return every > 0 && deletedCount > 0 && deletedCount % every === 0;
}

/**
 * Estimates remaining seconds for bulk deletion including cooldown pauses.
 */
export function estimateRemainingSeconds(remainingCount, settings = DEFAULT_SETTINGS) {
  const count = Math.max(0, Number(remainingCount) || 0);
  if (count === 0) return 0;

  const minSec = Math.max(0.5, Number(settings.minDelaySec) || DEFAULT_SETTINGS.minDelaySec);
  const maxSec = Math.max(minSec, Number(settings.maxDelaySec) || DEFAULT_SETTINGS.maxDelaySec);
  const avgDelay = (minSec + maxSec) / 2;
  // Add ~1.4s average DOM interaction overhead per video
  const perItemSec = avgDelay + 1.4;

  let cooldownTotal = 0;
  if (settings.cooldownEnabled && settings.cooldownEvery > 0) {
    const pauses = Math.floor(count / settings.cooldownEvery);
    cooldownTotal = pauses * (Number(settings.cooldownSec) || DEFAULT_SETTINGS.cooldownSec);
  }

  return Math.round(count * perItemSec + cooldownTotal);
}

/**
 * Formats seconds into readable Indonesian shorthand (e.g., "2m 15d", "1j 4m").
 */
export function formatDuration(totalSeconds) {
  const sec = Math.max(0, Math.round(Number(totalSeconds) || 0));
  if (sec < 60) return `${sec}d`;
  const hours = Math.floor(sec / 3600);
  const minutes = Math.floor((sec % 3600) / 60);
  const remSec = sec % 60;
  if (hours > 0) {
    return minutes > 0 ? `${hours}j ${minutes}m` : `${hours}j`;
  }
  return remSec > 0 ? `${minutes}m ${remSec}d` : `${minutes}m`;
}

/**
 * Formats a Date into HH:MM:SS (24-hour).
 */
export function formatTimestamp(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const pad = (n) => String(n).padStart(2, '0');
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
}

/**
 * Formats a Date into YYYY-MM-DD_HH-mm for safe filenames.
 */
export function formatFileDate(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}_${pad(d.getHours())}-${pad(d.getMinutes())}`;
}

/**
 * Parses a TikTok video or photo URL into normalized metadata.
 */
export function parseTikTokVideoUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== 'string') return null;

  let pathname = rawUrl.trim();
  try {
    if (/^https?:\/\//i.test(pathname)) {
      pathname = new URL(pathname).pathname;
    } else if (pathname.includes('?')) {
      pathname = pathname.split('?')[0];
    }
  } catch {
    return null;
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
 * Merges incoming scanned repost items into an existing list without losing status.
 */
export function mergeScannedItems(existingList = [], incomingList = []) {
  const map = new Map();

  for (const item of existingList) {
    if (!item) continue;
    const key = item.videoId || item.url;
    if (!key) continue;
    map.set(key, { ...item });
  }

  for (const inc of incomingList) {
    if (!inc) continue;
    const key = inc.videoId || inc.url;
    if (!key) continue;

    const prev = map.get(key);
    if (prev) {
      map.set(key, {
        ...prev,
        author: prev.author || inc.author || '',
        type: prev.type || inc.type || 'video',
        description: prev.description || inc.description || '',
        views: inc.views || prev.views || '',
        thumbnail: prev.thumbnail || inc.thumbnail || '',
        url: prev.url || inc.url || ''
      });
    } else {
      map.set(key, {
        videoId: inc.videoId || '',
        author: inc.author || '',
        type: inc.type || 'video',
        description: inc.description || '',
        views: inc.views || '',
        thumbnail: inc.thumbnail || '',
        url: inc.url || '',
        status: inc.status || 'queued', // 'queued' | 'deleted' | 'failed' | 'dry_run'
        scannedAt: inc.scannedAt || new Date().toISOString(),
        deletedAt: inc.deletedAt || null,
        errorNote: inc.errorNote || ''
      });
    }
  }

  return Array.from(map.values());
}

/**
 * RFC 4180 CSV cell sanitizer with spreadsheet formula-injection protection.
 */
export function sanitizeCsvCell(value) {
  let str = value === null || value === undefined ? '' : String(value);
  str = str.replace(/\r\n/g, ' ').replace(/[\r\n]/g, ' ');

  // Prevent Excel/Sheets formula execution when exported descriptions start with formula chars
  if (/^[=+\-@\t]/.test(str)) {
    str = `'${str}`;
  }

  if (/[",]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

/**
 * Builds a UTF-8 BOM CSV string from repost records.
 */
export function buildExportCsv(records = []) {
  const headers = [
    'no',
    'video_id',
    'author',
    'type',
    'description',
    'views',
    'url',
    'status',
    'scanned_at',
    'deleted_at',
    'error_note'
  ];

  const lines = [headers.join(',')];
  records.forEach((item, index) => {
    const row = [
      index + 1,
      item.videoId || '',
      item.author ? `@${item.author.replace(/^@/, '')}` : '',
      item.type || 'video',
      item.description || '',
      item.views || '',
      item.url || '',
      item.status || 'queued',
      item.scannedAt || '',
      item.deletedAt || '',
      item.errorNote || ''
    ].map(sanitizeCsvCell);
    lines.push(row.join(','));
  });

  return '\uFEFF' + lines.join('\r\n');
}

/**
 * Builds a structured JSON export payload string.
 */
export function buildExportJson(meta = {}, records = []) {
  const summary = {
    total: records.length,
    deleted: records.filter((r) => r.status === 'deleted').length,
    dryRun: records.filter((r) => r.status === 'dry_run').length,
    failed: records.filter((r) => r.status === 'failed').length,
    queued: records.filter((r) => r.status === 'queued').length
  };

  const payload = {
    app: 'RepostSweep — TikTok Repost Cleaner',
    version: '1.0.0',
    exportedAt: new Date().toISOString(),
    account: meta.username ? `@${meta.username.replace(/^@/, '')}` : null,
    filter: meta.filter || 'all',
    summary,
    items: records.map((item, index) => ({
      no: index + 1,
      videoId: item.videoId || null,
      author: item.author ? `@${item.author.replace(/^@/, '')}` : null,
      type: item.type || 'video',
      description: item.description || '',
      views: item.views || '',
      url: item.url || '',
      status: item.status || 'queued',
      scannedAt: item.scannedAt || null,
      deletedAt: item.deletedAt || null,
      errorNote: item.errorNote || null
    }))
  };

  return JSON.stringify(payload, null, 2);
}

/**
 * Escapes HTML special characters to prevent XSS in DOM templates.
 */
export function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}
