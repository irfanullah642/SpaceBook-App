package pk.wantuch.spacebook.domain.model

/** The kinds of finished test a learner can take for a test (PST, CT ...). Past papers and SpaceBook's own questions are kept apart. */
enum class RunKind { REAL_PAPER, PAPER_PRACTICE, CLASS_TEST, SUBJECT_TEST, OTHER }

/** One finished test: what kind it was and how many answers were right and wrong. */
data class TestRun(val kind: RunKind, val right: Int, val wrong: Int) {
    val answered get() = right + wrong
    val percent get() = if (answered > 0) right * 100 / answered else 0
}

/** the kind of a finished test from the mode name the Tests screen saves ("Real past paper test", "Class Wise test · Class 8 ..."), see TestLabels.kt */
fun runKindOf(mode: String): RunKind = when {
    mode.startsWith("Real past paper", ignoreCase = true) -> RunKind.REAL_PAPER
    mode.startsWith("Past paper practice", ignoreCase = true) -> RunKind.PAPER_PRACTICE
    mode.startsWith("Class Wise", ignoreCase = true) -> RunKind.CLASS_TEST
    mode.startsWith("Subject", ignoreCase = true) -> RunKind.SUBJECT_TEST
    else -> RunKind.OTHER
}

/** One step on a test's path. [section] is the workspace section that starts it (REAL, PRAC, CLASS, SUBJECT). */
data class TestStage(val key: String, val icon: String, val title: String, val hint: String, val section: String, val state: NodeState)

/**
 * The path of one test, a ladder of four steps like the Learn path: learn from class and subject questions, practise past papers, sit a real
 * past paper, then score well in it. The learner may start any step (nothing is locked, so free learners are never stuck); the first step
 * not done is CURRENT, the others after it are OPEN. A step is done by FINISHING a test of its kind with at least [MIN_ANSWERS] answers
 * (the last step: a real paper with at least [PASS_PERCENT] percent right). Pure rules, tested.
 */
object TestPath {
    const val MIN_ANSWERS = 10
    const val PASS_PERCENT = 70

    private fun kindsDone(runs: List<TestRun>, vararg kinds: RunKind) = runs.any { it.kind in kinds && it.answered >= MIN_ANSWERS }

    fun of(runs: List<TestRun>): List<TestStage> {
        val done = listOf(
            kindsDone(runs, RunKind.CLASS_TEST, RunKind.SUBJECT_TEST),
            kindsDone(runs, RunKind.PAPER_PRACTICE),
            kindsDone(runs, RunKind.REAL_PAPER),
            runs.any { it.kind == RunKind.REAL_PAPER && it.answered >= MIN_ANSWERS && it.percent >= PASS_PERCENT },
        )
        val first = done.indexOfFirst { !it }
        fun st(i: Int) = if (done[i]) NodeState.DONE else if (i == first) NodeState.CURRENT else NodeState.OPEN
        return listOf(
            TestStage("learn", "🎓", "Learn the course", "Finish a Class Wise or Subject Wise test", "CLASS", st(0)),
            TestStage("practice", "🧠", "Practise past paper questions", "Finish a Past paper practice test", "PRAC", st(1)),
            TestStage("real", "📄", "Sit a real past paper", "Finish a Real past paper test", "REAL", st(2)),
            TestStage("ready", "🏆", "Score $PASS_PERCENT% or more", "Get $PASS_PERCENT% right in a real past paper", "REAL", st(3)),
        )
    }

    fun doneCount(stages: List<TestStage>) = stages.count { it.state == NodeState.DONE }

    /** the steps that became done between two lists of runs (the new finish may complete one) */
    fun newlyDone(before: List<TestRun>, after: List<TestRun>): List<TestStage> {
        val was = of(before).filter { it.state == NodeState.DONE }.map { it.key }.toSet()
        return of(after).filter { it.state == NodeState.DONE && it.key !in was }
    }
}

/** the line that closes a finished test: it praises effort first and then the result, and never shames a low score */
fun resultCheer(right: Int, wrong: Int): String {
    val n = right + wrong
    if (n <= 0) return "No answers this time. Try a few questions, they count towards your streak."
    val p = right * 100 / n
    return when {
        p >= 90 -> "Outstanding! $p% right."
        p >= TestPath.PASS_PERCENT -> "Well done! $p% right."
        p >= 50 -> "Good effort, $p% right. Restudy the wrong ones to grow."
        else -> "$p% right. Every wrong answer is a lesson: open Restudy and try them again."
    }
}
