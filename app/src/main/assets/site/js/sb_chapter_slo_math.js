/* sb_chapter_slo_math.js — the hand-written Board SLO sets of js/chapter_slo/<class>_math.js in the Mathematics views (owner fix #35).
 *
 *  js/sb_chapter_slo.js draws the tab for chapters opened through switchSubjectTab. Mathematics chapters may instead open in the
 *  Maths view (openMathView -> switchMathTab -> renderMathSLOs, with the class readers js/math11_reader.js, js/math12_class9_view.js …
 *  wrapping renderMathSLOs). This outermost wrapper shows CHAPTER_SLO_<CLASS>_MATH[unit] there when the chapter has a set, so the tab
 *  holds conceptual questions rather than copies of the textbook exercise; a unit without a set keeps what it showed before.
 *  Loads after js/sb_chapter_slo.js and every Maths reader. */
(function () {
  'use strict';
  if (window.SBChapterSLOMath || !window.SBChapterSLO || typeof SBHooks === 'undefined' || typeof window.renderMathSLOs !== 'function') return;

  function bankOf(ch) {
    const cls = state.mathClassId || state.selectedClass;
    if (!cls || !ch) return null;
    const all = window['CHAPTER_SLO_' + String(cls).toUpperCase() + '_MATH'];
    const set = all && all[String(ch.number != null ? ch.number : ch.num)];
    if (!set) return null;
    const m = set.m || [], s = set.s || [], l = set.l || [];
    return m.length + s.length + l.length ? {m, s, l, total: m.length + s.length + l.length} : null;
  }

  SBHooks.use('renderMathSLOs', function (next) { return function (ch) {
    const bank = bankOf(ch);
    if (!bank) return next.apply(this, arguments);
    if (SBChapterSLO.addCss) SBChapterSLO.addCss();
    // the sub-tab buttons of SBChapterSLO.html go back through switchSubjectTab: here they must redraw the Maths tab
    return SBChapterSLO.html(bank, {subjKey: 'math', title: ch.title || '', unit: 'Unit ' + (ch.number != null ? ch.number : ch.num)})
      .replace(/sbChapterSloCategory\(/g, 'sbChapterSloMathCategory(');
  }; }, {id: 'sb_chapter_slo_math.js'});

  window.sbChapterSloMathCategory = function (cat) {
    state.sbCsloCat = cat;
    if (typeof switchMathTab === 'function') switchMathTab('slos', true);
  };

  // the tab's name shows how many questions it holds, as in every other subject
  if (typeof window.renderMathChapter === 'function') {
    SBHooks.use('renderMathChapter', function (next) { return function (index) {
      const out = next.apply(this, arguments);
      try {
        const ch = getMathChapterList()[index] || getMathChapterList()[0];
        const bank = bankOf(ch);
        const btn = bank && document.querySelector('#mathTopicArea .math-tab-btn[data-tab="slos"]');
        if (btn) btn.textContent = '🎯 4. Board SLO Based & MCQs, SQs and LQs (' + bank.total + ')';
      } catch (e) { /* the count is an extra: never block the chapter */ }
      return out;
    }; }, {id: 'sb_chapter_slo_math.js (tab count)'});
  }

  window.SBChapterSLOMath = {bankOf};
})();
