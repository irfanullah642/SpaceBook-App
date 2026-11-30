package pk.wantuch.spacebook.data.prep

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The Subject wise test (the website's sb-pastprep.js ct* functions): one 100-MCQ paper per book, each question with up to 10 alternatives from
 * the same chapter (then the same book). Bundled in assets/classtests (a copy of the website's content/classtests, built by tools/build_classtests.py):
 * index.json lists every class's books, clsN.json holds the papers of class N.
 */

@Serializable
data class CtBookRef(val s: String = "", val name: String = "", val n: Int = 0, val file: String = "", val bank: Int = 0)

@Serializable
data class CtIndex(val v: Int = 0, val n: Int = 100, val classes: Map<String, List<CtBookRef>> = emptyMap())

/** one MCQ of a class test: question, options, answer, explanation, chapter (0-based, -1 unknown), topic line, Urdu */
@Serializable
data class CtItem(val q: String = "", val o: List<String> = emptyList(), val a: Int = 0, val e: String? = null, val u: Int = -1, val t: String? = null, val ur: String? = null)

/** one book's paper: its 100 (or fewer) question ids in order, each one's alternatives, and every item by id */
@Serializable
data class CtBook(
    val v: Int = 0, val cls: Int = 0, val s: String = "", val name: String = "",
    val qs: List<String> = emptyList(), val alt: Map<String, List<String>> = emptyMap(), val items: Map<String, CtItem> = emptyMap(),
)

@Serializable
data class CtClassFile(val books: Map<String, CtBook> = emptyMap())

/** one class of a Class wise Test (assets/classwise/<test>.json): the class's books, its target size (N x 100), changes per question (N - 1),
 *  and one slot per question: "bookIndex:itemId|bookIndex:itemId|..." (the question first, then its changes) */
@Serializable
data class CwClass(val b: List<String> = emptyList(), val target: Int = 0, val ch: Int = 0, val n: Int = 0, val sl: List<String> = emptyList())

@Serializable
data class CwFile(val v: Int = 0, val test: String = "", val classes: Map<String, CwClass> = emptyMap())

/** a resolved MCQ of a Class wise Test: its book (subject id), item id and the item */
data class CwRef(val s: String, val id: String, val item: CtItem)

object ClassTests {
    const val PER_PAGE = 10
    /** questions in a full paper; a book with fewer gets the "more are being added" note */
    const val FULL = 100
    /** a free download holds at most this many MCQs: the person's free MCQs (demo user 10, free account 50; set from access/FreeQuestions, the website's freeDl()) */
    @Volatile var FREE_DL = 10

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }
    @Volatile private var index: CtIndex? = null
    private val files = HashMap<String, CtClassFile>()

    suspend fun index(context: Context): CtIndex = withContext(Dispatchers.IO) {
        index ?: runCatching { json.decodeFromString<CtIndex>(context.assets.open("classtests/index.json").bufferedReader().use { it.readText() }) }
            .getOrDefault(CtIndex()).also { index = it }
    }

    fun books(idx: CtIndex, cls: Int): List<CtBookRef> = idx.classes[cls.toString()].orEmpty()

    /** the book to start on: the one asked for when the class has it, else the class's fullest book */
    fun defaultBook(books: List<CtBookRef>, want: String?): String? =
        books.firstOrNull { it.s == want }?.s ?: books.maxByOrNull { it.n }?.s

    suspend fun book(context: Context, ref: CtBookRef): CtBook? = withContext(Dispatchers.IO) { classFile(context, ref.file).books[ref.s] }

    /** every book of one class (classtests/clsN.json), read once */
    suspend fun classFile(context: Context, file: String): CtClassFile = withContext(Dispatchers.IO) {
        synchronized(files) { files[file] } ?: json.decodeFromString<CtClassFile>(contentText(context, "classtests/$file"))
            .also { synchronized(files) { files[file] = it } }
    }

    // ---------- Class wise Test (the website's cw* functions): one paper per class from all its books, only the MCQs that fit the test ----------

    private val cwFiles = HashMap<String, CwFile>()

    /** the test's file (assets/classwise/<test>.json); an empty file when the test has none */
    suspend fun classWise(context: Context, test: String): CwFile = withContext(Dispatchers.IO) {
        synchronized(cwFiles) { cwFiles[test] } ?: runCatching { json.decodeFromString<CwFile>(contentText(context, "classwise/$test.json")) }
            .onSuccess { synchronized(cwFiles) { cwFiles[test] = it } }   // a failed download is not remembered (offline: the screen offers Try again)
            .getOrElse { if (it is java.io.IOException) throw it else CwFile() }
    }

    /**
     * A practice file: the copy in the app (older builds), else the phone's encrypted copy, else downloaded once through the app's content
     * endpoint (content/<path> on the website) and kept. Throws when it is not on the phone and cannot be downloaded.
     */
    private fun contentText(context: Context, path: String): String =
        runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }.getOrNull()
            ?: (pk.wantuch.spacebook.data.offline.SiteStore.instance ?: throw java.io.IOException("not ready")).contentText("content/$path")

    /** the size of a full Class wise Test for class [cls]: 100 MCQs per class (Class 12 = 1,200) */
    fun cwTarget(cls: Int) = 100 * cls
    /** how many times each question of class [cls] can be changed: Class 1 none, Class 2 once, ..., Class 12 eleven times */
    fun cwChanges(cls: Int) = maxOf(0, cls - 1)

    /** question [n]'s (1-based) MCQ refs: the question first, then its changes (at most [CwClass.ch]) */
    fun cwSlot(c: CwClass, n: Int): List<String> = c.sl.getOrNull(n - 1)?.split('|')?.take(c.ch + 1).orEmpty()

    /** "bookIndex:itemId" -> the MCQ, from that class's books */
    fun cwResolve(c: CwClass, books: Map<String, CtBook>, ref: String): CwRef? {
        val k = ref.indexOf(':')
        if (k < 0) return null
        val s = c.b.getOrNull(ref.substring(0, k).toIntOrNull() ?: return null) ?: return null
        val id = ref.substring(k + 1)
        val item = books[s]?.items?.get(id) ?: return null
        return CwRef(s, id, item)
    }

    /** the stored answer's key, as on the website: w:<class>:<n>:<subject>/<item id> */
    fun cwKey(cls: Int, n: Int, r: CwRef) = "w:$cls:$n:${r.s}/${r.id}"

    /** how many of the class test's questions have an answer */
    fun cwAnswered(keys: Collection<String>, cls: Int): Int {
        val pre = "w:$cls:"
        return keys.filter { it.startsWith(pre) }.map { it.removePrefix(pre).substringBefore(':') }.toSet().size
    }

    /** ↺ Retake: this class test's answers only */
    fun cwRetakeKeys(keys: Collection<String>, cls: Int): List<String> = keys.filter { it.startsWith("w:$cls:") }

    /** what a download holds: the paper (free plan: at most [FREE_DL]); with the paid plan and [all], the paper and every change */
    fun cwDownloadRefs(c: CwClass, all: Boolean, paid: Boolean): List<String> {
        val out = ArrayList<String>()
        for (n in 1..c.n) cwSlot(c, n).firstOrNull()?.let { out.add(it) }
        if (all && paid) for (n in 1..c.n) out.addAll(cwSlot(c, n).drop(1))
        return if (paid) out else out.take(FREE_DL)
    }

    /** every MCQ of the paper with its changes */
    fun cwAllCount(c: CwClass): Int = (1..c.n).sumOf { cwSlot(c, it).size }

    fun pages(total: Int): Int = (total + PER_PAGE - 1) / PER_PAGE

    /** question numbers (1-based) on page [page] (0-based) */
    fun pageNumbers(total: Int, page: Int): IntRange {
        val from = page * PER_PAGE + 1
        return from..minOf(total, from + PER_PAGE - 1)
    }

    /** question [n] (1-based) and its alternatives: the question first, then up to 10 from the same chapter */
    fun ids(book: CtBook, n: Int): List<String> {
        val id = book.qs.getOrNull(n - 1) ?: return emptyList()
        return listOf(id) + book.alt[id].orEmpty()
    }

    /** a shown order over [size] choices: the paper's own question first, the alternatives shuffled after it */
    fun order(size: Int, rnd: kotlin.random.Random = kotlin.random.Random.Default): IntArray =
        (listOf(0) + (1 until size).shuffled(rnd)).toIntArray()

    /** the stored answer's key, as on the website: k:<subject>:<n>:<item id> */
    fun key(s: String, n: Int, id: String) = "k:$s:$n:$id"

    /** how many of the paper's questions have an answer (any of their alternatives counts once) */
    fun answered(keys: Collection<String>, s: String): Int {
        val pre = "k:$s:"
        return keys.filter { it.startsWith(pre) }.map { it.removePrefix(pre).substringBefore(':') }.toSet().size
    }

    /** ↺ Retake: the keys of this book's answers (no other book's) */
    fun retakeKeys(keys: Collection<String>, s: String): List<String> = keys.filter { it.startsWith("k:$s:") }

    /** every distinct MCQ of the paper and its alternatives */
    fun allIds(book: CtBook): List<String> {
        val out = LinkedHashSet<String>()
        book.qs.forEach { id -> out.add(id); book.alt[id].orEmpty().forEach { out.add(it) } }
        return out.toList()
    }

    /** what a download holds: the paper (free plan: at most [FREE_DL]); with the paid plan and [all], the paper and all its alternatives */
    fun downloadIds(book: CtBook, all: Boolean, paid: Boolean): List<String> {
        val ids = if (all && paid) allIds(book) else book.qs.distinct()
        return if (paid) ids else ids.take(FREE_DL)
    }

    /** the answer key: "1. B", "2. A" ... */
    fun answerKey(book: CtBook, ids: List<String>): List<String> =
        ids.mapIndexed { i, id -> "${i + 1}. " + ('A' + (book.items[id]?.a ?: 0)) }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** a clean printable paper with its answer key on a new page (the website's ctDownload), maths as readable text */
    fun printableHtml(book: CtBook, ids: List<String>, paid: Boolean): String =
        printable("Class ${book.cls} · ${book.name} · ${ids.size} MCQs", "SpaceBook · Subject wise test" + (if (paid) "" else " · Free plan: up to $FREE_DL MCQs per download"),
            ids.mapNotNull { book.items[it] })

    /** the same printable paper for a Class wise Test */
    fun cwPrintableHtml(cls: Int, testTitle: String, items: List<CtItem>, paid: Boolean): String =
        printable("Class $cls · $testTitle · ${items.size} MCQs", "SpaceBook · Class wise Test · all Class $cls books" + (if (paid) "" else " · Free plan: up to $FREE_DL MCQs per download"), items)

    private fun printable(title: String, sub: String, items: List<CtItem>): String {
        val qs = items.joinToString("") { x ->
            val q = PrepText.flat(PrepText.stem(x.q))
            val rtl = PastPapers.isUrdu(q)
            "<li" + (if (rtl) " dir=\"rtl\"" else "") + "><div class=\"q\">" + esc(q).replace("\n", "<br>") + "</div><ol type=\"A\">" +
                x.o.joinToString("") { "<li>" + esc(PrepText.flat(it)) + "</li>" } + "</ol></li>"
        }
        val key = items.mapIndexed { i, x -> "${i + 1}. " + ('A' + x.a) }.joinToString("") { "<span>" + esc(it) + "</span>" }
        return "<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>" + esc(title) + "</title>" +
            "<style>body{font:15px/1.5 sans-serif;color:#111;margin:0;padding:0 8px}h1{font-size:20px;margin:0 0 4px}.sub{color:#555;margin:0 0 16px}" +
            "ol.qs>li{margin:0 0 14px;break-inside:avoid}ol.qs .q{font-weight:600}ol[type=A]{margin:4px 0 0;padding-left:28px;display:grid;grid-template-columns:1fr 1fr;gap:2px 24px}" +
            ".key{display:flex;flex-wrap:wrap;gap:6px 18px;border-top:2px solid #111;padding-top:10px}h2{break-before:page}" +
            "[dir=rtl] ol[type=A]{padding-right:28px;padding-left:0}</style></head><body>" +
            "<h1>" + esc(title) + "</h1><p class=\"sub\">" + esc(sub) + "</p>" +
            "<ol class=\"qs\">" + qs + "</ol><h2>Answer key</h2><div class=\"key\">" + key + "</div></body></html>"
    }
}
