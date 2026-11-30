/* sb-paperlib.js: the Papers library of Tests Preps (Irfan, 2026-11-30). Pure logic, no page code: it decides which unique papers every test can honestly give
 * from the MCQs SpaceBook really has, and which MCQs are in "Paper N". The Android app (PaperLib.kt) has the same rules, the same random generator and
 * the same seeds, so Paper N holds the same MCQs on the website and in the app.
 *
 * A paper is 100 MCQs in a fixed order (fewer only when the whole bank is smaller). Nothing is stored: a paper is its kind + test/book + number, and the
 * MCQs are worked out from the bank with a seeded shuffle (the seed is the text "kind:test:class:name", so the same paper number is always the same paper).
 *   Subject wise  (one book):   the book's MCQs are shuffled once and cut into papers of 100 that share NO MCQ. A last paper is added when 50 or more MCQs
 *                               are left over (it is filled up from the start of the shuffled list; at most 50 MCQs repeat, said on the paper's card).
 *   Class wise    (test+class): the MCQs of that class that fit the test, kept in the subject mix of the class (each paper has the same share of every
 *                               subject as the class has), papers share NO MCQ, at most CAP_CLASS papers.
 *   Mixed         (test):       the same, over all the classes together (each paper has each class's share), at most CAP_MIXED papers.
 *   Real past papers are the real papers themselves (they are not generated).
 * Counts are the honest size of the bank / 100 (rounded down), so a small bank gives one paper and a big one many; the caps keep the lists readable. */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(); else root.SBPaperLib = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';
  var SIZE = 100, CAP_CLASS = 20, CAP_MIXED = 30, MIN_TAIL = 50, MIN_PAPER = 20;

  // FNV-1a over UTF-16 units, then mulberry32: small, fast, identical on the website and in the app
  function seedOf(text) { var h = 0x811c9dc5 | 0; for (var i = 0; i < text.length; i++) { h ^= text.charCodeAt(i); h = Math.imul(h, 16777619); } return h | 0; }
  function rng(seed) {
    var a = seed | 0;
    return function () {
      a = (a + 0x6D2B79F5) | 0;
      var t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }
  function shuffled(list, seedText) {
    var a = list.slice().sort(), r = rng(seedOf(seedText));
    for (var i = a.length - 1; i > 0; i--) { var j = Math.floor(r() * (i + 1)); var t = a[i]; a[i] = a[j]; a[j] = t; }
    return a;
  }

  // how many papers one book of n MCQs gives: whole papers of 100, plus a last one when 50+ are left; a bank of 20-99 gives one short paper
  function subjectCount(n) {
    if (n < MIN_PAPER) return 0;
    var p = Math.floor(n / SIZE), rem = n - p * SIZE;
    if (p === 0) return 1;
    return p + (rem >= MIN_TAIL ? 1 : 0);
  }
  // the MCQ ids of Subject wise paper k (1-based) of a book: ids = every id of the book
  function subjectPaper(ids, seedText, k) {
    var n = ids.length, cnt = subjectCount(n);
    if (k < 1 || k > cnt) return [];
    var o = shuffled(ids, seedText);
    if (n < SIZE) return o;
    var from = (k - 1) * SIZE, out = o.slice(from, from + SIZE);
    for (var i = 0; out.length < SIZE; i++) out.push(o[i]);   // the last paper is filled up from the start
    return shuffled(out, seedText + ':o:' + k);
  }
  function subjectRepeat(n, k) { var cnt = subjectCount(n); return n >= SIZE && k === cnt && n - (cnt - 1) * SIZE < SIZE ? SIZE - (n - (cnt - 1) * SIZE) : 0; }

  // strata: {groupName: count}. Papers = floor(total/100) (1 when 20-99), capped. Each paper takes the same share of every group, shares add up to 100.
  function strataCount(groups, cap) {
    var total = 0; Object.keys(groups).forEach(function (g) { total += groups[g]; });
    if (total < MIN_PAPER) return 0;
    return Math.min(cap, Math.max(1, Math.floor(total / SIZE)));
  }
  function quotas(groups) {
    var keys = Object.keys(groups).filter(function (g) { return groups[g] > 0; }).sort(), total = 0, q = {}, left = SIZE, rows = [];
    keys.forEach(function (g) { total += groups[g]; });
    if (total <= SIZE) { keys.forEach(function (g) { q[g] = groups[g]; }); return q; }
    keys.forEach(function (g, i) { var x = groups[g] * SIZE / total, f = Math.floor(x); q[g] = f; left -= f; rows.push({g: g, fr: x - f, i: i}); });
    rows.sort(function (a, b) { return (b.fr - a.fr) || (a.i - b.i); });
    for (var i = 0; left > 0 && rows.length; i++, left--) q[rows[i % rows.length].g]++;
    return q;
  }
  // groups: {groupName: [ids]}; returns the ids of paper k as [{g, id}] in the paper's order
  function strataPaper(groups, seedText, k, cap) {
    var counts = {}; Object.keys(groups).forEach(function (g) { counts[g] = groups[g].length; });
    var cnt = strataCount(counts, cap);
    if (k < 1 || k > cnt) return [];
    var q = quotas(counts), picks = [];
    Object.keys(q).sort().forEach(function (g) {
      var o = shuffled(groups[g], seedText + ':g:' + g), len = o.length;
      for (var j = 0; j < q[g]; j++) picks.push(g + '\u0001' + o[((k - 1) * q[g] + j) % len]);
    });
    return shuffled(picks, seedText + ':o:' + k).map(function (p) { var i = p.indexOf('\u0001'); return {g: p.slice(0, i), id: p.slice(i + 1)}; });
  }

  return {
    SIZE: SIZE, CAP_CLASS: CAP_CLASS, CAP_MIXED: CAP_MIXED, seedOf: seedOf, rng: rng, shuffled: shuffled,
    subjectCount: subjectCount, subjectPaper: subjectPaper, subjectRepeat: subjectRepeat, strataCount: strataCount, quotas: quotas, strataPaper: strataPaper
  };
});
