/* sb-pastprep.js: the Tests Preps practice page (Irfan, 2026-11-19). Replaces the old pop-up drill and js/test_prep.js.
 *
 * Clicking a test card (PST, CT, ...) opens a page with three tabs under the normal header:
 *   Subject wise test: one 100-MCQ paper per book of a class; each question can be changed up to 10 times (content/classtests).
 *   Class wise Test (2026-11-20): one paper per class from ALL its books, only the MCQs that fit the chosen test's syllabus. Class N has
 *     N x 100 MCQs and each question can be changed N-1 times (content/classwise, built by tools/build_classwise.py).
 *   Past Paper Based Test: a real past paper (ETEA / NTS / ..., year) on the right; on the left, for every past question, a similar MCQ from the
 *     course (classes 1-12). "Change question" shows another one (up to 10, in random order); "View in book" opens the chapter it came from.
 * Every answer counts in My Stats (SBStudyLog) and in this page's own record: right, wrong, and a Restudy list of the wrong ones.
 * Data: content/pastpapers/index.json and <folder>/<paper>.json (built by tools/build_pastpapers.py), content/testbank/clsN.json. */
(function () {
  'use strict';
  if (window.__sbPastPrep) return;
  window.__sbPastPrep = true;

  var doc = document;
  var BASE = 'content/pastpapers/';
  var KEY = 'sbPastPrep:v1';
  var PER_PAGE = 10;

  // Tests Preps card id -> folders in "Past & model papers"
  var FOLDERS = {
    pst: ['PST'], ct: ['CT', 'CT-IT'], dm: ['DM'], pet: ['PET'], tt: ['TT'], at: ['AT-Qari'],
    'sst-bio': ['SST-Bio-Chem'], 'sst-math': ['SST-Math-Phy'], 'sst-gen': ['SST-General', 'SST-IT'],
    'lecturer-maths': ['Lecturer-Mathematics'], 'lecturer-physics': ['Lecturer-Physics'], 'lecturer-chemistry': ['Lecturer-Chemistry'],
    'lecturer-zoology': ['Lecturer-Zoology'], 'lecturer-botany': ['Lecturer-Botany'], 'lecturer-cs': ['Lecturer-CS'],
    'lecturer-english': ['Lecturer-English'], 'lecturer-urdu': ['Lecturer-Urdu'], 'lecturer-history': ['Lecturer-History'],
    'lecturer-economics': ['Lecturer-Economics'], 'lecturer-statistics': ['Lecturer-Statistics'], 'lecturer-islamiat': ['Lecturer-Islamiyat'],
    'lecturer-pakstudies': ['Lecturer-PakStudies'], 'lecturer-polsci': ['Lecturer-PoliticalScience'], 'lecturer-pashto': ['Lecturer-Pashto'],
    mdcat: ['MDCAT'], ecat: ['ECAT'], 'computer-operator': ['Computer-Operator']
  };
  var MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

  var S = null;            // the open page: {test, tab, papers, paper, data, cls, page, pick:{n:[order, pos]}, done:{key:chosen}}
  var indexP = null, paperCache = {}, clsCache = {};

  // ---------- helpers ----------
  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]; });
  }
  function getJSON(url) {
    return fetch(url, {credentials: 'same-origin'}).then(function (r) { if (!r.ok) throw new Error(r.status + ' ' + url); return r.json(); });
  }
  function loadIndex() {
    if (!indexP) indexP = getJSON(BASE + 'index.json').catch(function () { indexP = null; return {folders: {}}; });
    return indexP;
  }
  function loadPaper(p) {
    if (!paperCache[p.file]) paperCache[p.file] = getJSON(BASE + p.file).catch(function (e) { delete paperCache[p.file]; throw e; });
    return paperCache[p.file];
  }
  function loadClass(c) {
    if (!clsCache[c]) {
      clsCache[c] = getJSON('content/testbank/cls' + c + '.json').then(function (d) {
        var map = {}, names = {};
        Object.keys(d.subjects || {}).forEach(function (k) { names[k] = d.subjects[k]; });
        (d.items || []).forEach(function (it) { if (it.y === 'mcq' && it.i) map[it.i] = it; });
        return {map: map, subjects: names};
      }).catch(function (e) { delete clsCache[c]; throw e; });
    }
    return clsCache[c];
  }
  function fmtDate(p) {
    if (p.date) { var d = p.date.split('-'); return (+d[2]) + ' ' + MONTHS[+d[1] - 1] + ' ' + d[0]; }
    return p.year ? String(p.year) : 'Undated';
  }
  function shuffle(n) {
    var a = []; for (var i = 0; i < n; i++) a.push(i);
    for (var j = n - 1; j > 0; j--) { var k = Math.floor(Math.random() * (j + 1)); var t = a[j]; a[j] = a[k]; a[k] = t; }
    return a;
  }
  // the bank keeps a little Markdown and LaTeX maths ($...$, $$...$$, \(...\)): maths is drawn with KaTeX (loaded by the page)
  function plain(t) { return esc(t).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/\n/g, '<br>'); }
  function tex(t, display) {
    if (window.katex && window.katex.renderToString) {
      try { return window.katex.renderToString(t, {throwOnError: false, displayMode: !!display, output: 'html'}); } catch (e) { /* plain below */ }
    }
    return '<span class="sbpp-tex">' + esc(t) + '</span>';
  }
  function richText(s) {
    s = String(s == null ? '' : s);
    var re = /\$\$([\s\S]+?)\$\$|\$([^$\n]+?)\$|\\\(([\s\S]+?)\\\)/g, out = '', last = 0, m;
    while ((m = re.exec(s))) {
      out += plain(s.slice(last, m.index)) + tex(m[1] || m[2] || m[3], !!m[1]);
      last = re.lastIndex;
    }
    return out + plain(s.slice(last));
  }
  function stem(q) { return String(q || '').replace(/\s*○[\s\S]*$/, ''); }   // some book MCQs repeat their options ("○ 2 ○ 3") in the question
  // Urdu when Arabic-script letters outnumber Latin letters (so "OIC کی سربراہ ..." counts as Urdu).
  function isUrdu(s) {
    s = s || '';
    var ar = (s.match(/[\u0600-\u06FF]/g) || []).length;
    var la = (s.match(/[A-Za-z]/g) || []).length;
    return ar > 0 && ar >= la;
  }
  function dirAttr(s) { return isUrdu(s) ? ' dir="rtl" lang="ur"' : ''; }

  // ---------- icons (inline SVG, colour from the text) ----------
  function svg(p, w) { return '<svg viewBox="0 0 24 24" width="' + (w || 18) + '" height="' + (w || 18) + '" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">' + p + '</svg>'; }
  var IC = {
    logo: svg('<path d="M2.5 6.5c3-1.6 6.2-1.6 9.5.6 3.3-2.2 6.5-2.2 9.5-.6v12c-3-1.6-6.2-1.6-9.5.6-3.3-2.2-6.5-2.2-9.5-.6z" fill="#dbeafe"/><path d="M12 7.1v12.1"/><path d="M15 3.5l4.5 4.5M14 9l5-5" stroke="#f97316"/>', 34),
    book: svg('<path d="M2.5 6c3-1.5 6.2-1.5 9.5.6 3.3-2.1 6.5-2.1 9.5-.6v12.5c-3-1.5-6.2-1.5-9.5.6-3.3-2.1-6.5-2.1-9.5-.6z"/><path d="M12 6.6v12.5"/>', 22),
    shield: svg('<path d="M12 2.5l8 3v6c0 5-3.4 8.6-8 10-4.6-1.4-8-5-8-10v-6z"/><path d="M12 7.6l1.4 2.9 3.1.4-2.3 2.2.6 3.1-2.8-1.5-2.8 1.5.6-3.1-2.3-2.2 3.1-.4z" fill="currentColor" stroke-width="1"/>', 22),
    left: svg('<path d="M15 5l-7 7 7 7"/>', 20),
    right: svg('<path d="M9 5l7 7-7 7"/>', 20),
    bm: svg('<path d="M6 3.5h12v17l-6-4-6 4z"/>', 17),
    refresh: svg('<path d="M20 11a8 8 0 0 0-14.3-4.9L4 8"/><path d="M4 3.5V8h4.5"/><path d="M4 13a8 8 0 0 0 14.3 4.9L20 16"/><path d="M20 20.5V16h-4.5"/>', 17),
    open: svg('<path d="M2.5 6c3-1.5 6.2-1.5 9.5.6 3.3-2.1 6.5-2.1 9.5-.6v12.5c-3-1.5-6.2-1.5-9.5.6-3.3-2.1-6.5-2.1-9.5-.6z" fill="currentColor" fill-opacity=".15"/><path d="M12 6.6v12.5"/>', 17),
    arrow: svg('<path d="M4 12h15M13 6l6 6-6 6"/>', 17),
    calc: svg('<rect x="5" y="2.5" width="14" height="19" rx="2.5"/><path d="M8.5 6.5h7"/><path d="M8.5 11h.01M12 11h.01M15.5 11h.01M8.5 14.5h.01M12 14.5h.01M15.5 14.5h.01M8.5 18h.01M12 18h3.5" stroke-width="2.6"/>', 17),
    back: svg('<path d="M20 12H5M11 6l-6 6 6 6"/>', 17),
    pause: svg('<path d="M9 6v12M15 6v12" stroke-width="3"/>', 16),
    play: svg('<path d="M8 5.5v13l10.5-6.5z" fill="currentColor"/>', 16)
  };

  // ---------- timer chip (time spent on the page; Pause blurs the questions) ----------
  var clockTimer = null;
  function pad2(n) { return (n < 10 ? '0' : '') + n; }
  function clockSecs() { var c = S && S.clock; if (!c) return 0; return Math.floor((c.acc + (c.paused ? 0 : Date.now() - c.start)) / 1000); }
  function tickClock() {
    var el = doc.getElementById('sbppTime');
    if (!S || !el) { clearInterval(clockTimer); clockTimer = null; return; }
    var s = clockSecs();
    el.textContent = pad2(Math.floor(s / 3600)) + ':' + pad2(Math.floor(s / 60) % 60) + ':' + pad2(s % 60);
  }
  function startClock() { clearInterval(clockTimer); clockTimer = setInterval(tickClock, 1000); tickClock(); }
  function togglePause() {
    var c = S.clock, page = doc.querySelector('.sbpp');
    if (c.paused) { c.start = Date.now(); c.paused = false; } else { c.acc += Date.now() - c.start; c.paused = true; }
    if (page) page.classList.toggle('sbpp-is-paused', c.paused);
    var box = doc.querySelector('.sbpp-paused'); if (box) box.hidden = !c.paused;
    var pb = doc.querySelector('.sbpp-pause');
    if (pb) { pb.innerHTML = c.paused ? IC.play : IC.pause; pb.setAttribute('aria-pressed', String(c.paused)); pb.setAttribute('aria-label', c.paused ? 'Resume' : 'Pause'); }
    tickClock();
  }

  // ---------- one question (pair) at a time: S.idx is the question's place in the paper; S.page = its block of 10 ----------
  function deckTotal() {
    if (!S || !doc.querySelector('#sbppBody .sbpp-row')) return 0;
    if (S.tab === 'past') return S.data ? S.data.qs.length : 0;
    if (S.tab === 'subject') return S.ct ? S.ct.qs.length : 0;
    return S.cw ? S.cw.n : 0;
  }
  function nAt(i) { return S.tab === 'past' ? (S.data.qs[i] || {}).n : i + 1; }
  function syncIdx(total) {
    if (S.idx == null || Math.floor(S.idx / PER_PAGE) !== S.page) S.idx = S.page * PER_PAGE;
    if (S.idx >= total) S.idx = Math.max(0, total - 1);
  }
  function onCls(idx) { return idx === S.idx ? ' on' : ''; }
  function showOn() {
    var want = String(nAt(S.idx));
    doc.querySelectorAll('#sbppBody .sbpp-row').forEach(function (r) { r.classList.toggle('on', r.getAttribute('data-n') === want); });
    syncNav();
  }
  function goTo(ni) {
    var tot = deckTotal();
    if (!tot || S.busy) return;
    ni = Math.max(0, Math.min(tot - 1, ni));
    if (ni === S.idx) return;
    var dir = ni > S.idx ? 1 : -1;
    slide(dir, function () {
      S.idx = ni;
      var pg = Math.floor(ni / PER_PAGE);
      if (pg !== S.page) { S.page = pg; renderRows(); } else showOn();
    });
  }
  // both cards leave together to one side and the next pair comes in from the other (left for Next, right for Previous)
  function slide(dir, swap) {
    var body = doc.getElementById('sbppBody'), old = body && body.querySelector('.sbpp-row.on');
    var after = function () {
      var bar = doc.querySelector('.sbpp-bar');
      if (bar && bar.getBoundingClientRect().top < 0) { try { bar.scrollIntoView({block: 'start', behavior: 'smooth'}); } catch (e) { bar.scrollIntoView(); } }
    };
    if (!old || typeof old.animate !== 'function') { swap(); after(); return; }
    var calm = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches, d = calm ? 8 : 55;
    S.busy = true;
    var out = old.animate([{transform: 'translateX(0)', opacity: 1}, {transform: 'translateX(' + (-dir * d) + '%)', opacity: 0}],
      {duration: calm ? 120 : 240, easing: 'cubic-bezier(.5,0,.85,.4)', fill: 'forwards'});
    var done = false;
    var fin = function () {
      if (done) return;
      done = true;
      if (!S) return;
      swap();
      try { out.cancel(); } catch (e) { /* the old row was redrawn */ }
      S.busy = false;
      var nw = body.querySelector('.sbpp-row.on');
      if (nw && nw.animate) {
        var inA = nw.animate([{transform: 'translateX(' + (dir * d) + '%)', opacity: 0}, {transform: 'translateX(0)', opacity: 1}],
          {duration: calm ? 160 : 420, easing: 'cubic-bezier(.12,.9,.3,1)'});
        setTimeout(function () { try { inA.finish(); } catch (e) { /* done */ } }, 700);   // never leave the card half-shown (a hidden tab pauses animations)
      }
      after();
    };
    out.onfinish = fin;
    setTimeout(fin, 420);
  }
  // the study plan's "Continue" marks a row with .sbplan-focus (sb-studyplan.js): show that row
  function watchFocus() {
    var body = doc.getElementById('sbppBody');
    if (!body || !window.MutationObserver) return;
    new MutationObserver(function () {
      var r = body.querySelector('.sbpp-row.sbplan-focus:not(.on)');
      if (!r || !S) return;
      var n = parseInt(r.getAttribute('data-n'), 10), tot = deckTotal();
      for (var i = 0; i < tot; i++) if (nAt(i) === n) { S.idx = i; S.page = Math.floor(i / PER_PAGE); showOn(); break; }
    }).observe(body, {attributes: true, subtree: true, attributeFilter: ['class']});
  }
  function headHtml(kind, idx, tot) {
    return '<div class="sbpp-ch"><span class="sbpp-chi">' + (kind === 'past' ? IC.shield : IC.book) + '</span>' +
      '<h3>' + (kind === 'past' ? 'Past Paper Question' : 'Practice Question') + '</h3>' +
      '<span class="sbpp-qn">Q. ' + (idx + 1) + ' / ' + tot + '</span>' +
      '<span class="sbpp-nav"><button type="button" class="sbpp-arw" data-act="prev" aria-label="Previous question"' + (idx > 0 ? '' : ' disabled') + '>' + IC.left + '</button>' +
      '<button type="button" class="sbpp-arw" data-act="next" aria-label="Next question"' + (idx < tot - 1 ? '' : ' disabled') + '>' + IC.right + '</button></span></div>';
  }
  // Bookmark, Change Question, View in Book, How to solve (maths only), Next Question under a practice question
  // no Bookmark button, and Previous / Next Question are under the cards (navRow), not in them (Irfan, 2026-11-22)
  function practiceActs(n, bmKey, changeOff, hasBook, idx, tot, math) {
    return '<div class="sbpp-acts">' +
      '<button type="button" class="sbpp-btn" data-act="change" data-n="' + n + '"' + (changeOff ? ' disabled' + (changeOff === true ? '' : ' title="' + esc(changeOff) + '"') : '') + '>' + IC.refresh + '<span>Change Question</span></button>' +
      (hasBook ? '<button type="button" class="sbpp-btn" data-act="book" data-n="' + n + '">' + IC.open + '<span>View in Book</span></button>' : '') +
      (math ? hsBtn(n, 'c') : '') + '</div>';
  }
  // Previous / Next Question under the deck, outside the cards; syncNav() keeps them right as the deck moves
  function navRow() {
    return '<div class="sbpp-navrow" id="sbppNav"><button type="button" class="sbpp-btn sbpp-nprev" data-act="prev">' + IC.back + '<span>Previous</span></button>' +
      '<button type="button" class="sbpp-btn sbpp-nnext" data-act="next"><span>Next Question</span>' + IC.arrow + '</button></div>';
  }
  function syncNav() {
    var el = doc.getElementById('sbppNav');
    if (!el || !S) return;
    var tot = deckTotal();
    el.hidden = !tot;
    el.querySelector('[data-act="prev"]').disabled = !(S.idx > 0);
    el.querySelector('[data-act="next"]').disabled = !(S.idx < tot - 1);
  }

  // ---------- "How to solve" (Irfan, 2026-11-22) ----------
  // Every maths question (a maths or statistics book, LaTeX maths, a sum like 45 + 32, or a word problem with numbers in it and in the options)
  // gets a "How to solve" button. It opens a window like "View in Book" with the working step by step: a sum is worked out here (brackets,
  // powers, × ÷, + −, exactly, and only when it reaches the answer key), otherwise the book's explanation is split into steps; under that the
  // detailed solution of SpaceBook AI (api/ask.php?action=solve, one per question kept on the server). The app does the same (HowToSolve.kt).
  var HS_SUBJ = /-(math|stat)\b/i;
  var HS_STRONG = /\b(rational|irrational|integers?|natural numbers?|prime (numbers?|factors?|factori[sz]ation)|polynomials?|quadratic|matri(x|ces)|determinant|derivatives?|differentiat\w*|integrals?|logarithms?|l\.c\.m|lcm|h\.c\.f|hcf|g\.c\.d|gcd|perimeter|circumference|hypotenuse|pythagoras|simplify|factori[sz]e|square roots?|cube roots?|percent(age)?|fractions?|equations?|inequalit\w*|ratio|proportion|arithmetic mean|probability|trigonometr\w*)\b/i;
  var HS_WORD = /\b(solve|evaluate|calculate|find|value|sum|product|difference|quotient|remainder|divided|multiplied|times|added|subtract\w*|plus|minus|speed|velocity|distance|acceleration|force|interest|profit|loss|discount|cost|price|rs\.?|rupees|km|kg|cm|metres?|meters?|hours?|minutes?|days?|men|age|marks|average|digits?|squares?|cubes?|power)\b/i;
  function hsPlain(t) { return String(t || '').replace(/\$+/g, ' ').replace(/\\[a-zA-Z]+/g, ' ').trim(); }
  function hsNumOpt(t) {
    var p = hsPlain(t);
    return /\d/.test(p) && (p.match(/[A-Za-z]/g) || []).length <= 12;
  }
  // computer, geography and general-knowledge questions that only sound like maths ("In MS Excel, ___ calculates the square root")
  var HS_NOT = /\b(ms[- ]?excel|excel|ms[- ]?word|spreadsheet|program(ming)?|c\+\+|java|python|html|software|keyboard|pakistan'?s?|country|countries|earth'?s?|ocean|world'?s?|population)\b/i;
  function isMathQ(q, o, s) {
    if (s && HS_SUBJ.test(s)) return true;
    var t = String(q || ''), all = t + ' ' + (o || []).join(' ');
    if (/\$[^$]*(\\(frac|sqrt|times|div|cdot|pi|sin|cos|tan|log|int|sum|theta|alpha)|[=+^_<>]|\d\s*[-−]\s*\d)[^$]*\$/.test(all)) return true;
    if (/[√∛π∑∫]|\d\s*[×÷*]\s*\(?\d|\d\s*[+=^]\s*\(?\d|\d\s+[-−xX\/]\s+\(?\d/.test(t)) return true;
    if (HS_NOT.test(t)) return false;
    if (HS_STRONG.test(t)) return true;
    var nums = (t.match(/\d+(\.\d+)?/g) || []).length;
    return nums >= 1 && HS_WORD.test(t) && (o || []).filter(hsNumOpt).length >= Math.min(3, (o || []).length);
  }

  // exact numbers: fractions {n, d} of safe integers (null = too big, then no worked sum)
  function hsGcd(a, b) { a = Math.abs(a); b = Math.abs(b); while (b) { var t = a % b; a = b; b = t; } return a || 1; }
  function hsFr(n, d) {
    if (!d || !Number.isSafeInteger(n) || !Number.isSafeInteger(d)) return null;
    if (d < 0) { n = -n; d = -d; }
    var g = hsGcd(n, d);
    return {n: n / g, d: d / g};
  }
  function hsParseNum(s) {
    s = String(s).replace(/,(?=\d{3}\b)/g, '');
    var fr = /^(\d{1,9})⁄(\d{1,9})$/.exec(s);   // a fraction written 3/4 or \frac{3}{4}
    if (fr) { hsFracs = true; return hsFr(parseInt(fr[1], 10), parseInt(fr[2], 10)); }
    var m =/^(\d*)(?:\.(\d+))?$/.exec(s);
    if (!m || (!m[1] && !m[2]) || (m[1] + (m[2] || '')).length > 15) return null;
    var dec = m[2] || '';
    return hsFr(parseInt((m[1] || '0') + dec, 10), Math.pow(10, dec.length));
  }
  function hsOp(a, op, b) {
    if (!a || !b) return null;
    if (op === '+') return hsFr(a.n * b.d + b.n * a.d, a.d * b.d);
    if (op === '-') return hsFr(a.n * b.d - b.n * a.d, a.d * b.d);
    if (op === '×') return hsFr(a.n * b.n, a.d * b.d);
    if (op === '÷') return b.n === 0 ? null : hsFr(a.n * b.d, a.d * b.n);
    if (op === '^') {
      if (b.d !== 1 || b.n < 0 || b.n > 12) return null;
      var r = {n: 1, d: 1};
      for (var i = 0; i < b.n; i++) { r = hsFr(r.n * a.n, r.d * a.d); if (!r) return null; }
      return r;
    }
    return null;
  }
  // a fraction as maths: a whole number, an exact decimal, or \frac{n}{d} (always \frac when the question has fractions)
  var hsFracs = false;
  function hsShow(f) {
    if (hsFracs && f.d !== 1) return (f.n < 0 ? '-' : '') + '\\frac{' + Math.abs(f.n) + '}{' + f.d + '}';
    var d = f.d, two = 0, five = 0;
    while (d % 2 === 0) { d /= 2; two++; }
    while (d % 5 === 0) { d /= 5; five++; }
    var places = Math.max(two, five);
    if (d === 1 && places <= 8) return (f.n / f.d).toFixed(places).replace(/\.(\d*?)0+$/, '.$1').replace(/\.$/, '');
    return (f.n < 0 ? '-' : '') + '\\frac{' + Math.abs(f.n) + '}{' + f.d + '}';
  }
  // "0.98 + 45.102 × (3 - 1)" -> tokens; null when it is not a plain sum of numbers
  function hsTokens(s) {
    var out = [], i = 0, m;
    s = s.replace(/\s+/g, ' ');
    while (i < s.length) {
      var c = s[i];
      if (c === ' ') { i++; continue; }
      var prev = out[out.length - 1];
      var operand = !prev || prev.op || prev.t === '(';
      if ((m = /^\d+⁄\d+|^\d[\d,]*(?:\.\d+)?|^\.\d+/.exec(s.slice(i)))) {
        if (prev && (prev.num || prev.t === ')')) return null;
        var f = hsParseNum(m[0]);
        if (!f) return null;
        if (prev && prev.neg) { out.pop(); f = {n: -f.n, d: f.d}; }
        out.push({num: f}); i += m[0].length; continue;
      }
      if (c === '(' || c === ')') { if (c === '(' && prev && (prev.num || prev.t === ')')) out.push({op: '×'}); out.push({t: c}); i++; continue; }
      var op = c === '+' ? '+' : /[-−–]/.test(c) ? '-' : /[×*xX·]/.test(c) ? '×' : /[÷\/:]/.test(c) ? '÷' : c === '^' ? '^' : '';
      if (!op) return null;
      if (operand) { if (op === '-' && !(prev && prev.neg)) { out.push({neg: true}); i++; continue; } return null; }
      out.push({op: op}); i++;
    }
    var depth = 0;
    for (var k = 0; k < out.length; k++) { if (out[k].t === '(') depth++; if (out[k].t === ')' && --depth < 0) return null; }
    var last = out[out.length - 1];
    return depth === 0 && out.length >= 3 && last && (last.num || last.t === ')') ? out : null;
  }
  function hsTex(toks) {
    return toks.map(function (t) {
      if (t.num) { var x = t.tex || hsShow(t.num); return t.num.n < 0 ? '\\left(' + x + '\\right)' : x; }
      if (t.op) return t.op === '×' ? ' \\times ' : t.op === '÷' ? ' \\div ' : t.op === '^' ? '^' : ' ' + t.op + ' ';
      return t.t;
    }).join('').replace(/\^(\(?[^ ()]+\)?)/g, '^{$1}').replace(/\s+/g, ' ').trim();
  }
  var HS_WHY = {'^': 'Work out the power', '×': 'Multiply', '÷': 'Divide', '+': 'Add', '-': 'Subtract'};
  // one step: the innermost brackets first; in them (or in the whole sum) powers, then × ÷, then + − (left to right).
  // @return {toks, why} (why = the step's title) or null
  function hsReduce(toks) {
    var lo = 0, hi = toks.length;
    for (var i = 0; i < toks.length; i++) {
      if (toks[i].t === '(') lo = i + 1;
      if (toks[i].t === ')') { hi = i; break; }
    }
    if (hi - lo === 1 && toks[lo].num && lo > 0) return {toks: toks.slice(0, lo - 1).concat([toks[lo]], toks.slice(hi + 1)), why: 'Open the bracket'};   // (5) -> 5
    var at = -1, groups = [['^'], ['×', '÷'], ['+', '-']];
    for (var g = 0; g < groups.length && at < 0; g++) {
      for (var j = lo; j < hi; j++) if (toks[j].op && groups[g].indexOf(toks[j].op) >= 0) { at = j; break; }
    }
    if (at < 1 || !toks[at - 1].num || !toks[at + 1] || !toks[at + 1].num) return null;
    var A = toks[at - 1], B = toks[at + 1], op = toks[at].op, inside = lo > 0 ? 'Inside the bracket: ' : '';
    // fractions with different denominators: first write both over their LCM
    if (hsFracs && (op === '+' || op === '-') && A.num.d !== B.num.d && !(A.lcd && B.lcd)) {
      var L = A.num.d / hsGcd(A.num.d, B.num.d) * B.num.d;
      if (Number.isSafeInteger(L) && L <= 1000000) {
        var over = function (f) { return '\\frac{' + Math.abs(f.n) * (L / f.d) + '}{' + L + '}'; };
        var c = toks.slice();
        c[at - 1] = {num: A.num, lcd: true, tex: over(A.num)};
        c[at + 1] = {num: B.num, lcd: true, tex: over(B.num)};
        return {toks: c, why: inside + 'Make the denominators the same (LCM of ' + A.num.d + ' and ' + B.num.d + ' is ' + L + ')'};
      }
    }
    var v = hsOp(A.num, op, B.num);
    if (!v) return null;
    var next = toks.slice(0, at - 1).concat([{num: v}], toks.slice(at + 2));
    if (next[at - 2] && next[at - 2].t === '(' && next[at] && next[at].t === ')') next = next.slice(0, at - 2).concat([next[at - 1]], next.slice(at + 1));
    return {toks: next, why: inside + HS_WHY[op]};
  }
  // the sum in a question ("Add 0.98+45.102+…", "Simplify $3 + 4 \times 2$"), worked out line by line: {lines: [{tex, why}], value}
  function hsArith(q) {
    hsFracs = false;
    var s = String(q || '').replace(/\\times|\\cdot/g, '×').replace(/\\div/g, '÷').replace(/\\left|\\right/g, '')
      .replace(/\\[dt]?frac\{(\d+)\}\{(\d+)\}/g, ' $1⁄$2 ').replace(/(^|[^\d.,⁄])(\d{1,4})\/(\d{1,4})(?![\d.⁄])/g, '$1 $2⁄$3 ')
      .replace(/\\frac\{([^{}]+)\}\{([^{}]+)\}/g, '(($1)÷($2))').replace(/\^\{([^{}]+)\}/g, '^($1)').replace(/\\[,;! ]/g, ' ').replace(/[{}$]/g, ' ');
    var runs = s.match(/[(\d.][\d\s.,⁄+\-−–×÷*\/^()xX·]*[\d)]/g) || [], best = null;
    runs.forEach(function (r) {
      var t = hsTokens(r.trim());
      if (t && t.some(function (x) { return x.op; }) && (!best || t.length > best.length)) best = t;
    });
    if (!best) return null;
    var lines = [{tex: hsTex(best)}], cur = best;
    for (var k = 0; k < 40 && !(cur.length === 1 && cur[0].num); k++) {
      var r = hsReduce(cur);
      if (!r) return null;
      cur = r.toks;
      var tx = hsTex(cur);
      if (tx !== lines[lines.length - 1].tex) lines.push({tex: tx, why: r.why});
    }
    return cur.length === 1 && cur[0].num && lines.length <= 14 ? {lines: lines, value: cur[0].num} : null;
  }
  // "15% of 240"
  function hsPercent(q) {
    var m = /(\d+(?:\.\d+)?)\s*(?:\\?%|percent)\s*of\s*(?:rs\.?\s*)?(\d[\d,]*(?:\.\d+)?)/i.exec(String(q || '').replace(/\$/g, ''));
    if (!m) return null;
    hsFracs = false;
    var p = hsParseNum(m[1]), x = hsParseNum(m[2]), v = hsOp(hsOp(p, '÷', {n: 100, d: 1}), '×', x);
    if (!v) return null;
    return {pct: true, value: v, lines: [{tex: hsShow(p) + '\\% \\text{ of } ' + hsShow(x)},
      {tex: '\\frac{' + hsShow(p) + '}{100} \\times ' + hsShow(x), why: 'Percent means "out of 100": write it as a fraction'}, {tex: hsShow(v), why: 'Multiply'}]};
  }
  // the number an option stands for ("135 km", "$\frac{3}{4}$", "1,250"), or null
  function hsOptVal(t) {
    var s = String(t || '').replace(/\$/g, '').replace(/\\mathbin\{-\}|−/g, '-').trim();
    var m = /^(-?)\\frac\{(\d+)\}\{(\d+)\}/.exec(s) || /^(-?)(\d+)\s*\/\s*(\d+)(?![\d.])/.exec(s);
    if (m) { var f = hsFr(parseInt(m[2], 10), parseInt(m[3], 10)); return f && m[1] ? {n: -f.n, d: f.d} : f; }
    m = /^(?:rs\.?\s*)?(-?)(\d[\d,]*(?:\.\d+)?|\.\d+)/i.exec(s);
    if (!m) return null;
    var v = hsParseNum(m[2]);
    return v && m[1] ? {n: -v.n, d: v.d} : v;
  }
  function hsSame(a, b) { return !!a && !!b && a.n * b.d === b.n * a.d; }
  // the book's explanation as steps: one line or sentence each; "a = b = c" becomes "a = b" with "= c" under it
  function hsSplit(e) {
    var out = [];
    String(e || '').split(/\n+/).some(function (line) {
      line = line.trim();
      if (!line || /^last verified/i.test(line)) return false;
      if (/^additional information/i.test(line)) return true;
      var parts = [], cur = '', inM = false;
      for (var i = 0; i < line.length; i++) {
        var c = line[i];
        if (c === '$') inM = !inM;
        if (!inM && (c === ';' || (c === '.' && line[i + 1] === ' ' && /[A-Z]/.test(line[i + 2] || '') && !/\d/.test(line[i - 1] || '')))) {
          if (cur.trim()) parts.push(cur.trim() + (c === '.' ? '.' : ''));
          cur = '';
          continue;
        }
        cur += c;
      }
      if (cur.trim()) parts.push(cur.trim());
      parts.forEach(function (p) { out.push(hsChain(p)); });
      return out.length >= 8;
    });
    return out;
  }
  function hsChain(p) {
    return p.replace(/\$([^$]+)\$/g, function (all, m) {
      var bits = [], depth = 0, cur = '';
      for (var i = 0; i < m.length; i++) {
        var c = m[i];
        if (c === '{') depth++;
        if (c === '}') depth--;
        if (c === '=' && depth === 0 && !/[<>!\\]/.test(m[i - 1] || '')) { bits.push(cur.trim()); cur = ''; continue; }
        cur += c;
      }
      bits.push(cur.trim());
      // "Perimeter $= 2(4 + 3.4) = 14.8$ cm": the left side is the words before the maths
      if (bits.length < 3 || bits.slice(1).some(function (b) { return !b; })) return all;
      return '$' + (bits[0] ? bits[0] + ' ' : '') + '= ' + bits[1] + '$' + bits.slice(2).map(function (b) { return '\n$= ' + b + '$'; }).join('');
    });
  }
  // {steps: [{title, work}], answer} for one MCQ {q, o, a, e}
  function hsSteps(x) {
    var steps = [], q = stem(x.q), ans = x.o[x.a], letter = String.fromCharCode(65 + x.a);
    var w = hsPercent(q) || hsArith(q);
    if (w && !hsSame(w.value, hsOptVal(ans))) w = null;   // never a worked sum that misses the answer key
    if (w) {
      var first = w.lines[0].tex, mixed = /\\times|\\div|\^|\(/.test(first) && / [+-] /.test(first);
      steps.push({title: w.pct ? 'Write what is asked' : mixed ? 'Write the sum (brackets and powers first, then × and ÷, then + and −)' : 'Write the sum', work: '$' + first + '$'});
      w.lines.slice(1).forEach(function (l) { steps.push({title: l.why, work: '$= ' + l.tex + '$'}); });
    }
    var ex = w ? [] : hsSplit(x.e);
    ex.forEach(function (p) { steps.push({title: '', work: p}); });
    if (!w && !ex.length) steps.push({title: 'Test the options', work: 'Check each option against what the question gives: only one of them fits. The detailed solution below shows the working.'});
    steps.push({title: 'Choose the answer', work: 'The working gives option ' + letter + ': ' + ans});
    return {steps: steps, answer: letter + ') ' + ans};
  }

  var hsMemo = {};
  function hsStepsHtml(steps) {
    return '<ol class="sbhs-steps">' + steps.map(function (st, i) {
      return '<li><span class="sbhs-n" aria-hidden="true">' + (i + 1) + '</span><div class="sbhs-sb">' + (st.title ? '<b' + dirAttr(st.title) + '>' + richText(st.title) + '</b>' : '') +
        '<div class="sbhs-w"' + dirAttr(st.work) + '>' + richText(st.work) + '</div></div></li>';
    }).join('') + '</ol>';
  }
  function openSolve(x) {
    if (!x || !x.o || !(x.a >= 0) || !x.o[x.a]) return;
    closeSolve();
    var loc = hsSteps(x), q = stem(x.q);
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal sbhs';
    wrap.id = 'sbppSolve';
    wrap.innerHTML = '<div class="sbpp-sheet sbhs-sheet" role="dialog" aria-modal="true" aria-label="How to solve">' +
      '<div class="sbpp-sheet-h"><div><b>🧮 How to solve</b><small>Follow each step, then try a question like it yourself.</small></div>' +
      '<button type="button" class="sbpp-x" data-act="closesolve" aria-label="Close">✕</button></div>' +
      '<div class="sbhs-body">' +
        '<div class="sbhs-q"><div class="sbhs-qt"' + dirAttr(q) + '>' + richText(q) + '</div><ol class="sbhs-o">' +
          x.o.map(function (t, k) { return '<li' + (k === x.a ? ' class="ok"' : '') + dirAttr(t) + '><span class="sbpp-l">' + String.fromCharCode(65 + k) + '</span><span>' + richText(t) + '</span></li>'; }).join('') + '</ol></div>' +
        '<h4 class="sbhs-h">📝 Steps</h4>' + hsStepsHtml(loc.steps) +
        '<div class="sbhs-ans">✔ Answer: <b>' + richText(loc.answer) + '</b></div>' +
        '<section class="sbhs-ai" id="sbhsAi" hidden><h4 class="sbhs-h">🤖 Detailed solution <small>SpaceBook AI</small></h4><div class="sbhs-aib"></div></section>' +
      '</div></div>';
    doc.body.appendChild(wrap);
    doc.documentElement.classList.add('sbpp-lock');
    var b = wrap.querySelector('.sbpp-x');
    if (b) b.focus();
    if (S) S.solving = x;
    hsAi(x);
  }
  function hsAi(x) {
    var box = doc.getElementById('sbhsAi');
    if (!box) return;
    var body = box.querySelector('.sbhs-aib'), key = JSON.stringify([x.q, x.o, x.a]);
    var show = function (r) {
      if (!doc.getElementById('sbhsAi') || !S || S.solving !== x) return;
      if (!r || r.ai === false) { box.hidden = true; return; }   // the AI is switched off: the steps above are all
      box.hidden = false;
      if (r.ok && r.steps && r.steps.length) {
        body.innerHTML = hsStepsHtml(r.steps) + (r.answer ? '<div class="sbhs-ans">✔ ' + richText(r.answer) + '</div>' : '');
      } else {
        body.innerHTML = '<div class="sbhs-wait">' + esc(r.error || 'The detailed solution could not be opened.') +
          (r.limit ? '' : ' <button type="button" class="sbpp-btn" data-act="solve-retry">Try again</button>') + '</div>';
      }
    };
    if (hsMemo[key]) { show(hsMemo[key]); return; }
    box.hidden = false;
    body.innerHTML = '<div class="sbhs-wait"><span class="sbhs-spin" aria-hidden="true"></span> Working out each step…</div>';
    fetch('api/ask.php?action=solve', {method: 'POST', credentials: 'same-origin', headers: {'Content-Type': 'application/json', Accept: 'application/json'},
      body: JSON.stringify({q: stem(x.q), o: x.o, a: x.a, e: x.e || ''})})
      .then(function (r) { return r.json(); })
      .then(function (r) { if (r && (r.ok || r.ai === false)) hsMemo[key] = r; show(r); })
      .catch(function () { show({ok: false, error: navigator.onLine === false ? 'You are offline: the steps above are from the book.' : 'The detailed solution could not be opened.'}); });
  }
  function closeSolve() {
    var m = doc.getElementById('sbppSolve');
    if (m) m.remove();
    if (S) S.solving = null;
    if (!doc.getElementById('sbppBook')) doc.documentElement.classList.remove('sbpp-lock');
  }
  function hsBtn(n, kind, extra) {
    return '<button type="button" class="sbpp-btn sbpp-hs' + (extra || '') + '" data-act="solve" data-kind="' + kind + '" data-n="' + n + '" title="See this question worked out step by step">' +
      IC.calc + '<span>How to solve</span></button>';
  }
  // the MCQ behind a "How to solve" button: kind 'c' the practice question of this tab, 'p' the past paper question, 'r' a Restudy / Saved card
  function solveItem(kind, n) {
    var it = null;
    if (kind === 'p') { var pq = qByN(n); return pq && pq.a >= 0 ? {q: pq.q, o: pq.o, a: pq.a, e: pq.ex || ''} : null; }
    if (kind === 'r') { var rx = S.restudy && S.restudy[n]; return rx ? {q: rx.q, o: rx.o, a: rx.a, e: rx.e || ''} : null; }
    if (S.tab === 'subject') { var cp = ctPick(n); it = cp && cp.item; }
    else if (S.tab === 'class') { var wp = cwPick(n); it = wp && wp.item; }
    else { var q = qByN(n), pk = q && currentPick(q); it = pk && pk.item; }
    return it ? {q: it.q, o: it.o, a: it.a, e: it.e || ''} : null;
  }

  // ---------- bookmarks (this device) ----------
  var BM_KEY = 'sbPastPrep:bm';
  function bmList() { try { var a = JSON.parse(localStorage.getItem(BM_KEY) || '[]'); return Array.isArray(a) ? a : []; } catch (e) { return []; } }
  function isBm(key) { return bmList().some(function (x) { return x.key === key; }); }
  function bmToggle(item) {
    if (!item) return;
    var a = bmList(), had = a.some(function (x) { return x.key === item.key; });
    a = a.filter(function (x) { return x.key !== item.key; });
    if (!had) { a.unshift(item); if (a.length > 500) a.length = 500; }
    try { localStorage.setItem(BM_KEY, JSON.stringify(a)); } catch (e) { /* storage full */ }
    renderStats();
  }

  // ---------- Urdu meaning of each question ----------
  // From the paper itself (q.ur), else content/pastpapers/ur.json (key = SBSentKey.key(English)), else the app's stored sentences.
  var UR = null, urP = null, urOn = false;
  try { urOn = localStorage.getItem('sbPastPrep:ur') === '1'; } catch (e) { /* off */ }
  function sentKey(t) {
    if (window.SBSentKey) return window.SBSentKey.key(t);
    var n = String(t || '').toLowerCase().replace(/[^a-z0-9]/g, ''), h1 = 0xdeadbeef, h2 = 0x41c6ce57;
    if (!n) return '';
    for (var i = 0; i < n.length; i++) { var ch = n.charCodeAt(i); h1 = Math.imul(h1 ^ ch, 2654435761); h2 = Math.imul(h2 ^ ch, 1597334677); }
    h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
    h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
    return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(36);
  }
  function loadUrdu() {
    if (!urP) urP = getJSON(BASE + 'ur.json').then(function (d) { UR = (d && d.d) || {}; }).catch(function () { UR = {}; });
    return urP;
  }
  function urduOf(text, given) {
    if (given) return given;
    if (isUrdu(text)) return '';
    // the hash key ignores Urdu letters, so "meaning of “X”" would match every other "meaning of “Y”": mixed text goes by its exact words
    if (/[\u0600-\u06FF]/.test(text)) return (UR && UR['=' + String(text).trim()]) || '';
    var k = sentKey(text);
    if (UR && k && UR[k]) return UR[k];
    try { var f = window.SBSentenceFind && window.SBSentenceFind(text, 'ur'); if (f && f.text) return f.text; } catch (e) { /* none */ }
    return '';
  }
  function urduHtml(text, given) {
    if (isUrdu(text)) return '';
    var btn = '<button type="button" class="sbpp-urbtn" data-act="urdu" aria-pressed="' + urOn + '" title="Show or hide the Urdu meaning">' +
      '<span lang="ur">اردو</span> ' + (urOn ? 'ⓧ' : '＋') + '</button>';
    if (!urOn) return btn;
    var u = urduOf(text, given);
    return btn + (u ? '<div class="sbpp-ur" dir="rtl" lang="ur">' + richText(u) + '</div>'
      : '<div class="sbpp-ur sbpp-ur-none" dir="rtl" lang="ur">' + (UR ? 'اس سوال کا اردو ترجمہ جلد شامل کیا جائے گا۔' : 'اردو ترجمہ لوڈ ہو رہا ہے…') + '</div>');
  }
  function englishHtml(text) {
    var btn = '<button type="button" class="sbpp-urbtn" data-act="urdu" aria-pressed="' + urOn + '" title="Show or hide the English">English ' + (urOn ? 'ⓧ' : '＋') + '</button>';
    return urOn ? btn + '<div class="sbpp-ur sbpp-en">' + richText(text) + '</div>' : btn;
  }
  function toggleUrdu() {
    urOn = !urOn;
    try { localStorage.setItem('sbPastPrep:ur', urOn ? '1' : '0'); } catch (e) { /* keep in memory */ }
    var redraw = function () { if (doc.querySelector('.sbpp-rehead')) showRestudy(); else renderRows(); };
    redraw();
    if (urOn && !UR) loadUrdu().then(function () { if (S && urOn) redraw(); });
  }

  // ---------- the student's record ----------
  function record() {
    try { var r = JSON.parse(localStorage.getItem(KEY) || 'null'); if (r && r.restudy) return r; } catch (e) { /* fresh */ }
    return {right: 0, wrong: 0, tests: {}, restudy: []};
  }
  function ansKey() { return 'sbPastPrep:ans:' + S.test.id; }
  function loadAnswers() { try { return JSON.parse(localStorage.getItem(ansKey()) || '{}') || {}; } catch (e) { return {}; } }
  function saveAnswers() { try { localStorage.setItem(ansKey(), JSON.stringify(S.done)); } catch (e) { /* keep in memory */ } }
  function saveRecord(r) { try { localStorage.setItem(KEY, JSON.stringify(r)); } catch (e) { /* storage full: keep going */ } }
  function logAnswer(ok, item) {
    var r = record();
    r[ok ? 'right' : 'wrong']++;
    var t = r.tests[S.test.id] || (r.tests[S.test.id] = {right: 0, wrong: 0});
    t[ok ? 'right' : 'wrong']++;
    r.restudy = r.restudy.filter(function (x) { return x.key !== item.key; });
    if (!ok) {
      r.restudy.unshift(item);
      if (r.restudy.length > 300) r.restudy.length = 300;
    }
    saveRecord(r);
    try { if (window.SBStudyLog && window.SBStudyLog.answer) window.SBStudyLog.answer(!!ok); } catch (e) { /* stats are optional */ }
    renderStats();
  }

  // ---------- page ----------
  function testById(id) {
    var list = [];
    try { list = COMPETITIVE_TESTS_DATA; } catch (e) { list = window.COMPETITIVE_TESTS_DATA || []; } // a top-level const in js/app.js
    for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
    return {id: id, title: id.toUpperCase(), fullName: '', scale: '', emoji: '📝', color: '#2563eb'};
  }
  function mount() { return doc.getElementById('dashboard-body') || doc.getElementById('page-content'); }

  function open(testId) {
    var root = mount();
    if (!root) return;
    var t = testById(testId);
    var prevCls = S && S.cls;
    S = {test: t, tab: 'past', papers: [], paper: null, data: null, cls: prevCls || defaultClass(), page: 0, idx: 0, pick: {}, done: {}, poolN: 0,
      clock: {start: Date.now(), acc: 0, paused: false}};
    S.done = loadAnswers();
    try { window.scrollTo(0, 0); } catch (e) { /* ignore */ }
    // 2026-11-20 restyle to Irfan's mockup: title band, big tabs, selector row with a timer, one question pair at a time that slides, and a banner
    root.innerHTML =
      '<div class="sbpp" style="--pp:' + esc(t.color || '#2563eb') + '">' +
        // 2026-11-22 "simple and smart": no title block; back arrow + the plan's subject circles (sb-studyplan.js fills #sbppRings),
        // one line of actions and counts, the tabs; all of it slides up when the page scrolls down and back on the way up (hideHead)
        '<div class="sbpp-headbox" id="sbppHeadBox"><div class="sbpp-head" id="sbppHead">' +
          '<div class="sbpp-top">' +
            '<button type="button" class="sbpp-back" data-act="back" aria-label="Back to all tests">←<span> All tests</span></button>' +
            '<div class="sbpp-rings" id="sbppRings"><span class="sbpp-name" title="' + esc([t.fullName, t.scale].filter(Boolean).join(' · ')) + '"><b>' + esc(t.title) + '</b> ' + esc(t.fullName || '') + '</span></div>' +
          '</div>' +
          '<div class="sbpp-stats" id="sbppStats"></div>' +
          '<div class="sbpp-tabs" role="tablist">' +
            '<button type="button" role="tab" data-tab="class" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">🎓</span> Class Wise</button>' +
            '<button type="button" role="tab" data-tab="past" aria-selected="true"><span class="sbpp-ti" aria-hidden="true">📄</span> Past Paper</button>' +
            '<button type="button" role="tab" data-tab="subject" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">📚</span> Subject Wise</button>' +
            '<button type="button" role="tab" data-tab="words" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">🔤</span> Word Bank</button>' +
          '</div>' +
        '</div></div>' +
        '<div class="sbpp-bar"><div class="sbpp-barl" id="sbppBar"></div>' +
          '<div class="sbpp-clock"><span class="sbpp-time" title="Time on this page"><span aria-hidden="true">🎯</span> <span class="sbpp-tl">Time:</span> <b id="sbppTime">00:00:00</b></span>' +
          '<button type="button" class="sbpp-pause" data-act="pause" aria-label="Pause" aria-pressed="false">' + IC.pause + '</button></div></div>' +
        '<div class="sbpp-stage"><div class="sbpp-body" id="sbppBody"><div class="sbpp-wait">Loading past papers…</div></div>' +
          '<div class="sbpp-paused" hidden><button type="button" class="sbpp-btn sbpp-go" data-act="pause">' + IC.play + ' Resume</button><small>Paused</small></div></div>' +
        '<div class="sbpp-banner" aria-hidden="true">' +
          '<div class="sbpp-bn"><span class="sbpp-bni">📊</span><div><b>Track Your Progress</b><i>Know Your Strengths</i></div></div>' +
          '<div class="sbpp-bn"><span class="sbpp-bni">🏆</span><div><b>Improve Your Score</b><i>With Smart Practice</i></div></div>' +
          '<div class="sbpp-bn sbpp-bnx"><span class="sbpp-bni">🎯</span><div><b>Practice Today…</b><i>Excel Tomorrow!</i></div><span class="sbpp-bnb">📚</span></div>' +
        '</div>' +
      '</div>';
    startClock();
    watchFocus();
    hideHead();
    renderStats();
    if (urOn) loadUrdu().then(function () { if (S && S.data) renderRows(); });
    loadIndex().then(function (idx) {
      var papers = [];
      (FOLDERS[t.id] || []).forEach(function (f) { (idx.folders && idx.folders[f] || []).forEach(function (p) { papers.push(p); }); });
      papers.sort(function (a, b) {   // real past papers first (newest first), then the model papers for the missing years
        return ((a.board === 'Model') - (b.board === 'Model')) || String(b.date || b.year).localeCompare(String(a.date || a.year));
      });
      if (!S || S.test !== t) return;
      S.papers = papers;
      S.poolN = (FOLDERS[t.id] || []).reduce(function (n, f) { return n + ((idx.pool && idx.pool[f]) || 0); }, 0);
      S.paper = papers[0] || null;
      renderBar();
      loadCurrent();
    });
  }

  // the head (circles, actions, tabs) and the site's fixed top bar hide after ~10px of scrolling down and come back after ~10px up.
  // The head stays in the page; once it has scrolled under the site bar it is pinned (fixed) there, its box keeping its height.
  var headWatch = null;
  function hideHead() {
    if (headWatch) return;
    var last = window.pageYOffset || 0, acc = 0, hidden = false, pinned = false, siteBar = null, topPx = 0;
    function bar() {
      if (!(siteBar && doc.contains(siteBar))) {
        siteBar = null;
        var h = doc.querySelectorAll('header');
        for (var i = 0; i < h.length; i++) if (getComputedStyle(h[i]).position === 'fixed' && h[i].offsetHeight && h[i].getBoundingClientRect().top <= 1) { siteBar = h[i]; break; }
      }
      topPx = siteBar ? siteBar.offsetHeight : 0;
      return siteBar;
    }
    function place() {
      var box = doc.getElementById('sbppHeadBox'), head = doc.getElementById('sbppHead');
      if (!box || !head) return;
      var r = box.getBoundingClientRect(), want = r.top < topPx;
      if (want && !pinned) {
        box.style.height = head.offsetHeight + 'px';
        head.style.transition = 'none';
        head.classList.add('sbpp-pin');
        void head.offsetHeight;
        head.style.transition = '';
        pinned = true;
      } else if (!want && pinned) {
        head.classList.remove('sbpp-pin');
        box.style.height = '';
        head.style.left = head.style.width = '';
        pinned = false;
      }
      head.style.setProperty('--sbpp-top', topPx + 'px');
      if (pinned) { head.style.left = r.left + 'px'; head.style.width = r.width + 'px'; }
    }
    function set(hide) {
      var head = doc.getElementById('sbppHead'), sb = bar();
      hidden = hide;
      if (head) head.classList.toggle('sbpp-hid', hide);
      if (sb) { sb.style.transition = 'transform .25s ease'; sb.style.transform = hide ? 'translateY(-110%)' : ''; }
    }
    headWatch = function () {
      if (!doc.getElementById('sbppHead')) {   // left the page: give the site bar back and stop
        if (hidden) set(false);
        window.removeEventListener('scroll', headWatch);
        window.removeEventListener('resize', place);
        headWatch = null;
        return;
      }
      if (S && S.tab === 'words') {
        if (hidden) set(false);
        return;
      }
      var y = window.pageYOffset || 0, d = y - last;
      last = y;
      if (y < 40) { acc = 0; if (hidden) set(false); place(); return; }
      if ((d > 0) !== (acc > 0)) acc = 0;
      acc += d;
      if (acc > 10 && !hidden) set(true);
      else if (acc < -10 && hidden) set(false);
      place();
    };
    window.addEventListener('scroll', headWatch, {passive: true});
    window.addEventListener('resize', place);
    bar();
    var chk = setInterval(function () {   // another page replaced this one without a scroll
      if (doc.getElementById('sbppHead')) return;
      clearInterval(chk);
      if (headWatch) headWatch();
    }, 800);
  }

  function defaultClass() {
    try { var c = parseInt((window.state && (window.state.classId || window.state.activeClass || '')).toString().replace(/\D/g, ''), 10); if (c >= 1 && c <= 12) return c; } catch (e) { /* none */ }
    return 9;
  }

  function savedPill() {
    var k = bmList().filter(function (x) { return x.test === S.test.id; }).length;
    return k ? '<button type="button" class="sbpp-stat sbpp-saved" data-act="saved" title="Questions you bookmarked">🔖 Saved (' + k + ')</button>' : '';
  }
  function renderStats() {
    var el = doc.getElementById('sbppStats');
    if (!el || !S) return;
    var r = record(), t = r.tests[S.test.id] || {right: 0, wrong: 0}, n = t.right + t.wrong;
    var mine = r.restudy.filter(function (x) { return x.test === S.test.id; }).length;
    var paperDone = 0, tried = 0;
    if (S.tab === 'class') { cwStats(el, t, n, mine); return; }
    if (S.tab === 'words') { wbStats(el); return; }
    if (S.tab === 'subject') {
      var cd = S.ct ? ctDone() : 0;
      el.innerHTML = (S.ct ? '<span class="sbpp-stat sbpp-prog" title="Questions of this book paper you have answered">📝 ' + cd + '/' + S.ct.qs.length + '</span>' : '') +
        '<span class="sbpp-stat ok" title="Right answers in this test">✔ ' + t.right + '</span>' +
        '<span class="sbpp-stat no" title="Wrong answers in this test">✖ ' + t.wrong + '</span>' +
        '<span class="sbpp-stat" title="Accuracy in this test">' + (n ? Math.round(t.right * 100 / n) : 0) + '%</span>' +
        '<button type="button" class="sbpp-stat sbpp-re" data-act="restudy"' + (mine ? '' : ' disabled') + '>🔁 Restudy (' + mine + ')</button>' + savedPill() +
        (cd ? '<button type="button" class="sbpp-stat sbpp-re" data-act="retake" title="Clear your answers to this paper and start again">↺ Retake</button>' : '');
      return;
    }
    Object.keys(S.done).forEach(function (k) {
      if (k.indexOf('c:') === 0) tried++;
      else if (S.data && k.indexOf('p:' + S.data.id + ':') === 0) paperDone++;
    });
    el.innerHTML =
      (S.data ? '<span class="sbpp-stat sbpp-prog" title="Questions of this past paper you have answered">📜 ' + paperDone + '/' + S.data.qs.length + '</span>' : '') +
      '<span class="sbpp-stat sbpp-prog" title="Course MCQs you have answered in this test, out of all its similar MCQs">🧠 ' + tried +
        (S.poolN ? '/' + S.poolN.toLocaleString() : '') + '</span>' +
      '<span class="sbpp-stat ok" title="Right answers in this test">✔ ' + t.right + '</span>' +
      '<span class="sbpp-stat no" title="Wrong answers in this test">✖ ' + t.wrong + '</span>' +
      '<span class="sbpp-stat" title="Accuracy in this test">' + (n ? Math.round(t.right * 100 / n) : 0) + '%</span>' +
      '<button type="button" class="sbpp-stat sbpp-re" data-act="restudy"' + (mine ? '' : ' disabled') + '>🔁 Restudy (' + mine + ')</button>' + savedPill() +
      (paperDone ? '<button type="button" class="sbpp-stat sbpp-re" data-act="retake" title="Clear your answers to this paper and start again">↺ Retake</button>' : '');
  }

  function renderBar() {
    var bar = doc.getElementById('sbppBar');
    if (!bar || !S) return;
    doc.querySelectorAll('.sbpp-tabs [data-tab]').forEach(function (b) { b.setAttribute('aria-selected', String(b.getAttribute('data-tab') === S.tab)); });
    if (bar.parentNode) bar.parentNode.classList.toggle('sbpp-bar1', S.tab === 'past');   // one line: Time, Past paper, Pause (sb-pastprep.css)
    if (S.tab === 'words') { bar.innerHTML = ''; return; }
    if (S.tab === 'subject') { ctBar(bar); return; }
    if (S.tab === 'class') { cwBar(bar); return; }
    if (!S.papers.length) { bar.innerHTML = ''; return; }
    var opts = S.papers.map(function (p, i) {
      return '<option value="' + i + '"' + (p === S.paper ? ' selected' : '') + '>' + esc(p.board + ' · ' + fmtDate(p) + ' · ' + p.n + ' MCQs') + '</option>';
    }).join('');
    var cls = '';
    if (S.tab === 'class') {
      var o = '';
      for (var c = 1; c <= 12; c++) o += '<option value="' + c + '"' + (c === S.cls ? ' selected' : '') + '>Class ' + c + '</option>';
      cls = '<label class="sbpp-field"><span>Questions from</span><select data-act="cls">' + o + '</select></label>';
    }
    bar.innerHTML = '<label class="sbpp-field"><span><i aria-hidden="true">📄</i> Past paper</span><select data-act="paper">' + opts + '</select></label>' + cls +
      '<span class="sbpp-hint"><i aria-hidden="true">💡</i> ' + (S.tab === 'class' ? 'Left: similar MCQs from the Class ' + S.cls + ' course' : 'Left: similar MCQs from the course (Classes 1–12)') +
      ' · Right: the real past paper</span>';
  }

  function loadCurrent() {
    var body = doc.getElementById('sbppBody');
    if (!body || !S) return;
    if (S.tab === 'subject') { ctLoad(body); return; }
    if (S.tab === 'class') { cwLoad(body); return; }
    if (S.tab === 'words') { wbLoad(body); return; }
    if (!S.paper) {
      body.innerHTML = '<div class="sbpp-empty"><b>Past papers for ' + esc(S.test.title) + ' are being added.</b><br>' +
        'Papers from 2013 onward appear here as soon as they are ready. Meanwhile, try PST, CT, DM, PET, TT, AT or SST.</div>';
      return;
    }
    body.innerHTML = '<div class="sbpp-wait">Loading ' + esc(S.paper.board + ' ' + fmtDate(S.paper)) + '…</div>';
    var want = S.paper, tab = S.tab, cls = S.cls;
    var jobs = [loadPaper(want)];
    if (tab === 'class') jobs.push(loadClass(cls));
    Promise.all(jobs).then(function (res) {
      if (!S || S.paper !== want || S.tab !== tab || S.cls !== cls) return;
      S.data = res[0];
      S.clsData = res[1] || null;
      S.pick = {};
      renderRows();
      renderStats();
    }).catch(function () {
      if (S && S.paper === want) body.innerHTML = '<div class="sbpp-empty">This paper could not be loaded. Check the connection and try again. ' +
        '<button type="button" class="sbpp-btn" data-act="retry">Try again</button></div>';
    });
  }

  // the course MCQs offered for one past question (ids), in this tab
  // Pool items (q.x, written per past question by the cadre pools: same topic, in the paper's language) come first; course
  // matches fill up to 10. In Class wise only that class's course MCQs (and pool items taken from that class's book).
  var MAX_ALT = 10;
  function paperLang(q) { return isUrdu(q.q) ? 'ur' : 'en'; }
  function poolIds(q) {
    var pool = S.data.pool || {}, lang = paperLang(q);
    var ids = (q.x || []).filter(function (id) { return pool[id]; });
    ids.sort(function (a, b) { return (pool[a].lang === lang ? 0 : 1) - (pool[b].lang === lang ? 0 : 1); });
    return ids;
  }
  function choices(q) {
    var pool = S.data.pool || {}, xs = poolIds(q), out;
    if (S.tab === 'class') {
      var cw = (q.cw || {})[String(S.cls)];
      out = cw != null && cw < 0.14 ? [] : ((q.c && q.c[String(S.cls)]) || []).filter(function (id) { return S.clsData && S.clsData.map[id]; });
      xs.forEach(function (id) { if (+pool[id].c === S.cls) out.push('x:' + id); });
      return out.slice(0, MAX_ALT);
    }
    out = xs.map(function (id) { return 'x:' + id; });
    var course = (q.m || []).filter(function (id) { return S.data.bank[id]; });
    if (out.length < 5 && (q.w == null || q.w >= 0.14)) out = out.concat(course);   // never a question from another topic
    return out.slice(0, MAX_ALT);
  }
  function itemFor(id) {
    if (id.indexOf('x:') === 0) {
      var x = S.data.pool && S.data.pool[id.slice(2)];
      return x ? {i: id, s: x.s, c: x.c, u: x.u, q: x.q, o: x.o, a: x.a, e: x.e, ur: x.ur, t: x.t, pool: true} : null;
    }
    if (S.tab === 'class') {
      var it = S.clsData.map[id];
      if (!it) return null;
      var sub = S.clsData.subjects[it.s] || {};
      var ch = (sub.chapters || [])[it.u] || '';
      var tp = ((sub.topics || [])[it.u] || [])[it.p] || '';
      return {i: it.i, s: it.s, c: it.c, u: it.u, p: it.p, q: it.q, o: it.o, a: it.a, e: it.e,
        t: [sub.name, String(ch).replace(/^\d+\s*/, ''), tp].filter(Boolean).join(' · ').slice(0, 160)};
    }
    return S.data.bank[id];
  }
  function currentPick(q) {
    var ids = choices(q);
    if (!ids.length) return null;
    var key = S.tab + ':' + S.cls + ':' + q.n;
    var p = S.pick[key];
    if (!p || p.order.length !== ids.length) p = S.pick[key] = {order: shuffle(ids.length).sort(function (a, b) { return a === 0 ? -1 : b === 0 ? 1 : 0; }), pos: 0};
    return {ids: ids, key: key, pos: p.pos, item: itemFor(ids[p.order[p.pos]])};
  }

  function renderRows() {
    var body = doc.getElementById('sbppBody');
    if (!body || !S) return;
    if (S.tab === 'subject') { if (S.ct) ctRows(body); return; }
    if (S.tab === 'class') { if (S.cw) cwRows(body); return; }
    if (!S.data) return;
    var qs = S.data.qs, pages = Math.ceil(qs.length / PER_PAGE);
    if (S.page >= pages) S.page = 0;
    syncIdx(qs.length);
    var from = S.page * PER_PAGE, rows = qs.slice(from, from + PER_PAGE);
    // the 10 pairs of this block are all in the page (the study plan finds them by data-n); only the current one shows
    body.innerHTML = dlRow() + '<div class="sbpp-deck">' + rows.map(function (q) { return rowHtml(q); }).join('') + '</div>' + navRow() + pager(pages) +
      (S.data.source ? '<p class="sbpp-src">Past paper source: <a href="' + esc(S.data.source) + '" target="_blank" rel="noopener nofollow">' + esc(S.data.source.replace(/^https?:\/\//, '').split('/')[0]) + '</a></p>' : '');
    syncNav();
  }

  function pager(pages, total) {
    if (pages < 2) return '';
    var b = '';
    for (var i = 0; i < pages; i++) {
      var a = i * PER_PAGE + 1, z = Math.min((i + 1) * PER_PAGE, total || S.data.qs.length);
      b += '<button type="button" class="sbpp-pg' + (i === S.page ? ' on' : '') + '" data-act="page" data-page="' + i + '"' + (i === S.page ? ' aria-current="page"' : '') + '>' + a + '–' + z + '</button>';
    }
    return '<nav class="sbpp-pager" aria-label="Questions">' + b + '</nav>';
  }

  function optsHtml(o, a, chosen, kind, n) {
    var answered = chosen != null;
    return '<div class="sbpp-opts">' + o.map(function (t, k) {
      var cls = 'sbpp-opt';
      if (answered && k === a) cls += ' right';
      else if (answered && k === chosen) cls += ' wrong';
      return '<button type="button" class="' + cls + '" data-act="ans" data-kind="' + kind + '" data-n="' + n + '" data-k="' + k + '"' +
        (answered ? ' disabled' : '') + dirAttr(t) + '><span class="sbpp-l">' + String.fromCharCode(65 + k) + '</span><span>' + richText(t) + '</span></button>';
    }).join('') + '</div>';
  }

  function courseCard(q, idx) {
    var pk = currentPick(q), tot = S.data.qs.length;
    if (!pk || !pk.item) {
      return '<div class="sbpp-card sbpp-course">' + headHtml('course', idx, tot) + '<div class="sbpp-cb sbpp-none">No question on this topic in ' + (S.tab === 'class' ? 'the Class ' + S.cls + ' course' : 'the course') +
        ' yet. Same-topic practice MCQs for it are being added.' + (S.tab === 'class' ? ' Try another class above.' : '') +
        '</div></div>';
    }
    var it = pk.item, key = 'c:' + it.i, chosen = S.done[key];
    var fb = '';
    if (chosen != null) {
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
        (it.e ? '<div class="sbpp-ex">' + richText(it.e) + '</div>' : '') + '</div>';
    }
    var strength = S.tab === 'class' ? (q.cw || {})[String(S.cls)] : q.w;
    var weak = !it.pool && strength != null && strength < 0.14;
    // the course side speaks the paper's language: an Urdu paper question gets its course question in Urdu (English on the toggle)
    var main = stem(it.q), alt = '';
    if (paperLang(q) === 'ur' && !isUrdu(main)) {
      var u = urduOf(main, it.ur);
      if (u) { alt = main; main = u; }
    }
    return '<div class="sbpp-card sbpp-course">' + headHtml('course', idx, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip">' + (it.c ? 'Class ' + esc(it.c) : 'Practice') + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count" title="Similar question ' + (pk.pos + 1) + ' of ' + pk.ids.length + '">' + (pk.pos + 1) + ' / ' + pk.ids.length + '</span></div>' +
      (weak ? '<div class="sbpp-weak">No close match' + (S.tab === 'class' ? ' in Class ' + S.cls : '') + ': this is the nearest course question</div>' : '') +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + (alt ? englishHtml(alt) : urduHtml(main, it.ur)) + optsHtml(it.o, it.a, chosen, 'c', q.n) + fb +
      practiceActs(q.n, key, pk.ids.length < 2, !!it.s, idx, tot, isMathQ(it.q, it.o, it.s)) + '</div></div>';
  }

  function pastCard(q, idx) {
    var key = 'p:' + S.data.id + ':' + q.n, chosen = S.done[key], tot = S.data.qs.length;
    var fb = '';
    if (chosen != null && q.a >= 0) {
      fb = '<div class="sbpp-fb ' + (chosen === q.a ? 'ok' : 'no') + '">' + (chosen === q.a ? '✔ Right!' : '✖ The answer is <b>' + richText(q.o[q.a]) + '</b>.') +
        (q.ex ? '<div class="sbpp-ex">' + richText(q.ex) + '</div>' : '') + '</div>';
    }
    return '<div class="sbpp-card sbpp-past">' + headHtml('past', idx, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip past">' + esc(S.data.board) + ' - ' + esc(S.data.year || '') + '</span><span class="sbpp-topic">' +
        esc((S.data.folder || '') + ' • ' + fmtDate(S.data)) + '</span></div>' +
      '<div class="sbpp-q"' + dirAttr(q.q) + '>' + richText(q.q) + '</div>' + urduHtml(q.q, q.ur) +
      optsHtml(q.o, q.a, chosen, 'p', q.n) + fb +
      // no Change Question / View in Book on the past paper side (Irfan, 2026-11-22): the paper stays as it was set; only How to solve for maths
      (q.a >= 0 && isMathQ(q.q, q.o, '') ? '<div class="sbpp-acts sbpp-acts-c">' + hsBtn(q.n, 'p', ' sbpp-o') + '</div>' : '') +
      '</div></div>';
  }

  function rowHtml(q) {
    var idx = S.data.qs.indexOf(q);
    return '<section class="sbpp-row' + onCls(idx) + '" data-n="' + q.n + '" aria-label="Question ' + q.n + '">' + courseCard(q, idx) + pastCard(q, idx) + '</section>';
  }
  // past card "Change Question": jump to a question of this paper not answered yet (any other one when all are done)
  function pastChange() {
    var qs = S.data.qs, open = [], all = [];
    for (var i = 0; i < qs.length; i++) {
      if (i === S.idx) continue;
      all.push(i);
      if (S.done['p:' + S.data.id + ':' + qs[i].n] == null) open.push(i);
    }
    var from = open.length ? open : all;
    if (from.length) goTo(from[Math.floor(Math.random() * from.length)]);
  }
  function bmItemFor(n) {
    var it, key, paper;
    if (S.tab === 'subject') { var cp = ctPick(n); it = cp && cp.item; key = it && ctKey(n, it.i); paper = S.ct && ('Class ' + S.ct.cls + ' ' + S.ct.name); }
    else if (S.tab === 'class') { var wp = cwPick(n); it = wp && wp.item; key = it && cwKey(n, it); paper = S.cw && ('Class ' + S.cw.cls + ' · Class wise Test'); }
    else { var q = qByN(n), pk = q && currentPick(q); it = pk && pk.item; key = it && 'c:' + it.i; paper = S.data.board + ' ' + fmtDate(S.data); }
    if (!it) return null;
    return {key: key, test: S.test.id, src: 'course', q: it.q, ur: urduOf(it.q, it.ur), o: it.o, a: it.a, chosen: S.done[key] != null ? S.done[key] : -1,
      e: it.e || '', t: it.t || '', s: it.s, u: it.u, c: it.c, paper: paper, ts: Date.now()};
  }
  function redrawRow(n) {
    var el = doc.querySelector('.sbpp-row[data-n="' + n + '"]');
    var q = qByN(n);
    if (!el || !q) return;
    el.outerHTML = rowHtml(q);
  }
  function qByN(n) { for (var i = 0; i < S.data.qs.length; i++) if (S.data.qs[i].n === n) return S.data.qs[i]; return null; }


  // ---------- Class wise Test: one 100-MCQ paper per book (content/classtests, built by tools/build_classtests.py) ----------
  // Each question can be changed to up to 10 others from the same chapter (then the same book). No past paper column here.
  var CT_BASE = 'content/classtests/', ctIndexP = null, ctCache = {};
  function ctIndex() {
    if (!ctIndexP) ctIndexP = getJSON(CT_BASE + 'index.json').catch(function () { ctIndexP = null; return {classes: {}}; });
    return ctIndexP;
  }
  function ctBook(b) {
    if (!ctCache[b.file]) ctCache[b.file] = getJSON(CT_BASE + b.file).catch(function (e) { delete ctCache[b.file]; throw e; });
    return ctCache[b.file].then(function (d) { return d.books ? d.books[b.s] : d; });   // one file per class holds all its books
  }
  function ctBooks() { return (S.ctIdx && S.ctIdx.classes && S.ctIdx.classes[String(S.cls)]) || []; }
  function ctBar(bar) {
    var o = '';
    for (var c = 1; c <= 12; c++) o += '<option value="' + c + '"' + (c === S.cls ? ' selected' : '') + '>Class ' + c + '</option>';
    var books = ctBooks();
    var bo = books.map(function (b) { return '<option value="' + esc(b.s) + '"' + (b.s === S.book ? ' selected' : '') + '>' + esc(b.name) + ' · ' + b.n + ' MCQs</option>'; }).join('');
    bar.innerHTML = '<label class="sbpp-field"><span>Class</span><select data-act="cls">' + o + '</select></label>' +
      (books.length ? '<label class="sbpp-field"><span>Book</span><select data-act="book-pick">' + bo + '</select></label>' : '') +
      (books.length ? '<button type="button" class="sbpp-btn sbpp-dl" data-act="download">⬇️ Download / Print</button>' : '') +
      '<span class="sbpp-hint"><i aria-hidden="true">💡</i> One paper per book · 🔄 Change question gives up to 10 more from the same chapter</span>';
  }
  function ctLoad(body) {
    var cls = S.cls;
    body.innerHTML = '<div class="sbpp-wait">Loading the Class ' + cls + ' papers…</div>';
    ctIndex().then(function (idx) {
      if (!S || S.tab !== 'subject' || S.cls !== cls) return;
      S.ctIdx = idx;
      var books = ctBooks();
      if (!books.some(function (b) { return b.s === S.book; })) {   // start on the fullest book of the class
        var best = null; books.forEach(function (b) { if (!best || b.n > best.n) best = b; }); S.book = best ? best.s : null;
      }
      renderBar();
      if (!S.book) { body.innerHTML = '<div class="sbpp-empty"><b>Class ' + cls + ' papers are being added.</b><br>Try another class above.</div>'; return; }
      var want = S.book, b = books.filter(function (x) { return x.s === want; })[0];
      ctBook(b).then(function (d) {
        if (!S || S.tab !== 'subject' || S.book !== want || S.cls !== cls) return;
        S.ct = d; S.pick = {};
        renderRows(); renderStats();
      }).catch(function () {
        body.innerHTML = '<div class="sbpp-empty">This paper could not be loaded. Check the connection and try again. <button type="button" class="sbpp-btn" data-act="retry">Try again</button></div>';
      });
    });
  }
  function ctIds(n) { var id = S.ct.qs[n - 1]; return id ? [id].concat(S.ct.alt[id] || []) : []; }
  function ctPick(n) {
    var ids = ctIds(n), key = 'ct:' + S.ct.s + ':' + n;
    if (!ids.length) return null;
    var p = S.pick[key];
    if (!p || p.order.length !== ids.length) p = S.pick[key] = {order: [0].concat(shuffle(ids.length - 1).map(function (k) { return k + 1; })), pos: 0};
    var id = ids[p.order[p.pos]], x = S.ct.items[id];
    return {key: key, pos: p.pos, ids: ids, item: x ? {i: id, s: S.ct.s, c: S.ct.cls, u: x.u, q: x.q, o: x.o, a: x.a, e: x.e, ur: x.ur, t: x.t} : null};
  }
  function ctKey(n, id) { return 'k:' + S.ct.s + ':' + n + ':' + id; }
  function ctCard(n) {
    var pk = ctPick(n);
    if (!pk || !pk.item) return '';
    var it = pk.item, chosen = S.done[ctKey(n, it.i)], fb = '';
    if (chosen != null) {
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
        (it.e ? '<div class="sbpp-ex">' + richText(it.e) + '</div>' : '') + '</div>';
    }
    var main = stem(it.q), tot = S.ct.qs.length;
    return '<section class="sbpp-row sbpp-single' + onCls(n - 1) + '" data-n="' + n + '" aria-label="Question ' + n + '"><div class="sbpp-card sbpp-course">' +
      headHtml('course', n - 1, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip">Class ' + esc(S.ct.cls) + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count">' + (pk.ids.length > 1 ? (pk.pos + 1) + ' / ' + pk.ids.length : '') + '</span></div>' +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + urduHtml(main, it.ur) + optsHtml(it.o, it.a, chosen, 'k', n) + fb +
      practiceActs(n, ctKey(n, it.i), pk.ids.length < 2 ? 'No other question on this chapter yet' : false, true, n - 1, tot, isMathQ(it.q, it.o, it.s)) +
      '</div></div></section>';
  }
  function ctRows(body) {
    var total = S.ct.qs.length, pages = Math.ceil(total / PER_PAGE);
    if (S.page >= pages) S.page = 0;
    syncIdx(total);
    var from = S.page * PER_PAGE, out = '';
    for (var n = from + 1; n <= Math.min(total, from + PER_PAGE); n++) out += ctCard(n);
    body.innerHTML = '<div class="sbpp-cols sbpp-cols1" aria-hidden="true"><div>📚 Class ' + S.ct.cls + ' · ' + esc(S.ct.name) + ' · ' + total + ' MCQs</div></div>' +
      (total < 100 ? '<p class="sbpp-note">This book has ' + total + ' exam-style MCQs so far; more are being added to make 100.</p>' : '') +
      '<div class="sbpp-deck">' + out + '</div>' + navRow() + pager(pages, total);
    syncNav();
  }
  function ctAnswer(n, k) {
    var pk = ctPick(n);
    if (!pk || !pk.item) return;
    var it = pk.item, key = ctKey(n, it.i);
    if (S.done[key] != null) return;
    S.done[key] = k;
    logAnswer(k === it.a, {key: key, test: S.test.id, src: 'course', q: it.q, ur: urduOf(it.q, it.ur), o: it.o, a: it.a, chosen: k, e: it.e || '', t: it.t || '',
      s: it.s, u: it.u, c: it.c, paper: 'Class ' + S.ct.cls + ' ' + S.ct.name, ts: Date.now()});
    saveAnswers();
    ctRedraw(n);
  }
  function ctRedraw(n) { var el = doc.querySelector('.sbpp-row[data-n="' + n + '"]'); if (el) el.outerHTML = ctCard(n); }
  function ctChange(n) {
    var pk = ctPick(n);
    if (!pk) return;
    var p = S.pick[pk.key];
    p.pos = (p.pos + 1) % p.order.length;
    ctRedraw(n);
    var b = doc.querySelector('.sbpp-row[data-n="' + n + '"] [data-act="change"]');
    if (b) b.focus();
  }
  function ctDone() {
    var pre = 'k:' + S.ct.s + ':', seen = {};
    Object.keys(S.done).forEach(function (k) { if (k.indexOf(pre) === 0) seen[k.split(':')[2]] = 1; });
    return Object.keys(seen).length;
  }
  function ctRetake() {
    var pre = 'k:' + S.ct.s + ':';
    Object.keys(S.done).forEach(function (k) { if (k.indexOf(pre) === 0) delete S.done[k]; });
    saveAnswers(); S.page = 0; S.idx = 0; S.pick = {}; renderRows(); renderStats();
  }

  // Download / Print: a clean printable paper with an answer key. free: freeDl() MCQs per download (demo 10, free account 50); the Test Preparation plan: the paper
  // and all its alternatives. (SBAccess.unlimited('prep_q') is the paid Test Preparation plan; js/sb_access.js.)
  // Free download size = this person's free MCQs: demo user 10, free account 50 (SBAccess.free('prep_q'), from the server; 2026-11-20).
  function freeDl() {
    try { var f = window.SBAccess && window.SBAccess.free && window.SBAccess.free('prep_q'); if (f && f.limit > 0) return f.limit; } catch (e) { /* default below */ }
    return window.SBAccess && window.SBAccess.isDemo && window.SBAccess.isDemo() ? 10 : 50;
  }
  function paidPrep() {
    try { return !!(window.SBAccess && window.SBAccess.unlimited && window.SBAccess.unlimited('prep_q', {cls: S.cls, subject: S.ct && S.ct.s})); } catch (e) { return false; }
  }
  function ctDownload(all) {
    if (!S || !S.ct) return;
    var paid = paidPrep(), ids = [], FREE_DL = freeDl();
    S.ct.qs.forEach(function (id) { ids.push(id); });
    if (all && paid) S.ct.qs.forEach(function (id) { (S.ct.alt[id] || []).forEach(function (a) { if (ids.indexOf(a) < 0) ids.push(a); }); });
    if (!paid) ids = ids.slice(0, FREE_DL);
    var title = 'Class ' + S.ct.cls + ' · ' + S.ct.name + ' · ' + ids.length + ' MCQs';
    var qh = ids.map(function (id, i) {
      var x = S.ct.items[id], rtl = isUrdu(x.q);
      return '<li' + (rtl ? ' dir="rtl"' : '') + '><div class="q">' + richText(stem(x.q)) + '</div><ol type="A">' +
        x.o.map(function (o) { return '<li>' + richText(o) + '</li>'; }).join('') + '</ol></li>';
    }).join('');
    var key = ids.map(function (id, i) { return '<span>' + (i + 1) + '. ' + String.fromCharCode(65 + S.ct.items[id].a) + '</span>'; }).join('');
    var css = Array.prototype.map.call(doc.querySelectorAll('link[rel=stylesheet][href*="katex"]'), function (l) { return '<link rel="stylesheet" href="' + esc(l.href) + '">'; }).join('');
    var html = '<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' + esc(title) + '</title>' + css +
      '<style>body{font:15px/1.5 system-ui,"Noto Nastaliq Urdu",sans-serif;color:#111;max-width:860px;margin:24px auto;padding:0 16px}h1{font-size:20px;margin:0 0 4px}' +
      '.sub{color:#555;margin:0 0 16px}.bar{position:sticky;top:0;background:#fff;padding:8px 0;border-bottom:1px solid #ddd;margin-bottom:12px;display:flex;gap:8px;flex-wrap:wrap}' +
      '.bar button{padding:8px 16px;border:0;border-radius:8px;background:#2563eb;color:#fff;font-size:15px;cursor:pointer}' +
      'ol.qs>li{margin:0 0 14px;break-inside:avoid}ol.qs .q{font-weight:600}ol[type=A]{margin:4px 0 0;padding-left:28px;display:grid;grid-template-columns:1fr 1fr;gap:2px 24px}' +
      '@media(max-width:600px){ol[type=A]{grid-template-columns:1fr}}.key{display:flex;flex-wrap:wrap;gap:6px 18px;border-top:2px solid #111;padding-top:10px;break-before:page}' +
      '[dir=rtl] ol[type=A]{padding-right:28px;padding-left:0}@media print{.bar{display:none}body{margin:0}}</style></head><body>' +
      '<div class="bar"><button onclick="window.print()">🖨️ Print / Save as PDF</button></div>' +
      '<h1>' + esc(title) + '</h1><p class="sub">SpaceBook · Subject wise test' + (paid ? '' : ' · Free plan: up to ' + FREE_DL + ' MCQs per download') + '</p>' +
      '<ol class="qs">' + qh + '</ol><h2>Answer key</h2><div class="key">' + key + '</div></body></html>';
    var w = window.open('', '_blank');
    if (!w) { alertBox('Allow pop-ups for this site to download the paper.'); return; }
    w.document.open(); w.document.write(html); w.document.close();
  }
  function alertBox(msg) { var b = doc.getElementById('sbppBody'); if (b) b.insertAdjacentHTML('afterbegin', '<div class="sbpp-note">' + esc(msg) + '</div>'); }
  function ctDownloadMenu() {
    if (!S || !S.ct) return;
    if (!paidPrep()) { ctDownload(false); return; }
    closeBook();
    var n = S.ct.qs.length, all = {};
    S.ct.qs.forEach(function (id) { all[id] = 1; (S.ct.alt[id] || []).forEach(function (a) { all[a] = 1; }); });
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal'; wrap.id = 'sbppBook';
    wrap.innerHTML = '<div class="sbpp-dlbox" role="dialog" aria-label="Download"><h3>Download ' + esc(S.ct.name) + '</h3>' +
      '<button type="button" class="sbpp-btn" data-act="dl-paper">The paper · ' + n + ' MCQs</button>' +
      '<button type="button" class="sbpp-btn" data-act="dl-all">Paper + all alternatives · ' + Object.keys(all).length + ' MCQs</button>' +
      '<button type="button" class="sbpp-btn" data-act="closebook">Cancel</button></div>';
    doc.body.appendChild(wrap);
  }

  // ---------- "Download Paper" above both sides of the Past Paper Based Test (Irfan, 2026-11-22) ----------
  // Left button: the Practice Paper (the similar course MCQ now shown for every past question); right button: the real Past Paper.
  // A colourful A4 paper (header band, candidate strip, two columns of MCQs, answer key page) opens and goes straight to Save as PDF.
  // Free plan: one paper on each side, at most 100 MCQs; the Teacher plan (SBAccess.unlimited('prep_q')) downloads every paper in full.
  // The app makes the same paper (android-work ui/practice/testprep/PaperDownload.kt).
  var PPDL_KEY = 'sbPastPrep:dl:v1', PPDL_FREE = 100;
  function ppdlRec() { try { var r = JSON.parse(localStorage.getItem(PPDL_KEY) || '{}'); return r && typeof r === 'object' ? r : {}; } catch (e) { return {}; } }
  function ppdlSave(r) { try { localStorage.setItem(PPDL_KEY, JSON.stringify(r)); } catch (e) { /* private window: the limit holds for this visit only */ } }
  var ppdlMem = {};
  function dlRow() {
    if (!S || S.tab !== 'past' || !S.data || !S.data.qs.length) return '';
    var dl = svg('<path d="M12 3.5v11M7 10l5 5 5-5"/><path d="M4.5 16.5v2.5a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5v-2.5"/>', 19);
    var b = function (kind, sub) {
      return '<button type="button" class="sbpp-ppdl sbpp-ppdl-' + kind + '" data-act="ppdl" data-kind="' + kind + '"><span class="sbpp-ppdli">' + dl + '</span>' +
        '<span class="sbpp-ppdlt"><b>Download Paper</b><small>' + sub + '</small></span></button>';
    };
    return '<div class="sbpp-dlrow">' + b('practice', 'Practice Questions') + b('past', esc(S.data.board) + ' Past Paper') + '</div>';
  }
  function ppdlItems(kind) {
    var out = [], seen = {};
    S.data.qs.forEach(function (q) {
      if (kind === 'past') { out.push({q: q.q, o: q.o, a: q.a, t: ''}); return; }
      // the practice MCQ shown for this question; when two past questions share it, the next similar one (no repeats in the paper)
      var pk = currentPick(q), it = pk && pk.item;
      if (it && seen[stem(it.q)]) {
        it = null;
        choices(q).some(function (id) { var x = itemFor(id); if (x && !seen[stem(x.q)]) { it = x; return true; } return false; });
      }
      if (!it) return;
      seen[stem(it.q)] = 1;
      out.push({q: stem(it.q), o: it.o, a: it.a, t: [it.c ? 'Class ' + it.c : '', it.t || ''].filter(Boolean).join(' · ')});
    });
    return out;
  }
  function ppdlBlocked(kind, had) {
    closeBook();
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal'; wrap.id = 'sbppBook';
    wrap.style.setProperty('--pp', (S && S.test && S.test.color) || '#2563eb');
    wrap.innerHTML = '<div class="sbpp-dlbox sbpp-dlfree" role="dialog" aria-label="Free plan"><h3>🎁 Your free ' + (kind === 'past' ? 'Past Paper' : 'Practice Paper') + ' is used</h3>' +
      '<p>The free plan downloads <b>one Past Paper and one Practice Paper</b> (up to ' + PPDL_FREE + ' MCQs each). You downloaded <b>' + esc(had) + '</b>.</p>' +
      '<p>Get the <b>Teacher plan</b> to download every paper of every test, in full.</p>' +
      '<button type="button" class="sbpp-btn sbpp-dl" data-act="ppdl-plans">⭐ See Student &amp; Teacher plans</button>' +
      '<button type="button" class="sbpp-btn" data-act="closebook">Close</button></div>';
    doc.body.appendChild(wrap);
  }
  // the free plan sees a notice first (Irfan, 2026-11-22): what is free, what the plans give, and the Download button right there (go = pressed in it)
  function ppdlNotice(kind) {
    closeBook();
    var side = kind === 'past' ? 'Past Paper' : 'Practice Paper';
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal'; wrap.id = 'sbppBook';
    wrap.style.setProperty('--pp', (S && S.test && S.test.color) || '#2563eb');
    wrap.innerHTML = '<div class="sbpp-dlbox sbpp-dlfree" role="dialog" aria-label="Free plan"><h3>🎁 Free plan: 1 ' + side + '</h3>' +
      '<p>On the free plan you can download <b>1 Past Paper and 1 Practice Paper</b> (up to ' + PPDL_FREE + ' MCQs each). Download this one now and see how it looks.</p>' +
      '<p>With a paid plan you get much more: the <b>Teacher plan</b> downloads every paper of every test in full, with all Tests Preps; the <b>Student plan</b> opens all chapters of one class.</p>' +
      '<button type="button" class="sbpp-btn sbpp-dl" data-act="ppdl-go" data-kind="' + kind + '">⬇️ Download my free ' + side + '</button>' +
      '<button type="button" class="sbpp-btn" data-act="ppdl-plans">⭐ See Student &amp; Teacher plans</button></div>';
    doc.body.appendChild(wrap);
  }
  function ppdl(kind, go) {
    if (!S || !S.data) return;
    var paid = paidPrep(), name = S.test.title + ' · ' + S.data.board + ' ' + fmtDate(S.data), id = S.test.id + ':' + S.data.id;
    if (!paid) {
      var r = ppdlRec(), had = r[kind] || ppdlMem[kind];
      if (had && had.id !== id) { ppdlBlocked(kind, had.name); return; }
      if (!go) { ppdlNotice(kind); return; }
      r[kind] = ppdlMem[kind] = {id: id, name: name};
      ppdlSave(r);
    }
    var items = ppdlItems(kind);
    if (!paid) items = items.slice(0, PPDL_FREE);
    if (!items.length) { alertBox('There are no questions to download yet.'); return; }
    var html = paperDoc({
      kind: kind, items: items, free: !paid,
      test: S.test.title, full: S.test.fullName || '',
      title: kind === 'past' ? S.data.board + ' Past Paper' : 'Practice Paper',
      sub: kind === 'past' ? (S.data.folder || S.test.title) + ' · ' + fmtDate(S.data) + (S.data.board === 'Model' ? ' · model paper from real past questions' : '')
        : 'Similar MCQs from the course (Classes 1–12) for the ' + S.data.board + ' ' + fmtDate(S.data) + ' paper',
      file: 'SpaceBook ' + S.test.title + ' ' + (kind === 'past' ? S.data.board + ' Past Paper ' : 'Practice Paper ') + fmtDate(S.data)
    });
    var w = window.open('', '_blank');
    if (!w) { alertBox('Allow pop-ups for this site to download the paper.'); return; }
    w.document.open(); w.document.write(html); w.document.close();
  }
  // the paper itself: o = {kind: past|practice, items: [{q, o, a, t}], title, sub, test, full, file, free}
  function paperDoc(o) {
    var past = o.kind === 'past', n = o.items.length;
    var c1 = past ? '#f97316' : '#2563eb', c2 = past ? '#dc2626' : '#7c3aed', tint = past ? '#fff7ed' : '#eff6ff', edge = past ? '#fdba74' : '#93c5fd';
    var qh = o.items.map(function (x, i) {
      var rtl = isUrdu(x.q);
      return '<li class="qq"' + (rtl ? ' dir="rtl" lang="ur"' : '') + '><div class="qh"><span class="qn">' + (i + 1) + '</span><div class="qt">' + richText(x.q) +
        (x.t ? '<div class="tp">' + esc(x.t) + '</div>' : '') + '</div></div><ol class="op">' +
        (x.o || []).map(function (t, k) { return '<li' + dirAttr(t) + '><span class="ol l' + k % 4 + '">' + String.fromCharCode(65 + k) + '</span><span>' + richText(t) + '</span></li>'; }).join('') +
        '</ol></li>';
    }).join('');
    var key = o.items.map(function (x, i) {
      var k = x.a >= 0 && x.a < (x.o || []).length ? x.a : -1;
      return '<span class="kk"><b>' + (i + 1) + '</b><i class="l' + (k < 0 ? 'x' : k % 4) + '">' + (k < 0 ? '–' : String.fromCharCode(65 + k)) + '</i></span>';
    }).join('');
    var css = Array.prototype.map.call(doc.querySelectorAll('link[rel=stylesheet][href*="katex"]'), function (l) { return '<link rel="stylesheet" href="' + esc(l.href) + '">'; }).join('');
    var st = '@page{size:A4;margin:11mm 10mm 13mm}*{box-sizing:border-box;-webkit-print-color-adjust:exact;print-color-adjust:exact}' +
      'html{background:#e9eef6}body{margin:0;font:13.5px/1.45 "Segoe UI",system-ui,-apple-system,Roboto,"Noto Nastaliq Urdu","Jameel Noori Nastaleeq",sans-serif;color:#0f172a}' +
      '.tb{position:sticky;top:0;z-index:3;display:flex;gap:8px;flex-wrap:wrap;align-items:center;justify-content:center;padding:10px 12px;background:#0f172a}' +
      '.tb button{font:inherit;font-weight:800;font-size:15px;padding:10px 18px;border:0;border-radius:999px;cursor:pointer;color:#fff;background:linear-gradient(90deg,' + c1 + ',' + c2 + ')}' +
      '.tb button.g{background:#334155}.tb small{color:#cbd5e1;width:100%;text-align:center}' +
      '.sheet{max-width:820px;margin:16px auto;background:#fff;padding:22px 24px 30px;border-radius:14px;box-shadow:0 10px 30px rgba(15,23,42,.15)}' +
      '.hd{position:relative;overflow:hidden;border-radius:16px;padding:16px 20px;color:#fff;background:linear-gradient(120deg,' + c1 + ',' + c2 + ')}' +
      '.hd:after{content:"";position:absolute;right:-40px;top:-50px;width:190px;height:190px;border-radius:50%;background:rgba(255,255,255,.14)}' +
      '.hd:before{content:"";position:absolute;right:70px;bottom:-60px;width:120px;height:120px;border-radius:50%;background:rgba(255,255,255,.10)}' +
      '.br{display:flex;align-items:center;gap:8px;font-weight:900;font-size:15px;letter-spacing:.3px;position:relative;z-index:1}.br i{font-style:normal;font-size:20px}' +
      '.pl{margin-left:auto;background:#fff;color:' + c2 + ';border-radius:999px;padding:3px 12px;font-size:12px;font-weight:900}' +
      '.hd h1{margin:8px 0 2px;font-size:24px;line-height:1.2;position:relative;z-index:1}.hd .sb{opacity:.95;font-weight:600;position:relative;z-index:1}' +
      '.ch{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px;position:relative;z-index:1}.ch span{background:rgba(255,255,255,.2);border:1px solid rgba(255,255,255,.45);border-radius:999px;padding:3px 11px;font-size:12px;font-weight:800}' +
      '.cd{display:grid;grid-template-columns:2fr 1fr 1fr 1fr;gap:8px;margin:12px 0 10px}.cd div{border:1.5px dashed ' + edge + ';background:' + tint + ';border-radius:10px;padding:6px 10px 14px;font-size:11px;font-weight:800;color:#475569;text-transform:uppercase;letter-spacing:.4px}' +
      '.in{display:flex;gap:8px;align-items:flex-start;background:#f8fafc;border-left:4px solid ' + c1 + ';border-radius:8px;padding:7px 12px;font-size:12px;color:#334155;margin-bottom:14px}' +
      'ol.qs{list-style:none;margin:0;padding:0;column-gap:22px;column-rule:1px solid #e2e8f0}' +
      '.qq{break-inside:avoid;margin:0 0 12px;padding:8px 10px 9px;border-radius:12px;background:linear-gradient(180deg,' + tint + ',#fff 70%);border:1px solid #edf2f7}' +
      '.qh{display:flex;gap:8px;align-items:flex-start}.qn{flex:none;min-width:24px;height:24px;padding:0 5px;border-radius:999px;display:grid;place-items:center;font-size:12px;font-weight:900;color:#fff;background:linear-gradient(135deg,' + c1 + ',' + c2 + ')}' +
      '.qt{font-weight:700;min-width:0;overflow-wrap:anywhere}.tp{font-weight:600;font-size:10.5px;color:#64748b;margin-top:2px}' +
      'ol.op{list-style:none;margin:6px 0 0;padding:0;display:grid;grid-template-columns:1fr 1fr;gap:4px 10px}ol.op li{display:flex;gap:6px;align-items:flex-start;min-width:0;overflow-wrap:anywhere}' +
      '.ol{flex:none;width:19px;height:19px;border-radius:50%;display:grid;place-items:center;font-size:10.5px;font-weight:900;border:1.5px solid}' +
      '.l0{color:#1d4ed8;border-color:#93c5fd;background:#eff6ff}.l1{color:#047857;border-color:#6ee7b7;background:#ecfdf5}.l2{color:#c2410c;border-color:#fdba74;background:#fff7ed}.l3{color:#7e22ce;border-color:#d8b4fe;background:#faf5ff}.lx{color:#64748b;border-color:#cbd5e1;background:#f8fafc}' +
      '[dir=rtl] .qt{font-size:15px;line-height:1.9}' +
      '.ak{break-before:page;margin-top:22px}.ak h2{margin:0 0 10px;padding:10px 16px;border-radius:12px;color:#fff;font-size:18px;background:linear-gradient(120deg,' + c1 + ',' + c2 + ')}' +
      '.key{display:grid;grid-template-columns:repeat(auto-fill,minmax(64px,1fr));gap:6px}.kk{display:flex;align-items:center;justify-content:space-between;gap:4px;border:1px solid #e2e8f0;border-radius:8px;padding:3px 6px 3px 8px;font-size:12px}' +
      '.kk i{font-style:normal;font-weight:900;width:22px;height:22px;border-radius:50%;display:grid;place-items:center;border:1.5px solid}' +
      '.ft{margin-top:16px;text-align:center;font-size:11px;color:#64748b}.ft b{color:' + c2 + '}' +
      '.fr{margin-top:8px;text-align:center;font-size:11.5px;font-weight:700;color:#92400e;background:#fef3c7;border-radius:8px;padding:6px}' +
      '@media(max-width:640px){.sheet{margin:0;border-radius:0;padding:14px 12px 24px}.cd{grid-template-columns:1fr 1fr}.hd h1{font-size:20px}}' +
      '@media print{html,body{background:#fff}.tb{display:none}.sheet{margin:0;max-width:none;padding:0;box-shadow:none;border-radius:0}ol.qs{columns:2}.cd{grid-template-columns:2fr 1fr 1fr 1fr}}';
    var auto = '<script>(function(){var go=function(){setTimeout(function(){try{window.focus();window.print();}catch(e){}},450);};' +
      'if(document.fonts&&document.fonts.ready)document.fonts.ready.then(go);else window.addEventListener("load",go);})();<\/script>';
    return '<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' + esc(o.file) + '</title>' + css +
      '<style>' + st + '</style></head><body>' +
      '<div class="tb"><button type="button" onclick="window.print()">⬇️ Download PDF</button><button type="button" class="g" onclick="window.print()">🖨️ Print</button>' +
      '<small>In the window that opens, choose “Save as PDF”.</small></div>' +
      '<div class="sheet"><header class="hd"><div class="br"><i>📘</i>SpaceBook · Tests Preps<span class="pl">' + (past ? '📜 PAST PAPER' : '🧠 PRACTICE PAPER') + '</span></div>' +
        '<h1>' + esc(o.test) + ' · ' + esc(o.title) + '</h1><div class="sb">' + esc(o.sub) + '</div>' +
        '<div class="ch"><span>📝 ' + n + ' MCQs</span><span>✅ ' + n + ' marks</span>' + (o.full ? '<span>🎯 ' + esc(o.full) + '</span>' : '') + '</div></header>' +
      '<div class="cd"><div>Name</div><div>Roll No.</div><div>Date</div><div>Score&nbsp;&nbsp;/ ' + n + '</div></div>' +
      '<div class="in">💡 <span>Choose the one best answer for each question. Each question carries one mark. The answer key is on the last page.</span></div>' +
      '<ol class="qs">' + qh + '</ol>' +
      '<section class="ak"><h2>🔑 Answer key · ' + esc(o.test) + ' ' + esc(o.title) + '</h2><div class="key">' + key + '</div>' +
      (o.free ? '<div class="fr">Free plan: one Past Paper and one Practice Paper, up to ' + PPDL_FREE + ' MCQs each. The Teacher plan downloads every paper in full.</div>' : '') +
      '<div class="ft">Made with <b>SpaceBook</b> · spacebook.pk · Prepare Smart • Practice More • Score Higher</div></section></div>' + auto + '</body></html>';
  }

  // ---------- Word Bank (2026-11-22): every word of the books as posts, js/sb_word_bank.js ----------
  function wbLoad(body) {
    if (!window.SBWordBank) {        // in lazy.html; a page whose lazy.html is older than it loads it here once
      body.innerHTML = '<div class="sbpp-wait">Loading the Word Bank…</div>';
      var sc = doc.createElement('script'); sc.src = 'js/sb_word_bank.js?v=sb1122b';
      sc.onload = function () { if (S && S.tab === 'words' && window.SBWordBank) wbLoad(body); };
      sc.onerror = function () { body.innerHTML = '<div class="sbpp-empty">The Word Bank could not be loaded. Check the connection and try again. <button type="button" class="sbpp-btn" data-act="retry">Try again</button></div>'; };
      doc.head.appendChild(sc);
      return;
    }
    window.SBWordBank.mount(body, {});
    if (!body._sbwbStats) { body._sbwbStats = true; body.addEventListener('click', function () { setTimeout(function () { if (S && S.tab === 'words') renderStats(); }, 350); }); }
  }
  function wbStats(el) {
    var t = window.SBWordBank ? window.SBWordBank.tally() : null;
    if (!t) { el.innerHTML = ''; return; }
    var k = 0, l = 0, m = 0;
    Object.keys(t).forEach(function (L) { k += t[L].k; l += t[L].l; m += t[L].m; });
    el.innerHTML = '<span class="sbpp-stat ok" title="Words you marked Already know">✓ ' + k + ' known</span>' +
      '<span class="sbpp-stat sbpp-prog" title="Words you marked Learnt now">⭐ ' + l + ' learnt</span>' +
      '<span class="sbpp-stat" title="Learnt words you checked and got right">🏆 ' + m + ' mastered</span>';
  }

  // ---------- Class wise Test: one paper per class from all its books, only MCQs that fit this test (content/classwise) ----------
  // Class N: N x 100 MCQs, each can be changed N-1 times. The MCQs themselves are in content/classtests/clsN.json (all the class's books).
  var CW_BASE = 'content/classwise/', cwTestCache = {};
  function cwTest(id) {
    if (!cwTestCache[id]) cwTestCache[id] = getJSON(CW_BASE + id + '.json').catch(function (e) { delete cwTestCache[id]; throw e; });
    return cwTestCache[id];
  }
  function cwClassFile(c) {
    var f = 'cls' + c + '.json';
    if (!ctCache[f]) ctCache[f] = getJSON(CT_BASE + f).catch(function (e) { delete ctCache[f]; throw e; });
    return ctCache[f];
  }
  function cwBar(bar) {
    var o = '';
    for (var c = 1; c <= 12; c++) o += '<option value="' + c + '"' + (c === S.cls ? ' selected' : '') + '>Class ' + c + ' · ' + (c * 100) + ' MCQs</option>';
    var ch = S.cls - 1;
    bar.innerHTML = '<label class="sbpp-field"><span>Class</span><select data-act="cls">' + o + '</select></label>' +
      (S.cw && S.cw.n ? '<button type="button" class="sbpp-btn sbpp-dl" data-act="download">⬇️ Download / Print</button>' : '') +
      '<span class="sbpp-hint"><i aria-hidden="true">💡</i> All the books of Class ' + S.cls + ', only MCQs that fit ' + esc(S.test.title) + ' · ' +
        (ch ? '🔄 each question can be changed ' + ch + ' time' + (ch === 1 ? '' : 's') : 'Class 1 questions cannot be changed') + '</span>';
  }
  function cwLoad(body) {
    var cls = S.cls, tid = S.test.id;
    body.innerHTML = '<div class="sbpp-wait">Loading the Class ' + cls + ' test…</div>';
    Promise.all([cwTest(tid), cwClassFile(cls)]).then(function (res) {
      if (!S || S.tab !== 'class' || S.cls !== cls || S.test.id !== tid) return;
      var c = res[0].classes && res[0].classes[String(cls)];
      S.cw = c ? {cls: cls, b: c.b, target: c.target, ch: c.ch, n: c.n, sl: c.sl.map(function (x) { return x.split('|'); }), books: res[1].books || {}} : null;
      S.pick = {};
      renderBar();
      if (!S.cw || !S.cw.n) {
        body.innerHTML = '<div class="sbpp-empty"><b>No Class ' + cls + ' MCQs fit ' + esc(S.test.title) + ' yet.</b><br>They are being added. Try another class above.</div>';
        renderStats();
        return;
      }
      renderRows(); renderStats();
    }).catch(function () {
      if (S && S.tab === 'class') body.innerHTML = '<div class="sbpp-empty">This test could not be loaded. Check the connection and try again. <button type="button" class="sbpp-btn" data-act="retry">Try again</button></div>';
    });
  }
  // "bi:itemId" -> the MCQ with its book
  function cwItem(ref) {
    var k = ref.indexOf(':'), s = S.cw.b[+ref.slice(0, k)], id = ref.slice(k + 1), bk = S.cw.books[s], x = bk && bk.items[id];
    return x ? {i: s + '/' + id, s: s, c: S.cw.cls, u: x.u, q: x.q, o: x.o, a: x.a, e: x.e, ur: x.ur, t: x.t} : null;
  }
  function cwPick(n) {
    var refs = S.cw && S.cw.sl[n - 1];
    if (!refs) return null;
    var key = 'cw:' + S.cw.cls + ':' + n, p = S.pick[key] || (S.pick[key] = {pos: 0});
    return {key: key, pos: p.pos, ids: refs, item: cwItem(refs[p.pos])};
  }
  function cwKey(n, it) { return 'w:' + S.cw.cls + ':' + n + ':' + it.i; }
  function cwCard(n) {
    var pk = cwPick(n);
    if (!pk || !pk.item) return '';
    var it = pk.item, chosen = S.done[cwKey(n, it)], fb = '', left = pk.ids.length - 1;
    if (chosen != null) {
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
        (it.e ? '<div class="sbpp-ex">' + richText(it.e) + '</div>' : '') + '</div>';
    }
    var main = stem(it.q), why = S.cw.ch === 0 ? 'Class 1 questions cannot be changed' : 'No other matching question for this one yet', tot = S.cw.n;
    return '<section class="sbpp-row sbpp-single' + onCls(n - 1) + '" data-n="' + n + '" aria-label="Question ' + n + '"><div class="sbpp-card sbpp-course">' +
      headHtml('course', n - 1, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip">Class ' + esc(S.cw.cls) + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count">' + (left ? (pk.pos + 1) + ' / ' + pk.ids.length : '') + '</span></div>' +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + urduHtml(main, it.ur) + optsHtml(it.o, it.a, chosen, 'w', n) + fb +
      practiceActs(n, cwKey(n, it), left ? false : why, true, n - 1, tot, isMathQ(it.q, it.o, it.s)) +
      '</div></div></section>';
  }
  function cwPager(pages) {
    if (pages < 2) return '';
    var o = '';
    for (var i = 0; i < pages; i++) o += '<option value="' + i + '"' + (i === S.page ? ' selected' : '') + '>' + (i * PER_PAGE + 1) + '–' + Math.min((i + 1) * PER_PAGE, S.cw.n) + '</option>';
    return '<nav class="sbpp-pager sbpp-cwpager" aria-label="Questions">' +
      '<button type="button" class="sbpp-pg" data-act="cw-prev"' + (S.page ? '' : ' disabled') + '>‹ Prev</button>' +
      '<select data-act="cw-page" aria-label="Questions">' + o + '</select>' +
      '<span class="sbpp-pgof">Page ' + (S.page + 1) + ' of ' + pages + '</span>' +
      '<button type="button" class="sbpp-pg" data-act="cw-next"' + (S.page < pages - 1 ? '' : ' disabled') + '>Next ›</button></nav>';
  }
  function cwRows(body) {
    var total = S.cw.n, pages = Math.ceil(total / PER_PAGE);
    if (S.page >= pages) S.page = pages - 1;
    if (S.page < 0) S.page = 0;
    syncIdx(total);
    var from = S.page * PER_PAGE, out = '';
    for (var n = from + 1; n <= Math.min(total, from + PER_PAGE); n++) out += cwCard(n);
    body.innerHTML = '<div class="sbpp-cols sbpp-cols1" aria-hidden="true"><div>🏫 Class ' + S.cw.cls + ' · all books · ' + total + ' MCQs for ' + esc(S.test.title) +
        (S.cw.ch ? ' · up to ' + S.cw.ch + ' change' + (S.cw.ch === 1 ? '' : 's') + ' per question' : ' · no changes in Class 1') + '</div></div>' +
      (total < S.cw.target ? '<p class="sbpp-note">Class ' + S.cw.cls + ' has ' + total + ' MCQs that fit ' + esc(S.test.title) + ' so far, out of ' + S.cw.target +
        '. More are being added; no unrelated questions are used to fill the gap.</p>' : '') +
      '<div class="sbpp-deck">' + out + '</div>' + navRow() + cwPager(pages);
    syncNav();
  }
  function cwAnswer(n, k) {
    var pk = cwPick(n);
    if (!pk || !pk.item) return;
    var it = pk.item, key = cwKey(n, it);
    if (S.done[key] != null) return;
    S.done[key] = k;
    logAnswer(k === it.a, {key: key, test: S.test.id, src: 'course', q: it.q, ur: urduOf(it.q, it.ur), o: it.o, a: it.a, chosen: k, e: it.e || '', t: it.t || '',
      s: it.s, u: it.u, c: it.c, paper: 'Class ' + S.cw.cls + ' · Class wise Test', ts: Date.now()});
    saveAnswers();
    cwRedraw(n);
  }
  function cwRedraw(n) { var el = doc.querySelector('.sbpp-row[data-n="' + n + '"]'); if (el) el.outerHTML = cwCard(n); }
  function cwChange(n) {
    var pk = cwPick(n);
    if (!pk || pk.ids.length < 2) return;
    S.pick[pk.key].pos = (pk.pos + 1) % pk.ids.length;
    cwRedraw(n);
    var b = doc.querySelector('.sbpp-row[data-n="' + n + '"] [data-act="change"]');
    if (b) b.focus();
  }
  function cwDone() {
    var pre = 'w:' + S.cw.cls + ':', seen = {};
    Object.keys(S.done).forEach(function (k) { if (k.indexOf(pre) === 0) seen[k.split(':')[2]] = 1; });
    return Object.keys(seen).length;
  }
  function cwStats(el, t, n, mine) {
    var cd = S.cw ? cwDone() : 0;
    el.innerHTML = (S.cw ? '<span class="sbpp-stat sbpp-prog" title="Questions of this class test you have answered">📝 ' + cd + '/' + S.cw.n + '</span>' : '') +
      '<span class="sbpp-stat ok" title="Right answers in this test">✔ ' + t.right + '</span>' +
      '<span class="sbpp-stat no" title="Wrong answers in this test">✖ ' + t.wrong + '</span>' +
      '<span class="sbpp-stat" title="Accuracy in this test">' + (n ? Math.round(t.right * 100 / n) : 0) + '%</span>' +
      '<button type="button" class="sbpp-stat sbpp-re" data-act="restudy"' + (mine ? '' : ' disabled') + '>🔁 Restudy (' + mine + ')</button>' + savedPill() +
      (cd ? '<button type="button" class="sbpp-stat sbpp-re" data-act="retake" title="Clear your answers to this class test and start again">↺ Retake</button>' : '');
  }
  function cwRetake() {
    if (!S.cw) return;
    var pre = 'w:' + S.cw.cls + ':';
    Object.keys(S.done).forEach(function (k) { if (k.indexOf(pre) === 0) delete S.done[k]; });
    saveAnswers(); S.page = 0; S.idx = 0; S.pick = {}; renderRows(); renderStats();
  }
  // Download / Print, as in the Subject wise tab: free plan 100 MCQs; the Test Preparation plan: the whole paper, or the paper and every change
  function cwDownload(all) {
    if (!S || !S.cw) return;
    var paid = paidPrep(), refs = [], FREE_DL = freeDl();
    S.cw.sl.forEach(function (x) { refs.push(x[0]); });
    if (all && paid) S.cw.sl.forEach(function (x) { x.slice(1).forEach(function (r) { refs.push(r); }); });
    if (!paid) refs = refs.slice(0, FREE_DL);
    var items = refs.map(cwItem).filter(Boolean);
    printPaper('Class ' + S.cw.cls + ' · ' + S.test.title + ' · ' + items.length + ' MCQs',
      'SpaceBook · Class wise Test · all Class ' + S.cw.cls + ' books' + (paid ? '' : ' · Free plan: up to ' + FREE_DL + ' MCQs per download'), items);
  }
  function cwDownloadMenu() {
    if (!S || !S.cw) return;
    if (!paidPrep()) { cwDownload(false); return; }
    closeBook();
    var alts = S.cw.sl.reduce(function (k, x) { return k + x.length - 1; }, 0);
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal'; wrap.id = 'sbppBook';
    wrap.innerHTML = '<div class="sbpp-dlbox" role="dialog" aria-label="Download"><h3>Download Class ' + S.cw.cls + ' · ' + esc(S.test.title) + '</h3>' +
      '<button type="button" class="sbpp-btn" data-act="dl-paper">The paper · ' + S.cw.n + ' MCQs</button>' +
      (alts ? '<button type="button" class="sbpp-btn" data-act="dl-all">Paper + all changes · ' + (S.cw.n + alts) + ' MCQs</button>' : '') +
      '<button type="button" class="sbpp-btn" data-act="closebook">Cancel</button></div>';
    doc.body.appendChild(wrap);
  }
  function printPaper(title, sub, items) {
    var qh = items.map(function (x) {
      return '<li' + (isUrdu(x.q) ? ' dir="rtl"' : '') + '><div class="q">' + richText(stem(x.q)) + '</div><ol type="A">' +
        x.o.map(function (o) { return '<li>' + richText(o) + '</li>'; }).join('') + '</ol></li>';
    }).join('');
    var key = items.map(function (x, i) { return '<span>' + (i + 1) + '. ' + String.fromCharCode(65 + x.a) + '</span>'; }).join('');
    var css = Array.prototype.map.call(doc.querySelectorAll('link[rel=stylesheet][href*="katex"]'), function (l) { return '<link rel="stylesheet" href="' + esc(l.href) + '">'; }).join('');
    var html = '<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' + esc(title) + '</title>' + css +
      '<style>body{font:15px/1.5 system-ui,"Noto Nastaliq Urdu",sans-serif;color:#111;max-width:860px;margin:24px auto;padding:0 16px}h1{font-size:20px;margin:0 0 4px}' +
      '.sub{color:#555;margin:0 0 16px}.bar{position:sticky;top:0;background:#fff;padding:8px 0;border-bottom:1px solid #ddd;margin-bottom:12px;display:flex;gap:8px;flex-wrap:wrap}' +
      '.bar button{padding:8px 16px;border:0;border-radius:8px;background:#2563eb;color:#fff;font-size:15px;cursor:pointer}' +
      'ol.qs>li{margin:0 0 14px;break-inside:avoid}ol.qs .q{font-weight:600}ol[type=A]{margin:4px 0 0;padding-left:28px;display:grid;grid-template-columns:1fr 1fr;gap:2px 24px}' +
      '@media(max-width:600px){ol[type=A]{grid-template-columns:1fr}}.key{display:flex;flex-wrap:wrap;gap:6px 18px;border-top:2px solid #111;padding-top:10px;break-before:page}' +
      '[dir=rtl] ol[type=A]{padding-right:28px;padding-left:0}@media print{.bar{display:none}body{margin:0}}</style></head><body>' +
      '<div class="bar"><button onclick="window.print()">🖨️ Print / Save as PDF</button></div>' +
      '<h1>' + esc(title) + '</h1><p class="sub">' + esc(sub) + '</p>' +
      '<ol class="qs">' + qh + '</ol><h2>Answer key</h2><div class="key">' + key + '</div></body></html>';
    var w = window.open('', '_blank');
    if (!w) { alertBox('Allow pop-ups for this site to download the paper.'); return; }
    w.document.open(); w.document.write(html); w.document.close();
  }

  // ---------- actions ----------
  function answer(kind, n, k) {
    if (kind === 'k') { ctAnswer(n, k); return; }
    if (kind === 'w') { cwAnswer(n, k); return; }
    var q = qByN(n);
    if (!q) return;
    if (kind === 'c') {
      var pk = currentPick(q);
      if (!pk || !pk.item) return;
      var it = pk.item, key = 'c:' + it.i;
      if (S.done[key] != null) return;
      S.done[key] = k;
      logAnswer(k === it.a, {key: key, test: S.test.id, src: 'course', q: it.q, ur: urduOf(it.q, it.ur), o: it.o, a: it.a, chosen: k, e: it.e || '', t: it.t || '',
        s: it.s, u: it.u, c: it.c, paper: S.data.board + ' ' + fmtDate(S.data), ts: Date.now()});
    } else {
      var pkey = 'p:' + S.data.id + ':' + n;
      if (S.done[pkey] != null || q.a < 0) return;
      S.done[pkey] = k;
      logAnswer(k === q.a, {key: pkey, test: S.test.id, src: 'past', q: q.q, ur: urduOf(q.q, q.ur), o: q.o, a: q.a, chosen: k, e: q.ex || '',
        t: S.data.board + ' ' + (S.data.folder || '') + ' · ' + fmtDate(S.data) + ' · Q' + n, ts: Date.now()});
    }
    saveAnswers();
    redrawRow(n);
  }

  function retake() {
    if (!S || !S.data) return;
    var mine = {};
    Object.keys(S.data.bank || {}).forEach(function (id) { mine['c:' + id] = 1; });
    Object.keys(S.data.pool || {}).forEach(function (id) { mine['c:x:' + id] = 1; });
    Object.keys(S.done).forEach(function (k) { if (mine[k] || k.indexOf('p:' + S.data.id + ':') === 0) delete S.done[k]; });
    saveAnswers();
    S.page = 0; S.idx = 0;
    renderRows();
    renderStats();
  }

  function change(n) {
    var q = qByN(n), pk = q && currentPick(q);
    if (!pk) return;
    var p = S.pick[pk.key];
    p.pos = (p.pos + 1) % p.order.length;
    redrawRow(n);
    var b = doc.querySelector('.sbpp-row[data-n="' + n + '"] [data-act="change"]');
    if (b) b.focus();
  }

  // the chapter's page; sbtopic = the question's topic, so the window opens on the Lessons tab at that topic (see the embed code below)
  function bookUrl(s, u, t) {
    var parts = String(t || '').split(' · '), topic = parts.length > 2 ? parts[parts.length - 1] : '';
    return 'book/' + encodeURIComponent(s) + '/' + Math.max(0, u | 0) + '?sbembed=1' + (topic ? '&sbtopic=' + encodeURIComponent(topic.slice(0, 80)) : '');
  }

  function viewBook(item) {
    if (!item || !item.s) return;
    closeBook();
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal';
    wrap.id = 'sbppBook';
    wrap.innerHTML = '<div class="sbpp-sheet" role="dialog" aria-modal="true" aria-label="Book chapter">' +
      '<div class="sbpp-sheet-h"><div><b>📖 ' + esc(item.t || 'Book') + '</b><small>Study the topic, then close this to answer the question.</small></div>' +
      '<button type="button" class="sbpp-x" data-act="closebook" aria-label="Close">✕</button></div>' +
      '<iframe class="sbpp-frame" title="Book chapter" src="' + esc(bookUrl(item.s, item.u, item.t)) + '"></iframe></div>';
    doc.body.appendChild(wrap);
    doc.documentElement.classList.add('sbpp-lock');
    var x = wrap.querySelector('.sbpp-x');
    if (x) x.focus();
  }
  function closeBook() {
    var m = doc.getElementById('sbppBook');
    if (m) m.remove();
    doc.documentElement.classList.remove('sbpp-lock');
  }

  // mode 'saved': the bookmarked questions, shown the same way
  function showRestudy(mode) {
    if (mode !== undefined) S.listMode = mode;
    var saved = S.listMode === 'saved';
    var list = (saved ? bmList() : record().restudy).filter(function (x) { return x.test === S.test.id; });
    var body = doc.getElementById('sbppBody');
    if (!body) return;
    S.restudy = list;
    body.innerHTML = '<div class="sbpp-rehead"><h2>' + (saved ? '🔖 Saved: ' + list.length + ' bookmarked question' + (list.length === 1 ? '' : 's')
        : '🔁 Restudy: ' + list.length + ' question' + (list.length === 1 ? '' : 's') + ' you got wrong') + '</h2>' +
      '<button type="button" class="sbpp-btn" data-act="leave-restudy">← Back to the paper</button></div>' +
      (list.length ? list.map(function (x, i) {
        return '<section class="sbpp-card sbpp-restudy" data-i="' + i + '">' +
          '<div class="sbpp-meta"><span class="sbpp-chip' + (x.src === 'past' ? ' past' : '') + '">' + (x.src === 'past' ? 'Past paper' : 'Class ' + esc(x.c)) +
            '</span><span class="sbpp-topic">' + esc(x.t || '') + '</span></div>' +
          '<div class="sbpp-q"' + dirAttr(x.q) + '>' + richText(stem(x.q)) + '</div>' + urduHtml(x.q, x.ur) +
          '<div class="sbpp-opts">' + x.o.map(function (t, k) {
            return '<button type="button" class="sbpp-opt' + (k === x.chosen && x.chosen >= 0 ? ' was' : '') + '" data-act="reans" data-i="' + i + '" data-k="' + k + '"' + dirAttr(t) + '>' +
              '<span class="sbpp-l">' + String.fromCharCode(65 + k) + '</span><span>' + richText(t) + '</span></button>';
          }).join('') + '</div>' +
          '<div class="sbpp-was">' + (x.chosen >= 0 ? 'Your last answer: ' + String.fromCharCode(65 + x.chosen) + '. Try again.' : 'Choose an answer.') + '</div>' +
          (saved ? '<div class="sbpp-acts"><button type="button" class="sbpp-btn" data-act="unbm" data-i="' + i + '">' + IC.bm + '<span>Remove bookmark</span></button></div>' : '') +
          (x.s || isMathQ(x.q, x.o, x.s) ? '<div class="sbpp-acts">' + (x.s ? '<button type="button" class="sbpp-btn" data-act="rebook" data-i="' + i + '">📖 View in book</button>' : '') +
            (isMathQ(x.q, x.o, x.s) ? hsBtn(i, 'r') : '') + '</div>' : '') +
          '</section>';
      }).join('') : '<div class="sbpp-empty">' + (saved ? 'No bookmarks yet. Press Bookmark under a practice question to keep it here.' : 'Nothing to restudy. Well done!') + '</div>');
  }

  function reanswer(i, k) {
    var x = S.restudy && S.restudy[i];
    var card = doc.querySelector('.sbpp-restudy[data-i="' + i + '"]');
    if (!x || !card || card.classList.contains('done')) return;
    var ok = k === x.a;
    logAnswer(ok, Object.assign({}, x, {chosen: k, ts: Date.now()}));
    card.classList.add('done');
    card.querySelectorAll('.sbpp-opt').forEach(function (b, j) {
      b.disabled = true;
      b.classList.remove('was');
      if (j === x.a) b.classList.add('right'); else if (j === k) b.classList.add('wrong');
    });
    var w = card.querySelector('.sbpp-was');
    var saved = S.listMode === 'saved';
    if (w) w.innerHTML = '<div class="sbpp-fb ' + (ok ? 'ok' : 'no') + '">' + (ok ? (saved ? '✔ Right!' : '✔ Right! Removed from Restudy.') : '✖ The answer is <b>' + richText(x.o[x.a]) + '</b>.' + (saved ? ' Added to Restudy.' : ' It stays in Restudy.')) +
      (x.e ? '<div class="sbpp-ex">' + richText(x.e) + '</div>' : '') + '</div>';
  }

  function backToTests() {
    closeSolve();
    closeBook();
    S = null;
    if (typeof window.renderTestsPreps === 'function') {
      try { window.renderTestsPreps(); } catch (e) { console.error('backToTests renderTestsPreps:', e); }
    } else if (typeof renderTestsPreps === 'function') {
      try { renderTestsPreps(); } catch (e) { console.error('backToTests renderTestsPreps:', e); }
    } else if (typeof window.renderPage === 'function') {
      try { window.renderPage('tests-preps'); } catch (e) { console.error('backToTests renderPage:', e); }
    } else if (typeof renderPage === 'function') {
      try { renderPage('tests-preps'); } catch (e) { console.error('backToTests renderPage:', e); }
    }
    var tab = doc.querySelector('[data-page="tests-preps"]');
    if (tab && !doc.querySelector('.preps-universe-wrapper')) {
      tab.click();
    }
    if (typeof setActiveNav === 'function') setActiveNav('tests-preps');
    else if (typeof window.setActiveNav === 'function') window.setActiveNav('tests-preps');
  }

  doc.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-act], [data-tab]');
    if (!b || !b.closest('.sbpp, .sbpp-modal')) return;
    var act = b.getAttribute('data-act');
    if (b.hasAttribute('data-tab') && !act) {
      var tab = b.getAttribute('data-tab');
      if (tab !== S.tab) { S.tab = tab; S.page = 0; S.idx = 0; S.pick = {}; renderBar(); loadCurrent(); renderStats(); }
      return;
    }
    var n = parseInt(b.getAttribute('data-n'), 10);
    if (act === 'back') backToTests();
    else if (act === 'ans') answer(b.getAttribute('data-kind'), n, parseInt(b.getAttribute('data-k'), 10));
    else if (act === 'change') { if (S.tab === 'subject') ctChange(n); else if (S.tab === 'class') cwChange(n); else change(n); }
    else if (act === 'book') {
      if (S.tab === 'subject') { var cp = ctPick(n); if (cp) viewBook(cp.item); }
      else if (S.tab === 'class') { var wp = cwPick(n); if (wp) viewBook(wp.item); }
      else { var q = qByN(n), pk = q && currentPick(q); if (pk) viewBook(pk.item); }
    }
    else if (act === 'download') { if (S.tab === 'class') cwDownloadMenu(); else ctDownloadMenu(); }
    else if (act === 'dl-paper') { closeBook(); if (S.tab === 'class') cwDownload(false); else ctDownload(false); }
    else if (act === 'dl-all') { closeBook(); if (S.tab === 'class') cwDownload(true); else ctDownload(true); }
    else if (act === 'cw-prev' || act === 'cw-next') { S.page += act === 'cw-next' ? 1 : -1; renderRows(); var tb = doc.getElementById('sbppBar'); if (tb) tb.scrollIntoView({block: 'start'}); }
    else if (act === 'closebook') closeBook();
    else if (act === 'ppdl') ppdl(b.getAttribute('data-kind'));
    else if (act === 'ppdl-go') { closeBook(); ppdl(b.getAttribute('data-kind'), true); }
    else if (act === 'ppdl-plans') { closeBook(); try { if (window.SBBilling && window.SBBilling.open) window.SBBilling.open({plan: 'teacher'}); else if (window.SBAccess) window.SBAccess.paywall('prep_q', {}); } catch (e2) { /* no billing window */ } }
    else if (act === 'solve') openSolve(solveItem(b.getAttribute('data-kind'), n));
    else if (act === 'closesolve') closeSolve();
    else if (act === 'solve-retry') { if (S && S.solving) hsAi(S.solving); }
    else if (act === 'page') { S.page = parseInt(b.getAttribute('data-page'), 10) || 0; renderRows(); var top = doc.getElementById('sbppBar'); if (top) top.scrollIntoView({block: 'start'}); }
    else if (act === 'retry') loadCurrent();
    else if (act === 'urdu') toggleUrdu();
    else if (act === 'restudy') showRestudy('restudy');
    else if (act === 'saved') showRestudy('saved');
    else if (act === 'unbm') { var ux = S.restudy[parseInt(b.getAttribute('data-i'), 10)]; if (ux) { bmToggle(ux); showRestudy(); } }
    else if (act === 'prev' || act === 'next') { if (!b.disabled) goTo(S.idx + (act === 'next' ? 1 : -1)); }
    else if (act === 'pchange') pastChange();
    else if (act === 'pause') togglePause();
    else if (act === 'bm') { bmToggle(bmItemFor(n)); var row = b.closest('.sbpp-row'); if (row) { if (S.tab === 'subject') ctRedraw(n); else if (S.tab === 'class') cwRedraw(n); else redrawRow(n); } }
    else if (act === 'retake') { if (S.tab === 'subject') ctRetake(); else if (S.tab === 'class') cwRetake(); else retake(); }
    else if (act === 'leave-restudy') renderRows();
    else if (act === 'reans') reanswer(parseInt(b.getAttribute('data-i'), 10), parseInt(b.getAttribute('data-k'), 10));
    else if (act === 'rebook') { var x = S.restudy[parseInt(b.getAttribute('data-i'), 10)]; if (x) viewBook(x); }
  });
  doc.addEventListener('change', function (e) {
    var t = e.target;
    if (!t.closest || !t.closest('.sbpp')) return;
    var act = t.getAttribute('data-act');
    if (act === 'paper') { S.paper = S.papers[parseInt(t.value, 10)] || S.paper; S.page = 0; S.idx = 0; loadCurrent(); }
    else if (act === 'cls') { S.cls = parseInt(t.value, 10) || 9; S.page = 0; S.idx = 0; S.ct = null; S.cw = null; renderBar(); loadCurrent(); renderStats(); }
    else if (act === 'cw-page') { S.page = parseInt(t.value, 10) || 0; renderRows(); }
    else if (act === 'book-pick') { S.book = t.value; S.page = 0; S.idx = 0; S.ct = null; loadCurrent(); }
  });
  doc.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && doc.getElementById('sbppSolve')) { closeSolve(); return; }
    if (e.key === 'Escape' && doc.getElementById('sbppBook')) closeBook();
    // ← / → move between questions (not while typing or with a window open)
    if ((e.key === 'ArrowRight' || e.key === 'ArrowLeft') && S && !e.altKey && !e.ctrlKey && !e.metaKey && !doc.getElementById('sbppBook') && !doc.getElementById('sbppSolve') &&
        !(S.clock && S.clock.paused) && !/^(INPUT|SELECT|TEXTAREA)$/.test((e.target && e.target.tagName) || '') && !(e.target && e.target.isContentEditable) && deckTotal()) {
      var rtl = doc.querySelector('.sbpp') && getComputedStyle(doc.querySelector('.sbpp')).direction === 'rtl';
      goTo(S.idx + ((e.key === 'ArrowRight') !== rtl ? 1 : -1));
    }
  });
  // swipe left / right on the cards (phones)
  var sw = null;
  doc.addEventListener('touchstart', function (e) {
    var t = e.touches && e.touches[0];
    sw = t && e.target.closest && e.target.closest('#sbppBody .sbpp-row.on') && !e.target.closest('.katex-display') ? {x: t.clientX, y: t.clientY} : null;
  }, {passive: true});
  doc.addEventListener('touchend', function (e) {
    var t = e.changedTouches && e.changedTouches[0];
    if (!sw || !t || !S || (S.clock && S.clock.paused)) { sw = null; return; }
    var dx = t.clientX - sw.x, dy = t.clientY - sw.y;
    sw = null;
    if (Math.abs(dx) > 70 && Math.abs(dx) > 1.6 * Math.abs(dy)) goTo(S.idx + (dx < 0 ? 1 : -1));
  }, {passive: true});
  // the page is left when another page is drawn into the same place
  if (window.MutationObserver) {
    new MutationObserver(function () { if (S && !doc.querySelector('.sbpp')) { closeSolve(); S = null; closeBook(); } })
      .observe(doc.body, {childList: true, subtree: true});
  }

  // inside the "View in book" window: just the book, no site header or bars
  if (window.top !== window.self && /[?&]sbembed=1/.test(location.search)) {
    doc.documentElement.classList.add('sbpp-embed');
    // A chapter opens on "Select a Tab to View Content" (Irfan, 2026-11-20: "View in book" looked blank). Open its first tab (📖 Lessons),
    // then scroll to the question's topic when the page names it.
    var want = (location.search.match(/[?&]sbtopic=([^&]*)/) || [])[1];
    want = want ? decodeURIComponent(want.replace(/\+/g, ' ')).trim().toLowerCase() : '';
    var found = !want, tries = 0;
    var embedTimer = setInterval(function () {
      if (++tries > 120) { clearInterval(embedTimer); return; }
      var ph = doc.querySelector('.math-tab-placeholder');
      if (ph && /Select a Tab/i.test(ph.textContent)) {
        var tabs = doc.querySelectorAll('.math-nav-tabs [data-tab]');
        var first = doc.querySelector('.math-nav-tabs [data-tab="lesson"]') || tabs[0];
        if (first) first.click();
        return;
      }
      if (!found && doc.querySelector('#subjTabContent, #mathTabContent')) {
        var area = doc.querySelector('#subjTabContent') || doc.querySelector('#mathTabContent');
        var els = area.querySelectorAll('h1, h2, h3, h4, h5, button, summary, .topic-title, [class*="title"], [class*="sub-tab"]');
        for (var i = 0; i < els.length; i++) {
          var tx = (els[i].textContent || '').trim().toLowerCase();
          if (tx && tx.length < 200 && (tx.indexOf(want) >= 0 || (want.indexOf(tx) >= 0 && tx.length > 6))) {
            found = true;
            if (els[i].tagName === 'BUTTON' && !els[i].classList.contains('active')) els[i].click();
            try { els[i].scrollIntoView({block: 'start'}); } catch (e) { /* ignore */ }
            break;
          }
        }
      }
      if (found && !doc.querySelector('.math-tab-placeholder')) clearInterval(embedTimer);
    }, 250);
  }

  // the cards call openCompetitiveTestModal(id) (js/app.js); the old pop-up drill is replaced by this page
  window.openCompetitiveTestModal = open;
  window.SBPastPrep = {
    open: open,
    close: backToTests,
    record: record,
    loadIndex: loadIndex,
    loadPaper: loadPaper,
    loadClass: loadClass,
    cwTest: cwTest,
    cwClassFile: cwClassFile,
    richText: richText,
    stem: stem,
    openHowToSolve: function (it) { solveModal(it); }
  };
})();
