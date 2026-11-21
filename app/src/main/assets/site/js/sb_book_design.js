/* sb_book_design.js — the printed look of every book page (owner, 2026-11-04: "the page must look like the book page, in HTML/CSS,
 * only the colours are ours"). Works over the existing renderers (js/math6_reader.js blocks inside js/sb_book_spread.js pages) and
 * changes nothing in the book data:
 *  - stamps <html data-sbd-cls="cls9" data-sbd-book="cls9-eng">, so css/sb_book_design.css gives each book its own corner shapes,
 *    heading chips, unit opener and page-number badge (the per-book themes live in that CSS, keyed by class + subject);
 *  - draws a mind map written as "Mind map: centre — a · b · c" as the printed figure (circle, curved lines, rounded boxes); the
 *    sentence stays in the page (hidden) so a click on the figure still opens its translation;
 *  - marks Quran verses (a quoted sentence ending in "(Al-Baqarah 2:153)") so they print in blue italics;
 *  - marks the printed "Unit 1 — title" heading that repeats the unit banner on a unit's first page. */
(function () {
  'use strict';
  const root = document.documentElement;
  const esc = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
  const textOf = el => { const c = el.cloneNode(true); c.querySelectorAll('button, .m6-tr, .sb-tri-drawer, .katex-mathml').forEach(x => x.remove()); return c.textContent.replace(/\s+/g, ' ').trim(); };

  function stamp() {
    if (typeof state === 'undefined' || !state) return;
    const cls = String(state.selectedClass || '').replace(/v$/, '');
    const subj = String(state.activeSubject || '');
    if (!cls || !subj) return;
    if (root.dataset.sbdCls !== cls) root.dataset.sbdCls = cls;
    const book = cls + '-' + subj;
    if (root.dataset.sbdBook !== book) root.dataset.sbdBook = book;
    const mun = /^mun-|-mun-/.test(subj) ? '1' : '';
    if ((root.dataset.sbdMun || '') !== mun) { if (mun) root.dataset.sbdMun = mun; else delete root.dataset.sbdMun; }
  }

  // ---------- running head and foot label ----------
  const NAME = {eng: 'English', chem: 'Chemistry', bio: 'Biology', phys: 'Physics', math: 'Mathematics', comp: 'Computer Science', sci: 'General Science',
    urdu: 'Urdu', isl: 'Islamiat', pakstudy: 'Pakistan Studies', hpe: 'Health & Physical Education', quran: 'Mutalia-e-Quran', stat: 'Statistics', drawing: 'Drawing'};
  const ROMAN = {cls9: 'IX', cls10: 'X', cls11: 'XI', cls12: 'XII'};
  function unitNow() {
    try {
      const list = getSubjectChapterList(state.activeSubject, state.selectedClass) || [];
      const ch = list[(state.activeSubject === 'math' ? state.selectedMathChapter : state.selectedSubjChapter) || 0];   // the maths reader keeps its chapter in selectedMathChapter
      if (!ch) return null;
      const no = ch.num != null ? ch.num : ch.number;
      const title = String(ch.title || ch.name || '').replace(/^(Unit|Chapter)\s*\d+\s*[:—–-]\s*/i, '');
      return no != null && title ? {word: /[؀-ۿ]/.test(title) && !/[A-Za-z]/.test(title) ? 'باب' : 'Unit', no, title} : null;
    } catch (e) { return null; }
  }
  const footLabel = () => NAME[state.activeSubject] && ROMAN[root.dataset.sbdCls] ? NAME[state.activeSubject] + ' Grade ' + ROMAN[root.dataset.sbdCls] : '';

  // ---------- mind map ----------
  const MM = /^Mind map:\s*(.+?)\s+[—–-]\s+(.+)$/;
  function mindMap(el) {
    const m = textOf(el).match(MM);
    if (!m) return;
    const items = m[2].split(/\s+·\s+/).map(s => s.trim()).filter(Boolean);
    if (items.length < 2 || items.length > 9 || items.some(s => /→/.test(s))) return;
    // the centre: "Hazrat Muhammad (رسول اللہ …)" prints as the name over its Urdu title
    const cm = m[1].match(/^(.*?)\s*(\([^)]*\))\s*$/);
    const centre = cm && /[؀-ۿ]/.test(cm[2]) ? [cm[1], cm[2]] : [m[1]];
    const words = centre[0].split(/\s+/), lines = [];
    words.forEach(w => { const l = lines[lines.length - 1]; if (l && (l + ' ' + w).length <= 14) lines[lines.length - 1] = l + ' ' + w; else lines.push(w); });
    const H = Math.max(260, items.length * 54 + 30), cx = 150, cy = H / 2, r = 116;
    const bx = 360, bw = 300, bh = 38;
    const ys = items.map((_, i) => 15 + (i + .5) * ((H - 30) / items.length));
    let svg = `<svg class="sbd-mm-svg" viewBox="0 0 680 ${H}" role="img" aria-label="${esc('Mind map: ' + m[1] + ' — ' + items.join(', '))}">`;
    svg += `<circle cx="${cx}" cy="${cy}" r="${r + 9}" class="sbd-mm-ring"/><circle cx="${cx}" cy="${cy}" r="${r}" class="sbd-mm-hub"/>`;
    ys.forEach((y, i) => {
      // a curved line from the circle's right edge to the box, a dot where it leaves the circle
      const a = Math.max(-1.1, Math.min(1.1, (y - cy) / (r * 1.6)));
      const sx = cx + (r + 9) * Math.cos(a), sy = cy + (r + 9) * Math.sin(a);
      svg += `<path class="sbd-mm-line" d="M${sx.toFixed(1)} ${sy.toFixed(1)} C ${(sx + 60).toFixed(1)} ${sy.toFixed(1)}, ${bx - 80} ${y.toFixed(1)}, ${bx} ${y.toFixed(1)}"/>`;
      svg += `<circle class="sbd-mm-dot" cx="${sx.toFixed(1)}" cy="${sy.toFixed(1)}" r="6"/>`;
      svg += `<rect class="sbd-mm-box sbd-mm-k${i % 2}" x="${bx}" y="${(y - bh / 2).toFixed(1)}" width="${bw}" height="${bh}" rx="${bh / 2}"/>`;
      svg += `<text class="sbd-mm-tx sbd-mm-k${i % 2}" x="${bx + bw / 2}" y="${(y + 6).toFixed(1)}" text-anchor="middle">${esc(items[i].length > 34 ? items[i].slice(0, 33) + '…' : items[i])}</text>`;
    });
    const lh = 34, top = cy - ((lines.length - 1) * lh) / 2 - (centre[1] ? 14 : 0);
    lines.forEach((l, i) => { svg += `<text class="sbd-mm-c" x="${cx}" y="${(top + i * lh + 10).toFixed(1)}" text-anchor="middle">${esc(l)}</text>`; });
    if (centre[1]) svg += `<text class="sbd-mm-cu" x="${cx}" y="${(top + lines.length * lh).toFixed(1)}" text-anchor="middle" direction="rtl">${esc(centre[1])}</text>`;
    svg += '</svg>';
    const fig = document.createElement('figure');
    fig.className = 'sbd-mm';
    fig.innerHTML = svg;
    // a click on the figure opens the hidden sentence's translation, as a click on the sentence did
    if (el.matches('.m6-s')) { fig.tabIndex = 0; fig.addEventListener('click', e => { if (window.m6Toggle) window.m6Toggle(el, e); }); }
    el.before(fig);
    el.classList.add('sbd-mm-src');
  }

  // ---------- Quran verses ----------
  const VERSE = /^["“”].{12,}["“”]\s*\.?\s*\((?:Al-|Surah|Surat|Sura |An-|At-|Ar-|Ad-|Az-|As-|Ash-|Ya-?Sin|Ta-?Ha)[^)]*\d+\s*[:：]\s*\d+[^)]*\)\.?$/i;
  function verse(el) {
    if (VERSE.test(textOf(el))) el.classList.add('sbd-verse');
  }

  // ---------- surah titles ----------
  // "سُورَةُ مَرْيَمَ — آیات 1 تا 50" prints in an ornamental frame at the head of the surah (Quran / Nazira / Islamiat books)
  const SURAH = /^(سورۃ|سورة|سورہ|surah|surat|sura )/i;
  const plainAr = s => s.replace(/[ً-ٰٟۖ-ۭـ]/g, '');
  function surah(pg) {
    pg.querySelectorAll('.m6-h3, .m6-h4').forEach(h => { if (SURAH.test(plainAr(textOf(h)))) h.classList.add('sbd-surah'); });
  }

  // ---------- Munawar Maths: a list of numbers ("62, 92, 82, 72, 52") prints one number per coloured hexagon ----------
  // the separators stay in the sentence (hidden), so its text, its 🔊 and its translation are unchanged
  const NUMS = /^\s*\d{1,5}(?:\s*[,،]\s*\d{1,5}|\s+\d{1,5}){2,11}\s*$/;
  function hexes(pg) {
    pg.querySelectorAll('.m6-part > .m6-s, .m6-q .m6-s, li > .m6-s').forEach(s => {
      const t = s.firstChild;
      if (!t || t.nodeType !== 3 || !NUMS.test(t.data) || s.querySelector('.sbd-hexes')) return;
      const box = document.createElement('span');
      box.className = 'sbd-hexes';
      box.innerHTML = t.data.trim().split(/(\s*[,،]\s*|\s+)/).map((x, i) => i % 2 ? `<i class="sbd-sep">${esc(x)}</i>` : `<b class="sbd-hex">${esc(x)}</b>`).join('');
      s.replaceChild(box, t);
    });
    // the drawn number cards (a box with a number in it, three or more in a row) become the printed hexagons
    const HX = ['#f06595', '#4dabf7', '#38d9a9', '#fab005', '#9775fa', '#ff922b'];
    pg.querySelectorAll('.m6-fig svg').forEach(svg => {
      const pairs = [...svg.querySelectorAll('rect')].filter(r => { const t = r.nextElementSibling; return t && t.tagName === 'text' && /^\d{1,4}$/.test(t.textContent.trim()) && +r.getAttribute('width') <= 70; });
      if (pairs.length < 3) return;
      pairs.forEach((r, i) => {
        const x = +r.getAttribute('x'), y = +r.getAttribute('y'), w = +r.getAttribute('width'), h = +r.getAttribute('height');
        const p = document.createElementNS('http://www.w3.org/2000/svg', 'polygon');
        p.setAttribute('points', [[x + w * .22, y], [x + w * .78, y], [x + w, y + h / 2], [x + w * .78, y + h], [x + w * .22, y + h], [x, y + h / 2]].map(q => q.map(n => n.toFixed(1)).join(',')).join(' '));
        p.setAttribute('fill', r.getAttribute('fill') || '#fff');
        p.setAttribute('stroke', HX[i % HX.length]);
        p.setAttribute('stroke-width', '2.5');
        p.setAttribute('stroke-linejoin', 'round');
        r.replaceWith(p);
      });
    });
  }

  function page(pg) {
    pg.dataset.sbd = '1';
    if (pg.classList.contains('bk-blank') || pg.classList.contains('bk-ex-in')) return;
    // the strip the bottom shapes are drawn on (css: .sbd-bot), last on the page
    pg.insertAdjacentHTML('beforeend', '<i class="sbd-bot" aria-hidden="true"></i>');
    // the running head ("Unit - 1 | title") and the foot label ("Chemistry Grade IX"); the css shows them only for books printed with them
    const u = unitNow();
    const scanPg = /^Scan/i.test((pg.querySelector('.bk-foot .bk-no') || {textContent: ''}).textContent.trim());   // front matter (no printed number) carries no unit running head
    if (u && !scanPg) pg.insertAdjacentHTML('afterbegin', `<div class="sbd-run" aria-hidden="true"><b>${esc(u.word)} - ${esc(u.no)}</b><span>${esc(u.title)}</span></div>`);
    const foot = pg.querySelector(':scope > .bk-foot'), fl = footLabel();
    if (foot && fl) foot.insertAdjacentHTML('afterbegin', `<span class="sbd-flabel" aria-hidden="true">${esc(fl)}</span>`);
    // the unit tab prints the word over a big number: "Unit" / "1"; an English book's unit is "Unit" even when its title holds Urdu words
    const no = pg.querySelector('.bk-unit-no');
    const nm = no && no.textContent.trim().match(/^(\S+)\s+(.+)$/);
    if (nm) {
      const word = nm[1] === 'باب' && !pg.querySelector('.m6-rtl') ? 'Unit' : nm[1];
      no.innerHTML = esc(word) + '<b>' + esc(nm[2]) + '</b>';
    }
    pg.querySelectorAll('p.m6-s, .m6-para, p').forEach(el => {
      if (el.closest('.m6-tr, .sb-tri-drawer, .sbd-mm')) return;
      if (/^Mind map:/.test(el.textContent.trim())) mindMap(el);
      else verse(el);
    });
    surah(pg);
    // a page with no printed number shows "Scan 8": too long for the diamond, so it prints as a small label
    const pno = pg.querySelector('.bk-foot .bk-no');
    if (pno && pno.textContent.trim().length > 4) pno.classList.add('sbd-pno-long');
    if (/-mun-math$/.test(root.dataset.sbdBook || '')) hexes(pg);
    // the printed "Unit 1 — title" heading that the unit banner above already shows
    if (pg.querySelector('.bk-unit-banner')) {
      const h = pg.querySelector('.m6-root .m6-h3');
      if (h && /^(Unit|Chapter|Lesson|یونٹ|باب|سبق|څپرکی)\s*\S+\s*[—–:-]/i.test(textOf(h))) h.classList.add('sbd-dup');
    }
  }

  function scan() {
    stamp();
    document.querySelectorAll('.bk-page:not([data-sbd])').forEach(page);
  }
  let t = 0;
  function start() {
    scan();
    new MutationObserver(() => { if (!t) t = setTimeout(() => { t = 0; scan(); }, 80); }).observe(document.body, {childList: true, subtree: true});
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
  window.SBBookDesign = {scan};
})();
