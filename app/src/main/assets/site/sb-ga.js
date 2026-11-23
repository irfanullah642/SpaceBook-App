/*
 * Google Analytics (GA4) for the website spacebook.pk.
 * Same GA4 property as the Android app (Firebase project "spacebook-pk"), web data stream.
 * Every web page loads this file: the reader shell (LegacyController::addMobileLayer), the landing page
 * and the static pages (privacy, terms, contact, about, delete-account, offline).
 * Not inside the Android app: its WebView pages are already counted by Firebase Analytics, so they are skipped here.
 * Advertising features are off (no Google signals, no ad personalisation), matching the privacy policy.
 */
(function () {
  var ID = 'G-F3Z20102BZ'; // web stream Measurement ID (GA Admin > Data streams > Web)
  if (!/^G-[A-Z0-9]{6,}$/.test(ID) || ID === 'G-XXXXXXXXXX') return;
  if (window.SBHost || /SpaceBookApp\//.test(navigator.userAgent)) return; // the Android app
  if (location.protocol !== 'https:' && location.protocol !== 'http:') return;
  if (/^(localhost|127\.0\.0\.1|\[::1\])$/.test(location.hostname)) return; // local development
  if (window.__sbGa) return;
  window.__sbGa = 1;
  window.dataLayer = window.dataLayer || [];
  window.gtag = function () { window.dataLayer.push(arguments); };
  window.gtag('js', new Date());
  window.gtag('config', ID, { allow_google_signals: false, allow_ad_personalization_signals: false });
  var s = document.createElement('script');
  s.async = true;
  s.src = 'https://www.googletagmanager.com/gtag/js?id=' + ID;
  document.head.appendChild(s);
})();
