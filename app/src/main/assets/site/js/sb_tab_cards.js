/* Collapsed cards in every tab (owner, 2026-11-04: "keep all contents in other tabs also in collapsed form ... if there is no page number title
 * the collapsed tab according to the category ... for fast access"). The Lessons and Examples tabs already open as page cards (sb_book_spread.js);
 * this does the same for the tabs drawn as question sheets (Solved Exercises, Board SLO MCQs/SQs/LQs, in every class and subject): the questions
 * are grouped by their heading ("A. Choose the correct answers", "Short Questions" ...; a long group is cut into runs of six), one thin card per
 * group, and the sheet stays hidden (no layout or drawing) until a card is opened. Opening a card shows only that group; clicking it again folds. */
(function () {
  'use strict';
  if (window.SBTabCards) return;
  const ROOTS = ['subjTabContent'];
  const ITEM = '.bk-ex-in, li.c12x-item';
  const RUN = 6;
  const LOOKS = [['#2563eb', '#dbeafe', '📘'], ['#16a34a', '#dcfce7', '📗'], ['#9333ea', '#f3e8ff', '📙'], ['#db2777', '#fce7f3', '📕'], ['#d97706', '#fef3c7', '📒'], ['#0891b2', '#cffafe', '📓']];
  const css = `
  .tc-cards{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:.5rem 1rem;margin:.4rem 0 1rem}
  @media(max-width:900px){.tc-cards{grid-template-columns:minmax(0,1fr)}}
  .tc-card{position:relative;display:flex;align-items:center;gap:.7rem;padding:.45rem .8rem .45rem .9rem;border:0;border-left:4px solid var(--tc-c);border-radius:10px;
    background:linear-gradient(170deg,#fff 62%,var(--tc-t) 100%);box-shadow:0 2px 6px rgba(15,23,42,.06),0 0 0 1px #e2e8f0;text-align:left;cursor:pointer;font:inherit;color:#0f172a}
  .tc-card:hover{box-shadow:0 4px 12px rgba(15,23,42,.12),0 0 0 1px #cbd5e1}
  .tc-card:focus-visible{outline:3px solid var(--tc-c);outline-offset:2px}
  .tc-card[aria-expanded=true]{box-shadow:0 0 0 2px var(--tc-c)}
  .tc-ic{flex:0 0 2.3rem;height:2.3rem;display:grid;place-items:center;border-radius:9px;background:var(--tc-t);font-size:1.2rem}
  .tc-tx{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;column-gap:.5rem}
  .tc-no{background:var(--tc-c);color:#fff;font:800 .72rem system-ui,sans-serif;padding:.05rem .45rem;border-radius:999px}
  .tc-t{flex:1;min-width:0;font:800 .98rem/1.35 system-ui,'Segoe UI',sans-serif;overflow:hidden;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;line-clamp:2;overflow-wrap:anywhere}  /* two lines, not one clipped line: 'Count the objects and write (Page 6) — Questions 1–8' lost its tail and every card read the same */
  .tc-s{flex-basis:100%;min-width:0;font:500 .85rem/1.35 system-ui,sans-serif;color:#475569;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .tc-ch{flex:0 0 1.8rem;height:1.8rem;display:grid;place-items:center;border-radius:50%;background:#fff;box-shadow:0 1px 4px rgba(15,23,42,.15);color:var(--tc-c);transition:transform .15s}
  .tc-card[aria-expanded=true] .tc-ch{transform:rotate(180deg)}
  .tc-folded .tc-host{display:none}
  .tc-open .tc-host[data-tcg].tc-off{display:none}
  .tc-open .tc-off{display:none!important}
  .tc-open .sb-cslo-pages{display:block}
  .tc-open .sb-cslo-pages>*{width:auto;max-width:none}
  .tc-open .sb-cslo-more{display:none}
  .tc-open .sb-cslo-pages::before{display:none}
  .tc-open .c12x-sheet{background-image:none}
  .tc-open .c12x-sheet:not(:has(${ITEM.split(', ').map(s => s + ':not(.tc-off)').join(',')})){display:none}`;
  function addCss() { if (document.getElementById('sb-tab-cards-css')) return; const s = document.createElement('style'); s.id = 'sb-tab-cards-css'; s.textContent = css; document.head.appendChild(s); }
  const esc = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
  const txt = e => (e ? e.textContent : '').replace(/🔊/g, ' ').replace(/\s+/g, ' ').trim();
  // a heading that carries its Urdu and Pashto after the English keeps one language on the card (the page's own language if it starts with it)
  const oneLang = s => { const m = /^([^؀-ۿ]*[A-Za-z][^؀-ۿ]*?)\s*[؀-ۿ]/.exec(s); return (m ? m[1] : s).replace(/[\s·:]+$/, '').trim() || s; };

  // the heading a question sits under: a banner inside the block (B., C., Projects), the list heading before it, else the one before
  function catOf(item, prev) {
    if (item.matches('.bk-ex-in')) {
      const b = item.querySelector('.c1-banner, .m6-h4, .m6-h3');
      if (b) return oneLang(txt(b));
      if (prev) return prev;
      return oneLang(txt(item.querySelector('.m6-exercise-t'))) || 'Exercise';
    }
    let el = item.closest('ol, ul');
    for (let e = el && el.previousElementSibling; e; e = e.previousElementSibling) if (e.matches('.c12x-h, h3, h4')) return oneLang(txt(e));
    return prev || 'Questions';
  }
  // a short readable line for the card: the first question of the group
  const firstLine = it => {
    const e = it.querySelector('.sbq-stem .m6-s') || it.querySelector('.sbq-stem') || it.querySelector('.c12x-q') || it.querySelector('.m6-s');
    if (!e) return '';
    const c = e.cloneNode(true);
    c.querySelectorAll('button, .sb-ans-box, .m6-tr, [class*="sol"]').forEach(x => x.remove());
    return txt(c).replace(/^[•)\s]+/, '').slice(0, 140);
  };
  // every question and part with its own Ans counts once
  const kind = items => {
    const n = items.reduce((s, i) => s + Math.max(1, i.querySelectorAll('.sb-ans, .c12x-ans, [data-sol]').length), 0);
    const mcq = items.every(i => i.querySelector('.sbq, [data-sbq]'));
    return n + (mcq ? (n === 1 ? ' MCQ' : ' MCQs') : (n === 1 ? ' question' : ' questions'));
  };

  // the blocks to fold: the parts of the tab that hold questions, never a bar of sub-tabs (MCQs / SQs / LQs) or tools
  const BARS = '.category-sub-tabs-bar, .sh-bar, .tc-cards';
  function hostsOf(root) {
    const out = [], queue = [...root.children];
    while (queue.length) {
      const el = queue.shift();
      if (el.matches(BARS) || el.matches('.bk-ex-sheet') || el.closest('.bk-ex-sheet') || !el.querySelector(ITEM)) continue;
      if (el.querySelector(BARS)) queue.push(...el.children); else out.push(el);
    }
    return out;
  }
  function clear(root) {
    root.querySelectorAll('.tc-cards').forEach(b => b.remove());
    root.querySelectorAll('.tc-host').forEach(h => h.classList.remove('tc-host'));
    root.querySelectorAll('[data-tcg]').forEach(i => { delete i.dataset.tcg; i.classList.remove('tc-off'); });
    root.classList.remove('tc-root', 'tc-folded', 'tc-open');
  }
  function cardify(root) {
    if (root.id === 'mathTabContent' || (root.closest && root.closest('#mathTabContent')) || root.querySelector('.math-nav-tabs, #mathExerciseContent, .math-sub-tabs, .bk-ex-sheet, .bk-ex-in')) {
      clear(root);
      return;
    }
    const activeTab = (typeof window !== 'undefined' && window.state && (window.state.activeMathTab || window.state.activeSubjTab)) || '';
    if (activeTab === 'exercises' || activeTab === 'exercise' || root.querySelector('.bk-ex-sheet, .c12x-sheet, .c12x-page, #mathExerciseContent, .math-sub-tabs, .bk-ex-in')) {
      clear(root);
      return;
    }
    const n = root.getElementsByTagName('*').length;                   // cheap: nothing changed since the last look
    if (root.dataset.tcN === String(n)) return;
    root.dataset.tcN = n;
    const items = [...root.querySelectorAll(ITEM)];
    const units = items.length || root.querySelector('.bk-wrap, .bk-ex-sheet') ? [] : headed(root);
    const sig = items.length + '/' + units.length + ':' + (items[0] ? firstLine(items[0]).slice(0, 40) : units[0] ? units[0].title : '');
    if (root.dataset.tcSig === sig && root.querySelector('.tc-cards')) return;   // nothing new (our own changes, the MCQ widgets ...)
    clear(root);
    root.dataset.tcSig = sig;
    if (root.querySelector('.bk-wrap, .bk-ex-sheet')) return;                       // page cards already (Lessons, Examples, Open-Book Exercises)
    if (!items.length) { if (units.length >= 2) headedCards(root, units); return; }
    const groups = [];
    let cur = null;
    items.forEach(it => { const c = catOf(it, cur && cur.cat); if (!cur || c !== cur.cat) { cur = {cat: c, items: []}; groups.push(cur); } cur.items.push(it); });
    const cards = [];
    groups.forEach(g => {
      if (g.items.length <= RUN + 2) { cards.push({title: g.cat, items: g.items}); return; }
      const size = Math.ceil(g.items.length / Math.ceil(g.items.length / (RUN + 2)));   // even runs: 14 → 7 + 7, 20 → 7 + 7 + 6
      for (let k = 0; k < g.items.length; k += size) {
        const part = g.items.slice(k, k + size);
        cards.push({title: `${g.cat.replace(/[.:]\s*$/, '')} — Questions ${k + 1}–${k + part.length}`, items: part});
      }
    });
    cards.forEach((c, k) => c.items.forEach(it => { it.dataset.tcg = k; }));
    const hosts = hostsOf(root);
    if (!hosts.length) return;
    hosts.forEach(h => h.classList.add('tc-host'));
    draw(root, hosts[0], cards.map(c => ({title: c.title, sub: kind(c.items) + ' · ' + firstLine(c.items[0])})));
  }

  // tabs without question lists (formulas, key points, summaries ...): every block with its own heading is a card titled by that heading;
  // the innermost headed blocks are used, so a page heading over several formulas gives one card per formula
  const HEAD = 'h2, h3, h4, h5, .m6-h3, .m6-h4';
  function headed(root) {
    const all = [...root.querySelectorAll('article, section, div')].filter(e => !e.closest('.tc-cards, .math-topic-card, ' + BARS) && !e.matches('.math-topic-card') &&
      ((e.firstElementChild && e.firstElementChild.matches(HEAD)) || (e.previousElementSibling && e.previousElementSibling.matches(HEAD))));
    const outer = new Set();
    all.forEach(e => { for (let p = e.parentElement; p && p !== root; p = p.parentElement) outer.add(p); });
    const inner = all.filter(e => !outer.has(e));
    if (inner.length > 200) return [];
    return inner.map(e => {
      const own = e.firstElementChild && e.firstElementChild.matches(HEAD) ? e.firstElementChild : null;
      const h = own || e.previousElementSibling;
      // the first line of the block, read without copying it (a lesson can be large)
      let first = null;
      for (const x of e.querySelectorAll('p, li, td, .m6-s, .lesson-sentence, div')) { if (x !== own && !(own && own.contains(x)) && x.textContent.trim()) { first = x; break; } }
      return {el: e, head: own ? null : h, title: oneLang(txt(h)) || 'Section', sub: (first ? txt(first) : txt(e).slice(txt(own).length)).slice(0, 140) || txt(e).slice(0, 140)};
    }).filter(u => u.title && u.sub);
  }
  function headedCards(root, units) {
    units.forEach((u, k) => [u.el, u.head].forEach(e => { if (e) { e.dataset.tcg = k; e.classList.add('tc-host'); } }));
    draw(root, units[0].head || units[0].el, units.map(u => ({title: u.title, sub: u.sub})));
  }

  function draw(root, before, cards) {
    addCss();
    const bar = document.createElement('div');
    bar.className = 'tc-cards';
    bar.innerHTML = cards.map((c, k) => {
      const look = LOOKS[k % LOOKS.length];
      return `<button type="button" class="tc-card" style="--tc-c:${look[0]};--tc-t:${look[1]}" data-tc="${k}" aria-expanded="false" onclick="SBTabCards.toggle(this)">
        <span class="tc-ic" aria-hidden="true">${look[2]}</span>
        <span class="tc-tx"><span class="tc-no">${String(k + 1).padStart(2, '0')}</span><span class="tc-t">${esc(c.title)}</span><span class="tc-s">${esc(c.sub)}</span></span>
        <span class="tc-ch" aria-hidden="true"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/></svg></span></button>`;
    }).join('');
    before.before(bar);
    root.classList.add('tc-root', 'tc-folded');
    root.classList.remove('tc-open');
  }

  function toggle(btn) {
    const root = btn.closest('.tc-root');
    if (!root) return;
    const k = btn.dataset.tc, open = btn.getAttribute('aria-expanded') === 'true';
    root.querySelectorAll('.tc-card').forEach(b => b.setAttribute('aria-expanded', 'false'));
    const items = root.querySelectorAll('[data-tcg]');
    if (open) {
      root.classList.add('tc-folded'); root.classList.remove('tc-open');
      items.forEach(it => it.classList.remove('tc-off'));
      return;
    }
    btn.setAttribute('aria-expanded', 'true');
    items.forEach(it => it.classList.toggle('tc-off', it.dataset.tcg !== k));
    root.classList.remove('tc-folded'); root.classList.add('tc-open');
    const first = root.querySelector(`[data-tcg="${k}"]`);
    const title = btn.querySelector('.tc-t');
    const band = first && first.closest('.c12x-page') && first.closest('.c12x-page').querySelector('.c12x-title');
    if (band && title) { if (!band.dataset.tcOrig) band.dataset.tcOrig = band.textContent; band.textContent = title.textContent; }
    if (first) setTimeout(() => {
      const box = root.closest('.math-tab-content-scroll') || root;
      const top = (first.closest('.c12x-page') || first).getBoundingClientRect().top - box.getBoundingClientRect().top;
      box.scrollTop += top - 8;
    }, 30);
  }

  let timer = 0;
  function run() { timer = 0; ROOTS.forEach(id => { const r = document.getElementById(id); if (r) { try { cardify(r); } catch (e) { /* never break a tab */ } } }); }
  const soon = () => { if (!timer) timer = setTimeout(run, 80); };
  const inRoot = n => { for (let e = n; e; e = e.parentElement) { if (e.classList && e.classList.contains('tc-cards')) return false; if (e.id && ROOTS.includes(e.id)) return true; } return false; };
  new MutationObserver(muts => { if (muts.some(m => m.type === 'childList' && inRoot(m.target))) soon(); })
    .observe(document.documentElement, {childList: true, subtree: true});
  window.SBTabCards = {toggle, cardify, run};
})();
