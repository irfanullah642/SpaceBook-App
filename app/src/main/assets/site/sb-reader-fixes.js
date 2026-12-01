/* SpaceBook reader fixes (ours; the original reader files are never edited).
 *
 * Next / Previous in the open book (js/sb_book_spread.js go()) scrolled to the next spread's section even when that spread was still FOLDED
 * (a row of closed title cards, no pages): from "Pages 1-2" the Next button landed on the hidden pages 3-4. Here the target spread is opened
 * first (the original SBBookCards.open on its first card), then brought to the top, so Next always shows the next page(s) open.
 * Capture-phase handlers run before the original ones and replace them for the Previous / Next buttons and the arrow keys.
 */
(function () {
  'use strict';

  // the reader's state is app.js's top-level `let state` (a global binding, NOT window.state, which only ever holds activeMathTab below): reading
  // window.state.selectedClass found nothing, so the maths spread fell back to Class 9 and every class's Maths chapter showed the Class 9 book
  function S() { try { if (typeof state !== 'undefined' && state) return state; } catch (e) { /* no reader on this page */ } return window.state || null; }

  var SEL = '#subjTabContent .bk-wrap, #mathTabContent .bk-wrap';
  function wraps() { return Array.prototype.slice.call(document.querySelectorAll(SEL)); }
  function box() {
    var w = document.querySelector('.bk-wrap'), e = w && w.parentElement;
    while (e && e !== document.body && !/auto|scroll/.test(getComputedStyle(e).overflowY)) e = e.parentElement;
    return e && e !== document.body ? e : null;
  }
  function rectOf(w) {
    var r = w.getBoundingClientRect();
    if (r.height) return r;
    var c = w.querySelector('.bk-card');
    return c ? c.getBoundingClientRect() : r;
  }
  function current(b, ws) {
    var top = b.getBoundingClientRect().top + 90, i = 0;
    ws.forEach(function (w, k) { if (rectOf(w).top <= top) i = k; });
    return i;
  }
  function go(d) {
    var b = box(), ws = wraps();
    if (!b || !ws.length) return;
    var t = ws[Math.max(0, Math.min(ws.length - 1, current(b, ws) + d))];
    if (t.classList.contains('bk-folded')) {
      var card = t.querySelector('.bk-card');
      if (card && window.SBBookCards) { try { window.SBBookCards.open(card); } catch (e) { /* fall through to the plain scroll */ } }
    }
    b.scrollTo({top: b.scrollTop + rectOf(t).top - b.getBoundingClientRect().top - 8, behavior: 'auto'});
  }
  document.addEventListener('click', function (e) {
    var btn = e.target && e.target.closest && e.target.closest('.bk-nav .bk-prev, .bk-nav .bk-next');
    if (!btn || btn.disabled) return;
    e.stopImmediatePropagation(); e.preventDefault();
    go(btn.classList.contains('bk-next') ? 1 : -1);
  }, true);
  window.addEventListener('keydown', function (e) {
    // the spread viewer (sb-reader.js, website only) turns pages itself with the arrow keys
    if (document.documentElement.classList.contains('sbrd-vwon')) return;
    if (!document.querySelector('.bk-nav:not([hidden])') || !wraps().length) return;
    if (/^(INPUT|TEXTAREA|SELECT)$/.test((e.target && e.target.tagName) || '') || e.ctrlKey || e.metaKey) return;
    if (e.target && e.target.closest && e.target.closest('[role="tablist"],[role="tab"],[contenteditable="true"],[role="dialog"],.bk-modal,.ut-root')) return;
    if (e.key === 'ArrowRight') { e.stopImmediatePropagation(); e.preventDefault(); go(1); }
    else if (e.key === 'ArrowLeft') { e.stopImmediatePropagation(); e.preventDefault(); go(-1); }
  }, true);

  /* Exercises tab (every subject): each exercise sheet gets its own cards. js/sb_tab_cards.js groups the questions of ALL sheets together by the
   * heading each question sits under; a question with no banner of its own takes the heading of the one before it, so the first heading
   * ("Exercise 1.1") swallowed every later exercise (1.2, 1.3 ... R1) and their sheets were left as empty bands. The first question of every
   * sheet that has no heading of its own gets a hidden heading with its exercise's name, so the original grouping starts a new group there.
   * It runs on the same DOM changes as the original (a mutation callback fires before the original's 80 ms timer). */
  function nameExercises() {
    document.querySelectorAll('#subjTabContent .bk-ex-sheet, #mathTabContent .bk-ex-sheet').forEach(function (sh) {
      var it = sh.querySelector('.bk-ex-in');
      if (!it || it.querySelector('.c1-banner, .m6-h4, .m6-h3, [data-sbfix-ex]')) return;
      var t = it.querySelector('.m6-exercise-t'), name = t && t.textContent.replace(/\s+/g, ' ').trim();
      if (!name) { var b = sh.querySelector('.c12x-title, .c12x-band'); name = b && b.textContent.replace(/\s+/g, ' ').trim(); }
      if (!name) return;
      var m = document.createElement('span');
      m.className = 'm6-h4'; m.setAttribute('data-sbfix-ex', '1'); m.style.display = 'none'; m.textContent = name;
      it.insertBefore(m, it.firstChild);
    });
  }

  /* An opened exercise card used to end in a column of empty bands (one per other exercise, "EXERCISE 1.4 / Unit 1" with nothing under it). Those
   * bands are hidden, and the same tabs as at the top (one per exercise) are repeated after the open exercise: click one to open that exercise. */
  var st = document.createElement('style');
  st.textContent = '.tc-open .bk-ex-sheet:not(:has(.bk-ex-in:not(.tc-off))){display:none!important}' +
    '.sbfix-endtabs{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:.5rem 1rem;margin:1.2rem 0 1rem;padding-top:.8rem;border-top:2px solid #e2e8f0}' +
    '.sbfix-endtabs>h4{grid-column:1/-1;margin:0;font:800 .95rem system-ui,sans-serif;color:#334155}' +
    '@media(max-width:900px){.sbfix-endtabs{grid-template-columns:minmax(0,1fr)}}' +
    'html body .math-nav-tabs{display:flex!important;visibility:visible!important;opacity:1!important}' +
    '#mathTabContent .sb-tp, #subjTabContent .sb-tp{display:none!important}' +   /* the pages' own Exercise Based / SLOs Based tabs (.sb-pt, js/sb_page_tabs.js) stay: Irfan 2026-11-21 */
    '#mathTabContent .topic-sub-tabs-bar, #mathTabContent .topic-sub-tabs-bar-fixed{display:none!important}' +
    '#mathTabContent .math-accordion-card .math-accordion-body{display:block!important;border-top:1px solid #e2e8f0;padding-top:1rem}' +
    '#mathTabContent .math-accordion-card .math-acc-icon{display:none!important}' +
    '#mathTabContent .math-accordion-card{border-radius:12px;margin-bottom:1.5rem;box-shadow:0 4px 14px rgba(15,23,42,0.06);background:#fff;padding:1.4rem}';
  document.head.appendChild(st);

  /* Open-Book Exercise Display in App & Web:
   * When open-book exercise sheets (.bk-ex-sheet, .c12x-sheet, #mathExerciseContent) are rendered in the Exercises tab,
   * they must NOT be folded into .tc-cards accordion cards. They must show the full open exercise sheet directly.
   */
  function ensureOpenExerciseSheets() {
    var activeTab = (window.state && (window.state.activeSubjTab || window.state.activeMathTab)) || '';
    ['subjTabContent', 'mathTabContent'].forEach(function (id) {
      var root = document.getElementById(id);
      if (!root) return;
      if (activeTab === 'exercise' || activeTab === 'exercises' || root.querySelector('.bk-ex-sheet, .c12x-page, .c12x-sheet, #mathExerciseContent, .math-sub-tabs')) {
        root.querySelectorAll('.tc-cards, .sbfix-endtabs').forEach(function (el) { el.remove(); });
        root.querySelectorAll('.tc-host').forEach(function (h) { h.classList.remove('tc-host'); });
        root.querySelectorAll('[data-tcg]').forEach(function (i) { delete i.dataset.tcg; i.classList.remove('tc-off'); });
        root.classList.remove('tc-root', 'tc-folded', 'tc-open');
        root.querySelectorAll('.bk-ex-sheet, .c12x-sheet, #mathExerciseContent').forEach(function (sheet) {
          sheet.style.display = '';
        });
      }
    });
  }

  /* Remove "Concepts & Examples" tab and "Summary & Formulas" tab project-wide from all subjects in both Web and App */
  var PURGE_TABS = /concepts?|formulas?|examples?|summary|خلاصہ اور فارمولے|تصورات اور مثالیں|Worked Examples|Formulas & Summary|Summary & Formulas|Concepts & Examples/i;
  function purgeUnwantedTabs() {
    var tabs = document.querySelectorAll('.math-nav-tabs .math-tab-btn, .math-nav-tabs button, .math-topic-area .math-top-tab, .math-topic-area .math-tab-btn, .topic-sub-tabs-bar button');
    tabs.forEach(function (btn) {
      var tabId = (btn.getAttribute('data-tab') || '').toLowerCase();
      var txt = (btn.textContent || '').trim();
      if (tabId === 'concepts' || tabId === 'formulas' || tabId === 'examples' || tabId === 'summary' || PURGE_TABS.test(txt)) {
        btn.remove();
      }
    });

    // Renumber remaining visible math tabs: 1. Lessons, 2. Exercises, 3. Board SLO Based...
    var remaining = document.querySelectorAll('.math-nav-tabs .math-tab-btn:not([hidden]):not([style*="display: none"]), .math-topic-area .math-top-tab:not([hidden]):not([style*="display: none"])');
    var idx = 1;
    remaining.forEach(function (btn) {
      if (!btn.closest('#subjTabContent')) {
        var raw = btn.innerHTML;
        var updated = raw.replace(/(^|>)(\s*[^<\d]*?)\d+\.\s/, function (m, pre1, pre2) {
          return pre1 + pre2 + idx + '. ';
        });
        if (updated !== raw) btn.innerHTML = updated;
        idx++;
      }
    });
  }

  /* In Lesson tab: remove duplicate chapter exercise questions and stray next-unit headings */
  function cleanLessonContent() {
    var activeTab = (window.state && (window.state.activeSubjTab || window.state.activeMathTab)) || '';
    if (activeTab === 'lesson') {
      var root = document.getElementById('subjTabContent') || document.getElementById('mathTabContent');
      if (!root) return;
      // Remove any trailing sections/cards that are exercises (they are in Solved Exercises tab)
      root.querySelectorAll('.math-topic-card, .class12-study-bank, .para-card, section').forEach(function (sec) {
        var head = sec.querySelector('h2, h3, h4, h5, .math-acc-header, .para-card-header, .c12x-h, .m6-exercise-t');
        var ht = head ? head.textContent : '';
        if (sec.id && /exercise|answer-key|reaction-correction/i.test(sec.id)) {
          sec.remove();
        } else if (/^(?:review\s+|end[- ]of[- ](?:unit|chapter)\s+)?exercises?\b|solved\s+exercises?\b|مشقی\s+سوالات|مشق\b/i.test(ht.trim())) {
          sec.remove();
        }
      });
      // In Class 12 Chemistry Unit 14, remove stray Unit 15 title
      if (window.state && window.state.selectedClass === 'cls12' && window.state.activeSubject === 'chem') {
        var chIdx = window.state.selectedSubjChapter != null ? window.state.selectedSubjChapter : 0;
        if (chIdx === 1 || chIdx === 13) { // Unit 14 (0-based 13 or 14-th unit)
          root.querySelectorAll('h3, h4, h5, div, span, header').forEach(function (el) {
            if (/Unit\s*15\b/i.test(el.textContent) && /Organic\s*Compounds/i.test(el.textContent) && !el.closest('#unit-15')) {
              el.remove();
            }
          });
        }
      }
    }
  }

  
  /* Universal MCQ Formatter: Ensures all MCQs on screen match the exact visual format
   * (Solid blue pill badge, 2px rounded cyan-blue card border, vertical options with radio circle and letter badges)
   */
  function formatAllMcqsOnScreen() {
    // 1. Convert any .math-topic-card that contains mcq options into a .universal-mcq-card and remove .math-topic-card so it is never paginated individually
    var mcqCards = document.querySelectorAll('.class12-question, .universal-mcq-card, [id^="subj-ex-mcq-"], [id^="subj-slo-mcq-"], [id^="eng-tb-mcq-"], [id^="math-mcq-"]');
    mcqCards.forEach(function (card) {
      if (!card.classList.contains('universal-mcq-card')) card.classList.add('universal-mcq-card');
      card.classList.remove('math-topic-card'); // Prevent reader_bridge pagination!

      // Pill badge
      var badge = card.querySelector('.math-badge');
      if (badge && !badge.classList.contains('mcq-pill-badge')) {
        badge.classList.add('mcq-pill-badge');
      }

      // Options container
      var choices = card.querySelector('.class12-choices, [style*="display:grid"], [style*="display: grid"]');
      if (choices) {
        if (!choices.classList.contains('class12-choices')) choices.classList.add('class12-choices');
        if (!choices.classList.contains('universal-mcq-options-col')) choices.classList.add('universal-mcq-options-col');
        choices.style.display = 'flex';
        choices.style.flexDirection = 'column';
      }

      // Format individual option buttons
      var optBtns = card.querySelectorAll('.universal-mcq-opt-btn, .math-mcq-opt, button[data-option]');
      optBtns.forEach(function (btn, idx) {
        if (!btn.querySelector('.mcq-radio-circle')) {
          var radio = document.createElement('span');
          radio.className = 'mcq-radio-circle';
          btn.insertBefore(radio, btn.firstChild);
        }
        var letterSpan = btn.querySelector('.mcq-letter-badge');
        if (!letterSpan) {
          letterSpan = document.createElement('span');
          letterSpan.className = 'mcq-letter-badge';
          var rawLetter = ['A','B','C','D'][idx] || String.fromCharCode(65 + idx);
          letterSpan.textContent = rawLetter;
          var radio = btn.querySelector('.mcq-radio-circle');
          if (radio && radio.nextSibling) {
            btn.insertBefore(letterSpan, radio.nextSibling);
          } else {
            btn.appendChild(letterSpan);
          }
        }
        // Clean leading 'A. ', 'B. ' from option text node or span
        btn.childNodes.forEach(function (node) {
          if (node.nodeType === 3) { // Text node
            var txt = node.nodeValue || '';
            var cleaned = txt.replace(/^\s*[A-Da-d][\.\)]\s*/, '');
            if (cleaned !== txt) node.nodeValue = cleaned;
          }
        });
        var strong = btn.querySelector('strong');
        if (strong && /^[A-Da-d][\.\)]/.test(strong.textContent.trim())) {
          strong.remove();
        }
      });
    });
  }

  
  function removeMathTcCards() {
    var mathRoot = document.getElementById('mathTabContent');
    if (mathRoot) {
      mathRoot.querySelectorAll('.tc-cards, .tc-host').forEach(function (el) {
        if (el.classList.contains('tc-cards')) el.remove();
        else el.classList.remove('tc-host');
      });
      mathRoot.querySelectorAll('[data-tcg]').forEach(function (i) { delete i.dataset.tcg; i.classList.remove('tc-off'); });
      mathRoot.classList.remove('tc-root', 'tc-folded', 'tc-open');
    }
  }

  function ensureDefaultTabOpen() {
    var ph = document.querySelector('.math-tab-placeholder');
    if (ph) {
      renderMathBookSpreadTab('lesson');
    }
  }

  // what a spread draw shows: book, chapter, tab, medium and the chapter files that did not arrive (a Try again changes it)
  function spreadKey(res, cls, chIdx, mode) {
    var med = ''; try { med = (window.SBMedium && window.SBMedium.mediumNow && window.SBMedium.mediumNow()) || ''; } catch (e) { /* default */ }
    var miss = 0; try { miss = (window.SBChapter && window.SBChapter.missing && window.SBChapter.missing().length) || 0; } catch (e) { /* no helper */ }
    return [res.key || cls, chIdx, mode, med, miss, res.ch && (res.ch.number != null ? res.ch.number : res.ch.title)].join('|');
  }
  // that spread is on screen now, drawn in the last 15 s (one chapter open on a slow phone). The mark is on the container: the phone's
  // one-page view splits the spread into new sections right after it is drawn.
  function stillDrawn(container, key) {
    return !!container && container.__sbSpreadKey === key && Date.now() - (container.__sbSpreadAt || 0) < 15000 &&
      !!container.querySelector('.bk-wrap') && !container.querySelector('.math-tab-placeholder');
  }

  /* Mathematics open-book folded spread parity (Classes 9, 12, etc.) */
  function renderMathBookSpreadTab(tabName) {
    var container = document.getElementById('mathTabContent');
    if (!container) return false;
    var st = S();
    var cls = st && st.selectedClass;
    if (!cls) return false;                                   // no class known: never guess one (it used to fall back to Class 9)
    var chIdx = (st.selectedMathChapter != null ? st.selectedMathChapter : st.selectedSubjChapter) || 0;
    // the book view's own choice of book and chapter (js/sb_book_spread.js resolve()), so this matches what the reader draws everywhere else
    var res = window.SBSpread6 && typeof window.SBSpread6.resolve === 'function' ? window.SBSpread6.resolve('math', cls, chIdx) : null;
    if (!res) {
      var lib = window[cls === 'cls11' ? 'CLASS11_BOOKS' : 'CLS' + String(cls).replace('cls', '') + '_BOOKS'] || {};
      var B = lib.math;
      if (!B || !B.units || !B.units.length) return false;
      var ch = B.units[chIdx] || B.units.find(function (u) { return String(u.number) === String(chIdx + 1); }) || B.units[0];
      if (!ch) return false;
      var langs = (B.book && B.book.langs) || ['en'];
      res = {key: cls + ':math', units: B.units, ch: ch, front: B.book && B.book.frontMatter, back: B.book && B.book.backMatter, words: B.words, book: B.book, wrap: true, rtl: langs[0] !== 'en'};
    }

    if (window.SBSpread6 && typeof window.SBSpread6.book === 'function') {
      var mode = (tabName === 'exercises' || tabName === 'exercise') ? 'ex' : '';
      // One chapter open asked for the same spread up to four times within a second (openSubject's and selectMathChapter's
      // renderMathChapter, each drawing it twice, then the Lessons tab): every draw rebuilt all its pages and ran every page watcher again,
      // ~35 s on a slow phone for Maths 9 Unit 1, so the app called it "No connection" (2026-11-22). A spread that is still on screen,
      // for the same book, chapter, tab and medium, drawn in the last 15 s (one open on a slow phone), is kept. A draw after a medium
      // switch or a Try again of a chapter file that did not arrive (SBChapter.missing changes) is never skipped.
      var drawKey = spreadKey(res, cls, chIdx, mode);
      if (stillDrawn(container, drawKey)) return true;
      var html = window.SBSpread6.book(res, mode);
      if (html) {
        container.innerHTML = html;
        container.__sbSpreadKey = drawKey; container.__sbSpreadAt = Date.now();
        container.scrollTop = 0;
        if (typeof window.typesetChapterMath === 'function') {
          try { window.typesetChapterMath(container); } catch (e) {}
        }
        if (window.SBApp && typeof window.SBApp.refresh === 'function') {
          setTimeout(function () { try { window.SBApp.refresh(); } catch (e) {} }, 50);
        }
        return true;
      }
    }
    return false;
  }

  // Hook switchMathTab so it immediately renders the page-spread view without setTimeout clobbering
  if (typeof window.switchMathTab === 'function') {
    var _origSwitchMathTab = window.switchMathTab;
    window.switchMathTab = function (tabName, skipScroll) {
      window.state = window.state || {};
      window.state.activeMathTab = tabName;
      document.querySelectorAll('.math-top-tab, .math-tab-btn, .bio-tab-btn').forEach(function (btn) {
        btn.classList.toggle('active', btn.dataset.tab === tabName);
      });
      if (tabName === 'lesson' || tabName === 'exercises' || tabName === 'exercise') {
        if (renderMathBookSpreadTab(tabName)) {
          return;
        }
      }
      return _origSwitchMathTab.apply(this, arguments);
    };
  }

  // Hook renderMathChapter so selecting a chapter immediately opens the lesson spread
  if (typeof window.renderMathChapter === 'function') {
    var _origRenderMathChapter = window.renderMathChapter;
    window.renderMathChapter = function (index) {
      // A chapter open draws the chapter twice (openSubject and selectMathChapter each ask for a renderMathChapter a frame later, the
      // second after the first has drawn it): the second is skipped while the first one's spread, of this chapter and tab, is still on
      // screen with its tab row. A chapter tapped again rebuilds the area first (placeholder), so it is drawn as before. (2026-11-22)
      try {
        var st0 = S(), c0 = document.getElementById('mathTabContent'), tab0 = (window.state && window.state.activeMathTab) || 'lesson';
        if (c0 && c0.__sbSpreadAt && st0 && st0.selectedClass && !st0._pendingMathTab && +index === +st0.selectedMathChapter &&
            (tab0 === 'lesson' || tab0 === 'exercises' || tab0 === 'exercise') && document.querySelector('#mathTopicArea .math-nav-tabs button') &&
            window.SBSpread6 && typeof window.SBSpread6.resolve === 'function') {
          var res0 = window.SBSpread6.resolve('math', st0.selectedClass, +index);
          if (res0 && stillDrawn(c0, spreadKey(res0, st0.selectedClass, +index, tab0 === 'lesson' ? '' : 'ex'))) return;
        }
      } catch (e) { /* draw as before */ }
      var r = _origRenderMathChapter.apply(this, arguments);
      var tab = (window.state && window.state.activeMathTab) || 'lesson';
      if (tab === 'lesson' || tab === 'exercises' || tab === 'exercise') {
        renderMathBookSpreadTab(tab);
      }
      return r;
    };
  }

  // Hook renderMathLesson and renderMathExercises
  if (typeof window.renderMathLesson === 'function') {
    var _origRenderMathLesson = window.renderMathLesson;
    window.renderMathLesson = function (ch) {
      var container = document.getElementById('mathTabContent');
      if (renderMathBookSpreadTab('lesson')) {
        return container ? container.innerHTML : '';
      }
      return _origRenderMathLesson.apply(this, arguments);
    };
  }
  if (typeof window.renderMathExercises === 'function') {
    var _origRenderMathExercises = window.renderMathExercises;
    window.renderMathExercises = function (ch) {
      var container = document.getElementById('mathTabContent');
      if (renderMathBookSpreadTab('exercises')) {
        return container ? container.innerHTML : '';
      }
      return _origRenderMathExercises.apply(this, arguments);
    };
  }

  function ensureMathBookSpread() {
    var root = document.getElementById('mathTabContent');
    if (!root) return;
    var activeTab = (window.state && window.state.activeMathTab) || 'lesson';
    if (activeTab !== 'lesson' && activeTab !== 'exercises') return;

    // If already in book-spread view, do nothing
    if (root.querySelector('.bk-wrap, .bk-cards, .bk-spread, .bk-ex-sheet')) return;

    renderMathBookSpreadTab(activeTab);
  }

  function runCleaners() {
    nameExercises();
    removeMathTcCards();
    formatAllMcqsOnScreen();
    ensureOpenExerciseSheets();
    purgeUnwantedTabs();
    cleanLessonContent();
    ensureDefaultTabOpen();
    ensureMathBookSpread();
  }

  var cleanerTimer = 0;
  new MutationObserver(function (muts) {
    if (!cleanerTimer) {
      cleanerTimer = setTimeout(function () {
        cleanerTimer = 0;
        runCleaners();
      }, 30);
    }
  }).observe(document.documentElement, {childList: true, subtree: true});

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', runCleaners);
  } else {
    runCleaners();
  }

  /* Offline books panel (header download icon) */
  var CLASS_NAMES = {'cls-pg': 'Play Group', 'cls-nur': 'Nursery', 'cls-kg': 'Kindergarten (KG)'};
  function className(id) {
    if (CLASS_NAMES[id]) return CLASS_NAMES[id];
    var m = /^cls(\d+)$/.exec(id);
    return m ? 'Class ' + m[1] : '';
  }
  function offlinePanel() {
    var list = document.querySelector('.sb-off-overlay .sb-off-list');
    if (!list) return;
    Array.prototype.forEach.call(list.querySelectorAll(':scope > details'), function (d) {
      var sum = d.querySelector(':scope > summary'), node = sum && sum.firstChild;
      if (node && node.nodeType === 3 && !d.hasAttribute('data-sbfix-named')) {
        var full = className(node.nodeValue.trim());
        if (full) node.nodeValue = full + ' ';
        d.setAttribute('data-sbfix-named', '1');
      }
      var boxes = d.querySelectorAll('input[data-id]:not([disabled])');
      if (boxes.length < 2 || d.querySelector(':scope > .sbfix-all')) return;
      var lab = document.createElement('label');
      lab.className = 'sb-off-row sbfix-all';
      lab.innerHTML = '<input type="checkbox"> <span class="sb-off-name"><b>Select all</b></span>';
      var all = lab.querySelector('input');
      var busy = false;
      all.addEventListener('change', function () {
        var v = all.checked;
        busy = true;
        Array.prototype.forEach.call(d.querySelectorAll('input[data-id]:not([disabled])'), function (b) {
          if (b.checked !== v) { b.checked = v; b.dispatchEvent(new Event('change', {bubbles: true})); }
        });
        busy = false;
      });
      d.addEventListener('change', function (e) {
        if (e.target === all || busy) return;
        var bs = d.querySelectorAll('input[data-id]:not([disabled])');
        all.checked = Array.prototype.every.call(bs, function (b) { return b.checked; });
      });
      sum.insertAdjacentElement('afterend', lab);
    });
  }
  new MutationObserver(function (muts) {
    for (var i = 0; i < muts.length; i++) if (muts[i].target.closest && muts[i].target.closest('.sb-off-overlay')) { offlinePanel(); return; }
  }).observe(document.documentElement, {childList: true, subtree: true});
})();
