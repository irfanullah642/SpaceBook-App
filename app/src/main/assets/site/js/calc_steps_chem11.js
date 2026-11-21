/* Class 11 Chemistry (KPTBB): practice problems and numericals solved step by step in the board layout of Mathematics (owner fix
 * #53, 2026-11-04: "it says Calculate and you have given just the answer ... solve it as you solve the detailed step-by-step answer
 * in Mathematics, in the written solution and in the animated solution").
 *
 * Each record replaces the one-line answer of a CLS6_SOLUTIONS entry (js/chem_11_book.js as rebuilt on 2026-11-04, ids c11chem-sN)
 * with given {m} / req / steps [{en, m}]: js/sb_solve.js board() draws Given / Required / Step n and puts the last line in the ✓ box,
 * and js/vr_auto.js plays the same lines on the animated board. Records that already carry maths steps are not touched. Every value
 * was worked again by hand; the book's printed answer stays the result, differences are named in the steps.
 * Loaded after js/chem_11_book.js; a renumbering of that book's solIds would need these keys moved too. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS;
  if (!SOL) return;
  const X = String.raw;
  const put = (id, given, req, steps, answer) => {
    const old = SOL[id];
    if (!old || (old.steps || []).some(s => s.m || s.h)) return;
    SOL[id] = Object.assign({}, old, {given: {en: '', m: given}, req, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]})), answer: answer || old.answer});
  };
  const NA = X`N_A=6.022\times10^{23}`;

  // ---------------- Unit 1 Stoichiometry: practice problems ----------------
  put('c11chem-s4', X`m=5.68\ \text{g Fe},\quad M=55.8\ \text{g mol}^{-1}`, 'The number of moles of iron.', [
    ['Moles = mass ÷ molar mass:', X`n=\frac{m}{M}=\frac{5.68}{55.8}`],
    ['Result:', X`n=0.102\ \text{mol}`]]);
  put('c11chem-s5', X`n=0.5\ \text{mol Cu},\quad ${NA}\ \text{mol}^{-1}`, 'The number of Cu atoms.', [
    ['Atoms = moles × Avogadro’s number:', X`N=nN_A=0.5\times6.022\times10^{23}`],
    ['Result:', X`N=3.011\times10^{23}\ \text{atoms}`]]);
  put('c11chem-s6', X`N=1.204\times10^{22}\ \text{atoms Pb},\quad M=207\ \text{g mol}^{-1}`, 'The mass of lead.', [
    ['Moles from the number of atoms:', X`n=\frac{N}{N_A}=\frac{1.204\times10^{22}}{6.022\times10^{23}}=0.0200\ \text{mol}`],
    ['Mass = moles × molar mass:', X`m=nM=0.0200\times207=4.14\ \text{g}`]]);
  put('c11chem-s7', X`m=52\ \text{g Si},\quad M=28\ \text{g mol}^{-1}`, 'The number of moles.', [
    ['Moles = mass ÷ molar mass:', X`n=\frac{52}{28}=1.857\ \text{mol}\approx1.86\ \text{mol}`]]);
  put('c11chem-s8', X`m=1.42\ \text{g O}_2,\quad O=16`, 'The number of moles.', [
    ['Molar mass of O₂:', X`M=2\times16=32\ \text{g mol}^{-1}`],
    ['Moles:', X`n=\frac{1.42}{32}=0.0444\ \text{mol}=4.44\times10^{-2}\ \text{mol}`]]);
  put('c11chem-s9', X`N=3.6\times10^{24}\ \text{atoms Li}`, 'The number of moles.', [
    ['Moles = particles ÷ Avogadro’s number:', X`n=\frac{N}{N_A}=\frac{3.6\times10^{24}}{6.022\times10^{23}}=5.98\ \text{mol}`]]);
  put('c11chem-s10', X`N=4\times10^{22}\ \text{formula units KCl}`, 'The number of moles.', [
    ['Moles = formula units ÷ Avogadro’s number:', X`n=\frac{4\times10^{22}}{6.022\times10^{23}}=0.0664\ \text{mol}=6.64\times10^{-2}\ \text{mol}`]]);
  put('c11chem-s11', X`m=4\ \text{g Li},\quad M=7\ \text{g mol}^{-1}`, 'The number of atoms.', [
    ['Moles:', X`n=\frac47=0.571\ \text{mol}`],
    ['Atoms:', X`N=0.571\times6.022\times10^{23}=3.44\times10^{23}\ \text{atoms}`]]);
  put('c11chem-s12', X`m=4\ \text{g Cl}_2,\quad M=71\ \text{g mol}^{-1}`, 'The number of molecules.', [
    ['Moles:', X`n=\frac{4}{71}=0.0563\ \text{mol}`],
    ['Molecules:', X`N=0.0563\times6.022\times10^{23}=3.39\times10^{22}\ \text{molecules}`]]);
  put('c11chem-s13', X`m=4\ \text{g H}_2,\quad M=2\ \text{g mol}^{-1}`, 'The number of molecules.', [
    ['Moles:', X`n=\frac42=2.0\ \text{mol}`],
    ['Molecules (the lightest particle, so the most of the four samples):', X`N=2.0\times6.022\times10^{23}=1.204\times10^{24}\ \text{molecules}`]]);
  put('c11chem-s14', X`m=4\ \text{g H}_2\text{O},\quad M=18\ \text{g mol}^{-1}`, 'The number of molecules.', [
    ['Moles:', X`n=\frac{4}{18}=0.222\ \text{mol}`],
    ['Molecules:', X`N=0.222\times6.022\times10^{23}=1.34\times10^{23}\ \text{molecules}`]]);
  put('c11chem-s15', X`\text{C}_6\text{H}_{12}\text{O}_6+6\text{O}_2\rightarrow6\text{CO}_2+6\text{H}_2\text{O},\quad n=2.0\ \text{mol glucose}`, 'The moles of CO₂ produced.', [
    ['Mole ratio from the balanced equation:', X`1\ \text{mol glucose}\equiv6\ \text{mol CO}_2`],
    ['Result:', X`n(\text{CO}_2)=2.0\times6=12\ \text{mol}`]]);
  put('c11chem-s21', X`\text{CaCO}_3\rightarrow\text{CaO}+\text{CO}_2,\quad n=6.5\ \text{mol CaCO}_3`, 'The mass of CO₂.', [
    ['Mole ratio 1 : 1:', X`n(\text{CO}_2)=6.5\ \text{mol}`],
    ['Molar mass of CO₂:', X`M=12+2(16)=44\ \text{g mol}^{-1}`],
    ['Mass:', X`m=6.5\times44=286\ \text{g}`]]);
  put('c11chem-s22', X`m=110\ \text{g CuSO}_4,\quad \text{CuSO}_4\rightarrow\text{CuO}+\text{SO}_3`, 'The moles of copper oxide.', [
    ['Molar mass of CuSO₄:', X`63.5+32+4(16)=159.5\ \text{g mol}^{-1}`],
    ['Moles of CuSO₄:', X`n=\frac{110}{159.5}=0.690\ \text{mol}`],
    ['Mole ratio 1 : 1:', X`n(\text{CuO})=0.690\ \text{mol}`]]);
  put('c11chem-s23', X`m=856\ \text{g C}_6\text{H}_{12}\text{O}_6,\quad \text{C}_6\text{H}_{12}\text{O}_6+6\text{O}_2\rightarrow6\text{CO}_2+6\text{H}_2\text{O}`, 'The mass of CO₂.', [
    ['Moles of glucose (M = 180):', X`n=\frac{856}{180}=4.756\ \text{mol}`],
    ['Mole ratio 1 : 6:', X`n(\text{CO}_2)=6\times4.756=28.53\ \text{mol}`],
    ['Mass of CO₂ (M = 44):', X`m=28.53\times44=1255\ \text{g}\approx1.26\ \text{kg}`]]);
  put('c11chem-s24', X`V=11.5\ \text{dm}^3\ \text{N}_2\ \text{at STP},\quad V_m=22.4\ \text{dm}^3\text{mol}^{-1}`, 'The number of molecules.', [
    ['Moles from the molar volume:', X`n=\frac{11.5}{22.4}=0.513\ \text{mol}`],
    ['Molecules:', X`N=0.513\times6.022\times10^{23}=3.09\times10^{23}\ \text{molecules}`]]);
  put('c11chem-s25', X`n=3\ \text{mol O}_2\ \text{at STP}`, 'The volume in dm³.', [
    ['Volume = moles × molar volume:', X`V=3\times22.4=67.2\ \text{dm}^3`]]);
  put('c11chem-s26', X`V=80\ \text{cm}^3\ \text{CO}_2\ \text{at STP}`, 'The number of CO₂ molecules.', [
    ['Change to dm³:', X`V=\frac{80}{1000}=0.080\ \text{dm}^3`],
    ['Moles:', X`n=\frac{0.080}{22.4}=3.57\times10^{-3}\ \text{mol}`],
    ['Molecules:', X`N=3.57\times10^{-3}\times6.022\times10^{23}=2.15\times10^{21}\ \text{molecules}`]]);
  const pc = (id, f, M, parts, res) => put(id, X`${f},\quad H=1,\ C=12,\ N=14,\ O=16,\ P=31,\ S=32`, 'The percentage of each element by mass.', [
    ['Molar mass:', M]].concat(parts).concat([['Results:', res]]));
  pc('c11chem-s27', X`\text{C}_6\text{H}_6`, X`6(12)+6(1)=78`, [['Percentage = mass of element ÷ molar mass × 100:', X`\%C=\frac{72}{78}\times100=92.3\%`], ['', X`\%H=\frac{6}{78}\times100=7.7\%`]], X`C\ 92.3\%,\quad H\ 7.7\%`);
  pc('c11chem-s28', X`\text{C}_6\text{H}_{12}\text{O}_6`, X`6(12)+12(1)+6(16)=180`, [['Percentage of each element:', X`\%C=\frac{72}{180}\times100=40.0\%`], ['', X`\%H=\frac{12}{180}\times100=6.67\%,\quad \%O=\frac{96}{180}\times100=53.3\%`]], X`C\ 40.0\%,\ H\ 6.67\%,\ O\ 53.3\%`);
  pc('c11chem-s29', X`\text{H}_3\text{PO}_4`, X`3(1)+31+4(16)=98`, [['Percentage of each element:', X`\%H=\frac{3}{98}\times100=3.06\%,\quad \%P=\frac{31}{98}\times100=31.6\%`], ['', X`\%O=\frac{64}{98}\times100=65.3\%`]], X`H\ 3.06\%,\ P\ 31.6\%,\ O\ 65.3\%`);
  const pn = (id, f, M, nN, r) => put(id, X`${f},\quad H=1,\ N=14,\ O=16,\ S=32,\ P=31,\ Cl=35.5`, 'The percentage of nitrogen.', [
    ['Molar mass:', M], ['Mass of nitrogen in one mole:', X`${nN}\times14=${nN * 14}`], ['Percentage:', X`\%N=\frac{${nN * 14}}{${M.split('=').pop()}}\times100=${r}\%`]]);
  pn('c11chem-s31', X`(\text{NH}_4)_2\text{SO}_4`, X`2(14+4)+32+64=132`, 2, '21.2');
  pn('c11chem-s32', X`\text{NH}_4\text{Cl}`, X`14+4+35.5=53.5`, 1, '26.2');
  pn('c11chem-s33', X`\text{NH}_4\text{NO}_3`, X`14+4+14+48=80`, 2, '35.0');
  pn('c11chem-s34', X`(\text{NH}_4)_3\text{PO}_4`, X`3(14+4)+31+64=149`, 3, '28.2');
  put('c11chem-s36', X`2\text{Al}+3\text{Cl}_2\rightarrow2\text{AlCl}_3,\quad 0.600\ \text{mol Cl}_2,\ 0.500\ \text{mol Al}`, 'The reactant in excess and the moles of AlCl₃.', [
    ['Cl₂ needed for all the Al (ratio 2 : 3):', X`0.500\times\frac32=0.750\ \text{mol Cl}_2>0.600\ \text{mol}`],
    ['So Cl₂ runs out first (limiting); Al is in excess. AlCl₃ from Cl₂ (ratio 3 : 2):', X`n(\text{AlCl}_3)=0.600\times\frac23=0.400\ \text{mol}`],
    ['Al used and Al left over:', X`0.400\ \text{mol used},\quad 0.500-0.400=0.100\ \text{mol Al left}`],
    ['Result:', X`\text{Al in excess},\quad 0.400\ \text{mol AlCl}_3`]]);
  put('c11chem-s37', X`\text{Zn}+\text{CuSO}_4\rightarrow\text{ZnSO}_4+\text{Cu},\ 1.274\ \text{g CuSO}_4,\ \text{actual Cu}=0.392\ \text{g}`, 'The percentage yield of copper.', [
    ['Moles of CuSO₄ (M = 159.5):', X`n=\frac{1.274}{159.5}=7.99\times10^{-3}\ \text{mol}`],
    ['Theoretical Cu (ratio 1 : 1, Cu = 63.5):', X`m=7.99\times10^{-3}\times63.5=0.507\ \text{g}`],
    ['Percentage yield:', X`\frac{0.392}{0.507}\times100=77.3\%`]]);
  put('c11chem-s39', X`V=5\ \text{dm}^3,\quad 1\ \text{dm}^3=1000\ \text{cm}^3`, 'The molar volume, and 5 dm³ in cm³.', [
    ['One mole of any gas at STP occupies:', X`V_m=22.4\ \text{dm}^3`],
    ['Convert:', X`5\ \text{dm}^3=5\times1000=5000\ \text{cm}^3`]]);
  put('c11chem-s81', X`V=250\ \text{cm}^3\ \text{water},\quad d=1\ \text{g cm}^{-3},\quad M=18\ \text{g mol}^{-1}`, 'The number of water molecules.', [
    ['Mass of water:', X`m=250\times1=250\ \text{g}`],
    ['Moles:', X`n=\frac{250}{18}=13.9\ \text{mol}`],
    ['Molecules:', X`N=13.9\times6.022\times10^{23}=8.36\times10^{24}\ \text{molecules}`]]);
  put('c11chem-s82', X`250\ \text{g water}+200\ \text{g sucrose C}_{12}\text{H}_{22}\text{O}_{11}\ (M=342)`, 'The sugar molecules, and all the molecules in the glass.', [
    ['Moles of sugar:', X`n=\frac{200}{342}=0.585\ \text{mol}`],
    ['Sugar molecules:', X`N_s=0.585\times6.022\times10^{23}=3.52\times10^{23}`],
    ['Water molecules (as in the first glass):', X`N_w=8.36\times10^{24}`],
    ['Total:', X`N=8.36\times10^{24}+0.35\times10^{24}=8.72\times10^{24}\ \text{molecules}`]]);

  // ---------------- Unit 2 Atomic structure ----------------
  put('c11chem-s86', X`r_n=0.529\,n^2\ \text{Å},\quad n=5,\ 6`, 'The radius of the 5th and 6th orbits.', [
    ['5th orbit:', X`r_5=0.529\times5^2=0.529\times25=13.2\ \text{Å}`],
    ['6th orbit:', X`r_6=0.529\times6^2=0.529\times36=19.0\ \text{Å}`],
    ['Results:', X`13.2\ \text{Å},\quad 19.0\ \text{Å}`]]);
  put('c11chem-s88', X`E_n=-\frac{2.18\times10^{-18}}{n^2}\ \text{J}=-\frac{1312}{n^2}\ \text{kJ mol}^{-1},\quad n=4,\ 5`, 'The energy of the 4th and 5th levels.', [
    ['n = 4:', X`E_4=-\frac{2.18\times10^{-18}}{16}=-1.36\times10^{-19}\ \text{J}\ (-82.0\ \text{kJ mol}^{-1})`],
    ['n = 5:', X`E_5=-\frac{2.18\times10^{-18}}{25}=-8.72\times10^{-20}\ \text{J}\ (-52.5\ \text{kJ mol}^{-1})`],
    ['Results:', X`E_4=-1.36\times10^{-19}\ \text{J},\quad E_5=-8.72\times10^{-20}\ \text{J}`]]);
  put('c11chem-s91', X`n_2=3\rightarrow n_1=1,\quad h=6.626\times10^{-34}\ \text{J s},\quad c=3\times10^8\ \text{m s}^{-1}`, 'The frequency and wavelength of the line.', [
    ['Energy given out:', X`\Delta E=2.18\times10^{-18}\left(\frac1{1^2}-\frac1{3^2}\right)=2.18\times10^{-18}\times\frac89=1.94\times10^{-18}\ \text{J}`],
    ['Frequency ν = ΔE/h:', X`\nu=\frac{1.94\times10^{-18}}{6.626\times10^{-34}}=2.92\times10^{15}\ \text{Hz}`],
    ['Wavelength λ = c/ν (Lyman series, ultraviolet):', X`\lambda=\frac{3\times10^8}{2.92\times10^{15}}=1.03\times10^{-7}\ \text{m}=103\ \text{nm}`]]);

  // ---------------- Unit 7 Chemical equilibrium ----------------
  put('c11chem-s394', X`\text{N}_2+3\text{H}_2\rightleftharpoons2\text{NH}_3,\ K_p=1.44\times10^{-5},\ T=500^\circ\text{C},\ R=0.0821`, 'K_c for the synthesis of ammonia.', [
    ['Change in moles of gas and temperature in K:', X`\Delta n=2-4=-2,\quad T=500+273=773\ \text{K}`],
    ['K_p = K_c (RT)^Δn, so:', X`K_c=K_p(RT)^{2}=1.44\times10^{-5}\times(0.0821\times773)^2`],
    ['', X`K_c=1.44\times10^{-5}\times4027`],
    ['Result:', X`K_c=5.8\times10^{-2}`]]);
  put('c11chem-s395', X`\text{CaF}_2\rightleftharpoons\text{Ca}^{2+}+2\text{F}^-,\quad s=2.05\times10^{-4}\ \text{M}`, 'K_sp of CaF₂.', [
    ['Ion concentrations:', X`[\text{Ca}^{2+}]=s,\quad[\text{F}^-]=2s`],
    ['Solubility product:', X`K_{sp}=s(2s)^2=4s^3=4\times(2.05\times10^{-4})^3`],
    ['Result:', X`K_{sp}=3.446\times10^{-11}`]]);
  put('c11chem-s396', X`\text{AgCl}\rightleftharpoons\text{Ag}^++\text{Cl}^-,\quad K_{sp}=1.8\times10^{-10}`, 'The molar solubility s.', [
    ['Both ions have concentration s:', X`K_{sp}=s\times s=s^2`],
    ['Result:', X`s=\sqrt{1.8\times10^{-10}}=1.34\times10^{-5}\ \text{M}`]]);
  put('c11chem-s397', X`\text{H}_2+\text{I}_2\rightleftharpoons2\text{HI},\ 0.5\ \text{mol each in }1\ \text{dm}^3,\ K_c=54.3`, 'The equilibrium concentrations.', [
    ['Let x mol dm⁻³ of each react:', X`[\text{H}_2]=[\text{I}_2]=0.5-x,\quad[\text{HI}]=2x`],
    ['Equilibrium expression:', X`K_c=\frac{(2x)^2}{(0.5-x)^2}=54.3`],
    ['Take the square root:', X`\frac{2x}{0.5-x}=\sqrt{54.3}=7.37\Rightarrow2x=3.685-7.37x\Rightarrow x=0.393`],
    ['Concentrations (the book prints 0.786 for 2x):', X`[\text{H}_2]=[\text{I}_2]=0.107\ \text{M},\quad[\text{HI}]=0.786\ \text{M}`]]);
  put('c11chem-s398', X`\text{PCl}_5\rightleftharpoons\text{PCl}_3+\text{Cl}_2;\ 1,\ 0.3,\ 0.08\ \text{mol in }10\ \text{L}`, 'K_c.', [
    ['Concentrations = moles ÷ volume:', X`[\text{PCl}_5]=0.1,\ [\text{PCl}_3]=0.03,\ [\text{Cl}_2]=0.008\ \text{M}`],
    ['Equilibrium expression:', X`K_c=\frac{[\text{PCl}_3][\text{Cl}_2]}{[\text{PCl}_5]}=\frac{0.03\times0.008}{0.1}`],
    ['Result:', X`K_c=2.40\times10^{-3}`]]);
  put('c11chem-s399', X`\text{N}_2+\text{O}_2\rightleftharpoons2\text{NO},\quad[\text{N}_2]=[\text{O}_2]=0.25\ \text{M},\quad K_c=0.1`, 'The equilibrium concentration of NO.', [
    ['Equilibrium expression:', X`K_c=\frac{[\text{NO}]^2}{[\text{N}_2][\text{O}_2]}\Rightarrow[\text{NO}]^2=0.1\times0.25\times0.25=6.25\times10^{-3}`],
    ['Result:', X`[\text{NO}]=\sqrt{6.25\times10^{-3}}=0.079\ \text{M}`]]);
  put('c11chem-s405', X`2\text{NO}\rightleftharpoons\text{N}_2+\text{O}_2;\ [\text{N}_2]=[\text{O}_2]=0.05\ \text{M},\ [\text{NO}]=5.5\times10^{-4}\ \text{M}`, 'K_c for the decomposition of NO.', [
    ['Equilibrium expression:', X`K_c=\frac{[\text{N}_2][\text{O}_2]}{[\text{NO}]^2}=\frac{0.05\times0.05}{(5.5\times10^{-4})^2}`],
    ['Work out top and bottom:', X`K_c=\frac{2.5\times10^{-3}}{3.025\times10^{-7}}`],
    ['Result:', X`K_c=8.26\times10^3`]]);
  put('c11chem-s406', X`2\text{SO}_2+\text{O}_2\rightleftharpoons2\text{SO}_3;\ [\text{SO}_2]=0.90,\ [\text{O}_2]=0.35,\ [\text{SO}_3]=1.1\ \text{M}`, 'K_c.', [
    ['Equilibrium expression:', X`K_c=\frac{[\text{SO}_3]^2}{[\text{SO}_2]^2[\text{O}_2]}=\frac{(1.1)^2}{(0.90)^2\times0.35}`],
    ['Work out top and bottom:', X`K_c=\frac{1.21}{0.2835}`],
    ['Result:', X`K_c=4.3`]]);

  // ---------------- Unit 8 Acids, bases and salts ----------------
  put('c11chem-s450', X`[\text{Ca(OH)}_2]=0.0001\ \text{M},\quad \text{Ca(OH)}_2\rightarrow\text{Ca}^{2+}+2\text{OH}^-`, 'The pH.', [
    ['Each formula unit gives two OH⁻:', X`[\text{OH}^-]=2\times10^{-4}\ \text{M}`],
    ['pOH:', X`pOH=-\log(2\times10^{-4})=3.70`],
    ['pH + pOH = 14:', X`pH=14-3.70=10.3`]]);
  put('c11chem-s451', X`pH=4.87,\quad K_w=1\times10^{-14}`, 'The [H⁺] and [OH⁻] concentrations.', [
    ['[H⁺] = antilog(−pH):', X`[\text{H}^+]=10^{-4.87}=1.35\times10^{-5}\ \text{M}`],
    ['[OH⁻] = K_w ÷ [H⁺]:', X`[\text{OH}^-]=\frac{10^{-14}}{1.35\times10^{-5}}=7.41\times10^{-10}\ \text{M}`],
    ['Results:', X`[\text{H}^+]=1.35\times10^{-5}\ \text{M},\quad[\text{OH}^-]=7.41\times10^{-10}\ \text{M}`]]);
  put('c11chem-s452', X`[\text{KOH}]=1.0\times10^{-4}\ \text{M (strong base)}`, 'The pH.', [
    ['KOH ionises fully:', X`[\text{OH}^-]=1.0\times10^{-4}\ \text{M}\Rightarrow pOH=-\log10^{-4}=4`],
    ['pH + pOH = 14:', X`pH=14-4=10`]]);
  put('c11chem-s453', X`[\text{H}_3\text{O}^+]=6.7\times10^{-4}\ \text{M}`, 'The pH.', [
    ['pH = −log[H₃O⁺]:', X`pH=-\log(6.7\times10^{-4})=-(\log6.7-4)=-(0.83-4)`],
    ['Result:', X`pH=3.17`]]);
  put('c11chem-s454', X`[\text{OH}^-]=0.15\ \text{M}`, 'The pH.', [
    ['pOH:', X`pOH=-\log0.15=0.82`],
    ['pH + pOH = 14:', X`pH=14-0.82=13.2`]]);

  // ---------------- Unit 9 Chemical kinetics ----------------
  put('c11chem-s500', X`\text{rate}=k[\text{CO}][\text{NO}_2],\ k=0.50\ \text{dm}^3\text{mol}^{-1}\text{s}^{-1},\ [\text{CO}]=0.025,\ [\text{NO}_2]=0.040`, 'The rate at 400 °C.', [
    ['Substitute in the rate law:', X`\text{rate}=0.50\times0.025\times0.040`],
    ['Result:', X`\text{rate}=5\times10^{-4}\ \text{mol dm}^{-3}\text{s}^{-1}`]]);
  put('c11chem-s518', X`\text{rate}=k[X]^2,\quad[X]\rightarrow3[X]`, 'The factor by which the rate increases.', [
    ['New rate:', X`\text{rate}'=k(3[X])^2=9k[X]^2`],
    ['Result:', X`\text{rate}'=9\times\text{rate}`]]);
  put('c11chem-s519', X`\text{rate}=0.008\ \text{M s}^{-1},\quad[A]=0.002\ \text{M},\quad \text{first order}`, 'The rate constant k.', [
    ['First order: rate = k[A]:', X`k=\frac{\text{rate}}{[A]}=\frac{0.008}{0.002}`],
    ['Result:', X`k=4\ \text{s}^{-1}`]]);
  put('c11chem-s520', X`2\text{N}_2\text{O}_5\rightarrow4\text{NO}_2+\text{O}_2,\quad -\frac{\Delta[\text{N}_2\text{O}_5]}{\Delta t}=4.2\times10^{-7}\ \text{M s}^{-1}`, 'The rate of appearance of NO₂ and of O₂.', [
    ['(a) 4 NO₂ form for every 2 N₂O₅:', X`\frac{\Delta[\text{NO}_2]}{\Delta t}=\frac42\times4.2\times10^{-7}=8.4\times10^{-7}\ \text{M s}^{-1}`],
    ['(b) 1 O₂ forms for every 2 N₂O₅:', X`\frac{\Delta[\text{O}_2]}{\Delta t}=\frac12\times4.2\times10^{-7}=2.1\times10^{-7}\ \text{M s}^{-1}`],
    ['Results:', X`8.4\times10^{-7}\ \text{M s}^{-1},\quad 2.1\times10^{-7}\ \text{M s}^{-1}`]], '(a) 8.4 × 10⁻⁷ M s⁻¹, (b) 2.1 × 10⁻⁷ M s⁻¹');

  // ---------------- Unit 10 Solutions ----------------
  put('c11chem-s549', X`\text{(i) }2.0\ \text{g H}_2\text{SO}_4/2\ \text{dm}^3\ \text{(ii) }0.4\ \text{g NaOH}/100\ \text{cm}^3\ \text{(iii) }0.5\ \text{g Na}_2\text{CO}_3/250\ \text{cm}^3`, 'The molarity of each solution.', [
    ['Molarity = moles of solute ÷ dm³ of solution. (i) H₂SO₄ = 98:', X`M=\frac{2.0/98}{2}=\frac{0.0204}{2}=0.01\ \text{M}`],
    ['(ii) NaOH = 40, 100 cm³ = 0.1 dm³:', X`M=\frac{0.4/40}{0.1}=\frac{0.01}{0.1}=0.1\ \text{M}`],
    ['(iii) Na₂CO₃ = 106, 250 cm³ = 0.25 dm³:', X`M=\frac{0.5/106}{0.25}=\frac{0.00472}{0.25}=0.0189\approx0.02\ \text{M}`],
    ['Results:', X`0.01\ \text{M},\quad 0.1\ \text{M},\quad 0.02\ \text{M}`]]);
  put('c11chem-s550', X`\text{(i) }2.5\ \text{mol H}_2\text{O}+1.5\ \text{mol NaCl (ii) }500\ \text{g H}_2\text{O}+600\ \text{g C}_6\text{H}_{12}\text{O}_6\ \text{(iii) }800\ \text{g H}_2\text{O}+120\ \text{g (CH}_3)_2\text{CO}`, 'The mole fraction of each component.', [
    ['Mole fraction = moles of component ÷ total moles. (i)', X`x_{H_2O}=\frac{2.5}{4.0}=0.625,\quad x_{NaCl}=\frac{1.5}{4.0}=0.375`],
    ['(ii) Moles: water 500/18, glucose 600/180:', X`27.8\ \text{and}\ 3.33,\ \text{total }31.1`],
    ['', X`x_{H_2O}=\frac{27.8}{31.1}=0.89,\quad x_{glucose}=\frac{3.33}{31.1}=0.11`],
    ['(iii) Moles: water 800/18, acetone 120/58:', X`44.4\ \text{and}\ 2.07,\ \text{total }46.5`],
    ['', X`x_{H_2O}=\frac{44.4}{46.5}=0.955,\quad x_{acetone}=\frac{2.07}{46.5}=0.044`],
    ['Results:', X`(0.625,\ 0.375),\ (0.89,\ 0.11),\ (0.955,\ 0.044)`]]);
  put('c11chem-s551', X`V=3.0\ \text{cm}^3;\ \text{O}_2\ 4.64\times10^{-5}\ \text{g},\ \text{N}_2\ 3.5\times10^{-4}\ \text{g},\ \text{Cl}_2\ 2.3\times10^{-5}\ \text{g}`, 'The concentration of each gas in ppm and ppb.', [
    ['As in the book, ppm = (mass ÷ volume of the mixture) × 10⁶. O₂:', X`\frac{4.64\times10^{-5}}{3.0}\times10^6=15.46\ \text{ppm}`],
    ['N₂ and Cl₂:', X`\frac{3.5\times10^{-4}}{3.0}\times10^6=116.6\ \text{ppm},\quad \frac{2.3\times10^{-5}}{3.0}\times10^6=7.7\ \text{ppm}`],
    ['ppb uses 10⁹, so each ppm value × 1000:', X`\text{O}_2\ 1.55\times10^4,\ \text{N}_2\ 1.17\times10^5,\ \text{Cl}_2\ 7.7\times10^3\ \text{ppb}`],
    ['Results (ppm):', X`15.46,\quad 116.6,\quad 7.7`]]);
  put('c11chem-s553', X`w_2=6.4\ \text{g solute},\quad w_1=25.6\ \text{g benzene},\quad \Delta T_f=1.0^\circ\text{C},\quad K_f=5.12`, 'The molecular weight M₂ of the solute.', [
    ['Freezing-point depression:', X`\Delta T_f=K_f\frac{w_2\times1000}{M_2\times w_1}\Rightarrow M_2=\frac{K_f\,w_2\times1000}{\Delta T_f\,w_1}`],
    ['Substitute:', X`M_2=\frac{5.12\times6.4\times1000}{1.0\times25.6}=\frac{32768}{25.6}`],
    ['Result:', X`M_2=1280\ \text{g mol}^{-1}`]]);
  put('c11chem-s554', X`w_2=1.19\ \text{g I}_2,\quad w_1=35.0\ \text{g ether},\quad \Delta T_b=0.296^\circ\text{C},\quad K_b=2.22`, 'The molecular weight M₂ of iodine.', [
    ['Boiling-point elevation:', X`\Delta T_b=K_b\frac{w_2\times1000}{M_2\times w_1}\Rightarrow M_2=\frac{K_b\,w_2\times1000}{\Delta T_b\,w_1}`],
    ['Substitute:', X`M_2=\frac{2.22\times1.19\times1000}{0.296\times35.0}=\frac{2641.8}{10.36}=255`],
    ['Result (the book prints 254, the molar mass of I₂; the data give 255):', X`M_2\approx254\ \text{g mol}^{-1}`]], 'M.Wt of I₂ ≈ 254 g mol⁻¹ (the data give 255 g mol⁻¹)');

  // ---------------- Unit 11 Thermochemistry ----------------
  put('c11chem-s597', X`\text{(i) H}_2+\text{I}_2(s)\rightarrow2\text{HI},\ 51.8;\ \text{(ii) H}_2+\text{I}_2(g)\rightarrow2\text{HI},\ -10.5\ \text{kJ mol}^{-1}`, 'ΔH° for I₂(s) → I₂(g).', [
    ['Subtract (ii) from (i); H₂ and HI cancel:', X`\text{I}_2(s)\rightarrow\text{I}_2(g)`],
    ['Hess’s law:', X`\Delta H^\circ=51.8-(-10.5)=62.3\ \text{kJ mol}^{-1}`]]);
  put('c11chem-s598', X`\Delta H_1=-35.16,\ \Delta H_2=-72.41,\ \Delta H_3=-51.48\ \text{kJ mol}^{-1}`, 'The heat of formation of NH₄Cl(aq).', [
    ['Adding (i), (ii) and (iii) gives:', X`\text{NH}_3(g)+\text{HCl}(g)+aq\rightarrow\text{NH}_4\text{Cl}(aq)`],
    ['Hess’s law: add the enthalpies:', X`\Delta H=-35.16-72.41-51.48=-159.05\ \text{kJ mol}^{-1}`],
    ['Result (printed −159.08; rounding):', X`\Delta H\approx-159.08\ \text{kJ mol}^{-1}`]]);
  put('c11chem-s599', X`\Delta H_c=-1402.14,\ \Delta H_f(\text{CO}_2)=-393.50,\ \Delta H_f(\text{H}_2\text{O})=-285.81\ \text{kJ mol}^{-1}`, 'The heat of formation of ethanol.', [
    ['Combustion equation:', X`\text{C}_2\text{H}_5\text{OH}+3\text{O}_2\rightarrow2\text{CO}_2+3\text{H}_2\text{O}`],
    ['ΔH_c = Σ ΔH_f(products) − ΔH_f(ethanol):', X`-1402.14=[2(-393.50)+3(-285.81)]-\Delta H_f=-1644.43-\Delta H_f`],
    ['Solve:', X`\Delta H_f=-1644.43+1402.14=-242.29\ \text{kJ mol}^{-1}`],
    ['Result (printed −242.37; rounding):', X`\Delta H_f\approx-242.37\ \text{kJ mol}^{-1}`]]);
  put('c11chem-s600', X`A=0.01\ \text{m}^2,\quad h=0.01\ \text{m},\quad P=101325\ \text{Pa}`, 'The work done by the system.', [
    ['Change in volume:', X`\Delta V=Ah=0.01\times0.01=1.0\times10^{-4}\ \text{m}^3`],
    ['Work = pressure × change in volume:', X`W=P\Delta V=101325\times1.0\times10^{-4}=10.13\ \text{J}`],
    ['The book prints 101.3 J, which needs h = 0.1 m; with the printed data:', X`W=10.13\ \text{J}`]]);
  put('c11chem-s601', X`\Delta H_1=-393.5,\ \Delta H_2=-285.7,\ \Delta H_3=-1430.9\ \text{kJ mol}^{-1}`, 'ΔH° for 2C + 2H₂ → C₂H₄.', [
    ['Take 2 × (i) + 2 × (ii) and reverse (iii):', X`\Delta H=2\Delta H_1+2\Delta H_2-\Delta H_3`],
    ['Substitute:', X`\Delta H=2(-393.5)+2(-285.7)+1430.9=-787.0-571.4+1430.9`],
    ['', X`\Delta H=+72.5\ \text{kJ mol}^{-1}`],
    ['Result (printed 72.8; rounding of the data):', X`\Delta H\approx+72.8\ \text{kJ mol}^{-1}`]]);

  // ---------------- Unit 12 Electrochemistry ----------------
  put('c11chem-s638', X`W=25\ \text{g Cu},\quad t=50\ \text{min}=3000\ \text{s},\quad \text{Cu}=63.5,\quad F=96500\ \text{C}`, 'The current I.', [
    ['Equivalent mass of Cu²⁺:', X`e=\frac{63.5}{2}=31.75\ \text{g}`],
    ['Faraday’s law W = eIt/96500:', X`I=\frac{W\times96500}{e\times t}=\frac{25\times96500}{31.75\times3000}=\frac{2412500}{95250}`],
    ['Result (with valency 1 as printed, e = 63.5 gives 12.7 A):', X`I=25.3\ \text{A}`]]);
})();
