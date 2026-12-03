package pk.wantuch.spacebook.ui.prep

import android.content.Context
import pk.wantuch.spacebook.domain.model.PrepPlan

/**
 * What the learner has done on a test's Prep path, kept on this phone: the MCQs answered in each step of each level, the levels tested out, the
 * levels whose vocabulary was visited, the Restudy list (wrong answers and their streaks), and the test and level last worked on.
 */
object PrepStore {
    const val DWELL_MS = 20_000L
    private const val FILE = "sb_prep_path"

    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private fun ids(raw: Set<String>?) = raw.orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    // ---------- answered MCQs of a step ----------
    fun answered(c: Context, test: String, level: Int, code: String): Set<Int> = ids(p(c).getStringSet("a:$test:$level:$code", emptySet()))

    fun addAnswered(c: Context, test: String, level: Int, code: String, id: Int) {
        val key = "a:$test:$level:$code"
        val cur = p(c).getStringSet(key, emptySet()).orEmpty()
        if (id.toString() in cur) return
        p(c).edit().putStringSet(key, cur + id.toString()).apply()
    }

    /** has this test any progress on this phone? */
    fun hasAny(c: Context, test: String): Boolean = p(c).all.keys.any { it.startsWith("a:$test:") || it == "t:$test" || it == "d:$test" }

    // ---------- levels tested out ----------
    fun testedOut(c: Context, test: String): Set<Int> = ids(p(c).getStringSet("t:$test", emptySet()))

    fun markTestedOut(c: Context, test: String, level: Int) {
        p(c).edit().putStringSet("t:$test", p(c).getStringSet("t:$test", emptySet()).orEmpty() + level.toString()).apply()
    }

    // ---------- Read and Words nodes: they count when the learner has been away reading for a while ----------
    fun doneKeys(c: Context, test: String): Set<String> = p(c).getStringSet("d:$test", emptySet()).orEmpty().toSet()

    /** a Read or Words node was opened now; it counts when the learner comes back after [DWELL_MS] */
    fun openedNow(c: Context, test: String, key: String) { p(c).edit().putString("open", "$test|$key|${System.currentTimeMillis()}").apply() }

    /** the node that was opened last: when the learner stayed long enough it counts, and its test and key are returned */
    fun settleOpened(c: Context, now: Long = System.currentTimeMillis()): Pair<String, String>? {
        val raw = p(c).getString("open", null) ?: return null
        p(c).edit().remove("open").apply()
        val parts = raw.split('|')
        if (parts.size != 3) return null
        val at = parts[2].toLongOrNull() ?: return null
        if (now - at < DWELL_MS) return null
        p(c).edit().putStringSet("d:${parts[0]}", doneKeys(c, parts[0]) + parts[1]).apply()
        return parts[0] to parts[1]
    }

    // ---------- Restudy: id -> right answers in a row ----------
    fun restudy(c: Context, test: String): Map<Int, Int> =
        p(c).getString("r:$test", "").orEmpty().split(',').mapNotNull { e -> e.split(':').takeIf { it.size == 2 }?.let { (a, b) -> (a.toIntOrNull() ?: return@let null) to (b.toIntOrNull() ?: 0) } }.toMap()

    private fun saveRestudy(c: Context, test: String, m: Map<Int, Int>) {
        p(c).edit().putString("r:$test", m.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }

    fun restudyWrong(c: Context, test: String, id: Int) = saveRestudy(c, test, PrepPlan.restudyWrong(restudy(c, test), id))
    fun restudyRight(c: Context, test: String, id: Int) { val m = restudy(c, test); if (id in m) saveRestudy(c, test, PrepPlan.restudyRight(m, id)) }

    // ---------- where the learner was ----------
    fun lastTest(c: Context): String? = p(c).getString("last", null)
    fun setLastTest(c: Context, test: String?) { p(c).edit().apply { if (test == null) remove("last") else putString("last", test) }.apply() }
}
