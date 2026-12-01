/* sb_paper_img.js — Paper Studio: Drawing & Image Library for questions (2026-11-24).
 *
 * Opened by js/sb_paper.js (loaded on first use): the 🖼 button of a question in Step 5 (slots), Step 6 (Edit text) and the
 * "Your own question" form. A drawer on the left (the live paper stays visible on the right), full screen on a phone:
 *   Geometric shapes     SVG drawn here, vertex / side labels the teacher types (triangle … cube, number line, axes, clock, fractions)
 *   Illustrations        simple original line drawings for lower classes, with labels shown, blank (for "label the diagram") or none
 *   Book figures         the figures the book itself draws (content/book_figures/<sid>.json, tools/build_book_figures.py), each with the
 *                        book's own question and a few best-fit questions; one tap adds the figure and, if wished, its question
 *   Textbook pictures    pictures found in that subject's book data (api/papers.php?action=bookImages)
 *   My uploads           the teacher's pictures stored on the server (action=images, deleteImage)
 *   Upload               file or camera, made at most 1600 px on the phone, then stored on the server (action=uploadImage)
 *   Draw                 a drawing pad (pen, line, rectangle, circle, text, eraser, undo, clear), saved as PNG on the server
 * Under the gallery: the question's pictures, each with width, alignment, caption, rotate, flip, border, move and remove.
 * A picture of a question is {id, src, w, align, cap, rot, flip, border, iw, ih} in it.imgs (sb_paper.js draws it: figHtml / withImgs).
 * Library pictures are small SVG data URLs inside the paper; uploads and drawings are URLs (never stored in localStorage).
 * Public: window.SBPaperImg = { open(target) }   target = {title, q, get(), set(list), ctx: {api, toast, refresh, preview, signedIn, signIn, cls, sid, sname}} */
(function () {
  'use strict';
  if (window.SBPaperImg) return;
  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
  const uid = () => 'i' + Math.random().toString(36).slice(2, 9);
  const splitL = s => String(s || '').split(',').map(x => x.trim());

  // ================================================================== SVG helpers
  const INK = '#111';
  const T = (x, y, s, a, size, w) => s ? `<text x="${x.toFixed(1)}" y="${y.toFixed(1)}" font-family="Arial,Helvetica,sans-serif" font-size="${size || 15}" font-weight="${w || 700}" fill="${INK}" stroke="none" text-anchor="${a || 'middle'}" dominant-baseline="central">${esc(s)}</text>` : '';
  const svg = (w, h, body, extra) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" width="${w}" height="${h}"><rect width="${w}" height="${h}" fill="#fff"/><g fill="none" stroke="${INK}" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round">${body}</g>${extra || ''}</svg>`;
  const P = pts => pts.map(p => p.map(n => n.toFixed(1)).join(',')).join(' ');
  const poly = pts => `<polygon points="${P(pts)}"/>`;
  const line = (a, b, dash) => `<line x1="${a[0].toFixed(1)}" y1="${a[1].toFixed(1)}" x2="${b[0].toFixed(1)}" y2="${b[1].toFixed(1)}"${dash ? ' stroke-dasharray="6 5"' : ''}/>`;
  const centroid = pts => [pts.reduce((t, p) => t + p[0], 0) / pts.length, pts.reduce((t, p) => t + p[1], 0) / pts.length];
  function vLabels(pts, L, c, d) {          // vertex labels pushed out from the centre
    c = c || centroid(pts);
    return L.map((t, i) => { if (!t || !pts[i]) return ''; const [x, y] = pts[i], dx = x - c[0], dy = y - c[1], k = Math.hypot(dx, dy) || 1; return T(x + dx / k * (d || 15), y + dy / k * (d || 15), t); }).join('');
  }
  function sLabels(pts, L, closed) {         // side labels at the middle of each side, outside the shape
    const c = centroid(pts), n = pts.length;
    return L.map((t, i) => {
      if (!t || (!closed && i >= n - 1) || i >= n) return '';
      const a = pts[i], b = pts[(i + 1) % n], mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2;
      let nx = -(b[1] - a[1]), ny = b[0] - a[0]; const k = Math.hypot(nx, ny) || 1; nx /= k; ny /= k;
      if ((mx - c[0]) * nx + (my - c[1]) * ny < 0) { nx = -nx; ny = -ny; }
      return T(mx + nx * 15, my + ny * 15, t, 'middle', 14, 400);
    }).join('');
  }
  const ngon = (n, r, cx, cy, rot) => Array.from({ length: n }, (_, i) => { const a = (rot == null ? -Math.PI / 2 : rot) + i * 2 * Math.PI / n; return [cx + r * Math.cos(a), cy + r * Math.sin(a)]; });
  const polyShape = (pts, w, h) => (L, S) => svg(w, h, poly(pts), vLabels(pts, L) + sLabels(pts, S, true));
  const arc = (cx, cy, r, a0, a1) => { const p0 = [cx + r * Math.cos(a0), cy + r * Math.sin(a0)], p1 = [cx + r * Math.cos(a1), cy + r * Math.sin(a1)]; return `<path d="M${p0[0].toFixed(1)} ${p0[1].toFixed(1)} A${r} ${r} 0 ${Math.abs(a1 - a0) > Math.PI ? 1 : 0} ${a1 > a0 ? 1 : 0} ${p1[0].toFixed(1)} ${p1[1].toFixed(1)}"/>`; };
  const halfEll = (cx, cy, rx, ry, top, dash) => `<path d="M${cx - rx} ${cy} A${rx} ${ry} 0 0 ${top ? 1 : 0} ${cx + rx} ${cy}"${dash ? ' stroke-dasharray="6 5"' : ''}/>`;
  const arrowHead = (x, y, ang) => { const a = 9, s = 0.45; return `<path d="M${(x - a * Math.cos(ang - s)).toFixed(1)} ${(y - a * Math.sin(ang - s)).toFixed(1)} L${x} ${y} L${(x - a * Math.cos(ang + s)).toFixed(1)} ${(y - a * Math.sin(ang + s)).toFixed(1)}"/>`; };
  const num = (s, d) => { const v = parseFloat(String(s).replace(/[^\d.-]/g, '')); return isFinite(v) ? v : d; };

  // ================================================================== geometric shapes   id: [name, vertex labels (default), side / other labels (default), hint1, hint2, draw]
  const SHAPES = {
    triangle: ['Triangle', 'A, B, C', '', 'Corners', 'Sides (AB, BC, CA)', polyShape([[30, 175], [200, 175], [120, 30]], 230, 205)],
    right: ['Right triangle', 'A, B, C', '', 'Corners', 'Sides (AB, BC, CA)', (L, S) => { const p = [[40, 180], [190, 180], [40, 40]]; return svg(230, 210, poly(p) + '<path d="M40 164 H56 V180"/>', vLabels(p, L) + sLabels(p, S, true)); }],
    square: ['Square', 'A, B, C, D', '5 cm', 'Corners', 'Sides', polyShape([[40, 40], [180, 40], [180, 180], [40, 180]], 220, 220)],
    rect: ['Rectangle', 'A, B, C, D', '8 cm, 4 cm', 'Corners', 'Sides', polyShape([[35, 45], [245, 45], [245, 155], [35, 155]], 280, 200)],
    circle: ['Circle', 'O', 'r', 'Centre', 'Radius', (L, S) => svg(220, 220, '<circle cx="110" cy="110" r="80"/>' + (S[0] ? line([110, 110], [190, 110]) : '') + '<circle cx="110" cy="110" r="2.5" fill="#111"/>', T(110, 124, L[0]) + T(150, 98, S[0], 'middle', 14, 400))],
    semi: ['Semicircle', 'A, O, B', 'r', 'Points', 'Radius', (L, S) => svg(240, 150, '<path d="M30 120 A90 90 0 0 1 210 120 Z"/><circle cx="120" cy="120" r="2.5" fill="#111"/>', T(22, 132, L[0]) + T(120, 136, L[1]) + T(218, 132, L[2]) + T(165, 108, S[0], 'middle', 14, 400))],
    para: ['Parallelogram', 'A, B, C, D', '', 'Corners', 'Sides', polyShape([[30, 160], [190, 160], [240, 50], [80, 50]], 270, 205)],
    trap: ['Trapezium', 'A, B, C, D', '', 'Corners', 'Sides', polyShape([[25, 165], [245, 165], [185, 50], [85, 50]], 270, 210)],
    rhombus: ['Rhombus', 'A, B, C, D', '', 'Corners', 'Sides', polyShape([[130, 25], [225, 110], [130, 195], [35, 110]], 260, 220)],
    pent: ['Pentagon', 'A, B, C, D, E', '', 'Corners', 'Sides', (L, S) => { const p = ngon(5, 85, 120, 118); return svg(240, 230, poly(p), vLabels(p, L) + sLabels(p, S, true)); }],
    hex: ['Hexagon', 'A, B, C, D, E, F', '', 'Corners', 'Sides', (L, S) => { const p = ngon(6, 85, 120, 115); return svg(240, 230, poly(p), vLabels(p, L) + sLabels(p, S, true)); }],
    cube: ['Cube', '', '', 'Corners (8)', 'Edge', (L, S) => {
      const f = [[40, 90], [150, 90], [150, 200], [40, 200]], o = [50, -50], b = f.map(p => [p[0] + o[0], p[1] + o[1]]);
      const body = poly(f) + line(f[0], b[0]) + line(f[1], b[1]) + line(f[2], b[2]) + line(b[0], b[1]) + line(b[1], b[2]) + line(f[3], b[3], 1) + line(b[3], b[0], 1) + line(b[3], b[2], 1);
      return svg(240, 230, body, vLabels(f.concat(b), L, [120, 120], 14) + T(95, 214, S[0], 'middle', 14, 400));
    }],
    cuboid: ['Cuboid', '', 'l, b, h', 'Corners (8)', 'Length, breadth, height', (L, S) => {
      const f = [[30, 95], [190, 95], [190, 185], [30, 185]], o = [55, -45], b = f.map(p => [p[0] + o[0], p[1] + o[1]]);
      const body = poly(f) + line(f[0], b[0]) + line(f[1], b[1]) + line(f[2], b[2]) + line(b[0], b[1]) + line(b[1], b[2]) + line(f[3], b[3], 1) + line(b[3], b[0], 1) + line(b[3], b[2], 1);
      return svg(280, 215, body, vLabels(f.concat(b), L, [140, 115], 14) + T(110, 200, S[0], 'middle', 14, 400) + T(236, 160, S[2], 'start', 14, 400) + T(228, 112, '', '') + T(222, 82, S[1], 'start', 14, 400));
    }],
    cyl: ['Cylinder', '', 'r, h', '', 'Radius, height', (L, S) => svg(220, 230, '<ellipse cx="110" cy="45" rx="65" ry="18"/>' + line([45, 45], [45, 185]) + line([175, 45], [175, 185]) + halfEll(110, 185, 65, 18, false) + halfEll(110, 185, 65, 18, true, 1) + (S[0] ? line([110, 45], [175, 45]) : ''), T(142, 33, S[0], 'middle', 14, 400) + T(190, 115, S[1], 'start', 14, 400))],
    cone: ['Cone', '', 'r, h, l', '', 'Radius, height, slant', (L, S) => svg(220, 230, line([110, 25], [45, 185]) + line([110, 25], [175, 185]) + halfEll(110, 185, 65, 18, false) + halfEll(110, 185, 65, 18, true, 1) + (S[1] ? line([110, 25], [110, 185], 1) : '') + (S[0] ? line([110, 185], [175, 185], 1) : ''), T(142, 175, S[0], 'middle', 14, 400) + T(102, 110, S[1], 'end', 14, 400) + T(156, 98, S[2], 'start', 14, 400))],
    sphere: ['Sphere', 'O', 'r', 'Centre', 'Radius', (L, S) => svg(220, 220, '<circle cx="110" cy="110" r="82"/>' + halfEll(110, 110, 82, 22, false) + halfEll(110, 110, 82, 22, true, 1) + (S[0] ? line([110, 110], [192, 110]) : '') + '<circle cx="110" cy="110" r="2.5" fill="#111"/>', T(110, 96, L[0]) + T(152, 98, S[0], 'middle', 14, 400))],
    angle: ['Angle', 'A, O, B', '50°', 'Points (arm, vertex, arm)', 'Angle (degrees)', (L, S) => {
      const deg = clamp(num(S[0], 50), 5, 175), a = -deg * Math.PI / 180, o = [50, 170], p1 = [230, 170], p2 = [o[0] + 170 * Math.cos(a), o[1] + 170 * Math.sin(a)];
      const minY = Math.min(20, p2[1] - 20), w = Math.max(260, p2[0] + 30), x0 = Math.min(0, p2[0] - 30);
      const body = line(o, p1) + line(o, p2) + arc(o[0], o[1], 34, a, 0);
      const mid = a / 2;
      return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="${x0} ${minY} ${w - x0} ${200 - minY}" width="${w - x0}" height="${200 - minY}"><rect x="${x0}" y="${minY}" width="${w - x0}" height="${200 - minY}" fill="#fff"/><g fill="none" stroke="${INK}" stroke-width="2.2" stroke-linecap="round">${body}</g>${T(o[0] + 54 * Math.cos(mid), o[1] + 54 * Math.sin(mid), S[0], 'middle', 14, 400) + T(p2[0] + 12 * Math.cos(a), p2[1] + 12 * Math.sin(a) - 6, L[0]) + T(o[0] - 12, o[1] + 10, L[1]) + T(p1[0] + 4, p1[1] + 14, L[2])}</svg>`;
    }],
    numline: ['Number line', '0, 10', '', 'From, to', 'Marked numbers', (L, S) => {
      const a = Math.round(num(L[0], 0)), b0 = Math.round(num(L[1], 10)), b = b0 > a ? Math.min(b0, a + 30) : a + 10, n = b - a, x0 = 30, x1 = 370, step = (x1 - x0) / n;
      const marks = S.filter(Boolean).map(v => num(v, NaN)).filter(v => isFinite(v) && v >= a && v <= b);
      let body = line([12, 60], [388, 60]) + arrowHead(392, 60, 0) + arrowHead(8, 60, Math.PI), txt = '';
      for (let i = 0; i <= n; i++) { const x = x0 + i * step; body += line([x, 52], [x, 68]); if (n <= 20 || i % 2 === 0) txt += T(x, 84, String(a + i), 'middle', n > 20 ? 11 : 13, 400); }
      marks.forEach(v => { txt += `<circle cx="${(x0 + (v - a) * step).toFixed(1)}" cy="60" r="5" fill="#111"/>`; });
      return svg(400, 105, body, txt);
    }],
    axes: ['Coordinate axes and grid', '5', '', 'Grid from −n to n', 'Points  x y  (e.g. 2 3; −1 4)', (L, S) => {
      const n = clamp(Math.round(num(L[0], 5)), 1, 12), size = 300, c = 170, u = size / 2 / n;
      let g = '';
      for (let i = -n; i <= n; i++) { const p = c + i * u; g += `<line x1="${(c - size / 2).toFixed(1)}" y1="${p.toFixed(1)}" x2="${(c + size / 2).toFixed(1)}" y2="${p.toFixed(1)}" stroke="#bbb" stroke-width="0.8"/><line x1="${p.toFixed(1)}" y1="${(c - size / 2).toFixed(1)}" x2="${p.toFixed(1)}" y2="${(c + size / 2).toFixed(1)}" stroke="#bbb" stroke-width="0.8"/>`; }
      let body = line([c - size / 2 - 8, c], [c + size / 2 + 12, c]) + arrowHead(c + size / 2 + 14, c, 0) + line([c, c + size / 2 + 8], [c, c - size / 2 - 12]) + arrowHead(c, c - size / 2 - 14, -Math.PI / 2);
      let txt = T(c + size / 2 + 12, c + 14, 'x', 'middle', 15, 700) + T(c + 14, c - size / 2 - 12, 'y', 'middle', 15, 700) + T(c - 9, c + 11, '0', 'middle', 11, 400);
      for (let i = -n; i <= n; i++) { if (!i) continue; txt += T(c + i * u, c + 12, String(i), 'middle', 10, 400) + T(c - 10, c - i * u, String(i), 'end', 10, 400); }
      String(S.join(',')).split(/[;,]/).forEach(pt => { const m = pt.trim().match(/^(-?[\d.]+)\s+(-?[\d.]+)$/); if (!m) return; const x = c + +m[1] * u, y = c - +m[2] * u; txt += `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="4" fill="#111"/>` + T(x + 6, y - 9, '(' + m[1] + ', ' + m[2] + ')', 'start', 11, 400); });
      return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 340 340" width="340" height="340"><rect width="340" height="340" fill="#fff"/>${g}<g fill="none" stroke="${INK}" stroke-width="2" stroke-linecap="round">${body}</g>${txt}</svg>`;
    }],
    clock: ['Clock face', '3:00', '', 'Time on the clock (blank = no hands)', '', (L) => {
      let body = '<circle cx="110" cy="110" r="92"/><circle cx="110" cy="110" r="4" fill="#111"/>', txt = '';
      for (let i = 0; i < 60; i++) { const a = i * Math.PI / 30, r0 = i % 5 ? 86 : 80; body += line([110 + r0 * Math.sin(a), 110 - r0 * Math.cos(a)], [110 + 92 * Math.sin(a), 110 - 92 * Math.cos(a)]); }
      for (let h = 1; h <= 12; h++) { const a = h * Math.PI / 6; txt += T(110 + 66 * Math.sin(a), 110 - 66 * Math.cos(a), String(h), 'middle', 16, 700); }
      const m = String(L.join(':')).match(/(\d{1,2})\s*[:.]\s*(\d{1,2})/);
      if (m) {
        const hh = +m[1] % 12, mm = clamp(+m[2], 0, 59), ah = (hh + mm / 60) * Math.PI / 6, am = mm * Math.PI / 30;
        body += `<line x1="110" y1="110" x2="${(110 + 45 * Math.sin(ah)).toFixed(1)}" y2="${(110 - 45 * Math.cos(ah)).toFixed(1)}" stroke-width="5"/><line x1="110" y1="110" x2="${(110 + 70 * Math.sin(am)).toFixed(1)}" y2="${(110 - 70 * Math.cos(am)).toFixed(1)}" stroke-width="3"/>`;
      }
      return svg(220, 220, body, txt);
    }],
    fcircle: ['Fraction circle', '3/8', '', 'Fraction shaded (e.g. 3/8)', '', (L) => {
      const m = String(L.join('/')).match(/(\d+)\s*\/\s*(\d+)/), d = m ? clamp(+m[2], 1, 24) : 8, n = m ? clamp(+m[1], 0, d) : 3;
      let body = '';
      for (let i = 0; i < d; i++) {
        const a0 = -Math.PI / 2 + i * 2 * Math.PI / d, a1 = a0 + 2 * Math.PI / d, r = 85;
        const p0 = [110 + r * Math.cos(a0), 110 + r * Math.sin(a0)], p1 = [110 + r * Math.cos(a1), 110 + r * Math.sin(a1)];
        body += d === 1 ? `<circle cx="110" cy="110" r="85" fill="${n ? '#c7c7c7' : '#fff'}"/>` : `<path d="M110 110 L${p0[0].toFixed(1)} ${p0[1].toFixed(1)} A85 85 0 0 1 ${p1[0].toFixed(1)} ${p1[1].toFixed(1)} Z" fill="${i < n ? '#c7c7c7' : '#fff'}"/>`;
      }
      return svg(220, 220, body);
    }],
    fbar: ['Fraction bar', '2/5', '', 'Fraction shaded (e.g. 2/5)', '', (L) => {
      const m = String(L.join('/')).match(/(\d+)\s*\/\s*(\d+)/), d = m ? clamp(+m[2], 1, 20) : 5, n = m ? clamp(+m[1], 0, d) : 2, w = 340 / d;
      let body = '';
      for (let i = 0; i < d; i++) body += `<rect x="${(10 + i * w).toFixed(1)}" y="15" width="${w.toFixed(1)}" height="60" fill="${i < n ? '#c7c7c7' : '#fff'}"/>`;
      return svg(360, 90, body);
    }]
  };

  // ================================================================== illustrations (original line drawings)   id: [name, w, h, body, labels [[text x, text y, label, point x, point y, anchor]]]
  const ILL = {
    apple: ['Apple', 200, 200, '<path d="M100 62 C62 38 22 70 34 118 C44 165 80 188 100 172 C120 188 156 165 166 118 C178 70 138 38 100 62 Z"/><path d="M100 62 C100 46 103 36 110 26"/><path d="M106 42 C120 26 140 28 147 35 C136 48 117 51 106 42 Z"/><path d="M60 95 C56 108 58 122 64 132" stroke-width="1.6"/>'],
    banana: ['Banana', 220, 190, '<path d="M40 52 C46 140 122 182 186 140 C190 132 184 126 176 128 C124 152 70 118 60 50 Z"/><path d="M40 52 L34 40 L50 42 L60 50"/><path d="M56 70 C66 118 110 148 160 138" stroke-width="1.5"/>'],
    orange: ['Orange', 200, 200, '<circle cx="100" cy="108" r="70"/><path d="M100 38 C104 30 112 26 120 26"/><path d="M104 34 C118 20 138 22 146 30 C134 42 116 44 104 34 Z"/><g stroke-width="1.4"><circle cx="70" cy="90" r="1.5"/><circle cx="125" cy="80" r="1.5"/><circle cx="90" cy="140" r="1.5"/><circle cx="140" cy="125" r="1.5"/><circle cx="60" cy="125" r="1.5"/><circle cx="110" cy="112" r="1.5"/></g>'],
    fish: ['Fish', 220, 180, '<path d="M28 90 C60 40 132 40 164 90 C132 140 60 140 28 90 Z"/><path d="M164 90 L198 58 L190 90 L198 122 Z"/><circle cx="60" cy="82" r="5" fill="#111"/><path d="M84 66 C96 82 96 100 84 116"/><path d="M96 52 C108 34 130 36 138 54"/><path d="M104 128 C112 142 126 144 132 134"/><path d="M110 78 C116 82 116 88 110 92 M126 84 C132 88 132 94 126 98" stroke-width="1.5"/>'],
    bird: ['Bird', 220, 190, '<path d="M60 100 C60 70 90 56 118 66 C150 76 170 100 196 96 C180 120 158 138 120 140 C84 142 60 128 60 100 Z"/><circle cx="62" cy="76" r="24"/><path d="M40 72 L18 80 L40 86"/><circle cx="56" cy="70" r="3.5" fill="#111"/><path d="M98 92 C118 84 146 92 158 110 C134 118 110 112 98 92 Z"/><path d="M104 140 L98 168 M120 140 L124 168 M90 168 L106 168 M116 168 L132 168"/>'],
    cat: ['Cat', 200, 220, '<circle cx="100" cy="72" r="44"/><path d="M64 46 L58 12 L86 32 M136 46 L142 12 L114 32"/><circle cx="84" cy="66" r="5" fill="#111"/><circle cx="116" cy="66" r="5" fill="#111"/><path d="M96 82 L104 82 L100 88 Z" fill="#111"/><path d="M100 88 C96 96 88 96 86 92 M100 88 C104 96 112 96 114 92"/><path d="M76 84 L44 78 M76 90 L44 94 M124 84 L156 78 M124 90 L156 94" stroke-width="1.4"/><path d="M70 110 C50 140 52 196 76 204 L124 204 C148 196 150 140 130 110"/><path d="M124 204 C160 204 176 180 166 150" /><path d="M88 204 L88 180 M112 204 L112 180"/>'],
    rabbit: ['Rabbit', 200, 230, '<ellipse cx="80" cy="44" rx="13" ry="38"/><ellipse cx="120" cy="44" rx="13" ry="38"/><circle cx="100" cy="100" r="36"/><circle cx="87" cy="94" r="4" fill="#111"/><circle cx="113" cy="94" r="4" fill="#111"/><path d="M96 108 L104 108 L100 113 Z" fill="#111"/><path d="M100 113 L100 120 M100 120 C94 126 88 124 86 120 M100 120 C106 126 112 124 114 120"/><ellipse cx="100" cy="178" rx="52" ry="44"/><circle cx="152" cy="190" r="10"/><ellipse cx="78" cy="220" rx="18" ry="7"/><ellipse cx="122" cy="220" rx="18" ry="7"/>'],
    butterfly: ['Butterfly', 220, 190, '<path d="M108 90 C80 30 30 24 26 56 C22 88 60 100 108 96 Z"/><path d="M112 90 C140 30 190 24 194 56 C198 88 160 100 112 96 Z"/><path d="M106 100 C70 104 44 130 56 152 C68 172 98 150 106 112 Z"/><path d="M114 100 C150 104 176 130 164 152 C152 172 122 150 114 112 Z"/><ellipse cx="110" cy="104" rx="6" ry="44" fill="#fff"/><path d="M106 62 C100 40 90 30 80 26 M114 62 C120 40 130 30 140 26"/><circle cx="64" cy="58" r="10" stroke-width="1.5"/><circle cx="156" cy="58" r="10" stroke-width="1.5"/>'],
    flower: ['Flower', 200, 230, '<g>' + Array.from({ length: 6 }, (_, i) => `<ellipse cx="100" cy="52" rx="16" ry="30" transform="rotate(${i * 60} 100 86)"/>`).join('') + '</g><circle cx="100" cy="86" r="16" fill="#fff"/><path d="M100 102 L100 222"/><path d="M100 170 C80 150 56 152 46 162 C62 178 84 178 100 170 Z"/><path d="M100 190 C120 170 144 172 154 182 C138 198 116 198 100 190 Z"/>'],
    leafL: ['Leaf (labelled)', 320, 220, '<path d="M60 170 C70 90 140 30 250 30 C250 120 180 180 80 172 Z"/><path d="M40 196 L60 170 L230 48"/><path d="M110 132 L104 96 M140 110 L138 70 M170 88 L174 52 M120 126 L160 136 M150 104 L196 106 M180 82 L220 74" stroke-width="1.5"/>', [[290, 120, 'Leaf blade', 214, 110, 'middle'], [128, 205, 'Petiole', 50, 184, 'start'], [270, 20, 'Midrib', 240, 40, 'middle'], [40, 70, 'Vein', 106, 100, 'middle']]],
    plant: ['Parts of a plant', 320, 300, '<path d="M20 200 H300" stroke-dasharray="3 4"/><path d="M160 200 L160 70"/><path d="M160 150 C130 130 100 134 90 146 C110 162 138 162 160 150 Z"/><path d="M160 120 C190 100 220 104 230 116 C210 132 182 132 160 120 Z"/><g>' + Array.from({ length: 5 }, (_, i) => `<ellipse cx="160" cy="34" rx="11" ry="20" transform="rotate(${i * 72} 160 54)"/>`).join('') + '</g><circle cx="160" cy="54" r="10" fill="#fff"/><path d="M160 200 L160 240 M160 215 L130 250 M160 222 L192 256 M160 240 L150 280 M130 250 L120 272 M192 256 L204 276 M145 232 L120 236" stroke-width="1.8"/>',
      [[60, 40, 'Flower', 146, 48, 'middle'], [270, 160, 'Leaf', 216, 114, 'middle'], [60, 110, 'Stem', 160, 96, 'middle'], [270, 260, 'Root', 192, 256, 'middle']]],
    tree: ['Tree', 220, 240, '<path d="M95 230 L100 150 L82 128 M100 150 L118 126 M120 230 L116 150"/><path d="M95 230 H122"/><path d="M60 140 C30 140 24 100 48 90 C40 60 70 40 92 52 C100 26 140 26 148 52 C176 44 196 70 180 92 C204 104 192 142 162 140 C150 160 120 156 110 146 C96 158 70 156 60 140 Z"/>'],
    body: ['Human body', 300, 300, '<circle cx="150" cy="44" r="26"/><path d="M150 70 L150 80"/><path d="M118 82 H182 L190 170 H110 Z"/><path d="M118 84 L88 150 L80 176 M182 84 L212 150 L220 176"/><path d="M122 170 L116 286 M178 170 L184 286 M150 170 L150 190 M104 286 H124 M176 286 H196"/>',
      [[40, 44, 'Head', 124, 44, 'middle'], [260, 120, 'Chest', 176, 120, 'middle'], [40, 140, 'Arm', 96, 134, 'middle'], [260, 240, 'Leg', 182, 240, 'middle'], [40, 220, 'Hand', 80, 176, 'middle']]],
    heart: ['Heart', 320, 280, '<path d="M160 250 C110 215 62 180 62 130 C62 96 88 74 116 78 C136 81 150 94 160 110 C170 94 184 81 204 78 C232 74 258 96 258 130 C258 180 210 215 160 250 Z"/><path d="M150 80 C148 46 170 30 200 34 C224 38 232 56 232 72" stroke-width="8" stroke-opacity=".25"/><path d="M150 80 C148 46 170 30 200 34 C224 38 232 56 232 72"/><path d="M118 80 L114 30"/><path d="M160 112 C160 150 166 190 160 250" stroke-width="1.6"/><path d="M70 140 C110 150 210 150 250 140" stroke-width="1.6"/>',
      [[40, 30, 'Vena cava', 114, 40, 'middle'], [290, 20, 'Aorta', 214, 36, 'middle'], [40, 115, 'Right atrium', 100, 112, 'middle'], [285, 108, 'Left atrium', 222, 112, 'middle'], [50, 225, 'Right ventricle', 120, 190, 'middle'], [275, 228, 'Left ventricle', 200, 190, 'middle']]],
    eye: ['Eye', 320, 200, '<path d="M40 100 C90 40 230 40 280 100 C230 160 90 160 40 100 Z"/><circle cx="160" cy="100" r="40"/><circle cx="160" cy="100" r="16" fill="#111"/><circle cx="170" cy="90" r="4" fill="#fff" stroke="none"/><path d="M70 72 L60 58 M100 56 L94 40 M130 48 L128 32 M160 46 L160 30 M190 48 L192 32 M220 56 L226 40 M250 72 L260 58" stroke-width="1.6"/>',
      [[160, 186, 'Pupil', 160, 106, 'middle'], [290, 160, 'Iris', 194, 112, 'middle'], [40, 22, 'Eyelash', 94, 42, 'middle'], [290, 40, 'Eyelid', 250, 80, 'middle']]],
    cell: ['Plant cell', 330, 240, '<rect x="60" y="30" width="210" height="180" rx="14"/><rect x="68" y="38" width="194" height="164" rx="10" stroke-width="1.4"/><path d="M120 70 C150 56 220 60 230 90 C240 130 210 170 160 168 C112 166 100 120 120 70 Z" stroke-width="1.6"/><circle cx="92" cy="170" r="18" fill="#e5e5e5"/><circle cx="92" cy="170" r="6" fill="#111"/><g stroke-width="1.5"><ellipse cx="90" cy="72" rx="12" ry="7"/><ellipse cx="246" cy="180" rx="12" ry="7"/><ellipse cx="246" cy="60" rx="12" ry="7"/><ellipse cx="150" cy="190" rx="12" ry="7"/></g>',
      [[20, 14, 'Cell wall', 62, 40, 'start'], [310, 14, 'Cell membrane', 262, 52, 'end'], [20, 226, 'Nucleus', 82, 180, 'start'], [310, 120, 'Vacuole', 232, 110, 'end'], [310, 226, 'Chloroplast', 254, 186, 'end']]],
    sunearth: ['Sun, Earth and Moon', 340, 200, '<circle cx="70" cy="100" r="40"/>' + Array.from({ length: 12 }, (_, i) => { const a = i * Math.PI / 6; return `<line x1="${(70 + 48 * Math.cos(a)).toFixed(1)}" y1="${(100 + 48 * Math.sin(a)).toFixed(1)}" x2="${(70 + 62 * Math.cos(a)).toFixed(1)}" y2="${(100 + 62 * Math.sin(a)).toFixed(1)}"/>`; }).join('') + '<circle cx="220" cy="100" r="30"/><path d="M200 86 C210 80 214 92 224 88 C232 84 236 96 230 104 C222 112 210 104 204 112 M226 120 C232 116 240 118 244 112" stroke-width="1.6"/><path d="M300 64 A20 20 0 1 0 300 104 A15 15 0 1 1 300 64 Z"/><ellipse cx="220" cy="100" rx="90" ry="40" stroke-dasharray="4 5" stroke-width="1.2"/>',
      [[70, 184, 'Sun', 70, 162, 'middle'], [220, 160, 'Earth', 220, 130, 'middle'], [300, 140, 'Moon', 296, 106, 'middle']]],
    water: ['Water cycle', 360, 260, '<circle cx="50" cy="44" r="22"/><path d="M50 10 V4 M50 84 V78 M16 44 H10 M90 44 H84 M26 20 L22 16 M74 20 L78 16 M26 68 L22 72 M74 68 L78 72"/><path d="M180 70 C170 50 194 36 210 46 C218 28 252 30 256 52 C276 50 286 70 270 82 H186 C170 82 168 72 180 70 Z"/><path d="M200 92 L194 108 M220 92 L214 108 M240 92 L234 108 M260 92 L254 108 M210 116 L204 132 M230 116 L224 132 M250 116 L244 132" stroke-width="1.6"/><path d="M230 230 L290 150 L350 230"/><path d="M10 230 C30 222 50 238 70 230 C90 222 110 238 130 230 C150 222 170 238 190 230 M10 246 C30 238 50 254 70 246 C90 238 110 254 130 246 C150 238 170 254 190 246"/><path d="M100 210 C100 170 120 120 170 86" stroke-dasharray="6 5"/><path d="M162 82 L172 85 L166 94"/><path d="M300 180 C280 210 240 222 200 224"/><path d="M208 218 L198 224 L208 230"/>',
      [[60, 180, 'Evaporation', 104, 180, 'middle'], [230, 18, 'Condensation', 230, 40, 'middle'], [320, 110, 'Precipitation', 258, 112, 'middle'], [150, 200, 'Collection', 150, 226, 'middle']]],
    magnet: ['Magnets', 320, 200, '<path d="M40 40 H90 V120 C90 150 140 150 140 120 V40 H190 V120 C190 210 40 210 40 120 Z"/><path d="M40 70 H90 M140 70 H190"/><rect x="220" y="80" width="90" height="34"/><path d="M265 80 V114"/>', null, T(65, 56, 'N', 'middle', 18) + T(165, 56, 'S', 'middle', 18) + T(242, 97, 'N', 'middle', 18) + T(288, 97, 'S', 'middle', 18)],
    circuit: ['Bulb circuit', 320, 240, '<path d="M60 60 H140 M180 60 H260 V180 H190 M150 180 H60 V60"/><path d="M140 40 V80 M150 50 V70 M160 40 V80 M170 50 V70" stroke-width="2.6"/><path d="M140 60 H130 M170 60 H180"/><circle cx="60" cy="120" r="18" fill="#fff"/><path d="M48 132 C52 112 68 112 72 132 M54 124 L66 124" stroke-width="1.6"/><path d="M150 180 L184 166"/><circle cx="150" cy="180" r="3.5" fill="#111"/><circle cx="190" cy="180" r="3.5" fill="#111"/>',
      [[150, 18, 'Battery', 155, 38, 'middle'], [20, 172, 'Bulb', 52, 136, 'start'], [170, 220, 'Switch', 168, 176, 'middle'], [290, 120, 'Wire', 260, 120, 'end']]],
    thermo: ['Thermometer', 140, 260, '<path d="M58 30 A12 12 0 0 1 82 30 V190 A26 26 0 1 1 58 190 Z"/><circle cx="70" cy="210" r="17" fill="#111"/><rect x="65" y="110" width="10" height="90" fill="#111" stroke="none"/>' + Array.from({ length: 9 }, (_, i) => `<line x1="84" y1="${(40 + i * 18).toFixed(1)}" x2="${i % 2 ? 94 : 100}" y2="${(40 + i * 18).toFixed(1)}" stroke-width="1.5"/>`).join(''), null, T(108, 40, '100', 'start', 11, 400) + T(108, 112, '60', 'start', 11, 400) + T(108, 184, '20', 'start', 11, 400)],
    beaker: ['Beaker and test tube', 300, 230, '<path d="M40 30 H150 M48 30 V200 C48 210 52 214 62 214 H128 C138 214 142 210 142 200 V30 M40 30 C44 30 48 26 48 22"/><path d="M48 120 C70 114 90 126 142 118 V200 C142 210 138 214 128 214 H62 C52 214 48 210 48 200 Z" fill="#e5e5e5"/>' + Array.from({ length: 5 }, (_, i) => `<line x1="48" y1="${(60 + i * 30).toFixed(1)}" x2="66" y2="${(60 + i * 30).toFixed(1)}" stroke-width="1.5"/>`).join('') + '<path d="M210 30 V190 A20 20 0 0 0 250 190 V30"/><path d="M204 30 H256"/><path d="M210 140 H250 V190 A20 20 0 0 1 210 190 Z" fill="#e5e5e5"/>', null, T(95, 228, 'Beaker', 'middle', 13, 400) + T(230, 226, 'Test tube', 'middle', 13, 400)],
    house: ['House', 240, 220, '<path d="M30 100 L120 30 L210 100"/><rect x="50" y="90" width="140" height="110"/><rect x="100" y="140" width="40" height="60"/><rect x="64" y="110" width="28" height="26"/><rect x="148" y="110" width="28" height="26"/><path d="M78 110 V136 M64 123 H92 M162 110 V136 M148 123 H176"/><rect x="160" y="40" width="18" height="34"/>'],
    umbrella: ['Umbrella', 220, 220, '<path d="M20 100 C30 40 190 40 200 100 C186 90 168 90 156 100 C144 90 124 90 110 100 C96 90 76 90 64 100 C52 90 34 90 20 100 Z"/><path d="M110 46 V30 M110 100 V180 C110 200 84 200 84 182"/>']
  };
  function illSvg(id, mode) {   // mode: 'show' | 'blank' (lines for the students to write) | 'none'
    const d = ILL[id], [, w, h, body, labels, extra] = d;
    let lab = '';
    if (labels && mode !== 'none') labels.forEach(([tx, ty, t, px, py, a]) => {
      const txt = mode === 'blank' ? '__________' : t;
      lab += `<line x1="${px}" y1="${py}" x2="${tx}" y2="${ty + (ty > py ? -9 : 9)}" stroke="${INK}" stroke-width="1.2"/><circle cx="${px}" cy="${py}" r="2.2" fill="${INK}"/>` + T(tx, ty, txt, a === 'start' || a === 'end' ? a : 'middle', 13, 400);
    });
    return svg(w, h, body, (extra || '') + lab);
  }

  // ================================================================== state and drawer
  const D = { el: null, t: null, tab: 'shapes', pick: null, opts: {}, book: null, figs: null, figsSid: '', fq: '', fsel: -1, fshow: 40, ft: 'all', mine: null, busy: '', draw: null };
  const b64svg = s => 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(s)));
  const svgSize = s => { const m = s.match(/viewBox="([-\d.]+) ([-\d.]+) ([\d.]+) ([\d.]+)"/); return m ? [+m[3], +m[4]] : [4, 3]; };
  const list = () => (D.t.get() || []).slice();
  function setList(L, soon) {
    D.t.set(L);
    clearTimeout(setList.t);
    const go = () => { D.t.ctx.refresh(); paintMini(); };
    if (soon) setList.t = setTimeout(go, 220); else go();
  }
  function addImg(src, iw, ih, cap, w) {
    const L = list();
    if (L.length >= 8) { D.t.ctx.toast('A question can have up to 8 pictures.', 'warn'); return; }
    L.push({ id: uid(), src, iw: Math.round(iw) || 4, ih: Math.round(ih) || 3, w: w || 45, align: 'center', cap: cap || '', rot: 0, flip: false, border: false });
    setList(L);
    D.t.ctx.toast('Picture added to the question. Change its size and place below.', 'ok');
    paint();
    const at = D.el && D.el.querySelector('.sbpi-att'); if (at) at.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  const FTYPES = [['all', '🧩', 'All'], ['shape', '📐', 'Shapes'], ['diagram', '🔬', 'Diagrams'], ['chart', '📊', 'Charts'], ['table', '▦', 'Tables'], ['photo', '🖼', 'Pictures']];
  const FNAME = { shape: 'Shape', diagram: 'Diagram', chart: 'Chart', table: 'Table', photo: 'Picture' };
  const miniTable = (rows, nr, nc) => `<table class="sbpi-mt">${rows.slice(0, nr).map(r => `<tr>${r.slice(0, nc).map(c => `<td>${esc(String(c).slice(0, 14))}</td>`).join('')}</tr>`).join('')}</table>`;
  const figThumb = f => f.rows ? `<span class="sbpi-th-tbl">${miniTable(f.rows, 4, 4)}</span>` : `<img src="${f.svg ? b64svg(f.svg) : esc(f.src)}" alt="" loading="lazy">`;
  const figBig = f => f.rows ? `<div class="sbpi-bigtbl"><table>${f.rows.map((r, i) => `<tr>${r.map(c => `<${f.head && i === 0 ? 'th' : 'td'}>${esc(c)}</${f.head && i === 0 ? 'th' : 'td'}>`).join('')}</tr>`).join('')}</table></div>` : `<img src="${f.svg ? b64svg(f.svg) : esc(f.src)}" alt="${esc(f.cap)}">`;
  const tablesOf = () => (D.t.getTables ? D.t.getTables() : []) || [];
  const TABS = [['shapes', '📐', 'Geometric shapes'], ['ill', '🍎', 'Illustrations'], ['figs', '🧩', 'Book figures'], ['book', '📘', 'Textbook pictures'], ['mine', '🗂', 'My uploads'], ['up', '⬆', 'Upload'], ['draw', '✏️', 'Draw']];
  function open(t) {
    D.t = t; D.pick = null;
    close(true);
    const o = document.createElement('div');
    o.id = 'sbpi'; o.className = 'sbpi';
    o.innerHTML = '<div class="sbpi-back" data-pi="close"></div><aside class="sbpi-box" role="dialog" aria-label="Pictures for this question"></aside>';
    document.body.appendChild(o); D.el = o;
    document.documentElement.classList.add('sbpi-open');
    o.addEventListener('click', onClick); o.addEventListener('input', onInput); o.addEventListener('change', onChange);
    document.addEventListener('keydown', onKey);
    paint();
  }
  function close(quiet) {
    const o = document.getElementById('sbpi'); if (o) o.remove();
    document.removeEventListener('keydown', onKey);
    document.documentElement.classList.remove('sbpi-open');
    D.el = null; D.draw = null;
    if (!quiet && D.t) { clearTimeout(setList.t); D.t.ctx.refresh(); }
  }
  const onKey = e => { if (e.key === 'Escape' && D.el) close(); };

  function paint() {
    if (!D.el) return;
    const box = D.el.querySelector('.sbpi-box'), keep = (box.querySelector('.sbpi-body') || {}).scrollTop || 0;
    box.innerHTML = `<header class="sbpi-head"><div><small>🖼 Pictures and drawings</small><b>${esc(D.t.title)}</b></div><button type="button" class="sbpm-btn sm main" data-pi="close">✓ Done</button></header>
      <div class="sbpi-body"><div class="sbpi-q" id="sbpi-mini"></div>
      <nav class="sbpi-tabs">${TABS.map(([id, ic, n]) => `<button type="button" class="${D.tab === id ? 'on' : ''}" data-pitab="${id}"><span>${ic}</span>${n}</button>`).join('')}</nav>
      <section class="sbpi-pane">${pane()}</section>
      <section class="sbpi-att"><h4>Pictures in this question <span>${list().length}</span></h4>${attached()}</section>
      ${tablesOf().length ? `<section class="sbpi-att"><h4>Tables in this question <span>${tablesOf().length}</span></h4>${tablesOf().map((m, i) => `<div class="sbpi-tbl-att"><span>${esc(m.cap || 'Table')} · ${m.rows.length} rows</span><button type="button" class="sbpm-x rm" data-pitblrm="${i}">Remove</button></div>`).join('')}</section>` : ''}
      ${D.t.ctx.aspHtml ? `<section class="sbpi-att sbpi-asp"><h4>✍️ Answer space under this question</h4><p class="sbpm-dim">Ruled or dotted lines, blank space, a box or a grid for the students to write or draw in.</p>${D.t.ctx.aspHtml()}</section>` : ''}</div>`;
    box.querySelector('.sbpi-body').scrollTop = keep;
    paintMini();
    if (D.tab === 'draw') mountDraw();
  }
  function paintMini() {
    const m = D.el && D.el.querySelector('#sbpi-mini'); if (!m) return;
    const html = D.t.ctx.preview ? D.t.ctx.preview(list(), D.t.q) : '';
    m.innerHTML = html ? `<small>How it looks on the paper</small><div class="pp sbpi-pp">${html}</div>` : '';
  }
  const needSignIn = what => `<div class="sbpi-sign"><p>🔐 Sign in to ${what}. Your pictures are kept in your account on the server, so they print on any device.</p><p class="sbpm-dim">Geometric shapes and illustrations work without signing in.</p><button type="button" class="sbpm-btn sm" data-pi="signin">Sign in</button></div>`;
  function pane() {
    const ctx = D.t.ctx;
    if (D.tab === 'shapes' || D.tab === 'ill') {
      const lib = D.tab === 'shapes' ? SHAPES : ILL;
      const cfg = D.pick && lib[D.pick] ? config() : '';
      const tiles = Object.keys(lib).map(id => `<button type="button" class="sbpi-tile ${D.pick === id ? 'on' : ''}" data-pipick="${id}" title="${esc(lib[id][0])}"><img src="${b64svg(D.tab === 'shapes' ? shapeSvg(id, true) : illSvg(id, 'show'))}" alt=""><small>${esc(lib[id][0])}</small></button>`).join('');
      return cfg + `<p class="sbpm-dim">${D.tab === 'shapes' ? 'Tap a shape, type its labels, then add it to the question.' : 'Simple line drawings that print clearly in black and white. Labelled drawings can show the labels, or blank lines for the students to fill in.'}</p><div class="sbpi-grid">${tiles}</div>`;
    }
    if (D.tab === 'figs') {
      if (!ctx.cls || !ctx.sid) return '<p class="sbpm-dim">Choose the class and subject first (Step 1).</p>';
      if (D.figsSid !== ctx.sid) { D.figs = null; D.fsel = -1; D.fq = ''; D.fshow = 40; D.ft = 'all'; }
      if (D.figs === null) { loadFigs(); return '<div class="sbpm-load">Opening the figures of the book…</div>'; }
      if (D.figs === 'err') return '<p class="sbpm-dim">The book figures could not be loaded. Check the internet connection and try again.</p><button type="button" class="sbpm-x" data-pi="figs-retry">Try again</button>';
      if (!D.figs.length) return `<div class="sbpi-sign"><p>🧩 The ${esc(ctx.sname || 'this subject')} book has no drawn figures, tables or charts in SpaceBook data.</p><p class="sbpm-dim">Use a geometric shape or an illustration, upload a photo of the textbook figure, or draw one.</p></div>`;
      const cnt = { all: D.figs.length }; D.figs.forEach(f => { cnt[f.k] = (cnt[f.k] || 0) + 1; });
      const q = D.fq.trim().toLowerCase(), rows = [];
      D.figs.forEach((f, i) => { if ((D.ft === 'all' || f.k === D.ft) && (!q || (f.cap + ' ' + f.q + ' ' + f.ch + ' ' + (f.rows ? f.rows.slice(0, 4).map(r => r.join(' ')).join(' ') : '')).toLowerCase().includes(q))) rows.push(i); });
      const sel = D.fsel >= 0 && D.figs[D.fsel] ? D.figs[D.fsel] : null;
      const chips = FTYPES.filter(([id]) => id === 'all' || cnt[id]).map(([id, ic, n]) => `<button type="button" class="${D.ft === id ? 'on' : ''}" data-pift="${id}">${ic} ${n} <i>${cnt[id] || 0}</i></button>`).join('');
      const detail = sel ? `<div class="sbpi-fig"><div class="sbpi-figpv ${sel.rows ? 'tbl' : ''}">${figBig(sel)}</div>
        <div class="sbpi-figmeta"><b>${esc(sel.cap || (sel.rows ? 'Table from the book' : 'Figure from the book'))}</b><small>${esc([FNAME[sel.k] || '', sel.ch, sel.pg !== '' && sel.pg != null ? 'page ' + sel.pg : ''].filter(Boolean).join(' · '))}</small></div>
        <div class="sbpi-figq"><small>Questions that fit this ${sel.rows ? 'table' : 'figure'}</small>${(sel.qs || []).map((t, k) => `<div class="sbpi-fq"><span>${esc(t)}</span><button type="button" class="sbpm-btn sm main" data-pifig="${D.fsel}" data-pifq="${k}">+ ${sel.rows ? 'Table' : 'Figure'} and this question</button></div>`).join('')}</div>
        <div class="sbpi-acts"><button type="button" class="sbpm-btn sm ghost" data-pifig="${D.fsel}" data-pifq="-1">+ Add the ${sel.rows ? 'table' : 'figure'} only</button></div></div>` : '';
      return `<p class="sbpm-dim">${D.figs.length} item${D.figs.length > 1 ? 's' : ''} from the ${esc(ctx.sname || '')} book: figures, charts, tables and pictures. Tap one to see its questions.</p>
        <nav class="sbpi-ftypes">${chips}</nav>
        <input class="sbpm-in" type="search" data-pifq-search="1" value="${esc(D.fq)}" placeholder="Search (e.g. cell, triangle, cat, population)">
        ${detail}<div class="sbpi-grid photo">${rows.slice(0, D.fshow).map(i => { const f = D.figs[i]; return `<button type="button" class="sbpi-tile ${D.fsel === i ? 'on' : ''}" data-pifsel="${i}" title="${esc(f.cap)}">${figThumb(f)}<small>${esc(f.cap || f.q || FNAME[f.k] || 'Figure')}</small></button>`; }).join('')}</div>
        ${rows.length > D.fshow ? `<div class="sbpi-acts"><button type="button" class="sbpm-btn sm ghost" data-pi="figs-more">Show more (${rows.length - D.fshow} left)</button></div>` : ''}${rows.length ? '' : '<p class="sbpm-dim">Nothing matches that search or type.</p>'}`;
    }
    if (D.tab === 'book') {
      if (!ctx.cls || !ctx.sid) return '<p class="sbpm-dim">Choose the class and subject first (Step 1).</p>';
      if (D.book === null) { loadBook(); return '<div class="sbpm-load">Looking for pictures in the book…</div>'; }
      if (D.book === 'err') return '<p class="sbpm-dim">The textbook pictures could not be loaded. Check the internet connection and try again.</p><button type="button" class="sbpm-x" data-pi="book-retry">Try again</button>';
      if (!D.book.length) return `<div class="sbpi-sign"><p>📘 The books of <b>${esc(ctx.sname || 'this subject')}</b> have no pictures in SpaceBook yet.</p><p class="sbpm-dim">Use a geometric shape or an illustration, upload a picture (a photo of the textbook diagram works), or draw one.</p></div>`;
      return `<p class="sbpm-dim">${D.book.length} picture${D.book.length > 1 ? 's' : ''} from the ${esc(ctx.sname || '')} book. Tap one to add it.</p><div class="sbpi-grid photo">${D.book.map((m, i) => `<button type="button" class="sbpi-tile" data-pibook="${i}" title="${esc(m.cap)}"><img src="${esc(m.src)}" alt="" loading="lazy"><small>${esc(m.cap)}</small></button>`).join('')}</div>`;
    }
    if (D.tab === 'mine') {
      if (ctx.signedIn() === false) return needSignIn('keep your own pictures');
      if (D.mine === null) { loadMine(); return '<div class="sbpm-load">Opening your pictures…</div>'; }
      if (D.mine === 'signin') return needSignIn('keep your own pictures');
      if (D.mine === 'err') return '<p class="sbpm-dim">Your pictures could not be loaded. Check the internet connection.</p><button type="button" class="sbpm-x" data-pi="mine-retry">Try again</button>';
      if (!D.mine.length) return '<p class="sbpm-dim">No pictures yet. Upload a picture or draw one: it is kept here for every paper.</p><div class="sbpi-acts"><button type="button" class="sbpm-btn sm" data-pitab="up">⬆ Upload a picture</button><button type="button" class="sbpm-btn sm ghost" data-pitab="draw">✏️ Draw</button></div>';
      return `<p class="sbpm-dim">${D.mine.length} picture${D.mine.length > 1 ? 's' : ''} in your account. Tap one to add it.</p><div class="sbpi-grid photo">${D.mine.map((m, i) => `<div class="sbpi-tile mine"><button type="button" data-pimine="${i}"><img src="${esc(m.url)}" alt="" loading="lazy"></button><button type="button" class="sbpi-del" data-pidel="${i}" title="Delete from my uploads">🗑</button></div>`).join('')}</div>`;
    }
    if (D.tab === 'up') {
      if (ctx.signedIn() === false) return needSignIn('upload pictures');
      return `<div class="sbpi-up"><label class="sbpi-drop">${D.busy === 'up' ? '<b>Uploading…</b>' : '<b>📁 Choose a picture</b><small>PNG, JPG, WEBP or GIF · up to 4 MB · made smaller on this device first</small>'}<input type="file" accept="image/png,image/jpeg,image/webp,image/gif" data-pifile="1" ${D.busy ? 'disabled' : ''}></label>
        <label class="sbpi-drop cam"><b>📷 Take a photo</b><small>A textbook diagram or the board, with the camera</small><input type="file" accept="image/*" capture="environment" data-pifile="1" ${D.busy ? 'disabled' : ''}></label></div>`;
    }
    if (D.tab === 'draw') {
      if (ctx.signedIn() === false) return needSignIn('save drawings');
      const tool = (D.draw && D.draw.tool) || 'pen', col = (D.draw && D.draw.col) || '#111111', size = (D.draw && D.draw.size) || 4;
      const tb = (id, ic, n) => `<button type="button" class="${tool === id ? 'on' : ''}" data-pitool="${id}" title="${n}">${ic}</button>`;
      return `<div class="sbpi-drawbar">${tb('pen', '✏️', 'Pen')}${tb('line', '╱', 'Line')}${tb('rect', '▭', 'Rectangle')}${tb('circle', '◯', 'Circle')}${tb('text', 'T', 'Text')}${tb('eraser', '🧽', 'Eraser')}
          <span class="sbpi-cols">${['#111111', '#1d4ed8', '#b91c1c', '#15803d'].map(c => `<button type="button" class="${col === c ? 'on' : ''}" data-picol="${c}" style="--c:${c}" title="Colour"></button>`).join('')}</span>
          <select data-pisize="1" title="Thickness">${[2, 4, 7, 12].map(n => `<option value="${n}" ${+size === n ? 'selected' : ''}>${n} px</option>`).join('')}</select>
          <button type="button" data-pi="undo" title="Undo">↶</button><button type="button" data-pi="clear" title="Clear">🗑</button></div>
        <canvas class="sbpi-canvas" width="900" height="600"></canvas>
        <div class="sbpi-acts"><button type="button" class="sbpm-btn sm main" data-pi="draw-save" ${D.busy ? 'disabled' : ''}>${D.busy === 'draw' ? 'Saving…' : '💾 Save drawing and add it'}</button><small class="sbpm-dim">Saved as a picture in My uploads.</small></div>`;
    }
    return '';
  }
  function shapeSvg(id, thumb) {
    const s = SHAPES[id], o = (!thumb && D.opts[id]) || {};
    return s[5](splitL(o.l != null ? o.l : s[1]), splitL(o.s != null ? o.s : s[2]));
  }
  function config() {
    if (D.tab === 'shapes') {
      const s = SHAPES[D.pick], o = D.opts[D.pick] || {};
      return `<div class="sbpi-cfg"><div class="sbpi-cfg-pv"><img src="${b64svg(shapeSvg(D.pick))}" alt=""></div><div class="sbpi-cfg-f"><b>${esc(s[0])}</b>
        ${s[3] ? `<label>${esc(s[3])}<input class="sbpm-in" data-pil="l" value="${esc(o.l != null ? o.l : s[1])}" placeholder="separate with commas"></label>` : ''}
        ${s[4] ? `<label>${esc(s[4])}<input class="sbpm-in" data-pil="s" value="${esc(o.s != null ? o.s : s[2])}" placeholder="separate with commas (leave empty for none)"></label>` : ''}
        <button type="button" class="sbpm-btn sm main" data-pi="add-lib">＋ Add to the question</button></div></div>`;
    }
    const d = ILL[D.pick], mode = (D.opts[D.pick] || {}).mode || 'show';
    return `<div class="sbpi-cfg"><div class="sbpi-cfg-pv"><img src="${b64svg(illSvg(D.pick, mode))}" alt=""></div><div class="sbpi-cfg-f"><b>${esc(d[0])}</b>
      ${d[4] ? `<label>Labels<select class="sbpm-in" data-pimode="1"><option value="show" ${mode === 'show' ? 'selected' : ''}>Show the labels</option><option value="blank" ${mode === 'blank' ? 'selected' : ''}>Blank lines (students label it)</option><option value="none" ${mode === 'none' ? 'selected' : ''}>No labels</option></select></label>` : ''}
      <button type="button" class="sbpm-btn sm main" data-pi="add-lib">＋ Add to the question</button></div></div>`;
  }
  const ALIGN = [['left', '⇤', 'Left'], ['center', '↔', 'Centre'], ['right', '⇥', 'Right'], ['float-left', '◧', 'Beside the text, left'], ['float-right', '◨', 'Beside the text, right']];
  function attached() {
    const L = list();
    if (!L.length) return '<p class="sbpm-dim">No pictures yet. Choose one above.</p>';
    return `<ol class="sbpi-list">${L.map((m, i) => `<li data-piat="${i}"><div class="sbpi-th"><img src="${esc(m.src)}" alt="" style="transform:${m.rot ? 'rotate(' + m.rot + 'deg)' : ''}${m.flip ? ' scaleX(-1)' : ''}"></div>
      <div class="sbpi-ed"><label class="sbpi-w">Size <input type="range" min="10" max="100" step="5" value="${m.w || 45}" data-pif="w"><output>${m.w || 45}%</output></label>
        <div class="sbpi-al">${ALIGN.map(([a, ic, n]) => `<button type="button" class="${(m.align || 'center') === a ? 'on' : ''}" data-pial="${a}" title="${n}">${ic}</button>`).join('')}</div>
        <input class="sbpm-in" data-pif="cap" value="${esc(m.cap || '')}" placeholder="Caption (optional), e.g. Fig. 1" maxlength="120">
        <div class="sbpi-tools"><button type="button" data-pido="rot" title="Rotate 90°">↻</button><button type="button" class="${m.flip ? 'on' : ''}" data-pido="flip" title="Flip">⇋</button><button type="button" class="${m.border ? 'on' : ''}" data-pido="border" title="Border">▢</button>
          <button type="button" data-pido="up" ${i ? '' : 'disabled'} title="Move up">↑</button><button type="button" data-pido="down" ${i < L.length - 1 ? '' : 'disabled'} title="Move down">↓</button><button type="button" class="rm" data-pido="rm" title="Remove from the question">✕</button></div></div></li>`).join('')}</ol>`;
  }

  // ================================================================== server
  async function loadFigs() {
    const sid = D.t.ctx.sid;
    D.figsSid = sid;
    try {
      const r = await fetch('content/book_figures/' + encodeURIComponent(sid) + '.json?v=20261125b', { cache: 'default' });
      if (r.status === 404) D.figs = [];
      else if (!r.ok) throw new Error('bad');
      else { const j = await r.json(); D.figs = (j && Array.isArray(j.figs)) ? j.figs : []; }
    } catch (e) { D.figs = D.figsSid === sid ? 'err' : D.figs; }
    if (D.tab === 'figs') paint();
  }
  async function loadBook() {
    const c = D.t.ctx, j = await c.api('bookImages', undefined, '&cls=' + encodeURIComponent(c.cls) + '&sid=' + encodeURIComponent(c.sid));
    D.book = j && j.ok ? (j.images || []) : 'err';
    if (D.tab === 'book') paint();
  }
  async function loadMine() {
    const j = await D.t.ctx.api('images');
    D.mine = j && j.ok ? (j.images || []) : (j && j.signIn ? 'signin' : 'err');
    if (D.tab === 'mine') paint();
  }
  async function upload(dataUrl, cap, w) {
    const j = await D.t.ctx.api('uploadImage', { data: dataUrl });
    if (j && j.ok && j.image) {
      if (Array.isArray(D.mine)) D.mine = [j.image].concat(D.mine.filter(x => x.id !== j.image.id));
      addImg(j.image.url, j.image.w, j.image.h, cap || '', w);
      return true;
    }
    if (j && j.signIn) { D.t.ctx.toast('Sign in to upload pictures.', 'warn'); D.mine = 'signin'; }
    else D.t.ctx.toast((j && j.error) || 'The picture could not be uploaded. Check the internet connection and try again.', 'warn');
    return false;
  }
  function shrink(file, max) {
    return new Promise((ok, no) => {
      if (!/^image\//.test(file.type)) return no(new Error('Choose a picture file.'));
      if (file.size > 25 * 1024 * 1024) return no(new Error('This picture is too large.'));
      const r = new FileReader();
      r.onerror = () => no(new Error('That picture could not be read.'));
      r.onload = () => {
        const img = new Image();
        img.onerror = () => no(new Error('That picture could not be read.'));
        img.onload = () => {
          const k = Math.min(1, max / Math.max(img.width, img.height)), c = document.createElement('canvas');
          c.width = Math.max(1, Math.round(img.width * k)); c.height = Math.max(1, Math.round(img.height * k));
          const g = c.getContext('2d');
          const png = /png|gif/.test(file.type);
          if (!png) { g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height); }
          g.drawImage(img, 0, 0, c.width, c.height);
          ok(c.toDataURL(png ? 'image/png' : 'image/jpeg', .88));
        };
        img.src = String(r.result);
      };
      r.readAsDataURL(file);
    });
  }

  // ================================================================== drawing pad
  function mountDraw() {
    const cv = D.el.querySelector('.sbpi-canvas'); if (!cv) return;
    const st = D.draw = Object.assign({ tool: 'pen', col: '#111111', size: 4, undo: [], img: null }, D.draw || {});
    const g = cv.getContext('2d');
    g.fillStyle = '#fff'; g.fillRect(0, 0, cv.width, cv.height);
    if (st.img) g.putImageData(st.img, 0, 0);
    st.cv = cv; st.g = g;
    const at = e => { const r = cv.getBoundingClientRect(); return [(e.clientX - r.left) * cv.width / r.width, (e.clientY - r.top) * cv.height / r.height]; };
    let down = null, base = null;
    const pen = () => { g.strokeStyle = st.tool === 'eraser' ? '#fff' : st.col; g.fillStyle = st.col; g.lineWidth = st.tool === 'eraser' ? st.size * 4 : st.size; g.lineCap = 'round'; g.lineJoin = 'round'; };
    const snap = () => { st.undo.push(g.getImageData(0, 0, cv.width, cv.height)); if (st.undo.length > 30) st.undo.shift(); };
    cv.onpointerdown = e => {
      e.preventDefault(); const p = at(e);
      if (st.tool === 'text') {
        const t = prompt('Text to write on the drawing', ''); if (!t) return;
        snap(); pen(); g.font = `${Math.max(16, st.size * 6)}px Arial, sans-serif`; g.textBaseline = 'middle'; g.fillText(t, p[0], p[1]); st.img = g.getImageData(0, 0, cv.width, cv.height); return;
      }
      cv.setPointerCapture && cv.setPointerCapture(e.pointerId);
      snap(); down = p; base = g.getImageData(0, 0, cv.width, cv.height); pen();
      if (st.tool === 'pen' || st.tool === 'eraser') { g.beginPath(); g.moveTo(p[0], p[1]); g.lineTo(p[0] + .1, p[1] + .1); g.stroke(); }
    };
    cv.onpointermove = e => {
      if (!down) return; e.preventDefault(); const p = at(e); pen();
      if (st.tool === 'pen' || st.tool === 'eraser') { g.lineTo(p[0], p[1]); g.stroke(); return; }
      g.putImageData(base, 0, 0); g.beginPath();
      if (st.tool === 'line') { g.moveTo(down[0], down[1]); g.lineTo(p[0], p[1]); }
      if (st.tool === 'rect') g.rect(down[0], down[1], p[0] - down[0], p[1] - down[1]);
      if (st.tool === 'circle') { const rx = Math.abs(p[0] - down[0]) / 2, ry = Math.abs(p[1] - down[1]) / 2; g.ellipse((p[0] + down[0]) / 2, (p[1] + down[1]) / 2, Math.max(rx, 1), Math.max(ry, 1), 0, 0, Math.PI * 2); }
      g.stroke();
    };
    cv.onpointerup = cv.onpointercancel = () => { if (!down) return; down = null; st.img = g.getImageData(0, 0, cv.width, cv.height); };
  }
  function drawBlank(st) {   // the drawing's part with ink, a little margin around it, so the picture has no wide empty border
    const { cv, g } = st, d = g.getImageData(0, 0, cv.width, cv.height).data;
    let x0 = cv.width, y0 = cv.height, x1 = -1, y1 = -1;
    for (let y = 0; y < cv.height; y += 2) for (let x = 0; x < cv.width; x += 2) { const k = (y * cv.width + x) * 4; if (d[k] < 245 || d[k + 1] < 245 || d[k + 2] < 245) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; } }
    if (x1 < 0) return null;
    const m = 16; x0 = Math.max(0, x0 - m); y0 = Math.max(0, y0 - m); x1 = Math.min(cv.width, x1 + m); y1 = Math.min(cv.height, y1 + m);
    const c = document.createElement('canvas'); c.width = x1 - x0; c.height = y1 - y0;
    const cg = c.getContext('2d'); cg.fillStyle = '#fff'; cg.fillRect(0, 0, c.width, c.height); cg.drawImage(cv, x0, y0, c.width, c.height, 0, 0, c.width, c.height);
    return c.toDataURL('image/png');
  }

  // ================================================================== events
  function edit(i, fn, soon) { const L = list(); if (!L[i]) return; fn(L[i], L); setList(L, soon); }
  function onClick(e) {
    const b = e.target.closest('button,[data-pi]'); if (!b || b.disabled) return;
    const d = b.dataset, li = b.closest('[data-piat]'), i = li ? +li.dataset.piat : -1;
    if (d.pi === 'close') return close();
    if (d.pitab) { D.tab = d.pitab; D.pick = null; return paint(); }
    if (d.pipick) { D.pick = D.pick === d.pipick ? null : d.pipick; paint(); const c = D.el.querySelector('.sbpi-pane'); if (c) c.scrollIntoView({ block: 'nearest' }); return; }
    if (d.pi === 'add-lib' && D.pick) {
      const s = D.tab === 'shapes' ? shapeSvg(D.pick) : illSvg(D.pick, (D.opts[D.pick] || {}).mode || 'show'), [w, h] = svgSize(s);
      return addImg(b64svg(s), w, h, '', D.tab === 'shapes' ? 35 : 40);
    }
    if (d.pift != null) { D.ft = d.pift; D.fsel = -1; D.fshow = 40; return paint(); }
    if (d.pitblrm != null) { const L = tablesOf().slice(); L.splice(+d.pitblrm, 1); D.t.setTables(L); return paint(); }
    if (d.pifsel != null) { D.fsel = D.fsel === +d.pifsel ? -1 : +d.pifsel; return paint(); }
    if (d.pifig != null) {
      const f = D.figs && D.figs[+d.pifig]; if (!f) return;
      const k = +d.pifq, txt = k >= 0 && f.qs ? f.qs[k] : '';
      if (f.rows) {
        if (!D.t.setTables) return;
        const L = tablesOf().concat([{ id: uid(), cap: f.cap || '', rows: f.rows, head: f.head ? 1 : 0 }]);
        D.t.setTables(L); D.t.ctx.toast('Table added to the question.', 'ok'); paint();
      } else addImg(f.svg ? b64svg(f.svg) : f.src, f.w, f.h, '', f.w >= f.h * 2.2 ? 70 : 50);
      if (txt && D.t.setQ) { D.t.setQ(txt); D.t.q = txt; paintMini(); D.t.ctx.toast('Figure and question added.', 'ok'); }
      return;
    }
    if (d.pi === 'figs-more') { D.fshow += 40; return paint(); }
    if (d.pi === 'figs-retry') { D.figs = null; return paint(); }
    if (d.pibook != null) { const m = D.book[+d.pibook]; if (m) addImg(m.src, m.w, m.h, '', 60); return; }
    if (d.pimine != null) { const m = D.mine[+d.pimine]; if (m) addImg(m.url, m.w, m.h, '', 55); return; }
    if (d.pidel != null) {
      const m = D.mine[+d.pidel]; if (!m || !confirm('Delete this picture from My uploads?\n\nA paper that already uses it will no longer show it.')) return;
      D.t.ctx.api('deleteImage', { id: m.id }).then(j => { if (j && j.ok) { D.mine = D.mine.filter(x => x.id !== m.id); D.t.ctx.toast('Picture deleted.', 'ok'); paint(); } else D.t.ctx.toast((j && j.error) || 'Could not delete.', 'warn'); });
      return;
    }
    if (d.pi === 'signin') { close(); return D.t.ctx.signIn(); }
    if (d.pi === 'book-retry') { D.book = null; return paint(); }
    if (d.pi === 'mine-retry') { D.mine = null; return paint(); }
    if (d.pitool) { D.draw = Object.assign(D.draw || {}, { tool: d.pitool }); D.el.querySelectorAll('[data-pitool]').forEach(x => x.classList.toggle('on', x === b)); return; }
    if (d.picol) { D.draw = Object.assign(D.draw || {}, { col: d.picol }); D.el.querySelectorAll('[data-picol]').forEach(x => x.classList.toggle('on', x === b)); return; }
    if (d.pi === 'undo' && D.draw && D.draw.undo.length) { const im = D.draw.undo.pop(); D.draw.g.putImageData(im, 0, 0); D.draw.img = im; return; }
    if (d.pi === 'clear' && D.draw && D.draw.g) { D.draw.undo.push(D.draw.g.getImageData(0, 0, D.draw.cv.width, D.draw.cv.height)); D.draw.g.fillStyle = '#fff'; D.draw.g.fillRect(0, 0, D.draw.cv.width, D.draw.cv.height); D.draw.img = null; return; }
    if (d.pi === 'draw-save' && D.draw && D.draw.g) {
      const url = drawBlank(D.draw); if (!url) { D.t.ctx.toast('Draw something first.', 'warn'); return; }
      D.busy = 'draw'; paint();
      return upload(url, '', 50).then(ok => { D.busy = ''; if (ok) { D.draw.img = null; D.draw.undo = []; } paint(); });
    }
    if (i >= 0 && d.pial) return edit(i, m => { m.align = d.pial; }), paint();
    if (i >= 0 && d.pido) {
      const a = d.pido;
      edit(i, (m, L) => {
        if (a === 'rot') m.rot = ((+m.rot || 0) + 90) % 360;
        if (a === 'flip') m.flip = !m.flip;
        if (a === 'border') m.border = !m.border;
        if (a === 'up' && i > 0) { L.splice(i - 1, 0, L.splice(i, 1)[0]); }
        if (a === 'down' && i < L.length - 1) { L.splice(i + 1, 0, L.splice(i, 1)[0]); }
        if (a === 'rm') L.splice(i, 1);
      });
      return paint();
    }
  }
  function onInput(e) {
    const t = e.target, d = t.dataset, li = t.closest('[data-piat]'), i = li ? +li.dataset.piat : -1;
    if (d.pifqSearch) { D.fq = t.value; D.fshow = 40; clearTimeout(onInput.ft); onInput.ft = setTimeout(() => { paint(); const el = D.el && D.el.querySelector('[data-pifq-search]'); if (el) { el.focus(); el.setSelectionRange(el.value.length, el.value.length); } }, 250); return; }
    if (i >= 0 && d.pif === 'w') { const o = li.querySelector('output'); if (o) o.textContent = t.value + '%'; return edit(i, m => { m.w = clamp(+t.value || 45, 10, 100); }, true); }
    if (i >= 0 && d.pif === 'cap') return edit(i, m => { m.cap = t.value.slice(0, 120); }, true);
    if (d.pil && D.pick) {
      D.opts[D.pick] = Object.assign({}, D.opts[D.pick] || {}, { [d.pil]: t.value });
      const pv = D.el.querySelector('.sbpi-cfg-pv img'); if (pv) pv.src = b64svg(shapeSvg(D.pick));
    }
  }
  function onChange(e) {
    const t = e.target, d = t.dataset;
    if (d.asp && D.t.ctx.aspSet) { D.t.ctx.aspSet(d.asp, d.aspf, t.value); return paint(); }
    if (d.pimode && D.pick) { D.opts[D.pick] = { mode: t.value }; const pv = D.el.querySelector('.sbpi-cfg-pv img'); if (pv) pv.src = b64svg(illSvg(D.pick, t.value)); return; }
    if (d.pisize) { D.draw = Object.assign(D.draw || {}, { size: +t.value || 4 }); return; }
    if (d.pifile && t.files && t.files[0]) {
      const f = t.files[0]; t.value = '';
      D.busy = 'up'; paint();
      shrink(f, 1600).then(url => upload(url, '', 60), err => { D.t.ctx.toast(err.message, 'warn'); }).then(() => { D.busy = ''; paint(); });
    }
  }

  window.SBPaperImg = { open, close, shapes: () => Object.keys(SHAPES), illustrations: () => Object.keys(ILL) };
})();
