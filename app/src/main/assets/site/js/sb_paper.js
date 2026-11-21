/* sb_paper.js — the Papers tab: a step-by-step paper maker (replaces the old blueprint / category builder).
 *
 *   1 Mode      Auto generate  |  User define
 *   2 Course    Government  |  Private (+ the series, e.g. Munawar, read from DATA.series and the `series` flag of a class's subjects)
 *   3 Class     one class (User define)  |  all or some classes (Auto)
 *   4 Subject   one subject (User define)  |  all or some subjects (Auto)
 *   5 Questions cards: MCQs, true/false, blanks, column matching, short, long, numericals, words, and for the language subjects grammar,
 *               applications, stories, essays, letters; a picked card asks for the number of questions (and marks, attempt)
 *   6 Details   User define: choose the questions of every card from the book (chapters collapsed, topics list, own questions);
 *               both: paper title, MCQ bubbles (inline, or a separate sheet in 2, 3 or 4 columns)
 *   7 Paper     the paper (never more than two pages: the type size is fitted) and the bubble sheet; print either, with or without the key
 * Questions are the books' own (content/testbank/clsN.json, made by tools/tests/build_test_bank.js).
 * Public: window.renderPapersView(), window.SBPaper = { open, preset, state }. */
(function () {
  'use strict';
  const BASE = 'content/testbank/';
  const STEPS = ['Mode', 'Course', 'Class', 'Subject', 'School', 'Questions', 'Details', 'Paper'];
  const LANG = /eng|urdu|pashto|pashtu|arab|nazira/i;
  // id, label, icon, default marks, direction line, group (A objective, B short, C long)
  const CARDS = [
    ['mcq', 'MCQs', '🔘', 1, 'Choose the correct option.', 'A'],
    ['tf', 'True / False', '✅', 1, 'Write True or False.', 'A'],
    ['fill', 'Blanks', '✏️', 1, 'Fill in the blanks.', 'A'],
    ['match', 'Column matching', '🔗', 1, 'Match the words of Column A with Column B.', 'A'],
    ['words', 'Words (meaning, similar, opposite, use, spelling)', '🔤', 1, 'Write as asked.', 'B', true],
    ['trans', 'Translation (sentences, paragraphs)', '🌐', 3, 'Translate the following.', 'B', true],
    ['short', 'Short questions', '💬', 3, 'Answer the following questions briefly.', 'B'],
    ['num', 'Numericals', '🧮', 2, 'Solve the following.', 'B'],
    ['grammar', 'Grammar', '📐', 2, 'Do as asked.', 'B', true],
    ['task', 'Activities', '🧩', 2, 'Do the following activities.', 'C'],
    ['long', 'Long questions', '📝', 6, 'Answer the following questions in detail.', 'C'],
    ['app', 'Applications', '📨', 6, 'Write an application.', 'C', true],
    ['story', 'Stories', '📖', 6, 'Write a story.', 'C', true],
    ['essay', 'Essays', '📃', 8, 'Write an essay.', 'C', true],
    ['letter', 'Letters', '✉️', 6, 'Write a letter.', 'C', true]
  ];
  const CARD = Object.fromEntries(CARDS.map(c => [c[0], c]));
  const S = {
    step: 0, mode: '', course: '', series: '', classes: [], subjects: [], counts: {}, picks: {}, custom: {},
    school: '', logo: '', transTo: 'ur', transOwn: '', printMode: 'one', totalMarks: 0, topics: {}, bubble: 'sheet', cols: 2, perRow: 1, board: '', exam: '', date: '', time: '', seed: 1, view: 0, key: false, paper: null, busy: false, msg: '', preset: null
  };
  const SHARDS = {};
  let INDEX = null;
  let modal = null;

  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fmt = t => { try { return window.MATH6_READER ? window.MATH6_READER.inline(String(t == null ? '' : t), false) : esc(t); } catch (e) { return esc(t); } };
  const ARABIC = /[؀-ۿ]/g, LATIN = /[A-Za-z]/g;
  const dirOf = t => { const s = String(t || '').replace(/\$[^$]*\$/g, ' '); return (s.match(ARABIC) || []).length > (s.match(LATIN) || []).length ? 'rtl' : 'ltr'; };
  const data = () => (typeof DATA !== 'undefined' && DATA) ? DATA : { subjects: {}, classes: [], series: {} };
  const clsNum = id => +String(id).replace('cls', '');
  const clsName = id => { const c = (data().classes || []).find(x => x.id === id); return c ? c.name : 'Class ' + clsNum(id); };
  const subjectsOf = cls => {
    const all = (data().subjects || {})[cls] || [];
    return S.course === 'private' ? all.filter(s => s.series === S.series) : all.filter(s => !s.series);
  };
  const seriesList = () => Object.keys(data().series || {}).map(id => ({ id, name: (data().series[id] || {}).name || id }));
  const pairKey = p => p.cls + '|' + p.sid;
  const isLang = sid => LANG.test(sid);
  const rnd = seed => { let s = (seed >>> 0) || 1; return () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; }; };
  const toast = m => { S.msg = m; const el = document.getElementById('sbp-msg'); if (el) { el.textContent = m; el.classList.toggle('on', !!m); } };

  // ------------------------------------------------------------------ data
  async function getJson(url) { const r = await fetch(url); if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); }
  function loadIndex() { return INDEX ? Promise.resolve(INDEX) : getJson(BASE + 'index.json').then(j => (INDEX = j)); }
  function loadClass(cls) {
    const n = clsNum(cls);
    if (SHARDS[n]) return Promise.resolve(SHARDS[n]);
    return loadIndex().then(ix => ix.classes && ix.classes[n] ? getJson(BASE + ix.classes[n].file) : { subjects: {}, items: [] })
      .catch(() => ({ subjects: {}, items: [] })).then(j => {
        j.items = (j.items || []).map((it, k) => { it._k = k; it._card = classify(it, isLang(it.s)); return it; });
        return (SHARDS[n] = j);
      });
  }
  // which card an item of the bank belongs to
  function classify(it, lang) {
    const t = (it.h || '') + ' ' + String(it.q || '').slice(0, 60);
    if (lang && ['short', 'long', 'task', 'lang'].includes(it.y)) {
      if (/application|درخواست|درخواست/i.test(t)) return 'app';
      if (/stor(y|ies)|کہانی|کهاني|کیسہ/i.test(t)) return 'story';
      if (/essay|مضمون|مقاله/i.test(t)) return 'essay';
      if (/letter|\bخط\b|ليک/i.test(t)) return 'letter';
      if (/grammar|tense|voice|narrat|speech|punctuation|قواعد|ګرامر/i.test(t)) return 'grammar';
    }
    if (it.y === 'lang') return 'words';
    return it.y;
  }
  const usable = it => it && it.q != null && String(it.q).trim() && (it.y !== 'mcq' || (Array.isArray(it.o) && it.o.length >= 2 && Number.isInteger(it.a)));
  const poolOf = (p, card) => {
    const sh = SHARDS[clsNum(p.cls)]; if (!sh) return [];
    if (card === 'trans') return sh.items.filter(it => it.s === p.sid && usable(it) && it.y !== 'mcq' && it.y !== 'tf' && String(it.q).length >= 50 && String(it.q).length <= 600);   // the book's sentences and paragraphs
    return sh.items.filter(it => it.s === p.sid && usable(it) && (card === 'match' ? synOf(it) : it._card === card));
  };
  const synOf = it => it.y === 'lang' && /^Synonyms?:/i.test(String(it.a || '')) && String(it.a).replace(/^Synonyms?:\s*/i, '').split(/[,·]/)[0].trim();
  const WRITE = ['app', 'story', 'essay', 'letter'];
  const TLANG = { en: 'English', ur: 'Urdu', ps: 'Pashto', ar: 'Arabic' };
  const available = (card) => {
    if (WRITE.includes(card) || card === 'trans') return 20;
    const ps = pairs(); if (!ps.length) return 0;
    return Math.max.apply(null, ps.map(p => poolOf(p, card).length));   // a subject without this kind simply gets no such section
  };
  function pairs() {
    const out = [];
    S.classes.forEach(cls => subjectsOf(cls).forEach(s => { if (S.subjects.includes(cls + '|' + s.id)) out.push({ cls, sid: s.id, name: s.name || s.id }); }));
    return out;
  }
  const chosenCards = () => CARDS.filter(c => S.counts[c[0]] && S.counts[c[0]].on);
  const visibleCards = () => CARDS.filter(c => !c[6] || pairs().some(p => isLang(p.sid)) || (S.step < 5 && true));

  // ------------------------------------------------------------------ choosing questions for a paper
  function pickAuto(pool, n, r) {
    const byU = {};
    pool.forEach(it => { (byU[it.u] = byU[it.u] || []).push(it); });
    const groups = Object.keys(byU).map(u => byU[u]);
    groups.forEach(g => g.sort(() => r() - .5));
    groups.sort(() => r() - .5);
    const out = []; let i = 0;
    while (out.length < n && groups.some(g => g.length)) { const g = groups[i++ % groups.length]; if (g.length) out.push(g.shift()); }
    return out.sort((a, b) => a._k - b._k);
  }
  function buildMatch(pool, n, r) {
    const rows = pickAuto(pool, n, r).map(it => ({ l: it.q, r: synOf(it) }));
    const right = rows.map(x => x.r).sort(() => r() - .5);
    return { rows, right };
  }
  function build(p, seed) {
    const r = rnd(seed * 7919 + clsNum(p.cls) * 31 + p.sid.length);
    const sections = [];
    chosenCards().forEach(c => {
      const id = c[0], cfg = S.counts[id], n = Math.max(1, +cfg.n || 1);
      let items;
      if (WRITE.includes(id)) { const topic = (S.topics[id] || '').trim(), base = c[4]; items = Array.from({ length: n }, (_, k) => ({ q: base + (topic ? ' ' + topic : ''), y: id, i: 'w' + k, _k: k })); sections.push({ id, card: c, items, marks: +cfg.marks || c[3], attempt: Math.min(items.length, +cfg.attempt || items.length) }); return; }
      if (id === 'match') { const m = buildMatch(poolOf(p, id), n, r); if (!m.rows.length) return; sections.push({ id, card: c, match: m, marks: +cfg.marks || 1, attempt: m.rows.length }); return; }
      if (S.mode === 'user') {
        const ids = (S.picks[pairKey(p)] || {})[id] || [], cu = (S.custom[pairKey(p)] || {})[id] || [];
        const pool = poolOf(p, id);
        items = pool.filter(it => ids.includes(String(it.i || it._k))).concat(cu.filter(x => ids.includes(x.i)));
      } else items = pickAuto(poolOf(p, id), n, r);
      if (id === 'trans') { const own = S.transOwn.split(/\n+/).map(x => x.trim()).filter(Boolean).map((q, k) => ({ q, y: 'trans', i: 't' + k, _k: k })); items = own.concat(items).slice(0, Math.max(n, own.length)); }
      if (!items.length) return;
      sections.push({ id, card: c, items, dir: id === 'trans' ? 'Translate the following into ' + TLANG[S.transTo] + '.' : '', marks: +cfg.marks || c[3], attempt: Math.min(items.length, +cfg.attempt || items.length) });
    });
    const total = sections.reduce((t, s) => t + s.attempt * s.marks, 0);
    return { pair: p, sections, total };
  }

  // ------------------------------------------------------------------ the paper
  const letter = i => String.fromCharCode(65 + i);
  const toRoman = n => ['', 'i', 'ii', 'iii', 'iv', 'v', 'vi', 'vii', 'viii', 'ix', 'x', 'xi', 'xii', 'xiii', 'xiv', 'xv', 'xvi', 'xvii', 'xviii', 'xix', 'xx'][n] || n;
  function boardName(p) {
    if (S.board) return S.board;
    if (S.course === 'private') return ((data().series[S.series] || {}).name || 'Private') + ' · Examination';
    return 'KHYBER PAKHTUNKHWA · BOARD OF INTERMEDIATE & SECONDARY EDUCATION';
  }
  function sheetHtml(paper, withKey, only) {
    const p = paper.pair, mcq = paper.sections.find(s => s.id === 'mcq');
    const bub = S.bubble === 'inline';
    let q = 0, html = '';
    const roll = '<span class="sbp-roll">' + '<i></i>'.repeat(6) + '</span>';
    html += `<header class="sbp-hd">${S.logo ? '<img class="sbp-logo" src="' + S.logo + '" alt="">' : ''}<div class="sbp-hd-t"><b>${esc(boardName(p))}</b><span>${esc(S.exam || (S.course === 'private' ? 'MODEL PAPER' : 'ANNUAL EXAMINATION'))}</span></div>
      <div class="sbp-hd-g"><span>Subject: <b>${esc(p.name)}</b></span><span>Class: <b>${esc(clsName(p.cls))}</b></span><span>Time: <b>${esc(S.time || estTime(paper))}</b></span><span>Marks: <b>${paper.total}</b></span><span>Date: <b>${esc(S.date || '____ / ____ / ______')}</b></span><span>Roll No. ${roll}</span></div></header>`;
    const grp = { A: 'Section A · Objective', B: 'Section B · Short answers', C: 'Section C · Detailed answers' };
    let last = '';
    paper.sections.forEach((sec, si) => {
      if (only && !only(sec)) return;
      const c = sec.card; q = si + 1;
      if (c[5] !== last && paper.sections.some(x => x.card[5] !== c[5])) { html += `<div class="sbp-sec">${grp[c[5]]}</div>`; last = c[5]; }
      const att = sec.items && sec.attempt < sec.items.length ? ` Attempt any ${sec.attempt}.` : '';
      html += `<section class="sbp-q"><div class="sbp-qh"><b>Q.${q}</b> ${esc(sec.dir || c[4])}${att}<span class="sbp-mk">${sec.attempt * sec.marks}</span></div>`;
      if (sec.match) {
        html += '<div class="sbp-match"><div>' + sec.match.rows.map((x, i) => `<p dir="${dirOf(x.l)}">${i + 1}. ${fmt(x.l)}</p>`).join('') + '</div><div>' +
          sec.match.right.map((x, i) => `<p dir="${dirOf(x)}">${letter(i)}. ${fmt(x)}</p>`).join('') + '</div></div>' +
          (withKey ? '<p class="sbp-key">' + sec.match.rows.map((x, i) => (i + 1) + '→' + letter(sec.match.right.indexOf(x.r))).join('  ') + '</p>' : '');
      } else if (sec.id === 'mcq') {
        html += `<ol class="sbp-mcq" style="--pr:1">` + sec.items.map((it, i) => {
          const o = it.o || [];
          return `<li dir="${dirOf(it.q)}"><div class="sbp-mq">${fmt(it.q)}</div><div class="sbp-mo">` + o.map((x, k) =>
            `<span dir="${dirOf(x)}">${bub ? '<i class="sbp-b"></i>' : ''}(${letter(k)}) ${fmt(x)}</span>`).join('') + '</div>' +
            (withKey ? `<b class="sbp-key">${letter(it.a)}</b>` : '') + '</li>';
        }).join('') + '</ol>';
      } else {
        const cols = ['tf', 'fill', 'words', 'grammar'].includes(sec.id) ? 2 : 1;
        html += `<ol class="sbp-list" style="--c:${cols}" type="${cols > 1 ? '1' : 'i'}">` + sec.items.map(it => {
          let key = '';
          if (withKey) key = `<div class="sbp-key">${it.y === 'tf' ? (it.a === 1 ? 'True' : 'False') : fmt(String(it.a == null ? '' : it.a).slice(0, 400))}</div>`;
          return `<li dir="${dirOf(it.q)}">${fmt(it.q)}${key}</li>`;
        }).join('') + '</ol>';
      }
      html += '</section>';
    });
    return html;
  }
  const estTime = paper => { const m = paper.sections.reduce((t, s) => t + s.attempt * s.marks, 0); return Math.max(20, Math.round(m * 1.5 / 5) * 5) + ' min'; };
  function bubbleHtml(paper) {
    const mcq = paper.sections.find(s => s.id === 'mcq'); if (!mcq) return '';
    const n = mcq.items.length, cols = S.cols, per = Math.ceil(n / cols);
    let h = `<div class="sbp-bs"><header class="sbp-hd">${S.logo ? '<img class="sbp-logo" src="' + S.logo + '" alt="">' : ''}<div class="sbp-hd-t"><b>${esc(boardName(paper.pair))}</b><span>MCQs RESPONSE SHEET</span></div>
      <div class="sbp-hd-g"><span>Name: ____________________</span><span>Subject: <b>${esc(paper.pair.name)}</b></span><span>Class: <b>${esc(clsName(paper.pair.cls))}</b></span><span>Roll No. <span class="sbp-roll">${'<i></i>'.repeat(6)}</span></span></div></header>
      <p class="sbp-note">Fill the bubbles with a black ball pen only. One bubble for each question.</p><div class="sbp-bs-g" style="--c:${cols}">`;
    for (let c = 0; c < cols; c++) {
      h += '<div class="sbp-bs-c">';
      for (let i = c * per; i < Math.min(n, (c + 1) * per); i++) h += `<div class="sbp-bs-r"><b>${i + 1}</b>${[0, 1, 2, 3].map(k => `<span class="sbp-bb">${letter(k)}</span>`).join('')}</div>`;
      h += '</div>';
    }
    return h + '</div></div>';
  }
  // type size that keeps the paper on two pages
  function fit(root) {
    const probe = document.createElement('div'); probe.style.cssText = 'position:absolute;visibility:hidden;height:272mm;width:1px'; document.body.appendChild(probe);
    const page = probe.getBoundingClientRect().height; probe.remove();
    let fs = 11.5; root.style.setProperty('--fs', fs + 'pt');
    while (fs > 7 && root.scrollHeight > page * 2 - 6) { fs -= .5; root.style.setProperty('--fs', fs + 'pt'); }
    const pages = Math.max(1, Math.ceil(root.scrollHeight / page - .02));
    return { fs, pages, over: root.scrollHeight > page * 2 };
  }
  function paintPaper() {
    const host = document.getElementById('sbp-sheet'); if (!host || !S.paper) return;
    const pap = S.paper[S.view]; if (!pap) return;
    host.innerHTML = sheetHtml(pap, S.key);
    const f = fit(host); host.dataset.fs = f.fs;
    const info = document.getElementById('sbp-fit');
    if (info) info.innerHTML = f.over ? '⚠️ Too many questions for two pages. Go back and lower a number.' : `${f.pages} page${f.pages > 1 ? 's' : ''} · ${f.fs}pt · ${pap.total} marks`;
    const bs = document.getElementById('sbp-bsheet'); if (bs) bs.innerHTML = S.bubble === 'sheet' ? bubbleHtml(pap) : '';
  }
  function printNow(what) {
    const pap = S.paper && S.paper[S.view]; if (!pap) return;
    const fs = (document.getElementById('sbp-sheet') || {}).dataset.fs || 10;
    const old = document.getElementById('sbp-print'); if (old) old.remove();
    const d = document.createElement('div'); d.id = 'sbp-print';
    const mk = (cls, inner) => `<div class="${cls}" style="--fs:${fs}pt">${inner}</div>`;
    const key = what === 'key', isM = x => x.id === 'mcq', notM = x => x.id !== 'mcq';
    const hasM = pap.sections.some(isM), bub = S.bubble !== 'none' && hasM;
    if (what === 'sheet') d.innerHTML += mk('sbp-sheet sbp-pp sbp-pb', bubbleHtml(pap));
    else if (!hasM || S.printMode === 'one') d.innerHTML += mk('sbp-sheet sbp-pp', sheetHtml(pap, key)) + (what === 'both' && S.bubble === 'sheet' ? mk('sbp-sheet sbp-pp sbp-pb', bubbleHtml(pap)) : '');
    else if (S.printMode === 'mcqbub') {
      d.innerHTML += mk('sbp-sheet sbp-pp', sheetHtml(pap, key, isM) + (bub ? bubbleHtml(pap) : ''));
      if (pap.sections.some(notM)) d.innerHTML += mk('sbp-sheet sbp-pp sbp-pb', sheetHtml(pap, key, notM));
    } else {
      d.innerHTML += mk('sbp-sheet sbp-pp', sheetHtml(pap, key, isM));
      if (bub) d.innerHTML += mk('sbp-sheet sbp-pp sbp-pb', bubbleHtml(pap));
      if (pap.sections.some(notM)) d.innerHTML += mk('sbp-sheet sbp-pp sbp-pb', sheetHtml(pap, key, notM));
    }
    document.body.appendChild(d); document.body.classList.add('sbp-printing');
    const done = () => { document.body.classList.remove('sbp-printing'); d.remove(); window.removeEventListener('afterprint', done); };
    window.addEventListener('afterprint', done);
    try { window.print(); } catch (e) { done(); }
  }

  const SAVE_KEY = () => 'sbp:saved:v1:' + ((window.SpaceBookAuth && window.SpaceBookAuth.user && window.SpaceBookAuth.user.id) || 'guest');
  const savedList = () => { try { return JSON.parse(localStorage.getItem(SAVE_KEY()) || '[]'); } catch (e) { return []; } };
  const savedWrite = l => { try { localStorage.setItem(SAVE_KEY(), JSON.stringify(l)); return true; } catch (e) { return false; } };
  const SNAP = ['mode', 'course', 'series', 'classes', 'subjects', 'counts', 'picks', 'custom', 'topics', 'school', 'logo', 'totalMarks', 'board', 'exam', 'date', 'time', 'bubble', 'cols', 'perRow', 'printMode', 'transTo', 'transOwn', 'seed'];
  function savePaper() {
    if (!S.paper || !S.paper.length) return;
    const snap = {}; SNAP.forEach(k => { snap[k] = S[k]; }); snap.paper = S.paper;
    const rec = { id: 'p' + Date.now(), saved: new Date().toISOString(), school: S.school || S.board || '', exam: S.exam || '', date: S.date || '',
      classes: [...new Set(S.paper.map(x => clsName(x.pair.cls)))], subjects: [...new Set(S.paper.map(x => x.pair.name))], snap };
    const l = savedList(); l.unshift(rec);
    if (!savedWrite(l.slice(0, 40))) { toast('The paper could not be saved: the storage of this device is full.'); return; }
    toast('Saved. Open it later from “My saved papers”.');
  }
  let savedModal = null;
  function openSaved() {
    if (savedModal) savedModal.remove();
    savedModal = document.createElement('div'); savedModal.className = 'sbp-modal';
    const F = { school: '', exam: '', cls: '', subj: '', q: '' };
    const draw = () => {
      const all = savedList(), has = (v, f) => !f || String(v || '').toLowerCase().includes(f.toLowerCase());
      const rows = all.filter(r => has(r.school, F.school) && has(r.exam, F.exam) && (!F.cls || r.classes.includes(F.cls)) && has(r.subjects.join(' '), F.subj) && has([r.school, r.exam, r.date, r.classes.join(' '), r.subjects.join(' ')].join(' '), F.q));
      const classes = [...new Set(all.flatMap(r => r.classes))];
      savedModal.innerHTML = `<div class="sbp-mbox" role="dialog" aria-modal="true"><div class="sbp-mh"><div><b>📁 My saved papers</b><small>Only you can see these, on this device</small></div><span class="sbp-cnt">${rows.length} / ${all.length}</span><button class="sbp-x" data-s="close" aria-label="Close">✕</button></div>
        <div class="sbp-mb"><div class="sbp-form"><label>Search<input data-sf="q" value="${esc(F.q)}" placeholder="anything"></label><label>School<input data-sf="school" value="${esc(F.school)}"></label><label>Exam name<input data-sf="exam" value="${esc(F.exam)}"></label><label>Subject<input data-sf="subj" value="${esc(F.subj)}"></label>
        <label>Class<select data-sf="cls"><option value="">All classes</option>${classes.map(c => `<option ${F.cls === c ? 'selected' : ''}>${esc(c)}</option>`).join('')}</select></label></div>
        ${rows.map(r => `<div class="sbp-sv"><div><b>${esc(r.school || 'No school name')}</b> · ${esc(r.exam || 'No exam name')} · ${esc(r.date || new Date(r.saved).toLocaleDateString())}<br><small>${esc(r.classes.join(', '))} · ${esc(r.subjects.join(', '))}</small></div><div><button class="sbp-btn" data-s="open" data-id="${r.id}">Open</button> <button class="sbp-btn ghost" data-s="del" data-id="${r.id}">Delete</button></div></div>`).join('') || '<p class="sbp-dim">No saved paper matches.</p>'}</div></div>`;
    };
    draw(); document.body.appendChild(savedModal);
    savedModal.addEventListener('input', e => { const k = e.target.dataset && e.target.dataset.sf; if (!k) return; F[k] = e.target.value; const pos = e.target.selectionStart; draw(); const el = savedModal.querySelector('[data-sf="' + k + '"]'); if (el) { el.focus(); try { el.setSelectionRange(pos, pos); } catch (x) { /* select has no caret */ } } });
    savedModal.addEventListener('change', e => { const k = e.target.dataset && e.target.dataset.sf; if (k === 'cls') { F.cls = e.target.value; draw(); } });
    savedModal.addEventListener('click', e => {
      const b = e.target.closest('[data-s]'); if (!b) { if (e.target === savedModal) { savedModal.remove(); savedModal = null; } return; }
      if (b.dataset.s === 'close') { savedModal.remove(); savedModal = null; return; }
      if (b.dataset.s === 'del') { savedWrite(savedList().filter(r => r.id !== b.dataset.id)); draw(); return; }
      if (b.dataset.s === 'open') { const r = savedList().find(x => x.id === b.dataset.id); if (!r) return; SNAP.forEach(k => { if (r.snap[k] !== undefined) S[k] = r.snap[k]; }); S.paper = r.snap.paper; S.view = 0; S.key = false; savedModal.remove(); savedModal = null; S.step = 7; render(); }
    });
  }
  // ------------------------------------------------------------------ the page
  const host = () => document.getElementById('dashboard-body');
  function bar() {
    const el = document.getElementById('paperStatisticalHeader'); if (!el) return;
    el.style.display = 'block'; el.className = 'paper-statistical-header sbp-bar';
    el.innerHTML = '<ol class="sbp-steps">' + STEPS.map((t, i) => `<li class="${i < S.step ? 'done' : i === S.step ? 'now' : ''}"><button type="button" data-go="${i}" ${i > S.step ? 'disabled' : ''}><i>${i < S.step ? '✓' : i + 1}</i><span>${t}</span></button></li>`).join('') + '</ol>';
  }
  function paint() {
    const h = host(); if (!h) return;
    bar();
    const body = [modeHtml, courseHtml, classHtml, subjectHtml, schoolHtml, cardsHtml, detailsHtml, paperHtml][S.step]();
    h.innerHTML = `<div class="sbp"><div class="sbp-msg ${S.msg ? 'on' : ''}" id="sbp-msg">${esc(S.msg)}</div>${body}</div>`;
    if (S.step === 7) paintPaper();
  }
  const nav = (ok, nextLabel) => `<div class="sbp-nav">${S.step > 0 ? '<button class="sbp-btn ghost" data-act="back">← Back</button>' : '<span></span>'}<button class="sbp-btn" data-act="next" ${ok ? '' : 'disabled'}>${nextLabel || 'Next →'}</button></div>`;
  const opt = (on, attrs, ico, title, sub) => `<button type="button" class="sbp-opt ${on ? 'on' : ''}" ${attrs}><span class="sbp-ico">${ico}</span><b>${title}</b>${sub ? `<small>${sub}</small>` : ''}</button>`;
  const modeHtml = () => `<h2>How do you want to make the paper?</h2><div class="sbp-grid g2">${
    opt(S.mode === 'auto', 'data-mode="auto"', '⚡', 'Auto generate Paper', 'Pick the classes, subjects and kinds of questions; SpaceBook sets a ready paper.') +
    opt(S.mode === 'user', 'data-mode="user"', '🛠️', 'User Define', 'You choose each question from the book, or type your own.')}</div><p><button type="button" class="sbp-btn ghost" data-act="saved">📁 My saved papers (${savedList().length})</button></p>${nav(!!S.mode)}`;
  const courseHtml = () => {
    const sl = seriesList();
    return `<h2>Select course</h2><div class="sbp-grid g2">${opt(S.course === 'gov', 'data-course="gov"', '🏛️', 'Government', 'Khyber Pakhtunkhwa Textbook Board books') +
      opt(S.course === 'private', 'data-course="private"', '🏫', 'Private', sl.length ? 'Choose the series below' : 'Private series are not in this version yet')}</div>` +
      (S.course === 'private' ? `<h3>Series</h3><div class="sbp-chips">${sl.map(x => `<button class="sbp-chip ${S.series === x.id ? 'on' : ''}" data-series="${esc(x.id)}">${esc(x.name)}</button>`).join('') || '<p class="sbp-dim">No private series available.</p>'}</div>` : '') +
      nav(S.course === 'gov' || (S.course === 'private' && S.series));
  };
  const classIds = () => Object.keys(data().subjects || {}).filter(c => subjectsOf(c).length).sort((a, b) => clsNum(a) - clsNum(b));
  const classHtml = () => {
    const ids = classIds(), multi = S.mode === 'auto';
    return `<h2>Select ${multi ? 'classes' : 'a class'}</h2>${multi ? `<div class="sbp-tools"><button class="sbp-chip" data-all="class">Select all</button><button class="sbp-chip" data-none="class">Clear</button></div>` : ''}
      <div class="sbp-chips big">${ids.map(c => `<button class="sbp-chip ${S.classes.includes(c) ? 'on' : ''}" data-cls="${c}">${esc(clsName(c))}<small>${subjectsOf(c).length} subjects</small></button>`).join('') || '<p class="sbp-dim">No class has books for this choice.</p>'}</div>${nav(S.classes.length > 0)}`;
  };
  const subjectHtml = () => {
    const multi = S.mode === 'auto';
    return `<h2>Select ${multi ? 'subjects' : 'a subject'}</h2>${multi ? `<div class="sbp-tools"><button class="sbp-chip" data-all="subj">Select all</button><button class="sbp-chip" data-none="subj">Clear</button></div>` : ''}` +
      S.classes.map(c => `<h3>${esc(clsName(c))}</h3><div class="sbp-chips">${subjectsOf(c).map(s => { const k = c + '|' + s.id; return `<button class="sbp-chip ${S.subjects.includes(k) ? 'on' : ''}" data-subj="${esc(k)}">${esc(s.emoji || '')} ${esc(s.name || s.id)}</button>`; }).join('')}</div>`).join('') +
      nav(S.subjects.length > 0);
  };
  const schoolHtml = () => '<h2>Your school</h2><p class="sbp-dim">The name and logo go on the paper and the bubble sheet; the total marks stop you from adding more questions than the paper can carry.</p><div class="sbp-form">' +
    '<label>School name<input data-t="school" value="' + esc(S.school) + '" placeholder="e.g. Government High School Peshawar"></label>' +
    '<label>Total marks<input type="number" min="1" data-t="totalMarks" value="' + (S.totalMarks || '') + '" placeholder="e.g. 75"></label>' +
    '<label>Logo<input type="file" accept="image/*" data-logo="1"></label></div>' +
    (S.logo ? '<p><img src="' + S.logo + '" alt="logo" style="max-height:70px"> <button type="button" class="sbp-chip" data-act="nologo">Remove logo</button></p>' : '') +
    nav(!!(S.school.trim() && +S.totalMarks > 0));
  const totalMarks = () => chosenCards().reduce((t, c) => { const g = S.counts[c[0]]; return t + (+g.attempt || +g.n || 0) * (+g.marks || 0); }, 0);
  const cardsHtml = () => {
    if (S.busy) return '<p class="sbp-dim sbp-load">Loading the question bank…</p>';
    const lang = pairs().some(p => isLang(p.sid));
    const ps0 = pairs(), banner = ps0.length === 1 && window.SBBise && SBBise.paperBanner ? SBBise.paperBanner(ps0[0].sid) : '';
    if (ps0.length === 1 && window.SBBise && SBBise.ready && !SBBise.data()) SBBise.ready().then(() => { if (S.step === 5) paint(); }).catch(() => {});
    return `<h2>What goes in the paper?</h2>${banner}<p class="sbp-dim">Tap a card to add it, then set the number of questions. The number shown is how many the books have for your choice.</p><div class="sbp-grid cards">${
      CARDS.filter(c => !c[6] || lang).map(c => {
        const id = c[0], g = S.counts[id], av = available(id), on = g && g.on;
        return `<div class="sbp-card ${on ? 'on' : ''} ${av ? '' : 'off'}"><button type="button" class="sbp-cardtop" data-card="${id}" ${av ? '' : 'disabled'}><span class="sbp-ico">${c[2]}</span><b>${esc(c[1])}</b><small>${id === 'trans' ? 'from the books or type your own' : WRITE.includes(id) ? 'default wording; you add the topic' : av ? (pairs().length > 1 ? 'up to ' : '') + av + ' in the books' : 'none in the books'}</small></button>${on ? `<div class="sbp-fields">
          <label>Questions<input type="number" min="1" max="${Math.max(1, av)}" value="${g.n}" data-f="n" data-id="${id}"></label>
          <label>Marks each<input type="number" min="0.5" step="0.5" value="${g.marks}" data-f="marks" data-id="${id}"></label>
          ${id === 'match' ? '' : `<label>Attempt<input type="number" min="1" max="${g.n}" value="${g.attempt || g.n}" data-f="attempt" data-id="${id}"></label>`}</div>` : ''}</div>`;
      }).join('')}</div><div class="sbp-sum">${chosenCards().length} kinds · ${totalMarks()} / ${S.totalMarks} marks</div><div class="sbp-over" id="sbp-over" style="color:#b91c1c;font-weight:700">${totalMarks() > S.totalMarks ? 'More than the total marks: reduce the questions or marks.' : ''}</div>${nav(chosenCards().length > 0 && totalMarks() <= S.totalMarks)}`;
  };
  const detailsHtml = () => {
    const ps = pairs();
    let h = '<h2>Details</h2>';
    if (S.mode === 'user') {
      h += '<h3>Choose the questions</h3>' + ps.map(p => `<div class="sbp-pick"><b>${esc(p.name)} · ${esc(clsName(p.cls))}</b><div class="sbp-chips">` + chosenCards().filter(c => c[0] !== 'match' && !WRITE.includes(c[0])).map(c => {
        const have = ((S.picks[pairKey(p)] || {})[c[0]] || []).length, need = S.counts[c[0]].n;
        return `<button class="sbp-chip ${have >= need ? 'on' : ''}" data-pick="${esc(pairKey(p))}" data-kind="${c[0]}">${c[2]} ${esc(c[1].split(' (')[0])} <small>${have} / ${need}</small></button>`;
      }).join('') + '</div></div>').join('');
    } else h += '<p class="sbp-dim">Questions are chosen from every chapter of the book, a little from each. Press “Make another” on the paper for a new set.</p>';
    if (chosenCards().some(c => c[0] === 'trans')) h += '<h3>Translation</h3><p class="sbp-dim">Translate into which language?</p><div class="sbp-chips">' + Object.keys(TLANG).map(k => `<button class="sbp-chip ${S.transTo === k ? 'on' : ''}" data-tto="${k}">${TLANG[k]}</button>`).join('') + '</div><div class="sbp-form"><label>Your own sentences or paragraph (one per line; they come first)<textarea rows="3" data-transown="1" placeholder="Type or paste the text to translate">' + esc(S.transOwn) + '</textarea></label></div>' + (S.mode === 'user' ? '<p class="sbp-dim">To take sentences or a paragraph from the book, use the Translation button above.</p>' : '<p class="sbp-dim">The rest are taken from the books’ sentences and paragraphs.</p>');
    const wr = chosenCards().filter(c => WRITE.includes(c[0]));
    if (wr.length) h += '<h3>Writing tasks</h3><p class="sbp-dim">Each task starts with its own wording (for example “Write an essay.”). Add the topic after it if you like.</p><div class="sbp-form">' + wr.map(c => '<label>' + esc(c[4]) + ' <input data-topic="' + c[0] + '" value="' + esc(S.topics[c[0]] || '') + '" placeholder="topic, e.g. on Honesty"></label>').join('') + '</div>';
    const hasMcq = chosenCards().some(c => c[0] === 'mcq');
    h += `<h3>Paper heading</h3><div class="sbp-form"><label>Board / school<input data-t="board" value="${esc(S.board)}" placeholder="${esc(boardName(ps[0] || {}))}"></label>
      <label>Examination<input data-t="exam" value="${esc(S.exam)}" placeholder="ANNUAL EXAMINATION 2026"></label>
      <label>Date<input data-t="date" value="${esc(S.date)}" placeholder="__ / __ / ____"></label><label>Time<input data-t="time" value="${esc(S.time)}" placeholder="auto"></label></div>`;
    if (hasMcq) h += `<h3>MCQ bubbles</h3><div class="sbp-chips">
      <button class="sbp-chip ${S.bubble === 'sheet' ? 'on' : ''}" data-bubble="sheet">Separate bubble sheet</button><button class="sbp-chip ${S.bubble === 'inline' ? 'on' : ''}" data-bubble="inline">Bubbles beside options</button><button class="sbp-chip ${S.bubble === 'none' ? 'on' : ''}" data-bubble="none">No bubbles</button></div>` +
      (S.bubble === 'sheet' ? `<p class="sbp-dim">Columns on the sheet</p><div class="sbp-chips">${[1, 2, 3, 4].map(n => `<button class="sbp-chip ${S.cols === n ? 'on' : ''}" data-cols="${n}">${n}</button>`).join('')}</div>` : '') +
      '';
    const missing = S.mode === 'user' && ps.some(p => chosenCards().some(c => c[0] !== 'match' && !WRITE.includes(c[0]) && !((S.picks[pairKey(p)] || {})[c[0]] || []).length));
    return h + (missing ? '<p class="sbp-dim">Choose at least one question for every card.</p>' : '') + nav(!missing, 'Make the paper →');
  };
  const pmHtml = () => {
    if (!S.paper || !S.paper[S.view] || !S.paper[S.view].sections.some(x => x.id === 'mcq')) return '';
    const o = [['one', 'One paper (MCQs with the other questions)'], ['mcqbub', 'MCQs + bubble sheet together, other questions separate'], ['split', 'MCQs, bubble sheet and other questions all separate']];
    return '<div class="sbp-pm"><b>Print as:</b> ' + o.map(x => `<button type="button" class="sbp-chip ${S.printMode === x[0] ? 'on' : ''}" data-pm="${x[0]}">${x[1]}</button>`).join('') + '</div>';
  };
  const paperHtml = () => {
    if (!S.paper) return '<p class="sbp-dim sbp-load">Making the paper…</p>';
    const tabs = S.paper.length > 1 ? `<div class="sbp-chips">${S.paper.map((pp, i) => `<button class="sbp-chip ${i === S.view ? 'on' : ''}" data-view="${i}">${esc(pp.pair.name)} · ${esc(clsName(pp.pair.cls))}</button>`).join('')}</div>` : '';
    const bs = S.paper[S.view] && S.paper[S.view].sections.some(s => s.id === 'mcq') && S.bubble === 'sheet';
    return `<div class="sbp-top">${tabs}<div class="sbp-acts">${S.mode === 'auto' ? '<button class="sbp-btn ghost" data-act="again">🔀 Make another</button>' : ''}
      <button class="sbp-btn ghost" data-act="save">💾 Save paper</button><button class="sbp-btn ghost" data-act="key">${S.key ? 'Hide answers' : 'Show answers'}</button><button class="sbp-btn" data-act="print-paper">🖨️ Print paper</button>${bs ? '<button class="sbp-btn" data-act="print-sheet">🖨️ Print bubble sheet</button>' : ''}</div></div>
      ${pmHtml()}<div class="sbp-fit" id="sbp-fit"></div><div class="sbp-sheet" id="sbp-sheet"></div><div class="sbp-sheet sbp-bsheet" id="sbp-bsheet"></div>${nav(true, 'Start again').replace('data-act="next"', 'data-act="reset"')}`;
  };

  // ------------------------------------------------------------------ the question chooser (User define)
  function openPicker(key, kind) {
    const [cls, sid] = key.split('|'), p = { cls, sid };
    const sh = SHARDS[clsNum(cls)], sub = sh && sh.subjects[sid] || {}, c = CARD[kind], need = +S.counts[kind].n || 1;
    const bucket = (S.picks[key] = S.picks[key] || {}); bucket[kind] = bucket[kind] || [];
    const cu = ((S.custom[key] = S.custom[key] || {})[kind] = (S.custom[key][kind] || []));
    const byU = {};
    poolOf(p, kind).forEach(it => { (byU[it.u] = byU[it.u] || []).push(it); });
    const us = Object.keys(byU).map(Number).sort((a, b) => (a < 0) - (b < 0) || a - b);
    const idOf = it => String(it.i || it._k);
    const chName = u => u < 0 ? 'General questions' : String((sub.chapters || [])[u] || 'Chapter ' + (u + 1)).replace(/\s+/g, ' ').slice(0, 80);
    const topics = u => { const t = (sub.topics || [])[u]; return Array.isArray(t) ? t.map(x => Array.isArray(x) ? x[0] : (x && x.t) || x).filter(Boolean) : []; };
    if (modal) modal.remove();
    modal = document.createElement('div'); modal.className = 'sbp-modal';
    const draw = () => {
      // a tick redraws the window: keep every chapter that was open, the topics list, and the scroll position
      const keepOpen = [...modal.querySelectorAll('details[data-u][open]')].map(d => d.dataset.u), keepTp = [...modal.querySelectorAll('details[data-u][open] > details.sbp-tp[open]')].map(d => d.parentElement.dataset.u), keepTop = (modal.querySelector('.sbp-mb') || {}).scrollTop || 0;
      const picked = bucket[kind];
      modal.innerHTML = `<div class="sbp-mbox" role="dialog" aria-modal="true"><div class="sbp-mh"><div><b>${c[2]} ${esc(c[1].split(' (')[0])}</b><small>${esc(sub.name || sid)} · ${esc(clsName(cls))}</small></div><span class="sbp-cnt ${picked.length >= need ? 'full' : ''}">${picked.length} / ${need}</span><button class="sbp-x" data-m="close" aria-label="Close">✕</button></div>
        <div class="sbp-mb">${us.map(u => `<details data-u="${u}" ${modal.dataset.open === String(u) ? 'open' : ''}><summary>${esc(chName(u))} <small>${byU[u].filter(it => picked.includes(idOf(it))).length}/${byU[u].length}</small></summary>
          ${topics(u).length ? `<details class="sbp-tp"><summary>📑 Topics in this chapter</summary><ul>${topics(u).map(t => `<li>${esc(t)}</li>`).join('')}</ul></details>` : ''}
          ${byU[u].map(it => `<label class="sbp-pq" dir="${dirOf(it.q)}"><input type="checkbox" data-q="${esc(idOf(it))}" ${picked.includes(idOf(it)) ? 'checked' : ''}><span>${fmt(String(it.q).slice(0, 260))}</span></label>`).join('')}</details>`).join('') || '<p class="sbp-dim">The books have none of this kind for this subject. Type your own below.</p>'}
          <div class="sbp-own"><b>✍️ Your own question</b>${cu.map(x => `<label class="sbp-pq"><input type="checkbox" data-q="${esc(x.i)}" ${picked.includes(x.i) ? 'checked' : ''}><span>${esc(x.q)}</span></label>`).join('')}
          ${kind === 'mcq' ? `<textarea rows="2" id="sbp-own" placeholder="Type the question"></textarea><div class="sbp-opts">${['A', 'B', 'C', 'D'].map((l, k) => `<label class="sbp-opt-row"><input type="radio" name="sbp-right" value="${k}" ${k === 0 ? 'checked' : ''} title="the right answer"><span>${l}</span><input type="text" class="sbp-own-o" placeholder="Option ${l}${k < 2 ? '' : ' (optional)'}"></label>`).join('')}</div><p class="sbp-dim">Type the options yourself and tick the round button of the right one.</p>` : `<textarea rows="2" id="sbp-own" placeholder="Type a question"></textarea>`}<button class="sbp-btn ghost" data-m="add">Add question</button></div></div>
        <div class="sbp-mf"><button class="sbp-btn" data-m="close">Done</button></div></div>`;
      keepOpen.forEach(u => { const d = modal.querySelector('details[data-u="' + u + '"]'); if (d) d.open = true; });
      keepTp.forEach(u => { const d = modal.querySelector('details[data-u="' + u + '"] > details.sbp-tp'); if (d) d.open = true; });
      const mb = modal.querySelector('.sbp-mb'); if (mb) mb.scrollTop = keepTop;
    };
    draw(); document.body.appendChild(modal);
    modal.addEventListener('change', e => {
      const q = e.target.getAttribute && e.target.getAttribute('data-q'); if (q == null) return;
      const open = e.target.closest('details[data-u]'); if (open) modal.dataset.open = open.dataset.u;
      const i = bucket[kind].indexOf(q);
      if (e.target.checked) { if (bucket[kind].length >= need) { e.target.checked = false; toast('This card takes ' + need + ' questions. Untick one first.'); return; } if (i < 0) bucket[kind].push(q); } else if (i >= 0) bucket[kind].splice(i, 1);
      draw();
    });
    modal.addEventListener('click', e => {
      const a = e.target.closest && e.target.closest('[data-m]'); if (!a) { if (e.target === modal) closePicker(); return; }
      if (a.dataset.m === 'close') closePicker();
      if (a.dataset.m === 'add') {
        const t = modal.querySelector('#sbp-own').value.trim(); if (!t) return;
        const lines = t.split(/\n+/).map(x => x.trim()).filter(Boolean), item = { i: 'own' + Date.now(), y: kind, q: lines[0], a: '', _card: kind };
        if (kind === 'mcq') {
          const boxes = [...modal.querySelectorAll('.sbp-own-o')].map(x => x.value.trim()), right = +((modal.querySelector('input[name="sbp-right"]:checked') || {}).value || 0);
          const o = boxes.filter(Boolean); item.q = lines.join(' ');
          if (o.length < 2) { toast('Type at least two options (A and B).'); return; }
          if (!boxes[right]) { toast('Tick the round button of an option you typed.'); return; }
          item.o = o; item.a = o.indexOf(boxes[right]);
        }
        cu.push(item); if (bucket[kind].length < need) bucket[kind].push(item.i); draw();
      }
    });
  }
  function closePicker() { if (modal) { modal.remove(); modal = null; } paint(); }

  // ------------------------------------------------------------------ actions
  function go(n) { S.step = n; S.msg = ''; paint(); window.scrollTo(0, 0); }
  function toCards(step) {
    S.busy = true; go(step || 4);
    Promise.all(S.classes.map(loadClass)).then(() => { S.busy = false; if (S.step === 5) paint(); });
  }
  function makePaper() {
    const ps = pairs(), key = ps.map(pairKey).join(',') + '|' + chosenCards().map(c => c[0]).join(',');
    const run = () => { S.paper = ps.map(p => build(p, S.seed)).filter(x => x.sections.length); S.view = 0; S.key = false; S.step = 7; paint(); window.scrollTo(0, 0); };
    const A = window.SBAccess;
    if (!A || !A.useQuestion) return run();
    A.useQuestion('paper', key, { cls: ps[0].cls, subject: ps[0].sid }).then(r => { if (r.allowed) run(); else A.paywall('paper', { cls: ps[0].cls, subject: ps[0].sid }); }, run);
  }
  function onClick(e) {
    const t = e.target.closest && e.target.closest('button,[data-go]'); if (!t || t.disabled) return;
    const d = t.dataset;
    if (d.go != null) return go(+d.go);
    if (d.mode) { S.mode = d.mode; S.classes = []; S.subjects = []; return go(1); }   // a single choice moves on by itself
    if (d.course) { S.course = d.course; S.series = d.course === 'private' && seriesList().length === 1 ? seriesList()[0].id : ''; S.classes = []; S.subjects = []; return S.course === 'gov' || S.series ? go(2) : paint(); }
    if (d.series) { S.series = d.series; S.classes = []; S.subjects = []; return go(2); }
    if (d.cls) { const i = S.classes.indexOf(d.cls); if (S.mode === 'user') { S.classes = [d.cls]; S.subjects = []; return go(3); } else if (i >= 0) { S.classes.splice(i, 1); S.subjects = S.subjects.filter(k => k.indexOf(d.cls + '|') !== 0); } else S.classes.push(d.cls); return paint(); }
    if (d.all === 'class') { S.classes = classIds(); return paint(); }
    if (d.none === 'class') { S.classes = []; S.subjects = []; return paint(); }
    if (d.all === 'subj') { S.subjects = []; S.classes.forEach(c => subjectsOf(c).forEach(s => S.subjects.push(c + '|' + s.id))); return paint(); }
    if (d.none === 'subj') { S.subjects = []; return paint(); }
    if (d.subj) { const i = S.subjects.indexOf(d.subj); if (S.mode === 'user') { S.subjects = [d.subj]; return toCards(); } else if (i >= 0) S.subjects.splice(i, 1); else S.subjects.push(d.subj); return paint(); }
    if (d.card) { const g = S.counts[d.card]; const c = CARD[d.card], av = available(d.card); if (g && g.on) g.on = false; else S.counts[d.card] = { on: true, n: Math.min(av, g ? g.n : defaultN(d.card)), marks: g ? g.marks : c[3], attempt: g ? g.attempt : 0 }; return paint(); }
    if (d.pick) return openPicker(d.pick, d.kind);
    if (d.bubble) { S.bubble = d.bubble; return paint(); }
    if (d.tto) { S.transTo = d.tto; return paint(); }
    if (d.pm) { S.printMode = d.pm; return paint(); }
    if (d.cols) { S.cols = +d.cols; return paint(); }
    if (d.perrow) { S.perRow = +d.perrow; return paint(); }
    if (d.view != null && d.view !== '') { S.view = +d.view; return paint(); }
    const a = d.act; if (!a) return;
    if (a === 'back') return go(S.step - 1);
    if (a === 'nologo') { S.logo = ''; return paint(); }
    if (a === 'reset') { S.mode = ''; S.course = ''; S.series = ''; S.classes = []; S.subjects = []; S.counts = {}; S.picks = {}; S.custom = {}; S.topics = {}; S.paper = null; return go(0); }
    if (a === 'key') { S.key = !S.key; return paint(); }
    if (a === 'save') return savePaper();
    if (a === 'saved') return openSaved();
    if (a === 'again') { S.seed++; S.paper = S.paper.map(pp => build(pp.pair, S.seed)); return paint(); }
    if (a === 'print-paper') return printNow(S.key ? 'key' : 'paper');
    if (a === 'print-sheet') return printNow('sheet');
    if (a === 'next') {
      if (S.step === 3) return toCards();
      if (S.step === 4) { S.board = S.school; return go(5); }
      if (S.step === 5 && totalMarks() > (+S.totalMarks || 0)) return toast('The questions add up to ' + totalMarks() + ' marks, more than the total of ' + S.totalMarks + '. Reduce the questions or marks first.');
      if (S.step === 6) return makePaper();
      return go(S.step + 1);
    }
  }
  const defaultN = id => ({ mcq: 10, tf: 5, fill: 5, match: 5, words: 5, short: 5, num: 3, grammar: 4, task: 2, long: 3, app: 1, story: 1, essay: 1, letter: 1 }[id] || 3);
  function onInput(e) {
    const t = e.target;
    if (t.dataset.f) { const g = S.counts[t.dataset.id]; if (!g) return; g[t.dataset.f] = +t.value; if (t.dataset.f === 'n') g.n = Math.max(1, Math.min(+t.value || 1, available(t.dataset.id) || 1)); const s = document.querySelector('.sbp-sum'); if (s) s.textContent = chosenCards().length + ' kinds · ' + totalMarks() + ' / ' + S.totalMarks + ' marks'; const ov = document.getElementById('sbp-over'), over = totalMarks() > S.totalMarks; if (ov) ov.textContent = over ? 'More than the total marks: reduce the questions or marks.' : ''; const nx = document.querySelector('.sbp-nav [data-act="next"]'); if (nx) nx.disabled = over || !chosenCards().length; if (over) toast('The questions add up to ' + totalMarks() + ' marks, more than the total of ' + S.totalMarks + '.'); }
    else if (t.dataset.topic) S.topics[t.dataset.topic] = t.value;
    else if (t.dataset.transown != null) S.transOwn = t.value;
    else if (t.dataset.t) { S[t.dataset.t] = t.dataset.t === 'totalMarks' ? (+t.value || 0) : t.value; if (S.step === 4) { const nx = document.querySelector('.sbp-nav [data-act="next"]'); if (nx) nx.disabled = !(S.school.trim() && +S.totalMarks > 0); } }
  }
  function render() {
    S.page = 'papers';
    if (typeof state !== 'undefined') { state.page = 'papers'; state.activeView = 'papers'; }
    if (typeof setActiveNav === 'function') setActiveNav('papers');
    ['subpage-nav-bar'].forEach(id => { const el = document.getElementById(id); if (el) el.style.display = 'none'; });
    const h = host(); if (!h) return;
    if (!h.dataset.sbp) { h.dataset.sbp = 1; }
    h.onclick = onClick; h.oninput = onInput;
    h.onchange = e => { const f = e.target; if (f.dataset && f.dataset.logo && f.files && f.files[0]) { const r = new FileReader(); r.onload = () => { S.logo = String(r.result); paint(); }; r.readAsDataURL(f.files[0]); } };
    if (S.step >= 4 && !classIds().length) S.step = 0;
    if (S.step === 7 && !S.paper) S.step = 6;
    if (S.step === 5 && !S.busy && !S.classes.every(c => SHARDS[clsNum(c)])) return toCards(5);
    paint();
  }
  // a board pattern (sb_bise.js): the subject with its sections, ready at the Details step
  function preset(sid, spec) {
    const cls = (String(sid).match(/^cls\d+/) || [])[0]; if (!cls) return false;
    S.mode = 'auto'; S.course = 'gov'; S.series = ''; S.classes = [cls]; S.subjects = [cls + '|' + sid]; S.picks = {}; S.custom = {}; S.paper = null;
    S.counts = {}; Object.entries(spec.cards || {}).forEach(([k, v]) => { S.counts[k] = Object.assign({ on: true }, v); });
    S.board = spec.board || ''; S.exam = spec.exam || ''; S.time = spec.time || ''; S.bubble = 'sheet';
    S.busy = true; S.step = 6; if (spec.total) S.totalMarks = spec.total; render();
    Promise.all([loadClass(cls)]).then(() => { S.busy = false; paint(); });
    return true;
  }
  window.renderPapersView = render;
  window.SBPaper = { open: render, preset, state: S, build, fit };
})();
