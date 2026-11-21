/* Respect for sacred names in games (owner's rule, 2026-11-02).
 * 1. Islamiat, Islamiat Ikhtiari, Islamic History, Arabic, Nazira Quran and Mutalia-e-Quran have no games at all.
 * 2. Every other game (the Games tab, the page arcade, the picture words) never uses a question, a sentence or a word that names
 *    Allah, a Prophet, the Quran, a Companion or a sacred place or act of worship: such a sentence is left out of the game whole,
 *    so a sacred name can never be a target, a wrong choice, a falling word or a shot.
 * Pure: the browser reads window.SBSacred, the Node tests require() it. */
(function (root) {
  'use strict';
  // subject keys (CLS<N>_BOOKS keys, the MCQ bank's subject slugs, the Munawar series keys) that have no games
  const NO_GAMES = /^(?:isl|islc|islopt|iski|islamiat.*|ikhtiari|ishist|islhist|quran|mq|nazira|arabic|mun-isl|mun-waqf|mun-nazira|mun-quran|mun-arabic)$/i;
  const noGames = subj => NO_GAMES.test(String(subj || '').replace(/^cls\d+-/, ''));

  // Arabic-script text is compared without its vowel marks and with one form of each letter
  const fold = s => String(s || '').normalize('NFC')
    .replace(/[ً-ٰٟۖ-ۭـ]/g, '')
    .replace(/[آأإٱ]/g, 'ا').replace(/ى/g, 'ی').replace(/ي/g, 'ی').replace(/ك/g, 'ک').replace(/[ةۃ]/g, 'ہ');
  const EN = new RegExp('\\b(?:' + [
    'allah', 'god', 'gods', 'lord', 'almighty', 'creator', 'divine', 'holy', 'sacred', 'prophets?', 'prophethood', 'messengers?', 'apostles?', 'rasool', 'rasul', 'nabi',
    'muhammad', 'mohammad', 'mohammed', 'muhammed', 'ahmad', 'mustafa', 'pbuh', 'peace be upon',
    'quran', "qur'?an", 'koran', 'surah?', 'ayat', 'ayah', 'hadith', 'hadees', 'ahadith', 'sunnah?', 'seerah', 'sirah', 'shariah?', 'fiqh', 'tafseer', 'tafsir',
    'islam', 'islamic', 'muslims?', 'iman', 'imaan', 'tauheed', 'tawheed', 'tawhid', 'risalat', 'akhirat', 'salah', 'salat', 'namaz', 'prayers?', 'fasting', 'ramadan', 'ramzan', 'zakat', 'zakah', 'hajj', 'umrah', 'eid',
    'kaaba', "ka'?bah", 'makkah', 'mecca', 'madinah', 'medina', 'mosques?', 'masjid', 'harram?', 'haram',
    'angels?', 'jibrael', 'jibreel', 'gabriel', 'caliphs?', 'khalifa', 'companions?', 'sahaba', 'sahabi', 'ahl ?e ?bait', 'imam', 'hazrat', 'syedna', 'sayyidina',
    'abu bakr', 'abu ubaidah', 'khalid bin walid', 'bilal', 'talha', 'zubair', 'saad bin abi waqqas', 'abdur rahman bin auf', 'salman farsi', 'abu dharr', 'abu hurairah', 'hamza', 'ammar', 'zaid bin harith', 'umar', 'usman', 'uthman', 'ali', 'hassan', 'hasan', 'hussain', 'husain', 'fatima', 'fatimah', 'khadija', 'khadijah', 'ayesha', 'aisha',
    'adam', 'nuh', 'noah', 'ibrahim', 'abraham', 'ismail', 'ishmael', 'ishaq', 'isaac', 'yaqub', 'jacob', 'yusuf', 'joseph', 'musa', 'moses', 'harun', 'aaron', 'dawood', 'dawud', 'david',
    'sulaiman', 'solomon', 'yunus', 'jonah', 'ayub', 'zakariya', 'yahya', 'isa', 'jesus', 'christ', 'mary', 'maryam', 'luqman', 'idris', 'hud', 'saleh', 'shuaib', 'lut',
    'bible', 'torah', 'taurat', 'zabur', 'injeel', 'injil', 'gospel', 'heaven', 'paradise', 'jannah', 'jannat', 'hell', 'jahannam', 'satan', 'shaitan', 'devil', 'iblis', 'worship', 'blessed', 'bismillah', 'inshallah', 'mashallah', 'alhamdulillah', 'subhanallah'
  ].join('|') + ')\\b', 'i');
  // Urdu, Pashto and Arabic (compared after fold())
  const AR = [
    'الله', 'اللہ', 'لله', 'اللھ', 'خدا', 'خدای', 'خدائ', 'رب', 'ربّ', 'رحمان', 'رحمن', 'رحیم', 'سبحان', 'تعالی', 'تعالیٰ', 'جل', 'عزوجل',
    'رسول', 'نبی', 'نبي', 'انبیا', 'انبیاء', 'پیغمبر', 'پېغمبر', 'پیامبر', 'محمد', 'احمد', 'مصطفی', 'مصطفیٰ', 'حضور', 'آنحضرت', 'انحضرت', 'ﷺ', 'صلی', 'صلي', 'علیہ', 'علیه', 'عليه', 'سلام', 'السلام', 'رضی', 'رضي', 'رح', 'رحمہ', 'رحمة',
    'قرآن', 'قران', 'فرقان', 'سورۃ', 'سورة', 'سوره', 'سورت', 'آیت', 'ایت', 'آیات', 'ایات', 'حدیث', 'حديث', 'احادیث', 'سنت', 'سیرت', 'شریعت', 'فقہ', 'تفسیر', 'کتاب اللہ',
    'اسلام', 'اسلامی', 'مسلمان', 'مسلم', 'ایمان', 'توحید', 'رسالت', 'آخرت', 'اخرت', 'نماز', 'صلوۃ', 'صلاة', 'روزہ', 'روژه', 'رمضان', 'زکوۃ', 'زکوٰۃ', 'زکات', 'حج', 'عمرہ', 'عید', 'عبادت', 'دعا', 'ذکر',
    'کعبہ', 'کعبه', 'كعبة', 'مکہ', 'مکه', 'مكة', 'مدینہ', 'مدینه', 'مسجد', 'جومات', 'حرم',
    'فرشتہ', 'فرشتے', 'فرښته', 'ملائکہ', 'جبرائیل', 'جبریل', 'خلیفہ', 'خلفا', 'صحابہ', 'صحابی', 'صحابي', 'اہل بیت', 'امام', 'حضرت', 'سیدنا', 'ولی', 'ولي',
    'ابوبکر', 'ابو بکر', 'ابوعبیدہ', 'خالد بن ولید', 'بلال', 'طلحہ', 'زبیر', 'سعد بن ابی وقاص', 'عبدالرحمن بن عوف', 'سلمان فارسی', 'ابوذر', 'ابوہریرہ', 'حمزہ', 'عمار', 'زید بن حارثہ', 'عمر', 'عثمان', 'علی', 'علي', 'حسن', 'حسین', 'فاطمہ', 'فاطمه', 'خدیجہ', 'عائشہ', 'عایشه',
    'آدم', 'ادم', 'نوح', 'ابراہیم', 'ابراهیم', 'اسماعیل', 'اسحاق', 'یعقوب', 'یوسف', 'موسی', 'موسیٰ', 'ہارون', 'داؤد', 'داود', 'سلیمان', 'یونس', 'ایوب', 'زکریا', 'یحیی', 'عیسی', 'عیسیٰ', 'مریم', 'لقمان', 'ادریس', 'ہود', 'صالح', 'شعیب', 'لوط',
    'انجیل', 'تورات', 'زبور', 'جنت', 'جہنم', 'دوزخ', 'شیطان', 'ابلیس', 'بسم', 'ان شاء', 'ماشاء', 'الحمد', 'استغفر', 'آمین'
  ].map(fold);
  // a whole Arabic-script word (or two-word name) in the text: letters around it end the match
  const AR_RE = new RegExp('(?:^|[^\\u0621-\\u06FF])(?:' + [...new Set(AR)].sort((a, b) => b.length - a.length).map(w => w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('|') + ')(?=$|[^\\u0621-\\u06FF])');
  const HONORIFIC = /[ﷺﷻﷲؐ-ؔ]|\(\s*(?:pbuh|saw|swt|ra|as)\s*\)/i;

  function isSacred(text) {
    const t = String(text == null ? '' : text);
    if (!t) return false;
    if (HONORIFIC.test(t) || QURAN_MARKS.test(t) || EN.test(t)) return true;
    return /[؀-ۿ]/.test(t) && AR_RE.test(fold(t));
  }

  /* ---- Page / chapter level (stricter than isSacred, so ordinary stories about a boy called Ali or a "holy" cow keep their games) ----
   * A page that carries any of this gets NO Games button: Allah, Muhammad (PBUH), other Prophets, the Companions, ayat, hadith, Quranic text. */
  // Quranic Unicode: honorific signs U+0610-061A, Quranic annotation marks U+06D6-06ED (incl. the ayah-end sign U+06DD and rub-el-hizb U+06DE),
  // extended Arabic Quranic marks U+08D3-08FF, ornate parentheses U+FD3E-FD3F, and the Allah / salla ligatures U+FDF0-FDFD (incl. salla-llahu)
  const QURAN_MARKS = /[\u0610-\u061A\u06D6-\u06ED\u08D3-\u08FF\uFD3E\uFD3F\uFDF0-\uFDFD]/;
  const HARAKAT = /[\u064B-\u0652\u0670]/g, ALETTER = /[\u0621-\u064A\u0671-\u06D3]/g;
  const STRICT_EN = new RegExp('\\b(?:' + [
    'allah', 'prophets?', 'prophethood', 'rasool', 'rasul', 'nabi', 'muhammad', 'mohammad', 'mohammed', 'muhammed', 'pbuh', 'peace be upon', 'quran', "qur'?an", 'koran', 'surah?', 'ayat', 'ayah',
    'hadith', 'hadees', 'ahadith', 'sahaba', 'sahabi', 'companions? of the prophet', 'caliphs?', 'khulafa', 'hazrat', 'syedna', 'sayyidina', 'ahl ?e ?bait', 'bismillah', 'alhamdulillah', 'subhanallah', 'mashallah', 'inshallah', 'astaghfirullah',
    'abu bakr', 'abu ubaidah', 'khalid bin walid', 'umar farooq', 'umar ibn', 'umar bin', 'usman ghani', 'uthman', 'ali ibn', 'ali bin', 'ali murtaza', 'abu hurairah', 'abu dharr', 'salman farsi', 'bilal ibn', 'bilal bin', 'talha', 'zubair', 'abdur rahman bin auf', 'zaid bin harith',
    'ibrahim', 'ismail', 'ishaq', 'yaqub', 'yusuf', 'musa', 'harun', 'dawood', 'dawud', 'sulaiman', 'yunus', 'ayub', 'zakariya', 'yahya', 'idris', 'luqman', 'jibrael', 'jibreel',
    'ka.?bah', 'kaaba', 'makkah', 'madinah', 'hijrah', 'hijra', 'miraj', 'ramadan', 'ramzan', 'hajj', 'umrah', 'namaz', 'zakat', 'zakah', 'tauheed', 'tawheed', 'tawhid', 'risalat', 'islam', 'islamic'
  ].join('|') + ')\\b', 'i');
  const STRICT_AR = [
    'الله', 'اللہ', 'لله', 'اللھ', 'رسول', 'نبی', 'نبي', 'انبیا', 'انبیاء', 'پیغمبر', 'پېغمبر', 'محمد', 'مصطفی', 'مصطفیٰ', 'آنحضرت', 'انحضرت', 'ﷺ', 'صلی اللہ', 'صلي الله', 'علیہ السلام', 'علیه السلام', 'رضی اللہ', 'رضي الله',
    'قرآن', 'قران', 'سورۃ', 'سورة', 'سوره', 'آیت', 'ایت', 'آیات', 'ایات', 'حدیث', 'حديث', 'احادیث', 'صحابہ', 'صحابی', 'صحابي', 'خلفا', 'خلیفہ', 'حضرت', 'سیدنا', 'اہل بیت', 'بسم', 'الحمد', 'سبحان', 'استغفر', 'ان شاء', 'ماشاء',
    'ابوبکر', 'ابو بکر', 'ابوعبیدہ', 'خالد بن ولید', 'عمر فاروق', 'عمر بن', 'عثمان', 'علی المرتضی', 'علی بن', 'ابوہریرہ', 'ابوذر', 'سلمان فارسی', 'بلال', 'طلحہ', 'زبیر', 'ابراہیم', 'اسماعیل', 'اسحاق', 'یعقوب', 'یوسف', 'موسی', 'موسیٰ', 'ہارون', 'داؤد', 'داود', 'سلیمان', 'یونس', 'ایوب', 'زکریا', 'یحیی', 'عیسی', 'عیسیٰ', 'ادریس', 'لقمان', 'جبرائیل', 'جبریل',
    'کعبہ', 'کعبه', 'مکہ', 'مکه', 'مدینہ', 'مدینه', 'ہجرت', 'معراج', 'رمضان', 'نماز', 'زکوۃ', 'زکوٰۃ', 'توحید', 'رسالت', 'اسلام', 'اسلامی'
  ].map(fold);
  const STRICT_AR_RE = new RegExp('(?:^|[^\\u0621-\\u06FF])(?:' + [...new Set(STRICT_AR)].sort((a, b) => b.length - a.length).map(w => w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('|') + ')(?=$|[^\\u0621-\\u06FF])');
  // fully vowelled Arabic (Quran, du'a, Arabic book lines): many harakat on many letters
  function vowelledArabic(t) { const h = (t.match(HARAKAT) || []).length; if (h < 25) return false; const l = (t.match(ALETTER) || []).length; return l > 0 && h / l > 0.3; }

  function isSacredPage(text) {
    const t = String(text == null ? '' : text);
    if (!t) return false;
    if (QURAN_MARKS.test(t) || STRICT_EN.test(t)) return true;
    if (!/[\u0600-\u06FF]/.test(t)) return false;
    return STRICT_AR_RE.test(fold(t)) || vowelledArabic(t);
  }
  // the one question every game surface asks: may this subject / page / item be shown inside a game?
  function isSacredContent(text, subject) { return noGames(subject) || isSacredPage(text) || isSacred(text); }

  // the text with every sentence (or line) that names something sacred taken out
  function stripSacred(text) {
    return String(text == null ? '' : text).split('\n').map(line => isSacred(line)
      ? line.split(/(?<=[.!?؟۔।])\s+/).filter(s => !isSacred(s)).join(' ')
      : line).filter(l => l.trim()).join('\n');
  }

  root.SBSacred = {noGames, isSacred, isSacredPage, isSacredContent, stripSacred, NO_GAMES, QURAN_MARKS, STRICT_EN, STRICT_AR_RE};
  if (typeof module !== 'undefined' && module.exports) module.exports = root.SBSacred;
})(typeof window !== 'undefined' ? window : globalThis);
