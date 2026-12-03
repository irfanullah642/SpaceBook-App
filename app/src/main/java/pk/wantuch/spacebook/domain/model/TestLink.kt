package pk.wantuch.spacebook.domain.model

/**
 * The small link scheme for "open exactly this test section" (SpaceBook 2.0 deep links): the Prep path (a Past paper node, the Exam room) opens
 * the old Tests screen on ONE section of ONE test, and one paper when the path names it, with nothing else around it; Back returns to the path.
 *
 *     test-focus/{test}/{section}?paper={paper}      e.g. test-focus/pst/REAL?paper=model-pst-2012
 *
 * [test] is the Tests screen's own test id (pst, ct, dm, sst-gen ...), [section] is REAL (real past paper test) or PRAC (past paper practice),
 * [paper] is a paper id of assets/prep/policy.json / pastpapers/index.json, or empty to let the learner choose in that section.
 */
object TestLink {
    const val PATTERN = "test-focus/{test}/{section}?paper={paper}"
    val SECTIONS = listOf("REAL", "PRAC")

    private val SLUG = Regex("[a-z0-9][a-z0-9_-]{0,60}")

    fun valid(test: String, section: String, paper: String = "") =
        SLUG.matches(test) && section in SECTIONS && (paper.isEmpty() || SLUG.matches(paper))

    /** the route to navigate to, or null when an argument is not one this scheme allows (the caller then opens the full Tests screen) */
    fun route(test: String, section: String, paper: String = ""): String? =
        if (valid(test, section, paper)) "test-focus/$test/$section?paper=$paper" else null

    /** where [paper] is in the loaded paper ids; 0 (the newest) when it is empty or not in the list */
    fun paperIndex(ids: List<String>, paper: String): Int = if (paper.isEmpty()) 0 else ids.indexOf(paper).coerceAtLeast(0)
}
