/* SBBilling inside the SpaceBook Android app. In the app plans are bought with Google Play only, on the app's own Plans screen
 * (ui/plans/PlansScreen.kt), so this copy has no payment window of its own: every call asks the app to open that screen.
 * The app always serves this file instead of the website's (data/offline/SiteStore.kt APP_OWNED).
 *   SBBilling.open({why, cls, subject})      the plans (cls / subject: what was reached, chosen already on the screen)
 *   SBBilling.checkout({plan, cls, subjects}) the same screen with that plan chosen
 *   SBBilling.openAccount()                   the same screen ("My plans" is on it)
 */
(function () {
  'use strict';
  const toApp = detail => {
    try {
      if (window.SBHost && typeof window.SBHost.onAction === 'function') { window.SBHost.onAction('openPlans', JSON.stringify(detail || {})); return true; }
    } catch (e) { /* the app screen did not open */ }
    return false;
  };
  const open = (o = {}) => toApp({ cls: o.cls || '', subject: o.subject || '', why: o.why || '', plan: o.plan || '' });
  const checkout = (o = {}) => toApp({ plan: o.plan || '', cls: o.cls || '', subjects: Array.isArray(o.subjects) ? o.subjects : [] });
  const openAccount = () => toApp({ mine: true });
  const close = () => { document.dispatchEvent(new CustomEvent('sbbilling:close')); };
  window.SBBilling = { open, checkout, openAccount, close };
})();
