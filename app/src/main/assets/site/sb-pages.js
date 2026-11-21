/* SpaceBook phone page view disabled - keeping main navigation tabs (Lessons, Exercises, SLOs & MCQs) visible */
(function () {
  'use strict';
  try {
    document.documentElement.classList.remove('sbpg-on');
    var st = document.getElementById('sbpgStyle');
    if (st) st.remove();
    var bar = document.getElementById('sbpgBar');
    if (bar) bar.remove();
    var sheet = document.getElementById('sbpgSheet');
    if (sheet) sheet.remove();
  } catch (e) {}
})();
