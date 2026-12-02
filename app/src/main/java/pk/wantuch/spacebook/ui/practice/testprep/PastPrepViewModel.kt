package pk.wantuch.spacebook.ui.practice.testprep

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.access.AccessRules
import pk.wantuch.spacebook.domain.model.ClassMcqs
import pk.wantuch.spacebook.platform.ClassTests
import pk.wantuch.spacebook.domain.model.CtBook
import pk.wantuch.spacebook.domain.model.CtBookRef
import pk.wantuch.spacebook.domain.model.CtItem
import pk.wantuch.spacebook.domain.model.CourseMcq
import pk.wantuch.spacebook.domain.model.PastPaper
import pk.wantuch.spacebook.domain.model.PastPaperRef
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.domain.model.PastPrepRecord
import pk.wantuch.spacebook.platform.PastPrepStore
import pk.wantuch.spacebook.domain.model.PastQuestion
import pk.wantuch.spacebook.domain.repository.PrepReader
import pk.wantuch.spacebook.domain.model.RestudyItem
import javax.inject.Inject

/**
 * The Tests Preps practice page (the website's sb-pastprep.js). For one test (PST, CT ...): a real past paper, and for every past question a
 * similar MCQ from the course: from all classes (Past Paper Based Test) or from the class the student picks (Class wise Test).
 * Every answer counts in this page's record (right, wrong, a Restudy list) and in the website's study log, which My Stats reads.
 */
@HiltViewModel
class PastPrepViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reader: PrepReader,
    private val prefs: PreferencesRepository,
    private val entitlements: pk.wantuch.spacebook.domain.repository.EntitlementsRepository,
    private val owner: pk.wantuch.spacebook.access.OwnerPass,
    private val api: pk.wantuch.spacebook.data.remote.ApiService,
    private val json: kotlinx.serialization.json.Json,
    private val play: pk.wantuch.spacebook.domain.repository.PlayStore,
) : ViewModel() {

    /** SUBJECT: one 100-MCQ paper per book; CLASS: one paper per class from all its books, fitted to the test; PAST: past papers;
     *  WORDS: the Word Bank, every word of the books as posts (the website's js/sb_word_bank.js in a WebView, PastPrepScreen) */
    enum class Tab { SUBJECT, CLASS, PAST, WORDS }

    /** the course MCQ shown for one past question: its place among the [total] choices and the question itself */
    class Pick(val key: String, val pos: Int, val total: Int, val item: CourseMcq)

    private val store = PastPrepStore(context)
    private val urPrefs = context.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)

    /** the Urdu pill: Urdu meaning under every question, on or off (remembered, the website's sbPastPrep:ur) */
    var urOn by mutableStateOf(urPrefs.getBoolean("sbPastPrep:ur", false)); private set
    /** null while ur.json is being read */
    var urMap by mutableStateOf<Map<String, String>?>(null); private set

    fun toggleUrdu() {
        urOn = !urOn
        urPrefs.edit().putBoolean("sbPastPrep:ur", urOn).apply()
        if (urOn && urMap == null) viewModelScope.launch { urMap = PastPapers.urduMap(context) }
    }

    /** the Urdu of a question: from its paper, else ur.json; "" when there is none (Urdu questions need none) */
    fun urduOf(text: String, given: String?): String = PastPapers.urduLookup(text, given, urMap)

    /** same-topic MCQs of this test's folders (the 🧠 count's total) */
    var poolN by mutableStateOf(0); private set

    /** this test's answers, kept on the phone (the website's sbPastPrep:ans:<test>) so they are there again next time */
    private val ansJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private fun loadAnswers(id: String): Map<String, Int> =
        runCatching { ansJson.decodeFromString<Map<String, Int>>(urPrefs.getString("sbPastPrep:ans:$id", null) ?: "{}") }.getOrDefault(emptyMap())
    private fun saveAnswers() {
        val id = testId ?: return
        urPrefs.edit().putString("sbPastPrep:ans:$id", ansJson.encodeToString(done.toMap())).apply()
    }

    /** answered questions of the open paper, and course / practice MCQs answered in this test */
    val paperDone get() = paper?.let { p -> done.keys.count { it.startsWith("p:${p.id}:") } } ?: 0
    val courseDone get() = done.keys.count { it.startsWith("c:") }

    /** ↺ Retake: forget the answers to this paper and to its course and practice MCQs (the score and Restudy stay) */
    fun retake() {
        val p = paper ?: return
        val mine = HashSet<String>()
        p.bank.keys.forEach { mine.add("c:$it") }
        p.pool.keys.forEach { mine.add("c:x:$it") }
        done.keys.filter { it in mine || it.startsWith("p:${p.id}:") }.forEach { done.remove(it) }
        saveAnswers()
        page = 0
    }

    var testId by mutableStateOf<String?>(null); private set
    var tab by mutableStateOf(Tab.PAST); private set
    var papers by mutableStateOf<List<PastPaperRef>>(emptyList()); private set
    var paperIdx by mutableStateOf(0); private set
    var paper by mutableStateOf<PastPaper?>(null); private set
    var cls by mutableStateOf(9); private set
    var clsData by mutableStateOf<ClassMcqs?>(null); private set
    var page by mutableStateOf(0); private set
    var loading by mutableStateOf(true); private set
    var failed by mutableStateOf(false); private set
    var record by mutableStateOf(store.read()); private set
    var restudyOpen by mutableStateOf(false); private set
    /** the Restudy list as it was opened (answering removes nothing from the screen until it is opened again) */
    var restudyList by mutableStateOf<List<RestudyItem>>(emptyList()); private set
    val restudyDone = mutableStateMapOf<Int, Int>()

    /** answered: "c:<id>" or "p:<paper>:<n>" -> the option chosen */
    val done = mutableStateMapOf<String, Int>()
    private val picks = mutableStateMapOf<String, Pair<IntArray, Int>>()
    private var job: Job? = null
    private var hints: List<String> = emptyList()
    private var since = 0L

    init {
        if (urOn) viewModelScope.launch { urMap = PastPapers.urduMap(context) }
        viewModelScope.launch {
            val s = prefs.state.first()
            hints = listOfNotNull(s.user?.id?.toString(), s.user?.name?.takeIf { it.isNotBlank() })
            StudyPlans.user = s.user?.id?.let { "u$it" } ?: "demo"   // study plans are kept per person (StudyPlan.kt)
            StudyPlans.scheduleAll(context)
            s.classId.filter { it.isDigit() }.toIntOrNull()?.takeIf { it in 1..12 }?.let { if (testId == null) cls = it }
        }
    }

    fun open(id: String) {
        if (id == testId) return
        testId = id
        tab = Tab.PAST; papers = emptyList(); paperIdx = 0; paper = null; page = 0; restudyOpen = false
        done.clear(); done.putAll(loadAnswers(id)); picks.clear()
        loading = true; failed = false
        viewModelScope.launch {
            papers = PastPapers.papersFor(context, id)
            poolN = PastPapers.poolCount(context, id)
            load()
        }
    }

    fun close() { testId = null; restudyOpen = false }

    /** the free plan's paper limit (the administrator's number); the saved one stays when the call fails */
    fun loadFreeLimit() {
        PaperStore.initFree(context)
        viewModelScope.launch {
            runCatching { org.json.JSONObject(api.paperDownloads().string()).optInt("free", -1) }.getOrNull()?.takeIf { it >= 0 }?.let { PaperStore.setFree(context, it) }
        }
    }

    /** the dashboard's study log numbers (streak, today, the last days), read from the study log like the Home page does */
    var dash by mutableStateOf<pk.wantuch.spacebook.domain.model.PrepSnapshot?>(null); private set
    fun loadDash() { viewModelScope.launch { reader.read(hints)?.let { dash = it } } }

    /** the page is on screen / left: the time in between counts as study time */
    fun resumed() { since = System.currentTimeMillis() }
    fun paused() {
        val id = testId ?: return
        if (since > 0) reader.logTime(hints, id, System.currentTimeMillis() - since)
        since = 0
    }

    fun selectTab(t: Tab) { if (t != tab) { tab = t; page = 0; restudyOpen = false; load() } }
    fun selectBook(s: String) { if (s != ctBookId) { ctBookId = s; page = 0; load() } }
    fun selectPaper(i: Int) { if (i != paperIdx) { paperIdx = i; page = 0; load() } }
    fun selectClass(c: Int) { if (c != cls) { cls = c; page = 0; ctBook = null; cw = null; load() } }
    fun selectPage(p: Int) { page = p }
    fun retry() = load()

    private fun load() {
        job?.cancel()
        if (tab == Tab.SUBJECT) { ctLoad(); return }
        if (tab == Tab.CLASS) { cwLoad(); return }
        if (tab == Tab.WORDS) { loading = false; return }      // the page loads its own words
        val ref = papers.getOrNull(paperIdx)
        if (ref == null) { paper = null; loading = false; return }
        loading = true; failed = false
        val wantTab = tab; val wantCls = cls
        job = viewModelScope.launch {
            runCatching {
                val p = PastPapers.paper(context, ref)
                val c: ClassMcqs? = null
                p to c
            }.onSuccess { (p, c) ->
                paper = p; clsData = c; picks.clear(); loading = false; failed = false
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; loading = false; failed = true }
        }
    }

    private fun choices(q: PastQuestion): List<String> {
        val p = paper ?: return emptyList()
        return PastPapers.choices(q, p, false, cls) { clsData?.byId?.containsKey(it) == true }
    }

    private fun itemFor(id: String): CourseMcq? = when {
        id.startsWith("x:") -> paper?.let { PastPapers.poolItem(it, id) }
        else -> paper?.bank?.get(id)
    }

    fun pick(q: PastQuestion): Pick? {
        val ids = choices(q)
        if (ids.isEmpty()) return null
        val key = "${tab.name}:$cls:${q.n}"
        var p = picks[key]
        if (p == null || p.first.size != ids.size) {
            // a random order of the choices, the closest one (the first) always shown first
            val order = (1 until ids.size).shuffled().toMutableList().apply { add(0, 0) }.toIntArray()
            p = order to 0
            picks[key] = p
        }
        val item = itemFor(ids[p.first[p.second]]) ?: return null
        return Pick(key, p.second, ids.size, item)
    }

    /** how close the course's best match is (below 0.14 the page says it is only the nearest) */
    fun weak(q: PastQuestion, item: CourseMcq): Boolean {
        if (item.pool) return false
        val w = q.w
        return w != null && w < PastPapers.WEAK
    }

    fun change(q: PastQuestion) {
        val pk = pick(q) ?: return
        val p = picks[pk.key] ?: return
        picks[pk.key] = p.first to (p.second + 1) % p.first.size
    }

    fun answerCourse(q: PastQuestion, k: Int) {
        val pk = pick(q) ?: return
        val it = pk.item
        val key = "c:" + it.i
        if (done.containsKey(key)) return
        if (!freeMcq(key)) return
        done[key] = k
        val pp = paper ?: return
        log(k == it.a, RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, k, it.e, it.t, it.s.ifBlank { null }, it.u, it.c.takeIf { c -> c > 0 },
            pp.board + " " + PastPapers.dateText(pp.date, pp.year), System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null }))
        saveAnswers()
    }

    fun answerPast(q: PastQuestion, k: Int) {
        val pp = paper ?: return
        val key = "p:${pp.id}:${q.n}"
        if (done.containsKey(key) || q.a < 0) return
        if (!freeMcq(key)) return
        done[key] = k
        log(k == q.a, RestudyItem(key, testId ?: "", "past", q.q, q.o, q.a, k, q.ex.orEmpty(),
            "${pp.board} ${pp.folder} · ${PastPapers.dateText(pp.date, pp.year)} · Q${q.n}", ts = System.currentTimeMillis(), ur = urduOf(q.q, q.ur).ifBlank { null }))
        saveAnswers()
    }

    /** ↺ (Irfan, 2026-11-24): clear one answer so the question can be answered again; it leaves the ✔ / ✖ / % counts and Restudy */
    private fun unanswer(key: String, a: Int) {
        val was = done.remove(key) ?: return
        record = store.unanswer(was == a, testId ?: "", key)
        restudyList = record.restudy.filter { it.test == testId }
        saveAnswers()
    }
    fun resetCourse(q: PastQuestion) { val pk = pick(q) ?: return; unanswer("c:" + pk.item.i, pk.item.a) }
    fun resetPast(q: PastQuestion) { val pp = paper ?: return; unanswer("p:${pp.id}:${q.n}", q.a) }
    fun ctReset(n: Int) { val b = ctBook ?: return; val pk = ctPick(n) ?: return; unanswer(ClassTests.key(b.s, n, pk.id), pk.item.a) }
    fun cwReset(n: Int) { val pk = cwPick(n) ?: return; unanswer(ClassTests.cwKey(cls, n, pk.ref), pk.ref.item.a) }

    /** a first answer in the Tests Preps pays XP and keeps the streak (domain.model.PlayState); the screens call it for answers that do not pass [log] */
    /** the learner's progress (streak, answers today), so the test dashboard says what Home says */
    val playState get() = play.state

    /** the learner's streak today, for the result window */
    suspend fun streakNow(): Int = play.state.first().streakAt(pk.wantuch.spacebook.domain.model.todayNumber())

    fun playAnswer(ok: Boolean) { viewModelScope.launch { play.answer(ok) } }

    private val loggedKeys = HashSet<String>()   // questions already counted into the plan and the study log in this run of the app
    private fun log(ok: Boolean, item: RestudyItem) {
        record = store.answer(ok, item)
        // ↺ on a card and answering again does not count as new work for the plan and the study log
        if (!loggedKeys.add(item.test + "|" + item.key)) return
        playAnswer(ok)   // XP and the streak: the same first answer counts once here too
        val type = when (tab) { Tab.PAST -> "past"; Tab.CLASS -> "class"; Tab.SUBJECT -> "subject"; else -> "" }
        StudyPlans.onAnswer(context, item.test, ok, PlanSpot(tab.name, cls, paperIdx, ctBookId, page), type)   // the study plan's counts (StudyPlan.kt)
        reader.logAnswer(hints, item.test, ok)
    }

    fun openRestudy() {
        restudyList = record.restudy.filter { it.test == testId }
        restudyDone.clear()
        savedMode = false
        restudyOpen = true
    }

    // ---------- 🔖 Bookmarks (the website's sbPastPrep:bm): practice questions the student keeps, shown like Restudy ----------
    var bookmarks by mutableStateOf(loadBm()); private set
    /** true while the open list is the bookmarks, not Restudy */
    var savedMode by mutableStateOf(false); private set
    private fun loadBm(): List<RestudyItem> =
        runCatching { ansJson.decodeFromString<List<RestudyItem>>(urPrefs.getString("sbPastPrep:bm", null) ?: "[]") }.getOrDefault(emptyList())
    fun isBm(key: String?): Boolean = key != null && bookmarks.any { it.key == key }
    fun toggleBm(item: RestudyItem?) {
        item ?: return
        val had = bookmarks.any { it.key == item.key }
        bookmarks = bookmarks.filter { it.key != item.key }.let { if (had) it else (listOf(item) + it).take(500) }
        urPrefs.edit().putString("sbPastPrep:bm", ansJson.encodeToString(bookmarks)).apply()
    }
    fun openSaved() {
        restudyList = bookmarks.filter { it.test == testId }
        restudyDone.clear()
        savedMode = true
        restudyOpen = true
    }
    /** the bookmark for the practice question beside past question [q] / Subject wise question [n] / Class wise question [n] */
    fun bmCourse(q: PastQuestion): RestudyItem? {
        val it = pick(q)?.item ?: return null
        val pp = paper ?: return null
        val key = "c:" + it.i
        return RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, done[key] ?: -1, it.e, it.t, it.s.ifBlank { null }, it.u, it.c.takeIf { c -> c > 0 },
            pp.board + " " + PastPapers.dateText(pp.date, pp.year), System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null })
    }
    fun bmCt(n: Int): RestudyItem? {
        val b = ctBook ?: return null
        val pk = ctPick(n) ?: return null
        val it = pk.item
        val key = ClassTests.key(b.s, n, pk.id)
        return RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, done[key] ?: -1, it.e.orEmpty(), it.t.orEmpty(), b.s, it.u, b.cls,
            "Class ${b.cls} ${b.name}", System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null })
    }
    fun bmCw(n: Int): RestudyItem? {
        val pk = cwPick(n) ?: return null
        val it = pk.ref.item
        val key = ClassTests.cwKey(cls, n, pk.ref)
        return RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, done[key] ?: -1, it.e.orEmpty(), it.t.orEmpty(), pk.ref.s, it.u, cls,
            "Class $cls · Class wise Test", System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null })
    }
    fun closeRestudy() { restudyOpen = false }

    fun reanswer(i: Int, k: Int) {
        val x = restudyList.getOrNull(i) ?: return
        if (restudyDone.containsKey(i)) return
        restudyDone[i] = k
        log(k == x.a, x.copy(chosen = k, ts = System.currentTimeMillis()))
    }

    // ---------- Subject wise test: one 100-MCQ paper per book (assets/classtests, the website's ct* functions) ----------

    var ctBooks by mutableStateOf<List<CtBookRef>>(emptyList()); private set
    /** the chosen book's subject id (kept across classes when the class has it, else the class's fullest book) */
    var ctBookId by mutableStateOf<String?>(null); private set
    var ctBook by mutableStateOf<CtBook?>(null); private set
    private val ctPicks = mutableStateMapOf<Int, Pair<IntArray, Int>>()

    private fun ctLoad() {
        loading = true; failed = false
        val wantCls = cls
        job = viewModelScope.launch {
            val idx = ClassTests.index(context)
            val books = ClassTests.books(idx, wantCls)
            ctBooks = books
            ctBookId = ClassTests.defaultBook(books, ctBookId)
            val ref = books.firstOrNull { it.s == ctBookId }
            if (ref == null) { ctBook = null; loading = false; return@launch }
            runCatching { ClassTests.book(context, ref) }
                .onSuccess { ctBook = it; ctPicks.clear(); loading = false; failed = it == null }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; ctBook = null; loading = false; failed = true }
        }
    }

    /** the MCQ shown for question [n] (1-based): its place among the question and its alternatives, and the item */
    class CtPick(val n: Int, val pos: Int, val total: Int, val id: String, val item: CtItem)

    fun ctPick(n: Int): CtPick? {
        val b = ctBook ?: return null
        val ids = ClassTests.ids(b, n)
        if (ids.isEmpty()) return null
        var p = ctPicks[n]
        if (p == null || p.first.size != ids.size) { p = ClassTests.order(ids.size) to 0; ctPicks[n] = p }
        val id = ids[p.first[p.second]]
        val item = b.items[id] ?: return null
        return CtPick(n, p.second, ids.size, id, item)
    }

    fun ctChange(n: Int) {
        val p = ctPicks[n] ?: return
        ctPicks[n] = p.first to (p.second + 1) % p.first.size
    }

    fun ctChosen(pk: CtPick): Int? = ctBook?.let { done[ClassTests.key(it.s, pk.n, pk.id)] }

    fun ctAnswer(n: Int, k: Int) {
        val b = ctBook ?: return
        val pk = ctPick(n) ?: return
        val it = pk.item
        val key = ClassTests.key(b.s, n, pk.id)
        if (done.containsKey(key)) return
        if (!freeMcq(key)) return
        done[key] = k
        log(k == it.a, RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, k, it.e.orEmpty(), it.t.orEmpty(), b.s, it.u, b.cls,
            "Class ${b.cls} ${b.name}", System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null }))
        saveAnswers()
    }

    /** this book's answered questions (📝) */
    val ctDone get() = ctBook?.let { ClassTests.answered(done.keys, it.s) } ?: 0

    /** ↺ Retake in the Subject wise tab: forget only this book's answers */
    fun ctRetake() {
        val b = ctBook ?: return
        ClassTests.retakeKeys(done.keys.toList(), b.s).forEach { done.remove(it) }
        saveAnswers(); page = 0; ctPicks.clear()
    }

    /** The free MCQ allowance (demo user 10, free account 50; access/FreeQuestions.kt): false, with a message, once it is used up. */
    private fun freeMcq(key: String): Boolean {
        val f = pk.wantuch.spacebook.access.FreeQuestions.of(context)
        if (f.allow(key)) return true
        android.widget.Toast.makeText(context, pk.wantuch.spacebook.access.FreeQuestions.message(f), android.widget.Toast.LENGTH_LONG).show()
        return false
    }

    /** What this person may open in Tests Preps, kept current from the plans the server sent (the website's SBAccess): the free-questions strip,
     *  the lock on View in Book and the check before a test starts read it. */
    class PrepAcc(
        val unlimited: Boolean = false, val limit: Int = 10, val used: Int = 0, val demo: Boolean = true,
        val freeChapters: Int = 1, val readAll: Boolean = false, val readClasses: List<String> = emptyList(), val owner: Boolean = false,
    ) { val left: Int get() = maxOf(0, limit - used) }
    var acc by mutableStateOf(PrepAcc()); private set
    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(entitlements.current, owner.on) { dto, own -> dto to own }.collect { (dto, own) ->
                val a = AccessRules.fromSubscriptions(dto, System.currentTimeMillis())
                acc = PrepAcc(own || a.prep, dto.free.prepQ.limit.takeIf { it > 0 } ?: if (dto.signedIn) 50 else 10, dto.free.prepQ.used, !dto.signedIn,
                    dto.free.chapters.takeIf { it > 0 } ?: if (dto.signedIn) AccessRules.FREE_CHAPTERS else AccessRules.DEMO_CHAPTERS, a.readAll, a.readClasses, own)
            }
        }
    }
    /** a book chapter that is not open on this person's plan (Chapter 1, and 2 with an account, are free; the rest needs the class's pack) */
    fun bookLocked(subject: String, chapter: Int): Boolean {
        val a = acc
        return !(a.owner || maxOf(0, chapter) < a.freeChapters || a.readAll || subject.substringBefore('-') in a.readClasses)
    }
    /** true (and says why) when no free question is left and there is no Test Module: a test must not start */
    fun prepBlocked(): Boolean {
        val a = acc
        if (a.unlimited || a.left > 0) return false
        android.widget.Toast.makeText(context,
            if (a.demo) "You have used your ${a.limit} free demo MCQs. Create a free account (Me › Sign in) for more, or get the Test Module for no limit."
            else "You have used your ${a.limit} free test MCQs. Get the Test Module for every test and past paper without a limit.", android.widget.Toast.LENGTH_LONG).show()
        pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"tests\"}")
        return true
    }

    /** the paid Test Preparation plan (the website's SBAccess.unlimited('prep_q')) or the owner's pass */
    suspend fun paidPrep(): Boolean {
        val dto = entitlements.current.first()
        // a free download holds this person's free MCQs: demo user 10, free account 50 (the server's numbers)
        pk.wantuch.spacebook.platform.ClassTests.FREE_DL = dto.free.prepQ.limit.takeIf { it > 0 } ?: if (dto.signedIn) 50 else 10
        return AccessRules.unlimited(AccessRules.fromSubscriptions(dto, System.currentTimeMillis()), "prep_q", cls.toString(), ctBook?.s.orEmpty(), owner.on.value)
    }

    // ---------- Class wise Test: one paper per class from ALL its books, only the MCQs that fit this test (assets/classwise, the website's cw*) ----------
    // Class N: N x 100 MCQs; each question can be changed N-1 times.

    /** the open class's test, and that class's books (the MCQs) */
    var cw by mutableStateOf<pk.wantuch.spacebook.domain.model.CwClass?>(null); private set
    private var cwBooks: Map<String, CtBook> = emptyMap()
    private val cwPos = mutableStateMapOf<Int, Int>()

    private fun cwLoad() {
        val wantCls = cls; val test = testId ?: return
        loading = true; failed = false
        job = viewModelScope.launch {
            runCatching {
                val f = ClassTests.classWise(context, test)
                val c = f.classes[wantCls.toString()]
                val books = if (c != null && c.n > 0) ClassTests.classFile(context, "cls$wantCls.json").books else emptyMap()
                c to books
            }.onSuccess { (c, books) -> cwBooks = books; cw = c; cwPos.clear(); loading = false; failed = false }
             // A load that was replaced by a newer one (load() cancels the running job: the screen asks again when the tab or the class is set)
             // is cancelled, not failed: before, its CancellationException was caught here and put up "This test could not be opened" over the
             // newer load, and a success never cleared it, so on a slow line the test never opened (2026-11-24)
             .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; cw = null; loading = false; failed = true }
        }
    }

    /** the MCQ shown for question [n] (1-based): its place among the question and its changes, and the MCQ */
    class CwPick(val n: Int, val pos: Int, val total: Int, val ref: pk.wantuch.spacebook.domain.model.CwRef)

    fun cwPick(n: Int): CwPick? {
        val c = cw ?: return null
        val refs = ClassTests.cwSlot(c, n)
        if (refs.isEmpty()) return null
        val pos = (cwPos[n] ?: 0).coerceIn(0, refs.size - 1)
        val r = ClassTests.cwResolve(c, cwBooks, refs[pos]) ?: return null
        return CwPick(n, pos, refs.size, r)
    }

    fun cwChange(n: Int) {
        val c = cw ?: return
        val size = ClassTests.cwSlot(c, n).size
        if (size > 1) cwPos[n] = ((cwPos[n] ?: 0) + 1) % size
    }

    fun cwChosen(pk: CwPick): Int? = done[ClassTests.cwKey(cls, pk.n, pk.ref)]

    fun cwAnswer(n: Int, k: Int) {
        val pk = cwPick(n) ?: return
        val it = pk.ref.item
        val key = ClassTests.cwKey(cls, n, pk.ref)
        if (done.containsKey(key)) return
        if (!freeMcq(key)) return
        done[key] = k
        log(k == it.a, RestudyItem(key, testId ?: "", "course", it.q, it.o, it.a, k, it.e.orEmpty(), it.t.orEmpty(), pk.ref.s, it.u, cls,
            "Class $cls · Class wise Test", System.currentTimeMillis(), ur = urduOf(it.q, it.ur).ifBlank { null }))
        saveAnswers()
    }

    /** this class test's answered questions (📝) */
    val cwDone get() = if (cw != null) ClassTests.cwAnswered(done.keys, cls) else 0

    /** ↺ Retake in the Class wise tab: forget only this class test's answers */
    fun cwRetake() {
        ClassTests.cwRetakeKeys(done.keys.toList(), cls).forEach { done.remove(it) }
        saveAnswers(); page = 0; cwPos.clear()
    }

    /** the MCQs a download holds */
    fun cwDownloadItems(all: Boolean, paid: Boolean): List<CtItem> {
        val c = cw ?: return emptyList()
        return ClassTests.cwDownloadRefs(c, all, paid).mapNotNull { ClassTests.cwResolve(c, cwBooks, it)?.item }
    }

    // ---------- "How to solve" (2026-11-22): the window with a maths question's working (HowToSolve.kt; the website's openSolve) ----------

    /** the question whose working is shown (null = the window is closed) */
    var solving by mutableStateOf<pk.wantuch.spacebook.domain.model.SolveItem?>(null); private set
    /** SpaceBook AI's detailed solution: null while it loads; hidden when the AI is off */
    var aiSolution by mutableStateOf<pk.wantuch.spacebook.domain.model.SolveDto?>(null); private set
    var aiLoading by mutableStateOf(false); private set
    private val aiMemo = HashMap<pk.wantuch.spacebook.domain.model.SolveItem, pk.wantuch.spacebook.domain.model.SolveDto>()
    private var aiJob: Job? = null

    fun openSolve(item: pk.wantuch.spacebook.domain.model.SolveItem?) {
        if (item == null || item.a !in item.o.indices) return
        solving = item
        loadSolution(item)
    }
    fun closeSolve() { aiJob?.cancel(); solving = null; aiSolution = null; aiLoading = false }
    fun retrySolve() { solving?.let { loadSolution(it) } }
    private fun loadSolution(item: pk.wantuch.spacebook.domain.model.SolveItem) {
        aiJob?.cancel()
        aiMemo[item]?.let { aiSolution = it; aiLoading = false; return }
        aiSolution = null
        aiLoading = true
        aiJob = viewModelScope.launch {
            val r = pk.wantuch.spacebook.data.remote.apiCall(json) {
                api.solve(pk.wantuch.spacebook.domain.model.SolveBody(pk.wantuch.spacebook.platform.PrepText.stem(item.q), item.o, item.a, item.e))
            }
            if (solving != item) return@launch
            aiSolution = when (r) {
                is pk.wantuch.spacebook.domain.model.ApiResult.Success -> r.value.also { if (it.ok || it.ai == false) aiMemo[item] = it }
                is pk.wantuch.spacebook.domain.model.ApiResult.Failure -> pk.wantuch.spacebook.domain.model.SolveDto(
                    ok = false, error = if (r.offline) "You are offline: the steps above are from the book." else r.message, limit = r.code == 429)
            }
            aiLoading = false
        }
    }

    override fun onCleared() { paused() }
}
