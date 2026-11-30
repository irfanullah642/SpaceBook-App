/* Free MCQ allowance in Tests Preps (2026-11-20): a visitor without an account may answer 10 test MCQs, a free account 50, the Test
 * Preparation plan has no limit. The numbers come from the server (config spacebook.demo_limits / free_limits, metric prep_q) through
 * SBAccess; each new question is spent ON THE SERVER with SBAccess.useQuestion('prep_q', key), which refuses once the limit is reached.
 *
 * The Tests Preps page (public/sb-pastprep.js) is not edited: this listens before it (capture phase) on its answer buttons
 * ([data-act="ans"] inside .sbpp). Answered questions are disabled buttons, so only a first answer is counted.
 * When the allowance is used up: a visitor without an account is offered a free account, a signed-in user the plans window. */
(function () {
  'use strict';
  var seen = {};          // questions already counted in this page (the server also ignores a question it has seen)

  function keyOf(b) {
    var box = b.closest('.sbpp-card') || b.closest('.sbpp-opts') || b.parentNode;
    var text = (box && box.textContent || '').replace(/\s+/g, ' ').slice(0, 300);
    var h = 0;
    for (var i = 0; i < text.length; i++) h = (h * 31 + text.charCodeAt(i)) | 0;
    return 'tp:' + (b.getAttribute('data-kind') || '') + ':' + (h >>> 0).toString(36);
  }

  function blocked() {
    var A = window.SBAccess;
    var demo = !!(A.isDemo && A.isDemo());
    var lim = 10;
    try { lim = A.free('prep_q').limit; } catch (e) { /* default */ }
    if (demo && window.SBSignIn) {
      window.SBSignIn.open('register', { msg: 'You have used your ' + lim + ' free MCQs. Create a free account to practise up to 50, or choose a plan for unlimited practice.' });
    } else {
      A.paywall('prep_q', {});
    }
  }

  window.SBMcqLimit = {blocked: function () { if (window.SBAccess) blocked(); }};   // the Tests Preps screens ask before a test starts (sb-pastprep.js prepBlocked)

  window.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-act="ans"]');
    if (!b || b.disabled || !b.closest('.sbpp')) return;
    var A = window.SBAccess;
    if (!A || !A.useQuestion || !A.free) return;
    var ctx = {}; try { ctx = (window.__sbppCtx && window.__sbppCtx()) || {}; } catch (err) { ctx = {}; }
    try { if (A.unlimited && A.unlimited('prep_q', ctx)) return; } catch (err) { return; }
    var key = keyOf(b);
    if (seen[key]) return;
    var f; try { f = A.free('prep_q'); } catch (err) { return; }
    if (f && f.used >= f.limit) { e.preventDefault(); e.stopImmediatePropagation(); blocked(); return; }
    seen[key] = 1;
    // let the answer show now; the server counts it (offline: counted on this device and sent later)
    A.useQuestion('prep_q', key, ctx).then(function (r) { if (r && r.allowed === false) delete seen[key]; }, function () { /* counted later */ });
  }, true);
})();
