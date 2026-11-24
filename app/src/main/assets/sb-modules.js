/* Modules switched off for now (Irfan, 2026-11-20: Games comes back later; Papers back on 2026-11-24 with the new Paper Studio, js/sb_paper.js). The modules' own code stays as it is; this file only
   takes away every way a student reaches them. To turn one back on, set it to true below (and Features.kt in the Android app).
   Loaded before sb-header-menu.js and sb-home-fb.js so the header, its More menu and Home are built without the hidden tabs. */
(function () {
  'use strict';
  var F = window.SB_FEATURES = Object.assign({ papers: true, games: false }, window.SB_FEATURES || {});
  var off = Object.keys(F).filter(function (k) { return !F[k]; });
  // Create Test was removed from SpaceBook (Irfan, 2026-11-24): a copy of the page that still lists it shows no tab, and #create-test opens Home
  (function () {
    var drop = function () { document.querySelectorAll('[data-page="create-test"],[data-sbhm-page="create-test"],[data-sbfh-page="create-test"]').forEach(function (el) { el.parentNode && el.parentNode.removeChild(el); }); };
    drop(); document.addEventListener('DOMContentLoaded', drop);
    var st2 = document.createElement('style'); st2.textContent = '[data-page="create-test"],[data-sbhm-page="create-test"],[data-sbfh-page="create-test"]{display:none!important}'; (document.head || document.documentElement).appendChild(st2);
    var home = function () { if ((location.hash || '') === '#create-test') { try { history.replaceState(null, '', location.pathname + location.search); } catch (e) { /* ignore */ } if (typeof window.renderPage === 'function') window.renderPage('home'); } };
    if ((location.hash || '') === '#create-test') { try { history.replaceState(null, '', location.pathname + location.search); } catch (e) { location.hash = ''; } }
    window.addEventListener('hashchange', home);
    try { Object.defineProperty(window, 'renderCreateTest', { configurable: true, get: function () { return function () { if (typeof window.renderPage === 'function') window.renderPage('home'); }; }, set: function () {} }); } catch (e) { /* ignore */ }
  })();

  if (!off.length) return;
  var root = document.documentElement;
  off.forEach(function (k) { root.classList.add('sb-off-' + k); });

  // anything still drawn later (Home shortcuts, the board centre's Papers button, a page's Games button) is hidden by these rules
  var css = '';
  if (!F.papers) {
    css += '.sb-off-papers [data-page="papers"],.sb-off-papers [data-sbhm-page="papers"],.sb-off-papers [data-sbfh-page="papers"],' +
      '.sb-off-papers .bise-btn[data-bise="papers"],.sb-off-papers #paperStatisticalHeader{display:none!important}';
  }
  if (!F.games) {
    css += '.sb-off-games [data-page="games"],.sb-off-games [data-sbhm-page="games"],.sb-off-games [data-sbfh-page="games"],' +
      '.sb-off-games .sb-pt-game,.sb-off-games .sb-pt:not(:has(.sb-pt-tab:not(.sb-pt-game))){display:none!important}';
  }
  var st = document.createElement('style');
  st.id = 'sb-modules-off';
  st.textContent = css;
  (document.head || root).appendChild(st);

  // the header tabs and side-menu links go away before the header menu measures them (no gap, no empty More item)
  off.forEach(function (k) {
    document.querySelectorAll('[data-page="' + k + '"]').forEach(function (el) { el.parentNode && el.parentNode.removeChild(el); });
  });

  // a link or bookmark to #papers / #games opens Home instead (app.js reads the address when the page has loaded)
  function blocked() { return off.indexOf((location.hash || '').replace('#', '')) >= 0; }
  if (blocked()) { try { history.replaceState(null, '', location.pathname + location.search); } catch (e) { location.hash = ''; } }
  window.addEventListener('hashchange', function () {
    if (!blocked()) return;
    try { history.replaceState(null, '', location.pathname + location.search); } catch (e) { /* ignore */ }
    if (typeof window.renderPage === 'function') window.renderPage('home');
  });

  // and every call that would open them from code lands on Home
  function toHome() { try { if (typeof window.setActiveNav === 'function') window.setActiveNav('home'); if (typeof window.renderPage === 'function') window.renderPage('home'); } catch (e) { /* ignore */ } }
  function guard(name, fn) {
    var cur = window[name];
    try {
      Object.defineProperty(window, name, { configurable: true, get: function () { return fn; }, set: function (v) { cur = v; } });
    } catch (e) { /* ignore */ }
  }
  if (!F.papers) {
    guard('renderPapersView', toHome);
  }
  if (!F.games) {
    guard('renderGames', toHome);
    if (window.SBGames) window.SBGames.open = toHome;
    // a page's Games button is never drawn: the page tabs ask SBSacred.noGames() (js/sb_sacred.js), so it answers yes for every book
    var sacred = window.SBSacred;
    var patch = function (s) { if (s && !s.__sbGamesOff) { s.noGames = function () { return true; }; s.__sbGamesOff = true; } return s; };
    patch(sacred);
    try {
      Object.defineProperty(window, 'SBSacred', { configurable: true, get: function () { return sacred; }, set: function (v) { sacred = patch(v); } });
    } catch (e) { /* ignore */ }
  }
})();
