/*
 * Writes app/src/main/assets/prep/extra_bank.json: the course MCQs of the website's class-test files (content/classtests/clsN.json) that the app's
 * main bank (assets/enriched_mcq_bank.json) does not hold: whole books it lacks (Pedagogy of every class, Physics 9-11, ...) and the questions a
 * book has in the class tests but not in the main bank. The Prep path draws its steps from both, so every book of every class has MCQs on the phone.
 *
 * An MCQ is left out when the main bank already has the same question text in the same book. Ids are stable: 1,000,000,000 + a hash of
 * "<book>/<item key>", so a learner's progress keeps pointing at the same MCQ when this file is built again.
 *
 *   node tools/build_prep_extra_bank.js C:/xampp/htdocs/SpaceBook-Web-main
 */
const fs = require('fs');
const path = require('path');

const web = (process.argv[2] || 'C:/xampp/htdocs/SpaceBook-Web-main').replace(/\\/g, '/');
const assets = path.join(__dirname, '..', 'app', 'src', 'main', 'assets');
const main = JSON.parse(fs.readFileSync(path.join(assets, 'enriched_mcq_bank.json'), 'utf8'));
const norm = s => String(s || '').toLowerCase().replace(/\s+/g, ' ').trim();

const have = new Map();                                   // book id -> Set of normalised question texts
for (const q of main) { const k = q.subjectId; if (!have.has(k)) have.set(k, new Set()); have.get(k).add(norm(q.q)); }

function crc32(str) {
  let c, crc = 0xFFFFFFFF;
  for (let i = 0; i < str.length; i++) { c = (crc ^ str.charCodeAt(i)) & 0xFF; for (let k = 0; k < 8; k++) c = c & 1 ? (c >>> 1) ^ 0xEDB88320 : c >>> 1; crc = (crc >>> 8) ^ c; }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}

const out = [];
const used = new Set();
const perBook = {};
for (let cls = 1; cls <= 12; cls++) {
  const file = `${web}/public/content/classtests/cls${cls}.json`;
  if (!fs.existsSync(file)) continue;
  const data = JSON.parse(fs.readFileSync(file, 'utf8'));
  for (const [bookId, book] of Object.entries(data.books || {})) {
    const seen = have.get(bookId) || new Set();
    for (const key of Object.keys(book.items || {}).sort()) {
      const it = book.items[key];
      if (!it || !it.q || !Array.isArray(it.o) || it.o.length < 2) continue;
      const n = norm(it.q);
      if (seen.has(n)) continue;
      seen.add(n);
      let id = 1000000000 + (crc32(`${bookId}/${key}`) % 1000000000);
      while (used.has(id)) id++;
      used.add(id);
      const row = { id, q: it.q, options: it.o, answer: it.a, subjectId: bookId, cls };
      if (it.e) row.explanation = it.e;
      if (it.ur) row.urdu = it.ur;
      out.push(row);
      perBook[bookId] = (perBook[bookId] || 0) + 1;
    }
  }
}
const target = path.join(assets, 'prep', 'extra_bank.json');
fs.mkdirSync(path.dirname(target), { recursive: true });
fs.writeFileSync(target, JSON.stringify(out));
console.log(`wrote ${target}: ${out.length} MCQs, ${(fs.statSync(target).size / 1e6).toFixed(2)} MB, ${Object.keys(perBook).length} books`);
console.log('ped:', Object.entries(perBook).filter(([k]) => /-ped$/.test(k)).map(([k, v]) => k + '=' + v).join(' '));
