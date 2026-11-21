/* ======================================================================
 *  test_prep.js — Modern Test Preparation Procedure
 *  Exact workflow from TEST Preparation (Preparation tab):
 *  1. Cadres grid with search & category filters (PST, CT, SST, etc.)
 *  2. Government syllabus test setup modal with question types & percentages
 *  3. Active 10-per-page practice session with verified source, audio, instant feedback
 *  4. Exam results modal with scoring & accuracy
 * ====================================================================== */
(function () {
  'use strict';

  const ALL_TESTS = [
  {
    "id": "pst",
    "title": "PST",
    "fullName": "Primary School Teacher",
    "scale": "BPS-12 · ETEA / NTS",
    "emoji": "🏫",
    "color": "#0284c7"
  },
  {
    "id": "ct",
    "title": "CT",
    "fullName": "Certified Teacher",
    "scale": "BPS-15 · E&SE KPK",
    "emoji": "📜",
    "color": "#10b981"
  },
  {
    "id": "dm",
    "title": "DM",
    "fullName": "Drawing Master",
    "scale": "BPS-15 · Fine Arts & Visual Design",
    "emoji": "🎨",
    "color": "#f59e0b"
  },
  {
    "id": "pet",
    "title": "PET",
    "fullName": "Physical Education Teacher",
    "scale": "BPS-15 · Sports Sciences",
    "emoji": "🏃",
    "color": "#ec4899"
  },
  {
    "id": "tt",
    "title": "TT",
    "fullName": "Theology Teacher",
    "scale": "BPS-15 · Islamic Studies",
    "emoji": "🕌",
    "color": "#14b8a6"
  },
  {
    "id": "at",
    "title": "AT / Qari",
    "fullName": "Arabic Teacher & Qari",
    "scale": "BPS-15 · Tajweed & Nahw",
    "emoji": "📖",
    "color": "#8b5cf6"
  },
  {
    "id": "sst-bio",
    "title": "SST Bio/Chem",
    "fullName": "Secondary School Teacher (Bio/Chem)",
    "scale": "BPS-16 · KPK Science Cadre",
    "emoji": "🧬",
    "color": "#059669"
  },
  {
    "id": "sst-math",
    "title": "SST Math/Phy",
    "fullName": "Secondary School Teacher (Math/Phy)",
    "scale": "BPS-16 · KPK Science Cadre",
    "emoji": "📐",
    "color": "#2563eb"
  },
  {
    "id": "sst-gen",
    "title": "SST General",
    "fullName": "Secondary School Teacher (General)",
    "scale": "BPS-16 · Arts & Humanities",
    "emoji": "📚",
    "color": "#d97706"
  },
  {
    "id": "lecturer",
    "title": "Lecturer",
    "fullName": "College Lecturer / Subject Specialist",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🎓",
    "color": "#7c3aed"
  },
  {
    "id": "lecturer-maths",
    "title": "Lecturer Mathematics",
    "fullName": "College Lecturer (Mathematics)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "📐",
    "color": "#2563eb"
  },
  {
    "id": "lecturer-physics",
    "title": "Lecturer Physics",
    "fullName": "College Lecturer (Physics)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "⚛️",
    "color": "#4f46e5"
  },
  {
    "id": "lecturer-chemistry",
    "title": "Lecturer Chemistry",
    "fullName": "College Lecturer (Chemistry)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🧪",
    "color": "#0d9488"
  },
  {
    "id": "lecturer-zoology",
    "title": "Lecturer Zoology",
    "fullName": "College Lecturer (Zoology)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🦋",
    "color": "#ea580c"
  },
  {
    "id": "lecturer-botany",
    "title": "Lecturer Botany",
    "fullName": "College Lecturer (Botany)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🌿",
    "color": "#16a34a"
  },
  {
    "id": "lecturer-cs",
    "title": "Lecturer CS",
    "fullName": "College Lecturer (Computer Science)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🖥️",
    "color": "#0284c7"
  },
  {
    "id": "lecturer-english",
    "title": "Lecturer English",
    "fullName": "College Lecturer (English)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "📘",
    "color": "#9333ea"
  },
  {
    "id": "lecturer-urdu",
    "title": "Lecturer Urdu",
    "fullName": "College Lecturer (Urdu)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "✒️",
    "color": "#be185d"
  },
  {
    "id": "lecturer-history",
    "title": "Lecturer History",
    "fullName": "College Lecturer (History)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🏺",
    "color": "#b45309"
  },
  {
    "id": "lecturer-economics",
    "title": "Lecturer Economics",
    "fullName": "College Lecturer (Economics)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "📈",
    "color": "#059669"
  },
  {
    "id": "lecturer-statistics",
    "title": "Lecturer Statistics",
    "fullName": "College Lecturer (Statistics)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "📊",
    "color": "#0891b2"
  },
  {
    "id": "lecturer-islamiat",
    "title": "Lecturer Islamiyat",
    "fullName": "College Lecturer (Islamiyat)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🕌",
    "color": "#15803d"
  },
  {
    "id": "lecturer-pakstudies",
    "title": "Lecturer Pak Studies",
    "fullName": "College Lecturer (Pakistan Studies)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🇵🇰",
    "color": "#047857"
  },
  {
    "id": "lecturer-polsci",
    "title": "Lecturer Pol. Science",
    "fullName": "College Lecturer (Political Science)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🏛️",
    "color": "#475569"
  },
  {
    "id": "lecturer-pashto",
    "title": "Lecturer Pashto",
    "fullName": "College Lecturer (Pashto)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "📜",
    "color": "#a16207"
  },
  {
    "id": "lecturer-arabic",
    "title": "Lecturer Arabic",
    "fullName": "College Lecturer (Arabic)",
    "scale": "BPS-17 · KPPSC / FPSC",
    "emoji": "🔤",
    "color": "#7c2d12"
  },
  {
    "id": "mdcat",
    "title": "MDCAT",
    "fullName": "Medical & Dental College Admission Test",
    "scale": "PMDC / ETEA · MBBS / BDS Entrance",
    "emoji": "🩺",
    "color": "#e11d48"
  },
  {
    "id": "ecat",
    "title": "ECAT",
    "fullName": "Engineering College Admission Test",
    "scale": "UET / ETEA · Engineering Entrance",
    "emoji": "⚙️",
    "color": "#0891b2"
  },
  {
    "id": "computer-operator",
    "title": "Computer Operator",
    "fullName": "Computer Operator & IT Specialist",
    "scale": "BPS-16 · KPPSC / ETEA / Secretariat",
    "emoji": "💻",
    "color": "#0284c7"
  },
  {
    "id": "junior-clerk",
    "title": "Junior Clerk",
    "fullName": "Junior Clerk & Office Assistant",
    "scale": "BPS-11 · ETEA / NTS / District Cadre",
    "emoji": "⌨️",
    "color": "#64748b"
  },
  {
    "id": "pms-tehsildar",
    "title": "PMS / Tehsildar",
    "fullName": "Provincial Management & Tehsildar",
    "scale": "BPS-16/17 · KPPSC Screening",
    "emoji": "🏛️",
    "color": "#475569"
  }
];

  const CADRE_THEMES = {
  "pst": {
    "bg": "#fef9c3",
    "fg": "#854d0e",
    "icon": "🏫",
    "cat": "teaching"
  },
  "ct": {
    "bg": "#e0f2fe",
    "fg": "#0369a1",
    "icon": "👨‍🏫",
    "cat": "teaching"
  },
  "sst-gen": {
    "bg": "#fef3c7",
    "fg": "#b45309",
    "icon": "📚",
    "cat": "teaching"
  },
  "sst-math": {
    "bg": "#dcfce7",
    "fg": "#15803d",
    "icon": "📐",
    "cat": "teaching"
  },
  "sst-bio": {
    "bg": "#ecfdf5",
    "fg": "#047857",
    "icon": "🔬",
    "cat": "teaching"
  },
  "pet": {
    "bg": "#ffedd5",
    "fg": "#c2410c",
    "icon": "🏃",
    "cat": "teaching"
  },
  "dm": {
    "bg": "#fce7f3",
    "fg": "#9d174d",
    "icon": "🎨",
    "cat": "teaching"
  },
  "tt": {
    "bg": "#d1fae5",
    "fg": "#065f46",
    "icon": "🕌",
    "cat": "teaching"
  },
  "at": {
    "bg": "#ccfbf1",
    "fg": "#0f766e",
    "icon": "📖",
    "cat": "teaching"
  },
  "lecturer": {
    "bg": "#f1f5f9",
    "fg": "#1e293b",
    "icon": "🎓",
    "cat": "subject"
  },
  "mdcat": {
    "bg": "#fee2e2",
    "fg": "#b91c1c",
    "icon": "🩺",
    "cat": "other"
  },
  "ecat": {
    "bg": "#e0e7ff",
    "fg": "#4338ca",
    "icon": "⚙️",
    "cat": "other"
  },
  "computer-operator": {
    "bg": "#e0f2fe",
    "fg": "#0284c7",
    "icon": "💻",
    "cat": "other"
  },
  "junior-clerk": {
    "bg": "#fef3c7",
    "fg": "#d97706",
    "icon": "📋",
    "cat": "other"
  },
  "pms-tehsildar": {
    "bg": "#ede9fe",
    "fg": "#7c3aed",
    "icon": "⚖️",
    "cat": "other"
  }
};

  const TRACK_SYLLABUS_SECTIONS = {
    'pst': [
      { name: 'English', id: 'english', weight: 25, cats: ['eng'] },
      { name: 'General Science', id: 'science', weight: 25, cats: ['sci', 'phys', 'chem', 'bio'] },
      { name: 'Mathematics', id: 'maths', weight: 20, cats: ['math'] },
      { name: 'Urdu', id: 'urdu', weight: 10, cats: ['urdu'] },
      { name: 'Islamiyat', id: 'islamiat', weight: 10, cats: ['isl', 'nazira'] },
      { name: 'Social Studies', id: 'social', weight: 10, cats: ['sst', 'sstum', 'geo', 'gk'] }
    ],
    'ct': [
      { name: 'General Science', id: 'science', weight: 25, cats: ['sci', 'phys', 'chem', 'bio'] },
      { name: 'Mathematics', id: 'maths', weight: 25, cats: ['math'] },
      { name: 'English', id: 'english', weight: 20, cats: ['eng'] },
      { name: 'Social Studies & Pak Study', id: 'social', weight: 15, cats: ['sst', 'sstum', 'geo', 'gk', 'pakstudies'] },
      { name: 'Islamiyat', id: 'islamiat', weight: 15, cats: ['isl', 'nazira'] }
    ],
    'sst-bio': [
      { name: 'Biology', id: 'biology', weight: 40, cats: ['bio', 'sci'] },
      { name: 'Chemistry', id: 'chemistry', weight: 40, cats: ['chem', 'sci'] },
      { name: 'General Science', id: 'science', weight: 12, cats: ['sci'] },
      { name: 'English', id: 'english', weight: 8, cats: ['eng'] }
    ],
    'sst-math': [
      { name: 'Mathematics & Statistics', id: 'maths', weight: 40, cats: ['math'] },
      { name: 'Physics', id: 'physics', weight: 40, cats: ['phys', 'sci'] },
      { name: 'General Science', id: 'science', weight: 12, cats: ['sci'] },
      { name: 'English', id: 'english', weight: 8, cats: ['eng'] }
    ],
    'sst-gen': [
      { name: 'English', id: 'english', weight: 35, cats: ['eng'] },
      { name: 'Pakistan Studies', id: 'pakstudies', weight: 25, cats: ['sst', 'pakstudies'] },
      { name: 'History & Geography', id: 'social', weight: 20, cats: ['sst', 'sstum', 'geo', 'gk'] },
      { name: 'Islamiyat', id: 'islamiat', weight: 10, cats: ['isl', 'nazira'] },
      { name: 'Urdu', id: 'urdu', weight: 10, cats: ['urdu'] }
    ],
    'pet': [
      { name: 'Health & Physical Education', id: 'hpe', weight: 50, cats: ['sci'] },
      { name: 'Human Body & Science', id: 'science', weight: 25, cats: ['sci', 'bio'] },
      { name: 'English', id: 'english', weight: 25, cats: ['eng'] }
    ],
    'dm': [
      { name: 'Drawing & Art', id: 'drawing', weight: 40, cats: ['drawing'] },
      { name: 'Mathematics & Geometry', id: 'maths', weight: 20, cats: ['math'] },
      { name: 'English', id: 'english', weight: 20, cats: ['eng'] },
      { name: 'General Science', id: 'science', weight: 20, cats: ['sci'] }
    ],
    'tt': [
      { name: 'Quran (Mutalia / Nazira)', id: 'quran', weight: 35, cats: ['nazira', 'isl'] },
      { name: 'Islamiyat', id: 'islamiat', weight: 35, cats: ['isl'] },
      { name: 'Urdu', id: 'urdu', weight: 15, cats: ['urdu'] },
      { name: 'Arabic', id: 'arabic', weight: 15, cats: ['arabic'] }
    ],
    'at': [
      { name: 'Arabic', id: 'arabic', weight: 40, cats: ['arabic'] },
      { name: 'Quran (Mutalia / Nazira)', id: 'quran', weight: 40, cats: ['nazira', 'isl'] },
      { name: 'Islamiyat', id: 'islamiat', weight: 20, cats: ['isl'] }
    ],
    'lecturer': [
      { name: 'Subject Mastery', id: 'science', weight: 80, cats: ['sci', 'phys', 'chem', 'bio', 'math', 'comp'] },
      { name: 'English & Pedagogy', id: 'english', weight: 20, cats: ['eng'] }
    ]
  };

  const GOVT_SYLLABUS = {
    'pst': {
      summary: 'English: 25% | General Science: 25% | Mathematics: 20% | Urdu & Islamiyat: 20% | Social Studies: 10%',
      subjects: ['english', 'science', 'maths', 'urdu', 'islamiat', 'social']
    },
    'ct': {
      summary: 'General Science (Phy/Chem/Bio): 25% | Mathematics: 25% | English: 20% | Social Studies & Pak Study: 15% | Islamiyat: 15%',
      subjects: ['science', 'physics', 'chemistry', 'biology', 'maths', 'english', 'social', 'pakstudies', 'islamiat']
    },
    'sst-bio': {
      summary: 'Biology: 40% | Chemistry: 40% | General Science: 12% | English: 8%',
      subjects: ['biology', 'chemistry', 'science', 'english']
    },
    'sst-math': {
      summary: 'Mathematics & Statistics: 40% | Physics: 40% | General Science: 12% | English: 8%',
      subjects: ['maths', 'statistics', 'physics', 'science', 'english']
    },
    'sst-gen': {
      summary: 'English: 35% | Pakistan Studies: 25% | History & Geography: 20% | Islamiyat: 10% | Urdu: 10%',
      subjects: ['english', 'pakstudies', 'social', 'islamiat', 'urdu']
    },
    'pet': {
      summary: 'Health & Physical Education: 50% | Human Body Biology & Science: 25% | English: 25%',
      subjects: ['hpe', 'biology', 'science', 'english']
    },
    'dm': {
      summary: 'Drawing & Art: 40% | Geometry & Maths: 20% | English: 20% | General Science: 20%',
      subjects: ['drawing', 'maths', 'english', 'science']
    },
    'tt': {
      summary: 'Quran (Mutalia/Nazira): 35% | Islamiyat & Islamic Studies: 35% | Urdu: 15% | Arabic: 15%',
      subjects: ['quran', 'islamiat', 'urdu', 'arabic']
    },
    'at': {
      summary: 'Arabic: 40% | Quran: 40% | Islamiyat: 20%',
      subjects: ['arabic', 'quran', 'islamiat']
    },
    'lecturer': {
      summary: 'Subject Mastery: 80% | English & Pedagogy: 20%',
      subjects: ['physics', 'chemistry', 'biology', 'maths', 'english', 'computer']
    }
  };

  let selectedTrackId = 'pst';
  let selectedTrackTitle = 'PST';
  let examQuestions = [];
  let examCurrentPage = 0;
  const MCQS_PER_PAGE = 10;
  let examUserAnswers = {};
  let examTimerSeconds = 1800;
  let examTimerInterval = null;
  let bankLoadingPromise = null;

  function loadBank() {
    if (window.SB_MCQ_BANK && window.SB_MCQ_BANK.items && window.SB_MCQ_BANK.items.length) {
      return Promise.resolve(window.SB_MCQ_BANK.items);
    }
    if (bankLoadingPromise) return bankLoadingPromise;
    bankLoadingPromise = new Promise(resolve => {
      const s = document.createElement('script');
      s.src = 'js/test_prep_bank.js?v=' + Date.now();
      s.onload = () => resolve((window.SB_MCQ_BANK && window.SB_MCQ_BANK.items) || []);
      s.onerror = () => resolve([]);
      document.head.appendChild(s);
    });
    return bankLoadingPromise;
  }

  function escapeHtml(str) {
    if (!str) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  function escapeAttr(str) {
    return escapeHtml(str);
  }

  function getQuestionHighlightTerm(q) {
    if (!q) return '';
    if (q.options && q.answer != null && q.options[q.answer]) {
      return q.options[q.answer];
    }
    return q.topic || '';
  }

  window.filterCadreCategory = function (cat, btn) {
    document.querySelectorAll('.cadre-pill').forEach(b => b.classList.remove('active'));
    if (btn) btn.classList.add('active');
    const cards = document.querySelectorAll('.test-card-modern');
    cards.forEach(c => {
      const cardCat = c.getAttribute('data-cat') || 'other';
      if (cat === 'all' || cardCat === cat) {
        c.style.display = 'flex';
      } else {
        c.style.display = 'none';
      }
    });
  };

  window.filterTests = function () {
    const q = (document.getElementById('prepSearch')?.value || '').toLowerCase().trim();
    const cards = document.querySelectorAll('.test-card-modern');
    cards.forEach(c => {
      const title = (c.getAttribute('data-title') || '').toLowerCase();
      const full = (c.getAttribute('data-full') || '').toLowerCase();
      if (!q || title.includes(q) || full.includes(q)) {
        c.style.display = 'flex';
      } else {
        c.style.display = 'none';
      }
    });
  };

  window.openTestConfig = function (trackId, title, scale) {
    selectedTrackId = trackId;
    selectedTrackTitle = title;
    // Preload bank in background immediately on modal open
    loadBank();

    const titleEl = document.getElementById('cfgTestTitle');
    const scaleEl = document.getElementById('cfgTestScale');
    const heroTitleEl = document.getElementById('cfgHeroTitle');
    const heroBadgeEl = document.getElementById('cfgHeroBadge');
    const emojiEl = document.getElementById('cfgModalEmoji');

    if (titleEl) titleEl.textContent = `${title} Test Setup`;
    if (scaleEl) scaleEl.textContent = scale || 'Official KPK / ETEA Cadre';
    if (heroTitleEl) heroTitleEl.textContent = `${title} Mastery Hub`;
    if (heroBadgeEl) heroBadgeEl.textContent = scale || 'ETEA / NTS Official Cadre';

    const theme = CADRE_THEMES[trackId] || { icon: '📝' };
    if (emojiEl) emojiEl.textContent = theme.icon;

    const sGov = GOVT_SYLLABUS[trackId] || {
      summary: 'General Science, English, Mathematics, and General Knowledge weighted per official guidelines.',
      subjects: ['english', 'science', 'maths']
    };
    const sumEl = document.getElementById('govSyllabusSummary');
    if (sumEl) sumEl.textContent = sGov.summary;

    const availableSubjects = [
      { id: 'english', label: 'English' },
      { id: 'science', label: 'General Science' },
      { id: 'maths', label: 'Mathematics' },
      { id: 'physics', label: 'Physics' },
      { id: 'chemistry', label: 'Chemistry' },
      { id: 'biology', label: 'Biology' },
      { id: 'urdu', label: 'Urdu' },
      { id: 'islamiat', label: 'Islamiyat' },
      { id: 'pakstudies', label: 'Pakistan Studies' },
      { id: 'social', label: 'Social Studies / History' },
      { id: 'computer', label: 'Computer Science' },
      { id: 'quran', label: 'Quran (Mutalia/Nazira)' },
      { id: 'arabic', label: 'Arabic' },
      { id: 'hpe', label: 'Health & Physical Education' },
      { id: 'drawing', label: 'Drawing & Visual Art' }
    ];

    const subjectMeta = {
      'english': { icon: '📖', weight: '25%' },
      'science': { icon: '🔬', weight: '25%' },
      'maths': { icon: '📐', weight: '20%' },
      'physics': { icon: '⚡', weight: '15%' },
      'chemistry': { icon: '🧪', weight: '15%' },
      'biology': { icon: '🧬', weight: '20%' },
      'urdu': { icon: '🇵🇰', weight: '10%' },
      'islamiat': { icon: '🕌', weight: '10%' },
      'pakstudies': { icon: '🇵🇰', weight: '10%' },
      'social': { icon: '🌍', weight: '10%' },
      'computer': { icon: '💻', weight: '15%' },
      'quran': { icon: '📖', weight: '15%' },
      'arabic': { icon: '📜', weight: '15%' },
      'hpe': { icon: '🏃', weight: '15%' },
      'drawing': { icon: '🎨', weight: '15%' }
    };

    const grid = document.getElementById('cfgSubjectsGrid');
    if (grid) {
      grid.innerHTML = availableSubjects.map(s => {
        const isDefaultChecked = sGov.subjects.includes(s.id);
        const meta = subjectMeta[s.id] || { icon: '📘', weight: '10%' };
        return `
          <label class="subject-chip-card">
            <input type="checkbox" name="cfgSubject" value="${s.id}" ${isDefaultChecked ? 'checked' : ''}>
            <div class="subject-chip-content">
              <span class="subject-icon-box">${meta.icon}</span>
              <span class="subject-name">${s.label}</span>
              <span class="subject-weight-tag">${meta.weight}</span>
            </div>
          </label>
        `;
      }).join('');
    }

    const modal = document.getElementById('testConfigModal');
    if (modal) modal.classList.add('active');
  };

  window.closeTestConfig = function () {
    const modal = document.getElementById('testConfigModal');
    if (modal) modal.classList.remove('active');
  };

  function checkSubjectMatch(cat, subId) {
    if (!cat) return false;
    const c = cat.toLowerCase().trim();
    const s = (subId || '').toLowerCase().trim();
    if (s === 'english' || s === 'eng') return c === 'eng';
    if (s === 'science' || s === 'general science' || s === 'general_science' || s === 'sci') return c === 'sci';
    if (s === 'maths' || s === 'mathematics' || s === 'math') return c === 'math';
    if (s === 'physics' || s === 'phys') return c === 'sci' || c === 'phys';
    if (s === 'chemistry' || s === 'chem') return c === 'sci' || c === 'chem';
    if (s === 'biology' || s === 'bio') return c === 'sci' || c === 'bio';
    if (s === 'urdu') return c === 'urdu';
    if (s === 'pashto') return c === 'pashto';
    if (s === 'islamiat' || s === 'islamiyat' || s === 'isl') return c === 'isl' || c === 'nazira';
    if (s === 'quran' || s === 'nazira') return c === 'nazira' || c === 'isl';
    if (s === 'arabic') return c === 'arabic';
    if (s === 'pakstudies' || s === 'pakistan studies' || s === 'social' || s === 'social studies' || s === 'history') {
      return c === 'sst' || c === 'sstum' || c === 'geo' || c === 'gk';
    }
    if (s === 'computer' || s === 'computer science' || s === 'comp') return c === 'comp';
    if (s === 'drawing' || s === 'art') return c === 'drawing';
    if (s === 'hpe') return c === 'sci' || c === 'bio';
    if (s === 'gk') return c === 'gk' || c === 'sst';
    return c === s || c.includes(s) || s.includes(c);
  }

  function isLanguageSubject(str) {
    if (!str) return false;
    const s = String(str).toLowerCase();
    return s.includes('eng') || s.includes('urdu') || s.includes('pashto') || s.includes('arabic') || s.includes('arabi') || s.includes('english');
  }

  function isGrammarOrVocabQuestion(q) {
    if (!q) return false;
    const topic = (q.topic || '').toLowerCase();
    const cat = (q.category || '').toLowerCase();
    const qText = (q.q || '').toLowerCase();
    const urduText = (q.urdu || '');

    const vocabIndicators = [
      'meaning of word', 'meaning of words', 'word meaning', 'word meanings',
      'vocabulary', 'words-opposites', 'words-similars', 'words-use',
      'opposites', 'antonym', 'synonym', 'grammar', 'grammatical',
      'part of speech', 'parts of speech', 'tenses', 'preposition', 'punctuation',
      'الفاظ معنی', 'الفاظ متضاد', 'الفاظ مترادف', 'الفاظ استعمال', 'واحد جمع', 'مذکر مونث', 'قواعد'
    ];
    if (vocabIndicators.some(vi => topic.includes(vi) || cat.includes(vi))) return true;

    if (
      qText.includes('meaning of') ||
      qText.includes('what is the meaning') ||
      qText.includes('means in urdu') ||
      qText.includes('means in english') ||
      qText.includes('which part of speech') ||
      qText.includes('is an example of noun') ||
      qText.includes('is an example of verb') ||
      qText.includes('synonym of') ||
      qText.includes('antonym of') ||
      qText.includes('opposite of') ||
      urduText.includes('کا اردو میں کیا معنی') ||
      urduText.includes('کا معنی کیا ہے') ||
      urduText.includes('کا مطلب کیا ہے') ||
      urduText.includes('کا متضاد کیا ہے') ||
      urduText.includes('کا مترادف کیا ہے')
    ) return true;

    return false;
  }

  window.openExactBookReader = function (subjectId, subjectName, clsNum, chapterNum, targetPage, highlightTerm, topicName) {
    if (!subjectId || subjectId === 'undefined') {
      const catCode = (subjectName || 'urdu').toLowerCase().slice(0, 3);
      subjectId = `cls${clsNum || 1}-${catCode}`;
    }
    const chapterIdx = Math.max(0, parseInt(chapterNum || 1) - 1);
    const readerUrl = `book/${subjectId}/${chapterIdx}?targetPage=${encodeURIComponent(targetPage || 1)}&highlight=${encodeURIComponent(highlightTerm || '')}&cls=${encodeURIComponent(clsNum || 9)}&title=${encodeURIComponent(subjectName || '')}&topic=${encodeURIComponent(topicName || '')}`;
    window.open(readerUrl, '_blank');
  };

  function startExamTimer() {
    if (examTimerInterval) clearInterval(examTimerInterval);
    const hoursSelect = document.getElementById('cfgHours');
    const selectedDurationMin = hoursSelect ? parseInt(hoursSelect.value, 10) : 30;
    examTimerSeconds = (selectedDurationMin || 30) * 60;
    updateTimerDisplay();

    examTimerInterval = setInterval(() => {
      if (examTimerSeconds > 0) {
        examTimerSeconds--;
        updateTimerDisplay();
      } else {
        clearInterval(examTimerInterval);
        showExamResults();
      }
    }, 1000);
  }

  function updateTimerDisplay() {
    const mins = Math.floor(examTimerSeconds / 60);
    const secs = examTimerSeconds % 60;
    const str = `⏱️ ${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
    const timerEl = document.getElementById('examLiveTimer');
    if (timerEl) timerEl.textContent = str;
  }

  window.startConfiguredExam = function () {
    window.closeTestConfig();
    loadBank().then(bank => {
      const diffRadio = document.querySelector('input[name="cfgDifficulty"]:checked');
      const diff = diffRadio ? diffRadio.value : 'easy_hard';
      const includeStory = document.getElementById('cfgIncludeStory') ? document.getElementById('cfgIncludeStory').checked : true;
      const countVal = document.getElementById('cfgTotalCount') ? document.getElementById('cfgTotalCount').value : '30';

      const checkedSubjects = Array.from(document.querySelectorAll('input[name="cfgSubject"]:checked')).map(el => el.value);

      let trackSections = TRACK_SYLLABUS_SECTIONS[selectedTrackId] || TRACK_SYLLABUS_SECTIONS['pst'];
      if (checkedSubjects.length > 0) {
        const filteredSections = trackSections.filter(sec => {
          return checkedSubjects.some(sub => checkSubjectMatch(sec.id, sub) || sec.cats.some(c => checkSubjectMatch(c, sub)));
        });
        if (filteredSections.length > 0) {
          trackSections = filteredSections;
        } else {
          trackSections = checkedSubjects.map(sub => ({
            name: sub.charAt(0).toUpperCase() + sub.slice(1),
            id: sub,
            weight: 10,
            cats: [sub]
          }));
        }
      }

      const totalTargetCount = (countVal === '4000' || countVal === 'all') ? 4000 : (parseInt(countVal, 10) || 30);
      const isUnlimited = (countVal === '4000' || countVal === 'all');

      const totalWeight = trackSections.reduce((acc, s) => acc + s.weight, 0) || 1;
      const quotas = [];
      let sumQuota = 0;

      trackSections.forEach(sec => {
        let qCount = isUnlimited ? 99999 : Math.round(totalTargetCount * (sec.weight / totalWeight));
        if (qCount < 1 && totalTargetCount >= trackSections.length) qCount = 1;
        quotas.push(qCount);
        sumQuota += qCount;
      });

      if (!isUnlimited) {
        let diffQuota = totalTargetCount - sumQuota;
        while (diffQuota !== 0) {
          if (diffQuota > 0) {
            quotas[0]++;
            diffQuota--;
          } else {
            const maxIdx = quotas.indexOf(Math.max(...quotas));
            if (quotas[maxIdx] > 1) {
              quotas[maxIdx]--;
              diffQuota++;
            } else break;
          }
        }
      }

      const storyKeywords = ['طوطا', 'طوطے', 'بانو', 'چڑیا', 'سبق', 'کہانی', 'نظم', 'شاعر', 'کردار', 'carrot', 'tortoise', 'hare', 'story', 'lesson', 'comprehension'];
      const finalQueue = [];

      trackSections.forEach((sec, sIdx) => {
        const quota = quotas[sIdx];
        if (quota <= 0) return;

        let secPool = bank.filter(q => sec.cats.some(c => checkSubjectMatch(q.category, c)));

        const isLangSec = isLanguageSubject(sec.id) || sec.cats.some(c => isLanguageSubject(c));
        if (!isLangSec) {
          secPool = secPool.filter(q => !isGrammarOrVocabQuestion(q));
        }

        if (!includeStory) {
          const noStory = secPool.filter(q => {
            const text = ((q.q || '') + ' ' + (q.urdu || '') + ' ' + (q.topic || '')).toLowerCase();
            return !storyKeywords.some(kw => text.includes(kw));
          });
          if (noStory.length > 0) secPool = noStory;
        }

        if (!secPool.length) return;

        let exercisePool = secPool.filter(q => !q.isSlo && q.type !== 'slo');
        let sloPool = secPool.filter(q => q.isSlo || q.type === 'slo');

        const sortFn = (a, b) => {
          if (diff === 'easy_hard') return ((a.cls || 1) - (b.cls || 1)) || ((a.chapter || 1) - (b.chapter || 1)) || ((a.id || 0) - (b.id || 0));
          if (diff === 'hard_easy') return ((b.cls || 1) - (a.cls || 1)) || ((b.chapter || 1) - (a.chapter || 1)) || ((b.id || 0) - (a.id || 0));
          return Math.random() - 0.5;
        };

        exercisePool.sort(sortFn);
        sloPool.sort(sortFn);

        const sectionPicked = [];
        let preferExercise = (Math.random() < 0.5);

        while (sectionPicked.length < quota && (exercisePool.length > 0 || sloPool.length > 0)) {
          let chosen = null;
          if (exercisePool.length > 0 && sloPool.length > 0) {
            chosen = preferExercise ? exercisePool.shift() : sloPool.shift();
            preferExercise = !preferExercise;
          } else if (exercisePool.length > 0) {
            chosen = exercisePool.shift();
          } else if (sloPool.length > 0) {
            chosen = sloPool.shift();
          }
          if (chosen && !sectionPicked.some(x => x.id === chosen.id && x.category === chosen.category)) {
            sectionPicked.push(chosen);
          }
        }

        finalQueue.push(...sectionPicked);
      });

      examQuestions = finalQueue;
      if (!examQuestions.length) {
        examQuestions = bank.slice(0, totalTargetCount);
      }

      examCurrentPage = 0;
      examUserAnswers = {};

      const secPrep = document.getElementById('secPrep');
      const secExam = document.getElementById('secExam');
      if (secPrep) secPrep.style.display = 'none';
      if (secExam) secExam.style.display = 'block';

      startExamTimer();
      const trackTitleEl = document.getElementById('examTrackTitle');
      if (trackTitleEl) trackTitleEl.textContent = `${selectedTrackTitle} Practice`;

      const exCount = examQuestions.filter(q => !q.isSlo).length;
      const sloCount = examQuestions.filter(q => q.isSlo).length;
      const seqStr = trackSections.map(s => `${s.name} (${s.weight}%)`).join(' → ');
      const subEl = document.getElementById('examTrackSub');
      if (subEl) subEl.textContent = `Target: ${examQuestions.length} Questions (${exCount} Exercise • ${sloCount} SLO Conceptual) • Syllabus Order: ${seqStr}`;

      updateExamStatsPill();
      render10McqsPage();

      if (secExam) secExam.scrollIntoView({ behavior: 'smooth' });
    });
  };

  function render10McqsPage() {
    const container = document.getElementById('mcqPageContainer');
    if (!container) return;
    const startIdx = examCurrentPage * MCQS_PER_PAGE;
    const endIdx = Math.min(startIdx + MCQS_PER_PAGE, examQuestions.length);
    const totalPages = Math.ceil(examQuestions.length / MCQS_PER_PAGE) || 1;

    const pageIndicatorText = `Page ${examCurrentPage + 1} of ${totalPages} (${startIdx + 1}–${endIdx} of ${examQuestions.length})`;
    const p1 = document.getElementById('pageIndicator');
    const p2 = document.getElementById('pageIndicatorBottom');
    if (p1) p1.textContent = pageIndicatorText;
    if (p2) p2.textContent = pageIndicatorText;

    const btnPrev = document.getElementById('btnExamPrev');
    if (btnPrev) btnPrev.disabled = (examCurrentPage === 0);

    const nextLabel = (examCurrentPage === totalPages - 1) ? 'Finish Practice ✓' : 'Next 10 Questions';
    const btnNextTextEl = document.getElementById('btnExamNextText');
    if (btnNextTextEl) {
      btnNextTextEl.textContent = nextLabel;
    } else {
      const btnNext = document.getElementById('btnExamNext');
      if (btnNext) btnNext.textContent = (examCurrentPage === totalPages - 1) ? 'Finish Practice ✓' : 'Next 10 →';
    }

    let html = '';
    for (let i = startIdx; i < endIdx; i++) {
      const q = examQuestions[i];
      const selected = examUserAnswers[i];
      const answered = (selected !== undefined);
      const chapterName = `Unit ${q.chapter || 1}`;
      const topicName = q.topic || 'Curriculum Exercises';
      const pageNum = q.page || 15;
      const subCat = (q.category || 'general').toLowerCase();

      let subjectLabel = 'General';
      let subjectEmoji = '📘';
      if (subCat.includes('sci')) { subjectLabel = 'General Science'; subjectEmoji = '🔬'; }
      else if (subCat.includes('math')) { subjectLabel = 'Mathematics'; subjectEmoji = '📐'; }
      else if (subCat.includes('eng')) { subjectLabel = 'English Grammar'; subjectEmoji = '📖'; }
      else if (subCat.includes('urdu')) { subjectLabel = 'Urdu Adab / Qawaid'; subjectEmoji = '🇵🇰'; }
      else if (subCat.includes('pashto')) { subjectLabel = 'Pashto'; subjectEmoji = '🇵🇰'; }
      else if (subCat.includes('isl') || subCat.includes('nazira')) { subjectLabel = 'Islamiyat / Seerah'; subjectEmoji = '🕌'; }
      else if (subCat.includes('arabic')) { subjectLabel = 'Arabic'; subjectEmoji = '📜'; }
      else if (subCat.includes('comp')) { subjectLabel = 'Computer / ICT'; subjectEmoji = '💻'; }
      else if (subCat.includes('sst') || subCat.includes('gk') || subCat.includes('geo')) { subjectLabel = 'Social Studies / GK'; subjectEmoji = '🌍'; }
      else if (subCat.includes('drawing')) { subjectLabel = 'Art / SLO Drill'; subjectEmoji = '🎨'; }

      let cognitiveLevel = '💡 Conceptual Understanding';
      let diffClass = 'q-diff-concept';
      if (q.cls <= 2) {
        cognitiveLevel = '⭐ Knowledge (SLO Recall)';
        diffClass = 'q-diff-knowledge';
      } else if (subCat.includes('math') || subCat.includes('sci')) {
        cognitiveLevel = '🔥 Analytical / Problem Solving';
        diffClass = 'q-diff-problem';
      }

      const highlightTerm = getQuestionHighlightTerm(q);

      html += `
        <div class="mcq-card-item subject-${subCat}" id="mcq-card-${i}">
          <div class="q-cadre-header">
            <div class="q-cadre-tag">
              <span class="q-cadre-icon">🎯</span>
              <span class="q-cadre-text">${selectedTrackTitle ? selectedTrackTitle + ' Syllabus Verified' : 'ETEA / NTS Syllabus Verified'} • KP Textbook Board</span>
            </div>
            <div style="display:flex; align-items:center; gap:6px; flex-wrap:wrap;">
              ${q.isSlo || q.type === 'slo' ? `
                <span class="q-type-badge q-type-slo" style="background:#ecfdf5; color:#047857; border:1.5px solid #a7f3d0; font-weight:800; padding:2px 8px; border-radius:6px; font-size:0.75rem;">
                  🎯 SLO Conceptual
                </span>
              ` : `
                <span class="q-type-badge q-type-exercise" style="background:#eff6ff; color:#1d4ed8; border:1.5px solid #bfdbfe; font-weight:800; padding:2px 8px; border-radius:6px; font-size:0.75rem;">
                  📘 Textbook Exercise
                </span>
              `}
              <div class="q-difficulty-pill ${diffClass}">
                ${cognitiveLevel}
              </div>
            </div>
          </div>

          <div class="q-source-appointed-bar">
            <span class="source-pin">📍</span>
            <strong style="color:#0f172a;">Appointed Source:</strong>
            <span>Class ${q.cls || 9} ${subjectLabel} • ${chapterName} • <strong>Page ${pageNum}</strong> (${topicName})</span>
            ${highlightTerm ? `<span class="appointed-term-pill" title="Exact textbook place appointed">“${escapeHtml(highlightTerm)}”</span>` : ''}
          </div>

          <div class="q-meta-strip">
            <div style="display:flex; align-items:center; gap:0.5rem; flex-wrap:wrap;">
              <span class="q-num-badge">Q.${i + 1}</span>
              <span class="q-subject-pill pill-${subCat}">
                ${subjectEmoji} ${subjectLabel}
              </span>
              <span class="q-hierarchy-badge">
                Class ${q.cls || 9} › ${chapterName} › ${topicName}
              </span>
            </div>
            <div class="q-actions-group">
              <button class="btn-tts" onclick="speakQuestion(${i})" title="Listen to question">
                🔊 Listen
              </button>
              <button class="btn-study-topic" onclick="openExactBookReader('${q.subjectId}', '${escapeAttr(q.category)}', ${q.cls || 9}, ${q.chapter || 1}, ${pageNum}, '${escapeAttr(highlightTerm)}', '${escapeAttr(topicName)}')">
                📖 Study Unit
              </button>
              <button class="btn-verify-textbook" onclick="openExactBookReader('${q.subjectId}', '${escapeAttr(q.category)}', ${q.cls || 9}, ${q.chapter || 1}, ${pageNum}, '${escapeAttr(highlightTerm)}', '${escapeAttr(topicName)}')">
                📍 Page ${pageNum} (Appoint Source) →
              </button>
            </div>
          </div>

          <div class="mcq-q-title">${q.q}</div>
          ${q.urdu ? `<div class="mcq-urdu-text">${q.urdu}</div>` : ''}

          <div class="mcq-opt-list">
            ${(q.options || []).map((opt, optIdx) => {
              let optClass = 'opt-box';
              let statusTag = '';
              if (answered) {
                optClass += ' locked';
                if (optIdx === q.answer) {
                  optClass += ' correct';
                  statusTag = `<span class="opt-status-tag tag-correct">✓ Correct Answer</span>`;
                } else if (selected === optIdx) {
                  optClass += ' wrong';
                  statusTag = `<span class="opt-status-tag tag-wrong">✗ Your Choice</span>`;
                }
              }
              const letter = String.fromCharCode(65 + optIdx);
              const badgeContent = (answered && optIdx === q.answer) ? '✓' : (answered && selected === optIdx && optIdx !== q.answer) ? '✗' : letter;
              return `
                <div class="${optClass}" onclick="answerMcqInPage(${i}, ${optIdx})">
                  <span class="opt-badge opt-badge-${optIdx}">${badgeContent}</span>
                  <span style="flex:1;">${opt}</span>
                  ${statusTag}
                </div>
              `;
            }).join('')}
          </div>

          <div class="explanation-box" style="display: ${answered && q.explanation ? 'block' : 'none'};">
            <strong>💡 Solution & Reference:</strong> ${q.explanation || 'Verified against KP Textbook Board official curriculum standards.'}
          </div>
        </div>
      `;
    }
    container.innerHTML = html;
  }

  window.speakQuestion = function (idx) {
    if (!('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const q = examQuestions[idx];
    if (!q) return;
    const textToSpeak = q.urdu || q.q || '';
    const utt = new SpeechSynthesisUtterance(textToSpeak);
    const isUrdu = /[؀-ۿ]/.test(textToSpeak);
    utt.lang = isUrdu ? 'ur-PK' : 'en-US';
    utt.rate = 0.95;
    window.speechSynthesis.speak(utt);
  };

  window.answerMcqInPage = function (qIndex, optIndex) {
    if (examUserAnswers[qIndex] !== undefined) return;
    examUserAnswers[qIndex] = optIndex;
    const q = examQuestions[qIndex];
    if (!q) return;
    const isCorrect = (optIndex === q.answer);

    const card = document.getElementById(`mcq-card-${qIndex}`);
    if (card) {
      const optButtons = card.querySelectorAll('.opt-box');
      optButtons.forEach((btn, idx) => {
        btn.classList.add('locked');
        const badge = btn.querySelector('.opt-badge');
        if (idx === q.answer) {
          btn.classList.add('correct');
          if (badge) badge.textContent = '✓';
          if (!btn.querySelector('.tag-correct')) {
            const tag = document.createElement('span');
            tag.className = 'opt-status-tag tag-correct';
            tag.textContent = '✓ Correct Answer';
            btn.appendChild(tag);
          }
        } else if (idx === optIndex && !isCorrect) {
          btn.classList.add('wrong');
          if (badge) badge.textContent = '✗';
          if (!btn.querySelector('.tag-wrong')) {
            const tag = document.createElement('span');
            tag.className = 'opt-status-tag tag-wrong';
            tag.textContent = '✗ Your Choice';
            btn.appendChild(tag);
          }
        }
      });

      const exp = card.querySelector('.explanation-box');
      if (exp && q.explanation) {
        exp.style.display = 'block';
      }
    }

    updateExamStatsPill();
  };

  function updateExamStatsPill() {
    const answeredKeys = Object.keys(examUserAnswers);
    const answeredCount = answeredKeys.length;
    let correctCount = 0;
    answeredKeys.forEach(k => {
      const q = examQuestions[k];
      if (q && examUserAnswers[k] === q.answer) correctCount++;
    });

    const accuracy = answeredCount > 0 ? Math.round((correctCount / answeredCount) * 100) : 0;
    const s1 = document.getElementById('examLiveScore');
    const s2 = document.getElementById('examLiveAccuracy');
    const s3 = document.getElementById('examLiveProgress');
    if (s1) s1.textContent = `⭐ Score: ${correctCount} / ${answeredCount}`;
    if (s2) s2.textContent = `📊 Accuracy: ${accuracy}%`;
    if (s3) s3.textContent = `🚀 Answered: ${answeredCount} / ${examQuestions.length}`;
  }

  window.prevExamPage = function () {
    if (examCurrentPage > 0) {
      examCurrentPage--;
      render10McqsPage();
      const s = document.getElementById('secExam');
      if (s) s.scrollIntoView({ behavior: 'smooth' });
    }
  };

  window.nextExamPage = function () {
    const totalPages = Math.ceil(examQuestions.length / MCQS_PER_PAGE);
    if (examCurrentPage < totalPages - 1) {
      examCurrentPage++;
      render10McqsPage();
      const s = document.getElementById('secExam');
      if (s) s.scrollIntoView({ behavior: 'smooth' });
    } else {
      showExamResults();
    }
  };

  function showExamResults() {
    if (examTimerInterval) clearInterval(examTimerInterval);
    const answeredKeys = Object.keys(examUserAnswers);
    let correctCount = 0;
    answeredKeys.forEach(k => {
      const q = examQuestions[k];
      if (q && examUserAnswers[k] === q.answer) correctCount++;
    });
    const total = examQuestions.length || 1;
    const pct = Math.round((correctCount / total) * 100);

    const pEl = document.getElementById('resScorePct');
    const cEl = document.getElementById('resScoreCount');
    const pcEl = document.getElementById('resPillCorrect');
    const pwEl = document.getElementById('resPillWrong');
    const cadreEl = document.getElementById('resCadreName');

    if (pEl) pEl.textContent = `${pct}%`;
    if (cEl) cEl.textContent = `${correctCount} / ${total} Correct`;
    if (pcEl) pcEl.textContent = `✅ ${correctCount} Correct`;
    if (pwEl) pwEl.textContent = `❌ ${total - correctCount} Incorrect`;
    if (cadreEl) cadreEl.textContent = `${selectedTrackTitle} Official Curriculum Test`;

    const m = document.getElementById('examResultsModal');
    if (m) m.classList.add('active');
  }

  window.closeExamResults = function () {
    const m = document.getElementById('examResultsModal');
    if (m) m.classList.remove('active');
  };

  window.exitExam = function () {
    if (examTimerInterval) clearInterval(examTimerInterval);
    const secExam = document.getElementById('secExam');
    const secPrep = document.getElementById('secPrep');
    if (secExam) secExam.style.display = 'none';
    if (secPrep) {
      secPrep.style.display = 'block';
      secPrep.scrollIntoView({ behavior: 'smooth' });
    }
  };

  window.renderModernTestPrep = function (mountEl) {
    if (!mountEl) mountEl = document.getElementById('page-content') || document.querySelector('.main-content');
    if (!mountEl) return;

    // Load bank in advance
    loadBank();

    const cadreThemes = CADRE_THEMES;

    mountEl.innerHTML = `
      <div class="testprep-app-container" style="max-width:1200px; margin:0 auto; padding:0.5rem 1rem 4rem;">
        <!-- TAB 2: PREPARATION (Modern 12-Screen Design UI) -->
        <section id="secPrep" style="display: block;">
          <!-- Search & Category Filters (Screen 1 & 2) -->
          <div class="prep-header-controls">
            <div class="prep-search-bar">
              <span class="prep-search-icon">🔍</span>
              <input type="text" id="prepSearch" placeholder="Search test, subject or topic..." oninput="filterTests()">
            </div>

            <div class="cadre-filter-pills">
              <button class="cadre-pill active" onclick="filterCadreCategory('all', this)">All Tests</button>
              <button class="cadre-pill" onclick="filterCadreCategory('teaching', this)">Teaching Cadres</button>
              <button class="cadre-pill" onclick="filterCadreCategory('subject', this)">Subject Specialists</button>
              <button class="cadre-pill" onclick="filterCadreCategory('other', this)">Other Govt.</button>
            </div>
          </div>

          <!-- Modern Cadre Cards Grid (Screen 1 & 2) -->
          <div class="prep-grid-modern" id="prepGrid">
            ${ALL_TESTS.map(t => {
              const tid = String(t.id || '').toLowerCase();
              const theme = cadreThemes[tid] || { bg: '#f1f5f9', fg: '#334155', icon: (t.emoji || '📝'), cat: 'other' };
              return `
                <div class="test-card-modern" data-cat="${theme.cat}" data-title="${String(t.title || '').toLowerCase()}" data-full="${String(t.fullName || '').toLowerCase()}" onclick="openTestConfig('${t.id}', '${t.title}', '${t.scale}')">
                  <div class="card-icon-box" style="background: ${theme.bg}; color: ${theme.fg};">
                    ${theme.icon}
                  </div>
                  <div class="card-text-box">
                    <div class="card-cadre-title">${t.title}</div>
                    <div class="card-cadre-full">${t.fullName}</div>
                    <div class="card-cadre-scale">${t.scale}</div>
                  </div>
                  <div class="card-arrow-chevron">›</div>
                </div>
              `;
            }).join('')}
          </div>

          <!-- Quick Action Navigation Row (Screen 1) -->
          <div class="prep-quick-actions">
            <div class="quick-action-card" onclick="openTestConfig('pst', 'PST', 'BPS-12')">
              <div class="qa-icon" style="background:#dcfce7; color:#15803d;">📝</div>
              <div class="qa-title">Practice</div>
            </div>
            <div class="quick-action-card" onclick="openTestConfig('pst', 'PST', 'BPS-12')">
              <div class="qa-icon" style="background:#e0f2fe; color:#0369a1;">📋</div>
              <div class="qa-title">Mock Test</div>
            </div>
            <div class="quick-action-card" onclick="openTestConfig('pst', 'PST', 'BPS-12')">
              <div class="qa-icon" style="background:#fef3c7; color:#b45309;">📊</div>
              <div class="qa-title">Syllabus</div>
            </div>
            <div class="quick-action-card" onclick="openTestConfig('ct', 'CT', 'BPS-15')">
              <div class="qa-icon" style="background:#fce7f3; color:#9d174d;">📈</div>
              <div class="qa-title">Cadre Drill</div>
            </div>
          </div>
        </section>

        <!-- ACTIVE EXAM VIEW (10 MCQs Per Page with Vibrant UI & Textbook Verification) -->
        <section id="secExam" style="display: none;">
          <div class="exam-stage">
            <div class="exam-topbar">
              <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:0.75rem;">
                <div>
                  <div style="display:flex; align-items:center; gap:0.5rem;">
                    <button onclick="exitExam()" style="border:none; background:rgba(255,255,255,0.15); color:#fff; width:34px; height:34px; border-radius:50%; font-size:1.1rem; cursor:pointer; display:flex; align-items:center; justify-content:center; transition:0.2s;" title="Back to Tests" onmouseover="this.style.background='rgba(255,255,255,0.25)'" onmouseout="this.style.background='rgba(255,255,255,0.15)'">←</button>
                    <span style="font-size:1.4rem;">🎯</span>
                    <h3 id="examTrackTitle" style="font-size:1.2rem; font-weight:800; color:#ffffff; margin:0;">PST Test Practice</h3>
                  </div>
                  <p id="examTrackSub" style="font-size:0.78rem; color:#94a3b8; margin:2px 0 0 0;">Official KPK Curriculum &amp; Syllabus Test Bank</p>
                </div>
                <div style="display:flex; gap:0.6rem; align-items:center;">
                  <div class="exam-timer-pill" id="examLiveTimer">⏱️ 00:30:00</div>
                  <span id="pageIndicator" style="font-size:0.85rem; font-weight:700; color:#38bdf8; background:rgba(56,189,248,0.15); border:1px solid rgba(56,189,248,0.3); padding:0.35rem 0.75rem; border-radius:9999px;">Page 1 of 3</span>
                  <button class="period-chip" onclick="exitExam()" style="background:rgba(239,68,68,0.2); border:1px solid #ef4444; color:#fca5a5;">Exit Practice</button>
                </div>
              </div>
              <div class="exam-stats-pills">
                <span class="exam-stat-pill pill-score" id="examLiveScore">⭐ Score: 0 / 0</span>
                <span class="exam-stat-pill pill-acc" id="examLiveAccuracy">📊 Accuracy: 0%</span>
                <span class="exam-stat-pill pill-progress" id="examLiveProgress">🚀 Answered: 0 / 30</span>
              </div>
            </div>

            <div id="mcqPageContainer">
              <!-- 10 MCQs rendered here -->
            </div>

            <div class="exam-pagination-card">
              <button class="nav-btn nav-btn-prev" id="btnExamPrev" onclick="prevExamPage()">
                <span class="nav-icon-circle">←</span>
                <span>Previous 10</span>
              </button>
              <div class="nav-status-pill">
                <span class="nav-pulse-dot"></span>
                <span id="pageIndicatorBottom">Page 1 of 1</span>
              </div>
              <button class="nav-btn nav-btn-next" id="btnExamNext" onclick="nextExamPage()">
                <span id="btnExamNextText">Next 10 Questions</span>
                <span class="nav-icon-circle">→</span>
              </button>
            </div>
          </div>
        </section>

        <!-- TEST STYLE CONFIGURATION MODAL (WITH GOVERNMENT SYLLABUS DEFAULTS) -->
        <div class="setup-modal" id="testConfigModal">
          <div class="setup-dialog">
            <div class="setup-header">
              <div style="display:flex; align-items:center; gap:0.75rem;">
                <div class="modal-icon-badge" id="cfgModalEmoji">🏫</div>
                <div>
                  <h3 id="cfgTestTitle" style="font-size:1.2rem; font-weight:800; color:#0f172a; margin:0;">PST Test Setup</h3>
                  <p id="cfgTestScale" style="font-size:0.78rem; color:#16a34a; font-weight:700; margin:2px 0 0 0;">BPS-12 • ETEA / NTS Cadre</p>
                </div>
              </div>
              <button class="modal-close-btn" onclick="closeTestConfig()" title="Close Dialog">✕</button>
            </div>

            <div class="setup-body">
              <div class="cadre-hub-hero">
                <div class="hub-hero-left">
                  <div class="hub-hero-badge" id="cfgHeroBadge">ETEA / NTS Official Cadre</div>
                  <h4 class="hub-hero-title" id="cfgHeroTitle">PST (Primary School Teacher)</h4>
                  <p class="hub-hero-sub">Official KP Textbook Board Curriculum &amp; Past Paper Bank</p>
                  <div class="hub-progress-line-wrap">
                    <div class="hub-progress-line" style="width: 68%;"></div>
                  </div>
                </div>
              </div>

              <!-- Official Government Syllabus Breakdown -->
              <div class="gov-syllabus-card">
                <div class="gov-syllabus-header">
                  <span class="gov-syllabus-icon">🎯</span>
                  <div>
                    <h5 class="gov-syllabus-title">Official Exam Syllabus &amp; Subject Weightage:</h5>
                    <p class="gov-syllabus-sub" id="govSyllabusSummary">Loading government syllabus…</p>
                  </div>
                </div>
                <div class="subjects-grid-modern" id="cfgSubjectsGrid">
                  <!-- Subject pills dynamically generated -->
                </div>
              </div>

              <!-- QUESTION TYPES FILTER -->
              <div class="qtype-selection-block">
                <div class="qtype-block-header">
                  <span class="qtype-block-icon">🎯</span>
                  <span class="qtype-block-title">QUESTION TYPES (SELECT ONE OR MORE)</span>
                </div>
                <div class="qtype-chips-grid">
                  <label class="qtype-chip active">
                    <input type="checkbox" name="cfgQType" value="mcq" checked>
                    <span>🎯 Multiple Choice (MCQs)</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="short">
                    <span>✍️ Short Questions</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="long">
                    <span>📖 Long Questions</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="tf">
                    <span>✓/X True / False</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="blanks">
                    <span>✍️ Fill in the Blanks</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="match">
                    <span>🔗 Column Matching</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="words">
                    <span>📖 Words Meaning</span>
                  </label>
                  <label class="qtype-chip">
                    <input type="checkbox" name="cfgQType" value="synonyms">
                    <span>🔤 Synonyms &amp; Antonyms</span>
                  </label>
                </div>
              </div>

              <!-- NARRATIVE LESSON STORY COMPREHENSION CHECKBOX -->
              <div class="story-toggle-card">
                <label style="display:flex; align-items:flex-start; gap:0.6rem; cursor:pointer;">
                  <input type="checkbox" id="cfgIncludeStory" name="cfgIncludeStory" checked style="margin-top:0.25rem; accent-color:#16a34a; width:18px; height:18px;">
                  <div>
                    <span style="font-size:0.88rem; font-weight:800; color:#14532d;">📖 Include Story &amp; Lesson Narrative Questions (سبق و کہانی کے فہم سے متعلق سوالات)</span>
                    <p style="font-size:0.75rem; color:#15803d; margin:2px 0 0 0; line-height:1.4;">
                      Include specific narrative &amp; textbook reading comprehension questions (e.g., "طوطے کی سیاہ", "بانو کا طوطا", lesson events, characters) along with general grammar and syllabus rules.
                    </p>
                  </div>
                </label>
              </div>

              <div class="cfg-row">
                <label class="cfg-label">Difficulty Progression:</label>
                <div class="difficulty-options">
                  <label class="diff-btn">
                    <input type="radio" name="cfgDifficulty" value="easy_hard" checked>
                    <span>Easy → Hard (Class 1–12)</span>
                  </label>
                  <label class="diff-btn">
                    <input type="radio" name="cfgDifficulty" value="hard_easy">
                    <span>Hard → Easy</span>
                  </label>
                  <label class="diff-btn">
                    <input type="radio" name="cfgDifficulty" value="random">
                    <span>Random Order</span>
                  </label>
                </div>
              </div>

              <div class="cfg-meta-grid">
                <div class="cfg-col">
                  <label class="cfg-label" for="cfgDailyLimit">Daily Practice Limit:</label>
                  <select id="cfgDailyLimit" class="modern-select">
                    <option value="10">10 Questions</option>
                    <option value="20">20 Questions</option>
                    <option value="30" selected>30 Questions</option>
                    <option value="50">50 Questions</option>
                    <option value="100">100 Questions</option>
                  </select>
                </div>
                <div class="cfg-col">
                  <label class="cfg-label" for="cfgHours">Target Session Duration:</label>
                  <select id="cfgHours" class="modern-select">
                    <option value="15">15 Minutes</option>
                    <option value="30" selected>30 Minutes</option>
                    <option value="45">45 Minutes</option>
                    <option value="60">60 Minutes</option>
                    <option value="90">90 Minutes</option>
                  </select>
                </div>
                <div class="cfg-col">
                  <label class="cfg-label" for="cfgTotalCount">Total Practice Questions:</label>
                  <select id="cfgTotalCount" class="modern-select" style="color:#15803d; font-weight:800;">
                    <option value="10">10 Questions</option>
                    <option value="20">20 Questions</option>
                    <option value="30" selected>30 Questions</option>
                    <option value="50">50 Questions</option>
                    <option value="100">100 Questions</option>
                    <option value="all">Full Cadre Bank (All)</option>
                  </select>
                </div>
              </div>

              <div class="setup-actions">
                <button class="btn-cancel" onclick="closeTestConfig()">Cancel</button>
                <button class="btn-start" onclick="startConfiguredExam()">
                  <span>🚀 Start Practice Session (10 Per Page) →</span>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- EXAM RESULTS MODAL (Mockup Screen 6) -->
        <div class="setup-modal" id="examResultsModal">
          <div class="setup-dialog" style="max-width: 500px; text-align: center; border-radius: 20px; overflow: hidden;">
            <div class="results-banner">
              <div class="results-trophy">🏆</div>
              <h3 id="resTitle" style="color: #ffffff; font-size: 1.35rem; font-weight: 800; margin: 0 0 0.3rem 0;">Practice Session Completed!</h3>
              <p id="resCadreName" style="color: #dcfce7; font-size: 0.85rem; margin: 0;">PST Official Curriculum Test</p>
            </div>
            <div style="padding: 1.5rem 1.25rem; background:#ffffff;">
              <div class="results-score-circle">
                <div class="results-score-pct" id="resScorePct">100%</div>
                <div class="results-score-sub" id="resScoreCount">10 / 10 Correct</div>
              </div>
              <div class="results-pills-row">
                <span class="results-pill pill-c" id="resPillCorrect">✅ 10 Correct</span>
                <span class="results-pill pill-w" id="resPillWrong">❌ 0 Incorrect</span>
              </div>
              <div class="results-actions-grid" style="margin-top:1.5rem; display:flex; gap:0.5rem; justify-content:center;">
                <button class="btn-res btn-res-primary" onclick="closeExamResults(); startConfiguredExam();" style="background:#16a34a; color:#fff; border:none; padding:0.6rem 1.2rem; border-radius:8px; font-weight:700; cursor:pointer;">🔄 Practice Again</button>
                <button class="btn-res btn-res-close" onclick="closeExamResults(); exitExam();" style="background:#f1f5f9; color:#334155; border:1px solid #cbd5e1; padding:0.6rem 1.2rem; border-radius:8px; font-weight:700; cursor:pointer;">✕ Close</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  };

  // Attach to legacy API namespace as well for full compatibility
  window.SBTestPrep = {
    open: function (testId) {
      if (testId) {
        const t = ALL_TESTS.find(x => x.id === testId) || { id: testId, title: testId.toUpperCase(), scale: 'ETEA' };
        window.openTestConfig(t.id, t.title, t.scale);
      } else {
        const root = document.getElementById('page-content') || document.querySelector('.main-content');
        window.renderModernTestPrep(root);
      }
    },
    close: function () {
      window.exitExam();
    }
  };
})();
