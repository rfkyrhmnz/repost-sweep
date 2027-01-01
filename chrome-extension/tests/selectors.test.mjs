import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const selectorsCode = fs.readFileSync(path.join(__dirname, '..', 'content', 'selectors.js'), 'utf8');

function loadSelectorsEngine() {
  const sandbox = { globalThis: {}, URL };
  sandbox.window = sandbox.globalThis;
  vm.runInNewContext(selectorsCode, sandbox);
  return sandbox.globalThis.RepostSweepSelectors;
}

/**
 * Lightweight mock DOM node helper for testing selector heuristics cleanly in Node.
 */
function makeElement({
  tag = 'div',
  attrs = {},
  textContent = '',
  visible = true,
  children = []
} = {}) {
  const el = {
    tagName: tag.toUpperCase(),
    attrs: { ...attrs },
    textContent,
    children,
    offsetParent: visible ? {} : null,
    disabled: Boolean(attrs.disabled),
    getAttribute(name) {
      return name in this.attrs ? this.attrs[name] : null;
    },
    getBoundingClientRect() {
      return visible ? { width: 120, height: 40 } : { width: 0, height: 0 };
    },
    matches(sel) {
      if (sel.includes('a[href*="/video/"]') && this.tagName === 'A' && (this.attrs.href || '').includes('/video/')) {
        return true;
      }
      if (sel.includes('a[href*="/photo/"]') && this.tagName === 'A' && (this.attrs.href || '').includes('/photo/')) {
        return true;
      }
      return false;
    },
    closest() {
      return this;
    },
    querySelector(sel) {
      const all = this.querySelectorAll(sel);
      return all[0] || null;
    },
    querySelectorAll(sel) {
      const parts = sel.split(',').map((s) => s.trim());
      const out = [];
      const walk = (node) => {
        for (const child of node.children || []) {
          if (parts.some((p) => matchesSimpleSelector(child, p))) {
            out.push(child);
          }
          walk(child);
        }
      };
      walk(this);
      return out;
    }
  };
  return el;
}

function matchesSimpleSelector(el, sel) {
  if (!el) return false;
  if (sel === 'img') return el.tagName === 'IMG';
  if (sel === 'strong') return el.tagName === 'STRONG';
  if (sel === 'a[href]') return el.tagName === 'A' && Boolean(el.attrs.href);
  if (sel === 'a[href*="/video/"]') return el.tagName === 'A' && (el.attrs.href || '').includes('/video/');
  if (sel === 'a[href*="/photo/"]') return el.tagName === 'A' && (el.attrs.href || '').includes('/photo/');
  const e2eMatch = sel.match(/\[data-e2e="([^"]+)"\]$/);
  if (e2eMatch) return el.attrs['data-e2e'] === e2eMatch[1];
  const roleMatch = sel.match(/\[role="([^"]+)"\]$/);
  if (roleMatch) return el.attrs.role === roleMatch[1];
  if (sel === 'button') return el.tagName === 'BUTTON';
  return false;
}

function makeMockDoc({ elementsBySelector = {}, hydration = null, bodyText = '' } = {}) {
  return {
    body: { textContent: bodyText },
    getElementById(id) {
      if (id === '__UNIVERSAL_DATA_FOR_REHYDRATION__' && hydration) {
        return { textContent: JSON.stringify(hydration) };
      }
      return null;
    },
    querySelector(selector) {
      const list = this.querySelectorAll(selector);
      return list[0] || null;
    },
    querySelectorAll(selector) {
      if (selector in elementsBySelector) {
        return elementsBySelector[selector];
      }
      const parts = selector.split(',').map((s) => s.trim());
      const out = [];
      for (const p of parts) {
        if (p in elementsBySelector) {
          out.push(...elementsBySelector[p]);
        }
      }
      return out;
    }
  };
}

test('detectAccountState identifies logged-out user when login button is visible', () => {
  const S = loadSelectorsEngine();
  const doc = makeMockDoc({
    elementsBySelector: {
      '[data-e2e="top-login-button"]': [makeElement({ tag: 'button', textContent: 'Log in', visible: true })]
    }
  });
  const state = S.detectAccountState(doc, { hostname: 'www.tiktok.com', pathname: '/' });
  assert.equal(state.isTikTok, true);
  assert.equal(state.isLoggedIn, false);
});

test('detectAccountState extracts username from hydration JSON & detects own Repost tab', () => {
  const S = loadSelectorsEngine();
  const repostTab = makeElement({ attrs: { 'data-e2e': 'repost-tab', 'aria-selected': 'true' }, textContent: 'Reposts' });
  const doc = makeMockDoc({
    hydration: {
      __DEFAULT_SCOPE__: {
        'webapp.app-context': {
          user: { uid: '999', uniqueId: 'riefk_dev', nickName: 'Riefk' }
        }
      }
    },
    elementsBySelector: {
      'a[data-e2e="nav-profile"]': [makeElement({ tag: 'a', attrs: { href: '/@riefk_dev' } })],
      '[data-e2e="repost-tab"]': [repostTab],
      '[data-e2e="user-repost-item-list"]': [makeElement({ attrs: { 'data-e2e': 'user-repost-item-list' } })]
    }
  });

  const state = S.detectAccountState(doc, { hostname: 'www.tiktok.com', pathname: '/@riefk_dev' });
  assert.equal(state.isLoggedIn, true);
  assert.equal(state.username, 'riefk_dev');
  assert.equal(state.isOnOwnProfile, true);
  assert.equal(state.isOnRepostTab, true);
});

test('extractRepostCards extracts deduplicated repost metadata from grid cards', () => {
  const S = loadSelectorsEngine();
  const card1 = makeElement({
    attrs: { 'data-e2e': 'user-repost-item' },
    children: [
      makeElement({
        tag: 'a',
        attrs: { href: '/@chef_id/video/7400112233445566778', title: 'Resep nasi goreng' },
        children: [makeElement({ tag: 'img', attrs: { src: 'https://img.example/1.jpg', alt: 'Resep nasi goreng' } })]
      }),
      makeElement({ tag: 'strong', attrs: { 'data-e2e': 'video-views' }, textContent: '245K' })
    ]
  });
  const duplicateCard1 = makeElement({
    attrs: { 'data-e2e': 'user-repost-item' },
    children: [
      makeElement({
        tag: 'a',
        attrs: { href: 'https://www.tiktok.com/@chef_id/video/7400112233445566778?foo=1' }
      })
    ]
  });
  const card2 = makeElement({
    attrs: { 'data-e2e': 'user-repost-item' },
    children: [
      makeElement({
        tag: 'a',
        attrs: { href: '/@travel_vlog/photo/7400998877665544332' },
        children: [makeElement({ tag: 'img', attrs: { alt: 'Bali sunset slides' } })]
      })
    ]
  });

  const doc = makeMockDoc({
    elementsBySelector: {
      '[data-e2e="user-repost-item-list"] [data-e2e="user-repost-item"]': [card1, duplicateCard1, card2]
    }
  });

  const cards = S.extractRepostCards(doc);
  assert.equal(cards.length, 2);
  assert.equal(cards[0].videoId, '7400112233445566778');
  assert.equal(cards[0].author, 'chef_id');
  assert.equal(cards[0].views, '245K');
  assert.equal(cards[1].type, 'photo');
  assert.equal(cards[1].description, 'Bali sunset slides');
});

test('Remove Repost button detection handles English & Indonesian labels and guards Add-only button', () => {
  const S = loadSelectorsEngine();

  const enRemove = makeElement({ tag: 'button', textContent: 'Remove repost' });
  const idRemove = makeElement({ tag: 'button', textContent: 'Hapus postingan ulang' });
  const addOnly = makeElement({ tag: 'button', textContent: 'Repost' });
  const addOnlyId = makeElement({ tag: 'button', textContent: 'Posting ulang' });

  assert.equal(S.isExplicitRemoveRepostElement(enRemove), true);
  assert.equal(S.isExplicitRemoveRepostElement(idRemove), true);
  assert.equal(S.isExplicitRemoveRepostElement(addOnly), false);
  assert.equal(S.isAddRepostOnlyElement(addOnly), true);
  assert.equal(S.isAddRepostOnlyElement(addOnlyId), true);
  assert.equal(S.isAddRepostOnlyElement(enRemove), false);
});

test('detectCaptchaOrRateLimit catches CAPTCHA modals and Indonesian/English rate-limit toasts', () => {
  const S = loadSelectorsEngine();

  const captchaDoc = makeMockDoc({
    elementsBySelector: {
      '#captcha-verify-image': [makeElement({ visible: true })]
    }
  });
  const res1 = S.detectCaptchaOrRateLimit(captchaDoc);
  assert.equal(res1.detected, true);
  assert.equal(res1.type, 'captcha');

  const rateLimitDoc = makeMockDoc({
    elementsBySelector: {
      '[role="alert"]': [makeElement({ visible: true, textContent: 'Anda melakukan ini terlalu cepat. Coba lagi nanti.' })]
    }
  });
  const res2 = S.detectCaptchaOrRateLimit(rateLimitDoc);
  assert.equal(res2.detected, true);
  assert.equal(res2.type, 'rate_limit');

  const cleanDoc = makeMockDoc();
  const res3 = S.detectCaptchaOrRateLimit(cleanDoc);
  assert.equal(res3.detected, false);
});
