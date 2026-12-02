package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.domain.model.CwFile

/*
 * The Papers library of Tests Preps (Irfan, 2026-11-30): which unique papers every test can honestly give from the MCQs SpaceBook really has, and which MCQs
 * are in "Paper N". The website's public/sb-paperlib.js has the same rules, the same random generator and the same seeds, so Paper N holds the same MCQs on
 * both. A paper is 100 MCQs in a fixed order (fewer only when the whole bank is smaller); nothing is stored: a paper is its kind + test/book + number.
 *   Subject wise (one book), Class wise (test + class, in the class subject mix), Mixed (test, all classes in proportion): see the rounds rule below.
 */
object PaperLib {
    const val SIZE = 100
    const val CAP_SUBJECT = 100
    const val CAP_CLASS = 300
    const val CAP_MIXED = 500
    private const val MIN_PAPER = 20
    private const val ROUNDS = 20

    /** FNV-1a over UTF-16 units */
    fun seedOf(text: String): Int {
        var h = 0x811c9dc5.toInt()
        for (ch in text) { h = h xor ch.code; h *= 16777619 }
        return h
    }

    /** mulberry32 */
    fun rng(seed: Int): () -> Double {
        var a = seed
        return {
            a += 0x6D2B79F5
            var t = (a xor (a ushr 15)) * (1 or a)
            t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
            ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
        }
    }

    fun shuffled(list: List<String>, seedText: String): List<String> {
        val a = list.sorted().toMutableList()
        val r = rng(seedOf(seedText))
        for (i in a.size - 1 downTo 1) {
            val j = Math.floor(r() * (i + 1)).toInt()
            val t = a[i]; a[i] = a[j]; a[j] = t
        }
        return a
    }

    // A pool of n MCQs is shuffled again and again ("rounds"); every round is cut into papers of 100 that share no MCQ, so papers of one round never overlap and
    // papers of different rounds overlap only by chance. Rounds = n/50 up to 20; a pool under 100 gives one paper, under 20 none.
    private fun perRound(n: Int) = maxOf(1, n / SIZE)
    private fun rounds(n: Int) = if (n < SIZE) 1 else maxOf(1, minOf(ROUNDS, n / 50))
    private fun total(n: Int, cap: Int) = if (n < MIN_PAPER) 0 else minOf(cap, perRound(n) * rounds(n))

    fun subjectCount(n: Int): Int = total(n, CAP_SUBJECT)

    fun subjectPaper(ids: List<String>, seedText: String, k: Int): List<String> {
        val n = ids.size
        if (k < 1 || k > subjectCount(n)) return emptyList()
        val per = perRound(n)
        val r = (k - 1) / per
        val j = (k - 1) % per
        val o = shuffled(ids, "$seedText:r$r")
        if (n < SIZE) return o
        return shuffled(o.subList(j * SIZE, j * SIZE + SIZE), "$seedText:o:$k")
    }

    fun strataCount(groups: Map<String, Int>, cap: Int): Int = total(groups.values.sum(), cap)

    fun quotas(groups: Map<String, Int>): Map<String, Int> {
        val keys = groups.filter { it.value > 0 }.keys.sorted()
        val total = keys.sumOf { groups[it]!! }
        val q = LinkedHashMap<String, Int>()
        if (total <= SIZE) { keys.forEach { q[it] = groups[it]!! }; return q }
        var left = SIZE
        class Row(val g: String, val fr: Double, val i: Int)
        val rows = ArrayList<Row>()
        keys.forEachIndexed { i, g ->
            val x = (groups[g]!! * SIZE).toDouble() / total
            val f = Math.floor(x).toInt()
            q[g] = f; left -= f; rows.add(Row(g, x - f, i))
        }
        val sorted = rows.sortedWith(compareByDescending<Row> { it.fr }.thenBy { it.i })
        var i = 0
        while (left > 0 && sorted.isNotEmpty()) { val g = sorted[i % sorted.size].g; q[g] = q[g]!! + 1; i++; left-- }
        return q
    }

    /** paper [k] of a strata pool: pairs of (group, id) in the paper's order */
    fun strataPaper(groups: Map<String, List<String>>, seedText: String, k: Int, cap: Int): List<Pair<String, String>> {
        val counts = groups.mapValues { it.value.size }
        val n = counts.values.sum()
        if (k < 1 || k > strataCount(counts, cap)) return emptyList()
        val per = perRound(n)
        val r = (k - 1) / per
        val j = (k - 1) % per
        val q = quotas(counts)
        val picks = ArrayList<String>()
        for (g in q.keys.sorted()) {
            val o = shuffled(groups[g]!!, "$seedText:g:$g:r$r")
            val len = o.size
            for (m in 0 until q[g]!!) picks.add(g + "\u0001" + o[(j * q[g]!! + m) % len])
        }
        return shuffled(picks, "$seedText:o:$k").map { p -> val i = p.indexOf('\u0001'); p.substring(0, i) to p.substring(i + 1) }
    }

    /** the pools of one test (assets/classwise/<test>.json): per class the MCQ refs grouped by book ("bookIndex:itemId"), and per class every ref as "book/itemId" for Mixed */
    class Pool(val cls: Map<String, Map<String, List<String>>>, val mix: Map<String, List<String>>)

    fun pool(f: CwFile): Pool {
        val cls = LinkedHashMap<String, Map<String, List<String>>>()
        val mix = LinkedHashMap<String, List<String>>()
        for ((c, cc) in f.classes) {
            if (cc.n == 0) continue
            val g = LinkedHashMap<String, MutableList<String>>()
            val seen = HashSet<String>()
            val mx = ArrayList<String>()
            for (slot in cc.sl) for (r in slot.split('|')) {
                if (!seen.add(r)) continue
                val i = r.indexOf(':')
                val book = cc.b.getOrNull(r.substring(0, i).toIntOrNull() ?: continue) ?: continue
                g.getOrPut(book) { ArrayList() }.add(r)
                mx.add(book + "/" + r.substring(i + 1))
            }
            cls[c] = g; mix[c] = mx
        }
        return Pool(cls, mix)
    }
}
