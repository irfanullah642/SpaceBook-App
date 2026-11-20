/* Activity progress for students (the coins system was removed on 2026-11-20: no coin counter, no coin popup, nothing is earned).
 *  Logged in: progress lives in the student's account (api/progress.php). Guest: kept on this device and moved into the account at the next login.
 *  Every result reports earned: 0, so pages that used to show coins show nothing.
 * Public API (window.SBRewards, name kept for the pages that call it): ready, get(key), step(key, title, total, i), again(key), onChange(fn). */
(function () {
  'use strict';
  const API = 'api/progress.php';
  const GUEST = 'sb_rewards_guest_v1';
  const STEP_COIN = 1, COMPLETE_COIN = 5, PRACTICE_COIN = 2;
  let user = null;                // signed-in user or null
  let data = {coins: 0, activities: {}};
  const listeners = [];

  // ---------- storage ----------
  function loadGuest() {
    try { const g = JSON.parse(localStorage.getItem(GUEST) || 'null'); if (g && g.activities) return g; } catch (e) { /* storage unavailable */ }
    return {coins: 0, activities: {}};
  }
  function saveGuest() { try { localStorage.setItem(GUEST, JSON.stringify(data)); } catch (e) { /* storage unavailable */ } }
  async function call(action, body) {
    // a write that cannot reach the server waits in the offline queue (js/core/offline_queue.js) and is sent when the connection is back
    if (body !== undefined && window.SBOfflineQueue && user) return window.SBOfflineQueue.send(API + '?action=' + action, body);
    const opts = {credentials: 'same-origin', headers: {}};
    if (body !== undefined) { opts.method = 'POST'; opts.headers['Content-Type'] = 'application/json'; opts.body = JSON.stringify(body); }
    try { const r = await fetch(API + '?action=' + action, opts); return await r.json(); } catch (e) { return {ok: false}; }
  }
  const today = () => new Date().toISOString().slice(0, 10);
  const now = () => new Date().toISOString().slice(0, 19).replace('T', ' ');

  function changed() { listeners.forEach(fn => { try { fn(data); } catch (e) { /* listener error */ } }); }

  async function loadFor(u) {
    user = u;
    if (!user) { data = loadGuest(); changed(); return; }
    if (v2()) { await loadV2(); return; }
    const guest = loadGuest();
    const items = Object.entries(guest.activities).map(([key, a]) => ({key, title: a.title || '', total: a.total, done: a.done}));
    if (items.length) {
      const r = await call('sync', {items});
      if (r.ok) { try { localStorage.removeItem(GUEST); } catch (e) { /* fine */ } }
    }
    const r = await call('get');
    data = r.ok ? {coins: r.coins, activities: r.activities || {}} : loadGuest();
    if (!r.ok) user = null;      // server not reachable: keep working as a guest
    changed();
  }

  // ---------- the rules (same as the server: api/lib/rewards.php) ----------
  // st = {coins, activities}; these functions change it in place and say what happened
  function applyStep(st, key, title, total, i) {
    const a = st.activities[key] || (st.activities[key] = {done: [], total: Math.max(1, Math.min(200, total)), times: 0, first: null, last: null, title});
    let earned = 0, completed = false;
    if (i >= 0 && i < a.total && !a.done.includes(i)) { a.done.push(i); a.done.sort((x, y) => x - y); earned += STEP_COIN; }
    if (!a.times && a.done.length >= a.total) { earned += COMPLETE_COIN; a.times = 1; a.first = a.last = now(); completed = true; }
    st.coins += earned;
    return {earned, completed, times: a.times};
  }
  function applyAgain(st, key) {
    const a = st.activities[key]; if (!a || !a.times) return null;
    const earned = a.last && a.last.slice(0, 10) === today() ? 0 : PRACTICE_COIN;
    a.times++; a.last = now(); st.coins += earned;
    return {earned, times: a.times};
  }
  function guestStep(key, title, total, i) {
    const r = applyStep(data, key, title, total, i); saveGuest();
    return {ok: true, earned: r.earned, completed: r.completed, times: r.times, coins: data.coins};
  }
  function guestAgain(key) {
    const r = applyAgain(data, key); if (!r) return {ok: false};
    saveGuest();
    return {ok: true, earned: r.earned, times: r.times, coins: data.coins};
  }

  // ---------- v2: offline-safe sync (js/core/sync.js, behind the sb_sync_v2 flag) ----------
  // What a signed-in student sees = the last pulled snapshot + the events the server has not confirmed yet,
  // replayed with the same rules. A step is written to the outbox first, so a failed request never loses it
  // and never turns the student into a guest.
  const v2 = () => { try { return !!(window.SBSync && window.SBSync.isEnabled && window.SBSync.isEnabled()); } catch (e) { return false; } };
  let hooked = false;
  function hookV2() {
    if (hooked || !window.SBSync) return;
    hooked = true;
    window.SBSync.on('pulled', () => { if (user && v2()) derive(); });
    window.SBSync.on('coins', () => { if (user && v2()) derive(); });
  }
  async function derive() {
    const snap = await window.SBSync.snapshot(), pend = await window.SBSync.pendingEvents();
    const st = {coins: snap.coins || 0, activities: {}};
    Object.entries(snap.progress || {}).forEach(([k, a]) => { st.activities[k] = {done: (a.done || []).slice(), total: a.total, times: a.times || 0, first: a.first || null, last: a.last || null}; });
    pend.forEach(ev => {
      const p = ev.payload || {};
      if (ev.type === 'step') applyStep(st, p.key, p.title || '', p.total, p.step);
      else if (ev.type === 'again') applyAgain(st, p.key);
    });
    data = st; changed();
  }
  let loadingV2 = null;
  // single-flight: the page announces the sign-in more than once (session check, login form); the guest copy must be asked about and moved once
  function loadV2() {
    if (!loadingV2) loadingV2 = loadV2Once().finally(() => { loadingV2 = null; });
    return loadingV2;
  }
  async function loadV2Once() {
    hookV2();
    await window.SBSync.setUser(user);
    // progress made as a guest on this device joins the account (the page will ask first, see docs/PHASE2_SYNC_DESIGN.md)
    const guest = loadGuest();
    let moved = 0;
    if (Object.keys(guest.activities).length && (!window.SBConsent || await window.SBConsent.guestData(user.id))) {   // never moved silently: it may belong to someone else
      for (const [key, a] of Object.entries(guest.activities)) {
        for (const i of a.done) { await window.SBSync.emit('step', {key, title: a.title || '', total: a.total, step: i}); moved++; }
      }
    }
    if (moved) { try { localStorage.removeItem(GUEST); } catch (e) { /* fine */ } toast('Your progress on this device was added to your account'); }
    await derive();
    window.SBSync.sync().then(() => derive()).catch(() => { /* offline: the outbox keeps everything */ });
  }
  // ---------- public actions ----------
  async function step(key, title, total, i, x, y) {
    let r;
    if (user && v2()) {
      const before = data.coins, wasDone = ((data.activities[key] || {}).times || 0) > 0;
      try { await window.SBSync.emit('step', {key, title, total, step: i}); await derive(); } catch (e) { return {ok: false, earned: 0}; }
      const a = data.activities[key] || {};
      r = {ok: true, earned: data.coins - before, completed: !wasDone && (a.times || 0) > 0, times: a.times || 0, coins: data.coins};
    } else if (user) {
      r = await call('step', {key, title, total, step: i});
      if (r.queued) { const a = applyStep(data, key, title, total, i); r = {ok: true, earned: a.earned, completed: a.completed, times: a.times, coins: data.coins}; }   // offline: counted here now, sent later
      else if (r.ok) {
        const a = data.activities[key] || (data.activities[key] = {done: [], total, times: 0, first: null, last: null});
        if (!a.done.includes(i)) a.done.push(i);
        a.times = r.times; if (r.completed) a.first = a.last = now();
        data.coins = r.coins;
      } else if (r.error) { user = null; data = loadGuest(); r = guestStep(key, title, total, i); }   // logged out elsewhere
      else r = {ok: false, earned: 0};
    } else r = guestStep(key, title, total, i);
    changed();
    return noCoins(r);
  }
  async function again(key, x, y) {
    let r;
    if (user && v2()) {
      const a0 = data.activities[key];
      if (!a0 || !a0.times) r = {ok: false};
      else {
        const before = data.coins;
        try { await window.SBSync.emit('again', {key}); await derive(); } catch (e) { return {ok: false}; }
        r = {ok: true, earned: data.coins - before, times: (data.activities[key] || {}).times, coins: data.coins};
      }
    } else if (user) {
      r = await call('again', {key});
      if (r.queued) { const a = applyAgain(data, key); r = a ? {ok: true, earned: a.earned, times: a.times, coins: data.coins} : {ok: false}; }
      else if (r.ok) { const a = data.activities[key]; if (a) { a.times = r.times; a.last = now(); } data.coins = r.coins; }
    } else r = guestAgain(key);
    changed();
    return noCoins(r);
  }

  // ---------- what callers get back: never a coin amount ----------
  function noCoins(r) { const o = Object.assign({}, r || {ok: false}); o.earned = 0; delete o.coins; return o; }
  function toast(text) {
    const t = document.createElement('div'); t.textContent = text;
    t.style.cssText = 'position:fixed;left:50%;bottom:24px;transform:translateX(-50%);z-index:10003;background:#14532d;color:#fff;border-radius:12px;padding:.55rem 1rem;font:700 .92rem system-ui,sans-serif;box-shadow:0 8px 20px rgba(0,0,0,.2);max-width:90vw;text-align:center';
    document.body.appendChild(t); setTimeout(() => t.remove(), 3200);
  }
  // a coin chip left over from an older cached page is taken away
  function dropOldChip() { document.querySelectorAll('.sbr-chip,.sbr-pop,.sbr-fly').forEach(el => el.remove()); }

  let resolveReady; const ready = new Promise(r => { resolveReady = r; });
  let first = true;
  document.addEventListener('spacebook:auth', e => {
    const u = e.detail && e.detail.user;
    if (!first && (u && user && u.id === user.id)) return;
    loadFor(u).then(() => { if (first) { first = false; resolveReady(); } });
  });
  // no account system on this page (or it never answers): start as a guest
  setTimeout(() => { if (first) { first = false; data = loadGuest(); changed(); resolveReady(); } }, 4000);
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', dropOldChip); else dropOldChip();

  window.SBRewards = {
    ready,
    get: key => data.activities[key] || null,
    step, again,
    onChange: fn => listeners.push(fn),
    get signedIn() { return !!user; },
  };
})();
