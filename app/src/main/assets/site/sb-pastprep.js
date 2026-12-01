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
    mdcat: ['MDCAT'], ecat: ['ECAT'], 'computer-operator': ['Computer-Operator'], 'lecturer-arabic': ['Lecturer-Arabic'], 'junior-clerk': ['Junior-Clerk'], 'pms-tehsildar': ['PMS-Tehsildar']
  };
  var MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

  window.__sbppCtx = function () { return S && S.tab !== 'past' && S.cls ? {cls: 'cls' + S.cls} : {}; };   // for the MCQ allowance (sb-mcq-limit.js): a bought class opens the class-wise / subject-wise tests of that class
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
    var s = clockSecs(), c = S.clock, lim = c.limit | 0;
    var show = c.ready ? lim : (lim ? Math.max(0, lim - s) : s);
    el.textContent = pad2(Math.floor(show / 3600)) + ':' + pad2(Math.floor(show / 60) % 60) + ':' + pad2(show % 60);
    var tl = doc.querySelector('.sbpp-tl'); if (tl) tl.textContent = lim ? 'Time left:' : 'Time:';
    var fc = doc.querySelector('.sbpp-fclock'); if (fc) fc.textContent = el.textContent;
    if (lim && !c.ready && !c.paused && !c.done && s >= lim) finishTest('time');
  }
  function startClock() { clearInterval(clockTimer); clockTimer = setInterval(tickClock, 1000); tickClock(); }
  function togglePause() {
    var c = S.clock, page = doc.querySelector('.sbpp');
    if (c.ready || c.done) return;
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
      if (focusOn) { var st = doc.querySelector('.sbpp-stage'); if (st) st.scrollTop = 0; return; }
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
      for (var i = 0; i < tot; i++) if (nAt(i) === n) { S.idx = i; S.page = Math.floor(i / PER_PAGE); showOn(); if (narrow()) setFocus(true); break; }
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
      (hasBook ? '<button type="button" class="sbpp-btn' + (bookLocked(hasBook) ? ' sbpp-locked' : '') + '" data-act="book" data-n="' + n + '"' + (bookLocked(hasBook) ? ' title="This chapter needs a plan"' : '') + '>' + IC.open + '<span>' + (bookLocked(hasBook) ? '🔒 ' : '') + 'View in Book</span></button>' : '') +
      (math ? hsBtn(n, 'c') : '') + '</div>';
  }
  // ↺ on an answered card (Irfan, 2026-11-24): clears the choice and its colours so the question can be answered again, and takes that
  // answer back out of the ✔ / ✖ / % counts (and out of Restudy when it was wrong). "Change Question" is different: it loads another question.
  function rstBtn(kind, n) {
    return '<button type="button" class="sbpp-rst" data-act="reset" data-kind="' + kind + '" data-n="' + n + '" title="Answer again" aria-label="Clear my answer and answer again">' +
      '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/></svg></button>';
  }
  function unlogAnswer(key, ok) {
    var r = record(), t = r.tests[S.test.id];
    var w = ok ? 'right' : 'wrong';
    if (r[w] > 0) r[w]--;
    if (t && t[w] > 0) t[w]--;
    r.restudy = r.restudy.filter(function (x) { return x.key !== key; });
    saveRecord(r);
    renderStats();
  }
  function resetAnswer(kind, n) {
    var key, a, redraw;
    if (kind === 'k') { var cp = ctPick(n); if (!cp || !cp.item) return; key = ctKey(n, cp.item.i); a = cp.item.a; redraw = function () { ctRedraw(n); }; }
    else if (kind === 'w') { var wp = cwPick(n); if (!wp || !wp.item) return; key = cwKey(n, wp.item); a = wp.item.a; redraw = function () { cwRedraw(n); }; }
    else {
      var q = qByN(n);
      if (!q) return;
      if (kind === 'c') { var pk = currentPick(q); if (!pk || !pk.item) return; key = 'c:' + pk.item.i; a = pk.item.a; }
      else { key = 'p:' + S.data.id + ':' + n; a = q.a; }
      redraw = function () { redrawRow(n); };
    }
    if (S.done[key] == null) return;
    var was = S.done[key];
    delete S.done[key];
    saveAnswers();
    unlogAnswer(key, was === a);
    redraw();
    syncNav();
  }

  // Practice in its own screen on phones and tablets (Irfan, 2026-11-24): the setup (paper, class, Download) stays on the page with a
  // "Start practice" button; the questions open full screen with a fixed top bar (close, Q x / y) and Previous / Next fixed at the bottom,
  // so only the question and its options scroll. Wide screens keep the cards inline.
  var focusOn = false;
  function narrow() { return !!(window.matchMedia && window.matchMedia('(max-width: 900px)').matches); }
  function setFocus(on) {
    var root = doc.querySelector('.sbpp');
    focusOn = !!on && !!root && narrow() && !!doc.querySelector('#sbppBody .sbpp-deck');
    if (root) root.classList.toggle('sbpp-fon', focusOn);
    doc.documentElement.classList.toggle('sbpp-lock', focusOn);
    var st = doc.querySelector('.sbpp-stage');
    if (focusOn && st) st.scrollTop = 0;
    syncFocus();
  }
  function syncFocus() {
    var root = doc.querySelector('.sbpp'), body = doc.getElementById('sbppBody');
    if (!root || !body || !S) return;
    var deck = body.querySelector('.sbpp-deck'), tot = deckTotal(), at = Math.min(S.idx || 0, Math.max(0, tot - 1)) + 1;
    var label = (S.mode === 'prac' ? 'Past paper practice' : S.tab === 'past' ? 'Real past paper' : S.tab === 'class' ? 'Class Wise · Class ' + S.cls : 'Subject Wise') + ' · ' + esc(S.test.title);
    var go = body.querySelector('.sbpp-fgo');
    if (deck && tot && !go) { deck.insertAdjacentHTML('beforebegin', '<button type="button" class="sbpp-fgo" data-act="focus"></button>'); go = body.querySelector('.sbpp-fgo'); }
    if (go) go.innerHTML = '<span class="sbpp-fgo-i" aria-hidden="true">▶</span><span><b>Start practice</b><small>' + label + '</small></span><span class="sbpp-fgo-n">Q ' + at + ' / ' + tot + '</span>';
    var fb = doc.getElementById('sbppFbar');
    if (!fb) {
      root.insertAdjacentHTML('beforeend', '<div class="sbpp-fbar" id="sbppFbar"><button type="button" class="sbpp-fx" data-act="unfocus" aria-label="Close practice">' + IC.back + '</button>' +
        '<span class="sbpp-ft"></span><span class="sbpp-fclock"></span><span class="sbpp-fn"></span></div>');
      fb = doc.getElementById('sbppFbar');
    }
    fb.querySelector('.sbpp-ft').innerHTML = label;
    fb.querySelector('.sbpp-fn').textContent = tot ? 'Q ' + at + ' / ' + tot : '';
    if (focusOn && (!deck || !tot)) setFocus(false);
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
    syncFocus();
    fitDeck();
  }
  // 2026-11-28 (mock-up): on wide screens the question pair takes exactly what is left of the first screen, so the header, tabs, selector row, both
  // Download buttons, both cards, the pager and Previous / Next all show without scrolling (--sbpp-rowh, used by sb-pastprep.css). Long questions scroll inside their card.
  var fitRaf = 0, fitBound = false;
  function fitDeck() {
    var deck = doc.querySelector('#sbppBody .sbpp-deck'), root = doc.querySelector('.sbpp');
    if (!deck || !root) return;
    if (narrow()) { deck.style.removeProperty('--sbpp-rowh'); return; }
    var d = deck.getBoundingClientRect(), top = d.top + (window.pageYOffset || 0), tail = root.getBoundingClientRect().bottom - d.bottom;
    var mn = root.closest && root.closest('main');
    if (mn) tail += parseFloat(getComputedStyle(mn).paddingBottom) || 0;   // the site footer may sit below the first screen
    var h = Math.round(Math.max(150, Math.min(720, window.innerHeight - top - tail - 4)));   // short screens (a big zoom, a small laptop): the card gets what is left, the test never scrolls the page (2026-11-30)
    if (deck.getAttribute('data-h') !== String(h)) { deck.setAttribute('data-h', h); deck.style.setProperty('--sbpp-rowh', h + 'px'); }
  }
  function fitSoon() { if (fitRaf) return; fitRaf = requestAnimationFrame(function () { fitRaf = 0; fitDeck(); }); }
  function watchFit() {
    if (!fitBound) { fitBound = true; window.addEventListener('resize', fitSoon); }
    if (!window.ResizeObserver) return;
    ['.sbpp-head', '.sbpp-bar', '.sbpp-wsbar', '.sbpp-pager', '.sbpp-dlrow'].forEach(function (q) { var el = doc.querySelector(q); if (el) new ResizeObserver(fitSoon).observe(el); });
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

  // 2026-11-30: Tests Preps is three screens: the list -> this test's hub (open() below: options, study plan, progress) -> setup (test time) -> the test.
  // startTest() draws the test screen; o = {tab, minutes, ready (wait for the Start button), cls, paperIdx}. Without ready the clock runs at once (study plan flows).
  function startTest(testId, o) {
    o = o || {};
    var root = mount();
    if (!root) return;
    if (prepBlocked()) return;   // no free question left and no Test Module: say so now
    var t = testById(testId);
    var prevCls = S && S.cls;
    var lim = Math.max(0, Math.floor(+o.minutes || 0)) * 60;
    var mode = (!o.tab || o.tab === 'past') ? 'real' : o.tab;   // range = one subject class to class: the Subject Wise engine with a fixed subject   // real = the real past paper, prac = its practice MCQs: two separate tests (2026-11-30)
    S = {test: t, view: 'test', mode: mode, side: mode === 'prac' ? 'prac' : (mode === 'real' ? 'real' : ''), tab: (mode === 'real' || mode === 'prac') ? 'past' : (mode === 'range' ? 'subject' : mode), papers: [], paper: null, data: null, cls: o.cls || prevCls || defaultClass(), book: o.book || null, rng: o.rng || null, cwLabel: o.label || '', page: 0, idx: 0, pick: {}, done: {}, poolN: 0,
      clock: o.ready ? {start: 0, acc: 0, paused: true, ready: true, limit: lim} : {start: Date.now(), acc: 0, paused: false, limit: lim}};
    S.done = loadAnswers();
    var rec0 = record(), tt0 = rec0.tests[t.id] || {right: 0, wrong: 0};
    S.base = {right: tt0.right, wrong: tt0.wrong};   // the result window counts what is answered from here (begin() sets it again at Start)
    closeSum();
    wsOn();
    try { window.scrollTo(0, 0); } catch (e) { /* ignore */ }
    // 2026-11-20 restyle to Irfan's mockup: title band, big tabs, selector row with a timer, one question pair at a time that slides, and a banner
    root.innerHTML =
      '<div class="sbpp sbpp-tv" style="--pp:' + esc(t.color || '#2563eb') + '">' +
        // 2026-11-22 "simple and smart": no title block; back arrow + the plan's subject circles (sb-studyplan.js fills #sbppRings),
        // one line of actions and counts, the tabs; all of it slides up when the page scrolls down and back on the way up (hideHead)
        '<div class="sbpp-headbox" id="sbppHeadBox"><div class="sbpp-head" id="sbppHead">' +
          '<div class="sbpp-top">' +
            '<button type="button" class="sbpp-back" data-act="back" aria-label="Back to all tests">←<span> All tests</span></button>' +
            '<div class="sbpp-rings" id="sbppRings">' + nameHtml(t) + '</div>' +
            '<div class="sbpp-stats" id="sbppStats"></div>' +
            '<button type="button" class="sbpp-more" aria-label="More circles">›</button>' +   // phones: scrolls the circles line (sb-pastprep.css)
          '</div>' +
          '<div class="sbpp-tabs" role="tablist">' +
            '<button type="button" role="tab" data-tab="class" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">🎓</span> Class Wise</button>' +
            '<button type="button" role="tab" data-tab="past" aria-selected="true"><span class="sbpp-ti" aria-hidden="true">📄</span> Past Paper</button>' +
            '<button type="button" role="tab" data-tab="subject" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">📚</span> Subject Wise</button>' +
            '<button type="button" role="tab" data-tab="words" aria-selected="false"><span class="sbpp-ti" aria-hidden="true">🔤</span> Word Bank</button>' +
            '<button type="button" class="sbpp-fs-btn" data-act="fullscreen" title="Full screen" aria-label="Toggle full screen"><span class="sbpp-ti" aria-hidden="true">⛶</span><span class="sbpp-fs-lbl"> Full Screen</span></button>' +
          '</div>' +
        '</div></div>' +
        '<div class="sbpp-bar sbpp-tbar"><button type="button" class="sbpp-tvback" data-act="hub" aria-label="Back to the ' + esc(t.title) + ' dashboard">←<span> Back</span></button>' +
          '<div class="sbpp-tvt"><b>' + esc(t.title) + ' ' + esc(t.fullName || '') + '</b><span>' + (TAB_NAME[S.mode] || '') + (S.cwLabel ? ' · ' + esc(S.cwLabel) : '') + (lim ? ' · ' + (lim / 60) + ' min' : '') + '</span></div><div class="sbpp-barl" id="sbppBar"></div>' +
          '<div class="sbpp-clock"><span class="sbpp-time" title="Time on this page"><span class="sbpp-tclock" aria-hidden="true"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2M9 2.5h6M12 2.5V5"/></svg></span> <span class="sbpp-tl">Time:</span> <b id="sbppTime">00:00:00</b></span>' +
          '<button type="button" class="sbpp-pause" data-act="pause" aria-label="Pause" aria-pressed="false"' + (o.ready ? ' disabled' : '') + '>' + IC.pause + '</button>' +
          '<button type="button" class="sbpp-finish" data-act="finish"' + (o.ready ? ' disabled' : '') + '>Finish</button></div>' +
          '<button type="button" class="sbpp-wsth" data-act="theme" title="Light / dark" aria-label="Switch light or dark theme">◐</button></div>' +
        '<div class="sbpp-stage"><div class="sbpp-body" id="sbppBody"><div class="sbpp-wait">Loading past papers…</div></div>' +
          '<div class="sbpp-paused"' + (o.ready ? '' : ' hidden') + '>' +
            '<div class="sbpp-ready"' + (o.ready ? '' : ' hidden') + '><h2>Ready?</h2><p>' + esc((TAB_NAME[S.mode] || '') + (S.cwLabel ? ' · ' + S.cwLabel : '')) + (lim ? ' · ' + (lim / 60) + ' minutes' : ' · no time limit') + '</p>' +
              '<button type="button" class="sbpp-btn sbpp-go sbpp-startbtn" data-act="begin">' + IC.play + ' Start</button><small>The timer starts when you press Start.</small></div>' +
            '<button type="button" class="sbpp-btn sbpp-go sbpp-resume" data-act="pause"' + (o.ready ? ' hidden' : '') + '>' + IC.play + ' Resume</button><small class="sbpp-pausedt"' + (o.ready ? ' hidden' : '') + '>Paused</small></div></div>' +
        '<div class="sbpp-banner" aria-hidden="true">' +
          '<span class="sbpp-bn"><span class="sbpp-bni">📊</span><b>Track Your Progress</b><i>Know Your Strengths</i></span><span class="sbpp-dot">·</span>' +
          '<span class="sbpp-bn"><span class="sbpp-bni">🏆</span><b>Improve Your Score</b><i>With Smart Practice</i></span><span class="sbpp-dot">·</span>' +
          '<span class="sbpp-bn sbpp-bnx"><span class="sbpp-bni">🎯</span><b>Practice Today…</b><i>Excel Tomorrow!</i></span>' +
        '</div>' +
      '</div>';
    loadPed();
    if (o.ready) { var pg0 = doc.querySelector('.sbpp'); if (pg0) pg0.classList.add('sbpp-is-paused'); }
    startClock();
    watchFocus();
    hideHead();
    watchFit();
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
      S.paper = papers[o.paperIdx || 0] || papers[0] || null;
      renderBar();
      loadCurrent();
      renderStats();
    });
  }

  var TAB_NAME = {real: 'Real past paper test', prac: 'Past paper practice', past: 'Past Paper test', 'class': 'Class Wise test', subject: 'Subject Wise test', range: 'Subject, class to class', words: 'Word Bank'};
  var TAB_ICON = {real: '📄', prac: '🧠', past: '📄', 'class': '🎓', subject: '📚', range: '🧩', words: '🔤'};
  var TAB_DEF_MIN = {real: 90, prac: 30, past: 90, 'class': 30, subject: 30, range: 30, words: 0};

  // ---------- the test workspace (Irfan, 2026-11-30): the hub, the setup and the test are their own screens, outside the site's layout ----------
  // html.sbpp-ws hides the site's top bar, bottom tabs, footer and floating buttons (sb-pastprep.css); this slim bar is the only header there.
  var wsWatch = null;
  function wsOn() {
    doc.documentElement.classList.add('sbpp-ws');
    if (wsWatch) return;
    wsWatch = setInterval(function () { if (!doc.querySelector('.sbpp')) wsOff(); }, 600);   // the student left by another route (menu, link): give the site layout back
  }
  function wsOff() { doc.documentElement.classList.remove('sbpp-ws'); if (wsWatch) { clearInterval(wsWatch); wsWatch = null; } }
  function wsBar(backAct, t, sub, slim) {
    // the dashboard has no Back button and no title (Irfan, 2026-11-30): the browser's Back and the test dropdown in the sidebar do that job; only the theme switch stays
    if (slim) return '<div class="sbpp-wsbar sbpp-wsbar-min"><button type="button" class="sbpp-wsth" data-act="theme" title="Light / dark" aria-label="Switch light or dark theme">◐</button></div>';
    return '<div class="sbpp-wsbar"><button type="button" class="sbpp-tvback" data-act="' + backAct + '" aria-label="' + (backAct === 'back' ? 'Back to all tests' : 'Back') + '">←<span> ' + (backAct === 'back' ? 'All tests' : 'Back') + '</span></button>' +
      '<div class="sbpp-tvt"><b>' + esc(t.title) + ' ' + esc(t.fullName || '') + '</b><span>' + sub + '</span></div>' +
      '<button type="button" class="sbpp-wsth" data-act="theme" title="Light / dark" aria-label="Switch light or dark theme">◐</button></div>';
  }

  // ---------- the hub of one test (Irfan, 2026-11-30): the ways to practise, the study plan and the progress, before any test starts ----------
  function open(testId, o) {
    var direct = (o && o.direct) || window.SBPP_DIRECT;   // the study plan flows (reminders, Resume) go straight to the test
    window.SBPP_DIRECT = false;
    if (direct) return startTest(testId, {tab: (o && o.tab) || 'past'});
    var sec = window.SBPP_SEC; window.SBPP_SEC = null;
    hubOpen(testId, sec || 'dash');
  }
  function leaveTest() {
    setFocus(false); closeSolve(); closeBook(); closeSum();
    var h = doc.querySelectorAll('header');
    for (var i = 0; i < h.length; i++) h[i].style.transform = '';
    try { if (doc.fullscreenElement && doc.exitFullscreen) doc.exitFullscreen(); } catch (e) { /* ignore */ }
  }
  var lastSec = 'dash';
  // a refresh brings the student back to the workspace he was in (test + section), not to the list of tests (Irfan, 2026-11-30)
  var WS_KEY = 'sbPastPrep:ws:v1';
  function wsSave(id, sec) { try { if (id) localStorage.setItem(WS_KEY, JSON.stringify({test: id, sec: sec})); else localStorage.removeItem(WS_KEY); } catch (e) { /* storage off */ } }
  (function wsRestore() {
    var saved = null, tries = 0;
    try { saved = JSON.parse(localStorage.getItem(WS_KEY) || 'null'); } catch (e) { saved = null; }
    if (!saved || !saved.test || !/\/tests\/?$/.test(location.pathname)) return;
    var iv = setInterval(function () {
      if (doc.querySelector('.sbpp') || ++tries > 60) { clearInterval(iv); return; }
      if (doc.querySelector('[onclick*="openCompetitiveTestModal"]') && typeof window.openCompetitiveTestModal === 'function') {
        clearInterval(iv);
        window.SBPP_SEC = SEC_TESTS[saved.sec] ? 'dash' : (saved.sec || 'dash');
        window.openCompetitiveTestModal(saved.test);
      }
    }, 250);
  })();
  var SEC_TESTS = {real: 1, prac: 1, 'class': 1, subject: 1, range: 1, words: 1};
  var SEC_LIST = [['dash', '🏠', 'Home'], ['real', '📄', 'Real past paper test'], ['prac', '🧠', 'Past paper practice'], ['class', '🎓', 'Class Wise test'], ['subject', '📚', 'Subject Wise test'], ['range', '🧩', 'Subject, class to class'],
    ['words', '🔤', 'Word Bank'], ['dl', '⬇️', 'Downloads'], ['plan', '📅', 'Study plan'], ['stats', '📈', 'Progress & stats'], ['rs', '🔁', 'Restudy & saved']];
  var SEC_INFO = {
    real: 'The real past paper, question by question, in its own order (or with this test\'s own subject first). Pick the paper and the time, then Start.',
    prac: 'Learn from a past paper: every question of it comes with similar new practice MCQs, Change Question for more, and View in Book. Use it to understand the topics; use the Real past paper test to check yourself.',
    'class': 'Pick a class: the paper is made from all the subjects of that class together, with Change question for each question.',
    subject: 'Pick a class and a subject: a 100-MCQ paper of that subject, and Change question gives more variants of each question.',
    range: 'Pick one subject and a range of classes (from, to): one 100-MCQ paper for every class in the range, each question with its variants.',
    words: 'Vocabulary words, one by one.'
  };
  function allTests() {
    var list = [];
    try { list = COMPETITIVE_TESTS_DATA; } catch (e) { list = window.COMPETITIVE_TESTS_DATA || []; }
    return list || [];
  }
  function hubOpen(testId, sec) {
    var root = mount();
    if (!root) return;
    leaveTest();
    dlCfg();   // the free download limit (admin setting) is fetched before the first download
    var t = testById(testId), prevCls = S && S.cls;
    S = {test: t, view: 'hub', tab: 'past', papers: [], paper: null, data: null, cls: prevCls || defaultClass(), page: 0, idx: 0, pick: {}, done: {}, poolN: 0,
      clock: {start: 0, acc: 0, paused: true}};
    S.done = loadAnswers();
    wsOn();
    shellDraw(sec || lastSec || 'dash');
    loadIndex().then(function (idx) {
      if (!S || S.test !== t || S.view === 'test') return;
      var papers = [];
      (FOLDERS[t.id] || []).forEach(function (f) { (idx.folders && idx.folders[f] || []).forEach(function (p) { papers.push(p); }); });
      papers.sort(function (a, b) { return ((a.board === 'Model') - (b.board === 'Model')) || String(b.date || b.year).localeCompare(String(a.date || a.year)); });
      S.papers = papers;
      S.poolN = (FOLDERS[t.id] || []).reduce(function (n, f) { return n + ((idx.pool && idx.pool[f]) || 0); }, 0);
      S.paper = papers[0] || null;
      if (S.view === 'setup' && (S.opt === 'real' || S.opt === 'prac')) setupOpen(S.opt, true); else if (S.sec === 'dash') shellDraw('dash'); else renderStats();
      if (S.paper) loadPaper(S.paper).then(function (d) { if (S && S.test === t && S.view !== 'test') { S.data = d; if (S.sec === 'dash') shellDraw('dash'); else renderStats(); } }).catch(function () { /* the counts stay as they are */ });
    });
  }

  // the workspace: a sidebar (the test, switchable, and its sections) and the section on the right
  function sideHtml(t, sec) {
    var items = SEC_LIST.map(function (x, i) {
      return (i === 1 ? '<div class="sbpp-sidegrp">Past papers</div>' : i === 3 ? '<div class="sbpp-sidegrp">Class &amp; subject tests</div>' : i === 6 ? '<div class="sbpp-sidegrp">My study</div>' : '') +
        '<button type="button" class="sbpp-sideb' + (x[0] === sec ? ' on' : '') + '" data-act="sec" data-sec="' + x[0] + '"' + (x[0] === sec ? ' aria-current="page"' : '') + '><span aria-hidden="true">' + x[1] + '</span><b>' + x[2] + '</b></button>';
    }).join('');
    var list = allTests().map(function (x) {
      return '<button type="button" class="sbpp-tswi' + (x.id === t.id ? ' on' : '') + '" data-act="tsw-pick" data-id="' + esc(x.id) + '"><i style="background:' + esc(x.color || '#2563eb') + '"></i><b>' + esc(x.title) + '</b><span>' + esc(x.fullName || '') + '</span>' +
        (x.scale ? '<em>' + esc(x.scale) + '</em>' : '') + '</button>';
    }).join('');
    return '<aside class="sbpp-side"><div class="sbpp-sidetop"><div class="sbpp-tsw"><button type="button" class="sbpp-tswb" data-act="tsw" aria-haspopup="listbox" aria-expanded="false" title="Switch to another test"><i style="background:' + esc(t.color || '#2563eb') + '"></i>' +
      '<span><b>' + esc(t.title) + '</b><small>' + esc(t.fullName || '') + '</small></span><em aria-hidden="true">▾</em></button><div class="sbpp-tswl" hidden role="listbox">' + list + '</div></div><button type="button" class="sbpp-wsth" data-act="theme" title="Light / dark" aria-label="Switch light or dark theme">◐</button></div>' +
      '<nav class="sbpp-sidenav" aria-label="' + esc(t.title) + ' sections">' + items + '<button type="button" class="sbpp-sideb sbpp-sidelist" data-act="list"><span aria-hidden="true">←</span><b>All tests</b></button></nav></aside>';
  }
  function shellDraw(sec) {
    var root = mount();
    if (!root || !S) return;
    var t = S.test;
    lastSec = sec; S.sec = sec;
    wsSave(t.id, sec);
    S.view = SEC_TESTS[sec] ? 'setup' : 'hub';
    if (SEC_TESTS[sec]) S.opt = sec;
    var name = (SEC_LIST.filter(function (x) { return x[0] === sec; })[0] || [0, 0, ''])[2];
    var main = SEC_TESTS[sec] ? setupHtml(sec) : sec === 'dl' ? dlSecHtml() : sec === 'plan' ? planHtml() : sec === 'stats' ? statsHtml() : sec === 'rs' ? rsHtml() : dashHtml();
    root.innerHTML = '<div class="sbpp sbpp-hubv sbpp-shell" style="--pp:' + esc(t.color || '#2563eb') + '">' +
      '<div class="sbpp-shellg">' + sideHtml(t, sec) + '<main class="sbpp-shellm">' + (sec === 'dl' ? '' : accessStrip()) + main + '</main></div></div>';
    if (sec === 'dash') renderStats();
    if (SEC_TESTS[sec]) setNote();
    if (sec === 'subject' || sec === 'range') fillSetBooks();
    if (sec === 'dl') dlInit();
    try { window.scrollTo(0, 0); } catch (e) { /* ignore */ }
  }
  function switchTest(id) {
    var sec = lastSec;
    if (S && S.test && S.test.id === id) { shellDraw('dash'); return; }
    if (typeof window.openCompetitiveTestModal === 'function') { window.SBPP_SEC = sec; window.openCompetitiveTestModal(id); }   // the study plan learns the test from this call
    else hubOpen(id, sec);
  }

  // ---------- the numbers: only what the app really recorded ----------
  var SES_KEY = 'sbPastPrep:sessions:v1';
  function sessions() { try { var a = JSON.parse(localStorage.getItem(SES_KEY) || '[]'); return Array.isArray(a) ? a : []; } catch (e) { return []; } }
  function addSession(x) {
    var a = sessions(); a.unshift(x); if (a.length > 60) a.length = 60;
    try { localStorage.setItem(SES_KEY, JSON.stringify(a)); } catch (e) { /* storage full */ }
  }
  function logStats() { try { return window.SBStudyLog && window.SBStudyLog.stats ? window.SBStudyLog.stats() : null; } catch (e) { return null; } }
  function tile(big, label, sub, cls) { return '<div class="sbpp-tile' + (cls ? ' ' + cls : '') + '"><b>' + big + '</b><span>' + label + '</span>' + (sub ? '<small>' + sub + '</small>' : '') + '</div>'; }
  function weekChart(ls) {
    if (!ls || !ls.weeklyActivity) return '';
    var w = ls.weeklyActivity, mx = Math.max(1, Math.max.apply(null, w.map(function (d) { return d.questions; })));
    return '<div class="sbpp-chart" role="img" aria-label="Questions answered in the last 7 days">' + w.map(function (d) {
      return '<div title="' + esc(d.date) + ': ' + d.questions + ' questions"><em>' + (d.questions || '') + '</em><i style="height:' + Math.round(d.questions * 100 / mx) + '%"></i><span>' + esc(d.day) + '</span></div>';
    }).join('') + '</div>';
  }
  function sessionRows(n) {
    var a = sessions().filter(function (x) { return x.test === S.test.id; }).slice(0, n);
    if (!a.length) return '<p class="sbpp-none">No finished test yet. Finish a test (press Finish, or let the time run out) and its score appears here.</p>';
    return '<ul class="sbpp-ses">' + a.map(function (x) {
      var tot = x.right + x.wrong;
      return '<li><b>' + esc(TAB_NAME[x.mode] || x.mode) + '</b><span>' + new Date(x.ts).toLocaleDateString(undefined, {day: 'numeric', month: 'short'}) + ' · ' + fmtT(x.secs || 0) + '</span><em class="' + (tot && x.right * 2 >= tot ? 'ok' : 'no') + '">' + x.right + ' / ' + tot + (tot ? ' · ' + Math.round(x.right * 100 / tot) + '%' : '') + '</em></li>';
    }).join('') + '</ul>';
  }
  function weakAreas() {
    var by = {};
    record().restudy.filter(function (x) { return x.test === S.test.id; }).forEach(function (x) {
      var k = String(x.t || '').split('·')[0].trim() || (x.src === 'past' ? 'Past paper questions' : 'Other');
      by[k] = (by[k] || 0) + 1;
    });
    return Object.keys(by).map(function (k) { return [k, by[k]]; }).sort(function (a, b) { return b[1] - a[1]; }).slice(0, 4);
  }
  function weakHtml() {
    var w = weakAreas(), saved = bmList().filter(function (x) { return x.test === S.test.id; }).length, tot = w.reduce(function (n, x) { return n + x[1]; }, 0);
    return '<div class="sbpp-weak2">' + (w.length ? w.map(function (x) { return '<div><span>' + esc(x[0]) + '</span><i style="width:' + Math.round(x[1] * 100 / w[0][1]) + '%"></i><b>' + x[1] + '</b></div>'; }).join('') : '<p class="sbpp-none">Nothing to restudy. Wrong answers appear here, grouped by subject.</p>') + '</div>' +
      '<div class="sbpp-rsb"><button type="button" class="sbpp-btn" data-act="restudy"' + (tot ? '' : ' disabled') + '>🔁 Restudy (' + tot + ')</button><button type="button" class="sbpp-btn" data-act="saved"' + (saved ? '' : ' disabled') + '>🔖 Saved (' + saved + ')</button></div>';
  }
  function bar2(a, b, cls) { return '<div class="sbpp-bar2' + (cls ? ' ' + cls : '') + '" role="progressbar" aria-valuenow="' + a + '" aria-valuemax="' + b + '"><i style="width:' + (b ? Math.min(100, Math.round(a * 100 / b)) : 0) + '%"></i></div>'; }
  function dashHtml() {
    var t = S.test, api = window.SBStudyPlan, p = api && api.plan ? api.plan(t.id) : null, ls = logStats(), wk = 0;
    if (ls) ls.weeklyActivity.forEach(function (d) { wk += d.questions; });
    var r = record(), tr = r.tests[t.id] || {right: 0, wrong: 0}, n = tr.right + tr.wrong;
    var pd = 0, tried = 0;
    Object.keys(S.done).forEach(function (k) { if (k.indexOf('c:') === 0) tried++; else if (S.data && k.indexOf('p:' + S.data.id + ':') === 0) pd++; });
    var pt = S.data ? S.data.qs.length : 0;
    // today's plan card
    var plan;
    if (p && api.calc) {
      var c = api.calc(p);
      plan = '<b class="sbpp-big">' + (c.todayN || 0) + '<small> / ' + (c.todayTarget || 0) + '</small></b>' + bar2(c.todayN || 0, c.todayTarget || 0, 'plan') +
        '<span class="sbpp-sub">' + (c.pending ? c.pending + ' pending from earlier days' : 'questions today') + '</span>' +
        '<div class="sbpp-kb"><button type="button" class="sbpp-btn sbpp-go" data-plan="start-study">▶ Start Study</button><button type="button" class="sbpp-btn" data-plan="create">Edit plan</button></div>';
    } else {
      plan = '<b class="sbpp-big">—</b><span class="sbpp-sub">No study plan yet. Choose your days and daily hours, and SpaceBook sets your daily target.</span>' +
        '<div class="sbpp-kb"><button type="button" class="sbpp-btn sbpp-go" data-plan="create">🗓️ Create plan</button></div>';
    }
    var mix = '';
    if (t.id === 'pst' && window.SB_PST_MIX) {
      var cl = ['#f472b6', '#38bdf8', '#34d399', '#fbbf24'];
      mix = '<div class="sbpp-mixbar" title="The PST paper mix">' + window.SB_PST_MIX.map(function (m, k) { return '<i style="flex:' + m.w + ';background:' + cl[k % 4] + '" title="' + esc(m.name) + ' ' + m.w + '%"></i>'; }).join('') + '</div>' +
        '<span class="sbpp-sub">' + window.SB_PST_MIX.map(function (m) { return esc(m.short) + ' ' + m.w + '%'; }).join(' · ') + '</span>';
    }
    var acc = n ? Math.round(tr.right * 100 / n) : 0;
    function go(sec, ic, ttl, txt) { return '<button type="button" class="sbpp-go2" data-act="sec" data-sec="' + sec + '"><span class="sbpp-go2i" aria-hidden="true">' + ic + '</span><span class="sbpp-go2t"><b>' + ttl + '</b><small>' + txt + '</small></span><span class="sbpp-go2a" aria-hidden="true">›</span></button>'; }
    var hello = p && p.last ? '<button type="button" class="sbpp-btn sbpp-go" data-act="resume">▶ Continue where you stopped</button>' : '';
    // 1. today: the plan and the numbers that matter
    var today = '<div class="sbpp-hm1"><section class="sbpp-kpi sbpp-kpi-plan"><h3>📅 Today\'s plan</h3>' + plan + '</section>' +
      '<section class="sbpp-kpi"><h3>📊 Your numbers</h3><div class="sbpp-nums">' +
        '<div><b>' + (ls ? ls.streak : 0) + '</b><span>🔥 day streak</span></div><div><b>' + (ls ? ls.todayQuestions : 0) + '</b><span>answered today</span></div>' +
        '<div><b>' + wk + '</b><span>this week</span></div><div><b>' + (n ? acc + '%' : '—') + '</b><span>' + (n ? 'accuracy' : 'no answers yet') + '</span></div></div>' +
        '<div class="sbpp-kb"><button type="button" class="sbpp-btn" data-act="sec" data-sec="stats">Progress &amp; stats ›</button></div></section></div>';
    // 2. start a test: grouped like the menu
    var tests = '<section class="sbpp-panel"><h3>🚀 Start a test</h3><div class="sbpp-grp"><div class="sbpp-grph">Past papers</div><div class="sbpp-gogrid">' +
      go('real', '📄', 'Real past paper test', 'The paper as it was, to check yourself') + go('prac', '🧠', 'Past paper practice', 'Similar MCQs for every question, to learn') + '</div></div>' +
      '<div class="sbpp-grp"><div class="sbpp-grph">Class &amp; subject tests</div><div class="sbpp-gogrid">' +
      go('class', '🎓', 'Class Wise', 'All subjects of one class mixed') + go('subject', '📚', 'Subject Wise', 'One subject of a class') + go('range', '🧩', 'Subject, class to class', 'One subject across classes') + '</div></div></section>';
    // 3. look back: recent tests and weak areas
    var back = '<div class="sbpp-two"><section class="sbpp-panel"><h3>🏁 Recent tests</h3>' + sessionRows(4) + '</section><section class="sbpp-panel"><h3>🎯 Weak areas</h3>' + weakHtml() + '</section></div>';
    return '<div class="sbpp-dhr"><div class="sbpp-dh"><h2>' + esc(t.title) + '</h2><p>' + esc(t.fullName || t.title) + '</p></div>' + (hello ? '<div class="sbpp-quick">' + hello + '</div>' : '') + '</div>' + today + tests + back;
  }
  function planHtml() {
    var t = S.test, api = window.SBStudyPlan, p = api && api.plan ? api.plan(t.id) : null, body;
    if (p && api.calc) {
      var c = api.calc(p);
      body = '<div class="sbpp-tiles">' + tile((c.todayN || 0) + ' / ' + (c.todayTarget || 0), 'today', 'questions') + tile(c.pending || 0, 'pending', 'behind today\'s target') + tile(c.done || 0, 'done', 'of ' + (c.total || 0)) +
        (c.finish ? tile(esc(String(c.finish)), 'expected finish', '') : '') + '</div>' +
        '<div class="sbpp-quick"><button type="button" class="sbpp-btn sbpp-go" data-plan="start-study">▶ Start Study</button><button type="button" class="sbpp-btn" data-plan="stats">📊 Plan details</button><button type="button" class="sbpp-btn" data-plan="create">🗓️ Edit plan</button></div>';
    } else {
      body = '<p class="sbpp-none">You have no study plan for ' + esc(t.title) + ' yet.</p><div class="sbpp-quick"><button type="button" class="sbpp-btn sbpp-go" data-plan="create">🗓️ Create plan</button></div>';
    }
    return '<div class="sbpp-dh"><h2>Study plan</h2><p>Choose your days, daily hours and how many questions to cover. SpaceBook sets your daily target, counts every answer you give and reminds you. Start Study runs today\'s target.</p></div><section class="sbpp-panel">' + body + '</section>';
  }
  function statsHtml() {
    var t = S.test, r = record(), tr = r.tests[t.id] || {right: 0, wrong: 0}, n = tr.right + tr.wrong, ls = logStats();
    return '<div class="sbpp-dh"><h2>Progress & stats</h2><p>Your numbers for ' + esc(t.title) + ', worked out from your own answers.</p></div>' +
      '<section class="sbpp-panel"><div class="sbpp-tiles">' + tile(n, 'answered', esc(t.title) + ' tests') + tile(tr.right, 'right', '') + tile(tr.wrong, 'wrong', '') + tile(n ? Math.round(tr.right * 100 / n) + '%' : '0%', 'accuracy', '') +
        (ls ? tile(ls.streak, 'day streak', 'all practice') + tile(ls.todayMinutes + ' min', 'studied today', 'all practice') : '') + '</div>' + (ls ? '<h4>Questions answered, last 7 days (all practice)</h4>' + weekChart(ls) : '') + '</section>' +
      '<section class="sbpp-panel"><h3>🏁 Finished tests</h3>' + sessionRows(15) + '</section>';
  }
  function rsHtml() {
    return '<div class="sbpp-dh"><h2>Restudy & saved</h2><p>The questions you got wrong, and the ones you bookmarked.</p></div><section class="sbpp-panel">' + weakHtml() + '</section>';
  }
  function goBack() {
    if (!S) return backToTests();
    if (S.view === 'hub' || S.view === 'setup') backToTests();
    else hubOpen(S.test.id);
  }

  // ---------- setup: how long the test is ----------
  function setupHtml(opt) {
    var presets = [15, 30, 60, 90, 120], chips = '<button type="button" class="sbpp-mc' + (S.min === 0 ? ' on' : '') + '" data-act="setup-min" data-min="0">No limit</button>';
    presets.forEach(function (m) { chips += '<button type="button" class="sbpp-mc' + (S.min === m ? ' on' : '') + '" data-act="setup-min" data-min="' + m + '">' + m + ' min</button>'; });
    var pick = '';
    if ((opt === 'real' || opt === 'prac') && S.papers.length) {
      pick = '<label class="sbpp-sf"><span>Past paper</span><select id="sbppSetPaper">' + S.papers.map(function (p, i) { return '<option value="' + i + '"' + (i === (S.setPaper || 0) ? ' selected' : '') + '>' + esc(p.board + ' · ' + fmtDate(p) + ' · ' + p.n + ' MCQs') + '</option>'; }).join('') + '</select></label>';
    } else if (opt === 'class') {
      // Class Wise: only the class; the paper mixes all of its subjects (no subject list here)
      pick = '<label class="sbpp-sf"><span>Questions from</span><select id="sbppSetCls">' + classOpts(S.cls) + '</select></label>';
    } else if (opt === 'subject') {
      // Subject Wise: a class and one of its subjects (no "all subjects" entry)
      pick = '<label class="sbpp-sf"><span>Class</span><select id="sbppSetCls">' + classOpts(S.cls) + '</select></label>' +
        '<label class="sbpp-sf"><span>Subject</span><select id="sbppSetBook"><option value="">Loading the subjects…</option></select><small class="sbpp-sfh" id="sbppSetBookHint"></small></label>';
    } else if (opt === 'range') {
      // one subject, from a class to a class: a 100-MCQ paper for every class of the range
      pick = '<label class="sbpp-sf"><span>Subject</span><select id="sbppSetSubj"><option value="">Loading the subjects…</option></select></label>' +
        '<div class="sbpp-sf sbpp-sfrow"><label><span>From class</span><select id="sbppSetFrom">' + classOpts(S.rFrom || 1) + '</select></label>' +
        '<label><span>To class</span><select id="sbppSetTo">' + classOpts(S.rTo || 12) + '</select></label></div><small class="sbpp-sfh" id="sbppSetRangeHint"></small>';
    }
    return '<div class="sbpp-dh"><h2>' + esc(TAB_NAME[opt]) + '</h2><p>' + (SEC_INFO[opt] || '') + '</p></div><div class="sbpp-setcard">' + pick +
      '<div class="sbpp-sf"><span>How long is the test?</span><div class="sbpp-mcs">' + chips + '</div>' +
        '<label class="sbpp-cust"><span>or your own time</span><input type="number" id="sbppCustMin" min="1" max="300" inputmode="numeric" placeholder="minutes"></label></div>' +
      '<p class="sbpp-setnote" id="sbppSetNote"></p>' +
      '<button type="button" class="sbpp-btn sbpp-go sbpp-contbtn" data-act="setup-go">Continue ' + IC.arrow + '</button></div>';
  }
  function classOpts(sel) { var o = ''; for (var c = 1; c <= 12; c++) o += '<option value="' + c + '"' + (c === sel ? ' selected' : '') + '>Class ' + c + '</option>'; return o; }
  // the books of a class (the Subject Wise index: content/classtests/index.json) and the subject each one is: "cls8-eng" -> "eng"
  // the same subject is sometimes filed under another short name in a higher class (Computer Science, Pakistan Studies, Islamic History): one entry in the lists
  var SUBJ_ALIAS = {cs: 'comp', pak: 'pakstudy', islhist: 'ishist'};
  function subjKey(b) { var k = String(b.s).replace(/^cls\d+-/, ''); return SUBJ_ALIAS[k] || k; }
  function ctBooksFor(cls) {
    var all = (S && S.ctIdx && S.ctIdx.classes && S.ctIdx.classes[String(cls)]) || [], m = S && S.test && TEST_SUBJ[S.test.id];
    if (!m) return all;
    var re = new RegExp('^cls[0-9]+-(' + m + ')'), f = all.filter(function (b) { return re.test(b.s); });
    return f.length ? f : all;
  }
  // every subject of the book list, with the classes it has a paper in (for the "class to class" test)
  function subjectsAll() {
    var by = {}, order = [];
    for (var c = 1; c <= 12; c++) ctBooksFor(c).forEach(function (b) {
      var k = subjKey(b);
      if (!by[k]) { by[k] = {key: k, name: k === 'ped' ? 'Pedagogy' : String(b.name).replace(/\s*[·\uFFFD].*$/, ''), classes: []}; order.push(k); }
      by[k].classes.push(c);
    });
    return order.map(function (k) { return by[k]; });
  }
  function fillSetBooks() {
    ctIndex().then(function (idx) {
      if (!S) return;
      S.ctIdx = idx;
      var sel = doc.getElementById('sbppSetBook'), ci = doc.getElementById('sbppSetCls');
      if (sel) {   // Subject Wise: the subjects of the chosen class
        var cls = ci ? parseInt(ci.value, 10) : S.cls, books = ctBooksFor(cls), prev = sel.value;
        sel.innerHTML = books.length ? books.map(function (b) { return '<option value="' + esc(b.s) + '">' + esc(b.name) + ' · ' + b.n + ' MCQs</option>'; }).join('') : '<option value="">No papers for this class yet</option>';
        if (books.some(function (b) { return b.s === prev; })) sel.value = prev;
        var h = doc.getElementById('sbppSetBookHint');
        if (h) h.textContent = books.length ? 'A paper of up to 100 MCQs of this subject. Change question gives up to 10 more variants of each question.' : 'Class ' + cls + ' subject papers are being added. Try another class.';
      }
      var ss = doc.getElementById('sbppSetSubj');
      if (ss) {    // class to class: the subjects, then what the range gives
        var list = subjectsAll(), pv = ss.value;
        ss.innerHTML = list.map(function (x) { return '<option value="' + esc(x.key) + '">' + esc(x.name) + '</option>'; }).join('');   // only the subject name: the classes are chosen in From / To below
        if (list.some(function (x) { return x.key === pv; })) ss.value = pv; else if (list.some(function (x) { return x.key === 'eng'; })) ss.value = 'eng';
        rangeHint();
      }
    });
  }
  // the classes of the range that really have a paper of the chosen subject
  function rangeClasses() {
    var ss = doc.getElementById('sbppSetSubj'), f = doc.getElementById('sbppSetFrom'), t = doc.getElementById('sbppSetTo');
    if (!ss || !f || !t) return [];
    var a = parseInt(f.value, 10), b = parseInt(t.value, 10), out = [];
    for (var c = Math.min(a, b); c <= Math.max(a, b); c++) if (ctBooksFor(c).some(function (x) { return subjKey(x) === ss.value; })) out.push(c);
    return out;
  }
  function rangeHint() {
    var h = doc.getElementById('sbppSetRangeHint'), cl = rangeClasses();
    if (!h) return;
    h.textContent = cl.length ? cl.length + ' paper' + (cl.length === 1 ? '' : 's') + ' of up to 100 MCQs: Class ' + cl.join(', ') + '. Change question gives up to 10 more variants of each question.' : 'No paper of this subject in these classes. Pick other classes.';
  }
  doc.addEventListener('change', function (e) {
    var id = e.target && e.target.id;
    if (id === 'sbppSetCls' && doc.getElementById('sbppSetBook')) fillSetBooks();
    else if (id === 'sbppSetSubj' || id === 'sbppSetFrom' || id === 'sbppSetTo') rangeHint();
  });
  function setupOpen(opt, keep) {
    if (!S) return;
    var pi = doc.getElementById('sbppSetPaper'); if (pi) S.setPaper = parseInt(pi.value, 10) || 0;
    if (!keep || S.opt !== opt || S.min == null) S.min = TAB_DEF_MIN[opt] || 0;
    shellDraw(opt);
  }
  function setMins() {
    var c = doc.getElementById('sbppCustMin'), v = c ? parseInt(c.value, 10) : NaN;
    return v > 0 ? Math.min(300, v) : (S.min || 0);
  }
  function setNote() {
    var n = doc.getElementById('sbppSetNote'), m = setMins();
    if (n) n.textContent = m ? 'The test lasts ' + m + ' minutes. The clock starts when you press Start on the next screen, and the test ends when time is up.' : 'No time limit: the clock counts up from when you press Start on the next screen.';
  }
  doc.addEventListener('input', function (e) { if (e.target && e.target.id === 'sbppCustMin') { doc.querySelectorAll('.sbpp-mc').forEach(function (b) { b.classList.remove('on'); }); setNote(); } });
  function setupGo() {
    var pi = doc.getElementById('sbppSetPaper'), ci = doc.getElementById('sbppSetCls'), bi = doc.getElementById('sbppSetBook');
    if (S.opt === 'subject') {   // Subject Wise: the class and the subject chosen here
      if (!bi || !bi.value) return;
      var bo = bi.options[bi.selectedIndex], nm = bo ? String(bo.textContent).split(' · ')[0] : '';
      startTest(S.test.id, {tab: 'subject', minutes: setMins(), ready: true, cls: ci ? parseInt(ci.value, 10) : 0, book: bi.value, label: 'Class ' + (ci ? ci.value : '') + ' · ' + nm});
      return;
    }
    if (S.opt === 'range') {     // one subject, class to class
      var cl = rangeClasses(), ss = doc.getElementById('sbppSetSubj');
      if (!cl.length) return;
      var so = ss.options[ss.selectedIndex], sn = so ? String(so.textContent).split(' · ')[0] : '';
      S.rFrom = parseInt(doc.getElementById('sbppSetFrom').value, 10); S.rTo = parseInt(doc.getElementById('sbppSetTo').value, 10);
      startTest(S.test.id, {tab: 'range', minutes: setMins(), ready: true, cls: cl[0], rng: {key: ss.value, name: sn, classes: cl}, label: sn + ' · Class ' + cl[0] + (cl.length > 1 ? '–' + cl[cl.length - 1] : '')});
      return;
    }
    startTest(S.test.id, {tab: S.opt, minutes: setMins(), ready: true, paperIdx: pi ? parseInt(pi.value, 10) || 0 : 0, cls: ci ? parseInt(ci.value, 10) : 0});
  }

  // ---------- Start, time up, Finish and the result ----------
  function begin() {
    var c = S && S.clock;
    if (!c || !c.ready) return;
    c.ready = false; c.paused = false; c.start = Date.now();
    var r = record(), t = r.tests[S.test.id] || {right: 0, wrong: 0};
    S.base = {right: t.right, wrong: t.wrong};
    var pg = doc.querySelector('.sbpp');
    if (pg) pg.classList.remove('sbpp-is-paused');
    var box = doc.querySelector('.sbpp-paused'); if (box) box.hidden = true;
    var rd = doc.querySelector('.sbpp-ready'); if (rd) rd.hidden = true;
    ['.sbpp-resume', '.sbpp-pausedt'].forEach(function (q) { var el = doc.querySelector(q); if (el) el.hidden = false; });
    doc.querySelectorAll('.sbpp-pause, .sbpp-finish').forEach(function (b) { b.disabled = false; });
    tickClock();
    if (narrow()) { var tries = 0, iv = setInterval(function () { if (doc.querySelector('#sbppBody .sbpp-deck') || ++tries > 30) { clearInterval(iv); if (S && S.view === 'test' && !focusOn) setFocus(true); } }, 200); }
  }
  function closeSum() { var w = doc.getElementById('sbppSum'); if (w) w.remove(); }
  function fmtT(s) { return pad2(Math.floor(s / 3600)) + ':' + pad2(Math.floor(s / 60) % 60) + ':' + pad2(s % 60); }
  function finishTest(why) {
    var c = S && S.clock;
    if (!c || c.done || c.ready) return;
    if (!c.paused) c.acc += Date.now() - c.start;
    c.paused = true; c.done = true;
    setFocus(false);
    var r = record(), t = r.tests[S.test.id] || {right: 0, wrong: 0}, b = S.base || {right: t.right, wrong: t.wrong};
    var right = Math.max(0, t.right - b.right), wrong = Math.max(0, t.wrong - b.wrong), n = right + wrong;
    if (n) addSession({test: S.test.id, mode: S.mode, ts: Date.now(), right: right, wrong: wrong, secs: Math.floor(c.acc / 1000), limit: c.limit | 0});
    var w = doc.createElement('div');
    w.id = 'sbppSum'; w.className = 'sbpp-modal sbpp-sumwin';
    w.innerHTML = '<div class="sbpp-sumbox" role="dialog" aria-modal="true" aria-label="Test result"><h2>' + (why === 'time' ? '⏰ Time is up' : '✅ Test finished') + '</h2>' +
      '<p class="sbpp-sumsub">' + esc(S.test.title) + ' · ' + esc(TAB_NAME[S.mode] || '') + ' · time used ' + fmtT(Math.floor(c.acc / 1000)) + '</p>' +
      (deckTotal() ? '<p class="sbpp-sumsub"><b>' + right + ' right out of ' + deckTotal() + ' questions</b> (' + Math.round(right * 100 / deckTotal()) + '% of the paper)' + (deckTotal() > n ? ' · ' + (deckTotal() - n) + ' not answered' : '') + '</p>' : '') +
      '<div class="sbpp-sumg"><div><b>' + n + '</b><span>Answered</span></div><div class="ok"><b>' + right + '</b><span>Right</span></div><div class="no"><b>' + wrong + '</b><span>Wrong</span></div><div><b>' + (n ? Math.round(right * 100 / n) : 0) + '%</b><span>Accuracy</span></div></div>' +
      '<p class="sbpp-sumnote">Your answers are saved in My Stats' + (wrong ? '; the wrong ones are in Restudy.' : '.') + '</p>' +
      '<div class="sbpp-sumacts"><button type="button" class="sbpp-btn" data-act="sum-keep">Keep practising</button><button type="button" class="sbpp-btn sbpp-go" data-act="hub">Back to ' + esc(S.test.title) + ' options</button></div></div>';
    doc.body.appendChild(w);
    var pb = doc.querySelector('.sbpp-pause'); if (pb) pb.disabled = true;
    tickClock();
  }
  function keepPractising() {
    var c = S && S.clock;
    closeSum();
    if (!c) return;
    c.done = false; c.limit = 0; c.paused = false; c.start = Date.now();
    var rc = record(), tc = rc.tests[S.test.id] || {right: 0, wrong: 0};
    S.base = {right: tc.right, wrong: tc.wrong};   // the next result counts only what is answered from now on
    c.acc = 0;
    doc.querySelectorAll('.sbpp-pause').forEach(function (b) { b.disabled = false; });
    tickClock();
  }

  // fullscreen handling
  function toggleFullscreen() {
    var docEl = doc.documentElement;
    var fsEl = doc.fullscreenElement || doc.webkitFullscreenElement || doc.mozFullScreenElement || doc.msFullscreenElement;
    try {
      if (!fsEl) {
        if (docEl.requestFullscreen) docEl.requestFullscreen();
        else if (docEl.webkitRequestFullscreen) docEl.webkitRequestFullscreen();
        else if (docEl.mozRequestFullScreen) docEl.mozRequestFullScreen();
        else if (docEl.msRequestFullscreen) docEl.msRequestFullscreen();
      } else {
        if (doc.exitFullscreen) doc.exitFullscreen();
        else if (doc.webkitExitFullscreen) doc.webkitExitFullscreen();
        else if (doc.mozCancelFullScreen) doc.mozCancelFullScreen();
        else if (doc.msExitFullscreen) doc.msExitFullscreen();
      }
    } catch (e) {
      console.warn('Fullscreen toggle failed:', e);
    }
  }
  function updateFsBtn() {
    var isFs = !!(doc.fullscreenElement || doc.webkitFullscreenElement || doc.mozFullScreenElement || doc.msFullscreenElement);
    var btns = doc.querySelectorAll('.sbpp-fs-btn');
    for (var i = 0; i < btns.length; i++) {
      var btn = btns[i];
      btn.setAttribute('aria-pressed', String(isFs));
      btn.title = isFs ? 'Exit full screen' : 'Full screen';
      var lbl = btn.querySelector('.sbpp-fs-lbl');
      if (lbl) lbl.textContent = isFs ? ' Exit Full Screen' : ' Full Screen';
      var icon = btn.querySelector('.sbpp-ti');
      if (icon) icon.textContent = isFs ? '🗗' : '⛶';
    }
  }
  ['fullscreenchange', 'webkitfullscreenchange', 'mozfullscreenchange', 'MSFullscreenChange'].forEach(function (ev) {
    doc.addEventListener(ev, updateFsBtn);
  });

  // the head: when scrolled away from top (y >= 40), the main site header slides up out of view
  // and the tab bar pins at top: 0 (taking the place of the page header). At y < 40, normal view returns.
  var headWatch = null;
  function hideHead() {
    if (headWatch) return;
    var pinned = false, siteBar = null;
    function bar() {
      if (!(siteBar && doc.contains(siteBar))) {
        siteBar = null;
        var h = doc.querySelectorAll('header');
        for (var i = 0; i < h.length; i++) if (getComputedStyle(h[i]).position === 'fixed' && h[i].offsetHeight && h[i].getBoundingClientRect().top <= 1) { siteBar = h[i]; break; }
      }
      return siteBar;
    }
    function update() {
      var box = doc.getElementById('sbppHeadBox'), head = doc.getElementById('sbppHead');
      if (!box || !head) return;
      var y = window.pageYOffset || 0, sb = bar();
      if (y >= 40) {
        if (!pinned) {
          box.style.height = head.offsetHeight + 'px';
          head.classList.add('sbpp-pin');
          pinned = true;
        }
        if (sb) {
          sb.style.transition = 'transform .25s ease';
          sb.style.transform = 'translateY(-110%)';
        }
        var r = box.getBoundingClientRect();
        head.style.left = r.left + 'px';
        head.style.width = r.width + 'px';
      } else {
        if (pinned) {
          head.classList.remove('sbpp-pin');
          box.style.height = '';
          head.style.left = head.style.width = '';
          pinned = false;
        }
        if (sb) {
          sb.style.transition = 'transform .25s ease';
          sb.style.transform = '';
        }
      }
    }
    headWatch = function () {
      if (!doc.getElementById('sbppHead')) {
        var sb = bar();
        if (sb) sb.style.transform = '';
        window.removeEventListener('scroll', headWatch);
        window.removeEventListener('resize', headWatch);
        headWatch = null;
        return;
      }
      update();
    };
    window.addEventListener('scroll', headWatch, {passive: true});
    window.addEventListener('resize', headWatch);
    update();
    var chk = setInterval(function () {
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
      ((paperDone || (S.side === 'prac' && tried)) ? '<button type="button" class="sbpp-stat sbpp-re" data-act="retake" title="Clear your answers to this paper and start again">↺ Retake</button>' : '');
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
      '<span class="sbpp-hint" title="Left: ' + '10 practice MCQs on the same idea as the past question (change between them)' + ' · Right: the real past paper"><i aria-hidden="true">ℹ</i> ' + (S.side === 'real' ? 'The real past paper, in its own order or with your test first' : 'Same-idea practice MCQs, 10 for each question of the paper') + '</span>';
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
      if (S.tab === 'past') applyOrder();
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
  // ---- PST paper mix = the official ETEA PST (BPS-12) policy (etea.edu.pk/pdf/ESED_Contents.pdf, E&SED 2025): English 25% · Math 25% ·
  // General Science 20% · Pedagogy 10% · Social Studies 10% + GK (Pak Studies + Islamiyat) 10% (the 'gk' share below = 20); was Pedagogy 20 until 2026-11-30 ----
  var PST_MIX = [{k: 'eng', name: 'English', short: 'Eng', w: 25}, {k: 'math', name: 'Mathematics', short: 'Math', w: 25}, {k: 'sci', name: 'Science', short: 'Sci', w: 20},
    {k: 'ped', name: 'Pedagogy', short: 'Pedagogy', w: 10}, {k: 'gk', name: 'General knowledge', short: 'GK', w: 20}];
  window.SB_PST_MIX = PST_MIX.slice(0, 4);
  function nameHtml(t) {
    if (t.id === 'pst') return '<span class="sbpp-mix" title="The practice questions follow the PST paper mix">' + PST_MIX.slice(0, 4).map(function (m) { return '<b>' + m.short + '</b> ' + m.w + '%'; }).join(' · ') + '</span>';
    return '<span class="sbpp-name" title="' + esc([t.fullName, t.scale].filter(Boolean).join(' · ')) + '"><b>' + esc(t.title) + '</b> ' + esc(t.fullName || '') + '</span>';
  }
  var PED = null, PED_LOADING = false;   // the pedagogy MCQ bank (content/pedagogy/pst.json)
  function loadPed() {
    if (PED || PED_LOADING) return;
    PED_LOADING = true;
    fetch('content/pedagogy/pst.json?v=20261128').then(function (r) { return r.ok ? r.json() : null; }).then(function (j) {
      PED = {}; ((j && j.items) || []).forEach(function (it) { PED[it.i] = it; });
      PED_LOADING = false;
      if (S && S.tab === 'past' && S.data) renderRows();
    }).catch(function () { PED = {}; PED_LOADING = false; });
  }
  // the 100 places of the practice paper, one subject each, spread evenly through the paper (25 / 25 / 20 / 10 / 20)
  var MIX_SLOTS = (function () {
    var out = [], given = {}, i, j;
    PST_MIX.forEach(function (m) { given[m.k] = 0; });
    for (i = 0; i < 100; i++) {
      var best = null, bestGap = -1e9;
      for (j = 0; j < PST_MIX.length; j++) {
        var m = PST_MIX[j], gap = m.w * (i + 1) / 100 - given[m.k];
        if (gap > bestGap) { bestGap = gap; best = m; }
      }
      given[best.k]++; out.push(best.k);
    }
    return out;
  })();
  function subjOf(it) {
    if (it.ped) return 'ped';
    var seg = String(it.t || '').split('·')[0].trim().toLowerCase();
    if (/^(pedagog|education|educational|teaching|psycholog|curriculum|assessment)/.test(seg)) return 'ped';
    if (/^english/.test(seg)) return 'eng';
    if (/^math/.test(seg)) return 'math';
    if (/^(physics|chemistry|biology|general science|science|environmental)/.test(seg)) return 'sci';
    return 'gk';
  }
  function mixOn() { return !!S && S.tab === 'past' && S.test && S.test.id === 'pst' && !!S.data; }
  function mixIndex() {
    var d = S.data;
    if (d._mix) return d._mix;
    var idx = {ped: [], eng: [], sci: [], math: [], gk: []};
    Object.keys(d.pool || {}).forEach(function (id) { var k = subjOf(d.pool[id]); (idx[k] || idx.gk).push('x:' + id); });
    Object.keys(d.bank || {}).forEach(function (id) { var k = subjOf(d.bank[id]); (idx[k] || idx.gk).push(id); });
    return (d._mix = idx);
  }
  function hash(str) { var h = 2166136261; for (var i = 0; i < str.length; i++) { h ^= str.charCodeAt(i); h = Math.imul(h, 16777619); } return h >>> 0; }
  function mixChoices(q) {
    var k = MIX_SLOTS[(q.n - 1) % 100], ids;
    if (k === 'ped') {
      if (!PED) { loadPed(); return []; }
      ids = Object.keys(PED).sort(function (a, b) { return hash(S.data.id + ':' + q.n + ':' + a) - hash(S.data.id + ':' + q.n + ':' + b); }).map(function (id) { return 'p:' + id; });
    } else {
      var pool = S.data.pool || {}, first = [];
      (q.x || []).forEach(function (id) { if (pool[id] && subjOf(pool[id]) === k) first.push('x:' + id); });
      (q.m || []).forEach(function (id) { if (S.data.bank[id] && subjOf(S.data.bank[id]) === k) first.push(id); });
      var rest = mixIndex()[k].filter(function (id) { return first.indexOf(id) < 0; }).sort(function (a, b) { return hash(S.data.id + ':' + q.n + ':' + a) - hash(S.data.id + ':' + q.n + ':' + b); });
      ids = first.concat(rest);
    }
    return ids.slice(0, MAX_ALT);
  }
  var MAX_ALT = 10;
  function paperLang(q) { return isUrdu(q.q) ? 'ur' : 'en'; }
  function poolIds(q) {
    var pool = S.data.pool || {}, lang = paperLang(q);
    var ids = (q.x || []).filter(function (id) { return pool[id]; });
    ids.sort(function (a, b) { return (pool[a].lang === lang ? 0 : 1) - (pool[b].lang === lang ? 0 : 1); });
    return ids;
  }
  // ---- the left side always offers 10 questions on the SAME idea as the past question (Irfan, 2026-11-28) ----
  // First the questions written for it (q.x) and the course matches (q.m); then the rest are filled from everything this paper knows (its pool, its course bank,
  // and the pedagogy bank) by how many words/ideas they share with the past question (rare words count more), so there are always 10 to change between.
  var STOP = {}; ('the a an of in on at to is are was were be been and or for with by from as that this these those it its which what who whom whose how many much when where why do does did not no yes if then than into about after before between over under also all any each can could would should may might will shall has have had having one two three four there their they them you your we our best correct following choose select true false none above below following given statement sentence word words').split(' ').forEach(function (w) { STOP[w] = 1; });
  function toks(t) {
    var m = String(t || '').toLowerCase().replace(/<[^>]+>/g, ' ').match(/[a-z؀-ۿ0-9]{3,}/g) || [], seen = {}, out = [];
    m.forEach(function (w) { if (!STOP[w] && !seen[w]) { seen[w] = 1; out.push(w); } });
    return out;
  }
  function simIndex() {
    var d = S.data;
    if (d._sx) return d._sx;
    var items = [], df = {};
    function add(id, it) {
      var tk = toks([it.q, (it.o || []).join(' '), it.ur, it.t].join(' '));
      items.push({id: id, tk: tk, t: String(it.t || '')});
      tk.forEach(function (w) { df[w] = (df[w] || 0) + 1; });
    }
    Object.keys(d.pool || {}).forEach(function (id) { add('x:' + id, d.pool[id]); });
    Object.keys(d.bank || {}).forEach(function (id) { add(id, d.bank[id]); });
    if (PED) Object.keys(PED).forEach(function (id) { add('p:' + id, PED[id]); });
    var n = items.length || 1;
    var idf = function (w) { return Math.log(1 + n / (df[w] || 1)); };
    return (d._sx = {items: items, idf: idf, ped: !!PED});
  }
  function similarIds(q, skip, need) {
    var ix = simIndex();
    if (!!PED !== ix.ped) { delete S.data._sx; ix = simIndex(); }   // the pedagogy bank arrived after the index was made
    var qt = toks([q.q, (q.o || []).join(' '), q.ur].join(' ')), qset = {}, scored = [];
    qt.forEach(function (w) { qset[w] = 1; });
    ix.items.forEach(function (c) {
      if (skip.indexOf(c.id) >= 0) return;
      var sc = 0;
      c.tk.forEach(function (w) { if (qset[w]) sc += ix.idf(w); });
      var bonus = 0;
      if (q.t && c.t) { if (c.t === q.t) bonus = 2.5; else if (c.t.split('·')[0].trim() === String(q.t).split('·')[0].trim()) bonus = 0.7; }   // a model-paper question carries its topic label
      if (sc > 0 || bonus) scored.push([sc / Math.sqrt(c.tk.length + 6) + bonus, c.id]);
    });
    scored.sort(function (a, b) { return b[0] - a[0]; });
    return scored.slice(0, need).map(function (x) { return x[1]; });
  }
  // ---- two orders for the paper (Irfan, 2026-11-28): "Real order" = as the questions were in the test; "<Test> first" = the questions of this test's own subject first, the rest last.
  // Both sides move together (the pair of one number always matches), the downloads follow the order on screen. ----
  var TEST_CORE = {
    pst: 'english|math|science|physic|chemi|biolog|pedagog|urdu|islam', ct: 'science|physic|chemi|biolog|math|english|pakistan|islam|pedagog|social|geograph|histor',
    dm: 'drawing|art|math|english|science|pedagog', pet: 'physical|health|hpe|biolog|anatom|sport|pedagog|english', tt: 'quran|nazira|islam|hadith|fiqh|arabic|urdu|pedagog',
    at: 'arabic|quran|nazira|islam|tajweed|nahw|sarf|pedagog', 'sst-bio': 'biolog|chemi|pedagog|english|science', 'sst-math': 'math|physic|pedagog|english|science',
    'sst-gen': 'english|pakistan|histor|geograph|islam|pedagog|urdu|civic|econom', 'lecturer-maths': 'math', 'lecturer-physics': 'physic', 'lecturer-chemistry': 'chemi',
    'lecturer-zoology': 'zoolog|biolog', 'lecturer-botany': 'botan|biolog', 'lecturer-cs': 'comput|programming|database|operating|network|software|data struct|algorithm',
    'lecturer-english': 'english|literature|linguist', 'lecturer-urdu': 'urdu', 'lecturer-history': 'histor|pakistan', 'lecturer-economics': 'econom',
    'lecturer-statistics': 'statistic|probab|math', 'lecturer-islamiat': 'islam|quran|hadith|fiqh|seerah', 'lecturer-pakstudies': 'pakistan|histor|geograph|constitution',
    'lecturer-polsci': 'political|constitution|international|public admin|comparative', 'lecturer-pashto': 'pashto', 'lecturer-arabic': 'arabic|nahw|sarf|balagha|translation',
    mdcat: 'biolog|chemi|physic|english', ecat: 'math|physic|chemi|comput|english', 'computer-operator': 'comput|ms office|network|database|excel|word|windows',
    'junior-clerk': 'ms office|comput|english|arithmetic|science|general knowledge|pak', 'pms-tehsildar': 'pakistan|current|science|ability|english|history'
  };
  function topicSeg(q) {
    if (q._seg != null) return q._seg;
    var seg = '';
    if (q.t) seg = String(q.t).split('·')[0].trim().toLowerCase();
    else {
      var ix = simIndex(), qset = {}, scored = [];
      toks([q.q, (q.o || []).join(' '), q.ur].join(' ')).forEach(function (w) { qset[w] = 1; });
      ix.items.forEach(function (c) {
        var sc = 0;
        c.tk.forEach(function (w) { if (qset[w]) sc += ix.idf(w); });
        if (sc > 0) scored.push([sc / Math.sqrt(c.tk.length + 6), c.t]);
      });
      scored.sort(function (a, b) { return b[0] - a[0]; });
      var vote = {}, best = '', bv = 0;
      scored.slice(0, 7).forEach(function (x) { var k = String(x[1]).split('·')[0].trim().toLowerCase(); if (!k) return; vote[k] = (vote[k] || 0) + x[0]; if (vote[k] > bv) { bv = vote[k]; best = k; } });
      seg = best;
    }
    return (q._seg = seg);
  }
  function isCoreQ(q) {
    var m = S.test && TEST_CORE[S.test.id];
    if (!m) return true;
    return new RegExp(m).test(topicSeg(q));
  }
  function prepOrder() {
    if (!S.data || S.data._ordReady) return;
    S.data.qs.forEach(function (q, i) { q._i = i; });
    S.data._ordReady = true;
  }
  function applyOrder() {
    if (!S || !S.data) return;
    prepOrder();
    var mode = S.order === 'subj' ? 'subj' : 'real';
    S.data.qs.sort(function (a, b) {
      var ca = mode === 'subj' && !isCoreQ(a) ? 1 : 0, cb = mode === 'subj' && !isCoreQ(b) ? 1 : 0;
      return (ca - cb) || (a._i - b._i);
    });
  }
  function orderFirstLabel() {
    var t = S && S.test ? String(S.test.title || '') : '';
    return t.replace(/^Lecturer\s+/i, '') + ' first';
  }
  function setOrder(mode) {
    if (!S || !S.data || S.order === mode) return;
    S.order = mode;
    applyOrder();
    S.page = 0; S.idx = 0;
    renderRows();
    renderStats();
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
    if (out.length < 5 && (q.w == null || q.w >= 0.14)) out = out.concat(course);   // the questions written for this one first
    out = out.slice(0, MAX_ALT);
    if (out.length < MAX_ALT && S.tab === 'past') out = out.concat(similarIds(q, out, MAX_ALT - out.length));   // always 10 to change between
    return out;
  }
  function itemFor(id) {
    if (id.indexOf('p:') === 0) {
      var pe = PED && PED[id.slice(2)];
      return pe ? {i: id, ped: true, q: pe.q, o: pe.o, a: pe.a, e: pe.e, t: pe.t || 'Pedagogy', pool: true} : null;
    }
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

  // which subject of the PST mix the practice question belongs to (shown on every question of the PST practice paper)
  function subjChip(it) {
    if (!S || !S.test) return '';
    var k = subjOf(it);
    if (S.test.id === 'pst') {
      var m = PST_MIX.filter(function (x) { return x.k === k; })[0];
      return m ? '<span class="sbpp-chip sbpp-subj sbpp-subj-' + k + '">' + esc(m.name) + ' ' + m.w + '%</span>' : '';
    }
    var seg = it.ped ? 'Pedagogy' : String(it.t || '').split('·')[0].trim();
    return seg ? '<span class="sbpp-chip sbpp-subj sbpp-subj-' + k + '">' + esc(seg.slice(0, 28)) + '</span>' : '';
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
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + rstBtn('c', q.n) + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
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
      '<div class="sbpp-meta">' + subjChip(it) + '<span class="sbpp-chip">' + (it.c ? 'Class ' + esc(it.c) : 'Practice') + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count" title="Similar question ' + (pk.pos + 1) + ' of ' + pk.ids.length + '">' + (pk.pos + 1) + ' / ' + pk.ids.length + '</span></div>' +
      (weak ? '<div class="sbpp-weak">No close match' + (S.tab === 'class' ? ' in Class ' + S.cls : '') + ': this is the nearest course question</div>' : '') +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + (alt ? englishHtml(alt) : urduHtml(main, it.ur)) + optsHtml(it.o, it.a, chosen, 'c', q.n) + fb +
      practiceActs(q.n, key, pk.ids.length < 2, it.s ? it : false, idx, tot, isMathQ(it.q, it.o, it.s)) + '</div></div>';
  }

  function pastCard(q, idx) {
    var key = 'p:' + S.data.id + ':' + q.n, chosen = S.done[key], tot = S.data.qs.length;
    var fb = '';
    if (chosen != null && q.a >= 0) {
      fb = '<div class="sbpp-fb ' + (chosen === q.a ? 'ok' : 'no') + '">' + rstBtn('p', q.n) + (chosen === q.a ? '✔ Right!' : '✖ The answer is <b>' + richText(q.o[q.a]) + '</b>.') +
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
    var one = S.tab === 'past' && S.side;   // real past paper test or practice test: one pane (2026-11-30)
    return '<section class="sbpp-row' + (one ? ' sbpp-single' : '') + onCls(idx) + '" data-n="' + q.n + '" aria-label="Question ' + q.n + '">' +
      (one ? (S.side === 'prac' ? courseCard(q, idx) : pastCard(q, idx)) : courseCard(q, idx) + pastCard(q, idx)) + '</section>';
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
  // Subject Wise shows only the books that belong to this test (Irfan, 2026-11-28): a Zoology lecturer sees Biology, a PST sees English / Maths / Science / Urdu / Islamiyat / Pedagogy ...
  var TEST_SUBJ = {
    pst: 'eng|math|sci|urdu|isl|ped|quran|nazira', ct: 'sci|phy|chem|bio|math|eng|pak|isl|ped|geo|hist|urdu', dm: 'drawing|math|eng|sci|ped', pet: 'hpe|bio|eng|ped|sci',
    tt: 'quran|nazira|isl|urdu|arabic|ped', at: 'arabic|quran|nazira|isl|ped', 'sst-bio': 'bio|chem|ped|eng|sci', 'sst-math': 'math|phy|ped|eng|sci',
    'sst-gen': 'eng|pak|hist|geo|isl|ped|urdu|civ|econ', 'lecturer-maths': 'math|ped', 'lecturer-physics': 'phy|ped', 'lecturer-chemistry': 'chem|ped',
    'lecturer-zoology': 'bio|sci|ped', 'lecturer-botany': 'bio|sci|ped', 'lecturer-cs': 'comp|ped', 'lecturer-english': 'eng|ped', 'lecturer-urdu': 'urdu|ped',
    'lecturer-history': 'hist|pak|isl|geo|ped', 'lecturer-economics': 'econ|math|ped', 'lecturer-statistics': 'stat|math|ped', 'lecturer-islamiat': 'isl|quran|nazira|ped',
    'lecturer-pakstudies': 'pak|geo|hist|ped', 'lecturer-polsci': 'pak|civ|econ|hist|ped', 'lecturer-pashto': 'pashto|ped', 'lecturer-arabic': 'arabic|ped',
    mdcat: 'bio|chem|phy|eng', ecat: 'math|phy|chem|comp|eng', 'computer-operator': 'comp|eng|math|pak', 'junior-clerk': 'comp|eng|pak|sci|math',
    'pms-tehsildar': 'pak|sci|eng|hist|geo|isl'
  };
  function ctBooks() {
    var all = (S.ctIdx && S.ctIdx.classes && S.ctIdx.classes[String(S.cls)]) || [], m = S.test && TEST_SUBJ[S.test.id];
    if (!m) return all;
    var re = new RegExp('^cls[0-9]+-(' + m + ')'), f = all.filter(function (b) { return re.test(b.s); });
    return f.length ? f : all;
  }
  function ctBar(bar) {
    var o = '';
    for (var c = 1; c <= 12; c++) if (!S.rng || S.rng.classes.indexOf(c) >= 0) o += '<option value="' + c + '"' + (c === S.cls ? ' selected' : '') + '>Class ' + c + '</option>';
    var books = ctBooks();
    if (S.rng) {   // one subject, class to class: only the classes of the range, the subject is fixed
      bar.innerHTML = '<label class="sbpp-field"><span>Class</span><select data-act="cls">' + o + '</select></label>' +
        '<span class="sbpp-field"><span>Subject</span><b class="sbpp-fixsub">' + esc(S.rng.name) + '</b></span>' +
        (books.length ? (paidPrep() && true ? '<button type="button" class="sbpp-btn sbpp-dl" data-act="download">⬇️ Download / Print</button>' : '') : '') +
        '<span class="sbpp-hint"><i aria-hidden="true">💡</i> One paper per class · 🔄 Change question gives up to 10 more from the same chapter</span>';
      return;
    }
    var bo = books.map(function (b) { return '<option value="' + esc(b.s) + '"' + (b.s === S.book ? ' selected' : '') + '>' + esc(b.name) + ' · ' + b.n + ' MCQs</option>'; }).join('');
    bar.innerHTML = '<label class="sbpp-field"><span>Class</span><select data-act="cls">' + o + '</select></label>' +
      (books.length ? '<label class="sbpp-field"><span>Book</span><select data-act="book-pick">' + bo + '</select></label>' : '') +
      (books.length ? (paidPrep() && true ? '<button type="button" class="sbpp-btn sbpp-dl" data-act="download">⬇️ Download / Print</button>' : '') : '') +
      '<span class="sbpp-hint"><i aria-hidden="true">💡</i> One paper per book · 🔄 Change question gives up to 10 more from the same chapter</span>';
  }
  function ctLoad(body) {
    var cls = S.cls;
    body.innerHTML = '<div class="sbpp-wait">Loading the Class ' + cls + ' papers…</div>';
    ctIndex().then(function (idx) {
      if (!S || S.tab !== 'subject' || S.cls !== cls) return;
      S.ctIdx = idx;
      var books = ctBooks();
      if (S.rng) { var kb = books.filter(function (b) { return subjKey(b) === S.rng.key; })[0]; S.book = kb ? kb.s : null; }   // class to class: this class's book of the subject
      else if (!books.some(function (b) { return b.s === S.book; })) {   // start on the fullest book of the class
        var best = null; books.forEach(function (b) { if (!best || b.n > best.n) best = b; }); S.book = best ? best.s : null;
      }
      renderBar();
      if (!S.book) { body.innerHTML = '<div class="sbpp-empty"><b>' + (S.rng ? 'No ' + esc(S.rng.name) + ' paper in Class ' + cls + ' yet.' : 'Class ' + cls + ' papers are being added.') + '</b><br>Try another class above.</div>'; return; }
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
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + rstBtn('k', n) + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
        (it.e ? '<div class="sbpp-ex">' + richText(it.e) + '</div>' : '') + '</div>';
    }
    var main = stem(it.q), tot = S.ct.qs.length;
    return '<section class="sbpp-row sbpp-single' + onCls(n - 1) + '" data-n="' + n + '" aria-label="Question ' + n + '"><div class="sbpp-card sbpp-course">' +
      headHtml('course', n - 1, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip">Class ' + esc(S.ct.cls) + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count">' + (pk.ids.length > 1 ? (pk.pos + 1) + ' / ' + pk.ids.length : '') + '</span></div>' +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + urduHtml(main, it.ur) + optsHtml(it.o, it.a, chosen, 'k', n) + fb +
      practiceActs(n, ctKey(n, it.i), pk.ids.length < 2 ? 'No other question on this chapter yet' : false, it, n - 1, tot, isMathQ(it.q, it.o, it.s)) +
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
    var dl = svg('<path d="M12 3.5v11M7 10l5 5 5-5"/><path d="M4.5 16.5v2.5a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5v-2.5"/>', 17);
    var first = S.order === 'subj';
    var side = function (kind, label) {
      return '<div class="sbpp-dlside sbpp-dlside-' + kind + '"><button type="button" class="sbpp-ppdl sbpp-ppdl-' + kind + '" data-act="ppdl" data-kind="' + kind + '" title="Download ' + label + '"><span class="sbpp-ppdli">' + dl + '</span>' +
        '<span class="sbpp-ppdlt"><b>' + label + '</b></span></button>' +
        '<span class="sbpp-ord" role="group" aria-label="Order of the MCQs">' +
        '<button type="button" class="sbpp-ordb' + (first ? '' : ' on') + '" data-act="order" data-mode="real" aria-pressed="' + (!first) + '" title="The MCQs in the order of the real paper">📄 Real order</button>' +
        '<button type="button" class="sbpp-ordb' + (first ? ' on' : '') + '" data-act="order" data-mode="subj" aria-pressed="' + first + '" title="The MCQs of this test’s own subject first, the others last">🎯 ' + esc(orderFirstLabel()) + '</button></span></div>';
    };
    return '<div class="sbpp-dlrow' + (S.side ? ' sbpp-dlone' : '') + '">' + (S.side !== 'real' ? side('practice', 'Practice') : '') + (S.side !== 'prac' ? side('past', esc(S.data.board) + ' paper') : '') + '</div>';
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
      '<p>Get the <b>Test Prep Plan</b> to download every paper of every test, in full.</p>' +
      '<button type="button" class="sbpp-btn sbpp-dl" data-act="ppdl-plans">⭐ See the plans</button>' +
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
      '<p>With a paid plan you get much more: the <b>Test Prep Plan</b> downloads every paper of every test in full, with all Tests Preps; a <b>class level pack</b> (Primary, Middle, High or Secondary) opens everything of its class.</p>' +
      '<button type="button" class="sbpp-btn sbpp-dl" data-act="ppdl-go" data-kind="' + kind + '">⬇️ Download my free ' + side + '</button>' +
      '<button type="button" class="sbpp-btn" data-act="ppdl-plans">⭐ See the plans</button></div>';
    doc.body.appendChild(wrap);
  }
  function ppdl(kind, go) {
    if (!S || !S.data) return;
    var paid = paidPrep(), name = S.test.title + ' · ' + S.data.board + ' ' + fmtDate(S.data), id = S.test.id + ':' + S.data.id;
    if (!paid) {   // free: the papers counted in total (Downloads), not one per side
      var fitems = ppdlItems(kind);
      if (!fitems.length) { alertBox('There are no questions to download yet.'); return; }
      dlRun({id: kind === 'past' && S.paper ? 'rp:' + S.test.id + ':' + S.paper.file : 'pp:' + id + ':' + kind, label: S.test.title + ' · ' + (kind === 'past' ? S.data.board + ' Past Paper ' : 'Practice Paper ') + fmtDate(S.data), load: function () { return fitems; },
        doc: {kind: kind, title: kind === 'past' ? S.data.board + ' Past Paper' : 'Practice Paper',
          sub: kind === 'past' ? (S.data.folder || S.test.title) + ' · ' + fmtDate(S.data) : 'Similar MCQs from the course (Classes 1–12) for the ' + S.data.board + ' ' + fmtDate(S.data) + ' paper',
          file: 'SpaceBook ' + S.test.title + ' ' + (kind === 'past' ? S.data.board + ' Past Paper ' : 'Practice Paper ') + fmtDate(S.data)}});
      return;
    }
    if (false) {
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

  // ---------- Papers library: every unique paper the real MCQ banks can give (Irfan, 2026-11-30) ----------
  // The custom "Save paper" feature is gone. Downloads is now a library of ready numbered papers (rules and counts: sb-paperlib.js), made on demand:
  // a paper is only its kind + test/book + number, so nothing is stored. Test -> type (Real past papers / Class wise / Subject wise / Mixed) -> class -> subject -> Paper N.
  // Free: a limited number of papers in total (set by the administrator at /manage/papers, default 2; api/v2/paper-downloads.php); a paper downloaded before can be
  // downloaded again. A paid plan has no limit. "Downloaded" is kept on this device (localStorage), like the answers.
  var DLUSE_KEY = 'sbPastPrep:dluse:v1', DL_FREE = 2, dlCfgP = null, DL = null, PLP = null;
  function dlCfg() {
    if (!dlCfgP) dlCfgP = getJSON('api/v2/paper-downloads.php').then(function (d) { if (d && typeof d.free === 'number') DL_FREE = Math.max(0, d.free); }).catch(function () { /* the default stays */ });
    return dlCfgP;
  }
  function plLoad() {
    if (window.SBPaperLib) return Promise.resolve(window.SBPaperLib);
    if (!PLP) PLP = new Promise(function (ok, no) {
      var s = doc.createElement('script'); s.src = 'sb-paperlib.js?v=pl1130c';
      s.onload = function () { ok(window.SBPaperLib); }; s.onerror = function () { PLP = null; no(new Error('paperlib')); };
      doc.head.appendChild(s);
    });
    return PLP;
  }
  function useRec() { try { var r = JSON.parse(localStorage.getItem(DLUSE_KEY) || '{}'); return r && typeof r === 'object' ? r : {}; } catch (e) { return {}; } }
  function usedCount() { return Object.keys(useRec()).length; }
  function markUsed(id, label) { var r = useRec(); if (!r[id]) r[id] = {t: Date.now(), n: label}; try { localStorage.setItem(DLUSE_KEY, JSON.stringify(r)); } catch (e) { /* private window */ } }
  function dlAllowed(id) { return paidPrep() || !!useRec()[id] || usedCount() < DL_FREE; }
  function toast(msg) {
    var t = doc.getElementById('sbppToast');
    if (!t) { t = doc.createElement('div'); t.id = 'sbppToast'; t.className = 'sbpp-toast'; t.setAttribute('role', 'status'); doc.body.appendChild(t); }
    t.textContent = msg; t.classList.add('on');
    clearTimeout(toast.t); toast.t = setTimeout(function () { t.classList.remove('on'); }, 3600);
  }
  function dlLine() {
    if (paidPrep()) return '✅ Your plan has no limit on paper downloads.';
    var used = usedCount();
    return '🎁 Free plan: <b>' + Math.min(used, DL_FREE) + ' of ' + DL_FREE + '</b> papers downloaded. A paper you have downloaded can be downloaded again.' + (used >= DL_FREE ? ' Get a plan to download more.' : '');
  }
  function dlBlocked() {
    closeBook();
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal'; wrap.id = 'sbppBook';
    wrap.style.setProperty('--pp', (S && S.test && S.test.color) || '#2563eb');
    wrap.innerHTML = '<div class="sbpp-dlbox sbpp-dlfree" role="dialog" aria-label="Free plan"><h3>🎁 Your free papers are used</h3>' +
      '<p>The free plan downloads <b>' + DL_FREE + ' papers</b> in total (any class or test). You have downloaded <b>' + usedCount() + '</b>.</p>' +
      '<p>Papers you already downloaded can be downloaded again. Get a plan to download every paper, in full.</p>' +
      '<button type="button" class="sbpp-btn sbpp-dl" data-act="ppdl-plans">⭐ See the plans</button>' +
      '<button type="button" class="sbpp-btn" data-act="closebook">Close</button></div>';
    doc.body.appendChild(wrap);
  }
  // progress: the bar of the Downloads section and a small floating one; only one download runs at a time
  function dlPaint() {
    var host = doc.getElementById('sbppDlProg');
    var html = DL ? '<div class="sbpp-dlp-t"><b>' + esc(DL.label) + '</b><span>' + esc(DL.msg) + ' · ' + DL.pct + '%</span></div><div class="sbpp-dlp-b" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="' + DL.pct + '"><i style="width:' + DL.pct + '%"></i></div>' : '';
    if (host) { host.hidden = !DL; host.innerHTML = html; }
    var f = doc.getElementById('sbppDlFloat');
    if (DL && !host) {
      if (!f) { f = doc.createElement('div'); f.id = 'sbppDlFloat'; f.className = 'sbpp-dlfloat'; doc.body.appendChild(f); }
      f.innerHTML = html; f.hidden = false;
    } else if (f) f.hidden = true;
    doc.querySelectorAll('[data-act="dl-go"]').forEach(function (b) { b.disabled = !!DL; });
  }
  function dlDone() { DL = null; dlPaint(); var st = doc.getElementById('sbppDlStat'); if (st) st.innerHTML = dlLine(); }
  // job = {id, label, load: function () -> Promise of [{q, o, a, t}], doc: {kind, title, sub, file}}
  function dlRun(job) {
    if (DL) { toast('Please wait: ' + DL.label + ' is still downloading.'); return; }
    if (!dlAllowed(job.id)) { dlBlocked(); return; }
    var w = window.open('', '_blank');   // opened now (a click), filled when the paper is ready
    if (!w) { toast('Allow pop-ups for this site to download the paper.'); return; }
    try { w.document.write('<!doctype html><meta charset="utf-8"><title>SpaceBook paper</title><body style="font:18px system-ui;padding:32px;color:#0f172a">⏳ Preparing your paper…</body>'); } catch (e) { /* ignore */ }
    DL = {id: job.id, label: job.label, pct: 4, msg: 'Loading the questions'}; dlPaint();
    Promise.resolve().then(job.load).then(function (items) {
      if (!items || !items.length) throw new Error('empty');
      if (!paidPrep() && items.length > 100) { items = items.slice(0, 100); toast('A free paper has the first 100 MCQs. The Test Module downloads every question.'); }
      DL.pct = 25; DL.msg = 'Building the paper'; dlPaint();
      var qh = [], i = 0;
      return new Promise(function (ok) {
        (function step() {
          var end = Math.min(items.length, i + 20);
          for (; i < end; i++) qh.push(qItemHtml(items[i], i));
          DL.pct = 25 + Math.round(60 * i / items.length); dlPaint();
          if (i < items.length) setTimeout(step, 0); else ok({items: items, qh: qh.join('')});
        })();
      });
    }).then(function (r) {
      DL.pct = 90; DL.msg = 'Opening the paper'; dlPaint();
      var d = job.doc || {};
      var html = paperDoc({kind: d.kind || 'practice', items: r.items, qh: r.qh, free: !paidPrep(), test: (S && S.test && S.test.title) || d.test || '', full: (S && S.test && S.test.fullName) || '',
        title: d.title || job.label, sub: d.sub || '', file: d.file || ('SpaceBook ' + job.label)});
      w.document.open(); w.document.write(html); w.document.close();
      markUsed(job.id, job.label);
      libRefresh();
      DL.pct = 100; DL.msg = 'Done: use Print / Save as PDF in the new tab'; dlPaint();
      toast('Your paper is ready in the new tab.');
      setTimeout(dlDone, 1800);
    }).catch(function (e) {
      try { w.close(); } catch (x) { /* ignore */ }
      toast(e && e.message === 'empty' ? 'There are no questions in this paper yet.' : 'The paper could not be made. Check the connection and try again.');
      dlDone();
    });
  }
  function toItem(x) { return {q: x.q, o: x.o, a: x.a, t: String(x.t || '').slice(0, 90)}; }
  function pastItems(d) { return d.qs.map(function (q) { return {q: q.q, o: q.o, a: q.a, t: ''}; }); }
  function realJob(p) {
    var t = S.test;
    return {id: 'rp:' + t.id + ':' + p.file, label: t.title + ' · ' + p.board + ' ' + fmtDate(p), load: function () { return loadPaper(p).then(pastItems); },
      doc: {kind: 'past', title: p.board + ' Past Paper', sub: (p.folder || t.title) + ' · ' + fmtDate(p), file: 'SpaceBook ' + t.title + ' ' + p.board + ' Past Paper ' + fmtDate(p)}};
  }
  // the pools: Class wise = the class's MCQs that fit the test (refs "bookIndex:itemId", grouped by book); Mixed = the same for every class (refs "book/itemId", grouped by class)
  function libCwData(t) {
    if (S.lib && S.lib.cwFor === t.id && S.lib.cw) return Promise.resolve(S.lib.cw);
    return cwTest(t.id).then(function (d) {
      var out = {cls: {}, mix: {}};
      Object.keys(d.classes || {}).forEach(function (c) {
        var cc = d.classes[c]; if (!cc || !cc.n) return;
        var g = {}, seen = {}, mx = [];
        cc.sl.forEach(function (x) { x.split('|').forEach(function (r) {
          if (seen[r]) return; seen[r] = 1;
          var i = r.indexOf(':'), book = cc.b[+r.slice(0, i)];
          (g[book] = g[book] || []).push(r); mx.push(book + '/' + r.slice(i + 1));
        }); });
        out.cls[c] = g; out.mix[c] = mx;
      });
      if (S.lib) { S.lib.cw = out; S.lib.cwFor = t.id; }
      return out;
    });
  }
  function bookNames() { var m = {}; var cl = (S.ctIdx && S.ctIdx.classes) || {}; Object.keys(cl).forEach(function (c) { cl[c].forEach(function (b) { m[b.s] = b.name; }); }); return m; }
  function cardHtml(id, num, n, note, label) {
    var got = !!useRec()[id];
    return '<button type="button" class="sbpp-pc' + (got ? ' got' : '') + '" data-act="dl-go" data-dl="' + esc(id) + '" data-got="' + (got ? 1 : 0) + '" data-s="' + esc(label.toLowerCase()) + '" title="' + esc(label) + '">' +
      '<b>Paper ' + num + '</b><small>' + n + ' MCQs' + (note ? ' · ' + esc(note) : '') + '</small>' + (got ? '<i title="Downloaded">✔</i>' : '') + '</button>';
  }
  function gotIn(prefix) { var r = useRec(), k = 0; Object.keys(r).forEach(function (x) { if (x.indexOf(prefix) === 0) k++; }); return k; }
  function foldHtml(label, searchText, count, got, inner) {
    return '<details class="sbpp-dld" data-s="' + esc(searchText.toLowerCase()) + '"><summary>' + label + ' <em>' + count + ' paper' + (count === 1 ? '' : 's') + (got ? ' · ' + got + ' downloaded' : '') + '</em></summary>' + inner + '</details>';
  }
  var LIB_TABS = [['class', '🏫', 'Class wise'], ['subject', '📚', 'Subject wise'], ['mixed', '🧩', 'Mixed'], ['real', '📄', 'Real past papers']];
  var LIB_RANGE = 50, LIB_SHOW = 60;
  // the lists of the open tab: [{key, label, intro, subs: [{key, title, count, card: function (k) -> {id, n, note, label}}]}]; a list is only a count and a card maker,
  // so even 1,000 papers cost nothing until a range of 50 is opened (or a search shows its matches)
  function libGroups() {
    var L = window.SBPaperLib, D = S.lib, t = S.test, tab = D.tab, out = [], names = bookNames(), c;
    if (tab === 'class') {
      for (c = 1; c <= 12; c++) {
        var g = D.cw.cls[c]; if (!g) continue;
        var cnt = {}, tot = 0; Object.keys(g).forEach(function (s) { cnt[s] = g[s].length; tot += g[s].length; });
        var p = L.strataCount(cnt, L.CAP_CLASS); if (!p) continue;
        var q = L.quotas(cnt), mix = Object.keys(q).sort(function (a, b) { return q[b] - q[a]; }).map(function (s) { return (names[s] || s.replace(/^cls\d+-/, '')) + ': ' + q[s]; }).join(' · ');
        out.push({key: 'cw' + c, label: '🏫 Class ' + c + ' · all subjects', prefix: 'cw:' + t.id + ':' + c + ':',
          intro: tot + ' MCQs fit ' + t.title + ' in Class ' + c + '. ' + (tot < L.SIZE ? 'This is a small pool: one paper with all of them. ' : 'Different papers share some MCQs (the same MCQ is in about ' + Math.max(1, Math.round(p * L.SIZE / tot)) + ' of them). ') + (L.strataCount(cnt, 1e9) > p ? 'Showing the first ' + p + ' of ' + L.strataCount(cnt, 1e9) + ' possible papers. ' : (tot >= L.SIZE ? 'All ' + p + ' possible papers are listed. ' : '')) + 'Each paper: ' + mix,
          subs: [{key: 'cw' + c, title: '', count: p, card: (function (c2, tot2) { return function (k) { return {id: 'cw:' + t.id + ':' + c2 + ':' + k, n: Math.min(tot2, L.SIZE), note: '', label: 'class ' + c2 + ' all subjects paper ' + k}; }; })(c, tot)}]});
      }
    } else if (tab === 'subject') {
      for (c = 1; c <= 12; c++) {
        var subs = [], tp = 0;
        ctBooksFor(c).forEach(function (b) {
          var bank = b.bank || b.n, p2 = L.subjectCount(bank); if (!p2) return; tp += p2;
          subs.push({key: 'sw' + b.s, title: b.name + ' · ' + bank + ' MCQs' + (bank < L.SIZE ? ' (small pool: one paper)' : ''), count: p2, card: (function (b2, bank2, c2) { return function (k) { return {id: 'sw:' + b2.s + ':' + k, n: Math.min(L.SIZE, bank2), note: '', label: 'class ' + c2 + ' ' + b2.name.toLowerCase() + ' paper ' + k}; }; })(b, bank, c)});
        });
        if (tp) out.push({key: 'sw' + c, label: '🏫 Class ' + c, prefix: 'sw:cls' + c + '-', intro: '', subs: subs});
      }
    } else if (tab === 'mixed') {
      var mc = {}, mt = 0; Object.keys(D.cw.mix).forEach(function (x) { mc[x] = D.cw.mix[x].length; mt += mc[x]; });
      var mp = L.strataCount(mc, L.CAP_MIXED);
      if (mp) {
        var mq = L.quotas(mc), mixs = Object.keys(mq).sort(function (a, b) { return +a - +b; }).map(function (x) { return 'Class ' + x + ': ' + mq[x]; }).join(' · ');
        out.push({key: 'mx', label: '', prefix: 'mx:' + t.id + ':', intro: mt + ' MCQs of Classes 1–12 fit ' + t.title + '. Different papers share some MCQs. ' + (L.strataCount(mc, 1e9) > mp ? 'Showing the first ' + mp + ' of ' + L.strataCount(mc, 1e9) + ' possible papers. ' : '') + 'Each paper has every class in proportion: ' + mixs,
          subs: [{key: 'mx', title: '', count: mp, card: function (k) { return {id: 'mx:' + t.id + ':' + k, n: Math.min(mt, L.SIZE), note: '', label: 'mixed all classes paper ' + k}; }}]});
      }
    }
    return out;
  }
  function gotInList(sub) { var r = useRec(), k = 0, i; for (i = 1; i <= sub.count; i++) if (r[sub.card(i).id]) k++; return k; }
  function plural(n) { return n + ' paper' + (n === 1 ? '' : 's'); }
  function cardsHtml(sub, from, to) {
    var h = '<div class="sbpp-pgrid">';
    for (var k = from; k <= to; k++) { var c = sub.card(k); h += cardHtml(c.id, k, c.n, c.note, c.label); }
    return h + '</div>';
  }
  // one list: ranges of 50 (filled when opened), or, while searching, its matching papers
  function listHtml(sub, words, f) {
    var reg = S.lib.reg, h = '', k, c, got = useRec(), shown = 0, hits = 0;
    if (words.length || f !== 'all') {
      var body = '';
      for (k = 1; k <= sub.count; k++) {
        c = sub.card(k);
        if (!words.every(function (w) { return c.label.indexOf(w) >= 0; })) continue;
        var g = !!got[c.id];
        if (f !== 'all' && (f === 'got') !== g) continue;
        hits++;
        if (shown < LIB_SHOW) { body += cardHtml(c.id, k, c.n, c.note, c.label); shown++; }
      }
      if (!hits) return {html: '', hits: 0};
      return {html: (sub.title ? '<h4>' + esc(sub.title) + ' <em>' + plural(hits) + ' match</em></h4>' : '') + '<div class="sbpp-pgrid">' + body + '</div>' + (hits > shown ? '<p class="sbpp-lmix">Showing the first ' + shown + ' of ' + hits + '. Type a paper number or more words to narrow it.</p>' : ''), hits: hits};
    }
    h = sub.title ? '<h4>' + esc(sub.title) + ' <em>' + plural(sub.count) + '</em></h4>' : '';
    if (sub.count <= LIB_RANGE) return {html: h + cardsHtml(sub, 1, sub.count), hits: sub.count};
    reg[sub.key] = sub;
    for (var from = 1; from <= sub.count; from += LIB_RANGE) {
      var to = Math.min(sub.count, from + LIB_RANGE - 1), n = 0, i;
      for (i = from; i <= to; i++) if (got[sub.card(i).id]) n++;
      h += '<details class="sbpp-dld sbpp-rng" data-lz="1" data-s="' + esc(sub.key + '#' + from) + '" data-k="' + esc(sub.key) + '" data-from="' + from + '" data-to="' + to + '"><summary>Papers ' + from + '–' + to + (n ? ' <em>' + n + ' downloaded</em>' : '') + '</summary></details>';
    }
    return {html: h, hits: sub.count};
  }
  function libBody() {
    var D = S.lib, t = S.test, tab = D.tab, h = '';
    var words = ((doc.getElementById('sbppLibQ') || {}).value || '').toLowerCase().trim().split(/\s+/).filter(Boolean), f = (doc.getElementById('sbppLibF') || {}).value || 'all', active = words.length || f !== 'all';
    D.reg = {};
    if (tab === 'real') {
      var rows = D.papers.map(function (p, i) {
        var id = 'rp:' + t.id + ':' + p.file, got = !!useRec()[id], lab = (p.board + ' ' + fmtDate(p) + ' past paper').toLowerCase();
        if (!words.every(function (w) { return lab.indexOf(w) >= 0; }) || (f !== 'all' && (f === 'got') !== got)) return '';
        return '<div class="sbpp-dlr"><div class="sbpp-dli"><b>' + esc(p.board + ' · ' + fmtDate(p)) + (got ? ' <span class="sbpp-gotb">✔ Downloaded</span>' : '') + '</b><small>' + p.n + ' MCQs' + (p.board === 'Model' ? ' · model paper' : ' · real past paper') + '</small></div>' +
          '<button type="button" class="sbpp-btn sbpp-dlgo" data-act="dl-go" data-dl="real:' + i + '">⬇ PDF</button></div>';
      }).join('');
      return rows ? '<div class="sbpp-dlsec2">' + rows + '</div>' : '<p class="sbpp-none">' + (active ? 'No paper matches.' : 'No real past papers for this test yet.') + '</p>';
    }
    libGroups().forEach(function (g) {
      var inner = '', hits = 0, total = 0;
      g.subs.forEach(function (s) { var r = listHtml(s, words, f); inner += r.html; hits += r.hits; total += s.count; });
      if (!hits) return;
      if (!g.label) { h += (g.intro ? '<p class="sbpp-lmix">' + esc(g.intro) + '</p>' : '') + inner; return; }
      var got = 0; g.subs.forEach(function (s) { got += gotInList(s); });
      if (active) { h += '<section class="sbpp-dld sbpp-flat"><h3 class="sbpp-flath">' + g.label + ' <em>' + plural(total) + (got ? ' · ' + got + ' downloaded' : '') + '</em></h3>' + (g.intro ? '<p class="sbpp-lmix">' + esc(g.intro) + '</p>' : '') + inner + '</section>'; return; }
      h += '<details class="sbpp-dld" data-s="' + esc(g.key) + '"' + (active ? ' open' : '') + '><summary>' + g.label + ' <em>' + plural(total) + (got ? ' · ' + got + ' downloaded' : '') + '</em></summary>' + (g.intro ? '<p class="sbpp-lmix">' + esc(g.intro) + '</p>' : '') + inner + '</details>';
    });
    return h || '<p class="sbpp-none">' + (active ? 'No paper matches. Try another word, such as "class 5", "english" or "paper 7".' : 'No papers for this test yet.') + '</p>';
  }
  function libTabsHtml() {
    return LIB_TABS.map(function (x) { return '<button type="button" class="sbpp-lt' + (S.lib.tab === x[0] ? ' on' : '') + '" data-act="lib-tab" data-t="' + x[0] + '">' + x[1] + ' ' + x[2] + '</button>'; }).join('');
  }
  function libTab(tab) {
    if (!S.lib || !S.lib.ready) return;
    S.lib.tab = tab; libDraw();
  }
  function libDraw(keepOpen) {
    var host = doc.getElementById('sbppLib'); if (!host || !S.lib || !S.lib.ready) return;
    var open = {}, y = window.pageYOffset;
    if (keepOpen) host.querySelectorAll('details[open]').forEach(function (d) { open[d.getAttribute('data-s')] = 1; });
    var tabs = doc.getElementById('sbppLibTabs'); if (tabs) tabs.innerHTML = libTabsHtml();
    host.innerHTML = libBody();
    if (keepOpen) { host.querySelectorAll('details').forEach(function (d) { if (open[d.getAttribute('data-s')]) d.open = true; }); window.scrollTo(0, y); }
  }
  // a paper was downloaded: its card turns green and the counts in the headings follow (the open lists stay open)
  function libRefresh() {
    libDraw(true);
    var st = doc.getElementById('sbppDlStat'); if (st) st.innerHTML = dlLine();
  }
  function libFilter() { libDraw(false); }
  // a range of 50 papers is built when it is opened
  doc.addEventListener('toggle', function (e) {
    var d = e.target;
    if (!d || !d.getAttribute || !d.open || d.getAttribute('data-lz') !== '1' || d.querySelector('.sbpp-pgrid') || !S || !S.lib || !S.lib.reg) return;
    var sub = S.lib.reg[d.getAttribute('data-k')];
    if (sub) d.insertAdjacentHTML('beforeend', cardsHtml(sub, +d.getAttribute('data-from'), +d.getAttribute('data-to')));
  }, true);
  doc.addEventListener('input', function (e) { if (e.target && e.target.id === 'sbppLibQ') libFilter(); });
  doc.addEventListener('change', function (e) { if (e.target && e.target.id === 'sbppLibF') libFilter(); });
  // the job of one library paper: ref = sw:<book>:<n> | cw:<test>:<class>:<n> | mx:<test>:<n> | real:<i>
  function libJob(ref) {
    var L = window.SBPaperLib, t = S.test, p = ref.split(':'), kind = p[0];
    if (kind === 'real') { var rp = (S.dlPapers || [])[+p[1]]; return rp && realJob(rp); }
    if (kind === 'sw') {
      var bid = p[1], k = +p[2], b = null, cls = 0;
      Object.keys((S.ctIdx && S.ctIdx.classes) || {}).forEach(function (c) { S.ctIdx.classes[c].forEach(function (x) { if (x.s === bid) { b = x; cls = +c; } }); });
      if (!b) return null;
      var bank = b.bank || b.n, cnt = L.subjectCount(bank), ttl = 'Class ' + cls + ' · ' + b.name + ' · Paper ' + k, rp2 = L.subjectRepeat(bank, k);
      return {id: ref, label: ttl, load: function () {
        return ctBook(b).then(function (d) { return L.subjectPaper(Object.keys(d.items), 'sw:' + b.s, k).map(function (id) { return toItem(d.items[id]); }); });
      }, doc: {kind: 'practice', title: ttl, sub: 'Subject Wise · paper ' + k + ' of ' + cnt + ' · a different set and order of MCQs for every paper number', file: 'SpaceBook Class ' + cls + ' ' + b.name + ' Paper ' + k}};
    }
    if (kind === 'cw') {
      var cc = p[2], k2 = +p[3], ttl2 = t.title + ' · Class ' + cc + ' · Paper ' + k2;
      return {id: ref, label: ttl2, load: function () {
        return Promise.all([libCwData(t), cwClassFile(+cc)]).then(function (res) {
          var books = res[1].books || {};
          return L.strataPaper(res[0].cls[cc], 'cw:' + t.id + ':' + cc, k2, L.CAP_CLASS).map(function (x) { var it = books[x.g] && books[x.g].items[x.id.slice(x.id.indexOf(':') + 1)]; return it ? toItem(it) : null; }).filter(Boolean);
        });
      }, doc: {kind: 'practice', title: 'Class ' + cc + ' · all subjects · Paper ' + k2, sub: 'Class Wise paper ' + k2 + ' · the class subject mix · ' + t.title, file: 'SpaceBook ' + t.title + ' Class ' + cc + ' Class Wise Paper ' + k2}};
    }
    if (kind === 'mx') {
      var k3 = +p[2], ttl3 = t.title + ' · Mixed · Paper ' + k3;
      return {id: ref, label: ttl3, load: function () {
        return libCwData(t).then(function (cw) {
          var picks = L.strataPaper(cw.mix, 'mx:' + t.id, k3, L.CAP_MIXED), need = {};
          picks.forEach(function (x) { need[x.g] = 1; });
          return Promise.all(Object.keys(need).map(function (c) { return cwClassFile(+c).then(function (f) { need[c] = f.books || {}; }); })).then(function () {
            return picks.map(function (x) { var i = x.id.indexOf('/'), bk = need[x.g][x.id.slice(0, i)], it = bk && bk.items[x.id.slice(i + 1)]; return it ? toItem(it) : null; }).filter(Boolean);
          });
        });
      }, doc: {kind: 'practice', title: 'Mixed · all classes · Paper ' + k3, sub: 'Mixed paper ' + k3 + ' · Classes 1–12 in proportion · ' + t.title, file: 'SpaceBook ' + t.title + ' Mixed Paper ' + k3}};
    }
    return null;
  }
  function dlSecHtml() {
    var t = S.test;
    S.lib = {tab: 'class', ready: false, cw: null, cwFor: null, papers: []};
    return '<div class="sbpp-dh"><h2>Downloads</h2><p>Ready papers for ' + esc(t.title) + ', each a fixed set of MCQs with its answer key: tap one to get the PDF. One download at a time.</p></div>' +
      '<div class="sbpp-dlstat" id="sbppDlStat">' + dlLine() + '</div><div class="sbpp-dlprog" id="sbppDlProg" hidden></div>' +
      '<section class="sbpp-dlsec sbpp-lib"><div class="sbpp-lt-row" id="sbppLibTabs"></div>' +
      '<div class="sbpp-lib-bar"><input type="search" id="sbppLibQ" class="sbpp-lib-q" placeholder="Search: class 5, paper 7" aria-label="Search papers" autocomplete="off">' +
      '<select id="sbppLibF" class="sbpp-lib-f" aria-label="Show"><option value="all">All papers</option><option value="new">Not downloaded</option><option value="got">Downloaded</option></select></div>' +
      '<div id="sbppLib"><p class="sbpp-none">Loading the papers…</p></div></section>';
  }
  function dlInit() {
    dlCfg().then(function () { var st = doc.getElementById('sbppDlStat'); if (st) st.innerHTML = dlLine(); });
    dlPaint();
    var t = S && S.test;
    Promise.all([plLoad(), libCwData(t), ctIndex(), loadIndex()]).then(function (r) {
      if (!S || S.test !== t || !S.lib) return;
      S.ctIdx = r[2];
      var papers = [];
      (FOLDERS[t.id] || []).forEach(function (f) { (r[3].folders && r[3].folders[f] || []).forEach(function (p) { papers.push(p); }); });
      papers.sort(function (a, b) { return ((a.board === 'Model') - (b.board === 'Model')) || String(b.date || b.year).localeCompare(String(a.date || a.year)); });
      S.dlPapers = papers; S.lib.papers = papers; S.lib.ready = true;
      libDraw();
    }).catch(function () {
      var h = doc.getElementById('sbppLib'); if (h) h.innerHTML = '<div class="sbpp-empty">The papers could not be loaded. Check the connection and try again. <button type="button" class="sbpp-btn" data-act="retry-dl">Try again</button></div>';
    });
  }
  function dlGo(ref) {
    var job = libJob(ref);
    if (job) dlRun(job);
  }

  function qItemHtml(x, i) {
    var rtl = isUrdu(x.q);
    return '<li class="qq"' + (rtl ? ' dir="rtl" lang="ur"' : '') + '><div class="qh"><span class="qn">' + (i + 1) + '</span><div class="qt">' + richText(x.q) +
      (x.t ? '<div class="tp">' + esc(x.t) + '</div>' : '') + '</div></div><ol class="op">' +
      (x.o || []).map(function (t, k) { return '<li' + dirAttr(t) + '><span class="ol l' + k % 4 + '">' + String.fromCharCode(65 + k) + '</span><span>' + richText(t) + '</span></li>'; }).join('') +
      '</ol></li>';
  }
  function paperDoc(o) {
    var past = o.kind === 'past', n = o.items.length;
    var c1 = past ? '#f97316' : '#2563eb', c2 = past ? '#dc2626' : '#7c3aed', tint = past ? '#fff7ed' : '#eff6ff', edge = past ? '#fdba74' : '#93c5fd';
    var qh = o.qh || o.items.map(qItemHtml).join('');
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
      (o.free ? '<div class="fr">Free plan: one Past Paper and one Practice Paper, up to ' + PPDL_FREE + ' MCQs each. The Test Prep Plan downloads every paper in full.</div>' : '') +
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
      (S.cw && S.cw.n ? (paidPrep() && true ? '<button type="button" class="sbpp-btn sbpp-dl" data-act="download">⬇️ Download / Print</button>' : '') : '') +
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
      fb = '<div class="sbpp-fb ' + (chosen === it.a ? 'ok' : 'no') + '">' + rstBtn('w', n) + (chosen === it.a ? '✔ Right!' : '✖ Not quite. The answer is <b>' + richText(it.o[it.a]) + '</b>.') +
        (it.e ? '<div class="sbpp-ex">' + richText(it.e) + '</div>' : '') + '</div>';
    }
    var main = stem(it.q), why = S.cw.ch === 0 ? 'Class 1 questions cannot be changed' : 'No other matching question for this one yet', tot = S.cw.n;
    return '<section class="sbpp-row sbpp-single' + onCls(n - 1) + '" data-n="' + n + '" aria-label="Question ' + n + '"><div class="sbpp-card sbpp-course">' +
      headHtml('course', n - 1, tot) + '<div class="sbpp-cb">' +
      '<div class="sbpp-meta"><span class="sbpp-chip">Class ' + esc(S.cw.cls) + '</span><span class="sbpp-topic">' + esc(it.t || '') + '</span>' +
        '<span class="sbpp-count">' + (left ? (pk.pos + 1) + ' / ' + pk.ids.length : '') + '</span></div>' +
      '<div class="sbpp-q"' + dirAttr(main) + '>' + richText(main) + '</div>' + urduHtml(main, it.ur) + optsHtml(it.o, it.a, chosen, 'w', n) + fb +
      practiceActs(n, cwKey(n, it), left ? false : why, it, n - 1, tot, isMathQ(it.q, it.o, it.s)) +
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
    Object.keys(S.done).forEach(function (k) { if (k.indexOf('c:p:') === 0) mine[k] = 1; });   // the pedagogy items shown beside a PST paper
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

  // ---------- what this person may open: checked first, so a lock is shown before the tap, never after ----------
  // A chapter of a book: Chapter 1 (and 2 with an account) is free; the rest needs the pack of its class (SBAccess.canRead, js/sb_access.js).
  function bookAccess(item) {
    var A = window.SBAccess;
    if (!A || !A.canRead || !item || !item.s) return {ok: true};
    var cls = String(item.s).split('-')[0], idx = Math.max(0, item.u | 0);
    try { return {ok: !!A.canRead(cls, item.s, idx), idx: idx, cls: cls, subj: item.s, demo: !!(A.isDemo && A.isDemo())}; } catch (e) { return {ok: true}; }
  }
  function bookLocked(item) { return item && typeof item === 'object' ? !bookAccess(item).ok : false; }
  function lockSheet(info) {
    var A = window.SBAccess, free = info.demo && info.idx < 2;
    return '<div class="sbpp-lockpanel"><div class="sbpp-lockic" aria-hidden="true">🔒</div>' +
      '<h3>' + (free ? 'Chapter ' + (info.idx + 1) + ' needs a free account' : 'Chapter ' + (info.idx + 1) + ' is not in your plan') + '</h3>' +
      '<p>' + (free ? 'Without an account you can read Chapter 1 of every subject. Create a free account for Chapter 2, or choose a plan to read every chapter.'
        : 'Chapters 1 and 2 of every subject are free. To read this chapter and the rest of the book, choose the plan for this class.') + '</p>' +
      '<div class="sbpp-lockact">' + (free ? '<button type="button" class="sbpp-btn sbpp-go" data-act="lock-signup">Create free account</button>' : '') +
      '<button type="button" class="sbpp-btn' + (free ? '' : ' sbpp-go') + '" data-act="lock-plans" data-cls="' + esc(info.cls) + '" data-subj="' + esc(info.subj) + '">See plans · from PKR 500</button>' +
      '<button type="button" class="sbpp-btn" data-act="closebook">Close</button></div></div>';
  }
  // The free Tests Preps questions: a strip on top of every section for a person without the Test Module; nothing for one who has it.
  function prepAccess() {
    var A = window.SBAccess;
    if (!A || !A.unlimited || !A.free) return null;
    try {
      if (A.unlimited('prep_q', {})) return null;
      var f = A.free('prep_q'), demo = !!(A.isDemo && A.isDemo());
      return {limit: f.limit | 0, used: f.used | 0, left: Math.max(0, (f.limit | 0) - (f.used | 0)), demo: demo};
    } catch (e) { return null; }
  }
  function accessStrip() {
    var a = prepAccess();
    if (!a) return '<div id="sbppAcc"></div>';
    var out = a.left <= 0;
    return '<div id="sbppAcc" class="sbpp-acc' + (out ? ' out' : '') + '"><span class="sbpp-acci" aria-hidden="true">' + (out ? '🔒' : '🎁') + '</span><span class="sbpp-acct">' +
      (out ? '<b>Your ' + a.limit + ' free questions are used.</b> ' + (a.demo ? 'Create a free account for more, or get the Test Module for every test without a limit.' : 'Get the Test Module to go on with every test and past paper without a limit.')
        : '<b>' + a.left + ' of ' + a.limit + ' free questions left.</b> ' + (a.demo ? 'Create a free account for ' + 50 + ', or get the Test Module for no limit.' : 'The Test Module opens every test and past paper without a limit.')) + '</span>' +
      '<span class="sbpp-accb">' + (a.demo ? '<button type="button" class="sbpp-btn" data-act="lock-signup">Create free account</button>' : '') +
      '<button type="button" class="sbpp-btn sbpp-go" data-act="acc-plans">Get Test Module</button></span></div>';
  }
  function refreshStrip() {
    var el = doc.getElementById('sbppAcc'); if (!el) return;
    var t = doc.createElement('div'); t.innerHTML = accessStrip();
    el.replaceWith(t.firstChild);
  }
  // before a test starts: no free question left = say so now, not at the first answer
  function prepBlocked() {
    var a = prepAccess();
    if (!a || a.left > 0) return false;
    try { if (window.SBMcqLimit && window.SBMcqLimit.blocked) { window.SBMcqLimit.blocked(); return true; } } catch (e) { /* below */ }
    try { window.SBAccess.paywall('prep_q', {}); } catch (e) { /* no window */ }
    return true;
  }
  try { if (window.SBAccess && window.SBAccess.on) window.SBAccess.on(function () { refreshStrip(); }); } catch (e) { /* no listener */ }
  doc.addEventListener('click', function (e) { if (e.target && e.target.closest && e.target.closest('.sbpp [data-act="ans"]')) setTimeout(refreshStrip, 900); }, true);

  function viewBook(item) {
    if (!item || !item.s) return;
    closeBook();
    var acc = bookAccess(item);
    var wrap = doc.createElement('div');
    wrap.className = 'sbpp-modal';
    wrap.id = 'sbppBook';
    wrap.innerHTML = '<div class="sbpp-sheet" role="dialog" aria-modal="true" aria-label="Book chapter">' +
      '<div class="sbpp-sheet-h"><div><b>' + (acc.ok ? '📖 ' : '🔒 ') + esc(item.t || 'Book') + '</b><small>' + (acc.ok ? 'Study the topic, then close this to answer the question.' : 'This chapter is not open on your plan.') + '</small></div>' +
      '<button type="button" class="sbpp-x" data-act="closebook" aria-label="Close">✕</button></div>' +
      (acc.ok ? '<iframe class="sbpp-frame" title="Book chapter" src="' + esc(bookUrl(item.s, item.u, item.t)) + '"></iframe>' : lockSheet(acc)) + '</div>';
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
    wsSave(null);
    wsOff();
    setFocus(false);
    closeSolve();
    closeBook();
    S = null;
    var h = doc.querySelectorAll('header');
    for (var i = 0; i < h.length; i++) h[i].style.transform = '';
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
    if (S && (S.view === 'hub' || S.view === 'setup') && (act === 'restudy' || act === 'saved')) {   // the lists live on the test screen: open it, then the list
      var lm = act;
      startTest(S.test.id, {tab: 'past'});
      var tries = 0, iv = setInterval(function () { if (doc.querySelector('#sbppBody .sbpp-row') || ++tries > 40) { clearInterval(iv); if (S && S.view === 'test') showRestudy(lm); } }, 200);
      return;
    }
    if (act === 'back') goBack();
    else if (act === 'hub') hubOpen(S.test.id);
    else if (act === 'list') backToTests();
    else if (act === 'sec') { var sc = b.getAttribute('data-sec'); if (SEC_TESTS[sc]) setupOpen(sc); else shellDraw(sc); }
    else if (act === 'tsw') { var tl = doc.querySelector('.sbpp-tswl'); if (tl) { tl.hidden = !tl.hidden; b.setAttribute('aria-expanded', String(!tl.hidden)); } }
    else if (act === 'tsw-pick') switchTest(b.getAttribute('data-id'));
    else if (act === 'resume') { if (window.SBStudyPlan && window.SBStudyPlan.resume) window.SBStudyPlan.resume(S.test.id); }
    else if (act === 'theme') { var tb = doc.getElementById('sbThemeBtn'); if (tb) tb.click(); }
    else if (act === 'hub-go') setupOpen(b.getAttribute('data-opt'));
    else if (act === 'setup-min') { S.min = parseInt(b.getAttribute('data-min'), 10) || 0; var cm = doc.getElementById('sbppCustMin'); if (cm) cm.value = ''; doc.querySelectorAll('.sbpp-mc').forEach(function (x) { x.classList.toggle('on', x === b); }); setNote(); }
    else if (act === 'setup-go') setupGo();
    else if (act === 'begin') begin();
    else if (act === 'finish') finishTest('finish');
    else if (act === 'sum-keep') keepPractising();
    else if (act === 'fullscreen') toggleFullscreen();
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
    else if (act === 'lock-plans') { var lc = b.getAttribute('data-cls'), ls = b.getAttribute('data-subj'); closeBook(); try { window.SBAccess.paywall('chapter', {cls: lc, subject: ls}); } catch (er) { /* no window */ } }
    else if (act === 'lock-signup') { closeBook(); try { if (window.SBSignIn && window.SBSignIn.open) window.SBSignIn.open('register', {}); else if (window.SpaceBookAuth && window.SpaceBookAuth.open) window.SpaceBookAuth.open('register'); } catch (er) { /* no window */ } }
    else if (act === 'acc-plans') { try { window.SBAccess.paywall('prep_q', {}); } catch (er) { /* no window */ } }
    else if (act === 'order') setOrder(b.getAttribute('data-mode') === 'subj' ? 'subj' : 'real');
    else if (act === 'dl-go') dlGo(b.getAttribute('data-dl'));
    else if (act === 'lib-tab') libTab(b.getAttribute('data-t'));
    else if (act === 'retry-dl') shellDraw('dl');
    else if (act === 'ppdl') ppdl(b.getAttribute('data-kind'));
    else if (act === 'ppdl-go') { closeBook(); ppdl(b.getAttribute('data-kind'), true); }
    else if (act === 'ppdl-plans') { closeBook(); try { if (window.SBBilling && window.SBBilling.open) window.SBBilling.open({plan: 'ultimate'}); else if (window.SBAccess) window.SBAccess.paywall('prep_q', {}); } catch (e2) { /* no billing window */ } }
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
    else if (act === 'reset') resetAnswer(b.getAttribute('data-kind'), n);
    else if (act === 'focus') setFocus(true);
    else if (act === 'unfocus') setFocus(false);
    else if (act === 'pause') togglePause();
    else if (act === 'bm') { bmToggle(bmItemFor(n)); var row = b.closest('.sbpp-row'); if (row) { if (S.tab === 'subject') ctRedraw(n); else if (S.tab === 'class') cwRedraw(n); else redrawRow(n); } }
    else if (act === 'retake') { if (S.tab === 'subject') ctRetake(); else if (S.tab === 'class') cwRetake(); else retake(); if (S.view === 'hub' && S.sec === 'dash') shellDraw('dash'); }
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
    if (e.key === 'Escape' && doc.getElementById('sbppBook')) { closeBook(); return; }
    if (e.key === 'Escape' && focusOn) { setFocus(false); return; }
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
    poolN: function () { return (S && S.poolN) || 0; },
    refresh: function () { if (!S) return; if (S.view === 'test') renderStats(); else shellDraw(S.sec || lastSec || 'dash'); },   // after Start Study: the numbers again, without a reload   // the study plan's Create window reads the test's course MCQ count here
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

/* ===== SBQFocus (Irfan, 2026-11-24): the book's MCQs practised one at a time, full screen, on phones and tablets =====
 * The same practice screen as the Tests Preps test player (sb-pastprep.js): a "Practice MCQs one by one" button sits before the first
 * MCQ widget (.sbq, js/sb_mcq.js) on the page; it opens a full-screen view with a fixed top bar (back, title, ↺, Q x / y) and
 * Previous / Next fixed at the bottom, so only the question scrolls. The real widgets are moved into the view and put back on close,
 * so answering, explanations and scoring stay sb_mcq.js's own. ↺ (and the widget's own "Try again") clears the answer and takes it back
 * out of today's study counts (SBStudyLog). Wide screens keep the MCQs inline. Styles: sb-pastprep.css (web) and reader_mobile.css (app). */
(function () {
  'use strict';
  if (window.SBQFocus || !window.document) return;
  var doc = document;
  var LEFT = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M19 12H5M11 6l-6 6 6 6"/></svg>';
  var RIGHT = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6"/></svg>';
  var RST = '<svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/></svg>';
  var F = null;   // the open view: {ws: [widgets], ph: [placeholders], i}

  function narrow() { return !!(window.matchMedia && window.matchMedia('(max-width: 900px)').matches); }
  function shown(el) { return !!(el && (el.offsetWidth || el.offsetHeight || el.getClientRects().length)); }
  function widgets() {
    return Array.prototype.filter.call(doc.querySelectorAll('.sbq'), function (w) {
      return !w.closest('.sbqf, .sbpp') && w.querySelector('.sbq-opt') && shown(w);
    });
  }

  // ---- the launcher, kept just before the first MCQ on screen ----
  var queued = false;
  function place() {
    queued = false;
    if (F) return;
    var go = doc.querySelector('.sbqf-go');
    if (!narrow()) { if (go) go.remove(); return; }
    var ws = widgets();
    if (ws.length < 1) { if (go) go.remove(); return; }
    if (!go) {
      go = doc.createElement('button');
      go.type = 'button';
      go.className = 'sbqf-go';
    }
    // at the top of the MCQ list: just before the child of the widgets' common container that holds the first one
    var box = ws[0].parentNode, last = ws[ws.length - 1];
    while (box && box.parentNode && !box.contains(last)) box = box.parentNode;
    var at = ws[0];
    while (at.parentNode && at.parentNode !== box) at = at.parentNode;
    if (go.nextElementSibling !== at || !go.isConnected) at.parentNode.insertBefore(go, at);
    var html = '<span class="sbqf-go-i" aria-hidden="true">▶</span><span><b>Practice MCQs one by one</b><small>Full screen · Previous / Next stay in place</small></span>' +
      '<span class="sbqf-go-n">' + ws.length + ' MCQ' + (ws.length === 1 ? '' : 's') + '</span>';
    if (go._html !== html) { go._html = html; go.innerHTML = html; }   // unchanged: no write, so the observer is not woken again
  }
  function queue() { if (!queued) { queued = true; setTimeout(place, 400); } }

  // ---- the practice view ----
  function open() {
    var ws = widgets();
    if (!ws.length) return;
    var title = '';
    var sel = Array.prototype.filter.call(doc.querySelectorAll('[role="tab"][aria-selected="true"]'), shown), tab = sel[sel.length - 1];   // the innermost open tab ("MCQs (6)")
    if (tab && shown(tab)) title = (tab.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 40);
    // each question goes in whole: its stem is often printed next to the widget, so move the list item that holds it
    // (the child of the widgets' common container), unless that item holds more than one question
    var box = ws[0].parentNode, last = ws[ws.length - 1];
    while (box && box.parentNode && !box.contains(last)) box = box.parentNode;
    var units = ws.map(function (w) {
      var u = w;
      while (u.parentNode && u.parentNode !== box) u = u.parentNode;
      return ws.length > 1 && u.querySelectorAll('.sbq').length === 1 ? u : w;
    });
    F = {ws: units, q: ws, ph: units.map(function () { return doc.createComment('sbqf'); }), i: 0};
    var box = doc.createElement('div');
    box.className = 'sbqf';
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-modal', 'true');
    box.innerHTML = '<div class="sbqf-bar"><button type="button" class="sbqf-x" data-sbqf="close" aria-label="Close practice">' + LEFT + '</button>' +
      '<span class="sbqf-t">MCQ practice' + (title ? ' · ' + title.replace(/[<&]/g, '') : '') + '</span>' +
      '<button type="button" class="sbqf-rst" data-sbqf="reset" title="Answer again" aria-label="Clear my answer and answer again">' + RST + '</button>' +
      '<span class="sbqf-n"></span></div><div class="sbqf-body"></div>' +
      '<div class="sbqf-nav"><button type="button" class="sbqf-prev" data-sbqf="prev">' + LEFT + '<span>Previous</span></button>' +
      '<button type="button" class="sbqf-next" data-sbqf="next"><span>Next Question</span>' + RIGHT + '</button></div>';
    doc.body.appendChild(box);
    doc.documentElement.classList.add('sbqf-lock');
    F.box = box;
    var go = doc.querySelector('.sbqf-go'); if (go) go.remove();
    show(0);
  }
  function putBack() {
    if (!F) return;
    F.ws.forEach(function (w, k) { var ph = F.ph[k]; if (ph.parentNode) ph.parentNode.replaceChild(w, ph); });
  }
  function show(i) {
    if (!F) return;
    i = Math.max(0, Math.min(F.ws.length - 1, i));
    var body = F.box.querySelector('.sbqf-body');
    var cur = F.ws[F.i], ph = F.ph[F.i];
    if (cur && ph.parentNode) ph.parentNode.replaceChild(cur, ph);   // the shown one goes home first
    F.i = i;
    var w = F.ws[i];
    w.parentNode.insertBefore(F.ph[i], w);
    body.appendChild(w);
    body.scrollTop = 0;
    F.box.querySelector('.sbqf-n').textContent = 'Q ' + (i + 1) + ' / ' + F.ws.length;
    F.box.querySelector('[data-sbqf="prev"]').disabled = i === 0;
    F.box.querySelector('[data-sbqf="next"]').disabled = i === F.ws.length - 1;
    sync();
  }
  function sync() {
    if (!F) return;
    var w = F.q[F.i];
    F.box.querySelector('.sbqf-rst').disabled = !(w && w.classList.contains('is-answered'));
  }
  function close() {
    if (!F) return;
    var body = F.box.querySelector('.sbqf-body'), w = F.ws[F.i];
    if (w && body.contains(w)) { var ph = F.ph[F.i]; if (ph.parentNode) ph.parentNode.replaceChild(w, ph); }
    putBack();
    F.box.remove();
    doc.documentElement.classList.remove('sbqf-lock');
    var back = w;
    F = null;
    queue();
    if (back && back.scrollIntoView) { try { back.scrollIntoView({block: 'center'}); } catch (e) { back.scrollIntoView(); } }
  }

  // ---- ↺: the widget's "Try again" also takes that answer back out of today's study counts ----
  function unlog(w) {
    if (!w || !w.classList.contains('is-answered')) return;
    var ok = !!w.querySelector(':scope > .sbq-alert.is-right');
    var L = window.SBStudyLog;
    try {
      if (L && L._data) {
        var d = L._data(), keys = Object.keys(d.days || {}).sort(), t = keys.length && d.days[keys[keys.length - 1]];
        // sb_mcq.js logs a first answer twice (SBStudyLog.answer and recordQuestionAnswer) and a later one once: take back the same number
        var times = (!w._sbqfUn && !w._sbqPass && !w.dataset.notrack && typeof window.recordQuestionAnswer === 'function') ? 2 : 1;
        w._sbqfUn = true;
        for (var k = 0; k < times && t && t.q > 0; k++) { t.q--; if (ok) { if (t.c > 0) t.c--; } else if (t.w > 0) t.w--; }
        if (t) L.addTime(1);   // addTime saves and tells the listeners
      }
      if (typeof window.updateHeaderStats === 'function') window.updateHeaderStats();
    } catch (e) { /* the counts are optional */ }
  }
  doc.addEventListener('click', function (e) {
    var r = e.target.closest && e.target.closest('.sbq-retry');
    if (r) { unlog(r.closest('.sbq')); setTimeout(sync, 0); }
  }, true);
  doc.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-sbqf], .sbqf-go');
    if (!b) { if (F && e.target.closest && e.target.closest('.sbqf .sbq')) setTimeout(sync, 0); return; }
    if (b.classList.contains('sbqf-go')) { e.preventDefault(); open(); return; }
    var a = b.getAttribute('data-sbqf');
    if (!F) return;
    if (a === 'close') close();
    else if (a === 'prev') show(F.i - 1);
    else if (a === 'next') show(F.i + 1);
    else if (a === 'reset') { var w = F.q[F.i], rb = w && w.querySelector('.sbq-retry'); if (rb) rb.click(); }
  });
  doc.addEventListener('change', function (e) { if (F && e.target.closest && e.target.closest('.sbqf')) setTimeout(sync, 50); }, true);
  doc.addEventListener('keydown', function (e) {
    if (!F) return;
    if (e.key === 'Escape') close();
    else if (e.key === 'ArrowRight' && !/^(INPUT|SELECT|TEXTAREA)$/.test(e.target.tagName)) show(F.i + 1);
    else if (e.key === 'ArrowLeft' && !/^(INPUT|SELECT|TEXTAREA)$/.test(e.target.tagName)) show(F.i - 1);
  });
  window.addEventListener('resize', function () { if (F && !narrow()) close(); else queue(); });
  if (window.MutationObserver) new MutationObserver(function (m) {
    for (var k = 0; k < m.length; k++) {
      var t = m[k].target, own = t.closest && t.closest('.sbqf, .sbqf-go');
      var onlyGo = m[k].type === 'childList' && [].concat([].slice.call(m[k].addedNodes), [].slice.call(m[k].removedNodes)).every(function (n) { return n.classList && n.classList.contains('sbqf-go'); });
      if (!own && !onlyGo) { queue(); return; }
    }
  }).observe(doc.documentElement, {childList: true, subtree: true, attributes: true, attributeFilter: ['class', 'hidden', 'style']});
  queue();
  window.SBQFocus = {open: open, close: close, place: place};
})();

/* ---------------------------------------------------------------------------------------------------------------------------------------------
 * Circular stats (Irfan, 2026-11-28): every figure in the test page's top row (the paper mix, Start Study, Today, Edit plan, 📜 / 🧠 / 📝 counts,
 * ✔ ✖ %, Restudy, Saved, Retake, and the Word Bank counts) is shown as a ring with its value inside and its label outside. Neighbouring labels
 * alternate below / above so two labels never run into each other. The page's own code keeps writing the plain chips (they stay buttons with
 * their data-act / data-plan); this only restyles what it wrote, so every click and update still works.
 * ------------------------------------------------------------------------------------------------------------------------------------------- */
(function () {
  'use strict';
  var doc = document;
  if (window.__sbRingStats) return;
  window.__sbRingStats = true;
  var NS = {ok: '#16a34a', no: '#dc2626', acc: '#2563eb', prog: '#2563eb', plan: '#f59e0b', run: '#16a34a', act: '#7c3aed', mix: '#0ea5e9'};
  function num(s) { return parseInt(String(s).replace(/,/g, ''), 10) || 0; }
  function pct(a, b) { return b > 0 ? Math.max(0, Math.min(100, Math.round(a * 100 / b))) : 0; }
  function esc(s) { return String(s).replace(/[&<>"]/g, function (c) { return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]; }); }
  function ring(value, label, p, col, up, icon) {
    return '<span class="sbrg-c' + (icon ? ' ic' : '') + '" style="--p:' + p + ';--c:' + col + '"><i>' + value + '</i></span><em class="sbrg-l' + (up ? ' up' : '') + '">' + esc(label) + '</em>';
  }
  // what a plain chip says -> {value, label, p, col}
  function read(chip) {
    var t = (chip.textContent || '').replace(/\s+/g, ' ').trim(), m;
    var cls = chip.className || '';
    if (/sbplan-run/.test(cls)) return {value: '▶', label: 'Start Study', p: 100, col: NS.run, icon: 1};
    if (/sbplan-new/.test(cls)) return {value: '🗓️', label: /Create/i.test(t) ? 'Create plan' : 'Edit plan', p: 100, col: NS.act, icon: 1};
    if (/sbplan-stat/.test(cls)) {
      if ((m = /Today\s+([\d,]+)\/([\d,]+)(.*)/.exec(t))) {
        var pend = /([\d,]+)\s*pending/.exec(m[3]);
        return {value: m[1] + '/' + m[2], label: 'Today' + (pend ? ' · ' + pend[1] + ' pending' : ''), p: pct(num(m[1]), num(m[2])), col: pend ? NS.plan : NS.run};
      }
      return {value: '📊', label: t.replace(/^📊\s*/, ''), p: 100, col: NS.plan, icon: 1};
    }
    if ((m = /^📜\s*([\d,]+)\/([\d,]+)/.exec(t))) return {value: m[1] + '/' + m[2], label: 'Paper', p: pct(num(m[1]), num(m[2])), col: NS.prog};
    if ((m = /^🧠\s*([\d,]+)(?:\/([\d,]+))?/.exec(t))) return {value: m[1] + (m[2] ? '/' + m[2] : ''), label: 'Course MCQs', p: pct(num(m[1]), num(m[2] || 0)), col: NS.prog};
    if ((m = /^📝\s*([\d,]+)\/([\d,]+)/.exec(t))) return {value: m[1] + '/' + m[2], label: 'Answered', p: pct(num(m[1]), num(m[2])), col: NS.prog};
    if ((m = /^✔\s*([\d,]+)/.exec(t))) return {value: m[1], label: 'Right', p: 100, col: NS.ok};
    if ((m = /^✖\s*([\d,]+)/.exec(t))) return {value: m[1], label: 'Wrong', p: 100, col: NS.no};
    if ((m = /^(\d+)%$/.exec(t))) return {value: m[1] + '%', label: 'Accuracy', p: num(m[1]), col: NS.acc};
    if ((m = /Restudy\s*\(([\d,]+)\)/.exec(t))) return {value: m[1], label: 'Restudy', p: 100, col: NS.no};
    if ((m = /Saved\s*\(([\d,]+)\)/.exec(t))) return {value: m[1], label: 'Saved', p: 100, col: NS.plan};
    if (/Retake/.test(t)) return {value: '↺', label: 'Retake', p: 100, col: NS.act, icon: 1};
    if ((m = /^✓\s*([\d,]+)\s*known/.exec(t))) return {value: m[1], label: 'Known', p: 100, col: NS.ok};
    if ((m = /^⭐\s*([\d,]+)\s*learnt/.exec(t))) return {value: m[1], label: 'Learnt', p: 100, col: NS.plan};
    if ((m = /^🏆\s*([\d,]+)\s*mastered/.exec(t))) return {value: m[1], label: 'Mastered', p: 100, col: NS.acc};
    return null;
  }
  function stats(host) {
    var chips = [].slice.call(host.querySelectorAll('.sbpp-stat')).filter(function (c) { return !c.hasAttribute('data-rg'); });
    if (!chips.length) return;
    // keep the alternation going across the whole row: count the circles already done before these ones
    var done = host.querySelectorAll('[data-rg]').length;
    chips.forEach(function (c) {
      var r = read(c);
      if (!r) { c.setAttribute('data-rg', '0'); return; }
      var up = (done + (host.getAttribute('data-rg-off') | 0)) % 2 === 1;
      c.setAttribute('data-rg', '1'); c.classList.add('sbrg'); c.classList.toggle('up', up);
      if (!c.getAttribute('title')) c.setAttribute('title', r.label);
      c.innerHTML = ring(esc(r.value), r.label, r.p, r.col, up, r.icon);
      done++;
    });
  }
  // the PST paper mix: "Eng 25% · Math 25% · Sci 20% · Pedagogy 10%" -> four circles, in the same alternating rhythm
  function mix(host) {
    [].slice.call(host.querySelectorAll('.sbpp-mix')).forEach(function (m) {
      if (m.hasAttribute('data-rg')) return;
      var bs = [].slice.call(m.querySelectorAll('b')), out = '';
      bs.forEach(function (b, i) {
        var w = /(\d+)\s*%/.exec((b.nextSibling && b.nextSibling.textContent) || '');
        var p = w ? num(w[1]) : 0, up = i % 2 === 1;
        out += '<span class="sbrg ro' + (up ? ' up' : '') + '" title="' + esc(b.textContent) + ' ' + p + '% of the practice questions">' + ring(p + '%', b.textContent, p, NS.mix, up) + '</span>';
      });
      if (!out) return;
      m.setAttribute('data-rg', '1'); m.classList.add('sbrg-mix'); m.innerHTML = out;
    });
  }
  var busy = false;
  function run() {
    busy = false;
    var s = doc.getElementById('sbppStats'), r = doc.getElementById('sbppRings');
    if (r) mix(r);
    if (s) stats(s);
    var ph = doc.getElementById('sbppPlanHost'); if (ph) stats(ph);   // the study plan's buttons live in their own section on the hub
  }
  function queue() { if (busy) return; busy = true; (window.requestAnimationFrame || setTimeout)(run); }
  if (window.MutationObserver) new MutationObserver(function (m) {
    for (var i = 0; i < m.length; i++) {
      var t = m[i].target;
      if (t.closest && t.closest('#sbppStats, #sbppRings, #sbppPlanHost')) { queue(); return; }
      var added = m[i].addedNodes;
      for (var k = 0; k < added.length; k++) if (added[k].querySelector && (added[k].id === 'sbppStats' || added[k].id === 'sbppPlanHost' || added[k].querySelector('#sbppStats, #sbppPlanHost'))) { queue(); return; }
    }
  }).observe(doc.documentElement, {childList: true, subtree: true});
  queue();
  // phones (2026-11-29, Irfan's image 2): the › at the end of the circles line scrolls it on; it hides at the end of the line
  function moreState(top) { var b = top && top.querySelector('.sbpp-more'); if (b) b.classList.toggle('end', top.scrollLeft + top.clientWidth >= top.scrollWidth - 4); }
  doc.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('.sbpp-more'); if (!b) return;
    var top = b.closest('.sbpp-top'); if (top) top.scrollBy({left: Math.max(120, top.clientWidth * 0.7), behavior: 'smooth'});
  });
  doc.addEventListener('scroll', function (e) { if (e.target && e.target.classList && e.target.classList.contains('sbpp-top')) moreState(e.target); }, true);
  window.addEventListener('resize', function () { moreState(doc.querySelector('.sbpp-head .sbpp-top')); });
})();
