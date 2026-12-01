/* SpaceBook mobile layer (behaviour). On phone widths the chapter list is one bar that opens on tap and closes after a chapter is picked
   or a tap elsewhere. Works with the original page by event delegation, so it survives the original code redrawing the reader. */
(function () {
  'use strict';
  // runs once even if the page names this file twice (every listener below would otherwise be added twice)
  if (window.__sbMobileLayer) return;
  window.__sbMobileLayer = true;
  var phone =function () { return window.matchMedia && window.matchMedia('(max-width: 760px)').matches; };

  document.addEventListener('click', function (e) {
    if (!phone()) return;
    var t = e.target;
    if (!t || !t.closest) return;
    var bar = t.closest('.math-ch-sidebar');
    if (bar) {
      var head = t.closest('.math-ch-sidebar-header');
      if (head && !t.closest('.math-sidebar-back-btn, .sb-rail-btn')) {
        bar.classList.toggle('sbm-open');
        return;
      }
      if (t.closest('.math-ch-btn')) {          // a chapter was chosen: close the list and show the lesson from its top
        bar.classList.remove('sbm-open');
        var sc = document.getElementById('subjTabContent');
        if (sc) setTimeout(function () { sc.scrollTop = 0; }, 60);
        return;
      }
      return;
    }
    document.querySelectorAll('.math-ch-sidebar.sbm-open').forEach(function (b) { b.classList.remove('sbm-open'); });
  }, true);

  // Reading mode: scrolling the lesson folds the top boxes away (CSS .sbm-compact); the top of the lesson, or a tap on the title bar, brings them back.
  var pinned = false;
  document.addEventListener('scroll', function (e) {
    var sc = e.target;
    if (!sc || sc.id !== 'subjTabContent' || !phone()) return;
    var host = sc.closest('.math-unified-view');
    if (!host) return;
    var y = sc.scrollTop;
    if (y < 12) { pinned = false; host.classList.remove('sbm-compact'); }
    else if (y > 90 && !pinned) host.classList.add('sbm-compact');
  }, true);
  document.addEventListener('click', function (e) {
    if (!phone() || !e.target || !e.target.closest) return;
    var bar = e.target.closest('.sbm-compact .math-compact-header-bar');
    if (bar) { pinned = true; bar.closest('.math-unified-view').classList.remove('sbm-compact'); }
  }, true);

  // the lesson tab that is chosen stays fully inside the scrolling tab row (a tab cut off at the edge looked unselected)
  function showActiveTab() {
    if (!phone()) return;
    var t = document.querySelector('.math-nav-tabs .math-top-tab.active, .math-nav-tabs .math-tab-btn.active');
    var row = t && t.closest('.math-nav-tabs');
    if (!row) return;
    var a = t.getBoundingClientRect(), r = row.getBoundingClientRect();
    if (a.left < r.left + 8 || a.right > r.right - 24) row.scrollLeft += (a.left + a.width / 2) - (r.left + r.width / 2);
  }
  document.addEventListener('click', function (e) {
    if (e.target && e.target.closest && e.target.closest('.math-nav-tabs')) setTimeout(showActiveTab, 120);
  }, true);
  setTimeout(showActiveTab, 2500);

  // App look: a bottom bar like the app's (Home, Library, Tests, Ask AI, News Feed: five). Each page button clicks the site's own
  // menu link, so the sections open exactly as from the side menu. Ask AI opens the Ask SpaceBook panel (sb-assistant.js) and Report the
  // screenshot report (js/sb_feedback.js); their floating buttons are hidden on phones (sb-mobile.css), so nothing covers the page.
  // The bar stays while a book is open too (the reader is made shorter to sit above it); only full screen hides it. Not in the Android app.
  (function tabbar() {
    if (window.SBHost || /\bwv\b/.test(navigator.userAgent)) return;
    // icons: the line icons of the header (sb-icons.js); the emoji are only a fallback if that file did not load
    var items = [['home', '🏠', 'Home', 'home'], ['subjects', '📚', 'Library', 'subjects'], ['tests-preps', '📝', 'Tests', 'tests-preps'], ['ask', '💬', 'Ask AI', 'assistant'], ['feed', '💼', 'Jobs', 'jobs']];   // five buttons, not seven (Irfan, 2026-11-26): no Menu button (the menu is the icon at the top left); Study Plan and Report are in that side menu
    var icon = function (it) { return (window.SBIcons && window.SBIcons.svg(it[3], 22)) || it[1]; };
    var bar = null;
    function build() {
      if (bar || !document.body) return;
      bar = document.createElement('nav'); bar.id = 'sbmTabbar'; bar.setAttribute('aria-label', 'Main');
      bar.innerHTML = items.map(function (it) {
        return '<button type="button" data-p="' + it[0] + '"><span class="sbm-ic" aria-hidden="true">' + icon(it) + '</span><span>' + it[2] + '</span></button>';
      }).join('');
      document.body.appendChild(bar);
      bar.addEventListener('click', function (e) {
        var b = e.target.closest('button'); if (!b) return;
        var p = b.getAttribute('data-p');
        if (p === 'menu') { var h = document.getElementById('hamburger'); if (h) h.click(); return; }
        if (p === 'feed') { var nf = document.querySelector('.nav-link[data-page="home"]'); if (nf) nf.click(); setTimeout(update, 60); return; }
        if (p === 'ask') { if (window.SBAssistant) window.SBAssistant.toggle(); else if (typeof window.renderTutor === 'function') window.renderTutor(); setTimeout(update, 60); return; }
        if (p === 'report') {
          if (window.SBFeedback && window.SBFeedback.openScreenshotReport) window.SBFeedback.openScreenshotReport();
          else { var f = document.getElementById('sbfbFloatBtn'); if (f) f.click(); }
          return;
        }
        var a = document.querySelector('.nav-link[data-page="' + p + '"]'); if (a) a.click();
        setTimeout(update, 60);
      });
    }
    // a book in full screen covers the whole phone: no bar over it
    function fullScreen() { return !!(document.fullscreenElement || document.querySelector('.sb-fs-fallback')); }
    function update() {
      if (!phone()) { document.documentElement.classList.remove('sbm-tabbar'); return; }
      build(); if (!bar) return;
      document.documentElement.classList.toggle('sbm-tabbar', !fullScreen());
      var act = document.querySelector('.nav-link.active'), page = act && act.getAttribute('data-page');
      var asking = !!(window.SBAssistant && window.SBAssistant.isOpen);
      Array.prototype.forEach.call(bar.querySelectorAll('button'), function (b) {
        var p = b.getAttribute('data-p');
        var on = p === 'ask' ? asking : (!asking && (p === 'feed' ? page === 'home' : p === page));
        b.classList.toggle('on', on);
        if (on) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
      });
    }
    var t = null;
    function later() { clearTimeout(t); t = setTimeout(update, 120); }
    function start() {
      update();
      new MutationObserver(function (m) {
        for (var i = 0; i < m.length; i++) if (!(bar && bar.contains(m[i].target))) { later(); return; }
      }).observe(document.getElementById('main-wrapper') || document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
      window.addEventListener('resize', later);
      // full screen on and off, and the Ask panel closing (its ✕, the backdrop, Escape, a swipe) re-mark the bar
      document.addEventListener('fullscreenchange', later);
      document.addEventListener('sb-fs-change', later);
      ['click', 'keyup', 'touchend'].forEach(function (ev) { document.addEventListener(ev, later, true); });
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
  })();

  // A finger swipe left / right on a main page opens the next / previous header tab, in the header's order (Irfan, 2026-11-22; the app does
  // the same in AppNav.kt / TabSwipe.kt). Phones only, not in the Android app. Never inside a book being read, a box that scrolls sideways
  // (carousels, tables, the lesson tab row), a form field, the header, the bottom bar or an open panel; only a quick, clearly sideways swipe.
  (function tabSwipe() {
    if (window.SBHost || /wv/.test(navigator.userAgent)) return;
    var start = null;
    function sideways(el) {
      for (; el && el !== document.body && el.nodeType === 1; el = el.parentElement) {
        if (el.scrollWidth > el.clientWidth + 2) {
          var ox = getComputedStyle(el).overflowX;
          if (ox === 'auto' || ox === 'scroll') return true;
        }
      }
      return false;
    }
    function blocked(t) {
      if (!t || !t.closest) return true;
      if (t.closest('.math-unified-view, .sb-fs-host, input, textarea, select, [contenteditable="true"], canvas, video, iframe, #top-header, #sbmTabbar, #sidebar, .sidebar.open, [role="dialog"], .sbas-panel, .modal, [data-no-tab-swipe]')) return true;
      if (window.SBAssistant && window.SBAssistant.isOpen) return true;
      return sideways(t);
    }
    function tabs() {
      return Array.prototype.filter.call(document.querySelectorAll('#headerNavTabs .nav-tab'), function (t) {
        return t.classList.contains('sbhm-off') || getComputedStyle(t).display !== 'none';   // tabs moved into More still count
      });
    }
    document.addEventListener('touchstart', function (e) {
      start = null;
      if (!phone() || e.touches.length !== 1 || blocked(e.target)) return;
      var p = e.touches[0];
      start = { x: p.clientX, y: p.clientY, t: Date.now() };
    }, { passive: true, capture: true });
    document.addEventListener('touchmove', function (e) { if (start && e.touches.length > 1) start = null; }, { passive: true, capture: true });
    document.addEventListener('touchend', function (e) {
      var s = start; start = null;
      if (!s || !e.changedTouches.length) return;
      var p = e.changedTouches[0], dx = p.clientX - s.x, dy = p.clientY - s.y;
      if (Date.now() - s.t > 700 || Math.abs(dx) < 70 || Math.abs(dx) < 2.2 * Math.abs(dy)) return;
      var sel = window.getSelection && String(window.getSelection()); if (sel) return;   // selecting text, not swiping
      var list = tabs(), i = -1;
      for (var k = 0; k < list.length; k++) if (list[k].classList.contains('active')) i = k;
      if (i < 0) return;
      var next = list[i + (dx < 0 ? 1 : -1)];
      if (next) { next.click(); window.scrollTo(0, 0); }
    }, { passive: true, capture: true });
  })();

  // sb-pages disabled so main tabs (Lessons, Exercises, SLOs & MCQs) always remain visible and accessible
  document.documentElement.classList.remove('sbpg-on');
  var oldScript = document.getElementById('sbPagesJs');
  if (oldScript) oldScript.remove();
})();
