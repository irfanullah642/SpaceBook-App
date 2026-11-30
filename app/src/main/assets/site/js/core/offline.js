/* SBOffline (Phase 4): installable app, books on the device, offline status.
 *
 *   SBOffline.register()                  register sw.js; when a new version is waiting, offer "Update available" (never switches by itself)
 *   SBOffline.loadMap()                   content/offline_map.json: per subject, the book files and images it needs (tools/build/make_offline.js)
 *   SBOffline.estimate(ids)               { files, assets, bytes } still to fetch for these subjects (already stored files are not counted)
 *   SBOffline.download(ids, {onProgress, signal})   fetch, verify (sha256) and store; resolves { ok, bytes, files }; rejects with .code 'quota' | 'integrity' | 'network' | 'aborted'
 *   SBOffline.remove(ids)                 forget the subjects and delete only files no other downloaded subject needs
 *   SBOffline.downloaded()                { subjectId: { at, bytes } } (kept in SBStore 'meta', else localStorage)
 *   SBOffline.openPanel()                 the "Offline books" dialog (also reachable from the header button)
 *   SBOffline.usage()                     { usage, quota, persisted } from the Storage API
 *
 * Book files are stored in the same cache the service worker serves from (sb-content-v1), under the same hash URL lazy.js requests, so
 * a downloaded subject opens with no network. The sync outbox is a separate IndexedDB store and is never touched here.
 * Browsers without a service worker or Cache API simply do not get the feature: the button is not shown. */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory;
  else root.SBOffline = factory(root);
})(typeof self !== 'undefined' ? self : this, function (win) {
  'use strict';
  const MAP_URL = 'content/offline_map.json';
  const CONTENT = 'sb-content-v1', ASSETS = 'sb-assets-v1';
  const KEY = 'offline.downloaded';
  const doc = win.document;
  const nav = win.navigator || {};
  let mapPromise = null;

  // The feature runs on the lazy page (its book files are what gets downloaded) or when switched on with localStorage sb_offline = 'on'.
  const flagOn = () => { try { return win.localStorage.getItem('sb_offline') === 'on'; } catch (e) { return false; } };
  const active = () => supported() && (!!win.SBLazy || flagOn());
  const hasCaches = () => typeof win.caches !== 'undefined' && win.caches && typeof win.caches.open === 'function';
  const supported = () => hasCaches() && !!nav.serviceWorker;
  const mb = n => (n / 1e6 >= 10 ? Math.round(n / 1e6) : Math.round(n / 1e5) / 10) + ' MB';
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fileUrl = (src, v) => src + '?v=' + v;
  const err = (code, message) => Object.assign(new Error(message || code), { code });
  // a subject's book files and, for a book split into chapters (tools/build/split_chapters.cjs), every chapter's own files
  const filesOf = s => (s.files || []).concat(...(s.chapters || []));

  // ---- the Offline Books dialog's icons (inline SVG, no icon font needed offline)
  const svg = (d, extra) => '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"' + (extra || '') + '>' + d + '</svg>';
  const ICON = {
    book: svg('<path d="M2 5.5C4.5 4 8 4 12 6c4-2 7.5-2 10-.5V19c-2.5-1.5-6-1.5-10 .5-4-2-7.5-2-10-.5z"/><path d="M12 6v13.5"/>'),
    x: svg('<path d="M6 6l12 12M18 6L6 18"/>', ' stroke-width="2.6"'),
    wifi: svg('<path d="M2.5 9a14 14 0 0 1 19 0"/><path d="M6 12.5a9 9 0 0 1 12 0"/><path d="M12 13v8"/><path d="M8.8 17.8 12 21l3.2-3.2"/>'),
    lock: svg('<rect x="5" y="11" width="14" height="10" rx="2" fill="currentColor" stroke="none"/><path d="M8 11V7.5a4 4 0 0 1 8 0V11"/>'),
    info: svg('<circle cx="12" cy="12" r="9.5"/><path d="M12 11v6"/><path d="M12 7.5h.01"/>'),
    i: '<span class="sb-off-i" aria-hidden="true">i</span>',
    dl: svg('<path d="M12 3.5v12"/><path d="m7 10.5 5 5 5-5"/><path d="M4.5 20h15"/>'),
    trash: svg('<path d="M4 7h16M9 7V4.5h6V7M6.5 7l1 13h9l1-13"/>'),
    chev: svg('<path d="m6 9 6 6 6-6"/>', ' stroke-width="2.4"'),
  };
  const CLASS_LABEL = { 'cls-pg': 'Play Group', 'cls-nur': 'Nursery', 'cls-kg': 'Kindergarten (KG)', meanings: 'Meanings for hover and sentence click' };
  const RING = ['#06b6d4', '#a855f7', '#22c55e', '#f97316', '#3b82f6', '#8b5cf6'];
  function classIcon(cid) {
    const wrap = (cls, inner, bg) => '<span class="sb-off-cic ' + cls + '"' + (bg ? ' style="background:' + bg + '"' : '') + ' aria-hidden="true">' + inner + '</span>';
    if (cid === 'cls-pg') return wrap('sb-off-cic-pg', '<svg viewBox="0 0 24 24" width="18" height="18"><path d="M8 5.5v13l10.5-6.5z" fill="currentColor"/></svg>');
    if (cid === 'cls-nur') return wrap('sb-off-cic-nur', '<svg viewBox="0 0 24 24" width="18" height="18"><circle cx="6.5" cy="6.5" r="2.6" fill="currentColor"/><circle cx="17.5" cy="6.5" r="2.6" fill="currentColor"/><path d="M12 20.5s-7-4.3-7-9.3A4.2 4.2 0 0 1 12 8.6a4.2 4.2 0 0 1 7 2.6c0 5-7 9.3-7 9.3z" fill="currentColor"/></svg>');
    if (cid === 'cls-kg') return wrap('sb-off-cic-kg', '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><rect x="3" y="12" width="8" height="8" rx="1.5"/><rect x="13" y="12" width="8" height="8" rx="1.5" opacity=".75"/><rect x="8" y="3.5" width="8" height="8" rx="1.5" opacity=".9"/></svg>');
    if (cid === 'meanings') return wrap('sb-off-cic-mean', ICON.book);
    const m = /^cls(\d+)$/.exec(cid);
    if (m) return wrap('sb-off-cic-num', m[1], RING[(parseInt(m[1], 10) - 1) % RING.length]);
    return wrap('sb-off-cic-num', esc(String(cid).charAt(0).toUpperCase()), RING[4]);
  }

  // ---- what is on the device (which subjects the student downloaded)
  async function readDownloaded() {
    try {
      if (win.SBStore) { const v = await win.SBStore.get('meta', KEY); if (v) return v; }
    } catch (e) { /* fall through to localStorage */ }
    try { return JSON.parse(win.localStorage.getItem(KEY) || '{}'); } catch (e) { return {}; }
  }
  async function writeDownloaded(v) {
    try { if (win.SBStore) { await win.SBStore.put('meta', KEY, v); return; } } catch (e) { /* fall through */ }
    try { win.localStorage.setItem(KEY, JSON.stringify(v)); } catch (e) { /* nothing more to try */ }
  }

  function loadMap() {
    if (!mapPromise) mapPromise = win.fetch(MAP_URL).then(r => { if (!r.ok) throw err('network', 'offline map ' + r.status); return r.json(); }).catch(e => { mapPromise = null; throw e; });
    return mapPromise;
  }

  async function isStored(cacheName, url) { return !!(await (await win.caches.open(cacheName)).match(url)); }

  // the files and images of these subjects that are not on the device yet
  async function missing(ids) {
    const map = await loadMap();
    const files = new Map(), assets = new Map();
    for (const id of ids) {
      const s = map.subjects[id];
      if (!s) continue;
      filesOf(s).forEach(src => { if (map.files[src]) files.set(src, map.files[src]); });
      s.assets.forEach(a => assets.set(a, map.assets[a]));
    }
    const todoFiles = [], todoAssets = [];
    for (const [src, f] of files) if (!(await isStored(CONTENT, fileUrl(src, f.v)))) todoFiles.push([src, f]);
    for (const [a, info] of assets) if (!(await isStored(ASSETS, a))) todoAssets.push([a, info]);
    return { files: todoFiles, assets: todoAssets, bytes: todoFiles.reduce((n, [, f]) => n + f.bytes, 0) + todoAssets.reduce((n, [, a]) => n + a.bytes, 0) };
  }

  async function estimate(ids) {
    const m = await missing(ids);
    return { files: m.files.length, assets: m.assets.length, bytes: m.bytes };
  }

  async function usage() {
    const out = { usage: null, quota: null, persisted: null };
    try { if (nav.storage && nav.storage.estimate) { const e = await nav.storage.estimate(); out.usage = e.usage; out.quota = e.quota; } } catch (e) { /* unknown */ }
    try { if (nav.storage && nav.storage.persisted) out.persisted = await nav.storage.persisted(); } catch (e) { /* unknown */ }
    return out;
  }

  const hex = buf => [...new Uint8Array(buf)].map(b => b.toString(16).padStart(2, '0')).join('');
  async function sha256Matches(bytes, expected, isText) {
    const subtle = win.crypto && win.crypto.subtle;
    if (!subtle) return true;                                    // no Web Crypto (very old browser or insecure origin): nothing to verify with
    if (hex(await subtle.digest('SHA-256', bytes)) === expected) return true;
    if (!isText) return false;
    // the committed hash is of the LF form; a host that serves CRLF (a manual upload from Windows) has the same text
    const text = new TextDecoder().decode(bytes).replace(/\r\n/g, '\n');
    return hex(await subtle.digest('SHA-256', new TextEncoder().encode(text))) === expected;
  }

  async function download(ids, opts = {}) {
    if (!supported()) throw err('network', 'offline storage is not available in this browser');
    const signal = opts.signal;
    const todo = await missing(ids);
    try { if (nav.storage && nav.storage.persist) nav.storage.persist(); } catch (e) { /* only a request */ }
    const u = await usage();
    if (u.quota != null && u.usage != null && todo.bytes * 1.1 > u.quota - u.usage) throw err('quota', 'not enough space: need ' + mb(todo.bytes) + ', free ' + mb(Math.max(0, u.quota - u.usage)));
    const total = todo.bytes, count = todo.files.length + todo.assets.length;
    let done = 0, doneFiles = 0;
    const tick = name => { if (opts.onProgress) opts.onProgress({ doneBytes: done, totalBytes: total, doneFiles, totalFiles: count, current: name }); };
    tick('');
    const content = await win.caches.open(CONTENT), assets = await win.caches.open(ASSETS);
    const put = async (cache, url, res) => {
      try { await cache.put(url, res); } catch (e) { throw err(e && e.name === 'QuotaExceededError' ? 'quota' : 'network', e && e.message); }
    };
    for (const [src, f] of todo.files) {
      if (signal && signal.aborted) throw err('aborted');
      const url = fileUrl(src, f.v);
      let res;
      try { res = await win.fetch(url, { signal }); } catch (e) { throw err(e && e.name === 'AbortError' ? 'aborted' : 'network', e && e.message); }
      if (!res.ok) throw err('network', url + ' ' + res.status);
      const bytes = await res.clone().arrayBuffer();
      if (!(await sha256Matches(bytes, f.sha256, /\.(js|json|css)$/.test(src)))) throw err('integrity', src + ' does not match the published version');
      await put(content, url, res);
      done += f.bytes; doneFiles++; tick(src);
    }
    for (const [a, info] of todo.assets) {
      if (signal && signal.aborted) throw err('aborted');
      let res;
      try { res = await win.fetch(a, { signal }); } catch (e) { throw err(e && e.name === 'AbortError' ? 'aborted' : 'network', e && e.message); }
      if (!res.ok) throw err('network', a + ' ' + res.status);
      await put(assets, a, res);
      done += info.bytes; doneFiles++; tick(a);
    }
    const map = await loadMap();
    const have = await readDownloaded();
    for (const id of ids) if (map.subjects[id]) have[id] = { at: new Date().toISOString(), bytes: map.subjects[id].bytes, files: map.subjects[id].files };
    await writeDownloaded(have);
    return { ok: true, bytes: total, files: count };
  }

  // forget the subjects; delete only what no remaining downloaded subject needs
  async function remove(ids) {
    const map = await loadMap();
    const have = await readDownloaded();
    ids.forEach(id => { delete have[id]; });
    const keepFiles = new Set(), keepAssets = new Set();
    for (const id of Object.keys(have)) { const s = map.subjects[id]; if (s) { filesOf(s).forEach(f => keepFiles.add(f)); s.assets.forEach(a => keepAssets.add(a)); } }
    const content = await win.caches.open(CONTENT), assets = await win.caches.open(ASSETS);
    let freed = 0;
    for (const id of ids) {
      const s = map.subjects[id];
      if (!s) continue;
      for (const src of filesOf(s)) if (map.files[src] && !keepFiles.has(src) && await content.delete(fileUrl(src, map.files[src].v))) freed += map.files[src].bytes;
      for (const a of s.assets) if (!keepAssets.has(a) && await assets.delete(a)) freed += map.assets[a].bytes;
    }
    await writeDownloaded(have);
    return { ok: true, freed };
  }

  const downloaded = readDownloaded;

  // ---- the student's own actions since this page opened: while there are none, putting a waiting version in place (the page reloads once) costs nothing
  const born = Date.now();
  let touched = false;
  if (doc && doc.addEventListener) ['pointerdown', 'keydown', 'touchstart', 'input'].forEach(ev => doc.addEventListener(ev, () => { touched = true; }, true));
  const AUTO_KEY = 'sb_auto_update_at';
  const autoRecently = () => { try { return Date.now() - Number(win.sessionStorage.getItem(AUTO_KEY) || 0) < 120000; } catch (e) { return false; } };   // one automatic update per two minutes: never a reload loop
  const markAuto = () => { try { win.sessionStorage.setItem(AUTO_KEY, String(Date.now())); } catch (e) { /* the banner is the fallback */ } };

  // ---- service worker registration and the update offer
  // opts.autoUpdate: a new version that is waiting is taken at once when the page was opened less than a minute ago and the student has not touched it (a returning student whose
  // browser holds the previous version then sees the current one after one quick reload). Otherwise the banner is shown, as before, and the version waits for the next visit.
  function register(opts = {}) {
    if (!nav.serviceWorker) return Promise.resolve(null);
    const url = opts.url || 'sw.js';
    const hadController = !!nav.serviceWorker.controller;      // false on the very first visit: the page in front of the student is already the newest, so taking control needs no reload
    return nav.serviceWorker.register(url, { scope: opts.scope || './' }).then(reg => {
      const offer = worker => {
        const take = () => { worker.postMessage({ type: 'SKIP_WAITING' }); };
        if (opts.autoUpdate && !touched && Date.now() - born < 60000 && !autoRecently()) { markAuto(); take(); return; }
        showUpdateBanner(take);
      };
      if (reg.waiting && nav.serviceWorker.controller) offer(reg.waiting);
      reg.addEventListener('updatefound', () => {
        const w = reg.installing;
        if (!w) return;
        w.addEventListener('statechange', () => { if (w.state === 'installed' && nav.serviceWorker.controller) offer(w); });
      });
      let reloaded = false;
      nav.serviceWorker.addEventListener('controllerchange', () => { if (reloaded || !opts.reloadOnUpdate || !hadController) return; reloaded = true; win.location.reload(); });
      return reg;
    }).catch(e => { if (win.console) win.console.warn('service worker not registered:', e && e.message); return null; });
  }

  function showUpdateBanner(onAccept) {
    if (!doc || doc.getElementById('sbOffUpdate')) return;
    const b = doc.createElement('div');
    b.id = 'sbOffUpdate'; b.className = 'sb-off-banner'; b.setAttribute('role', 'status');
    b.innerHTML = '<span>A new version of the app is ready.</span> <button type="button" data-act="update">Update now</button> <button type="button" data-act="later" aria-label="Later">Later</button>';
    b.querySelector('[data-act="update"]').addEventListener('click', () => { b.remove(); onAccept(); setTimeout(() => win.location.reload(), 600); });
    b.querySelector('[data-act="later"]').addEventListener('click', () => b.remove());
    doc.body.appendChild(b);
  }

  // ---- header button, offline badge, dialog
  let panel = null;
  function badge() {
    if (!doc) return;
    let el = doc.getElementById('sbOffBadge');
    if (!el) { el = doc.createElement('div'); el.id = 'sbOffBadge'; el.className = 'sb-off-badge'; el.setAttribute('role', 'status'); el.hidden = true; doc.body.appendChild(el); }
    el.textContent = 'Offline: downloaded subjects still work';
    el.hidden = nav.onLine !== false;
  }

  function addButton() {
    return;   // the header download button is gone (2026-11-30): books are saved with the download icon on each book card (public/sb-offbooks.js)
    if (!doc || !active() || doc.getElementById('sbOffBtn')) return;
    const host = doc.querySelector('.header-right-group');
    if (!host) return;
    const btn = doc.createElement('button');
    btn.id = 'sbOffBtn'; btn.type = 'button'; btn.className = 'sb-off-btn';
    btn.title = 'Offline books'; btn.setAttribute('aria-label', 'Offline books');
    btn.innerHTML = '<span aria-hidden="true">⬇</span>';
    btn.addEventListener('click', () => openPanel());
    host.insertBefore(btn, host.querySelector('.header-user-avatar') || null);
  }

  async function openPanel() {
    if (!doc || panel) return;
    const overlay = doc.createElement('div');
    overlay.className = 'sb-off-overlay'; overlay.setAttribute('role', 'dialog'); overlay.setAttribute('aria-modal', 'true'); overlay.setAttribute('aria-labelledby', 'sbOffTitle');
    // Neon navy design (2026-11-24): header, info banner, storage line, class list (scrolls), footer with About / Store Selected Book. Class names kept for sb-app-download.js and sb-reader-fixes.js.
    overlay.innerHTML = '<div class="sb-off-box"><span class="sb-off-glow sb-off-glow-t" aria-hidden="true"></span><span class="sb-off-glow sb-off-glow-b" aria-hidden="true"></span>' +
      '<div class="sb-off-head"><span class="sb-off-tile" aria-hidden="true">' + ICON.book + '</span><h2 id="sbOffTitle">Offline Books</h2><button type="button" class="sb-off-close" aria-label="Close">' + ICON.x + '</button></div>' +
      '<div class="sb-off-scroll">' +
      '<div class="sb-off-hero"><span class="sb-off-hero-ic" aria-hidden="true">' + ICON.wifi + '</span><div class="sb-off-hero-tx"><b>Download a subject while you are online</b>' +
      '<p class="sb-off-note">It then opens with no connection, kept in this app on this device. Your progress is kept on this device and sent when you are back online.</p></div>' +
      '<span class="sb-off-pill">' + ICON.lock + '<span>Stored for Offline Use<small>inside this app</small></span></span></div>' +
      '<div class="sb-off-meter" aria-live="polite"></div><div class="sb-off-sync" role="status"></div>' +
      '<div class="sb-off-about" hidden><b>About Offline Books</b><p>Tick the subjects you want and press Store Selected Book while you are online. They are stored inside this app on this device (not as separate files) and then open with no connection. ' +
      'Your progress is kept on this device and sent when you are back online. Tick a stored subject and press Remove to free its space.</p></div>' +
      '<div class="sb-off-list">Loading…</div></div>' +
      '<div class="sb-off-foot"><div class="sb-off-progress" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="0" hidden><div class="sb-off-bar"></div></div><p class="sb-off-msg" role="status"></p>' +
      '<div class="sb-off-actions"><button type="button" data-act="about" aria-expanded="false">' + ICON.info + '<span>About Offline Books</span></button>' +
      '<button type="button" data-act="remove" disabled hidden>' + ICON.trash + '<span>Remove</span></button>' +
      '<button type="button" data-act="download" disabled>' + ICON.dl + '<span class="sb-off-dltx">Store Selected Book</span></button></div></div></div>';
    doc.body.appendChild(overlay);
    panel = overlay;
    const q = s => overlay.querySelector(s);
    let release = null;                              // SBA11y.trap: Tab stays in the panel, Escape closes it, the focus goes back to the button that opened it
    const close = () => { if (ctl) ctl.abort(); overlay.remove(); panel = null; doc.removeEventListener('keydown', onKey); if (release) { release(); release = null; } };
    const onKey = e => { if (e.key === 'Escape') close(); };
    if (win.SBA11y) release = win.SBA11y.trap(overlay, { onClose: close }); else doc.addEventListener('keydown', onKey);
    q('.sb-off-close').addEventListener('click', close);
    overlay.addEventListener('click', e => { if (e.target === overlay) close(); });
    let ctl = null, map;
    const msg = (t, bad) => { const m = q('.sb-off-msg'); m.textContent = t; m.className = 'sb-off-msg' + (bad ? ' sb-off-bad' : ''); };

    try { map = await loadMap(); } catch (e) { q('.sb-off-list').textContent = 'The list of books could not be loaded. Connect to the internet once and try again.'; return; }
    const have = await readDownloaded();
    const classNames = {};
    try { (win.DATA && win.DATA.classes || []).forEach(c => { classNames[c.id] = c.name; }); } catch (e) { /* names only */ }
    const byClass = {};
    Object.keys(map.subjects).forEach(id => { (byClass[map.subjects[id].classId] = byClass[map.subjects[id].classId] || []).push(id); });
    const order = Object.keys(byClass).sort((a, b) => (parseInt(a.replace(/\D/g, '') || 0, 10) || 0) - (parseInt(b.replace(/\D/g, '') || 0, 10) || 0));
    q('.sb-off-list').innerHTML = order.map(cid => {
      const rows = byClass[cid].map(id => {
        const s = map.subjects[id], isHave = !!have[id], none = !s.files.length && !s.assets.length;
        return '<label class="sb-off-row"><input type="checkbox" data-id="' + esc(id) + '"' + (none ? ' disabled' : '') + '> <span class="sb-off-name">' + esc(s.name) + '</span> <small>' +
          (none ? 'always available' : mb(s.bytes) + (isHave ? ' · on this device' : '')) + '</small></label>';
      }).join('');
      const n = byClass[cid].filter(id => have[id]).length;
      const name = classNames[cid] || CLASS_LABEL[cid] || (/^cls(\d+)$/.test(cid) ? 'Class ' + cid.slice(3) : cid);
      return '<details data-cid="' + esc(cid) + '" data-sbfix-named="1"><summary>' + classIcon(cid) + '<span class="sb-off-cname">' + esc(name) + (n ? ' <small>(' + n + ' on this device)</small>' : '') + '</span>' +
        '<span class="sb-off-chev" aria-hidden="true">' + ICON.chev + '</span></summary>' + rows + '</details>';
    }).join('');
    // the "About Offline Books" button shows / hides the short explanation above the list
    q('[data-act="about"]').addEventListener('click', () => { const a = q('.sb-off-about'), b = q('[data-act="about"]'); a.hidden = !a.hidden; b.setAttribute('aria-expanded', String(!a.hidden)); if (!a.hidden) a.scrollIntoView({ block: 'nearest' }); });

    const selected = () => [...overlay.querySelectorAll('input[data-id]:checked')].map(i => i.getAttribute('data-id'));
    const refreshMeter = async () => {
      const u = await usage();
      const m = q('.sb-off-meter');
      m.hidden = u.usage == null;
      m.innerHTML = u.usage != null ? ICON.i + '<span>Stored by this app: <em>' + esc(mb(u.usage)) + '</em>' + (u.quota ? ' of about <em>' + esc(mb(u.quota)) + '</em> allowed' : '') + (u.persisted ? ' · protected from automatic clean-up' : '') + '</span>' : '';
    };
    const refreshButtons = async () => {
      const ids = selected();
      const dl = q('[data-act="download"]'), rm = q('[data-act="remove"]'), tx = dl.querySelector('.sb-off-dltx');
      rm.disabled = !ids.some(id => have[id]); rm.hidden = rm.disabled;
      const busyNow = overlay.classList.contains('sb-off-busy');
      if (!ids.length) { dl.disabled = true; tx.textContent = 'Store Selected Book'; if (!busyNow) msg('Tick a subject in a class to store it.'); return; }
      if (!busyNow && /^Tick a subject/.test(q('.sb-off-msg').textContent)) msg('');
      const e = await estimate(ids);
      dl.disabled = e.bytes === 0 && ids.every(id => have[id]);
      tx.textContent = e.bytes ? 'Store Selected Book' + (ids.length > 1 ? 's' : '') + ' (' + mb(e.bytes) + ')' : 'Already on this device';
    };
    // What happened to the student's progress: waiting on this device, sent to the account, or refused / needs a new sign-in (never pretended sent)
    const refreshSync = async () => {
      const S = win.SBSync, el = q('.sb-off-sync');
      if (!S || !S.status || !el) { if (el) el.hidden = true; return; }
      let st, rej = [];
      try { st = await S.status(); rej = (S.rejected && await S.rejected()) || []; } catch (e) { el.hidden = true; return; }
      let t, kind = 'ok';
      if (!st.signedIn) { t = 'Your progress is saved on this device. Sign in to keep it on your account as well.' + (st.pendingGuest ? ' (' + st.pendingGuest + ' change' + (st.pendingGuest === 1 ? '' : 's') + ' will be sent after you sign in.)' : ''); kind = 'info'; }
      else if (!S.isEnabled()) { t = 'You are signed in. Your progress is kept on this device; saving it to the account is not switched on yet.'; kind = 'info'; }
      else if (st.authLost) { t = 'Please sign in again: ' + st.pending + ' change' + (st.pending === 1 ? '' : 's') + ' could not be sent because the sign-in ran out. Nothing is lost; they are sent after you sign in.'; kind = 'bad'; }
      else if (st.pending > 0) { t = st.pending + ' change' + (st.pending === 1 ? '' : 's') + ' saved on this device, waiting to be sent' + (nav.onLine === false ? ' (no connection: they are sent when it returns)' : st.lastError ? ' (the last try failed; it will try again)' : '') + '.'; kind = 'wait'; }
      else { t = 'Everything is saved to your account.'; }
      if (rej.length) t += ' ' + rej.length + ' older change' + (rej.length === 1 ? ' was' : 's were') + ' refused by the server (out of date or not allowed) and dropped.';
      const mark = { ok: '✅', info: '', wait: '⏳', bad: '⚠️' }[kind];
      el.hidden = false; el.className = 'sb-off-sync sb-off-sync-' + kind;
      el.innerHTML = (mark ? mark + ' ' : '') + esc(t) + (kind === 'wait' && nav.onLine !== false ? ' <button type="button" data-act="syncnow">Send now</button>' : '');
    };
    overlay.addEventListener('click', async e => { if (e.target.closest && e.target.closest('[data-act="syncnow"]')) { try { await win.SBSync.sync(); } catch (x) { /* shown below */ } await refreshSync(); } });
    win.addEventListener('online', refreshSync);
    overlay.addEventListener('change', refreshButtons);
    await refreshMeter();
    await refreshSync();
    await refreshButtons();

    q('[data-act="download"]').addEventListener('click', async () => {
      const ids = selected();
      if (!ids.length) return;
      const bar = q('.sb-off-progress'), fill = q('.sb-off-bar');
      bar.hidden = false; ctl = typeof win.AbortController === 'function' ? new win.AbortController() : null;
      overlay.classList.add('sb-off-busy'); msg('Downloading…');
      try {
        const r = await download(ids, { signal: ctl && ctl.signal, onProgress: p => { const pc = p.totalBytes ? Math.round(100 * p.doneBytes / p.totalBytes) : 100; fill.style.width = pc + '%'; bar.setAttribute('aria-valuenow', String(pc)); msg('Downloading… ' + pc + '% (' + p.doneFiles + ' of ' + p.totalFiles + ' files)'); } });
        msg('Done: ' + ids.length + ' subject' + (ids.length > 1 ? 's' : '') + ' ready offline (' + mb(r.bytes) + ' downloaded).');
        Object.assign(have, await readDownloaded());
      } catch (e) {
        msg(e.code === 'quota' ? 'Not enough space on this device. Remove something and try again.' :
          e.code === 'aborted' ? 'Stopped.' :
          e.code === 'integrity' ? 'A file did not match the published version and was not saved. Try again later.' :
          'The download stopped (no connection?). What was fetched is kept; press Download again to continue.', true);
      } finally { overlay.classList.remove('sb-off-busy'); bar.hidden = true; fill.style.width = '0'; await refreshMeter(); await refreshButtons(); }
    });
    q('[data-act="remove"]').addEventListener('click', async () => {
      const ids = selected().filter(id => have[id]);
      if (!ids.length) return;
      const r = await remove(ids);
      ids.forEach(id => { delete have[id]; });
      msg('Removed. ' + mb(r.freed) + ' freed.');
      await refreshMeter(); await refreshButtons();
    });
  }

  // Offline, the service worker answers fetch() from the files the student downloaded but NOT the synchronous request lazy.js makes to load a book
  // (a service worker cannot answer a synchronous request). So the books on the device are read ahead of use with SBLazy.preload (a fetch, which the
  // worker does answer from its cache): lazy.js then finds the text and only has to run it. Done when the page starts without a network and when the
  // network goes away; online nothing changes (the synchronous request goes to the network or the browser's cache as before).
  const WARM_LIMIT = 150 * 1048576;           // bytes of book text kept ready at once; a student who downloaded more than that gets the rest on the next start
  let warmPromise = Promise.resolve();
  function warm(ids) {
    warmPromise = warmPromise.then(async () => {
      if (!win.SBLazy || !win.SBLazy.preload) return;
      const got = await downloaded();
      let used = 0;
      for (const id of (ids || Object.keys(got)).sort((a, b) => ((got[a] || {}).bytes || 0) - ((got[b] || {}).bytes || 0))) {
        const rec = got[id]; if (!rec) continue;
        if (used + (rec.bytes || 0) > WARM_LIMIT) continue;
        let files = rec.files;
        if (!files) { try { files = (await loadMap()).subjects[id].files; } catch (e) { continue; } }
        for (const src of files) { try { await win.SBLazy.preload(src); } catch (e) { /* not a lazy file, or not on the device */ } }
        used += rec.bytes || 0;
      }
    }).catch(() => {});
    return warmPromise;
  }
  const offlineNow = () => !!(win.navigator && win.navigator.onLine === false);

  function init() {
    if (!doc) return;
    if (offlineNow()) warm();
    addButton();
    badge();
    if (win.addEventListener) { win.addEventListener('online', badge); win.addEventListener('offline', () => { badge(); warm(); }); }
    // lazy.js could not fetch a book (offline and not downloaded): say why instead of leaving a blank screen
    if (win.addEventListener) win.addEventListener('sb:lazy-error', e => {
      const m = doc.getElementById('sbOffBadge'); if (!m) return;
      const src = e && e.detail && e.detail.src;
      m.textContent = 'This subject is not on the device. Open the \u2B07 button while online to download it.'; m.hidden = false;
      // but if the file IS on the device (downloaded earlier) the request failed only because a service worker cannot answer a synchronous one: read it ahead
      downloaded().then(got => {
        if (src && offlineNow() && Object.values(got).some(r => r && (r.files || []).includes(src))) { warm(); m.textContent = 'Opening this subject from the device. Wait a moment and tap it again.'; }
      }).catch(() => {});
      setTimeout(badge, 8000);
    });
  }

  return { register, loadMap, estimate, download, remove, downloaded, usage, openPanel, init, supported, active, warm, warmed: () => warmPromise, _fileUrl: fileUrl };
});

// browser start-up: the button and the badge always (when the feature is active), the service worker only on a secure origin
(function () {
  if (typeof window === 'undefined' || !window.SBOffline) return;
  const O = window.SBOffline;
  const secure = location.protocol === 'https:' || /^(localhost|127\.0\.0\.1|\[::1\])$/.test(location.hostname);
  O.init();
  // The service worker installs by downloading the whole start-up shell again in the background: that is done after the first screen is drawn (a few seconds
  // after the page has loaded), so on a slow connection it does not compete with the page the student is waiting for.
  if (secure && O.active()) {
    const go = () => O.register({ reloadOnUpdate: true, autoUpdate: true });
    if (document.readyState === 'complete') setTimeout(go, 3000); else window.addEventListener('load', () => setTimeout(go, 3000));
  }
})();
