/* Class 12 Statistics page book: attach the worked answers of the exercise bank (STAT_12_DATA[unit].class12Exercise, built by
 * js/class12_exercise_banks.js from js/stat12_exercise_banks.js) to the page-book questions (CLS12_BOOKS.stat), matched by their
 * printed wording. Before this the page book had no answers of its own and js/cls6_book_reader.js showed a textbook paragraph as
 * the "answer" (owner, 2026-11-03: a true/false statement answered with the mobile-phones question).
 * Loaded after stat12_exercise_banks.js; runs once. */
(function () {
  'use strict';
  // On lazy.html the page book (statistics_12_book_data.js) and STAT_12_DATA (stat_12_data.js) are 10 MB of lazy files: attach when the
  // page book runs, not while the page starts (that loaded both for every page and every book download). Without SBLazy: at once, as before.
  const attach = function () {
  const PB = window.CLS12_BOOKS && window.CLS12_BOOKS.stat;
  let DATA = null;
  try { DATA = window.STAT_12_DATA || (0, eval)('STAT_12_DATA'); } catch (e) { DATA = null; }
  if (!PB || !PB.units || !Array.isArray(DATA)) return;
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  // the words of a question without its number, maths delimiters, punctuation and case
  const key = s => String(s || '').replace(/\\(text|mathrm|hat|bar|overline|left|right|leq?|geq?|times|cdot|d?frac|sqrt|operatorname)\b/g, ' ').replace(/\$|\\\(|\\\)/g, ' ').replace(/^\s*(\(?[ivxlcdm]+\)|[ivxlcdm]+\.|\(?[a-z]\)|[a-z]\.|\d+(\.\d+)*[.)]?)\s+/i, '')
    .toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim().slice(0, 90);
  // The banks are read unit by unit: the page book and STAT_12_DATA are split per chapter (js/core/lazy.js SBChapter), and reading every
  // unit's bank as the book loaded downloaded every chapter file. A page-book unit is matched against the bank of its own unit, and
  // against the banks of the units whose files are here already.
  const S = window.SBChapter && SBChapter.ready && SBChapter.pending ? SBChapter : null;
  const byText = new Map(), indexed = new Set();
  let keys = [];
  const indexChapter = ch => {
    if (!ch || indexed.has(ch)) return;
    indexed.add(ch);
    const bank = ch.class12Exercise;
    if (!bank) return;
    ['mcqs', 'objective', 'shortQuestions', 'longQuestions', 'numericals'].forEach(cat => (bank[cat] || []).forEach(r => {
      const k = key(r.q);
      if (k.length >= 8 && !byText.has(k)) byText.set(k, r);
    }));
    keys = [...byText.keys()];
  };
  const indexFor = u => {
    indexChapter(DATA.find(ch => String(ch.number) === String(u.number)));
    DATA.forEach(ch => { if (!S || !S.pending(ch)) indexChapter(ch); });
  };
  const answerOf = r => {
    if (r.answer) return r.answer;
    if (Array.isArray(r.options) && typeof r.correct === 'number' && r.options[r.correct] != null) return (r.inline || r.options.length > 2 ? String.fromCharCode(97 + r.correct) + ') ' : '') + r.options[r.correct];
    return '';
  };
  let n = 0;
  const stem = t => String(t || '').split(/\s+\(a\)\s/)[0];
  // exact wording first; then the stem without its printed options; then a bank question that starts the same way (25+ letters)
  const find = t => {
    const k = key(t), ks = key(stem(t));
    if (byText.has(k)) return byText.get(k);
    if (byText.has(ks)) return byText.get(ks);
    const pre = ks.slice(0, 40);
    if (pre.length < 25) return null;
    const hit = keys.find(b => b.length >= 25 && (b.startsWith(pre) || pre.startsWith(b.slice(0, 40))));
    return hit ? byText.get(hit) : null;
  };
  const attach = (item, id, parent) => {
    if (item.solId && SOL[item.solId]) return;
    // a part with no record of its own takes its whole question's worked answer (the bank answers some questions as one)
    const r = find(item.en) || (parent ? find(parent.en) : null);
    if (!r) return;
    const steps = (r.steps || []).filter(Boolean).map(s => ({en: String(s)}));
    SOL[id] = {steps, answer: answerOf(r)};
    item.solId = id; n++;
  };
  const walk = (list, fn) => (list || []).forEach(b => { fn(b); if (b.blocks) walk(b.blocks, fn); });
  const attachUnit = (u, ui) => { indexFor(u); (u.sections || []).forEach((sec, si) => walk(sec.blocks, q => {
    if (q.t !== 'q') return;
    if (q.parts && q.parts.length) q.parts.forEach((p, pi) => attach(p, `c12stat-bank-${ui}-${si}-${q.no}-${pi}`, q));
    else attach(q, `c12stat-bank-${ui}-${si}-${q.no}`);
  })); window.STAT12_PAGEBOOK_ANSWERS = n; };
  // each unit when its own chapter file is read
  PB.units.forEach((u, ui) => (S ? S.ready(u, () => attachUnit(u, ui)) : attachUnit(u, ui)));
  window.STAT12_PAGEBOOK_ANSWERS = n;
  };
  if (window.SBLazy && SBLazy.afterLoad) SBLazy.afterLoad('js/statistics_12_book_data.js', attach); else attach();
})();
