/*
 * SpaceBook's own usage counter for the admin dashboard (/manage, App\Services\LiveTraffic).
 * Every few seconds it sends the addresses of the books, past papers, tests and word lists this page has loaded
 * (content/... and js/*_book*.js files) to /sb-hit. Nothing personal: no names, no typing, no clicks.
 * The website and the Android app (its WebView copy of the site) load the same file; in the app it posts to spacebook.pk.
 */
(function () {
  if (window.__sbTrack) return;
  window.__sbTrack = 1;
  if (!window.PerformanceObserver || !window.fetch) return;
  var web = location.protocol === 'https:' || location.protocol === 'http:';
  var app = !!window.SBHost || /SpaceBookApp\//.test(navigator.userAgent) || !web || location.hostname === 'appassets.androidplatform.net';
  if (web && /^(localhost|127\.0\.0\.1|\[::1\])$/.test(location.hostname) && !/[?&]sbtrack=1/.test(location.search)) return; // local development
  var END = app ? 'https://spacebook.pk/sb-hit' : '/sb-hit';
  var RE = /\/(content\/(ch|pastpapers|classtests|classwise|testbank|words|grammar|search|munawar_pages|assistant)\/[^?#]+|js\/[a-z0-9_]+_(book|book_data|book_reader|reader|data)\.js)/i;
  var sent = {}, queue = [];

  function note(url, t) {
    var m = RE.exec(String(url || ''));
    if (!m) return;
    if (m[1].charAt(0) === 'j' && (t || 0) < 10000) return; // book scripts the page loads at start-up were not opened by anyone
    var p = m[1].replace(/\/\d+-\d+\.json$/, '/'); // one book, not every page file of it
    if (sent[p]) return;
    sent[p] = 1;
    queue.push(p);
  }

  function flush() {
    if (!queue.length) return;
    var body = JSON.stringify({ c: queue.splice(0, 40), app: app ? 1 : 0 });
    try {
      if (navigator.sendBeacon && navigator.sendBeacon(END, new Blob([body], { type: 'text/plain' }))) return;
    } catch (e) { /* fall back to fetch */ }
    try { fetch(END, { method: 'POST', body: body, keepalive: true, mode: app ? 'no-cors' : 'same-origin', credentials: app ? 'omit' : 'same-origin', headers: { 'Content-Type': 'text/plain' } }).catch(function () {}); } catch (e) { /* stats only */ }
  }

  try {
    (performance.getEntriesByType('resource') || []).forEach(function (e) { note(e.name, e.startTime); });
    new PerformanceObserver(function (list) { list.getEntries().forEach(function (e) { note(e.name, e.startTime); }); })
      .observe({ type: 'resource', buffered: true });
  } catch (e) { return; }
  setInterval(flush, 8000);
  document.addEventListener('visibilitychange', function () { if (document.visibilityState === 'hidden') flush(); });
  window.addEventListener('pagehide', flush);
})();
