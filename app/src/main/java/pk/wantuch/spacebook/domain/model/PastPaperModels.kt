package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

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

/** A class's MCQs by id, with the topic line made the way the website makes it (subject · chapter · topic). */
class ClassMcqs(val byId: Map<String, CourseMcq>)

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
