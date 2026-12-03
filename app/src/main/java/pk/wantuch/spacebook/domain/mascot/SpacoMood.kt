package pk.wantuch.spacebook.domain.mascot

/** How Spaco feels right now: the face he rests in, how lively he is (0..1), and whether he is proud of today. */
data class SpacoMood(val face: MascotFace, val energy: Float, val proud: Boolean, val streakAtRisk: Boolean)

/**
 * The learner's progress sets his baseline (streak, today's goal, exam date, network). Pure, so it is tested.
 * Offline = puzzled; a streak at risk (a streak, nothing answered today, evening) = worried; an exam within a week = determined; otherwise happy.
 * Energy grows with today's progress and the streak and drops a little when the streak is at risk; he jumps higher and idles more when it is high.
 */
object SpacoMoodRules {
    const val EVENING_HOUR = 18
    const val EXAM_SOON_DAYS = 7

    fun of(f: MascotFacts, hourOfDay: Int): SpacoMood {
        val risk = f.streak > 0 && f.answeredToday == 0 && hourOfDay >= EVENING_HOUR
        val left = f.goalLeft
        val goalFraction = if (left == null) 0.4f else if (f.answeredToday + left <= 0) 1f else f.answeredToday.toFloat() / (f.answeredToday + left)
        val energy = (0.35f + goalFraction * 0.4f + minOf(f.streak, 14) / 14f * 0.25f - (if (risk) 0.15f else 0f)).coerceIn(0.2f, 1f)
        val exam = f.examDaysLeft
        val face = when {
            f.offline -> MascotFace.CONFUSED
            risk -> MascotFace.WORRIED
            exam != null && exam in 0..EXAM_SOON_DAYS -> MascotFace.DETERMINED
            else -> MascotFace.HAPPY
        }
        return SpacoMood(face, energy, proud = left == 0, streakAtRisk = risk)
    }
}
