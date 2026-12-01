/* SpaceBook sign-in form (2026-11-20): one window with three choices, used on the landing page and inside the reader.
 *   Login            email or WhatsApp number + password                         -> api/auth.php?action=login
 *   Create account   name, email, WhatsApp number, password; the email is checked with a 6-digit code
 *                    (send_otp provider "email" purpose "signup", then register with the code)
 *   Demo user        no account: Chapter 1 of every book and 10 test MCQs (config spacebook.demo_*); a free account gets 2 chapters and 50 MCQs
 *
 *   SBSignIn.open(tab, opts)   tab: 'login' | 'register' | 'demo';  opts.next: where to go after (landing page), default "./?start"
 * Inside the reader it also takes over SpaceBookAuth.open (js/auth.js), so every "Sign in" button there shows this window; the account
 * menu, My account and sign-out stay in js/auth.js. After a sign-in the page reloads and js/auth.js picks up the session as usual. */
(function () {
  'use strict';
  if (window.SBSignIn) return;
  var API = 'api/auth.php';
  var onLanding = !!document.querySelector('[data-sb-landing]');
  var next = './?start';
  var esc = function (s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); };

  var CSS = '' +
    '.sbsi-back{position:fixed;inset:0;z-index:100000;background:rgba(9,22,56,.55);display:flex;align-items:center;justify-content:center;padding:16px;overflow-y:auto}' +
    '.sbsi-back[hidden]{display:none}' +
    '.sbsi{position:relative;width:100%;max-width:440px;background:#fff;color:#22304f;border-radius:20px;box-shadow:0 20px 60px rgba(9,22,56,.35);padding:22px 22px 18px;margin:auto;font:15px/1.45 "Segoe UI",system-ui,-apple-system,Roboto,Arial,sans-serif}' +
    '.sbsi h2{margin:0 0 4px;font-size:22px;color:#0b2056;text-align:center}' +
    '.sbsi .sbsi-sub{margin:0 0 14px;text-align:center;color:#55627d;font-size:14px}' +
    '.sbsi-x{position:absolute;top:10px;right:12px;width:36px;height:36px;border:0;border-radius:50%;background:#eef3fb;color:#0b2056;font-size:20px;cursor:pointer;line-height:1}' +
    '.sbsi-tabs{display:grid;grid-template-columns:repeat(2,1fr);gap:4px;background:#eef3fb;border-radius:12px;padding:4px;margin-bottom:16px}' +
    '.sbsi-tabs button{border:0;background:transparent;border-radius:9px;padding:9px 4px;font:600 14px/1.2 inherit;color:#3b4a6b;cursor:pointer}' +
    '.sbsi-tabs button[aria-selected=true]{background:#fff;color:#1554e0;box-shadow:0 1px 4px rgba(0,0,0,.1)}' +
    '.sbsi form{display:flex;flex-direction:column;gap:10px}' +
    '.sbsi label{display:flex;flex-direction:column;gap:4px;font-weight:600;font-size:13.5px;color:#0b2056}' +
    '.sbsi input{font:16px/1.3 inherit;padding:11px 12px;border:1.5px solid #cfdcf0;border-radius:10px;color:#0f172a;background:#fff;width:100%;box-sizing:border-box}' +
    '.sbsi input:focus{outline:none;border-color:#2f7bff;box-shadow:0 0 0 3px rgba(47,123,255,.18)}' +
    '.sbsi .sbsi-code{letter-spacing:8px;text-align:center;font-size:22px;font-weight:700}' +
    '.sbsi-btn{border:0;border-radius:12px;padding:12px 16px;font:700 16px/1.2 inherit;cursor:pointer;background:linear-gradient(135deg,#2f7bff,#1554e0);color:#fff;margin-top:4px}' +
    '.sbsi-btn[disabled]{opacity:.6;cursor:wait}' +
    '.sbsi-btn.sbsi-green{background:linear-gradient(135deg,#17a866,#0f7a4c)}' +
    '.sbsi-btn.sbsi-demo{background:#fff;color:#079f51;border:2px solid #079f51}.sbsi-btn.sbsi-demo:hover{background:#f0fbf5}' +
    '.sbsi-btn.sbsi-google{width:100%;box-sizing:border-box;background:#fff;color:#1f2937;border:1.5px solid #dadce0;display:flex;align-items:center;justify-content:center;gap:10px;margin-bottom:10px}.sbsi-btn.sbsi-google:hover{background:#f8fafc}.sbsi-btn.sbsi-google[disabled]{opacity:.6}' +
    '.sbsi-nodemo .sbsi-demo{display:none}' +
    '.sbsi-or{display:flex;align-items:center;gap:10px;margin:2px 0 10px;color:#64748b;font-size:.78rem}.sbsi-or:before,.sbsi-or:after{content:"";flex:1;height:1px;background:#e2e8f0}' +
    '.sbsi-link{border:0;background:none;color:#1554e0;font:600 14px inherit;cursor:pointer;padding:4px;text-decoration:underline}' +
    '.sbsi-err{margin:0;min-height:1em;color:#c62839;font-size:14px}' +
    '.sbsi-ok{margin:0;color:#0f7a4c;font-size:14px}' +
    '.sbsi-dev{margin:0;padding:6px 10px;background:#fff7df;border:1px dashed #f3d27a;border-radius:8px;font-size:13px}' +
    '.sbsi-cmp{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin:0 0 6px}' +
    '.sbsi-cmp div{border:1.5px solid #e3ebf7;border-radius:12px;padding:10px}' +
    '.sbsi-cmp b{display:block;color:#0b2056;margin-bottom:4px}' +
    '.sbsi-cmp ul{margin:0;padding-left:18px;font-size:13.5px}' +
    '.sbsi-cmp .on{border-color:#9fdcbf;background:#f2fbf6}' +
    '.sbsi-note{margin:8px 0 0;font-size:12.5px;color:#64748b;text-align:center}' +
    '.sbsi-note a{color:#1554e0}' +
    '.sbsi-row{display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap}' +
    '@media (max-width:420px){.sbsi{padding:18px 14px 14px;border-radius:16px}.sbsi h2{font-size:20px}.sbsi-cmp{grid-template-columns:1fr}.sbsi-tabs button{font-size:13px}}';

  var back = null, tab = 'login', pending = null;   // pending: the sign-up details waiting for the email code

  function notJson(text, status) {
    if (/firewall|blocking your connection|blocked ip address/i.test(text || '')) {
      return 'The server\'s firewall has blocked your internet connection. Open spacebook.pk in a new tab, use the Unblock button there, then try again.';
    }
    return 'Something went wrong on our side. Please try again in a moment.';
  }

  function call(action, body) {
    return fetch(API + '?action=' + action, {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify(body || {})
    }).then(function (r) {
      // A reply that is not JSON is usually the hosting firewall's "blocked" page (it answers every request from a blocked address).
      return r.text().then(function (t) {
        try { return JSON.parse(t); } catch (e) { return { ok: false, error: notJson(t, r.status) }; }
      });
    },
      function () { return { ok: false, error: 'Cannot reach SpaceBook. Check your connection.' }; });
  }

  function build() {
    if (back) return back;
    var st = document.createElement('style'); st.textContent = CSS; document.head.appendChild(st);
    back = document.createElement('div');
    back.className = 'sbsi-back'; back.hidden = true; back.setAttribute('data-no-translate', 'true');
    back.innerHTML = '<div class="sbsi" role="dialog" aria-modal="true" aria-labelledby="sbsiT">' +
      '<button type="button" class="sbsi-x" data-si="close" aria-label="Close">×</button>' +
      '<h2 id="sbsiT">Welcome to SpaceBook</h2><p class="sbsi-sub">Your Smart Learning Partner for KPK Textbooks</p>' +
      '<div class="sbsi-tabs" role="tablist">' +
      '<button type="button" role="tab" data-tab="login">Login</button>' +
      '<button type="button" role="tab" data-tab="register">Create account</button></div>' +   // no Demo user tab: Login has its own "Login as Demo user" button (Irfan, 2026-11-22)
      '<div class="sbsi-body"></div>' +
      '<p class="sbsi-note">By continuing you agree to our <a href="terms" target="_blank" rel="noopener">Terms of Service</a> and <a href="privacy" target="_blank" rel="noopener">Privacy Policy</a>.</p></div>';
    document.body.appendChild(back);
    back.addEventListener('click', function (e) {
      if (e.target === back) { close(); return; }
      var t = e.target.closest && e.target.closest('[data-tab],[data-si]');
      if (!t) return;
      if (t.hasAttribute('data-tab')) { pending = null; show(t.getAttribute('data-tab')); return; }
      var a = t.getAttribute('data-si');
      if (a === 'close') close();
      else if (a === 'demo') goDemo();
      else if (a === 'google') googleSignIn(t);
      else if (a === 'to-register') show('register');
      else if (a === 'to-login') show('login');
      else if (a === 'edit') { var p = pending; pending = null; show('register', p); }
      else if (a === 'resend') sendCode(pending, t);
      else if (a === 'forgot') { var li = back.querySelector('form[data-f="login"] [name="ident"]'); show('forgot', { email: li && /@/.test(li.value) ? li.value.trim() : '' }); }
      else if (a === 'reset-again') sendReset(resetEmail, t);
    });
    back.addEventListener('submit', function (e) {
      e.preventDefault();
      var f = e.target, k = f.getAttribute('data-f');
      if (k === 'login') doLogin(f); else if (k === 'register') doRegister(f); else if (k === 'code') doVerify(f);
      else if (k === 'forgot') sendReset(f.elements['email'].value.trim().toLowerCase(), f.querySelector('.sbsi-btn'), f);
      else if (k === 'reset') doReset(f);
    });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && back && !back.hidden) close(); });
    return back;
  }

  function body(html) { var b = back.querySelector('.sbsi-body'); b.innerHTML = html; var i = b.querySelector('input'); if (i) setTimeout(function () { try { i.focus(); } catch (e) { /* hidden */ } }, 60); }
  function err(f, m) { var p = f.querySelector('.sbsi-err'); if (p) p.textContent = m || ''; }

  function show(t, fill) {
    tab = t;
    [].forEach.call(back.querySelectorAll('.sbsi-tabs button'), function (b) { b.setAttribute('aria-selected', b.getAttribute('data-tab') === t ? 'true' : 'false'); });
    fill = fill || {};
    if (t === 'login') {
      body('<button type="button" class="sbsi-btn sbsi-google" data-si="google"><svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true"><path fill="#EA4335" d="M24 9.5c3.5 0 6.6 1.2 9.1 3.6l6.8-6.8C35.8 2.4 30.3 0 24 0 14.6 0 6.5 5.4 2.6 13.2l7.9 6.1C12.4 13.6 17.7 9.5 24 9.5z"/><path fill="#4285F4" d="M46.1 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.4c-.5 2.9-2.2 5.3-4.6 6.9l7.1 5.5c4.3-4 6.8-9.9 6.8-16.9z"/><path fill="#FBBC05" d="M10.5 28.7c-.5-1.4-.8-2.9-.8-4.7s.3-3.3.8-4.7l-7.9-6.1C.9 16.4 0 20.1 0 24s.9 7.6 2.6 10.8l7.9-6.1z"/><path fill="#34A853" d="M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.1-5.5c-2 1.3-4.5 2.1-8.8 2.1-6.3 0-11.6-4.1-13.5-9.8l-7.9 6.1C6.5 42.6 14.6 48 24 48z"/></svg> Continue with Google</button>' +
        '<div class="sbsi-or"><span>or with your email</span></div>' +
        '<form data-f="login" novalidate>' +
        '<label>Email<input name="ident" autocomplete="username" placeholder="you@example.com" required></label>' +
        '<label>Password<input name="password" type="password" autocomplete="current-password" placeholder="Your password" required></label>' +
        '<p class="sbsi-err" aria-live="polite"></p>' +
        '<button class="sbsi-btn" type="submit">Login</button>' +
        '<button type="button" class="sbsi-btn sbsi-demo" data-si="demo">Login as Demo user</button>' +
        '<div class="sbsi-row" style="justify-content:flex-end;margin-top:-4px"><button type="button" class="sbsi-link" data-si="forgot">Forgot password?</button></div>' +
        '<div class="sbsi-row"><button type="button" class="sbsi-link" data-si="to-register">New here? Create an account</button></div></form>');
    } else if (t === 'register') {
      body('<button type="button" class="sbsi-btn sbsi-google" data-si="google"><svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true"><path fill="#EA4335" d="M24 9.5c3.5 0 6.6 1.2 9.1 3.6l6.8-6.8C35.8 2.4 30.3 0 24 0 14.6 0 6.5 5.4 2.6 13.2l7.9 6.1C12.4 13.6 17.7 9.5 24 9.5z"/><path fill="#4285F4" d="M46.1 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.4c-.5 2.9-2.2 5.3-4.6 6.9l7.1 5.5c4.3-4 6.8-9.9 6.8-16.9z"/><path fill="#FBBC05" d="M10.5 28.7c-.5-1.4-.8-2.9-.8-4.7s.3-3.3.8-4.7l-7.9-6.1C.9 16.4 0 20.1 0 24s.9 7.6 2.6 10.8l7.9-6.1z"/><path fill="#34A853" d="M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.1-5.5c-2 1.3-4.5 2.1-8.8 2.1-6.3 0-11.6-4.1-13.5-9.8l-7.9 6.1C6.5 42.6 14.6 48 24 48z"/></svg> Continue with Google</button>' +
        '<div class="sbsi-or"><span>or with your email</span></div>' +
        '<form data-f="register" novalidate>' +
        '<label>Full name<input name="name" autocomplete="name" placeholder="Your name" value="' + esc(fill.name) + '" required></label>' +
        '<label>Email<input name="email" type="email" autocomplete="email" placeholder="you@example.com" value="' + esc(fill.email) + '" required></label>' +
        '<label>WhatsApp mobile number<input name="whatsapp" type="tel" inputmode="tel" autocomplete="tel" placeholder="03XX XXXXXXX" value="' + esc(fill.whatsapp) + '" required></label>' +
        '<label>Password<input name="password" type="password" autocomplete="new-password" placeholder="At least 6 characters" minlength="6" required></label>' +
        '<label>Confirm password<input name="confirm" type="password" autocomplete="new-password" placeholder="Type it again" minlength="6" required></label>' +
        '<p class="sbsi-err" aria-live="polite"></p>' +
        '<button class="sbsi-btn sbsi-green" type="submit">Send verification code</button>' +
        '<div class="sbsi-row"><button type="button" class="sbsi-link" data-si="to-login">Already have an account? Login</button></div></form>');
    } else if (t === 'forgot') {
      [].forEach.call(back.querySelectorAll('.sbsi-tabs button'), function (b) { b.setAttribute('aria-selected', b.getAttribute('data-tab') === 'login' ? 'true' : 'false'); });
      body('<form data-f="forgot" novalidate>' +
        '<p class="sbsi-ok" style="color:#22304f">Enter the email of your account. We will email you a 6-digit code to set a new password.</p>' +
        '<label>Email<input name="email" type="email" autocomplete="email" placeholder="you@example.com" value="' + esc(fill.email) + '" required></label>' +
        '<p class="sbsi-err" aria-live="polite"></p>' +
        '<button class="sbsi-btn" type="submit">Send reset code</button>' +
        '<div class="sbsi-row"><button type="button" class="sbsi-link" data-si="to-login">Back to Login</button></div></form>');
    } else if (t === 'reset') {
      [].forEach.call(back.querySelectorAll('.sbsi-tabs button'), function (b) { b.setAttribute('aria-selected', b.getAttribute('data-tab') === 'login' ? 'true' : 'false'); });
      body('<form data-f="reset" novalidate>' +
        '<p class="sbsi-ok">If <b>' + esc(fill.masked || resetEmail) + '</b> has a SpaceBook account, a 6-digit code is on its way. It is valid for 10 minutes; check Spam too.</p>' +
        (fill.dev ? '<p class="sbsi-dev">Test server: no mail sender is set up yet, so the code is shown here: <b>' + esc(fill.dev) + '</b></p>' : '') +
        '<label>Code from the email<input class="sbsi-code" name="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="••••••" required></label>' +
        '<label>New password<input name="password" type="password" autocomplete="new-password" placeholder="At least 6 characters" minlength="6" required></label>' +
        '<label>Confirm new password<input name="confirm" type="password" autocomplete="new-password" placeholder="Type it again" minlength="6" required></label>' +
        '<p class="sbsi-err" aria-live="polite"></p>' +
        '<button class="sbsi-btn sbsi-green" type="submit">Set new password and log in</button>' +
        '<div class="sbsi-row"><button type="button" class="sbsi-link" data-si="forgot">Change email</button>' +
        '<button type="button" class="sbsi-link" data-si="reset-again">Send the code again</button></div></form>');
    } else if (t === 'code') {
      body('<form data-f="code" novalidate>' +
        '<p class="sbsi-ok">We emailed a 6-digit code to <b>' + esc(fill.masked || pending.email) + '</b>. It is valid for 10 minutes.</p>' +
        (fill.dev ? '<p class="sbsi-dev">Test server: no mail sender is set up yet, so the code is shown here: <b>' + esc(fill.dev) + '</b></p>' : '') +
        '<label>Verification code<input class="sbsi-code" name="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="••••••" required></label>' +
        '<p class="sbsi-err" aria-live="polite"></p>' +
        '<button class="sbsi-btn sbsi-green" type="submit">Verify and create account</button>' +
        '<div class="sbsi-row"><button type="button" class="sbsi-link" data-si="edit">Change details</button>' +
        '<button type="button" class="sbsi-link" data-si="resend">Send the code again</button></div></form>');
    } else {
      body('<div class="sbsi-cmp">' +
        '<div class="on"><b>Demo user</b><ul><li>Chapter 1 of every book</li><li>10 test MCQs</li><li>No account needed</li></ul></div>' +
        '<div><b>Free account</b><ul><li>Chapters 1 and 2 of every book</li><li>50 test MCQs</li><li>Progress saved to your account</li></ul></div></div>' +
        '<p class="sbsi-sub" style="margin:4px 0 8px">As a demo user your progress stays on this device only.</p>' +
        '<button type="button" class="sbsi-btn sbsi-green" data-si="demo" style="width:100%">Continue as demo user</button>' +
        '<div class="sbsi-row" style="justify-content:center"><button type="button" class="sbsi-link" data-si="to-register">Create a free account instead</button></div>');
    }
  }

  function busy(f, on, text) { var b = f.querySelector('.sbsi-btn'); if (!b) return; if (on) { b.dataset.t = b.textContent; b.textContent = text; b.disabled = true; } else { b.textContent = b.dataset.t || b.textContent; b.disabled = false; } }

  function done(r) {
    var go = function () { if (onLanding) location.href = next; else location.reload(); };
    if (r && r.device && r.user && window.SBSync && window.SBSync.setDevice) {
      Promise.resolve(window.SBSync.setDevice(r.user.id, r.device)).then(go, go);
    } else go();
  }

  // Sign in with Google (Google Identity Services token flow): Google answers with an access token, the server asks Google itself who it belongs to
  // (api/auth.php social_login -> SocialTokenVerifier), so the browser's word for the email is never trusted.
  function googleSignIn(btn) {
    var f = back.querySelector('form'), say = function (m) { if (f) err(f, m); };
    var label = btn.innerHTML; btn.disabled = true; say('');
    var reset = function () { btn.disabled = false; btn.innerHTML = label; };
    var gis = new Promise(function (ok, no) {
      if (window.google && google.accounts && google.accounts.oauth2) return ok();
      var sc = document.createElement('script'); sc.src = 'https://accounts.google.com/gsi/client'; sc.async = true; sc.onload = ok; sc.onerror = no; document.head.appendChild(sc);
    });
    Promise.all([call('config'), gis]).then(function (a) {
      var id = (a[0] && a[0].google_client_id) || '';
      if (!id) { reset(); say('Google sign-in is not set up yet. Please use your email and password.'); return; }
      google.accounts.oauth2.initTokenClient({
        client_id: id, scope: 'email profile openid', prompt: 'select_account',
        callback: function (tr) {
          if (!tr || !tr.access_token) { reset(); if (tr && tr.error && tr.error !== 'access_denied') say('Google sign-in did not work. Please try again.'); return; }
          fetch('https://www.googleapis.com/oauth2/v3/userinfo', { headers: { Authorization: 'Bearer ' + tr.access_token } }).then(function (r) { return r.json(); }).catch(function () { return {}; }).then(function (u) {
            return call('social_login', { provider: 'google', access_token: tr.access_token, name: (u && u.name) || null, want_device: !!window.SBSync, device_name: (navigator.userAgent || '').slice(0, 60) });
          }).then(function (r) {
            if (!r || !r.ok) { reset(); say((r && r.error) || 'Could not sign in with Google. Please try again.'); return; }
            done(r);
          });
        },
        error_callback: function (e) { reset(); if (!e || e.type !== 'popup_closed') say('Google sign-in did not work. Please try again.'); }
      }).requestAccessToken({ prompt: 'select_account' });
    }, function () { reset(); say('Could not reach Google. Check your internet connection.'); });
  }

  function doLogin(f) {
    var id = f.elements['ident'].value.trim(), pw = f.elements['password'].value;
    if (!id) { err(f, 'Enter your email'); f.elements['ident'].focus(); return; }
    if (!pw) { err(f, 'Enter your password'); f.elements['password'].focus(); return; }
    err(f, ''); busy(f, true, 'Logging in…');
    call('login', { whatsapp: id, password: pw, want_device: !!window.SBSync, device_name: (navigator.userAgent || '').slice(0, 60) }).then(function (r) {
      busy(f, false);
      if (!r || !r.ok) { err(f, (r && r.error) || 'Could not log in. Please try again.'); return; }
      done(r);
    });
  }

  function doRegister(f) {
    var d = { name: f.elements['name'].value.trim(), email: f.elements['email'].value.trim().toLowerCase(), whatsapp: f.elements['whatsapp'].value.trim(), password: f.elements['password'].value };
    if (d.name.length < 2) { err(f, 'Please enter your name'); f.elements['name'].focus(); return; }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(d.email)) { err(f, 'Please enter a valid email address'); f.elements['email'].focus(); return; }
    if (d.whatsapp.replace(/\D/g, '').length < 10) { err(f, 'Please enter your WhatsApp number (e.g. 03XX XXXXXXX)'); f.elements['whatsapp'].focus(); return; }
    if (d.password.length < 6) { err(f, 'Password must be at least 6 characters'); f.elements['password'].focus(); return; }
    if (d.password !== f.elements['confirm'].value) { err(f, 'The two passwords do not match'); f.elements['confirm'].focus(); return; }
    err(f, '');
    sendCode(d, f.querySelector('.sbsi-btn'), f);
  }

  function sendCode(d, btn, f) {
    if (!d) return;
    var form = f || (btn && btn.closest('form'));
    if (btn) { btn.disabled = true; btn.dataset.t = btn.textContent; btn.textContent = 'Sending…'; }
    call('send_otp', { provider: 'email', identifier: d.email, purpose: 'signup', name: d.name }).then(function (r) {
      if (btn) { btn.disabled = false; btn.textContent = btn.dataset.t; }
      if (!r || !r.ok) { if (form) err(form, (r && (r.error || r.message)) || 'Could not send the code. Please try again.'); return; }
      pending = d;
      show('code', { masked: r.masked_identifier, dev: r.debug_otp || '' });
    });
  }

  function doVerify(f) {
    var code = f.elements['code'].value.replace(/\D/g, '');
    if (code.length !== 6) { err(f, 'Enter the 6-digit code from the email'); f.elements['code'].focus(); return; }
    if (!pending) { show('register'); return; }
    err(f, ''); busy(f, true, 'Creating your account…');
    var p = pending;
    call('register', { name: p.name, email: p.email, whatsapp: p.whatsapp, password: p.password, confirm_password: p.password, otp: code,
      want_device: !!window.SBSync, device_name: (navigator.userAgent || '').slice(0, 60) }).then(function (r) {
      busy(f, false);
      if (!r || !r.ok) {
        // a problem with the details (email or number taken): back to the form, keeping what was typed
        if (r && (r.field === 'email' || r.field === 'whatsapp' || r.field === 'name' || r.field === 'password')) { pending = null; show('register', p); err(back.querySelector('form'), r.error); return; }
        err(f, (r && r.error) || 'Could not create the account. Please try again.'); return;
      }
      pending = null;
      done(r);
    });
  }

  // -------- forgot password: email -> 6-digit code + new password (api/auth.php send_otp purpose "reset", then reset_password)
  var resetEmail = '';
  function sendReset(email, btn, f) {
    var form = f || (btn && btn.closest('form'));
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email || '')) { if (form) err(form, 'Please enter the email of your account'); return; }
    if (btn) { btn.disabled = true; btn.dataset.t = btn.textContent; btn.textContent = 'Sending…'; }
    call('send_otp', { provider: 'email', identifier: email, purpose: 'reset' }).then(function (r) {
      if (btn) { btn.disabled = false; btn.textContent = btn.dataset.t; }
      if (!r || !r.ok) { if (form) err(form, (r && (r.error || r.message)) || 'Could not send the code. Please try again.'); return; }
      resetEmail = email;
      show('reset', { masked: r.masked_identifier, dev: r.debug_otp || '' });
    });
  }
  function doReset(f) {
    var code = f.elements['code'].value.replace(/\D/g, ''), pw = f.elements['password'].value;
    if (code.length !== 6) { err(f, 'Enter the 6-digit code from the email'); f.elements['code'].focus(); return; }
    if (pw.length < 6) { err(f, 'Password must be at least 6 characters'); f.elements['password'].focus(); return; }
    if (pw !== f.elements['confirm'].value) { err(f, 'The two passwords do not match'); f.elements['confirm'].focus(); return; }
    err(f, ''); busy(f, true, 'Saving…');
    call('reset_password', { email: resetEmail, otp: code, password: pw, want_device: !!window.SBSync, device_name: (navigator.userAgent || '').slice(0, 60) }).then(function (r) {
      busy(f, false);
      if (!r || !r.ok) { err(f, (r && (r.error || r.message)) || 'Could not change the password. Please try again.'); return; }
      done(r);
    });
  }

  function goDemo() {
    if (onLanding) { location.href = next.replace(/\?start(=[^#]*)?/, '?start=demo'); return; }
    close();
  }

  function open(t, opts) {
    build();
    opts = opts || {};
    if (opts.next) next = opts.next;
    pending = null;
    var sub = back.querySelector('.sbsi-sub');
    sub.textContent = opts.msg || 'Your Smart Learning Partner for KPK Textbooks';
    sub.classList.toggle('sbsi-ok', !!opts.msg);
    back.classList.toggle('sbsi-nodemo', !!opts.noDemo);
    show(t === 'register' || t === 'demo' ? t : 'login');
    back.hidden = false;
    document.documentElement.style.overflow = 'hidden';
  }
  function close() { if (!back) return; back.hidden = true; document.documentElement.style.overflow = ''; }

  window.SBSignIn = { open: open, close: close };

  // In the reader: every sign-in button of js/auth.js opens this window instead of the old one
  function takeOver() {
    var A = window.SpaceBookAuth;
    if (!A || A.__sbsi) return !!A;
    var old = A.open;
    try {
      A.open = function (t) { if (A.user) return old.apply(A, arguments); open(t); };
      A.__sbsi = true;
    } catch (e) { /* read-only: keep the old window */ }
    return true;
  }
  if (!onLanding) {
    if (!takeOver()) { var n = 0, iv = setInterval(function () { if (takeOver() || ++n > 80) clearInterval(iv); }, 250); }
    // the header's person icon uses js/auth.js's own open(): catch it first while nobody is signed in
    var avatarGate = function (e) {
      if (e.type === 'keydown' && e.key !== 'Enter' && e.key !== ' ') return;
      var a = e.target.closest && e.target.closest('.header-user-avatar');
      if (!a || (window.SpaceBookAuth && window.SpaceBookAuth.user)) return;
      e.preventDefault(); e.stopImmediatePropagation();
      open('login');
    };
    window.addEventListener('click', avatarGate, true);
    window.addEventListener('keydown', avatarGate, true);
  } else {
    document.addEventListener('click', function (e) {
      var a = e.target.closest && e.target.closest('[data-sb-signin]');
      if (!a) return;
      e.preventDefault();
      open(a.getAttribute('data-sb-signin'), { next: a.getAttribute('data-next') || './?start' });
    });
  }
})();
