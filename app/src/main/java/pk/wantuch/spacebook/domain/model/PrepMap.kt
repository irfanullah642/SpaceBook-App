package pk.wantuch.spacebook.domain.model

/*
 * The Prep tab's map of a test, as the screen draws it: a path of round nodes (the design Irfan approved on 2026-12-03). It is made from the
 * website's levels system (PrepPlan): a level is a banner, a subject step is a unit with its nodes (Read, then Practice rounds), and a level ends
 * with Words, its past paper and a checkpoint. After Level 12 comes the Exam room. Pure rules, so they are tested.
 */

enum class MapKind { READ, PRACTICE, WORDS, PAPER, CHECKPOINT, EXAM_PRACTICE, EXAM_REAL, EXAM_MOCK }

enum class LevelStatus { DONE, CURRENT, FUTURE }

/** one round node. [set] is the MCQs of a practice round, [book] the book a Read node opens, [stepNo] the step it belongs to (for what a plan opens). */
data class MapNode(
    val id: String,
    val kind: MapKind,
    val title: String,
    val hint: String,
    val state: NodeState,
    val level: Int,
    val stepNo: Int = 0,
    val code: String = "",
    val set: List<Int> = emptyList(),
    val book: String = "",
    /** a practice round: the share of its MCQs already answered (0..1), for the ring around the node */
    val progress: Float = 0f,
)

data class MapUnit(val title: String, val subtitle: String, val nodes: List<MapNode>, val empty: Boolean = false)

data class MapLevel(
    val level: Int,
    val percent: Int,
    val status: LevelStatus,
    val title: String,
    val subtitle: String,
    val units: List<MapUnit>,
    /** Words, the level's past paper and the checkpoint */
    val tail: List<MapNode>,
) {
    val nodes get() = units.flatMap { it.nodes } + tail
}

/** a level's past paper as the map needs it: its name and how much of it was answered */
data class PaperLite(val title: String, val answered: Int, val total: Int) {
    val done get() = PrepPlan.paperDone(answered, total)
}

object PrepMap {
    /** a step's MCQs are worked in this many practice rounds (a round is about 50 MCQs), at least 1 and at most 4 */
    fun roundCount(size: Int): Int = when {
        size <= 0 -> 0
        else -> ((size + 59) / 60).coerceIn(1, 4)
    }

    /** the step's MCQs cut into [roundCount] slices, as even as possible and in order */
    fun rounds(set: List<Int>): List<List<Int>> {
        val k = roundCount(set.size)
        if (k == 0) return emptyList()
        return (0 until k).map { i -> set.subList(i * set.size / k, (i + 1) * set.size / k) }
    }

    fun readKey(level: Int, code: String) = "R:$level:$code"
    fun wordsKey(level: Int) = "V:$level"

    /** the XP a perfect session of [questions] MCQs can earn (a right answer, its star, and the perfect-quiz bonus) */
    fun maxXp(questions: Int) = questions * (XP_CORRECT + XP_STAR) + 10

    /**
     * The levels of [test] as nodes. [sets] are each level's step sets (PrepPlan.levelSets), [answered] the MCQs answered per "level:code",
     * [doneKeys] the Read and Words visits that counted, [papers] each level's past paper, [testedOut] the levels the learner tested out of.
     * A node is DONE when its own work is done (a tested-out level is all done); the first node not done is CURRENT; every other one is OPEN
     * (nothing is locked here; what a plan opens is the screen's business). A level is DONE when every node of it is, CURRENT when it holds the
     * current node, FUTURE otherwise.
     */
    fun build(
        policy: PrepPolicy, test: PolicyTest, books: List<PrepBook>,
        sets: Map<Int, Map<String, List<Int>>>, answered: Map<String, Set<Int>>,
        doneKeys: Set<String>, papers: Map<Int, PaperLite>, testedOut: Set<Int>,
    ): List<MapLevel> {
        data class Draft(val node: MapNode, val done: Boolean)
        class LevelDraft(val level: Int, val percent: Int, val units: List<Pair<MapUnit, List<Draft>>>, val tail: List<Draft>)

        val drafts = (1..policy.levels).map { level ->
            val lvSets = sets[level].orEmpty()
            val out = level in testedOut
            val answeredByCode = test.steps.associate { it.code to answered["$level:${it.code}"].orEmpty() }
            val units = test.steps.mapIndexed { i, step ->
                val set = lvSets[step.code].orEmpty()
                val name = "${step.name} · ${step.weight}%"
                if (set.isEmpty()) return@mapIndexed MapUnit(name, "No MCQs for this step at this level in the app yet", emptyList(), empty = true) to emptyList<Draft>()
                val have = answeredByCode.getValue(step.code)
                val list = ArrayList<Draft>()
                val book = PrepPlan.stepBooks(step, level, books).firstOrNull()
                if (step.classBound && book != null) {
                    val node = MapNode("R:$level:${step.code}", MapKind.READ, "Read: ${step.name}", "Class $level book", NodeState.OPEN, level, i + 1, step.code, book = book)
                    list += Draft(node, out || readKey(level, step.code) in doneKeys)
                }
                val rs = rounds(set)
                rs.forEachIndexed { r, slice ->
                    val done = slice.count { it in have }
                    val title = "Practice: ${step.name}" + if (rs.size > 1) " ${r + 1}/${rs.size}" else ""
                    val node = MapNode("P:$level:${step.code}:$r", MapKind.PRACTICE, title, "${slice.size} MCQs · $done done", NodeState.OPEN, level, i + 1, step.code, slice, progress = if (slice.isEmpty()) 0f else done / slice.size.toFloat())
                    list += Draft(node, out || done >= slice.size)
                }
                val stepDone = set.count { it in have }
                MapUnit(name, "Step ${i + 1} · $stepDone of ${set.size} MCQs", emptyList()) to list
            }
            val words = PrepPlan.vocabWords(policy, level)
            val tail = ArrayList<Draft>()
            tail += Draft(MapNode("V:$level", MapKind.WORDS, "Words: ${"%,d".format(words)} new", "Word bank", NodeState.OPEN, level), out || wordsKey(level) in doneKeys)
            papers[level]?.let { p -> tail += Draft(MapNode("X:$level", MapKind.PAPER, "Past paper", p.title, NodeState.OPEN, level), out || p.done) }
            val allDone = units.flatMap { it.second }.all { it.done } && tail.all { it.done }
            tail += Draft(MapNode("C:$level", MapKind.CHECKPOINT, "Level $level checkpoint", "${PrepPlan.TEST_OUT_QUESTIONS} mixed MCQs · pass ${PrepPlan.TEST_OUT_PASS}%", NodeState.OPEN, level), out || allDone)
            LevelDraft(level, PrepPlan.levelPercent(test, lvSets, answeredByCode, out), units, tail)
        }

        var currentTaken = false
        return drafts.map { ld ->
            var holdsCurrent = false
            fun place(d: Draft): MapNode {
                val st = when {
                    d.done -> NodeState.DONE
                    !currentTaken -> { currentTaken = true; holdsCurrent = true; NodeState.CURRENT }
                    else -> NodeState.OPEN
                }
                return d.node.copy(state = st)
            }
            val units = ld.units.map { (u, ds) -> u.copy(nodes = ds.map { place(it) }) }
            val tail = ld.tail.map { place(it) }
            val all = units.flatMap { it.nodes } + tail
            val status = when {
                all.isNotEmpty() && all.all { it.state == NodeState.DONE } -> LevelStatus.DONE
                holdsCurrent -> LevelStatus.CURRENT
                else -> LevelStatus.FUTURE
            }
            val doneSteps = units.count { it.nodes.isNotEmpty() && it.nodes.all { n -> n.state == NodeState.DONE } }
            val stepsWithNodes = units.count { it.nodes.isNotEmpty() }
            val sub = when (status) {
                LevelStatus.DONE -> if (ld.level in testedOut) "Tested out" else "Class ${ld.level} cleared"
                LevelStatus.CURRENT -> "Class ${ld.level} · $doneSteps of $stepsWithNodes steps"
                LevelStatus.FUTURE -> "Class ${ld.level}"
            }
            MapLevel(ld.level, ld.percent, status, "Level ${ld.level} · Class ${ld.level}", sub, units, tail)
        }
    }

    /**
     * The Exam room after the last level: SpaceBook's practice MCQs similar to past questions, a real past paper (shown with its board and date),
     * and a timed mock. They are done by the finished tests of the Tests screen ([runs]). [open] says all levels are done, so the first one not
     * done is the current node.
     */
    fun examRoom(runs: List<TestRun>, open: Boolean): List<MapNode> {
        val practice = runs.any { it.kind == RunKind.PAPER_PRACTICE && it.answered >= TestPath.MIN_ANSWERS }
        val real = runs.any { it.kind == RunKind.REAL_PAPER && it.answered >= TestPath.MIN_ANSWERS }
        val mock = runs.any { it.kind == RunKind.REAL_PAPER && it.answered >= PrepMapExam.MOCK_MIN_ANSWERS && it.percent >= PrepMapExam.MOCK_PASS }
        val flags = listOf(practice, real, mock)
        var current = open
        val base = listOf(
            MapNode("E:prac", MapKind.EXAM_PRACTICE, "Past paper practice", "Made by SpaceBook, like the past questions", NodeState.OPEN, 0),
            MapNode("E:real", MapKind.EXAM_REAL, "Real past paper", "A past paper as it was, with its board and date", NodeState.OPEN, 0),
            MapNode("E:mock", MapKind.EXAM_MOCK, "Mock exam", "Timed · ${PrepMapExam.MOCK_PASS}% or more", NodeState.OPEN, 0),
        )
        return base.mapIndexed { i, n ->
            val st = when { flags[i] -> NodeState.DONE; current -> { current = false; NodeState.CURRENT }; else -> NodeState.OPEN }
            n.copy(state = st)
        }
    }
}

object PrepMapExam {
    const val MOCK_PASS = 70
    const val MOCK_MIN_ANSWERS = 30
}
