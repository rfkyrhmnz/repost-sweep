import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.join(__dirname, '..');

test('manifest.json is valid Manifest V3 and all referenced files exist', () => {
  const manifestPath = path.join(rootDir, 'manifest.json');
  const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));

  assert.equal(manifest.manifest_version, 3);
  assert.ok(manifest.permissions.includes('sidePanel'));
  assert.ok(manifest.permissions.includes('storage'));
  assert.ok(manifest.permissions.includes('scripting'));
  assert.ok(manifest.host_permissions.includes('https://www.tiktok.com/*'));

  // Check side panel
  assert.ok(fs.existsSync(path.join(rootDir, manifest.side_panel.default_path)));

  // Check service worker
  assert.ok(fs.existsSync(path.join(rootDir, manifest.background.service_worker)));

  // Check content scripts
  for (const cs of manifest.content_scripts) {
    for (const jsFile of cs.js) {
      assert.ok(fs.existsSync(path.join(rootDir, jsFile)), `Missing content script: ${jsFile}`);
    }
  }

  // Check icons exist and have valid PNG signature & expected dimensions
  const pngSig = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  for (const [sizeStr, relPath] of Object.entries(manifest.icons)) {
    const full = path.join(rootDir, relPath);
    assert.ok(fs.existsSync(full), `Missing icon: ${relPath}`);
    const buf = fs.readFileSync(full);
    assert.ok(buf.subarray(0, 8).equals(pngSig), `Invalid PNG signature: ${relPath}`);
    const width = buf.readUInt32BE(16);
    const height = buf.readUInt32BE(20);
    assert.equal(width, Number(sizeStr), `Icon width mismatch for ${relPath}`);
    assert.equal(height, Number(sizeStr), `Icon height mismatch for ${relPath}`);
  }
});

test('sidepanel.html conforms to Manifest V3 strict CSP (no inline scripts or event handlers)', () => {
  const html = fs.readFileSync(path.join(rootDir, 'sidepanel', 'sidepanel.html'), 'utf8');
  // Must not contain inline event handlers like onclick=
  assert.equal(/\son[a-z]+\s*=/i.test(html), false, 'Found forbidden inline event handler in sidepanel.html');
  // All <script> tags must reference external src
  const scriptTags = html.match(/<script\b[^>]*>[\s\S]*?<\/script>/gi) || [];
  assert.ok(scriptTags.length >= 1);
  for (const tag of scriptTags) {
    assert.ok(/\bsrc=/i.test(tag), `Inline <script> without src violates MV3 CSP: ${tag}`);
  }
});
