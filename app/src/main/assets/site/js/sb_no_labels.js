/* sb_no_labels.js — answers show no "SpaceBook answer (the textbook prints no answers):" label and no "SpaceBook explanation · not printed in the
 * textbook" note (owner, 2026-11-04: "remove ... from across the project from all answers"). js/sb_solve.js leaves them out of its own answers; this
 * catches every other reader that prints them from the book data (Class 12 study views, Biology 10, English, Pakistan Studies, Urdu, test prep).
 * Only the label is taken away; the answer itself stays. A note that held nothing but the label is hidden. */
(function () {
  'use strict';
  if (window.SBNoLabels) return;
  const LEAD = /^(\s*(?:[📖✅]\s*)?)SpaceBook\s+(?:model\s+)?(?:answer|explanation)(?:\s*\((?:the textbook prints no answers?|not printed in the textbook)\))?\s*[:：]\s*/iu;
  const NOTE = /^\s*SpaceBook\s+(?:model\s+)?(?:answer|explanation)\s*(?:[·•\-–(]\s*)?not printed in the textbook\)?\s*$/i;
  const HINT = /SpaceBook\s+(?:model\s+)?(?:answer|explanation)/i;
  function clean(root) {
    if (!root || !root.textContent || !HINT.test(root.textContent)) return;
    const walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    const hits = [];
    for (let n = walk.nextNode(); n; n = walk.nextNode()) if (HINT.test(n.data)) hits.push(n);
    hits.forEach(n => {
      const el = n.parentElement;
      if (!el || el.closest('script, style, textarea, input')) return;
      if (NOTE.test(n.data)) {
        n.data = '';
        const box = el.closest('p, small, div, span');
        if (box && !box.textContent.trim()) box.hidden = true;
        return;
      }
      n.data = n.data.replace(LEAD, '$1');
    });
  }
  let queue = [], timer = 0;
  new MutationObserver(recs => {
    recs.forEach(r => r.addedNodes.forEach(n => { if (n.nodeType === 1) queue.push(n); else if (n.nodeType === 3 && n.parentElement) queue.push(n.parentElement); }));
    if (!timer) timer = setTimeout(() => { timer = 0; const q = queue; queue = []; q.forEach(n => { if (n.isConnected) clean(n); }); }, 30);
  }).observe(document.documentElement, {childList: true, subtree: true});
  if (document.body) clean(document.body);
  window.SBNoLabels = {clean};
})();
