/* Runs inside the SpaceBook web app in the Android WebView (injected after the page loads, safe to inject twice).
 * It is the only place that knows the web page's structure; the Kotlin side only talks to window.SBApp.
 *
 *   SBApp.open(classId, subjectId, call, startPage, tab)   open a chapter: openSubject() then the chapter's own button, then its tab ("Lessons" ...)
 *   SBApp.openPage(name)                              a web section: tests-preps | papers | create-test | assistant | study-plan | subjects | home | word-bank
 *   SBApp.openGrammar(lang)                           the Grammar Stats page on one language: en | ur | ps | ar
 *   SBApp.go(n) / next() / prev()                     one-page view; the chapter is one row of pages: next() at the end of a section (Lessons,
 *                                                     each part of Exercises, MCQs, Short / Long Questions ...) opens the next section, prev()
 *                                                     at its start the last page of the one before. The tab strips are hidden (reader_mobile.css).
 *   SBApp.openPart(t, s)                              jump to section t (its sub-part s); state().parts lists them for the Contents dialog
 *   SBApp.openAccount()                               the website's own "My account" dialog (details, password, download my data, delete my account)
 *   SBApp.setAuth(user, device, flags) / clearAuth()  hand the app's sign-in to the web page (cookie is shared already); flags = the owner's switches as the server published them
 *   SBApp.pageText()                                  text of the page on screen (for read aloud)
 *   SBApp.lessons()                                   the section's lessons as JSON [{p: page index, t: title, s: first line, l: printed page}] (Lessons view)
 *   SBApp.readingContext()                            the open book for Ask AI as JSON (class, subject, unit, page on screen, page texts)
 *   SBApp.openGames() / gamesBack() / closeGames()    the arcade (js/sb_arcade.js) made from the page on screen; it reports SBHost.onAction('gamesClosed') when it closes itself
 *   SBApp.state()                                     {ready, pages, page, tab, title, part, parts, first, last}
 *
 * Calls back into the app through window.SBHost (an Android JavascriptInterface; absent in a desktop browser):
 *   SBHost.onReady(), SBHost.onState(json), SBHost.onAction(name, json)
 */
(function () {
  'use strict';
  if (window.SBApp && window.SBApp.__v) return;

  var doc = document, html = doc.documentElement;
  html.classList.add('sbapp');
  var cfg = { paginate: true };
  var userPickAt = 0, keepToken = 0;
  var cur = 0, units = [], mode = '', lastKey = '', lastTab = '', dir = 24, pendingStart = -1, observer = null, timer = null, opening = 0, lastOpened = 0;

  function host(name, data) {
    try {
      if (window.SBHost && typeof window.SBHost[name] === 'function') {
        if (name === 'onAction') window.SBHost.onAction(data[0], data[1] || '');
        else window.SBHost[name](typeof data === 'string' ? data : JSON.stringify(data || {}));
      }
    } catch (e) { /* the page must never break because the app is not listening */ }
  }
  var $ = function (q, r) { return (r || doc).querySelector(q); };
  var $$ = function (q, r) { return Array.prototype.slice.call((r || doc).querySelectorAll(q)); };
  var wait = function (ms) { return new Promise(function (r) { setTimeout(r, ms); }); };
  async function until(fn, ms, step) {
    var end = Date.now() + (ms || 8000);
    for (;;) { var v = fn(); if (v) return v; if (Date.now() > end) return null; await wait(step || 80); }
  }

  // ---------- keep the page where the student is ----------
  // The website sizes its reader to the window and calls scrollTo(0, 0) from fitReaders() every time the page changes (a solution step
  // appears, an animation moves on ...). On the website the window does not scroll, so that is harmless; in the app the page IS the
  // scroller, so it threw the student back to the top at every step. Only that call is ignored; every other scroll works as before.
  var nativeScrollTo = window.scrollTo.bind(window);
  window.scrollTo = function () {
    var a = arguments;
    var toTop = (a.length >= 2 && +a[0] === 0 && +a[1] === 0) || (a.length === 1 && a[0] && typeof a[0] === 'object' && !+a[0].top && !+a[0].left);
    if (toTop) { var st = ''; try { st = String(new Error().stack || ''); } catch (e) { /* no stack */ } if (st.indexOf('fitReaders') >= 0) return; }
    return nativeScrollTo.apply(window, a);
  };
  // a solution step must not pull the page along when it appears
  var nativeIntoView = Element.prototype.scrollIntoView;
  Element.prototype.scrollIntoView = function () {
    if (this.classList && this.classList.contains('sbs-step')) return;
    return nativeIntoView.apply(this, arguments);
  };

  // ---------- speech: the page's speechSynthesis, spoken by the phone's own Android voices ----------
  // The website reads things aloud (the Animate Solution voice explaining each step, English or Urdu) with window.speechSynthesis.
  // A WebView often has no usable voices for that, so here it is replaced by a small stand-in that hands the text to Android's
  // text-to-speech (SBHost.speak) and reports the end back (window.SBSpeechDone), so the page's own code keeps working unchanged.
  (function speechShim() {
    if (!window.SBHost || typeof window.SBHost.speak !== 'function' || window.speechSynthesis && window.speechSynthesis.__sb) return;
    var seq = 0, live = {};
    var voices = [
      { name: 'English', lang: 'en-US', localService: true, default: true, voiceURI: 'sb-en' },
      { name: 'Urdu', lang: 'ur-PK', localService: true, default: false, voiceURI: 'sb-ur' },
    ];
    function size() { return Object.keys(live).length; }
    var synth = {
      __sb: true, paused: false, onvoiceschanged: null,
      get speaking() { return size() > 0; }, get pending() { return false; },
      getVoices: function () { return voices.slice(); },
      speak: function (u) {
        var id = String(++seq);
        live[id] = u;
        var lang = String((u.voice && u.voice.lang) || u.lang || 'en').slice(0, 2).toLowerCase();
        try { window.SBHost.speak(id, String(u.text || ''), lang, +u.rate || 1); } catch (e) { window.SBSpeechDone(id, false); }
      },
      cancel: function () { live = {}; try { window.SBHost.stopSpeech(''); } catch (e) { /* nothing is speaking */ } },
      pause: function () { }, resume: function () { },
      addEventListener: function () { }, removeEventListener: function () { },
    };
    window.SBSpeechDone = function (id, ok) {
      var u = live[id]; delete live[id];
      if (!u) return;
      var ev = { type: ok ? 'end' : 'error', utterance: u, charIndex: 0, elapsedTime: 0 };
      try { if (ok) { if (u.onend) u.onend(ev); } else if (u.onerror) u.onerror(ev); } catch (e) { /* a page handler failed; speech goes on */ }
    };
    // the page sets utterance.voice to one of the voices above, which the browser's own utterance would refuse: use a plain one
    function Utterance(text) { this.text = text == null ? '' : String(text); this.lang = ''; this.voice = null; this.rate = 1; this.pitch = 1; this.volume = 1; this.onend = null; this.onerror = null; this.onstart = null; }
    try { Object.defineProperty(window, 'SpeechSynthesisUtterance', { value: Utterance, configurable: true, writable: true }); } catch (e) { window.SpeechSynthesisUtterance = Utterance; }
    try { Object.defineProperty(window, 'speechSynthesis', { value: synth, configurable: true, writable: true }); } catch (e) { window.speechSynthesis = synth; }
  })();

  // ---------- where the readable content is ----------
  function root() {
    var cands = ['#subjTabContent', '#mathTabContent'].map(function (q) { return $(q); }).filter(Boolean);
    var found = cands.find(function (c) { return c.querySelector('.bk-page, .c12x-page, ' + CARD_SEL); }) || cands[0];
    if (found && (found.children.length > 0 || (found.textContent || '').trim().length > 0)) return found;
    if (!cfg.paginate) {
      var pc = $('#page-content');
      if (pc) return pc;
    }
    return cands[0] || null;
  }

  // a page card that carries nothing but its page label, its page number and perhaps a heading: its questions are read on the Exercises tab,
  // so it is not a page to turn to (Classes 1-11 worksheet pages)
  function blankPage(c) {
    if (!c.classList.contains('sb-pgcard')) return false;
    var body = c.querySelector(':scope > .math-accordion-body');
    if (!body) return false;
    var k = body.cloneNode(true);
    $$('.sb-pt, [class$="-tools"], [class*="-tools "], [class$="-help"], [class*="-help "], [aria-label="Source page"], .c1-pno, .bk-no, script, style', k).forEach(function (e) { e.remove(); });
    if (k.querySelector('img, svg, canvas, table, video, audio, iframe, input, textarea, select, .katex')) return false;
    $$('[role="heading"], h1, h2, h3, h4, h5, h6', k).forEach(function (e) { e.remove(); });
    return !(k.textContent || '').replace(/\s+/g, '').length;
  }

  function isElementBlank(el) {
    if (!el) return true;
    if (el.classList.contains('bk-blank')) return true;
    var k = el.cloneNode(true);
    $$('.sb-pt, [class$="-tools"], [class*="-tools "], [class$="-help"], [class*="-help "], [aria-label="Source page"], .c1-pno, .bk-no, script, style', k).forEach(function (e) { e.remove(); });
    if (k.querySelector('img, svg, canvas, table, video, audio, iframe, input, textarea, select, button, .katex, [data-formula], .c12x-q, .class12-question, .bk-ex-in, .sb-topic-head, .c12x-item, .math-accordion-card')) return false;
    var txt = (k.textContent || '').replace(/\s+/g, '').trim();
    return !txt.length;
  }

  function collectSheets(r) {
    if (!r) return [];
    var raw = $$('.bk-ex-sheet, .c12x-page', r);
    return raw.filter(function (s) {
      // Discard any element that is nested inside another matched sheet
      for (var i = 0; i < raw.length; i++) {
        if (raw[i] !== s && raw[i].contains(s)) return false;
      }
      if (isElementBlank(s)) return false;
      return true;
    });
  }

  // ---------- active tab and section helpers ----------
  function activeTab() {
    var b = $('.math-nav-tabs .active, .math-nav-tabs button.active, .topic-sub-tabs-bar .active, .bio-tab-btn.active, [data-tab].active, #subjTabsBar .active, #subjTabsBar button.active');
    if (b) {
      var d = b.getAttribute('data-tab') || b.getAttribute('data-subtab');
      if (d) return d;
      return (b.textContent || '').trim();
    }
    var st = (typeof state !== 'undefined' && state) || window.state;
    if (st) {
      if (st.activeMathTab) return st.activeMathTab;
      if (st.activeSubjTab) return st.activeSubjTab;
    }
    return '';
  }

  function isSloTab() {
    var tab = (activeTab() || '').toLowerCase();
    if (tab === 'slos' || tab === 'slo' || tab.indexOf('slo') >= 0 || tab.indexOf('mcq') >= 0 || tab.indexOf('board') >= 0) return true;
    var r = root();
    if (r && (r.querySelector('#mathSloContentArea, .class12-study-bank, .slo-accordion-card, .slo-sub-cat-content, .class12-question-list') || $('#mathSloContentArea, .class12-study-bank'))) return true;
    return false;
  }

  function isExerciseTab() {
    var tab = (activeTab() || '').toLowerCase();
    if (tab === 'exercises' || tab === 'exercise' || tab.indexOf('exercise') >= 0 || tab.indexOf('مشق') >= 0 || tab.indexOf('تمرین') >= 0) return true;
    var r = root();
    if (r && (r.querySelector('#mathExerciseContent, #mathProblemsList, .math-sub-tabs, .bk-ex-sheet') || $('#mathExerciseContent'))) return true;
    return false;
  }

  // The units shown one at a time. A printed-page view (.bk-page, the web's open-book exercise pages) wins;
  // otherwise each topic / page card of the tab (one topic / exercise / section) is a page, however deep the tab nests them.
  var blanks = [];
  var CARD_SEL = '.math-topic-card:not(.class12-question):not(.c12x-question-item):not(.universal-mcq-card):not([id^="subj-ex-mcq-"]):not([id^="subj-slo-mcq-"]):not([id^="math-mcq-"]):not([id^="math-prob-"]):not([id^="math12-study-"]):not(.math12-study-question):not(.class12-study-question):not([id^="class12-"]):not(.sbq), .para-card, .sb-pgcard';
  function collect() {
    var r = root();
    if (!r) return { mode: '', units: [] };

    // 1. SLOs & MCQs tab: show ALL MCQs, short questions, and long questions together in a single scrollable view (matching web parity).
    // Never paginate individual MCQs into 1-per-page (1/14).
    if (isSloTab()) {
      var allSloQuestions = $$(
        '.math-topic-card, .math12-study-question, .class12-question, .universal-mcq-card, [id^="math-mcq-"], [id^="math12-study-"], [id^="subj-slo-mcq-"], .math-accordion-body, .math12-worked-answer, .sbapp-hide',
        r
      );
      allSloQuestions.forEach(function (el) { el.classList.remove('sbapp-hide'); });
      return { mode: 'single', units: [r] };
    }

    // 2. Exercises tab:
    // If open-book exercise sheets exist (.bk-ex-sheet, .c12x-page) and there are multiple sheets, each sheet is a page unit.
    // If no multi-sheets exist (e.g. Math exercises #mathExerciseContent with #mathProblemsList), the entire exercise container
    // is a single open readable exercise unit so all questions remain visible together and never disappear.
    if (isExerciseTab()) {
      var sheets = collectSheets(r);
      if (sheets.length > 1) return { mode: 'sheets', units: sheets };
      if (sheets.length === 1) return { mode: 'single', units: sheets };
      var allExQuestions = $$(
        '#mathExerciseContent, #mathProblemsList, .math-sub-tabs, .math-topic-card, .math-accordion-card, [id^="math-prob-"], .bk-ex-in, .class12-question, .sbapp-hide',
        r
      );
      allExQuestions.forEach(function (el) { el.classList.remove('sbapp-hide'); });
      return { mode: 'single', units: [r] };
    }

    // 3. Open-book exercise sheets fallback
    var sheets = collectSheets(r);
    if (sheets.length) return { mode: 'sheets', units: sheets };
    var pages = $$('.bk-page:not(.bk-ex-in)', r).filter(function (p) {
      if (p.closest('.bk-ex-sheet, .c12x-page')) return false;
      return !isElementBlank(p);
    });
    if (pages.length) return { mode: 'book', units: pages };
    var nested = $$(CARD_SEL, r).filter(function (c) {
      var up = c.parentElement && c.parentElement.closest(CARD_SEL);
      if (up || c.closest('.bk-modal, .sb-tp, .sb-pt, dialog, #mathProblemsList, #mathExerciseContent, #mathSloContentArea, .class12-study-bank, .class12-question-list, .c12x-mcqs, .c12x-sheet, .c12x-page, .bk-ex-sheet')) return false;
      return (c.textContent || '').trim().length > 0;
    });
    // a page of the Lessons tab that holds only its page number (its exercise questions are read on the Exercises tab) is not a page to turn to
    var full = nested.filter(function (c) { return !blankPage(c); });
    if (full.length && full.length < nested.length) return { mode: 'cards', units: full, blanks: nested.filter(function (c) { return full.indexOf(c) < 0; }) };
    if (nested.length >= 1) return { mode: 'cards', units: nested };
    var cards = Array.prototype.filter.call(r.children, function (c) {
      return c.nodeType === 1 && (c.offsetParent !== null || c.classList.contains('sbapp-hide'));
    });
    cards = cards.filter(function (c) { return !/^(SCRIPT|STYLE)$/.test(c.tagName) && (c.textContent || '').trim().length > 0; });
    return { mode: cards.length >= 1 ? 'cards' : '', units: cards };
  }

  // the "Click any sentence ..." line the website puts above a lesson: the app teaches the gesture itself, so the line only takes room
  var HINT_RX = /click any sentence|point at a word|tap any sentence|کلک کریں|ماؤس رکھیں|ماوس رکھیں|کلیک|ټک وکړئ/i;
  function dressPage() {
    $$('[class$="-help"], [class*="-help "], .sh-help, .sh-bar').forEach(function (h) {
      if (!h.classList.contains('sbapp-hint') && h.children.length < 3 && HINT_RX.test((h.textContent || '').slice(0, 260))) h.classList.add('sbapp-hint');
    });
    // the "Textbook Lesson & Translations" heading and its description above the cards of a lesson (Classes 9-12) are the website's own chrome
    if (units.length) $$('h3[data-sbg]', root()).filter(function (h) { return !units.some(function (u) { return u.contains(h); }); }).forEach(function (h) {
      var e = h; while (e.parentElement && !e.parentElement.contains(units[0])) e = e.parentElement;
      // Statistics (Classes 11-12): the heading is the title of the question bank, whose cards are the later pages of the tab; hiding
      // the box would blank every page after the first, so only the heading goes
      if (!e.contains(units[0]) && units.some(function (u) { return e.contains(u); })) e = h;
      if (e !== units[0] && !e.contains(units[0]) && e.parentElement && !e.querySelector('input, select, textarea')) e.classList.add('sbapp-hint');
    });
    // the tab strip's sticky offset depends on whether a second strip (Lesson text / Videos ...) is under it
    var sub = $('#subjSubTabsBar button, .topic-sub-tabs-bar-fixed button');
    html.classList.toggle('sbapp-subbar', !!sub);
    // a page is read, not browsed: the closed topic headings inside it (Classes 9-12) are opened, so the page shows its text
    var u = units[cur];
    if (u) [u].concat($$('.sb-topic-closed', u)).forEach(function (c) { if (!c.classList.contains('sb-topic-closed')) return; var h = c.querySelector(':scope > .sb-topic-head'); if (h) h.click(); });
    // a tab that is one collapsed card (a short chapter, a lone exercise) is read open, not as a bare heading
    if (!units.length) {
      var lone = root() ? $$('.math-accordion-card', root()).filter(function (c) { return !c.closest('.bk-modal, .sb-tp, .sb-pt, dialog') && !(c.parentElement && c.parentElement.closest('.math-accordion-card')); }) : [];
      if (lone.length === 1) openCard(lone[0]);
    }
  }

  function openCard(card) {
    // a topic card is an accordion (or a <details>, like the book information of a Class 12 Mathematics chapter): show its body so the page reads like the book
    if (card.tagName === 'DETAILS' && !card.open) card.open = true;
    var body = card.querySelector && card.querySelector('.math-accordion-body');
    if (body && body.style.display !== 'block') {
      var h = card.querySelector('.math-acc-header');
      if (h) h.click(); else body.style.display = 'block';
    }
  }

  function show(n, fromDir) {
    if (!units.length) return;
    cur = Math.max(0, Math.min(units.length - 1, n));
    dir = fromDir || dir;
    html.style.setProperty('--sbapp-from', (dir > 0 ? 24 : -24) + 'px');
    // number-only page cards (not pages to turn to) must not stay on screen as stray bars with stacked badges under the page
    blanks.forEach(function (b) { b.classList.add('sbapp-hide'); });
    units.forEach(function (u, i) {
      u.classList.toggle('sbapp-hide', i !== cur);
      u.classList.toggle('sbapp-page-on', i === cur);
    });
    if (mode === 'cards') openCard(units[cur]);
    if (mode === 'sheets' && units[cur]) {
      var innerQuestions = units[cur].querySelectorAll('.bk-ex-in, .bk-page, .class12-question, .c12x-question-item, .universal-mcq-card, [id^="c12x-mcq-"], .math-topic-card, .c12x-category-card, .sbapp-hide, .c12x-page');
      innerQuestions.forEach(function (e) { e.classList.remove('sbapp-hide'); });
    }
    if (mode === 'single' && units[cur]) {
      var innerAll = units[cur].querySelectorAll('.sbapp-hide');
      innerAll.forEach(function (e) { e.classList.remove('sbapp-hide'); });
    }
    dressPage();
    nativeScrollTo(0, 0);
    report();
  }

  function titleOf() {
    if (mode === 'sheets' && units[cur]) {
      var band = units[cur].querySelector('.c12x-title, .c12x-band');
      if (band) {
        var bt = (band.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 120);
        if (bt) return bt;
      }
    }
    var h = $('.math-compact-header-bar') || $('#dash-title') || $('.c12x-band') || $('.bk-header') || $('.bk-page-head');
    if (h) {
      var t = (h.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 120);
      if (t) return t;
    }
    var st = (typeof state !== 'undefined' && state) || window.state;
    if (st && st.selectedSubject) {
      return String(st.selectedSubject);
    }
    return doc.title;
  }
  function isRtlMedium() {
    if (doc.dir === 'rtl' || html.dir === 'rtl') return true;
    if (doc.body && (doc.body.dir === 'rtl' || doc.body.getAttribute('dir') === 'rtl')) return true;
    var page = doc.querySelector('.bk-rtl, .c12x-rtl');
    if (page) return true;
    return false;
  }
  // ---------- sections: the chapter's tabs and their sub-tabs, read one after the other (same rules as the website's sb-pages.js) ----------
  var label = function (e) { return (e && e.textContent || '').replace(/\s+/g, ' ').trim(); };
  var cleanLabel = function (s) { return String(s || '').replace(/\(\d+\)\s*$/, '').replace(/^[^\p{L}\p{N}]+/u, '').trim(); };
  var isTool = function (s) { return /word\s*stats|الفاظ کے اعداد|الفاظ کا شمار|لغاتو شمېر|إحصاء/i.test(s); };   // a tool, not a reading part: listed, never turned to
  // the Board centre (js/sb_bise.js, the row's last tab since 2026-11-22) opens a page over the chapter, not a part of it: never turned to
  // Word Stats (.ws-subj-tab, js/word_stats.js) is not in the app's row (reader_mobile.css hides it: its word list cannot be read here)
  function tabButtons() { return $$('.math-nav-tabs button').filter(function (b) { return label(b) && !b.hasAttribute('data-bise') && !b.classList.contains('ws-subj-tab'); }); }
  // The row at the top of the pages fits a 360 px phone: long tabs get a short name the CSS shows in place of their text (the text
  // itself is kept, the bridge and the app find tabs by it). Phone test 2026-11-22: Board centre and Word Stats were off the screen.
  // The emoji and the place number in front ("📖 Lessons", "1. Lessons (6)") are left out; the count stays.
  var SHORT = [[/^Solved Exercises?\b\s*(\(\d+\))?.*$/i, function (m) { return 'Exercises' + (m[1] ? ' ' + m[1] : ''); }],
    [/^Board SLOs? Based\b.*?(\(\d+\))?\s*$/i, function (m) { return 'SLOs & Qs' + (m[1] ? ' ' + m[1] : ''); }]];
  function shortTabs() {
    $$('.math-nav-tabs > button').forEach(function (b) {
      var t = label(b), s = '';
      if (b.hasAttribute('data-bise') || b.classList.contains('ws-subj-tab') || !/^[\p{L}]/u.test(t.replace(/^[^\p{L}\p{N}]+/u, '').replace(/^\d+[.)]\s*/, ''))) s = '';
      else {
        s = t.replace(/^[^\p{L}\p{N}]+/u, '').replace(/^\d+[.)]\s*/, '');
        for (var i = 0; i < SHORT.length; i++) { var m = SHORT[i][0].exec(s); if (m) { s = SHORT[i][1](m); break; } }
        if (s === t) s = '';
      }
      if (s) { if (b.getAttribute('data-sbshort') !== s) b.setAttribute('data-sbshort', s); }
      else if (b.hasAttribute('data-sbshort')) b.removeAttribute('data-sbshort');
    });
  }
  function subButtons() {
    var r = root(); if (!r) return [];
    var out = [];
    // a strip inside one topic card (its own Lesson / Video switch, as in the maths readers) belongs to that page, not to the chapter
    $$('.category-sub-tabs-bar', r).concat($$('#subjSubTabsBar, .topic-sub-tabs-bar-fixed, .topic-sub-tabs-bar')).filter(function (bar) {
      return !bar.closest('.math-topic-card, .math-accordion-body, .para-card, .sb-pgcard, .bk-page');
    }).forEach(function (bar) {
      $$('button', bar).forEach(function (b) { if (label(b) && out.indexOf(b) < 0) out.push(b); });
    });
    return out;
  }
  function activeIn(list) { for (var i = 0; i < list.length; i++) if (list[i].classList.contains('active') || list[i].getAttribute('aria-selected') === 'true') return i; return list.length ? 0 : -1; }
  function where() { var t = tabButtons(), s = subButtons(); return { tabs: t, ti: activeIn(t), subs: s, si: activeIn(s) }; }
  // A tab the chapter has nothing for (a front-matter chapter has no SLOs, a Class 2 lesson may have no "Use of Language") makes the
  // page show another tab instead: it is remembered for the chapter and passed by, or Next would go round in a circle.
  var dead = {};
  function chapterSig() { return tabButtons().map(function (b) { return b.getAttribute('onclick') || label(b); }).join('|'); }
  function isDead(i) { return !!dead[chapterSig() + '#' + i]; }
  function readTab(from, d) { var t = tabButtons(); for (var i = from + d; i >= 0 && i < t.length; i += d) if (!isTool(label(t[i])) && !isDead(i)) return i; return -1; }
  function isFirst() { var w = where(); return cur <= 0 && (!w.subs.length || w.si <= 0) && readTab(w.ti, -1) < 0; }
  function isLast() { var w = where(); return cur >= units.length - 1 && (!w.subs.length || w.si >= w.subs.length - 1 || isTool(label(w.tabs[w.ti]))) && readTab(w.ti, 1) < 0; }
  var moving = false;
  // open section t (sub-part s, or 'last'); land on its first page, or its last when going back
  async function openPart(t, s, atEnd, from) {
    userPickAt = Date.now();          // the student turned to a part: a tab picked on the chapter list is not put back over it
    if (moving) return false;
    moving = true;
    try {
      var w = where();
      if (from === undefined) from = w.ti;
      if (t !== w.ti && w.tabs[t]) {
        w.tabs[t].click();
        await wait(150);
        await until(function () { var r = root(); return r && r.children.length && activeIn(tabButtons()) === t; }, 3000, 60);
        await wait(200);
        if (activeIn(tabButtons()) !== t) {
          dead[chapterSig() + '#' + t] = 1;
          moving = false;
          var t2 = readTab(t, atEnd ? -1 : 1);
          if (t2 >= 0 && t2 !== from) return await openPart(t2, atEnd ? 'last' : 0, atEnd, from);
          return await openPart(from, atEnd ? 0 : 'last', !atEnd, from);
        }
      }
      var subs = subButtons();
      if (subs.length && !isTool(label(tabButtons()[t]))) {
        var si = s === 'last' ? subs.length - 1 : (s || 0);
        if (subs[si] && activeIn(subs) !== si) { subs[si].click(); await wait(150); await until(function () { return activeIn(subButtons()) === si; }, 2000, 60); await wait(200); }
      }
    } finally { moving = false; }
    lastKey = ''; pendingStart = atEnd ? -2 : 0;
    refresh();
    return true;
  }
  function parts() {
    var w = where(), out = [];
    w.tabs.forEach(function (b, i) {
      var tool = isTool(label(b));
      out.push({ label: cleanLabel(label(b)), t: i, s: -1, on: i === w.ti && (!w.subs.length || tool), tool: tool || isDead(i) });
      if (i === w.ti && !tool) w.subs.forEach(function (sb, j) { out.push({ label: cleanLabel(label(sb)), t: i, s: j, on: j === w.si, tool: false }); });
    });
    return out;
  }
  function partName() {
    var w = where(), p = cleanLabel(label(w.tabs[w.ti]));
    if (w.subs.length && w.subs[w.si] && !isTool(p)) p += ' · ' + cleanLabel(label(w.subs[w.si]));
    return p;
  }

  function state() {
    return { ready: true, pages: units.length || 1, page: cur, tab: activeTab(), title: titleOf(), mode: mode || (cfg.paginate ? 'flow' : 'web'), rtl: isRtlMedium(),
      part: partName(), parts: parts(), first: isFirst(), last: isLast(), board: boardOn() };
  }

  // ---------- the BISE Board centre (Classes 9-12, js/sb_bise.js) ----------
  // The website opens it from the last tab of the chapter's tab row ("Board centre", Irfan 2026-11-22; it was a strip over the chapter).
  // The reader shows that row at the top of the pages, so a tap on it opens the Board centre here too; the reader's menu opens it as well:
  // the tab's own button when it is there (the same subject, tab and way back as on the web), otherwise SBBise.open for this book. Its "← Back" (and the phone's Back) returns to the chapter and tab
  // it was opened over, not to the website's subject page.
  var lastChapter = null, boardFrom = null;
  // the tab on screen: Maths books mark it with aria-selected only (no .active class)
  function onTab() { return $('.math-nav-tabs button.active') || $('.math-nav-tabs button[aria-selected="true"]:not([data-bise]):not(.ws-subj-tab)'); }
  function boardOn() { return !!$('#dashboard-body > .bise-root'); }
  async function openBoard(ms) {
    var at = lastChapter, on = onTab();
    var from = at ? { a: at, tab: on ? label(on) : '', page: cur } : null;
    var bc = await until(function () { return $('.math-nav-tabs [data-bise="open"], .bise-strip [data-bise="open"]'); }, ms || 3000, 100);
    if (at !== lastChapter) return false;                    // another chapter opened meanwhile
    if (bc) bc.click();
    else if (window.SBBise && typeof window.SBBise.open === 'function' && at && /^cls(9|10|11|12)$/.test(at[0])) {
      try { window.SBBise.open(at[1], 'pattern', null, { type: 'subject', classId: at[0], sid: at[1] }); } catch (e) { return false; }
    } else return false;
    boardFrom = from;
    return true;
  }
  // a tap on the row at the top of the pages chooses a tab: the tab picked on the chapter list is not put back over it
  window.addEventListener('click', function (e) {
    if (e.isTrusted && e.target && e.target.closest && e.target.closest('.math-nav-tabs button')) userPickAt = Date.now();
  }, true);
  // a tap on the Board centre tab: its Back (and the phone's Back) return to this chapter and tab
  window.addEventListener('click', function (e) {
    var t = e.target && e.target.closest && e.target.closest('.math-nav-tabs [data-bise="open"]');
    if (!t || !e.isTrusted || !lastChapter) return;
    var on = onTab();
    boardFrom = { a: lastChapter, tab: on ? label(on) : '', page: cur };
  }, true);
  window.addEventListener('click', function (e) {
    var t = e.target && e.target.closest && e.target.closest('[data-bise="close"]');
    if (!t || !boardFrom) return;
    e.preventDefault(); e.stopImmediatePropagation();
    api.boardBack();
  }, true);
  var lastSent = '';
  function report() {
    if (opening > 0 || moving) return;   // not while a section is opening: the footer would flash the tab the page passes through
    var s = JSON.stringify(state());
    if (s !== lastSent) { lastSent = s; host('onState', s); }
  }

  function refresh() {
    try { shortTabs(); } catch (e) { /* a label is only shortened */ }
    if (!cfg.paginate) { units = []; mode = ''; report(); return; }
    var c = collect();
    var tab = activeTab();
    var key = c.mode + '|' + c.units.length + '|' + tab + '|' + (root() ? root().id : '');
    // the cards of a lesson can be wrapped into page cards a moment after they were first drawn (a unit inside a closed wrapper is
    // hidden with it): the list is made again whenever it is no longer the list of the page
    var sameList = units.length === c.units.length && units.every(function (u, i) { return u === c.units[i]; });
    if (key === lastKey && units.length && sameList && units.every(function (u) { return doc.body.contains(u); })) return;
    // the tab or chapter changed (or the content was rebuilt): start again from the saved page or the first
    var changedTab = c.mode !== mode || tab !== lastTab;
    units.forEach(function (u) { u.classList.remove('sbapp-hide', 'sbapp-page-on'); });
    blanks.forEach(function (b) { b.classList.remove('sbapp-hide'); });
    blanks = c.blanks || [];
    lastKey = key; lastTab = tab; mode = c.mode; units = c.units;
    // -2: the last page (Previous came back from the next section)
    var start = pendingStart === -2 ? units.length - 1 : pendingStart >= 0 ? pendingStart : (changedTab ? 0 : cur);
    // a section still drawing has no pages yet: the wanted page waits for them
    if (units.length || c.mode === 'single') pendingStart = -1;
    if (units.length) show(start); else { cur = 0; dressPage(); report(); }
    setTimeout(dressPage, 350);
  }
  function schedule() { clearTimeout(timer); timer = setTimeout(refresh, 160); }

  function observe() {
    if (observer) return;
    var target = $('#dashboard-body') || $('#page-content') || doc.body;
    observer = new MutationObserver(function (muts) {
      // ignore our own class changes: only a rebuilt list of children matters
      for (var i = 0; i < muts.length; i++) if (muts[i].type === 'childList') { schedule(); return; }
    });
    observer.observe(target, { childList: true, subtree: true });
  }

  // ---------- swipe between pages ----------
  var sx = 0, sy = 0, st = 0, swipeOk = false;
  doc.addEventListener('touchstart', function (e) {
    if (e.touches.length !== 1) { swipeOk = false; return; }
    sx = e.touches[0].clientX; sy = e.touches[0].clientY; st = Date.now();
    var t = e.target;
    // not on things that scroll sideways or are being selected
    swipeOk = !(t.closest && t.closest('input, textarea, select, table, svg, canvas, .katex-display, .math-nav-tabs, .no-swipe, .sba'));
  }, { passive: true });
  doc.addEventListener('touchend', function (e) {
    if (!swipeOk || !cfg.paginate || units.length < 2) return;
    var t = e.changedTouches[0], dx = t.clientX - sx, dy = t.clientY - sy;
    var sel = window.getSelection && String(window.getSelection());
    if (sel) return;
    if (Date.now() - st < 700 && Math.abs(dx) > 70 && Math.abs(dy) < Math.abs(dx) * 0.5) {
      var rtl = doc.dir === 'rtl' || html.dir === 'rtl';
      if ((dx < 0) !== rtl) api.next(); else api.prev();
    }
  }, { passive: true });

  // ---------- public API ----------
  var api = {
    __v: 1,
    setMode: function (o) { cfg = Object.assign(cfg, o || {}); lastKey = ''; refresh(); },
    state: state,
    go: function (n) { userPickAt = Date.now(); show(n, n >= cur ? 24 : -24); },
    // the end of a section opens the next one; only the end of the last section is the end of the chapter
    next: function () {
      if (moving) return;
      userPickAt = Date.now();
      if (cur < units.length - 1) return show(cur + 1, 24);
      var w = where();
      if (w.subs.length && w.si < w.subs.length - 1 && !isTool(label(w.tabs[w.ti]))) { dir = 24; return openPart(w.ti, w.si + 1, false); }
      var t = readTab(w.ti, 1);
      if (t >= 0) { dir = 24; return openPart(t, 0, false); }
      host('onAction', ['end', '']);
    },
    prev: function () {
      if (moving) return;
      userPickAt = Date.now();
      if (cur > 0) return show(cur - 1, -24);
      var w = where();
      if (w.subs.length && w.si > 0 && !isTool(label(w.tabs[w.ti]))) { dir = -24; return openPart(w.ti, w.si - 1, true); }
      var t = readTab(w.ti, -1);
      if (t >= 0) { dir = -24; return openPart(t, 'last', true); }
      host('onAction', ['start', '']);
    },
    openPart: function (t, s) { return openPart(+t, s == null || s < 0 ? 0 : +s, false); },
    // the Lessons view (ui/reader/LessonsView.kt): one entry per heading of every page of the section on screen, with the page it is on
    // (the page's index in units, the same number go() takes), so a lesson card opens its own page. JSON: [{p, t, s, l}]
    lessons: function () {
      var HEADS = '.m6-h3,.m6-h4,.m6-example-t,.m6-exercise-t,.m6-box-t,[role="heading"],.math-acc-header,.para-card-header';
      var HINT = /click any sentence|point at a word|tap any sentence/i;
      var clean = function (t) { t = String(t || '').replace(/\uD83D\uDD0A/g, '').replace(/\s+/g, ' ').trim(); var e = t.split(/[\u0600-\u06FF]/)[0].replace(/[\s·—–-]+$/, '').trim(); return e.length > 1 ? e : t; };
      var out = [];
      units.forEach(function (u, i) {
        var wrap = u.closest ? u.closest('.bk-wrap') : null;
        var lab = (u.dataset && (u.dataset.label || u.dataset.key)) || (wrap && wrap.dataset.label) || String(i + 1);
        var hs = $$(HEADS, u).filter(function (h) { return !h.closest('.bk-unit-banner, .sb-pt, .sb-tp, .bk-head, .bk-modal') && !(h.classList && h.classList.contains('sbd-dup')) && !HINT.test(h.textContent || '') && clean(h.textContent).length > 1; });
        if (!hs.length) { var f = $$('p, li, .para-text-box', u).filter(function (x) { return clean(x.textContent).length > 3 && !HINT.test(x.textContent); })[0]; if (f) hs = [f]; }
        hs.slice(0, 5).forEach(function (h) {
          var nx = h.nextElementSibling, sub = nx && !(nx.matches && nx.matches(HEADS)) && !HINT.test(nx.textContent || '') ? clean(nx.textContent).slice(0, 140) : '';
          var t = clean(h.textContent).slice(0, 110);
          out.push({ p: i, t: t, s: sub === t ? '' : sub, l: String(lab) });
        });
      });
      return JSON.stringify(out);
    },
    pageText: function () {
      var u = units[cur] || root();
      return u ? (u.innerText || '').replace(/\n{3,}/g, '\n\n').trim() : '';
    },
    // the open book for Ask AI (js/sb_tutor.js readingFrom): class, subject, unit, the page on screen and the text of the chapter's pages, as JSON
    // ('null' outside a book). The app hands it to the Ask SpaceBook sheet, so "make 3 MCQs from this page" needs no class or subject.
    readingContext: function () {
      try { return JSON.stringify(window.SBTutor && SBTutor.readingFrom ? SBTutor.readingFrom(units[cur] || root() || null) : null); } catch (e) { return 'null'; }
    },
    // the arcade: fifteen games made from the text of the page on screen (the website's own js/sb_arcade.js, same coins as on the web)
    openGames: function () {
      if (!window.SBArcade) { host('onAction', ['error', 'Games did not load. Check your connection.']); return false; }
      try { window.SBArcade.open(units[cur] || root() || document.body); return true; } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
    },
    gamesBack: function () { if (window.SBArcade && window.SBArcade.current) window.SBArcade.back(); else host('onAction', ['gamesClosed', '']); },
    closeGames: function () { if (window.SBArcade) window.SBArcade.close(); },
    selectedText: function () { return String(window.getSelection ? window.getSelection() : '').trim(); },
    setTextZoom: function (pct) { html.style.fontSize = pct + '%'; },
    clickTab: function (label) {
      // the same whitespace as tabs() reports, so a label read from tabs() always finds its button
      userPickAt = Date.now();
      var want = String(label).replace(/\s+/g, ' ').trim();
      var b = $$('.math-nav-tabs button, .topic-sub-tabs-bar button').find(function (x) { return (x.textContent || '').replace(/\s+/g, ' ').indexOf(want) >= 0; });
      if (b) b.click();
      return !!b;
    },
    openBoard: function () { return openBoard(3000); },
    boardBack: function () {
      var f = boardFrom; boardFrom = null;
      if (!f) return false;
      // Phone test 2026-11-22 (P2c): Back came to the chapter on another tab and page 1. The chapter is drawn again under the Board
      // centre and its pages are counted again a moment later (cards, then the printed pages): the tab and the page the student
      // left are put back until they hold, for a few seconds, unless the student turns a page or picks a tab meanwhile.
      var bare = function (t) { return String(t || '').replace(/[^A-Za-z ]/g, '').replace(/\s+/g, ' ').trim(); };
      // (the tab's count "(13)" is written after the row is drawn, so the open alone did not know the tab and opened Lessons)
      return api.open(f.a[0], f.a[1], f.a[2], f.page, f.tab).then(async function (ok) {
        if (!ok) return ok;
        lastOpened = -1;                 // the open's "Select a Tab → Lessons" watcher stops: the tab is put back here
        var mine = lastChapter, pickedAt = userPickAt, end = Date.now() + 15000, cap = Date.now() + 60000, held = 0, clicks = 0, lastClick = 0;   // a phone counts the pages ~10 s late
        var blank = false;
        while ((Date.now() < end || (blank && Date.now() < cap)) && lastChapter === mine && userPickAt === pickedAt && !opening && !boardOn()) {
          await wait(200);
          if (moving) continue;
          var on = onTab();
          // the tab is chosen but its pages are not drawn ("Select a Tab to View Content": a click while the book's data was still
          // being read did nothing, Class 9 Physics on the phone): it is clicked again, at most once a second
          var ph = $('.math-tab-placeholder');
          blank = !!ph && /Select a Tab/i.test(ph.textContent || '') && !!ph.getClientRects().length;   // (the book's data can take most of a minute on a phone)
          if ((f.tab && (!on || bare(label(on)) !== bare(f.tab))) || (blank && on)) {
            held = 0;
            var tb = f.tab ? $$('.math-nav-tabs button').find(function (x) { return bare(label(x)) === bare(f.tab); }) : on;
            if (tb && clicks < 40 && Date.now() - lastClick > 1500) { clicks++; lastClick = Date.now(); pendingStart = f.page; tb.click(); await wait(250); refresh(); }
            continue;
          }
          if (f.page > 0 && cur !== f.page) { held = 0; if (units.length > f.page) { show(f.page, 0); report(); } continue; }   // pages still being counted: wait
          if (++held >= 5) break;
        }
        return ok;
      });
    },
    tabs: function () { return tabButtons().map(function (b) { return (b.textContent || '').replace(/\s+/g, ' ').trim(); }); },

    // Open a chapter exactly the way the website's own search does: openSubject, then the chapter's button.
    open: async function (classId, subjectId, call, startPage, tab) {
      var token = ++opening;
      var before = lastChapter;
      lastChapter = [classId, subjectId, call]; boardFrom = null;
      // an earlier open's "Select a Tab → Lessons" watcher (below) stops here: it clicked Lessons over the tab Back from the Board centre
      // was putting back (phone test 2026-11-22, P2c)
      lastOpened = token; keepToken++;
      // a Word Stats window left open (it is not in the app's row any more) never stays over the chapter
      try { if (window.SBWordStats && window.SBWordStats.closeExplorer) window.SBWordStats.closeExplorer(); } catch (e) { /* not loaded */ }
      // what this book runs is remembered on the phone (as the website does, js/sb_loading.js), so prepareSubject runs all of it ahead next time
      var lzBefore = window.SBLazy && window.SBLazy.logSize ? window.SBLazy.logSize() : 0;
      // every open reports its state at the end, also when it is the same as before: the page is recycled (WebPool), so opening the same
      // chapter again gives the same state, and without a fresh report the app's "Opening your book" never went (stuck at 97%, 2026-11-22)
      lastSent = '';
      lastKey = ''; units = []; cur = 0; pendingStart = startPage >= 0 ? startPage : 0;
      doc.documentElement.classList.add('sbapp-opening');
      // while this open is still at work the app hears so every 5 s: a big chapter on a slow phone (Maths 9 Unit 1) is drawn for longer than
      // the app's 40 s watch, which then said "No connection" with nothing wrong (2026-11-22). The app keeps waiting, up to its own limit.
      var beat = setInterval(function () { if (token !== opening) { clearInterval(beat); return; } host('onAction', ['opening', '']); }, 5000);
      try {
        var fn = await until(function () { return typeof window.openSubject === 'function'; }, 20000, 50);
        if (!fn || token !== opening) { host('onAction', ['error', 'The book did not load. Check your connection.']); return false; }
        var st = (typeof state !== 'undefined' && state) || window.state;
        var subjectAlreadyLoaded = st && st.selectedClass === classId && st.selectedSubject === subjectId && ($('#subjTabContent') || $('#mathTabContent'));
        var want = /selectSubjectChapter\(\s*'[^']*'\s*,\s*(\d+)/.exec(call || '') || /selectMathChapter\(\s*(\d+)/.exec(call || '');
        var stripChapter = function () {
          var b = $('.math-nav-tabs button'), m = b && /switchSubjectTab\([^,]*,[^,]*,\s*(\d+)/.exec(b.getAttribute('onclick') || '');
          return m ? +m[1] : -1;
        };
        // The same chapter again (Back, then the same chapter; or the chapter the unseen page already drew for the chapter list): this
        // recycled page (WebPool) still has it drawn, so it is not drawn again (that took 5-6 s of the website's own work on a phone, with
        // the loading bar up). Only the tab and page are set below. Anything else on the page (another chapter, the Board centre, a
        // "Select a Tab" placeholder, a chapter the page moved to by itself) is drawn the full way.
        // (not by the site's state: here `state` is this bridge's own function, so st.selectedClass is never set; the tab row's own call
        // names the book, chapter and class)
        var stripOf = function () { var b = $('.math-nav-tabs button'); return /switchSubjectTab\(\s*'([^']*)'[^,]*,[^,]*,\s*(\d+)\s*,\s*'([^']*)'/.exec(b && b.getAttribute('onclick') || ''); };
        var wantBook = /selectSubjectChapter\(\s*'([^']*)'\s*,\s*(\d+)\s*,\s*'([^']*)'/.exec(call || '');
        var so = stripOf();
        var sameChapter = !!(before && before[0] === classId && before[1] === subjectId && before[2] === call &&
          ($('#subjTabContent') || $('#mathTabContent')) && !boardOn() && !$('.math-tab-placeholder') &&
          (wantBook ? !!so && so[1] === wantBook[1] && so[2] === wantBook[2] && so[3] === wantBook[3] : (!want || stripChapter() === +want[1])) &&
          collect().units.length);
        if (sameChapter) { /* already on screen */ }
        else {
        // the app showed this open with no loading screen when it believed the chapter was still drawn here (SbWebView.shows): it is not, so
        // the app puts its "Opening your book" screen back up for the full open
        host('onAction', ['drawing', '']);
        if (!subjectAlreadyLoaded) {
          try { window.openSubject(classId, subjectId); } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
        }
        if (call) {
          var callInvoked = false;
          try {
            if (/^[A-Za-z_]+\([\w\s,'"\-.]*\)$/.test(call)) {
              (new Function(call))();
              callInvoked = true;
            }
          } catch (e) {
            console.warn('Direct call invocation failed', e);
          }
          if (!callInvoked) {
            var btn = await until(function () {
              return $$('[onclick]').find(function (e) { return e.getAttribute('onclick') === call; });
            }, 3000, 50);
            if (token !== opening) return false;
            if (btn) btn.click();
            else {
              try { (new Function(call))(); } catch (e) {}
            }
          }
        }
        if (want) {
          await until(function () { var c = stripChapter(); return c < 0 || c === +want[1]; }, 3000, 50);
          if (token !== opening) return false;
        }
        await until(function () { var c = collect(); return c.units.length || (root() && (root().children.length || (root().textContent || '').trim().length)); }, 3000, 50);
        }
        observe(); refresh();
        // a chapter can open on "Select a Tab to View Content" with no tab chosen (Tests Preps "View in book" did): open its 📖 Lessons tab,
        // or its first tab, so the chapter's pages show (Irfan, 2026-11-20)
        // the book's files may still be downloading (they are not inside the app any more): wait until the chapter is drawn, with or without a tab
        await until(function () { return $('.math-tab-placeholder') || collect().units.length; }, 90000, 100);
        if (token !== opening) return false;
        // the app's chapter list picks the tab by its place ("#0" Lessons, "#1" Exercises, "#2" SLOs & MCQs): every book names its tabs
        // its own way, so the place is turned into this chapter's own label here. "bise" opens the chapter and then its Board centre.
        var boardCentre = tab === 'bise';
        if (boardCentre) tab = '';
        // "=exercise": the tab of that id (data-tab): the tab the student last read in this book, carried to the next chapter
        if (/^=[\w-]+$/.test(tab || '')) {
          var tid = tab.slice(1);
          await until(function () { return $('.math-nav-tabs button[data-tab="' + tid + '"]') || tabButtons().length; }, 3000, 50);
          if (token !== opening) return false;
          var byId = $('.math-nav-tabs button[data-tab="' + tid + '"]');
          tab = byId ? label(byId) : '';
        }
        if (/^#\d+$/.test(tab || '')) {
          // the tab row is drawn again with the chapter: its buttons can be missing for a moment (the tab was lost, 2026-11-22)
          var readTabs = function () { return tabButtons().filter(function (b) { return !isTool(label(b)); }); };
          await until(function () { return readTabs().length; }, +tab.slice(1) > 0 ? 3000 : 1200, 50);   // a book with no tab row waits at most 1.2 s for #0
          if (+tab.slice(1) > 0 && readTabs().length && readTabs().length <= +tab.slice(1)) await until(function () { return readTabs().length > +tab.slice(1); }, 1500, 50);
          if (token !== opening) return false;
          var byPlace = tabButtons().filter(function (b) { return !isTool(label(b)); })[+tab.slice(1)];
          tab = byPlace ? label(byPlace) : '';
        }
        // the strip is drawn once the Board's data is read (a slow book draws it seconds later): wait for it, or open the Board centre directly
        if (boardCentre) setTimeout(function () { if (token === opening || !opening) openBoard(15000); }, 0);
        var tabClean = function (t) { return String(t || '').replace(/[^A-Za-z0-9 _-]/g, '').trim(); };
        var tabKnown = !!tab && $$('.math-nav-tabs button, .topic-sub-tabs-bar button').some(function (x) { return tabClean(x.textContent) === tabClean(tab); });
        if ((!tab || !tabKnown) && token === opening) {
          var ph = $('.math-tab-placeholder');
          if (ph && /Select a Tab/i.test(ph.textContent || '')) {
            var lt = $('.math-nav-tabs [data-tab="lesson"]') || $('.math-nav-tabs button');
            if (lt) {
              // a click while the book's data is still being read does nothing: click again until the chapter's pages show (at most 90 s)
              for (var tries = 0; tries < 60 && token === opening; tries++) {
                var b2 = $('.math-nav-tabs [data-tab="lesson"]') || $('.math-nav-tabs button');
                if (b2) b2.click();
                await until(function () { return collect().units.length || !$('.math-tab-placeholder'); }, 1500, 50);
                if (collect().units.length || !$('.math-tab-placeholder')) break;
              }
              refresh();
            }
          }
          // the book's data can arrive after this and draw the chapter again with no tab chosen: for 30 s, open the Lessons tab again
          // whenever "Select a Tab" comes back (at most 5 times; a tap of the reader's own tabs is never undone, it chooses a tab)
          if (token === opening && doc.body && window.MutationObserver) {
            var mine = token, clicks = 0;
            var mo = new MutationObserver(function () {
              if (mine !== lastOpened || clicks >= 5) { mo.disconnect(); return; }
              var p2 = $('.math-tab-placeholder');
              if (p2 && /Select a Tab/i.test(p2.textContent || '') && !$('.math-nav-tabs button.active')) {
                var b3 = $('.math-nav-tabs [data-tab="lesson"]') || $('.math-nav-tabs button');
                if (b3) { clicks++; b3.click(); }
              }
            });
            lastOpened = mine;
            mo.observe(doc.body, { childList: true, subtree: true });
            setTimeout(function () { mo.disconnect(); }, 30000);
          }
        }
        // a saved place also names the tab (Lessons, Exercises ...): the same words the website stores, without the emoji
        var clean = function (t) { return String(t || '').replace(/[^A-Za-z0-9 _-]/g, '').trim(); };
        if (tab && clean(activeTab()) !== clean(tab)) {
          var tb = $$('.math-nav-tabs button, .topic-sub-tabs-bar button').find(function (x) { return clean(x.textContent) === clean(tab); });
          if (tb && token === opening) {
            pendingStart = startPage >= 0 ? startPage : 0;
            tb.click();
            await wait(100);
            await until(function () { return collect().units.length; }, 2000, 50);
            refresh();
          }
        }
        // the chapter can finish drawing after this (a book still reading its data, or one that draws its first tab a moment later,
        // cls9-phy / cls9-math 2026-11-22): for 8 s the tab picked on the app's chapter list is put back when the page turned to
        // another one by itself; never once the student turns to a part, and never over a newer chapter open
        var plain = function (t) { return clean(t).replace(/[0-9]/g, '').replace(/\s+/g, ' ').trim(); };
        if (tab && token === opening && $$('.math-nav-tabs button').some(function (x) { return plain(x.textContent) === plain(tab); })) {
          var keepMine = ++keepToken, pickedAt = userPickAt, fixes = 0, keepEnd = Date.now() + 8000;
          (async function () {
            while (Date.now() < keepEnd && keepMine === keepToken && userPickAt === pickedAt && fixes < 4) {
              await wait(250);
              if (keepMine !== keepToken || userPickAt !== pickedAt) return;
              var on = $('.math-nav-tabs button.active');
              if (!on || plain(on.textContent) === plain(tab)) continue;
              var back = $$('.math-nav-tabs button').find(function (x) { return plain(x.textContent) === plain(tab); });
              if (!back) return;
              fixes++; pendingStart = 0; back.click();
              await wait(150); refresh();
            }
          })();
        }
        return true;
      } finally {
        clearInterval(beat);
        try { if (window.SBLazy && window.SBLazy.remember) window.SBLazy.remember(classId, subjectId, lzBefore); } catch (e) { /* private storage off */ }
        if (token === opening) opening = 0;
        doc.documentElement.classList.remove('sbapp-opening');
        refresh();
        report();
      }
    },
    // The app's chapter list shows, in its title card, the same strips the website puts over a chapter: the Board line (BISE,
    // weightage, MCQ / short / long, SLOs, Board centre) and the chapter's tabs with their counts (1. Lessons (6) ...). The chapter is drawn
    // on this (warm, unseen) page exactly as the reader draws it, the strips are read off it and sent as ("chapterInfo", json). A real
    // chapter open that starts meanwhile wins: nothing is sent then.
    chapterInfo: async function (classId, subjectId, call) {
      var ok = await api.open(classId, subjectId, call, 0, '');
      if (!ok || opening) return false;
      await until(function () { return tabButtons().length; }, 9000, 100);   // Maths books draw slowly
      await wait(600);                                   // the tab counts are written a moment after the chapter is drawn
      if (opening) return false;
      var bare = function (t) { return String(t || '').replace(/[▾▸]/g, '').replace(/^[^\p{L}\p{N}]+/u, '').replace(/\s+/g, ' ').trim(); };
      var tabs = tabButtons().filter(function (b) { return !isTool(label(b)); }).map(function (b) { return bare(label(b)); });
      var info = [];
      var strip = $('.bise-strip');
      if (strip) $$('.bise-strip-b, .bise-strip-f, .bise-strip-btn', strip).forEach(function (e) { var t = bare(label(e)); if (t) info.push(t); });
      host('onAction', ['chapterInfo', JSON.stringify({ key: classId + '|' + subjectId + '|' + call, tabs: tabs, info: info })]);
      return true;
    },
    // The chapter list of a book is on screen (the app draws it): read and run the book's data files now, as the website does when a book is
    // tapped (js/sb_prefetch.js downloads them, openSubject runs them), so the chapter tap only has to draw the chapter. Nothing is drawn and
    // nothing is reported here. A chapter that starts opening meanwhile runs whatever is left itself.
    prepareSubject: async function (classId, subjectId) {
      var lz = window.SBLazy;
      if (!lz || !lz.filesFor || !lz.prepare || !lz.manifest) return false;
      var files = lz.filesFor(classId, subjectId);
      if (!files.length) return true;
      try { await lz.prepare(files); } catch (e) { /* the chapter's own synchronous load tries again */ }
      var byFile = {};
      (lz.manifest.files || []).forEach(function (f) { byFile[f.src] = f; });
      for (var i = 0; i < files.length; i++) {
        if (opening) return true;
        var f = byFile[files[i]];
        if (!f || lz.isLoaded(f.src)) continue;
        try {
          var box = Object.keys(f.keys || {})[0];
          if (box && f.keys[box].length) void window[box][f.keys[box][0]];                         // a book in CLSn_BOOKS: reading it runs its file
          else if (f.stubs && f.stubs.length && window[f.stubs[0].name]) void window[f.stubs[0].name].length;   // a stand-in global: the same
        } catch (e) { /* a file that fails here fails again, with its message, when the chapter opens */ }
        await wait(0);
      }
      return true;
    },
    openPage: async function (name) {
      // Tests Preps' Word Bank tab (2026-11-22): the website's Word Bank page (js/sb_word_bank.js) has no menu entry of its own; it is drawn
      // where a section is drawn, after the Study Plan section has set the page up
      if (name === 'word-bank') {
        if (!(await api.openPage('study-plan'))) return false;
        var wb = await until(function () { return window.SBWordBank && typeof window.SBWordBank.page === 'function'; }, 20000, 100);
        if (!wb) { host('onAction', ['error', 'The Word Bank did not load.']); return false; }
        try { window.SBWordBank.page(); } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
        host('onAction', ['pageShown', name]);
        return true;
      }
      lastKey = ''; units = []; opening++; lastSent = '';
      var link = await until(function () { return $('.nav-link[data-page="' + name + '"]'); }, 20000, 100);
      if (!link) { host('onAction', ['error', 'This section did not load.']); return false; }
      link.click();
      observe();
      await wait(300);
      refresh();
      // a section with no book pages (Ask SpaceBook, Study Plan, Create Test ...) never reports pages: tell the app it is on screen
      host('onAction', ['pageShown', name]);
      return true;
    },

    // Home sends the student straight to one test (PST, CT, SST ...) on one of its tabs: practice | mock | mistakes | history | stats
    openTestPrep: async function (trackId, tab) {
      var ok = await api.openPage('tests-preps');
      if (!ok) return false;
      var tp = await until(function () { return window.SBTestPrep && typeof window.SBTestPrep.open === 'function'; }, 20000, 100);
      if (!tp) { host('onAction', ['error', 'Tests Preps did not load.']); return false; }
      try { await window.SBTestPrep.open(trackId); if (tab && tab !== 'practice') window.SBTestPrep.tab(tab); } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
      return true;
    },

    // ... or straight to one study plan
    openPlan: async function (planId) {
      var ok = await api.openPage('study-plan');
      if (!ok) return false;
      var btn = await until(function () { return $('.spx-card[data-id="' + planId + '"] [data-act="open"]'); }, 15000, 120);
      if (btn) btn.click();
      return !!btn;
    },

    // ... or deletes one (Home asked the student first). The website's own removePlan does it, so a signed-in student's deletion
    // also reaches the account and the plan does not come back with the next sync. Reports ("done", text) when finished.
    deletePlan: async function (planId) {
      if (!(await api.openPage('study-plan'))) return false;
      var sp = await until(function () { return window.SBStudyPlan && typeof window.SBStudyPlan.removePlan === 'function'; }, 20000, 100);
      if (!sp) { host('onAction', ['error', 'Study plans did not load.']); return false; }
      var syncs = false;
      try { syncs = !!(window.SBSync && window.SBSync.isEnabled && window.SBSync.isEnabled()); } catch (e) { /* sync not loaded */ }
      if (syncs) await wait(1500);                       // the sign-in reaches the page a moment after it loads; a deletion before that stays on this phone only
      var find = function () { return window.SBStudyPlan.plans().find(function (p) { return p.id === planId; }); };
      var stored = function () {
        try { return (JSON.parse(localStorage.getItem('sb_study_plans_v1') || '[]') || []).some(function (p) { return p && p.id === planId; }); } catch (e) { return false; }
      };
      // the page reads its plans from storage as it starts, so a plan that is stored is found at once; give it a moment, never a long wait
      var plan = find() || (stored() ? await until(find, 2500, 150) : null);
      if (!plan && stored()) { host('onAction', ['error', 'That plan could not be deleted. Open it in Study Plan and use its delete button.']); return false; }
      if (plan) {
        try { window.SBStudyPlan.removePlan(plan); } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
        if (syncs) await wait(1500);                     // time for the deletion to be written to the sync outbox
      }
      host('onAction', ['done', plan ? 'Plan deleted' : 'That plan was already gone']);
      return true;
    },

    // Home's My Vocabulary sets the student's word marks back to zero (Home asked the student first). The website's own SBWordStats.resetWords
    // clears the stored record and the synced "word" items, so a signed-in student's marks do not come back with the next sync.
    // Reports ("done", text) when finished.
    resetWords: async function () {
      var w = await until(function () { return window.SBWordStats && typeof window.SBWordStats.resetWords === 'function'; }, 20000, 100);
      if (!w) { host('onAction', ['error', 'The vocabulary did not load.']); return false; }
      // the marks are kept under the student's own id: let the page learn who is signed in (the session cookie the app shares with it) before clearing
      await until(function () { return window.SpaceBookAuth && window.SpaceBookAuth.user; }, 2500, 100);
      var syncs = false;
      try { syncs = !!(window.SBSync && window.SBSync.isEnabled && window.SBSync.isEnabled()); } catch (e) { /* sync not loaded */ }
      if (syncs) await wait(1500);                       // the sign-in reaches the page a moment after it loads; clearing before that would stay on this phone only
      var n = 0;
      try { n = await window.SBWordStats.resetWords({ ask: false }); } catch (e) { host('onAction', ['error', String(e && e.message || e)]); return false; }
      if (syncs) await wait(1500);                       // time for the deletions to be written to the sync outbox
      host('onAction', ['done', n ? 'Vocabulary reset' : 'There was nothing to reset']);
      return true;
    },

    // Home's Project Stats sends the student to the website's Grammar Stats page on one language (en | ur | ps | ar)
    openGrammar: async function (lang) {
      if (!(await api.openPage('grammar-stats'))) return false;
      var g = await until(function () { return window.SBGrammar && typeof window.SBGrammar.open === 'function'; }, 20000, 100);
      if (!g) { host('onAction', ['error', 'Grammar Stats did not load.']); return false; }
      window.SBGrammar.open(lang || 'en');
      return true;
    },

    // The website's own account dialog (js/auth.js): the same details, password change, data download and deletion as on the web.
    openAccount: async function () {
      var auth = await until(function () { return window.SpaceBookAuth && window.SpaceBookAuth.openAccount; }, 20000, 100);
      if (!auth) { host('onAction', ['error', 'The account page did not load.']); return false; }
      // the page learns who is signed in from the session cookie the app shares with it: wait a moment for that answer
      await until(function () { return window.SpaceBookAuth.user; }, 6000, 100);
      if (!window.SpaceBookAuth.user) { host('onAction', ['auth', '']); return false; }
      window.SpaceBookAuth.openAccount();
      return true;
    },

    // The plans: js/sb_billing.js of the app hands this to the app's own Google Play plans screen (ui/plans).
    // cls / subject (optional) say which chapter was reached, so that class or subject is already chosen.
    openPlans: async function (cls, subject) {
      var b = await until(function () { return window.SBBilling && window.SBBilling.open; }, 20000, 100);
      if (!b) { host('onAction', ['error', 'The plans did not load.']); return false; }
      window.SBBilling.open({ why: cls || subject ? 'chapter' : '', cls: cls || '', subject: subject || '' });
      return true;
    },
    // "My plans": handed to the app's own plans screen as well (js/sb_billing.js of the app)
    openMyPlans: async function () {
      var b = await until(function () { return window.SBBilling && window.SBBilling.openAccount; }, 20000, 100);
      if (!b) { host('onAction', ['error', 'The plans did not load.']); return false; }
      window.SBBilling.openAccount();
      return true;
    },

    // The app signed in (or out): tell the page so rewards, plans and tests sync to the same account.
    setAuth: async function (user, device, flags) {
      // The page follows the owner's one switch (api/lib/flags.php), exactly as the website does: this does not switch sync on by itself.
      var sync = await until(function () { return window.SBSync; }, 15000, 150);
      try { if (sync && sync.setServerFlags && flags) sync.setServerFlags(flags); } catch (e) { /* storage blocked */ }
      try { if (sync && sync.setDevice && user && device) await sync.setDevice(user.id, device); } catch (e) { /* falls back to the cookie */ }
      doc.dispatchEvent(new CustomEvent('spacebook:auth', { detail: { user: user || null } }));
    },
    clearAuth: function () { doc.dispatchEvent(new CustomEvent('spacebook:auth', { detail: { user: null } })); },
  };
  window.SBApp = api;
  // XP and streak: every answer the website logs in the study record (SBStudyLog.answer, called from sb_mcq, app.js, sb_study_run, sb_mastery,
  // sb_bise_sheet) is told to the app once. sb_mcq logs a first answer twice in the same moment (SBStudyLog.answer, then recordQuestionAnswer):
  // the same result twice within 40 ms is one answer.
  (function () {
    var last = {ok: null, t: 0};
    function hook() {
      var L = window.SBStudyLog;
      if (!L || typeof L.answer !== 'function') return false;
      if (L.__sbXp) return true;
      var orig = L.answer;
      L.answer = function (ok) {
        var r = orig.apply(this, arguments);
        if (ok === true || ok === false) {
          var now = Date.now();
          if (!(last.ok === ok && now - last.t < 40)) host('onAction', ['answer', ok ? '1' : '0']);
          last = {ok: ok, t: now};
        }
        return r;
      };
      L.__sbXp = true;
      return true;
    }
    if (!hook()) { var tries = 0, iv = setInterval(function () { if (hook() || ++tries > 60) clearInterval(iv); }, 500); }
  })();
  // the plans window was closed by the person: the app screen that held it goes back
  doc.addEventListener('sbbilling:close', function () { host('onAction', ['plansClosed', '']); });
  // a chapter file (content/ch/...) could not be read (not on the phone and not on the website): the page carries on with that part
  // empty, so the app says so instead of showing a silently empty page (ReaderScreen decides whether it is the opened chapter's file)
  window.addEventListener('sb:chapter-missing', function (e) {
    var src = String((e && e.detail && e.detail.src) || '');
    if (src) host('onAction', ['chapterMissing', src]);
  });

  // a file the page wants the student to keep (the data download): a blob link cannot be saved in a WebView, so the phone's share sheet gets it
  window.SBDownload = function (name, mime, text) { host('onAction', ['saveFile', JSON.stringify({ name: String(name), mime: String(mime), text: String(text) })]); };
  // the account was deleted (or the session ended) inside the page: the app signs out too
  var hadUser = false;
  doc.addEventListener('spacebook:auth', function (e) {
    var u = e.detail && e.detail.user;
    if (u) hadUser = true;
    else if (hadUser) { hadUser = false; host('onAction', ['signedOut', '']); }
  });

  // ---------- meanings: tap a sentence, hold a word ----------
  // Both open a native pop-up in the app (with speaker buttons). The listeners sit on `window` in the capture phase, so they run
  // before every handler the website registered: the page is never re-rendered, never jumps, and no drawer opens inside the page.
  var ORDER = ['en', 'ur', 'ps', 'ar'];
  var SPLIT = /(?<=[.!?؟۔])\s+(?=\S)/;
  var norm = function (x) { return String(x == null ? '' : x).replace(/\s+/g, ' ').trim(); };
  var seq = 0;
  var T = function () { return window.SBTranslate; };
  // each book family names its classes with its own prefix (m5-s, m6-s, c1-s ...): match by the ending
  var SENT_RX = /(?:^|\s)[a-z]+\d*-s(?:\s|$)/, TR_RX = /(?:^|\s)[a-z]+\d*-tr(?:\s|$)/;
  function sentenceElOf(t) {
    for (var e = t; e && e !== doc.body; e = e.parentElement) {
      if (e.classList && (e.classList.contains('lesson-sentence') || e.classList.contains('sb-tri-target'))) return e;
      if (e.nodeType === 1 && typeof e.className === 'string' && SENT_RX.test(e.className) && e.hasAttribute('onclick')) return e;
    }
    return null;
  }
  function detect(text) {
    try { if (T() && T().detectLang) return T().detectLang(text).lang; } catch (e) { /* fall through */ }
    return /[؀-ۿ]/.test(text) && !/[A-Za-z]/.test(text) ? 'ur' : 'en';
  }
  function ownText(el) {
    var c = el.cloneNode(true);
    $$('.sb-tri-drawer, [id^="sent-trans-"], .m6-tr, button, script, style, .katex-mathml, .sb-solve, .sb-ans', c).forEach(function (n) { n.remove(); });
    return norm(c.textContent);
  }
  function plain(v) {            // a translation may be {html} (maths): keep the words
    if (v && typeof v === 'object' && v.html) { var d = doc.createElement('div'); d.innerHTML = v.html; return norm(d.textContent); }
    return typeof v === 'string' ? norm(v) : '';
  }
  // the website's "translation available" placeholders are not translations
  var PLACEHOLDER = /^(اردو ترجمہ دستیاب ہے۔|د پښتو ژباړه شتون لري\.)$/;
  var clean = function (v) { v = plain(v); return v && !PLACEHOLDER.test(v) ? v : ''; };

  // elements and selectors for mathematical formulas and equations (KaTeX, MathJax, math tags, matrices)
  var MATH_SEL = '.katex, .katex-display, .katex-html, .katex-mathml, math, annotation, [data-formula], .math-source-matrix, .math-source-determinant, [class*="formula"], [class*="equation"], .math-book-body, .math-box';
  var IGNORE_MEANING_SEL = 'svg, img, canvas, table, figure, picture, [role="img"], [role="figure"], [role="graphics-document"], .katex, .katex-display, .katex-html, .katex-mathml, math, annotation, [data-formula], [data-diagram], [data-equation], [data-tex], .math-source-matrix, .math-source-determinant, [class*="formula" i], [class*="equation" i], [class*="diagram" i], [class*="tree" i], [class*="figure" i], [class*="chart" i], [class*="graph" i], .tree-diagram, .class12-answer-figure, .math-book-body, .math-box, .sbd-run, .bk-foot, pre, code';

  function isIgnoredForMeaning(el) {
    if (!el) return false;
    if (el.nodeType === 3) el = el.parentElement;
    if (!el) return false;
    if (el.ownerSVGElement || (typeof SVGElement !== 'undefined' && el instanceof SVGElement)) return true;
    if (el.closest && el.closest(IGNORE_MEANING_SEL)) return true;
    for (var p = el; p && p !== doc.body; p = p.parentElement) {
      if (/^(SVG|CANVAS|IMG|TABLE|FIGURE|PICTURE|MATH|PRE|CODE)$/i.test(p.tagName)) return true;
      var cls = typeof p.className === 'string' ? p.className.toLowerCase() : '';
      if (/diagram|tree|equation|formula|figure|chart|graph|matrix|determinant|katex|calc-steps|svg/i.test(cls)) return true;
      var role = p.getAttribute('role') || '';
      if (/img|figure|graphics/i.test(role)) return true;
      if (p.hasAttribute('data-diagram') || p.hasAttribute('data-formula') || p.hasAttribute('data-equation') || p.hasAttribute('data-tex')) return true;
    }
    // Content-based check for math formulas / equations (e.g. F = kqq0 / r^2)
    var txt = (el.innerText || el.textContent || '').trim();
    if (txt && (txt.includes('=') || /[≈≠≤≥∑∫√^±÷×_\\]/.test(txt) || /[\u0370-\u03ff\u2100-\u214f\u2200-\u22ff\u2070-\u209f\u00b2\u00b3\u00b9]/.test(txt)) && txt.length <= 80) return true;
    return false;
  }

  function caretAt(x, y) {
    var node, off;
    if (doc.caretRangeFromPoint) { var r = doc.caretRangeFromPoint(x, y); if (!r) return null; node = r.startContainer; off = r.startOffset; }
    else if (doc.caretPositionFromPoint) { var p = doc.caretPositionFromPoint(x, y); if (!p) return null; node = p.offsetNode; off = p.offset; }
    else return null;
    if (!node || node.nodeType !== 3) return null;
    if (isIgnoredForMeaning(node.parentElement)) return null;
    return { node: node, off: off };
  }
  // the word under a finger (letters, apostrophes and hyphens), or null when the finger is not really on a word
  var WORD_CH = /[\p{L}\p{M}'’-]/u;
  function wordAt(x, y) {
    var c = caretAt(x, y); if (!c) return null;
    var owner = c.node.parentElement; if (!owner || owner.closest('input, textarea, select, script, style, .ut-root, .sbd-run, .bk-foot') || isIgnoredForMeaning(owner)) return null;
    var t = c.node.data, a = c.off, b = c.off;
    while (a > 0 && WORD_CH.test(t[a - 1])) a--;
    while (b < t.length && WORD_CH.test(t[b])) b++;
    var word = t.slice(a, b).replace(/^['’-]+|['’-]+$/g, '');
    if (!word || !/\p{L}/u.test(word)) return null;
    var range = doc.createRange(); range.setStart(c.node, a); range.setEnd(c.node, b);
    var rc = range.getBoundingClientRect();
    if (!rc || x < rc.left - 6 || x > rc.right + 6 || y < rc.top - 6 || y > rc.bottom + 6) return null;
    return { word: word, el: owner };
  }
  // ---- what counts as one tappable sentence (owner, 2026-11-11: a whole page was one "sentence") ----
  // A sentence ends at . ! ? ؟ ۔ or a line / block break. One longer than 40 words or 300 letters is cut at its commas, colons and
  // semicolons (، , ؛ ; :), and last of all every 30 words: never a mass of text.
  var MAXW = 40, MAXC = 300, CHUNKW = 30;
  var wc = function (t) { return t.split(/\s+/).filter(Boolean).length; };
  var tooLong = function (t) { return t.length > MAXC || wc(t) > MAXW; };
  function ranges(text, rx) {                 // [a, b) pieces of text between matches of rx
    var out = [], last = 0, m; rx.lastIndex = 0;
    while ((m = rx.exec(text))) { if (m.index > last) out.push([last, m.index]); last = m.index + m[0].length; if (!m[0].length) rx.lastIndex++; }
    if (last < text.length) out.push([last, text.length]);
    return out;
  }
  function refine(text, a, b, out, level) {
    var seg = text.slice(a, b);
    if (!seg.trim()) return;
    if (!tooLong(seg)) { out.push([a, b]); return; }
    if (level === 0) {
      var parts = ranges(seg, /(?<=[،,;؛:])\s+|\s+(?=[-•–—]\s)/g).map(function (r) { return [a + r[0], a + r[1]]; });
      if (parts.length > 1) {
        var cur = null;                        // join neighbouring short clauses back together, up to about half a sentence limit
        parts.forEach(function (r) {
          if (cur && !tooLong(text.slice(cur[0], r[1])) && wc(text.slice(cur[0], r[1])) <= MAXW / 2) cur = [cur[0], r[1]];
          else { if (cur) refine(text, cur[0], cur[1], out, 1); cur = r; }
        });
        if (cur) refine(text, cur[0], cur[1], out, 1);
        return;
      }
    }
    // no boundary left: cut every CHUNKW words (and a string with no space at all every MAXC letters)
    var pos = a, words = 0, start = a, rx = /\S+/g, m;
    while ((m = rx.exec(seg))) {
      var ws = a + m.index, we = ws + m[0].length;
      if (m[0].length > MAXC) {
        if (ws > start) out.push([start, ws]);
        for (var k = ws; k < we; k += MAXC) out.push([k, Math.min(we, k + MAXC)]);
        start = we; words = 0; continue;
      }
      if (++words > CHUNKW) { out.push([start, ws]); start = ws; words = 1; }
    }
    if (start < b && text.slice(start, b).trim()) out.push([start, b]);
  }
  function segments(text) {
    var out = [];
    ranges(text, /(?<=[.!?؟۔])\s+(?=\S)|\s*\n+\s*/g).forEach(function (r) { refine(text, r[0], r[1], out, 0); });
    return out;
  }
  // Arabic letters in alphabet order (ا ب ت ث ج ... ي) run together: a letter chart, not a word
  var ABJAD = 'ابتثجحخدذرزسشصضطظعغفقكلمنهوي', URDU_ABJAD = 'ابپتٹثجچحخدڈذرڑزژسشصضطظعغفقکگلمنوہھءیے';
  function alphabetRun(tok) {
    var t = tok.replace(/[ً-ٰٟۖ-ۭـ]/g, '').replace(/[أإآٱ]/g, 'ا').replace(/[يى]/g, 'ي').replace(/ك/g, 'ك');
    if (t.length < 5) return false;
    var chain = 0, best = 0;
    for (var i = 1; i < t.length; i++) {
      var d = ABJAD.indexOf(t[i]) >= 0 && ABJAD.indexOf(t[i]) - ABJAD.indexOf(t[i - 1]) === 1 && ABJAD.indexOf(t[i - 1]) >= 0;
      var u = URDU_ABJAD.indexOf(t[i]) >= 0 && URDU_ABJAD.indexOf(t[i - 1]) >= 0 && URDU_ABJAD.indexOf(t[i]) - URDU_ABJAD.indexOf(t[i - 1]) === 1;
      if (d || u) { chain++; if (chain > best) best = chain; } else chain = 0;
    }
    return best >= 3;
  }
  // text that is not a sentence at all: a chart of letters, a number, a page label, a string of single characters, math formulas
  function notSentence(text, loose) {
    var toks = text.split(/\s+/).filter(Boolean);
    if (toks.length < 2 && !loose) return true;
    if (!/\p{L}/u.test(text)) return true;
    // Math formula / equation detector: formulas with = or math operators, variable assignments (e.g. F=r2kqq0, E=k*q/r^2), or text dominated by math symbols are not human sentences
    if (/[=≈≠<>≤≥∑∫√^±÷×_\\{}]/.test(text)) return true;
    if (/[\u0370-\u03ff\u2100-\u214f\u2200-\u22ff\u2070-\u209f\u00b2\u00b3\u00b9]/.test(text)) return true;
    if (/^[A-Za-z0-9_+\-*\/^=()[\]{}.,\s\\|]{1,60}$/.test(text.trim()) && !/\b(the|is|are|was|were|in|on|at|to|for|with|and|or|by|of|this|that|these|those|from|an|as|it|we|you)\b/i.test(text)) return true;
    // Diagram labels / trees / concatenated figures (e.g. playing cards 52 cards, Ace 2 3 ... King)
    if (/cards|suit|ace|jack|queen|king|diamond|spade|heart|club/i.test(text) && /\d+/.test(text)) return true;
    if (text.length > 70 && !/[.?!۔؟]/.test(text)) {
      var numTokens = toks.filter(function (t) { return /\d/.test(t); }).length;
      if (numTokens >= 3 && numTokens / toks.length >= 0.15) return true;
    }
    if (toks.some(alphabetRun)) return true;
    var single = toks.filter(function (t) { return t.replace(/[^\p{L}\p{N}]/gu, '').length <= 1; }).length;
    if (toks.length >= 4 && single / toks.length >= 0.6) return true;                          // ا ب ت ث ج ... or 1 2 3 4
    if (!loose && toks.length <= 3 && /^(lesson|unit|chapter|page|exercise|ex|درس|سبق|باب|صفحہ|صفحه)\.?\s*[\divxl.\-–]+$/i.test(text.replace(/\s+/g, ' ').trim())) return true;
    return false;
  }
  // the text of a block, one line per nested block / <br>, with the caret's place in it
  var SKIP = 'input, textarea, select, script, style, .katex, .katex-display, .katex-html, .katex-mathml, math, annotation, [data-formula], .math-source-matrix, .math-source-determinant, [class*="formula"], [class*="equation"], .sb-solve, .sb-ans, .sb-tri-drawer, [id^="sent-trans-"], .m6-tr, button, .sbd-run, .bk-foot';
  function blockText(block, node, off) {
    var w = doc.createTreeWalker(block, NodeFilter.SHOW_TEXT, null), n, full = '', caret = -1, prevBlock = null;
    while ((n = w.nextNode())) {
      var pe = n.parentElement; if (!pe || pe.closest(SKIP)) continue;
      var blk = pe.closest(BLOCK) || block;
      var piece = n.data.replace(/\s+/g, ' ');
      if (prevBlock && blk !== prevBlock && full && !/\n$/.test(full)) full += '\n';
      else if (n.previousSibling && n.previousSibling.nodeName === 'BR' && full && !/\n$/.test(full)) full += '\n';
      if (n === node) caret = full.length + n.data.slice(0, off).replace(/\s+/g, ' ').length;
      full += piece; prevBlock = blk;
    }
    return { full: full, caret: caret };
  }
  // the sentence around a finger (or around offset `off` of text node `node`), or null when there is none worth a pop-up
  function sentenceIn(block, node, off) {
    var bt = blockText(block, node, off);
    if (bt.caret < 0 || !bt.full.trim()) return null;
    var segs = segments(bt.full), hit = segs[segs.length - 1];
    for (var i = 0; i < segs.length; i++) if (bt.caret < segs[i][1] + 1) { hit = segs[i]; break; }
    if (!hit) return null;
    var text = norm(bt.full.slice(hit[0], hit[1]));
    return text && !notSentence(text) ? { text: text, src: detect(text), map: {} } : null;
  }
  var BLOCK = 'p, li, td, th, dd, dt, h1, h2, h3, h4, h5, h6, figcaption, blockquote, div';
  function sentenceAt(x, y) {
    var c = caretAt(x, y); if (!c) return null;
    var el = c.node.parentElement; if (!el || el.closest('input, textarea, select, script, style, .ut-root, .sbd-run, .bk-foot') || isIgnoredForMeaning(el)) return null;
    return sentenceIn(el.closest(BLOCK) || el, c.node, c.off);
  }

  // what the page already knows about the sentence element that was tapped (its book translations)
  function fromSentenceEl(el, x, y) {
    if (isIgnoredForMeaning(el)) return null;
    var text, src, map = {};
    if (!el.classList.contains('lesson-sentence') && !el.classList.contains('sb-tri-target')) {
      var panel = el.nextElementSibling;
      if (panel && typeof panel.className === 'string' && TR_RX.test(panel.className)) $$('p[lang]', panel).forEach(function (p) {
        var cp = p.cloneNode(true), lab = cp.querySelector('[class*="-lang"]'); if (lab) lab.remove();
        var v = clean(cp.textContent); if (v) map[p.getAttribute('lang')] = v;
      });
      text = ownText(el);
      src = ORDER.indexOf(el.getAttribute('lang')) >= 0 ? el.getAttribute('lang') : detect(text);
    } else if (el.classList.contains('lesson-sentence')) {
      text = ownText(el);
      var d = el.dataset;
      ORDER.forEach(function (l) { var v = clean(d[l]); if (v) map[l] = v; });
      src = ORDER.indexOf(d.sourceLanguage) >= 0 ? d.sourceLanguage : detect(text);
    } else if (el.classList.contains('sb-tri-target') && el._sbTriBoxes && el._sbTriBoxes[0] && el._sbTriBoxes[0]._sbTri) {
      var info = el._sbTriBoxes[0]._sbTri;
      ORDER.forEach(function (l) { var v = clean(info.map[l]); if (v) map[l] = v; });
      src = info.src || 'en';
      text = map[src] || ownText(el);
      // a paragraph whose versions have the same number of sentences: only the tapped sentence
      var counts = ORDER.map(function (l) { return map[l] ? map[l].split(SPLIT).length : 0; }).filter(Boolean);
      if (counts.length > 1 && counts.every(function (n) { return n === counts[0]; }) && counts[0] > 1) {
        var own = ownText(el), parts = own.split(SPLIT), pick = parts.length - 1;
        var c = caretAt(x, y);
        if (c && el.contains(c.node)) {
          var rr = doc.createRange(); rr.setStart(el, 0); rr.setEnd(c.node, c.off);
          var at = norm(rr.toString()).length, acc = 0;
          for (var i = 0; i < parts.length; i++) { acc += parts[i].length + 1; if (at < acc) { pick = i; break; } }
        }
        ORDER.forEach(function (l) { if (map[l]) { var ps = map[l].split(SPLIT); map[l] = ps[Math.min(pick, ps.length - 1)]; } });
        text = map[src] || text;
      }
    } else return null;
    text = norm(text);
    if (!text || notSentence(text, true)) return null;                       // a chart of letters, a number: no sentence pop-up
    if (tooLong(text)) {                                                     // a whole paragraph or page in one element: only the tapped sentence, without the page's translations
      var cc = caretAt(x, y), one = cc && el.contains(cc.node) ? sentenceIn(el, cc.node, cc.off) : null;
      if (!one) { var sg = segments(text)[0]; one = sg ? { text: norm(text.slice(sg[0], sg[1])), src: detect(text.slice(sg[0], sg[1])), map: {} } : null; }
      return one && !notSentence(one.text) ? one : null;
    }
    map[src] = text;
    return { text: text, src: src, map: map };
  }

  // Tells the app what to show now, then fills the languages the page does not hold from the offline lexicon (SBTranslate).
  function post(kind, text, src, map, langs) {
    var id = ++seq;
    var rows = langs.map(function (l) { return { lang: l, text: map[l] || '', pending: !map[l] }; });
    host('onAction', ['meaning', JSON.stringify({ id: id, kind: kind, text: text, src: src, rows: rows })]);
    rows.filter(function (r) { return r.pending; }).forEach(function (r) {
      var done = false;
      var finish = function (t, approx) {
        if (done) return;
        done = true;
        host('onAction', ['meaningUpdate', JSON.stringify({ id: id, lang: r.lang, text: t || '', approx: !!approx })]);
      };
      try {
        if (!T() || !T().translate) return finish('');
        setTimeout(function () { finish(''); }, 8000);
        T().translate(text, src, r.lang, true).then(function (res) {
          var t = res && res.text;
          var approx = res && res.source !== 'curated' && res.source !== 'book' && res.source !== 'dictionary';
          finish(t, approx);
        }, function () { finish(''); });
      } catch (e) { finish(''); }
    });
  }

  function showSentence(info) {
    var langs = ['en', 'ur', 'ps', 'ar'];
    post('sentence', info.text, info.src, info.map, langs);
  }
  function showWord(w) {
    var map = {}, src = detect(w.word);
    var key = w.el.closest && w.el.closest('[data-w]');
    if (key && key.dataset) {                           // a book word: its own meaning from the glossary of that book
      var l1 = key.dataset.l1 || 'ur', l2 = key.dataset.l2 || 'ps';
      if (clean(key.dataset.ur)) map[l1] = clean(key.dataset.ur);
      if (clean(key.dataset.ps)) map[l2] = clean(key.dataset.ps);
      var fn = /([A-Za-z0-9_]+Word)\(this/.exec(key.getAttribute('onclick') || '');
      fn = fn && window[fn[1]];
      if (!map[l1] && typeof fn === 'function') {       // let the page's own function look it up, but do not show its dialog
        var orig = HTMLDialogElement.prototype.showModal;
        try {
          HTMLDialogElement.prototype.showModal = function () { };
          fn(key, { preventDefault: function () { }, stopPropagation: function () { } });
          var dlg = doc.querySelector('dialog[id$="-word"]');
          if (dlg) $$('p[lang]', dlg).forEach(function (p) {
            var cp = p.cloneNode(true), st = cp.querySelector('strong'); if (st) st.remove();
            var v = clean(cp.textContent); if (v) map[p.getAttribute('lang')] = v;
          });
        } catch (e) { /* the offline lexicon covers it */ }
        finally { HTMLDialogElement.prototype.showModal = orig; }
      }
    }
    map[src] = w.word;
    post('word', w.word, src, map, ORDER);
  }

  // the elements that mean something when tapped; everything else the page does itself
  var KEEP_SEL = 'a, button, input, select, textarea, summary, label, [role="tab"], .math-acc-header, .math-nav-tabs, .topic-sub-tabs-bar, .category-sub-tabs-bar, .sb-ans, .sb-page-tabs, .sbp-bar, .m6-tools, .vocab-card, dialog, .sb-tri-drawer, .sbd-run, .bk-foot, .katex, .katex-display, .katex-html, math, annotation, [data-formula], .math-source-matrix, .math-source-determinant, [class*="formula"], [class*="equation"]';
  var swallowUntil = 0;
  window.addEventListener('click', function (e) {
    var t = e.target; if (!t || !t.closest) return;
    // Only a finger is a tap on a sentence. A click made by code (this bridge opening a collapsed page's heading, the page's own scripts)
    // arrives at (0, 0): whenever some text sat in that corner it was taken for a tap there, swallowed, and the page stayed collapsed
    // with a meaning pop-up nobody asked for.
    if (!e.isTrusted) return;
    if (Date.now() < swallowUntil) { e.preventDefault(); e.stopImmediatePropagation(); return; }     // the release of a long-press
    if (!cfg.paginate) return;                                                                        // only on book pages
    // Diagrams, equations, formulas, running heads, and page footers MUST NOT open translation or meaning modal
    if (isIgnoredForMeaning(t)) return;
    var sel = window.getSelection && window.getSelection(); if (sel && !sel.isCollapsed) return;
    var info = null, se = sentenceElOf(t);
    if (!se && t.closest(KEEP_SEL)) return;
    // A button inside a sentence is still a button: "Ans" / "جواب" is placed right after the sentence it answers, inside that sentence's
    // element, and its tap was taken for a tap on the sentence (a meaning pop-up, the answer never opened).
    var btn = se && t.closest('button, .sb-ans');
    if (btn && btn !== se && se.contains(btn)) return;
    if (se) info = fromSentenceEl(se, e.clientX, e.clientY);
    if (!info) {                                                                                      // any other text of the page
      if (!t.closest('#subjTabContent, #mathTabContent, #page-content')) return;
      var oc = t.closest('[onclick]'); if (oc && !sentenceElOf(oc)) return;                   // something clickable that is not text
      info = sentenceAt(e.clientX, e.clientY);
    }
    if (!info) return;
    e.preventDefault(); e.stopImmediatePropagation();
    showSentence(info);
  }, true);

  var hold = null;
  function cancelHold() { if (hold) { clearTimeout(hold.t); hold = null; } }
  window.addEventListener('pointerdown', function (e) {
    cancelHold();
    if (e.pointerType === 'mouse' || !e.isPrimary || !cfg.paginate) return;
    var t = e.target; if (!t || isIgnoredForMeaning(t) || !t.closest || t.closest('input, textarea, select, .math-nav-tabs, button, a, .sba')) return;
    var x = e.clientX, y = e.clientY;
    hold = { x: x, y: y, t: setTimeout(function () {
      hold = null;
      var w = wordAt(x, y); if (!w) return;
      swallowUntil = Date.now() + 700;
      try { window.getSelection().removeAllRanges(); } catch (e2) { /* nothing selected */ }
      host('onAction', ['haptic', '']);
      showWord(w);
    }, 450) };
  }, true);
  window.addEventListener('pointermove', function (e) { if (hold && Math.hypot(e.clientX - hold.x, e.clientY - hold.y) > 12) cancelHold(); }, true);
  ['pointerup', 'pointercancel'].forEach(function (n) { window.addEventListener(n, cancelHold, true); });
  window.addEventListener('scroll', cancelHold, true);
  window.addEventListener('contextmenu', function (e) { e.preventDefault(); }, true);          // no system menu on a long press

  // Printing a paper (and saving it as a PDF): a WebView's window.print() does nothing, so the phone's own print dialog is asked for instead
  try { window.print = function () { host('onAction', ['print', '']); }; } catch (e) { /* the page keeps its own print */ }

  // The website's own sign-in / sign-up buttons open the app's screen instead.
  doc.addEventListener('click', function (e) {
    var t = e.target.closest && e.target.closest('[data-auth-open], .auth-open, #authBtn, #loginBtn');
    if (t) { e.preventDefault(); e.stopPropagation(); host('onAction', ['auth', '']); }
  }, true);

  // The app is its own offline layer (SiteStore answers every file from the phone), so the website's service worker is not wanted:
  // remove one an earlier version of the app may have registered, and the caches it made.
  try {
    if (navigator.serviceWorker && navigator.serviceWorker.getRegistrations) navigator.serviceWorker.getRegistrations().then(function (rs) { rs.forEach(function (r) { r.unregister(); }); });
    if (window.caches && caches.keys) caches.keys().then(function (ks) { ks.forEach(function (k) { caches.delete(k); }); });
  } catch (e) { /* not available: nothing to remove */ }

  // "Ans": the website types a solution out one step at a time. In the app the whole solution shows at once, the moment it opens
  // (the page's own "Show all" does the work, so languages, equations and the Animate button are untouched).
  try {
    new MutationObserver(function (muts) {
      for (var i = 0; i < muts.length; i++) {
        var added = muts[i].addedNodes;
        for (var j = 0; j < added.length; j++) {
          var n = added[j]; if (n.nodeType !== 1) continue;
          var ctl = n.matches && n.matches('.sbs-ctl') ? n : (n.querySelector ? n.querySelector('.sbs-ctl') : null);
          if (!ctl || ctl.getAttribute('data-sbapp-all')) continue;
          ctl.setAttribute('data-sbapp-all', '1');
          var all = ctl.querySelector('[data-a="all"]'); if (all) all.click();
        }
      }
    }).observe(doc.body, { childList: true, subtree: true });
  } catch (e) { /* the solution still plays step by step */ }

  doc.addEventListener('visibilitychange', function () { if (!doc.hidden) schedule(); });
  observe();
  host('onReady', {});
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
