package pk.wantuch.spacebook.domain.model

enum class NodeState { DONE, CURRENT, OPEN, LOCKED }

/** One stop on a subject's learning path: a chapter, or the quiz that closes the path. */
data class PathNode(
    val index: Int,
    val title: String,
    val state: NodeState,
    /** the closing quiz of the subject, not a chapter */
    val isQuiz: Boolean = false,
)

/**
 * The learning path of one subject: its chapters in order, each DONE, CURRENT (the one to do next), OPEN (readable, later) or LOCKED (needs a
 * plan), and a quiz at the end. Pure rules, so they are tested; the screen only draws what this returns.
 *
 * A chapter is done when the learner has read past it, or when they stopped on its last page. The CURRENT chapter is the first one not done
 * that they may read; when the next chapter is locked there is no current node, and the first locked one is where a plan is offered.
 */
object LearnPath {
    fun of(chapters: List<ChapterDto>, position: ReadingPosition?, canRead: (Int) -> Boolean): List<PathNode> {
        if (chapters.isEmpty()) return emptyList()
        val lastDone = when {
            position == null -> -1
            position.pageCount > 0 && position.page >= position.pageCount - 1 -> position.chapterIndex          // stopped on the last page
            else -> position.chapterIndex - 1
        }.coerceIn(-1, chapters.lastIndex)
        val firstNotDone = lastDone + 1
        val nodes = chapters.mapIndexed { i, c ->
            val state = when {
                i <= lastDone -> NodeState.DONE
                !canRead(i) -> NodeState.LOCKED
                i == firstNotDone -> NodeState.CURRENT
                else -> NodeState.OPEN
            }
            PathNode(i, cleanTitle(c.t, i), state)
        }
        val allDone = nodes.all { it.state == NodeState.DONE }
        return nodes + PathNode(chapters.size, "Subject quiz", if (allDone) NodeState.CURRENT else NodeState.OPEN, isQuiz = true)
    }

    /** the node to open when the learner taps Continue: the current chapter, else the first open one, else null (everything left is locked) */
    fun next(nodes: List<PathNode>): PathNode? =
        nodes.firstOrNull { it.state == NodeState.CURRENT && !it.isQuiz } ?: nodes.firstOrNull { it.state == NodeState.OPEN && !it.isQuiz }

    /** the first locked chapter: where a plan unlocks more */
    fun firstLocked(nodes: List<PathNode>): PathNode? = nodes.firstOrNull { it.state == NodeState.LOCKED }

    /** how many chapters are done, of how many */
    fun progress(nodes: List<PathNode>): Pair<Int, Int> = nodes.count { it.state == NodeState.DONE && !it.isQuiz } to nodes.count { !it.isQuiz }

    private fun cleanTitle(raw: String, i: Int): String = raw.trim().ifEmpty { "Chapter ${i + 1}" }
}
