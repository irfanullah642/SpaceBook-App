/* sb_fill_boxes.js - tap an empty box, pick the right answer, the box fills.
 * Finds, in the open book page, the empty boxes whose answer can be worked out from what is printed around them, and makes each one tappable:
 *   1. figures (inline <svg>) whose aria-label lists their boxes ("Number boxes: 0, blank, blank, 3 ...", "Number cards: ...", "Number train: ...",
 *      "Forward hops: ..."): the answers come from the arithmetic sequence the printed numbers (or letters) lie on;
 *   2. tables whose cells are printed as ___ (Classes 2-5 sequences, ordinals, alphabet, number <-> Roman): the same sequence rule per row, a
 *      Number <-> Roman column rule, and, where js/fills_data.js (SB_FILLS, the "Fill the table" feature) holds the table's answers, those.
 * A box is offered only when ONE answer follows from the data (at least two printed neighbours on a single line, all of them consistent); anything
 * else is left alone, so a wrong "correct" answer can never be shown.
 * Tap -> bottom sheet "Which number goes here?" with 4 big buttons (the answer and 3 neighbours-based distractors). Right: sound, +1 coin through
 * SBRewards.step (the project's reward rules: +1 per box the first time, +5 when the chart is finished), the number is written into the box,
 * the box turns green and is locked, and the progress is kept in localStorage (sb_fillboxes_v1) so it is there after a reload. Wrong: shake and
 * "Try again", the sheet stays open, nothing is lost. When every box is filled: "Well done!" and the page's "I did it!" star is pressed.
 * Modal text in English, Urdu and Pashto (the book's medium, js/sb_medium.js). Works the same in the Android app's page. */
(function () {
  'use strict';
  if (window.SBFillBoxes) return;
  const STORE = 'sb_fillboxes_v1';
  const T = {
    num: {en: 'Which number goes here?', ur: 'یہاں کون سا نمبر آئے گا؟', ps: 'دلته کوم عدد راځي؟'},
    let: {en: 'Which letter goes here?', ur: 'یہاں کون سا حرف آئے گا؟', ps: 'دلته کوم توری راځي؟'},
    ord: {en: 'Which one goes here?', ur: 'یہاں کون سا آئے گا؟', ps: 'دلته کوم راځي؟'},
    close: {en: 'Close', ur: 'بند کریں', ps: 'بند کړئ'},
    again: {en: 'Try again', ur: 'دوبارہ کوشش کریں', ps: 'بیا هڅه وکړئ'},
    good: {en: 'Correct!', ur: 'درست!', ps: 'سمه ده!'},
    well: {en: 'Well done!', ur: 'شاباش!', ps: 'شاباش!'},
    tap: {en: 'Tap an empty box to fill it', ur: 'خالی خانے پر ٹیپ کریں', ps: 'په تش خانه ټیپ وکړئ'},
    empty: {en: 'Empty box', ur: 'خالی خانہ', ps: 'تش خانه'}
  };
  const lang = () => { try { const m = window.SBMedium && window.SBMedium.mediumNow(); return m === 'ur' || m === 'ps' ? m : 'en'; } catch (e) { return 'en'; } };
  const tr = k => (T[k] || {})[lang()] || T[k].en;

  // ---------------------------------------------------------------- storage
  function load() { try { return JSON.parse(localStorage.getItem(STORE) || '{}') || {}; } catch (e) { return {}; } }
  function save(db) { try { localStorage.setItem(STORE, JSON.stringify(db)); } catch (e) { /* storage unavailable */ } }
  function hash(s) { let h = 5381; for (let i = 0; i < s.length; i++) h = ((h << 5) + h + s.charCodeAt(i)) >>> 0; return h.toString(16).padStart(8, '0'); }

  // ---------------------------------------------------------------- sequence rules (pure; tested without a DOM)
  const ROM = [['M', 1000], ['CM', 900], ['D', 500], ['CD', 400], ['C', 100], ['XC', 90], ['L', 50], ['XL', 40], ['X', 10], ['IX', 9], ['V', 5], ['IV', 4], ['I', 1]];
  const toRoman = n => { let s = ''; ROM.forEach(([r, v]) => { while (n >= v) { s += r; n -= v; } }); return s; };
  const fromRoman = s => { if (!/^[IVXLCDM]+$/.test(s)) return null; let n = 0, i = 0; ROM.forEach(([r, v]) => { while (s.startsWith(r, i)) { n += v; i += r.length; } }); return i === s.length && toRoman(n) === s ? n : null; };
  const ordSuffix = n => { const m = n % 100; if (m >= 11 && m <= 13) return 'th'; return ({1: 'st', 2: 'nd', 3: 'rd'})[n % 10] || 'th'; };
  // kinds: n = whole number, o = ordinal (1st), l = letter, r = Roman numeral. v = the numeric value, f(v) = how it is written
  function parse(tok) {
    tok = String(tok).trim();
    let m;
    if (/^\d{1,4}$/.test(tok)) return {k: 'n', v: +tok};
    if ((m = /^(\d{1,3})(st|nd|rd|th)$/.exec(tok)) && ordSuffix(+m[1]) === m[2]) return {k: 'o', v: +m[1]};
    if (/^[A-Za-z]$/.test(tok)) { const up = tok === tok.toUpperCase(); return {k: up ? 'lU' : 'lL', v: tok.toUpperCase().charCodeAt(0) - 64}; }
    const r = fromRoman(tok); if (r && tok.length > 0) return {k: 'r', v: r};
    return null;
  }
  function write(k, v) {
    if (k === 'n') return String(v);
    if (k === 'o') return v + ordSuffix(v);
    if (k === 'lU') return String.fromCharCode(64 + v);
    if (k === 'lL') return String.fromCharCode(96 + v);
    if (k === 'r') return toRoman(v);
    return null;
  }
  const lim = k => (k === 'lU' || k === 'lL') ? [1, 26] : [k === 'n' ? 0 : 1, k === 'r' ? 3999 : 999];
  /* toks: array of strings, '' for a blank. Returns {kind, ans: {index: text}, known: [text...]} or null when no single line fits. */
  function solve(toks) {
    const known = [];
    let kind = null;
    for (let i = 0; i < toks.length; i++) {
      if (toks[i] === '') continue;
      const p = parse(toks[i]); if (!p) return null;
      // "I" is both a Roman numeral and a letter, "C" ...: a row of letters stays letters, a row with a longer Roman numeral is Roman
      known.push({i, p, t: toks[i]});
    }
    if (known.length < 2) return null;
    const kinds = new Set(known.map(x => x.p.k));
    if (kinds.size > 1) {
      if (kinds.has('r') && [...kinds].every(k => k === 'r' || k === 'lU')) known.forEach(x => { x.p = {k: 'r', v: fromRoman(x.t)}; });
      else return null;
    }
    kind = known[0].p.k;
    // single letters I, V, X, L, C, D, M that are also Roman: all of them being one-letter tokens and consecutive in the alphabet means letters
    if (kind === 'r' && known.every(x => x.t.length === 1) && known.every(x => /^[A-Za-z]$/.test(x.t))) {
      const l = known.map(x => ({i: x.i, v: x.t.charCodeAt(0) - 64}));
      const dl = (l[1].v - l[0].v) / (l[1].i - l[0].i);
      if (Math.abs(dl) === 1 && l.every(x => x.v - l[0].v === dl * (x.i - l[0].i))) { known.forEach(x => { x.p = {k: 'lU', v: x.t.charCodeAt(0) - 64}; }); kind = 'lU'; }
    }
    const a = known[0], b = known[1];
    const d = (b.p.v - a.p.v) / (b.i - a.i);
    if (!Number.isInteger(d) || d === 0) return null;
    if (!known.every(x => x.p.v === a.p.v + d * (x.i - a.i))) return null;
    if (kind === 'lU' || kind === 'lL') { if (Math.abs(d) !== 1) return null; }
    if (kind === 'r' && Math.abs(d) > 100) return null;
    // a Roman row: every printed value must be written the way the numeral is (checked by parse); the written form of a letter keeps its case
    const [lo, hi] = lim(kind);
    const ans = {};
    for (let i = 0; i < toks.length; i++) {
      if (toks[i] !== '') continue;
      const v = a.p.v + d * (i - a.i);
      if (v < lo || v > hi) return null;
      ans[i] = write(kind, v);
    }
    return {kind, step: d, ans, known: known.map(x => x.p.v), lo, hi};
  }
  /* four answer buttons: the answer and three others (neighbours +-step, +-1, +-2 ...), no duplicates, inside the range */
  function options(kind, v, info, rnd) {
    const [lo0, hi0] = lim(kind);
    let lo = lo0, hi = hi0;
    if (kind === 'n' || kind === 'o') { const all = info.known.concat(v); lo = Math.max(lo0, Math.min(...all) - 0); hi = Math.min(hi0, Math.max(...all)); if (hi - lo < 4) hi = Math.min(hi0, lo + 6); }
    const step = Math.abs(info.step) || 1;
    const pool = [];
    [step, 1, 2, step * 2, 3, 10, 5].forEach(x => { pool.push(v + x, v - x); });
    const set = [v];
    const take = c => { if (c >= lo && c <= hi && !set.includes(c) && set.length < 4) set.push(c); };
    pool.forEach(take);
    for (let x = 1; set.length < 4 && x < 60; x++) { take(v + x); take(v - x); }
    for (let x = 1; set.length < 4 && x < 60; x++) { const c = v + x; if (c >= lo0 && c <= hi0 && !set.includes(c)) set.push(c); }
    for (let x = 1; set.length < 4 && x < 60; x++) { const c = v - x; if (c >= lo0 && c <= hi0 && !set.includes(c)) set.push(c); }
    const out = set.map(x => write(kind, x));
    // shuffle (Fisher-Yates)
    for (let i = out.length - 1; i > 0; i--) { const j = Math.floor(rnd() * (i + 1)); [out[i], out[j]] = [out[j], out[i]]; }
    return out;
  }
  function valueOf(kind, text) { const p = parse(text); return p ? p.v : null; }

  // ---------------------------------------------------------------- sound, reward, confetti
  let actx = null;
  function tone(freqs, dur) {
    try {
      if (window.C1A && window.C1A.tone) { window.C1A.tone(freqs, dur); return; }
      const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return;
      actx = actx || new AC(); let t = actx.currentTime;
      freqs.forEach(f => { const o = actx.createOscillator(), g = actx.createGain(); o.type = 'sine'; o.frequency.value = f; g.gain.setValueAtTime(0.0001, t);
        g.gain.exponentialRampToValueAtTime(0.18, t + 0.02); g.gain.exponentialRampToValueAtTime(0.0001, t + dur); o.connect(g); g.connect(actx.destination); o.start(t); o.stop(t + dur + 0.02); t += dur * 0.8; });
    } catch (e) { /* audio is optional */ }
  }
  const sndOk = () => tone([660, 880, 1175], 0.16), sndNo = () => tone([330, 262], 0.2);
  function confetti(x, y) {
    const f = ['⭐', '🎉', '✨', '🌟', '🎈'];
    for (let i = 0; i < 14; i++) {
      const s = document.createElement('span'); s.className = 'sbfb-conf'; s.textContent = f[i % f.length]; s.setAttribute('aria-hidden', 'true');
      s.style.left = x + 'px'; s.style.top = y + 'px'; s.style.setProperty('--dx', (Math.round(Math.random() * 160) - 80) + 'px'); s.style.setProperty('--dy', (-40 - Math.round(Math.random() * 90)) + 'px');
      s.style.animationDelay = Math.round(Math.random() * 150) + 'ms'; document.body.appendChild(s); setTimeout(() => s.remove(), 1500);
    }
  }
  function rewardKey(sig) {
    let st = {}; try { st = state; } catch (e) { /* no app state */ }
    return [st.selectedClass || 'x', st.activeSubject || st.selectedSubject || 'x', 'u' + (st.selectedSubjChapter || 0), 'count', 'fb' + sig, 0]
      .join('|').replace(/[^A-Za-z0-9_.:|-]/g, '').slice(0, 190);
  }
  function reward(sig, title, total, i, x, y) {
    if (!window.SBRewards || !window.SBRewards.step) return;
    try { const p = window.SBRewards.step(rewardKey(sig), title.slice(0, 120), total, i, x, y); if (p && p.catch) p.catch(() => {}); } catch (e) { /* rewards are optional */ }
  }

  // ---------------------------------------------------------------- styles
  const CSS = `
  .sbfb-open{cursor:pointer;stroke:#f59e0b !important;stroke-width:2.2 !important;stroke-dasharray:5 3;fill:#fffbeb !important;transform-box:fill-box;transform-origin:center;animation:sbfb-pulse 2.2s ease-in-out infinite}
  .sbfb-open:hover,.sbfb-open:focus{fill:#fef3c7 !important;outline:none}
  .sbfb-done{fill:#dcfce7 !important;stroke:#16a34a !important;stroke-width:2 !important;stroke-dasharray:none}
  @keyframes sbfb-pulse{0%,100%{transform:scale(1)}50%{transform:scale(1.045)}}
  @media (prefers-reduced-motion:reduce){.sbfb-open{animation:none}}
  td.sbfb-open,td.sbfb-done{position:relative;text-align:center}
  td.sbfb-open{cursor:pointer;min-width:2.6em;min-height:2.4em;border:2px dashed #f59e0b !important;background:#fffbeb !important;color:#b45309;font-weight:700;animation:none}
  td.sbfb-done{background:#dcfce7 !important;color:#14532d !important;font-weight:800;border:2px solid #16a34a !important}
  .sbfb-bar{display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:.4rem;margin:.35rem auto .2rem;font:700 .85rem/1.3 system-ui,sans-serif;color:#92400e}
  .sbfb-chip{padding:.15rem .7rem;border-radius:999px;background:#fef3c7;border:1px solid #f59e0b}
  .sbfb-well{padding:.25rem .9rem;border-radius:999px;background:#16a34a;color:#fff;animation:sbfb-pop .5s}
  @keyframes sbfb-pop{0%{transform:scale(.6);opacity:0}70%{transform:scale(1.12)}100%{transform:scale(1);opacity:1}}
  .sbfb-ov{position:fixed;inset:0;z-index:100000;background:rgba(15,23,42,.5);display:flex;align-items:flex-end;justify-content:center}
  .sbfb-sheet{box-sizing:border-box;width:100%;max-width:460px;background:#fff;border-radius:22px 22px 0 0;padding:1rem 1rem calc(1.1rem + env(safe-area-inset-bottom,0px));box-shadow:0 -8px 30px rgba(0,0,0,.25);font-family:"Comic Sans MS","Segoe UI",system-ui,sans-serif;animation:sbfb-up .22s ease-out}
  @media (min-width:600px){.sbfb-ov{align-items:center}.sbfb-sheet{border-radius:22px}}
  @keyframes sbfb-up{from{transform:translateY(40px);opacity:0}to{transform:none;opacity:1}}
  .sbfb-head{display:flex;align-items:flex-start;gap:.5rem}
  .sbfb-title{flex:1;margin:0;font-size:1.2rem;font-weight:900;color:#0c4a6e}
  .sbfb-x{flex:none;width:48px;height:48px;border:2px solid #cbd5e1;border-radius:50%;background:#fff;font-size:1.3rem;line-height:1;color:#475569;cursor:pointer}
  .sbfb-ctx{display:flex;justify-content:center;align-items:center;gap:.4rem;margin:.5rem 0 .8rem;font-weight:800;color:#334155}
  .sbfb-ctx span{min-width:2.6rem;padding:.35rem .6rem;border-radius:10px;background:#e0f2fe;border:2px solid #38bdf8;text-align:center;font-size:1.2rem}
  .sbfb-ctx span.gap{background:#fef3c7;border:2px dashed #f59e0b;color:#b45309}
  .sbfb-grid{display:grid;grid-template-columns:1fr 1fr;gap:.7rem}
  .sbfb-opt{min-height:64px;border:3px solid #38bdf8;border-radius:16px;background:#f0f9ff;color:#0c4a6e;font:900 1.8rem/1 "Comic Sans MS","Segoe UI",system-ui,sans-serif;cursor:pointer}
  .sbfb-opt:active{background:#bae6fd}
  .sbfb-opt.no{border-color:#f87171;background:#fee2e2;color:#991b1b}
  .sbfb-opt.ok{border-color:#16a34a;background:#bbf7d0;color:#14532d}
  .sbfb-opt[disabled]{opacity:.9}
  .sbfb-msg{min-height:1.8rem;margin:.6rem 0 0;text-align:center;font-weight:900;font-size:1.05rem;color:#475569}
  .sbfb-msg.no{color:#b45309}.sbfb-msg.ok{color:#15803d}
  .sbfb-shake{animation:sbfb-shake .4s}
  @keyframes sbfb-shake{0%,100%{transform:translateX(0)}20%{transform:translateX(-9px)}40%{transform:translateX(9px)}60%{transform:translateX(-6px)}80%{transform:translateX(6px)}}
  .sbfb-conf{position:fixed;z-index:100001;pointer-events:none;font-size:1.4rem;animation:sbfb-fly 1.3s ease-out forwards}
  @keyframes sbfb-fly{0%{transform:translate(-50%,-50%) scale(.5);opacity:1}100%{transform:translate(calc(-50% + var(--dx)),calc(-50% + var(--dy))) scale(1.2);opacity:0}}`;
  function addCss() { if (document.getElementById('sbfb-css')) return; const s = document.createElement('style'); s.id = 'sbfb-css'; s.textContent = CSS; document.head.appendChild(s); }

  // ---------------------------------------------------------------- the question sheet
  let sheet = null;
  function closeSheet() { if (sheet) { sheet.ov.remove(); document.removeEventListener('keydown', sheet.key, true); const b = sheet.back; sheet = null; if (b && b.isConnected && b.focus) { try { b.focus({preventScroll: true}); } catch (e) { /* ok */ } } } }
  /* q = {kind, correct, options[], before, after, onRight(x, y)} */
  function ask(q, opener) {
    addCss(); closeSheet();
    const L = lang(), rtl = L === 'ur' || L === 'ps';
    const ov = document.createElement('div'); ov.className = 'sbfb-ov'; ov.setAttribute('data-no-translate', '');
    const kindKey = q.kind === 'n' ? 'num' : (q.kind === 'lU' || q.kind === 'lL') ? 'let' : 'ord';
    ov.innerHTML = `<div class="sbfb-sheet" role="dialog" aria-modal="true" aria-labelledby="sbfb-t"><div class="sbfb-head"><h2 class="sbfb-title" id="sbfb-t" dir="${rtl ? 'rtl' : 'ltr'}"></h2><button type="button" class="sbfb-x" aria-label=""></button></div>
      <div class="sbfb-ctx" dir="ltr"></div><div class="sbfb-grid"></div><div class="sbfb-msg" role="status" aria-live="polite"></div></div>`;
    const $ = s => ov.querySelector(s);
    $('.sbfb-title').textContent = tr(kindKey);
    const x = $('.sbfb-x'); x.textContent = '✕'; x.setAttribute('aria-label', tr('close'));
    const ctx = $('.sbfb-ctx');
    [q.before, '▢', q.after].forEach(t => { if (t === null || t === undefined || t === '') return; const s = document.createElement('span'); s.textContent = t; if (t === '▢') s.className = 'gap'; ctx.appendChild(s); });
    const msg = $('.sbfb-msg'), grid = $('.sbfb-grid'); let locked = false;
    q.options.forEach(o => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'sbfb-opt'; b.textContent = o; grid.appendChild(b);
      b.addEventListener('click', () => {
        if (locked || b.disabled) return;
        if (o === q.correct) {
          locked = true; b.classList.add('ok'); grid.querySelectorAll('button').forEach(z => { z.disabled = true; });
          msg.className = 'sbfb-msg ok'; msg.textContent = '🎉 ' + tr('good'); sndOk();
          const r = b.getBoundingClientRect(); confetti(r.left + r.width / 2, r.top);
          const rr = opener && opener.getBoundingClientRect ? opener.getBoundingClientRect() : r;
          setTimeout(() => { closeSheet(); q.onRight(rr.left + rr.width / 2, rr.top + rr.height / 2); }, 650);
        } else {
          b.classList.add('no'); b.disabled = true; msg.className = 'sbfb-msg no'; msg.textContent = '🙂 ' + tr('again'); sndNo();
          const sh = $('.sbfb-sheet'); sh.classList.remove('sbfb-shake'); void sh.offsetWidth; sh.classList.add('sbfb-shake');
        }
      });
    });
    ov.addEventListener('click', e => { if (e.target === ov) closeSheet(); });
    x.addEventListener('click', closeSheet);
    const key = e => { if (e.key === 'Escape') { e.stopPropagation(); closeSheet(); } };
    document.addEventListener('keydown', key, true);
    document.body.appendChild(ov); sheet = {ov, key, back: opener};
    try { x.focus({preventScroll: true}); } catch (e) { /* ok */ }
  }

  // ---------------------------------------------------------------- shared progress for one chart / table
  /* group = {sig, title, total, items:[{index, answer, el, paint(text), done}], onAllDone} */
  function begin(group) {
    if (window.__SBFB_TEST) window.__SBFB_TEST.push({title: group.title, answers: group.items.map(i => i.answer), n: group.items.length});
    const db = load(), saved = db[group.sig] || {};
    group.items.forEach(it => { if (saved[it.index] === it.answer) { it.paint(it.answer); it.done = true; } });
    group.items.forEach(it => { if (!it.done) markOpen(group, it); });
    paintBar(group);
    if (group.items.every(i => i.done)) allDone(group, true);
  }
  function markOpen(group, it) {
    const el = it.el; el.classList.add('sbfb-open'); el.setAttribute('data-no-translate', ''); el.setAttribute('role', 'button'); el.setAttribute('tabindex', '0');
    el.setAttribute('aria-label', tr('empty') + ' ' + (group.items.indexOf(it) + 1));
    const go = e => {
      if (it.done) return; if (e) { e.preventDefault(); e.stopPropagation(); }
      ask({kind: it.kind, correct: it.answer, options: it.options(), before: it.before, after: it.after, onRight: (x, y) => {
        it.done = true; it.paint(it.answer); el.classList.remove('sbfb-open'); el.removeAttribute('tabindex'); el.removeAttribute('role');
        const db = load(); (db[group.sig] = db[group.sig] || {})[it.index] = it.answer; save(db);
        reward(group.sig, group.title, group.total, group.items.indexOf(it), x, y);
        paintBar(group); if (group.items.every(i => i.done)) allDone(group, false);
      }}, el);
    };
    el.addEventListener('click', go);
    el.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') go(e); });
  }
  function paintBar(group) {
    const host = group.host; if (!host) return;
    let bar = group.bar; if (!bar || !bar.isConnected) { bar = group.bar = document.createElement('div'); bar.className = 'sbfb-bar'; host.insertAdjacentElement('afterend', bar); }
    const done = group.items.filter(i => i.done).length;
    if (done === group.items.length) { bar.innerHTML = ''; const w = document.createElement('span'); w.className = 'sbfb-well'; w.textContent = '🏆 ' + tr('well'); bar.appendChild(w); return; }
    bar.innerHTML = ''; const c = document.createElement('span'); c.className = 'sbfb-chip'; c.textContent = '👆 ' + tr('tap') + ' · ' + done + '/' + group.items.length; bar.appendChild(c);
  }
  function allDone(group, quiet) {
    if (quiet) return;
    sndOk(); const r = group.host.getBoundingClientRect(); confetti(r.left + r.width / 2, r.top + Math.min(r.height / 2, 200));
    // press the page's "I did it!" star if there is one (nearest, before the figure)
    let n = group.host;
    for (let up = 0; n && up < 6; up++, n = n.parentElement) {
      let s = n.previousElementSibling, steps = 0;
      while (s && steps < 6) { const star = s.matches && s.matches('.c1a-bigstar') ? s : s.querySelector && s.querySelector('.c1a-bigstar'); if (star) { if (!star.classList.contains('on')) star.click(); return; } s = s.previousElementSibling; steps++; }
    }
  }

  // ---------------------------------------------------------------- figures (svg)
  const SVG_LABEL = /^(Number (?:boxes|cards|train)|(?:Forward|Backward) hops|Number line|Number chart|Hundred chart|Skip counting)\s*:\s*(.+)$/i;
  const num = v => parseFloat(v);
  /* "Write the letters which come before or after each given letter": two cards, one a letter, one blank -> the neighbour in the alphabet. Only when the
   * question next to the figure is about letters (a bare "blank, M" could be anything). */
  function letterPair(svg, toks) {
    if (toks.length !== 2 || toks.filter(t => t === '').length !== 1) return null;
    const known = toks.find(t => t !== ''); if (!/^[A-Za-z]$/.test(known)) return null;
    let n = svg.closest('figure') || svg, ctx = '';
    for (let up = 0; n && up < 4 && !ctx; up++, n = n.parentElement) { let p = n.previousElementSibling, k = 0; while (p && k < 3) { ctx += ' ' + p.textContent.slice(0, 300); p = p.previousElementSibling; k++; } }
    if (!/letter|alphabet|before or after|_{2,}\s?[A-Za-z]\b|[A-Za-z]\s?_{2,}/i.test(ctx)) return null;
    const up = known === known.toUpperCase(), v = known.toUpperCase().charCodeAt(0) - 64, bi = toks.indexOf('');
    const a = bi === 0 ? v - 1 : v + 1; if (a < 1 || a > 26) return null;
    const kind = up ? 'lU' : 'lL';
    return {kind, step: 1, ans: {[bi]: write(kind, a)}, known: [v], lo: 1, hi: 26};
  }
  function analyseSvg(svg) {
    const al = svg.getAttribute('aria-label') || ''; const m = SVG_LABEL.exec(al); if (!m || !/\bblank\b/.test(m[2])) return null;
    const toks = m[2].split(/\s*,\s*/).map(t => (t === 'blank' ? '' : t));
    const rects = [...svg.children].filter(e => e.tagName.toLowerCase() === 'rect');
    if (!rects.length) return null;
    const sizes = {}; rects.forEach(r => { const k = r.getAttribute('width') + 'x' + r.getAttribute('height'); sizes[k] = (sizes[k] || 0) + 1; });
    const best = Object.keys(sizes).sort((a, b) => sizes[b] - sizes[a])[0];
    const boxes = rects.filter(r => r.getAttribute('width') + 'x' + r.getAttribute('height') === best);
    if (boxes.length !== toks.length) return null;                       // the picture does not match its own description: leave it alone
    const sol = solve(toks) || letterPair(svg, toks); if (!sol) return null;
    const texts = [...svg.children].filter(e => e.tagName.toLowerCase() === 'text');
    // every printed value must sit inside its own box (so index i of the description really is box i)
    for (let i = 0; i < toks.length; i++) {
      const r = boxes[i], x = num(r.getAttribute('x')), y = num(r.getAttribute('y')), w = num(r.getAttribute('width')), h = num(r.getAttribute('height'));
      const inside = texts.filter(t => { const tx = num(t.getAttribute('x')), ty = num(t.getAttribute('y')); return tx >= x && tx <= x + w && ty >= y && ty <= y + h + 6; });
      if (toks[i] === '') { if (inside.length) return null; } else if (!inside.some(t => t.textContent.trim() === toks[i])) return null;
    }
    return {toks, boxes, texts, sol, label: m[1]};
  }
  const seen = new WeakSet();   // elements already set up (a copy made by another script's innerHTML is a new element and is set up again)
  function cleanSvg(svg) {
    svg.querySelectorAll('text[data-sbfb-t]').forEach(t => t.remove());
    svg.querySelectorAll('.sbfb-open,.sbfb-done').forEach(r => { r.classList.remove('sbfb-open', 'sbfb-done'); r.removeAttribute('role'); r.removeAttribute('tabindex'); r.removeAttribute('aria-label'); });
    const fig = svg.closest('figure') || svg, nx = fig.nextElementSibling; if (nx && nx.classList.contains('sbfb-bar')) nx.remove();
  }
  function setupSvg(svg) {
    if (seen.has(svg)) return; seen.add(svg);
    if (svg.closest('button, .math-acc-header, .sbt-skip')) return;
    cleanSvg(svg);
    const a = analyseSvg(svg); if (!a) return;
    const known = a.toks.map((t, i) => (t === '' ? null : i)).filter(i => i !== null);
    const sample = a.texts.find(t => t.textContent.trim() === a.toks[known[0]]);
    const items = Object.keys(a.sol.ans).map(k => {
      const i = +k, box = a.boxes[i], answer = a.sol.ans[k], sol = a.sol;
      const nb = j => { const t = a.toks[j]; return t === undefined ? null : (t !== '' ? t : (sol.ans[j] !== undefined ? '▢' : null)); };
      return {index: i, answer, el: box, kind: sol.kind, before: nb(i - 1), after: nb(i + 1),
        options: () => options(sol.kind, valueOf(sol.kind, answer), sol, Math.random),
        paint(text) {
          box.classList.remove('sbfb-open'); box.classList.add('sbfb-done');
          if (box.__t) box.__t.remove();
          const t = document.createElementNS('http://www.w3.org/2000/svg', 'text'); const x = num(box.getAttribute('x')), y = num(box.getAttribute('y')), w = num(box.getAttribute('width')), h = num(box.getAttribute('height'));
          t.setAttribute('x', x + w / 2); t.setAttribute('y', y + h * 0.66); t.setAttribute('text-anchor', 'middle');
          ['font-size', 'font-weight', 'font-family'].forEach(n => { if (sample && sample.getAttribute(n)) t.setAttribute(n, sample.getAttribute(n)); });
          if (!t.getAttribute('font-size')) t.setAttribute('font-size', String(Math.round(h * 0.5)));
          t.setAttribute('fill', '#166534'); t.setAttribute('pointer-events', 'none'); t.textContent = text; t.setAttribute('data-sbfb-t', '1');
          box.insertAdjacentElement('afterend', t); box.__t = t; box.removeAttribute('aria-label');
        }};
    });
    if (!items.length) return;
    const fig = svg.closest('figure') || svg;
    begin({sig: hash('svg|' + svg.getAttribute('aria-label')), title: (a.label + ': fill the boxes').slice(0, 120), total: items.length, items, host: fig});
  }

  // ---------------------------------------------------------------- tables (td cells printed as ___)
  const BLANK = /^(?:_{2,}|…+|\.{3,}|☐|□)?$/;
  function cellTxt(td) { return td.textContent.replace(/\s+/g, ' ').trim(); }
  function isBlankCell(td) { const t = cellTxt(td); return /^_{2,}$/.test(t) || (t === '' && !td.children.length && !td.hasAttribute('data-sbfb-skip')); }
  function setupTable(tbl) {
    if (seen.has(tbl)) return; seen.add(tbl);
    tbl.querySelectorAll('td[data-sbfb-orig]').forEach(td => { td.textContent = td.dataset.sbfbOrig; td.classList.remove('sbfb-open', 'sbfb-done'); delete td.dataset.sbfbDone; td.removeAttribute('role'); td.removeAttribute('tabindex'); td.removeAttribute('aria-label'); });
    { const w = tbl.closest('.m6-table') || tbl, nx = w.nextElementSibling; if (nx && nx.classList.contains('sbfb-bar')) nx.remove(); }
    const rows = [...tbl.querySelectorAll('tr')].map(tr => [...tr.cells]);
    if (!rows.length || !rows.some(r => r.some(c => /^_{2,}$/.test(cellTxt(c))))) return;
    const grid = rows.map(r => r.map(c => (/^_{2,}$/.test(cellTxt(c)) ? '' : cellTxt(c))));
    const found = new Map();            // "r,c" -> {answer, kind, info, before, after}
    // 1. a row that is one sequence (a label cell in front is allowed)
    grid.forEach((row, ri) => {
      if (!row.includes('')) return;
      for (const from of [0, 1]) {
        const toks = row.slice(from); if (toks.filter(Boolean).length < 2 || toks.length < 3) continue;
        const s = solve(toks); if (!s) continue;
        Object.keys(s.ans).forEach(k => { const ci = +k + from; if (found.has(ri + ',' + ci)) return;
          const nb = j => { const t = toks[j]; return t === undefined ? null : t !== '' ? t : (s.ans[j] !== undefined ? '▢' : null); };
          found.set(ri + ',' + ci, {answer: s.ans[k], kind: s.kind, info: s, before: nb(+k - 1), after: nb(+k + 1)}); });
        break;
      }
    });
    // 2. Number <-> Roman rows one above the other: the printed partner in the same column gives the answer
    for (let ri = 0; ri + 1 < grid.length; ri++) {
      const A = grid[ri], B = grid[ri + 1], from = (A[0] && !parse(A[0])) || (B[0] && !parse(B[0])) ? 1 : 0;
      for (let ci = from; ci < Math.min(A.length, B.length); ci++) {
        [[A, B, ri, ri + 1], [B, A, ri + 1, ri]].forEach(([X, Y, rx, ry]) => {
          if (X[ci] !== '' || Y[ci] === '' || found.has(rx + ',' + ci)) return;
          const py = parse(Y[ci]); if (!py || !(py.k === 'n' || py.k === 'r')) return;
          // the other row must be of the other kind everywhere it is printed
          const ky = Y.slice(from).filter(Boolean).map(parse); const kx = X.slice(from).filter(Boolean).map(parse);
          if (ky.some(p => !p) || kx.some(p => !p) || ky.length < 1 || kx.length < 1) return;
          if (!(ky.every(p => p.k === 'n') && kx.every(p => p.k === 'r' && X.slice(from).filter(Boolean).every(t => t.length > 0 && !/^[A-Za-z]$/.test(t) || t === 'I' || t === 'V' || t === 'X'))) &&
              !(ky.every(p => p.k === 'r') && kx.every(p => p.k === 'n'))) return;
          if (py.k === 'n' && py.v < 1) return;
          const kind = py.k === 'n' ? 'r' : 'n'; const answer = write(kind, py.v);
          const info = {kind, step: 1, known: [py.v], lo: 1, hi: 40};
          found.set(rx + ',' + ci, {answer, kind, info, before: Y[ci], after: null, pair: true});
        });
      }
    }
    // 3. SB_FILLS: the answers of the "Fill the table" feature (text answers only)
    const wrap = tbl.closest('[data-fkey]'), fl = wrap && window.SB_FILLS && window.SB_FILLS[wrap.dataset.fkey];
    if (fl && fl.rows) {
      grid.forEach((row, ri) => row.forEach((v, ci) => {
        if (v !== '' || found.has(ri + ',' + ci)) return;
        const a = fl.rows[ri] && fl.rows[ri][ci]; if (typeof a !== 'string' || !a || a.length > 18 || /[<$\\]/.test(a) || /_{2,}/.test(a)) return;
        found.set(ri + ',' + ci, {answer: a.trim(), kind: 'txt', fill: true, rowIdx: ri, colIdx: ci});
      }));
    }
    if (!found.size) return;
    // distractors for a text answer: other answers of the same row/column of the fill, then of the table
    const pool = [];
    if (fl && fl.rows) fl.rows.forEach(r => r.forEach(v => { if (typeof v === 'string' && v && v.length <= 18 && !/[<$\\]/.test(v) && !/_{2,}/.test(v)) pool.push(v.trim()); }));
    const items = [];
    found.forEach((f, key) => {
      const [ri, ci] = key.split(',').map(Number), td = rows[ri][ci]; if (!td || td.dataset.sbfbDone) return;
      let opts;
      if (f.kind === 'txt') {
        opts = () => { const s = [f.answer]; const rowv = (fl.rows[ri] || []).concat(fl.rows.map(r => r[ci])).filter(v => typeof v === 'string' && v && v.length <= 18 && !/[<$\\]/.test(v));
          const take = c => { c = String(c).trim(); if (c && !s.includes(c) && s.length < 4) s.push(c); };
          rowv.forEach(take); pool.forEach(take);
          if (s.length < 3) return null; for (let i = s.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [s[i], s[j]] = [s[j], s[i]]; } return s; };
        if (!opts()) return;                                                 // fewer than 3 choices in the data: not worth a quiz, leave the table alone
      } else opts = () => options(f.kind, valueOf(f.kind, f.answer), f.info, Math.random);
      if (f.kind === 'r') { const o = opts(); if (!o || o.length < 3) return; }
      items.push({index: items.length, answer: f.answer, el: td, kind: f.kind === 'txt' ? 'o' : f.kind, before: f.before === undefined ? null : f.before, after: f.after === undefined ? null : f.after, options: opts,
        paint(text) { if (td.dataset.sbfbOrig === undefined) td.dataset.sbfbOrig = '___'; td.textContent = text; td.setAttribute('data-no-translate', ''); td.classList.remove('sbfb-open'); td.classList.add('sbfb-done'); td.dataset.sbfbDone = '1'; }});
    });
    if (!items.length) return;
    const sig = hash('tbl|' + grid.map(r => r.join('¦')).join('¶'));
    begin({sig, title: 'Fill the table boxes', total: items.length, items, host: tbl.closest('.m6-table') || tbl});
  }

  // ---------------------------------------------------------------- finding them
  function scan(root) {
    root = root || document;
    try {
      root.querySelectorAll('svg[aria-label*="blank"]').forEach(svg => { if (seen.has(svg)) return; try { setupSvg(svg); } catch (e) { /* leave it alone */ } });
      root.querySelectorAll('table').forEach(t => { if (seen.has(t)) return; if (!/_{2,}|data-sbfb-orig/.test(t.textContent + (t.querySelector('[data-sbfb-orig]') ? 'data-sbfb-orig' : ''))) { seen.add(t); return; } try { setupTable(t); } catch (e) { seen.add(t); } });
    } catch (e) { /* never break the page */ }
  }
  let timer = 0;
  function later() { clearTimeout(timer); timer = setTimeout(() => scan(document), 250); }
  function start() {
    scan(document);
    try { new MutationObserver(later).observe(document.body, {childList: true, subtree: true}); } catch (e) { /* no observer */ }
  }
  window.SBFillBoxes = {scan, ask, solve, options, analyseSvg, parse, write, rescan: () => scan(document)};
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
