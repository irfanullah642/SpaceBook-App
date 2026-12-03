package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/*
 * The Prep tab's plan for a test (SpaceBook 2.0). It follows the website's test-levels system (SpaceBook-Web-main, docs/pst-levels-rules.md):
 * every test has 12 levels, Level N is the Class N books (pedagogy belongs to every level); a level has one step for each subject of the
 * test in the official ETEA order, then Vocabulary, then the level's past paper; a step's required MCQs are in proportion to its weight
 * (25 percent = 200); Level 1 is free for everybody.
 *
 * The numbers come from the website's config files, exported to assets/prep/policy.json by tools/export_prep_policy.php. The app adds the
 * learning feel on top: a step is worked in short sessions of 10 MCQs, a level can be tested out of, wrong answers come back as Restudy,
 * and nothing is locked (a suggested order, never a wall). Everything here is pure, so it is tested.
 */

/** One subject step of a test. [keys] are the MCQ-bank book keys it draws on, for each of the 12 levels (index 0 = Level 1). */
@Serializable
data class PolicyStep(
    val code: String,
    val name: String,
    val weight: Int,
    val quota: Int,
    val classBound: Boolean = true,
    val keys: List<List<String>> = emptyList(),
)

@Serializable
data class PolicyTest(
    val key: String,
    val webKey: String = "",
    val name: String,
    val fullName: String = "",
    val bps: Int = 0,
    val steps: List<PolicyStep> = emptyList(),
    /** level number (as text) -> the past papers of that level, the first one is the level's paper step */
    val papers: Map<String, List<String>> = emptyMap(),
)

@Serializable
data class PrepPolicy(
    val v: Int = 1,
    val levels: Int = 12,
    val stepBase: Int = 200,
    val freeLevels: List<Int> = listOf(1),
    val freeSteps: Map<String, List<Int>> = emptyMap(),
    /** level number (as text) -> new words of that level */
    val vocab: Map<String, Int> = emptyMap(),
    val tests: List<PolicyTest> = emptyList(),
)

/** One course book that has MCQs: its class, its id in the MCQ bank ("cls9-bio") and its key ("bio"). */
data class PrepBook(val cls: Int, val id: String, val key: String, val name: String = "", val bank: Int = 0)

/** How far a step is: [done] of its [total] required MCQs answered once. */
data class StepProgress(val total: Int, val done: Int) {
    val percent get() = if (total <= 0) 0 else minOf(100, done * 100 / total)
    val complete get() = total > 0 && done >= total
}

/** the next MCQs to work on in a step: the ones not answered yet, or (with all answered) a revision of the step */
data class PrepSession(val ids: List<Int>, val revision: Boolean)

object PrepPlan {
    const val SESSION = 10
    const val TEST_OUT_QUESTIONS = 15
    const val TEST_OUT_PASS = 80
    const val MASTERY_STREAK = 2
    /** a past paper counts as done when this share of its MCQs is answered */
    const val PAPER_DONE_PERCENT = 80
    const val WORDS_PER_LEVEL = 769

    fun levelTitle(level: Int) = "Level $level · Class $level"

    /** Level 1 is free for everybody, and so are the steps the website lists (Level 2, step 1) */
    fun isFree(policy: PrepPolicy, level: Int, stepNo: Int): Boolean =
        level in policy.freeLevels || stepNo in policy.freeSteps[level.toString()].orEmpty()

    fun vocabWords(policy: PrepPolicy, level: Int): Int = policy.vocab[level.toString()] ?: (WORDS_PER_LEVEL * level)

    /** the level's paper step: the first of its past papers, null when the level has none */
    fun paperId(test: PolicyTest, level: Int): String? = test.papers[level.toString()]?.firstOrNull()

    /** a stable pseudo-random number of an MCQ for a seed: the same sets every time the app is opened, on every phone */
    private fun hash(seed: String, id: Int): Long {
        var h = (seed.hashCode().toLong() and 0xffffffffL) xor (id.toLong() * 2654435761L and 0xffffffffL)
        h = (h * 2246822519L + 3266489917L) and 0xffffffffL
        h = h xor (h ushr 15)
        h = (h * 2654435761L) and 0xffffffffL
        return h xor (h ushr 13)
    }

    fun stableOrder(ids: List<Int>, seed: String): List<Int> = ids.sortedWith(compareBy({ hash(seed, it) }, { it }))

    /** the bank books a step draws on at [level]: Class N books for a class step, the books of every class for pedagogy */
    fun stepBooks(step: PolicyStep, level: Int, books: List<PrepBook>): List<String> {
        val keys = step.keys.getOrNull(level - 1).orEmpty().toSet()
        if (keys.isEmpty()) return emptyList()
        return books.filter { it.key in keys && (!step.classBound || it.cls == level) }.map { it.id }.distinct()
    }

    /**
     * The required set of every step of a level: step code -> MCQ ids, in the order they are asked. A step takes its [PolicyStep.quota] MCQs in a
     * stable order; an MCQ is in one step only (the steps claim in policy order); pedagogy gives each level its own slice of one shared pool.
     * A step whose books have no MCQs gets an empty set (the screen says so; nothing is made up).
     */
    fun levelSets(test: PolicyTest, level: Int, books: List<PrepBook>, idsBySubject: Map<String, List<Int>>): LinkedHashMap<String, List<Int>> {
        val used = HashSet<Int>()
        val out = LinkedHashMap<String, List<Int>>()
        for (step in test.steps) {
            val pool = stepBooks(step, level, books).flatMap { idsBySubject[it].orEmpty() }.distinct().filter { it !in used }
            val ordered = stableOrder(pool, "${test.key}:${step.code}:${if (step.classBound) level else 0}")
            val set = if (step.classBound) ordered.take(step.quota) else slice(ordered, level, step.quota)
            used += set
            out[step.code] = set
        }
        return out
    }

    private fun slice(ordered: List<Int>, level: Int, quota: Int): List<Int> {
        if (ordered.size <= quota) return ordered
        val from = ((level - 1) * quota) % ordered.size
        return (0 until quota).map { ordered[(from + it) % ordered.size] }
    }

    fun stepProgress(set: List<Int>, answered: Set<Int>) = StepProgress(set.size, set.count { it in answered })

    /** the share of a level done: every step counts by its weight, steps with no MCQs are left out; a tested-out level is 100 */
    fun levelPercent(test: PolicyTest, sets: Map<String, List<Int>>, answered: Map<String, Set<Int>>, testedOut: Boolean): Int {
        if (testedOut) return 100
        val steps = test.steps.filter { sets[it.code].orEmpty().isNotEmpty() }
        val weight = steps.sumOf { it.weight }
        if (weight == 0) return 0
        return steps.sumOf { s -> s.weight * stepProgress(sets[s.code].orEmpty(), answered[s.code].orEmpty()).percent } / weight
    }

    /** the share of the whole test: the mean of its levels */
    fun testPercent(levelPercents: List<Int>): Int = if (levelPercents.isEmpty()) 0 else levelPercents.sum() / levelPercents.size

    /** the level to work on now: the first one not finished (1-based), the last when all are */
    fun currentLevel(levelPercents: List<Int>): Int {
        val i = levelPercents.indexOfFirst { it < 100 }
        return if (i < 0) maxOf(1, levelPercents.size) else i + 1
    }

    /** the next [size] MCQs of a step that were not answered; with all answered, [size] of the set again, for revision */
    fun nextSession(set: List<Int>, answered: Set<Int>, size: Int = SESSION, random: Random = Random.Default): PrepSession {
        val left = set.filter { it !in answered }
        return if (left.isNotEmpty()) PrepSession(left.take(size), revision = false) else PrepSession(set.shuffled(random).take(size), revision = true)
    }

    /** the MCQs of a level's "test out": one from each step in turn, [count] in all */
    fun testOutIds(test: PolicyTest, sets: Map<String, List<Int>>, count: Int = TEST_OUT_QUESTIONS): List<Int> {
        val lists = test.steps.map { sets[it.code].orEmpty() }.filter { it.isNotEmpty() }
        val out = ArrayList<Int>()
        var i = 0
        while (out.size < count && lists.any { i < it.size }) {
            for (l in lists) { if (i < l.size && out.size < count) out += l[i] }
            i++
        }
        return out
    }

    /** Restudy (the website's rule): a wrong answer is kept, two right answers in a row master it and it leaves */
    fun restudyWrong(map: Map<Int, Int>, id: Int): Map<Int, Int> = map + (id to 0)

    fun restudyRight(map: Map<Int, Int>, id: Int): Map<Int, Int> {
        val streak = map[id] ?: return map
        return if (streak + 1 >= MASTERY_STREAK) map - id else map + (id to streak + 1)
    }

    /** the paper step is done when enough of the paper's MCQs were answered */
    fun paperDone(answered: Int, total: Int): Boolean = total > 0 && answered * 100 >= total * PAPER_DONE_PERCENT
}
