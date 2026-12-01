/* SpaceBook icon set (2026-11-21): ONE line-icon style for every menu, header, bar and button of the website, the style of the header's
   icon row (24x24 grid, 1.9 stroke, round ends, no fill, colour from the text). The Android app draws the same paths
   (android-work/.../ui/components/SbIcons.kt), so the two look alike.
     SBIcons.svg(name, size)   the <svg> markup of one icon (size in px, 22 if left out)
     SBIcons.has(name)
   The page's own markup still carries emoji in a few places (side menu, header buttons, Home tabs, the Report button, links other scripts
   add): those are swapped for the line icons here, and again whenever a script draws them anew. Loaded before the other sb-* scripts. */
(function () {
  'use strict';
  if (window.SBIcons) return;

  var P = {
    'home': '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9v11h5v-6h4v6h5V9"/>',
    'subjects': '<path d="M12 6.5C10 5 7 4.5 3 5v13c4-.5 7 0 9 1.5 2-1.5 5-2 9-1.5V5c-4-.5-7 0-9 1.5Z"/><path d="M12 6.5v13"/>',
    'tests-preps': '<rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="m9 12 2 2 4-4"/><path d="M9 17h6"/>',
    'papers': '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8Z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h4"/>',
    'create-test': '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
    'assistant': '<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20.5l1.4-4.9A8 8 0 1 1 21 12Z"/><path d="M8.5 12h.01M12 12h.01M15.5 12h.01"/>',
    'study-plan': '<rect x="3.5" y="5" width="17" height="15.5" rx="2"/><path d="M8 3v4M16 3v4M3.5 10h17"/><path d="M8 14h3v3H8z"/>',
    'games': '<path d="M7 8h10a4 4 0 0 1 4 4v1.5a3.5 3.5 0 0 1-6.3 2.1L14 15h-4l-.7.6A3.5 3.5 0 0 1 3 13.5V12a4 4 0 0 1 4-4Z"/><path d="M8 11v3M6.5 12.5h3"/><path d="M15.5 12h.01M17.5 13.5h.01"/>',
    'grammar-stats': '<path d="M10 4.5a2 2 0 1 1 4 0V6h4a1 1 0 0 1 1 1v4h-1.5a2 2 0 1 0 0 4H19v4a1 1 0 0 1-1 1h-4v-1.5a2 2 0 1 0-4 0V20H6a1 1 0 0 1-1-1v-4h1.5a2 2 0 1 0 0-4H5V7a1 1 0 0 1 1-1h4Z"/>',
    'saved': '<path d="M7 3.5h10a1 1 0 0 1 1 1V21l-6-4-6 4V4.5a1 1 0 0 1 1-1Z"/>',
    'feedback': '<path d="M20 4H4a1 1 0 0 0-1 1v11a1 1 0 0 0 1 1h4l4 3.5 4-3.5h4a1 1 0 0 0 1-1V5a1 1 0 0 0-1-1Z"/><path d="M7.5 9h9M7.5 12.5h6"/>',
    'report': '<path d="M5 21V4"/><path d="M5 4h12l-2.5 4.5L17 13H5"/>',
    'search': '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
    'download': '<path d="M12 4v11"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/>',
    'menu': '<path d="M4 6h16M4 12h16M4 18h16"/>',
    'user': '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    'privacy': '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
    'terms': '<path d="M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z"/><path d="M9 8h6M9 12h6M9 16h4"/>',
    'contact': '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>',
    'about': '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',
    'jobs': '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M9 7V5a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2M3 13h18"/>',
    'news': '<path d="M4 5h13v14H6a2 2 0 0 1-2-2Z"/><path d="M17 9h3v8a2 2 0 0 1-2 2"/><path d="M7.5 9h6M7.5 12.5h6M7.5 16h4"/>',
    'stats': '<path d="M4 20h16"/><path d="M7 16v-5M12 16V7M17 16v-8"/>',
    'project': '<path d="m12 3 9 5-9 5-9-5Z"/><path d="m3 13 9 5 9-5"/>',
    'back': '<path d="M19 12H5"/><path d="m11 18-6-6 6-6"/>',
    'forward': '<path d="m9 18 6-6-6-6"/>',
    'plus': '<path d="M12 5v14M5 12h14"/>',
    'close': '<path d="M18 6 6 18M6 6l12 12"/>',
    'settings': '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z"/>',
    'login': '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><path d="m10 17 5-5-5-5"/><path d="M15 12H3"/>',
    'logout': '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
    'delete': '<path d="M4 7h16"/><path d="M10 11v6M14 11v6"/><path d="m6 7 1 13a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1l1-13"/><path d="M9 7V4h6v3"/>',
    'more': '<circle cx="5" cy="5" r="1.7" fill="currentColor" stroke="none"/><circle cx="12" cy="5" r="1.7" fill="currentColor" stroke="none"/><circle cx="19" cy="5" r="1.7" fill="currentColor" stroke="none"/><circle cx="5" cy="12" r="1.7" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="1.7" fill="currentColor" stroke="none"/><circle cx="19" cy="12" r="1.7" fill="currentColor" stroke="none"/><circle cx="5" cy="19" r="1.7" fill="currentColor" stroke="none"/><circle cx="12" cy="19" r="1.7" fill="currentColor" stroke="none"/><circle cx="19" cy="19" r="1.7" fill="currentColor" stroke="none"/>'
  };
  P.library = P.subjects;

  function svg(name, size) {
    var d = P[name];
    if (!d) return '';
    var s = size || 22;
    return '<svg class="sbi sbi-' + name + '" viewBox="0 0 24 24" width="' + s + '" height="' + s + '" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">' + d + '</svg>';
  }
  window.SBIcons = { svg: svg, has: function (n) { return !!P[n]; }, names: function () { return Object.keys(P); } };

  // ── the page's emoji → line icons ──────────────────────────────────────────
  var LEGAL = { sbPrivacyNav: 'privacy', sbTermsNav: 'terms', sbContactNav: 'contact', sbAboutNav: 'about' };
  var HOME_TAB = { feed: 'jobs', mine: 'stats', project: 'project' };
  var LEAD;
  try { LEAD = new RegExp('^\\s*(?:\\p{Extended_Pictographic}|\\p{Emoji_Presentation})[\\uFE0F\\u200D\\p{Extended_Pictographic}]*\\s*', 'u'); }
  catch (e) { LEAD = /^\s*(?:[\uD83C-\uD83E][\uDC00-\uDFFF]|[☀-➿])[️]?\s*/; } // older browsers: no \p{} in patterns

  function put(el, name, size) {
    if (!el || el.getAttribute('data-sbi') === name || !P[name]) return;
    el.innerHTML = svg(name, size);
    el.setAttribute('data-sbi', name);
  }
  // a button whose text starts with an emoji ("📊 My Stats"): the emoji becomes an icon span in front of the words
  function lead(el, name, size) {
    if (!el || el.querySelector('.sbi')) return;
    var t = el.firstChild;
    if (!t || t.nodeType !== 3 || !LEAD.test(t.nodeValue)) return;
    t.nodeValue = t.nodeValue.replace(LEAD, '');
    var s = document.createElement('span');
    s.className = 'sbi-lead';
    s.innerHTML = svg(name, size);
    el.insertBefore(s, t);
  }

  function upgrade() {
    var q = function (sel) { return document.querySelectorAll(sel); };
    Array.prototype.forEach.call(q('.nav-link > .nav-icon'), function (ic) {
      var a = ic.parentNode;
      var name = a.getAttribute('data-page') || LEGAL[a.id] || (a.hasAttribute('data-sbfb') ? 'feedback' : '');
      if (name) put(ic, name, 20);
    });
    Array.prototype.forEach.call(q('.nav-tab[data-page] > .nav-icon'), function (ic) {
      if (!ic.querySelector('svg')) put(ic, ic.parentNode.getAttribute('data-page'), 20);
    });
    Array.prototype.forEach.call(q('.nav-back-arrow'), function (ic) { put(ic, 'back', 18); });
    Array.prototype.forEach.call(q('.header-search-icon'), function (ic) { put(ic, 'search', 18); });
    var fb = document.querySelector('#sbFeedbackBtn > span[aria-hidden]');
    if (fb) put(fb, 'feedback', 22);
    var off = document.querySelector('#sbOffBtn > span[aria-hidden]');
    if (off) put(off, 'download', 20);
    Array.prototype.forEach.call(q('.sbfb-flag-icon'), function (ic) { put(ic, 'report', 18); });
    Array.prototype.forEach.call(q('.hcb-tab[data-home-tab]'), function (b) {
      var n = HOME_TAB[b.getAttribute('data-home-tab')]; if (n) lead(b, n, 18);
    });
    Array.prototype.forEach.call(q('.sbfh-stats-chip'), function (b) { lead(b, 'stats', 16); });
  }

  var css = document.createElement('style');
  css.id = 'sbIconsCss';
  css.textContent = [
    'svg.sbi{display:block;flex:none}',
    '.nav-link>.nav-icon[data-sbi]{display:inline-flex;align-items:center;justify-content:center;width:22px;height:22px;font-size:0}',
    '.nav-tab>.nav-icon[data-sbi],.nav-back-arrow[data-sbi]{display:inline-flex;align-items:center;font-size:0}',
    '.header-search-icon[data-sbi]{display:inline-flex;align-items:center;font-size:0;top:50%;transform:translateY(-50%);color:#65676b}',
    '#sbFeedbackBtn>span[data-sbi],#sbOffBtn>span[data-sbi]{display:inline-flex;font-size:0}',
    '#top-header #sbFeedbackBtn{color:#050505}',
    '.sbfb-flag-icon[data-sbi]{display:inline-flex;font-size:0}',
    '.sbi-lead{display:inline-flex;vertical-align:-3px;margin-inline-end:6px}',
    '.sbi-lead svg.sbi{display:inline-block}'
  ].join('\n');
  (document.head || document.documentElement).appendChild(css);

  var queued = false;
  function soon() { if (queued) return; queued = true; (window.requestAnimationFrame || setTimeout)(function () { queued = false; upgrade(); }); }
  function start() {
    upgrade();
    if (window.MutationObserver && document.body) new MutationObserver(soon).observe(document.body, { childList: true, subtree: true });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
