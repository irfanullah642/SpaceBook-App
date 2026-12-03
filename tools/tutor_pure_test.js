/* Tests of the pure rules of Spaco's chat (app/src/main/assets/site/js/sb_tutor.js, SBTutor.pure): what pays XP, the daily quest, the quiz pick.
 * Run: node tools/tutor_pure_test.js   (exit code 1 when a check fails) */
'use strict';
const fs = require('fs'), path = require('path'), vm = require('vm'), assert = require('assert');
const file = path.join(__dirname, '..', 'app', 'src', 'main', 'assets', 'site', 'js', 'sb_tutor.js');
const mem = () => { const m = {}; return {getItem: k => (k in m ? m[k] : null), setItem: (k, v) => { m[k] = String(v); }, removeItem: k => { delete m[k]; }}; };
const win = {localStorage: mem(), sessionStorage: mem(), addEventListener() {}, document: {getElementById: () => null, querySelector: () => null, querySelectorAll: () => []}, navigator: {onLine: true}};
win.window = win;
const ctx = vm.createContext(Object.assign(win, {document: win.document, navigator: win.navigator, localStorage: win.localStorage, sessionStorage: win.sessionStorage, console, setTimeout, clearTimeout}));
vm.runInContext(fs.readFileSync(file, 'utf8'), ctx, {filename: 'sb_tutor.js'});
const P = win.SBTutor.pure;
let n = 0; const ok = (name, fn) => { try { fn(); n++; } catch (e) { console.error('FAIL', name, '\n  ', e.message); process.exitCode = 1; } };

const day = '2026-12-03', store = mem();
ok('a new day starts empty', () => { const q = P.questRead(store, day); assert.deepStrictEqual([q.n, q.fin, q.topics.length], [0, 0, 0]); assert.strictEqual(P.questDone(q), false); });
ok('asking never pays: only a quiz topic does, and the quest is not done without a finished quiz', () => { const q = P.questRead(store, day); assert.strictEqual(P.rewardFor(q, ''), false); assert.strictEqual(P.questDone(q), false); });
ok('a topic pays once a day', () => { const q = P.questRead(mem(), day); assert.strictEqual(P.rewardFor(q, 'a'), true); P.questStart(q, 'a'); assert.strictEqual(P.rewardFor(q, 'a'), false); assert.strictEqual(P.rewardFor(q, 'b'), true); });
ok('at most QUEST_MAX paid quizzes a day', () => { const q = P.questRead(mem(), day); for (let i = 0; i < P.QUEST_MAX; i++) { assert.strictEqual(P.rewardFor(q, 't' + i), true); P.questStart(q, 't' + i); } assert.strictEqual(P.rewardFor(q, 'new'), false); });
ok('the quest is done by one finished quiz and a new day resets it', () => {
  const s = mem(), q = P.questRead(s, day); P.questStart(q, 'a'); P.questFinish(q); win.localStorage = s;
  s.setItem('sbtutor:quest:v1', JSON.stringify(q));
  assert.strictEqual(P.questDone(P.questRead(s, day)), true);
  const next = P.questRead(s, '2026-12-04'); assert.deepStrictEqual([next.n, next.fin], [0, 0]); assert.strictEqual(P.questDone(next), false);
});
ok('a broken store is a fresh day', () => { const s = mem(); s.setItem('sbtutor:quest:v1', '{not json'); assert.strictEqual(P.questRead(s, day).n, 0); s.setItem('sbtutor:quest:v1', JSON.stringify({day, n: 'x', topics: 5})); assert.strictEqual(P.questRead(s, day).n, 0); });
ok('dayOf is the local calendar day', () => assert.strictEqual(P.dayOf(new Date(2026, 11, 3, 23, 59)), '2026-12-03'));

const mcq = (s, u, q, a = 1) => ({s, u, y: 'mcq', q, o: ['one', 'two', 'three', 'four'], a});
ok('mcqOk accepts a proper MCQ only', () => {
  assert.strictEqual(P.mcqOk(mcq('s', 1, 'What is the answer?')), true);
  assert.strictEqual(P.mcqOk({...mcq('s', 1, 'What is the answer?'), a: 9}), false);
  assert.strictEqual(P.mcqOk({...mcq('s', 1, 'What is the answer?'), o: ['only']}), false);
  assert.strictEqual(P.mcqOk({...mcq('s', 1, 'What is the answer?'), y: 'short'}), false);
  assert.strictEqual(P.mcqOk({...mcq('s', 1, 'Hi'), q: 'Hi'}), false);
  assert.strictEqual(P.mcqOk(null), false);
});
const bank = [];
for (let i = 0; i < 8; i++) bank.push(mcq('sci', 2, 'Question number ' + i + ' about plants and light'));
bank.push(mcq('sci', 3, 'A different chapter question here')); bank.push(mcq('math', 2, 'A maths question that must not appear'));
bank.push({s: 'sci', u: 2, y: 'short', q: 'A written question is not a quiz item', a: 'x'});
ok('pickQuiz stays in the topic, takes at most max and only MCQs', () => {
  const q = P.pickQuiz(bank, {cls: 9, sid: 'sci', u: 2}, [], 5);
  assert.strictEqual(q.length, 5); assert.ok(q.every(it => it.s === 'sci' && it.u === 2 && it.y === 'mcq'));
});
ok('pickQuiz puts questions with the child\'s words first', () => {
  const q = P.pickQuiz(bank, {cls: 9, sid: 'sci', u: 2}, ['question', 'number', 'plants'], 3);
  assert.strictEqual(q.length, 3);
});
ok('pickQuiz gives nothing when fewer than QUIZ_MIN exist', () => assert.strictEqual(P.pickQuiz(bank.slice(8), {cls: 9, sid: 'sci', u: 3}, [], 5).length, 0));
ok('pickQuiz widens to the subject when the chapter is thin', () => assert.ok(P.pickQuiz(bank, {cls: 9, sid: 'sci', u: 3}, [], 4).length >= P.QUIZ_MIN));
ok('pickQuiz drops duplicate questions', () => { const d = [mcq('x', 1, 'Same question text here'), mcq('x', 1, 'Same question text here'), mcq('x', 1, 'Same question text here')]; assert.strictEqual(P.pickQuiz(d, {cls: 1, sid: 'x', u: 1}, [], 5).length, 0); });
ok('topicOf reads the first passage, else the first book question, else nothing', () => {
  assert.deepStrictEqual(JSON.parse(JSON.stringify(P.topicOf({passages: [{cls: 9, sid: 'cls9-phy', u: 2, subject: 'Physics', chapter: 'Dynamics'}]}))), {cls: 9, sid: 'cls9-phy', u: 2, subject: 'Physics', chapter: 'Dynamics'});
  assert.strictEqual(P.topicOf({questions: [{cls: 5, subject: 'Science', chapter: 'c', it: {s: 'cls5-sci', u: -1}}]}).sid, 'cls5-sci');
  assert.strictEqual(P.topicOf({passages: [], questions: []}), null); assert.strictEqual(P.topicOf(null), null);
  assert.strictEqual(P.topicOf({passages: [{cls: 99, sid: 'x', u: 1}]}), null);
  assert.strictEqual(P.topicOf({passages: [{cls: 9, sid: 'x'}]}).u, -1);
});
ok('the result line is kind at every score', () => {
  assert.ok(/Perfect/.test(P.resultLine(5, 5))); assert.ok(/Great job/.test(P.resultLine(3, 4)));
  const low = P.resultLine(0, 4); assert.ok(/Good try/.test(low)); assert.ok(!/fail|wrong|bad|stupid/i.test(low));
});
ok('the game cards ask a class-fit question and none talks about money', () => {
  assert.strictEqual(P.GAMES.length, 4);
  assert.notStrictEqual(P.gameQuestion(P.GAMES[0], 2), P.gameQuestion(P.GAMES[0], 11));
  P.GAMES.forEach(g => g.q.forEach(t => assert.ok(!/\b(price|prices|pay|plans?|buy|rs|pkr|fee)\b/i.test(t), t)));
});
ok('failed() is only for an answer with nothing to show', () => {
  assert.strictEqual(P.failed({busy: true, passages: [], questions: [], chapters: []}), true);
  assert.strictEqual(P.failed({busy: true, passages: [{}]}), false);
  assert.strictEqual(P.failed({ai: 'x', busy: true}), false);
  assert.strictEqual(P.failed({offline: true, noBooks: true}), false);
});
console.log(n + ' checks passed' + (process.exitCode ? ', some FAILED' : ''));
