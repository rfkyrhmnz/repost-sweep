/**
 * RepostSweep Background Service Worker (Manifest V3)
 * Coordinates Side Panel lifecycle, TikTok tab discovery, dynamic script injection,
 * and message routing between the Side Panel UI and the TikTok content script.
 */

const TIKTOK_URL_PATTERN = /^https:\/\/(www\.)?tiktok\.com(\/|$)/i;

function isTikTokUrl(url) {
  return typeof url === 'string' && TIKTOK_URL_PATTERN.test(url);
}

// Automatically open the Side Panel when the user clicks the extension toolbar icon
chrome.runtime.onInstalled.addListener(() => {
  if (chrome.sidePanel?.setPanelBehavior) {
    chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true }).catch(() => {});
  }
});

chrome.runtime.onStartup.addListener(() => {
  if (chrome.sidePanel?.setPanelBehavior) {
    chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true }).catch(() => {});
  }
});

/**
 * Finds the active tab in the current window (preferring the active tab if it's TikTok,
 * otherwise reporting the active tab and any background TikTok tab in the same window).
 */
async function resolveTikTokTab() {
  const [activeTab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (activeTab && isTikTokUrl(activeTab.url)) {
    return { tab: activeTab, isActiveTab: true };
  }

  const tiktokTabs = await chrome.tabs.query({
    currentWindow: true,
    url: ['https://www.tiktok.com/*', 'https://tiktok.com/*']
  });
  if (tiktokTabs.length > 0) {
    return { tab: tiktokTabs[0], isActiveTab: false, currentTab: activeTab || null };
  }

  return { tab: null, isActiveTab: false, currentTab: activeTab || null };
}

/**
 * Ensures the RepostSweep content scripts are injected into a TikTok tab.
 */
async function ensureContentScript(tabId) {
  try {
    const ping = await chrome.tabs.sendMessage(tabId, { type: 'PING' });
    if (ping?.ok) return true;
  } catch {
    // Content script not loaded yet (e.g., tab was open prior to extension install/reload)
  }

  await chrome.scripting.executeScript({
    target: { tabId },
    files: ['content/selectors.js', 'content/content.js']
  });

  // Brief settle for listener registration
  await new Promise((r) => setTimeout(r, 120));
  return true;
}

/**
 * Opens or focuses TikTok (login page or home page).
 */
async function openOrFocusTikTok(targetUrl) {
  const resolved = await resolveTikTokTab();
  if (resolved.tab?.id) {
    const needsNav =
      targetUrl.includes('/login')
        ? !resolved.tab.url?.includes('/login')
        : false;
    if (needsNav) {
      await chrome.tabs.update(resolved.tab.id, { url: targetUrl, active: true });
    } else {
      await chrome.tabs.update(resolved.tab.id, { active: true });
    }
    return { ok: true, tabId: resolved.tab.id };
  }

  const created = await chrome.tabs.create({ url: targetUrl, active: true });
  return { ok: true, tabId: created.id };
}

/**
 * Queries current TikTok tab & account status for the Side Panel.
 */
async function handleGetTabStatus() {
  const resolved = await resolveTikTokTab();
  if (!resolved.tab?.id) {
    return {
      ok: true,
      hasTikTokTab: false,
      isActiveTabTikTok: false,
      tabId: null,
      tabUrl: resolved.currentTab?.url || '',
      status: null
    };
  }

  try {
    await ensureContentScript(resolved.tab.id);
    const status = await chrome.tabs.sendMessage(resolved.tab.id, { type: 'GET_STATUS' });
    return {
      ok: true,
      hasTikTokTab: true,
      isActiveTabTikTok: resolved.isActiveTab,
      tabId: resolved.tab.id,
      tabUrl: resolved.tab.url || '',
      status
    };
  } catch (err) {
    return {
      ok: false,
      hasTikTokTab: true,
      isActiveTabTikTok: resolved.isActiveTab,
      tabId: resolved.tab.id,
      tabUrl: resolved.tab.url || '',
      error: err?.message || 'Tidak dapat terhubung ke tab TikTok. Coba refresh halaman TikTok.'
    };
  }
}

/**
 * Forwards an operational command from the Side Panel to the active TikTok tab.
 */
async function handleForwardToTikTok(payload) {
  const resolved = await resolveTikTokTab();
  if (!resolved.tab?.id) {
    return {
      ok: false,
      error: 'Tab TikTok tidak ditemukan. Klik "Buka TikTok" terlebih dahulu.'
    };
  }

  try {
    // Focus the TikTok tab so scroll/click/modal interactions run reliably
    if (!resolved.isActiveTab) {
      await chrome.tabs.update(resolved.tab.id, { active: true });
    }
    await ensureContentScript(resolved.tab.id);
    const response = await chrome.tabs.sendMessage(resolved.tab.id, payload);
    return response || { ok: true };
  } catch (err) {
    return {
      ok: false,
      error: err?.message || 'Gagal mengirim perintah ke halaman TikTok. Coba refresh halaman.'
    };
  }
}

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (!message || typeof message.type !== 'string') return false;

  if (message.type === 'BG_GET_STATUS') {
    handleGetTabStatus().then(sendResponse);
    return true;
  }

  if (message.type === 'BG_OPEN_TIKTOK_LOGIN') {
    openOrFocusTikTok('https://www.tiktok.com/login').then(sendResponse);
    return true;
  }

  if (message.type === 'BG_OPEN_TIKTOK_HOME') {
    openOrFocusTikTok('https://www.tiktok.com/').then(sendResponse);
    return true;
  }

  if (message.type === 'BG_FOCUS_TIKTOK') {
    openOrFocusTikTok('https://www.tiktok.com/').then(sendResponse);
    return true;
  }

  if (message.type === 'BG_FORWARD') {
    handleForwardToTikTok(message.payload).then(sendResponse);
    return true;
  }

  return false;
});

function notifyTabContextChanged() {
  chrome.runtime.sendMessage({ type: 'TAB_CONTEXT_CHANGED' }, () => {
    void chrome.runtime.lastError;
  });
}

chrome.tabs.onActivated.addListener(() => {
  notifyTabContextChanged();
});

chrome.tabs.onUpdated.addListener((_tabId, changeInfo, tab) => {
  if ((changeInfo.status === 'complete' || changeInfo.url) && isTikTokUrl(tab?.url)) {
    notifyTabContextChanged();
  }
});
