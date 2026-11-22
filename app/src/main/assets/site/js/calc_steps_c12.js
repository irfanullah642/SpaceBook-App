/* Class 12 Physics and Chemistry (KPTBB): the exercise numericals solved step by step in the board layout of Mathematics, and
 * reachable from the page view (owner fix #53, 2026-11-04: "whenever such a mathematical question comes ... solve it as you solve
 * the detailed step-by-step answer in Mathematics, in the written solution and in the animated solution").
 *
 * The page books CLS12_BOOKS.phys / .chem are built lazily by js/class12_page_adapter.js from PHYS_12_DATA / CHEM_12_DATA, and a
 * printed numerical there was a plain paragraph with no Ans. The worked answers live in the exercise banks (js/class12_exercise_banks.js
 * + js/phys12_exercise_banks.js / chem12_exercise_banks.js: record ids like phys12-u12-numericals-01, with sourceReferences to the
 * question's paragraph). This file wraps the lazy page book: the paragraph of each bank numerical becomes a question {t:'q', solId},
 * and CLS6_SOLUTIONS[solId] holds given {m} / req / steps [{en, m}] written here by hand (js/sb_solve.js board() draws Given /
 * Required / Step n / ✓ box, js/vr_auto.js animates the same lines). A numerical without a hand-written record keeps the bank's
 * worked sentences. The book's printed answer and the bank's notes on misprints stay in the steps.
 * Loaded after js/class12_page_adapter.js and the two exercise-bank files. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  const LIB = window.CLS12_BOOKS;
  if (!LIB) return;
  const X = String.raw;
  const W = {};                                   // bank id -> {given, req, steps}
  const put = (id, given, req, steps) => { W[id] = {given: {en: '', m: given}, req, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]}))}; };

  // ---------------- Physics Unit 11 Electrostatics (bank of js/phys12_unit11_study.js) ----------------
  put('phys12-u11-numerical-01', X`q_1=26e,\quad q_2=e=1.6\times10^{-19}\ \text{C},\quad r=1\times10^{-12}\ \text{m}`, 'The force of attraction F.', [
    ['Coulomb’s law:', X`F=k\frac{(26e)e}{r^2}=\frac{9\times10^9\times26\times(1.6\times10^{-19})^2}{(1\times10^{-12})^2}`],
    ['Opposite charges attract:', X`F=6\times10^{-3}\ \text{N}`]]);
  put('phys12-u11-numerical-02', X`+2\ \mu\text{C},\ -3\ \mu\text{C},\ +4\ \mu\text{C at the corners},\ a=10\ \text{cm}`, 'The resultant force on the 4 μC charge.', [
    ['Repulsion from +2 μC:', X`F_1=\frac{9\times10^9\times2\times10^{-6}\times4\times10^{-6}}{0.10^2}=7.2\ \text{N}`],
    ['Attraction towards −3 μC:', X`F_2=\frac{9\times10^9\times3\times10^{-6}\times4\times10^{-6}}{0.10^2}=10.8\ \text{N}`],
    ['One force points away, the other towards, so the angle between them is 120°:', X`F=\sqrt{7.2^2+10.8^2+2(7.2)(10.8)\cos120^\circ}=\sqrt{90.72}`],
    ['The book prints 15.7 N (it uses 60°); with the stated charges:', X`F=9.52\ \text{N}`]]);
  put('phys12-u11-numerical-03', X`q=\pm2\times10^{-7}\ \text{C},\quad d=15\ \text{cm},\quad r=0.075\ \text{m}`, 'E at the midpoint and the force on a proton.', [
    ['Both fields point from + to − and add:', X`E=\frac{2kq}{r^2}=\frac{2\times9\times10^9\times2\times10^{-7}}{0.075^2}=6.4\times10^5\ \text{N/C}`],
    ['Force on a proton:', X`F=eE=1.6\times10^{-19}\times6.4\times10^5=1.024\times10^{-13}\ \text{N}`],
    ['Both from the + charge to the − charge (AB):', X`0.64\times10^6\ \text{N/C},\quad 1.024\times10^{-13}\ \text{N}`]]);
  put('phys12-u11-numerical-04', X`q_1=15\times10^{-10}\ \text{C},\ q_2=13\times10^{-10}\ \text{C},\ r_i=0.12\ \text{m},\ r_f=0.08\ \text{m}`, 'The work done in bringing them 4 cm closer.', [
    ['Work = change in potential energy:', X`W=kq_1q_2\left(\frac1{r_f}-\frac1{r_i}\right)`],
    ['Substitute:', X`W=9\times10^9\times15\times10^{-10}\times13\times10^{-10}\left(\frac1{0.08}-\frac1{0.12}\right)=1.755\times10^{-8}\times4.167`],
    ['Result:', X`W=7.31\times10^{-8}\ \text{J}`]]);
  put('phys12-u11-numerical-05', X`Q=14\ \mu\text{C},\quad R=0.3\ \text{m}`, 'The potential at the surface, inside, and 0.2 m from the surface.', [
    ['(a) Surface:', X`V=\frac{kQ}{R}=\frac{9\times10^9\times14\times10^{-6}}{0.3}=42\times10^4\ \text{V}`],
    ['(b) Inside E = 0, so V is the same:', X`V=42\times10^4\ \text{V}`],
    ['(c) r = 0.3 + 0.2 = 0.5 m:', X`V=\frac{9\times10^9\times14\times10^{-6}}{0.5}=25.2\times10^4\ \text{V}`]]);
  put('phys12-u11-numerical-06', X`W=280\ \text{J},\quad q=2\ \text{C},\quad V_i=-12\ \text{V}`, 'The potential V.', [
    ['Work done = q × potential difference:', X`280=2[V-(-12)]`],
    ['Divide by 2:', X`V+12=140`],
    ['Result:', X`V=128\ \text{V}`]]);
  put('phys12-u11-numerical-07', X`E=26\ \text{N/C},\quad V=13\ \text{J/C}`, 'The distance r and the charge q.', [
    ['V = kq/r and E = kq/r², so:', X`r=\frac{V}{E}=\frac{13}{26}=0.50\ \text{m}`],
    ['Charge:', X`q=\frac{Vr}{k}=\frac{13\times0.50}{9\times10^9}`],
    ['Result:', X`q=0.722\times10^{-9}\ \text{C}`]]);
  put('phys12-u11-numerical-08', X`q_1=+8\ \mu\text{C at }x=0,\quad q_2=-4\ \mu\text{C at }x=10\ \text{cm}`, 'The point where V = 0.', [
    ['V = 0 needs:', X`\frac{8}{x}=\frac{4}{10-x}\ \text{(between the charges)}`],
    ['Solve:', X`8(10-x)=4x\Rightarrow80=12x\Rightarrow x=6.67\ \text{cm}`],
    ['From the 8 μC charge and from the −4 μC charge (the book writes μF):', X`6.67\ \text{cm},\quad 3.33\ \text{cm}`]]);
  put('phys12-u11-numerical-09', X`v_0=29\times10^5\ \text{m/s},\quad E=80\ \text{N/C},\quad m_e=9.11\times10^{-31}\ \text{kg}`, 'The distance s before it stops.', [
    ['The electric force removes all its K.E.:', X`\tfrac12mv_0^2=eEs\Rightarrow s=\frac{mv_0^2}{2eE}`],
    ['Substitute:', X`s=\frac{9.11\times10^{-31}\times(2.9\times10^6)^2}{2\times1.6\times10^{-19}\times80}`],
    ['Result:', X`s=0.299\ \text{m}`]]);
  put('phys12-u11-numerical-10', X`C_1=4,\ C_2=6,\ C_3=8\ \mu\text{F (series)},\quad V=250\ \text{V}`, 'Total capacitance, charge and P.D. on each.', [
    ['(i)', X`\frac1{C}=\frac14+\frac16+\frac18=\frac{13}{24}\Rightarrow C=1.846\ \mu\text{F}`],
    ['(ii) Same charge on each:', X`Q=CV=1.846\times250=461.5\ \mu\text{C}`],
    ['(iii) V = Q/C:', X`V_1=115.4\ \text{V},\quad V_2=76.9\ \text{V},\quad V_3=57.7\ \text{V}`],
    ['Results (the book rounds to 1.84 μF and 460 μC):', X`1.846\ \mu\text{F},\ 461.5\ \mu\text{C},\ 115\ \text{V},\ 76.9\ \text{V},\ 57.7\ \text{V}`]]);
  put('phys12-u11-numerical-11', X`2\ \mu\text{F}\parallel5\ \mu\text{F},\ \text{in series with }3\ \mu\text{F},\ V=6\ \text{V}`, 'The charge on the 5 μF capacitor.', [
    ['Parallel pair, then series:', X`C_p=2+5=7\ \mu\text{F},\quad C=\frac{3\times7}{3+7}=2.1\ \mu\text{F}`],
    ['Charge from the battery:', X`Q=CV=2.1\times6=12.6\ \mu\text{C}`],
    ['Voltage on the pair:', X`V_p=\frac{12.6}{7}=1.8\ \text{V}`],
    ['The book writes 9 μF; the unit of charge is μC:', X`Q_5=5\times1.8=9\ \mu\text{C}`]]);
  put('phys12-u11-numerical-12', X`C_1=6\ \mu\text{F at }120\ \text{V},\quad C_2=4\ \mu\text{F uncharged}`, 'The common P.D.', [
    ['Charge on the first capacitor:', X`Q=C_1V_1=6\times120=720\ \mu\text{C}`],
    ['Joined in parallel, the charge is shared over 10 μF:', X`V=\frac{720}{6+4}`],
    ['Result:', X`V=72\ \text{V}`]]);

  // ---------------- Physics Unit 12 Current electricity ----------------
  put('phys12-u12-numericals-01', X`\varepsilon=12.8\ \text{V},\quad I=3.2\ \text{A},\quad t=5\ \text{min}=300\ \text{s}`, 'The resistance R and the charge Q.', [
    ['Ohm’s law:', X`R=\frac{\varepsilon}{I}=\frac{12.8}{3.2}=4\ \Omega`],
    ['Charge = current × time:', X`Q=It=3.2\times300=960\ \text{C}`],
    ['The book prints 1200 C, which would need 6.25 min; with the data:', X`R=4\ \Omega,\quad Q=960\ \text{C}`]]);
  put('phys12-u12-numericals-02', X`V=120\ \text{V},\quad P_1=40\ \text{W},\quad P_2=60\ \text{W}`, 'The filament resistance of each bulb.', [
    ['From P = V²/R:', X`R=\frac{V^2}{P}`],
    ['40 W bulb:', X`R_1=\frac{120^2}{40}=360\ \Omega`],
    ['60 W bulb:', X`R_2=\frac{120^2}{60}=240\ \Omega`],
    ['At the same voltage the smaller power has the larger resistance:', X`R_{40\,W}=360\ \Omega>R_{60\,W}=240\ \Omega`]]);
  put('phys12-u12-numericals-03', X`R_0=0.125\ \Omega\ \text{at }20^\circ\text{C},\quad \alpha=-0.0005\ \text{K}^{-1},\quad t=85^\circ\text{C}`, 'The resistance at 85 °C.', [
    ['Temperature dependence:', X`R=R_0[1+\alpha(t-t_0)]=0.125[1+(-0.0005)(85-20)]`],
    ['', X`R=0.125\times0.9675=0.121\ \Omega`],
    ['Result:', X`R\approx0.12\ \Omega`]]);
  put('phys12-u12-numericals-04', X`L=10\ \text{m},\quad d=2\ \text{mm}\ (r=1\times10^{-3}\ \text{m}),\quad \rho=2.63\times10^{-8}\ \Omega\,\text{m}`, 'The resistance R.', [
    ['Cross-section area:', X`A=\pi r^2=\pi(1\times10^{-3})^2=3.14\times10^{-6}\ \text{m}^2`],
    ['R = ρL/A:', X`R=\frac{2.63\times10^{-8}\times10}{3.14\times10^{-6}}`],
    ['Result (printed 0.0838 Ω):', X`R=0.0837\ \Omega`]]);
  put('phys12-u12-numericals-05', X`\varepsilon=12\ \text{V},\quad r=0.012\ \Omega,\quad I=100\ \text{A}`, 'The terminal voltage, R, P_ε, P_R and P_r.', [
    ['Terminal voltage:', X`V=\varepsilon-Ir=12-100\times0.012=10.8\ \text{V}`],
    ['Load resistance:', X`R=\frac{V}{I}=\frac{10.8}{100}=0.108\ \Omega`],
    ['Power of the source:', X`P_\varepsilon=\varepsilon I=12\times100=1200\ \text{W}`],
    ['Power in the load and inside the battery (the book leaves out P_R):', X`P_R=I^2R=1080\ \text{W},\quad P_r=I^2r=120\ \text{W}`],
    ['Results:', X`10.8\ \text{V},\ 0.108\ \Omega,\ 1200\ \text{W},\ 1080\ \text{W},\ 120\ \text{W}`]]);
  put('phys12-u12-numericals-06', X`P=10\ \text{W},\quad R=120\ \Omega`, 'The rated current I.', [
    ['From P = I²R:', X`I=\sqrt{\frac{P}{R}}=\sqrt{\frac{10}{120}}=\sqrt{0.0833}`],
    ['Result:', X`I=0.289\ \text{A}`]]);
  put('phys12-u12-numericals-07', X`R=50\ \Omega,\quad V=100\ \text{V},\quad t=1\ \text{h}=3600\ \text{s}`, 'The power and the energy.', [
    ['(a) Power:', X`P=\frac{V^2}{R}=\frac{100^2}{50}=200\ \text{W}`],
    ['(b) Energy:', X`E=Pt=200\times3600=7.2\times10^5\ \text{J}=0.72\ \text{MJ}`],
    ['Results:', X`200\ \text{W},\quad 0.72\ \text{MJ}`]]);
  put('phys12-u12-numericals-08', X`\varepsilon=120\ \text{V},\quad R=1000\ \Omega,\quad r=0.01\ \Omega`, 'The current I.', [
    ['Single loop:', X`I=\frac{\varepsilon}{R+r}=\frac{120}{1000.01}`],
    ['Result:', X`I=0.120\ \text{A}=120\ \text{mA}`]]);
  put('phys12-u12-numericals-09', X`\varepsilon_1=24\ \text{V}\ (r_1=0.1\ \Omega),\ \varepsilon_2=6\ \text{V}\ (r_2=0.9\ \Omega)\ \text{opposed},\ R=8\ \Omega`, 'The terminal voltage of each cell.', [
    ['The cells oppose each other; current in the loop:', X`I=\frac{24-6}{8+0.1+0.9}=\frac{18}{9}=2\ \text{A}`],
    ['The 24 V cell is giving current:', X`V_1=\varepsilon_1-Ir_1=24-2(0.1)=23.8\ \text{V}`],
    ['The 6 V cell is being charged:', X`V_2=\varepsilon_2+Ir_2=6+2(0.9)=7.8\ \text{V}`],
    ['Results:', X`23.8\ \text{V},\quad 7.8\ \text{V}`]]);
  put('phys12-u12-numericals-10', X`\varepsilon=15.0\ \text{V},\quad r=5.00\ \Omega,\quad R_1=100\ \Omega,\quad R_2=300\ \Omega`, 'The current in R₁.', [
    ['The ideal voltmeter takes no current; R₁ and R₂ are in parallel:', X`R_p=\frac{100\times300}{100+300}=75\ \Omega`],
    ['Current from the source:', X`I=\frac{\varepsilon}{R_p+r}=\frac{15}{80}=0.1875\ \text{A}`],
    ['Voltage across the pair:', X`V=IR_p=0.1875\times75=14.06\ \text{V}`],
    ['Current in R₁ (the book prints 0.01406 A, a misplaced decimal point):', X`I_1=\frac{14.06}{100}=0.141\ \text{A}`]]);
  put('phys12-u12-numericals-11', X`P=Q=R=75\ \Omega`, 'The fourth arm S.', [
    ['Balanced bridge:', X`\frac{P}{Q}=\frac{R}{S}\Rightarrow S=\frac{QR}{P}`],
    ['Result:', X`S=\frac{75\times75}{75}=75\ \Omega`]]);

  // ---------------- Physics Unit 13 Electromagnetism ----------------
  put('phys12-u13-numericals-01', X`I=10\ \text{A},\quad B=5\times10^{-5}\ \text{T},\quad \mu_0=4\pi\times10^{-7}`, 'The distance r.', [
    ['Field of a long wire:', X`B=\frac{\mu_0I}{2\pi r}\Rightarrow r=\frac{\mu_0I}{2\pi B}`],
    ['Substitute:', X`r=\frac{4\pi\times10^{-7}\times10}{2\pi\times5\times10^{-5}}=\frac{2\times10^{-6}}{5\times10^{-5}}`],
    ['Result:', X`r=0.04\ \text{m}`]]);
  put('phys12-u13-numericals-02', X`N=1000,\quad l=0.5\ \text{m},\quad B=2.5\times10^{-3}\ \text{T}`, 'The current I.', [
    ['Turns per metre:', X`n=\frac{N}{l}=\frac{1000}{0.5}=2000\ \text{m}^{-1}`],
    ['B = μ₀nI:', X`I=\frac{B}{\mu_0n}=\frac{2.5\times10^{-3}}{4\pi\times10^{-7}\times2000}=0.99`],
    ['Result:', X`I\approx1\ \text{A}`]]);
  put('phys12-u13-numericals-03', X`B=0.1\ \text{T},\quad F=2\times10^{-12}\ \text{N},\quad q=1.6\times10^{-19}\ \text{C},\quad v\perp B`, 'The speed v.', [
    ['F = qvB:', X`v=\frac{F}{qB}=\frac{2\times10^{-12}}{1.6\times10^{-19}\times0.1}`],
    ['Result:', X`v=1.25\times10^8\approx1.3\times10^8\ \text{m/s}`]]);
  put('phys12-u13-numericals-04', X`K=8\ \text{MeV},\quad B=2.5\ \text{T},\quad m_p=1.67\times10^{-27}\ \text{kg}`, 'The force on the proton and the radius of its path.', [
    ['Energy in joules:', X`K=8\times10^6\times1.6\times10^{-19}=1.28\times10^{-12}\ \text{J}`],
    ['Speed from K = ½mv²:', X`v=\sqrt{\frac{2K}{m}}=\sqrt{\frac{2\times1.28\times10^{-12}}{1.67\times10^{-27}}}=3.92\times10^7\ \text{m/s}`],
    ['(a) Force (the book writes “electron”; the particle is the proton):', X`F=qvB=1.6\times10^{-19}\times3.92\times10^7\times2.5=1.6\times10^{-11}\ \text{N}`],
    ['(b) Radius (the book rounds to 0.17 m):', X`r=\frac{mv}{qB}=\frac{1.67\times10^{-27}\times3.92\times10^7}{1.6\times10^{-19}\times2.5}=0.16\ \text{m}`]]);
  put('phys12-u13-numericals-05', X`B=10\ \text{mT},\quad r=6\ \text{cm},\quad m_e=9.11\times10^{-31}\ \text{kg}`, 'The time period T.', [
    ['T does not depend on the speed or radius:', X`T=\frac{2\pi m}{qB}`],
    ['Substitute:', X`T=\frac{2\pi\times9.11\times10^{-31}}{1.6\times10^{-19}\times10\times10^{-3}}`],
    ['Result:', X`T=3.6\times10^{-9}\ \text{s}=3.6\ \text{ns}`]]);
  put('phys12-u13-numericals-06', X`N=250,\quad A=6.0\times4.0\ \text{cm}^2,\quad B=0.25\ \text{T},\quad \tau_{max}=0.20\ \text{N m}`, 'The current I.', [
    ['Area:', X`A=0.06\times0.04=2.4\times10^{-3}\ \text{m}^2`],
    ['τ_max = NIAB:', X`I=\frac{\tau}{NAB}=\frac{0.20}{250\times2.4\times10^{-3}\times0.25}=\frac{0.20}{0.15}`],
    ['Result (the book prints 1.5 A; the data give):', X`I=1.33\ \text{A}`]]);
  put('phys12-u13-numericals-07', X`B=0.105\ \text{T},\quad E=2.00\times10^5\ \text{V/m}`, 'The speed of the electron.', [
    ['Zero net force: electric force = magnetic force:', X`eE=evB\Rightarrow v=\frac{E}{B}`],
    ['Result:', X`v=\frac{2.00\times10^5}{0.105}=1.9\times10^6\ \text{m/s}`]]);
  put('phys12-u13-numericals-08', X`I_g=10\ \text{mA},\quad R_g=100\ \Omega,\quad I=100\ \text{A}`, 'The shunt resistance R_s.', [
    ['Shunt in parallel:', X`R_s=\frac{I_gR_g}{I-I_g}=\frac{0.01\times100}{100-0.01}`],
    ['Result:', X`R_s\approx0.01\ \Omega\ \text{(in parallel)}`]]);
  put('phys12-u13-numericals-09', X`I_g=5\ \text{mA},\quad R_g=100\ \Omega,\quad V=20\ \text{V}`, 'The series resistance R_h.', [
    ['Series resistance:', X`R_h=\frac{V}{I_g}-R_g=\frac{20}{5\times10^{-3}}-100=4000-100`],
    ['Result (the book prints 1900 Ω, which gives a 10 V range):', X`R_h=3900\ \Omega\ \text{(in series)}`]]);
  put('phys12-u13-numericals-10', X`d=10\ \text{cm},\quad I=8\ \text{A (opposite)},\quad r=0.05\ \text{m}`, 'The field halfway between the wires.', [
    ['Field of each wire at the midpoint:', X`B_1=\frac{\mu_0I}{2\pi r}=\frac{2\times10^{-7}\times8}{0.05}=3.2\times10^{-5}\ \text{T}`],
    ['Opposite currents: the two fields point the same way and add:', X`B=2\times3.2\times10^{-5}=6.4\times10^{-5}\ \text{T}`]]);

  // ---------------- Physics Unit 14 Electromagnetic induction ----------------
  put('phys12-u14-numericals-01', X`L=0.6\ \text{m},\quad f=180\ \text{rpm},\quad B=0.6\ \text{G}=0.6\times10^{-4}\ \text{T}`, 'The e.m.f. between axle and rim.', [
    ['Angular speed:', X`\omega=\frac{180\times2\pi}{60}=6\pi=18.85\ \text{rad/s}`],
    ['Each spoke turns about the axle (spokes in parallel do not add):', X`\varepsilon=\tfrac12B\omega L^2`],
    ['Substitute:', X`\varepsilon=\tfrac12\times0.6\times10^{-4}\times18.85\times0.36=2.04\times10^{-4}\ \text{V}`]]);
  put('phys12-u14-numericals-02', X`N=1000,\ A=20\ \text{cm}^2,\ B:1\rightarrow1.4\ \text{Wb m}^{-2}\ \text{for}\ I:4\rightarrow9\ \text{A},\ \Delta t=0.05\ \text{s}`, 'The inductance L and the induced e.m.f.', [
    ['Change of flux:', X`\Delta\Phi=\Delta B\,A=0.4\times20\times10^{-4}=8\times10^{-4}\ \text{Wb}`],
    ['Inductance:', X`L=\frac{N\Delta\Phi}{\Delta I}=\frac{1000\times8\times10^{-4}}{5}=0.16\ \text{H}`],
    ['Induced e.m.f.:', X`\varepsilon=L\frac{\Delta I}{\Delta t}=0.16\times\frac{5}{0.05}=16\ \text{V}`],
    ['Results:', X`0.16\ \text{H},\quad 16\ \text{V}`]]);
  put('phys12-u14-numericals-03', X`N=100,\ R=100\ \Omega,\ R_G=400\ \Omega,\ \Phi:1\rightarrow0.2\ \text{mWb},\ \Delta t=0.1\ \text{s}`, 'The average e.m.f. and the current.', [
    ['Change of flux:', X`\Delta\Phi=0.8\ \text{mWb}=8\times10^{-4}\ \text{Wb}`],
    ['Faraday’s law:', X`\varepsilon=N\frac{\Delta\Phi}{\Delta t}=100\times\frac{8\times10^{-4}}{0.1}=0.8\ \text{V}`],
    ['Current:', X`I=\frac{0.8}{100+400}=1.6\times10^{-3}\ \text{A}=1.6\ \text{mA}`]]);
  put('phys12-u14-numericals-04', X`L=10\ \text{m},\quad v=5.0\ \text{m/s},\quad B=0.30\times10^{-4}\ \text{Wb m}^{-2}`, 'The e.m.f., its direction and the higher-potential end.', [
    ['(a) Motional e.m.f.:', X`\varepsilon=BLv=0.30\times10^{-4}\times10\times5.0=1.5\times10^{-3}\ \text{V}`],
    ['(b) v down, B north: v × B points east, so the e.m.f. acts from west to east:', X`\text{west}\rightarrow\text{east}`],
    ['(c) Positive charge collects at the east end:', X`\text{east end higher}`]]);
  put('phys12-u14-numericals-05', X`\Delta I=5.0\ \text{A},\quad \Delta t=0.1\ \text{s},\quad \varepsilon=200\ \text{V}`, 'The self-inductance L.', [
    ['ε = L ΔI/Δt:', X`L=\frac{\varepsilon\Delta t}{\Delta I}=\frac{200\times0.1}{5.0}`],
    ['Result:', X`L=4\ \text{H}`]]);
  put('phys12-u14-numericals-06', X`n=15\ \text{cm}^{-1}=1500\ \text{m}^{-1},\ A=2.0\ \text{cm}^2,\ I:2.0\rightarrow4.0\ \text{A in }0.1\ \text{s}`, 'The e.m.f. in the loop.', [
    ['Change of field inside the solenoid:', X`\Delta B=\mu_0n\Delta I=4\pi\times10^{-7}\times1500\times2.0=3.77\times10^{-3}\ \text{T}`],
    ['Change of flux:', X`\Delta\Phi=\Delta B\,A=3.77\times10^{-3}\times2.0\times10^{-4}=7.54\times10^{-7}\ \text{Wb}`],
    ['Result:', X`\varepsilon=\frac{7.54\times10^{-7}}{0.1}=7.54\times10^{-6}\ \text{V}`]]);
  put('phys12-u14-numericals-07', X`8\ \text{cm}\times2\ \text{cm loop},\quad B=0.3\ \text{T},\quad v=1\ \text{cm/s}`, 'The e.m.f. and how long it lasts in each case.', [
    ['(a) Moving normal to the long side, l = 0.08 m:', X`\varepsilon=Blv=0.3\times0.08\times0.01=2.4\times10^{-4}\ \text{V},\quad t=\frac{2}{1}=2\ \text{s}`],
    ['(b) Moving normal to the short side, l = 0.02 m:', X`\varepsilon=0.3\times0.02\times0.01=0.6\times10^{-4}\ \text{V},\quad t=\frac{8}{1}=8\ \text{s}`],
    ['Results:', X`2.4\times10^{-4}\ \text{V},\ 2\ \text{s};\quad 0.6\times10^{-4}\ \text{V},\ 8\ \text{s}`]]);
  put('phys12-u14-numericals-08', X`L=90\ \text{mm},\quad v=35\ \text{m/s},\quad B=80\ \text{mT},\quad R=5.00\ \text{m}\Omega`, 'The induced current and its direction.', [
    ['Motional e.m.f.:', X`\varepsilon=BLv=0.080\times0.090\times35=0.252\ \text{V}`],
    ['Current:', X`I=\frac{\varepsilon}{R}=\frac{0.252}{5.00\times10^{-3}}=50.4\ \text{A}`],
    ['v up, B right: v × B points into the page:', X`I=50.4\ \text{A, into the page}`]]);
  put('phys12-u14-numericals-09', X`M=1.5\ \text{H},\quad \Delta I=20\ \text{A}`, 'The change of flux linkage.', [
    ['Flux linkage of the second coil:', X`\Delta(N\Phi)=M\Delta I=1.5\times20`],
    ['Result:', X`\Delta(N\Phi)=30\ \text{Wb}`]]);

  // ---------------- Physics Unit 15 Alternating current ----------------
  put('phys12-u15-numericals-01', X`V_0=300\ \text{V}`, 'The rms voltage.', [
    ['', X`V_{rms}=\frac{V_0}{\sqrt2}=\frac{300}{1.414}=212.1\ \text{V}`]]);
  put('phys12-u15-numericals-02', X`I_{rms}=10\ \text{A}`, 'The peak current.', [
    ['', X`I_0=\sqrt2\,I_{rms}=1.414\times10=14.1\ \text{A}`]]);
  put('phys12-u15-numericals-03', X`C=0.5\ \mu\text{F},\quad V=16\sin(2\times10^3t)\ \text{V}`, 'The capacitive reactance and the peak current.', [
    ['Read ω and V₀ from the equation:', X`\omega=2\times10^3\ \text{rad/s},\quad V_0=16\ \text{V}`],
    ['(a)', X`X_C=\frac{1}{\omega C}=\frac{1}{2\times10^3\times0.5\times10^{-6}}=1000\ \Omega`],
    ['(b)', X`I_0=\frac{V_0}{X_C}=\frac{16}{1000}=16\ \text{mA}`]]);
  put('phys12-u15-numericals-04', X`C=0.01\ \mu\text{F},\quad V=240\sin(1.25\times10^4t-30^\circ)\ \text{V}`, 'The equation of the current.', [
    ['Reactance:', X`X_C=\frac{1}{\omega C}=\frac{1}{1.25\times10^4\times0.01\times10^{-6}}=8000\ \Omega`],
    ['Peak current:', X`I_0=\frac{240}{8000}=0.03\ \text{A}`],
    ['The current leads by 90°: −30° + 90° = 60°:', X`i=0.03\sin(1.25\times10^4t+60^\circ)\ \text{A}`]]);
  put('phys12-u15-numericals-05', X`L=100\ \mu\text{H},\quad I=10\ \text{mA},\quad V=6.3\ \text{V}`, 'The frequency f.', [
    ['Reactance:', X`X_L=\frac{V}{I}=\frac{6.3}{0.010}=630\ \Omega`],
    ['X_L = 2πfL:', X`f=\frac{630}{2\pi\times100\times10^{-6}}=1.0\times10^6\ \text{Hz}`]]);
  put('phys12-u15-numericals-06', X`L=3.00\ \text{mH},\quad f=60.0\ \text{Hz and }10.0\ \text{kHz},\quad V_{rms}=120\ \text{V}`, 'The reactance and rms current at each frequency.', [
    ['(a) X_L = 2πfL:', X`X_{60}=2\pi\times60\times3\times10^{-3}=1.13\ \Omega,\quad X_{10k}=2\pi\times10^4\times3\times10^{-3}=188\ \Omega`],
    ['(b) I = V/X_L:', X`I_{60}=\frac{120}{1.13}=106\ \text{A},\quad I_{10k}=\frac{120}{188}=0.637\ \text{A}`],
    ['Results:', X`1.13\ \Omega,\ 188\ \Omega;\quad 106\ \text{A},\ 0.637\ \text{A}`]]);
  put('phys12-u15-numericals-07', X`R=40.0\ \Omega,\quad L=3.00\ \text{mH},\quad C=5.00\ \mu\text{F},\quad V_{rms}=120\ \text{V}`, 'The resonant frequency and I_rms at resonance.', [
    ['(a)', X`f_0=\frac{1}{2\pi\sqrt{LC}}=\frac{1}{2\pi\sqrt{3.00\times10^{-3}\times5.00\times10^{-6}}}=1.30\ \text{kHz}`],
    ['(b) At resonance Z = R:', X`I_{rms}=\frac{120}{40.0}=3.00\ \text{A}`]]);
  put('phys12-u15-numericals-08', X`R=30\ \Omega,\quad C=79.5\ \mu\text{F},\quad f=50\ \text{Hz},\quad V=100\ \text{V}`, 'Impedance, current, phase angle and i(t).', [
    ['Reactance:', X`X_C=\frac{1}{2\pi fC}=\frac{1}{2\pi\times50\times79.5\times10^{-6}}=40\ \Omega`],
    ['(a)', X`Z=\sqrt{30^2+40^2}=50\ \Omega`],
    ['(b)', X`I=\frac{100}{50}=2\ \text{A}`],
    ['(c) Current leads:', X`\tan\phi=\frac{40}{30}\Rightarrow\phi=53^\circ`],
    ['(d) I₀ = 2√2 A, ω = 314 rad/s:', X`i=2.828\sin(314t+53^\circ)\ \text{A}`]]);
  put('phys12-u15-numericals-09', X`R=7\ \Omega,\quad L=31.8\ \text{mH},\quad V=230\ \text{V},\quad f=50\ \text{Hz}`, 'Current, phase angle, power factor and power.', [
    ['Reactance and impedance:', X`X_L=2\pi\times50\times31.8\times10^{-3}=10.0\ \Omega,\quad Z=\sqrt{7^2+10^2}=12.2\ \Omega`],
    ['(a)', X`I=\frac{230}{12.2}=18.85\ \text{A}`],
    ['(b) Current lags:', X`\tan\phi=\frac{10}{7}\Rightarrow\phi=55^\circ`],
    ['(c) The book’s “.573⁰” has a stray degree sign:', X`\cos\phi=\frac{R}{Z}=\frac{7}{12.2}=0.573`],
    ['(d)', X`P=I^2R=18.85^2\times7\approx2484\ \text{W}`]]);
  put('phys12-u15-numericals-10', X`R=10\ \Omega,\quad C=100\ \mu\text{F},\quad V=100\sin(314t)`, 'X_C, Z and the peak current.', [
    ['Reactance:', X`X_C=\frac{1}{314\times100\times10^{-6}}=31.85\ \Omega`],
    ['Impedance:', X`Z=\sqrt{10^2+31.85^2}=33.4\ \Omega`],
    ['Peak current:', X`I_0=\frac{100}{33.4}=3\ \text{A}`]]);

  // ---------------- Physics Unit 16 Physics of solids ----------------
  put('phys12-u16-numericals-01', X`L=1.50\ \text{m},\ d=0.25\ \text{cm},\ m=10\ \text{kg},\ Y=2.0\times10^{11}\ \text{N m}^{-2}`, 'The extension ΔL.', [
    ['Area and force:', X`A=\pi(0.125\times10^{-2})^2=4.91\times10^{-6}\ \text{m}^2,\quad F=mg=98\ \text{N}`],
    ['From Y = FL/(AΔL):', X`\Delta L=\frac{FL}{AY}=\frac{98\times1.50}{4.91\times10^{-6}\times2.0\times10^{11}}`],
    ['Result (the book prints 1.50 cm, but its answer is for 1.50 m):', X`\Delta L=1.5\times10^{-4}\ \text{m}`]]);
  put('phys12-u16-numericals-02', X`L=0.50\ \text{m},\ r=1\ \text{cm},\ F=1\times10^4\ \text{N},\ Y=2.0\times10^{11}\ \text{N m}^{-2}`, 'Stress, strain and extension.', [
    ['Area:', X`A=\pi(0.01)^2=3.14\times10^{-4}\ \text{m}^2`],
    ['(a)', X`\sigma=\frac{F}{A}=\frac{1\times10^4}{3.14\times10^{-4}}=3.18\times10^7\ \text{N m}^{-2}`],
    ['(b)', X`\varepsilon=\frac{\sigma}{Y}=\frac{3.18\times10^7}{2.0\times10^{11}}=1.6\times10^{-4}`],
    ['(c)', X`\Delta L=\varepsilon L=1.6\times10^{-4}\times0.50=0.8\times10^{-4}\ \text{m}`]]);
  put('phys12-u16-numericals-03', X`L=12\ \text{m},\quad \Delta L=1.2\times10^{-4}\ \text{m},\quad \sigma=6.4\times10^8\ \text{N m}^{-2}`, 'The strain energy per unit volume.', [
    ['Strain:', X`\varepsilon=\frac{\Delta L}{L}=\frac{1.2\times10^{-4}}{12}=1.0\times10^{-5}`],
    ['Energy per volume = ½ stress × strain:', X`u=\tfrac12\times6.4\times10^8\times1.0\times10^{-5}=3.2\times10^3\ \text{J m}^{-3}`]]);
  put('phys12-u16-numericals-04', X`Y=1\times10^{10}\ \text{N m}^{-2},\ L=42\ \text{cm},\ A=2\times10^{-3}\ \text{m}^2,\ m=100\ \text{kg},\ 4\ \text{legs}`, 'The stress on each leg and its shrinkage.', [
    ['Weight shared by four legs:', X`F=\frac{100\times9.8}{4}=245\ \text{N}`],
    ['(a) Stress:', X`\sigma=\frac{245}{2\times10^{-3}}=1.2\times10^5\ \text{N m}^{-2}`],
    ['(b) Shrinkage:', X`\Delta L=\frac{\sigma}{Y}L=1.2\times10^{-5}\times0.42=5.1\times10^{-6}\ \text{m}`],
    ['The book’s 5 × 10⁵ N m⁻² and 2.1 × 10⁻⁵ m put the whole weight on one leg. Shared by four:', X`1.2\times10^5\ \text{N m}^{-2},\quad 5\times10^{-6}\ \text{m}`]]);
  put('phys12-u16-numericals-05', X`F=1.5\times10^4\ \text{N},\ \varepsilon=1.4\times10^{-4},\ A=4.8\times10^{-4}\ \text{m}^2;\ \varepsilon'=1\times10^{-4}`, 'Young’s modulus and the energy per volume.', [
    ['(a) Stress, then Y:', X`\sigma=\frac{1.5\times10^4}{4.8\times10^{-4}}=3.13\times10^7,\quad Y=\frac{3.13\times10^7}{1.4\times10^{-4}}=2.2\times10^{11}\ \text{N m}^{-2}`],
    ['(b) Linear graph: u = ½Y(strain)²:', X`u=\tfrac12\times2.23\times10^{11}\times(1\times10^{-4})^2=1.1\times10^3\ \text{J m}^{-3}`],
    ['The book prints 1.5 × 10³ J m⁻³ for (b); the data give:', X`2.2\times10^{11}\ \text{N m}^{-2},\quad 1.1\times10^3\ \text{J m}^{-3}`]]);

  // ---------------- Physics Unit 17 Electronics ----------------
  put('phys12-u17-numericals-01', X`I_C=10\ \text{mA},\quad I_B=40\ \mu\text{A}`, 'The current gain β.', [
    ['', X`\beta=\frac{I_C}{I_B}=\frac{10\times10^{-3}}{40\times10^{-6}}=250`]]);
  put('phys12-u17-numericals-02', X`I_B=100\ \mu\text{A},\quad \beta=100`, 'I_C, I_E and I_C/I_E.', [
    ['Collector current:', X`I_C=\beta I_B=100\times100\ \mu\text{A}=10\ \text{mA}`],
    ['Emitter current:', X`I_E=I_B+I_C=0.1+10=10.1\ \text{mA}`],
    ['Ratio (α):', X`\frac{I_C}{I_E}=\frac{10}{10.1}=0.99`]]);
  put('phys12-u17-numericals-03', X`R_C=3\ \text{k}\Omega,\quad V_{R_C}=6\ \text{V},\quad \alpha=0.97`, 'The base current I_B.', [
    ['Collector current:', X`I_C=\frac{6}{3000}=2\times10^{-3}\ \text{A}`],
    ['β from α:', X`\beta=\frac{\alpha}{1-\alpha}=\frac{0.97}{0.03}=32.3`],
    ['Base current:', X`I_B=\frac{I_C}{\beta}=\frac{2\times10^{-3}}{32.3}=6.2\times10^{-5}\ \text{A}`],
    ['The printed 2.06 × 10⁻³ A is the emitter current I_E = I_C/α; the base current is:', X`I_B\approx62\ \mu\text{A}`]]);
  put('phys12-u17-numericals-04', X`\alpha=0.96,\quad I_C=60\ \mu\text{A}`, 'The emitter current I_E.', [
    ['', X`I_E=\frac{I_C}{\alpha}=\frac{60}{0.96}=62.5\ \mu\text{A}`]]);
  put('phys12-u17-numericals-05', X`I_E=3.5\ \text{A},\quad I_C=2.35\ \text{A}`, 'The base current I_B.', [
    ['I_E = I_B + I_C:', X`I_B=I_E-I_C=3.5-2.35=1.15\ \text{A}`]]);

  // ---------------- Physics Unit 18 Dawn of modern physics ----------------
  put('phys12-u18-numericals-01', X`L=\tfrac13L_0`, 'The speed v of the ship.', [
    ['Length contraction:', X`L=L_0\sqrt{1-\frac{v^2}{c^2}}\Rightarrow\sqrt{1-\frac{v^2}{c^2}}=\frac13`],
    ['Square:', X`1-\frac{v^2}{c^2}=\frac19\Rightarrow\frac{v^2}{c^2}=\frac89`],
    ['Result:', X`v=c\sqrt{\tfrac89}=0.9428c`]]);
  put('phys12-u18-numericals-02', X`t_0=3\ \text{s},\quad v=0.95c`, 'The period seen by the moving observer.', [
    ['Time dilation:', X`t=\frac{t_0}{\sqrt{1-v^2/c^2}}=\frac{3}{\sqrt{1-0.9025}}=\frac{3}{0.312}`],
    ['Result:', X`t=9.6\ \text{s}`]]);
  put('phys12-u18-numericals-03', X`\phi=3.0\ \text{eV},\quad \lambda=3\times10^{-7}\ \text{m},\quad h=6.63\times10^{-34}\ \text{J s}`, 'Threshold frequency, maximum energy and stopping potential.', [
    ['(a)', X`f_0=\frac{\phi}{h}=\frac{3.0\times1.6\times10^{-19}}{6.63\times10^{-34}}=0.72\times10^{15}\ \text{Hz}`],
    ['Photon energy:', X`E=\frac{hc}{\lambda}=\frac{6.63\times10^{-34}\times3\times10^8}{3\times10^{-7}}=6.63\times10^{-19}\ \text{J}=4.14\ \text{eV}`],
    ['(b) The book’s 1.16 eV comes from rounded constants:', X`K_{max}=4.14-3.0=1.14\ \text{eV}`],
    ['(c)', X`V_0=\frac{K_{max}}{e}=1.14\ \text{V}`]]);
  put('phys12-u18-numericals-04', X`E=50\ \text{keV},\quad \theta=90^\circ,\quad \frac{h}{m_0c}=2.43\ \text{pm}`, 'The energy after Compton scattering.', [
    ['Wavelength before:', X`\lambda=\frac{hc}{E}=\frac{1240\ \text{eV nm}}{50000\ \text{eV}}=24.8\ \text{pm}`],
    ['Compton shift:', X`\Delta\lambda=\frac{h}{m_0c}(1-\cos90^\circ)=2.43\ \text{pm}`],
    ['Wavelength after:', X`\lambda'=24.8+2.43=27.2\ \text{pm}`],
    ['Energy after:', X`E'=\frac{1240}{0.0272}\ \text{eV}=45.5\ \text{keV}`]]);
  put('phys12-u18-numericals-05', X`v=5\times10^3\ \text{m/s},\quad \text{accuracy }0.003\%,\quad m_e=9.11\times10^{-31}\ \text{kg}`, 'The uncertainty in position Δx.', [
    ['Uncertainty in speed:', X`\Delta v=0.00003\times5000=0.15\ \text{m/s}`],
    ['Uncertainty in momentum:', X`\Delta p=m\Delta v=9.11\times10^{-31}\times0.15=1.37\times10^{-31}\ \text{kg m/s}`],
    ['As in the book, ΔxΔp ≈ h (with h/4π it would be 3.9 × 10⁻⁴ m):', X`\Delta x=\frac{6.63\times10^{-34}}{1.37\times10^{-31}}=4.84\times10^{-3}\ \text{m}`]]);

  // ---------------- Physics Unit 19 Atomic spectra ----------------
  put('phys12-u19-numericals-01', X`\text{Paschen: }\frac1\lambda=R_H\left(\frac1{3^2}-\frac1{n^2}\right),\quad R_H=1.097\times10^7\ \text{m}^{-1}`, 'The longest and shortest wavelengths.', [
    ['Longest (n = 4):', X`\frac1\lambda=1.097\times10^7\times\frac{7}{144}\Rightarrow\lambda=1875\ \text{nm}`],
    ['Shortest (n = ∞):', X`\frac1\lambda=\frac{R_H}{9}\Rightarrow\lambda=\frac{9}{1.097\times10^7}=820\ \text{nm}`],
    ['Results:', X`1875\ \text{nm},\quad 820\ \text{nm}`]]);
  put('phys12-u19-numericals-02', X`n=5,\quad r_1=0.0529\ \text{nm},\quad E_1=-13.6\ \text{eV}`, 'The radius and energy in the fifth level.', [
    ['Radius:', X`r_5=n^2r_1=25\times0.0529=1.32\ \text{nm}`],
    ['Energy:', X`E_5=-\frac{13.6}{25}=-0.544\ \text{eV}=-8.7\times10^{-20}\ \text{J}`]]);
  put('phys12-u19-numericals-03', X`n=2\rightarrow1,\quad E_n=-\frac{13.6}{n^2}\ \text{eV}`, 'The energy, frequency and wavelength of the photon.', [
    ['(a)', X`E=E_2-E_1=-3.4-(-13.6)=10.2\ \text{eV}=1.63\times10^{-18}\ \text{J}`],
    ['(b)', X`f=\frac{E}{h}=\frac{1.63\times10^{-18}}{6.63\times10^{-34}}=2.46\times10^{15}\ \text{Hz}`],
    ['(c) The book rounds to 120 nm:', X`\lambda=\frac{c}{f}=\frac{3\times10^8}{2.46\times10^{15}}=122\ \text{nm}`]]);
  put('phys12-u19-numericals-04', X`n=4,\quad r_1=0.0529\ \text{nm}`, 'The de Broglie wavelength of the electron.', [
    ['Bohr’s condition 2πr = nλ:', X`\lambda=\frac{2\pi r_4}{4},\quad r_4=16\times0.0529=0.846\ \text{nm}`],
    ['Result:', X`\lambda=\frac{2\pi\times0.846}{4}=1.33\ \text{nm}`]]);
  put('phys12-u19-numericals-05', X`r_1=0.529\times10^{-10}\ \text{m},\quad k=9\times10^9,\quad e=1.6\times10^{-19}\ \text{C}`, 'The speed and the time of one revolution.', [
    ['(a)', X`v_1=\frac{2\pi ke^2}{h}=\frac{2\pi\times9\times10^9\times(1.6\times10^{-19})^2}{6.63\times10^{-34}}=2.19\times10^6\ \text{m/s}`],
    ['(b)', X`T=\frac{2\pi r_1}{v_1}=\frac{2\pi\times0.529\times10^{-10}}{2.19\times10^6}=1.52\times10^{-16}\ \text{s}`]]);
  put('phys12-u19-numericals-06', X`\lambda_{min}=0.46\ \text{nm}`, 'The tube voltage V.', [
    ['λ_min = hc/(eV):', X`V=\frac{hc}{e\lambda_{min}}=\frac{6.63\times10^{-34}\times3\times10^8}{1.6\times10^{-19}\times0.46\times10^{-9}}`],
    ['Result:', X`V=2.7\times10^3\ \text{V}=2.7\ \text{kV}`]]);

  // ---------------- Physics Unit 20 Nuclear physics ----------------
  put('phys12-u20-numericals-01', X`m_p=1.007276\ \text{u},\ m_n=1.008665\ \text{u},\ m(^4\text{He})=4.001506\ \text{u}`, 'The mass defect and binding energy of helium.', [
    ['Mass of 2 protons and 2 neutrons:', X`2(1.007276)+2(1.008665)=4.031882\ \text{u}`],
    ['Mass defect:', X`\Delta m=4.031882-4.001506=0.03038\ \text{u}`],
    ['Binding energy (1 u = 931.5 MeV):', X`E_b=0.030376\times931.5=28.3\ \text{MeV}`]]);
  put('phys12-u20-numericals-02', X`m(^{14}\text{N})=13.999234\ \text{u},\ 7p+7n`, 'The binding energy.', [
    ['Mass of the nucleons:', X`7(1.007276)+7(1.008665)=14.111587\ \text{u}`],
    ['Mass defect:', X`\Delta m=14.111587-13.999234=0.112353\ \text{u}`],
    ['Binding energy:', X`E_b=0.112353\times931.5=104.66\ \text{MeV}`]]);
  put('phys12-u20-numericals-03', X`T_{1/2}=1.6\times10^3\ \text{years}`, 'The decay constant λ.', [
    ['Half-life in seconds:', X`T_{1/2}=1.6\times10^3\times3.156\times10^7=5.05\times10^{10}\ \text{s}`],
    ['λ = 0.693/T½ (the book writes Ra with Z = 86; radium is 88):', X`\lambda=\frac{0.693}{5.05\times10^{10}}=1.4\times10^{-11}\ \text{s}^{-1}`]]);
  put('phys12-u20-numericals-04', X`m=1\ \text{kg }^{235}\text{U},\quad Q=208\ \text{MeV per fission}`, 'The total energy released.', [
    ['Number of nuclei:', X`N=\frac{1000}{235}\times6.022\times10^{23}=2.56\times10^{24}`],
    ['Total energy:', X`E=NQ=2.56\times10^{24}\times208=5.32\times10^{26}\ \text{MeV}`]]);
  put('phys12-u20-numericals-05', X`^6\text{Li}+^2\text{H}\rightarrow2\,^4\text{He}+0.023940\ \text{u},\ m(^2\text{H})=2.014102\ \text{u},\ m(\alpha)=4.002603\ \text{u}`, 'The mass of ⁶Li.', [
    ['Mass balance:', X`m(^6\text{Li})=2m(\alpha)+0.023940-m(^2\text{H})`],
    ['Substitute (the book repeats the α mass for the deuteron):', X`m=2(4.002603)+0.023940-2.014102`],
    ['Result:', X`m(^6\text{Li})=6.01504\ \text{u}`]]);
  put('phys12-u20-numericals-06', X`m(^{234}\text{Th})=234.0436\ \text{u},\quad m(^{234}\text{Pa})=234.0428\ \text{u}`, 'The energy released in the β-decay.', [
    ['Atomic masses: the electron masses cancel:', X`Q=[m(\text{Th})-m(\text{Pa})]\times931.5\ \text{MeV}`],
    ['With the printed (rounded) masses:', X`Q=0.0008\times931.5=0.75\ \text{MeV}`],
    ['With precise masses (234.043601 u, 234.043308 u), the book’s answer:', X`Q=0.000293\times931.5=0.27\ \text{MeV}`]]);

  // ---------------- Chemistry Unit 24 ----------------
  put('chem12-u24-numericals-01', X`C=32\%,\quad H=4\%,\quad M=150\ \text{amu}`, 'The molecular formula.', [
    ['Oxygen by difference:', X`O=100-(32+4)=64\%`],
    ['Moles in 100 g:', X`C=\frac{32}{12}=2.67,\quad H=\frac41=4,\quad O=\frac{64}{16}=4`],
    ['Divide by 2.67, then × 2:', X`1:1.5:1.5\Rightarrow2:3:3\Rightarrow\text{C}_2\text{H}_3\text{O}_3\ (75)`],
    ['n = 150/75 = 2:', X`\text{C}_4\text{H}_6\text{O}_6`]]);
  put('chem12-u24-numericals-02', X`C=27.3\%,\quad O=72.7\%`, 'The empirical formula.', [
    ['Moles:', X`C=\frac{27.3}{12}=2.275,\quad O=\frac{72.7}{16}=4.544`],
    ['Ratio:', X`2.275:4.544=1:2`],
    ['Result:', X`\text{CO}_2`]]);
  put('chem12-u24-numericals-03', X`5\ \text{g acetic acid}\rightarrow7.33\ \text{g CO}_2+3\ \text{g H}_2\text{O}`, 'The percentage of each element and the empirical formula.', [
    ['Carbon:', X`m_C=7.33\times\frac{12}{44}=2.00\ \text{g}\Rightarrow\%C=40.0\%`],
    ['Hydrogen:', X`m_H=3\times\frac{2}{18}=0.333\ \text{g}\Rightarrow\%H=6.67\%`],
    ['Oxygen by difference:', X`m_O=5-2.00-0.333=2.67\ \text{g}\Rightarrow\%O=53.3\%`],
    ['Mole ratio C : H : O:', X`\frac{40.0}{12}:\frac{6.67}{1}:\frac{53.3}{16}=3.33:6.67:3.33=1:2:1`],
    ['Result:', X`\text{CH}_2\text{O}`]]);
  put('chem12-u24-numericals-04', X`C=88.17\%,\quad H=11.83\%,\quad M=68.11\ \text{amu}`, 'The empirical and molecular formulae.', [
    ['Moles:', X`C=\frac{88.17}{12.01}=7.34,\quad H=\frac{11.83}{1.008}=11.74`],
    ['Ratio:', X`1:1.6=5:8\Rightarrow\text{C}_5\text{H}_8`],
    ['Empirical-formula mass = 5(12.01) + 8(1.008) = 68.11 = M, so n = 1:', X`\text{C}_5\text{H}_8`]]);
  put('chem12-u24-numericals-05', X`1.26\ \text{g polyethylene}\rightarrow3.94\ \text{g CO}_2+1.61\ \text{g H}_2\text{O}`, 'The empirical formula.', [
    ['Carbon:', X`m_C=3.94\times\frac{12}{44}=1.075\ \text{g}\Rightarrow n_C=0.0896`],
    ['Hydrogen (1.075 + 0.180 = 1.26 g, so no oxygen):', X`m_H=1.61\times\frac{2.016}{18.02}=0.180\ \text{g}\Rightarrow n_H=0.179`],
    ['Ratio:', X`0.0896:0.179=1:2`],
    ['Result:', X`\text{CH}_2`]]);

  // ---------------- hook into the lazy page books ----------------
  const ent = s => String(s == null ? '' : s).replace(/&#x27;|&#39;/g, "'").replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
  const tex = s => ent(s).replace(/\\\[([\s\S]+?)\\\]/g, (_, t) => '$$' + t + '$$').replace(/\\\(([\s\S]+?)\\\)/g, (_, t) => '$' + t + '$');   // as class12_page_adapter.js
  const SRC = {phys: 'PHYS_12_DATA', chem: 'CHEM_12_DATA'};
  const solOf = (key, rec) => {
    const id = 'c12calc-' + rec.id, w = W[rec.id];
    if (!SOL[id]) SOL[id] = w ? Object.assign({answer: rec.answer || ''}, w)
      : {answer: rec.answer || '', steps: (rec.steps || []).map(en => ({en}))};
    return id;
  };
  // Unit by unit: the page book and the chapter data are split per chapter (js/core/lazy.js SBChapter), and walking every unit and every
  // chapter's bank as the book opened read every chapter file. A unit is matched against its own chapter's bank (and the banks of the
  // chapters already read) the first time its sections are read.
  function attach(key, book) {
    let data = null;
    try { data = window[SRC[key]] || (0, eval)(SRC[key]); } catch (e) { data = null; }
    if (!Array.isArray(data) || !book || !book.units) return;
    const S = window.SBChapter && SBChapter.pending ? SBChapter : null;
    book.units.forEach(u => {
      const d = Object.getOwnPropertyDescriptor(u, 'sections');
      if (!d || !d.get) { attachUnit(key, data, u, S); return; }
      Object.defineProperty(u, 'sections', {configurable: true, enumerable: true,
        get() { const s = d.get.call(u); if (d.set) Object.defineProperty(u, 'sections', {configurable: true, enumerable: true, get: d.get, set: d.set}); else Object.defineProperty(u, 'sections', {value: s, writable: true, configurable: true, enumerable: true}); try { attachUnit(key, data, u, S); } catch (e) { /* never break the book */ } return u.sections; },
        set(v) { Object.defineProperty(u, 'sections', {value: v, writable: true, configurable: true, enumerable: true}); }});
    });
  }
  function attachUnit(key, data, u, S) {
    const byText = new Map();
    const own = data.find(ch => String(ch.number) === String(u.number));
    data.filter(ch => ch === own || !S || !S.pending(ch)).forEach(ch => {
      const bank = ch.class12Exercise;
      (bank && bank.numericals || []).forEach(rec => {
        const ref = (rec.sourceReferences || [])[0];
        const sec = ref && (ch.sections || []).find(s => s.id === ref.sectionId);
        const p = sec && (sec.paras || sec.paragraphs || [])[(ref.paragraphIndices || [])[0]];
        const en = p && tex(p.english || p.text || p.originalText || '');
        if (en && en.trim() && !byText.has(en)) byText.set(en, rec);
      });
    });
    (u.sections || []).forEach(s => {
      s.blocks = (s.blocks || []).flatMap(b => {
        const rec = b && b.t === 'p' && byText.get(b.en);
        if (rec) return [Object.assign({}, b, {t: 'q', solId: solOf(key, rec)})];
        // a numbered list of questions (Unit 20): each matched item becomes its own question, the rest stay list lines
        if (b && b.t === 'ul' && (b.items || []).some(it => byText.has(it.en))) {
          return b.items.map(it => { const r = byText.get(it.en); return r ? Object.assign({t: 'q'}, it, {solId: solOf(key, r)}) : Object.assign({t: 'p'}, it); });
        }
        return [b];
      });
    });
  }
  Object.keys(SRC).forEach(key => {
    const d = Object.getOwnPropertyDescriptor(LIB, key);
    if (!d || !d.get) return;                               // a real page book (or none): nothing to wrap
    let done = false;
    Object.defineProperty(LIB, key, {
      configurable: true, enumerable: true,
      get() { const b = d.get.call(LIB); if (b && !done) { done = true; try { attach(key, b); } catch (e) { /* never break the book */ } } return b; },
      set(v) { Object.defineProperty(LIB, key, {value: v, writable: true, configurable: true, enumerable: true}); }
    });
  });
  window.SB_CALC_STEPS_C12 = W;                             // for checks (tools/scratch): the hand-written records by bank id
})();
