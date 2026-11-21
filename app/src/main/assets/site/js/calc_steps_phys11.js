/* Class 11 Physics (KPTBB): numericals solved step by step in the board layout of Mathematics (owner fix, 2026-11-04: "it says
 * Calculate and you have given just the answer ... solve it as you solve the detailed step-by-step answer in Mathematics").
 *
 * Each record replaces the one-paragraph working of a CLS6_SOLUTIONS entry (js/phys_11_book.js, ids c11phys-sN) with
 * given {m} / req / steps [{en, m}]: js/sb_solve.js board() draws Given / Required / Step n and puts the last line in the ✓ box,
 * and js/vr_auto.js plays the same lines on the animated board. Every value was worked again by hand; the book's printed answer
 * stays the result, and misprints are named in the step text. Loaded after js/phys_11_book.js. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS;
  if (!SOL) return;
  const X = String.raw;
  // put(id, given, required, [[text, maths], ...], answer?) - the answer stays the stored one unless a corrected one is passed
  const put = (id, given, req, steps, answer) => {
    const old = SOL[id];
    if (!old) return;
    SOL[id] = Object.assign({}, old, {given: {en: '', m: given}, req, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]})), answer: answer || old.answer});
  };

  // ---------------- Unit 1 Physical quantities and measurement ----------------
  put('c11phys-s34', X`\text{pizza cut into 3 equal parts},\quad 1\ \text{piece taken out}`, 'The angle of one piece and of the remaining part, in degrees and radians.', [
    ['A full turn is 360°; one piece is one third of it:', X`\theta_1=\frac{360^\circ}{3}=120^\circ`],
    ['Change degrees to radians with $\pi$ rad = 180°:', X`\theta_1=120\times\frac{\pi}{180}=2.09\ \text{rad}`],
    ['The remaining two pieces:', X`\theta_2=360^\circ-120^\circ=240^\circ=240\times\frac{\pi}{180}=4.19\ \text{rad}`],
    ['Result:', X`\theta_1=2.09\ \text{rad},\quad \theta_2=4.19\ \text{rad}`]]);
  put('c11phys-s35', X`l=(1.5\pm0.01)\ \text{m},\quad g=(9.8\pm0.1)\ \text{m s}^{-2}`, 'The time period T with its uncertainty.', [
    ['Time period of a simple pendulum:', X`T=2\pi\sqrt{\frac{l}{g}}=2\pi\sqrt{\frac{1.5}{9.8}}=2\pi(0.391)=2.46\ \text{s}\approx2.5\ \text{s}`],
    ['Percentage uncertainty of each quantity:', X`\frac{0.01}{1.5}\times100=0.67\%,\qquad \frac{0.1}{9.8}\times100=1.02\%`],
    ['T depends on the square root (power ½), so add the percentages and halve:', X`\tfrac12(0.67\%+1.02\%)=0.85\%\approx0.8\%`],
    ['Result:', X`T=2.5\ \text{s}\pm0.8\%`]]);
  put('c11phys-s36', X`l=(1.50\pm0.02)\ \text{m},\quad w=(0.20\pm0.01)\ \text{m}`, 'The area A ± ΔA.', [
    ['Area of the sheet:', X`A=l\times w=1.50\times0.20=0.30\ \text{m}^2`],
    ['Percentage uncertainties of the length and the width:', X`\frac{0.02}{1.50}\times100=1.3\%,\qquad \frac{0.01}{0.20}\times100=5\%`],
    ['In a product the percentage uncertainties add:', X`1.3\%+5\%=6.3\%`],
    ['Absolute uncertainty in the area:', X`\Delta A=0.063\times0.30=0.019\approx0.02\ \text{m}^2`],
    ['Result:', X`A=(0.30\pm0.02)\ \text{m}^2`]]);
  put('c11phys-s37', X`\text{six expressions (a) to (f)}`, 'Each answer to the correct number of significant digits.', [
    ['(a) In a sum keep the least number of decimal places (98.3 has one):', X`246.24+238.278+98.3=582.818\approx582.8`],
    ['(b) Work out, then round to one decimal place:', X`1.4\times2.639+117.25=3.6946+117.25=120.9446\approx120.9`],
    ['(c) Subtract, keep 3 significant figures:', X`26600-1030=25570=2.557\times10^4\approx2.56\times10^4`],
    ['(d) The least precise factor (3.2) has 2 significant figures:', X`\frac{112\times0.456}{3.2\times120}=\frac{51.072}{384}=0.133\approx0.13`],
    ['(e) 9 has one significant figure:', X`168.99\times9=1520.91\approx2000`],
    ['(f) 1023 has no decimal place:', X`1023+8.5489=1031.5489\approx1032`],
    ['Results:', X`582.8,\ 120.9,\ 2.56\times10^4,\ 0.13,\ 2000,\ 1032`]]);
  put('c11phys-s38', X`m_p=1.67\times10^{-27}\ \text{kg},\ m_e=9.1096\times10^{-31}\ \text{kg},\ q_e=1.6\times10^{-19}\ \text{C}`, 'The ratios mₚ/mₑ and qₑ/mₑ to the right significant digits.', [
    ['(a) Divide; 1.67 has 3 significant figures:', X`\frac{m_p}{m_e}=\frac{1.67\times10^{-27}}{9.1096\times10^{-31}}=1833.3\approx1.83\times10^3`],
    ['(b) Divide; 1.6 has 2 significant figures:', X`\frac{q_e}{m_e}=\frac{1.6\times10^{-19}}{9.1096\times10^{-31}}=1.7565\times10^{11}\approx1.8\times10^{11}\ \text{C kg}^{-1}`],
    ['Results:', X`1.83\times10^3,\quad 1.8\times10^{11}\ \text{C/kg}`]]);
  put('c11phys-s39', X`E=hf,\qquad F=G\frac{m_1m_2}{r^2}`, 'The dimensions of h and of G.', [
    ['(a) Make h the subject and put in the dimensions of energy and frequency:', X`h=\frac{E}{f}\Rightarrow[h]=\frac{[ML^2T^{-2}]}{[T^{-1}]}=[ML^2T^{-1}]`],
    ['(b) Make G the subject:', X`G=\frac{Fr^2}{m_1m_2}\Rightarrow[G]=\frac{[MLT^{-2}][L^2]}{[M^2]}=[M^{-1}L^3T^{-2}]`],
    ['Results:', X`[h]=[ML^2T^{-1}],\quad [G]=[M^{-1}L^3T^{-2}]`]]);

  // ---------------- Unit 2 Vectors and equilibrium ----------------
  put('c11phys-s75', X`v_x=25\ \text{m/s (bus)},\quad v_y=12\ \text{m/s (up)}`, 'The velocity of the ball seen from the ground.', [
    ['The two velocities are at right angles; add them by Pythagoras:', X`v_R=\sqrt{25^2+12^2}=\sqrt{769}=27.7\approx28\ \text{m/s}`],
    ['Direction with the horizontal:', X`\theta_R=\tan^{-1}\frac{12}{25}=\tan^{-1}0.48=25.6^\circ\approx26^\circ`],
    ['Result:', X`v_R=28\ \text{m/s at }26^\circ`]]);
  put('c11phys-s76', X`v=21\ \text{m/s},\quad \theta=54^\circ`, 'The horizontal and vertical components.', [
    ['Horizontal component:', X`v_x=v\cos\theta=21\times\cos54^\circ=21\times0.588=12.3\approx12\ \text{m/s}`],
    ['Vertical component:', X`v_y=v\sin\theta=21\times\sin54^\circ=21\times0.809=17.0\approx17\ \text{m/s}`],
    ['Result:', X`v_x=12\ \text{m/s},\quad v_y=17\ \text{m/s}`]]);
  put('c11phys-s77', X`m=1.84\ \text{kg},\quad \theta=3.50^\circ,\quad g=9.8\ \text{m s}^{-2}`, 'The tension T in the clothesline.', [
    ['Each half of the line pulls up with T sin θ; first condition of equilibrium:', X`2T\sin\theta=mg`],
    ['Make T the subject:', X`T=\frac{mg}{2\sin\theta}=\frac{1.84\times9.8}{2\times\sin3.50^\circ}=\frac{18.03}{0.1221}`],
    ['Result:', X`T=148\ \text{N}`]]);
  put('c11phys-s78', X`\text{(a) }A_x=-2.3\ \text{cm},\ A_y=+4.1\ \text{cm}\quad \text{(b) }A_x=+3.9\ \text{m},\ A_y=-1.8\ \text{m}`, 'The magnitude and direction of each vector.', [
    ['(a) Magnitude:', X`A=\sqrt{2.3^2+4.1^2}=\sqrt{22.1}=4.7\ \text{cm}`],
    ['(a) Reference angle; $A_x$ negative, $A_y$ positive, so the 2nd quadrant:', X`\phi=\tan^{-1}\frac{4.1}{2.3}=60.7^\circ,\quad \theta=180^\circ-60.7^\circ=119.3^\circ`],
    ['(b) Magnitude:', X`A=\sqrt{3.9^2+1.8^2}=\sqrt{18.45}=4.3\ \text{m}`],
    ['(b) Reference angle; $A_x$ positive, $A_y$ negative, so the 4th quadrant:', X`\phi=\tan^{-1}\frac{1.8}{3.9}=24.8^\circ,\quad \theta=360^\circ-24.8^\circ=335.2^\circ`],
    ['Results:', X`4.7\ \text{cm at }119.3^\circ;\quad 4.3\ \text{m at }335.2^\circ`]]);
  put('c11phys-s79', X`F=5.5\ \text{N at }10^\circ,\quad r=4.3\ \text{m at }80^\circ`, 'The magnitudes of F·r and F×r.', [
    ['Angle between the two vectors:', X`\theta=80^\circ-10^\circ=70^\circ`],
    ['Dot product:', X`\vec F\cdot\vec r=Fr\cos\theta=5.5\times4.3\times0.342=8.1\ \text{N m}`],
    ['Magnitude of the cross product:', X`|\vec F\times\vec r|=Fr\sin\theta=5.5\times4.3\times0.940=22.2\ \text{N m}`],
    ['Result:', X`8.1\ \text{N m},\quad 22.2\ \text{N m}`]]);
  put('c11phys-s80', X`AB\cos\theta=6\sqrt3,\quad AB\sin\theta=6`, 'The angle θ between the vectors.', [
    ['Divide the cross product by the dot product:', X`\tan\theta=\frac{AB\sin\theta}{AB\cos\theta}=\frac{6}{6\sqrt3}=\frac{1}{\sqrt3}`],
    ['Result:', X`\theta=\tan^{-1}\frac{1}{\sqrt3}=30^\circ`]]);
  put('c11phys-s81', X`L=1\ \text{m},\ W=6\ \text{N at the middle},\ 15\ \text{N and }10\ \text{N at the ends}`, 'The point of balance.', [
    ['Let the edge be d from the 15 N end. Clockwise torque = anticlockwise torque about the edge:', X`15\,d=6(0.5-d)+10(1-d)`],
    ['Open the brackets and collect d:', X`15d=3-6d+10-10d\Rightarrow31d=13`],
    ['Result (the book prints 0.41 m):', X`d=\frac{13}{31}=0.42\ \text{m from the 15 N end}`]]);
  put('c11phys-s82', X`L=4.0\ \text{m},\ W=120\ \text{N},\ \theta=70^\circ,\ \text{wall frictionless}`, 'The forces of the wall and of the floor on the ladder.', [
    ['The wall pushes horizontally ($F_W$). Torques about the foot of the ladder:', X`F_W(4\sin70^\circ)=120(2\cos70^\circ)`],
    ['Solve for the wall force:', X`F_W=\frac{240\cos70^\circ}{4\sin70^\circ}=\frac{60}{\tan70^\circ}=21.8\ \text{N}`],
    ['The floor gives 120 N up and 21.8 N sideways; their resultant:', X`F_G=\sqrt{120^2+21.8^2}=122\ \text{N},\quad \tan^{-1}\frac{120}{21.8}=79.7^\circ`],
    ['Result:', X`F_G=122\ \text{N},\quad F_W=21.8\ \text{N}`]]);
  put('c11phys-s83', X`m_{beam}=450\ \text{kg (at 4 m from A)},\ m_{load}=220\ \text{kg (at 5.6 m from A)},\ AB=8\ \text{m}`, 'The reactions at the supports A and B.', [
    ['Weights:', X`W_1=450\times9.8=4410\ \text{N},\quad W_2=220\times9.8=2156\ \text{N}`],
    ['Torques about B:', X`R_A(8)=4410(4)+2156(2.4)=17640+5174=22814`],
    ['', X`R_A=\frac{22814}{8}=2852\ \text{N}\approx2850\ \text{N}`],
    ['Sum of the upward forces equals the weights:', X`R_B=4410+2156-2852=3714\ \text{N}`],
    ['Result:', X`R_A\approx2850\ \text{N},\quad R_B\approx3710\ \text{N}`]]);

  // ---------------- Unit 3 Motion ----------------
  put('c11phys-s107', X`K.E_{top}=\tfrac14\,K.E_{start}`, 'The angle of projection θ.', [
    ['At the summit only the horizontal velocity $v_0\cos\theta$ remains:', X`\tfrac12m(v_0\cos\theta)^2=\tfrac14\left(\tfrac12mv_0^2\right)`],
    ['Cancel ½ m v₀²:', X`\cos^2\theta=\tfrac14\Rightarrow\cos\theta=\tfrac12`],
    ['Result:', X`\theta=60^\circ`]]);
  put('c11phys-s118', X`v_i=0,\quad g=9.8\ \text{m s}^{-2}`, 'The distance fallen in the 2nd and in the 3rd second.', [
    ['Distance in the n-th second:', X`S_n=v_i+\tfrac12g(2n-1)`],
    ['2nd second (n = 2):', X`S_2=\tfrac12(9.8)(3)=14.7\ \text{m}\approx15\ \text{m}`],
    ['3rd second (n = 3):', X`S_3=\tfrac12(9.8)(5)=24.5\ \text{m}\approx25\ \text{m}`],
    ['Result:', X`15\ \text{m},\quad 25\ \text{m}`]]);
  put('c11phys-s119', X`v_i=+19.6\ \text{m s}^{-1},\quad S=-156.8\ \text{m},\quad g=9.8\ \text{m s}^{-2}`, 'The time t to reach the ground.', [
    ['The stone leaves with the helicopter’s upward speed. Taking up as positive:', X`S=v_it-\tfrac12gt^2\Rightarrow-156.8=19.6t-4.9t^2`],
    ['Divide by 4.9 and arrange:', X`t^2-4t-32=0`],
    ['Factorise:', X`(t-8)(t+4)=0\Rightarrow t=8\ \text{or}\ t=-4`],
    ['Time cannot be negative:', X`t=8.0\ \text{s}`]]);
  put('c11phys-s120', X`m=70\ \text{kg},\ v_i=20.0\ \text{m/s},\ v_f=0,\ t_a=2.0\ \text{ms},\ t_b=45\ \text{ms}`, 'The average force in each case.', [
    ['Change of momentum (the same in both cases):', X`\Delta p=m(v_i-v_f)=70\times20=1400\ \text{kg m s}^{-1}`],
    ['(a) Without the seat belt:', X`F=\frac{\Delta p}{\Delta t}=\frac{1400}{2.0\times10^{-3}}=7.0\times10^5\ \text{N}`],
    ['(b) With the air bag:', X`F=\frac{1400}{45\times10^{-3}}=3.1\times10^4\ \text{N}`],
    ['Results:', X`7.0\times10^5\ \text{N},\quad 3.1\times10^4\ \text{N}`]]);
  put('c11phys-s121', X`m=0.4\ \text{kg},\ v=15\ \text{m s}^{-1}\ \text{(rebounds)},\ \Delta t=0.045\ \text{s}`, 'The momentum given to the wall and the average force.', [
    ['The momentum changes from +mv to −mv:', X`\Delta p=mv-(-mv)=2mv=2\times0.4\times15=12\ \text{kg m s}^{-1}`],
    ['Average force:', X`F=\frac{\Delta p}{\Delta t}=\frac{12}{0.045}=266.7\ \text{N}`],
    ['Results:', X`12\ \text{kg m s}^{-1},\quad 266.7\ \text{N}`]]);
  put('c11phys-s122', X`m_1=0.600\ \text{kg},\ u_1=+9.00\ \text{m/s},\ m_2=0.300\ \text{kg},\ u_2=-8.00\ \text{m/s}`, 'The velocities after the elastic collision.', [
    ['First ball:', X`v_1=\frac{m_1-m_2}{m_1+m_2}u_1+\frac{2m_2}{m_1+m_2}u_2=\frac{0.3}{0.9}(9)+\frac{0.6}{0.9}(-8)=3-5.33=-2.33\ \text{m/s}`],
    ['Second ball:', X`v_2=\frac{2m_1}{m_1+m_2}u_1-\frac{m_1-m_2}{m_1+m_2}u_2=\frac{1.2}{0.9}(9)-\frac{0.3}{0.9}(-8)=12+2.67=14.67\ \text{m/s}`],
    ['The first ball moves left, the second right (the book swaps the directions and prints 14.76 for 14.67):', X`v_1=-2.33\ \text{m/s},\quad v_2=+14.67\ \text{m/s}`]]);
  put('c11phys-s123', X`v_0=500\ \text{m/s},\quad \theta=60^\circ,\quad g=9.8\ \text{m s}^{-2}`, 'The height, the time of flight and the range.', [
    ['(a) Maximum height:', X`H=\frac{v_0^2\sin^2\theta}{2g}=\frac{(500)^2(0.75)}{19.6}=9566\ \text{m}\approx9560\ \text{m}`],
    ['(b) Time of flight:', X`T=\frac{2v_0\sin\theta}{g}=\frac{2(500)(0.866)}{9.8}=88.4\ \text{s}`],
    ['(c) Range:', X`R=\frac{v_0^2\sin2\theta}{g}=\frac{(500)^2(0.866)}{9.8}=22092\ \text{m}`],
    ['Printed answers (rounding gives 88.3 s and 22,078 m in the book):', X`9560\ \text{m},\quad 88.3\ \text{s},\quad 22078\ \text{m}`]]);
  put('c11phys-s124', X`m=32.0\ \text{g},\quad v_0=50.0\ \text{m/s},\quad \theta=30^\circ`, 'The maximum height, the range and the time of flight.', [
    ['(a) Maximum height:', X`H=\frac{v_0^2\sin^2\theta}{2g}=\frac{(50)^2(0.25)}{19.6}=31.9\ \text{m}`],
    ['(b) Range:', X`R=\frac{v_0^2\sin2\theta}{g}=\frac{(50)^2(0.866)}{9.8}=220.9\ \text{m}`],
    ['(c) Time of flight (the book prints the answers of (b) and (c) in the other order):', X`T=\frac{2v_0\sin\theta}{g}=\frac{2(50)(0.5)}{9.8}=5.1\ \text{s}`],
    ['Results:', X`31.9\ \text{m},\quad 220.9\ \text{m},\quad 5.1\ \text{s}`]]);

  // ---------------- Unit 4 Work, energy and power ----------------
  put('c11phys-s154', X`G=6.67\times10^{-11}\ \text{N m}^2\text{kg}^{-2},\ M_e=6\times10^{24}\ \text{kg},\ R_e=6.4\times10^6\ \text{m}`, 'The escape velocity from the earth.', [
    ['The kinetic energy must equal the work to take the body from the surface to infinity:', X`\tfrac12mv_{esc}^2=\frac{GM_em}{R_e}`],
    ['Make v the subject:', X`v_{esc}=\sqrt{\frac{2GM_e}{R_e}}`],
    ['Substitute:', X`v_{esc}=\sqrt{\frac{2\times6.67\times10^{-11}\times6\times10^{24}}{6.4\times10^6}}=\sqrt{1.25\times10^8}`],
    ['Result:', X`v_{esc}=1.12\times10^4\ \text{m/s}=11.2\ \text{km s}^{-1}`]]);
  put('c11phys-s156', X`m=70\ \text{kg},\quad h=4.5\ \text{m},\quad t=4\ \text{s}`, 'His power P.', [
    ['Work done against gravity:', X`W=mgh=70\times9.8\times4.5=3087\ \text{J}`],
    ['Power:', X`P=\frac{W}{t}=\frac{3087}{4}=771.75\ \text{W}`],
    ['Result:', X`P\approx7.7\times10^2\ \text{W}`]]);
  put('c11phys-s157', X`m=2.0\ \text{kg},\quad h_1=5\ \text{m},\quad h_2=3.0\ \text{m},\quad v_i=0`, 'The velocity at 3.0 m above the ground.', [
    ['Height fallen:', X`h=5-3=2\ \text{m}`],
    ['Loss of P.E. = gain of K.E.:', X`\tfrac12mv^2=mgh\Rightarrow v=\sqrt{2gh}`],
    ['Result:', X`v=\sqrt{2\times9.8\times2}=\sqrt{39.2}=6.3\ \text{m s}^{-1}`]]);
  put('c11phys-s158', X`F=100\ \text{N},\quad d=50\ \text{m},\quad \theta=30^\circ`, 'The work done W.', [
    ['Only the part of the force along the motion does work:', X`W=Fd\cos\theta`],
    ['Result:', X`W=100\times50\times0.866=4330\ \text{J}`]]);
  put('c11phys-s159', X`h_1=40\ \text{m},\ h_2=25\ \text{m},\ d=400\ \text{m},\ m=1000\ \text{kg}`, 'The thermal energy and the average friction force.', [
    ['The car stops on both hills, so the thermal energy is the lost P.E.:', X`E=mg(h_1-h_2)=1000\times9.8\times15=1.47\times10^5\ \text{J}`],
    ['This is the work against friction over 400 m:', X`f\,d=E\Rightarrow f=\frac{1.47\times10^5}{400}=367.5\ \text{N}`],
    ['Result:', X`E=1.47\times10^5\ \text{J},\quad f\approx370\ \text{N}`]]);
  put('c11phys-s160', X`m=70\ \text{kg},\quad h=12\ \text{m},\quad t=20\ \text{s},\quad 1\ \text{hp}=746\ \text{W}`, 'His power in watts and horsepower.', [
    ['Power in watts:', X`P=\frac{mgh}{t}=\frac{70\times9.8\times12}{20}=411.6\ \text{W}`],
    ['In horsepower:', X`P=\frac{411.6}{746}=0.55\ \text{hp}`],
    ['Result:', X`P=411.6\ \text{W}=0.55\ \text{hp}`]]);
  put('c11phys-s161', X`P=400\ \text{W},\quad m=100\ \text{kg},\quad t=3\ \text{s}`, 'The height h.', [
    ['Work done by the engine:', X`W=Pt=400\times3=1200\ \text{J}`],
    ['This work raises the mass, W = mgh:', X`h=\frac{W}{mg}=\frac{1200}{100\times9.8}`],
    ['Result:', X`h=1.22\ \text{m}`]]);
  put('c11phys-s162', X`m=100\ \text{g}=0.1\ \text{kg},\quad v=25\ \text{m s}^{-1},\quad h'=25\ \text{m}`, 'The height without loss, the work against air and the friction force.', [
    ['No energy lost: ½mv² = mgh:', X`h=\frac{v^2}{2g}=\frac{625}{19.6}=31.9\ \text{m}`],
    ['It rises only 25 m; the rest of the K.E. is work against air:', X`fh'=\tfrac12mv^2-mgh'=31.25-24.5=6.75\ \text{J}\approx6.7\ \text{J}`],
    ['Friction force:', X`f=\frac{6.75}{25}=0.27\ \text{N}\approx0.3\ \text{N}`],
    ['Results:', X`31.9\ \text{m},\quad 6.7\ \text{J},\quad 0.3\ \text{N}`]]);
  put('c11phys-s163', X`m=1000\ \text{g}=1\ \text{kg},\quad h=30\ \text{m},\quad d=4\ \text{cm}=0.04\ \text{m}`, 'The opposing force f of the sand.', [
    ['K.E. on reaching the sand = loss of P.E.:', X`mgh=1\times9.8\times30=294\ \text{J}`],
    ['This energy is used up against the sand over 0.04 m:', X`f\times0.04=294`],
    ['Result:', X`f=\frac{294}{0.04}=7350\ \text{N}`]]);
  put('c11phys-s164', X`H=10\ \text{m},\quad v_i=0,\quad g=9.8\ \text{m s}^{-2}`, 'The speed 5 m above the water and just before it strikes the water.', [
    ['Loss of P.E. = gain of K.E. gives:', X`v=\sqrt{2gh}`],
    ['(a) Fallen 5 m:', X`v=\sqrt{2\times9.8\times5}=\sqrt{98}=9.9\ \text{m s}^{-1}`],
    ['(b) Fallen 10 m:', X`v=\sqrt{2\times9.8\times10}=\sqrt{196}=14\ \text{m s}^{-1}`],
    ['Results:', X`9.9\ \text{m s}^{-1},\quad 14\ \text{m s}^{-1}`]]);
  put('c11phys-s165', X`F=3000\ \text{N},\quad v=600\ \text{m s}^{-1},\quad 1\ \text{hp}=746\ \text{W}`, 'The power in horsepower.', [
    ['Power = force × velocity:', X`P=Fv=3000\times600=1.8\times10^6\ \text{W}`],
    ['Result:', X`P=\frac{1.8\times10^6}{746}=2413\ \text{hp}`]]);
  put('c11phys-s166', X`M_m=\tfrac1{80}M_e,\quad R_m=\tfrac14R_e,\quad v_e=11.2\ \text{km s}^{-1}`, 'The escape velocity on the moon.', [
    ['Escape velocity:', X`v=\sqrt{\frac{2GM}{R}}\ \Rightarrow\ \frac{v_m}{v_e}=\sqrt{\frac{M_m}{M_e}\cdot\frac{R_e}{R_m}}`],
    ['Substitute the ratios:', X`\frac{v_m}{v_e}=\sqrt{\frac1{80}\times4}=\sqrt{\frac1{20}}=\frac1{4.47}`],
    ['Result:', X`v_m=\frac{11.2}{4.47}=2.5\ \text{km s}^{-1}`]]);

  // ---------------- Unit 5 Rotational and circular motion ----------------
  put('c11phys-s199', X`r=0.15\ \text{m},\quad f=6.0\ \text{rev/min},\quad t=2.0\ \text{min}`, 'The distance travelled by the fly.', [
    ['Revolutions in 2.0 min:', X`N=6.0\times2.0=12\ \text{rev}`],
    ['One revolution is one circumference:', X`S=N\times2\pi r=12\times2\pi(0.15)`],
    ['Result:', X`S=11.3\ \text{m}\approx11\ \text{m}`]]);
  put('c11phys-s200', X`r=40\ \text{cm},\ \omega_i=400\ \text{rev/min},\ \omega_f=0,\ \theta=50\ \text{rev}`, 'The angular acceleration α and the stopping time t.', [
    ['Change to radians:', X`\omega_i=\frac{400\times2\pi}{60}=41.9\ \text{rad/s},\quad \theta=50\times2\pi=314\ \text{rad}`],
    ['Use ω_f² − ω_i² = 2αθ:', X`\alpha=\frac{0-(41.9)^2}{2\times314}=-2.79\ \text{rad/s}^2`],
    ['Use ω_f = ω_i + αt:', X`t=\frac{0-41.9}{-2.79}=15.0\ \text{s}`],
    ['Result:', X`\alpha=-2.79\ \text{rad/s}^2,\quad t=15.0\ \text{s}`]]);
  put('c11phys-s201', X`r=1\ \text{m},\quad m=100\ \text{g}=0.1\ \text{kg},\quad v=2\ \text{m s}^{-1}`, 'The tension T.', [
    ['The tension supplies the centripetal force:', X`T=\frac{mv^2}{r}`],
    ['Result:', X`T=\frac{0.1\times2^2}{1}=0.4\ \text{N}`]]);
  put('c11phys-s202', X`r=382400\ \text{km}=3.824\times10^8\ \text{m},\quad T=27.3\ \text{days}`, 'The centripetal acceleration a_c.', [
    ['Time period in seconds:', X`T=27.3\times24\times3600=2.36\times10^6\ \text{s}`],
    ['Centripetal acceleration with v = 2πr/T:', X`a_c=\frac{v^2}{r}=\frac{4\pi^2r}{T^2}=\frac{4\pi^2(3.824\times10^8)}{(2.36\times10^6)^2}`],
    ['Result:', X`a_c=2.71\times10^{-3}=0.00271\ \text{m s}^{-2}`]]);
  put('c11phys-s203', X`v=62\ \text{mile/h},\quad t=2.50\ \text{s},\quad r=170\ \text{mm}=0.170\ \text{m}`, 'The angular acceleration α of the wheels.', [
    ['Speed in m/s:', X`v=\frac{62\times1609}{3600}=27.7\ \text{m/s}`],
    ['Linear acceleration:', X`a=\frac{v}{t}=\frac{27.7}{2.50}=11.1\ \text{m s}^{-2}`],
    ['Angular acceleration:', X`\alpha=\frac{a}{r}=\frac{11.1}{0.170}=65.2\ \text{rad s}^{-2}`]]);
  put('c11phys-s204', X`\omega_i=1800\ \text{rev/min},\quad \omega_f=0,\quad t=20\ \text{s}`, 'The number of revolutions before stopping.', [
    ['For uniform retardation the average angular speed is:', X`\omega_{av}=\frac{1800+0}{2}=900\ \text{rev/min}`],
    ['Time in minutes:', X`t=\frac{20}{60}=\frac13\ \text{min}`],
    ['Result:', X`\theta=\omega_{av}t=900\times\frac13=300\ \text{rev}`]]);
  put('c11phys-s205', X`M=100\ \text{kg},\quad R=50\ \text{cm}=0.50\ \text{m}`, 'The moment of inertia I.', [
    ['For a solid sphere:', X`I=\tfrac25MR^2`],
    ['Result:', X`I=0.4\times100\times(0.50)^2=10\ \text{kg m}^2`]]);
  put('c11phys-s206', X`R=0.2\ \text{m},\quad M=30\ \text{kg},\quad T=40\ \text{N}`, 'The angular acceleration α.', [
    ['Torque of the rope:', X`\tau=TR=40\times0.2=8\ \text{N m}`],
    ['Moment of inertia of a solid cylinder:', X`I=\tfrac12MR^2=\tfrac12(30)(0.2)^2=0.6\ \text{kg m}^2`],
    ['Result:', X`\alpha=\frac{\tau}{I}=\frac{8}{0.6}=13.3\ \text{rad s}^{-2}`]]);
  put('c11phys-s207', X`m=5.0\ \text{kg},\quad v=2\ \text{m s}^{-1},\quad I=\tfrac25mR^2`, 'The total kinetic energy of the rolling ball.', [
    ['Rolling K.E. = translational + rotational, with ω = v/R:', X`K.E=\tfrac12mv^2+\tfrac12\left(\tfrac25mR^2\right)\frac{v^2}{R^2}=\tfrac12mv^2\left(1+\tfrac25\right)=0.7\,mv^2`],
    ['The radius cancels:', X`K.E=0.7\times5.0\times2^2=14\ \text{J}`]]);
  put('c11phys-s208', X`D=50\ \text{cm}\ (R=0.25\ \text{m}),\quad h=29.4\ \text{cm}=0.294\ \text{m}`, 'The linear and angular speeds at the bottom.', [
    ['For a rolling cylinder, mgh = ½mv² + ½(½mR²)(v/R)² = ¾mv²:', X`v=\sqrt{\frac{4gh}{3}}=\sqrt{\frac{4\times9.8\times0.294}{3}}=\sqrt{3.84}=1.96\ \text{m s}^{-1}`],
    ['Angular speed:', X`\omega=\frac{v}{R}=\frac{1.96}{0.25}=7.84\ \text{rad s}^{-1}`],
    ['Result:', X`v=1.96\ \text{m s}^{-1},\quad \omega=7.84\ \text{rad s}^{-1}`]]);
  put('c11phys-s209', X`h=1000\ \text{cm}=10.0\ \text{m},\quad v_i=0,\quad I=\tfrac12mR^2`, 'The speed v at the bottom.', [
    ['For a rolling disc, mgh = ¾mv²:', X`v=\sqrt{\frac{4gh}{3}}`],
    ['Result:', X`v=\sqrt{\frac{4\times9.8\times10.0}{3}}=\sqrt{130.7}=11.4\ \text{m s}^{-1}`]]);
  put('c11phys-s210', X`v=30\ \text{m s}^{-1},\quad D=1.5\ \text{m}\ (r=0.75\ \text{m})`, 'The angular speed in rad/s and rev/s.', [
    ['Angular speed:', X`\omega=\frac{v}{r}=\frac{30}{0.75}=40\ \text{rad s}^{-1}`],
    ['One revolution is 2π rad (the book prints 6.36):', X`\omega=\frac{40}{2\pi}=6.37\ \text{rev s}^{-1}`]]);

  // ---------------- Unit 6 Fluid dynamics ----------------
  put('c11phys-s244', X`8\ \text{drops},\quad v_T=0.1\ \text{m s}^{-1}`, 'The terminal velocity of the big drop.', [
    ['The volume is kept when the drops join:', X`\tfrac43\pi R^3=8\times\tfrac43\pi r^3\Rightarrow R^3=8r^3\Rightarrow R=2r`],
    ['Stokes’ law gives $v_T\propto r^2$:', X`\frac{v'}{v_T}=\left(\frac{R}{r}\right)^2=4`],
    ['Result:', X`v'=4\times0.1=0.4\ \text{m/s}`]]);
  put('c11phys-s245', X`d_1=9.6\ \text{cm},\ v_1=1.3\ \text{m/s},\ d_2=2.5\ \text{cm};\ v'=21\ \text{m/s}`, 'The nozzle speed and the nozzle diameter for 21 m/s.', [
    ['Equation of continuity with A ∝ d²:', X`A_1v_1=A_2v_2\Rightarrow v_2=v_1\left(\frac{d_1}{d_2}\right)^2`],
    ['(a)', X`v_2=1.3\times\left(\frac{9.6}{2.5}\right)^2=1.3\times14.75=19\ \text{m/s}`],
    ['(b) Make d₂ the subject:', X`d_2=d_1\sqrt{\frac{v_1}{v'}}=9.6\sqrt{\frac{1.3}{21}}=9.6\times0.249=2.4\ \text{cm}`],
    ['Results:', X`19\ \text{m/s},\quad 2.4\ \text{cm}`]]);
  put('c11phys-s246', X`V=0.30\times1.0\times0.60\ \text{m}^3,\ t=3.0\ \text{h},\ d=3.0\ \text{cm}`, 'The flow speed v in the tube.', [
    ['Volume and time:', X`V=0.18\ \text{m}^3,\quad t=3.0\times3600=10800\ \text{s}`],
    ['Flow rate:', X`\frac{V}{t}=\frac{0.18}{10800}=1.67\times10^{-5}\ \text{m}^3\text{s}^{-1}`],
    ['Area of the tube:', X`A=\pi r^2=\pi(0.015)^2=7.07\times10^{-4}\ \text{m}^2`],
    ['Result:', X`v=\frac{1.67\times10^{-5}}{7.07\times10^{-4}}=0.024\ \text{m/s}=2.4\ \text{cm/s}`]]);
  put('c11phys-s247', X`d_1=3.5\ \text{cm},\ d_2=1.0\ \text{cm},\ \Delta P=18\ \text{mm Hg},\ \rho=1000\ \text{kg m}^{-3}`, 'The speed of the water entering the throat.', [
    ['Pressure difference in pascal:', X`\Delta P=18\times133.3=2400\ \text{Pa}`],
    ['Areas:', X`A_1=\pi(0.0175)^2=9.62\times10^{-4}\ \text{m}^2,\quad A_2=\pi(0.005)^2=7.85\times10^{-5}\ \text{m}^2`],
    ['Venturi relation:', X`v_1=A_2\sqrt{\frac{2\Delta P}{\rho(A_1^2-A_2^2)}}=7.85\times10^{-5}\sqrt{\frac{4800}{1000\times9.19\times10^{-7}}}`],
    ['Result:', X`v_1=7.85\times10^{-5}\times2285=0.18\ \text{m/s}`]]);
  put('c11phys-s248', X`d=6.00\ \text{mm},\quad h=14.0\ \text{m}`, 'The speed of efflux and the volume per second.', [
    ['(a) Torricelli’s theorem:', X`v=\sqrt{2gh}=\sqrt{2\times9.8\times14.0}=16.6\ \text{m/s}`],
    ['Area of the hole:', X`A=\pi(3.00\times10^{-3})^2=2.83\times10^{-5}\ \text{m}^2`],
    ['(b) Volume per second (the book prints 0.0469 cm³ s⁻¹, which does not follow):', X`\frac{V}{t}=Av=2.83\times10^{-5}\times16.6=4.69\times10^{-4}\ \text{m}^3/\text{s}`],
    ['Results:', X`16.6\ \text{m/s},\quad 4.69\times10^{-4}\ \text{m}^3/\text{s}`]]);
  put('c11phys-s249', X`A=0.01\ \text{m}^2,\ v_2=9\ \text{m/s},\ v_1=7\ \text{m/s},\ \rho=1.28\ \text{kg/m}^3`, 'The lift force F.', [
    ['Bernoulli: the pressure difference across the wing:', X`\Delta P=\tfrac12\rho(v_2^2-v_1^2)=\tfrac12(1.28)(81-49)=20.48\ \text{Pa}`],
    ['Result:', X`F=\Delta P\times A=20.48\times0.01=0.2\ \text{N}`]]);
  put('c11phys-s250', X`v=25\ \text{m/s (above the roof)},\quad v_{in}=0,\quad \rho=1.28\ \text{kg/m}^3`, 'The pressure difference.', [
    ['Bernoulli between the still air inside and the moving air above:', X`P_{in}-P_{roof}=\tfrac12\rho v^2`],
    ['Result:', X`\Delta P=\tfrac12\times1.28\times25^2=400\ \text{Pa}`]]);

  // ---------------- Unit 7 Oscillations ----------------
  put('c11phys-s278', X`F=0.4\ \text{N},\quad x=0.1\ \text{m}`, 'The spring constant k.', [
    ['Hooke’s law F = kx:', X`k=\frac{F}{x}=\frac{0.4}{0.1}=4\ \text{N m}^{-1}`]]);
  put('c11phys-s279', X`g=9.8\ \text{m s}^{-2},\quad \text{loses }80.0\ \text{s per day}`, 'The value of g at the new place.', [
    ['A day has 86400 s; the clock now ticks only 86320 times, so its period is longer:', X`\frac{T'}{T}=\frac{86400}{86400-80}=1.000927`],
    ['T ∝ 1/√g, so g′ = g (T/T′)²:', X`g'=\frac{9.8}{(1.000927)^2}`],
    ['Result:', X`g'=9.78\ \text{m s}^{-2}`]]);
  put('c11phys-s280', X`T=2\ \text{s},\quad g=9.8\ \text{m s}^{-2}`, 'The length ℓ of the second pendulum.', [
    ['From T = 2π√(ℓ/g):', X`\ell=\frac{gT^2}{4\pi^2}`],
    ['Result:', X`\ell=\frac{9.8\times4}{4\times9.87}=0.993\ \text{m}\approx0.992\ \text{m}`]]);
  put('c11phys-s281', X`k_1=k,\quad k_2=2k\ \text{(half spring)},\quad \text{same }m`, 'The ratio f₁/f₂.', [
    ['Frequency of a mass-spring system:', X`f=\frac1{2\pi}\sqrt{\frac km}`],
    ['Cutting the spring into half doubles k:', X`\frac{f_1}{f_2}=\sqrt{\frac{k}{2k}}=\frac1{\sqrt2}=0.707`]]);
  put('c11phys-s282', X`T=0.40\ \text{s},\quad x=0.04\ \text{m}`, 'The acceleration a.', [
    ['Angular frequency:', X`\omega=\frac{2\pi}{T}=\frac{2\pi}{0.40}=15.71\ \text{rad/s}`],
    ['In SHM a = −ω²x (towards the mean position):', X`a=-(15.71)^2\times0.04=-9.87\ \text{m s}^{-2}\approx-9.86\ \text{m s}^{-2}`]]);
  put('c11phys-s283', X`m_1=4.0\ \text{kg},\ x=0.16\ \text{m},\ m_2=0.50\ \text{kg}`, 'The period T for the 0.50 kg body.', [
    ['Spring constant from the first load:', X`k=\frac{m_1g}{x}=\frac{4.0\times9.8}{0.16}=245\ \text{N/m}`],
    ['Period:', X`T=2\pi\sqrt{\frac{m_2}{k}}=2\pi\sqrt{\frac{0.50}{245}}=2\pi\times0.0452`],
    ['Result:', X`T=0.28\ \text{s}`]]);
  put('c11phys-s284', X`T=1\ \text{s},\quad g=9.8\ \text{m s}^{-2}`, 'The length ℓ and the frequency f.', [
    ['Length:', X`\ell=\frac{gT^2}{4\pi^2}=\frac{9.8\times1}{4\times9.87}=0.248\ \text{m}\approx0.25\ \text{m}`],
    ['Frequency:', X`f=\frac1T=1\ \text{cps}=1\ \text{Hz}`],
    ['Results:', X`\ell=0.25\ \text{m},\quad f=1\ \text{cps}`]]);
  put('c11phys-s285', X`k=80.0\ \text{N m}^{-1},\quad m=1.0\ \text{kg},\quad v_{max}=1\ \text{m s}^{-1}`, 'The amplitude x₀.', [
    ['Angular frequency:', X`\omega=\sqrt{\frac km}=\sqrt{80}=8.94\ \text{rad/s}`],
    ['At the mean position the speed is greatest, v = ωx₀:', X`x_0=\frac{v}{\omega}=\frac{1}{8.94}=0.112\ \text{m}`],
    ['Result:', X`x_0=0.11\ \text{m}`]]);
  put('c11phys-s286', X`m=800\ \text{g}=0.8\ \text{kg},\ x_0=0.30\ \text{m},\ F=60\ \text{N at }0.30\ \text{m},\ x=12\ \text{cm}`, 'T, a, v, K.E. and P.E. at x = 12 cm.', [
    ['Spring constant and angular frequency:', X`k=\frac{F}{x_0}=\frac{60}{0.30}=200\ \text{N/m},\quad \omega=\sqrt{\frac{200}{0.8}}=15.8\ \text{rad/s}`],
    ['(i) Period:', X`T=\frac{2\pi}{\omega}=\frac{2\pi}{15.8}=0.40\ \text{s}`],
    ['(ii) Acceleration at 0.12 m:', X`a=\omega^2x=250\times0.12=30\ \text{m s}^{-2}`],
    ['(iii) Speed:', X`v=\omega\sqrt{x_0^2-x^2}=15.8\sqrt{0.09-0.0144}=4.35\ \text{m s}^{-1}`],
    ['(iv) Kinetic energy:', X`K.E=\tfrac12k(x_0^2-x^2)=100\times0.0756=7.56\ \text{J}\approx7.6\ \text{J}`],
    ['(v) Potential energy (the book’s T, a and v do not follow from its data; its K.E. and P.E. do):', X`P.E=\tfrac12kx^2=100\times0.0144=1.44\ \text{J}`]],
  'T = 0.40 s, a = 30 m s⁻², v = 4.35 m s⁻¹, K.E = 7.6 J, P.E = 1.44 J (the book prints T = 1.3 s, a = 3 m s⁻², v = 1.4 m s⁻¹, which do not follow from its data)');
  put('c11phys-s287', X`x=0.25\cos\left(\frac{\pi}{8}t\right),\quad t=2.0\ \text{s}`, 'The amplitude, frequency, period and displacement at 2.0 s.', [
    ['Compare with x = x₀ cos ωt:', X`x_0=0.25\ \text{m},\quad \omega=\frac{\pi}{8}\ \text{rad/s}`],
    ['Frequency and period:', X`f=\frac{\omega}{2\pi}=\frac{\pi/8}{2\pi}=\frac1{16}\ \text{Hz},\quad T=\frac1f=16\ \text{s}`],
    ['Displacement at 2.0 s:', X`x=0.25\cos\left(\frac{\pi}{8}\times2\right)=0.25\cos\frac{\pi}{4}=0.25\times0.707=0.18\ \text{m}`],
    ['Results:', X`0.25\ \text{m},\quad \tfrac1{16}\ \text{Hz},\quad 16\ \text{s},\quad 0.18\ \text{m}`]]);

  // ---------------- Unit 8 Waves ----------------
  put('c11phys-s322', X`f_1=500\ \text{MHz},\quad f_2=505\ \text{MHz},\quad c=3\times10^8\ \text{m s}^{-1}`, 'The two wavelengths.', [
    ['λ = c/f for vision:', X`\lambda_1=\frac{3\times10^8}{500\times10^6}=0.600\ \text{m}=60.0\ \text{cm}`],
    ['For sound:', X`\lambda_2=\frac{3\times10^8}{505\times10^6}=0.594\ \text{m}=59.4\ \text{cm}`],
    ['Results:', X`60.0\ \text{cm},\quad 59.4\ \text{cm}`]]);
  put('c11phys-s323', X`48\ \text{waves in }60\ \text{s},\quad \lambda=10\ \text{m}`, 'The velocity v of the waves.', [
    ['Frequency:', X`f=\frac{48}{60}=0.8\ \text{Hz}`],
    ['Result:', X`v=f\lambda=0.8\times10=8\ \text{m s}^{-1}`]]);
  put('c11phys-s324', X`500\ \text{waves in }10\ \text{s},\quad v=3.5\ \text{m s}^{-1}`, 'The wavelength λ.', [
    ['Frequency:', X`f=\frac{500}{10}=50\ \text{Hz}`],
    ['Result:', X`\lambda=\frac{v}{f}=\frac{3.5}{50}=0.07\ \text{m}=7\ \text{cm}`]]);
  put('c11phys-s325', X`L=1.3\ \text{m},\quad 4\ \text{nodes},\quad f=500\ \text{Hz}`, 'The wavelength and the wave speed.', [
    ['4 nodes with 2 at the ends make 3 loops, each half a wavelength:', X`L=\frac{3\lambda}{2}\Rightarrow\lambda=\frac{2L}{3}=\frac{2\times1.3}{3}=0.866\ \text{m}`],
    ['Speed:', X`v=f\lambda=500\times0.866=433\ \text{m s}^{-1}`],
    ['Results:', X`\lambda=0.866\ \text{m},\quad v=433\ \text{m s}^{-1}`]]);
  put('c11phys-s326', X`T=400\ \text{N},\quad m=300\ \text{g}=0.300\ \text{kg},\quad L=1.6\ \text{m},\quad f=40\ \text{Hz}`, 'The wavelength λ.', [
    ['Mass per unit length:', X`\mu=\frac{0.300}{1.6}=0.1875\ \text{kg/m}`],
    ['Speed of the transverse wave:', X`v=\sqrt{\frac{T}{\mu}}=\sqrt{\frac{400}{0.1875}}=46.2\ \text{m/s}`],
    ['Result:', X`\lambda=\frac{v}{f}=\frac{46.2}{40}=1.15\ \text{m}`]]);
  put('c11phys-s327', X`M_H=2.0,\ \gamma_H=1.4;\quad M_{He}=4.0,\ \gamma_{He}=1.66;\quad \text{same }T`, 'The ratio of the speeds of sound.', [
    ['Speed of sound in a gas:', X`v=\sqrt{\frac{\gamma RT}{M}}\ \Rightarrow\ \frac{v_{He}}{v_H}=\sqrt{\frac{\gamma_{He}/M_{He}}{\gamma_H/M_H}}`],
    ['Substitute:', X`\frac{v_{He}}{v_H}=\sqrt{\frac{1.66/4.0}{1.4/2.0}}=\sqrt{0.593}=0.77`],
    ['Result:', X`v_{He}=0.77\,v_H`]]);
  put('c11phys-s328', X`v_0=332\ \text{m s}^{-1},\quad t=22^\circ\text{C}`, 'The speed of sound at 22 °C.', [
    ['The speed rises 0.61 m/s for each degree:', X`v=v_0+0.61t=332+0.61\times22`],
    ['Result (the book prints 345.2):', X`v=345.4\ \text{m s}^{-1}`]]);
  put('c11phys-s329', X`f_P=512\ \text{Hz},\ 4\ \text{beats/s};\ \text{after loading Q: }3\ \text{beats/s}`, 'The frequency of Q before and after loading.', [
    ['Q differs from P by 4 Hz:', X`f_Q=512\pm4=516\ \text{Hz or }508\ \text{Hz}`],
    ['Wax lowers the frequency of Q. From 508 Hz the beats would rise to 5; from 516 Hz they fall to 3:', X`516-1=515\ \text{Hz}\Rightarrow515-512=3\ \text{beats/s}`],
    ['Result:', X`f_Q=516\ \text{Hz},\quad f_Q'=515\ \text{Hz}`]]);
  put('c11phys-s330', X`v=340\ \text{m s}^{-1},\quad \lambda_A=1.5\ \text{m},\quad \lambda_B=1.68\ \text{m}`, 'The number of beats per second.', [
    ['Frequencies:', X`f_A=\frac{340}{1.5}=226.7\ \text{Hz},\quad f_B=\frac{340}{1.68}=202.4\ \text{Hz}`],
    ['Result:', X`N=f_A-f_B=24.3\approx24\ \text{beats/s}`]]);
  put('c11phys-s331', X`f=200\ \text{Hz},\quad u_s=18\ \text{m s}^{-1}\ \text{(receding)},\quad v=331\ \text{m s}^{-1}`, 'The frequency heard.', [
    ['For a source moving away:', X`f'=\frac{v}{v+u_s}f=\frac{331\times200}{331+18}=\frac{66200}{349}`],
    ['Result:', X`f'=189.68\ \text{Hz}`]]);
  put('c11phys-s332', X`f=150\ \text{Hz},\quad u_s=35.0\ \text{m/s},\quad v=340\ \text{m/s}`, 'The frequencies heard as the train comes and goes, and by the engineer.', [
    ['(a) Approaching:', X`f'=\frac{v}{v-u_s}f=\frac{340\times150}{305}=167\ \text{Hz}`],
    ['(a) After passing:', X`f''=\frac{v}{v+u_s}f=\frac{340\times150}{375}=136\ \text{Hz}`],
    ['(b) The engineer moves with the horn, so there is no Doppler shift (the book prints no answer for b):', X`f=150\ \text{Hz}`],
    ['Results:', X`167\ \text{Hz},\quad 136\ \text{Hz},\quad 150\ \text{Hz}`]]);
  put('c11phys-s333', X`L_c=3.6\ \text{m (closed pipe)}`, 'The length L_o of the open pipe.', [
    ['First overtone of an open pipe and of a closed pipe:', X`f_o=\frac{2v}{2L_o}=\frac{v}{L_o},\qquad f_c=\frac{3v}{4L_c}`],
    ['They are equal:', X`\frac{v}{L_o}=\frac{3v}{4\times3.6}=\frac{3v}{14.4}`],
    ['Result:', X`L_o=\frac{14.4}{3}=4.8\ \text{m}`]]);
  put('c11phys-s334', X`f_2=1200\ \text{Hz (first overtone)},\quad v=340\ \text{m s}^{-1}`, 'The length L of the open pipe.', [
    ['First overtone of an open pipe:', X`f_2=\frac{2v}{2L}=\frac{v}{L}`],
    ['Result:', X`L=\frac{340}{1200}=0.283\ \text{m}=28.3\ \text{cm}`]]);

  // ---------------- Unit 9 Physical optics ----------------
  put('c11phys-s365', X`d=1\ \text{mm},\quad \lambda=620\ \text{nm},\quad L=3\ \text{m},\quad m=5`, 'The distance y₅ of the fifth bright fringe.', [
    ['Bright fringe position:', X`y_m=\frac{m\lambda L}{d}`],
    ['Result:', X`y_5=\frac{5\times620\times10^{-9}\times3}{1\times10^{-3}}=9.3\times10^{-3}\ \text{m}=9.3\ \text{mm}`]]);
  put('c11phys-s366', X`\lambda_1=5.8\times10^{-7}\ \text{m};\ \text{4th dark of }\lambda_1=\text{5th bright of }\lambda_2`, 'The unknown wavelength λ₂.', [
    ['Positions of the two fringes (fourth dark taken as m = 4):', X`y=\left(4+\tfrac12\right)\frac{\lambda_1L}{d},\qquad y=5\frac{\lambda_2L}{d}`],
    ['They coincide:', X`5\lambda_2=4.5\lambda_1`],
    ['Result:', X`\lambda_2=\frac{4.5\times5.8\times10^{-7}}{5}=5.2\times10^{-7}\ \text{m}`]]);
  put('c11phys-s367', X`L=0.1\ \text{mm},\quad \lambda=580\ \text{nm}`, 'The number of fringes m.', [
    ['Each fringe moves the mirror half a wavelength:', X`L=\frac{m\lambda}{2}\Rightarrow m=\frac{2L}{\lambda}`],
    ['Result:', X`m=\frac{2\times0.1\times10^{-3}}{580\times10^{-9}}=344.8\approx345`]]);
  put('c11phys-s368', X`n=1.40,\quad \lambda=546.1\ \text{nm}`, 'The thickness t of the film.', [
    ['The film looks black when the reflected rays cancel (thinnest case):', X`2nt=\lambda`],
    ['Result:', X`t=\frac{\lambda}{2n}=\frac{546.1\times10^{-9}}{2\times1.40}=1.95\times10^{-7}\ \text{m}`]]);
  put('c11phys-s369', X`N=5000\ \text{lines/cm},\quad m=2,\quad \lambda=589\ \text{nm}`, 'The angle θ of the second-order spectrum.', [
    ['Grating element:', X`d=\frac{1\ \text{cm}}{5000}=2.0\times10^{-6}\ \text{m}`],
    ['Grating equation d sin θ = mλ:', X`\sin\theta=\frac{2\times589\times10^{-9}}{2.0\times10^{-6}}=0.589`],
    ['Result (the book prints 0.36°, a misprint of 36°):', X`\theta=36^\circ`]]);
  put('c11phys-s370', X`N=250\ \text{lines/mm},\quad m=2,\quad \theta=12^\circ`, 'The wavelength λ.', [
    ['Grating element:', X`d=\frac{1\ \text{mm}}{250}=4\times10^{-6}\ \text{m}`],
    ['From d sin θ = mλ:', X`\lambda=\frac{d\sin\theta}{m}=\frac{4\times10^{-6}\times0.2079}{2}`],
    ['Result:', X`\lambda=4.158\times10^{-7}\ \text{m}=4158\times10^{-10}\ \text{m}`]]);
  put('c11phys-s371', X`m=1,\quad \theta=5^\circ,\quad d=2.8\times10^{-10}\ \text{m}`, 'The wavelength of the X-rays.', [
    ['Bragg’s law:', X`2d\sin\theta=m\lambda\Rightarrow\lambda=2d\sin\theta`],
    ['Result:', X`\lambda=2\times2.8\times10^{-10}\times0.0872=0.49\times10^{-10}\ \text{m}`]]);
  put('c11phys-s372', X`\lambda=0.48\times10^{-10}\ \text{m},\quad \theta=20^\circ,\quad m=1`, 'The plane spacing d.', [
    ['Bragg’s law:', X`d=\frac{m\lambda}{2\sin\theta}=\frac{0.48\times10^{-10}}{2\times0.342}`],
    ['Result:', X`d=0.70\times10^{-10}\ \text{m}`]]);
  put('c11phys-s373', X`d=0.282\ \text{nm},\quad \theta=7^\circ,\quad n=1`, 'The wavelength λ.', [
    ['Bragg’s law:', X`\lambda=\frac{2d\sin\theta}{n}=2\times0.282\times\sin7^\circ=0.564\times0.1219`],
    ['Result:', X`\lambda=0.069\ \text{nm}`]]);

  // ---------------- Unit 10 Thermodynamics ----------------
  put('c11phys-s408', X`h=854\ \text{m},\quad T_1=20^\circ\text{C},\quad c=4200\ \text{J kg}^{-1}\text{K}^{-1}`, 'The final temperature.', [
    ['Loss of P.E. = heat gained:', X`mgh=mc\Delta T\Rightarrow\Delta T=\frac{gh}{c}`],
    ['Rise in temperature:', X`\Delta T=\frac{9.8\times854}{4200}=1.99\approx2^\circ\text{C}`],
    ['Result:', X`T_2=20+2=22^\circ\text{C}`]]);
  put('c11phys-s409', X`\Delta Q=25200\ \text{J},\quad \Delta W=6000\ \text{J}`, 'The change in internal energy ΔU.', [
    ['First law of thermodynamics:', X`\Delta U=\Delta Q-\Delta W`],
    ['Result:', X`\Delta U=25200-6000=19200\ \text{J}`]]);
  put('c11phys-s410', X`\Delta Q=180\ \text{J (constant pressure)},\quad \gamma=1.41`, 'ΔU and the work done by the gas.', [
    ['At constant pressure ΔQ = nC_pΔT and ΔU = nC_vΔT:', X`\Delta U=\Delta Q\frac{C_v}{C_p}=\frac{\Delta Q}{\gamma}=\frac{180}{1.41}=127.66\ \text{J}`],
    ['First law:', X`\Delta W=\Delta Q-\Delta U=180-127.66=52.34\ \text{J}`],
    ['Results:', X`\Delta U=127.66\ \text{J},\quad \Delta W=52.34\ \text{J}`]]);
  put('c11phys-s411', X`T_1=100^\circ\text{C}=373\ \text{K},\quad T_2=0^\circ\text{C}=273\ \text{K}`, 'The efficiency η.', [
    ['Carnot efficiency:', X`\eta=1-\frac{T_2}{T_1}=1-\frac{273}{373}=0.268`],
    ['Result:', X`\eta=26.8\%`]]);
  put('c11phys-s412', X`Q_1=2000\ \text{J},\quad T_1=227^\circ\text{C}=500\ \text{K},\quad Q_2=1200\ \text{J}`, 'The efficiency, the sink temperature and the work per cycle.', [
    ['Efficiency:', X`\eta=1-\frac{Q_2}{Q_1}=1-\frac{1200}{2000}=0.40=40\%`],
    ['For a Carnot engine Q₂/Q₁ = T₂/T₁:', X`T_2=0.6\times500=300\ \text{K}=27^\circ\text{C}`],
    ['Work per cycle:', X`W=Q_1-Q_2=2000-1200=800\ \text{J}`],
    ['Results:', X`40\%,\quad 27^\circ\text{C},\quad 800\ \text{J}`]]);
  put('c11phys-s413', X`m=1\ \text{g},\ L_f=336000\ \text{J kg}^{-1},\ T_2=273\ \text{K},\ T_1=310\ \text{K}`, 'The least work W and the heat given to the surroundings.', [
    ['Heat to be taken out of the water:', X`Q_2=mL_f=0.001\times336000=336\ \text{J}`],
    ['Ideal refrigerator: W = Q₂ (T₁ − T₂)/T₂:', X`W=336\times\frac{37}{273}=45.54\ \text{J}`],
    ['Heat passed to the surroundings:', X`Q_1=Q_2+W=336+45.54=381.54\ \text{J}`],
    ['Results:', X`45.54\ \text{J},\quad 381.54\ \text{J}`]]);
  put('c11phys-s414', X`m=10\ \text{kg},\ T_1=363\ \text{K},\ T_2=373\ \text{K},\ c=4180\ \text{J kg}^{-1}\text{K}^{-1}`, 'The change in entropy ΔS.', [
    ['The temperature changes, so add dQ/T over the heating:', X`\Delta S=mc\ln\frac{T_2}{T_1}`],
    ['Substitute:', X`\Delta S=10\times4180\times\ln\frac{373}{363}=41800\times0.02718`],
    ['Result:', X`\Delta S=1135.8\ \text{J K}^{-1}`]]);
  put('c11phys-s415', X`(i)\ Q=1176,\ W=352.8;\ (ii)\ Q=1050,\ W=84;\ (iii)\ Q=-210\ \text{J}`, 'The change in internal energy in each case.', [
    ['First law ΔU = ΔQ − ΔW. (i)', X`\Delta U=1176-352.8=823.2\ \text{J}`],
    ['(ii)', X`\Delta U=1050-84=966\ \text{J}`],
    ['(iii) At constant volume no work is done:', X`\Delta U=\Delta Q=-210\ \text{J}`],
    ['Results:', X`823.2\ \text{J},\quad 966\ \text{J},\quad -210\ \text{J}`]]);
  put('c11phys-s416', X`T_1=293\ \text{K},\ P_1=1.50\times10^5\ \text{Pa},\ V_1=1.00\ \text{L},\ V_2=2V_1,\ P_2=1.013\times10^5\ \text{Pa}`, 'The number of moles n and the final temperature T₂.', [
    ['(a) Ideal gas equation:', X`n=\frac{P_1V_1}{RT_1}=\frac{1.50\times10^5\times1.00\times10^{-3}}{8.314\times293}=6.16\times10^{-2}\ \text{mol}`],
    ['(b) General gas law:', X`T_2=T_1\frac{P_2V_2}{P_1V_1}=293\times\frac{1.013\times10^5\times2.00}{1.50\times10^5\times1.00}`],
    ['', X`T_2=293\times1.351=395\ \text{K}`],
    ['Results:', X`6.16\times10^{-2}\ \text{mol},\quad 395\ \text{K}`]]);
  put('c11phys-s417', X`m=25.0\ \text{g},\ L_f=3.33\times10^5\ \text{J kg}^{-1},\ T_{ice}=273\ \text{K},\ T_{steam}=373\ \text{K}`, 'ΔS of the ice, of the steam and of the universe.', [
    ['Heat taken by the ice:', X`Q=mL_f=0.025\times3.33\times10^5=8325\ \text{J}`],
    ['(a) Ice gains heat at 273 K:', X`\Delta S_{ice}=\frac{8325}{273}=+30.5\ \text{J/K}`],
    ['(b) Steam gives the same heat at 373 K:', X`\Delta S_{steam}=-\frac{8325}{373}=-22.3\ \text{J/K}`],
    ['(c) Universe:', X`\Delta S=30.5-22.3=+8.2\ \text{J/K}`]]);
})();
