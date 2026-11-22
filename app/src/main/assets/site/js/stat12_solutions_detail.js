/* Class 12 Statistics (KPTBB): step-by-step answers in the board layout of Class 12 Maths (owner fix #20, 2026-11-03: "the statistical
 * answer should have also solutions like mathematics step by step, if there is a logic or mathematical things used in a question").
 *
 * One entry per page-book question number (CLS12_BOOKS.stat, "2.18"): {steps, answer}, or {parts: {i: {steps, answer}, ...}} for a
 * question the book prints with parts (the key is the part's number without brackets or dots: "(iv)" -> "iv", "(b)" -> "b").
 * A step is {h: step title, en: words, m: maths line(s) in KaTeX, r: the step's boxed result}, the same as js/math12_solutions_detail.js,
 * shown by js/sb_solve.js and played row by row by js/vr_auto.js. An objective part (MCQ, blank) gives only its working: its answer
 * stays the one js/stat12_pagebook_answers.js attached, so the A-D card still knows the right choice.
 * Every value was worked again from the question as the page book prints it; where the book's printed key differs it says so.
 * Loaded after js/stat12_pagebook_answers.js; replaces the short bank steps of the questions written here. */
(function () {
  'use strict';
  // On lazy.html the page book is a lazy file (statistics_12_book_data.js): run when it runs, after js/stat12_pagebook_answers.js (which
  // registered first), not while the page starts. Without SBLazy: at once, as before.
  const attach = function () {
  const PB = window.CLS12_BOOKS && window.CLS12_BOOKS.stat;
  if (!PB || !PB.units) return;
  const SOL = window.CLS6_SOLUTIONS = window.CLS6_SOLUTIONS || {};
  const X = String.raw;
  const Gv = (en, m) => ({h: 'Given', en, m});
  const Rq = en => ({h: 'Required', en});
  const St = (h, en, m, r) => (r ? {h, en, m, r} : {h, en, m});
  const D = {};

  // ---------------- Unit 1: Probability ----------------
  D['1.1'] = {parts: {
    iv: {steps: [St('Count the sample points', 'Each roll has 6 outcomes; four rolls multiply (basic counting rule):', X`n(S)=6\times6\times6\times6=6^{4}=1296`, X`1296\Rightarrow\text{True}`)]},
    viii: {steps: [St('Count the red cards', 'A pack has 26 red cards (hearts and diamonds) out of 52:', X`P(\text{red})=\frac{26}{52}=\frac12`, X`\text{True}`)]}}};
  D['1.2'] = {parts: {
    x: {steps: [St('Favourable outcomes', 'Two dice give 6 × 6 = 36 outcomes; a total of 7 comes from', X`(1,6),(2,5),(3,4),(4,3),(5,2),(6,1)\Rightarrow 6`),
      St('Probability', '', X`P(\text{sum}=7)=\frac{6}{36}=\frac16`, X`\frac{6}{36}`)]}}};
  D['1.3'] = {parts: {
    vi: {steps: [St('Sample space', 'Three tosses give 2³ = 8 outcomes; "at most one head" means 0 or 1 head:', X`\{TTT\},\ \{HTT,THT,TTH\}\Rightarrow 1+3=4`),
      St('Probability', '', X`P(\text{at most one head})=\frac48=\frac12`, X`\text{(c) }\tfrac12`)]},
    vii: {steps: [St('Even sums', 'A sum is even when both dice are even (3 × 3 = 9) or both odd (3 × 3 = 9):', X`9+9=18\ \text{of}\ 36`),
      St('Probability', '', X`P(\text{even sum})=\frac{18}{36}=\frac12`, X`\text{(d) }\tfrac12`)]},
    viii: {steps: [St('Complement rule', '', X`P(\text{not six})=1-P(\text{six})=1-\frac16=\frac56`, X`\text{(b) }\tfrac56`)]},
    x: {steps: [St('Basic counting rule', 'A die has 6 outcomes and a coin 2; together:', X`6\times2=12`, X`\text{(b) }12`)]}}};
  D['1.5'] = {steps: [Gv('The formulas:', X`{}^{n}P_{r}=\frac{n!}{(n-r)!},\qquad {}^{n}C_{r}=\frac{n!}{r!\,(n-r)!}`), Rq('The five values.'),
    St('(i) ⁸P₇', '', [X`{}^{8}P_{7}=\frac{8!}{(8-7)!}=\frac{8!}{1!}`, X`=8\times7\times6\times5\times4\times3\times2=40320`], X`{}^{8}P_{7}=40320`),
    St('(ii) ²⁵P₅', 'Keep only the first five factors of 25!:', [X`{}^{25}P_{5}=\frac{25!}{20!}=25\times24\times23\times22\times21`, X`=6375600`], X`{}^{25}P_{5}=6375600`),
    St('(iii) ²⁴C₄', '', [X`{}^{24}C_{4}=\frac{24\times23\times22\times21}{4\times3\times2\times1}=\frac{255024}{24}`, X`=10626`], X`{}^{24}C_{4}=10626`),
    St('(iv) ¹⁹C₄', '', [X`{}^{19}C_{4}=\frac{19\times18\times17\times16}{4\times3\times2\times1}=\frac{93024}{24}`, X`=3876`], X`{}^{19}C_{4}=3876`),
    St('(v) ²⁰C₁₁', 'Use ⁿCᵣ = ⁿCₙ₋ᵣ, so ²⁰C₁₁ = ²⁰C₉:', [X`{}^{20}C_{9}=\frac{20\times19\times18\times17\times16\times15\times14\times13\times12}{9!}`, X`=\frac{60949324800}{362880}=167960`], X`{}^{20}C_{11}=167960`)],
    answer: '(i) 40320 (ii) 6375600 (iii) 10626 (iv) 3876 (v) 167960'};
  D['1.6'] = {steps: [Gv('Four letters, 2 chosen at a time:', X`n=4,\quad r=2`), Rq('(i) all permutations (ii) all combinations.'),
    St('(i) Permutations: order counts', 'AB and BA are different:', [X`{}^{4}P_{2}=\frac{4!}{2!}=4\times3=12`, X`AB,BA,AC,CA,AD,DA,BC,CB,BD,DB,CD,DC`], X`12\ \text{permutations}`),
    St('(ii) Combinations: order does not count', 'AB and BA are the same selection:', [X`{}^{4}C_{2}=\frac{4!}{2!\,2!}=\frac{12}{2}=6`, X`AB,AC,AD,BC,BD,CD`], X`6\ \text{combinations}`)],
    answer: '(i) 12 permutations (ii) 6 combinations'};
  D['1.7'] = {steps: [Gv('TRIANGLE has 8 letters, all different:', X`n=8`), Rq('All arrangements, and those that begin with T and end with E.'),
    St('Step 1: All arrangements', '8 different letters in 8 places:', X`8!=8\times7\times6\times5\times4\times3\times2\times1=40320`, X`40320`),
    St('Step 2: Begin with T and end with E', 'T and E are fixed; the other 6 letters fill the 6 middle places:', X`6!=720`, X`720`)],
    answer: '40320; 720 begin with T and end with E'};
  D['1.8'] = {steps: [Gv('5 people, 3 seats (order of seating counts):', X`n=5,\quad r=3`), Rq('The number of seatings.'),
    St('Permutations', '', [X`{}^{5}P_{3}=\frac{5!}{(5-3)!}=\frac{120}{2}`, X`=5\times4\times3=60`], X`60\ \text{ways}`)], answer: '60 ways'};
  const word = (w, n, rep, den, val, calc) => ({steps: [Gv(w + ': count the letters and the repeated ones:', [X`n=${n}`, rep]),
    Rq('The number of different arrangements.'),
    St('Permutations with repeated letters', 'Divide n! by the factorial of each repeat:', [X`\frac{n!}{n_1!\,n_2!\cdots}=\frac{${n}!}{${den}}`, calc], X`${val}`)], answer: val.replace(/\\,/g, ',')});
  D['1.9'] = {parts: {
    i: word('MATHEMATICS', 11, X`M=2,\ A=2,\ T=2`, X`2!\,2!\,2!`, X`4989600`, X`=\frac{39916800}{8}=4989600`),
    ii: word('MISSISSIPPIANS', 14, X`I=4,\ S=5,\ P=2`, X`4!\,5!\,2!`, X`15135120`, X`=\frac{87178291200}{5760}=15135120`),
    iii: word('INTERMEDIATE', 12, X`I=2,\ T=2,\ E=3`, X`2!\,2!\,3!`, X`19958400`, X`=\frac{479001600}{24}=19958400`),
    iv: word('EXAMINATION', 11, X`A=2,\ I=2,\ N=2`, X`2!\,2!\,2!`, X`4989600`, X`=\frac{39916800}{8}=4989600`),
    v: word('ABBOTTABAD', 10, X`A=3,\ B=3,\ T=2`, X`3!\,3!\,2!`, X`50400`, X`=\frac{3628800}{72}=50400`)}};
  D['1.10'] = {steps: [Gv('12 books, choose 5, one particular book always in:', X`n=12,\quad r=5`), Rq('The number of selections.'),
    St('Step 1: Put the special book in', 'It takes one of the 5 places; 4 more are chosen from the other 11 books:', X`{}^{11}C_{4}`),
    St('Step 2: Work it out', '', X`{}^{11}C_{4}=\frac{11\times10\times9\times8}{4\times3\times2\times1}=\frac{7920}{24}=330`, X`330\ \text{ways}`)], answer: '330 ways'};
  D['1.15'] = {steps: [Gv('One roll of a fair die:', X`S=\{1,2,3,4,5,6\},\ n(S)=6`), Rq('P(an even number).'),
    St('Favourable outcomes', '', X`A=\{2,4,6\},\ n(A)=3`),
    St('Classical probability', '', X`P(A)=\frac{n(A)}{n(S)}=\frac36=0.5`, X`P(\text{even})=0.5`)], answer: '0.50'};
  D['1.16'] = {steps: [Gv('A pair of fair dice:', X`n(S)=6\times6=36`), Rq('P(sum = 8).'),
    St('Favourable outcomes', '', X`A=\{(2,6),(3,5),(4,4),(5,3),(6,2)\},\ n(A)=5`),
    St('Probability', '', X`P(A)=\frac{5}{36}`, X`P(\text{sum}=8)=\frac{5}{36}`)], answer: '5/36'};
  D['1.17'] = {steps: [Gv('A fair coin tossed three times:', X`S=\{HHH,HHT,HTH,THH,HTT,THT,TTH,TTT\},\ n(S)=8`), Rq('(i) no head (ii) exactly two heads (iii) at least one head.'),
    St('(i) No head', 'Only TTT:', X`P=\frac18`, X`\frac18`),
    St('(ii) Exactly two heads', 'HHT, HTH, THH:', X`P=\frac38`, X`\frac38`),
    St('(iii) At least one head', 'Complement of "no head":', X`P=1-\frac18=\frac78`, X`\frac78`)], answer: '(i) 1/8 (ii) 3/8 (iii) 7/8'};
  D['1.18'] = {steps: [Gv('2 cards from 52; the pack has 4 kings:', X`n(S)={}^{52}C_{2}=\frac{52\times51}{2}=1326`), Rq('P(both are kings).'),
    St('Step 1: Favourable selections', '', X`n(A)={}^{4}C_{2}=\frac{4\times3}{2}=6`),
    St('Step 2: Probability', '', X`P(A)=\frac{6}{1326}=\frac{1}{221}\approx0.0045`, X`P(\text{two kings})\approx0.0045`)], answer: '1/221 ≈ 0.0045'};
  D['1.19'] = {steps: [Gv('One card from a deck:', X`n(S)=52`), Rq('P(club), P(black card), P(ace).'),
    St('(i) A club', '13 clubs:', X`P=\frac{13}{52}=\frac14`, X`\frac{13}{52}`),
    St('(ii) A black card', '13 clubs + 13 spades:', X`P=\frac{26}{52}=\frac12`, X`\frac{26}{52}`),
    St('(iii) An ace', '4 aces:', X`P=\frac{4}{52}=\frac{1}{13}`, X`\frac{4}{52}`)], answer: '(i) 13/52 (ii) 26/52 (iii) 4/52'};
  D['1.20'] = {steps: [Gv('10 eggs: 8 good, 2 bad; 4 chosen:', X`n(S)={}^{10}C_{4}=\frac{10\times9\times8\times7}{24}=210`), Rq('(i) P(all good) (ii) P(2 bad).'),
    St('(i) All 4 good', 'All four come from the 8 good eggs:', [X`n(A)={}^{8}C_{4}=70`, X`P(A)=\frac{70}{210}=\frac13`], X`\frac13`),
    St('(ii) 2 bad (and so 2 good)', '', [X`n(B)={}^{2}C_{2}\times{}^{8}C_{2}=1\times28=28`, X`P(B)=\frac{28}{210}\approx0.133`], X`0.133`)], answer: '(i) 1/3 (ii) 0.133'};
  D['1.21'] = {parts: {b: {steps: [Gv('Abid and Ali work independently:', X`P(A)=0.6,\quad P(B)=0.8`), Rq('P(Abid or Ali solves).'),
    St('Step 1: Both solve', 'Independent events multiply:', X`P(A\cap B)=0.6\times0.8=0.48`),
    St('Step 2: Addition law (not mutually exclusive)', '', X`P(A\cup B)=P(A)+P(B)-P(A\cap B)=0.6+0.8-0.48=0.92`, X`P(A\cup B)=0.92`)], answer: '0.92'}}};
  D['1.22'] = {steps: [Gv('A pair of fair dice:', X`n(S)=36`), Rq('P(sum 7 or 11).'),
    St('Step 1: Sum 7', '', X`(1,6),(2,5),(3,4),(4,3),(5,2),(6,1)\Rightarrow 6`),
    St('Step 2: Sum 11', '', X`(5,6),(6,5)\Rightarrow 2`),
    St('Step 3: Mutually exclusive, so add', '', X`P=\frac{6}{36}+\frac{2}{36}=\frac{8}{36}=\frac29`, X`\frac{8}{36}`)], answer: '8/36 = 2/9'};
  D['1.24'] = {steps: [Gv('Two fair coins, independent:', X`P(H_1)=\tfrac12,\quad P(T_2)=\tfrac12`), Rq('P(head on the first and tail on the second).'),
    St('Multiplication law', '', X`P(H_1\cap T_2)=\frac12\times\frac12=\frac14`, X`\frac14`)], answer: '1/4'};
  D['1.25'] = {steps: [Gv('A deck of 52 cards with 4 queens, two draws:', X`P(Q_1)=\frac{4}{52}`), Rq('P(both queens) (i) with replacement (ii) without.'),
    St('(i) First card replaced', 'The draws are independent:', X`P=\frac{4}{52}\times\frac{4}{52}=\frac{16}{2704}=\frac{1}{169}\approx0.0059`, X`0.0059`),
    St('(ii) Not replaced', '51 cards and 3 queens are left for the second draw:', X`P=\frac{4}{52}\times\frac{3}{51}=\frac{12}{2652}=\frac{1}{221}\approx0.0045`, X`0.0045`)], answer: '(i) 0.0059 (ii) 0.0045'};
  D['1.26'] = {parts: {b: {steps: [Gv('Two dice: A = sum is 7, B = sum is odd:', X`n(S)=36`), Rq('P(A/B).'),
    St('Step 1: P(B)', 'An odd sum needs one even and one odd die: 3 × 3 + 3 × 3 = 18 outcomes:', X`P(B)=\frac{18}{36}`),
    St('Step 2: P(A ∩ B)', 'A sum of 7 is always odd, so A ∩ B = A (6 outcomes):', X`P(A\cap B)=\frac{6}{36}`),
    St('Step 3: Conditional probability', '', X`P(A/B)=\frac{P(A\cap B)}{P(B)}=\frac{6/36}{18/36}=\frac{6}{18}=\frac13`, X`P(A/B)=\frac13`)], answer: '1/3'}}};
  D['1.27'] = {steps: [Gv('Independent events:', X`P(A)=0.6,\quad P(B)=0.2`), Rq('(i) P(A and B) (ii) P(A/B) (iii) P(A or B).'),
    St('(i) Multiplication law', '', X`P(A\cap B)=P(A)P(B)=0.6\times0.2=0.12`, X`0.12`),
    St('(ii) Conditional probability', 'For independent events B does not change the chance of A:', X`P(A/B)=\frac{P(A\cap B)}{P(B)}=\frac{0.12}{0.2}=0.6`, X`0.6`),
    St('(iii) Addition law', '', X`P(A\cup B)=0.6+0.2-0.12=0.68`, X`0.68`)], answer: '(i) 0.12 (ii) 0.6 (iii) 0.68'};
  D['1.28'] = {steps: [Gv('Chances of solving (independent):', X`P(A)=\tfrac12,\ P(B)=\tfrac13,\ P(C)=\tfrac14`), Rq('P(the problem is solved).'),
    St('Step 1: Nobody solves it', 'Multiply the chances of failing:', X`P(\bar A\bar B\bar C)=\frac12\times\frac23\times\frac34=\frac{6}{24}=\frac14`),
    St('Step 2: Solved by at least one', 'Complement:', X`P=1-\frac14=\frac34`, X`\frac34`)], answer: '3/4'};
  D['1.29'] = {parts: {
    i: {steps: [Gv('Chances of selection (independent):', X`P(A)=\tfrac16,\ P(B)=\tfrac15,\ P(C)=\tfrac17`), Rq('P(all three are selected).'),
      St('Multiplication law', '', X`P(A\cap B\cap C)=\frac16\times\frac15\times\frac17=\frac{1}{210}`, X`\frac{1}{210}`)], answer: '1/210'},
    ii: {steps: [Gv('From part (i):', X`P(A\cap B\cap C)=\frac{1}{210}`), Rq('P(A, B and C are not all selected), as in the book’s key.'),
      St('Complement of "all three selected"', '', X`P=1-\frac{1}{210}=\frac{209}{210}`, X`\frac{209}{210}`),
      St('Note', 'If the question means that none of the three is selected:', X`\frac56\times\frac45\times\frac67=\frac{120}{210}=\frac47`)], answer: '209/210 (none selected: 4/7)'}}};
  D['1.30'] = {steps: [Gv('Two coins:', X`S=\{HH,HT,TH,TT\},\ n(S)=4`), Rq('Probability and odds of (a) exactly one head (b) two tails.'),
    St('(a) Exactly one head', 'HT, TH; odds = favourable : unfavourable:', [X`p=\frac24=\frac12`, X`\text{odds}=2:2=1:1`], X`p=\tfrac12,\ \text{odds }1:1`),
    St('(b) Tail on both coins', 'Only TT:', [X`p=\frac14`, X`\text{odds}=1:3`], X`p=\tfrac14,\ \text{odds }1:3`)], answer: '(a) p = 1/2, odds 1 : 1 (b) p = 1/4, odds 1 : 3'};

  // ---------------- Unit 2: Random variables and probability distributions ----------------
  // mean, variance and S.D of a discrete table: rows of [x, p] as strings
  const disc = (v, rows, ex2, mean, ex2v, varc, varv, sdv) => [
    St('Step 1: Mean', 'Multiply each value by its probability and add:', [X`E(${v})=\sum ${v.toLowerCase()}\,p(${v.toLowerCase()})=` + rows.map(r => '(' + r[0] + ')(' + r[1] + ')').join('+'), X`=${mean}`], X`E(${v})=${mean}`),
    St('Step 2: E(' + v + '²)', 'Square each value, multiply by its probability and add:', [X`E(${v}^{2})=` + rows.map(r => '(' + r[0] + ')^{2}(' + r[1] + ')').join('+'), X`=${ex2v}`]),
    St('Step 3: Variance', 'V = E(' + v + '²) − [E(' + v + ')]²:', X`V(${v})=${ex2v}-(${mean})^{2}=${varc}`, X`V(${v})=${varv}`),
    St('Step 4: Standard deviation', 'The square root of the variance:', X`S.D=\sqrt{${varv}}=${sdv}`, X`S.D=${sdv}`)];
  D['2.2'] = {parts: {
    iii: {steps: [St('Add the two probabilities', 'X = 2 and X = 3 cannot happen together:', X`P(X=2)+P(X=3)=\frac{2}{21}+\frac{3}{21}=\frac{5}{21}`, X`\frac{5}{21}`)]},
    vii: {steps: [St('Total probability', 'The joint probabilities over every pair (xᵢ, yⱼ) cover the whole sample space:', X`\sum_i\sum_j p(x_i,y_j)=1`, X`1`)], answer: 'one (1)'},
    x: {steps: [St('Variance', '', X`V(X)=E(X^{2})-[E(X)]^{2}=\frac89-\frac49=\frac49`),
      St('Standard deviation', '', X`S.D(X)=\sqrt{\frac49}=\frac23`, X`\frac23`)], answer: '2/3'}}};
  D['2.3'] = {parts: {
    iii: {steps: [St('Total area is 1', '', X`\int_0^1 kx\,dx=k\left[\frac{x^{2}}{2}\right]_0^1=\frac k2=1\Rightarrow k=2`, X`\text{(b) }2`)]},
    iv: {steps: [St('V(aX + b) = a²V(X)', 'Adding a constant does not change the spread:', X`V(2X+5)=2^{2}V(X)=4\times2=8`, X`\text{(c) }8`)]},
    v: {steps: [St('E(aX + b) = aE(X) + b', '', X`E(3X+10)=3(4)+10=22`, X`\text{(d) }22`)]},
    vi: {steps: [St('Variance', '', X`V(X)=\frac89-\left(\frac23\right)^{2}=\frac89-\frac49=\frac49`),
      St('Standard deviation', '', X`S.D=\sqrt{\frac49}=\frac23`, X`\text{(c) }\tfrac23`)], answer: 'c) $\\dfrac{2}{3}$'}}};
  D['2.8'] = {steps: [Gv('Two balanced coins; X = number of heads:', X`S=\{HH,HT,TH,TT\}`), Rq('The probability distribution of X.'),
    St('Step 1: Value of X for each outcome', '', X`TT\to0,\quad HT,TH\to1,\quad HH\to2`),
    St('Step 2: Table', 'Each outcome has probability 1/4:', [X`\begin{array}{c|ccc}x&0&1&2\\\hline p(x)&\tfrac14&\tfrac24&\tfrac14\end{array}`, X`\sum p(x)=\tfrac14+\tfrac24+\tfrac14=1`], X`p(0)=\tfrac14,\ p(1)=\tfrac12,\ p(2)=\tfrac14`)],
    answer: 'X: 0, 1, 2 with P: 1/4, 2/4, 1/4'};
  D['2.9'] = {steps: [Gv('Three children, B or G equally likely; X = number of girls:', X`n(S)=2^{3}=8`), Rq('The probability distribution of X.'),
    St('Step 1: Count the girls in each outcome', '', X`BBB\to0;\ BBG,BGB,GBB\to1;\ BGG,GBG,GGB\to2;\ GGG\to3`),
    St('Step 2: Table', '', [X`\begin{array}{c|cccc}x&0&1&2&3\\\hline p(x)&\tfrac18&\tfrac38&\tfrac38&\tfrac18\end{array}`, X`\sum p(x)=\frac{1+3+3+1}{8}=1`], X`\tfrac18,\ \tfrac38,\ \tfrac38,\ \tfrac18`)],
    answer: 'X: 0, 1, 2, 3 with P: 1/8, 3/8, 3/8, 1/8'};
  D['2.10'] = {steps: [Gv('The distribution:', X`\begin{array}{c|cccc}x&4&6&7&10\\\hline p(x)&0.2&0.4&c&0.1\end{array}`), Rq('(i) c (ii) P(X < 7) (iii) P(X ≥ 6).'),
    St('(i) The probabilities add to 1', '', [X`0.2+0.4+c+0.1=1`, X`c=1-0.7=0.3`], X`c=0.3`),
    St('(ii) P(X < 7)', 'Values 4 and 6:', X`P(X<7)=0.2+0.4=0.6`, X`0.6`),
    St('(iii) P(X ≥ 6)', 'Values 6, 7 and 10:', X`P(X\ge6)=0.4+0.3+0.1=0.8`, X`0.8`)], answer: '(i) 0.3 (ii) 0.6 (iii) 0.8'};
  D['2.11'] = {steps: [Gv('Three tosses; X = heads − tails:', X`n(S)=8`), Rq('The probability distribution of X.'),
    St('Step 1: X for each number of heads', 'With h heads there are 3 − h tails, so X = h − (3 − h) = 2h − 3:', X`h=0,1,2,3\Rightarrow X=-3,-1,1,3`),
    St('Step 2: Probabilities', 'The number of outcomes with h heads is ³Cₕ = 1, 3, 3, 1:', X`\begin{array}{c|cccc}x&-3&-1&1&3\\\hline p(x)&\tfrac18&\tfrac38&\tfrac38&\tfrac18\end{array}`, X`\sum p(x)=1`)],
    answer: 'X: −3, −1, 1, 3 with P: 1/8, 3/8, 3/8, 1/8'};
  D['2.12'] = {steps: [Gv('Two fair dice; X = difference of dots (larger − smaller):', X`n(S)=36`), Rq('The probability distribution of X.'),
    St('Step 1: Count each difference', 'Difference d ≠ 0 comes from (a, a + d) and (a + d, a), a = 1 … 6 − d:', [X`d=0:6,\ d=1:10,\ d=2:8,\ d=3:6,\ d=4:4,\ d=5:2`, X`6+10+8+6+4+2=36`]),
    St('Step 2: Table', '', X`\begin{array}{c|cccccc}x&0&1&2&3&4&5\\\hline p(x)&\tfrac{6}{36}&\tfrac{10}{36}&\tfrac{8}{36}&\tfrac{6}{36}&\tfrac{4}{36}&\tfrac{2}{36}\end{array}`, X`\sum p(x)=\tfrac{36}{36}=1`)],
    answer: 'X: 0, 1, 2, 3, 4, 5 with P: 6/36, 10/36, 8/36, 6/36, 4/36, 2/36'};
  D['2.13'] = {steps: [Gv('The table:', X`p(x)=0.1,\ 0.3,\ 0.4,\ 0.3,\ 0.1`), Rq('Is it a probability distribution?'),
    St('Check 1: no negative probability', 'All five are between 0 and 1.'),
    St('Check 2: the total must be 1', '', X`\sum p(x)=0.1+0.3+0.4+0.3+0.1=1.2\neq1`, X`\text{Not a probability distribution}`)],
    answer: 'No, because the sum of the probabilities is 1.2, not 1'};
  D['2.14'] = {steps: [Gv('The p.m.f.:', X`p(x)=\frac{{}^{3}C_{x}}{8},\ x=0,1,2,3\ \Rightarrow\ p(0)=\tfrac18,\ p(1)=\tfrac38,\ p(2)=\tfrac38,\ p(3)=\tfrac18`), Rq('(i) P(X = 2) (ii) P(X > 1) (iii) P(0 < X < 3).'),
    St('(i) P(X = 2)', '', X`P(X=2)=\frac{{}^{3}C_{2}}{8}=\frac38`, X`\frac38`),
    St('(ii) P(X > 1)', 'X = 2 or 3:', X`P(X>1)=\frac38+\frac18=\frac48=\frac12`, X`\frac12`),
    St('(iii) P(0 < X < 3)', 'X = 1 or 2:', X`P(0<X<3)=\frac38+\frac38=\frac68=\frac34`, X`\frac34`)], answer: '(i) 3/8 (ii) 1/2 (iii) 3/4'};
  D['2.15'] = {parts: {b: {steps: [Gv('The p.d.f.:', X`f(x)=Ax^{2},\ 0\le x\le1`), Rq('(i) A (ii) P(X ≤ 0.5) (iii) P(0.2 < X < 0.3).'),
    St('(i) The total area is 1', '', [X`\int_0^1Ax^{2}dx=A\left[\frac{x^{3}}{3}\right]_0^1=\frac A3=1`, X`A=3`], X`A=3`),
    St('(ii) P(X ≤ 0.5)', '', X`\int_0^{0.5}3x^{2}dx=\left[x^{3}\right]_0^{0.5}=0.125`, X`0.125`),
    St('(iii) P(0.2 < X < 0.3)', '', X`\int_{0.2}^{0.3}3x^{2}dx=(0.3)^{3}-(0.2)^{3}=0.027-0.008=0.019`, X`0.019`)], answer: '(i) A = 3 (ii) 0.125 (iii) 0.019'}}};
  D['2.17'] = {steps: [Gv('The distribution:', X`\begin{array}{c|ccc}x&-2&1&2\\\hline p(x)&\tfrac13&\tfrac16&\tfrac12\end{array}`), Rq('(i) E(X) (ii) E(X²) (iii) E(2X + 5).'),
    St('(i) E(X)', '', [X`E(X)=(-2)\tfrac13+(1)\tfrac16+(2)\tfrac12=-\tfrac46+\tfrac16+\tfrac66`, X`=\tfrac36=0.5`], X`E(X)=0.5`),
    St('(ii) E(X²)', '', [X`E(X^{2})=(4)\tfrac13+(1)\tfrac16+(4)\tfrac12=\tfrac86+\tfrac16+\tfrac{12}{6}`, X`=\tfrac{21}{6}=3.5`], X`E(X^{2})=3.5`),
    St('(iii) E(2X + 5)', 'E(aX + b) = aE(X) + b:', X`E(2X+5)=2(0.5)+5=6`, X`6`)], answer: '(i) 0.5 (ii) 3.5 (iii) 6'};
  D['2.18'] = {steps: [Gv('The distribution:', X`\begin{array}{c|ccccc}y&-1&0&1&2&3\\\hline p(y)&0.125&0.5&0.2&0.05&0.125\end{array}`), Rq('Mean, variance, standard deviation.'),
    ...disc('Y', [['-1', '0.125'], ['0', '0.5'], ['1', '0.2'], ['2', '0.05'], ['3', '0.125']], 0, '0.55', '1.65', '1.65-0.3025=1.3475', '1.35', '1.16')],
    answer: 'Mean 0.55, variance 1.35, S.D 1.16'};
  D['2.19'] = {steps: [Gv('The distribution:', X`\begin{array}{c|ccccc}y&1&2&3&4&5\\\hline p(y)&0.125&0.45&0.25&0.05&0.125\end{array}`), Rq('(i) E(Y) (ii) V(Y) (iii) S.D.'),
    ...disc('Y', [['1', '0.125'], ['2', '0.45'], ['3', '0.25'], ['4', '0.05'], ['5', '0.125']], 0, '2.6', '8.1', '8.1-6.76=1.34', '1.34', '1.16')],
    answer: '(i) 2.6 (ii) 1.34 (iii) 1.16'};
  D['2.20'] = {steps: [Gv('The p.d.f.:', X`f(x)=kx^{3}(1-x)=k(x^{3}-x^{4}),\ 0\le x\le1`), Rq('(i) k (ii) E(X) (iii) variance (iv) S.D.'),
    St('(i) The total area is 1', '', [X`k\int_0^1(x^{3}-x^{4})dx=k\left(\frac14-\frac15\right)=\frac{k}{20}=1`, X`k=20`], X`k=20`),
    St('(ii) E(X)', '', [X`E(X)=20\int_0^1(x^{4}-x^{5})dx=20\left(\frac15-\frac16\right)=\frac{20}{30}`, X`=\frac23`], X`E(X)=\tfrac23`),
    St('(iii) Variance', '', [X`E(X^{2})=20\int_0^1(x^{5}-x^{6})dx=20\left(\frac16-\frac17\right)=\frac{20}{42}=\frac{10}{21}`, X`V(X)=\frac{10}{21}-\frac49=\frac{90-84}{189}=\frac{2}{63}\approx0.0317`], X`V(X)=\tfrac{2}{63}\approx0.0317`),
    St('(iv) S.D', '', X`S.D=\sqrt{0.0317}\approx0.178`, X`S.D\approx0.178`)], answer: '(i) k = 20 (ii) 2/3 (iii) 2/63 ≈ 0.0317 (iv) 0.178'};
  D['2.21'] = {steps: [Gv('The p.d.f.:', X`f(y)=\tfrac23(2-y),\ 0\le y\le1`), Rq('Mean, variance and S.D.'),
    St('Step 1: Mean', '', [X`E(Y)=\frac23\int_0^1(2y-y^{2})dy=\frac23\left(1-\frac13\right)`, X`=\frac23\cdot\frac23=\frac49`], X`E(Y)=\tfrac49`),
    St('Step 2: E(Y²)', '', X`E(Y^{2})=\frac23\int_0^1(2y^{2}-y^{3})dy=\frac23\left(\frac23-\frac14\right)=\frac23\cdot\frac{5}{12}=\frac{5}{18}`),
    St('Step 3: Variance', '', X`V(Y)=\frac{5}{18}-\left(\frac49\right)^{2}=\frac{45}{162}-\frac{32}{162}=\frac{13}{162}`, X`V(Y)=\tfrac{13}{162}`),
    St('Step 4: S.D', '', X`S.D=\sqrt{\frac{13}{162}}=\sqrt{0.08025}\approx0.2833`, X`S.D\approx0.2833`)], answer: 'Mean 4/9, variance 13/162, S.D 0.2833'};
  D['2.22'] = {steps: [Gv('Every cell of the joint table is 1/6:', X`x=1,2,3;\quad y=0,1`), Rq('E(X), E(Y), E(X + Y), E(XY).'),
    St('Step 1: Marginal distributions', 'Add across rows and down columns:', X`g(x)=\tfrac13\ (x=1,2,3),\qquad h(y)=\tfrac12\ (y=0,1)`),
    St('Step 2: E(X) and E(Y)', '', [X`E(X)=\tfrac13(1+2+3)=2`, X`E(Y)=\tfrac12(0)+\tfrac12(1)=0.5`], X`E(X)=2,\ E(Y)=0.5`),
    St('Step 3: E(X + Y)', '', X`E(X+Y)=E(X)+E(Y)=2+0.5=2.5`, X`2.5`),
    St('Step 4: E(XY)', 'Only y = 1 cells give a non-zero product:', [X`E(XY)=\sum\sum xy\,p(x,y)=\tfrac16(1+2+3)=1`, X`\text{check: }E(X)E(Y)=2\times0.5=1`], X`E(XY)=1`)],
    answer: 'E(X) = 2, E(Y) = 0.5, E(X + Y) = 2.5, E(XY) = 1'};
  D['2.23'] = {parts: {
    i: {steps: [Gv('The joint table (rows X = 20, 40; columns Y = 10, 20, 40, 80).'), Rq('Are X and Y independent?'),
      St('Step 1: Marginals', '', [X`g(20)=0.04+0.08+0.08+0.05=0.25,\quad g(40)=0.75`, X`h(10)=0.16,\ h(20)=0.32,\ h(40)=0.32,\ h(80)=0.20`]),
      St('Step 2: Check p(x, y) = g(x)h(y) in every cell', '', [X`0.25\times0.16=0.04,\ 0.25\times0.32=0.08,\ 0.25\times0.20=0.05`, X`0.75\times0.16=0.12,\ 0.75\times0.32=0.24,\ 0.75\times0.20=0.15`], X`\text{Yes, independent}`)], answer: 'Yes, X and Y are independent'},
    ii: {steps: [Gv('The marginals from (i):', X`g(20)=0.25,\ g(40)=0.75;\quad h(10)=0.16,\ h(20)=0.32,\ h(40)=0.32,\ h(80)=0.20`), Rq('E(X), E(Y), E(X + Y), E(XY).'),
      St('Step 1: E(X)', '', X`E(X)=20(0.25)+40(0.75)=5+30=35`, X`35`),
      St('Step 2: E(Y)', '', X`E(Y)=10(0.16)+20(0.32)+40(0.32)+80(0.20)=1.6+6.4+12.8+16=36.8`, X`36.8`),
      St('Step 3: E(X + Y)', '', X`E(X+Y)=35+36.8=71.8`, X`71.8`),
      St('Step 4: E(XY)', 'X and Y are independent:', X`E(XY)=E(X)E(Y)=35\times36.8=1288`, X`1288`)], answer: '35, 36.8, 71.8, 1288'}}};
  D['2.24'] = {steps: [Gv('The joint table (rows X = 0, 1, 2; columns Y = 1, 2).'), Rq('(i) V(X) (ii) V(Y) (iii) V(X + Y) (iv) V(X − Y).'),
    St('Step 1: Marginals', '', X`g(0)=0.10,\ g(1)=0.50,\ g(2)=0.40;\qquad h(1)=0.60,\ h(2)=0.40`),
    St('(i) V(X)', '', [X`E(X)=0.5+0.8=1.3,\quad E(X^{2})=0.5+1.6=2.1`, X`V(X)=2.1-1.69=0.41`], X`V(X)=0.41`),
    St('(ii) V(Y)', '', [X`E(Y)=0.6+0.8=1.4,\quad E(Y^{2})=0.6+1.6=2.2`, X`V(Y)=2.2-1.96=0.24`], X`V(Y)=0.24`),
    St('Step 2: Covariance', '', [X`E(XY)=1(0.30)+2(0.20)+2(0.24)+4(0.16)=1.82`, X`\text{Cov}(X,Y)=1.82-1.3\times1.4=0`]),
    St('(iii) and (iv)', 'With zero covariance the variances add in both cases:', X`V(X\pm Y)=V(X)+V(Y)\pm2\,\text{Cov}=0.41+0.24=0.65`, X`V(X+Y)=V(X-Y)=0.65`)],
    answer: '(i) 0.41 (ii) 0.24 (iii) 0.65 (iv) 0.65'};

  // ---------------- Unit 3: Discrete probability distributions ----------------
  const BIN = X`P(X=x)={}^{n}C_{x}\,p^{x}q^{\,n-x},\quad q=1-p`;
  D['3.1'] = {parts: {i: {steps: [St('Uniform means equal probabilities', 'Both values have the same probability 1/2, so X is a (discrete) uniform random variable; the statement says it is not:', X`p(0)=p(1)=\tfrac12`, X`\text{False}`)], answer: 'False'}}};
  D['3.3'] = {parts: {
    iv: {steps: [St('Mean of a binomial', '', X`\mu=np=9\times\frac23=6`, X`\text{(d) }6`)]},
    vii: {steps: [St('S.D of a binomial', 'q = 1 − 0.7 = 0.3:', X`\sigma=\sqrt{npq}=\sqrt{60\times0.7\times0.3}=\sqrt{12.6}=3.55`, X`\text{(d) }3.55`)]}}};
  D['3.10'] = {steps: [Gv('A binomial variable:', [X`n=3,\quad p=0.4,\quad q=0.6`, BIN]), Rq('P(X = −1), P(X = 2), P(X = 1.5), P(X ≤ 2), P(X ≥ 2).'),
    St('Step 1: The whole distribution', '', [X`P(0)=(0.6)^{3}=0.216,\quad P(1)=3(0.4)(0.6)^{2}=0.432`, X`P(2)=3(0.4)^{2}(0.6)=0.288,\quad P(3)=(0.4)^{3}=0.064`]),
    St('(i) and (iii) Impossible values', 'X can only be 0, 1, 2 or 3; −1 and 1.5 are not possible:', X`P(X=-1)=0,\qquad P(X=1.5)=0`, X`0`),
    St('(ii) P(X = 2)', '', X`P(X=2)=0.288`, X`0.288`),
    St('(iv) P(X ≤ 2)', 'Complement of X = 3:', X`P(X\le2)=1-0.064=0.936`, X`0.936`),
    St('(v) P(X ≥ 2)', '', X`P(X\ge2)=0.288+0.064=0.352`, X`0.352`)], answer: '(i) 0 (ii) 0.288 (iii) 0 (iv) 0.936 (v) 0.352'};
  D['3.11'] = {steps: [Gv('A binomial distribution:', [X`n=5,\quad p=\tfrac38,\quad q=\tfrac58`, X`P(X=x)={}^{5}C_{x}\frac{3^{x}\,5^{5-x}}{8^{5}},\quad 8^{5}=32768`]), Rq('P(X = x) for x = 0, 1, …, 5.'),
    St('Step 1: x = 0, 1, 2', '', [X`P(0)=\frac{5^{5}}{32768}=\frac{3125}{32768}=0.0954`, X`P(1)=\frac{5\times3\times625}{32768}=\frac{9375}{32768}=0.2861`, X`P(2)=\frac{10\times9\times125}{32768}=\frac{11250}{32768}=0.3433`]),
    St('Step 2: x = 3, 4, 5', '', [X`P(3)=\frac{10\times27\times25}{32768}=\frac{6750}{32768}=0.2060`, X`P(4)=\frac{5\times81\times5}{32768}=\frac{2025}{32768}=0.0618`, X`P(5)=\frac{243}{32768}=0.0074`]),
    St('Check', 'The probabilities add to 1:', X`\frac{3125+9375+11250+6750+2025+243}{32768}=\frac{32768}{32768}=1`, X`\sum P(x)=1`)],
    answer: 'P(0..5) = 0.0954, 0.2861, 0.3433, 0.2060, 0.0618, 0.0074'};
  D['3.12'] = {steps: [Gv('Six tosses of a fair coin:', [X`n=6,\quad p=q=\tfrac12`, X`P(X=x)=\frac{{}^{6}C_{x}}{64}`]), Rq('(i) P(fewer than 4 heads) (ii) P(2 or more heads).'),
    St('Step 1: ⁶Cₓ', '', X`1,\ 6,\ 15,\ 20,\ 15,\ 6,\ 1\quad(x=0,\dots,6)`),
    St('(i) X < 4', 'x = 0, 1, 2, 3:', X`P(X<4)=\frac{1+6+15+20}{64}=\frac{42}{64}=0.656`, X`0.656`),
    St('(ii) X ≥ 2', 'Complement of x = 0, 1:', X`P(X\ge2)=1-\frac{1+6}{64}=\frac{57}{64}=0.891`, X`0.891`)], answer: '(i) 0.656 (ii) 0.891'};
  D['3.13'] = {steps: [Gv('X = bad eggs among 5:', [X`n=5,\quad p=0.4,\quad q=0.6`, BIN]), Rq('P(none), P(one), P(at least one).'),
    St('(i) None bad', '', X`P(0)=(0.6)^{5}=0.07776`, X`0.07776`),
    St('(ii) One bad', '', X`P(1)=5(0.4)(0.6)^{4}=5\times0.4\times0.1296=0.2592`, X`0.2592`),
    St('(iii) At least one bad', 'Complement of none:', X`P(X\ge1)=1-0.07776=0.92224`, X`0.92224`)], answer: '(i) 0.07776 (ii) 0.2592 (iii) 0.92224'};
  D['3.14'] = {steps: [Gv('X = patients with kidney damage:', [X`n=50,\quad p=0.01,\quad q=0.99`, BIN]), Rq('(i) P(none) (ii) P(one or more).'),
    St('(i) None', '', X`P(0)=(0.99)^{50}=0.60501`, X`0.60501`),
    St('(ii) One or more', 'Complement:', X`P(X\ge1)=1-0.60501=0.39499`, X`0.39499`)], answer: '(i) 0.60501 (ii) 0.39499'};
  D['3.15'] = {steps: [Gv('X = day-scholars among 12:', [X`n=12,\quad p=0.6,\quad q=0.4`, BIN]), Rq('P(X = 7).'),
    St('Binomial formula', '', [X`P(7)={}^{12}C_{7}(0.6)^{7}(0.4)^{5}`, X`=792\times0.0279936\times0.01024=0.227`], X`P(X=7)=0.227`)], answer: '0.227'};
  D['3.16'] = {steps: [Gv('X = hits in 10 shots:', [X`n=10,\quad p=\tfrac15=0.2,\quad q=0.8`, BIN]), Rq('P(at least two hits).'),
    St('Step 1: No hit and one hit', '', [X`P(0)=(0.8)^{10}=0.10737`, X`P(1)=10(0.2)(0.8)^{9}=0.26844`]),
    St('Step 2: Complement', '', X`P(X\ge2)=1-0.10737-0.26844=0.62419`, X`P(X\ge2)=0.6242`),
    St('Note', 'The book’s key prints 0.62343; working the numbers again gives 0.6242.')], answer: '0.6242 (book key: 0.62343)'};
  D['3.17'] = {steps: [Gv('X = buyers of sugar among 5:', [X`n=5,\quad p=0.9,\quad q=0.1`, BIN]), Rq('P(exactly one buys).'),
    St('Binomial formula', '', X`P(1)={}^{5}C_{1}(0.9)(0.1)^{4}=5\times0.9\times0.0001=0.00045`, X`P(X=1)=0.00045\approx0.0005`)], answer: '0.00045 ≈ 0.0005'};
  D['3.19'] = {steps: [Gv('Defective bolts:', X`n=400,\quad p=0.10,\quad q=0.90`), Rq('(a) mean (b) standard deviation.'),
    St('(a) Mean', '', X`\mu=np=400\times0.10=40`, X`\mu=40\ \text{bolts}`),
    St('(b) S.D', '', X`\sigma=\sqrt{npq}=\sqrt{400\times0.1\times0.9}=\sqrt{36}=6`, X`\sigma=6`)], answer: '(a) 40 bolts (b) 6'};
  D['3.20'] = {steps: [Gv('A binomial distribution:', X`np=3,\quad \sqrt{npq}=1.5\Rightarrow npq=2.25`), Rq('n and p.'),
    St('Step 1: Divide variance by mean', '', X`q=\frac{npq}{np}=\frac{2.25}{3}=0.75`),
    St('Step 2: p and n', '', [X`p=1-0.75=0.25`, X`n=\frac{3}{0.25}=12`], X`n=12,\ p=0.25`)], answer: 'n = 12, p = 0.25'};
  D['3.21'] = {steps: [Gv('A binomial distribution:', X`np=12.38,\quad npq=8.64`), Rq('n and p.'),
    St('Step 1: q', '', X`q=\frac{8.64}{12.38}=0.698`),
    St('Step 2: p and n', '', [X`p=1-0.698=0.302`, X`n=\frac{12.38}{0.302}=40.98\approx41`], X`n=41,\ p=0.302`)], answer: 'n = 41, p = 0.302'};
  D['3.22'] = {steps: [Gv('Claimed values:', X`np=5,\quad \sqrt{npq}=3\Rightarrow npq=9`), Rq('Is such a binomial distribution possible?'),
    St('Find q', '', X`q=\frac{npq}{np}=\frac95=1.8`),
    St('Conclusion', 'A probability cannot be more than 1 (and then p = −0.8 would be negative):', X`q=1.8>1`, X`\text{Not possible}`)], answer: 'No, because q = 1.8 cannot be greater than 1'};
  D['3.23'] = {parts: {
    a: {steps: [Gv('A binomial variable:', X`n=10,\quad p=0.6`), Rq('E(3X − 2).'),
      St('Step 1: E(X)', '', X`E(X)=np=10\times0.6=6`),
      St('Step 2: E(aX + b) = aE(X) + b', '', X`E(3X-2)=3(6)-2=16`, X`16`)], answer: '16'},
    b: {steps: [Gv('A binomial distribution:', X`np=3,\quad npq=2`), Rq('P(X ≤ 5).'),
      St('Step 1: n, p, q', '', [X`q=\tfrac23,\quad p=\tfrac13,\quad n=\frac{3}{1/3}=9`]),
      St('Step 2: Add P(0) to P(5)', 'P(x) = ⁹Cₓ 2⁹⁻ˣ / 3⁹ with 3⁹ = 19683:', [X`P(X\le5)=\frac{512+2304+4608+5376+4032+2016}{19683}`, X`=\frac{18848}{19683}=0.9576`], X`P(X\le5)=0.9576`)], answer: '0.9576'}}};
  D['3.24'] = {steps: [Gv('The table (x = 3 is not printed; its probability is what is left to make 1):', [X`p(3)=1-0.75952=0.24048`, X`x=0,1,2,3,4,5,6`]), Rq('Mean, variance, S.D; compare with the binomial n = 6, p = 0.5.'),
    St('Step 1: Mean', '', [X`\sum x\,p(x)=0+0.08649+0.43570+0.72144+1.23332+0.54865+0.13146`, X`=3.157`], X`\mu\approx3.16`),
    St('Step 2: Variance and S.D', '', [X`\sum x^{2}p(x)=0.08649+0.8714+2.16432+4.93328+2.74325+0.78876=11.5875`, X`\sigma^{2}=11.5875-(3.157)^{2}=1.62,\quad \sigma=1.27`], X`\sigma^{2}\approx1.62,\ \sigma\approx1.27`),
    St('Step 3: Binomial with p = 0.5', '', X`np=6(0.5)=3,\quad npq=6(0.5)(0.5)=1.5,\quad \sqrt{1.5}=1.22`, X`3,\ 1.5,\ 1.22`),
    St('Compare', 'The table’s values are close to those of the binomial with p = 0.5 (the book’s key gives mean 3, variance 1.6, S.D 1.25).')],
    answer: 'mean ≈ 3.16, variance ≈ 1.62, S.D ≈ 1.27; binomial (p = 0.5): 3, 1.5, 1.22'};
  D['3.25'] = {parts: {b: {steps: [Gv('X = sixes when 4 dice are thrown, repeated N = 108 times:', [X`n=4,\quad p=\tfrac16,\quad q=\tfrac56`, X`f(x)=N\,{}^{4}C_{x}p^{x}q^{4-x}=108\cdot\frac{{}^{4}C_{x}5^{4-x}}{1296}`]), Rq('Expected frequencies of 0 to 4 sixes.'),
    St('Step 1: x = 0, 1, 2', '', [X`f(0)=\frac{108\times625}{1296}=52.08`, X`f(1)=\frac{108\times4\times125}{1296}=41.67`, X`f(2)=\frac{108\times6\times25}{1296}=12.5`]),
    St('Step 2: x = 3, 4', '', [X`f(3)=\frac{108\times4\times5}{1296}=1.67`, X`f(4)=\frac{108}{1296}=0.08`], X`52.08,\ 41.67,\ 12.5,\ 1.67,\ 0.08`)], answer: '52.08, 41.67, 12.5, 1.67, 0.08'}}};
  D['3.26'] = {steps: [Gv('The frequency table:', X`n=10,\quad N=\sum f=100,\quad \sum fx=542`), Rq('Fit a binomial: theoretical probabilities, mean and variance.'),
    St('Step 1: Estimate p from the mean', '', [X`\bar x=\frac{542}{100}=5.42=np`, X`p=\frac{5.42}{10}=0.542,\quad q=0.458`], X`p=0.542`),
    St('Step 2: Theoretical probabilities', 'P(x) = ¹⁰Cₓ (0.542)ˣ (0.458)¹⁰⁻ˣ:', [X`P(0..3)=0.0004,\ 0.0048,\ 0.0256,\ 0.0808`, X`P(4..7)=0.1673,\ 0.2375,\ 0.2343,\ 0.1584`, X`P(8..10)=0.0703,\ 0.0185,\ 0.0022`]),
    St('Step 3: Mean and variance', '', X`\mu=np=5.42,\quad \sigma^{2}=npq=10(0.542)(0.458)=2.4824`, X`\mu=5.42,\ \sigma^{2}=2.4824`)], answer: 'mean = 5.42, variance = 2.4824'};
  D['3.27'] = {steps: [Gv('The frequency table:', X`n=6,\quad N=\sum f=640,\quad \sum fx=1888`), Rq('Fit a binomial and the expected frequencies.'),
    St('Step 1: Estimate p', '', [X`\bar x=\frac{1888}{640}=2.95=np`, X`p=\frac{2.95}{6}=0.4917,\quad q=0.5083`], X`p=0.4917`),
    St('Step 2: Expected frequencies', 'f(x) = 640 · ⁶Cₓ pˣ q⁶⁻ˣ:', [X`11.04,\ 64.08,\ 154.96,\ 199.83,\ 144.96,\ 56.08,\ 9.04`, X`\text{total}=640`], X`11,\ 64,\ 155,\ 200,\ 145,\ 56,\ 9`),
    St('Note', 'The book’s key (11.04, 64.07, 154.94, 199.83, 144.98, 56.10, 9.04) rounds p differently.')],
    answer: '11.04, 64.08, 154.96, 199.83, 144.96, 56.08, 9.04'};
  D['3.30'] = {steps: [Gv('A box of N = 11 balls, k = 7 black, n = 5 drawn without replacement:', X`P(X=x)=\frac{{}^{7}C_{x}\,{}^{4}C_{5-x}}{{}^{11}C_{5}},\quad {}^{11}C_{5}=462`), Rq('The distribution, its mean and variance, and the formula values.'),
    St('Step 1: Possible values', 'Only 4 white balls, so at least 1 black ball is drawn: x = 1, …, 5.'),
    St('Step 2: The distribution', '', [X`P(1)=\tfrac{7\times1}{462},\ P(2)=\tfrac{21\times4}{462},\ P(3)=\tfrac{35\times6}{462}`, X`P(4)=\tfrac{35\times4}{462},\ P(5)=\tfrac{21\times1}{462}`, X`=\tfrac{7}{462},\tfrac{84}{462},\tfrac{210}{462},\tfrac{140}{462},\tfrac{21}{462}`]),
    St('Step 3: Mean and variance from the table', '', [X`E(X)=\frac{7+168+630+560+105}{462}=\frac{1470}{462}=3.182`, X`E(X^{2})=\frac{4998}{462}=10.818,\quad V(X)=10.818-3.182^{2}=0.694`], X`3.182,\ 0.694`),
    St('Step 4: Formula values', '', [X`\mu=\frac{nk}{N}=\frac{35}{11}=3.182`, X`\sigma^{2}=n\frac kN\frac{N-k}{N}\frac{N-n}{N-1}=5\cdot\frac{7}{11}\cdot\frac{4}{11}\cdot\frac{6}{10}=\frac{84}{121}=0.694`], X`\text{same values}`)],
    answer: 'P: 7/462, 84/462, 210/462, 140/462, 21/462; mean 35/11 = 3.182, variance 84/121 = 0.694 (same by formula)'};
  D['3.31'] = {steps: [Gv('N = 50 employees, k = 35 touch screen, n = 8 chosen:', X`P(X=x)=\frac{{}^{35}C_{x}\,{}^{15}C_{8-x}}{{}^{50}C_{8}}`), Rq('P(X = 5).'),
    St('Hypergeometric formula', '', [X`P(5)=\frac{{}^{35}C_{5}\times{}^{15}C_{3}}{{}^{50}C_{8}}=\frac{324632\times455}{536878650}`, X`=0.275`], X`P(X=5)=0.275`)], answer: '0.275'};
  D['3.32'] = {steps: [Gv('N = 52 cards, k = 13 diamonds, n = 4 drawn:', X`P(X=x)=\frac{{}^{13}C_{x}\,{}^{39}C_{4-x}}{{}^{52}C_{4}}`), Rq('P(two diamonds).'),
    St('Hypergeometric formula', '', [X`P(2)=\frac{{}^{13}C_{2}\times{}^{39}C_{2}}{{}^{52}C_{4}}=\frac{78\times741}{270725}`, X`=\frac{57798}{270725}=0.213`], X`P(X=2)=0.213`)], answer: '0.213'};

  // ---------------- Unit 4: Normal distribution ----------------
  // Areas are read from the table of areas from 0 to z (A(z)); the curve is symmetric, so A(−z) = A(z).
  const zs = (o) => ({steps: [Gv(o.g, o.gm), Rq(o.rq),
    ...(o.z ? [St('Step 1: Standardise', 'Z = (X − μ)/σ:', o.z)] : []),
    St((o.z ? 'Step 2' : 'Step 1') + ': Areas from the table', o.how || '', o.a),
    St((o.z ? 'Step 3' : 'Step 2') + ': Probability', o.say || '', o.p, o.r), ...(o.more || [])], answer: o.ans});
  const Zone = (g, gm, rq, a, p, r, ans, how) => zs({g, gm, rq, a, p, r, ans, how});
  D['4.1'] = {parts: {i: {steps: [St('Area under f(x) must be 1', 'The interval (a, b) has length b − a, so the height is 1/(b − a), not 1/(a − b) (that is negative):', X`\int_a^b\frac{1}{b-a}dx=1`, X`\text{False}`)]}}};
  D['4.2'] = {parts: {
    i: {steps: [St('Mean of a uniform distribution', '', X`\mu=\frac{a+b}{2}=\frac{2+6}{2}=4`, X`4`)]},
    ii: {steps: [St('Standardise', 'Z = (X − μ)/σ has mean 0 and variance 1:', X`E(Z)=\frac{\mu-\mu}{\sigma}=0,\quad V(Z)=\frac{\sigma^{2}}{\sigma^{2}}=1`, X`Z\sim N(0,1)`)], answer: 'N(0, 1)'},
    vii: {steps: [St('Symmetry', 'In a Normal distribution mean = median = mode:', X`\text{median}=10`, X`10`)]},
    x: {steps: [St('Area within two S.D', '', X`P(\mu-2\sigma<X<\mu+2\sigma)=P(-2<Z<2)=2(0.4772)=0.9544`, X`95.44\%`)], answer: '95.44 (about 95.4)'}}};
  D['4.3'] = {parts: {
    iii: {steps: [St('Mean of a uniform distribution', '', X`\mu=\frac{5+10}{2}=7.5`, X`\text{(b) }7.5`)]},
    ix: {steps: [St('Standardise', '', X`Z=\frac{X-\mu}{\sigma}=\frac{52-40}{8}=\frac{12}{8}=1.50`, X`\text{(d) }1.50`)], answer: 'd) 1.50'}}};
  const z8 = [['i', X`P(Z>1.60)`, X`A(1.60)=0.4452`, X`0.5-0.4452=0.0548`, '0.0548', 'Area to the right = 0.5 minus the area from 0 to 1.60.'],
    ['ii', X`P(1.60<Z<2.30)`, X`A(2.30)=0.4893,\ A(1.60)=0.4452`, X`0.4893-0.4452=0.0441`, '0.0441', 'Both on the same side: subtract.'],
    ['iii', X`P(-1.64<Z<-1.02)`, X`A(1.64)=0.4495,\ A(1.02)=0.3461`, X`0.4495-0.3461=0.1034`, '0.1034', 'Both on the left side: subtract (symmetry).'],
    ['iv', X`P(0<Z<1.96)`, X`A(1.96)=0.4750`, X`0.4750`, '0.4750', 'Read straight from the table.'],
    ['v', X`P(-1.96<Z<1.96)`, X`A(1.96)=0.4750`, X`2(0.4750)=0.9500`, '0.9500', 'Opposite sides of 0, equal distances: double.'],
    ['vi', X`P(-1.50<Z<0.67)`, X`A(1.50)=0.4332,\ A(0.67)=0.2486`, X`0.4332+0.2486=0.6818`, '0.6818', 'Opposite sides of 0: add.'],
    ['vii', X`P(Z<-2.50)`, X`A(2.50)=0.4938`, X`0.5-0.4938=0.0062`, '0.0062', 'Tail area = 0.5 minus the table area.']];
  D['4.8'] = {parts: {}};
  z8.forEach(([k, q, a, p, ans, how]) => { D['4.8'].parts[k] = Zone('Z is standard normal:', q, 'The probability.', a, p, X`${ans}`, ans, how); });
  D['4.9'] = {parts: {
    i: Zone('Z standard normal:', X`P(Z<0.25)`, 'The proportion.', X`A(0.25)=0.0987`, X`0.5+0.0987=0.5987`, X`0.5987`, '0.5987', 'The whole left half (0.5) plus 0 to 0.25.'),
    ii: Zone('Z standard normal:', X`P(Z>0.80)`, 'The proportion.', X`A(0.80)=0.2881`, X`0.5-0.2881=0.2119`, X`0.2119`, '0.2119', 'Right tail.'),
    iii: Zone('Z standard normal:', X`P(Z<-1.50)`, 'The proportion.', X`A(1.50)=0.4332`, X`0.5-0.4332=0.0668`, X`0.0668`, '0.0668', 'Left tail (symmetry).'),
    iv: Zone('Z standard normal:', X`P(Z>-0.75)`, 'The proportion.', X`A(0.75)=0.2734`, X`0.2734+0.5=0.7734`, X`0.7734`, '0.7734', 'From −0.75 to 0, plus the right half.')}};
  D['4.10'] = {parts: {
    i: Zone('Z ~ N(0, 1):', X`P(Z>2.63)`, 'The area.', X`A(2.63)=0.4957`, X`0.5-0.4957=0.0043`, X`0.0043`, '0.0043', 'Right tail.'),
    ii: Zone('Z ~ N(0, 1):', X`P(Z<-1.45)`, 'The area.', X`A(1.45)=0.4265`, X`0.5-0.4265=0.0735`, X`0.0735`, '0.0735', 'Left tail.'),
    iii: Zone('Z ~ N(0, 1):', X`P(2.27<Z<3.02)`, 'The area.', X`A(3.02)=0.4987,\ A(2.27)=0.4884`, X`0.4987-0.4884=0.0103`, X`0.0103`, '0.0103', 'Same side: subtract.'),
    iv: Zone('Z ~ N(0, 1):', X`P(-1.96<Z<-1.06)`, 'The area.', X`A(1.96)=0.4750,\ A(1.06)=0.3554`, X`0.4750-0.3554=0.1196`, X`0.1196`, '0.1196', 'Same side: subtract.'),
    v: Zone('Z ~ N(0, 1):', X`P(-2.65<Z<2.09)`, 'The area.', X`A(2.65)=0.4960,\ A(2.09)=0.4817`, X`0.4960+0.4817=0.9777`, X`0.9777`, '0.9777', 'Opposite sides: add.'),
    vi: Zone('Z ~ N(0, 1):', X`P(Z<2.17)`, 'The area.', X`A(2.17)=0.4850`, X`0.5+0.4850=0.9850`, X`0.9850`, '0.9850', 'Left half plus 0 to 2.17.')}};
  D['4.11'] = {parts: {
    i: {steps: [Gv('Right-tail area:', X`P(Z>z)=0.005`), Rq('z.'), St('Step 1: Area from 0 to z', '', X`A(z)=0.5-0.005=0.4950`),
      St('Step 2: Read the table backwards', '0.4950 lies between A(2.57) = 0.4949 and A(2.58) = 0.4951:', X`z\approx2.58`, X`z=2.58`)], answer: 'z = 2.58'},
    ii: {steps: [Gv('Right-tail area:', X`P(Z>z)=0.1075`), Rq('z.'), St('Step 1: Area from 0 to z', '', X`A(z)=0.5-0.1075=0.3925`),
      St('Step 2: Read the table backwards', '', X`A(1.24)=0.3925\Rightarrow z=1.24`, X`z=1.24`)], answer: 'z = 1.24'},
    iii: {steps: [Gv('Right-tail area:', X`P(Z>z)=0.9599`), Rq('z.'), St('Step 1: z is negative', 'More than half the area is to the right, so z < 0 and the area from z to 0 is', X`0.9599-0.5=0.4599`),
      St('Step 2: Read the table backwards', '', X`A(1.75)=0.4599\Rightarrow z=-1.75`, X`z=-1.75`)], answer: 'z = −1.75'}}};
  D['4.12'] = {parts: {
    i: {steps: [Gv('Top 20 % to the right of z:', X`P(Z>z)=0.20`), Rq('z.'), St('Step 1: Area from 0 to z', '', X`A(z)=0.5-0.20=0.30`),
      St('Step 2: Table', 'A(0.84) = 0.2995 is the nearest:', X`z=0.84`, X`z=0.84`)], answer: 'z = 0.84'},
    ii: {steps: [Gv('Top 60 % to the right of z:', X`P(Z>z)=0.60`), Rq('z.'), St('Step 1: z is negative', 'The area between z and 0 is', X`0.60-0.5=0.10`),
      St('Step 2: Table', 'A(0.25) = 0.0987 is the nearest:', X`z=-0.25`, X`z=-0.25`)], answer: 'z = −0.25'},
    iii: {steps: [Gv('Middle 70 % between −z and z:', X`P(-z<Z<z)=0.70`), Rq('z.'), St('Step 1: Half on each side', '', X`A(z)=\frac{0.70}{2}=0.35`),
      St('Step 2: Table', 'A(1.04) = 0.3508 is the nearest:', X`z=\pm1.04`, X`z=-1.04\ \text{and}\ +1.04`)], answer: 'z = −1.04 and +1.04'}}};
  const N13 = X`\mu=46,\quad \sigma=4`;
  D['4.13'] = {parts: {
    i: zs({g: 'X is normal:', gm: N13, rq: 'P(X > 50).', z: X`Z=\frac{50-46}{4}=1`, a: X`A(1.00)=0.3413`, p: X`P(Z>1)=0.5-0.3413=0.1587`, r: X`0.1587`, ans: '0.1587'}),
    ii: zs({g: 'X is normal:', gm: N13, rq: 'P(X < 38).', z: X`Z=\frac{38-46}{4}=-2`, a: X`A(2.00)=0.4772`, p: X`P(Z<-2)=0.5-0.4772=0.0228`, r: X`0.0228`, ans: '0.0228'}),
    iii: zs({g: 'X is normal:', gm: N13, rq: 'P(45 ≤ X ≤ 49).', z: X`Z_1=\frac{45-46}{4}=-0.25,\quad Z_2=\frac{49-46}{4}=0.75`, a: X`A(0.25)=0.0987,\ A(0.75)=0.2734`, p: X`P(-0.25\le Z\le0.75)=0.0987+0.2734=0.3721`, r: X`0.3721`, ans: '0.3721'})}};
  const N14 = X`\mu=100,\quad \sigma=\sqrt{225}=15`;
  const p14 = [['i', 'P(X ≥ 76).', X`Z=\frac{76-100}{15}=-1.6`, X`A(1.60)=0.4452`, X`P(Z\ge-1.6)=0.4452+0.5=0.9452`, '0.9452'],
    ['ii', 'P(X ≥ 124).', X`Z=\frac{124-100}{15}=1.6`, X`A(1.60)=0.4452`, X`P(Z\ge1.6)=0.5-0.4452=0.0548`, '0.0548'],
    ['iii', 'P(X ≤ 92.5).', X`Z=\frac{92.5-100}{15}=-0.5`, X`A(0.50)=0.1915`, X`P(Z\le-0.5)=0.5-0.1915=0.3085`, '0.3085'],
    ['iv', 'P(X ≤ 107.5).', X`Z=\frac{107.5-100}{15}=0.5`, X`A(0.50)=0.1915`, X`P(Z\le0.5)=0.5+0.1915=0.6915`, '0.6915'],
    ['v', 'P(91 ≤ X ≤ 127).', X`Z_1=\frac{91-100}{15}=-0.6,\quad Z_2=\frac{127-100}{15}=1.8`, X`A(0.60)=0.2257,\ A(1.80)=0.4641`, X`0.2257+0.4641=0.6898`, '0.6898'],
    ['vi', 'P(112 ≤ X ≤ 128.5).', X`Z_1=\frac{112-100}{15}=0.8,\quad Z_2=\frac{128.5-100}{15}=1.9`, X`A(1.90)=0.4713,\ A(0.80)=0.2881`, X`0.4713-0.2881=0.1832`, '0.1832']];
  D['4.14'] = {parts: {}};
  // the book numbers the third part "(ii)" again, so a second "ii" would never be reached: the parts are looked up by position too
  p14.forEach(([k, rq, z, a, p, ans]) => { D['4.14'].parts[k] = zs({g: 'X is normal:', gm: N14, rq, z, a, p, r: X`${ans}`, ans}); });
  D['4.14'].byIndex = ['i', 'ii', 'iii', 'iv', 'v', 'vi'];
  D['4.15'] = zs({g: 'Rainfall X is normal:', gm: X`\mu=16,\quad \sigma=4`, rq: 'P(20 < X < 24).', z: X`Z_1=\frac{20-16}{4}=1,\quad Z_2=\frac{24-16}{4}=2`, a: X`A(2)=0.4772,\ A(1)=0.3413`, p: X`P(1<Z<2)=0.4772-0.3413=0.1359`, r: X`0.1359`, ans: '0.1359'});
  D['4.16'] = zs({g: 'Words per page X is normal:', gm: X`\mu=400,\quad \sigma=25`, rq: 'P(415 < X < 450).', z: X`Z_1=\frac{415-400}{25}=0.6,\quad Z_2=\frac{450-400}{25}=2`, a: X`A(2)=0.4772,\ A(0.6)=0.2257`, p: X`P(0.6<Z<2)=0.4772-0.2257=0.2515`, r: X`0.2515`, ans: '0.2515'});
  const N17 = X`\mu=145,\quad \sigma=22`;
  D['4.17'] = {parts: {
    i: zs({g: 'Heights are normal:', gm: N17, rq: 'Percentage 100 cm or more.', z: X`Z=\frac{100-145}{22}=-2.05`, a: X`A(2.05)=0.4798`, p: X`P(Z\ge-2.05)=0.4798+0.5=0.9798`, r: X`97.98\%`, ans: '0.9798 = 97.98%'}),
    ii: zs({g: 'Heights are normal:', gm: N17, rq: 'Percentage between 150 and 180 cm.', z: X`Z_1=\frac{150-145}{22}=0.23,\quad Z_2=\frac{180-145}{22}=1.59`, a: X`A(1.59)=0.4441,\ A(0.23)=0.0910`, p: X`0.4441-0.0910=0.3531`, r: X`35.31\%`, ans: '0.3531 = 35.31%'}),
    iii: zs({g: 'Heights are normal:', gm: N17, rq: 'Percentage 180 cm or more.', z: X`Z=\frac{180-145}{22}=1.59`, a: X`A(1.59)=0.4441`, p: X`P(Z\ge1.59)=0.5-0.4441=0.0559`, r: X`5.59\%`, ans: '0.0559 = 5.59%'})}};
  D['4.17'].byIndex = ['i', 'ii', 'iii'];
  const N18 = X`\mu=200,\quad \sigma=5`;
  D['4.18'] = {parts: {
    i: zs({g: 'Calories are normal:', gm: N18, rq: 'P(X > 208).', z: X`Z=\frac{208-200}{5}=1.6`, a: X`A(1.60)=0.4452`, p: X`0.5-0.4452=0.0548`, r: X`0.0548`, ans: '0.0548'}),
    ii: zs({g: 'Calories are normal:', gm: N18, rq: 'P(190 < X < 200).', z: X`Z_1=\frac{190-200}{5}=-2,\quad Z_2=0`, a: X`A(2.00)=0.4772`, p: X`P(-2<Z<0)=0.4772`, r: X`0.4772`, ans: '0.4772'})}};
  const N19 = X`N=500,\quad \mu=72000,\quad \sigma=20000`;
  D['4.19'] = {parts: {
    i: zs({g: 'Sales are normal:', gm: N19, rq: 'Number of firms with sales over 80000.', z: X`Z=\frac{80000-72000}{20000}=0.4`, a: X`A(0.40)=0.1554`, p: X`P(Z>0.4)=0.5-0.1554=0.3446`, r: X`0.3446\times500=172.3\approx173`, ans: '0.3446, about 173 firms (172.3)',
      say: 'Multiply by the number of firms:'}),
    ii: zs({g: 'Sales are normal:', gm: N19, rq: 'Number of firms with sales between 60000 and 80000.', z: X`Z_1=\frac{60000-72000}{20000}=-0.6,\quad Z_2=0.4`, a: X`A(0.60)=0.2257,\ A(0.40)=0.1554`, p: X`0.2257+0.1554=0.3811`, r: X`0.3811\times500=190.6\approx191`, ans: '0.3811, about 191 firms'})}};
  const N20 = X`N=1000,\quad \mu=165,\quad \sigma=10`;
  D['4.20'] = {parts: {
    i: zs({g: 'Heights are normal:', gm: N20, rq: 'Number of students shorter than 172 cm.', z: X`Z=\frac{172-165}{10}=0.7`, a: X`A(0.70)=0.2580`, p: X`P(Z<0.7)=0.5+0.2580=0.7580`, r: X`0.7580\times1000=758`, ans: '758 students'}),
    ii: zs({g: 'Heights are normal:', gm: N20, rq: 'Number between 159 and 178 cm.', z: X`Z_1=\frac{159-165}{10}=-0.6,\quad Z_2=\frac{178-165}{10}=1.3`, a: X`A(0.60)=0.2257,\ A(1.30)=0.4032`, p: X`0.2257+0.4032=0.6289`, r: X`0.6289\times1000\approx629`, ans: '629 students'}),
    iii: zs({g: 'Heights are normal:', gm: N20, rq: 'Number taller than 173.2 cm.', z: X`Z=\frac{173.2-165}{10}=0.82`, a: X`A(0.82)=0.2939`, p: X`0.5-0.2939=0.2061`, r: X`0.2061\times1000\approx206`, ans: '206 students'})}};
  D['4.21'] = zs({g: 'Wages are normal:', gm: X`\mu=285,\quad \sigma=50`, rq: 'Percentage of workers above Rs 200.', z: X`Z=\frac{200-285}{50}=-1.7`, a: X`A(1.70)=0.4554`, p: X`P(Z>-1.7)=0.4554+0.5=0.9554`, r: X`95.54\%`, ans: '0.9554 = 95.54%'});
  D['4.22'] = zs({g: 'Heights are normal (six feet = 72 inches):', gm: X`N=1000,\quad \mu=69,\quad \sigma=\sqrt9=3`, rq: 'Soldiers over 72 inches.', z: X`Z=\frac{72-69}{3}=1`, a: X`A(1.00)=0.3413`, p: X`P(Z>1)=0.5-0.3413=0.1587`, r: X`0.1587\times1000\approx159`, ans: '0.1587, about 159 soldiers'});
  D['4.23'] = {steps: [Gv('Z ~ N(0, 1):', X`\varphi(z)=\frac{1}{\sqrt{2\pi}}e^{-z^{2}/2}`), Rq('(i) P(−1 < Z < 1) (ii) the ordinate at z = 2.25.'),
    St('(i) Opposite sides, equal distances', '', X`P(-1<Z<1)=2A(1)=2(0.3413)=0.6826`, X`0.6826`),
    St('(ii) Ordinate', '', [X`\varphi(2.25)=\frac{1}{2.5066}e^{-2.53125}`, X`=0.3989\times0.07956=0.0317`], X`\varphi(2.25)=0.0317`)], answer: '(i) 0.6826 (ii) 0.0317'};
  D['4.24'] = zs({g: 'X is normal:', gm: X`\mu=1,\quad \sigma=3`, rq: 'P(|X| ≤ 2) = P(−2 ≤ X ≤ 2).', z: X`Z_1=\frac{-2-1}{3}=-1,\quad Z_2=\frac{2-1}{3}=0.33`, a: X`A(1.00)=0.3413,\ A(0.33)=0.1293`, p: X`0.3413+0.1293=0.4706`, r: X`0.4706`, ans: '0.4706'});
  const ord = (z, e, v) => ({steps: [Gv('The standard normal ordinate:', X`\varphi(z)=\frac{1}{\sqrt{2\pi}}e^{-z^{2}/2}=0.3989\,e^{-z^{2}/2}`), Rq('φ(' + z + ').'),
    St('Substitute', 'The curve is symmetric, so φ(−z) = φ(z):', [X`\varphi(${z})=0.3989\,e^{-${e}}`, X`=${v}`], X`\varphi(${z})=${v}`)], answer: v});
  D['4.25'] = {parts: {i: ord('2.52', '3.1752', '0.0167'), ii: ord('-0.23', '0.02645', '0.3885'), iii: ord('-1.81', '1.63805', '0.0775')}};
  D['4.26'] = {steps: [Gv('Two marks and their standard scores:', X`\frac{90-\mu}{\sigma}=-0.5,\qquad \frac{98-\mu}{\sigma}=1.3`), Rq('μ and σ.'),
    St('Step 1: Two equations', '', X`90=\mu-0.5\sigma,\qquad 98=\mu+1.3\sigma`),
    St('Step 2: Subtract', '', X`8=1.8\sigma\Rightarrow\sigma=\frac{8}{1.8}=4.44`, X`\sigma=4.44`),
    St('Step 3: Mean', '', X`\mu=90+0.5(4.44)=92.22`, X`\mu=92.22`)], answer: '(i) mean 92.22 (ii) S.D 4.44'};
  D['4.27'] = {steps: [Gv('A Normal distribution:', X`\mu=20,\quad \sigma=5`), Rq('The approximate mean deviation.'),
    St('Normal relation', 'M.D ≈ (4/5)σ:', X`M.D=\frac45\times5=4`, X`M.D=4`)], answer: 'M.D = 4'};
  D['4.28'] = {steps: [Gv('A Normal distribution:', X`M.D=16`), Rq('The approximate standard deviation.'),
    St('Normal relation', '5 M.D = 4 S.D, so σ = (5/4) M.D:', X`\sigma=\frac54\times16=20`, X`\sigma=20`)], answer: 'σ = 20'};
  D['4.29'] = {steps: [Gv('Finger lengths (h = 0.3), N = 1000; code u = (x − 11.0)/0.3:', X`\sum fu=70,\qquad \sum fu^{2}=2092`), Rq('Fit a normal curve by the ordinate method.'),
    St('Step 1: Mean', '', X`\bar x=11.0+0.3\times\frac{70}{1000}=11.021`, X`\bar x=11.021`),
    St('Step 2: Standard deviation', '', X`\sigma=0.3\sqrt{\frac{2092}{1000}-\left(\frac{70}{1000}\right)^{2}}=0.3\sqrt{2.0871}=0.4334`, X`\sigma=0.4334`),
    St('Step 3: The fitting formula', 'Expected frequency = (N h / σ) × φ(z), with z = (x − x̄)/σ:', X`\frac{Nh}{\sigma}=\frac{1000\times0.3}{0.4334}=692.2`),
    St('Step 4: z and ordinates', '', [X`z:\ -2.82,\ -2.13,\ -1.43,\ -0.74,\ -0.05,\ 0.64,\ 1.34,\ 2.03,\ 2.72`, X`\varphi(z):\ 0.0075,\ 0.0413,\ 0.1435,\ 0.3034,\ 0.3984,\ 0.3251,\ 0.1626,\ 0.0508,\ 0.0099`]),
    St('Step 5: Expected frequencies', 'Multiply each ordinate by 692.2:', X`5,\ 29,\ 99,\ 210,\ 276,\ 225,\ 113,\ 35,\ 7`, X`5,\ 29,\ 99,\ 210,\ 276,\ 225,\ 113,\ 35,\ 7`)],
    answer: 'x̄ = 11.021, σ = 0.4334; expected 5, 29, 99, 210, 276, 225, 113, 35, 7'};
  D['4.30'] = {steps: [Gv('Classes of width 5, mid-points 42, …, 72, N = 200; code u = (x − 57)/5:', X`\sum fu=-2,\qquad \sum fu^{2}=416`), Rq('Fit a normal distribution (area method).'),
    St('Step 1: Mean and S.D', '', [X`\bar x=57+5\times\frac{-2}{200}=56.95`, X`\sigma=5\sqrt{\frac{416}{200}-(0.01)^{2}}=5\sqrt{2.0799}=7.211`], X`\bar x=56.95,\ \sigma=7.211`),
    St('Step 2: z at the class boundaries', 'z = (boundary − 56.95)/7.211 for 39.5, 44.5, …, 74.5:', X`-2.42,\ -1.73,\ -1.03,\ -0.34,\ 0.35,\ 1.05,\ 1.74,\ 2.43`),
    St('Step 3: Area of each class', 'Difference of the areas Φ(z) at its two boundaries:', X`0.0341,\ 0.1097,\ 0.2154,\ 0.2699,\ 0.2163,\ 0.1059,\ 0.0334`),
    St('Step 4: Expected frequencies', 'Multiply each area by N = 200:', X`6.8,\ 21.9,\ 43.1,\ 54.0,\ 43.3,\ 21.2,\ 6.7`, X`7,\ 22,\ 43,\ 54,\ 43,\ 21,\ 7`)],
    answer: 'x̄ = 56.95, σ = 7.211; expected 7, 22, 43, 54, 43, 21, 7'};

  // ---------------- Unit 5: Sampling and sampling distributions ----------------
  const tbl = (hx, xs, hf, fs) => X`\begin{array}{c|${'c'.repeat(xs.length)}}${hx}&${xs.join('&')}\\\hline ${hf}&${fs.join('&')}\end{array}`;
  D['5.16'] = {parts: {b: {steps: [Gv('Strata sizes (grades A–D) and the sample size:', X`N=150+163+195+220=728,\quad n=40`), Rq('The sample from each stratum (proportional allocation).'),
    St('Step 1: The rule', 'Each stratum gets the same fraction of its size:', X`n_i=\frac{n}{N}N_i=\frac{40}{728}N_i`),
    St('Step 2: Work out each stratum', '', [X`n_A=\frac{40\times150}{728}=8.24\approx8,\quad n_B=\frac{40\times163}{728}=8.96\approx9`, X`n_C=\frac{40\times195}{728}=10.71\approx11,\quad n_D=\frac{40\times220}{728}=12.09\approx12`]),
    St('Check', '', X`8+9+11+12=40`, X`n_A=8,\ n_B=9,\ n_C=11,\ n_D=12`)], answer: 'A: 8, B: 9, C: 11, D: 12 students'}}};
  D['5.17'] = {steps: [Gv('Five strata:', X`N=40000,\ n=200;\quad N_1=15000,\ N_2=10000,\ N_3=5000,\ N_4=8000,\ N_5=2000`), Rq('nᵢ by proportional allocation.'),
    St('Step 1: The sampling fraction', '', X`\frac{n}{N}=\frac{200}{40000}=0.005`),
    St('Step 2: Multiply each stratum size', 'nᵢ = 0.005 Nᵢ:', [X`n_1=75,\ n_2=50,\ n_3=25,\ n_4=40,\ n_5=10`, X`75+50+25+40+10=200`], X`75,\ 50,\ 25,\ 40,\ 10`)],
    answer: 'n₁ = 75, n₂ = 50, n₃ = 25, n₄ = 40, n₅ = 10'};
  D['5.19'] = {parts: {b: {steps: [Gv('Population 4, 5, 6, 7, 8; samples of n = 2 with replacement:', X`N=5,\quad \mu=6,\quad \sigma^{2}=\frac{(4-6)^{2}+\dots+(8-6)^{2}}{5}=\frac{10}{5}=2`), Rq('The sampling distribution of x̄, its mean and S.E; verify μx̄ = μ and σx̄ = σ/√n.'),
    St('Step 1: All samples', 'With replacement there are Nⁿ = 5² = 25 samples: (4,4), (4,5), …, (8,8), and their means range from 4 to 8.'),
    St('Step 2: Sampling distribution', 'Count how many of the 25 samples give each mean:', tbl(X`\bar x`, ['4', '4.5', '5', '5.5', '6', '6.5', '7', '7.5', '8'], 'f', ['1', '2', '3', '4', '5', '4', '3', '2', '1'])),
    St('Step 3: Mean of x̄', '', X`\mu_{\bar x}=\frac{\sum f\bar x}{25}=\frac{150}{25}=6=\mu`, X`\mu_{\bar x}=6=\mu`),
    St('Step 4: Standard error', '', [X`\sigma_{\bar x}^{2}=\frac{\sum f(\bar x-6)^{2}}{25}=\frac{25}{25}=1`, X`\frac{\sigma}{\sqrt n}=\frac{\sqrt2}{\sqrt2}=1`], X`\sigma_{\bar x}=1=\frac{\sigma}{\sqrt n}`)],
    answer: 'μx̄ = 6 = μ; σx̄ = 1 = σ/√n'}}};
  D['5.20'] = {steps: [Gv('Population 2, 2, 4, 6, 5; samples of n = 2 without replacement:', X`N=5,\quad \mu=\frac{19}{5}=3.8,\quad \sigma^{2}=\frac{\sum x^{2}}{5}-\mu^{2}=\frac{85}{5}-14.44=2.56`), Rq('The sampling distribution of x̄; verify μx̄ = μ and the S.E formula.'),
    St('Step 1: All samples', 'There are ⁵C₂ = 10 samples; their means:', X`2,\ 3,\ 4,\ 3.5,\ 3,\ 4,\ 3.5,\ 5,\ 4.5,\ 5.5`),
    St('Step 2: Sampling distribution', '', tbl(X`\bar x`, ['2', '3', '3.5', '4', '4.5', '5', '5.5'], 'f', ['1', '2', '2', '2', '1', '1', '1'])),
    St('Step 3: Mean of x̄', '', X`\mu_{\bar x}=\frac{38}{10}=3.8=\mu`, X`\mu_{\bar x}=3.8`),
    St('Step 4: Standard error, directly and by formula', '', [X`\sigma_{\bar x}^{2}=\frac{\sum f\bar x^{2}}{10}-3.8^{2}=15.4-14.44=0.96`, X`\frac{\sigma^{2}}{n}\cdot\frac{N-n}{N-1}=\frac{2.56}{2}\cdot\frac34=0.96`], X`\sigma_{\bar x}=\sqrt{0.96}=0.98`)],
    answer: 'μx̄ = 3.8 = μ; σx̄ = 0.98 (both ways)'};
  D['5.21'] = {steps: [Gv('The population and sample size:', X`\mu=50,\quad \sigma=12,\quad n=4`), Rq('The mean and S.E of x̄.'),
    St('Step 1: Mean', '', X`\mu_{\bar x}=\mu=50`, X`\mu_{\bar x}=50`),
    St('Step 2: Standard error', '', X`\sigma_{\bar x}=\frac{\sigma}{\sqrt n}=\frac{12}{\sqrt4}=6`, X`\sigma_{\bar x}=6`)], answer: 'mean 50, standard error 6'};
  const z22 = (n, se, z) => ({steps: [Gv('The population and the sample mean:', X`\mu=40,\quad \sigma=8,\quad \bar x=44,\quad n=${n}`), Rq('The Z-score of x̄.'),
    St('Step 1: Standard error', '', X`\sigma_{\bar x}=\frac{8}{\sqrt{${n}}}=${se}`),
    St('Step 2: Z-score', '', X`Z=\frac{\bar x-\mu}{\sigma_{\bar x}}=\frac{44-40}{${se}}=${z}`, X`Z=${z}`)], answer: 'Z = ' + z});
  D['5.22'] = {parts: {i: z22(4, 4, 1), ii: z22(16, 2, 2)}};
  D['5.23'] = {parts: {
    i: {steps: [Gv('Population 4, 5, 7, 9, 10:', X`N=5`), Rq('μ and σ².'),
      St('Mean', '', X`\mu=\frac{4+5+7+9+10}{5}=\frac{35}{5}=7`, X`\mu=7`),
      St('Variance', '', X`\sigma^{2}=\frac{9+4+0+4+9}{5}=\frac{26}{5}=5.2`, X`\sigma^{2}=5.2`)], answer: 'μ = 7, σ² = 5.2'},
    ii: {steps: [Gv('Samples of n = 3 without replacement:', X`{}^{5}C_{3}=10\ \text{samples}`), Rq('σ²x̄ directly.'),
      St('Step 1: The ten means', '', X`5.33,\ 6,\ 6.33,\ 6.67,\ 7,\ 7,\ 7.33,\ 7.67,\ 8,\ 8.67`),
      St('Step 2: Their variance', 'The mean of the means is 7:', X`\sigma_{\bar x}^{2}=\frac{\sum(\bar x-7)^{2}}{10}=\frac{8.667}{10}=0.867`, X`\sigma_{\bar x}^{2}=0.87`),
      St('Check by formula', '', X`\frac{\sigma^{2}}{n}\cdot\frac{N-n}{N-1}=\frac{5.2}{3}\cdot\frac24=0.867`)], answer: '0.87'},
    iii: {steps: [Gv('Samples of n = 3 with replacement:', X`5^{3}=125\ \text{samples}`), Rq('σ²x̄ directly.'),
      St('Step 1: The 125 means', 'They run from 4 to 10, with mean 7.'),
      St('Step 2: Their variance', '', X`\sigma_{\bar x}^{2}=\frac{\sum f(\bar x-7)^{2}}{125}=\frac{216.67}{125}=1.733`, X`\sigma_{\bar x}^{2}=1.73`),
      St('Check by formula', '', X`\frac{\sigma^{2}}{n}=\frac{5.2}{3}=1.733`)], answer: '1.73'}}};
  D['5.24'] = {steps: [Gv('Population 0, 3, 6, 12, 15, 18; n = 3 without replacement:', [X`N=6,\quad \mu=\frac{54}{6}=9`, X`\sigma^{2}=\frac{81+36+9+9+36+81}{6}=42,\quad \sigma=6.48`]), Rq('The sampling distribution of x̄ and the two relations.'),
    St('Step 1: All samples', '⁶C₃ = 20 samples; their means:', tbl(X`\bar x`, ['3', '5', '6', '7', '8', '9', '10', '11', '12', '13', '15'], 'f', ['1', '1', '2', '3', '2', '2', '2', '3', '2', '1', '1'])),
    St('(i) Mean of x̄', '', X`\mu_{\bar x}=\frac{\sum f\bar x}{20}=\frac{180}{20}=9=\mu`, X`\mu_{\bar x}=\mu=9`),
    St('(ii) S.D of x̄', '', [X`\sigma_{\bar x}^{2}=\frac{\sum f(\bar x-9)^{2}}{20}=\frac{168}{20}=8.4`, X`\frac{\sigma^{2}}{n}\cdot\frac{N-n}{N-1}=\frac{42}{3}\cdot\frac35=8.4`], X`\sigma_{\bar x}=\sqrt{8.4}=2.9`)],
    answer: '(i) μx̄ = μ = 9 (ii) σ = 6.48, σx̄ = 2.9 = (σ/√n)√((N − n)/(N − 1))'};
  D['5.26'] = {steps: [Gv('Two populations, samples of 2 with replacement:', [X`\text{I}: -2,0,2,4;\ \mu_1=1,\ \sigma_1^{2}=5;\quad \text{II}: -1,1;\ \mu_2=0,\ \sigma_2^{2}=1`, X`n_1=n_2=2`]), Rq('The differences x̄₁ − x̄₂, their distribution, and the two relations.'),
    St('Step 1: Sample means', '4² = 16 samples from I and 2² = 4 from II:', [tbl(X`\bar x_1`, ['-2', '-1', '0', '1', '2', '3', '4'], 'f', ['1', '2', '3', '4', '3', '2', '1']), tbl(X`\bar x_2`, ['-1', '0', '1'], 'f', ['1', '2', '1'])]),
    St('(i)–(ii) Distribution of the difference', 'Every one of the 16 × 4 = 64 pairs gives one difference:', tbl(X`\bar x_1-\bar x_2`, ['-3', '-2', '-1', '0', '1', '2', '3', '4', '5'], 'f', ['1', '4', '8', '12', '14', '12', '8', '4', '1'])),
    St('(iii) Mean', '', X`\mu_{\bar x_1-\bar x_2}=\frac{64}{64}=1=\mu_1-\mu_2`, X`1=1-0`),
    St('(iii) Standard deviation', '', [X`\sigma^{2}_{\bar x_1-\bar x_2}=\frac{\sum f(d-1)^{2}}{64}=\frac{192}{64}=3`, X`\frac{\sigma_1^{2}}{n_1}+\frac{\sigma_2^{2}}{n_2}=\frac52+\frac12=3`], X`\sigma_{\bar x_1-\bar x_2}=\sqrt3=1.732`)],
    answer: 'μ(x̄₁ − x̄₂) = 1 = μ₁ − μ₂; σ(x̄₁ − x̄₂) = 1.732 = √(σ₁²/n₁ + σ₂²/n₂)'};
  D['5.27'] = {steps: [Gv('Samples of 2 without replacement:', [X`\text{I}: 3,6,9;\ \mu_1=6,\ \sigma_1^{2}=6;\quad \text{II}: 2,4,6;\ \mu_2=4,\ \sigma_2^{2}=\tfrac83`, X`N_1=N_2=3,\quad n_1=n_2=2`]), Rq('The differences, their distribution, mean and variance; verify.'),
    St('Step 1: Sample means', '³C₂ = 3 samples each:', X`\bar x_1:\ 4.5,\ 6,\ 7.5\qquad \bar x_2:\ 3,\ 4,\ 5`),
    St('(i) The 9 differences', '', X`1.5,\ 0.5,\ -0.5,\ 3,\ 2,\ 1,\ 4.5,\ 3.5,\ 2.5`),
    St('(ii) Mean and variance', 'Each difference has probability 1/9:', [X`\mu_{\bar x_1-\bar x_2}=\frac{18}{9}=2`, X`\sigma^{2}_{\bar x_1-\bar x_2}=\frac{\sum(d-2)^{2}}{9}=\frac{19.5}{9}=2.1667`], X`2,\ 2.1667`),
    St('Verify', '', [X`\mu_1-\mu_2=6-4=2`, X`\frac{\sigma_1^{2}}{n_1}\frac{N_1-n_1}{N_1-1}+\frac{\sigma_2^{2}}{n_2}\frac{N_2-n_2}{N_2-1}=\frac62\cdot\frac12+\frac{8/3}{2}\cdot\frac12=1.5+0.6667=2.1667`], X`\text{verified}`)],
    answer: 'μ(x̄₁ − x̄₂) = 2, σ²(x̄₁ − x̄₂) = 2.1667 (both verified)'};
  D['5.29'] = {steps: [Gv('Population 2, 3, 3, 4, 5, 6; odd numbers 3, 3, 5:', X`N=6,\quad n=3,\quad p=\frac36=0.5,\quad q=0.5`), Rq('The distribution of p̂ (odd numbers in a sample) and the two relations.'),
    St('Step 1: All samples', '⁶C₃ = 20 samples; p̂ = (odd numbers in it)/3:', tbl(X`\hat p`, ['0', '\\tfrac13', '\\tfrac23', '1'], 'f', ['1', '9', '9', '1'])),
    St('Step 2: Mean of p̂', '', X`\mu_{\hat p}=\frac{0+9(\frac13)+9(\frac23)+1}{20}=\frac{10}{20}=0.5=p`, X`\mu_{\hat p}=p=0.5`),
    St('Step 3: Variance of p̂', '', [X`Var(\hat p)=\frac{\sum f(\hat p-0.5)^{2}}{20}=\frac{1}{20}=0.05`, X`\frac{pq}{n}\cdot\frac{N-n}{N-1}=\frac{0.25}{3}\cdot\frac35=0.05`], X`Var(\hat p)=0.05`)],
    answer: 'μp̂ = 0.5 = p; Var(p̂) = 0.05 (both ways)'};
  D['5.30'] = {steps: [Gv('Seven friends U, M, M, U, M, U, U:', X`N=7,\quad n=2,\quad p=\frac37,\quad q=\frac47`), Rq('p; the distribution of p̂; verify the mean and variance.'),
    St('Step 1: All samples', '⁷C₂ = 21 pairs: both married ³C₂ = 3, one married 3 × 4 = 12, none ⁴C₂ = 6:', tbl(X`\hat p`, ['0', '\\tfrac12', '1'], 'f', ['6', '12', '3'])),
    St('Step 2: Mean of p̂', '', X`\mu_{\hat p}=\frac{0+12(\frac12)+3(1)}{21}=\frac{9}{21}=\frac37=p`, X`\mu_{\hat p}=\tfrac37`),
    St('Step 3: Variance of p̂', '', [X`\sigma^{2}_{\hat p}=\frac{\sum f\hat p^{2}}{21}-\left(\frac37\right)^{2}=\frac{6}{21}-\frac{9}{49}=\frac{5}{49}`, X`\frac{pq}{n}\cdot\frac{N-n}{N-1}=\frac{12/49}{2}\cdot\frac56=\frac{5}{49}`], X`\sigma^{2}_{\hat p}=\tfrac{5}{49}`)],
    answer: 'p = 3/7; μp̂ = 3/7; σ²p̂ = 5/49'};
  D['5.31'] = {steps: [Gv('Proportion of even numbers, samples of 2 without replacement:', [X`\text{I}: 4,6,9;\ p_1=\tfrac23\qquad \text{II}: 2,2,5;\ p_2=\tfrac23`, X`N_1=N_2=3,\quad n_1=n_2=2`]), Rq('The distribution of p̂₁ − p̂₂ and the two relations.'),
    St('Step 1: Sample proportions', '', X`\hat p_1:\ \{4,6\}\to1,\ \{4,9\}\to\tfrac12,\ \{6,9\}\to\tfrac12;\qquad \hat p_2:\ 1,\ \tfrac12,\ \tfrac12`),
    St('Step 2: The 9 differences', '', tbl(X`\hat p_1-\hat p_2`, ['-\\tfrac12', '0', '\\tfrac12'], 'f', ['2', '5', '2'])),
    St('(i) Mean', '', X`E(\hat p_1-\hat p_2)=\frac{2(-\frac12)+0+2(\frac12)}{9}=0=p_1-p_2`, X`0`),
    St('(ii) Variance', '', [X`Var=\frac{2(\frac14)+2(\frac14)}{9}=\frac19`, X`\frac{p_1q_1}{n_1}\frac{N_1-n_1}{N_1-1}+\frac{p_2q_2}{n_2}\frac{N_2-n_2}{N_2-1}=2\left(\frac{2/9}{2}\cdot\frac12\right)=\frac19`], X`Var(\hat p_1-\hat p_2)=\tfrac19`)],
    answer: '(i) E(p̂₁ − p̂₂) = 0 = p₁ − p₂ (ii) Var = 1/9 (both ways)'};

  // ---------------- Unit 6: Estimation ----------------
  // a confidence interval in four steps: point estimate, standard error, table value, limits
  const ci = o => ({steps: [Gv(o.g, o.gm), Rq(o.rq),
    St('Step 1: Point estimate', o.pe[0], o.pe[1]),
    St('Step 2: Standard error', o.se[0], o.se[1]),
    St('Step 3: Table value', o.tv[0], o.tv[1]),
    St('Step 4: Confidence limits', 'Estimate ± (table value) × (standard error):', o.lim, o.r), ...(o.more || [])], answer: o.ans});
  D['6.9'] = {steps: [Gv('The sample:', X`4,3,7,8,4,10,5,5,4,9;\quad n=10,\ \sum x=59,\ \sum x^{2}=401`), Rq('Point estimates of (i) μ (ii) σ² (iii) the S.E of the mean.'),
    St('(i) Mean', '', X`\hat\mu=\bar x=\frac{59}{10}=5.9`, X`\bar x=5.9`),
    St('(ii) Variance', 'The unbiased estimator divides by n − 1:', [X`s^{2}=\frac{\sum x^{2}-(\sum x)^{2}/n}{n-1}=\frac{401-348.1}{9}`, X`=\frac{52.9}{9}=5.8778`], X`s^{2}=5.8778`),
    St('(iii) Standard error of the mean', '', X`s_{\bar x}=\frac{s}{\sqrt n}=\sqrt{\frac{5.8778}{10}}=0.7667`, X`s_{\bar x}=0.7667`),
    St('Note', 'The book’s key prints s² = 5.8178, a misprint: its own S.E 0.7667 comes from 5.8778.')], answer: '(i) 5.9 (ii) 5.8778 (iii) 0.7667'};
  D['6.10'] = {steps: [Gv('Population 10, 11, 13, 15, 16, 19; samples of 2 with replacement:', [X`N=6,\quad \mu=\frac{84}{6}=14`, X`\sigma^{2}=\frac{\sum(x-\mu)^{2}}{N}=\frac{16+9+1+1+4+25}{6}=\frac{56}{6}=9.333`]), Rq('Show E(x̄) = μ and E(s²) = σ².'),
    St('Step 1: The samples', 'With replacement there are 6² = 36 samples (10, 10), (10, 11), …, (19, 19).'),
    St('(i) Mean of the 36 sample means', 'Each value appears 12 times in the 72 places, so the average of the means is the population mean:', X`E(\bar x)=\frac{\sum\bar x}{36}=\frac{504}{36}=14=\mu`, X`E(\bar x)=\mu=14`),
    St('(ii) Mean of the 36 values of s²', 'For a pair, s² = (x₁ − x₂)²/2; averaging over all 36 pairs:', [X`E(s^{2})=\frac{1}{36}\sum\frac{(x_1-x_2)^{2}}{2}=\frac{336}{36}=9.333`, X`=\sigma^{2}`], X`E(s^{2})=\sigma^{2}=9.333`)],
    answer: '(i) E(x̄) = μ = 14 (ii) E(s²) = σ² = 9.333'};
  D['6.11'] = {parts: {
    i: {steps: [Gv('x₁, x₂, x₃ independent, each with mean μ and variance σ²:', X`T_1=\frac{x_1+2x_2+x_3}{4},\qquad T_2=\frac{x_1+x_2+x_3}{3}`), Rq('Which is unbiased?'),
      St('Expected values', '', [X`E(T_1)=\frac{\mu+2\mu+\mu}{4}=\frac{4\mu}{4}=\mu`, X`E(T_2)=\frac{\mu+\mu+\mu}{3}=\mu`], X`\text{both are unbiased}`)], answer: 'Both T₁ and T₂ are unbiased'},
    ii: {steps: [Gv('The two unbiased statistics:', X`T_1=\frac{x_1+2x_2+x_3}{4},\qquad T_2=\frac{x_1+x_2+x_3}{3}`), Rq('Which is more efficient (smaller variance)?'),
      St('Variances', 'V(ax) = a²V(x) and the x’s are independent:', [X`V(T_1)=\frac{\sigma^{2}+4\sigma^{2}+\sigma^{2}}{16}=\frac{6\sigma^{2}}{16}=0.375\sigma^{2}`, X`V(T_2)=\frac{3\sigma^{2}}{9}=0.333\sigma^{2}`]),
      St('Compare', '', X`V(T_2)<V(T_1)`, X`T_2\ \text{is more efficient}`)], answer: 'T₂ is more efficient'}}};
  D['6.14'] = ci({g: 'Sample 12, 9, 14, 10, 12, 7, 13, 11 from a normal population:', gm: X`n=8,\quad \sigma=2,\quad 90\%`, rq: '90 % confidence interval for μ.',
    pe: ['', X`\bar x=\frac{88}{8}=11`], se: ['σ is known:', X`\frac{\sigma}{\sqrt n}=\frac{2}{\sqrt8}=0.7071`], tv: ['', X`Z_{0.05}=1.645`],
    lim: [X`11\pm1.645(0.7071)=11\pm1.163`], r: X`9.84<\mu<12.16`, ans: '9.84 < μ < 12.16'});
  D['6.15'] = ci({g: 'A large sample of chocolate bars:', gm: X`n=100,\quad \bar x=0.8,\quad s=0.1,\quad 99\%`, rq: '99 % confidence interval for μ.',
    pe: ['', X`\bar x=0.8`], se: ['n is large, so s stands for σ:', X`\frac{s}{\sqrt n}=\frac{0.1}{10}=0.01`], tv: ['', X`Z_{0.005}=2.58`],
    lim: [X`0.8\pm2.58(0.01)=0.8\pm0.0258`], r: X`0.774<\mu<0.826`, ans: '0.774 < μ < 0.826 pound'});
  D['6.16'] = ci({g: 'Bulb lives are normal:', gm: X`\sigma=42,\quad n=49,\quad \bar x=800,\quad 95\%`, rq: '95 % confidence interval for μ.',
    pe: ['', X`\bar x=800`], se: ['', X`\frac{42}{\sqrt{49}}=6`], tv: ['', X`Z_{0.025}=1.96`],
    lim: [X`800\pm1.96(6)=800\pm11.76`], r: X`788.24<\mu<811.76`, ans: '788.24 < μ < 811.76 hours'});
  D['6.17'] = ci({g: 'Sample 2.3, −0.2, −0.4, −0.9 from a normal population:', gm: X`n=4,\quad \sigma=3,\quad 90\%`, rq: '90 % confidence interval for μ.',
    pe: ['', X`\bar x=\frac{2.3-0.2-0.4-0.9}{4}=\frac{0.8}{4}=0.2`], se: ['', X`\frac{3}{\sqrt4}=1.5`], tv: ['', X`Z_{0.05}=1.645`],
    lim: [X`0.2\pm1.645(1.5)=0.2\pm2.4675`], r: X`-2.27<\mu<2.67`, ans: '−2.27 < μ < 2.67'});
  D['6.18'] = ci({g: 'Heights of 100 students:', gm: X`n=100,\quad \bar x=64,\quad \sigma=3,\quad 95\%`, rq: '95 % confidence interval for μ.',
    pe: ['', X`\bar x=64`], se: ['', X`\frac{3}{\sqrt{100}}=0.3`], tv: ['', X`Z_{0.025}=1.96`],
    lim: [X`64\pm1.96(0.3)=64\pm0.588`], r: X`63.412<\mu<64.588`, ans: '63.412 < μ < 64.588 inches'});
  D['6.19'] = ci({g: 'Sample sums:', gm: X`n=50,\quad \sum x=2163,\quad \sum x^{2}=144949.6,\quad 99\%`, rq: '99 % confidence interval for μ.',
    pe: ['', X`\bar x=\frac{2163}{50}=43.26`],
    se: ['n is large; s from the sums:', [X`s=\sqrt{\frac{144949.6-\frac{2163^{2}}{50}}{49}}=\sqrt{\frac{51378.22}{49}}=32.38`, X`\frac{s}{\sqrt n}=\frac{32.38}{7.071}=4.579`]],
    tv: ['', X`Z_{0.005}=2.58`], lim: [X`43.26\pm2.58(4.579)=43.26\pm11.81`], r: X`31.45<\mu<55.07`, ans: '31.45 < μ < 55.07'});
  D['6.20'] = ci({g: 'Two independent normal samples:', gm: X`n_1=36,\ \sigma_1^{2}=9,\ \bar x_1=75;\quad n_2=25,\ \sigma_2^{2}=25,\ \bar x_2=70;\quad 98\%`, rq: '98 % confidence interval for μ₁ − μ₂.',
    pe: ['', X`\bar x_1-\bar x_2=75-70=5`], se: ['', X`\sqrt{\frac{9}{36}+\frac{25}{25}}=\sqrt{1.25}=1.118`], tv: ['', X`Z_{0.01}=2.33`],
    lim: [X`5\pm2.33(1.118)=5\pm2.605`], r: X`2.39<\mu_1-\mu_2<7.61`, ans: '2.39 < μ₁ − μ₂ < 7.61'});
  D['6.21'] = ci({g: 'Two large samples of days:', gm: X`n_A=144,\ \bar x_A=4.5,\ s_A=1.2;\quad n_B=100,\ \bar x_B=5.4,\ s_B=1.5;\quad 95\%`, rq: '95 % confidence interval for the difference of means.',
    pe: ['City B minus city A:', X`\bar x_B-\bar x_A=5.4-4.5=0.9`], se: ['', X`\sqrt{\frac{1.44}{144}+\frac{2.25}{100}}=\sqrt{0.0325}=0.1803`], tv: ['', X`Z_{0.025}=1.96`],
    lim: [X`0.9\pm1.96(0.1803)=0.9\pm0.353`], r: X`0.55<\mu_B-\mu_A<1.25`, ans: '0.55 < μ_B − μ_A < 1.25'});
  D['6.23'] = ci({g: 'A small sample, σ unknown (t-distribution):', gm: X`n=10,\quad \bar x=4.38,\quad s=0.06,\quad 95\%`, rq: '95 % confidence interval for μ.',
    pe: ['', X`\bar x=4.38`], se: ['', X`\frac{s}{\sqrt n}=\frac{0.06}{\sqrt{10}}=0.01897`], tv: ['ν = n − 1 = 9 degrees of freedom:', X`t_{0.025}(9)=2.262`],
    lim: [X`4.38\pm2.262(0.01897)=4.38\pm0.0429`], r: X`4.3371<\mu<4.4229`, ans: '4.3371 < μ < 4.4229 inches'});
  D['6.24'] = ci({g: 'Twelve weights (small sample, σ unknown):', gm: X`n=12,\quad \sum x=412.8,\quad \sum x^{2}=14231.98,\quad 90\%`, rq: '90 % confidence interval for μ.',
    pe: ['', X`\bar x=\frac{412.8}{12}=34.4`],
    se: ['', [X`s=\sqrt{\frac{14231.98-\frac{412.8^{2}}{12}}{11}}=\sqrt{\frac{31.66}{11}}=1.6965`, X`\frac{s}{\sqrt n}=\frac{1.6965}{3.4641}=0.4897`]],
    tv: ['ν = 11:', X`t_{0.05}(11)=1.796`], lim: [X`34.4\pm1.796(0.4897)=34.4\pm0.88`], r: X`33.52<\mu<35.28`, ans: '33.52 < μ < 35.28 grams'});
  D['6.25'] = ci({g: 'Two small independent samples (equal variances assumed):', gm: X`n_A=10,\ \bar x_A=74,\ s_A^{2}=60;\quad n_B=13,\ \bar x_B=81,\ s_B^{2}=40;\quad 99\%`, rq: '99 % confidence interval for μ_A − μ_B.',
    pe: ['', X`\bar x_A-\bar x_B=74-81=-7`],
    se: ['Pool the variances:', [X`s_p^{2}=\frac{9(60)+12(40)}{21}=\frac{1020}{21}=48.57`, X`s_p\sqrt{\frac1{10}+\frac1{13}}=\sqrt{48.57\times0.1769}=2.931`]],
    tv: ['ν = 10 + 13 − 2 = 21:', X`t_{0.005}(21)=2.831`], lim: [X`-7\pm2.831(2.931)=-7\pm8.30`], r: X`-15.3<\mu_A-\mu_B<1.3`, ans: '−15.3 < μ_A − μ_B < 1.3'});
  D['6.26'] = ci({g: '24 heads in 40 tosses:', gm: X`n=40,\quad \hat p=\frac{24}{40}=0.6,\quad 95\%`, rq: '95 % confidence interval for p.',
    pe: ['', X`\hat p=0.6,\quad \hat q=0.4`], se: ['', X`\sqrt{\frac{\hat p\hat q}{n}}=\sqrt{\frac{0.24}{40}}=0.0775`], tv: ['', X`Z_{0.025}=1.96`],
    lim: [X`0.6\pm1.96(0.0775)=0.6\pm0.152`], r: X`0.45<p<0.75`, ans: '0.45 < p < 0.75'});
  D['6.27'] = ci({g: '170 of 250 housewives prefer the brand:', gm: X`n=250,\quad \hat p=\frac{170}{250}=0.68,\quad 95\%`, rq: '95 % confidence interval for p.',
    pe: ['', X`\hat p=0.68,\quad \hat q=0.32`], se: ['', X`\sqrt{\frac{0.68\times0.32}{250}}=0.0295`], tv: ['', X`Z_{0.025}=1.96`],
    lim: [X`0.68\pm1.96(0.0295)=0.68\pm0.058`], r: X`0.62<p<0.74`, ans: '0.62 < p < 0.74 (62 % to 74 %)'});
  D['6.28'] = ci({g: 'Two binomial samples:', gm: X`n_1=800,\ X_1=337;\quad n_2=640,\ X_2=374;\quad 90\%`, rq: '90 % confidence interval for p₁ − p₂; interpret.',
    pe: ['', X`\hat p_1=\frac{337}{800}=0.4213,\quad \hat p_2=\frac{374}{640}=0.5844,\quad \hat p_1-\hat p_2=-0.1631`],
    se: ['', X`\sqrt{\frac{0.4213(0.5787)}{800}+\frac{0.5844(0.4156)}{640}}=0.02616`], tv: ['', X`Z_{0.05}=1.645`],
    lim: [X`-0.1631\pm1.645(0.02616)=-0.1631\pm0.0430`], r: X`-0.206<p_1-p_2<-0.120`, ans: '−0.206 < p₁ − p₂ < −0.120; p₂ is larger than p₁',
    more: [St('Interpretation', 'The whole interval is below zero, so with 90 % confidence the second population has the larger proportion of successes, by 12 to 21 percentage points.')]});

  // ---------------- Unit 7: Testing of hypothesis ----------------
  // the six steps of a test: hypotheses, level, test statistic, critical region, computation, decision
  const ht = o => ({steps: [Gv(o.g, o.gm), Rq('Test the hypothesis' + (o.rq ? ': ' + o.rq : '.')),
    St('Step 1: Hypotheses', '', o.h),
    St('Step 2: Level of significance', '', o.a),
    St('Step 3: Test statistic', o.tsay || '', o.ts),
    St('Step 4: Critical region', o.csay || '', o.cr),
    St('Step 5: Computation', '', o.calc, o.val),
    St('Step 6: Decision', o.dec, o.dm, o.r)], answer: o.ans});
  const Zt = X`Z=\frac{\bar X-\mu_0}{\sigma/\sqrt n}`, Zs = X`Z=\frac{\bar X-\mu_0}{S/\sqrt n}`, Tt = X`t=\frac{\bar X-\mu_0}{s/\sqrt n},\quad \nu=n-1`;
  const REJ = 'The computed value falls in the critical region, so H₀ is rejected.', ACC = 'The computed value is not in the critical region, so H₀ is accepted.';
  D['7.10'] = ht({g: 'A large sample of plants:', gm: X`n=900,\quad \bar X=34,\quad \mu_0=32,\quad \sigma=23`, h: X`H_0:\mu=32\qquad H_1:\mu\neq32`, a: X`\alpha=0.05`, ts: Zt,
    cr: X`|Z|\ge1.96`, calc: X`Z=\frac{34-32}{23/\sqrt{900}}=\frac{2}{0.7667}=2.61`, val: X`Z=2.61`, dec: REJ, dm: X`2.61>1.96`, r: X`\text{Reject }H_0`,
    ans: 'Z = 2.61, reject H₀: it is not a sample from that population'});
  D['7.11'] = ht({g: 'A normal population with σ² = 100:', gm: X`n=64,\quad \bar X=15,\quad \sigma=10`, h: X`H_0:\mu=12\qquad H_1:\mu>12`, a: X`\alpha=0.05`, ts: Zt,
    csay: 'One-sided (right) test:', cr: X`Z\ge1.645`, calc: X`Z=\frac{15-12}{10/\sqrt{64}}=\frac{3}{1.25}=2.4`, val: X`Z=2.4`, dec: REJ, dm: X`2.4>1.645`, r: X`\text{Reject }H_0`, ans: 'Z = 2.4, reject H₀'});
  D['7.12'] = ht({g: 'A normal population with σ = 5:', gm: X`n=36,\quad \bar X=42.6`, h: X`H_0:\mu=45\qquad H_1:\mu<45`, a: X`\alpha=0.05`, ts: Zt,
    csay: 'One-sided (left) test:', cr: X`Z\le-1.645`, calc: X`Z=\frac{42.6-45}{5/\sqrt{36}}=\frac{-2.4}{0.8333}=-2.88`, val: X`Z=-2.88`, dec: REJ, dm: X`-2.88<-1.645`, r: X`\text{Reject }H_0`, ans: 'Z = −2.88, reject H₀'});
  D['7.13'] = ht({g: 'A large sample (S stands for σ):', gm: X`n=196,\quad \bar X=160,\quad S=60`, h: X`H_0:\mu=150\qquad H_1:\mu\neq150`, a: X`\alpha=0.05`, ts: Zs,
    cr: X`|Z|\ge1.96`, calc: X`Z=\frac{160-150}{60/\sqrt{196}}=\frac{10}{4.2857}=2.33`, val: X`Z=2.33`, dec: REJ, dm: X`2.33>1.96`, r: X`\text{Reject }H_0`, ans: 'Z = 2.33, reject H₀'});
  D['7.14'] = ht({g: 'A large sample of IQs:', gm: X`n=49,\quad \bar X=120.67,\quad S=8.44`, h: X`H_0:\mu=123\qquad H_1:\mu<123`, a: X`\alpha=0.05`, ts: Zs,
    csay: 'One-sided (left) test:', cr: X`Z\le-1.645`, calc: X`Z=\frac{120.67-123}{8.44/\sqrt{49}}=\frac{-2.33}{1.2057}=-1.93`, val: X`Z=-1.93`, dec: REJ, dm: X`-1.93<-1.645`, r: X`\text{Reject }H_0`, ans: 'Z = −1.93, reject H₀'});
  D['7.16'] = ht({g: 'A small normal sample, σ unknown:', gm: X`n=10,\quad \bar X=20,\quad s^{2}=16`, h: X`H_0:\mu=19.6\qquad H_1:\mu>19.6`, a: X`\alpha=0.05`, ts: Tt,
    csay: 'One-sided, ν = 9:', cr: X`t\ge t_{0.05}(9)=1.833`, calc: X`t=\frac{20-19.6}{4/\sqrt{10}}=\frac{0.4}{1.2649}=0.316`, val: X`t=0.316`, dec: ACC, dm: X`0.316<1.833`, r: X`\text{Accept }H_0`, ans: 't = 0.316, accept H₀'});
  D['7.17'] = ht({g: 'Nine items 45, 47, 50, 52, 48, 47, 49, 53, 51:', gm: X`n=9,\quad \sum x=442,\quad \sum x^{2}=21762`, h: X`H_0:\mu=47.5\qquad H_1:\mu\neq47.5`, a: X`\alpha=0.05`, ts: Tt,
    csay: 'Two-sided, ν = 8:', cr: X`|t|\ge t_{0.025}(8)=2.306`,
    calc: [X`\bar X=\frac{442}{9}=49.11,\quad s=\sqrt{\frac{21762-442^{2}/9}{8}}=\sqrt{\frac{54.89}{8}}=2.619`, X`t=\frac{49.11-47.5}{2.619/3}=\frac{1.611}{0.873}=1.845`], val: X`t=1.845`, dec: ACC, dm: X`1.845<2.306`, r: X`\text{Accept }H_0`,
    ans: 't = 1.845, accept H₀: no significant difference'});
  D['7.19'] = ht({g: 'Two normal populations, σ known:', gm: X`n_1=25,\ \sigma_1=5.2,\ \bar X_1=81;\quad n_2=36,\ \sigma_2=3.4,\ \bar X_2=76`, h: X`H_0:\mu_1-\mu_2=0\qquad H_1:\mu_1-\mu_2\neq0`, a: X`\alpha=0.05`,
    ts: X`Z=\frac{\bar X_1-\bar X_2}{\sqrt{\sigma_1^{2}/n_1+\sigma_2^{2}/n_2}}`, cr: X`|Z|\ge1.96`,
    calc: [X`\sqrt{\frac{27.04}{25}+\frac{11.56}{36}}=\sqrt{1.0816+0.3211}=1.1844`, X`Z=\frac{81-76}{1.1844}=4.22`], val: X`Z=4.22`, dec: REJ, dm: X`4.22>1.96`, r: X`\text{Reject }H_0`, ans: 'Z = 4.22, reject H₀: the means differ'});
  D['7.20'] = ht({g: 'Two large independent samples:', gm: X`n_1=36,\ \bar X_1=1.24,\ s_1^{2}=0.056;\quad n_2=45,\ \bar X_2=1.31,\ s_2^{2}=0.054`, h: X`H_0:\mu_1=\mu_2\qquad H_1:\mu_1<\mu_2`, a: X`\alpha=0.05`,
    ts: X`Z=\frac{\bar X_1-\bar X_2}{\sqrt{s_1^{2}/n_1+s_2^{2}/n_2}}`, csay: 'One-sided (left) test:', cr: X`Z\le-1.645`,
    calc: [X`\sqrt{\frac{0.056}{36}+\frac{0.054}{45}}=\sqrt{0.002756}=0.05249`, X`Z=\frac{1.24-1.31}{0.05249}=-1.334`], val: X`Z=-1.334`, dec: ACC, dm: X`-1.334>-1.645`, r: X`\text{Accept }H_0`,
    ans: 'Z = −1.334, accept H₀: not enough evidence that μ₁ < μ₂'});
  const Tp = X`t=\frac{\bar X_1-\bar X_2}{s_p\sqrt{\frac1{n_1}+\frac1{n_2}}},\quad s_p^{2}=\frac{(n_1-1)s_1^{2}+(n_2-1)s_2^{2}}{n_1+n_2-2}`;
  D['7.22'] = ht({g: 'Two small samples, equal unknown variances:', gm: X`n_1=8,\ \bar x_1=36.5,\ s_1^{2}=5.29;\quad n_2=10,\ \bar x_2=32.4,\ s_2^{2}=7.84`, h: X`H_0:\mu_1=\mu_2\qquad H_1:\mu_1\neq\mu_2`, a: X`\alpha=0.05`, ts: Tp,
    csay: 'Two-sided, ν = 8 + 10 − 2 = 16:', cr: X`|t|\ge t_{0.025}(16)=2.120`,
    calc: [X`s_p^{2}=\frac{7(5.29)+9(7.84)}{16}=\frac{107.59}{16}=6.724,\quad s_p=2.593`, X`t=\frac{36.5-32.4}{2.593\sqrt{0.125+0.1}}=\frac{4.1}{1.230}=3.33`], val: X`t=3.33`, dec: REJ, dm: X`3.33>2.120`, r: X`\text{Reject }H_0`,
    ans: 't = 3.33, reject H₀: the mean kilometres per litre differ'});
  D['7.23'] = ht({g: 'Two small samples:', gm: [X`X_1:\ n_1=9,\ \sum x_1=210,\ \sum x_1^{2}=5084`, X`X_2:\ n_2=8,\ \sum x_2=141,\ \sum x_2^{2}=2523`], h: X`H_0:\mu_1=\mu_2\qquad H_1:\mu_1\neq\mu_2`, a: X`\alpha=0.05`, ts: Tp,
    csay: 'Two-sided, ν = 9 + 8 − 2 = 15:', cr: X`|t|\ge t_{0.025}(15)=2.131`,
    calc: [X`\bar x_1=23.33,\quad \bar x_2=17.63`, X`\sum(x_1-\bar x_1)^{2}=5084-\frac{210^{2}}{9}=184,\quad \sum(x_2-\bar x_2)^{2}=2523-\frac{141^{2}}{8}=37.875`, X`s_p^{2}=\frac{184+37.875}{15}=14.79,\quad t=\frac{23.33-17.63}{3.846\sqrt{\frac19+\frac18}}=\frac{5.708}{1.869}=3.05`],
    val: X`t=3.05`, dec: REJ, dm: X`3.05>2.131`, r: X`\text{Reject }H_0`, ans: 't = 3.05, reject H₀: the means differ significantly'});
  const Zp = X`Z=\frac{\hat p-p_0}{\sqrt{p_0q_0/n}}`;
  D['7.25'] = ht({g: '72 successes in 120 trials:', gm: X`n=120,\quad \hat p=\frac{72}{120}=0.6`, h: X`H_0:p=0.5\qquad H_1:p>0.5`, a: X`\alpha=0.05`, ts: Zp,
    csay: 'One-sided (right) test:', cr: X`Z\ge1.645`, calc: X`Z=\frac{0.6-0.5}{\sqrt{0.25/120}}=\frac{0.1}{0.04564}=2.19`, val: X`Z=2.19`, dec: REJ, dm: X`2.19>1.645`, r: X`\text{Reject }H_0`, ans: 'Z = 2.19, reject H₀: p > 0.5'});
  D['7.26'] = ht({g: '10 of 250 students gave blood:', gm: X`n=250,\quad \hat p=\frac{10}{250}=0.04`, h: X`H_0:p=0.05\qquad H_1:p\neq0.05`, a: X`\alpha=0.05`, ts: Zp,
    cr: X`|Z|\ge1.96`, calc: X`Z=\frac{0.04-0.05}{\sqrt{0.05\times0.95/250}}=\frac{-0.01}{0.01378}=-0.73`, val: X`Z=-0.73`, dec: ACC, dm: X`|-0.73|<1.96`, r: X`\text{Accept }H_0`, ans: 'Z = −0.73, accept H₀'});
  D['7.27'] = ht({g: '75 of 400 parts failed, so 325 conformed:', gm: X`n=400,\quad \hat p=\frac{325}{400}=0.8125`, h: X`H_0:p\ge0.85\qquad H_1:p<0.85`, a: X`\alpha=0.01`, ts: Zp,
    csay: 'One-sided (left) test:', cr: X`Z\le-2.33`, calc: X`Z=\frac{0.8125-0.85}{\sqrt{0.85\times0.15/400}}=\frac{-0.0375}{0.01785}=-2.10`, val: X`Z=-2.10`, dec: ACC, dm: X`-2.10>-2.33`, r: X`\text{Accept }H_0`,
    ans: 'Z = −2.10, accept H₀: the claim can be accepted at the 1 % level'});
  const Zpp = X`Z=\frac{\hat p_1-\hat p_2}{\sqrt{\hat p\hat q\left(\frac1{n_1}+\frac1{n_2}\right)}},\quad \hat p=\frac{X_1+X_2}{n_1+n_2}`;
  D['7.29'] = ht({g: 'Men and women favouring the candidate:', gm: X`\hat p_1=\frac{225}{500}=0.45,\quad \hat p_2=\frac{275}{500}=0.55`, h: X`H_0:p_1=p_2\qquad H_1:p_1\neq p_2`, a: X`\alpha=0.05`, ts: Zpp,
    cr: X`|Z|\ge1.96`, calc: [X`\hat p=\frac{500}{1000}=0.5,\quad \sqrt{0.25\left(\frac{2}{500}\right)}=0.03162`, X`Z=\frac{0.45-0.55}{0.03162}=-3.16`], val: X`Z=-3.162`, dec: REJ, dm: X`|-3.16|>1.96`, r: X`\text{Reject }H_0`,
    ans: 'Z = −3.1623, reject H₀: the proportions differ'});
  D['7.30'] = ht({g: 'Smokers in two cities:', gm: X`\hat p_1=\frac{450}{600}=0.75,\quad \hat p_2=\frac{450}{900}=0.5`, h: X`H_0:p_1=p_2\qquad H_1:p_1\neq p_2`, a: X`\alpha=0.01`, ts: Zpp,
    cr: X`|Z|\ge2.58`, calc: [X`\hat p=\frac{900}{1500}=0.6,\quad \sqrt{0.6\times0.4\left(\frac1{600}+\frac1{900}\right)}=0.02582`, X`Z=\frac{0.75-0.5}{0.02582}=9.68`], val: X`Z=9.68`, dec: REJ, dm: X`9.68>2.58`, r: X`\text{Reject }H_0`,
    ans: 'Z = 9.6825, reject H₀: the cities differ in smoking'});

  // ---------------- Unit 8: Association of attributes ----------------
  const yule = (o) => ({steps: [Gv(o.g, o.gm), Rq('Yule’s coefficient of association Q and its meaning.'),
    ...(o.pre || []),
    St('Step 1: The formula', '', X`Q=\frac{(AB)(\alpha\beta)-(A\beta)(\alpha B)}{(AB)(\alpha\beta)+(A\beta)(\alpha B)}`),
    St('Step 2: Products', '', o.prod),
    St('Step 3: Q', '', o.q, o.r),
    St('Meaning', o.mean)], answer: o.ans});
  D['8.9'] = yule({g: 'A = extravagant father, B = extravagant son:', gm: X`(AB)=237,\ (A\beta)=545,\ (\alpha B)=741,\ (\alpha\beta)=235`,
    prod: X`(AB)(\alpha\beta)=237\times235=55695,\quad (A\beta)(\alpha B)=545\times741=403845`, q: X`Q=\frac{55695-403845}{55695+403845}=\frac{-348150}{459540}=-0.76`, r: X`Q=-0.76`,
    mean: 'Q is negative and fairly large: extravagant fathers tend to have miserly sons (negative association).', ans: 'Q = −0.76, negative association'});
  D['8.10'] = yule({g: 'The class frequencies:', gm: X`(AB)=256,\ (\alpha B)=768,\ (A\beta)=48,\ (\alpha\beta)=144`,
    prod: X`(AB)(\alpha\beta)=256\times144=36864,\quad (A\beta)(\alpha B)=48\times768=36864`, q: X`Q=\frac{36864-36864}{36864+36864}=0`, r: X`Q=0`,
    mean: 'Q = 0, so A and B are independent (no association). Check: (A) = 304, (B) = 1024, N = 1216 and (A)(B)/N = 256 = (AB).', ans: 'Q = 0: the attributes are independent'});
  D['8.11'] = yule({g: 'A = good-natured brother, B = good-natured sister:', gm: X`(AB)=1230,\ (A\beta)=850,\ (\alpha B)=530,\ (\alpha\beta)=980`,
    prod: X`(AB)(\alpha\beta)=1230\times980=1205400,\quad (A\beta)(\alpha B)=850\times530=450500`, q: X`Q=\frac{1205400-450500}{1205400+450500}=\frac{754900}{1655900}=0.46`, r: X`Q=0.46`,
    mean: 'Q is positive: the tempers of brothers and sisters are positively associated.', ans: 'Q = 0.46, positive association'});
  D['8.12'] = yule({g: 'A = intelligent father, B = intelligent son:', gm: X`(AB)=240,\ (A\beta)=80,\ (\alpha B)=90,\ (\alpha\beta)=570`,
    prod: X`(AB)(\alpha\beta)=240\times570=136800,\quad (A\beta)(\alpha B)=80\times90=7200`, q: X`Q=\frac{136800-7200}{136800+7200}=\frac{129600}{144000}=0.9`, r: X`Q=0.9`,
    mean: 'Q is close to +1: a high degree of positive association between intelligence of fathers and sons.', ans: 'Q = 0.9, high positive association'});
  D['8.13'] = yule({g: 'A = vaccinated, B = attacked:', gm: X`N=1482,\quad (A)=343,\quad (B)=368,\quad (AB)=35`,
    pre: [St('Step 0: Complete the 2 × 2 table', '', [X`(A\beta)=343-35=308,\quad (\alpha B)=368-35=333`, X`(\alpha\beta)=1482-343-333=806`])],
    prod: X`(AB)(\alpha\beta)=35\times806=28210,\quad (A\beta)(\alpha B)=308\times333=102564`, q: X`Q=\frac{28210-102564}{28210+102564}=\frac{-74354}{130774}=-0.57`, r: X`Q=-0.57`,
    mean: 'Q is negative: vaccination and attack are negatively associated, so vaccination does act as a preventive.', ans: 'Q = −0.57, vaccination prevents small-pox'});
  // chi-square test of independence on a table: o.e expected frequencies, o.x value, o.df, o.crit
  const chi = o => ({steps: [Gv(o.g, o.gm), Rq(o.rq),
    St('Step 1: Hypotheses', '', X`H_0:\ \text{the attributes are independent}\qquad H_1:\ \text{they are associated}`),
    St('Step 2: Level and test statistic', '', [X`\alpha=${o.a}`, X`\chi^{2}=\sum\frac{(o-e)^{2}}{e},\quad e=\frac{(\text{row total})(\text{column total})}{N}`]),
    St('Step 3: Expected frequencies', o.esay, o.e),
    St('Step 4: Critical region', '', X`\nu=(r-1)(c-1)=${o.df},\quad \chi^{2}\ge\chi^{2}_{${o.a}}(${o.df})=${o.crit}`),
    St('Step 5: Computation', '', o.calc, X`\chi^{2}=${o.x}`),
    St('Step 6: Decision', o.dec, X`${o.x}${o.rej ? '>' : '<'}${o.crit}`, o.rej ? X`\text{Reject }H_0` : X`\text{Accept }H_0`), ...(o.more || [])], answer: o.ans});
  D['8.14'] = chi({g: 'Vaccination and hepatitis B (N = 1083):', gm: X`\begin{array}{c|cc|c}&\text{att.}&\text{not}&\\\hline \text{vacc.}&11&538&549\\ \text{not}&70&464&534\\\hline&81&1002&1083\end{array}`, rq: 'Is vaccination effective? (χ², 1 %)', a: '0.01',
    esay: 'e₁₁ = 549 × 81/1083, and so on:', e: X`41.06,\quad 507.94,\quad 39.94,\quad 494.06`, df: 1, crit: '6.635',
    calc: X`\frac{(11-41.06)^{2}}{41.06}+\frac{(538-507.94)^{2}}{507.94}+\frac{(70-39.94)^{2}}{39.94}+\frac{(464-494.06)^{2}}{494.06}=22.01+1.78+22.62+1.83`, x: '48.24', rej: 1,
    dec: 'H₀ is rejected: attack depends on vaccination, and far fewer vaccinated people were attacked (11 against an expected 41), so the vaccine is effective.', ans: 'χ² = 48.24, reject H₀: vaccination is effective'});
  D['8.15'] = chi({g: 'Gender and seat-belt use (N = 1024):', gm: X`\begin{array}{c|cc|c}&\text{use}&\text{don't}&\\\hline \text{male}&272&192&464\\ \text{female}&276&284&560\\\hline&548&476&1024\end{array}`, rq: 'Is there an association? (α = 0.01)', a: '0.01',
    esay: '', e: X`248.31,\quad 215.69,\quad 299.69,\quad 260.31`, df: 1, crit: '6.635',
    calc: X`\frac{23.69^{2}}{248.31}+\frac{23.69^{2}}{215.69}+\frac{23.69^{2}}{299.69}+\frac{23.69^{2}}{260.31}=2.26+2.60+1.87+2.16`, x: '8.89', rej: 1,
    dec: 'H₀ is rejected: gender and seat-belt use are associated.', ans: 'χ² = 8.89, reject H₀: associated'});
  D['8.16'] = chi({g: 'Smoking and lung cancer (N = 249):', gm: X`\begin{array}{c|cc|c}&\text{cancer}&\text{no}&\\\hline \text{smoking}&75&34&109\\ \text{not}&28&112&140\\\hline&103&146&249\end{array}`, rq: 'Is smoking associated with lung cancer? (α = 0.05)', a: '0.05',
    esay: '', e: X`45.09,\quad 63.91,\quad 57.91,\quad 82.09`, df: 1, crit: '3.841',
    calc: X`\frac{29.91^{2}}{45.09}+\frac{29.91^{2}}{63.91}+\frac{29.91^{2}}{57.91}+\frac{29.91^{2}}{82.09}=19.84+14.00+15.45+10.90`, x: '60.19', rej: 1,
    dec: 'H₀ is rejected: smoking and lung cancer are associated (smokers get cancer far more often than expected).', ans: 'χ² = 60.19, reject H₀'});
  D['8.18'] = chi({g: 'Heights of sons (rows) and fathers (columns), N = 4130:', gm: X`\text{row totals }1180,\ 1500,\ 1450;\quad \text{column totals }1250,\ 1380,\ 1500`, rq: 'Association between heights of fathers and sons (α = 0.01).', a: '0.01',
    esay: 'e = (row total)(column total)/4130:', e: [X`357.14,\ 394.29,\ 428.57`, X`454.00,\ 501.21,\ 544.79`, X`438.86,\ 484.50,\ 526.63`], df: 4, crit: '13.277',
    calc: X`\frac{(600-357.14)^{2}}{357.14}+\frac{(280-394.29)^{2}}{394.29}+\dots+\frac{(800-526.63)^{2}}{526.63}`, x: '598.50', rej: 1,
    dec: 'H₀ is rejected: heights of fathers and sons are associated.', ans: 'χ² = 598.5, reject H₀: associated'});
  D['8.19'] = chi({g: 'Sex (rows) and education (columns), N = 300:', gm: X`\text{row totals }150,\ 150;\quad \text{column totals }105,\ 75,\ 120`, rq: 'Does education depend on sex? (α = 0.05)', a: '0.05',
    esay: 'Both rows have total 150, so both rows have the same expected values:', e: X`52.5,\ 37.5,\ 60\quad\text{(each row)}`, df: 2, crit: '5.991',
    calc: X`2\left[\frac{22.5^{2}}{52.5}+\frac{7.5^{2}}{37.5}+\frac{15^{2}}{60}\right]=2\,[9.643+1.5+3.75]`, x: '29.79', rej: 1,
    dec: 'H₀ is rejected: education depends on sex.', ans: 'χ² = 29.79, reject H₀: education depends on sex'});
  D['8.20'] = chi({g: 'Attributes A (rows) and B (columns), N = 3360:', gm: X`\text{row totals }1005,\ 1280,\ 1075;\quad \text{column totals }1100,\ 1160,\ 1100`, rq: 'Is there no relation between A and B? (α = 0.05)', a: '0.05',
    esay: '', e: [X`329.02,\ 346.96,\ 329.02`, X`419.05,\ 441.90,\ 419.05`, X`351.93,\ 371.13,\ 351.93`], df: 4, crit: '9.488',
    calc: X`\frac{(600-329.02)^{2}}{329.02}+\frac{(225-346.96)^{2}}{346.96}+\dots+\frac{(600-351.93)^{2}}{351.93}`, x: '763.76', rej: 1,
    dec: 'H₀ is rejected: A and B are related.', ans: 'χ² = 763.76, reject H₀'});
  const cc = (x, N, c) => St('Coefficient of contingency', '', X`C=\sqrt{\frac{\chi^{2}}{\chi^{2}+N}}=\sqrt{\frac{${x}}{${x}+${N}}}=${c}`, X`C=${c}`);
  D['8.22'] = {steps: [Gv('Gender and mode of payment, N = 736:', X`\begin{array}{c|cc|c}&\text{cash}&\text{loan}&\\\hline \text{male}&431&5&436\\ \text{female}&291&9&300\\\hline&722&14&736\end{array}`), Rq('χ² and the coefficient of mean square contingency.'),
    St('Step 1: Expected frequencies', '', X`427.71,\quad 8.29,\quad 294.29,\quad 5.71`),
    St('Step 2: χ²', '', X`\chi^{2}=\frac{3.29^{2}}{427.71}+\frac{3.29^{2}}{8.29}+\frac{3.29^{2}}{294.29}+\frac{3.29^{2}}{5.71}=0.025+1.306+0.037+1.896=3.27`, X`\chi^{2}=3.27`),
    cc('3.27', '736', '0.067'), St('Meaning', 'C is close to 0: almost no association between gender and mode of payment.')], answer: 'χ² = 3.27 (key 3.279), C = 0.067'};
  D['8.23'] = {steps: [Gv('Eye colour (rows) and hair colour (columns), N = 6690:', X`\text{row totals }2811,\ 3032,\ 847;\quad \text{column totals }2829,\ 2532,\ 106,\ 1223`), Rq('The coefficient of contingency.'),
    St('Step 1: Expected frequencies', '', [X`1188.69,\ 1063.89,\ 44.54,\ 513.88`, X`1282.14,\ 1147.54,\ 48.04,\ 554.28`, X`358.17,\ 320.57,\ 13.42,\ 154.84`]),
    St('Step 2: χ²', 'Add (o − e)²/e over the 12 cells:', X`\chi^{2}=\frac{(1768-1188.69)^{2}}{1188.69}+\dots+\frac{(288-154.84)^{2}}{154.84}=1048.5`, X`\chi^{2}=1048.5`),
    cc('1048.5', '6690', '0.368'), St('Meaning', 'There is a moderate association between hair colour and eye colour.')], answer: 'χ² = 1048.5, C = 0.3681'};

  // ---------------- Unit 9: Design of experiments and analysis of variance ----------------
  // One-way ANOVA (completely randomized design). The bank's printed answers for 9.16-9.24 belonged to the question before each
  // (9.16 showed 9.15's F = 0.277, and so on); every table here is worked again from the question's own data.
  const aov = o => {
    const [k1, e] = o.df, rej = o.F > o.crit;
    return {steps: [Gv(o.g, o.gm), Rq('One-way ANOVA: are the ' + o.what + ' means equal? (α = ' + o.a + ')'),
      St('Step 1: Hypotheses', '', X`H_0:\ \text{all ${o.what} means are equal}\qquad H_1:\ \text{not all are equal}`),
      St('Step 2: Totals and correction factor', '', [X`T_i:\ ${o.T}\qquad G=${o.G},\quad N=${o.N}`, X`C.F=\frac{G^{2}}{N}=\frac{${o.G}^{2}}{${o.N}}=${o.CF}`]),
      St('Step 3: Sums of squares', '', [X`\text{Total }SS=\sum x^{2}-C.F=${o.sx2}-${o.CF}=${o.SST}`, X`SS_{\text{treat}}=\sum\frac{T_i^{2}}{n_i}-C.F=${o.SSTr}`, X`SS_{\text{error}}=${o.SST}-${o.SSTr}=${o.SSE}`]),
      St('Step 4: ANOVA table', 'Mean square = SS / degrees of freedom; F = MS(treatments)/MS(error):',
        X`\begin{array}{l|c|c|c|c}\text{Source}&df&SS&MS&F\\\hline \text{Treatments}&${k1}&${o.SSTr}&${o.MSTr}&${o.F}\\ \text{Error}&${e}&${o.SSE}&${o.MSE}&\\\hline \text{Total}&${k1 + e}&${o.SST}&&\end{array}`, X`F=${o.F}`),
      St('Step 5: Critical value', '', X`F_{${o.a}}(${k1},\,${e})=${o.crit}`),
      St('Step 6: Decision', rej ? 'F is larger than the table value, so H₀ is rejected: the means differ significantly.' : 'F is smaller than the table value, so H₀ is accepted: there is no significant difference.',
        X`${o.F}${rej ? '>' : '<'}${o.crit}`, rej ? X`\text{Reject }H_0` : X`\text{Accept }H_0`)],
      answer: 'F = ' + o.F + ', ' + (rej ? 'reject' : 'accept') + ' H₀' + (o.note ? ' (' + o.note + ')' : '')};
  };
  D['9.14'] = {parts: {
    i: {steps: [St('Variance among samples (between treatments)', 'How far the sample means are from the grand mean, weighted by sample size; it measures the effect of the treatments:', X`SS_{\text{treat}}=\sum n_i(\bar x_i-\bar{\bar x})^{2}=\sum\frac{T_i^{2}}{n_i}-C.F,\quad MS=\frac{SS_{\text{treat}}}{k-1}`)], answer: 'Variation of sample means about the grand mean: SS(treat) = Σnᵢ(x̄ᵢ − x̄)², MS = SS/(k − 1)'},
    ii: {steps: [St('Variance within samples (error)', 'How far the observations are from their own sample mean; it measures chance (experimental error):', X`SS_{\text{error}}=\sum_i\sum_j(x_{ij}-\bar x_i)^{2},\quad MS=\frac{SS_{\text{error}}}{N-k}`)], answer: 'Variation of observations about their own sample mean: SS(error), MS = SS/(N − k)'},
    iii: {steps: [St('Total variation', 'Every observation about the grand mean; it splits into the two parts above:', [X`SS_{\text{total}}=\sum\sum(x_{ij}-\bar{\bar x})^{2}=\sum x^{2}-\frac{G^{2}}{N}`, X`SS_{\text{total}}=SS_{\text{treat}}+SS_{\text{error}}`])], answer: 'SS(total) = Σ(x − x̄)² = SS(treat) + SS(error)'}}};
  D['9.15'] = aov({g: 'Three samples of 4:', gm: X`X_1:13,14,16,17\quad X_2:18,19,12,15\quad X_3:17,20,8,11`, what: 'population', a: '0.05',
    T: '60,\\ 64,\\ 56', G: 180, N: 12, CF: 2700, sx2: 2838, SST: 138, SSTr: 8, SSE: 130, df: [2, 9], MSTr: 4, MSE: 14.444, F: 0.277, crit: 4.26});
  D['9.16'] = aov({g: 'Units sold by four salesmen:', gm: X`A:28,23,20,29\quad B:30,32,25,21\quad C:35,28,23,18\quad D:19,21,15,25`, what: 'salesmen', a: '0.05',
    T: '100,\\ 108,\\ 104,\\ 80', G: 392, N: 16, CF: 9604, sx2: 10058, SST: 454, SSTr: 116, SSE: 338, df: [3, 12], MSTr: 38.667, MSE: 28.167, F: 1.373, crit: 3.49});
  D['9.17'] = aov({g: 'Rice production of three varieties:', gm: X`A:18,15,24,23\quad B:19,23,24,18\quad C:16,19,31,22`, what: 'variety', a: '0.05',
    T: '80,\\ 84,\\ 88', G: 252, N: 12, CF: 5292, sx2: 5506, SST: 214, SSTr: 8, SSE: 206, df: [2, 9], MSTr: 4, MSE: 22.889, F: 0.175, crit: 4.26});
  D['9.18'] = aov({g: 'Three normal samples of 5:', gm: X`X_1:10,8,7,14,11\quad X_2:5,7,10,9,9\quad X_3:9,12,13,12,14`, what: 'population', a: '0.05',
    T: '50,\\ 40,\\ 60', G: 150, N: 15, CF: 1500, sx2: 1600, SST: 100, SSTr: 40, SSE: 60, df: [2, 12], MSTr: 20, MSE: 5, F: 4, crit: 3.89});
  D['9.19'] = aov({g: 'Scores of 5 students from each college:', gm: X`A:50,80,90,70,60\quad B:40,50,70,40,50\quad C:70,60,60,50,60`, what: 'college', a: '0.05',
    T: '350,\\ 250,\\ 300', G: 900, N: 15, CF: 54000, sx2: 56800, SST: 2800, SSTr: 1000, SSE: 1800, df: [2, 12], MSTr: 500, MSE: 150, F: 3.333, crit: 3.89});
  D['9.20'] = aov({g: 'Four treatments, 4 observations each:', gm: X`1:5,4,4,11\quad 2:3,6,4,6\quad 3:4,11,8,6\quad 4:8,18,14,27`, what: 'treatment', a: '0.05',
    T: '24,\\ 19,\\ 29,\\ 67', G: 139, N: 16, CF: 1207.563, sx2: 1825, SST: 617.438, SSTr: 359.188, SSE: 258.25, df: [3, 12], MSTr: 119.729, MSE: 21.521, F: 5.563, crit: 3.49});
  D['9.21'] = aov({g: 'A CRD with unequal samples:', gm: X`X_1:12.4,20.9,10.1,4.2\quad X_2:14.4,9.0,23.7\quad X_3:10.2,13.2,5.1\quad X_4:6.1,5.8,4.8,1.5`, what: 'treatment', a: '0.05',
    T: '47.6,\\ 47.1,\\ 28.5,\\ 18.2', G: 141.4, N: 14, CF: 1428.14, sx2: 1960.7, SST: 532.56, SSTr: 231.33, SSE: 301.23, df: [3, 10], MSTr: 77.11, MSE: 30.123, F: 2.56, crit: 3.71});
  D['9.22'] = aov({g: 'Five samples of unequal size:', gm: X`1:6,8,10,8\quad 2:8,10,9\quad 3:10,8\quad 4:9,10,7,8\quad 5:8,10,12`, what: 'population', a: '0.05',
    T: '32,\\ 27,\\ 18,\\ 34,\\ 30', G: 141, N: 16, CF: 1242.563, sx2: 1275, SST: 32.438, SSTr: 7.438, SSE: 25, df: [4, 11], MSTr: 1.859, MSE: 2.273, F: 0.818, crit: 3.36});
  D['9.23'] = aov({g: 'Three random samples:', gm: X`1:17,19,4,9,10,11\quad 2:12,15,6,8,10,11,12\quad 3:20,23,9,13,15`, what: 'population', a: '0.05',
    T: '70,\\ 74,\\ 80', G: 224, N: 18, CF: 2787.556, sx2: 3206, SST: 418.444, SSTr: 91.397, SSE: 327.048, df: [2, 15], MSTr: 45.698, MSE: 21.803, F: 2.096, crit: 3.68});
  D['9.24'] = aov({g: 'A CRD with three treatments:', gm: X`A:2,1,0,2\quad B:2,5,3,4,5\quad C:3,2,3,2,4`, what: 'population', a: '0.01',
    T: '5,\\ 19,\\ 14', G: 38, N: 14, CF: 103.143, sx2: 130, SST: 26.857, SSTr: 14.507, SSE: 12.35, df: [2, 11], MSTr: 7.254, MSE: 1.123, F: 6.461, crit: 7.21});

  // ---------------- attach to the page book ----------------
  const tex = s => String(s == null ? '' : s).replace(/\\\((.+?)\\\)/g, '$$$1$$');
  const keyOf = no => String(no || '').replace(/[().\s]/g, '').toLowerCase();
  const put = (item, id, det) => {
    const sid = item.solId || id, old = SOL[sid];
    SOL[sid] = {steps: det.steps.map(s => Object.assign({}, s, {en: tex(s.en || '')})), answer: det.answer != null ? tex(det.answer) : (old && old.answer) || ''};
    item.solId = sid; ids.push(sid);
  };
  const ids = [];
  const walk = (list, fn) => (list || []).forEach(b => { fn(b); if (b.blocks) walk(b.blocks, fn); });
  // each unit when its own chapter file is read (js/core/lazy.js SBChapter.ready; after js/stat12_pagebook_answers.js, which asked first):
  // walking every unit as the book loaded downloaded every chapter file of the page book
  const attachUnit = u => (u.sections || []).forEach(sec => walk(sec.blocks, q => {
    if (q.t !== 'q') return;
    const det = D[String(q.no).replace(/\.$/, '')];
    if (!det) return;
    const id = 'c12stat-det-' + q.no;
    if (q.parts && q.parts.length) {
      // parts without numbers are the question's data lines (9.23): the worked answer goes under the last one, the others get none
      if (det.steps && q.parts.length > 1 && q.parts.every(pt => !keyOf(pt.no))) {
        q.parts.forEach((pt, i) => { if (i < q.parts.length - 1) delete pt.solId; });
        put(q.parts[q.parts.length - 1], id + '-' + (q.parts.length - 1), det);
        return;
      }
      q.parts.forEach((pt, i) => {
        const d = det.parts ? det.parts[det.byIndex ? det.byIndex[i] : keyOf(pt.no)] : (q.parts.length === 1 ? det : null);
        if (d) put(pt, id + '-' + i, d);
      });
    } else if (det.steps) put(q, id, det);
    else {     // the book prints it as one question: the parts one after another
      const ks = det.byIndex || Object.keys(det.parts);
      put(q, id, {steps: [].concat(...ks.map(k => det.parts[k].steps.map((s, i) => (i ? s : Object.assign({}, s, {h: '(' + k + ') ' + (s.h || '')}))))),
        answer: ks.map(k => '(' + k + ') ' + (det.parts[k].answer || '')).join('; ')});
    }
  }));
  PB.units.forEach(u => (window.SBChapter && SBChapter.ready ? SBChapter.ready(u, attachUnit) : attachUnit(u)));
  window.STAT12_DETAIL = D;
  window.STAT12_DETAIL_IDS = ids;
  };
  if (window.SBLazy && SBLazy.afterLoad) SBLazy.afterLoad('js/statistics_12_book_data.js', attach); else attach();
})();
