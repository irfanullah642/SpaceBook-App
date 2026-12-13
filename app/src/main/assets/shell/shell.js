/* The SpaceBook app shows the live website (https://spacebook.pk/) exactly as a phone browser does (ui/shell/WebShell.kt).
 * This script runs on every page of the site inside the app, before the site's own scripts, and only adds what a WebView cannot do by itself:
 *  - "Continue with Google": Google refuses its sign-in window inside apps, so the phone's own Google account picker is used (SBShell.google)
 *    and the ID token goes to the same api/auth.php?action=social_login the website uses.
 *  - files the site saves (PDFs, papers, data downloads made in the page as blob:/data: links) go to the phone's Downloads (SBShell.saveFile).
 *  - window.print() opens Android's print window (SBShell.print), as Chrome does.
 *  - a Google Play purchase made from /plans is confirmed with the server under this page's sign-in (SBShellPurchase).
 * Nothing here changes how the site looks. */
(function () {
  'use strict';
  if (window.__sbShell || !window.SBShell) return;
  window.__sbShell = true;
  var H = window.SBShell;
  var root = location.origin + '/';

  // ---------- no Affiliate Program in the Play app (it pays out through local methods, which Google Play's Payments policy does not allow
  // inside the app). It stays on the website only: its links are hidden here, and its pages send the app back to Home.
  // WebShell.kt also refuses to load these pages.
  function isAffiliate(href) {
    try { return /^\/affiliate/i.test(new URL(href, location.href).pathname); } catch (e) { return false; }
  }
  if (isAffiliate(location.href)) { location.replace(root); return; }
  try {
    var css = document.createElement('style');
    css.textContent = 'a[href*="affiliate" i]{display:none!important}';
    (document.head || document.documentElement).appendChild(css);
  } catch (e) { /* old WebView */ }
  document.addEventListener('click', function (ev) {
    var a = ev.target && ev.target.closest && ev.target.closest('a[href]');
    if (a && isAffiliate(a.getAttribute('href'))) { ev.preventDefault(); ev.stopPropagation(); ev.stopImmediatePropagation(); }
  }, true);
  ['pushState', 'replaceState'].forEach(function (k) {
    var orig = history[k];
    if (typeof orig !== 'function') return;
    history[k] = function (s, t, u) {
      if (u != null && isAffiliate(String(u))) { location.replace(root); return; }
      return orig.apply(history, arguments);
    };
  });

  // ---------- Google sign-in through the phone's account picker
  var gBusy = false;
  function signinBox() { return document.querySelector('.sbsi-back'); }
  function say(msg) {
    var f = document.querySelector('.sbsi-back form');
    var e = f && f.querySelector('.sbsi-err');
    if (e) { e.textContent = msg; e.hidden = false; } else if (msg) H.toast(msg);
  }
  document.addEventListener('click', function (ev) {
    var b = ev.target && ev.target.closest && ev.target.closest('[data-si="google"]');
    if (!b) return;
    ev.preventDefault(); ev.stopPropagation(); ev.stopImmediatePropagation();
    if (gBusy) return;
    gBusy = true; b.disabled = true;
    H.google();
  }, true);
  window.SBShellGoogle = function (token, name, err) {
    var btns = document.querySelectorAll('[data-si="google"]');
    var reset = function (m) { gBusy = false; for (var i = 0; i < btns.length; i++) btns[i].disabled = false; if (m) say(m); };
    if (!token) { reset(err || ''); return; }
    var ref = '';
    try { var v = JSON.parse(localStorage.getItem('sb_ref_code') || 'null'); if (v && Date.now() - v.t < 7 * 864e5) ref = v.c; } catch (e) { /* storage off */ }
    var box = signinBox(); if (box) box.classList.add('sbsi-busy');
    fetch(root + 'api/auth.php?action=social_login', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify({ provider: 'google', access_token: token, name: name || null, ref: ref, want_device: !!window.SBSync, device_name: (navigator.userAgent || '').slice(0, 60) })
    }).then(function (r) { return r.json(); }).then(function (r) {
      if (!r || !r.ok) { if (box) box.classList.remove('sbsi-busy'); reset((r && r.error) || 'Could not sign in with Google. Please try again.'); return; }
      try { if (r.created) localStorage.setItem('sb_new_signup', String(Date.now())); } catch (e) { /* private mode */ }
      var go = function () { if (document.querySelector('[data-sb-landing]')) location.href = root + '?start'; else location.reload(); };
      if (r.device && r.user && window.SBSync && window.SBSync.setDevice) Promise.resolve(window.SBSync.setDevice(r.user.id, r.device)).then(go, go); else go();
    }, function () { if (box) box.classList.remove('sbsi-busy'); reset('Could not reach SpaceBook. Check your connection.'); });
  };

  // ---------- files made in the page: to the phone's Downloads
  function fileName(a, mime) {
    var n = (a && a.getAttribute && a.getAttribute('download')) || '';
    if (!n) n = (document.title || 'SpaceBook').replace(/[\\/:*?"<>|]+/g, ' ').trim() + (/pdf/.test(mime) ? '.pdf' : '');
    return n;
  }
  function saveUrl(url, name) {
    return fetch(url).then(function (r) { return r.blob(); }).then(function (blob) {
      return new Promise(function (ok) {
        var fr = new FileReader();
        fr.onload = function () {
          var s = String(fr.result || ''), i = s.indexOf(',');
          H.saveFile(name || fileName(null, blob.type), blob.type || 'application/octet-stream', i >= 0 ? s.slice(i + 1) : '');
          ok(true);
        };
        fr.onerror = function () { H.toast('Could not save the file.'); ok(false); };
        fr.readAsDataURL(blob);
      });
    }, function () { H.toast('Could not save the file.'); });
  }
  function isLocalFile(href) { return /^(blob:|data:)/i.test(href || ''); }
  function grab(a) {
    if (!a || !a.href) return false;
    if (isLocalFile(a.href)) { saveUrl(a.href, fileName(a, '')); return true; }
    return false;
  }
  document.addEventListener('click', function (ev) {
    var a = ev.target && ev.target.closest && ev.target.closest('a[href]');
    if (a && grab(a)) { ev.preventDefault(); ev.stopPropagation(); }
  }, true);
  // FileSaver / jsPDF click a link that is not in the page: catch that too
  var aClick = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function () { if (grab(this)) return; return aClick.apply(this, arguments); };
  var aDispatch = HTMLAnchorElement.prototype.dispatchEvent;
  HTMLAnchorElement.prototype.dispatchEvent = function (e) {
    if (e && e.type === 'click' && !this.isConnected && grab(this)) return false;
    return aDispatch.apply(this, arguments);
  };
  var wOpen = window.open;
  window.open = function (u) {
    if (typeof u === 'string' && isLocalFile(u)) { saveUrl(u, ''); return null; }
    return wOpen.apply(window, arguments);
  };
  // ---------- print, as Chrome does
  window.print = function () { H.print(document.title || 'SpaceBook'); };

  // ---------- a Google Play purchase: confirmed with the server under this page's sign-in (api/billing.php play_verify)
  window.SBShellPurchase = function (p) {
    if (!p || !p.token) return;
    fetch(root + 'api/billing.php?action=play_verify', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify({ productId: p.productId, purchaseToken: p.token })
    }).then(function (r) { return r.json().catch(function () { return { ok: false }; }); }).then(function (r) {
      var ok = !!(r && r.ok);
      // signed out, or a server that cannot check yet: the purchase stays with Google Play and is sent again later
      H.purchaseResult(p.token, ok, ok || !p.fresh ? '' : ((r && r.error) || 'The purchase could not be confirmed yet. It will be tried again.'));
      try { document.dispatchEvent(new CustomEvent('sbshell:purchase', { detail: { ok: ok, plan: p.plan, error: ok ? '' : (r && r.error) || '' } })); } catch (e) { /* old WebView */ }
    }, function () {
      H.purchaseResult(p.token, false, p.fresh ? 'No internet: your purchase is safe and will be confirmed when you are online.' : '');
      try { document.dispatchEvent(new CustomEvent('sbshell:purchase', { detail: { ok: false, plan: p.plan, error: '' } })); } catch (e) { /* old WebView */ }
    });
  };
  window.SBShellPlayState = function (plan, msg, kind) {
    try { document.dispatchEvent(new CustomEvent('sbshell:purchase', { detail: { ok: false, plan: plan, error: msg || '', kind: kind || '' } })); } catch (e) { /* old WebView */ }
  };
  try { H.pageReady(location.href); } catch (e) { /* older app */ }
})();
