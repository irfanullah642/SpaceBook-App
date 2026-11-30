/* sb_today_bar.js — Today Bar, Track Stats Modals, and Celebrations for SpaceBook Plans.
 *
 * Designed for Test Preps plan (MCQs only) and reusable by the Study Plan.
 * Provides:
 *  1. SBTodayBar.renderBar(container, { tracks, activeTrackId, onTrackClick, onSwitchTrack })
 *     Sticky compact horizontal bar with circular percentage rings, track labels (PST, C9-Bio, Ph, Words),
 *     done vs left counts, green dot indicator under active track, sideways scroll on phones.
 *  2. SBTodayBar.openTrackModal(track, plan, { onStudyNow, onClose })
 *     Modal with today's done/left, right/wrong, accuracy %, time spent, weak chapters/topics,
 *     overall progress, Word Bank stats, and big "Study this now" button.
 *  3. SBTodayBar.renderTrackCelebration(track, nextTrack, { onStartNext, onReview, onBackToPlan })
 *     Confetti, big checkmark, score summary, strong button to start next track.
 *  4. SBTodayBar.renderGrandCelebration(plan, stats, { onSeeTomorrow, onBackToPlan })
 *     Trophy, all rings full, grand totals, streak, coins, tomorrow's target button.
 *  5. SBPrepRun.open(testId, options)
 *     Runs today's work for Test Preps: MCQ screens one at a time with Next, How to solve, Urdu toggle, View in book.
 */
(function () {
  'use strict';
  if (window.__sbTodayBar) return;
  window.__sbTodayBar = true;

  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  const ARABIC = /[\u0600-\u06FF]/g, LATIN = /[A-Za-z]/g;
  const isUrdu = s => { const str = String(s || ''); return (str.match(ARABIC) || []).length > (str.match(LATIN) || []).length; };
  const dirOf = s => isUrdu(s) ? 'rtl' : 'ltr';
  const pad = n => String(n).padStart(2, '0');
  const fmt = n => Number(n || 0).toLocaleString('en-US');

  function plain(t) { return esc(t).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/\n/g, '<br>'); }
  function tex(t, display) {
    if (window.katex && window.katex.renderToString) {
      try { return window.katex.renderToString(t, {throwOnError: false, displayMode: !!display, output: 'html'}); } catch (e) { /* fallback */ }
    }
    return '<span class="sbpp-tex">' + esc(t) + '</span>';
  }
  function richText(s) {
    s = String(s == null ? '' : s);
    const re = /\$\$([\s\S]+?)\$\$|\$([^$\n]+?)\$|\\\(([\s\S]+?)\\\)/g;
    let out = '', last = 0, m;
    while ((m = re.exec(s))) {
      out += plain(s.slice(last, m.index)) + tex(m[1] || m[2] || m[3], !!m[1]);
      last = re.lastIndex;
    }
    return out + plain(s.slice(last));
  }
  function stem(q) { return String(q || '').replace(/\s*○[\s\S]*$/, ''); }

  // ---------------------------------------------------------------- SVG Circular Ring
  function makeRingSvg(pct, color, size) {
    const sz = size || 44;
    const r = 18;
    const c = 2 * Math.PI * r; // ~113.097
    const p = Math.max(0, Math.min(100, Math.round(pct || 0)));
    const offset = c * (1 - p / 100);
    const col = color || '#2563eb';
    return `<svg class="sbtb-ring" viewBox="0 0 44 44" width="${sz}" height="${sz}" aria-hidden="true">
      <circle class="sbtb-ring-bg" cx="22" cy="22" r="${r}" fill="none" stroke="#e2e8f0" stroke-width="3.5" />
      <circle class="sbtb-ring-fg" cx="22" cy="22" r="${r}" fill="none" stroke="${col}" stroke-width="3.5"
        stroke-dasharray="${c.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}" stroke-linecap="round"
        transform="rotate(-90 22 22)" />
      <text x="22" y="26" text-anchor="middle" class="sbtb-ring-txt">${p}%</text>
    </svg>`;
  }

  // ---------------------------------------------------------------- Confetti Engine
  function triggerConfetti(canvas) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const w = canvas.width = canvas.offsetWidth || 360;
    const h = canvas.height = canvas.offsetHeight || 300;
    const colors = ['#2563eb', '#16a34a', '#f59e0b', '#ec4899', '#8b5cf6', '#06b6d4', '#ef4444'];
    const pieces = [];
    for (let i = 0; i < 70; i++) {
      pieces.push({
        x: w * Math.random(),
        y: -10 - Math.random() * 80,
        vx: (Math.random() - 0.5) * 4,
        vy: 2 + Math.random() * 4.5,
        size: 5 + Math.random() * 6,
        color: colors[Math.floor(Math.random() * colors.length)],
        tilt: Math.random() * 10,
        tiltV: 0.1 + Math.random() * 0.15,
        rot: Math.random() * 360
      });
    }
    let frame = 0;
    function anim() {
      ctx.clearRect(0, 0, w, h);
      pieces.forEach(p => {
        p.x += p.vx;
        p.y += p.vy;
        p.tilt += p.tiltV;
        p.rot += 2;
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate((p.rot * Math.PI) / 180);
        ctx.fillStyle = p.color;
        ctx.fillRect(-p.size / 2, -p.size / 2, p.size, p.size * Math.cos(p.tilt));
        ctx.restore();
      });
      if (++frame < 180) requestAnimationFrame(anim);
      else ctx.clearRect(0, 0, w, h);
    }
    requestAnimationFrame(anim);
  }

  // ---------------------------------------------------------------- Today Bar Renderer
  // 2026-11-22 "simple and smart": up to five plain circles, the label and % INSIDE each ring, a tiny green dot under the open one
  function circleSvg(pct, color) {
    const r = 20, c = 2 * Math.PI * r, p = Math.max(0, Math.min(100, Math.round(pct || 0)));
    const col = p >= 100 ? '#16a34a' : (color || '#2563eb');
    return `<svg class="sbtb-csvg" viewBox="0 0 46 46" aria-hidden="true"><circle cx="23" cy="23" r="${r}" fill="none" stroke="#e2e8f0" stroke-width="3.5"/>` +
      `<circle cx="23" cy="23" r="${r}" fill="none" stroke="${col}" stroke-width="3.5" stroke-linecap="round" stroke-dasharray="${c.toFixed(2)}" stroke-dashoffset="${(c * (1 - p / 100)).toFixed(2)}" transform="rotate(-90 23 23)"/></svg>`;
  }
  function renderBarHtml(tracks, activeTrackId) {
    return `<div class="sbtb-bar" role="toolbar" aria-label="Today's study tracks">
      <div class="sbtb-track-list">
        ${(tracks || []).slice(0, 5).map(t => {
          const isActive = t.id === activeTrackId;
          const done = t.doneToday || 0;
          const target = t.targetToday || 1;
          const pct = Math.min(100, Math.round((done * 100) / target));
          return `<button type="button" class="sbtb-track-btn${isActive ? ' on' : ''}" data-track-id="${esc(t.id)}" aria-pressed="${isActive}" title="${esc(t.title)}: ${done}/${target} done (${pct}%)">
            <span class="sbtb-c">${circleSvg(pct, t.color)}<span class="sbtb-cl"><b>${esc(t.code || t.title)}</b><i>${pct}%</i></span></span>
            <span class="sbtb-dot${isActive ? ' active' : ''}" aria-hidden="true"></span>
          </button>`;
        }).join('')}
      </div>
    </div>`;
  }

  // ---------------------------------------------------------------- Track Statistics Modal
  function openTrackModal(track, plan, options) {
    options = options || {};
    const old = document.getElementById('sbtbTrackModal');
    if (old) old.remove();

    const done = track.doneToday || 0;
    const target = track.targetToday || 1;
    const left = Math.max(0, target - done);
    const right = track.rightToday || 0;
    const wrong = track.wrongToday || 0;
    const acc = done > 0 ? Math.round((right * 100) / done) : 0;
    const totalDone = track.totalDone || done;
    const totalPlan = track.totalPlan || target;
    const overallPct = totalPlan > 0 ? Math.min(100, Math.round((totalDone * 100) / totalPlan)) : 0;

    const secs = track.secToday || 0;
    const timeText = secs < 60 ? `${secs}s` : `${Math.floor(secs / 60)}m ${secs % 60}s`;

    // Weak topics / chapters
    let weakHtml = '';
    const weakList = track.weakTopics || [];
    if (weakList.length) {
      weakHtml = `<div class="sbtb-weak-list">${weakList.map(w => `<span class="sbtb-weak-chip">⚠️ ${esc(w.topic || w)} ${w.count ? `(${w.count} wrong)` : ''}</span>`).join('')}</div>`;
    } else if (wrong > 0) {
      weakHtml = `<p class="sbtb-weak-note">Review questions marked wrong today in this track.</p>`;
    } else {
      weakHtml = `<p class="sbtb-weak-none">🎉 No weak topics today! 100% on target.</p>`;
    }

    // Word Bank specifics
    let wordsSpecificHtml = '';
    if (track.type === 'words') {
      const wSeen = track.wordsSeen || 0;
      const wKnown = track.wordsKnown || 0;
      const wLearnt = track.wordsLearnt || 0;
      const wMastered = track.wordsMastered || 0;
      wordsSpecificHtml = `<div class="sbtb-words-grid">
        <div class="sbtb-stat-cell"><span>🆕 Seen</span><b>${fmt(wSeen)}</b></div>
        <div class="sbtb-stat-cell"><span>✓ Know</span><b>${fmt(wKnown)}</b></div>
        <div class="sbtb-stat-cell"><span>⭐ Learnt</span><b>${fmt(wLearnt)}</b></div>
        <div class="sbtb-stat-cell"><span>🏆 Mastered</span><b>${fmt(wMastered)}</b></div>
      </div>`;
    }

    const typeLabels = {
      past: '📄 Past Paper Based',
      class: '🎓 Class Wise Test',
      subject: '📚 Subject Wise Test',
      words: '🔤 Word Bank'
    };
    const typeLabel = typeLabels[track.type] || 'Preparation Track';

    const modal = document.createElement('div');
    modal.id = 'sbtbTrackModal';
    modal.className = 'sbtb-modal-overlay';
    modal.setAttribute('role', 'dialog');
    modal.setAttribute('aria-modal', 'true');
    modal.setAttribute('aria-label', track.title + ' Statistics');

    modal.innerHTML = `<div class="sbtb-modal-box">
      <div class="sbtb-modal-header" style="--track-col:${track.color || '#2563eb'}">
        <div class="sbtb-mh-info">
          <span class="sbtb-type-pill">${typeLabel}</span>
          <h3>${esc(track.title)}</h3>
        </div>
        <button type="button" class="sbtb-modal-close" data-act="close" aria-label="Close">✕</button>
      </div>

      <div class="sbtb-modal-body">
        <div class="sbtb-hero-progress">
          ${makeRingSvg(Math.min(100, Math.round((done * 100) / target)), track.color || '#2563eb', 64)}
          <div class="sbtb-hp-text">
            <b>${done} of ${target} done</b>
            <span>${left > 0 ? `${left} more left for today's target` : '🎉 Today\'s target complete!'}</span>
          </div>
        </div>

        <div class="sbtb-stats-grid">
          <div class="sbtb-stat-cell"><span>✔ / ✖ Score</span><b>${right} right · ${wrong} wrong</b></div>
          <div class="sbtb-stat-cell"><span>🎯 Accuracy</span><b class="${acc >= 75 ? 'good' : acc >= 50 ? 'med' : 'low'}">${acc}%</b></div>
          <div class="sbtb-stat-cell"><span>⏱️ Time Spent</span><b>${timeText}</b></div>
          <div class="sbtb-stat-cell"><span>📈 Overall Plan</span><b>${totalDone}/${totalPlan} (${overallPct}%)</b></div>
        </div>

        ${wordsSpecificHtml}

        <div class="sbtb-weak-box">
          <h4>Areas to Strengthen</h4>
          ${weakHtml}
        </div>
      </div>

      <div class="sbtb-modal-actions">
        <button type="button" class="sbtb-btn sbtb-btn-study" data-act="study" style="background:linear-gradient(180deg, ${track.color || '#2563eb'}, #1e40af)">
          ▶ Study this track now
        </button>
      </div>
    </div>`;

    document.body.appendChild(modal);
    document.body.classList.add('sbtb-lock');

    modal.addEventListener('click', e => {
      const btn = e.target.closest('[data-act]');
      if (!btn) {
        if (e.target === modal) close();
        return;
      }
      const act = btn.getAttribute('data-act');
      if (act === 'close') close();
      else if (act === 'study') {
        close();
        if (options.onStudyNow) options.onStudyNow(track);
      }
    });

    function close() {
      modal.remove();
      document.body.classList.remove('sbtb-lock');
      if (options.onClose) options.onClose();
    }
  }

  // ---------------------------------------------------------------- Celebrations
  function renderTrackCelebrationHtml(track, nextTrack) {
    const right = track.rightToday || 0;
    const done = track.doneToday || 0;
    const acc = done > 0 ? Math.round((right * 100) / done) : 100;
    const secs = track.secToday || 0;
    const timeText = secs < 60 ? `${secs}s` : `${Math.floor(secs / 60)}m ${secs % 60}s`;

    return `<div class="sbtb-celeb sbtb-track-celeb">
      <canvas class="sbtb-confetti-canvas"></canvas>
      <div class="sbtb-celeb-content">
        <div class="sbtb-celeb-badge">
          <svg viewBox="0 0 52 52" width="68" height="68"><circle cx="26" cy="26" r="24" fill="#16a34a"/><path d="M15 27l7 7 15-15" fill="none" stroke="#fff" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
        </div>
        <h2>${esc(track.title)} practice done for today! 🎉</h2>
        <p class="sbtb-celeb-sub">Shabash! You completed today's target for this track.</p>

        <div class="sbtb-celeb-stats">
          <div class="sbtb-cs-item"><span>Done</span><b>${done}/${track.targetToday || done}</b></div>
          <div class="sbtb-cs-item"><span>Accuracy</span><b>${acc}%</b></div>
          <div class="sbtb-cs-item"><span>Time</span><b>${timeText}</b></div>
        </div>

        <div class="sbtb-celeb-actions">
          ${nextTrack ? `<button type="button" class="sbtb-btn sbtb-btn-primary" data-celeb="next" data-next-id="${esc(nextTrack.id)}">Start ${esc(nextTrack.title)} ▶</button>`
            : `<button type="button" class="sbtb-btn sbtb-btn-primary" data-celeb="grand">View Grand Celebration 🌟 ▶</button>`}
          <button type="button" class="sbtb-btn sbtb-btn-sec" data-celeb="review">Review questions</button>
        </div>
      </div>
    </div>`;
  }

  function renderGrandCelebrationHtml(plan, stats) {
    stats = stats || {};
    const totalMcqs = stats.totalMcqs || 0;
    const accuracy = stats.accuracy || 0;
    const wordsCount = stats.wordsLearnt || 0;
    const totalTime = stats.timeText || '15m 00s';
    const streak = stats.streak || 1;
    const coins = stats.coins || 50;

    return `<div class="sbtb-celeb sbtb-grand-celeb">
      <canvas class="sbtb-confetti-canvas"></canvas>
      <div class="sbtb-celeb-content">
        <div class="sbtb-trophy-wrap">
          <span class="sbtb-trophy-glow"></span>
          <div class="sbtb-trophy-icon">🏆</div>
        </div>
        <h1 class="sbtb-grand-ttl">Today's Target Complete! 🌟</h1>
        <p class="sbtb-celeb-sub">Mubarak! You conquered every preparation track scheduled for today.</p>

        <div class="sbtb-all-rings-row">
          ${(plan.tracks || []).map(t => {
            return `<div class="sbtb-full-ring-chip">
              <div class="sbtb-ring-wrap">${makeRingSvg(100, t.color || '#16a34a', 44)}</div>
              <span>${esc(t.code || t.title)}</span>
              <i class="sbtb-check-i">✓</i>
            </div>`;
          }).join('')}
        </div>

        <div class="sbtb-grand-grid">
          <div class="sbtb-gg-cell"><span>📝 MCQs Done</span><b>${fmt(totalMcqs)}</b></div>
          <div class="sbtb-gg-cell"><span>🎯 Accuracy</span><b>${accuracy}%</b></div>
          <div class="sbtb-gg-cell"><span>🔤 Words Checked</span><b>${fmt(wordsCount)}</b></div>
          <div class="sbtb-gg-cell"><span>⏱️ Total Time</span><b>${totalTime}</b></div>
          <div class="sbtb-gg-cell"><span>🔥 Streak</span><b>${streak} day${streak === 1 ? '' : 's'}</b></div>
          <div class="sbtb-gg-cell"><span>🪙 Space Coins</span><b>+${coins}</b></div>
        </div>

        <div class="sbtb-celeb-actions sbtb-grand-acts">
          <button type="button" class="sbtb-btn sbtb-btn-primary" data-grand="tomorrow">See tomorrow's target 📅</button>
          <button type="button" class="sbtb-btn sbtb-btn-sec" data-grand="back">Back to my plan ↩</button>
        </div>
      </div>
    </div>`;
  }

  // ---------------------------------------------------------------- Test Preps Study Runner (SBPrepRun)
  const PR = {
    el: null,
    plan: null,
    testId: null,
    tracks: [],
    activeTrackId: null,
    trackQueues: {},
    trackIndexes: {},
    answers: {},
    secs: 0,
    timer: null,
    tr: 'ur'
  };

  // Build question queue for a track
  async function loadTrackWork(track, testId) {
    const list = [];
    try {
      if (track.type === 'past') {
        const P = window.SBPastPrep;
        const ix = P && P.loadIndex ? await P.loadIndex() : {folders: {}};
        const folders = ix.folders || {};
        let folderName = 'PST';
        Object.keys(folders).forEach(k => {
          if (k.toLowerCase().indexOf(testId.toLowerCase()) >= 0) folderName = k;
        });
        const papers = folders[folderName] || folders['PST'] || [];
        if (papers.length) {
          const paper = papers[0];
          const data = P && P.loadPaper ? await P.loadPaper(paper) : {qs: []};
          const target = track.targetToday || 15;
          const startIdx = (track.totalDone || track.lastPos || 0) % (data.qs.length || 1);   // yesterday's questions are not asked again
          for (let i = 0; i < target; i++) {
            const q = data.qs[(startIdx + i) % data.qs.length];
            if (q && q.a >= 0) {
              list.push({
                type: 'mcq',
                trackId: track.id,
                qId: 'p:' + paper.id + ':' + q.n,
                n: i + 1,
                total: target,
                q: q.q,
                o: q.o,
                a: q.a,
                e: q.ex || q.e || '',
                t: q.t || '',
                ur: q.ur || '',
                source: paper.title || 'Past Paper',
                meta: `${track.code} · Past Paper · Question ${i + 1}/${target}`
              });
            }
          }
        }
      } else if (track.type === 'class') {
        const P = window.SBPastPrep;
        const cls = track.cls || 9;
        let testData = null, classData = null;
        try {
          if (P && P.cwTest) testData = await P.cwTest(testId);
          if (P && P.cwClassFile) classData = await P.cwClassFile(cls);
        } catch (e) { /* fallback */ }
        const target = track.targetToday || 15;
        if (testData && classData && testData.classes && testData.classes[String(cls)]) {
          const c = testData.classes[String(cls)];
          const bList = c.b || [];
          const slList = c.sl || [];
          const off = (track.totalDone || 0) % (slList.length || 1);
          for (let i = 0; i < target && i < slList.length; i++) {
            const refs = String(slList[(off + i) % slList.length]).split('|');
            const ref = refs[0];
            const sep = ref.indexOf(':');
            const bookKey = bList[+ref.slice(0, sep)];
            const itemId = ref.slice(sep + 1);
            const bk = classData.books && classData.books[bookKey];
            const it = bk && bk.items && bk.items[itemId];
            if (it) {
              list.push({
                type: 'mcq',
                trackId: track.id,
                qId: 'w:' + cls + ':' + (i + 1) + ':' + it.i,
                n: i + 1,
                total: target,
                q: it.q,
                o: it.o,
                a: it.a,
                e: it.e || '',
                t: it.t || '',
                ur: it.ur || '',
                s: bookKey, u: it.u,
                source: `Class ${cls} ${bk.name || ''}`,
                meta: `${track.code} · Class ${cls} · Question ${i + 1}/${target}`
              });
            }
          }
        }
        if (!list.length) {
          // Fallback questions from classtests/cls9.json
          const res = await fetch(`content/classtests/cls${cls}.json`).then(r => r.json()).catch(() => ({}));
          const bks = res.books || {};
          const firstBk = Object.values(bks)[0] || {items: {}};
          const items = Object.values(firstBk.items || {}).slice(0, target);
          items.forEach((it, i) => {
            list.push({
              type: 'mcq',
              trackId: track.id,
              qId: 'c:' + cls + ':' + i,
              n: i + 1,
              total: target,
              q: it.q,
              o: it.o,
              a: it.a,
              e: it.e || '',
              t: it.t || '',
              ur: it.ur || '',
              source: `Class ${cls}`,
              meta: `${track.code} · Class ${cls} · Question ${i + 1}/${target}`
            });
          });
        }
      } else if (track.type === 'subject') {
        const cls = track.cls || 9;
        const res = await fetch(`content/classtests/cls${cls}.json`).then(r => r.json()).catch(() => ({}));
        const target = track.targetToday || 15;
        const bks = res.books || {};
        const bk = bks[track.bookKey] || Object.values(bks)[0] || {items: {}};
        const all = Object.values(bk.items || {});
        const off = (track.totalDone || 0) % (all.length || 1);
        const items = all.length ? Array.from({length: Math.min(target, all.length)}, (_, k) => all[(off + k) % all.length]) : [];
        items.forEach((it, i) => {
          list.push({
            type: 'mcq',
            trackId: track.id,
            qId: 's:' + cls + ':' + ((off + i) % (all.length || 1)),
            n: i + 1,
            total: target,
            q: it.q,
            o: it.o,
            a: it.a,
            e: it.e || '',
            t: it.t || '',
            ur: it.ur || '',
            s: track.bookKey, u: it.u,
            source: bk.name || track.title,
            meta: `${track.code} · ${bk.name || 'Subject'} · Question ${i + 1}/${target}`
          });
        });
      } else if (track.type === 'words') {
        const WB = window.SBWordBank;
        const target = track.targetToday || 10;
        if (WB && WB.list) {
          const lst = await WB.list('en');
          const max = Math.min(target, 40);
          const woff = (track.totalDone || 0) % Math.max(1, (lst.w || []).length);
          for (let i = 0; i < max; i++) {
            const wIdx = (woff + i) % Math.max(1, (lst.w || []).length);
            let d = {};
            try {
              const chunkArr = await fetch(`content/words/en/0.json`).then(r => r.json()).catch(() => []);
              d = chunkArr[wIdx] || {};
            } catch (e) { d = {}; }
            const w = lst.w[wIdx];
            const meaning = (d.m && (d.m.ur || d.m.en)) || 'definition';
            list.push({
              type: 'word',
              trackId: track.id,
              word: w,
              pos: d.p || 'noun',
              def: meaning,
              ex: (d.u && d.u.en) || '',
              ur: (d.m && d.m.ur) || '',
              ps: (d.m && d.m.ps) || '',
              ar: (d.m && d.m.ar) || '',
              n: i + 1,
              total: target,
              meta: `Word Bank · Word ${i + 1}/${target}`
            });
          }
        }
      }
    } catch (err) {
      console.warn('loadTrackWork error', track.type, err);
    }
    return list;
  }

  // Paint the active study screen
  function paintStudyRun() {
    if (!PR.el) return;
    const barWrap = PR.el.querySelector('.sbtb-bar-host');
    if (barWrap) {
      barWrap.innerHTML = renderBarHtml(PR.tracks, PR.activeTrackId);
    }

    const stage = PR.el.querySelector('.sbtb-stage');
    const foot = PR.el.querySelector('.sbtb-foot');
    if (!stage || !foot) return;

    // Check if all tracks are complete
    const allDone = PR.tracks.every(t => (t.doneToday || 0) >= (t.targetToday || 1));
    if (allDone) {
      let totMcq = 0, totRight = 0, wordsCount = 0;
      PR.tracks.forEach(t => {
        if (t.type === 'words') wordsCount += (t.doneToday || 0);
        else { totMcq += (t.doneToday || 0); totRight += (t.rightToday || 0); }
      });
      const grandAcc = totMcq > 0 ? Math.round((totRight * 100) / totMcq) : 100;
      const tSec = PR.secs;
      const tText = tSec < 60 ? `${tSec}s` : `${Math.floor(tSec / 60)}m ${pad(tSec % 60)}s`;

      stage.innerHTML = renderGrandCelebrationHtml(PR.plan, {
        totalMcqs: totMcq,
        accuracy: grandAcc,
        wordsLearnt: wordsCount,
        timeText: tText,
        streak: PR.plan.streak || 1,
        coins: 50
      });
      foot.innerHTML = '';
      const cCanvas = stage.querySelector('.sbtb-confetti-canvas');
      if (cCanvas) triggerConfetti(cCanvas);
      return;
    }

    // Active track
    const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId) || PR.tracks[0];
    const isTrackDone = (curTrack.doneToday || 0) >= (curTrack.targetToday || 1);

    if (isTrackDone) {
      const nextTrack = PR.tracks.find(t => (t.doneToday || 0) < (t.targetToday || 1));
      stage.innerHTML = renderTrackCelebrationHtml(curTrack, nextTrack);
      foot.innerHTML = '';
      const cCanvas = stage.querySelector('.sbtb-confetti-canvas');
      if (cCanvas) triggerConfetti(cCanvas);
      return;
    }

    const qList = PR.trackQueues[curTrack.id] || [];
    const idx = PR.trackIndexes[curTrack.id] || 0;
    const it = qList[idx];

    if (!it) {
      stage.innerHTML = `<div class="sbtb-empty"><div>📚</div><b>Preparing questions for ${esc(curTrack.title)}…</b></div>`;
      foot.innerHTML = '';
      return;
    }

    // Render Question or Word
    if (it.type === 'word') {
      const st = (PR.answers[it.word] || {}).mark || '';
      stage.innerHTML = `<section class="sbtb-card sbtb-word-card">
        <div class="sbtb-meta-band">
          <span class="sbtb-chip sbtb-chip-word">🔤 ${esc(it.meta)}</span>
          <span class="sbtb-pos">${idx + 1} / ${it.total}</span>
        </div>
        <div class="sbtb-word-hero">
          <span class="sbtb-word-tag">Word of the Day</span>
          <h2 class="sbtb-word-text">${esc(it.word)}</h2>
          <div class="sbtb-word-pos">${esc(it.pos)}</div>
          ${it.ex ? `<div class="sbtb-word-ex">“${esc(it.ex)}”</div>` : ''}
        </div>
        <div class="sbtb-word-boxes">
          ${it.ur ? `<div class="sbtb-wb"><span class="sbtb-wb-h">اردو</span><span class="sbtb-wb-m" dir="rtl" lang="ur">${esc(it.ur)}</span></div>` : ''}
          ${it.ps ? `<div class="sbtb-wb"><span class="sbtb-wb-h">پښتو</span><span class="sbtb-wb-m" dir="rtl" lang="ps">${esc(it.ps)}</span></div>` : ''}
          ${it.ar ? `<div class="sbtb-wb"><span class="sbtb-wb-h">العربية</span><span class="sbtb-wb-m" dir="rtl" lang="ar">${esc(it.ar)}</span></div>` : ''}
        </div>
        <div class="sbtb-word-acts">
          <button type="button" class="sbtb-wb-btn ${st === 'k' ? 'on' : ''}" data-word-act="know">✓ Already know</button>
          <button type="button" class="sbtb-wb-btn ${st === 'l' ? 'on' : ''}" data-word-act="learn">⭐ Learnt now</button>
        </div>
      </section>`;
    } else {
      // Standard MCQ Question Card
      const qAns = PR.answers[it.qId];
      const hasAnswered = qAns != null;
      const opts = it.o || [];
      const LETTERS = ['A', 'B', 'C', 'D'];

      let fbHtml = '';
      if (hasAnswered) {
        const isRight = qAns.chosen === it.a;
        fbHtml = `<div class="sbtb-fb ${isRight ? 'ok' : 'no'}">
          <b>${isRight ? '✅ Right!' : '✖ Not quite.'}</b>
          ${!isRight ? ` The correct answer is <b>${LETTERS[it.a]}. ${richText(opts[it.a])}</b>.` : ''}
          ${it.e ? `<div class="sbtb-fb-exp">${richText(it.e)}</div>` : ''}
        </div>`;
      }

      stage.innerHTML = `<section class="sbtb-card">
        <div class="sbtb-meta-band">
          <span class="sbtb-chip">📘 ${esc(it.meta)}</span>
          ${it.t ? `<span class="sbtb-chip sbtb-chip-topic">📑 ${esc(it.t)}</span>` : ''}
          <span class="sbtb-pos">${idx + 1} / ${it.total}</span>
        </div>
        <div class="sbtb-q-content">
          <div class="sbtb-q-stem" dir="${dirOf(it.q)}">${richText(stem(it.q))}</div>
          ${it.ur ? `<div class="sbtb-q-ur" dir="rtl" lang="ur" style="${PR.tr === 'ur' ? '' : 'display:none;'}">${richText(it.ur)}</div>` : ''}
          <div class="sbtb-q-actions">
            ${it.ur ? `<button type="button" class="sbtb-act-pill${PR.tr === 'ur' ? ' on' : ''}" data-act="toggle-ur">اردو</button>` : ''}
            ${it.e ? `<button type="button" class="sbtb-act-pill" data-act="how-to-solve">💡 How to solve</button>` : ''}
            <button type="button" class="sbtb-act-pill" data-act="view-book">📖 View in book</button>
          </div>
          <div class="sbtb-opts">
            ${opts.map((optText, k) => {
              let optCls = '';
              if (hasAnswered) {
                if (k === it.a) optCls = ' right';
                else if (k === qAns.chosen) optCls = ' wrong';
              }
              return `<button type="button" class="sbtb-opt${optCls}" data-pick="${k}" ${hasAnswered ? 'disabled' : ''} dir="${dirOf(optText)}">
                <b class="sbtb-opt-l">${LETTERS[k]}</b>
                <span class="sbtb-opt-t">${richText(optText)}</span>
              </button>`;
            }).join('')}
          </div>
          ${fbHtml}
        </div>
      </section>`;
    }

    // Foot navigation
    const canPrev = idx > 0;
    const isAnswered = (it.type === 'word' ? (PR.answers[it.word] != null) : (PR.answers[it.qId] != null));
    foot.innerHTML = `<button type="button" class="sbtb-btn-back" data-nav="prev" ${canPrev ? '' : 'disabled'}>◀ Back</button>
      <button type="button" class="sbtb-btn-next" data-nav="next">${idx === qList.length - 1 ? 'Finish Track ✓' : isAnswered ? 'Next ▶' : 'Skip ▶'}</button>`;
  }

  const localDay = () => { const d = new Date(); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); };

  // Record an answer into the plan and localStorage
  function recordProgress(track, it, isRight, chosenVal) {
    track.doneToday = (track.doneToday || 0) + 1;
    if (isRight) track.rightToday = (track.rightToday || 0) + 1;
    else {
      track.wrongToday = (track.wrongToday || 0) + 1;
      if (it.t) {
        track.weakTopics = track.weakTopics || [];
        const existing = track.weakTopics.find(x => x.topic === it.t);
        if (existing) existing.count++;
        else track.weakTopics.push({topic: it.t, count: 1});
      }
    }
    track.totalDone = (track.totalDone || 0) + 1;

    // Update global pastprep record
    try {
      const REC = 'sbPastPrep:v1';
      const r = JSON.parse(localStorage.getItem(REC) || '{"tests":{},"restudy":[]}');
      r.tests = r.tests || {};
      const tRecord = r.tests[PR.testId] || (r.tests[PR.testId] = {right: 0, wrong: 0});
      if (isRight) tRecord.right++;
      else {
        tRecord.wrong++;
        r.restudy = r.restudy || [];
        r.restudy.unshift({test: PR.testId, key: it.qId, q: it.q, a: it.a, o: it.o, e: it.e, t: it.t, at: Date.now()});
        if (r.restudy.length > 500) r.restudy = r.restudy.slice(0, 500);
      }
      localStorage.setItem(REC, JSON.stringify(r));
    } catch (e) { /* ignore */ }

    // Update study plan in localStorage
    try {
      if (window.SBStudyPlan && window.SBStudyPlan.plan) {
        const p = window.SBStudyPlan.plan(PR.testId);
        if (p) {
          // the answer itself is counted into the plan's day log by SBStudyPlan.sync() from the record written above (counting it here too would double it)
          p.tracks = PR.tracks;
          p.last = {tab: track.type, n: it.n || 1, trackId: track.id, date: localDay()};
          if (window.SBStudyPlan.save) window.SBStudyPlan.save(p);
          if (window.SBStudyPlan.sync) window.SBStudyPlan.sync();
        }
      }
    } catch (e) { /* ignore */ }
  }

  // ---------------------------------------------------------------- Open Study Run
  async function openPrepRun(testId, options) {
    if (PR.el || PR.opening) return;   // a second tap on Start Study while the first is still loading
    PR.opening = true;
    try { await openPrepRunInner(testId, options); } finally { PR.opening = false; }
  }
  async function openPrepRunInner(testId, options) {
    addCss();
    options = options || {};
    const P = window.SBStudyPlan;
    const plan = (P && P.plan ? P.plan(testId) : null) || {test: testId, tracks: []};

    // Ensure tracks exist
    if (!plan.tracks || !plan.tracks.length) {
      plan.tracks = [
        {id: 'past:paper1', type: 'past', code: String(testId).toUpperCase(), title: `${String(testId).toUpperCase()} Past Paper`, color: '#2563eb', targetToday: 15, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: 100, totalDone: 0},
        {id: 'class:cls9', type: 'class', code: 'C9-Bio', title: 'Class 9 Biology', cls: 9, color: '#059669', targetToday: 15, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: 100, totalDone: 0},
        {id: 'subj:phy', type: 'subject', code: 'Ph', title: 'Physics MCQs', cls: 9, bookKey: 'cls9-phy', color: '#d97706', targetToday: 15, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: 100, totalDone: 0},
        {id: 'words:wb', type: 'words', code: 'Words', title: 'Word Bank Vocabulary', color: '#7c3aed', targetToday: 10, doneToday: 0, rightToday: 0, wrongToday: 0, totalPlan: 50, totalDone: 0}
      ];
    }

    PR.plan = plan;
    PR.testId = testId;
    PR.tracks = plan.tracks;
    PR.activeTrackId = PR.tracks[0].id;
    PR.trackQueues = {};
    PR.trackIndexes = {};
    PR.answers = {};
    PR.secs = 0;

    // Create Runner Overlay
    const el = document.createElement('div');
    el.id = 'sbtbPrepRun';
    el.className = 'sbtb-run-overlay';
    el.setAttribute('role', 'dialog');
    el.setAttribute('aria-modal', 'true');
    el.setAttribute('aria-label', (plan.title || testId) + " Today's Study");

    el.innerHTML = `<div class="sbtb-sheet">
      <div class="sbtb-top">
        <button type="button" class="sbtb-x" data-act="close" aria-label="Close">✕</button>
        <div class="sbtb-bar-host"></div>
        <span class="sbtb-time" title="Time studied"><b>00:00:00</b></span>
      </div>

      <div class="sbtb-stage">
        <div class="sbtb-empty"><div>📚</div><b>Loading your questions for today…</b></div>
      </div>

      <div class="sbtb-foot"></div>
    </div>`;

    document.body.appendChild(el);
    document.body.classList.add('sbtb-lock');
    PR.el = el;
    hideOnScroll(el.querySelector('.sbtb-stage'), el.querySelector('.sbtb-top'));

    // Start timer
    clearInterval(PR.timer);
    PR.timer = setInterval(() => {
      if (!PR.el || document.hidden) return;
      PR.secs++;
      const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
      if (curTrack) curTrack.secToday = (curTrack.secToday || 0) + 1;
      const tEl = PR.el.querySelector('.sbtb-time b');
      if (tEl) tEl.textContent = pad(Math.floor(PR.secs / 3600)) + ':' + pad(Math.floor(PR.secs / 60) % 60) + ':' + pad(PR.secs % 60);
    }, 1000);

    // Load active track work
    for (const trk of PR.tracks) {
      PR.trackQueues[trk.id] = await loadTrackWork(trk, testId);
      PR.trackIndexes[trk.id] = 0;
    }

    paintStudyRun();

    // Event listeners
    el.addEventListener('click', async e => {
      // Track button in Today Bar
      const trkBtn = e.target.closest('.sbtb-track-btn');
      if (trkBtn) {
        const tid = trkBtn.getAttribute('data-track-id');
        const trk = PR.tracks.find(t => t.id === tid);
        if (trk) {
          openTrackModal(trk, PR.plan, {
            onStudyNow: t => {
              PR.activeTrackId = t.id;
              paintStudyRun();
            }
          });
        }
        return;
      }

      // Close
      const closeBtn = e.target.closest('[data-act="close"]');
      if (closeBtn) {
        closePrepRun();
        return;
      }

      // Toggle Urdu
      const urBtn = e.target.closest('[data-act="toggle-ur"]');
      if (urBtn) {
        PR.tr = PR.tr === 'ur' ? '' : 'ur';
        const urDiv = el.querySelector('.sbtb-q-ur');
        if (urDiv) urDiv.style.display = PR.tr === 'ur' ? '' : 'none';
        urBtn.classList.toggle('on', PR.tr === 'ur');
        return;
      }

      // How to solve
      const htsBtn = e.target.closest('[data-act="how-to-solve"]');
      if (htsBtn) {
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        const idx = PR.trackIndexes[curTrack.id] || 0;
        const it = (PR.trackQueues[curTrack.id] || [])[idx];
        if (it && window.SBPastPrep && window.SBPastPrep.openHowToSolve) {
          window.SBPastPrep.openHowToSolve(it);
        } else if (it && it.e) {
          alert('Solution:\n' + it.e);
        }
        return;
      }

      // View in book
      const vbBtn = e.target.closest('[data-act="view-book"]');
      if (vbBtn) {
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        const idx = PR.trackIndexes[curTrack.id] || 0;
        const it = (PR.trackQueues[curTrack.id] || [])[idx];
        if (it && window.openBookChapter) {
          window.openBookChapter(it.s || 'cls9-bio', Math.max(0, it.u | 0));
        } else {
          alert(`Reference: ${it.source || 'Curriculum Textbook'}`);
        }
        return;
      }

      // Pick MCQ option
      const optBtn = e.target.closest('.sbtb-opt[data-pick]');
      if (optBtn && !optBtn.disabled) {
        const chosen = parseInt(optBtn.getAttribute('data-pick'), 10);
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        const idx = PR.trackIndexes[curTrack.id] || 0;
        const it = (PR.trackQueues[curTrack.id] || [])[idx];
        if (it) {
          // the free questions: a person without the Test Module spends one per new question here as in the tests (js/sb_access.js)
          const A = window.SBAccess;
          if (A && A.useQuestion && A.free && !(A.unlimited && A.unlimited('prep_q', {})) && !PR.answers[it.qId]) {
            let f = null; try { f = A.free('prep_q'); } catch (err) { f = null; }
            if (f && f.used >= f.limit) { if (window.SBMcqLimit && window.SBMcqLimit.blocked) window.SBMcqLimit.blocked(); else if (A.paywall) A.paywall('prep_q', {}); return; }
            try { A.useQuestion('prep_q', 'sr:' + it.qId, {}).catch(() => {}); } catch (err) { /* counted later */ }
          }
          const isRight = chosen === it.a;
          PR.answers[it.qId] = {chosen, isRight};
          recordProgress(curTrack, it, isRight, chosen);
          paintStudyRun();
        }
        return;
      }

      // Word Bank actions
      const wbAct = e.target.closest('[data-word-act]');
      if (wbAct) {
        const act = wbAct.getAttribute('data-word-act');
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        const idx = PR.trackIndexes[curTrack.id] || 0;
        const it = (PR.trackQueues[curTrack.id] || [])[idx];
        if (it) {
          const mark = act === 'know' ? 'k' : 'l';
          PR.answers[it.word] = {mark};
          if (window.SBWordBank && window.SBWordBank.setMark) {
            window.SBWordBank.setMark('en', it.word, mark);
          }
          recordProgress(curTrack, it, true, mark);
          paintStudyRun();
        }
        return;
      }

      // Nav Back / Next
      const navBtn = e.target.closest('[data-nav]');
      if (navBtn) {
        const dir = navBtn.getAttribute('data-nav');
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        const curIdx = PR.trackIndexes[curTrack.id] || 0;
        const qList = PR.trackQueues[curTrack.id] || [];
        if (dir === 'prev' && curIdx > 0) {
          PR.trackIndexes[curTrack.id] = curIdx - 1;
          paintStudyRun();
        } else if (dir === 'next') {
          if (curIdx < qList.length - 1) {
            PR.trackIndexes[curTrack.id] = curIdx + 1;
            paintStudyRun();
          } else {
            // Completed track
            curTrack.doneToday = Math.max(curTrack.doneToday || 0, curTrack.targetToday || 1);
            paintStudyRun();
          }
        }
        return;
      }

      // Celebration buttons
      const celebNext = e.target.closest('[data-celeb="next"]');
      if (celebNext) {
        const nextId = celebNext.getAttribute('data-next-id');
        if (nextId) PR.activeTrackId = nextId;
        paintStudyRun();
        return;
      }
      const celebGrand = e.target.closest('[data-celeb="grand"]');
      if (celebGrand) {
        paintStudyRun();
        return;
      }
      const celebReview = e.target.closest('[data-celeb="review"]');
      if (celebReview) {
        const curTrack = PR.tracks.find(t => t.id === PR.activeTrackId);
        PR.trackIndexes[curTrack.id] = 0;
        paintStudyRun();
        return;
      }

      // Grand celebration buttons
      const grandTomorrow = e.target.closest('[data-grand="tomorrow"]');
      if (grandTomorrow) {
        alert("Tomorrow's Target:\n" + PR.tracks.map(t => `• ${t.title}: ${t.targetToday || 15} MCQs`).join('\n'));
        return;
      }
      const grandBack = e.target.closest('[data-grand="back"]');
      if (grandBack) {
        closePrepRun();
        return;
      }
    });
  }

  // 2026-11-22: the head (close, circles, time) floats over the top of the page and slides away after ~10px of scrolling down;
  // ~10px back up brings it again. The page's top padding is the head's height, so nothing is under it at the top.
  function hideOnScroll(main, hdr) {
    if (!main || !hdr) return;
    const fit = () => { if (hdr.isConnected) main.style.paddingTop = (hdr.offsetHeight + 12) + 'px'; };
    fit();
    if (window.ResizeObserver) new ResizeObserver(fit).observe(hdr);
    let last = main.scrollTop, acc = 0, hidden = false;
    const set = h => { hidden = h; hdr.classList.toggle('sbtb-hid', h); try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', h ? 'hide' : 'show'); } catch (e) { /* not in the app */ } };
    main.addEventListener('scroll', () => {
      const y = main.scrollTop, d = y - last;
      last = y;
      if (y < 12) { acc = 0; if (hidden) set(false); return; }
      if ((d > 0) !== (acc > 0)) acc = 0;
      acc += d;
      if (acc > 10 && !hidden) set(true);
      else if (acc < -10 && hidden) set(false);
    }, {passive: true});
  }

  function closePrepRun() {
    if (!PR.el) return;
    clearInterval(PR.timer);
    PR.el.remove();
    PR.el = null;
    try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', 'show'); } catch (e) { /* not in the app */ }
    document.body.classList.remove('sbtb-lock');
    // Refresh parent stats counters if on page
    if (window.SBPastPrep && window.SBPastPrep.refresh) { try { window.SBPastPrep.refresh(); } catch (e) { /* the page stays as it is */ } }
    else if (window.SBPastPrep && window.SBPastPrep.record) { try { window.location.reload(); } catch (e) { /* ignore */ } }
  }

  // ---------------------------------------------------------------- Styles
  const CSS = `
.sbtb-lock { overflow: hidden !important; }
.sbtb-bar { background: #fff; border-bottom: 2px solid #e2e8f0; padding: 6px 10px; position: sticky; top: 0; z-index: 100; box-shadow: 0 4px 12px rgba(15,23,42,.04); }
.sbtb-track-list { display: flex; gap: 8px; overflow-x: auto; scrollbar-width: none; -webkit-overflow-scrolling: touch; padding: 2px; }
.sbtb-track-list::-webkit-scrollbar { display: none; }
.sbtb-track-list > :first-child { margin-left: auto; } .sbtb-track-list > :last-child { margin-right: auto; }
.sbtb-track-btn { position: relative; flex: none; background: none; border: 0; padding: 0 0 6px; margin: 0; cursor: pointer; font: inherit; -webkit-tap-highlight-color: transparent; }
.sbtb-c { position: relative; display: block; width: 46px; height: 46px; border-radius: 50%; background: #fff; transition: transform .15s; }
.sbtb-track-btn:hover .sbtb-c { transform: scale(1.05); }
.sbtb-track-btn.on .sbtb-c { background: #eff6ff; box-shadow: 0 2px 8px rgba(37,99,235,.25); }
.sbtb-csvg { position: absolute; inset: 0; width: 46px; height: 46px; display: block; }
.sbtb-cl { position: absolute; inset: 4px; display: flex; flex-direction: column; align-items: center; justify-content: center; line-height: 1.05; pointer-events: none; }
.sbtb-cl b { font-size: 9.5px; font-weight: 900; color: #1e293b; max-width: 36px; overflow: hidden; text-overflow: clip; white-space: nowrap; letter-spacing: -.2px; }
.sbtb-cl i { font-style: normal; font-size: 9px; font-weight: 800; color: #64748b; }
.sbtb-track-btn.on .sbtb-cl b { color: #1d4ed8; }
.sbtb-ring { display: block; }
.sbtb-ring-txt { font-size: 11px; font-weight: 800; fill: #0f172a; font-family: system-ui, -apple-system, sans-serif; }
.sbtb-dot { position: absolute; left: 50%; bottom: 0; width: 5px; height: 5px; margin-left: -2.5px; border-radius: 50%; background: transparent; }
.sbtb-dot.active { background: #16a34a; box-shadow: 0 0 5px rgba(22,163,74,.8); }

/* Track Modal */
.sbtb-modal-overlay { position: fixed; inset: 0; z-index: 100060; background: rgba(15,23,42,.65); backdrop-filter: blur(4px); display: flex; align-items: center; justify-content: center; padding: 14px; }
.sbtb-modal-box { background: #fff; border-radius: 20px; width: min(480px, 100%); max-height: 90vh; overflow-y: auto; box-shadow: 0 25px 60px rgba(0,0,0,.35); display: flex; flex-direction: column; animation: sbtbPop .2s ease-out; }
@keyframes sbtbPop { from { transform: scale(.95); opacity: 0; } to { transform: scale(1); opacity: 1; } }
.sbtb-modal-header { padding: 14px 16px; border-bottom: 1px solid #e2e8f0; display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; background: linear-gradient(180deg, #f8fafc, #fff); border-top: 4px solid var(--track-col, #2563eb); border-radius: 20px 20px 0 0; }
.sbtb-mh-info h3 { margin: 4px 0 0; font-size: 1.15rem; color: #0f172a; line-height: 1.3; }
.sbtb-type-pill { font-size: .75rem; font-weight: 800; color: #475569; background: #e2e8f0; padding: 2px 8px; border-radius: 99px; display: inline-block; }
.sbtb-modal-close { border: 0; background: #f1f5f9; border-radius: 50%; width: 34px; height: 34px; font-size: 1rem; cursor: pointer; color: #475569; }
.sbtb-modal-body { padding: 14px 16px; display: flex; flex-direction: column; gap: 14px; }
.sbtb-hero-progress { display: flex; align-items: center; gap: 14px; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 16px; padding: 12px 14px; }
.sbtb-hp-text b { display: block; font-size: 1.05rem; color: #0f172a; }
.sbtb-hp-text span { font-size: .84rem; color: #64748b; font-weight: 600; }
.sbtb-stats-grid, .sbtb-words-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.sbtb-stat-cell { background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 9px 12px; }
.sbtb-stat-cell span { display: block; font-size: .75rem; color: #64748b; font-weight: 700; margin-bottom: 2px; }
.sbtb-stat-cell b { font-size: 1rem; color: #0f172a; }
.sbtb-stat-cell b.good { color: #16a34a; }
.sbtb-stat-cell b.med { color: #d97706; }
.sbtb-stat-cell b.low { color: #dc2626; }
.sbtb-weak-box { background: #fef2f2; border: 1px solid #fecaca; border-radius: 14px; padding: 10px 12px; }
.sbtb-weak-box h4 { margin: 0 0 6px; font-size: .88rem; color: #991b1b; }
.sbtb-weak-list { display: flex; flex-wrap: wrap; gap: 6px; }
.sbtb-weak-chip { background: #fff; border: 1px solid #fca5a5; color: #991b1b; padding: 3px 8px; border-radius: 8px; font-size: .78rem; font-weight: 700; }
.sbtb-weak-none { margin: 0; color: #166534; font-weight: 700; font-size: .86rem; }
.sbtb-weak-note { margin: 0; color: #991b1b; font-size: .84rem; }
.sbtb-modal-actions { padding: 12px 16px 16px; border-top: 1px solid #e2e8f0; }
.sbtb-btn-study { width: 100%; border: 0; border-radius: 14px; min-height: 48px; font-weight: 800; font-size: 1.05rem; color: #fff; cursor: pointer; box-shadow: 0 4px 14px rgba(37,99,235,.25); }

/* Study Runner Overlay */
.sbtb-run-overlay { position: fixed; inset: 0; z-index: 10055; background: rgba(15,23,42,.65); backdrop-filter: blur(4px); display: flex; justify-content: center; align-items: stretch; color: #0f172a; }
.sbtb-sheet { position: relative; width: min(840px, 100%); background: linear-gradient(180deg, #f0f6ff, #f8faff); display: flex; flex-direction: column; min-height: 0; }
@media (min-width: 860px) { .sbtb-sheet { height: 96%; border-radius: 22px; margin: auto; overflow: hidden; box-shadow: 0 25px 60px rgba(0,0,0,.35); } }
.sbtb-top { position: absolute; top: 0; left: 0; right: 0; z-index: 12; display: flex; align-items: center; gap: 6px; padding: 4px 8px; background: #fff; border-bottom: 1px solid #e2e8f0; transition: transform .25s ease; }
.sbtb-top.sbtb-hid { transform: translateY(calc(-100% - 4px)); }
.sbtb-top .sbtb-bar-host { flex: 1; min-width: 0; }
.sbtb-top .sbtb-bar { background: none; border: 0; box-shadow: none; padding: 0; position: static; }
.sbtb-time { flex: none; display: inline-flex; align-items: center; background: #fff; border: 1.5px solid #fecaca; border-radius: 99px; padding: 2px 7px; font-weight: 800; font-variant-numeric: tabular-nums; font-size: .74rem; color: #334155; }
.sbtb-ttl { flex: 1; min-width: 0; padding: 2px 8px; }
.sbtb-ttl b { display: block; font-size: .95rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: #0f172a; }
.sbtb-ttl span { display: block; font-size: .74rem; color: #64748b; font-weight: 600; }
.sbtb-x { flex: none; border: 0; background: #2563eb; color: #fff; border-radius: 50%; width: 34px; height: 34px; font-size: 1rem; cursor: pointer; }
.sbtb-stage { flex: 1; min-height: 0; overflow-y: auto; overflow-x: hidden; -webkit-overflow-scrolling: touch; padding: 12px 14px; }
.sbtb-foot { display: flex; gap: 10px; padding: 10px 14px calc(10px + env(safe-area-inset-bottom, 0px)); background: #fff; border-top: 1px solid #e2e8f0; }
.sbtb-btn-back { border: 2px solid #cbd5e1; background: #fff; border-radius: 14px; padding: 0 16px; font-weight: 800; font-size: .95rem; color: #334155; cursor: pointer; min-height: 50px; }
.sbtb-btn-back:disabled { opacity: .4; }
.sbtb-btn-next { flex: 1; border: 0; border-radius: 14px; min-height: 50px; font-weight: 800; font-size: 1.05rem; color: #fff; background: linear-gradient(180deg, #2563eb, #1d4ed8); cursor: pointer; box-shadow: inset 0 -3px 0 rgba(0,0,0,.2); }

/* Question Card */
.sbtb-card { background: #fff; border: 2px solid #e2e8f0; border-radius: 18px; padding: 14px 16px; box-shadow: 0 8px 24px -10px rgba(15,23,42,.15); animation: sbtbFadeIn .2s ease-out; }
@keyframes sbtbFadeIn { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: translateY(0); } }
.sbtb-meta-band { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin-bottom: 10px; }
.sbtb-chip { background: #eff6ff; border: 1px solid #bfdbfe; color: #1e40af; font-size: .78rem; font-weight: 800; padding: 2px 8px; border-radius: 99px; }
.sbtb-chip-topic { background: #fef3c7; border-color: #fde68a; color: #92400e; }
.sbtb-chip-word { background: #faf5ff; border-color: #e9d5ff; color: #7e22ce; }
.sbtb-pos { margin-left: auto; font-size: .88rem; font-weight: 800; color: #475569; }
.sbtb-q-stem { font-size: 1.15rem; font-weight: 700; line-height: 1.6; color: #0f172a; margin-bottom: 8px; }
.sbtb-q-ur { background: #fff7ed; border: 1px dashed #fdba74; border-radius: 10px; padding: 6px 10px; font-size: 1.05rem; line-height: 1.8; margin-bottom: 10px; color: #9a3412; }
.sbtb-q-actions { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 12px; }
.sbtb-act-pill { border: 1.5px solid #cbd5e1; background: #fff; color: #334155; border-radius: 99px; padding: 4px 10px; font-size: .82rem; font-weight: 700; cursor: pointer; }
.sbtb-act-pill.on { background: #ea580c; border-color: #ea580c; color: #fff; }
.sbtb-opts { display: grid; gap: 8px; }
.sbtb-opt { display: flex; align-items: center; gap: 10px; padding: 10px 14px; border: 2px solid #e2e8f0; border-radius: 14px; background: #fff; color: #0f172a; font: inherit; font-size: 1.02rem; text-align: start; cursor: pointer; transition: border-color .15s, background .15s; min-height: 50px; }
.sbtb-opt:hover:not([disabled]) { border-color: #93c5fd; background: #f8fafc; }
.sbtb-opt-l { flex: none; width: 28px; height: 28px; border-radius: 50%; background: #fee2e2; color: #b91c1c; display: inline-flex; align-items: center; justify-content: center; font-size: .9rem; font-weight: 800; }
.sbtb-opt.right { border-color: #16a34a !important; background: #dcfce7 !important; }
.sbtb-opt.right .sbtb-opt-l { background: #16a34a; color: #fff; }
.sbtb-opt.wrong { border-color: #dc2626 !important; background: #fee2e2 !important; }
.sbtb-opt.wrong .sbtb-opt-l { background: #dc2626; color: #fff; }
.sbtb-fb { margin-top: 12px; padding: 10px 14px; border-radius: 12px; font-size: .95rem; line-height: 1.55; }
.sbtb-fb.ok { background: #dcfce7; color: #14532d; border: 1px solid #86efac; }
.sbtb-fb.no { background: #fee2e2; color: #7f1d1d; border: 1px solid #fca5a5; }
.sbtb-fb-exp { margin-top: 6px; font-size: .88rem; color: #334155; background: #fff; padding: 8px 10px; border-radius: 8px; border: 1px solid #e2e8f0; }

/* Word Bank Card */
.sbtb-word-card { text-align: center; }
.sbtb-word-hero { padding: 14px 10px; background: linear-gradient(180deg, #faf5ff, #fff); border-radius: 14px; margin-bottom: 12px; }
.sbtb-word-tag { display: inline-block; font-size: .75rem; font-weight: 800; color: #7e22ce; background: #f3e8ff; padding: 2px 8px; border-radius: 99px; }
.sbtb-word-text { font-size: 2rem; margin: 6px 0 2px; color: #0f172a; }
.sbtb-word-pos { font-size: .88rem; color: #64748b; font-weight: 700; text-transform: uppercase; letter-spacing: .5px; }
.sbtb-word-ex { margin-top: 8px; font-size: 1rem; color: #334155; font-style: italic; }
.sbtb-word-boxes { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 8px; margin-bottom: 14px; }
.sbtb-wb { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px; padding: 6px 8px; }
.sbtb-wb-h { display: block; font-size: .74rem; font-weight: 800; color: #64748b; margin-bottom: 2px; }
.sbtb-wb-m { display: block; font-size: 1.15rem; font-weight: 700; color: #0f172a; }
.sbtb-word-acts { display: flex; gap: 10px; justify-content: center; }
.sbtb-wb-btn { flex: 1; border: 2px solid #cbd5e1; border-radius: 12px; background: #fff; font-weight: 800; font-size: .95rem; padding: 10px 14px; cursor: pointer; color: #334155; }
.sbtb-wb-btn.on { background: #16a34a; border-color: #16a34a; color: #fff; }

/* Celebration Screens */
.sbtb-celeb { position: relative; background: #fff; border-radius: 20px; padding: 24px 16px; text-align: center; overflow: hidden; box-shadow: 0 12px 30px rgba(0,0,0,.08); }
.sbtb-confetti-canvas { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; z-index: 1; }
.sbtb-celeb-content { position: relative; z-index: 2; display: flex; flex-direction: column; align-items: center; }
.sbtb-celeb-badge { margin-bottom: 12px; animation: sbtbPulse 1.2s infinite; }
@keyframes sbtbPulse { 0%, 100% { transform: scale(1); } 50% { transform: scale(1.08); } }
.sbtb-celeb h2 { font-size: 1.45rem; color: #0f172a; margin: 4px 0 6px; }
.sbtb-celeb-sub { color: #64748b; font-size: .95rem; margin: 0 0 16px; }
.sbtb-celeb-stats { display: flex; gap: 10px; justify-content: center; margin-bottom: 20px; width: 100%; max-width: 360px; }
.sbtb-cs-item { flex: 1; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 12px; padding: 8px 10px; }
.sbtb-cs-item span { display: block; font-size: .75rem; color: #64748b; font-weight: 700; }
.sbtb-cs-item b { font-size: 1.1rem; color: #0f172a; }
.sbtb-celeb-actions { display: flex; flex-direction: column; gap: 8px; width: 100%; max-width: 340px; }
.sbtb-btn { font: inherit; font-weight: 800; font-size: 1rem; border-radius: 14px; min-height: 48px; cursor: pointer; padding: 10px 16px; }
.sbtb-btn-primary { background: linear-gradient(180deg, #16a34a, #15803d); color: #fff; border: 0; box-shadow: 0 4px 14px rgba(22,163,74,.3); }
.sbtb-btn-sec { background: #fff; border: 2px solid #cbd5e1; color: #334155; }

/* Grand Celebration Screen */
.sbtb-grand-celeb { background: linear-gradient(180deg, #fffbeb, #fff); border: 2px solid #fde68a; }
.sbtb-trophy-wrap { position: relative; margin-bottom: 8px; }
.sbtb-trophy-glow { position: absolute; inset: -14px; background: radial-gradient(circle, rgba(245,158,11,.35) 0%, transparent 70%); border-radius: 50%; animation: sbtbGlow 2s infinite alternate; }
@keyframes sbtbGlow { from { opacity: .5; transform: scale(.9); } to { opacity: 1; transform: scale(1.1); } }
.sbtb-trophy-icon { font-size: 4rem; line-height: 1; position: relative; z-index: 2; }
.sbtb-grand-ttl { font-size: 1.65rem; color: #92400e; margin: 4px 0 6px; }
.sbtb-all-rings-row { display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; margin: 14px 0 18px; }
.sbtb-full-ring-chip { display: flex; flex-direction: column; align-items: center; gap: 2px; position: relative; }
.sbtb-full-ring-chip span { font-size: .78rem; font-weight: 800; color: #475569; }
.sbtb-check-i { position: absolute; top: -4px; right: -4px; width: 18px; height: 18px; border-radius: 50%; background: #16a34a; color: #fff; font-size: 11px; font-weight: 900; font-style: normal; display: flex; align-items: center; justify-content: center; box-shadow: 0 2px 6px rgba(0,0,0,.2); }
.sbtb-grand-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; width: 100%; max-width: 440px; margin-bottom: 20px; }
.sbtb-gg-cell { background: #fff; border: 1px solid #fde68a; border-radius: 12px; padding: 8px 10px; }
.sbtb-gg-cell span { display: block; font-size: .74rem; color: #92400e; font-weight: 700; }
.sbtb-gg-cell b { font-size: 1.05rem; color: #0f172a; }
.sbtb-grand-acts { max-width: 380px; }

@media (max-width: 520px) {
  .sbtb-grand-grid { grid-template-columns: repeat(2, 1fr); }
  .sbtb-card { padding: 12px; border-radius: 14px; }
  .sbtb-q-stem { font-size: 1.05rem; }
  .sbtb-opt { padding: 8px 10px; min-height: 46px; font-size: .95rem; }
}
`;

  function addCss() {
    if (document.getElementById('sbtb-css')) return;
    const s = document.createElement('style');
    s.id = 'sbtb-css';
    s.textContent = CSS;
    document.head.appendChild(s);
  }

  // Export
  window.SBTodayBar = {
    makeRingSvg,
    renderBarHtml,
    openTrackModal,
    renderTrackCelebrationHtml,
    renderGrandCelebrationHtml,
    triggerConfetti,
    addCss
  };

  window.SBPrepRun = {
    open: openPrepRun,
    close: closePrepRun,
    state: PR
  };
})();
