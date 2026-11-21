/* Class 9 Physics (KPTBB): the end-of-unit Exercise of every unit made interactive (owner fix #18, 2026-11-04).
 * The book has no page book for Class 9 Physics; its Solved Exercises tab draws the printed exercise from the source sections of
 * DATA.physChapters[].sections (codes source-uN-exercise-*, source-u3-*, exN-*) through renderScienceSourceLayout() in js/app.js.
 * Those were plain text: MCQ options as boxes, no key, and no Ans on any question. This file wraps that renderer for the English
 * column of those sections only and draws:
 *   • every MCQ as the shared A–D card of js/sb_mcq.js, with its key and a "why" in English, Urdu and Pashto;
 *   • every conceptual / comprehensive question with an Ans button (js/sb_solve.js), answer written by hand: "EN || UR || PS",
 *     points joined by ¶ (the answer-pedagogy format);
 *   • every numerical with an Ans: the worked steps of js/calc_steps_phys9.js (Units 1, 2, 8, 9) or the steps written below.
 * Note: DATA.physChapters[].textbookExercise of Units 3-7 is not the printed exercise (generic questions); the printed text in
 * the source sections is what is shown and answered here. Loaded after js/app.js and js/calc_steps_phys9.js. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  // A[unit] = {m: {n: [key 0-3, why EN, why UR, why PS]}, s: {n: 'EN || UR || PS'}, l: {...}, n: {n: sol | 'EN || UR || PS'}}
  const A = {};
  const unit = (u, data) => { A[u] = Object.assign(A[u] || {}, data); };

  const esc = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
  const inline = text => {
    const lm = typeof SpaceBookLessonMath !== 'undefined' ? SpaceBookLessonMath : null;
    if (!lm) return esc(text);
    return lm.mathParts(String(text || '')).map(p => (p.latex === undefined ? esc(p.text) : lm.renderMath(p))).join('');
  };
  const unitOf = sec => { const m = String(sec && sec.code || '').match(/^(?:source-u(\d)-|ex(\d)-)/); return m ? Number(m[1] || m[2]) : 0; };
  const isEx = sec => /^(?:source-u\d-exercise-|ex\d-|source-u3-(?:mcqs|conceptual|summary|numericals)-p10\d$)/.test(String(sec && sec.code || ''));
  const kindOfCode = code => /mcq/.test(code) ? 'm' : /conc/.test(code) ? 's' : /comp|summary/.test(code) ? 'l' : /num/.test(code) ? 'n' : '';
  const kindOfHeading = t => /^(?:EXERCISE\s*[—-]\s*)?MULTIPLE CHOICE/i.test(t) ? 'm' : /^CONCEPTUAL QUESTIONS/i.test(t) ? 's'
    : /^COMPREHENSIVE QUESTIONS/i.test(t) ? 'l' : /^NUMERICAL QUESTIONS/i.test(t) ? 'n' : /^WEB LINKS/i.test(t) ? 'w' : '';
  const QNUM = /^(\d+)(?:\s*\(printed \d+\))?\.\s+/;
  const PART = /^(?:[a-e]|i{1,3}|iv)[.)]\s+/;

  // "Stem A. one B. two C. three D. four" (D may lack its dot: Unit 7 Q7)
  function inlineOpts(text) {
    const m = String(text).match(/^([\s\S]*?)\s+A\.\s+([\s\S]+?)[;,]?\s+B\.\s+([\s\S]+?)[;,]?\s+C\.\s+([\s\S]+?)[;,]?\s+D\.?\s+([\s\S]+?)\.?$/);
    return m ? {stem: m[1], opts: [m[2], m[3], m[4], m[5]]} : null;
  }
  // Unit 3: the printed page is kept as three or four blocks; split them into headings and questions
  function splitBlocks(paras) {
    const out = [];
    paras.forEach(p => {
      const t = String(p.text || '');
      if (!/\d+\.\s/.test(t) || /^https?:/.test(t)) { out.push(p); return; }
      t.split(/(?=\b(?:CONCEPTUAL QUESTIONS|COMPREHENSIVE QUESTIONS|NUMERICAL QUESTIONS|WEB LINKS)\b)/).forEach(chunk => {
        const head = chunk.match(/^((?:CONCEPTUAL|COMPREHENSIVE|NUMERICAL) QUESTIONS[^:]*:|WEB LINKS:)\s*/);
        if (head) { out.push({text: head[1].replace(/:$/, '')}); chunk = chunk.slice(head[0].length); }
        if (/^WEB LINKS/.test(head && head[1] || '')) { out.push({text: chunk.trim()}); return; }
        chunk.split(/(?<=[.?!:])\s+(?=\d+\.\s)/).forEach(q => { q = q.trim(); if (q) out.push({text: q}); });
      });
    });
    return out;
  }
  // "A 30 kg; B 30 N; C 294 N; D 9.8 N/kg." (Unit 3 blocks)
  function semiOpts(text) {
    const m = String(text).match(/^([\s\S]*?[:?])\s+A\s+([^;]+);\s+B\s+([^;]+);\s+C\s+([^;]+);\s+D\s+([^;]+?)\.?$/);
    return m ? {stem: m[1], opts: [m[2], m[3], m[4], m[5]]} : null;
  }

  const sentence = (p, key, idx) => (typeof renderInteractiveParagraphHtml === 'function'
    ? renderInteractiveParagraphHtml(p.text || '', p.urdu || '', p.pashto || '', `p9x-${idx}-${key}`, true) : esc(p.text));
  const ansBtn = (u, k, n) => `<button type="button" class="sb-ans" data-p9="${u}:${k}:${n}" onclick="SBPhys9Ex.open(this)">Ans</button><div class="sb-solve" hidden></div>`;
  // Units 8-9: textbookExercise holds the printed questions with a worked key and English answers (Units 1-7 are written above)
  const data = () => window.DATA || (function () { try { return (0, eval)('DATA'); } catch (e) { return null; } })();
  const tb = u => { const D = data(), ch = D && (D.physChapters || []).find(c => c.num === u); return u >= 8 && ch && ch.textbookExercise || null; };
  const clean = t => String(t || '').replace(/^SpaceBook answer(?: \(not printed in the textbook\))?:\s*(?:\([A-D]\)\s*[^.]*\.\s*)?/, '');
  function keyOf(u, n) {
    const own = A[u] && A[u].m && A[u].m[n], q = tb(u) && (tb(u).mcqs || []).find(x => x.num === n);
    if (q && Number.isInteger(q.ans)) return [q.ans, clean(q.exp), own && own[2], own && own[3]];
    return own;
  }
  function mcqHtml(u, n, stem, opts, p) {
    const k = keyOf(u, n);
    const why = k ? `<p>${esc(k[1])}</p>` + (k[2] ? `<p dir="rtl" lang="ur">${esc(k[2])}</p>` : '') + (k[3] ? `<p dir="rtl" lang="ps">${esc(k[3])}</p>` : '') : '';
    const stemHtml = `<b>${n}.</b> ` + (p && p.urdu ? sentence({text: stem, urdu: (p.urdu || '').replace(/^\s*[\d۰-۹]+[.۔]\s*/, ''), pashto: (p.pashto || '').replace(/^\s*[\d۰-۹]+[.۔]\s*/, '')}, 'q' + n, u) : esc(stem));
    if (!window.SBMcq) return `<p>${stemHtml}</p>` + opts.map((o, i) => `<p>${'ABCD'[i]}. ${esc(o)}</p>`).join('');
    return SBMcq.html({stem: stemHtml, options: opts.map(esc), optionsText: opts, correct: k ? k[0] : undefined, explain: why, lang: 'en', src: 'p9', textbook: `phys9-${u}-${n}`});
  }

  function render(sec, paras, sectionIndex) {
    const u = unitOf(sec);
    // Unit 3 p101 starts with MCQs 10-11 before its CONCEPTUAL heading
    let kind = /^source-u3-conceptual/.test(sec.code) ? 'm' : kindOfCode(sec.code || '');
    const list = u === 3 ? splitBlocks(paras) : paras;
    const html = [];
    let pend = null;                       // the question whose Ans goes after its parts
    let mcq = null;                        // an MCQ whose options are the next paragraphs (Units 1, 2)
    const flushMcq = () => { if (mcq) { html.push(mcqHtml(u, mcq.n, mcq.stem, mcq.opts, mcq.p)); mcq = null; } };
    const flush = () => { flushMcq(); if (pend) { html.push(ansBtn(u, pend.k, pend.n)); pend = null; } };
    list.forEach((p, i) => {
      const t = String(p.text || '').trim();
      if (!t) return;
      const hk = kindOfHeading(t);
      if (hk) { flush(); kind = hk; html.push(`<p class="p9x-h"><b>${esc(t)}</b></p>`); return; }
      if (mcq && /^[A-D]\.\s/.test(t)) { mcq.opts.push(t.replace(/^[A-D]\.\s+/, '')); if (mcq.opts.length === 4) flushMcq(); return; }
      const q = t.match(QNUM);
      if (q && kind === 'm') {
        flush();
        const n = Number(q[1]), body = t.slice(q[0].length), io = inlineOpts(body) || semiOpts(body);
        if (io) html.push(mcqHtml(u, n, io.stem, io.opts, null));
        else mcq = {n, stem: body, opts: [], p};
        return;
      }
      if (q && (kind === 's' || kind === 'l' || kind === 'n')) {
        flush();
        html.push(`<div class="p9x-q">${sentence(p, i, sectionIndex)}</div>`);
        pend = {k: kind, n: Number(q[1])};
        return;
      }
      if (PART.test(t) && pend) { html.push(`<div class="p9x-part">${sentence(p, i, sectionIndex)}</div>`); return; }
      flush();
      html.push(`<p>${sentence(p, i, sectionIndex)}</p>`);
    });
    flush();
    return `<div class="p9x">${html.join('')}</div>`;
  }

  function solFor(u, k, n) {
    if (k === 'n' && SOL['c9phys-ex-' + u + '-' + n]) return SOL['c9phys-ex-' + u + '-' + n];
    let v = A[u] && A[u][k] && A[u][k][n];
    if (!v && (k === 's' || k === 'l') && tb(u)) {
      const q = (tb(u)[k === 's' ? 'sq' : 'lq'] || []).find(x => x.num === n);
      if (q && q.ans && !/^No answer/i.test(q.ans)) v = q.ans + (q.ansUrdu ? ' || ' + q.ansUrdu : '') + (q.ansPashto ? ' || ' + q.ansPashto : '');
    }
    if (!v) return null;
    return typeof v === 'string' ? {answer: v, steps: []} : v;
  }

  const prev = window.renderScienceSourceLayout;
  if (typeof prev === 'function') {
    window.renderScienceSourceLayout = function (sec, paras, lang, sectionIndex) {
      // the lesson view passes copies of the sections: match by code (source-uN-* / exN-*) in a Class 9 Physics view
      if (lang === 'en' && isEx(sec) && typeof state !== 'undefined' && state.selectedClass === 'cls9' && state.activeSubject === 'phys') {
        try { return render(sec, paras, sectionIndex); } catch (e) { console.warn('phys9 exercise', e); }
      }
      return prev.apply(this, arguments);
    };
  }

  window.SBPhys9Ex = {
    A, unit, render, solFor,
    has: (u, k, n) => !!solFor(u, k, n),
    open(btn) {
      const [u, k, n] = btn.dataset.p9.split(':');
      if (window.SBSolve) SBSolve.toggle(btn, solFor(Number(u), k, Number(n)), {inline, plain: t => String(t || '').replace(/\$/g, '')});
    }
  };
  const css = document.createElement('style');
  css.textContent = '.p9x-h{margin:.9rem 0 .4rem}.p9x-q{margin:.7rem 0 .3rem}.p9x-part{margin:.15rem 0 .15rem 1.4rem}.p9x .sbq{margin:.6rem 0}';
  document.head.appendChild(css);
})();
