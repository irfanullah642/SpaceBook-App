/* Class 10 Physics (KPTBB): numericals solved step by step in the board layout of Mathematics (owner fix, 2026-11-04: "it says
 * Calculate and you have given just the answer ... solve it as you solve the detailed step-by-step answer in Mathematics").
 *
 * Each record replaces the one-line working of a CLS6_SOLUTIONS entry (js/physics_10_book_data.js, ids c10phys-sN) with
 * given {m} / req / steps [{en, m}]: js/sb_solve.js board() draws Given / Required / Step n and puts the last line in the ✓ box,
 * and js/vr_auto.js plays the same lines on the animated board. Every value was worked again by hand; the book's printed answer
 * stays the result. Loaded after js/physics_10_book_data.js. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS;
  if (!SOL) return;
  const X = String.raw;
  const put = (id, given, req, steps, answer) => {
    const old = SOL[id];
    if (!old) return;
    SOL[id] = Object.assign({}, old, {given: {en: '', m: given}, req, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]})), answer: answer || old.answer});
  };

  // ---------------- Unit 11 Sound ----------------
  put('c10phys-s29', X`d=120\ \text{m},\quad t=0.16\ \text{s (to the bottom and back)}`, 'The speed of sound v in water.', [
    ['The signal goes down and comes back:', X`S=2d=2\times120=240\ \text{m}`],
    ['Speed = distance ÷ time:', X`v=\frac{S}{t}=\frac{240}{0.16}=1500\ \text{m/s}`]]);
  put('c10phys-s32', X`T=-20^\circ\text{C},\quad v_0=331\ \text{m/s}`, 'The speed of sound at −20 °C.', [
    ['The speed changes by 0.6 m/s for each degree:', X`v=331+0.6\,T`],
    ['Substitute:', X`v=331+0.6(-20)=331-12=319\ \text{m/s}`]]);
  put('c10phys-s34', X`f_1=20\ \text{Hz},\quad f_2=20000\ \text{Hz},\quad T=20^\circ\text{C}`, 'The two wavelengths.', [
    ['Speed of sound at 20 °C:', X`v=331+0.6(20)=343\ \text{m/s}`],
    ['For 20 Hz:', X`\lambda_1=\frac{v}{f_1}=\frac{343}{20}=17.2\ \text{m}`],
    ['For 20,000 Hz:', X`\lambda_2=\frac{343}{20000}=0.0172\ \text{m}=1.7\ \text{cm}`],
    ['Results:', X`17.2\ \text{m},\quad 1.7\ \text{cm}`]]);
  put('c10phys-s35', X`d_A=33\ \text{m},\quad t_A=0.2\ \text{s},\quad t_B=0.8\ \text{s}`, 'The speed of sound and the distance of building B.', [
    ['(a) The first echo is from A; the sound goes 2 × 33 m:', X`v=\frac{2d_A}{t_A}=\frac{66}{0.2}=330\ \text{m/s}`],
    ['(b) The second echo is from B:', X`2d_B=vt_B=330\times0.8=264\ \text{m}`],
    ['', X`d_B=\frac{264}{2}=132\ \text{m}`],
    ['Results:', X`330\ \text{m/s},\quad 132\ \text{m}`]]);

  // ---------------- Unit 12 Geometrical optics ----------------
  put('c10phys-s66', X`h_o=1.50\ \text{cm},\quad d_o=20.0\ \text{cm},\quad R=30.0\ \text{cm (concave)}`, 'The image position d_i and its size h_i.', [
    ['Focal length:', X`f=\frac{R}{2}=15.0\ \text{cm}`],
    ['(a) Mirror formula:', X`\frac1{d_i}=\frac1f-\frac1{d_o}=\frac1{15.0}-\frac1{20.0}=\frac{4-3}{60}=\frac1{60}`],
    ['', X`d_i=60\ \text{cm (real, in front of the mirror)}`],
    ['(b) Magnification:', X`m=-\frac{d_i}{d_o}=-\frac{60}{20}=-3`],
    ['Image height (the minus sign means inverted):', X`h_i=mh_o=-3\times1.50=-4.5\ \text{cm}`]]);
  put('c10phys-s67', X`h_o=8.0\ \text{cm},\quad d_o=300\ \text{mm}=30\ \text{cm},\quad d_i=-3.0\ \text{cm (virtual)}`, 'The focal length f and the image height h_i.', [
    ['Mirror formula:', X`\frac1f=\frac1{d_o}+\frac1{d_i}=\frac1{30}-\frac1{3.0}=\frac{1-10}{30}=-\frac{9}{30}`],
    ['', X`f=-3.3\ \text{cm (convex mirror)}`],
    ['Magnification:', X`m=-\frac{d_i}{d_o}=\frac{3.0}{30}=0.10`],
    ['Image height (upright, smaller):', X`h_i=mh_o=0.10\times8.0=0.8\ \text{cm}`],
    ['Results:', X`f=-3.3\ \text{cm},\quad h_i=0.8\ \text{cm}`]]);
  put('c10phys-s68', X`n=1.923,\quad c=3.00\times10^8\ \text{m/s}`, 'The speed of light v in zircon.', [
    ['Refractive index n = c/v:', X`v=\frac{c}{n}=\frac{3.00\times10^8}{1.923}=1.56\times10^8\ \text{m/s}`]]);
  put('c10phys-s69', X`\theta_1=46^\circ,\quad n_{water}=1.33,\quad n_{air}=1`, 'The angle of refraction (a) air to water (b) water to air.', [
    ['Snell’s law:', X`n_1\sin\theta_1=n_2\sin\theta_2`],
    ['(a) Air to water:', X`\sin\theta_2=\frac{\sin46^\circ}{1.33}=\frac{0.7193}{1.33}=0.5408\Rightarrow\theta_2=32.7^\circ`],
    ['(b) Water to air (46° is below the critical angle 48.8°, so the ray comes out):', X`\sin\theta_2=1.33\times0.7193=0.9567\Rightarrow\theta_2=73.1^\circ`],
    ['Results:', X`32.7^\circ,\quad 73.1^\circ`]]);
  put('c10phys-s72', X`f=3.0\ \text{cm},\quad N=25\ \text{cm}`, 'The maximum magnification M.', [
    ['With the image at the near point:', X`M=1+\frac{N}{f}`],
    ['Substitute:', X`M=1+\frac{25}{3.0}=1+8.3=9.3`]]);

  // ---------------- Unit 13 Electrostatics ----------------
  put('c10phys-s74', X`q_1=-2.10\times10^{-6}\ \text{C},\ q_2=1.50\times10^{-6}\ \text{C},\ r=3.30\ \text{cm}=0.0330\ \text{m}`, 'The force F between the charges.', [
    ['Coulomb’s law:', X`F=k\frac{q_1q_2}{r^2}=9\times10^9\times\frac{(2.10\times10^{-6})(1.50\times10^{-6})}{(0.0330)^2}`],
    ['Work out top and bottom:', X`F=\frac{2.835\times10^{-2}}{1.089\times10^{-3}}`],
    ['Opposite charges attract:', X`F\approx26\ \text{N (attractive)}`]]);
  put('c10phys-s76', X`q=3\ \text{C},\quad V_1=118\ \text{V},\quad V_2=138\ \text{V}`, 'The work done W.', [
    ['Potential difference:', X`\Delta V=138-118=20\ \text{V}`],
    ['Work = charge × potential difference:', X`W=q\Delta V=3\times20=60\ \text{J}`]]);
  put('c10phys-s78', X`C_1=3\ \mu\text{F},\quad C_2=6\ \mu\text{F}\ \text{(series)},\quad V=100\ \text{V}`, 'The equivalent capacitance and the voltage on each capacitor.', [
    ['In series:', X`\frac1{C_e}=\frac13+\frac16=\frac12\Rightarrow C_e=2\ \mu\text{F}`],
    ['Charge (the same on both in series):', X`Q=C_eV=2\times10^{-6}\times100=2\times10^{-4}\ \text{C}`],
    ['Voltages:', X`V_1=\frac{Q}{C_1}=\frac{2\times10^{-4}}{3\times10^{-6}}=66.7\ \text{V},\quad V_2=\frac{2\times10^{-4}}{6\times10^{-6}}=33.3\ \text{V}`],
    ['Results:', X`C_e=2\ \mu\text{F},\quad 66.7\ \text{V},\quad 33.3\ \text{V}`]]);
  put('c10phys-s79', X`C_1=3\ \mu\text{F},\quad C_2=6\ \mu\text{F}\ \text{(parallel)},\quad V=800\ \text{V}`, 'The equivalent capacitance and the charge on each capacitor.', [
    ['In parallel the capacitances add:', X`C_e=3+6=9\ \mu\text{F}`],
    ['Each capacitor has the full 800 V:', X`q_1=C_1V=3\times10^{-6}\times800=2400\ \mu\text{C}`],
    ['', X`q_2=C_2V=6\times10^{-6}\times800=4800\ \mu\text{C}`],
    ['Results:', X`9\ \mu\text{F},\quad 2400\ \mu\text{C},\quad 4800\ \mu\text{C}`]]);
  put('c10phys-s110', X`q=1.6\times10^{-19}\ \text{C},\quad r=5.3\times10^{-11}\ \text{m},\quad k=9\times10^9\ \text{N m}^2\text{C}^{-2}`, 'The electric force F on the electron.', [
    ['Coulomb’s law with equal charges e:', X`F=k\frac{e^2}{r^2}=9\times10^9\times\frac{(1.6\times10^{-19})^2}{(5.3\times10^{-11})^2}`],
    ['Work out top and bottom:', X`F=\frac{9\times10^9\times2.56\times10^{-38}}{2.81\times10^{-21}}`],
    ['Result:', X`F=8.20\times10^{-8}\ \text{N}`]]);
  put('c10phys-s111', X`q_1=5\ \mu\text{C},\quad q_2=10\ \mu\text{C},\quad r=20\ \text{cm}=0.20\ \text{m}`, 'The force on each charge and the field 20 cm from the 10 μC charge.', [
    ['(a) Coulomb’s law:', X`F=9\times10^9\times\frac{(5\times10^{-6})(10\times10^{-6})}{(0.20)^2}=\frac{0.45}{0.04}=11.25\ \text{N}`],
    ['(b) Newton’s third law: equal and opposite:', X`F'=11.25\ \text{N}`],
    ['(c) Field of the 10 μC charge:', X`E=k\frac{q_2}{r^2}=9\times10^9\times\frac{10\times10^{-6}}{0.04}=2.25\times10^6\ \text{N/C}`],
    ['Results:', X`11.25\ \text{N},\quad 11.25\ \text{N},\quad 2.25\times10^6\ \text{N/C}`]]);
  put('c10phys-s112', X`E=4.60\times10^4\ \text{N/C (+x)},\quad q_a=+2.80\ \mu\text{C},\quad q_b=-9.30\ \mu\text{C}`, 'The force on each charge.', [
    ['Force on a charge in a field:', X`F=qE`],
    ['(a) Positive charge, along the field:', X`F_a=2.80\times10^{-6}\times4.60\times10^4=0.129\ \text{N (+x)}`],
    ['(b) Negative charge, against the field:', X`F_b=9.30\times10^{-6}\times4.60\times10^4=0.428\ \text{N}\ (-x)`]]);
  put('c10phys-s113', X`V=110\ \text{V},\quad W=550\ \text{J}`, 'The charge q.', [
    ['W = qV, so:', X`q=\frac{W}{V}=\frac{550}{110}=5\ \text{C}`]]);
  put('c10phys-s114', X`C=3200\ \text{pF}=3200\times10^{-12}\ \text{F},\quad V=220\ \text{V}`, 'The charge Q on each plate.', [
    ['Q = CV:', X`Q=3200\times10^{-12}\times220=7.04\times10^{-7}\ \text{C}`],
    ['Result:', X`Q=0.704\ \mu\text{C}`]]);
  put('c10phys-s115', X`C_1=1\ \mu\text{F},\ C_2=2\ \mu\text{F},\ C_3=3\ \mu\text{F}\ \text{(series)},\ V=110\ \text{V}`, 'The equivalent capacitance and the voltage on each capacitor.', [
    ['In series:', X`\frac1{C_e}=\frac11+\frac12+\frac13=\frac{6+3+2}{6}=\frac{11}{6}\Rightarrow C_e=0.54\ \mu\text{F}`],
    ['Charge on each:', X`Q=C_eV=\frac{6}{11}\times110=60\ \mu\text{C}`],
    ['Voltages V = Q/C:', X`V_1=\frac{60}{1}=60\ \text{V},\quad V_2=\frac{60}{2}=30\ \text{V},\quad V_3=\frac{60}{3}=20\ \text{V}`],
    ['Results:', X`0.54\ \mu\text{F};\ 60\ \text{V},\ 30\ \text{V},\ 20\ \text{V}`]]);
  put('c10phys-s116', X`C_1=2\ \text{pF},\quad C_2=3\ \text{pF}\ \text{(parallel)},\quad V=9\ \text{V}`, 'The equivalent capacitance and the charge on each capacitor.', [
    ['In parallel:', X`C_e=2+3=5\ \text{pF}`],
    ['Charges Q = CV:', X`q_1=2\times9=18\ \text{pC},\quad q_2=3\times9=27\ \text{pC}`],
    ['Results:', X`5\ \text{pF};\ 18\ \text{pC},\ 27\ \text{pC}`]]);

  // ---------------- Unit 14 Current electricity ----------------
  put('c10phys-s117', X`Q=720\ \text{C},\quad t=4.00\ \text{s}`, 'The current I.', [
    ['Current = charge ÷ time:', X`I=\frac{Q}{t}=\frac{720}{4.00}=180\ \text{A}`]]);
  put('c10phys-s119', X`I=2.0\ \text{A},\quad V=3.0\ \text{V}`, 'The resistance R.', [
    ['Ohm’s law:', X`R=\frac{V}{I}=\frac{3.0}{2.0}=1.50\ \Omega`]]);
  put('c10phys-s120', X`4\ \text{resistors of }15\ \Omega\ \text{in series},\quad V=30\ \text{V}`, 'The current I.', [
    ['In series:', X`R_{eq}=4\times15=60\ \Omega`],
    ['Ohm’s law:', X`I=\frac{V}{R_{eq}}=\frac{30}{60}=0.5\ \text{A}`]]);
  put('c10phys-s121', X`R_1=60\ \Omega,\ R_2=30\ \Omega,\ R_3=20\ \Omega\ \text{(parallel)},\ V=90\ \text{V}`, 'The current I from the battery.', [
    ['In parallel:', X`\frac1{R_{eq}}=\frac1{60}+\frac1{30}+\frac1{20}=\frac{1+2+3}{60}=\frac1{10}\Rightarrow R_{eq}=10\ \Omega`],
    ['Ohm’s law:', X`I=\frac{90}{10}=9\ \text{A}`]]);
  put('c10phys-s122', X`E=32\ \text{kJ}=32000\ \text{J},\quad V=220\ \text{V},\quad I=16\ \text{A}`, 'The time t.', [
    ['Electrical energy E = VIt:', X`t=\frac{E}{VI}=\frac{32000}{220\times16}=\frac{32000}{3520}`],
    ['Result:', X`t=9.09\ \text{s}`]]);
  put('c10phys-s123', X`P=40\ \text{W},\quad V=12\ \text{V}`, 'The resistance R.', [
    ['P = V²/R:', X`R=\frac{V^2}{P}=\frac{12^2}{40}=\frac{144}{40}=3.6\ \Omega`]]);
  put('c10phys-s125', X`R=100000\ \Omega,\quad V=12\ \text{V}`, 'The current I.', [
    ['Ohm’s law (below the 1 mA that can be felt):', X`I=\frac{V}{R}=\frac{12}{100000}=1.2\times10^{-4}\ \text{A}=0.12\ \text{mA}`]]);
  put('c10phys-s126', X`R=1000\ \Omega,\quad V=12\ \text{V}`, 'The current I, and whether it hurts.', [
    ['Ohm’s law:', X`I=\frac{12}{1000}=0.012\ \text{A}=12\ \text{mA}`],
    ['12 mA is far above the 1 mA that can be felt and near the 15 mA that stops muscle control, so it hurts:', X`I=12\ \text{mA}`]]);
  put('c10phys-s159', X`R=15\ \Omega,\quad I=2\ \text{A}`, 'The voltage V.', [
    ['Ohm’s law:', X`V=IR=2\times15=30\ \text{V}`]]);
  put('c10phys-s160', X`V=10\ \text{V},\quad R=3.1\ \Omega`, 'The current I.', [
    ['Ohm’s law:', X`I=\frac{V}{R}=\frac{10}{3.1}=3.2\ \text{A}`]]);
  put('c10phys-s161', X`I=15\ \text{mA}=0.015\ \text{A},\quad V=9.0\ \text{V}`, 'The resistance R.', [
    ['Ohm’s law:', X`R=\frac{V}{I}=\frac{9.0}{0.015}=600\ \Omega`]]);
  put('c10phys-s162', X`R_1=250.0\ \Omega,\ R_2=150.0\ \Omega,\ R_3=350.0\ \Omega\ \text{(parallel)},\ V=24.0\ \text{V}`, 'The total current I.', [
    ['In parallel:', X`\frac1{R_{eq}}=\frac1{250}+\frac1{150}+\frac1{350}=0.00400+0.00667+0.00286=0.01352`],
    ['', X`R_{eq}=74.0\ \Omega`],
    ['Ohm’s law:', X`I=\frac{24.0}{74.0}=0.325\ \text{A}\approx0.3\ \text{A}`]]);
  put('c10phys-s163', X`P=1875\ \text{W},\quad V=120\ \text{V},\quad t=3\ \text{min}=180\ \text{s}`, 'The current I and the energy E.', [
    ['P = VI:', X`I=\frac{P}{V}=\frac{1875}{120}=15.6\ \text{A}`],
    ['Energy = power × time:', X`E=Pt=1875\times180=337500\ \text{J}`],
    ['Results:', X`15.6\ \text{A},\quad 3.4\times10^5\ \text{J}`]]);
  put('c10phys-s164', X`V=12\ \text{V},\quad R=545\ \Omega,\quad t=65\ \text{s}`, 'The energy E dissipated.', [
    ['Power in the resistor:', X`P=\frac{V^2}{R}=\frac{144}{545}=0.264\ \text{W}`],
    ['Energy:', X`E=Pt=0.264\times65=17\ \text{J}`]]);
  put('c10phys-s165', X`2\times160\ \text{W},\quad 4\times100\ \text{W},\quad t=6\ \text{h},\quad \text{Rs }8.11/\text{kWh}`, 'The cost of running them.', [
    ['Total power:', X`P=2\times160+4\times100=720\ \text{W}=0.72\ \text{kW}`],
    ['Energy in kWh:', X`E=Pt=0.72\times6=4.32\ \text{kWh}`],
    ['Cost:', X`4.32\times8.11=35.0`],
    ['Result:', X`\text{about Rs }35`]]);

  // ---------------- Unit 15 Electromagnetism ----------------
  put('c10phys-s169', X`I=30\ \text{A},\quad L=0.12\ \text{m},\quad \theta=60^\circ,\quad B=0.90\ \text{T}`, 'The force F on the wire.', [
    ['Force on a current in a magnetic field:', X`F=BIL\sin\theta=0.90\times30\times0.12\times\sin60^\circ`],
    ['', X`F=3.24\times0.866=2.8\ \text{N}`]]);
  put('c10phys-s200', X`L=1.5\ \text{m},\quad I=5\ \text{A},\quad B=0.04\ \text{T},\quad \theta=90^\circ`, 'The force F.', [
    ['F = BIL sin θ with sin 90° = 1:', X`F=0.04\times5\times1.5=0.3\ \text{N}`]]);
  put('c10phys-s201', X`I=10.0\ \text{A},\quad L=5.0\ \text{m},\quad B=5.0\times10^{-5}\ \text{T},\quad \theta=90^\circ`, 'The force F on the wire.', [
    ['F = BIL:', X`F=5.0\times10^{-5}\times10.0\times5.0=2.5\times10^{-3}\ \text{N}`]]);
  put('c10phys-s202', X`L=10\ \text{cm}=0.1\ \text{m},\quad \theta=30^\circ,\quad B=0.06\ \text{T},\quad F=0.024\ \text{N}`, 'The current I.', [
    ['From F = BIL sin θ:', X`I=\frac{F}{BL\sin\theta}=\frac{0.024}{0.06\times0.1\times0.5}=\frac{0.024}{0.003}`],
    ['Result:', X`I=8\ \text{A}`]]);
  put('c10phys-s203', X`I_1=-5\ \text{A},\quad I_2=+5\ \text{A},\quad \Delta t=0.05\ \text{s},\quad \varepsilon=2.8\ \text{V}`, 'The mutual inductance M.', [
    ['Rate of change of current:', X`\frac{\Delta I}{\Delta t}=\frac{5-(-5)}{0.05}=200\ \text{A/s}`],
    ['From ε = M ΔI/Δt:', X`M=\frac{2.8}{200}=0.014\ \text{H}=14\ \text{mH}`]]);
  put('c10phys-s204', X`V_p=120\ \text{V},\quad V_s=9600\ \text{V},\quad N_p=275`, 'The turns ratio and the number of secondary turns.', [
    ['(a) Turns ratio = voltage ratio:', X`\frac{N_s}{N_p}=\frac{V_s}{V_p}=\frac{9600}{120}=80`],
    ['(b) Secondary turns:', X`N_s=80\times275=22000`]]);
  put('c10phys-s205', X`N_p=400,\quad V_p=220\ \text{V},\quad V_s=3.0\ \text{V}`, 'The number of secondary turns N_s.', [
    ['Transformer equation:', X`\frac{N_s}{N_p}=\frac{V_s}{V_p}\Rightarrow N_s=N_p\frac{V_s}{V_p}`],
    ['Substitute (the book prints the unrounded 5.45):', X`N_s=400\times\frac{3.0}{220}=5.45`]]);
  put('c10phys-s206', X`V_p=220\ \text{V},\quad V_s=12\ \text{V}`, 'The turns ratio N_s/N_p.', [
    ['Turns ratio = voltage ratio:', X`\frac{N_s}{N_p}=\frac{V_s}{V_p}=\frac{12}{220}=0.0545`],
    ['Result (the book prints 0.05):', X`\frac{N_s}{N_p}\approx0.05\ (1:18)`]]);

  // ---------------- Unit 18 Nuclear physics ----------------
  put('c10phys-s284', X`{}^{197}_{79}\text{Au}:\ A=197,\ Z=79`, 'The number of neutrons N.', [
    ['Mass number = protons + neutrons:', X`N=A-Z=197-79=118`]]);
  put('c10phys-s285', X`{}^{220}_{86}\text{Rn}\ \xrightarrow{\ \alpha\ }\ ?`, 'The daughter nuclide.', [
    ['An alpha particle takes away 4 from A and 2 from Z:', X`A=220-4=216,\quad Z=86-2=84\ (\text{Po})`],
    ['Decay equation:', X`{}^{220}_{86}\text{Rn}\rightarrow{}^{216}_{84}\text{Po}+{}^{4}_{2}\text{He}`]]);
  put('c10phys-s287', X`T_{1/2}=8.02\ \text{days},\quad N_0=100\ \text{g},\quad t=24\ \text{days}`, 'The mass left after 24 days.', [
    ['Number of half-lives:', X`n=\frac{t}{T_{1/2}}=\frac{24}{8.02}\approx3`],
    ['After n half-lives:', X`N=\frac{N_0}{2^n}=\frac{100}{2^3}=\frac{100}{8}=12.5\ \text{g}`]]);
  put('c10phys-s288', X`T_{1/2}=15\ \text{days},\quad N_0=800\ \mu\text{g},\quad t=1\ \text{month}=30\ \text{days}`, 'The amount left after one month.', [
    ['Number of half-lives:', X`n=\frac{30}{15}=2`],
    ['After n half-lives:', X`N=\frac{800}{2^2}=\frac{800}{4}=200\ \mu\text{g}`]]);
  put('c10phys-s289', X`\text{ratio now}=\tfrac14\ \text{of a living bone},\quad T_{1/2}=5730\ \text{years}`, 'The age of the fossil.', [
    ['One fourth is two halvings:', X`\frac14=\left(\frac12\right)^2\Rightarrow n=2`],
    ['Age = number of half-lives × half-life:', X`t=2\times5730=11460\ \text{years}`]]);
})();
