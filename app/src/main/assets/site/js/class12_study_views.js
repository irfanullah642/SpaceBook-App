/* Class12 study views use the same cards and navigation as Class9.
 * Content stays in subject data. Unanswered or ambiguous records never get an
 * invented first-option answer or a generic model solution. */
(function () {
  const extractText = v => typeof v === 'object' && v !== null ? (v.en || v.text || v.step || v.statement || v.q || v.val || Object.values(v)[0] || '') : String(v ?? '');
  const safe = value => sanitize(extractText(value));
  const subjectIds = {phys:'phy',chem:'chem',bio:'bio',stat:'stat',eng:'eng',urdu:'urdu',pakstudy:'pak',comp:'comp',civics:'civics',econ:'econ',hpe:'hpe',islopt:'islopt',islhist:'islhist',quran:'quran'};
  const subjectKey = id => Object.keys(subjectIds).find(key => id === key || id === 'cls12-'+subjectIds[key]);
  SBHooks.use('selectSubjectChapter', function (originalSelect) { return function (key,index,classId) {
    if(classId !== 'cls12')return originalSelect(key,index,classId);
    state.selectedSubjChapter=index;
    document.querySelectorAll('.bio-ch-btn, .math-ch-btn').forEach((button,i)=>button.classList.toggle('active',i===index));
    const subject=(DATA.subjects.cls12||[]).find(item=>item.id==='cls12-'+subjectIds[key]);
    renderSubjectChapterView(key,index,classId,subject);
  }; });
  SBHooks.use('openGenericChapterDetails', function (originalGeneric) { return function (classId,id,name,number) {
    if(classId==='cls12'&&id==='cls12-math'){
      const index=MATH_12_DATA.findIndex(ch=>String(ch.number??ch.num)===String(number));
      openSubject('cls12','cls12-math');
      selectMathChapter(index<0?0:index);
      switchMathTab('lesson');
      return;
    }
    const key=subjectKey(id);
    if(classId!=='cls12'||!key)return originalGeneric(classId,id,name,number);
    const subject=(DATA.subjects.cls12||[]).find(item=>item.id==='cls12-'+subjectIds[key]);
    const chapters=getSubjectChapterList(key,classId),index=chapters.findIndex(ch=>String(ch.number??ch.num)===String(number));
    state.selectedSubjChapter=index<0?0:index;
    state.activeSubjTab='lesson';
    openSubjectWorkspace(classId,key,subject);
  }; });
  SBHooks.use('openSubjectWorkspace', function (originalWorkspace) { return function (classId,key,subject) {
    if(classId==='cls12'){
      const chapters=getSubjectChapterList(key,classId);
      if(!chapters[state.selectedSubjChapter])state.selectedSubjChapter=0;
    }
    const result=originalWorkspace(classId,key,subject);
    if(classId==='cls12'){
      const area=document.getElementById('subjectTopicArea'),shell=area?.closest('.math-unified-view');
      if(shell){shell.dataset.class12Subject=key;const count=shell.querySelector('.math-sidebar-sub');if(count)count.textContent=getSubjectChapterList(key,classId).length+' textbook units';}
    }
    return result;
  }; });
  window.getClass12SubjectTabs=function(key,tabs){
    const result=tabs.filter(tab=>tab.id!=='booktext'&&tab.id!=='concepts'&&tab.id!=='formulas'&&tab.id!=='examples'); // same tab names as Class 9/10
    if(!result.some(tab=>tab.id===state.activeSubjTab))state.activeSubjTab='lesson';
    return result;
  };
  const array=value=>Array.isArray(value)?value:[];
  const qText=item=>typeof item==='string'?item:item?.q||item?.question||item?.problem||item?.title||'';
  const clean=value=>String(value??'').replace(/<[^>]*>/g,'').replace(/&nbsp;/g,' ').replace(/^[A-Da-d][.)]\s*/,'').replace(/\s+/g,' ').trim().toLowerCase();
  function choices(item){
    const options=array(item.options||item.opts);
    let correct=null;
    const raw=typeof item.correct==='string' && /^\d+$/.test(item.correct) ? Number(item.correct) : item.correct ?? item.ans ?? item.answer;
    if(typeof raw==='number'&&Number.isInteger(raw)&&raw>=0&&raw<options.length)correct=raw;
    else if(typeof raw==='string'){
      const matched=options.map((option,index)=>clean(option)===clean(raw)?index:-1).filter(index=>index>=0);
      if(matched.length===1)correct=matched[0];
      else {
        const m=/^([A-Da-d])(?:[.:\s]|$)/.exec(raw.trim());
        if(m)correct=m[1].toUpperCase().charCodeAt(0)-65;
      }
    }
    if(correct===null||correct<0||correct>=options.length){
      const txt = String(item.solution || item.sol || (item.steps && item.steps.join(' ')) || '');
      const sm = /(?:Select|choose|Answer is|Option)\s+([A-D])\b/i.exec(txt) || /\b([A-D]):\s+/i.exec(txt);
      if (sm) correct = sm[1].toUpperCase().charCodeAt(0) - 65;
    }
    if(correct===null||correct<0||correct>=options.length)correct=null;
    return {options,correct};
  }
  window.getClass12QuestionBank=function(chapter,kind='exercise'){
    const bank={mcqs:[],objective:[],shortQuestions:[],longQuestions:[],numericals:[],activities:[]};
    const canonical=kind==='exercise'?chapter.class12Exercise:chapter.class12StudyBank||chapter.class12Exercise;
    const holders=canonical?[canonical]:kind==='exercise'?[chapter.exercise||chapter.textbookExercise||{}]:[chapter.sloBank,chapter.slos,chapter.sloQuestions,chapter.exercise||chapter.textbookExercise].filter(item=>item&&!Array.isArray(item));
    const aliases={mcqs:['textbookMcqs','mcqs'],shortQuestions:['comprehension','shortQuestions','sqs','crqs','sq'],longQuestions:['detailedQuestions','longQuestions','essayQuestions','erqs','lqs','lq'],objective:['objective'],numericals:['numericals'],activities:['activities','practicalActivities']};
    for(const [category,fields] of Object.entries(aliases)){
      const seen=new Map();
      for(const holder of holders)for(const field of fields)for(const item of array(holder[field])){
        const text=qText(item),key=clean(text);if(!key)continue;
        const record=typeof item==='string'?{q:item}:{...item,q:text};
        if(seen.has(key)){
          const saved=bank[category][seen.get(key)];
          for(const [field,value] of Object.entries(record))if(saved[field]===undefined||saved[field]===''||(Array.isArray(saved[field])&&!saved[field].length))saved[field]=value;
          continue;
        }
        seen.set(key,bank[category].length);bank[category].push(record);
      }
    }
    // Also extract from chapter.exercises when it is an array (e.g. Physics 12 Unit 11, Chemistry, etc.)
    if (Array.isArray(chapter.exercises)) {
      for (const ex of chapter.exercises) {
        const t = ((ex.title || '') + ' ' + (ex.id || '') + ' ' + (ex.exercise || '')).toLowerCase();
        let cat = null;
        if (/multiple[- ]choice|\bmcq\b/i.test(t)) cat = 'mcqs';
        else if (/conceptual|short/i.test(t)) cat = 'shortQuestions';
        else if (/comprehensive|detailed|long/i.test(t)) cat = 'longQuestions';
        else if (/numerical/i.test(t)) cat = 'numericals';
        else if (/objective|fill|match/i.test(t)) cat = 'objective';
        else if (/activit|project/i.test(t)) cat = 'activities';
        if (cat && Array.isArray(ex.problems)) {
          for (const p of ex.problems) {
            const text = qText(p), key = clean(text);
            if (!key) continue;
            const record = typeof p === 'string' ? { q: p } : { ...p, q: p.question || p.q || text };
            if (!bank[cat].some(existing => clean(existing.q) === key)) {
              bank[cat].push(record);
            }
          }
        }
      }
    }
    return bank;
  };
  const translation=(item,answer=false)=>{
    const ur=answer?(item.solUrdu||item.expUrdu||item.answerUrdu||item.ansUrdu):[item.qUrdu||item.questionUrdu,...array(item.optionsUrdu)].filter(Boolean).join('\n');
    const ps=answer?(item.solPashto||item.expPashto||item.answerPashto||item.ansPashto):[item.qPashto||item.questionPashto,...array(item.optionsPashto)].filter(Boolean).join('\n');
    // Urdu-medium books show the Urdu original as the question and give English as a translation.
    const en=answer?(item.solEnglish||item.answerEnglish):[item.qEnglish,...array(item.optionsEnglish)].filter(Boolean).join('\n');
    const label=[en&&'English',ur&&'Urdu',ps&&'Pashto'].filter(Boolean).join(' / ');
    return en||ur||ps?`<details class="class12-language"><summary>${answer?'Answer':'Question'} in ${label}</summary>${en?`<p lang="en">${safe(en)}</p>`:''}${ur?`<p dir="rtl" lang="ur">${safe(ur)}</p>`:''}${ps?`<p dir="rtl" lang="ps">${safe(ps)}</p>`:''}</details>`:'';
  };
  // The instruction of a group of questions ("Fill in the blanks below.", "خالی جگہیں پُر کریں۔", "سوال ۳: درست جواب پر نشان لگائیں۔") or a piece of
  // the page that is not a question at all ("c) Queries" - an option of the question above): the questions of the group are answered one by one,
  // so the line itself waits for no answer. A real writing task ("Write a letter ...") is not an instruction: it keeps its note until it is answered.
  const INSTR_EN=/^\s*(?:(?:[A-Z]|\d+)\s*[.:)]\s*)?(?:fill|filling|choose|put|change|make|replace|combine|determine|decide|identify|tell|use|ask|translate|search|look|find|consult|now|each|select|circle|complete|underline|rewrite|match|rearrange|correct|supply|tick|mark|answer|read|study|which of the three|using|the following|active and passive|interpret|create|give|state|define|differentiate|explain|discuss|write|attempt|solve|compare|list|name|draw|construct|punctuate|paraphrase|summari[sz]e)\b[^?]*$/i;
  const WRITING_TASK=/^\s*(?:activity\s*[:.\-]?\s*|(?:[A-Z]|\d+)\s*[.:)]\s*)?write\s+(?:a|an|the|your)\s+(?:letter|essay|paragraph|story|application|summary|dialogue|email|speech|report|note|article|review)/i;
  const INSTR_UR=/(?:خالی\s*جگہ|درست\s*جواب|درست\s*\/\s*غلط|درست\s*غلط|ہاں|نشان\s*لگائیں|مناسب\s*الفاظ|ملائیں|کالم|انتخاب\s*کریں|مختصر\s*جواب|تفصیلی\s*جواب|تفصیل\s*سے\s*جواب|درج\s*ذیل|مندرجہ\s*ذیل)/;
  const plainQ=item=>String(item.q||'').replace(/&#39;/g,"'").replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim();
  const isInstruction=item=>{
    const q=plainQ(item);
    if(!q)return false;
    if(/^\s*[A-F][.:]\s*which of the three sentences/i.test(q))return true;
    if(/^[a-z]/.test(q)&&q.length<120)return true;                              // starts in lower case: the rest of a question cut in two
    if(/[?؟]/.test(q))return false;
    if(/^\s*[a-d]\)\s/i.test(q)&&q.length<80)return true;                       // "c) Optical disks": an option of the question above
    if(q.length<26&&!/[a-z]{3,}.*\b(is|are|was|were)\b/i.test(q)&&/[۔.]$/.test(q))return true;   // a broken piece of a sentence
    if(q.length>=300)return false;
    if(WRITING_TASK.test(q))return false;
    return INSTR_EN.test(q)||INSTR_UR.test(q);
  };
  const hasNoAnswer=(item,choice)=>!(item.sol||item.solution||item.explanation||item.exp||item.plainAnswer||(typeof item.answer==='string'&&item.answer)||(typeof item.ans==='string'&&item.ans)||item.desc||array(item.steps).length||choice.correct!==null);
  function answerBody(item,choice){
    const text=item.sol||item.solution||item.explanation||item.exp||item.plainAnswer||(typeof item.answer==='string'?item.answer:typeof item.ans==='string'?item.ans:'')||item.desc||'';
    const steps=array(item.steps);
    const final=item.plainAnswer||(typeof item.answer==='string'?item.answer:'');
    const hasAnswer=text||steps.length||choice.correct!==null;
    return `${item.answerOrigin||item.solutionOrigin?`<p class="class12-study-note">${safe(item.answerOrigin||item.solutionOrigin)}</p>`:''}${item.sourceClarification?`<p class="class12-study-note">${safe(item.sourceClarification)}</p>`:''}
      ${choice.correct!==null?`<p><strong>Correct answer: ${String.fromCharCode(65+choice.correct)}. ${safe(choice.options[choice.correct])}</strong></p>`:''}
      ${steps.length?((()=>{const st=steps.map(step=>typeof step==='string'?step:step.text||'');return window.SBVR&&window.SBVR.autoHtml&&!st.some(s=>/\n/.test(s))?window.SBVR.autoHtml({steps:st,question:item.q,solutionStatus:item.solutionStatus}):'';})())||`<ol>${steps.map(step=>{const s=typeof step==='string'?step:step.text||'';return /\n/.test(s)?`<li><pre class="class12-answer-code"><code>${safe(s)}</code></pre></li>`:`<li>${safe(s)}</li>`;}).join('')}</ol>`:text?`<div class="class12-answer-text">${text}</div>`:''}
      ${steps.length&&final?`<p><strong>Answer:</strong> ${final}</p>`:''}
      ${translation(item,true)}
      ${!hasAnswer&&!isInstruction(item)?(WRITING_TASK.test(plainQ(item))?'<p class="class12-study-note">Writing activity: write it in your own words in your notebook. Your teacher can check it.</p>':'<p class="class12-study-note" data-answer-pending="true">The answer to this saved question still needs to be completed.</p>'):''}`;
  }
  function card(item,index,prefix){
    const choice=choices(item);
    const hasOptions=choice.options.length>0;
    const cor=choice.correct!==null?choice.correct:-1;
    const isC12x = prefix && String(prefix).startsWith('c12x-');
    return `<article class="class12-question universal-mcq-card${isC12x?' c12x-question-item':''}" id="${safe(prefix)}-${index}">
      <div class="math-badge mcq-pill-badge">${hasOptions?'MCQ':'Question'} ${safe(item.qNo||index+1)}</div>
      ${item.origin==='SpaceBook supplementary practice'?'<p class="class12-study-note">SpaceBook supplementary practice</p>':''}
      <div class="class12-question-text" dir="auto">${item.q}${item.solId&&!hasOptions?`<button type="button" class="sb-ans" data-langs="en,ur,ps" aria-expanded="false" title="Answer and step-by-step explanation" onclick="event.stopPropagation();m6SolOpen(this,'${safe(item.solId)}')">Ans</button>`:(hasNoAnswer(item,choice)&&isInstruction(item)?'':'<button type="button" class="sb-ans" aria-expanded="false" title="Answer and explanation" onclick="event.stopPropagation();sbDetailsAns(this)">Ans</button>')}</div>${translation(item)}
      ${item.diagramSvg||''}
      ${hasOptions?`<div class="class12-choices universal-mcq-options-col"${item.lang==='ur'?' dir="rtl"':''}>${choice.options.map((option,i)=>{
        const cleanOpt = String(option).replace(/^[A-Da-d][\.\)]\s*/, '');
        const letter = String.fromCharCode(65+i);
        return `<button type="button" class="math-mcq-opt universal-mcq-opt-btn" data-option="${i}" data-correct="${cor}" onclick="class12CheckAnswer(this)"><span class="mcq-radio-circle"></span><span class="mcq-letter-badge">${letter}</span><span class="mcq-opt-text">${cleanOpt}</span></button>`;
      }).join('')}</div><p role="status"></p>`:''}
      ${item.solId&&!hasOptions?'':hasNoAnswer(item,choice)&&isInstruction(item)?'':`<details class="class12-answer"${item.lang==='ur'?' dir="rtl"':''}><summary style="display:none">Show answer and explanation</summary>${answerBody(item,choice)}</details>`}
    </article>`;
  }
  // every question shows its answer from an Ans button beside it, like the book pages (owner, 2026-11-04: Board SLO tab of every Class 11 subject):
  // the answer box below the question opens and closes from that button; its own "Show answer" line is hidden
  window.sbDetailsAns=function(btn){
    const card=btn.closest('article');
    const d=card&&card.querySelector('details.class12-answer, details.math12-worked-answer');
    if(!d)return;
    d.open=!d.open;
    btn.setAttribute('aria-expanded',String(d.open));
  };
  window.class12CheckAnswer=function(button){
    const card=button.closest('.class12-question'),correct=Number(button.dataset.correct),chosen=Number(button.dataset.option);
    if(correct>=0){
      card.querySelectorAll('[data-option]').forEach(option=>{
        const isCorrect=Number(option.dataset.option)===correct;
        const isSelected=option===button;
        option.classList.toggle('class12-correct',isCorrect);
        option.classList.toggle('correct',isCorrect);
        option.classList.toggle('class12-incorrect',isSelected&&!isCorrect);
        option.classList.toggle('class12-wrong',isSelected&&!isCorrect);
        option.classList.toggle('wrong',isSelected&&!isCorrect);
        option.setAttribute('aria-pressed',String(isSelected));
      });
      const stat=card.querySelector('[role="status"]');
      if(stat) stat.textContent=correct===chosen?'Correct. The explanation is shown below.':`The correct answer is ${String.fromCharCode(65+correct)}. Read the explanation below.`;
    }else{
      card.querySelectorAll('[data-option]').forEach(option=>{option.classList.toggle('class12-correct',option===button);option.setAttribute('aria-pressed',String(option===button));});
      const stat=card.querySelector('[role="status"]');
      if(stat) stat.textContent=`You selected ${String.fromCharCode(65+chosen)}. Read the explanation below.`;
    }
    const d=card.querySelector('.class12-answer');
    if(d) d.open=true;
  };
  // Class 11: a saved question is the SAME textbook question that the reviewed book (its pages, with the Ans button) already answers.
  // The saved records carry no answer of their own, so the answer of the matching book question is shown here too (same text, same unit).
  const bookIndexCache=new Map();
  // a question number in front of the text ("(i)", "a.", "3)", "(الف)", "۲۔") is not part of the question
  const ENUM=/^\s*(?:\(\s*(?:[ivxlc]+|[a-z]|\d+|[\u06F0-\u06F9\u0660-\u0669]+|الف|ب|ج|د)\s*\)|(?:[ivxlc]+|[a-z]|\d+|[\u06F0-\u06F9\u0660-\u0669]+|الف|ب|ج|د)\s*[.\u06D4:])\s*/i;
  const qKey=s=>String(s==null?'':s).replace(/&#39;|&apos;/g,"'").replace(/&quot;/g,'"').replace(/&amp;/g,'&').replace(/<[^>]*>/g,' ').replace(ENUM,'').toLowerCase().replace(/[\u200b-\u200f]/g,'').replace(/[^\p{L}\p{N}]+/gu,' ').trim();
  function bookQuestions(view,chapter){
    const lib=window.CLS11_BOOKS&&window.CLS11_BOOKS[view];          // the page books of Class 11 are registered under the same key as the subject view
    if(!lib||!lib.units)return null;
    const unit=lib.units.find(u=>String(u.number)===String(chapter.number??chapter.num));
    if(!unit)return null;
    const ck=view+'|'+unit.number;
    if(bookIndexCache.has(ck))return bookIndexCache.get(ck);
    const idx=new Map(),sols=window.CLS6_SOLUTIONS||{};
    idx.all=[];
    const walk=list=>(list||[]).forEach(b=>{
      if(!b||typeof b!=='object')return;
      if(b.solId&&sols[b.solId])for(const f of ['en','ur','text','q']){const k=qKey(b[f]);if(k&&!idx.has(k))idx.set(k,b.solId);if(k)idx.all.push([k,b.solId]);}
      if(b.blocks)walk(b.blocks);
      if(Array.isArray(b.parts))walk(b.parts);
      if(Array.isArray(b.items))walk(b.items);
    });
    (unit.sections||[]).forEach(s=>walk(s.blocks));
    bookIndexCache.set(ck,idx);
    return idx;
  }
  // the same question: the same text, or (a multiple-choice stem, or a text cut short by "…") the beginning of the book's text
  function findSol(idx,text){
    if(!text)return null;
    const k=qKey(text);
    if(!k)return null;
    if(idx.has(k))return idx.get(k);
    const stem=qKey(String(text).split('…')[0]);
    if(stem.length<5)return null;
    const hits=idx.all.filter(([bk])=>bk===stem||bk.startsWith(stem+' ')||(stem.length>=14&&bk.startsWith(stem)));
    const ids=[...new Set(hits.map(h=>h[1]))];
    return ids.length===1?ids[0]:null;
  }
  function fillFromBook(view,chapter,bank){
    if(state.selectedClass!=='cls11'||!chapter||!chapter.class11Adapted)return;
    const idx=bookQuestions(view,chapter);
    if(!idx||!idx.size)return;
    const sols=window.CLS6_SOLUTIONS||{};
    for(const category of Object.keys(bank))for(const item of array(bank[category])){
      if(!item||typeof item!=='object'||item.sol||item.solution||item.plainAnswer||array(item.steps).length||(typeof item.answer==='string'&&item.answer))continue;
      const id=findSol(idx,item.q)||findSol(idx,item.qEnglish)||findSol(idx,item.qUrdu);
      const rec=id&&sols[id];
      if(!rec)continue;
      const lines=lang=>array(rec.steps).map(s=>typeof s==='string'?s:(s&&(s[lang]||''))||'').filter(Boolean);
      const main=item.lang==='ur'?(lines('ur').length?lines('ur'):lines('en')):lines('en');
      if(!main.length&&!rec.answer)continue;
      item.solId=id;
      item.steps=main;
      item.plainAnswer=item.answer=String(rec.answer||'');
      item.sol=item.solution=main.join('\n')||item.plainAnswer;
      item.answerOrigin='SpaceBook model answer (not printed in the textbook)';
      if(lines('ur').length&&item.lang!=='ur')item.solUrdu=lines('ur').join('\n');
      if(lines('ps').length)item.solPashto=lines('ps').join('\n');
      if(item.lang==='ur'&&lines('en').length)item.solEnglish=lines('en').join('\n');
    }
  }
  // Class 12 Biology, Physics and Chemistry: the end-of-unit exercise as the printed page lays it out (owner fix #36: "keep the Short
  // Questions, Long Questions and Activities in the same format as the hard book; show only the answer"). The page keeps the book's
  // band (unit name, EXERCISE, Chapter n), its numbered red headings, the i. ii. iii. numbering and bullets; MCQs keep their cards.
  // Each written question has an Ans button that opens the hand-written answer (js/class12_written_answers_*.js) under it: a short
  // question in one to four lines, a long question in paragraphs. Worked steps stay only where a calculation needs them (numericals).
  const PRINTED={
    bio:{unit:'Chapter',parts:[['mcqs','Multiple Choice Questions'],['shortQuestions','Short Questions'],['longQuestions','Long Questions'],['activities','Science, Technology, and Society Connections']]},
    // Physics prints banner headings without a number (CONCEPTUAL QUESTIONS) and numbers its questions in circles
    phys:{unit:'Unit',prefix:'',parts:[['mcqs','Multiple Choice Questions'],['objective','Objective Questions'],['shortQuestions','Conceptual Questions'],['longQuestions','Comprehensive Questions'],['numericals','Numerical Questions'],['activities','Activities']]},
    // Chemistry: "Q2. Write short answers of the following questions." with i. ii. iii., "Q3. Write detail answers ..." with 1. 2. 3.
    chem:{unit:'Unit',prefix:'Q',roman:['shortQuestions'],parts:[['mcqs','Choose the correct one from the given options.'],['objective','Objective Questions'],['shortQuestions','Write short answers of the following questions.'],['longQuestions','Write detail answers of the following questions.'],['numericals','Numerical Problems'],['activities','Project']]}
  };
  const ROMAN=n=>{let s='';for(const [v,r] of [[10,'x'],[9,'ix'],[5,'v'],[4,'iv'],[1,'i']])while(n>=v){s+=r;n-=v;}return s;};
  const pagesOfItem=item=>array(item&&item.sourceReferences).map(r=>r&&r.printedPage).filter(p=>typeof p==='number');
  const written=(key,unit,cat,item,n)=>{
    const book=state.selectedClass==='cls12'&&(window.CLASS12_WRITTEN_ANSWERS||{})[key],u=book&&book[String(unit)],c=u&&u[cat];
    if(!c)return null;
    const rec=c[String(item.qNo||'')]||c['#'+(n+1)];
    return rec==null?null:typeof rec==='string'?{a:rec}:rec;
  };
  const paras=text=>String(text).split(/\n\s*\n/).map(p=>p.trim()).filter(Boolean).map(p=>/^\s*[-•]\s/m.test(p)?`<ul>${p.split(/\n/).map(l=>l.replace(/^\s*[-•]\s*/,'').trim()).filter(Boolean).map(l=>`<li>${l}</li>`).join('')}</ul>`:`<p>${p.replace(/^([^:.<]{3,45}):\s/,'<strong>$1:</strong> ').replace(/\n/g,'<br>')}</p>`).join('');
  // a question without a hand-written answer yet: its own saved answer as plain text (never the numbered working list), or its worked steps for a calculation
  function savedAnswer(item,cat){
    const steps=array(item.steps).map(s=>typeof s==='string'?s:s&&s.text||'').filter(Boolean);
    const final=item.plainAnswer||(typeof item.answer==='string'&&!/<\w/.test(item.answer)?item.answer:'');
    // a numerical saved as Given / To find / Formula / Solution (Class 9 Physics): the working as the book sets it out
    if(cat==='numericals'&&!steps.length&&(item.given||item.formula||item.solution)){
      const row=(label,v)=>v?`<p><strong>${label}:</strong> ${v}</p>`:'';
      return row('Given',item.given)+row('To find',item.toFind)+row('Formula',item.formula)+(item.solution?`<div>${item.solution}</div>`:'')+(final&&!/<\w/.test(final)?row('Answer',final):'');
    }
    if(cat==='numericals'&&steps.length)return `${steps.map(s=>/\n/.test(s)?`<pre class="class12-answer-code"><code>${safe(s)}</code></pre>`:`<p>${s}</p>`).join('')}${final?`<p><strong>Answer:</strong> ${final}</p>`:''}`;
    // a long answer is shown as paragraphs, a short one as one plain paragraph; the saved working is the answer itself, without numbers
    if(steps.length&&cat==='longQuestions')return steps.map(st=>`<p>${st}</p>`).join('');
    if(steps.length&&cat!=='activities')return `<p>${steps.join(' ')}</p>`;
    if(final)return `<p>${final}</p>`;
    if(/activity printed in the textbook/i.test(String(item.desc||'')))return '';
    const desc=String(item.desc||item.sol||item.solution||'').replace(/^\s*SpaceBook [a-z ]+(answer|guide|sample)\s*:\s*/i,'');
    if(desc)return `<div>${desc}</div>`;
    return steps.length?`<p>${steps.join(' ')}</p>`:'';
  }
  function printedExercise(key,chapter,bank,own){
    const spec=own||PRINTED[key],unit=chapter.number??chapter.num,ex=chapter.exercise||{};
    // the printed headings and numbering of this unit, where they differ from the usual ones ("Extensive questions", "(i)")
    const layout=(((window.CLASS12_WRITTEN_ANSWERS||{})[key]||{})[String(unit)]||{}).layout||{},heads=layout.headings||{};
    const numLabel=(item,i,cat)=>{const ab=/^(\d+)([a-z])$/.exec(String(item.qNo||''));if(ab)return ab[2]==='a'?ab[1]+'.':'';   // 1(a), 1(b): the number once, the (a) (b) stay in the text
      const n=(spec.roman||[]).includes(cat)?ROMAN(i+1):String(item.qNo||(key==='bio'?ROMAN(i+1):i+1));return layout.num==='(i)'?'('+n+')':n+'.';};
    const hn=title=>spec.prefix===''?safe(title):`${spec.prefix||''}${++no}. ${safe(title)}`;
    const exPages=new Set(array(ex.sourceReferences).map(r=>r&&r.printedPage).filter(p=>typeof p==='number'));
    const out=[];let no=0;const allPages=new Set(exPages);
    const tr=item=>{const ur=item.qUrdu||item.questionUrdu,ps=item.qPashto||item.questionPashto;return ur||ps?`<div class="c12x-tr" hidden>${ur?`<p dir="rtl" lang="ur">${safe(ur)}</p>`:''}${ps?`<p dir="rtl" lang="ps">${safe(ps)}</p>`:''}</div>`:'';};
    const writtenItem=(cat,item,n,label)=>{
      const w=written(key,unit,cat,item,n),q=String(w&&w.q||qText(item)).replace(/^\s*(?:[ivxlc]+|\d+)\s*[.)]\s+(?=\S)/i,'');   // the printed number is drawn beside it
      pagesOfItem(item).forEach(p=>allPages.add(p));
      // owner fix 47: the drawing a question asks for, under its answer (window.CLASS12_ANSWER_FIGS, written by tools/figs/build_c12.js)
      const figs=((((window.CLASS12_ANSWER_FIGS||{})[key]||{})[String(unit)]||{})[cat]||{})[n]||[];
      const body=(w&&w.a?paras(w.a):savedAnswer(item,cat))+figs.map(f=>`<p><strong>${safe(f[0])}</strong></p><div class="class12-answer-figure" style="overflow-x:auto">${f[1]}</div>`).join('');
      return `<li class="c12x-item"><span class="c12x-no">${label}</span><div class="c12x-body"><div class="c12x-q" dir="auto"${tr(item)?' onclick="class12ToggleTr(this,event)"':''}>${q}${body?`<button type="button" class="c12x-ans" aria-expanded="false" title="Show the answer" onclick="event.stopPropagation();class12ToggleWritten(this)">Ans</button>`:''}</div>${tr(item)}${item.diagramSvg||''}${body?`<div class="c12x-a" hidden>${body}</div>`:''}</div></li>`;
    };
    for(const [cat,title] of spec.parts){
      let list=bank[cat]||[];
      if(!list.length)continue;
      if(cat==='mcqs'){
        list.forEach(item=>pagesOfItem(item).forEach(p=>allPages.add(p)));
        out.push(`<div class="math-topic-card c12x-category-card"><h4 class="c12x-h">${hn(heads.mcqs||title)}</h4><div class="c12x-mcqs">${list.map((item,i)=>card(Object.assign({},item,{solutionOrigin:'',answerOrigin:''}),i,'c12x-mcq')).join('')}</div></div>`);
        continue;
      }
      if(cat==='activities'){
        // the book prints its activities in groups ("Skills (Initiating and Planning)", "Interpreting and Communicating", "Science,
        // Technology, and Society Connections"); the saved record names its group. Activities printed inside the chapter, not on the
        // exercise pages, come last under "Skills".
        const groups=[];
        list.forEach((item,n)=>{
          const m=/^\s*([^—<]{3,90}?)\s+—\s+activity printed in the textbook/i.exec(String(item.desc||''));
          const off=key==='bio'&&exPages.size&&pagesOfItem(item).length&&!pagesOfItem(item).some(x=>exPages.has(x));
          const g=m?m[1].trim():off?'':title,last=groups[groups.length-1];
          if(last&&last.g===g)last.items.push([item,n]);else groups.push({g,items:[[item,n]]});
        });
        groups.forEach(({g,items})=>out.push(`<div class="math-topic-card c12x-category-card"><h4 class="c12x-h${g?'':' c12x-h2'}">${g?hn(heads[g]||g):'Skills'}</h4><ul class="c12x-list c12x-bullets">${items.map(([item,n])=>writtenItem(cat,item,n,'●')).join('')}</ul></div>`));
        continue;
      }
      // items saved as "Genetic Problem (i)" are a group of their own in the book ("Genetic Problems", (i), (ii))
      const sub=item=>/^(.+?)\s*\(([ivxlc]+|\d+)\)$/i.exec(String(item.qNo||'')),main=list.filter(item=>!sub(item)),extra=list.filter(sub);
      if(main.length)out.push(`<div class="math-topic-card c12x-category-card"><h4 class="c12x-h">${hn(heads[cat]||title)}</h4><ol class="c12x-list">${main.map(item=>writtenItem(cat,item,list.indexOf(item),numLabel(item,list.indexOf(item),cat))).join('')}</ol></div>`);
      if(extra.length){const g=sub(extra[0])[1];out.push(`<div class="math-topic-card c12x-category-card"><h4 class="c12x-h">${hn(heads[g]||g+'s')}</h4><ol class="c12x-list">${extra.map(item=>writtenItem(cat,item,list.indexOf(item),'('+sub(item)[2]+')')).join('')}</ol></div>`);}
    }
    if(!out.length)return null;
    const online=(chapter.sections||[]).find(s=>/online learning/i.test(s.title||''));
    if(online){
      const links=array(online.paras).map(p=>p&&(p.english||p.text)||'').filter(t=>t&&!/^online learning/i.test(t));
      if(links.length)out.push(`<div class="math-topic-card c12x-category-card"><h4 class="c12x-h c12x-h2">Online Learning</h4><ul class="c12x-list c12x-links">${links.map(t=>`<li>${safe(t)}</li>`).join('')}</ul></div>`);
    }
    const pages=[...(exPages.size?exPages:allPages)].sort((a,b)=>a-b);
    return `<section class="c12x-page${spec.rtl?' c12x-rtl':''}" data-subject="${safe(key)}"${spec.rtl?' dir="rtl" lang="ur"':''}><header class="c12x-band"><span class="c12x-unit">${safe(chapter.title||chapter.name||'')}</span><span class="c12x-title">${spec.title||(key==='chem'?'Exercise':'EXERCISE')}</span><span class="c12x-chap">${spec.unit} ${safe(unit)}</span></header><div class="c12x-sheet">${out.join('')}</div>${pages.length?`<footer class="c12x-foot"><span>${pages.length>1?'Textbook pages '+pages[0]+'–'+pages[pages.length-1]:'Textbook page '+pages[0]}</span></footer>`:''}</section>`;
  }
  window.class12ToggleWritten=function(btn){
    const box=btn.closest('.c12x-body').querySelector('.c12x-a');if(!box)return;
    const open=box.hidden;box.hidden=!open;btn.setAttribute('aria-expanded',String(open));btn.classList.toggle('on',open);
    if(open)typesetChapterMath(box);
  };
  window.class12ToggleTr=function(q,e){if(e&&e.target.closest('a,button'))return;const t=q.parentElement.querySelector('.c12x-tr');if(t)t.hidden=!t.hidden;};
  // Classes 1-10: a subject without a page book (Class 9 Physics, Class 9 Urdu, Class 10 English ...) drew its exercise as category cards.
  // It is drawn as the printed exercise page too (owner fix #36: "everything except MCQs in page view, as in the book").
  const GENERIC={
    en:{unit:'Unit',parts:[['mcqs','Multiple Choice Questions'],['objective','Objective Questions'],['shortQuestions','Short Questions'],['longQuestions','Long Questions'],['numericals','Numericals'],['activities','Activities']]},
    ur:{unit:'سبق',title:'مشق',rtl:true,parts:[['mcqs','درست جواب کا انتخاب کریں۔'],['shortQuestions','مختصر جواب دیں۔'],['objective','خالی جگہیں پُر کریں۔'],['longQuestions','تفصیلی جواب دیں۔'],['activities','سرگرمی']]}
  };
  function genericPage(key,ch){
    const cls=state.selectedClass,n=Number(String(cls||'').replace('cls',''));
    if(!(n>=1&&n<=10)||!ch||/math|eng/.test(key))return null;          // Mathematics and English have their own readers
    const libCls=cls==='cls10'&&key==='isl'?'cls9':cls==='cls9'&&key==='islopt'?'cls10':cls;
    const lib=window['CLS'+libCls.replace('cls','')+'_BOOKS']||{};
    if(lib[key])return null;                                            // a page book draws its own exercise pages
    const ex=ch.exercise||ch.textbookExercise;
    if(!ex||typeof ex!=='object'||(ex.agreeDisagree||[]).length)return null;
    const nums=(ch.numericals||ex.numericals||[]).map(x=>Object.assign({},x,{q:x.q||x.question||x.problem||(x.given?'Given: '+x.given:'')}));
    const acts=(ex.activities||ex.practicalActivities||[]).concat(typeof ex.activity==='string'&&ex.activity.trim()?[{q:ex.activity}]:[]);
    const blanks=(ex.blanks||[]).map(b=>({q:b.statement||b.q||b.question,answer:b.answer}));
    const bank=getClass12QuestionBank({exercise:Object.assign({},ex,{objective:(ex.objective||[]).concat(blanks),numericals:nums,activities:acts,longQuestions:ex.longQuestions||ch.longQuestions||[]})},'exercise');
    if(!bank.shortQuestions.length&&!bank.longQuestions.length&&!bank.numericals.length)return null;
    return printedExercise(key,ch,bank,key==='urdu'?GENERIC.ur:GENERIC.en);
  }
  function renderBank(key,chapter,kind){
    const bank=getClass12QuestionBank(chapter,kind);
    fillFromBook(key,chapter,bank);
    if(kind==='exercise'&&state.selectedClass==='cls12'&&PRINTED[key]){const page=printedExercise(key,chapter,bank);if(page)return page;}
    const fields=[['mcqs','🎯 MCQs'],['objective','🧩 Fill in, True/False & Matching'],['shortQuestions','📝 Short Questions'],['longQuestions','📚 Long Questions'],['numericals','🔢 Numericals'],['activities','🛠️ Activities']]; // Class 9 wording
    const available=fields.filter(([field])=>bank[field].length);
    if(!available.length)return null;
    const stateKey=kind==='exercise'?'class12ExerciseCategory':'class12StudyCategory';
    const active=available.find(([field])=>field===state[stateKey])?.[0]||available[0][0];state[stateKey]=active;
    return `<section class="class12-study-bank"><h3>${kind==='exercise'?'✍️ Solved Textbook Exercises':'🎯 Board SLO Based Examination Bank'}</h3><div class="category-sub-tabs-bar">${available.map(([field,label])=>`<button type="button" class="category-sub-tab-btn ${active===field?'active':''}" data-category="${field}" onclick="class12SwitchQuestionCategory('${safe(key)}','${kind}','${field}')">${label} (${bank[field].length})</button>`).join('')}</div><div class="class12-question-list">${bank[active].map((item,index)=>card(item,index,'class12-'+key+'-'+kind)).join('')}</div></section>`;
  }
  window.class12SwitchQuestionCategory=function(key,kind,category){
    state[kind==='exercise'?'class12ExerciseCategory':'class12StudyCategory']=category;
    const ch=getSubjectChapterList(key,state.selectedClass)[state.selectedSubjChapter||0],container=document.getElementById('subjTabContent');
    container.innerHTML=kind==='exercise'?renderSubjectExerciseTab(key,ch):renderSubjectSLOsTab(key,ch);
    typesetChapterMath(container);
  };
  const studyClass=ch=>state.selectedClass==='cls12'||(state.selectedClass==='cls11'&&ch&&ch.class11Adapted);
  SBHooks.use('renderSubjectExerciseTab', function (oldExercise) { return function (key,ch) {
    if(!studyClass(ch)){const g=genericPage(key,ch);return g||oldExercise(key,ch);}
    const bank=renderBank(key,ch,'exercise');
    if(bank)return bank;
    // Leave source questions visible where structured question/answer matching
    // is still pending. Never promote fragmented legacy OCR into a quiz.
    const sections=(ch.sections||[]).filter(s=>/exercise|مشق|تمرین/i.test(s.title||''));
    if(!sections.length)return '<p class="class12-study-note">This unit has no separate saved textbook exercise. Its lesson and chapter questions remain available in the adjoining tabs.</p>';
    return '<h3>Textbook Exercises</h3>'+sections.map((s,i)=>`<details class="math-topic-card class12-source-exercise"><summary>${safe(s.title)}</summary>${s.sourceLayout?renderScienceSourceLayout(s,s.paras||getScienceSectionParagraphsWithTranslations(s,ch,key),'en','class12-ex-'+i):renderTextbookLessonBody(s.theory||s.content||'')}</details>`).join('');
  }; });
  SBHooks.use('renderSubjectSLOsTab', function (oldStudy) { return function (key,ch) {
    if(!studyClass(ch))return oldStudy(key,ch);
    return renderBank(key,ch,'study')||'<p class="class12-study-note">No separate chapter question bank is saved for this unit. The textbook questions are available under Exercises.</p>';
  }; });
})();
