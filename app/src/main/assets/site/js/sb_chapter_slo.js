/* sb_chapter_slo.js — the "🎯 Board SLO Based & MCQs, SQs, LQs" tab of every chapter (owner fix #35).
 *
 *  Every chapter of every subject (Classes 1–12, government and Munawar books) gets the same tab as Class 12
 *  Mathematics: MCQs / Short Questions / Long Questions sub-tabs, each drawn as a printed book page (owner, 2026-11-03: page
 *  view, the book's format, an Ans that opens the answer under its question); MCQs keep the interactive A–D boxes of
 *  js/sb_mcq.js (Correct/Wrong alert) on the page.
 *  The questions are conceptual: written by hand from the chapter's own text, one set per chapter, to check that
 *  every topic of the chapter has been understood (they are not copies of the textbook exercise).
 *
 *  Data: one plain file per class and subject, js/chapter_slo/<class>_<subject>.js, defining
 *      var CHAPTER_SLO_CLS12_BIO = { "15": { m: [[question, [A, B, C, D], correctIndex, why], …],
 *                                            s: [[question, answer], …], l: [[question, answer], …] }, … };
 *  keyed by the chapter's number as the book prints it. Answers may hold simple HTML (<p>, <ul>, <ol>, <b>).
 *  A chapter without a set keeps whatever the tab showed before (and js/sb_structure.js hides an empty tab).
 *
 *  Load order: this file sits before js/sb_structure.js, so the planner (which renders every tab once to hide the
 *  empty ones) sees these questions. The tab button itself is added, where a chapter view has none, by a second
 *  wrapper registered once every script has run, so it is the outermost one and runs before the planner. */
(function () {
  'use strict';
  if (window.SBChapterSLO || typeof SBHooks === 'undefined' || typeof window.switchSubjectTab !== 'function') return;

  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  // answers are hand-written HTML from our own data files: keep the few tags they use, escape everything else
  const rich = v => esc(v).replace(/&lt;(\/?)(p|ul|ol|li|b|i|strong|em|br|sub|sup)&gt;/g, '<$1$2>');
  const LABEL = '🎯 Board SLO Based & MCQs, SQs, LQs';

  // the subject key used by the chapter view → the name part of the data global (same name where omitted)
  const ALIAS = {};
  function bankFor(classId, subjKey, ch, chIdx) {
    if (!classId || !subjKey || !ch) return null;
    // Class 11 chapters are drawn under the internal alias 'cls11v' (js/class11_study_views.js); their data is CHAPTER_SLO_CLS11_*
    const cls = classId === 'cls11v' ? 'cls11' : classId;
    const name = 'CHAPTER_SLO_' + String(cls).toUpperCase() + '_' + String(ALIAS[subjKey] || subjKey).toUpperCase().replace(/[^A-Z0-9]/g, '_');
    let all = null;
    try { all = window[name]; } catch (e) { all = null; }
    if (!all || typeof all !== 'object') return null;
    const num = ch.number != null ? ch.number : ch.num != null ? ch.num : chIdx + 1;
    const set = all[String(num)];
    if (!set) return null;
    const m = set.m || [], s = set.s || [], l = set.l || [];
    return m.length + s.length + l.length ? {m, s, l, total: m.length + s.length + l.length} : null;
  }
  const currentChapter = (subjKey, chIdx, classId) => {
    const list = typeof getSubjectChapterList === 'function' ? getSubjectChapterList(subjKey, classId) || [] : [];
    return list[chIdx] || list[0] || null;
  };

  const urduish = t => /[؀-ۿ]/.test(String(t).replace(/<[^>]+>/g, '').slice(0, 40));
  // Short and Long Questions are a printed page, not cards (owner fix #36: "keep everything except the MCQs in page view, in the
  // book's format"): the exercise-page look of js/class12_study_views.js (c12x-*), numbered questions, a green Ans that opens the
  // answer under its question. The base look is styled here, so every class has it; Class 12 subjects add their own colours.
  function textItem(item, i, kind) {
    const [q, answer] = item;
    const rtl = urduish(q);
    const ans = /^\s*</.test(answer) ? rich(answer) : `<p>${rich(answer)}</p>`;
    const no = rtl ? String(i + 1).replace(/\d/g, d => '۰۱۲۳۴۵۶۷۸۹'[d]) : String(i + 1);
    return `<li class="c12x-item" id="sb-cslo-${kind}-${i}"${rtl ? ' dir="rtl"' : ''}><span class="c12x-no">${no}.</span><div class="c12x-body">
      <div class="c12x-q">${esc(q)}<button type="button" class="c12x-ans" aria-expanded="false" title="Show the answer" onclick="sbChapterSloAns(this)">${rtl ? 'جواب' : 'Ans'}</button></div>
      <div class="c12x-a" hidden>${ans}</div></div></li>`;
  }
  // an MCQ on the page: its stem, the interactive A–D boxes (js/sb_mcq.js: Correct / Wrong alert) and an Ans with the right option and why
  // The hand-written sets put the right option first (correctIndex 0): show the options in a fixed order mixed by the question's
  // own text, so the answer is not always (A) and the same question always shows the same order. "None of these" / "All of these"
  // style options keep their place.
  const PIN = /^\s*(none of|all of|both of|both|neither|هېڅ|ټول|دواړه|کوئی نہیں|کوئی بھی نہیں|یہ سب|سب|دونوں|تمام|مذکورہ|لا شيء|كل ما)(?=\s|$|[،,.؟])/i;
  function mixed(q, options, correct) {
    if (!Array.isArray(options) || options.length < 2 || !(correct >= 0 && correct < options.length)) return {options, correct};
    let h = 2166136261;
    for (const c of String(q)) { h ^= c.codePointAt(0); h = Math.imul(h, 16777619) >>> 0; }
    const rand = () => { h ^= h << 13; h >>>= 0; h ^= h >>> 17; h ^= h << 5; h >>>= 0; return h / 4294967296; };
    const free = options.map((o, k) => k).filter(k => !PIN.test(String(options[k])));
    const order = options.map((o, k) => k);
    const pool = free.slice();
    for (let k = pool.length - 1; k > 0; k--) { const j = Math.floor(rand() * (k + 1)); [pool[k], pool[j]] = [pool[j], pool[k]]; }
    free.forEach((slot, n) => { order[slot] = pool[n]; });
    return {options: order.map(k => options[k]), correct: order.indexOf(correct)};
  }
  function mcqItem(item, i) {
    const [q, options0, correct0, why] = item;
    const {options, correct} = mixed(q, options0, correct0);
    const rtl = urduish(q);
    const L = rtl ? ['الف', 'ب', 'ج', 'د'] : ['A', 'B', 'C', 'D'];
    const widget = window.SBMcq && window.SBMcq.html
      ? window.SBMcq.html({stem: '', options: options.map(esc), correct, explain: why ? rich(why) : ''})
      : `<ol class="sb-cslo-opts">${options.map((o, k) => `<li>(${L[k]}) ${esc(o)}</li>`).join('')}</ol>`;
    const no = rtl ? String(i + 1).replace(/\d/g, d => '۰۱۲۳۴۵۶۷۸۹'[d]) : String(i + 1);
    return `<li class="c12x-item" id="sb-cslo-m-${i}"${rtl ? ' dir="rtl"' : ''}><span class="c12x-no">${no}.</span><div class="c12x-body">
      <div class="c12x-q">${esc(q)}<button type="button" class="c12x-ans" aria-expanded="false" title="Show the answer" onclick="sbChapterSloAns(this)">${rtl ? 'جواب' : 'Ans'}</button></div>
      <div class="sb-cslo-mcq">${widget}</div>
      <div class="c12x-a" hidden><p><b>${rtl ? 'درست جواب' : 'Correct answer'}: (${L[correct]}) ${esc(options[correct])}</b></p>${why ? rich(why) : ''}</div></div></li>`;
  }
  const THEME = k => /phys/.test(k) ? 'phys' : /chem/.test(k) ? 'chem' : /bio/.test(k) ? 'bio' : String(k || '');
  function page(bank, cat, ctx) {
    const head = {m: 'Multiple Choice Questions', s: 'Short Questions', l: 'Long Questions'}[cat];
    const rtl = bank[cat].length && urduish(bank[cat][0][0]);
    const intro = {m: 'Choose the correct option.', s: 'Write short answers to the following questions.', l: 'Answer the following questions in detail.'}[cat];
    const introUr = {m: 'درست جواب کا انتخاب کریں۔', s: 'مندرجہ ذیل سوالات کے مختصر جوابات لکھیں۔', l: 'مندرجہ ذیل سوالات کے تفصیلی جوابات لکھیں۔'}[cat];
    const headUr = {m: 'کثیر الانتخابی سوالات', s: 'مختصر سوالات', l: 'تفصیلی سوالات'}[cat];
    return sheet({subject: THEME(ctx.subjKey), rtl, title: ctx.title, band: rtl ? 'بورڈ ایس ایل او سوالات' : 'BOARD SLO QUESTIONS', unit: ctx.unit,
      head: rtl ? headUr : head, intro: rtl ? introUr : intro,
      items: bank[cat].map((item, i) => cat === 'm' ? mcqItem(item, i) : textItem(item, i, cat))});
  }
  // The question page, as two facing pages on a wide screen (owner, 2026-11-04: "keep the Board SLO Based & MCQs, SQs, LQs in two page view
  // design"): the band runs across both, the questions fill the first page and go on over the second (an Urdu book starts on the right).
  // A narrow screen and the app keep one page. Also used by the Exercise tabs (js/sb_book_spread.js) and the Mathematics readers.
  // o = {subject, rtl, title, band, unit, head, intro, items: [<li> html], list?: false for items that are whole blocks, not list items}
  const twoUp = () => !document.documentElement.classList.contains('sbapp') && !!window.matchMedia && window.matchMedia('(min-width:1000px)').matches;
  function sheet(o) {
    const items = o.items || [];
    const wrapList = part => o.list === false ? part.join('') : `<ol class="c12x-list">${part.join('')}</ol>`;
    const top = `${o.head ? `<h4 class="c12x-h">${esc(o.head)}</h4>` : ''}${o.intro ? `<p class="sb-cslo-intro">${esc(o.intro)}</p>` : ''}`;
    const band = `<header class="c12x-band"><span class="c12x-unit">${esc(o.title || '')}</span><span class="c12x-title">${esc(o.band || '')}</span><span class="c12x-chap">${esc(o.unit || '')}</span></header>`;
    const open = two => `<section class="c12x-page sb-cslo-page${two ? ' sb-cslo-two' : ''}" data-subject="${esc(o.subject || '')}"${o.rtl ? ' dir="rtl"' : ''}>`;
    if (!twoUp() || items.length < 2) return open(false) + band + `<div class="c12x-sheet">${top}${wrapList(items)}</div></section>`;
    // split where half the text has been used, so the two pages come out about the same length
    const len = items.map(h => String(h).replace(/<[^>]+>/g, '').length + 80);
    const total = len.reduce((a, b) => a + b, 0);
    let cut = 0, run = 0;
    while (cut < items.length - 1 && run + len[cut] / 2 < total / 2) run += len[cut++];
    cut = Math.max(1, cut);
    const more = o.rtl ? '(جاری ہے)' : '(continued)';
    return open(true) + band + `<div class="sb-cslo-pages">
      <div class="c12x-sheet sb-cslo-p1">${top}${wrapList(items.slice(0, cut))}</div>
      <div class="c12x-sheet sb-cslo-p2"><p class="sb-cslo-more">${more}</p>${wrapList(items.slice(cut))}</div></div></section>`;
  }
  window.sbChapterSloAns = function (btn) {
    const box = btn.closest('.c12x-body').querySelector('.c12x-a');
    if (!box) return;
    box.hidden = !box.hidden;
    btn.classList.toggle('on', !box.hidden);
    btn.setAttribute('aria-expanded', String(!box.hidden));
    if (!box.hidden && !box._typeset && typeof typesetChapterMath === 'function') { box._typeset = true; try { typesetChapterMath(box); } catch (e) { /* optional */ } }
  };
  const CSS = `.sb-cslo-page{max-width:900px;margin:.6rem auto 1.5rem;background:#fff;border-radius:6px;box-shadow:0 8px 24px rgba(15,23,42,.18),0 0 0 1px #cbd5e1;overflow:hidden;font-family:'Times New Roman',Georgia,'Noto Serif',serif;color:#111827}
.sb-cslo-page .c12x-band{display:flex;align-items:flex-end;justify-content:space-between;gap:.6rem;padding:.9rem 1.6rem .55rem;background:linear-gradient(90deg,#f6a6a0,#fde8c8 45%,#f9d0c4);border-bottom:3px solid #b45309}
.sb-cslo-page .c12x-unit,.sb-cslo-page .c12x-chap{font:700 1.05rem Arial,'Segoe UI',sans-serif;color:#9f1239}
.sb-cslo-page .c12x-title{font:900 1.5rem Arial,'Segoe UI',sans-serif;letter-spacing:.04em;color:#1f2937;text-align:center}
.sb-cslo-page .c12x-sheet{padding:1rem 2.2rem 1.4rem;font-size:1.12rem;line-height:1.55}
.sb-cslo-page .c12x-h{margin:.4rem 0 .2rem;color:#b91c1c;font:700 1.2rem 'Times New Roman',Georgia,serif}
.sb-cslo-intro{margin:0 0 .6rem;font-style:italic;color:#374151}
.sb-cslo-page .c12x-list{list-style:none;margin:0;padding:0}
.sb-cslo-page .c12x-item{display:flex;gap:.6rem;margin:.45rem 0}
.sb-cslo-page .c12x-no{flex:0 0 2.2rem;font-weight:700}
.sb-cslo-page .c12x-body{flex:1;min-width:0}
.sb-cslo-page .c12x-ans{display:inline-flex;align-items:center;height:1.55em;margin-inline-start:.45em;padding:0 .6em;border:0;border-radius:999px;background:#16a34a;color:#fff;font:800 .72em Arial,sans-serif;vertical-align:middle;cursor:pointer;box-shadow:0 1px 3px rgba(0,0,0,.2)}
.sb-cslo-page .c12x-ans.on{background:#0f766e}
.sb-cslo-page .c12x-a{margin:.35rem 0 .7rem;padding:.55rem .85rem;border-inline-start:4px solid #16a34a;background:#f0fdf4;border-radius:0 8px 8px 0;font-family:Arial,'Segoe UI',sans-serif;font-size:1rem;line-height:1.7;color:#1f2937}
.sb-cslo-page[dir="rtl"] .c12x-a,.sb-cslo-page [dir="rtl"] .c12x-a{border-radius:8px 0 0 8px;font-family:'Noto Nastaliq Urdu','Jameel Noori Nastaleeq',serif;line-height:2.2}
.sb-cslo-page .c12x-a p{margin:.25rem 0}.sb-cslo-page .c12x-a ul,.sb-cslo-page .c12x-a ol{margin:.25rem 0;padding-inline-start:1.3rem}
.sb-cslo-two{max-width:1500px}
.sb-cslo-pages{position:relative;display:grid;grid-template-columns:1fr 1fr}
.sb-cslo-pages::before{content:"";position:absolute;top:0;bottom:0;left:50%;width:2px;transform:translateX(-50%);background:linear-gradient(180deg,#cbd5e1,#94a3b8 50%,#cbd5e1)}
.sb-cslo-p1{background:linear-gradient(90deg,#fff 92%,#eef0f3 100%)}.sb-cslo-p2{background:linear-gradient(270deg,#fff 92%,#eef0f3 100%)}
[dir=rtl] .sb-cslo-p1{background:linear-gradient(270deg,#fff 92%,#eef0f3 100%)}[dir=rtl] .sb-cslo-p2{background:linear-gradient(90deg,#fff 92%,#eef0f3 100%)}
.sb-cslo-more{margin:0 0 .4rem;font-style:italic;color:#94a3b8;font-size:.95rem}
@media(max-width:640px){.sb-cslo-page .c12x-sheet{padding:.8rem .9rem 1rem;font-size:1.02rem}.sb-cslo-page .c12x-band{padding:.7rem .8rem .45rem}.sb-cslo-page .c12x-title{font-size:1.1rem}}`;
  function addCss() { if (document.getElementById('sb-cslo-css')) return; const s = document.createElement('style'); s.id = 'sb-cslo-css'; s.textContent = CSS; document.head.appendChild(s); }
  const CATS = [['m', 'MCQs'], ['s', 'Short Questions'], ['l', 'Long Questions']];
  function html(bank, ctx) {
    ctx = ctx || {};
    const avail = CATS.filter(([k]) => bank[k].length);
    const active = avail.find(([k]) => k === state.sbCsloCat) ? state.sbCsloCat : avail[0][0];
    state.sbCsloCat = active;
    const body = page(bank, active, ctx);
    return `<section class="sb-cslo">
      <div class="category-sub-tabs-bar">${avail.map(([k, label]) => `<button type="button" class="category-sub-tab-btn slo-sub-cat-btn ${k === active ? 'active' : ''}" data-cat="${k}" onclick="sbChapterSloCategory('${k}')">${label} (${bank[k].length})</button>`).join('')}</div>
      ${body}</section>`;
  }
  let last = null;     // {subjKey, chIdx, classId} of the tab on show, for the sub-tab buttons
  window.sbChapterSloCategory = function (cat) {
    state.sbCsloCat = cat;
    if (last) window.switchSubjectTab(last.subjKey, 'slos', last.chIdx, last.classId);
  };

  // inner wrapper: draws the tab (also when js/sb_structure.js renders every tab to plan which to hide)
  SBHooks.use('switchSubjectTab', function (next) { return function (subjKey, tabId, chIdx, classId) {
    if (tabId !== 'slos') return next.apply(this, arguments);
    const ch = currentChapter(subjKey, chIdx, classId);
    const bank = bankFor(classId, subjKey, ch, chIdx);
    const container = document.getElementById('subjTabContent');
    if (!bank || !container) return next.apply(this, arguments);
    state.activeSubjTab = 'slos';
    document.querySelectorAll('.math-top-tab, .math-tab-btn').forEach(b => b.classList.toggle('active', b.dataset.tab === 'slos'));
    const sub = document.getElementById('subjSubTabsBar');
    if (sub) { sub.style.display = 'none'; sub.innerHTML = ''; }
    last = {subjKey, chIdx, classId};
    addCss();
    const num = ch.number != null ? ch.number : ch.num != null ? ch.num : chIdx + 1;
    container.innerHTML = html(bank, {subjKey, title: ch.title || ch.name || '', unit: (/^(ur|urdu|isl|pash|ps)/i.test(subjKey) ? 'سبق ' : 'Unit ') + num});
    if (typeof typesetChapterMath === 'function') { try { typesetChapterMath(container); } catch (e) { /* maths typesetting is optional */ } }
    return undefined;
  }; }, {id: 'sb_chapter_slo.js'});

  // outer wrapper: a chapter view without the tab (Class 11 books, readers with their own tab lists) gets one,
  // and the tab's name shows how many questions it holds
  function ensureButton(subjKey, chIdx, classId) {
    const bar = document.querySelector('.math-nav-tabs');
    if (!bar) return;
    const ch = currentChapter(subjKey, chIdx, classId);
    const bank = bankFor(classId, subjKey, ch, chIdx);
    let btn = bar.querySelector('.math-tab-btn[data-tab="slos"]');
    if (!bank) return;
    if (!btn) {
      btn = document.createElement('button');
      btn.className = 'math-top-tab math-tab-btn bio-tab-btn';
      btn.dataset.tab = 'slos';
      const extra = [...bar.children].find(b => !b.dataset.tab);      // Word Stats and the other extras stay last
      bar.insertBefore(btn, extra || null);
    }
    btn.setAttribute('onclick', `switchSubjectTab('${subjKey}', 'slos', ${chIdx}, '${classId}')`);
    btn.dataset.sbCslo = String(bank.total);
    const label = LABEL + ' (' + bank.total + ')';
    if (!/\(\d+\)\s*$/.test(btn.textContent.trim()) || btn.dataset.sbCsloLabel !== label) { btn.textContent = label; btn.dataset.sbCsloLabel = label; }
  }
  function outer() {
    SBHooks.use('switchSubjectTab', function (next) { return function (subjKey, tabId, chIdx, classId) {
      try { ensureButton(subjKey, chIdx, classId); } catch (e) { /* the tab is an extra: never block the chapter */ }
      const out = next.apply(this, arguments);
      // readers with their own tab labels (js/math5-8_reader.js) rename the button on every switch: name it again
      try { ensureButton(subjKey, chIdx, classId); } catch (e) { /* as above */ }
      return out;
    }; }, {id: 'sb_chapter_slo.js (tab button)'});
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', outer, {once: true});
  else setTimeout(outer, 0);

  window.SBChapterSLO = {bankFor, html, ALIAS, addCss, sheet};
})();
