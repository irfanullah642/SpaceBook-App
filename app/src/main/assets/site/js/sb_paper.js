/* sb_paper.js — SpaceBook Paper Studio: the complete paper making system (redesign of 2026-11-24, Irfan's spec "AI Paper Making System").
 *
 *   STEP 1  Class, Course (Government | Private + the private course), Subject      — from the books (DATA in js/app.js), nothing hard-coded
 *   STEP 2  Designing method: Print generated questions only | Board Design | My Own Design
 *   STEP 3  Question types (language types only for English, Urdu, Pashto, Arabic)   — Board Design: the board-paper template instead
 *   STEP 4  Configure: total questions, questions to attempt, marks each, total = attempt × marks; sections (My Own Design: add, rename, reorder)
 *   STEP 5  Question banks: two panels, slots + bank on the left (search, chapter, topic, source, random, replace), the live A4 paper on the right
 *   STEP 6  Exam details + validation, then the full-screen Word-like editor (sbpe-*): formatting, tables, images, find/replace, page setup,
 *           headers/footers, page numbers, page breaks, RTL; Edit and Pages views
 *   STEP 7  Print or download the PDF (the same paginated pages the editor shows), save draft / final
 *   Paper History: saved papers (api/papers.php, account) — open, edit, duplicate, new from existing, delete.
 *
 * Questions are the books' own records, never invented: content/testbank/clsN.json (textbook exercises; u = -1 are the whole-book Board SLO
 * MCQs) and js/chapter_slo/<class>_<subject>.js (Board SLO-based MCQs / short / long per chapter). Each keeps its id (ref), and the paper
 * stores a copy of the text it printed. A teacher may also type a question of their own; it is labelled "Your own question".
 * Board templates, question types, header templates and exam defaults come from the server (/manage/papers).
 * Access: SBAccess.useQuestion('paper', …) when a paper is printed or downloaded (the first paper is free; the Teacher plan covers its subjects).
 * Public: window.renderPapersView(), window.SBPaper = { open, preset, state }. Old version: backup/papers-old-2026-11-24/. */
(function () {
  // the app's WebView reports 0 for every vh unit; the CSS uses --sbvh (1% of the real window height) there (css/sb_papers_page.css)
  try { const setVh = () => document.documentElement.style.setProperty('--sbvh', (window.innerHeight / 100) + 'px'); setVh(); window.addEventListener('resize', setVh); } catch (e) { /* the browser's own vh is used */ }
  'use strict';
  const API = 'api/papers.php', TB = 'content/testbank/', LS = 'sbPaper:v2', LS_LIST = 'sbPaper:local:v2';
  const STEPS = ['Class & Subject', 'Design method', 'Question types', 'Configure marks', 'Select questions', 'Review & edit', 'Print / PDF'];
  const STEP_ICON = ['🎓', '🧭', '🧩', '⚖️', '📚', '✍️', '🖨️'];

  // ------------------------------------------------------------------ question types (server settings override labels, marks, on/off)
  // id: [icon, group(A|B|C), kind, lang-only]   kind: mcq | tf | fill | match | text | word | write | long
  const TYPE_META = {
    mcq: ['🔘', 'A', 'mcq', false], tf: ['✅', 'A', 'tf', false], fill: ['✏️', 'A', 'fill', false], match: ['🔗', 'A', 'match', false],
    short: ['💬', 'B', 'text', false], long: ['📝', 'C', 'long', false],
    meaning: ['📖', 'B', 'word', true], wordUse: ['🗣️', 'B', 'word', true], syn: ['🟰', 'B', 'word', true], ant: ['↔️', 'B', 'word', true],
    shapes: ['🔷', 'B', 'text', false],
    wordTr: ['🔤', 'B', 'word', true], sentTr: ['🌐', 'B', 'text', true], paraTr: ['📜', 'C', 'text', true], compr: ['🔎', 'B', 'text', true],
    app: ['📨', 'C', 'write', true], story: ['📕', 'C', 'write', true], letter: ['✉️', 'C', 'write', true], essay: ['📃', 'C', 'write', true]
  };
  const TYPE_DEF = {
    mcq: ['MCQs', 1, 'Choose the correct answer.'], short: ['Short Questions', 2, 'Write short answers to the following questions.'],
    long: ['Long Questions', 5, 'Write detailed answers to the following questions.'], fill: ['Fill in the Blanks', 1, 'Fill in the blanks.'],
    tf: ['True / False', 1, 'Write T for a true statement and F for a false one.'], match: ['Matching Columns', 1, 'Match Column A with Column B.'],
    meaning: ['Word Meanings', 1, 'Write the meanings of the following words.'], wordUse: ['Word and Its Use', 1, 'Use the following words in sentences of your own.'],
    syn: ['Synonyms', 1, 'Write the synonyms of the following words.'], ant: ['Antonyms', 1, 'Write the antonyms of the following words.'],
    paraTr: ['Paragraph Translation', 5, 'Translate the following paragraph.'], sentTr: ['Sentence Translation', 1, 'Translate the following sentences.'],
    wordTr: ['Word Translation', 1, 'Translate the following words.'], compr: ['Read a Paragraph and Answer Questions', 2, 'Read the passage carefully and answer the questions.'],
    app: ['Applications', 5, 'Write an application on ONE of the following.'], story: ['Stories', 5, 'Write a story on ONE of the following.'],
    shapes: ['Shapes / Diagram Questions', 3, 'Look at the figure and answer the question.'],
    letter: ['Letters', 5, 'Write a letter on ONE of the following.'], essay: ['Essays', 10, 'Write an essay on ONE of the following.']
  };
  const TYPE_ORDER = ['mcq', 'tf', 'fill', 'match', 'short', 'shapes', 'meaning', 'wordUse', 'syn', 'ant', 'wordTr', 'sentTr', 'compr', 'long', 'paraTr', 'app', 'letter', 'story', 'essay'];
  const typeOn = id => { const t = CFG.types && CFG.types[id]; return !t || t.on !== false; };
  const tLabel = id => (CFG.types && CFG.types[id] && CFG.types[id].label) || (TYPE_DEF[id] || [id])[0];
  const tMarks = id => +((CFG.types && CFG.types[id] && CFG.types[id].marks) ?? (TYPE_DEF[id] || [0, 1])[1]);
  const tInstr = id => (CFG.types && CFG.types[id] && CFG.types[id].instr) || (TYPE_DEF[id] || [0, 0, ''])[2];
  const tIcon = id => (TYPE_META[id] || ['❓'])[0];
  const tKind = id => (TYPE_META[id] || [0, 0, 'text'])[2];
  const tGroup = id => (TYPE_META[id] || [0, 'B'])[1];

  // ------------------------------------------------------------------ state
  // the school's name, board line, address and logo are remembered on this device and start every new paper (the owner, 2026-11-27)
  const savedSchool = () => { try { const v = JSON.parse(localStorage.getItem('sbPaper:school') || '{}'); return v && typeof v === 'object' ? v : {}; } catch (e) { return {}; } };
  // Paper header settings (Irfan, 2026-11-28): the school name, board line, address and logo that come on every new paper, or the plain board heading
  function schoolForHeader() { const v = Object.assign({}, savedSchool()); if (v.hmode === 'board') { v.school = ''; v.logo = ''; v.address = ''; } delete v.hmode; return v; }
  function setSchool(patch) { try { const v = Object.assign({}, savedSchool(), patch); localStorage.setItem('sbPaper:school', JSON.stringify(v)); return true; } catch (e) { return false; } }
  const blankHeader = () => Object.assign({ board: '', school: '', exam: '', session: '', address: '', instructions: '', date: '', time: '', logo: '', showStudent: true, headerId: 0 }, schoolForHeader());
  const fresh = () => ({
    v: 2, id: 0, localId: 'p' + Date.now().toString(36), title: '', status: 'draft', step: 1, maxStep: 1,
    cls: '', course: 'government', series: '', sid: '', sname: '',
    method: '', tplId: 0, types: [], sections: [], header: blankHeader(), doc: null, docStale: true, seed: 1, gen: null
  });
  let S = fresh();
  const UI = { sec: 0, q: '', ch: 'all', src: 'all', topic: 'all', fq: 'all', figOpen: false, figs: null, figsSid: '', figT: 'all', figSel: '', figCh: {}, picked: {}, replace: null, open: {}, view: 'bank', zoom: 0.62, msg: '', busy: '', history: null, signedIn: null, ownOpen: false };
  const CFG = { types: null, templates: [], headers: [], exam: {}, offer: { classesOff: [], seriesOff: [], privateOn: true }, loaded: false };
  const SHARDS = {}, BANK = {};
  let INDEX = null;

  // ------------------------------------------------------------------ helpers
  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const strip = v => String(v == null ? '' : v).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
  // plain-text equations ("x^{2}+5x+6", "t_{1}", "10^25", "\sqrt{x}") that were stored without $ ... $ are typeset like the rest of the maths
  const MATHTOK = /\^\{|\^[0-9A-Za-z]|_\{|[A-Za-z0-9)]_[0-9]|[A-Za-z0-9)]_[A-Za-z](?![A-Za-z0-9])|\\[A-Za-z]{2,}/;
  const texify = txt => {
    const s = String(txt == null ? '' : txt);
    if (s.indexOf('$') >= 0 || s.indexOf('<') >= 0 || !MATHTOK.test(s)) return s;
    return s.replace(/\S+/g, tok => {
      const m = /^(.*?)([.,;:?!]*)$/.exec(tok), core = m[1], tail = m[2];
      if (!core || !MATHTOK.test(core) || /[A-Za-z]{12,}/.test(core.replace(/\\[A-Za-z]+/g, ''))) return tok;      // a long word is prose, not a formula
      return '$' + core.replace(/\^(\d+)(?!\})/g, '^{$1}') + '$' + tail;
    });
  };
  const fmt = t => { try { return window.MATH6_READER ? window.MATH6_READER.inline(texify(t), false) : esc(t); } catch (e) { return esc(t); } };
  const rich = t => { const s = String(t == null ? '' : t); return /<(p|ul|ol|li|b|br|strong|em|i|sub|sup)\b/i.test(s) ? s.replace(/<(?!\/?(p|ul|ol|li|b|br|strong|em|i|sub|sup)\b)[^>]*>/gi, '') : fmt(s).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/\n/g, '<br>'); };
  const ARABIC = /[؀-ۿ]/g, LATIN = /[A-Za-z]/g;
  const isRtl = t => { const s = strip(t).replace(/\$[^$]*\$/g, ' '); return (s.match(ARABIC) || []).length > (s.match(LATIN) || []).length; };
  const dirOf = t => isRtl(t) ? 'rtl' : 'ltr';
  const data = () => (typeof DATA !== 'undefined' && DATA) ? DATA : { subjects: {}, classes: [], series: {} };
  const clsNum = id => +(String(id).match(/\d+/) || [0])[0];
  const clsName = id => { const c = (data().classes || []).find(x => x.id === id); return c ? c.name : 'Class ' + clsNum(id); };
  const subjKey = sid => String(sid || '').replace(/^cls\d+-/, '');
  const LANG_KEYS = /^(mun-)?(eng|english|urdu|ugram|gram|pashto|pashtu|arabic|arab)$/i;
  const isLang = (sid, name) => LANG_KEYS.test(subjKey(sid)) || /\b(english|urdu|pashto|arabic)\b/i.test(String(name || '')) && !/quran|islam/i.test(String(name || ''));
  const toRoman = n => { const r = [['x', 10], ['ix', 9], ['v', 5], ['iv', 4], ['i', 1]]; let s = ''; for (const [k, v] of r) while (n >= v) { s += k; n -= v; } return s; };
  const urNum = n => String(n).replace(/\d/g, d => '۰۱۲۳۴۵۶۷۸۹'[d]);
  const rnd = seed => { let s = (seed >>> 0) || 1; return () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; }; };
  const uid = () => Math.random().toString(36).slice(2, 9);
  const norm = t => strip(t).toLowerCase().replace(/[^a-z0-9؀-ۿ]+/g, ' ').trim();
  const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
  const mk = n => n + (+n === 1 ? " mark" : " marks");
  const lsGet = (k, d) => { try { const v = JSON.parse(localStorage.getItem(k)); return v == null ? d : v; } catch (e) { return d; } };
  const lsSet = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); return true; } catch (e) { return false; } };
  const inApp = () => !!(window.SBHost || /SpaceBookApp|; wv\)/i.test(navigator.userAgent));

  function toast(m, kind) {
    UI.msg = m;
    let el = document.getElementById('sbpm-toast');
    if (!el) { el = document.createElement('div'); el.id = 'sbpm-toast'; document.body.appendChild(el); }
    el.className = 'sbpm-toast on ' + (kind || '');
    el.textContent = m;
    clearTimeout(toast.t); toast.t = setTimeout(() => { el.className = 'sbpm-toast'; }, 4200);
  }

  async function api(action, body, q) {
    const o = { credentials: 'same-origin', headers: { Accept: 'application/json' } };
    if (body !== undefined) { o.method = 'POST'; o.headers['Content-Type'] = 'application/json'; o.body = JSON.stringify(body); }
    try {
      const r = await fetch(API + '?action=' + action + (q || ''), o);
      const j = await r.json().catch(() => ({ ok: false }));
      if (r.status === 401) UI.signedIn = false;
      return j;
    } catch (e) { return { ok: false, offline: true, error: 'No internet connection. Your paper is kept on this device.' }; }
  }

  async function loadConfig() {
    if (CFG.loaded) return CFG;
    const j = await api('config');
    if (j && j.ok) {
      CFG.types = j.types || null; CFG.templates = j.templates || []; CFG.headers = j.headers || []; CFG.exam = j.exam || {}; CFG.offer = j.offer || CFG.offer;
      UI.signedIn = !!j.signedIn; CFG.loaded = true;
      lsSet('sbPaper:cfg', { types: CFG.types, templates: CFG.templates, headers: CFG.headers.filter(h => !h.mine), exam: CFG.exam, offer: CFG.offer });
    } else {
      const c = lsGet('sbPaper:cfg', null);           // offline: the last configuration this device saw
      if (c) Object.assign(CFG, c);
      CFG.loaded = !!c;
    }
    return CFG;
  }

  // ------------------------------------------------------------------ question banks
  function getJson(url) { return fetch(url).then(r => { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); }); }
  function loadIndex() { return INDEX ? Promise.resolve(INDEX) : getJson(TB + 'index.json').then(j => (INDEX = j)).catch(() => (INDEX = { classes: {}, subjects: {} })); }
  function loadShard(cls) {
    const n = clsNum(cls);
    if (SHARDS[n]) return Promise.resolve(SHARDS[n]);
    return loadIndex().then(ix => ix.classes && ix.classes[n] ? getJson(TB + ix.classes[n].file) : { subjects: {}, items: [] })
      .catch(() => ({ subjects: {}, items: [] })).then(j => (SHARDS[n] = j));
  }
  const SLO_ALIAS = { phy: 'phys', cs: 'comp', ishist: 'islhist', ikhtiari: 'islopt', mq: 'quran', pak: 'pakstudy' };
  const sloCands = (cls, sid) => {
    const key = subjKey(sid), cands = [];
    if (cls === 'cls11' && key === 'isl') cands.push('islc');
    if (SLO_ALIAS[key]) cands.push(SLO_ALIAS[key]);
    cands.push(key);
    return cands.map(k => ({ file: 'js/chapter_slo/' + cls + '_' + k.replace(/-/g, '_') + '.js', name: 'CHAPTER_SLO_' + String(cls).toUpperCase() + '_' + k.toUpperCase().replace(/[^A-Z0-9]/g, '_') }));
  };
  function sloSet(cls, sid) {
    if (window.SBHost && navigator.onLine === false) return null;   // the app offline: a Board SLO file not on the phone would stop the page
    for (const c of sloCands(cls, sid)) {
      try { if (c.name in window) { const g = window[c.name]; if (g && typeof g === 'object' && Object.keys(g).length) return g; } } catch (e) { /* a file that does not load */ }
    }
    return null;
  }
  // a Board SLO file the page does not list (private courses' books): read it once, so its questions are in the bank too
  const SLO_TRIED = {};
  async function loadSloFile(cls, sid) {
    if (!cls || !sid || window.SBHost || sloSet(cls, sid)) return;   // not in the app: a file it lacks would put up its 'missing' screen
    for (const c of sloCands(cls, sid)) {
      if (SLO_TRIED[c.file]) continue;
      SLO_TRIED[c.file] = 1;
      try {
        const r = await fetch(c.file); if (!r.ok) continue;
        const txt = await r.text();
        if (!/CHAPTER_SLO_/.test(txt)) continue;
        const g = new Function(txt + '\n;return typeof ' + c.name + ' !== "undefined" ? ' + c.name + ' : null;')();
        if (g && typeof g === 'object') { window[c.name] = g; return; }
      } catch (e) { /* not there: the bank has the textbook questions only */ }
    }
  }

  // which question types a record of the bank can serve (the book's own record: nothing is rewritten)
  const RX = {
    app: /application|درخواست|درخواست|عرضی/i, letter: /\bletter\b|\bخط\b|ليک|لیک/i, story: /\bstor(y|ies)\b|dialogue|کہانی|کهاني|مکالمہ|کیسه/i,
    essay: /\bessay\b|مضمون|مقاله|مقالہ/i, compr: /comprehension|passage|read the (following|text|para)|stanza|poem|عبارت|اقتباس|بند پڑھ|تشریح/i,
    tr: /translat|ترجمہ|ترجمه|ژباړه/i, meaning: /meaning|vocabulary|معنی|معانی|word list/i, syn: /synonym|same meaning|مترادف|ہم معنی/i,
    ant: /antonym|opposite|متضاد/i, use: /use .*sentence|sentences of your own|جملوں میں استعمال|جملے بنائیں/i
  };
  function typesOf(it, lang) {
    const h = String(it.h || '') + ' ', q = strip(it.q), a = String(it.a == null ? '' : it.a), hq = h + q.slice(0, 90), out = [];
    const y = it.y;
    // an exercise's own heading or direction line stored as a record ("Translate the following passage …:") is not a question
    if (y !== 'mcq' && (/:\s*$/.test(q) && q.length < 140 || /^(translate|read the following|answer the following|fill in the blanks|choose the|match the|write the following)\b/i.test(q) && q.length < 90 || /^[A-H]\.\s.*\(Page \d+\)$/.test(q))) return out;
    if (y === 'mcq') {
      if (Array.isArray(it.o) && it.o.length >= 2 && Number.isInteger(it.a) && it.a >= 0 && it.a < it.o.length) {
        out.push('mcq');
        if (q.length <= 110 && strip(it.o[it.a]).length <= 48) out.push('match');
      }
      return out;
    }
    if (y === 'tf') return ['tf'];
    if (y === 'fill') { out.push('fill'); if (lang && RX.tr.test(h)) out.push('sentTr'); return out; }
    if (y === 'lang') {
      const words = q.split(/\s+/).length, word = words <= 4 && q.length <= 40;   // word types take words and short phrases only
      if (word) {
        if (RX.syn.test(h) || /synonym/i.test(a)) out.push('syn');
        if (RX.ant.test(h) || /antonym/i.test(a)) out.push('ant');
        if (RX.meaning.test(h) || /^(word|meaning)\b/i.test(a) || lang) out.push('meaning');
        out.push('wordUse', 'wordTr');
      } else if (words > 3) out.push('short');                  // grammar "do as directed" sentences
      return out;
    }
    // short, long, num, task
    if (lang) {
      // a writing task: its exercise heading says so, or the question asks to write one ("Write a letter to …", "خط لکھیں")
      const task = t => RX[t].test(h) || /^(write|draft|compose)\b|لکھیں|لکھئے/i.test(q) && RX[t].test(q.slice(0, 120));
      if (task('app')) out.push('app');
      if (task('letter') && !out.includes('app')) out.push('letter');
      if (task('story')) out.push('story');
      if (task('essay')) out.push('essay');
      if (RX.compr.test(hq)) out.push('compr');
      if (RX.tr.test(hq)) out.push(q.length > 220 ? 'paraTr' : 'sentTr');
    }
    if (/\b(figure|fig\.|diagram|draw|sketch|label the|shape|triangle|rectangle|square|circle|polygon|parallelogram|trapezium|rhombus|angle|graph|map|flow ?chart|cylinder|cone|sphere|cube)\b|شکل|خاکہ/i.test(q)) out.push('shapes');
    if (y === 'long') out.push('long');
    else if (y === 'task') out.push(q.length > 260 ? 'long' : 'short');
    else out.push('short');                                       // short and numerical questions
    return out;
  }

  // every question of one class + subject, by type: {type: [rec]}; rec = {ref, type, q, q2, o, a, ans, ch, src, topic, pg}
  function buildBank(cls, sid) {
    const key = cls + '|' + sid;
    if (BANK[key]) return BANK[key];
    const sh = SHARDS[clsNum(cls)] || { subjects: {}, items: [] };
    const meta = (sh.subjects || {})[sid] || {};
    const chapters = (meta.chapters || []).map(c => String(c));
    const lang = isLang(sid, S.sname);
    const out = {}, seen = {};
    const put = (type, rec) => {
      const k = type + '|' + norm(rec.q) + '|' + (rec.o ? norm(rec.o.join('|')) : '');
      if (!norm(rec.q) || seen[k]) return;                       // the same question twice in the bank is offered once
      seen[k] = 1;
      (out[type] = out[type] || []).push(Object.assign({ type }, rec));
    };
    (sh.items || []).forEach((it, k) => {
      if (it.s !== sid || it.q == null || !String(it.q).trim()) return;
      const rec = {
        ref: 't:' + (it.i || k), q: it.q, q2: it.q2 || '', o: Array.isArray(it.o) ? it.o : null, a: it.a, ans: Array.isArray(it.o) && Number.isInteger(it.a) ? it.o[it.a] : (it.a == null ? '' : String(it.a)),
        ch: it.u, src: it.u < 0 ? 'slo' : 'exercise', topic: String(it.h || '').replace(/\s+/g, ' ').trim().slice(0, 80), pg: it.pg || 0
      };
      typesOf(it, lang).forEach(t => put(t, rec));
    });
    // Board SLO-based questions written per chapter (js/chapter_slo)
    const slo = sloSet(cls, sid);
    if (slo) {
      Object.keys(slo).forEach(num => {
        const set = slo[num] || {};
        let ch = chapters.findIndex(c => c.split(/\s+/)[0] === String(num));
        if (ch < 0) ch = (+num || 1) - 1;
        (set.m || []).forEach((m, i) => {
          if (!Array.isArray(m) || !Array.isArray(m[1]) || !Number.isInteger(m[2])) return;
          const rec = { ref: 's:' + num + ':m:' + i, q: m[0], o: m[1], a: m[2], ans: m[1][m[2]], ch, src: 'slo', topic: 'Board SLO-based' };
          put('mcq', rec);
          if (strip(m[0]).length <= 110 && strip(m[1][m[2]]).length <= 48) put('match', rec);
        });
        ['s', 'l'].forEach(kind => (set[kind] || []).forEach((m, i) => {
          if (!Array.isArray(m) || !m[0]) return;
          const rec = { ref: 's:' + num + ':' + kind + ':' + i, q: m[0], ans: m[1] || '', ch, src: 'slo', topic: 'Board SLO-based' };
          const fake = { y: kind === 's' ? 'short' : 'long', q: m[0], h: '' };
          typesOf(fake, lang).forEach(t => put(t, rec));
        }));
      });
    }
    const chName = i => i < 0 ? 'Whole book (Board SLO)' : (chapters[i] ? (chapters[i].replace(/[؀-ۿ].*$/, '').replace(/[\s(\-–:]+$/, '').trim() || chapters[i]) : 'Chapter ' + (i + 1));
    Object.values(out).forEach(list => list.forEach(r => { r.chName = chName(r.ch); }));
    return (BANK[key] = { types: out, chapters, chName });
  }
  const bank = () => (S.cls && S.sid) ? buildBank(S.cls, S.sid) : { types: {}, chapters: [], chName: () => '' };
  const poolOf = type => bank().types[type] || [];
  const recByRef = (type, ref) => poolOf(type).find(r => r.ref === ref);

  // ------------------------------------------------------------------ catalogue (classes, courses, subjects)
  function classList() {
    const off = (CFG.offer && CFG.offer.classesOff) || [];
    const ix = INDEX && INDEX.classes ? INDEX.classes : null;
    return (data().classes || []).filter(c => !off.includes(c.id) && (!ix || ix[clsNum(c.id)] || hasPrivate(c.id)));
  }
  function seriesList(cls) {
    const off = (CFG.offer && CFG.offer.seriesOff) || [];
    if (CFG.offer && CFG.offer.privateOn === false) return [];
    return Object.keys(data().series || {}).filter(id => !off.includes(id) && ((data().subjects || {})[cls] || []).some(s => s.series === id))
      .map(id => ({ id, name: (data().series[id] || {}).name || id, line: (data().series[id] || {}).line || '', publisher: (data().series[id] || {}).publisher || '' }));
  }
  const hasPrivate = cls => ((data().subjects || {})[cls] || []).some(s => s.series);
  function subjectList() {
    const all = (data().subjects || {})[S.cls] || [];
    return S.course === 'private' ? all.filter(s => s.series === S.series) : all.filter(s => !s.series);
  }
  const subjCount = sid => { const s = INDEX && INDEX.subjects && INDEX.subjects[sid]; return s && s.n ? Object.values(s.n).reduce((a, b) => a + b, 0) : 0; };

  // ------------------------------------------------------------------ sections
  function templatesFor() {
    const key = subjKey(S.sid);
    const mine = CFG.templates.filter(t => t.cls === S.cls && t.active !== false);
    const fit = mine.filter(t => (t.subjects || []).some(x => x === key || key.endsWith('-' + x)));
    return { fit, other: mine.filter(t => !fit.includes(t)) };
  }
  const secTotal = s => (+s.attempt || 0) * (+s.marks || 0);
  const paperTotal = () => S.sections.reduce((t, s) => t + secTotal(s), 0);
  const filled = s => s.items.filter(Boolean).length;
  const allQuestions = () => S.sections.reduce((t, s) => t + filled(s), 0);
  function resize(sec, n) {
    n = clamp(+n || 0, 0, 200);
    if (sec.items.length > n) sec.items = sec.items.slice(0, n);
    while (sec.items.length < n) sec.items.push(null);
    sec.total = n;
    if (sec.attempt > n) sec.attempt = n;
  }
  function newSection(type, over) {
    const s = Object.assign({ k: uid(), type, title: tLabel(type), instr: tInstr(type), sec: tGroup(type), time: '', total: 0, attempt: 0, marks: tMarks(type), items: [], locked: false, src: 'all' }, over || {});
    const n = s.total || (type === 'mcq' ? 10 : ['essay', 'app', 'letter', 'story', 'paraTr'].includes(type) ? 2 : type === 'long' ? 3 : 5);
    s.items = []; resize(s, n);
    if (!over || over.attempt == null) s.attempt = ['essay', 'app', 'letter', 'story'].includes(type) ? 1 : n;
    return s;
  }
  function sectionsFromTypes() {
    const keep = {};
    S.sections.forEach(s => { if (!keep[s.type]) keep[s.type] = s; });
    S.sections = S.types.slice().sort((a, b) => TYPE_ORDER.indexOf(a) - TYPE_ORDER.indexOf(b)).map(t => keep[t] || newSection(t));
  }
  function sectionsFromTemplate(t) {
    S.tplId = t.id;
    S.sections = (t.parts || []).map(p => {
      const s = newSection(p.type, { sec: p.sec || 'B', title: p.label || tLabel(p.type), instr: p.instr || '', time: p.time || '', marks: +p.marks || 0, total: +p.total || 1, attempt: +p.attempt || +p.total || 1, locked: true });
      s.attempt = clamp(+p.attempt || s.total, 1, s.total);
      return s;
    });
    if (!S.header.board) S.header.board = t.board || '';
    if (!S.header.time) S.header.time = t.time || '';
  }
  const curTpl = () => CFG.templates.find(t => t.id === S.tplId) || null;

  // ------------------------------------------------------------------ validation (step 6/7 and before printing)
  function validate(full) {
    const err = [], warn = [];
    if (!S.cls || !S.sid) err.push('Choose the class and the subject (Step 1).');
    if (!S.method) err.push('Choose a designing method (Step 2).');
    if (!S.sections.length) err.push(S.method === 'board' ? 'Choose a board-paper template (Step 3).' : 'Choose at least one question type (Step 3).');
    const seen = {};
    S.sections.forEach((s, i) => {
      const name = '“' + (strip(s.title) || tLabel(s.type)) + '”';
      if (!s.total) err.push(name + ': set the number of questions.');
      if (!(+s.attempt >= 1) || +s.attempt > s.total) err.push(name + ': questions to attempt must be between 1 and ' + s.total + '.');
      if (!(+s.marks > 0)) err.push(name + ': set the marks of each question.');
      const f = filled(s);
      if (!f) err.push(name + ' is empty: select its questions (Step 5).');
      else if (f < s.total) (S.method === 'board' ? err : warn).push(name + ': ' + (s.total - f) + ' of ' + s.total + ' question slots are still empty.');
      s.items.forEach(it => {
        if (!it) return;
        const k = norm(it.q);
        if (seen[k]) err.push('The same question is in the paper twice: “' + strip(it.q).slice(0, 60) + '…”');
        seen[k] = 1;
      });
      if (S.method === 'board') {
        const t = curTpl(), p = t && t.parts[i];
        if (t && (!p || p.total !== s.total || +p.attempt !== +s.attempt || +p.marks !== +s.marks)) err.push(name + ' does not match the board template any more.');
      }
    });
    if (full && +S.header.target > 0 && +S.header.target !== paperTotal()) err.push('The paper adds up to ' + paperTotal() + ' marks, but the expected total is ' + S.header.target + '. Change the marks (Step 4) or the expected total (Step 6).');
    if (S.method === 'board' && S.tplId && !curTpl()) warn.push('The board template of this paper was switched off by the administrator; its design is kept.');
    const h = S.header;
    if (!strip(h.board) && !strip(h.school)) warn.push('Add the board or school name (exam details).');
    if (!strip(h.exam)) warn.push('Add the examination name (exam details).');
    if (!strip(h.time)) warn.push('Add the time allowed (exam details).');
    if (full && S.doc && S.doc.overflow) warn.push('Something on page ' + S.doc.overflow + ' is taller than one page and may be cut: add a page break or make it smaller in the editor.');
    if (full && S.doc && S.docStale === true && S.doc.edited) warn.push('You changed questions after editing the paper. Open the editor and choose “Rebuild from questions” to bring them in (your edits will be replaced).');
    return { err, warn, ok: !err.length };
  }

  // ------------------------------------------------------------------ persistence (draft on this device, account on the server)
  function snapshot() { return JSON.parse(JSON.stringify(S)); }
  function keepLocal() { lsSet(LS, { at: Date.now(), state: snapshot() }); }
  function restoreLocal() { const v = lsGet(LS, null); return v && v.state && v.state.v === 2 ? v.state : null; }
  function localList() { return lsGet(LS_LIST, []); }
  function saveLocalCopy(status) {
    const list = localList().filter(p => p.localId !== S.localId);
    list.unshift({ localId: S.localId, title: S.title || autoTitle(), status, method: S.method, cls: S.cls, subjectName: S.sname, totalMarks: paperTotal(), questions: allQuestions(), updatedAt: new Date().toISOString(), state: snapshot() });
    return lsSet(LS_LIST, list.slice(0, 40));
  }
  const autoTitle = () => [S.sname, clsName(S.cls), (S.header.exam || 'Paper')].filter(Boolean).join(' · ');
  async function save(status) {
    S.status = status || S.status || 'draft';
    if (!S.title) S.title = autoTitle();
    keepLocal();
    const body = { id: S.id || 0, title: S.title, status: S.status, method: S.method, cls: S.cls, course: S.course, series: S.series, subject: S.sid, subjectName: S.sname, totalMarks: paperTotal(), questions: allQuestions(), state: Object.assign(snapshot(), { doc: null }), doc: S.doc };
    UI.busy = 'save'; paintBusy();
    const j = await api('save', body);
    UI.busy = ''; paintBusy();
    if (j && j.ok && j.paper) { S.id = j.paper.id; keepLocal(); UI.history = null; toast((S.status === 'final' ? 'Saved as final' : 'Draft saved') + ' to your account · Paper History', 'ok'); return true; }
    saveLocalCopy(S.status);
    if (j && j.signIn) toast('Saved on this device. Sign in to keep your papers in your account.', 'warn');
    else toast((j && j.error) || 'Saved on this device.', 'warn');
    return false;
  }

  // ------------------------------------------------------------------ the paper (HTML shared by the live preview, the editor and print)
  const LETTERS = ['A', 'B', 'C', 'D', 'E', 'F'];
  // ------------------------------------------------------------------ the paper's medium (the owner, 2026-11-27)
  // Headings, question-type titles, instructions and header labels follow the medium of the paper: English, اردو, پښتو or العربية.
  // "Auto" reads it from the subject (Urdu / Pashto / Arabic books) and from the script of the questions. Texts the teacher typed himself are never changed.
  const MEDIA = [['auto', 'Auto'], ['en', 'English'], ['ur', 'اردو'], ['ps', 'پښتو'], ['ar', 'العربية']];
  const URN = { ur: '۰۱۲۳۴۵۶۷۸۹', ps: '۰۱۲۳۴۵۶۷۸۹', ar: '٠١٢٣٤٥٦٧٨٩' };
  const ARSCRIPT = /[؀-ۿݐ-ݿ]/;
  function paperMedium() {
    const m = (S.setup && S.setup.medium) || (S.doc && S.doc.setup && S.doc.setup.medium) || 'auto';
    if (m !== 'auto') return m;
    const key = subjKey(S.sid) + ' ' + (S.sname || '');
    if (/pashto|پښتو/i.test(key)) return 'ps';
    if (/arabic|quran|قرآن|عربی/i.test(key)) return 'ar';
    if (/urdu|ugram|اردو/i.test(key)) return 'ur';
    let all = 0, rtl = 0, ps = 0;
    S.sections.forEach(s => s.items.forEach(it => { if (!it) return; all++; if (isRtl(it.q)) { rtl++; if (/[ټډړږښڼګ]/.test(it.q)) ps++; } }));
    if (all && rtl * 2 > all) return ps * 4 > rtl ? 'ps' : 'ur';
    return isRtl(S.sname) ? 'ur' : 'en';
  }
  const isRtlPaper = () => paperMedium() !== 'en';
  const mNum = n => { const m = paperMedium(); return m === 'en' ? String(n) : String(n).replace(/\d/g, d => URN[m][d]); };
  const L10N = {
    en: { SECTION: 'SECTION', section: 'Section', time: 'Time', marksW: 'Marks', instr: 'Instructions:', cls: 'Class', subject: 'Subject', course: 'Course', govt: 'Government course', priv: 'Private course',
      allowed: 'Time Allowed', total: 'Total Marks', date: 'Date', student: 'Student Name', roll: 'Roll No.', sec: 'Section', exam: 'Examination', end: '— The End —', q: 'Q.' },
    ur: { SECTION: 'حصہ', section: 'حصہ', time: 'وقت', marksW: 'نمبر', instr: 'ہدایات:', cls: 'جماعت', subject: 'مضمون', course: 'نصاب', govt: 'سرکاری نصاب', priv: 'نجی نصاب',
      allowed: 'وقت', total: 'کل نمبر', date: 'تاریخ', student: 'نامِ طالب علم', roll: 'رول نمبر', sec: 'سیکشن', exam: 'امتحان', end: '— ختم شد —', q: 'سوال ' },
    ps: { SECTION: 'برخه', section: 'برخه', time: 'وخت', marksW: 'نمرې', instr: 'لارښوونې:', cls: 'ټولګی', subject: 'مضمون', course: 'نصاب', govt: 'دولتي نصاب', priv: 'خصوصي نصاب',
      allowed: 'وخت', total: 'ټولې نمرې', date: 'نېټه', student: 'د زده کوونکي نوم', roll: 'رول نمبر', sec: 'برخه', exam: 'ازموینه', end: '— پای —', q: 'پوښتنه ' },
    ar: { SECTION: 'القسم', section: 'القسم', time: 'الزمن', marksW: 'الدرجات', instr: 'تعليمات:', cls: 'الصف', subject: 'المادة', course: 'المنهج', govt: 'المنهج الحكومي', priv: 'المنهج الخاص',
      allowed: 'الزمن المسموح', total: 'الدرجة الكلية', date: 'التاريخ', student: 'اسم الطالب', roll: 'رقم الجلوس', sec: 'الشعبة', exam: 'الامتحان', end: '— انتهى —', q: 'السؤال ' }
  };
  const lx = k => (L10N[paperMedium()] || L10N.en)[k];
  // class, subject, section letters and the time line in the language of the paper (the standard names only; anything the teacher typed stays as typed)
  const CLS_TR = {
    ur: ['', 'اول', 'دوم', 'سوم', 'چہارم', 'پنجم', 'ششم', 'ہفتم', 'ہشتم', 'نہم', 'دہم', 'گیارہویں', 'بارہویں'],
    ps: ['', 'لومړی', 'دوهم', 'دریم', 'څلورم', 'پنځم', 'شپږم', 'اووم', 'اتم', 'نهم', 'لسم', 'یوولسم', 'دولسم'],
    ar: ['', 'الأول', 'الثاني', 'الثالث', 'الرابع', 'الخامس', 'السادس', 'السابع', 'الثامن', 'التاسع', 'العاشر', 'الحادي عشر', 'الثاني عشر']
  };
  const SUBJ_TR = {
    ur: [[/general science/i, 'عمومی سائنس'], [/math/i, 'ریاضی'], [/physics/i, 'طبیعیات'], [/chem/i, 'کیمیا'], [/bio/i, 'حیاتیات'], [/english/i, 'انگریزی'], [/urdu/i, 'اردو'], [/pashto/i, 'پشتو'], [/arabic/i, 'عربی'],
      [/quran/i, 'مطالعۂ قرآن'], [/islam/i, 'اسلامیات'], [/computer/i, 'کمپیوٹر سائنس'], [/pak/i, 'مطالعہ پاکستان'], [/health/i, 'صحت و جسمانی تعلیم'], [/art|drawing/i, 'آرٹ اور ماڈل ڈرائنگ'], [/geograph/i, 'جغرافیہ'], [/history/i, 'تاریخ'], [/social/i, 'معاشرتی علوم'], [/science/i, 'سائنس']],
    ps: [[/general science/i, 'عمومي ساینس'], [/math/i, 'ریاضي'], [/physics/i, 'فزیک'], [/chem/i, 'کیمیا'], [/bio/i, 'بیولوجي'], [/english/i, 'انګلیسي'], [/urdu/i, 'اردو'], [/pashto/i, 'پښتو'], [/arabic/i, 'عربي'],
      [/quran/i, 'د قرآن مطالعه'], [/islam/i, 'اسلامیات'], [/computer/i, 'کمپیوټر ساینس'], [/pak/i, 'پاکستاني مطالعات'], [/health/i, 'روغتیا او جسماني روزنه'], [/art|drawing/i, 'هنر او ماډل انځورګري'], [/geograph/i, 'جغرافیه'], [/history/i, 'تاریخ'], [/social/i, 'ټولنیز علوم'], [/science/i, 'ساینس']],
    ar: [[/general science/i, 'العلوم العامة'], [/math/i, 'الرياضيات'], [/physics/i, 'الفيزياء'], [/chem/i, 'الكيمياء'], [/bio/i, 'الأحياء'], [/english/i, 'اللغة الإنجليزية'], [/urdu/i, 'اللغة الأردية'], [/pashto/i, 'اللغة البشتوية'], [/arabic/i, 'اللغة العربية'],
      [/quran/i, 'دراسة القرآن'], [/islam/i, 'الدراسات الإسلامية'], [/computer/i, 'علوم الحاسوب'], [/pak/i, 'دراسات باكستان'], [/health/i, 'الصحة والتربية البدنية'], [/art|drawing/i, 'الفن والرسم'], [/geograph/i, 'الجغرافيا'], [/history/i, 'التاريخ'], [/social/i, 'الدراسات الاجتماعية'], [/science/i, 'العلوم']]
  };
  const SEC_LETTER = { ur: { A: 'الف', B: 'ب', C: 'ج', D: 'د', E: 'ہ' }, ps: { A: 'الف', B: 'ب', C: 'ج', D: 'د', E: 'ه' }, ar: { A: 'أ', B: 'ب', C: 'ج', D: 'د', E: 'هـ' } };
  const TIME_TR = {
    ur: [[/\bSections\b/g, 'حصے'], [/\bSection\b/g, 'حصہ'], [/\band\b/g, 'اور'], [/\bminutes?\b/g, 'منٹ'], [/\bhours\b/g, 'گھنٹے'], [/\bhour\b/g, 'گھنٹہ']],
    ps: [[/\bSections\b/g, 'برخې'], [/\bSection\b/g, 'برخه'], [/\band\b/g, 'او'], [/\bminutes?\b/g, 'دقیقې'], [/\bhours\b/g, 'ساعتونه'], [/\bhour\b/g, 'ساعت']],
    ar: [[/\bSections\b/g, 'الأقسام'], [/\bSection\b/g, 'القسم'], [/\band\b/g, 'و'], [/\bminutes?\b/g, 'دقيقة'], [/\bhours\b/g, 'ساعات'], [/\bhour\b/g, 'ساعة']]
  };
  function clsTr(id) {
    const m = paperMedium(), n = clsNum(id);
    return m === 'en' || !n || !(CLS_TR[m] || [])[n] ? clsName(id) : CLS_TR[m][n];
  }
  function subjTr(name) {
    const m = paperMedium(), list = SUBJ_TR[m];
    if (!list || ARSCRIPT.test(name || '')) return name;
    const hit = list.find(x => x[0].test(name || ''));
    return hit ? hit[1] : name;
  }
  const secLetter = L => { const m = paperMedium(); return m !== 'en' && SEC_LETTER[m] && SEC_LETTER[m][L] ? SEC_LETTER[m][L] : L; };
  function timeTr(txt) {
    const m = paperMedium(), rules = TIME_TR[m];
    if (!rules || !txt || ARSCRIPT.test(txt)) return txt;
    let r = String(txt);
    rules.forEach(x => { r = r.replace(x[0], x[1]); });
    r = r.replace(/\b([A-E])\b/g, (a, L) => secLetter(L));                   // "Section A" -> "حصہ الف"
    return r.replace(/\d+/g, mNum);
  }
  const qTag = n => paperMedium() === 'en' ? 'Q.' + n : lx('q') + mNum(n);
  const TITLES = {
    ur: { mcq: 'کثیر الانتخابی سوالات', tf: 'درست / غلط', fill: 'خالی جگہیں پُر کریں', match: 'کالم ملائیں', short: 'مختصر سوالات', long: 'تفصیلی سوالات', shapes: 'شکل / خاکہ کے سوالات', meaning: 'الفاظ کے معنی', wordUse: 'الفاظ کا استعمال',
      syn: 'مترادفات', ant: 'متضاد الفاظ', paraTr: 'عبارت کا ترجمہ', sentTr: 'جملوں کا ترجمہ', wordTr: 'الفاظ کا ترجمہ', compr: 'عبارت پڑھ کر سوالات کے جوابات دیں', app: 'درخواستیں', story: 'کہانیاں', letter: 'خطوط', essay: 'مضامین' },
    ps: { mcq: 'څو انتخابي پوښتنې', tf: 'سم / ناسم', fill: 'تشې ډکې کړئ', match: 'ستنې سره ولګوئ', short: 'لنډې پوښتنې', long: 'اوږدې پوښتنې', shapes: 'د شکل / انځور پوښتنې', meaning: 'د ټکو معنا', wordUse: 'د ټکو استعمال',
      syn: 'مترادف ټکي', ant: 'متضاد ټکي', paraTr: 'د عبارت ژباړه', sentTr: 'د جملو ژباړه', wordTr: 'د ټکو ژباړه', compr: 'عبارت ولولئ او پوښتنو ته ځواب ورکړئ', app: 'غوښتنلیکونه', story: 'کیسې', letter: 'لیکونه', essay: 'مضمونونه' },
    ar: { mcq: 'أسئلة الاختيار من متعدد', tf: 'صح / خطأ', fill: 'املأ الفراغات', match: 'صل بين العمودين', short: 'أسئلة قصيرة', long: 'أسئلة مقالية', shapes: 'أسئلة الأشكال', meaning: 'معاني الكلمات', wordUse: 'استعمال الكلمات',
      syn: 'المترادفات', ant: 'الأضداد', paraTr: 'ترجمة الفقرة', sentTr: 'ترجمة الجمل', wordTr: 'ترجمة الكلمات', compr: 'اقرأ الفقرة وأجب عن الأسئلة', app: 'طلبات', story: 'قصص', letter: 'رسائل', essay: 'مقالات' }
  };
  const INSTRS = {
    ur: { mcqb: 'درست جواب کا انتخاب کریں اور جوابی شیٹ پر متعلقہ دائرہ بھر دیں۔', mcq: 'درست جواب کا انتخاب کریں۔', short: 'مندرجہ ذیل سوالات کے مختصر جوابات لکھیں۔', long: 'مندرجہ ذیل سوالات کے تفصیلی جوابات لکھیں۔',
      fill: 'خالی جگہیں پُر کریں۔', tf: 'درست بیان کے لیے T اور غلط کے لیے F لکھیں۔', match: 'کالم الف کو کالم ب سے ملائیں۔', meaning: 'مندرجہ ذیل الفاظ کے معنی لکھیں۔', wordUse: 'مندرجہ ذیل الفاظ کو اپنے جملوں میں استعمال کریں۔',
      syn: 'مندرجہ ذیل الفاظ کے مترادف لکھیں۔', ant: 'مندرجہ ذیل الفاظ کے متضاد لکھیں۔', paraTr: 'مندرجہ ذیل عبارت کا ترجمہ کریں۔', sentTr: 'مندرجہ ذیل جملوں کا ترجمہ کریں۔', wordTr: 'مندرجہ ذیل الفاظ کا ترجمہ کریں۔',
      compr: 'عبارت غور سے پڑھیں اور سوالات کے جوابات دیں۔', app: 'درج ذیل میں سے کسی ایک پر درخواست لکھیں۔', story: 'درج ذیل میں سے کسی ایک پر کہانی لکھیں۔', letter: 'درج ذیل میں سے کسی ایک پر خط لکھیں۔',
      essay: 'درج ذیل میں سے کسی ایک پر مضمون لکھیں۔', shapes: 'شکل دیکھ کر سوال کا جواب دیں۔' },
    ps: { mcqb: 'سم ځواب غوره کړئ او د ځوابونو پاڼې کې اړونده دایره ډکه کړئ.', mcq: 'سم ځواب غوره کړئ.', short: 'لاندې پوښتنو ته لنډ ځوابونه ولیکئ.', long: 'لاندې پوښتنو ته مفصل ځوابونه ولیکئ.',
      fill: 'تشې ډکې کړئ.', tf: 'د سم بیان لپاره T او د ناسم لپاره F ولیکئ.', match: 'ستنه الف له ستنې ب سره ولګوئ.', meaning: 'د لاندې ټکو معنا ولیکئ.', wordUse: 'لاندې ټکي په خپلو جملو کې وکاروئ.',
      syn: 'د لاندې ټکو مترادف ولیکئ.', ant: 'د لاندې ټکو متضاد ولیکئ.', paraTr: 'لاندې عبارت ژباړئ.', sentTr: 'لاندې جملې ژباړئ.', wordTr: 'لاندې ټکي ژباړئ.',
      compr: 'عبارت په غور ولولئ او پوښتنو ته ځواب ورکړئ.', app: 'له لاندې څخه پر یوه غوښتنلیک ولیکئ.', story: 'له لاندې څخه پر یوه کیسه ولیکئ.', letter: 'له لاندې څخه پر یوه لیک ولیکئ.',
      essay: 'له لاندې څخه پر یوه مضمون ولیکئ.', shapes: 'شکل ته وګورئ او پوښتنې ته ځواب ورکړئ.' },
    ar: { mcqb: 'اختر الإجابة الصحيحة وظلّل الدائرة المناسبة في ورقة الإجابة.', mcq: 'اختر الإجابة الصحيحة.', short: 'اكتب إجابات قصيرة عن الأسئلة الآتية.', long: 'اكتب إجابات مفصلة عن الأسئلة الآتية.',
      fill: 'املأ الفراغات.', tf: 'اكتب T للعبارة الصحيحة وF للعبارة الخاطئة.', match: 'صل العمود (أ) بالعمود (ب).', meaning: 'اكتب معاني الكلمات الآتية.', wordUse: 'استعمل الكلمات الآتية في جمل من عندك.',
      syn: 'اكتب مرادفات الكلمات الآتية.', ant: 'اكتب أضداد الكلمات الآتية.', paraTr: 'ترجم الفقرة الآتية.', sentTr: 'ترجم الجمل الآتية.', wordTr: 'ترجم الكلمات الآتية.',
      compr: 'اقرأ الفقرة بتمعن وأجب عن الأسئلة.', app: 'اكتب طلبًا في واحد مما يأتي.', story: 'اكتب قصة في واحد مما يأتي.', letter: 'اكتب رسالة في واحد مما يأتي.',
      essay: 'اكتب مقالًا في واحد مما يأتي.', shapes: 'انظر إلى الشكل وأجب عن السؤال.' }
  };
  // the section title / instruction as printed: translated while it is still the standard English text, kept when the teacher wrote it himself
  function secTitle(s) {
    const m = paperMedium(), t = TITLES[m] && TITLES[m][s.type];
    return t && !ARSCRIPT.test(s.title || '') ? t : s.title;
  }
  function secInstr(s) {
    const m = paperMedium(), tb = INSTRS[m];
    if (!tb || !s.instr || ARSCRIPT.test(s.instr)) return s.instr || '';
    const k = tKind(s.type);
    return (k === 'mcq' ? (/bubble/i.test(s.instr) || S.method === 'board' ? tb.mcqb : tb.mcq) : tb[s.type]) || s.instr;
  }
  function headerHtml(rtl) {
    const h = S.header, tpl = curTpl();
    const board = strip(h.board) || (S.method === 'board' && tpl ? tpl.board : '');
    const course = S.course === 'private' ? ((data().series[S.series] || {}).name || lx('priv')) : lx('govt');
    const roll = '<span class="pp-roll">' + '<i></i>'.repeat(6) + '</span>';
    const exam = CFG.exam || {};
    const stu = h.showStudent !== false && exam.studentFields !== false;
    return `<header class="pp-hd" contenteditable="true">
      <div class="pp-hd-top">${h.logo ? `<img class="pp-logo" src="${esc(h.logo)}" alt="">` : ''}
        <div class="pp-hd-t">${board ? `<div class="pp-board">${esc(board)}</div>` : ''}${strip(h.school) ? `<div class="pp-school">${esc(h.school)}</div>` : ''}${strip(h.address) ? `<div class="pp-addr">${esc(h.address)}</div>` : ''}
          <div class="pp-exam">${esc([h.exam || lx('exam'), h.session].filter(Boolean).join(' · '))}</div></div>
        ${h.logo ? '<span class="pp-logo-sp"></span>' : ''}</div>
      <table class="pp-meta"><tr><td><b>${lx('cls')}:</b> ${esc(clsTr(S.cls))}</td><td><b>${lx('subject')}:</b> ${esc(subjTr(S.sname))}</td><td><b>${lx('course')}:</b> ${esc(course)}</td></tr>
        <tr><td><b>${lx('allowed')}:</b> ${esc(timeTr(h.time) || '__________')}</td><td><b>${lx('total')}:</b> ${mNum(paperTotal())}</td><td><b>${lx('date')}:</b> ${esc(h.date || '____/____/______')}</td></tr>
        ${stu ? `<tr><td><b>${lx('student')}:</b> ____________________</td><td><b>${lx('roll')}</b> ${roll}</td><td><b>${lx('sec')}:</b> ________</td></tr>` : ''}</table>
      ${strip(h.instructions) ? `<p class="pp-gi"><b>${lx('instr')}</b> ${esc(h.instructions)}</p>` : ''}
    </header>`;
  }
  function attemptLine(s, rtl) {
    const n = +s.attempt, tt = s.total, m = +s.marks, med = paperMedium(), any = n < tt;
    if (med === 'ur') return (any ? `${mNum(tt)} میں سے کوئی ${mNum(n)} سوالات حل کریں۔` : 'تمام سوالات حل کریں۔') + ` ہر سوال کے ${mNum(m)} نمبر ہیں۔`;
    if (med === 'ps') return (any ? `له ${mNum(tt)} څخه هر ${mNum(n)} پوښتنې حل کړئ.` : 'ټولې پوښتنې حل کړئ.') + ` هره پوښتنه ${mNum(m)} نمرې لري.`;
    if (med === 'ar') return (any ? `أجب عن أي ${mNum(n)} من ${mNum(tt)} أسئلة.` : 'أجب عن جميع الأسئلة.') + (m === 1 ? ' لكل سؤال درجة واحدة.' : ` لكل سؤال ${mNum(m)} درجات.`);
    return (any ? `Attempt any ${n} out of ${tt}.` : 'Attempt all.') + ` Each carries ${m} mark${m === 1 ? '' : 's'}.`;
  }
  const marksTag = (s, rtl) => `<span class="pp-mk">(${mNum(s.attempt) + ' × ' + mNum(s.marks) + ' = ' + mNum(secTotal(s))})</span>`;
  let markRefs = false;                                  // the live preview marks each question with its bank id, to find it again
  const refAttr = it => markRefs && it && it.ref ? ` data-pq="${esc(it.type + '|' + it.ref)}"` : '';
  // ---------------- pictures in a question (it.imgs, js/sb_paper_img.js): shapes, illustrations, textbook pictures, uploads, drawings.
  // Each box has its width (percent of the text column) and its aspect ratio, so paginate() knows its height before the picture loads.
  // m = {id, src, w, align: center|left|right|float-left|float-right, cap, rot: 0|90|180|270, flip, border, iw, ih (the picture's own size)}
  function figHtml(m) {
    const w = clamp(Math.round(+m.w || 50), 10, 100), rot = [90, 180, 270].includes(+m.rot) ? +m.rot : 0, side = rot === 90 || rot === 270;
    const iw = +m.iw > 0 ? +m.iw : 4, ih = +m.ih > 0 ? +m.ih : 3, tf = (rot ? `rotate(${rot}deg)` : '') + (m.flip ? ' scaleX(-1)' : '');
    const al = ['left', 'right', 'float-left', 'float-right'].includes(m.align) ? m.align : 'center';
    const img = side ? `position:absolute;left:50%;top:50%;width:${(100 * iw / ih).toFixed(3)}%;height:${(100 * ih / iw).toFixed(3)}%;transform:translate(-50%,-50%) ${tf}` : `width:100%;height:100%;${tf ? 'transform:' + tf : ''}`;
    return `<figure class="pp-fig al-${al}${m.border ? ' bd' : ''}" style="width:${w}%"><span class="pp-fig-box" style="aspect-ratio:${side ? ih + '/' + iw : iw + '/' + ih}"><img src="${esc(m.src)}" alt="${esc(m.cap || '')}" style="${img}"></span>${strip(m.cap) ? `<figcaption>${esc(m.cap)}</figcaption>` : ''}</figure>`;
  }
  // a table taken from the book (Book figures tab): a real table, rows of text cells, first row a header when m.head
  function tblHtml(m) {
    const R = (m.rows || []).map(r => Array.isArray(r) ? r : []), n = Math.max(1, ...R.map(r => r.length));
    const cellH = (c, th) => { const t = String(c == null ? '' : c); return `<${th ? 'th' : 'td'} dir="${dirOf(t)}">${esc(t)}</${th ? 'th' : 'td'}>`; };
    const body = R.map((r, i) => `<tr>${Array.from({ length: n }, (_, k) => cellH(r[k], m.head && i === 0)).join('')}</tr>`).join('');
    return `<table class="pp-tbl">${strip(m.cap) ? `<caption>${esc(m.cap)}</caption>` : ''}${body}</table>`;
  }
  function withImgs(it, text) {                          // the question text with its pictures: floating ones beside it, the others under it
    const L = it && Array.isArray(it.imgs) ? it.imgs.filter(m => m && m.src) : [];
    const TB = it && Array.isArray(it.tables) ? it.tables.filter(m => m && Array.isArray(m.rows) && m.rows.length) : [];
    if (TB.length) text = text + TB.map(tblHtml).join('');
    if (!L.length) return text;
    const fl = L.filter(m => /^float/.test(m.align)), bl = L.filter(m => !/^float/.test(m.align));
    return fl.map(figHtml).join('') + text + (bl.length ? `<div class="pp-imgs">${bl.map(figHtml).join('')}</div>` : '') + (fl.length ? '<span class="pp-img-clr"></span>' : '');
  }
  const IMG_V = '20261125c';
  let imgLib = null;
  function loadImgLib() {
    if (window.SBPaperImg) return Promise.resolve(window.SBPaperImg);
    // a request that hangs (seen once on the live site behind the service worker) is tried again with a fresh address after 8 s
    const one = (src, ms) => new Promise((ok, no) => {
      const sc = document.createElement('script'); sc.src = src;
      const t = setTimeout(() => (window.SBPaperImg ? ok(window.SBPaperImg) : no(new Error('timeout'))), ms);
      sc.onload = () => { clearTimeout(t); window.SBPaperImg ? ok(window.SBPaperImg) : no(new Error('empty')); };
      sc.onerror = () => { clearTimeout(t); no(new Error('error')); };
      document.head.appendChild(sc);
    });
    return imgLib || (imgLib = one('js/sb_paper_img.js?v=' + IMG_V, 8000).catch(() => window.SBPaperImg || one('js/sb_paper_img.js?v=' + IMG_V + '&r=' + Date.now(), 20000)).catch(e => { imgLib = null; throw e; }));
  }
  // spec 'i:j' = question j of section i, 'own' = the "Your own question" form (kept in UI.ownImgs until it is added)
  function openImg(spec) {
    let t, sec = curSec(), item = null, aspKey = '';
    if (spec === 'own') t = { title: 'Your own question', q: UI.ownQ || '', get: () => UI.ownImgs || [], set: v => { UI.ownImgs = v; }, setQ: v => { UI.ownQ = v; }, getTables: () => UI.ownTables || [], setTables: v => { UI.ownTables = v; } };
    else {
      const [i, j] = String(spec).split(':').map(Number), it = S.sections[i] && S.sections[i].items[j]; if (!it) return;
      sec = S.sections[i]; item = it; aspKey = 'q:' + i + ':' + j;
      t = { title: (strip(S.sections[i].title) || tLabel(S.sections[i].type)) + ' · question ' + (j + 1), q: it.q, get: () => it.imgs || [], set: v => { if (v && v.length) it.imgs = v; else delete it.imgs; }, setQ: v => { it.q = v; }, getTables: () => it.tables || [], setTables: v => { if (v && v.length) it.tables = v; else delete it.tables; } };
    }
    const ctx = {
      api, toast, esc, cls: S.cls, sid: S.sid, sname: S.sname, signedIn: () => UI.signedIn, inApp: inApp(),
      // the question as it prints: text, pictures and its answer space
      preview: (L, q) => withImgs({ imgs: L, tables: t.getTables ? t.getTables() : [] }, rich(q || '')) + (sec ? spaceHtml(sec, spec === 'own' ? { q: q || '', space: UI.ownSpace } : item, {}) : ''),
      // answer space of this question (the answer-space controls of sb_paper.js; 'own' is kept in UI.ownSpace until the question is added)
      aspHtml: () => sec ? aspControls(spec === 'own' ? UI.ownSpace : item.space, spec === 'own' ? 'own' : aspKey, spec !== 'own') : '',
      aspSet: (key, f, v) => { if (key === 'own') ownAspSet(f, v); else aspSet(key, f, v); },
      signIn: () => { if (typeof openAuthModal === 'function') openAuthModal('login'); else if (window.SBAuth && SBAuth.open) SBAuth.open(); },
      refresh: () => {
        if (spec === 'own') { paint(); return; }
        changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); paint(); if (S.step === 7) finalPreview();
      }
    };
    if (!window.SBPaperImg) toast('Opening the picture library…', 'ok');
    loadImgLib().then(M => M.open(Object.assign(t, { ctx })), () => toast('The picture library could not be opened. Check the internet connection and try again.', 'warn'));
  }
  // pictures of a bank question that is in this section of the paper
  const imgCount = (s, ref) => { const it = s.items.find(x => x && x.ref === ref && x.type === s.type); return it && it.imgs ? it.imgs.length : 0; };
  // a bank card's "Add shape/picture": the question goes into the paper first, then the picture panel opens for it
  function bankImg(ref) {
    const s = curSec(); if (!s) return;
    let j = s.items.findIndex(x => x && x.ref === ref && x.type === s.type);
    if (j < 0) { bankAdd(ref); j = s.items.findIndex(x => x && x.ref === ref && x.type === s.type); }
    if (j < 0) { paint(); return; }
    paint(); openImg(UI.sec + ':' + j);
  }
  // the "Your own question" composer: its answer space before it is added (same values as it.space)
  function ownAspSet(f, v) {
    const s = curSec(); if (!s) return;
    let sp;
    if (f === 'preset') { if (!v) return; sp = aspNorm(v === 'auto' ? aspSuggest(s.type) : ASP_PRESETS[v]); }
    else { sp = aspNorm(UI.ownSpace || aspSuggest(s.type)); if (f === 'kind') sp.kind = v; else sp[f] = +v; sp = aspNorm(sp); }
    UI.ownSpace = sp; paint();
  }
  function ownHtml(s) {
    if (UI.ownSpace === undefined) UI.ownSpace = aspNorm(aspSuggest(s.type));
    const L = UI.ownImgs || [], mcq = tKind(s.type) === 'mcq';
    const pics = L.map((m, i) => `<span class="sbpm-own-th"><img src="${esc(m.src)}" alt=""><button type="button" data-ownrm="${i}" title="Remove">✕</button></span>`).join('');
    return `<div class="sbpm-own"><div class="sbpm-own-h"><b>✍️ Your own question</b><small>${esc(tLabel(s.type))} · text, diagram / shape / picture and answer space, added to the paper together</small></div>
      <textarea class="sbpm-in" id="sbpm-own-q" rows="3" placeholder="Type the question${mcq ? ' (MCQ: put each option on its own line after the question, the right one starting with *)' : ''}">${esc(UI.ownQ || '')}</textarea>
      <input class="sbpm-in" id="sbpm-own-a" placeholder="Answer (optional, for the answer key)" value="${esc(UI.ownA || '')}">
      <div class="sbpm-own-pics"><b>🖼 Diagram / shape / picture</b><div class="sbpm-own-ths">${pics}<button type="button" class="sbpm-btn sm" data-pimg="own">🖼 Add diagram / shape / picture${L.length ? ' (' + L.length + ')' : ''}</button></div></div>
      <div class="sbpm-own-asp"><b>✍️ Answer space</b>${aspControls(UI.ownSpace, 'own', false)}</div>
      <div class="sbpm-own-pv"><small>How it looks on the paper</small><div class="pp" id="sbpm-own-pv">${ownPreview(s)}</div></div>
      <div class="sbpm-own-b"><button type="button" class="sbpm-btn sm main" data-act="own-add">＋ Add to the paper</button><button type="button" class="sbpm-btn sm ghost" data-act="own-q">Cancel</button></div></div>`;
  }
  function ownPreview(s) {
    const q = UI.ownQ || '', mcq = tKind(s.type) === 'mcq', lines = q.split(/\n+/).map(x => x.trim()).filter(Boolean);
    const text = mcq && lines.length > 1 ? lines[0] : q, opts = mcq && lines.length > 1 ? `<div class="pp-opts">${lines.slice(1).map((o, j) => `<span class="pp-opt"><b>(${LETTERS[j] || j + 1})</b> ${fmt(o.replace(/^\*\s*/, ''))}</span>`).join('')}</div>` : '';
    return `<div class="pp-q">${withImgs({ imgs: UI.ownImgs || [], tables: UI.ownTables || [] }, text ? rich(text) : '<i style="color:#9ca3af">Your question</i>')}</div>${opts}${spaceHtml(s, { q, space: UI.ownSpace }, {})}`;
  }
  function itemHtml(s, it, i, key) {
    const k = tKind(s.type), d = dirOf(it.q);
    const mark = key ? `<div class="pp-key">✔ ${rich(it.ans || (it.o ? it.o[it.a] : ''))}</div>` : '';
    if (k === 'mcq') {
      const opts = (it.o || []).map((o, j) => `<span class="pp-opt${key && j === it.a ? ' ok' : ''}"><b>(${LETTERS[j]})</b> ${fmt(o)}</span>`).join('');
      const long = (it.o || []).some(o => strip(o).length > 26);
      return `<li class="pp-it pp-mcq" dir="${d}"${refAttr(it)}><div class="pp-q">${withImgs(it, fmt(it.q))}</div><div class="pp-opts${long ? ' two' : ''}">${opts}</div>${spaceHtml(s, it, { key })}</li>`;
    }
    if (k === 'tf') return `<li class="pp-it" dir="${d}"${refAttr(it)}><div class="pp-q">${withImgs(it, fmt(it.q) + ' <span class="pp-tf">( T / F )</span>')}</div>${mark}${spaceHtml(s, it, { key })}</li>`;
    if (k === 'fill') return `<li class="pp-it" dir="${d}"${refAttr(it)}><div class="pp-q">${withImgs(it, fmt(String(it.q).replace(/_{3,}|-{3,}|\.{4,}/g, '________')))}</div>${mark}${spaceHtml(s, it, { key })}</li>`;
    return `<li class="pp-it" dir="${d}"${refAttr(it)}><div class="pp-q">${withImgs(it, rich(it.q))}</div>${mark}${spaceHtml(s, it, { key })}</li>`;
  }
  function matchHtml(s, items, key) {
    const r = rnd(S.seed * 31 + items.length);
    const right = items.map((it, i) => ({ i, t: it.ans })).sort(() => r() - .5);
    const rows = items.map((it, i) => `<tr><td>${i + 1}. ${fmt(it.q)}</td><td>${LETTERS[i] || i + 1}. ${fmt(right[i].t)}${key ? ` <span class="pp-key">→ ${i + 1}</span>` : ''}</td></tr>`).join('');
    return `<table class="pp-match"><thead><tr><th>Column A</th><th>Column B</th></tr></thead><tbody>${rows}</tbody></table>`;
  }

  // ---------------- answer writing space under a question: s.space for a whole section, it.space for one question (kind 'none' = no space)
  const ASP_KINDS = [['none', 'No space'], ['ruled', 'Ruled lines'], ['dotted', 'Dotted lines'], ['blank', 'Blank space'], ['box', 'Bordered box'], ['grid', 'Square grid (maths)'], ['abox', 'Small answer box (MCQ)']];
  const ASP_PRESETS = { mcq: { kind: 'abox' }, short: { kind: 'ruled', lines: 3, gap: 8 }, long: { kind: 'ruled', lines: 12, gap: 8 }, math: { kind: 'grid', height: 60, gap: 5 }, drawing: { kind: 'box', height: 70 } };
  const ASP_PRESET_NAMES = [['mcq', 'MCQ: small answer box'], ['short', 'Short question: 3 ruled lines'], ['long', 'Long question: 12 ruled lines'], ['math', 'Mathematics: working grid'], ['drawing', 'Drawing: bordered box']];
  const isMathSub = () => /math|stat|ریاضی/i.test(subjKey(S.sid) + ' ' + S.sname);
  function aspSuggest(type) {                            // the optional default for a question type (and maths / drawing subjects)
    const k = tKind(type);
    if (k === 'mcq') return ASP_PRESETS.mcq;
    if (k === 'tf' || k === 'fill' || k === 'match') return { kind: 'none' };
    if (k === 'word') return { kind: 'ruled', lines: 1, gap: 8 };
    if (k === 'write') return { kind: 'ruled', lines: 20, gap: 8 };
    if (/drawing|art/i.test(subjKey(S.sid))) return ASP_PRESETS.drawing;
    if (isMathSub()) return k === 'long' ? { kind: 'grid', height: 90, gap: 5 } : { kind: 'grid', height: 40, gap: 5 };
    return k === 'long' || type === 'paraTr' ? ASP_PRESETS.long : ASP_PRESETS.short;
  }
  const aspNorm = sp => { sp = sp || {}; return { kind: ASP_KINDS.some(x => x[0] === sp.kind) ? sp.kind : 'none', lines: clamp(Math.round(+sp.lines) || 4, 1, 40), gap: clamp(+sp.gap || (sp.kind === 'grid' ? 5 : 8), 4, 20), height: clamp(+sp.height || 40, 8, 250) }; };
  const aspOf = (s, it) => aspNorm(it && it.space && it.space.kind ? it.space : s && s.space);
  // the space as blocks of its own (ruled lines in groups of five, so a page can end between them)
  function spaceHtml(s, it, opts) {
    if (!it || (opts && opts.key)) return '';
    const sp = aspOf(s, it); if (sp.kind === 'none') return '';
    const ce = ' contenteditable="false"';
    if (sp.kind === 'abox') return `<div class="pp-asp pp-asp-abox"${ce}><span>${dirOf(it.q) === 'rtl' ? 'جواب:' : 'Ans.'}</span><i></i></div>`;
    if (sp.kind === 'ruled' || sp.kind === 'dotted') {
      let out = '';
      for (let i = 0; i < sp.lines; i += 5) out += `<div class="pp-asp pp-asp-${sp.kind}"${ce} style="--g:${sp.gap}mm">${'<i></i>'.repeat(Math.min(5, sp.lines - i))}</div>`;
      return out;
    }
    if (sp.kind === 'grid') {
      const g = +(sp.gap * 96 / 25.4).toFixed(2), id = 'aspg' + uid();
      return `<div class="pp-asp pp-asp-grid"${ce} style="height:${sp.height}mm"><svg width="100%" height="100%" aria-hidden="true"><defs><pattern id="${id}" width="${g}" height="${g}" patternUnits="userSpaceOnUse"><path d="M ${g} 0 L 0 0 0 ${g}" fill="none" stroke="#9ca3af" stroke-width="0.8"/></pattern></defs><rect width="100%" height="100%" fill="url(#${id})"/></svg></div>`;
    }
    return `<div class="pp-asp pp-asp-${sp.kind}"${ce} style="height:${sp.height}mm"></div>`;
  }
  // the controls (Step 4, Step 5, Step 6): key 's:<section>' or 'q:<section>:<question>'
  function aspControls(sp, key, inherit) {
    const own = !inherit || (sp && sp.kind), n = aspNorm(sp), cur = own ? n.kind : '';
    const num = (f, lab, min, max, unit) => `<label class="sbpm-asp-n">${lab}<input class="sbpm-in" type="number" min="${min}" max="${max}" data-asp="${key}" data-aspf="${f}" value="${n[f]}">${unit}</label>`;
    return `<div class="sbpm-asp-c"><select class="sbpm-in" data-asp="${key}" data-aspf="kind" aria-label="Answer space">${inherit ? '<option value="">Same as the section</option>' : ''}${ASP_KINDS.map(k => `<option value="${k[0]}" ${cur === k[0] ? 'selected' : ''}>${k[1]}</option>`).join('')}</select>
      ${cur === 'ruled' || cur === 'dotted' ? num('lines', 'Lines', 1, 40, '') + num('gap', 'Spacing', 4, 20, 'mm') : ''}${cur === 'blank' || cur === 'box' || cur === 'grid' ? num('height', 'Height', 8, 250, 'mm') : ''}${cur === 'grid' ? num('gap', 'Square', 4, 20, 'mm') : ''}
      <select class="sbpm-in sbpm-asp-pre" data-asp="${key}" data-aspf="preset" aria-label="Answer space preset"><option value="">Preset…</option><option value="auto">✨ Suggested for this type</option>${ASP_PRESET_NAMES.map(p => `<option value="${p[0]}">${p[1]}</option>`).join('')}</select></div>`;
  }
  function aspSet(key, f, v) {
    const [w, i, j] = key.split(':'), s = S.sections[+i]; if (!s) return;
    const it = w === 'q' ? s.items[+j] : null; if (w === 'q' && !it) return;
    let sp;
    if (f === 'preset') { if (!v) return; sp = aspNorm(v === 'auto' ? aspSuggest(s.type) : ASP_PRESETS[v]); }
    else if (f === 'kind' && w === 'q' && !v) sp = null;
    else { sp = w === 'q' ? aspOf(s, it) : aspNorm(s.space); if (f === 'kind') sp.kind = v; else sp[f] = +v; sp = aspNorm(sp); }
    if (w === 'q') { if (sp) it.space = sp; else delete it.space; } else s.space = sp;
    changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); paint(); if (S.step === 7) finalPreview();
  }
  function aspAll(auto) { S.sections.forEach(s => { s.space = auto ? aspNorm(aspSuggest(s.type)) : { kind: 'none' }; s.items.forEach(it => { if (it) delete it.space; }); }); changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); toast(auto ? 'Suggested answer space added to every section.' : 'Answer space removed from the paper.', 'ok'); paint(); }
  // Step 6: answer space for every section, and for each question on its own
  function answerSpaceCard() {
    if (!S.sections.length) return '';
    const rows = S.sections.map((s, i) => {
      const open = UI.aspOpen && UI.aspOpen[i], own = s.items.filter(it => it && it.space && it.space.kind).length;
      const qs = open ? `<ol class="sbpm-asp-ql">${s.items.map((it, j) => it ? `<li><span class="sbpm-asp-qt" dir="${dirOf(it.q)}">${esc(strip(it.q).slice(0, 90))}${strip(it.q).length > 90 ? '…' : ''}</span>${aspControls(it.space, 'q:' + i + ':' + j, true)}</li>` : '').join('')}</ol>` : '';
      return `<div class="sbpm-asp-row"><div class="sbpm-asp-h"><b>${tIcon(s.type)} ${esc(s.sec)} · ${esc(strip(s.title))}</b><button type="button" class="sbpm-x" data-act="asp-q" data-i="${i}">${open ? '▴ Close' : '✏️ Each question'}${own ? ' (' + own + ' changed)' : ''}</button></div>${aspControls(s.space, 's:' + i, false)}${qs}</div>`;
    }).join('');
    return `<div class="sbpm-asp"><h3 class="sbpm-h3">✍️ Answer writing space</h3><p class="sbpm-dim">Ruled or dotted lines, blank space, a box or a grid under the questions, for the students to write in. Set it for a whole section, or open “Each question” to change one question.</p>
      <div class="sbpm-asp-acts"><button type="button" class="sbpm-x" data-act="asp-auto">✨ Suggested space for every section</button><button type="button" class="sbpm-x" data-act="asp-clear">✕ No space anywhere</button></div>${rows}</div>`;
  }
  // ---------------- paper templates ("Other templates" tab of the live paper): the same header fields, eleven looks
  // id: [name, accent, second colour, section heading look, page frame, font]
  const STYLES = {
    school: ['Classic School', '#111827', '#9ca3af', 'band', 'double', "'Times New Roman',serif"],
    royal: ['Royal Blue', '#1e3a8a', '#93c5fd', 'band', 'single', "'Times New Roman',serif"],
    emerald: ['Emerald Academy', '#065f46', '#6ee7b7', 'pill', 'double', 'Georgia,serif'],
    maroon: ['Maroon Classic', '#7f1d1d', '#fca5a5', 'line', 'double', 'Georgia,serif'],
    modern: ['Modern Sans', '#0f172a', '#38bdf8', 'bar', 'none', "Arial,'Segoe UI',sans-serif"],
    minimal: ['Minimal Clean', '#111827', '#d1d5db', 'line', 'none', 'Calibri,Arial,sans-serif'],
    boxed: ['Boxed Grid', '#111827', '#e5e7eb', 'box', 'single', "'Times New Roman',serif"],
    ribbon: ['Purple Ribbon', '#5b21b6', '#c4b5fd', 'ribbon', 'single', 'Cambria,Georgia,serif'],
    sunrise: ['Sunrise Orange', '#9a3412', '#fdba74', 'pill', 'corner', "Arial,'Segoe UI',sans-serif"],
    teal: ['Teal Compact', '#115e59', '#5eead4', 'bar', 'single', 'Calibri,Arial,sans-serif'],
    ink: ['Ink & Gold', '#1c1917', '#d4a017', 'band', 'corner', 'Cambria,Georgia,serif']
  };
  const STYLE_IDS = Object.keys(STYLES);
  const curStyle = () => (S.style && S.style !== 'board' && STYLES[S.style]) ? S.style : '';
  const LOGO_MARK = '<svg viewBox="0 0 64 52" width="64" height="52" aria-hidden="true"><path d="M32 4 58 15 32 26 6 15z" fill="currentColor"/><path d="M16 21v9c0 5 32 5 32 0v-9l-16 7z" fill="currentColor" opacity=".8"/><path d="M8 36c8-4 16-4 24 1 8-5 16-5 24-1v12c-8-4-16-4-24 1-8-5-16-5-24-1z" fill="none" stroke="currentColor" stroke-width="2.4"/><path d="M32 37v12" stroke="currentColor" stroke-width="2"/></svg>';
  const PB_HTML = '<div class="sbpe-pb" contenteditable="false">Page break</div>';
  function styledPaperHtml(opts) {
    const id = curStyle(), st = STYLES[id], h = S.header;
    const rtlPaper = isRtlPaper();
    const school = strip(h.school) || strip(h.board) || 'School / College name';
    const exam = [h.exam || 'Examination', h.session].filter(Boolean).join(' – ');
    const stu = h.showStudent !== false && (CFG.exam || {}).studentFields !== false;
    const hdHtml = `<header class="ps-hd">
      <div class="ps-hd-row"><div class="ps-logo">${h.logo ? `<img src="${esc(h.logo)}" alt="">` : LOGO_MARK + '<b>SpaceBook</b>'}</div>
        <div class="ps-hd-c"><div class="ps-school">${esc(school)}</div>${strip(h.board) && strip(h.school) ? `<div class="ps-board">${esc(h.board)}</div>` : ''}${strip(h.address) ? `<div class="ps-addr">${esc(h.address)}</div>` : ''}<div class="ps-exam">${esc(exam)}</div></div>
        <div class="ps-roll"><div>Roll No: <i></i></div><div>Date: ${h.date ? `<span>${esc(h.date)}</span>` : '<i></i>'}</div>${stu ? '<div>Name: <i></i></div><div>Section: <i></i></div>' : ''}</div></div>
      <div class="ps-bar"><span><b>Class:</b> ${esc(clsName(S.cls).replace(/^Class\s+/i, ''))}</span><span><b>Subject:</b> ${esc(S.sname)}</span><span><b>Time:</b> ${esc(h.time || '______')}</span><span><b>Total Marks:</b> ${paperTotal()}</span></div>
    </header>`;
    let html = hdHtml;
    if (strip(h.instructions)) html += `<p class="ps-gi"><b>${lx('instr')}</b> ${esc(h.instructions)}</p>`;
    let n = 0, lastSec = null, secNo = 0;
    const lay = setup();
    S.sections.forEach(s => {
      const items = opts.slots ? s.items : s.items.filter(Boolean);
      if (!items.some(Boolean) && !opts.slots) return;
      const newSec = lastSec !== null && lastSec !== s.sec;
      // Irfan, 2026-11-28: every section after the first starts a new page; the paper header is repeated on Section A and Section B only (and the bubble sheet)
      // Irfan, 2026-11-28 (v2): Section A on its own page(s); Section B starts a new page with the header; C, D... follow B (no break, no header)
      if (newSec) { secNo++; if (secNo === 1) html += PB_HTML + hdHtml; else if (s.newPage) html += PB_HTML; }
      else if (s.newPage && lastSec !== null) html += PB_HTML;
      if (newSec && lay.numbering === 'section') n = 0;
      lastSec = s.sec;
      const rtl = rtlPaper || isRtl(s.title), k = tKind(s.type);
      html += `<h2 class="ps-sec" dir="${rtl ? 'rtl' : 'ltr'}"><span class="ps-sec-t">${lx('section')} – ${esc(secLetter(s.sec))} : ${esc(secTitle(s))}</span><span class="ps-sec-m">(${s.attempt} × ${s.marks} = ${secTotal(s)})</span></h2>
        <p class="ps-ins" dir="${rtl ? 'rtl' : 'ltr'}">${esc(secInstr(s) ? secInstr(s) + ' ' : '')}${attemptLine(s, rtl)}</p>`;
      if (k === 'match') { const real = items.filter(Boolean); html += matchHtml(s, real, opts.key); n += real.length; return; }
      items.forEach(it => {
        n++;
        if (!it) { html += `<div class="ps-q pp-empty"><span class="ps-n">${n}.</span><div class="ps-b">empty slot</div></div>`; return; }
        const d = dirOf(it.q);
        let body = k === 'mcq' ? fmt(it.q) : k === 'fill' ? fmt(String(it.q).replace(/_{3,}|-{3,}|\.{4,}/g, '________')) : rich(it.q);
        if (k === 'tf') body += ' <span class="pp-tf">( T / F )</span>';
        const opt = k === 'mcq' ? `<div class="ps-opts${(it.o || []).some(o => strip(o).length > 24) ? ' two' : ''}">${(it.o || []).map((o, j) => `<span class="${opts.key && j === it.a ? 'ok' : ''}">${LETTERS[j]}. ${fmt(o)}</span>`).join('')}</div>` : '';
        const key = opts.key && k !== 'mcq' ? `<div class="pp-key">✔ ${rich(it.ans || '')}</div>` : '';
        html += `<div class="ps-q" dir="${d}"${refAttr(it)}><span class="ps-n">${mNum(n)}.</span><div class="ps-b"><div>${withImgs(it, body)}</div>${opt}${key}</div><span class="ps-mk">(${s.marks})</span></div>` + spaceHtml(s, it, opts);
      });
    });
    if (bubbleOn()) html += '<div class="sbpe-pb" contenteditable="false">Page break</div>' + bubbleHtml(opts.key);
    return `<div class="pp ps ps-${id} ps-sec-${st[3]}" dir="${rtlPaper ? 'rtl' : 'ltr'}" style="--ps-ac:${st[1]};--ps-ac2:${st[2]};${paperStyle(rtlPaper, st[5])}">${html}</div>`;
  }
  function styleGallery() {
    const cur = curStyle();
    return `<div class="sbpm-styles">${STYLE_IDS.map(id => { const st = STYLES[id]; return `<button type="button" class="sbpm-style ${cur === id ? 'on' : ''}" data-style="${id}" style="--a:${st[1]};--b:${st[2]}"><span class="sbpm-style-mock sec-${st[3]} fr-${st[4]}"><i></i><i></i><i></i></span><small>${esc(st[0])}</small></button>`; }).join('')}</div>`;
  }
  // the paper as one flow of blocks: header, sections, questions (paginate() cuts it into pages)
  function paperHtml(opts) {
    opts = opts || {};
    if (curStyle()) return styledPaperHtml(opts);
    const rtlPaper = isRtlPaper();
    let q = 0, html = headerHtml(rtlPaper);
    const bySec = [];
    S.sections.forEach(s => { let g = bySec.find(x => x.sec === s.sec); if (!g) bySec.push(g = { sec: s.sec, list: [] }); g.list.push(s); });
    const showSecHead = S.method === 'board' || bySec.length > 1;
    const lay = setup();                                   // Step 6 layout: numbering and page breaks
    bySec.forEach((g, gi) => {
      // Irfan, 2026-11-28: every section after the first starts a new page; the paper header is repeated on Section A and Section B only (and the bubble sheet)
      if (gi === 1) html += PB_HTML + headerHtml(rtlPaper);     // Section A alone; Section B new page + header; C, D... flow on after B
      else if (gi && g.list[0].newPage) html += PB_HTML;
      if (lay.numbering === 'section') q = 0;
      const tot = g.list.reduce((t, s) => t + secTotal(s), 0);
      const time = g.list.map(s => s.time).filter(Boolean)[0];
      if (showSecHead) html += `<h2 class="pp-sec">${lx('SECTION')} ${esc(secLetter(g.sec))}${time ? ` <small>(${lx('time')}: ${esc(timeTr(time))})</small>` : ''} <span class="pp-mk">${lx('marksW')}: ${mNum(tot)}</span></h2>`;
      g.list.forEach(s => {
        const items = s.items.filter(Boolean);
        const rtl = rtlPaper || isRtl(s.title);
        if (!items.length && !opts.slots) return;
        if (s.newPage && g.list[0] !== s) html += PB_HTML;
        const k = tKind(s.type);
        if (k === 'long' || (k === 'write' && S.method !== 'board' && false)) {
          html += `<div class="pp-part" dir="${rtl ? 'rtl' : 'ltr'}"><h3 class="pp-qh">${esc(secTitle(s))} ${marksTag(s, rtl)}</h3><p class="pp-ins">${esc(secInstr(s) ? secInstr(s) + ' ' : '')}${attemptLine(s, rtl)}</p></div>`;
          s.items.forEach((it, i) => {
            q++;
            if (!it) { if (opts.slots) html += `<div class="pp-empty">${qTag(q)} — empty slot</div>`; return; }
            html += `<div class="pp-long" dir="${dirOf(it.q)}"${refAttr(it)}><span class="pp-qn">${qTag(q)}</span><div class="pp-q">${withImgs(it, rich(it.q))}</div><span class="pp-mk">(${s.marks})</span>${opts.key ? `<div class="pp-key">✔ ${rich(it.ans)}</div>` : ''}</div>` + spaceHtml(s, it, opts);
          });
          return;
        }
        q++;
        html += `<div class="pp-part" dir="${rtl ? 'rtl' : 'ltr'}"><h3 class="pp-qh"><span class="pp-qn">${qTag(q)}</span> ${esc(secTitle(s))} ${marksTag(s, rtl)}</h3><p class="pp-ins">${esc(secInstr(s) ? secInstr(s) + ' ' : '')}${attemptLine(s, rtl)}</p></div>`;
        if (k === 'match') { html += matchHtml(s, items, opts.key); return; }
        const list = opts.slots ? s.items : items;
        const style = k === 'mcq' ? 'decimal' : rtl ? 'arabic-indic' : 'lower-roman';
        const chunk = 6;                                  // short lists are cut in blocks so a page break can fall between questions
        for (let i = 0; i < list.length; i += chunk) {
          const part = list.slice(i, i + chunk).filter(Boolean), ld = rtl || (part.length && part.filter(x => isRtl(x.q)).length * 2 > part.length) ? 'rtl' : 'ltr';
          html += `<ol class="pp-list pp-${k}" dir="${ld}" start="${i + 1}" style="list-style-type:${style}">` + list.slice(i, i + chunk).map((it, j) => it ? itemHtml(s, it, i + j, opts.key) : `<li class="pp-it pp-empty">empty slot</li>`).join('') + '</ol>';
        }
      });
    });
    html += `<p class="pp-end">${lx('end')}</p>`;
    if (bubbleOn()) html += '<div class="sbpe-pb" contenteditable="false">Page break</div>' + bubbleHtml(opts.key);
    return `<div class="pp" dir="${rtlPaper ? 'rtl' : 'ltr'}" style="${paperStyle(rtlPaper)}">${html}</div>`;
  }
  // the board's MCQ answer sheet (Section A): roll number bubbles and A–D circles for every MCQ, on its own page
  const bubbleOn = () => S.sections.some(s => tKind(s.type) === 'mcq') && (S.header.bubble != null ? !!S.header.bubble : S.method === 'board');
  function bubbleHtml(key) {
    const mcqs = []; S.sections.forEach(s => { if (tKind(s.type) === 'mcq') s.items.forEach(it => mcqs.push(it)); });
    const n = mcqs.length; if (!n) return '';
    const h = S.header, tpl = curTpl();
    const board = strip(h.board) || (tpl ? tpl.board : '') || strip(h.school);
    const opts = Math.max(4, ...mcqs.map(it => (it && it.o ? it.o.length : 4)));
    const per = Math.ceil(n / (n > 30 ? 3 : n > 10 ? 2 : 1));
    const cols = [];
    for (let c = 0; c < n; c += per) cols.push(mcqs.slice(c, c + per).map((it, j) => {
      const q = c + j + 1;
      return `<tr><td class="bs-n">${q}</td>${LETTERS.slice(0, opts).map((L, k) => `<td><span class="bs-c${key && it && it.a === k ? ' on' : ''}">${L}</span></td>`).join('')}</tr>`;
    }).join(''));
    const roll = `<table class="bs-roll"><tr>${'<td class="bs-box"></td>'.repeat(6)}</tr>${Array.from({ length: 10 }, (_, d) => `<tr>${Array.from({ length: 6 }, () => `<td><span class="bs-c sm">${d}</span></td>`).join('')}</tr>`).join('')}</table>`;
    return `<div class="pp-bubble">
      <div class="bs-head"><div class="bs-board">${esc(board)}</div><div class="bs-title">ANSWER SHEET · SECTION A (OBJECTIVE)${verLabel ? ' · VERSION ' + verLabel : ''}${key ? ' · KEY' : ''}</div>
        <div class="bs-sub">${esc(S.sname)} · ${esc(clsName(S.cls))} · ${esc([h.exam || 'Examination', h.session].filter(Boolean).join(' · '))}${(S.sections.find(s => tKind(s.type) === 'mcq') || {}).time ? ' · Time: ' + esc(S.sections.find(s => tKind(s.type) === 'mcq').time) : ''}</div></div>
      <div class="bs-top"><div class="bs-rollw"><b>Roll No.</b>${roll}</div>
        <div class="bs-info"><p>Candidate's Name: ______________________</p><p>Centre: ______________________</p><p>Signature of Candidate: ____________</p><p>Signature of Supervisor: ____________</p>
          <div class="bs-rules"><b>Instructions</b><br>Fill the circle of the correct answer completely with a blue or black pen: <span class="bs-c on">B</span><br>Do not fill more than one circle. Cutting, overwriting or using fluid gives no marks.</div></div></div>
      <div class="bs-grid">${cols.map(t => `<table class="bs-q"><thead><tr><th>Q.</th>${LETTERS.slice(0, opts).map(L => `<th>${L}</th>`).join('')}</tr></thead><tbody>${t}</tbody></table>`).join('')}</div>
      <div class="bs-foot">Total MCQs: ${n} · Marks: ${S.sections.filter(s => tKind(s.type) === 'mcq').reduce((t, s) => t + secTotal(s), 0)}</div>
    </div>`;
  }
  function setup() {
    const e = CFG.exam || {}, d = Object.assign({}, S.setup || {}, (S.doc && S.doc.setup) || {});
    return Object.assign({ size: e.size || 'A4', orient: e.orient || 'portrait', margin: +e.margin || 15, font: e.font || 'Times New Roman', fontSize: +e.fontSize || 12, lineHeight: +e.lineHeight || 1.35,
      urduFont: '', pageNumbers: e.pageNumbers !== false, header: '', footer: e.footer != null ? e.footer : 'SpaceBook Paper Maker', bw: false }, d);
  }
  const SIZES = { A4: [210, 297], Letter: [215.9, 279.4], Legal: [215.9, 355.6], A5: [148, 210] };
  function pageMm(st) { const s = SIZES[st.size] || SIZES.A4; return st.orient === 'landscape' ? [s[1], s[0]] : s; }
  // the paper's fonts: English text in the English font, Urdu/Arabic text (any element with dir=rtl, and an Urdu paper as a whole) in the Urdu font.
  // Times New Roman and Arial carry Arabic letters on Windows, so a single font-family list would never reach the Urdu font: the CSS
  // rules .pp [dir=rtl] / .pp [dir=ltr] pick --pp-ur / --pp-en instead. A design's own font is used until the teacher picks a font.
  const qf = f => "'" + String(f || '').replace(/['"<>;\\]/g, '').trim() + "'";
  function paperFonts(styleFont) {
    const st = setup();
    const en = styleFont && !st.fontSet ? String(styleFont).replace(/,\s*(sans-serif|serif)\s*$/, '')
      : qf(st.font) + (FONT_ALIAS[st.font] ? ',' + qf(FONT_ALIAS[st.font]) : '');
    const u = st.urduFont || URDU_FONTS[0];
    const ur = [u, 'Jameel Noori Nastaleeq', 'Noto Nastaliq Urdu'].filter((f, i, a) => a.indexOf(f) === i).map(qf).join(',');
    return { en: en + ',' + ur + ',serif', ur: ur + ',' + en + ',serif' };
  }
  function paperStyle(rtl, styleFont) { ensureFonts(); const st = setup(), f = paperFonts(styleFont); return `--pp-en:${f.en};--pp-ur:${f.ur};font-family:${rtl ? f.ur : f.en};font-size:${st.fontSize}pt;line-height:${st.lineHeight};--ur-lh:${+st.urduLine || 1.9}`; }
  const MM = 96 / 25.4;

  // cuts a flow of blocks into pages of the chosen size; returns {pages:[html], overflow: page no. or 0}
  function paginate(flowHtml, st) {
    st = st || setup();
    const [wmm, hmm] = pageMm(st), pad = st.margin;
    const headH = st.header ? 8 : 0, footH = (st.footer || st.pageNumbers) ? 8 : 0;
    const box = document.createElement('div');
    box.className = 'sbpm-measure';
    box.style.cssText = `position:fixed;left:-99999px;top:0;width:${(wmm - 2 * pad) * MM}px;height:20000px;overflow:hidden;visibility:hidden;contain:strict`;   // its own layout: measuring does not re-lay the whole page
    document.body.appendChild(box);
    const src = document.createElement('div'); src.innerHTML = flowHtml;
    const root = src.firstElementChild && src.firstElementChild.classList.contains('pp') ? src.firstElementChild : src;
    const limit = (hmm - 2 * pad - headH - footH) * MM;
    // one layout for the whole flow, then every block's position is read once (re-measuring after each block took seconds)
    const meas = root.cloneNode(true);
    box.appendChild(meas);
    const kids = [], orig = [];
    Array.from(meas.childNodes).forEach((n, k) => {
      if (n.nodeType === 1) { kids.push(n); orig.push(root.childNodes[k]); }
      else if (String(n.textContent).trim()) { const p = document.createElement('p'); p.textContent = n.textContent; meas.replaceChild(p, n); kids.push(p); orig.push(p.cloneNode(true)); }
    });
    const base = meas.getBoundingClientRect().top;
    const pos = el => { const r = el.getBoundingClientRect(), cs = getComputedStyle(el); return [r.top - base, r.bottom - base + (parseFloat(cs.marginBottom) || 0)]; };
    const geo = kids.map(el => ({ el, box: pos(el), rows: splittable(el) ? (el.tagName === 'TABLE' ? Array.from((el.querySelector('tbody') || el).children) : Array.from(el.children)).map(r => pos(r)) : null }));
    box.remove();
    const pages = []; let overflow = 0, cur = [], top = null;
    const newPage = () => { if (cur.length) pages.push(cur); cur = []; top = null; };
    geo.forEach((g, k) => {
      const el = g.el, src = orig[k];
      if (el.classList.contains('sbpe-pb')) { newPage(); return; }
      const [t, b] = g.box;
      if (top === null) top = t;
      if (b - top <= limit + 1) { cur.push(src.cloneNode(true)); return; }
      if (g.rows) {                                        // a list or table: as many of its rows as fit, the rest on the next page
        const isT = src.tagName === 'TABLE';
        const rows = isT ? Array.from((src.querySelector('tbody') || src).children) : Array.from(src.children);
        const start = +(src.getAttribute('start') || 1);
        const make = used => { const c = src.cloneNode(false); if (isT) { const th = src.querySelector('thead'); if (th) c.appendChild(th.cloneNode(true)); const tb = document.createElement('tbody'); c.appendChild(tb); return [c, tb]; } if (c.tagName === 'OL') c.setAttribute('start', String(start + used)); return [c, c]; };
        let [part, holder] = make(0);
        rows.forEach((r, ri) => {
          const [rt, rb] = g.rows[ri] || [t, b];
          if (top === null) top = rt;
          if (rb - top > limit + 1 && (holder.children.length || cur.length)) {
            if (holder.children.length) cur.push(part);
            newPage(); top = rt;
            [part, holder] = make(ri);
          }
          holder.appendChild(r.cloneNode(true));
          if (rb - top > limit + 1) overflow = overflow || pages.length + 1;
        });
        if (holder.children.length) cur.push(part);
        return;
      }
      if (cur.length) { newPage(); top = t; }
      cur.push(src.cloneNode(true));
      if (b - t > limit + 1) overflow = overflow || pages.length + 1;
    });
    newPage();
    const html = pages.map(list => { const p = root.cloneNode(false); list.forEach(n => p.appendChild(n)); return p.outerHTML; });
    return { pages: html.length ? html : [root.cloneNode(false).outerHTML], overflow, st, wmm, hmm };
  }
  const splittable = n => n.nodeType === 1 && (n.tagName === 'OL' || n.tagName === 'UL' || n.tagName === 'TABLE') && (n.tagName === 'TABLE' ? (n.querySelector('tbody') || n).children.length > 1 : n.children.length > 1);
  function pagesHtml(res, cls) {
    const st = res.st, n = res.pages.length;
    const sid = curStyle(), sty = sid ? STYLES[sid] : null;
    const foot = sty && (!st.footer || st.footer === 'SpaceBook Paper Maker') ? 'Learn • Practice • Excel' : st.footer;
    if (sty) return res.pages.map((p, i) => `<div class="sbpm-page ${cls || ''} pst fr-${sty[4]}${st.bw ? ' bw' : ''}" style="width:${res.wmm}mm;height:${res.hmm}mm;padding:${st.margin}mm;--ps-ac:${sty[1]};--ps-ac2:${sty[2]}">
      ${st.header ? `<div class="sbpm-run sbpm-run-h">${esc(st.header)}</div>` : ''}<div class="sbpm-page-body">${p}</div>
      <div class="sbpm-run sbpm-run-f ps-foot"><span class="ps-motto">${foot ? '◆ ' + esc(foot) + ' ◆' : ''}</span>${st.pageNumbers ? `<span class="ps-pg">Page ${i + 1} of ${n}</span>` : ''}</div></div>`).join('');
    return res.pages.map((p, i) => `<div class="sbpm-page ${cls || ''}${st.bw ? ' bw' : ''}" style="width:${res.wmm}mm;height:${res.hmm}mm;padding:${st.margin}mm">
      ${st.header ? `<div class="sbpm-run sbpm-run-h">${esc(st.header)}</div>` : ''}<div class="sbpm-page-body">${p}</div>
      ${(st.footer || st.pageNumbers) ? `<div class="sbpm-run sbpm-run-f"><span>${esc(st.footer || '')}</span>${st.pageNumbers ? `<span>Page ${i + 1} of ${n}</span>` : ''}</div>` : ''}</div>`).join('');
  }


  // ================================================================== Model Paper Library (the first screen of Paper Studio)
  const LIB = { papers: null, status: null, busy: 0, preview: null };
  const LANG_NAME = { en: 'English', ur: 'Urdu', ps: 'Pashto', ar: 'Arabic' };
  const MP_API = 'api/model-papers.php';
  const vidHeader = () => { let v = ''; try { v = window.SBHost && SBHost.visitorId ? SBHost.visitorId() : (localStorage.getItem('sb_vid') || ''); } catch (e) { v = ''; } v = String(v || '').replace(/"/g, ''); return /^[0-9a-f]{32}$/.test(v) ? { 'X-SB-Visitor': v } : {}; };
  // The last list this browser saw is shown at once (no "Opening…" wait on the slow first request); the server's list replaces it in the background.
  async function loadLibrary(force) {
    if (LIB.papers && !force) return;
    if (!LIB.papers && !force) {
      const c = lsGet('sbPaper:lib', null);
      if (c && Array.isArray(c.papers) && c.papers.length) {
        LIB.papers = c.papers; LIB.status = c.status || null; LIB.stale = true;
        loadLibrary(true).then(() => { if (UI.screen === 'library' && !UI.history) paint(); });
        return;
      }
    }
    try {
      const r = await fetch(MP_API + '?action=list', { credentials: 'same-origin', headers: Object.assign({ Accept: 'application/json' }, vidHeader()) });
      const j = await r.json();
      if (j && j.ok) { LIB.papers = j.papers || []; LIB.status = j.status || null; LIB.stale = false; LIB.offline = false; lsSet('sbPaper:lib', { papers: LIB.papers, status: LIB.status }); }
    } catch (e) { if (!LIB.papers) { const c = lsGet('sbPaper:lib', null); LIB.papers = (c && c.papers) || []; } LIB.offline = true; }
  }
  function freeBadge() {
    const st = LIB.status; if (!st) return '';
    if (st.plan) return '<span class="sbpm-free plan">✨ Unlimited downloads with your plan</span>';
    if (st.freeLeft > 0) return `<span class="sbpm-free on">🎁 ${st.freeLeft} Free Download${st.freeLeft > 1 ? 's' : ''} Available</span>`;
    return '<span class="sbpm-free used">🔒 Free Download Used</span>';
  }
  const cardUrl = p => p.thumbUrl || thumbUrl(p);
  const thumbUrl = p => `${MP_API}?action=thumb&id=${p.id}&v=${p.version || 1}-${encodeURIComponent(String(p.updatedAt || '').replace(/\D/g, ''))}`;
  const lang2 = l => (l || []).map(x => LANG_NAME[x] || x).join(', ');
  const cls2 = c => (c || []).map(x => clsName(x).replace(/^Class\s+/i, '')).join(', ');
  function designMock(id) {   // a small drawing of a Paper Studio look (no questions on it: the real paper is made from your books)
    const st = STYLES[id] || ['Board Design', '#111827', '#9ca3af', 'line', 'single'];
    return `<span class="sbpm-dmock sec-${st[3]} fr-${st[4]}" style="--a:${st[1]};--b:${st[2]}"><i class="t"></i><i class="h"></i><i class="s"></i><i></i><i></i><i class="s"></i><i></i><i></i></span>`;
  }
  function libraryView() {
    if (!LIB.papers) { loadLibrary().then(paint); return card('', '<div class="sbpm-load">Opening the Model Paper Library…</div>'); }
    const all = LIB.papers, list = all, st = LIB.status || {};   // no filters (Irfan, 2026-11-24): every published paper
    const cards = list.map(p => {
      const mine = (st.freePapers || []).includes(p.id);
      return `<article class="sbpm-mp">
        <button type="button" class="sbpm-mp-img" data-mpview="${p.id}" aria-label="Preview ${esc(p.title)}">${p.thumb ? `<img src="${cardUrl(p)}" alt="" loading="lazy" decoding="async" width="420" height="692">` : '<span>📄</span>'}<i class="sbpm-mp-acc ${p.access}">${p.access === 'free' ? 'FREE' : 'PREMIUM'}</i></button>
        <div class="sbpm-mp-b"><b>${esc(p.title)}</b>
          <div class="sbpm-mp-acts"><button type="button" class="sbpm-btn sm ghost" data-mpview="${p.id}">👁 Preview</button>
            <button type="button" class="sbpm-btn sm" data-mpdl="${p.id}" ${LIB.busy === p.id ? 'disabled' : ''}>${LIB.busy === p.id ? 'Downloading…' : mine ? '⬇ Download again' : '⬇ Download'}</button></div></div></article>`;
    }).join('');
    const designs = ['board'].concat(STYLE_IDS).map(id => `<article class="sbpm-design"><button type="button" class="sbpm-design-img" data-usedesign="${id}">${designMock(id === 'board' ? '' : id)}</button>
        <div><b>${id === 'board' ? 'Board Design' : esc(STYLES[id][0])}</b><small>${id === 'board' ? 'The BISE board paper layout' : 'School paper · same header for every design'}</small></div>
        <button type="button" class="sbpm-btn sm" data-usedesign="${id}">✨ Use this design</button></article>`).join('');
    // Irfan, 2026-11-28: the papers sit in four cards (Class 9, 10, 11, 12) and the designs in a fifth; only the chosen card is opened below
    const clsOf = p => { const c = (p.classes || []).map(x => +String(x).replace(/\D/g, '')).find(n => n >= 9 && n <= 12) || +((String(p.title).match(/Class\s*(\d+)/i) || [])[1]) || 0; return c >= 9 && c <= 12 ? c : 0; };
    const byC = { 9: [], 10: [], 11: [], 12: [], 0: [] };
    list.forEach((p, i) => byC[clsOf(p)].push(i));
    const tabs = [9, 10, 11, 12].map(n => ({ k: 'c' + n, n: String(n), t: 'Class ' + n, c: byC[n].length, sub: byC[n].length === 1 ? 'paper' : 'papers' }));
    if (byC[0].length) tabs.push({ k: 'c0', n: '📄', t: 'Other papers', c: byC[0].length, sub: 'papers' });
    tabs.push({ k: 'designs', n: '🎨', t: 'Paper designs', c: STYLE_IDS.length + 1, sub: 'templates' });
    if (UI.libTab && !tabs.some(x => x.k === UI.libTab)) UI.libTab = '';   // nothing is open until a card is chosen (Irfan, 2026-11-28)
    const tabBar = `<div class="sbpm-libtabs" role="tablist">${tabs.map(x => `<button type="button" role="tab" aria-selected="${x.k === UI.libTab}" class="sbpm-libtab lt-${x.k} ${x.k === UI.libTab ? 'on' : ''}" data-libtab="${x.k}"><span class="sbpm-lt-n">${x.n}</span><span class="sbpm-lt-t"><b>${x.t}</b><small>${x.c} ${x.sub}</small></span><i class="sbpm-lt-go" aria-hidden="true">›</i></button>`).join('')}</div>`;
    const cur = tabs.find(x => x.k === UI.libTab);
    const cardAt = i => cards.split('</article>')[i] + '</article>';
    let bodyHtml;
    if (!UI.libTab) bodyHtml = '';
    else if (UI.libTab === 'designs') bodyHtml = `<h3 class="sbpm-h3">🎨 Paper designs for Paper Studio <span class="sbpm-pill">${STYLE_IDS.length + 1}</span></h3><div class="sbpm-designs">${designs}</div>`;
    else {
      const n = +UI.libTab.slice(1), ids = byC[n];
      bodyHtml = `<h3 class="sbpm-h3">📚 ${n ? 'Class ' + n : 'Other'} model papers <span class="sbpm-pill">${ids.length}</span>${LIB.offline ? ' <span class="sbpm-pill warn">offline: last list</span>' : ''}</h3><div class="sbpm-mps">${ids.map(cardAt).join('') || '<p class="sbpm-dim">No model paper here yet.</p>'}</div>`;
    }
    return `<section class="sbpm-lib">
      ${inApp() ? `<div class="sbpm-app-banner"><span class="sbpm-app-banner-art" aria-hidden="true">🎓<i>📜</i></span><p>Explore our ready-to-use model papers for all classes!</p></div>` : ''}
      ${tabBar}${!UI.libTab && !inApp() ? `<div class="sbpm-feats"><div><i>⚡</i><span><b>Fast &amp; Easy</b><small>Create papers quickly</small></span></div><div><i>🛡️</i><span><b>Trusted Platform</b><small>For Students &amp; Teachers</small></span></div><div><i>🏆</i><span><b>Best Quality</b><small>Professional Templates</small></span></div><div><i>☁️</i><span><b>Cloud Support</b><small>Access Anywhere</small></span></div></div>` : ''}${bodyHtml}
    </section>${LIB.preview ? libPreviewHtml(LIB.preview) : ''}`;
  }
  function libPreviewHtml(id) {
    const p = (LIB.papers || []).find(x => x.id === id); if (!p) return '';
    return `<div class="sbpm-modal" data-mpclose="1"><div class="sbpm-modal-box" role="dialog" aria-label="${esc(p.title)}"><button type="button" class="sbpm-modal-x" data-mpclose="1">✕</button>
      <div class="sbpm-modal-img">${p.thumb ? `<img src="${thumbUrl(p)}" alt="${esc(p.title)}">` : '<span>📄</span>'}</div>
      <div class="sbpm-modal-b">
        <div class="sbpm-mdl-head"><span class="sbpm-mp-acc ${p.access}">${p.access === 'free' ? 'FREE' : 'PREMIUM'}</span><h3>${esc(p.title)}</h3>${p.description ? `<p>${esc(p.description)}</p>` : ''}</div>
        <div class="sbpm-mdl-grid">${[
          ['🎨', 'Paper style', p.style || 'Model paper'], ['🌐', 'Language', lang2(p.languages) || '—'], ['🎓', 'Classes', cls2(p.classes) || '—'],
          ['🏛️', 'Course', p.course === 'private' ? 'Private' : p.course === 'both' ? 'Government & Private' : 'Government'],
          ['📄', 'Pages', String(p.pages || 1)], ['💾', 'File', `PDF · ${Math.max(1, Math.round(p.size / 1024)).toLocaleString()} KB · v${p.version}`],
        ].map(([ic, k, v]) => `<div class="sbpm-mdl-it"><i aria-hidden="true">${ic}</i><span><small>${k}</small><b>${esc(v)}</b></span></div>`).join('')}
          ${p.layout ? `<div class="sbpm-mdl-it wide"><i aria-hidden="true">🧩</i><span><small>Layout</small><b>${esc(p.layout)}</b></span></div>` : ''}</div>
        <div class="sbpm-mdl-status">${freeBadge()}</div>
        <div class="sbpm-mdl-acts"><button type="button" class="sbpm-btn main" data-mpdl="${p.id}" ${LIB.busy === p.id ? 'disabled' : ''}>${LIB.busy === p.id ? 'Downloading…' : '⬇ Download PDF'}</button>${p.classes.length ? `<button type="button" class="sbpm-btn ghost" data-mpuse="${p.id}">✨ Make my own paper like this</button>` : ''}</div>
        <p class="sbpm-mdl-hint">ℹ️ The preview shows the first page. Downloading gives the whole paper.</p></div></div></div>`;
  }
  function b64(buf) { let s = ''; const b = new Uint8Array(buf); for (let i = 0; i < b.length; i += 0x8000) s += String.fromCharCode.apply(null, b.subarray(i, i + 0x8000)); return btoa(s); }
  async function libDownload(id) {
    const p = (LIB.papers || []).find(x => x.id === id); if (!p || LIB.busy) return;
    const st = LIB.status || {};
    if (!st.plan && p.access === 'free' && st.freeLeft > 0 && !(st.freePapers || []).includes(id) && !confirm(`Use your free download for “${p.title}”?\n\nYou can download ONE model paper free. After that, the Board Model Papers plan (PKR 200) downloads every model paper.`)) return;
    LIB.busy = id; paint();
    try {
      const r = await fetch(MP_API + '?action=download', { method: 'POST', credentials: 'same-origin', headers: Object.assign({ 'Content-Type': 'application/json', Accept: 'application/pdf,application/json' }, vidHeader()), body: JSON.stringify({ id }) });
      const ct = r.headers.get('Content-Type') || '';
      if (!r.ok || !/pdf/i.test(ct)) {
        const j = await r.json().catch(() => ({}));
        if (j.status) LIB.status = j.status;
        toast(j.error || 'The download did not work. Please try again.', 'warn');
        if (j.premium && window.SBAccess && SBAccess.paywall) SBAccess.paywall('models', { plan: 'models' });
        return;
      }
      const buf = await r.arrayBuffer();
      const name = (p.title.replace(/[^A-Za-z0-9 ._-]+/g, '') || 'model-paper') + '.pdf';
      if (window.SBHost && SBHost.onAction) SBHost.onAction('savePdf', JSON.stringify({ name, b64: b64(buf) }));   // the app saves it in its private store
      else { const url = URL.createObjectURL(new Blob([buf], { type: 'application/pdf' })); const a = document.createElement('a'); a.href = url; a.download = name; document.body.appendChild(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(url), 30000); }
      toast(r.headers.get('X-SB-Kind') === 'free' ? 'Downloaded. Your free download is used.' : 'Downloaded: ' + name, 'ok');
    } catch (e) { toast('No internet connection. Try again when you are online.', 'warn'); }
    finally { LIB.busy = 0; await loadLibrary(true); paint(); }
  }
  function libUse(id) {   // a model paper's class and subject (and its design) start a new paper
    const p = (LIB.papers || []).find(x => x.id === id); if (!p) return;
    const cls = (p.classes || [])[0] || '';
    const sub = (((data().subjects || {})[cls]) || []).find(s => !s.series && (p.subjects || []).some(k => subjKey(s.id) === k || subjKey(s.id).endsWith('-' + k)));
    S = Object.assign(fresh(), { cls, sid: sub ? sub.id : '', sname: sub ? sub.name : '', style: p.studioStyle || '', method: sub ? 'board' : '', step: sub ? 2 : 1, maxStep: sub ? 2 : 1 });
    LIB.preview = null; UI.screen = 'wizard'; ensureBank().then(paint);
  }
  function useDesign(id) {
    const keep = S.cls ? { cls: S.cls, course: S.course, series: S.series, sid: S.sid, sname: S.sname } : {};
    if (!S.sections.length) S = Object.assign(fresh(), keep);
    S.style = id === 'board' ? 'board' : id;
    UI.screen = 'wizard'; toast((id === 'board' ? 'Board Design' : STYLES[id][0]) + ' selected. It is used for your paper (you can change it in Step 5).', 'ok');
    paint();
  }

  // ================================================================== the wizard
  const host = () => document.getElementById('dashboard-body');
  let root = null;
  function shell() {
    const h = host(); if (!h) return null;
    if (!h.querySelector('#sbpm')) {
      h.innerHTML = '<div id="sbpm" class="sbpm"></div>';
      root = h.querySelector('#sbpm');
      root.addEventListener('click', onClick);
      document.addEventListener('keydown', e => { if (e.key === 'Escape' && UI.fs && !document.getElementById('sbpe')) { UI.fs = false; document.documentElement.classList.remove('sbpm-fs-on'); paint(); } });
      root.addEventListener('pointerdown', e => { if (e.target.classList && e.target.classList.contains('sbpm-split')) splitDrag(e); });
      root.addEventListener('input', onInput);
      root.addEventListener('change', onChange);
    }
    root = h.querySelector('#sbpm');
    return root;
  }
  const crumbs = () => {
    const bits = [];
    if (S.cls) bits.push(['🎓', clsName(S.cls)]);
    if (S.cls) bits.push(['🏛️', S.course === 'private' ? ((data().series[S.series] || {}).name || 'Private') : 'Government']);
    if (S.sid) bits.push(['📘', S.sname]);
    if (S.method) bits.push([S.method === 'board' ? '🏫' : S.method === 'own' ? '🎨' : '🖨️', S.method === 'board' ? 'Board Design' : S.method === 'own' ? 'My Own Design' : 'Print Generated Questions']);
    if (S.sections.length) bits.push(['🧮', paperTotal() + ' marks · ' + allQuestions() + ' questions']);
    return bits.length ? `<div class="sbpm-crumbs">${bits.map(b => `<span>${b[0]} ${esc(b[1])}</span>`).join('')}</div>` : '';
  };
  function stepBar() {
    return `<nav class="sbpm-steps" aria-label="Paper steps">${STEPS.map((t, i) => {
      const n = i + 1, st = n === S.step ? 'now' : n <= S.maxStep ? 'done' : '';
      return `<button type="button" class="${st}" data-go="${n}" ${n > S.maxStep ? 'disabled' : ''} title="Step ${n}: ${t}"><i>${n < S.step && n <= S.maxStep ? '✓' : n}</i><span><small>STEP ${n}</small>${STEP_ICON[n - 1]} ${t}</span></button>`;
    }).join('')}</nav>`;
  }
  // Model Paper Library inside the Android app (Irfan's mockup, 2026-11-24): a big header card, the two section pills, the free-download
  // pill and a full-width "Create a New Paper" (the website keeps top())
  function appLibTop() {
    return `<div class="sbpm-apptop"><div class="sbpm-apphead"><span class="sbpm-applogo" aria-hidden="true">📝</span>
        <div class="sbpm-apphead-t"><b>SpaceBook<br>Paper Studio</b><small>Create, practice and download model papers</small></div>
        <i class="sbpm-apptag" aria-hidden="true">Plan Smart…<br>Study Better…</i></div>
      <div class="sbpm-apppills"><button type="button" class="sbpm-btn ghost on" data-act="library">📚 Model Papers</button><button type="button" class="sbpm-btn ghost" data-act="history">🕘 Paper History</button></div>
      <div class="sbpm-appfree">${freeBadge()}</div>
      <button type="button" class="sbpm-btn main sbpm-appnew" data-act="new">✨ Create a New Paper</button></div>`;
  }
  function heroArt() { return `<svg viewBox="0 0 360 200" aria-hidden="true" focusable="false"><defs><linearGradient id="hb1" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#60a5fa"/><stop offset="1" stop-color="#2563eb"/></linearGradient><linearGradient id="hb2" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fb923c"/><stop offset="1" stop-color="#ea580c"/></linearGradient><linearGradient id="hb3" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#34d399"/><stop offset="1" stop-color="#059669"/></linearGradient></defs><ellipse cx="170" cy="182" rx="150" ry="12" fill="#1e3a8a" opacity=".12"/><rect x="40" y="140" width="200" height="30" rx="6" fill="url(#hb1)"/><rect x="40" y="142" width="200" height="4" fill="#fff" opacity=".35"/><rect x="52" y="112" width="180" height="28" rx="6" fill="url(#hb2)"/><rect x="52" y="114" width="180" height="4" fill="#fff" opacity=".35"/><rect x="62" y="86" width="164" height="26" rx="6" fill="url(#hb3)"/><rect x="62" y="88" width="164" height="4" fill="#fff" opacity=".35"/><path d="M144 28l76 26-76 26-76-26z" fill="#1e293b"/><path d="M104 66v22c0 8 18 14 40 14s40-6 40-14V66l-40 14z" fill="#334155"/><path d="M220 54v34" stroke="#fbbf24" stroke-width="3" stroke-linecap="round"/><circle cx="220" cy="92" r="5" fill="#fbbf24"/><g transform="rotate(8 292 100)"><rect x="236" y="30" width="112" height="140" rx="8" fill="#fff" stroke="#c7d8f5" stroke-width="2"/><rect x="248" y="44" width="52" height="8" rx="3" fill="#1d4ed8"/><g fill="none" stroke="#2563eb" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M250 70l5 5 9-10"/><path d="M250 98l5 5 9-10"/><path d="M250 126l5 5 9-10"/></g><g stroke="#94a3b8" stroke-width="4" stroke-linecap="round"><path d="M274 70h60"/><path d="M274 98h60"/><path d="M274 126h46"/></g></g><g transform="rotate(38 330 120)"><rect x="318" y="60" width="12" height="96" rx="5" fill="#2563eb"/><path d="M318 156l6 16 6-16z" fill="#1e293b"/><rect x="318" y="60" width="12" height="14" rx="5" fill="#1e40af"/></g></svg>`; }
  function hdrSettings() {
    const v = savedSchool(), board = v.hmode === 'board', f = (k, label, ph) => `<label>${label}<input class="sbpm-in" data-ps="${k}" value="${esc(v[k] || '')}" placeholder="${esc(ph || '')}" ${board && k !== 'board' ? 'disabled' : ''}></label>`;
    return `<section class="sbpm-hset" aria-label="Paper header settings"><header><b>🏫 Default paper header</b><button type="button" class="sbpm-gm-x" data-act="hdr-set" aria-label="Close">✕</button></header>
      <p class="sbpm-dim">Set it once: this header comes on every new paper. You can still change it on any paper.</p>
      <div class="sbpm-hset-modes">
        <label class="sbpm-hm ${board ? '' : 'on'}"><input type="radio" name="sbpm-hm" data-pshm="own" ${board ? '' : 'checked'}><span><b>My school header</b><small>My school name, address and logo on top of every paper</small></span></label>
        <label class="sbpm-hm ${board ? 'on' : ''}"><input type="radio" name="sbpm-hm" data-pshm="board" ${board ? 'checked' : ''}><span><b>Board heading</b><small>The board's own heading, without a school name or logo</small></span></label></div>
      <div class="sbpm-hset-f">${f('school', 'School / College name', 'e.g. Government High School Mingora')}${f('board', 'Board / institution line', 'Board of Intermediate & Secondary Education')}${f('address', 'Address / campus', '')}
        <label>School logo<span class="sbpm-logo-in">${v.logo && !board ? `<img src="${esc(v.logo)}" alt="">` : ''}<input type="file" accept="image/*" data-pslogo="1" ${board ? 'disabled' : ''}>${v.logo && !board ? '<button type="button" class="sbpm-x" data-act="ps-logo-remove">Remove</button>' : ''}</span></label></div>
      <p class="sbpm-dim">Saved on this device. Your next paper starts with this header.</p></section>`;
  }
  function top() {
    if (!inApp() && UI.screen === 'library' && !UI.history) {
      return `<div class="sbpm-lhero"><div class="sbpm-lhero-l"><div class="sbpm-lhero-brand"><span class="sbpm-lhero-ic" aria-hidden="true">📚</span>
          <div><h1>SpaceBook <b>Paper Studio</b></h1><p>Professional examination papers from your books</p><i class="sbpm-swoosh"></i></div></div>
          <div class="sbpm-lhero-acts"><button type="button" class="sbpm-btn ghost on" data-act="library">📊 Model Papers</button><button type="button" class="sbpm-btn ghost" data-act="history">📁 Paper History</button>${freeBadge()}<button type="button" class="sbpm-btn main sbpm-new" data-act="new">✨ Create a new paper <i class="sbpm-go">›</i></button>${S.sections.length ? '<button type="button" class="sbpm-btn ghost" data-act="save-draft">💾 Save draft</button>' : ''}<button type="button" class="sbpm-btn ghost ${UI.hdrSet ? 'on' : ''}" data-act="hdr-set">🏫 Paper header</button></div></div>
        <div class="sbpm-lhero-art">${heroArt()}</div></div>${UI.hdrSet ? hdrSettings() : ''}`;
    }
    if (inApp() && UI.screen === 'library' && !UI.history) return appLibTop();
    return `<div class="sbpm-top"><div class="sbpm-brand"><span class="sbpm-logo">📝</span><div><b>SpaceBook <em>Paper Studio</em></b><small>Professional examination papers from your books</small></div></div><span class="sbpm-motto" aria-hidden="true">Study • Prepare • Excel</span>
      <div class="sbpm-top-acts"><button type="button" class="sbpm-btn ghost ${UI.screen === 'library' ? 'on' : ''}" data-act="library">📚 Model Papers</button><button type="button" class="sbpm-btn ghost" data-act="history">📁 Paper History</button>${UI.screen === 'library' && !UI.history ? freeBadge() : ''}<button type="button" class="sbpm-btn main sbpm-new" data-act="new">✨ Create a new paper</button>${S.sections.length ? '<button type="button" class="sbpm-btn ghost" data-act="save-draft">💾 Save draft</button>' : ''}</div></div>`;
  }
  function nav(canNext, nextLabel) {
    return `<div class="sbpm-nav">${S.step > 1 ? '<button type="button" class="sbpm-btn ghost" data-act="back">← Back</button>' : '<span></span>'}
      <button type="button" class="sbpm-btn main" data-act="next" ${canNext ? '' : 'disabled'}>${nextLabel || 'Continue →'}</button></div>`;
  }
  function paint() {
    const r = shell(); if (!r) return;
    { const gpEl = document.getElementById('sbpm-gp'); if (gpEl && gpEl.scrollTop) UI.gpScroll = gpEl.scrollTop; }   // the generated paper keeps its scroll position through a shuffle or a font change
    let body = '';
    try {
      if (UI.history) body = historyView();
      else if (UI.screen === 'library') body = libraryView();
      else body = [null, step1, step2, step3, step4, step5, step6, step7][S.step]();
      if (UI.copies && !UI.history && UI.screen !== 'library') body += copiesModal();
    } catch (e) { body = `<div class="sbpm-card"><p>Something went wrong on this step: ${esc(e.message)}</p><button class="sbpm-btn" data-act="back">← Back</button></div>`; if (window.console) console.error(e); }
    // the same step drawn again (Add, Remove, a filter): every list and the page stay where the teacher was
    if (S.step !== 5 && UI.bankOpen) UI.bankOpen = false;
    document.documentElement.classList.toggle('sbpm-bank-on', !!(UI.bankOpen && S.step === 5 && !UI.history));
    const same = paint.at === S.step + (UI.history ? 'h' : '') + (UI.screen || '');
    const keep = same ? ['.sbpm-gpv', '.sbpm-genbox .sbpm-gm-b', '.sbpm-bankmodal', '.sbpm-bqs', '.sbpm-slots', '.sbpm-stabs', '.sbpm-pv'].map(q => { const el = r.querySelector(q); return [q, el ? el.scrollTop : 0, el ? el.scrollLeft : 0]; }) : [];
    const outer = []; if (same) { for (let p = r.parentElement; p; p = p.parentElement) if (p.scrollTop) outer.push([p, p.scrollTop]); }
    const winY = window.scrollY;
    r.className = 'sbpm sbpm-s' + S.step + (UI.history ? ' sbpm-hist' : '') + (UI.screen === 'library' && !UI.history ? ' sbpm-libv' : '');
    const appModal = !!window.SBHost && !UI.history && UI.screen !== 'library';   // the Android app: the seven steps open full screen
    if (appModal !== !!paint.modal) { paint.modal = appModal; document.documentElement.classList.toggle('sbpm-appmodal-on', appModal); try { SBHost.onAction('bars', appModal ? 'hide' : 'show'); } catch (x) { /* the app's bars */ } }
    r.classList.toggle('sbpm-appmodal', appModal);
    r.innerHTML = top() + (UI.history || UI.screen === 'library' ? '' : stepBar() + (S.step <= 5 ? '' : crumbs())) + `<div class="sbpm-body">${body}</div>`;
    paint.at = S.step + (UI.history ? 'h' : '') + (UI.screen || '');
    if (appModal && S.step >= 6) {                                   // the paper is made: Download stays in reach
      const ok = !validate(true).err.length;
      r.insertAdjacentHTML('beforeend', `<div class="sbpm-dlbar"><button type="button" class="sbpm-nb g" data-act="pdf" ${ok ? '' : 'disabled'}>⬇ Download paper (PDF)</button><button type="button" class="sbpm-nb b" data-act="print" ${ok ? '' : 'disabled'}>⬇ Save in app</button><button type="button" class="sbpm-nb p" data-act="save-final" ${ok ? '' : 'disabled'}>💾 Save</button></div>`);
    }
    if (same) {
      keep.forEach(([q, t, l]) => { const el = r.querySelector(q); if (el) { el.scrollTop = t; el.scrollLeft = l; } });
      outer.forEach(([p, t]) => { p.scrollTop = t; });
      if (window.scrollY !== winY) window.scrollTo(window.scrollX, winY);
    }
    if (S.step === 5 && !UI.history) { clearTimeout(paint.pv); paint.pv = setTimeout(() => { livePreview(); if (UI.genPaper) genPaperRender(); }, 60); }   // the click answers first, the paper follows
    keepLocal();
  }
  function paintBusy() { document.querySelectorAll('[data-act="save-draft"],[data-act="save-final"]').forEach(b => { b.disabled = !!UI.busy; }); }
  const card = (cls, inner) => `<section class="sbpm-card ${cls || ''}">${inner}</section>`;
  const head = (n, title, sub) => `<header class="sbpm-head"><span class="sbpm-stepno">${STEP_ICON[n - 1]}</span><div><small>STEP ${n} OF 7</small><h2>${title}</h2>${sub ? `<p>${sub}</p>` : ''}</div></header>`;

  // ---------------- STEP 1: class, course, subject
  // the level of step 1 that is being chosen now: cls | course | series | sid | done
  function s1level() {
    const ex = UI.exp1 || '', cDone = !!(UI.cDone || S.sid);
    if (!S.cls || ex === 'cls') return 'cls';
    if (!cDone || ex === 'course') return 'course';
    if (S.course === 'private' && (!S.series || ex === 'series')) return 'series';
    if (!S.sid || ex === 'sid') return 'sid';
    return 'done';
  }
  // one picture per subject for the step-1 tiles (Irfan's mock-up, 2026-11-28)
  function subjIcon(name) {
    const n = String(name || '').toLowerCase();
    const T = [[/math/, '🧮', 'a'], [/physic/, '⚛️', 'b'], [/chem/, '🧪', 'c'], [/bio/, '🍃', 'd'], [/english/, '📕', 'e'], [/urdu/, '🪶', 'f'], [/islam/, '🕌', 'g'], [/comput/, '🖥️', 'b'],
      [/pakistan|studies|civic/, '🇵🇰', 'd'], [/general sci|science/, '⚗️', 'f'], [/health|physical/, '🏃', 'd'], [/art|draw/, '🎨', 'e'], [/histor/, '🏛️', 'a'], [/geograph/, '🌍', 'b'],
      [/arab/, '📜', 'g'], [/quran|nazira|tarjuma|mutalia/, '📖', 'c'], [/pashto/, '✒️', 'f'], [/home|domestic/, '🏠', 'e'], [/econom|commerce|account/, '📊', 'a']];
    const t = T.find(x => x[0].test(n));
    return `<span class="sbpm-si si-${t ? t[2] : 'a'}" aria-hidden="true">${t ? t[1] : '📘'}</span>`;
  }
  function step1() {
    if (!INDEX) { loadIndex().then(paint); return card('', '<div class="sbpm-load">Loading the classes…</div>'); }
    const classes = classList();
    const ser = S.cls ? seriesList(S.cls) : [];
    const subs = S.cls ? subjectList() : [];
    let html = head(1, 'Select Class, Course and Subject', 'Every chapter, exercise and question bank after this follows what you choose here.');
    // each level shows only what was picked (with a Change button) once it is chosen; Change opens that level's full list again
    const pk = (lvl, label, val, icon) => `<div class="sbpm-picked"><span class="sbpm-pk-i">${icon}</span><span class="sbpm-pk-t"><small>${label}</small><b>${esc(val)}</b></span><button type="button" class="sbpm-pk-chg" data-chg1="${lvl}">Change</button></div>`;
    let L = '', R = '';
    const ex = UI.exp1 || '', cDone = !!(UI.cDone || S.sid);
    if (S.cls && ex !== 'cls') L += pk('cls', '1. Class', clsName(S.cls), '🎓');
    else R += `<h3 class="sbpm-h3">1. Class</h3><div class="sbpm-grid cls">${classes.map(c => `<button type="button" class="sbpm-tile ${S.cls === c.id ? 'on' : ''}" data-cls="${c.id}">${clsNum(c.id) ? `<span class="sbpm-cn">${clsNum(c.id)}</span>` : ''}<b>${esc(c.name)}</b><i class="sbpm-ar" aria-hidden="true">›</i><small>${INDEX.classes && INDEX.classes[clsNum(c.id)] ? INDEX.classes[clsNum(c.id)].n.toLocaleString() + ' questions' : 'Private books'}</small></button>`).join('')}</div>`;
    if (S.cls) {
      if (cDone && ex !== 'course') L += pk('course', '2. Course', S.course === 'private' ? 'Private Course' : 'Government Course', S.course === 'private' ? '🏫' : '🏛️');
      else R += `<h3 class="sbpm-h3">2. Course</h3><div class="sbpm-grid g2">
        <button type="button" class="sbpm-opt ${cDone && S.course === 'government' ? 'on' : ''}" data-course="government"><span class="sbpm-ico">🏛️</span><b>Government Course</b><small>KPK Textbook Board books</small></button>
        <button type="button" class="sbpm-opt ${cDone && S.course === 'private' ? 'on' : ''}" data-course="private" ${ser.length ? '' : 'disabled'}><span class="sbpm-ico">🏫</span><b>Private Course</b><small>${ser.length ? ser.length + ' private course' + (ser.length > 1 ? 's' : '') + ' for ' + esc(clsName(S.cls)) : 'No private course for this class yet'}</small></button></div>`;
      if (cDone && ex !== 'course' && S.course === 'private') {
        const cur = ser.find(x => x.id === S.series);
        if (cur && ex !== 'series') L += pk('series', 'Private course', cur.name, '📚');
        else R += `<h3 class="sbpm-h3">Private course</h3><div class="sbpm-grid g2">${ser.map(x => `<button type="button" class="sbpm-opt ${S.series === x.id ? 'on' : ''}" data-series="${esc(x.id)}"><span class="sbpm-ico">📚</span><b>${esc(x.name)}</b><small>${esc([x.line, x.publisher].filter(Boolean).join(' · '))}</small></button>`).join('')}</div>`;
      }
      if (cDone && ex !== 'course' && ex !== 'series' && (S.course === 'government' || S.series)) {
        if (S.sid && ex !== 'sid') L += pk('sid', '3. Subject', S.sname || S.sid, '📘');
        else R += `<h3 class="sbpm-h3">3. Subject</h3>${subs.length ? `<div class="sbpm-grid subj">${subs.map(x => {
          const n = subjCount(x.id), lang = isLang(x.id, x.name);
          return `<button type="button" class="sbpm-tile ${S.sid === x.id ? 'on' : ''}" data-sid="${esc(x.id)}">${subjIcon(x.name)}<span class="sbpm-tt"><b>${esc(x.name)}</b><small>${n ? n.toLocaleString() + ' textbook questions' : 'Board SLO questions'}${lang ? ' · language' : ''}</small></span><i class="sbpm-ar" aria-hidden="true">›</i></button>`;
        }).join('')}</div>` : '<p class="sbpm-dim">No subjects here yet.</p>'}`;
      }
    }
    // the choices made so far as a stepper (left), the choice being made as a clean panel (right)
    const level = s1level(), curS = ser.find(x => x.id === S.series);
    const rowsDef = [['cls', 'Class', S.cls ? clsName(S.cls) : '', '🎓', !!S.cls && ex !== 'cls'],
      ['course', 'Course', cDone && S.cls ? (S.course === 'private' ? 'Private Course' : 'Government Course') : '', S.course === 'private' ? '🏫' : '🏛️', !!S.cls && cDone && ex !== 'course']];
    if (S.course === 'private' && cDone) rowsDef.push(['series', 'Private course', curS ? curS.name : '', '📚', !!curS && ex !== 'series' && ex !== 'course']);
    rowsDef.push(['sid', 'Subject', S.sid && cDone ? (S.sname || S.sid) : '', '📘', !!S.sid && cDone && ex !== 'sid' && ex !== 'course' && ex !== 'series' && (S.course === 'government' || !!S.series)]);
    const stp = rowsDef.map((r, i) => `<div class="sbpm-st ${r[4] ? 'done' : (r[0] === level ? 'cur' : 'lock')}"><span class="sbpm-st-n">${r[4] ? '✓' : i + 1}</span><span class="sbpm-st-i">${r[3]}</span>
      <span class="sbpm-st-t"><small>${r[1]}</small><b>${r[4] || r[2] ? esc(r[2]) : (r[0] === level ? 'Choosing…' : 'Not chosen yet')}</b></span>${r[4] ? `<button type="button" class="sbpm-pk-chg" data-chg1="${r[0]}">Change</button>` : ''}</div>`).join('');
    const TT = { cls: ['Choose the class', 'Which class is the paper for?'], course: ['Choose the course', 'Government textbooks, or a private course.'], series: ['Choose the private course', 'Pick the private book series.'], sid: ['Choose the subject', 'The paper is made from this subject’s books and questions.'] };
    const right = level === 'done'
      ? '<div class="sbpm-s1ok"><i>✓</i><b>All set</b><span>Class, course and subject are chosen. Press <b>Continue</b> to pick the designing method, or use <b>Change</b> on the left.</span></div>'
      : `<div class="sbpm-s1h"><i aria-hidden="true">${{ cls: '🎓', course: '🏛️', series: '📚', sid: '📖' }[level] || '📖'}</i><span><b>${TT[level][0]}</b><small>${TT[level][1]}</small></span></div>` + R.replace(/<h3 class="sbpm-h3">[^<]*<\/h3>/g, '');
    return card('', html + `<div class="sbpm-s1grid"><div class="sbpm-s1l"><div class="sbpm-s1lh"><i aria-hidden="true">👤</i>Your choices</div><div class="sbpm-stp">${stp}</div></div><div class="sbpm-s1r">${right}</div></div>`
      + `<div class="sbpm-nav"><button type="button" class="sbpm-btn ghost" data-act="back1">← Back</button><button type="button" class="sbpm-btn main" data-act="next" ${S.cls && S.sid ? '' : 'disabled'}>Continue →</button></div>`);
  }

  // "Your choices" panel with Change buttons, shown beside the method cards (Irfan's mock-up, 2026-11-28)
  function choicesPanel() {
    const ser = S.cls ? seriesList(S.cls) : [], curS = ser.find(x => x.id === S.series);
    const rows = [['cls', 'Class', clsName(S.cls), '🎓'], ['course', 'Course', S.course === 'private' ? 'Private Course' : 'Government Course', S.course === 'private' ? '🏫' : '🏛️']];
    if (S.course === 'private') rows.push(['series', 'Private course', curS ? curS.name : '', '📚']);
    rows.push(['sid', 'Subject', S.sname || S.sid, '📘']);
    const mName = S.method === 'board' ? 'Board Design' : S.method === 'own' ? 'My Own Design' : S.method === 'print' ? 'Print Generated Questions' : '';
    const html = rows.map(r => `<div class="sbpm-st done"><span class="sbpm-st-n">✓</span><span class="sbpm-st-i">${r[3]}</span><span class="sbpm-st-t"><small>${r[1]}</small><b>${esc(r[2])}</b></span><button type="button" class="sbpm-pk-chg" data-chg1="${r[0]}">Change</button></div>`).join('')
      + `<div class="sbpm-st ${mName ? 'done' : 'cur'}"><span class="sbpm-st-n">${mName ? '✓' : rows.length + 1}</span><span class="sbpm-st-i">🧭</span><span class="sbpm-st-t"><small>Design method</small><b>${mName ? esc(mName) : 'Choosing…'}</b></span></div>`;
    return `<div class="sbpm-s1l"><div class="sbpm-s1lh"><i aria-hidden="true">👤</i>Your choices</div><div class="sbpm-stp">${html}</div></div>`;
  }
  // ---------------- STEP 2: method
  function step2() {
    const tpl = templatesFor();
    const opt = (id, ico, t, d, bullets, extra) => `<button type="button" class="sbpm-method ${S.method === id ? 'on' : ''} m-${id}" data-method="${id}" ${extra || ''}><span class="sbpm-mico">${ico}</span><span class="sbpm-mt"><b>${t}</b><small>${d}</small><ul>${bullets.map(b => `<li>${b}</li>`).join('')}</ul><span class="sbpm-sel">${S.method === id ? '✓ Selected' : '✓ Select'}</span></span></button>`;
    return card('', `<div class="sbpm-s1grid sbpm-s2grid">${choicesPanel()}<div class="sbpm-s1r"><div class="sbpm-s1h"><i aria-hidden="true">🧭</i><span><b>Step 2 of 7 · Choose a Paper Designing Method</b><small>You can come back and change it; your class, course and subject stay.</small></span></div><div class="sbpm-methods">
      ${opt('print', '🖨️', 'Print Generated Questions Only', 'A clean standard paper from the questions you pick, in sections, with numbering, marks and instructions.', ['Sections by question type', 'Numbering, marks, total marks', 'Edit, then print or PDF'])}
      ${opt('board', '🏫', 'Board Design', tpl.fit.length ? 'The real ' + esc(tpl.fit[0].board.replace(/^Board of Intermediate & Secondary Education, /, 'BISE ')) + ' paper format: fixed slots, live board-paper preview.' : 'Follows a board examination format with fixed question slots.', [tpl.fit.length ? tpl.fit.length + ' template' + (tpl.fit.length > 1 ? 's' : '') + ' for ' + esc(S.sname) : (tpl.other.length ? tpl.other.length + ' templates for this class' : 'No board template for this class yet'), 'Exactly the board’s question counts', 'Two-panel workspace'], CFG.templates.some(t => t.cls === S.cls) ? '' : 'disabled')}
      ${opt('own', '🎨', 'My Own Design', 'Your own sections in any order, any question types, your marks, headings, school details and logo.', ['Add, rename and reorder sections', 'Any mix of question types', 'Maximum flexibility'])}
    </div></div></div>` + nav(!!S.method));
  }

  // ---------------- STEP 3: question types / template
  function step3() {
    if (S.method === 'board') {
      const t = templatesFor();
      const row = x => `<button type="button" class="sbpm-tpl ${S.tplId === x.id ? 'on' : ''}" data-tpl="${x.id}"><div class="sbpm-tpl-h"><b>${esc(x.name)}</b><span class="sbpm-pill">${x.total} marks</span></div><small>${esc(x.board)} · ${esc(x.time)}</small>
        <div class="sbpm-tpl-parts">${x.parts.map(p => `<span><i>${esc(p.sec)}</i>${esc(p.label || tLabel(p.type))}: ${+p.attempt < +p.total ? 'any ' + p.attempt + ' of ' + p.total : p.total} × ${p.marks}</span>`).join('')}</div>${x.notes ? `<small class="sbpm-note">${esc(x.notes)}</small>` : ''}<span class="sbpm-sel">${S.tplId === x.id ? '✓ Selected' : '✓ Select'}</span></button>`;
      return card('', `<div class="sbpm-s1grid sbpm-s3grid">${choicesPanel()}<div class="sbpm-s1r"><div class="sbpm-s1h"><i aria-hidden="true">🧩</i><span><b>Step 3 of 7 · Choose the Board-Paper Template</b><small>The template fixes how many questions each part has. You fill exactly those slots.</small></span></div><div class="sbpm-s3body">` +
        (t.fit.length ? `<h3 class="sbpm-h3">⭐ For ${esc(S.sname)}</h3><div class="sbpm-tpls">${t.fit.map(row).join('')}</div>` : `<p class="sbpm-warnbox">There is no board template for ${esc(S.sname)} yet. You can use a template of another subject of ${esc(clsName(S.cls))} below, or choose My Own Design.</p>`) +
        (t.other.length ? `<details class="sbpm-more" ${t.fit.length ? '' : 'open'}><summary>Other templates of ${esc(clsName(S.cls))} (${t.other.length})</summary><div class="sbpm-tpls">${t.other.map(row).join('')}</div></details>` : '') + '</div></div></div>' + nav(!!S.tplId));
    }
    const lang = isLang(S.sid, S.sname);
    const ids = TYPE_ORDER.filter(id => typeOn(id) && (!TYPE_META[id][3] || lang));
    const tile = id => {
      const n = poolOf(id).length, on = S.types.includes(id);
      return `<button type="button" class="sbpm-type ${on ? 'on' : ''}" data-type="${id}"><span class="sbpm-tico">${tIcon(id)}</span><b>${esc(tLabel(id))}</b><small>${n ? n + ' in the bank' : 'none in the bank · your own'}</small><i class="sbpm-tick">${on ? '✓' : '+'}</i></button>`;
    };
    const gen = ids.filter(id => !TYPE_META[id][3]), lng = ids.filter(id => TYPE_META[id][3]);
    const sub3 = S.method === 'own' ? 'Pick the kinds of questions you want. In the next step you can add more sections of any type, rename and reorder them.' : 'Pick one or more. Each becomes a section of the paper.';
    return card('', `<div class="sbpm-s1grid sbpm-s3grid">${choicesPanel()}<div class="sbpm-s1r"><div class="sbpm-s1h"><i aria-hidden="true">🧩</i><span><b>Step 3 of 7 · Select Question Types</b><small>${sub3}</small></span></div><div class="sbpm-s3body">` +
      `<div class="sbpm-selall"><button type="button" class="sbpm-btn sm" data-tall="${esc(ids.join(','))}">${ids.every(id => S.types.includes(id)) ? '✕ Clear all' : '✓ Select all'} (${ids.length})</button><span class="sbpm-dim">${S.types.length} selected</span></div>` +
      `<h3 class="sbpm-h3">General question types <button type="button" class="sbpm-x" data-tall="${esc(gen.join(','))}">${gen.every(id => S.types.includes(id)) ? 'Clear' : 'Select all'}</button></h3><div class="sbpm-grid types">${gen.map(tile).join('')}</div>` +
      (S.types.includes('shapes') ? '<p class="sbpm-dim">🔷 Shapes / Diagram Questions: in Step 5 each question has a 🖼 button that opens the Drawing & Image Library (shapes, drawings, textbook pictures, your own) to put the figure with the question.</p>' : '') +
      (lng.length ? `<h3 class="sbpm-h3">Language question types <span class="sbpm-pill">${esc(S.sname)}</span> <button type="button" class="sbpm-x" data-tall="${esc(lng.join(','))}">${lng.every(id => S.types.includes(id)) ? 'Clear' : 'Select all'}</button></h3><div class="sbpm-grid types">${lng.map(tile).join('')}</div>` : `<p class="sbpm-dim">Word meanings, translation, letters, essays and the other language types are shown only for English, Urdu, Pashto and Arabic.</p>`) +
      '</div></div></div>' + nav(S.types.length > 0));
  }

  // ---------------- STEP 4: configuration
  function step4() {
    const board = S.method === 'board', own = S.method === 'own';
    const rows = S.sections.map((s, i) => {
      const avail = poolOf(s.type).length, f = filled(s);
      const err = !(+s.attempt >= 1 && +s.attempt <= s.total) ? 'Attempt must be 1 to ' + s.total : !(+s.marks > 0) ? 'Set the marks' : '';
      return `<div class="sbpm-cfg ${err ? 'bad' : ''}" data-i="${i}">
        <div class="sbpm-cfg-h"><span class="sbpm-tico">${tIcon(s.type)}</span>
          ${own ? `<input class="sbpm-in title" data-f="title" value="${esc(s.title)}" aria-label="Section name">` : `<b>${esc(s.title)}</b>`}
          <span class="sbpm-pill">${esc(tLabel(s.type))}</span>
          ${own ? `<label class="sbpm-mini">Section <select data-f="sec">${LETTERS.slice(0, 5).map(l => `<option ${s.sec === l ? 'selected' : ''}>${l}</option>`).join('')}</select></label>
            <span class="sbpm-cfg-tools"><button type="button" data-act="sec-up" ${i ? '' : 'disabled'} title="Move up">↑</button><button type="button" data-act="sec-down" ${i < S.sections.length - 1 ? '' : 'disabled'} title="Move down">↓</button><button type="button" data-act="sec-del" title="Remove section">✕</button></span>` : ''}
        </div>
        <div class="sbpm-cfg-grid">
          <label>Total questions<input type="number" min="1" max="200" data-f="total" value="${s.total}" ${board ? 'disabled' : ''}></label>
          <label>To attempt<input type="number" min="1" max="${s.total}" data-f="attempt" value="${s.attempt}" ${board ? 'disabled' : ''}></label>
          <label>Marks per question<input type="number" min="0" max="100" step="0.5" data-f="marks" value="${s.marks}" ${board ? 'disabled' : ''}></label>
          <div class="sbpm-cfg-tot"><small>Total marks</small><b>${secTotal(s)}</b><small>${s.attempt} × ${s.marks}</small></div>
        </div>
        <div class="sbpm-cfg-stats"><span>📚 Available <b>${avail}</b></span><span>✅ Selected <b>${f}</b></span><span>✍️ Attempt <b>${s.attempt}</b></span><span>🔢 Each <b>${s.marks}</b></span><span>📦 Remaining in bank <b>${Math.max(0, avail - f)}</b></span>${avail < s.total ? `<span class="warn">Only ${avail} in the bank: add your own questions for the rest</span>` : ''}</div>
        ${board ? '' : `<label class="sbpm-instr">Instructions<input class="sbpm-in" data-f="instr" value="${esc(s.instr)}"></label>`}
        <div class="sbpm-asp-in"><small>Answer writing space</small>${aspControls(s.space, 's:' + i, false)}</div>
        ${err ? `<p class="sbpm-err">${err}</p>` : ''}
      </div>`;
    }).join('');
    const addOwn = own ? `<div class="sbpm-addsec"><b>＋ Add a section</b><div>${TYPE_ORDER.filter(id => typeOn(id) && (!TYPE_META[id][3] || isLang(S.sid, S.sname))).map(id => `<button type="button" class="sbpm-chip" data-addsec="${id}">${tIcon(id)} ${esc(tLabel(id))}</button>`).join('')}</div></div>` : '';
    const v = S.sections.every(s => +s.attempt >= 1 && +s.attempt <= s.total && +s.marks > 0 && s.total > 0);
    const sub4 = board ? 'These numbers come from the board template and cannot be changed here.' : 'Total marks = questions to attempt × marks per question.';
    const parts = S.sections.map(s => secTotal(s)).join(' + '), atts = S.sections.map(s => +s.attempt || 0);
    const summary = `<div class="sbpm-sum"><span class="sbpm-sum-t"><i aria-hidden="true">🏆</i>Overall Summary</span><span class="sbpm-sum-c"><small>Total marks</small><b>${paperTotal()}</b>${S.sections.length > 1 ? `<em>(${parts})</em>` : ''}</span><span class="sbpm-sum-c"><small>Questions to attempt</small><b>${atts.reduce((t, n) => t + n, 0)}</b>${S.sections.length > 1 ? `<em>(${atts.join(' + ')})</em>` : ''}</span><span class="sbpm-sum-c"><small>Printed</small><b>${S.sections.reduce((t, x) => t + x.total, 0)}</b><em>${S.sections.length} section${S.sections.length === 1 ? '' : 's'}</em></span></div>`;
    return card('', `<div class="sbpm-s1grid sbpm-s4grid">${choicesPanel()}<div class="sbpm-s1r"><div class="sbpm-s1h"><i aria-hidden="true">⚖️</i><span><b>Step 4 of 7 · Configure Questions and Marks</b><small>${sub4}</small></span></div><div class="sbpm-s4body">` +
      rows + addOwn + (S.sections.length ? '' : '<p class="sbpm-err">Add at least one section.</p>') + summary + '</div></div></div>' + nav(v && S.sections.length > 0));
  }

  // ---------------- STEP 5: question banks (left) + live paper (right)
  const figQCount = s => poolOf(s.type).filter(r => FIGQ.test(r.q + ' ' + (r.q2 || ''))).length;
  const svgUrl = v => 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(v)));
  const FKINDS = [['all', '🧩', 'All'], ['shape', '📐', 'Shapes'], ['diagram', '🔬', 'Diagrams'], ['chart', '📊', 'Charts'], ['table', '▦', 'Tables'], ['photo', '🖼', 'Pictures']];
  // the Book figures of the subject (content/book_figures/<sid>.json, tools/build_book_figures.py), chapter by chapter, one tap to add
  function loadBankFigs() {
    if (UI.figsSid === S.sid && UI.figs && UI.figs !== 'err') return;
    UI.figsSid = S.sid; UI.figs = null;
    fetch('content/book_figures/' + encodeURIComponent(S.sid) + '.json?v=20261125b').then(r => r.status === 404 ? { figs: [] } : r.ok ? r.json() : Promise.reject(new Error('bad')))
      .then(j => { UI.figs = (j && Array.isArray(j.figs)) ? j.figs : []; }, () => { UI.figs = 'err'; }).then(() => { if (UI.figOpen) paint(); });
  }
  const miniTbl = (rows, nr, nc) => `<table class="sbpm-fg-mt">${rows.slice(0, nr).map(r => `<tr>${r.slice(0, nc).map(c => `<td>${esc(String(c).slice(0, 12))}</td>`).join('')}</tr>`).join('')}</table>`;
  function figsView(s) {
    if (UI.figs === null) { loadBankFigs(); return '<div class="sbpm-load">Opening the figures of the book…</div>'; }
    if (UI.figs === 'err') return '<p class="sbpm-dim">The book figures could not be loaded. Check the internet connection.</p><button type="button" class="sbpm-x" data-act="figs-retry">Try again</button>';
    if (!UI.figs.length) return `<p class="sbpm-dim">🧩 The ${esc(S.sname)} book has no drawn figures, tables or charts in SpaceBook data.</p>`;
    const kind = tKind(s.type), blocked = kind === 'match', q = norm(UI.q);   // an MCQ section can take a figure too (its four options are written afterwards)
    const cnt = { all: UI.figs.length }; UI.figs.forEach(f => { cnt[f.k] = (cnt[f.k] || 0) + 1; });
    const list = UI.figs.filter(f => (UI.figT === 'all' || f.k === UI.figT) && (!q || norm(f.cap + ' ' + f.q + ' ' + f.ch + ' ' + (f.rows ? f.rows.slice(0, 5).map(r => r.join(' ')).join(' ') : '')).includes(q)));
    const groups = []; const idx = {};
    list.forEach(f => { const k = f.ch || 'Other'; if (!(k in idx)) { idx[k] = groups.length; groups.push({ k, items: [] }); } groups[idx[k]].items.push(f); });
    const narrowed = !!q || UI.figT !== 'all';
    const chips = FKINDS.filter(([id]) => id === 'all' || cnt[id]).map(([id, ic, n]) => `<button type="button" class="sbpm-chip ${UI.figT === id ? 'on' : ''}" data-act="figt" data-ft="${id}">${ic} ${n} · ${cnt[id] || 0}</button>`).join('');
    const tile = f => {
      const th = f.rows ? `<span class="sbpm-fg-th tbl">${miniTbl(f.rows, 4, 4)}</span>` : `<span class="sbpm-fg-th"><img src="${f.svg ? svgUrl(f.svg) : esc(f.src)}" alt="" loading="lazy"></span>`;
      const open = UI.figSel === f.id;
      const qs = open ? `<div class="sbpm-fg-qs">${(f.qs || []).map((t, k) => `<div><span>${esc(t)}</span><button type="button" class="sbpm-x add" data-act="figadd" data-fid="${f.id}" data-fqi="${k}" ${blocked ? 'disabled' : ''}>+ Add</button></div>`).join('')}</div>` : '';
      return `<div class="sbpm-fg ${open ? 'open' : ''}"><button type="button" class="sbpm-fg-b" data-act="figsel" data-fid="${f.id}" title="${esc(f.cap)}">${th}<small>${esc(f.cap || f.q || 'Figure')}${f.pg !== '' && f.pg != null ? ' · p.' + esc(f.pg) : ''}</small></button>
        <button type="button" class="sbpm-x add sbpm-fg-add" data-act="figadd" data-fid="${f.id}" data-fqi="0" ${blocked ? 'disabled' : ''}>+ Add</button>${qs}</div>`;
    };
    const body = groups.map((g, gi) => {
      const open = UI.figCh[g.k] != null ? UI.figCh[g.k] : (narrowed || gi === 0);
      return `<div class="sbpm-fg-ch"><button type="button" class="sbpm-fg-chh ${open ? 'open' : ''}" data-act="figch" data-fch="${esc(g.k)}"><span>${open ? '▾' : '▸'}</span><b>${esc(g.k)}</b><i>${g.items.length}</i></button>${open ? `<div class="sbpm-fg-grid">${g.items.map(tile).join('')}</div>` : ''}</div>`;
    }).join('');
    return `<p class="sbpm-b2-count">${list.length} item${list.length === 1 ? '' : 's'} from the ${esc(S.sname)} book, chapter by chapter · tap + Add to put the figure and its question in this section</p>
      ${blocked ? `<p class="sbpm-warnbox">A figure question cannot go in a ${esc(tLabel(s.type))} section: switch the section tab above.</p>` : kind === 'mcq' ? '<p class="sbpm-dim">In an MCQ section the figure and its question are added with four empty options: write them in the paper editor (✏️ Edit paper).</p>' : ''}
      <div class="sbpm-b2-quick">${chips}</div><div class="sbpm-fg-list">${body || '<p class="sbpm-dim">Nothing matches that search or type.</p>'}</div>`;
  }
  function figAdd(fid, qi) {
    const s = curSec(), f = Array.isArray(UI.figs) && UI.figs.find(x => x.id === fid); if (!s || !f) return;
    const kind = tKind(s.type); if (kind === 'match') { toast('Switch to a Short, Long, Shapes or Fill section first.', 'warn'); return; }
    const txt = (f.qs && f.qs[qi]) || f.q || 'Study the figure and answer the questions.';
    const rec = { type: s.type, ref: 'fig:' + f.id + ':' + uid(), q: txt, o: kind === 'mcq' ? ['', '', '', ''] : null, a: null, ans: '', ch: -1, chName: f.ch || 'Book figures', src: 'own', topic: '', imgs: [], tables: [], space: null };
    if (f.rows) rec.tables = [{ id: uid(), cap: f.cap || '', rows: f.rows, head: f.head ? 1 : 0 }];
    else rec.imgs = [{ id: uid(), src: f.svg ? svgUrl(f.svg) : f.src, iw: f.w || 4, ih: f.h || 3, w: (f.w || 4) >= (f.h || 3) * 2.2 ? 70 : 50, align: 'center', cap: '', rot: 0, flip: false, border: false }];
    const r = addToSec(s, rec);
    if (r === 'full') { toast('All slots are filled. Remove one first.', 'warn'); return; }
    toast('Added: ' + (f.cap ? f.cap.slice(0, 50) : f.rows ? 'table' : 'figure') + ' with its question.', 'ok');
  }
  function bankList(s) {
    const q = norm(UI.q);
    const used = new Set(S.sections.flatMap(x => x.items.filter(Boolean).map(it => it.type + '|' + it.ref)));
    return poolOf(s.type).filter(r => (UI.ch === 'all' || String(r.ch) === UI.ch) && (UI.src === 'all' || r.src === UI.src) && (UI.topic === 'all' || r.topic === UI.topic) && (UI.fq !== 'fig' || FIGQ.test(r.q + ' ' + (r.q2 || '')))
      && (!q || norm(r.q + ' ' + (r.q2 || '') + ' ' + (r.o || []).join(' ')).includes(q))).map(r => Object.assign({ used: used.has(r.type + '|' + r.ref) }, r));
  }
  const FIGQ = /\b(figure|fig\.|diagram|draw|sketch|label the|shape|triangle|rectangle|square|circle|polygon|parallelogram|trapezium|rhombus|angle|graph|map|flow ?chart|cylinder|cone|sphere|cube|picture|table|chart)\b|شکل|خاکہ/i;
  const SRC = { exercise: ['📗', 'Textbook / Exercise'], slo: ['🎯', 'Board SLO-based'], own: ['✍️', 'Your own question'] };
  function bankRow(s, r) {
      const sel = !!UI.picked[r.ref], open = UI.open[r.ref];
      return `<li class="sbpm-bq ${r.used ? 'used' : ''} ${sel ? 'sel' : ''}" dir="${dirOf(r.q)}">
        <label class="sbpm-bq-c"><input type="checkbox" data-pick="${esc(r.ref)}" ${sel ? 'checked' : ''} ${r.used ? 'disabled' : ''}></label>
        <div class="sbpm-bq-b"><div class="sbpm-bq-q">${fmt(strip(r.q).slice(0, open ? 2000 : 220))}${!open && strip(r.q).length > 220 ? '…' : ''}</div>
          ${open ? `${r.o ? `<ol class="sbpm-bq-o" type="A">${r.o.map((o, j) => `<li class="${j === r.a ? 'ok' : ''}">${fmt(o)}</li>`).join('')}</ol>` : ''}${r.ans && !r.o ? `<div class="sbpm-bq-a"><b>Answer:</b> ${rich(String(r.ans).slice(0, 1500))}</div>` : ''}${r.q2 ? `<div class="sbpm-bq-a" dir="rtl">${esc(r.q2)}</div>` : ''}` : ''}
          <div class="sbpm-bq-m"><span>${esc(r.chName)}</span>${r.topic && r.topic !== 'Board SLO-based' ? `<span>${esc(r.topic.slice(0, 40))}</span>` : ''}<span class="src-${r.src}">${SRC[r.src][0]} ${SRC[r.src][1]}</span><span>${mk(s.marks)}</span>${r.used ? '<span class="in">✓ In the paper</span>' : ''}</div></div>
        <div class="sbpm-bq-acts"><button type="button" class="sbpm-x" data-act="preview-q" data-ref="${esc(r.ref)}">${open ? 'Hide' : 'Preview'}</button>
          <button type="button" class="sbpm-x img" data-bimg="${esc(r.ref)}" title="Add a shape, diagram or picture to this question (it is added to the paper with it)">🖼 Picture${(() => { const n = imgCount(s, r.ref); return n ? ` <b class="sbpm-imgn">🖼 ${n}</b>` : ''; })()}</button>
          ${r.used ? `<button type="button" class="sbpm-x rm" data-act="bank-remove" data-ref="${esc(r.ref)}">Remove</button>` : `<button type="button" class="sbpm-x add" data-act="bank-add" data-ref="${esc(r.ref)}">${UI.replace ? 'Use here' : '＋ Add'}</button>`}</div></li>`;
  }
  function step5() {
    if (!window.SBPaperImg && !imgLib) setTimeout(() => loadImgLib().catch(() => {}), 1500);   // the picture library is ready before the first 🖼 tap
    if (!S.sections.length) return card('', '<p>No sections yet.</p>' + nav(false));
    UI.sec = clamp(UI.sec, 0, S.sections.length - 1);
    const s = S.sections[UI.sec], board = S.method === 'board';
    const tabs = S.sections.map((x, i) => `<button type="button" class="sbpm-stab ${i === UI.sec ? 'on' : ''} ${filled(x) === x.total ? 'full' : ''}" data-sec="${i}"><span>${tIcon(x.type)} ${esc(strip(x.title).slice(0, 34))}</span><b>${filled(x)}/${x.total}</b></button>`).join('');
    const slots = s.items.map((it, i) => {
      const rep = UI.replace && UI.replace.sec === UI.sec && UI.replace.idx === i;
      if (!it) return `<li class="sbpm-slot empty ${rep ? 'rep' : ''}"><span class="sbpm-sn">${i + 1}</span><span class="sbpm-slot-t">Empty slot — add a question from the bank above</span><button type="button" class="sbpm-x" data-act="slot-target" data-idx="${i}">${rep ? 'Choosing…' : 'Choose'}</button></li>`;
      return `<li class="sbpm-slot ${rep ? 'rep' : ''}" dir="${dirOf(it.q)}"><span class="sbpm-sn">${i + 1}</span><span class="sbpm-slot-t">${fmt(strip(it.q).slice(0, 140))}${strip(it.q).length > 140 ? '…' : ''}<small>${SRC[it.src] ? SRC[it.src][0] + ' ' + SRC[it.src][1] : ''}${it.chName ? ' · ' + esc(it.chName) : ''} · ${mk(s.marks)}</small></span>
        <span class="sbpm-slot-acts"><button type="button" data-act="slot-up" data-idx="${i}" ${i ? '' : 'disabled'} title="Move up">↑</button><button type="button" data-act="slot-down" data-idx="${i}" ${i < s.items.length - 1 ? '' : 'disabled'} title="Move down">↓</button><button type="button" class="sbpm-imgbtn" data-pimg="${UI.sec}:${i}" title="Add a shape, diagram or picture">🖼 Picture${(it.imgs || []).length ? `<sup>${it.imgs.length}</sup>` : ''}</button><button type="button" data-act="slot-replace" data-idx="${i}" title="Replace">⇄</button><button type="button" data-act="slot-remove" data-idx="${i}" title="Remove">✕</button></span></li>`;
    }).join('');
    const list = bankList(s);
    const chapters = bank().chapters, chCount = {}, topics = {};
    poolOf(s.type).forEach(r => { chCount[r.ch] = (chCount[r.ch] || 0) + 1; if (r.topic) topics[r.topic] = (topics[r.topic] || 0) + 1; });
    const chOpts = Object.keys(chCount).sort((a, b) => +a - +b).map(c => `<option value="${c}" ${UI.ch === c ? 'selected' : ''}>${esc(bank().chName(+c))} (${chCount[c]})</option>`).join('');
    const tpOpts = Object.keys(topics).sort().slice(0, 300).map(t => `<option value="${esc(t)}" ${UI.topic === t ? 'selected' : ''}>${esc(t.slice(0, 60))} (${topics[t]})</option>`).join('');
    const srcCount = k => poolOf(s.type).filter(r => r.src === k).length;
    // the bank in the book's order: chapter by chapter, and in each chapter the textbook exercise first, then the Board SLO-based questions
    const byCh = {};
    list.forEach(r => { const g = byCh[r.ch] || (byCh[r.ch] = { ch: r.ch, name: r.chName, exercise: [], slo: [], own: [] }); (g[r.src] || g.own).push(r); });
    const groups = Object.values(byCh).sort((a, b) => (a.ch < 0 ? 1e6 : a.ch) - (b.ch < 0 ? 1e6 : b.ch));
    const narrowed = !!UI.q || UI.ch !== 'all' || UI.topic !== 'all';
    const isOpen = g => UI.chOpen && UI.chOpen[S.cls + S.sid + s.type + '|' + g.ch] != null ? UI.chOpen[S.cls + S.sid + s.type + '|' + g.ch] : (narrowed || g === groups[0]);
    UI.visible = [];
    const SUB = { exercise: '📗 Textbook / Exercise', slo: '🎯 Board SLO-based', own: '✍️ Your own' };
    const rows = groups.map(g => {
      const open = isOpen(g), n = g.exercise.length + g.slo.length + g.own.length;
      const used = [...g.exercise, ...g.slo, ...g.own].filter(r => r.used).length;
      let h = `<li class="sbpm-chg ${open ? 'open' : ''}"><button type="button" data-chg="${g.ch}" data-open="${open ? 1 : 0}"><i>${open ? '▾' : '▸'}</i><b>${esc(g.name)}</b><span>${g.exercise.length ? '📗 ' + g.exercise.length : ''}${g.slo.length ? ' · 🎯 ' + g.slo.length : ''}${used ? ' · ✓ ' + used + ' in the paper' : ''}</span></button></li>`;
      if (!open) return h;
      ['exercise', 'slo', 'own'].forEach(k => {
        const arr = g[k]; if (!arr.length) return;
        const cap = narrowed ? 120 : 60;
        h += `<li class="sbpm-srch src-${k}">${SUB[k]} <small>${arr.length}</small></li>` + arr.slice(0, cap).map(r => { UI.visible.push(r.ref); return bankRow(s, r); }).join('');
        if (arr.length > cap) h += `<li class="sbpm-dim sbpm-more-li">${arr.length - cap} more here: search or pick a topic to see them.</li>`;
      });
      return h;
    }).join('');
    const shown = UI.visible;
    const nPicked = Object.keys(UI.picked).length;
    let left = `<div class="sbpm-left">
      <div class="sbpm-stabs">${tabs}</div>
      <div class="sbpm-bank">
        <div class="sbpm-bank-h"><b>📚 Question bank · ${esc(tLabel(s.type))}</b><span>${poolOf(s.type).length} questions${UI.replace ? ` · <em>replacing question ${UI.replace.idx + 1}</em> <button type="button" class="sbpm-x" data-act="cancel-replace">Cancel</button>` : ''}</span></div>
        <div class="sbpm-filters">
          <input type="search" class="sbpm-in" data-ui="q" placeholder="🔍 Search question text…" value="${esc(UI.q)}">
          <select class="sbpm-in" data-ui="ch"><option value="all">All chapters / units</option>${chOpts}</select>
          <select class="sbpm-in" data-ui="src"><option value="all">All sources</option><option value="exercise" ${UI.src === 'exercise' ? 'selected' : ''}>📗 Textbook / Exercise (${srcCount('exercise')})</option><option value="slo" ${UI.src === 'slo' ? 'selected' : ''}>🎯 Board SLO-based (${srcCount('slo')})</option></select>
          <select class="sbpm-in" data-ui="topic"><option value="all">All topics / exercises</option>${tpOpts}</select>
          <select class="sbpm-in" disabled title="The books do not record a difficulty level"><option>Difficulty: not recorded</option></select>
        </div>
        <div class="sbpm-bank-acts"><button type="button" class="sbpm-btn sm" data-act="add-picked" ${nPicked ? '' : 'disabled'}>Add selected (${nPicked})</button>
          <button type="button" class="sbpm-btn sm ghost" data-act="pick-all">Select all in open chapters</button>
          <button type="button" class="sbpm-btn sm ghost" data-act="random">🎲 Random fill</button>
          <button type="button" class="sbpm-btn sm ghost" data-act="clear-sec">🧹 Clear section</button>
          <button type="button" class="sbpm-btn sm sbpm-ownbtn ${UI.ownOpen ? 'on' : ''}" data-act="own-q">✍️ Add your own question with diagram</button></div>
        ${UI.ownOpen ? ownHtml(s) : ''}
        <ul class="sbpm-bqs">${rows || `<li class="sbpm-none">${poolOf(s.type).length ? 'Nothing matches the filters.' : 'The bank has no ' + esc(tLabel(s.type)) + ' for ' + esc(S.sname) + '. Add your own question above.'}</li>`}</ul>
        <p class="sbpm-dim">${list.length} question${list.length === 1 ? '' : 's'} in ${groups.length} chapter${groups.length === 1 ? '' : 's'}: tap a chapter to open it.</p>
      </div>
      <div class="sbpm-secinfo"><div><b>✅ Selected questions · ${esc(s.title)}</b><small>${board ? 'Board template: exactly ' + s.total + ' question' + (s.total > 1 ? 's' : '') : s.total + ' questions'} · attempt ${s.attempt} · ${mk(s.marks)} each · <b>${secTotal(s)}</b> marks</small></div>
        <div class="sbpm-progress"><i style="width:${Math.round(100 * filled(s) / Math.max(1, s.total))}%"></i></div>
        <small>${filled(s)} selected · ${s.total - filled(s)} remaining${s.total - filled(s) ? ' — missing slots: ' + s.items.map((x, i) => x ? 0 : i + 1).filter(Boolean).slice(0, 12).join(', ') : ''}</small></div>
      <div class="sbpm-asp-in s5"><small>✍️ Answer space under these questions</small>${aspControls(s.space, 's:' + UI.sec, false)}</div>
      <ol class="sbpm-slots">${slots}</ol>
      ${!board ? `<div class="sbpm-slotbar"><button type="button" class="sbpm-x" data-act="slot-add">＋ One more slot</button>${s.total > 1 ? '<button type="button" class="sbpm-x" data-act="slot-less">− Remove last slot</button>' : ''}</div>` : ''}
      </div>`;
    const tplName = curStyle() ? STYLES[curStyle()][0] : 'Board Design';
    const right = `<div class="sbpm-right">
      <div class="sbpm-tplbar"><span class="sbpm-tplname">🎨 Template: <b>${esc(tplName)}</b></span><button type="button" class="sbpm-btn sm ${UI.stylesOpen ? '' : 'ghost'}" data-act="styles-tab">${UI.stylesOpen ? '▴ Close templates' : '🎨 Change Template'}</button></div>
      ${UI.stylesOpen ? `<div class="sbpm-tplpick"><button type="button" class="sbpm-style ${curStyle() ? '' : 'on'}" data-style="board"><span class="sbpm-style-mock sec-line fr-single" style="--a:#111827;--b:#9ca3af"><i></i><i></i><i></i></span><small>Board Design</small></button>${styleGallery().replace('<div class="sbpm-styles">', '').replace(/<\/div>$/, '')}</div>` : ''}
      <div class="sbpm-pv-bar"><b>${curStyle() ? '📄 Live paper' : board ? '🏫 Live board paper' : '📄 Live paper'}</b><span id="sbpm-pv-info"></span>
      <span class="sbpm-zoom"><button type="button" data-act="zoom-out" title="Smaller">−</button><span>${Math.round(UI.zoom * 100)}%</span><button type="button" data-act="zoom-in" title="Bigger">＋</button></span>
      <button type="button" class="sbpm-btn sm sbpm-fsbtn" data-act="${UI.fs ? 'fs-exit' : 'fs'}">${UI.fs ? '✕ Exit Full Screen' : '⛶ Full Screen'}</button></div><div class="sbpm-pv" id="sbpm-pv"></div></div>`;
    // the question bank opens in its own full-screen window (Irfan, 2026-11-24); the left panel keeps the section tabs and the chosen questions
    const bi = left.indexOf('<div class="sbpm-bank">'), si = left.indexOf('<div class="sbpm-secinfo">');
    let bankHtml = '';
    if (bi > 0 && si > bi) {
      const nFilt = (UI.ch !== 'all' ? 1 : 0) + (UI.src !== 'all' ? 1 : 0) + (UI.topic !== 'all' ? 1 : 0) + (UI.fq !== 'all' ? 1 : 0), fOpen = UI.fOpen || nFilt > 0;
      bankHtml = `<div class="sbpm-bank sbpm-bank2">
        <input type="search" class="sbpm-in sbpm-b2-search" data-ui="q" placeholder="🔍 Search questions…" value="${esc(UI.q)}">
        <div class="sbpm-b2-quick">
          <button type="button" class="sbpm-chip ${fOpen ? 'on' : ''}" data-act="b2-filters">⚙️ Filters${nFilt ? ' · ' + nFilt : ''}</button>
          <button type="button" class="sbpm-chip" data-act="pick-all">☑ Select all</button>
          <button type="button" class="sbpm-chip" data-act="random">🎲 Pick for me</button>
          <button type="button" class="sbpm-chip" data-act="clear-sec">🧹 Clear</button>
          <button type="button" class="sbpm-chip ${UI.ownOpen ? 'on' : ''}" data-act="own-q">✍️ My own</button>
          <button type="button" class="sbpm-chip ${UI.figOpen ? 'on' : ''}" data-act="figs">🧩 Book figures</button>
        </div>
        ${fOpen ? `<div class="sbpm-filters sbpm-b2-f">
          <select class="sbpm-in" data-ui="ch"><option value="all">All chapters / units</option>${chOpts}</select>
          <select class="sbpm-in" data-ui="src"><option value="all">All sources</option><option value="exercise" ${UI.src === 'exercise' ? 'selected' : ''}>📗 Textbook / Exercise (${srcCount('exercise')})</option><option value="slo" ${UI.src === 'slo' ? 'selected' : ''}>🎯 Board SLO-based (${srcCount('slo')})</option></select>
          <select class="sbpm-in" data-ui="topic"><option value="all">All topics / exercises</option>${tpOpts}</select>
          <select class="sbpm-in" data-ui="fq"><option value="all">All questions</option><option value="fig" ${UI.fq === 'fig' ? 'selected' : ''}>🖼 Only questions about a figure, shape, diagram, table or chart (${figQCount(s)})</option></select></div>` : ''}
        ${UI.ownOpen ? ownHtml(s) : ''}
        ${UI.figOpen ? figsView(s) : `<p class="sbpm-b2-count">${list.length} question${list.length === 1 ? '' : 's'}${UI.replace ? ` · choosing the question for place ${UI.replace.idx + 1}` : ' · tick the ones you want, then press Add'}</p>
        <ul class="sbpm-bqs">${rows || `<li class="sbpm-none">${poolOf(s.type).length ? 'Nothing matches. Clear the search or filters.' : 'The bank has no ' + esc(tLabel(s.type)) + ' for ' + esc(S.sname) + '. Use “My own”.'}</li>`}</ul>`}
        <div class="sbpm-b2-bar" ${nPicked && !UI.figOpen ? '' : 'hidden'}><span><b>${nPicked}</b> selected</span><button type="button" class="sbpm-btn main" data-act="add-picked">Add to paper ✓</button></div>
      </div>`;
      left = left.slice(0, bi) + `<button type="button" class="sbpm-bankopen" data-act="bank-open"><span>📚</span><b>Open the question bank</b><small>${poolOf(s.type).length} ${esc(tLabel(s.type))} · filters, Select all, Random fill, Preview and Add</small><i>${filled(s)}/${s.total}</i></button>` + left.slice(si);
    }
    const bankModal = UI.bankOpen && bankHtml ? `<div class="sbpm-bankmodal" role="dialog" aria-label="Question bank"><div class="sbpm-bankmodal-top"><div class="sbpm-bm-t"><small>CHOOSE QUESTIONS</small><b>${tIcon(s.type)} ${esc(strip(s.title))}</b><div class="sbpm-bm-pg"><i style="width:${Math.round(100 * filled(s) / Math.max(1, s.total))}%"></i></div><span>${filled(s)} of ${s.total} chosen</span></div>
        <button type="button" class="sbpm-nb g" data-act="bank-close">✓ Done</button></div>${S.sections.length > 1 ? `<div class="sbpm-stabs">${tabs}</div>` : ''}${UI.replace ? `<p class="sbpm-warnbox">Choosing a new question for place ${UI.replace.idx + 1}: tap <b>Use here</b> on the one you want. <button type="button" class="sbpm-x" data-act="cancel-replace">Cancel</button></p>` : ''}${bankHtml}</div>` : '';
    const v = validate(false);
    // Irfan's mock-up (2026-11-28): Your choices | section tiles, the slot list, the two ways to fill, one summary bar, Back / Continue
    const mtabsHtml = `<div class="sbpm-mtabs"><button type="button" class="${UI.view === 'bank' ? 'on' : ''}" data-view="bank">📚 Questions</button><button type="button" class="${UI.view === 'paper' ? 'on' : ''}" data-view="paper">📄 Paper preview</button></div>`;
    const tiles = S.sections.map((x, i) => `<button type="button" class="sbpm-s5t ${i === UI.sec ? 'on' : ''} ${filled(x) === x.total ? 'full' : ''}" data-sec="${i}"><span class="sbpm-tico">${tIcon(x.type)}</span><span class="sbpm-s5t-t"><b>${esc(strip(x.title).slice(0, 30))}</b><small>${filled(x)} / ${x.total}</small></span></button>`).join('');
    const sumParts = S.sections.map(x => secTotal(x)).join(' + '), sumAtt = S.sections.map(x => +x.attempt || 0);
    const chosen = S.sections.reduce((t, x) => t + filled(x), 0), slotsAll = S.sections.reduce((t, x) => t + x.total, 0);
    const sum5 = `<div class="sbpm-sum"><span class="sbpm-sum-t"><i aria-hidden="true">🧮</i>Total marks</span><span class="sbpm-sum-c"><b>${paperTotal()}</b>${S.sections.length > 1 ? `<em>(${sumParts})</em>` : ''}</span><span class="sbpm-sum-c"><small>Questions to attempt</small><b>${sumAtt.reduce((t, n) => t + n, 0)}</b>${S.sections.length > 1 ? `<em>(${sumAtt.join(' + ')})</em>` : ''}</span><span class="sbpm-sum-c"><small>Chosen</small><b>${chosen}</b><em>of ${slotsAll} slots${v.err.length ? ' · ' + v.err.length + ' to fix' : ' · ✓ ready'}</em></span></div>`;
    return bankModal + genPaperModal() + genModal() + card('', `<div class="sbpm-s1grid sbpm-s5grid">${choicesPanel()}<div class="sbpm-s1r"><div class="sbpm-s5tiles">${tiles}</div>
      <div class="sbpm-s5panel"><div class="sbpm-s5ph"><b>✅ Select Questions from Bank</b>${mtabsHtml}</div>
      <div class="sbpm-work v-${UI.view}${UI.fs ? ' fs' : ''}" style="--lw:${UI.lw || 46}%">${UI.fs ? `<div class="sbpm-fsbar"><b>📝 Paper Studio · Select questions</b><span>${esc(S.sname)} · ${esc(clsName(S.cls))} · ${paperTotal()} marks</span><button type="button" class="sbpm-btn sm" data-act="fs-exit">✕ Exit Full Screen</button></div>` : ''}${left}<div class="sbpm-split" title="Drag to resize the two panels"></div>${right}</div></div>
      ${genBar()}</div></div>` + sum5 + nav(S.sections.some(x => filled(x) > 0), 'Continue →'));
  }
  function livePreview() {
    const pv = document.getElementById('sbpm-pv'); if (!pv) return;
    if (!UI.zoomSet) { UI.zoom = fitZoom(pv, pageMm(setup())[0], 1.2); const z = document.querySelector('.sbpm-zoom span'); if (z) z.textContent = Math.round(UI.zoom * 100) + '%'; }   // the paper fills the preview's width until the teacher zooms
    markRefs = true; let flow; try { flow = paperHtml({ slots: S.method === 'board' }); } finally { markRefs = false; }
    const res = paginate(flow);
    const keepTop = pv.scrollTop;
    pv.innerHTML = `<div class="sbpm-pages" style="zoom:${UI.zoom};width:${res.wmm}mm">${pagesHtml(res)}</div>`;
    pv.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
    pv.scrollTop = keepTop;                                   // the paper stays where it was ...
    const hit = UI.lastAdded && Array.from(pv.querySelectorAll('[data-pq]')).find(e => e.getAttribute('data-pq') === UI.lastAdded);
    if (hit) {                                                // ... or shows the question just added, highlighted
      UI.lastAdded = '';
      const pr = pv.getBoundingClientRect(), hr = hit.getBoundingClientRect();
      pv.scrollTop += (hr.top - pr.top) - pr.height / 3;
      hit.classList.add('pp-new'); setTimeout(() => hit.classList.remove('pp-new'), 2200);
    }
    const info = document.getElementById('sbpm-pv-info'); if (info) info.textContent = res.pages.length + ' page' + (res.pages.length > 1 ? 's' : '') + ' · ' + paperTotal() + ' marks';
  }

  // ---------------- STEP 6: exam details, validation, the editor
  function headerForm() {
    const h = S.header;
    const hs = CFG.headers.map(x => `<option value="${x.id}" ${h.headerId === x.id ? 'selected' : ''}>${x.mine ? '★ ' : ''}${esc(x.name)}</option>`).join('');
    const f = (k, label, ph) => `<label>${label}<input class="sbpm-in" data-h="${k}" value="${esc(h[k] || '')}" placeholder="${esc(ph || '')}"></label>`;
    return `<div class="sbpm-hdr"><div class="sbpm-hdr-top"><h3 class="sbpm-h3">Paper header and examination details</h3>
      <label class="sbpm-mini">Header template <select data-act-change="header-tpl"><option value="">— choose —</option>${hs}</select></label>
      <button type="button" class="sbpm-btn sm ghost" data-act="header-save">★ Save as my header</button></div>
      <div class="sbpm-hdr-grid">${f('board', 'Board / institution line', 'Board of Intermediate & Secondary Education')}${f('school', 'School / College name')}${f('address', 'Address / campus')}
        ${f('exam', 'Examination name', 'Annual Examination')}${f('session', 'Academic session', '2026-27')}${f('time', 'Time allowed', '3 hours')}
        <label>Date<input class="sbpm-in" type="date" data-h="date" value="${esc(h.date || '')}"></label>
        <label>Institution logo<span class="sbpm-logo-in">${h.logo ? `<img src="${esc(h.logo)}" alt="">` : ''}<input type="file" accept="image/*" data-logo="1">${h.logo ? '<button type="button" class="sbpm-x" data-act="logo-remove">Remove</button>' : ''}</span></label>
        ${S.sections.some(x => tKind(x.type) === 'mcq') ? `<label class="sbpm-check"><input type="checkbox" data-h="bubble" ${bubbleOn() ? 'checked' : ''}> MCQ bubble answer sheet (Section A, own page)</label>` : ''}
        <label class="sbpm-check"><input type="checkbox" data-h="showStudent" ${h.showStudent !== false ? 'checked' : ''}> Student name, roll number and section boxes</label></div>
      <label class="sbpm-wide">General instructions<textarea class="sbpm-in" data-h="instructions" rows="2">${esc(h.instructions || '')}</textarea></label>
      <label class="sbpm-wide">Paper title (for Paper History)<input class="sbpm-in" data-title="1" value="${esc(S.title || autoTitle())}"></label></div>`;
  }
  function valBox(v) {
    return `<div class="sbpm-valbox">${v.err.length ? `<div class="sbpm-val"><b>❌ Must be fixed before printing</b><ul>${v.err.map(e => `<li>${esc(e)}</li>`).join('')}</ul></div>` : '<div class="sbpm-val ok">✓ The paper is complete: marks, attempts, slots and numbering are correct.</div>'}
      ${v.warn.length ? `<div class="sbpm-val warn"><b>⚠️ Please check</b><ul>${v.warn.map(e => `<li>${esc(e)}</li>`).join('')}</ul></div>` : ''}</div>`;
  }
  function step6() {
    const v = validate(true);
    setTimeout(() => sidePreview('sbpm-s6-pv'), 30);
    return card('', head(6, 'Review and Edit the Paper', 'Fill in the header, check the paper, then open the full-screen editor to change anything before printing.') + `<div class="sbpm-rev"><div class="sbpm-rev-l">` + headerForm() + sectionTable() + answerSpaceCard() + setupCard(false) + valBox(v) + `</div><div class="sbpm-rev-r sbpm-pv" id="sbpm-s6-pv"></div></div>` +
      `<div class="sbpm-edit-cta"><div><b>✍️ Full-screen paper editor</b><small>Word-style editing: fonts, colours, alignment, lists, tables, pictures, logo, find & replace, page breaks, headers and footers, page numbers, margins, paper size, Urdu / Pashto / Arabic right-to-left.</small>
        ${S.doc && S.doc.edited ? '<small class="sbpm-note">You have edited this paper. The editor opens your edited copy.</small>' : ''}</div><button type="button" class="sbpm-btn main big" data-act="editor">Open the paper editor</button></div>` +
      nav(!v.err.length, 'Print / PDF →'));
  }

  // page settings shared by Steps 6 and 7 (also in the editor's Page setup)
  function setupCard(full) {
    const st = setup();
    const o = (k, list, lab) => `<label>${lab}<select class="sbpm-in" data-setup="${k}">${list.map(x => `<option value="${x[0]}" ${String(st[k]) === String(x[0]) ? 'selected' : ''}>${x[1]}</option>`).join('')}</select></label>`;
    return `<div class="sbpm-setup"><h3 class="sbpm-h3">📐 Page settings</h3><div class="sbpm-setup-grid">
      ${o('size', Object.keys(SIZES).map(k => [k, k + (k === 'A4' ? ' (210 × 297 mm)' : '')]), 'Paper size')}
      ${o('orient', [['portrait', 'Portrait'], ['landscape', 'Landscape']], 'Orientation')}
      <label>Margins (mm)<input class="sbpm-in" type="number" min="5" max="40" data-setup="margin" value="${st.margin}"></label>
      <label>Font size (pt)<input class="sbpm-in" type="number" min="8" max="20" data-setup="fontSize" value="${st.fontSize}"></label>
      ${full ? '' : `<label>Header (top of every page)<input class="sbpm-in" data-setup="header" value="${esc(st.header || '')}"></label><label>Footer<input class="sbpm-in" data-setup="footer" value="${esc(st.footer || '')}"></label>`}
      <label class="sbpm-check"><input type="checkbox" data-setup="pageNumbers" ${st.pageNumbers ? 'checked' : ''}> Page numbers</label>
      <label class="sbpm-check"><input type="checkbox" data-setup="bw" ${st.bw ? 'checked' : ''}> Black &amp; white (for ordinary school printers)</label>
      ${bubbleOn() || S.sections.some(x => tKind(x.type) === 'mcq') ? `<label class="sbpm-check"><input type="checkbox" data-h="bubble" ${bubbleOn() ? 'checked' : ''}> MCQ bubble answer sheet</label>` : ''}
    </div></div>`;
  }
  // the sections at a glance in Step 6: marks, questions, numbering
  function sectionTable() {
    let q = 0;
    const board = S.method === 'board', lay = setup(), N = S.sections.length;
    const rows = S.sections.map((x, i) => {
      const f = filled(x), a = q + 1; q += f;
      const open = UI.s6open && UI.s6open[i];
      const qs = open ? `<tr class="sbpm-s6qs"><td colspan="6"><ol class="sbpm-s6ql">${x.items.map((it, j) => it ? `<li><textarea class="sbpm-in" rows="${Math.min(5, Math.max(1, Math.ceil(strip(it.q).length / 70)))}" data-s6q="${i}:${j}" dir="${dirOf(it.q)}" aria-label="Question ${j + 1}">${esc(it.q)}</textarea><button type="button" class="sbpm-x sbpm-imgbtn" data-pimg="${i}:${j}">🖼 Picture${(it.imgs || []).length ? ' (' + it.imgs.length + ')' : ''}</button>${it.o ? `<small>${it.o.map((o, k) => `${LETTERS[k]}. ${esc(strip(o).slice(0, 40))}`).join(' · ')}</small>` : ''}</li>` : `<li class="sbpm-dim">Empty slot</li>`).join('')}</ol><small class="sbpm-dim">Changes show on the paper at once. Options, pictures and formatting are changed in the full-screen editor.</small></td></tr>` : '';
      return `<tr class="${f < x.total ? 'bad' : ''}"><td class="sbpm-s6name"><span>${tIcon(x.type)} ${esc(x.sec)}</span><input class="sbpm-in" data-s6="title" data-i="${i}" value="${esc(x.title)}" aria-label="Section name">
          <input class="sbpm-in sbpm-s6ins" data-s6="instr" data-i="${i}" value="${esc(x.instr || '')}" placeholder="Instructions for this section" aria-label="Section instructions"></td>
        <td>${f}/${x.total}</td><td>${f ? (lay.numbering === 'section' ? 'own' : a + '–' + q) : '—'}</td><td>${x.attempt} × ${x.marks}</td><td><b>${secTotal(x)}</b></td>
        <td class="sbpm-s6tools"><button type="button" class="sbpm-x" data-act="s6-q" data-i="${i}">${open ? '▴ Close' : '✏️ Edit text'}</button><button type="button" class="sbpm-x" data-gosec="${i}">Questions</button>
          <label class="sbpm-check sm" title="Start this section on a new page"><input type="checkbox" data-s6pb="${i}" ${x.newPage ? 'checked' : ''}> ⤓ New page</label>
          ${board ? '' : `<span class="sbpm-cfg-tools"><button type="button" data-act="s6-up" data-i="${i}" ${i ? '' : 'disabled'} title="Move up">↑</button><button type="button" data-act="s6-down" data-i="${i}" ${i < N - 1 ? '' : 'disabled'} title="Move down">↓</button><button type="button" data-act="s6-del" data-i="${i}" title="Remove section">✕</button></span>`}</td></tr>${qs}`;
    }).join('');
    const target = +S.header.target > 0 ? +S.header.target : 0, ok = !target || target === paperTotal();
    return `<div class="sbpm-secs"><h3 class="sbpm-h3">🧮 Sections, questions and marks <span class="sbpm-pill ${ok ? 'ok' : 'bad'}">${paperTotal()} marks</span></h3>
      <div class="sbpm-s6tbl"><table><thead><tr><th>Section (name and instructions)</th><th>Questions</th><th>Numbers</th><th>Attempt × marks</th><th>Total</th><th></th></tr></thead><tbody>${rows}</tbody></table></div>
      <div class="sbpm-s6opts">
        <label>Question numbering<select class="sbpm-in" data-setup="numbering"><option value="continuous" ${lay.numbering !== 'section' ? 'selected' : ''}>Continuous (Q.1, Q.2 … through the paper)</option><option value="section" ${lay.numbering === 'section' ? 'selected' : ''}>Start again in every section</option></select></label>
        <label>Marks check: expected total<input class="sbpm-in" type="number" min="0" max="1000" data-h="target" value="${target || ''}" placeholder="e.g. 75"></label>
        <span class="sbpm-mcheck ${ok ? 'ok' : 'bad'}">${target ? (ok ? '✓ Marks add up to ' + target : '✕ ' + paperTotal() + ' of ' + target + ' marks') : 'Sections add up to ' + paperTotal() + ' marks'}</span>
      </div>
      <div class="sbpm-mp-acts"><button type="button" class="sbpm-x" data-go="4">⚖️ Change marks and sections (Step 4)</button></div></div>`;
  }
  // the answer key on its own: every answer, numbered as on the paper
  function keyHtml() {
    const rtlPaper = isRtlPaper(), lay = setup(), styled = !!curStyle();
    let q = 0, n = 0, lastSec = null, html = `<header class="pp-hd"><div class="pp-hd-t"><div class="pp-exam">ANSWER KEY</div><div class="pp-school">${esc(strip(S.header.school) || strip(S.header.board) || '')}</div></div>
      <table class="pp-meta"><tr><td><b>Class:</b> ${esc(clsName(S.cls))}</td><td><b>Subject:</b> ${esc(S.sname)}</td><td><b>Total Marks:</b> ${paperTotal()}</td></tr></table></header>`;
    const ans = it => { const k = it.o ? it.o[it.a] : ''; return it.o && it.a != null ? `<b>(${LETTERS[it.a]})</b> ${fmt(k)}` : rich(it.ans || '—'); };
    S.sections.forEach(s => {
      const items = s.items.filter(Boolean); if (!items.length) return;
      if (lastSec !== s.sec && lastSec !== null && lay.numbering === 'section') { q = 0; n = 0; }
      lastSec = s.sec;
      const k = tKind(s.type), rtl = rtlPaper || isRtl(s.title);
      if (styled || k === 'long') {
        html += `<h3 class="pp-qh" dir="${rtl ? 'rtl' : 'ltr'}">${esc(s.sec)} · ${esc(secTitle(s))}</h3><ol class="pp-list pp-keyl" style="list-style:none;padding:0">` + items.map(it => { const no = styled ? ++n : ++q; return `<li class="pp-it" dir="${dirOf(it.q)}"><b>${styled ? no + '.' : 'Q.' + no}</b> ${ans(it)}</li>`; }).join('') + '</ol>';
        return;
      }
      q++;
      if (k === 'match') { html += `<h3 class="pp-qh"><span class="pp-qn">${qTag(q)}</span> ${esc(secTitle(s))}</h3><ol class="pp-list">${items.map(it => `<li class="pp-it">${fmt(it.q)} → ${fmt(it.ans)}</li>`).join('')}</ol>`; return; }
      html += `<h3 class="pp-qh" dir="${rtl ? 'rtl' : 'ltr'}"><span class="pp-qn">${qTag(q)}</span> ${esc(secTitle(s))}</h3><ol class="pp-list" style="list-style-type:${k === 'mcq' ? 'decimal' : rtl ? 'arabic-indic' : 'lower-roman'}">` + items.map(it => `<li class="pp-it" dir="${dirOf(it.q)}">${ans(it)}</li>`).join('') + '</ol>';
    });
    return `<div class="pp" dir="${rtlPaper ? 'rtl' : 'ltr'}" style="${paperStyle(rtlPaper)}">${html}</div>`;
  }
  function sidePreview(id) {
    const pv = document.getElementById(id); if (!pv) return;
    const html = S.doc && S.doc.html && !S.docStale ? S.doc.html : paperHtml();
    const res = paginate(html, setup());
    pv.innerHTML = `<div class="sbpm-pv-bar"><b>📄 ${id === 'sbpm-final-pv' ? 'Print preview' : 'Full paper'}</b><span>${res.pages.length} page${res.pages.length > 1 ? 's' : ''} · ${paperTotal()} marks${res.overflow ? ' · ⚠ page ' + res.overflow + ' overflows' : ''}</span></div><div class="sbpm-pages" style="zoom:${fitZoom(pv, res.wmm, 1)};width:${res.wmm}mm">${pagesHtml(res)}</div>`;
    pv.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
  }

  // ---------------- versions: the same paper printed in many versions, the MCQs in another order in each one (and their options, when chosen).
  // Version A is the paper as made. The mix comes from S.copies.seed, so the same versions (and their answer keys) can be printed again later.
  const COPY_MAX = 60;
  const verName = n => n < 26 ? String.fromCharCode(65 + n) : String.fromCharCode(64 + Math.floor(n / 26)) + String.fromCharCode(65 + n % 26);
  function seeded(seed) { let a = seed >>> 0; return () => { a = (a + 0x6D2B79F5) >>> 0; let t = a; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
  const NO_MIX = /all of (the|these)|none of (the|these)|both|above|تمام|دونوں|کوئی نہیں|ان میں سے|مندرجہ بالا/i;   // options that point at other options keep their order
  const newSeed = () => 1 + Math.floor(Math.random() * 2e9);
  function copyCfg() { S.copies = Object.assign({ n: 4, opts: true, seed: newSeed() }, S.copies || {}); S.copies.n = clamp(Math.round(+S.copies.n || 4), 2, COPY_MAX); return S.copies; }
  const mcqList = () => { const l = []; S.sections.forEach(s => { if (tKind(s.type) === 'mcq') s.items.forEach(it => { if (it) l.push(it); }); }); return l; };
  function versionSections(v, c) {
    if (!v) return S.sections;
    const rnd = seeded(c.seed + v * 7919);
    const mix = arr => { const a = arr.slice(); for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(rnd() * (i + 1)); const t = a[i]; a[i] = a[j]; a[j] = t; } return a; };
    return S.sections.map(s => {
      if (tKind(s.type) !== 'mcq') return s;
      const filled = s.items.filter(Boolean);
      let order = mix(filled);
      if (filled.length > 2 && order.every((it, i) => it === filled[i])) order = mix(filled);   // not the same order as version A
      const items = order.map(it => {
        if (!c.opts || !Array.isArray(it.o) || it.o.length < 2 || it.o.some(o => NO_MIX.test(strip(o)))) return it;
        const ord = mix(it.o.map((_, k) => k));
        return Object.assign({}, it, { o: ord.map(k => it.o[k]), a: it.a != null && it.a >= 0 ? ord.indexOf(+it.a) : it.a, _src: it });
      });
      return Object.assign({}, s, { items: items.concat(s.items.filter(x => !x)) });
    });
  }
  let verLabel = '';
  function withVersion(v, c, fn) { const keep = S.sections; S.sections = versionSections(v, c); verLabel = verName(v); try { return fn(); } finally { S.sections = keep; verLabel = ''; } }
  const verBadge = () => `<div class="pp-ver" dir="ltr"><span>Paper version</span><b>${verLabel}</b></div>`;
  function versionHtml(v, c) { return withVersion(v, c, () => paperHtml().replace(/^(<div class="pp[^>]*>)/, '$1' + verBadge())); }
  // the MCQ answers of every version on one key (the other questions are the same in every version)
  function copiesKeyHtml(c) {
    let html = `<header class="pp-hd"><div class="pp-hd-t"><div class="pp-exam">ANSWER KEY · ${c.n} VERSIONS</div><div class="pp-school">${esc(strip(S.header.school) || strip(S.header.board) || '')}</div></div>
      <table class="pp-meta"><tr><td><b>Class:</b> ${esc(clsName(S.cls))}</td><td><b>Subject:</b> ${esc(S.sname)}</td><td><b>MCQs:</b> ${mcqList().length}</td></tr></table></header>`;
    for (let v = 0; v < c.n; v++) withVersion(v, c, () => {
      const cells = mcqList().map((it, q) => `<span><i>${q + 1}</i><b>${it.a != null && it.a >= 0 ? LETTERS[it.a] : '—'}</b></span>`);
      html += `<div class="pp-vkey"><h4>Version ${verLabel}</h4><div>${cells.join('')}</div></div>`;
    });
    html += '<p class="pp-ins">Only the MCQs change between versions. For the other questions use the normal answer key.</p>';
    return `<div class="pp" dir="ltr" style="${paperStyle(false)}">${html}</div>`;
  }
  function copiesPages(c, keys) {
    const st = setup(); let html = '', res = null;
    if (keys) { res = paginate(copiesKeyHtml(c), st); html = pagesHtml(res, 'print'); }
    else for (let v = 0; v < c.n; v++) { res = paginate(versionHtml(v, c), st); html += pagesHtml(res, 'print'); }
    return { html, res };
  }
  function copiesModal() {
    if (!UI.copies) return '';
    const c = copyCfg(), base = mcqList(), m = base.length, edited = S.doc && S.doc.edited;
    const rows = [];
    for (let v = 0; v < Math.min(c.n, 6); v++) withVersion(v, c, () => {
      const l = mcqList().map(it => base.indexOf(it._src || it) + 1);
      rows.push(`<div><b>${verLabel}</b><span>${l.slice(0, 12).map(n => 'Q' + n).join(', ')}${l.length > 12 ? ' …' : ''}</span></div>`);
    });
    return `<div class="sbpm-genmodal sbpm-copies" role="dialog" aria-label="Copies in different versions"><div class="sbpm-genbox">
      <header class="sbpm-gm-h"><span class="sbpm-gm-ic">📑</span><div><h3>Copies in different versions</h3>
        <p>Every version has the same questions with the MCQs in a different order, so students sitting together cannot copy answers.</p></div>
        <button type="button" class="sbpm-gm-x" data-act="cp-close" aria-label="Close">✕</button></header>
      <div class="sbpm-gm-b">
        ${m < 2 ? '<p class="sbpm-gm-warn">⚠ This paper has fewer than 2 MCQs, so every version would be the same.</p>' : ''}
        <section class="sbpm-gm-s"><h4><i>1</i> How many versions</h4>
          <div class="sbpm-cp-n"><button type="button" data-act="cp-n" data-v="-1" aria-label="Fewer">−</button><input type="number" min="2" max="${COPY_MAX}" data-cp="n" value="${c.n}"><button type="button" data-act="cp-n" data-v="1" aria-label="More">＋</button>
          <span>Version A to ${verName(c.n - 1)}. Up to ${COPY_MAX} versions.</span></div></section>
        <section class="sbpm-gm-s"><h4><i>2</i> What changes</h4>
          <label class="sbpm-cp-ck"><input type="checkbox" checked disabled> <span>The order of the MCQs (${m} MCQs)</span></label>
          <label class="sbpm-cp-ck"><input type="checkbox" data-cp="opts" ${c.opts ? 'checked' : ''}> <span>The order of the options (A) to (D) in each MCQ<small>Options like “All of the above” keep their place.</small></span></label></section>
        <section class="sbpm-gm-s"><h4><i>3</i> The versions <button type="button" class="sbpm-x" data-act="cp-mix">🔀 Mix again</button></h4>
          <div class="sbpm-cp-list">${rows.join('')}${c.n > 6 ? `<div><b>…</b><span>${c.n - 6} more</span></div>` : ''}</div>
          <p class="sbpm-cp-note">Version A is your paper as it is. Each version prints its letter at the top and on the bubble sheet. The answer key lists the MCQ answers of every version. Your mix is saved with the paper, so you can print the same versions and keys again later.</p>
          ${edited ? '<p class="sbpm-gm-warn">The versions are made from the chosen questions, so changes you typed in the editor are not in them.</p>' : ''}</section>
      </div>
      <footer class="sbpm-gm-f"><span>${c.n} versions · ${m} MCQs</span>
        <button type="button" class="sbpm-btn ghost" data-act="cp-keys">🔑 Answer keys</button>
        <button type="button" class="sbpm-btn ghost" data-act="cp-pdf">📄 PDF</button>
        <button type="button" class="sbpm-btn main" data-act="cp-print" ${m < 2 ? 'disabled' : ''}>⬇ Download all versions</button></footer>
    </div></div>`;
  }

  // ---------------- STEP 7: print, PDF, save
  function step7() {
    const v = validate(true);
    return card('', head(7, 'Print or Download PDF', 'The PDF has exactly the pages you see in the editor’s Pages view.') + valBox(v) +
      `<div class="sbpm-final">
        <button type="button" class="sbpm-big" data-act="print" ${v.err.length ? 'disabled' : ''}><span>⬇️</span><b>Download (private)</b><small>Saved inside SpaceBook</small></button>
        <button type="button" class="sbpm-big" data-act="pdf" ${v.err.length ? 'disabled' : ''}><span>📄</span><b>Download PDF</b><small>${inApp() ? 'Saved to Downloads' : 'Choose “Save as PDF” in the print window'}</small></button>
        <button type="button" class="sbpm-big" data-act="print-key" ${v.err.length ? 'disabled' : ''}><span>🔑</span><b>Paper with answers</b><small>The paper with the answers marked</small></button>
        <button type="button" class="sbpm-big" data-act="print-keyonly" ${v.err.length ? 'disabled' : ''}><span>🗝️</span><b>Answer key only</b><small>A short list of the answers</small></button>
        <button type="button" class="sbpm-big" data-act="cp-open" ${v.err.length ? 'disabled' : ''}><span>📑</span><b>Copies in versions</b><small>MCQs in a different order in every copy</small></button>
        <button type="button" class="sbpm-big" data-act="editor"><span>✍️</span><b>Edit again</b><small>Back to the editor</small></button>
        <button type="button" class="sbpm-big" data-act="save-draft"><span>💾</span><b>Save draft</b><small>Keep working later</small></button>
        <button type="button" class="sbpm-big" data-act="save-final" ${v.err.length ? 'disabled' : ''}><span>🏁</span><b>Save as final</b><small>Into Paper History</small></button>
      </div>` + setupCard(true) + `<p class="sbpm-dim">Answer key: “Paper with answers” prints the same paper with the right answers marked (MCQ options underlined, the bubble sheet filled, written answers under each question). “Answer key only” prints just the answers, numbered as on the paper.</p><div class="sbpm-pv final" id="sbpm-final-pv"></div>` + nav(false, '✓ Done'));
  }

  // ---------------- Paper History
  function historyView() {
    const H = UI.history;
    if (H === 'loading') return card('', '<div class="sbpm-load">Loading your papers…</div>');
    const server = (H && H.papers) || [], local = localList();
    const row = (p, where) => `<li class="sbpm-hrow"><span class="sbpm-hicon" aria-hidden="true">📄</span><div class="sbpm-hmain"><b>${esc(p.title || 'Untitled paper')}</b><small>${esc(p.subjectName || '')} · ${esc(clsName(p.cls))} · ${p.method === 'board' ? 'Board Design' : p.method === 'own' ? 'My Own Design' : 'Generated questions'} · ${p.totalMarks} marks · ${p.questions} questions</small>
        <small>${p.status === 'final' ? '<span class="sbpm-pill ok">Final</span>' : '<span class="sbpm-pill">Draft</span>'} ${where === 'local' ? '<span class="sbpm-pill ok">✓ On this device</span>' : ''} <span class="sbpm-upd">🕒 Updated ${esc(String(p.updatedAt || '').replace('T', ' ').slice(0, 16))}</span></small></div>
      <div class="sbpm-hacts"><button type="button" class="sbpm-nb g" data-hopen="${where}:${where === 'local' ? p.localId : p.id}">✏️ Open / Edit</button><button type="button" class="sbpm-nb p" data-hprint="${where}:${where === 'local' ? p.localId : p.id}">📄 PDF</button>
        <button type="button" class="sbpm-nb b" data-hdup="${where}:${where === 'local' ? p.localId : p.id}">⧉ Duplicate</button><button type="button" class="sbpm-nb o" data-hfrom="${where}:${where === 'local' ? p.localId : p.id}">＋ New from this</button>
        <button type="button" class="sbpm-nb r" data-hdel="${where}:${where === 'local' ? p.localId : p.id}">🗑 Delete</button></div></li>`;
    return card('', `<header class="sbpm-head"><span class="sbpm-stepno">📁</span><div><small>PAPER HISTORY</small><h2>Your saved papers</h2><p>Open a paper to edit it, print it again, or start a new paper from it.</p></div></header>
      ${H && H.signIn ? '<p class="sbpm-warnbox">Sign in to keep your papers in your account and open them on any device. <button type="button" class="sbpm-btn sm" data-act="signin">Sign in</button></p>' : ''}
      ${server.length ? `<h3 class="sbpm-h3">In your account (${server.length})</h3><ul class="sbpm-hlist">${server.map(p => row(p, 'srv')).join('')}</ul>` : ''}
      ${local.length ? `<h3 class="sbpm-h3">On this device (${local.length})</h3><ul class="sbpm-hlist">${local.map(p => row(p, 'local')).join('')}</ul>` : ''}
      ${!server.length && !local.length ? '<p class="sbpm-dim">No saved papers yet. Make a paper and press “Save draft”.</p>' : ''}
      <div class="sbpm-nav"><button type="button" class="sbpm-btn ghost" data-act="history-close">← Back to the paper</button><button type="button" class="sbpm-btn main" data-act="new">＋ New paper</button></div>`);
  }
  async function openHistory() {
    UI.history = 'loading'; paint();
    const j = await api('list');
    UI.history = j && j.ok ? { papers: j.papers || [] } : { papers: [], signIn: !!(j && j.signIn) || j.offline };
    paint();
  }
  async function loadPaper(spec) {
    const [where, id] = spec.split(':');
    if (where === 'local') { const p = localList().find(x => x.localId === id); return p ? { state: p.state, doc: p.state.doc } : null; }
    const j = await api('get', undefined, '&id=' + encodeURIComponent(id));
    if (!j || !j.ok) { toast((j && j.error) || 'This paper could not be opened.', 'warn'); return null; }
    const st = j.paper.state || {}; st.id = j.paper.id; st.doc = j.paper.doc || null;
    return { state: st };
  }
  async function useState(st, step) {
    S = Object.assign(fresh(), st || {});
    if (S.cls) await loadShard(S.cls);
    UI.history = null; UI.sec = 0; UI.picked = {}; UI.replace = null;
    S.step = clamp(step || S.step || 1, 1, 7); S.maxStep = Math.max(S.maxStep || 1, S.step);
    paint();
  }

  // ================================================================== actions
  const curSec = () => S.sections[UI.sec];
  function changed() { S.docStale = true; }
  function addToSec(s, rec, at) {
    if (s.items.some(x => x && x.type === rec.type && x.ref === rec.ref)) return 'in';
    const k = norm(rec.q);                                       // the same question in another section (e.g. a word under Meanings and Translation)
    if (S.sections.some(x => x.items.some((y, i) => y && norm(y.q) === k && !(x === s && i === at)))) return 'in';
    let idx = at != null ? at : s.items.indexOf(null);
    if (idx < 0) {
      if (S.method === 'board') return 'full';
      s.items.push(null); s.total = s.items.length; idx = s.items.length - 1;
    }
    const copy = { type: rec.type, ref: rec.ref, q: rec.q, q2: rec.q2 || '', o: rec.o ? rec.o.slice() : null, a: rec.a, ans: rec.ans, ch: rec.ch, chName: rec.chName, src: rec.src, topic: rec.topic };
    if (Array.isArray(rec.imgs) && rec.imgs.length) copy.imgs = JSON.parse(JSON.stringify(rec.imgs));
    if (Array.isArray(rec.tables) && rec.tables.length) copy.tables = JSON.parse(JSON.stringify(rec.tables));
    if (rec.space && rec.space.kind) copy.space = Object.assign({}, rec.space);
    s.items[idx] = copy; changed();
    UI.lastAdded = copy.type + '|' + copy.ref;
    return 'ok';
  }
  function bankAdd(ref) {
    const s = curSec(), rec = recByRef(s.type, ref); if (!rec) return;
    let r;
    if (UI.replace) { r = addToSec(s, rec, UI.replace.idx); UI.replace = null; }
    else r = addToSec(s, rec);
    if (r === 'full') toast(`All ${s.total} slots of “${strip(s.title)}” are filled. The board template allows no more: replace or remove one first.`, 'warn');
    if (r === 'in') toast('That question is already in the paper.', 'warn');
  }
  function randomFill() {
    const s = curSec(), r = rnd(Date.now() & 0xffffffff);
    const inPaper = new Set(S.sections.flatMap(x => x.items.filter(Boolean).map(y => norm(y.q))));
    const free = bankList(s).filter(x => !x.used && !inPaper.has(norm(x.q)));
    if (!free.length) { toast('No more questions in the bank for this section (with these filters).', 'warn'); return; }
    // spread over the chapters: one from each chapter in turn
    const byCh = {}; free.forEach(x => (byCh[x.ch] = byCh[x.ch] || []).push(x));
    const groups = Object.values(byCh).map(g => g.sort(() => r() - .5)).sort(() => r() - .5);
    let n = s.items.filter(x => !x).length; if (!n && S.method !== 'board') n = 0;
    if (!n) { toast('Every slot is filled. Clear the section or remove a question first.', 'warn'); return; }
    let i = 0, added = 0;
    while (added < n && groups.some(g => g.length)) { const g = groups[i++ % groups.length]; if (g.length && addToSec(s, g.shift()) === 'ok') added++; }
    toast(added + ' question' + (added > 1 ? 's' : '') + ' added at random' + (added < n ? ' (the bank had no more)' : '') + '.', added < n ? 'warn' : 'ok');
  }
  // ------------------------------------------------------------------ random paper + 10 shuffles (the owner, 2026-11-27)
  // "Generate random paper" fills every slot of the paper from the chapters the teacher chooses (the board template's slots, or the sections of his own
  // design). "Shuffle all questions" then replaces EVERY question with other ones, up to 10 times per generated paper; a question that was already used in an
  // earlier round is not used again while the bank still has others (it comes back only when the bank is too small, and the teacher is told).
  const GEN_ROUNDS = 10;
  const shuf = (a, r) => { const x = a.slice(); for (let i = x.length - 1; i > 0; i--) { const j = Math.floor(r() * (i + 1)); const t = x[i]; x[i] = x[j]; x[j] = t; } return x; };
  function genChapters() {                                     // every chapter / unit the bank has for the question types of this paper, with the number of questions
    const n = {};
    S.sections.forEach(s => poolOf(s.type).forEach(r => { n[r.ch] = (n[r.ch] || 0) + 1; }));
    return Object.keys(n).map(Number).sort((a, b) => (a < 0 ? 1e6 : a) - (b < 0 ? 1e6 : b)).map(c => ({ ch: c, name: (nm => /^\d+$/.test(nm) ? 'Chapter ' + nm : nm.replace(/\s+Pages?\s.*$/i, ''))(bank().chName(c)), n: n[c] }));
  }
  const paperKeys = () => S.sections.flatMap(x => x.items.filter(Boolean).map(y => y.type + '|' + y.ref));
  const genSlots = () => S.sections.reduce((t, s) => t + s.items.length, 0);
  function randomPaper(o) {
    const r = rnd((Date.now() ^ (((S.gen && S.gen.round) || 0) + 1) * 2654435761) >>> 0);
    const chosen = o.ch && o.ch.length ? new Set(o.ch.map(String)) : null, avoid = o.avoid || new Set();
    S.doc = null;                                                // a new set of questions: an edited copy of the old paper is dropped
    S.sections.forEach(s => { s.items = s.items.map(() => null); });
    let filledN = 0, repeats = 0;
    const short = [];
    const spread = list => {                                    // one from each chapter in turn, so the paper covers the chosen chapters
      const byCh = {}; list.forEach(x => (byCh[x.ch] = byCh[x.ch] || []).push(x));
      const groups = shuf(Object.values(byCh).map(g => shuf(g, r)), r), out = []; let i = 0;
      while (groups.some(g => g.length)) { const g = groups[i++ % groups.length]; if (g.length) out.push(g.shift()); }
      return out;
    };
    S.sections.forEach(s => {
      const pool = poolOf(s.type).filter(x => (!chosen || chosen.has(String(x.ch))) && (o.src === 'all' || x.src === o.src));
      for (const x of spread(pool.filter(y => !avoid.has(y.type + '|' + y.ref)))) { if (!s.items.includes(null)) break; if (addToSec(s, x) === 'ok') filledN++; }
      if (s.items.includes(null)) for (const x of spread(pool.filter(y => avoid.has(y.type + '|' + y.ref)))) { if (!s.items.includes(null)) break; if (addToSec(s, x) === 'ok') { filledN++; repeats++; } }
      const miss = s.items.filter(x => !x).length; if (miss) short.push(strip(s.title) + ' (' + miss + ' missing)');
    });
    changed(); S.docStale = true;
    return { slots: genSlots(), filled: filledN, repeats, short };
  }
  function genDone(res, what) {
    const msg = what + ': ' + res.filled + ' of ' + res.slots + ' questions placed' + (res.repeats ? ' · ' + res.repeats + ' came back from an earlier round (the bank for these chapters is small)' : '')
      + (res.short.length ? ' · the bank is too small for: ' + res.short.join(', ') + '. Choose more chapters, or add your own questions.' : '') + '.';
    toast(msg, res.short.length || res.repeats ? 'warn' : 'ok');
  }
  function genGo() {
    const g = UI.gen || { ch: {}, src: 'all' }, list = genChapters().filter(c => g.ch[c.ch]).map(c => c.ch);
    if (!list.length) { toast('Tick at least one chapter first.', 'warn'); return; }
    S.gen = { ch: list, src: g.src || 'all', left: GEN_ROUNDS, round: 0, seen: [] };
    const res = randomPaper({ ch: list, src: S.gen.src, avoid: new Set() });
    S.gen.seen = paperKeys();
    UI.genOpen = false; UI.sec = 0; UI.genPaper = true; UI.gzoomSet = false; UI.gpScroll = 0; UI.gpFont = false;
    genDone(res, 'Random paper ready');
  }
  function genShuffle() {
    if (S.gen && S.gen.left > 0 && S.doc && S.doc.edited && !confirm('You edited the paper. A shuffle replaces all questions, so your edits are lost. Shuffle anyway?')) return;
    if (!S.gen || S.gen.left <= 0) { toast('The 10 shuffles of this paper are used. Press “Generate random paper” for a new set of 10.', 'warn'); return; }
    const avoid = new Set((S.gen.seen || []).concat(paperKeys()));
    const res = randomPaper({ ch: S.gen.ch, src: S.gen.src, avoid });
    S.gen.left--; S.gen.round++;
    S.gen.seen = Array.from(new Set((S.gen.seen || []).concat(paperKeys()))).slice(-1500);
    genDone(res, 'Shuffled (' + S.gen.left + ' of ' + GEN_ROUNDS + ' left)');
  }
  function genOpenDlg() {
    const all = genChapters();
    UI.gen = { ch: {}, src: (S.gen && S.gen.src) || 'all' };
    all.forEach(c => { UI.gen.ch[c.ch] = !S.gen || S.gen.ch.indexOf(c.ch) >= 0; });
    UI.genOpen = true;
  }
  function genBar() {
    const g = S.gen, board = S.method === 'board', slots = genSlots();
    return `<div class="sbpm-genbar"><div class="sbpm-genq"><b>How do you want to fill the paper?</b><small>${board ? 'Board design: ' + slots + ' question slots' : 'Your own design: ' + slots + ' question slots'}</small></div>
      <div class="sbpm-genopts"><button type="button" class="sbpm-gopt" data-act="gen-manual"><span>✋</span><b>Choose questions myself</b><small>Pick from the bank, section by section</small></button>
        <button type="button" class="sbpm-gopt on" data-act="gen-open"><span>🎲</span><b>Generate random paper</b><small>Fills every slot from the chapters you choose</small></button></div>
      ${g ? `<div class="sbpm-genshuf"><button type="button" class="sbpm-btn main" data-act="gen-shuffle" ${g.left > 0 ? '' : 'disabled'}>🔀 Shuffle all questions</button>
        <span class="sbpm-gcount">${g.left > 0 ? `<b>${g.left}</b> of ${GEN_ROUNDS} shuffles left` : 'All ' + GEN_ROUNDS + ' shuffles used'}</span>
        <small>Every press replaces ALL questions with other ones from ${g.ch.length === genChapters().length ? 'all chapters' : g.ch.length + ' chosen chapter' + (g.ch.length > 1 ? 's' : '')}${g.src === 'all' ? '' : ' · ' + (g.src === 'exercise' ? 'textbook exercises only' : 'Board SLO-based only')}.</small></div>` : ''}</div>`;
  }
  // what the ticked chapters can give this paper: for every section, the slots it needs and the questions available
  function genNeeds(g) {
    const chosen = new Set(genChapters().filter(c => g.ch[c.ch]).map(c => String(c.ch)));
    return S.sections.map(s => {
      const avail = poolOf(s.type).filter(x => chosen.has(String(x.ch)) && (g.src === 'all' || x.src === g.src)).length;
      return { title: strip(s.title), icon: tIcon(s.type), need: s.items.length, avail };
    });
  }
  function genModal() {
    if (!UI.genOpen) return '';
    const g = UI.gen || { ch: {}, src: 'all' }, all = genChapters(), nOn = all.filter(c => g.ch[c.ch]).length, has = paperKeys().length, needs = genNeeds(g);
    const short = needs.filter(x => x.avail < x.need).length;
    return `<div class="sbpm-genmodal" role="dialog" aria-label="Generate random paper"><div class="sbpm-genbox">
      <header class="sbpm-gm-h"><span class="sbpm-gm-ic">🎲</span><div><h3>Generate random paper</h3>
        <p>${S.method === 'board' ? 'Board design: every slot of the template is filled, section by section.' : 'Your own design: every section you made is filled with the number of questions you set.'}</p></div>
        <button type="button" class="sbpm-gm-x" data-act="gen-cancel" aria-label="Close">✕</button></header>
      <div class="sbpm-gm-b">
        <section class="sbpm-gm-s"><h4><i>1</i> Question Types</h4>
          <div class="sbpm-gm-seg">${[['all', '📚 Everything'], ['exercise', '📗 Textbook exercises'], ['slo', '🎯 Board SLO-based']].map(x => `<button type="button" class="${g.src === x[0] ? 'on' : ''}" data-act="gen-src" data-v="${x[0]}">${x[1]}</button>`).join('')}</div></section>
        <section class="sbpm-gm-s"><h4><i>2</i> Select Chapters <span>${nOn} of ${all.length} ticked</span><button type="button" class="sbpm-x" data-act="gen-all">Tick all</button><button type="button" class="sbpm-x" data-act="gen-none">Clear</button></h4>
          <div class="sbpm-genchs">${all.map(c => `<button type="button" class="sbpm-gch ${g.ch[c.ch] ? 'on' : ''}" data-act="gen-ch" data-c="${c.ch}"><b>${g.ch[c.ch] ? '☑' : '☐'}</b><span>${esc(c.name.slice(0, 60))}</span><i>${c.n}</i></button>`).join('')}</div></section>
        <section class="sbpm-gm-s"><h4><i>3</i> Your paper needs</h4>
          <div class="sbpm-gm-need">${needs.map(x => `<div class="${x.avail < x.need ? 'bad' : ''}"><span>${x.icon} ${esc(x.title.slice(0, 40))}</span><b>${x.need} needed</b><em>${x.avail} available</em></div>`).join('')}</div>
          ${short ? '<p class="sbpm-gm-warn">⚠ Some sections have fewer questions than slots in the ticked chapters. Tick more chapters, or the empty slots stay for your own questions.</p>' : ''}</section>
        ${has ? '<p class="sbpm-gm-warn">The questions now in the paper will be replaced.</p>' : ''}
      </div>
      <footer class="sbpm-gm-f"><span>ℹ️ ${nOn} chapter${nOn === 1 ? '' : 's'} · ${S.sections.reduce((t, s) => t + s.items.length, 0)} questions to place</span>
        <button type="button" class="sbpm-btn ghost" data-act="gen-cancel">✕ Cancel</button><button type="button" class="sbpm-btn main" data-act="gen-go" ${nOn ? '' : 'disabled'}>🎲 Generate Paper →</button></footer>
    </div></div>`;
  }
  const URDU_FONTS = ['Jameel Noori Nastaleeq', 'Noto Nastaliq Urdu', 'Gulzar', 'Noto Naskh Arabic', 'Amiri', 'Lateef', 'Scheherazade New'];
  const EN_FONTS = ['Times New Roman', 'Arial', 'Calibri', 'Cambria', 'Georgia', 'Verdana', 'Courier New'];
  // free look-alikes with the same letter shapes and widths, so a font that is not installed on the device still looks right (Tinos = Times New Roman, ...)
  const FONT_ALIAS = { 'Times New Roman': 'Tinos', 'Arial': 'Arimo', 'Calibri': 'Carlito', 'Cambria': 'Caladea', 'Georgia': 'Gelasio', 'Courier New': 'Cousine' };
  let fontsLinked = false;
  function ensureFonts() {                                       // web copies of the fonts, loaded once (the page keeps its own look if the device is offline)
    if (fontsLinked) return; fontsLinked = true;
    const l = document.createElement('link'); l.rel = 'stylesheet';
    l.href = 'https://fonts.googleapis.com/css2?family=Tinos:ital,wght@0,400;0,700;1,400;1,700&family=Arimo:ital,wght@0,400;0,700;1,400&family=Carlito:ital,wght@0,400;0,700;1,400&family=Caladea:ital,wght@0,400;0,700;1,400&family=Gelasio:ital,wght@0,400;0,700;1,400&family=Cousine:ital,wght@0,400;0,700&family=Noto+Nastaliq+Urdu:wght@400;700&family=Gulzar&family=Noto+Naskh+Arabic:wght@400;700&family=Amiri:ital,wght@0,400;0,700;1,400&family=Lateef:wght@400;700&family=Scheherazade+New:wght@400;700&display=swap';
    document.head.appendChild(l);
  }
  // the generated paper in its own full-screen window: one line of icon buttons on top, the paper below
  function genPaperModal() {
    if (!UI.genPaper || !S.gen) return '';
    ensureFonts();
    const g = S.gen, st = setup(), n = allQuestions(), slots = genSlots(), uf = st.urduFont || URDU_FONTS[0];
    const fontList = (arr, key, cur, sample) => arr.map(f => `<button type="button" class="${f === cur ? 'on' : ''}" data-act="gp-font" data-k="${key}" data-v="${esc(f)}" style="font-family:'${f}'"><i>${f === cur ? '✓' : ''}</i><span>${esc(f)}</span><em>${sample}</em></button>`).join('');
    const curMed = (S.setup && S.setup.medium) || (S.doc && S.doc.setup && S.doc.setup.medium) || 'auto';
    const medPop = UI.gpMed ? `<div class="sbpm-fpop sbpm-mpop" role="listbox"><small>Paper medium (headings, instructions, labels)</small>${MEDIA.map(x => `<button type="button" class="${x[0] === curMed ? 'on' : ''}" data-act="gp-med" data-v="${x[0]}"><i>${x[0] === curMed ? '✓' : ''}</i><span>${x[1]}${x[0] === 'auto' ? ' · ' + ({ en: 'English', ur: 'اردو', ps: 'پښتو', ar: 'العربية' })[paperMedium()] : ''}</span></button>`).join('')}</div>` : '';
    const lh = +st.lineHeight || 1.35, ulh = +st.urduLine || 1.9;
    const lineList = (arr, key, cur) => arr.map(v => `<button type="button" class="${Math.abs(v - cur) < .001 ? 'on' : ''}" data-act="gp-line" data-k="${key}" data-v="${v}"><i>${Math.abs(v - cur) < .001 ? '✓' : ''}</i><span>${v}</span></button>`).join('');
    const linePop = UI.gpLine ? `<div class="sbpm-fpop sbpm-lpop" role="listbox"><div><small>English line spacing</small>${lineList([1, 1.15, 1.35, 1.5, 2, 2.5], 'lineHeight', lh)}</div><div><small>Urdu line spacing · اردو</small>${lineList([1.5, 1.9, 2.2, 2.6, 3], 'urduLine', ulh)}</div></div>` : '';
    const designPop = UI.gpDesign ? `<div class="sbpm-fpop sbpm-dpop" role="listbox"><small>Paper design · template</small><div class="sbpm-tplpick"><button type="button" class="sbpm-style ${curStyle() ? '' : 'on'}" data-style="board"><span class="sbpm-style-mock sec-line fr-single" style="--a:#111827;--b:#9ca3af"><i></i><i></i><i></i></span><small>Board Design</small></button>${styleGallery().replace('<div class="sbpm-styles">', '').replace(/<\/div>$/, '')}</div></div>` : '';
    const pop = UI.gpFont ? `<div class="sbpm-fpop" role="listbox"><div><small>Urdu · اردو</small>${fontList(URDU_FONTS, 'urduFont', uf, 'اردو نمونہ')}</div><div><small>English</small>${fontList(EN_FONTS, 'font', st.font, 'Aa Bb 123')}</div></div>` : '';
    const sb = (act, ico, label, extra, cls) => `<button type="button" class="sbpm-ib sbpm-sb ${cls || ''}" data-act="${act}" ${extra || ''}><i aria-hidden="true">${ico}</i><span>${label}</span></button>`;
    const zoomPct = Math.round((UI.gzoom || 0.8) * 100);
    return `<div class="sbpm-gpmodal" role="dialog" aria-label="Random paper"><div class="sbpm-gpwin">
      <div class="sbpm-gp-head"><span class="sbpm-gp-hic" aria-hidden="true">🎲</span><b>Generate Paper</b><span class="sbpm-gp-sp"></span>
        <span class="sbpm-gp-hz"><button type="button" class="sbpm-hz" data-act="gp-zoom-out" title="Zoom out" aria-label="Zoom out">−</button><span class="sbpm-gp-val">${zoomPct}%</span><button type="button" class="sbpm-hz" data-act="gp-zoom-in" title="Zoom in" aria-label="Zoom in">+</button></span>
        <span class="sbpm-gp-vl"></span>
        <button type="button" class="sbpm-hb" data-act="print" title="Save this paper as a PDF inside SpaceBook">⬇️ Download PDF</button>
        <button type="button" class="sbpm-hx" data-act="gen-done" title="Close" aria-label="Close">✕</button></div>
      <div class="sbpm-gp-top sbpm-gp-side">
      <div class="sbpm-gp-t"><span class="sbpm-gp-ic">🎲</span><div><b>${esc(S.sname)}</b><small>${esc(clsName(S.cls))} · ${paperTotal()} marks · ${n}/${slots} questions</small></div></div>
      <div class="sbpm-sb-g"><small>Paper</small>
        ${sb('gen-manual2', '✋', 'Choose myself', 'title="Choose questions myself"')}
        ${sb('gen-shuffle', '🔀', `Shuffle <b>${g.left}/${GEN_ROUNDS}</b>`, `${g.left > 0 ? '' : 'disabled'} title="Shuffle all questions (${g.left} of ${GEN_ROUNDS} shuffles left)"`, 'main')}
        ${sb('gen-open2', '⚙', 'Chapters', 'title="Change the chapters"')}
        ${sb('gp-edit', '✏️', 'Edit paper', 'title="Edit the whole paper like in Word"')}
        ${sb('gp-head-open', '🏫', 'School header', 'title="School name, logo and paper header"', UI.gpHead ? 'on' : '')}</div>
      <div class="sbpm-sb-g"><small>Look</small>
        <span class="sbpm-fwrap">${sb('gp-med-open', '🌐', 'Language ▾', 'title="Paper medium: the language of headings and instructions"', UI.gpMed ? 'on' : '')}${medPop}</span>
        <span class="sbpm-fwrap">${sb('gp-design-open', '🎨', 'Design ▾', 'title="Change the design of the paper (Board design or any template)"', UI.gpDesign ? 'on' : '')}${designPop}</span>
        <span class="sbpm-fwrap">${sb('gp-font-open', 'Aa', 'Fonts ▾', 'title="Fonts"', UI.gpFont ? 'on' : '')}${pop}</span>
        <span class="sbpm-fwrap">${sb('gp-line-open', '↕', 'Line spacing ▾', 'title="Line spacing"', UI.gpLine ? 'on' : '')}${linePop}</span>
        <div class="sbpm-sb-row"><small>Text</small><button type="button" class="sbpm-ib" data-act="gp-size-down" title="Smaller text">A−</button><span class="sbpm-gp-val" title="Font size">${st.fontSize}pt</span><button type="button" class="sbpm-ib" data-act="gp-size-up" title="Bigger text">A+</button></div>
</div>
      <div class="sbpm-sb-g fin"><small>Finish</small>
        ${sb('cp-open', '📑', 'Print versions', 'title="Print different versions of the paper (questions in another order in each copy)"', 'act')}
        ${sb('save-draft', '💾', 'Save', 'title="Save this paper"', 'act')}
        ${sb('gp-discard', '🗑️', 'Discard', 'title="Throw this paper away and start a new one"', 'discard')}
</div>
    </div>${headDrawer()}<div class="sbpm-gpv" id="sbpm-gp"></div></div></div>`;
  }
  function rememberSchool() { try { const h = S.header; localStorage.setItem('sbPaper:school', JSON.stringify({ school: h.school || '', board: h.board || '', address: h.address || '', logo: h.logo || '', hmode: savedSchool().hmode || 'own' })); } catch (e) { /* the logo is too big for this device's storage: it is kept for this paper only */ } }
  // the school name, logo and paper header, beside the paper: the paper changes while you type
  function headDrawer() {
    if (!UI.gpHead) return '';
    const h = S.header, f = (k, label, ph, type) => `<label>${label}<input class="sbpm-in" ${type ? 'type="' + type + '"' : ''} data-gh="${k}" value="${esc(h[k] || '')}" placeholder="${esc(ph || '')}"></label>`;
    return `<aside class="sbpm-ghd" aria-label="School and paper header"><header><b>🏫 School and paper header</b><button type="button" class="sbpm-gm-x" data-act="gp-head-open" aria-label="Close">✕</button></header>
      <div class="sbpm-ghd-b">${f('school', 'School / College name', 'e.g. Government High School Mingora')}${f('board', 'Board / institution line', 'Board of Intermediate & Secondary Education')}${f('address', 'Address / campus', '')}
        ${f('exam', 'Examination name', 'Annual Examination')}${f('session', 'Academic session', '2026-27')}${f('time', 'Time allowed', '3 hours')}${f('date', 'Date', '', 'date')}
        <label>School logo<span class="sbpm-logo-in">${h.logo ? `<img src="${esc(h.logo)}" alt="">` : ''}<input type="file" accept="image/*" data-glogo="1">${h.logo ? '<button type="button" class="sbpm-x" data-act="gh-logo-remove">Remove</button>' : ''}</span></label>
        <label class="sbpm-check"><input type="checkbox" data-gh="showStudent" ${h.showStudent !== false ? 'checked' : ''}> Student name, roll number and section boxes</label>
        <p class="sbpm-dim">Changes show in the paper at once. A logo and name stay for the next papers on this device.</p></div></aside>`;
  }
  function genPaperRender() {
    const pv = document.getElementById('sbpm-gp'); if (!pv) return;
    if (!UI.gzoomSet) UI.gzoom = fitZoom(pv, pageMm(setup())[0], 1.1);
    const flow = S.doc && S.doc.edited && S.doc.html ? S.doc.html : paperHtml({ slots: false }), res = paginate(flow), keepTop = pv.scrollTop;
    pv.innerHTML = `<div class="sbpm-pages" style="zoom:${UI.gzoom};width:${res.wmm}mm">${pagesHtml(res)}</div>`;
    pv.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
    pv.scrollTop = UI.gpScroll || keepTop || 0;
  }
  function ownAdd() {
    const s = curSec(); const qEl = document.getElementById('sbpm-own-q'), aEl = document.getElementById('sbpm-own-a');
    const raw = (qEl && qEl.value || '').trim(); if (!raw) { toast('Type the question first.', 'warn'); return; }
    let q = raw, o = null, a = null, ans = (aEl && aEl.value || '').trim();
    if (tKind(s.type) === 'mcq') {
      const lines = raw.split(/\n+/).map(x => x.trim()).filter(Boolean);
      if (lines.length < 3) { toast('An MCQ needs the question and at least two options, each on its own line.', 'warn'); return; }
      q = lines[0]; o = lines.slice(1).map(x => x.replace(/^\*\s*/, '').replace(/^\(?[A-Da-d][).]\s*/, ''));
      a = Math.max(0, lines.slice(1).findIndex(x => x.startsWith('*'))); ans = o[a];
    }
    const rec = { type: s.type, ref: 'own:' + uid(), q, o, a, ans, ch: -1, chName: 'Your own', src: 'own', topic: '', imgs: UI.ownImgs || [], tables: UI.ownTables || [], space: UI.ownSpace || null };
    const r = addToSec(s, rec);
    if (r === 'full') { toast('All slots are filled. Remove one first.', 'warn'); return; }
    UI.ownOpen = false; UI.ownImgs = []; UI.ownTables = []; UI.ownQ = ''; UI.ownA = ''; UI.ownSpace = undefined; toast('Your question was added' + (rec.imgs.length ? ' with its picture' + (rec.imgs.length > 1 ? 's' : '') : '') + '.', 'ok');
  }
  function goStep(n) {
    n = clamp(n, 1, 7);
    if (n !== 5 && UI.fs) { UI.fs = false; document.documentElement.classList.remove('sbpm-fs-on'); }
    if (n > S.maxStep) return;
    S.step = n; window.scrollTo && window.scrollTo(0, 0);
    if (n === 5 || n === 3 || n === 4) return ensureBank().then(paint);
    paint();
    if (n === 7) finalPreview();
  }
  function ensureBank() { return S.cls ? Promise.all([loadShard(S.cls), loadSloFile(S.cls, S.sid)]).then(() => { delete BANK[S.cls + '|' + S.sid]; buildBank(S.cls, S.sid); }) : Promise.resolve(); }
  async function next() {
    const n = S.step;
    if (n === 1 && !(S.cls && S.sid)) return;
    if (n === 1) { UI.busy = 'bank'; await ensureBank(); UI.busy = ''; }
    if (n === 2 && !S.method) return;
    if (n === 3) {
      if (S.method === 'board') { const t = curTpl(); if (!t) return; if (!S.sections.length || S.sections.length !== t.parts.length || !S.sections.every(s => s.locked)) sectionsFromTemplate(t); }
      else { if (!S.types.length) return; if (S.method === 'print' || !S.sections.length) sectionsFromTypes(); else { S.types.forEach(t => { if (!S.sections.some(s => s.type === t)) S.sections.push(newSection(t)); }); } }
    }
    if (n === 4 && !S.sections.every(s => +s.attempt >= 1 && +s.attempt <= s.total && +s.marks > 0)) return;
    if (n === 6) { const v = validate(true); if (v.err.length) { toast('Fix the points in red first.', 'warn'); return; } }
    if (n === 7) { toast('Your paper is ready. Save it to keep it in Paper History.', 'ok'); return; }
    S.step = n + 1; S.maxStep = Math.max(S.maxStep, S.step);
    if (S.step === 6 && !S.header.headerId && !S.header.exam) applyDefaultHeader();
    goStep(S.step);
  }
  function applyDefaultHeader() {
    const school = S.method !== 'board' && (clsNum(S.cls) < 9 || S.course === 'private');   // a school test: no board line
    const d = CFG.headers.find(h => h.mine && h.isDefault) || (school && CFG.headers.find(h => !h.mine && !(h.data || {}).board)) || CFG.headers.find(h => h.isDefault) || CFG.headers[0];
    if (!d) return;
    useHeader(d, true);
  }
  function useHeader(h, keepFilled) {
    const D = h.data || {};
    ['board', 'school', 'exam', 'session', 'instructions', 'address', 'logo'].forEach(k => { if (D[k] != null && (!keepFilled || !S.header[k])) S.header[k] = D[k]; });
    if (D.time && !S.header.time) S.header.time = D.time;
    const t = curTpl(); if (S.method === 'board' && t) { S.header.board = S.header.board || t.board; S.header.time = S.header.time || t.time; }
    S.header.headerId = h.id; changed();
  }
  function reset(keepSubject) {
    const keep = keepSubject ? { cls: S.cls, course: S.course, series: S.series, sid: S.sid, sname: S.sname } : {};
    S = Object.assign(fresh(), keep); UI.sec = 0; UI.picked = {}; UI.replace = null; UI.history = null;
    if (keepSubject) { S.step = 2; S.maxStep = 2; }
    paint();
  }

  function onClick(e) {
    if ((UI.gpFont || UI.gpLine || UI.gpDesign || UI.gpMed) && !e.target.closest('.sbpm-fwrap')) { UI.gpFont = false; UI.gpLine = false; UI.gpDesign = false; UI.gpMed = false; paint(); }
    const b = e.target.closest('button,[data-hopen],.sbpm-modal'); if (!b || b.disabled) return;
    const d = b.dataset, s = curSec();
    if (d.libtab) { UI.libTab = UI.libTab === d.libtab ? '' : d.libtab; return paint(); }
    if (d.go) return goStep(+d.go);
    if (d.chg1) { UI.exp1 = d.chg1; if (S.step !== 1) return goStep(1); return paint(); }
    if (d.cls) {
      UI.exp1 = null;
      if (S.cls !== d.cls) { UI.cDone = false; if (S.sections.some(x => filled(x)) && !confirm('Change the class? The questions you selected will be cleared.')) return; S.cls = d.cls; S.sid = ''; S.sname = ''; S.series = ''; S.course = 'government'; S.sections = []; S.types = []; S.tplId = 0; S.maxStep = 1; S.doc = null; }
      loadShard(S.cls); return paint();
    }
    if (d.course) { UI.exp1 = null; UI.cDone = true; if (S.course !== d.course) { S.course = d.course; S.series = ''; S.sid = ''; S.sname = ''; S.sections = []; S.maxStep = 1; } return paint(); }
    if (d.series) { UI.exp1 = null; if (S.series !== d.series) { S.series = d.series; S.sid = ''; S.sname = ''; S.sections = []; S.maxStep = 1; } return paint(); }
    if (d.sid) {
      UI.exp1 = null;
      if (S.sid !== d.sid) {
        if (S.sections.some(x => filled(x)) && !confirm('Change the subject? The questions you selected will be cleared.')) return;
        const sub = subjectList().find(x => x.id === d.sid); S.sid = d.sid; S.sname = sub ? sub.name : d.sid; S.sections = []; S.types = []; S.tplId = 0; S.maxStep = 1; S.doc = null;
      }
      return paint();
    }
    if (d.method) { if (S.method !== d.method) { if (S.sections.some(x => filled(x)) && !confirm('Change the designing method? The sections and questions of this paper will be cleared.')) return; S.method = d.method; S.sections = []; S.types = []; S.tplId = 0; S.maxStep = 2; S.doc = null; } return next(); }   // choosing a design goes straight to the next step
    if (d.tpl) { if (S.tplId !== +d.tpl) { S.tplId = +d.tpl; S.sections = []; S.maxStep = 3; S.doc = null; } return next(); }   // choosing a template goes straight to the next step
    if (d.tall) { const list = d.tall.split(',').filter(Boolean), all = list.every(id => S.types.includes(id)); S.types = all ? S.types.filter(id => !list.includes(id)) : S.types.concat(list.filter(id => !S.types.includes(id))); S.maxStep = 3; return paint(); }
    if (d.type) { const i = S.types.indexOf(d.type); if (i >= 0) S.types.splice(i, 1); else S.types.push(d.type); S.maxStep = 3; return paint(); }
    if (d.addsec) { S.sections.push(newSection(d.addsec)); changed(); return paint(); }
    if (d.sec != null && b.classList.contains('sbpm-stab')) { UI.sec = +d.sec; UI.ch = 'all'; UI.topic = 'all'; UI.picked = {}; UI.replace = null; UI.ownOpen = false; return paint(); }
    if (d.view) { UI.view = d.view; return paint(); }
    if (d.gosec != null) { UI.sec = +d.gosec; return goStep(5); }
    if (d.chg != null && b.closest('.sbpm-chg')) { UI.chOpen = UI.chOpen || {}; UI.chOpen[S.cls + S.sid + (curSec() || {}).type + '|' + d.chg] = d.open !== '1'; return paint(); }
    if (d.style) {
      if (S.doc && S.doc.edited && S.style !== d.style && !confirm('A new design rebuilds the paper from its questions, so the edits you typed are lost. Change the design anyway?')) return;
      if (S.doc && S.doc.edited) S.doc = null;
      S.style = d.style; UI.stylesOpen = false; UI.gpDesign = false; changed(); if (S.doc && !S.doc.edited) S.doc = null; toast('Template: ' + (d.style === 'board' ? 'Board Design' : STYLES[d.style][0]), 'ok'); return paint(); }
    if (d.hopen || d.hprint || d.hdup || d.hfrom || d.hdel) return historyAct(d);
    if (d.mpview) { LIB.preview = +d.mpview; return paint(); }
    if (d.mpclose && (e.target === b || b.classList.contains('sbpm-modal-x'))) { LIB.preview = null; return paint(); }
    if (d.mpdl) return libDownload(+d.mpdl);
    if (d.mpuse) return libUse(+d.mpuse);
    if (d.usedesign) return useDesign(d.usedesign);
    if (d.pimg) return openImg(d.pimg);
    if (d.bimg) return bankImg(d.bimg);
    if (d.ownrm != null) { (UI.ownImgs || []).splice(+d.ownrm, 1); return paint(); }
    const a = d.act; if (!a) return;
    const cfg = b.closest('.sbpm-cfg'), ci = cfg ? +cfg.dataset.i : -1;
    switch (a) {
      case 'next': return next();
      case 'back': return goStep(S.step - 1);
      case 'back1': {                                                   // one level back inside step 1; from the first level to the Paper Studio home
        const lv = s1level();
        if (lv === 'cls') { UI.exp1 = null; UI.history = null; UI.screen = 'library'; window.scrollTo && window.scrollTo(0, 0); loadLibrary(true).then(paint); return paint(); }
        UI.exp1 = lv === 'course' ? 'cls' : (lv === 'series' || lv === 'sid' ? 'course' : 'sid');
        if (lv === 'done') UI.exp1 = 'sid';
        return paint();
      }
      case 'history': return openHistory();
      case 'hdr-set': UI.hdrSet = !UI.hdrSet; return paint();
      case 'ps-logo-remove': setSchool({ logo: '' }); return paint();
      case 'library': UI.history = null; UI.screen = 'library'; window.scrollTo && window.scrollTo(0, 0); loadLibrary(true).then(paint); return paint();
      case 'start-wizard': UI.screen = 'wizard'; if (S.sections.some(x => filled(x))) { saveLocalCopy('draft'); S = fresh(); } return paint();
      case 'continue': UI.screen = 'wizard'; return paint();
      case 'history-close': UI.history = null; return paint();
      case 'new': UI.screen = 'wizard'; if (S.sections.some(x => filled(x)) && !confirm('Start a new paper? Save this one first if you need it (it stays as a draft on this device).')) return; saveLocalCopy('draft'); return reset(false);
      case 'signin': if (typeof openAuthModal === 'function') openAuthModal('login'); else if (window.SBAuth && SBAuth.open) SBAuth.open(); return;
      case 'save-draft': return save('draft');
      case 'save-final': { const v = validate(true); if (v.err.length) { toast('Fix the points in red first.', 'warn'); return; } return save('final'); }
      case 'sec-up': if (ci > 0) { const t = S.sections.splice(ci, 1)[0]; S.sections.splice(ci - 1, 0, t); changed(); } return paint();
      case 'sec-down': if (ci < S.sections.length - 1) { const t = S.sections.splice(ci, 1)[0]; S.sections.splice(ci + 1, 0, t); changed(); } return paint();
      case 'sec-del': if (confirm('Remove this section and its questions?')) { S.sections.splice(ci, 1); changed(); } return paint();
      case 'slot-up': case 'slot-down': { const i = +d.idx, j = a === 'slot-up' ? i - 1 : i + 1; if (j >= 0 && j < s.items.length) { const t = s.items[i]; s.items[i] = s.items[j]; s.items[j] = t; changed(); } return paint(); }
      case 'slot-remove': s.items[+d.idx] = null; changed(); return paint();
      case 'bank-open': UI.bankOpen = true; return paint();
      case 'bank-close': UI.bankOpen = false; UI.replace = null; return paint();
      case 'slot-replace': case 'slot-target': UI.replace = { sec: UI.sec, idx: +d.idx }; UI.bankOpen = true; paint(); { const bq = root.querySelector('.sbpm-bank'); if (bq) bq.scrollIntoView({ behavior: 'smooth', block: 'start' }); } return;
      case 'cancel-replace': UI.replace = null; return paint();
      case 'slot-add': resize(s, s.total + 1); changed(); return paint();
      case 'slot-less': if (s.items[s.items.length - 1] && !confirm('The last slot has a question. Remove it?')) return; resize(s, s.total - 1); if (!s.attempt) s.attempt = 1; changed(); return paint();
      case 'bank-add': bankAdd(d.ref); return paint();
      case 'bank-remove': { S.sections.forEach(x => x.items.forEach((it, i) => { if (it && it.ref === d.ref && it.type === s.type) x.items[i] = null; })); changed(); return paint(); }
      case 'preview-q': {                                   // only this question's card opens: nothing else is drawn again
        UI.open[d.ref] = !UI.open[d.ref];
        const li = b.closest('.sbpm-bq'), r = poolOf(s.type).find(x => x.ref === d.ref);
        if (!li || !r) return paint();
        const tmp = document.createElement('ul'); tmp.innerHTML = bankRow(s, Object.assign({ used: li.classList.contains('used') }, r));
        li.replaceWith(tmp.firstElementChild); return;
      }
      case 'pick-all': { const vis = new Set(UI.visible || []); bankList(s).filter(r => !r.used && vis.has(r.ref)).forEach(r => { UI.picked[r.ref] = 1; }); return paint(); }
      case 'add-picked': {
        let full = 0, n = 0;
        Object.keys(UI.picked).forEach(ref => { const rec = recByRef(s.type, ref); if (!rec) return; const r = addToSec(s, rec); if (r === 'ok') n++; if (r === 'full') full++; });
        UI.picked = {};
        toast(n + ' added' + (full ? ` · ${full} not added: the board template allows only ${s.total}` : '') + '.', full ? 'warn' : 'ok');
        return paint();
      }
      case 'gen-open': genOpenDlg(); return paint();
      case 'gen-cancel': UI.genOpen = false; return paint();
      case 'gen-ch': if (UI.gen) UI.gen.ch[d.c] = !UI.gen.ch[d.c]; return paint();
      case 'gen-all': if (UI.gen) genChapters().forEach(c => { UI.gen.ch[c.ch] = true; }); return paint();
      case 'gen-none': if (UI.gen) genChapters().forEach(c => { UI.gen.ch[c.ch] = false; }); return paint();
      case 'gen-src': if (UI.gen) UI.gen.src = d.v || 'all'; return paint();
      case 'gen-go': genGo(); return paint();
      case 'gen-shuffle': genShuffle(); return paint();
      case 'gen-manual': UI.bankOpen = true; return paint();
      case 'gen-manual2': UI.genPaper = false; UI.bankOpen = true; return paint();
      case 'gen-open2': genOpenDlg(); return paint();
      case 'gen-done': UI.genPaper = false; return paint();
      case 'gp-discard': {
        // asked once, then the paper is gone and the teacher is back at "Create a new paper" (step 1)
        if (!confirm('Discard this paper? The generated paper and its questions will be thrown away. This cannot be undone.')) return;
        try { lsSet(LS_LIST, localList().filter(x => x.localId !== S.localId)); localStorage.removeItem(LS); } catch (e) { /* storage blocked */ }
        UI.genPaper = false; UI.genOpen = false; UI.copies = false; UI.gpHead = false; UI.gpFont = false; UI.gpLine = false; UI.gpDesign = false; UI.gpMed = false; UI.bankOpen = false;
        UI.exp1 = null; UI.cDone = false; UI.screen = 'wizard'; UI.history = null;
        reset(false); window.scrollTo && window.scrollTo(0, 0);
        toast('Paper discarded. Start a new one below.', 'ok');
        setTimeout(() => { const t = document.querySelector('#sbpm [data-cls]'); if (t) t.focus(); }, 60);
        return;
      }
      case 'gp-font-open': UI.gpFont = !UI.gpFont; UI.gpLine = false; UI.gpDesign = false; return paint();
      case 'gp-design-open': UI.gpDesign = !UI.gpDesign; UI.gpFont = false; UI.gpLine = false; UI.gpMed = false; return paint();
      case 'gp-med-open': UI.gpMed = !UI.gpMed; UI.gpFont = false; UI.gpLine = false; UI.gpDesign = false; return paint();
      case 'gp-med': { const v = d.v || 'auto'; S.setup = Object.assign({}, S.setup || {}, { medium: v }); if (S.doc && S.doc.setup) S.doc.setup.medium = v; if (S.doc && !S.doc.edited) S.doc = null; changed(); UI.gpMed = false; keepLocal(); return paint(); }
      case 'gp-head-open': UI.gpHead = !UI.gpHead; return paint();
      case 'gh-logo-remove': S.header.logo = ''; changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); rememberSchool(); return paint();
      case 'gp-line-open': UI.gpLine = !UI.gpLine; UI.gpFont = false; UI.gpDesign = false; return paint();
      case 'gp-line': { const v = +d.v; S.setup = Object.assign({}, S.setup || {}, { [d.k]: v }); if (S.doc && S.doc.setup) S.doc.setup[d.k] = v; UI.gpLine = false; keepLocal(); return paint(); }
      case 'gp-edit': return Editor.open();
      case 'gp-font': {
        const fs = d.k === 'font' ? { [d.k]: d.v, fontSet: true } : { [d.k]: d.v };
        S.setup = Object.assign({}, S.setup || {}, fs); if (S.doc && S.doc.setup) Object.assign(S.doc.setup, fs);
        UI.gpFont = false; keepLocal(); paint();
        try { if (document.fonts && document.fonts.ready) document.fonts.load('16px "' + d.v + '"').then(() => { if (UI.genPaper) genPaperRender(); }); } catch (x) { /* the paper is drawn again with the font that loads */ }
        return;
      }
      case 'gp-size-up': case 'gp-size-down': { const v = clamp((+setup().fontSize || 12) + (a === 'gp-size-up' ? 1 : -1), 8, 20); S.setup = Object.assign({}, S.setup || {}, { fontSize: v }); if (S.doc && S.doc.setup) S.doc.setup.fontSize = v; keepLocal(); return paint(); }
      case 'gp-zoom-in': UI.gzoomSet = true; UI.gzoom = clamp((UI.gzoom || .8) + .1, .3, 1.5); return paint();
      case 'gp-zoom-out': UI.gzoomSet = true; UI.gzoom = clamp((UI.gzoom || .8) - .1, .3, 1.5); return paint();
      case 'random': randomFill(); return paint();
      case 'clear-sec': if (filled(s) && confirm('Remove every question of this section?')) { s.items = s.items.map(() => null); changed(); } return paint();
      case 'own-q': UI.ownOpen = !UI.ownOpen; return paint();
      case 'b2-filters': UI.fOpen = !UI.fOpen; return paint();
      case 'figs': UI.figOpen = !UI.figOpen; UI.ownOpen = false; if (UI.figOpen) loadBankFigs(); return paint();
      case 'figs-retry': UI.figs = null; return paint();
      case 'figt': UI.figT = d.ft || 'all'; return paint();
      case 'figsel': UI.figSel = UI.figSel === d.fid ? '' : d.fid; return paint();
      case 'figch': UI.figCh[d.fch] = !(UI.figCh[d.fch] != null ? UI.figCh[d.fch] : false); return paint();
      case 'figadd': figAdd(d.fid, +d.fqi || 0); return paint();
      case 'own-add': ownAdd(); return paint();
      case 'styles-tab': UI.stylesOpen = !UI.stylesOpen; return paint();
      case 'fs': UI.fs = true; document.documentElement.classList.add('sbpm-fs-on'); try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', 'hide'); } catch (x) { /* app bars */ } UI.zoomSet = false; return paint();
      case 'fs-exit': UI.fs = false; document.documentElement.classList.remove('sbpm-fs-on'); try { if (window.SBHost && SBHost.onAction) SBHost.onAction('bars', 'show'); } catch (x) { /* app bars */ } UI.zoomSet = false; return paint();
      case 'zoom-in': UI.zoomSet = true; UI.zoom = clamp(UI.zoom + .1, .3, 1.5); return paint();
      case 'zoom-out': UI.zoomSet = true; UI.zoom = clamp(UI.zoom - .1, .3, 1.5); return paint();
      case 'logo-remove': S.header.logo = ''; changed(); return paint();
      case 'header-save': return saveHeader();
      case 'editor': return Editor.open();
      case 'print': return printPaper({});
      case 'print-key': return printPaper({ key: true });
      case 'print-keyonly': return printPaper({ keyOnly: true });
      case 'asp-q': UI.aspOpen = UI.aspOpen || {}; UI.aspOpen[+d.i] = !UI.aspOpen[+d.i]; return paint();
      case 'asp-auto': return aspAll(true);
      case 'asp-clear': return aspAll(false);
      case 's6-q': UI.s6open = UI.s6open || {}; UI.s6open[+d.i] = !UI.s6open[+d.i]; return paint();
      case 's6-up': case 's6-down': { const i = +d.i, j = a === 's6-up' ? i - 1 : i + 1; if (j >= 0 && j < S.sections.length) { const t = S.sections[i]; S.sections[i] = S.sections[j]; S.sections[j] = t; UI.s6open = {}; changed(); keepLocal(); } return paint(); }
      case 's6-del': if (confirm('Remove this section and its questions?')) { S.sections.splice(+d.i, 1); UI.s6open = {}; UI.sec = 0; changed(); keepLocal(); } return paint();
      case 'pdf': return printPaper({ pdf: true });
      case 'cp-open': copyCfg(); UI.copies = true; return paint();
      case 'cp-close': UI.copies = false; return paint();
      case 'cp-n': { const c = copyCfg(); c.n = clamp(c.n + (+d.v || 0), 2, COPY_MAX); keepLocal(); return paint(); }
      case 'cp-mix': copyCfg().seed = newSeed(); keepLocal(); return paint();
      case 'cp-print': case 'cp-pdf': case 'cp-keys': { const c = copyCfg(); keepLocal(); return printPaper({ copies: c, keys: a === 'cp-keys', pdf: a === 'cp-pdf' }); }
    }
  }
  function onInput(e) {
    const t = e.target, d = t.dataset;
    if (d.ps) { setSchool({ [d.ps]: t.value }); return; }
    if (d.gh) {
      S.header[d.gh] = t.type === 'checkbox' ? t.checked : t.value; S.header.headerId = 0; changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); rememberSchool();
      clearTimeout(onInput.gh); onInput.gh = setTimeout(() => { if (UI.genPaper) genPaperRender(); }, 250); return;
    }
    if (t.id === 'sbpm-own-q' || t.id === 'sbpm-own-a') {   // the composer keeps its text across repaints; its preview follows the typing
      if (t.id === 'sbpm-own-q') UI.ownQ = t.value; else UI.ownA = t.value;
      const pv = document.getElementById('sbpm-own-pv'), s = curSec(); if (pv && s && t.id === 'sbpm-own-q') pv.innerHTML = ownPreview(s);
      return;
    }
    if (d.ui === 'q') { UI.q = t.value; clearTimeout(onInput.t); onInput.t = setTimeout(() => { paint(); const el = root.querySelector('[data-ui="q"]'); if (el) { el.focus(); el.setSelectionRange(el.value.length, el.value.length); } }, 250); return; }
    if (d.s6 || d.s6q) {
      if (d.s6) S.sections[+d.i][d.s6] = t.value;
      else { const [i, j] = d.s6q.split(':').map(Number), it = S.sections[i] && S.sections[i].items[j]; if (it) it.q = t.value; }
      changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); clearTimeout(onInput.p); onInput.p = setTimeout(() => sidePreview('sbpm-s6-pv'), 400); return;
    }
    if (d.h === 'target') { S.header.target = t.value; keepLocal(); return; }
    if (d.h && t.type !== 'checkbox' && t.type !== 'date') { S.header[d.h] = t.value; changed(); keepLocal(); clearTimeout(onInput.p); onInput.p = setTimeout(() => sidePreview('sbpm-s6-pv'), 400); return; }
    if (d.title) { S.title = t.value; keepLocal(); return; }
    const cfg = t.closest('.sbpm-cfg');
    if (cfg && d.f && (d.f === 'title' || d.f === 'instr')) { S.sections[+cfg.dataset.i][d.f] = t.value; changed(); keepLocal(); }
  }
  function onChange(e) {
    const t = e.target, d = t.dataset;
    if (d.pshm) { setSchool({ hmode: d.pshm }); return paint(); }
    if (d.pslogo && t.files && t.files[0]) return readImage(t.files[0], 600, url => { if (!setSchool({ logo: url })) toast('The logo is too big to keep on this device. Try a smaller picture.', 'warn'); paint(); });
    if (d.asp === 'own') return ownAspSet(d.aspf, t.value);
    if (d.asp) return aspSet(d.asp, d.aspf, t.value);
    if (d.ui) { UI[d.ui] = t.value; UI.picked = {}; return paint(); }
    if (d.cp) { const c = copyCfg(); if (d.cp === 'n') c.n = clamp(Math.round(+t.value || 2), 2, COPY_MAX); else c[d.cp] = t.checked; keepLocal(); return paint(); }
    if (d.setup) {
      const k = d.setup, v = t.type === 'checkbox' ? t.checked : ['margin', 'fontSize'].includes(k) ? clamp(+t.value || 0, k === 'margin' ? 5 : 8, k === 'margin' ? 40 : 20) : t.value;
      S.setup = Object.assign({}, S.setup || {}, { [k]: v }); if (S.doc && S.doc.setup) S.doc.setup[k] = v;
      if (k === 'numbering' || k === 'secBreak') { changed(); if (S.doc && !S.doc.edited) S.doc = null; }
      keepLocal(); paint(); if (S.step === 7) finalPreview(); return;
    }
    if (d.s6pb != null) { const x = S.sections[+d.s6pb]; if (x) x.newPage = t.checked; changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); return paint(); }
    if (d.h === 'target') { S.header.target = t.value; keepLocal(); return paint(); }
    if (d.pick) { if (t.checked) UI.picked[d.pick] = 1; else delete UI.picked[d.pick]; const n = Object.keys(UI.picked).length; const bar = root.querySelector('.sbpm-b2-bar'); if (bar) { bar.hidden = !n; const bn = bar.querySelector('b'); if (bn) bn.textContent = n; } const li = t.closest('.sbpm-bq'); if (li) li.classList.toggle('sel', !!t.checked); return; }
    if (d.h) { S.header[d.h] = t.type === 'checkbox' ? t.checked : t.value; changed(); keepLocal(); if (d.h === 'bubble' || d.h === 'showStudent') { paint(); if (S.step === 7) finalPreview(); } else if (S.step === 6) sidePreview('sbpm-s6-pv'); return; }
    if (d.logo && t.files && t.files[0]) return readImage(t.files[0], 600, url => { S.header.logo = url; changed(); paint(); });
    if (d.glogo && t.files && t.files[0]) return readImage(t.files[0], 600, url => { S.header.logo = url; changed(); if (S.doc && !S.doc.edited) S.doc = null; keepLocal(); rememberSchool(); paint(); });
    if (d.actChange === 'header-tpl') { const h = CFG.headers.find(x => String(x.id) === t.value); if (h) { useHeader(h, false); paint(); } return; }
    const cfg = t.closest('.sbpm-cfg');
    if (cfg && d.f) {
      const s = S.sections[+cfg.dataset.i];
      if (d.f === 'total') { resize(s, clamp(parseInt(t.value, 10) || 1, 1, 200)); if (+s.attempt < 1) s.attempt = s.total; }
      else if (d.f === 'attempt') s.attempt = clamp(parseInt(t.value, 10) || 1, 1, s.total);
      else if (d.f === 'marks') s.marks = clamp(parseFloat(t.value) || 0, 0, 100);
      else if (d.f === 'sec') s.sec = t.value;
      changed(); paint();
    }
  }
  function splitDrag(e) {
    const work = e.target.closest('.sbpm-work'); if (!work) return;
    e.preventDefault();
    const box = work.getBoundingClientRect();
    const move = ev => { const x = (ev.touches ? ev.touches[0].clientX : ev.clientX) - box.left; UI.lw = clamp(Math.round(x / box.width * 100), 25, 75); work.style.setProperty('--lw', UI.lw + '%'); };
    const up = () => { window.removeEventListener('pointermove', move); window.removeEventListener('pointerup', up); work.classList.remove('dragging'); if (!UI.zoomSet) livePreview(); };
    work.classList.add('dragging');
    window.addEventListener('pointermove', move); window.addEventListener('pointerup', up);
  }
  function readImage(file, max, done) {
    if (!/^image\//.test(file.type)) { toast('Choose a picture file.', 'warn'); return; }
    const r = new FileReader();
    r.onload = () => {
      const img = new Image();
      img.onload = () => {     // made smaller, so a saved paper stays small
        const k = Math.min(1, max / Math.max(img.width, img.height)), c = document.createElement('canvas');
        c.width = Math.round(img.width * k); c.height = Math.round(img.height * k);
        c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
        done(c.toDataURL(/png|gif|svg/.test(file.type) ? 'image/png' : 'image/jpeg', .88));
      };
      img.onerror = () => toast('That picture could not be read.', 'warn');
      img.src = String(r.result);
    };
    r.readAsDataURL(file);
  }
  async function saveHeader() {
    const name = prompt('Name of this header template', S.header.school || S.header.exam || 'My header');
    if (!name) return;
    const j = await api('saveHeader', { name, data: S.header, isDefault: confirm('Use it as your default header for new papers?') });
    if (j && j.ok) { CFG.loaded = false; await loadConfig(); S.header.headerId = j.id; toast('Header template saved.', 'ok'); paint(); }
    else toast((j && j.error) || 'Sign in to save header templates.', 'warn');
  }
  async function historyAct(d) {
    const spec = d.hopen || d.hprint || d.hdup || d.hfrom || d.hdel;
    const [where, id] = spec.split(':');
    if (d.hdel) {
      if (!confirm('Delete this paper? This cannot be undone.')) return;
      if (where === 'local') lsSet(LS_LIST, localList().filter(p => p.localId !== id));
      else { const j = await api('delete', { id: +id }); if (!j || !j.ok) { toast((j && j.error) || 'Could not delete.', 'warn'); return; } }
      toast('Paper deleted.', 'ok'); return openHistory();
    }
    if (d.hdup && where === 'srv') { const j = await api('duplicate', { id: +id }); toast(j && j.ok ? 'Copy made: “' + j.paper.title + '”' : (j && j.error) || 'Could not copy.', j && j.ok ? 'ok' : 'warn'); return openHistory(); }
    const p = await loadPaper(spec); if (!p) return;
    const st = p.state;
    if (d.hdup && where === 'local') { const c = JSON.parse(JSON.stringify(st)); c.localId = 'p' + Date.now().toString(36); c.id = 0; c.title = 'Copy of ' + (c.title || ''); const keep = S; S = Object.assign(fresh(), c); saveLocalCopy('draft'); S = keep; toast('Copy made on this device.', 'ok'); return openHistory(); }
    if (d.hfrom) { st.id = 0; st.localId = 'p' + Date.now().toString(36); st.title = 'New from ' + (st.title || 'paper'); st.status = 'draft'; await useState(st, 4); toast('A new paper from the saved one: change anything, then save it.', 'ok'); return; }
    await useState(st, d.hprint ? 7 : Math.min(st.maxStep || 6, 6));
    if (d.hprint) finalPreview();
  }

  // ================================================================== full-screen Word-like editor
  const FONTS = ['Times New Roman', 'Georgia', 'Arial', 'Calibri', 'Cambria', 'Verdana', 'Courier New', 'Noto Nastaliq Urdu', 'Jameel Noori Nastaleeq', 'Noto Naskh Arabic', 'Amiri'];
  const Editor = {
    el: null, doc: null, mode: 'edit', zoom: 1, panel: '', savedRange: null,
    open() {
      if (!S.sections.length) { toast('Add questions first.', 'warn'); return; }
      if (!S.doc || (S.docStale && !S.doc.edited)) this.rebuild(true);
      if (!S.doc.setup) S.doc.setup = setup();
      this.mode = 'edit'; this.panel = '';
      const o = document.createElement('div');
      o.id = 'sbpe'; o.className = 'sbpe'; o.setAttribute('role', 'dialog'); o.setAttribute('aria-label', 'Paper editor');
      o.innerHTML = this.chrome();
      document.body.appendChild(o); document.documentElement.classList.add('sbpe-open');
      this.el = o;
      this.zoom = fitZoom(o.querySelector('#sbpe-canvas'), pageMm(S.doc.setup)[0], 1);
      o.querySelector('#sbpe-z').textContent = Math.round(this.zoom * 100) + '%';
      this.mount();
      o.addEventListener('mousedown', e => { const b = e.target.closest('[data-cmd],[data-ed]'); if (b && b.tagName === 'BUTTON') e.preventDefault(); });   // the selection stays in the paper
      o.addEventListener('click', e => this.click(e));
      o.addEventListener('change', e => this.change(e));
      o.addEventListener('input', e => this.input(e));
      document.addEventListener('selectionchange', this.onSel = () => { const s = window.getSelection(); if (s && s.rangeCount && this.doc && this.doc.contains(s.anchorNode)) { this.savedRange = s.getRangeAt(0).cloneRange(); this.state(); } });
      this.keyH = e => {
        if (!this.el) return;
        if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'f') { e.preventDefault(); this.panel = 'find'; this.side(); }
        if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') { e.preventDefault(); this.store(); save('draft'); }
        if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') { e.preventDefault(); this.exec('pagebreak'); }
        if (e.key === 'Escape' && this.panel) { this.panel = ''; this.side(); }
      };
      document.addEventListener('keydown', this.keyH);
      try { document.execCommand('styleWithCSS', false, true); } catch (e) { /* old browser */ }
      if (S.docStale && S.doc.edited) this.banner('You changed the questions after editing. Choose “Rebuild from questions” to bring them in (your edits are replaced), or keep your edited copy.');
      if (window.SBHost && SBHost.onAction) try { SBHost.onAction('bars', 'hide'); } catch (e) { /* the app's top bar */ }
    },
    rebuild(silent) {
      const st = (S.doc && S.doc.setup) || setup();
      S.doc = { html: paperHtml(), setup: st, edited: false, overflow: 0 };
      S.docStale = false;
      if (!silent) { this.mount(); toast('The paper was rebuilt from the selected questions.', 'ok'); }
    },
    close() {
      this.store();
      document.removeEventListener('selectionchange', this.onSel); document.removeEventListener('keydown', this.keyH);
      if (this.el) this.el.remove(); this.el = null; this.doc = null;
      document.documentElement.classList.remove('sbpe-open');
      if (window.SBHost && SBHost.onAction) try { SBHost.onAction('bars', 'show'); } catch (e) { /* ignore */ }
      paint(); if (S.step === 7) finalPreview();
    },
    chrome() {
      const st = S.doc.setup;
      const b = (cmd, ico, title, extra) => `<button type="button" data-cmd="${cmd}" title="${title}" ${extra || ''}>${ico}</button>`;
      const g = (label, inner) => `<div class="sbpe-g"><div class="sbpe-gb">${inner}</div><small>${label}</small></div>`;
      return `<div class="sbpe-top">
        <button type="button" class="sbpe-tb" data-ed="close" title="Close the editor">← Close</button>
        <input class="sbpe-title" data-ed-title="1" value="${esc(S.title || autoTitle())}" aria-label="Paper title">
        <span class="sbpe-stat" id="sbpe-stat"></span>
        <div class="sbpe-view"><button type="button" data-ed="mode-edit" class="on">✏️ Edit</button><button type="button" data-ed="mode-pages">📄 Pages</button></div>
        <button type="button" class="sbpe-tb" data-ed="save">💾 Save</button><button type="button" class="sbpe-tb" data-ed="print">⬇️ Save in app</button><button type="button" class="sbpe-tb main" data-ed="pdf">📄 PDF</button></div>
      <div class="sbpe-ribbon" role="toolbar" aria-label="Formatting">
        ${g('History', b('undo', '↶', 'Undo (Ctrl+Z)') + b('redo', '↷', 'Redo (Ctrl+Y)'))}
        ${g('Clipboard', b('cut', '✂️', 'Cut') + b('copy', '⧉', 'Copy') + b('paste', '📋', 'Paste'))}
        ${g('Font', `<select data-cmd-sel="fontName" title="Font family">${FONTS.map(f => `<option ${f === st.font ? 'selected' : ''} style="font-family:'${f}'">${f}</option>`).join('')}</select>
           <select data-cmd-sel="fontSize" title="Font size">${[8, 9, 10, 11, 12, 13, 14, 16, 18, 20, 24, 28, 32, 36].map(n => `<option value="${n}" ${n === st.fontSize ? 'selected' : ''}>${n}</option>`).join('')}</select>
           ${b('bold', '<b>B</b>', 'Bold (Ctrl+B)')}${b('italic', '<i>I</i>', 'Italic (Ctrl+I)')}${b('underline', '<u>U</u>', 'Underline (Ctrl+U)')}${b('strikeThrough', '<s>S</s>', 'Strikethrough')}${b('superscript', 'x²', 'Superscript')}${b('subscript', 'x₂', 'Subscript')}
           <label class="sbpe-col" title="Text colour">A<input type="color" data-cmd-col="foreColor" value="#000000"></label><label class="sbpe-col hl" title="Highlight colour">🖍<input type="color" data-cmd-col="hiliteColor" value="#fff59d"></label>${b('removeFormat', '⌫', 'Clear formatting')}`)}
        ${g('Paragraph', b('justifyLeft', '⟸', 'Align left') + b('justifyCenter', '≡', 'Center') + b('justifyRight', '⟹', 'Align right') + b('justifyFull', '☰', 'Justify') +
           b('insertUnorderedList', '•≡', 'Bullet list') + b('insertOrderedList', '1.', 'Numbered list') + b('outdent', '⇤', 'Decrease indent') + b('indent', '⇥', 'Increase indent') +
           `<select data-ed-sel="line" title="Line spacing"><option value="">Line ↕</option>${[1, 1.15, 1.35, 1.5, 2, 2.5].map(v => `<option value="${v}">${v}</option>`).join('')}</select>
            <select data-ed-sel="para" title="Paragraph spacing"><option value="">Space ¶</option>${[0, 4, 8, 12, 18, 24].map(v => `<option value="${v}">${v} pt after</option>`).join('')}</select>` +
           b('rtl', '⇠ RTL', 'Right to left (Urdu, Pashto, Arabic)') + b('ltr', 'LTR ⇢', 'Left to right'))}
        ${g('Insert', b('h-section', 'Section', 'Section heading') + b('h-q', 'Heading', 'Question heading') + b('instr', 'Instruction', 'Custom instructions box') + b('table', '▦ Table', 'Insert a table') + b('image', '🖼 Picture', 'Insert a picture') + b('logo', '🏫 Logo', 'Insert the school logo') + b('hr', '―', 'Horizontal line') + b('pagebreak', '⤓ Page break', 'Page break (Ctrl+Enter)') + b('asp', '✍️ Lines', 'Answer lines under the question where the cursor is') + b('bubble', '◉ Bubble sheet', 'Add the MCQ bubble answer sheet on its own page'))}
        ${g('Table', b('row-add', '+Row', 'Add a row below') + b('col-add', '+Col', 'Add a column') + b('row-del', '−Row', 'Delete the row') + b('col-del', '−Col', 'Delete the column'))}
        ${g('Tools', b('find', '🔍 Find', 'Find and replace (Ctrl+F)') + b('page', '📐 Page setup', 'Paper size, orientation, margins, header, footer, page numbers') + b('rebuild', '⟳ Rebuild', 'Rebuild from the selected questions') + `<span class="sbpe-zoom"><button type="button" data-ed="zoom-out">−</button><span id="sbpe-z">100%</span><button type="button" data-ed="zoom-in">＋</button></span>`)}
      </div>
      <div class="sbpe-banner" id="sbpe-banner" hidden></div>
      <div class="sbpe-main"><div class="sbpe-canvas" id="sbpe-canvas"></div><aside class="sbpe-side" id="sbpe-side" hidden></aside></div>
      <input type="file" accept="image/*" id="sbpe-img" hidden>`;
    },
    mount() {
      if (!this.el) return;
      const c = this.el.querySelector('#sbpe-canvas'), st = S.doc.setup, [w, h] = pageMm(st);
      if (this.mode === 'pages') {
        this.store();
        const res = paginate(S.doc.html, st);
        S.doc.overflow = res.overflow;
        c.innerHTML = `<div class="sbpm-pages ed" style="zoom:${this.zoom};width:${w}mm">${pagesHtml(res)}</div>`;
        c.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
        this.doc = null; this.status(res.pages.length, res.overflow);
        return;
      }
      c.innerHTML = `<div class="sbpe-zoomwrap" style="zoom:${this.zoom};width:${w}mm"><div class="sbpe-sheet" style="width:${w}mm;min-height:${h}mm;padding:${st.margin}mm">
        ${st.header ? `<div class="sbpm-run sbpm-run-h">${esc(st.header)}</div>` : ''}<div class="sbpe-docwrap">${S.doc.html}</div><div class="sbpe-guides" id="sbpe-guides"></div>
        ${(st.footer || st.pageNumbers) ? `<div class="sbpm-run sbpm-run-f"><span>${esc(st.footer || '')}</span>${st.pageNumbers ? '<span>Page 1 of …</span>' : ''}</div>` : ''}</div></div>`;
      this.doc = c.querySelector('.sbpe-docwrap > .pp') || c.querySelector('.sbpe-docwrap');
      this.doc.setAttribute('contenteditable', 'true'); this.doc.setAttribute('spellcheck', 'true');
      this.doc.querySelectorAll('[contenteditable]').forEach(e => { if (e !== this.doc) e.removeAttribute('contenteditable'); });
      this.doc.querySelectorAll('.sbpe-pb,.pp-asp').forEach(e => e.setAttribute('contenteditable', 'false'));
      this.applySetupStyle();
      this.guides();
    },
    applySetupStyle() {
      const st = S.doc.setup; if (!this.doc) return;
      const f = paperFonts(this.doc.classList.contains('ps') && STYLES[curStyle()] ? STYLES[curStyle()][5] : '');
      this.doc.style.setProperty('--pp-en', f.en); this.doc.style.setProperty('--pp-ur', f.ur);
      this.doc.style.fontFamily = this.doc.getAttribute('dir') === 'rtl' ? f.ur : f.en; this.doc.style.fontSize = st.fontSize + 'pt'; this.doc.style.lineHeight = st.lineHeight;
    },
    store() {
      if (!this.doc || !S.doc) return;
      const clone = this.doc.cloneNode(true); clone.removeAttribute('contenteditable'); clone.removeAttribute('spellcheck');
      clone.querySelectorAll('.sbpe-found').forEach(m => m.replaceWith(document.createTextNode(m.textContent)));
      S.doc.html = clone.outerHTML;
      keepLocal();
    },
    guides() {
      clearTimeout(this.gt);
      this.gt = setTimeout(() => {
        if (!this.doc || !this.el) return;
        const st = S.doc.setup, [, h] = pageMm(st);
        const limit = (h - 2 * st.margin - (st.header ? 8 : 0) - ((st.footer || st.pageNumbers) ? 8 : 0)) * MM;
        const res = paginate(this.doc.outerHTML.replace(/ contenteditable="true"/, ''), st);
        S.doc.overflow = res.overflow;
        const g = this.el.querySelector('#sbpe-guides'); if (!g) return;
        const n = res.pages.length;
        g.innerHTML = Array.from({ length: Math.max(0, n - 1) }, (_, i) => `<div class="sbpe-guide" style="top:${(i + 1) * limit}px"><span>Page ${i + 1} ends about here · page ${i + 2} ↓</span></div>`).join('');
        g.style.top = (this.doc.offsetTop) + 'px';
        this.status(n, res.overflow);
      }, 350);
    },
    status(n, over) { const s = this.el && this.el.querySelector('#sbpe-stat'); if (s) s.innerHTML = `${n} page${n > 1 ? 's' : ''} · ${paperTotal()} marks${over ? ` · <b class="bad">⚠ page ${over} overflows</b>` : ''}`; },
    banner(t) { const b = this.el.querySelector('#sbpe-banner'); b.hidden = !t; b.innerHTML = t ? `${esc(t)} <button type="button" data-cmd="rebuild">⟳ Rebuild from questions</button> <button type="button" data-ed="banner-x">Keep my edits</button>` : ''; },
    restore() { if (!this.doc) return false; this.doc.focus(); if (this.savedRange) { const s = window.getSelection(); s.removeAllRanges(); s.addRange(this.savedRange); } return true; },
    block() { const s = window.getSelection(); let n = s && s.anchorNode; if (n && n.nodeType === 3) n = n.parentNode; while (n && n !== this.doc && !/^(P|LI|DIV|H1|H2|H3|H4|TD|TH|HEADER|OL|UL|TABLE)$/.test(n.tagName)) n = n.parentNode; return n && n !== this.doc ? n : null; },
    blocks() {
      const s = window.getSelection(); if (!s.rangeCount) return [];
      const r = s.getRangeAt(0), out = [];
      this.doc.querySelectorAll('p,li,h1,h2,h3,h4,div.pp-long,div.pp-q,td').forEach(el => { if (r.intersectsNode(el) && !el.querySelector('p,li,div.pp-q')) out.push(el); });
      const b = this.block(); if (!out.length && b) out.push(b);
      return out;
    },
    cell() { const b = this.block(); let n = window.getSelection().anchorNode; if (n && n.nodeType === 3) n = n.parentNode; return n && n.closest ? n.closest('td,th') : null; },
    insert(html) { this.restore(); document.execCommand('insertHTML', false, html); this.changed(); },
    exec(cmd, val) {
      if (this.mode !== 'edit') { this.setMode('edit'); }
      if (!this.restore()) return;
      const simple = ['undo', 'redo', 'bold', 'italic', 'underline', 'strikeThrough', 'superscript', 'subscript', 'removeFormat', 'justifyLeft', 'justifyCenter', 'justifyRight', 'justifyFull', 'insertUnorderedList', 'insertOrderedList', 'outdent', 'indent', 'cut', 'copy'];
      if (simple.includes(cmd)) { try { if (!document.execCommand(cmd, false, null) && (cmd === 'cut' || cmd === 'copy')) toast('Use Ctrl+' + (cmd === 'cut' ? 'X' : 'C') + '.', 'warn'); } catch (e) { toast('Use the keyboard shortcut for this.', 'warn'); } return this.changed(); }
      switch (cmd) {
        case 'paste':
          if (navigator.clipboard && navigator.clipboard.readText) navigator.clipboard.readText().then(t => { this.restore(); document.execCommand('insertText', false, t); this.changed(); }, () => toast('Press Ctrl+V to paste.', 'warn'));
          else toast('Press Ctrl+V to paste.', 'warn');
          return;
        case 'fontName': document.execCommand('fontName', false, val); return this.changed();
        case 'fontSize': {
          document.execCommand('fontSize', false, '7');
          this.doc.querySelectorAll('font[size="7"]').forEach(f => { const sp = document.createElement('span'); sp.style.fontSize = val + 'pt'; sp.innerHTML = f.innerHTML; f.replaceWith(sp); });
          this.doc.querySelectorAll('span[style*="xxx-large"]').forEach(sp => { sp.style.fontSize = val + 'pt'; });
          return this.changed();
        }
        case 'foreColor': case 'hiliteColor': if (!document.execCommand(cmd, false, val) && cmd === 'hiliteColor') document.execCommand('backColor', false, val); return this.changed();
        case 'rtl': case 'ltr': this.blocks().forEach(b => { b.setAttribute('dir', cmd); b.style.textAlign = cmd === 'rtl' ? 'right' : 'left'; }); return this.changed();
        case 'h-section': return this.insert('<h2 class="pp-sec">SECTION —</h2>');
        case 'h-q': return this.insert('<h3 class="pp-qh">Q. New question heading</h3>');
        case 'instr': return this.insert('<p class="pp-ins pp-box">Instructions: </p>');
        case 'hr': return this.insert('<hr class="pp-hr">');
        case 'pagebreak': {                                   // always between top-level blocks, where the pages are cut
          const sel = window.getSelection(); let n = sel.rangeCount ? sel.anchorNode : null;
          while (n && n.parentNode && n.parentNode !== this.doc) n = n.parentNode;
          const pb = document.createElement('div'); pb.className = 'sbpe-pb'; pb.contentEditable = 'false'; pb.textContent = 'Page break';
          const p = document.createElement('p'); p.innerHTML = '<br>';
          if (n && n.parentNode === this.doc) { n.after(pb); pb.after(p); } else { this.doc.appendChild(pb); this.doc.appendChild(p); }
          const r = document.createRange(); r.setStart(p, 0); r.collapse(true); sel.removeAllRanges(); sel.addRange(r); this.savedRange = r.cloneRange();
          return this.changed();
        }
        case 'asp': {                                        // five ruled lines in the question (list item) or after the block where the cursor is
          const sel = window.getSelection(); let a = sel.rangeCount ? sel.anchorNode : null; if (a && a.nodeType === 3) a = a.parentNode;
          const tmp = document.createElement('div'); tmp.innerHTML = spaceHtml({ space: { kind: 'ruled', lines: 5, gap: 8 } }, { q: '' }, {});
          const li = a && a.closest ? a.closest('li') : null, nodes = Array.from(tmp.children);
          if (li && this.doc.contains(li)) nodes.forEach(x => li.appendChild(x));
          else { let n = a; while (n && n.parentNode && n.parentNode !== this.doc) n = n.parentNode; if (n && n.parentNode === this.doc) nodes.reverse().forEach(x => n.after(x)); else nodes.forEach(x => this.doc.appendChild(x)); }
          return this.changed();
        }
        case 'table': {
          const rc = prompt('Table size: rows × columns', '3 x 3'); if (!rc) return;
          const m = rc.match(/(\d+)\D+(\d+)/); const R = clamp(m ? +m[1] : 3, 1, 40), C = clamp(m ? +m[2] : 3, 1, 10);
          return this.insert(`<table class="pp-tbl"><tbody>${Array.from({ length: R }, () => '<tr>' + '<td>&nbsp;</td>'.repeat(C) + '</tr>').join('')}</tbody></table><p><br></p>`);
        }
        case 'row-add': case 'row-del': case 'col-add': case 'col-del': {
          const td = this.cell(); if (!td) { toast('Put the cursor in a table cell first.', 'warn'); return; }
          const tr = td.parentNode, tbl = td.closest('table'), ci = Array.from(tr.children).indexOf(td);
          if (cmd === 'row-add') { const n = tr.cloneNode(true); n.querySelectorAll('td,th').forEach(c => { c.innerHTML = '&nbsp;'; }); tr.after(n); }
          if (cmd === 'row-del') { if (tbl.rows.length > 1) tr.remove(); else tbl.remove(); }
          if (cmd === 'col-add') Array.from(tbl.rows).forEach(r => { const c = document.createElement(r.cells[ci] ? r.cells[ci].tagName : 'td'); c.innerHTML = '&nbsp;'; (r.cells[ci] || r.lastChild).after(c); });
          if (cmd === 'col-del') { if (tr.cells.length > 1) Array.from(tbl.rows).forEach(r => r.cells[ci] && r.cells[ci].remove()); else tbl.remove(); }
          return this.changed();
        }
        case 'image': this.imgMode = 'image'; this.el.querySelector('#sbpe-img').click(); return;
        case 'logo':
          if (S.header.logo) return this.insert(`<img class="pp-logo-in" src="${esc(S.header.logo)}" alt="Logo" style="height:22mm">`);
          this.imgMode = 'logo'; this.el.querySelector('#sbpe-img').click(); return;
        case 'bubble': {
          if (!S.sections.some(x => tKind(x.type) === 'mcq')) { toast('This paper has no MCQs.', 'warn'); return; }
          const old = this.doc.querySelector('.pp-bubble'); if (old) { const pb = old.previousElementSibling; if (pb && pb.classList.contains('sbpe-pb')) pb.remove(); old.remove(); }
          const d = document.createElement('div'); d.innerHTML = '<div class="sbpe-pb" contenteditable="false">Page break</div>' + bubbleHtml(false);
          Array.from(d.childNodes).forEach(n => this.doc.appendChild(n));
          S.header.bubble = true; this.changed(); toast('The bubble answer sheet is on the last page.', 'ok'); return;
        }
        case 'find': this.panel = this.panel === 'find' ? '' : 'find'; return this.side();
        case 'page': this.panel = this.panel === 'page' ? '' : 'page'; return this.side();
        case 'rebuild': if (!S.doc.edited || confirm('Rebuild the paper from the selected questions? Your edits in the editor will be replaced.')) { this.rebuild(false); this.banner(''); } return;
      }
    },
    changed() { if (!S.doc) return; S.doc.edited = true; this.store(); this.guides(); },
    setMode(m) {
      if (m === this.mode) return;
      if (this.mode === 'edit') this.store();
      this.mode = m; this.el.querySelectorAll('.sbpe-view button').forEach(b => b.classList.toggle('on', b.dataset.ed === 'mode-' + m));
      this.el.classList.toggle('pages', m === 'pages');
      this.mount();
    },
    side() {
      const a = this.el.querySelector('#sbpe-side'); a.hidden = !this.panel;
      const st = S.doc.setup;
      if (this.panel === 'find') a.innerHTML = `<h4>🔍 Find and replace</h4><label>Find<input class="sbpm-in" id="sbpe-f" value="${esc(this.findText || '')}"></label><label>Replace with<input class="sbpm-in" id="sbpe-r" value="${esc(this.repText || '')}"></label>
        <label class="sbpm-check"><input type="checkbox" id="sbpe-case" ${this.matchCase ? 'checked' : ''}> Match case</label>
        <div class="sbpe-side-b"><button type="button" class="sbpm-btn sm" data-ed="find-next">Find next</button><button type="button" class="sbpm-btn sm ghost" data-ed="replace-one">Replace</button><button type="button" class="sbpm-btn sm ghost" data-ed="replace-all">Replace all</button></div><p class="sbpm-dim" id="sbpe-fmsg"></p><button type="button" class="sbpe-close" data-ed="side-x">Close</button>`;
      if (this.panel === 'page') a.innerHTML = `<h4>📐 Page setup</h4>
        <label>Paper size<select class="sbpm-in" data-st="size">${Object.keys(SIZES).map(k => `<option ${st.size === k ? 'selected' : ''}>${k}</option>`).join('')}</select></label>
        <label>Orientation<select class="sbpm-in" data-st="orient"><option value="portrait" ${st.orient === 'portrait' ? 'selected' : ''}>Portrait</option><option value="landscape" ${st.orient === 'landscape' ? 'selected' : ''}>Landscape</option></select></label>
        <label>Margins (mm)<input class="sbpm-in" type="number" min="5" max="40" data-st="margin" value="${st.margin}"></label>
        <label>Base font<select class="sbpm-in" data-st="font">${FONTS.map(f => `<option ${f === st.font ? 'selected' : ''}>${f}</option>`).join('')}</select></label>
        <label>Paper medium<select class="sbpm-in" data-st="medium">${MEDIA.map(x => `<option value="${x[0]}" ${((st.medium || 'auto') === x[0]) ? 'selected' : ''}>${x[1]}</option>`).join('')}</select></label>
        <label>Urdu font<select class="sbpm-in" data-st="urduFont">${URDU_FONTS.map(f => `<option ${f === (st.urduFont || URDU_FONTS[0]) ? 'selected' : ''} style="font-family:'${f}'">${f}</option>`).join('')}</select></label>
        <label>Base font size (pt)<input class="sbpm-in" type="number" min="8" max="20" data-st="fontSize" value="${st.fontSize}"></label>
        <label>Line spacing<input class="sbpm-in" type="number" step="0.05" min="1" max="3" data-st="lineHeight" value="${st.lineHeight}"></label>
        <label>Header (top of every page)<input class="sbpm-in" data-st="header" value="${esc(st.header || '')}" placeholder="e.g. ${esc(S.header.school || 'School name')}"></label>
        <label>Footer (bottom of every page)<input class="sbpm-in" data-st="footer" value="${esc(st.footer || '')}"></label>
        <label class="sbpm-check"><input type="checkbox" data-st="pageNumbers" ${st.pageNumbers ? 'checked' : ''}> Page numbers (Page 1 of N)</label>
        <button type="button" class="sbpe-close" data-ed="side-x">Close</button>`;
    },
    find(dir) {
      const f = (this.el.querySelector('#sbpe-f') || {}).value || ''; this.findText = f;
      const msg = this.el.querySelector('#sbpe-fmsg');
      if (!f || !this.doc) return false;
      const cs = this.matchCase = !!(this.el.querySelector('#sbpe-case') || {}).checked;
      const walker = document.createTreeWalker(this.doc, NodeFilter.SHOW_TEXT);
      const sel = window.getSelection(); const after = sel.rangeCount && this.doc.contains(sel.anchorNode) ? sel.getRangeAt(0) : null;
      const hits = []; let n;
      while ((n = walker.nextNode())) { const t = cs ? n.data : n.data.toLowerCase(), k = cs ? f : f.toLowerCase(); let i = t.indexOf(k); while (i >= 0) { hits.push([n, i]); i = t.indexOf(k, i + 1); } }
      if (!hits.length) { if (msg) msg.textContent = 'Not found.'; return false; }
      let pick = hits[0];
      if (after) for (const h of hits) { const r = document.createRange(); r.setStart(h[0], h[1]); if (r.compareBoundaryPoints(Range.START_TO_END, after) >= 0 && !(h[0] === after.startContainer && h[1] === after.startOffset)) { pick = h; break; } }
      const r = document.createRange(); r.setStart(pick[0], pick[1]); r.setEnd(pick[0], pick[1] + f.length);
      sel.removeAllRanges(); sel.addRange(r); this.savedRange = r.cloneRange();
      const p = pick[0].parentNode; if (p && p.scrollIntoView) p.scrollIntoView({ block: 'center' });
      if (msg) msg.textContent = hits.length + ' found.';
      return true;
    },
    replace(all) {
      const f = (this.el.querySelector('#sbpe-f') || {}).value || '', rp = (this.el.querySelector('#sbpe-r') || {}).value || ''; this.repText = rp;
      if (!f || !this.doc) return;
      const cs = !!(this.el.querySelector('#sbpe-case') || {}).checked;
      if (all) {
        let count = 0; const walker = document.createTreeWalker(this.doc, NodeFilter.SHOW_TEXT), list = []; let n;
        while ((n = walker.nextNode())) list.push(n);
        const rx = new RegExp(f.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), cs ? 'g' : 'gi');
        list.forEach(t => { const v = t.data.replace(rx, () => { count++; return rp; }); if (v !== t.data) t.data = v; });
        this.el.querySelector('#sbpe-fmsg').textContent = count + ' replaced.'; this.changed(); return;
      }
      const s = window.getSelection();
      const cur = s.rangeCount ? s.toString() : '';
      if (cur && (cs ? cur === f : cur.toLowerCase() === f.toLowerCase())) { document.execCommand('insertText', false, rp); this.changed(); }
      this.find();
    },
    click(e) {
      const b = e.target.closest('button'); if (!b) return;
      if (b.dataset.cmd) return this.exec(b.dataset.cmd);
      const a = b.dataset.ed; if (!a) return;
      if (a === 'close') return this.close();
      if (a === 'mode-edit') return this.setMode('edit');
      if (a === 'mode-pages') return this.setMode('pages');
      if (a === 'save') { this.store(); return save('draft'); }
      if (a === 'print') { this.store(); return printPaper({}); }
      if (a === 'pdf') { this.store(); return printPaper({ pdf: true }); }
      if (a === 'zoom-in' || a === 'zoom-out') { this.store(); this.zoom = clamp(this.zoom + (a === 'zoom-in' ? .1 : -.1), .4, 2); this.el.querySelector('#sbpe-z').textContent = Math.round(this.zoom * 100) + '%'; return this.mount(); }
      if (a === 'find-next') return this.find();
      if (a === 'replace-one') return this.replace(false);
      if (a === 'replace-all') return this.replace(true);
      if (a === 'side-x') { this.panel = ''; return this.side(); }
      if (a === 'banner-x') { S.docStale = false; return this.banner(''); }
    },
    change(e) {
      const t = e.target;
      if (t.id === 'sbpe-img' && t.files && t.files[0]) { readImage(t.files[0], 1400, url => { if (this.imgMode === 'logo') { S.header.logo = url; this.insert(`<img class="pp-logo-in" src="${url}" alt="Logo" style="height:22mm">`); } else this.insert(`<img src="${url}" alt="" style="max-width:100%;height:auto">`); }); t.value = ''; return; }
      if (t.dataset.cmdSel) { this.exec(t.dataset.cmdSel, t.value); return; }
      if (t.dataset.cmdCol) { this.exec(t.dataset.cmdCol, t.value); return; }
      if (t.dataset.edSel) {
        if (!t.value) return;
        this.restore();
        this.blocks().forEach(b => { if (t.dataset.edSel === 'line') b.style.lineHeight = t.value; else b.style.marginBottom = t.value + 'pt'; });
        t.value = ''; return this.changed();
      }
      if (t.dataset.st) {
        this.store();
        const st = S.doc.setup, k = t.dataset.st;
        st[k] = t.type === 'checkbox' ? t.checked : ['margin', 'fontSize', 'lineHeight'].includes(k) ? +t.value : t.value;
        if (k === 'margin') st.margin = clamp(st.margin || 15, 5, 40);
        if (k === 'font') st.fontSet = true;
        if (k === 'font' || k === 'urduFont') S.setup = Object.assign({}, S.setup || {}, { [k]: st[k] }, k === 'font' ? { fontSet: true } : {});
        S.doc.edited = true; this.mount(); keepLocal();
      }
    },
    input(e) {
      if (e.target.dataset && e.target.dataset.edTitle) { S.title = e.target.value; keepLocal(); return; }
      if (this.doc && this.doc.contains(e.target)) { S.doc.edited = true; clearTimeout(this.st); this.st = setTimeout(() => this.store(), 400); this.guides(); }
    },
    state() {
      if (!this.el) return;
      ['bold', 'italic', 'underline', 'justifyLeft', 'justifyCenter', 'justifyRight', 'justifyFull', 'insertUnorderedList', 'insertOrderedList'].forEach(c => {
        const b = this.el.querySelector(`[data-cmd="${c}"]`); if (b) { let on = false; try { on = document.queryCommandState(c); } catch (e) { /* ignore */ } b.classList.toggle('on', on); }
      });
    }
  };

  // ================================================================== print and PDF (the same pages as the editor's Pages view)
  // the zoom that fits a page into a box's width (phones), never above max
  function fitZoom(box, wmm, max) { const w = (box && box.clientWidth) || window.innerWidth; return Math.max(.3, Math.min(max, Math.floor((w - 46) / (wmm * MM) * 100) / 100)); }
  function finalPreview() {
    if (document.getElementById('sbpm-final-pv')) return sidePreview('sbpm-final-pv');
    const pv = document.getElementById('sbpm-final-pv'); if (!pv) return;
    const html = S.doc && S.doc.html ? S.doc.html : paperHtml();
    const res = paginate(html, (S.doc && S.doc.setup) || setup());
    pv.innerHTML = `<p class="sbpm-dim">${res.pages.length} page${res.pages.length > 1 ? 's' : ''} · ${paperTotal()} marks</p><div class="sbpm-pages" style="zoom:${fitZoom(pv, res.wmm, 1)};width:${res.wmm}mm">${pagesHtml(res)}</div>`;
    pv.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
  }
  function allowed() {
    const A = window.SBAccess;
    if (!A || !A.useQuestion) return Promise.resolve(true);
    const ctx = { cls: S.cls, subject: S.sid };
    return A.useQuestion('paper', 'paper:' + (S.id || S.localId), ctx).then(r => { if (r && r.allowed) return true; if (A.paywall) A.paywall('paper', ctx); return false; }, () => true);
  }
  async function printPaper(opts) {
    const v = validate(true);
    if (v.err.length) { toast('The paper is not complete: ' + v.err[0], 'warn'); if (!Editor.el) { S.step = Math.min(S.step, 6); paint(); } return; }
    if (!(await allowed())) return;
    if (!S.doc) Editor.rebuild(true);
    const st = S.doc.setup || setup();
    let res, pagesStr;
    if (opts.copies) { const out = copiesPages(opts.copies, opts.keys); res = out.res; pagesStr = out.html; }   // every version one after another, or their answer keys
    else {
      const html = opts.keyOnly ? keyHtml() : opts.key ? paperHtml({ key: true }) : (S.doc.html || paperHtml());
      res = paginate(html, st); S.doc.overflow = res.overflow; pagesStr = pagesHtml(res, 'print');
    }
    document.querySelectorAll('#sbpm-print,#sbpm-print-css').forEach(n => n.remove());
    const box = document.createElement('div'); box.id = 'sbpm-print';
    box.innerHTML = pagesStr;
    box.querySelectorAll('[contenteditable]').forEach(e => e.removeAttribute('contenteditable'));
    const css = document.createElement('style'); css.id = 'sbpm-print-css';
    css.textContent = `@page{size:${res.wmm}mm ${res.hmm}mm;margin:0}`;
    document.head.appendChild(css); document.body.appendChild(box); document.body.classList.add('sbpm-printing');
    const oldTitle = document.title;
    document.title = (S.title || autoTitle()) + (opts.copies ? ` — ${opts.copies.n} versions${opts.keys ? ' answer keys' : ''}` : '') + (opts.key || opts.keyOnly ? ' — answer key' : '');
    const done = () => { document.body.classList.remove('sbpm-printing'); document.documentElement.classList.remove('sbdl-viewing', 'sbdl-printing'); box.remove(); css.remove(); document.title = oldTitle; window.removeEventListener('afterprint', done); };
    if (window.SBHost && opts.pdf) {                                    // the Android app writes the PDF straight into Downloads (ui/web/PdfSave.kt)
      document.documentElement.classList.add('sbdl-viewing');
      window.SBPdfSaved = ok => { window.SBPdfSaved = null; toast(ok === false ? 'The PDF could not be saved.' : 'PDF saved in Downloads / SpaceBook.', ok === false ? 'warn' : 'ok'); done(); };
      setTimeout(() => { if (window.SBPdfSaved) { window.SBPdfSaved = null; done(); } }, 120000);
    } else if (window.SBHost) setTimeout(done, 60000);
    else window.addEventListener('afterprint', done);
    if (opts.pdf && !window.SBHost) toast('In the print window choose “Save as PDF” as the printer.', 'ok');
    if (S.status !== 'final' && !opts.key && !opts.keyOnly && !opts.copies) keepLocal();
    // the question pictures are loaded before the print window (and the app's PDF) takes the pages
    const waitImgs = Array.from(box.querySelectorAll('img')).filter(im => !im.complete).map(im => new Promise(ok => { im.addEventListener('load', ok, { once: true }); im.addEventListener('error', ok, { once: true }); }));
    if (document.fonts && document.fonts.ready) waitImgs.push(document.fonts.ready);   // the chosen Urdu and English fonts are in before the pages are taken
    Promise.race([Promise.all(waitImgs), new Promise(ok => setTimeout(ok, 15000))]).then(() => setTimeout(() => { try { window.print(); } catch (e) { done(); } }, 60));
  }

  // ================================================================== entry points
  async function render() {
    if (typeof state !== 'undefined') { try { state.page = 'papers'; state.activeView = 'papers'; } catch (e) { /* ignore */ } }
    if (typeof setActiveNav === 'function') setActiveNav('papers');
    const bar = document.getElementById('paperStatisticalHeader'); if (bar) bar.style.display = 'none';
    ['subpage-nav-bar'].forEach(id => { const el = document.getElementById(id); if (el) el.style.display = 'none'; });
    if (!shell()) return;
    if (!S.cls && !S.sections.length) { const st = restoreLocal(); if (st) S = Object.assign(fresh(), st); }
    if (!UI.screen) UI.screen = 'library';   // the first screen: the Model Paper Library (Continue my paper / Create a new paper on it)
    loadLibrary();
    root.innerHTML = '<div class="sbpm-load">Opening Paper Studio…</div>';
    await Promise.all([loadConfig(), loadIndex()]);
    if (S.cls) await ensureBank();
    paint();
    if (S.step === 7) finalPreview();
    try { if (window.SBHost && SBHost.onAction) SBHost.onAction('pageShown', ''); } catch (e) { /* the app's loading screen */ }
  }
  // a board pattern from the Board centre (js/sb_bise.js): that subject, Board Design, its template
  function preset(sid) {
    const cls = (String(sid).match(/^cls\d+/) || [])[0]; if (!cls) return false;
    const sub = ((data().subjects || {})[cls] || []).find(x => x.id === sid);
    S = Object.assign(fresh(), { cls, course: 'government', sid, sname: sub ? sub.name : sid, method: 'board', step: 3, maxStep: 3 });
    render().then(() => { const t = templatesFor(); if (t.fit[0]) { S.tplId = t.fit[0].id; paint(); } });
    return true;
  }
  window.addEventListener('resize', () => { clearTimeout(render.rz); render.rz = setTimeout(() => { if (document.getElementById('sbpm-pv') && S.step === 5) livePreview(); if (document.getElementById('sbpm-final-pv')) finalPreview(); }, 200); });
  window.renderPapersView = render;
  window.SBPaper = { open: render, preset, get state() { return S; }, validate, paperHtml, paginate, editor: Editor, types: () => TYPE_ORDER.slice(), bank: () => bank() };
})();
