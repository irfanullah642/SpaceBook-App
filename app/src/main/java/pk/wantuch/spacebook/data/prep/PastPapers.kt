package pk.wantuch.spacebook.data.prep

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/*
 * The Tests Preps practice page's data (the website's sb-pastprep.js): real past papers (ETEA / NTS ..., by year) with, for every past
 * question, similar MCQs from the course. Bundled in assets/pastpapers (a copy of the website's content/pastpapers, built by
 * tools/build_pastpapers.py); the class test bank is the one the app already carries (assets/site/content/testbank/clsN.json).
 */

@Serializable
data class PastPaperRef(
    val id: String = "", val board: String = "", val date: String? = null, val year: Int? = null,
    val title: String = "", val n: Int = 0, val file: String = "",
)

@Serializable
data class PastPaperIndex(
    val v: Int = 0, val minYear: Int = 0, val folders: Map<String, List<PastPaperRef>> = emptyMap(),
    /** how many same-topic practice MCQs (the cadre pools) each folder has, for the 🧠 count */
    val pool: Map<String, Int> = emptyMap(),
)

/** One course MCQ: subject id [s], class [c], chapter index [u] (0-based, -1 unknown), the question, options, answer, explanation and topic line. */
@Serializable
data class CourseMcq(
    val i: String = "", val s: String = "", val c: Int = 0, val u: Int = -1, val p: Int = -1,
    val q: String = "", val o: List<String> = emptyList(), val a: Int = 0, val e: String = "", val t: String = "", val ur: String? = null,
    /** a same-topic practice MCQ from the test's pool (not a book question): no class chip ("Practice") when [c] is 0 */
    val pool: Boolean = false,
)

/** A same-topic practice MCQ of a cadre pool (paper.pool), in [lang] "en" or "ur"; class [c], subject [s] and chapter [u] when it came from a book. */
@Serializable
data class PoolMcq(
    val q: String = "", val o: List<String> = emptyList(), val a: Int = 0, val e: String? = null, val ur: String? = null, val lang: String? = null,
    val t: String? = null, val s: String? = null, val u: Int? = null, val c: Int? = null, val src: String? = null,
)

/** One past question: number, text, options, answer (-1 = not known), Urdu text, explanation, similar course MCQs (all classes) and per class. */
@Serializable
data class PastQuestion(
    val n: Int = 0, val q: String = "", val o: List<String> = emptyList(), val a: Int = -1, val ur: String? = null, val ex: String? = null,
    val m: List<String> = emptyList(), val c: Map<String, List<String>> = emptyMap(), val cw: Map<String, Double> = emptyMap(), val w: Double? = null,
    /** pool MCQs on this question's topic (ids into [PastPaper.pool]) */
    val x: List<String> = emptyList(),
)

@Serializable
data class PastPaper(
    val v: Int = 0, val id: String = "", val folder: String = "", val board: String = "", val date: String? = null, val year: Int? = null,
    val title: String = "", val source: String? = null, val qs: List<PastQuestion> = emptyList(), val bank: Map<String, CourseMcq> = emptyMap(),
    val pool: Map<String, PoolMcq> = emptyMap(),
)

@Serializable
private data class BankSubject(val name: String = "", val chapters: List<String> = emptyList(), val topics: JsonElement? = null)

@Serializable
private data class BankItem(
    val i: String? = null, val s: String = "", val c: Int = 0, val u: Int = -1, val p: Int = -1, val y: String = "",
    // the answer is a number for an MCQ, and text for the other kinds of question in the bank
    val q: String = "", val o: List<String> = emptyList(), val a: JsonElement? = null, val e: String? = null,
)

@Serializable
private data class ClassBank(val cls: JsonElement? = null, val subjects: Map<String, BankSubject> = emptyMap(), val items: List<BankItem> = emptyList())

/** A class's MCQs by id, with the topic line made the way the website makes it (subject · chapter · topic). */
class ClassMcqs(val byId: Map<String, CourseMcq>)

object PastPapers {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    /** Tests Preps card id -> folders of past papers (the website's FOLDERS) */
    val FOLDERS = mapOf(
        "pst" to listOf("PST"), "ct" to listOf("CT", "CT-IT"), "dm" to listOf("DM"), "pet" to listOf("PET"), "tt" to listOf("TT"), "at" to listOf("AT-Qari"),
        "sst-bio" to listOf("SST-Bio-Chem"), "sst-math" to listOf("SST-Math-Phy"), "sst-gen" to listOf("SST-General", "SST-IT"),
        "lecturer-maths" to listOf("Lecturer-Mathematics"), "lecturer-physics" to listOf("Lecturer-Physics"), "lecturer-chemistry" to listOf("Lecturer-Chemistry"),
        "lecturer-zoology" to listOf("Lecturer-Zoology"), "lecturer-botany" to listOf("Lecturer-Botany"), "lecturer-cs" to listOf("Lecturer-CS"),
        "lecturer-english" to listOf("Lecturer-English"), "lecturer-urdu" to listOf("Lecturer-Urdu"), "lecturer-history" to listOf("Lecturer-History"),
        "lecturer-economics" to listOf("Lecturer-Economics"), "lecturer-statistics" to listOf("Lecturer-Statistics"), "lecturer-islamiat" to listOf("Lecturer-Islamiyat"),
        "lecturer-pakstudies" to listOf("Lecturer-PakStudies"), "lecturer-polsci" to listOf("Lecturer-PoliticalScience"), "lecturer-pashto" to listOf("Lecturer-Pashto"),
        "mdcat" to listOf("MDCAT"), "ecat" to listOf("ECAT"), "computer-operator" to listOf("Computer-Operator"),
    )

    @Volatile private var index: PastPaperIndex? = null
    private val papers = HashMap<String, PastPaper>()
    private val classes = HashMap<Int, ClassMcqs>()

    suspend fun papersFor(context: Context, testId: String): List<PastPaperRef> = withContext(Dispatchers.IO) {
        val idx = index ?: runCatching {
            json.decodeFromString<PastPaperIndex>(context.assets.open("pastpapers/index.json").bufferedReader().use { it.readText() })
        }.getOrDefault(PastPaperIndex()).also { index = it }
        // real past papers first (newest first), then the model papers for the missing years
        FOLDERS[testId].orEmpty().flatMap { idx.folders[it].orEmpty() }
            .sortedWith(compareBy<PastPaperRef> { it.board == "Model" }.thenByDescending { it.date?.ifBlank { null } ?: it.year?.toString() ?: "" })
    }

    /** every paper of every folder, with its folder name (Home's "Latest Resources" and its count; the website's sb-hub.js) */
    suspend fun all(context: Context): List<Pair<String, PastPaperRef>> = withContext(Dispatchers.IO) {
        val idx = index ?: runCatching {
            json.decodeFromString<PastPaperIndex>(context.assets.open("pastpapers/index.json").bufferedReader().use { it.readText() })
        }.getOrDefault(PastPaperIndex()).also { index = it }
        idx.folders.flatMap { (f, list) -> list.map { f to it } }
    }

    /** all the same-topic MCQs of a test's folders (the 🧠 count's total) */
    suspend fun poolCount(context: Context, testId: String): Int { papersFor(context, testId); return FOLDERS[testId].orEmpty().sumOf { index?.pool?.get(it) ?: 0 } }

    const val MAX_ALT = 10
    const val WEAK = 0.14

    /** the paper question's language: "ur" when it is Urdu */
    fun paperLang(q: PastQuestion) = if (isUrdu(q.q)) "ur" else "en"

    /**
     * The MCQs offered for one past question (sb-pastprep.js choices()), pool ids as "x:<id>". Past Paper tab: the pool items (those in the
     * paper question's language first); the course matches only when there are fewer than 5 pool items and the match is not weak; at most 10.
     * Class wise: that class's course matches (none when the match is weak), then the pool items from that class's book. Never another topic.
     */
    fun choices(q: PastQuestion, paper: PastPaper, classWise: Boolean, cls: Int, inClass: (String) -> Boolean): List<String> {
        val lang = paperLang(q)
        val xs = q.x.filter { paper.pool.containsKey(it) }.sortedBy { if (paper.pool[it]?.lang == lang) 0 else 1 }
        if (classWise) {
            val cw = q.cw[cls.toString()]
            val out = (if (cw != null && cw < WEAK) emptyList() else q.c[cls.toString()].orEmpty().filter(inClass)).toMutableList()
            xs.forEach { if (paper.pool[it]?.c == cls) out.add("x:$it") }
            return out.take(MAX_ALT)
        }
        var out = xs.map { "x:$it" }
        val course = q.m.filter { paper.bank.containsKey(it) }
        if (out.size < 5 && (q.w == null || q.w >= WEAK)) out = out + course
        return out.take(MAX_ALT)
    }

    /** a pool item as a course MCQ ([CourseMcq.pool] = true) */
    fun poolItem(paper: PastPaper, id: String): CourseMcq? {
        val x = paper.pool[id.removePrefix("x:")] ?: return null
        return CourseMcq(i = id, s = x.s.orEmpty(), c = x.c ?: 0, u = x.u ?: -1, q = x.q, o = x.o, a = x.a, e = x.e.orEmpty(), t = x.t.orEmpty(), ur = x.ur, pool = true)
    }

    /**
     * The Urdu of a question (sb-pastprep.js urduOf): the one given with it, else ur.json; "" for Urdu text. Text with any Arabic-script letter
     * is looked up by its exact words ("=" + text), because the hash key ignores Urdu letters and would mix up "meaning of “X”" questions.
     */
    fun urduLookup(text: String, given: String?, map: Map<String, String>?): String {
        if (!given.isNullOrBlank()) return given
        if (isUrdu(text)) return ""
        if (map == null) return ""
        if (text.any { it in '\u0600'..'\u06FF' }) return map["=" + text.trim()].orEmpty()
        return map[SentKey.key(text)].orEmpty()
    }

    suspend fun paper(context: Context, ref: PastPaperRef): PastPaper = withContext(Dispatchers.IO) {
        synchronized(papers) { papers[ref.file] }?.let { return@withContext it }
        val p = json.decodeFromString<PastPaper>(paperText(context, ref.file))
        synchronized(papers) { papers[ref.file] = p }
        p
    }

    /**
     * A paper's JSON: shipped in the app (older builds), else the phone's encrypted copy, else downloaded once through the app's content
     * endpoint and kept ([pk.wantuch.spacebook.data.offline.SiteStore.contentText]), so it opens offline afterwards. Only index.json and
     * ur.json are inside the app now. Throws when it is not on the phone and cannot be downloaded (the screen offers Try again).
     */
    private fun paperText(context: Context, file: String): String {
        runCatching { context.assets.open("pastpapers/$file").bufferedReader().use { it.readText() } }.getOrNull()?.let { return it }
        val store = pk.wantuch.spacebook.data.offline.SiteStore.instance ?: throw java.io.IOException("not ready")
        return store.contentText("content/pastpapers/$file")
    }

    suspend fun classMcqs(context: Context, cls: Int): ClassMcqs = withContext(Dispatchers.IO) {
        synchronized(classes) { classes[cls] }?.let { return@withContext it }
        // the class's MCQ bank: in the app, or downloaded once and kept (SiteStore.contentText)
        val text = pk.wantuch.spacebook.data.offline.SiteStore.instance?.contentText("content/testbank/cls$cls.json")
            ?: context.assets.open("site/content/testbank/cls$cls.json").bufferedReader().use { it.readText() }
        val bank = json.decodeFromString<ClassBank>(text)
        val map = HashMap<String, CourseMcq>()
        bank.items.forEach { it ->
            if (it.y != "mcq" || it.i.isNullOrEmpty()) return@forEach
            val ans = runCatching { it.a?.jsonPrimitive?.contentOrNull?.toIntOrNull() }.getOrNull() ?: return@forEach
            val sub = bank.subjects[it.s]
            val ch = sub?.chapters?.getOrNull(it.u).orEmpty().replace(Regex("^\\d+\\s*"), "")
            val tp = runCatching { ((sub?.topics as? JsonArray)?.getOrNull(it.u) as? JsonArray)?.getOrNull(it.p)?.jsonPrimitive?.contentOrNull }.getOrNull().orEmpty()
            val line = listOf(sub?.name.orEmpty(), ch, tp).filter { s -> s.isNotBlank() }.joinToString(" · ").take(160)
            map[it.i] = CourseMcq(it.i, it.s, it.c, it.u, it.p, it.q, it.o, ans, it.e.orEmpty(), line)
        }
        val out = ClassMcqs(map)
        synchronized(classes) { classes[cls] = out }
        out
    }

    @Volatile private var urdu: Map<String, String>? = null

    /** Urdu of the questions that have no Urdu in their paper (assets/pastpapers/ur.json, keyed by [SentKey.key] of the English) */
    suspend fun urduMap(context: Context): Map<String, String> = withContext(Dispatchers.IO) {
        urdu ?: runCatching {
            val root = json.parseToJsonElement(context.assets.open("pastpapers/ur.json").bufferedReader().use { it.readText() })
            ((root as kotlinx.serialization.json.JsonObject)["d"] as? kotlinx.serialization.json.JsonObject)
                ?.mapValues { (_, v) -> v.jsonPrimitive.contentOrNull.orEmpty() }.orEmpty()
        }.getOrDefault(emptyMap()).also { urdu = it }
    }

    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** "24 Jun 2022", the year, or "Undated" */
    fun dateText(date: String?, year: Int?): String {
        val d = date?.split("-")
        if (d != null && d.size == 3) return "${d[2].toIntOrNull() ?: d[2]} ${MONTHS.getOrElse((d[1].toIntOrNull() ?: 1) - 1) { "" }} ${d[0]}"
        return year?.toString() ?: "Undated"
    }

    /** Urdu text, drawn right to left as the website does (sb-pastprep.js isUrdu): at least one Arabic-script character, and no fewer of them than
     *  English letters ("OIC کی سربراہ کانفرنس" is Urdu; "What is the meaning of “قراءت” in English?" is English). */
    fun isUrdu(s: String?): Boolean {
        if (s == null) return false
        val ar = s.count { it in '\u0600'..'\u06FF' }
        val en = s.count { it in 'A'..'Z' || it in 'a'..'z' }
        return ar > 0 && ar >= en
    }

    /** the bank keeps a little Markdown and $...$ maths: shown as plain readable text */
    fun plain(s: String?): String = (s ?: "")
        .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
        .replace(Regex("\\$([^$]+)\\$"), "$1")
        .replace(Regex("\\\\(log|sqrt|times|div|pi|theta|alpha|beta)"), "$1")
}

/** One question the student got wrong, kept for Restudy (the website's record item). */
@Serializable
data class RestudyItem(
    val key: String, val test: String, val src: String, val q: String, val o: List<String>, val a: Int, val chosen: Int,
    val e: String = "", val t: String = "", val s: String? = null, val u: Int? = null, val c: Int? = null, val paper: String? = null, val ts: Long = 0,
    val ur: String? = null,
)

@Serializable
data class TestScore(val right: Int = 0, val wrong: Int = 0)

/** The student's record on this page (the website's sbPastPrep:v1): right, wrong, per test, and the Restudy list (newest first, at most 300). */
@Serializable
data class PastPrepRecord(val right: Int = 0, val wrong: Int = 0, val tests: Map<String, TestScore> = emptyMap(), val restudy: List<RestudyItem> = emptyList())

class PastPrepStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun read(): PastPrepRecord = runCatching { json.decodeFromString<PastPrepRecord>(prefs.getString(KEY, null) ?: "") }.getOrDefault(PastPrepRecord())

    fun answer(ok: Boolean, item: RestudyItem): PastPrepRecord {
        val r = read()
        val t = r.tests[item.test] ?: TestScore()
        val restudy = r.restudy.filter { it.key != item.key }.let { if (ok) it else (listOf(item) + it).take(300) }
        val out = PastPrepRecord(
            right = r.right + if (ok) 1 else 0, wrong = r.wrong + if (ok) 0 else 1,
            tests = r.tests + (item.test to TestScore(t.right + if (ok) 1 else 0, t.wrong + if (ok) 0 else 1)),
            restudy = restudy,
        )
        prefs.edit().putString(KEY, json.encodeToString(PastPrepRecord.serializer(), out)).apply()
        return out
    }

    /** ↺ on a card (2026-11-24): the answer comes back out of the right / wrong counts and out of Restudy */
    fun unanswer(ok: Boolean, test: String, key: String): PastPrepRecord {
        val r = read()
        val t = r.tests[test] ?: TestScore()
        val out = PastPrepRecord(
            right = maxOf(0, r.right - if (ok) 1 else 0), wrong = maxOf(0, r.wrong - if (ok) 0 else 1),
            tests = r.tests + (test to TestScore(maxOf(0, t.right - if (ok) 1 else 0), maxOf(0, t.wrong - if (ok) 0 else 1))),
            restudy = r.restudy.filter { it.key != key },
        )
        prefs.edit().putString(KEY, json.encodeToString(PastPrepRecord.serializer(), out)).apply()
        return out
    }

    private companion object { const val KEY = "sbPastPrep:v1" }
}
