/* sb_chapter_tools.js — SpaceBook reader chapter tools: the chapter Download window and its PDF.
 *  1. Header fit: header page tabs (Home, Subjects, Tests Preps ...) never hide behind Back/search.
 *  2. Download window (the reader's ⬇ Download button; the Android app opens it from its More menu) with 3 editions:
 *       - Only Book (Practice Edition): the lesson pages and exercises, no answers
 *       - Book with Answers (Solved Edition): the lesson pages and exercises with their solutions
 *       - Only SLO Based (Conceptual Q&A): the Board SLO MCQs, short and long questions with answers
 *     Each edition is a page view built from the reader's own pages (same page cards, fonts, colours, Urdu, tables, figures, maths),
 *     without tabs, bars or buttons; "Save as PDF" prints only that view on A4 pages with the SpaceBook header, footer and page numbers.
 *     Web and app use the same code (the app's print window comes from js window.print -> SBHost print).
 */
(function () {
  'use strict';
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'})[c]);

  /* ---------------------------------------------------------------- 1. header fit */
  let moreBtn = null, moreMenu = null;
  function fitHeader() {
    const nav = document.getElementById('headerNavTabs');
    if (!nav) return;
    // sb-header-menu.js lays the header out (its own More menu) when it is loaded: doing it here as well made the two fight, and the
    // rebuilt menu below re-triggered the page-wide observer at the end of this file 10 times a second, so a big page (a Tests Preps
    // cadre, 100 MCQs) froze the browser (Irfan, 2026-11-25)
    if (nav.classList.contains('sbhm')) {
      if (moreBtn) { moreBtn.remove(); moreBtn = null; }
      if (moreMenu) { moreMenu.remove(); moreMenu = null; }
      nav.querySelectorAll('.sbh-hide').forEach(t => t.classList.remove('sbh-hide'));
      return;
    }
    const tabs = [...nav.querySelectorAll(':scope > .nav-tab:not(.sbh-more), :scope > .nav-tab-back')];
    tabs.forEach(t => t.classList.remove('sbh-hide'));
    if (!moreBtn) {
      moreBtn = document.createElement('button'); moreBtn.type = 'button'; moreBtn.className = 'nav-tab sbh-more'; moreBtn.setAttribute('aria-haspopup', 'true');
      moreBtn.innerHTML = '<span class="nav-icon">⋯</span> <span>More</span>';
      moreMenu = document.createElement('div'); moreMenu.className = 'sbh-menu'; moreMenu.hidden = true; document.body.appendChild(moreMenu);
      moreBtn.addEventListener('click', e => { e.stopPropagation(); moreMenu.hidden = !moreMenu.hidden; if (!moreMenu.hidden) posMenu(); });
      document.addEventListener('click', e => { if (moreMenu && !moreMenu.hidden && !moreMenu.contains(e.target) && e.target !== moreBtn) moreMenu.hidden = true; });
      window.addEventListener('resize', fitHeader);
    }
    const right = document.querySelector('.header-right');
    const rightLeft = right ? right.getBoundingClientRect().left : window.innerWidth;
    const avail = rightLeft - nav.getBoundingClientRect().left - 16;
    let overflow = false;
    for (let i = tabs.length - 1; i >= 0; i--) {
      if (nav.scrollWidth > avail) {
        tabs[i].classList.add('sbh-hide');
        overflow = true;
      } else break;
    }
    if (overflow) {
      if (!nav.contains(moreBtn)) nav.appendChild(moreBtn);
      moreBtn.classList.remove('sbh-hide');
      populateMenu(tabs.filter(t => t.classList.contains('sbh-hide')));
    } else {
      if (moreBtn && nav.contains(moreBtn)) moreBtn.remove();
      if (moreMenu) moreMenu.hidden = true;
    }
  }
  function populateMenu(hiddenTabs) {
    if (!moreMenu) return;
    moreMenu.innerHTML = '';
    hiddenTabs.forEach(t => {
      const it = document.createElement('button'); it.type = 'button'; it.className = 'sbh-item';
      it.innerHTML = t.innerHTML;
      it.addEventListener('click', () => { moreMenu.hidden = true; t.click(); });
      moreMenu.appendChild(it);
    });
  }
  function posMenu() {
    if (!moreBtn || !moreMenu) return;
    const r = moreBtn.getBoundingClientRect();
    moreMenu.style.top = (r.bottom + 4) + 'px';
    moreMenu.style.left = Math.max(8, r.right - moreMenu.offsetWidth) + 'px';
  }

  /* ---------------------------------------------------------------- 2. chapter data extraction */
  function chapterInfo() {
    const P = window.SBPageTabs;
    const cur = P && P.chapterNow && P.chapterNow();
    const ch = (cur && cur.ch) || {};
    const clsId = (cur && cur.cls) || (window.state && window.state.selectedClass) || 'cls9';
    const subjId = (cur && cur.subj) || (window.state && (window.state.activeSubject || window.state.currentSubject)) || 'math';
    const fullSubjId = subjId.startsWith('cls') ? subjId : `${clsId}-${subjId}`;

    const num = ch.number || ch.num || ((cur && cur.idx >= 0) ? (cur.idx + 1) : 1);
    const title = ch.title || ch.name || `Unit ${num}`;
    const urduTitle = ch.urduTitle || ch.ur || ch.titleUr || '';
    const pageRange = ch.pageRange || (ch.pages ? `Pages ${ch.pages}` : '');
    const weightage = ch.weightage || (ch.examWeightage ? `${ch.examWeightage}%` : '');

    return { ch, clsId, subjId, fullSubjId, num, title, urduTitle, pageRange, weightage, idx: (cur && cur.idx >= 0) ? cur.idx : (num - 1) };
  }

  /* ---------------------------------------------------------------- 3. labels of the open chapter (read from the reader's own header) */
  const SUBJ_IC = [[/math/, '∑'], [/phy/, '⚛️'], [/chem/, '⚗️'], [/bio/, '🧬'], [/sci/, '🔬'], [/eng/, 'Aa'], [/urdu/, 'اُ'], [/pashto|psh/, 'پ'], [/arab/, 'ع'], [/isl|quran/, '☪️'], [/comp|cs\b|ict/, '💻'], [/geo/, '🌍'], [/hist|pak|civic|social/, '🏛️'], [/econ|stat/, '📊'], [/draw|art/, '🎨'], [/hpe|health/, '🏃']];
  function labels() {
    const info = chapterInfo();
    const q = s => { const e = document.querySelector('.math-compact-header-bar ' + s); return e ? e.textContent.replace(/\s+/g, ' ').trim() : ''; };
    const clsNo = String(info.clsId).replace(/\D/g, '');
    const pill = q('.mch-class-pill');
    const subjName = pill ? pill.replace(/^Class\s*\S+\s*[·•-]\s*/i, '') : String(info.subjId).replace(/^cls\d+v?-/, '').replace(/^\w/, c => c.toUpperCase());
    const unit = q('.mch-unit-pill') || ('Unit ' + info.num);
    const title = q('.mch-title') || info.title;
    const urdu = q('.mch-urdu') || info.urduTitle || '';
    const key = String(info.fullSubjId).toLowerCase();
    const icon = (SUBJ_IC.find(([rx]) => rx.test(key)) || [0, '📖'])[1];
    return {info, clsNo, subjName, unit, title, urdu, icon, classLine: (clsNo ? 'Class ' + clsNo + ' · ' : '') + subjName};
  }

  /* ---------------------------------------------------------------- 4. the download window */
  const EDITIONS = {
    book_only: {name: 'Only Book', tag: 'Practice Edition', desc: 'The lesson pages and the exercises without answers, for self practice.', chips: ['Lesson pages', 'Exercises', 'No answers'],
      c: '#0284c7', d: '#075985', t: '#e0f2fe', icon: '<path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5z"/><path d="M4 20.5A2.5 2.5 0 0 0 6.5 23H20v-5"/><path d="M8 7h8M8 11h6"/>'},
    with_answers: {name: 'Book with Answers', tag: 'Solved Edition', desc: 'Every lesson page plus the exercises with their step-by-step solutions.', chips: ['Lesson pages', 'Solved exercises', 'Answers'],
      c: '#16a34a', d: '#166534', t: '#dcfce7', icon: '<path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5z"/><path d="M4 20.5A2.5 2.5 0 0 0 6.5 23H20v-5"/><path d="m8.5 10.5 2.2 2.2 4.8-4.8"/>'},
    with_slos: {name: 'Only SLO Based', tag: 'Conceptual Q&A', desc: 'Board SLO questions of this chapter: MCQs, short and long questions, with answers.', chips: ['MCQs', 'Short questions', 'Long questions'],
      c: '#7c3aed', d: '#5b21b6', t: '#ede9fe', icon: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1.4" fill="currentColor"/>'},
    // just the chapter's exercise (its questions) with their answers and solutions, no lesson pages (Irfan, 2026-11-22)
    ex_answers: {name: 'Only Exercise with Answers', tag: 'Exercise Edition', desc: 'Only the exercise of this chapter, every question with its answer and step-by-step solution.', chips: ['Exercise only', 'Answers', 'Solutions'],
      c: '#ea580c', d: '#9a3412', t: '#ffedd5', icon: '<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 3.5h6v2.5H9z"/><path d="m8.5 12 1.6 1.6 3-3"/><path d="M14.5 12.5H16M8.5 17h7"/>'}
  };
  const SVG = (inner, w) => `<svg viewBox="0 0 24 24" width="${w || 22}" height="${w || 22}" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${inner}</svg>`;
  const IC_DL = '<path d="M12 4v11"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/>';
  const IC_EYE = '<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>';
  const IC_X = '<path d="M6 6l12 12M18 6 6 18"/>';

  const CSS = `
  .sbdl-ov{position:fixed;inset:0;z-index:2147483100;display:flex;align-items:center;justify-content:center;padding:16px;background:rgba(15,23,42,.62);backdrop-filter:blur(5px);-webkit-backdrop-filter:blur(5px);opacity:0;transition:opacity .2s ease}
  .sbdl-ov[hidden]{display:none}
  .sbdl-ov.on{opacity:1}
  .sbdl-dlg{position:relative;width:100%;max-width:560px;max-height:calc(100vh - 32px);overflow:auto;background:#fff;border-radius:20px;box-shadow:0 30px 80px -20px rgba(2,6,23,.55),0 0 0 1px rgba(15,23,42,.06);font-family:system-ui,-apple-system,'Segoe UI',Roboto,Arial,sans-serif;color:#0f172a;transform:translateY(14px) scale(.97);transition:transform .26s cubic-bezier(.2,.9,.3,1.2)}
  .sbdl-ov.on .sbdl-dlg{transform:none}
  .sbdl-hd{position:relative;display:flex;gap:16px;align-items:center;padding:20px 56px 20px 20px;background:radial-gradient(120% 140% at 100% 0,#0ea5e9 0,rgba(14,165,233,0) 55%),linear-gradient(135deg,#0b2056 0%,#1e3a8a 60%,#1d4ed8 100%);color:#fff;overflow:hidden}
  .sbdl-hd::after{content:"";position:absolute;right:-40px;bottom:-60px;width:180px;height:180px;border-radius:50%;background:rgba(255,255,255,.06)}
  .sbdl-cover{position:relative;flex:0 0 auto;width:62px;height:82px;border-radius:4px 10px 10px 4px;background:linear-gradient(160deg,#38bdf8,#2563eb 55%,#1e40af);box-shadow:0 10px 22px -6px rgba(0,0,0,.55),inset 6px 0 0 rgba(0,0,0,.18);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px}
  .sbdl-cover::before{content:"";position:absolute;left:10px;top:8px;bottom:8px;width:1px;background:rgba(255,255,255,.35)}
  .sbdl-cover-ic{font-size:1.45rem;font-weight:800;line-height:1;color:#fff;text-shadow:0 2px 4px rgba(0,0,0,.25)}
  .sbdl-cover-no{white-space:nowrap;font-size:.62rem;font-weight:800;letter-spacing:.06em;text-transform:uppercase;background:rgba(255,255,255,.22);padding:1px 6px;border-radius:999px}
  .sbdl-hd-tx{position:relative;z-index:1;min-width:0}
  .sbdl-eyebrow{display:inline-flex;align-items:center;gap:6px;font-size:.72rem;font-weight:700;letter-spacing:.04em;text-transform:uppercase;color:#bae6fd}
  .sbdl-eyebrow b{background:#38bdf8;color:#082f49;border-radius:999px;padding:1px 8px;letter-spacing:0}
  .sbdl-title{margin:6px 0 0;font-size:1.22rem;line-height:1.3;font-weight:800;color:#fff}
  .sbdl-ur{margin-top:2px;font-family:'Noto Nastaliq Urdu','Jameel Noori Nastaleeq','Noto Naskh Arabic',serif;font-size:1.05rem;line-height:1.9;color:#e0f2fe;text-align:start}
  .sbdl-x{position:absolute;z-index:2;top:14px;right:14px;width:34px;height:34px;border:0;border-radius:50%;background:rgba(255,255,255,.14);color:#fff;display:flex;align-items:center;justify-content:center;cursor:pointer;transition:background .15s}
  .sbdl-x:hover{background:rgba(255,255,255,.28)}
  .sbdl-body{padding:18px 20px 20px}
  .sbdl-lead{display:flex;flex-wrap:wrap;align-items:baseline;justify-content:space-between;gap:4px 12px;margin:0 0 12px}
  .sbdl-lead h4{margin:0;font-size:.98rem;font-weight:800;color:#0b2056}
  .sbdl-lead span{font-size:.76rem;color:#64748b}
  .sbdl-opts{display:flex;flex-direction:column;gap:10px}
  .sbdl-opt{position:relative;display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:center;gap:14px;padding:14px;border-radius:14px;background:#fff;border:1.5px solid #e2e8f0;cursor:pointer;transition:border-color .15s,box-shadow .15s,transform .15s;opacity:0;animation:sbdl-in .35s ease forwards}
  .sbdl-opt:nth-child(2){animation-delay:.05s}.sbdl-opt:nth-child(3){animation-delay:.1s}
  .sbdl-opt::before{content:"";position:absolute;left:-1.5px;top:14px;bottom:14px;width:4px;border-radius:0 4px 4px 0;background:var(--c)}
  .sbdl-opt:hover{border-color:var(--c);box-shadow:0 10px 24px -14px var(--c);transform:translateY(-1px)}
  .sbdl-opt:focus-within{border-color:var(--c)}
  .sbdl-ic{width:46px;height:46px;border-radius:12px;background:var(--t);color:var(--d);display:flex;align-items:center;justify-content:center}
  .sbdl-ot{display:flex;flex-wrap:wrap;align-items:center;gap:4px 8px;font-size:.98rem;font-weight:800;color:#0f172a}
  .sbdl-ot em{font-style:normal;font-size:.68rem;font-weight:800;letter-spacing:.03em;text-transform:uppercase;color:var(--d);background:var(--t);padding:2px 8px;border-radius:999px}
  .sbdl-od{margin-top:3px;font-size:.8rem;line-height:1.45;color:#475569}
  .sbdl-tags{display:flex;flex-wrap:wrap;gap:4px;margin-top:7px}
  .sbdl-tags span{font-size:.68rem;font-weight:700;color:#475569;background:#f1f5f9;border-radius:6px;padding:2px 7px}
  .sbdl-act{display:flex;gap:6px}
  .sbdl-view,.sbdl-get{height:40px;border-radius:10px;font:800 .84rem system-ui,-apple-system,'Segoe UI',sans-serif;cursor:pointer;display:inline-flex;align-items:center;justify-content:center;gap:6px;transition:filter .15s,background .15s}
  .sbdl-view{padding:0 14px;border:0;background:var(--c);color:#fff;box-shadow:0 6px 14px -8px var(--c)}
  .sbdl-view:hover{filter:brightness(1.08)}
  .sbdl-get{width:40px;padding:0;border:1.5px solid var(--c);background:#fff;color:var(--c)}
  .sbdl-get:hover{background:var(--t)}
  .sbdl-opt.busy .sbdl-view{pointer-events:none;opacity:.75}
  .sbdl-get.sbdl-get-l{width:auto;padding:0 16px;gap:8px;background:var(--c);color:#fff;border:0;box-shadow:0 6px 14px -8px var(--c)}
  .sbdl-get.sbdl-get-l:hover{filter:brightness(1.08);background:var(--c)}
  .sbdl-opt.busy .sbdl-get{pointer-events:none;opacity:.75}
  .sbdl-ostatus{grid-column:1/-1;display:flex;align-items:center;gap:10px;padding:9px 12px;border-radius:10px;font-size:.8rem;font-weight:700;background:var(--t);color:var(--d)}
  .sbdl-ostatus[hidden]{display:none}
  .sbdl-ostatus.err{background:#fef2f2;color:#991b1b}
  .sbdl-ostatus.ok{background:#dcfce7;color:#14532d}
  .sbdl-viewer.sbdl-silent{opacity:0!important;pointer-events:none!important}
  .sbdl-status{margin-top:12px;padding:10px 12px;border-radius:10px;font-size:.8rem;font-weight:600;display:flex;align-items:center;gap:10px;background:#eff6ff;color:#1e40af;border:1px solid #bfdbfe}
  .sbdl-status[hidden]{display:none}
  .sbdl-status.err{background:#fef2f2;color:#991b1b;border-color:#fecaca}
  .sbdl-spin{flex:0 0 auto;width:16px;height:16px;border-radius:50%;border:2.5px solid currentColor;border-right-color:transparent;animation:sbdl-rot .8s linear infinite}
  .sbdl-foot{display:flex;flex-wrap:wrap;justify-content:space-between;gap:6px 12px;margin-top:14px;padding-top:12px;border-top:1px dashed #e2e8f0;font-size:.72rem;color:#64748b}
  .sbdl-foot b{color:#16a34a}
  @keyframes sbdl-in{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}
  @keyframes sbdl-rot{to{transform:rotate(360deg)}}
  @media (max-width:560px){
    .sbdl-ov{align-items:flex-end;padding:0}
    .sbdl-dlg{max-width:none;max-height:92vh;border-radius:20px 20px 0 0;transform:translateY(40px)}
    .sbdl-hd{padding:18px 52px 16px 16px;gap:12px}
    .sbdl-hd::before{content:"";position:absolute;left:50%;top:6px;width:38px;height:4px;margin-left:-19px;border-radius:4px;background:rgba(255,255,255,.35)}
    .sbdl-cover{width:50px;height:66px}
    .sbdl-cover-ic{font-size:1.15rem}
    .sbdl-cover-no{font-size:.5rem;white-space:nowrap;padding:1px 4px}
    .sbdl-title{font-size:1.05rem}
    .sbdl-body{padding:14px 14px 18px}
    .sbdl-opt{grid-template-columns:auto minmax(0,1fr);gap:10px 12px;padding:12px}
    .sbdl-act{grid-column:1/-1}
    .sbdl-view{flex:1}
    .sbdl-get.sbdl-get-l{flex:1}
    .sbdl-ic{width:40px;height:40px}
  }
  @media (prefers-reduced-motion:reduce){.sbdl-ov,.sbdl-dlg,.sbdl-opt{transition:none;animation:none;opacity:1}}

  /* ---- the PDF downloads tray (PDFs made in the background) ---- */
  .sbdl-tray{position:fixed;left:16px;bottom:16px;z-index:2147483050;width:320px;max-width:calc(100vw - 24px);background:#fff;border-radius:16px;box-shadow:0 18px 50px -12px rgba(2,6,23,.5),0 0 0 1px rgba(15,23,42,.08);font-family:system-ui,-apple-system,'Segoe UI',Roboto,Arial,sans-serif;color:#0f172a;overflow:hidden;animation:sbdl-in .2s ease}
  .sbdl-tray[hidden]{display:none}
  .sbdl-tray-h{display:flex;align-items:center;gap:8px;padding:10px 14px;background:linear-gradient(135deg,#0b2056,#1d4ed8);color:#fff;cursor:pointer;user-select:none}
  .sbdl-tray-h b{font-size:.86rem;flex:1}
  .sbdl-tray-h span{font-size:.72rem;color:#bfdbfe;font-weight:700}
  .sbdl-tray-h i{font-style:normal;transition:transform .2s}
  .sbdl-tray.min .sbdl-tray-h i{transform:rotate(180deg)}
  .sbdl-tray.min .sbdl-tray-l{display:none}
  .sbdl-tray-l{max-height:46vh;overflow:auto}
  .sbdl-job{position:relative;padding:10px 14px 10px 17px;border-top:1px solid #f1f5f9}
  .sbdl-job::before{content:"";position:absolute;left:0;top:10px;bottom:10px;width:4px;border-radius:0 4px 4px 0;background:var(--c)}
  .sbdl-job-t{font-size:.84rem;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;padding-right:26px}
  .sbdl-job-s{font-size:.74rem;color:#475569;margin-top:2px}
  .sbdl-job-s b{color:var(--c)}
  .sbdl-job.done .sbdl-job-s span{color:#15803d;font-weight:700}
  .sbdl-job.err .sbdl-job-s span{color:#b91c1c;font-weight:700}
  .sbdl-job.off{opacity:.6}
  .sbdl-job-bar{height:6px;border-radius:6px;background:#e2e8f0;margin-top:7px;overflow:hidden}
  .sbdl-job-bar i{display:block;height:100%;width:0;border-radius:6px;background:var(--c);transition:width .3s ease}
  .sbdl-job.wait .sbdl-job-bar i{width:0!important}
  .sbdl-job-a{display:flex;gap:6px;margin-top:6px}
  .sbdl-job-a:not(:has(button:not(.sbdl-job-x))){margin:0;height:0}
  .sbdl-job-a button{display:inline-flex;align-items:center;gap:5px;border:0;border-radius:8px;padding:5px 10px;font:800 .74rem system-ui,sans-serif;cursor:pointer;background:var(--c);color:#fff}
  .sbdl-job-a .sbdl-job-x{position:absolute;right:10px;top:8px;width:24px;height:24px;padding:0;justify-content:center;background:#f1f5f9;color:#475569;border-radius:50%}
  .sbdl-vbar button.sbdl-vbusy{background:#1e40af;cursor:default;opacity:1}
  .sbdl-vbusy .sbdl-spin{width:13px;height:13px;border-width:2px}
  @media print{.sbdl-tray{display:none!important}}
  @media (max-width:560px){.sbdl-tray{left:8px;right:8px;width:auto;max-width:none;bottom:calc(72px + env(safe-area-inset-bottom,0px))}}

  /* ---- the page view (and the PDF made from it) ---- */
  .sbdl-viewer{position:fixed;inset:0;z-index:2147483000;display:flex;flex-direction:column;background:#525659}
  .sbdl-viewer[hidden]{display:none}
  .sbdl-viewer :is(.sb-fs-btn,.sb-rail-btn,.sbl-tools,.sb-pt,.bk-nav,.sbct-dl,.sh-bar,.sh-help,.m6-help,.m5-help,.m7-help,.m8-help,.m11-help){display:none!important}
  html.sbdl-viewing,html.sbdl-viewing body{overflow:hidden}
  .sbdl-vbar{flex:0 0 auto;display:flex;align-items:center;gap:12px;padding:8px 12px;background:#0f172a;color:#fff;font-family:system-ui,-apple-system,'Segoe UI',sans-serif;box-shadow:0 2px 12px rgba(0,0,0,.35)}
  .sbdl-vbar img{width:30px;height:30px;object-fit:contain}
  .sbdl-vt{min-width:0;flex:1}
  .sbdl-vt b{display:block;font-size:.92rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .sbdl-vt span{display:block;font-size:.72rem;color:#94a3b8;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .sbdl-vbar button{height:36px;border:0;border-radius:9px;padding:0 14px;font:800 .84rem system-ui,sans-serif;cursor:pointer;display:inline-flex;align-items:center;gap:6px}
  .sbdl-vsave{background:#16a34a;color:#fff}
  .sbdl-vclose{background:#334155;color:#fff}
  .sbdl-vscroll{flex:1 1 auto;overflow:auto;-webkit-overflow-scrolling:touch;padding:18px 12px 40px}
  @media (max-width:560px){.sbdl-sheet{padding:14px}.sbdl-brand{flex-wrap:wrap;gap:10px;padding:14px}.sbdl-brand img{width:42px;height:42px}.sbdl-brand-tx{flex:1 1 60%}.sbdl-brand-t{font-size:1.2rem}.sbdl-brand-ed{flex:1 1 100%;display:flex;gap:6px;align-items:center;justify-content:center}.sbdl-brand-ed br{display:none}}
  @media (max-width:560px){.sbdl-vbar{gap:8px;padding:6px 8px}.sbdl-vbar img{display:none}.sbdl-vsave .sbdl-lbl-long{display:none}.sbdl-vscroll{padding:10px 6px 30px}}

  .sbdl-doc{max-width:860px;margin:0 auto;color:#111827;font-family:Arial,'Segoe UI',system-ui,sans-serif}
  .sbdl-doc *{-webkit-print-color-adjust:exact;print-color-adjust:exact}
  .sbdl-sheet{background:#fff;border-radius:6px;box-shadow:0 10px 30px rgba(0,0,0,.35);margin:0 0 18px;padding:26px 30px;overflow:hidden}
  .sbdl-brand{display:flex;align-items:center;gap:16px;padding:20px 24px;border-radius:14px;color:#fff;background:radial-gradient(120% 160% at 100% 0,#0ea5e9 0,rgba(14,165,233,0) 55%),linear-gradient(135deg,#0b2056,#1e3a8a 60%,#1d4ed8)}
  .sbdl-brand img{width:56px;height:56px;object-fit:contain;background:rgba(255,255,255,.12);border-radius:14px;padding:6px}
  .sbdl-brand-tx{flex:1;min-width:0}
  .sbdl-brand-k{font-size:.72rem;font-weight:800;letter-spacing:.08em;text-transform:uppercase;color:#bae6fd}
  .sbdl-brand-t{margin:4px 0 0;font-size:1.5rem;font-weight:900;line-height:1.25}
  .sbdl-brand-ur{font-family:'Noto Nastaliq Urdu','Jameel Noori Nastaleeq','Noto Naskh Arabic',serif;font-size:1.2rem;line-height:2;color:#e0f2fe}
  .sbdl-brand-ed{flex:0 0 auto;text-align:center;background:#fff;color:var(--d);border-radius:12px;padding:8px 12px;font-weight:800;font-size:.8rem;line-height:1.3;box-shadow:inset 0 0 0 2px var(--c)}
  .sbdl-brand-ed small{display:block;font-size:.66rem;color:#64748b;font-weight:700;text-transform:uppercase;letter-spacing:.05em}
  .sbdl-meta{display:flex;flex-wrap:wrap;gap:6px 16px;margin:12px 2px 0;font-size:.78rem;color:#475569}
  .sbdl-meta b{color:#0f172a}
  .sbdl-toc{margin:14px 0 0;display:flex;flex-wrap:wrap;gap:8px}
  .sbdl-toc span{font-size:.78rem;font-weight:700;padding:5px 10px;border-radius:8px;background:var(--t);color:var(--d)}
  .sbdl-part{margin:0 0 18px}
  .sbdl-part-h{display:flex;align-items:center;gap:10px;margin:0 0 12px;padding:10px 16px;border-radius:10px;background:#fff;border-left:6px solid var(--pc,#16a34a);box-shadow:0 6px 18px rgba(0,0,0,.25);font:800 1.02rem Arial,'Segoe UI',sans-serif;color:#0f172a}
  .sbdl-part-h small{margin-inline-start:auto;font-size:.72rem;font-weight:700;color:#64748b}
  .sbdl-end{margin:6px 0 0;text-align:center;font-size:.78rem;color:#cbd5e1}
  /* the captured reader content: every wrapper stays as wide as the sheet and as tall as its content */
  .sbdl-doc .sbdl-chain{display:block!important;position:static!important;width:auto!important;max-width:none!important;height:auto!important;min-height:0!important;max-height:none!important;overflow:visible!important;margin:0!important;padding:0!important;border:0!important;box-shadow:none!important;background:transparent!important;grid-template-columns:none!important;transform:none!important}
  .sbdl-doc .bk-wrap{margin:0 0 18px!important;content-visibility:visible!important;contain:none!important;display:block!important}
  .sbdl-doc .bk-spread{display:block!important;height:auto!important;min-height:0!important;max-width:none!important;overflow:visible!important;background:none!important;box-shadow:none!important;border-radius:0!important}
  .sbdl-doc .bk-spread::before{display:none!important}
  .sbdl-doc .bk-spread>.bk-page,.sbdl-doc .bk-wrap .bk-page:not(.bk-ex-in){height:auto!important;min-height:0!important;max-height:none!important;overflow:visible!important;margin:0 0 18px!important;padding:26px 30px 22px!important;background:#fff!important;border-radius:6px!important;box-shadow:0 10px 30px rgba(0,0,0,.35)!important}
  .sbdl-doc .bk-blank{display:none!important}
  /* the page-number bar sits at the foot of the page card (the reader moves it in the page, so it is placed here, not by order) */
  html body .sbdl-doc .bk-wrap .bk-page:not(.bk-ex-in){position:relative!important;padding-bottom:78px!important}
  html body .sbdl-doc .bk-wrap .bk-page>.bk-foot{position:absolute!important;left:24px!important;right:24px!important;bottom:18px!important;top:auto!important;margin:0!important;z-index:2}
  .sbdl-doc .sb-cslo-page{max-width:none!important;margin:0 0 18px!important;box-shadow:0 10px 30px rgba(0,0,0,.35)!important}
  .sbdl-doc .bk-ex-sheet{margin:0 0 18px!important}
  .sbdl-doc .math-topic-card,.sbdl-doc .para-card,.sbdl-doc .sb-pgcard{background:#fff;border-radius:6px;box-shadow:0 10px 30px rgba(0,0,0,.35);margin:0 0 18px!important;max-height:none!important;overflow:visible!important}
  .sbdl-doc .math-accordion-body,.sbdl-doc .topic-content,.sbdl-doc .para-card-body{display:block!important;max-height:none!important;height:auto!important;overflow:visible!important}
  .sbdl-doc .sbq-opt input,.sbdl-doc input[type=checkbox],.sbdl-doc input[type=radio]{display:none!important}
  .sbdl-doc .sbq-opt.sbdl-ok{background:#dcfce7!important;border-color:#16a34a!important;color:#14532d!important;font-weight:700}
  .sbdl-doc .sbq-opt.sbdl-ok .sbq-l{background:#16a34a!important;color:#fff!important}
  .sbdl-doc .sb-solve:not(:empty),.sbdl-doc .c12x-a:not(:empty){display:block!important}
  .sbdl-doc.sbdl-noans :is(.sb-ans,.sb-solve,.c12x-ans,.c12x-a,.m6-pans,.m6-ans,.sbq-exp){display:none!important}
  .sbdl-doc [contenteditable]{outline:0}
  .sbdl-doc img{max-width:100%;height:auto}
  .sbdl-doc .bk-page{box-sizing:border-box;width:auto!important;max-width:100%!important;display:block!important}
  /* the reader's two facing question pages read as one page here */
  .sbdl-doc .sb-cslo-pages{display:block!important}
  .sbdl-doc .sb-cslo-pages::before{display:none!important}
  .sbdl-doc :is(.sb-cslo-p1,.sb-cslo-p2){background:#fff!important}
  .sbdl-doc .sb-cslo-p2{padding-top:0!important}
  .sbdl-doc .sb-cslo-more{display:none!important}
  /* step-by-step solutions: the reader's panel, tighter on paper */
  .sbdl-doc .sb-solve{margin:.35rem 0 .6rem!important;box-shadow:none!important;font-size:.9rem!important;line-height:1.5!important;border-radius:10px!important}
  .sbdl-doc .sbs-top,.sbdl-doc .sbs-teacher{display:none!important}
  .sbdl-doc .sbs-body{padding:.3rem .6rem .45rem!important}
  .sbdl-doc .sbs-step{margin:.1rem 0!important;padding-block:.15rem!important;padding-inline:2rem .3rem!important}
  .sbdl-doc .sbs-step::before{top:.2rem!important;width:1.2rem!important;height:1.2rem!important}
  .sbdl-doc .sbs-h{display:inline!important;margin:0 .4rem 0 0!important}
  .sbdl-doc .sbs-say{display:inline;min-height:0!important}
  .sbdl-doc .sbs-final{margin-top:.3rem!important}
  .sbdl-doc .sbs-line{padding:.2rem .6rem!important}
  .sbdl-doc table{max-width:100%}

  @media print{
    html.sbdl-printing,html.sbdl-printing body{background:#fff!important;height:auto!important;overflow:visible!important}
    html.sbdl-printing body>*:not(#sbdlViewer){display:none!important}
    html.sbdl-printing #sbdlViewer{position:static!important;display:block!important;background:#fff!important;inset:auto!important;opacity:1!important}
    html.sbdl-printing #sbdlViewer .sbdl-vbar{display:none!important}
    html.sbdl-printing #sbdlViewer .sbdl-vscroll{overflow:visible!important;padding:0!important;height:auto!important}
    html.sbdl-printing .sbdl-doc{max-width:none!important;margin:0!important;zoom:.86}
    html.sbdl-printing .sbdl-sheet,html.sbdl-printing .sbdl-doc .sb-cslo-page,html.sbdl-printing .sbdl-doc .math-topic-card,html.sbdl-printing .sbdl-doc .para-card,html.sbdl-printing .sbdl-doc .sb-pgcard{box-shadow:none!important;border:1px solid #e2e8f0!important}
    html.sbdl-printing .sbdl-doc .bk-spread>.bk-page,html.sbdl-printing .sbdl-doc .bk-wrap .bk-page:not(.bk-ex-in){box-shadow:none!important;border:1px solid #e2e8f0!important;padding:14px 18px 74px!important;margin:0 0 10px!important}
    html.sbdl-printing .sbdl-doc .bk-page.sbdl-pb{break-before:page;page-break-before:always}
    html.sbdl-printing .sbdl-sheet{padding:0!important;border:0!important;margin:0 0 10px!important}
    html.sbdl-printing .sbdl-part{break-before:page;page-break-before:always;margin:0!important}
    html.sbdl-printing .sbdl-cover-sheet+.sbdl-part{break-before:auto;page-break-before:auto}
    html.sbdl-printing .sbdl-part-h{box-shadow:none!important;border:1px solid #e2e8f0;border-left:6px solid var(--pc,#16a34a);break-after:avoid;page-break-after:avoid}
    html.sbdl-printing .sbdl-doc .bk-wrap{margin:0!important}
    html.sbdl-printing .sbdl-doc .sb-cslo-page,html.sbdl-printing .sbdl-doc .bk-ex-sheet{margin:0 0 10px!important;break-inside:auto}
    html.sbdl-printing .sbdl-doc .sb-cslo-pages{display:block!important}
    html.sbdl-printing .sbdl-doc :is(.m6-fig,figure,img,svg,tr,.sbs-step,.sbs-li,.sbq-opt,.c12x-q,.katex-display,.sbs-final){break-inside:avoid;page-break-inside:avoid}
    html.sbdl-printing .sbdl-doc :is(h1,h2,h3,h4,.m6-h3,.m6-h4,.c12x-h,.c12x-band,.m6-exercise-t,.bk-unit-banner){break-after:avoid;page-break-after:avoid}
    html.sbdl-printing .sbdl-end{display:none}
  }
  `;
  function addCss() { if (document.getElementById('sbdl-css')) return; const s = document.createElement('style'); s.id = 'sbdl-css'; s.textContent = CSS; document.head.appendChild(s); }

  let modalEl = null;
  function ensureModal() {
    if (modalEl) return modalEl;
    addCss();
    modalEl = document.createElement('div');
    modalEl.id = 'sbChapterDownloadModal';
    modalEl.className = 'sbdl-ov';
    modalEl.hidden = true;
    modalEl.innerHTML = `
      <div class="sbdl-dlg" role="dialog" aria-modal="true" aria-labelledby="sbdlTitle">
        <div class="sbdl-hd">
          <div class="sbdl-cover" aria-hidden="true"><span class="sbdl-cover-ic" data-f="icon"></span><span class="sbdl-cover-no" data-f="cls"></span></div>
          <div class="sbdl-hd-tx">
            <div class="sbdl-eyebrow"><span data-f="classLine"></span><b data-f="unit"></b></div>
            <h3 class="sbdl-title" id="sbdlTitle" data-f="title"></h3>
            <div class="sbdl-ur" dir="rtl" lang="ur" data-f="urdu"></div>
          </div>
          <button type="button" class="sbdl-x" data-act="close" aria-label="Close">${SVG(IC_X, 18)}</button>
        </div>
        <div class="sbdl-body">
          <div class="sbdl-lead"><h4>Open &amp; read this chapter as a PDF</h4><span>A4 pages · same look as the reader</span></div>
          <div class="sbdl-opts">
            ${Object.keys(EDITIONS).map(k => { const e = EDITIONS[k]; return `
            <div class="sbdl-opt" data-mode="${k}" style="--c:${e.c};--d:${e.d};--t:${e.t}" tabindex="-1">
              <span class="sbdl-ic">${SVG(e.icon, 24)}</span>
              <div class="sbdl-otx">
                <div class="sbdl-ot">${esc(e.name)} <em>${esc(e.tag)}</em></div>
                <div class="sbdl-od">${esc(e.desc)}</div>
                <div class="sbdl-tags">${e.chips.map(c => `<span>${esc(c)}</span>`).join('')}</div>
              </div>
              <div class="sbdl-act">
                <button type="button" class="sbdl-get sbdl-get-l" data-act="get" title="Download PDF" aria-label="Download ${esc(e.name)} PDF">${SVG(IC_DL, 18)} Download PDF</button>
              </div>
              <div class="sbdl-ostatus" role="status" aria-live="polite" hidden></div>
            </div>`; }).join('')}
          </div>
          <div class="sbdl-status" role="status" aria-live="polite" hidden></div>
          <div class="sbdl-foot"><span>Official KPK Textbook Board curriculum · single chapter</span><b>✓ Same pages as the reader</b></div>
        </div>
      </div>`;
    modalEl.addEventListener('click', e => {
      if (e.target === modalEl) { closeDownloadModal(); return; }
      const act = e.target.closest('[data-act]');
      const opt = e.target.closest('.sbdl-opt');
      if (act && act.dataset.act === 'close') { closeDownloadModal(); return; }
      if (opt) handleChapterPdf(opt.dataset.mode, true);
    });
    document.addEventListener('keydown', e => { if (e.key === 'Escape' && modalEl && !modalEl.hidden && !busy) closeDownloadModal(); });
    document.body.appendChild(modalEl);
    return modalEl;
  }

  let before = null;           // a chapter picked from the book's list: opened in the reader (under this window) only when its PDF is made
  function openChapterDownloadModal(opts) {
    opts = opts || {};
    before = typeof opts.before === 'function' ? opts.before : null;
    const L = Object.assign({}, labels());
    ['unit', 'title', 'urdu'].forEach(k => { if (opts[k] != null) L[k] = opts[k]; });
    const m = ensureModal();
    m.querySelectorAll('.sbdl-ostatus').forEach(n => { n.hidden = true; n.innerHTML = ''; });
    const set = (f, v) => m.querySelectorAll(`[data-f="${f}"]`).forEach(el => { el.textContent = v; el.hidden = !v; });
    set('icon', L.icon); set('cls', L.clsNo ? 'Class ' + L.clsNo : ''); set('classLine', L.classLine); set('unit', L.unit); set('title', L.title); set('urdu', L.urdu && L.urdu !== L.title ? L.urdu : '');
    status('');
    m.hidden = false;
    requestAnimationFrame(() => requestAnimationFrame(() => m.classList.add('on')));
    const first = m.querySelector('.sbdl-get'); if (first) setTimeout(() => { try { first.focus({preventScroll: true}); } catch (e) { /* focus is optional */ } }, 60);
  }
  function closeDownloadModal() {
    if (!modalEl || busy) return;
    modalEl.classList.remove('on');
    setTimeout(() => { if (!modalEl.classList.contains('on')) modalEl.hidden = true; }, 200);
  }
  let activeMode = '';
  function status(html, err, ok) {
    const n = modalEl && (activeMode && modalEl.querySelector(`.sbdl-opt[data-mode="${activeMode}"] .sbdl-ostatus`) || modalEl.querySelector('.sbdl-status'));
    if (n) { n.hidden = !html; n.classList.toggle('err', !!err); n.classList.toggle('ok', !!ok); n.innerHTML = html || ''; }
    try { if (window.SBHost && typeof window.SBHost.onAction === 'function') window.SBHost.onAction('pdfStatus', JSON.stringify({text: String(html || '').replace(/<[^>]*>/g, '').trim(), err: !!err, ok: !!ok})); } catch (e) { /* the app's own screen only */ }
  }

  /* ---------------------------------------------------------------- 5. the reader's own pages, gathered for the page view / PDF
   * The PDF is made from the very pages the reader draws (same page cards, fonts, colours, Urdu text, tables, figures and maths), only without
   * the tabs, bars and buttons around them: each tab the edition needs is drawn in the reader for a moment (under this window), copied, and
   * the tab the student was on is put back. */
  const wait = ms => new Promise(r => setTimeout(r, ms));
  const tabBox = () => document.getElementById('subjTabContent') || document.getElementById('mathTabContent');
  const TAB_RX = {lesson: /^lessons?$/, exercise: /^exercises?$/, slos: /^slos?$/};
  const tabBtn = kind => [...document.querySelectorAll('.math-top-tab[data-tab], .math-tab-btn[data-tab]')].find(b => TAB_RX[kind].test(b.dataset.tab || ''));
  const busyText = box => /Loading the solution|Loading…/.test(box.textContent || '');
  async function settle(box, max) {
    let last = -1, same = 0;
    const t0 = Date.now();
    await wait(220);
    while (Date.now() - t0 < (max || 6000)) {
      const n = box.innerHTML.length;
      if (n === last && !busyText(box)) { if (++same >= 2) return; } else same = 0;
      last = n;
      await wait(180);
    }
  }
  async function showTab(kind) {
    let b = tabBtn(kind);
    if (!b) return null;
    b.click();
    let box = tabBox();
    if (box) await settle(box);
    // the app's page can put its own tab back a moment after a chapter opens (reader_bridge.js): the tab is asked for again until it stays
    for (let i = 0; i < 4; i++) {
      await wait(250);
      b = tabBtn(kind);
      if (!b || b.classList.contains('active')) break;
      b.click();
      box = tabBox();
      if (box) await settle(box);
    }
    return box;
  }
  // folded page cards (js/sb_book_spread.js) are opened into their pages
  function unfold(box) {
    // the pages this chapter lists as its own (an opened spread can also show the facing page of the next chapter)
    const own = new Set([...box.querySelectorAll('.bk-card[data-page]')].map(c => c.dataset.page));
    box.querySelectorAll('.bk-wrap.bk-folded').forEach(sec => { const c = sec.querySelector('.bk-card'); if (c && window.SBBookCards) { try { SBBookCards.open(c); } catch (e) { /* a page that cannot open stays out */ } } });
    box.querySelectorAll('details').forEach(d => { d.open = true; });
    return own;
  }
  // every Ans of the tab is opened, so the copy carries the answers and step-by-step solutions
  async function reveal(box, step, only) {
    const btns = [...box.querySelectorAll('.sb-ans:not([aria-expanded="true"]), .c12x-ans:not([aria-expanded="true"])')].filter(b => !only || b.closest(only));
    for (let i = 0; i < btns.length; i++) {
      try { btns[i].click(); } catch (e) { /* one answer that fails stays closed */ }
      if (i % 20 === 19) { if (step) step(`Adding the answers and solutions… ${i + 1} of ${btns.length}`); await wait(0); }
    }
    if (btns.length) await settle(box, 9000);
  }
  // a clean copy: no tools, tabs, buttons or bars; the answers kept or taken out by the edition
  function copyOf(box, answers, own, only) {
    const c = box.cloneNode(true);
    c.querySelectorAll('.sbapp-hide').forEach(n => n.classList.remove('sbapp-hide'));
    c.querySelectorAll('.sbapp-page-on').forEach(n => n.classList.remove('sbapp-page-on'));
    if (own && own.size) c.querySelectorAll('.bk-page[data-key]').forEach(pg => { if (!own.has(pg.dataset.key)) pg.remove(); });
    // only these blocks (the exercise pages): everything else goes, the wrappers around them stay for their look
    if (only) {
      const keep = [...c.querySelectorAll(only)].filter(k => !(k.parentElement && k.parentElement.closest(only)));
      const inKeep = n => keep.some(k => k.contains(n));
      [...c.querySelectorAll('*')].forEach(n => { if (c.contains(n) && !inKeep(n) && !keep.some(k => n.contains(k))) n.remove(); });
      const tw = document.createTreeWalker(c, NodeFilter.SHOW_TEXT), stray = [];
      while (tw.nextNode()) if (!inKeep(tw.currentNode)) stray.push(tw.currentNode);
      stray.forEach(t => t.remove());
    }
    // a page card ends with its page number (the reader's footer bar); a page with nothing on it is left out
    c.querySelectorAll('.bk-page').forEach(pg => {
      const foot = pg.querySelector(':scope > .bk-foot');
      const body = [...pg.children].filter(k => k !== foot && !/(^|\s)sbd-/.test(k.className || '') && getComputedStyle(k).display !== 'none');
      if (!body.some(k => (k.textContent || '').trim() || k.querySelector('img,svg,table'))) { pg.remove(); return; }
      if (foot) pg.appendChild(foot);
    });
    c.querySelectorAll('script, style:not(svg style), .sbl-tools, .bk-head, .bk-cards, .bk-nav, .category-sub-tabs-bar, .sh-bar, .sh-help, .m6-tools, .m6-help, .sb-pt, .sbct-dl, .sb-fs-btn, .sb-card-fs, .math-acc-icon, .rt-size, .rt-filter, .sbx-lock, .sb-tp, .bk-fold-btn, .sbapp-hint, .cl-strip, .cl-pill, .sb-loading, [data-sbdl-skip]').forEach(n => n.remove());
    if (answers) {
      c.querySelectorAll('.sb-solve[hidden], .c12x-a[hidden], .m6-pans[hidden]').forEach(n => { if ((n.textContent || '').trim() || n.querySelector('img,svg')) n.hidden = false; });
      c.querySelectorAll('.bk-spread').forEach(n => n.classList.add('bk-ans'));
      c.querySelectorAll('.sbq[data-correct]').forEach(q => { const opts = q.querySelectorAll('.sbq-opt'); const k = +q.dataset.correct; if (opts[k]) opts[k].classList.add('sbdl-ok'); });
    } else {
      c.querySelectorAll('.sb-ans, .sb-solve, .c12x-ans, .c12x-a, .m6-pans, .m6-ans, .sbq-exp').forEach(n => n.remove());
      c.querySelectorAll('.bk-spread').forEach(n => n.classList.remove('bk-ans'));
    }
    // the Ans buttons go (their answers are open on the page); other buttons that carry a title (accordion headers) stay as plain boxes
    c.querySelectorAll('.sb-ans, .c12x-ans').forEach(n => n.remove());
    c.querySelectorAll('button').forEach(b => {
      if ((b.textContent || '').trim().length > 2 && b.querySelector('h1,h2,h3,h4,h5,span,div,b,strong')) {
        const d = document.createElement('div');
        [...b.attributes].forEach(a => { if (!/^(on|type|tabindex|aria-)/.test(a.name)) d.setAttribute(a.name, a.value); });
        while (b.firstChild) d.appendChild(b.firstChild);
        b.replaceWith(d);
      } else b.remove();
    });
    c.querySelectorAll('input, select, textarea').forEach(n => n.remove());
    // the reader's hint lines ("Click any sentence to see its translation ...") are for the screen
    c.querySelectorAll('p, div, span').forEach(n => { const t = n.textContent || ''; if (t.length < 160 && /^\s*Click any sentence to see its translation/.test(t)) n.remove(); });
    // the copy keeps no ids of the reader (svg figures keep theirs: their gradients and arrows point at them) and no click handlers
    c.querySelectorAll('[id]').forEach(n => { if (!n.closest('svg')) n.removeAttribute('id'); });
    c.querySelectorAll('[onclick], [onkeydown], [tabindex]').forEach(n => { n.removeAttribute('onclick'); n.removeAttribute('onkeydown'); n.removeAttribute('tabindex'); });
    c.querySelectorAll('[style*="max-height"], [style*="overflow"]').forEach(n => { n.style.maxHeight = 'none'; n.style.overflow = 'visible'; });
    return c.innerHTML;
  }
  // the wrappers the reader puts around a tab (their classes carry the subject's look), without their size or scroll
  const CHAIN_STYLE = 'display:block!important;position:static!important;width:auto!important;max-width:none!important;height:auto!important;min-height:0!important;max-height:none!important;overflow:visible!important;margin:0!important;padding:0!important;border:0!important;box-shadow:none!important;background:transparent!important;transform:none!important';
  function wrapLike(box, html) {
    const chain = [];
    for (let e = box; e && e !== document.body; e = e.parentElement) chain.unshift(e);
    let open = '', close = '';
    chain.forEach(e => {
      const cls = (e.className && typeof e.className === 'string' ? e.className : '').replace(/\b(sb-fs-host|sb-fs-fallback|sb-rail-open|active|hidden)\b/g, '');
      const dir = e.getAttribute('dir'), lang = e.getAttribute('lang');
      open += `<div class="sbdl-chain ${esc(cls)}" style="${CHAIN_STYLE}"${dir ? ` dir="${esc(dir)}"` : ''}${lang ? ` lang="${esc(lang)}"` : ''}>`;
      close = '</div>' + close;
    });
    return open + html + close;
  }

  // the Exercises tab can come in parts (Comprehension / Long Questions / Numericals …, its own MCQs-like bar): each part is drawn in turn
  // and copied, so the PDF has the whole exercise and not only the part that was on screen; the part the student was on is put back
  async function exParts(answers, only, step, noBar) {
    const bar = () => { if (noBar) return null; const b = tabBox(); return (b && b.querySelector('.category-sub-tabs-bar')) || document.querySelector('.category-sub-tabs-bar'); };
    const b0 = bar();
    const cats = b0 ? [...b0.querySelectorAll('[data-cat]')].map(b => [b.dataset.cat, (b.textContent || '').replace(/\s+/g, ' ').replace(/\s*\(\d+\)\s*$/, '').replace(/^[^\p{L}\p{N}]+/u, '').trim()]) : [];
    if (!cats.length) cats.push([null, '']);
    const was = b0 && b0.querySelector('[data-cat].active');
    const out = [];
    for (const [cat, name] of cats) {
      if (cat) {
        const b = bar() && bar().querySelector(`[data-cat="${cat}"]`);
        if (!b) continue;
        if (step && cats.length > 1) step('Preparing the exercise: ' + name + '…');
        if (!b.classList.contains('active')) { b.click(); const bx = tabBox(); if (bx) await settle(bx); }
      }
      const box = tabBox();
      if (!box) break;
      const own = unfold(box);
      await settle(box, 4000);
      if (answers) await reveal(box, step, only);
      out.push({name, box, html: copyOf(box, answers, own, only)});
    }
    if (was && cats.length > 1) { const b = bar() && bar().querySelector(`[data-cat="${was.dataset.cat}"]`); if (b) { try { b.click(); } catch (e) { /* the reader redraws it on the next tap */ } } }
    return out;
  }

  // the reader plays a short tone on every Ans / heading tap (js/sb_book_skin.js pop(), read-aloud buttons): while the PDF opens hundreds
  // of answers itself, every sound of the page is held, so the student does not hear a long run of beeps (Irfan, 2026-11-22)
  let quiet = false;
  function hush(on) {
    quiet = !!on;
    if (!window.__sbdlHush) {
      window.__sbdlHush = 1;
      const wrap = (obj, name) => { if (!obj || typeof obj[name] !== 'function') return; const f = obj[name]; obj[name] = function () { if (quiet) return name === 'play' ? Promise.resolve() : undefined; return f.apply(this, arguments); }; };
      try { if (window.OscillatorNode) wrap(OscillatorNode.prototype, 'start'); } catch (e) { /* no Web Audio */ }
      try { if (window.AudioBufferSourceNode) wrap(AudioBufferSourceNode.prototype, 'start'); } catch (e) { /* no Web Audio */ }
      try { if (window.HTMLMediaElement) wrap(HTMLMediaElement.prototype, 'play'); } catch (e) { /* no media */ }
      try { if (window.speechSynthesis) wrap(window.speechSynthesis, 'speak'); } catch (e) { /* no speech */ }
    }
    if (on) { try { if (window.speechSynthesis) speechSynthesis.cancel(); } catch (e) { /* no speech */ } }
  }

  let busy = false;
  async function gather(mode, step) {
    // a chapter that was just opened (the app's unseen page) may still be drawing its tabs
    for (let i = 0; i < 40 && !(tabBox() && (tabBtn('lesson') || tabBtn('slos'))); i++) await wait(200);
    const box0 = tabBox();
    if (!box0) throw new Error('Open a chapter first.');
    const was = document.querySelector('.math-top-tab.active[data-tab], .math-tab-btn.active[data-tab]');
    const wasTab = was && was.dataset.tab;
    const st = typeof state !== 'undefined' ? state : null;
    const cat0 = st ? st.sbCsloCat : undefined;
    const scroll0 = box0.scrollTop, win0 = window.scrollY;
    const parts = [];
    const answers = mode !== 'book_only';
    try {
      if (mode === 'with_slos') {
        if (tabBtn('slos')) {
          const cats = [['m', 'Multiple Choice Questions', 'MCQs'], ['s', 'Short Questions', 'SQs'], ['l', 'Long Questions', 'LQs']];
          let any = false;
          for (const [cat, name] of cats) {
            step('Preparing the Board SLO ' + name.toLowerCase() + '…');
            if (st) st.sbCsloCat = cat;
            const box = await showTab('slos');
            if (!box) break;
            // the MCQs / SQs / LQs bar: in the tab, or (the app moves the tab bars to the top of the page) anywhere on the page
            const bar = box.querySelector('.category-sub-tabs-bar') || document.querySelector('.category-sub-tabs-bar');
            if (!bar && any) break;
            const btn = bar && bar.querySelector(`[data-cat="${cat}"]`);
            if (bar && !btn) continue;
            await reveal(box);
            parts.push({kind: 'slo', title: bar ? name : 'Board SLO questions', html: wrapLike(box, copyOf(box, true))});
            any = true;
            if (!bar) break;
          }
          // a bar without those three: the SLO tab as it is (never the book pages)
          if (!any) {
            const box = await showTab('slos');
            if (box) { await reveal(box); parts.push({kind: 'slo', title: 'Board SLO questions', html: wrapLike(box, copyOf(box, true))}); }
          }
        }
        if (!parts.length) throw Object.assign(new Error('This chapter has no Board SLO questions.'), {code: 'noslo'});
      } else if (mode === 'ex_answers') {
        // the Exercises tab: a sheet of the exercise questions, or (books shown as printed pages) the unit's pages, of which only the
        // exercise pages are kept; with no Exercises tab, the exercise pages among the lesson pages
        const EX = '.bk-wrap[data-ex="1"], .m6-exercise';
        const take = async (kind, whole) => {
          const box = await showTab(kind);
          if (!box || box.querySelector('.sb-tab-none')) return false;
          const paged = !!box.querySelector('.bk-wrap');
          if ((paged || !whole) && !box.querySelector(EX)) return false;
          const only = paged || !whole ? EX : null;
          step('Adding the answers and step-by-step solutions…');
          const got = (await exParts(true, only, step, kind !== 'exercise')).filter(x => x.html.replace(/<[^>]*>/g, '').trim() || /<(img|svg|table)/i.test(x.html));
          got.forEach(x => parts.push({kind: 'exonly', title: x.name && got.length > 1 ? 'Exercise: ' + x.name : 'Exercise with answers', html: wrapLike(x.box, x.html)}));
          return got.length > 0;
        };
        step('Preparing the exercise…');
        if (!(tabBtn('exercise') && await take('exercise', true)) && tabBtn('lesson')) await take('lesson', false);
        if (!parts.length) throw Object.assign(new Error('This chapter has no exercise.'), {code: 'noex'});
      } else {
        if (tabBtn('lesson')) {
          step('Preparing the lesson pages…');
          const box = await showTab('lesson');
          if (box) {
            const own = unfold(box);
            await settle(box, 4000);
            if (answers) { step('Adding the answers and step-by-step solutions…'); await reveal(box, step); }
            const html = copyOf(box, answers, own);
            parts.push({kind: 'lesson', title: 'Textbook pages', html: wrapLike(box, html), hasEx: /m6-exercise|data-ex="1"/.test(html)});
          }
        }
        // the Exercises tab, unless the lesson pages already carry the exercises (the printed book's own exercise pages)
        if (tabBtn('exercise') && !(parts[0] && parts[0].hasEx)) {
          step(answers ? 'Preparing the solved exercises…' : 'Preparing the exercises…');
          const box = await showTab('exercise');
          if (box && !box.querySelector('.sb-tab-none')) {
            const got = await exParts(answers, null, step);
            const head = answers ? 'Solved exercises' : 'Exercises';
            got.forEach(x => parts.push({kind: 'exercise', title: x.name && got.length > 1 ? head + ': ' + x.name : head, html: wrapLike(x.box, x.html)}));
          }
        }
      }
      // a reader without tabs: what is on screen
      if (!parts.length) {
        unfold(box0);
        if (answers) await reveal(box0);
        parts.push({kind: 'page', title: 'Chapter', html: wrapLike(box0, copyOf(box0, answers))});
      }
    } finally {
      if (st && cat0 !== undefined) st.sbCsloCat = cat0;
      const back = wasTab && [...document.querySelectorAll('.math-top-tab[data-tab], .math-tab-btn[data-tab]')].find(x => x.dataset.tab === wasTab);
      if (back) { try { back.click(); } catch (e) { /* the reader redraws it on the next tap */ } }
      setTimeout(() => { const b = tabBox(); if (b) b.scrollTop = scroll0; window.scrollTo(0, win0); }, 300);
    }
    return parts;
  }

  /* ---------------------------------------------------------------- 6. the page view and its PDF */
  let viewer = null, pageCss = null, title0 = '';
  const cssStr = s => '"' + String(s).replace(/\\/g, '\\\\').replace(/"/g, '\\"').replace(/[\r\n]+/g, ' ') + '"';
  function docHtml(mode, parts, L) {
    const e = EDITIONS[mode];
    const PC = {lesson: '#2563eb', exercise: '#16a34a', slo: '#7c3aed', page: '#0284c7'};
    const date = new Date().toLocaleDateString('en-GB', {day: 'numeric', month: 'long', year: 'numeric'});
    const logo = new URL('logo_tuitionhub_trans.png', location.href).href;
    return `<div class="sbdl-doc${mode === 'book_only' ? ' sbdl-noans' : ''}" style="--c:${e.c};--d:${e.d};--t:${e.t}">
      <div class="sbdl-sheet sbdl-cover-sheet">
        <div class="sbdl-brand">
          <img src="${esc(logo)}" alt="SpaceBook">
          <div class="sbdl-brand-tx">
            <div class="sbdl-brand-k">SpaceBook · ${esc(L.classLine)} · ${esc(L.unit)}</div>
            <h1 class="sbdl-brand-t">${esc(L.title)}</h1>
            ${L.urdu && L.urdu !== L.title ? `<div class="sbdl-brand-ur" dir="rtl" lang="ur">${esc(L.urdu)}</div>` : ''}
          </div>
          <div class="sbdl-brand-ed"><small>Edition</small>${esc(e.name)}<br><span style="font-weight:700;font-size:.7rem">${esc(e.tag)}</span></div>
        </div>
        <div class="sbdl-meta"><span><b>Board:</b> KPK Textbook Board curriculum</span><span><b>Made:</b> ${esc(date)}</span><span><b>From:</b> SpaceBook reader</span></div>
        <div class="sbdl-toc">${parts.map(p => `<span>${esc(p.title)}</span>`).join('')}</div>
      </div>
      ${parts.map(p => `<section class="sbdl-part" style="--pc:${PC[p.kind] || e.c}"><div class="sbdl-part-h">${esc(p.title)}<small>${esc(L.unit)} · ${esc(L.title)}</small></div>${p.html}</section>`).join('')}
      <div class="sbdl-end">SpaceBook · ${esc(L.classLine)} · ${esc(L.unit)}: ${esc(L.title)} · ${esc(e.name)} (${esc(e.tag)})</div>
    </div>`;
  }
  function setPageCss(L, e) {
    if (!pageCss) { pageCss = document.createElement('style'); pageCss.id = 'sbdl-page-css'; }
    const head = 'SpaceBook  ·  ' + L.classLine + '  ·  ' + L.unit + ': ' + L.title;
    pageCss.textContent = `@media print{@page{size:A4 portrait;margin:15mm 12mm 16mm 12mm;
      @top-left{content:${cssStr(head)};font:600 8pt Arial,sans-serif;color:#475569}
      @top-right{content:${cssStr(e.name + ' (' + e.tag + ')')};font:700 8pt Arial,sans-serif;color:${e.d}}
      @bottom-left{content:"SpaceBook · KPK textbooks";font:600 8pt Arial,sans-serif;color:#64748b}
      @bottom-right{content:"Page " counter(page) " of " counter(pages);font:700 8pt Arial,sans-serif;color:#0f172a}}}`;
    document.head.appendChild(pageCss);     // last, so it wins over the other print layouts' @page
  }
  function openViewer(mode, parts, L, andPrint, silent) {
    openViewerHtml(mode, docHtml(mode, parts, L), L, silent);
    if (andPrint) ready().then(printNow);
  }
  function openViewerHtml(mode, html, L, silent) {
    addCss();
    const e = EDITIONS[mode];
    if (!viewer) {
      viewer = document.createElement('div');
      viewer.id = 'sbdlViewer';
      viewer.className = 'sbdl-viewer';
      viewer.setAttribute('role', 'dialog');
      viewer.setAttribute('aria-modal', 'true');
      viewer.addEventListener('click', ev => {
        const b = ev.target.closest('[data-v]');
        if (!b) return;
        if (b.dataset.v === 'close') closeViewer();
        if (b.dataset.v === 'save') {
          const j = viewer.dataset.job && jobs.find(x => String(x.id) === viewer.dataset.job);
          if (!j) printNow(); else if (j.state === 'done') saveJob(j); else if (j.state === 'err' || j.state === 'off') printNow();
        }
      });
      document.addEventListener('keydown', ev => { if (ev.key === 'Escape' && viewer && !viewer.hidden) closeViewer(); });
      document.body.appendChild(viewer);
    }
    viewer.dataset.title = 'SpaceBook - ' + L.classLine.replace(/ · /g, ' ') + ' - ' + L.unit + ' ' + L.title + ' - ' + e.name;
    viewer.innerHTML = `
      <div class="sbdl-vbar">
        <img src="${esc(new URL('logo_tuitionhub_trans.png', location.href).href)}" alt="">
        <div class="sbdl-vt"><b>${esc(L.unit)}: ${esc(L.title)}</b><span>${esc(L.classLine)} · ${esc(e.name)} (${esc(e.tag)})</span></div>
        <button type="button" class="sbdl-vsave" data-v="save">${SVG(IC_DL, 16)} <span>Save <span class="sbdl-lbl-long">as PDF</span></span></button>
        <button type="button" class="sbdl-vclose" data-v="close" aria-label="Close">${SVG(IC_X, 16)}</button>
      </div>
      <div class="sbdl-vscroll">${html}</div>`;
    delete viewer.dataset.job;
    setPageCss(L, e);
    viewer.classList.toggle('sbdl-silent', !!silent);
    viewer.hidden = false;
    // the print layout is on for as long as the page view is open (all its rules are print-only), so the browser's own Print / Ctrl+P and the
    // phone's print window, which lays the page out again whenever its settings change, always print just this view
    document.documentElement.classList.add('sbdl-viewing', 'sbdl-printing');
    const doc = viewer.querySelector('.sbdl-doc');
    // on paper every textbook page starts on a new sheet (the first page of each part follows its heading)
    if (doc) doc.querySelectorAll('.sbdl-part').forEach(part => [...part.querySelectorAll('.bk-page:not(.bk-ex-in):not(.bk-blank)')].forEach((pg, i) => { if (i) pg.classList.add('sbdl-pb'); }));
    if (doc && typeof window.typesetChapterMath === 'function') { try { window.typesetChapterMath(doc); } catch (err) { /* maths is already drawn in the copy */ } }
  }
  function closeViewer() {
    if (!viewer) return;
    viewer.hidden = true;
    viewer.innerHTML = '';
    document.documentElement.classList.remove('sbdl-viewing', 'sbdl-printing');
    if (title0) document.title = title0;
    if (pageCss && pageCss.parentNode) pageCss.remove();
  }
  async function ready() {
    try { if (document.fonts && document.fonts.ready) await Promise.race([document.fonts.ready, wait(2500)]); } catch (e) { /* fonts are optional */ }
    const imgs = viewer ? [...viewer.querySelectorAll('img')].filter(i => !i.complete) : [];
    await Promise.race([Promise.all(imgs.map(i => new Promise(r => { i.onload = i.onerror = r; }))), wait(4000)]);
    await wait(150);
  }
  // the browser's (or the phone's) print window, where "Save as PDF" makes the file; only the page view is printed
  function printNow() {
    if (!viewer || viewer.hidden) return;
    title0 = document.title;
    document.title = viewer.dataset.title || title0;      // the PDF's file name
    const done = () => { if (viewer && !viewer.hidden) document.title = title0; window.removeEventListener('afterprint', done); };
    window.addEventListener('afterprint', done);
    try { window.print(); } catch (e) { /* no print here */ }
    setTimeout(done, 20000);
  }

  // access: a chapter the reader would not open is not given as a PDF either (the same free / plan rule as reading, js/sb_access.js);
  // a later rule for downloads can be added as window.SBDownloadGate(ctx) -> false / Promise<false> to stop it
  async function allowed(info) {
    const A = window.SBAccess;
    const ctx = {cls: info.clsId, subject: info.fullSubjId, chapter: info.idx, what: 'chapter_pdf'};
    try {
      if (A && typeof A.canRead === 'function' && (info.idx | 0) >= (A.FREE_CHAPTERS | 0) && !A.canRead(info.clsId, info.fullSubjId, info.idx | 0)) { closeDownloadModal(); if (A.paywall) A.paywall('chapter', ctx); return false; }
      if (typeof window.SBDownloadGate === 'function') { const ok = await window.SBDownloadGate(ctx); if (ok === false) { closeDownloadModal(); return false; } }
    } catch (e) { /* the gate could not be asked: reading rules above still applied */ }
    return true;
  }


  /* ---------------------------------------------------------------- 5c. fast pages and PDFs made in the background (Irfan, 2026-11-29)
   * The notes come first: as soon as the chapter's pages are gathered they open in the page view, and the PDF is made behind it as a job
   * (a "PDF downloads" tray shows every job, its progress and Save again; a notification says when the file is saved). The student can
   * close the page view, read on or open other chapters; jobs run one after another.
   * Fast pages: the whole chapter is laid out once in a small page of its own (an iframe 900 px wide, the reader's styles as one text) and
   * drawn by the browser itself as one picture (SVG foreignObject, the fonts and pictures put inside it); each A4 page is a slice of that
   * picture, cut between blocks. That takes seconds where html2canvas (one copy of the page for every block) took minutes. A browser that
   * cannot export such a picture (Safari) gets the html2canvas way. */
  const PDFG = {PW: 794, PH: 1123, M: 38, TOP: 46, BOT: 50, S: 1.25};      // A4 at 96 dpi, margins, picture scale
  const tick = () => new Promise(r => { try { const c = new MessageChannel(); c.port1.onmessage = () => r(); c.port2.postMessage(0); } catch (e) { setTimeout(r, 0); } });
  const toDataUrl = blob => new Promise((res, rej) => { const f = new FileReader(); f.onload = () => res(f.result); f.onerror = rej; f.readAsDataURL(blob); });
  const inlined = new Map();                 // url -> Promise<data: url, or '' when it cannot be read>
  const inlineUrl = u => {
    if (!inlined.has(u)) inlined.set(u, fetch(u, {credentials: 'same-origin'}).then(r => r.ok ? r.blob() : null).then(b => b ? toDataUrl(b) : '').catch(() => ''));
    return inlined.get(u);
  };
  async function inlineCssUrls(text) {
    const urls = [...new Set([...text.matchAll(/url\("([^"]+)"\)/g)].map(m => m[1]).filter(u => !/^(data|blob):/.test(u)))];
    const map = {};
    await Promise.all(urls.map(async u => { map[u] = await inlineUrl(u); }));
    return text.replace(/url\("([^"]+)"\)/g, (m, u) => map[u] ? 'url("' + map[u] + '")' : m);
  }
  // the page's style rules as one text (urls made absolute); the @font-face rules apart, so only the fonts the pages use are put in
  function pageCssText() {
    let css = '';
    const faces = [];
    for (const s of document.styleSheets) {
      let rules;
      try { rules = s.cssRules; } catch (e) { continue; }
      if (!rules) continue;
      const base = s.href || document.baseURI;
      for (const r of rules) {
        const t = r.cssText.replace(/url\((['"]?)([^'")]+)\1\)/g, (m, q, u) => /^(data|blob):/.test(u) ? m : 'url("' + new URL(u, base).href + '")');
        if (r.type === 5) faces.push({fam: (r.style.getPropertyValue('font-family') || '').replace(/['"]/g, '').trim().toLowerCase(), text: t});
        else css += t + '\n';
      }
    }
    return {css, faces};
  }
  async function makeFrame(html, cssAll) {
    const fr = document.createElement('iframe');
    fr.setAttribute('aria-hidden', 'true');
    fr.tabIndex = -1;
    fr.style.cssText = 'position:fixed;left:-12000px;top:0;width:900px;height:1200px;border:0;pointer-events:none';
    document.body.appendChild(fr);
    const d = fr.contentDocument;
    d.open();
    d.write('<!doctype html><html lang="' + (document.documentElement.lang || 'en') + '"><head><meta charset="utf-8"><base href="' + esc(document.baseURI) + '"><style>' +
      cssAll.replace(/<\/style/gi, '<\\/style') + '</style></head><body style="margin:0;background:#fff;padding:0">' + html + '</body></html>');
    d.close();
    await wait(60);
    try { if (d.fonts && d.fonts.ready) await Promise.race([d.fonts.ready, wait(4000)]); } catch (e) { /* fonts are optional */ }
    const imgs = [...d.images].filter(i => !i.complete);
    await Promise.race([Promise.all(imgs.map(i => new Promise(r => { i.onload = i.onerror = r; }))), wait(5000)]);
    return fr;
  }
  // the header, footer and page number of a page picture
  function stampPage(c, i, n, head) {
    const {PW, PH, M, S} = PDFG;
    const g = c.getContext('2d');
    g.setTransform(S, 0, 0, S, 0, 0);
    g.fillStyle = '#475569'; g.font = '600 10px Arial, sans-serif'; g.textBaseline = 'middle';
    g.textAlign = 'left'; g.fillText('SpaceBook  ·  ' + head.slice(0, 95), M, 24);
    g.fillStyle = '#64748b'; g.fillText('SpaceBook · KPK textbooks', M, PH - 26);
    g.textAlign = 'right'; g.fillStyle = '#0f172a'; g.font = '700 10px Arial, sans-serif'; g.fillText('Page ' + (i + 1) + ' of ' + n, PW - M, PH - 26);
    g.strokeStyle = '#e2e8f0'; g.lineWidth = 1; g.beginPath(); g.moveTo(M, 38); g.lineTo(PW - M, 38); g.moveTo(M, PH - 40); g.lineTo(PW - M, PH - 40); g.stroke();
  }
  const jpegOf = c => new Promise((res, rej) => { try { c.toBlob(b => b ? b.arrayBuffer().then(a => res(new Uint8Array(a)), rej) : rej(new Error('no picture')), 'image/jpeg', 0.86); } catch (e) { rej(e); } });

  // the fast way: returns the JPEG of every page, or throws (then the html2canvas way is used)
  async function svgPages(d, faces, prog, title, job) {
    const {PW, PH, M, TOP, BOT, S} = PDFG;
    const view = d.defaultView, body = d.body, doc = d.querySelector('.sbdl-doc');
    if (!doc) throw new Error('no pages');
    try { flattenColors(doc); } catch (e) { /* plain colours are only needed by html2canvas */ }
    const W = body.clientWidth || 900;
    const dr = doc.getBoundingClientRect();
    const srcX = Math.max(0, Math.floor(dr.left)), srcW = Math.ceil(dr.width);
    const H = Math.ceil(Math.max(dr.bottom, body.scrollHeight)) + 4;
    const innerW = PW - 2 * M, innerH = PH - TOP - BOT;
    const k = Math.min(1, innerW / srcW);
    const cap = innerH / k;                                                 // page height in layout pixels
    // the blocks of the chapter (where a page may end): the cover, each part heading and page card; one taller than a page, its children
    const units = [];
    const cut = el => {
      const r = el.getBoundingClientRect();
      if (r.height < 2 || r.width < 2) return;
      const kids = [...el.children].filter(c => c.getBoundingClientRect().height > 1);
      if (r.height > cap && kids.length) kids.forEach(cut);
      else units.push({t: r.top, b: r.bottom});
    };
    doc.querySelectorAll(':scope > .sbdl-sheet, :scope > .sbdl-part > *, :scope > .sbdl-end').forEach(cut);
    if (!units.length) throw new Error('no blocks');
    const inside = y => units.some(u => u.t < y - 1 && u.b > y + 1);
    const ends = [...new Set(units.flatMap(u => [Math.round(u.t), Math.round(u.b)]))].sort((a, b) => a - b);
    const last = Math.max(...units.map(u => u.b));
    const slices = [];
    let y0 = Math.max(0, Math.min(...units.map(u => u.t)) - 2);
    while (y0 < last - 2 && slices.length < 2000) {
      const lim = y0 + cap;
      let y1 = 0, next;
      for (const e of ends) { if (e > lim) break; if (e > y0 + 40 && !inside(e)) y1 = e; }
      if (y1) {                                                                // the page ends between two blocks; the next starts at the next block
        const top = ends.find(e => e >= y1 && units.some(u => Math.abs(u.t - e) < 1.5));
        next = top == null ? last : Math.max(y1, top - 2);
      } else { y1 = Math.min(lim, last); next = y1; }                          // one block taller than a page: cut across it
      slices.push([y0, y1]);
      y0 = next;
    }
    prog(8, 'Putting in the fonts and pictures…');
    // the fonts the pages use, and every picture, put inside the picture of the pages (it cannot load files)
    const used = new Set();
    [doc, ...doc.querySelectorAll('*')].forEach(el => view.getComputedStyle(el).fontFamily.split(',').forEach(f => used.add(f.replace(/['"]/g, '').trim().toLowerCase())));
    let fontCss = '';
    for (const f of faces) if (used.has(f.fam)) fontCss += await inlineCssUrls(f.text) + '\n';
    const copy = doc.cloneNode(true);
    const srcImgs = [...doc.querySelectorAll('img')], cpImgs = [...copy.querySelectorAll('img')];
    await Promise.all(cpImgs.map(async (im, i) => {
      const s = (srcImgs[i] && (srcImgs[i].currentSrc || srcImgs[i].src)) || '';
      im.removeAttribute('srcset'); im.removeAttribute('loading');
      const w = srcImgs[i] && srcImgs[i].getBoundingClientRect();
      if (w && w.width) { im.setAttribute('width', Math.round(w.width)); im.setAttribute('height', Math.round(w.height)); }
      im.setAttribute('src', s && !/^data:/.test(s) ? (await inlineUrl(s)) || '' : s);
    }));
    copy.querySelectorAll('canvas,script,iframe,video,audio').forEach(n => n.remove());
    if (job && job.cancel) throw Object.assign(new Error('cancelled'), {code: 'cancel'});
    prog(14, 'Drawing the pages…');
    const css = (fontCss + (job.css.css || '')).replace(/\]\]>/g, ']] >');
    const bs = view.getComputedStyle(body), hs = view.getComputedStyle(d.documentElement);
    const wrap = 'width:' + W + 'px;margin:0;padding:0;background:#fff;font-family:' + bs.fontFamily + ';font-size:' + bs.fontSize + ';line-height:' + bs.lineHeight + ';color:' + bs.color;
    // the pages go into bands of a few pages: each band is its own picture of just that part (one picture of the whole chapter was
    // drawn again for every page, seconds each)
    const bodyEnc = encodeURIComponent('<foreignObject x="0" y="0" width="' + W + '" height="' + H + '">' +
      '<div xmlns="http://www.w3.org/1999/xhtml" style="' + esc(wrap) + '"><style><![CDATA[' + css + ']]></style>' + new XMLSerializer().serializeToString(copy) + '</div></foreignObject></svg>');
    const bands = [];
    slices.forEach((sl, i) => {
      const bd = bands[bands.length - 1];
      if (bd && sl[1] - bd.top <= 7600) { bd.end = sl[1]; bd.n.push(i); } else bands.push({top: Math.floor(sl[0]), end: sl[1], n: [i]});
    });
    const bandImg = async bd => {
      const h = Math.ceil(bd.end - bd.top) + 2;
      const im = new Image();
      im.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="' + srcW + '" height="' + h + '" viewBox="' + srcX + ' ' + bd.top + ' ' + srcW + ' ' + h +
        '" style="font-size:' + esc(hs.fontSize) + '">') + bodyEnc;
      await Promise.race([im.decode(), new Promise((_, no) => setTimeout(() => no(new Error('the picture did not open')), 90000))]);
      return im;
    };
    const jp = [];
    const c = document.createElement('canvas');
    c.width = PW * S; c.height = PH * S;
    const g = c.getContext('2d');
    // each band is drawn once into a picture of its own (the browser draws the chapter's picture only when the pixels are read, which
    // took a second or more for every page); the pages are then plain copies of parts of it
    const dx = M + (innerW - srcW * k) / 2, bw = Math.ceil(srcW * k * S);
    const bc = document.createElement('canvas');
    const bg = bc.getContext('2d', {willReadFrequently: true});
    let next = bandImg(bands[0]);
    for (let bi = 0; bi < bands.length; bi++) {
      const bd = bands[bi];
      const img = await next;
      next = bi + 1 < bands.length ? bandImg(bands[bi + 1]) : null;           // the next band opens while this one is drawn
      if (next) next.catch(() => {});
      const bh = Math.ceil((bd.end - bd.top) * k * S) + 2;
      bc.width = bw; bc.height = bh;
      bg.fillStyle = '#fff'; bg.fillRect(0, 0, bw, bh);
      bg.drawImage(img, 0, 0, srcW, bd.end - bd.top, 0, 0, srcW * k * S, (bd.end - bd.top) * k * S);
      bg.getImageData(0, 0, 1, 1);                                            // the band is drawn now, once (throws where it may not be read)
      img.src = '';
      for (const i of bd.n) {
        if (job && job.cancel) throw Object.assign(new Error('cancelled'), {code: 'cancel'});
        prog(15 + Math.round(i / slices.length * 82), 'Making page ' + (i + 1) + ' of ' + slices.length + '…');
        const [a, b] = slices[i];
        const sy = (a - bd.top) * k * S, sh = (b - a) * k * S;
        g.setTransform(1, 0, 0, 1, 0, 0);
        g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height);
        g.drawImage(bc, 0, sy, bw, Math.min(sh, bh - sy), dx * S, TOP * S, bw, Math.min(sh, bh - sy));
        stampPage(c, i, slices.length, title);
        jp.push(await jpegOf(c));                                              // throws on a browser that will not export it (Safari)
        await tick();
      }
    }
    bc.width = bc.height = 1;
    return jp;
  }

  /* the jobs and their tray */
  const jobs = [];
  let jobRunning = false, jobSeq = 0, trayEl = null, title0Hidden = '';
  const fileName = j => (j.title || 'SpaceBook chapter').replace(/[\\/:*?"<>|]+/g, ' ').replace(/\s+/g, ' ').trim() + '.pdf';
  function saveJob(j) {
    if (!j || !j.url) return;
    const a = document.createElement('a');
    a.href = j.url; a.download = fileName(j);
    document.body.appendChild(a); a.click();
    setTimeout(() => a.remove(), 4000);
  }
  function ensureTray() {
    if (trayEl) return trayEl;
    addCss();
    trayEl = document.createElement('div');
    trayEl.className = 'sbdl-tray';
    trayEl.setAttribute('role', 'region');
    trayEl.setAttribute('aria-label', 'PDF downloads');
    trayEl.addEventListener('click', ev => {
      const b = ev.target.closest('[data-j]');
      if (!b) { if (ev.target.closest('.sbdl-tray-h')) trayEl.classList.toggle('min'); return; }
      const j = jobs.find(x => String(x.id) === b.dataset.id);
      if (!j) return;
      if (b.dataset.j === 'save') saveJob(j);
      if (b.dataset.j === 'print') printJob(j);
      if (b.dataset.j === 'x') {
        if (j.state === 'run' || j.state === 'wait') { j.cancel = true; if (j.state === 'wait') j.state = 'off'; }
        if (j.url) setTimeout(() => URL.revokeObjectURL(j.url), 60000);
        jobs.splice(jobs.indexOf(j), 1);
        drawTray();
      }
    });
    document.body.appendChild(trayEl);
    return trayEl;
  }
  function drawTray() {
    const t = ensureTray();
    t.hidden = !jobs.length;
    const live = jobs.filter(j => j.state === 'run' || j.state === 'wait').length;
    t.innerHTML = `<div class="sbdl-tray-h"><b>PDF downloads</b><span>${live ? live + ' making' : 'done'}</span><i aria-hidden="true">▾</i></div>
      <div class="sbdl-tray-l">${jobs.map(j => `
        <div class="sbdl-job ${j.state}" data-id="${j.id}" style="--c:${EDITIONS[j.mode] ? EDITIONS[j.mode].c : '#2563eb'}">
          <div class="sbdl-job-t">${esc(j.label)}</div>
          <div class="sbdl-job-s"><b>${esc(j.ed)}</b> · <span data-s>${esc(j.text)}</span></div>
          ${j.state === 'run' || j.state === 'wait' ? `<div class="sbdl-job-bar"><i data-p style="width:${j.pct | 0}%"></i></div>` : ''}
          <div class="sbdl-job-a">
            ${j.state === 'done' ? `<button type="button" data-j="save" data-id="${j.id}">${SVG(IC_DL, 14)} Save again</button>` : ''}
            ${j.state === 'err' ? `<button type="button" data-j="print" data-id="${j.id}">Print window</button>` : ''}
            <button type="button" class="sbdl-job-x" data-j="x" data-id="${j.id}" aria-label="${j.state === 'run' || j.state === 'wait' ? 'Stop' : 'Remove'}">${SVG(IC_X, 13)}</button>
          </div>
        </div>`).join('')}</div>`;
  }
  // progress of a job: its row in the tray, the page view's button, and the tab's title while the student is on another tab
  function jobProg(j, pct, text) {
    if (pct != null) j.pct = Math.max(0, Math.min(100, pct));
    if (text) j.text = text;
    const row = trayEl && trayEl.querySelector(`.sbdl-job[data-id="${j.id}"]`);
    if (row) { const s = row.querySelector('[data-s]'); if (s) s.textContent = j.text; const p = row.querySelector('[data-p]'); if (p) p.style.width = (j.pct | 0) + '%'; }
    if (viewer && !viewer.hidden && viewer.dataset.job === String(j.id)) viewBtn(j);
    if (document.hidden && j.state === 'run') { if (!title0Hidden) title0Hidden = document.title; document.title = '(' + (j.pct | 0) + '%) Making PDF · SpaceBook'; }
  }
  document.addEventListener('visibilitychange', () => { if (!document.hidden && title0Hidden) { document.title = title0Hidden; title0Hidden = ''; } });
  function viewBtn(j) {
    const b = viewer && viewer.querySelector('[data-v="save"]');
    if (!b) return;
    b.disabled = j.state === 'run' || j.state === 'wait';
    b.classList.toggle('sbdl-vbusy', b.disabled);
    b.innerHTML = j.state === 'done' ? `${SVG(IC_DL, 16)} <span>Save <span class="sbdl-lbl-long">PDF </span>again</span>`
      : j.state === 'err' ? '<span>Print window</span>'
      : `<span class="sbdl-spin" aria-hidden="true"></span> <span>PDF <span class="sbdl-lbl-long">in the background </span>${j.pct | 0}%</span>`;
  }
  function notifyJob(j, ok) {
    try {
      if (!('Notification' in window) || Notification.permission !== 'granted') return;
      const o = {body: j.label + ' · ' + j.ed + (ok ? '\nSaved in your Downloads.' : '\nThe PDF could not be made. Please try again.'), icon: new URL('logo_tuitionhub_trans.png', location.href).href, tag: 'sbpdf-' + j.id};
      const t = ok ? 'PDF ready' : 'PDF not made';
      const sw = navigator.serviceWorker;
      (sw && sw.getRegistration ? sw.getRegistration() : Promise.resolve(null)).then(reg => {
        if (reg && reg.showNotification) return reg.showNotification(t, o);
        try { new Notification(t, o); } catch (e) { /* phones need the service worker */ }
      }).catch(() => {});
    } catch (e) { /* notifications are optional */ }
  }
  function askNotify() {
    try { if ('Notification' in window && Notification.permission === 'default') Notification.requestPermission().catch(() => {}); } catch (e) { /* optional */ }
  }
  function printJob(j) {
    // the browser's print window ("Save as PDF") from the job's pages
    openViewerHtml(j.mode, j.html, j.L, false);
    ready().then(printNow);
  }
  async function runJobs() {
    if (jobRunning) return;
    jobRunning = true;
    try { for (let j; (j = jobs.find(x => x.state === 'wait'));) await runJob(j); } finally { jobRunning = false; }
  }
  async function runJob(j) {
    j.state = 'run';
    drawTray();
    jobProg(j, 2, 'Laying out the pages…');
    let fr = null;
    try {
      fr = await makeFrame(j.html, j.css.faces.map(f => f.text).join('\n') + '\n' + j.css.css);
      const d = fr.contentDocument;
      let jp = null;
      try { jp = await svgPages(d, j.css.faces, (p, t) => jobProg(j, p, t), j.title.replace(/^SpaceBook - /, ''), j); } catch (e) {
        if (e && e.code === 'cancel') throw e;
        console.warn('Fast PDF pages failed, the slower way is used:', e);
        jp = null;
      }
      if (!jp) {
        jobProg(j, 5, 'Making the PDF…');
        if (await loadH2C()) {
          const doc = d.querySelector('.sbdl-doc');
          jp = doc ? await rasterCore(t => { const m = /\((\d+)%\)/.exec(t); jobProg(j, m ? 5 + m[1] * 0.9 : null, t.replace(/^Making the PDF… /, 'Making ')); }, doc, j.title.replace(/^SpaceBook - /, ''), j) : null;
        }
      }
      if (j.cancel) throw Object.assign(new Error('cancelled'), {code: 'cancel'});
      if (!jp || !jp.length) throw new Error('no pages');
      jobProg(j, 99, 'Saving the file…');
      j.url = URL.createObjectURL(pdfFromJpegs(jp, PDFG.PW * PDFG.S, PDFG.PH * PDFG.S));
      saveJob(j);
      j.state = 'done';
      j.text = 'Saved in Downloads · ' + jp.length + ' pages';
      j.pct = 100;
      notifyJob(j, true);
    } catch (e) {
      if (e && e.code === 'cancel') { j.state = 'off'; }
      else { console.error('Chapter PDF job error:', e); j.state = 'err'; j.text = 'Could not make the PDF. Use the print window.'; notifyJob(j, false); }
    } finally {
      if (fr) fr.remove();
      if (title0Hidden && !jobs.some(x => x !== j && x.state === 'run')) { document.title = title0Hidden; title0Hidden = ''; }
      drawTray();
      if (viewer && !viewer.hidden && viewer.dataset.job === String(j.id)) viewBtn(j);
    }
  }
  function addJob(mode, L, html) {
    const e = EDITIONS[mode];
    const j = {id: ++jobSeq, mode, html, L, css: pageCssText(), state: 'wait', pct: 0, text: 'Waiting…', ed: e.name,
      label: L.unit + ': ' + L.title,
      title: 'SpaceBook - ' + L.classLine.replace(/ · /g, ' ') + ' - ' + L.unit + ' ' + L.title + ' - ' + e.name};
    jobs.unshift(j);
    if (jobs.length > 8) jobs.splice(8).forEach(x => { x.cancel = true; if (x.url) URL.revokeObjectURL(x.url); });
    drawTray();
    runJobs();
    return j;
  }

  /* ---------------------------------------------------------------- 5b. the slower way (html2canvas), for a browser the fast way cannot use */
  function loadH2C() {
    if (typeof window.html2canvas === 'function') return Promise.resolve(true);
    return new Promise(res => {
      const sc = document.createElement('script');
      sc.src = 'js/html2canvas.min.js';
      sc.onload = () => res(typeof window.html2canvas === 'function');
      sc.onerror = () => res(false);
      document.head.appendChild(sc);
    });
  }
  function pdfFromJpegs(pages, wPx, hPx) {           // pages: [Uint8Array of a JPEG]; page size A4 in points
    const enc = new TextEncoder(), chunks = [], offs = [];
    let len = 0;
    const put = b => { const u = typeof b === 'string' ? enc.encode(b) : b; chunks.push(u); len += u.length; };
    const obj = (n, body) => { offs[n] = len; put(n + ' 0 obj\n'); put(body); put('\nendobj\n'); };
    const W = 595.28, H = 841.89, n = pages.length;
    put('%PDF-1.4\n');
    obj(1, '<< /Type /Catalog /Pages 2 0 R >>');
    obj(2, '<< /Type /Pages /Kids [' + pages.map((_, i) => (3 + i * 3) + ' 0 R').join(' ') + '] /Count ' + n + ' >>');
    pages.forEach((jpg, i) => {
      const pg = 3 + i * 3, im = pg + 1, ct = pg + 2, content = 'q ' + W + ' 0 0 ' + H + ' 0 0 cm /Im0 Do Q';
      obj(pg, '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ' + W + ' ' + H + '] /Resources << /XObject << /Im0 ' + im + ' 0 R >> >> /Contents ' + ct + ' 0 R >>');
      offs[im] = len;
      put(im + ' 0 obj\n<< /Type /XObject /Subtype /Image /Width ' + wPx + ' /Height ' + hPx + ' /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ' + jpg.length + ' >>\nstream\n');
      put(jpg);
      put('\nendstream\nendobj\n');
      obj(ct, '<< /Length ' + content.length + ' >>\nstream\n' + content + '\nendstream');
    });
    const xr = len, total = 3 + n * 3;
    put('xref\n0 ' + total + '\n0000000000 65535 f \n');
    for (let k = 1; k < total; k++) put(String(offs[k]).padStart(10, '0') + ' 00000 n \n');
    put('trailer\n<< /Size ' + total + ' /Root 1 0 R >>\nstartxref\n' + xr + '\n%%EOF');
    return new Blob(chunks, {type: 'application/pdf'});
  }
  // html2canvas cannot read CSS color(...) values (they come from color-mix in the reader's styles): turn them into plain rgba()
  function flattenColors(doc) {
    const cv = document.createElement('canvas'); cv.width = cv.height = 1;
    const g = cv.getContext('2d', {willReadFrequently: true});
    const rx = /color\((?:[^()]|\([^()]*\))*\)/g;
    const rgba = c => { g.clearRect(0, 0, 1, 1); g.fillStyle = '#000'; g.fillStyle = c; g.fillRect(0, 0, 1, 1); const d = g.getImageData(0, 0, 1, 1).data; return 'rgba(' + d[0] + ',' + d[1] + ',' + d[2] + ',' + (d[3] / 255).toFixed(3) + ')'; };
    const props = ['color', 'background-color', 'background-image', 'border-top-color', 'border-right-color', 'border-bottom-color', 'border-left-color', 'outline-color', 'box-shadow', 'text-shadow', 'text-decoration-color', 'fill', 'stroke'];
    const view = doc.ownerDocument.defaultView;
    [doc, ...doc.querySelectorAll('*')].forEach(el => {
      const cs = view.getComputedStyle(el);
      props.forEach(pr => {
        const v = cs.getPropertyValue(pr);
        if (v && v.indexOf('color(') > -1) el.style.setProperty(pr, v.replace(rx, rgba), 'important');
      });
    });
  }
  async function rasterCore(step, doc, head, job) {
    try { flattenColors(doc); } catch (e) { console.error('flattenColors', e); }
    const PW = 794, PH = 1123, M = 38, TOP = 46, BOT = 50, S = 1.25;           // A4 at 96 dpi, margins, picture scale
    const innerW = PW - 2 * M, innerH = PH - TOP - BOT;
    // the blocks to draw: the cover, each part heading and each page card; a block taller than a page is cut into its children
    const units = [];
    const cut = el => {
      const r = el.getBoundingClientRect();
      if (r.height < 2 || r.width < 2) return;
      const kids = [...el.children].filter(c => c.getBoundingClientRect().height > 1);
      if (r.height > innerH * 1.1 && kids.length > 1) kids.forEach(cut);
      else if (r.height > innerH * 1.1 && kids.length === 1) cut(kids[0]);
      else units.push(el);
    };
    doc.querySelectorAll(':scope > .sbdl-sheet, :scope > .sbdl-part > *').forEach(cut);
    if (!units.length) return false;
    const pages = [];
    let cx = null, y = 0;
    const fresh = () => {
      const cv = document.createElement('canvas');
      cv.width = PW * S; cv.height = PH * S;
      cx = cv.getContext('2d'); cx.fillStyle = '#fff'; cx.fillRect(0, 0, cv.width, cv.height); cx.scale(S, S);
      y = TOP; pages.push(cv);
    };
    fresh();
    for (let i = 0; i < units.length; i++) {
      if (job && job.cancel) return false;
      step('Making the PDF… page ' + pages.length + ' (' + Math.round(i / units.length * 100) + '%)');
      let u;
      try {
        u = await Promise.race([new Promise((_, no) => setTimeout(() => no(new Error('timeout')), 40000)), window.html2canvas(units[i], {scale: S, backgroundColor: '#ffffff', useCORS: true, logging: false,
          onclone: d => { const v = d.getElementById('sbdlViewer'); if (v) { v.style.opacity = '1'; v.style.visibility = 'visible'; } }})]);
      } catch (e) { console.error('PDF block failed', e); return false; }
      if (!u.width || !u.height) continue;
      const k = Math.min(1, innerW / (u.width / S));                          // wider than the page: shrink to fit
      const dw = u.width / S * k, dh = u.height / S * k;
      if (dh <= innerH) {
        if (y + dh > PH - BOT && y > TOP) fresh();
        cx.drawImage(u, 0, 0, u.width, u.height, M + (innerW - dw) / 2, y, dw, dh);
        y += dh + 8;
      } else {                                                                 // still taller than a page: cut it across pages
        let sy = 0;
        while (sy < u.height) {
          if (y > PH - BOT - 40) fresh();
          const room = (PH - BOT - y) / k * S, take = Math.min(room, u.height - sy);
          cx.drawImage(u, 0, sy, u.width, take, M + (innerW - dw) / 2, y, dw, take / S * k);
          sy += take; y += take / S * k + 4;
          if (sy < u.height) fresh();
        }
      }
      await wait(0);
    }
    step('Saving the PDF file…');
    await wait(30);
    const jp = [];
    for (let i = 0; i < pages.length; i++) {
      const c = pages[i];
      stampPage(c, i, pages.length, head || 'SpaceBook');
      jp.push(await jpegOf(c));
      c.width = 1; c.height = 1;                                              // free the picture's memory
      step('Saving the PDF file… ' + (i + 1) + '/' + pages.length);
    }
    return jp;
  }

  async function handleChapterPdf(mode, isDownloadOnly) {
    if (busy || !EDITIONS[mode]) return;
    if (isDownloadOnly && !(window.SBHost && typeof window.SBHost.onAction === 'function')) askNotify();     // still in the tap: says when the PDF is saved
    ensureModal();
    const L = labels();
    if (!(await allowed(L.info))) return;
    busy = true;
    const opt = modalEl.querySelector(`.sbdl-opt[data-mode="${mode}"]`);
    if (opt) opt.classList.add('busy');
    const step = t => status(`<span class="sbdl-spin" aria-hidden="true"></span><span>${esc(t)}</span>`);
    activeMode = mode;
    try {
      hush(true);
      let parts, L2;
      try {
        if (before) { step('Opening the chapter…'); await before(); before = null; }
        L2 = labels();
        step('Preparing the lesson pages…');
        parts = await gather(mode, step);
      } finally { setTimeout(() => hush(false), 400); }
      if (!isDownloadOnly) {
        step('Opening the page view…');
        await wait(60);
        busy = false;
        closeDownloadModal();
        openViewer(mode, parts, L2, false);
        return;
      }
      const inApp = !!(window.SBHost && typeof window.SBHost.onAction === 'function');
      if (inApp) {
        step('Making the PDF of the whole chapter…');
        openViewer(mode, parts, L2, false, true);
        await ready();
        // the app writes the PDF from this page (ui/web/PdfSave.kt) and says when it is done: the page view stays until then
        const saved = new Promise(r => { window.SBPdfSaved = ok => { window.SBPdfSaved = null; r(ok !== false); }; setTimeout(() => r(null), 120000); });
        printNow();
        const ok = await saved;
        closeViewer();
        if (ok === false) status('The PDF could not be saved. Please try again.', true);
        else status('Downloaded. The PDF is in Downloads, see your notifications.', false, true);
      } else {
        // the notes first: the pages open at once, and their PDF is made in the background (the PDF downloads tray, 5c)
        step('Opening the pages…');
        openViewer(mode, parts, L2, false, false);
        await ready();
        const doc = viewer.querySelector('.sbdl-doc');
        const j = addJob(mode, L2, doc ? doc.outerHTML : docHtml(mode, parts, L2));
        viewer.dataset.job = String(j.id);
        viewBtn(j);
        status('The pages are open. The PDF is being made in the background and saves itself; see PDF downloads.', false, true);
        busy = false;
        closeDownloadModal();
      }
    } catch (err) {
      console.error('Chapter PDF error:', err);
      closeViewer();
      status(err && err.code === 'noslo' ? 'This chapter has no Board SLO questions yet.' : err && err.code === 'noex' ? 'This chapter has no exercise questions.' : 'The pages could not be prepared. Please try again.', true);
    } finally {
      busy = false;
      if (opt) opt.classList.remove('busy');
    }
  }

  window.SBOpenChapterDownloadModal = openChapterDownloadModal;
  window.SBCloseDownloadModal = closeDownloadModal;
  window.SBHandleChapterPdf = handleChapterPdf;

  /* ---------------------------------------------------------------- 6. Place Download Button in Chapter Banner */
  let placedChapterKey = '';
  function placeButton() {
    // no chapter header on screen (the page is starting): nothing to place, and no chapter data is read (on lazy.html reading it loaded
    // a whole book, js/bio_data.js, while the page started)
    const bar = document.querySelector('.math-compact-header-bar, .math-header-bar, .c12x-header-bar, .bk-top-bar, .subj-header-bar');
    if (!bar) return;
    const info = chapterInfo();
    const key = `${info.fullSubjId}-${info.num}`;

    let btn = bar.querySelector('.sbct-dl');
    if (btn && placedChapterKey === key) return;

    if (!btn) {
      btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'sbct-dl sbct-btn';
      btn.innerHTML = '⬇ Download';
      btn.style.marginLeft = 'auto';
      btn.style.marginRight = '8px';
      btn.style.background = '#0284c7';
      btn.style.color = '#ffffff';
      btn.style.fontWeight = '800';
      btn.style.fontSize = '0.85rem';
      btn.style.padding = '4px 12px';
      btn.style.borderRadius = '6px';
      btn.style.border = 'none';
      btn.style.cursor = 'pointer';
      btn.style.display = 'inline-flex';
      btn.style.alignItems = 'center';
      btn.style.gap = '4px';
      btn.style.boxShadow = '0 2px 8px rgba(2, 132, 199, 0.4)';
      btn.addEventListener('click', e => {
        e.preventDefault();
        e.stopPropagation();
        openChapterDownloadModal();
      });

      const fsBtn = bar.querySelector('.sb-fs-btn, button.full-screen-btn, button[onclick*="toggleFullScreen"]');
      if (fsBtn) bar.insertBefore(btn, fsBtn);
      else bar.appendChild(btn);
    }
    placedChapterKey = key;
  }

  /* ---------------------------------------------------------------- 7. Mutation Observer & Startup */
  function start() {
    fitHeader();
    placeButton();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', start);
  } else {
    start();
  }

  let t = 0;
  new MutationObserver(list => {
    // changes made only inside the More menu (built here) are not a reason to look again
    if (moreMenu && list.every(m => m.target === moreMenu || moreMenu.contains(m.target))) return;
    if (t) return;
    t = setTimeout(() => {
      t = 0;
      try {
        fitHeader();
        placeButton();
      } catch (e) {}
    }, 100);
  }).observe(document.documentElement, { childList: true, subtree: true });
})();
