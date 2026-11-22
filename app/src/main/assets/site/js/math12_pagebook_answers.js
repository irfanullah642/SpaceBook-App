/* Class 12 Maths page book: attach the worked solutions and answers of the exercise bank (MATH_12_DATA, problems[].steps/answer)
 * to the matching page-book questions, so "Show answers & solutions" has something to show.
 * Page-book exercise "3.1" <-> bank "Exercise 3.1"; "Review 3" <-> bank "Review Exercise 3"; questions match by number. */
(function () {
  'use strict';
  const PB = window.CLS12_BOOKS && window.CLS12_BOOKS.math, BANK = window.MATH_12_DATA;
  if (!PB || !PB.units || !Array.isArray(BANK)) return;
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  // the bank writes maths as \( .. \); the book reader typesets $ .. $
  const tex = s => String(s == null ? '' : s).replace(/\\\((.+?)\\\)/g, '$$$1$$');
  const exKey = t => { const m = /^(?:Review Exercise|Review)\s+(\d+)$/i.exec(t) || /^Exercise\s+(\d+(?:\.\d+)?)$/i.exec(t); return m ? (/^Review/i.test(t) ? 'R' : '') + m[1] : null; };
  // the detailed solutions (js/math12_solutions_detail.js), read once
  let DETAIL = {};
  try { if (typeof MATH12_DETAIL === 'object' && MATH12_DETAIL) DETAIL = MATH12_DETAIL; } catch (e) { DETAIL = {}; }
  // a detail step is a sentence, or {h: step title, en: sentence, m: maths line(s), r: the step's result} (the laid-out form, js/sb_solve.js)
  const stepOf = s => typeof s === 'string' ? {en: tex(s)} : Object.assign({}, s, {en: tex(s.en || '')});
  // The bank exercises of a chapter, read the first time an exercise of that unit is looked up: the page book and the bank are split per
  // chapter (js/core/lazy.js SBChapter), and reading every chapter's exercises as the book loaded downloaded every chapter file.
  // "3.1" / "R3" are looked up in chapter 3; a chapter whose file is already here is searched too, as before.
  const S = window.SBChapter && SBChapter.ready && SBChapter.pending ? SBChapter : null;
  const bankFor = new Map(), indexed = new Set();
  const indexChapter = ch => {
    if (!ch || indexed.has(ch)) return;
    indexed.add(ch);
    (ch.exercises || []).forEach(ex => { const k = exKey(String(ex.title || ex.exercise || '').trim()); if (k && !bankFor.has(k)) bankFor.set(k, ex); });
  };
  const bankOf = k => {
    if (!bankFor.has(k)) indexChapter(BANK.find(c => String(c.number) === String(k).replace(/^R/, '').split('.')[0]));
    if (!bankFor.has(k)) BANK.forEach(c => { if (!S || !S.pending(c)) indexChapter(c); });
    return bankFor.get(k);
  };
  // "(a) .. (b) .." bank steps/answers -> one solution per part; steps before the first marker are shared by all parts,
  // unmarked steps after a marker continue that part. Returns null unless every part is found.
  const LET = /^\(?([a-z])\)\s*/i;
  const splitParts = (q, steps, answer) => {
    const parts = q.parts || [];
    if (parts.length < 2) return null;
    const key = pt => String(pt.no || '').replace(/[.)\s]/g, '').toLowerCase();
    const keys = parts.map(key);
    if (keys.some(k => !/^[a-z]$/.test(k))) return null;
    const shared = [], by = {};
    let cur = null;
    // a step may carry several parts: "(c) ... (d) ..." -> one piece each
    const pieces = [], tail = [];
    steps.forEach(s => s.split(/\s+(?=\([a-z]\)\s)/i).forEach(x => pieces.push(x)));
    // one step per sentence ("set x − 3 = 0. The vertex is (3, 0); ... Plot ...": three steps, not one line), and a closing line about every
    // part ("All four functions are defined ...") belongs to each part, not only the last one
    const sentences = s => s.split(/(?<=[.;])\s+(?=[A-Z(])/).map(x => x.trim()).filter(Boolean);
    const ALL = /^(?:all|both|each|every|in (?:all|each)|for (?:all|each|every))\b/i;
    pieces.forEach(s => {
      const m = LET.exec(s);
      if (m && keys.indexOf(m[1].toLowerCase()) >= 0) { cur = m[1].toLowerCase(); (by[cur] = by[cur] || []).push(...sentences(s.replace(LET, ''))); }
      else if (cur && ALL.test(s.trim())) tail.push(s);
      else if (cur) by[cur].push(...sentences(s));
      else shared.push(s);
    });
    const own = {};
    keys.forEach(k => { if (by[k]) { own[k] = by[k][by[k].length - 1]; by[k].push(...tail); } });
    const ans = {};
    answer.split(/(?:^|[;,.]\s+)(?=\(?[a-z]\)\s)/i).forEach(seg => { const m = LET.exec(seg.trim()); if (m) ans[m[1].toLowerCase()] = seg.trim().replace(LET, '').replace(/[;\s]+$/, ''); });
    if (keys.some(k => !by[k] || !by[k].length)) return null;
    return keys.map(k => ({steps: shared.concat(by[k]).map(s => ({en: s})), answer: ans[k] || own[k]}));
  };
  let n = 0;
  const walk = (list, fn) => (list || []).forEach(b => { fn(b); if (b.blocks) walk(b.blocks, fn); });
  const attachUnit = u => (u.sections || []).forEach(sec => walk(sec.blocks, ex => {
    if (ex.t !== 'exercise') return;
    const k = exKey(/^\d/.test(String(ex.id)) ? 'Exercise ' + ex.id : String(ex.id).replace(/^Review\s*/i, 'Review Exercise '));
    const bank = k && bankOf(k);
    if (!bank) return;
    const byNo = new Map((bank.problems || []).map(p => [String(p.qNo).replace(/\.$/, ''), p]));
    walk(ex.blocks, q => {
      if (q.t !== 'q' || q.solId) return;
      const no = String(q.no).replace(/\.$/, '');
      // a number the book printed twice ("10 … 10") is kept by the bank as qNo "10 (repeated)" with id …-q11
      const p = byNo.get(no) || (bank.problems || []).find(b => /-q(\d+)$/.test(b.id) && b.id.endsWith('-q' + no));
      if (!p || !(p.steps && p.steps.length || p.answer)) return;
      const steps = (p.steps || []).map(tex), answer = tex(p.answer || '');
      const sid = 'c12math-bank-' + p.id;
      // the detailed solution of this problem, where one is written (js/math12_solutions_detail.js): it replaces the short bank steps
      const det = DETAIL[p.id];
      if (det && det.parts && q.parts && q.parts.length) {
        const letter = pt => String(pt.no || '').replace(/[.)\s]/g, '').toLowerCase();
        if (q.parts.every(pt => det.parts[letter(pt)])) {
          q.parts.forEach((pt, i) => { const d = det.parts[letter(pt)], id = sid + '-' + i; SOL[id] = {steps: d.steps.map(stepOf), answer: tex(d.answer || '')}; pt.solId = id; n++; });
          return;
        }
      }
      if (det && det.steps) { SOL[sid] = {steps: det.steps.map(stepOf), answer: tex(det.answer || '')}; q.solId = sid; n++; return; }
      if (det && det.parts && !(q.parts && q.parts.length)) {     // the book prints it as one question: the parts one after another
        const ks = Object.keys(det.parts);
        SOL[sid] = {steps: [].concat(...ks.map(k => det.parts[k].steps.map((s, i) => { const o = stepOf(s); if (!i) o.en = '(' + k + ') ' + o.en; return o; }))),
          answer: tex(ks.map(k => '(' + k + ') ' + (det.parts[k].answer || '')).join('; '))};
        q.solId = sid; n++; return;
      }
      const own = splitParts(q, steps, answer);
      if (own) {   // every part (a, b, c ...) gets its own step-by-step answer
        q.parts.forEach((pt, i) => { const id = sid + '-' + i; SOL[id] = own[i]; pt.solId = id; n++; });
        return;
      }
      SOL[sid] = {steps: steps.map(s => ({en: s})), answer};
      q.solId = sid;
      n++;
    });
    window.MATH12_PAGEBOOK_ANSWERS = n;
  }));
  // each page-book unit when its own chapter file is read
  PB.units.forEach(u => (S ? S.ready(u, attachUnit) : attachUnit(u)));
  window.MATH12_PAGEBOOK_ANSWERS = n;
})();
