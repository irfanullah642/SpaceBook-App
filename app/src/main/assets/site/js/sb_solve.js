/* Shared "Ans" panel + medium (RTL) handling for every book reader (math5/6/7/8/11 and the books they render).
 *  - Each reader renders an "Ans" button after a question; SBSolve.toggle opens the explanation panel for it.
 *  - Step text is picked by script, not by slot name: Urdu-medium data keeps the Urdu original in the "en"
 *    slot and English in "ur", so a tab shows the slot whose script matches it (book.langs breaks ties).
 *  - The answer card is labelled in the book's medium (Answer / جواب / ځواب / الجواب) and shows the
 *    original answer and each translation on its own line.
 *  - SBSolve.decorate(root) (called by sb_book_skin) lays out Urdu / Pashto / Arabic medium books right to
 *    left, fixes translation-line labels, and moves each Ans button next to its 🔊 button. */
(function () {
  'use strict';
  const LANG = {
    en: {name: 'English', dir: 'ltr', voice: 'en', label: 'Answer', btn: 'Ans', explain: 'Explanation'},
    ur: {name: 'اردو', dir: 'rtl', voice: 'ur', label: 'جواب', btn: 'جواب', explain: 'وضاحت'},
    ps: {name: 'پښتو', dir: 'rtl', voice: 'ps', label: 'ځواب', btn: 'ځواب', explain: 'تشریح'},
    ar: {name: 'العربية', dir: 'rtl', voice: 'ar', label: 'الجواب', btn: 'الجواب', explain: 'الشرح'}
  };
  const SLOTS = ['en', 'ur', 'ps'];
  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'})[c]);

  // ---- script detection ----
  // Pashto-only and Urdu-only letters; Arabic-script text with neither (short phrases, Quranic Arabic) is 'ra'
  const ARS = /[؀-ۿݐ-ݿﭐ-﷿ﹰ-﻿]/g, LAT = /[A-Za-z]/g, PS = /[ښږځڅټډړېۍګ]/g, UR = /[ٹڈڑےۓںھ]/g;
  const count = (t, re) => (t.match(re) || []).length;
  const stripMath = t => String(t || '').replace(/\$\$[^$]*\$\$|\$[^$]*\$/g, ' ');
  function kind(text) {
    const t = stripMath(text), a = count(t, ARS), l = count(t, LAT);
    if (!a && !l) return t.trim() ? 'x' : '';
    if (l > a) return 'en';
    const p = count(t, PS), u = count(t, UR);
    return p > u ? 'ps' : u > p ? 'ur' : 'ra';
  }
  const isRtl = k => k === 'ur' || k === 'ps' || k === 'ra';
  // Which slot of a step record holds each language. `declared` is book.langs (slot order) when the reader knows it.
  function slots(step, declared) {
    if (step._sbs) return step._sbs;
    const decl = {};
    (declared || SLOTS).forEach((l, i) => { decl[l] = SLOTS[i]; });
    const keys = SLOTS.filter(k => typeof step[k] === 'string' && step[k].trim());
    const kinds = {}, out = {}, used = new Set();
    keys.forEach(k => { kinds[k] = kind(step[k]); });
    const take = (l, k) => { out[l] = k; used.add(k); };
    // script-certain slots first
    ['en', 'ps', 'ur'].forEach(l => {
      const hits = keys.filter(k => kinds[k] === l && !used.has(k));
      if (hits.length) take(l, hits.includes(decl[l]) ? decl[l] : hits[0]);
    });
    // ambiguous Arabic script: the language its slot is declared for, else any free Urdu/Pashto
    const declOf = k => Object.keys(decl).find(l => decl[l] === k);
    keys.forEach(k => {
      if (used.has(k) || kinds[k] !== 'ra') return;
      const pref = declOf(k);
      const l = (pref === 'ur' || pref === 'ps') && !out[pref] ? pref : ['ur', 'ps'].find(x => !out[x]);
      if (l) take(l, k);
    });
    keys.forEach(k => { if (!used.has(k) && kinds[k] === 'x') { const free = SLOTS.find(l => !out[l]); if (free) take(free, k); } });
    return (step._sbs = out);
  }

  // ---- book medium ----
  // {text: language of the book's own text, label: language for the Answer label / Ans button}
  function medium(root) {
    if (!root) return {text: 'en', label: 'en'};
    if (root._sbMedium) return root._sbMedium;
    const c = root.cloneNode(true);
    c.querySelectorAll('[class*="-tr"],[class*="-hsub"],[class*="-solve"],[class*="-ans"],.sb-solve,button,svg,figure,.katex,[class*="-page"],[class*="-help"],[class*="-tools"]').forEach(n => n.remove());
    const t = c.textContent, a = count(t, ARS), l = count(t, LAT);
    let text = 'en';
    if (a > l) text = count(t, PS) > a * 0.01 ? 'ps' : 'ur';
    const subj = typeof state !== 'undefined' ? state.activeSubject : '';
    const m = {text, label: subj === 'arabic' && text !== 'en' ? 'ar' : text};
    root._sbMedium = m;
    root.dataset.sbMedium = m.label;
    return m;
  }
  const rootOf = el => el && el.closest('[class*="-root"]');

  // ---- what a solution record holds ----
  // Answer-only records keep a source note in the original slot ("نمونے کا جواب", "Agent answer from page 11",
  // "سبق", "آیت 37" …) and the answer's translations in the other slots, optionally "answer ## note".
  const NOTE = /^[\s(“"«]*(?:نمونے کا جواب|agent answer|spacebook|د spacebook|اسپیس بک|دَ اسپیس بُک|model (?:sentence|answer)|answers? may vary|answer from|from (?:page|pages|the|unit|lesson)|see page|pages? [\d۰-۹]|lesson|section|textbook|guidance|verse|سبق|صفحہ|ص [\d۰-۹]|ترجمہ|آیت|جواب \(ایجنٹ\)|زبانی|عملی|د سبق|د نظم|د قیصې|د کتاب|نظم|الدرس|[\d۰-۹]+\s*مخ|مخ\s*[\d۰-۹]|.{0,30}مخ وګورئ)/i;
  const isNote = t => { t = String(t || '').trim(); return t.length <= 90 && NOTE.test(t); };
  // Credit words say nothing the panel footer does not already say; what follows them ("from page 11",
  // "with 'was' the action is in the past") is kept.
  const CREDIT = /^[\s(]*(?:(?:د|دَ)\s*)?(?:spacebook|اسپیس بک|اسپیس بُک|agent|model|نمونے کا|نمونه)\s*(?:answer|note|sentence|جواب|نوٹ|ځواب|یادونه|نمونه)?\s*(?:\((?:agent|ایجنٹ)\)|\(ایجنٹ کا جواب\))?\s*[:：.۔،,-]?\s*|^\s*جواب\s*\(ایجنٹ\)\s*[:.۔]?\s*/i;
  const cleanNote = t => { const c = String(t || '').replace(CREDIT, '').trim(); return /[\p{L}\p{N}]/u.test(c) ? c : ''; };
  const hasText = s => SLOTS.some(k => typeof s[k] === 'string' && s[k].trim()) || s.m || s.svg;
  function analyse(sol, med, declared) {
    const lines = {}, note = {};
    const put = (l, v) => { v = String(v || '').trim(); if (v && l && LANG[l] && !lines[l]) lines[l] = v; };
    // the answer's own language: script-detected, but Urdu/Pashto text and bare numbers belong to the book's medium
    // In an Urdu/Pashto book any Urdu/Pashto letters make it the medium's line (answers mix in code and English
    // words); in an English book any Latin letters make it English.
    const own = t => {
      const k = kind(t);
      if (med.text !== 'en') return count(stripMath(t), ARS) || k !== 'en' ? med.text : 'en';
      return count(stripMath(t), LAT) || !isRtl(k) ? 'en' : k === 'ra' ? 'ur' : k;
    };
    // a solution whose "answer" is only the word Answer / جواب (1,549 of them in Classes 9 and 12) keeps its real answer in its one
    // step: that step is the answer (owner, 2026-11-03: the Answer box said only "جواب")
    if (/^(جواب|ځواب|الجواب|answer|ans)[\s.:۔]*$/i.test(String(sol.answer || '').trim())) {
      const only = (sol.steps || []).filter(hasText);
      if (only.length === 1 && !only[0].m && !only[0].svg) {
        const s0 = only[0];
        sol = Object.assign({}, sol, {answer: ['en', 'ur', 'ps'].map(k => typeof s0[k] === 'string' ? s0[k].trim() : '').filter(Boolean).join(' || '), steps: []});
      }
    }
    const a = String(sol.answer || '').trim();
    if (a.includes('||')) {
      a.split('||').map(x => x.trim()).filter(Boolean).forEach((p, i) => {
        const k = kind(p);
        put(i === 0 ? own(p) : k === 'ra' ? ['ur', 'ps'].find(x => !lines[x]) : (k === 'x' || !k ? null : k), p);
      });
    } else {
      const m = a.match(/^([\s\S]*?\S)\s*\(([^()]*[A-Za-z][^()]*)\)\s*[.۔]?$/);
      if (m && kind(m[1]) !== 'en' && kind(m[1]) !== '') { put(own(m[1]), m[1]); put('en', m[2]); }
      else put(own(a), a);
    }
    put('ur', sol.answerUr); put('ps', sol.answerPs);
    let steps = (sol.steps || []).filter(hasText);
    const s0 = steps[0];
    const orig = s0 ? String(s0.en || '').trim() : '';
    if (steps.length === 0 || (steps.length === 1 && !s0.m && !s0.svg && (!orig || isNote(orig)))) {
      if (s0) {
        const sl = slots(s0, declared);
        if (orig) note[kind(orig) === 'en' ? 'en' : med.text] = orig;
        ['ur', 'ps'].forEach(k => {
          const t = String(s0[k] || '').trim();
          if (!t) return;
          let l = SLOTS.find(x => sl[x] === k);
          if (!l) { const kk = kind(t); l = kk === 'ra' ? ['ur', 'ps'].find(x => !lines[x]) : kk; }
          const [ans, n] = t.split(/\s*##\s*/);
          if (n !== undefined) { put(l, ans); if (n && LANG[l]) note[l] = n; }
          else if (isNote(t)) { if (LANG[l]) note[l] = t; }
          else put(l, t);
        });
      }
      steps = [];
    }
    if (steps.some(s => s.m) && !steps.some(s => s.h || s.r)) steps = board(steps, med, sol);
    return {steps, lines, note};
  }
  // Owner fix 9: a maths explanation written before the board layout (Classes 9-11 and the other classes: {en, m} steps) is drawn like
  // the hand-laid ones: "Step n" over each step's working, and the last working line in the ✓ result box. A record may carry the
  // hand-written parts of the layout: given {en, m} and req (text) open it, a step's t is its title ("Step 2: Factorise").
  const STEP = {en: 'Step', ur: 'مرحلہ', ps: 'پړاو', ar: 'الخطوة'};
  const GIVEN = {en: 'Given', ur: 'دیا گیا', ps: 'ورکړل شوي', ar: 'المعطى'}, REQ = {en: 'Required', ur: 'مطلوب', ps: 'غوښتل شوي', ar: 'المطلوب'};
  const toDigits = (n, l) => l === 'en' ? String(n) : String(n).replace(/\d/g, d => '۰۱۲۳۴۵۶۷۸۹'[d]);
  function board(steps, med, sol) {
    const l = STEP[med.text] ? med.text : 'en';
    const head = [];
    if (sol && sol.given) {
      const one = !sol.given.m && /^\$([^$]+)\$$/.exec(String(sol.given.en || '').trim());          // a lone formula sits centred like a working line
      head.push(one ? {h: GIVEN[l], m: one[1]} : {h: GIVEN[l], en: sol.given.en || '', m: sol.given.m});
    }
    if (sol && sol.req) head.push({h: REQ[l], en: sol.req});
    return head.concat(steps.map((s, i) => {
      const o = Object.assign({}, s, {h: STEP[l] + ' ' + toDigits(i + 1, l) + (s.t ? ': ' + s.t : '')});
      const ms = [].concat(s.m || []).filter(Boolean), r = ms[ms.length - 1];
      // a short last line goes in the box; a long one or a matrix stays a working line (the box is one inline line)
      if (i === steps.length - 1 && r && !s.svg && r.length <= 90 && !/\\begin|\\\\/.test(r)) {
        o.r = ms.pop();
        o.m = ms.length ? ms : undefined;
      }
      return o;
    }));
  }

  // ---- styles ----
  const css = `
  .sb-ans{display:inline-flex;align-items:center;justify-content:center;gap:.2em;height:1.6em;min-width:2.4em;margin-inline-start:.35em;padding:0 .55em;border:none;border-radius:999px;background:#16a34a;color:#fff;font:inherit;font-size:.72em;font-weight:800;letter-spacing:.02em;line-height:1;vertical-align:middle;cursor:pointer;box-shadow:0 1px 3px rgba(0,0,0,.2)}
  .sb-ans::before{content:"✓";font-size:.95em}
  .sb-ans:hover,.sb-ans:focus-visible{background:#15803d;outline:2px solid #86efac;outline-offset:1px}
  .sb-ans[aria-expanded="true"]{background:#0f766e}
  .sb-ans[aria-expanded="true"]::before{content:"✕"}
  .sb-solve{margin:.5rem 0 .9rem;border:1px solid #cbd5e1;border-radius:14px;background:#fff;overflow:hidden;box-shadow:0 2px 10px rgba(15,23,42,.07);font-size:.98rem;line-height:1.75;color:#1e293b}
  .sbs-top{display:flex;flex-wrap:nowrap;align-items:center;gap:.3rem;padding:.3rem .45rem;background:linear-gradient(90deg,#0f766e,#14b8a6);color:#fff;direction:ltr}
  .sbs-title{font-size:1.05rem;line-height:1;flex:none}
  .sbs-langs{display:inline-flex;flex-wrap:nowrap;gap:.2rem;margin-inline-start:.1rem;min-width:0}
  .sbs-langs button{font:inherit;font-size:.72rem;font-weight:800;letter-spacing:.02em;border:1px solid rgba(255,255,255,.6);background:transparent;color:#fff;border-radius:999px;min-width:2rem;height:1.7rem;padding:0 .4rem;cursor:pointer}
  .sbs-langs button[aria-pressed="true"]{background:#fff;color:#0f766e;border-color:#fff}
  .sbs-tools{display:inline-flex;flex-wrap:nowrap;align-items:center;gap:.2rem;margin-inline-start:auto}
  .sbs-tools button{display:inline-flex;align-items:center;justify-content:center;width:1.9rem;height:1.9rem;padding:0;font:inherit;font-size:1rem;line-height:1;border:1px solid rgba(255,255,255,.6);background:transparent;color:#fff;border-radius:50%;cursor:pointer}
  .sbs-tools button[aria-pressed="true"],.sbs-tools button[aria-selected="true"]{background:#fff;color:#0f766e;border-color:#fff}
  .sbs-ico{width:1.1rem;height:1.1rem;fill:currentColor;pointer-events:none}
  .sbs-fs-lock,.sbs-fs-lock body{overflow:hidden!important}
  .sb-solve.sbs-fs{position:fixed;inset:0;z-index:2147482000;margin:0;border:0;border-radius:0;overflow:auto;background:#fff;font-size:1.1rem;box-shadow:none;max-width:none;width:auto;padding-bottom:env(safe-area-inset-bottom,0)}
  .sb-solve.sbs-fs .sbs-top{position:sticky;top:0;z-index:4;padding-top:calc(.3rem + env(safe-area-inset-top,0))}
  .sb-solve.sbs-fs .sbs-body{padding:.6rem .9rem 2rem}
  .sbs-body{padding:.4rem .7rem .7rem}
  .sbs-steps{list-style:none;margin:0;padding:0;counter-reset:sbs}
  .sbs-step{position:relative;margin:.4rem 0;padding-block:.4rem;padding-inline:2.3rem .5rem;border-radius:8px;transition:background .3s}
  .sbs-step.cur{background:#f0fdfa;box-shadow:0 0 0 1px #99f6e4}
  .sbs-step::before{counter-increment:sbs;content:counter(sbs);position:absolute;inset-inline-start:.45rem;top:.5rem;width:1.4rem;height:1.4rem;border-radius:50%;background:#14b8a6;color:#fff;font-size:.75rem;font-weight:700;display:flex;align-items:center;justify-content:center}
  .sbs-teacher{position:absolute;inset-inline-start:.4rem;top:2.05rem;font-size:.95rem;opacity:0;transition:opacity .3s}
  .sbs-step.cur .sbs-teacher{opacity:1;animation:sbsbob 1s ease-in-out infinite}
  .sbs-say{min-height:1.4em}
  .sbs-h{font-weight:800;color:#0f766e;margin:0 0 .25rem}
  .sbs-lay .sbs-show{text-align:center;margin:.1rem 0}.sbs-lay .sbs-show .katex-display{margin:.25em 0}
  .sbs-res{margin:.45rem 0 .2rem;padding:.45rem .8rem;border-radius:8px;background:#ecfdf5;border:1px solid #6ee7b7;color:#065f46;font-weight:700;text-align:center}
  @media (min-width:760px){.sbs-step.sbs-hasm{display:grid;grid-template-columns:minmax(0,1.2fr) minmax(0,1fr);column-gap:1.1rem;align-items:start}.sbs-step.sbs-hasm .sbs-show{grid-column:1;grid-row:1;margin:0}.sbs-step.sbs-hasm .sbs-say{grid-column:2;grid-row:1;align-self:center;padding-inline-start:.9rem;border-inline-start:3px solid #99f6e4;color:#334155}}
  .sbs-say[dir="rtl"],.sbs-line[dir="rtl"]{font-size:1.1rem;line-height:2.05}
  .sbs-show{margin:.3rem 0;overflow-x:auto;direction:ltr}
  .sbs-show>svg{max-width:100%;height:auto}
  .sbs-final{margin-top:.5rem;border:1px solid #86efac;border-radius:12px;background:#f0fdf4;overflow:hidden}
  .sbs-final-h{padding:.25rem .7rem;background:#dcfce7;color:#14532d;font-weight:800;font-size:.92rem}
  .sbs-line{margin:0;padding:.35rem .7rem;border-top:1px solid #dcfce7;color:#14532d}
  .sbs-line:first-of-type{border-top:none}
  .sbs-line.sel{background:#fff;font-weight:650}
  .sbs-chip{display:inline-block;margin-inline-end:.5rem;padding:0 .45rem;border-radius:999px;background:#bbf7d0;color:#166534;font-size:.68rem;font-weight:800;vertical-align:middle;font-family:system-ui,sans-serif;line-height:1.6}
  .sbs-rich{color:#1e293b}
  .sbs-rh{font-weight:800;color:#0f766e;margin:.35rem 0 .15rem}
  .sbs-rp{margin:.2rem 0}
  .sbs-li{display:flex;gap:.45rem;margin:.15rem 0;align-items:baseline}.sbs-n{flex:none;min-width:1.4em;color:#0f766e}
  .sbs-tblw{overflow-x:auto;margin:.35rem 0}
  .sbs-tbl{border-collapse:collapse;width:100%;font-size:.95em;line-height:1.5;background:#fff}
  .sbs-tbl th,.sbs-tbl td{border:1px solid #bbf7d0;padding:.3rem .5rem;text-align:start;vertical-align:top;word-break:normal;overflow-wrap:normal;hyphens:auto}
  .sbs-tbl td:first-child,.sbs-tbl th:first-child{min-width:5.5em}
  .sbs-tbl th{background:#dcfce7;color:#14532d;font-weight:800}
  .sbs-tbl td:first-child{font-weight:700;color:#334155;background:#f8fafc}
  .sbs-note{margin:.5rem 0 0;font-size:.72rem;color:#64748b}
  .sbs-src{margin:.1rem 0 .45rem;font-size:.85rem;color:#475569}
  .sbs-help{margin:.6rem .7rem;font-size:.85rem;color:#64748b}
  /* answers in place: the word in the dash, or a small box right under the question */
  .sbs-fill{display:inline;padding:0 .3em;margin:0 .1em;border-radius:5px;background:#dcfce7;color:#14532d;font-weight:800;border-bottom:2px solid #16a34a;box-decoration-break:clone;-webkit-box-decoration-break:clone}
  .sbs-tf{white-space:nowrap;margin:0 .35em}.sbs-tf-no{background:#fee2e2;color:#7f1d1d;border-bottom-color:#dc2626}
  .sb-solve.sbs-inline{margin:.45rem 0 .8rem;border:1px solid #bbf7d0;border-radius:12px;background:#f7fef9;box-shadow:none;font-size:.95rem}
  .sb-solve.sbs-inline .sbs-final{margin:0;border:0;border-radius:0;background:transparent}
  .sbs-exp{margin:0;padding:.4rem .8rem;border-top:1px dashed #bbf7d0;color:#475569;font-size:.9rem;line-height:1.9}
  .sbs-exp:first-child{border-top:0}
  .sb-solve.sbs-inline .sbs-note{margin:0;padding:.2rem .8rem .4rem}
  .sbs-enter{animation:sbsin .45s ease-out}
  .sbs-pop{animation:sbspop .5s ease-out}
  @keyframes sbsin{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}
  @keyframes sbspop{0%{opacity:0;transform:scale(.94)}70%{opacity:1;transform:scale(1.02)}100%{transform:none}}
  @keyframes sbsbob{0%,100%{transform:translateY(0)}50%{transform:translateY(-3px)}}
  @media (prefers-reduced-motion: reduce){.sbs-enter,.sbs-pop,.sbs-step.cur .sbs-teacher{animation:none}}
  /* Urdu / Pashto / Arabic medium books read right to left */
  .sb-rtl{direction:rtl}
  .sb-rtl svg,.sb-rtl .katex,.sb-rtl .katex-display{direction:ltr}
  .sb-rtl [class*="-parts"],.sb-rtl [class*="-ans"]:not(.sb-ans){margin-left:0;margin-inline-start:1.6rem}
  .sb-rtl [class$="-m"]{margin-left:0;margin-inline-start:1rem}
  .sb-rtl [class*="-tr"]{border-radius:6px 0 0 6px}
  .sb-rtl [class*="-tr"] p[dir="ltr"],.sb-rtl p[dir="ltr"],.sb-rtl span[dir="ltr"]{text-align:left}
  .sb-rtl [class*="-q"],.sb-rtl [class*="-part"],.sb-rtl li{text-align:right}
  `;
  function addCss() {
    if (document.getElementById('sb-solve-css')) return;
    const s = document.createElement('style'); s.id = 'sb-solve-css'; s.textContent = css; document.head.appendChild(s);
  }

  // ---- panel ----
  const reduced = () => window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)').matches;
  const defaultPlain = text => String(text || '').replace(/\*\*/g, '').replace(/\$([^$]*)\$/g, (_, m) => m.replace(/\\times/g, '×').replace(/\\div/g, '÷').replace(/\^\{([^}]*)\}/g, '^$1').replace(/\\text\{([^}]*)\}/g, '$1').replace(/[{}\\]/g, ''));
  function panelFor(btn) {
    if (!btn._panel) btn._panel = btn.nextElementSibling;
    // an Ans button drawn without its answer box after it (the Board SLO question bank cards, class12_study_views.js): give it one,
    // so the click opens the answer instead of failing (owner, 2026-11-04: "I am clicking on the Ans here but it does not show")
    if (!btn._panel || !btn._panel.classList || !btn._panel.classList.contains('sb-solve')) {
      const box = document.createElement('div');
      box.className = 'sb-solve'; box.hidden = true;
      btn.insertAdjacentElement('afterend', box);
      btn._panel = box;
    }
    return btn._panel;
  }
  const stepText = (panel, i) => String(rawStepText(panel, i) || '').replace(/\s*##\s*/g, ' — ');
  function rawStepText(panel, i) {
    const s = panel._steps[i], l = panel._lang, sl = slots(s, panel._declared);
    if (l === 'ar' && (s.ar || s._ar)) return s.ar || s._ar;
    if (sl[l]) return s[sl[l]];
    const own = sl[panel._med.text];
    return own ? s[own] : s[sl.en || sl.ur || sl.ps] || '';
  }
  function prepareArabic(panel) {
    const T = window.SBTranslate;
    if (!T || !T.translate) return Promise.resolve();
    const tr = text => Promise.all(String(text).split(/(\$\$[^$]*\$\$|\$[^$]*\$)/).map(part => {
      if (/^\$/.test(part) || !/[A-Za-z]/.test(part)) return part;
      const lead = part.match(/^\s*/)[0], tail = part.match(/\s*$/)[0];
      return T.translate(part.trim(), 'en', 'ar', true).then(r => r && r.text ? lead + r.text + tail : part, () => part);
    })).then(out => out.join(''));
    const jobs = panel._steps.map(s => {
      if (s.ar || s._ar) return null;
      const k = slots(s, panel._declared).en;
      if (!k) return null;
      return s._arP || (s._arP = tr(s[k]).then(t => { s._ar = t; }));
    });
    const lines = panel._lines;
    if (!lines.ar && lines.en) jobs.push(panel._sol._arAnsP || (panel._sol._arAnsP = tr(lines.en).then(t => { panel._sol._arAns = t; })));
    return Promise.all(jobs);
  }
  // the source note of an answer-only record (📖 page / lesson reference) in the selected language
  function showNote(panel) {
    const el = panel.querySelector('.sbs-src'), n = panel._note || {};
    const l = n[panel._lang] ? panel._lang : n[panel._med.text] ? panel._med.text : Object.keys(n)[0];
    const t = l ? cleanNote(n[l]) : '';
    el.hidden = !t;
    if (el.hidden) return;
    el.dir = LANG[l].dir; el.lang = l;
    el.innerHTML = '📖 ' + panel._inline(t, false);
  }
  // Owner fix (answer pedagogy, 2026-11-04): a written answer may be laid out like a teacher's board, its lines joined by ¶:
  // "a | b | c" rows make a table (the first row is the header), "1. …" / "۱۔ …" numbered points, "- …" bullets, "# …" a heading,
  // any other line a short paragraph. One line with no ¶ stays the plain answer it always was.
  const RICH = /¶/;
  function richHtml(text, inl) {
    const out = [], rows = [];
    const flush = () => {
      if (!rows.length) return;
      const n = Math.max(...rows.map(r => r.length));
      const cells = (r, tag) => r.concat(Array(n - r.length).fill('')).map(c => `<${tag}>${inl(c, false)}</${tag}>`).join('');
      out.push(`<div class="sbs-tblw"><table class="sbs-tbl"><thead><tr>${cells(rows[0], 'th')}</tr></thead><tbody>${rows.slice(1).map(r => `<tr>${cells(r, 'td')}</tr>`).join('')}</tbody></table></div>`);
      rows.length = 0;
    };
    String(text).split(/\s*¶\s*/).filter(Boolean).forEach(line => {
      if (/\s\|\s/.test(line)) { rows.push(line.split(/\s*\|\s*/).map(c => c.trim())); return; }
      flush();
      let m;
      if ((m = /^#\s*(.+)$/.exec(line))) out.push(`<div class="sbs-rh">${inl(m[1], false)}</div>`);
      else if ((m = /^([\d۰-۹]+[.)۔]|[(（][\d۰-۹a-z]+[)）])\s*(.+)$/.exec(line))) out.push(`<div class="sbs-li"><b class="sbs-n">${esc(m[1])}</b><span>${inl(m[2], false)}</span></div>`);
      else if ((m = /^[-•]\s+(.+)$/.exec(line))) out.push(`<div class="sbs-li"><b class="sbs-n">•</b><span>${inl(m[1], false)}</span></div>`);
      else out.push(`<p class="sbs-rp">${inl(line, false)}</p>`);
    });
    flush();
    return out.join('');
  }
  const lineHtml = (panel, text) => RICH.test(text) ? richHtml(text, panel._inline) : panel._inline(text, false);
  function finalHtml(panel) {
    const lines = Object.assign({}, panel._lines);
    if (!lines.ar && panel._sol._arAns && panel._lang === 'ar') lines.ar = panel._sol._arAns;
    let order = [panel._med.text, 'en', 'ur', 'ps', 'ar'].filter((l, i, a) => a.indexOf(l) === i && lines[l]);
    // a laid-out answer shows once, in the selected language; its hand-written translations open under it on a click (sb_trilingual.js)
    const rich = order.some(l => RICH.test(lines[l]));
    if (rich) order = [lines[panel._lang] ? panel._lang : order[0]];
    const multi = order.length > 1;
    panel._handTr = {};
    Object.keys(lines).forEach(l => { panel._handTr[l] = RICH.test(lines[l]) ? {html: richHtml(lines[l], panel._inline)} : lines[l]; });
    return `<div class="sbs-final-h" dir="${LANG[panel._med.label].dir}">✅ ${LANG[panel._med.label].label}</div>` + order.map(l =>
      `<${rich ? 'div' : 'p'} class="sbs-line${multi && l === panel._lang ? ' sel' : ''}${rich ? ' sbs-rich' : ''}" lang="${l}" dir="${LANG[l].dir}">${multi ? `<span class="sbs-chip">${LANG[l].name}</span>` : ''}${lineHtml(panel, lines[l])}</${rich ? 'div' : 'p'}>`).join('');
  }

  // the panel's buttons are icons (the title and aria-label say what they do): the answer box takes as little of the page as it can
  const SICON = {
    voice: 'M3 9v6h4l5 5V4L7 9H3zm13.5 3A4.5 4.5 0 0014 7.97v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z',
    fs: 'M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z',
    fsx: 'M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z',
  };
  const sicon = n => '<svg class="sbs-ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path d="' + SICON[n] + '"/></svg>';
  // full screen: the panel becomes a fixed layer over the page (no browser full-screen API: a phone's WebView may not offer it)
  function setFs(panel, on) {
    panel.classList.toggle('sbs-fs', on);
    document.documentElement.classList.toggle('sbs-fs-lock', on);
    const b = panel.querySelector('[data-a="fs"]');
    if (b) { b.setAttribute('aria-pressed', String(on)); b.innerHTML = sicon(on ? 'fsx' : 'fs'); b.title = on ? 'Leave full screen' : 'Full screen'; b.setAttribute('aria-label', b.title); }
    if (panel._fsKey) { document.removeEventListener('keydown', panel._fsKey); panel._fsKey = null; }
    if (on) { panel._fsKey = e => { if (e.key === 'Escape') setFs(panel, false); }; document.addEventListener('keydown', panel._fsKey); }
    if (!on) panel.scrollTop = 0;
  }

  // ---- where an answer shows ----
  // A solution worked in maths (steps with equations) opens the big answer window. Any other answer (a word, a sentence, an option, a
  // paragraph) shows IN PLACE, on the page it belongs to: in the dash of a fill-in-the-blank question, otherwise in a small box right under
  // the question. IN_PLACE lists the books that work this way ("class:subject" of the open book, or '*' for every book; a book left out
  // keeps the answer window for every answer).
  const IN_PLACE = ['*'];
  const inPlaceBook = () => typeof state !== 'undefined' && !!state && (IN_PLACE.includes('*') || IN_PLACE.includes(state.selectedClass + ':' + state.activeSubject));
  // every Mathematics book (Classes 1-12) shows its answer in the answer window, with the animated board and the worked steps
  const isMathBook = () => { try { return typeof state !== 'undefined' && !!state && /math/i.test(String(state.activeSubject || '')); } catch (e) { return false; } };
  const hasMaths = sol => (sol.steps || []).some(s => s.m || s.svg || SLOTS.some(k => typeof s[k] === 'string' && s[k].includes('$')));
  const BLANK_G = /_{3,}|\.{4,}|…+|-{3,}|[—–]{2,}/g;                // a run of underscores, dots or dashes that stands for the missing word
  const SENT_RX = /(?:^|\s)[a-z]+\d*-s(?:\s|$)/, TR_RX = /(?:^|\s)[a-z]+\d*-tr(?:\s|$)/;
  const classOf = e => (typeof e.className === 'string' ? e.className : '');
  // the sentence an Ans button belongs to (each book family names its sentence class with its own prefix: m6-s, c1-s ...)
  function sentenceOf(btn) {
    for (let e = btn.parentElement; e && e.nodeType === 1; e = e.parentElement) {
      if (e.classList.contains('sb-solve')) return null;
      if (e.classList.contains('lesson-sentence') || (SENT_RX.test(classOf(e)) && e.hasAttribute('onclick'))) return e;
    }
    return null;
  }
  // the text of a question that is part of the question itself (not the buttons, the translations, the answer box, equations)
  function ownTextNode(n, root) {
    for (let e = n.parentElement; e && e !== root.parentElement; e = e.parentElement) {
      if (e.matches('button,script,style,.katex,.sb-solve,.sbs-fill,.sb-tri-drawer,[id^="sent-trans-"]') || TR_RX.test(classOf(e))) return false;
      if (e === root) break;
      if (e.matches('li,[class*="-parts"],[class~="m6-part"],[class$="-part"]')) return false;      // the text of another part of the question
    }
    return true;
  }
  function blanksOf(root, keep) {
    const out = [], w = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    for (let n; (n = w.nextNode());) {
      if (!keep(n)) continue;
      BLANK_G.lastIndex = 0;
      for (let m; (m = BLANK_G.exec(n.data));) out.push({node: n, at: m.index, len: m[0].length});
    }
    return out;
  }
  // put one value in each blank (values.length === blanks.length); returns the filled spans so they can be taken out again
  function fillBlanks(blanks, values, html) {
    const spans = [], byNode = new Map();
    blanks.forEach((b, i) => { if (!byNode.has(b.node)) byNode.set(b.node, []); byNode.get(b.node).push([b, values[i]]); });
    byNode.forEach((list, node) => {
      const frag = document.createDocumentFragment(); let pos = 0;
      list.forEach(([b, v]) => {
        if (b.at > pos) frag.appendChild(document.createTextNode(node.data.slice(pos, b.at)));
        const sp = document.createElement('span');
        sp.className = 'sbs-fill sbs-enter'; sp.dataset.blank = node.data.substr(b.at, b.len); sp.innerHTML = html(v);
        frag.appendChild(sp); spans.push(sp); pos = b.at + b.len;
      });
      if (pos < node.data.length) frag.appendChild(document.createTextNode(node.data.slice(pos)));
      node.replaceWith(frag);
    });
    return spans;
  }
  function unfill(btn) {
    (btn._fills || []).forEach(sp => { const p = sp.parentNode; if (!p) return; if (p.dataset && p.dataset.sbsAdded) { p.remove(); return; } sp.replaceWith(document.createTextNode(sp.dataset.blank)); p.normalize(); });
    btn._fills = null;
  }
  // one answer for several dashes: "a, b" / "a ; b" / "a … b" / "a اور b" for two dashes
  const splitAnswer = (text, n) => (n === 1 ? [text] : String(text).split(/\s*(?:[،,;؛…]|\.{3}|\s+(?:اور|and|و)\s+)\s*/).filter(Boolean));
  // a table with empty cells (or ? / dashes): the answer goes into those cells, in reading order
  function fillTable(btn, panel, info, host) {
    // the table is in the question, or drawn right after it (a page book puts a question's table in the block after the question)
    const q = btn.closest('[class$="-q"],[class*="-q "],.lesson-question');
    const near = el => el && (el.matches('table') ? el : el.querySelector('table'));
    const after = [];                                        // the blocks after the question, up to the next question (activity cards may sit between)
    for (let e = q && q.nextElementSibling, k = 0; e && k < 4 && !e.matches('[class$="-q"],[class*="-q "],.lesson-question'); e = e.nextElementSibling, k++) after.push(e);
    const tbl = [host, host.nextElementSibling, q].concat(after).reduce((t, el) => t || near(el), null);
    if (!tbl || tbl.closest('.sb-solve')) return false;
    const isEmpty = c => { const t = (c.textContent || '').replace(/\s+/g, ''); return !c.querySelector('.sbs-fill') && (t === '' || /^(?:\?+|_{2,}|\.{3,}|…+|-{2,}|[—–]+)$/.test(t)); };
    const cells = [...tbl.querySelectorAll('td')].filter(isEmpty);
    if (!cells.length) return false;
    const med = panel._med, lines = info.lines, line = lines[med.text] || lines.en || Object.values(lines)[0];
    if (!line) return false;
    const put = new Map();                                   // cell → value
    // 1. the answer written row by row ("construct — constructed — constructed; create — created — created"): a row of the answer
    //    that holds the words already in a table row fills that row's empty cells with its other words, in order
    const norm = s => String(s || '').toLowerCase().replace(/<[^>]*>|[\s.,;:!?'"“”‘’()[\]]+/g, ' ').trim();
    const ansRows = String(line).split(/\s*(?:[;؛·•]|\n|\.\s+(?=[A-Z]))\s*/).map(r => r.split(/\s*(?:—|–|→|←|=|:|,|،|\s-\s)\s*/).map(x => x.trim()).filter(Boolean)).filter(r => r.length);
    const trs = [...tbl.querySelectorAll('tr')];
    const ownText = c => { const k = c.cloneNode(true); k.querySelectorAll('[class*="hsub"],[lang="ur"],[lang="ps"],button').forEach(x => x.remove()); return k.textContent; };
    const cols = trs[0] ? [...trs[0].children].length : 0;
    // the words of an answer row that are not already in the table row; "glorious 3 (glo-ri-ous)" starts with the given "glorious"
    const restOf = (r, known) => {
      const items = [];
      r.forEach(x => { const n = norm(x), k = known.find(k => n !== k && n.startsWith(k + ' ')); if (k) items.push(k, x.trim().split(/\s+/).slice(k.split(' ').length).join(' ')); else items.push(x); });
      const n = items.map(norm);
      return known.every(k => n.includes(k)) ? items.filter(x => x && !known.includes(norm(x))) : null;
    };
    const fillRow = (tr, tds, empt, rest) => {
      if (rest.length < empt.length) return false;
      // a row printed shorter than the header row gets the cells it is missing
      for (let k = tds.length; k < cols && empt.length < rest.length; k++) { const td = document.createElement('td'); td.dataset.sbsAdded = '1'; tr.appendChild(td); empt.push(td); }
      empt.forEach((c, i) => put.set(c, rest[i]));
      return true;
    };
    const open = trs.map(tr => { const tds = [...tr.children]; return {tr, tds, empt: tds.filter(c => c.matches('td') && isEmpty(c)), known: tds.filter(c => !isEmpty(c)).map(c => norm(ownText(c))).filter(Boolean)}; }).filter(o => o.empt.length);
    open.forEach(o => {
      if (!o.known.length) return;
      const rest = ansRows.map(r => restOf(r, o.known)).find(Boolean);
      if (rest) fillRow(o.tr, o.tds, o.empt, rest);
    });
    // the answer gives only the missing words, one answer row for each table row ("asked, asked · needed, needed")
    if (!put.size && open.length > 1 && open.length === ansRows.length && open.every((o, i) => ansRows[i].length >= o.empt.length)) {
      open.forEach((o, i) => fillRow(o.tr, o.tds, o.empt, restOf(ansRows[i], o.known) || ansRows[i]));
    }
    // 2. the answer written column by column ("Short: cat, pen. Long: cake, tree"): a label that names a column header fills that column
    if (!put.size) {
      const head = trs[0] ? [...trs[0].children] : [];
      String(line).split(/\s*(?:[;؛]|\n|\.\s+(?=[A-Z]))\s*/).forEach(part => {
        const m = /^([^:：]{1,40})[:：]\s*(.+)$/.exec(part); if (!m) return;
        const lab = norm(m[1]), col = head.findIndex(h => { const t = norm(ownText(h)); return t && (t === lab || t.startsWith(lab + ' ') || lab.startsWith(t + ' ')); });
        if (col < 0) return;
        const vals = m[2].split(/\s*(?:,|،|·)\s*/).filter(Boolean);
        const empt = trs.slice(1).map(tr => tr.children[col]).filter(c => c && c.matches('td') && isEmpty(c));
        if (vals.length >= empt.length) empt.forEach((c, i) => put.set(c, vals[i]));
      });
    }
    // 3. one value for each empty cell, in reading order
    if (!put.size) {
      const vals = splitAnswer(line, cells.length);
      if (vals.length !== cells.length) return false;
      cells.forEach((c, i) => put.set(c, vals[i]));
    }
    if (!put.size) return false;
    btn._fills = [...put].map(([c, v]) => {
      const sp = document.createElement('span'); sp.className = 'sbs-fill sbs-enter'; sp.dataset.blank = c.textContent; sp.innerHTML = panel._inline(v, false);
      c.textContent = ''; c.appendChild(sp); return sp;
    });
    btn._remark = '';
    btn._partial = put.size < cells.length;          // some cells stay empty: the whole answer is shown under the question too
    return true;
  }
  // ---- true / false: the T or F mark goes into the statement (in its "( )" or dash, else at its end), the reason under it ----
  const TF_Q = /true\s*(?:or|\/|and)\s*false|\bT\s*(?:or|\/)\s*F\b|T for true|(?:correct|right)\s*(?:or|\/)\s*(?:wrong|incorrect)|درست.{0,12}غلط|صحیح.{0,12}غلط|سم.{0,8}ناسم|ټیک.{0,12}غلط/i;
  const TF_YES = /^(?:t|true|correct|right|✓|✔|درست|صحیح|ص|سم|سمه|ټیک)$/i, TF_NO = /^(?:f|false|wrong|incorrect|✗|✘|غلط|غلطه|غ|ناسم|ناسمه)$/i;
  const TF_TOK = /^[\s(]*([^\s().,;:!?\[\]—–\-۔،]+)[\s)]*(.*)$/;
  // "False — stomata are …" / "غلط (لفظی معنی …)۔" / "ص (صحیح)" → {yes, word, why}
  function verdictOf(line) {
    const m = TF_TOK.exec(String(line || '').trim()); if (!m) return null;
    const yes = TF_YES.test(m[1]) ? true : TF_NO.test(m[1]) ? false : null;
    if (yes === null) return null;
    let why = m[2].replace(/^[\s.,;:!—–\-۔،]+/, '').replace(/^\((.*)\)[\s.۔]*$/, '$1').trim();
    if (TF_YES.test(why) || TF_NO.test(why)) why = '';
    return {yes, word: m[1], why};
  }
  // the question an Ans button belongs to, and whether it is a true / false question (and the button is on one of its statements)
  function tfContext(btn) {
    const q = btn.closest('[class$="-q"],[class*="-q "],.lesson-question,li');
    if (!q) return null;
    const own = q.cloneNode(true); own.querySelectorAll('.sb-solve,button,[class*="-tr"],.sb-tri-drawer').forEach(x => x.remove());
    if (!TF_Q.test((own.textContent || '').slice(0, 400))) return null;
    const part = btn.closest('[class~="m6-part"],[class$="-part"],li');
    return {q, part: part && part !== q && q.contains(part) ? part : null};
  }
  // returns null when this is not a true / false statement; true when the mark was put in place; 'none' when no T / F is stored for it
  function fillTrueFalse(btn, panel, info, tf) {
    const lines = info.lines, med = panel._med;
    const line = lines[med.text] || lines.en || Object.values(lines)[0];
    const v = verdictOf(line) || Object.values(lines).map(verdictOf).find(Boolean);
    if (!v) return tf.part ? 'none' : null;           // a statement must never show a line that is not its own true / false answer
    const host = tf.part || sentenceOf(btn) || btn.parentElement;
    const mark = document.createElement('span');
    mark.className = 'sbs-fill sbs-tf sbs-enter ' + (v.yes ? 'sbs-tf-yes' : 'sbs-tf-no'); mark.dataset.blank = '';
    mark.innerHTML = (v.yes ? '✔ ' : '✘ ') + esc(v.word.length === 1 && /[a-z]/i.test(v.word) ? (v.yes ? 'T' : 'F') : v.word);
    // an empty bracket or a dash in the statement is where the mark is written
    const slot = blanksOf(host, n => ownTextNode(n, host)).concat((() => {
      const out = [], w = document.createTreeWalker(host, NodeFilter.SHOW_TEXT);
      for (let n; (n = w.nextNode());) { if (!ownTextNode(n, host)) continue; const m = /\(\s*\)|\[\s*\]/.exec(n.data); if (m) out.push({node: n, at: m.index, len: m[0].length}); }
      return out;
    })())[0];
    if (slot) {
      const n = slot.node, after = n.splitText(slot.at);
      mark.dataset.blank = after.data.slice(0, slot.len); after.data = after.data.slice(slot.len);
      n.parentNode.insertBefore(mark, after);
    } else {
      const se = sentenceOf(btn);
      // right after the statement's words, before its 🔊 / Ans buttons
      const box = se && (host.contains(se) || se.contains(btn)) ? se : host;
      const first = [...box.children].find(e => e.matches('button') && !e.closest('.sb-solve'));
      if (first && first.parentElement === box) box.insertBefore(mark, first);
      else if (se && host.contains(se)) se.after(mark); else btn.before(mark);
    }
    btn._fills = [mark];
    btn._remark = v.why;
    return true;
  }
  function fillQuestion(btn, panel, info) {
    btn._partial = false;
    const tf = tfContext(btn);
    if (tf) { const r = fillTrueFalse(btn, panel, info, tf); if (r !== null) return r; }
    let se = sentenceOf(btn), host = se || btn.parentElement; if (!host) return false;
    const med = panel._med, lines = info.lines;
    let main = blanksOf(host, n => ownTextNode(n, host));
    if (!main.length && se) {
      // the Ans button sits in the question's last sentence ("(cry)") while the dash is in an earlier one: look in the whole question
      const q = se.closest('[class$="-q"],[class*="-q "],[class~="m6-part"],[class$="-part"],li,p');
      if (q) { const qb = blanksOf(q, n => ownTextNode(n, q)); if (qb.length) { main = qb; host = q; se = null; } }
    }
    if (!main.length) return fillTable(btn, panel, info, host);
    const mainLang = ((se && se.getAttribute('lang')) || '').slice(0, 2) || med.text;
    let line = lines[mainLang] || lines[med.text] || lines.en || Object.values(lines)[0];
    // "laughed (opposite of cry)": the word goes into the dash, the remark is shown under the question
    const remark = line && /\S\s*\(([^()]{2,})\)\s*$/.exec(line);
    if (remark) { btn._remark = remark[1]; line = line.slice(0, remark.index + 1).trim(); } else btn._remark = '';
    if (!line || line.length > 90) return false;                           // a paragraph does not go into a dash: it shows under the question
    const vals = splitAnswer(line, main.length);
    if (vals.length !== main.length) return false;
    btn._fills = fillBlanks(main, vals, v => panel._inline(v, false));
    // the translation lines of the same sentence carry the same dash: fill each with the answer in its own language
    const tr = se && [se.nextElementSibling].concat([...(se.parentElement ? se.parentElement.children : [])]).find(e => e && TR_RX.test(classOf(e)));
    if (tr) [...tr.querySelectorAll('p[lang]')].forEach(p => {
      const l = p.getAttribute('lang'), v = lines[l]; if (!v) return;
      const bl = blanksOf(p, n => !n.parentElement.closest('[class*="-lang"]'));
      const vs = splitAnswer(v, bl.length);
      if (bl.length && vs.length === bl.length) btn._fills = btn._fills.concat(fillBlanks(bl, vs, x => panel._inline(x, false)));
    });
    return true;
  }
  // the explanation of a plain answer, in the language of the book, under the answer
  function explainHtml(panel) {
    return panel._steps.map((s, i) => {
      const t = stepText(panel, i); if (!t) return '';
      return `<p class="sbs-exp" dir="${dirOf(t, panel)}">📖 ${panel._inline(t, false)}</p>`;
    }).join('');
  }
  // Answers written by SpaceBook carry no label of their own (owner, 2026-11-04: remove "SpaceBook answer (the textbook prints no answers):" and
  // "SpaceBook explanation · not printed in the textbook" from every answer). The data of many books still begins its answers with the label,
  // so it is taken off here, for every book at once; a printed (book) answer is still marked as the textbook's.
  const LABEL = /^\s*SpaceBook\s+(?:model\s+)?(?:answer|explanation)(?:\s*\((?:the textbook prints no answers?|not printed in the textbook)\))?\s*[:：]\s*/i;
  function scrub(v) {
    if (typeof v === 'string') return v.replace(LABEL, '');
    if (Array.isArray(v)) return v.map(scrub);
    if (v && typeof v === 'object') { const o = {}; Object.keys(v).forEach(k => { o[k] = scrub(v[k]); }); return o; }
    return v;
  }
  const flat = h => String(h || '').replace(/<[^>]+>/g, ' ').replace(/[📖✅]/gu, '').replace(/\s+/g, ' ').trim();
  function toggleInPlace(btn, sol, cfg) {
    sol = scrub(sol);
    const panel = panelFor(btn);
    const closing = btn.getAttribute('aria-expanded') === 'true';
    if (closing) { unfill(btn); panel.hidden = true; btn.setAttribute('aria-expanded', 'false'); return; }
    const med = medium(rootOf(btn));
    const declared = cfg && cfg.langs ? String(cfg.langs).split(',') : (btn.dataset.langs ? btn.dataset.langs.split(',') : null);
    const info = analyse(sol, med, declared);
    panel.classList.add('sb-solve', 'sbs-inline');
    Object.assign(panel, {_sol: sol, _med: med, _declared: declared, _inline: (cfg && cfg.inline) || esc, _plain: (cfg && cfg.plain) || defaultPlain,
      _lang: med.text, _steps: info.steps, _lines: info.lines, _note: info.note});
    const filled = fillQuestion(btn, panel, info);
    if (filled === 'none') {
      const ur = med.text !== 'en';
      panel.innerHTML = `<p class="sbs-note" dir="${ur ? 'rtl' : 'ltr'}">${ur ? 'اس بیان کا درست / غلط جواب ابھی درج نہیں۔' : 'The true / false answer of this statement is not written yet.'}</p>`;
      panel.hidden = false; btn.setAttribute('aria-expanded', 'true');
      return;
    }
    const src = (() => { const n = info.note, l = n[med.text] ? med.text : Object.keys(n)[0], t = l ? cleanNote(n[l]) : ''; return t ? `<p class="sbs-exp" dir="${LANG[l].dir}">📖 ${panel._inline(t, false)}</p>` : ''; })();
    const foot = sol.src === 'book' ? '<p class="sbs-note" dir="ltr">Printed answer from the textbook</p>' : '';
    const remark = filled && btn._remark ? `<p class="sbs-exp" dir="${dirOf(btn._remark, panel)}">📖 ${panel._inline(btn._remark, false)}</p>` : '';
    const fin = filled && !btn._partial ? '' : finalHtml(panel), rest = remark + explainHtml(panel) + src;
    const cut = fin && flat(rest).length > flat(fin).length && flat(rest).startsWith(flat(fin));      // a cut-off copy ("The Holy") of the answer below
    panel.innerHTML = (fin && !cut ? `<div class="sbs-final">${fin}</div>` : '') + rest + foot;
    panel.hidden = false;
    btn.setAttribute('aria-expanded', 'true');
  }

  // Open or close the panel that belongs to an Ans button. cfg: {inline, plain, langs}
  // Owner fix 9 (Classes 8 → 1 and any maths answer without hand-written ones): Given and Required in the book's own words, read from the
  // question the Ans button belongs to — the part's text is what is given, the question's instruction what is required (the rule the
  // Class 11 detail file used). Formulas come back as $TeX$ from KaTeX's annotation; buttons, translations and other parts are left out.
  // the TeX of a KaTeX annotation; a page that turned "\frac" into fraction spans inside it gives them back as \frac{a}{b}
  function texOf(el) {
    let t = '';
    for (const n of el.childNodes) {
      if (n.nodeType === 3) t += n.data;
      else if (n.nodeType === 1 && n.classList.contains('math-fraction')) {
        const a = n.querySelector('.math-fraction-numerator'), b = n.querySelector('.math-fraction-denominator');
        t += '\\frac{' + (a ? texOf(a) : '') + '}{' + (b ? texOf(b) : '') + '}';
      } else if (n.nodeType === 1) t += texOf(n);
    }
    return t;
  }
  function textOf(root) {
    let out = '';
    const walk = el => {
      for (const n of el.childNodes) {
        if (n.nodeType === 3) { out += n.data; continue; }
        if (n.nodeType !== 1) continue;
        if (n.classList.contains('katex')) { const a = n.querySelector('annotation[encoding="application/x-tex"]'); if (a) out += ' $' + texOf(a).trim() + '$ '; continue; }
        if (n.matches('button,script,style,template,svg,.sb-solve,.sbs-fill,.sbq,[id^="sent-trans-"],[class$="-qno"],[class*="-parts"],[class~="m6-part"],[class$="-part"],[class*="-tr"]') || n.hidden) continue;
        walk(n);
      }
    };
    walk(root);
    return out.replace(/\s+/g, ' ').replace(/^\(?[ivx]+\)\s*|^\(?[a-z]\)\s*/i, '').trim();
  }
  function givenReqOf(btn) {
    try {
      const q = btn.closest('[class$="-q"]');
      if (!q || !/^m\d+-q$/.test(q.className.split(/\s+/).find(c => /-q$/.test(c)) || '')) return null;
      const part = btn.closest('[class$="-part"]');
      const req = textOf(q), given = part && q.contains(part) ? textOf(part) : '';
      if (!req || req.length > 400) return null;
      return given && given !== req && given.length <= 300 ? {req, given: {en: given}} : {req};
    } catch (e) { return null; }
  }
  function toggle(btn, sol, cfg) {
    addCss();
    sol = scrub(sol);
    if (sol && !hasMaths(sol) && inPlaceBook() && !isMathBook()) return toggleInPlace(btn, sol, cfg);
    const panel = panelFor(btn);
    const open = panel.hidden || !panel._sol;
    if (!open) { if (panel.classList.contains('sbs-fs')) setFs(panel, false); panel.hidden = true; btn.setAttribute('aria-expanded', 'false'); stop(panel); return; }
    panel.classList.remove('sbs-inline');                          // a maths solution opens the answer window (sb_book_spread.js)
    panel._btn = btn;                                              // the window gives the button back its closed look when it closes
    panel.hidden = false;
    btn.setAttribute('aria-expanded', 'true');
    panel.classList.add('sb-solve');
    if (!sol) { panel.innerHTML = '<p class="sbs-help">Answer not available.</p>'; return; }
    if (isMathBook() && hasMaths(sol) && !sol.given && !sol.req) { const gr = givenReqOf(btn); if (gr) sol = Object.assign({}, sol, gr); }
    const med = medium(rootOf(btn));
    const declared = cfg && cfg.langs ? String(cfg.langs).split(',') : (btn.dataset.langs ? btn.dataset.langs.split(',') : null);
    const info = analyse(sol, med, declared);
    Object.assign(panel, {_sol: sol, _med: med, _declared: declared, _inline: (cfg && cfg.inline) || esc, _plain: (cfg && cfg.plain) || defaultPlain,
      _lang: med.text, _i: -1, _playing: true, _voice: false});
    panel._steps = info.steps;
    panel._lines = info.lines;
    panel._note = info.note;
    const hasSteps = panel._steps.length > 0;
    const inl = panel._inline;
    panel.innerHTML = `<div class="sbs-top"><span class="sbs-title" title="${esc(hasSteps ? LANG[med.label].explain : LANG[med.label].label)}" aria-hidden="true">🧑‍🏫</span>
      <span class="sbs-langs" role="group" aria-label="Language">${Object.keys(LANG).map(k => `<button type="button" data-l="${k}" lang="${k}" title="${LANG[k].name}" aria-label="${LANG[k].name}" aria-pressed="${k === med.text}">${k.toUpperCase()}</button>`).join('')}</span>
      <span class="sbs-tools" role="group" aria-label="Tools">${hasSteps ? `<button type="button" data-a="voice" aria-pressed="false" title="Read aloud" aria-label="Read aloud">${sicon('voice')}</button>` : ''}<button type="button" data-a="fs" aria-pressed="false" title="Full screen" aria-label="Full screen">${sicon('fs')}</button></span></div>
      <div class="sbs-body" dir="${LANG[med.text].dir}">
      ${hasSteps ? `<ol class="sbs-steps">${panel._steps.map(s => `<li class="sbs-step${s.m && !s.h && !s.r && !Array.isArray(s.m) ? ' sbs-hasm' : ''}${s.h || s.r || Array.isArray(s.m) ? ' sbs-lay' : ''}" hidden>${s.h ? `<div class="sbs-h">${inl(s.h, false)}</div>` : ''}<span class="sbs-teacher" aria-hidden="true">🧑‍🏫</span><div class="sbs-say" aria-live="polite"></div>${[].concat(s.m || []).map(m => `<div class="sbs-show" hidden>${inl('$$' + (s.h || s.r || Array.isArray(s.m) ? '\\begin{gathered}' + m + '\\end{gathered}' : m) + '$$', false)}</div>`).join('')}${s.svg ? `<div class="sbs-show" hidden>${s.svg}</div>` : ''}${s.r ? `<div class="sbs-show sbs-res" hidden><span aria-hidden="true">✓</span> ${inl('$' + s.r + '$', false)}</div>` : ''}</li>`).join('')}</ol>` : ''}
      <p class="sbs-src"></p>
      <div class="sbs-final"${hasSteps ? ' hidden' : ''}>${finalHtml(panel)}</div>
      ${sol.src === 'book' ? '<p class="sbs-note" dir="ltr">Printed answer from the textbook</p>' : ''}</div>`;
    // a "draw / sketch / plot the graph" question shows its graph under the answer (js/sb_auto_graph.js)
    if (window.SBAutoGraph) { try { window.SBAutoGraph.attach(panel, btn); } catch (e) { /* never break the panel */ } }
    // Visual reasoning (additive): when the English steps hold equations, offer the animated board next to the language buttons
    if (hasSteps && window.SBVR && window.SBVR.autoFromSolve) { try { window.SBVR.autoFromSolve(panel, panel._steps, declared, slots); } catch (e) { /* never break the panel */ } }
    const playBtn = panel.querySelector('[data-a="play"]');
    const pause = () => { panel._playing = false; if (playBtn) playBtn.textContent = '▶ Play'; };
    const setLang = l => {
      panel._lang = l;
      panel.querySelector('.sbs-body').dir = LANG[l].dir;
      panel.querySelectorAll('.sbs-langs [data-l]').forEach(x => x.setAttribute('aria-pressed', String(x.dataset.l === l)));
      panel.querySelectorAll('.sbs-step').forEach((li, i) => { if (!li.hidden) setSay(panel, li, i); });
      panel.querySelector('.sbs-final').innerHTML = finalHtml(panel);
      showNote(panel);
    };
    panel.querySelector('.sbs-langs').onclick = e => {
      const b = e.target.closest('button'); if (!b) return;
      setLang(b.dataset.l);
      if (b.dataset.l === 'ar') prepareArabic(panel).then(() => { if (panel._lang === 'ar') setLang('ar'); });
    };
    const ctl = panel.querySelector('.sbs-tools');
    if (ctl) ctl.onclick = e => {
      const b = e.target.closest('button'); if (!b) return;
      const a = b.dataset.a, n = panel._steps.length;
      if (a === 'fs') return setFs(panel, !panel.classList.contains('sbs-fs'));
      if (a === 'play') { panel._playing = !panel._playing; playBtn.textContent = panel._playing ? '⏸ Pause' : '▶ Play'; if (panel._playing && !panel._busy) advance(panel); }
      if (a === 'next') { pause(); finish(panel); advance(panel); }
      if (a === 'all') { stop(panel); pause(); finish(panel); while (panel._i < n - 1) reveal(panel, ++panel._i, true); advance(panel); }
      if (a === 'restart') { stop(panel); panel.querySelectorAll('.sbs-step').forEach(x => { x.hidden = true; x.classList.remove('cur'); }); panel.querySelector('.sbs-final').hidden = true; panel._i = -1; panel._playing = true; playBtn.textContent = '⏸ Pause'; advance(panel); }
      if (a === 'voice') { panel._voice = !panel._voice; b.setAttribute('aria-pressed', String(panel._voice)); if (!panel._voice && window.speechSynthesis) speechSynthesis.cancel(); else if (panel._voice && window.speechSynthesis) { speechSynthesis.cancel(); const u = new SpeechSynthesisUtterance(panel._steps.map((_, k) => panel._plain(stepText(panel, k))).join('. ')); const v = speechSynthesis.getVoices().find(x => x.lang.toLowerCase().startsWith(LANG[panel._lang].voice)); if (v) { u.voice = v; u.lang = v.lang; } u.rate = .9; speechSynthesis.speak(u); } }
    };
    showNote(panel);
    // the whole written solution shows at once (no word-by-word typing); the animated board is a separate tab
    if (hasSteps) {
      panel._playing = false;
      panel._steps.forEach((_, k) => { panel._i = k; reveal(panel, k, true); });
      panel.querySelectorAll('.sbs-step').forEach(x => x.classList.remove('cur'));
      panel.querySelector('.sbs-final').hidden = false;
    }
  }
  // Urdu/Pashto text reads right to left; English and bare numbers follow the selected tab
  const dirOf = (text, panel) => { const k = kind(text); return isRtl(k) ? 'rtl' : k === 'en' ? 'ltr' : LANG[panel._lang].dir; };
  function stop(panel) { clearTimeout(panel._t); clearInterval(panel._type); panel._busy = false; if (window.speechSynthesis) speechSynthesis.cancel(); }
  function setSay(panel, li, i) {
    const say = li.querySelector('.sbs-say');
    say.dir = dirOf(stepText(panel, i), panel);
    say.innerHTML = panel._inline(stepText(panel, i), false);
  }
  function finish(panel) {
    clearInterval(panel._type); clearTimeout(panel._t); panel._busy = false;
    const li = panel.querySelectorAll('.sbs-step')[panel._i];
    if (!li) return;
    setSay(panel, li, panel._i);
    li.querySelectorAll('.sbs-show').forEach(x => { x.hidden = false; });
  }
  function reveal(panel, i, instant) {
    const items = panel.querySelectorAll('.sbs-step');
    items.forEach(x => x.classList.remove('cur'));
    const li = items[i];
    li.hidden = false; li.classList.add('cur', 'sbs-enter');
    if (instant || reduced()) { setSay(panel, li, i); li.querySelectorAll('.sbs-show').forEach(x => { x.hidden = false; }); if (!instant) after(panel, li); return; }
    li.scrollIntoView({block: 'nearest', behavior: 'smooth'});
    const say = li.querySelector('.sbs-say');
    const p = panel._plain(stepText(panel, i));
    say.dir = dirOf(p, panel);
    let k = 0;
    panel._busy = true;
    say.textContent = '';
    panel._type = setInterval(() => {
      k += 2;
      say.textContent = p.slice(0, k);
      if (k < p.length) return;
      clearInterval(panel._type);
      setSay(panel, li, i);
      li.querySelectorAll('.sbs-show').forEach(x => { x.hidden = false; x.classList.add('sbs-pop'); });
      after(panel, li);
    }, 28);
  }
  function after(panel, li) {
    const done = () => { panel._busy = false; if (panel._playing) panel._t = setTimeout(() => advance(panel), li.querySelector('.sbs-show') ? 1600 : 900); };
    if (panel._voice && window.speechSynthesis) {
      const u = new SpeechSynthesisUtterance(panel._plain(stepText(panel, panel._i)));
      const v = speechSynthesis.getVoices().find(x => x.lang.toLowerCase().startsWith(LANG[panel._lang].voice));
      if (v) { u.voice = v; u.lang = v.lang; }
      u.rate = .9; u.onend = done; u.onerror = done;
      speechSynthesis.speak(u);
    } else done();
  }
  function advance(panel) {
    if (panel.hidden) return;
    if (panel._i >= panel._steps.length - 1) {
      const fin = panel.querySelector('.sbs-final');
      fin.hidden = false; fin.classList.add('sbs-pop');
      panel.querySelectorAll('.sbs-step').forEach(x => x.classList.remove('cur'));
      return;
    }
    reveal(panel, ++panel._i, false);
  }
  // A reader shows this while its solutions file loads.
  function loading(btn, text) {
    addCss();
    const panel = panelFor(btn);
    panel.classList.add('sb-solve', 'sbs-inline');                 // no answer window yet: toggle() decides when the solution is in
    panel.hidden = false;
    panel.innerHTML = `<p class="sbs-help">${esc(text)}</p>`;
    return panel;
  }

  // ---- page decoration (called by sb_book_skin after it adds 🔊 buttons) ----
  function decorate(root) {
    if (!root || root.dataset.sbDecorated === '1') return;
    root.dataset.sbDecorated = '1';
    addCss();
    const med = medium(root);
    if (LANG[med.text].dir === 'rtl') { root.classList.add('sb-rtl'); root.dir = 'rtl'; }
    // translation lines: label and direction by the script actually written
    root.querySelectorAll('[class*="-tr"] > p').forEach(p => {
      const tag = p.querySelector('[class*="-lang"]');
      const c = p.cloneNode(true); c.querySelectorAll('[class*="-lang"],.c1-say').forEach(n => n.remove());
      const k = kind(c.textContent), dir = k === 'en' ? 'ltr' : isRtl(k) ? 'rtl' : '';
      if (!dir) return;
      p.dir = dir; p.style.textAlign = dir === 'ltr' ? 'left' : 'right'; p.style.direction = dir;
      if (LANG[k]) { p.lang = k; if (tag) tag.textContent = LANG[k].name; }
    });
    // Ans buttons: medium label, placed right after the 🔊 of the sentence they answer
    root.querySelectorAll('.sb-ans').forEach(b => {
      b.textContent = LANG[med.label].btn;
      panelFor(b);
      let prev = b.previousElementSibling;
      while (prev && /-tr\b/.test(prev.className)) prev = prev.previousElementSibling;
      if (!prev) return;
      const says = prev.matches('.c1-say') ? [prev] : prev.querySelectorAll('.c1-say');
      const say = says[says.length - 1];
      if (say) say.after(b);
    });
  }

  window.SBSolve = {toggle, loading, panelFor, decorate, medium, kind, slots, analyse, LANG, IN_PLACE, hasMaths};
})();
