/* sb_study_run.js — "Start Study": today's target bar, track stats modals, subject switcher, and celebration screens.
 *
 * Provides:
 *  1. Sticky top "Today's Target" bar with circular SVG percentage rings per subject, 1-2 letter short codes (E, Ph, M, etc.),
 *     percentage / counts, active green dot indicator under the currently studied subject, and smooth horizontal scrolling on mobile.
 *  2. Subject Target Modal: opened on tapping any ring, showing full stats (today's tasks breakdown per kind of work, done vs left,
 *     estimated time, and overall course progress) with a prominent "Study this subject now" button.
 *  3. Subject Switching: seamlessly transitions between subjects, remembering position in localStorage.
 *  4. Celebration Screen on Subject Completion: confetti canvas animation, big checkmark, stats summary, and strong prompt to move to next unfinished subject.
 *  5. Grand Day Completion Screen: golden trophy 🏆, all rings 100% full, grand totals (screens studied, accuracy %, time spent, streak, coins),
 *     with "Back to my plan" and optional "From earlier" review.
 *  6. Full existing interactive reader preservation: lesson parts, MCQs, short/long questions, reference chips, tap-a-word translations, etc.
 */
(function () {
  'use strict';
  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  const ARABIC = /[\u0600-\u06FF]/g, LATIN = /[A-Za-z]/g;
  const dirOf = t => { const s = String(t || '').replace(/\$[^$]*\$/g, ' '); return (s.match(ARABIC) || []).length > (s.match(LATIN) || []).length ? 'rtl' : 'ltr'; };
  const fmt = t => { try { return window.MATH6_READER ? window.MATH6_READER.inline(String(t == null ? '' : t), false) : esc(t); } catch (e) { return esc(t); } };
  const ansFmt = t => { const s = String(t == null ? '' : t); if (!/(^|\s)•\s/.test(s)) return fmt(s); return s.split(/\s*•\s+/).map((x, k) => !x.trim() ? '' : (k === 0 ? '' : '• ') + fmt(x)).filter(Boolean).join('<br>'); };
  const pad = n => String(n).padStart(2, '0');
  const LETTER = ['A', 'B', 'C', 'D', 'E', 'F'];
  const KIND = {
    read: {label: 'Lesson part', icon: '📖', c1: '#1d4ed8', c2: '#3b82f6', soft: '#eff6ff'},
    mcq: {label: 'MCQ', icon: '🔘', c1: '#ea580c', c2: '#fb923c', soft: '#fff7ed'},
    tf: {label: 'True / False', icon: '✔️', c1: '#0f766e', c2: '#14b8a6', soft: '#f0fdfa'},
    fill: {label: 'Fill in the blank', icon: '✏️', c1: '#7c3aed', c2: '#a78bfa', soft: '#f5f3ff'},
    short: {label: 'Short question', icon: '📝', c1: '#0369a1', c2: '#38bdf8', soft: '#f0f9ff'},
    long: {label: 'Long question', icon: '📄', c1: '#9d174d', c2: '#ec4899', soft: '#fdf2f8'},
    num: {label: 'Numerical', icon: '🧮', c1: '#b45309', c2: '#f59e0b', soft: '#fffbeb'},
    lang: {label: 'Words & language', icon: '🔤', c1: '#15803d', c2: '#22c55e', soft: '#f0fdf4'},
    task: {label: 'Exercise', icon: '🧩', c1: '#4338ca', c2: '#818cf8', soft: '#eef2ff'},
    match: {label: 'Matching', icon: '🔗', c1: '#be123c', c2: '#fb7185', soft: '#fff1f2'}
  };
  const TR = [['ur', 'اردو', 'rtl'], ['ps', 'پښتو', 'rtl'], ['ar', 'العربية', 'rtl']];

  // State
  const S = {
    el: null, o: null, fullList: [], list: [], i: 0, ans: {}, done: {},
    perTask: new Map(), secs: 0, timer: null, tr: '', shard: null,
    subjects: [], activeSubjId: null, subjStats: {},
    wbOpen: false, wbWordsBySubj: {}, wbLoading: false
  };
  try { S.tr = localStorage.getItem('sbsr:tr') || ''; } catch (e) { S.tr = ''; }

  const EXCLUDED_WORDS = new Set([
    'allah', "allah's", 'god', 'lord', 'khuda', 'rabb', 'ilahi', 'rehman', 'rahman', 'raheem', 'subhan',
    'muhammad', 'mohammad', 'ahmad', 'rasool', 'nabi', 'prophet', 'ibrahim', 'musa', 'isa', 'adam', 'nooh', 'nuh',
    'dawood', 'sulaiman', 'yousuf', 'yunus', 'ismail', 'ishaq', 'yaqub', 'haroon', 'zakariya', 'yahya', 'ayub',
    'ali', 'fatima', 'aisha', 'usman', 'umar', 'omar', 'abu bakr', 'bakr', 'bilal', 'hamza', 'hassan', 'hussain',
    'khadija', 'zainab', 'aslam', 'akram', 'anwar', 'amir', 'farooq', 'tariq', 'sajid', 'rashid', 'nasir', 'irfan',
    'imran', 'kamran', 'salman', 'shahid', 'zahid', 'waqar', 'babar', 'iqbal', 'quaid', 'jinnah', 'azam', 'khan',
    'sarah', 'sara', 'zara', 'maryam', 'hina', 'sana', 'sadia', 'zain', 'khalid', 'peter', 'paul', 'james', 'robert',
    'william', 'tom', 'jerry', 'alice', 'bob', 'mary', 'john'
  ]);
  const isExcludedWord = w => !w || EXCLUDED_WORDS.has(String(w).trim().toLowerCase().replace(/['’]s$/, ''));

  async function loadSubjectWords(clsId, subjId) {
    if (S.wbWordsBySubj[subjId]) return S.wbWordsBySubj[subjId];
    S.wbLoading = true;
    try {
      const ix = await fetch('content/words/index.json').then(r => r.json());
      const v = ix.generated || '1';
      const cleanCls = String(clsId).replace(/^cls/, '');
      const subjRes = await fetch('content/words/subj-cls' + cleanCls + '.json?v=' + v).then(r => r.json());
      let sKey = subjId;
      if (!subjRes[sKey]) sKey = Object.keys(subjRes).find(k => k.endsWith('-' + subjId) || k.indexOf(subjId) >= 0) || Object.keys(subjRes)[0];
      if (!sKey || !subjRes[sKey]) { S.wbLoading = false; return []; }
      const decode = s => { const out = []; let p = -1; for (const x of String(s || '').split(',')) { if (!x) continue; p += parseInt(x, 36); out.push(p); } return out; };
      const enIds = decode(subjRes[sKey].en || '');
      const listEn = await fetch('content/words/list-en.json?v=' + v).then(r => r.json());
      const allW = listEn.w.split('\n');
      const masks = listEn.c.split(',').map(x => parseInt(x, 36) || 0);
      const valid = [];
      for (const i of enIds) {
        if ((masks[i] & (1 << 13)) && !(masks[i] & (1 << 12))) {
          const w = allW[i];
          if (w && !isExcludedWord(w)) valid.push({i, w});
          if (valid.length >= 35) break;
        }
      }
      const chunkSize = ix.chunk || 400;
      const chunksNeeded = [...new Set(valid.map(x => Math.floor(x.i / chunkSize)))];
      const chunkMap = {};
      await Promise.all(chunksNeeded.map(async cIdx => {
        try {
          const arr = await fetch('content/words/en/' + cIdx + '.json?v=' + v).then(r => r.json());
          chunkMap[cIdx] = arr;
        } catch(e) {}
      }));
      const items = valid.map(x => {
        const cIdx = Math.floor(x.i / chunkSize);
        const entry = (chunkMap[cIdx] && chunkMap[cIdx][x.i % chunkSize]) || {};
        return {
          w: x.w,
          pos: entry.p || 'noun',
          meaning: entry.r || (entry.m && entry.m.ur ? '' : 'Glossary vocabulary term'),
          ur: (entry.m && entry.m.ur) || '',
          ps: (entry.m && entry.m.ps) || '',
          ar: (entry.m && entry.m.ar) || '',
          sentence: (entry.u && entry.u.en) || ''
        };
      });
      S.wbWordsBySubj[subjId] = items;
      S.wbLoading = false;
      return items;
    } catch(e) {
      S.wbLoading = false;
      return [];
    }
  }

  function filterWb(q) {
    const query = (q || '').toLowerCase().trim();
    const rows = document.querySelectorAll('#sbsrWbTable tbody tr');
    rows.forEach(r => {
      const txt = r.textContent.toLowerCase();
      r.style.display = txt.includes(query) ? '' : 'none';
    });
  }

  // ---------------------------------------------------------------- Confetti Animation Engine
  function triggerConfetti(canvas) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const w = canvas.width = canvas.offsetWidth || 360;
    const h = canvas.height = canvas.offsetHeight || 260;
    const colors = ['#2563eb', '#16a34a', '#f59e0b', '#ec4899', '#8b5cf6', '#06b6d4', '#ef4444'];
    const pieces = [];
    for (let j = 0; j < 65; j++) {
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
      if (++frame < 170) requestAnimationFrame(anim);
      else ctx.clearRect(0, 0, w, h);
    }
    requestAnimationFrame(anim);
  }

  // ---------------------------------------------------------------- SVG Circular Ring
  function makeRingSvg(pct, color, code, sz) {
    const size = sz || 44;
    const r = 18;
    const c = 2 * Math.PI * r; // ~113.1
    const p = Math.max(0, Math.min(100, Math.round(pct || 0)));
    const offset = c * (1 - p / 100);
    const col = p >= 100 ? '#16a34a' : (color || '#2563eb');
    return `<div class="sbsr-ring-box" style="width:${size}px;height:${size}px;">
      <svg class="sbsr-ring-svg" viewBox="0 0 44 44" width="${size}" height="${size}" aria-hidden="true">
        <circle class="sbsr-ring-bg" cx="22" cy="22" r="${r}" />
        <circle class="sbsr-ring-fg" cx="22" cy="22" r="${r}" stroke="${col}" stroke-dasharray="${c.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}" />
      </svg>
      <div class="sbsr-ring-lbl" style="${p >= 100 ? 'color:#16a34a;' : ''}">${code ? `<b>${esc(code)}</b><i>${p}%</i>` : `${p}%`}</div>
    </div>`;
  }

  // ---------------------------------------------------------------- Screens Builder
  async function build(o) {
    const M = window.SBMastery;
    let shard = null;
    if (o.queue.some(x => x.k.cat !== 'read' && x.k.cat !== 'rev') && M && M.loadShard) {
      try { shard = await M.loadShard(o.classNum); } catch (e) { shard = null; }
    }
    const fullList = [];
    o.queue.forEach((x, qi) => {
      const k = x.k;
      if (k.cat === 'rev') return;
      if (k.cat === 'read') {
        const from = Math.min(k.b, k.a + (k.done || 0));
        for (let n = from; n <= k.b; n++) fullList.push({type: 'read', qi, x, n, sid: k.s});
        return;
      }
      let items = [];
      if (shard && M.pick) { try { items = M.pick(shard, x.counts || {}, k).items || []; } catch (e) { items = []; } }
      if (!items.length) fullList.push({type: 'none', qi, x, sid: k.s});
      items.forEach(it => fullList.push({type: 'q', qi, x, it: it.y === 'mcq' && M.engine ? M.engine.shuffleOptions(it) : it, sid: k.s}));
    });
    fullList.forEach((sc, i) => {
      const key = sc.x.k.id;
      if (!S.perTask.has(key)) S.perTask.set(key, []);
      S.perTask.get(key).push(i);
    });
    return fullList;
  }

  // Filter screens by active subject
  function filterActiveScreens() {
    if (!S.activeSubjId || !S.subjects || S.subjects.length <= 1) {
      S.list = S.fullList.slice();
    } else {
      S.list = S.fullList.filter(sc => sc.sid === S.activeSubjId);
      if (!S.list.length) S.list = S.fullList.slice();
    }
    // Try to position at the first uncompleted screen
    const firstUnfinished = S.list.findIndex(sc => {
      const origIdx = S.fullList.indexOf(sc);
      return !S.done[origIdx];
    });
    S.i = firstUnfinished >= 0 ? firstUnfinished : 0;
  }

  // ---------------------------------------------------------------- Today's Target Bar Renderer
  function renderTodayBar() {
    if (!S.subjects || !S.subjects.length) return '';
    return `<div class="sbsr-bar-wrap" data-no-translate>
      <div class="sbsr-bar">
        ${S.subjects.slice(0, 5).map(s => {
          const isActive = s.id === S.activeSubjId;
          const pct = Math.min(100, Math.round((s.doneItems * 100) / Math.max(1, s.totalItems)));
          return `<button type="button" class="sbsr-ring-btn${isActive ? ' active' : ''}" data-sid="${esc(s.id)}" aria-pressed="${isActive}" title="${esc(s.name)}: ${s.doneItems}/${s.totalItems} done (${pct}%)">
            ${makeRingSvg(pct, s.color, s.code, 46)}
            <span class="sbsr-dot-active" aria-hidden="true"></span>
          </button>`;
        }).join('')}
      </div>
    </div>`;
  }

  function updateTodayBar() {
    if (!S.el) return;
    const barWrap = S.el.querySelector('.sbsr-bar-wrap');
    if (barWrap) barWrap.outerHTML = renderTodayBar();
  }

  // ---------------------------------------------------------------- Subject Statistics Modal
  function openSubjectModal(s) {
    const old = document.getElementById('sbsrSubjModal');
    if (old) old.remove();

    const pct = Math.min(100, Math.round((s.doneItems * 100) / Math.max(1, s.totalItems)));
    const left = Math.max(0, s.totalItems - s.doneItems);
    const isActive = s.id === S.activeSubjId;

    // Breakdown rows
    let catsHtml = '';
    const cats = s.cats || {};
    const catKeys = Object.keys(cats);
    if (catKeys.length) {
      catsHtml = catKeys.map(k => {
        const item = cats[k];
        return `<div class="sbsr-m-cat">
          <span>${esc(item.label || k)}</span>
          <b>${item.done} / ${item.total}</b>
        </div>`;
      }).join('');
    } else {
      catsHtml = `<div class="sbsr-m-cat"><span>Today's items</span><b>${s.doneItems} / ${s.totalItems}</b></div>`;
    }

    const modal = document.createElement('div');
    modal.id = 'sbsrSubjModal';
    modal.className = 'sbsr-modal-backdrop';
    modal.setAttribute('role', 'dialog');
    modal.setAttribute('aria-modal', 'true');
    modal.setAttribute('aria-label', s.name + ' Target');

    modal.innerHTML = `<div class="sbsr-modal">
      <div class="sbsr-m-head" style="background:linear-gradient(135deg, ${s.color || '#2563eb'}, #1e293b);">
        <div>
          <span style="font-size:0.75rem; text-transform:uppercase; letter-spacing:0.5px; opacity:0.85;">Today's Target &middot; ${esc(S.o.className)}</span>
          <h3>${esc(s.name)}</h3>
        </div>
        <button type="button" class="sbsr-m-close" data-mact="close" aria-label="Close">&times;</button>
      </div>

      <div class="sbsr-m-body">
        <div class="sbsr-m-prog">
          ${makeRingSvg(pct, s.color, s.code, 56)}
          <div style="flex:1;">
            <div style="font-weight:800; font-size:1.1rem; color:#0f172a;">${s.doneItems} of ${s.totalItems} done</div>
            <div style="font-size:0.8rem; color:${left > 0 ? '#ea580c' : '#16a34a'}; font-weight:600; margin-top:2px;">
              ${left > 0 ? `${left} tasks left for today's goal` : '🎉 Today\'s target complete!'}
            </div>
            <div style="font-size:0.75rem; color:#64748b; margin-top:4px;">⏱ ~${s.mins || (s.totalItems * 2)} mins estimated</div>
          </div>
        </div>

        <div>
          <h4 style="margin:0 0 6px; font-size:0.85rem; font-weight:700; color:#475569; text-transform:uppercase;">Work Breakdown</h4>
          <div class="sbsr-m-cats">
            ${catsHtml}
          </div>
        </div>

        <div style="background:#f8fafc; border:1px solid #e2e8f0; border-radius:14px; padding:12px 14px;">
          <div style="display:flex; justify-content:space-between; font-size:0.82rem; margin-bottom:6px;">
            <span style="color:#475569; font-weight:600;">Overall Subject Mastery</span>
            <b style="color:#1d4ed8;">${s.overallPct || pct}%</b>
          </div>
          <div style="height:6px; background:#e2e8f0; border-radius:99px; overflow:hidden;">
            <div style="height:100%; width:${s.overallPct || pct}%; background:#10b981; border-radius:99px;"></div>
          </div>
        </div>
      </div>

      <div class="sbsr-m-action">
        <button type="button" class="sbsr-m-btn-go" data-mact="switch" data-sid="${esc(s.id)}" style="background:linear-gradient(180deg, ${s.color || '#2563eb'}, #1e40af);">
          ${isActive ? '▶ Continue studying ' + esc(s.name) : '▶ Study ' + esc(s.name) + ' now'}
        </button>
      </div>
    </div>`;

    document.body.appendChild(modal);

    modal.addEventListener('click', e => {
      const btn = e.target.closest('[data-mact]');
      if (!btn) {
        if (e.target === modal) modal.remove();
        return;
      }
      const act = btn.dataset.mact;
      if (act === 'close') modal.remove();
      else if (act === 'switch') {
        const sid = btn.dataset.sid;
        modal.remove();
        switchSubject(sid);
      }
    });
  }

  // Switch Active Subject
  function switchSubject(sid) {
    if (!sid || S.activeSubjId === sid) return;
    S.activeSubjId = sid;
    filterActiveScreens();
    updateTodayBar();
    paint();
    try {
      localStorage.setItem('sbsr:resume:' + S.o.plan.id + ':' + S.o.todayDate, JSON.stringify({subjId: sid, i: S.i}));
    } catch (e) {}
  }

  // ---------------------------------------------------------------- Subject Celebration Screen
  function subjectCelebrationHtml(subj, nextSubj) {
    const right = Object.values(S.ans).filter(a => a.ok).length;
    const asked = Object.values(S.ans).filter(a => a.ok != null).length;
    const acc = asked > 0 ? Math.round((right * 100) / asked) : 100;
    const secs = S.secs || 0;
    const timeText = secs < 60 ? `${secs}s` : `${Math.floor(secs / 60)}m ${secs % 60}s`;

    return `<div class="sbsr-celeb">
      <canvas id="sbsrConfettiCanvas" style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:2;"></canvas>
      <div class="sbsr-celeb-icon">✅</div>
      <h2>${esc(subj.name)} done for today! 🎉</h2>
      <p>Mashallah! You completed your target for <b>${esc(subj.name)}</b> today.</p>

      <div class="sbsr-celeb-stats">
        <div class="sbsr-c-stat"><span>Items Done</span><b>${subj.doneItems}/${subj.totalItems}</b></div>
        <div class="sbsr-c-stat"><span>Accuracy</span><b style="color:#16a34a;">${acc}%</b></div>
        <div class="sbsr-c-stat"><span>Time Spent</span><b>${timeText}</b></div>
      </div>

      ${nextSubj ? `
        <button type="button" class="sbsr-btn-next-subj" data-a="next-subj" data-sid="${esc(nextSubj.id)}">
          ▶ Next: Study ${esc(nextSubj.name)} now &rarr;
        </button>
      ` : ''}

      <div class="sbsr-row" style="justify-content:center;">
        <button type="button" class="sbsr-btn alt" data-a="close">Back to my plan</button>
      </div>
    </div>`;
  }

  // ---------------------------------------------------------------- Grand Day Completion Screen
  function grandDayCelebrationHtml() {
    const totalDone = S.subjects.reduce((sum, s) => sum + s.doneItems, 0);
    const right = Object.values(S.ans).filter(a => a.ok).length;
    const asked = Object.values(S.ans).filter(a => a.ok != null).length;
    const acc = asked > 0 ? Math.round((right * 100) / asked) : 100;
    const secs = S.secs || 0;
    const timeText = secs < 60 ? `${secs}s` : `${Math.floor(secs / 60)}m ${secs % 60}s`;

    return `<div class="sbsr-grand">
      <canvas id="sbsrConfettiCanvas" style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:2;"></canvas>
      <div class="sbsr-trophy">🏆</div>
      <h1>Today's Target Complete! 🌟</h1>
      <p>Mubarak! Every subject target for today is 100% finished.</p>

      <div class="sbsr-grand-rings">
        ${S.subjects.map(s => `
          <div style="display:flex; flex-direction:column; align-items:center; gap:4px;">
            ${makeRingSvg(100, s.color, s.code, 48)}
            <b style="font-size:0.75rem; color:#065f46;">${esc(s.name)}</b>
            <span style="font-size:0.7rem; color:#16a34a; font-weight:700;">✓ Done</span>
          </div>
        `).join('')}
      </div>

      <div class="sbsr-grand-stats">
        <div class="sbsr-c-stat"><span>Total Tasks</span><b>${totalDone}</b></div>
        <div class="sbsr-c-stat"><span>Accuracy</span><b style="color:#16a34a;">${acc}%</b></div>
        <div class="sbsr-c-stat"><span>Total Time</span><b>${timeText}</b></div>
        <div class="sbsr-c-stat"><span>Target</span><b style="color:#0284c7;">100%</b></div>
      </div>

      <div class="sbsr-row" style="justify-content:center; gap:10px;">
        <button type="button" class="sbsr-btn" data-a="close" style="background:#16a34a; border-color:#16a34a; min-width:180px;">
          Back to my plan
        </button>
      </div>
    </div>`;
  }

  // ---------------------------------------------------------------- Reference chips & translation bar
  function refChips(sc) {
    const x = sc.x, k = x.k;
    let page = null;
    if (sc.type === 'q' && sc.it.pg) page = sc.it.pg;
    if (sc.type === 'read' && sc.part && sc.part.page) page = sc.part.page;
    const ch = S.o.chapterName ? S.o.chapterName(k.s, k.ch) : {no: '', name: ''};
    return `<div class="sbsr-ref" data-no-translate>
      <span class="sbsr-chip sbsr-book">📖 ${esc(S.o.className)} · ${esc(S.o.subjName ? S.o.subjName(k.s) : k.s)}</span>
      <span class="sbsr-chip">📑 Chapter ${esc(ch.no || (k.ch + 1))}${ch.name ? ' · ' + esc(ch.name) : ''}</span>
      ${page ? `<span class="sbsr-chip sbsr-page">📄 Page ${esc(page)}</span>` : ''}
      ${x.label ? `<span class="sbsr-chip sbsr-when">${esc(x.label)}</span>` : ''}</div>`;
  }
  function trBar(langs) {
    return `<div class="sbsr-tr" data-no-translate role="group" aria-label="Show translations">${langs.map(([l, t]) => `<button type="button" class="sbsr-trb${S.tr === l ? ' on' : ''}" data-a="tr" data-v="${l}" aria-pressed="${S.tr === l}">${S.tr === l ? '✓' : '+'} ${t}</button>`).join('')}<button type="button" class="sbsr-wb-toggle-btn${S.wbOpen ? ' on' : ''}" data-a="toggle-wb" aria-pressed="${!!S.wbOpen}" title="View Word Bank Vocabulary Table">🔤 Word Bank</button><span class="sbsr-tip">Tap a word for its meaning</span></div>`;
  }

  function wordBankTableHtml(sc) {
    if (!S.wbOpen) return '';
    const k = sc.x.k;
    const subjId = k.s;
    const items = (S.wbWordsBySubj && S.wbWordsBySubj[subjId]) || [];
    const ch = S.o.chapterName ? S.o.chapterName(k.s, k.ch) : {no: '', name: ''};
    const chTitle = ch.name ? `Chapter ${ch.no || (k.ch + 1)} · ${ch.name}` : `Subject Vocabulary`;

    if (S.wbLoading && !items.length) {
      return `<div class="sbsr-wb-table-box" data-no-translate>
        <div class="sbsr-wb-h"><b>🔤 Word Bank Table — ${esc(chTitle)}</b><button type="button" class="sbsr-wb-close" data-a="toggle-wb" aria-label="Close">×</button></div>
        <div style="padding:1.4rem;text-align:center;color:#64748b;">Loading vocabulary table…</div>
      </div>`;
    }

    return `<div class="sbsr-wb-table-box" data-no-translate>
      <div class="sbsr-wb-h">
        <b>🔤 Word Bank Table — ${esc(chTitle)} <span style="font-size:0.75rem;font-weight:700;color:#6d28d9;background:#ede9fe;padding:2px 8px;border-radius:99px;">${items.length} words</span></b>
        <button type="button" class="sbsr-wb-close" data-a="toggle-wb" aria-label="Close">×</button>
      </div>
      <div class="sbsr-wb-filter-row">
        <input type="text" class="sbsr-wb-search" placeholder="🔍 Search vocabulary words, Urdu or Pashto meanings..." oninput="SBStudyRun.filterWb(this.value)">
      </div>
      <div class="sbsr-wb-scroll">
        <table class="sbsr-wb-table" id="sbsrWbTable">
          <thead>
            <tr>
              <th style="width:22%;">Word &amp; POS</th>
              <th style="width:25%;">Meaning</th>
              <th style="width:25%;text-align:right;">اردو معنی</th>
              <th style="width:28%;">Context / Use</th>
            </tr>
          </thead>
          <tbody>
            ${items.length ? items.map((w, idx) => `
              <tr style="background:${idx % 2 === 0 ? '#fff' : '#f8fafc'};">
                <td>
                  <b style="color:#1e3a8a;font-size:0.92rem;">${esc(w.w)}</b>
                  <span style="display:block;font-size:0.72rem;color:#64748b;font-weight:600;">(${esc(w.pos)})</span>
                </td>
                <td style="color:#334155;">${esc(w.meaning || '—')}</td>
                <td class="sbsr-wb-ur">${esc(w.ur || '—')}</td>
                <td class="sbsr-wb-ex">${esc(w.sentence || '—')}</td>
              </tr>
            `).join('') : `<tr><td colspan="4" style="text-align:center;padding:1rem;color:#64748b;">No vocabulary words recorded for this section.</td></tr>`}
          </tbody>
        </table>
      </div>
    </div>`;
  }

  function readHtml(sc) {
    const x = sc.x, k = x.k, SS = window.SBStudySheet;
    if (window.SBAccess && !window.SBAccess.canRead(S.o.plan.classId, k.s, k.ch)) {
      return {html: `<div class="sbsr-empty"><div>🔒</div><b>This chapter needs the level pack of its class</b><p>Chapter 1 of every book is free.</p><button type="button" class="sbsr-btn" data-a="unlock">See plans</button></div>`, tr: []};
    }
    if (!sc.part) {
      let parts = null;
      try { parts = SS && SS.partsFor ? SS.partsFor(S.o.plan.classId, k.s, k.ch, sc.n, sc.n, x.counts && x.counts.read) : null; } catch (e) { parts = null; }
      sc.part = parts && parts[0] ? parts[0] : false;
    }
    if (!sc.part) {
      return {html: `<div class="sbsr-empty"><div>📖</div><b>Read lesson part ${sc.n} of this chapter in the book</b><p>This book's lesson is not split into parts here. Read it in the book, then come back and press Next.</p><button type="button" class="sbsr-btn" data-a="book">Open the chapter in the book</button></div>`, tr: []};
    }
    let html = '';
    try { html = sc.part.html(); } catch (e) { html = ''; }
    const mode = S.tr === 'ur' ? 1 : S.tr === 'ps' ? 2 : 0;
    html = html.replace(/data-sbmode="\d"/g, 'data-sbmode="' + mode + '"');
    return {html: `<h2 class="sbsr-pt">${esc(sc.part.title || 'Lesson part ' + sc.n)}${sc.part.titleUr ? `<small lang="ur" dir="rtl">${esc(sc.part.titleUr)}</small>` : ''}</h2>
      <div class="sbsr-text sbsr-read" data-sb-fixed-dir>${html || '<p class="sbsr-note">This part has no text of its own — its questions are in the screens that follow.</p>'}</div>`, tr: TR.slice(0, 2)};
  }

  function qText(it) {
    const own = {ur: it.q2, ps: it.q3};
    let h = '';
    if (it.topic) h += `<p class="sbsr-topic" data-no-translate>${esc(it.topic)}</p>`;
    if (it.h && it.y !== 'mcq') h += `<p class="sbsr-instr" dir="${dirOf(it.h)}">${fmt(it.h)}</p>`;
    h += `<div class="sbsr-q" dir="${dirOf(it.q)}">${fmt(it.q)}</div>`;
    if (S.tr) {
      const t = own[S.tr];
      h += `<div class="sbsr-qtr" dir="rtl" lang="${S.tr}" data-tr="${S.tr}">${t ? fmt(t) : '<span class="sbsr-wait">…</span>'}</div>`;
    }
    return h;
  }

  function qHtml(sc) {
    const it = sc.it, a = S.ans[S.i] || {};
    let h = `<div class="sbsr-text">${qText(it)}</div>`;
    if (it.y === 'mcq' || it.y === 'tf') {
      const opts = it.y === 'mcq' ? it.o : ['True', 'False'];
      const shown = a.v != null;
      h += `<div class="sbsr-opts${it.y === 'tf' ? ' sbsr-tf' : ''}">${opts.map((t, k) => `<button type="button" class="sbsr-opt${shown ? (k === it.a ? ' right' : k === a.v ? ' wrong' : '') : ''}" data-a="pick" data-v="${k}" ${shown ? 'disabled' : ''} dir="${dirOf(t)}"><b>${it.y === 'mcq' ? LETTER[k] : (k ? '✗' : '✓')}</b><span>${fmt(t)}</span></button>`).join('')}</div>`;
      if (shown) h += `<div class="sbsr-fb ${a.v === it.a ? 'ok' : 'no'}"><b>${a.v === it.a ? '✅ Right!' : '✖ Not quite.'}</b>${a.v === it.a ? '' : ` The answer is <b>${fmt(it.y === 'mcq' ? LETTER[it.a] + '. ' + it.o[it.a] : (it.a === 0 ? 'True' : 'False'))}</b>.`}${it.e ? `<small>${fmt(it.e)}</small>` : ''}</div>`;
    } else if (it.y === 'fill') {
      if (a.v == null) h += `<div class="sbsr-fill"><input type="text" class="sbsr-in" dir="auto" placeholder="Type the missing word" aria-label="Your answer" data-no-translate><button type="button" class="sbsr-btn" data-a="check">Check</button></div><button type="button" class="sbsr-link" data-a="reveal">Show the answer</button>`;
      else h += `<div class="sbsr-fb ${a.ok ? 'ok' : 'no'}"><b>${a.ok ? '✅ Right!' : a.v === '' ? '📖 The answer' : '✖ Not quite.'}</b> ${a.ok ? '' : 'The book\'s answer: '}<b dir="${dirOf(String(it.a))}">${fmt(it.a)}</b>${it.e ? `<small>${fmt(it.e)}</small>` : ''}</div>`;
    } else {
      if (!a.shown) h += `<textarea class="sbsr-ta" dir="auto" aria-label="Your answer" placeholder="Write your answer here, or on paper — then look at the book's answer" data-no-translate></textarea><button type="button" class="sbsr-btn sbsr-wide" data-a="show">Show answer</button>`;
      else {
        h += `<div class="sbsr-ans" dir="${dirOf(String(it.a))}"><b>The book's answer:</b> ${ansFmt(it.a)}${it.e ? `<div class="sbsr-note">${fmt(it.e)}</div>` : ''}</div>`;
        h += a.self == null ? `<div class="sbsr-row" data-no-translate><button type="button" class="sbsr-btn good" data-a="self" data-v="1">✅ I had it right</button><button type="button" class="sbsr-btn bad" data-a="self" data-v="0">❌ Not yet</button></div>` : `<p class="sbsr-note">${a.self ? '✅ Well done.' : '🔍 Read it once more before you go on.'}</p>`;
      }
    }
    return {html: h, tr: TR};
  }

  function bodyOf(sc) {
    if (sc.type === 'read') return readHtml(sc);
    if (sc.type === 'none') return {html: `<div class="sbsr-empty"><div>📚</div><b>${esc(sc.x.text.work)}</b><p>The books have no stored questions for this part yet. Do it from the book, then press Next.</p><button type="button" class="sbsr-btn" data-a="book">Open the chapter in the book</button></div>`, tr: []};
    return qHtml(sc);
  }

  const kindOf = sc => sc.type === 'read' ? 'read' : sc.type === 'none' ? (sc.x.k.cat === 'match' ? 'match' : 'task') : (sc.x.k.cat === 'match' ? 'match' : sc.it.y);

  function paint() {
    if (!S.el) return;
    const n = S.list.length;
    const activeSubj = S.subjects.find(s => s.id === S.activeSubjId);

    // Check if active subject is finished
    if (activeSubj && activeSubj.doneItems >= activeSubj.totalItems && activeSubj.totalItems > 0) {
      const nextSubj = S.subjects.find(s => s.id !== activeSubj.id && s.doneItems < s.totalItems);
      if (nextSubj) {
        S.el.querySelector('.sbsr-main').innerHTML = subjectCelebrationHtml(activeSubj, nextSubj);
        S.el.querySelector('.sbsr-foot').innerHTML = '';
        setTimeout(() => triggerConfetti(document.getElementById('sbsrConfettiCanvas')), 60);
        return;
      }
      // Check if all subjects are finished
      const allDone = S.subjects.every(s => s.doneItems >= s.totalItems);
      if (allDone) {
        S.el.querySelector('.sbsr-main').innerHTML = grandDayCelebrationHtml();
        S.el.querySelector('.sbsr-foot').innerHTML = '';
        setTimeout(() => triggerConfetti(document.getElementById('sbsrConfettiCanvas')), 60);
        return;
      }
    }

    const sc = S.list[S.i];
    if (!sc) {
      const allDone = S.subjects.every(s => s.doneItems >= s.totalItems);
      if (allDone && S.subjects.length > 0) {
        S.el.querySelector('.sbsr-main').innerHTML = grandDayCelebrationHtml();
        setTimeout(() => triggerConfetti(document.getElementById('sbsrConfettiCanvas')), 60);
      } else {
        S.el.querySelector('.sbsr-main').innerHTML = endHtml();
      }
      S.el.querySelector('.sbsr-foot').innerHTML = '';
      return;
    }

    const K = KIND[kindOf(sc)] || KIND.task;
    const b = bodyOf(sc);
    const origIdx = S.fullList.indexOf(sc);
    const done = !!S.done[origIdx];
    const anim = S.painted !== S.i; S.painted = S.i;

    S.el.querySelector('.sbsr-main').innerHTML = `<section class="sbsr-card${anim ? ' sbsr-anim' : ''}" style="--k1:${K.c1};--k2:${K.c2};--ks:${K.soft}">
      <div class="sbsr-band" data-no-translate><span class="sbsr-kic">${K.icon}</span><h3>${esc(K.label)}</h3><span class="sbsr-pos">${S.i + 1} / ${n}</span>
        <button type="button" class="sbsr-arr" data-a="prev" ${S.i ? '' : 'disabled'} aria-label="Previous screen">‹</button><button type="button" class="sbsr-arr" data-a="next" aria-label="Next screen">›</button></div>
      <div class="sbsr-in">${refChips(sc)}${b.tr.length ? trBar(b.tr) : ''}${wordBankTableHtml(sc)}${b.html}</div></section>`;

    const progress = Math.round(100 * Object.keys(S.done).length / Math.max(1, S.fullList.length));
    S.el.querySelector('.sbsr-prog i').style.width = progress + '%';
    S.el.querySelector('.sbsr-prog span').textContent = progress + '%';
    S.el.querySelector('.sbsr-foot').innerHTML = `<button type="button" class="sbsr-back" data-a="prev" ${S.i ? '' : 'disabled'}>◀ Back</button><button type="button" class="sbsr-nextbig" data-a="next">${S.i === n - 1 ? 'Finish ✓' : (done || sc.type !== 'q' ? 'Next ▶' : 'Skip ▶')}</button>`;
    const main = S.el.querySelector('.sbsr-main'); main.scrollTop = 0;
    fillTranslations(sc);
  }

  function fillTranslations(sc) {
    if (sc.type !== 'q' || !S.tr) return;
    const box = S.el.querySelector('.sbsr-qtr'); if (!box || !box.querySelector('.sbsr-wait')) return;
    const T = window.SBTranslate, it = sc.it, want = S.tr, at = S.i;
    if (!T || !T.translate) { box.textContent = 'Translation for this question is not available yet.'; return; }
    T.translate(String(it.q).replace(/\$[^$]*\$/g, ' … '), dirOf(it.q) === 'rtl' ? 'ur' : 'en', want, true).then(r => {
      if (S.i !== at || S.tr !== want || !box.isConnected) return;
      if (r && r.text) box.innerHTML = esc(r.text); else { box.removeAttribute('dir'); box.innerHTML = '<span class="sbsr-note">Translation for this question is not available yet.</span>'; }
    }).catch(() => { if (box.isConnected) box.innerHTML = '<span class="sbsr-note">Translation for this question is not available yet.</span>'; });
  }

  function endHtml() {
    const n = S.fullList.length, d = Object.keys(S.done).length, right = Object.values(S.ans).filter(a => a.ok).length, asked = Object.values(S.ans).filter(a => a.ok != null).length;
    return `<div class="sbsr-end"><div>🎉</div><h2>Today's study target completed</h2><p>You completed <b>${d}</b> of ${n} screens${asked ? ` and got <b>${right}</b> of ${asked} questions right` : ''}. Your plan progress is updated.</p>
      <div class="sbsr-row"><button type="button" class="sbsr-btn" data-a="close">Back to my plan</button>${d < n ? '<button type="button" class="sbsr-btn alt" data-a="restart">Go through what is left</button>' : ''}</div></div>`;
  }

  // ---------------------------------------------------------------- Progress tracking
  function complete(i, rec) {
    const sc = S.list[i];
    if (!sc) return;
    const origIdx = S.fullList.indexOf(sc);
    if (S.done[origIdx]) return;
    S.done[origIdx] = rec || {at: Date.now()};

    // Update active subject progress
    const activeSubj = S.subjects.find(s => s.id === S.activeSubjId);
    if (activeSubj) {
      activeSubj.doneItems = Math.min(activeSubj.totalItems, activeSubj.doneItems + 1);
      activeSubj.pct = Math.min(100, Math.round((activeSubj.doneItems * 100) / Math.max(1, activeSubj.totalItems)));
      updateTodayBar();
    }

    const k = sc.x.k, mine = S.perTask.get(k.id) || [];
    const finished = mine.filter(j => S.done[j]).length;
    let n;
    if (sc.type === 'read') n = Math.max(k.done || 0, Math.min(k.n, (sc.n - k.a + 1)));
    else n = Math.max(k.done || 0, Math.round(k.n * finished / Math.max(1, mine.length)));
    const all = finished === mine.length;
    if (all) n = k.n;
    const asked = mine.filter(j => S.ans[j] && S.ans[j].ok != null), right = asked.filter(j => S.ans[j].ok).length;
    if (S.o.onProgress) {
      try { S.o.onProgress(k, n, all ? {at: Date.now(), mode: 'study', asked: asked.length, right, rounds: 1, fixed: 0} : null); } catch (e) {}
    }
  }

  function spend(it, go) {
    const A = window.SBAccess, ctx = {cls: 'cls' + S.o.classNum};
    if (!A || !A.unlimited || A.unlimited('plan_q', ctx)) return go();
    A.useQuestion('plan_q', String(it.id != null ? it.id : it.q).slice(0, 80), ctx).then(r => { if (r && r.allowed) go(); else A.paywall('plan_q', ctx); }, () => go());
  }

  const norm = s => String(s || '').toLowerCase().replace(/<[^>]+>|\$[^$]*\$/g, ' ').replace(/[^\p{L}\p{N}]+/gu, ' ').trim();

  function go(to) {
    if (to < 0) return;
    const sc = S.list[S.i];
    if (sc && to > S.i && (sc.type !== 'q' || S.ans[S.i])) complete(S.i);
    S.i = Math.min(to, S.list.length);
    paint();
  }

  // ---------------------------------------------------------------- Word meanings & Taps
  function wordAt(x, y) {
    let node, off;
    if (document.caretRangeFromPoint) { const r = document.caretRangeFromPoint(x, y); if (!r) return null; node = r.startContainer; off = r.startOffset; }
    else if (document.caretPositionFromPoint) { const p = document.caretPositionFromPoint(x, y); if (!p) return null; node = p.offsetNode; off = p.offset; }
    else return null;
    if (!node || node.nodeType !== 3) return null;
    const s = node.data, W = /[\p{L}\p{M}'’-]/u;
    let a = off, b = off;
    while (a > 0 && W.test(s[a - 1])) a--;
    while (b < s.length && W.test(s[b])) b++;
    const word = s.slice(a, b).replace(/^['’-]+|['’-]+$/g, '');
    if (!word || word.length < 2 || !/\p{L}/u.test(word)) return null;
    const range = document.createRange(); range.setStart(node, a); range.setEnd(node, b);
    const rect = range.getBoundingClientRect();
    if (!rect || x < rect.left - 4 || x > rect.right + 4 || y < rect.top - 4 || y > rect.bottom + 4) return null;
    return {word, rect};
  }

  function onWordTap(e) {
    const t = e.target;
    if (!t.closest || !t.closest('.sbsr-text') || t.closest('button, a, input, textarea, .m6-w, .katex, [data-no-translate]')) return;
    const T = window.SBTranslate; if (!T) return;
    const w = wordAt(e.clientX, e.clientY); if (!w) return;
    e.stopPropagation(); e.preventDefault();
    if (T.openAt) T.openAt(w.word, {left: w.rect.left, right: w.rect.right, top: w.rect.top, bottom: w.rect.bottom, width: w.rect.width});
    else if (T.open) T.open(w.word);
  }

  // ---------------------------------------------------------------- Click handler
  function onClick(e) {
    // Ring button click in Today Bar
    const ringBtn = e.target.closest('.sbsr-ring-btn');
    if (ringBtn) {
      const sid = ringBtn.dataset.sid;
      const subj = (S.subjects || []).find(s => s.id === sid);
      if (subj) openSubjectModal(subj);
      return;
    }

    const b = e.target.closest('[data-a]');
    if (!b || !S.el || !S.el.contains(b)) return;
    const a = b.dataset.a, sc = S.list[S.i];
    if (a === 'close') close();
    else if (a === 'next') go(S.i + 1);
    else if (a === 'prev') go(S.i - 1);
    else if (a === 'switch-subj' || a === 'next-subj') {
      const sid = b.dataset.sid;
      switchSubject(sid);
    }
    else if (a === 'restart') {
      const first = S.list.findIndex(item => !S.done[S.fullList.indexOf(item)]);
      S.i = first < 0 ? 0 : first;
      paint();
    }
    else if (a === 'tr') { S.tr = S.tr === b.dataset.v ? '' : b.dataset.v; try { localStorage.setItem('sbsr:tr', S.tr); } catch (er) {} paint(); }
    else if (a === 'toggle-wb') {
      S.wbOpen = !S.wbOpen;
      if (S.wbOpen && sc) {
        const clsId = S.o.plan ? S.o.plan.classId : ('cls' + S.o.classNum);
        loadSubjectWords(clsId, sc.x.k.s).then(() => paint());
      }
      paint();
    }
    else if (a === 'unlock') { if (window.SBAccess) window.SBAccess.paywall('chapter', {cls: S.o.plan.classId, subject: sc.x.k.s}); }
    else if (a === 'book') { const k = sc.x.k; close(); if (S.o.onOpenBook) S.o.onOpenBook(k); }
    else if (a === 'pick' && sc && sc.type === 'q' && !S.ans[S.i]) {
      const v = +b.dataset.v, it = sc.it, i = S.i;
      spend(it, () => { S.ans[i] = {v, ok: v === it.a}; if (window.SBStudyLog) window.SBStudyLog.answer(v === it.a); complete(i); paint(); });
    } else if (a === 'check' && sc && !S.ans[S.i]) {
      const inp = S.el.querySelector('.sbsr-in'), val = inp ? inp.value : '', it = sc.it, i = S.i;
      if (!val.trim()) { if (inp) inp.focus(); return; }
      const ok = norm(val) === norm(it.a) || (norm(it.a).split(' ').length > 1 && norm(it.a).indexOf(norm(val)) >= 0 && norm(val).length >= 3);
      spend(it, () => { S.ans[i] = {v: val, ok}; complete(i); paint(); });
    } else if (a === 'reveal' && sc) { S.ans[S.i] = {v: '', ok: false}; complete(S.i); paint(); }
    else if (a === 'show' && sc) { S.ans[S.i] = {shown: true}; paint(); }
    else if (a === 'self' && sc) { const i = S.i, ok = b.dataset.v === '1'; spend(sc.it, () => { S.ans[i] = {shown: true, self: ok, ok}; complete(i); paint(); }); }
  }

  function onKey(e) {
    if (!S.el) return;
    if (e.key === 'Escape') {
      const m = document.getElementById('sbsrSubjModal');
      if (m) { m.remove(); return; }
      e.preventDefault(); close(); return;
    }
    if (/^(INPUT|TEXTAREA)$/.test(e.target.tagName)) {
      if (e.key === 'Enter' && e.target.classList.contains('sbsr-in')) {
        e.preventDefault(); const c = S.el.querySelector('[data-a="check"]'); if (c) c.click();
      }
      return;
    }
    if (e.key === 'ArrowRight') { e.preventDefault(); go(S.i + 1); }
    else if (e.key === 'ArrowLeft') { e.preventDefault(); go(S.i - 1); }
  }

  function close() {
    if (!S.el) return;
    clearInterval(S.timer);
    document.removeEventListener('keydown', onKey, true);
    const m = document.getElementById('sbsrSubjModal');
    if (m) m.remove();
    S.el.remove(); S.el = null;
    try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', 'show'); } catch (e) { /* not in the app */ }
    document.body.classList.remove('sbsr-lock');
    document.querySelectorAll('.ut-root.ut-show').forEach(c => c.classList.remove('ut-show'));
    const cb = S.o && S.o.onClose; if (cb) cb();
  }

  // 2026-11-22: the head (close, subject circles, time, progress) sits over the top of the page and slides away after ~10px of
  // scrolling down; ~10px back up brings it again. The page keeps the head's height as its top padding, so nothing is under it at the top.
  function hideOnScroll(main, hdr) {
    if (!main || !hdr) return;
    const fit = () => { if (hdr.isConnected) main.style.paddingTop = (hdr.offsetHeight + 4) + 'px'; };
    fit();
    if (window.ResizeObserver) new ResizeObserver(fit).observe(hdr);
    let last = main.scrollTop, acc = 0, hidden = false;
    const set = h => { hidden = h; hdr.classList.toggle('sbsr-hid', h); try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', h ? 'hide' : 'show'); } catch (e) { /* not in the app */ } };   // the app hides its own Back bar too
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

  // ---------------------------------------------------------------- Open Start Study
  async function open(o) {
    addCss();
    if (S.el) close();
    Object.assign(S, {
      o, fullList: [], list: [], i: 0, ans: {}, done: {}, perTask: new Map(), secs: 0, painted: -1,
      subjects: o.subjects || [], activeSubjId: null
    });

    // Determine initial active subject
    if (S.subjects.length > 0) {
      let saved = null;
      try {
        const raw = localStorage.getItem('sbsr:resume:' + o.plan.id + ':' + o.todayDate);
        if (raw) saved = JSON.parse(raw);
      } catch (e) {}

      if (saved && saved.subjId && S.subjects.some(s => s.id === saved.subjId)) {
        S.activeSubjId = saved.subjId;
      } else {
        const firstUnfinished = S.subjects.find(s => s.doneItems < s.totalItems);
        S.activeSubjId = firstUnfinished ? firstUnfinished.id : S.subjects[0].id;
      }
    }

    const el = document.createElement('div');
    el.id = 'sbsr';
    el.setAttribute('role', 'dialog');
    el.setAttribute('aria-modal', 'true');
    el.setAttribute('aria-label', 'Start study');

    el.innerHTML = `<div class="sbsr-sheet">
      <div class="sbsr-hdr" data-no-translate>
        <div class="sbsr-top">
          <button type="button" class="sbsr-x" data-a="close" aria-label="Close" title="${esc(o.plan.name)}">×</button>
          ${renderTodayBar()}
          <span class="sbsr-time" title="Time studied"><b>00:00:00</b></span>
        </div>
        <div class="sbsr-prog" title="Today's target done"><div><i style="width:0"></i></div><span>…</span></div>
      </div>
      <div class="sbsr-main"><div class="sbsr-empty"><div>📚</div><b>Getting today's work from your books…</b></div></div>
      <div class="sbsr-foot" data-no-translate></div>
    </div>`;

    document.body.appendChild(el);
    document.body.classList.add('sbsr-lock');
    el.addEventListener('click', onClick);
    el.addEventListener('click', onWordTap, true);
    document.addEventListener('keydown', onKey, true);
    S.el = el;
    hideOnScroll(el.querySelector('.sbsr-main'), el.querySelector('.sbsr-hdr'));

    S.timer = setInterval(() => {
      if (!S.el || document.hidden) return;
      S.secs++;
      const t = S.el.querySelector('.sbsr-time b');
      if (t) t.textContent = pad(Math.floor(S.secs / 3600)) + ':' + pad(Math.floor(S.secs / 60) % 60) + ':' + pad(S.secs % 60);
    }, 1000);

    try { S.fullList = await build(o); } catch (e) { S.fullList = []; }
    if (!S.el) return;

    if (!S.fullList.length) {
      el.querySelector('.sbsr-main').innerHTML = '<div class="sbsr-empty"><div>🎉</div><b>Nothing left to study for today</b><p>Every task for today is done. Mubarak!</p><button type="button" class="sbsr-btn" data-a="close">Back to my plan</button></div>';
      return;
    }

    filterActiveScreens();
    paint();
  }

  const CSS = `
#sbsr{position:fixed;inset:0;z-index:10055;background:rgba(15,23,42,.6);display:flex;justify-content:center;align-items:stretch;color:#0f172a;-webkit-tap-highlight-color:transparent}
#sbsr *{box-sizing:border-box}
.sbsr-sheet{position:relative;width:min(820px,100%);background:linear-gradient(180deg,#eef5ff,#f6f9ff);display:flex;flex-direction:column;min-height:0}
@media (min-width:860px){#sbsr{align-items:center;padding:2vh 0}.sbsr-sheet{height:96%;border-radius:22px;overflow:hidden}}
.sbsr-hdr{position:absolute;top:0;left:0;right:0;z-index:12;background:#fff;border-bottom:1px solid #e2e8f0;box-shadow:0 2px 8px rgba(15,23,42,.05);transition:transform .25s ease}
.sbsr-hdr.sbsr-hid{transform:translateY(calc(-100% - 4px))}
.sbsr-top{display:flex;align-items:center;gap:.4rem;padding:.3rem .5rem .1rem}
.sbsr-top .sbsr-bar-wrap{flex:1;min-width:0;background:none;border:0;box-shadow:none;padding:0;position:static}
.sbsr-time{flex:none;display:inline-flex;align-items:center;background:#fff;border:1.5px solid #fecaca;border-radius:99px;padding:.1rem .45rem;font-size:.72rem;font-weight:800;font-variant-numeric:tabular-nums;color:#334155}
.sbsr-ttl{flex:1;min-width:0;background:#fff;border-radius:14px;padding:.3rem .7rem;box-shadow:0 2px 8px rgba(0,0,0,.06)}.sbsr-ttl b{display:block;font-size:.95rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.sbsr-ttl span{display:block;font-size:.74rem;color:#64748b}
.sbsr-x{flex:none;border:0;background:#1d4ed8;color:#fff;border-radius:50%;width:34px;height:34px;font-size:1.3rem;line-height:1;cursor:pointer}

/* Today Target Bar */
.sbsr-bar-wrap{background:#fff;border-bottom:1px solid #e2e8f0;padding:6px 10px;position:sticky;top:0;z-index:10;box-shadow:0 2px 6px rgba(0,0,0,.03)}
.sbsr-bar{display:flex;align-items:center;gap:8px;overflow-x:auto;scrollbar-width:none;-webkit-overflow-scrolling:touch;padding:2px 4px}
.sbsr-bar::-webkit-scrollbar{display:none}
.sbsr-bar>:first-child{margin-left:auto}.sbsr-bar>:last-child{margin-right:auto}
.sbsr-ring-btn{position:relative;display:block;background:none;border:0;padding:0 0 6px;cursor:pointer;flex:none}
.sbsr-ring-box{position:relative;width:46px;height:46px;border-radius:50%;background:#fff;transition:transform .15s}
.sbsr-ring-btn:hover .sbsr-ring-box{transform:scale(1.05)}
.sbsr-ring-btn.active .sbsr-ring-box{background:#eff6ff;box-shadow:0 2px 8px rgba(37,99,235,.25)}
.sbsr-ring-svg{width:46px;height:46px;transform:rotate(-90deg)}
.sbsr-ring-bg{stroke:#e2e8f0;stroke-width:3.5;fill:none}
.sbsr-ring-fg{stroke:#2563eb;stroke-width:3.5;fill:none;stroke-linecap:round;transition:stroke-dashoffset .4s ease}
.sbsr-ring-lbl{position:absolute;inset:4px;display:flex;flex-direction:column;align-items:center;justify-content:center;line-height:1.05;font-weight:800;font-size:.7rem;color:#1e293b;pointer-events:none}
.sbsr-ring-lbl b{font-size:11px;font-weight:900;max-width:36px;overflow:hidden;white-space:nowrap}.sbsr-ring-lbl i{font-style:normal;font-size:9px;font-weight:800;color:#64748b}
.sbsr-dot-active{position:absolute;left:50%;bottom:0;width:5px;height:5px;margin-left:-2.5px;border-radius:50%;background:#16a34a;box-shadow:0 0 5px #16a34a;visibility:hidden}
.sbsr-ring-btn.active .sbsr-dot-active{visibility:visible}
.sbsr-ring-btn.active .sbsr-ring-lbl{color:#1d4ed8;font-weight:900}

/* Subject Target Modal */
.sbsr-modal-backdrop{position:fixed;inset:0;background:rgba(15,23,42,.65);backdrop-filter:blur(4px);z-index:10090;display:flex;align-items:center;justify-content:center;padding:16px}
.sbsr-modal{background:#fff;border-radius:20px;max-width:440px;width:100%;box-shadow:0 20px 40px -10px rgba(0,0,0,.35);overflow:hidden;animation:sbsrPop .2s ease-out}
@keyframes sbsrPop{from{transform:scale(.95);opacity:0}to{transform:scale(1);opacity:1}}
.sbsr-m-head{padding:16px 20px;background:linear-gradient(135deg,#1e3a8a,#2563eb);color:#fff;display:flex;justify-content:space-between;align-items:center}
.sbsr-m-head h3{margin:2px 0 0;font-size:1.15rem;font-weight:800}
.sbsr-m-close{background:rgba(255,255,255,.2);border:0;color:#fff;border-radius:50%;width:32px;height:32px;font-size:1.2rem;cursor:pointer}
.sbsr-m-body{padding:20px;display:flex;flex-direction:column;gap:14px}
.sbsr-m-prog{display:flex;align-items:center;gap:16px;background:#f8fafc;border:1px solid #e2e8f0;padding:14px 18px;border-radius:16px}
.sbsr-m-cats{display:flex;flex-direction:column;gap:6px}
.sbsr-m-cat{display:flex;justify-content:space-between;font-size:.85rem;color:#334155;padding:6px 0;border-bottom:1px solid #f1f5f9}
.sbsr-m-cat b{font-weight:700}
.sbsr-m-action{padding:16px 20px;background:#f8fafc;border-top:1px solid #e2e8f0;display:flex;gap:10px}
.sbsr-m-btn-go{flex:1;background:linear-gradient(180deg,#2563eb,#1d4ed8);color:#fff;border:0;border-radius:14px;min-height:48px;font-weight:800;font-size:.95rem;cursor:pointer;box-shadow:0 4px 12px rgba(37,99,235,.25)}

/* Celebration Screen */
.sbsr-celeb{text-align:center;padding:2.5rem 1.5rem;background:#fff;border-radius:22px;position:relative;overflow:hidden;box-shadow:0 10px 28px -14px rgba(15,23,42,.2)}
.sbsr-celeb-icon{font-size:4rem;margin-bottom:.5rem;animation:sbsrBounceIn .6s cubic-bezier(.175,.885,.32,1.275)}
@keyframes sbsrBounceIn{0%{transform:scale(0)}60%{transform:scale(1.2)}100%{transform:scale(1)}}
.sbsr-celeb h2{font-size:1.55rem;font-weight:800;color:#0f172a;margin:0 0 .5rem}
.sbsr-celeb p{font-size:.92rem;color:#475569;margin:0 0 1.5rem}
.sbsr-celeb-stats{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:16px;padding:14px;margin-bottom:1.5rem}
.sbsr-c-stat{display:flex;flex-direction:column;gap:2px}
.sbsr-c-stat span{font-size:.72rem;color:#64748b;font-weight:700;text-transform:uppercase}
.sbsr-c-stat b{font-size:1.2rem;font-weight:800;color:#0f172a}
.sbsr-btn-next-subj{width:100%;background:linear-gradient(180deg,#16a34a,#15803d);color:#fff;border:0;border-radius:16px;min-height:52px;font-weight:800;font-size:1.05rem;cursor:pointer;box-shadow:0 4px 14px rgba(22,163,74,.35);margin-bottom:.8rem}

/* Grand Completion Screen */
.sbsr-grand{text-align:center;padding:2.8rem 1.5rem;background:linear-gradient(180deg,#ffffff,#f0fdf4);border-radius:24px;border:2px solid #86efac;box-shadow:0 20px 40px -10px rgba(16,185,129,.15);position:relative;overflow:hidden}
.sbsr-trophy{font-size:4.6rem;margin-bottom:.4rem;animation:sbsrTrophyBounce 1s infinite alternate ease-in-out}
@keyframes sbsrTrophyBounce{from{transform:translateY(0)}to{transform:translateY(-8px)}}
.sbsr-grand h1{font-size:1.8rem;font-weight:900;color:#065f46;margin:0 0 .4rem}
.sbsr-grand p{font-size:.95rem;color:#047857;margin:0 0 1.5rem}
.sbsr-grand-rings{display:flex;justify-content:center;gap:12px;margin-bottom:1.8rem;flex-wrap:wrap}
.sbsr-grand-stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(110px,1fr));gap:10px;background:#fff;border:1px solid #bbf7d0;border-radius:18px;padding:16px;margin-bottom:1.8rem}

/* Sheet & Content styling */
.sbsr-prog{display:flex;align-items:center;gap:.4rem;padding:.1rem .7rem .3rem;font-size:.68rem;font-weight:800;color:#475569}.sbsr-prog div{flex:1;height:4px;border-radius:99px;background:#dbeafe;overflow:hidden}.sbsr-prog i{display:block;height:100%;background:linear-gradient(90deg,#2563eb,#22c55e);transition:width .3s}
.sbsr-main{flex:1;min-height:0;overflow:auto;overflow-x:hidden;-webkit-overflow-scrolling:touch;padding:96px .7rem 1rem}
.sbsr-card{background:#fff;border:2px solid var(--k2);border-radius:20px;overflow:hidden;box-shadow:0 10px 28px -14px rgba(15,23,42,.35)}.sbsr-anim{animation:sbsrIn .25s ease}
@keyframes sbsrIn{from{transform:translateX(16px);opacity:0}}
.sbsr-band{display:flex;align-items:center;gap:.5rem;padding:.6rem .7rem;background:linear-gradient(90deg,var(--k1) 0%,var(--k2) 58%,var(--ks) 58.2%);color:#fff}
.sbsr-kic{display:inline-flex;align-items:center;justify-content:center;width:2.1rem;height:2.1rem;border-radius:10px;background:rgba(255,255,255,.25);font-size:1.1rem;flex:none}
.sbsr-band h3{margin:0;font-size:1.05rem;flex:1;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.sbsr-pos{color:#0f172a;font-weight:800;font-size:.92rem;white-space:nowrap}
.sbsr-arr{flex:none;width:40px;height:40px;border-radius:50%;border:2px solid var(--k2);background:#fff;color:var(--k1);font-size:1.5rem;line-height:1;cursor:pointer;font-weight:800}.sbsr-arr:disabled{opacity:.4}
.sbsr-in{padding:.8rem .9rem 1rem;background:var(--ks)}
.sbsr-ref{display:flex;gap:.35rem;flex-wrap:wrap;margin-bottom:.55rem}
.sbsr-chip{display:inline-flex;align-items:center;gap:.25rem;white-space:normal!important;background:#fff;border:1px solid #e2e8f0;border-radius:99px;padding:.2rem .6rem;font-size:.78rem;font-weight:700;color:#334155;max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.sbsr-book{background:#fef3c7;border-color:#fde68a;color:#92400e}.sbsr-page{background:#e0f2fe;border-color:#bae6fd;color:#075985}.sbsr-when{background:#ede9fe;border-color:#ddd6fe;color:#5b21b6}
.sbsr-tr{display:flex;gap:.35rem;flex-wrap:wrap;align-items:center;margin-bottom:.6rem}
.sbsr-trb{border:2px solid #fed7aa;background:#fff;color:#9a3412;border-radius:99px;padding:.25rem .75rem;font-weight:700;font-size:.88rem;font-family:inherit;cursor:pointer}.sbsr-trb.on{background:#ea580c;border-color:#ea580c;color:#fff}
.sbsr-tip{font-size:.74rem;color:#64748b;margin-left:auto}
.sbsr-pt{margin:.1rem 0 .5rem;font-size:1.15rem}.sbsr-pt small{display:block;font-weight:600;color:#475569;font-size:.9rem}
.sbsr-text{background:#fff;border-radius:14px;padding:.7rem .8rem;line-height:1.65;overflow-wrap:anywhere}
.sbsr-read{padding:.6rem .7rem}
.sbsr-topic{margin:0 0 .2rem;font-size:.78rem;color:#0369a1;font-weight:700}.sbsr-instr{margin:0 0 .3rem;font-size:.9rem;color:#475569}
.sbsr-q{font-size:1.12rem;font-weight:650}
.sbsr-qtr{margin-top:.45rem;padding:.45rem .6rem;border-radius:10px;background:#fff7ed;border:1px dashed #fdba74;font-size:1rem;line-height:1.9}
.sbsr-opts{display:grid;gap:.5rem;margin-top:.7rem}.sbsr-tf{grid-template-columns:1fr 1fr}
.sbsr-opt{display:flex;gap:.6rem;align-items:center;text-align:start;width:100%;font:inherit;font-size:1rem;line-height:1.45;padding:.7rem .8rem;border:2px solid #e2e8f0;border-radius:16px;background:#fff;color:#0f172a;cursor:pointer;min-height:52px;box-shadow:0 2px 6px rgba(0,0,0,.04)}
.sbsr-opt b{flex:none;width:1.9rem;height:1.9rem;border-radius:50%;background:#fee2e2;color:#b91c1c;display:inline-flex;align-items:center;justify-content:center;font-size:.9rem}
.sbsr-opt:hover:not([disabled]){border-color:var(--k2)}.sbsr-opt[disabled]{cursor:default}
.sbsr-opt.right{border-color:#16a34a;background:#dcfce7}.sbsr-opt.right b{background:#16a34a;color:#fff}.sbsr-opt.wrong{border-color:#dc2626;background:#fee2e2}.sbsr-opt.wrong b{background:#dc2626;color:#fff}
.sbsr-fb{margin-top:.7rem;padding:.65rem .8rem;border-radius:14px;line-height:1.6}.sbsr-fb.ok{background:#dcfce7;color:#14532d}.sbsr-fb.no{background:#fee2e2;color:#7f1d1d}.sbsr-fb small{display:block;margin-top:.3rem;opacity:.85}
.sbsr-fill{display:flex;gap:.5rem;margin-top:.7rem}.sbsr-in{flex:1;min-width:0;font:inherit;font-size:1.05rem;padding:.6rem .7rem;border:2px solid #c4b5fd;border-radius:12px;background:#fff}
.sbsr-ta{width:100%;min-height:80px;font:inherit;padding:.6rem .7rem;border:2px solid #cbd5e1;border-radius:12px;resize:vertical;margin:.7rem 0 .5rem;background:#fff}
.sbsr-ans{margin-top:.7rem;padding:.7rem .8rem;border-radius:14px;background:#fff;border:1px solid #e2e8f0;line-height:1.7;overflow-wrap:anywhere}.sbsr-ans b{color:#075985}
.sbsr-note{font-size:.86rem;color:#64748b;line-height:1.5;margin:.4rem 0}
.sbsr-row{display:flex;gap:.5rem;flex-wrap:wrap;margin-top:.7rem}
.sbsr-btn{font:inherit;font-weight:800;font-size:.98rem;padding:.65rem 1.1rem;border-radius:14px;border:2px solid #1d4ed8;background:#1d4ed8;color:#fff;cursor:pointer;min-height:46px}
.sbsr-btn.alt{background:#fff;color:#1d4ed8}.sbsr-btn.good{background:#15803d;border-color:#15803d;flex:1}.sbsr-btn.bad{background:#fff;color:#b91c1c;border-color:#b91c1c;flex:1}.sbsr-wide{width:100%}
.sbsr-link{background:none;border:0;font:inherit;font-size:.86rem;color:#475569;text-decoration:underline;cursor:pointer;padding:.5rem .2rem}
.sbsr-empty,.sbsr-end{text-align:center;padding:1.6rem 1rem;background:#fff;border-radius:16px}.sbsr-empty div,.sbsr-end>div{font-size:2.6rem}.sbsr-empty b{display:block;font-size:1.05rem;margin:.3rem 0}.sbsr-empty p,.sbsr-end p{color:#475569;line-height:1.55}
.sbsr-end h2{margin:.2rem 0}.sbsr-end .sbsr-row{justify-content:center}
.sbsr-foot{display:flex;gap:.6rem;padding:.6rem .8rem calc(.6rem + env(safe-area-inset-bottom,0px));background:#fff;border-top:1px solid #e2e8f0}
.sbsr-back{flex:none;border:2px solid #cbd5e1;background:#fff;border-radius:14px;padding:0 1rem;font-weight:800;font-size:.95rem;font-family:inherit;color:#334155;cursor:pointer;min-height:52px}.sbsr-back:disabled{opacity:.4}
.sbsr-nextbig{flex:1;border:0;border-radius:14px;min-height:52px;font-weight:800;font-size:1.08rem;font-family:inherit;color:#fff;background:linear-gradient(180deg,#2563eb,#1d4ed8);cursor:pointer;box-shadow:inset 0 -3px 0 rgba(0,0,0,.2)}
body.sbsr-lock{overflow:hidden}body.sbsr-lock .ut-root,body.sbsr-lock #m6-word{z-index:10090!important}html.sbapp body.sbsr-lock .ut-root.ut-card.ut-show{display:flex!important}
.sbsr-wb-toggle-btn{display:inline-flex;align-items:center;gap:.3rem;border:1.5px solid #7c3aed;background:#f5f3ff;color:#6d28d9;border-radius:99px;padding:.2rem .75rem;font-weight:700;font-size:.82rem;cursor:pointer;transition:all .15s}
.sbsr-wb-toggle-btn:hover,.sbsr-wb-toggle-btn.on{background:#7c3aed;border-color:#7c3aed;color:#fff}
.sbsr-wb-table-box{margin:.6rem 0;background:#fff;border:1.5px solid #cbd5e1;border-radius:14px;box-shadow:0 6px 20px -8px rgba(15,23,42,.15);overflow:hidden;animation:sbsrWbIn .25s ease}
@keyframes sbsrWbIn{from{opacity:0;transform:translateY(-8px)}to{opacity:1;transform:translateY(0)}}
.sbsr-wb-h{display:flex;align-items:center;justify-content:space-between;padding:.55rem .85rem;background:#f8fafc;border-bottom:1px solid #e2e8f0;flex-wrap:wrap;gap:.4rem}
.sbsr-wb-h b{font-size:.9rem;color:#0f172a;display:flex;align-items:center;gap:.35rem}
.sbsr-wb-close{border:0;background:#e2e8f0;border-radius:50%;width:26px;height:26px;font-size:1.1rem;line-height:1;cursor:pointer;color:#475569;display:flex;align-items:center;justify-content:center}
.sbsr-wb-filter-row{padding:.4rem .85rem;background:#fff;border-bottom:1px solid #f1f5f9}
.sbsr-wb-filter-row input{width:100%;max-width:360px;padding:.35rem .65rem;font-size:.82rem;border:1px solid #cbd5e1;border-radius:8px;font-family:inherit;box-sizing:border-box}
.sbsr-wb-scroll{max-height:260px;overflow-y:auto;-webkit-overflow-scrolling:touch}
.sbsr-wb-table{width:100%;border-collapse:collapse;font-size:.82rem;text-align:start}
.sbsr-wb-table th{background:#f1f5f9;color:#334155;font-weight:700;padding:.45rem .65rem;border-bottom:1.5px solid #cbd5e1;position:sticky;top:0;z-index:2}
.sbsr-wb-table td{padding:.45rem .65rem;border-bottom:1px solid #e2e8f0;color:#0f172a;vertical-align:middle}
.sbsr-wb-table tr:hover{background:#f8fafc}
.sbsr-wb-ur{font-family:'Noto Nastaliq Urdu',serif;direction:rtl;text-align:right;font-size:.95rem;color:#15803d}
.sbsr-wb-ex{color:#475569;font-style:italic;font-size:.78rem}
@media (max-width:520px){.sbsr-band h3{font-size:.95rem}.sbsr-arr{width:36px;height:36px}.sbsr-in{padding:.65rem .6rem .9rem}.sbsr-tip{margin-left:0;width:100%}.sbsr-ttl span{display:none}}
@media print{#sbsr{display:none}}`;

  function addCss() {
    if (document.getElementById('sbsr-css')) return;
    const s = document.createElement('style');
    s.id = 'sbsr-css';
    s.textContent = CSS;
    document.head.appendChild(s);
  }

  window.SBStudyRun = {open, close, state: S, filterWb};
})();
