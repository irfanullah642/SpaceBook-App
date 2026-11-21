/* Chemistry 9 and 10, Computer Science 9, General Science 4, 7 and 8 (KPTBB): calculation questions solved step by step in the
 * board layout of Mathematics (owner fix, 2026-11-04: "whenever such a mathematical question comes, even in Chemistry, Biology,
 * Physics, Statistics or any subject, solve it as you solve the detailed step-by-step answer in Mathematics").
 *
 * Each record replaces the bullet-line working of a CLS6_SOLUTIONS entry with given {m} / req / steps [{en, m}]: js/sb_solve.js
 * board() draws Given / Required / Step n and puts the last line in the ✓ box, and js/vr_auto.js plays the same lines on the
 * animated board. Every value was worked again by hand; the book's printed answer stays the result (misprints named in the steps).
 * Loaded after all the book files (just before js/sb_solve.js). */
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

  // ---------------- Chemistry 9 ----------------
  put('c9chem-s16', X`m=151\ \text{g},\quad C=12,\ H=1\ \text{amu}`, 'The number of moles of butane C₄H₁₀.', [
    ['Molar mass of C₄H₁₀:', X`M=4(12)+10(1)=48+10=58\ \text{g/mol}`],
    ['Moles = mass ÷ molar mass:', X`n=\frac{m}{M}=\frac{151}{58}`],
    ['Result:', X`n=2.603\ \text{mol}`]], '2.603 moles of butane');
  put('c9chem-s17', X`n=5\ \text{mol of ice (H}_2\text{O)},\quad H=1,\ O=16\ \text{amu}`, 'The mass of 5 moles of ice.', [
    ['Molar mass of H₂O:', X`M=2(1)+16=18\ \text{g/mol}`],
    ['Mass = moles × molar mass:', X`m=nM=5\times18=90\ \text{g}`]], '90 g of ice');
  put('c9chem-s18', X`n=6.50\ \text{mol CH}_4,\quad N_A=6.023\times10^{23}\ \text{mol}^{-1}`, 'The number of molecules N.', [
    ['Number of molecules = moles × Avogadro’s number:', X`N=nN_A=6.50\times6.023\times10^{23}`],
    ['Result:', X`N=3.91\times10^{24}\ \text{molecules}`]], '3.91 × 10²⁴ molecules of CH₄');
  put('c9chem-s20', X`N=6.68\times10^{23}\ \text{molecules of PCl}_3,\quad P=31,\ Cl=35.5`, 'The mass of PCl₃.', [
    ['Moles from the number of molecules:', X`n=\frac{N}{N_A}=\frac{6.68\times10^{23}}{6.023\times10^{23}}=1.109\ \text{mol}`],
    ['Molar mass of PCl₃:', X`M=31+3(35.5)=137.5\ \text{g/mol}`],
    ['Mass = moles × molar mass:', X`m=nM=1.109\times137.5=152.5\ \text{g}`]], '152.5 g of PCl₃');
  put('c9chem-s24', X`C=12,\ H=1,\ Al=27,\ Cl=35.5,\ Fe=56,\ O=16\ \text{amu}`, '(a) Molecular mass and formula mass. (b) The mass of each compound in amu.', [
    ['(a) Molecular mass is the sum of the atomic masses in one molecule (covalent, e.g. C₆H₆); formula mass is the same sum for one formula unit of an ionic compound (e.g. AlCl₃, Fe₂O₃).'],
    ['(i) Benzene, a molecule:', X`\text{C}_6\text{H}_6=6(12)+6(1)=78\ \text{amu}`],
    ['(ii) Ethane, a molecule:', X`\text{C}_2\text{H}_6=2(12)+6(1)=30\ \text{amu}`],
    ['(iii) Aluminium chloride, a formula unit:', X`\text{AlCl}_3=27+3(35.5)=133.5\ \text{amu}`],
    ['(iv) Iron oxide, a formula unit:', X`\text{Fe}_2\text{O}_3=2(56)+3(16)=160\ \text{amu}`],
    ['Results:', X`78,\quad 30,\quad 133.5,\quad 160\ \text{amu}`]], '(b) C₆H₆ 78 amu, C₂H₆ 30 amu (molecular masses); AlCl₃ 133.5 amu, Fe₂O₃ 160 amu (formula masses)');
  put('c9chem-s39', X`\text{a. }1s^2\,2s^2\,2p^6\,3s^1\quad\text{b. }1s^2\,2s^2\,2p^6\,3s^2\,3p^5\quad\text{c. }1s^2\,2s^2\,2p^6\,3s^2\,3p^6\,4s^2`, 'The number of electrons and the element.', [
    ['Add the superscripts; in a neutral atom electrons = protons = atomic number. a.', X`2+2+6+1=11\Rightarrow Z=11,\ \text{Sodium (Na)}`],
    ['b.', X`2+2+6+2+5=17\Rightarrow Z=17,\ \text{Chlorine (Cl)}`],
    ['c.', X`2+2+6+2+6+2=20\Rightarrow Z=20,\ \text{Calcium (Ca)}`],
    ['Results:', X`11\ \text{Na},\quad 17\ \text{Cl},\quad 20\ \text{Ca}`]], 'a. 11 electrons, sodium (Na); b. 17, chlorine (Cl); c. 20, calcium (Ca)');
  put('c9chem-s111', X`V_1=7.55\ \text{dm}^3,\quad P_1=828\ \text{torr},\quad V_2=14.3\ \text{dm}^3,\quad T\ \text{constant}`, 'The final pressure P₂.', [
    ['Boyle’s law:', X`P_1V_1=P_2V_2\Rightarrow P_2=\frac{P_1V_1}{V_2}`],
    ['Substitute:', X`P_2=\frac{828\times7.55}{14.3}=\frac{6251.4}{14.3}`],
    ['Result:', X`P_2=437.160\ \text{torr}`]]);
  put('c9chem-s112', X`V_1=5.41\ \text{dm}^3,\quad T_1=353\ \text{K},\quad T_2=302\ \text{K},\quad P\ \text{constant}`, 'The final volume V₂.', [
    ['Charles’s law:', X`\frac{V_1}{T_1}=\frac{V_2}{T_2}\Rightarrow V_2=\frac{V_1T_2}{T_1}`],
    ['Substitute:', X`V_2=\frac{5.41\times302}{353}=\frac{1633.82}{353}=4.628`],
    ['Result (as printed in the book):', X`V_2=4.62\ \text{dm}^3`]]);
  put('c9chem-s113', X`V_2=731\ \text{cm}^3,\quad T_1=0^\circ\text{C},\quad T_2=-14^\circ\text{C},\quad P\ \text{constant}`, 'The initial volume V₁.', [
    ['Temperatures in kelvin:', X`T_1=0+273=273\ \text{K},\quad T_2=-14+273=259\ \text{K}`],
    ['Charles’s law:', X`\frac{V_1}{T_1}=\frac{V_2}{T_2}\Rightarrow V_1=\frac{V_2T_1}{T_2}`],
    ['Substitute:', X`V_1=\frac{731\times273}{259}=\frac{199563}{259}`],
    ['Result:', X`V_1=770.513\ \text{cm}^3`]]);
  put('c9chem-s115', X`V_1=5.13\ \text{dm}^3,\quad T_1=171\ \text{K},\quad T_2=319\ \text{K},\quad P\ \text{constant}`, 'The final volume V₂.', [
    ['Charles’s law:', X`V_2=\frac{V_1T_2}{T_1}`],
    ['Substitute:', X`V_2=\frac{5.13\times319}{171}=\frac{1636.47}{171}`],
    ['Result:', X`V_2=9.57\ \text{dm}^3`]]);
  put('c9chem-s137', X`m=5.85\ \text{g KI},\quad V=0.125\ \text{dm}^3,\quad K=39,\ I=127`, 'The molarity M.', [
    ['Molar mass of KI:', X`39+127=166\ \text{g/mol}`],
    ['Moles of KI:', X`n=\frac{5.85}{166}=0.03524\ \text{mol}`],
    ['Molarity = moles ÷ volume in dm³:', X`M=\frac{0.03524}{0.125}=0.2819`],
    ['Result:', X`M=0.28\ \text{M}`]]);
  put('c9chem-s138', X`V=0.500\ \text{dm}^3,\quad M=0.150\ \text{mol dm}^{-3}`, 'The moles of H₂SO₄.', [
    ['Moles = molarity × volume:', X`n=MV=0.150\times0.500`],
    ['Result:', X`n=0.075\ \text{mol}`]]);
  put('c9chem-s139', X`m=40.0\ \text{g NaOH},\quad V=6.00\ \text{dm}^3,\quad Na=23,\ O=16,\ H=1`, 'a. The molar mass of NaOH. b. The molarity.', [
    ['a. Molar mass:', X`M_r=23+16+1=40.0\ \text{g/mol}`],
    ['b. Moles of NaOH:', X`n=\frac{40.0}{40.0}=1.0\ \text{mol}`],
    ['Molarity:', X`M=\frac{1.0}{6.00}=0.1666\approx0.166\ \text{M}`],
    ['Results:', X`40\ \text{g/mol},\quad 0.166\ \text{M}`]]);
  put('c9chem-s140', X`m=14.0\ \text{g NH}_4\text{Br},\quad V=150\ \text{cm}^3=0.150\ \text{dm}^3,\quad N=14,\ H=1,\ Br=79.9`, 'The molarity M.', [
    ['Molar mass of NH₄Br:', X`14+4(1)+79.9=97.9\ \text{g/mol}`],
    ['Moles:', X`n=\frac{14.0}{97.9}=0.14299\ \text{mol}`],
    ['Molarity:', X`M=\frac{0.14299}{0.150}`],
    ['Result:', X`M=0.9533\ \text{M}`]]);
  put('c9chem-s141', X`V=1.00\ \text{dm}^3,\quad M=3.50\ \text{M H}_2\text{SO}_4,\quad M_r=98.0\ \text{g/mol}`, 'a. The solute b. The solvent c. The mass of solute.', [
    ['a, b. The acid is dissolved in water:', X`\text{solute}=\text{H}_2\text{SO}_4,\quad \text{solvent}=\text{H}_2\text{O}`],
    ['c. Moles needed:', X`n=MV=3.50\times1.00=3.50\ \text{mol}`],
    ['Mass = moles × molar mass:', X`m=3.50\times98.0=343\ \text{g}`]]);

  // ---------------- Chemistry 10 ----------------
  put('c10chem-s81', X`[\text{H}^+]=0.5\ \text{M (HCl, strong acid)}`, 'The pH and pOH.', [
    ['HCl ionises completely, so [H⁺] = 0.5 M:', X`pH=-\log[\text{H}^+]=-\log0.5=0.301`],
    ['pH + pOH = 14:', X`pOH=14-0.301=13.699`],
    ['Result:', X`pH=0.301,\quad pOH=13.69`]]);
  put('c10chem-s82', X`[\text{H}_2\text{SO}_4]=0.005\ \text{M}`, 'The pOH.', [
    ['The book takes [H⁺] = 0.005 M (strictly two H⁺ per H₂SO₄ would give 0.01 M and pOH = 12):', X`pH=-\log0.005=2.301`],
    ['pH + pOH = 14:', X`pOH=14-2.301=11.699`]]);
  put('c10chem-s83', X`[\text{NaOH}]=0.2\ \text{M (strong base)}`, 'The pH.', [
    ['NaOH ionises completely, so [OH⁻] = 0.2 M:', X`pOH=-\log[\text{OH}^-]=-\log0.2=0.699`],
    ['pH + pOH = 14:', X`pH=14-0.699=13.301`],
    ['Result:', X`pH=13.30`]], 'pH = 13.30');
  put('c10chem-s341', X`\text{urea NH}_2\text{CONH}_2,\quad N=14,\ H=1,\ C=12,\ O=16`, 'The percentage of nitrogen.', [
    ['Molecular mass of urea:', X`2(14)+4(1)+12+16=60`],
    ['Mass of nitrogen in one molecule:', X`2\times14=28`],
    ['Percentage = (mass of N ÷ molecular mass) × 100:', X`\%N=\frac{28}{60}\times100=46.67\%`]]);
  put('c10chem-s365', X`\text{urea CO(NH}_2)_2,\quad N=14,\ H=1,\ C=12,\ O=16`, 'The composition of urea and its percentage of nitrogen.', [
    ['Molar mass:', X`12+16+2(14+2)=60\ \text{g/mol}`],
    ['Nitrogen in one mole:', X`2\times14=28\ \text{g}`],
    ['Percentage of nitrogen:', X`\%N=\frac{28}{60}\times100=46.7\%`]]);

  put('c10chem-s30', X`2\text{SO}_2+\text{O}_2\rightleftharpoons2\text{SO}_3;\ [\text{SO}_2]=1.50,\ [\text{O}_2]=1.25,\ [\text{SO}_3]=3.50\ \text{mol dm}^{-3}`, 'K_c at 600 °C.', [
    ['Equilibrium constant expression:', X`K_c=\frac{[\text{SO}_3]^2}{[\text{SO}_2]^2[\text{O}_2]}`],
    ['Substitute:', X`K_c=\frac{(3.50)^2}{(1.50)^2(1.25)}=\frac{12.25}{2.8125}`],
    ['Result:', X`K_c=4.36\ \text{mol}^{-1}\text{dm}^3`]]);

  // ---------------- Physics 10 (found in the 2026-11-04 sweep) ----------------
  put('c10phys-s33', X`t=5\ \text{s},\quad T=26^\circ\text{C},\quad v_0=331\ \text{m/s}`, 'The distance of the tank.', [
    ['Speed of sound at 26 °C:', X`v=331+0.6\times26=346.6\ \text{m/s}`],
    ['Light arrives almost at once, so the sound takes the 5 s:', X`d=vt=346.6\times5=1733\ \text{m}`],
    ['Result:', X`d\approx1.73\ \text{km}`]]);
  put('c10phys-s124', X`P=100\ \text{W}=0.1\ \text{kW},\quad t=3\ \text{months}=90\ \text{days},\quad \text{Rs }8.11/\text{kWh}`, 'The cost of running the bulb.', [
    ['Time in hours (on day and night):', X`t=90\times24=2160\ \text{h}`],
    ['Energy:', X`E=Pt=0.1\times2160=216\ \text{kWh}`],
    ['Cost:', X`216\times8.11=1751.8`],
    ['Result:', X`\text{about Rs }1752`]]);
  put('c10phys-s253', X`{}^{224}_{88}\text{Ra}\xrightarrow{\ \alpha\ }\ ?`, 'The daughter nucleus.', [
    ['An alpha particle takes 4 from A and 2 from Z:', X`A=224-4=220,\quad Z=88-2=86\ (\text{Rn})`],
    ['Decay equation:', X`{}^{224}_{88}\text{Ra}\rightarrow{}^{220}_{86}\text{Rn}+{}^{4}_{2}\text{He}+Q`]]);
  put('c10phys-s255', X`T_{1/2}=22.3\ \text{years},\quad N_0=80\ \text{mg},\quad t=66.9\ \text{years}`, 'The mass of lead left.', [
    ['Number of half-lives:', X`n=\frac{66.9}{22.3}=3`],
    ['After n half-lives:', X`N=\frac{N_0}{2^n}=\frac{80}{8}=10\ \text{mg}`]]);

  // ---------------- General Science 6 and 7 (found in the 2026-11-04 sweep) ----------------
  put('sci-s81', X`1\ \text{oz walnuts}\rightarrow4\ \text{g protein}`, 'The protein in ½ oz of walnuts.', [
    ['Half the amount has half the protein:', X`\tfrac12\times4\ \text{g}=2\ \text{g}`]]);
  put('c7sci-s155', X`Z=9,\quad A=19`, 'The number of protons, electrons and neutrons.', [
    ['Protons = atomic number; a neutral atom has as many electrons:', X`p=Z=9,\quad e=9`],
    ['Neutrons = mass number − atomic number:', X`n=A-Z=19-9=10`],
    ['Results (this atom is fluorine):', X`9\ \text{protons},\ 9\ \text{electrons},\ 10\ \text{neutrons}`]]);

  // ---------------- Computer Science 9 ----------------
  put('c9comp-s62', X`\text{a. }9-5*(6+2)\quad\text{b. }60/10*24+3\quad\text{c. }100\%50-100\%3`, 'The value of each expression.', [
    ['a. Brackets first, then *, then −:', X`9-5\times8=9-40=-31`],
    ['b. / and * from left to right, then +:', X`60/10=6,\quad 6\times24=144,\quad 144+3=147`],
    ['c. % (remainder) before −:', X`100\%50=0,\quad 100\%3=1,\quad 0-1=-1`],
    ['Results:', X`-31,\quad 147,\quad -1`]]);

  // ---------------- General Science 4, 7 and 8 ----------------
  put('c4sci-s255', X`129\times27`, 'The product, worked by hand.', [
    ['Multiply by the ones digit 7:', X`129\times7=903`],
    ['Multiply by the tens digit 2 (that is 20):', X`129\times20=2580`],
    ['Add the two lines:', X`903+2580=3483`],
    ['The calculator gives the same answer; by hand it takes longer:', X`129\times27=3483`]]);
  put('c7sci-s304', X`n=100\ \text{waves},\quad t=20\ \text{s}`, 'The frequency f and the time period T.', [
    ['Frequency = waves per second:', X`f=\frac{n}{t}=\frac{100}{20}=5\ \text{Hz}`],
    ['Time period:', X`T=\frac1f=\frac15=0.2\ \text{s}`],
    ['Results:', X`f=5\ \text{Hz},\quad T=0.2\ \text{s}`]]);
  put('c7sci-s381', X`m=10\ \text{kg},\quad g_{moon}=1.6\ \text{N/kg}`, 'The weight on the moon.', [
    ['Weight = mass × g:', X`W=mg=10\times1.6=16\ \text{N}`]]);
  put('c7sci-s394', X`m=50\ \text{kg},\quad g_{earth}=10\ \text{N/kg},\quad g_{moon}=1.6\ \text{N/kg}`, 'The weight on the earth and on the moon.', [
    ['On the earth:', X`W=mg=50\times10=500\ \text{N}`],
    ['On the moon:', X`W=50\times1.6=80\ \text{N}`],
    ['Results:', X`500\ \text{N},\quad 80\ \text{N}`]]);
  put('c8sci-s209', X`\text{blue: }2\ \text{N left},\ 10\ \text{N right};\quad \text{orange: }8\ \text{N left},\ 5\ \text{N right}`, 'The net force on each ball and its direction.', [
    ['Forces in opposite directions subtract; the net force is along the bigger one. Blue ball:', X`F=10-2=8\ \text{N (right)}`],
    ['Orange ball:', X`F=8-5=3\ \text{N (left)}`],
    ['Results:', X`8\ \text{N right},\quad 3\ \text{N left}`]]);
})();
