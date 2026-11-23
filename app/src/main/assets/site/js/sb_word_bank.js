/* sb_word_bank.js — the words of the books as SpaceBook posts.
 *
 * Used by the Study Plan (the "Words" stats of a plan and the word posts behind them, js/sb_study_plan.js) and by the "Word Bank" tab of
 * Tests Preps (sb-pastprep.js on the website; the app's Tests Preps opens the same page through reader_bridge.js SBApp.openWordBank).
 *
 * Data: content/words/ (tools/build_word_bank.cjs): index.json, list-<lang>.json (every distinct word of the books in that language, first
 * class first, most used first), subj-<class>.json (which words each subject has), <lang>/<k>.json (meanings, part of speech, example,
 * synonyms / antonyms of 400 words each). Nothing is computed on the phone beyond a union of lists.
 *
 * Progress: "Already know" (k) and "Learnt now" (l) are the student's word marks, the same record as My Vocabulary (js/word_stats.js:
 * localStorage sbWS:progress:<user>), and like those they follow a signed-in student to every device (SBItems kind "word"). A word that
 * is marked never comes back as a new post. "Check my words" asks the meaning of the words marked "Learnt now" (4 choices): right marks it
 * mastered (m) and it never comes back; wrong keeps it in the learnt list.
 *
 *   SBWordBank.counts(classId, subjectIds)        -> Promise {en, ur, ps, ar} distinct words of those subjects
 *   SBWordBank.openPosts({classId, subjects, lang, title})   the word posts of a plan, one at a time, in a sheet
 *   SBWordBank.mount(el, {lang})                  the Word Bank (all classes) inside an element (Tests Preps tab)
 *   SBWordBank.page()                             the Word Bank as a page of its own (the app's Tests Preps tab)
 *   SBWordBank.mark(lang, word) / setMark(lang, word, 'k'|'l'|'m'|'')
 */
(function () {
  'use strict';
  const BASE = 'content/words/';
  const LANGS = ['en', 'ur', 'ps', 'ar'];
  const INFO = {
    en: {name: 'English', native: 'English', dir: 'ltr', icon: 'Aa', c: '#ea580c', soft: '#fff7ed', line: '#fdba74'},
    ur: {name: 'Urdu', native: 'اردو', dir: 'rtl', icon: 'ا', c: '#15803d', soft: '#f0fdf4', line: '#86efac'},
    ps: {name: 'Pashto', native: 'پښتو', dir: 'rtl', icon: 'ښ', c: '#1d4ed8', soft: '#eff6ff', line: '#93c5fd'},
    ar: {name: 'Arabic', native: 'العربية', dir: 'rtl', icon: 'ع', c: '#7e22ce', soft: '#faf5ff', line: '#d8b4fe'}
  };
  const BIT_STOP = 1 << 12, BIT_MEAN = 1 << 13;
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  const fmtN = n => Number(n || 0).toLocaleString('en-US');
  const cap = s => String(s || '').charAt(0).toUpperCase() + String(s || '').slice(1);
  const pop = m => { let n = 0; for (let i = 0; i < 12; i++) if (m & (1 << i)) n++; return n; };

  // Excluded holy terms, divine names, and common proper human names from appearing as vocabulary posts
  const EXCLUDED_WORDS = new Set([
    // Divine / Holy names
    'allah', "allah's", 'god', 'lord', 'khuda', 'rabb', 'ilahi', 'rehman', 'rahman', 'raheem', 'subhan',
    'اللہ', 'اللّٰہ', 'الله', 'خدا', 'رب', 'الرحمٰن', 'الرحمان', 'الرحیم', 'سبحان',
    // Prophets & Holy figures
    'muhammad', "muhammad's", 'mohammad', 'ahmad', 'rasool', 'rasul', 'nabi', 'prophet', 'paighambar',
    'ibrahim', 'abraham', 'musa', 'moses', 'isa', 'jesus', 'adam', 'nooh', 'nuh', 'noah', 'dawood', 'david',
    'sulaiman', 'solomon', 'yousuf', 'yusuf', 'joseph', 'yunus', 'jonah', 'ismail', 'ishmael', 'ishaq', 'isaac',
    'yaqub', 'jacob', 'haroon', 'aaron', 'zakariya', 'yahya', 'john', 'ayub', 'job', 'idris', 'lut', 'lot',
    'hud', 'saleh', 'shoaib', 'zulkifl',
    'محمد', 'احمد', 'رسول', 'نبی', 'پیغمبر', 'ابراہیم', 'موسی', 'موسیٰ', 'عیسی', 'عیسیٰ', 'آدم', 'نوح',
    'داؤد', 'سلیمان', 'یوسف', 'یونس', 'اسماعیل', 'اسحاق', 'یعقوب', 'ہارون', 'زکریا', 'یحیی', 'یحییٰ', 'ایوب',
    'ادریس', 'لوط', 'ہود', 'صالح', 'شعیب', 'ذوالکفل',
    // Sahaba & Common Human Names (Pakistani / Islamic / English)
    'ali', 'fatima', 'fatimah', 'aisha', 'ayesha', 'usman', 'uthman', 'umar', 'omer', 'omar',
    'abu bakr', 'abubakr', 'bakr', 'bilal', 'hamza', 'hassan', 'hasan', 'hussain', 'husain',
    'khadija', 'khadijah', 'zainab', 'ruqayyah', 'kulsoom', 'aslam', 'akram', 'anwar', 'amir', 'aamir',
    'farooq', 'tariq', 'sajid', 'rashid', 'nasir', 'irfan', 'imran', 'kamran', 'salman',
    'shahid', 'zahid', 'waqar', 'babar', 'iqbal', 'quaid', 'jinnah', 'azam', 'khan', 'sarah', 'sara',
    'zara', 'maryam', 'maria', 'hina', 'sana', 'sadia', 'zain', 'usama', 'osama', 'tahir', 'tahira',
    'khalid', 'zubair', 'talha', 'saad', 'ammar', 'yasir', 'sumayya', 'muawiya', 'abbas',
    'علی', 'فاطمہ', 'فاطمه', 'عائشہ', 'عائشه', 'عثمان', 'عمر', 'ابوبکر', 'بلال', 'حمزہ', 'حمزه', 'حسن',
    'حسین', 'خدیجہ', 'خدیجه', 'زینب', 'رقیہ', 'کلثوم', 'اسلم', 'اکرم', 'انور', 'عامر', 'فاروق', 'طارق',
    'ساجد', 'راشد', 'ناصر', 'عرفان', 'عمران', 'کامران', 'سلمان', 'شاہد', 'شاهد', 'زاہد', 'زاهد', 'وقار',
    'بابر', 'اقبال', 'جناح', 'خان', 'سارہ', 'ساره', 'زارا', 'مریم', 'حنا', 'ثنا', 'سعدیہ', 'زین', 'خالد',
    'peter', 'paul', 'james', 'robert', 'william', 'tom', 'jerry', 'alice', 'bob', 'henry', 'george',
    'jack', 'jill', 'mary', 'ann', 'anna', 'lucy', 'helen', 'emma', 'jane'
  ]);
  function isExcluded(w) {
    if (!w) return true;
    const s = String(w).trim().toLowerCase().replace(/['’]s$/, '');
    if (EXCLUDED_WORDS.has(s)) return true;
    const stripped = s.replace(/[\u064B-\u065F\u0670]/g, '');
    if (EXCLUDED_WORDS.has(stripped)) return true;
    return false;
  }

  // ---------------------------------------------------------------- data
  const cache = {};
  function getJson(url, fresh) {
    if (!cache[url]) {
      cache[url] = fetch(url, fresh ? {cache: 'no-cache'} : undefined).then(r => { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); });
      cache[url].catch(() => { delete cache[url]; });
    }
    return cache[url];
  }
  const index = () => getJson(BASE + 'index.json', true);
  const v = () => index().then(ix => ix.generated || '1');
  const lists = {};
  function list(L) {
    if (!lists[L]) {
      lists[L] = v().then(g => getJson(BASE + 'list-' + L + '.json?v=' + g)).then(j => {
        const w = j.w.split('\n'), c = j.c.split(',').map(x => parseInt(x, 36) || 0);
        return {L, w, c, pos: null};
      });
      lists[L].catch(() => { delete lists[L]; });
    }
    return lists[L];
  }
  const posOf = (lst, word) => { if (!lst.pos) { lst.pos = new Map(); lst.w.forEach((x, i) => lst.pos.set(x, i)); } return lst.pos.get(word); };
  const decode = s => { const out = []; let p = -1; for (const x of String(s || '').split(',')) { if (!x) continue; p += parseInt(x, 36); out.push(p); } return out; };
  const subjFile = cls => v().then(g => getJson(BASE + 'subj-' + cls + '.json?v=' + g));
  const chunkOf = (L, i) => Promise.all([index(), v()]).then(([ix, g]) => getJson(BASE + L + '/' + Math.floor(i / (ix.chunk || 400)) + '.json?v=' + g).then(a => a[i % (ix.chunk || 400)] || {}));

  // the distinct words of some subjects of a class: {L: sorted list indices}
  async function wordsOf(classId, subjects) {
    const f = await subjFile(classId);
    const out = {};
    LANGS.forEach(L => {
      const set = new Set();
      (subjects || Object.keys(f)).forEach(s => { if (f[s]) decode(f[s][L]).forEach(i => set.add(i)); });
      out[L] = [...set].sort((a, b) => a - b);
    });
    return out;
  }
  async function counts(classId, subjects) {
    const w = await wordsOf(classId, subjects);
    const out = {}; LANGS.forEach(L => { out[L] = w[L].length; });
    return out;
  }

  // ---------------------------------------------------------------- progress (shared with My Vocabulary)
  let progress = null;
  function progressKey() {
    let u = null;
    try { u = window.SpaceBookAuth && window.SpaceBookAuth.user; } catch (e) { u = null; }
    const id = u && (u.id || u.email || u.name);
    return 'sbWS:progress:' + (id ? String(id).toLowerCase() : 'guest');
  }
  function loadProgress() {
    const key = progressKey();
    if (progress && progress.key === key) return progress;
    let words = {};
    try { words = (JSON.parse(localStorage.getItem(key) || '{}') || {}).words || {}; } catch (e) { words = {}; }
    progress = {key, words};
    return progress;
  }
  function saveProgress() { try { localStorage.setItem(progress.key, JSON.stringify({v: 1, words: progress.words})); } catch (e) { /* storage full or blocked */ } }
  const mark = (L, w) => { const e = loadProgress().words[L + ':' + w]; return e ? e.s : ''; };
  function setMark(L, w, s) {
    const P = loadProgress(), k = L + ':' + w;
    if (!s) delete P.words[k]; else P.words[k] = {s, t: Date.now()};
    saveProgress();
    const I = window.SBItems;
    try { if (I && k.length <= 83) { if (s) I.put('word', k, {s}, {at: P.words[k].t}); else I.del('word', k); } } catch (e) { /* stays on this device */ }
    return s;
  }
  try {
    if (window.SBItems && window.SBItems.on) window.SBItems.on('change', e => {
      if (!e || e.kind !== 'word' || e.origin !== 'remote') return;
      const P = loadProgress();
      if (e.value && e.value.s) P.words[e.key] = {s: e.value.s, t: e.at || Date.now()}; else delete P.words[e.key];
      saveProgress();
    });
  } catch (e) { /* no sync on this page */ }
  document.addEventListener('spacebook:auth', () => { progress = null; });
  function learntList(L) {
    const P = loadProgress(), out = [];
    Object.keys(P.words).forEach(k => { const e = P.words[k]; if (e.s === 'l' && k.indexOf(L + ':') === 0) out.push(k.slice(L.length + 1)); });
    return out;
  }
  function tally() {
    const P = loadProgress(), out = {};
    LANGS.forEach(L => { out[L] = {k: 0, l: 0, m: 0}; });
    Object.keys(P.words).forEach(k => { const L = k.slice(0, 2), e = P.words[k]; if (out[L] && out[L][e.s] != null) out[L][e.s]++; });
    return out;
  }

  // ---------------------------------------------------------------- the post
  const LOGO = '<svg viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="24" fill="#0b3b8c"/><path d="M11 15c5-2 9-1 13 2v19c-4-3-8-4-13-2z" fill="#38bdf8"/><path d="M37 15c-5-2-9-1-13 2v19c4-3 8-4 13-2z" fill="#22c55e"/><path d="M24 9l1.6 3.2 3.5.5-2.5 2.5.6 3.5-3.2-1.7-3.2 1.7.6-3.5-2.5-2.5 3.5-.5z" fill="#fde047"/></svg>';
  const TICK = '<svg viewBox="0 0 24 24" class="sbw-ver" aria-label="Verified"><path fill="#1d9bf0" d="M12 1l2.6 2.2 3.4-.4 1 3.3 3 1.7-1.2 3.2 1.2 3.2-3 1.7-1 3.3-3.4-.4L12 23l-2.6-2.2-3.4.4-1-3.3-3-1.7L3.2 13 2 9.8l3-1.7 1-3.3 3.4.4z"/><path fill="#fff" d="M10.5 15.6l-3.2-3.2 1.4-1.4 1.8 1.8 4.8-4.8 1.4 1.4z"/></svg>';
  const otherLangs = (L, d) => LANGS.filter(x => x !== L && d.m && d.m[x]);
  const posLabel = p => p ? '(' + cap(p) + ')' : '';
  function postHtml(item, o) {
    o = o || {};
    const L = item.L, d = item.d || {}, I = INFO[L], hide = !!o.quiz;
    const boxes = otherLangs(L, d).map(x => {
      const X = INFO[x], use = d.u && d.u[x];
      return `<div class="sbw-box" style="--c:${X.c};--soft:${X.soft};--line:${X.line}"><div class="sbw-box-h"><span class="sbw-ic">${X.icon}</span> ${X.name} <small>(${X.native})</small></div>
        <div class="sbw-mean" dir="${X.dir}" lang="${x}">${hide ? '<span class="sbw-hid">?</span>' : esc(d.m[x])}</div>
        ${use && !hide ? `<div class="sbw-use"><b>Use:</b><span dir="${X.dir}" lang="${x}">${esc(use)}</span></div>` : ''}</div>`;
    }).join('');
    const list = (arr, cls, icon, title, sub) => arr && arr.length ? `<div class="sbw-sa ${cls}"><div class="sbw-sa-h"><span>${icon}</span> ${title} <small>(${sub})</small></div><ul>${arr.map(w => `<li>${esc(cap(w))}</li>`).join('')}</ul></div>` : '';
    const sa = hide ? '' : list(d.s, 'sbw-syn', '✓', 'Synonyms', 'Similar Words') + list(d.a, 'sbw-ant', '✕', 'Antonyms', 'Opposite Words');
    const n = pop(item.mask || 0);
    const st = mark(L, item.w);
    const langs = (o.langs || LANGS);
    const t = o.tally || tally();
    const curL = t[L] || {k: 0, l: 0, m: 0};
    const filterButtons = langs.map(l => `<button type="button" role="tab" class="sbw-lang${l === L ? ' on' : ''}" data-a="lang" data-v="${l}" aria-selected="${l === L}" aria-label="${INFO[l].name}" title="${INFO[l].name}${o.counts && o.counts[l] != null ? ' · ' + fmtN(o.counts[l]) + ' words' : ''}" style="--c:${INFO[l].c}">${INFO[l].name.charAt(0)}</button>`).join('');
    const modeButtons = `<button type="button" class="sbw-mode${(o.mode || 'new') === 'new' ? ' on' : ''}" data-a="mode" data-v="new">New words</button><button type="button" class="sbw-mode${(o.mode || 'new') === 'check' ? ' on' : ''}" data-a="mode" data-v="check" title="Check the words you marked Learnt now (${curL.l})">Check my words${curL.l ? ` <small>${curL.l}</small>` : ''}</button>`;

    return `<article class="sbw-post${o.anim ? ' sbw-anim' : ''}" data-l="${L}">
      <header class="sbw-ph">
        <div class="sbw-filters" role="tablist" aria-label="Language">${filterButtons}</div>
        <div class="sbw-modes">${modeButtons}</div>
      </header>
      <div class="sbw-strip">
        <span class="sbw-strip-l">⭐ <b>${esc(o.kicker || 'Word of the Day!')}</b></span>
        <span class="sbw-tally" title="Your marks in ${INFO[L].name}">✓ ${fmtN(curL.k)} · ⭐ ${fmtN(curL.l)} · 🏆 ${fmtN(curL.m)}</span>
      </div>
      <div class="sbw-card">
        <div class="sbw-hero"><div class="sbw-tag">${esc(o.tag || 'Word of the Day')}</div>
          <div class="sbw-word" dir="${I.dir}" lang="${L}">${esc(L === 'en' ? cap(item.w) : item.w)}</div>
          <div class="sbw-pos">${esc(posLabel(d.p) || (I.name + ' word'))}</div>
          ${d.u && d.u[L] && !hide ? `<div class="sbw-ex" dir="${I.dir}" lang="${L}">“${esc(d.u[L])}”</div>` : ''}</div>
        ${boxes ? `<div class="sbw-boxes n${otherLangs(L, d).length}">${boxes}</div>` : ''}
        ${sa ? `<div class="sbw-sas">${sa}</div>` : ''}
        ${d.r && !hide ? `<div class="sbw-rem"><span>💡</span><div><b>Remember:</b> ${esc(cap(item.w))} means ${esc(d.r)}.</div></div>` : ''}
        ${o.quizHtml || ''}
      </div>
      <footer class="sbw-pf"><div class="sbw-app"><span>🕘</span><div><b>Appeared in ${n} class${n === 1 ? '' : 'es'}</b><small>(All Books)</small></div></div>
        ${o.quiz ? '' : `<div class="sbw-acts"><button type="button" class="sbw-b sbw-know${st === 'k' ? ' on' : ''}" data-a="know">✓ Already know</button><button type="button" class="sbw-b sbw-learn${st === 'l' || st === 'm' ? ' on' : ''}" data-a="learn">⭐ Learnt now</button></div>`}</footer>
    </article>`;
  }

  // ---------------------------------------------------------------- a feed: one post at a time, Next below it
  /* o: {host, title, sub, lang, langs, mode: 'new'|'check', source: L -> Promise of list indices, sheet: bool, onClose, bank: bool} */
  function Feed(o) {
    const F = {o, L: o.lang || 'en', mode: o.mode || 'new', ids: null, pos: -1, item: null, back: [], seen: 0, busy: false, quiz: null};
    const host = o.host;
    host.classList.add('sbw-feed');
    function head() {
      return o.sheet ? `<div class="sbw-top"><div class="sbw-tt"><b>${esc(o.title || 'Word Bank')}</b><span>${esc(o.sub || '')}</span></div><button type="button" class="sbw-x" data-a="close" aria-label="Close">×</button></div>` : '';
    }
    function frame(body, foot) {
      host.innerHTML = `<div class="sbw-wrap">${head()}<div class="sbw-stage">${body}</div>${foot ? `<div class="sbw-foot">${foot}</div>` : ''}</div>`;
      host.querySelectorAll('.sbw-top, .sbw-row1, .sbw-tally, .sbw-filters, .sbw-modes, .sbw-foot, .sbw-acts, .sbw-ph, .sbw-strip, .sbw-pf').forEach(e => e.setAttribute('data-no-translate', ''));
      const st = host.querySelector('.sbw-stage'); if (st && o.sheet) st.scrollTop = 0;
    }
    const msg = (icon, title, text) => frame(`<div class="sbw-empty"><div>${icon}</div><b>${esc(title)}</b><p>${esc(text)}</p></div>`, '');
    async function load() {
      F.ids = null; F.pos = -1; F.back = []; F.item = null; F.quiz = null;
      frame('<div class="sbw-empty"><div>📚</div><b>Loading words…</b></div>', '');
      try {
        const lst = await list(F.L);
        if (F.mode === 'check') {
          F.ids = learntList(F.L).map(w => posOf(lst, w)).filter(i => i != null && !isExcluded(lst.w[i])).sort((a, b) => a - b);
        } else {
          const ids = o.source ? await o.source(F.L) : lst.w.map((_, i) => i);
          F.ids = ids.filter(i => (lst.c[i] & BIT_MEAN) && !(lst.c[i] & BIT_STOP) && !isExcluded(lst.w[i]));
        }
        F.lst = lst;
        next();
      } catch (e) { msg('📡', 'The words did not load', 'Check the connection and try again.'); }
    }
    function wanted(i) {
      const w = F.lst.w[i];
      if (isExcluded(w)) return false;
      const s = mark(F.L, w);
      return F.mode === 'check' ? s === 'l' : !s;
    }
    async function show(i, fromBack) {
      F.busy = true;
      const lst = F.lst, w = lst.w[i];
      let d = {};
      try { d = await chunkOf(F.L, i); } catch (e) { d = {}; }
      F.busy = false;
      F.item = {L: F.L, i, w, d, mask: lst.c[i]};
      if (!fromBack) F.seen++;
      F.quiz = F.mode === 'check' ? await quizFor(F.item) : null;
      paint();
    }
    function remaining() { let n = 0; for (let k = F.pos + 1; k < F.ids.length; k++) if (wanted(F.ids[k])) n++; return n; }
    function next() {
      if (F.busy || !F.ids) return;
      if (F.item) F.back.push(F.pos);
      let k = F.pos + 1;
      while (k < F.ids.length && !wanted(F.ids[k])) k++;
      F.pos = k;
      if (k >= F.ids.length) {
        F.item = null;
        if (F.mode === 'check') msg('🏆', F.ids.length ? 'All checked!' : 'No learnt words to check yet', F.ids.length ? 'Every word you marked "Learnt now" in ' + INFO[F.L].name + ' has been checked. Learn some new words, then come back.' : 'Mark words "Learnt now" in New words. They come back here, with their meanings hidden, to check that you remember them.');
        else msg('🎉', F.ids.length ? 'You have seen every word here' : 'No words here yet', F.ids.length ? 'Every ' + INFO[F.L].name + ' word of these books is marked. Try another language, or check the words you learnt.' : 'There are no ' + INFO[F.L].name + ' words with meanings in these books yet.');
        return;
      }
      show(F.ids[k]);
    }
    function prev() {
      if (F.busy || !F.back.length) return;
      F.pos = F.back.pop();
      show(F.ids[F.pos], true);
    }
    async function quizFor(item) {
      const L = item.L, d = item.d;
      const T = ['ur', 'en', 'ps', 'ar'].find(x => x !== L && d.m && d.m[x]);
      if (!T) return null;
      const right = d.m[T];
      // three other meanings in the same language from words near it in the list (the same chunk: already loaded)
      const ix = await index(), size = ix.chunk || 400, base = Math.floor(item.i / size) * size;
      let pool = [];
      try { const arr = await v().then(g => getJson(BASE + L + '/' + Math.floor(item.i / size) + '.json?v=' + g)); pool = arr.map(x => x && x.m && x.m[T]).filter(x => x && x !== right); } catch (e) { pool = []; }
      pool = [...new Set(pool)];
      const opts = [right];
      while (opts.length < 4 && pool.length) opts.push(pool.splice(Math.floor(Math.random() * pool.length), 1)[0]);
      for (let k = opts.length - 1; k > 0; k--) { const j = Math.floor(Math.random() * (k + 1)); [opts[k], opts[j]] = [opts[j], opts[k]]; }
      void base;
      return {T, right, opts, chosen: null};
    }
    function quizHtml() {
      const q = F.quiz; if (!q) return '<p class="sbw-qnote">This word has no meaning to check it with.</p>';
      const X = INFO[q.T], done = q.chosen != null;
      return `<div class="sbw-quiz"><p class="sbw-q">What does <b dir="${INFO[F.L].dir}">${esc(F.item.w)}</b> mean in ${X.name}?</p>
        <div class="sbw-opts">${q.opts.map((t, k) => `<button type="button" class="sbw-opt${done ? (t === q.right ? ' right' : k === q.chosen ? ' wrong' : '') : ''}" data-a="pick" data-v="${k}" ${done ? 'disabled' : ''} dir="${X.dir}"><b dir="ltr">${'ABCD'[k]}</b><span>${esc(t)}</span></button>`).join('')}</div>
        ${done ? (q.opts[q.chosen] === q.right ? '<div class="sbw-fb ok">✅ Right! This word is mastered — it will not come again.</div>' : '<div class="sbw-fb no">✖ Not quite. The answer is <b>' + esc(q.right) + '</b>. It stays in your learnt words.</div>') : ''}</div>`;
    }
    function paint() {
      const it = F.item;
      const left = remaining();
      const quiz = F.mode === 'check';
      const reveal = quiz && F.quiz && F.quiz.chosen != null;
      const anim = F.painted !== it; F.painted = it;
      const post = postHtml(it, {
        anim,
        quiz: quiz && !reveal,
        quizHtml: quiz ? quizHtml() : '',
        tag: quiz ? 'Check your word' : 'Word of the Day',
        kicker: quiz ? 'Do you remember it?' : 'Word of the Day!',
        when: o.when,
        langs: o.langs || LANGS,
        mode: F.mode,
        tally: tally(),
        counts: o.counts
      });
      frame(post, `<button type="button" class="sbw-nav" data-a="prev" ${F.back.length ? '' : 'disabled'} aria-label="Previous word">◀</button><span class="sbw-count">${fmtN(F.seen)} seen · ${fmtN(left)} more</span><button type="button" class="sbw-next" data-a="next" ${quiz && !reveal && F.quiz ? 'disabled' : ''}>Next word ▶</button>`);
    }
    host.addEventListener('click', e => {
      const b = e.target.closest('[data-a]'); if (!b || !host.contains(b)) return;
      const a = b.dataset.a;
      if (a === 'close') { if (o.onClose) o.onClose(); }
      else if (a === 'lang') { F.L = b.dataset.v; load(); }
      else if (a === 'mode') { F.mode = b.dataset.v; load(); }
      else if (a === 'next') next();
      else if (a === 'prev') prev();
      else if ((a === 'know' || a === 'learn') && F.item) {
        const s = a === 'know' ? 'k' : 'l';
        setMark(F.L, F.item.w, mark(F.L, F.item.w) === s ? '' : s);
        if (mark(F.L, F.item.w)) { b.classList.add('pop'); setTimeout(next, 260); } else paint();
      } else if (a === 'pick' && F.quiz && F.quiz.chosen == null) {
        F.quiz.chosen = +b.dataset.v;
        const ok = F.quiz.opts[F.quiz.chosen] === F.quiz.right;
        if (ok) setMark(F.L, F.item.w, 'm');
        paint();
      }
    });
    load();
    return F;
  }

  // ---------------------------------------------------------------- the sheet (Study Plan word posts)
  function openPosts(o) {
    addCss();
    const el = document.createElement('div'); el.id = 'sbwb'; el.setAttribute('role', 'dialog'); el.setAttribute('aria-modal', 'true');
    el.innerHTML = '<div class="sbwb-card"></div>';
    document.body.appendChild(el); document.body.classList.add('sbwb-lock');
    const close = () => { el.remove(); document.body.classList.remove('sbwb-lock'); document.removeEventListener('keydown', key, true); if (o.onClose) o.onClose(); };
    const key = e => { if (e.key === 'Escape') { e.preventDefault(); close(); } };
    document.addEventListener('keydown', key, true);
    el.addEventListener('click', e => { if (e.target === el) close(); });
    let ws = null;
    const source = L => (ws ? Promise.resolve(ws) : wordsOf(o.classId, o.subjects).then(x => (ws = x))).then(x => x[L]);
    Feed({host: el.querySelector('.sbwb-card'), sheet: true, title: o.title || 'Words of your plan', sub: o.sub || '', lang: o.lang || 'en', counts: o.counts, source, onClose: close, when: o.when});
    return {close};
  }

  // ---------------------------------------------------------------- the Word Bank (all classes)
  function mount(el, o) {
    addCss();
    o = o || {};
    el.innerHTML = '';
    const box = document.createElement('div'); box.className = 'sbw-bank';
    el.appendChild(box);
    index().then(ix => {
      const counts = {}; LANGS.forEach(L => { counts[L] = ix.langs[L] ? ix.langs[L].withMeaning : 0; });
      Feed({host: box, lang: o.lang || 'en', counts, when: 'Word Bank · Classes 1–12'});
    }).catch(() => { box.innerHTML = '<div class="sbw-empty"><div>📡</div><b>The Word Bank did not load</b><p>Check the connection and try again.</p></div>'; });
  }
  function page() {
    addCss();
    let root = null;
    try {
      state.page = 'word-bank'; state.activeView = 'word-bank';
      if (typeof setDashHeader === 'function') setDashHeader('', '');
    } catch (e) { /* app helpers missing */ }
    root = document.getElementById('dashboard-body') || document.getElementById('page-content') || document.body;
    root.innerHTML = '<div class="sbw-pagebody"></div>';
    mount(root.querySelector('.sbw-pagebody'), {});
    try { window.scrollTo(0, 0); } catch (e) { /* fine */ }
    return true;
  }

  // ---------------------------------------------------------------- styles
  const CSS = `
.sbw-feed{color:#0f172a;font-family:inherit}.sbw-feed *{box-sizing:border-box}
.sbw-wrap{display:flex;flex-direction:column;gap:.35rem;max-width:680px;margin:0 auto;width:100%}
.sbw-top{display:flex;align-items:center;gap:.5rem}.sbw-top:empty{display:none}
.sbw-tt{flex:1;min-width:0}.sbw-tt b{display:block;font-size:1rem}.sbw-tt span{display:block;font-size:.78rem;color:#64748b;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.sbw-x{border:0;background:#f1f5f9;border-radius:50%;width:34px;height:34px;font-size:1.3rem;line-height:1;cursor:pointer;color:#334155;flex:none}
.sbw-filters{display:flex;gap:.25rem;flex:none}
.sbw-lang{flex:none;display:inline-flex;align-items:center;justify-content:center;width:30px;height:30px;padding:0;border:2px solid #e2e8f0;background:#fff;border-radius:50%;font-weight:900;font-size:.82rem;font-family:inherit;color:var(--c);cursor:pointer}
.sbw-lang small{font-weight:600;color:#64748b}.sbw-lang.on{border-color:var(--c);background:var(--c);color:#fff}.sbw-lang.on small{color:#fff;opacity:.9}
.sbw-ic{display:inline-flex;align-items:center;justify-content:center;min-width:1.2rem;height:1.2rem;border-radius:6px;background:rgba(0,0,0,.08);font-size:.75rem;font-weight:800;padding:0 .15rem}
.sbw-modes{display:flex;gap:.25rem;flex:1;min-width:0;justify-content:flex-end}
.sbw-mode{flex:0 1 auto;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;border:1px solid #cbd5e1;background:#fff;border-radius:8px;padding:.25rem .55rem;font-weight:700;font-size:.76rem;font-family:inherit;cursor:pointer;color:#0f172a}
.sbw-mode small{background:#ede9fe;color:#6d28d9;border-radius:99px;padding:0 .35rem;margin-left:.2rem}.sbw-mode.on{background:#0f172a;color:#fff;border-color:#0f172a}
.sbw-tally{font-size:.72rem;color:#64748b;font-weight:600}
.sbw-stage{min-height:160px}
.sbw-empty{text-align:center;padding:1.8rem .8rem;background:#fff;border:2px dashed #e2e8f0;border-radius:14px}.sbw-empty div{font-size:2.2rem}.sbw-empty b{display:block;font-size:1.05rem;margin:.25rem 0}.sbw-empty p{color:#64748b;margin:0;line-height:1.4}
.sbw-post{background:#fff;border:1px solid #e2e8f0;border-radius:14px;box-shadow:0 6px 18px -10px rgba(15,23,42,.2);overflow:hidden}.sbw-anim{animation:sbwIn .25s ease}
@keyframes sbwIn{from{transform:translateX(14px);opacity:0}}
.sbw-ph{display:flex;align-items:center;justify-content:space-between;gap:.4rem;padding:.45rem .65rem .35rem;background:#f8fafc;border-bottom:1px solid #edf2f7}
.sbw-strip{padding:.3rem .65rem .25rem;font-size:.8rem;display:flex;gap:.4rem;align-items:center;justify-content:space-between;flex-wrap:nowrap}
.sbw-strip-l{display:flex;gap:.3rem;align-items:center;color:#334155}
.sbw-card{margin:0 .45rem .45rem;border-radius:12px;padding:.45rem .55rem;background:linear-gradient(180deg,#dbeafe 0%,#ecfdf5 55%,#fef9c3 100%);display:flex;flex-direction:column;gap:.35rem}
.sbw-hero{text-align:center;display:flex;flex-direction:column;align-items:center;gap:.15rem}
.sbw-tag{background:linear-gradient(180deg,#1e3a8a,#1e40af);color:#fff;border-radius:99px;padding:.15rem .75rem;font-weight:800;font-size:.84rem;box-shadow:inset 0 -2px 0 rgba(0,0,0,.2)}
.sbw-word{background:linear-gradient(180deg,#172554,#1e3a8a);color:#fff;border-radius:12px;padding:.2rem 1.1rem;font-size:clamp(1.5rem,5.5vw,2.1rem);font-weight:900;line-height:1.2;max-width:100%;overflow-wrap:anywhere;box-shadow:0 4px 0 rgba(30,58,138,.2)}
.sbw-word[lang=ur]{font-family:'Noto Nastaliq Urdu',serif;line-height:1.8;font-weight:700}
.sbw-pos{color:#ca8a04;font-weight:800;font-style:italic;font-size:.82rem}
.sbw-ex{font-size:.82rem;color:#1e293b;background:rgba(255,255,255,.8);border-radius:8px;padding:.25rem .55rem;max-width:100%;line-height:1.35}
.sbw-boxes{display:grid;gap:.35rem;grid-template-columns:repeat(3,minmax(0,1fr))}.sbw-boxes.n2{grid-template-columns:repeat(2,minmax(0,1fr))}.sbw-boxes.n1{grid-template-columns:1fr}
.sbw-box{background:var(--soft);border:1.5px solid var(--line);border-radius:10px;overflow:hidden;display:flex;flex-direction:column;text-align:center}
.sbw-box-h{background:var(--c);color:#fff;font-weight:800;font-size:.78rem;padding:.2rem .35rem;display:flex;align-items:center;justify-content:center;gap:.25rem;flex-wrap:wrap}.sbw-box-h small{font-weight:600;opacity:.9}.sbw-box-h .sbw-ic{background:rgba(255,255,255,.25)}
.sbw-mean{font-size:1.15rem;font-weight:800;padding:.3rem .35rem .2rem;color:#0f172a;line-height:1.4;overflow-wrap:anywhere}.sbw-mean[lang=ur]{font-family:'Noto Nastaliq Urdu',serif;font-weight:700;line-height:1.8}
.sbw-use{margin:0 .25rem .3rem;background:#fff;border-radius:8px;padding:.2rem .35rem;font-size:.76rem;line-height:1.4;display:flex;gap:.25rem;align-items:flex-start;direction:ltr}.sbw-use span{flex:1;min-width:0;text-align:start}.sbw-use b{flex:none;background:var(--c);color:#fff;border-radius:4px;padding:0 .25rem;font-size:.68rem;margin-top:.15rem}
.sbw-hid{display:inline-block;min-width:2.5rem;background:#e2e8f0;border-radius:6px;color:#94a3b8}
.sbw-sas{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(180px,100%),1fr));gap:.35rem}
.sbw-sa{border-radius:10px;padding:.35rem .55rem;border:1.5px solid}.sbw-sa ul{margin:.15rem 0 0;padding-left:.9rem}.sbw-sa li{font-weight:600;font-size:.84rem}
.sbw-sa-h{font-weight:800;font-size:.82rem;display:flex;align-items:center;gap:.25rem}.sbw-sa-h span{display:inline-flex;width:1.2rem;height:1.2rem;border-radius:50%;color:#fff;align-items:center;justify-content:center;font-size:.72rem}.sbw-sa-h small{font-weight:600}
.sbw-syn{background:#f0fdf4;border-color:#86efac}.sbw-syn .sbw-sa-h span{background:#16a34a}.sbw-syn li::marker{color:#16a34a}
.sbw-ant{background:#fff1f2;border-color:#fda4af}.sbw-ant .sbw-sa-h span{background:#e11d48}.sbw-ant .sbw-sa-h{color:#be123c}.sbw-ant li::marker{color:#e11d48}
.sbw-rem{display:flex;gap:.35rem;align-items:center;background:#fef9c3;border:1.5px solid #facc15;border-radius:10px;padding:.3rem .6rem;font-size:.82rem;line-height:1.4}.sbw-rem>span{font-size:1.2rem}
.sbw-pf{display:flex;align-items:center;gap:.4rem;flex-wrap:wrap;border-top:1px solid #e2e8f0;padding:.4rem .65rem}
.sbw-app{display:flex;align-items:center;gap:.35rem;flex:1 1 auto;min-width:130px}.sbw-app>span{font-size:1.1rem}.sbw-app b{display:block;font-size:.82rem}.sbw-app small{color:#64748b;font-size:.72rem}
.sbw-acts{display:flex;gap:.35rem;flex:1 1 auto;justify-content:flex-end}
.sbw-b{border:0;border-radius:99px;padding:.45rem .85rem;font-weight:800;font-size:.84rem;font-family:inherit;color:#fff;cursor:pointer;min-height:36px;box-shadow:inset 0 -2px 0 rgba(0,0,0,.18);transition:transform .15s}
.sbw-know{background:linear-gradient(180deg,#22c55e,#15803d)}.sbw-learn{background:linear-gradient(180deg,#a855f7,#7e22ce)}.sbw-b.on{outline:3px solid #fde047}.sbw-b.pop{transform:scale(1.08)}
.sbw-quiz{background:#fff;border-radius:10px;padding:.55rem}.sbw-q{margin:0 0 .4rem;font-weight:700;font-size:.92rem}.sbw-qnote{margin:0;color:#64748b}
.sbw-opts{display:grid;gap:.35rem}.sbw-opt{display:flex;gap:.45rem;align-items:center;text-align:start;border:1.5px solid #cbd5e1;background:#f8fafc;border-radius:10px;padding:.45rem .6rem;font:inherit;font-size:.95rem;cursor:pointer;color:#0f172a;min-height:40px}
.sbw-opt b{flex:none;width:1.4rem;height:1.4rem;border-radius:50%;background:#e0e7ff;color:#3730a3;display:inline-flex;align-items:center;justify-content:center;font-size:.76rem}
.sbw-opt:hover:not([disabled]){border-color:#6366f1}.sbw-opt.right{border-color:#16a34a;background:#dcfce7}.sbw-opt.wrong{border-color:#dc2626;background:#fee2e2}
.sbw-fb{margin-top:.35rem;border-radius:10px;padding:.45rem .6rem;font-weight:600;font-size:.86rem}.sbw-fb.ok{background:#dcfce7;color:#14532d}.sbw-fb.no{background:#fee2e2;color:#7f1d1d}
.sbw-foot{display:flex;align-items:center;gap:.4rem;padding-bottom:.4rem}
.sbw-nav{border:2px solid #cbd5e1;background:#fff;border-radius:50%;width:40px;height:40px;font-size:1rem;cursor:pointer;color:#1e3a8a;flex:none}.sbw-nav:disabled{opacity:.4}
.sbw-count{font-size:.76rem;color:#64748b;flex:1;text-align:center}
.sbw-next{flex:2;border:0;border-radius:12px;min-height:42px;font-weight:800;font-size:.96rem;font-family:inherit;color:#fff;background:linear-gradient(180deg,#2563eb,#1d4ed8);cursor:pointer;box-shadow:inset 0 -2px 0 rgba(0,0,0,.2)}.sbw-next:disabled{opacity:.45;cursor:default}
#sbwb{position:fixed;inset:0;z-index:10070;background:rgba(15,23,42,.62);display:flex;align-items:flex-end;justify-content:center}
.sbwb-card{background:#f1f5f9;width:min(720px,100%);height:100%;overflow:auto;-webkit-overflow-scrolling:touch;padding:.6rem .55rem calc(.6rem + env(safe-area-inset-bottom,0px))}
@media (min-width:760px){#sbwb{align-items:center}.sbwb-card{height:94%;border-radius:20px;padding:.8rem}}
body.sbwb-lock{overflow:hidden}body.sbwb-lock .ut-root{z-index:10090!important}
.sbw-bank{padding:0 0 .5rem}
.sbw-pagehead{display:none}
@media (max-width:520px){
  .sbw-boxes,.sbw-boxes.n2{grid-template-columns:1fr;gap:.25rem}
  .sbw-box{display:grid;grid-template-columns:74px 1fr;text-align:start;align-items:center}
  .sbw-box-h{grid-row:1/span 2;flex-direction:column;justify-content:center;height:100%;min-height:36px;font-size:.72rem;padding:.2rem}
  .sbw-mean{font-size:1.02rem;padding:.2rem .4rem .1rem}
  .sbw-use{margin:0 .35rem .25rem;font-size:.72rem}
  .sbw-acts{width:100%}
  .sbw-b{flex:1;padding:.4rem .4rem;font-size:.8rem;min-height:34px}
}
@media (max-width:380px){
  .sbw-lang{width:26px;height:26px;font-size:.75rem}
  .sbw-mode{font-size:.7rem;padding:.2rem .35rem}
  .sbw-ph{gap:.25rem;padding:.35rem .45rem}
}
@media print{#sbwb{display:none}}`;
  function addCss() { if (document.getElementById('sbw-css')) return; const s = document.createElement('style'); s.id = 'sbw-css'; s.textContent = CSS; document.head.appendChild(s); }

  window.SBWordBank = {counts, wordsOf, openPosts, mount, page, mark, setMark, tally, index, langs: INFO, postHtml};
})();
