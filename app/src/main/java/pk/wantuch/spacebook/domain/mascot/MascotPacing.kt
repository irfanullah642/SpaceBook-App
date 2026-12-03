package pk.wantuch.spacebook.domain.mascot

/**
 * How often Spaco may talk. One small object of pure rules (the screen keeps the clock and the history):
 *  - at most one chatty line every [CHATTER_GAP_MS] (45 s) and [CHATTER_PER_HOUR] (30) per hour, and never while chatter is off;
 *  - right / wrong answer reactions have a shorter gap ([ANSWER_GAP_MS]) so a quiz is not a monologue;
 *  - milestones (streak kept, goal reached, level up, download done) always get through, but never two in the same second;
 *  - a line stays visible for [bubbleMillis] (longer for longer text).
 */
object MascotPacing {
    const val CHATTER_GAP_MS = 45_000L
    const val CHATTER_PER_HOUR = 30
    const val ANSWER_GAP_MS = 8_000L
    const val MIN_SPACING_MS = 1_000L
    private const val HOUR_MS = 3_600_000L
    /** the first line after a screen opens comes a little later, so the screen is not covered at once */
    const val FIRST_DELAY_MS = 2_500L

    /** [spokenAt] are the times (millis) lines were said, oldest first. */
    fun canChatter(now: Long, spokenAt: List<Long>, enabled: Boolean): Boolean {
        if (!enabled) return false
        val last = spokenAt.lastOrNull()
        if (last != null && now - last < CHATTER_GAP_MS) return false
        return spokenAt.count { now - it < HOUR_MS } < CHATTER_PER_HOUR
    }

    fun canReact(event: MascotEvent, now: Long, spokenAt: List<Long>, enabled: Boolean): Boolean {
        if (!enabled) return false
        val last = spokenAt.lastOrNull()
        if (last != null && now - last < MIN_SPACING_MS) return false
        if (event in MascotLines.milestones) return true
        return last == null || now - last >= ANSWER_GAP_MS
    }

    /** how long a line stays: about 3 s plus a little per word, within 3 to 6 s */
    fun bubbleMillis(text: String): Long {
        val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return (2_200L + words * 380L).coerceIn(3_000L, 6_000L)
    }

    /** keep the history short (the last hour, at most 40 times) */
    fun trim(spokenAt: List<Long>, now: Long): List<Long> = spokenAt.filter { now - it < HOUR_MS }.takeLast(40)
}
