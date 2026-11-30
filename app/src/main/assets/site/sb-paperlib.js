/* sb-paperlib.js: the Papers library of Tests Preps (Irfan, 2026-11-30). Pure logic, no page code: it decides which unique papers every test can honestly give
 * from the MCQs SpaceBook really has, and which MCQs are in "Paper N". The Android app (PaperLib.kt) has the same rules, the same random generator and
 * the same seeds, so Paper N holds the same MCQs on the website and in the app.
 *
 * A paper is 100 MCQs in a fixed order (fewer only when the whole bank is smaller). Nothing is stored: a paper is its kind + test/book + number, and the
 * MCQs are worked out from the bank with a seeded shuffle, so the same paper number is always the same paper (see "rounds" below).
 *   Subject wise (one book), Class wise (test+class, in the class's subject mix), Mixed (test, all classes in proportion). Real past papers are not generated.
 * Counts are the honest size of the bank / 100 (rounded down), so a small bank gives one paper and a big one many; the caps keep the lists readable. */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(); else root.SBPaperLib = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';
  var SIZE = 100, CAP_SUBJECT = 500, CAP_CLASS = 500, CAP_MIXED = 1000, MIN_PAPER = 20, ROUNDS = 10;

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

  // A pool of n MCQs is shuffled again and again ("rounds"); every round is cut into papers of 100 that share no MCQ, so papers of one round never overlap
  // and papers of different rounds overlap only by chance (about 100/n of their MCQs). Rounds = n/50 up to 10 (a pool of 100-149 gives 2 rounds of 1 paper), so
  // a small pool gives few papers and a big one many; the caps keep a list usable. A pool under 100 MCQs gives one paper, under 20 none.
  function perRound(n) { return Math.max(1, Math.floor(n / SIZE)); }
  function rounds(n) { return n < SIZE ? 1 : Math.max(1, Math.min(ROUNDS, Math.floor(n / 50))); }
  function total(n, cap) { return n < MIN_PAPER ? 0 : Math.min(cap, perRound(n) * rounds(n)); }
  function subjectCount(n) { return total(n, CAP_SUBJECT); }
  function subjectPaper(ids, seedText, k) {
    var n = ids.length;
    if (k < 1 || k > subjectCount(n)) return [];
    var per = perRound(n), r = Math.floor((k - 1) / per), j = (k - 1) % per, o = shuffled(ids, seedText + ':r' + r);
    if (n < SIZE) return o;
    return shuffled(o.slice(j * SIZE, j * SIZE + SIZE), seedText + ':o:' + k);
  }
  function subjectRepeat() { return 0; }

  // strata: {groupName: count}. Each paper takes the same share of every group; the shares add up to 100.
  function strataCount(groups, cap) {
    var n = 0; Object.keys(groups).forEach(function (g) { n += groups[g]; });
    return total(n, cap);
  }
  function quotas(groups) {
    var keys = Object.keys(groups).filter(function (g) { return groups[g] > 0; }).sort(), n = 0, q = {}, left = SIZE, rows = [];
    keys.forEach(function (g) { n += groups[g]; });
    if (n <= SIZE) { keys.forEach(function (g) { q[g] = groups[g]; }); return q; }
    keys.forEach(function (g, i) { var x = groups[g] * SIZE / n, f = Math.floor(x); q[g] = f; left -= f; rows.push({g: g, fr: x - f, i: i}); });
    rows.sort(function (a, b) { return (b.fr - a.fr) || (a.i - b.i); });
    for (var i = 0; left > 0 && rows.length; i++, left--) q[rows[i % rows.length].g]++;
    return q;
  }
  // groups: {groupName: [ids]}; returns paper k as [{g, id}] in the paper's order
  function strataPaper(groups, seedText, k, cap) {
    var counts = {}, n = 0; Object.keys(groups).forEach(function (g) { counts[g] = groups[g].length; n += counts[g]; });
    if (k < 1 || k > strataCount(counts, cap)) return [];
    var per = perRound(n), r = Math.floor((k - 1) / per), j = (k - 1) % per, q = quotas(counts), picks = [];
    Object.keys(q).sort().forEach(function (g) {
      var o = shuffled(groups[g], seedText + ':g:' + g + ':r' + r), len = o.length;
      for (var m = 0; m < q[g]; m++) picks.push(g + '\u0001' + o[(j * q[g] + m) % len]);
    });
    return shuffled(picks, seedText + ':o:' + k).map(function (p) { var i = p.indexOf('\u0001'); return {g: p.slice(0, i), id: p.slice(i + 1)}; });
  }

  return {
    SIZE: SIZE, CAP_SUBJECT: CAP_SUBJECT, CAP_CLASS: CAP_CLASS, CAP_MIXED: CAP_MIXED, seedOf: seedOf, rng: rng, shuffled: shuffled,
    subjectCount: subjectCount, subjectPaper: subjectPaper, subjectRepeat: subjectRepeat, strataCount: strataCount, quotas: quotas, strataPaper: strataPaper
  };
});
