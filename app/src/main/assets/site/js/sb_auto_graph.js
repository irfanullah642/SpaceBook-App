/* sb_auto_graph.js — the graph in the answer of a "draw / sketch / plot the graph" question (owner, 2026-11-03: "it says draw the graph, so
 * where is the graph in the answer").
 *
 * When the answer window of a Maths question opens (js/sb_solve.js) and the question asks for a graph, the function of that part is read from
 * the question's own maths (the TeX KaTeX keeps beside every formula, or the plain text) and drawn as an SVG under the answer: axes with
 * numbers, the curve, and the points the answer names ("Plot (0, 6), (3, 0), (6, 6)") marked on it. It handles
 *   y = f(x) / f(x)          |x|, powers, roots, e^x, ln / log, sin / cos / tan, fractions, implicit products (2x, 3(x+1))
 *   F(x, y) = G(x, y)        circles, ellipses, parabolas, lines ... drawn where the two sides are equal (a sign change on a grid)
 *   (x(t), y(t)) = (.., ..)  parametric curves
 * Nothing is drawn when the maths cannot be read safely: the expression is turned into a small formula of numbers, x, y, t and Math
 * functions only (anything else and it is skipped), so no text from a page is ever run as code.
 * Public: window.SBAutoGraph = {attach(panel, btn), svgFor(text), parse(text)}. */
(function () {
  'use strict';
  const ASK = /\b(draw|sketch|plot|graph)/i;

  // ---------------------------------------------------------------- TeX / text -> a safe expression
  function texToExpr(s) {
    s = String(s || '')
      .replace(/\\left|\\right|\\displaystyle|\\,|\\;|\\!|\\quad/g, ' ')
      .replace(/\\(?:dfrac|tfrac|frac)\s*\{([^{}]*)\}\s*\{([^{}]*)\}/g, '(($1)/($2))')
      .replace(/\\sqrt\s*\[([^\]]*)\]\s*\{([^{}]*)\}/g, '(($2)^(1/($1)))')
      .replace(/\\sqrt\s*\{([^{}]*)\}/g, 'sqrt($1)')
      .replace(/√\s*\(([^()]*)\)/g, 'sqrt($1)').replace(/√\s*([0-9a-z.]+)/g, 'sqrt($1)')
      .replace(/\\log_\{?e\}?/g, '\\ln')
      .replace(/\\log_\{?(\d+)\}?\s*\(/g, '(1/log($1))*log(')                       // log₂(x + 5) = ln(x + 5) / ln 2
      .replace(/\\log_\{?(\d+)\}?\s*([^\s;+\-]+)/g, '(1/log($1))*log($2)')         // log₂ x²
      .replace(/\\(sin|cos|tan|ln|log|exp)\b/g, '$1')
      .replace(/\\cdot|\\times|·|×/g, '*').replace(/÷/g, '/')
      .replace(/\\pi|π/g, '(PI)')
      .replace(/[−–—]/g, '-')
      .replace(/\{/g, '(').replace(/\}/g, ')')
      .replace(/²/g, '^2').replace(/³/g, '^3');
    s = s.replace(/(?<![a-z])(sin|cos|tan|ln|log)\s*(?![(*])([0-9]*[a-z0-9.]+)/g, '$1($2)');      // ln x, 4 ln x, sin 2x -> ln(x), sin(2x)
    // |..| -> abs(..): pair the bars from the left
    let out = '', open = false;
    for (const ch of s) { if (ch === '|') { out += open ? ')' : 'abs('; open = !open; } else out += ch; }
    if (open) return null;
    s = out.replace(/\be\s*\^\s*/g, 'exp').replace(/\s+/g, '');
    if (/exp(?!\()/.test(s)) s = s.replace(/exp([0-9a-z.]+)/g, 'exp($1)');
    // implicit products: 2x, 2(, )x, )(, x(, 3sin
    s = s.replace(/(\d)(?=[a-zA-Z(])/g, '$1*').replace(/\)(?=[\w(])/g, ')*').replace(/\b([xyt])(?=\()/g, '$1*').replace(/\b([xyt])(?=[xyt])/g, '$1*').replace(/\b([xyt])(?=[xyt])/g, '$1*');
    s = s.replace(/\^/g, '**');
    // only numbers, x y t, operators and known functions may remain
    const left = s.replace(/\b(abs|sqrt|exp|sin|cos|tan|ln|log|PI)\b/g, '').replace(/[0-9xyt.+\-*/()]/g, '');
    if (left.length) return null;
    return s.replace(/\bln\b/g, 'log').replace(/\blog\b(?!\()/g, 'log');
  }
  function compile(expr, vars) {
    if (!expr) return null;
    try {
      // eslint-disable-next-line no-new-func
      const f = new Function(...vars, 'const {abs,sqrt,exp,sin,cos,tan,log,PI}=Math;return (' + expr + ');');
      return f;
    } catch (e) { return null; }
  }

  // the maths of a question part: KaTeX keeps the TeX in an annotation; else the plain text
  function mathOf(el) {
    if (!el) return '';
    const tex = [...el.querySelectorAll('annotation[encoding="application/x-tex"]')].map(a => a.textContent).join(' ');
    if (tex.trim()) return tex;
    const c = el.cloneNode(true);
    c.querySelectorAll('button, .sb-ans, .sb-solve, .m6-ans, .katex-mathml, details').forEach(x => x.remove());
    return c.textContent.replace(/^\s*\(?[a-z0-9]{1,3}[.)]\s*/i, '');
  }

  // what kind of curve: {kind: 'fx'|'implicit'|'param', fns}
  function parse(text) {
    let s = String(text || '').trim().replace(/\$+/g, '').replace(/[,;.]\s*$/, '');
    const pm = /\(\s*x\s*\(\s*t\s*\)\s*,\s*y\s*\(\s*t\s*\)\s*\)\s*=\s*\((.+),(.+)\)/.exec(s) || /x\s*=\s*([^,;]+?)\s*[,;]\s*y\s*=\s*(.+)$/.exec(s);
    if (pm && /t/.test(pm[1] + pm[2])) {
      const fx = compile(texToExpr(pm[1]), ['t']), fy = compile(texToExpr(pm[2]), ['t']);
      return fx && fy ? {kind: 'param', fx, fy} : null;
    }
    s = s.split(/;|\[|,\s*(?:where|for|t is|x is)/)[0].trim();                    // "h(x) = 2^x; [−5, 0]": the formula, not the interval
    s = s.replace(/^[A-Za-z]\w*\s*(?:\(\s*[a-z]\s*\))?\s*=\s*(?=[^=]*$)/, m => /^[xy]\b/i.test(m) && !/^y\s*=/i.test(m) ? m : '');   // h(x) =, N =, y =
    if (!/x/.test(s.replace(/exp/g, '')) && /\bt\b|[0-9)]t\b|\bt[\^)]/.test(s)) s = s.replace(/t/g, 'x');      // N = e^t: draw with t on the x-axis
    if (/=/.test(s)) {
      const [a, b] = s.split('=');
      const F = compile(texToExpr('(' + a + ')-(' + b + ')'), ['x', 'y']);
      return F ? {kind: 'implicit', F} : null;
    }
    if (/y/.test(s)) return null;
    const f = compile(texToExpr(s), ['x']);
    return f ? {kind: 'fx', f} : null;
  }

  // ---------------------------------------------------------------- drawing
  const W = 420, H = 300, PAD = 30;
  const niceStep = span => { const r = span / 8, p = Math.pow(10, Math.floor(Math.log10(r))); return [1, 2, 5, 10].map(m => m * p).find(v => v >= r) || p * 10; };
  function svgFor(text, points) {
    const c = parse(text);
    if (!c) return '';
    points = points || [];
    let xmin = -6, xmax = 6;
    if (points.length) { const xs = points.map(p => p[0]); xmin = Math.min(xmin, Math.floor(Math.min(...xs)) - 2); xmax = Math.max(xmax, Math.ceil(Math.max(...xs)) + 2); }
    const segs = [];
    let ymin = Infinity, ymax = -Infinity;
    const keep = (x, y) => { if (isFinite(y) && Math.abs(y) < 1e6) { ymin = Math.min(ymin, y); ymax = Math.max(ymax, y); return true; } return false; };
    if (c.kind === 'fx') {
      let cur = [];
      for (let i = 0; i <= 400; i++) {
        const x = xmin + (xmax - xmin) * i / 400; let y; try { y = c.f(x); } catch (e) { y = NaN; }
        if (keep(x, y)) cur.push([x, y]); else if (cur.length) { segs.push(cur); cur = []; }
      }
      if (cur.length) segs.push(cur);
    } else if (c.kind === 'param') {
      let cur = [];
      for (let i = 0; i <= 400; i++) { const t = -6 + 12 * i / 400; let x, y; try { x = c.fx(t); y = c.fy(t); } catch (e) { x = NaN; } if (isFinite(x) && keep(x, y)) cur.push([x, y]); else if (cur.length) { segs.push(cur); cur = []; } }
      if (cur.length) segs.push(cur);
      const xs = segs.flat().map(p => p[0]); if (xs.length) { xmin = Math.min(-2, Math.floor(Math.min(...xs)) - 1); xmax = Math.max(2, Math.ceil(Math.max(...xs)) + 1); }
    } else {
      // marching squares on the sign of F: a short segment in every cell the curve crosses
      const N = 120, lo = -8, hi = 8, st = (hi - lo) / N, val = (x, y) => { try { return c.F(x, y); } catch (e) { return NaN; } };
      xmin = lo; xmax = hi; ymin = lo; ymax = hi;
      for (let i = 0; i < N; i++) for (let j = 0; j < N; j++) {
        const x0 = lo + i * st, y0 = lo + j * st, v = [val(x0, y0), val(x0 + st, y0), val(x0 + st, y0 + st), val(x0, y0 + st)];
        if (v.some(z => !isFinite(z))) continue;
        const e = [];
        const cut = (a, b, pa, pb) => { if ((v[a] < 0) !== (v[b] < 0)) { const t = v[a] / (v[a] - v[b]); e.push([pa[0] + (pb[0] - pa[0]) * t, pa[1] + (pb[1] - pa[1]) * t]); } };
        const P = [[x0, y0], [x0 + st, y0], [x0 + st, y0 + st], [x0, y0 + st]];
        cut(0, 1, P[0], P[1]); cut(1, 2, P[1], P[2]); cut(2, 3, P[2], P[3]); cut(3, 0, P[3], P[0]);
        if (e.length >= 2) segs.push([e[0], e[1]]);
      }
      if (!segs.length) return '';
      const all = segs.flat(), xs = all.map(p => p[0]), ys = all.map(p => p[1]);
      xmin = Math.floor(Math.min(...xs)) - 1; xmax = Math.ceil(Math.max(...xs)) + 1; ymin = Math.floor(Math.min(...ys)) - 1; ymax = Math.ceil(Math.max(...ys)) + 1;
    }
    if (!segs.length || !isFinite(ymin)) return '';
    points.forEach(p => { ymin = Math.min(ymin, p[1]); ymax = Math.max(ymax, p[1]); });
    if (c.kind !== 'implicit') {                                  // keep the picture readable when a curve shoots up
      const ys = segs.flat().map(p => p[1]).sort((a, b) => a - b), q = k => ys[Math.min(ys.length - 1, Math.max(0, Math.round(k * (ys.length - 1))))];
      ymin = Math.min(q(0.03), ...points.map(p => p[1]), 0) - 1; ymax = Math.max(q(0.97), ...points.map(p => p[1]), 0) + 1;
    }
    if (ymax - ymin < 2) { ymin -= 1; ymax += 1; }
    xmin = Math.min(xmin, 0 - 1); xmax = Math.max(xmax, 1);
    if (c.kind === 'implicit') { const span = Math.max(xmax - xmin, ymax - ymin); const cx = (xmin + xmax) / 2, cy = (ymin + ymax) / 2; xmin = cx - span / 2; xmax = cx + span / 2; ymin = cy - span / 2 * (H - 2 * PAD) / (W - 2 * PAD); ymax = cy + span / 2 * (H - 2 * PAD) / (W - 2 * PAD); }
    const X = x => PAD + (x - xmin) / (xmax - xmin) * (W - 2 * PAD), Y = y => H - PAD - (y - ymin) / (ymax - ymin) * (H - 2 * PAD);
    const inside = y => y >= ymin - (ymax - ymin) && y <= ymax + (ymax - ymin);
    const r2 = v => Math.round(v * 10) / 10;
    let g = '';
    const sx = niceStep(xmax - xmin), sy = niceStep(ymax - ymin);
    for (let v = Math.ceil(xmin / sx) * sx; v <= xmax; v += sx) g += `<line x1="${r2(X(v))}" y1="${PAD}" x2="${r2(X(v))}" y2="${H - PAD}" stroke="#e2e8f0"/>` + (Math.abs(v) > 1e-9 ? `<text x="${r2(X(v))}" y="${r2(Math.min(H - PAD + 14, Math.max(PAD + 10, Y(0) + 14)))}" font-size="10" text-anchor="middle" fill="#64748b">${+v.toFixed(4)}</text>` : '');
    for (let v = Math.ceil(ymin / sy) * sy; v <= ymax; v += sy) g += `<line x1="${PAD}" y1="${r2(Y(v))}" x2="${W - PAD}" y2="${r2(Y(v))}" stroke="#e2e8f0"/>` + (Math.abs(v) > 1e-9 ? `<text x="${r2(Math.max(PAD - 4, Math.min(W - PAD - 4, X(0) - 4)))}" y="${r2(Y(v) + 3)}" font-size="10" text-anchor="end" fill="#64748b">${+v.toFixed(4)}</text>` : '');
    if (xmin <= 0 && xmax >= 0) g += `<line x1="${r2(X(0))}" y1="${PAD - 6}" x2="${r2(X(0))}" y2="${H - PAD + 4}" stroke="#334155" stroke-width="1.4"/><text x="${r2(X(0) + 6)}" y="${PAD - 8}" font-size="12" fill="#334155">y</text>`;
    if (ymin <= 0 && ymax >= 0) g += `<line x1="${PAD - 4}" y1="${r2(Y(0))}" x2="${W - PAD + 6}" y2="${r2(Y(0))}" stroke="#334155" stroke-width="1.4"/><text x="${W - PAD + 8}" y="${r2(Y(0) + 4)}" font-size="12" fill="#334155">x</text>`;
    const path = segs.map(sg => sg.filter(p => inside(p[1])).map((p, k) => (k ? 'L' : 'M') + r2(X(p[0])) + ' ' + r2(Y(p[1]))).join('')).join('');
    g += `<path d="${path}" fill="none" stroke="#0284c7" stroke-width="2.4" stroke-linejoin="round" stroke-linecap="round"/>`;
    points.forEach(p => { g += `<circle cx="${r2(X(p[0]))}" cy="${r2(Y(p[1]))}" r="4" fill="#f97316" stroke="#fff" stroke-width="1.5"/><text x="${r2(X(p[0]) + 6)}" y="${r2(Y(p[1]) - 6)}" font-size="10.5" fill="#9a3412">(${p[2]}, ${p[3]})</text>`; });
    return `<svg viewBox="0 0 ${W} ${H}" width="100%" style="max-width:${W}px;display:block;margin:auto" role="img" aria-label="Graph">${g}</svg>`;
  }

  // the points an answer names: "(0, 6)", "(−7/3, −2)"
  function pointsIn(text) {
    const out = [], seen = new Set();
    const num = s => { s = s.replace(/[−–]/g, '-').trim(); const f = /^(-?\d+(?:\.\d+)?)\s*\/\s*(\d+(?:\.\d+)?)$/.exec(s); return f ? +f[1] / +f[2] : (/^-?\d+(?:\.\d+)?$/.test(s) ? +s : NaN); };
    const re = /\(\s*([−–-]?\s*\d+(?:\.\d+)?(?:\s*\/\s*\d+)?)\s*,\s*([−–-]?\s*\d+(?:\.\d+)?(?:\s*\/\s*\d+)?)\s*\)/g;
    let m;
    while ((m = re.exec(String(text || '')))) {
      const x = num(m[1].replace(/\s/g, '')), y = num(m[2].replace(/\s/g, ''));
      if (isFinite(x) && isFinite(y) && !seen.has(x + ',' + y)) { seen.add(x + ',' + y); out.push([x, y, m[1].replace(/\s/g, '').replace(/-/g, '−'), m[2].replace(/\s/g, '').replace(/-/g, '−')]); }
    }
    return out.slice(0, 8);
  }

  // add the graph to an open answer window, when the question asks for one and its maths can be read
  function attach(panel, btn) {
    try {
      if (!panel || !btn || panel.querySelector('.sbs-graph')) return false;
      if ((panel._sol && (panel._sol.steps || []).some(s => s && s.svg)) || panel.querySelector('.sbs-show svg')) return false;   // the answer draws its own figure (tools/figs)
      const part = btn.closest('.m6-part, .m5-part, .m7-part, .m8-part, .m11-part, li');
      const q = btn.closest('.m6-q, .m5-q, .m7-q, .m8-q, .m11-q, .math-q, .sb-q') || part;
      const stem = q ? q.textContent : '';
      if (!ASK.test(stem)) return false;
      const body = mathOf(part || q);
      const sol = panel._sol || {};
      const said = [].concat((sol.steps || []).map(s => s.en || s.text || s), [sol.answer || '']).join(' ');
      const svg = svgFor(body, pointsIn(said));
      if (!svg) return false;
      const fig = document.createElement('figure');
      fig.className = 'sbs-graph';
      fig.style.cssText = 'margin:.8rem 0;padding:.6rem;border:1px solid #e2e8f0;border-radius:12px;background:#fff';
      fig.innerHTML = svg + '<figcaption style="text-align:center;font-size:.85rem;color:#475569;margin-top:.3rem">📈 The graph' + (pointsIn(said).length ? ', with the points of the answer marked' : '') + '</figcaption>';
      const at = panel.querySelector('.sbs-final') || panel.querySelector('.sbs-note');
      if (at) at.before(fig); else panel.appendChild(fig);
      const fin = panel.querySelector('.sbs-final');
      if (fin && fin.hidden) { fig.hidden = true; new MutationObserver(() => { fig.hidden = fin.hidden; }).observe(fin, {attributes: true, attributeFilter: ['hidden']}); }
      return true;
    } catch (e) { return false; }
  }

  window.SBAutoGraph = {attach, svgFor, parse, pointsIn, texToExpr};
})();
