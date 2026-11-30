package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.data.prep.CwFile

/*
 * The Papers library of Tests Preps (Irfan, 2026-11-30): which unique papers every test can honestly give from the MCQs SpaceBook really has, and which MCQs
 * are in "Paper N". The website's public/sb-paperlib.js has the same rules, the same random generator and the same seeds, so Paper N holds the same MCQs on
 * both. A paper is 100 MCQs in a fixed order (fewer only when the whole bank is smaller); nothing is stored: a paper is its kind + test/book + number.
 *   Subject wise (one book): the book's MCQs shuffled once and cut into papers of 100 that share no MCQ; a last paper when 50+ are left over (filled up
 *                            from the start, at most 50 MCQs repeat).
 *   Class wise (test + class): the class's MCQs that fit the test, in the class's subject mix, no MCQ in two papers, at most CAP_CLASS papers.
 *   Mixed (test): the same over all classes together (each paper has each class's share), at most CAP_MIXED papers.
 */
object PaperLib {
    const val SIZE = 100
    const val CAP_CLASS = 20
    const val CAP_MIXED = 30
    private const val MIN_TAIL = 50
    private const val MIN_PAPER = 20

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

    /** papers one book of [n] MCQs gives: whole papers of 100, plus a last one when 50+ are left; 20-99 MCQs give one short paper */
    fun subjectCount(n: Int): Int {
        if (n < MIN_PAPER) return 0
        val p = n / SIZE
        val rem = n - p * SIZE
        if (p == 0) return 1
        return p + if (rem >= MIN_TAIL) 1 else 0
    }

    fun subjectPaper(ids: List<String>, seedText: String, k: Int): List<String> {
        val n = ids.size
        val cnt = subjectCount(n)
        if (k < 1 || k > cnt) return emptyList()
        val o = shuffled(ids, seedText)
        if (n < SIZE) return o
        val from = (k - 1) * SIZE
        val out = o.subList(from, minOf(o.size, from + SIZE)).toMutableList()
        var i = 0
        while (out.size < SIZE) { out.add(o[i]); i++ }
        return shuffled(out, "$seedText:o:$k")
    }

    /** MCQs of the last paper that repeat from the first ones */
    fun subjectRepeat(n: Int, k: Int): Int {
        val cnt = subjectCount(n)
        return if (n >= SIZE && k == cnt && n - (cnt - 1) * SIZE < SIZE) SIZE - (n - (cnt - 1) * SIZE) else 0
    }

    fun strataCount(groups: Map<String, Int>, cap: Int): Int {
        val total = groups.values.sum()
        if (total < MIN_PAPER) return 0
        return minOf(cap, maxOf(1, total / SIZE))
    }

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
        val cnt = strataCount(counts, cap)
        if (k < 1 || k > cnt) return emptyList()
        val q = quotas(counts)
        val picks = ArrayList<String>()
        for (g in q.keys.sorted()) {
            val o = shuffled(groups[g]!!, "$seedText:g:$g")
            val len = o.size
            for (j in 0 until q[g]!!) picks.add(g + "\u0001" + o[((k - 1) * q[g]!! + j) % len])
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
