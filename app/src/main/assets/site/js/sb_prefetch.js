/* sb_prefetch.js — books open quickly: their data files are downloaded before the click (owner, 2026-11-04: "when I click on a book it
 * loads very slow ... as I click on a book it quickly opens").
 * On the lazy page (lazy.html, what the live site serves) a book's data is fetched only when it is opened. This file starts that fetch earlier:
 *   - the moment a pointer rests on a book card, a finger touches it or it gets keyboard focus (the click follows ~150-300 ms later);
 *   - while a class's book shelf is on screen and the page is idle, the books of that class one after another (one download at a time, so
 *     the server and a phone's connection are never flooded; not on a metered / slow connection or with Data Saver on).
 * Files are only downloaded (SBLazy.prepare), not run, so nothing on the page changes; opening the book then runs them from memory.
 * Does nothing on the eager page (index.html), where every file is already loaded. */
(function () {
  'use strict';
  const L = () => window.SBLazy && window.SBLazy.prepare && window.SBLazy.filesFor ? window.SBLazy : null;
  const OPEN = /openSubject\(\s*'([^']+)'\s*,\s*'([^']+)'/;
  const warmed = new Set();
  let queue = [], busy = false;

  function target(el) {
    for (let e = el, i = 0; e && e !== document && i < 6; e = e.parentElement, i++) {
      const m = OPEN.exec((e.getAttribute && e.getAttribute('onclick')) || '');
      if (m) return {cls: m[1], subj: m[2]};
      if (e.dataset && e.dataset.cls && e.dataset.subj) return {cls: e.dataset.cls, subj: e.dataset.subj};
    }
    return null;
  }
  function warm(t, urgent) {
    const lz = L(); if (!lz || !t) return Promise.resolve();
    const key = t.cls + ':' + t.subj;
    if (warmed.has(key)) return Promise.resolve();
    const files = lz.filesFor(t.cls, t.subj);
    warmed.add(key);
    if (!files.length) return Promise.resolve();
    if (urgent) queue = queue.filter(q => q.cls + ':' + q.subj !== key);
    return lz.prepare(files).catch(() => { warmed.delete(key); });
  }
  // one background download at a time, only while the page is idle
  const idle = cb => (window.requestIdleCallback ? requestIdleCallback(cb, {timeout: 2500}) : setTimeout(cb, 400));
  function pump() {
    if (busy || !queue.length) return;
    busy = true;
    idle(() => { const t = queue.shift(); warm(t, false).then(() => { busy = false; pump(); }); });
  }
  function frugal() {
    const c = navigator.connection;
    return !!(c && (c.saveData || /(^|-)[23]g$/.test(c.effectiveType || '')));
  }
  function shelf() {
    if (!L() || frugal()) return;
    const cards = [...document.querySelectorAll('[onclick*="openSubject("]')].filter(e => e.offsetParent);
    const seen = new Set(queue.map(q => q.cls + ':' + q.subj));
    cards.forEach(e => { const t = target(e); if (t && !warmed.has(t.cls + ':' + t.subj) && !seen.has(t.cls + ':' + t.subj)) { queue.push(t); seen.add(t.cls + ':' + t.subj); } });
    pump();
  }

  const onIntent = ev => { const t = target(ev.target); if (t) warm(t, true); };
  document.addEventListener('pointerover', onIntent, {passive: true});
  document.addEventListener('touchstart', onIntent, {passive: true});
  document.addEventListener('focusin', onIntent);

  // a new shelf (class page) appears: queue its books; wait for the page to settle first
  let t = 0;
  new MutationObserver(() => { clearTimeout(t); t = setTimeout(shelf, 1200); }).observe(document.documentElement, {childList: true, subtree: true});
  window.SBPrefetch = {warm: (cls, subj) => warm({cls, subj}, true), queued: () => queue.length};
})();
