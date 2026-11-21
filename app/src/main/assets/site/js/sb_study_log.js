/* sb_study_log.js — the numbers of Home > My Stats, from what the student really did (owner, 2026-11-03: "these statistics are fixed and static").
 *
 * Before, My Stats started from made-up values (148 questions, 126 right, a 5-day streak, 45 minutes, a made-up week) and only the question counts
 * ever moved. Now a log on this device keeps, per calendar day: questions answered, right, wrong, and active study time. Every number is worked out
 * from it: totals, accuracy, the streak (days in a row with questions or 5 minutes of study, up to today or yesterday), today's minutes, the last
 * 7 days and today's goal.
 *   Study time: 15-second steps while the page is visible and the student clicked, typed, scrolled or touched in the last 2 minutes.
 *   Answers come from every question screen: the old quiz screens (recordQuestionAnswer in js/app.js), the book MCQs (js/sb_mcq.js), the Study Plan
 *   check (js/sb_mastery.js), Tests Prep practice (js/test_prep.js) and the Board chapter window (js/sb_bise_sheet.js).
 *   The old store (tuition_hub_study_stats) had the made-up start inside it: only what was added on top of it is carried over, as earlier answers.
 * Public: window.SBStudyLog = {answer(ok), stats(), reset(), on(fn)}; module.exports in Node. */
(function (root, factory) {
  const api = factory(root);
  if (typeof module === 'object' && module.exports) module.exports = api;
  if (root && root.document) { root.SBStudyLog = api.create(root); root.SBStudyLog.start(); }
})(typeof window !== 'undefined' ? window : null, function () {
  'use strict';
  const KEY = 'sbStudyLog:v1', OLD = 'tuition_hub_study_stats';
  const OLD_START = {q: 148, c: 126, w: 22};               // the made-up start of the old store
  const GOAL = 20, STEP = 15000, IDLE = 120000, STREAK_MS = 5 * 60000, KEEP_DAYS = 400;
  const DAY = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const pad = n => (n < 10 ? '0' : '') + n;
  const dayKey = d => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());

  function create(win, opts) {
    opts = opts || {};
    const now = opts.now || (() => new Date());
    let ls = null;
    try { ls = opts.storage !== undefined ? opts.storage : win && win.localStorage; } catch (e) { ls = null; }
    const listeners = [];
    let mem = null;

    function load() {
      if (mem) return mem;
      let d = null;
      try { d = JSON.parse((ls && ls.getItem(KEY)) || 'null'); } catch (e) { d = null; }
      if (!d || typeof d !== 'object' || !d.days) {
        d = {days: {}, before: {q: 0, c: 0, w: 0}};
        try {                                                  // carry over only the real part of the old store
          const o = JSON.parse((ls && ls.getItem(OLD)) || 'null');
          if (o && typeof o.studiedQuestions === 'number') {
            d.before = {q: Math.max(0, o.studiedQuestions - OLD_START.q), c: Math.max(0, (o.correctAnswers || 0) - OLD_START.c), w: Math.max(0, (o.incorrectAnswers || 0) - OLD_START.w)};
            d.before.q = Math.max(d.before.q, d.before.c + d.before.w);
          }
        } catch (e) { /* nothing to carry over */ }
      }
      mem = d;
      return d;
    }
    function save() {
      const d = load();
      const keys = Object.keys(d.days).sort();
      if (keys.length > KEEP_DAYS) keys.slice(0, keys.length - KEEP_DAYS).forEach(k => {      // old days fold into the totals
        const x = d.days[k]; d.before.q += x.q || 0; d.before.c += x.c || 0; d.before.w += x.w || 0; delete d.days[k];
      });
      try { if (ls) ls.setItem(KEY, JSON.stringify(d)); } catch (e) { /* storage full or blocked: the numbers last this visit */ }
      listeners.forEach(fn => { try { fn(); } catch (e) { /* a listener must not break the others */ } });
    }
    const today = () => { const d = load(), k = dayKey(now()); return d.days[k] || (d.days[k] = {q: 0, c: 0, w: 0, ms: 0}); };

    function answer(ok) {
      if (ok !== true && ok !== false) return;
      const t = today();
      t.q++; if (ok) t.c++; else t.w++;
      save();
    }
    function addTime(ms) { if (ms > 0) { today().ms += ms; save(); } }

    function stats() {
      const d = load(), n = now();
      const tot = {q: d.before.q, c: d.before.c, w: d.before.w};
      Object.keys(d.days).forEach(k => { const x = d.days[k]; tot.q += x.q || 0; tot.c += x.c || 0; tot.w += x.w || 0; });
      const at = off => { const x = new Date(n.getFullYear(), n.getMonth(), n.getDate() - off); return {x, rec: d.days[dayKey(x)] || null}; };
      const studied = r => !!r && ((r.q || 0) > 0 || (r.ms || 0) >= STREAK_MS);
      let streak = 0, off = studied(at(0).rec) ? 0 : 1;        // today not studied yet: the streak up to yesterday still counts
      while (off < 3700 && studied(at(off).rec)) { streak++; off++; }
      const t = at(0).rec || {q: 0, c: 0, w: 0, ms: 0};
      const weekly = [];
      for (let i = 6; i >= 0; i--) { const a = at(i); weekly.push({day: DAY[a.x.getDay()], date: dayKey(a.x), questions: a.rec ? a.rec.q || 0 : 0, minutes: a.rec ? Math.round((a.rec.ms || 0) / 60000) : 0, active: i === 0}); }
      return {
        studiedQuestions: tot.q, correctAnswers: tot.c, incorrectAnswers: tot.w,
        accuracyRate: tot.c + tot.w > 0 ? ((tot.c / (tot.c + tot.w)) * 100).toFixed(1) : '0.0',
        streak, todayMinutes: Math.round((t.ms || 0) / 60000), todayQuestions: t.q || 0, dailyGoal: GOAL, weeklyActivity: weekly
      };
    }
    function reset() { mem = {days: {}, before: {q: 0, c: 0, w: 0}}; try { if (ls) ls.removeItem(OLD); } catch (e) { /* fine */ } save(); }
    const on = fn => listeners.push(fn);

    // active study time: a step counts when the page is visible and the student did something within the last 2 minutes
    function start() {
      if (!win || !win.document) return;
      let last = 0;
      const touch = () => { last = Date.now(); };
      ['pointerdown', 'keydown', 'wheel', 'touchstart', 'scroll'].forEach(t => win.addEventListener(t, touch, {passive: true, capture: true}));
      win.setInterval(() => {
        if (win.document.visibilityState !== 'visible' || Date.now() - last > IDLE) return;
        addTime(STEP);
        const el = win.document.getElementById('statTimeVal');           // Home > My Stats on screen: today's minutes move with the clock
        if (el && el.firstChild) el.firstChild.textContent = stats().todayMinutes + ' ';
      }, STEP);
    }
    return {answer, addTime, stats, reset, on, start, _data: load};
  }
  return {create};
});
