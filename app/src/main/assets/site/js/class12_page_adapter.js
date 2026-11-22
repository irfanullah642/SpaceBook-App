/* class12_page_adapter.js — Class 12 Physics, Chemistry and Biology as printed pages (the open-book view of js/sb_book_spread.js).
 *
 * Owner (2026-11-03): "I want everything in the page view across the project from class 1 to 12." These three books were
 * transcribed section by section (PHYS_12_DATA, CHEM_12_DATA, BIOLOGY_12_DATA), and every section already records the scan
 * page it comes from (sourceReferences: pdfPage, printedPage) and the order of its paragraphs, headings, lists, tables and
 * figures (sourceLayout). This file turns that into the page-book shape the other classes use: CLS12_BOOKS.<subject> =
 * {book: {byNumber}, units: [{number, title, sections: [{id, title, blocks}]}]}, with a {t: 'page'} marker wherever the scan
 * page changes. No text is retyped: every sentence keeps its Urdu and Pashto line. A section without a page reference stays
 * on the page before it. The book is built the first time it is opened (the data files load lazily on lazy.html).
 */
(function () {
  'use strict';
  const LIB = window.CLS12_BOOKS = window.CLS12_BOOKS || {};
  const SOURCES = {phys: 'PHYS_12_DATA', chem: 'CHEM_12_DATA', bio: 'BIOLOGY_12_DATA'};
  const ent = s => String(s == null ? '' : s).replace(/&#x27;|&#39;/g, "'").replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
  // the data writes maths as \( .. \) and \[ .. \]; the page reader typesets $ .. $ and $$ .. $$
  const tex = s => ent(s).replace(/\\\[([\s\S]+?)\\\]/g, (_, t) => '$$' + t + '$$').replace(/\\\(([\s\S]+?)\\\)/g, (_, t) => '$' + t + '$');
  const line = p => {
    if (!p) return null;
    const en = tex(p.english || p.text || p.originalText || '');
    if (!en.trim()) return null;
    const o = {en};
    if (p.urdu) o.ur = tex(p.urdu);
    if (p.pashto) o.ps = tex(p.pashto);
    return o;
  };
  const cells = t => String(t).split(/\s+[—|]\s+|\t/).map(c => c.trim());

  const EX_TITLE = /^\s*(?:(?:review|unit\s*\d*\s*)?exercise|exercises|مشق|تمرین|مشغولتیا|project|worked\s+answers|answer[- ]key)/i;
  function isExerciseSection(sec) {
    if (!sec) return false;
    const title = String(sec.title || sec.heading || '').trim();
    const id = String(sec.id || '').trim();
    if (EX_TITLE.test(title)) return true;
    if (/\b(?:exercise|exercises|project|worked\s+answers|answer[- ]key)\b/i.test(title) && !/\bexample\b/i.test(title)) return true;
    if (/\b(?:exercise|exercises|project|worked|answer[- ]key)\b/i.test(id)) return true;
    if (/(?:conceptual|comprehensive|numerical)\s+questions/i.test(title)) return true;
    return false;
  }
  const EX_START = /^\s*(?:exercise|exercises|مشق|تمرین|q[1-9]\.|\bconceptual questions\b|\bcomprehensive questions\b|\bnumerical questions\b)/i;

  function sectionBlocks(sec) {
    if (isExerciseSection(sec)) return [];
    const paras = sec.paras || sec.paragraphs || [];
    const out = [];
    let svgDone = false;
    const svg = () => { if (!svgDone && sec.diagramSvg) { out.push({t: 'svg', svg: sec.diagramSvg}); svgDone = true; } };
    const layout = (sec.sourceLayout || []).length ? sec.sourceLayout : paras.map((_, i) => ({type: 'paragraph', indices: [i]}));
    let hitExercise = false;
    layout.forEach(l => {
      if (hitExercise) return;
      const rawItems = (l.indices || []).map(i => line(paras[i])).filter(Boolean);
      const items = [];
      for (const it of rawItems) {
        if (EX_START.test(it.en)) { hitExercise = true; break; }
        items.push(it);
      }
      if (!items.length) return;
      switch (l.type) {
        case 'heading': items.forEach(it => out.push(Object.assign({t: 'h', l: 3}, it))); break;
        case 'list': case 'orderedList': case 'numberedList': if (items.length) out.push({t: 'ul', items}); break;
        case 'table': {
          const rows = items.map(it => cells(it.en));
          if (rows.length) out.push({t: 'table', cap: null, rows, head: 1});
          break;
        }
        case 'visual': svg(); break;
        default: items.forEach(it => out.push(Object.assign({t: 'p'}, it)));
      }
    });
    if (!out.length && sec.theory && !hitExercise) {
      const theoryText = ent(sec.theory);
      const exIdx = theoryText.search(/\n\s*(?:EXERCISE|Exercise|مشق|تمرین)\b/);
      const lessonPart = exIdx >= 0 ? theoryText.slice(0, exIdx) : theoryText;
      lessonPart.split(/\n+/).filter(s => s.trim() && !EX_START.test(s)).forEach(s => out.push({t: 'p', en: tex(s)}));
    }
    svg();
    return out;
  }

  function build(key) {
    let data = null;
    try { data = window[SOURCES[key]] || (0, eval)(SOURCES[key]); } catch (e) { data = null; }
    if (!Array.isArray(data)) return null;
    let last = null;
    // A book split per chapter (js/core/lazy.js SBChapter): its numbers for the whole book were worked out from all its chapters when it
    // was split (BOOK_PAGES below), and each unit's pages are built the first time that unit is read:
    // building every unit here read every chapter file, so opening one chapter downloaded the whole book.
    const S = window.SBChapter && SBChapter.pending ? SBChapter : null;
    const split = S && data.some(u => S.pending(u));
    const gaps = {};
    if (!split) data.forEach(u => (u.sections || []).forEach(s => (s.sourceReferences || []).forEach(r => {
      if (r && r.pdfPage != null && typeof r.printedPage === 'number') { const g = r.pdfPage - r.printedPage; gaps[g] = (gaps[g] || 0) + 1; }
    })));
    // a scan that holds two printed pages side by side (Class 12 Physics) maps one scan number to two printed numbers: then the
    // printed number names the page and no printed number is guessed from the scan number
    const per = {};
    if (!split) data.forEach(u => (u.sections || []).forEach(s => (s.sourceReferences || []).forEach(r => {
      if (r && r.pdfPage != null && typeof r.printedPage === 'number') (per[r.pdfPage] = per[r.pdfPage] || new Set()).add(r.printedPage);
    })));
    const spreads = split ? !!(BOOK_PAGES[key] || {}).spreads : Object.values(per).filter(v => v.size > 1).length > 5;
    const gap = split ? (BOOK_PAGES[key] || {}).gap : spreads ? null : Object.keys(gaps).sort((a, b) => gaps[b] - gaps[a])[0];
    const printedOf = r => typeof r.printedPage === 'number' ? r.printedPage : gap != null && r.pdfPage != null && r.pdfPage - gap >= 1 ? r.pdfPage - Number(gap) : null;
    const keyOf = (r, printed) => spreads && printed != null ? 100000 + printed : r.pdfPage != null ? r.pdfPage : null;
    const sectionsOf = u => (u.sections || []).filter(sec => !isExerciseSection(sec)).map((sec, si) => {
        // the scan pages of the section, in order (a section may run over several pages)
        const seen = new Set();
        const marks = (sec.sourceReferences || []).filter(r => r && (r.pdfPage != null || typeof r.printedPage === 'number'))
          .map(r => { const printed = printedOf(r); return {t: 'page', pdf: keyOf(r, printed), printed}; })
          .filter(m => { const k = m.pdf + '/' + m.printed; if (seen.has(k)) return false; seen.add(k); return true; })
          // in a two-pages-per-scan book a reference without a printed number cannot be placed once numbering has begun: stay on the page before
          .filter(m => !(spreads && m.printed == null && last && last.printed != null))
          .sort((a, b) => (a.pdf != null && b.pdf != null ? a.pdf - b.pdf : (a.printed || 0) - (b.printed || 0)));
        let blocks = sectionBlocks(sec);
        if (marks.length) {
          // the data does not say where each page starts inside the section: share its blocks evenly between its pages
          const per = Math.max(1, Math.ceil(blocks.length / marks.length)), out = [];
          marks.forEach((m, k) => {
            const chunk = blocks.slice(k * per, (k + 1) * per);
            if (!chunk.length && k) return;
            if (!last || last.pdf !== m.pdf || last.printed !== m.printed) out.push(m);
            last = m;
            out.push(...chunk);
          });
          blocks = out;
        }
        return {id: String(sec.id || u.number + '-' + si), title: ent(sec.title || sec.heading || ''), blocks};
      }).filter(s => s.blocks.length);
    const units = data.map(u => {
      const unit = {number: u.number != null ? u.number : u.num, title: u.title || u.name || '', titleUrdu: u.titleUrdu || ''};
      if (!split) { unit.sections = sectionsOf(u); return unit; }
      let built = null;
      Object.defineProperty(unit, 'sections', {configurable: true, enumerable: true,
        get() { if (!built) { last = null; built = sectionsOf(u); } return built; },
        set(v) { built = v; }});
      // js/sb_book_spread.js asks SBChapter.pending(unit): not built and its chapter's file not read yet
      Object.defineProperty(unit, '__sbPending', {value: () => !built && S.pending(u)});
      return unit;
    });
    return {book: {byNumber: true, tabs: ['lesson'], langs: ['en', 'ur', 'ps'], adapter: 'class12_page_adapter'}, units};
  }

  // whole-book page numbering of the split books (worked out from every chapter when the book was split)
  const BOOK_PAGES = {phys: {gap: null, spreads: true}, chem: {gap: 3, spreads: false}, bio: {gap: 4, spreads: false}};
  Object.keys(SOURCES).forEach(key => {
    if (LIB[key]) return;                                   // a real page book wins
    let built;
    Object.defineProperty(LIB, key, {
      configurable: true, enumerable: true,
      get() { if (built === undefined) built = build(key); return built; },
      set(v) { Object.defineProperty(LIB, key, {value: v, writable: true, configurable: true, enumerable: true}); }
    });
  });
})();
