/* sb-studyplan.js: a study plan for one Tests Preps test (Irfan, 2026-11-20).
 *
 * On the test page (public/sb-pastprep.js) two buttons go in front of the counters:
 *   🗓️ Create plan   a window to pick the study days (start, end), the daily study hours (from, to) and how many questions to cover.
 *   📊 Plan          once a plan exists: today's work, the per-day and per-hour targets, accuracy, speed, what is pending, streak,
 *                    the finish date at this pace, and ▶ Continue (opens the question to study next).
 * Pacing adapts: answers are counted against the time studied so far. Ahead of plan = "fast", and the remaining days and hours need less;
 * behind = the missed work is "pending" and is spread over the days and hours that are left. Working ahead is always allowed.
 * Reminders: at the start of the study hours, and one hour before the end when today's target is not met. On the website they come while
 * SpaceBook is open in a tab (browser notification, or a banner). Clicking one opens the test where the student left off.
 * The Android app has the same plan natively (android-work ...ui/practice/testprep/StudyPlan*.kt) with alarms that work when the app is closed.
 * Counting: this file never touches sb-pastprep.js. It reads the page's record (localStorage sbPastPrep:v1, right + wrong per test) and adds
 * whatever is new to today's log. Plans are stored per person (the signed-in user's id, or "demo") in localStorage sbStudyPlan:v1:<user>. */
(function () {
  'use strict';
  if (window.__sbStudyPlan) return;
  window.__sbStudyPlan = true;

  var doc = document;
  var REC = 'sbPastPrep:v1';
  var PER_PAGE = 10;
  var curTest = null;

  // ---------- small helpers ----------
  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]; });
  }
  function pad(n) { return (n < 10 ? '0' : '') + n; }
  function ymd(d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); }
  function parseDay(s) { var p = String(s || '').split('-'); return new Date(+p[0], +p[1] - 1, +p[2]); }
  function dayNo(s) { var p = String(s).split('-'); return Math.round(Date.UTC(+p[0], +p[1] - 1, +p[2]) / 86400000); }
  function addDays(s, n) { var d = parseDay(s); d.setDate(d.getDate() + n); return ymd(d); }
  function mins(hm) { var p = String(hm || '0:0').split(':'); return (+p[0]) * 60 + (+p[1] || 0); }
  var MON = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  function nice(s) { var d = parseDay(s); return d.getDate() + ' ' + MON[d.getMonth()] + ' ' + d.getFullYear(); }
  function niceTime(hm) {
    var m = mins(hm), h = Math.floor(m / 60), mm = m % 60;
    return ((h + 11) % 12 + 1) + ':' + pad(mm) + ' ' + (h < 12 ? 'AM' : 'PM');
  }
  function fmt(n) { return Math.round(n).toLocaleString('en-US'); }
  function one(n) { return n >= 10 ? fmt(n) : String(Math.round(n * 10) / 10); }
  function rd(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }
  function wr(k, v) { try { localStorage.setItem(k, v); } catch (e) { /* storage full: the plan lives in memory until the page closes */ } }

  // ---------- who, and their plans ----------
  function userKey() {
    try { var u = window.SpaceBookAuth && window.SpaceBookAuth.user; if (u && u.id != null) return 'u' + u.id; } catch (e) { /* demo */ }
    return 'demo';
  }
  function storeKey() { return 'sbStudyPlan:v1:' + userKey(); }
  function allPlans() { try { var o = JSON.parse(rd(storeKey()) || 'null'); if (o && o.plans) return o; } catch (e) { /* fresh */ } return {plans: {}}; }
  function savePlans(o) { wr(storeKey(), JSON.stringify(o)); }
  function planOf(test) {
    if (!test) return null;
    var p = allPlans().plans[test] || null;
    if (p) ensureTracks(p);
    return p;
  }
  function putPlan(p) { var o = allPlans(); o.plans[p.test] = p; savePlans(o); }
  function dropPlan(test) { var o = allPlans(); delete o.plans[test]; savePlans(o); }

  function defaultTracksFor(testId, totalQ) {
    var tid = String(testId || 'pst').toLowerCase();
    var tUp = tid.toUpperCase();
    var q = totalQ || 1000;
    var pastTarget = 15;
    var classTarget = 15;
    var subjTarget = 15;
    var wordTarget = 10;
    return [
      {id: 'past:' + tid, type: 'past', code: tUp, title: tUp + ' Past Paper', color: '#2563eb', targetToday: pastTarget, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: Math.round(q * 0.35), totalDone: 0},
      {id: 'class:' + tid, type: 'class', code: 'C9-Bio', title: 'Class 9 Biology', cls: 9, color: '#059669', targetToday: classTarget, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: Math.round(q * 0.3), totalDone: 0},
      {id: 'subj:' + tid, type: 'subject', code: 'Ph', title: 'Physics MCQs', cls: 9, bookKey: 'cls9-phy', color: '#d97706', targetToday: subjTarget, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: Math.round(q * 0.25), totalDone: 0},
      {id: 'words:' + tid, type: 'words', code: 'Words', title: 'Word Bank Vocabulary', color: '#7c3aed', targetToday: wordTarget, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: Math.round(q * 0.1), totalDone: 0}
    ];
  }
  function ensureTracks(p) {
    if (!p) return;
    if (!p.tracks || !p.tracks.length) {
      p.tracks = defaultTracksFor(p.test, p.total);
      putPlan(p);
    }
    // a new day starts every ring at 0 (the totals stay)
    var today = ymd(new Date()), rolled = false;
    p.tracks.forEach(function (t) {
      if (t.day !== today) {
        if (t.day && (t.doneToday || t.rightToday || t.wrongToday)) { t.doneToday = 0; t.rightToday = 0; t.wrongToday = 0; t.secToday = 0; }
        t.day = today; rolled = true;
      }
    });
    if (rolled) putPlan(p);
    return p.tracks;
  }

  function scoreOf(test) {
    try { var r = JSON.parse(rd(REC) || 'null'); var t = r && r.tests && r.tests[test]; if (t) return {n: (t.right | 0) + (t.wrong | 0), right: t.right | 0}; } catch (e) { /* none yet */ }
    return {n: 0, right: 0};
  }
  function testInfo(id) {
    var list = [];
    try { list = COMPETITIVE_TESTS_DATA; } catch (e) { list = window.COMPETITIVE_TESTS_DATA || []; }   // a top-level const in js/app.js
    for (var i = 0; i < (list || []).length; i++) if (list[i].id === id) return list[i];
    return {id: id, title: String(id || '').toUpperCase(), emoji: '📝'};
  }

  // ---------- counting answers into the plan ----------
  // New answers in the page's record go to today's log and to the current hour. Gaps under 5 minutes count as study time (speed).
  function sync() {
    var o = allPlans(), changed = false, now = new Date(), today = ymd(now), hr = pad(now.getHours()), t = now.getTime();
    Object.keys(o.plans).forEach(function (id) {
      var p = o.plans[id], sc = scoreOf(id);
      if (sc.n < p.seen) { if (p.seen - sc.n <= 5) p.undo = (p.undo || 0) + (p.seen - sc.n); else p.undo = 0; p.seen = sc.n; p.seenRight = sc.right; changed = true; return; }   // ↺ on a card (a few answers) or a record cleared on this device
      var d = sc.n - p.seen;
      if (d <= 0) return;
      if (p.undo > 0) { var u = Math.min(d, p.undo); p.undo -= u; p.seen += u; p.seenRight = Math.min(sc.right, p.seenRight + u); d -= u; changed = true; if (d <= 0) return; }   // answering again what was reset is not counted twice
      var r = Math.max(0, Math.min(d, sc.right - p.seenRight));
      var day = p.log[today] || (p.log[today] = {n: 0, r: 0, h: {}});
      if (day.t == null) day.t = calc(p, now).todayTarget;   // the day's target as it stood before its first answer (for the streak)
      day.n += d; day.r += r; day.h[hr] = (day.h[hr] || 0) + d;
      p.sec = (p.sec || 0) + (p.lastTs && t - p.lastTs < 300000 ? (t - p.lastTs) / 1000 : 30 * d);
      p.lastTs = t;
      p.seen = sc.n; p.seenRight = sc.right;
      changed = true;
    });
    if (changed) savePlans(o);
    return changed;
  }

  // ---------- the numbers ----------
  function calc(p, now) {
    now = now || new Date();
    var today = ymd(now), tN = dayNo(today), sN = dayNo(p.start), eN = dayNo(p.end);
    var days = eN - sN + 1, H = Math.max(0.25, (mins(p.to) - mins(p.from)) / 60), T = Math.max(1, p.total | 0);
    var done = 0, right = 0, beforeToday = 0, activeDays = 0;
    Object.keys(p.log).forEach(function (k) {
      var x = p.log[k]; done += x.n; right += x.r; if (x.n) activeDays++;
      if (dayNo(k) < tN) beforeToday += x.n;
    });
    var nowMin = now.getHours() * 60 + now.getMinutes();
    var inToday = tN >= sN && tN <= eN;
    var todayElapsedH = inToday ? Math.max(0, Math.min(H, (nowMin - mins(p.from)) / 60)) : 0;
    var pastDays = Math.max(0, Math.min(days, tN - sN));          // whole plan days before today
    var studied = pastDays * H + todayElapsedH;                     // study hours the plan has had so far
    var perHour0 = T / (days * H), perDay0 = T / days;
    var expected = Math.min(T, perHour0 * studied);
    var ahead = done - expected;
    var remaining = Math.max(0, T - done);
    var daysLeftIncl = Math.max(0, eN - Math.max(tN, sN) + 1);     // today (or the first day) to the end
    var hoursLeft = tN > eN ? 0 : (tN < sN ? days * H : (eN - tN) * H + (H - todayElapsedH));
    var perHour = hoursLeft > 0 ? remaining / hoursLeft : remaining;
    var todayN = (p.log[today] && p.log[today].n) || 0;
    var todayTarget = inToday && daysLeftIncl ? Math.ceil(Math.max(0, T - beforeToday) / daysLeftIncl) : 0;
    var perDay = inToday ? todayTarget : (tN < sN ? perDay0 : 0);   // what each day left needs now (today's target)
    // this hour: what is left of today's target over the study hours left today
    var hourTarget = 0, hourN = 0, inHours = inToday && nowMin >= mins(p.from) && nowMin < mins(p.to);
    if (inHours) {
      var hk = pad(now.getHours()), day = p.log[today] || {h: {}};
      hourN = (day.h && day.h[hk]) || 0;
      var hoursLeftToday = Math.max(1, Math.ceil((mins(p.to) - now.getHours() * 60) / 60));
      hourTarget = Math.ceil(Math.max(0, todayTarget - (todayN - hourN)) / hoursLeftToday);
    }
    // streak: days in a row that met their target, ending today (when met) or yesterday
    var streak = 0, k = today;
    if (!(p.log[k] && p.log[k].n >= Math.max(1, p.log[k].t || todayTarget))) k = addDays(k, -1);
    while (dayNo(k) >= sN && p.log[k] && p.log[k].n > 0 && p.log[k].n >= (p.log[k].t || 1)) { streak++; k = addDays(k, -1); }
    // finish date at the pace so far (questions per plan day since the start)
    var paceDays = Math.max(1, Math.min(days, tN - sN + 1)), pace = done / paceDays, finish = null;
    if (remaining === 0) finish = today;
    else if (pace > 0 && tN >= sN) finish = addDays(today, Math.ceil(remaining / pace));
    var state = tN < sN ? 'soon' : (remaining === 0 ? 'done' : (tN > eN ? 'over' : (ahead >= Math.max(1, perHour0 * 0.5) ? 'fast' : (ahead <= -Math.max(1, perHour0 * 0.5) ? 'behind' : 'ok'))));
    return {
      days: days, hours: H, total: T, perDay0: perDay0, perHour0: perHour0, done: done, right: right, remaining: remaining,
      accuracy: done ? right * 100 / done : 0, speed: p.sec > 60 ? done / (p.sec / 3600) : 0, secPerQ: done ? (p.sec || 0) / done : 0,
      ahead: ahead, pending: Math.max(0, Math.round(-ahead)), perDay: perDay, perHour: perHour, daysLeft: daysLeftIncl,
      todayN: todayN, todayTarget: todayTarget, hourN: hourN, hourTarget: hourTarget, inHours: inHours, inToday: inToday,
      streak: streak, finish: finish, late: finish && dayNo(finish) > eN, activeDays: activeDays, state: state, pct: Math.min(100, done * 100 / T)
    };
  }

  // ---------- the buttons on the test page ----------
  function inject() {
    var el = doc.getElementById('sbppStats');
    if (!el || !curTest) return;
    var p = planOf(curTest), have = doc.querySelector('.sbplan-btns');
    var host = doc.getElementById('sbppPlanHost') || el;   // the hub has its own Study plan section; the test page keeps the buttons in its stats line
    var sig = p ? JSON.stringify([p.seen, p.start, p.end, p.from, p.to, p.total, Math.floor(Date.now() / 60000)]) : 'none:' + curTest;
    if (have && have.getAttribute('data-sig') === sig) return;
    var html = '';
    if (p) {
      ensureTracks(p);
      var c = calc(p), cls = c.state === 'fast' || c.state === 'done' ? ' fast' : (c.state === 'behind' ? ' behind' : '');
      var label = c.state === 'soon' ? 'Plan starts ' + nice(p.start).replace(/ \d{4}$/, '')
        : c.state === 'done' ? 'Plan done 🎉'
        : c.state === 'over' ? 'Plan ended · ' + fmt(c.done) + '/' + fmt(c.total)
        : 'Today ' + fmt(c.todayN) + '/' + fmt(c.todayTarget) + (c.state === 'fast' ? ' ⚡' : c.state === 'behind' ? ' · ' + fmt(c.pending) + ' pending' : '');
      html += '<button type="button" class="sbpp-stat sbplan-run" data-plan="start-study" title="Start today\'s MCQ study session with Today bar">▶ Start Study</button>';
      html += '<button type="button" class="sbpp-stat sbplan-stat' + cls + '" data-plan="stats" title="Your study plan: targets, accuracy, speed and what is pending">📊 ' + esc(label) + '</button>';
    }
    html += '<button type="button" class="sbpp-stat sbplan-new" data-plan="create" title="' + (p ? 'Change your study plan' : 'Plan your study days and hours for this test') + '">🗓️ ' + (p ? 'Edit plan' : 'Create plan') + '</button>';
    if (have) have.remove();
    rings(p);
    var box = doc.createElement('span');
    box.className = 'sbplan-btns';
    box.setAttribute('data-sig', sig);
    box.innerHTML = html;
    host.insertBefore(box, host.firstChild);
  }

  // the subject circles in the page head (#sbppRings, sb-pastprep.js); without a plan the head shows the test's name
  function rings(p) {
    var host = doc.getElementById('sbppRings');
    if (!host) return;
    if (!host.getAttribute('data-name')) host.setAttribute('data-name', host.innerHTML);
    if (p && p.tracks && p.tracks.length && window.SBTodayBar && window.SBTodayBar.renderBarHtml) {
      window.SBTodayBar.addCss();
      host.innerHTML = window.SBTodayBar.renderBarHtml(p.tracks, p.tracks[0].id);
      // PST: the class and subject circles give way to the paper mix (Pedagogy 20% · Eng 25% · Sci 25% · Math 20%), between PST and Words
      if (curTest === 'pst' && window.SB_PST_MIX) {
        var list = host.querySelector('.sbtb-track-list'), mix = doc.createElement('span');
        if (list) {
          Array.prototype.slice.call(list.querySelectorAll('.sbtb-track-btn')).forEach(function (b) { if (/^(class|subj):/.test(b.getAttribute('data-track-id') || '')) b.remove(); });
          mix.className = 'sbpp-mix'; mix.title = 'The practice questions follow the PST paper mix';
          mix.innerHTML = window.SB_PST_MIX.map(function (m) { return '<b>' + m.short + '</b> ' + m.w + '%'; }).join(' · ');
          var words = list.querySelector('[data-track-id^="words:"]');
          list.insertBefore(mix, words || null);
        }
      }
    } else host.innerHTML = host.getAttribute('data-name');
  }

  // ---------- windows ----------
  function closeWin() { var m = doc.getElementById('sbplanWin'); if (m) m.remove(); doc.documentElement.classList.remove('sbpp-lock'); }
  function win(html, label) {
    closeWin();
    var w = doc.createElement('div');
    w.className = 'sbplan-modal'; w.id = 'sbplanWin';
    w.innerHTML = '<div class="sbplan-box" role="dialog" aria-modal="true" aria-label="' + esc(label) + '">' + html + '</div>';
    var page = doc.querySelector('.sbpp'), col = page && getComputedStyle(page).getPropertyValue('--pp').trim();
    if (col) w.firstChild.style.setProperty('--pp', col);   // the test's own colour, as on the page
    doc.body.appendChild(w);
    doc.documentElement.classList.add('sbpp-lock');
    var f = w.querySelector('input, button'); if (f) try { f.focus(); } catch (e) { /* ignore */ }
    return w;
  }
  // the 🧠 count's total ("🧠 12/7,313") is this test's course MCQs: the default number of questions to cover
  function poolFromPage() {
    var out = 0;
    try { var pn = window.SBPastPrep && window.SBPastPrep.poolN && window.SBPastPrep.poolN(); if (pn > 0) return pn; } catch (e) { /* the page text below */ }
    doc.querySelectorAll('#sbppStats .sbpp-prog').forEach(function (s) {
      var m = /🧠\s*[\d,]+\s*\/\s*([\d,]+)/.exec(s.textContent || '');
      if (m) out = parseInt(m[1].replace(/,/g, ''), 10) || out;
    });
    return out;
  }

  // ---------- the tracks: what is studied each day (type, class, subject, MCQs a day) ----------
  var CTI = null, ctiLoading = false;
  function loadCti() {
    if (CTI || ctiLoading) return;
    ctiLoading = true;
    fetch('content/classtests/index.json').then(function (r) { return r.json(); }).then(function (d) { CTI = d && d.classes ? d.classes : {}; fillSubjects(); })
      .catch(function () { ctiLoading = false; });   // tried again the next time the window opens
  }
  function booksOfClass(c) { return (CTI && CTI[String(c)]) || []; }
  function cleanName(n) { return String(n || '').replace(/\s*[·\uFFFD].*$/, ''); }
  function shortOf(name) {
    var w = cleanName(name).split(/\s+/).filter(Boolean);
    return (w.length > 1 ? w.map(function (x) { return x[0]; }).join('') : (w[0] || '').slice(0, 4)) || 'Subj';
  }
  function trackOf(tracks, type) { for (var i = 0; i < tracks.length; i++) if (tracks[i].type === type) return tracks[i]; return null; }
  function clsOpts(sel) { var h = ''; for (var c = 1; c <= 12; c++) h += '<option value="' + c + '"' + (c === sel ? ' selected' : '') + '>Class ' + c + '</option>'; return h; }
  function trRow(key, icon, label, tr, extra) {
    return '<div class="sbplan-tr" data-tr="' + key + '"><label class="sbplan-check"><input type="checkbox" name="tr_' + key + '"' + (tr && tr.on !== false ? ' checked' : '') + '> <span>' + icon + ' ' + label + '</span></label>' +
      '<div class="sbplan-tr-f">' + (extra || '') + '<label class="sbplan-tr-n"><input type="number" name="n_' + key + '" min="1" max="200" value="' + ((tr && (tr.targetToday | 0)) || (key === 'words' ? 10 : 15)) + '" aria-label="MCQs a day"><em>a day</em></label></div></div>';
  }
  function tracksPicker(p, t) {
    var has = !!(p && p.tracks && p.tracks.length), tr = has ? p.tracks : defaultTracksFor(curTest, 1000);
    var pa = trackOf(tr, 'past'), cl = trackOf(tr, 'class'), su = trackOf(tr, 'subject'), wo = trackOf(tr, 'words');
    function st(x) { return has ? x : (x || {}); }
    loadCti();
    return trRow('past', '📄', 'Past paper questions (' + esc(t.title) + ')', has && !pa ? {on: false} : st(pa)) +
      trRow('class', '🎓', 'Class Wise (all subjects mixed)', has && !cl ? {on: false} : st(cl), '<select name="cls_class" aria-label="Class">' + clsOpts((cl && cl.cls) || 9) + '</select>') +
      trRow('subj', '📚', 'One subject', has && !su ? {on: false} : st(su), '<select name="cls_subj" aria-label="Class">' + clsOpts((su && su.cls) || 9) + '</select><select name="book_subj" data-want="' + esc((su && su.bookKey) || '') + '" aria-label="Subject"><option>…</option></select>') +
      trRow('words', '🔤', 'Word Bank words', has && !wo ? {on: false} : st(wo));
  }
  function fillSubjects() {
    var f = doc.querySelector('[data-plan-form]'); if (!f || !f.cls_subj || !f.book_subj) return;
    if (!CTI) return;   // the subject list is not loaded yet: keep the book the plan has until it is
    var books = booksOfClass(f.cls_subj.value), want = f.book_subj.getAttribute('data-want') || f.book_subj.value;
    f.book_subj.innerHTML = books.map(function (b) { return '<option value="' + esc(b.s) + '"' + (b.s === want ? ' selected' : '') + '>' + esc(cleanName(b.name)) + '</option>'; }).join('') || '<option value="">No subjects</option>';
    f.book_subj.setAttribute('data-want', '');
  }
  doc.addEventListener('change', function (e) { if (e.target && e.target.name === 'cls_subj') fillSubjects(); });
  // the plan's tracks from the form; a track that stays keeps what it has done
  function buildTracks(v, old) {
    var tid = String(curTest || 'pst').toLowerCase(), tUp = tid.toUpperCase(), out = [], T = v.total;
    var f = doc.querySelector('[data-plan-form]');
    function keep(t) {
      var o = (old || []).filter(function (x) { return x.id === t.id && x.cls === t.cls && x.bookKey === t.bookKey; })[0];
      if (o) ['doneToday', 'rightToday', 'wrongToday', 'totalDone', 'lastPos', 'day'].forEach(function (k) { if (o[k] != null) t[k] = o[k]; });
      return t;
    }
    function base(o) { o.doneToday = 0; o.rightToday = 0; o.wrongToday = 0; o.totalDone = 0; return o; }
    function n(k, d) { var x = parseInt(f['n_' + k].value, 10); return x > 0 ? Math.min(200, x) : d; }
    function plan() { return Math.max(1, Math.round(T / Math.max(1, v.rows))); }
    if (v.tr_past) out.push(keep(base({id: 'past:' + tid, type: 'past', code: tUp, title: tUp + ' Past Paper', color: '#2563eb', targetToday: n('past', 15), totalPlan: plan()})));
    if (v.tr_class) { var c = parseInt(f.cls_class.value, 10) || 9; out.push(keep(base({id: 'class:' + tid, type: 'class', code: 'C' + c, title: 'Class ' + c + ' (all subjects)', cls: c, color: '#059669', targetToday: n('class', 15), totalPlan: plan()}))); }
    if (v.tr_subj) {
      var sc = parseInt(f.cls_subj.value, 10) || 9, bk = f.book_subj.value, bo = booksOfClass(sc).filter(function (b) { return b.s === bk; })[0], nm = bo ? cleanName(bo.name) : 'Subject';
      var os = (old || []).filter(function (x) { return x.type === 'subject'; })[0];
      if (!bo && os && (!bk || bk === os.bookKey)) { bk = os.bookKey; nm = String(os.title || '').replace(/ · Class \d+$/, '') || nm; sc = os.cls || sc; }   // the list did not load: the plan keeps its book
      out.push(keep(base({id: 'subj:' + tid, type: 'subject', code: shortOf(nm), title: nm + ' · Class ' + sc, cls: sc, bookKey: bk, color: '#d97706', targetToday: n('subj', 15), totalPlan: plan()})));
    }
    if (v.tr_words) out.push(keep(base({id: 'words:' + tid, type: 'words', code: 'Words', title: 'Word Bank Vocabulary', color: '#7c3aed', targetToday: n('words', 10), totalPlan: plan()})));
    return out;
  }

  function openCreate() {
    var t = testInfo(curTest), p = planOf(curTest), today = ymd(new Date());
    var pool = poolFromPage() || (p && p.pool) || 0;
    var v = p || {start: today, end: addDays(today, 29), from: '16:00', to: '18:00', total: pool || 1000};
    win('<div class="sbplan-h"><h3>🗓️ ' + (p ? 'Edit' : 'Create') + ' your ' + esc(t.title) + ' study plan</h3>' +
        '<button type="button" class="sbplan-x" data-plan="close" aria-label="Close">✕</button></div>' +
      '<form class="sbplan-form" data-plan-form="1">' +
        '<div class="sbplan-row"><label><span>Start date</span><input type="date" name="start" required value="' + esc(v.start) + '"></label>' +
          '<label><span>End date</span><input type="date" name="end" required value="' + esc(v.end) + '"></label></div>' +
        '<div class="sbplan-row"><label><span>Study daily from</span><input type="time" name="from" required value="' + esc(v.from) + '"></label>' +
          '<label><span>to</span><input type="time" name="to" required value="' + esc(v.to) + '"></label></div>' +
        '<label><span>Questions to cover</span><input type="number" name="total" min="1" max="200000" required value="' + esc(v.total) + '">' +
          (pool ? '<small>' + esc(t.title) + ' has ' + fmt(pool) + ' course MCQs (🧠). Past paper questions count too.</small>' : '<small>Every question you answer in this test counts.</small>') + '</label>' +
        '<div class="sbplan-sec-ttl">What to study each day (Today bar)</div>' +
        '<div class="sbplan-tracks-picker">' + tracksPicker(p, t) + '</div>' +
        '<small class="sbplan-tnote">Each ticked row is one ring on the Today bar. Set how many MCQs of it you want every day.</small>' +
        '<label class="sbplan-check"><input type="checkbox" name="notify"' + (!p || p.notify ? ' checked' : '') + '> <span>🔔 Remind me when study time comes</span></label>' +
        '<div class="sbplan-preview" aria-live="polite"></div>' +
        '<div class="sbplan-err" role="alert"></div>' +
        '<div class="sbplan-acts">' +
          (p ? '<button type="button" class="sbpp-btn sbplan-del" data-plan="delete">Delete plan</button>' : '') +
          '<button type="button" class="sbpp-btn" data-plan="close">Cancel</button>' +
          '<button type="submit" class="sbpp-btn sbplan-go">' + (p ? 'Save plan' : 'Create plan') + '</button></div>' +
      '</form>', 'Study plan');
    fillSubjects();
    preview();
  }
  function formVals() {
    var f = doc.querySelector('[data-plan-form]');
    if (!f) return null;
    return {
      start: f.start.value,
      end: f.end.value,
      from: f.from.value,
      to: f.to.value,
      total: parseInt(f.total.value, 10) || 0,
      notify: f.notify.checked,
      tr_past: f.tr_past ? f.tr_past.checked : true,
      tr_class: f.tr_class ? f.tr_class.checked : true,
      tr_subj: f.tr_subj ? f.tr_subj.checked : true,
      tr_words: f.tr_words ? f.tr_words.checked : true,
      rows: (f.tr_past && f.tr_past.checked ? 1 : 0) + (f.tr_class && f.tr_class.checked ? 1 : 0) + (f.tr_subj && f.tr_subj.checked ? 1 : 0) + (f.tr_words && f.tr_words.checked ? 1 : 0)
    };
  }
  function check(v) {
    if (!v.start || !v.end || !v.from || !v.to) return 'Pick the dates and the study hours.';
    if (dayNo(v.end) < dayNo(v.start)) return 'The end date must be on or after the start date.';
    if (dayNo(v.end) < dayNo(ymd(new Date()))) return 'The end date has already passed.';
    if (mins(v.to) - mins(v.from) < 15) return 'The study hours must end at least 15 minutes after they start (on the same day).';
    if (v.total < 1) return 'Enter how many questions to cover.';
    if (!v.rows) return 'Tick at least one thing to study each day.';
    return '';
  }
  function preview() {
    var v = formVals(), box = doc.querySelector('.sbplan-preview');
    if (!v || !box) return;
    var err = check(v);
    if (err) { box.innerHTML = ''; return; }
    var days = dayNo(v.end) - dayNo(v.start) + 1, H = (mins(v.to) - mins(v.from)) / 60;
    box.innerHTML = '<b>' + fmt(days) + ' day' + (days === 1 ? '' : 's') + '</b> × <b>' + one(H) + ' h</b> a day = ' + one(days * H) + ' study hours. ' +
      'Target: <b>' + fmt(Math.ceil(v.total / days)) + ' questions a day</b>, about <b>' + one(v.total / (days * H)) + ' an hour</b>' +
      (v.total / (days * H) > 120 ? ' <span class="sbplan-warn">(that is a lot: more days or hours will help)</span>' : '') + '.';
  }
  function submit() {
    var v = formVals(), err = check(v), box = doc.querySelector('.sbplan-err');
    if (err) { if (box) box.textContent = err; return; }
    sync();
    var old = planOf(curTest), sc = scoreOf(curTest);
    var p = old || {v: 1, test: curTest, created: Date.now(), seen: sc.n, seenRight: sc.right, log: {}, sec: 0, last: null};
    p.start = v.start; p.end = v.end; p.from = v.from; p.to = v.to; p.total = v.total; p.notify = v.notify; p.pool = poolFromPage() || p.pool || 0;
    p.sent = {};   // reminders are worked out again for the new hours

    var tracks = buildTracks(v, old && old.tracks);
    p.tracks = tracks;

    putPlan(p);
    if (v.notify) askPermission();
    closeWin();
    inject();
    openStats();
  }

  function tile(icon, big, small, cls) {
    return '<div class="sbplan-tile' + (cls ? ' ' + cls : '') + '"><span class="sbplan-ti">' + icon + '</span><b>' + big + '</b><small>' + small + '</small></div>';
  }
  function openStats() {
    sync();
    var p = planOf(curTest);
    if (!p) { openCreate(); return; }
    ensureTracks(p);
    var t = testInfo(curTest), c = calc(p);
    var msg;
    if (c.state === 'soon') msg = 'Your plan starts on <b>' + nice(p.start) + '</b> at ' + niceTime(p.from) + '. You can start early: everything you answer counts.';
    else if (c.state === 'done') msg = '🎉 You covered all ' + fmt(c.total) + ' questions. Well done!';
    else if (c.state === 'over') msg = 'The plan ended on ' + nice(p.end) + ' with ' + fmt(c.remaining) + ' questions left. Edit the plan to give yourself more days.';
    else if (c.state === 'fast') msg = '⚡ <b>You are fast!</b> ' + fmt(c.ahead) + ' questions ahead of plan, so the rest needs only ' + fmt(Math.ceil(c.perDay)) + ' a day (was ' + fmt(Math.ceil(c.perDay0)) + '). Keep going into the next hours’ and days’ work.';
    else if (c.state === 'behind') msg = '⏳ <b>' + fmt(c.pending) + ' questions pending</b> from missed time. They are spread over the ' + fmt(c.daysLeft) + ' day' + (c.daysLeft === 1 ? '' : 's') + ' left: now ' + fmt(Math.ceil(c.perDay)) + ' a day, about ' + one(c.perHour) + ' an hour.';
    else msg = '✅ <b>On track.</b> Keep to about ' + one(c.perHour) + ' questions an hour.';
    var todayLine = c.inToday ? (c.todayN >= c.todayTarget && c.todayTarget > 0
      ? '✔ Today’s target is done. Anything more counts towards the next days.'
      : 'Today: ' + fmt(Math.max(0, c.todayTarget - c.todayN)) + ' more to reach ' + fmt(c.todayTarget) + '.' + (c.inHours ? ' This hour: ' + fmt(c.hourN) + '/' + fmt(c.hourTarget) + '.' : ' Study hours: ' + niceTime(p.from) + '–' + niceTime(p.to) + '.')) : '';
    var notifyOk = !('Notification' in window) ? 'unsupported' : Notification.permission;

    var todayBarHtml = '';
    if (window.SBTodayBar && window.SBTodayBar.renderBarHtml && p.tracks && p.tracks.length) {
      try { window.SBTodayBar.addCss(); } catch (e) { /* the rings keep their plain look */ }   // the rings are drawn by this stylesheet; without it they showed as grey boxes
      todayBarHtml = '<div class="sbplan-today-bar-wrap">' + window.SBTodayBar.renderBarHtml(p.tracks, p.tracks[0].id) + '</div>';
    }

    win('<div class="sbplan-h"><h3>📊 ' + esc(t.title) + ' study plan</h3><button type="button" class="sbplan-x" data-plan="close" aria-label="Close">✕</button></div>' +
      '<div class="sbplan-sub">' + nice(p.start) + ' → ' + nice(p.end) + ' · ' + niceTime(p.from) + '–' + niceTime(p.to) + ' daily</div>' +
      todayBarHtml +
      '<div class="sbplan-bar" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="' + Math.round(c.pct) + '"><span style="width:' + c.pct.toFixed(1) + '%"></span></div>' +
      '<div class="sbplan-barl"><b>' + fmt(c.done) + '</b> of ' + fmt(c.total) + ' questions · ' + Math.floor(c.pct) + '%</div>' +
      '<div class="sbplan-msg sbplan-' + c.state + '">' + msg + (todayLine ? '<div class="sbplan-today">' + todayLine + '</div>' : '') + '</div>' +
      '<div class="sbplan-tiles">' +
        tile('📅', fmt(c.days), 'total days · ' + fmt(c.daysLeft) + ' left') +
        tile('❓', fmt(c.total), 'total questions · ' + fmt(c.remaining) + ' left') +
        tile('🎯', fmt(Math.ceil(c.perDay)), 'per day now' + (Math.ceil(c.perDay) !== Math.ceil(c.perDay0) ? ' (plan ' + fmt(Math.ceil(c.perDay0)) + ')' : '')) +
        tile('⏱️', one(c.perHour), 'per hour now' + (Math.abs(c.perHour - c.perHour0) > 0.05 ? ' (plan ' + one(c.perHour0) + ')' : '')) +
        tile('✔', c.done ? Math.round(c.accuracy) + '%' : '–', 'accuracy (' + fmt(c.right) + ' right)') +
        tile('⚡', c.speed ? one(c.speed) + '/h' : '–', c.secPerQ ? 'speed · ' + Math.round(c.secPerQ) + ' s a question' : 'speed') +
        tile('⏳', fmt(c.pending), 'pending (missed time)', c.pending ? 'warn' : '') +
        tile('🔥', fmt(c.streak), 'day streak') +
        tile('🏁', c.finish ? nice(c.finish).replace(/ \d{4}$/, '') : '–', c.finish ? (c.late ? 'finish at this pace: after your end date' : 'finish at this pace') : 'finish date (after your first answers)', c.late ? 'warn' : '') +
      '</div>' +
      (p.notify ? (notifyOk === 'denied' ? '<p class="sbplan-note">🔕 This browser blocks SpaceBook notifications. Allow them in the site settings, or see the banner when study time comes.</p>'
        : notifyOk === 'default' ? '<p class="sbplan-note"><button type="button" class="sbpp-btn" data-plan="allow">🔔 Allow notifications</button></p>'
        : '<p class="sbplan-note">🔔 Reminders at ' + niceTime(p.from) + ' and an hour before ' + niceTime(p.to) + ' if today’s work is not done, while SpaceBook is open. The Android app reminds you even when it is closed.</p>') : '') +
      '<div class="sbplan-acts"><button type="button" class="sbpp-btn" data-plan="create">🗓️ Edit plan</button>' +
        '<button type="button" class="sbpp-btn sbplan-go" data-plan="start-study">▶ Start Today\'s Study</button></div>', 'Study plan statistics');
  }

  // ---------- where the student left off, and going back there ----------
  function selVal(act) { var s = doc.querySelector('#sbppBar select[data-act="' + act + '"]'); return s ? s.value : null; }
  function curTab() { var b = doc.querySelector('.sbpp-tabs [aria-selected="true"]'); return b ? b.getAttribute('data-tab') : 'past'; }
  doc.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('.sbpp-opt[data-act="ans"]');
    if (!b || b.disabled || !curTest) return;
    var p = planOf(curTest);
    if (!p) return;
    p.last = {tab: curTab(), n: parseInt(b.getAttribute('data-n'), 10) || 1, cls: selVal('cls'), paper: selVal('paper'), book: selVal('book-pick'), ts: Date.now()};
    putPlan(p);
  }, true);

  function waitFor(test, ms) {
    return new Promise(function (ok) {
      var t0 = Date.now();
      (function tick() { var r = test(); if (r) ok(r); else if (Date.now() - t0 > (ms || 8000)) ok(null); else setTimeout(tick, 120); })();
    });
  }
  function setSel(act, v) {
    var s = doc.querySelector('#sbppBar select[data-act="' + act + '"]');
    if (!s || v == null || s.value === String(v)) return false;
    if (!Array.prototype.some.call(s.options, function (o) { return o.value === String(v); })) return false;
    s.value = String(v);
    s.dispatchEvent(new Event('change', {bubbles: true}));
    return true;
  }
  function rowsReady() { return doc.querySelector('#sbppBody .sbpp-row') && !doc.querySelector('#sbppBody .sbpp-wait'); }
  // open the test (from anywhere in the site) at the question to study next
  // opens a test's page (Tests Preps) and waits for it; true once the page is up
  // hub = true: the test's hub screen (Create plan lives there); otherwise the test screen itself (sb-pastprep.js: SBPP_DIRECT skips the hub)
  function openTest(test, hub) {
    closeWin();
    var onHub = !!doc.querySelector('.sbpp-hubv, .sbpp-setupv');
    if (doc.querySelector('.sbpp') && curTest === test && (hub || !onHub)) return Promise.resolve(true);
    var nav = doc.querySelector('[data-page="tests-preps"]');
    if (nav && !doc.querySelector('.preps-universe-wrapper, .sbpp')) try { nav.click(); } catch (e) { /* the page opens below anyway */ }
    return waitFor(function () { return typeof window.openCompetitiveTestModal === 'function' && (doc.getElementById('dashboard-body') || doc.getElementById('page-content')); }, 10000)
      .then(function (ok) { if (!ok) return null; window.SBPP_DIRECT = !hub; window.openCompetitiveTestModal(test); return waitFor(function () { return doc.querySelector(hub ? '.sbpp-hubv' : '.sbpp-tabs'); }); });
  }
  // the Study Plan page's "Make a plan for Test Preps": the test's own page with its Create plan (or Edit plan) window open
  function createFor(test) {
    return openTest(test, true).then(function (ok) {
      if (!ok) return false;
      return waitFor(function () { return curTest === test && doc.querySelector('.sbplan-btns'); }, 10000).then(function (b) {
        if (!b) return false;
        // the test's question count (its pool) shows a moment later; the window reads it
        return waitFor(function () { return doc.querySelector('#sbppStats .sbpp-prog'); }, 2500).then(function () { openCreate(); return true; });
      });
    });
  }
  // every test plan of this person, for the Study Plan page's "My plans"
  function testPlans() {
    sync();
    var o = allPlans();
    return Object.keys(o.plans).map(function (id) { var p = planOf(id); return p ? {test: id, info: testInfo(id), plan: p, calc: calc(p)} : null; }).filter(Boolean);
  }
  function resume(test) {
    var p = planOf(test), L = (p && p.last) || null;
    var start = openTest(test);
    return start.then(function (ok) {
      if (!ok || !L) return null;
      if (L.tab && curTab() !== L.tab) { var tb = doc.querySelector('.sbpp-tabs [data-tab="' + L.tab + '"]'); if (tb) tb.click(); }
      return waitFor(function () { return doc.querySelector('#sbppBar select') || rowsReady(); });
    }).then(function (ok) {
      if (!ok || !L) return null;
      if (L.tab === 'past' && setSel('paper', L.paper)) return waitFor(rowsReady);
      if (L.cls && setSel('cls', L.cls)) return waitFor(rowsReady);
      return waitFor(rowsReady);
    }).then(function (ok) {
      if (!ok || !L) return null;
      if (L.tab === 'subject' && setSel('book-pick', L.book)) return waitFor(rowsReady);
      return true;
    }).then(function (ok) {
      if (!L) { var tbar = doc.getElementById('sbppBar'); if (tbar) tbar.scrollIntoView({block: 'start'}); return; }
      if (!ok) return;
      var target = (L.n || 0) + 1;
      var exists = function (n) { return doc.querySelector('#sbppBody .sbpp-row[data-n="' + n + '"]'); };
      var page = Math.floor((target - 1) / PER_PAGE);
      var go = function (pg) {
        var pb = doc.querySelector('#sbppBody .sbpp-pg[data-page="' + pg + '"]');
        if (pb) { pb.click(); return true; }
        var ps = doc.querySelector('#sbppBody select[data-act="cw-page"]');
        if (ps && Array.prototype.some.call(ps.options, function (o) { return o.value === String(pg); })) { ps.value = String(pg); ps.dispatchEvent(new Event('change', {bubbles: true})); return true; }
        return false;
      };
      if (!exists(target) && !go(page)) target = L.n;   // the last question of the paper: show it again
      if (!exists(target)) go(Math.floor((target - 1) / PER_PAGE));
      return waitFor(function () { return exists(target); }, 4000).then(function (row) {
        if (!row) return;
        row.classList.add('sbplan-focus');
        try { row.scrollIntoView({block: 'center', behavior: 'smooth'}); } catch (e) { row.scrollIntoView(); }
        setTimeout(function () { row.classList.remove('sbplan-focus'); }, 6000);
      });
    });
  }

  // ---------- reminders ----------
  function askPermission() {
    try { if ('Notification' in window && Notification.permission === 'default') Notification.requestPermission().then(function () { if (doc.getElementById('sbplanWin') && planOf(curTest)) openStats(); }); } catch (e) { /* old browsers */ }
  }
  function notify(test, title, body) {
    var url = location.pathname + '?start&sbplan=' + encodeURIComponent(test);   // ?start: past the landing page
    var shown = false;
    try {
      if ('Notification' in window && Notification.permission === 'granted') {
        var opts = {body: body, tag: 'sbplan-' + test, icon: 'icons/icon-192.png', badge: 'icons/icon-192.png', data: {url: url, sbplan: test}, renotify: true};
        if (navigator.serviceWorker && navigator.serviceWorker.controller) {
          navigator.serviceWorker.ready.then(function (reg) { return reg.showNotification(title, opts); }).catch(function () {
            var n2 = new Notification(title, opts); n2.onclick = function () { window.focus(); resume(test); n2.close(); };
          });
        } else {
          var n = new Notification(title, opts);
          n.onclick = function () { window.focus(); resume(test); n.close(); };
        }
        shown = true;
      }
    } catch (e) { shown = false; }
    if (!shown || doc.visibilityState === 'visible') banner(test, title, body);
  }
  function banner(test, title, body) {
    var old = doc.getElementById('sbplanToast'); if (old) old.remove();
    var b = doc.createElement('div');
    b.id = 'sbplanToast'; b.className = 'sbplan-toast'; b.setAttribute('role', 'status');
    b.innerHTML = '<div><b>' + esc(title) + '</b><span>' + esc(body) + '</span></div>' +
      '<button type="button" class="sbpp-btn sbplan-go" data-plan="toast-go" data-test="' + esc(test) + '">▶ Study now</button>' +
      '<button type="button" class="sbplan-x" data-plan="toast-x" aria-label="Close">✕</button>';
    doc.body.appendChild(b);
  }
  // every 30 s: study time started, or one hour left with today's work not done
  function tick() {
    if (sync()) inject();
    var o = allPlans(), now = new Date(), today = ymd(now), m = now.getHours() * 60 + now.getMinutes(), changed = false;
    Object.keys(o.plans).forEach(function (id) {
      var p = o.plans[id];
      if (!p.notify) return;
      var tN = dayNo(today);
      if (tN < dayNo(p.start) || tN > dayNo(p.end)) return;
      var c = calc(p, now), t = testInfo(id), sent = p.sent || (p.sent = {});
      if (c.remaining === 0) return;
      var a = mins(p.from), z = mins(p.to);
      if (m >= a && m < Math.min(z, a + 30) && sent.start !== today) {
        sent.start = today; changed = true;
        notify(id, '📚 Study time: ' + t.title, 'Today’s target: ' + fmt(Math.max(0, c.todayTarget - c.todayN)) + ' questions (about ' + one(c.perHour) + ' an hour)' +
          (c.pending ? ' · ' + fmt(c.pending) + ' pending' : '') + '. Tap to continue where you left off.');
      }
      if (z - a >= 90 && m >= z - 60 && m < z && sent.late !== today && c.todayN < c.todayTarget) {
        sent.late = today; changed = true;
        notify(id, '⏳ One hour left: ' + t.title, fmt(c.todayTarget - c.todayN) + ' questions left for today. Tap to study now.');
      }
    });
    if (changed) savePlans(o);
  }

  function launchStudy(test) {
    closeWin();
    try {   // no free question left and no Test Module: say so before the run opens
      var A = window.SBAccess;
      if (A && A.unlimited && A.free && !A.unlimited('prep_q', {}) && A.free('prep_q').used >= A.free('prep_q').limit && window.SBMcqLimit && window.SBMcqLimit.blocked) { window.SBMcqLimit.blocked(); return; }
    } catch (e) { /* the run opens */ }
    if (window.SBPrepRun && window.SBPrepRun.open) {
      window.SBPrepRun.open(test);
    } else {
      var s = doc.createElement('script');
      s.src = 'js/sb_today_bar.js?v=' + Date.now();
      s.onload = function () {
        if (window.SBPrepRun && window.SBPrepRun.open) window.SBPrepRun.open(test);
      };
      doc.head.appendChild(s);
    }
  }

  // ---------- events ----------
  doc.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-plan]');
    if (!b) return;
    var a = b.getAttribute('data-plan');
    if (a === 'create') openCreate();
    else if (a === 'stats') openStats();
    else if (a === 'close') closeWin();
    else if (a === 'start-study' || a === 'continue') launchStudy(curTest);
    else if (a === 'allow') askPermission();
    else if (a === 'delete') {
      if (b.getAttribute('data-sure') !== '1') { b.setAttribute('data-sure', '1'); b.textContent = 'Tap again to delete'; return; }
      dropPlan(curTest); closeWin(); inject();
    }
    else if (a === 'toast-go') { var tt = b.getAttribute('data-test'); var to = doc.getElementById('sbplanToast'); if (to) to.remove(); resume(tt); }
    else if (a === 'toast-x') { var tx = doc.getElementById('sbplanToast'); if (tx) tx.remove(); }
  });
  doc.addEventListener('click', function (e) {   // a subject circle in the page head: that subject's numbers for today, "Study this now"
    var b = e.target.closest && e.target.closest('#sbppRings .sbtb-track-btn');
    if (!b || !window.SBTodayBar) return;
    var p = planOf(curTest), id = b.getAttribute('data-track-id');
    var trk = p && (p.tracks || []).filter(function (x) { return x.id === id; })[0];
    if (trk) window.SBTodayBar.openTrackModal(trk, p, {onStudyNow: function () { launchStudy(curTest); }});
  });
  doc.addEventListener('click', function (e) {   // a click on the dark backdrop closes the window
    if (e.target && e.target.id === 'sbplanWin') closeWin();
  });
  doc.addEventListener('submit', function (e) {
    if (e.target && e.target.getAttribute && e.target.getAttribute('data-plan-form')) { e.preventDefault(); submit(); }
  });
  doc.addEventListener('input', function (e) { if (e.target.closest && e.target.closest('[data-plan-form]')) { preview(); var er = doc.querySelector('.sbplan-err'); if (er) er.textContent = ''; } });
  doc.addEventListener('keydown', function (e) { if (e.key === 'Escape' && doc.getElementById('sbplanWin')) closeWin(); });
  doc.addEventListener('spacebook:auth', function () { inject(); });
  if (navigator.serviceWorker) {
    navigator.serviceWorker.addEventListener('message', function (e) {
      if (e.data && e.data.type === 'sbplan-open' && e.data.test) { window.focus(); resume(e.data.test); }
    });
  }

  // which test is open: the cards call openCompetitiveTestModal(id) (sb-pastprep.js); wrap it to learn the id
  function hook() {
    var f = window.openCompetitiveTestModal;
    if (typeof f !== 'function' || f.__sbPlan) return;
    var w = function (id) { curTest = id; return f.apply(this, arguments); };
    w.__sbPlan = true;
    window.openCompetitiveTestModal = w;
    if (window.SBPastPrep && window.SBPastPrep.open === f) window.SBPastPrep.open = w;
  }
  hook();
  if (window.MutationObserver) {
    new MutationObserver(function () {
      hook();
      if (!doc.querySelector('.sbpp')) return;
      if (sync()) { var s = doc.querySelector('.sbplan-btns'); if (s) s.removeAttribute('data-sig'); }
      inject();
    }).observe(doc.body, {childList: true, subtree: true});
  }
  setInterval(tick, 30000);
  setTimeout(tick, 4000);

  // opened from a reminder: ?sbplan=<test>
  var q = /[?&]sbplan=([^&#]+)/.exec(location.search);
  if (q) {
    var want = decodeURIComponent(q[1]);
    try { history.replaceState(null, '', location.pathname + location.search.replace(/([?&])sbplan=[^&#]*&?/, '$1').replace(/[?&]$/, '') + location.hash); } catch (e) { /* keep the address */ }
    setTimeout(function () { resume(want); }, 600);
  }

  // js/sb_study_plan.js (the Study Plan page) owns window.SBStudyPlan too: add to it, never replace it (its reminders, removePlan and startStudy are used by the app)
  var origStartStudy = (window.SBStudyPlan && window.SBStudyPlan.startStudy) || window._sbTextbookStartStudy;
  window.SBStudyPlan = Object.assign(window.SBStudyPlan || {}, {
    resume: resume,
    plan: planOf,
    createFor: createFor,
    testPlans: testPlans,
    dropTestPlan: function (test) { dropPlan(test); },
    calc: calc,
    save: putPlan,
    sync: sync,
    _tick: tick,
    startStudy: function (t) {
      if (t && (t.classId || t.sessions || (typeof t === 'object' && t.id && t.start))) {
        if (window._sbTextbookStartStudy) return window._sbTextbookStartStudy(t);
        if (origStartStudy && origStartStudy !== launchStudy) return origStartStudy(t);
      }
      return launchStudy(t);
    },
    launchStudy: launchStudy
  });
})();
