/* Class 11 Statistics (KPTBB): the worked examples inside the lessons, solved step by step in the board layout of Mathematics
 * (owner fix #53, 2026-11-04). The exercise questions were laid out by js/stat11_solutions_detail.js (fix #20); these lesson examples
 * still answered in one sentence, often cut short where the book printed a table ("Here A = 8"). Every value is worked again here
 * from the question's data; the variance divides by n as the book (and fix #20) does. Keyed by the solIds of js/stat_11_book.js.
 * Loaded after js/stat11_solutions_detail.js. */
(function () {
  'use strict';
  const SOL = window.CLS6_SOLUTIONS;
  if (!SOL) return;
  const X = String.raw;
  const put = (id, given, req, steps, answer) => {
    const old = SOL[id];
    if (!old || (old.steps || []).some(s => s && (s.m || s.h))) return;
    SOL[id] = Object.assign({}, old, {given: {en: '', m: given}, req, steps: steps.map(s => (s[1] ? {en: s[0], m: s[1]} : {en: s[0]})), answer: answer || old.answer});
  };

  // ---------------- Unit 1 summation and product notation ----------------
  put('c11stat-s26', X`x_i=3,\ 1,\ 7,\ 4`, 'Σ(x − 1) and Σ(x − 1)².', [
    ['Subtract 1 from each value:', X`x-1=2,\ 0,\ 6,\ 3`],
    ['Add them:', X`\sum(x-1)=2+0+6+3=11`],
    ['Square, then add:', X`\sum(x-1)^2=4+0+36+9=49`]], 'Σ(x − 1) = 11; Σ(x − 1)² = 49');
  put('c11stat-s27', X`x=2,\ 4,\ 6,\ 3`, 'Σx, Σx² and (Σx)².', [
    ['Sum of the values:', X`\sum x=2+4+6+3=15`],
    ['Sum of the squares:', X`\sum x^2=4+16+36+9=65`],
    ['Square of the sum (not the same as Σx²):', X`\left(\sum x\right)^2=15^2=225`]], 'Σx = 15, Σx² = 65, (Σx)² = 225');
  put('c11stat-s30', X`x_i=2,\ 3,\ 4`, 'Π xᵢ and Π xᵢ².', [
    ['Product of the values:', X`\prod_{i=1}^{3}x_i=2\times3\times4=24`],
    ['Product of the squares:', X`\prod_{i=1}^{3}x_i^2=4\times9\times16=576`]], 'Π xᵢ = 24; Π xᵢ² = 576');

  // ---------------- Unit 3 measures of central tendency ----------------
  put('c11stat-s103', X`x=4,\ 6,\ 0,\ 3,\ 2`, 'Σx/5.', [
    ['Add the values:', X`\sum x=4+6+0+3+2=15`],
    ['Divide by 5 (this is the mean):', X`\frac{\sum x}{5}=\frac{15}{5}=3`]], '3');
  put('c11stat-s105', X`x=10,\ 8,\ 4,\ 6,\ 12,\quad n=5`, 'The mean.', [
    ['Direct method:', X`\bar x=\frac{\sum x}{n}=\frac{10+8+4+6+12}{5}=\frac{40}{5}=8`]], 'x̄ = 8');
  put('c11stat-s106', X`x=10,\ 8,\ 4,\ 6,\ 12,\quad A=8`, 'The mean by the short-cut method.', [
    ['Deviations from A = 8:', X`D=x-A=2,\ 0,\ -4,\ -2,\ 4`],
    ['Their sum:', X`\sum D=2+0-4-2+4=0`],
    ['Short-cut formula:', X`\bar x=A+\frac{\sum D}{n}=8+\frac{0}{5}=8`]], 'x̄ = 8');
  put('c11stat-s107', X`x=12,\ 8,\ 6,\ 10,\ 4,\quad A=8,\quad h=2`, 'The mean by change of origin and scale.', [
    ['Coded values u = (x − A)/h:', X`u=2,\ 0,\ -1,\ 1,\ -2`],
    ['Their sum:', X`\sum u=0`],
    ['Formula:', X`\bar x=A+\frac{\sum u}{n}\times h=8+\frac{0}{5}\times2=8`]], 'x̄ = 8');
  put('c11stat-s108', X`x:12,14,16,18,20,22;\quad f:1,4,6,10,7,2;\quad A=18`, 'The arithmetic mean.', [
    ['Total frequency:', X`\sum f=1+4+6+10+7+2=30`],
    ['Deviations D = x − 18 and fD:', X`D=-6,-4,-2,0,2,4;\quad fD=-6,-16,-12,0,14,8`],
    ['Sum of fD:', X`\sum fD=-12`],
    ['Short-cut formula:', X`\bar x=A+\frac{\sum fD}{\sum f}=18-\frac{12}{30}=18-0.4=17.6`]], 'x̄ = 17.6');
  put('c11stat-s115', X`x:73,82,57,62,60\ (\%);\quad w:4,3,3,1,1`, 'The weighted mean.', [
    ['Weights × marks:', X`\sum wx=4(73)+3(82)+3(57)+1(62)+1(60)=292+246+171+62+60=831`],
    ['Sum of the weights:', X`\sum w=4+3+3+1+1=12`],
    ['Weighted mean:', X`\bar x_w=\frac{831}{12}=69.25\%`]], 'Weighted mean = 69.25 %');
  put('c11stat-s116', X`x=17,47,15,35,25,39,44,\quad n=7`, 'The median.', [
    ['Arrange in order:', X`15,\ 17,\ 25,\ 35,\ 39,\ 44,\ 47`],
    ['n is odd; the median is the (n + 1)/2 th value:', X`\frac{7+1}{2}=4\text{th value}`],
    ['Result:', X`\text{Median}=35\ \text{marks}`]], 'Median = 35 marks');
  put('c11stat-s117', X`x=8,12,10,14,11,15,\quad n=6`, 'The median.', [
    ['Arrange in order:', X`8,\ 10,\ 11,\ 12,\ 14,\ 15`],
    ['n is even: average the 3rd and 4th values:', X`\text{Median}=\frac{11+12}{2}`],
    ['Result:', X`\text{Median}=11.5`]], 'Median = 11.5');
  put('c11stat-s122', X`68,50,32,21,54,38,59,66,44;\quad n=9`, 'Q₃, D₇ and P₂₀.', [
    ['Arrange in order:', X`21,\ 32,\ 38,\ 44,\ 50,\ 54,\ 59,\ 66,\ 68`],
    ['Q₃ is the 3(n+1)/4 = 7.5th value, halfway between the 7th and 8th:', X`Q_3=59+0.5(66-59)=62.5`],
    ['D₇ is the 7(n+1)/10 = 7th value:', X`D_7=59`],
    ['P₂₀ is the 20(n+1)/100 = 2nd value:', X`P_{20}=32`],
    ['Results:', X`Q_3=62.5,\quad D_7=59,\quad P_{20}=32`]], 'Q₃ = 62.5, D₇ = 59, P₂₀ = 32');
  put('c11stat-s126', X`77,82,74,81,79,84,74,78`, 'The mode.', [
    ['Count each value: 74 occurs twice, every other value once:', X`\text{Mode}=74\ \text{mph}`]], 'Mode = 74 miles per hour');
  put('c11stat-s127', X`18,28,23,36,12,23,47,32,8,12,26,31`, 'The mode.', [
    ['12 and 23 each occur twice, the rest once, so there are two modes:', X`\text{Modes}=12\ \text{and}\ 23\ \text{minutes}`]], 'Two modes: 12 and 23 minutes');
  put('c11stat-s128', X`27,19,22,21,29,19,25,21,30,22`, 'The mode.', [
    ['19, 21 and 22 each occur twice, the rest once:', X`\text{Modes}=19,\ 21,\ 22`]], 'Three modes: 19, 21 and 22');
  put('c11stat-s130', X`60,10,90,40,30`, 'The mode.', [
    ['Every value occurs only once, so no value is the most frequent:', X`\text{No mode}`]], 'No mode (each value occurs once)');
  put('c11stat-s134', X`x=50,51,52,53,54,\quad n=5`, 'The geometric mean.', [
    ['Logarithms:', X`\log x=1.6990,\ 1.7076,\ 1.7160,\ 1.7243,\ 1.7324`],
    ['Their sum and mean:', X`\sum\log x=8.5792,\quad \frac{8.5792}{5}=1.7158`],
    ['G.M. = antilog of the mean log:', X`G.M=\text{antilog}(1.7158)=51.98`]], 'G.M = 51.98');

  // ---------------- Unit 4 measures of dispersion ----------------
  put('c11stat-s193', X`84,73,55,15,85,41,20,24,36,35,40,53`, 'The range and the coefficient of range.', [
    ['Largest and smallest values:', X`x_L=85,\quad x_S=15`],
    ['Range:', X`R=x_L-x_S=85-15=70`],
    ['Coefficient of range:', X`\frac{x_L-x_S}{x_L+x_S}=\frac{70}{100}=0.7`]], 'Range = 70; coefficient of range = 0.7');
  put('c11stat-s194', X`21,40,38,32,29,28,25,18,17,29,20\quad(n=11;\ \text{“348” is a misprint of 38})`, 'The quartile deviation and its coefficient.', [
    ['Arrange in order:', X`17,18,20,20,21,25,28,29,32,38,40`],
    ['Q₁ is the (n+1)/4 = 3rd value, Q₃ the 3(n+1)/4 = 9th:', X`Q_1=20,\quad Q_3=32`],
    ['Quartile deviation:', X`Q.D=\frac{Q_3-Q_1}{2}=\frac{32-20}{2}=6`],
    ['Coefficient of Q.D.:', X`\frac{Q_3-Q_1}{Q_3+Q_1}=\frac{12}{52}=0.23`]], 'Q.D = 6; coefficient of Q.D = 0.23');
  put('c11stat-s195', X`2,6,9,12,8,13,5,6,23,16,\quad n=10`, 'The mean deviation from the mean and from the median, and their coefficients.', [
    ['Mean:', X`\bar x=\frac{100}{10}=10`],
    ['(i) |x − 10| = 8, 4, 1, 2, 2, 3, 5, 4, 13, 6:', X`M.D=\frac{48}{10}=4.8,\quad \text{coefficient}=\frac{4.8}{10}=0.48`],
    ['Median of 2, 5, 6, 6, 8, 9, 12, 13, 16, 23:', X`\text{Median}=\frac{8+9}{2}=8.5`],
    ['(ii) Σ|x − 8.5| = 46:', X`M.D=\frac{46}{10}=4.6,\quad \text{coefficient}=\frac{4.6}{8.5}=0.54`]], 'M.D from mean 4.8 (coefficient 0.48); from median 4.6 (coefficient 0.54)');
  put('c11stat-s198', X`x=1,9,5,8,7\ \text{(population)},\quad N=5`, 'The variance and standard deviation.', [
    ['Mean:', X`\mu=\frac{30}{5}=6`],
    ['Squared deviations (−5, 3, −1, 2, 1):', X`\sum(x-\mu)^2=25+9+1+4+1=40`],
    ['Variance:', X`\sigma^2=\frac{40}{5}=8`],
    ['Standard deviation:', X`\sigma=\sqrt8=2.83`]], 'σ² = 8; σ = 2.83');
  put('c11stat-s199', X`x=2,4,6,8,10,\quad n=5,\quad a=6,\ h=2`, 'The variance and standard deviation.', [
    ['Coded values u = (x − 6)/2:', X`u=-2,-1,0,1,2;\quad \sum u=0,\quad \sum u^2=10`],
    ['Variance of u (divisor n, as in the book):', X`S_u^2=\frac{\sum u^2}{n}-\left(\frac{\sum u}{n}\right)^2=\frac{10}{5}-0=2`],
    ['Change of scale multiplies the variance by h²:', X`S^2=h^2S_u^2=4\times2=8`],
    ['Standard deviation (with the divisor n − 1 the variance would be 10):', X`S=\sqrt8=2.83`]], 'S² = 8; S = 2.83');
  put('c11stat-s205', X`x=1,1,0,2,2,3,1,0,1,3,\quad n=10`, 'The first four moments about zero and about the mean.', [
    ['Sums of the powers:', X`\sum x=14,\ \sum x^2=30,\ \sum x^3=74,\ \sum x^4=198`],
    ['(i) Moments about zero:', X`m_1'=1.4,\ m_2'=3.0,\ m_3'=7.4,\ m_4'=19.8`],
    ['(ii) Mean moments: m₁ = 0 and m₂ = m₂′ − m₁′²:', X`m_2=3.0-1.96=1.04`],
    ['m₃ = m₃′ − 3m₁′m₂′ + 2m₁′³:', X`m_3=7.4-12.6+5.488=0.288`],
    ['m₄ = m₄′ − 4m₁′m₃′ + 6m₁′²m₂′ − 3m₁′⁴:', X`m_4=19.8-41.44+35.28-11.525=2.115`]], 'Raw: 1.4, 3.0, 7.4, 19.8; mean moments: 0, 1.04, 0.288, 2.115');
  put('c11stat-s208', X`x=1,1,0,2,2,3,1,0,1,3,\quad n=10`, 'The first four moments about the mean.', [
    ['Raw moments from Σx = 14, Σx² = 30, Σx³ = 74, Σx⁴ = 198:', X`m_1'=1.4,\ m_2'=3.0,\ m_3'=7.4,\ m_4'=19.8`],
    ['m₁ and m₂:', X`m_1=0,\quad m_2=3.0-1.4^2=1.04`],
    ['m₃:', X`m_3=7.4-3(1.4)(3.0)+2(1.4)^3=0.288`],
    ['m₄:', X`m_4=19.8-4(1.4)(7.4)+6(1.4)^2(3.0)-3(1.4)^4=2.115`]], 'm₁ = 0, m₂ = 1.04, m₃ = 0.288, m₄ = 2.115');
  put('c11stat-s212', X`x=1,9,5,8,7`, 'The coefficient of skewness by Karl Pearson and by Bowley.', [
    ['Mean, median and S.D. (σ² = 8 as worked before):', X`\bar x=6,\quad \text{Median}=7,\quad \sigma=2.83`],
    ['(i) Karl Pearson (there is no mode, so the median form):', X`Sk=\frac{3(\bar x-\text{Median})}{\sigma}=\frac{3(6-7)}{2.83}=-1.06`],
    ['Quartiles of 1, 5, 7, 8, 9 (1.5th and 4.5th values):', X`Q_1=1+0.5(4)=3,\quad Q_3=8+0.5(1)=8.5`],
    ['(ii) Bowley:', X`Sk_B=\frac{Q_3+Q_1-2\,\text{Median}}{Q_3-Q_1}=\frac{8.5+3-14}{5.5}=-0.45`],
    ['Both are negative:', X`\text{negatively skewed}`]], 'Pearson −1.06, Bowley −0.45: negative skewness');
  put('c11stat-s215', X`m_1'=0.3,\ m_2'=74,\ m_3'=45,\ m_4'=121.25\ \text{about }17.5`, 'Whether the distribution is lepto-, platy- or meso-kurtic.', [
    ['Second moment about the mean:', X`m_2=m_2'-m_1'^2=74-0.09=73.91`],
    ['Fourth moment about the mean:', X`m_4=m_4'-4m_1'm_3'+6m_1'^2m_2'-3m_1'^4=121.25-54+39.96-0.02=107.19`],
    ['Kurtosis:', X`\beta_2=\frac{m_4}{m_2^2}=\frac{107.19}{73.91^2}=0.02<3`],
    ['β₂ < 3:', X`\text{platy-kurtic}`]], 'β₂ < 3: the distribution is platy-kurtic');

  // ---------------- Unit 6 correlation ----------------
  put('c11stat-s339', X`b_{yx}=0.27,\quad b_{xy}=0.6`, 'The correlation coefficient r.', [
    ['r is the geometric mean of the two regression coefficients (same sign as them):', X`r=\sqrt{b_{yx}\,b_{xy}}=\sqrt{0.27\times0.6}=\sqrt{0.162}`],
    ['Result:', X`r=0.40\ \text{(positive correlation)}`]], 'r = 0.40 (positive correlation)');
})();
