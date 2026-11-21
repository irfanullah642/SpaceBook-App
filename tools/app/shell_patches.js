'use strict';
/* Run after tools/app/sync_app.js (or by hand) on the app's shell, from the app folder:
 *   node tools/app/shell_patches.js <website public folder>
 * 1. defers the start-up patch scripts that would force 20 MB of Physics / Statistics books to load at start (same list and
 *    result as LegacyController::deferStartupPatches in the Laravel site): each moves into the "after" list of its book in
 *    window.SB_LAZY_MANIFEST. A shell that does not contain them is left alone.
 * 2. adds the phone layout (sb-mobile.css / sb-mobile.js, copied from the website's public folder) with the content hash as ?v=.
 * 3. lists the added files in site-index.json. Safe to run twice. */
const fs = require('fs'), path = require('path'), crypto = require('crypto');
const pub = path.resolve(process.argv[2] || '../public');
const site = path.join(__dirname, '..', '..', 'app', 'src', 'main', 'assets', 'site');
const htmlFile = path.join(site, 'lazy.html');
let html = fs.readFileSync(htmlFile, 'utf8');
const DEFER = { 'js/calc_steps_phys9.js': 'js/data_phys.js', 'js/stat12_pagebook_answers.js': 'js/statistics_12_book_data.js', 'js/stat12_solutions_detail.js': 'js/statistics_12_book_data.js' };
const m = html.match(/window\.SB_LAZY_MANIFEST = (\{.*\});<\/script>/s);
if (m) {
  const manifest = JSON.parse(m[1]);
  const found = [];
  for (const [script, host] of Object.entries(DEFER)) {
    const t = new RegExp('[ \\t]*<script src="' + script.split('.').join('\\.') + '\\?v=([0-9a-f]{12})"></script>\\r?\\n?').exec(html);
    let hi = -1;
    manifest.files.forEach((f, i) => { if (f.src === host) hi = i; });
    if (hi >= 0 && t) found.push({ script, text: t[0], v: t[1], pos: t.index, hi });
  }
  found.sort((a, b) => a.pos - b.pos);
  for (const f of found) {
    const file = path.join(site, f.script);
    const bytes = fs.existsSync(file) ? fs.statSync(file).size : 0;
    (manifest.files[f.hi].after = manifest.files[f.hi].after || []).push({ src: f.script, bytes, v: f.v });
    html = html.replace(f.text, '');
  }
  if (found.length) html = html.replace(m[1], () => JSON.stringify(manifest).split('<').join('\\u003C').split('>').join('\\u003E'));
  console.log('deferred start-up patches:', found.map(f => f.script).join(', ') || 'none present in this shell');
}
const idxFile = path.join(site, 'site-index.json');
const idx = JSON.parse(fs.readFileSync(idxFile, 'utf8'));
for (const n of ['sb-mobile.css', 'sb-mobile.js', 'sb-reader-fixes.js']) {
  const src = path.join(pub, n);
  if (!fs.existsSync(src)) { console.log('missing', src); process.exit(1); }
  fs.copyFileSync(src, path.join(site, n));
  idx.files[n] = '';
  const v = crypto.createHash('md5').update(fs.readFileSync(src)).digest('hex').slice(0, 12);
  const css = n.endsWith('.css');
  const tag = css ? '<link rel="stylesheet" href="' + n + '?v=' + v + '">' : '<script src="' + n + '?v=' + v + '" defer></script>';
  const old = new RegExp((css ? '<link rel="stylesheet" href="' : '<script src="') + n.split('.').join('\\.') + '\\?v=[0-9a-f]{12}"(?: defer)?>' + (css ? '' : '</script>'));
  if (old.test(html)) html = html.replace(old, () => tag);
  else html = html.replace(css ? '</head>' : '</body>', () => tag + (css ? '</head>' : '</body>'));
}
fs.writeFileSync(htmlFile, html);
fs.writeFileSync(idxFile, JSON.stringify(idx));
console.log('shell updated');
