/* Class 9 Physics (KPTBB): the numericals of the chapter view (DATA.physChapters[].numericals, js/data_phys.js) solved step by step in
 * the board layout of Mathematics, written and animated (owner fix #53, 2026-11-04). The book has no page book for Class 9 Physics;
 * its numericals were cards with Given / Formula / Solution / Final Answer text. js/app.js now asks SBCalc9.html(n) for each card:
 * when a record below exists the card shows an Ans button that opens js/sb_solve.js (Given / Required / Step n / ✓ box, and the
 * animated board of js/vr_auto.js). Records are keyed "<chapter>:<num>" and stored as CLS6_SOLUTIONS["c9phys-<chapter>-<num>"].
 * Every value worked again by hand; misprints named in the steps. Loaded after js/data_phys.js. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  const X = String.raw;
  const REC = {};
  const put = (key, given, req, steps, answer) => {
    REC[key] = {given: {en: '', m: given}, req, answer, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]}))};
  };

  // ---------------- Unit 1 Physical quantities and measurement ----------------
  put('1:1.1', X`d=384{,}400{,}000\ \text{m}`, 'The distance in standard form.', [
    ['Put the decimal after the first non-zero digit: it moves 8 places to the left, so the power is +8:', X`384400000\ \text{m}=3.844\times10^8\ \text{m}`]], '3.844 × 10⁸ m');
  put('1:1.2', X`1\ \text{y}=365\ \text{d},\ 1\ \text{d}=24\ \text{h},\ 1\ \text{h}=60\ \text{min},\ 1\ \text{min}=60\ \text{s}`, 'The seconds in a year, in standard form.', [
    ['Multiply the conversion factors:', X`1\ \text{y}=365\times24\times60\times60\ \text{s}=31536000\ \text{s}`],
    ['Move the decimal 7 places to the left:', X`1\ \text{y}=3.1536\times10^7\ \text{s}`]], '1 y = 3.1536 × 10⁷ s');
  put('1:1.3', X`\text{bond length}=0.000000000074\ \text{m}`, 'The bond length in standard form.', [
    ['Move the decimal 11 places to the right, so the power is −11:', X`0.000000000074\ \text{m}=7.4\times10^{-11}\ \text{m}`]], '7.4 × 10⁻¹¹ m');
  put('1:1.4', X`m=2.0\ \text{fg},\quad 1\ \text{fg}=10^{-15}\ \text{g},\quad 1\ \text{kg}=10^3\ \text{g}`, 'The mass in kg.', [
    ['Femtogram to gram:', X`2.0\ \text{fg}=2.0\times10^{-15}\ \text{g}`],
    ['Gram to kilogram (divide by 10³):', X`2.0\times10^{-15}\ \text{g}=\frac{2.0\times10^{-15}}{10^3}\ \text{kg}=2.0\times10^{-18}\ \text{kg}`]], '2 × 10⁻¹⁸ kg');
  put('1:1.5', X`d=489\ \text{km},\quad 1\ \text{km}=10^3\ \text{m},\quad 1\ \text{Mm}=10^6\ \text{m}`, 'The distance in megametres.', [
    ['Kilometre to metre:', X`489\ \text{km}=489\times10^3\ \text{m}`],
    ['Metre to megametre (divide by 10⁶):', X`\frac{489\times10^3}{10^6}\ \text{Mm}=489\times10^{-3}\ \text{Mm}=0.489\ \text{Mm}`]], '0.489 Mm');
  put('1:1.6', X`1\ \text{L}=\text{cube of side }l=10\ \text{cm},\quad 1\ \text{cm}=10^{-2}\ \text{m}`, 'The volume in cm³ and in m³.', [
    ['(a) Volume of the cube:', X`V=l^3=(10\ \text{cm})^3=10^3\ \text{cm}^3`],
    ['(b) Cube the conversion factor:', X`1\ \text{cm}^3=(10^{-2}\ \text{m})^3=10^{-6}\ \text{m}^3`],
    ['', X`10^3\ \text{cm}^3=10^3\times10^{-6}\ \text{m}^3=10^{-3}\ \text{m}^3`],
    ['Results:', X`10^3\ \text{cm}^3,\quad 10^{-3}\ \text{m}^3`]], '(a) 10³ cm³; (b) 10⁻³ m³');

  // ---------------- Unit 2 Kinematics ----------------
  put('2:2.1', X`s=330\ \text{mm}=0.330\ \text{m},\quad t=2\ \text{min }20\ \text{s}=140\ \text{s}`, 'The speed of the snail.', [
    ['Average speed = distance ÷ time:', X`\langle v\rangle=\frac{s}{t}=\frac{0.330\ \text{m}}{140\ \text{s}}`],
    ['Result:', X`\langle v\rangle=0.0024\ \text{m/s}`]], '⟨v⟩ = 0.0024 m/s');
  put('2:2.2', X`\text{1200 m east, then 600 m back},\quad t=5\ \text{min}=300\ \text{s}`, 'Her average velocity and average speed.', [
    ['Distance and displacement:', X`s=1200+600=1800\ \text{m},\quad \Delta\vec s=1200-600=600\ \text{m East}`],
    ['(a) Average velocity:', X`\langle\vec v\rangle=\frac{600\ \text{m}}{300\ \text{s}}=2\ \text{m/s East}`],
    ['(b) Average speed:', X`\langle v\rangle=\frac{1800\ \text{m}}{300\ \text{s}}=6\ \text{m/s}`],
    ['Results:', X`2\ \text{m/s East},\quad 6\ \text{m/s}`]], 'Average velocity 2 m/s East; average speed 6 m/s');
  put('2:2.3', X`v_i=0,\quad v_f=140\ \text{km/h East},\quad t=17.6\ \text{s}`, 'The acceleration a.', [
    ['Change km/h to m/s:', X`v_f=\frac{140\times10^3\ \text{m}}{3600\ \text{s}}=38.9\ \text{m/s}`],
    ['Acceleration:', X`a=\frac{v_f-v_i}{t}=\frac{38.9-0}{17.6}`],
    ['Result:', X`a=2.2\ \text{m/s}^2\ \text{East}`]], 'a = 2.2 m/s² East');
  put('2:2.4', X`\text{graph: }O(0,0),\ A(10,25),\ B(40,25),\ C(45,0);\ t\ \text{in s},\ v\ \text{in m/s}`, 'The accelerations, the total distance and the average speed.', [
    ['(a)(i) Slope of OA:', X`a=\frac{25-0}{10-0}=2.5\ \text{m/s}^2`],
    ['(ii) Slope of AB (speed constant):', X`a=\frac{25-25}{40-10}=0\ \text{m/s}^2`],
    ['(iii) Slope of BC (slowing down):', X`a=\frac{0-25}{45-40}=-5\ \text{m/s}^2`],
    ['(b) Distance = area under the graph:', X`S=\tfrac12(10)(25)+(30)(25)+\tfrac12(5)(25)=125+750+62.5=937.5\ \text{m}`],
    ['(c) Average speed:', X`\langle v\rangle=\frac{937.5}{45}=20.8\ \text{m/s}`]], '2.5 m/s², 0 m/s², −5 m/s²; distance 937.5 m; average speed 20.8 m/s');
  put('2:2.5', X`v_i=0,\quad a=1.9\ \text{m/s}^2,\quad t=22\ \text{s}`, 'The final velocity and the distance.', [
    ['(a) First equation of motion:', X`v_f=v_i+at=0+1.9\times22=41.8\ \text{m/s}`],
    ['(b) Second equation of motion:', X`s=v_it+\tfrac12at^2=0+\tfrac12\times1.9\times22^2=459.8\ \text{m}`],
    ['Results:', X`v_f=41.8\ \text{m/s},\quad s=459.8\ \text{m}`]], 'v_f = 41.8 m/s; s = 459.8 m');
  put('2:2.6', X`v_i=0,\quad v_f=295\ \text{km/h},\quad a=2.80\ \text{m/s}^2`, 'The minimum runway length s.', [
    ['Change km/h to m/s:', X`v_f=\frac{295\times10^3}{3600}=81.9\ \text{m/s}`],
    ['Third equation of motion:', X`2as=v_f^2-v_i^2\Rightarrow s=\frac{v_f^2-v_i^2}{2a}=\frac{(81.9)^2}{2\times2.80}=\frac{6707.6}{5.6}`],
    ['Result (three significant figures):', X`s=1.20\times10^3\ \text{m}=1.20\ \text{km}`]], 's = 1.20 × 10³ m = 1.20 km');
  put('2:2.7', X`v_i=0,\quad t=3.2\ \text{s},\quad g=9.8\ \text{m/s}^2`, 'The height of the bridge and the final velocity.', [
    ['(a) Height:', X`h=v_it+\tfrac12gt^2=0+\tfrac12\times9.8\times3.2^2=50.2\ \text{m}`],
    ['(b) Final velocity:', X`v_f=v_i+gt=0+9.8\times3.2=31.4\ \text{m/s}`],
    ['Results:', X`h\approx50\ \text{m},\quad v_f\approx31\ \text{m/s}`]], 'a. h = 50 m; b. v_f = 31 m/s');

  // ---------------- Unit 3 Dynamics ----------------
  put('3:3.1', X`F=50\ \text{N},\quad m=10\ \text{kg}`, 'The acceleration a.', [
    ['Newton’s second law F = ma:', X`a=\frac{F}{m}=\frac{50}{10}=5\ \text{m/s}^2`]], 'a = 5 m/s²');
  put('3:3.2', X`M=3\ \text{kg},\quad m=0.05\ \text{kg},\quad v=200\ \text{m/s},\quad \text{total momentum before}=0`, 'The recoil velocity of the gun.', [
    ['Momentum is conserved:', X`0=MV+mv\Rightarrow V=-\frac{mv}{M}`],
    ['Substitute:', X`V=-\frac{0.05\times200}{3}=-\frac{10}{3}=-3.33\ \text{m/s}`],
    ['The minus sign means backwards:', X`V=3.33\ \text{m/s backward}`]], 'Recoil velocity = 3.33 m/s (backward)');
  put('3:3.3', X`m=2200\ \text{kg},\quad v_i=94\ \text{km/h},\quad v_f=0,\quad t=10\ \text{s}`, 'The braking force F.', [
    ['Change km/h to m/s:', X`v_i=\frac{94}{3.6}=26.1\ \text{m/s}`],
    ['Deceleration:', X`a=\frac{v_f-v_i}{t}=\frac{0-26.1}{10}=-2.61\ \text{m/s}^2`],
    ['Braking force:', X`F=ma=2200\times2.61\approx5742\ \text{N}`]], 'Braking force ≈ 5742 N');
  put('3:3.4', X`m=5\ \text{kg},\quad F=20\ \text{N},\quad \mu_k=0.3,\quad g=10\ \text{m/s}^2`, 'The acceleration a.', [
    ['Friction force:', X`f_k=\mu_kmg=0.3\times5\times10=15\ \text{N}`],
    ['Net force:', X`F_{net}=20-15=5\ \text{N}`],
    ['Acceleration:', X`a=\frac{F_{net}}{m}=\frac{5}{5}=1\ \text{m/s}^2`]], 'a = 1 m/s²');

  // Unit 3 worked examples and assignments: stored as {question: {text}, solution: {text}}, which the cards showed as
  // "undefined" / "[object Object]"; S3 gives the missing question text, the records give the steps.
  const S3 = {
    'Example 3.2': 'Example 3.2 — WEIGHT ON EARTH AND MOON. A girl has a mass of 60 kg. Find her weight on the Earth (g_E = 9.8 m/s²) and on the Moon (g_M = 1.6 m/s²).',
    'Example 3.4': 'Example 3.4 — CAR CRASH. A 1200 kg car moving east at 15.0 m/s hits a wall and stops. Find the average force on the car (a) if its front crumples and it stops in 0.25 s, (b) if it is rigid and stops in 0.040 s.',
    'Example 3.6': 'Example 3.6 — RIFLE RECOIL. An AK47 rifle of mass 4 kg fires a bullet of mass 8 g with a speed of 715 m/s. Find the recoil velocity of the rifle.',
    'Example 3.7': 'Example 3.7 — COEFFICIENT OF FRICTION (wood on wood), worked in the lesson.'
  };
  put('3:Example 3.1', X`a=6.00\ \text{m/s}^2,\quad m_c=0.16\ \text{kg},\quad m_s=4.00\ \text{kg}`, 'The force on each ball.', [
    ['Newton’s second law, cricket ball:', X`F_c=m_ca=0.16\times6.00=0.96\ \text{N}`],
    ['Shot-put ball:', X`F_s=m_sa=4.00\times6.00=24\ \text{N}`],
    ['For the same acceleration the larger mass needs the larger force:', X`F_c=0.96\ \text{N},\quad F_s=24\ \text{N}`]], 'F_c = 0.96 N; F_s = 24 N');
  put('3:Example 3.2', X`m=60\ \text{kg},\quad g_E=9.8\ \text{m/s}^2,\quad g_M=1.6\ \text{m/s}^2`, 'Her weight on the Earth and on the Moon.', [
    ['(a) On the Earth:', X`w_E=mg_E=60\times9.8=588\ \text{N}`],
    ['(b) On the Moon:', X`w_M=mg_M=60\times1.6=96\ \text{N}`]], 'w_E = 588 N; w_M = 96 N');
  put('3:Assignment 3.2', X`w_M=250\ \text{N},\quad g_M=1.6\ \text{m/s}^2,\quad g_E=9.8\ \text{m/s}^2`, 'The weight on the Earth and the mass on the Moon.', [
    ['Mass from the Moon weight (mass is the same everywhere):', X`m=\frac{w_M}{g_M}=\frac{250}{1.6}=156\ \text{kg}`],
    ['Weight on the Earth:', X`w_E=mg_E=156.25\times9.8=1531\ \text{N}`],
    ['Results:', X`w_E\approx1.53\times10^3\ \text{N},\quad m=156\ \text{kg}`]], 'Weight on Earth ≈ 1531 N; mass on the Moon 156 kg (the same as on Earth)');
  put('3:Example 3.3', X`m=6\ \text{g}=0.006\ \text{kg},\quad v=62\ \text{m/s}`, 'The momentum P.', [
    ['P = mv:', X`P=0.006\times62=0.372\ \text{kg m/s}=0.372\ \text{N s}`]], 'P = 0.372 N s');
  put('3:Example 3.4', X`m=1200\ \text{kg},\quad v_i=15.0\ \text{m/s [E]},\quad v_f=0,\quad \Delta t=0.25\ \text{s or }0.040\ \text{s}`, 'The average force in each case.', [
    ['Change in momentum (the same in both cases):', X`\Delta p=m(v_f-v_i)=1200(0-15.0)=-18000\ \text{kg m/s [E]}`],
    ['(a) Crumpling car:', X`F=\frac{\Delta p}{\Delta t}=\frac{-18000}{0.25}=-72000\ \text{N [E]}=7.2\times10^4\ \text{N [W]}`],
    ['(b) Rigid car:', X`F=\frac{-18000}{0.040}=-450000\ \text{N [E]}=4.5\times10^5\ \text{N [W]}`],
    ['The rigid car feels more than 6 times the force:', X`7.2\times10^4\ \text{N [W]},\quad 4.5\times10^5\ \text{N [W]}`]], '(a) 7.2 × 10⁴ N [W] (b) 4.5 × 10⁵ N [W]');
  put('3:Example 3.5', X`m_1=0.05\ \text{kg},\ u_1=0.50\ \text{m/s},\ m_2=0.20\ \text{kg},\ u_2=0,\ v_1=-0.30\ \text{m/s}`, 'The final velocity of ball B.', [
    ['Conservation of momentum:', X`m_1u_1+m_2u_2=m_1v_1+m_2v_2\Rightarrow v_2=\frac{m_1u_1+m_2u_2-m_1v_1}{m_2}`],
    ['Substitute:', X`v_2=\frac{0.05(0.50)+0-0.05(-0.30)}{0.20}=\frac{0.025+0.015}{0.20}`],
    ['Result:', X`v_2=0.2\ \text{m/s (to the right)}`]], 'v₂ = 0.2 m/s');
  put('3:Example 3.6', X`m_b=8\ \text{g}=0.008\ \text{kg},\quad v_b=715\ \text{m/s},\quad m_g=4\ \text{kg}`, 'The recoil velocity of the rifle.', [
    ['Momentum before firing is zero:', X`0=m_bv_b+m_gv_g\Rightarrow v_g=-\frac{m_bv_b}{m_g}`],
    ['Substitute:', X`v_g=-\frac{0.008\times715}{4}=-\frac{5.72}{4}`],
    ['The minus sign means opposite to the bullet:', X`v_g=-1.43\ \text{m/s}`]], 'Recoil speed 1.43 m/s, opposite to the bullet');
  put('3:Assignment 3.6', X`M=200\ \text{kg},\quad m=10\ \text{kg},\quad v=90\ \text{m/s}`, 'The recoil speed of the cannon.', [
    ['Momentum before firing is zero:', X`MV=mv\Rightarrow V=\frac{mv}{M}`],
    ['Result:', X`V=\frac{10\times90}{200}=4.5\ \text{m/s}`]], '4.5 m/s');
  put('3:Example 3.8', X`m_1=1200\ \text{kg (counterweight)},\quad m_2=1000\ \text{kg (elevator)},\quad g=9.8\ \text{m/s}^2`, 'The acceleration and the tension in the cable.', [
    ['(a) Atwood machine; the heavier counterweight goes down, the elevator up:', X`a=\frac{m_1-m_2}{m_1+m_2}g=\frac{200}{2200}\times9.8=0.89\ \text{m/s}^2`],
    ['(b) Tension:', X`T=\frac{2m_1m_2}{m_1+m_2}g=\frac{2\times1200\times1000}{2200}\times9.8`],
    ['Result:', X`T=10691\ \text{N}`]], 'a = 0.89 m/s²; T = 10691 N');

  // ---------------- Unit 4 Turning effect of force ----------------
  put('4:4.1', X`m_1=60\ \text{kg at }d_1=2\ \text{m},\quad m_2=40\ \text{kg}`, 'The distance d₂ of the 40 kg person.', [
    ['Principle of moments (g cancels):', X`m_1gd_1=m_2gd_2\Rightarrow60\times2=40\times d_2`],
    ['Solve:', X`d_2=\frac{120}{40}=3\ \text{m}`]], 'd₂ = 3 m from the pivot');
  put('4:4.2', X`F=50\ \text{N},\quad \theta=37^\circ,\quad \cos37^\circ=0.8,\quad \sin37^\circ=0.6`, 'The horizontal and vertical components.', [
    ['Horizontal component:', X`F_x=F\cos\theta=50\times0.8=40\ \text{N}`],
    ['Vertical component:', X`F_y=F\sin\theta=50\times0.6=30\ \text{N}`],
    ['Results:', X`F_x=40\ \text{N},\quad F_y=30\ \text{N}`]], 'Horizontal 40 N, vertical 30 N');
  put('4:4.3', X`F=20\ \text{N (perpendicular)},\quad d=1.5\ \text{m}`, 'The torque τ about the hinge.', [
    ['Torque = force × moment arm:', X`\tau=Fd=20\times1.5=30\ \text{N m}`]], 'Torque = 30 N m');

  // ---------------- Unit 5 Gravitation ----------------
  put('5:5.1', X`M=6\times10^{24}\ \text{kg},\ m=7\times10^{22}\ \text{kg},\ r=3.84\times10^8\ \text{m},\ G=6.67\times10^{-11}`, 'The gravitational force F.', [
    ['Newton’s law of gravitation:', X`F=\frac{GMm}{r^2}=\frac{6.67\times10^{-11}\times6\times10^{24}\times7\times10^{22}}{(3.84\times10^8)^2}`],
    ['Work out top and bottom:', X`F=\frac{2.80\times10^{37}}{1.47\times10^{17}}`],
    ['Result (the stored working said 2.02; the division gives 1.9):', X`F=1.9\times10^{20}\ \text{N}`]], 'F ≈ 1.9 × 10²⁰ N');
  put('5:5.2', X`h=R=6400\ \text{km},\quad g_0=9.8\ \text{m/s}^2`, 'The value of g at height h.', [
    ['g falls as 1/r², with r = R + h = 2R:', X`g_h=g_0\frac{R^2}{(R+h)^2}=g_0\frac{R^2}{(2R)^2}=\frac{g_0}{4}`],
    ['Result:', X`g_h=\frac{9.8}{4}=2.45\ \text{m/s}^2`]], 'g_h = 2.45 m/s²');
  put('5:5.3', X`T_E=365\ \text{days},\quad r_E=1.5\times10^{11}\ \text{m},\quad r_M=2.28\times10^{11}\ \text{m}`, 'The orbital period of Mars.', [
    ['Kepler’s third law:', X`\frac{T_M^2}{T_E^2}=\frac{r_M^3}{r_E^3}=\left(\frac{2.28}{1.5}\right)^3=1.52^3=3.51`],
    ['', X`T_M=365\times\sqrt{3.51}=365\times1.874=684\ \text{days}`],
    ['Result (the true value is 687 days):', X`T_M\approx684\ \text{days}\approx1.88\ \text{years}`]], 'T_M ≈ 684 days (about 687 days, 1.88 Earth years)');

  // ---------------- Unit 6 Work and energy ----------------
  put('6:6.1', X`F=50\ \text{N},\quad d=10\ \text{m},\quad \theta=37^\circ,\quad \cos37^\circ=0.8`, 'The work done W.', [
    ['Only the part along the motion works:', X`W=Fd\cos\theta=50\times10\times0.8=400\ \text{J}`]], 'W = 400 J');
  put('6:6.2', X`m=1000\ \text{kg},\quad v=20\ \text{m/s}`, 'The kinetic energy.', [
    ['', X`E_K=\tfrac12mv^2=\tfrac12\times1000\times20^2=200000\ \text{J}=200\ \text{kJ}`]], 'E_K = 200 kJ');
  put('6:6.3', X`m=5\ \text{kg},\quad h=20\ \text{m},\quad g=10\ \text{m/s}^2`, 'The speed just before it hits the ground.', [
    ['Loss of P.E. = gain of K.E.:', X`mgh=\tfrac12mv^2\Rightarrow v=\sqrt{2gh}`],
    ['Result:', X`v=\sqrt{2\times10\times20}=\sqrt{400}=20\ \text{m/s}`]], 'v = 20 m/s');
  put('6:6.4', X`F=500\ \text{N},\quad d=4\ \text{m},\quad t=10\ \text{s}`, 'The power P.', [
    ['Work done:', X`W=Fd=500\times4=2000\ \text{J}`],
    ['Power:', X`P=\frac{W}{t}=\frac{2000}{10}=200\ \text{W}`]], 'P = 200 W');
  put('6:6.5', X`W=6000\ \text{J},\quad t=1\ \text{min}=60\ \text{s}`, 'The power in watts and kilowatts.', [
    ['', X`P=\frac{W}{t}=\frac{6000}{60}=100\ \text{W}=0.1\ \text{kW}`]], 'P = 100 W = 0.1 kW');

  // ---------------- Unit 7 Properties of matter ----------------
  put('7:7.1', X`m=200\ \text{g}=0.2\ \text{kg},\quad V=80\ \text{cm}^3=80\times10^{-6}\ \text{m}^3`, 'The density ρ.', [
    ['Density = mass ÷ volume:', X`\rho=\frac{0.2}{80\times10^{-6}}=2500\ \text{kg/m}^3`]], 'ρ = 2500 kg/m³');
  put('7:7.2', X`A_1=5\ \text{cm}^2,\quad A_2=500\ \text{cm}^2,\quad F_1=200\ \text{N}`, 'The force F₂ of the large piston.', [
    ['Pascal’s law: equal pressure on both pistons:', X`\frac{F_1}{A_1}=\frac{F_2}{A_2}\Rightarrow F_2=F_1\frac{A_2}{A_1}`],
    ['Result:', X`F_2=200\times\frac{500}{5}=20000\ \text{N}=20\ \text{kN}`]], 'F₂ = 20 kN');
  put('7:7.3', X`W_{air}=5\ \text{N},\quad W_{water}=3.5\ \text{N},\quad \rho_w=1000\ \text{kg/m}^3,\quad g=10\ \text{m/s}^2`, 'The upthrust and the density of the stone.', [
    ['Upthrust = loss of weight:', X`U=5-3.5=1.5\ \text{N}`],
    ['Volume of water pushed aside = stone’s volume:', X`V=\frac{U}{\rho_wg}=\frac{1.5}{1000\times10}=1.5\times10^{-4}\ \text{m}^3`],
    ['Density = mass ÷ volume, mass = W/g:', X`\rho=\frac{5/10}{1.5\times10^{-4}}=3333\ \text{kg/m}^3`]], 'Upthrust 1.5 N; density ≈ 3333 kg/m³');

  // ---------------- Unit 8 Thermal properties of matter ----------------
  put('8:8.1', X`T=37^\circ\text{C}`, 'The temperature in °F and in K.', [
    ['Fahrenheit:', X`T_F=\tfrac95T_C+32=\tfrac95\times37+32=66.6+32=98.6^\circ\text{F}`],
    ['Kelvin:', X`T_K=T_C+273=37+273=310\ \text{K}`]], '37 °C = 98.6 °F = 310 K');
  put('8:8.2', X`l_0=200\ \text{m},\quad \alpha=12\times10^{-6}\ \text{K}^{-1},\quad T_0=20^\circ\text{C},\ T_1=-5^\circ\text{C},\ T_2=50^\circ\text{C}`, 'The contraction and the expansion.', [
    ['(a) Cooling to −5 °C:', X`\Delta l_1=\alpha l_0\Delta T=12\times10^{-6}\times200\times(-25)=-0.06\ \text{m}=-6\ \text{cm}`],
    ['(b) Heating to 50 °C:', X`\Delta l_2=12\times10^{-6}\times200\times30=0.072\ \text{m}=7.2\ \text{cm}`],
    ['Range the joints must allow:', X`6+7.2=13.2\ \text{cm}`]], 'Contracts 6 cm, expands 7.2 cm (range 13.2 cm)');
  put('8:8.3', X`l_0=0.300\ \text{m},\ V_0=5.30\times10^{-5}\ \text{m}^3,\ \alpha=9.00\times10^{-6}\ \text{K}^{-1},\ \Delta T=65\ \text{K}`, 'The increase in length and in volume.', [
    ['(a)', X`\Delta l=\alpha l_0\Delta T=9.00\times10^{-6}\times0.300\times65=1.76\times10^{-4}\ \text{m}`],
    ['(b) γ = 3α:', X`\Delta V=3\alpha V_0\Delta T=3\times9.00\times10^{-6}\times5.30\times10^{-5}\times65=9.30\times10^{-8}\ \text{m}^3`],
    ['Results:', X`1.76\times10^{-4}\ \text{m},\quad 93.0\times10^{-9}\ \text{m}^3`]], '(a) 1.76 × 10⁻⁴ m (b) 93.0 × 10⁻⁹ m³');
  put('8:8.4', X`V_0=37000\ \text{L},\quad \gamma=9.5\times10^{-4}\ \text{K}^{-1},\quad \Delta T=0-50=-50\ \text{K}`, 'The change in volume and the litres delivered.', [
    ['Change in volume:', X`\Delta V=\gamma V_0\Delta T=9.5\times10^{-4}\times37000\times(-50)=-1757.5\ \text{L}\approx-1760\ \text{L}`],
    ['Volume delivered:', X`V_D=V_0+\Delta V=37000-1760=35240\ \text{L}`]], 'ΔV = −1760 L; delivered 35240 L');
  put('8:8.5', X`m=0.5\ \text{kg},\quad c=4190\ \text{J kg}^{-1}\text{K}^{-1},\quad T:10^\circ\text{C}\rightarrow65^\circ\text{C}`, 'The heat needed ΔQ.', [
    ['Rise in temperature:', X`\Delta T=65-10=55\ \text{K}`],
    ['Heat = c m ΔT:', X`\Delta Q=4190\times0.5\times55=115225\ \text{J}`],
    ['The book prints 104750 J (it uses 50 K); with ΔT = 55 K:', X`\Delta Q=1.15\times10^5\ \text{J}`]], '115225 J (the book prints 104750 J, using 50 K instead of 55 K)');
  put('8:8.6', X`m=1.3\ \text{kg},\ T:-10\rightarrow0^\circ\text{C},\ c=2.2\times10^3\ \text{J/kg K},\ L_f=3.3\times10^5\ \text{J/kg}`, 'The heat needed to melt the ice.', [
    ['Warm the ice to 0 °C:', X`\Delta Q_1=cm\Delta T=2200\times1.3\times10=2.86\times10^4\ \text{J}`],
    ['Melt it:', X`\Delta Q_2=mL_f=1.3\times3.3\times10^5=4.29\times10^5\ \text{J}`],
    ['Total:', X`\Delta Q=2.86\times10^4+4.29\times10^5=4.58\times10^5\ \text{J}`]], 'ΔQ = 4.58 × 10⁵ J');

  // ---------------- Unit 9 Transfer of heat ----------------
  put('9:9.1', X`k=0.010\ \text{W/m K},\ A=0.950\ \text{m}^2,\ L=0.0250\ \text{m},\ \Delta T=35\ \text{K}`, 'The rate of energy transfer.', [
    ['Rate of conduction:', X`\frac{Q}{t}=\frac{kA\Delta T}{L}=\frac{0.010\times0.950\times35}{0.0250}`],
    ['Result:', X`\frac{Q}{t}=13.3\ \text{W}=13.3\ \text{J/s}`]], '13.3 W = 13.3 J/s');

  // ---------------- the textbook's own exercise numericals (textbookExercise.numericalQuestions) ----------------
  // These were not shown in Solved Exercises (it lists ch.numericals); they are put at the top of that list below, each with an Ans.
  const TB = {};
  const tb = (key, given, req, steps, answer) => { TB[key] = {given: {en: '', m: given}, req, answer, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]}))}; };
  tb('1.1', X`\text{a. }10^{-21}\ \text{kg}\quad\text{b. }3.00\times10^{18}\ \text{m}\quad\text{c. }149.6\ \text{million km}`, 'Each quantity with a prefix and as a power of ten.', [
    ['a. 1 kg = 10³ g, so 10⁻²¹ kg = 10⁻¹⁸ g; atto (a) = 10⁻¹⁸:', X`10^{-21}\ \text{kg}=10^{-18}\ \text{g}=1\ \text{ag}`],
    ['b. exa (E) = 10¹⁸:', X`3.00\times10^{18}\ \text{m}=3.00\ \text{Em}`],
    ['c. million = 10⁶ and 1 km = 10³ m:', X`149.6\times10^6\times10^3\ \text{m}=1.496\times10^{11}\ \text{m}=149.6\ \text{Gm}`],
    ['Results:', X`1\ \text{ag},\quad 3.00\ \text{Em},\quad 149.6\ \text{Gm}`]], 'a. 10⁻¹⁸ g = 1 ag; b. 3.00 Em; c. 1.496 × 10¹¹ m = 149.6 Gm');
  tb('1.2', X`1\ \text{Å}=10^{-10}\ \text{m},\quad 1\ \text{nm}=10^{-9}\ \text{m},\quad 1\ \text{fm}=10^{-15}\ \text{m}`, 'Nanometres and femtometres in 1 Å, and ångströms in 1 m.', [
    ['a.', X`\frac{10^{-10}\ \text{m}}{10^{-9}\ \text{m}}=10^{-1}\Rightarrow1\ \text{Å}=0.1\ \text{nm}`],
    ['b.', X`\frac{10^{-10}}{10^{-15}}=10^5\Rightarrow1\ \text{Å}=10^5\ \text{fm}`],
    ['c.', X`\frac{1\ \text{m}}{10^{-10}\ \text{m}}=10^{10}\Rightarrow1\ \text{m}=10^{10}\ \text{Å}`],
    ['Results:', X`0.1\ \text{nm},\quad 10^5\ \text{fm},\quad 10^{10}\ \text{Å}`]], 'a. 0.1 nm; b. 10⁵ fm; c. 10¹⁰ Å');
  tb('1.3', X`c=299{,}792{,}458\ \text{m/s}`, 'Scientific notation; five and three significant figures.', [
    ['a. Decimal after the first digit, moved 8 places:', X`c=2.99792458\times10^8\ \text{m/s}`],
    ['b. i. Five significant figures (the next digit 9 rounds up):', X`c=2.9979\times10^8\ \text{m/s}`],
    ['ii. Three significant figures:', X`c=3.00\times10^8\ \text{m/s}`]], 'a. 2.99792458 × 10⁸ m/s; b. i. 2.9979 × 10⁸ m/s, ii. 3.00 × 10⁸ m/s');
  tb('1.4', X`\text{nano}=10^{-9},\ \text{mega}=10^6,\ \text{giga}=10^9,\ \text{pico}=10^{-12},\ \text{milli}=10^{-3}`, 'Each quantity as a power of ten.', [
    ['a, b:', X`7\ \text{nm}=7\times10^{-9}\ \text{m},\quad 96\ \text{MW}=96\times10^6\ \text{W}=9.6\times10^7\ \text{W}`],
    ['c, d:', X`2\ \text{GB}=2\times10^9\ \text{bytes},\quad 43\ \text{pF}=43\times10^{-12}\ \text{F}=4.3\times10^{-11}\ \text{F}`],
    ['e:', X`2\ \text{mm}=2\times10^{-3}\ \text{m}`]], 'a. 7 × 10⁻⁹ m; b. 9.6 × 10⁷ W; c. 2 × 10⁹ bytes; d. 4.3 × 10⁻¹¹ F; e. 2 × 10⁻³ m');
  tb('1.5', X`\text{a. }0.000000000005\ \text{kg}\quad\text{b. }1{,}390{,}000{,}000\ \text{m}`, 'Each number in standard form.', [
    ['a. Move the decimal 12 places to the right (power −12):', X`5\times10^{-12}\ \text{kg}`],
    ['b. Move the decimal 9 places to the left (power +9):', X`1.39\times10^9\ \text{m}`]], 'a. 5 × 10⁻¹² kg; b. 1.39 × 10⁹ m');
  tb('2.1', X`v_i=15\ \text{m/s west}=-15\ \text{m/s},\quad v_f=25\ \text{m/s east}=+25\ \text{m/s},\quad t=0.10\ \text{s}`, 'The acceleration of the ball.', [
    ['Take east as positive:', X`a=\frac{v_f-v_i}{t}=\frac{25-(-15)}{0.10}=\frac{40}{0.10}`],
    ['Result:', X`a=400\ \text{m/s}^2\ \text{East}`]], '400 m/s² East');
  tb('2.2', X`v_i=25\ \text{m/s},\quad a=-20\ \text{m/s}^2,\quad t=2.0\ \text{s}`, 'The displacement after 2.0 s.', [
    ['Second equation of motion:', X`S=v_it+\tfrac12at^2=25\times2.0+\tfrac12(-20)(2.0)^2=50-40`],
    ['Result (with the acceleration kept constant, as the question means):', X`S=10\ \text{m}`]], '10 m');
  tb('2.3', X`v_i=0,\quad S=0.750\ \text{m},\quad a=5.35\times10^5\ \text{m/s}^2`, 'The exit speed of the bullet.', [
    ['Third equation of motion:', X`v_f^2=v_i^2+2aS=0+2\times5.35\times10^5\times0.750=8.03\times10^5`],
    ['Result:', X`v_f=\sqrt{8.03\times10^5}=896\ \text{m/s}`]], '896 m/s');
  tb('2.4', X`v_i=18\ \text{m/s},\quad a=-3.65\ \text{m/s}^2,\quad v_f=0,\quad d=20.0\ \text{m}`, 'Whether she can stop in time.', [
    ['Stopping distance from 2aS = v_f² − v_i²:', X`S=\frac{0-18^2}{2(-3.65)}=\frac{324}{7.3}=44.4\ \text{m}`],
    ['Compare with the 20.0 m she has:', X`44.4\ \text{m}>20.0\ \text{m}`],
    ['Result:', X`\text{No, she cannot stop in time}`]], 'No: she needs 44.4 m to stop, but has only 20.0 m');
  tb('2.5', X`v_i=5\ \text{m/s},\quad a=2\ \text{m/s}^2,\quad t=6.00\ \text{s}`, 'The distance and the velocity after 6.00 s.', [
    ['Distance:', X`S=v_it+\tfrac12at^2=5\times6+\tfrac12\times2\times36=30+36=66\ \text{m}`],
    ['Velocity:', X`v_f=v_i+at=5+2\times6=17\ \text{m/s}`],
    ['Results:', X`66\ \text{m},\quad 17\ \text{m/s}`]], '66 m; 17 m/s');
  tb('2.6', X`h=50\ \text{m},\quad v_f=0\ \text{at the top},\quad g=9.8\ \text{m/s}^2`, 'The speed of throwing.', [
    ['Third equation for upward motion:', X`v_f^2=v_i^2-2gh\Rightarrow v_i=\sqrt{2gh}`],
    ['Result:', X`v_i=\sqrt{2\times9.8\times50}=\sqrt{980}=31.3\ \text{m/s}`]], '31.3 m/s');
  tb('8.1', X`\Delta T=7^\circ\text{C};\quad T_1=4.0^\circ\text{C},\quad T_2=-160^\circ\text{C}`, 'The temperatures in K and °F.', [
    ['a. A difference: 1 °C = 1 K = 1.8 °F:', X`7^\circ\text{C}=7\ \text{K}=7\times1.8=12.6\approx13^\circ\text{F}`],
    ['b. 4.0 °C:', X`T_F=\tfrac95(4.0)+32=39.2^\circ\text{F},\quad T_K=4+273=277\ \text{K}`],
    ['−160 °C (the book prints 115 K):', X`T_F=\tfrac95(-160)+32=-256^\circ\text{F},\quad T_K=-160+273=113\ \text{K}`]]);
  tb('8.2', X`l_0=1\ \text{m},\quad \alpha=8.8\times10^{-6}\ \text{K}^{-1},\quad \Delta T=1.0\ \text{K}`, 'The change in length.', [
    ['', X`\Delta l=\alpha l_0\Delta T=8.8\times10^{-6}\times1\times1.0=8.8\times10^{-6}\ \text{m}`]]);
  tb('8.3', X`l_0=1200\ \text{km}=1.2\times10^6\ \text{m},\ \alpha=12\times10^{-6}\ \text{K}^{-1},\ T_0=25^\circ\text{C}`, 'The contraction at 15 °C and the expansion at 40 °C.', [
    ['Contraction (ΔT = 10 K):', X`\Delta l=12\times10^{-6}\times1.2\times10^6\times10=144\ \text{m}`],
    ['Expansion (ΔT = 15 K):', X`\Delta l=12\times10^{-6}\times1.2\times10^6\times15=216\ \text{m}`],
    ['Results:', X`144\ \text{m},\quad 216\ \text{m}`]]);
  tb('8.4', X`V_0=800\ \text{cm}^3,\quad \gamma=57\times10^{-6}\ \text{K}^{-1},\quad \Delta T=52-20=32\ \text{K}`, 'The new volume.', [
    ['Increase in volume:', X`\Delta V=\gamma V_0\Delta T=57\times10^{-6}\times800\times32=1.459\ \text{cm}^3`],
    ['The book’s key 1.228 cm³ does not follow from its data; new volume:', X`V=800+1.459=801.46\ \text{cm}^3`]]);
  tb('8.5', X`Q=135\ \text{kJ}=135000\ \text{J},\quad m=4.1\ \text{kg},\quad \Delta T=37.2-18.0=19.2\ \text{K}`, 'The specific heat c.', [
    ['From Q = mcΔT:', X`c=\frac{Q}{m\Delta T}=\frac{135000}{4.1\times19.2}=\frac{135000}{78.72}`],
    ['Result:', X`c\approx1.7\times10^3\ \text{J kg}^{-1}\text{K}^{-1}`]]);
  tb('8.6', X`m=23.50\ \text{kg},\ c=230\ \text{J kg}^{-1}\text{K}^{-1},\ L_f=8.82\times10^4\ \text{J kg}^{-1},\ 25\rightarrow961^\circ\text{C}`, 'The heat to melt the silver.', [
    ['Heat to reach the melting point (ΔT = 936 K):', X`Q_1=mc\Delta T=23.5\times230\times936=5.06\times10^6\ \text{J}`],
    ['Heat to melt it:', X`Q_2=mL_f=23.5\times8.82\times10^4=2.07\times10^6\ \text{J}`],
    ['Total:', X`Q=5.06\times10^6+2.07\times10^6=7.1\times10^6\ \text{J}`]]);
  tb('9.1', X`A=1.6\ \text{m}^2,\ L=2.0\times10^{-3}\ \text{m},\ \Delta T=36-11=25\ \text{K},\ k=0.04\ \text{W m}^{-1}\text{K}^{-1}`, 'The heat lost per second.', [
    ['Conduction (the book prints 2.0 × 10³ m; 2.0 × 10⁻³ m is meant):', X`\frac{Q}{t}=\frac{kA\Delta T}{L}=\frac{0.04\times1.6\times25}{2.0\times10^{-3}}`],
    ['Result:', X`\frac{Q}{t}=800\ \text{W}=8.0\times10^2\ \text{W}`]]);
  tb('9.2', X`A=16\ \text{m}^2,\ L=0.3\ \text{m},\ \Delta T=20-0=20\ \text{K},\ k=0.84\ \text{W m}^{-1}\text{K}^{-1}`, 'The rate of heat loss through the wall.', [
    ['Conduction:', X`\frac{Q}{t}=\frac{0.84\times16\times20}{0.3}=\frac{268.8}{0.3}`],
    ['Result (the printed key does not list this one):', X`\frac{Q}{t}=896\ \text{W}`]]);
  tb('9.3', X`k=0.8\ \text{W m}^{-1}\text{K}^{-1},\ A=2.0\ \text{m}^2,\ L=4.0\ \text{mm}=4.0\times10^{-3}\ \text{m},\ \Delta T=15\ \text{K}`, 'The rate of heat conduction through the window.', [
    ['Conduction:', X`\frac{Q}{t}=\frac{0.8\times2.0\times15}{4.0\times10^{-3}}=\frac{24}{0.004}`],
    ['Result:', X`\frac{Q}{t}=6.0\times10^3\ \text{W}`]]);

  // attach to the data and register the solutions
  const DATA = window.DATA || (function () { try { return (0, eval)('DATA'); } catch (e) { return null; } })();
  // On lazy.html DATA.physChapters is in js/data_phys.js (7 MB): attach when that file runs, not while the page starts (that loaded it for
  // every page and every book download). On a page with every script (no SBLazy) it runs at once, as before.
  // Each chapter is patched when its own chapter file is read (SBChapter.ready, js/core/lazy.js): patching all of them as the book
  // loads read every chapter file, so opening one chapter downloaded the whole book.
  const attachChapter = ch => {
  (ch.numericals || []).forEach(n => {
    // object-shaped entries ({question: {text}, solution: {text}}) get the plain fields the cards read
    const txt = v => (v && typeof v === 'object' ? v.text || '' : v);
    if (!n.statement && (n.question || S3[n.num])) n.statement = n.problem = txt(n.question) || S3[n.num] || '';
    if (n.solution && typeof n.solution === 'object') n.solution = txt(n.solution);
    if (n.answer && typeof n.answer === 'object') n.answer = txt(n.answer);
    const key = ch.num + ':' + n.num, r = REC[key];
    if (!r) return;
    const id = 'c9phys-' + key.replace(/[:.]/g, '-');
    SOL[id] = r;
    n.calcSolId = id;
  });
  // the textbook exercise numericals go first in each chapter's numericals list (statement = question + its parts)
  {
    const qs = (ch.textbookExercise && ch.textbookExercise.numericalQuestions) || [];
    const cards = qs.map(q => {
      const key = ch.num + '.' + q.num, r = TB[key];
      if (!r) return null;
      const id = 'c9phys-ex-' + key.replace(/\./g, '-');
      if (!r.answer) r.answer = /^No answer/i.test(q.ans || '') ? '' : (q.ans || '');   // Units 8-9: the book key with the check
      SOL[id] = r;
      if (!q.ans || /^No answer/i.test(q.ans)) q.ans = r.answer;   // places that show the printed answer get the worked one
      const parts = (q.subquestions || []).map(s => s.q).join(' ');
      const text = (q.q + (parts ? ' ' + parts : '')).trim();
      return {num: 'Exercise ' + q.num, statement: text, problem: text, q: text, calcSolId: id, fromTextbookExercise: true};
    }).filter(Boolean);
    if (cards.length) ch.numericals = cards.concat((ch.numericals || []).filter(n => !n.fromTextbookExercise));
  }
  };
  const ready = (ch, fn) => (window.SBChapter && SBChapter.ready ? SBChapter.ready(ch, fn) : fn(ch));
  const attachToBook = () => (DATA && DATA.physChapters || []).forEach(ch => ready(ch, attachChapter));
  if (window.SBLazy && SBLazy.afterLoad) SBLazy.afterLoad('js/data_phys.js', attachToBook); else attachToBook();
  const esc = s => String(s || '').replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
  // text with $..$ / $$..$$ maths typeset, as the Maths readers pass it to js/sb_solve.js (js/math6_reader.js inline())
  const inline = text => {
    const lm = typeof SpaceBookLessonMath !== 'undefined' ? SpaceBookLessonMath : null;
    if (!lm) return esc(text);
    return lm.mathParts(String(text || '')).map(p => (p.latex === undefined ? esc(p.text) : lm.renderMath(p))).join('');
  };
  window.SBCalc9 = {
    has: n => !!(n && n.calcSolId && SOL[n.calcSolId]),
    // an Ans button and its (empty) answer panel; js/sb_solve.js fills the panel on the first click
    // (the card already shows the question above it)
    html: n => `<button type="button" class="sb-ans" data-calc9="${esc(n.calcSolId)}" onclick="SBCalc9.open(this)">Ans</button><div class="sb-solve" hidden></div>`,
    open(btn) { if (window.SBSolve) SBSolve.toggle(btn, SOL[btn.dataset.calc9], {inline, plain: t => String(t || '').replace(/\$/g, '')}); }
  };
  window.SB_CALC_STEPS_PHYS9 = Object.assign({}, REC, Object.fromEntries(Object.entries(TB).map(([k, v]) => ['ex' + k, v])));
})();
