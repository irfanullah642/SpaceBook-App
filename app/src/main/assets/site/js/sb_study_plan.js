/* ======================================================================
 *  sb_study_plan.js — Study Plan page (replaces the old demo plan)
 *
 *  A student makes any number of plans: a whole class, chosen subjects or
 *  chosen chapters, between two dates, on chosen weekdays, at one or more
 *  study times. The planner takes every chapter's lesson parts, SLOs, MCQs,
 *  short / long questions, true-false, blanks, matching, numericals and
 *  exercise questions (js/study_plan_index.js) and spreads them over the
 *  study sessions by the time each kind of item takes.
 *
 *  Tracking: each task is ticked (or partly done); unfinished work from
 *  past sessions is shown again as "From earlier" until it is done, and
 *  "Re-plan the rest" spreads what is left over the remaining days.
 *  Reminders: a browser notification + an in-page banner when a session
 *  starts; clicking either opens that chapter at the right tab.
 *  Plans are kept in this browser and, when logged in, in the account
 *  (api/study_plans.php). Finishing tasks earns coins (sb_rewards.js).
 * ====================================================================== */
(function () {
  'use strict';
  const INDEX = () => window.SB_STUDY_INDEX || {classes: []};
  const LS_PLANS = 'sb_study_plans_v1';
  const LS_NOTIFIED = 'sb_study_notified_v1';
  const API = 'api/study_plans.php';

  // kinds of work, in the order they are studied inside a chapter; m = minutes per item
  const CATS = [
    ['read', 'Lesson parts', 'سبق کے حصے', 20, '📖'],
    ['slo', 'SLOs', 'حاصلاتِ تعلم', 3, '🎯'],
    ['mcq', 'MCQs', 'کثیر الانتخابی', 1.5, '🔘'],
    ['tf', 'True / False', 'درست / غلط', 1, '✔️'],
    ['blank', 'Fill in the blanks', 'خالی جگہ', 1, '✏️'],
    ['match', 'Matching', 'ملاپ', 2, '🔗'],
    ['sq', 'Short questions', 'مختصر سوالات', 5, '📝'],
    ['lq', 'Long questions', 'تفصیلی سوالات', 15, '📄'],
    ['num', 'Numericals / problems', 'عددی سوالات', 8, '🧮'],
    ['ex', 'Other exercise questions', 'دیگر مشقی سوالات', 4, '🧩'],
  ];
  const CAT = Object.fromEntries(CATS.map(([k, en, ur, m, ic]) => [k, {k, en, ur, m, ic}]));
  const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => [...(root || document).querySelectorAll(sel)];
  const pad = n => String(n).padStart(2, '0');
  const ymd = d => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  const parseYmd = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
  const mins = t => { const [h, m] = String(t).split(':').map(Number); return h * 60 + m; };
  const hm = t => { const m = mins(t); const h = Math.floor(m / 60), mm = m % 60; return ((h + 11) % 12 + 1) + ':' + pad(mm) + (h < 12 ? ' AM' : ' PM'); };
  const nowMin = () => { const d = new Date(); return d.getHours() * 60 + d.getMinutes(); };
  const today = () => ymd(new Date());
  const fmtDate = s => parseYmd(s).toLocaleDateString(undefined, {weekday: 'short', day: 'numeric', month: 'short'});
  const dur = m => (m >= 60 ? Math.floor(m / 60) + ' h ' : '') + (m % 60 ? Math.round(m % 60) + ' min' : (m >= 60 ? '' : '0 min'));
  const uid = () => 'p' + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);

  // ---------- index helpers ----------
  const classOf = id => INDEX().classes.find(c => c.id === id);
  const subjOf = (cid, sid) => ((classOf(cid) || {}).subjects || []).find(s => s.id === sid);
  const chTitle = t => String(t || '').replace(/\s+/g, ' ').trim();
  const shortCh = t => { const s = chTitle(t); const m = s.match(/^(\S{1,6})\s+(.*)$/); return m ? {no: m[1], name: m[2]} : {no: '', name: s}; };

  // ---------- storage ----------
  let plans = [];
  function loadLocal() { try { const v = JSON.parse(localStorage.getItem(LS_PLANS) || '[]'); return Array.isArray(v) ? v : []; } catch (e) { return []; } }
  function saveLocal() { try { localStorage.setItem(LS_PLANS, JSON.stringify(plans)); } catch (e) { /* storage full or blocked */ } }
  let signedIn = false;
  async function api(action, body) {
    const o = {credentials: 'same-origin', headers: {}};
    if (body !== undefined) { o.method = 'POST'; o.headers['Content-Type'] = 'application/json'; o.body = JSON.stringify(body); }
    // a plan saved or deleted without a connection waits in the offline queue (js/core/offline_queue.js); the newest change to a plan replaces older ones
    if (body !== undefined && signedIn && window.SBOfflineQueue) return window.SBOfflineQueue.send(API + '?action=' + action, body, {dedupe: 'plan:' + ((body.plan && body.plan.id) || body.id || action)});
    try { const r = await fetch(API + '?action=' + action, o); return await r.json(); } catch (e) { return {ok: false}; }
  }
  // ---- v2: offline-safe sync (js/core/sync.js, behind the sb_sync_v2 flag) ----
  // Every change is written to the outbox first (plan.save with the revision it was based on, plan.delete). The server
  // numbers the revisions and merges concurrent edits from two devices (api/lib/plans.php); the page shows the local
  // plans and folds in what a pull brings, never overwriting an edit that is still waiting to be sent and never
  // bringing back a plan whose deletion is waiting to be sent.
  const v2 = () => { try { return !!(window.SBSync && window.SBSync.isEnabled && window.SBSync.isEnabled()); } catch (e) { return false; } };
  const stripRev = p => { const c = Object.assign({}, p); delete c.rev; return c; };
  let hooked = false;
  function hookV2() {
    if (hooked || !window.SBSync) return;
    hooked = true;
    window.SBSync.on('pulled', () => { if (signedIn && v2()) mergeSnapshot(); });
  }
  async function mergeSnapshot() {
    const snap = await window.SBSync.snapshot(), pend = await window.SBSync.pendingEvents();
    const saving = new Set(pend.filter(e => e.type === 'plan.save' && e.payload && e.payload.plan).map(e => e.payload.plan.id));
    const deleting = new Set(pend.filter(e => e.type === 'plan.delete' && e.payload).map(e => e.payload.id));
    const byId = new Map(plans.map(p => [p.id, p]));
    Object.keys(snap.plansDeleted || {}).forEach(id => byId.delete(id));                 // a deletion made anywhere wins
    Object.values(snap.plans || {}).forEach(sp => {
      if (deleting.has(sp.id)) return;                                                   // we deleted it; the event is on its way
      const lp = byId.get(sp.id);
      if (!lp) byId.set(sp.id, sp);
      else if (saving.has(sp.id)) lp.rev = Math.max(lp.rev || 0, sp.rev || 0);           // keep our newer edit; later edits are based on this revision
      else if ((sp.rev || 0) > (lp.rev || 0)) byId.set(sp.id, sp);
    });
    plans = [...byId.values()];
    saveLocal();
    if (onPage()) render();
  }
  let syncingV2 = null;
  function syncV2(user) {      // single-flight, see loadV2 in sb_rewards.js
    if (!syncingV2) syncingV2 = syncV2Once(user).finally(() => { syncingV2 = null; });
    return syncingV2;
  }
  async function syncV2Once(user) {
    signedIn = true;
    hookV2();
    await window.SBSync.setUser(user);
    const pend = await window.SBSync.pendingEvents();
    const queued = new Set(pend.filter(e => e.type === 'plan.save' && e.payload && e.payload.plan).map(e => e.payload.plan.id));
    // plans made on this device before they were ever synced go to the account, if the student agrees (shared computers)
    const unsynced = plans.filter(p => !p.rev && !queued.has(p.id));
    if (unsynced.length && (!window.SBConsent || await window.SBConsent.guestData(user.id))) {
      for (const p of unsynced) await window.SBSync.emit('plan.save', {plan: stripRev(p), baseRev: 0});
    }
    try { await window.SBSync.sync(); } catch (e) { /* offline: the outbox keeps everything */ }
    await mergeSnapshot();
  }
  function persist(p) {
    p.updatedAt = Date.now();
    saveLocal();
    if (v2()) { if (signedIn) window.SBSync.emit('plan.save', {plan: stripRev(p), baseRev: p.rev || 0}).catch(() => {}); return; }
    if (signedIn) api('save', {plan: p});
  }
  function removePlan(p) {
    plans = plans.filter(x => x !== p);
    saveLocal();
    if (v2()) { if (signedIn) window.SBSync.emit('plan.delete', {id: p.id}).catch(() => {}); }
    else if (signedIn) api('delete', {id: p.id});
  }
  async function syncWithAccount() {
    const r = await api('list');
    if (!r.ok) { signedIn = false; return; }
    signedIn = true;
    const byId = new Map(plans.map(p => [p.id, p]));
    (r.deleted || []).forEach(id => byId.delete(id));
    for (const sp of r.plans || []) { const lp = byId.get(sp.id); if (!lp || (sp.updatedAt || 0) > (lp.updatedAt || 0)) byId.set(sp.id, sp); }
    plans = [...byId.values()];
    saveLocal();
    const serverIds = new Set((r.plans || []).map(p => p.id));
    plans.filter(p => !serverIds.has(p.id)).forEach(p => api('save', {plan: p}));
    if (onPage()) render();
  }
  document.addEventListener('spacebook:auth', e => {
    if (e.detail && e.detail.user) { if (v2()) syncV2(e.detail.user); else syncWithAccount(); }
    else signedIn = false;
  });

  // ---------- planner ----------
  // work units in study order: subjects take turns chapter by chapter
  function buildWork(classId, scope, cats) {
    const queues = scope.map(sc => {
      const S = subjOf(classId, sc.subj); if (!S) return [];
      return sc.ch.map(i => ({s: sc.subj, i, c: (S.chapters[i] || {}).c || {read: 1}}));
    }).filter(q => q.length);
    const order = [];
    for (let r = 0; queues.some(q => q.length); r++) queues.forEach(q => { if (q.length) order.push(q.shift()); });
    const work = [];
    order.forEach(ch => CATS.forEach(([k]) => { const n = cats.includes(k) ? (ch.c[k] || 0) : 0; if (n) work.push({s: ch.s, ch: ch.i, cat: k, n, w: CAT[k].m}); }));
    return work;
  }
  // Which days are study days. A rule is {weekdays:[0-6], skip:[ymd], extra:[ymd], alt:bool}:
  // weekdays = the usual study days, skip = dates off (holidays, exams, travel),
  // extra = additional dates even on a day off, alt = only every other study day.
  // (Plans made before this keep working: a plain weekdays array is accepted.)
  function ruleOf(x) {
    const r = Array.isArray(x) ? {weekdays: x} : (x || {});
    return {weekdays: r.weekdays || [0, 1, 2, 3, 4, 5, 6], skip: r.skip || [], extra: r.extra || [], alt: !!r.alt};
  }
  function dayKind(d, rule) {   // 'study' | 'off' | 'skip' | 'extra' (before every-other-day thinning)
    const key = ymd(d);
    if (rule.skip.includes(key)) return 'skip';
    if (rule.extra.includes(key)) return 'extra';
    return rule.weekdays.includes(d.getDay()) ? 'study' : 'off';
  }
  function studyDates(start, end, ruleIn, altFrom) {
    const rule = ruleOf(ruleIn);
    const out = [];
    let n = 0;
    // every-other-day counts from the plan's first day so re-planning keeps the same rhythm
    const from = rule.alt && altFrom && altFrom < start ? altFrom : start;
    for (let d = parseYmd(from), e = parseYmd(end); d <= e && out.length < 1000; d.setDate(d.getDate() + 1)) {
      const k = dayKind(d, rule);
      if (k === 'extra') { if (ymd(d) >= start) out.push(ymd(d)); continue; }
      if (k !== 'study') continue;
      const keep = !rule.alt || n % 2 === 0;
      n++;
      if (keep && ymd(d) >= start) out.push(ymd(d));
    }
    return out;
  }
  const planRule = p => ruleOf({weekdays: p.weekdays, skip: p.skip, extra: p.extra, alt: p.alt});
  function ruleLabel(rule) {
    const r = ruleOf(rule);
    const w = r.weekdays.slice().sort();
    let t = w.length === 7 ? 'every day' : w.join() === '1,2,3,4,5,6' ? 'Mon–Sat' : w.join() === '1,2,3,4,5' ? 'Mon–Fri' : w.map(d => DAYS[d]).join(', ');
    if (r.alt) t += ' · every other day';
    if (r.skip.length) t += ' · ' + r.skip.length + ' date' + (r.skip.length > 1 ? 's' : '') + ' off';
    if (r.extra.length) t += ' · ' + r.extra.length + ' extra date' + (r.extra.length > 1 ? 's' : '');
    return t;
  }

  // ---------- days & dates editor (wizard and existing plans) ----------
  const PRESETS = [['all', 'Every day', [0, 1, 2, 3, 4, 5, 6]], ['monsat', 'Mon–Sat (Sunday off)', [1, 2, 3, 4, 5, 6]],
    ['monfri', 'Mon–Fri (weekend off)', [1, 2, 3, 4, 5]], ['nofri', 'Friday off', [0, 1, 2, 3, 4, 6]], ['wkend', 'Weekends only', [0, 6]]];
  // group sorted dates into ranges for display
  function ranges(list) {
    const out = [];
    list.slice().sort().forEach(d => {
      const last = out[out.length - 1];
      if (last) { const nx = parseYmd(last.to); nx.setDate(nx.getDate() + 1); if (ymd(nx) === d) { last.to = d; return; } }
      out.push({from: d, to: d});
    });
    return out;
  }
  const rangeLabel = r => r.from === r.to ? fmtDate(r.from) : fmtDate(r.from) + ' – ' + fmtDate(r.to);
  // the pieces of the editor: quick choices, weekdays, and the rest (every other day, skipped dates, calendar); the wizard shows the rest folded
  function presetsHtml(r) {
    const w = r.weekdays.slice().sort().join();
    return `<div class="spx-presets">${PRESETS.map(([id, label, wd]) => `<button type="button" class="spx-chipb ${wd.join() === w && !r.alt ? 'on' : ''}" data-rule="preset" data-v="${id}">${label}</button>`).join('')}</div>`;
  }
  const weekdaysHtml = r => `<div class="spx-days-pick">${DAYS.map((d, i) => `<label class="spx-pill"><input type="checkbox" value="${i}" ${r.weekdays.includes(i) ? 'checked' : ''} data-rule="wd"><span>${d}</span></label>`).join('')}</div>`;
  function daysEditorHtml(rule, start, end, lockBefore) {
    const r = ruleOf(rule);
    return `<div class="spx-rules">
      <div class="spx-rl"><span class="spx-rl-h">Quick choice</span>${presetsHtml(r)}</div>
      <div class="spx-rl"><span class="spx-rl-h">Study on</span>${weekdaysHtml(r)}</div>
      ${moreRulesHtml(r, start, end, lockBefore)}
    </div>`;
  }
  function moreRulesHtml(rule, start, end, lockBefore) {
    const r = ruleOf(rule);
    const cal = calendarHtml(r, start, end, lockBefore);
    return `<label class="spx-check"><input type="checkbox" data-rule="alt" ${r.alt ? 'checked' : ''}> Every other day only (study one day, rest the next)</label>
      <div class="spx-rl"><span class="spx-rl-h">Skip dates</span>
        <div class="spx-row spx-skiprow"><label>From <input type="date" data-rule="skipFrom" min="${start}" max="${end}"></label><label>To <input type="date" data-rule="skipTo" min="${start}" max="${end}"></label>
          <button type="button" class="spx-btn spx-sm" data-rule="skipAdd">➖ Skip these dates</button></div>
        <p class="spx-muted">Holidays, exams, a wedding or travel. Leave "To" empty to skip one date. You can also click days in the calendar.</p>
        ${r.skip.length ? `<div class="spx-datechips">${ranges(r.skip).map(x => `<span class="spx-dchip spx-dchip-skip">🚫 ${esc(rangeLabel(x))}<button type="button" data-rule="unskip" data-from="${x.from}" data-to="${x.to}" aria-label="Study on these dates again">×</button></span>`).join('')}</div>` : ''}
        ${r.extra.length ? `<div class="spx-datechips">${ranges(r.extra).map(x => `<span class="spx-dchip spx-dchip-extra">➕ ${esc(rangeLabel(x))}<button type="button" data-rule="unextra" data-from="${x.from}" data-to="${x.to}" aria-label="Remove extra dates">×</button></span>`).join('')}</div>` : ''}
      </div>
      ${cal}`;
  }
  function calendarHtml(r, start, end, lockBefore) {
    if (!start || !end || end < start) return '';
    const s = parseYmd(start), e = parseYmd(end);
    const study = new Set(studyDates(start, end, r, r.altFrom));
    const months = [];
    for (let m = new Date(s.getFullYear(), s.getMonth(), 1); m <= e && months.length < 14; m.setMonth(m.getMonth() + 1)) months.push(new Date(m));
    const head = DAYS.map(d => `<i>${d.slice(0, 2)}</i>`).join('');
    return `<div class="spx-cal-legend"><span class="spx-lg spx-c-study">Study</span><span class="spx-lg spx-c-extra">Extra day</span><span class="spx-lg spx-c-skip">Skipped</span><span class="spx-lg spx-c-off">Day off</span><span class="spx-muted">Click a day to switch it on or off.</span></div>
      <div class="spx-cal">${months.map(m => {
        const first = new Date(m.getFullYear(), m.getMonth(), 1).getDay();
        const days = new Date(m.getFullYear(), m.getMonth() + 1, 0).getDate();
        let cells = '';
        for (let k = 0; k < first; k++) cells += '<span></span>';
        for (let dn = 1; dn <= days; dn++) {
          const d = new Date(m.getFullYear(), m.getMonth(), dn), key = ymd(d);
          if (key < start || key > end) { cells += `<span class="spx-c-out">${dn}</span>`; continue; }
          const k = dayKind(d, r);
          const cls = k === 'skip' ? 'skip' : k === 'extra' ? 'extra' : study.has(key) ? 'study' : 'off';
          const locked = lockBefore && key < lockBefore;
          cells += `<button type="button" class="spx-c-${cls}${key === today() ? ' spx-c-today' : ''}" data-rule="day" data-d="${key}" ${locked ? 'disabled' : ''} title="${esc(fmtDate(key))}: ${{study: 'study day', extra: 'extra study day', skip: 'skipped', off: 'day off'}[cls]}">${dn}</button>`;
        }
        return `<div class="spx-month"><div class="spx-month-h">${m.toLocaleDateString(undefined, {month: 'long', year: 'numeric'})}</div><div class="spx-month-g">${head}${cells}</div></div>`;
      }).join('')}</div>`;
  }
  // apply one editor event to a rule; returns true when the rule changed
  function applyRuleEvent(t, rule, box, start, end) {
    const a = t.dataset.rule;
    if (!a) return false;
    const r = rule;
    const span = (from, to) => { const out = []; for (let d = parseYmd(from), e = parseYmd(to || from); d <= e && out.length < 400; d.setDate(d.getDate() + 1)) out.push(ymd(d)); return out; };
    if (a === 'preset') { r.weekdays = PRESETS.find(x => x[0] === t.dataset.v)[2].slice(); r.alt = false; return true; }
    if (a === 'wd') { r.weekdays = $$('[data-rule="wd"]:checked', box).map(x => +x.value); return true; }
    if (a === 'alt') { r.alt = t.checked; return true; }
    if (a === 'skipAdd') {
      const from = (box.querySelector('[data-rule="skipFrom"]') || {}).value, to = (box.querySelector('[data-rule="skipTo"]') || {}).value || from;
      if (!from) { alert('Choose the first date to skip.'); return false; }
      const [x, y] = from <= to ? [from, to] : [to, from];
      const add = span(x, y).filter(d => d >= start && d <= end);
      r.skip = [...new Set(r.skip.concat(add))].sort();
      r.extra = r.extra.filter(d => !add.includes(d));
      return true;
    }
    if (a === 'unskip') { const rm = span(t.dataset.from, t.dataset.to); r.skip = r.skip.filter(d => !rm.includes(d)); return true; }
    if (a === 'unextra') { const rm = span(t.dataset.from, t.dataset.to); r.extra = r.extra.filter(d => !rm.includes(d)); return true; }
    if (a === 'day') {
      const key = t.dataset.d, d = parseYmd(key), k = dayKind(d, r);
      if (k === 'skip') r.skip = r.skip.filter(x => x !== key);
      else if (k === 'extra') r.extra = r.extra.filter(x => x !== key);
      else if (k === 'off' || t.classList.contains('spx-c-off')) r.extra = r.extra.concat(key).sort();
      else r.skip = r.skip.concat(key).sort();
      return true;
    }
    return false;
  }
  function slotMin(s) { const m = mins(s.to) - mins(s.from); return Number.isFinite(m) ? Math.max(5, m) : 5; }
  // spread work over sessions in proportion to each session's length; items of one kind may be split
  function schedule(work, sessions) {
    const total = work.reduce((a, x) => a + x.n * x.w, 0);
    const cap = sessions.reduce((a, s) => a + s.len, 0);
    if (!sessions.length) return;
    const ratio = cap > 0 && Number.isFinite(total) ? total / cap : 1;
    let wi = 0, used = 0; // used = items of work[wi] already placed
    sessions.forEach((s, si) => {
      s.tasks = s.tasks || [];
      let room = s.len * ratio;
      const last = si === sessions.length - 1;
      while (wi < work.length) {
        const x = work[wi], left = x.n - used;
        let take = last ? left : Math.min(left, Math.floor((room + 1e-6) / x.w));
        if (!Number.isFinite(take)) take = left;
        if (take <= 0) {
          // an item that does not fit: place it here only if this session is still mostly empty
          if (room >= x.w / 2 || !s.tasks.length) take = 1; else break;
        }
        const base = (x.a || 1) - 1;   // re-planned work keeps its real item numbers
        const prev = s.tasks[s.tasks.length - 1];
        if (prev && prev.s === x.s && prev.ch === x.ch && prev.cat === x.cat && prev.b === base + used) { prev.b += take; prev.n += take; }
        else s.tasks.push({id: uid(), s: x.s, ch: x.ch, cat: x.cat, a: base + used + 1, b: base + used + take, n: take, done: 0});
        used += take; room -= take * x.w;
        if (used >= x.n) { wi++; used = 0; }
        if (room <= 0 && !last) break;
      }
    });
  }
  function makeSessions(dates, slots, fromNowOn) {
    const out = [];
    const t = today(), nm = nowMin();
    dates.forEach(d => slots.forEach((sl, k) => {
      if (fromNowOn && d === t && mins(sl.to) <= nm) return;
      out.push({id: uid(), date: d, slot: k, from: sl.from, to: sl.to, len: slotMin(sl), tasks: []});
    }));
    return out;
  }
  function createPlan(o) {
    const dates = studyDates(o.start, o.end, {weekdays: o.weekdays, skip: o.skip, extra: o.extra, alt: o.alt});
    let revDate = null;
    if (o.revision && dates.length >= 3) revDate = dates.pop();
    const sessions = makeSessions(dates, o.slots, false);
    schedule(buildWork(o.classId, o.scope, o.cats), sessions);
    if (revDate) o.slots.forEach((sl, k) => sessions.push({id: uid(), date: revDate, slot: k, from: sl.from, to: sl.to, len: slotMin(sl), revision: true,
      tasks: [{id: uid(), cat: 'rev', n: 1, done: 0, a: 1, b: 1}]}));
    return {id: uid(), name: o.name, classId: o.classId, scope: o.scope, cats: o.cats, start: o.start, end: o.end, weekdays: o.weekdays,
      skip: o.skip || [], extra: o.extra || [], alt: !!o.alt, slots: o.slots, revision: !!revDate, sessions, createdAt: Date.now(), updatedAt: Date.now(),
      ...(o.purpose ? {purpose: o.purpose} : {})};
  }
  // re-plan: everything not done yet goes onto the sessions from now on
  function replan(p, skippedDay) {
    const t = today(), nm = nowMin();
    const isFuture = s => s.date > t || (s.date === t && mins(s.to) > nm);
    const leftover = [];
    p.sessions.forEach(s => s.tasks.forEach(k => { if (k.cat !== 'rev' && k.done < k.n) leftover.push(k); }));
    // past sessions (and a day being skipped) keep only the work already done on them
    const keep = p.sessions.filter(s => !isFuture(s) || s.date === skippedDay)
      .map(s => ({...s, tasks: s.tasks.filter(k => k.done > 0 || (k.cat === 'rev' && s.date !== skippedDay))}))
      .map(s => { s.tasks = s.tasks.map(k => k.done < k.n && k.cat !== 'rev' ? {...k, n: k.done, b: k.a + k.done - 1} : k); return s; })
      .filter(s => s.tasks.length);
    const work = [];
    leftover.forEach(k => { const rest = k.n - k.done; const prev = work[work.length - 1];
      const a = k.a + k.done;
      if (prev && prev.s === k.s && prev.ch === k.ch && prev.cat === k.cat && prev.a + prev.n === a) prev.n += rest;
      else work.push({s: k.s, ch: k.ch, cat: k.cat, n: rest, w: CAT[k.cat].m, a}); });
    const dates = studyDates(t, p.end, planRule(p), p.start);
    let revDate = null;
    if (p.revision && dates.length >= 2) revDate = dates.pop();
    const fresh = makeSessions(dates, p.slots, true);
    schedule(work, fresh);
    if (revDate) p.slots.forEach((sl, k) => fresh.push({id: uid(), date: revDate, slot: k, from: sl.from, to: sl.to, len: slotMin(sl), revision: true,
      tasks: [{id: uid(), cat: 'rev', n: 1, done: 0, a: 1, b: 1}]}));
    p.sessions = keep.concat(fresh.filter(s => s.tasks.length)).sort((x, y) => (x.date + x.from).localeCompare(y.date + y.from));
    persist(p);
  }

  // ---------- plan queries ----------
  const taskMin = k => (k.cat === 'rev' ? 0 : CAT[k.cat].m * k.n);
  function planStats(p) {
    let all = 0, done = 0, tasks = 0, checked = 0, selfMarked = 0;     // checked = tasks learnt by passing the check, selfMarked = ticked by the student
    const byCat = {};
    p.sessions.forEach(s => s.tasks.forEach(k => {
      if (k.cat === 'rev') return;
      tasks++; if (k.done >= k.n && k.learn) { if (k.learn.mode === 'check') checked++; else selfMarked++; }
      all += taskMin(k); done += CAT[k.cat].m * Math.min(k.done, k.n);
      byCat[k.cat] = byCat[k.cat] || {n: 0, done: 0}; byCat[k.cat].n += k.n; byCat[k.cat].done += Math.min(k.done, k.n);
    }));
    return {all, done, pct: all ? Math.round(done * 100 / all) : 0, byCat, tasks, checked, selfMarked};
  }
  const sessionEnded = s => s.date < today() || (s.date === today() && mins(s.to) <= nowMin());
  function pendingFromEarlier(p) {
    const out = [];
    p.sessions.forEach(s => { if (sessionEnded(s) && !s.revision) s.tasks.forEach(k => { if (k.done < k.n) out.push({s, k}); }); });
    return out;
  }
  function currentSession(p) {
    const t = today(), nm = nowMin();
    return p.sessions.find(s => s.date === t && mins(s.from) <= nm && nm < mins(s.to)) || null;
  }
  function nextSession(p) {
    const t = today(), nm = nowMin();
    return p.sessions.find(s => s.date > t || (s.date === t && mins(s.from) > nm)) || null;
  }
  function scopeLabel(p) {
    const C = classOf(p.classId); const cn = C ? C.name : p.classId;
    if (p.scope.length === (C ? C.subjects.length : -1) && p.scope.every(sc => { const S = subjOf(p.classId, sc.subj); return S && sc.ch.length === S.chapters.length; })) return cn + ' · all subjects';
    if (p.scope.length === 1) { const S = subjOf(p.classId, p.scope[0].subj) || {name: p.scope[0].subj, chapters: []};
      return cn + ' · ' + S.name + (p.scope[0].ch.length === S.chapters.length ? '' : ' · ' + p.scope[0].ch.length + ' chapter' + (p.scope[0].ch.length > 1 ? 's' : '')); }
    return cn + ' · ' + p.scope.length + ' subjects';
  }
  function taskText(p, k) {
    if (k.cat === 'rev') return {subj: 'Revision', ch: 'Whole plan', work: 'Revise everything in this plan and re-try what you got wrong'};
    const S = subjOf(p.classId, k.s) || {name: k.s, chapters: []};
    const ch = shortCh((S.chapters[k.ch] || {}).t);
    const c = CAT[k.cat];
    const range = k.n > 1 ? ` ${k.a}–${k.b}` : (k.cat === 'read' ? ` ${k.a}` : ` ${k.a}`);
    return {subj: S.name, emoji: S.emoji, chNo: ch.no, ch: ch.name,
      work: (k.cat === 'read' ? (k.n > 1 ? `Read lesson parts${range}` : `Read lesson part${range}`) : `${c.en}${range}`) + ` (${k.n})`};
  }

  // ---------- going to the work ----------
  const TAB_RX = {
    read: /lesson|paragraph|textbook|text|سبق|متن/i, slo: /slo|outcome|حاصلات/i, mcq: /mcq|slo|objective|کثیر|معروضی/i,
    sq: /short|question|exercise|slo|سوال|مشق/i, lq: /long|question|exercise|slo|سوال|مشق/i, tf: /exercise|question|practice|مشق/i,
    blank: /exercise|question|practice|مشق/i, match: /exercise|question|practice|مشق/i, num: /numerical|exercise|problem|solved|مشق/i, ex: /exercise|question|practice|مشق/i
  };
  // second-level tabs inside an exercise / SLO tab
  const SUB_RX = {mcq: /mcq|multiple|کثیر/i, sq: /short|comprehension|مختصر/i, lq: /long|detail|تفصیلی/i, num: /numerical|problem|عددی/i,
    tf: /true|false|درست/i, blank: /blank|fill|خالی/i, match: /match|ملاپ/i, slo: /slo|outcome/i};
  const tabButtons = area => $$('button', area.closest('.math-unified-view') || area)
    .filter(b => b.offsetParent !== null && !b.closest('.math-ch-list, .math-acc-header, .sb-fs-btn, .spx-task') && b.textContent.trim().length < 60);
  // "Go" on lesson parts: the lessons themselves, one part at a time, in a sheet over the plan (js/sb_study_sheet.js): "Read & next" counts a part as read
  // (done 1 / 4) and shows the next; the last one offers "I've finished — test me". Where the book has no such parts the student is taken to the chapter page.
  function studySheet(p, k) {
    const SS = window.SBStudySheet; if (!SS || !SS.partsFor) return false;
    if (window.SBAccess && !window.SBAccess.canRead(p.classId, k.s, k.ch)) { window.SBAccess.paywall('chapter', {cls: p.classId, subject: k.s}); return true; }     // Chapter 1 is free, the rest needs a plan
    let parts = null;
    const S = subjOf(p.classId, k.s), counted = S && S.chapters[k.ch] && S.chapters[k.ch].c ? S.chapters[k.ch].c.read : 0;
    try { parts = SS.partsFor(p.classId, k.s, k.ch, k.a, k.b, counted); } catch (e) { parts = null; }
    if (!parts || parts.length !== k.n) return false;
    const t = taskText(p, k);
    return SS.open({
      title: t.subj + (t.chNo ? ' · ' + t.chNo : '') + (t.ch ? ' ' + t.ch : ''), sub: t.work, parts,
      start: k.done >= k.n ? 0 : Math.min(k.done, k.n - 1),
      onRead: n => { if (k.done < n && n < k.n) setDone(p, k, n); },
      onFinish: () => { gate(p, k).then(() => { if (k.done >= k.n) SS.close(); }); },
      onOpenBook: () => goBook(p, k)
    });
  }
  function go(p, k) {
    if (!k || k.cat === 'rev') { openPlan(p.id); return; }
    if (k.cat === 'read' && studySheet(p, k)) return;
    goBook(p, k);
  }
  function goBook(p, k) {
    try { if (typeof setActiveNav === 'function') setActiveNav('subjects'); openSubject(p.classId, k.s); } catch (e) { return; }
    setTimeout(() => {
      const list = $$('.math-ch-list [onclick*="Chapter("], .math-ch-list button, .drawing-page-list button').filter(e => e.offsetParent !== null);
      if (list[k.ch]) list[k.ch].click();
      setTimeout(() => {
        const area = document.getElementById('subjectTopicArea') || $('.math-topic-area');
        const rx = TAB_RX[k.cat];
        if (area && rx && k.cat !== 'read') {
          const t = tabButtons(area).find(b => rx.test(b.textContent));
          if (t) t.click();
          const sub = SUB_RX[k.cat];
          if (sub) setTimeout(() => { const a2 = document.getElementById('subjectTopicArea') || $('.math-topic-area'); const b2 = a2 && tabButtons(a2).find(b => b !== t && sub.test(b.textContent)); if (b2) b2.click(); }, 300);
        }
        if (area) area.scrollIntoView({block: 'start', behavior: 'smooth'});
        showStudyBar(p, k);
      }, 450);
    }, 350);
  }
  // a slim bar on the subject page: what to do now, tick it off, back to the plan
  function showStudyBar(p, k) {
    let bar = document.getElementById('spx-studybar');
    if (!bar) { bar = document.createElement('div'); bar.id = 'spx-studybar'; document.body.appendChild(bar); }
    const t = taskText(p, k);
    bar.innerHTML = `<span class="spx-sb-lab">📅 Study plan</span><span class="spx-sb-txt"><b>${esc(t.subj)}</b> · ${esc(t.chNo)} ${esc(t.ch)} — ${esc(t.work)}</span>
      <button type="button" class="spx-btn spx-sm spx-ok" data-act="check" data-no-translate title="Answer questions from the book to show you have learnt this">🧠 I've finished — test me</button><button type="button" class="spx-btn spx-sm" data-act="plan">Open plan</button><button type="button" class="spx-x" data-act="x" aria-label="Close">×</button>`;
    bar.onclick = e => {
      const a = e.target.closest('[data-act]'); if (!a) return;
      if (a.dataset.act === 'check') gate(p, k, e.clientX, e.clientY);
      else if (a.dataset.act === 'plan') { bar.remove(); openPlan(p.id); }
      else bar.remove();
    };
  }

  // reset the statistics of a plan: every task goes back to "not done"; the days, subjects and work stay as planned
  function resetPlan(p) {
    if (!p || !confirm('Reset the statistics of "' + p.name + '"? Every ticked or partly done task goes back to not done (0%). The plan itself stays.')) return false;
    p.sessions.forEach(s => s.tasks.forEach(k => { k.done = 0; delete k.learn; }));
    try { const n = loadNotified(); Object.keys(n).forEach(key => { if (key.indexOf(p.id) >= 0) delete n[key]; }); localStorage.setItem(LS_NOTIFIED, JSON.stringify(n)); } catch (e) { /* fine */ }
    persist(p);
    return true;
  }

  // ---------- progress + coins ----------
  function setDone(p, k, n, x, y) {
    const before = k.done;
    k.done = Math.max(0, Math.min(k.n, n));
    persist(p);
    if (k.done >= k.n && before < k.n && window.SBRewards) {
      const s = p.sessions.find(ss => ss.tasks.includes(k));
      if (s) SBRewards.step(('plan|' + p.id + '|' + s.id).slice(0, 190), p.name + ' · ' + fmtDate(s.date), s.tasks.length, s.tasks.indexOf(k), x, y);
    }
    if (onPage()) render();
  }

  // ---------- learn it, then prove it (js/sb_mastery.js) ----------
  // A task is not marked done on the student's word: ticking it, or "I've finished — test me" on the study bar, opens a check of questions from the
  // book about that very part. What is missed comes back, and only that, until every answer is right. Passing marks the task done and keeps the
  // record on the task (k.learn: when, rounds, questions, mistakes put right). Where the books hold no question to ask the student marks the task
  // themselves and the record says so ({mode: 'self'}). Revision days need no check.
  function markLearnt(p, k, rec, x, y) {
    k.learn = rec;
    const bar = document.getElementById('spx-studybar'); if (bar) bar.remove();
    setDone(p, k, k.n, x, y);
  }
  function gate(p, k, x, y) {
    if (!k) return Promise.resolve(null);
    if (k.cat === 'rev') { setDone(p, k, k.n, x, y); return Promise.resolve(null); }
    if (!window.SBMastery || !window.SBMastery.checkTask) { markLearnt(p, k, {at: Date.now(), mode: 'self'}, x, y); return Promise.resolve(null); }
    const t = taskText(p, k), S = subjOf(p.classId, k.s) || {chapters: []}, chap = S.chapters[k.ch] || {};
    return window.SBMastery.checkTask({
      classNum: parseInt(String(p.classId).replace(/\D/g, ''), 10) || 0, task: k, counts: chap.c || {},
      title: t.subj + (t.chNo ? ' · ' + t.chNo : ''), sub: (t.ch ? t.ch + ' — ' : '') + t.work,
      planLabel: onPage() ? '' : 'Open my plan',
      onPass: rec => markLearnt(p, k, rec, x, y),
      onSelf: () => markLearnt(p, k, {at: Date.now(), mode: 'self'}, x, y)
    }).then(r => { if (r && r.goPlan) openPlan(p.id); return r; });
  }
  function learntBadge(k) {
    const L = k.done >= k.n ? k.learn : null; if (!L) return '';
    if (L.mode === 'check') return `<span class="spx-learnt" title="Passed the check: ${L.asked} question${L.asked === 1 ? '' : 's'}, ${L.rounds} round${L.rounds === 1 ? '' : 's'}, ${L.fixed} mistake${L.fixed === 1 ? '' : 's'} put right">🧠 learnt${L.rounds > 1 ? ' · ' + L.rounds + ' rounds' : ''}</span>`;
    if (L.mode === 'study') return `<span class="spx-learnt spx-study" title="Done in Start Study${L.asked ? ': ' + L.right + ' of ' + L.asked + ' questions right' : ''}">📖 studied${L.asked ? ' · ' + L.right + '/' + L.asked : ''}</span>`;
    return '<span class="spx-learnt spx-self" title="Marked as learnt by you, without a check">✋ marked by you</span>';
  }
  // what the student has proved, task by task
  function recordHtml(p) {
    const rows = [];
    p.sessions.forEach(s => s.tasks.forEach(k => { if (k.cat !== 'rev' && k.learn && k.done >= k.n) rows.push(k); }));
    if (!rows.length) return '';
    rows.sort((a, b) => (b.learn.at || 0) - (a.learn.at || 0));
    return `<details class="spx-record"><summary>🧠 Learning record (${rows.length})</summary>${rows.map(k => {
      const L = k.learn, t = taskText(p, k);
      return `<div class="spx-rec"><div><b>${esc(t.subj)}</b> · ${esc(t.chNo)} ${esc(t.ch)}<br><span class="spx-muted">${esc(t.work)}</span></div><div class="spx-rec-r">${L.mode === 'check'
        ? `<span class="spx-learnt">🧠 checked</span><span>${L.asked} question${L.asked === 1 ? '' : 's'} · ${L.rounds} round${L.rounds === 1 ? '' : 's'} · ${L.fixed} mistake${L.fixed === 1 ? '' : 's'} put right</span>`
        : L.mode === 'study' ? `<span class="spx-learnt spx-study">📖 studied</span><span>${L.asked ? L.right + ' of ' + L.asked + ' questions right' : 'read in Start Study'}</span>` : '<span class="spx-learnt spx-self">✋ marked by you</span>'}<span class="spx-muted">${esc(L.at ? new Date(L.at).toLocaleDateString(undefined, {day: 'numeric', month: 'short'}) : '')}</span></div></div>`;
    }).join('')}</details>`;
  }

  // ---------- reminders ----------
  function loadNotified() { try { return JSON.parse(localStorage.getItem(LS_NOTIFIED) || '{}'); } catch (e) { return {}; } }
  function markNotified(key) { const n = loadNotified(); n[key] = Date.now(); Object.keys(n).forEach(k => { if (Date.now() - n[k] > 7 * 864e5) delete n[k]; }); try { localStorage.setItem(LS_NOTIFIED, JSON.stringify(n)); } catch (e) { /* fine */ } }
  const remindersOn = () => { try { return localStorage.getItem('sb_study_reminders') !== 'off'; } catch (e) { return true; } };
  // The words of a reminder, one place for the browser (tick below: banner and notification) and for the Android app's own reminders
  // (reminders() below, read by the app and scheduled as phone notifications). soon = five minutes before the session starts.
  function reminderText(p, s, soon) {
    const lines = s.tasks.filter(k => k.done < k.n).slice(0, 3).map(k => { const t = taskText(p, k); return t.subj + ': ' + t.work; });
    const pend = pendingFromEarlier(p).length;
    return {
      title: (soon ? 'Study time in 5 minutes' : 'Study time now') + ' · ' + hm(s.from) + '–' + hm(s.to),
      body: (lines.join('\n') || 'Open your plan') + (pend ? `\n+ ${pend} unfinished task${pend > 1 ? 's' : ''} from earlier` : '')
    };
  }
  // Every reminder the plans will want in the next `days` days (default 7), earliest first: [{key, at (ms), title, body, planId, sessionId}].
  // A session whose tasks are all done has none; one that already started or passed has none.
  function reminders(days) {
    const out = [], now = Date.now(), end = now + (days || 7) * 864e5;
    plans.forEach(p => p.sessions.forEach(s => {
      if (s.tasks.length && s.tasks.every(k => k.done >= k.n)) return;
      const start = parseYmd(s.date); start.setHours(0, mins(s.from), 0, 0);
      [[true, start.getTime() - 5 * 60000], [false, start.getTime()]].forEach(([soon, at]) => {
        if (at <= now || at > end) return;
        const t = reminderText(p, s, soon);
        out.push({key: p.id + '|' + s.id + (soon ? '|soon' : ''), at, title: t.title, body: t.body, planId: p.id, sessionId: s.id});
      });
    }));
    return out.sort((a, b) => a.at - b.at);
  }
  function tick() {
    if (window.SB_BACKGROUND_READ || !remindersOn()) return;      // the app reads the plans in a page nobody looks at (see reminders()): that page shows and marks nothing
    const done = loadNotified();
    plans.forEach(p => {
      const s = currentSession(p) || (() => { const n = nextSession(p); return n && n.date === today() && mins(n.from) - nowMin() <= 5 ? n : null; })();
      if (!s) return;
      const soon = mins(s.from) > nowMin();
      const key = p.id + '|' + s.id + (soon ? '|soon' : '');
      if (done[key]) return;
      markNotified(key);
      const first = s.tasks.find(k => k.done < k.n) || s.tasks[0];
      const {title, body} = reminderText(p, s, soon);
      if ('Notification' in window && Notification.permission === 'granted') {
        try {
          const n = new Notification(title, {body, tag: key, requireInteraction: !soon});
          n.onclick = () => { window.focus(); n.close(); go(p, first); };
        } catch (e) { /* some browsers only allow notifications from a service worker */ }
      }
      banner(p, s, first, title, body);
    });
  }
  function banner(p, s, first, title, body) {
    const old = document.getElementById('spx-banner'); if (old) old.remove();
    const b = document.createElement('div'); b.id = 'spx-banner'; b.setAttribute('role', 'alert');
    b.innerHTML = `<div class="spx-bn-ic">⏰</div><div class="spx-bn-tx"><b>${esc(title)}</b><span>${esc(body).replace(/\n/g, '<br>')}</span></div>
      <div class="spx-bn-act"><button type="button" class="spx-btn spx-pri" data-act="go">▶ Start now</button><button type="button" class="spx-btn" data-act="plan">See plan</button></div><button type="button" class="spx-x" data-act="x" aria-label="Close">×</button>`;
    b.onclick = e => {
      const a = e.target.closest('[data-act]'); if (!a) return;
      b.remove();
      if (a.dataset.act === 'go') go(p, first); else if (a.dataset.act === 'plan') openPlan(p.id);
    };
    document.body.appendChild(b);
    try { navigator.vibrate && navigator.vibrate([120, 60, 120]); } catch (e) { /* fine */ }
  }
  function toast(text) {
    const t = document.createElement('div'); t.className = 'spx-toast'; t.textContent = text; document.body.appendChild(t);
    setTimeout(() => t.remove(), 6000);
  }
  async function askPermission() {
    if (!('Notification' in window)) { toast('This browser cannot show notifications. Reminders will still appear inside SpaceBook while it is open.'); return; }
    let r = 'denied';
    try { r = await Notification.requestPermission(); } catch (e) { /* old browsers */ }
    if (r !== 'granted') toast('Notifications are blocked for this site, so reminders will appear inside SpaceBook while it is open. To get them outside too, allow notifications from the icon next to the web address.');
    if (onPage()) render();
  }

  // ---------- printing ----------
  function printPlan(p) {
    const st = planStats(p);
    const byDate = {};
    p.sessions.forEach(s => { (byDate[s.date] = byDate[s.date] || []).push(s); });
    const rows = Object.keys(byDate).sort().map(d => byDate[d].map((s, i) => s.tasks.map((k, j) => {
      const t = taskText(p, k);
      return `<tr>${i === 0 && j === 0 ? `<td rowspan="${byDate[d].reduce((a, x) => a + x.tasks.length, 0)}" class="d">${esc(fmtDate(d))}</td>` : ''}${j === 0 ? `<td rowspan="${s.tasks.length}" class="t">${hm(s.from)}–${hm(s.to)}</td>` : ''}
        <td>${esc(t.subj)}</td><td>${esc(t.chNo)} ${esc(t.ch)}</td><td>${esc(t.work)}</td><td class="c">${k.done >= k.n ? '✔' : '☐'}</td></tr>`;
    }).join('')).join('')).join('');
    const totals = Object.entries(st.byCat).map(([c, v]) => `${CAT[c].en}: ${v.n}`).join(' · ');
    const html = `<!doctype html><html><head><meta charset="utf-8"><title>${esc(p.name)}</title><style>
      body{font:12px/1.45 "Segoe UI",Arial,sans-serif;color:#0f172a;margin:18px}h1{font-size:20px;margin:0 0 4px}p{margin:2px 0;color:#475569}
      table{border-collapse:collapse;width:100%;margin-top:12px}th,td{border:1px solid #cbd5e1;padding:4px 6px;vertical-align:top;text-align:left}
      th{background:#e0f2fe}td.d{font-weight:700;white-space:nowrap;background:#f8fafc}td.t{white-space:nowrap}td.c{text-align:center;width:28px;font-size:14px}
      tr{page-break-inside:avoid}@page{margin:12mm}</style></head><body>
      <h1>📅 ${esc(p.name)}</h1><p>${esc(scopeLabel(p))} · ${esc(fmtDate(p.start))} – ${esc(fmtDate(p.end))} · ${p.slots.map(s => hm(s.from) + '–' + hm(s.to)).join(', ')}</p>
      <p>${esc(totals)} · about ${dur(Math.round(st.all))} of study · ${st.pct}% done</p>
      <table><thead><tr><th>Date</th><th>Time</th><th>Subject</th><th>Chapter</th><th>Work</th><th>✓</th></tr></thead><tbody>${rows}</tbody></table></body></html>`;
    const f = document.createElement('iframe');
    f.style.cssText = 'position:fixed;right:0;bottom:0;width:0;height:0;border:0';
    document.body.appendChild(f);
    f.contentDocument.open(); f.contentDocument.write(html); f.contentDocument.close();
    setTimeout(() => { f.contentWindow.focus(); f.contentWindow.print(); setTimeout(() => f.remove(), 1500); }, 250);
  }

  // ---------- page ----------
  let view = {mode: 'list', planId: null};
  const onPage = () => { try { return state.page === 'study-plan'; } catch (e) { return false; } };
  function shell(title, sub) {
    try {
      state.page = 'study-plan'; state.activeView = 'study-plan';
      setActiveNav('study-plan');
      setDashHeader('📅 Study Plan', sub || 'Plan your study, get reminded on time, and keep track of what you have learnt');
      setBreadcrumb([{label: 'Home', onclick: () => { setActiveNav('home'); renderHome(); }}, {label: 'Study Plan', active: view.mode === 'list', onclick: () => { view = {mode: 'list'}; render(); }}]
        .concat(view.mode === 'list' ? [] : [{label: title, active: true}]));
    } catch (e) { /* app helpers missing */ }
    addCss();
    document.documentElement.classList.toggle('spx-heroview', view.mode === 'new');   // renderList adds it too
    return document.getElementById('dashboard-body');
  }
  function render() {
    if (view.mode === 'new') return renderWizard();
    if (view.mode === 'plan') { const p = plans.find(x => x.id === view.planId); if (p) return renderPlan(p); view = {mode: 'list'}; }
    renderList();
  }
  function openPlan(id) { view = {mode: 'plan', planId: id}; render(); window.scrollTo(0, 0); }

  function taskRow(p, s, k, showDate) {
    const t = taskText(p, k);
    const full = k.done >= k.n;
    const partial = k.n > 1 && k.cat !== 'rev';
    return `<div class="spx-task${full ? ' spx-done' : ''}" data-plan="${p.id}" data-sess="${s.id}" data-task="${k.id}">
      <label class="spx-chk"><input type="checkbox" ${full ? 'checked' : ''} data-act="tick" aria-label="Mark done"><span></span></label>
      <div class="spx-tk-main">
        <div class="spx-tk-top">${showDate ? `<span class="spx-when">${esc(fmtDate(s.date))} · ${hm(s.from)}</span>` : ''}<span class="spx-subj">${esc(t.emoji || '📘')} ${esc(t.subj)}</span>${t.chNo ? `<span class="spx-chno">${esc(t.chNo)}</span>` : ''}<span class="spx-chname">${esc(t.ch)}</span></div>
        <div class="spx-work">${k.cat === 'rev' ? '🔁' : CAT[k.cat].ic} ${esc(t.work)}${k.cat !== 'rev' ? ` <span class="spx-min">~${dur(Math.round(taskMin(k)))}</span>` : ''}${learntBadge(k)}</div>
      </div>
      ${partial ? `<label class="spx-part" title="How many done">done <input type="number" min="0" max="${k.n}" value="${k.done}" data-act="part"> / ${k.n}</label>` : ''}
      ${k.cat !== 'rev' && !full ? '<button type="button" class="spx-btn spx-sm spx-test" data-act="check" data-no-translate title="Answer questions from the book to show you have learnt this">🧠 Test me</button>' : ''}
      <button type="button" class="spx-btn spx-sm spx-go" data-act="go">${k.cat === 'rev' ? 'Open' : 'Go ▶'}</button>
    </div>`;
  }
  function bindTasks(root) {
    root.addEventListener('click', e => {
      const a = e.target.closest('[data-act]'); const row = e.target.closest('.spx-task'); if (!a || !row) return;
      const p = plans.find(x => x.id === row.dataset.plan); if (!p) return;
      const s = p.sessions.find(x => x.id === row.dataset.sess); const k = s && s.tasks.find(x => x.id === row.dataset.task); if (!k) return;
      if (a.dataset.act === 'tick') {
        if (a.checked) { a.checked = false; gate(p, k, e.clientX, e.clientY); }         // done only after the check (or the student's own word where no question exists)
        else { delete k.learn; setDone(p, k, 0, e.clientX, e.clientY); }
      }
      else if (a.dataset.act === 'check') gate(p, k, e.clientX, e.clientY);
      else if (a.dataset.act === 'go') go(p, k);
    });
    root.addEventListener('change', e => {
      const a = e.target.closest('[data-act="part"]'); const row = e.target.closest('.spx-task'); if (!a || !row) return;
      const p = plans.find(x => x.id === row.dataset.plan); const s = p && p.sessions.find(x => x.id === row.dataset.sess); const k = s && s.tasks.find(x => x.id === row.dataset.task);
      if (!k) return;
      const n = Number(a.value) || 0;
      if (n >= k.n) { a.value = k.done; gate(p, k); }                                     // all of it: the check decides; part of it is the student's own count
      else { if (k.done >= k.n) delete k.learn; setDone(p, k, n); }
    });
  }

  function renderList() {
    const root = shell('');
    if (!root) return;
    const notif = 'Notification' in window ? Notification.permission : 'unsupported';
    const active = plans.filter(p => p.end >= today()).sort((a, b) => a.start.localeCompare(b.start));
    const old = plans.filter(p => p.end < today());
    // what to study now
    let nowHtml = '';
    const nowItems = active.map(p => ({p, s: currentSession(p)})).filter(x => x.s);
    const pend = active.flatMap(p => pendingFromEarlier(p).map(x => ({p, ...x})));
    if (nowItems.length) {
      nowHtml = nowItems.map(({p, s}) => `<section class="spx-now"><div class="spx-now-h"><span class="spx-live">● Now</span><b>${esc(p.name)}</b><span>${hm(s.from)} – ${hm(s.to)}</span></div>
        <div class="spx-tasks">${s.tasks.map(k => taskRow(p, s, k)).join('')}</div></section>`).join('');
    } else {
      const nx = active.map(p => ({p, s: nextSession(p)})).filter(x => x.s).sort((a, b) => (a.s.date + a.s.from).localeCompare(b.s.date + b.s.from))[0];
      if (nx) nowHtml = `<section class="spx-now spx-next"><div class="spx-now-h"><span class="spx-live spx-off">Next</span><b>${esc(nx.p.name)}</b><span>${nx.s.date === today() ? 'Today' : esc(fmtDate(nx.s.date))} · ${hm(nx.s.from)} – ${hm(nx.s.to)}</span></div>
        <div class="spx-tasks">${nx.s.tasks.map(k => taskRow(nx.p, nx.s, k)).join('')}</div></section>`;
    }
    const pendHtml = pend.length ? `<section class="spx-pend"><div class="spx-sec-h"><h3>⚠️ From earlier — still to learn (${pend.length})</h3><span class="spx-muted">Finish these first, or re-plan to spread them over the coming days.</span></div>
      <div class="spx-tasks">${pend.slice(0, 12).map(x => taskRow(x.p, x.s, x.k, true)).join('')}</div>${pend.length > 12 ? `<p class="spx-muted">+ ${pend.length - 12} more in your plans</p>` : ''}</section>` : '';
    const card = p => {
      const st = planStats(p);
      const pe = pendingFromEarlier(p).length;
      const short = {read: 'Lessons', ex: 'Exercise', num: 'Numericals', blank: 'Blanks', sq: 'Short Qs', lq: 'Long Qs', tf: 'True/False'};
      return `<article class="spx-card spd-card" data-id="${p.id}">
        <div class="spx-card-top"><h3>${esc(p.name)}</h3><span class="spx-pct">${st.pct}%</span></div>
        ${PURPOSE[p.purpose] ? `<span class="spd-ptag spd-p-${p.purpose}">${PURPOSE[p.purpose][0]} ${PURPOSE[p.purpose][1]}</span>` : ''}
        <p class="spx-muted spd-scope">${esc(scopeLabel(p))}</p>
        <p class="spx-meta spd-meta"><span><i aria-hidden="true">🗓</i>${esc(fmtDate(p.start))} – ${esc(fmtDate(p.end))}</span><span><i aria-hidden="true">⏰</i>${p.slots.map(s => hm(s.from) + '–' + hm(s.to)).join(', ')}</span></p>
        <div class="spd-prog"><div class="spx-bar"><i style="width:${Math.max(st.pct, st.pct ? 2 : 0)}%"></i></div><b>${st.pct}% done</b></div>
        <div class="spx-chips spd-chips">${Object.entries(st.byCat).map(([c, v]) => `<span title="${esc(CAT[c].en)}"><i aria-hidden="true">${CAT[c].ic}</i><em>${esc(short[c] || CAT[c].en)}</em><b>${v.done}/${v.n}</b></span>`).join('')}${st.checked ? `<span title="Tasks learnt by passing the check"><i aria-hidden="true">🧠</i><em>Learnt</em><b>${st.checked}</b></span>` : ''}</div>
        ${pe ? `<p class="spx-warn spd-warn">⚠️ ${pe} unfinished from earlier</p>` : ''}
        <div class="spx-card-act spd-acts2"><button type="button" class="spx-btn spx-pri" data-act="open">📂 Open</button><button type="button" class="spx-btn spx-startb" data-act="study" title="One screen at a time: today's lessons and questions">▶ Start Study</button><button type="button" class="spx-btn" data-act="print">🖨 Print</button><button type="button" class="spx-btn" data-act="reset" title="Set the statistics of this plan back to 0%">↺ Reset</button><button type="button" class="spx-btn spx-del" data-act="del">🗑 Delete</button></div>
      </article>`;
    };
    // the Tests Preps plans (sb-studyplan.js, one per test such as PST or CT), made from the blue card or inside a test
    // in the app the test plans are the app's own (ui/practice/testprep/StudyPlan.kt): FeatureScreen sends them with SBStudyPlan.setAppTestPlans
    const tps = inApp() ? appTestPlans() : (window.SBStudyPlan && SBStudyPlan.testPlans) ? SBStudyPlan.testPlans() : [];
    const testCard = x => {
      const c = x.calc, p = x.plan, pct = Math.round(c.pct || 0), t = x.info;
      const chips = [['📅', 'Today', fmt0(c.todayN) + '/' + fmt0(c.todayTarget)], ['✅', 'Done', fmt0(c.done) + '/' + fmt0(c.total)], ['🔥', 'Streak', (c.streak || 0) + ' d'], ['🗓', 'Active days', String(c.activeDays || 0)]];
      return `<article class="spx-card spd-card" data-test="${esc(x.test)}">
        <div class="spx-card-top"><h3>${esc(t.emoji || '📝')} ${esc(t.title)}${t.fullName ? ' · ' + esc(t.fullName) : ''}</h3><span class="spx-pct">${pct}%</span></div>
        <span class="spd-ptag spd-p-test">${PURPOSE.test[0]} ${PURPOSE.test[1]}</span>
        <p class="spx-muted spd-scope">MCQs of ${esc(t.title)}: past papers, class wise and subject wise tests</p>
        <p class="spx-meta spd-meta"><span><i aria-hidden="true">🗓</i>${esc(fmtDate(p.start))} – ${esc(fmtDate(p.end))}</span><span><i aria-hidden="true">⏰</i>${hm(p.from)}–${hm(p.to)}</span></p>
        <div class="spd-prog"><div class="spx-bar"><i style="width:${Math.max(pct, pct ? 2 : 0)}%"></i></div><b>${pct}% done</b></div>
        <div class="spx-chips spd-chips">${chips.map(([i, l, v]) => `<span><i aria-hidden="true">${i}</i><em>${l}</em><b>${esc(v)}</b></span>`).join('')}</div>
        ${c.state === 'behind' && c.pending ? `<p class="spx-warn spd-warn">⚠️ ${fmt0(c.pending)} questions behind plan</p>` : ''}
        <div class="spx-card-act spd-acts2"><button type="button" class="spx-btn spx-pri" data-act="topen">📂 Open</button><button type="button" class="spx-btn spx-startb" data-act="tstudy">▶ Start Study</button><button type="button" class="spx-btn" data-act="tedit">✏️ Edit</button><button type="button" class="spx-btn spx-del spd-wide" data-act="tdel">🗑 Delete</button></div>
      </article>`;
    };
    document.documentElement.classList.add('spx-heroview');
    root.innerHTML = `<div class="spx spl spd">
      ${landingTop(notif)}
      ${makeCards(!plans.length)}
      ${nowHtml}${pendHtml}
      ${active.length || tps.length ? `<div class="spx-sec-h"><h3>My plans</h3></div><div class="spx-grid">${tps.map(testCard).join('')}${active.map(card).join('')}</div>` : ''}
      ${old.length ? `<details class="spx-old"><summary>Finished plans (${old.length})</summary><div class="spx-grid">${old.map(card).join('')}</div></details>` : ''}
      ${landingFoot()}
    </div>`;
    const box = root.querySelector('.spx');
    bindTasks(box);
    box.addEventListener('click', e => {
      const a = e.target.closest('[data-act]'); if (!a || a.closest('.spx-task')) return;
      const cardEl = a.closest('.spx-card'), id = cardEl ? cardEl.dataset.id : null;
      const p = plans.find(x => x.id === id);
      switch (a.dataset.act) {
        case 'new': view = {mode: 'new', purpose: a.dataset.purpose || ''}; render(); window.scrollTo(0, 0); break;
        case 'testplan': openTestPicker(); break;
        case 'topen': case 'tstudy': case 'tedit': case 'tdel': {
          const tc = a.closest('[data-test]'), test = tc && tc.dataset.test, S = window.SBStudyPlan || {};
          if (!test) break;
          if (inApp()) {   // the app's own test screens do it (FeatureScreen "testPlanAct")
            if (a.dataset.act === 'tdel' && !confirm('Delete your study plan for this test? Its progress will be lost.')) break;
            try { window.SBHost.onAction('testPlanAct', a.dataset.act.slice(1) + ':' + test); } catch (er) { /* an older app */ }
            break;
          }
          if (a.dataset.act === 'topen' && S.resume) S.resume(test);
          else if (a.dataset.act === 'tstudy' && S.launchStudy) S.launchStudy(test);
          else if (a.dataset.act === 'tedit' && S.createFor) S.createFor(test);
          else if (a.dataset.act === 'tdel' && S.dropTestPlan && confirm('Delete your study plan for this test? Its progress will be lost.')) { S.dropTestPlan(test); render(); }
          break;
        }
        case 'open': openPlan(id); break;
        case 'study': startStudy(p); break;
        case 'print': printPlan(p); break;
        case 'reset': if (resetPlan(p)) render(); break;
        case 'del': if (p && confirm('Delete the plan "' + p.name + '"? Its progress will be lost.')) { removePlan(p); render(); } break;
        case 'notify':
          if (!('Notification' in window) || Notification.permission !== 'granted') askPermission();
          else { try { localStorage.setItem('sb_study_reminders', remindersOn() ? 'off' : 'on'); } catch (er) { /* fine */ } render(); }
          break;
        case 'login': e.preventDefault(); window.SpaceBookAuth && SpaceBookAuth.open('login'); break;
      }
    });
  }

  // The days of a plan are cards, six in a row. A closed card says how far the day is (a percentage; a tick when every task is done); a click opens the
  // day under its row of cards, a second click closes it. Which days are open is kept for the plan while the page is drawn again.
  const openDays = {};
  function dayStats(ss) {
    let all = 0, done = 0, tasks = 0, full = 0;
    ss.forEach(s => s.tasks.forEach(k => {
      const w = k.cat === 'rev' ? 1 : CAT[k.cat].m * k.n, got = k.cat === 'rev' ? (k.done >= k.n ? 1 : 0) : CAT[k.cat].m * Math.min(k.done, k.n);
      all += w; done += got; tasks++; if (k.done >= k.n) full++;
    }));
    const complete = tasks > 0 && full === tasks;
    return {tasks, full, complete, pct: complete ? 100 : all ? Math.min(99, Math.round(done * 100 / all)) : 0, min: ss.reduce((a, s) => a + s.tasks.reduce((b, k) => b + taskMin(k), 0), 0)};
  }
  function renderPlan(p) {
    const root = shell(p.name);
    if (!root) return;
    const st = planStats(p);
    const byDate = {};
    p.sessions.forEach(s => { (byDate[s.date] = byDate[s.date] || []).push(s); });
    const t = today();
    const dates = Object.keys(byDate).sort();
    const open = openDays[p.id] = new Set([...(openDays[p.id] || [])].filter(d => byDate[d]));
    const dayStatus = ss => { const all = ss.flatMap(s => s.tasks); const done = all.filter(k => k.done >= k.n).length; return done === all.length ? 'ok' : done || all.some(k => k.done) ? 'part' : 'none'; };
    const dayDetail = d => {
      const ss = byDate[d], status = dayStatus(ss), past = d < t, m = dayStats(ss).min;
      const badge = d === t ? '<span class="spx-tag spx-today">Today</span>' : past ? (status === 'ok' ? '<span class="spx-tag spx-good">✅ Done</span>' : status === 'part' ? '<span class="spx-tag spx-mid">◐ Partly done</span>' : '<span class="spx-tag spx-bad">✖ Missed</span>') : '';
      return `<section class="spx-day${d === t ? ' spx-isToday' : ''}${past ? ' spx-past' : ''}" id="spx-d-${d}" data-day="${d}">
        <div class="spx-day-h"><h4>${esc(fmtDate(d))}</h4>${badge}<span class="spx-muted">${m ? '~' + dur(Math.round(m)) : ''}</span>${!past ? `<button type="button" class="spx-btn spx-sm spx-skipday" data-act="skipday" data-d="${d}" title="Take this day off; its work moves to the next study days">🚫 Skip this day</button>` : ''}<button type="button" class="spx-btn spx-sm spx-closeday" data-act="toggleday" data-d="${d}" title="Close this day">✕ Close</button></div>
        ${ss.map(s => `<div class="spx-sess"><div class="spx-sess-t">⏰ ${hm(s.from)} – ${hm(s.to)}${s.revision ? ' · Revision' : ''}</div><div class="spx-tasks">${s.tasks.map(k => taskRow(p, s, k)).join('')}</div></div>`).join('')}
      </section>`;
    };
    const dayCard = d => {
      const x = dayStats(byDate[d]), past = d < t, dt = parseYmd(d);
      const cls = x.complete ? 'ok' : past ? (x.pct ? 'part' : 'miss') : x.pct ? 'part' : 'next';
      const sub = past && !x.pct && !x.complete ? 'Missed' : x.tasks + (x.tasks === 1 ? ' task' : ' tasks') + (x.full && !x.complete ? ' · ' + x.full + ' done' : '') + (x.min ? ' · ~' + dur(Math.round(x.min)) : '');
      const label = fmtDate(d) + (d === t ? ' (today)' : '') + ': ' + (x.complete ? 'all done' : x.pct + '% done') + ', ' + x.full + ' of ' + x.tasks + ' tasks';
      return `<button type="button" class="spx-dc spx-dc-${cls}${d === t ? ' spx-dc-today' : ''}${open.has(d) ? ' spx-dc-open' : ''}" data-act="toggleday" data-d="${d}" aria-expanded="${open.has(d)}" aria-controls="spx-d-${d}" aria-label="${esc(label)}" title="${esc(label)}">
        <span class="spx-dc-d">${esc(DAYS[dt.getDay()])} <b>${dt.getDate()}</b> <small>${esc(dt.toLocaleDateString(undefined, {month: 'short'}))}</small></span>
        <span class="spx-dc-t" aria-hidden="true">${x.complete ? '✓' : ''}</span>
        <span class="spx-dc-p">${x.pct}<small>%</small></span>
        <span class="spx-dc-bar" aria-hidden="true"><i style="width:${x.pct}%"></i></span>
        <span class="spx-dc-s">${esc(d === t ? 'Today · ' + sub : sub)}</span>
      </button>`;
    };
    const days = dates.length ? dates.reduce((rows, d, i) => { if (i % 6 === 0) rows.push([]); rows[rows.length - 1].push(d); return rows; }, []).map(r =>
      `<div class="spx-dayrow">${r.map(dayCard).join('')}</div><div class="spx-daydetails" data-days="${r.join(',')}">${r.filter(d => open.has(d)).map(dayDetail).join('')}</div>`).join('') : '';
    const keepY = view.shown ? window.scrollY : null;
    const pend = pendingFromEarlier(p);
    root.innerHTML = `<div class="spx">
      <div class="spx-head"><div><button type="button" class="spx-btn spx-sm" data-act="back">← All plans</button><h2>${esc(p.name)}</h2>
        <p class="spx-muted">${esc(scopeLabel(p))} · ${esc(fmtDate(p.start))} – ${esc(fmtDate(p.end))} · ${p.slots.map(s => hm(s.from) + '–' + hm(s.to)).join(', ')} · ${esc(ruleLabel(planRule(p)))}</p></div>
        <div class="spx-head-act"><button type="button" class="spx-btn spx-pri spx-startb" data-act="study" title="One screen at a time: today's lessons and questions">▶ Start Study</button><button type="button" class="spx-btn" data-act="today">Jump to today</button><button type="button" class="spx-btn" data-act="days" title="Choose study days, skip dates or add extra days">📅 Days &amp; dates</button><button type="button" class="spx-btn" data-act="replan" title="Spread everything not done yet over the remaining days">↻ Re-plan the rest</button><button type="button" class="spx-btn" data-act="reset" title="Set the statistics of this plan back to 0%">↺ Reset statistics</button><button type="button" class="spx-btn" data-act="print">🖨 Print</button></div></div>
      <div class="spx-stats">
        <div class="spx-stat"><b>${st.pct}%</b><span>done</span><div class="spx-bar"><i style="width:${st.pct}%"></i></div></div>
        <div class="spx-stat"><b>${dur(Math.round(st.done))}</b><span>of ${dur(Math.round(st.all))} studied</span></div>
        <div class="spx-stat"><b>${p.sessions.length}</b><span>study sessions</span></div>
        <div class="spx-stat"><b class="${pend.length ? 'spx-red' : ''}">${pend.length}</b><span>unfinished from earlier</span></div>
      </div>
      <div class="spx-chips spx-chips-lg">${Object.entries(st.byCat).map(([c, v]) => `<span>${CAT[c].ic} ${esc(CAT[c].en)} <b>${v.done}/${v.n}</b></span>`).join('')}${st.tasks ? `<span title="Tasks learnt by passing the check of questions from the book">🧠 Learnt and checked <b>${st.checked}/${st.tasks}</b> tasks</span>` : ''}</div>
      <section class="spx-words" data-el="words"><div class="spx-sec-h"><h3>🔤 Words in this plan</h3><span class="spx-muted">Distinct words in the books of this plan's subjects. Tap a language to learn its words one post at a time.</span></div>
        <div class="spx-wgrid">${['en', 'ur', 'ps', 'ar'].map(L => `<button type="button" class="spx-wt spx-wt-${L}" data-act="words" data-l="${L}" disabled><span class="spx-wt-ic">${WORD_LANGS[L][1]}</span><b>…</b><span>${WORD_LANGS[L][0]} words</span></button>`).join('')}</div></section>
      ${recordHtml(p)}
      <section class="spx-dayedit" data-el="dayedit" hidden></section>
      ${pend.length ? `<section class="spx-pend"><div class="spx-sec-h"><h3>⚠️ From earlier — still to learn</h3><span class="spx-muted">These were planned for days that have passed.</span></div><div class="spx-tasks">${pend.map(x => taskRow(p, x.s, x.k, true)).join('')}</div></section>` : ''}
      <div class="spx-days">${days || '<p class="spx-muted">No sessions in this plan.</p>'}</div>
    </div>`;
    const box = root.querySelector('.spx');
    bindTasks(box);
    function toggleDay(d, scroll) {
      const card = box.querySelector('.spx-dc[data-d="' + d + '"]'); if (!card) return;
      if (open.has(d)) open.delete(d); else open.add(d);
      const host = card.closest('.spx-dayrow').nextElementSibling, inRow = host.dataset.days.split(',');
      host.innerHTML = inRow.filter(x => open.has(x)).map(dayDetail).join('');
      inRow.forEach(x => { const c = box.querySelector('.spx-dc[data-d="' + x + '"]'); c.classList.toggle('spx-dc-open', open.has(x)); c.setAttribute('aria-expanded', String(open.has(x))); });
      if (scroll !== false && open.has(d)) { const el = document.getElementById('spx-d-' + d); if (el) el.scrollIntoView({block: 'nearest', behavior: 'smooth'}); }
    }
    box.addEventListener('click', e => {
      const a = e.target.closest('[data-act]'); if (!a || a.closest('.spx-task')) return;
      if (a.dataset.act === 'back') { view = {mode: 'list'}; render(); }
      else if (a.dataset.act === 'print') printPlan(p);
      else if (a.dataset.act === 'reset') { if (resetPlan(p)) render(); }
      else if (a.dataset.act === 'replan') { if (confirm('Spread everything not done yet over the days left in this plan?')) { replan(p); render(); } }
      else if (a.dataset.act === 'today') jumpToday(true);
      else if (a.dataset.act === 'toggleday') toggleDay(a.dataset.d);
      else if (a.dataset.act === 'skipday') {
        const d = a.dataset.d;
        const busy = p.sessions.some(s => s.date === d && s.tasks.some(k => k.done > 0));
        if (!confirm(`Take ${fmtDate(d)} off?${busy ? ' Work you already ticked on that day stays done.' : ''} Its unfinished work moves to your next study days.`)) return;
        p.skip = [...new Set((p.skip || []).concat(d))].sort();
        p.extra = (p.extra || []).filter(x => x !== d);
        // keep finished work of that day; everything else is re-planned
        replan(p, d);
        render();
      }
      else if (a.dataset.act === 'days') openDayEditor();
      else if (a.dataset.act === 'study') startStudy(p);
      else if (a.dataset.act === 'words' && window.SBWordBank) {
        window.SBWordBank.openPosts({classId: p.classId, subjects: p.scope.map(x => x.subj), lang: a.dataset.l, title: 'Words of ' + p.name, sub: scopeLabel(p), counts: wordCounts, when: scopeLabel(p)});
      }
    });
    // the word counts come from small files (content/words, js/sb_word_bank.js): filled in when they arrive
    let wordCounts = null;
    need('SBWordBank', 'js/sb_word_bank.js').then(W => W ? W.counts(p.classId, p.scope.map(x => x.subj)) : Promise.reject(new Error('no words'))).then(c => {
      wordCounts = c;
      ['en', 'ur', 'ps', 'ar'].forEach(L => { const b = box.querySelector('.spx-wt[data-l="' + L + '"]'); if (b) { b.querySelector('b').textContent = Number(c[L] || 0).toLocaleString('en-US'); b.disabled = !c[L]; } });
    }).catch(() => { const w = box.querySelector('[data-el="words"] .spx-wgrid'); if (w) w.innerHTML = '<p class="spx-muted">The word counts could not be loaded. Check the connection.</p>'; });
    function openDayEditor() {
      const ed = box.querySelector('[data-el="dayedit"]');
      if (!ed.hidden) { ed.hidden = true; return; }
      const from = t > p.start ? t : p.start;
      const rule = Object.assign(planRule(p), {altFrom: p.start});
      let end = p.end;
      const draw = () => {
        ed.innerHTML = `<div class="spx-sec-h"><h3>📅 Days &amp; dates</h3><span class="spx-muted">Changes apply from today; finished work stays where it is.</span></div>
          <div class="spx-row"><label>Last day of the plan <input type="date" data-rule-end value="${end}" min="${from}"></label></div>
          ${daysEditorHtml(rule, p.start, end, from)}
          <div class="spx-row spx-mt"><button type="button" class="spx-btn spx-pri" data-dsave>Save &amp; re-plan</button><button type="button" class="spx-btn" data-dcancel>Cancel</button>
          <span class="spx-muted">${studyDates(from, end, rule, p.start).length} study days left</span></div>`;
      };
      draw();
      ed.hidden = false;
      ed.scrollIntoView({block: 'start', behavior: 'smooth'});
      ed.onclick = e => {
        if (e.target.closest('[data-dcancel]')) { ed.hidden = true; return; }
        if (e.target.closest('[data-dsave]')) {
          if (!studyDates(from, end, rule, p.start).length) { alert('Choose at least one study day from today onwards.'); return; }
          p.weekdays = rule.weekdays.slice().sort(); p.skip = rule.skip; p.extra = rule.extra; p.alt = rule.alt; p.end = end;
          replan(p); render(); return;
        }
        const b = e.target.closest('button[data-rule]');
        if (b && applyRuleEvent(b, rule, ed, p.start, end)) draw();
      };
      ed.onchange = e => {
        if (e.target.hasAttribute('data-rule-end')) { if (e.target.value && e.target.value >= from) { end = e.target.value; draw(); } return; }
        if (e.target.matches('input[type="checkbox"][data-rule]') && applyRuleEvent(e.target, rule, ed, p.start, end)) draw();
      };
    }
    // the first time the plan is shown the page goes to today's card; when it is drawn again (a task was ticked) it stays where it was
    if (keepY != null) window.scrollTo(0, keepY); else setTimeout(jumpToday, 50);
    view.shown = true;
    function jumpToday(openIt) {
      const d = byDate[t] ? t : dates.find(x => x >= t); if (!d) return;
      const card = box.querySelector('.spx-dc[data-d="' + d + '"]'); if (!card) return;
      if (openIt && !open.has(d)) toggleDay(d, false);
      const el = openIt ? document.getElementById('spx-d-' + d) : card; if (el) el.scrollIntoView({block: 'start', behavior: 'smooth'});
    }
  }

  // The two scripts of Start Study and the word posts are in lazy.html; a page whose lazy.html is older than them loads them here once
  const LOADING = {};
  function need(glob, src) {
    if (window[glob]) return Promise.resolve(window[glob]);
    if (!LOADING[src]) LOADING[src] = new Promise(res => {
      const s = document.createElement('script'); s.src = src + '?v=sb1122b'; s.async = true;
      s.onload = () => res(window[glob] || null); s.onerror = () => { delete LOADING[src]; res(null); };
      document.head.appendChild(s);
    });
    return LOADING[src];
  }

  // ---------- Start Study (js/sb_study_run.js) ----------
  function makeSubjectCode(name, existingCodes) {
    const norm = String(name || '').toLowerCase().trim();
    const known = {
      'english': 'E', 'biology': 'B', 'chemistry': 'C', 'physics': 'Ph',
      'mathematics': 'M', 'maths': 'M', 'pakistan studies': 'Pa', 'pak studies': 'Pa',
      'mutalia': 'Pa', 'islamiat': 'I', 'islamiyat': 'I', 'islamic education': 'I',
      'computer science': 'Cs', 'computer': 'Cs', 'general science': 'Gs', 'science': 'Sc',
      'urdu': 'U', 'pashto': 'Ps', 'arabic': 'Ar', 'history': 'H', 'geography': 'G'
    };
    for (const k in known) {
      if (norm.indexOf(k) >= 0) {
        const c = known[k];
        if (!existingCodes || !existingCodes.has(c)) return c;
      }
    }
    let code = (name || 'S').trim().slice(0, 1).toUpperCase();
    if (existingCodes && existingCodes.has(code)) {
      const s2 = (name || 'S').trim().slice(0, 2);
      code = s2.charAt(0).toUpperCase() + s2.charAt(1).toLowerCase();
    }
    return code;
  }

  // The plan's own work, one screen at a time: today's sessions first, then what is left from earlier days, then the days to come.
  function startStudy(p) {
    if (!p) return;
    if (!window.SBStudyRun) { need('SBStudyRun', 'js/sb_study_run.js').then(r => { if (r) startStudy(p); else toast('Start Study could not be loaded. Check the connection and try again.'); }); return; }
    const t = today();
    const byTime = (a, b) => (a.date + a.from).localeCompare(b.date + b.from);
    const todaySessions = p.sessions.filter(s => s.date === t).sort(byTime);
    const earlierPending = pendingFromEarlier(p);

    // Group today's target by subject for the Today Target Bar
    const subjectMap = new Map();
    const usedCodes = new Set();
    const subjColors = ['#2563eb', '#16a34a', '#ea580c', '#7c3aed', '#0891b2', '#db2777', '#d97706'];

    todaySessions.forEach(s => {
      s.tasks.forEach(k => {
        if (!k || k.cat === 'rev') return;
        const sid = k.s;
        if (!subjectMap.has(sid)) {
          const S = subjOf(p.classId, sid);
          const sName = S ? S.name : sid;
          const code = makeSubjectCode(sName, usedCodes);
          usedCodes.add(code);
          const col = subjColors[subjectMap.size % subjColors.length];
          subjectMap.set(sid, {
            id: sid,
            name: sName,
            code: code,
            color: col,
            emoji: S ? S.emoji : '📖',
            totalItems: 0,
            doneItems: 0,
            mins: 0,
            cats: {}
          });
        }
        const sInfo = subjectMap.get(sid);
        const n = k.n || 1;
        const d = Math.min(n, k.done || 0);
        sInfo.totalItems += n;
        sInfo.doneItems += d;
        sInfo.mins += (k.mins || (n * 2));
        const catKey = k.cat || 'other';
        if (!sInfo.cats[catKey]) {
          sInfo.cats[catKey] = { label: (CAT[catKey] || {}).en || catKey, total: 0, done: 0 };
        }
        sInfo.cats[catKey].total += n;
        sInfo.cats[catKey].done += d;
      });
    });

    // Overall plan progress for each subject in this plan
    subjectMap.forEach(sInfo => {
      let planTotal = 0, planDone = 0;
      p.sessions.forEach(s => {
        s.tasks.forEach(k => {
          if (k.s === sInfo.id && k.cat !== 'rev') {
            const n = k.n || 1;
            planTotal += n;
            planDone += Math.min(n, k.done || 0);
          }
        });
      });
      sInfo.overallPct = planTotal > 0 ? Math.min(100, Math.round((planDone / planTotal) * 100)) : 0;
      sInfo.pct = sInfo.totalItems > 0 ? Math.min(100, Math.round((sInfo.doneItems / sInfo.totalItems) * 100)) : 0;
    });

    const subjectList = Array.from(subjectMap.values());

    // Build today's active queue: ONLY today's target tasks
    const seen = new Set(), queue = [];
    const add = (s, k, label, review) => {
      if (!k || k.cat === 'rev' || seen.has(k.id) || (!review && k.done >= k.n)) return;
      seen.add(k.id);
      const S = subjOf(p.classId, k.s), chap = S && S.chapters[k.ch];
      queue.push({k: review ? Object.assign({}, k, {done: 0}) : k, orig: k, s, label, text: taskText(p, k), counts: chap ? chap.c : {}});
    };

    todaySessions.forEach(s => s.tasks.forEach(k => add(s, k, 'Today')));

    // Only if today has no tasks or everything today is already done:
    if (!queue.length) {
      earlierPending.forEach(x => add(x.s, x.k, 'From earlier'));
      if (!queue.length) {
        p.sessions.slice().sort(byTime).forEach(s => s.tasks.forEach(k => add(s, k, 'Revise · ' + fmtDate(s.date), true)));
      }
    }

    const C = classOf(p.classId);
    window.SBStudyRun.open({
      plan: p,
      queue,
      subjects: subjectList,
      todayDate: t,
      earlierTasks: earlierPending,
      classNum: parseInt(String(p.classId).replace(/\D/g, ''), 10) || 0,
      className: C ? C.name : p.classId,
      subjName: id => { const S = subjOf(p.classId, id); return S ? S.name : id; },
      chapterName: (id, ch) => { const S = subjOf(p.classId, id); return shortCh(S && S.chapters[ch] ? S.chapters[ch].t : ''); },
      onProgress: (k, n, rec) => {
        const real = (queue.find(x => x.k === k) || {}).orig || k;
        if (rec && !(real.learn && real.done >= real.n)) real.learn = rec;
        if (n > real.done) setDone(p, real, n);
      },
      onOpenBook: k => goBook(p, (queue.find(x => x.k === k) || {}).orig || k),
      onClose: () => { if (onPage()) render(); }
    });
  }

  // ---------- the landing page of Study Plan (owner's design, 2026-11-22): banner, action row, empty-state card, feature strip ----------
  const LAND = {
    cap: `<svg viewBox="0 0 170 140" aria-hidden="true"><defs>
      <linearGradient id="lcB" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2b3f8f"/><stop offset="1" stop-color="#101a4a"/></linearGradient>
      <linearGradient id="lcT" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4766d6"/><stop offset=".55" stop-color="#22358f"/><stop offset="1" stop-color="#121c55"/></linearGradient>
      <linearGradient id="lcP" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fffdf6"/><stop offset="1" stop-color="#e9d6aa"/></linearGradient>
      <linearGradient id="lcG" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fde68a"/><stop offset="1" stop-color="#f59e0b"/></linearGradient></defs>
      <ellipse cx="88" cy="128" rx="70" ry="8" fill="#1e3a8a" opacity=".13"/>
      <g transform="rotate(-16 100 104)"><rect x="40" y="94" width="120" height="22" rx="11" fill="url(#lcP)" stroke="#cfb57d" stroke-width="1.5"/>
        <ellipse cx="160" cy="105" rx="6" ry="11" fill="#f6ead0" stroke="#cfb57d" stroke-width="1.5"/><ellipse cx="160" cy="105" rx="2.5" ry="6" fill="#d9c18f"/>
        <rect x="96" y="93" width="10" height="24" fill="#dc2626"/><path d="M101 117l-7 17 7-5 7 5z" fill="#b91c1c"/></g>
      <path d="M46 62v24c0 11 18 20 40 20s40-9 40-20V62z" fill="url(#lcB)"/>
      <path d="M46 70c10 8 26 12 40 12s30-4 40-12" stroke="#3b54b8" stroke-width="2" fill="none" opacity=".6"/>
      <path d="M86 20l72 28-72 28-72-28z" fill="url(#lcT)"/><path d="M86 20l72 28-72 28-72-28z" fill="none" stroke="#8ba4ff" stroke-width="1.4" opacity=".55"/>
      <path d="M40 40l46-17" stroke="#fff" stroke-width="3" stroke-linecap="round" opacity=".25"/>
      <circle cx="86" cy="48" r="4.5" fill="url(#lcG)"/><path d="M86 48l52 14v30" stroke="url(#lcG)" stroke-width="3.2" fill="none" stroke-linecap="round"/>
      <path d="M132 90h12l3 20h-18z" fill="url(#lcG)"/><path d="M134 110v6M138 110v8M142 110v6" stroke="#d97706" stroke-width="1.6"/></svg>`,
    books: `<svg viewBox="0 0 200 150" aria-hidden="true"><defs>
      <linearGradient id="lbC" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#60a5fa"/><stop offset="1" stop-color="#2563eb"/></linearGradient></defs>
      <ellipse cx="100" cy="140" rx="90" ry="7" fill="#1e3a8a" opacity=".12"/>
      <rect x="18" y="112" width="118" height="24" rx="5" fill="#2563eb"/><rect x="24" y="116" width="106" height="16" rx="3" fill="#fff" opacity=".9"/><rect x="18" y="112" width="12" height="24" rx="4" fill="#1d4ed8"/>
      <rect x="28" y="88" width="104" height="24" rx="5" fill="#f97316"/><rect x="34" y="92" width="92" height="16" rx="3" fill="#fff7ed"/><rect x="28" y="88" width="12" height="24" rx="4" fill="#ea580c"/>
      <rect x="22" y="64" width="110" height="24" rx="5" fill="#16a34a"/><rect x="28" y="68" width="98" height="16" rx="3" fill="#f0fdf4"/><rect x="22" y="64" width="12" height="24" rx="4" fill="#15803d"/>
      <path d="M150 70h40l-5 66h-30z" fill="url(#lbC)"/><ellipse cx="170" cy="70" rx="20" ry="5" fill="#93c5fd"/>
      <rect x="156" y="22" width="7" height="50" rx="2" fill="#facc15" transform="rotate(-10 160 50)"/><path d="M153 24l7-14 4 15z" fill="#fde68a" transform="rotate(-10 160 50)"/>
      <rect x="168" y="30" width="7" height="44" rx="2" fill="#f43f5e" transform="rotate(8 172 50)"/><rect x="178" y="38" width="6" height="36" rx="2" fill="#22c55e" transform="rotate(16 181 56)"/></svg>`,
    scene: `<svg viewBox="0 0 480 340" aria-hidden="true"><defs>
      <linearGradient id="lsCal" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3b82f6"/><stop offset="1" stop-color="#1d4ed8"/></linearGradient>
      <linearGradient id="lsPage" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#e8f0ff"/></linearGradient>
      <linearGradient id="lsChk" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4ade80"/><stop offset="1" stop-color="#15803d"/></linearGradient>
      <linearGradient id="lsClk" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#60a5fa"/><stop offset="1" stop-color="#1e40af"/></linearGradient>
      <radialGradient id="lsGlow" cx=".5" cy=".55" r=".55"><stop offset="0" stop-color="#dbeafe"/><stop offset="1" stop-color="#dbeafe" stop-opacity="0"/></radialGradient></defs>
      <ellipse cx="240" cy="190" rx="230" ry="150" fill="url(#lsGlow)"/>
      <path d="M40 60c30-30 70-36 104-28" stroke="#93c5fd" stroke-width="2.5" stroke-dasharray="5 7" fill="none"/>
      <g transform="translate(140 22) rotate(12)"><path d="M0 14L46 0 30 34z" fill="#fff" stroke="#60a5fa" stroke-width="2"/><path d="M0 14l30 20 4-16z" fill="#dbeafe" stroke="#60a5fa" stroke-width="2"/></g>
      <g fill="#facc15"><path d="M390 46l4 10 10 4-10 4-4 10-4-10-10-4 10-4z"/><path d="M430 110l3 7 7 3-7 3-3 7-3-7-7-3 7-3z"/><path d="M70 130l3 7 7 3-7 3-3 7-3-7-7-3 7-3z"/></g>
      <ellipse cx="240" cy="318" rx="210" ry="12" fill="#1e3a8a" opacity=".12"/>
      <path d="M152 300L176 96h196l-10 204z" fill="#c7d7f5"/>
      <rect x="164" y="84" width="200" height="214" rx="18" fill="url(#lsPage)" stroke="#bfdbfe" stroke-width="3"/>
      <path d="M164 102a18 18 0 0 1 18-18h164a18 18 0 0 1 18 18v40H164z" fill="url(#lsCal)"/>
      <g fill="#1e3a8a"><rect x="196" y="70" width="10" height="30" rx="5"/><rect x="236" y="70" width="10" height="30" rx="5"/><rect x="276" y="70" width="10" height="30" rx="5"/><rect x="316" y="70" width="10" height="30" rx="5"/></g>
      <g fill="#bfdbfe">${[0, 1, 2, 3, 4].map(r => [0, 1, 2, 3, 4].map(c => `<rect x="${180 + c * 34}" y="${156 + r * 26}" width="26" height="18" rx="5"/>`).join('')).join('')}</g>
      <rect x="214" y="182" width="26" height="18" rx="5" fill="#60a5fa"/><rect x="282" y="208" width="26" height="18" rx="5" fill="#60a5fa"/>
      <circle cx="350" cy="276" r="34" fill="url(#lsChk)" stroke="#fff" stroke-width="6"/><path d="M334 277l11 11 22-24" stroke="#fff" stroke-width="8" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
      <g transform="translate(70 196)"><circle cx="50" cy="56" r="48" fill="url(#lsClk)"/><circle cx="50" cy="56" r="38" fill="#fff"/><circle cx="14" cy="14" r="15" fill="#1d4ed8"/><circle cx="86" cy="14" r="15" fill="#1d4ed8"/>
        <path d="M50 30v27l17 10" stroke="#1e3a8a" stroke-width="6" fill="none" stroke-linecap="round"/><circle cx="50" cy="57" r="5" fill="#f97316"/><path d="M22 100l-8 12M78 100l8 12" stroke="#1e3a8a" stroke-width="7" stroke-linecap="round"/></g>
      <g transform="translate(380 214)"><rect x="0" y="62" width="86" height="22" rx="5" fill="#2563eb"/><rect x="6" y="40" width="78" height="22" rx="5" fill="#f97316"/><rect x="2" y="18" width="82" height="22" rx="5" fill="#16a34a"/>
        <rect x="6" y="66" width="74" height="14" rx="3" fill="#fff" opacity=".85"/><rect x="12" y="44" width="66" height="14" rx="3" fill="#fff7ed"/><rect x="8" y="22" width="70" height="14" rx="3" fill="#f0fdf4"/></g>
      <g transform="translate(404 116)"><path d="M10 70h40l-6 34H16z" fill="#f97316"/><rect x="6" y="64" width="48" height="10" rx="4" fill="#ea580c"/>
        <path d="M30 66C24 40 6 34 0 20c16 0 28 12 30 30 2-22 12-38 30-44-4 20-16 36-30 60" fill="#22c55e"/><path d="M30 66c0-18 4-30 10-40" stroke="#15803d" stroke-width="3" fill="none"/></g></svg>`,
    clip: `<svg viewBox="0 0 110 110" aria-hidden="true"><defs><linearGradient id="lcl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e0ecff"/><stop offset="1" stop-color="#bfd4fb"/></linearGradient></defs>
      <path d="M20 22l-9-9M30 12l-3-10M12 34L2 32" stroke="#f97316" stroke-width="4" stroke-linecap="round"/>
      <rect x="22" y="18" width="62" height="80" rx="10" fill="url(#lcl)" stroke="#2563eb" stroke-width="4"/><rect x="38" y="10" width="30" height="16" rx="6" fill="#1d4ed8"/>
      <g stroke="#2563eb" stroke-width="4" stroke-linecap="round"><path d="M34 44l5 5 9-9M54 46h20M34 62l5 5 9-9M54 64h20M54 80h16"/></g>
      <circle cx="82" cy="86" r="17" fill="#2563eb" stroke="#fff" stroke-width="4"/><path d="M82 78v16M74 86h16" stroke="#fff" stroke-width="4.5" stroke-linecap="round"/></svg>`,
    f1: '<svg viewBox="0 0 48 48" aria-hidden="true"><circle cx="22" cy="26" r="18" fill="#fee2e2"/><circle cx="22" cy="26" r="12" fill="#fff" stroke="#ef4444" stroke-width="4"/><circle cx="22" cy="26" r="4.5" fill="#ef4444"/><path d="M24 24L42 6" stroke="#1e3a8a" stroke-width="3.5" stroke-linecap="round"/><path d="M36 6h7v7" stroke="#f59e0b" stroke-width="3.5" fill="none" stroke-linecap="round"/></svg>',
    f2: '<svg viewBox="0 0 48 48" aria-hidden="true"><rect x="5" y="9" width="38" height="34" rx="7" fill="#fff" stroke="#2563eb" stroke-width="3.5"/><path d="M5 17a8 8 0 0 1 8-8h22a8 8 0 0 1 8 8v4H5z" fill="#2563eb"/><path d="M15 5v9M33 5v9" stroke="#1e3a8a" stroke-width="3.5" stroke-linecap="round"/><g fill="#93c5fd"><rect x="12" y="26" width="7" height="6" rx="1.5"/><rect x="22" y="26" width="7" height="6" rx="1.5"/><rect x="12" y="34" width="7" height="5" rx="1.5"/></g><rect x="31" y="26" width="7" height="6" rx="1.5" fill="#22c55e"/></svg>',
    f3: '<svg viewBox="0 0 48 48" aria-hidden="true"><rect x="5" y="32" width="38" height="10" rx="3" fill="#2563eb"/><rect x="8" y="22" width="34" height="10" rx="3" fill="#f97316"/><rect x="6" y="12" width="36" height="10" rx="3" fill="#16a34a"/><g fill="#fff" opacity=".85"><rect x="10" y="35" width="30" height="4" rx="1"/><rect x="12" y="25" width="26" height="4" rx="1"/><rect x="10" y="15" width="28" height="4" rx="1"/></g></svg>',
    f4: '<svg viewBox="0 0 48 48" aria-hidden="true"><path d="M30 6c8 0 12 4 12 12-4 8-12 16-20 18l-10-10C14 18 22 10 30 6z" fill="#3b82f6"/><circle cx="30" cy="18" r="4.5" fill="#fff"/><path d="M12 26l-7 2 4-9 9-2zM22 36l-2 7 9-4 2-9z" fill="#60a5fa"/><path d="M12 36c-4 0-6 4-7 7 3-1 7-3 7-7z" fill="#f97316"/><path d="M14 38l-4 4" stroke="#facc15" stroke-width="3" stroke-linecap="round"/></svg>'
  };
  // The dark landing (owner's design, 2026-11-24): navy page, neon banner, reminders + account strip, two big "make a plan" cards
  // (Test Preps / Exam, both open the wizard with the purpose set), the plans, and a decorative footer.
  const DARK = {
    exam: `<svg viewBox="0 0 120 120" aria-hidden="true"><defs><linearGradient id="ldE" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#dcd6ff"/></linearGradient>
      <linearGradient id="ldEp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#a78bfa"/><stop offset="1" stop-color="#6d28d9"/></linearGradient></defs>
      <rect x="20" y="14" width="70" height="88" rx="10" fill="url(#ldE)" stroke="#c4b5fd" stroke-width="2"/>
      <path d="M20 24a10 10 0 0 1 10-10h50a10 10 0 0 1 10 10v16H20z" fill="#2563eb"/><text x="55" y="34" text-anchor="middle" font-family="Arial,sans-serif" font-weight="900" font-size="15" fill="#fff">EXAM</text>
      <g stroke-linecap="round"><rect x="30" y="50" width="10" height="10" rx="2" fill="#6366f1"/><path d="M32 55l3 3 5-6" stroke="#fff" stroke-width="2" fill="none"/><path d="M46 55h32" stroke="#6366f1" stroke-width="4"/>
      <rect x="30" y="66" width="10" height="10" rx="2" fill="#6366f1"/><path d="M32 71l3 3 5-6" stroke="#fff" stroke-width="2" fill="none"/><path d="M46 71h26" stroke="#6366f1" stroke-width="4"/>
      <rect x="30" y="82" width="10" height="10" rx="2" fill="#a5b4fc"/><path d="M46 87h20" stroke="#a5b4fc" stroke-width="4"/></g>
      <circle cx="90" cy="90" r="20" fill="url(#ldEp)" stroke="#fff" stroke-width="4"/><path d="M90 80v20M80 90h20" stroke="#fff" stroke-width="5" stroke-linecap="round"/></svg>`,
    clip: `<svg viewBox="0 0 120 120" aria-hidden="true"><defs><linearGradient id="ldC" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cfe0ff"/></linearGradient>
      <linearGradient id="ldCp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#60a5fa"/><stop offset="1" stop-color="#1d4ed8"/></linearGradient></defs>
      <rect x="20" y="16" width="70" height="88" rx="10" fill="url(#ldC)" stroke="#93c5fd" stroke-width="2"/><rect x="38" y="8" width="34" height="16" rx="6" fill="#2563eb"/><circle cx="55" cy="12" r="3" fill="#bfdbfe"/>
      <g stroke="#2563eb" stroke-width="4" stroke-linecap="round" fill="none"><path d="M30 42l5 5 9-9M52 44h26M30 62l5 5 9-9M52 64h26M30 82l5 5 9-9M52 84h16"/></g>
      <circle cx="90" cy="90" r="20" fill="url(#ldCp)" stroke="#fff" stroke-width="4"/><path d="M90 80v20M80 90h20" stroke="#fff" stroke-width="5" stroke-linecap="round"/></svg>`,
    plant: `<svg viewBox="0 0 90 130" aria-hidden="true"><path d="M45 92C30 60 6 58 2 34c20 2 36 18 40 44C40 46 50 20 76 8c-2 30-14 52-28 84" fill="#22c55e"/><path d="M45 92C44 62 54 38 70 20M45 92C38 70 22 54 10 42" stroke="#15803d" stroke-width="2.5" fill="none"/>
      <path d="M22 92h46l-6 34H28z" fill="#e2e8f0"/><rect x="18" y="86" width="54" height="10" rx="4" fill="#f8fafc"/></svg>`,
    plane: `<svg viewBox="0 0 170 110" aria-hidden="true"><path d="M8 100c18-4 26-22 16-30-9-7-20 4-10 12 14 11 44-2 66-22 14-13 30-24 44-30" stroke="#facc15" stroke-width="3" stroke-dasharray="7 7" fill="none" stroke-linecap="round"/>
      <g transform="translate(118 4)"><path d="M0 26L50 0 34 44z" fill="#eaf2ff"/><path d="M0 26l34 18-6-20z" fill="#b6ccf5"/><path d="M28 24L50 0" stroke="#8fb0e8" stroke-width="2"/></g></svg>`
  };
  const hand = lines => `<span>${lines.join('<br>')}</span><svg viewBox="0 0 160 18"><path d="M4 12C40 2 110 2 156 9" stroke="#facc15" stroke-width="6" fill="none" stroke-linecap="round"/></svg>`;
  function landingTop(notif) {
    const on = notif === 'granted' && remindersOn();
    return `<section class="spl-hero spd-hero"><span class="spd-streak" aria-hidden="true"></span>
        <div class="spl-cap">${LAND.cap}</div>
        <div class="spl-ht"><h2><span>My</span> Study Plans</h2><p class="spd-sub">Create personalized study plans for your tests and exams.</p><p class="spd-tag">Plan smart • Study better • Score higher</p></div>
        <div class="spl-hand" aria-hidden="true">${hand(['Plan Smart…', 'Study Better…'])}</div>
        <div class="spl-books">${LAND.books}</div></section>
      <div class="spl-acts spd-acts">
        <button type="button" class="spl-rem" data-act="notify" aria-pressed="${on}"><span class="spl-bell" aria-hidden="true">🔔</span><span>${on ? 'Reminders on' : notif === 'granted' ? 'Reminders off' : 'Turn on reminders'}</span><i class="spl-sw${on ? ' on' : ''}" aria-hidden="true"></i></button>
        <p class="spl-info"><span aria-hidden="true">i</span><span>${signedIn ? 'Your study plans are saved in your account, so you can see them on every device you log in on.'
          : 'Your study plans are saved on this device. <a href="#" data-act="login">Log in</a> to keep them in your account and access them on every device.'}</span></p>
      </div>`;
  }
  function makeCards(first) {
    const what = first ? 'Make my first plan' : 'Make a new plan';
    const one = (purpose, cls, art, line2, sub) => `<button type="button" class="spd-make ${cls}" data-act="${purpose === 'test' ? 'testplan' : 'new'}" data-purpose="${purpose}">
        <span class="spd-art">${art}</span><span class="spd-div" aria-hidden="true"></span>
        <span class="spd-mt"><b><i aria-hidden="true">+</i><span>${what}<br>${line2}</span></b><small>${sub}</small></span>
        <span class="spd-go" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M5 12h13M13 6l6 6-6 6" stroke="currentColor" stroke-width="2.6" fill="none" stroke-linecap="round" stroke-linejoin="round"/></svg></span></button>`;
    return `<div class="spd-makes">${one('test', 'spd-blue', DARK.clip, 'For Test Preps', 'Prepare for tests with a smart study plan')}${one('exam', 'spd-purple', DARK.exam, 'for Exam', 'Plan your exam preparation easily')}</div>`;
  }
  const fmt0 = n => Math.round(Number(n) || 0).toLocaleString('en-US');
  const inApp = () => !!(window.SBHost && window.SBHost.onAction);
  // "Make a plan for Test Preps": pick the test (PST, CT ...), then that test's own Create plan (sb-studyplan.js, the same as inside a test).
  // In the app the test pages are the app's own screens: the app opens the test with its Create plan window (SBHost action "testPlan").
  const PREP_REMOVED = ['lecturer', 'lecturer-arabic', 'pms-tehsildar', 'junior-clerk'];   // taken off Tests Preps (sb-tests-preps.js REMOVED, the app's REMOVED_TRACKS)
  // the app's test plans, in the shape testPlans() of sb-studyplan.js gives on the web
  let appPlansRaw = [];
  function appTestPlans() {
    const info = x => competitiveTestsAll().find(t => t.id === x.test) || {id: x.test, title: x.title || String(x.test).toUpperCase(), emoji: '📝'};
    return (appPlansRaw || []).map(x => ({test: x.test, info: info(x), plan: {start: x.start, end: x.end, from: x.from, to: x.to},
      calc: {pct: x.pct, todayN: x.todayN, todayTarget: x.todayTarget, done: x.done, total: x.total, streak: x.streak, activeDays: x.activeDays, state: x.state, pending: x.pending}}));
  }
  function setAppTestPlans(list) {
    appPlansRaw = Array.isArray(list) ? list : [];
    if (onPage() && view.mode === 'list') render();
  }
  function competitiveTestsAll() { try { return COMPETITIVE_TESTS_DATA || []; } catch (e) { return window.COMPETITIVE_TESTS_DATA || []; } }
  function competitiveTests() { let l; try { l = COMPETITIVE_TESTS_DATA || []; } catch (e) { l = window.COMPETITIVE_TESTS_DATA || []; } return l.filter(t => !PREP_REMOVED.includes(t.id)); }
  function openTestPicker() {
    const tests = competitiveTests(), S = window.SBStudyPlan || {};
    if (!tests.length) { toast('The Tests Preps list is not loaded yet. Try again in a moment.'); return; }
    const old = document.getElementById('spd-picker'); if (old) old.remove();
    const has = id => { try { return inApp() ? appTestPlans().some(x => x.test === id) : S.plan && S.plan(id); } catch (e) { return false; } };
    const m = document.createElement('div');
    m.id = 'spd-picker'; m.className = 'spd-picker'; m.setAttribute('role', 'dialog'); m.setAttribute('aria-modal', 'true'); m.setAttribute('aria-label', 'Choose a test');
    m.innerHTML = `<div class="spd-pk-box"><div class="spd-pk-h"><div><h3>Make a plan for Test Preps</h3><p>Choose the test you are preparing for.</p></div><button type="button" class="spd-pk-x" data-pk="close" aria-label="Close">✕</button></div>
      <div class="spd-pk-list">${tests.map(t => `<button type="button" class="spd-pk-t" data-pk="pick" data-id="${esc(t.id)}"><span class="spd-pk-e" aria-hidden="true">${esc(t.emoji || '📝')}</span><span class="spd-pk-n"><b>${esc(t.title)}</b><small>${esc(t.fullName || '')}${t.scale ? ' · ' + esc(t.scale) : ''}</small></span>${has(t.id) ? '<em>Edit plan</em>' : ''}<i aria-hidden="true">›</i></button>`).join('')}</div></div>`;
    const close = () => { m.remove(); document.removeEventListener('keydown', onKey); };
    const onKey = e => { if (e.key === 'Escape') close(); };
    m.addEventListener('click', e => {
      if (e.target === m) return close();
      const b = e.target.closest('[data-pk]'); if (!b) return;
      if (b.dataset.pk === 'close') return close();
      const id = b.dataset.id; close();
      if (inApp()) { try { window.SBHost.onAction('testPlan', id); } catch (er) { /* an older app */ } return; }
      if (S.createFor) S.createFor(id).then(ok => { if (!ok) toast('That test did not open. Check your connection and try again.'); });
    });
    document.addEventListener('keydown', onKey);
    document.body.appendChild(m);
    const f = m.querySelector('.spd-pk-t'); if (f) f.focus();
  }
  function landingFoot() {
    return `<footer class="spd-foot" aria-hidden="true"><div class="spd-fl"><span class="spd-plant">${DARK.plant}</span><span class="spd-fbooks">${LAND.books.replace(/lbC/g, 'lbF')}</span></div>
        <div class="spd-fr"><div class="spl-hand">${hand(['Study Plan Today…', 'Success Tomorrow…'])}</div><span class="spd-plane">${DARK.plane}</span></div></footer>`;
  }
  const PURPOSE = {test: ['📝', 'Test Preps'], exam: ['🎓', 'Exam']};

  // ---------- new plan wizard ----------
  // Six cards, one at a time (owner's design, 2026-11-22): 1 Study Plan (the empty list), 2 What to study, 3 Dates and days, 4 Study times,
  // 5 Name and options, 6 Plan created. Every choice of the old long form is still here; the rarer ones (kinds of work, every other day,
  // skipped dates, the calendar) are folded so each card stays short on a phone.
  const WORD_LANGS = {en: ['English', 'Aa'], ur: ['Urdu', 'ا'], ps: ['Pashto', 'ښ'], ar: ['Arabic', 'ع']};
  const STEP = {
    1: ['blue', 'Study Plan', 'No study plan yet'], 2: ['blue', 'New Study Plan', 'Select your classes & subjects'], 3: ['purple', 'Study Schedule', 'Set your dates & quick choice'],
    4: ['green', 'Study Times', 'Select daily study time'], 5: ['orange', 'Name & Options', 'Give your plan a name'], 6: ['green', 'Plan Created!', 'Your study plan is ready']
  };
  const ART = {
    cal: '<svg viewBox="0 0 120 96" aria-hidden="true"><rect x="14" y="16" width="78" height="66" rx="10" fill="#fff" stroke="#2563eb" stroke-width="5"/><rect x="14" y="16" width="78" height="18" rx="9" fill="#2563eb"/><g fill="#93c5fd"><rect x="24" y="42" width="12" height="10" rx="2"/><rect x="42" y="42" width="12" height="10" rx="2"/><rect x="60" y="42" width="12" height="10" rx="2"/><rect x="24" y="58" width="12" height="10" rx="2"/><rect x="42" y="58" width="12" height="10" rx="2"/></g><g stroke="#1e3a8a" stroke-width="4" stroke-linecap="round"><path d="M32 10v14M52 10v14M72 10v14"/></g><circle cx="88" cy="68" r="22" fill="#fff" stroke="#1d4ed8" stroke-width="5"/><path d="M88 56v13l8 5" stroke="#1e3a8a" stroke-width="4" fill="none" stroke-linecap="round"/><path d="M104 18l6-6M108 28h8M100 10l2-8" stroke="#f59e0b" stroke-width="4" stroke-linecap="round"/></svg>',
    clock: '<svg viewBox="0 0 120 96" aria-hidden="true"><circle cx="60" cy="52" r="32" fill="#fff" stroke="#2563eb" stroke-width="7"/><circle cx="34" cy="22" r="11" fill="#2563eb"/><circle cx="86" cy="22" r="11" fill="#2563eb"/><path d="M60 32v21l13 8" stroke="#1e3a8a" stroke-width="5" fill="none" stroke-linecap="round"/><path d="M40 84l-6 8M80 84l6 8" stroke="#1e3a8a" stroke-width="5" stroke-linecap="round"/></svg>',
    pencil: '<svg viewBox="0 0 120 96" aria-hidden="true"><g transform="rotate(-40 60 48)"><rect x="20" y="38" width="70" height="20" rx="3" fill="#facc15"/><rect x="20" y="38" width="70" height="7" fill="#fde047"/><rect x="8" y="38" width="14" height="20" rx="3" fill="#f43f5e"/><rect x="20" y="38" width="6" height="20" fill="#94a3b8"/><path d="M90 38l18 10-18 10z" fill="#fcd9a6"/><path d="M102 45l6 3-6 3z" fill="#1e293b"/></g><path d="M18 14l3 6 6 1-5 4 1 6-5-3-5 3 1-6-5-4 6-1z" fill="#60a5fa"/></svg>'
  };
  // the first card: what the student sees before making a plan
  function firstCardHtml() {
    const [c, title, sub] = STEP[1];
    return `<section class="spw-card spw-${c} spw-first"><div class="spw-band"><span class="spw-num">1</span><div class="spw-bt"><h3>${title}</h3><p>${sub}</p></div></div>
      <div class="spw-body spw-center"><div class="spw-art">${ART.cal}</div><h3 class="spw-big">No study plan yet</h3>
        <p class="spw-lead">Pick what to study, the dates and your study times — SpaceBook does the rest.</p>
        <button type="button" class="spw-cta" data-act="new">＋ Make my first plan</button></div><div class="spw-wave" aria-hidden="true"></div></section>`;
  }
  // times of day in quarter hours, for the study-time pickers
  // the illustration beside "Plan Created!": the check with confetti and a trophy
  const CONFETTI = `<svg viewBox="0 0 300 260" aria-hidden="true"><defs><linearGradient id="lcf" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4ade80"/><stop offset="1" stop-color="#15803d"/></linearGradient>
    <linearGradient id="ltr" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fde047"/><stop offset="1" stop-color="#f59e0b"/></linearGradient><radialGradient id="lcg" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#dcfce7"/><stop offset="1" stop-color="#dcfce7" stop-opacity="0"/></radialGradient></defs>
    <circle cx="140" cy="120" r="120" fill="url(#lcg)"/><circle cx="140" cy="110" r="70" fill="url(#lcf)" stroke="#fff" stroke-width="10"/><path d="M106 112l24 24 46-50" stroke="#fff" stroke-width="16" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
    <g><rect x="40" y="40" width="10" height="16" rx="2" fill="#f97316" transform="rotate(25 45 48)"/><rect x="236" y="34" width="10" height="16" rx="2" fill="#3b82f6" transform="rotate(-20 241 42)"/><rect x="254" y="150" width="10" height="16" rx="2" fill="#a855f7" transform="rotate(30 259 158)"/><rect x="30" y="160" width="10" height="16" rx="2" fill="#eab308" transform="rotate(-35 35 168)"/>
    <circle cx="70" cy="20" r="6" fill="#ec4899"/><circle cx="220" cy="200" r="6" fill="#22c55e"/><path d="M200 18l4 10 10 4-10 4-4 10-4-10-10-4 10-4z" fill="#facc15"/><path d="M60 110l3 8 8 3-8 3-3 8-3-8-8-3 8-3z" fill="#60a5fa"/></g>
    <g transform="translate(206 168)"><path d="M14 0h44v22c0 16-10 26-22 26S14 38 14 22z" fill="url(#ltr)"/><path d="M14 6H2c0 14 6 20 14 20M58 6h12c0 14-6 20-14 20" stroke="#f59e0b" stroke-width="5" fill="none"/><rect x="30" y="48" width="12" height="16" fill="#f59e0b"/><rect x="20" y="64" width="32" height="10" rx="3" fill="#b45309"/></g>
    <g transform="translate(18 196)"><rect x="0" y="34" width="70" height="18" rx="4" fill="#2563eb"/><rect x="6" y="16" width="64" height="18" rx="4" fill="#16a34a"/><rect x="2" y="-2" width="66" height="18" rx="4" fill="#f97316"/></g></svg>`;
  const QUARTERS = (() => { const out = []; for (let m = 0; m < 1440; m += 15) out.push(pad(Math.floor(m / 60)) + ':' + pad(m % 60)); return out; })();
  const timeSelect = (v, f) => { const list = QUARTERS.includes(v) ? QUARTERS : QUARTERS.concat(v).sort(); return `<select data-f="${f}" aria-label="${f === 'from' ? 'From' : 'To'}">${list.map(q => `<option value="${q}" ${q === v ? 'selected' : ''}>${hm(q)}</option>`).join('')}</select>`; };

  function renderWizard() {
    const root = shell('New plan', 'Choose what to study, when, and for how long');
    if (!root) return;
    const idx = INDEX();
    if (!idx.classes.length) { root.innerHTML = '<div class="spx"><p>The book index is missing (js/study_plan_index.js).</p></div>'; return; }
    let cur = 'cls9'; try { cur = state.selectedClass || cur; } catch (e) { /* fine */ }
    if (!classOf(cur)) cur = idx.classes[0].id;
    const start = new Date(); const end = new Date(); end.setDate(end.getDate() + 30);
    const f = {classId: cur, sel: {}, cats: CATS.map(c => c[0]), start: ymd(start), end: ymd(end), rule: ruleOf(null), slots: [{from: '16:00', to: '17:30'}], revision: true, name: '', named: false, purpose: PURPOSE[view.purpose] ? view.purpose : ''};
    const selectAll = () => { f.sel = {}; (classOf(f.classId).subjects || []).forEach(s => { f.sel[s.id] = new Set(s.chapters.map((_, i) => i)); }); };
    selectAll();
    let step = 2, dir = 1, made = null, openSubj = new Set(), showMore = {cats: false, days: false, details: false};
    // dark navy wizard (owner's mockup, 2026-11-24): .spd gives the page its navy background (see the dark landing), .spwd styles the steps
    root.innerHTML = `<div class="spx spw spl spd spwd"><section class="spl-hero spl-hero-sm spd-hero spwd-hero"><span class="spd-streak" aria-hidden="true"></span><div class="spl-cap spwd-cap">${LAND.cap}</div>
        <div class="spl-ht"><h2>Create Your Study Plan</h2><p class="spd-sub" data-el="hsub"></p></div>
        <div class="spl-hand" aria-hidden="true">${hand(['Plan Smart…', 'Study Better…'])}</div></section>
      <ol class="spw-steps" aria-label="Steps">${[1, 2, 3, 4, 5, 6].map(n => `<li data-n="${n}"><span>${n}</span></li>`).join('')}</ol><div class="spw-host"></div></div>`;
    const box = root.querySelector('.spx');
    const host = box.querySelector('.spw-host');
    const el = n => host.querySelector('[data-el="' + n + '"]');

    // ---- what the choices add up to
    function totals() {
      const t = {};
      (classOf(f.classId).subjects || []).forEach(s => (f.sel[s.id] ? [...f.sel[s.id]] : []).forEach(i => Object.entries((s.chapters[i] || {}).c || {}).forEach(([k, v]) => { t[k] = (t[k] || 0) + v; })));
      return t;
    }
    function scopeNow() { return (classOf(f.classId).subjects || []).filter(s => f.sel[s.id] && f.sel[s.id].size).map(s => ({subj: s.id, ch: [...f.sel[s.id]].sort((a, b) => a - b)})); }
    function autoName() { const C = classOf(f.classId), scope = scopeNow(); if (scope.length === 1) { const S = subjOf(f.classId, scope[0].subj); return C.name + ' – ' + S.name; } return C.name + (scope.length === C.subjects.length ? ' – all subjects' : ' – ' + scope.length + ' subjects'); }
    function sums() {
      const t = totals(), cats = f.cats.filter(k => t[k]), scope = scopeNow();
      const dates = f.start && f.end && f.end >= f.start ? studyDates(f.start, f.end, f.rule) : [];
      const rev = f.revision && dates.length >= 3;
      const studyDays = rev ? dates.length - 1 : dates.length;
      const perDay = f.slots.reduce((a, s) => a + slotMin(s), 0);
      const need = cats.reduce((a, k) => a + t[k] * CAT[k].m, 0), have = studyDays * perDay;
      return {t, cats, scope, dates, rev, studyDays, perDay, need, have, fit: have ? need / have : 0};
    }
    // ---- the cards
    const SIDE = {2: LAND.books, 3: LAND.scene, 4: ART.clock, 5: ART.pencil, 6: CONFETTI};
    function card(n, body, nav) {
      const [c, title, sub] = STEP[n];
      return `<section class="spw-card spw-${c} spw-in${dir < 0 ? ' spw-rev' : ''}" aria-labelledby="spw-t${n}"><div class="spw-band"><span class="spw-num">${n}</span><div class="spw-bt"><h3 id="spw-t${n}">${title}</h3><p>${sub}</p></div><button type="button" class="spw-x" data-act="close" aria-label="Close">×</button></div>
        <div class="spw-split"><div class="spw-side spw-side-${n}">${SIDE[n] || ''}</div><div class="spw-main"><div class="spw-body">${body}</div>${nav ? `<div class="spw-nav">${nav}</div>` : ''}</div></div></section>`;
    }
    const navHtml = (nextLabel, cls) => `<button type="button" class="spw-backb" data-act="prev"><i aria-hidden="true">←</i> Back</button><button type="button" class="spw-nextb ${cls || ''}" data-act="${cls === 'spw-create' ? 'create' : 'next'}"><span>${nextLabel.replace(/ →$/, '')}</span><i aria-hidden="true">→</i></button>`;
    function step2() {
      const idx2 = INDEX();
      return card(2, `<div class="spw-q"><span aria-hidden="true">🎓</span> What do you want to study?</div>
        <label class="spw-lab" for="spw-class">Class</label>
        <div class="spw-row"><select id="spw-class" data-f="class">${idx2.classes.map(c => `<option value="${c.id}" ${c.id === f.classId ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}</select>
          <button type="button" class="spw-pill" data-act="all">Whole class</button><button type="button" class="spw-pill spw-pill-w" data-act="none">Clear</button></div>
        <p class="spw-hint">Tick subjects or open a subject to choose chapters.</p>
        <div class="spw-subjs" data-el="tree"></div>
        <details class="spw-more" data-more="cats" ${showMore.cats ? 'open' : ''}><summary>🧩 Kinds of work <span data-el="catsum"></span></summary><div class="spx-cats" data-el="cats"></div></details>
        <p class="spw-err" data-el="err" hidden></p>`, navHtml('Next →'));
    }
    function drawTree() {
      const t = el('tree'); if (!t) return;
      t.innerHTML = (classOf(f.classId).subjects || []).map(s => {
        const set = f.sel[s.id] || new Set();
        const all = set.size === s.chapters.length && s.chapters.length, some = set.size > 0 && !all;
        return `<div class="spw-subj${openSubj.has(s.id) ? ' open' : ''}" data-s="${s.id}"><div class="spw-srow">
            <label class="spx-chk"><input type="checkbox" data-sub="${s.id}" ${all ? 'checked' : ''} ${some ? 'data-some="1"' : ''} aria-label="${esc(s.name)}: all chapters"><span></span></label>
            <span class="spw-sic" aria-hidden="true">${esc(s.emoji || '📘')}</span><span class="spw-sname">${esc(s.name)}</span>
            <button type="button" class="spw-scount" data-act="subj" data-s="${s.id}" aria-expanded="${openSubj.has(s.id)}">${set.size}/${s.chapters.length} chapters <i aria-hidden="true">▾</i></button></div>
          ${openSubj.has(s.id) ? `<div class="spx-chs">${s.chapters.map((c, i) => { const cc = Object.entries(c.c).filter(([k]) => k !== 'read').map(([k, v]) => CAT[k].ic + v).join(' ');
            const ch = shortCh(c.t);
            return `<label class="spx-ch"><input type="checkbox" data-ch="${i}" data-sub="${s.id}" ${set.has(i) ? 'checked' : ''}><span class="spx-chno">${esc(ch.no)}</span><span class="spx-chname">${esc(ch.name)}</span><span class="spx-chc">${cc}</span></label>`; }).join('')}</div>` : ''}</div>`;
      }).join('');
      $$('input[data-some]', t).forEach(i => { i.indeterminate = true; });
      drawCats();
    }
    function drawCats() {
      const c = el('cats'); if (!c) return;
      const t = totals(), have = CATS.filter(([k]) => t[k]);
      c.innerHTML = have.map(([k, en, ur, m, ic]) => `<label class="spx-cat"><input type="checkbox" value="${k}" data-f="cat" ${f.cats.includes(k) ? 'checked' : ''}><span>${ic} ${en}<small>${ur}</small><b>${t[k]}</b></span></label>`).join('') || '<p class="spx-muted">Choose at least one chapter.</p>';
      const sum = el('catsum'); if (sum) sum.textContent = '(' + have.filter(([k]) => f.cats.includes(k)).length + ' of ' + have.length + ' chosen)';
    }
    function step3() {
      const r = f.rule;
      return card(3, `<div class="spw-q"><span aria-hidden="true">📅</span> From when to when?</div>
        <div class="spw-dates"><label><span>Start</span><input type="date" data-f="start" value="${f.start}"></label><label><span>End</span><input type="date" data-f="end" value="${f.end}" min="${f.start}"></label></div>
        <div class="spw-lab">Quick Choice:</div>${presetsHtml(r).replace('spx-presets', 'spx-presets spw-presets')}
        <div class="spw-lab">Study On:</div>${weekdaysHtml(r).replace('spx-days-pick', 'spx-days-pick spw-days')}
        <p class="spw-hint" data-el="daycount"></p>
        <details class="spw-more" data-more="days" ${showMore.days ? 'open' : ''}><summary>⚙️ More options <span>every other day, skip dates, calendar</span></summary><div class="spx-rules" data-el="more">${moreRulesHtml(r, f.start, f.end)}</div></details>
        <p class="spw-err" data-el="err" hidden></p>`, navHtml('Next →'));
    }
    function drawRules() {
      f.rule.skip = f.rule.skip.filter(d => d >= f.start && d <= f.end);
      f.rule.extra = f.rule.extra.filter(d => d >= f.start && d <= f.end);
      const w = f.rule.weekdays.slice().sort().join();
      $$('.spw-presets [data-rule="preset"]', host).forEach(b => { const p = PRESETS.find(x => x[0] === b.dataset.v); b.classList.toggle('on', p[2].join() === w && !f.rule.alt); });
      $$('.spw-days input[data-rule="wd"]', host).forEach(i => { i.checked = f.rule.weekdays.includes(+i.value); });
      const m = el('more'); if (m) m.innerHTML = moreRulesHtml(f.rule, f.start, f.end);
      const c = el('daycount'); if (c) { const n = f.start && f.end && f.end >= f.start ? studyDates(f.start, f.end, f.rule).length : 0; c.textContent = n + ' study day' + (n === 1 ? '' : 's') + ' between these dates.'; }
    }
    function step4() {
      return card(4, `<div class="spw-q spw-q2"><span aria-hidden="true">⏰</span> Study times each day:</div>
        <div data-el="slots"></div>
        <button type="button" class="spw-add" data-act="addslot">🕒 ＋ Add another time</button>
        <div class="spw-tip"><span aria-hidden="true">✅</span><p>You can add multiple study times, e.g. 30 minutes after Fajr and 1½ hours after school.</p></div>
        <p class="spw-err" data-el="err" hidden></p>`, navHtml('Next →'));
    }
    function drawSlots() {
      const s = el('slots'); if (!s) return;
      s.innerHTML = f.slots.map((x, i) => `<div class="spw-slot spx-slot" data-i="${i}">${timeSelect(x.from, 'from')}<span>to</span>${timeSelect(x.to, 'to')}<small>${dur(slotMin(x))}</small>${f.slots.length > 1 ? `<button type="button" class="spx-x" data-act="delslot" aria-label="Remove this time">×</button>` : ''}</div>`).join('');
    }
    function step5() {
      if (!f.named) f.name = autoName();
      return card(5, `<div class="spw-q"><span aria-hidden="true">✏️</span> Name your plan</div>
        <label class="spw-lab" for="spw-name">Plan name</label>
        <div class="spw-name"><input id="spw-name" type="text" data-f="name" maxlength="80" value="${esc(f.name)}" placeholder="${esc(autoName())}"><span aria-hidden="true">✓</span></div>
        <label class="spw-check"><input type="checkbox" data-f="rev" ${f.revision ? 'checked' : ''}><span></span> Keep the last study day for revision</label>
        <div class="spw-sum" data-el="sum"></div>
        <p class="spw-err" data-el="err" hidden></p>`, navHtml('Create Plan 🚀', 'spw-create'));
    }
    function drawSum() {
      const s = el('sum'); if (!s) return;
      const x = sums(), C = classOf(f.classId);
      const icons = x.scope.slice(0, 8).map(sc => { const S = subjOf(f.classId, sc.subj); return `<span title="${esc(S.name)}">${esc(S.emoji || '📘')}</span>`; }).join('');
      s.innerHTML = `<div class="spw-sum-h">🏆 Your Plan</div>
        <div class="spw-sum-n"><b>${x.scope.reduce((a, q) => a + q.ch.length, 0)}</b> Chapters <i>•</i> <b>${x.scope.length}</b> Subject${x.scope.length === 1 ? '' : 's'}</div>
        <div class="spw-icons">${icons}${x.scope.length > 8 ? `<span class="spw-more-n">+${x.scope.length - 8}</span>` : ''}</div>
        <button type="button" class="spw-det" data-act="details" aria-expanded="${showMore.details}">View Details ${showMore.details ? '▴' : '▾'}</button>
        ${showMore.details ? `<div class="spw-detail"><div class="spx-muted">${esc(C.name)} · ${esc(fmtDate(f.start))} – ${esc(fmtDate(f.end))} · ${esc(ruleLabel(f.rule))}</div>
          <ul class="spx-pv-list">${x.cats.map(k => `<li><span>${CAT[k].ic} ${CAT[k].en}</span><b>${x.t[k]}</b><em>${x.studyDays ? '≈ ' + Math.ceil(x.t[k] / x.studyDays) + '/day' : ''}</em></li>`).join('')}</ul>
          <div class="spx-pv-row"><span>Study days</span><b>${x.studyDays}${x.rev ? ' + 1 revision' : ''}</b></div>
          <div class="spx-pv-row"><span>Time per day</span><b>${dur(x.perDay)}</b></div>
          <div class="spx-pv-row"><span>Work needed</span><b>~${dur(Math.round(x.need))}</b></div>
          <div class="spx-pv-row"><span>Time you have</span><b>${dur(x.have)}</b></div>
          ${x.have ? `<div class="spx-fit ${x.fit > 1.15 ? 'spx-tight' : x.fit < 0.5 ? 'spx-easy' : 'spx-okfit'}">${x.fit > 1.15 ? `⚠️ Tight: you need about ${Math.round(x.fit * 100)}% of your time. Add days or time, or choose fewer kinds of work.` : x.fit < 0.5 ? `🙂 Relaxed: about ${dur(Math.round(x.need / Math.max(1, x.studyDays)))} of work per day.` : `👍 Good fit: about ${dur(Math.round(x.need / Math.max(1, x.studyDays)))} of work per day.`}</div>` : ''}</div>` : ''}`;
    }
    function step6() {
      const p = made, x = sums();
      return card(6, `<h3 class="spw-big">Plan Successfully Created!</h3><p class="spw-lead">Study smart and achieve your goals.</p>
        <ul class="spw-made"><li><span>📅</span> Duration: ${x.studyDays} day${x.studyDays === 1 ? '' : 's'}${x.rev ? ' + 1 revision' : ''}</li><li><span>⏱</span> Time per day: ${dur(x.perDay)}</li>${p.revision ? '<li><span>✅</span> Keep last study day for revision</li>' : ''}</ul>
        <div class="spw-final"><button type="button" class="spw-cta spw-cta-g" data-act="view"><span>🚀 View My Plan</span><i aria-hidden="true">→</i></button><button type="button" class="spw-cta spw-cta-g2" data-act="study"><span>▶ Start Study</span><i aria-hidden="true">→</i></button></div>`, '');
    }
    const HSUB = {2: (f.purpose === 'exam' ? 'Select your class and subjects to start preparing for your exams.' : 'Select your class and subjects to start your plan.'),
      3: 'Choose the dates and the days you will study.', 4: 'Set the times you will study each day.', 5: 'Name your plan and check what it covers.', 6: 'Your study plan is ready. Let\u2019s start!'};
    function paint() {
      host.innerHTML = step === 2 ? step2() : step === 3 ? step3() : step === 4 ? step4() : step === 5 ? step5() : step6();
      const hs = box.querySelector('[data-el="hsub"]'); if (hs) hs.textContent = HSUB[step] || '';
      // Back / Next stay at the bottom of the screen on every step: the bar sits outside the sliding card (its animation would carry a fixed bar along)
      const nv = host.querySelector('.spw-card .spw-nav'); if (nv) { nv.classList.add('spwd-bar'); host.appendChild(nv); }
      if (step === 2) drawTree();
      if (step === 3) drawRules();
      if (step === 4) drawSlots();
      if (step === 5) drawSum();
      $$('.spw-steps li', box).forEach(li => { const n = +li.dataset.n; li.className = n < step ? 'done' : n === step ? 'now' : ''; });
      const top = host.getBoundingClientRect().top;
      if (top < 70) { try { window.scrollTo({top: Math.max(0, top + window.scrollY - 80), behavior: 'smooth'}); } catch (e) { window.scrollTo(0, Math.max(0, top + window.scrollY - 80)); } }
    }
    function error(text) { const e = el('err'); if (e) { e.textContent = text; e.hidden = !text; } return !text; }
    function check(n) {
      const x = sums();
      if (n === 2) { if (!x.scope.length) return error('Choose at least one subject or chapter.'); if (!x.cats.length) { showMore.cats = true; const d = host.querySelector('[data-more="cats"]'); if (d) d.open = true; return error('Choose at least one kind of work.'); } }
      if (n === 3) { if (!f.start || !f.end || f.end < f.start) return error('The end date must be after the start date.'); if (!x.dates.length) return error('Choose at least one study day between these dates.'); }
      if (n === 4) { if (f.slots.some(s => mins(s.to) <= mins(s.from))) return error('Each study time must end after it starts.'); }
      return error('');
    }
    const goStep = n => { dir = n > step ? 1 : -1; step = n; paint(); };
    paint();
    host.addEventListener('toggle', e => { const d = e.target; if (d.dataset && d.dataset.more) showMore[d.dataset.more] = d.open; }, true);
    host.addEventListener('change', e => {
      const i = e.target;
      if (i.dataset.f === 'class') { f.classId = i.value; openSubj = new Set(); selectAll(); f.named = false; drawTree(); return; }
      if (i.dataset.sub && i.dataset.ch === undefined) { const S = subjOf(f.classId, i.dataset.sub); f.sel[S.id] = i.checked ? new Set(S.chapters.map((_, n) => n)) : new Set(); drawTree(); return; }
      if (i.dataset.ch !== undefined) { const set = f.sel[i.dataset.sub] = f.sel[i.dataset.sub] || new Set(); if (i.checked) set.add(+i.dataset.ch); else set.delete(+i.dataset.ch); drawTree(); return; }
      if (i.dataset.f === 'cat') { f.cats = $$('[data-f="cat"]:checked', host).map(x => x.value).concat(f.cats.filter(k => !host.querySelector(`[data-f="cat"][value="${k}"]`))); drawCats(); return; }
      if (i.dataset.f === 'start' || i.dataset.f === 'end') { f[i.dataset.f] = i.value; const e2 = host.querySelector('[data-f="end"]'); if (e2) e2.min = f.start; drawRules(); return; }
      if (i.matches('input[type="checkbox"][data-rule]')) { if (applyRuleEvent(i, f.rule, host, f.start, f.end)) drawRules(); return; }
      if (i.dataset.f === 'from' || i.dataset.f === 'to') { const k = +i.closest('.spx-slot').dataset.i; f.slots[k][i.dataset.f] = i.value; drawSlots(); return; }
      if (i.dataset.f === 'rev') { f.revision = i.checked; drawSum(); return; }
    });
    host.addEventListener('input', e => { if (e.target.dataset.f === 'name') { f.name = e.target.value; f.named = true; } });
    host.addEventListener('click', e => {
      const rb = e.target.closest('button[data-rule]');
      if (rb) { if (applyRuleEvent(rb, f.rule, host, f.start, f.end)) drawRules(); return; }
      const a = e.target.closest('[data-act]'); if (!a) return;
      const act = a.dataset.act;
      if (act === 'close') { if (made || confirm('Leave without making this plan?')) { view = made ? {mode: 'plan', planId: made.id} : {mode: 'list'}; render(); } }
      else if (act === 'prev') { if (step > 2) goStep(step - 1); else { view = {mode: 'list'}; render(); } }
      else if (act === 'next') { if (check(step)) goStep(step + 1); }
      else if (act === 'all') { selectAll(); drawTree(); }
      else if (act === 'none') { f.sel = {}; drawTree(); }
      else if (act === 'subj') { const id = a.dataset.s; if (openSubj.has(id)) openSubj.delete(id); else openSubj.add(id); drawTree(); }
      else if (act === 'addslot') { const last = f.slots[f.slots.length - 1]; const st = Math.min(22 * 60, mins(last.to) + 60); const en = Math.min(23 * 60 + 45, st + 60); f.slots.push({from: pad(Math.floor(st / 60)) + ':' + pad(st % 60), to: pad(Math.floor(en / 60)) + ':' + pad(en % 60)}); drawSlots(); }
      else if (act === 'delslot') { f.slots.splice(+a.closest('.spx-slot').dataset.i, 1); drawSlots(); }
      else if (act === 'details') { showMore.details = !showMore.details; drawSum(); }
      else if (act === 'create') {
        if (![2, 3, 4].every(n => { const x = sums(); if (n === 2) return x.scope.length && x.cats.length; if (n === 3) return x.dates.length; return !f.slots.some(s => mins(s.to) <= mins(s.from)); })) { error('Something is missing: go back and check the earlier steps.'); return; }
        const x = sums();
        const p = createPlan({name: (f.name || '').trim() || autoName(), classId: f.classId, scope: x.scope, cats: x.cats, start: f.start, end: f.end,
          weekdays: f.rule.weekdays.slice().sort(), skip: f.rule.skip.slice(), extra: f.rule.extra.slice(), alt: f.rule.alt, slots: f.slots.map(s => ({...s})).sort((a2, b2) => a2.from.localeCompare(b2.from)), revision: f.revision, purpose: f.purpose});
        plans.push(p); persist(p);
        made = p;
        goStep(6);
      }
      else if (act === 'view' && made) { openPlan(made.id); if ('Notification' in window && Notification.permission === 'default') askPermission(); }
      else if (act === 'study' && made) { openPlan(made.id); startStudy(made); }
    });
  }

  // ---------- styles ----------
  const CSS = `
  .spx,#spx-banner,#spx-studybar{--spx-acc:var(--blue,#0284c7);--spx-acc2:var(--blue-dark,#0369a1);--spx-soft:var(--blue-light,#e0f2fe)}
  .spx{color:var(--text,#0f172a);max-width:1200px}
  .spx h2{margin:.3rem 0 .2rem;font-size:1.5rem}.spx h3{margin:0;font-size:1.05rem}.spx-muted{color:var(--text-muted,#64748b);font-size:.88rem;margin:.15rem 0}
  .spx-head{display:flex;justify-content:space-between;align-items:flex-end;gap:1rem;flex-wrap:wrap;margin-bottom:1rem}.spx-head-act{display:flex;gap:.5rem;flex-wrap:wrap}
  .spx-btn{display:inline-flex;align-items:center;gap:.35rem;border:1px solid var(--border,#e2e8f0);background:#fff;color:var(--text,#0f172a);border-radius:10px;padding:.5rem .9rem;font:600 .9rem inherit;font-family:inherit;cursor:pointer;transition:background .15s,border-color .15s}
  .spx-btn:hover{border-color:var(--spx-acc);background:var(--spx-soft)}.spx-btn:disabled{opacity:.5;cursor:not-allowed}
  .spx-pri{background:var(--spx-acc);border-color:var(--spx-acc);color:#fff}.spx-pri:hover{background:var(--spx-acc2);border-color:var(--spx-acc2)}
  .spx-big{padding:.7rem 1.2rem;font-size:1rem}.spx-sm{padding:.3rem .65rem;font-size:.82rem}.spx-wide{width:100%;justify-content:center;margin-top:.8rem}
  .spx-del:hover{border-color:#e11d48;background:#ffe4e6;color:#be123c}.spx-ok{background:#059669;border-color:#059669;color:#fff}
  .spx-x{border:0;background:none;font-size:1.3rem;line-height:1;cursor:pointer;color:#64748b;padding:0 .3rem}
  .spx-note{background:#fef3c7;border:1px solid #fcd34d;border-radius:10px;padding:.55rem .8rem;font-size:.9rem;margin:0 0 1rem}
  .spx-sec-h{display:flex;align-items:baseline;gap:.8rem;flex-wrap:wrap;margin:1.3rem 0 .6rem}
  .spx-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(290px,100%),1fr));gap:1rem}
  .spx-card{background:var(--card-bg,#fff);border:1px solid var(--border,#e2e8f0);border-radius:var(--radius,14px);padding:1.1rem;box-shadow:var(--shadow,0 4px 14px rgba(0,0,0,.06));display:flex;flex-direction:column;gap:.35rem}
  .spx-card-top{display:flex;justify-content:space-between;gap:.5rem;align-items:flex-start}.spx-pct{font-weight:800;color:var(--spx-acc2);font-size:1.1rem}
  .spx-meta{font-size:.86rem;margin:.2rem 0}.spx-card-act{display:flex;gap:.4rem;margin-top:.5rem;flex-wrap:wrap}
  .spx-bar{height:8px;border-radius:99px;background:#e2e8f0;overflow:hidden}.spx-bar i{display:block;height:100%;background:linear-gradient(90deg,#0284c7,#059669);border-radius:99px}
  .spx-chips{display:flex;flex-wrap:wrap;gap:.3rem}.spx-chips span{font-size:.78rem;background:#f1f5f9;border-radius:99px;padding:.15rem .5rem}
  .spx-chips-lg{margin:.6rem 0 1rem}.spx-chips-lg span{font-size:.86rem;padding:.3rem .7rem;background:#fff;border:1px solid var(--border,#e2e8f0)}
  .spx-warn{color:#b45309;font-size:.85rem;font-weight:600;margin:.2rem 0}.spx-red{color:#e11d48}
  .spx-empty{text-align:center;padding:3rem 1rem;border:2px dashed var(--border,#e2e8f0);border-radius:16px}.spx-empty>div{font-size:3rem}.spx-empty h3{font-size:1.3rem;margin:.4rem 0}
  .spx-now{border:2px solid #059669;background:#f0fdf4;border-radius:16px;padding:1rem;margin-bottom:1rem}.spx-now.spx-next{border-color:#bae6fd;background:#f0f9ff}
  .spx-now-h{display:flex;gap:.7rem;align-items:center;flex-wrap:wrap;margin-bottom:.6rem}.spx-live{background:#059669;color:#fff;border-radius:99px;padding:.1rem .6rem;font-weight:800;font-size:.8rem;animation:spxBlink 2s infinite}
  .spx-live.spx-off{background:#0284c7;animation:none}@keyframes spxBlink{50%{opacity:.55}}
  .spx-pend{border:1px solid #fcd34d;background:#fffbeb;border-radius:16px;padding:.4rem 1rem 1rem;margin-bottom:1rem}.spx-pend .spx-sec-h{margin-top:.6rem}
  .spx-tasks{display:flex;flex-direction:column;gap:.45rem}
  .spx-task{display:flex;align-items:center;gap:.7rem;background:#fff;border:1px solid var(--border,#e2e8f0);border-radius:12px;padding:.55rem .7rem}
  .spx-task.spx-done{opacity:.6}.spx-task.spx-done .spx-work{text-decoration:line-through}
  .spx-tk-main{flex:1;min-width:0}.spx-tk-top{display:flex;gap:.45rem;align-items:baseline;flex-wrap:wrap;font-size:.84rem;color:#475569}
  .spx-subj{font-weight:700;color:var(--text,#0f172a)}.spx-chno{background:var(--spx-soft);color:var(--spx-acc2);border-radius:6px;padding:0 .35rem;font-weight:700;font-size:.78rem}
  .spx-chname{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:100%}.spx-when{color:#b45309;font-weight:700}
  .spx-work{font-weight:600;margin-top:.1rem}.spx-min{color:#94a3b8;font-weight:500;font-size:.8rem}
  .spx-part{font-size:.78rem;color:#64748b;white-space:nowrap}.spx-part input{width:3.6rem;padding:.15rem .3rem;border:1px solid var(--border,#e2e8f0);border-radius:6px;font:inherit}
  .spx-chk{position:relative;display:inline-flex;cursor:pointer}.spx-chk input{position:absolute;opacity:0;width:100%;height:100%;margin:0;cursor:pointer}
  .spx-chk span{width:22px;height:22px;border:2px solid #94a3b8;border-radius:7px;display:inline-flex;align-items:center;justify-content:center;background:#fff;transition:all .15s}
  .spx-chk input:checked+span{background:#059669;border-color:#059669}.spx-chk input:checked+span::after{content:'✓';color:#fff;font-weight:900;font-size:14px}
  .spx-chk input:indeterminate+span{background:#bae6fd;border-color:#0284c7}.spx-chk input:focus-visible+span{outline:2px solid var(--spx-acc);outline-offset:2px}
  .spx-stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:.8rem}
  .spx-stat{background:#fff;border:1px solid var(--border,#e2e8f0);border-radius:14px;padding:.8rem 1rem}.spx-stat b{font-size:1.5rem;display:block}.spx-stat span{color:#64748b;font-size:.85rem}.spx-stat .spx-bar{margin-top:.4rem}
  .spx-days{display:flex;flex-direction:column;gap:.6rem}
  .spx-dayrow{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:.6rem}
  .spx-daydetails{display:flex;flex-direction:column;gap:.8rem}.spx-daydetails:empty{display:none}
  .spx-dc{position:relative;display:grid;grid-template-columns:minmax(0,1fr) auto;grid-template-areas:"d t" "p p" "b b" "s s";align-items:center;gap:.2rem .4rem;min-width:0;text-align:left;font:inherit;color:var(--text,#0f172a);background:#fff;border:1px solid var(--border,#e2e8f0);border-radius:14px;padding:.55rem .7rem .5rem;cursor:pointer;scroll-margin-top:90px;transition:border-color .15s,box-shadow .15s}
  .spx-dc:hover{border-color:var(--spx-acc)}.spx-dc:focus-visible{outline:3px solid var(--spx-acc);outline-offset:2px}
  .spx-dc-d{grid-area:d;display:flex;align-items:baseline;gap:.3rem;font-size:.82rem;font-weight:700;color:#475569;white-space:nowrap;overflow:hidden}.spx-dc-d b{font-size:1.2rem;color:var(--text,#0f172a)}.spx-dc-d small{font-weight:600;font-size:.74rem}
  .spx-dc-t{grid-area:t;font-size:1.15rem;font-weight:800;color:#15803d;line-height:1}
  .spx-dc-p{grid-area:p;font-size:1.55rem;font-weight:800;line-height:1.1;font-variant-numeric:tabular-nums}.spx-dc-p small{font-size:.8rem;font-weight:700;margin-left:.1rem;color:#64748b}
  .spx-dc-bar{grid-area:b;height:6px;border-radius:99px;background:#e2e8f0;overflow:hidden}.spx-dc-bar i{display:block;height:100%;border-radius:99px;background:var(--spx-acc)}
  .spx-dc-s{grid-area:s;font-size:.72rem;color:#64748b;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .spx-dc-ok{background:#f0fdf4;border-color:#86efac}.spx-dc-ok .spx-dc-bar i{background:#16a34a}.spx-dc-ok .spx-dc-p{color:#166534}
  .spx-dc-part .spx-dc-bar i{background:#f59e0b}
  .spx-dc-miss{background:#fef2f2;border-color:#fecaca}.spx-dc-miss .spx-dc-p{color:#b91c1c}.spx-dc-miss .spx-dc-s{color:#b91c1c;font-weight:700}
  .spx-dc-today{border:2px solid var(--spx-acc);box-shadow:0 0 0 3px var(--spx-soft);padding:calc(.55rem - 1px) calc(.7rem - 1px) calc(.5rem - 1px)}
  .spx-dc-open{border-color:var(--spx-acc2);box-shadow:0 0 0 3px var(--spx-soft)}
  .spx-closeday{margin-left:auto}
  @media (max-width:640px){
    .spx-dayrow{gap:.35rem}
    .spx-dc{grid-template-columns:1fr;grid-template-areas:"d" "p" "b";justify-items:stretch;gap:.15rem;padding:.4rem .3rem .4rem;border-radius:10px;text-align:center}
    .spx-dc-d{justify-content:center;font-size:.62rem;gap:.15rem;flex-wrap:wrap;line-height:1.1}.spx-dc-d b{font-size:.95rem}.spx-dc-d small{display:none}
    .spx-dc-p{font-size:.95rem}.spx-dc-p small{font-size:.58rem;margin:0}.spx-dc-bar{height:4px}.spx-dc-s{display:none}
    .spx-dc-t{display:none}.spx-dc-ok .spx-dc-p::before{content:'✓';margin-right:.15rem;color:#15803d;font-size:.8rem}.spx-dc-today{padding:calc(.4rem - 1px) calc(.3rem - 1px)}
  }
  .spx-day{border:1px solid var(--border,#e2e8f0);border-radius:16px;padding:.8rem 1rem;background:#fff;scroll-margin-top:90px}
  .spx-day.spx-isToday{border:2px solid var(--spx-acc);box-shadow:0 0 0 4px var(--spx-soft)}.spx-day.spx-past{background:#f8fafc}
  .spx-day-h{display:flex;gap:.6rem;align-items:center;flex-wrap:wrap;margin-bottom:.4rem}.spx-day-h h4{margin:0;font-size:1rem}
  .spx-tag{border-radius:99px;padding:.1rem .55rem;font-size:.75rem;font-weight:700}.spx-today{background:var(--spx-acc);color:#fff}.spx-good{background:#d1fae5;color:#065f46}.spx-mid{background:#fef3c7;color:#92400e}.spx-bad{background:#ffe4e6;color:#be123c}
  .spx-sess{margin-top:.4rem}.spx-sess-t{font-size:.82rem;font-weight:700;color:#475569;margin-bottom:.3rem}
  .spx-old{margin-top:1.4rem}.spx-old summary{cursor:pointer;font-weight:700;margin-bottom:.7rem}
  .spx-wiz-grid{display:grid;grid-template-columns:minmax(0,1fr) 320px;gap:1.2rem;align-items:start}
  .spx-step{background:#fff;border:1px solid var(--border,#e2e8f0);border-radius:16px;padding:1rem 1.1rem;margin-bottom:1rem}
  .spx-step h3{display:flex;align-items:center;gap:.5rem;margin-bottom:.7rem}.spx-step h3 i{font-style:normal;background:var(--spx-acc);color:#fff;border-radius:99px;width:1.6rem;height:1.6rem;display:inline-flex;align-items:center;justify-content:center;font-size:.85rem}
  .spx-row{display:flex;gap:.8rem;flex-wrap:wrap;align-items:flex-end;margin-bottom:.5rem}.spx-row label{display:flex;flex-direction:column;gap:.2rem;font-size:.82rem;font-weight:600;color:#475569}
  .spx-grow{flex:1;min-width:220px}
  .spx select,.spx input[type=date],.spx input[type=time],.spx input[type=text]{font:inherit;font-size:.95rem;padding:.45rem .6rem;border:1px solid #cbd5e1;border-radius:9px;background:#fff;color:inherit}
  .spx-tree{display:flex;flex-direction:column;gap:.35rem;max-height:460px;overflow:auto;padding-right:.2rem}
  .spx-subj{border:1px solid var(--border,#e2e8f0);border-radius:12px;background:#fff}.spx-subj summary{display:flex;align-items:center;gap:.6rem;padding:.5rem .7rem;cursor:pointer;list-style:none}
  .spx-subj summary::-webkit-details-marker{display:none}.spx-subj summary::after{content:'▾';color:#94a3b8;margin-left:.2rem}.spx-subj[open] summary::after{content:'▴'}
  .spx-s-name{flex:1;font-weight:700}.spx-s-name small{color:#94a3b8;font-weight:500;margin-left:.3rem}.spx-s-count{font-size:.8rem;color:#64748b;white-space:nowrap}
  .spx-chs{border-top:1px solid var(--border-subtle,#f1f5f9);padding:.35rem .7rem .6rem 2.6rem;display:flex;flex-direction:column;gap:.15rem}
  .spx-ch{display:flex;align-items:center;gap:.5rem;font-size:.88rem;padding:.2rem 0;cursor:pointer}.spx-ch .spx-chname{flex:1}.spx-chc{font-size:.72rem;color:#64748b;white-space:nowrap}
  .spx-cats{display:grid;grid-template-columns:repeat(auto-fill,minmax(190px,1fr));gap:.5rem}
  .spx-cat input,.spx-pill input{position:absolute;opacity:0}.spx-cat,.spx-pill{position:relative;cursor:pointer}
  .spx-cat span{display:grid;grid-template-columns:1fr auto;gap:0 .5rem;border:2px solid var(--border,#e2e8f0);border-radius:12px;padding:.5rem .7rem;font-weight:600;font-size:.9rem}
  .spx-cat small{grid-column:1;color:#94a3b8;font-weight:500}.spx-cat b{grid-row:1/span 2;grid-column:2;align-self:center;color:var(--spx-acc2)}
  .spx-cat input:checked+span{border-color:var(--spx-acc);background:var(--spx-soft)}.spx-cat input:focus-visible+span,.spx-pill input:focus-visible+span{outline:2px solid var(--spx-acc)}
  .spx-days-pick{display:flex;gap:.4rem;flex-wrap:wrap}.spx-pill span{display:inline-block;border:2px solid var(--border,#e2e8f0);border-radius:99px;padding:.3rem .8rem;font-weight:700;font-size:.85rem}
  .spx-pill input:checked+span{background:var(--spx-acc);border-color:var(--spx-acc);color:#fff}
  .spx-pill input{position:absolute;opacity:0;width:1px;height:1px}.spx-pill{position:relative;cursor:pointer}
  .spx-rules{display:flex;flex-direction:column;gap:.7rem;margin-top:.6rem}.spx-rl{display:flex;flex-direction:column;gap:.35rem}
  .spx-rl-h{font-size:.78rem;font-weight:800;text-transform:uppercase;letter-spacing:.05em;color:var(--text-muted,#64748b)}
  .spx-presets,.spx-datechips{display:flex;gap:.4rem;flex-wrap:wrap}
  .spx-chipb{border:1px solid var(--border,#e2e8f0);background:#fff;border-radius:99px;padding:.3rem .8rem;font:600 .82rem inherit;font-family:inherit;cursor:pointer;color:var(--text,#0f172a)}
  .spx-chipb:hover{border-color:var(--spx-acc)}.spx-chipb.on{background:var(--spx-soft);border-color:var(--spx-acc);color:var(--spx-acc2)}
  .spx-skiprow{align-items:flex-end}
  .spx-dchip{display:inline-flex;align-items:center;gap:.3rem;border-radius:8px;padding:.2rem .3rem .2rem .55rem;font-size:.82rem;font-weight:600}
  .spx-dchip button{border:0;background:transparent;cursor:pointer;font-size:1rem;line-height:1;padding:0 .25rem;color:inherit;opacity:.7}.spx-dchip button:hover{opacity:1}
  .spx-dchip-skip{background:#ffe4e6;color:#9f1239}.spx-dchip-extra{background:#dcfce7;color:#166534}
  .spx-cal-legend{display:flex;gap:.6rem;flex-wrap:wrap;align-items:center;font-size:.78rem}
  .spx-lg{display:inline-flex;align-items:center;gap:.3rem;font-weight:700}.spx-lg::before{content:"";width:14px;height:14px;border-radius:4px;display:inline-block}
  .spx-lg.spx-c-study::before{background:var(--spx-acc)}.spx-lg.spx-c-extra::before{background:#16a34a}.spx-lg.spx-c-skip::before{background:#fecdd3;border:1px solid #e11d48}.spx-lg.spx-c-off::before{background:#f1f5f9;border:1px solid #cbd5e1}
  .spx-cal{display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:.8rem}
  .spx-month{border:1px solid var(--border,#e2e8f0);border-radius:12px;padding:.5rem .6rem;background:#fff}
  .spx-month-h{font-weight:800;font-size:.88rem;margin-bottom:.35rem}
  .spx-month-g{display:grid;grid-template-columns:repeat(7,1fr);gap:3px;text-align:center}
  .spx-month-g i{font-style:normal;font-size:.68rem;font-weight:800;color:var(--text-muted,#64748b)}
  .spx-month-g span,.spx-month-g button{font:600 .78rem inherit;font-family:inherit;height:28px;display:grid;place-items:center;border-radius:7px;border:1px solid transparent}
  .spx-month-g button{cursor:pointer}.spx-month-g button:disabled{cursor:default;opacity:.45}
  .spx-c-out{color:#cbd5e1}
  .spx-month-g .spx-c-study{background:var(--spx-acc);color:#fff}
  .spx-month-g .spx-c-extra{background:#16a34a;color:#fff}
  .spx-month-g .spx-c-skip{background:#ffe4e6;border-color:#e11d48;color:#9f1239;text-decoration:line-through}
  .spx-month-g .spx-c-off{background:#f1f5f9;color:#64748b}
  .spx-month-g .spx-c-today{outline:2px solid #f59e0b;outline-offset:1px}
  .spx-month-g button:not(:disabled):hover{filter:brightness(.92)}
  .spx-dayedit{border:2px solid var(--spx-acc);border-radius:14px;padding:1rem;margin:0 0 1rem;background:#fff}
  .spx-mt{margin-top:.8rem;align-items:center}
  .spx-skipday{margin-left:auto}
  .spx-slot{display:flex;align-items:center;gap:.6rem;margin-bottom:.5rem;flex-wrap:wrap}
  .spx-check{display:flex;gap:.5rem;align-items:center;font-size:.92rem}
  .spx-wiz-side{position:sticky;top:90px}
  .spx-preview{background:#fff;border:2px solid var(--spx-acc);border-radius:16px;padding:1rem 1.1rem;box-shadow:var(--shadow-lg,0 10px 25px rgba(0,0,0,.08))}
  .spx-pv-big{font-size:.95rem;margin:.4rem 0 .6rem}.spx-pv-big b{font-size:1.3rem;color:var(--spx-acc2)}
  .spx-pv-list{list-style:none;margin:0 0 .6rem;padding:0;display:flex;flex-direction:column;gap:.25rem}
  .spx-pv-list li{display:grid;grid-template-columns:1fr auto 4.8rem;gap:.4rem;font-size:.88rem}.spx-pv-list em{color:#64748b;font-style:normal;text-align:right;font-size:.8rem}
  .spx-pv-row{display:flex;justify-content:space-between;font-size:.9rem;border-top:1px dashed #e2e8f0;padding:.3rem 0}
  .spx-fit{margin-top:.6rem;border-radius:10px;padding:.5rem .7rem;font-size:.86rem;font-weight:600}.spx-tight{background:#ffe4e6;color:#9f1239}.spx-easy{background:#e0f2fe;color:#075985}.spx-okfit{background:#d1fae5;color:#065f46}
  .spx-err{color:#be123c;font-size:.85rem;padding-left:1.1rem;margin:.6rem 0 0}
  #spx-banner{position:fixed;right:16px;bottom:16px;z-index:10050;max-width:420px;display:grid;grid-template-columns:auto 1fr;gap:.3rem .8rem;background:#fff;border:2px solid #059669;border-radius:16px;padding:.9rem 2.2rem .9rem 1rem;box-shadow:0 18px 40px rgba(15,23,42,.25);animation:spxIn .35s ease}
  #spx-banner .spx-bn-ic{font-size:2rem;grid-row:1/span 2}#spx-banner .spx-bn-tx{display:flex;flex-direction:column;gap:.2rem;font-size:.88rem}#spx-banner .spx-bn-tx b{font-size:1rem}
  #spx-banner .spx-bn-act{grid-column:2;display:flex;gap:.4rem;margin-top:.4rem}#spx-banner .spx-x{position:absolute;top:.4rem;right:.5rem}
  @keyframes spxIn{from{transform:translateY(20px);opacity:0}}
  #spx-studybar{position:fixed;left:50%;transform:translateX(-50%);bottom:14px;z-index:10040;display:flex;align-items:center;gap:.6rem;max-width:min(920px,calc(100vw - 32px));background:#0f172a;color:#fff;border-radius:14px;padding:.5rem .6rem .5rem .9rem;box-shadow:0 12px 30px rgba(0,0,0,.3);font-size:.9rem}
  #spx-studybar .spx-sb-lab{background:#0284c7;border-radius:8px;padding:.1rem .5rem;font-weight:700;white-space:nowrap;font-size:.8rem}#spx-studybar .spx-sb-txt{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
  #spx-studybar .spx-btn{background:#1e293b;color:#fff;border-color:#334155}#spx-studybar .spx-ok{background:#059669;border-color:#059669}#spx-studybar .spx-x{color:#cbd5e1}
  @media (max-width:900px){.spx-wiz-grid{grid-template-columns:1fr}.spx-wiz-side{position:static}}
  @media (max-width:600px){.spx-stats{grid-template-columns:1fr 1fr}.spx-stat{padding:.6rem .7rem}.spx-stat b{font-size:1.2rem}.spx-grid{grid-template-columns:1fr}.spx-head-act{width:100%}
    .spx-task{flex-wrap:wrap}.spx-tk-main{flex-basis:calc(100% - 40px)}.spx-part{margin-left:32px}.spx-go{margin-left:auto}
    #spx-banner{left:12px;right:12px;max-width:none}#spx-studybar{flex-wrap:wrap}#spx-studybar .spx-sb-txt{white-space:normal;flex-basis:100%}}
  .spx-toast{position:fixed;left:50%;top:84px;transform:translateX(-50%);z-index:10060;max-width:min(560px,calc(100vw - 32px));background:#0f172a;color:#fff;border-radius:12px;padding:.7rem 1rem;font-size:.9rem;box-shadow:0 10px 26px rgba(0,0,0,.25)}
  .spx-learnt{display:inline-block;margin-left:.45rem;padding:.05rem .55rem;border-radius:99px;background:#dcfce7;color:#14532d;font-size:.74rem;font-weight:700;white-space:nowrap;vertical-align:middle}.spx-learnt.spx-self{background:#fef3c7;color:#78350f}
  .spx-test{border-color:#059669;color:#065f46;font-weight:700}.spx-test:hover{background:#ecfdf5}
  .spx-record{margin:.7rem 0;border:1px solid #e2e8f0;border-radius:14px;padding:.3rem .9rem;background:#fff}.spx-record summary{cursor:pointer;font-weight:700;padding:.5rem 0}
  .spx-rec{display:flex;justify-content:space-between;gap:.8rem;padding:.55rem 0;border-top:1px solid #f1f5f9;font-size:.88rem}.spx-rec-r{display:flex;flex-direction:column;align-items:flex-end;gap:.2rem;text-align:right}
  @media print{#spx-banner,#spx-studybar,.spx-toast,.spx-test{display:none}}
  .spx-learnt.spx-study{background:#e0f2fe;color:#075985}
  .spx-startb{background:#16a34a;border-color:#16a34a;color:#fff}.spx-startb:hover{background:#15803d;border-color:#15803d}
  .spx-words{margin:.4rem 0 1rem}.spx-wgrid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:.6rem}
  .spx-wt{display:flex;flex-direction:column;align-items:center;gap:.1rem;border:2px solid var(--wc);background:var(--ws);border-radius:16px;padding:.7rem .4rem;font:inherit;color:var(--text,#0f172a);cursor:pointer;transition:transform .15s,box-shadow .15s}
  .spx-wt:hover:not(:disabled){transform:translateY(-2px);box-shadow:0 8px 18px -8px var(--wc)}.spx-wt:disabled{cursor:default;opacity:.75}
  .spx-wt b{font-size:1.45rem;font-variant-numeric:tabular-nums;color:var(--wc)}.spx-wt>span:last-child{font-size:.8rem;font-weight:700;color:#475569}
  .spx-wt-ic{width:2rem;height:2rem;border-radius:10px;background:var(--wc);color:#fff;display:inline-flex;align-items:center;justify-content:center;font-weight:800}
  .spx-wt-en{--wc:#ea580c;--ws:#fff7ed}.spx-wt-ur{--wc:#15803d;--ws:#f0fdf4}.spx-wt-ps{--wc:#1d4ed8;--ws:#eff6ff}.spx-wt-ar{--wc:#7e22ce;--ws:#faf5ff}
  @media (max-width:600px){.spx-wgrid{grid-template-columns:1fr 1fr}}
  /* ---- the six-card wizard ---- */
  .spw{max-width:620px;margin:0 auto}
  .spw-hero{display:flex;align-items:center;gap:.8rem;justify-content:center;background:linear-gradient(135deg,#0b2a6b,#1d4ed8);color:#fff;border-radius:999px;padding:.55rem 1.4rem;margin:.2rem auto .8rem;max-width:520px;box-shadow:0 10px 24px -12px #1d4ed8}
  .spw-hero h2{margin:0;font-size:1.3rem;color:#fff}.spw-hero em{font-style:normal;color:#a3e635}.spw-hero p{margin:0;font-size:.82rem;opacity:.9;text-align:center}.spw-cap{font-size:1.8rem}
  .spw-steps{display:flex;justify-content:center;gap:.4rem;list-style:none;margin:0 0 .8rem;padding:0}
  .spw-steps li span{display:inline-flex;width:28px;height:28px;border-radius:50%;align-items:center;justify-content:center;font-weight:800;font-size:.8rem;background:#e2e8f0;color:#64748b;transition:all .2s}
  .spw-steps li.done span{background:#bbf7d0;color:#166534}.spw-steps li.now span{background:#1d4ed8;color:#fff;transform:scale(1.15);box-shadow:0 0 0 4px #dbeafe}
  .spw-card{--a1:#1d4ed8;--a2:#3b82f6;--as:#eff6ff;background:#fff;border-radius:22px;box-shadow:0 14px 34px -16px rgba(15,23,42,.35);overflow:hidden;border:1px solid #e2e8f0;position:relative}
  .spw-blue{--a1:#1d4ed8;--a2:#2563eb;--as:#eff6ff}.spw-purple{--a1:#6d28d9;--a2:#7c3aed;--as:#f5f3ff}.spw-green{--a1:#15803d;--a2:#16a34a;--as:#f0fdf4}.spw-orange{--a1:#ea580c;--a2:#f97316;--as:#fff7ed}
  .spw-in{animation:spwIn .32s ease}.spw-in.spw-rev{animation-name:spwBack}
  @keyframes spwIn{from{transform:translateX(34px);opacity:0}}@keyframes spwBack{from{transform:translateX(-34px);opacity:0}}
  .spw-band{position:relative;display:flex;align-items:center;gap:.8rem;padding:1rem 1rem 1.9rem;background:linear-gradient(135deg,var(--a1),var(--a2));color:#fff;clip-path:ellipse(120% 100% at 50% 0%)}
  .spw-num{flex:none;width:2.6rem;height:2.6rem;border-radius:50%;background:#fff;color:var(--a1);display:inline-flex;align-items:center;justify-content:center;font-weight:900;font-size:1.35rem;box-shadow:0 0 0 4px rgba(255,255,255,.35)}
  .spw-bt{flex:1;min-width:0}.spx .spw-bt h3{margin:0;font-size:1.2rem;color:#fff}.spw-bt p{margin:.1rem 0 0;font-size:.86rem;opacity:.92}
  .spw-x{flex:none;border:0;background:transparent;color:#fff;font-size:1.7rem;line-height:1;cursor:pointer;padding:.2rem .4rem;opacity:.9}
  .spw-body{padding:.4rem 1.1rem 1rem}.spw-center{text-align:center;display:flex;flex-direction:column;align-items:center}
  .spw-art{width:150px;height:118px;display:flex;align-items:center;justify-content:center;background:radial-gradient(ellipse at center,#dbeafe 0%,#eff6ff 55%,transparent 72%);margin:0 auto}
  .spw-art svg{width:120px;height:96px}.spw-art-sm{width:130px;height:96px}.spw-art-sm svg{width:96px;height:78px}
  .spx .spw-big{margin:.3rem 0 .2rem;font-size:1.45rem;color:#0b2a6b;text-align:center}.spw-lead{margin:0 0 1rem;color:#334155;line-height:1.5;text-align:center}
  .spw-cta{border:0;border-radius:16px;background:linear-gradient(180deg,#2563eb,#1d4ed8);color:#fff;font-weight:800;font-size:1.08rem;font-family:inherit;padding:.85rem 1.6rem;cursor:pointer;box-shadow:0 10px 20px -10px #1d4ed8,inset 0 -3px 0 rgba(0,0,0,.2);min-height:52px}
  .spw-cta-g{background:linear-gradient(180deg,#22c55e,#15803d);box-shadow:0 10px 20px -10px #15803d,inset 0 -3px 0 rgba(0,0,0,.2)}
  .spw-wave{height:46px;background:linear-gradient(180deg,transparent,#dbeafe);clip-path:ellipse(75% 60% at 30% 100%)}
  .spw-first{max-width:520px;margin:0 auto}
  .spw-q{display:flex;align-items:center;gap:.5rem;font-weight:800;font-size:1.08rem;margin:.2rem 0 .6rem}.spw-q span{font-size:1.5rem}
  .spw-lab{display:block;font-weight:700;font-size:.92rem;margin:.6rem 0 .3rem;color:#0f172a}
  .spw-row{display:flex;gap:.5rem;align-items:center;flex-wrap:wrap}
  .spw select,.spw input[type=date],.spw input[type=text]{font:inherit;font-size:1rem;padding:.6rem .8rem;border:1.5px solid #cbd5e1;border-radius:12px;background:#fff;color:inherit;min-height:46px;max-width:100%}
  .spw-row select{flex:1;min-width:130px;font-weight:700}
  .spw-pill{border:2px solid var(--a2);background:var(--as);color:var(--a1);border-radius:99px;padding:.55rem 1rem;font-weight:700;font-size:.92rem;font-family:inherit;cursor:pointer;min-height:44px}.spw-pill-w{border-color:#cbd5e1;background:#fff;color:#334155}
  .spw-hint{font-size:.86rem;color:#475569;margin:.5rem 0}
  .spw-subjs{display:flex;flex-direction:column;gap:.4rem;max-height:52vh;overflow:auto;padding:.1rem}
  .spw-subj{border:1px solid #e2e8f0;border-radius:12px;background:#fff}.spw-subj.open{border-color:var(--a2)}
  .spw-srow{display:flex;align-items:center;gap:.55rem;padding:.45rem .6rem}
  .spw-sic{font-size:1.15rem;flex:none}.spw-sname{flex:1;min-width:0;font-weight:700;font-size:.95rem}
  .spw-scount{flex:none;border:0;background:transparent;color:#334155;font-weight:600;font-size:.8rem;font-family:inherit;cursor:pointer;display:inline-flex;gap:.3rem;align-items:center;padding:.3rem .2rem;min-height:36px}.spw-scount i{font-style:normal;color:#64748b;transition:transform .2s}.spw-subj.open .spw-scount i{transform:rotate(180deg)}
  .spw-subj .spx-chs{padding-left:2.4rem}
  .spw .spx-chk input:checked+span{background:#16a34a;border-color:#16a34a}
  .spw-more{margin-top:.7rem;border:1px dashed #cbd5e1;border-radius:12px;padding:.1rem .7rem}.spw-more[open]{padding-bottom:.7rem}
  .spw-more summary{cursor:pointer;font-weight:700;padding:.5rem 0;font-size:.92rem}.spw-more summary span{font-weight:500;color:#64748b;font-size:.8rem}
  .spw-dates{display:grid;grid-template-columns:1fr 1fr;gap:.7rem}.spw-dates label{display:flex;flex-direction:column;gap:.25rem;font-weight:700;font-size:.88rem;min-width:0}.spw-dates input{width:100%}
  .spw-presets{gap:.5rem}.spw-presets .spx-chipb{padding:.55rem .9rem;font-size:.88rem;border:1.5px solid #cbd5e1;min-height:42px}
  .spw-presets .spx-chipb.on{background:var(--a2);border-color:var(--a2);color:#fff}
  .spw-days .spx-pill span{border:0;background:#e0e7ff;color:#3730a3;border-radius:10px;padding:.45rem .75rem}.spw-days .spx-pill input:checked+span{background:#4f46e5;color:#fff}
  .spw-slot{display:flex;align-items:center;gap:.5rem;margin-bottom:.5rem}.spw-slot select{flex:1 1 0;min-width:0;font-weight:700}.spw-slot>span{font-weight:700;color:#475569}.spw-slot small{color:#64748b;font-size:.8rem}
  .spw-add{display:block;margin:.6rem auto;border:1.5px solid #cbd5e1;background:#fff;border-radius:99px;padding:.5rem 1.1rem;font-weight:700;font-size:.9rem;font-family:inherit;cursor:pointer;color:#0f172a;min-height:42px}
  .spw-tip{display:flex;gap:.6rem;align-items:flex-start;background:#ecfdf5;border:1px solid #bbf7d0;border-radius:14px;padding:.7rem .8rem;margin-top:.4rem}.spw-tip span{font-size:1.3rem}.spw-tip p{margin:0;color:#14532d;font-size:.92rem;line-height:1.5}
  .spw-name{position:relative}.spw-name input{width:100%;padding-right:2.4rem;font-weight:600}.spw-name span{position:absolute;right:.9rem;top:50%;transform:translateY(-50%);color:#16a34a;font-weight:900;font-size:1.1rem}
  .spw-check{display:flex;align-items:center;gap:.55rem;margin:.8rem 0;font-weight:600;cursor:pointer}.spw-check input{width:20px;height:20px;accent-color:#2563eb;flex:none}.spw-check span{display:none}
  .spw-sum{background:#f0f9ff;border:1.5px solid #bae6fd;border-radius:16px;padding:.8rem;text-align:center}
  .spw-sum-h{font-weight:800;font-size:1.15rem;color:#0b2a6b}.spw-sum-n{color:#1d4ed8;font-size:1.02rem;margin:.2rem 0}.spw-sum-n b{font-size:1.4rem}.spw-sum-n i{font-style:normal;margin:0 .3rem}
  .spw-icons{display:flex;justify-content:center;gap:.45rem;font-size:1.5rem;flex-wrap:wrap;margin:.3rem 0}.spw-more-n{font-size:.85rem;font-weight:800;color:#1d4ed8;align-self:center}
  .spw-det{border:0;background:transparent;color:#1d4ed8;font-weight:700;font-size:.9rem;font-family:inherit;cursor:pointer;padding:.3rem;min-height:36px}
  .spw-detail{text-align:left;margin-top:.4rem;background:#fff;border-radius:12px;padding:.6rem .8rem}
  .spw-err{color:#be123c;font-weight:600;font-size:.88rem;margin:.6rem 0 0}
  .spw-nav{display:flex;justify-content:space-between;gap:.7rem;padding:.2rem 1.1rem 1.1rem}
  .spw-backb{border:1.5px solid #cbd5e1;background:#fff;border-radius:99px;padding:.65rem 1.2rem;font-weight:700;font-size:1rem;font-family:inherit;cursor:pointer;color:#334155;min-height:48px}
  .spw-nextb{border:0;border-radius:99px;padding:.65rem 1.6rem;font-weight:800;font-size:1.05rem;font-family:inherit;cursor:pointer;color:#fff;background:linear-gradient(180deg,var(--a2),var(--a1));box-shadow:0 8px 18px -8px var(--a1),inset 0 -3px 0 rgba(0,0,0,.18);min-height:48px}
  .spw-create{background:linear-gradient(180deg,#fb923c,#ea580c)}
  .spw-done{position:relative;width:130px;height:120px;margin:.2rem auto 0;display:flex;align-items:center;justify-content:center}.spw-done svg{width:96px;height:96px;filter:drop-shadow(0 8px 14px rgba(22,163,74,.35));animation:spwPop .5s ease}
  .spw-done i{position:absolute;font-style:normal;font-size:1rem}.spw-done i:nth-child(1){left:6px;top:20px;color:#f59e0b}.spw-done i:nth-child(2){right:4px;top:8px;color:#3b82f6}.spw-done i:nth-child(3){right:10px;bottom:24px;color:#22c55e}.spw-done i:nth-child(4){left:14px;bottom:14px;color:#a855f7}
  @keyframes spwPop{0%{transform:scale(.3)}70%{transform:scale(1.12)}}
  .spw-made{list-style:none;margin:.2rem auto 1rem;padding:.7rem 1rem;background:#f0fdf4;border:1px solid #bbf7d0;border-radius:14px;display:flex;flex-direction:column;gap:.35rem;width:100%;max-width:360px;text-align:left;font-size:.95rem}.spw-made span{margin-right:.35rem}
  .spw-final{display:flex;gap:.6rem;flex-wrap:wrap;justify-content:center;width:100%}.spw-final .spw-cta{flex:1 1 180px}
  .spw-books{font-size:2rem;margin-top:.6rem;display:flex;justify-content:space-between;width:100%;opacity:.9}
  @media (max-width:600px){.spw-hero{border-radius:18px;padding:.5rem .9rem}.spw-hero h2{font-size:1.1rem}.spw-body{padding:.3rem .8rem .9rem}.spw-nav{padding:.2rem .8rem 1rem}.spw-band{padding:.9rem .8rem 1.7rem}.spw-subjs{max-height:none}.spw-steps li span{width:24px;height:24px}.spw-slot small{display:none}.spw-slot{gap:.35rem}}
  /* ---- landing page + wide wizard (owner's design, 2026-11-22) ---- */
  html.spx-heroview #subpage-title-wrap{display:none}
  .spl{max-width:1240px;margin:0 auto;position:relative;padding-bottom:70px;background:radial-gradient(120% 60px at 50% 100%,#dbeafe 0,#dbeafe 40%,transparent 41%) bottom/100% 70px no-repeat}
  .spl-hero{position:relative;overflow:hidden;display:grid;grid-template-columns:170px minmax(0,1fr) 210px 190px;align-items:center;gap:1rem;border-radius:18px;padding:1rem 1.4rem;background:linear-gradient(120deg,#eaf3ff 0%,#dcebff 45%,#e9f2ff 100%);border:1px solid #d6e6fb;margin-bottom:1rem}
  .spl-bokeh{position:absolute;inset:0;pointer-events:none;background:radial-gradient(circle at 12% 20%,rgba(255,255,255,.9) 0 18px,transparent 19px),radial-gradient(circle at 58% 15%,rgba(255,255,255,.7) 0 12px,transparent 13px),radial-gradient(circle at 72% 80%,rgba(191,219,254,.8) 0 26px,transparent 27px),radial-gradient(circle at 30% 85%,rgba(255,255,255,.6) 0 10px,transparent 11px),radial-gradient(circle at 92% 30%,rgba(255,255,255,.7) 0 16px,transparent 17px)}
  .spl-cap svg{width:100%;height:auto;display:block}.spl-books svg{width:100%;height:auto;display:block}
  .spl-ht{position:relative}.spl .spl-ht h2{margin:0 0 .35rem;font-size:clamp(1.8rem,3.4vw,2.75rem);font-weight:900;line-height:1.1;color:#1e6fe8;letter-spacing:-.5px}.spl .spl-ht h2 span{color:#0b1f4d}
  .spl-ht p{margin:.1rem 0;color:#334155;font-size:1rem;line-height:1.5}
  .spl-hand{position:relative;transform:rotate(-6deg);text-align:center;font-family:'Segoe Script','Bradley Hand','Comic Sans MS',cursive;color:#0b1f4d;font-size:1.45rem;font-weight:700;line-height:1.25}.spl-hand svg{width:150px;height:16px;display:block;margin:.1rem auto 0}
  .spl-hero-sm{grid-template-columns:120px minmax(0,1fr) 190px 140px;padding:.7rem 1.2rem}.spl-hero-sm .spl-ht h2{font-size:clamp(1.6rem,2.8vw,2.2rem)}
  .spl-acts{display:grid;grid-template-columns:auto auto minmax(0,1fr);gap:.9rem;align-items:stretch;margin-bottom:1.1rem}
  .spl-rem{display:inline-flex;align-items:center;gap:.6rem;background:#fff;border:1px solid #dbe6f5;border-radius:999px;padding:.55rem 1rem .55rem .8rem;font-weight:700;font-size:1rem;font-family:inherit;color:#0b1f4d;cursor:pointer;box-shadow:0 6px 16px -10px rgba(30,64,175,.4)}
  .spl-bell{display:inline-flex;width:2.1rem;height:2.1rem;border-radius:50%;background:#fef3c7;align-items:center;justify-content:center;font-size:1.1rem}
  .spl-sw{position:relative;width:46px;height:26px;border-radius:99px;background:#cbd5e1;transition:background .2s;flex:none}.spl-sw::after{content:'';position:absolute;top:3px;left:3px;width:20px;height:20px;border-radius:50%;background:#fff;box-shadow:0 1px 3px rgba(0,0,0,.25);transition:left .2s}
  .spl-sw.on{background:#22c55e}.spl-sw.on::after{left:23px}
  .spl-new,.spl-first,.spw .spw-nextb,.spw .spw-cta{display:inline-flex;align-items:center;justify-content:center;gap:.8rem;border:0;border-radius:999px;color:#fff;font-weight:800;font-size:1.08rem;font-family:inherit;cursor:pointer;padding:.55rem .6rem .55rem 1.5rem;min-height:52px}
  .spl-new i,.spl-first i,.spw .spw-nextb i,.spw .spw-cta i{font-style:normal;display:inline-flex;width:2.1rem;height:2.1rem;border-radius:50%;background:#fff;align-items:center;justify-content:center;font-weight:900;font-size:1.1rem;color:#1d4ed8;flex:none}
  .spl-new{background:linear-gradient(135deg,#3b82f6,#1d4ed8);box-shadow:0 12px 24px -12px #1d4ed8,inset 0 -3px 0 rgba(0,0,0,.15)}
  .spl-info{display:flex;align-items:center;gap:.7rem;margin:0;background:#fff8dc;border:1px solid #fde68a;border-radius:16px;padding:.6rem .9rem;color:#334155;font-size:.95rem;line-height:1.45}
  .spl-info>span:first-child{flex:none;display:inline-flex;width:1.9rem;height:1.9rem;border-radius:50%;background:#2563eb;color:#fff;font-weight:900;font-style:italic;font-family:Georgia,serif;align-items:center;justify-content:center}
  .spl-empty{position:relative;overflow:hidden;display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);align-items:center;gap:1rem;background:#fff;border-radius:26px;box-shadow:0 20px 44px -24px rgba(30,64,175,.45);border:1px solid #e5edf9;padding:1.6rem 2rem 2.6rem}
  .spl-scene svg{width:100%;height:auto;display:block}
  .spl-et{text-align:center;display:flex;flex-direction:column;align-items:center;position:relative;z-index:1}
  .spl-clip svg{width:96px;height:96px}
  .spl .spl-et h3{margin:.3rem 0 .4rem;font-size:clamp(1.8rem,3vw,2.5rem);font-weight:900;color:#0b1f4d;line-height:1.15}
  .spl-et p{margin:0 0 1.3rem;color:#475569;font-size:1.08rem;line-height:1.55;max-width:420px}
  .spl-first{background:linear-gradient(135deg,#34d399,#16a34a);box-shadow:0 14px 26px -12px #16a34a,inset 0 -3px 0 rgba(0,0,0,.15);font-size:1.15rem;padding-left:1.8rem}.spl-first i{color:#16a34a}
  .spl-wave{position:absolute;left:0;right:0;bottom:0;height:46px;background:linear-gradient(180deg,#e0edff,#cfe1fb);clip-path:ellipse(70% 100% at 30% 100%);opacity:.9}
  .spl-feats{list-style:none;margin:1.1rem 0 0;padding:.9rem .6rem;display:grid;grid-template-columns:repeat(4,minmax(0,1fr));background:rgba(255,255,255,.85);border:1px solid #e2ebf8;border-radius:18px;box-shadow:0 10px 24px -18px rgba(30,64,175,.4)}
  .spl-feats li{display:flex;align-items:center;gap:.7rem;padding:.2rem 1rem}.spl-feats li+li{border-left:1px solid #dbe6f5}
  .spl-fi svg{width:44px;height:44px;display:block}.spl-feats b{display:block;color:#0b1f4d;font-size:1rem}.spl-feats small{color:#64748b;font-size:.86rem}
  .spl .spx-card{border-radius:20px;box-shadow:0 14px 30px -20px rgba(30,64,175,.45)}
  /* wizard: wide card, illustration beside the form */
  .spw.spl{max-width:1240px}
  .spw .spw-card{max-width:1100px;margin:0 auto;border-radius:26px}
  .spw-split{display:grid;grid-template-columns:minmax(0,.85fr) minmax(0,1.15fr);align-items:stretch}
  .spw-side{display:flex;align-items:flex-start;justify-content:center;padding:2rem 1.2rem 1.2rem;background:radial-gradient(circle at 50% 55%,var(--as) 0,#fff 70%)}
  .spw-side svg{width:100%;max-width:380px;height:auto}
  .spw-side-4 svg,.spw-side-5 svg{max-width:260px}
  .spw-main{display:flex;flex-direction:column;min-width:0}.spw-main .spw-body{flex:1}
  .spw .spw-backb{display:inline-flex;align-items:center;gap:.5rem;border-radius:999px;padding:.55rem 1.3rem .55rem .7rem;min-height:52px;font-size:1.02rem;box-shadow:0 6px 14px -10px rgba(15,23,42,.4)}
  .spw .spw-backb i{font-style:normal;display:inline-flex;width:2rem;height:2rem;border-radius:50%;background:#f1f5f9;align-items:center;justify-content:center}
  .spw .spw-nextb i{color:var(--a1)}.spw .spw-create i{color:#ea580c}
  .spw .spw-cta-g,.spw .spw-cta-g2{background:linear-gradient(135deg,#34d399,#15803d);box-shadow:0 12px 22px -12px #15803d,inset 0 -3px 0 rgba(0,0,0,.15)}.spw .spw-cta i{color:#15803d}
  .spw .spw-cta-g2{background:linear-gradient(135deg,#22c55e,#166534)}
  .spw-steps{margin-top:-.2rem}
  @media (max-width:980px){.spl-hero{grid-template-columns:120px minmax(0,1fr) 150px}.spl-books{display:none}.spl-hero-sm{grid-template-columns:100px minmax(0,1fr)}.spl-hero-sm .spl-hand{display:none}
    .spl-acts{grid-template-columns:auto auto}.spl-info{grid-column:1/-1}.spw-split{grid-template-columns:1fr}.spw-side{padding:.6rem 1rem 0;background:none}.spw-side svg{max-width:220px;max-height:150px}.spw-side-2,.spw-side-3{display:none}}
  @media (max-width:640px){.spl{padding-bottom:40px}.spl-hero,.spl-hero-sm{grid-template-columns:76px minmax(0,1fr);padding:.8rem;gap:.6rem}.spl-hand{display:none}.spl .spl-ht h2{font-size:1.55rem}.spl-ht p{font-size:.86rem}.spl-hero-sm .spl-ht p{display:none}
    .spl-acts{grid-template-columns:1fr;gap:.6rem}.spl-rem{justify-content:space-between}.spl-new{justify-content:space-between}
    .spl-empty{grid-template-columns:1fr;padding:1rem 1rem 2.4rem;border-radius:22px}.spl-scene svg{max-height:200px}.spl-clip svg{width:72px;height:72px}.spl .spl-et h3{font-size:1.6rem}.spl-et p{font-size:.98rem}
    .spl-feats{grid-template-columns:1fr 1fr;gap:.6rem 0}.spl-feats li{padding:.3rem .6rem}.spl-feats li:nth-child(3){border-left:0}.spl-fi svg{width:36px;height:36px}.spl-feats b{font-size:.9rem}.spl-feats small{font-size:.76rem}
    .spw-side-6 svg{max-height:130px}.spw .spw-nextb,.spw .spw-cta{font-size:1rem;padding-left:1.1rem}.spw .spw-backb{padding-right:1rem}}
  /* ---- dark landing (owner's design, 2026-11-24): only while the plan list is on screen (.spd) ---- */
  html:has(#dashboard-body .spd) body{background:#050d2b}
  html:has(#dashboard-body .spd) #main-wrapper{background:radial-gradient(900px 420px at 78% 4%,rgba(37,99,235,.28),transparent 70%),radial-gradient(700px 380px at 8% 60%,rgba(56,189,248,.12),transparent 70%),linear-gradient(180deg,#071741 0%,#050f33 45%,#040b27 100%);min-height:100vh}
  html:has(#dashboard-body .spd) #page-content{background:transparent}
  html:has(#dashboard-body .spd) #subpage-nav-bar{background:rgba(5,15,51,.85);border-color:rgba(96,165,250,.18);color:#cbd5e1}
  html:has(#dashboard-body .spd) #subpage-nav-bar a,html:has(#dashboard-body .spd) #subpage-nav-bar span,html:has(#dashboard-body .spd) #subpage-nav-bar button{color:#cbd5e1}
  html:has(#dashboard-body .spd) #subpage-nav-bar button{background:rgba(255,255,255,.06);border-color:rgba(148,163,184,.3)}
  .spx.spd{color:#e2e8f0;max-width:1320px;margin:0 auto;background:none;padding-bottom:0}
  .spd .spx-muted{color:#94a3c8}
  .spd-hero.spl-hero{background:linear-gradient(115deg,#0a2fa8 0%,#0a1f6e 38%,#0b1a5a 62%,#0d3cbf 100%);border:1.5px solid rgba(125,190,255,.85);border-radius:22px;
    box-shadow:0 0 0 1px rgba(56,189,248,.25),0 0 22px rgba(37,99,235,.65),0 0 60px -10px rgba(56,189,248,.45),inset 0 0 40px rgba(56,189,248,.14);padding:1rem 1.6rem;margin-bottom:1.1rem}
  .spd-streak{position:absolute;inset:0;pointer-events:none;background:linear-gradient(120deg,transparent 52%,rgba(125,211,252,.22) 58%,transparent 64%),linear-gradient(120deg,transparent 60%,rgba(125,211,252,.12) 63%,transparent 68%),radial-gradient(500px 160px at 100% 100%,rgba(56,189,248,.35),transparent 70%)}
  .spd .spd-hero .spl-ht h2{color:#38d3f5;text-shadow:0 0 18px rgba(56,211,245,.35)}.spd .spd-hero .spl-ht h2 span{color:#fff}
  .spd-hero .spl-ht p.spd-sub{color:#e6eeff;font-size:1.12rem}.spd-hero .spl-ht p.spd-tag{color:#c7d6f5;font-size:1rem}
  .spd .spl-hand{white-space:nowrap;color:#fff;text-shadow:0 2px 10px rgba(0,0,0,.35)}
  .spd-hero .spl-cap svg,.spd-hero .spl-books svg{filter:drop-shadow(0 8px 18px rgba(0,0,0,.45))}
  .spd-acts.spl-acts{grid-template-columns:auto minmax(0,1fr);margin-bottom:1.6rem}
  .spd .spl-rem{background:linear-gradient(180deg,rgba(20,35,85,.92),rgba(10,22,62,.92));border:1px solid rgba(96,165,250,.4);color:#fff;box-shadow:0 0 16px -6px rgba(56,189,248,.6),inset 0 1px 0 rgba(255,255,255,.06)}
  .spd .spl-bell{background:radial-gradient(circle at 40% 35%,#fde68a,#f59e0b);box-shadow:0 0 12px rgba(245,158,11,.55)}
  .spd .spl-sw{background:#334155}.spd .spl-sw.on{background:#22c55e;box-shadow:0 0 10px rgba(34,197,94,.6)}
  .spd .spl-info{background:linear-gradient(180deg,rgba(15,30,80,.85),rgba(8,20,58,.85));border:1px solid rgba(96,165,250,.38);color:#e2e8f0;box-shadow:0 0 16px -8px rgba(56,189,248,.6)}
  .spd .spl-info>span:first-child{background:linear-gradient(135deg,#38bdf8,#2563eb);box-shadow:0 0 10px rgba(56,189,248,.6)}
  .spd .spl-info a{color:#7dd3fc;font-weight:700}
  .spd-makes{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1.8rem;margin:0 1.4rem 1.6rem}
  .spd-make{position:relative;overflow:hidden;display:grid;grid-template-columns:118px 2px minmax(0,1fr) 54px;align-items:center;gap:1.1rem;text-align:left;font:inherit;color:#fff;cursor:pointer;border-radius:22px;padding:1.3rem 1.3rem 1.3rem 1.5rem;min-height:170px;transition:transform .18s,box-shadow .18s}
  .spd-make::after{content:'';position:absolute;inset:0;pointer-events:none;background:linear-gradient(115deg,transparent 55%,rgba(255,255,255,.16) 62%,transparent 70%),radial-gradient(420px 120px at 80% 115%,rgba(255,255,255,.22),transparent 70%)}
  .spd-blue{background:linear-gradient(135deg,#0d4ae8 0%,#0a2c9e 55%,#1156f0 100%);border:2px solid #5fd0ff;box-shadow:0 0 14px rgba(56,189,248,.85),0 0 46px -4px rgba(37,99,235,.75),inset 0 0 30px rgba(125,211,252,.22)}
  .spd-purple{background:linear-gradient(135deg,#5b22e0 0%,#3a149f 55%,#6d2cf0 100%);border:2px solid #c09bff;box-shadow:0 0 14px rgba(192,155,255,.85),0 0 46px -4px rgba(124,58,237,.75),inset 0 0 30px rgba(216,180,254,.22)}
  .spd-make:hover{transform:translateY(-3px)}.spd-make:focus-visible{outline:3px solid #fff;outline-offset:3px}
  .spd-art svg{width:100%;height:auto;display:block;filter:drop-shadow(0 10px 16px rgba(0,0,0,.35))}
  .spd-div{align-self:stretch;background:linear-gradient(180deg,transparent,rgba(255,255,255,.45),transparent);margin:.6rem 0}
  .spd-mt{display:flex;flex-direction:column;gap:.55rem;min-width:0}
  .spd-mt b{display:flex;gap:.6rem;align-items:flex-start;font-size:clamp(1.15rem,2vw,1.6rem);font-weight:800;line-height:1.2}
  .spd-mt b i{flex:none;font-style:normal;display:inline-flex;width:1.5rem;height:1.5rem;margin-top:.12em;border:2px solid #fff;border-radius:50%;align-items:center;justify-content:center;font-size:1.05rem;font-weight:700;line-height:1}
  .spd-mt small{font-size:1rem;color:#e6ecff;padding-left:2.1rem}
  .spd-go{display:inline-flex;width:52px;height:52px;border-radius:50%;align-items:center;justify-content:center;border:2px solid rgba(255,255,255,.85);background:rgba(255,255,255,.12);box-shadow:0 0 14px rgba(255,255,255,.35)}.spd-go svg{width:26px;height:26px}
  .spd .spx-sec-h h3{color:#fff;font-size:1.2rem}
  .spd .spx-card{background:linear-gradient(160deg,rgba(17,40,110,.85),rgba(9,22,64,.92));border:1.5px solid rgba(96,165,250,.55);border-radius:20px;color:#e2e8f0;box-shadow:0 0 16px -4px rgba(56,189,248,.55),inset 0 0 24px rgba(56,189,248,.08)}
  .spd .spx-card h3{color:#fff}.spd .spx-pct{color:#38d3f5}
  .spd-ptag{align-self:flex-start;font-size:.78rem;font-weight:700;border-radius:99px;padding:.12rem .6rem}.spd-p-test{background:rgba(56,189,248,.16);color:#7dd3fc;border:1px solid rgba(56,189,248,.45)}.spd-p-exam{background:rgba(167,139,250,.16);color:#d8b4fe;border:1px solid rgba(167,139,250,.5)}
  .spd .spx-bar{background:rgba(255,255,255,.12)}.spd .spx-bar i{background:linear-gradient(90deg,#38bdf8,#22c55e)}
  .spd .spx-chips span{background:rgba(255,255,255,.08);color:#dbe4f5}
  .spd .spx-btn{background:rgba(255,255,255,.06);border-color:rgba(148,163,184,.35);color:#e2e8f0}.spd .spx-btn:hover{background:rgba(56,189,248,.14);border-color:#38bdf8}
  .spd .spx-pri{background:linear-gradient(135deg,#3b82f6,#1d4ed8);border-color:#60a5fa;color:#fff}
  .spd .spx-del:hover{background:rgba(225,29,72,.18);border-color:#fb7185;color:#fecdd3}
  .spd .spx-warn{color:#fbbf24}
  .spd .spx-now{background:rgba(6,78,59,.35);border-color:#10b981;box-shadow:0 0 16px -6px rgba(16,185,129,.6)}.spd .spx-now.spx-next{background:rgba(8,47,73,.5);border-color:#38bdf8;box-shadow:0 0 16px -6px rgba(56,189,248,.6)}
  .spd .spx-now-h b{color:#fff}.spd .spx-now-h>span:last-child{color:#cbd5e1}
  .spd .spx-pend{background:rgba(120,53,15,.28);border-color:#f59e0b}.spd .spx-pend h3{color:#fde68a}
  .spd .spx-task{background:rgba(10,22,60,.75);border-color:rgba(148,163,184,.28)}
  .spd .spx-tk-top{color:#b8c4dc}.spd .spx-task .spx-subj{color:#fff;background:none;border:0}.spd .spx-when{color:#fbbf24}.spd .spx-chno{background:rgba(56,189,248,.16);color:#7dd3fc}
  .spd .spx-work{color:#e2e8f0}.spd .spx-min{color:#94a3b8}.spd .spx-part{color:#b8c4dc}.spd .spx-part input{background:rgba(255,255,255,.08);color:#fff;border-color:rgba(148,163,184,.4)}
  .spd .spx-chk span{background:transparent;border-color:#7a8bb0}
  .spd .spx-old summary{color:#cbd5e1}
  .spd .spd-card{gap:.55rem;padding:1.15rem 1.15rem 1.1rem;background:linear-gradient(160deg,rgba(18,44,120,.92),rgba(8,20,60,.96));border:1.5px solid rgba(96,165,250,.7);box-shadow:0 0 18px -4px rgba(56,189,248,.65),inset 0 0 26px rgba(56,189,248,.1)}
  .spd .spd-card h3{font-size:1.15rem;font-weight:800;line-height:1.25}
  .spd .spd-card .spx-pct{flex:none;background:linear-gradient(135deg,#0ea5e9,#2563eb);color:#fff;border-radius:99px;padding:.15rem .65rem;font-size:.95rem;box-shadow:0 0 12px rgba(56,189,248,.55)}
  .spd .spd-scope{color:#c7d6f5;font-size:.9rem;margin:0}
  .spd .spd-meta{display:flex;flex-direction:column;gap:.25rem;margin:0;color:#9fd4ff;font-size:.92rem;font-weight:600}.spd-meta span{display:flex;align-items:center;gap:.45rem}.spd-meta i{font-style:normal;width:1.2rem;text-align:center}
  .spd-prog{display:flex;align-items:center;gap:.6rem}.spd-prog .spx-bar{flex:1;height:10px;background:rgba(255,255,255,.14);box-shadow:inset 0 1px 2px rgba(0,0,0,.4)}.spd-prog .spx-bar i{background:linear-gradient(90deg,#22d3ee,#3b82f6,#a855f7);box-shadow:0 0 8px rgba(34,211,238,.7)}.spd-prog b{flex:none;font-size:.85rem;color:#e0f2fe}
  .spd .spd-chips{display:grid;grid-template-columns:repeat(auto-fill,minmax(118px,1fr));gap:.4rem}
  .spd .spd-chips span{display:flex;align-items:center;gap:.35rem;min-width:0;background:rgba(56,189,248,.1);border:1px solid rgba(125,211,252,.28);border-radius:10px;padding:.3rem .5rem;font-size:.8rem;color:#e2e8f0}
  .spd-chips i{font-style:normal}.spd-chips em{font-style:normal;flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:#b8c9e8}.spd-chips b{color:#fff;font-weight:800}
  .spd .spd-warn{align-self:flex-start;margin:0;background:rgba(245,158,11,.16);border:1px solid rgba(251,191,36,.6);color:#fcd34d;border-radius:99px;padding:.2rem .7rem;font-size:.82rem}
  .spd .spd-acts2{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:.45rem;margin-top:.35rem}
  .spd .spd-acts2 .spx-btn{justify-content:center;min-height:40px;padding:.45rem .4rem;font-weight:700;color:#fff;background:rgba(255,255,255,.07);border:1px solid rgba(148,163,184,.45);border-radius:11px;white-space:nowrap}
  .spd .spd-acts2 .spx-btn:hover{background:rgba(56,189,248,.18);border-color:#38bdf8}
  .spd .spd-acts2 .spx-pri{background:linear-gradient(135deg,#3b82f6,#1d4ed8);border-color:#60a5fa;box-shadow:0 0 12px -2px rgba(59,130,246,.7)}
  .spd .spd-acts2 .spx-startb{grid-column:span 2;background:linear-gradient(135deg,#06b6d4,#7c3aed);border-color:#a78bfa;box-shadow:0 0 12px -2px rgba(124,58,237,.7)}
  .spd .spd-acts2 .spx-del{background:rgba(225,29,72,.14);border-color:rgba(251,113,133,.7);color:#fecdd3}.spd .spd-acts2 .spx-del:hover{background:rgba(225,29,72,.3)}
  .spd .spd-acts2 .spd-wide{grid-column:span 2}
  .spd-picker{position:fixed;inset:0;z-index:10050;display:flex;align-items:center;justify-content:center;padding:16px;background:rgba(2,6,23,.72);backdrop-filter:blur(4px)}
  .spd-pk-box{width:min(560px,100%);max-height:min(86vh,720px);display:flex;flex-direction:column;background:linear-gradient(160deg,#0d2470,#06123d);border:1.5px solid rgba(96,165,250,.75);border-radius:20px;box-shadow:0 0 24px rgba(56,189,248,.55);color:#e2e8f0;overflow:hidden}
  .spd-pk-h{display:flex;justify-content:space-between;align-items:flex-start;gap:.8rem;padding:1rem 1.1rem .7rem;border-bottom:1px solid rgba(96,165,250,.25)}.spd-pk-h h3{margin:0;color:#fff;font-size:1.2rem}.spd-pk-h p{margin:.2rem 0 0;color:#a9bde0;font-size:.9rem}
  .spd-pk-x{flex:none;width:36px;height:36px;border-radius:50%;border:1px solid rgba(148,163,184,.5);background:rgba(255,255,255,.08);color:#fff;font-size:1rem;cursor:pointer}
  .spd-pk-list{overflow:auto;padding:.7rem;display:flex;flex-direction:column;gap:.45rem}
  .spd-pk-t{display:flex;align-items:center;gap:.7rem;width:100%;text-align:left;font:inherit;color:#fff;cursor:pointer;background:rgba(56,189,248,.08);border:1px solid rgba(125,211,252,.3);border-radius:14px;padding:.6rem .8rem}
  .spd-pk-t:hover,.spd-pk-t:focus-visible{background:rgba(56,189,248,.2);border-color:#38bdf8;outline:none}
  .spd-pk-e{font-size:1.5rem;flex:none}.spd-pk-n{flex:1;min-width:0;display:flex;flex-direction:column}.spd-pk-n b{font-size:1rem}.spd-pk-n small{color:#a9bde0;font-size:.8rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
  .spd-pk-t em{font-style:normal;font-size:.75rem;font-weight:700;color:#7dd3fc;border:1px solid rgba(56,189,248,.5);border-radius:99px;padding:.1rem .5rem;flex:none}.spd-pk-t>i{font-style:normal;font-size:1.4rem;color:#7dd3fc;flex:none}
  /* ---- dark navy wizard (owner's mockup, 2026-11-24) ---- */
  .spwd{padding-bottom:120px}
  .spwd .spwd-hero.spl-hero{grid-template-columns:150px minmax(0,1fr) 230px;padding:.9rem 1.6rem;margin-bottom:.9rem}
  .spd .spwd-hero .spl-ht h2{color:#fff;font-size:clamp(1.6rem,3vw,2.4rem);text-shadow:0 0 18px rgba(56,189,248,.35)}
  .spwd-cap svg{filter:drop-shadow(0 0 14px rgba(56,189,248,.55)) drop-shadow(0 8px 16px rgba(0,0,0,.45))}
  .spwd .spw-steps{gap:.9rem;margin:0 0 1rem}
  .spwd .spw-steps li{position:relative}
  .spwd .spw-steps li+li::before{content:'';position:absolute;right:100%;top:50%;width:.9rem;height:2px;background:rgba(96,165,250,.35)}
  .spwd .spw-steps li span{width:34px;height:34px;background:rgba(8,20,60,.9);color:#9fb6e0;border:2px solid rgba(96,165,250,.55);font-size:.9rem}
  .spwd .spw-steps li.now span{background:linear-gradient(135deg,#3b82f6,#1d4ed8);color:#fff;border-color:#7dd3fc;transform:scale(1.18);box-shadow:0 0 0 4px rgba(56,189,248,.2),0 0 16px rgba(56,189,248,.9)}
  .spwd .spw-steps li.done span{background:rgba(22,163,74,.25);border-color:#4ade80;color:transparent;position:relative}
  .spwd .spw-steps li.done span::after{content:'✓';position:absolute;inset:0;display:grid;place-items:center;color:#4ade80;font-weight:900}
  .spwd .spw-card{max-width:1240px;color:#e2e8f0;background:linear-gradient(160deg,rgba(15,36,105,.94),rgba(8,18,58,.97));border:1.5px solid rgba(110,170,255,.75);border-radius:24px;
    box-shadow:0 0 18px rgba(56,189,248,.45),0 0 60px -12px rgba(139,92,246,.6),inset 0 0 30px rgba(56,189,248,.08)}
  .spwd .spw-band{clip-path:none;background:linear-gradient(90deg,rgba(37,99,235,.22),rgba(124,58,237,.18));border-bottom:1px solid rgba(96,165,250,.3);padding:1rem 1.2rem}
  .spwd .spw-num{width:3.1rem;height:3.1rem;background:radial-gradient(circle at 40% 35%,#1e3a8a,#0b1b4f);color:#fff;border:3px solid #38bdf8;font-size:1.45rem;box-shadow:0 0 14px rgba(56,189,248,.9),inset 0 0 10px rgba(56,189,248,.4)}
  .spwd .spw-bt h3{color:#fff;font-size:1.3rem}.spwd .spw-bt p{color:#67e8f9;opacity:1;font-size:.95rem;font-weight:600}
  .spwd .spw-x{width:2.4rem;height:2.4rem;border-radius:50%;border:1.5px solid rgba(148,163,184,.55);background:rgba(255,255,255,.08);font-size:1.4rem;display:grid;place-items:center;padding:0}
  .spwd .spw-x:hover{border-color:#38bdf8;background:rgba(56,189,248,.18)}
  .spwd .spw-split{grid-template-columns:280px minmax(0,1fr)}
  .spwd .spw-side{background:radial-gradient(circle at 50% 45%,rgba(56,189,248,.2),rgba(6,16,50,.65) 72%);border-right:1px solid rgba(96,165,250,.22);padding:1.6rem 1rem;align-items:center}
  .spwd .spw-side svg{max-width:240px;filter:drop-shadow(0 10px 18px rgba(0,0,0,.45))}
  .spwd .spw-body{padding:1rem 1.3rem 1.2rem}
  .spwd .spw-q,.spwd .spw-lab{color:#fff}.spwd .spw-q{font-size:1.2rem}
  .spwd .spw-hint,.spwd .spx-muted,.spwd .spx-rl-h{color:#a9bde0}
  .spwd select,.spwd input[type=date],.spwd input[type=text],.spwd input[type=number]{background:rgba(6,16,50,.85);color:#fff;border:1.5px solid rgba(125,211,252,.45);border-radius:14px;color-scheme:dark}
  .spwd select:focus,.spwd input:focus{outline:none;border-color:#38bdf8;box-shadow:0 0 0 3px rgba(56,189,248,.25)}
  .spwd select option{background:#0b1a4a;color:#fff}
  .spwd .spw-pill{background:linear-gradient(135deg,#3b82f6,#1d4ed8);border:1.5px solid #60a5fa;color:#fff;box-shadow:0 0 14px -2px rgba(59,130,246,.8)}
  .spwd .spw-pill-w{background:transparent;border:1.5px solid rgba(148,163,184,.6);color:#e2e8f0;box-shadow:none}
  .spwd .spw-subjs{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:.55rem;max-height:none;overflow:visible}
  .spwd .spw-subj{background:rgba(255,255,255,.05);border:1px solid rgba(125,211,252,.28);border-radius:14px;min-width:0}
  .spwd .spw-subj:hover{border-color:rgba(56,189,248,.6)}
  .spwd .spw-subj.open{grid-column:1/-1;border-color:#38bdf8;box-shadow:0 0 14px -4px rgba(56,189,248,.7)}
  .spwd .spw-srow{padding:.55rem .65rem;gap:.5rem}
  .spwd .spw-sname{color:#fff;font-size:.95rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
  .spwd .spw-scount{color:#9fd4ff;font-size:.78rem}.spwd .spw-scount i{color:#7dd3fc}
  .spwd .spx-chk span{background:transparent;border-color:#7a8bb0}
  .spwd .spx-chk input:checked+span{background:#16a34a;border-color:#22c55e;box-shadow:0 0 8px rgba(34,197,94,.6)}
  .spwd .spx-chk input:indeterminate+span{background:rgba(56,189,248,.35);border-color:#38bdf8}
  .spwd .spw-subj .spx-chs{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:.3rem .9rem;padding:.5rem .8rem .7rem;border-top:1px solid rgba(96,165,250,.25)}
  .spwd .spx-ch{color:#e2e8f0;padding:.3rem .2rem;border-radius:8px}.spwd .spx-ch:hover{background:rgba(56,189,248,.1)}
  .spwd .spx-ch{flex-wrap:wrap;align-items:flex-start}.spwd .spx-ch input{accent-color:#22c55e;margin-top:.2rem}.spwd .spx-chname{white-space:normal;min-width:0}.spwd .spx-ch .spx-chc{flex-basis:100%;padding-left:3.3rem;white-space:normal}
  .spwd .spx-chno{background:rgba(56,189,248,.16);color:#7dd3fc}.spwd .spx-chc{color:#94a3c8}
  .spwd .spw-more{border:1px dashed rgba(125,211,252,.4);background:rgba(255,255,255,.03)}.spwd .spw-more summary{color:#fff}.spwd .spw-more summary span{color:#a9bde0}
  .spwd .spx-cat span{background:rgba(255,255,255,.05);border-color:rgba(125,211,252,.3);color:#e2e8f0}.spwd .spx-cat small{color:#94a3c8}.spwd .spx-cat b{color:#7dd3fc}
  .spwd .spx-cat input:checked+span{background:rgba(56,189,248,.16);border-color:#38bdf8;box-shadow:0 0 10px -3px rgba(56,189,248,.8)}
  .spwd .spw-dates label{color:#fff}
  .spwd .spx-chipb,.spwd .spw-presets .spx-chipb{background:rgba(255,255,255,.05);border:1.5px solid rgba(125,211,252,.35);color:#e2e8f0}
  .spwd .spx-chipb.on,.spwd .spw-presets .spx-chipb.on{background:linear-gradient(135deg,#3b82f6,#1d4ed8);border-color:#7dd3fc;color:#fff;box-shadow:0 0 12px -2px rgba(59,130,246,.8)}
  .spwd .spw-days .spx-pill span,.spwd .spx-pill span{background:rgba(99,102,241,.16);border:1.5px solid rgba(165,180,252,.4);color:#c7d2fe}
  .spwd .spw-days .spx-pill input:checked+span,.spwd .spx-pill input:checked+span{background:linear-gradient(135deg,#6366f1,#4338ca);border-color:#a5b4fc;color:#fff;box-shadow:0 0 10px -2px rgba(99,102,241,.8)}
  .spwd .spx-month{background:rgba(6,16,50,.7);border-color:rgba(96,165,250,.3)}.spwd .spx-month-h{color:#fff}.spwd .spx-month-g i{color:#94a3c8}
  .spwd .spx-month-g span,.spwd .spx-month-g button{color:#cbd5e1}.spwd .spx-c-out{color:#475569}
  .spwd .spx-month-g .spx-c-off{background:rgba(255,255,255,.05);color:#94a3c8}.spwd .spx-month-g .spx-c-study{background:#2563eb;color:#fff}
  .spwd .spx-lg.spx-c-off::before{background:rgba(255,255,255,.1);border-color:#475569}.spwd .spx-cal-legend{color:#cbd5e1}
  .spwd .spw-slot>span{color:#cbd5e1}.spwd .spw-slot small{color:#9fd4ff;flex:none;width:4.6rem}.spwd .spw-slot .spx-x{flex:none}
  .spwd .spx-x{color:#fca5a5}
  .spwd .spw-add{background:rgba(255,255,255,.05);border:1.5px dashed rgba(125,211,252,.55);color:#e0f2fe}
  .spwd .spw-tip{background:rgba(22,163,74,.12);border-color:rgba(74,222,128,.45)}.spwd .spw-tip p{color:#bbf7d0}
  .spwd .spw-name span{color:#4ade80}
  .spwd .spw-check{color:#e2e8f0}
  .spwd .spw-sum{background:rgba(56,189,248,.08);border:1.5px solid rgba(125,211,252,.45);box-shadow:inset 0 0 20px rgba(56,189,248,.08)}
  .spwd .spw-sum-h{color:#fff}.spwd .spw-sum-n{color:#9fd4ff}.spwd .spw-sum-n b{color:#fff}.spwd .spw-more-n,.spwd .spw-det{color:#7dd3fc}
  .spwd .spw-detail{background:rgba(6,16,50,.75);color:#e2e8f0}.spwd .spx-pv-list em{color:#94a3c8}.spwd .spx-pv-row{border-color:rgba(148,163,184,.3)}
  .spwd .spx-tight{background:rgba(225,29,72,.18);color:#fecdd3}.spwd .spx-easy{background:rgba(14,165,233,.16);color:#bae6fd}.spwd .spx-okfit{background:rgba(22,163,74,.16);color:#bbf7d0}
  .spwd .spw-err{color:#fda4af}
  .spwd .spw-big{color:#fff}.spwd .spw-lead{color:#c7d6f5}
  .spwd .spw-made{background:rgba(22,163,74,.12);border-color:rgba(74,222,128,.45);color:#e2e8f0}
  .spwd .spw-side-6{background:radial-gradient(circle at 50% 45%,rgba(34,197,94,.22),rgba(6,16,50,.65) 72%)}
  .spwd .spwd-bar{position:fixed;left:0;right:0;bottom:0;z-index:900;display:flex;justify-content:center;gap:.8rem;margin:0;
    padding:.9rem 1rem calc(.9rem + env(safe-area-inset-bottom,0px));background:linear-gradient(180deg,rgba(5,13,43,0),rgba(5,13,43,.94) 38%);pointer-events:none}
  .spwd .spwd-bar>*{pointer-events:auto}
  html.sbm-tabbar .spwd .spwd-bar{bottom:calc(68px + env(safe-area-inset-bottom,0px));padding-bottom:.7rem}
  html.sbapp .spwd .spwd-bar{bottom:0}
  .spwd .spw-backb{background:rgba(10,24,70,.92);border:1.5px solid rgba(148,163,184,.55);color:#fff;box-shadow:0 0 12px -4px rgba(56,189,248,.5)}
  .spwd .spw-backb i{background:rgba(255,255,255,.1);color:#fff}
  .spwd .spw-nextb{min-width:220px;justify-content:center;background:linear-gradient(135deg,#3b82f6,#1d4ed8);border:1.5px solid #7dd3fc;box-shadow:0 0 20px rgba(59,130,246,.85),inset 0 -3px 0 rgba(0,0,0,.2);font-size:1.12rem}
  .spwd .spw-nextb i{color:#1d4ed8}
  .spwd .spw-create{background:linear-gradient(135deg,#fb923c,#ea580c);border-color:#fdba74;box-shadow:0 0 20px rgba(249,115,22,.8),inset 0 -3px 0 rgba(0,0,0,.2)}
  @media (max-width:1100px){.spwd .spw-subjs{grid-template-columns:repeat(2,minmax(0,1fr))}}
  @media (max-width:980px){.spwd .spw-split{grid-template-columns:1fr}.spwd .spw-side{border-right:0;border-bottom:1px solid rgba(96,165,250,.2);padding:.8rem}.spwd .spw-side svg{max-height:120px}
    .spwd .spwd-hero.spl-hero{grid-template-columns:110px minmax(0,1fr)}.spwd .spwd-hero .spl-hand{display:none}}
  @media (max-width:640px){.spwd .spwd-hero.spl-hero{grid-template-columns:64px minmax(0,1fr);padding:.75rem}.spd .spwd-hero .spl-ht h2{font-size:1.35rem}.spwd .spwd-hero .spl-ht p{display:block;font-size:.84rem}
    .spwd .spw-steps{gap:.55rem}.spwd .spw-steps li+li::before{width:.55rem}.spwd .spw-steps li span{width:30px;height:30px}
    .spwd .spw-subjs{grid-template-columns:1fr}.spwd .spw-subj .spx-chs{grid-template-columns:1fr;padding-left:.6rem}.spwd .spw-body{padding:.8rem .8rem 1rem}
    .spwd .spw-band{padding:.8rem}.spwd .spw-num{width:2.6rem;height:2.6rem;font-size:1.2rem}.spwd .spw-bt h3{font-size:1.1rem}.spwd .spw-bt p{font-size:.84rem}
    .spwd .spw-row select{flex:1 1 100%}.spwd .spw-row .spw-pill{flex:1 1 0}
    .spwd .spw-nextb{min-width:0;flex:1}.spwd .spw-backb{flex:none}.spwd .spw-side-4,.spwd .spw-side-5{display:none}}
  @media (min-width:420px) and (max-width:640px){.spwd .spw-subjs{grid-template-columns:repeat(2,minmax(0,1fr))}}
  .spd-foot{position:relative;display:flex;justify-content:space-between;align-items:flex-end;gap:1rem;margin:1.4rem 0 0;padding:1.2rem 2rem .4rem;min-height:170px;
    background:radial-gradient(70% 90px at 30% 100%,rgba(37,99,235,.55),transparent 75%),radial-gradient(40% 60px at 90% 100%,rgba(56,189,248,.35),transparent 75%)}
  .spd-foot::before{content:'';position:absolute;left:0;right:0;bottom:0;height:70px;background:linear-gradient(180deg,rgba(29,78,216,0),rgba(29,78,216,.35));clip-path:ellipse(75% 100% at 40% 100%);pointer-events:none}
  .spd-fl{position:relative;display:flex;align-items:flex-end;gap:0}.spd-plant svg{width:70px;height:auto;display:block;margin-right:-14px}.spd-fbooks svg{width:240px;height:auto;display:block}
  .spd-fr{position:relative;display:flex;align-items:flex-start;gap:.4rem;margin-bottom:1.2rem}.spd-fr .spl-hand{font-size:1.35rem}.spd-fr .spl-hand svg{width:170px}
  .spd-plane svg{width:150px;height:auto;display:block;margin-top:-1.4rem}
  @media (max-width:980px){.spd-makes{gap:1rem;margin:0 0 1.4rem}.spd-make{grid-template-columns:86px 2px minmax(0,1fr) 46px;padding:1.1rem;min-height:140px;gap:.8rem}.spd-go{width:44px;height:44px}
    .spd-mt small{font-size:.88rem;padding-left:0}.spd-mt b{font-size:1.12rem}.spd-acts.spl-acts{grid-template-columns:auto minmax(0,1fr)}.spd .spl-info{grid-column:auto}}
  @media (max-width:900px){.spd-makes{grid-template-columns:1fr}.spd-hero .spl-hand{font-size:1.05rem}}
  @media (max-width:760px){.spd-acts.spl-acts{grid-template-columns:1fr}.spd-fbooks svg{width:170px}.spd-plane svg{width:110px}.spd-fr .spl-hand{font-size:1.05rem}.spd-fr .spl-hand svg{width:130px}}
  @media (max-width:640px){.spd-hero.spl-hero{padding:.9rem;grid-template-columns:70px minmax(0,1fr)}.spd-hero .spl-ht p.spd-sub{font-size:.9rem}.spd-hero .spl-ht p.spd-tag{font-size:.8rem}
    .spd-make{grid-template-columns:72px minmax(0,1fr) 40px;padding:1rem .9rem;min-height:0;border-radius:18px}.spd-div{display:none}.spd-go{width:40px;height:40px}.spd-go svg{width:20px;height:20px}
    .spd-mt b{font-size:1.05rem;gap:.45rem}.spd-mt b i{width:1.25rem;height:1.25rem;font-size:.9rem}.spd-mt small{font-size:.82rem}
    .spd-foot{margin:1rem 0 0;padding:1rem .4rem .3rem;min-height:120px}.spd-plant svg{width:44px}.spd-fbooks svg{width:120px}.spd-fr{flex-direction:column;align-items:flex-end;margin-bottom:.6rem}.spd-fr .spl-hand{display:block;font-size:.95rem}.spd-fr .spl-hand svg{width:110px}.spd-plane{order:-1}.spd-plane svg{width:90px;margin:0}}
  `;
  function addCss() { if (document.getElementById('spx-css')) return; const s = document.createElement('style'); s.id = 'spx-css'; s.textContent = CSS; document.head.appendChild(s); }

  // ---------- start ----------
  plans = loadLocal();
  SBHooks.replace('renderStudyPlan', function () { view = {mode: 'list'}; render(); });
  function start() {
    addCss();
    setInterval(tick, 30000);
    setTimeout(tick, 2500);
    // missed work reminder once a day
    try {
      const k = 'sb_study_pending_' + today();
      const pend = plans.filter(p => p.end >= today()).reduce((a, p) => a + pendingFromEarlier(p).length, 0);
      if (pend && !window.SB_BACKGROUND_READ && !localStorage.getItem(k)) {
        localStorage.setItem(k, '1');
        setTimeout(() => { const p = plans.find(x => pendingFromEarlier(x).length); if (p) { const x = pendingFromEarlier(p)[0];
          banner(p, x.s, x.k, `You have ${pend} unfinished task${pend > 1 ? 's' : ''} from earlier`, 'Start with: ' + (taskText(p, x.k).subj + ' — ' + taskText(p, x.k).work)); } }, 4000);
      }
    } catch (e) { /* storage blocked */ }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();

  window._sbTextbookStartStudy = id => startStudy(typeof id === 'string' ? plans.find(x => x.id === id) : id);
  window.SBStudyPlan = Object.assign(window.SBStudyPlan || {}, {
    stats: planStats, pending: pendingFromEarlier, reset: resetPlan, scope: scopeLabel, plans: () => plans, reminders, createPlan, replan, render, open: openPlan, go, print: printPlan, tick, persist, removePlan, add: p => { plans.push(p); persist(p); },
    startStudy: window._sbTextbookStartStudy,
    setAppTestPlans
  });
})();
