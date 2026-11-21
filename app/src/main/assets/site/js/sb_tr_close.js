/* sb_tr_close.js — a close (×) button on every open translation box (owner, 2026-11-04: "there should be a close button with which i can close
 * the translation window"). Covers the sentence boxes of the page books (.m6-tr, js/math6_reader.js), the Urdu / Pashto / Arabic drawers
 * (.sb-tri-drawer, js/sb_trilingual.js) and the older sentence boxes ([id^="sent-trans-"]). Clicking the sentence again still closes it too.
 * The box is filled again each time it opens, so the button is (re)added after every click that may have opened one. */
(function () {
  'use strict';
  if (window.SBTrClose) return;
  const PANELS = '.m6-tr:not([hidden]), .sb-tri-drawer:not([hidden]), [id^="sent-trans-"]:not([hidden])';
  const css = `.sb-tr-close{position:absolute;top:.35rem;inset-inline-end:.4rem;z-index:3;width:1.9rem;height:1.9rem;display:grid;place-items:center;
    border:0;border-radius:50%;background:#fff;color:#475569;font:700 1.15rem/1 system-ui,sans-serif;cursor:pointer;box-shadow:0 1px 4px rgba(15,23,42,.25)}
    .sb-tr-close:hover{background:#fee2e2;color:#b91c1c}.sb-tr-close:focus-visible{outline:3px solid #2563eb;outline-offset:1px}
    .sb-tr-has-close{position:relative;padding-inline-end:2.6rem!important}`;
  function addCss() { if (document.getElementById('sb-tr-close-css')) return; const s = document.createElement('style'); s.id = 'sb-tr-close-css'; s.textContent = css; document.head.appendChild(s); }
  const shown = p => !p.hidden && p.offsetParent !== null;
  function ensure() {
    document.querySelectorAll(PANELS).forEach(p => {
      if (!shown(p) || p.querySelector(':scope > .sb-tr-close')) return;
      addCss();
      const b = document.createElement('button');
      b.type = 'button'; b.className = 'sb-tr-close'; b.textContent = '×';
      b.title = 'Close the translation'; b.setAttribute('aria-label', 'Close the translation');
      p.classList.add('sb-tr-has-close');
      p.insertBefore(b, p.firstChild);
    });
  }
  document.addEventListener('click', e => {
    const b = e.target.closest && e.target.closest('.sb-tr-close');
    if (b) {
      e.preventDefault(); e.stopPropagation();
      const p = b.parentElement;
      p.hidden = true;
      // the sentence the box belongs to says it is closed again (js/sb_trilingual.js, js/math6_reader.js)
      const s = p.previousElementSibling;
      if (s && s.getAttribute('aria-expanded') === 'true') s.setAttribute('aria-expanded', 'false');
      document.querySelectorAll('.sb-tri-target[aria-expanded="true"]').forEach(t => {
        if (!(t._sbTriBoxes || []).some(x => x.isConnected && !x.hidden)) t.setAttribute('aria-expanded', 'false');
      });
      return;
    }
    setTimeout(ensure, 0);
  }, true);
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') { const open = [...document.querySelectorAll(PANELS)].filter(shown); if (open.length) open[open.length - 1].hidden = true; return; }
    if (e.key === 'Enter' || e.key === ' ') setTimeout(ensure, 0);
  });
  window.SBTrClose = {ensure};
})();
