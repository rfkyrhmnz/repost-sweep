import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeRandomDelayMs,
  shouldTakeCooldown,
  estimateRemainingSeconds,
  formatDuration,
  formatTimestamp,
  parseTikTokVideoUrl,
  mergeScannedItems,
  sanitizeCsvCell,
  buildExportCsv,
  buildExportJson,
  escapeHtml
} from '../shared/utils.js';

test('computeRandomDelayMs respects bounds and uses midpoint distribution', () => {
  assert.equal(computeRandomDelayMs(2.5, 4.5, () => 0), 2500);
  assert.equal(computeRandomDelayMs(2.5, 4.5, () => 1), 4500);
  assert.equal(computeRandomDelayMs(2.5, 4.5, () => 0.5), 3500);
  // Clamps min below 0.5s and inverted max < min
  assert.equal(computeRandomDelayMs(0.1, 0.2, () => 0.5), 500);
  assert.equal(computeRandomDelayMs(5, 2, () => 1), 5000);
});

test('shouldTakeCooldown triggers cleanly at configured intervals', () => {
  const settings = { cooldownEnabled: true, cooldownEvery: 25 };
  assert.equal(shouldTakeCooldown(0, settings), false);
  assert.equal(shouldTakeCooldown(24, settings), false);
  assert.equal(shouldTakeCooldown(25, settings), true);
  assert.equal(shouldTakeCooldown(50, settings), true);
  assert.equal(shouldTakeCooldown(25, { cooldownEnabled: false, cooldownEvery: 25 }), false);
});

test('estimateRemainingSeconds and formatDuration calculate readable ETA', () => {
  const eta = estimateRemainingSeconds(10, {
    minDelaySec: 2,
    maxDelaySec: 4,
    cooldownEnabled: true,
    cooldownEvery: 25,
    cooldownSec: 12
  });
  // avgDelay = 3 + 1.4 overhead = 4.4 * 10 = 44s
  assert.equal(eta, 44);
  assert.equal(formatDuration(44), '44d');
  assert.equal(formatDuration(125), '2m 5d');
  assert.equal(formatDuration(3660), '1j 1m');
});

test('parseTikTokVideoUrl parses video and photo URLs cleanly', () => {
  const v = parseTikTokVideoUrl('https://www.tiktok.com/@budi.dev/video/7345678901234567890?is_from_webapp=1');
  assert.deepEqual(v, {
    videoId: '7345678901234567890',
    author: 'budi.dev',
    type: 'video',
    canonicalUrl: 'https://www.tiktok.com/@budi.dev/video/7345678901234567890'
  });

  const p = parseTikTokVideoUrl('/@siti_art/photo/7999999999999999999');
  assert.equal(p.type, 'photo');
  assert.equal(p.author, 'siti_art');
  assert.equal(p.videoId, '7999999999999999999');

  assert.equal(parseTikTokVideoUrl('https://www.tiktok.com/@onlyprofile'), null);
  assert.equal(parseTikTokVideoUrl(''), null);
});

test('mergeScannedItems deduplicates and preserves deleted status', () => {
  const existing = [
    {
      videoId: '111',
      author: 'alice',
      url: 'https://www.tiktok.com/@alice/video/111',
      description: '',
      status: 'deleted',
      deletedAt: '2027-01-01T00:00:00.000Z'
    }
  ];
  const incoming = [
    {
      videoId: '111',
      author: 'alice',
      url: 'https://www.tiktok.com/@alice/video/111',
      description: 'Video lucu banget',
      views: '12.4K'
    },
    {
      videoId: '222',
      author: 'bob',
      url: 'https://www.tiktok.com/@bob/video/222',
      description: 'Tutorial masak'
    }
  ];

  const merged = mergeScannedItems(existing, incoming);
  assert.equal(merged.length, 2);
  assert.equal(merged[0].status, 'deleted');
  assert.equal(merged[0].description, 'Video lucu banget');
  assert.equal(merged[0].views, '12.4K');
  assert.equal(merged[1].status, 'queued');
});

test('sanitizeCsvCell escapes quotes, commas, newlines, and formula injections', () => {
  assert.equal(sanitizeCsvCell('hello, "world"'), '"hello, ""world"""');
  assert.equal(sanitizeCsvCell('=CMD("calc")'), `"'=CMD(""calc"")"`);
  assert.equal(sanitizeCsvCell('@creator'), `'@creator`);
  assert.equal(sanitizeCsvCell('+123'), `'+123`);
  assert.equal(sanitizeCsvCell('line1\nline2'), 'line1 line2');
});

test('buildExportCsv and buildExportJson produce valid structured outputs', () => {
  const records = [
    {
      videoId: '1001',
      author: 'creator1',
      type: 'video',
      description: 'Halo, "TikTok"!',
      views: '50K',
      url: 'https://www.tiktok.com/@creator1/video/1001',
      status: 'deleted',
      scannedAt: '2027-01-01T01:00:00.000Z',
      deletedAt: '2027-01-01T01:01:00.000Z',
      errorNote: ''
    },
    {
      videoId: '1002',
      author: 'creator2',
      type: 'photo',
      description: '=SUM(A1:A2)',
      views: '1.2K',
      url: 'https://www.tiktok.com/@creator2/photo/1002',
      status: 'failed',
      scannedAt: '2027-01-01T01:00:00.000Z',
      deletedAt: null,
      errorNote: 'Menu tidak muncul'
    }
  ];

  const csv = buildExportCsv(records);
  assert.ok(csv.startsWith('\uFEFFno,video_id,author,type,description'));
  assert.ok(csv.includes('"Halo, ""TikTok""!"'));
  assert.ok(csv.includes("'=SUM(A1:A2)"));

  const jsonStr = buildExportJson({ username: 'myaccount', filter: 'all' }, records);
  const parsed = JSON.parse(jsonStr);
  assert.equal(parsed.account, '@myaccount');
  assert.equal(parsed.summary.total, 2);
  assert.equal(parsed.summary.deleted, 1);
  assert.equal(parsed.summary.failed, 1);
  assert.equal(parsed.items[0].author, '@creator1');
});

test('escapeHtml and formatTimestamp work reliably', () => {
  assert.equal(escapeHtml('<script>alert("x")</script>'), '&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;');
  assert.match(formatTimestamp(new Date(2027, 0, 1, 9, 5, 7)), /^09:05:07$/);
});
