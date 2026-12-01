/* Readers for explicitly reviewed Class 10 English chapters. Other routes retain their existing renderers. */
(function (root) {
  'use strict';
  const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  // the cheap flag first: asking DATA.eng10Chapters about a Class 11/12 chapter would load the Class 10 English book (lazy page)
  const owns = ch => !!(ch && ch.sourceReader === true && typeof DATA !== 'undefined' && DATA.eng10Chapters?.includes(ch));
  const card = (title, body) => `<section class="math-topic-card eng10-source-card" style="margin-bottom:1rem;padding:1rem;line-height:1.8"><h3>${esc(title)}</h3>${body}</section>`;
  let serial = 0;
  function reading(p) {
    if (typeof p === 'string') p = {text:p};
    if(p?.kind==='list')return `<ul>${p.items.map(item=>`<li>${reading(item)}</li>`).join('')}</ul>`;
    if (!p?.text) return '';
    if(p.sourceLanguage==='ur')return `<details style="margin:.7rem 0"><summary lang="ur" dir="rtl">${esc(p.text)}</summary><div lang="en"><strong>English</strong>${reading({text:p.english,urdu:p.text,pashto:p.pashto})}</div><p lang="ps" dir="rtl"><strong>پښتو</strong> ${esc(p.pashto)}</p></details>`;
    const id = 'eng10-source-' + (++serial);
    let html = p.urdu && p.pashto && typeof renderInteractiveParagraphHtml === 'function'
      ? renderInteractiveParagraphHtml(p.text, p.urdu || '', p.pashto || '', id, true)
      : esc(p.text);
    if(p.underline && p.text.includes(p.underline)) {
      const start=p.text.indexOf(p.underline),end=start+p.underline.length;
      const tokens=[...p.text.matchAll(/\S+/g)].filter(m=>/[a-zA-Z0-9'-]/.test(m[0]));
      let i=0;
      html=html.replace(/<span class="tts-word dict-clickable-word"[^>]*>[^<]*<\/span>/g,span=>{
        const token=tokens[i++];
        return token&&token.index<end&&token.index+token[0].length>start?span.replace('<span ','<span style="text-decoration:underline;text-underline-offset:3px" '):span;
      });
    }
    // Paragraph-level pairing avoids guessed sentence alignment at names, initials or quotations.
    return `<div class="para-text-box" style="white-space:pre-line;margin:.6rem 0;${p.kind==='quote'?'border:2px solid #64748b;padding:1.2rem;text-align:center;':''}">${html}</div>`;
  }
  function translatedTitle(text, urdu, pashto) {
    return `<h4>${esc(text)}</h4>${urdu||pashto?`<details><summary>اردو / پښتو</summary><p lang="ur" dir="rtl">${esc(urdu)}</p><p lang="ps" dir="rtl">${esc(pashto)}</p></details>`:''}`;
  }
  function answer(q) {
    const selected = Number.isInteger(q.correct) ? q.correct : -1;
    const text = q.answer || q.ans || q.options?.[selected];
    if (!text) return '';
    return `<details style="margin:.5rem 0"><summary>${esc(q.answerType==='source'?'Textbook answer':q.answerLabel||'SpaceBook suggested answer')}</summary>${reading({text,urdu:q.answerUrdu||q.ansUrdu||q.optionsUrdu?.[selected],pashto:q.answerPashto||q.ansPashto||q.optionsPashto?.[selected]})}</details>`;
  }
  const qPair = q => ({text:q.question||q.q||q.sentence,urdu:q.questionUrdu||q.qUrdu,pashto:q.questionPashto||q.qPashto,underline:q.sourceUnderline});
  function questions(items) {
    const mcq = q => q.options && q.options.length > 1 && Number.isInteger(q.correct) && q.correct < q.options.length && window.SBMcq
      ? SBMcq.html({stem: reading(qPair(q)), options: q.options.map(esc), correct: q.correct, explain: q.explanation ? esc(q.explanation) : ''}) : '';
    return `<ol>${(items||[]).map(q=>mcq(q)?`<li>${mcq(q)}</li>`:`<li>${reading(qPair(q))}${q.options?`<ol type="a">${q.options.map((o,i)=>`<li>${reading({text:o,urdu:q.optionsUrdu?.[i],pashto:q.optionsPashto?.[i]})}</li>`).join('')}</ol>`:''}${answer(q)}</li>`).join('')}</ol>`;
  }
  function table(headers, rows) {
    return `<div style="overflow-x:auto"><table style="width:100%;border-collapse:collapse"><thead><tr>${headers.map(h=>`<th style="border:1px solid #cbd5e1;padding:.5rem;text-align:left">${typeof h==='object'?reading(h):esc(h)}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(c=>`<td style="border:1px solid #cbd5e1;padding:.5rem;vertical-align:top">${typeof c==='object'?reading(c):esc(c)}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
  }
  function grammar(ch) {
    const groups = ch.exercise?.grammarActivities || [];
    return (Array.isArray(groups)?groups:Object.values(groups)).map(g=>{
      if (Array.isArray(g)) return card('Grammar',questions(g));
      let body = translatedTitle(g.topic||'Grammar',g.topicUrdu,g.topicPashto);
      body += reading({text:g.instructions||g.instruction,urdu:g.instructionsUrdu||g.instructionUrdu,pashto:g.instructionsPashto||g.instructionPashto});
      body += reading({text:g.rule,urdu:g.ruleUrdu,pashto:g.rulePashto});
      body += (g.pairs||[]).map(reading).join('');
      if(g.table)body+=table(g.table.headers,g.table.rows);
      if(g.markers) body += table(['The clause markers can indicate:','Words'],g.markers.map(m=>[{text:m.kind,urdu:m.kindUrdu,pashto:m.kindPashto},{text:m.words,urdu:m.wordsUrdu,pashto:m.wordsPashto}]));
      body += g.diagramSvg||'';
      body += (g.examplePairs||[]).map(reading).join('');
      if(!g.examplePairs) body += (g.examples||[]).map(p=>reading(typeof p==='string'?p:{text:p.sentence,urdu:p.urdu,pashto:p.pashto})).join('');
      body += questions(g.exercises);
      if(g.sourceClarification) body += `<aside>${esc(g.sourceClarification)}</div>`;
      return `<section class="math-topic-card" style="padding:1rem;margin:1rem 0;line-height:1.8">${body}</section>`;
    }).join('');
  }
  function exercises(ch) {
    const e=ch.exercise||{};
    let html=card('Comprehension',reading(e.comprehensionInstruction)+questions(e.comprehension));
    if(e.textbookMcqs?.length)html+=card('Choose the correct option.',reading(e.mcqInstruction)+questions(e.textbookMcqs));
    if(e.sourceGap)html+=card('Source note',reading(e.sourceGap));
    if(e.vocabulary?.length) html+=card('Glossary',table(['Words','Meaning'],e.vocabulary.map(v=>[v.word,{text:v.meaning,urdu:v.urdu,pashto:v.pashto}])));
    if(e.rootTable) html+=card('Vocabulary',reading(e.rootIntroduction)+table(['root words','meaning','examples'],e.rootTable.map(v=>[v.root,{text:v.meaning,urdu:v.meaningUrdu,pashto:v.meaningPashto},v.examples]))+reading(e.rootPracticePair)+`<p>${esc((e.rootWordPractice||[]).join(' · '))}</p>`);
    html+=(e.sourceVocabularyActivities||[]).map(v=>card(v.title,(v.pairs||[]).map(reading).join('')+(v.words?`<p>${esc(v.words.join(' · '))}</p>`:'')+(v.table?table(v.table.headers,v.table.rows):'')+(v.diagramSvg||'')+(v.afterPairs||[]).map(reading).join(''))).join('');
    html+=(e.writingTasks||[]).map(w=>card(w.title||w.prompt,(w.pairs||[{text:w.content||w.prompt,urdu:w.contentUrdu||w.urdu,pashto:w.contentPashto||w.pashto}]).map(reading).join(''))).join('');
    if(e.speakingActivity){const s=e.speakingActivity;html+=card('Listening and speaking',(s.pairs||[{text:s.instructions||s.content,urdu:s.instructionsUrdu||s.urdu,pashto:s.instructionsPashto||s.pashto}]).map(reading).join('')+(s.sourceIncomplete?'<p>Part of this instruction is unreadable in the available source scan.</p>':''));}
    return html+grammar(ch)+(e.sourceReviewGroups?card(e.sourceReviewTitle||'Review Unit 6 - 10',grammar({exercise:{grammarActivities:e.sourceReviewGroups}})):'');
  }
  function lesson(ch) {
    let html='';
    const visual=v=>card(v.title,v.svg+(v.captionPairs||[]).map(reading).join(''));
    const visuals=(ch.sourceVisuals||[]).filter(v=>v.svg&&!v.supplementary);
    if(ch.preReadingQuestions?.length)html+=card('Pre-reading',questions(ch.preReadingQuestions.map((q,i)=>({q,questionUrdu:ch.preReadingQuestionsUrdu?.[i],questionPashto:ch.preReadingQuestionsPashto?.[i]}))));
    html+=visuals.filter(v=>v.placement==='pre-reading').map(visual).join('');
    for(const s of ch.sections||[]) {
      const pairs=s.sourcePairs || getSectionParagraphsWithTranslations(s,ch);
      const sectionVisuals=visuals.filter(v=>v.sectionId?v.sectionId===s.id:v.sectionHeading===s.heading);
      const headingTranslation=s.headingUrdu||s.headingPashto?`<details><summary>اردو / پښتو</summary><p lang="ur" dir="rtl">${esc(s.headingUrdu)}</p><p lang="ps" dir="rtl">${esc(s.headingPashto)}</p></details>`:'';
      html+=card(s.heading||ch.title,headingTranslation+pairs.map((p,i)=>reading(p)+sectionVisuals.filter(v=>v.afterParagraph===i).map(visual).join('')).join('')+(s.diagramSvg||''));
      html+=sectionVisuals.filter(v=>!Number.isInteger(v.afterParagraph)).map(visual).join('');
    }
    if(ch.authorInfo)html+=card('About the poet',reading({text:ch.authorInfo,urdu:ch.authorInfoUrdu,pashto:ch.authorInfoPashto}));
    html+=(ch.sourceNotes||[]).map(p=>card('Textbook note',reading(p))).join('');
    if(ch.sourceCredit)html+=card('Source',reading(ch.sourceCredit)+(ch.sourceCreditUrl?`<p><a href="${esc(ch.sourceCreditUrl)}">${esc(ch.sourceCreditUrl)}</a></p>`:''));
    html+=visuals.filter(v=>!v.placement&&!v.sectionHeading&&!v.sectionId).map(visual).join('');
    if(ch.sourceBackMatter)html+=card('Book back matter',ch.sourceBackMatter.pairs.map(reading).join(''));
    return html;
  }
  function slos(ch) {
    return card('Students Learning Outcomes',(ch.sloPairs||ch.slos.map((text,i)=>({text,urdu:ch.slosUrdu?.[i],pashto:ch.slosPashto?.[i]}))).map(reading).join(''));
  }
  function wrap(name, replacement) {
    if(typeof root[name]!=='function')return;
    SBHooks.use(name,function(original){return function(...args){return replacement(original,args);};});
  }
  wrap('renderEngLesson',(old,args)=>owns(args[0])?lesson(args[0]):old(...args));
  wrap('renderEngExercise',(old,args)=>owns(args[0])?exercises(args[0]):old(...args));
  wrap('renderEngSLOs',(old,args)=>owns(args[0])?slos(args[0]):old(...args));
  wrap('renderLangLessonSubContent',(old,args)=>args[0]==='eng'&&owns(args[1])&&['paragraphs','translations','slos'].includes(args[2])?(args[2]==='slos'?slos(args[1]):lesson(args[1])):old(...args));
  wrap('renderLanguageGrammarTab',(old,args)=>args[0]==='eng'&&owns(args[1])?grammar(args[1]):old(...args));
  wrap('renderSubjectExerciseTab',(old,args)=>args[0]==='eng'&&owns(args[1])?exercises(args[1]):old(...args));
  // ---- Class 10 English: one sentence at a time, the same way as the Class 9, 11 and 12 books (owner, 2026-11-29) ----
  // The old renderer handed every sentence a slice of the paragraph's Urdu/Pashto picked by position. The book's Urdu is a
  // summary with fewer sentences than the English, so many sentences opened another sentence's meaning, and Pashto was a
  // placeholder line. Now each sentence is its own m6 sentence (js/math6_reader.js m6Toggle): a click opens English, اردو, پښتو
  // and العربية just below it, each taken from the hand-checked sentence store (js/sent_data_N.js) for THAT sentence, and a
  // sentence with no checked translation says so instead of showing a wrong one.
  const isEng10 = () => typeof state !== 'undefined' && state.selectedClass === 'cls10' && state.activeSubject === 'eng';
  const SUP = '⁰¹²³⁴-⁹';
  const CUT = new RegExp('((?<=[.!?][\"\'”’)]?[' + SUP + ']*)\\s+(?=\\S))');
  const ABBR = /(?:^|\s)(?:Mr|Mrs|Ms|Dr|St|Prof|Jr|Sr|vs|etc|e\.g|i\.e|No|[A-Z])\.$/;
  function sentencesOf(text) {
    const bits = String(text).split(CUT), out = [];          // [sentence, gap, sentence, gap, ...]
    for (let i = 0; i < bits.length; i += 2) {
      const s = bits[i], gap = bits[i + 1] || '';
      if (out.length && (ABBR.test(out[out.length - 1].s) || !/[A-Za-z]{2}/.test(s))) { const last = out[out.length - 1]; last.s += last.gap + s; last.gap = gap; }
      else out.push({s, gap});
    }
    return out;
  }
  const wordSpans = s => s.split(/(\s+)/).map(t => {
    if (/^\s+$/.test(t)) return t;
    const w = t.replace(/[^a-zA-Z0-9'-]/g, '');
    return w ? `<span class="tts-word dict-clickable-word" data-word="${esc(w)}">${esc(t)}</span>` : esc(t);
  }).join('');
  const KEYS = `tabindex="0" onclick="m6Toggle(this,event)" onkeydown="if(event.key==='Enter'||event.key===' '){m6Toggle(this,event)}"`;
  // book: {ur, ps} that the data pairs with exactly this text (the reviewed chapters' one-sentence questions, options and cells)
  function eng10Sentences(text, book) {
    const list = sentencesOf(text);
    if (book && list.length === 1) {
      const body = String(text).trim(), line = (l, cls, label, t) => `<p class="${cls}" lang="${l}" dir="${l === 'en' ? 'ltr' : 'rtl'}"${l === 'en' ? ' style="text-align:left"' : ''}><span class="m6-lang">${label}</span>${esc(t)}</p>`;
      return `<span class="m6-root eng10-sents"><span class="m6-s m6-sent" ${KEYS}>${wordSpans(body)}</span><div class="m6-tr" hidden>${line('en', 'm6-en', 'English', body)}${line('ur', 'm6-ur', 'اردو', book.ur)}${line('ps', 'm6-ps', 'پښتو', book.ps)}</div></span>`;
    }
    const u = unitNo(); loadUnit(u);
    return `<span class="m6-root eng10-sents" data-u="${esc(u)}">${list.map(({s, gap}) => {
      const lead = s.match(/^\s*/)[0], body = s.slice(lead.length);
      if (!/[A-Za-z]{2}/.test(body)) return esc(s) + gap;
      return `${lead}<span class="m6-s m6-auto m6-sent" ${KEYS}>${wordSpans(body)}</span>${gap}`;
    }).join('')}</span>`;
  }
  // The meanings of the open unit come from ONE small file, js/eng10_sent/u<N>.js (built by tools/sentence_fixes/build_eng10_sentences.cjs
  // from the hand-checked rows of the sentence store), instead of the 16 store files (2 MB each): on a slow connection a click used to
  // show "…" for minutes. A sentence that file does not have still opens through the store (js/math6_reader.js autoPanel).
  const unitNo = () => { try { const l = getSubjectChapterList('eng', 'cls10'); const c = l[state.selectedSubjChapter || 0]; return c && c.number; } catch (e) { return null; } };
  const unitFile = {};
  function loadUnit(n) {
    if (!n || unitFile[n]) return;
    unitFile[n] = 1;
    const s = document.createElement('script');
    s.src = 'js/eng10_sent/u' + n + '.js';
    s.onerror = () => { unitFile[n] = 0; };
    (document.head || document.documentElement).appendChild(s);
  }
  const plainOf = el => { const c = el.cloneNode(true); c.querySelectorAll('button, .m6-tr').forEach(x => x.remove()); return c.textContent.replace(/\s+/g, ' ').trim(); };
  document.addEventListener('click', e => {
    const el = e.target.closest && e.target.closest('.eng10-sents .m6-auto');
    if (!el || (el._m6p && el._m6p.isConnected) || !root.SBSentKey) return;
    const box = el.closest('.eng10-sents'), map = root.ENG10_SENT && root.ENG10_SENT[box && box.dataset.u];
    const en = plainOf(el), row = map && map[SBSentKey.key(en)];
    if (!row) return;
    const [ur, ps, ar] = row.split('\t');
    const line = (l, cls, label, t) => t ? `<p class="${cls}" lang="${l}" dir="${l === 'en' ? 'ltr' : 'rtl'}"${l === 'en' ? ' style="text-align:left"' : ''}><span class="m6-lang">${label}</span>${esc(t)}</p>` : '';
    const panel = document.createElement('div');
    panel.className = 'm6-tr'; panel.hidden = true; panel.dataset.sbAr = '1';          // js/sb_four_lang.js: the Arabic line is already here
    panel.innerHTML = line('en', 'm6-en', 'English', en) + line('ur', 'm6-ur', 'اردو', ur) + line('ps', 'm6-ps', 'پښتو', ps) + line('ar', 'm6-ar sb-ar-line', 'العربية', ar);
    el.after(panel); el._m6p = panel;                   // m6Toggle (the sentence's own click) opens it
  }, true);
  if (!document.getElementById('eng10-sents-css')) {
    const st = document.createElement('style'); st.id = 'eng10-sents-css';
    st.textContent = '.m6-root.eng10-sents{color:inherit;font-size:inherit;line-height:inherit}.eng10-sents .m6-tr{white-space:normal}';
    (document.head || document.documentElement).appendChild(st);
  }
  if (typeof root.renderInteractiveParagraphHtml === 'function') SBHooks.use('renderInteractiveParagraphHtml', original => function (text, urdu, pashto, paraIdx, aligned) {
    // an ayat keeps its own renderer (js/sb_trilingual.js)
    if (!text || !isEng10() || typeof root.m6Toggle !== 'function' || (root.SBAyat && /[ً-ٰ]/.test(text))) return original.apply(this, arguments);
    // only the reviewed chapters (aligned = true) pair a translation with exactly this text; elsewhere the paragraph's Urdu/Pashto is a summary
    return eng10Sentences(text, aligned && urdu && pashto ? {ur: urdu, ps: pashto} : null);
  }, {id: 'english_10_reader.js'});
  root.English10SourceReader={owns,lesson,exercises,grammar,slos,sentencesOf};
})(window);
