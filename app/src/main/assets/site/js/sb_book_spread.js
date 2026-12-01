/* Open-book view for the reviewed books (and Class 6 Mathematics exercises).
 * Wide screens and full screen show two facing pages; a NARROW screen and the Android app show the SAME printed pages, one at a time
 * (bk-single), so a phone reads exactly what the website reads: the same text, the same exercises, the same Ans buttons. 
 * In full screen the Exercises tab shows each exercise as the printed book does: two facing pages
 * (odd page on the left, even page on the right), question numbers in green squares, answer options in a row,
 * a green "Exercise" banner and the yellow page-number circle on a green footer bar.
 * The pages are rebuilt from the same reviewed book data (MATH_6_DATA) the Lessons tab uses, so the page that
 * holds the end of the lesson and the start of the exercise appear together. Outside full screen nothing changes. */
(function () {
  'use strict';
  const realFs = () => !!(document.fullscreenElement || document.webkitFullscreenElement || document.querySelector('.sb-fs-fallback'));
  // The website's wide screens show the reader the way full screen does (thin chapter rail, tight header and tabs, the open book);
  // the Android app (html.sbapp, set after the page loads, so asked each time) and narrow screens keep their own layout.
  const wide = window.matchMedia ? window.matchMedia('(min-width:761px)') : null;
  const look = () => !!wide && wide.matches;
  const fsOn = () => realFs() || look();
  const esc = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));

  // One rule for the compact reader look: in full screen (every width) and, inside the page, on the website's wide screens.
  // thin = only while the chapter rail is closed; lookBody = what the in-page version says when it differs.
  const FS_HOST = ['.math-unified-view.sb-fs-host:fullscreen', '.math-unified-view.sb-fs-fallback'];
  const LOOK_HOST = '.math-unified-view.sb-fs-host';
  function compact(sub, body, thin, lookBody) {
    const not = thin ? ':not(.sb-rail-open)' : '', tail = sub ? ' ' + sub : '';
    return `@media(min-width:761px){${LOOK_HOST}${not}${tail}{${lookBody || body}}}${FS_HOST.map(h => h + not + tail).join(',')}{${body}}`;
  }

  const css = `
  .bk-unit-banner{display:flex;flex-wrap:wrap;align-items:baseline;gap:.35rem .8rem;margin:0 0 1rem;padding:1rem 1.2rem;border-radius:12px;background:linear-gradient(135deg,#1e3a8a,#2563eb 60%,#0ea5e9);color:#fff;box-shadow:0 6px 16px rgba(30,58,138,.25)}
  .bk-unit-no{font-size:.95rem;font-weight:800;letter-spacing:.04em;text-transform:uppercase;background:rgba(255,255,255,.2);padding:.15rem .6rem;border-radius:999px}
  .bk-unit-t{font-size:1.45rem;font-weight:900;line-height:1.3}
  .bk-unit-ur{flex-basis:100%;font-size:1.25rem;line-height:1.9;text-align:right;opacity:.95}
  .bk-wrap{margin:0 0 2.2rem;content-visibility:auto;contain-intrinsic-size:auto 1250px}
  .bk-wrap.bk-one{margin:0 0 1.1rem;contain-intrinsic-size:auto 900px}
  .bk-wrap.bk-folded{margin:0 0 1.4rem;contain-intrinsic-size:auto 260px}
  .bk-ex-sheet{margin:0 0 1.6rem}
  .bk-ex-sheet .sb-cslo-page .c12x-sheet .bk-page.bk-ex-in{min-height:0!important;padding:0 0 .3rem!important;margin:0;background:none;border-radius:0;font-family:inherit;overflow:visible!important;max-height:none!important}
  .bk-ex-sheet .bk-ex-in>.sbl-tools,.bk-ex-sheet .bk-ex-in>.bk-foot{display:none}
  .bk-ex-sheet .bk-ex-in .sb-topic-head .math-badge,.bk-ex-sheet .bk-ex-in .para-lang-tabs-bar,.bk-ex-sheet .bk-ex-in .sb-topic-tools,
  .bk-ex-sheet .bk-ex-in div>span:first-child:has(+ .para-text-box){display:none!important}
  .bk-ex-sheet .bk-ex-in .sb-topic-head h4{margin:.2rem 0!important;color:#b91c1c!important;font:700 1.15rem 'Times New Roman',Georgia,serif!important}
  .bk-ex-sheet .bk-ex-in .sb-topic-head{cursor:default;pointer-events:none;border:0!important;padding:0!important}
  .bk-ex-sheet .bk-ex-in .m6-exercise-t{display:none}
  .bk-ex-sheet .bk-ex-in .m6-exercise{margin:0;padding:0;border:0;background:none;box-shadow:none}
  .bk-folded>.bk-head label,.bk-folded .bk-fold-btn{display:none}
  .bk-opened>.bk-cards{display:none}
  .bk-fold-btn{margin-inline-end:6rem;border:1px solid #cbd5e1;background:#fff;color:#334155;border-radius:999px;padding:.25rem .8rem;font:700 .82rem system-ui,sans-serif;cursor:pointer}
  .bk-fold-btn:hover{background:#f1f5f9}
  .bk-cards{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1.1rem 1.4rem;max-width:1500px;margin:0 auto}
  @media(max-width:900px){.bk-cards{grid-template-columns:1fr}}
  .bk-card{position:relative;display:flex;align-items:center;gap:1.1rem;min-height:7.2rem;padding:1.1rem 1.2rem 1.1rem 1.35rem;border:0;border-left:5px solid var(--bk-c);border-radius:14px;
    background:linear-gradient(170deg,#fff 62%,var(--bk-t) 100%);box-shadow:0 6px 18px rgba(15,23,42,.08),0 0 0 1px #e2e8f0;text-align:left;cursor:pointer;font:inherit;color:#0f172a;overflow:hidden;transition:transform .12s,box-shadow .12s}
  .bk-card:hover{transform:translateY(-2px);box-shadow:0 10px 24px rgba(15,23,42,.13),0 0 0 1px #cbd5e1}
  .bk-card:focus-visible{outline:3px solid var(--bk-c);outline-offset:2px}
  .bk-card-ic{flex:0 0 4.6rem;height:4.6rem;display:grid;place-items:center;border-radius:14px;background:var(--bk-t);font-size:2.3rem;font-weight:900;font-style:italic;color:var(--bk-c);font-family:Georgia,serif}
  .bk-card-tx{flex:1;min-width:0;display:flex;flex-direction:column;align-items:flex-start;gap:.3rem}
  .bk-card-no{background:var(--bk-c);color:#fff;font:800 .85rem system-ui,sans-serif;padding:.12rem .6rem;border-radius:999px}
  .bk-card-t{font:800 1.15rem/1.3 system-ui,'Segoe UI',sans-serif;color:#0f172a}
  .bk-card-t[dir=rtl],.bk-card-s[dir=rtl]{align-self:stretch;text-align:right;font-family:'Noto Nastaliq Urdu','Jameel Noori Nastaleeq',serif;line-height:2}
  .bk-card-s{font:500 .95rem/1.4 system-ui,sans-serif;color:#475569}
  .bk-card-ch{flex:0 0 2.6rem;height:2.6rem;display:grid;place-items:center;border-radius:50%;background:#fff;box-shadow:0 2px 8px rgba(15,23,42,.15);color:var(--bk-c)}
  /* folded pages are thin rows (owner, 2026-11-04: six rows on the first view) and flow as one list across the spreads, so a page with
     two headings leaves no hole beside it; the "Textbook pages" line comes back when a page is opened (every card already says its page) */
  :has(>.bk-wrap.bk-folded){display:grid;grid-template-columns:repeat(2,minmax(0,1fr));grid-auto-rows:max-content;align-content:start;gap:.5rem 1rem;align-items:start}
  :has(>.bk-wrap.bk-folded)>:not(.bk-folded){grid-column:1/-1}
  @media(max-width:900px){:has(>.bk-wrap.bk-folded){grid-template-columns:minmax(0,1fr)}}
  .bk-wrap.bk-folded,.bk-wrap.bk-folded>.bk-cards{display:contents}
  .bk-wrap.bk-folded>.bk-head{display:none}
  .bk-card{min-height:0;gap:.7rem;padding:.45rem .8rem .45rem .9rem;border-left-width:4px;border-radius:10px;box-shadow:0 2px 6px rgba(15,23,42,.06),0 0 0 1px #e2e8f0}
  .bk-card:hover{transform:none;box-shadow:0 4px 12px rgba(15,23,42,.12),0 0 0 1px #cbd5e1}
  .bk-card-ic{flex:0 0 2.3rem;height:2.3rem;border-radius:9px;font-size:1.2rem}
  .bk-card-tx{flex-direction:row;flex-wrap:wrap;align-items:center;column-gap:.5rem;row-gap:0}
  .bk-card-no{font-size:.72rem;padding:.05rem .45rem}
  .bk-card-t{flex:1;min-width:0;font-size:.98rem;line-height:1.35;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .bk-card-t[dir=rtl]{line-height:1.7}
  .bk-card-s{flex-basis:100%;min-width:0;font-size:.85rem;line-height:1.35;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .bk-card-ch{flex:0 0 1.8rem;height:1.8rem;box-shadow:0 1px 4px rgba(15,23,42,.15)}
  .bk-card-ch svg{width:16px;height:16px}
  /* .bk-spread.bk-single: .bk-spread (below, display:grid with two columns) came later and won, so a lone page (Class 6 Quran ch. 1) filled only half the width */
  .bk-spread.bk-single{display:block;max-width:760px;box-shadow:0 2px 10px rgba(15,23,42,.18),0 0 0 1px #cbd5e1}
  .bk-single::before{display:none}
  .bk-single .bk-page,.bk-page.bk-solo{border-radius:6px;background:#fff;min-height:0;padding:1rem .85rem 3.4rem}
  .bk-one .bk-head{font-size:.85rem;margin-bottom:.35rem}
  .bk-single .bk-page table{display:block;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch}
  .bk-single .bk-page td,.bk-single .bk-page th{overflow-wrap:normal;word-break:normal;min-width:3.2em}
  @media print{.bk-wrap{content-visibility:visible}}
  .bk-head{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:.6rem 1.2rem;max-width:1500px;margin:0 auto .55rem;font:700 .92rem system-ui,sans-serif;color:#334155}
  .bk-head b{color:#15803d}
  .bk-head label{display:inline-flex;align-items:center;gap:.4rem;font-weight:600;cursor:pointer}
  .bk-spread{position:relative;display:grid;grid-template-columns:1fr 1fr;max-width:1500px;margin:0 auto;background:#fff;border-radius:6px;box-shadow:0 12px 34px rgba(15,23,42,.28),0 0 0 1px #cbd5e1}
  .bk-page{position:relative;min-width:0;padding:1.6rem 2.1rem 4.4rem;min-height:min(56vw,1250px);font-family:Arial,'Segoe UI',system-ui,sans-serif;color:#111827}
  .bk-left{border-radius:6px 0 0 6px;background:linear-gradient(90deg,#fff 90%,#e5e7eb 100%)}
  .bk-right{border-radius:0 6px 6px 0;background:linear-gradient(270deg,#fff 90%,#e5e7eb 100%)}
  .bk-spread::before{content:"";position:absolute;z-index:2;top:0;bottom:0;left:50%;width:2px;transform:translateX(-50%);background:linear-gradient(180deg,#cbd5e1,#94a3b8 50%,#cbd5e1);pointer-events:none}
  .bk-page .m6-tools,.bk-page .m6-help{display:none}
  .bk-page .m6-root{font-size:1.02rem;line-height:1.62;color:#111827}
  .bk-page .m6-root::after{content:"";display:block;clear:both}
  .bk-page .m6-m{margin:.2rem 0}
  .bk-page .m6-h3{display:block;width:max-content;max-width:100%;background:linear-gradient(180deg,#34b36b,#17894b);color:#fff;font-size:1.3rem;font-weight:800;padding:.25rem 1.1rem;margin:.9rem 0 .5rem;border-radius:7px;box-shadow:0 2px 0 rgba(0,0,0,.18)}
  .bk-page .m6-h3 .m6-hsub{color:#dcfce7}
  .bk-page .m6-h4{color:#1e3a8a;font-weight:800;font-size:1.1rem;margin:.8rem 0 .25rem}
  .bk-spread .bk-page .m6-exercise{border:0!important;border-radius:0;padding:0;margin:.3rem 0 .4rem;background:none;box-shadow:none}
  .bk-page .m6-exercise-t:empty{display:none}
  .bk-page .m6-exercise-t{display:block;width:max-content;margin:.1rem auto .7rem;padding:.4rem 2.2rem;background:linear-gradient(180deg,#34b36b,#17894b);color:#fff;font-size:1.2rem;font-weight:800;border-radius:0;clip-path:polygon(7% 0,100% 0,93% 100%,0 100%)}
  .bk-page .m6-q{margin:.7rem 0;font-weight:700}
  .bk-page .m6-qno{display:inline-flex;align-items:center;justify-content:center;min-width:1.55rem;height:1.55rem;padding:0 .2rem;margin-inline-end:.55rem;background:#16a34a;color:#fff;border-radius:3px;font-weight:800;font-size:.95rem;vertical-align:.05em;box-shadow:inset 0 0 0 1px rgba(255,255,255,.35)}
  .bk-page .m6-qno:empty{display:none}
  .bk-page .m6-parts{display:flex;flex-wrap:wrap;gap:.25rem 1.9rem;margin:.35rem 0 .2rem 2.2rem;font-weight:400}
  .bk-page .m6-parts.block{display:block}
  .bk-page .m6-part{margin:.25rem 0}
  .bk-page .m6-part strong{font-weight:400}
  .bk-page .m6-box{background:#fff;border:1px solid #475569;border-radius:3px;position:relative;margin:1.5rem 0 .9rem;padding:.9rem .8rem .5rem}
  .bk-page .m6-box-t{position:absolute;top:-.95rem;left:-.35rem;margin:0;padding:.12rem 1rem;background:#15803d;color:#fff;font-size:.85rem;font-weight:800;font-style:italic;clip-path:polygon(6% 0,100% 0,94% 100%,0 100%)}
  .bk-page .m6-box.prior{float:right;width:40%;margin:2.6rem 0 1rem 1.2rem}
  .bk-spread .bk-page .c1-instr{background:none;padding:0;border-radius:0;font-weight:400;margin:.3rem 0}
  .bk-page .m6-box.prior .m6-ul{font-size:.9rem;margin:0;padding-left:1.1rem}
  .bk-page .m6-eq{text-align:left}
  .bk-spread .bk-page .m6-fig{margin:.6rem auto;padding:.4rem;box-shadow:none;background:none;text-align:center}
  .bk-spread .bk-page .m6-fig svg{min-width:0!important;max-width:min(100%,440px)!important;height:auto}
  .bk-spread .bk-page .m6-fig figcaption{font-size:.9rem}
  .bk-dom .bk-page>*:not(.bk-foot){margin-top:0!important}
  .bk-dom .bk-page .math-accordion-body{display:block!important;border-top:0!important;margin-top:.3rem!important;padding-top:0!important}
  .bk-dom .bk-page .math-acc-icon,.bk-dom .bk-page .sb-card-fs,.bk-dom .bk-page .sb-fs-btn{display:none!important}
  .bk-dom .bk-page .math-acc-header{pointer-events:none;cursor:default}
  .bk-dom .bk-page .math-topic-card,.bk-dom .bk-page .para-card{border:0!important;box-shadow:none!important;background:none!important;padding:0!important}
  .bk-blank{background:#f8fafc}
  .bk-foot{position:absolute;left:1.6rem;right:1.6rem;bottom:1.1rem;height:15px;border-radius:8px;background:linear-gradient(180deg,#22c55e,#15803d)}
  .bk-no{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:2.5rem;height:2.5rem;display:flex;align-items:center;justify-content:center;border-radius:50%;background:#facc15;border:2px solid #fff;box-shadow:0 0 0 2px #ca8a04;font:800 1rem system-ui,sans-serif;color:#111827}
  .bk-spread .bk-page .m6-h4.c1-banner{display:block;width:auto;background:none;box-shadow:none;border-radius:0;padding:0;margin:.8rem 0 .25rem;color:#1e3a8a!important;font-size:1.12rem;font-weight:800}
  .bk-spread .bk-page .m6-h4.c1-banner .m6-hsub{color:#475569!important}
  .bk-spread .bk-page .m6-h3.c1-banner{display:block;width:max-content;max-width:100%;background:linear-gradient(180deg,#34b36b,#17894b);color:#fff;font-size:1.3rem;font-weight:800;padding:.25rem 1.1rem;margin:.9rem 0 .5rem;border-radius:7px}
  .bk-page .katex-display>.katex{text-align:left}
  .bk-spread:not(.bk-ans) .sb-ans,.bk-spread:not(.bk-ans) .sb-solve,.bk-spread:not(.bk-ans) .m6-ans{display:none!important}
  ${compact('', 'grid-template-columns:76px minmax(0,1fr)!important')}
  @media(min-width:761px){.math-unified-view.sb-fs-host.sb-rail-open,.math-unified-view.sb-fs-host.sb-rail-open:is(:fullscreen,.sb-fs-fallback){grid-template-columns:292px minmax(0,1fr)!important}}
  ${compact('.math-ch-sidebar :is(.mcb-info,.math-sidebar-title-wrap,.rt-filter,.mcb-check)', 'display:none!important', 1)}
  ${compact('.math-ch-sidebar .math-ch-btn', 'justify-content:center;padding:.55rem 0;gap:0', 1)}
  ${compact('.math-ch-sidebar-header', 'justify-content:center;padding:.8rem .3rem', 1)}
  ${compact('.math-ch-sidebar .rt-done::before', 'content:none!important;display:none!important', 1)}
  ${compact('.math-ch-sidebar .rt-done::after', 'content:none!important;display:none!important', 1)}
  .bk-nav{position:fixed;left:50%;bottom:16px;transform:translateX(-50%);z-index:9100;display:flex;align-items:center;gap:.4rem;padding:.3rem;background:rgba(15,23,42,.92);color:#fff;border-radius:999px;box-shadow:0 6px 20px rgba(15,23,42,.4);font:700 .9rem system-ui,sans-serif}
  .bk-nav[hidden]{display:none}
  .bk-nav button{border:0;border-radius:999px;background:#16a34a;color:#fff;font:700 .9rem system-ui,sans-serif;padding:.45rem 1rem;cursor:pointer}
  .bk-nav button:hover:not(:disabled){background:#15803d}
  .bk-nav button:disabled{background:#475569;cursor:default;opacity:.6}
  .bk-nav span{min-width:7.5rem;text-align:center}
  ${compact('', 'padding:0!important;gap:.4rem!important')}
  ${compact('.math-ch-sidebar', 'max-height:100vh!important;border-radius:0!important', 0, 'border-radius:0!important')}
  ${compact('.math-topic-area', 'max-height:100vh!important;border-radius:0!important', 0, 'border-radius:0!important')}
  ${compact('.math-compact-header-bar', 'padding:.2rem .8rem!important;min-height:0!important;margin:0!important;border-radius:0!important')}
  ${compact('.math-compact-header-bar *', 'line-height:1.2!important')}
  ${compact('.math-nav-tabs', 'padding:.1rem .6rem!important;margin:0!important;min-height:0!important;gap:.2rem!important')}
  ${compact('.math-nav-tabs button', 'padding:.3rem .8rem!important;font-size:.85rem!important')}
  ${compact('.math-ch-sidebar-header', 'padding:.35rem .3rem!important;min-height:0!important')}
  ${compact('.sb-fs-btn', 'top:.2rem!important;padding:.2rem .55rem!important')}
  ${compact('.topic-sub-tabs-bar-fixed:empty', 'display:none!important')}
  ${compact('.topic-sub-tabs-bar-fixed', 'margin-bottom:.3rem!important')}
  ${compact('.math-tab-content-scroll', 'padding-top:.3rem!important')}
  @media(min-width:761px){.math-unified-view.sb-fs-host:not(.sb-fs-fallback){margin:-14px -22px 0!important}}
  .bk-page{min-height:0!important;padding:.55rem 1.6rem 3.4rem!important}
  .bk-page .m6-root{font-size:.96rem;line-height:1.5}
  .bk-wrap{margin:0 0 .6rem}
  .bk-head{margin-bottom:.25rem}
  .bk-modal{position:fixed;inset:0;z-index:9300;background:rgba(15,23,42,.62);display:flex;align-items:center;justify-content:center;padding:2.5vh 3vw}
  .bk-modal-card{position:relative;width:fit-content;min-width:min(440px,100%);max-width:min(1280px,100%);height:auto;max-height:100%;background:#fff;border-radius:14px;box-shadow:0 20px 60px rgba(0,0,0,.5);display:flex;flex-direction:column;overflow:hidden}
  .bk-modal-bar{display:flex;justify-content:space-between;align-items:center;padding:.5rem .9rem;background:#0f172a;color:#fff;font:700 .95rem system-ui,sans-serif}
  .bk-modal-x{border:0;border-radius:999px;background:#ef4444;color:#fff;font:700 .9rem system-ui,sans-serif;padding:.35rem 1rem;cursor:pointer}
  .bk-modal-body{flex:1 1 auto;min-height:0;overflow:auto;padding:1rem 1.4rem 1.6rem}
  .bk-modal-body .sb-solve{display:block!important;max-width:none;margin:0}
  /* owner, 2026-11-04: each of the two facing pages has its own scroll bar, so scrolling one page leaves the other where it is, and a short page
     is not a blank column beside a long one. The spread is as tall as the reading area (--bk-vh, set by fitPages); the page number bar heads its page (it scrolls with the page: the page tabs bar is the one that stays in view). */
  @media (min-width:901px){
    .bk-spread:not(.bk-single){height:calc(var(--bk-vh,80vh) - 2.6rem);min-height:22rem;overflow:hidden}
    .bk-spread:not(.bk-single)>.bk-page{min-height:0!important;height:100%;overflow-y:auto;overscroll-behavior-y:auto;scrollbar-width:none;padding-bottom:1.6rem!important}
    /* owner, 2026-11-04 (later): no scroll bars on the pages; each page still scrolls on its own with the wheel, a swipe or the keys */
    .bk-spread:not(.bk-single)>.bk-page::-webkit-scrollbar{display:none;width:0}
    .bk-spread:not(.bk-single)>.bk-page>.bk-foot{position:relative;left:auto;right:auto;bottom:auto;display:block;margin:.6rem 0 1.6rem}
  }
  @media (max-width:900px){.bk-spread{grid-template-columns:1fr}.bk-spread::before{display:none}.bk-page{min-height:0}}
  `;
  function addCss() { if (document.getElementById('sb-book-spread-css')) return; const s = document.createElement('style'); s.id = 'sb-book-spread-css'; s.textContent = css; document.head.appendChild(s); }

  const tabBox = () => document.getElementById('subjTabContent') || document.getElementById('mathTabContent');
  const R = () => window.MATH6_READER;
  const LIB_N = id => window['CLS' + String(id).replace('cls', '') + '_BOOKS'] || {};
  const MATHD = {
    cls5: () => typeof MATH_5_DATA !== 'undefined' ? MATH_5_DATA : null,
    cls6: () => typeof MATH_6_DATA !== 'undefined' ? MATH_6_DATA : null,
    cls7: () => typeof MATH_7_DATA !== 'undefined' ? MATH_7_DATA : null,
    cls8: () => typeof MATH_8_DATA !== 'undefined' ? MATH_8_DATA : null,
    cls11: () => typeof MATH_11_DATA !== 'undefined' ? MATH_11_DATA : null
  };

  // the book of one Maths class: its own word list and printed key, and its class number, so that the Class 6 renderer that draws the pages reads that class's
  // answers (the SpaceBook solution ids repeat from class to class: "s814" is a different answer in Class 5, 6, 7 and 8)
  function mathRes(classId, arr, ch) {
    const n = String(classId).replace('cls', '');
    return {key: classId + ':math', units: arr, ch, wrap: n !== '6', cls: n, words: window['MATH_' + n + '_WORDS'], book: window['MATH_' + n + '_BOOK'], rtl: false};
  }

  // which reviewed book (units of sections of blocks) a workspace is showing
  function resolve(subjKey, classId, chIdx) {
    if (classId === 'cls11v') classId = 'cls11';
    const lib = classId === 'cls10' && subjKey === 'isl' ? LIB_N('cls9') : classId === 'cls9' && subjKey === 'islopt' ? LIB_N('cls10') : LIB_N(classId);
    const B = lib[subjKey];
    if (B && B.units && B.units.length) {
      let ch;
      if (B.book && B.book.byNumber) {
        const list = typeof getSubjectChapterList === 'function' ? getSubjectChapterList(subjKey, classId) : [];
        const cur = list[chIdx], no = cur ? String(cur.num || cur.number) : null;
        ch = no && B.units.find(u => String(u.number) === no && (u.sections || []).length);
      } else ch = B.units[chIdx] || B.units[0];
      if (!ch) return null;
      const langs = (B.book && B.book.langs) || ['en'];
      return {key: classId + ':' + subjKey, units: B.units, ch, front: B.book && B.book.frontMatter, back: B.book && B.book.backMatter, words: B.words, book: B.book, wrap: true, rtl: langs[0] !== 'en'};
    }
    if (subjKey === 'math' && MATHD[classId]) {
      const arr = MATHD[classId]();
      const ch = arr && (arr[chIdx] || arr[0]);
      if (!ch || ch.legacy) return null;
      return mathRes(classId, arr, ch);
    }
    return null;
  }

  // every printed page of the book in order: {key, printed, pdf, blocks, units:Set}
  // Only the chapter on show is read, with the units whose text is here already (front matter for the first chapter's contents page):
  // a book split per chapter (js/core/lazy.js SBChapter) keeps each unit's sections in that unit's own file, and paging every unit read
  // every chapter file, so opening one chapter downloaded the whole book. A unit left out stands as an empty unit (same index, no pages).
  const cache = new Map();
  // the first unit with sections after the front matter; a unit whose file is not read yet counts as one (reading it to look would load it)
  const firstUnit = (units, fm) => units.findIndex((u, i) => i !== fm && (window.SBChapter && SBChapter.pending && SBChapter.pending(u) || (u.sections || []).length));
  function pagesOf(res, ui) {
    const S = window.SBChapter, fm = res.units.findIndex(isFrontMatter);
    const firstReal = firstUnit(res.units, fm);
    const take = (u, i) => !(S && S.pending) || i === ui || !S.pending(u) || (i === fm && ui === firstReal);
    const units = res.units.map((u, i) => (take(u, i) ? u : {number: u.number, title: u.title, sections: []}));
    const ck = res.key + '|' + units.map((u, i) => (u === res.units[i] ? 1 : 0)).join('');
    if (cache.has(ck) && cache.get(ck).units === res.units) return cache.get(ck).pages;
    const pages = [], byKey = new Map();
    let cur = null, anon = 0;
    const enter = (m, u) => {
      const key = m.pdf != null ? 'p' + m.pdf : 'n' + (anon++);
      if (!byKey.has(key)) { const pg = {key, printed: m.printed != null ? m.printed : null, pdf: m.pdf, blocks: [], units: new Set()}; byKey.set(key, pg); pages.push(pg); }
      cur = byKey.get(key);
      if (u != null) cur.units.add(u);
    };
    const put = (b, u, si) => {
      if (!cur) { cur = {key: 'x0', printed: null, pdf: null, blocks: [], units: new Set()}; byKey.set('x0', cur); pages.push(cur); }
      if (u != null) cur.units.add(u);
      cur.blocks.push(b);
      (cur.from || (cur.from = [])).push(u == null ? null : u + ':' + si);
    };
    // MCQ option lines are folded into their question first (js/math6_reader.js), also when the options are printed on the next page
    const fold = l => window.M6FoldOptions ? window.M6FoldOptions(l) : l;
    const feed = (list, u, si) => (fold(list) || []).forEach(b => {
      if (b.t === 'page') { enter(b, u); return; }
      // an exercise / box that runs over a page break is cut at its page markers, one piece per page
      if (b.blocks && b.blocks.some(x => x.t === 'page')) {
        let chunk = [], first = true;
        const flush = () => { if (chunk.length) put(Object.assign({}, b, {blocks: chunk, id: first || b.t !== 'exercise' ? b.id : ''}), u, si); first = false; chunk = []; };
        fold(b.blocks).forEach(x => { if (x.t === 'page') { flush(); enter(x, u); } else chunk.push(x); });
        flush();
        return;
      }
      put(b, u, si);
    });
    feed(res.front, null);
    // a unit with no page marker at all (a 'pages not available' placeholder) stands on a page of its own; it must not be appended to the last page of
    // the unit before it, which would show that unit's lesson under the placeholder's heading (Class 2 Urdu: pages 67-68 under lessons 11-16)
    const hasMarker = u => (u.sections || []).some(sec => JSON.stringify(sec.blocks || []).indexOf('"t":"page"') >= 0);
    const paged = units.some(hasMarker);
    units.forEach((u, i) => {
      if (paged && !hasMarker(u)) { cur = null; const key = 'n' + (anon++); const pg = {key, printed: null, pdf: null, blocks: [], units: new Set()}; byKey.set(key, pg); pages.push(pg); cur = pg; }
      (u.sections || []).forEach((sec, si) => feed(sec.blocks, i, si));
    });
    feed(res.back, null);
    openerAlone(pages, units);
    // a page with nothing on it (only its number) is not shown: no blank page in the book
    const kept = pages.filter(p => p.blocks.length);
    cache.set(ck, {units: res.units, pages: kept});
    return kept;
  }

  // A unit's first page shows only its opening (the unit title and Student Learning Outcomes); the Introduction and the lesson that the
  // printed book starts on that same page begin on the unit's second page, ahead of what that page already holds. Same rule for every
  // book, and the phone draws the same pages.
  const OPENER = /learning outcomes|حاصلاتِ? ?تعل|حاصلات|زده کړې پایلې|^\s*(unit|chapter|lesson|باب|سبق|څپرکی)\s*[\w؀-ۿ]+\s*[:：]/i;
  const INTRO = /introduction|تعارف|پېژندنه|^\s*\d+\.[01]\s/i;
  const textOf = b => String(b.en || b.ur || b.ps || b.ar || b.text || '');
  function isOpener(sec) {
    if (!sec) return false;
    if (/-opening$/.test(String(sec.id || '')) || OPENER.test(String(sec.title || ''))) return true;
    return (sec.blocks || []).some(b => b.slo || (b.t === 'h' || b.t === 'p') && OPENER.test(textOf(b)));
  }
  function openerAlone(pages, units) {
    units.forEach((u, i) => {
      if (!isOpener((u.sections || [])[0])) return;
      const tag = i + ':0';
      const at = pages.findIndex(p => p.from && p.from.some(f => f != null && f.indexOf(i + ':') === 0));
      if (at < 0) return;
      const pg = pages[at], start = pg.from.indexOf(tag);
      if (start < 0) return;
      // the first block of a later section of this unit; or, inside the opening section, an Introduction heading after its outcomes list
      let cut = pg.from.findIndex((f, k) => k > start && f !== tag && f != null && f.indexOf(i + ':') === 0);
      if (cut < 0) {
        const lastSlo = pg.blocks.reduce((m, b, k) => b.slo && pg.from[k] === tag ? k : m, -1);
        if (lastSlo >= 0) cut = pg.blocks.findIndex((b, k) => k > lastSlo && b.t === 'h' && INTRO.test(textOf(b)));
      }
      if (cut <= start) return;
      const moved = pg.blocks.splice(cut), from = pg.from.splice(cut);
      let next = pages.slice(at + 1).find(p => p.units.has(i));
      if (!next) { next = {key: pg.key + '-2', printed: null, pdf: null, blocks: [], from: [], units: new Set([i])}; pages.splice(at + 1, 0, next); }
      next.blocks.unshift(...moved);
      next.from = from.concat(next.from || []);
    });
  }

  // odd printed page on the first side, even on the second, whatever order the data lists them in (a unit's sections need not follow the printed order, and
  // pairing only the next item left pages 5, 8, 9, 6, 7, 10 each beside an empty side); a page whose partner is not in the book stands alone and is drawn as a
  // single page (book()), never beside a blank half
  function spreadsOf(pages) {
    const out = [], used = new Set(), byNo = new Map();
    pages.forEach(p => { if (p.printed != null && !byNo.has(p.printed)) byNo.set(p.printed, p); });
    for (let i = 0; i < pages.length; i++) {
      const p = pages[i];
      if (used.has(p)) continue;
      used.add(p);
      // pages without a printed number (the front matter: Scan 1, 3, 4 ...) face the next unnumbered page in reading order
      const next = pages[i + 1];
      if (p.printed == null && next && next.printed == null && !used.has(next)) { used.add(next); out.push([p, next]); continue; }
      const mate = p.printed == null ? null : byNo.get(p.printed % 2 === 1 ? p.printed + 1 : p.printed - 1);
      if (mate && mate !== p && !used.has(mate)) { used.add(mate); out.push(p.printed % 2 === 1 ? [p, mate] : [mate, p]); }
      else out.push(p.printed != null && p.printed % 2 === 0 ? [null, p] : [p, null]);
    }
    // two single pages next to each other face each other: a unit that opens on the book's contents pages and then an even page (Mutalia-e-Quran 12:
    // contents scans, then page 6) showed each page beside a blank half (owner, 2026-11-03)
    const merged = [];
    for (let i = 0; i < out.length; i++) {
      const a = out[i], b = out[i + 1];
      const one = s => s && (!s[0] || !s[1]);
      if (one(a) && one(b)) { merged.push([a[0] || a[1], b[0] || b[1]]); i++; }
      else merged.push(a);
    }
    return merged;
  }

  // short answer lists sit in one row like the book; long equations stay one per line; the dot after the question number goes
  function tidy(html) {
    const t = document.createElement('template');
    t.innerHTML = html;
    t.content.querySelectorAll('.m6-qno').forEach(n => { n.textContent = n.textContent.replace(/\.$/, ''); });
    // a part label typed with its bracket, "(i)", gets no second one: "(i))" reads "(i)"
    t.content.querySelectorAll('.m6-part > strong, .m11-part > strong').forEach(n => { if (/^\([^()]+\)\)$/.test(n.textContent)) n.textContent = n.textContent.slice(0, -1); });
    t.content.querySelectorAll('.m6-parts.block').forEach(p => {
      const short = [...p.querySelectorAll('.m6-part')].every(part => ownText(part, 2000).replace(/\s+/g, ' ').trim().length <= 30);
      if (short) p.classList.remove('block');
    });
    return t.innerHTML;
  }
  // the text of a part without its Ans button, answer box, hidden MathML copy and translation line, read straight from the nodes and cut off at `max`
  // characters (a part is "short" or it is not: there is no need to read all of a long one). The old way cloned every part, which cost 0.5 s a chapter.
  const SKIP_TEXT = '.sb-ans,.sb-solve,.katex-mathml,.m6-tr';
  function ownText(el, max) {
    let s = '';
    const walk = node => {
      for (let c = node.firstChild; c && s.length <= max; c = c.nextSibling) {
        if (c.nodeType === 3) s += c.data;
        else if (c.nodeType === 1 && !c.matches(SKIP_TEXT)) walk(c);
      }
    };
    walk(el);
    return s;
  }

  const label = pg => pg ? (pg.printed != null ? String(pg.printed) : pg.pdf != null ? 'Scan ' + pg.pdf : '') : '';
  // the front matter (cover, title, publication page, contents) of a book: hidden as a chapter, its contents page opens the first unit
  const isFrontMatter = u => !!u && (/^(FM|0)$/i.test(String(u.number == null ? '' : u.number).trim()) || /front\s*matter|ابتدائی صفحات|ابتدائیہ|لومړنۍ پاڼې/i.test(String(u.title || '') + ' ' + String(u.titleUrdu || '')));
  const TOC = /table\s+of\s+contents|contents|فہرست|فهرست|منځپانګه|د منځپانګې/i;
  const pageText = p => p.blocks.map(b => [b.en, b.ur, b.ps, b.text].filter(Boolean).join(' ') + ' ' + (b.items || []).map(i => i.en || i.ur || '').join(' ')).join(' ').slice(0, 1500);
  window.SBFrontMatter = {isFrontMatter};
  // the first page of a unit opens with a chapter banner, so a new chapter is seen at once (owner, 2026-11-03); set by book()
  let unitStarts = new Map();
  function bannerHtml(pg, currentUnit) {
    const u = unitStarts.get(pg);
    if (!u || !String(u.title || '').trim()) return '';
    if (currentUnit && u !== currentUnit && String(u.number) !== String(currentUnit.number)) return '';
    const no = u.number != null && u.number !== '' ? String(u.number) : '';
    const word = /^(FM|BM|[A-Z])$/.test(no) ? '' : (/[؀-ۿ]/.test(u.title || '') ? 'باب ' : 'Unit ');
    return `<div class="bk-unit-banner" role="heading" aria-level="2">${no && word ? `<span class="bk-unit-no">${esc(word + no)}</span>` : ''}<span class="bk-unit-t">${esc(u.title || '')}</span>${u.titleUrdu && u.titleUrdu !== u.title ? `<span class="bk-unit-ur" lang="ur" dir="rtl">${esc(u.titleUrdu)}</span>` : ''}</div>`;
  }
  function pageHtml(pg, extra, currentUnit) {
    const r = R();
    if (!pg) return `<article class="bk-page bk-blank ${extra}" aria-hidden="true"></article>`;
    const body = pg.blocks.length ? r.blocks(pg.blocks, {noPages: true, showAnswers: true}) : '';
    const banner = bannerHtml(pg, currentUnit);
    return `<article class="bk-page ${extra}${banner ? ' bk-unit-first' : ''}" data-key="${esc(pg.key)}" aria-label="Textbook page ${esc(label(pg))}">${banner}${r.root(body)}<div class="bk-foot"><span class="bk-no">${esc(label(pg))}</span></div></article>`;
  }

  // ── folded pages: a card for each heading of a page (the page number, the heading, a line under it); a click builds that spread ──
  let lazy = new Map(), lazyRes = null, cardNo = 0;
  const plainText = t => String(t || '').replace(/\$\$?([^$]*)\$\$?/g, '$1').replace(/\\[a-zA-Z]+/g, ' ').replace(/[{}^_*#`]/g, '').replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim();
  const clip = (t, n) => { t = plainText(t); return t.length > n ? t.slice(0, n - 1).replace(/\s+\S*$/, '') + '…' : t; };
  const CARD_LOOK = [['#2563eb', '#dbeafe', '📖'], ['#16a34a', '#dcfce7', '📚'], ['#7c3aed', '#ede9fe', '🧊'], ['#db2777', '#fce7f3', 'ƒx']];
  // ui: the chapter on show; a page shared with the next chapter lists only this chapter's headings (the units each block came from: pg.from)
  const norm = t => plainText(t).replace(/[\s:：،,.\-–]+/g, ' ').trim();
  function headsOf(pg, ui, fm, titles) {
    const out = [];
    let cur = null;
    // a heading printed in capitals ("LEARNING OUTCOMES") reads as a title on its card: "Learning Outcomes" (abbreviations like SI stay in capitals)
    const SMALL = /^(and|or|of|the|its|in|on|to|a|an|for|with|by|at)$/;
    const calm = t => /[a-z]/.test(t) || !/[A-Z]{3}/.test(t) ? t : t.toLowerCase()
      .replace(/(^|[\s(\-–])([a-z]+)/g, (m, a, w) => a + (a && SMALL.test(w) ? w : w[0].toUpperCase() + w.slice(1)))
      .replace(/\b(si|ii|iii|iv|vi|vii|viii|ix|dna|rna|atp)\b/gi, w => w.toUpperCase());
    const add = (title, kind) => { cur = {title: clip(calm(plainText(title)), 70), sub: '', kind}; out.push(cur); };
    const sub = t => { if (cur && !cur.sub && plainText(t).length > 3) cur.sub = clip(t, 90); };
    // whose each block is: the unit the data put it in, except that a chapter's title heading starts that chapter on the page (some books keep the
    // next chapter's title at the end of the chapter before)
    let owner = null;
    const own = [];
    (pg.blocks || []).forEach((b, bi) => {
      const from = pg.from && pg.from[bi];
      const fromU = from == null ? null : +String(from).split(':')[0];
      const t = b && b.t === 'h' ? norm(textOf(b)) : '';
      const titled = t && titles ? titles.findIndex(x => x && x === t) : -1;
      if (titled >= 0) owner = titled;
      else if (fromU != null && (owner == null || fromU !== owner && fromU > owner)) owner = fromU;
      if (ui != null && owner != null && owner !== ui && owner !== fm) return;     // the front matter (contents) stays
      if (!b) return;
      own.push(b);
      if (b.t === 'h') add(textOf(b), 'h');
      else if (b.t === 'example') { add(((/^\d/.test(String(b.no)) ? 'Example ' : '') + (b.no || '') + (b.title ? ': ' + textOf(b.title) : '')).trim(), 'example'); }
      else if (b.t === 'exercise') add((/^\d/.test(String(b.id)) ? 'Exercise ' : '') + String(b.id || 'Exercise').replace(/\s*\|\|\s*/g, ' · '), 'exercise');
      else if (b.t === 'box' && (b.title || b.kind)) {
        const t = b.title ? textOf(b.title) : ({note: 'Note it down', check: 'Quick Check', prior: 'Previous Knowledge Check', teach: 'Teaching Point'})[b.kind];
        if (t) add(t, 'box');
        (b.blocks || []).some(x => { if (x && (x.t === 'p' || x.t === 'ul')) { sub(x.t === 'ul' ? textOf((x.items || [])[0] || {}) : textOf(x)); return true; } return false; });
      } else if (b.t === 'p') sub(textOf(b));
      else if (b.t === 'ul') sub(textOf((b.items || [])[0] || {}));
      else if (b.t === 'q' && !cur) add('Questions', 'exercise');
    });
    // a page with nothing of this chapter on it (the facing page of the next chapter) gets no card
    if (!own.length) return [];
    if (!out.length) {
      const first = own.find(b => b && plainText(textOf(b)).length > 3);
      out.push({title: first ? clip(textOf(first), 70) : 'Page ' + label(pg), sub: '', kind: 'p'});
    }
    // a page with many small headings keeps the first four cards, so the folded list stays short
    return out.filter(h => h.title).slice(0, 4);
  }
  const ICON = h => /outcome|حاصلات/i.test(h.title) ? '🎯' : h.kind === 'example' ? '💡' : h.kind === 'exercise' ? '✍️' : /summary|key points|خلاصہ/i.test(h.title) ? '📝' : null;
  function cardsHtml(pg, res, ui) {
    const fm = res && res.units ? res.units.findIndex(isFrontMatter) : -1;
    const titles = res && res.units ? res.units.map(u => norm(u.title || '')) : null;
    return headsOf(pg, ui, fm, titles).map((h, i) => {
      const n = ++cardNo, look = CARD_LOOK[(n - 1) % CARD_LOOK.length];
      const rtl = /[؀-ۿ]/.test(h.title);
      return `<button type="button" class="bk-card" style="--bk-c:${look[0]};--bk-t:${look[1]}" data-page="${esc(pg.key)}" data-h="${i}" onclick="SBBookCards.open(this)" aria-expanded="false">
        <span class="bk-card-ic" aria-hidden="true">${ICON(h) || look[2]}</span>
        <span class="bk-card-tx"><span class="bk-card-no">${String(n).padStart(2, '0')}</span><span class="bk-card-t"${rtl ? ' dir="rtl"' : ''}>Page ${esc(label(pg))} — ${esc(h.title)}</span>${h.sub ? `<span class="bk-card-s"${/[؀-ۿ]/.test(h.sub) ? ' dir="rtl"' : ''}>${esc(h.sub)}</span>` : ''}</span>
        <span class="bk-card-ch" aria-hidden="true"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/></svg></span></button>`;
    }).join('');
  }
  function openSpread(sec) {
    if (!sec || !sec.classList.contains('bk-folded')) return sec && sec.querySelector('.bk-spread');
    const make = lazy.get(sec.dataset.key);
    if (!make) return null;
    const res = lazyRes;
    const html = res && res.wrap && R().withBook ? R().withBook(res.words, res.book, make, res.cls) : make();
    const t = document.createElement('template');
    t.innerHTML = tidy(html);
    const cb = sec.querySelector('.bk-head input[type=checkbox]');
    const sp = t.content.firstElementChild;
    if (sp && cb && !cb.checked) sp.classList.remove('bk-ans');
    sec.appendChild(t.content);
    sec.classList.remove('bk-folded');
    sec.classList.add('bk-opened');
    const spread = sec.querySelector('.bk-spread');
    if (spread && typeof window.typesetChapterMath === 'function') { try { window.typesetChapterMath(spread); } catch (e) { /* maths typesetting is optional */ } }
    fitSoon();
    return spread;
  }
  window.SBBookCards = {
    open(card) {
      const sec = card.closest('.bk-wrap');
      const spread = openSpread(sec);
      if (!spread) return;
      // bring the clicked heading into view on its page
      const hi = +card.dataset.h || 0;
      const page = [...spread.querySelectorAll('.bk-page[data-key]')].find(p => p.dataset.key === card.dataset.page);
      const heads = page ? page.querySelectorAll('.m6-h3,.m6-h4,[role="heading"],.m6-example-t,.m6-exercise-t,.m6-box-t') : [];
      const target = heads[hi] || page || spread;
      const b = tabBox();
      if (b) b.scrollTop += rectOf(sec).top - b.getBoundingClientRect().top - 8;
      if (page && target !== page) page.scrollTop += target.getBoundingClientRect().top - page.getBoundingClientRect().top - 12;
    },
    fold(btn) {
      const sec = btn.closest('.bk-wrap');
      if (!sec || !sec.classList.contains('bk-opened')) return;
      const sp = sec.querySelector('.bk-spread');
      if (sp) sp.remove();
      sec.classList.remove('bk-opened');
      sec.classList.add('bk-folded');
    }
  };

  // the whole unit as facing pages in printed order; mode 'ex' also scrolls to the first exercise spread
  // the chosen unit of a page book when it has no pages at all (null otherwise)
  function emptyUnit(subjKey, classId, chIdx) {
    if (classId === 'cls11v') classId = 'cls11';
    const B = LIB_N(classId)[subjKey];
    if (!B || !B.units || !B.units.length) return null;
    let u;
    if (B.book && B.book.byNumber) {
      const list = typeof getSubjectChapterList === 'function' ? getSubjectChapterList(subjKey, classId) : [];
      const cur = list[chIdx], no = cur ? String(cur.num || cur.number) : null;
      u = no && B.units.find(x => String(x.number) === no);
    } else u = B.units[chIdx];
    return u && !(u.sections || []).some(s => (s.blocks || []).length) ? u : null;
  }

  // The Exercise tab (owner, 2026-11-04: "keep this design in all Exercise tabs and Solved Exercise tabs"): each exercise of the unit as a question page like the
  // Board SLO tab (a band with the unit and the exercise, two facing pages on a wide screen, numbered questions with their Ans), its questions drawn
  // in the book's own exercise style. A unit whose questions are not kept as exercises keeps the printed pages.
  function exerciseSheets(res) {
    const S = window.SBChapterSLO;
    if (!S || !S.sheet || !res.ch) return null;
    const list = [];
    const walk = blocks => (blocks || []).forEach(b => {
      if (!b) return;
      if (b.t === 'exercise') {
        const kids = (b.blocks || []).filter(x => x && x.t !== 'page');
        const prev = list[list.length - 1];
        if (prev && (!b.id || b.id === prev.id)) prev.blocks.push(...kids);     // an exercise that goes on in the next section or page
        else list.push({id: b.id, blocks: kids});
        return;
      }
      if (b.t !== 'example' && b.blocks) walk(b.blocks);
    });
    (res.ch.sections || []).forEach(sec => walk(sec.blocks));
    // books that keep the exercise as plain blocks (Urdu, Pashto, Islamiat …: a "مشق" / "Exercise" heading and its questions): the exercise is
    // that heading and everything after it in the unit (questions, activities); with no such heading, from the first question on
    if (!list.length) {
      const flat = [];
      (res.ch.sections || []).forEach(sec => (sec.blocks || []).forEach(b => { if (b && b.t !== 'page') flat.push(b); }));
      const EX = /^\s*(?:مشق|مشقی سوالات|تمرین|exercise|questions|سوالات|پوښتنې|تمرینونه)\b/i;
      let at = flat.findIndex(b => b.t === 'h' && EX.test(textOf(b)));
      if (at < 0) at = flat.findIndex(b => b.t === 'q');
      if (at >= 0) {
        const head = flat[at].t === 'h' ? textOf(flat[at]) : '';
        list.push({id: head, blocks: flat.slice(flat[at].t === 'h' ? at + 1 : at)});
      }
    }
    const real = list.filter(e => e.blocks.some(x => x.t === 'q' || x.t === 'parts'));
    if (!real.length) return null;
    S.addCss();
    const r = R();
    const no = res.ch.number != null ? res.ch.number : res.units.indexOf(res.ch) + 1;
    const urdu = !!res.rtl;
    const draw = () => real.map(ex => {
      // a short exercise name goes in the band ("EXERCISE 1.1", "REVIEW 1"); a long one ("A. Choose the correct answers …") is the heading under it
      const id = String(ex.id || '').replace(/\s*\|\|\s*/g, ' · ').trim();   // trilingual headings 'ur || en || ps' read as one line
      const name = /^\d/.test(id) ? 'Exercise ' + id : id || 'Exercise';
      const short = name.length <= 22;
      // every question is drawn on its own inside its exercise, so it keeps the exercise's answers, and the pages can be split between questions
      // a question keeps what follows it (its parts, its option lines, its figure) until the next question or heading
      const groups = [];
      ex.blocks.forEach(b => {
        // an instruction (or heading) that comes before the first question stays with it: it is not a page of its own
        if (!groups.length || ((b.t === 'q' || b.t === 'h') && groups[groups.length - 1].some(x => x.t === 'q'))) groups.push([b]);
        else groups[groups.length - 1].push(b);
      });
      const items = groups.map(g => `<div class="bk-page bk-ex-in">${r.root(r.blocks([{t: 'exercise', id: ex.id, blocks: g}], {noPages: true, showAnswers: true}))}</div>`);
      return `<div class="bk-ex-sheet" id="bk-ex-${esc(String(ex.id || '').replace(/[^\w.-]+/g, '_'))}">` + S.sheet({subject: THEME_OF(res), rtl: urdu, title: res.ch.title || '', band: urdu ? 'مشق' : short ? name.toUpperCase() : 'EXERCISE',
        head: short ? '' : 'HEAD', unit: (urdu ? 'باب ' : 'Unit ') + no, items, list: false}).replace('HEAD', String(ex.id || '').split(/\s*\|\|\s*/).filter(Boolean).map(esc).join('<br>')) + '</div>';
    }).join('');
    const out = res.wrap && r.withBook ? r.withBook(res.words, res.book, draw, res.cls) : draw();
    setTimeout(mountNav, 100);
    return tidy(out);
  }
  const THEME_OF = res => { const k = String(res.key || ''); return /phys/.test(k) ? 'phys' : /chem/.test(k) ? 'chem' : /bio/.test(k) ? 'bio' : /math/.test(k) ? 'math' : ''; };

  function book(res, mode) {
    // older cached readers still call book(chapter, mode): turn the chapter into the book it belongs to
    if (res && !res.units && res.sections) {
      const k = Object.keys(MATHD).find(c => { const a = MATHD[c](); return a && a.indexOf(res) >= 0; });
      res = k ? mathRes(k, MATHD[k](), res) : null;
    }
    if (!res || !R()) return null;
    addCss();
    if (mode === 'ex') { const sheets = exerciseSheets(res); if (sheets) return sheets; }
    const ui = res.units.indexOf(res.ch);
    const pages = pagesOf(res, ui);
    unitStarts = new Map();
    res.units.forEach((u, i) => { const pg = pages.find(p => p.units.has(i)); if (pg && !unitStarts.has(pg)) unitStarts.set(pg, u); });
    const one = !fsOn();             // a narrow screen: one printed page at a time, no facing pair
    const all = one ? pages.map(p => [p, null]) : spreadsOf(pages);
    let first = -1, last = -1;
    all.forEach((s, k) => { if (s.some(p => p && p.units.has(ui))) { if (first < 0) first = k; last = k; } });
    // the book starts at its Table of Contents (owner, 2026-11-03): the front-matter unit is not shown as a chapter; the first real unit
    // opens with the contents page and anything between it and the unit's first page (cover, title and publication pages are left out)
    const fmIdx = res.units.findIndex(isFrontMatter);
    // a chapter's folded list holds only its own pages: the facing page of the chapter before (Chapter 2 opening beside page 123, the end of
    // Chapter 1) is not listed as a card; it still shows beside its partner when the spread is opened (owner, 2026-11-04)
    // A page of no chapter (front or back matter) is the first chapter's (the contents page) or the last one's, not the facing page that a
    // later chapter's opening gets when the chapters before it are not read yet (Class 5 Pashto Lesson 5 listed "Page Scan 6", 2026-11-22)
    const firstReal = firstUnit(res.units, fmIdx);
    const ownPage = pg => pg.units.has(ui) || (![...pg.units].some(u => u !== fmIdx) && (ui === firstReal || ui === res.units.length - 1));
    let tocAt = -1;
    const own1 = first;              // the spread that holds the unit's own first page
    if (fmIdx >= 0 && ui === firstUnit(res.units, fmIdx) && first >= 0) {
      const toc = all.findIndex(s => s.some(p => p && p.units.has(fmIdx) && TOC.test(pageText(p))));
      if (toc >= 0 && toc < first) { first = toc; tocAt = toc; }
    }
    if (first < 0) return null;
    // from the contents page to the unit's first page only the contents pages are kept: the foreword, the approval letter and the other
    // front-matter pages between them are left out (owner, 2026-11-22: Class 11/12 chapter 1 should not open on those pages)
    const TOC_ON = /table\s+of\s+contents?|contents|فہرست|فهرست|منځپانګه|د منځپانګې/i;
    const tocPage = p => !!p && (p.blocks || []).slice(0, 4).some(b => b && b.t === 'h' && TOC_ON.test(textOf(b)));
    const span = all.slice(first, last + 1).filter((s, k) => tocAt < 0 || k + first >= own1 || s.some(p => p && (p.units.has(ui) || tocPage(p))));
    // the Examples tab: the same printed pages, only those of the unit that hold a worked example (owner, 2026-11-03: every book tab is a page view)
    const hasExample = p => !!p && p.units.has(ui) && p.blocks.some(function walk(b) { return b && (b.t === 'example' || (b.blocks || []).some(walk)); });
    const shown = mode === 'examples' ? all.slice(first, last + 1).filter(s => s.some(hasExample)) : null;
    if (shown && !shown.length) return null;
    const exIds = pg => { const ids = []; (pg ? pg.blocks : []).forEach(b => { if (b.t === 'exercise') ids.push(/^\d/.test(String(b.id)) ? 'Exercise ' + b.id : String(b.id).replace(/\s*\|\|\s*/g, ' · ')); }); return ids; };
    // the Exercise tab of a unit with no questions (exerciseSheets found none) and no exercise on its pages: a note, not the Lessons pages again
    // (Class 10 Urdu lesson 1: its "مشق" page is a grammar note and activities, shown under Grammar)
    if (mode === 'ex' && window.SBTabNone && window.SBChapterSLO && SBChapterSLO.sheet && !all.slice(first, last + 1).some(s => s.some(p => p && p.units.has(ui) && exIds(p).length))) return window.SBTabNone('exercise', !!res.rtl);
    const render = () => {
      const html = [];
      (shown || span).forEach(s => {
        const ids = [].concat(exIds(s[0]), exIds(s[1]));
        const nums = s.map(label).filter(Boolean);
        const title = nums.length > 1 ? 'Textbook pages ' + nums[0] + '–' + nums[1] : 'Textbook page ' + (nums[0] || '');
        const key = (s[0] || s[1]).key;
        if (one) {
          html.push(`<section class="bk-wrap bk-one" id="bk-spread-${esc(key)}" data-label="${esc(nums.join('–'))}"${ids.length ? ' data-ex="1"' : ''}><div class="bk-head"><span>${ids.length ? `<b>${esc(ids.join(' · '))}</b> · ` : ''}${esc(title)}</span></div><div class="bk-spread bk-single bk-ans${res.rtl ? ' bk-rtl' : ''}" dir="${res.rtl ? 'rtl' : 'ltr'}">${pageHtml(s[0], 'bk-solo', res.ch)}</div></section>`);
          return;
        }
        // a page whose partner is not in the book: one page on its own, centred, not a page beside an empty one
        const lone = !s[0] || !s[1];
        const spread = () => `<div class="bk-spread${lone ? ' bk-single' : ''} bk-ans${res.rtl ? ' bk-rtl' : ''}" dir="${res.rtl ? 'rtl' : 'ltr'}">${lone ? pageHtml(s[0] || s[1], 'bk-solo', res.ch) : pageHtml(s[0], 'bk-left', res.ch) + pageHtml(s[1], 'bk-right', res.ch)}</div>`;
        // the pages start folded as cards, one per heading (owner, 2026-11-04: "keep all pages in collapsed form ... when clicks page will load its
        // contents fastly"): only the titles are drawn, and a spread's pages are built the first time one of its cards is opened
        lazy.set(String(key), spread);
        html.push(`<section class="bk-wrap bk-folded${lone ? ' bk-lone' : ''}" id="bk-spread-${esc(key)}" data-key="${esc(key)}" data-label="${esc(nums.join('–'))}"${ids.length ? ' data-ex="1"' : ''}><div class="bk-head"><span>${ids.length ? `<b>${esc(ids.join(' · '))}</b> · ` : ''}${esc(title)}</span><label><input type="checkbox" checked onchange="const s=this.closest('.bk-wrap').querySelector('.bk-spread');if(s)s.classList.toggle('bk-ans',this.checked)"> Show answers &amp; solutions</label><button type="button" class="bk-fold-btn" onclick="SBBookCards.fold(this)">▲ Fold pages</button></div><div class="bk-cards">${s.filter(pg => pg && ownPage(pg) && (tocAt < 0 || pg.units.has(ui) || tocPage(pg))).map(pg => cardsHtml(pg, res, ui)).join('')}</div></section>`);
      });
      return html.join('');
    };
    lazy = new Map();
    lazyRes = res;
    cardNo = 0;
    const out = res.wrap && R().withBook ? R().withBook(res.words, res.book, render, res.cls) : render();
    if (mode === 'ex') setTimeout(() => {
      // sb_structure draws every tab once to plan a chapter; only scroll when the Exercises tab is the one on screen
      const on = document.querySelector('.math-top-tab.active, .math-tab-btn.active');
      if (on && on.dataset.tab && !/^exercises?$/.test(on.dataset.tab)) return;
      const f = document.querySelector('#subjTabContent .bk-wrap[data-ex], #mathTabContent .bk-wrap[data-ex]');
      const b = tabBox();
      if (f && b) b.scrollTop += rectOf(f).top - b.getBoundingClientRect().top - 8;
    }, 60);
    setTimeout(mountNav, 100);
    return tidy(out);
  }

  // Previous / Next spread buttons (and the arrow keys) while the open book is on screen
  let navTimer = 0;
  const box = () => tabBox();
  const wraps = () => [...document.querySelectorAll('#subjTabContent .bk-wrap, #mathTabContent .bk-wrap')];
  // a folded spread has no box of its own (its cards flow in the list): measure its first card instead
  const rectOf = w => { const r = w.getBoundingClientRect(); if (r.height) return r; const c = w.querySelector('.bk-card'); return c ? c.getBoundingClientRect() : r; };
  function current() {
    const b = box(), ws = wraps();
    if (!b || !ws.length) return -1;
    const top = b.getBoundingClientRect().top + 90;
    let i = 0;
    ws.forEach((w, k) => { if (rectOf(w).top <= top) i = k; });
    return i;
  }
  function go(d) {
    const b = box(), ws = wraps(), i = current();
    if (i < 0) return;
    const t = ws[Math.max(0, Math.min(ws.length - 1, i + d))];
    b.scrollTo({top: b.scrollTop + rectOf(t).top - b.getBoundingClientRect().top - 8, behavior: 'auto'});
  }
  function refreshNav() {
    const nav = document.querySelector('.bk-nav');
    if (!nav) return;
    const ws = wraps(), i = current();
    if (!fsOn() || i < 0) { nav.hidden = true; return; }
    nav.hidden = false;
    const lb = ws[i].dataset.label || '';
    const text = lb ? (lb.indexOf('–') > 0 ? 'Pages ' : 'Page ') + lb : '', span = nav.querySelector('span');
    if (span.textContent !== text) span.textContent = text;       // every 300 ms: an unchanged write would still wake every observer of the page
    nav.querySelector('.bk-prev').disabled = i === 0;
    nav.querySelector('.bk-next').disabled = i === ws.length - 1;
  }
  function mountNav() {
    const host = document.querySelector('.sb-fs-host');
    let nav = document.querySelector('.bk-nav');
    if (!fsOn() || !host) { if (nav) nav.remove(); clearInterval(navTimer); navTimer = 0; return; }
    if (!nav) {
      nav = document.createElement('div');
      nav.className = 'bk-nav';
      nav.innerHTML = '<button type="button" class="bk-prev" title="Previous pages (←)">◀ Previous</button><span></span><button type="button" class="bk-next" title="Next pages (→)">Next ▶</button>';
      nav.querySelector('.bk-prev').addEventListener('click', () => go(-1));
      nav.querySelector('.bk-next').addEventListener('click', () => go(1));
    }
    if (nav.parentElement !== host) host.appendChild(nav);
    if (!navTimer) navTimer = setInterval(refreshNav, 300);
    refreshNav();
  }
  document.addEventListener('keydown', e => {
    if (!fsOn() || !wraps().length || /^(INPUT|TEXTAREA|SELECT)$/.test((e.target && e.target.tagName) || '')) return;
    // the arrows belong to a tab strip, a text box or a dialog that has the focus
    if (e.ctrlKey || e.metaKey || (e.target && e.target.closest && e.target.closest('[role="tablist"],[role="tab"],[contenteditable="true"],[role="dialog"],.bk-modal,.ut-root'))) return;
    if (e.key === 'ArrowRight' || e.key === 'ArrowDown' && e.altKey) { e.preventDefault(); go(1); }
    else if (e.key === 'ArrowLeft') { e.preventDefault(); go(-1); }
  });

  // Answer / explanation panels of the open book appear in a large window over the full screen
  let modal = null;
  function closeModal() {
    if (!modal) return;
    const {el, panel, ph, btn} = modal;
    modal = null;
    // closing the window ends the explanation: the spoken voice, the typing and the step timer stop with it (they used to run on until the end)
    try { clearTimeout(panel._t); clearInterval(panel._type); panel._busy = false; panel._playing = false; if (window.speechSynthesis) speechSynthesis.cancel(); } catch (e) { /* no speech */ }
    panel.hidden = true;
    try { ph.replaceWith(panel); } catch (e) { /* page was redrawn meanwhile */ }
    if (btn) btn.setAttribute('aria-expanded', 'false');
    el.remove();
  }
  function openModal(panel) {
    if (window.SB_BACKGROUND_READ || modal || panel.closest('.bk-modal')) return;
    const host = document.querySelector('.sb-fs-host') || document.body;
    const btn = panel._btn || (panel.previousElementSibling && panel.previousElementSibling.matches('.sb-ans') ? panel.previousElementSibling : null);
    const q = panel.closest('.m6-q');
    const label = (q && q.querySelector('.m6-qno') ? 'Question ' + q.querySelector('.m6-qno').textContent.trim() : 'Solution');
    const ph = document.createComment('sb-solve');
    const el = document.createElement('div');
    el.className = 'bk-modal';
    el.innerHTML = `<div class="bk-modal-card" role="dialog" aria-modal="true"><div class="bk-modal-bar"><span>${esc(label)} · Answer and solution</span><button type="button" class="bk-modal-x">✕ Close</button></div><div class="bk-modal-body"></div></div>`;
    panel.replaceWith(ph);
    el.querySelector('.bk-modal-body').appendChild(panel);
    el.querySelector('.bk-modal-x').addEventListener('click', closeModal);
    el.addEventListener('click', e => { if (e.target === el) closeModal(); });
    host.appendChild(el);
    modal = {el, panel, ph, btn};
  }
  document.addEventListener('keydown', e => { if (e.key === 'Escape' && modal) { e.stopPropagation(); closeModal(); } }, true);
  new MutationObserver(muts => muts.forEach(m => {
    if (window.SB_BACKGROUND_READ) return;
    const t = m.target;
    // a maths solution opens the answer window wherever it is (the wide book view, a narrow window, the app); any other answer shows
    // in place (sb_solve.js: .sbs-inline)
    if (t.nodeType === 1 && t.classList.contains('sb-solve') && !t.classList.contains('sbs-inline') && !t.hidden) openModal(t);
    // any other way of hiding a solution (its Ans button tapped again, the page redrawn) also silences it
    if (t.nodeType === 1 && t.classList.contains('sb-solve') && t.hidden) { try { clearTimeout(t._t); clearInterval(t._type); t._busy = false; t._playing = false; if (window.speechSynthesis) speechSynthesis.cancel(); } catch (e) { /* no speech */ } }
  })).observe(document.documentElement, {attributes: true, attributeFilter: ['hidden'], subtree: true});
  document.addEventListener('sb-fs-change', closeModal);


  // safety net: a subject workspace without the usual Full screen button gets a floating one
  function ensureFsButton() {
    if (document.querySelector('.sb-fs-btn') || document.getElementById('bk-fs-float')) return;
    const content = tabBox();
    const host = content && content.closest('.math-unified-view, .bio-view, .drawing-workspace, #dashboard-body');
    if (!host) return;
    host.classList.add('sb-fs-host');
    const b = document.createElement('button');
    b.type = 'button'; b.id = 'bk-fs-float'; b.className = 'sb-fs-btn'; b.style.cssText = 'position:fixed;top:70px;right:16px;z-index:9000';
    b.textContent = '⛶ Full screen';
    b.addEventListener('click', e => {
      e.stopPropagation();
      if (window.SBFullscreen) window.SBFullscreen.toggle(host);     // sb_global_ui.js: the whole page goes full screen, the workspace is laid over it
      setTimeout(() => { b.textContent = realFs() ? '🗗 Exit full screen' : '⛶ Full screen'; }, 150);
    });
    document.body.appendChild(b);
  }
  setInterval(() => { try { if (!realFs() || document.fullscreenElement) ensureFsButton(); const f = document.getElementById('bk-fs-float'); if (f && (!tabBox() || document.querySelector('.sb-fs-btn:not(#bk-fs-float)'))) f.remove(); } catch (e) { /* ignore */ } }, 1500);

  addCss();
  window.SBSpread6 = {on: fsOn, look, resolve, book, domBook, exercises: ch => book(ch, 'ex')};
  // crossing the width where the compact look starts redraws the open tab, as entering full screen does
  if (wide && wide.addEventListener) wide.addEventListener('change', () => document.dispatchEvent(new CustomEvent('sb-fs-change')));


  // Books whose data is not in the shared page format (Classes 9-12 science, maths, Class 11-12 subjects): the cards the
  // reader already drew become the pages of the open book, one card per page, in the book's own order.
  function domBook(container, mode) {
    if (!container || container.querySelector('.bk-wrap, .bk-page')) return false;
    addCss();
    // the parent that holds the most page-like cards (a section per scan, a card per topic, ...) is the book
    const CARD = 'section:not(.bk-wrap), .para-card, .math-topic-card, .math-accordion-card, details, [data-source-page]';
    let items = [], best = 1;
    [container, ...container.querySelectorAll('*')].forEach(el => {
      const kids = [...el.children].filter(k => k.matches(CARD) && (k.textContent || '').trim().length > 12);
      if (kids.length > best) { best = kids.length; items = kids; }
    });
    if (!items.length) [...container.children].forEach(k => {
      if (k.matches('.math-cards-grid-target')) [...k.children].forEach(c => items.push(c));
      else if (!k.matches('.sh-bar, .sh-gbar, .bk-wrap, script, style') && !k.matches('p.cs11-source-note')) items.push(k);
    });
    const real = items.filter(el => (el.textContent || '').trim().length > 12 || el.querySelector('svg,img,canvas'));
    if (real.length < 1) return false;
    const rtl = getComputedStyle(container).direction === 'rtl';
    const labelOf = (el, i) => {
      if (el.dataset && el.dataset.sourcePage) return el.dataset.sourcePage;
      const t = (el.textContent || '').slice(0, 260);
      const m = /(?:Scan|PDF page|PDF|Page|Pages|صفحہ|پاڼه)\s*(\d+)/i.exec(t);
      return m ? m[1] : String(i + 1);
    };
    // topic-sized cards carry no page boundaries: leave those books in their normal view rather than invent pages
    const lens = real.map(el => (el.textContent || '').length).sort((x, y) => x - y);
    const isApp = document.documentElement.classList.contains('sbapp');
    const one = isApp || (!realFs() && !look());
    if (!one && (real.length < 2 || lens[Math.floor(lens.length / 2)] > 5000)) return false;
    const frag = document.createDocumentFragment();
    if (one) {
      for (let i = 0; i < real.length; i++) {
        const el = real[i];
        const sec = document.createElement('section');
        sec.className = 'bk-wrap bk-one bk-dom';
        const lbl = labelOf(el, i);
        sec.dataset.label = lbl;
        if (/exercise|مشق|تمرین|questions?/i.test((el.textContent || '').slice(0, 120))) sec.dataset.ex = '1';
        sec.innerHTML = '<div class="bk-head"><span>Page ' + esc(lbl) + '</span></div><div class="bk-spread bk-single bk-ans' + (rtl ? ' bk-rtl' : '') + '" dir="' + (rtl ? 'rtl' : 'ltr') + '"></div>';
        const sp = sec.querySelector('.bk-spread');
        const art = document.createElement('article');
        art.className = 'bk-page bk-solo';
        el.classList.add('open'); [el, ...el.querySelectorAll('.sb-topic-closed')].forEach(c => c.classList.remove('sb-topic-closed'));   // a folded topic card (js/sb_trilingual.js) showed an empty page: a page always shows its text
        el.querySelectorAll('.math-badge').forEach(b => { if (/^\s*(Scan|PDF|Pages?|p\.)\s*[\d–-]+\s*$/i.test(b.textContent)) b.style.display = 'none'; });
        art.appendChild(el);
        const foot = document.createElement('div');
        foot.className = 'bk-foot';
        foot.innerHTML = '<span class="bk-no">' + esc(lbl) + '</span>';
        art.appendChild(foot);
        sp.appendChild(art);
        frag.appendChild(sec);
      }
    } else {
    for (let i = 0; i < real.length; i += 2) {
      const pair = [real[i], real[i + 1] || null];
      const sec = document.createElement('section');
      sec.className = 'bk-wrap bk-dom';
      const labs = pair.map((e, k) => e ? labelOf(e, i + k) : '').filter(Boolean);
      sec.dataset.label = labs.length > 1 && labs[0] !== labs[1] ? labs[0] + '–' + labs[1] : labs[0];
      if (pair.some(e => e && /exercise|مشق|تمرین|questions?/i.test((e.textContent || '').slice(0, 120)))) sec.dataset.ex = '1';
      sec.innerHTML = '<div class="bk-head"><span>Page ' + esc(sec.dataset.label) + '</span><label><input type="checkbox" checked onchange="this.closest(\'.bk-wrap\').querySelector(\'.bk-spread\').classList.toggle(\'bk-ans\',this.checked)"> Show answers &amp; solutions</label></div><div class="bk-spread bk-ans' + (pair[1] ? '' : ' bk-single') + (rtl ? ' bk-rtl' : '') + '" dir="' + (rtl ? 'rtl' : 'ltr') + '"></div>';
      const sp = sec.querySelector('.bk-spread');
      pair.forEach((el, k) => {
        if (!el) return;                      // the last card has no partner: it is one page on its own, not a page beside an empty one
        const art = document.createElement('article');
        art.className = 'bk-page ' + (pair[1] ? (k ? 'bk-right' : 'bk-left') : 'bk-solo');
        if (el) {
          el.classList.add('open'); [el, ...el.querySelectorAll('.sb-topic-closed')].forEach(c => c.classList.remove('sb-topic-closed'));   // a folded topic card (js/sb_trilingual.js) showed an empty page: a page always shows its text
          // the page number is shown once, in the footer circle: a "Page 57" / "Scan 12" chip on the card would repeat it
          el.querySelectorAll('.math-badge').forEach(b => { if (/^\s*(Scan|PDF|Pages?|p\.)\s*[\d–-]+\s*$/i.test(b.textContent)) b.style.display = 'none'; });
          art.appendChild(el);
          const foot = document.createElement('div');
          foot.className = 'bk-foot';
          foot.innerHTML = '<span class="bk-no">' + esc(labelOf(el, i + k)) + '</span>';
          art.appendChild(foot);
        }
        sp.appendChild(art);
      });
      frag.appendChild(sec);
    }
    }
    container.innerHTML = '';
    container.appendChild(frag);
    container.scrollTop = 0;
    if (mode === 'ex') { const f = container.querySelector('.bk-wrap[data-ex]'); if (f) container.scrollTop = f.offsetTop - 8; }
    setTimeout(mountNav, 100);
    return true;
  }

  // other scripts (structure harmonizer, translations) rewrite a reader's output a moment after it is drawn;
  // The Exercise / Solved Exercises tab of a book that is not in the page format (its exercise is a list of topic cards, e.g. Class 9 Physics):
  // the cards, opened, go on the same question page as the page books and the Board SLO tab (two facing pages on a wide screen).
  // The cards themselves are moved, not copied, so their Ans buttons, MCQ boxes and translations keep working.
  function domSheet(container) {
    const S = window.SBChapterSLO;
    if (!S || !S.sheet) return false;
    const CARD = 'section, .para-card, .math-topic-card, .math-accordion-card, details';
    let items = [], best = 0;
    [container, ...container.querySelectorAll('*')].forEach(el => {
      const kids = [...el.children].filter(k => k.matches(CARD) && (k.textContent || '').trim().length > 12);
      if (kids.length > best) { best = kids.length; items = kids; }
    });
    // only an exercise: the cards must hold questions (an Ans, an MCQ, numbered questions), not lesson text
    if (!items.length || !items.some(el => el.querySelector('.sb-ans, .sb-mcq, [onclick*="SolOpen"], .c12x-ans') || /question|exercise|سوال|مشق/i.test((el.textContent || '').slice(0, 200)))) return false;
    S.addCss();
    const btn = document.querySelector('.math-ch-btn.active');
    const name = btn && btn.querySelector('.mcb-name') ? btn.querySelector('.mcb-name').textContent.trim() : '';
    const num = btn && btn.querySelector('.mcb-num') ? btn.querySelector('.mcb-num').textContent.trim() : '';
    const rtl = getComputedStyle(container).direction === 'rtl' || /[؀-ۿ]/.test(name.slice(0, 12));
    const subj = String(state.activeSubject || '');
    const html = S.sheet({subject: /phys/.test(subj) ? 'phys' : /chem/.test(subj) ? 'chem' : /bio/.test(subj) ? 'bio' : subj, rtl, title: name, band: rtl ? 'مشق' : 'EXERCISE',
      unit: num ? (rtl ? 'باب ' : 'Unit ') + num : '', items: items.map((_, i) => `<div class="bk-page bk-ex-in" data-slot="${i}"></div>`), list: false});
    const wrap = document.createElement('div');
    wrap.className = 'bk-ex-sheet bk-dom';
    wrap.innerHTML = html;
    items.forEach((el, i) => {
      el.classList.remove('sb-topic-closed');
      el.classList.add('open');
      const slot = wrap.querySelector(`[data-slot="${i}"]`);
      if (slot) slot.appendChild(el);
    });
    [...container.children].forEach(k => { if (!k.matches('.sh-bar, .sh-gbar, script, style')) k.remove(); });
    container.appendChild(wrap);
    container.scrollTop = 0;
    return true;
  }

  // The Solved Exercises tab of a book whose printed pages are only for Lessons (book.tabs ['lesson'], Class 9 Physics): its question cards
  // (SQ 1, SQ 2 ... in #subjExProblemsList, one category at a time under the SQs / LQs / Numericals bar) go on the same exercise page as the
  // page books, under the bar, which stays (Irfan 2026-11-22: the tab had become a plain list of cards). Drawn again after a category switch.
  function listSheet(container) {
    const S = window.SBChapterSLO;
    const list = container && container.querySelector('#subjExProblemsList');
    if (!S || !S.sheet || !list || list.querySelector('.bk-ex-sheet')) return false;
    let items = [];   // the cards sit in a wrapper of the list: the element with the most question cards holds them
    [list, ...list.querySelectorAll('*')].forEach(el => {
      const kids = [...el.children].filter(k => k.matches('.math-topic-card, .math-accordion-card, .para-card, section, details') && (k.textContent || '').trim().length > 12);
      if (kids.length > items.length) items = kids;
    });
    if (!items.length) return false;
    S.addCss();
    const btn = document.querySelector('.math-ch-btn.active');
    const name = btn && btn.querySelector('.mcb-name') ? btn.querySelector('.mcb-name').textContent.trim() : '';
    const num = btn && btn.querySelector('.mcb-num') ? btn.querySelector('.mcb-num').textContent.trim() : '';
    const rtl = getComputedStyle(container).direction === 'rtl' || /[؀-ۿ]/.test(name.slice(0, 12));
    const subj = String(state.activeSubject || '');
    const html = S.sheet({subject: /phys/.test(subj) ? 'phys' : /chem/.test(subj) ? 'chem' : /bio/.test(subj) ? 'bio' : subj, rtl, title: name, band: rtl ? 'مشق' : 'EXERCISE',
      unit: num ? (rtl ? 'باب ' : 'Unit ') + num : '', items: items.map((_, i) => `<div class="bk-page bk-ex-in" data-slot="${i}"></div>`), list: false});
    const wrap = document.createElement('div');
    wrap.className = 'bk-ex-sheet bk-dom';
    wrap.innerHTML = html;
    items[0].parentElement.insertBefore(wrap, items[0]);      // in the cards' place; anything else in the list stays where it was
    items.forEach((el, i) => {
      el.classList.remove('sb-topic-closed');
      el.classList.add('open');
      const slot = wrap.querySelector(`[data-slot="${i}"]`);
      if (slot) slot.appendChild(el);
    });
    return true;
  }
  const listSheetSoon = () => setTimeout(() => { try { listSheet(tabBox()); } catch (e) { console.error('book view', e); } }, 15);
  if (window.SBHooks && typeof window.switchSubjectExCategory === 'function') {
    SBHooks.use('switchSubjectExCategory', function (original) { return function () {
      const r = original.apply(this, arguments);
      listSheetSoon();
      return r;
    }; });
  }

  // wait until the tab has stopped changing, then turn its cards into pages
  function settled(container, mode) {
    if (!container) return;
    const run = () => {
      if (tabBox() !== container || container.querySelector('.bk-wrap, .bk-ex-sheet')) return;
      try { if (!(mode === 'ex' && domSheet(container))) domBook(container, mode); } catch (e) { console.error('book view', e); }
    };
    if (container.children.length > 0) {
      setTimeout(run, 15);
    } else {
      setTimeout(run, 100);
    }
  }

  // the Lessons and Exercises tabs of every reviewed book open as the printed book: facing pages in full screen and on wide screens, one printed page at a
  // time on a narrow screen and in the app (book() decides), so the phone and the website show the same book
  function apply(subjKey, tabId, chIdx, classId) {
    if (tabId !== 'lesson' && tabId !== 'exercise') return;
    const res = resolve(subjKey, classId, chIdx);
    if (res && res.book && res.book.tabs && res.book.tabs.indexOf(tabId) < 0) { if (tabId === 'exercise') listSheetSoon(); return; }
    const container = tabBox();
    if (!container) return;
    const html = res ? book(res, tabId === 'exercise' ? 'ex' : '') : null;
    if (html) { container.innerHTML = html; container.scrollTop = 0; return; }
    const gone = emptyUnit(subjKey, classId, chIdx);
    // the unit's own file could not be read (its fields are still waiting for it): a connection problem, not a unit without pages
    // (Class 5 Pashto Lesson 5 showed "pages not added yet" after one failed read, 2026-11-22), so say so and offer to read it again
    if (gone && window.SBChapter && SBChapter.pending && SBChapter.pending(gone) && (SBChapter.missing ? SBChapter.missing().length : 1)) {
      container.innerHTML = '<div class="bk-missing bk-load-failed" style="max-width:720px;margin:2rem auto;padding:1.4rem 1.6rem;border:2px dashed #ef4444;border-radius:14px;background:#fef2f2;font:500 1.05rem/1.6 system-ui,sans-serif;color:#7f1d1d">'
        + '<div style="font-weight:800;font-size:1.2rem;margin-bottom:.4rem">⚠️ ' + esc(gone.title || 'This chapter') + ': could not be loaded</div>'
        + 'The pages of this chapter did not arrive. Please check your internet connection and try again.'
        + '<div dir="rtl" style="margin-top:.6rem;font-family:\'Noto Nastaliq Urdu\',serif">اس سبق کے صفحات لوڈ نہیں ہو سکے۔ انٹرنیٹ چیک کر کے دوبارہ کوشش کریں۔</div>'
        + '<button type="button" class="bk-retry" style="margin-top:.9rem;min-height:44px;padding:.55rem 1.3rem;border:0;border-radius:10px;background:#dc2626;color:#fff;font:700 1rem system-ui,sans-serif;cursor:pointer">↻ Try again</button></div>';
      const btn = container.querySelector('.bk-retry');
      if (btn) btn.onclick = () => {
        btn.disabled = true; btn.textContent = 'Loading…';
        setTimeout(() => { try { SBChapter.retry && SBChapter.retry(); cache.clear(); apply(subjKey, tabId, chIdx, classId); } catch (e) { console.error('book view', e); } }, 30);
      };
      container.scrollTop = 0;
      return;
    }
    if (gone && tabId === 'lesson') {
      container.innerHTML = '<div class="bk-missing" style="max-width:720px;margin:2rem auto;padding:1.4rem 1.6rem;border:2px dashed #f59e0b;border-radius:14px;background:#fffbeb;font:500 1.05rem/1.6 system-ui,sans-serif;color:#78350f">'
        + '<div style="font-weight:800;font-size:1.2rem;margin-bottom:.4rem">📄 ' + esc(gone.title || 'This unit') + ': pages not added yet</div>'
        + 'The scanned copy of this book we have ends before this part, so its pages are not in SpaceBook yet. They will appear here as soon as the printed pages are added.'
        + '<div dir="rtl" style="margin-top:.6rem;font-family:\'Noto Nastaliq Urdu\',serif">اس حصے کے صفحات ابھی شامل نہیں ہوئے۔ کتاب کے صفحات ملتے ہی یہاں نظر آئیں گے۔</div></div>';
      container.scrollTop = 0;
      return;
    }
    settled(container, tabId === 'exercise' ? 'ex' : '');
  }
  if (window.SBHooks && typeof window.switchSubjectTab === 'function') {
    SBHooks.use('switchSubjectTab', function (original) { return function (subjKey, tabId, chIdx, classId) {
      const r = original.apply(this, arguments);
      try { apply(subjKey, tabId, chIdx, classId); } catch (e) { console.error('book view', e); }
      return r;
    }; });
  }

  if (window.SBHooks && typeof window.switchMathTab === 'function') {
    SBHooks.use('switchMathTab', function (original) { return function (tab) {
      const r = original.apply(this, arguments);
      try {
        if ((tab === 'lesson' || tab === 'examples' || tab === 'exercises' || tab === 'exercise') && tabBox()) {
          const res = resolve(state.activeSubject || 'math', state.selectedClass, state.selectedMathChapter || 0);
          const html = res ? book(res, tab === 'lesson' ? '' : (tab === 'examples' ? 'examples' : 'ex')) : null;
          if (html) { tabBox().innerHTML = html; tabBox().scrollTop = 0; }
          else settled(tabBox(), tab === 'lesson' ? '' : 'ex');
        }
      } catch (e) { console.error('book view', e); }
      return r;
    }; });
  }

  // no "FM" (front matter) chapter in any book's chapter list (owner, 2026-11-03): its button is hidden, and a book that opens on it
  // moves to its first real unit, which now starts at the contents page
  const FM_NAME = /front\s*matter|ابتدائی صفحات|ابتدائیہ|لومړنۍ پاڼې/i;
  const isFmBtn = b => { const n = b.querySelector('.mcb-num'), m = b.querySelector('.mcb-name'); return (n && /^\s*FM\s*$/i.test(n.textContent)) || (m && FM_NAME.test(m.textContent)); };
  function hideFrontMatter() {
    document.querySelectorAll('.math-ch-btn:not([data-sb-fm])').forEach(b => {
      b.dataset.sbFm = isFmBtn(b) ? '1' : '0';
      if (b.dataset.sbFm === '1') b.style.display = 'none';
    });
    const act = document.querySelector('.math-ch-btn.active[data-sb-fm="1"]');
    if (act && !act._sbFmMoved) {
      act._sbFmMoved = true;
      let next = act.nextElementSibling;
      while (next && !(next.matches('.math-ch-btn') && next.dataset.sbFm !== '1')) next = next.nextElementSibling;
      if (next) next.click();
    }
  }
  let fmT = 0;
  new MutationObserver(() => { if (!fmT) fmT = setTimeout(() => { fmT = 0; try { hideFrontMatter(); } catch (e) { /* never break the page */ } }, 120); })
    .observe(document.documentElement, {childList: true, subtree: true});

  // entering or leaving full screen redraws the open tab
  document.addEventListener('sb-fs-change', () => {
    document.querySelectorAll('.math-ch-btn').forEach(b => { const n = b.querySelector('.mcb-name'); if (n) b.title = n.textContent; });
    setTimeout(mountNav, 150);
    const btn = document.querySelector('.math-top-tab.active, .math-tab-btn.active');
    const m = btn && /switchSubjectTab\('([^']*)',\s*'([^']*)',\s*(\d+),\s*'([^']*)'\)/.exec(btn.getAttribute('onclick') || '');
    if (m && (m[2] === 'lesson' || m[2] === 'exercise') && typeof window.switchSubjectTab === 'function') window.switchSubjectTab(m[1], m[2], +m[3], m[4]);
    const mm = btn && /switchMathTab\('([^']*)'\)/.exec(btn.getAttribute('onclick') || '');
    if (mm && typeof window.switchMathTab === 'function') window.switchMathTab(mm[1]);
  });
  // the reading area's height (the tab's scroll box) sets the spread's height; the page number bar is moved to the top of its page so it stays in view
  function fitPages() {
    const w = document.querySelector('.bk-wrap'); if (!w) return;
    let e = w.parentElement;
    while (e && e !== document.body && !/auto|scroll/.test(getComputedStyle(e).overflowY)) e = e.parentElement;
    const h = e && e !== document.body ? e.clientHeight : window.innerHeight;
    if (h > 200) document.documentElement.style.setProperty('--bk-vh', h + 'px');
    document.querySelectorAll('.bk-spread:not(.bk-single)>.bk-page>.bk-foot').forEach(f => { if (f.parentElement.firstElementChild !== f) f.parentElement.prepend(f); });
  }
  let fitT = 0;
  const fitSoon = () => { if (!fitT) fitT = setTimeout(() => { fitT = 0; try { fitPages(); } catch (e) { /* never break the page */ } }, 100); };
  new MutationObserver(fitSoon).observe(document.documentElement, {childList: true, subtree: true});
  window.addEventListener('resize', fitSoon);
  document.addEventListener('sb-fs-change', () => setTimeout(fitSoon, 300));
})();
